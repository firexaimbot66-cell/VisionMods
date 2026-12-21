package org.polyfrost.compose.minecraft.render.blaze

//? if >= 26.1 {
import net.minecraft.client.gui.render.GuiItemAtlas
import net.minecraft.client.renderer.state.gui.GuiItemRenderState
import net.minecraft.client.renderer.state.gui.GuiRenderState
import org.slf4j.LoggerFactory

class GuiItemAtlasSizes(private val factory: Factory) {
    fun interface Factory {
        fun create(textureSize: Int, slotTextureSize: Int): GuiItemAtlas
    }

    private class Sized {
        var atlas: GuiItemAtlas? = null
    }

    private val sizes = GuiItemSlotSizes({ Sized() }) { it.atlas?.close() }
    private var warned = false

    fun prepare(renderState: GuiRenderState, guiScale: Int) {
        if (!sizes.assign(renderState, guiScale)) return
        val all = sizes.all
        for (index in all.indices) {
            val size = all[index]
            val sized = size.holder ?: continue
            val items = size.items
            if (items.isEmpty()) continue
            val atlas = sized.atlas
            if (atlas != null && atlas.tryPrepareFor(items)) continue
            val textureSize = GuiItemAtlas.computeTextureSizeFor(size.slotSize, items.size)
            if (atlas != null && atlas.textureSize() == textureSize) {
                if (!warned) {
                    warned = true
                    LOG.warn("Too many {} px GUI items ({}) for one atlas, the rest are drawn at vanilla's size", size.slotSize, items.size)
                }
                continue
            }
            atlas?.close()
            sized.atlas = factory.create(textureSize, size.slotSize)
        }
    }

    fun atlasFor(item: GuiItemRenderState): GuiItemAtlas? = (GuiItemSlotSizes.sizeOf(item)?.holder as Sized?)?.atlas

    fun endFrame() {
        val all = sizes.all
        for (index in all.indices) all[index].holder?.atlas?.endFrame()
        sizes.endFrame()
    }

    fun close() = sizes.close()

    private companion object {
        private val LOG = LoggerFactory.getLogger("PolyCompose/ItemIcons")
    }
}
//?}
