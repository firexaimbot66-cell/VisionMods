package org.polyfrost.compose.minecraft.mixin.render;

//? if >= 26.4 {
import com.mojang.blaze3d.platform.NativeImage;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.renderer.texture.SkinTextureDownloader;
import net.minecraft.core.ClientAsset;
import org.polyfrost.compose.minecraft.mc.SkinHeads;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SkinTextureDownloader.class)
public class Mixin_SkinPixels {
    @Inject(method = "registerTextureInManager", at = @At("HEAD"))
    private void polycompose$keepPixels(ClientAsset.Texture texture, NativeImage image, CallbackInfoReturnable<CompletableFuture<ClientAsset.Texture>> cir) {
        SkinHeads.register(texture.texturePath(), image);
    }
}
//?}
