@file:OptIn(InternalComposeUiApi::class)

package org.polyfrost.compose.minecraft.screen

import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.platform.PlatformPrefetchRequest
import androidx.compose.ui.platform.PlatformPrefetchRequestScope
import androidx.compose.ui.platform.PlatformPrefetchScheduler

internal class ScenePrefetchScheduler : PlatformPrefetchScheduler {
    private val high = ArrayDeque<PlatformPrefetchRequest>()
    private val low = ArrayDeque<PlatformPrefetchRequest>()
    private var deadline = 0L

    private val scope = object : PlatformPrefetchRequestScope {
        override fun availableTimeNanos(): Long = (deadline - System.nanoTime()).coerceAtLeast(0L)
    }

    override fun scheduleHighPriorityPrefetch(request: PlatformPrefetchRequest) {
        high.addLast(request)
    }

    override fun scheduleLowPriorityPrefetch(request: PlatformPrefetchRequest) {
        low.addLast(request)
    }

    val hasWork: Boolean get() = high.isNotEmpty() || low.isNotEmpty()

    fun run(budgetNanos: Long = FRAME_BUDGET_NANOS) {
        if (!hasWork) return
        deadline = System.nanoTime() + budgetNanos
        while (System.nanoTime() < deadline) {
            val queue = if (high.isNotEmpty()) high else low.takeIf { it.isNotEmpty() } ?: return
            if (with(queue.first()) { scope.execute() }) return
            queue.removeFirst()
        }
    }

    private companion object {
        const val FRAME_BUDGET_NANOS = 4_000_000L
    }
}
