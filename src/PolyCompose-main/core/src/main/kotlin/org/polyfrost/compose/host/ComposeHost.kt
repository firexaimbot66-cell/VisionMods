package org.polyfrost.compose.host

import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean

public object ComposeHost {
    @JvmStatic
    public val gameInput: MutableList<GameInputLayer> = CopyOnWriteArrayList()

    @JvmStatic
    public val overlays: MutableList<OverlayRenderer> = CopyOnWriteArrayList()

    @JvmStatic
    public val fontListeners: MutableList<Runnable> = CopyOnWriteArrayList()

    @JvmStatic
    public val legacyInput: MutableList<LegacyInputObserver> = CopyOnWriteArrayList()

    private val framerateRequests: MutableList<IntArray> = CopyOnWriteArrayList()

    @Volatile
    private var guiScaleProviders: Array<GuiScaleProvider> = emptyArray()

    @JvmStatic
    public fun addGameInput(layer: GameInputLayer): AutoCloseable = register(gameInput, layer)

    @JvmStatic
    public fun addOverlay(overlay: OverlayRenderer): AutoCloseable = register(overlays, overlay)

    @JvmStatic
    public fun onFontsChanged(listener: Runnable): AutoCloseable = register(fontListeners, listener)

    @JvmStatic
    public fun addLegacyInput(observer: LegacyInputObserver): AutoCloseable = register(legacyInput, observer)

    @JvmStatic
    public fun requestFramerate(limit: Int): AutoCloseable = register(framerateRequests, intArrayOf(limit))

    @JvmStatic
    public fun requestedFramerate(): Int? = framerateRequests.maxOfOrNull { it[0] }

    @JvmStatic
    public fun overrideGuiScale(provider: GuiScaleProvider): AutoCloseable {
        synchronized(this) { guiScaleProviders += provider }
        val open = AtomicBoolean(true)
        return AutoCloseable {
            if (open.compareAndSet(true, false)) {
                synchronized(this) {
                    val providers = guiScaleProviders
                    val index = providers.indexOfLast { it === provider }
                    if (index >= 0) guiScaleProviders = providers.filterIndexed { i, _ -> i != index }.toTypedArray()
                }
            }
        }
    }

    @JvmStatic
    public fun guiScaleOverride(): Float {
        val providers = guiScaleProviders
        var i = providers.size - 1
        while (i >= 0) {
            val provider = providers[i--]
            val scale = HostCallbacks.call(provider, "GuiScaleProvider.guiScale", 0f) { provider.guiScale() }
            if (scale > 0f && scale.isFinite()) return scale
        }
        return 0f
    }

    private fun <T> register(list: MutableList<T>, element: T): AutoCloseable {
        list += element
        val open = AtomicBoolean(true)
        return AutoCloseable { if (open.compareAndSet(true, false)) list.remove(element) }
    }
}
