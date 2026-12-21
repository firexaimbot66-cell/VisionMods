package org.polyfrost.compose.minecraft.render.blaze

//? if >= 1.21.8 {
//? if 26.3 {
/*import com.mojang.renderpearl.api.pipeline.RenderPipeline
*///?} else
import com.mojang.blaze3d.pipeline.RenderPipeline
//? if >= 26.4
import net.minecraft.client.gui.GuiPipeline
import com.mojang.blaze3d.vertex.VertexConsumer
import org.joml.Matrix3x2f
import org.joml.Matrix3x2fc
import org.joml.Vector2f
import org.polyfrost.compose.minecraft.render.ColorMath

// each GuiItemRenderState saves the value when it's created, since vanilla blits items after the draw returns
object GuiItemTint {
    const val OPAQUE: Int = -1

    @JvmField
    var color: Int = OPAQUE

    @JvmField
    var warp: FloatArray? = null

    @JvmField
    var reservePx: Float = 0f

    @JvmField
    var cut: GuiItemCut? = null
}

class GuiItemCut(@JvmField val pipeline: RenderPipeline, private val pose: Matrix3x2f, private val verts: FloatArray, private val colors: IntArray) {
    //? if >= 26.4 {
    fun guiPipeline(): GuiPipeline = guiPipelineOf(pipeline)

    //?}
    fun faded(alpha: Float) = GuiItemCut(pipeline, pose, verts, IntArray(colors.size) { ColorMath.fadeColor(colors[it], alpha, true) })

    fun shifted(dx: Int, dy: Int) = GuiItemCut(pipeline, Matrix3x2f().translation(-dx.toFloat(), -dy.toFloat()).mul(pose), verts, colors)

    fun moved(gx: Float, gy: Float) = GuiItemCut(pipeline, Matrix3x2f().translation(gx, gy).mul(pose), verts, colors)

    fun build(consumer: VertexConsumer, x0: Int, y0: Int, x1: Int, y1: Int, u0: Float, u1: Float, v0: Float, v1: Float, itemX: Int, itemY: Int, z: Float) {
        val su = (u1 - u0) / (x1 - x0)
        val sv = (v1 - v0) / (y1 - y0)
        val ox = itemX - x0
        val oy = itemY - y0
        for (i in colors.indices) {
            val o = i * 4
            val u = u0 + (ox + 16f * verts[o + 2]) * su
            val v = v0 + (oy + 16f * verts[o + 3]) * sv
            consumer.addVertexWith2DPose(pose, verts[o], verts[o + 1]).setUv(u, v).setColor(colors[i])
        }
    }
}

interface GuiItemTintState {
    fun `polycompose$tint`(): Int

    fun `polycompose$warp`(): FloatArray?

    fun `polycompose$reservePx`(): Float

    fun `polycompose$cut`(): GuiItemCut?

    fun `polycompose$size`(): GuiItemSlotSizes.Size<*>?

    fun `polycompose$setSize`(size: GuiItemSlotSizes.Size<*>)
}

interface WarpedBlit {
    fun `polycompose$setWarp`(warp: FloatArray?)

    fun `polycompose$setCut`(cut: GuiItemCut?, itemX: Int, itemY: Int)
}

object GuiItemWarp {
    private const val STEPS = 4
    private val point = Vector2f()

    fun squareToQuad(quad: FloatArray): FloatArray? {
        val x0 = quad[0]; val y0 = quad[1]
        val x1 = quad[2]; val y1 = quad[3]
        val x2 = quad[4]; val y2 = quad[5]
        val x3 = quad[6]; val y3 = quad[7]
        val dx1 = x1 - x2; val dx2 = x3 - x2; val dx3 = x0 - x1 + x2 - x3
        val dy1 = y1 - y2; val dy2 = y3 - y2; val dy3 = y0 - y1 + y2 - y3
        val den = dx1 * dy2 - dx2 * dy1
        if (den == 0f || !den.isFinite()) return null
        val g = (dx3 * dy2 - dx2 * dy3) / den
        val h = (dx1 * dy3 - dx3 * dy1) / den
        val warp = floatArrayOf(
            (x1 - x0 + g * x1) / 16f, (x3 - x0 + h * x3) / 16f, x0,
            (y1 - y0 + g * y1) / 16f, (y3 - y0 + h * y3) / 16f, y0,
            g / 16f, h / 16f,
        )
        return if (warp.all { it.isFinite() }) warp else null
    }

    @JvmStatic
    fun build(
        consumer: VertexConsumer, pose: Matrix3x2fc, warp: FloatArray,
        x0: Int, y0: Int, x1: Int, y1: Int, u0: Float, u1: Float, v0: Float, v1: Float, color: Int, z: Float,
    ) {
        for (j in 0 until STEPS) for (i in 0 until STEPS) {
            vertex(consumer, pose, warp, x0, y0, x1, y1, u0, u1, v0, v1, color, z, i, j)
            vertex(consumer, pose, warp, x0, y0, x1, y1, u0, u1, v0, v1, color, z, i, j + 1)
            vertex(consumer, pose, warp, x0, y0, x1, y1, u0, u1, v0, v1, color, z, i + 1, j + 1)
            vertex(consumer, pose, warp, x0, y0, x1, y1, u0, u1, v0, v1, color, z, i + 1, j)
        }
    }

    private fun vertex(
        consumer: VertexConsumer, pose: Matrix3x2fc, w: FloatArray,
        x0: Int, y0: Int, x1: Int, y1: Int, u0: Float, u1: Float, v0: Float, v1: Float, color: Int, z: Float, i: Int, j: Int,
    ) {
        val fx = i.toFloat() / STEPS
        val fy = j.toFloat() / STEPS
        val lx = x0 + (x1 - x0) * fx
        val ly = y0 + (y1 - y0) * fy
        val q = (w[6] * lx + w[7] * ly + 1f).coerceAtLeast(1e-3f)
        pose.transformPosition((w[0] * lx + w[1] * ly + w[2]) / q, (w[3] * lx + w[4] * ly + w[5]) / q, point)
        consumer.addVertex(point.x, point.y, z).setUv(u0 + (u1 - u0) * fx, v0 + (v1 - v0) * fy).setColor(color)
    }
}
//?}
