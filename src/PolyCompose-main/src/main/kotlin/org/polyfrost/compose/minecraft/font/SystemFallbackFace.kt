package org.polyfrost.compose.minecraft.font

import org.polyfrost.compose.render.PolyGlyphPage
import java.io.File
import java.nio.ByteBuffer
import java.nio.channels.FileChannel
import java.nio.file.StandardOpenOption
import java.util.Locale

internal class SystemFallbackFace private constructor(private val faces: List<PolyGlyphPage.Face>) : PolyGlyphPage.Face {
    override fun glyph(codepoint: Int): Int {
        for (i in faces.indices) {
            val id = faces[i].glyph(codepoint)
            if (id in 1..GLYPH_MASK) return ((i + 1) shl FACE_SHIFT) or id
        }
        return 0
    }

    private fun face(glyph: Int): PolyGlyphPage.Face? = faces.getOrNull((glyph ushr FACE_SHIFT) - 1)

    override fun advance(glyph: Int): Float = face(glyph)?.advance(glyph and GLYPH_MASK) ?: 0f

    override fun raster(glyph: Int, pixelSize: Float): PolyGlyphPage.Raster? = raster(glyph, pixelSize, 0f)

    override fun raster(glyph: Int, pixelSize: Float, shiftX: Float): PolyGlyphPage.Raster? =
        face(glyph)?.raster(glyph and GLYPH_MASK, pixelSize, shiftX)

    companion object {
        private const val FACE_SHIFT = 16
        private const val GLYPH_MASK = 0xFFFF

        fun load(open: (ByteBuffer) -> PolyGlyphPage.Face): SystemFallbackFace? {
            val faces = candidates().filter { it.isFile }.distinct().mapNotNull { file ->
                runCatching {
                    open(FileChannel.open(file.toPath(), StandardOpenOption.READ).use { it.map(FileChannel.MapMode.READ_ONLY, 0, it.size()) })
                }.getOrNull()
            }
            return if (faces.isEmpty()) null else SystemFallbackFace(faces)
        }

        private fun candidates(): List<File> {
            val os = System.getProperty("os.name")
            val preferred = preferred(Locale.getDefault())
            return when {
                os.startsWith("Windows") -> {
                    val dir = File(System.getenv("WINDIR") ?: "C:\\Windows", "Fonts")
                    ordered(preferred, "malgun.ttf", "YuGothR.ttc", "msyh.ttc", "msjh.ttc").map { File(dir, it) }
                }
                os.startsWith("Mac") -> ordered(
                    preferred,
                    "AppleSDGothicNeo.ttc",
                    "\u30d2\u30e9\u30ae\u30ce\u89d2\u30b4\u30b7\u30c3\u30af W3.ttc",
                    "PingFang.ttc",
                    "PingFang.ttc",
                ).map { File("/System/Library/Fonts", it) }
                else -> linux(preferred)
            }
        }

        private fun linux(preferred: Int): List<File> {
            val home = System.getProperty("user.home")
            val found = HashMap<String, File>()
            for (root in listOf(File("/usr/share/fonts"), File("/usr/local/share/fonts"), File(home, ".local/share/fonts"), File(home, ".fonts"))) {
                if (!root.isDirectory) continue
                root.walkTopDown().maxDepth(5).forEach { if (it.name in LINUX_NAMES) found.putIfAbsent(it.name, it) }
            }
            val regional = ordered(
                preferred,
                listOf("NotoSansCJKkr-Regular.otf", "NotoSansKR-Regular.otf", "NanumGothic.ttf"),
                listOf("NotoSansCJKjp-Regular.otf", "NotoSansJP-Regular.otf"),
                listOf("NotoSansCJKsc-Regular.otf", "NotoSansSC-Regular.otf", "wqy-microhei.ttc", "wqy-zenhei.ttc"),
                listOf("NotoSansCJKtc-Regular.otf", "NotoSansTC-Regular.otf"),
            ).flatten()
            return (regional + listOf("NotoSansCJK-Regular.ttc", "DroidSansFallbackFull.ttf")).mapNotNull { found[it] }
        }

        private val LINUX_NAMES = setOf(
            "NotoSansCJKkr-Regular.otf", "NotoSansKR-Regular.otf", "NanumGothic.ttf",
            "NotoSansCJKjp-Regular.otf", "NotoSansJP-Regular.otf",
            "NotoSansCJKsc-Regular.otf", "NotoSansSC-Regular.otf", "wqy-microhei.ttc", "wqy-zenhei.ttc",
            "NotoSansCJKtc-Regular.otf", "NotoSansTC-Regular.otf",
            "NotoSansCJK-Regular.ttc", "DroidSansFallbackFull.ttf",
        )

        private const val KOREAN = 0
        private const val JAPANESE = 1
        private const val SIMPLIFIED = 2
        private const val TRADITIONAL = 3

        private fun preferred(locale: Locale): Int = when (locale.language) {
            "ja" -> JAPANESE
            "zh" -> if (locale.script == "Hant" || locale.country in setOf("TW", "HK", "MO")) TRADITIONAL else SIMPLIFIED
            else -> KOREAN
        }

        private fun <T> ordered(preferred: Int, korean: T, japanese: T, simplified: T, traditional: T): List<T> {
            val all = listOf(korean, japanese, simplified, traditional)
            return listOf(all[preferred]) + all.filterIndexed { i, _ -> i != preferred }
        }
    }
}
