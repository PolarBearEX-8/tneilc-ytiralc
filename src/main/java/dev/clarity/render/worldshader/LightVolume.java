package dev.clarity.render.worldshader;

import java.nio.ByteBuffer;
import java.util.Arrays;
import dev.clarity.render.compat.GlStateManager;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL15;
import org.lwjgl.system.MemoryUtil;

public final class LightVolume {
    public static final int SX = 48;
    public static final int SY = 32;
    public static final int SZ = 48;
    private static final int COLS = 2304;
    private static final int BUDGET = 384;
    private static final byte[] rawB = new byte[73728];
    private static final byte[] rawS = new byte[73728];
    private static final byte[] out = new byte[147456];
    private static final long[] stamp = new long[2304];
    private static int originX;
    private static int originY;
    private static int originZ;
    private static boolean valid = false;
    private static boolean dirty = false;
    private static int cursor = 0;
    private static Level lastLevel;
    private static long lastUse = 0L;
    private static int tex = 0;
    private static ByteBuffer buf;
    private static long lastTick = 0L;

    private LightVolume() {}

    private static int idx(int i, int j, int k) {
        return (k * 32 + j) * 48 + i;
    }

    private static int wrap(int i, int j) {
        int k = i % j;
        return k < 0 ? k + j : k;
    }

    private static long key(int i, int j) {
        return (long) i << 32 ^ j & 4294967295L;
    }

    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null && minecraft.level != null && minecraft.player != null) {
            long l = System.nanoTime();
            if (!valid || l - lastTick >= 30000000L) {
                lastTick = l;
                lastUse = l;
                if (minecraft.level != lastLevel) {
                    lastLevel = minecraft.level;
                    valid = false;
                }

                Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                int i = (int) Math.floor(vec3.x);
                int j = (int) Math.floor(vec3.y);
                int k = (int) Math.floor(vec3.z);
                int m = i - 24;
                int n = k - 24;
                boolean bl = !valid || Math.abs(j - (originY + 16)) > 6;
                if (!valid) {
                    Arrays.fill(stamp, Long.MIN_VALUE);
                }

                originX = m;
                originZ = n;
                if (bl) {
                    originY = j - 16;
                    Arrays.fill(stamp, Long.MIN_VALUE);
                }

                valid = true;
                MutableBlockPos mutableBlockPos = new MutableBlockPos();
                int o = 0;

                for (int p = 0; p < 48 && o < 384; p++) {
                    int q = originX + p;
                    int r = wrap(q, 48);

                    for (int s = 0; s < 48 && o < 384; s++) {
                        int t = originZ + s;
                        int u = wrap(t, 48);
                        if (stamp[u * 48 + r] != key(q, t)) {
                            fillColumn(minecraft.level, mutableBlockPos, q, t, r, u);
                            o++;
                        }
                    }
                }

                for (int v = 0; v < 2304 && o < 384; v++) {
                    cursor = (cursor + 1) % 2304;
                    int w = cursor % 48;
                    int x = cursor / 48;
                    int y = originX + w;
                    int z = originZ + x;
                    fillColumn(minecraft.level, mutableBlockPos, y, z, wrap(y, 48), wrap(z, 48));
                    o++;
                }

                dirty = true;
            }
        } else {
            valid = false;
        }
    }

    private static void fillColumn(
            Level level, MutableBlockPos mutableBlockPos, int i, int j, int k, int l) {
        for (int m = 0; m < 32; m++) {
            int n = originY + m;
            int o = wrap(n, 32);
            mutableBlockPos.set(i, n, j);
            int p = idx(k, o, l);
            rawB[p] = (byte) level.getBrightness(LightLayer.BLOCK, mutableBlockPos);
            rawS[p] = (byte) level.getBrightness(LightLayer.SKY, mutableBlockPos);
        }

        stamp[l * 48 + k] = key(i, j);
        fillOut(k, l);
        fillOut(wrap(k + 1, 48), l);
        fillOut(wrap(k - 1, 48), l);
        fillOut(k, wrap(l + 1, 48));
        fillOut(k, wrap(l - 1, 48));
    }

    private static void fillOut(int i, int j) {
        int k = wrap(i + 1, 48);
        int l = wrap(i - 1, 48);
        int m = wrap(j + 1, 48);
        int n = wrap(j - 1, 48);

        for (int o = 0; o < 32; o++) {
            int p = idx(i, o, j);
            int q = rawB[p];
            int r = rawS[p];
            if (q == 0 || r == 0) {
                int s = wrap(o + 1, 32);
                int t = wrap(o - 1, 32);
                int[] u =
                        new int[] {
                            idx(k, o, j),
                            idx(l, o, j),
                            idx(i, s, j),
                            idx(i, t, j),
                            idx(i, o, m),
                            idx(i, o, n)
                        };
                int v = 0;
                int w = 0;

                for (int x : u) {
                    v = Math.max(v, rawB[x]);
                    w = Math.max(w, rawS[x]);
                }

                if (q == 0) {
                    q = Math.max(0, v - 1);
                }

                if (r == 0) {
                    r = Math.max(0, w - 1);
                }
            }

            out[p * 2] = (byte) (q * 17);
            out[p * 2 + 1] = (byte) (r * 17);
        }
    }

    public static float[] info() {
        if (valid && System.nanoTime() - lastUse <= 2000000000L) {
            Vec3 vec3 = ClarityRenderUtils.getCameraPos();
            return new float[] {
                (float) (originX - vec3.x),
                (float) (originY - vec3.y),
                (float) (originZ - vec3.z),
                wrap(originX, 48),
                wrap(originY, 32),
                wrap(originZ, 48)
            };
        } else {
            return null;
        }
    }

    public static int texture() {
        if (!valid) {
            return 0;
        }

        if (tex != 0 && !dirty) {
            return tex;
        }

        if (buf == null) {
            buf = MemoryUtil.memAlloc(out.length);
        }

        buf.clear();
        buf.put(out).flip();
        GlStateManager._activeTexture(33984);
        int i = GL11.glGetInteger(32874);
        int j = GL11.glGetInteger(35055);
        int k = GL11.glGetInteger(3314);
        int l = GL11.glGetInteger(3316);
        int m = GL11.glGetInteger(3315);
        int n = GL11.glGetInteger(3317);
        int o = GL11.glGetInteger(32878);
        int p = GL11.glGetInteger(32877);
        GL15.glBindBuffer(35052, 0);
        GL11.glPixelStorei(3314, 0);
        GL11.glPixelStorei(3316, 0);
        GL11.glPixelStorei(3315, 0);
        GL11.glPixelStorei(3317, 1);
        GL11.glPixelStorei(32878, 0);
        GL11.glPixelStorei(32877, 0);
        boolean bl = tex == 0;
        if (bl) {
            tex = GL11.glGenTextures();
        }

        GL11.glBindTexture(32879, tex);
        if (bl) {
            GL11.glTexParameteri(32879, 10241, 9729);
            GL11.glTexParameteri(32879, 10240, 9729);
            GL11.glTexParameteri(32879, 10242, 10497);
            GL11.glTexParameteri(32879, 10243, 10497);
            GL11.glTexParameteri(32879, 32882, 10497);
            GL11.glTexParameteri(32879, 33085, 0);
            GL12.glTexImage3D(32879, 0, 33323, 48, 32, 48, 0, 33319, 5121, buf);
        } else {
            GL12.glTexSubImage3D(32879, 0, 0, 0, 0, 48, 32, 48, 33319, 5121, buf);
        }

        GL11.glPixelStorei(3314, k);
        GL11.glPixelStorei(3316, l);
        GL11.glPixelStorei(3315, m);
        GL11.glPixelStorei(3317, n);
        GL11.glPixelStorei(32878, o);
        GL11.glPixelStorei(32877, p);
        GL15.glBindBuffer(35052, j);
        GL11.glBindTexture(32879, i);
        dirty = false;
        return tex;
    }

    public static void close() {
        if (tex != 0) {
            GL11.glDeleteTextures(tex);
            tex = 0;
        }

        if (buf != null) {
            MemoryUtil.memFree(buf);
            buf = null;
        }

        valid = false;
    }
}
