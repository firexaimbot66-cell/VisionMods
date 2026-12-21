package org.polyfrost.compose.minecraft.mixin.render;

//? if >= 1.21.8 && < 26.1 {
/*import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.state.GuiItemRenderState;
import net.minecraft.client.gui.render.state.GuiRenderState;
import org.polyfrost.compose.minecraft.render.blaze.GuiItemAtlasPasses;
import org.polyfrost.compose.minecraft.render.blaze.GuiItemSlotSizes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderer.class)
public class Mixin_GuiItemAtlasPasses {
    @Shadow
    @Final
    GuiRenderState renderState;

    @Mutable
    @Shadow
    @Final
    private Map<Object, Object> atlasPositions;

    @Shadow
    private GpuTexture itemsAtlas;

    @Shadow
    private GpuTextureView itemsAtlasView;

    @Shadow
    private GpuTexture itemsAtlasDepth;

    @Shadow
    private GpuTextureView itemsAtlasDepthView;

    @Shadow
    private int itemAtlasX;

    @Shadow
    private int itemAtlasY;

    @Unique
    private GuiItemAtlasPasses polycompose$passes;

    @Shadow
    private void prepareItemElements() {
        throw new AssertionError();
    }

    @Shadow
    private void invalidateItemAtlas() {
        throw new AssertionError();
    }

    @Inject(method = "prepare", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;prepareItemElements()V"))
    private void polycompose$assignSizes(CallbackInfo ci) {
        GuiItemAtlasPasses passes = this.polycompose$passes;
        if (passes == null) {
            passes = new GuiItemAtlasPasses(this::polycompose$release);
            this.polycompose$passes = passes;
        }
        passes.assign(this.renderState, Minecraft.getInstance().getWindow().getGuiScale());
    }

    @Inject(method = "prepare", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;prepareItemElements()V", shift = At.Shift.AFTER))
    private void polycompose$prepareSizedItems(CallbackInfo ci) {
        GuiItemAtlasPasses passes = this.polycompose$passes;
        if (passes == null || GuiItemAtlasPasses.current != null) {
            return;
        }
        List<GuiItemSlotSizes.Size<GuiItemAtlasPasses.Fields>> ready = passes.ready();
        for (int index = 0; index < ready.size(); index++) {
            GuiItemSlotSizes.Size<GuiItemAtlasPasses.Fields> size = ready.get(index);
            GuiItemAtlasPasses.Fields fields = size.getHolder();
            this.polycompose$swap(fields);
            GuiItemAtlasPasses.begin(this.renderState, size);
            try {
                this.prepareItemElements();
            } finally {
                GuiItemAtlasPasses.end();
                this.polycompose$swap(fields);
            }
        }
    }

    @Unique
    private void polycompose$release(GuiItemAtlasPasses.Fields fields) {
        this.polycompose$swap(fields);
        this.invalidateItemAtlas();
        this.polycompose$swap(fields);
    }

    @Unique
    private void polycompose$swap(GuiItemAtlasPasses.Fields fields) {
        Map<Object, Object> positions = this.atlasPositions;
        this.atlasPositions = fields.positions;
        fields.positions = positions;
        GpuTexture atlas = this.itemsAtlas;
        this.itemsAtlas = fields.atlas;
        fields.atlas = atlas;
        GpuTextureView atlasView = this.itemsAtlasView;
        this.itemsAtlasView = fields.atlasView;
        fields.atlasView = atlasView;
        GpuTexture depth = this.itemsAtlasDepth;
        this.itemsAtlasDepth = fields.depth;
        fields.depth = depth;
        GpuTextureView depthView = this.itemsAtlasDepthView;
        this.itemsAtlasDepthView = fields.depthView;
        fields.depthView = depthView;
        int x = this.itemAtlasX;
        this.itemAtlasX = fields.x;
        fields.x = x;
        int y = this.itemAtlasY;
        this.itemAtlasY = fields.y;
        fields.y = y;
    }

    @ModifyArg(method = "prepareItemElements", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/state/GuiRenderState;forEachItem(Ljava/util/function/Consumer;)V"))
    private Consumer<GuiItemRenderState> polycompose$passItems(Consumer<GuiItemRenderState> consumer) {
        GuiItemAtlasPasses passes = this.polycompose$passes;
        return passes == null ? consumer : passes.filter(consumer);
    }

    @Expression("16 * ?")
    @ModifyExpressionValue(method = "prepareItemElements", at = @At("MIXINEXTRAS:EXPRESSION"))
    private int polycompose$passSlotSize(int original) {
        GuiItemSlotSizes.Size<?> pass = GuiItemAtlasPasses.current;
        return pass != null ? pass.getSlotSize() : original;
    }

    @Inject(method = "incrementFrameNumber", at = @At("HEAD"))
    private void polycompose$endSizedFrame(CallbackInfo ci) {
        if (this.polycompose$passes != null) {
            this.polycompose$passes.endFrame();
        }
    }

    @Inject(method = "close", at = @At("RETURN"))
    private void polycompose$closeSizes(CallbackInfo ci) {
        if (this.polycompose$passes != null) {
            this.polycompose$passes.close();
        }
    }
}
*///?}
