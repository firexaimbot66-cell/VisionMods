package org.polyfrost.compose.minecraft.mixin.render;

//? if >= 1.21.8 {
//? if >= 26.1 {
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
//?} else
//import net.minecraft.client.gui.render.state.GuiItemRenderState;
import org.polyfrost.compose.minecraft.render.blaze.GuiItemCut;
import org.polyfrost.compose.minecraft.render.blaze.GuiItemSlotSizes;
import org.polyfrost.compose.minecraft.render.blaze.GuiItemTint;
import org.polyfrost.compose.minecraft.render.blaze.GuiItemTintState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(GuiItemRenderState.class)
public class Mixin_GuiItemRenderStateTint implements GuiItemTintState {
    @Unique
    private final int polycompose$tint = GuiItemTint.color;

    @Unique
    private final float[] polycompose$warp = GuiItemTint.warp;

    @Unique
    private final float polycompose$reservePx = GuiItemTint.reservePx;

    @Unique
    private final GuiItemCut polycompose$cut = GuiItemTint.cut;

    @Unique
    private GuiItemSlotSizes.Size<?> polycompose$size;

    @Override
    public int polycompose$tint() {
        return this.polycompose$tint;
    }

    @Override
    public float[] polycompose$warp() {
        return this.polycompose$warp;
    }

    @Override
    public float polycompose$reservePx() {
        return this.polycompose$reservePx;
    }

    @Override
    public GuiItemCut polycompose$cut() {
        return this.polycompose$cut;
    }

    @Override
    public GuiItemSlotSizes.Size<?> polycompose$size() {
        return this.polycompose$size;
    }

    @Override
    public void polycompose$setSize(GuiItemSlotSizes.Size<?> size) {
        this.polycompose$size = size;
    }
}
//?}
