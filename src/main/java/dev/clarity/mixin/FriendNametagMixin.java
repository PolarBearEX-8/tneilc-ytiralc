package dev.clarity.mixin;

import dev.clarity.friends.Friend;
import dev.clarity.friends.FriendManager;
import dev.clarity.friends.Friends;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = EntityRenderer.class, priority = 950)
public abstract class FriendNametagMixin {
    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void cl$friendNametag(
            Entity entity,
            EntityRenderState entityRenderState,
            float f,
            CallbackInfo callbackInfo) {
        if (entity instanceof Player player) {
            if (FriendManager.bool("Nametags")) {
                Friend friend = Friends.of(player);
                if (friend != null) {
                    try {
                        Component component = entityRenderState.nameTag;
                        if (component == null) {
                            return;
                        }

                        Component component1 =
                                Friends.decorate(component, friend, Friends.nameOf(player));
                        if (component1 != component) {
                            entityRenderState.nameTag = component1;
                        }
                    } catch (Exception exception) {
                    }
                }
            }
        }
    }
}
