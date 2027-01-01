package dev.clarity.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.nio.charset.StandardCharsets;
import dev.clarity.compat.Nums;
import dev.clarity.modules.ModuleRegistry;
import dev.clarity.modules.visual.Animations;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity.SwingDescription;
import net.minecraft.world.item.SwingAnimationType;

public final class AnimationsRenderer {
    private static long lastNanos = 0L;

    private AnimationsRenderer() {}

    public static boolean shouldAnimate(HumanoidArm humanoidArm) {
        Animations animations = getModule();
        if (animations != null && animations.isEnabled()) {
            Minecraft minecraft = Minecraft.getInstance();
            return minecraft.player != null && minecraft.player.getMainArm() == humanoidArm;
        } else {
            return false;
        }
    }

    public static boolean replacesSwing(
            PoseStack poseStack,
            InteractionHand interactionHand,
            SwingDescription swingDescription,
            HumanoidArm humanoidArm,
            float f) {
        return swingDescription != null
                && interactionHand == swingDescription.hand()
                && swingDescription.animation().type() == SwingAnimationType.WHACK
                && apply(poseStack, humanoidArm, f);
    }

    public static boolean apply(PoseStack poseStack, HumanoidArm humanoidArm, float f) {
        if (!shouldAnimate(humanoidArm)) {
            return false;
        }

        Animations animations = getModule();
        if (animations == null) {
            return false;
        }

        String string = animations.getMode();
        int i = animations.getStrength();
        float g = Mth.sin(Mth.sqrt(f) * (float) Math.PI);
        float h = (float) Math.sin(f * Math.PI);
        float j = humanoidArm == HumanoidArm.LEFT ? -1.0F : 1.0F;
        float k = Nums.clamp(i, 20, 75);
        if (SwingEngine.handles(string)) {
            applyEngine(poseStack, j, string, f, k);
            return true;
        }

        switch (string) {
            case "Mode 1":
                applyEquipOffset(poseStack, humanoidArm);
                poseStack.rotateDegrees(Axis.YP, j * (45.0F + h * -20.0F));
                poseStack.rotateDegrees(Axis.ZP, j * g * -20.0F);
                poseStack.rotateDegrees(Axis.XP, g * -80.0F);
                poseStack.rotateDegrees(Axis.YP, j * -45.0F);
                break;
            case "Mode 2":
                applyEquipOffset(poseStack, humanoidArm);
                poseStack.rotateDegrees(Axis.XP, 50.0F);
                poseStack.rotateDegrees(Axis.YP, j * -60.0F);
                poseStack.rotateDegrees(Axis.ZP, j * (110.0F + k * g));
                break;
            case "Mode 3":
                applyEquipOffset(poseStack, humanoidArm);
                poseStack.rotateDegrees(Axis.XP, 50.0F);
                poseStack.rotateDegrees(
                        Axis.YP, j * (-30.0F * (1.0F - g) - 30.0F + (k - 20.0F) * g));
                poseStack.rotateDegrees(Axis.ZP, j * 110.0F);
                break;
            case "Mode 4":
                applyEquipOffset(poseStack, humanoidArm);
                poseStack.rotateDegrees(Axis.YP, j * 90.0F);
                poseStack.rotateDegrees(Axis.ZP, j * -30.0F);
                poseStack.rotateDegrees(Axis.XP, -90.0F - k * h + 10.0F);
                break;
            case "Mode 5":
                applyEquipOffset(poseStack, humanoidArm);
                poseStack.rotateDegrees(Axis.XP, f * -360.0F);
                break;
            default:
                return false;
        }

        return true;
    }

    private static void applyEngine(PoseStack poseStack, float f, String string, float g, float h) {
        long l = System.nanoTime();
        float i = lastNanos == 0L ? 0.0F : (float) (l - lastNanos) / 1.0E9F;
        if (i > 5.0E-4F || lastNanos == 0L) {
            lastNanos = l;
            SwingEngine.step(string, g, i, (h - 20.0F) / 55.0F);
        }

        float[] j = SwingEngine.pose;
        poseStack.translate(f * (0.56F + j[0]), -0.52F + j[1], -0.72F + j[2]);
        if (j[6] != 0.0F) {
            poseStack.translate(0.0F, 0.12F, 0.0F);
            poseStack.rotateDegrees(Axis.XP, j[6]);
            poseStack.translate(0.0F, -0.12F, 0.0F);
        }

        poseStack.rotateDegrees(Axis.YP, f * (45.0F + j[3]));
        poseStack.rotateDegrees(Axis.ZP, f * j[4]);
        poseStack.rotateDegrees(Axis.XP, j[5]);
        poseStack.rotateDegrees(Axis.YP, f * -45.0F);
    }

    private static void applyEquipOffset(PoseStack poseStack, HumanoidArm humanoidArm) {
        float f = humanoidArm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        poseStack.translate(f * 0.56F, -0.52F, -0.72F);
    }

    private static Animations getModule() {
        return ModuleRegistry.get("Animations") instanceof Animations animations ? animations : null;
    }
}
