package dev.clarity.mixin.world;

import com.mojang.renderpearl.backend.opengl.GlStateManager;
import dev.clarity.Unload;
import dev.clarity.render.world.WorldWave;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(GlStateManager.class)
public class WorldGlStateMixin {
    @ModifyVariable(method = "glShaderSource", at = @At("HEAD"), argsOnly = true, require = 0)
    private String clarity$windInTerrain(String string) {
        return Unload.isUnloaded() ? string : WorldWave.patchSource(string);
    }
}
