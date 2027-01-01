package dev.clarity.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import dev.clarity.compat.MultiBufferSource;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class TrapBoxRenderer {
    public static final String[] STYLES =
            new String[] {"Glow Edges", "Gradient", "Shimmer", "Pulse", "Neon"};

    private TrapBoxRenderer() {}

    public static int style(String string) {
        for (int i = 0; i < STYLES.length; i++) {
            if (STYLES[i].equals(string)) {
                return i;
            }
        }

        return -1;
    }

    public static void render(
            PoseStack poseStack,
            List<TrapBoxRenderer.Box> list,
            int i,
            int j,
            int k,
            float f,
            float g,
            float h,
            boolean bl) {
        if (!list.isEmpty()) {
            Vec3 vec3 = ClarityRenderUtils.getCameraPos();
            ArrayList<TrapBoxRenderer.Fill> arrayList = new ArrayList<>();
            ArrayList<TrapBoxRenderer.Line> arrayList1 = new ArrayList<>();

            for (TrapBoxRenderer.Box box : (Iterable<TrapBoxRenderer.Box>) list) {
                AABB aABB = box.box().move(-vec3.x, -vec3.y, -vec3.z).inflate(0.002);
                float l = box.fade();
                float m = box.seed();
                switch (i) {
                    case 0:
                        int u = j;
                        arrayList.add(
                                new TrapBoxRenderer.Fill(
                                        aABB, argb(u, f * 0.55F * l), argb(u, f * 0.55F * l)));
                        arrayList1.add(
                                new TrapBoxRenderer.Line(
                                        aABB.inflate(0.035),
                                        argb(u, g * 0.1F * l),
                                        argb(u, g * 0.1F * l),
                                        9.0F));
                        arrayList1.add(
                                new TrapBoxRenderer.Line(
                                        aABB.inflate(0.015),
                                        argb(u, g * 0.22F * l),
                                        argb(u, g * 0.22F * l),
                                        5.0F));
                        arrayList1.add(
                                new TrapBoxRenderer.Line(
                                        aABB,
                                        argb(lighten(u, 0.35F), g * l),
                                        argb(lighten(u, 0.35F), g * l),
                                        2.0F));
                        break;
                    case 1:
                        arrayList.add(
                                new TrapBoxRenderer.Fill(
                                        aABB, argb(k, f * 0.35F * l), argb(j, f * l)));
                        arrayList1.add(
                                new TrapBoxRenderer.Line(
                                        aABB, argb(k, g * 0.6F * l), argb(j, g * l), 2.0F));
                        break;
                    case 2:
                        arrayList.add(
                                new TrapBoxRenderer.Fill(
                                        aABB, argb(j, f * 0.6F * l), argb(j, f * 0.6F * l)));
                        double t = aABB.maxY - aABB.minY;
                        double x = frac(h * 0.9F + m);
                        double d = aABB.minY + x * t;
                        double e = Math.min(0.09, t * 0.12);
                        AABB aABB1 =
                                new AABB(
                                                aABB.minX,
                                                Math.max(aABB.minY, d - e),
                                                aABB.minZ,
                                                aABB.maxX,
                                                Math.min(aABB.maxY, d + e),
                                                aABB.maxZ)
                                        .inflate(0.003, 0.0, 0.003);
                        int q = lighten(j, 0.6F);
                        float r = (float) Math.sin(Math.PI * x);
                        arrayList.add(
                                new TrapBoxRenderer.Fill(
                                        aABB1, argb(q, 0.55F * r * l), argb(q, 0.55F * r * l)));
                        arrayList1.add(
                                new TrapBoxRenderer.Line(
                                        aABB1, argb(q, 0.8F * r * l), argb(q, 0.8F * r * l), 1.5F));
                        arrayList1.add(
                                new TrapBoxRenderer.Line(
                                        aABB, argb(j, g * l), argb(j, g * l), 2.0F));
                        break;
                    case 3:
                        float s = 0.5F + 0.5F * (float) Math.sin(h * 4.0 + m * 6.2832);
                        int v = mix(k, j, s);
                        float w = f * (0.45F + 0.8F * s) * l;
                        arrayList.add(new TrapBoxRenderer.Fill(aABB, argb(v, w), argb(v, w)));
                        arrayList1.add(
                                new TrapBoxRenderer.Line(
                                        aABB.inflate(0.02 + 0.03 * s),
                                        argb(v, g * 0.18F * s * l),
                                        argb(v, g * 0.18F * s * l),
                                        7.0F));
                        arrayList1.add(
                                new TrapBoxRenderer.Line(
                                        aABB, argb(v, g * l), argb(v, g * l), 2.0F));
                        break;
                    default:
                        float n = 0.5F + 0.5F * (float) Math.sin(h * 2.0 + m * 6.2832);
                        int o = mix(j, k, n);
                        int p = mix(k, j, n);
                        arrayList.add(
                                new TrapBoxRenderer.Fill(
                                        aABB, argb(o, f * 0.12F * l), argb(p, f * 0.12F * l)));
                        arrayList1.add(
                                new TrapBoxRenderer.Line(
                                        aABB.inflate(0.04),
                                        argb(o, g * 0.1F * l),
                                        argb(p, g * 0.1F * l),
                                        11.0F));
                        arrayList1.add(
                                new TrapBoxRenderer.Line(
                                        aABB.inflate(0.018),
                                        argb(o, g * 0.25F * l),
                                        argb(p, g * 0.25F * l),
                                        6.0F));
                        arrayList1.add(
                                new TrapBoxRenderer.Line(
                                        aABB,
                                        argb(lighten(o, 0.5F), g * l),
                                        argb(lighten(p, 0.5F), g * l),
                                        2.5F));
                }
            }

            MultiBufferSource.BufferSource bufferSource = MultiBufferSource.shared();
            Pose pose = poseStack.last();
            RenderType renderType =
                    bl ? ClarityRenderUtils.ESP_QUADS : ClarityRenderUtils.ESP_QUADS_OCCLUDED;
            VertexConsumer vertexConsumer = bufferSource.getBuffer(renderType);

            for (TrapBoxRenderer.Fill fill : (Iterable<TrapBoxRenderer.Fill>) arrayList) {
                fillBox(vertexConsumer, pose, fill.b(), fill.bottom(), fill.top());
            }

            bufferSource.endBatch(renderType);
            RenderType renderType1 =
                    bl ? ClarityRenderUtils.ESP_OUTLINE : ClarityRenderUtils.ESP_OUTLINE_OCCLUDED;
            VertexConsumer vertexConsumer1 = bufferSource.getBuffer(renderType1);

            for (TrapBoxRenderer.Line line :
                    (Iterable<TrapBoxRenderer.Line>) arrayList1) {
                outlineBox(
                        vertexConsumer1, pose, line.b(), line.bottom(), line.top(), line.width());
            }

            bufferSource.endBatch(renderType1);
        }
    }

    private static void fillBox(VertexConsumer vertexConsumer, Pose pose, AABB aABB, int i, int j) {
        float f = (float) aABB.minX;
        float g = (float) aABB.minY;
        float h = (float) aABB.minZ;
        float k = (float) aABB.maxX;
        float l = (float) aABB.maxY;
        float m = (float) aABB.maxZ;
        vertexConsumer.addVertex(pose, f, g, h).setColor(i);
        vertexConsumer.addVertex(pose, k, g, h).setColor(i);
        vertexConsumer.addVertex(pose, k, g, m).setColor(i);
        vertexConsumer.addVertex(pose, f, g, m).setColor(i);
        vertexConsumer.addVertex(pose, f, l, h).setColor(j);
        vertexConsumer.addVertex(pose, f, l, m).setColor(j);
        vertexConsumer.addVertex(pose, k, l, m).setColor(j);
        vertexConsumer.addVertex(pose, k, l, h).setColor(j);
        vertexConsumer.addVertex(pose, f, g, h).setColor(i);
        vertexConsumer.addVertex(pose, f, l, h).setColor(j);
        vertexConsumer.addVertex(pose, k, l, h).setColor(j);
        vertexConsumer.addVertex(pose, k, g, h).setColor(i);
        vertexConsumer.addVertex(pose, f, g, m).setColor(i);
        vertexConsumer.addVertex(pose, k, g, m).setColor(i);
        vertexConsumer.addVertex(pose, k, l, m).setColor(j);
        vertexConsumer.addVertex(pose, f, l, m).setColor(j);
        vertexConsumer.addVertex(pose, f, g, h).setColor(i);
        vertexConsumer.addVertex(pose, f, g, m).setColor(i);
        vertexConsumer.addVertex(pose, f, l, m).setColor(j);
        vertexConsumer.addVertex(pose, f, l, h).setColor(j);
        vertexConsumer.addVertex(pose, k, g, h).setColor(i);
        vertexConsumer.addVertex(pose, k, l, h).setColor(j);
        vertexConsumer.addVertex(pose, k, l, m).setColor(j);
        vertexConsumer.addVertex(pose, k, g, m).setColor(i);
    }

    private static void outlineBox(
            VertexConsumer vertexConsumer, Pose pose, AABB aABB, int i, int j, float f) {
        float g = (float) aABB.minX;
        float h = (float) aABB.minY;
        float k = (float) aABB.minZ;
        float l = (float) aABB.maxX;
        float m = (float) aABB.maxY;
        float n = (float) aABB.maxZ;
        line(vertexConsumer, pose, g, h, k, l, h, k, 1.0F, 0.0F, 0.0F, i, i, f);
        line(vertexConsumer, pose, l, h, k, l, h, n, 0.0F, 0.0F, 1.0F, i, i, f);
        line(vertexConsumer, pose, l, h, n, g, h, n, -1.0F, 0.0F, 0.0F, i, i, f);
        line(vertexConsumer, pose, g, h, n, g, h, k, 0.0F, 0.0F, -1.0F, i, i, f);
        line(vertexConsumer, pose, g, m, k, l, m, k, 1.0F, 0.0F, 0.0F, j, j, f);
        line(vertexConsumer, pose, l, m, k, l, m, n, 0.0F, 0.0F, 1.0F, j, j, f);
        line(vertexConsumer, pose, l, m, n, g, m, n, -1.0F, 0.0F, 0.0F, j, j, f);
        line(vertexConsumer, pose, g, m, n, g, m, k, 0.0F, 0.0F, -1.0F, j, j, f);
        line(vertexConsumer, pose, g, h, k, g, m, k, 0.0F, 1.0F, 0.0F, i, j, f);
        line(vertexConsumer, pose, l, h, k, l, m, k, 0.0F, 1.0F, 0.0F, i, j, f);
        line(vertexConsumer, pose, l, h, n, l, m, n, 0.0F, 1.0F, 0.0F, i, j, f);
        line(vertexConsumer, pose, g, h, n, g, m, n, 0.0F, 1.0F, 0.0F, i, j, f);
    }

    private static void line(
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
            int p,
            float q) {
        vertexConsumer
                .addVertex(pose, f, g, h)
                .setColor(o)
                .setNormal(pose, l, m, n)
                .setLineWidth(q);
        vertexConsumer
                .addVertex(pose, i, j, k)
                .setColor(p)
                .setNormal(pose, l, m, n)
                .setLineWidth(q);
    }

    private static int argb(int i, float f) {
        int j = Math.round(Math.max(0.0F, Math.min(1.0F, f)) * 255.0F);
        return j << 24 | i & 16777215;
    }

    private static int mix(int i, int j, float f) {
        int k = Math.round((i >> 16 & 0xFF) + ((j >> 16 & 0xFF) - (i >> 16 & 0xFF)) * f);
        int l = Math.round((i >> 8 & 0xFF) + ((j >> 8 & 0xFF) - (i >> 8 & 0xFF)) * f);
        int m = Math.round((i & 0xFF) + ((j & 0xFF) - (i & 0xFF)) * f);
        return k << 16 | l << 8 | m;
    }

    private static int lighten(int i, float f) {
        return mix(i, 16777215, f);
    }

    private static double frac(double d) {
        return d - Math.floor(d);
    }

    public record Box(AABB box, float fade, float seed) {}

    private record Fill(AABB b, int bottom, int top) {}

    private record Line(AABB b, int bottom, int top, float width) {}
}
