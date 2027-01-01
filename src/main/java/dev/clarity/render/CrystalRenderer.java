package dev.clarity.render;

import java.awt.Color;
import java.nio.charset.StandardCharsets;
import dev.clarity.modules.visual.CrystalView;
import dev.clarity.render.glow.GlowBoxes;
import dev.clarity.render.worldfx.WorldFx;
import dev.clarity.util.ClarityRenderUtils;
import dev.clarity.util.ThemeColors;
import net.minecraft.world.phys.Vec3;

public final class CrystalRenderer {
    private static final float[] A = new float[3];
    private static final float[] B = new float[3];
    private static final long START = System.nanoTime();

    private CrystalRenderer() {}

    public static void draw(CrystalView crystalView, long l) {
        if (!crystalView.tracks.isEmpty() || !crystalView.pops.isEmpty()) {
            Vec3 vec3 = ClarityRenderUtils.getCameraPos();
            float f = (float) ((l - START) / 1.0E9 % 3600.0);
            int i = colours(crystalView, f, A, B);
            boolean bl = crystalView.glass();
            boolean bl1 = crystalView.walls();
            boolean bl2 = crystalView.spawnAnimation();
            float g = bl ? crystalView.size() : 1.0F;
            WorldFx.begin();
            if (bl) {
                for (CrystalView.Track track : crystalView.tracks.values()) {
                    if (!track.popped) {
                        float h = (float) (l - track.spawnNanos) / 1.0E9F;
                        float j = bl2 ? outBack(h / 0.35F) : 1.0F;
                        float k = bl2 ? clamp01(h / 0.18F) : 1.0F;
                        CrystalModelFx.emit(
                                (float) (track.fx - vec3.x),
                                (float) (track.fy - vec3.y),
                                (float) (track.fz - vec3.z),
                                track.age,
                                k,
                                g * j,
                                0.0F,
                                track.seed);
                    }
                }
            }

            if (crystalView.afterimage()) {
                float o = Math.max(0.1F, crystalView.popDuration());

                for (CrystalView.Pop pop : crystalView.pops) {
                    float q = clamp01((float) (l - pop.nanos) / 1.0E9F / o);
                    if (!(q >= 1.0F)) {
                        float s = 1.0F - (1.0F - q) * (1.0F - q);
                        CrystalModelFx.emit(
                                (float) (pop.fx - vec3.x),
                                (float) (pop.fy - vec3.y) + 0.15F * s,
                                (float) (pop.fz - vec3.z),
                                pop.age,
                                1.0F,
                                g * (1.0F + 0.12F * s),
                                Math.max(0.001F, q),
                                pop.seed);
                    }
                }
            }

            if (!WorldFx.isEmpty()) {
                WorldFx.flush(
                        "crystalglass",
                        bl1,
                        shader -> {
                            shader.setUniform1f("uTime", f);
                            shader.setUniform3f("uA", A[0], A[1], A[2]);
                            shader.setUniform3f("uB", B[0], B[1], B[2]);
                        });
            }

            float p = crystalView.glow();
            if (!(p <= 0.01F)) {
                GlowBoxes.begin();

                for (CrystalView.Track track1 : crystalView.tracks.values()) {
                    if (!track1.popped) {
                        float r = (float) (l - track1.spawnNanos) / 1.0E9F;
                        float t = bl && bl2 ? outBack(r / 0.35F) : 1.0F;
                        float m = bl2 ? clamp01(r / 0.25F) : 1.0F;
                        float n = m * Math.min(1.0F, 0.55F + 0.45F * p);
                        CrystalModelFx.boxes(
                                (float) (track1.fx - vec3.x),
                                (float) (track1.fy - vec3.y),
                                (float) (track1.fz - vec3.z),
                                track1.age,
                                g * t,
                                (w, x, y, z, ba, bb, bc, bd, be, bf, bg, bh, bi, bj, bk, bm) ->
                                        GlowBoxes.obb(
                                                w,
                                                x,
                                                y,
                                                z,
                                                ba,
                                                bb,
                                                bc,
                                                bd,
                                                be,
                                                bf,
                                                bg,
                                                bh,
                                                bi + 0.004F,
                                                bj + 0.004F,
                                                bk + 0.004F,
                                                i,
                                                n,
                                                bl1));
                    }
                }

                if (!GlowBoxes.isEmpty()) {
                    GlowBoxes.draw(
                            new GlowBoxes.Style(6.0F + 6.0F * p, 0.5F + 0.5F * p, 0.0F, true));
                }
            }
        }
    }

    private static int colours(CrystalView crystalView, float f, float[] g, float[] h) {
        int i;
        int j;
        switch (crystalView.colorMode()) {
            case "Custom":
                i = ThemeColors.parseHexRgb(crystalView.color(), 8037111);
                j = ThemeColors.parseHexRgb(crystalView.color2(), 4020641);
                break;
            case "Chroma":
                i = Color.HSBtoRGB(f * 0.08F % 1.0F, 0.6F, 1.0F);
                j = Color.HSBtoRGB((f * 0.08F + 0.33F) % 1.0F, 0.7F, 0.75F);
                break;
            default:
                i = ThemeColors.getAccentRgb();
                j = ThemeColors.getAccent2Rgb();
        }

        g[0] = (i >> 16 & 0xFF) / 255.0F;
        g[1] = (i >> 8 & 0xFF) / 255.0F;
        g[2] = (i & 0xFF) / 255.0F;
        h[0] = (j >> 16 & 0xFF) / 255.0F;
        h[1] = (j >> 8 & 0xFF) / 255.0F;
        h[2] = (j & 0xFF) / 255.0F;
        return i & 16777215;
    }

    private static float clamp01(float f) {
        return f < 0.0F ? 0.0F : (f > 1.0F ? 1.0F : f);
    }

    private static float outBack(float f) {
        f = clamp01(f) - 1.0F;
        float g = 1.7F;
        return 1.0F + (g + 1.0F) * f * f * f + g * f * f;
    }
}
