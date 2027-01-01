package dev.clarity.emote;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import java.nio.charset.StandardCharsets;
import dev.clarity.compat.MultiBufferSource;
import dev.clarity.render.armor.EmoteArmour;
import dev.clarity.render.esp.ShaderEspRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.Identifier;

public final class EmoteRenderer {
    public static final float PX = 0.05625F;
    private static final EmoteRig RIG = new EmoteRig();
    private static final EmoteRig ARMOUR = new EmoteRig();
    private static final Identifier HEART = Identifier.withDefaultNamespace("textures/particle/heart.png");

    private EmoteRenderer() {}

    public static void draw(
            PoseStack poseStack,
            float[] f,
            Identifier identifier,
            boolean bl,
            boolean bl1,
            double d,
            double e,
            double g,
            float h,
            int i,
            float j) {
        Minecraft minecraft = Minecraft.getInstance();
        MultiBufferSource.BufferSource bufferSource = MultiBufferSource.shared();
        Pose pose = poseStack.last();
        float k = (float) Math.cos(h);
        float l = (float) Math.sin(h);
        float m = 0.05625F * j;
        if (identifier != null) {
            RenderType renderType = RenderTypes.entityTranslucent(identifier);
            VertexConsumer vertexConsumer =
                    ShaderEspRenderer.emoteWrap(bufferSource.getBuffer(renderType), identifier);
            int n = RIG.build(f, bl, bl1);
            float[] o = RIG.quads;

            for (int p = 0; p < n; p++) {
                int q = p * 21;
                float r = o[q + 12];
                float s = o[q + 13];
                float t = o[q + 14];
                float u = k * r - l * t;
                float v = l * r + k * t;
                float w = o[q + 15] / 64.0F;
                float x = o[q + 16] / 64.0F;
                float y = o[q + 17] / 64.0F;
                float z = o[q + 18] / 64.0F;

                for (int ba = 0; ba < 4; ba++) {
                    int bb = q + ba * 3;
                    float bc = o[bb];
                    float bd = o[bb + 1];
                    float be = o[bb + 2];
                    vertexConsumer
                            .addVertex(
                                    pose,
                                    (float) (d + (k * bc - l * be) * m),
                                    (float) (e + bd * m),
                                    (float) (g + (l * bc + k * be) * m))
                            .setColor(-1)
                            .setUv(ba != 0 && ba != 3 ? y : w, ba < 2 ? x : z)
                            .setOverlay(OverlayTexture.NO_OVERLAY)
                            .setLight(i)
                            .setNormal(pose, u, s, v);
                }
            }

            bufferSource.endBatch(renderType);
        }
    }

    public static void armour(
            PoseStack poseStack,
            float[] f,
            double d,
            double e,
            double g,
            float h,
            int i,
            boolean bl) {
        int j = EmoteArmour.count();
        if (j != 0) {
            MultiBufferSource.BufferSource bufferSource = MultiBufferSource.shared();
            Pose pose = poseStack.last();
            float k = (float) Math.cos(h);
            float l = (float) Math.sin(h);

            for (int m = 0; m < j; m++) {
                int n = EmoteArmour.slot(m);
                if (n != 0 || bl) {
                    RenderType renderType = EmoteArmour.type(m);
                    VertexConsumer vertexConsumer =
                            ShaderEspRenderer.emoteWrap(bufferSource.getBuffer(renderType), null);
                    TextureAtlasSprite textureAtlasSprite = EmoteArmour.sprite(m);
                    if (textureAtlasSprite != null) {
                        vertexConsumer = textureAtlasSprite.wrap(vertexConsumer);
                    }

                    int o = EmoteArmour.tint(m);
                    int p = ARMOUR.buildArmour(f, n);
                    float[] q = ARMOUR.quads;

                    for (int r = 0; r < p; r++) {
                        int s = r * 21;
                        float t = q[s + 12];
                        float u = q[s + 13];
                        float v = q[s + 14];
                        float w = k * t - l * v;
                        float x = l * t + k * v;
                        float y = q[s + 15] / 64.0F;
                        float z = q[s + 16] / 32.0F;
                        float ba = q[s + 17] / 64.0F;
                        float bb = q[s + 18] / 32.0F;

                        for (int bc = 0; bc < 4; bc++) {
                            int bd = s + bc * 3;
                            float be = q[bd];
                            float bf = q[bd + 1];
                            float bg = q[bd + 2];
                            vertexConsumer
                                    .addVertex(
                                            pose,
                                            (float) (d + (k * be - l * bg) * 0.05625F),
                                            (float) (e + bf * 0.05625F),
                                            (float) (g + (l * be + k * bg) * 0.05625F))
                                    .setColor(o)
                                    .setUv(bc != 0 && bc != 3 ? ba : y, bc < 2 ? z : bb)
                                    .setOverlay(OverlayTexture.NO_OVERLAY)
                                    .setLight(i)
                                    .setNormal(pose, w, u, x);
                        }
                    }

                    bufferSource.endBatch(renderType);
                }
            }
        }
    }

    public static void heartEyes(
            PoseStack poseStack,
            float[] f,
            double d,
            double e,
            double g,
            float h,
            int i,
            float j,
            float k,
            float l) {
        byte b = 7;
        float m = f[b + 3];
        float n = f[b + 4];
        float o = f[b + 5];
        float p = f[b + 6];
        float q = 1.0F - 2.0F * (n * n + o * o);
        float r = 2.0F * (m * n - o * p);
        float s = 2.0F * (m * o + n * p);
        float t = 2.0F * (m * n + o * p);
        float u = 1.0F - 2.0F * (m * m + o * o);
        float v = 2.0F * (n * o - m * p);
        float w = 2.0F * (m * o - n * p);
        float x = 2.0F * (n * o + m * p);
        float y = 1.0F - 2.0F * (m * m + n * n);
        float z = (float) Math.cos(h);
        float ba = (float) Math.sin(h);
        float bb = 0.05625F * j;
        float bc = 1.7F * k;
        float bd = 1.4875F * k;
        int be = Math.round(Math.max(0.0F, Math.min(1.0F, l)) * 255.0F) << 24 | 16777215;
        MultiBufferSource.BufferSource bufferSource = MultiBufferSource.shared();
        RenderType renderType = RenderTypes.text(HEART);
        VertexConsumer vertexConsumer = bufferSource.getBuffer(renderType);
        Pose pose = poseStack.last();

        for (int c = -1; c <= 1; c += 2) {
            float bf = 2.05F * c;

            for (int bg = 3; bg >= 0; bg--) {
                float bh = bg != 0 && bg != 3 ? bf + bc : bf - bc;
                float bi = bg < 2 ? 3.5F + bd : 3.5F - bd;
                float bj = f[b] + q * bh + r * bi + s * 4.53F;
                float bk = f[b + 1] + t * bh + u * bi + v * 4.53F;
                float bl = f[b + 2] + w * bh + x * bi + y * 4.53F;
                vertexConsumer
                        .addVertex(
                                pose,
                                (float) (d + (z * bj - ba * bl) * bb),
                                (float) (e + bk * bb),
                                (float) (g + (ba * bj + z * bl) * bb))
                        .setColor(be)
                        .setUv(bg != 0 && bg != 3 ? 1.0F : 0.0F, bg < 2 ? 0.125F : 1.0F)
                        .setLight(i);
            }
        }

        bufferSource.endBatch(renderType);
    }
}
