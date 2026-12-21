package org.polyfrost.compose.minecraft.mc

//? if >= 26.4 {
import com.mojang.blaze3d.platform.NativeImage
import net.minecraft.resources.Identifier

/**
 * CPU copies of the heads of downloaded skins, which 26.4 doesn't keep once a texture is uploaded.
 * A copy is taken when the download finishes and kept for the session like vanilla.
 */
object SkinHeads {
    private const val SKIN_PATH_PREFIX = "skins/"

    private val heads = HashMap<Identifier, SkinHead>()

    @JvmStatic
    fun register(location: Identifier, image: NativeImage) {
        if (!location.path.startsWith(SKIN_PATH_PREFIX)) return
        val head = McPlayerFaces.fromNative(image)?.let(McPlayerFaces::headOf) ?: return
        synchronized(heads) { heads[location] = head }
        McPlayerFaces.skinDownloaded(location.toString())
    }

    internal fun get(location: Identifier): SkinHead? = synchronized(heads) { heads[location] }
}
//?}
