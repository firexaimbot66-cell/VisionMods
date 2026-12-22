package org.polyfrost.polyplus.client.cosmetics.capes

import org.polyfrost.polyplus.client.cosmetics.CapeResolver
import org.polyfrost.polyplus.client.cosmetics.vision.VisionCosmetics

/**
 * Vision Client capes equipped in the launcher Wardrobe (FIRE's cloaks, the
 * Finery capes, and player-uploaded cape PNGs). Local player only: the equip
 * state lives in the launcher's local files, so nobody else's client can see
 * it until a sync backend exists.
 */
internal object VisionCapeSource : ManagedCapeSource {
    override val provider = CapeProvider.VISION
    override val tier = CapeTier.MANAGE

    override fun available(): Boolean = true

    override fun capeFor(target: CapeTarget): CapeLook {
        if (!target.local && !CapeResolver.isLocal(target.id)) return CapeLook.None
        VisionCosmetics.equippedCape()?.let { cape ->
            VisionCosmetics.capeTexturePath(cape) ?: return CapeLook.None
            return CapeLook.Texture(VisionCosmetics.capeLocation(cape))
        }
        val upload = VisionCosmetics.equippedUpload() ?: return CapeLook.None
        // Registering the uploaded texture needs the main thread; until it is
        // in, show nothing rather than blocking the render thread.
        VisionCosmetics.uploadTexturePath(upload) ?: return CapeLook.None
        return CapeLook.Texture(VisionCosmetics.uploadLocation(upload))
    }

    override fun owned(): List<OwnedCape> {
        val equipped = VisionCosmetics.state()?.capeValue
        val catalog = VisionCosmetics.capes.map { cape ->
            OwnedCape(provider, cape.id, cape.name, cape.id == equipped, VisionCosmetics.capeTexturePath(cape))
        }
        val uploads = VisionCosmetics.uploads()
            .filter { it.kind == "cape" }
            .map { upload ->
                val value = "upload:cape:${upload.file}"
                OwnedCape(
                    provider,
                    value,
                    upload.name,
                    value == equipped,
                    VisionCosmetics.uploadTexturePath(upload),
                )
            }
        return catalog + uploads
    }

    override suspend fun equip(id: String): Result<Unit> =
        VisionCosmetics.setEquippedCape(id).also { CapeResolver.invalidate() }

    override suspend fun unequip(): Result<Unit> =
        VisionCosmetics.setEquippedCape(null).also { CapeResolver.invalidate() }
}
