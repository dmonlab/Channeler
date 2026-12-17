package com.dmonlab.channeler.data.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import com.dmonlab.channeler.data.settings.SettingsKeyValueStore
import com.dmonlab.channeler.data.settings.SharedPreferencesKeyValueStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.nio.ByteBuffer
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey

/** Observable 4chan Pass authentication state. */
sealed interface PassAuthState {
    data object SignedOut : PassAuthState
    data class Active(val expiresAt: Long) : PassAuthState
    data object Expired : PassAuthState
}

/** Non-secret display label stored alongside the encrypted Pass session. */
const val DEFAULT_PASS_MASKED_STATUS = "4chan Pass connected"

/**
 * Stored 4chan Pass session metadata.
 *
 * Only the session cookie returned by 4chan is persisted; the user's raw Pass token and
 * PIN are never part of this model. [toString] redacts the cookie so accidental logging
 * cannot leak it.
 */
data class PassSession(
    val cookieHeader: String,
    val expiresAt: Long,
    val loggedInAt: Long,
    val maskedStatus: String = DEFAULT_PASS_MASKED_STATUS,
) {
    override fun toString(): String =
        "PassSession(expiresAt=$expiresAt, loggedInAt=$loggedInAt, " +
            "maskedStatus=$maskedStatus, cookieHeader=<redacted>)"
}

/**
 * Secure persistence boundary for the 4chan Pass session.
 *
 * Production storage encrypts the session with an Android Keystore AES-GCM key before
 * writing it to private SharedPreferences. Tests can provide a deterministic cipher and
 * key/value store without touching Android APIs.
 */
interface PassSessionStore {

    val authState: StateFlow<PassAuthState>

    fun saveSession(
        cookieHeader: String,
        expiresAt: Long,
        loggedInAt: Long = System.currentTimeMillis(),
        maskedStatus: String = DEFAULT_PASS_MASKED_STATUS,
    )

    /** Returns the active `pass_id=...` cookie header, or null when signed out/expired. */
    fun getSessionCookie(): String?

    fun clearSession()
}

/** Encrypts/decrypts the serialized session payload before it reaches disk. */
interface PassSessionCipher {
    fun encrypt(plaintext: ByteArray): ByteArray
    fun decrypt(ciphertext: ByteArray): ByteArray
}

/**
 * Android Keystore-backed AES-GCM cipher. The key never leaves the Keystore and the
 * ciphertext format is `[ivLength][iv][ciphertext]`.
 */
class AndroidKeystorePassSessionCipher(
    private val keyAlias: String = DEFAULT_KEY_ALIAS,
) : PassSessionCipher {

    @Synchronized
    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        (keyStore.getKey(keyAlias, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            KEYSTORE_PROVIDER,
        )
        generator.init(
            KeyGenParameterSpec.Builder(
                keyAlias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }

    override fun encrypt(plaintext: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext)
        return ByteBuffer.allocate(1 + iv.size + ciphertext.size)
            .put(iv.size.toByte())
            .put(iv)
            .put(ciphertext)
            .array()
    }

    override fun decrypt(ciphertext: ByteArray): ByteArray {
        require(ciphertext.size > 2) { "Invalid encrypted session payload." }
        val buffer = ByteBuffer.wrap(ciphertext)
        val ivLength = buffer.get().toInt() and 0xFF
        require(ivLength in 1..64 && buffer.remaining() > ivLength) {
            "Invalid encrypted session payload."
        }
        val iv = ByteArray(ivLength)
        buffer.get(iv)
        val encrypted = ByteArray(buffer.remaining())
        buffer.get(encrypted)

        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), javax.crypto.spec.GCMParameterSpec(128, iv))
        return cipher.doFinal(encrypted)
    }

    companion object {
        const val DEFAULT_KEY_ALIAS = "channeler_pass_session_key"
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}

/**
 * [PassSessionStore] that persists only encrypted session bytes.
 *
 * Metadata (expiry, login timestamp, masked status) is encrypted together with the
 * `pass_id` cookie. If the Keystore key is invalidated or the blob is corrupted, the
 * stored session is discarded and the state falls back to [PassAuthState.SignedOut].
 */
class KeystorePassSessionStore(
    private val store: SettingsKeyValueStore,
    private val cipher: PassSessionCipher,
    private val clock: () -> Long = System::currentTimeMillis,
) : PassSessionStore {

    private var cachedSession: PassSession? = readStoredSession()

    private val _authState = MutableStateFlow(stateFor(cachedSession, clock()))
    override val authState: StateFlow<PassAuthState> = _authState.asStateFlow()

    override fun saveSession(
        cookieHeader: String,
        expiresAt: Long,
        loggedInAt: Long,
        maskedStatus: String,
    ) {
        val normalizedCookie = cookieHeader.trim()
        require(normalizedCookie.isNotEmpty()) { "Session cookie must not be blank." }

        val session = PassSession(
            cookieHeader = normalizedCookie,
            expiresAt = expiresAt,
            loggedInAt = loggedInAt,
            maskedStatus = maskedStatus,
        )
        val encoded = PassSessionCodec.encode(session)
        val encrypted = cipher.encrypt(encoded.toByteArray(Charsets.UTF_8))
        store.putString(KEY_ENCRYPTED_SESSION, Base64.getEncoder().encodeToString(encrypted))
        cachedSession = session
        _authState.value = stateFor(session, clock())
    }

    override fun getSessionCookie(): String? {
        val session = cachedSession ?: return null
        if (session.expiresAt <= clock()) {
            _authState.value = PassAuthState.Expired
            return null
        }
        _authState.value = PassAuthState.Active(session.expiresAt)
        return session.cookieHeader
    }

    override fun clearSession() {
        store.remove(KEY_ENCRYPTED_SESSION)
        cachedSession = null
        _authState.value = PassAuthState.SignedOut
    }

    private fun readStoredSession(): PassSession? {
        val stored = store.getString(KEY_ENCRYPTED_SESSION) ?: return null
        return try {
            val encrypted = Base64.getDecoder().decode(stored)
            val plaintext = cipher.decrypt(encrypted).toString(Charsets.UTF_8)
            PassSessionCodec.decode(plaintext)
        } catch (_: Exception) {
            store.remove(KEY_ENCRYPTED_SESSION)
            null
        }
    }

    private fun stateFor(session: PassSession?, now: Long): PassAuthState = when {
        session == null -> PassAuthState.SignedOut
        session.expiresAt <= now -> PassAuthState.Expired
        else -> PassAuthState.Active(session.expiresAt)
    }

    companion object {
        const val PREFERENCES_NAME = "channeler_pass_session"
        private const val KEY_ENCRYPTED_SESSION = "encrypted_pass_session"

        fun create(context: Context): PassSessionStore = KeystorePassSessionStore(
            store = SharedPreferencesKeyValueStore(
                context.applicationContext.getSharedPreferences(
                    PREFERENCES_NAME,
                    Context.MODE_PRIVATE,
                ),
            ),
            cipher = AndroidKeystorePassSessionCipher(),
        )
    }
}

/**
 * Versioned, delimiter-safe encoding for the session before encryption. Base64 URL
 * fields never contain the `.` separator.
 */
private object PassSessionCodec {
    private const val VERSION = "v1"
    private val encoder: Base64.Encoder = Base64.getUrlEncoder().withoutPadding()
    private val decoder: Base64.Decoder = Base64.getUrlDecoder()

    fun encode(session: PassSession): String = listOf(
        VERSION,
        encodeText(session.cookieHeader),
        session.expiresAt.toString(),
        session.loggedInAt.toString(),
        encodeText(session.maskedStatus),
    ).joinToString(".")

    fun decode(value: String): PassSession? {
        val parts = value.split('.')
        if (parts.size != 5 || parts[0] != VERSION) return null
        return runCatching {
            PassSession(
                cookieHeader = decodeText(parts[1]),
                expiresAt = parts[2].toLong(),
                loggedInAt = parts[3].toLong(),
                maskedStatus = decodeText(parts[4]),
            )
        }.getOrNull()?.takeIf { it.cookieHeader.isNotBlank() }
    }

    private fun encodeText(value: String): String =
        encoder.encodeToString(value.toByteArray(Charsets.UTF_8))

    private fun decodeText(value: String): String =
        String(decoder.decode(value), Charsets.UTF_8)
}
