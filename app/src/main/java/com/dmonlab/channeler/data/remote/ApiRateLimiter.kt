package com.dmonlab.channeler.data.remote

import okhttp3.Interceptor
import okhttp3.Response

/**
 * Centralized client-side rate limiter for 4chan API calls.
 *
 * 4chan asks clients to avoid making more than one request per second. All requests on
 * the API OkHttp client pass through this limiter; CDN image requests use Coil's own
 * client and are not throttled.
 *
 * The limiter is synchronous because OkHttp interceptors run on blocking dispatcher
 * threads. Clock and sleep are injectable so unit tests can verify spacing without
 * real delays.
 */
class ApiRateLimiter(
    private val minIntervalMillis: Long = DEFAULT_MIN_INTERVAL_MILLIS,
    private val nowMillis: () -> Long = { System.nanoTime() / 1_000_000L },
    private val sleep: (Long) -> Unit = { millis -> if (millis > 0L) Thread.sleep(millis) },
) {
    private val lock = Any()
    private var lastRequestAtMillis: Long? = null

    /** Blocks until the next request is allowed, then reserves its send slot. */
    fun acquire() {
        synchronized(lock) {
            val now = nowMillis()
            val last = lastRequestAtMillis
            if (last != null) {
                val waitMillis = minIntervalMillis - (now - last)
                if (waitMillis > 0L) {
                    sleep(waitMillis)
                }
            }
            lastRequestAtMillis = nowMillis()
        }
    }

    companion object {
        const val DEFAULT_MIN_INTERVAL_MILLIS = 1_000L
    }
}

/** OkHttp interceptor that applies [ApiRateLimiter.acquire] before every API request. */
class RateLimitInterceptor(
    private val rateLimiter: ApiRateLimiter,
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        rateLimiter.acquire()
        return chain.proceed(chain.request())
    }
}
