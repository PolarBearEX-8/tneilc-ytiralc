package dev.clarity.mixin;

import dev.clarity.Unload;
import dev.clarity.modules.combat.CrystalAura;
import dev.clarity.modules.utility.SilentTotem;
import dev.clarity.modules.visual.GothicArms;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class CrystalAuraUseMixin {
    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void cl$crystalAuraUse(CallbackInfo callbackInfo) {
        if (!Unload.isUnloaded()) {
            if (CrystalAura.suppressUse() || GothicArms.blocksUse() || SilentTotem.holdsClicks()) {
                callbackInfo.cancel();
            }
        }
    }
}
