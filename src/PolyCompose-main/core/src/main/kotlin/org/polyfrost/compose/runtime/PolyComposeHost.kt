package org.polyfrost.compose.runtime

import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.snapshots.Snapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.polyfrost.compose.host.HostErrors
import java.util.concurrent.atomic.AtomicBoolean

public class PolyComposeClock {
    private val clock = BroadcastFrameClock()
    private val effectErrors = CoroutineExceptionHandler { _, e ->
        if (e is VirtualMachineError) {
            val t = Thread.currentThread()
            t.uncaughtExceptionHandler.uncaughtException(t, e)
        } else {
            HostErrors.error("Compose effect failed; its composition stopped updating, other compositions are unaffected", e)
        }
    }
    private val scope = CoroutineScope(Dispatchers.Unconfined + clock + SupervisorJob() + effectErrors)

    private val live = mutableListOf<Recomposer>()
    private var retiredChanges = 0L
    private val lock = Any()

    internal fun newRecomposer(): Recomposer {
        val r = Recomposer(scope.coroutineContext)
        synchronized(lock) { live.add(r) }
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            try {
                r.runRecomposeAndApplyChanges()
            } catch (e: CancellationException) {
                throw e
            } catch (@Suppress("TooGenericExceptionCaught") e: Throwable) {
                if (e is VirtualMachineError) throw e
                HostErrors.error("Compose content failed and stopped updating; other compositions are unaffected", e)
            } finally {
                r.cancel()
                synchronized(lock) {
                    retiredChanges += r.changeCount
                    live.remove(r)
                }
            }
        }
        return r
    }

    private val inFrame = AtomicBoolean(false)

    public fun frame(nanos: Long = System.nanoTime(), notify: Boolean = true): Boolean {
        if (!inFrame.compareAndSet(false, true)) return false
        try {
            if (notify) Snapshot.sendApplyNotifications()
            val appliedBefore = changeCount
            clock.sendFrame(nanos)
            appliedChange = changeCount != appliedBefore
            return appliedChange
        } finally {
            inFrame.set(false)
        }
    }

    public var appliedChange: Boolean = false
        private set

    public val changeCount: Long
        get() = synchronized(lock) { retiredChanges + live.sumOf { it.changeCount } }
}

public object PolyComposeHost {
    public val huds: PolyComposeClock = PolyComposeClock()

    public val previews: PolyComposeClock = PolyComposeClock()

    public val notifications: PolyComposeClock = PolyComposeClock()

    public fun frame(nanos: Long = System.nanoTime()) {
        frameWithReport(nanos)
    }

    /**
     * Runs a frame like [frame] and reports whether composition content may have changed
     */
    public fun frameWithReport(nanos: Long = System.nanoTime()): Boolean = huds.frame(nanos)
}
