package org.polyfrost.compose.minecraft.platform

import net.minecraft.client.Minecraft
import org.polyfrost.compose.host.ComposeHost

//? if = 1.8.9 {
/*import kotlin.math.abs
*///?} elif >= 1.21.8 {
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
//?}

//? if = 1.8.9 {
/*import net.minecraft.client.render.Window
import org.lwjgl.sdl.SDLVideo
import pl.tomgirl.pylon.window.DisplaySdl
*///?}

object McWindow {
    @JvmStatic
    fun viewportWidth(): Int {
        //? if = 1.8.9 {
        /*return DisplaySdl.instance().width
        *///?} else
        return Minecraft.getInstance().window.width
    }

    @JvmStatic
    fun viewportHeight(): Int {
        //? if = 1.8.9 {
        /*return DisplaySdl.instance().height
        *///?} else
        return Minecraft.getInstance().window.height
    }

    @JvmStatic
    fun windowWidth(): Int {
        //? if = 1.8.9 {
        /*return DisplaySdl.instance().windowWidth
        *///?} else
        return Minecraft.getInstance().window.screenWidth
    }

    @JvmStatic
    fun windowHeight(): Int {
        //? if = 1.8.9 {
        /*return DisplaySdl.instance().windowHeight
        *///?} else
        return Minecraft.getInstance().window.screenHeight
    }

    @JvmStatic
    fun guiWidth(): Int {
        //? if = 1.8.9 {
        /*return Window(Minecraft.getInstance()).width
        *///?} else
        return Minecraft.getInstance().window.guiScaledWidth
    }

    @JvmStatic
    fun guiHeight(): Int {
        //? if = 1.8.9 {
        /*return Window(Minecraft.getInstance()).height
        *///?} else
        return Minecraft.getInstance().window.guiScaledHeight
    }

    @JvmStatic
    fun guiScale(): Int {
        //? if = 1.8.9 {
        /*return Window(Minecraft.getInstance()).scale
        *///?} elif >= 1.21.8 {
        return Minecraft.getInstance().window.guiScale
        //?} else
        //return Minecraft.getInstance().window.guiScale.toInt()
    }

    @JvmStatic
    fun effectiveGuiScale(): Float {
        val override = ComposeHost.guiScaleOverride()
        if (override > 0f) return override
        //? if = 1.8.9 {
        /*val mc = Minecraft.getInstance()
        val window = Window(mc)
        val scale = window.scale
        val scaledWidth = window.scaledWidth
        if (scaledWidth <= 0.0) return scale.toFloat()
        val precise = (mc.width / scaledWidth).toFloat()
        return if (precise > 0f && precise.isFinite() && abs(precise - scale) > SCALE_EPSILON) precise else scale.toFloat()
        *///?} elif >= 1.21.8 {
        val window = Minecraft.getInstance().window
        return inferredScale(window.width, window.height, window.guiScaledWidth, window.guiScaledHeight, window.guiScale)
        //?} else
        //return Minecraft.getInstance().window.guiScale.toFloat()
    }

    //? if >= 1.21.8 {
    private fun inferredScale(framebufferW: Int, framebufferH: Int, guiW: Int, guiH: Int, scale: Int): Float {
        if (scale <= 0 || framebufferW <= 0 || framebufferH <= 0 || guiW <= 0 || guiH <= 0) return scale.toFloat()
        if (abs(framebufferW - guiW * scale) < scale && abs(framebufferH - guiH * scale) < scale) return scale.toFloat()
        val low = max(framebufferW.toDouble() / guiW, framebufferH.toDouble() / guiH)
        val high = min(upperScale(framebufferW, guiW), upperScale(framebufferH, guiH))
        if (high <= low) return low.toFloat()
        var step = 1.0
        repeat(SNAP_DIGITS) {
            val snapped = ceil(low / step - SNAP_EPSILON) * step
            if (snapped < high) return snapped.toFloat()
            step /= 10.0
        }
        return low.toFloat()
    }

    private fun upperScale(framebuffer: Int, gui: Int): Double =
        if (gui > 1) framebuffer.toDouble() / (gui - 1) else Double.POSITIVE_INFINITY

    private const val SNAP_EPSILON = 1e-6
    private const val SNAP_DIGITS = 4
    //?}

    //? if = 1.8.9
    //private const val SCALE_EPSILON = 1e-3f

    @JvmStatic
    fun maxDensity(): Float = maxDensity(effectiveGuiScale(), pixelRatio())

    internal fun maxDensity(guiScale: Float, pixelRatio: Float): Float =
        if (guiScale > 0f && pixelRatio > 0f) guiScale * DENSITY_PER_GUI_PIXEL / pixelRatio else Float.POSITIVE_INFINITY

    private const val DENSITY_PER_GUI_PIXEL = 0.75f

    @JvmStatic
    fun autoGuiScale(): Int {
        val client = Minecraft.getInstance()
        //? if = 1.8.9 {
        /*var scale = 1
        while (scale < 1000 && client.width / (scale + 1) >= 320 && client.height / (scale + 1) >= 240) scale++
        if (client.isUnicode && scale % 2 != 0 && scale != 1) scale--
        return scale
        *///?} else
        return client.window.calculateScale(0, client.options.forceUnicodeFont().get())
    }

    private var lastPixelRatio = 1f

    @JvmStatic
    fun pixelRatio(): Float {
        val window = windowWidth()
        if (window <= 0 || windowHeight() <= 0) return lastPixelRatio
        val ratio = viewportWidth().toFloat() / window
        if (ratio > 0f && ratio.isFinite()) lastPixelRatio = ratio
        return lastPixelRatio
    }

    @JvmStatic
    fun handle(): Long {
        //? if = 1.8.9 {
        /*return DisplaySdl.instance().handle
        *///?} elif >= 1.21.10 {
        return Minecraft.getInstance().window.handle()
        //?} else
        //return Minecraft.getInstance().window.window
    }

    @JvmStatic
    fun isActive(): Boolean {
        //? if = 1.8.9 {
        /*return DisplaySdl.instance().isActive
        *///?} else
        return Minecraft.getInstance().isWindowActive
    }

    @JvmStatic
    fun refreshRate(): Int {
        //? if = 1.8.9 {
        /*val handle = handle()
        val mode = SDLVideo.SDL_GetWindowFullscreenMode(handle)
            ?: SDLVideo.SDL_GetDisplayForWindow(handle).takeIf { it != 0 }?.let(SDLVideo::SDL_GetCurrentDisplayMode)
        return mode?.refresh_rate()?.toInt() ?: 0
        *///?} elif >= 26.3 {
        return Minecraft.getInstance().window.activeVideoMode?.refreshRate?.toInt() ?: 0
        //?} else
        //return Minecraft.getInstance().window.refreshRate
    }
}
