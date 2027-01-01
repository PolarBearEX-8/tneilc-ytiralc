package dev.clarity.bridge;

import java.nio.charset.StandardCharsets;
import dev.clarity.friends.Friend;
import dev.clarity.friends.FriendManager;
import dev.clarity.friends.Friends;
import dev.clarity.modules.utility.NameProtect;
import dev.clarity.modules.visual.ArmorShaders;
import dev.clarity.modules.visual.GothicArms;
import dev.clarity.modules.visual.Nametags;
import dev.clarity.render.PoseCapture;
import dev.clarity.render.armor.ArmourSnap;
import dev.clarity.render.esp.ShaderEspRenderer;
import dev.clarity.render.worldfx.GoreFx;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class EntityRendererBridge {
    private EntityRendererBridge() {}

    public static void onExtractRenderStateTail(Object object, Object object1, float f) {
        Entity entity = (Entity) object;
        EntityRenderState entityRenderState = (EntityRenderState) object1;

        try {
            if (entity instanceof Player player && FriendManager.bool("Nametags")) {
                Friend friend = Friends.of(player);
                Component component = entityRenderState.nameTag;
                if (friend != null && component != null) {
                    Component component1 =
                            Friends.decorate(component, friend, Friends.nameOf(player));
                    if (component1 != component) {
                        entityRenderState.nameTag = component1;
                    }
                }
            }
        } catch (Throwable throwable7) {
        }

        try {
            if (Nametags.hidesVanilla(entity)) {
                entityRenderState.nameTag = null;
                entityRenderState.scoreText = null;
            }
        } catch (Throwable throwable6) {
        }

        try {
            ShaderEspRenderer.tagState(entity, entityRenderState);
        } catch (Throwable throwable5) {
        }

        try {
            GothicArms.note(entity, entityRenderState);
        } catch (Throwable throwable4) {
        }

        try {
            if (entity instanceof LivingEntity
                    && !(entity instanceof Player)
                    && entityRenderState instanceof HumanoidRenderState) {
                PoseCapture.link(entity, entityRenderState);
            }
        } catch (Throwable throwable3) {
        }

        try {
            ArmorShaders.noteState(entity, entityRenderState);
        } catch (Throwable throwable2) {
        }

        try {
            ArmourSnap.note(entity, entityRenderState);
        } catch (Throwable throwable1) {
        }

        try {
            if (entityRenderState.nameTag != null && NameProtect.hidesNametag(entity)) {
                entityRenderState.nameTag = NameProtect.replaceInTree(entityRenderState.nameTag);
            }
        } catch (Throwable throwable) {
        }
    }

    public static boolean shouldHideCorpse(Object object) {
        try {
            if (object == null) {
                return false;
            }

            Entity entity = (Entity) object;
            if (ShaderEspRenderer.isHidden(entity.getId())) {
                return true;
            }

            try {
                if (GoreFx.hides(entity)) {
                    return true;
                }
            } catch (Throwable throwable) {
            }
        } catch (Throwable throwable1) {
        }

        return false;
    }
}
