package dev.clarity.mixin;

import dev.clarity.modules.ModuleRegistry;
import dev.clarity.modules.utility.Overtick;
import dev.clarity.modules.visual.ArmorShaders;
import dev.clarity.modules.visual.Backbling;
import dev.clarity.modules.visual.Capes;
import dev.clarity.modules.visual.Emotes;
import dev.clarity.modules.visual.PlayerModel;
import dev.clarity.render.cape.CapePhysics;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.ClientAsset.ResourceTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public class AvatarRendererMixin {
    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void cl$avatarRenderStateHead(
            Avatar avatar,
            AvatarRenderState avatarRenderState,
            float f,
            CallbackInfo callbackInfo) {}

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void cl$hideElytraVisual(
            Avatar avatar,
            AvatarRenderState avatarRenderState,
            float f,
            CallbackInfo callbackInfo) {
        try {
            if (avatar != Minecraft.getInstance().player) {
                return;
            }

            Overtick overtick = (Overtick) ModuleRegistry.get("Overtick");
            if (overtick == null || !overtick.isEnabled()) {
                return;
            }

            if (!overtick.isElytraStopHeld()) {
                return;
            }

            if (!avatarRenderState.isFallFlying && avatarRenderState.pose != Pose.FALL_FLYING) {
                return;
            }

            avatarRenderState.isFallFlying = false;
            avatarRenderState.pose = Pose.STANDING;
            avatarRenderState.fallFlyingTimeInTicks = 0.0F;
            avatarRenderState.shouldApplyFlyingYRot = false;
            avatarRenderState.flyingYRot = 0.0F;
        } catch (Throwable throwable) {
        }
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void cl$clarityCape(
            Avatar avatar,
            AvatarRenderState avatarRenderState,
            float f,
            CallbackInfo callbackInfo) {
        try {
            CapePhysics.track(avatar, avatarRenderState);
        } catch (Throwable throwable) {
        }

        try {
            if (avatar != Minecraft.getInstance().player) {
                return;
            }

            Capes capes = Capes.INSTANCE;
            if (capes == null || !capes.isEnabled()) {
                return;
            }

            Identifier identifier = capes.getActiveTexture();
            if (identifier == null || avatarRenderState.skin == null) {
                return;
            }

            ResourceTexture resourceTexture = new ResourceTexture(identifier, identifier);
            avatarRenderState.skin =
                    new PlayerSkin(
                            avatarRenderState.skin.body(),
                            resourceTexture,
                            resourceTexture,
                            avatarRenderState.skin.model(),
                            avatarRenderState.skin.secure());
            avatarRenderState.showCape = true;
        } catch (Throwable throwable1) {
        }
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void cl$replaceElytraWithWings(
            Avatar avatar,
            AvatarRenderState avatarRenderState,
            float f,
            CallbackInfo callbackInfo) {
        try {
            if (avatar != Minecraft.getInstance().player) {
                return;
            }

            if (!Backbling.shouldReplaceElytra()) {
                return;
            }

            if (avatarRenderState.chestEquipment != null
                    && avatarRenderState.chestEquipment.has(DataComponents.GLIDER)) {
                avatarRenderState.chestEquipment = ItemStack.EMPTY;
            }
        } catch (Throwable throwable) {
        }
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void cl$armourViewHide(
            Avatar avatar,
            AvatarRenderState avatarRenderState,
            float f,
            CallbackInfo callbackInfo) {
        try {
            if (avatar != Minecraft.getInstance().player || !ArmorShaders.hidesArmour()) {
                return;
            }

            ItemStack itemStack = ItemStack.EMPTY;
            avatarRenderState.headEquipment = itemStack;
            avatarRenderState.legsEquipment = itemStack;
            avatarRenderState.feetEquipment = itemStack;
            if (avatarRenderState.chestEquipment != null
                    && !avatarRenderState.chestEquipment.has(DataComponents.GLIDER)) {
                avatarRenderState.chestEquipment = itemStack;
            }
        } catch (Throwable throwable) {
        }
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void cl$playerModelHideBody(
            Avatar avatar,
            AvatarRenderState avatarRenderState,
            float f,
            CallbackInfo callbackInfo) {
        try {
            if (avatar != Minecraft.getInstance().player || !PlayerModel.isActive()) {
                PlayerModel.forget(avatarRenderState);
                return;
            }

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
        } catch (Throwable throwable) {
        }
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void cl$emoteHideBody(
            Avatar avatar,
            AvatarRenderState avatarRenderState,
            float f,
            CallbackInfo callbackInfo) {
        try {
            if (!Emotes.hidesBody(avatar)) {
                Emotes.forget(avatarRenderState);
                return;
            }

            Emotes.capture(avatarRenderState);
            avatarRenderState.isInvisible = true;
            avatarRenderState.isInvisibleToPlayer = true;
            avatarRenderState.parrotOnLeftShoulder = null;
            avatarRenderState.parrotOnRightShoulder = null;
        } catch (Throwable throwable) {
        }
    }
}
