package dev.clarity.mixin.world;

import com.mojang.renderpearl.backend.opengl.GlProgram;
import com.mojang.renderpearl.backend.opengl.GlRenderPipeline;
import dev.clarity.render.world.WorldWave;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GlRenderPipeline.class)
public class WorldPipelineMixin {
    @Shadow @Final private GlProgram program;

    @Inject(method = "bind", at = @At("TAIL"), require = 0)
    private void clarity$windUniforms(CallbackInfo callbackInfo) {
        WorldWave.onUseProgram(this.program.getProgramId());
    }
}
