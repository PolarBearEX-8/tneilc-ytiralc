package dev.clarity.render.worldfx;

import dev.clarity.render.Shader;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import dev.clarity.render.compat.GlStateManager;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.system.MemoryUtil;

public final class GpuFx {
    public static final String[] SKY =
            new String[] {
                "Snow",
                "Rain",
                "Sakura",
                "Embers",
                "Fireflies",
                "Starfall",
                "Leaves",
                "Hearts",
                "Bubbles",
                "Aurora",
                "Galaxy",
                "Plasma",
                "Butterflies",
                "Ash",
                "Matrix",
                "Crystals",
                "Lanterns",
                "Comet Trails",
                "Will-o-Wisps"
            };
    public static final String[] HIT =
            new String[] {"Sparks", "Embers", "Shards", "Blood", "Magic", "Nova"};
    private static final float[] HIT_LIFE = new float[] {0.7F, 1.5F, 1.1F, 0.8F, 1.2F, 0.6F};
    private static final int HM = 128;
    private static final float[] heights = new float[32768];
    private static int hmOriginX;
    private static int hmOriginZ;
    private static int hmBaseY;
    private static boolean hmValid = false;
    private static boolean hmDirty = false;
    private static long hmBuiltAt = 0L;
    private static int hmTex = 0;
    private static FloatBuffer hmBuf;
    private static final List<GpuFx.Burst> bursts = new ArrayList<>();
    private static final float[] uBurst = new float[128];
    private static final float[] uInfo = new float[128];
    private static int burstCounter = 0;

    private GpuFx() {}

    public static int skyStyle(String string) {
        return indexOf(SKY, string);
    }

    public static int hitStyle(String string) {
        if ("Stars".equals(string)) {
            string = "Embers";
        } else if ("Hearts".equals(string)) {
            string = "Magic";
        } else if ("Confetti".equals(string)) {
            string = "Shards";
        }

        return indexOf(HIT, string);
    }

    public static void tickHeightmap() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null && minecraft.level != null) {
            Vec3 vec3 = ClarityRenderUtils.getCameraPos();
            int i = (int) Math.floor(vec3.x);
            int j = (int) Math.floor(vec3.z);
            long l = System.nanoTime();
            boolean bl = Math.abs(i - (hmOriginX + 64)) > 4 || Math.abs(j - (hmOriginZ + 64)) > 4;
            if (!hmValid || bl || l - hmBuiltAt >= 2000000000L) {
                hmOriginX = i - 64;
                hmOriginZ = j - 64;
                hmBaseY = (int) Math.floor(vec3.y);
                MutableBlockPos mutableBlockPos = new MutableBlockPos();

                for (int k = 0; k < 128; k++) {
                    for (int m = 0; m < 128; m++) {
                        int n =
                                minecraft.level.getHeight(
                                        Types.MOTION_BLOCKING, hmOriginX + m, hmOriginZ + k);
                        float f = 0.0F;

                        try {
                            mutableBlockPos.set(hmOriginX + m, n - 1, hmOriginZ + k);
                            if (!minecraft.level.getFluidState(mutableBlockPos).isEmpty()) {
                                f = 1.0F;
                            }
                        } catch (Throwable throwable) {
                        }

                        heights[(k * 128 + m) * 2] = n - hmBaseY;
                        heights[(k * 128 + m) * 2 + 1] = f;
                    }
                }

                hmValid = true;
                hmDirty = true;
                hmBuiltAt = l;
            }
        }
    }

    private static int heightTexture() {
        if (!hmValid) {
            return 0;
        }

        if (hmTex != 0 && !hmDirty) {
            return hmTex;
        }

        if (hmBuf == null) {
            hmBuf = MemoryUtil.memAllocFloat(32768);
        }

        hmBuf.clear();
        hmBuf.put(heights).flip();
        GlStateManager._activeTexture(33984);
        int i = GL11.glGetInteger(32873);
        int j = GL11.glGetInteger(35055);
        int k = GL11.glGetInteger(3314);
        int l = GL11.glGetInteger(3316);
        int m = GL11.glGetInteger(3315);
        int n = GL11.glGetInteger(3317);
        GL15.glBindBuffer(35052, 0);
        GL11.glPixelStorei(3314, 0);
        GL11.glPixelStorei(3316, 0);
        GL11.glPixelStorei(3315, 0);
        GL11.glPixelStorei(3317, 4);
        boolean bl = hmTex == 0;
        if (bl) {
            hmTex = GL11.glGenTextures();
        }

        GlStateManager._bindTexture(hmTex);
        if (bl) {
            GL11.glTexParameteri(3553, 10241, 9728);
            GL11.glTexParameteri(3553, 10240, 9728);
            GL11.glTexParameteri(3553, 33085, 0);
            GL11.glTexImage2D(3553, 0, 33328, 128, 128, 0, 33319, 5126, hmBuf);
        } else {
            GL11.glTexSubImage2D(3553, 0, 0, 0, 128, 128, 33319, 5126, hmBuf);
        }

        GL11.glPixelStorei(3314, k);
        GL11.glPixelStorei(3316, l);
        GL11.glPixelStorei(3315, m);
        GL11.glPixelStorei(3317, n);
        GL15.glBindBuffer(35052, j);
        GlStateManager._bindTexture(i);
        hmDirty = false;
        return hmTex;
    }

    public static int heightTextureForRain() {
        return heightTexture();
    }

    public static float[] heightmapInfo() {
        Vec3 vec3 = ClarityRenderUtils.getCameraPos();
        return new float[] {
            (float) (vec3.x - hmOriginX),
            (float) (vec3.z - hmOriginZ),
            (float) (vec3.y - hmBaseY),
            128.0F
        };
    }

    public static void sky(
            int i,
            int j,
            float f,
            float g,
            float h,
            float k,
            float[] l,
            float[] m,
            boolean bl,
            float n,
            boolean bl1,
            float o) {
        Vec3 vec3 = ClarityRenderUtils.getCameraPos();
        float p = Math.max(4.0F, Math.min(f, 46.0F) * 2.0F);
        float q = Math.max(6.0F, g * 2.5F);
        float r = (float) mod(vec3.x, p);
        float s = (float) mod(vec3.y, q);
        float t = (float) mod(vec3.z, p);
        int u = bl1 ? heightTexture() : 0;
        boolean bl2 = u != 0;
        int v = Math.max(1, Math.min(60000, (int) (j * (p * p) / 1024.0F)));
        float w = (float) (vec3.x - hmOriginX);
        float x = (float) (vec3.z - hmOriginZ);
        float y = (float) (vec3.y - hmBaseY);
        WorldFx.drawInstanced(
                "weather",
                v,
                false,
                u,
                shader -> {
                    shader.setUniform1f("uTime", o);
                    shader.setUniform2f("uBox", p, q);
                    shader.setUniform3f("uCamMod", r, s, t);
                    shader.setUniform1i("uStyle", i);
                    shader.setUniform1f("uSize", k);
                    shader.setUniform1f("uSpeed", h);
                    shader.setUniform1i("uHeight", 0);
                    shader.setUniform2f("uHmOff", w, x);
                    shader.setUniform1f("uHmCamY", y);
                    shader.setUniform1i("uUseHeight", bl2 ? 1 : 0);
                    shader.setUniform1i("uHmSize", 128);
                    shader.setUniform3f("uColor1", l[0], l[1], l[2]);
                    shader.setUniform3f("uColor2", m[0], m[1], m[2]);
                    shader.setUniform1i("uNatural", bl ? 1 : 0);
                    shader.setUniform1f("uOpacity", n);
                });
    }

    public static void addBurst(int i, double d, double e, double f, float g) {
        float h = HIT_LIFE[Math.max(0, Math.min(HIT_LIFE.length - 1, i))];
        float j = burstCounter++ * 0.6180339F % 1.0F;
        bursts.add(new GpuFx.Burst(d, e, f, System.nanoTime(), j, g, h));

        while (bursts.size() > 32) {
            bursts.remove(0);
        }
    }

    public static boolean hasBursts() {
        return !bursts.isEmpty();
    }

    public static void renderBursts(
            int i, int j, float f, float[] g, float[] h, boolean bl, boolean bl1) {
        long l = System.nanoTime();
        bursts.removeIf(burst1 -> (l - burst1.t) / 1.0E9 > burst1.life);
        if (!bursts.isEmpty()) {
            Vec3 vec3 = ClarityRenderUtils.getCameraPos();
            int k = bursts.size();
            Arrays.fill(uBurst, 0.0F);
            Arrays.fill(uInfo, 0.0F);

            for (int m = 0; m < k; m++) {
                GpuFx.Burst burst = (GpuFx.Burst) bursts.get(m);
                uBurst[m * 4] = (float) (burst.x - vec3.x);
                uBurst[m * 4 + 1] = (float) (burst.y - vec3.y);
                uBurst[m * 4 + 2] = (float) (burst.z - vec3.z);
                uBurst[m * 4 + 3] = (float) ((l - burst.t) / 1.0E9);
                uInfo[m * 4] = burst.seed;
                uInfo[m * 4 + 1] = burst.scale;
                uInfo[m * 4 + 2] = burst.life;
            }

            int n = Math.max(4, Math.min(64, j));
            WorldFx.drawInstanced(
                    "burst",
                    k * n,
                    bl1,
                    0,
                    shader -> {
                        shader.setUniform4fv("uBurst", uBurst);
                        shader.setUniform4fv("uInfo", uInfo);
                        shader.setUniform1i("uPer", n);
                        shader.setUniform1i("uStyle", i);
                        shader.setUniform1f("uSize", f);
                        shader.setUniform3f("uColor1", g[0], g[1], g[2]);
                        shader.setUniform3f("uColor2", h[0], h[1], h[2]);
                        shader.setUniform1i("uNatural", bl ? 1 : 0);
                    });
        }
    }

    public static void auraParticles(
            int i,
            double d,
            double e,
            double f,
            float g,
            float h,
            int j,
            float k,
            float[] l,
            float[] m,
            float n,
            float o,
            boolean bl) {
        Vec3 vec3 = ClarityRenderUtils.getCameraPos();
        byte b = 14;
        float p = (float) (d - vec3.x);
        float q = (float) (e - vec3.y);
        float r = (float) (f - vec3.z);
        int s = i == 0 ? j * 14 : j;
        WorldFx.drawInstanced(
                "aurap",
                s,
                bl,
                0,
                shader -> {
                    shader.setUniform3f("uCenter", p, q, r);
                    shader.setUniform1f("uHeight", g);
                    shader.setUniform1f("uRadius", h);
                    shader.setUniform1f("uTime", o);
                    shader.setUniform1f("uSize", k);
                    shader.setUniform1i("uMode", i);
                    shader.setUniform1i("uTail", 14);
                    shader.setUniform3f("uColor1", l[0], l[1], l[2]);
                    shader.setUniform3f("uColor2", m[0], m[1], m[2]);
                    shader.setUniform1f("uOpacity", n);
                });
    }

    private static double mod(double d, double e) {
        double f = d % e;
        return f < 0.0 ? f + e : f;
    }

    private static int indexOf(String[] strings, String string) {
        if (string != null) {
            for (int i = 0; i < strings.length; i++) {
                if (strings[i].equalsIgnoreCase(string)) {
                    return i;
                }
            }
        }

        return -1;
    }

    private record Burst(
            double x, double y, double z, long t, float seed, float scale, float life) {}
}
