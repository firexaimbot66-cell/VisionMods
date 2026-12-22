package org.polyfrost.polyplus.client.cosmetics.vision

import com.google.gson.GsonBuilder
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.resources.Identifier
import org.apache.logging.log4j.LogManager
import org.polyfrost.polyplus.PolyPlusConstants
import org.polyfrost.polyplus.client.cosmetics.assets.RemoteTextures
import org.polyfrost.polyplus.client.utils.ClientPlatform
import java.io.ByteArrayInputStream
import java.io.File
import java.util.Base64
import java.util.UUID
import javax.imageio.ImageIO

/**
 * Vision Client's own free cosmetics, equipped in the launcher Wardrobe.
 *
 * The launcher (oneclient_polyplus `vision.rs`) persists per-account state in
 * `<launcher config dir>/vision-cosmetics/<uuid>.json` and exports a
 * mod-readable outfit next to it: `<uuid>.outfit.json` =
 * `{"uuid": ..., "equipped": {"cape": "<catalog id>" | "upload:cape:<file>",
 * "aura": "<catalog id>"}, "uploads": {...}}`. This object reads that export
 * (polling its mtime, so launcher changes apply without a restart) and writes
 * equip changes back to both files so the launcher Wardrobe stays in sync.
 *
 * Catalog ids, names, numeric ids (10000 + catalog index) and aura particle
 * recipes mirror the launcher's `assets/vision/catalog.json` (v5: FIRE's 2
 * capes, 11 Finery MIT capes, 14 auras using Minecraft's own particles).
 * Cape textures are embedded in VisionCapeTextures and registered at
 * `textures/vision/cape/<id>.png` on first use.
 *
 * Local player only: nothing is synced, so other players see a Vision cape or
 * aura only in the sense that their own client renders their own. A sync
 * backend would be needed for others to see yours.
 */
internal object VisionCosmetics {
    private val LOGGER = LogManager.getLogger("PolyPlus/VisionCosmetics")

    data class VisionCape(val id: String, val name: String, val numericId: Int)

    data class VisionAura(
        val id: String,
        val name: String,
        val numericId: Int,
        val particle: String,
        val pattern: String,
        val radius: Double,
        val rate: Int,
        val rise: Double,
        val speed: Double,
    )

    data class VisionUpload(val numericId: Int, val name: String, val kind: String, val file: String)

    // Catalog order matters: numericId = 10000 + index in the launcher catalog.
    val capes: List<VisionCape> = listOf(
        VisionCape("cape-katana-ink", "Katana Ink Cape", 10000),
        VisionCape("cape-moonlight-sky", "Moonlight Sky Cape", 10001),
        VisionCape("cape-finery-azure", "Azure Cape", 10016),
        VisionCape("cape-finery-crimson", "Crimson Cape", 10017),
        VisionCape("cape-finery-dragon", "Dragon Cape", 10018),
        VisionCape("cape-finery-emerald", "Emerald Cape", 10019),
        VisionCape("cape-finery-enchanter", "Enchanter Cape", 10020),
        VisionCape("cape-finery-pharaoh", "Pharaoh Cape", 10021),
        VisionCape("cape-finery-pirate", "Pirate Cape", 10022),
        VisionCape("cape-finery-totem", "Totem Cape", 10023),
        VisionCape("cape-finery-void", "Void Cape", 10024),
        VisionCape("cape-finery-warden", "Warden Cape", 10025),
        VisionCape("cape-finery-wither", "Wither Cape", 10026),
    )

    val auras: List<VisionAura> = listOf(
        VisionAura("aura-fire", "Fire Aura", 10002, "minecraft:flame", "ring", 0.85, 26, 0.35, 1.4),
        VisionAura("aura-soul-fire", "Soul Fire Aura", 10003, "minecraft:soul_fire_flame", "ring", 0.8, 24, 0.4, 1.1),
        VisionAura("aura-ender-portal", "Ender Portal Aura", 10004, "minecraft:portal", "orbit", 0.95, 30, 0.15, 0.9),
        VisionAura("aura-dragon-breath", "Dragon Breath Aura", 10005, "minecraft:dragon_breath", "ring", 0.9, 26, 0.2, 1.2),
        VisionAura("aura-smoke", "Smoke Aura", 10006, "minecraft:smoke", "rise", 0.65, 18, 0.35, 0.5),
        VisionAura("aura-enchant-runes", "Enchant Runes Aura", 10007, "minecraft:enchant", "orbit", 0.75, 26, 0.3, 1.0),
        VisionAura("aura-rain", "Rain Aura", 10008, "minecraft:rain", "orbit", 0.95, 34, -0.6, 0.6),
        VisionAura("aura-snow", "Snow Aura", 10009, "minecraft:snowflake", "orbit", 1.1, 30, -0.25, 0.4),
        VisionAura("aura-hearts", "Hearts Aura", 10010, "minecraft:heart", "orbit", 0.8, 12, 0.1, 0.8),
        VisionAura("aura-notes", "Music Notes Aura", 10011, "minecraft:note", "rise", 0.6, 14, 0.45, 0.7),
        VisionAura("aura-leaves", "Leaves Aura", 10012, "minecraft:cherry_leaves", "orbit", 0.9, 22, 0.1, 1.0),
        VisionAura("aura-bubbles", "Bubbles Aura", 10013, "minecraft:bubble", "rise", 0.9, 16, 0.18, 0.6),
        VisionAura("aura-glow-dust", "Glow Dust Aura", 10014, "minecraft:glow", "orbit", 0.8, 20, 0.12, 0.7),
        VisionAura("aura-lightning", "Lightning Aura", 10015, "minecraft:electric_spark", "ring", 0.9, 22, 0.05, 1.8),
    )

    fun capeById(id: String?): VisionCape? = capes.firstOrNull { it.id == id }

    fun auraById(id: String?): VisionAura? = auras.firstOrNull { it.id == id }

    /** Skin cape location; resolves to textures/vision/cape/<id>.png. */
    fun capeLocation(cape: VisionCape): Identifier =
        Identifier.fromNamespaceAndPath(PolyPlusConstants.ID, "vision/cape/${cape.id}")

    /**
     * Real texture path, for Wardrobe previews that draw the texture raw.
     * The bundled PNG (VisionCapeTextures) is decoded and registered at this
     * path on first use; null only if decoding/registration fails.
     */
    fun capeTexturePath(cape: VisionCape): Identifier? {
        val textureId = Identifier.fromNamespaceAndPath(
            PolyPlusConstants.ID,
            "textures/vision/cape/${cape.id}.png",
        )
        if (RemoteTextures.isRegistered(textureId)) return textureId
        val chunks = VisionCapeTextures.pngBase64[cape.id] ?: return null
        return runCatching {
            val png = Base64.getDecoder().decode(chunks.joinToString(""))
            val image = ImageIO.read(ByteArrayInputStream(png))
                ?: error("Could not decode bundled cape texture ${cape.id}")
            val rgba = ByteArray(image.width * image.height * 4)
            var i = 0
            for (y in 0 until image.height) {
                for (x in 0 until image.width) {
                    val argb = image.getRGB(x, y)
                    rgba[i++] = (argb shr 16).toByte()
                    rgba[i++] = (argb shr 8).toByte()
                    rgba[i++] = argb.toByte()
                    rgba[i++] = (argb ushr 24).toByte()
                }
            }
            RemoteTextures.registerPixels(textureId, image.width, image.height, rgba)
        }.onFailure { LOGGER.warn("Could not register Vision cape texture {}", cape.id, it) }
            .getOrNull()
    }

    class OutfitState(
        val equipped: Map<String, String>,
        val uploads: List<VisionUpload>,
    ) {
        val capeValue: String? get() = equipped["cape"]
        val auraValue: String? get() = equipped["aura"]
    }

    internal fun parseOutfit(raw: String): OutfitState {
        val root = JsonParser.parseString(raw).asJsonObject
        val equipped = LinkedHashMap<String, String>()
        root.getAsJsonObject("equipped")?.entrySet()?.forEach { (slot, value) ->
            if (value.isJsonPrimitive && value.asJsonPrimitive.isString) equipped[slot] = value.asString
        }
        val uploads = ArrayList<VisionUpload>()
        root.getAsJsonObject("uploads")?.entrySet()?.forEach { (id, value) ->
            val obj = value.takeIf { it.isJsonObject }?.asJsonObject ?: return@forEach
            val numericId = id.toIntOrNull() ?: return@forEach
            val file = obj.get("file")?.takeIf { it.isJsonPrimitive }?.asString ?: return@forEach
            val kind = obj.get("kind")?.takeIf { it.isJsonPrimitive }?.asString ?: "cape"
            val name = obj.get("name")?.takeIf { it.isJsonPrimitive }?.asString ?: file
            uploads += VisionUpload(numericId, name, kind, file)
        }
        return OutfitState(equipped, uploads.sortedBy { it.numericId })
    }

    // --- Launcher file discovery + cached state ----------------------------

    private const val POLL_MS = 1_000L
    private const val MAX_WALK_UP = 6

    @Volatile
    private var cachedDir: File? = null

    @Volatile
    private var cachedUuid: UUID? = null

    @Volatile
    private var cachedState: OutfitState? = null

    @Volatile
    private var cachedStamp: Pair<Long, Long>? = null

    @Volatile
    private var lastPollMs: Long = 0L

    /** The vision-cosmetics directory for the local account, if found. */
    fun cosmeticsDir(): File? {
        val uuid = runCatching { ClientPlatform.localPlayerUuid() }.getOrNull() ?: return null
        val dir = cachedDir
        if (dir != null && cachedUuid == uuid && dir.isDirectory) return dir
        val found = candidateDirs().firstOrNull { File(it, "$uuid.outfit.json").isFile }
            ?: candidateDirs().firstOrNull { it.isDirectory }
        cachedDir = found
        cachedUuid = uuid
        cachedState = null
        cachedStamp = null
        if (found != null) LOGGER.info("Vision cosmetics directory: {}", found.absolutePath)
        return found
    }

    private fun candidateDirs(): List<File> {
        val dirs = LinkedHashSet<File>()
        System.getProperty("vision.cosmetics.dir")?.takeIf { it.isNotBlank() }?.let { dirs += File(it) }
        // Instances live under the launcher dir, so walk up from the game dir.
        var dir: File? = runCatching { FabricLoader.getInstance().gameDir.toFile().absoluteFile }.getOrNull()
        var depth = 0
        while (dir != null && depth <= MAX_WALK_UP) {
            dirs += File(dir, "vision-cosmetics")
            dir = dir.parentFile
            depth++
        }
        // Platform launcher dirs (launcher paths.rs: data dir / Polyfrost /
        // "Vision Client", with a legacy ProjectDirs location checked first).
        val home = File(System.getProperty("user.home") ?: return dirs.toList())
        for (app in listOf("Vision Client", "Vision Client-dev", "OneClient", "OneClient-dev")) {
            dirs += File(dataDir(home), "Polyfrost/$app/vision-cosmetics")
            dirs += File(legacyDir(home, app), "vision-cosmetics")
        }
        return dirs.toList()
    }

    private fun dataDir(home: File): File = when {
        ClientPlatform.isWindows -> System.getenv("APPDATA")?.let(::File) ?: File(home, "AppData/Roaming")
        ClientPlatform.isMac -> File(home, "Library/Application Support")
        else -> xdgDataHome(home)
    }

    private fun legacyDir(home: File, app: String): File = when {
        ClientPlatform.isWindows -> File(
            System.getenv("LOCALAPPDATA")?.let(::File) ?: File(home, "AppData/Local"),
            "Polyfrost/$app/data",
        )
        ClientPlatform.isMac -> File(home, "Library/Application Support/org.Polyfrost.$app")
        else -> File(xdgDataHome(home), app.lowercase())
    }

    private fun xdgDataHome(home: File): File =
        System.getenv("XDG_DATA_HOME")?.takeIf { it.isNotBlank() }?.let(::File) ?: File(home, ".local/share")

    /** Current equipped state, re-read when the outfit export changes. */
    fun state(): OutfitState? {
        val uuid = runCatching { ClientPlatform.localPlayerUuid() }.getOrNull() ?: return null
        val now = System.currentTimeMillis()
        val cached = cachedState
        if (cached != null && cachedUuid == uuid && now - lastPollMs < POLL_MS) return cached
        lastPollMs = now
        val dir = cosmeticsDir() ?: return null
        val file = File(dir, "$uuid.outfit.json")
        if (!file.isFile) {
            cachedState = null
            cachedStamp = null
            return null
        }
        val stamp = file.lastModified() to file.length()
        if (cached != null && cachedUuid == uuid && stamp == cachedStamp) return cached
        val parsed = runCatching { parseOutfit(file.readText()) }
            .onFailure { LOGGER.warn("Could not read Vision outfit export {}", file.absolutePath, it) }
            .getOrNull()
        cachedState = parsed
        cachedStamp = stamp
        return parsed
    }

    fun equippedCape(): VisionCape? = capeById(state()?.capeValue)

    fun equippedAura(): VisionAura? = auraById(state()?.auraValue)

    fun uploads(): List<VisionUpload> = state()?.uploads ?: emptyList()

    fun equippedUpload(): VisionUpload? {
        val value = state()?.capeValue ?: return null
        if (!value.startsWith("upload:cape:")) return null
        val file = value.removePrefix("upload:cape:")
        return uploads().firstOrNull { it.file == file && it.kind == "cape" }
    }

    /**
     * Registered texture for an uploaded cape, or null while it loads.
     * Registered at textures/vision/upload/<file> so the skin location
     * vision/upload/<stem> resolves to it, like bundled capes.
     */
    fun uploadTexturePath(upload: VisionUpload): Identifier? {
        val dir = cosmeticsDir() ?: return null
        val uuid = runCatching { ClientPlatform.localPlayerUuid() }.getOrNull() ?: return null
        val png = File(dir, "uploads/$uuid/${upload.file}")
        if (!png.isFile) return null
        val textureId = Identifier.fromNamespaceAndPath(
            PolyPlusConstants.ID,
            "textures/vision/upload/${upload.file}",
        )
        if (RemoteTextures.isRegistered(textureId)) return textureId
        return runCatching { RemoteTextures.register(textureId, png.toPath(), keepOnReset = true) }
            .onFailure { LOGGER.warn("Could not register uploaded Vision cape {}", png.absolutePath, it) }
            .getOrNull()
    }

    fun uploadLocation(upload: VisionUpload): Identifier {
        val stem = upload.file.removeSuffix(".png")
        return Identifier.fromNamespaceAndPath(PolyPlusConstants.ID, "vision/upload/$stem")
    }

    // --- Equip write-back ----------------------------------------------------

    /**
     * Equip (or clear, when [value] is null) a cape slot value: a catalog id
     * or `upload:cape:<file>`. Writes both the outfit export this mod reads
     * and the launcher's `<uuid>.json` state (numeric ids) so the launcher
     * Wardrobe shows the same thing. If the launcher is open at the same time
     * it may overwrite this on its next save; the export is re-read either way.
     */
    fun setEquippedCape(value: String?): Result<Unit> = runCatching {
        val uuid = ClientPlatform.localPlayerUuid()
        val dir = cosmeticsDir() ?: error(
            "Vision Client launcher files not found. Open the launcher Wardrobe once, then try again.",
        )
        dir.mkdirs()
        val numericId = when {
            value == null -> null
            value.startsWith("upload:cape:") -> uploads()
                .firstOrNull { it.file == value.removePrefix("upload:cape:") }?.numericId
                ?: error("Unknown uploaded cape $value")
            else -> capeById(value)?.numericId ?: error("Unknown Vision cape $value")
        }
        writeOutfitExport(dir, uuid, value)
        writeLauncherState(dir, uuid, numericId)
        cachedState = null
        cachedStamp = null
        lastPollMs = 0L
    }

    private fun readJsonObject(file: File): JsonObject =
        if (file.isFile) {
            runCatching { JsonParser.parseString(file.readText()).asJsonObject }.getOrElse { JsonObject() }
        } else {
            JsonObject()
        }

    private fun writeOutfitExport(dir: File, uuid: UUID, value: String?) {
        val file = File(dir, "$uuid.outfit.json")
        val root = readJsonObject(file)
        root.addProperty("uuid", uuid.toString())
        val equipped = root.getAsJsonObject("equipped") ?: JsonObject().also { root.add("equipped", it) }
        if (value == null) equipped.remove("cape") else equipped.addProperty("cape", value)
        if (!root.has("uploads")) root.add("uploads", JsonObject())
        file.writeText(root.toString())
    }

    private fun writeLauncherState(dir: File, uuid: UUID, numericId: Int?) {
        val file = File(dir, "$uuid.json")
        if (!file.isFile && numericId == null) return
        val root = readJsonObject(file)
        val equipped = root.getAsJsonObject("equipped") ?: JsonObject().also { root.add("equipped", it) }
        if (numericId == null) equipped.remove("cape") else equipped.addProperty("cape", numericId)
        // Keep the active outfit's copy in step, like the launcher does.
        val activeId = root.get("active_outfit_id")?.takeIf { it.isJsonPrimitive }?.asInt
        root.getAsJsonArray("outfits")?.forEach { element ->
            val outfit = element.takeIf { it.isJsonObject }?.asJsonObject ?: return@forEach
            if (activeId != null && outfit.get("id")?.takeIf { it.isJsonPrimitive }?.asInt == activeId) {
                val outfitEquipped = outfit.getAsJsonObject("equipped")
                    ?: JsonObject().also { outfit.add("equipped", it) }
                if (numericId == null) outfitEquipped.remove("cape") else outfitEquipped.addProperty("cape", numericId)
            }
        }
        file.writeText(GsonBuilder().setPrettyPrinting().create().toJson(root))
    }
}
