package dev.clarity.mixin;

import dev.clarity.modules.combat.KeepSprint;
import dev.clarity.modules.utility.GhostHand;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class GhostHandMixin {
    @Inject(method = "handleKeybinds", at = @At("HEAD"))
    private void cl$ghostHandHandleKeybinds(CallbackInfo callbackInfo) {
        Minecraft minecraft = (Minecraft) (Object) this;
        if (minecraft.player != null && minecraft.level != null) {
            KeepSprint.onInput(minecraft);
            GhostHand ghostHand = GhostHand.getInstance();
            if (ghostHand != null && ghostHand.isEnabled()) {
                ghostHand.onPick(minecraft);
            }
        }
    }
}
