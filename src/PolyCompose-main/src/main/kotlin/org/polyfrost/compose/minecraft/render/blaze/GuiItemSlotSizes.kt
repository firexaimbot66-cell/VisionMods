package org.polyfrost.compose.minecraft.render.blaze

//? if >= 1.21.8 {
import com.mojang.blaze3d.systems.RenderSystem
import java.util.function.Consumer
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.sqrt
import org.polyfrost.compose.minecraft.platform.HostEvents

//? if >= 26.1 {
import net.minecraft.client.renderer.state.gui.GuiItemRenderState
import net.minecraft.client.renderer.state.gui.GuiRenderState
//?} else {
/*import net.minecraft.client.gui.render.state.GuiItemRenderState
import net.minecraft.client.gui.render.state.GuiRenderState
*///?}

//? if >= 26.2 {
import com.mojang.renderpearl.api.GpuFormat
//?}

// like Argentum, a size only gets an atlas once wanted for SETTLE_TICKS ticks, so short scale animations don't make one
class GuiItemSlotSizes<H : Any>(private val create: (Int) -> H, private val release: (H) -> Unit) {
    class Size<H : Any> internal constructor(val slotSize: Int) {
        var holder: H? = null
            internal set

        val items = HashSet<Any>()
        internal var wanted = false
        internal var reserved = false
        internal var used = false
        internal var wantedTicks = 0
        internal var lastTick = -1L
        internal var usedAt = 0L
    }

    private val sizes = ArrayList<Size<H>>(2)
    private var guiScale = 0
    private var maxSlot = 0
    private var sized = false

    private val assign = Consumer<GuiItemRenderState> { item ->
        val size = pick(item) ?: return@Consumer
        tintState(item).`polycompose$setSize`(size)
        size.items.add(item.itemStackRenderState().modelIdentity)
        sized = true
    }

    val all: List<Size<H>> get() = sizes

    fun assign(renderState: GuiRenderState, guiScale: Int): Boolean {
        for (index in sizes.indices) sizes[index].items.clear()
        sized = false
        if (renderState.itemModelIdentities.isEmpty()) return false
        if (guiScale != this.guiScale) {
            close()
            this.guiScale = guiScale
        }
        if (maxSlot == 0) maxSlot = minOf(MAX_SLOT, maxTextureSize())
        if (tickHook == null) tickHook = HostEvents.onClientTick { ticks++ }
        renderState.forEachItem(assign)
        return sized
    }

    private fun pick(item: GuiItemRenderState): Size<H>? {
        if (item.oversizedItemBounds() != null) return null
        val reserved = toSlot(tintState(item).`polycompose$reservePx`())
        if (reserved != 0) want(reserved).also { it.reserved = true; it.used = true }
        val wanted = slotSize(item)
        if (wanted == 0) return null
        val target = if (reserved >= wanted) reserved else wanted
        want(target)
        var best: Size<H>? = null
        for (index in sizes.indices) {
            val size = sizes[index]
            if (size.holder != null && size.slotSize <= target && (best == null || size.slotSize > best.slotSize)) best = size
        }
        best?.used = true
        return best
    }

    private fun want(slotSize: Int): Size<H> {
        for (index in sizes.indices) {
            val size = sizes[index]
            if (size.slotSize == slotSize) return size.also { it.wanted = true }
        }
        return Size<H>(slotSize).also { it.wanted = true; sizes.add(it) }
    }

    fun endFrame() {
        if (sizes.isEmpty()) return
        val now = System.nanoTime()
        for (index in sizes.indices.reversed()) {
            val size = sizes[index]
            val holder = size.holder
            if (holder == null) {
                if (!size.wanted) {
                    sizes.removeAt(index)
                    continue
                }
                if (size.lastTick != ticks) {
                    size.lastTick = ticks
                    size.wantedTicks++
                }
                if (size.reserved || size.wantedTicks > SETTLE_TICKS) {
                    size.holder = create(size.slotSize)
                    size.usedAt = now
                }
            } else if (size.used) {
                size.usedAt = now
            } else if (now - size.usedAt > UNUSED_NS) {
                release(holder)
                sizes.removeAt(index)
                continue
            }
            size.wanted = false
            size.reserved = false
            size.used = false
        }
    }

    fun close() {
        for (index in sizes.indices) sizes[index].holder?.let(release)
        sizes.clear()
    }

    private fun slotSize(item: GuiItemRenderState): Int {
        val pose = item.pose()
        val scale = max(sqrt(pose.m00() * pose.m00() + pose.m01() * pose.m01()), sqrt(pose.m10() * pose.m10() + pose.m11() * pose.m11()))
        return toSlot(DEFAULT_SIZE * guiScale * scale)
    }

    private fun toSlot(wanted: Float): Int {
        val base = DEFAULT_SIZE * guiScale
        if (!wanted.isFinite() || wanted <= base + EPSILON) return 0
        val size = (ceil(wanted / STEP - EPSILON).toInt() * STEP).coerceAtMost(maxSlot)
        return if (size > base) size else 0
    }

    private fun maxTextureSize(): Int {
        //? if >= 26.2 {
        return RenderSystem.getDevice().deviceInfo.limits().maxTextureSizeForFormat(GpuFormat.RGBA8_UNORM)
        //?} else
        //return RenderSystem.getDevice().maxTextureSize
    }

    companion object {
        fun sizeOf(item: Any): Size<*>? = tintState(item).`polycompose$size`()

        private fun tintState(item: Any): GuiItemTintState = item as GuiItemTintState

        private var ticks = 0L
        private var tickHook: AutoCloseable? = null
        private const val DEFAULT_SIZE = 16
        private const val STEP = 16
        private const val MAX_SLOT = 512
        private const val EPSILON = 1e-3f
        private const val SETTLE_TICKS = 10
        private const val UNUSED_NS = 10_000_000_000L
    }
}
//?}
