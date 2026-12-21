package org.polyfrost.compose.minecraft.compat

//? if = 1.8.9 {
/*import dev.rdh.argentum.api.render.framebuffer.MainFramebuffer
import org.polyfrost.compose.minecraft.platform.LoadedMods

object ArgentumFramebuffer {
    private val available: Boolean by lazy {
        LoadedMods.isLoaded("argentum") &&
            runCatching { Class.forName("dev.rdh.argentum.api.render.framebuffer.MainFramebuffer", false, ArgentumFramebuffer::class.java.classLoader) }.isSuccess
    }

    val isRenderingDirect: Boolean
        get() = available && MainFramebuffer.isRenderingDirect()
}
*///?}
