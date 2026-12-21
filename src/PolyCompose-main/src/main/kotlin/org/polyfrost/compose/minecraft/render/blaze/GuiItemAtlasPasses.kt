package org.polyfrost.compose.minecraft.render.blaze

//? if >= 1.21.8 && < 26.1 {
/*import com.mojang.renderpearl.api.textures.GpuTexture
import com.mojang.renderpearl.api.textures.GpuTextureView
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap
import java.util.function.Consumer
import net.minecraft.client.gui.render.state.GuiItemRenderState
import net.minecraft.client.gui.render.state.GuiRenderState

// the item atlas is GuiRenderer's own fields here, so each size swaps in its own copy and reruns prepareItemElements
class GuiItemAtlasPasses(release: Consumer<Fields>) {
    class Fields {
        @JvmField
        var positions: MutableMap<Any, Any> = Object2ObjectOpenHashMap()

        @JvmField
        var atlas: GpuTexture? = null

        @JvmField
        var atlasView: GpuTextureView? = null

        @JvmField
        var depth: GpuTexture? = null

        @JvmField
        var depthView: GpuTextureView? = null

        @JvmField
        var x = 0

        @JvmField
        var y = 0
    }

    private val sizes = GuiItemSlotSizes({ Fields() }, release::accept)
    private val ready = ArrayList<GuiItemSlotSizes.Size<Fields>>(2)
    private var sized = false

    fun assign(renderState: GuiRenderState, guiScale: Int) {
        sized = sizes.assign(renderState, guiScale)
    }

    fun ready(): List<GuiItemSlotSizes.Size<Fields>> {
        ready.clear()
        if (!sized) return ready
        val all = sizes.all
        for (index in all.indices) {
            val size = all[index]
            if (size.items.isNotEmpty()) ready.add(size)
        }
        return ready
    }

    fun filter(consumer: Consumer<GuiItemRenderState>): Consumer<GuiItemRenderState> {
        val pass = current
        if (pass == null && !sized) return consumer
        return Consumer { item -> if (GuiItemSlotSizes.sizeOf(item) === pass) consumer.accept(item) }
    }

    fun endFrame() = sizes.endFrame()

    fun close() = sizes.close()

    companion object {
        @JvmField
        var current: GuiItemSlotSizes.Size<Fields>? = null

        private var currentState: Any? = null

        @JvmStatic
        fun begin(renderState: Any, size: GuiItemSlotSizes.Size<Fields>) {
            current = size
            currentState = renderState
        }

        @JvmStatic
        fun end() {
            current = null
            currentState = null
        }

        @JvmStatic
        fun identities(renderState: Any, original: Set<Any>): Set<Any> {
            val pass = current
            return if (pass != null && currentState === renderState) pass.items else original
        }
    }
}
*///?}
