package dev.clarity.mixin;

import dev.clarity.modules.utility.NameProtect;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerInfo.class)
public abstract class NameProtectTabListMixin {
    @Inject(method = "getTabListDisplayName", at = @At("RETURN"), cancellable = true)
    private void cl$nameProtectTabList(CallbackInfoReturnable callbackInfoReturnable) {
        PlayerInfo playerInfo = (PlayerInfo) (Object) this;
        Component component = (Component) callbackInfoReturnable.getReturnValue();
        Component component1 = NameProtect.tabName(playerInfo.getProfile().name(), component);
        if (component1 != component) {
            callbackInfoReturnable.setReturnValue(component1);
        }
    }
}
