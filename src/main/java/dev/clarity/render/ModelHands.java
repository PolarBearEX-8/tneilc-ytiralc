package dev.clarity.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.clarity.modules.visual.Emotes;
import dev.clarity.modules.visual.PlayerModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import org.joml.Matrix3f;
import org.joml.Quaternionf;

public final class ModelHands {
    public static volatile boolean active = false;
    public static volatile ModelPart right;
    public static volatile ModelPart left;
    private static final double MODEL_FEET = 1.501;

    private ModelHands() {}

    public static boolean apply(ModelPart modelPart, PoseStack poseStack) {
        boolean bl = modelPart == right;
        if (!bl && modelPart != left) {
            return false;
        }

        double[] d = Emotes.handPose(bl);
        boolean bl1 = d == null;
        if (bl1) {
            d = PlayerModel.handPose(bl);
        }

        if (d == null) {
            return false;
        }

        double e = bl1 ? 1.0666666666666667 : 1.0;
        double f = bl1 && Minecraft.getInstance().player.isCrouching() ? 0.125 : 0.0;
        poseStack.translate(-d[0] * e, 1.501 - (d[1] + f) * e, -d[2] * e);
        Matrix3f matrix3f =
                new Matrix3f(
                        (float) d[3],
                        (float) d[4],
                        (float) d[5],
                        (float) d[6],
                        (float) d[7],
                        (float) d[8],
                        (float) d[9],
                        (float) d[10],
                        (float) d[11]);
        poseStack.rotate(new Quaternionf().setFromNormalized(matrix3f));
        float g = bl ? 1.0F : -1.0F;
        poseStack.translate(g / 16.0F, -0.625F, 0.125F);
        return true;
    }
}
