package dev.clarity.render.handshader;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import java.nio.charset.StandardCharsets;
import java.util.List;
import dev.clarity.compat.DynamicTexture;
import dev.clarity.compat.Textures;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import org.joml.Vector3fc;

public class HandShaderRenderer {
    public static boolean itemGlowContext = false;
    private static Identifier whiteTextureId = null;
    private static DynamicTexture whiteTexture = null;
    private static Identifier glowRampTextureId = null;
    private static DynamicTexture glowRampTexture = null;

    public static Identifier getWhiteTexture() {
        if (whiteTextureId == null) {
            whiteTextureId = Identifier.fromNamespaceAndPath("clarity", "textures/misc/white.png");

            try {
                NativeImage nativeImage = new NativeImage(1, 1, false);
                nativeImage.setPixel(0, 0, -1);
                whiteTexture = new DynamicTexture(() -> "hand_shader_white", nativeImage);
                Textures.register(whiteTextureId, whiteTexture);
            } catch (Throwable throwable) {
            }
        }

        return whiteTextureId;
    }

    public static Identifier getGlowRampTexture() {
        if (glowRampTextureId == null) {
            glowRampTextureId = Identifier.fromNamespaceAndPath("clarity", "textures/misc/glow_ramp.png");

            try {
                byte b = 64;
                byte c = 4;
                NativeImage nativeImage = new NativeImage(b, c, false);

                for (int i = 0; i < c; i++) {
                    for (int j = 0; j < b; j++) {
                        float f = (float) j / (b - 1);
                        float g = (float) (Math.exp(-f * f * 3.5) * (1.0 - f * f));
                        int k = Math.max(0, Math.min(255, Math.round(g * 255.0F)));
                        nativeImage.setPixel(j, i, k << 24 | 16777215);
                    }
                }

                glowRampTexture = new DynamicTexture(() -> "hand_shader_glow_ramp", nativeImage);
                Textures.register(glowRampTextureId, glowRampTexture);
            } catch (Throwable throwable) {
            }
        }

        return glowRampTextureId;
    }

    public static void renderCustomArm(
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int i,
            Identifier identifier,
            ModelPart modelPart) {
        int j = HandShaderConfig.getEffectiveLight(i);
        Identifier identifier1 = HandShaderConfig.textured ? identifier : getWhiteTexture();
        RenderType renderType =
                HandShaderConfig.fullbright
                        ? RenderTypes.entityTranslucentEmissive(identifier1)
                        : RenderTypes.entityTranslucent(identifier1);
        int k = HandShaderConfig.getArmColor();
        submitNodeCollector.submitModelPart(
                modelPart, poseStack, renderType, j, OverlayTexture.NO_OVERLAY, null, k, 0);
        if (HandShaderConfig.outline) {
            int l = HandShaderConfig.getEffectiveOutlineColor();
            float f = (float) HandShaderConfig.outlineWidth;
            modelPart.visit(
                    poseStack,
                    (pose, string, bi, cube) -> {
                        float h = cube.minX / 16.0F;
                        float n = cube.maxX / 16.0F;
                        float o = cube.minY / 16.0F;
                        float p = cube.maxY / 16.0F;
                        float q = cube.minZ / 16.0F;
                        float r = cube.maxZ / 16.0F;
                        if (HandShaderConfig.outlineGlow) {
                            float s = (float) HandShaderConfig.glowSpread;
                            int t = l >> 16 & 0xFF;
                            int u = l >> 8 & 0xFF;
                            int v = l & 0xFF;
                            int w = l >> 24 & 0xFF;
                            int x = Math.max(1, Math.min(255, Math.round(w * 0.55F)));
                            int y = x << 24 | t << 16 | u << 8 | v;
                            float z = 0.04F + 0.035F * s;
                            renderSilhouetteGlow(
                                    submitNodeCollector, poseStack, h, o, q, n, p, r, y, z);
                        }

                        submitNodeCollector.submitCustomGeometry(
                                poseStack,
                                RenderTypes.linesTranslucent(),
                                (renderPose, vertexConsumer) ->
                                        drawBoxEdges(
                                                vertexConsumer,
                                                renderPose,
                                                h,
                                                o,
                                                q,
                                                n,
                                                p,
                                                r,
                                                l,
                                                f,
                                                7.0E-4F));
                        if (HandShaderConfig.antialiasing) {
                            int ba = l >> 16 & 0xFF;
                            int bb = l >> 8 & 0xFF;
                            int bc = l & 0xFF;
                            int bd = l >> 24 & 0xFF;
                            int be = Math.max(1, Math.round(bd * 0.22F));
                            int bf = be << 24 | ba << 16 | bb << 8 | bc;
                            float bg = f + 0.6F;
                            float bh = 7.0E-4F * (bg / f);
                            submitNodeCollector.submitCustomGeometry(
                                    poseStack,
                                    RenderTypes.linesTranslucent(),
                                    (renderPose, vertexConsumer) ->
                                            drawBoxEdges(
                                                    vertexConsumer,
                                                    renderPose,
                                                    h,
                                                    o,
                                                    q,
                                                    n,
                                                    p,
                                                    r,
                                                    bf,
                                                    bg,
                                                    bh));
                        }
                    });
        }
    }

    private static void drawBoxEdges(
            VertexConsumer vertexConsumer,
            Pose pose,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            int l,
            float m,
            float n) {
        float o = f - n;
        float p = i + n;
        float q = g - n;
        float r = j + n;
        float s = h - n;
        float t = k + n;
        drawEdge(vertexConsumer, pose, o, g, h, p, g, h, l, m);
        drawEdge(vertexConsumer, pose, i, g, s, i, g, t, l, m);
        drawEdge(vertexConsumer, pose, p, g, k, o, g, k, l, m);
        drawEdge(vertexConsumer, pose, f, g, t, f, g, s, l, m);
        drawEdge(vertexConsumer, pose, o, j, h, p, j, h, l, m);
        drawEdge(vertexConsumer, pose, i, j, s, i, j, t, l, m);
        drawEdge(vertexConsumer, pose, p, j, k, o, j, k, l, m);
        drawEdge(vertexConsumer, pose, f, j, t, f, j, s, l, m);
        drawEdge(vertexConsumer, pose, f, q, h, f, r, h, l, m);
        drawEdge(vertexConsumer, pose, i, q, h, i, r, h, l, m);
        drawEdge(vertexConsumer, pose, i, q, k, i, r, k, l, m);
        drawEdge(vertexConsumer, pose, f, q, k, f, r, k, l, m);
    }

    private static void drawEdge(
            VertexConsumer vertexConsumer,
            Pose pose,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            int l,
            float m) {
        float n = i - f;
        float o = j - g;
        float p = k - h;
        float q = (float) Math.sqrt(n * n + o * o + p * p);
        if (q > 1.0E-5F) {
            n /= q;
            o /= q;
            p /= q;
        }

        vertexConsumer
                .addVertex(pose, f, g, h)
                .setColor(l)
                .setNormal(pose, n, o, p)
                .setLineWidth(m);
        vertexConsumer
                .addVertex(pose, i, j, k)
                .setColor(l)
                .setNormal(pose, n, o, p)
                .setLineWidth(m);
    }

    private static void renderSilhouetteGlow(
            SubmitNodeCollector submitNodeCollector,
            PoseStack poseStack,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            int l,
            float m) {
        submitNodeCollector.submitCustomGeometry(
                poseStack,
                RenderTypes.entityTranslucentEmissive(getWhiteTexture()),
                (pose, vertexConsumer) -> {
                    float[][] v =
                            new float[][] {
                                {f, g, h},
                                {i, g, h},
                                {i, j, h},
                                {f, j, h},
                                {f, g, k},
                                {i, g, k},
                                {i, j, k},
                                {f, j, k}
                            };
                    float w = 0.70710677F;
                    float[][] x =
                            new float[][] {
                                {7.0F, 6.0F, 0.0F, w, w},
                                {6.0F, 2.0F, w, w, 0.0F},
                                {2.0F, 3.0F, 0.0F, w, -w},
                                {3.0F, 7.0F, -w, w, 0.0F},
                                {4.0F, 5.0F, 0.0F, -w, w},
                                {5.0F, 1.0F, w, -w, 0.0F},
                                {1.0F, 0.0F, 0.0F, -w, -w},
                                {0.0F, 4.0F, -w, -w, 0.0F},
                                {4.0F, 7.0F, -w, 0.0F, w},
                                {5.0F, 6.0F, w, 0.0F, w},
                                {1.0F, 2.0F, w, 0.0F, -w},
                                {0.0F, 3.0F, -w, 0.0F, -w}
                            };
                    float y = m * w;

                    for (float[] z : x) {
                        int ba = (int) z[0];
                        int bb = (int) z[1];
                        float bc = z[2];
                        float bd = z[3];
                        float be = z[4];
                        float bf = v[ba][0];
                        float bg = v[ba][1];
                        float bh = v[ba][2];
                        float bi = v[bb][0];
                        float bj = v[bb][1];
                        float bk = v[bb][2];
                        float bl = bi - bf;
                        float bm = bj - bg;
                        float bn = bk - bh;
                        float bo = (float) Math.sqrt(bl * bl + bm * bm + bn * bn);
                        float bp = bo > 1.0E-4F ? bl / bo : 0.0F;
                        float bq = bo > 1.0E-4F ? bm / bo : 0.0F;
                        float br = bo > 1.0E-4F ? bn / bo : 0.0F;
                        float bs = bc * m;
                        float bt = bd * m;
                        float bu = be * m;
                        float bv = bp * y;
                        float bw = bq * y;
                        float bx = br * y;
                        float by = bf + bs - bv;
                        float bz = bg + bt - bw;
                        float ca = bh + bu - bx;
                        float cb = bi + bs + bv;
                        float cc = bj + bt + bw;
                        float cd = bk + bu + bx;
                        emitGlowQuad(
                                vertexConsumer,
                                pose,
                                bf,
                                bg,
                                bh,
                                bi,
                                bj,
                                bk,
                                cb,
                                cc,
                                cd,
                                by,
                                bz,
                                ca,
                                bc,
                                bd,
                                be,
                                l);
                    }
                });
    }

    private static void emitGlowQuad(
            VertexConsumer vertexConsumer,
            Pose pose,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float l,
            float m,
            float n,
            float o,
            float p,
            float q,
            float r,
            float s,
            float t,
            int u) {
        int v = u & 16777215;
        vertexConsumer
                .addVertex(pose, f, g, h)
                .setColor(u)
                .setUv(0.0F, 0.5F)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(15728880)
                .setNormal(pose, r, s, t);
        vertexConsumer
                .addVertex(pose, i, j, k)
                .setColor(u)
                .setUv(0.0F, 0.5F)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(15728880)
                .setNormal(pose, r, s, t);
        vertexConsumer
                .addVertex(pose, l, m, n)
                .setColor(v)
                .setUv(1.0F, 0.5F)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(15728880)
                .setNormal(pose, r, s, t);
        vertexConsumer
                .addVertex(pose, o, p, q)
                .setColor(v)
                .setUv(1.0F, 0.5F)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(15728880)
                .setNormal(pose, r, s, t);
        vertexConsumer
                .addVertex(pose, o, p, q)
                .setColor(v)
                .setUv(1.0F, 0.5F)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(15728880)
                .setNormal(pose, -r, -s, -t);
        vertexConsumer
                .addVertex(pose, l, m, n)
                .setColor(v)
                .setUv(1.0F, 0.5F)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(15728880)
                .setNormal(pose, -r, -s, -t);
        vertexConsumer
                .addVertex(pose, i, j, k)
                .setColor(u)
                .setUv(0.0F, 0.5F)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(15728880)
                .setNormal(pose, -r, -s, -t);
        vertexConsumer
                .addVertex(pose, f, g, h)
                .setColor(u)
                .setUv(0.0F, 0.5F)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(15728880)
                .setNormal(pose, -r, -s, -t);
    }

    public static void renderItemGlowBox(
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            double d,
            double e,
            double f,
            double g,
            double h,
            double i) {
        if (HandShaderConfig.outline) {
            int j = HandShaderConfig.getEffectiveOutlineColor();
            float k = (float) HandShaderConfig.outlineWidth;
            float l = (float) d;
            float m = (float) e;
            float n = (float) f;
            float o = (float) g;
            float p = (float) h;
            float q = (float) i;
            if (HandShaderConfig.outlineGlow) {
                float r = (float) HandShaderConfig.glowSpread;
                int s = j >> 16 & 0xFF;
                int t = j >> 8 & 0xFF;
                int u = j & 0xFF;
                int v = j >> 24 & 0xFF;
                int w = Math.max(1, Math.min(255, Math.round(v * 0.55F)));
                int x = w << 24 | s << 16 | t << 8 | u;
                float y = 0.04F + 0.035F * r;
                renderSilhouetteGlow(submitNodeCollector, poseStack, l, m, n, o, p, q, x, y);
            }

            submitNodeCollector.submitCustomGeometry(
                    poseStack,
                    RenderTypes.linesTranslucent(),
                    (renderPose, vertexConsumer) ->
                            drawBoxEdges(vertexConsumer, renderPose, l, m, n, o, p, q, j, k, 7.0E-4F));
        }
    }

    public static void renderItemGlowQuads(
            PoseStack poseStack, SubmitNodeCollector submitNodeCollector, List<BakedQuad> list) {
        if (HandShaderConfig.outline) {
            if (list != null && !list.isEmpty()) {
                int i = HandShaderConfig.getEffectiveOutlineColor();
                float f = (float) HandShaderConfig.outlineWidth;
                double d = Double.MAX_VALUE;
                double e = Double.MAX_VALUE;
                double g = Double.MAX_VALUE;
                double h = -Double.MAX_VALUE;
                double j = -Double.MAX_VALUE;
                double k = -Double.MAX_VALUE;

                for (BakedQuad bakedQuad : (Iterable<BakedQuad>) list) {
                    for (int l = 0; l < 4; l++) {
                        Vector3fc vector3fc = bakedQuad.position(l);
                        if (vector3fc != null) {
                            if (vector3fc.x() < d) {
                                d = vector3fc.x();
                            }

                            if (vector3fc.y() < e) {
                                e = vector3fc.y();
                            }

                            if (vector3fc.z() < g) {
                                g = vector3fc.z();
                            }

                            if (vector3fc.x() > h) {
                                h = vector3fc.x();
                            }

                            if (vector3fc.y() > j) {
                                j = vector3fc.y();
                            }

                            if (vector3fc.z() > k) {
                                k = vector3fc.z();
                            }
                        }
                    }
                }

                float r = (float) Math.max(h - d, Math.max(j - e, k - g));
                if (!(r > 0.0F)) {
                    r = 1.0F;
                }

                submitNodeCollector.submitCustomGeometry(
                        poseStack,
                        RenderTypes.linesTranslucent(),
                        (pose, vertexConsumer) -> {
                            for (BakedQuad bakedQuad1 : (Iterable<BakedQuad>) list) {
                                Vector3fc vector3fc1 = bakedQuad1.position0();
                                Vector3fc vector3fc2 = bakedQuad1.position1();
                                Vector3fc vector3fc3 = bakedQuad1.position2();
                                Vector3fc vector3fc4 = bakedQuad1.position3();
                                drawEdge(
                                        vertexConsumer,
                                        pose,
                                        vector3fc1.x(),
                                        vector3fc1.y(),
                                        vector3fc1.z(),
                                        vector3fc2.x(),
                                        vector3fc2.y(),
                                        vector3fc2.z(),
                                        i,
                                        f);
                                drawEdge(
                                        vertexConsumer,
                                        pose,
                                        vector3fc2.x(),
                                        vector3fc2.y(),
                                        vector3fc2.z(),
                                        vector3fc3.x(),
                                        vector3fc3.y(),
                                        vector3fc3.z(),
                                        i,
                                        f);
                                drawEdge(
                                        vertexConsumer,
                                        pose,
                                        vector3fc3.x(),
                                        vector3fc3.y(),
                                        vector3fc3.z(),
                                        vector3fc4.x(),
                                        vector3fc4.y(),
                                        vector3fc4.z(),
                                        i,
                                        f);
                                drawEdge(
                                        vertexConsumer,
                                        pose,
                                        vector3fc4.x(),
                                        vector3fc4.y(),
                                        vector3fc4.z(),
                                        vector3fc1.x(),
                                        vector3fc1.y(),
                                        vector3fc1.z(),
                                        i,
                                        f);
                            }
                        });
                if (HandShaderConfig.outlineGlow) {
                    float s = (float) HandShaderConfig.glowSpread;
                    int t = i >> 16 & 0xFF;
                    int u = i >> 8 & 0xFF;
                    int m = i & 0xFF;
                    int n = i >> 24 & 0xFF;
                    int o = Math.max(1, Math.min(255, Math.round(n * 0.55F)));
                    int p = o << 24 | t << 16 | u << 8 | m;
                    float q = r * (0.045F + 0.04F * s);
                    submitNodeCollector.submitCustomGeometry(
                            poseStack,
                            RenderTypes.entityTranslucentEmissive(getWhiteTexture()),
                            (pose, vertexConsumer) -> {
                                for (BakedQuad bakedQuad1 : (Iterable<BakedQuad>) list) {
                                    Direction direction = bakedQuad1.direction();
                                    float x = direction.getStepX();
                                    float y = direction.getStepY();
                                    float z = direction.getStepZ();
                                    Vector3fc vector3fc1 = bakedQuad1.position0();
                                    Vector3fc vector3fc2 = bakedQuad1.position1();
                                    Vector3fc vector3fc3 = bakedQuad1.position2();
                                    Vector3fc vector3fc4 = bakedQuad1.position3();
                                    drawEdgeGlow(
                                            vertexConsumer,
                                            pose,
                                            vector3fc1.x(),
                                            vector3fc1.y(),
                                            vector3fc1.z(),
                                            vector3fc2.x(),
                                            vector3fc2.y(),
                                            vector3fc2.z(),
                                            x,
                                            y,
                                            z,
                                            p,
                                            q);
                                    drawEdgeGlow(
                                            vertexConsumer,
                                            pose,
                                            vector3fc2.x(),
                                            vector3fc2.y(),
                                            vector3fc2.z(),
                                            vector3fc3.x(),
                                            vector3fc3.y(),
                                            vector3fc3.z(),
                                            x,
                                            y,
                                            z,
                                            p,
                                            q);
                                    drawEdgeGlow(
                                            vertexConsumer,
                                            pose,
                                            vector3fc3.x(),
                                            vector3fc3.y(),
                                            vector3fc3.z(),
                                            vector3fc4.x(),
                                            vector3fc4.y(),
                                            vector3fc4.z(),
                                            x,
                                            y,
                                            z,
                                            p,
                                            q);
                                    drawEdgeGlow(
                                            vertexConsumer,
                                            pose,
                                            vector3fc4.x(),
                                            vector3fc4.y(),
                                            vector3fc4.z(),
                                            vector3fc1.x(),
                                            vector3fc1.y(),
                                            vector3fc1.z(),
                                            x,
                                            y,
                                            z,
                                            p,
                                            q);
                                }
                            });
                }
            }
        }
    }

    private static void drawEdgeGlow(
            VertexConsumer vertexConsumer,
            Pose pose,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float l,
            float m,
            float n,
            int o,
            float p) {
        float q = i - f;
        float r = j - g;
        float s = k - h;
        float t = (float) Math.sqrt(q * q + r * r + s * s);
        float u = 0.0F;
        float v = 0.0F;
        float w = 0.0F;
        if (t > 1.0E-5F) {
            u = q / t;
            v = r / t;
            w = s / t;
        }

        float x = p * 0.70710677F;
        float y = l * p;
        float z = m * p;
        float ba = n * p;
        float bb = u * x;
        float bc = v * x;
        float bd = w * x;
        emitGlowQuad(
                vertexConsumer,
                pose,
                f,
                g,
                h,
                i,
                j,
                k,
                i + y + bb,
                j + z + bc,
                k + ba + bd,
                f + y - bb,
                g + z - bc,
                h + ba - bd,
                l,
                m,
                n,
                o);
    }
}
