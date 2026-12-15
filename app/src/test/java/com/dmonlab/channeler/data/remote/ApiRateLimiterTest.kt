package com.dmonlab.channeler.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ApiRateLimiterTest {

    @Test
    fun firstRequestDoesNotSleep() {
        var now = 0L
        val sleeps = mutableListOf<Long>()
        val limiter = ApiRateLimiter(
            minIntervalMillis = 1_000L,
            nowMillis = { now },
            sleep = { sleeps.add(it); now += it },
        )

        limiter.acquire()

        assertTrue(sleeps.isEmpty())
        assertEquals(0L, now)
    }

    @Test
    fun enforcesMinimumIntervalAcrossBackToBackRequests() {
        var now = 0L
        val sleeps = mutableListOf<Long>()
        val limiter = ApiRateLimiter(
            minIntervalMillis = 1_000L,
            nowMillis = { now },
            sleep = { sleeps.add(it); now += it },
        )

        limiter.acquire()
        limiter.acquire()
        limiter.acquire()

        assertEquals(listOf(1_000L, 1_000L), sleeps)
        assertEquals(2_000L, now)
    }

    @Test
    fun waitsOnlyForRemainingInterval() {
        var now = 0L
        val sleeps = mutableListOf<Long>()
        val limiter = ApiRateLimiter(
            minIntervalMillis = 1_000L,
            nowMillis = { now },
            sleep = { sleeps.add(it); now += it },
        )

        limiter.acquire()
        now = 250L
        limiter.acquire()

        assertEquals(listOf(750L), sleeps)
        assertEquals(1_000L, now)
    }

    @Test
    fun doesNotSleepWhenIntervalAlreadyElapsed() {
        var now = 0L
        val sleeps = mutableListOf<Long>()
        val limiter = ApiRateLimiter(
            minIntervalMillis = 1_000L,
            nowMillis = { now },
            sleep = { sleeps.add(it); now += it },
        )

        limiter.acquire()
        now = 1_500L
        limiter.acquire()

        assertTrue(sleeps.isEmpty())
        assertEquals(1_500L, now)
    }
}
