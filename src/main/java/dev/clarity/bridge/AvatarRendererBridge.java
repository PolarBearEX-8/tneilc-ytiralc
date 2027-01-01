package dev.clarity.bridge;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleRegistry;
import dev.clarity.modules.movement.SpinBot;
import dev.clarity.modules.utility.Overtick;
import dev.clarity.modules.visual.ArmorShaders;
import dev.clarity.modules.visual.Backbling;
import dev.clarity.modules.visual.BoatSkins;
import dev.clarity.modules.visual.Capes;
import dev.clarity.modules.visual.Cars;
import dev.clarity.modules.visual.Chams;
import dev.clarity.modules.visual.Emotes;
import dev.clarity.modules.visual.MoveAnimations;
import dev.clarity.modules.visual.PlayerModel;
import dev.clarity.render.PoseCapture;
import dev.clarity.render.cape.CapePhysics;
import dev.clarity.render.gothic.GothicCosmetics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.ClientAsset.ResourceTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemStack;

public final class AvatarRendererBridge {
    private AvatarRendererBridge() {}

    public static void onExtractRenderStateTail(Object object, Object object1, float f) {
        Avatar avatar = (Avatar) object;
        AvatarRenderState avatarRenderState = (AvatarRenderState) object1;

        try {
            Chams.updateState(avatar, avatarRenderState);
        } catch (Throwable throwable11) {
        }

        try {
            CapePhysics.track(avatar, avatarRenderState);
        } catch (Throwable throwable10) {
        }

        try {
            if (avatar == Minecraft.getInstance().player) {
                Overtick overtick = (Overtick) ModuleRegistry.get("Overtick");
                if (overtick != null
                        && overtick.isEnabled()
                        && overtick.isElytraStopHeld()
                        && (avatarRenderState.isFallFlying
                                || avatarRenderState.pose == Pose.FALL_FLYING)) {
                    avatarRenderState.isFallFlying = false;
                    avatarRenderState.pose = Pose.STANDING;
                    avatarRenderState.fallFlyingTimeInTicks = 0.0F;
                    avatarRenderState.shouldApplyFlyingYRot = false;
                    avatarRenderState.flyingYRot = 0.0F;
                }
            }
        } catch (Throwable throwable13) {
        }

        try {
            if (avatar == Minecraft.getInstance().player) {
                Capes capes = Capes.INSTANCE;
                if (capes != null && capes.isEnabled()) {
                    Identifier identifier = capes.getActiveTexture();
                    if (identifier != null && avatarRenderState.skin != null) {
                        ResourceTexture resourceTexture =
                                new ResourceTexture(identifier, identifier);
                        avatarRenderState.skin =
                                new PlayerSkin(
                                        avatarRenderState.skin.body(),
                                        resourceTexture,
                                        resourceTexture,
                                        avatarRenderState.skin.model(),
                                        avatarRenderState.skin.secure());
                        avatarRenderState.showCape = true;
                    }
                }
            }
        } catch (Throwable throwable9) {
        }

        try {
            if (avatar == Minecraft.getInstance().player
                    && Backbling.shouldReplaceElytra()
                    && avatarRenderState.chestEquipment != null
                    && avatarRenderState.chestEquipment.has(DataComponents.GLIDER)) {
                avatarRenderState.chestEquipment = ItemStack.EMPTY;
            }
        } catch (Throwable throwable8) {
        }

        try {
            PoseCapture.link(avatar, avatarRenderState);
        } catch (Throwable throwable7) {
        }

        try {
            MoveAnimations.onExtract(avatar, avatarRenderState);
        } catch (Throwable throwable6) {
        }

        try {
            Cars.onExtract(avatar, avatarRenderState);
        } catch (Throwable throwable5) {
        }

        try {
            BoatSkins.onExtract(avatar, avatarRenderState);
        } catch (Throwable throwable4) {
        }

        try {
            GothicCosmetics.onExtract(avatar, avatarRenderState);
        } catch (Throwable throwable3) {
        }

        try {
            if (avatar == Minecraft.getInstance().player && ArmorShaders.hidesArmour()) {
                ItemStack itemStack = ItemStack.EMPTY;
                avatarRenderState.headEquipment = itemStack;
                avatarRenderState.legsEquipment = itemStack;
                avatarRenderState.feetEquipment = itemStack;
                if (avatarRenderState.chestEquipment != null
                        && !avatarRenderState.chestEquipment.has(DataComponents.GLIDER)) {
                    avatarRenderState.chestEquipment = itemStack;
                }
            }
        } catch (Throwable throwable2) {
        }

        try {
            if (avatar == Minecraft.getInstance().player && PlayerModel.isActive()) {
                avatarRenderState.isInvisible = true;
                avatarRenderState.isInvisibleToPlayer = true;
                avatarRenderState.headEquipment = ItemStack.EMPTY;
                avatarRenderState.legsEquipment = ItemStack.EMPTY;
                avatarRenderState.feetEquipment = ItemStack.EMPTY;
                if (!avatarRenderState.chestEquipment.has(DataComponents.GLIDER)) {
                    avatarRenderState.chestEquipment = ItemStack.EMPTY;
                }

                avatarRenderState.parrotOnLeftShoulder = null;
                avatarRenderState.parrotOnRightShoulder = null;
                PlayerModel.markModelState(avatarRenderState);
            } else {
                PlayerModel.forget(avatarRenderState);
            }
        } catch (Throwable throwable12) {
        }

        try {
            if (!Emotes.hidesBody(avatar)) {
                Emotes.forget(avatarRenderState);
            } else {
                Emotes.capture(avatarRenderState);
                avatarRenderState.isInvisible = true;
                avatarRenderState.isInvisibleToPlayer = true;
                avatarRenderState.parrotOnLeftShoulder = null;
                avatarRenderState.parrotOnRightShoulder = null;
            }
        } catch (Throwable throwable1) {
        }

        try {
            if (SpinBot.isClientMode() && avatar == Minecraft.getInstance().player) {
                avatarRenderState.bodyRot = SpinBot.yaw(f);
                avatarRenderState.yRot = 0.0F;
            }
        } catch (Throwable throwable) {
        }
    }
}
