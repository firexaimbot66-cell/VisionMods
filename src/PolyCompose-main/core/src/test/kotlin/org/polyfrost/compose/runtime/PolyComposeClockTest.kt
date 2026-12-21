package org.polyfrost.compose.runtime

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.snapshots.Snapshot
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class PolyComposeClockTest {
    @Test
    fun failingCompositionDoesNotStopOthers() {
        val clock = PolyComposeClock()
        val tick = mutableIntStateOf(0)
        var healthySeen = -1
        val healthy = PolyComposeRuntime(clock)
        val broken = PolyComposeRuntime(clock)
        healthy.setContent {
            val v = tick.intValue
            SideEffect { healthySeen = v }
        }
        broken.setContent {
            check(tick.intValue != 1) { "boom" }
        }

        for (i in 1..3) {
            Snapshot.withMutableSnapshot { tick.intValue = i }
            clock.frame()
            assertEquals(i, healthySeen)
        }

        healthy.dispose()
        broken.dispose()
    }

    @Test
    fun failingEffectIsReportedNotUncaught() {
        val thread = Thread.currentThread()
        val original = thread.uncaughtExceptionHandler
        val uncaught = mutableListOf<Throwable>()
        thread.uncaughtExceptionHandler = Thread.UncaughtExceptionHandler { _, e -> uncaught.add(e) }
        try {
            val clock = PolyComposeClock()
            val tick = mutableIntStateOf(0)
            var healthySeen = -1
            val healthy = PolyComposeRuntime(clock)
            val broken = PolyComposeRuntime(clock)
            healthy.setContent {
                val v = tick.intValue
                SideEffect { healthySeen = v }
            }
            broken.setContent {
                val v = tick.intValue
                LaunchedEffect(v) { check(v != 1) { "effect boom" } }
            }

            for (i in 1..3) {
                Snapshot.withMutableSnapshot { tick.intValue = i }
                clock.frame()
                assertEquals(i, healthySeen)
            }
            assertTrue(uncaught.isEmpty(), "uncaught: $uncaught")

            healthy.dispose()
            broken.dispose()
        } finally {
            thread.uncaughtExceptionHandler = original
        }
    }

    @Test
    fun fatalErrorReachesUncaughtHandler() {
        val thread = Thread.currentThread()
        val original = thread.uncaughtExceptionHandler
        val uncaught = mutableListOf<Throwable>()
        thread.uncaughtExceptionHandler = Thread.UncaughtExceptionHandler { _, e -> uncaught.add(e) }
        try {
            val clock = PolyComposeClock()
            val tick = mutableIntStateOf(0)
            val broken = PolyComposeRuntime(clock)
            broken.setContent {
                if (tick.intValue == 1) throw StackOverflowError("fatal")
            }

            Snapshot.withMutableSnapshot { tick.intValue = 1 }
            clock.frame()
            assertTrue(uncaught.any { it is StackOverflowError }, "uncaught: $uncaught")

            broken.dispose()
        } finally {
            thread.uncaughtExceptionHandler = original
        }
    }
}
