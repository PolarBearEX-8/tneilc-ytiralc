package dev.clarity.mixin;

import dev.clarity.friends.Friend;
import dev.clarity.friends.FriendManager;
import dev.clarity.friends.Friends;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerInfo.class)
public abstract class FriendTabListMixin {
    @Inject(method = "getTabListDisplayName", at = @At("RETURN"), cancellable = true)
    private void cl$friendTabList(CallbackInfoReturnable callbackInfoReturnable) {
        if (FriendManager.enabled() && FriendManager.bool("Tab List")) {
            PlayerInfo playerInfo = (PlayerInfo) (Object) this;
            String string = playerInfo.getProfile().name();
            Friend friend = FriendManager.get(playerInfo.getProfile().id().toString(), string);
            if (friend != null) {
                Object object = (Component) callbackInfoReturnable.getReturnValue();
                if (object == null) {
                    object = Component.literal(string);
                }

                Component component = Friends.decorate((Component) object, friend, string);
                if (component != object) {
                    callbackInfoReturnable.setReturnValue(component);
                }
            }
        }
    }
}
