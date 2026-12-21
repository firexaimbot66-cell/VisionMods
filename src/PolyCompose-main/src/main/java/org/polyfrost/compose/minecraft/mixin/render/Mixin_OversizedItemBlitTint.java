package org.polyfrost.compose.minecraft.mixin.render;

//? if >= 1.21.8 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
//? if >= 26.1 {
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.pip.OversizedItemRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
//?} else {
/*import net.minecraft.client.gui.render.state.BlitRenderState;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.gui.render.state.pip.OversizedItemRenderState;
import net.minecraft.client.gui.render.state.pip.PictureInPictureRenderState;
*///?}
import org.polyfrost.compose.minecraft.render.blaze.GuiItemTintState;
import org.polyfrost.compose.minecraft.render.blaze.WarpedBlit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PictureInPictureRenderer.class, priority = 1100)
public class Mixin_OversizedItemBlitTint {
    @Unique
    private GuiItemTintState polycompose$blitTint;

    @Unique
    private OversizedItemRenderState polycompose$blitItem;

    @Inject(method = "blitTexture", at = @At("HEAD"))
    private void polycompose$captureItem(PictureInPictureRenderState state, GuiRenderState guiRenderState, CallbackInfo ci) {
        if (state instanceof OversizedItemRenderState oversized && (Object) oversized.guiItemRenderState() instanceof GuiItemTintState tint) {
            this.polycompose$blitItem = oversized;
            this.polycompose$blitTint = tint;
        } else {
            this.polycompose$blitItem = null;
            this.polycompose$blitTint = null;
        }
    }

    @ModifyExpressionValue(method = "blitTexture", at = @At(value = "CONSTANT", args = "intValue=-1"))
    private int polycompose$fadeItem(int original) {
        GuiItemTintState tint = this.polycompose$blitTint;
        return original == -1 && tint != null ? tint.polycompose$tint() : original;
    }

    //? if >= 26.1 {
    @ModifyExpressionValue(method = "blitTexture", at = @At(value = "NEW", target = "net/minecraft/client/renderer/state/gui/BlitRenderState"))
    //?} else
    //@ModifyExpressionValue(method = "blitTexture", at = @At(value = "NEW", target = "net/minecraft/client/gui/render/state/BlitRenderState"))
    private BlitRenderState polycompose$warpItem(BlitRenderState blit) {
        GuiItemTintState tint = this.polycompose$blitTint;
        OversizedItemRenderState oversized = this.polycompose$blitItem;
        if (tint != null && oversized != null) {
            WarpedBlit warped = (WarpedBlit) (Object) blit;
            warped.polycompose$setWarp(tint.polycompose$warp());
            warped.polycompose$setCut(tint.polycompose$cut(), oversized.guiItemRenderState().x(), oversized.guiItemRenderState().y());
        }
        this.polycompose$blitItem = null;
        this.polycompose$blitTint = null;
        return blit;
    }
}
//?}
