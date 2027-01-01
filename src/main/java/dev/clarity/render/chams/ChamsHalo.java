package dev.clarity.render.chams;

import com.mojang.blaze3d.pipeline.RenderTarget;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import dev.clarity.Clarity;
import dev.clarity.Unload;
import dev.clarity.render.PoseCapture;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.render.RawGlStateCapture;
import dev.clarity.render.Shader;
import dev.clarity.render.ShaderHelper;
import dev.clarity.render.fog.ShaderFogRenderer;
import dev.clarity.render.light.LightBus;
import dev.clarity.render.sky.SkyShaderRenderer;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;

public final class ChamsHalo {
    public static final int ECLIPSE = 0;
    public static final int AURORA = 1;
    public static final int WRAITH = 2;
    private static final int COLS = 6;
    private static final int ROWS = 4;
    private static final int MAX = 24;
    private static final int TILE = 256;
    private static final int MAX_LIGHTS = 6;
    private static final float REACH = 128.0F;
    private static final float LIGHT_REACH = 32.0F;
    private static final float SPAN = 3.0F;
    private static final float FAR = 7.0F;
    private static final String[] VARIANTS = new String[] {"halo#0", "halo#1", "halo#2", "halo#3"};
    private static final Map<Entity, ChamsHalo.Want> wanted = new LinkedHashMap<>();
    private static final ArrayList<Map.Entry<Entity, ChamsHalo.Want>> sorted = new ArrayList<>();
    private static final Matrix4f vp = new Matrix4f();
    private static final Matrix4f inv = new Matrix4f();
    private static final Vector4f tmp = new Vector4f();
    private static final float[] m16 = new float[16];
    private static final float[] pose = new float[90];
    private static final float[] probe = new float[90];
    private static final float[] boxes = new float[96];
    private static final float[][] rects = new float[24][4];
    private static final float[][] fars = new float[24][4];
    private static final float[] lamps = new float[288];
    private static final float[] tints = new float[96];
    private static final float[] tintsB = new float[96];
    private static final float[] dists = new float[24];
    private static final ChamsHalo.Want[] order = new ChamsHalo.Want[24];
    private static final int[] ids = new int[24];
    private static final int[] tex = new int[7];
    private static final int[] fbo = new int[7];
    private static final Shader[] shaders = new Shader[4];
    private static int nearest = 0;
    private static int linear = 0;
    private static int lastFrame = -1;
    private static boolean failed = false;
    private static boolean ready = false;
    private static final long START = System.nanoTime();

    private ChamsHalo() {}

    public static boolean want(
            Entity entity, int i, int j, int k, float f, float g, float h, boolean bl) {
        if (failed || PoseCapture.frameId() != lastFrame) {
            return false;
        }

        if (!wanted.containsKey(entity) && wanted.size() >= 24) {
            return false;
        }

        wanted.put(entity, new ChamsHalo.Want(j, k, i, f, g, h, bl));
        return ready
                && PoseCapture.body(entity, probe)
                && entity.distanceToSqr(ClarityRenderUtils.getCameraPos()) < 11664.0;
    }

    public static void lights() {
        if (!wanted.isEmpty()) {
            Vec3 vec3 = ClarityRenderUtils.getCameraPos();
            int i = 0;

            for (var entry : wanted.entrySet()) {
                ChamsHalo.Want want = (ChamsHalo.Want) entry.getValue();
                Entity entity = (Entity) entry.getKey();
                if (want.light
                        && !(want.power <= 0.01F)
                        && i < 6
                        && !(entity.distanceToSqr(vec3) > 1024.0)
                        && PoseCapture.body(entity, pose)) {
                    byte b = 15;
                    float f =
                            0.94F
                                    + 0.06F
                                            * (float)
                                                    Math.sin(
                                                            (System.nanoTime() - START)
                                                                            / 1.0E9
                                                                            * 2.3
                                                                    + entity.getId());

                    float g =
                            switch (want.kind) {
                                case 0 -> 0.85F;
                                case 1 -> 0.45F;
                                default -> 0.22F;
                            };
                    LightBus.hold(
                            4848210017741963264L | entity.getId() & 4294967295L,
                            pose[b],
                            pose[b + 1] - 0.35,
                            pose[b + 2],
                            (want.rgb >> 16 & 0xFF) / 255.0F,
                            (want.rgb >> 8 & 0xFF) / 255.0F,
                            (want.rgb & 0xFF) / 255.0F,
                            g * want.power * f);
                    i++;
                }
            }
        }
    }

    public static void draw() {
        lastFrame = PoseCapture.frameId();
        if (!wanted.isEmpty()) {
            try {
                if (!failed && !Unload.isUnloaded()) {
                    run();
                }
            } catch (Throwable throwable) {
                failed = true;
                Clarity.LOGGER.warn("[Clarity] chams halo failed", throwable);
            } finally {
                wanted.clear();
            }
        }
    }

    private static boolean build() {
        for (int i = 0; i < 4; i++) {
            if (shaders[i] == null) {
                shaders[i] = Shader.start("chams", VARIANTS[i]);
            }
        }

        for (Shader shader : shaders) {
            if (!shader.ready()) {
                return false;
            }
        }

        for (Shader shader1 : shaders) {
            shader1.finish("in the background");
        }

        nearest = sampler(9728);
        linear = sampler(9729);
        int j = GL11.glGetInteger(35055);
        GL15.glBindBuffer(35052, 0);
        GL13.glActiveTexture(33984);

        try {
            for (int k = 0; k < 7; k++) {
                int l = (k + 1) / 2;
                tex[k] = GL11.glGenTextures();
                GL11.glBindTexture(3553, tex[k]);
                GL11.glTexParameteri(3553, 33085, 0);
                GL11.glTexImage2D(
                        3553, 0, 34842, 1536 >> l, 1024 >> l, 0, 6408, 5126, (ByteBuffer) null);
                fbo[k] = GL30.glGenFramebuffers();
                GL30.glBindFramebuffer(36160, fbo[k]);
                GL30.glFramebufferTexture2D(36160, 36064, 3553, tex[k], 0);
                if (GL30.glCheckFramebufferStatus(36160) != 36053) {
                    String string = String.valueOf(k);
                    throw new IllegalStateException("halo target " + string);
                }
            }
        } finally {
            GL15.glBindBuffer(35052, j);
        }

        return true;
    }

    private static int sampler(int i) {
        int j = GL33.glGenSamplers();
        GL33.glSamplerParameteri(j, 10241, i);
        GL33.glSamplerParameteri(j, 10240, i);
        GL33.glSamplerParameteri(j, 10242, 33071);
        GL33.glSamplerParameteri(j, 10243, 33071);
        return j;
    }

    private static void bind(int i, int j, int k) {
        GL13.glActiveTexture(33984 + i);
        GL11.glBindTexture(3553, j);
        GL33.glBindSampler(i, k);
    }

    private static void run() {
        Minecraft minecraft = Minecraft.getInstance();
        RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
        if (minecraft.level != null
                && renderTarget != null
                && renderTarget.width > 0
                && renderTarget.height > 0) {
            int i = RawFramebufferUtil.getDepthTextureId(renderTarget);
            if (i != 0 && SkyShaderRenderer.levelViewProjection(vp)) {
                vp.invert(inv);
                if (inv.isFinite()) {
                    Vec3 vec3 = ClarityRenderUtils.getCameraPos();

                    try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                        if (!ready && !(ready = build())) {
                            return;
                        }

                        int[] j = new int[4];

                        for (int k = 0; k < 4; k++) {
                            GL13.glActiveTexture(33984 + k);
                            j[k] = GL11.glGetInteger(35097);
                        }

                        int n = GL11.glGetInteger(32873);
                        GL11.glDisable(2929);
                        GL11.glDepthMask(false);
                        GL11.glDisable(2884);
                        GL11.glDisable(3042);
                        GL11.glColorMask(true, true, true, true);
                        GL11.glDisable(3089);
                        inv.get(m16);
                        int l = masks(vec3, i);
                        if (l > 0) {
                            blur((l + 6 - 1) / 6);
                            if (RawFramebufferUtil.bindDirect(renderTarget)) {
                                composite(l, renderTarget, i);
                            }
                        }

                        for (int m = 0; m < 4; m++) {
                            GL33.glBindSampler(m, j[m]);
                        }

                        GL13.glActiveTexture(33987);
                        GL11.glBindTexture(3553, n);
                        GL13.glActiveTexture(33984);
                        GL20.glUseProgram(0);
                        GL11.glColorMask(true, true, true, true);
                    }
                }
            }
        }
    }

    private static int masks(Vec3 vec3, int i) {
        int j = 0;
        Shader shader = shaders[0];
        GL30.glBindFramebuffer(36160, fbo[0]);
        GL11.glDrawBuffer(36064);
        shader.bind();
        bind(0, i, nearest);
        shader.setUniform1i("uDepth", 0);
        shader.setUniformMatrix4f("uInvViewProj", m16);
        shader.setUniform1f("uTile", 256.0F);
        sorted.clear();
        sorted.addAll(wanted.entrySet());
        sorted.sort(
                (entry1, entry2) ->
                        Double.compare(
                                ((Entity) entry2.getKey()).distanceToSqr(vec3),
                                ((Entity) entry1.getKey()).distanceToSqr(vec3)));

        for (Map.Entry<Entity, ChamsHalo.Want> entry : sorted) {
            Entity entity = (Entity) entry.getKey();
            if (j < 24 && PoseCapture.body(entity, pose) && frame(vec3, rects[j], j)) {
                ChamsHalo.Want want = (ChamsHalo.Want) entry.getValue();
                order[j] = want;
                ids[j] = entity.getId();
                GL11.glViewport(j % 6 * 256, j / 6 * 256, 256, 256);
                shader.setUniform4fv("uBox", boxes);
                shader.setUniform4f("uRect", rects[j][0], rects[j][1], rects[j][2], rects[j][3]);
                shader.setUniform2f("uWeight", want.seen, want.behind);
                ShaderHelper.drawFullScreenQuad();
                j++;
            }
        }

        sorted.clear();

        for (int k = j; k % 6 != 0; k++) {
            GL11.glEnable(3089);
            GL11.glScissor(k % 6 * 256, k / 6 * 256, 256, 256);
            GL11.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
            GL11.glClear(16384);
            GL11.glDisable(3089);
        }

        return j;
    }

    private static void blur(int i) {
        Shader shader = shaders[1];
        shader.bind();
        shader.setUniform1i("uSource", 0);
        GL11.glEnable(3089);

        for (int j = 1; j < 7; j++) {
            int k = (j + 1) / 2;
            int l = 1536 >> k;
            int m = 1024 >> k;
            GL30.glBindFramebuffer(36160, fbo[j]);
            GL11.glDrawBuffer(36064);
            GL11.glViewport(0, 0, l, m);
            GL11.glScissor(0, 0, l, i * 256 >> k);
            bind(0, tex[j - 1], linear);
            boolean bl = (j & 1) == 1;
            shader.setUniform2f("uStep", bl ? 1.0F / l : 0.0F, bl ? 0.0F : 1.0F / m);
            ShaderHelper.drawFullScreenQuad();
        }
    }

    private static void composite(int i, RenderTarget renderTarget, int j) {
        Shader shader = shaders[2];
        GL11.glViewport(0, 0, renderTarget.width, renderTarget.height);
        GL11.glColorMask(true, true, true, false);
        GL11.glEnable(3042);
        GL14.glBlendEquation(32774);
        GL14.glBlendFuncSeparate(1, 771, 0, 1);
        bind(0, j, nearest);
        bind(1, tex[2], linear);
        bind(2, tex[4], linear);
        bind(3, tex[6], linear);
        glow(i, renderTarget);
        shader.bind();
        shader.setUniform1i("uDepth", 0);
        shader.setUniform1i("uNear", 1);
        shader.setUniform1i("uMid", 2);
        shader.setUniform1i("uWide", 3);
        shader.setUniformMatrix4f("uInvViewProj", m16);
        shader.setUniform1f("uTime", (float) ((System.nanoTime() - START) / 1.0E9 % 3600.0));
        shader.setUniform1f("uSpan", 3.0F);

        for (int k = 0; k < i; k++) {
            ChamsHalo.Want want = order[k];
            order[k] = null;
            float[] f = rects[k];
            float g = f[2] * 0.7F;
            float h = f[3] * 0.7F;
            int l = edge(f[0] - g, renderTarget.width);
            int m = edge(f[0] + g, renderTarget.width) + 1;
            int n = edge(f[1] - h, renderTarget.height);
            int o = edge(f[1] + h, renderTarget.height) + 1;
            float p = shown(k);
            if (m - l > 1 && o - n > 1 && !(p <= 0.004F)) {
                GL11.glScissor(l, n, m - l, o - n);
                shader.setUniform4f("uRect", f[0], f[1], f[2], f[3]);
                shader.setUniform4f("uCell", k % 6 / 6.0F, k / 6 / 4.0F, 0.16666667F, 0.25F);
                shader.setUniform3f(
                        "uC1", lin(want.rgb >> 16), lin(want.rgb >> 8), lin(want.rgb));
                shader.setUniform3f(
                        "uC2", lin(want.rgb2 >> 16), lin(want.rgb2 >> 8), lin(want.rgb2));
                shader.setUniform1f("uPower", want.power);
                shader.setUniform1f("uShown", p);
                shader.setUniform1f("uFull", Math.max(want.seen, want.behind));
                shader.setUniform1f("uWalls", want.behind > 0.0F ? 1.0F : 0.0F);
                shader.setUniform1f("uSeed", ids[k] % 97 * 1.7F);
                shader.setUniform1f("uDist", dists[k]);
                shader.setUniform1i("uKind", want.kind);
                ShaderHelper.drawFullScreenQuad();
            }
        }
    }

    private static float shown(int i) {
        return Math.min(1.0F, (128.0F - dists[i]) / 16.0F) * ShaderFogRenderer.through(dists[i]);
    }

    private static void glow(int i, RenderTarget renderTarget) {
        float f = 1.0F;
        float g = 1.0F;
        float h = -1.0F;
        float j = -1.0F;
        boolean bl = false;

        for (int k = 0; k < i; k++) {
            ChamsHalo.Want want = order[k];
            boolean bl1 = want.kind == 1;
            float l = want.kind == 2 ? 0.0F : want.power * shown(k) * (bl1 ? 0.085F : 0.12F);
            int m = k * 4;

            for (int n = 0; n < 3; n++) {
                float o = lin(want.rgb >> 16 - 8 * n);
                float p = lin(want.rgb2 >> 16 - 8 * n);
                tints[m + n] = (bl1 ? o : o * 0.55F + p * 0.45F) * l;
                tintsB[m + n] = p * l;
            }

            tints[m + 3] = bl1 ? 1.0F : 0.0F;
            tintsB[m + 3] = want.behind > 0.0F ? 1.0F : 0.0F;
            if (l <= 2.0E-4F) {
                for (int v = 0; v < 12; v++) {
                    lamps[k * 12 + v] = 1000000.0F;
                }
            } else {
                bl = true;
                float[] u = fars[k];
                f = Math.min(f, u[0] - u[2]);
                h = Math.max(h, u[0] + u[2]);
                g = Math.min(g, u[1] - u[3]);
                j = Math.max(j, u[1] + u[3]);
            }
        }

        if (bl) {
            int q = edge(f, renderTarget.width);
            int r = edge(g, renderTarget.height);
            int s = edge(h, renderTarget.width) + 1 - q;
            int t = edge(j, renderTarget.height) + 1 - r;
            Shader shader = shaders[3];
            shader.bind();
            shader.setUniform1i("uDepth", 0);
            shader.setUniform1i("uWide", 3);
            shader.setUniform2f("uGrid", 6.0F, 4.0F);
            shader.setUniform1i("uCount", i);
            shader.setUniformMatrix4f("uInvViewProj", m16);
            shader.setUniform1f("uTime", (float) ((System.nanoTime() - START) / 1.0E9 % 3600.0));
            shader.setUniform1f("uReach", 7.0F);
            shader.setUniform4fv("uLamp", lamps);
            shader.setUniform4fv("uTint", tints);
            shader.setUniform4fv("uTintB", tintsB);
            GL11.glScissor(q, r, s, t);
            ShaderHelper.drawFullScreenQuad();
        }
    }

    private static int edge(float f, int i) {
        return Math.max(0, Math.min(i, (int) Math.floor((f * 0.5F + 0.5F) * i)));
    }

    private static boolean frame(Vec3 vec3, float[] f, int i) {
        for (int j = 0; j < 6; j++) {
            int k = j * 15;
            int l = j * 16;
            boxes[l] = (float) (pose[k] - vec3.x);
            boxes[l + 1] = (float) (pose[k + 1] - vec3.y);
            boxes[l + 2] = (float) (pose[k + 2] - vec3.z);
            boxes[l + 3] = 0.0F;

            for (int m = 0; m < 3; m++) {
                for (int n = 0; n < 3; n++) {
                    boxes[l + 4 + m * 4 + n] = pose[k + 3 + m * 3 + n];
                }

                boxes[l + 7 + m * 4] = pose[k + 12 + m];
            }
        }

        float u = boxes[16];
        float v = boxes[17] - 0.15F;
        float w = boxes[18];
        float x = (float) Math.sqrt(u * u + v * v + w * w);
        if (x > 128.0F) {
            return false;
        }

        vp.transform(tmp.set(u, v, w, 1.0F));
        if (tmp.w < -1.2F) {
            return false;
        }

        float y = Math.max(tmp.w, 0.5F);
        float g =
                (float) Math.sqrt(vp.m00() * vp.m00() + vp.m10() * vp.m10() + vp.m20() * vp.m20());
        float h =
                (float) Math.sqrt(vp.m01() * vp.m01() + vp.m11() * vp.m11() + vp.m21() * vp.m21());
        f[0] = tmp.x / y;
        f[1] = tmp.y / y;
        f[2] = 3.0F * g / y;
        f[3] = 3.0F * h / y;
        dists[i] = x;
        float[] o = fars[i];
        int p = i * 12;

        for (int q = 0; q < 3; q++) {
            int r = q < 2 ? q * 16 : 64;

            for (int s = 0; s < 3; s++) {
                lamps[p + q * 4 + s] =
                        q < 2 ? boxes[r + s] : (boxes[64 + s] + boxes[80 + s]) * 0.5F;
            }

            lamps[p + q * 4 + 3] = q == 0 ? 0.26F : 0.37F;
        }

        if (x < 11.2F) {
            o[0] = o[1] = 0.0F;
            o[2] = o[3] = 1.1F;
        } else {
            float z = 8.2F;
            float ba = 1.0F / (float) Math.sqrt(1.0F - z * z / (x * x));
            float bb = Math.max(Math.abs(f[0]) / g, Math.abs(f[1]) / h);
            float t = z / x * ba * ba * (1.0F + bb * bb);
            o[0] = f[0];
            o[1] = f[1];
            o[2] = t * g;
            o[3] = t * h;
        }

        return o[0] - o[2] < 1.0F
                && o[0] + o[2] > -1.0F
                && o[1] - o[3] < 1.0F
                && o[1] + o[3] > -1.0F;
    }

    private static float lin(int i) {
        return (float) Math.pow((i & 0xFF) / 255.0F, 2.2);
    }

    private record Want(
            int rgb, int rgb2, int kind, float power, float seen, float behind, boolean light) {}
}
