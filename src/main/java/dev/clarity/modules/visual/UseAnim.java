package dev.clarity.modules.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.nio.charset.StandardCharsets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;

final class UseAnim {
    private static final float[] weight = new float[2];
    private static final String[] lastAnim = new String[2];
    private static final float[] lastProg = new float[2];
    private static final long[] lastNanos = new long[2];

    private UseAnim() {}

    static void apply(
            PoseStack poseStack,
            AbstractClientPlayer abstractClientPlayer,
            InteractionHand interactionHand,
            ItemStack itemStack,
            float f,
            boolean bl) {
        int i = interactionHand == InteractionHand.MAIN_HAND ? 0 : 1;
        long l = System.nanoTime();
        float g = lastNanos[i] == 0L ? 0.0F : Math.min(0.1F, (float) (l - lastNanos[i]) / 1.0E9F);
        lastNanos[i] = l;
        String string = bl ? itemStack.getUseAnimation().name() : null;
        float h = 0.0F;
        if (bl) {
            float j = 0.0F;

            try {
                j = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
            } catch (Throwable throwable) {
            }

            h = abstractClientPlayer.getTicksUsingItem() + j;
        }

        boolean bl2 =
                !bl
                        && itemStack.getItem() instanceof CrossbowItem
                        && CrossbowItem.isCharged(itemStack);
        if (bl2) {
            string = "CROSSBOW";
        }

        boolean bl1 = string != null && !"NONE".equals(string) && !"BUNDLE".equals(string);
        float k = INSTANCE_SPEED();
        float m = bl1 ? 1.0F : 0.0F;
        float n = (bl1 ? 9.0F : 7.0F) * k;
        weight[i] = weight[i] + (m - weight[i]) * (1.0F - (float) Math.exp(-n * g));
        if (bl1) {
            lastAnim[i] = string;
            lastProg[i] = bl ? h : 0.0F;
        }

        float o = smooth(weight[i]);
        if (!(o < 0.002F) && lastAnim[i] != null) {
            String string1 = bl1 ? string : lastAnim[i];
            float p = bl1 ? h : lastProg[i];
            float q = (float) (l / 1.0E9 % 3600.0);
            switch (string1) {
                case "EAT", "DRINK":
                    boolean bl3 = "DRINK".equals(string1);
                    poseStack.translate(
                            -f * 0.46F * o, (0.16F + (bl3 ? 0.06F : 0.0F)) * o, 0.12F * o);
                    poseStack.rotateDegrees(Axis.YP, f * 38.0F * o);
                    poseStack.rotateDegrees(Axis.XP, (bl3 ? -38.0F : -16.0F) * o);
                    poseStack.rotateDegrees(Axis.ZP, f * (bl3 ? 18.0F : 10.0F) * o);
                    if (bl1 && p > 4.0F) {
                        float v =
                                Math.abs((float) Math.cos(p / 4.0F * Math.PI))
                                        * (bl3 ? 0.025F : 0.055F);
                        poseStack.translate(0.0F, v * o, 0.0F);
                        if (bl3) {
                            poseStack.rotateDegrees(
                                    Axis.XP, -6.0F * (float) Math.sin(p * 0.8F) * o);
                        }
                    }
                    break;
                case "BLOCK":
                    poseStack.translate(-f * 0.18F * o, 0.1F * o, 0.06F * o);
                    poseStack.rotateDegrees(Axis.YP, -f * 28.0F * o);
                    poseStack.rotateDegrees(Axis.XP, -8.0F * o);
                    break;
                case "BOW":
                    float u = p / 20.0F;
                    u = Math.min(1.0F, (u * u + u * 2.0F) / 3.0F);
                    poseStack.translate(
                            -f * 0.3F * o, (0.06F + 0.02F * u) * o, (-0.06F + 0.1F * u) * o);
                    poseStack.rotateDegrees(Axis.YP, f * (12.0F - 8.0F * u) * o);
                    poseStack.rotateDegrees(Axis.ZP, f * (-14.0F - 6.0F * u) * o);
                    if (u > 0.9F && bl1) {
                        float s = (u - 0.9F) * 10.0F;
                        poseStack.translate(
                                (float) Math.sin(q * 41.0F) * 0.004F * s,
                                (float) Math.sin(q * 37.0F + 1.3F) * 0.004F * s,
                                0.0F);
                    }
                    break;
                case "CROSSBOW":
                    if (!bl2 && bl) {
                        float t = Math.min(1.0F, p / 25.0F);
                        poseStack.translate(-f * 0.12F * o, -0.04F * o, 0.1F * o);
                        poseStack.rotateDegrees(Axis.XP, (20.0F + 10.0F * t) * o);
                        poseStack.rotateDegrees(
                                Axis.ZP, f * 8.0F * (float) Math.sin(p * 1.6F) * t * o);
                        poseStack.translate(
                                0.0F, (float) Math.sin(q * 34.0F) * 0.003F * t * o, 0.0F);
                    } else {
                        poseStack.translate(-f * 0.26F * o, 0.08F * o, 0.04F * o);
                        poseStack.rotateDegrees(Axis.YP, -f * 6.0F * o);
                        poseStack.rotateDegrees(Axis.XP, -4.0F * o);
                    }
                    break;
                case "SPEAR", "TRIDENT":
                    float r = Math.min(1.0F, p / 10.0F);
                    poseStack.translate(0.0F, (0.08F + 0.18F * r) * o, (0.1F + 0.22F * r) * o);
                    poseStack.rotateDegrees(Axis.XP, (-20.0F - 45.0F * r) * o);
                    poseStack.rotateDegrees(Axis.YP, -f * 10.0F * r * o);
                    if (r >= 1.0F && bl1) {
                        poseStack.translate(
                                (float) Math.sin(q * 39.0F) * 0.004F,
                                (float) Math.sin(q * 33.0F) * 0.004F,
                                0.0F);
                    }
                    break;
                case "SPYGLASS":
                    poseStack.translate(-f * 0.42F * o, 0.24F * o, 0.32F * o);
                    poseStack.rotateDegrees(Axis.YP, f * 30.0F * o);
                    break;
                case "TOOT_HORN":
                    poseStack.translate(-f * 0.4F * o, 0.2F * o, 0.18F * o);
                    poseStack.rotateDegrees(Axis.YP, f * 34.0F * o);
                    poseStack.rotateDegrees(Axis.XP, -22.0F * o);
                    break;
                case "BRUSH":
                    poseStack.translate(-f * 0.12F * o, -0.02F * o, 0.0F);
                    poseStack.rotateDegrees(Axis.ZP, f * 22.0F * (float) Math.sin(p * 0.55F) * o);
                    poseStack.rotateDegrees(Axis.XP, 14.0F * o);

                default:
                    break;
            }
        }
    }

    private static float INSTANCE_SPEED() {
        return HandView.useSpeed();
    }

    private static float smooth(float f) {
        f = Math.max(0.0F, Math.min(1.0F, f));
        return f * f * (3.0F - 2.0F * f);
    }
}
