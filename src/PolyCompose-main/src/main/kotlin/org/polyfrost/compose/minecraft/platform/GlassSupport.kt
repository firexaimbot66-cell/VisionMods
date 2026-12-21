package org.polyfrost.compose.minecraft.platform

import org.polyfrost.compose.minecraft.render.gl.GlHost

enum class GlassSurface {
    Screen,
    Hud,
}

object GlassSupport {
    @JvmStatic
    fun supports(surface: GlassSurface): Boolean = unsupportedReason(surface) == null

    @JvmStatic
    fun unsupportedReason(@Suppress("UNUSED_PARAMETER") surface: GlassSurface): String? =
        if (GlHost.vanillaPipeline) "VulkanMod replaces the GUI pipeline" else null

    @JvmStatic
    val screen: Boolean
        get() = supports(GlassSurface.Screen)

    @JvmStatic
    val hud: Boolean
        get() = supports(GlassSurface.Hud)
}
