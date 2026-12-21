package org.polyfrost.compose.minecraft.mixin.render;

//? if >= 26.3 {
//? if 26.3 {
/*import com.mojang.renderpearl.api.pipeline.ShaderSource;
*///?} else
import com.mojang.blaze3d.pipeline.ShaderSource;
import net.minecraft.client.renderer.GameRenderer;
import org.polyfrost.compose.minecraft.render.blaze.JarShaderSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(GameRenderer.class)
public class Mixin_FallbackShaderSource {
    @ModifyArg(method = "preloadUiShader", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/pipeline/PipelineCache;<init>"), index = 1)
    private static ShaderSource polycompose$jarShaders(ShaderSource source) {
        return new JarShaderSource(source);
    }
}
//?}
