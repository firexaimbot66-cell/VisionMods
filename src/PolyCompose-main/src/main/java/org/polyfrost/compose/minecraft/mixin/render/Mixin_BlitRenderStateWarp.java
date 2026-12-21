package org.polyfrost.compose.minecraft.mixin.render;

//? if >= 1.21.8 {
//? if 26.3 {
/*import com.mojang.renderpearl.api.pipeline.RenderPipeline;
*///?} else
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
//? if >= 26.4
import net.minecraft.client.gui.GuiPipeline;
//? if >= 26.1 {
import net.minecraft.client.renderer.state.gui.BlitRenderState;
//?} else
//import net.minecraft.client.gui.render.state.BlitRenderState;
import org.polyfrost.compose.minecraft.render.blaze.GuiItemCut;
import org.polyfrost.compose.minecraft.render.blaze.GuiItemWarp;
import org.polyfrost.compose.minecraft.render.blaze.WarpedBlit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlitRenderState.class)
public class Mixin_BlitRenderStateWarp implements WarpedBlit {
    @Unique
    private float[] polycompose$warp;

    @Unique
    private GuiItemCut polycompose$cut;

    @Unique
    private int polycompose$itemX;

    @Unique
    private int polycompose$itemY;

    @Override
    public void polycompose$setWarp(float[] warp) {
        this.polycompose$warp = warp;
    }

    @Override
    public void polycompose$setCut(GuiItemCut cut, int itemX, int itemY) {
        this.polycompose$cut = cut;
        this.polycompose$itemX = itemX;
        this.polycompose$itemY = itemY;
    }

    @Inject(method = "pipeline", at = @At("HEAD"), cancellable = true)
    //~ if >= 26.4 '<RenderPipeline>' -> '<GuiPipeline>'
    private void polycompose$cutPipeline(CallbackInfoReturnable<GuiPipeline> cir) {
        GuiItemCut cut = this.polycompose$cut;
        //~ if >= 26.4 'cut.pipeline)' -> 'cut.guiPipeline())'
        if (cut != null) cir.setReturnValue(cut.guiPipeline());
    }

    @Inject(method = "buildVertices", at = @At("HEAD"), cancellable = true)
    private void polycompose$warpVertices(VertexConsumer consumer, CallbackInfo ci) {
        float z = 0f;
        BlitRenderState self = (BlitRenderState) (Object) this;
        GuiItemCut cut = this.polycompose$cut;
        if (cut != null) {
            cut.build(consumer, self.x0(), self.y0(), self.x1(), self.y1(), self.u0(), self.u1(), self.v0(), self.v1(), this.polycompose$itemX, this.polycompose$itemY, z);
            ci.cancel();
            return;
        }
        float[] warp = this.polycompose$warp;
        if (warp == null) return;
        GuiItemWarp.build(consumer, self.pose(), warp, self.x0(), self.y0(), self.x1(), self.y1(), self.u0(), self.u1(), self.v0(), self.v1(), self.color(), z);
        ci.cancel();
    }
}
//?}
