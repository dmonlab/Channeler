package com.dmonlab.channeler.ui.theme

import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.SpringSpec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MotionSpecsTest {

    @Test
    fun snappySpringScalesStiffnessWithSpeedSquared() {
        val normal = MotionSpecs(enabled = true, speed = 1f).snappy<Float>()
        assertTrue(normal is SpringSpec<*>)
        val normalSpring = normal as SpringSpec<Float>
        assertEquals(0.72f, normalSpring.dampingRatio, 0.0001f)
        assertEquals(1400f, normalSpring.stiffness, 0.01f)

        val fast = MotionSpecs(enabled = true, speed = 2f).snappy<Float>() as SpringSpec<Float>
        assertEquals(normalSpring.dampingRatio, fast.dampingRatio, 0.0001f)
        assertEquals(normalSpring.stiffness * 4f, fast.stiffness, 0.01f)

        val slow = MotionSpecs(enabled = true, speed = 0.5f).snappy<Float>() as SpringSpec<Float>
        assertEquals(normalSpring.stiffness * 0.25f, slow.stiffness, 0.01f)
    }

    @Test
    fun emphasizedSmoothAndQuickSpringsAreDistinct() {
        val specs = MotionSpecs(enabled = true, speed = 1f)
        val emphasized = specs.emphasized<Float>() as SpringSpec<Float>
        val smooth = specs.smooth<Float>() as SpringSpec<Float>
        val quick = specs.quick<Float>() as SpringSpec<Float>

        assertEquals(0.82f, emphasized.dampingRatio, 0.0001f)
        assertEquals(1f, smooth.dampingRatio, 0.0001f)
        assertEquals(0.68f, quick.dampingRatio, 0.0001f)
        assertNotEquals(emphasized.stiffness, smooth.stiffness)
        assertNotEquals(smooth.stiffness, quick.stiffness)
        // Emphasized overlays are slower than snappy spatial controls.
        val snappy = specs.snappy<Float>() as SpringSpec<Float>
        assertTrue(emphasized.stiffness < snappy.stiffness)
    }

    @Test
    fun disabledAnimationsResolveEverySpecInstantly() {
        val off = MotionSpecs(enabled = false, speed = 2f)
        assertTrue(off.snappy<Float>() is SnapSpec<*>)
        assertTrue(off.emphasized<Float>() is SnapSpec<*>)
        assertTrue(off.smooth<Float>() is SnapSpec<*>)
        assertTrue(off.quick<Float>() is SnapSpec<*>)
        assertTrue(off.fade<Float>() is SnapSpec<*>)
        assertEquals(0, off.durationMillis(220))
        assertEquals(0L, off.durationMillis(220L))
    }

    @Test
    fun durationsRespectSpeedMultiplierAndSanitization() {
        val normal = MotionSpecs(enabled = true, speed = 1f)
        assertEquals(220, normal.durationMillis(220))
        assertEquals(220L, normal.durationMillis(220L))

        assertEquals(110, MotionSpecs(enabled = true, speed = 2f).durationMillis(220))
        assertEquals(440, MotionSpecs(enabled = true, speed = 0.5f).durationMillis(220))

        // Out-of-range speeds are clamped to the configured bounds (max 2x / min 0.5x).
        assertEquals(110, MotionSpecs(enabled = true, speed = 99f).durationMillis(220))
        assertEquals(440, MotionSpecs(enabled = true, speed = 0.01f).durationMillis(220))
    }

    @Test
    fun copyRecomputesSpeedResolutionInsteadOfReusingCachedValue() {
        // The resolved speed is precomputed once per instance; copying to a different speed
        // must resolve the new value rather than retaining the original instance's cache.
        val base = MotionSpecs(enabled = true, speed = 2f)
        assertEquals(110, base.durationMillis(220))

        val copied = base.copy(speed = 1f)
        assertEquals(220, copied.durationMillis(220))

        val copiedFast = base.copy(speed = 2f)
        assertEquals(110, copiedFast.durationMillis(220))
    }
}
