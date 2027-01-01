package dev.clarity.script;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import need.clarity.lib.luau.LuaError;
import dev.clarity.render.EnvProbe;
import dev.clarity.render.GLCompat;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.render.RawGlStateCapture;
import dev.clarity.render.StreamProofOverlay;
import dev.clarity.render.compat.GlStateManager;
import dev.clarity.render.sky.SkyShaderRenderer;
import dev.clarity.render.worldfx.CosmeticRender;
import dev.clarity.util.ClResource;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.nanovg.NanoVGGL3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryUtil;

final class Gfx {
    private static final int UNITS = 12;
    private static final List<Gfx.Item> ITEMS = new ArrayList<>();
    private static final List<Gfx.Batch> BATCHES = new ArrayList<>();
    private static final Map<String, String> FILES = new HashMap<>();
    private static final int[] OLD_TEX = new int[12];
    private static final int[] OLD_SAMPLER = new int[12];
    private static final Matrix4f VP = new Matrix4f();
    private static final Matrix4f INV = new Matrix4f();
    private static final float[] M16 = new float[16];
    private static final float[] M9 = new float[9];
    private static final Matrix3f TURN = new Matrix3f();
    private static final long BORN = System.nanoTime();
    private static int saved;
    private static int vao;
    private static int vbo;
    private static int streamVao;
    private static int streamVbo;
    private static int noise;
    private static int blank;
    private static int copyTex;
    private static int copyFbo;
    private static int readFbo;
    private static int copyW;
    private static int copyH;
    private static int workTex;
    private static int workFbo;
    private static Effect plain;
    private static int sprite;
    private static final Map<Integer, Map<String, Integer>> WHERE = new HashMap<>();
    private static boolean live;
    private static final String STEP = "int cl_left = 1500;\nbool cl_step() { return --cl_left > 0; }\n";
    private static final String HELP = "vec3 hsv(float h, float s, float v) { vec3 k = clamp(abs(fract(h + vec3(0.0, 2.0 / 3.0, 1.0 / 3.0)) * 6.0 - 3.0) - 1.0, 0.0, 1.0); return v * mix(vec3(1.0), k, s); }\nmat2 rot(float a) { float c = cos(a), s = sin(a); return mat2(c, s, -s, c); }\n";
    private static final String SCENE = "uniform sampler2D uScene;\nvec3 scene(vec2 uv) { return textureLod(uScene, uv, 0.0).rgb; }\n";
    private static final float[] AHEAD =
            new float[] {
                1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F, 0.0F, 0.0F,
                -1.0F, 0.0F
            };
    private static final int[] PACK = new int[] {3330, 3332, 3331, 3333};

    private Gfx() {}

    static boolean ready() {
        if (!live) {
            try {
                live =
                        RenderSystem.tryGetDevice() != null
                                && RenderSystem.isOnRenderThread()
                                && Minecraft.getInstance().gameRenderer.mainRenderTarget() != null;
            } catch (Throwable throwable) {
                return false;
            }
        }

        return live && RenderSystem.isOnRenderThread();
    }

    static float time() {
        return (float) ((System.nanoTime() - BORN) / 1.0E9 % 10000.0);
    }

    private static String file(String string) {
        return FILES.computeIfAbsent(
                string,
                string1 -> {
                    try {
                        String string2 = String.valueOf(string1);

                        try (InputStream inputStream =
                                ClResource.stream(Gfx.class, "/assets/clarity/shaders/" + string2)) {
                            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
                        }
                    } catch (Exception exception) {
                        throw new LuaError("A shader file of Clarity is missing");
                    }
                });
    }

    private static String tools() {
        String string = file("sky/common.glsl");
        String string1 =
                String.valueOf(
                        string.substring(string.indexOf("const float PI"), string.indexOf("vec3 starTint")));
        return "uniform sampler2D uNoise;\nuniform float uTime;\nuniform vec2 uSize;\n" + string1 + "float luma(vec3 c) { return dot(c, vec3(0.2126, 0.7152, 0.0722)); }\nvec3 hsv(float h, float s, float v) { vec3 k = clamp(abs(fract(h + vec3(0.0, 2.0 / 3.0, 1.0 / 3.0)) * 6.0 - 3.0) - 1.0, 0.0, 1.0); return v * mix(vec3(1.0), k, s); }\nmat2 rot(float a) { float c = cos(a), s = sin(a); return mat2(c, s, -s, c); }\n";
    }

    static String skySource(Glsl.Out out) {
        String string = String.valueOf(out.code());
        return "\nvec3 hsv(float h, float s, float v) { vec3 k = clamp(abs(fract(h + vec3(0.0, 2.0 / 3.0, 1.0 / 3.0)) * 6.0 - 3.0) - 1.0, 0.0, 1.0); return v * mix(vec3(1.0), k, s); }\nmat2 rot(float a) { float c = cos(a), s = sin(a); return mat2(c, s, -s, c); }\nint cl_left = 1500;\nbool cl_step() { return --cl_left > 0; }\n#line 1\n" + string + "\n#line 9000\nvec3 skyColor(vec3 dir, vec3 cdir) { return sky(dir); }\n";
    }

    static void build(Effect effect) {
        try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
            if (effect.kind == Effect.Kind.SKY) {
                try {
                    SkyShaderRenderer.install(effect.key, skySource(effect.code));
                } catch (RuntimeException runtimeException) {
                    throw Glsl.explain(runtimeException.getMessage(), effect.source);
                }

                effect.program = SkyShaderRenderer.programId(effect.key);
            } else {
                String string4 = String.valueOf(effect.code.code());
                String string = "int cl_left = 1500;\nbool cl_step() { return --cl_left > 0; }\n#line 1\n" + string4 + "\n#line 9000\n";
                String string1;
                String string2;
                switch (effect.kind) {
                    case SCREEN:
                        String string5 = String.valueOf(file("script/full.vsh"));
                        string1 = "#version 330 core\n" + string5;
                        String string18 = tools();
                        String string7 = String.valueOf(file("script/screen.fsh").replace("//@CODE", string));
                        String string6 = String.valueOf(string18);
                        string2 = "#version 330 core\n" + string6 + "uniform sampler2D uScene;\nvec3 scene(vec2 uv) { return textureLod(uScene, uv, 0.0).rgb; }\n" + string7;
                        break;
                    case PANEL:
                        String string8 = String.valueOf(file("script/full.vsh"));
                        string1 = "#version 330 core\n" + string8;
                        String string17 = tools();
                        String string10 = String.valueOf(file("script/panel.fsh").replace("//@CODE", string));
                        String string9 = String.valueOf(string17);
                        string2 = "#version 330 core\n" + string9 + string10;
                        break;
                    default:
                        String string19;
                        if (effect.move == null) {
                            string19 = "";
                        } else {
                            String string11 = String.valueOf(effect.move.code());
                            string19 = "int cl_left = 1500;\nbool cl_step() { return --cl_left > 0; }\n#line 1\n" + string11 + "\n#line 9000\n";
                        }

                        String string3 = string19;
                        string19 = effect.move == null ? "" : "#define CL_MOVE\n";
                        String string20 = tools();
                        String string14 = String.valueOf(file("script/model.vsh").replace("//@CODE", string3));
                        String string13 = String.valueOf(string20);
                        String string12 = String.valueOf(string19);
                        string1 = "#version 330 core\n" + string12 + string13 + string14;
                        string19 = tools();
                        String string16 = String.valueOf(file("script/model.fsh").replace("//@CODE", string));
                        String string15 = String.valueOf(string19);
                        string2 = "#version 330 core\n#define CL_SURFACE\n" + string15 + "uniform sampler2D uScene;\nvec3 scene(vec2 uv) { return textureLod(uScene, uv, 0.0).rgb; }\n" + string16;
                }

                effect.program =
                        link(
                                string1,
                                string2,
                                effect.moveSource == null ? "" : effect.moveSource,
                                effect.source);
            }

            if (effect.program == 0) {
                throw new LuaError("The graphics card did not take this shader");
            }

            try {
                test(effect);
            } catch (LuaError luaError) {
                if (effect.kind == Effect.Kind.SKY) {
                    SkyShaderRenderer.drop(effect.key);
                } else {
                    GL20.glDeleteProgram(effect.program);
                }

                forget(effect.program);
                effect.program = 0;
                throw luaError;
            }
        }
    }

    private static int link(String string, String string1, String string2, String string3) {
        int i = compile(35633, string, string2);

        int j;
        try {
            j = compile(35632, string1, string3);
        } catch (LuaError luaError) {
            GL20.glDeleteShader(i);
            throw luaError;
        }

        int k = GL20.glCreateProgram();
        GL20.glAttachShader(k, i);
        GL20.glAttachShader(k, j);
        GL20.glLinkProgram(k);
        GL20.glDetachShader(k, i);
        GL20.glDetachShader(k, j);
        GL20.glDeleteShader(i);
        GL20.glDeleteShader(j);
        if (GL20.glGetProgrami(k, 35714) == 0) {
            String string4 = GL20.glGetProgramInfoLog(k);
            GL20.glDeleteProgram(k);
            throw Glsl.explain(string4, string3);
        } else {
            return k;
        }
    }

    private static int compile(int i, String string, String string1) {
        int j = GL20.glCreateShader(i);
        GLCompat.shaderSource(j, string);
        GL20.glCompileShader(j);
        if (GL20.glGetShaderi(j, 35713) != 0) {
            return j;
        }

        String string2 = GL20.glGetShaderInfoLog(j);
        GL20.glDeleteShader(j);
        throw Glsl.explain(string2, string1);
    }

    private static void test(Effect effect) {
        if (workTex == 0) {
            workTex = GL11.glGenTextures();
            GlStateManager._activeTexture(33984);
            GlStateManager._bindTexture(workTex);
            upload(256, 256, 32856, null);
            workFbo = GL30.glGenFramebuffers();
            GL30.glBindFramebuffer(36160, workFbo);
            GL30.glFramebufferTexture2D(36160, 36064, 3553, workTex, 0);
        }

        save();

        try {
            GL30.glBindFramebuffer(36160, workFbo);
            GL11.glDrawBuffer(36064);
            state(false);
            GL20.glUseProgram(effect.program);
            int i = effect.program;
            Map<String, Integer> map = WHERE.computeIfAbsent(i, integer -> new HashMap<>());
            clash(map, effect.code);
            if (effect.move != null) {
                clash(map, effect.move);
            }

            bindRaw(0, blank());
            bindRaw(1, blank());
            bindRaw(2, blank());
            bindRaw(3, noise());

            for (String string : new String[] {"uTex", "uScene"}) {
                i(i, string, 0);
            }

            i(i, "uDepth", 1);
            i(i, "uEnv", 1);
            i(i, "uNoise", 3);
            f(i, "uTime", 10.0F);
            f(i, "uOpacity", 1.0F);
            f(i, "uGlow", 1.0F);
            f(i, "uAmount", 1.0F);
            f(i, "uLight", 1.0F);
            f(i, "uDay", 1.0F);
            f(i, "uIntensity", 1.0F);
            f(i, "uScale", 1.0F);
            f(i, "uStars", 1.0F);
            f(i, "uBrightness", 1.0F);
            f(i, "uDirSign", 1.0F);
            f(i, "uPixel", 0.002F);
            v3(i, "uTint", 1.0F, 1.0F, 1.0F);
            v3(i, "uSun", 0.3F, 0.9F, 0.3F);
            v3(i, "uFwd", 0.0F, 0.0F, -1.0F);
            v3(i, "uColor1", 0.2F, 0.8F, 0.6F);
            v3(i, "uColor2", 0.4F, 0.3F, 0.9F);
            int o = where(i, "uSize");
            if (o >= 0) {
                GL20.glUniform2f(o, 256.0F, 256.0F);
            }

            m4(i, "uInvViewProj", AHEAD);
            float[] f = new Matrix4f().get(new float[16]);
            m4(i, "uViewProj", f);
            m4(i, "uModel", f);

            for (String string1 : new String[] {"uTurn", "uCelestial"}) {
                o = where(i, string1);
                if (o >= 0) {
                    GL20.glUniformMatrix3fv(
                            o,
                            false,
                            new float[] {1.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 1.0F});
                }
            }

            effect.send(i);
            GL30.glBindVertexArray(triangle());
            if (fastest(16, 2.0) > 60.0) {
                throw new LuaError("The shader is far too slow for this computer");
            }

            RenderTarget renderTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();
            double e =
                    renderTarget.width
                            * renderTarget.height
                            / 65536.0
                            * (effect.kind != Effect.Kind.PANEL
                                            && effect.kind != Effect.Kind.SURFACE
                                    ? 1.0
                                    : 0.15);
            double g = Double.parseDouble(System.getProperty("clarity.script.slow", "60"));
            double d = fastest(64, 1.0);
            if (d <= 60.0) {
                d = fastest(256, Math.max(1.5, g / e));
            } else {
                d *= 16.0;
            }

            if (d > 1.5 && d * e > g) {
                String string2 = String.valueOf(Math.round(d * e));
                throw new LuaError("The shader is too slow. It would take about " + string2 + " ms for every frame on this computer. Use fewer loop steps or less noise");
            }

            if (effect.kind == Effect.Kind.SKY) {
                ByteBuffer byteBuffer = MemoryUtil.memAlloc(8192);

                try {
                    int j = GL11.glGetInteger(35053);
                    int[] k = new int[PACK.length];

                    for (int l = 0; l < PACK.length; l++) {
                        k[l] = GL11.glGetInteger(PACK[l]);
                        GL11.glPixelStorei(PACK[l], PACK[l] == 3333 ? 1 : 0);
                    }

                    GL15.glBindBuffer(35051, 0);
                    GL11.glReadPixels(0, 128, 256, 8, 6408, 5121, byteBuffer);
                    GL15.glBindBuffer(35051, j);

                    for (int p = 0; p < PACK.length; p++) {
                        GL11.glPixelStorei(PACK[p], k[p]);
                    }

                    long[] q = new long[3];

                    for (int m = 0; m < 2048; m++) {
                        for (int n = 0; n < 3; n++) {
                            q[n] += byteBuffer.get(m * 4 + n) & 0xFF;
                        }
                    }

                    for (int r = 0; r < 3; r++) {
                        effect.horizon[r] = (float) q[r] / 2048.0F / 255.0F;
                    }
                } finally {
                    MemoryUtil.memFree(byteBuffer);
                }
            }
        } finally {
            restore();
        }
    }

    private static double fastest(int i, double d) {
        GlStateManager._viewport(0, 0, i, i);
        double e = Double.MAX_VALUE;
        double f = 0.0;

        for (int j = 0; j < 8 && e > d && (j < 3 || f < 900.0); j++) {
            GL11.glFinish();
            long l = System.nanoTime();
            GL11.glDrawArrays(4, 0, 3);
            GL11.glFinish();
            double g = (System.nanoTime() - l) / 1000000.0;
            e = Math.min(e, g);
            f += g;
        }

        return e;
    }

    private static int where(int i, String string) {
        return WHERE.computeIfAbsent(i, integer -> new HashMap<>())
                .computeIfAbsent(string, string1 -> GL20.glGetUniformLocation(i, string1));
    }

    private static void i(int i, String string, int j) {
        int k = where(i, string);
        if (k >= 0) {
            GL20.glUniform1i(k, j);
        }
    }

    private static void f(int i, String string, float f) {
        int j = where(i, string);
        if (j >= 0) {
            GL20.glUniform1f(j, f);
        }
    }

    private static void v3(int i, String string, float f, float g, float h) {
        int j = where(i, string);
        if (j >= 0) {
            GL20.glUniform3f(j, f, g, h);
        }
    }

    private static void m4(int i, String string, float[] f) {
        int j = where(i, string);
        if (j >= 0) {
            GL20.glUniformMatrix4fv(j, false, f);
        }
    }

    private static void clash(Map<String, Integer> map, Glsl.Out out) {
        for (Glsl.Uniform uniform : out.uniforms().values()) {
            String string =
                    switch (uniform.name()) {
                        case "uTex", "uScene", "uDepth", "uEnv", "uNoise" ->
                                "sampler2D";
                        case "uTint", "uSun", "uFwd", "uColor1", "uColor2" ->
                                "vec3";
                        case "uSize" ->
                                "vec2";
                        case "uInvViewProj", "uViewProj", "uModel" ->
                                "mat4";
                        case "uTurn", "uCelestial" ->
                                "mat3";
                        default -> "float";
                    };
            if (!string.equals(uniform.type())) {
                map.put(uniform.name(), -1);
            }
        }
    }

    static void forget(int i) {
        WHERE.remove(i);
    }

    private static void state(boolean bl) {
        GlStateManager._disableScissorTest();
        GlStateManager._disableCull();
        GlStateManager._disableDepthTest();
        GlStateManager._depthMask(false);
        GL11.glDisable(2960);
        GL11.glColorMask(true, true, true, true);
        if (!bl) {
            GlStateManager._disableBlend();
        } else {
            GlStateManager._enableBlend();
            GlStateManager._blendFuncSeparate(1, 771, 1, 771);
            GL14.glBlendEquation(32774);
        }
    }

    private static void save() {
        saved++;
        if (saved == 1) {
            Arrays.fill(OLD_TEX, -1);
        }
    }

    private static void hold(int i) {
        GlStateManager._activeTexture(33984 + i);
        if (OLD_TEX[i] < 0) {
            OLD_TEX[i] = GL11.glGetInteger(32873);
            OLD_SAMPLER[i] = GL11.glGetInteger(35097);
        }
    }

    private static void restore() {
        if (--saved <= 0) {
            saved = 0;

            for (int i = 11; i >= 0; i--) {
                if (OLD_TEX[i] >= 0) {
                    GlStateManager._activeTexture(33984 + i);
                    GlStateManager._bindTexture(OLD_TEX[i]);
                    GL33.glBindSampler(i, OLD_SAMPLER[i]);
                    OLD_TEX[i] = -1;
                }
            }

            GlStateManager._activeTexture(33984);
        }
    }

    private static void bindRaw(int i, int j) {
        hold(i);
        GlStateManager._bindTexture(j);
        GL33.glBindSampler(i, 0);
    }

    static void bind(int i, Picture picture) {
        if (saved == 0) {
            save();
        }

        int j = texture(picture);
        bindRaw(i, j);
    }

    static void unbind() {
        if (saved > 0) {
            restore();
        }

        GlStateManager._activeTexture(33984);
    }

    private static void upload(int i, int j, int k, ByteBuffer byteBuffer) {
        int l = GL11.glGetInteger(35055);
        int m = GL11.glGetInteger(3314);
        int n = GL11.glGetInteger(3316);
        int o = GL11.glGetInteger(3315);
        int p = GL11.glGetInteger(3317);
        GL15.glBindBuffer(35052, 0);
        GL11.glPixelStorei(3314, 0);
        GL11.glPixelStorei(3316, 0);
        GL11.glPixelStorei(3315, 0);
        GL11.glPixelStorei(3317, 1);
        if (byteBuffer == null) {
            GL11.glTexParameteri(3553, 33085, 0);
        }

        GL11.glTexParameteri(3553, 10241, 9729);
        GL11.glTexParameteri(3553, 10240, 9729);
        GL11.glTexParameteri(3553, 10242, 33071);
        GL11.glTexParameteri(3553, 10243, 33071);
        GL11.glTexImage2D(3553, 0, k, i, j, 0, 6408, 5121, byteBuffer);
        GL11.glPixelStorei(3314, m);
        GL11.glPixelStorei(3316, n);
        GL11.glPixelStorei(3315, o);
        GL11.glPixelStorei(3317, p);
        GL15.glBindBuffer(35052, l);
    }

    static int texture(Picture picture) {
        if (picture.closed) {
            return blank();
        }

        if (!picture.dirty && picture.tex != 0) {
            return picture.tex;
        }

        ByteBuffer byteBuffer = MemoryUtil.memAlloc(picture.px.length * 4);

        try {
            long l = 0L;
            long m = 0L;
            long n = 0L;
            long o = 0L;

            for (int i : picture.px) {
                if (i >>> 24 != 0) {
                    l += i >> 16 & 0xFF;
                    m += i >> 8 & 0xFF;
                    n += i & 0xFF;
                    o++;
                }
            }

            int k = o == 0L ? 0 : (int) (l / o) << 16 | (int) (m / o) << 8 | (int) (n / o);

            for (int j : picture.px) {
                if (j >>> 24 == 0) {
                    j = k;
                }

                byteBuffer
                        .put((byte) (j >> 16))
                        .put((byte) (j >> 8))
                        .put((byte) j)
                        .put((byte) (j >>> 24));
            }

            byteBuffer.flip();
            hold(0);
            boolean bl = picture.tex == 0;
            if (bl) {
                picture.tex = GL11.glGenTextures();
            }

            GlStateManager._bindTexture(picture.tex);
            upload(picture.w, picture.h, 32856, byteBuffer);
            GL30.glGenerateMipmap(3553);
            GL11.glTexParameteri(3553, 10241, picture.smooth ? 9987 : 9986);
            GL11.glTexParameteri(3553, 10240, picture.smooth ? 9729 : 9728);
            GL11.glTexParameteri(3553, 10242, 10497);
            GL11.glTexParameteri(3553, 10243, 10497);
            picture.dirty = false;
        } finally {
            MemoryUtil.memFree(byteBuffer);
        }

        return picture.tex;
    }

    private static int blank() {
        if (blank != 0) {
            return blank;
        }

        ByteBuffer byteBuffer = MemoryUtil.memAlloc(4).put(new byte[] {-1, -1, -1, -1}).flip();

        try {
            hold(0);
            blank = GL11.glGenTextures();
            GlStateManager._bindTexture(blank);
            upload(1, 1, 32856, byteBuffer);
        } finally {
            MemoryUtil.memFree(byteBuffer);
        }

        return blank;
    }

    private static int noise() {
        if (noise == 0) {
            hold(0);
            noise = SkyShaderRenderer.sharedNoise();
        }

        return noise;
    }

    private static int triangle() {
        if (vao != 0) {
            return vao;
        }

        vao = GL30.glGenVertexArrays();
        vbo = GL15.glGenBuffers();
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(34962, vbo);
        GL15.glBufferData(
                34962,
                new float[] {-1.0F, -1.0F, 0.0F, 3.0F, -1.0F, 0.0F, -1.0F, 3.0F, 0.0F},
                35044);
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 3, 5126, false, 12, 0L);
        return vao;
    }

    private static void send(Model model) {
        ByteBuffer byteBuffer = MemoryUtil.memAlloc(model.count * 40);
        byte[] b = model.shade;

        try {
            for (int i = 0; i < model.count; i++) {
                for (int j = 0; j < 8; j++) {
                    byteBuffer.putFloat(model.v[i * 8 + j]);
                }

                byteBuffer.putInt(model.m[i * 2]);
                int m = model.m[i * 2 + 1];
                byteBuffer.putInt(
                        b != null && i < b.length ? m & 16777215 | (b[i] & 255) << 24 : m);
            }

            byteBuffer.flip();
            if (model.vao == 0) {
                model.vao = GL30.glGenVertexArrays();
                model.vbo = GL15.glGenBuffers();
            }

            GL30.glBindVertexArray(model.vao);
            GL15.glBindBuffer(34962, model.vbo);
            GL15.glBufferData(34962, byteBuffer, model.sent == 0 ? 35044 : 35048);
            int[] l = new int[] {3, 2, 3};
            long n = 0L;

            for (int k = 0; k < 3; k++) {
                GL20.glEnableVertexAttribArray(k);
                GL20.glVertexAttribPointer(k, l[k], 5126, false, 40, n);
                n += l[k] * 4L;
            }

            for (int o = 3; o < 5; o++) {
                GL20.glEnableVertexAttribArray(o);
                GL20.glVertexAttribPointer(o, 4, 5121, true, 40, n);
                n += 4L;
            }

            model.sent = model.count;
            model.dirty = false;
        } finally {
            MemoryUtil.memFree(byteBuffer);
        }
    }

    static void add(Gfx.Item item) {
        if (ITEMS.size() < 4000 && item.model.count > 0 && !item.model.closed) {
            item.model.shadeLater();
            ITEMS.add(item);
        }
    }

    static Gfx.Batch batch(Picture picture, int i, boolean bl, boolean bl1) {
        for (int j = BATCHES.size() - 1; j >= 0 && j >= BATCHES.size() - 8; j--) {
            Gfx.Batch batch = (Gfx.Batch) BATCHES.get(j);
            if (batch.image == picture
                    && batch.shape == i
                    && batch.add == bl
                    && batch.through == bl1) {
                return batch;
            }
        }

        if (BATCHES.size() > 500) {
            throw new LuaError("Too many different sprites in one frame");
        }

        Gfx.Batch batch1 = new Gfx.Batch(picture, i, bl, bl1);
        BATCHES.add(batch1);
        return batch1;
    }

    static void drop() {
        ITEMS.clear();
        BATCHES.clear();
    }

    private static int program(Effect effect) {
        if (effect != null && effect.ready()) {
            return effect.program;
        }

        if (plain != null) {
            return plain.program;
        }

        plain = new Effect(null, Effect.Kind.SURFACE, "void surface(inout Surface s) {}", null);
        Effect effect1 = plain;
        String string4 = tools();
        String string1 = String.valueOf(file("script/model.vsh"));
        String string = String.valueOf(string4);
        string4 = "#version 330 core\n" + string + string1;
        String string5 = tools();
        String string3 = String.valueOf(file("script/model.fsh"));
        String string2 = String.valueOf(string5);
        effect1.program = link(string4, "#version 330 core\n" + string2 + "uniform sampler2D uScene;\nvec3 scene(vec2 uv) { return textureLod(uScene, uv, 0.0).rgb; }\n" + string3, "", "");
        return plain.program;
    }

    private static boolean copyScene(RenderTarget renderTarget) {
        int i = RawFramebufferUtil.getColorTextureId(renderTarget);
        if (i == 0) {
            return false;
        }

        if (readFbo == 0) {
            readFbo = GL30.glGenFramebuffers();
        }

        if (copyW != renderTarget.width || copyH != renderTarget.height) {
            if (copyTex == 0) {
                copyTex = GL11.glGenTextures();
                copyFbo = GL30.glGenFramebuffers();
            }

            hold(0);
            GlStateManager._bindTexture(copyTex);
            upload(renderTarget.width, renderTarget.height, 32856, null);
            GL30.glBindFramebuffer(36160, copyFbo);
            GL30.glFramebufferTexture2D(36160, 36064, 3553, copyTex, 0);
            if (GL30.glCheckFramebufferStatus(36160) != 36053) {
                return false;
            }

            copyW = renderTarget.width;
            copyH = renderTarget.height;
        }

        GL30.glBindFramebuffer(36160, readFbo);
        GL30.glFramebufferTexture2D(36160, 36064, 3553, i, 0);
        if (GL30.glCheckFramebufferStatus(36160) != 36053) {
            return false;
        }

        GlStateManager._disableScissorTest();
        GL30.glBindFramebuffer(36008, readFbo);
        GL11.glReadBuffer(36064);
        GL30.glBindFramebuffer(36009, copyFbo);
        GL11.glDrawBuffer(36064);
        GL30.glBlitFramebuffer(
                0,
                0,
                renderTarget.width,
                renderTarget.height,
                0,
                0,
                renderTarget.width,
                renderTarget.height,
                16384,
                9728);
        return true;
    }

    static void flush() {
        if (!ITEMS.isEmpty() || !BATCHES.isEmpty()) {
            RenderTarget renderTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();
            if (renderTarget != null && SkyShaderRenderer.levelViewProjection(VP)) {
                try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                    save();

                    try {
                        boolean bl = false;

                        for (Gfx.Item item : (Iterable<Gfx.Item>) ITEMS) {
                            if (item.effect != null && item.effect.usesScene()) {
                                bl = copyScene(renderTarget);
                                break;
                            }
                        }

                        for (Gfx.Item item1 : (Iterable<Gfx.Item>) ITEMS) {
                            if (item1.model.dirty) {
                                send(item1.model);
                            }

                            for (Model.Group group : item1.model.groups) {
                                if (group.image != null) {
                                    texture(group.image);
                                }
                            }

                            if (item1.effect != null) {
                                item1.effect.ready();
                            }
                        }

                        program(null);
                        if (!StreamProofOverlay.bindWorldLayer(renderTarget)
                                && !RawFramebufferUtil.bindDirect(renderTarget)) {
                            return;
                        }

                        state(true);
                        GlStateManager._enableDepthTest();
                        GlStateManager._depthFunc(518);
                        GL11.glEnable(2929);
                        if (!ITEMS.isEmpty()) {
                            EnvProbe.ensure();
                            EnvProbe.touch();
                            models(renderTarget, bl, false);
                            models(renderTarget, bl, true);
                        }

                        GL11.glDepthRange(0.0, 1.0);
                        if (!BATCHES.isEmpty()) {
                            sprites();
                        }
                    } finally {
                        GL11.glDepthRange(0.0, 1.0);
                        restore();
                    }
                } finally {
                    drop();
                }
            } else {
                drop();
            }
        }
    }

    private static void models(RenderTarget renderTarget, boolean bl, boolean bl1) {
        GlStateManager._depthMask(!bl1);
        int i = EnvProbe.texture();
        int j = 0;
        float[] f = CosmeticRender.sun();
        float g = CosmeticRender.day();

        for (Gfx.Item item : (Iterable<Gfx.Item>) ITEMS) {
            boolean bl2 =
                    item.opacity < 0.995F
                            || item.effect != null && item.effect.source.contains("alpha");
            boolean bl3 = false;

            for (Model.Group group : item.model.groups) {
                bl3 |= (group.clear || bl2) == bl1;
            }

            if (bl3 && item.model.vao != 0) {
                int n = program(item.effect);
                Effect effect =
                        item.effect != null && item.effect.program == n ? item.effect : null;
                if (j != n) {
                    j = n;
                    GL20.glUseProgram(n);
                    bindRaw(1, i != 0 ? i : blank());
                    GL33.glBindSampler(1, i != 0 ? EnvProbe.sampler() : 0);
                    bindRaw(2, bl ? copyTex : blank());
                    bindRaw(3, noise());
                    i(n, "uTex", 0);
                    i(n, "uEnv", 1);
                    i(n, "uScene", 2);
                    i(n, "uNoise", 3);
                    f(n, "uEnvOn", i != 0 ? 1.0F : 0.0F);
                    f(n, "uTime", time());
                    f(n, "uDay", g);
                    v3(n, "uSun", f[0], f[1], f[2]);
                    float[] h = new float[3];
                    float[] k = new float[3];
                    float[] l = new float[3];
                    SkyShaderRenderer.cameraAxes(h, k, l);
                    v3(n, "uFwd", l[0], l[1], l[2]);
                    m4(n, "uViewProj", VP.get(M16));
                    int m = where(n, "uSize");
                    if (m >= 0) {
                        GL20.glUniform2f(m, renderTarget.width, renderTarget.height);
                    }

                    if (effect != null) {
                        effect.begin();
                    }
                }

                if (effect != null) {
                    effect.send(n);
                }

                m4(n, "uModel", item.at.get(M16));
                int o = where(n, "uTurn");
                if (o >= 0) {
                    GL20.glUniformMatrix3fv(o, false, item.at.normal(TURN).get(M9));
                }

                f(n, "uLight", item.light);
                f(n, "uFull", item.full ? 1.0F : 0.0F);
                f(n, "uOpacity", item.opacity);
                f(n, "uGlow", item.glow);
                v3(n, "uTint", item.tint[0], item.tint[1], item.tint[2]);
                GL11.glDepthRange(item.through ? 0.99 : 0.0, 1.0);
                GL30.glBindVertexArray(item.model.vao);
                if (bl1) {
                    GL11.glColorMask(false, false, false, false);
                    GlStateManager._depthMask(true);
                    groups(item, n, bl2, true, 0.1F);
                    GL11.glColorMask(true, true, true, true);
                    GlStateManager._depthMask(false);
                }

                groups(item, n, bl2, bl1, bl1 ? 0.004F : 0.5F);
                if (effect != null) {
                    effect.end();
                }
            }
        }
    }

    private static void groups(Gfx.Item item, int i, boolean bl, boolean bl1, float f) {
        f(i, "uCut", f);

        for (Model.Group group : item.model.groups) {
            if ((group.clear || bl) == bl1 && group.to <= item.model.sent) {
                bindRaw(0, group.image != null && group.image.tex != 0 ? group.image.tex : blank());
                f(i, "uTexOn", group.image == null ? 0.0F : 1.0F);
                GL11.glDrawArrays(4, group.from, group.to - group.from);
            }
        }
    }

    private static void sprites() {
        if (sprite == 0) {
            String string = String.valueOf(file("script/sprite.vsh"));
            String string2 = "#version 330 core\n" + string;
            String string1 = String.valueOf(file("script/sprite.fsh"));
            sprite = link(string2, "#version 330 core\n" + string1, "", "");
        }

        int i = 0;

        for (Gfx.Batch batch : (Iterable<Gfx.Batch>) BATCHES) {
            i += batch.n;
            if (batch.image != null) {
                texture(batch.image);
            }
        }

        if (i != 0) {
            if (streamVao == 0) {
                streamVao = GL30.glGenVertexArrays();
                streamVbo = GL15.glGenBuffers();
                GL30.glBindVertexArray(streamVao);
                GL15.glBindBuffer(34962, streamVbo);
                GL20.glEnableVertexAttribArray(0);
                GL20.glVertexAttribPointer(0, 3, 5126, false, 36, 0L);
                GL20.glEnableVertexAttribArray(1);
                GL20.glVertexAttribPointer(1, 2, 5126, false, 36, 12L);
                GL20.glEnableVertexAttribArray(2);
                GL20.glVertexAttribPointer(2, 4, 5126, false, 36, 20L);
            }

            GL30.glBindVertexArray(streamVao);
            GL15.glBindBuffer(34962, streamVbo);
            FloatBuffer floatBuffer = MemoryUtil.memAllocFloat(i);

            try {
                for (Gfx.Batch batch1 : (Iterable<Gfx.Batch>) BATCHES) {
                    floatBuffer.put(batch1.v, 0, batch1.n);
                }

                floatBuffer.flip();
                GL15.glBufferData(34962, floatBuffer, 35040);
            } finally {
                MemoryUtil.memFree(floatBuffer);
            }

            GlStateManager._depthMask(false);
            GL20.glUseProgram(sprite);
            m4(sprite, "uViewProj", VP.get(M16));
            i(sprite, "uTex", 0);
            int k = 0;

            for (Gfx.Batch batch2 : (Iterable<Gfx.Batch>) BATCHES) {
                int j = batch2.n / 9;
                if (j != 0) {
                    if (batch2.through) {
                        GlStateManager._disableDepthTest();
                    } else {
                        GlStateManager._enableDepthTest();
                    }

                    bindRaw(
                            0,
                            batch2.image != null && batch2.image.tex != 0
                                    ? batch2.image.tex
                                    : blank());
                    i(sprite, "uShape", batch2.shape);
                    f(sprite, "uAdd", batch2.add ? 1.0F : 0.0F);
                    GL11.glDrawArrays(4, k, j);
                    k += j;
                }
            }
        }
    }

    static void screen(List<Effect> list, List<Float> list1) {
        RenderTarget renderTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        if (renderTarget != null && renderTarget.width > 0 && ready()) {
            try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                save();

                try {
                    boolean bl = SkyShaderRenderer.classicViewProjection(VP);
                    if (bl) {
                        VP.invert(INV);
                    }

                    for (int i = 0; i < list.size(); i++) {
                        Effect effect = (Effect) list.get(i);
                        if (effect.ready() && copyScene(renderTarget)) {
                            GL30.glBindFramebuffer(36160, readFbo);
                            GL11.glDrawBuffer(36064);
                            GlStateManager._viewport(0, 0, renderTarget.width, renderTarget.height);
                            state(false);
                            int j = effect.program;
                            int k = RawFramebufferUtil.getDepthTextureId(renderTarget);
                            GL20.glUseProgram(j);
                            bindRaw(0, copyTex);
                            bindRaw(1, k != 0 ? k : blank());
                            bindRaw(3, noise());
                            i(j, "uScene", 0);
                            i(j, "uDepth", 1);
                            i(j, "uNoise", 3);
                            f(j, "uTime", time());
                            f(j, "uAmount", (Float) list1.get(i));
                            int l = where(j, "uSize");
                            if (l >= 0) {
                                GL20.glUniform2f(l, renderTarget.width, renderTarget.height);
                            }

                            Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                            v3(j, "uCamera", (float) vec3.x, (float) vec3.y, (float) vec3.z);
                            m4(j, "uInvViewProj", INV.get(M16));
                            effect.begin();
                            effect.send(j);
                            GL30.glBindVertexArray(triangle());
                            GL11.glDrawArrays(4, 0, 3);
                            effect.end();
                        }
                    }
                } finally {
                    restore();
                }
            }
        }
    }

    static int panel(long l, Effect effect, Gfx.Pane pane, float f, float g, float h) {
        if (!effect.ready()) {
            return 0;
        }

        int i = Math.max(1, Math.min(2048, Math.round(f * h)));
        int j = Math.max(1, Math.min(2048, Math.round(g * h)));

        try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
            save();

            try {
                if (pane.w != i || pane.h != j) {
                    if (pane.tex == 0) {
                        pane.tex = GL11.glGenTextures();
                        pane.fbo = GL30.glGenFramebuffers();
                    }

                    hold(0);
                    GlStateManager._bindTexture(pane.tex);
                    upload(i, j, 32856, null);
                    GL30.glBindFramebuffer(36160, pane.fbo);
                    GL30.glFramebufferTexture2D(36160, 36064, 3553, pane.tex, 0);
                    pane.w = i;
                    pane.h = j;
                    unhook(l, pane);
                }

                GL30.glBindFramebuffer(36160, pane.fbo);
                GL11.glDrawBuffer(36064);
                state(false);
                GlStateManager._viewport(0, 0, i, j);
                int k = effect.program;
                GL20.glUseProgram(k);
                bindRaw(3, noise());
                i(k, "uNoise", 3);
                f(k, "uTime", time());
                f(k, "uPixel", 1.0F / h);
                int m = where(k, "uSize");
                if (m >= 0) {
                    GL20.glUniform2f(m, f, g);
                }

                effect.begin();
                effect.send(k);
                GL30.glBindVertexArray(triangle());
                GL11.glDrawArrays(4, 0, 3);
                effect.end();
            } finally {
                restore();
            }
        }

        if (pane.nvg == 0 || pane.owner != l) {
            pane.nvg = NanoVGGL3.nvglCreateImageFromHandle(l, pane.tex, i, j, 65560);
            pane.owner = l;
        }

        return pane.nvg;
    }

    private static void unhook(long l, Gfx.Pane pane) {
        if (pane.nvg != 0 && pane.owner == l) {
            NanoVG.nvgDeleteImage(l, pane.nvg);
        }

        pane.nvg = 0;
    }

    static int hud(long l, Picture picture) {
        if (ready() && !picture.closed) {
            boolean bl = picture.dirty || picture.tex == 0;
            if (bl) {
                try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                    save();

                    try {
                        texture(picture);
                    } finally {
                        restore();
                    }
                }
            }

            if (picture.nvg == 0 || picture.nvgOwner != l) {
                picture.nvg =
                        NanoVGGL3.nvglCreateImageFromHandle(
                                l,
                                picture.tex,
                                picture.w,
                                picture.h,
                                65536 | (picture.smooth ? 0 : 32));
                picture.nvgOwner = l;
            }

            return picture.nvg;
        } else {
            return 0;
        }
    }

    static void free(Gfx.Pane pane) {
        if (ready()) {
            if (pane.nvg != 0 && pane.owner == LibDraw.lastVg) {
                NanoVG.nvgDeleteImage(pane.owner, pane.nvg);
            }

            if (pane.tex != 0) {
                GL11.glDeleteTextures(pane.tex);
            }

            if (pane.fbo != 0) {
                GL30.glDeleteFramebuffers(pane.fbo);
            }

            pane.nvg = pane.tex = pane.fbo = pane.w = 0;
        }
    }

    static void free(Picture picture) {
        picture.closed = true;
        if (ready()) {
            if (picture.nvg != 0 && picture.nvgOwner == LibDraw.lastVg) {
                NanoVG.nvgDeleteImage(picture.nvgOwner, picture.nvg);
            }

            if (picture.tex != 0) {
                GL11.glDeleteTextures(picture.tex);
            }

            picture.nvg = picture.tex = 0;
        }
    }

    static void free(Model model) {
        model.closed = true;
        if (ready()) {
            if (model.vao != 0) {
                GL30.glDeleteVertexArrays(model.vao);
            }

            if (model.vbo != 0) {
                GL15.glDeleteBuffers(model.vbo);
            }
        }

        model.vao = model.vbo = 0;
        model.v = new float[0];
        model.m = new int[0];
    }

    static final class Batch {
        final Picture image;
        final int shape;
        final boolean add;
        final boolean through;
        float[] v = new float[576];
        int n;

        Batch(Picture picture, int i, boolean bl, boolean bl1) {
            this.image = picture;
            this.shape = i;
            this.add = bl;
            this.through = bl1;
        }

        void put(float f, float g, float h, float i, float j, float k, float l, float m, float n) {
            if (this.n + 9 > this.v.length) {
                this.v = Arrays.copyOf(this.v, this.v.length * 2);
            }

            this.v[this.n++] = f;
            this.v[this.n++] = g;
            this.v[this.n++] = h;
            this.v[this.n++] = i;
            this.v[this.n++] = j;
            this.v[this.n++] = k;
            this.v[this.n++] = l;
            this.v[this.n++] = m;
            this.v[this.n++] = n;
        }
    }

    static final class Item {
        Model model;
        Effect effect;
        final Matrix4f at = new Matrix4f();
        float opacity = 1.0F;
        float glow = 1.0F;
        float light = 1.0F;
        float[] tint = new float[] {1.0F, 1.0F, 1.0F};
        boolean full;
        boolean through;
    }

    static final class Pane {
        int tex;
        int fbo;
        int w;
        int h;
        int nvg;
        long owner;
        int frame;
    }
}
