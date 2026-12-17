package com.dmonlab.channeler.data.auth

import com.dmonlab.channeler.data.repository.PostAuthCredentials
import com.dmonlab.channeler.data.settings.SettingsKeyValueStore
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PassPostAuthProviderTest {

    private val startTime = 1_700_000_000_000L

    @Test
    fun signedOutProviderReturnsNoCredentials() = runTest {
        val (store, _) = createStore()
        val provider = PassPostAuthProvider(store)

        assertEquals(PassAuthState.SignedOut, store.authState.value)
        assertEquals(PostAuthCredentials(), provider.credentialsFor("g"))
        assertNull(store.getSessionCookie())
    }

    @Test
    fun activeSessionIsAttachedAndExpiresWithoutBeingSent() = runTest {
        val (store, keyValue) = createStore()
        val provider = PassPostAuthProvider(store)

        store.saveSession(
            cookieHeader = "pass_id=session-secret",
            expiresAt = startTime + 10_000L,
            loggedInAt = startTime,
            maskedStatus = DEFAULT_PASS_MASKED_STATUS,
        )

        assertEquals(PassAuthState.Active(startTime + 10_000L), store.authState.value)
        assertEquals("pass_id=session-secret", store.getSessionCookie())
        assertEquals(
            PostAuthCredentials(cookieHeader = "pass_id=session-secret"),
            provider.credentialsFor("g"),
        )
        // Neither the raw cookie nor the token/PIN is stored in plaintext.
        assertTrue(keyValue.values.isNotEmpty())
        keyValue.values.values.forEach { value ->
            assertFalse(value.contains("pass_id=session-secret"))
            assertFalse(value.contains("session-secret"))
        }

        currentTime += 10_000L
        assertEquals(PostAuthCredentials(), provider.credentialsFor("g"))
        assertEquals(PassAuthState.Expired, store.authState.value)
        assertNull(store.getSessionCookie())
    }

    @Test
    fun authExpiredClearsStoredSession() = runTest {
        val (store, keyValue) = createStore()
        val provider = PassPostAuthProvider(store)
        store.saveSession(
            cookieHeader = "pass_id=session-secret",
            expiresAt = startTime + 60_000L,
            loggedInAt = startTime,
        )
        assertEquals(PassAuthState.Active(startTime + 60_000L), store.authState.value)

        provider.onAuthExpired("g")

        assertEquals(PassAuthState.SignedOut, store.authState.value)
        assertNull(store.getSessionCookie())
        assertTrue(keyValue.values.isEmpty())
    }

    @Test
    fun sessionPersistsAcrossStoreReloadAndExpiresOnLoad() {
        val keyValue = InMemorySettingsKeyValueStore()
        val clock = { currentTime }
        val first = KeystorePassSessionStore(keyValue, FakePassSessionCipher(), clock)
        first.saveSession(
            cookieHeader = "pass_id=persisted-cookie",
            expiresAt = startTime + 5_000L,
            loggedInAt = startTime,
        )

        val reloaded = KeystorePassSessionStore(keyValue, FakePassSessionCipher(), clock)
        assertEquals(PassAuthState.Active(startTime + 5_000L), reloaded.authState.value)
        assertEquals("pass_id=persisted-cookie", reloaded.getSessionCookie())

        currentTime += 5_001L
        val expiredReload = KeystorePassSessionStore(keyValue, FakePassSessionCipher(), clock)
        assertEquals(PassAuthState.Expired, expiredReload.authState.value)
        assertNull(expiredReload.getSessionCookie())
    }

    @Test
    fun corruptedEncryptedPayloadFallsBackToSignedOut() {
        val keyValue = InMemorySettingsKeyValueStore()
        val store = KeystorePassSessionStore(keyValue, FakePassSessionCipher(), { currentTime })
        store.saveSession(
            cookieHeader = "pass_id=session-secret",
            expiresAt = startTime + 5_000L,
            loggedInAt = startTime,
        )
        val key = keyValue.values.keys.first()
        keyValue.putString(key, "not-valid-encrypted-data")

        val reloaded = KeystorePassSessionStore(keyValue, FakePassSessionCipher(), { currentTime })
        assertEquals(PassAuthState.SignedOut, reloaded.authState.value)
        assertNull(reloaded.getSessionCookie())
        assertTrue(keyValue.values.isEmpty())
    }

    private var currentTime = startTime

    private fun createStore(): Pair<KeystorePassSessionStore, InMemorySettingsKeyValueStore> {
        currentTime = startTime
        val keyValue = InMemorySettingsKeyValueStore()
        val store = KeystorePassSessionStore(
            store = keyValue,
            cipher = FakePassSessionCipher(),
            clock = { currentTime },
        )
        return store to keyValue
    }
}

internal class FakePassSessionCipher : PassSessionCipher {
    override fun encrypt(plaintext: ByteArray): ByteArray = transform(plaintext)

    override fun decrypt(ciphertext: ByteArray): ByteArray = transform(ciphertext)

    private fun transform(bytes: ByteArray): ByteArray =
        ByteArray(bytes.size) { index -> (bytes[index].toInt() xor 0x5A).toByte() }
}

class InMemorySettingsKeyValueStore : SettingsKeyValueStore {
    private val entries = mutableMapOf<String, Any>()
    val values: Map<String, String>
        get() = entries.mapNotNull { (key, value) -> (value as? String)?.let { key to it } }.toMap()

    override fun getString(key: String): String? = entries[key] as? String
    override fun getBoolean(key: String, defaultValue: Boolean): Boolean =
        entries[key] as? Boolean ?: defaultValue
    override fun getInt(key: String, defaultValue: Int): Int = entries[key] as? Int ?: defaultValue
    override fun getFloat(key: String, defaultValue: Float): Float =
        entries[key] as? Float ?: defaultValue
    override fun getStringSet(key: String): Set<String>? =
        entries[key]?.let { (it as Set<*>).map { value -> value as String }.toSet() }

    override fun putString(key: String, value: String) {
        entries[key] = value
    }

    override fun putBoolean(key: String, value: Boolean) {
        entries[key] = value
    }

    override fun putInt(key: String, value: Int) {
        entries[key] = value
    }

    override fun putFloat(key: String, value: Float) {
        entries[key] = value
    }

    override fun putStringSet(key: String, value: Set<String>) {
        entries[key] = value
    }

    override fun remove(key: String) {
        entries.remove(key)
    }
}
