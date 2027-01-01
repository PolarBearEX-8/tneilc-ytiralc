package dev.clarity.bridge;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.clarity.modules.visual.LowFire;
import dev.clarity.modules.visual.NoRender;
import dev.clarity.modules.visual.TotemDolls;
import dev.clarity.render.lowfire.LowFireRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;

public final class ScreenEffectRendererBridge {
    private static boolean lowFireLowered = false;

    private ScreenEffectRendererBridge() {}

    public static boolean shouldCancelFire() {
        try {
            NoRender noRender = NoRender.INSTANCE;
            return noRender != null && noRender.shouldCancelFire();
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static boolean fireHead(Object object) {
        try {
            NoRender noRender = NoRender.INSTANCE;
            if (noRender != null && noRender.shouldCancelFire()) {
                return true;
            }
        } catch (Throwable throwable1) {
        }

        try {
            if (LowFire.shader() && !LowFireRenderer.broken()) {
                LowFireRenderer.draw();
                return true;
            }

            if (LowFire.active()) {
                PoseStack poseStack = (PoseStack) object;
                poseStack.pushPose();
                poseStack.translate(0.0F, -LowFire.lowerBy(), 0.0F);
                lowFireLowered = true;
            }
        } catch (Throwable throwable) {
        }

        return false;
    }

    public static void fireReturn(Object object) {
        try {
            if (lowFireLowered) {
                lowFireLowered = false;
                ((PoseStack) object).popPose();
            }
        } catch (Throwable throwable) {
        }
    }

    public static void totemDollPop(
            Object object, Object object1, Object object2, int i, int j, int k) {
        try {
            if (TotemDolls.pop(
                    Minecraft.getInstance().player.itemActivation().item(),
                    (PoseStack) object1,
                    (SubmitNodeCollector) object2,
                    i)) {
                return;
            }
        } catch (Throwable throwable) {
        }

        ((ItemStackRenderState) object)
                .submit((PoseStack) object1, (SubmitNodeCollector) object2, i, j, k);
    }

    public static boolean shouldCancelTotemAnimation() {
        try {
            NoRender noRender = NoRender.INSTANCE;
            return noRender != null && noRender.shouldCancelTotemAnimation();
        } catch (Throwable throwable) {
            return false;
        }
    }
}
