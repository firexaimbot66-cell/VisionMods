package org.polyfrost.compose.minecraft.mixin.render;

//? if >= 26.1 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.gui.render.GuiItemAtlas;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.item.TrackingItemStackRenderState;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.polyfrost.compose.minecraft.render.blaze.GuiItemAtlasSizes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//? if < 26.2 {
/*import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
*///?}

@Mixin(GuiRenderer.class)
public abstract class Mixin_GuiItemAtlasSizes {
    @Shadow
    @Final
    private GuiRenderState renderState;

    @Shadow
    @Final
    private FeatureRenderDispatcher featureRenderDispatcher;

    //? if < 26.2 {
    /*@Shadow
    @Final
    private SubmitNodeCollector submitNodeCollector;

    @Shadow
    @Final
    private MultiBufferSource.BufferSource bufferSource;
    *///?}

    @Shadow
    private int cachedGuiScale;

    @Unique
    private GuiItemAtlasSizes polycompose$sizes;

    @Unique
    private GuiItemAtlasSizes polycompose$sizes() {
        GuiItemAtlasSizes sizes = this.polycompose$sizes;
        if (sizes == null) {
            //? if >= 26.2 {
            sizes = new GuiItemAtlasSizes((textureSize, slotSize) -> new GuiItemAtlas(this.featureRenderDispatcher, textureSize, slotSize));
            //?} else
            //sizes = new GuiItemAtlasSizes((textureSize, slotSize) -> new GuiItemAtlas(this.submitNodeCollector, this.featureRenderDispatcher, this.bufferSource, textureSize, slotSize));
            this.polycompose$sizes = sizes;
        }
        return sizes;
    }

    @Inject(method = "prepareItemElements", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;prepareItemAtlas(Ljava/util/Set;I)Lnet/minecraft/client/gui/render/GuiItemAtlas;"))
    private void polycompose$prepareSizedAtlases(CallbackInfo ci) {
        this.polycompose$sizes().prepare(this.renderState, this.cachedGuiScale);
    }

    // a wrap, not a receiver change, so ImmediatelyFast's vanilla-size animated atlas can't take sized items
    @WrapOperation(method = "lambda$prepareItemElements$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiItemAtlas;getOrUpdate(Lnet/minecraft/client/renderer/item/TrackingItemStackRenderState;)Lnet/minecraft/client/gui/render/GuiItemAtlas$SlotView;"))
    private GuiItemAtlas.SlotView polycompose$sizedSlot(GuiItemAtlas atlas, TrackingItemStackRenderState item, Operation<GuiItemAtlas.SlotView> original,
                                                       @Local(argsOnly = true) GuiItemRenderState itemState) {
        GuiItemAtlasSizes sizes = this.polycompose$sizes;
        GuiItemAtlas sized = sizes == null ? null : sizes.atlasFor(itemState);
        if (sized != null) {
            GuiItemAtlas.SlotView slot = sized.getOrUpdate(item);
            if (slot != null) {
                return slot;
            }
        }
        return original.call(atlas, item);
    }

    @Inject(method = "endFrame", at = @At("RETURN"))
    private void polycompose$endSizedAtlases(CallbackInfo ci) {
        if (this.polycompose$sizes != null) {
            this.polycompose$sizes.endFrame();
        }
    }

    @Inject(method = "invalidateItemAtlas", at = @At("RETURN"))
    private void polycompose$invalidateSizedAtlases(CallbackInfo ci) {
        if (this.polycompose$sizes != null) {
            this.polycompose$sizes.close();
        }
    }

    @Inject(method = "close", at = @At("RETURN"))
    private void polycompose$closeSizedAtlases(CallbackInfo ci) {
        if (this.polycompose$sizes != null) {
            this.polycompose$sizes.close();
        }
    }
}
//?}
