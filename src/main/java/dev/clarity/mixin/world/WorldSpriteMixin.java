package dev.clarity.mixin.world;

import dev.clarity.render.world.WorldWave;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TextureAtlasSprite.class)
public class WorldSpriteMixin {
    @Inject(method = "<init>*", at = @At("RETURN"), require = 0)
    private void clarity$madeSprite(CallbackInfo callbackInfo) {
        WorldWave.onSprite(this);
    }
}
