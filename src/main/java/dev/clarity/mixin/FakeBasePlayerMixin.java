package dev.clarity.mixin;

import dev.clarity.modules.visual.FakeSurroundings;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public class FakeBasePlayerMixin {
    @Inject(method = "sendPosition", at = @At("HEAD"), cancellable = true)
    private void cl$standStill(CallbackInfo callbackInfo) {
        if (FakeSurroundings.sendStill()) {
            callbackInfo.cancel();
        }
    }
}
