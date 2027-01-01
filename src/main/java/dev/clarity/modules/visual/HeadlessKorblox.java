package dev.clarity.modules.visual;

import net.minecraft.client.model.player.PlayerModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.visual.playermodel.DokiModel;
import dev.clarity.render.PoseCapture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

public class HeadlessKorblox extends ModuleBase {
    public static HeadlessKorblox INSTANCE;
    private static final float LENGTH = 7.0F;
    private static final float TOP = 5.6F;
    private static final Set<PlayerModel> HID_HEAD = Collections.newSetFromMap(new WeakHashMap<>());

    public HeadlessKorblox() {
        super("Headless and Korblox", "Visual");
        INSTANCE = this;
    }

    public static boolean headless() {
        return INSTANCE != null
                && INSTANCE.isEnabled()
                && "Headless".equals(INSTANCE.getSetting("Head", "Headless"));
    }

    public static boolean korblox() {
        return INSTANCE != null
                && INSTANCE.isEnabled()
                && "Korblox".equals(INSTANCE.getSetting("Right Leg", "Korblox"));
    }

    private static boolean local(Object object) {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player != null
                && object != null
                && PoseCapture.entityOf(object) == minecraft.player;
    }

    public static void apply(HumanoidModel humanoidModel, Object object) {
        if (humanoidModel instanceof PlayerModel playerModel) {
            boolean bl = local(object);
            if (bl && headless()) {
                playerModel.head.visible = false;
                playerModel.hat.visible = false;
                HID_HEAD.add(playerModel);
            } else if (HID_HEAD.remove(playerModel)) {
                playerModel.head.visible = true;
            }

            if (bl && korblox()) {
                playerModel.rightLeg.visible = false;
                playerModel.rightPants.visible = false;
            }
        }
    }

    public static void submit(
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int i,
            AvatarRenderState avatarRenderState,
            HumanoidModel humanoidModel) {
        int j = INSTANCE != null && INSTANCE.getSetting("Fullbright", false) ? 15728880 : i;
        if (korblox()
                && humanoidModel != null
                && avatarRenderState != null
                && !avatarRenderState.isInvisible
                && local(avatarRenderState)) {
            DokiModel dokiModel = DokiModel.get("korbloxleg");
            if (dokiModel != null) {
                Identifier identifier = dokiModel.texture(0);
                if (identifier != null) {
                    poseStack.pushPose();
                    humanoidModel.rightLeg.translateAndRotate(poseStack);
                    poseStack.scale(0.0625F, -0.0625F, -0.0625F);
                    submitNodeCollector.submitCustomGeometry(
                            poseStack,
                            RenderTypes.entityCutout(identifier),
                            (pose, vertexConsumer) -> emit(dokiModel, pose, vertexConsumer, j));
                    poseStack.popPose();
                }
            }
        }
    }

    private static void emit(DokiModel dokiModel, Pose pose, VertexConsumer vertexConsumer, int i) {
        float[] f = dokiModel.pos;
        float[] g = dokiModel.nor;
        float[] h = dokiModel.uv;

        for (int j = 0; j < dokiModel.triA.length; j++) {
            int k = dokiModel.triA[j];
            int l = dokiModel.triB[j];
            int m = dokiModel.triC[j];

            for (int n = 0; n < 4; n++) {
                int o = n == 0 ? k : (n == 1 ? l : m);
                int p = o * 3;
                vertexConsumer
                        .addVertex(pose, f[p] * 7.0F, f[p + 1] * 7.0F - 5.6F, f[p + 2] * 7.0F)
                        .setColor(-1)
                        .setUv(h[o * 2], h[o * 2 + 1])
                        .setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(i)
                        .setNormal(pose, g[p], g[p + 1], g[p + 2]);
            }
        }
    }
}
