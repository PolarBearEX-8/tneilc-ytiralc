package dev.clarity.render.worldfx;

import dev.clarity.render.Shader;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;
import dev.clarity.modules.visual.cosmetics.Attach;
import dev.clarity.render.worldshader.WorldShaderRenderer;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.world.phys.Vec3;

public final class CosmeticRender {
    private static final float[] AX_R = new float[3];
    private static final float[] AX_U = new float[3];
    private static final float[] AX_F = new float[3];
    public static boolean fullbright;
    private static final float[] ZERO4 = new float[4];

    private CosmeticRender() {}

    public static float[] sun() {
        double d = WorldShaderRenderer.sunAngle;
        float f = (float) (-Math.sin(d));
        float g = (float) Math.cos(d);
        if (g < -0.06F) {
            f = -f;
            g = -g;
        }

        float h = f * 0.9F;
        float i = Math.max(0.25F, g);
        float j = 0.35F;
        float k = (float) Math.sqrt(h * h + i * i + j * j);
        return new float[] {h / k, i / k, j / k};
    }

    public static float day() {
        double d = WorldShaderRenderer.sunAngle;
        float f = (float) Math.cos(d);
        float g = Math.max(0.0F, Math.min(1.0F, (f + 0.12F) / 0.34F));
        return g * g * (3.0F - 2.0F * g);
    }

    public static void sdf(
            int i,
            float[] f,
            Attach.Frame frame,
            float g,
            float[] h,
            float[] j,
            float[] k,
            float l,
            boolean bl,
            float m) {
        sdf("sdfcos", i, f, frame, g, h, j, k, null, l, bl, m);
    }

    public static void sdf(
            String string,
            int i,
            float[] f,
            Attach.Frame frame,
            float g,
            float[] h,
            float[] j,
            float[] k,
            float[] l,
            float m,
            boolean bl,
            float n) {
        sdf(string, i, f, frame, g, h, j, k, l, m, bl, n, null, 0);
    }

    public static void sdf(
            String string,
            int i,
            float[] f,
            Attach.Frame frame,
            float g,
            float[] h,
            float[] j,
            float[] k,
            float[] l,
            int m,
            float n,
            boolean bl) {
        sdf(string, i, f, frame, g, h, j, k, l, n, bl, 0.0F, null, m);
    }

    public static void sdf(
            String string,
            int i,
            float[] f,
            Attach.Frame frame,
            float g,
            float[] h,
            float[] j,
            float[] k,
            int l,
            float m,
            boolean bl) {
        sdf(string, i, f, frame, g, h, j, k, null, m, bl, 0.0F, null, l);
    }

    public static void sdf(
            String string,
            int i,
            float[] f,
            Attach.Frame frame,
            float g,
            float[] h,
            float[] j,
            float[] k,
            float[] l,
            float m,
            boolean bl,
            float n,
            Consumer<Shader> consumer) {
        sdf(string, i, f, frame, g, h, j, k, l, m, bl, n, consumer, 0);
    }

    private static void sdf(
            String string,
            int i,
            float[] f,
            Attach.Frame frame,
            float g,
            float[] h,
            float[] j,
            float[] k,
            float[] l,
            float m,
            boolean bl,
            float n,
            Consumer<Shader> consumer,
            int o) {
        Vec3 vec3 = ClarityRenderUtils.getCameraPos();
        float[] p =
                new float[] {
                    (float) (frame.ox - vec3.x),
                    (float) (frame.oy - vec3.y),
                    (float) (frame.oz - vec3.z)
                };
        float[] q = new float[] {(float) frame.rx, (float) frame.ry, (float) frame.rz};
        float[] r = new float[] {(float) frame.ux, (float) frame.uy, (float) frame.uz};
        float[] s = new float[] {(float) frame.fx, (float) frame.fy, (float) frame.fz};
        float t = p[0] * p[0] + p[1] * p[1] + p[2] * p[2];
        float u = (Math.abs(f[0]) + Math.abs(f[1]) + Math.abs(f[2]) + f[3] + f[4] + f[5]) * g;
        if (!(t > 25600.0F)) {
            float[] v = new float[3];
            WorldFx.axes(AX_R, AX_U, v);
            if (!(p[0] * v[0] + p[1] * v[1] + p[2] * v[2] < -u)) {
                float[] w = l == null ? ZERO4 : l;
                WorldFx.begin();
                SdfCosmetic.proxy(WorldFx::vertex, p, q, r, s, g, f);
                float[] x = sun();
                float y = fullbright ? 1.0F : day();
                String string3 = String.valueOf(i);
                String string2 = String.valueOf(string);
                String string1 = string2 + "#" + string3;
                if (string.startsWith("vol") && !bl && !cameraInside(p, q, r, s, g, f)) {
                    String string4 = String.valueOf(string1);
                    string1 = string4 + ",EARLY_Z";
                }

                Consumer<Shader> consumer1 =
                        shader -> {
                            shader.setUniform3f("uO", p[0], p[1], p[2]);
                            shader.setUniform3f("uR", q[0], q[1], q[2]);
                            shader.setUniform3f("uU", r[0], r[1], r[2]);
                            shader.setUniform3f("uF", s[0], s[1], s[2]);
                            shader.setUniform1f("uS", g);
                            shader.setUniform3f("uBoxC", f[0], f[1], f[2]);
                            shader.setUniform3f("uBoxH", f[3], f[4], f[5]);
                            shader.setUniform1f("uTime", n);
                            shader.setUniform3f("uC1", h[0], h[1], h[2]);
                            shader.setUniform3f("uC2", j[0], j[1], j[2]);
                            shader.setUniform4f("uP", k[0], k[1], k[2], k[3]);
                            shader.setUniform4f("uQ", w[0], w[1], w[2], w[3]);
                            shader.setUniform3f("uSun", x[0], x[1], x[2]);
                            shader.setUniform1f("uDay", y);
                            shader.setUniform1f("uOpacity", m);
                            shader.setUniform1f("uStepScale", 1.0F);
                            if (consumer != null) {
                                consumer.accept(shader);
                            }
                        };
                if (o == 0) {
                    WorldFx.flush(string1, bl, false, consumer1);
                } else {
                    WorldFx.flushTextured(string1, bl, true, o, false, consumer1);
                }
            }
        }
    }

    private static boolean cameraInside(
            float[] f, float[] g, float[] h, float[] i, float j, float[] k) {
        float l = 1.02F;
        float m = f[0] + (g[0] * k[0] + h[0] * k[1] + i[0] * k[2]) * j;
        float n = f[1] + (g[1] * k[0] + h[1] * k[1] + i[1] * k[2]) * j;
        float o = f[2] + (g[2] * k[0] + h[2] * k[1] + i[2] * k[2]) * j;
        float p = -(m * g[0] + n * g[1] + o * g[2]) / j;
        float q = -(m * h[0] + n * h[1] + o * h[2]) / j;
        float r = -(m * i[0] + n * i[1] + o * i[2]) / j;
        return Math.abs(p) < k[3] * l && Math.abs(q) < k[4] * l && Math.abs(r) < k[5] * l;
    }

    public static float[] rgb(int i) {
        return new float[] {
            (i >> 16 & 0xFF) / 255.0F, (i >> 8 & 0xFF) / 255.0F, (i & 0xFF) / 255.0F
        };
    }
}
