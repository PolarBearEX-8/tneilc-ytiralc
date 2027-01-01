package dev.clarity.mixin.world;

import com.mojang.renderpearl.backend.opengl.GlProgram;
import dev.clarity.render.world.WorldWave;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GlProgram.class)
public class WorldProgramMixin {
    @Shadow @Final private int programId;

    @Inject(method = "close", at = @At("HEAD"), require = 0)
    private void clarity$forgetProgram(CallbackInfo callbackInfo) {
        WorldWave.onDeleteProgram(this.programId);
    }
}
