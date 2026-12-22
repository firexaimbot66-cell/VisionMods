package org.polyfrost.polyplus.test

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.polyfrost.polyplus.client.cosmetics.vision.VisionCosmetics

class VisionCosmeticsTest {
    @Test
    fun `catalog mirrors the launcher counts and numeric ids`() {
        assertEquals(13, VisionCosmetics.capes.size)
        assertEquals(14, VisionCosmetics.auras.size)
        val numericIds = (VisionCosmetics.capes.map { it.numericId } + VisionCosmetics.auras.map { it.numericId })
        assertEquals((10000..10026).toSet(), numericIds.toSet())
        assertEquals("cape-katana-ink", VisionCosmetics.capes.first().id)
        assertTrue(VisionCosmetics.auras.all { it.particle.startsWith("minecraft:") })
        assertTrue(VisionCosmetics.auras.all { it.pattern in setOf("ring", "orbit", "rise") })
    }

    @Test
    fun `outfit export parses equipped cape aura and uploads`() {
        val state = VisionCosmetics.parseOutfit(
            """
            {"uuid":"00000000-0000-0000-0000-000000000001",
             "equipped":{"cape":"upload:cape:20000-my-cape.png","aura":"aura-fire"},
             "uploads":{"20000":{"name":"my cape","kind":"cape","file":"20000-my-cape.png","width":512,"height":256}}}
            """.trimIndent(),
        )
        assertEquals("upload:cape:20000-my-cape.png", state.capeValue)
        assertEquals("aura-fire", state.auraValue)
        assertEquals(1, state.uploads.size)
        assertEquals(20000, state.uploads[0].numericId)
        assertEquals("my cape", state.uploads[0].name)
    }

    @Test
    fun `empty outfit export has nothing equipped`() {
        val state = VisionCosmetics.parseOutfit("""{"uuid":"x","equipped":{},"uploads":{}}""")
        assertNull(state.capeValue)
        assertNull(state.auraValue)
        assertTrue(state.uploads.isEmpty())
    }
}
