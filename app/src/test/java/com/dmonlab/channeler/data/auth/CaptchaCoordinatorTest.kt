package com.dmonlab.channeler.data.auth

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

@OptIn(ExperimentalCoroutinesApi::class)
class CaptchaCoordinatorTest {

    @Test
    fun waitCountsDownInBackgroundThenRequestsReloadAndBecomesReady() = runTest {
        val coordinator = CaptchaCoordinator(this)
        val request = CaptchaRequest(boardCode = "g", threadId = 123L)
        coordinator.start(request, onSolved = {})
        assertEquals(CaptchaPhase.LOADING, coordinator.session.value?.phase)

        coordinator.reportWait(300)
        var session = coordinator.session.value
        assertNotNull(session)
        assertEquals(CaptchaPhase.WAITING, session?.phase)
        assertEquals(300, session?.waitRemainingSeconds)

        advanceTimeBy(1_000L)
        runCurrent()
        assertEquals(299, coordinator.session.value?.waitRemainingSeconds)

        coordinator.minimize()
        assertTrue(coordinator.session.value?.minimized == true)

        advanceTimeBy(299_000L)
        runCurrent()
        session = coordinator.session.value
        assertEquals(CaptchaPhase.PREPARING, session?.phase)
        assertEquals(0, session?.waitRemainingSeconds)
        assertEquals(1, session?.reloadNonce)

        coordinator.reportPageReady()
        assertEquals(CaptchaPhase.READY, coordinator.session.value?.phase)
        coordinator.expand()
        assertEquals(false, coordinator.session.value?.minimized)
    }

    @Test
    fun activeChallengeClearsRefreshCooldownAndDoesNotReload() = runTest {
        val coordinator = CaptchaCoordinator(this)
        coordinator.start(CaptchaRequest("biz"), onSolved = {})
        coordinator.reportWait(25)
        assertEquals(CaptchaPhase.WAITING, coordinator.session.value?.phase)

        coordinator.reportPageReady()
        assertEquals(CaptchaPhase.READY, coordinator.session.value?.phase)
        assertEquals(0, coordinator.session.value?.waitRemainingSeconds)
        assertEquals(0, coordinator.session.value?.waitTotalSeconds)

        advanceTimeBy(30_000L)
        runCurrent()
        assertEquals(0, coordinator.session.value?.reloadNonce)
        assertEquals(CaptchaPhase.READY, coordinator.session.value?.phase)
    }

    @Test
    fun secondCaptchaQueuesBehindActiveAndIsPromotedAfterFirstIsSolved() = runTest {
        val coordinator = CaptchaCoordinator(this)
        var firstSolved = 0
        var secondSolved = 0
        val firstId = coordinator.start(CaptchaRequest("g"), onSolved = { firstSolved++ })
        val secondId = coordinator.start(CaptchaRequest("biz"), onSolved = { secondSolved++ })

        assertEquals(2, coordinator.sessions.value.size)
        assertEquals(firstId, coordinator.session.value?.id)
        assertEquals(CaptchaPhase.QUEUED, coordinator.sessions.value.last().phase)
        assertEquals(1, coordinator.sessions.value.count { !it.isQueued })

        coordinator.submitToken(CaptchaToken("c1", "r1"), firstId)
        assertEquals(1, firstSolved)
        assertEquals(0, secondSolved)
        assertEquals(secondId, coordinator.session.value?.id)
        assertEquals(CaptchaPhase.LOADING, coordinator.session.value?.phase)
        assertTrue(coordinator.session.value?.minimized == true)

        coordinator.submitToken(CaptchaToken("c2", "r2"), secondId)
        assertEquals(1, secondSolved)
        assertNull(coordinator.session.value)
        assertTrue(coordinator.sessions.value.isEmpty())
    }

    @Test
    fun cancellingQueuedCaptchaLeavesActiveCaptchaUntouched() = runTest {
        val coordinator = CaptchaCoordinator(this)
        val firstId = coordinator.start(CaptchaRequest("g"), onSolved = {})
        val secondId = coordinator.start(CaptchaRequest("biz"), onSolved = {})
        coordinator.cancel(secondId)
        assertEquals(firstId, coordinator.session.value?.id)
        assertEquals(listOf(firstId), coordinator.sessions.value.map { it.id })
    }

    @Test
    fun repeatedCooldownReportsDoNotResetActiveCountdown() = runTest {
        val coordinator = CaptchaCoordinator(this)
        coordinator.start(CaptchaRequest("g"), onSolved = {})
        coordinator.reportWait(30)
        advanceTimeBy(5_000L)
        runCurrent()
        coordinator.reportWait(30)
        assertEquals(25, coordinator.session.value?.waitRemainingSeconds)
    }

    @Test
    fun solvedTokenIsDeliveredOnceAndClearsSession() = runTest {
        val coordinator = CaptchaCoordinator(this)
        val delivered = mutableListOf<CaptchaToken>()
        coordinator.start(CaptchaRequest("g"), onSolved = { delivered += it })

        coordinator.submitToken(CaptchaToken("", ""))
        assertTrue(delivered.isEmpty())
        assertNotNull(coordinator.session.value)

        val token = CaptchaToken("challenge", "response")
        coordinator.submitToken(token)
        assertEquals(listOf(token), delivered)
        assertNull(coordinator.session.value)
    }

    @Test
    fun cancelInvokesCallbackAndClears() = runTest {
        val coordinator = CaptchaCoordinator(this)
        var cancelled = false
        coordinator.start(CaptchaRequest("g"), onSolved = {}, onCancel = { cancelled = true })
        coordinator.cancel()
        assertTrue(cancelled)
        assertNull(coordinator.session.value)
    }

    @Test
    fun cancellingQueuedSessionPreservesActiveCountdown() = runTest {
        val coordinator = CaptchaCoordinator(this)
        val firstId = coordinator.start(CaptchaRequest("g"), onSolved = {})
        coordinator.reportWait(10)
        val secondId = coordinator.start(CaptchaRequest("biz"), onSolved = {})

        coordinator.cancel(secondId)

        advanceTimeBy(3_000L)
        runCurrent()
        assertEquals(firstId, coordinator.session.value?.id)
        assertEquals(CaptchaPhase.WAITING, coordinator.session.value?.phase)
        assertEquals(7, coordinator.session.value?.waitRemainingSeconds)
    }

    @Test
    fun concurrentSubmitAndCancelInvokesAtMostOneCallback() = runTest {
        val coordinator = CaptchaCoordinator(this)
        repeat(50) {
            val callbacks = AtomicInteger(0)
            val id = coordinator.start(
                request = CaptchaRequest("g"),
                onSolved = { callbacks.incrementAndGet() },
                onCancel = { callbacks.incrementAndGet() },
            )
            val gate = CountDownLatch(1)
            val t1 = thread {
                gate.await()
                coordinator.submitToken(CaptchaToken("c", "r"), id)
            }
            val t2 = thread {
                gate.await()
                coordinator.cancel(id)
            }
            gate.countDown()
            t1.join(2_000L)
            t2.join(2_000L)
            assertEquals(1, callbacks.get())
            assertNull(coordinator.session.value)
        }
    }
}
