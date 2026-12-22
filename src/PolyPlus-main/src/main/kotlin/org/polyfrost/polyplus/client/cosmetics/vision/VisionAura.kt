package org.polyfrost.polyplus.client.cosmetics.vision

import net.minecraft.client.Minecraft
import net.minecraft.core.particles.SimpleParticleType
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.resources.Identifier
import org.polyfrost.oneconfig.api.event.v1.eventHandler
import org.polyfrost.oneconfig.api.event.v1.events.TickEvent
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Renders the equipped Vision aura (launcher Wardrobe) as client-side
 * particles around the local player, using Minecraft's own particle types
 * and the catalog's ring/orbit/rise recipes. Client-side only: other players
 * do not see it without a sync backend.
 */
internal object VisionAura {
    private var accumulator = 0.0
    private var angle = 0.0
    private var cachedParticleId: String? = null
    private var cachedParticle: SimpleParticleType? = null

    fun register() {
        eventHandler<TickEvent.End> { tick() }
    }

    private fun particleType(id: String): SimpleParticleType? {
        if (id == cachedParticleId) return cachedParticle
        val key = Identifier.tryParse(id)
        val type = key?.let { BuiltInRegistries.PARTICLE_TYPE.getOptional(it).orElse(null) }
            as? SimpleParticleType
        cachedParticleId = id
        cachedParticle = type
        return type
    }

    private fun tick() {
        val aura = VisionCosmetics.equippedAura() ?: run {
            accumulator = 0.0
            return
        }
        val minecraft = Minecraft.getInstance()
        val player = minecraft.player ?: return
        val level = minecraft.level ?: return
        if (player.isSpectator || player.isInvisible) return
        val type = particleType(aura.particle) ?: return

        accumulator += aura.rate / 20.0
        val count = accumulator.toInt()
        accumulator -= count
        angle += aura.speed * 0.12

        val cx = player.x
        val cy = player.y
        val cz = player.z
        repeat(count) { i ->
            when (aura.pattern) {
                "orbit" -> {
                    val a = angle + i * (Math.PI * 2.0 / maxOf(count, 1))
                    val x = cx + cos(a) * aura.radius
                    val z = cz + sin(a) * aura.radius
                    val y = cy + 0.9 + sin(angle * 2.0 + i) * 0.35
                    level.addParticle(
                        type, x, y, z,
                        -sin(a) * 0.02 * aura.speed,
                        aura.rise * 0.02,
                        cos(a) * 0.02 * aura.speed,
                    )
                }
                "rise" -> {
                    val a = Random.nextDouble(Math.PI * 2.0)
                    val r = aura.radius * (0.4 + Random.nextDouble(0.6))
                    level.addParticle(
                        type,
                        cx + cos(a) * r,
                        cy + 0.15 + Random.nextDouble(0.5),
                        cz + sin(a) * r,
                        0.0,
                        aura.rise * 0.05,
                        0.0,
                    )
                }
                else -> { // ring
                    val a = Random.nextDouble(Math.PI * 2.0)
                    level.addParticle(
                        type,
                        cx + cos(a) * aura.radius,
                        cy + 0.1 + Random.nextDouble(0.35),
                        cz + sin(a) * aura.radius,
                        -sin(a) * 0.015 * aura.speed,
                        aura.rise * 0.03,
                        cos(a) * 0.015 * aura.speed,
                    )
                }
            }
        }
    }
}
