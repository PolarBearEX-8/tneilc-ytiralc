package dev.clarity.modules.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import java.nio.charset.StandardCharsets;
import java.util.List;
import dev.clarity.modules.ModuleBase;
import dev.clarity.util.AccessorCompat;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;

public class HandView extends ModuleBase {
    public static HandView INSTANCE;

    public HandView() {
        super("Hand View", "Visual");
        INSTANCE = this;
    }

    public static boolean active() {
        return INSTANCE != null && INSTANCE.isEnabled();
    }

    static float useSpeed() {
        return INSTANCE == null
                ? 1.0F
                : Math.max(0.2F, Math.min(3.0F, (Float) INSTANCE.getSetting("Use Speed", 1.0F)));
    }

    public static boolean render(
            EntityRenderDispatcher entityRenderDispatcher,
            HandView.Renderer renderer,
            AbstractClientPlayer abstractClientPlayer,
            InteractionHand interactionHand,
            ItemStack itemStack,
            ItemDisplayContext itemDisplayContext,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int i,
            float f,
            float g) {
        if (active()
                && abstractClientPlayer != null
                && itemStack != null
                && !itemStack.isEmpty()
                && !abstractClientPlayer.isInvisible()) {
            if (interactionHand == InteractionHand.OFF_HAND
                    && !(Boolean) INSTANCE.getSetting("Off Hand", true)) {
                return false;
            }

            HumanoidArm humanoidArm =
                    interactionHand == InteractionHand.MAIN_HAND
                            ? abstractClientPlayer.getMainArm()
                            : abstractClientPlayer.getMainArm().getOpposite();
            boolean bl = humanoidArm == HumanoidArm.RIGHT;
            boolean bl1 =
                    abstractClientPlayer.isUsingItem()
                            && abstractClientPlayer.getUsedItemHand() == interactionHand;
            boolean bl2 = (Boolean) INSTANCE.getSetting("Use Animations", true);
            boolean bl3 =
                    itemStack.getItem() instanceof CrossbowItem
                            || itemStack.getItem() instanceof BowItem
                            || itemStack.getItem() instanceof TridentItem;
            boolean bl4 =
                    !"Overlay".equals(INSTANCE.getSetting("Style", "Grip"))
                            && (bl2 || !bl1 && !bl3);
            if (!bl4) {
                overlayArm(
                        entityRenderDispatcher,
                        abstractClientPlayer,
                        bl,
                        poseStack,
                        submitNodeCollector,
                        i);
                return false;
            }

            List<PoseStack.Pose> list = AccessorCompat.poses(poseStack);
            int j = AccessorCompat.lastIndex(poseStack);
            if (j < 1) {
                return false;
            }

            Pose pose = (Pose) list.get(j - 1);
            float h = bl ? 1.0F : -1.0F;
            poseStack.pushPose();

            try {
                poseStack.last().set(pose);
                poseStack.translate(
                        h * (Float) INSTANCE.getSetting("Offset X", 0.0F),
                        (Float) INSTANCE.getSetting("Offset Y", 0.0F),
                        (Float) INSTANCE.getSetting("Offset Z", 0.0F));
                if (bl2) {
                    UseAnim.apply(
                            poseStack, abstractClientPlayer, interactionHand, itemStack, h, bl1);
                    if (bl1) {
                        f = 0.0F;
                        g = 0.0F;
                    }
                }

                float k = (float) Math.sqrt(f);
                float l = -0.3F * (float) Math.sin(k * Math.PI);
                float m = 0.4F * (float) Math.sin(k * Math.PI * 2.0);
                float n = -0.4F * (float) Math.sin(f * Math.PI);
                poseStack.translate(h * (l + 0.64000005F), m - 0.6F + g * -0.6F, n - 0.71999997F);
                poseStack.rotateDegrees(Axis.YP, h * 45.0F);
                float o = (float) Math.sin(f * f * Math.PI);
                float p = (float) Math.sin(k * Math.PI);
                poseStack.rotateDegrees(Axis.YP, h * p * 70.0F);
                poseStack.rotateDegrees(Axis.ZP, h * o * -20.0F);
                float q = (Float) INSTANCE.getSetting("Rotation", 0.0F);
                if (q != 0.0F) {
                    poseStack.rotateDegrees(Axis.YP, h * q);
                }

                poseStack.translate(h * -1.0F, 3.6F, 3.5F);
                poseStack.rotateDegrees(Axis.ZP, h * 120.0F);
                poseStack.rotateDegrees(Axis.XP, 200.0F);
                poseStack.rotateDegrees(Axis.YP, h * -135.0F);
                poseStack.translate(h * 5.6F, 0.0F, 0.0F);
                AvatarRenderer avatarRenderer =
                        (AvatarRenderer) entityRenderDispatcher.getRenderer(abstractClientPlayer);
                Identifier identifier = abstractClientPlayer.getSkin().body().texturePath();
                boolean bl5 = (Boolean) INSTANCE.getSetting("Sleeve", true);
                if (bl) {
                    avatarRenderer.submitRightHand(
                            poseStack,
                            submitNodeCollector,
                            i,
                            identifier,
                            bl5
                                    && abstractClientPlayer.isModelPartShown(
                                            PlayerModelPart.RIGHT_SLEEVE));
                } else {
                    avatarRenderer.submitLeftHand(
                            poseStack,
                            submitNodeCollector,
                            i,
                            identifier,
                            bl5
                                    && abstractClientPlayer.isModelPartShown(
                                            PlayerModelPart.LEFT_SLEEVE));
                }

                HumanoidModel humanoidModel = (HumanoidModel) avatarRenderer.getModel();
                ModelPart modelPart = bl ? humanoidModel.rightArm : humanoidModel.leftArm;
                modelPart.translateAndRotate(poseStack);
                poseStack.rotateDegrees(Axis.XP, -90.0F);
                poseStack.rotateDegrees(Axis.YP, 180.0F);
                poseStack.translate((bl ? 1.0F : -1.0F) / 16.0F, 0.125F, -0.625F);
                if (Inspect.playing()) {
                    poseStack.rotateDegrees(Axis.XP, 90.0F);
                    Inspect.applyItem(poseStack, interactionHand);
                    poseStack.rotateDegrees(Axis.XP, -90.0F);
                }

                renderer.render(
                        abstractClientPlayer,
                        itemStack,
                        bl
                                ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
                                : ItemDisplayContext.THIRD_PERSON_LEFT_HAND,
                        poseStack,
                        submitNodeCollector,
                        i);
            } finally {
                poseStack.popPose();
            }

            return true;
        } else {
            return false;
        }
    }

    private static void overlayArm(
            EntityRenderDispatcher entityRenderDispatcher,
            AbstractClientPlayer abstractClientPlayer,
            boolean bl,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int i) {
        float f = bl ? 1.0F : -1.0F;
        float g = (Float) INSTANCE.getSetting("Offset X", 0.0F);
        float h = (Float) INSTANCE.getSetting("Offset Y", 0.0F);
        float j = (Float) INSTANCE.getSetting("Offset Z", 0.0F);
        float k = (Float) INSTANCE.getSetting("Rotation", 0.0F);
        boolean bl1 = (Boolean) INSTANCE.getSetting("Sleeve", true);
        poseStack.pushPose();

        try {
            poseStack.translate(f * (0.08F + g), -0.08F + h, j);
            if (k != 0.0F) {
                poseStack.rotateDegrees(Axis.YP, f * k);
            }

            poseStack.rotateDegrees(Axis.YP, f * 45.0F);
            poseStack.translate(f * -1.0F, 3.6F, 3.5F);
            poseStack.rotateDegrees(Axis.ZP, f * 120.0F);
            poseStack.rotateDegrees(Axis.XP, 200.0F);
            poseStack.rotateDegrees(Axis.YP, f * -135.0F);
            poseStack.translate(f * 5.6F, 0.0F, 0.0F);
            AvatarRenderer avatarRenderer =
                    (AvatarRenderer) entityRenderDispatcher.getRenderer(abstractClientPlayer);
            Identifier identifier = abstractClientPlayer.getSkin().body().texturePath();
            if (bl) {
                avatarRenderer.submitRightHand(
                        poseStack,
                        submitNodeCollector,
                        i,
                        identifier,
                        bl1 && abstractClientPlayer.isModelPartShown(PlayerModelPart.RIGHT_SLEEVE));
            } else {
                avatarRenderer.submitLeftHand(
                        poseStack,
                        submitNodeCollector,
                        i,
                        identifier,
                        bl1 && abstractClientPlayer.isModelPartShown(PlayerModelPart.LEFT_SLEEVE));
            }
        } catch (Throwable throwable) {
        } finally {
            poseStack.popPose();
        }
    }

    public interface Renderer {
        void render(
                LivingEntity livingEntity,
                ItemStack itemStack,
                ItemDisplayContext itemDisplayContext,
                PoseStack poseStack,
                SubmitNodeCollector submitNodeCollector,
                int i);
    }
}
