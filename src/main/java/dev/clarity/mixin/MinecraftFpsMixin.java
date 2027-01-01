package dev.clarity.mixin;

import dev.clarity.modules.visual.FakeFps;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public class MinecraftFpsMixin {
    @Inject(method = "getFps", at = @At("RETURN"), cancellable = true)
    private void cl$fakeFps(CallbackInfoReturnable callbackInfoReturnable) {
        int i = callbackInfoReturnable.getReturnValueI();
        int j = FakeFps.show(i);
        if (j != i) {
            callbackInfoReturnable.setReturnValue(j);
        }
    }
}
