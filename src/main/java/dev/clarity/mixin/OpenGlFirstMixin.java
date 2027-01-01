package dev.clarity.mixin;

import com.mojang.renderpearl.api.device.GpuBackend;
import com.mojang.renderpearl.backend.opengl.GlBackend;
import java.util.Arrays;
import java.util.Comparator;
import net.minecraft.client.PreferredGraphicsApi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PreferredGraphicsApi.class)
public class OpenGlFirstMixin {
    @Inject(method = "getBackendsToTry", at = @At("RETURN"), cancellable = true)
    private void clarity$openGlFirst(CallbackInfoReturnable callbackInfoReturnable) {
        GpuBackend[] gpuBackends = (GpuBackend[]) callbackInfoReturnable.getReturnValue();
        if (gpuBackends != null
                && gpuBackends.length >= 2
                && !(gpuBackends[0] instanceof GlBackend)) {
            GpuBackend[] gpuBackends1 = (GpuBackend[]) gpuBackends.clone();
            Arrays.sort(
                    gpuBackends1,
                    Comparator.comparing(gpuBackend -> !(gpuBackend instanceof GlBackend)));
            callbackInfoReturnable.setReturnValue(gpuBackends1);
        }
    }
}
