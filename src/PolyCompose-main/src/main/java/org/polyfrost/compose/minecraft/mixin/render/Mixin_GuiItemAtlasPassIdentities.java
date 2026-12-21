package org.polyfrost.compose.minecraft.mixin.render;

//? if >= 1.21.8 && < 26.1 {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.Set;
import net.minecraft.client.gui.render.state.GuiRenderState;
import org.polyfrost.compose.minecraft.render.blaze.GuiItemAtlasPasses;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GuiRenderState.class)
public class Mixin_GuiItemAtlasPassIdentities {
    @ModifyReturnValue(method = "getItemModelIdentities", at = @At("RETURN"))
    private Set<Object> polycompose$passIdentities(Set<Object> original) {
        return GuiItemAtlasPasses.identities(this, original);
    }
}
*///?}
