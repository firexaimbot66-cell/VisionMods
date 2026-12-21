package org.polyfrost.compose.minecraft.render.gl

import androidx.compose.runtime.snapshots.SnapshotStateObserver
import com.mojang.blaze3d.pipeline.RenderTarget
import net.minecraft.client.Minecraft
//? if >= 26.4 {
import com.mojang.renderpearl.api.textures.GpuSampler
import net.minecraft.client.gui.GuiPipeline
import net.minecraft.client.renderer.texture.ExternalTextureProvider
import net.minecraft.client.renderer.texture.TextureHandle
//?} else
//import net.minecraft.client.renderer.texture.AbstractTexture
import org.lwjgl.opengl.GL11
import org.polyfrost.compose.host.ComposeHost
import org.polyfrost.compose.host.HostCallbacks
import org.polyfrost.compose.host.HostErrors
import org.polyfrost.compose.host.HostMessages
import org.polyfrost.compose.host.OverlayRenderer
import org.polyfrost.compose.minecraft.platform.McScreens
import org.polyfrost.compose.minecraft.platform.McWindow
import org.polyfrost.compose.minecraft.profile.ProfilerHooks
import org.polyfrost.compose.minecraft.render.GpuBackend
import org.polyfrost.compose.minecraft.render.RenderTargetFbo
import org.polyfrost.compose.profile.FrameProfiler
import org.polyfrost.compose.profile.ProfileHost
import org.polyfrost.compose.profile.ProfilePhase
import org.polyfrost.compose.profile.measure
import org.polyfrost.compose.profile.within
import org.polyfrost.compose.render.RenderContext
import org.slf4j.LoggerFactory

//? if >= 26.2 {
import com.mojang.renderpearl.api.GpuFormat
//?}

//? if >= 26.1 {
import com.mojang.renderpearl.api.textures.FilterMode
//?}

//? if >= 1.21.8 {
import com.mojang.renderpearl.api.textures.GpuTextureView
//?}

//? if >= 1.21.5 {
import com.mojang.renderpearl.api.textures.GpuTexture
import net.minecraft.client.renderer.pipeline.RenderPipelines
//?}

//? if >= 1.21.4 {
import net.minecraft.resources.Identifier
//?}

//? if > 1.8.9 {
import com.mojang.blaze3d.pipeline.TextureTarget
import com.mojang.blaze3d.systems.RenderSystem
import net.minecraft.client.gui.GuiGraphicsExtractor
import org.polyfrost.compose.minecraft.mc.McItemAtlas
//?}

//? if < 1.21.5 {
/*import com.mojang.blaze3d.platform.GlStateManager
*///?}

//? if < 1.21.4 {
/*import net.minecraft.server.packs.resources.ResourceManager
*///?}

//? if < 1.21.5 && > 1.8.9 {
/*import com.mojang.blaze3d.vertex.BufferUploader
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.blaze3d.vertex.Tesselator
import com.mojang.blaze3d.vertex.VertexFormat
import net.minecraft.client.renderer.GameRenderer
import net.minecraft.resources.ResourceLocation
*///?}

//? if > 1.8.9 && < 1.21.8
//import net.minecraft.client.gui.screens.Screen

//? if < 1.21.8
//import org.polyfrost.compose.minecraft.render.withGuiProjection

//? if = 1.8.9 {
/*import org.lwjgl.opengl.GL30
import net.minecraft.client.render.platform.GLX
import org.polyfrost.compose.minecraft.compat.ArgentumFramebuffer
*///?}

//? if > 1.8.9 {
typealias GuiDraw = (GuiGraphicsExtractor) -> Unit
//?} else
//typealias GuiDraw = () -> Unit

object GlHost {
    private val LOG = LoggerFactory.getLogger(GlHost::class.java)

    private val client get() = Minecraft.getInstance()

    @JvmStatic
    val isVulkanModInstalled: Boolean
        get() = GpuBackend.isVulkanMod

    @JvmField
    //? if = 1.21.1 {
    /*val vanillaPipeline = isVulkanModInstalled
    *///?} else
    val vanillaPipeline = false

    @JvmField
    //? if >= 1.21.8 {
    val legacyGl = false
    //?} else
    //val legacyGl = vanillaPipeline || !isVulkanModInstalled

    @JvmOverloads
    fun unavailableReason(messages: HostMessages = HostMessages.Default): String? {
        //? if >= 1.21.8 {
        return null
        //?} else {
        /*if (legacyGl) return null
        return messages.vulkanModUnsupported
        *///?}
    }

    private val gl = StoredGLState()

    //? if >= 1.21.5 {
    //? if >= 26.4 {
    private class HudGpuTexture(var view: GpuTextureView) : TextureHandle {
        override fun textureView() = view
        override fun sampler(): GpuSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)
    }
    //?} else {
    /*private class HudGpuTexture : AbstractTexture() {
        fun setGpuTexture(t: GpuTexture?) {
            this.texture = t
        }

        fun setGpuTextureView(v: GpuTextureView?) {
            this.textureView = v
            //? if >= 26.1 {
            this.sampler = RenderSystem.getSamplerCache()
                .getClampToEdge(FilterMode.LINEAR)
            //? }
        }

        override fun close() {
            this.texture = null
            this.textureView = null
        }
    }
    *///?}
    //?} elif > 1.8.9 {
    /*private class HudGlTexture : AbstractTexture() {
        fun setGlTexId(id: Int) { this.id = id }
        override fun load(manager: ResourceManager) {}
        override fun close() { this.id = -1 }
    }
    *///? }

    private val hudLayers = ArrayList<HudLayer>(2)
    private val hud = HudLayer("hud_skia").also { hudLayers.add(it) }

    fun newHudLayer(): HudLayer = HudLayer("hud_skia_${hudLayers.size}").also { hudLayers.add(it) }

    //? if > 1.8.9 {
    fun blitHud(guiGraphics: GuiGraphicsExtractor) = hud.blit(guiGraphics)
    //?} else
    //fun blitHud() = hud.blit()

    fun drawHudGl(draw: (RenderContext, RenderContext?) -> Unit): Boolean = hud.draw(draw)

    private var glScreen: ((RenderContext) -> Unit)? = null
    private var glScreenDirty = false
    private var glBlurAlpha = 0f
    private var glBackdrop = false
    private var glBeneath: ((RenderContext) -> Unit)? = null
    private var glUnderlay: GuiDraw? = null
    private var screenFrame: GlRenderer? = null
    private var beneathFrame: GlRenderer? = null
    private var glScreenProfile: ProfileHost? = null

    fun screen(
        dirty: Boolean,
        blurAlpha: Float,
        underlay: GuiDraw?,
        backdrop: Boolean = false,
        beneath: ((RenderContext) -> Unit)? = null,
        paint: (RenderContext) -> Unit,
    ) {
        glScreen = paint
        glScreenProfile = FrameProfiler.active
        glBlurAlpha = blurAlpha
        glBackdrop = backdrop
        glBeneath = beneath
        glUnderlay = underlay
        if (dirty) glScreenDirty = true
        //? if > 1.8.9 && < 1.21.8
        //if (drawingCover) drawCoveredScreen()
    }

    private var drawnBeforeBlit = false

    /** Whether this frame's screen was blurred, so a blurred copy from an earlier frame is never shown */
    var backdropFresh = false
        private set

    /**
     * Whether vanilla GUI can be drawn between the blur and the OneConfig screen, which the fallback below
     * can't do since it draws after the blit
     */
    var drawsGuiOverScreen = true
        private set

    //? if < 1.21.8 {
    /*private var drawingGui = false

    var drawingCover = false
        private set

    var coverPainted = false
        private set

    //? if > 1.8.9 {
    var coverScreen: Screen? = null

    private var deferredCover: Screen? = null
    private var coverMouseX = 0
    private var coverMouseY = 0
    private var coverDelta = 0f
    private var coverFbo = 0
    private var guiFlush: (() -> Unit)? = null

    fun deferCover(screen: Screen, mouseX: Int, mouseY: Int, delta: Float): Boolean {
        if (drawingGui || !drawsGuiOverScreen || screen !== coverScreen || McScreens.current() !== screen) return false
        deferredCover = screen
        coverMouseX = mouseX
        coverMouseY = mouseY
        coverDelta = delta
        return true
    }

    private fun drawCover(fbo: Int) {
        val screen = deferredCover ?: return
        deferredCover = null
        if (!drawsGuiOverScreen) return
        coverFbo = fbo
        drawingCover = true
        try {
            //~ if >= 1.21.10 'renderWithTooltip' -> 'renderWithTooltipAndSubtitles'
            drawGui { screen.renderWithTooltipAndSubtitles(it, coverMouseX, coverMouseY, coverDelta) }
        } finally {
            drawingCover = false
        }
    }

    private fun drawCoveredScreen() {
        val paint = glScreen ?: return
        val profile = glScreenProfile
        glScreen = null
        glScreenProfile = null
        guiFlush?.invoke()
        coverPainted = true
        isolated { profile.within { drawScreen(coverFbo, paint) } }
    }
    //?}
    *///?}

    // VulkanMod also draws here: before 0.5.3 it submits the frame right before Window.updateDisplay
    fun drawBeforeBlit() {
        if (!legacyGl) return
        drawnBeforeBlit = true
        presentHookSeen = true
        //? if = 1.8.9 {
        /*draw(mainDrawFbo())
        *///?} elif < 1.21.8 {
        /*draw(RenderTargetFbo.getFboId(client.mainRenderTarget))
        *///?}
    }

    //? if = 1.8.9 {
    /*fun mainDrawFbo(): Int = if (GLX.useFbo() && !ArgentumFramebuffer.isRenderingDirect) client.mainRenderTarget.frameBufferId else 0

    fun boundDrawFbo(): Int = GlFbo.binding(GL30.GL_DRAW_FRAMEBUFFER)

    fun flushLegacyBatches() {
        GlStateManager.pushMatrix()
        GlStateManager.popMatrix()
    }

    private val detachedGl = StoredGLState(exact = true)

    fun paintDetached(fbo: Int, w: Int, h: Int, cached: GlRenderer?, spare: GlRenderer?, paint: (RenderContext) -> Unit): GlRenderer? =
        try {
            paintGl(fbo, w, h, cached, spare, true, null, paint, detachedGl)
        } catch (e: VirtualMachineError) {
            throw e
        } catch (e: Throwable) {
            HostErrors.warn("GlHost.paintDetached() error", e)
            null
        }
    *///?}

    fun drawAtPresent() {
        if (drawnBeforeBlit) {
            drawnBeforeBlit = false
            return
        }
        if (legacyGl && !presentHookSeen && !presentFallbackReported && ++presentFallbacks >= PRESENT_FALLBACK_FRAMES) {
            presentFallbackReported = true
            LOG.warn("GlHost: the pre-blit hook never ran; drawing PolyCompose UI at buffer swap, so it will be missing from screenshots and recordings")
        }
        draw(0)
    }

    private var presentHookSeen = false
    private var presentFallbacks = 0
    private var presentFallbackReported = false

    private fun draw(fbo: Int) {
        if (!legacyGl) return
        drawsGuiOverScreen = drawnBeforeBlit
        //? if > 1.8.9 && < 1.21.8 {
        /*drawCover(fbo)
        val paint = glScreen
        val covered = coverPainted
        coverPainted = false
        if (paint == null && !covered) {
        *///?} else {
        val paint = glScreen
        if (paint == null) {
        //?}
            screenFrame = null
            beneathFrame = null
            backdropFresh = false
            GlEffects.takeGameFrameDemand()
            if (++idleFrames == EFFECT_IDLE_RELEASE_FRAMES) {
                GlBlur.release()
                GlGlass.release()
            }
        } else {
            idleFrames = 0
        }
        overlayFrame++
        collectOverlays()
        val sweep = overlayFrame % OVERLAY_SWEEP_FRAMES == 0L && overlayPasses.isNotEmpty()
        if (paint != null || shownOverlays.isNotEmpty() || sweep) isolated {
            if (paint != null) {
                val profile = glScreenProfile
                glScreen = null
                glScreenProfile = null
                profile.within { drawScreen(fbo, paint) }
            }
            for (i in shownOverlays.indices) drawOverlay(fbo, shownOverlays[i], shownPasses[i])
            if (sweep) sweepOverlays()
        }
        shownOverlays.clear()
        shownPasses.clear()
    }

    //? if < 1.21.8 {
    /*private fun drawGui(draw: GuiDraw) {
        val wasDrawingGui = drawingGui
        drawingGui = true
        //? if > 1.8.9
        val previousFlush = guiFlush
        try {
            withGuiProjection(McWindow.guiWidth(), McWindow.guiHeight()) {
                // depth left by the GUI pass would hide this behind HUD elements
                client.mainRenderTarget.bindWrite(true)
                //? if > 1.8.9 {
                /*GlStateManager._clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX)
                *///?} else
                //GlStateManager.clear(GL11.GL_DEPTH_BUFFER_BIT)
                //? if > 1.8.9 {
                val graphics = GuiGraphicsExtractor(client, client.renderBuffers().bufferSource())
                guiFlush = graphics::flush
                draw(graphics)
                graphics.flush()
                //?} else
                //draw()
                client.mainRenderTarget.unbindWrite()
            }
        } catch (e: Throwable) {
            HostErrors.warn("GlHost.drawGui() error", e)
        } finally {
            drawingGui = wasDrawingGui
            //? if > 1.8.9
            guiFlush = previousFlush
        }
    }
    *///?}

    private class OverlayPass {
        var renderer: GlRenderer? = null
        var vbo: GlProgram.Vbo? = null
        var drawOwner: OverlayRenderer? = null
        var draw: ((RenderContext) -> Unit)? = null
        var shown = false
        var seenAt = 0L
        var drawnAt = 0L

        fun release() {
            renderer = null
            vbo?.let(GlProgram::release)
            vbo = null
            drawOwner = null
            draw = null
        }
    }

    private val overlayPasses = HashMap<OverlayRenderer, OverlayPass>()
    private val shownOverlays = ArrayList<OverlayRenderer>()
    private val shownPasses = ArrayList<OverlayPass>()
    private var overlayFrame = 0L
    private var idleFrames = 0

    private fun collectOverlays() {
        val overlays = ComposeHost.overlays
        if (overlays.isEmpty()) return
        val hidden = guiHidden()
        var i = 0
        while (i < overlays.size) {
            val overlay = overlays[i++]
            val pass = overlayPasses.getOrPut(overlay, ::OverlayPass)
            pass.seenAt = overlayFrame
            if (HostCallbacks.isDisabled(overlay)) continue
            val show = HostCallbacks.call(overlay, "OverlayRenderer.visible", false) {
                overlay.visible && (!hidden || overlay.showWhenGuiHidden)
            }
            if (!show) {
                pass.shown = false
                continue
            }
            shownOverlays.add(overlay)
            shownPasses.add(pass)
        }
    }

    private fun drawOverlay(fbo: Int, overlay: OverlayRenderer, pass: OverlayPass) {
        val w = McWindow.viewportWidth()
        val h = McWindow.viewportHeight()
        val gw = McWindow.guiWidth()
        if (w <= 0 || h <= 0 || gw <= 0) return
        val first = !pass.shown
        pass.shown = false
        val changed = HostCallbacks.call<Boolean?>(overlay, "OverlayRenderer.prepare", null) {
            overlay.prepare(gw.toFloat(), McWindow.guiHeight().toFloat())
        } ?: return
        val profile = if (FrameProfiler.enabled) ProfilerHooks.overlayHost(overlay) else null
        val previous = pass.renderer
        pass.renderer = null
        val drawn = profile.within {
            HostCallbacks.call<Unit?>(overlay, "OverlayRenderer.draw", null) {
                val cached = previous?.takeUnless { changed || first || !it.matches(w, h, gw) || it.stale() }
                val vbo = pass.vbo ?: GlProgram.retain().also { pass.vbo = it }
                val draw = pass.draw?.takeIf { pass.drawOwner === overlay } ?: (overlay::draw).also {
                    pass.draw = it
                    pass.drawOwner = overlay
                }
                pass.renderer = paintGl(fbo, w, h, cached, previous, false, vbo, draw)
            }
        }
        if (drawn == null) return
        pass.shown = true
        pass.drawnAt = overlayFrame
    }

    private fun sweepOverlays() {
        val it = overlayPasses.entries.iterator()
        while (it.hasNext()) {
            val pass = it.next().value
            val removed = pass.seenAt != overlayFrame
            if (removed || overlayFrame - pass.drawnAt > OVERLAY_RELEASE_FRAMES) pass.release()
            if (removed) it.remove()
        }
    }

    private fun drawScreen(fbo: Int, paint: (RenderContext) -> Unit) {
        glBeneath?.let { beneath -> beneathFrame = drawGl(fbo, null, beneathFrame, draw = beneath) }
        val demand = GlEffects.takeGameFrameDemand()
        val wanted = glBlurAlpha > 0f || glBackdrop || demand || screenFrame?.usesGameFrame == true
        val fresh = wanted && !vanillaPipeline && drawBlur(fbo, glBlurAlpha)
        if (fresh != backdropFresh) glScreenDirty = true
        backdropFresh = fresh
        //? if < 1.21.8
        //if (drawsGuiOverScreen) glUnderlay?.let { gl.restored { drawGui(it) } }
        val reuse = screenFrame?.takeUnless { glScreenDirty }
        glScreenDirty = false
        screenFrame = drawGl(fbo, reuse, screenFrame, true, paint)
    }

    private inline fun isolated(block: () -> Unit) {
        if (vanillaPipeline) return block()
        gl.capture()
        try {
            block()
        } finally {
            gl.restore()
        }
    }

    private fun drawBlur(fbo: Int, alpha: Float): Boolean {
        val w = McWindow.viewportWidth()
        val h = McWindow.viewportHeight()
        if (w <= 0 || h <= 0) return false
        gl.capture()
        try {
            GlBlur.draw(fbo, w, h, alpha, client.isPaused)
            return true
        } catch (e: Throwable) {
            HostErrors.warn("GlHost.drawBlur() error", e)
            return false
        } finally {
            gl.restore()
        }
    }

    private fun drawGl(fbo: Int, cached: GlRenderer?, spare: GlRenderer? = null, kept: Boolean = false, draw: (RenderContext) -> Unit): GlRenderer? =
        try {
            paintGl(fbo, cached, spare, kept, null, draw)
        } catch (e: VirtualMachineError) {
            throw e
        } catch (e: Throwable) {
            HostErrors.warn("GlHost.drawGl() error", e)
            null
        }

    private fun paintGl(
        fbo: Int, cached: GlRenderer?, spare: GlRenderer?, kept: Boolean = false, vbo: GlProgram.Vbo? = null, draw: (RenderContext) -> Unit,
    ): GlRenderer? {
        val w = McWindow.viewportWidth()
        val h = McWindow.viewportHeight()
        if (w <= 0 || h <= 0 || McWindow.guiWidth() <= 0) return null
        return paintGl(fbo, w, h, cached, spare, kept, vbo, draw)
    }

    private fun paintGl(
        fbo: Int, w: Int, h: Int, cached: GlRenderer?, spare: GlRenderer?, kept: Boolean, vbo: GlProgram.Vbo?, draw: (RenderContext) -> Unit,
        state: StoredGLState = gl,
    ): GlRenderer? {
        //? if = 1.21.1 {
        /*if (vanillaPipeline) {
            val renderer = cached ?: reuse(spare, w, h).also { record(it, draw) }
            client.mainRenderTarget.bindWrite(true)
            renderer.drawVanilla(w, h, topDown = false)
            return renderer
        }
        *///?}
        state.capture()
        try {
            val renderer = cached ?: reuse(spare, w, h).also { record(it, draw) }
            renderer.draw(fbo, w, h, topDown = false, clear = false, kept = kept, vbo = vbo)
            return renderer
        } finally {
            state.restore()
        }
    }

    private fun record(renderer: GlRenderer, draw: (RenderContext) -> Unit) {
        FrameProfiler.active.measure(ProfilePhase.Record) { draw(RenderContext(renderer)) }
    }

    private var oversizeReported = false

    private fun maxTextureSize(): Int =
        //? if >= 26.2 {
        RenderSystem.getDevice().deviceInfo.limits().maxTextureSize()
        //? } else if >= 1.21.5 {
        /*RenderSystem.getDevice().maxTextureSize
        *///? } else if > 1.8.9 {
        /*RenderSystem.maxSupportedTextureSize()
        *///? } else
        //Minecraft.getMaxTextureSize()

    private var maxTextureSizeCache = 0

    private fun cachedMaxTextureSize(): Int {
        if (maxTextureSizeCache == 0) {
            maxTextureSizeCache = runCatching { maxTextureSize() }.getOrNull()
                ?.takeIf { it > 0 }
                ?: Int.MAX_VALUE
        }
        return maxTextureSizeCache
    }

    private fun viewportFitsTexture(w: Int, h: Int): Boolean {
        val max = cachedMaxTextureSize()
        if (w <= max && h <= max) {
            oversizeReported = false
            return true
        }
        if (!oversizeReported) {
            oversizeReported = true
            LOG.warn("GlHost: viewport {}x{} is past the max texture size ({}); skipping the HUD target", w, h, max)
            for (layer in hudLayers) layer.destroyTarget()
        }
        return false
    }

    private fun reuse(renderer: GlRenderer?, w: Int = McWindow.viewportWidth(), h: Int = McWindow.viewportHeight()): GlRenderer {
        if (renderer == null || !renderer.matches(w, h, McWindow.guiWidth())) return GlRenderer(w, h)
        renderer.reset()
        return renderer
    }

    // live canvases only run while the HUD target is painted, so repaint it when state they read changes
    private val liveReads = SnapshotStateObserver { it() }.also { it.start() }

    class HudLayer internal constructor(private val name: String) {
        private var target: RenderTarget? = null
        private var frame: GlRenderer? = null

        //? if >= 1.21.5 {
        private val textureLoc = Identifier.fromNamespaceAndPath("polycompose", name)
        private var textureWrapper: HudGpuTexture? = null
        //?} elif > 1.8.9 {
        /*private val textureLoc = ResourceLocation.fromNamespaceAndPath("polycompose", name)
        private var textureWrapper: HudGlTexture? = null
        *///?}

        //? if > 1.8.9 {
        fun blit(guiGraphics: GuiGraphicsExtractor) {
            //? if = 1.21.1 {
            /*if (vanillaPipeline) {
                val vanillaFrame = frame ?: return
                guiGraphics.flush()
                runCatching { vanillaFrame.drawVanilla(McWindow.viewportWidth(), McWindow.viewportHeight(), topDown = false) }
                    .onFailure { HostErrors.warn("GlHost.blitHud() error", it) }
                return
            }
            *///?}
            val rt = target ?: return
            refresh(rt)
            val w = rt.width
            val h = rt.height
            val guiScale = McWindow.effectiveGuiScale()

            //? if >= 1.21.5 {
            //? if >= 26.4 {
            val colorView = rt.getColorTextureView() ?: return
            var wrapper = textureWrapper
            if (wrapper == null) {
                wrapper = HudGpuTexture(colorView)
                textureWrapper = wrapper
                client.textureManager.registerProvider(textureLoc, ExternalTextureProvider(wrapper) { _, _ -> })
            }
            wrapper.view = colorView
            //?} else {
            /*val colorTex = rt.getColorTexture() ?: return
            var wrapper = textureWrapper
            if (wrapper == null) {
                wrapper = HudGpuTexture()
                textureWrapper = wrapper
                client.textureManager.register(textureLoc, wrapper)
            }
            wrapper.setGpuTexture(colorTex)
            wrapper.setGpuTextureView(rt.getColorTextureView())
            *///?}
            guiGraphics.pose().pushMatrix()
            try {
                guiGraphics.pose().scale(1f / guiScale, 1f / guiScale)
                //~ if >= 26.4 'RenderPipelines.GUI_' -> 'GuiPipeline.'
                guiGraphics.blit(GuiPipeline.TEXTURED_PREMULTIPLIED_ALPHA, textureLoc, 0, 0, 0f, 0f, w, h, w, h)
            } finally {
                guiGraphics.pose().popMatrix()
            }
            //? } else {
            /*var wrapper = textureWrapper
            if (wrapper == null) {
                wrapper = HudGlTexture()
                textureWrapper = wrapper
                client.textureManager.register(textureLoc, wrapper)
            }
            val runs = coverage.count
            if (runs == 0) return
            val r = coverage.rects
            wrapper.setGlTexId(rt.colorTextureId)
            guiGraphics.pose().pushPose()
            try {
            guiGraphics.pose().scale(1f / guiScale, 1f / guiScale, 1f)
            RenderSystem.enableBlend()
            RenderSystem.blendFuncSeparate(
                GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
            )
            RenderSystem.setShaderTexture(0, textureLoc)
            RenderSystem.setShader(GameRenderer::getPositionTexShader)
            val matrix = guiGraphics.pose().last().pose()
            val fw = w.toFloat()
            val fh = h.toFloat()
            val buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX)
            for (i in 0 until runs) {
                val x0 = r[i * 4].toFloat()
                val y0 = r[i * 4 + 1].toFloat()
                val x1 = r[i * 4 + 2].toFloat()
                val y1 = r[i * 4 + 3].toFloat()
                buf.addVertex(matrix, x0, y0, 0f).setUv(x0 / fw, y0 / fh)
                buf.addVertex(matrix, x0, y1, 0f).setUv(x0 / fw, y1 / fh)
                buf.addVertex(matrix, x1, y1, 0f).setUv(x1 / fw, y1 / fh)
                buf.addVertex(matrix, x1, y0, 0f).setUv(x1 / fw, y0 / fh)
            }
            BufferUploader.drawWithShader(buf.buildOrThrow())
            RenderSystem.disableBlend()
            RenderSystem.defaultBlendFunc()
            } finally {
                guiGraphics.pose().popPose()
            }
            *///? }
        }

        private fun refresh(rt: RenderTarget) {
            val wasFresh = fresh
            fresh = false
            val generation = McItemAtlas.contentGeneration
            if (generation != atlasGeneration && !GlRenderer.Layer.samplesAtlas(stableLayer, volatileLayer)) atlasGeneration = generation
            if (!liveStale && generation == atlasGeneration && (wasFresh || !GlRenderer.Layer.dirty(stableLayer, volatileLayer))) return
            val fbo = RenderTargetFbo.getFboId(rt)
            if (fbo <= 0) return
            atlasGeneration = generation
            gl.capture()
            try {
                paint(fbo, rt.width, rt.height)
            } catch (e: Throwable) {
                HostErrors.warn("GlHost.blitHud() error", e)
            } finally {
                gl.restore()
            }
        }
        //?} else {
        /*fun blit() {
            if (!layersReady) return
            gl.capture()
            try {
                val fbo = gl.drawFramebuffer
                val w = McWindow.viewportWidth()
                val h = McWindow.viewportHeight()
                if (w > 0 && h > 0) {
                    if (GLX.useFbo()) {
                        cache.draw(fbo, w, h, stableLayer, volatileLayer, liveStale, reads)
                    } else {
                        cache.invalidate()
                        GlRenderer.Layer.draw(fbo, w, h, topDown = false, clear = false, stableLayer, volatileLayer)
                    }
                }
            } catch (e: Throwable) {
                HostErrors.warn("GlHost.blitHud() error", e)
            } finally {
                gl.restore()
            }
        }
        *///?}

        private var stableRenderer: GlRenderer? = null
        private var volatileRenderer: GlRenderer? = null
        private val stableLayer = GlRenderer.Layer(coalesce = true)
        private val volatileLayer = GlRenderer.Layer()
        private val coverage = GlRenderer.Layer.Coverage()
        //? if = 1.8.9
        //private var layersReady = false
        //? if = 1.8.9
        //private val cache = GlRenderer.Layer.Cache()
        //? if > 1.8.9
        private var fresh = false
        //? if > 1.8.9
        private var atlasGeneration = 0

        @Volatile private var liveStale = false
        private val onLiveStateChanged: (Any) -> Unit = { liveStale = true }

        //? if = 1.8.9 {
        /*private val reads = GlRenderer.Layer.LiveReads { block ->
            liveStale = false
            var painted = false
            liveReads.observeReads(this, onLiveStateChanged) { painted = block.run() }
            painted
        }
        *///?}

        private fun paint(fbo: Int, w: Int, h: Int) {
            liveStale = false
            liveReads.observeReads(this, onLiveStateChanged) {
                GlRenderer.Layer.draw(fbo, w, h, topDown = true, clear = true, stableLayer, volatileLayer, coverage = coverage)
            }
        }

        fun draw(draw: (RenderContext, RenderContext?) -> Unit): Boolean {
            //? if = 1.21.1 {
            /*if (vanillaPipeline) {
                frame = runCatching { GlRenderer().also { draw(RenderContext(it), null) } }
                    .onFailure { HostErrors.warn("GlHost.drawHudGl() error", it) }
                    .getOrNull()
                return frame != null
            }
            *///?}
            //? if = 1.8.9 {
            /*gl.capture()
            try {
                val stable = reuse(stableRenderer).also { stableRenderer = it }
                val volatile = reuse(volatileRenderer).also { volatileRenderer = it }
                draw(RenderContext(stable), RenderContext(volatile))
                stableLayer.take(stable)
                volatileLayer.take(volatile)
                cache.touch()
                layersReady = true
                return true
            } catch (e: Throwable) {
                HostErrors.warn("GlHost.drawHudGl() error", e)
                return false
            } finally {
                gl.restore()
            }
            *///?} else {
            val rt = resolveTarget() ?: return true
            val fbo = RenderTargetFbo.getFboId(rt)
            if (fbo <= 0) return true
            gl.capture()
            try {
                val stable = reuse(stableRenderer).also { stableRenderer = it }
                val volatile = reuse(volatileRenderer).also { volatileRenderer = it }
                draw(RenderContext(stable), RenderContext(volatile))
                stableLayer.take(stable)
                volatileLayer.take(volatile)
                paint(fbo, rt.width, rt.height)
                fresh = true
                atlasGeneration = McItemAtlas.contentGeneration
                return true
            } catch (e: Throwable) {
                HostErrors.warn("GlHost.drawHudGl() error", e)
                return false
            } finally {
                gl.restore()
            }
            //?}
        }

        private fun resolveTarget(): RenderTarget? {
            val w = McWindow.viewportWidth()
            val h = McWindow.viewportHeight()
            if (w <= 0 || h <= 0) return null
            if (!viewportFitsTexture(w, h)) return null

            var rt = target
            val needNewTarget = rt == null || rt.width != w || rt.height != h
            if (needNewTarget) {
                if (System.currentTimeMillis() - allocFailedAt < ALLOC_RETRY_COOLDOWN_MS) return null
                destroyTarget()
                //? if < 1.21.5
                //val bound = RenderTargetFbo.saveBoundTarget()
                rt = try {
                    //? if >= 26.3 {
                    TextureTarget(
                        null, w, h,
                        GpuFormat.RGBA8_UNORM,
                        GpuFormat.D32_FLOAT,
                    )
                    //? } else if >= 26.2 {
                    /*TextureTarget(null, w, h, true, GpuFormat.RGBA8_UNORM)
                    *///? } else if >= 1.21.5 {
                    /*TextureTarget(null, w, h, true)
                    *///? } elif > 1.8.9 {
                    /*TextureTarget(w, h, true, Minecraft.ON_OSX)
                    *///? } else
                    //RenderTarget(w, h, false)
                } catch (e: Throwable) {
                    onAllocFailure(HUD_TARGET, w, h, e)
                    return null
                }
                target = rt
                //? if < 1.21.5
                //RenderTargetFbo.restoreBoundTarget(bound)

                //? if >= 1.21.5 {
                val fboId = RenderTargetFbo.getFboId(rt)
                if (fboId <= 0) {
                    LOG.warn("GlHost: hud TextureTarget FBO not ready (id={}), retry next frame", fboId)
                    target = null
                    rt.destroyBuffers()
                    return null
                }
                //? }
            }
            return rt
        }

        internal fun destroyTarget() {
            target?.let { rt ->
                //? if < 1.21.5
                //val bound = RenderTargetFbo.saveBoundTarget()
                rt.destroyBuffers()
                //? if < 1.21.5
                //RenderTargetFbo.restoreBoundTarget(bound)
            }
            target = null
        }

        internal fun recreate() {
            destroyTarget()
            frame = null
        }
    }

    private var allocFailedAt = 0L
    private var allocReported = false

    private const val ALLOC_RETRY_COOLDOWN_MS = 2000L
    private const val PRESENT_FALLBACK_FRAMES = 120
    private const val OVERLAY_SWEEP_FRAMES = 64L
    private const val OVERLAY_RELEASE_FRAMES = 600L
    private const val EFFECT_IDLE_RELEASE_FRAMES = 60
    private const val HUD_TARGET = "hud"


    private fun onAllocFailure(what: String, w: Int, h: Int, error: Throwable) {
        allocFailedAt = System.currentTimeMillis()
        LOG.error("GlHost: failed to allocate the {}x{} {} target; skipping offscreen frames", w, h, what, error)
        if (!allocReported) {
            allocReported = true
            runCatching {
                McScreens.showMessage(HostMessages.Default.gpuAllocFailed(w, h))
            }
        }
    }

    fun recreateSurface(width: Int, height: Int) {
        if (width > 0 && height > 0) {
            for (layer in hudLayers) layer.recreate()
        }
    }
}

internal fun guiHidden(): Boolean =
    //? if >= 26.2 {
    Minecraft.getInstance().gui.hud.isHidden
    //?} else
    //Minecraft.getInstance().options.hideGui
