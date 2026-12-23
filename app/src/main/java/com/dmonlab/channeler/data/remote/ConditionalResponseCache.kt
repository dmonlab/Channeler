package com.dmonlab.channeler.data.remote

import com.dmonlab.channeler.data.model.DataError
import com.dmonlab.channeler.data.model.DataErrorKind
import com.dmonlab.channeler.data.model.FetchResult
import kotlinx.coroutines.CancellationException
import retrofit2.Response
import java.io.IOException

/**
 * Bounded in-memory LRU store of the last successful payload + `Last-Modified` header for
 * each read-only endpoint. It powers `If-Modified-Since` requests and `304 Not Modified`
 * reuse, plus graceful offline fallback, without Room (Milestone 3).
 */
class ConditionalResponseCache(
    private val maxEntries: Int = DEFAULT_MAX_ENTRIES,
) {
    init {
        require(maxEntries > 0) { "maxEntries must be positive" }
    }

    data class Entry(
        val lastModified: String?,
        val value: Any,
        val storedAtMillis: Long,
    )

    private val lock = Any()
    private val entries = object : LinkedHashMap<String, Entry>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Entry>?): Boolean =
            size > maxEntries
    }

    fun get(key: String): Entry? = synchronized(lock) { entries[key] }

    fun put(
        key: String,
        lastModified: String?,
        value: Any,
        storedAtMillis: Long = System.currentTimeMillis(),
    ) {
        synchronized(lock) {
            entries[key] = Entry(
                lastModified = lastModified,
                value = value,
                storedAtMillis = storedAtMillis,
            )
        }
    }

    fun remove(key: String) {
        synchronized(lock) {
            entries.remove(key)
        }
    }

    fun clear() {
        synchronized(lock) {
            entries.clear()
        }
    }

    internal fun size(): Int = synchronized(lock) { entries.size }

    companion object {
        const val DEFAULT_MAX_ENTRIES = 64
    }
}

/**
 * Executes a conditional GET via `If-Modified-Since` and maps a JSON body to domain data.
 *
 * - `304 Not Modified` returns the cached payload with [FetchResult.Success.notModified].
 * - `404` returns a [DataErrorKind.NOT_FOUND] failure with no cached data so deleted or
 *   archived threads surface a clear not-found state.
 * - Other failures return cached data when available for offline/transient fallback.
 */
internal suspend fun <D, T> conditionalFetch(
    key: String,
    cache: ConditionalResponseCache,
    notFoundMessage: String,
    request: suspend (ifModifiedSince: String?) -> Response<D>,
    map: (D) -> T?,
): FetchResult<T> {
    val cachedEntry = cache.get(key)
    @Suppress("UNCHECKED_CAST")
    val cachedValue = cachedEntry?.value as? T
    val ifModifiedSince = cachedEntry?.lastModified

    return try {
        val response = request(ifModifiedSince)
        when {
            response.code() == 304 -> {
                if (cachedValue != null) {
                    FetchResult.Success(
                        data = cachedValue,
                        notModified = true,
                        servedFromCache = true,
                    )
                } else {
                    FetchResult.Failure(
                        error = DataError(
                            kind = DataErrorKind.HTTP,
                            message = "4chan returned 304 Not Modified but no cached data is available.",
                            httpCode = 304,
                        ),
                    )
                }
            }

            response.code() == 404 -> {
                FetchResult.Failure(
                    error = DataError(
                        kind = DataErrorKind.NOT_FOUND,
                        message = notFoundMessage,
                        httpCode = 404,
                    ),
                )
            }

            response.isSuccessful -> {
                val body = response.body()
                if (body == null) {
                    FetchResult.Failure(
                        error = DataError(
                            kind = DataErrorKind.PARSE,
                            message = "4chan returned an empty response.",
                        ),
                        cachedData = cachedValue,
                    )
                } else {
                    val mapped = map(body)
                    if (mapped == null) {
                        FetchResult.Failure(
                            error = DataError(
                                kind = DataErrorKind.NOT_FOUND,
                                message = notFoundMessage,
                            ),
                        )
                    } else {
                        cache.put(key, response.headers()["Last-Modified"], mapped)
                        FetchResult.Success(data = mapped)
                    }
                }
            }

            response.code() == 429 -> {
                FetchResult.Failure(
                    error = DataError(
                        kind = DataErrorKind.RATE_LIMITED,
                        message = "4chan rate limit reached. Please wait a moment and try again.",
                        httpCode = 429,
                    ),
                    cachedData = cachedValue,
                )
            }

            else -> {
                FetchResult.Failure(
                    error = DataError(
                        kind = DataErrorKind.HTTP,
                        message = "4chan request failed (HTTP ${response.code()}).",
                        httpCode = response.code(),
                    ),
                    cachedData = cachedValue,
                )
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: IOException) {
        FetchResult.Failure(
            error = DataError(
                kind = DataErrorKind.NETWORK,
                message = "Couldn't reach 4chan. Check your connection and try again.",
                cause = e,
            ),
            cachedData = cachedValue,
        )
    } catch (e: Exception) {
        FetchResult.Failure(
            error = DataError(
                kind = DataErrorKind.PARSE,
                message = "Couldn't read the response from 4chan.",
                cause = e,
            ),
            cachedData = cachedValue,
        )
    }
}
