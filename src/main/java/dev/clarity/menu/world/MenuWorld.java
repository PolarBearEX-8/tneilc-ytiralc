package dev.clarity.menu.world;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import dev.clarity.Clarity;
import dev.clarity.clickgui.Canvas;
import dev.clarity.menu.AltSwitcher;
import dev.clarity.modules.visual.MainMenu;
import dev.clarity.render.GLCompat;
import dev.clarity.util.ClResource;
import org.lwjgl.opengl.ARBParallelShaderCompile;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GLCapabilities;
import org.lwjgl.opengl.KHRParallelShaderCompile;

public final class MenuWorld {
    static final int VX = 192;
    static final int VY = 64;
    static final int VZ = 192;
    public static volatile MenuWorld.View view = MenuWorld.View.MAIN;
    private static final float[][] TIMES =
            new float[][] {
                {5.0F, 330.0F, 0.8F},
                {52.0F, 230.0F, 0.45F},
                {19.0F, 168.0F, 0.62F},
                {-7.0F, 200.0F, 0.95F},
                {-38.0F, 200.0F, 1.45F}
            };
    private static final float[][] WEATHERS =
            new float[][] {
                {0.0F, 0.0F, 0.03F, 0.05F, 0.0F, 0.0F},
                {1.0F, 0.0F, 0.12F, 1.0F, 0.0F, 0.0F},
                {1.0F, 0.0F, 0.14F, 1.0F, 0.0F, 1.0F},
                {0.0F, 1.0F, 0.1F, 0.75F, 1.0F, 0.0F},
                {0.0F, 0.0F, 1.0F, 0.45F, 0.0F, 0.0F}
            };
    private static final int[][] PRESETS =
            new int[][] {{4, 1}, {2, 0}, {1, 0}, {3, 3}, {0, 4}, {4, 0}};
    private static boolean failed = false;
    private static int fbo;
    private static int vao;
    private static int vbo;
    private static int pHeight;
    private static int pGen;
    private static int pPost;
    private static int pLight;
    private static int pTex;
    private static int pScene;
    private static int pBloom;
    private static int pComp;
    private static final Map<Integer, HashMap<String, Integer>> LOC = new HashMap<>();
    private static int texHeight;
    private static int texGen;
    private static int texBlocks;
    private static int texLightA;
    private static int texLightB;
    private static int texLight;
    private static int c0;
    private static int c1;
    private static int bA;
    private static int bA2;
    private static int bB;
    private static int bB2;
    private static int tw;
    private static int th;
    private static int stage = 0;
    private static int slice = 0;
    private static int iter = 0;
    private static float builtSnow = -1.0F;
    private static final int LIGHT_ITERS = 14;
    private static double time = 6.0;
    private static double camTime = 0.0;
    private static long lastSceneNs = 0L;
    private static boolean haveFrame = false;
    private static float flash = 0.0F;
    private static float nextFlash = 6.0F;
    private static float camFade = 0.0F;
    public static final MenuWorld.Cam cam = new MenuWorld.Cam();
    private static final float[] curEye = new float[3];
    private static final float[] curTgt = new float[3];
    private static float curFov = 50.0F;
    private static boolean camInit = false;
    private static float mouseX = -1.0F;
    private static float mouseY = -1.0F;
    private static boolean mouseAllowed = false;
    private static final String[][] PROGRAMS =
            new String[][] {
                {"world_common.glsl", "world_layout.glsl", "world_height.fsh"},
                {"world_common.glsl", "world_layout.glsl", "world_gen.fsh"},
                {"world_common.glsl", "world_layout.glsl", "world_post.fsh"},
                {"world_common.glsl", "world_light.fsh"},
                {"world_common.glsl", "world_tex.fsh"},
                {"world_common.glsl", "world_scene.fsh"},
                {"world_common.glsl", "world_bloom.fsh"},
                {"world_common.glsl", "world_comp.fsh"}
            };
    private static final int[] progs = new int[PROGRAMS.length];
    private static int progStarted = 0;
    private static Boolean parallel;
    private static final int COMPLETION_STATUS = 37297;

    private MenuWorld() {}

    public static boolean failed() {
        return failed;
    }

    public static boolean ready() {
        return stage >= 4 && !failed;
    }

    private static void desiredCamera(double d, float[] f, float[] g, float[] h) {
        if (view == MenuWorld.View.ALTS) {
            set(f, 94.0F, 28.6F, 115.5F);
            set(g, 94.7F, 25.0F, 102.0F);
            h[0] = 50.0F;
        } else {
            switch (MainMenu.cameraMode()) {
                case "Orbit":
                    double k = d * 0.026;
                    set(
                            f,
                            96.0F + (float) Math.cos(k) * 30.0F,
                            38.0F,
                            96.0F + (float) Math.sin(k) * 30.0F);
                    set(g, 96.0F, 25.0F, 96.0F);
                    h[0] = 55.0F;
                    break;
                case "Flyover":
                    double j = Math.sin(d * 0.03);
                    float i = 96.0F + (float) j * 34.0F;
                    set(f, i, 30.5F, 97.0F + (float) Math.sin(d * 0.05) * 1.5F);
                    set(g, i + (float) Math.cos(d * 0.03) * 14.0F, 26.0F, 92.5F);
                    h[0] = 60.0F;
                    break;
                case "Static":
                    set(f, 93.9F, 26.9F, 116.5F);
                    set(g, 93.6F, 25.6F, 101.5F);
                    h[0] = 52.0F;
                    break;
                default:
                    double e = Math.sin(d * 0.045) * 0.22;
                    set(
                            f,
                            93.9F + (float) Math.sin(e) * 12.5F,
                            26.9F + (float) Math.sin(d * 0.07) * 0.4F,
                            104.0F + (float) Math.cos(e) * 12.5F);
                    set(g, 93.6F, 25.6F, 101.5F);
                    h[0] = 52.0F;
            }
        }
    }

    private static void set(float[] f, float g, float h, float i) {
        f[0] = g;
        f[1] = h;
        f[2] = i;
    }

    private static float[] norm(float[] f) {
        float g = (float) Math.sqrt(f[0] * f[0] + f[1] * f[1] + f[2] * f[2]);
        return new float[] {f[0] / g, f[1] / g, f[2] / g};
    }

    private static float[] cross(float[] f, float[] g) {
        return new float[] {
            f[1] * g[2] - f[2] * g[1], f[2] * g[0] - f[0] * g[2], f[0] * g[1] - f[1] * g[0]
        };
    }

    private static int[] timeWeather() {
        int i = Math.max(0, Math.min(PRESETS.length - 1, MainMenu.scene() - 1));
        int j = PRESETS[i][0];
        int k = PRESETS[i][1];
        int l = MainMenu.timeOverride();
        int m = MainMenu.weatherOverride();
        if (l >= 0) {
            j = l;
        }

        if (m >= 0) {
            k = m;
        }

        return new int[] {j, k};
    }

    private static int quality() {
        return MainMenu.worldQuality();
    }

    private static float renderScale() {
        float f = MainMenu.worldScale();
        if (f > 0.0F) {
            return f;
        }

        return switch (quality()) {
            case 1 -> 0.6F;
            case 2 -> 0.75F;
            case 3 -> 1.0F;
            default -> 0.5F;
        };
    }

    public static void mouse(float f, float g, boolean bl) {
        mouseX = f;
        mouseY = g;
        mouseAllowed = bl;
    }

    public static boolean renderScene(int i, int j, float f, float g, float h, int k) {
        if (failed) {
            return false;
        }

        try {
            if (!init()) {
                return false;
            }

            int[] l = timeWeather();
            float[] m = WEATHERS[l[1]];
            if (builtSnow != m[4]) {
                builtSnow = m[4];
                stage = 0;
                slice = 0;
                iter = 0;
            }

            if (stage < 4) {
                build();
                return true;
            }

            time += f;
            camTime = camTime + f * MainMenu.cameraSpeed();
            float[] n = new float[3];
            float[] o = new float[3];
            float[] p = new float[1];
            desiredCamera(camTime, n, o, p);
            if (!camInit) {
                System.arraycopy(n, 0, curEye, 0, 3);
                System.arraycopy(o, 0, curTgt, 0, 3);
                curFov = p[0];
                camInit = true;
            }

            float q = 1.0F - (float) Math.exp(-f * 1.6F);

            for (int r = 0; r < 3; r++) {
                curEye[r] = curEye[r] + (n[r] - curEye[r]) * q;
                curTgt[r] = curTgt[r] + (o[r] - curTgt[r]) * q;
            }

            curFov = curFov + (p[0] - curFov) * q;
            float[] z = (float[]) curEye.clone();
            cam.aspect = (float) i / Math.max(1, j);
            cam.look(curEye, curTgt, curFov);

            for (int s = 0; s < 3; s++) {
                z[s] += cam.right[s] * g * 0.45F + cam.up[s] * -h * 0.22F;
            }

            cam.look(
                    z,
                    new float[] {
                        curTgt[0] + cam.right[0] * g * 0.15F,
                        curTgt[1],
                        curTgt[2] + cam.right[2] * g * 0.15F
                    },
                    curFov);
            boolean bl1 =
                    view == MenuWorld.View.ALTS
                            ? MainMenu.altRowsInManager()
                            : MainMenu.altRowsOnMenu();
            WorldPlayers.update(
                    f,
                    (float) time,
                    MainMenu.showPlayer() || view == MenuWorld.View.ALTS,
                    view == MenuWorld.View.ALTS ? null : MainMenu.skinOverride(),
                    bl1,
                    cam.eye);
            int t = -1;
            if (mouseAllowed && mouseX >= 0.0F) {
                float[][] u = cam.ray(mouseX, mouseY);
                t = WorldPlayers.pick(u[0], u[1]);
            }

            WorldPlayers.hovered = t;
            if (m[5] > 0.5F) {
                nextFlash -= f;
                if (nextFlash <= 0.0F) {
                    flash = 1.0F;
                    nextFlash = 7.0F + (float) Math.random() * 14.0F;
                }

                flash = Math.max(0.0F, flash - f * 3.2F);
            } else {
                flash = 0.0F;
            }

            float ba = renderScale();
            int v = Math.max(64, Math.round(i * ba));
            int w = Math.max(36, Math.round(j * ba));
            boolean bl = ensureTargets(v, w);
            long x = System.nanoTime();
            float y = MainMenu.worldFps();
            if (!bl && haveFrame && x - lastSceneNs < (long) (1.0E9 / Math.max(10.0F, y))) {
                return true;
            }

            lastSceneNs = x;
            drawScene(v, w, l, k);
            drawBloom(v, w);
            haveFrame = true;
            return true;
        } catch (Throwable throwable) {
            failed = true;
            Clarity.LOGGER.warn("[Clarity] main menu world failed, using the plain background", throwable);
            unbindAll();
            return false;
        }
    }

    public static void composite(int i, int j, float f, boolean bl) {
        if (!failed) {
            try {
                GL11.glViewport(0, 0, i, j);
                GL11.glDisable(3042);
                if (!haveFrame) {
                    GL11.glClearColor(0.0F, 0.0F, 0.0F, 1.0F);
                    GL11.glClear(16384);
                    return;
                }

                int[] k = timeWeather();
                GL20.glUseProgram(pComp);
                env(pComp, k);
                bind(0, 3553, c0);
                bind(1, 3553, c1);
                bind(2, 3553, bA);
                bind(3, 3553, bB);
                u1i(pComp, "uScene", 0);
                u1i(pComp, "uSunTex", 1);
                u1i(pComp, "uBloomA", 2);
                u1i(pComp, "uBloomB", 3);
                u2f(pComp, "uRes", i, j);
                u2f(pComp, "uOrigin", 0.0F, 0.0F);
                u2f(pComp, "uSceneTexel", 1.0F / tw, 1.0F / th);
                u1f(pComp, "uScale", (float) tw / Math.max(1, i));
                u1f(pComp, "uExposure", exposure(k));
                u1f(pComp, "uIntro", f);
                u1f(pComp, "uBars", bl ? 0.055F : 0.0F);
                u1f(pComp, "uBloom", MainMenu.worldBloom());
                u1f(
                        pComp,
                        "uCamPitch",
                        (float) Math.asin(Math.max(-1.0F, Math.min(1.0F, cam.fwd[1]))));
                draw();
                unbindAll();
            } catch (Throwable throwable) {
                failed = true;
                Clarity.LOGGER.warn("[Clarity] main menu world composite failed", throwable);
                unbindAll();
            }
        }
    }

    private static float exposure(int[] i) {
        float f = TIMES[i[0]][2];
        float[] g = WEATHERS[i[1]];
        if (g[0] > 0.5F) {
            f *= 1.1F;
        }

        if (i[0] == 4 && i[1] == 0) {
            f *= 0.9F;
        }

        return f;
    }

    public static void drawNameTags(Canvas canvas, float f, float g) {
        if (ready() && haveFrame && MainMenu.nameTags()) {
            WorldPlayers.drawNameTags(canvas, f, g, cam, AltSwitcher.busyUuid());
        }
    }

    public static boolean hoveringPlayer() {
        int i = WorldPlayers.hovered;
        return ready() && i >= 0 && i < WorldPlayers.list.size();
    }

    public static boolean click(float f, float g, AltSwitcher.Status status) {
        if (ready() && haveFrame) {
            float[][] h = cam.ray(f, g);
            int i = WorldPlayers.pick(h[0], h[1]);
            if (i >= 0 && i < WorldPlayers.list.size()) {
                WorldPlayers.P p = (WorldPlayers.P) WorldPlayers.list.get(i);
                if (p.current) {
                    String string = String.valueOf(p.label);
                    status.set("You're already playing as " + string, false);
                    return true;
                }

                if (p.original) {
                    AltSwitcher.restoreOriginal(status);
                    return true;
                }

                if (p.alt != null) {
                    AltSwitcher.switchTo(p.alt, false, status);
                }

                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private static boolean init() {
        if (parallel == null) {
            boolean bl = false;

            try {
                GLCapabilities gLCapabilities = GL.getCapabilities();
                if (gLCapabilities.GL_KHR_parallel_shader_compile) {
                    KHRParallelShaderCompile.glMaxShaderCompilerThreadsKHR(-1);
                    bl = true;
                } else if (gLCapabilities.GL_ARB_parallel_shader_compile) {
                    ARBParallelShaderCompile.glMaxShaderCompilerThreadsARB(-1);
                    bl = true;
                }
            } catch (Throwable throwable) {
            }

            parallel = bl;
        }

        if (progStarted < PROGRAMS.length) {
            for (int j = parallel ? PROGRAMS.length : progStarted + 1;
                    progStarted < j;
                    progStarted++) {
                progs[progStarted] = startProgram(PROGRAMS[progStarted]);
            }

            if (progStarted < PROGRAMS.length) {
                return false;
            }
        }

        if (parallel) {
            for (int i : progs) {
                if (GL20.glGetProgrami(i, 37297) == 0) {
                    return false;
                }
            }
        }

        if (pComp == 0) {
            for (int k = 0; k < progs.length; k++) {
                if (GL20.glGetProgrami(progs[k], 35714) == 0) {
                    String string2 = PROGRAMS[k][PROGRAMS[k].length - 1];
                    String string1 = String.valueOf(GL20.glGetProgramInfoLog(progs[k]));
                    String string = String.valueOf(string2);
                    throw new IllegalStateException("link " + string + ": " + string1);
                }
            }

            pHeight = progs[0];
            pGen = progs[1];
            pPost = progs[2];
            pLight = progs[3];
            pTex = progs[4];
            pScene = progs[5];
            pBloom = progs[6];
            pComp = progs[7];
        }

        if (fbo != 0) {
            return true;
        }

        fbo = GL30.glGenFramebuffers();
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
        GL30.glBindVertexArray(0);
        return true;
    }

    private static int startProgram(String... strings) {
        try {
            StringBuilder stringBuilder = new StringBuilder("#version 330 core\n");

            for (String string : strings) {
                stringBuilder.append(read(string)).append('\n');
            }

            String string1 = String.valueOf(read("world.vsh"));
            String string2 = "#version 330 core\n" + string1;
            int i = GL20.glCreateShader(35633);
            GLCompat.shaderSource(i, string2);
            GL20.glCompileShader(i);
            int j = GL20.glCreateShader(35632);
            GLCompat.shaderSource(j, stringBuilder.toString());
            GL20.glCompileShader(j);
            int k = GL20.glCreateProgram();
            GL20.glAttachShader(k, i);
            GL20.glAttachShader(k, j);
            GL20.glLinkProgram(k);
            GL20.glDeleteShader(i);
            GL20.glDeleteShader(j);
            return k;
        } catch (RuntimeException runtimeException) {
            throw runtimeException;
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static void build() {
        GL30.glBindFramebuffer(36160, fbo);
        GL11.glDisable(3042);
        GL11.glDisable(3089);
        GL11.glDisable(2929);
        GL11.glColorMask(true, true, true, true);
        if (stage == 0) {
            if (WorldTextures.texture() == 0) {
                buildTextures();
            }

            if (texHeight == 0) {
                texHeight = tex2(192, 192, false, 9728);
            }

            if (texGen == 0) {
                texGen = tex3(9728);
            }

            if (texBlocks == 0) {
                texBlocks = tex3(9728);
            }

            if (texLightA == 0) {
                texLightA = tex3(9729);
            }

            if (texLightB == 0) {
                texLightB = tex3(9729);
            }

            GL30.glFramebufferTexture2D(36160, 36064, 3553, texHeight, 0);
            GL20.glDrawBuffers(new int[] {36064});
            GL11.glViewport(0, 0, 192, 192);
            GL20.glUseProgram(pHeight);
            u1f(pHeight, "uSnowWorld", builtSnow);
            draw();
            stage = 1;
            slice = 0;
        } else if (stage == 1) {
            GL11.glViewport(0, 0, 192, 64);
            GL20.glUseProgram(pGen);
            bind(0, 3553, texHeight);
            u1i(pGen, "uHeight", 0);
            u1f(pGen, "uSnowWorld", builtSnow);

            for (int i = Math.min(192, slice + 48); slice < i; slice++) {
                GL30.glFramebufferTextureLayer(36160, 36064, texGen, 0, slice);
                u1i(pGen, "uSlice", slice);
                draw();
            }

            if (slice >= 192) {
                stage = 2;
                slice = 0;
            }
        } else if (stage == 2) {
            GL11.glViewport(0, 0, 192, 64);
            GL20.glUseProgram(pPost);
            bind(0, 32879, texGen);
            u1i(pPost, "uGen", 0);
            u1f(pPost, "uSnowWorld", builtSnow);
            GL20.glDrawBuffers(new int[] {36064, 36065});

            for (int l = Math.min(192, slice + 48); slice < l; slice++) {
                GL30.glFramebufferTextureLayer(36160, 36064, texBlocks, 0, slice);
                GL30.glFramebufferTextureLayer(36160, 36065, texLightA, 0, slice);
                u1i(pPost, "uSlice", slice);
                draw();
            }

            GL30.glFramebufferTextureLayer(36160, 36065, 0, 0, 0);
            GL20.glDrawBuffers(new int[] {36064});
            if (slice >= 192) {
                stage = 3;
                iter = 0;
                texLight = texLightA;
                GL11.glDeleteTextures(texGen);
                texGen = 0;
            }
        } else if (stage == 3) {
            int m = texLight;
            int j = m == texLightA ? texLightB : texLightA;
            GL11.glViewport(0, 0, 192, 64);
            GL20.glUseProgram(pLight);
            bind(0, 32879, texBlocks);
            bind(1, 32879, m);
            u1i(pLight, "uBlocks", 0);
            u1i(pLight, "uPrev", 1);

            for (int k = 0; k < 192; k++) {
                GL30.glFramebufferTextureLayer(36160, 36064, j, 0, k);
                u1i(pLight, "uSlice", k);
                draw();
            }

            texLight = j;
            if (++iter >= 14) {
                stage = 4;
                if (texLight == texLightA) {
                    GL11.glDeleteTextures(texLightB);
                    texLightB = 0;
                } else {
                    GL11.glDeleteTextures(texLightA);
                    texLightA = 0;
                }
            }
        }

        GL30.glBindFramebuffer(36160, 0);
        unbindAll();
    }

    private static void buildTextures() {
        WorldTextures.load();
        int i = WorldTextures.texture();
        int j = WorldTextures.size();
        GL30.glBindFramebuffer(36160, fbo);
        GL20.glDrawBuffers(new int[] {36064});
        GL11.glViewport(0, 0, j, j);
        GL20.glUseProgram(pTex);
        u1f(pTex, "uSize", j);

        for (int k = 0; k < WorldTextures.NAMES.length; k++) {
            if (WorldTextures.missing(k)) {
                GL30.glFramebufferTextureLayer(36160, 36064, i, 0, k);
                u1i(pTex, "uLayer", k);
                draw();
            }
        }

        WorldTextures.finish();
    }

    private static void drawScene(int i, int j, int[] k, int l) {
        GL30.glBindFramebuffer(36160, fbo);
        GL30.glFramebufferTexture2D(36160, 36064, 3553, c0, 0);
        GL30.glFramebufferTexture2D(36160, 36065, 3553, c1, 0);
        GL20.glDrawBuffers(new int[] {36064, 36065});
        GL11.glViewport(0, 0, i, j);
        GL11.glDisable(3042);
        GL20.glUseProgram(pScene);
        env(pScene, k);
        bind(0, 32879, texBlocks);
        bind(1, 32879, texLight);
        bind(2, 35866, WorldTextures.texture());
        bind(3, 35866, WorldSkins.texture());
        u1i(pScene, "uBlocks", 0);
        u1i(pScene, "uLight", 1);
        u1i(pScene, "uTex", 2);
        u1i(pScene, "uSkins", 3);
        u2f(pScene, "uRes", i, j);
        u3f(pScene, "uCamPos", cam.eye);
        u3f(pScene, "uCamFwd", cam.fwd);
        u3f(pScene, "uCamRight", cam.right);
        u3f(pScene, "uCamUp", cam.up);
        u1f(pScene, "uTanHalf", cam.tanHalf);
        u1i(pScene, "uQuality", quality());
        int m = loc(pScene, "uPlayers");
        if (m >= 0) {
            GL20.glUniform4fv(m, WorldPlayers.packed);
        }

        u1i(pScene, "uPlayerCount", WorldPlayers.list.size());
        GL20.glUniform3f(
                loc(pScene, "uAccent"),
                (l >> 16 & 0xFF) / 255.0F,
                (l >> 8 & 0xFF) / 255.0F,
                (l & 0xFF) / 255.0F);
        draw();
        GL30.glFramebufferTexture2D(36160, 36065, 3553, 0, 0);
        GL20.glDrawBuffers(new int[] {36064});
        GL30.glBindFramebuffer(36160, 0);
        unbindAll();
    }

    private static void drawBloom(int i, int j) {
        int k = (i + 3) / 4;
        int l = (j + 3) / 4;
        int m = (i + 7) / 8;
        int n = (j + 7) / 8;
        GL30.glBindFramebuffer(36160, fbo);
        GL20.glUseProgram(pBloom);
        u1i(pBloom, "uSrc", 0);
        u1i(pBloom, "uSun", 1);
        bind(1, 3553, c1);
        bloomPass(bA, k, l, 0, c0, 1.0F / i, 1.0F / j, 0.0F, 0.0F);
        bloomPass(bA2, k, l, 2, bA, 1.0F / k, 1.0F / l, 1.0F, 0.0F);
        bloomPass(bA, k, l, 2, bA2, 1.0F / k, 1.0F / l, 0.0F, 1.0F);
        bloomPass(bB, m, n, 1, bA, 1.0F / k, 1.0F / l, 0.0F, 0.0F);
        bloomPass(bB2, m, n, 2, bB, 1.0F / m, 1.0F / n, 1.0F, 0.0F);
        bloomPass(bB, m, n, 2, bB2, 1.0F / m, 1.0F / n, 0.0F, 1.0F);
        GL30.glBindFramebuffer(36160, 0);
        unbindAll();
    }

    private static void bloomPass(
            int i, int j, int k, int l, int m, float f, float g, float h, float n) {
        GL30.glFramebufferTexture2D(36160, 36064, 3553, i, 0);
        GL11.glViewport(0, 0, j, k);
        bind(0, 3553, m);
        u1i(pBloom, "uMode", l);
        u2f(pBloom, "uTexel", f, g);
        u2f(pBloom, "uDir", h, n);
        draw();
    }

    private static void env(int i, int[] j) {
        float[] f = TIMES[j[0]];
        float[] g = WEATHERS[j[1]];
        double d = Math.toRadians(f[0]);
        double e = Math.toRadians(f[1]);
        GL20.glUniform3f(
                loc(i, "uSunDir"),
                (float) (Math.cos(d) * Math.cos(e)),
                (float) Math.sin(d),
                (float) (Math.cos(d) * Math.sin(e)));
        u1f(i, "uRain", g[0]);
        u1f(i, "uSnow", g[1]);
        u1f(i, "uFog", g[2]);
        u1f(i, "uOvercast", g[3]);
        u1f(i, "uSnowWorld", builtSnow);
        u1f(i, "uFlash", flash * (0.6F + 0.4F * (float) Math.abs(Math.sin(time * 40.0))));
        u1f(i, "uTime", (float) (time % 3600.0));
    }

    private static boolean ensureTargets(int i, int j) {
        if (c0 != 0 && i == tw && j == th) {
            return false;
        }

        int[] k = new int[] {c0, c1, bA, bA2, bB, bB2};

        for (int l : k) {
            if (l != 0) {
                GL11.glDeleteTextures(l);
            }
        }

        c0 = tex2(i, j, true, 9729);
        c1 = tex2(i, j, true, 9729);
        int m = (i + 3) / 4;
        int n = (j + 3) / 4;
        int o = (i + 7) / 8;
        int p = (j + 7) / 8;
        bA = tex2(m, n, true, 9729);
        bA2 = tex2(m, n, true, 9729);
        bB = tex2(o, p, true, 9729);
        bB2 = tex2(o, p, true, 9729);
        tw = i;
        th = j;
        haveFrame = false;
        return true;
    }

    private static int tex3(int i) {
        int j = GL11.glGenTextures();
        GL11.glBindTexture(32879, j);
        GL12.glTexImage3D(32879, 0, 32856, 192, 64, 192, 0, 6408, 5121, (ByteBuffer) null);
        GL11.glTexParameteri(32879, 10241, i);
        GL11.glTexParameteri(32879, 10240, i);
        GL11.glTexParameteri(32879, 10242, 33071);
        GL11.glTexParameteri(32879, 10243, 33071);
        GL11.glTexParameteri(32879, 32882, 33071);
        GL11.glTexParameteri(32879, 33085, 0);
        GL11.glBindTexture(32879, 0);
        return j;
    }

    private static int tex2(int i, int j, boolean bl, int k) {
        int l = GL11.glGenTextures();
        GL11.glBindTexture(3553, l);
        if (bl) {
            GL11.glTexImage2D(3553, 0, 34842, i, j, 0, 6408, 5131, (ByteBuffer) null);
        } else {
            GL11.glTexImage2D(3553, 0, 32856, i, j, 0, 6408, 5121, (ByteBuffer) null);
        }

        GL11.glTexParameteri(3553, 10241, k);
        GL11.glTexParameteri(3553, 10240, k);
        GL11.glTexParameteri(3553, 10242, 33071);
        GL11.glTexParameteri(3553, 10243, 33071);
        GL11.glTexParameteri(3553, 33085, 0);
        GL11.glBindTexture(3553, 0);
        return l;
    }

    private static void bind(int i, int j, int k) {
        GL13.glActiveTexture(33984 + i);
        GL11.glBindTexture(j, k);
        GL13.glActiveTexture(33984);
    }

    private static void unbindAll() {
        try {
            for (int i = 0; i < 4; i++) {
                GL13.glActiveTexture(33984 + i);
                GL11.glBindTexture(32879, 0);
                GL11.glBindTexture(35866, 0);
                GL11.glBindTexture(3553, 0);
            }

            GL13.glActiveTexture(33984);
            GL20.glUseProgram(0);
        } catch (Throwable throwable) {
        }
    }

    private static void draw() {
        GL30.glBindVertexArray(vao);
        GL11.glDrawArrays(4, 0, 3);
        GL30.glBindVertexArray(0);
    }

    private static int loc(int i, String string) {
        return LOC.computeIfAbsent(i, integer -> new HashMap<>())
                .computeIfAbsent(string, string1 -> GL20.glGetUniformLocation(i, string1));
    }

    private static void u1i(int i, String string, int j) {
        int k = loc(i, string);
        if (k >= 0) {
            GL20.glUniform1i(k, j);
        }
    }

    private static void u1f(int i, String string, float f) {
        int j = loc(i, string);
        if (j >= 0) {
            GL20.glUniform1f(j, f);
        }
    }

    private static void u2f(int i, String string, float f, float g) {
        int j = loc(i, string);
        if (j >= 0) {
            GL20.glUniform2f(j, f, g);
        }
    }

    private static void u3f(int i, String string, float[] f) {
        int j = loc(i, string);
        if (j >= 0) {
            GL20.glUniform3f(j, f[0], f[1], f[2]);
        }
    }

    private static String read(String string) throws Exception {
        String string2 = String.valueOf(string);

        try (InputStream inputStream = ClResource.stream(MenuWorld.class, "/assets/clarity/shaders/menu/" + string2)) {
            if (inputStream == null) {
                String string3 = String.valueOf(string);
                throw new IllegalStateException("missing shader " + string3);
            }

            StringBuilder stringBuilder = new StringBuilder();

            String string1;
            try (BufferedReader bufferedReader =
                    new BufferedReader(
                            new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
                while ((string1 = bufferedReader.readLine()) != null) {
                    if (!string1.startsWith("#version")) {
                        stringBuilder.append(string1).append('\n');
                    }
                }
            }

            return stringBuilder.toString();
        }
    }

    private static int program(String... strings) {
        try {
            StringBuilder stringBuilder = new StringBuilder("#version 330 core\n");

            for (String string : strings) {
                stringBuilder.append(read(string)).append('\n');
            }

            String string1 = String.valueOf(read("world.vsh"));
            String string4 = "#version 330 core\n" + string1;
            int i = compile(35633, string4, "world.vsh");
            int j = compile(35632, stringBuilder.toString(), strings[strings.length - 1]);
            int k = GL20.glCreateProgram();
            GL20.glAttachShader(k, i);
            GL20.glAttachShader(k, j);
            GL20.glLinkProgram(k);
            GL20.glDeleteShader(i);
            GL20.glDeleteShader(j);
            if (GL20.glGetProgrami(k, 35714) == 0) {
                String string5 = strings[strings.length - 1];
                String string3 = String.valueOf(GL20.glGetProgramInfoLog(k));
                String string2 = String.valueOf(string5);
                throw new IllegalStateException("link " + string2 + ": " + string3);
            } else {
                return k;
            }
        } catch (RuntimeException runtimeException) {
            throw runtimeException;
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static int compile(int i, String string, String string1) {
        int j = GL20.glCreateShader(i);
        GLCompat.shaderSource(j, string);
        GL20.glCompileShader(j);
        if (GL20.glGetShaderi(j, 35713) == 0) {
            String string3 = String.valueOf(GL20.glGetShaderInfoLog(j));
            String string2 = String.valueOf(string1);
            throw new IllegalStateException("compile " + string2 + ": " + string3);
        } else {
            return j;
        }
    }

    public static void release() {
        try {
            for (int i : new int[] {texGen, texBlocks, texLightA, texLightB, texHeight}) {
                if (i != 0) {
                    GL11.glDeleteTextures(i);
                }
            }

            texLight = 0;
            texHeight = 0;
            texLightB = 0;
            texLightA = 0;
            texBlocks = 0;
            texGen = 0;
            stage = 0;
            slice = 0;
            iter = 0;
            builtSnow = -1.0F;
            haveFrame = false;
            camInit = false;
        } catch (Throwable throwable) {
        }
    }

    public static final class Cam {
        public final float[] eye = new float[3];
        public final float[] fwd = new float[] {0.0F, 0.0F, -1.0F};
        public final float[] right = new float[] {1.0F, 0.0F, 0.0F};
        public final float[] up = new float[] {0.0F, 1.0F, 0.0F};
        public float tanHalf = 0.45F;
        public float aspect = 1.7777778F;

        void look(float[] f, float[] g, float h) {
            System.arraycopy(f, 0, this.eye, 0, 3);
            float[] i = MenuWorld.norm(new float[] {g[0] - f[0], g[1] - f[1], g[2] - f[2]});
            float[] j = MenuWorld.norm(MenuWorld.cross(i, new float[] {0.0F, 1.0F, 0.0F}));
            float[] k = MenuWorld.cross(j, i);
            System.arraycopy(i, 0, this.fwd, 0, 3);
            System.arraycopy(j, 0, this.right, 0, 3);
            System.arraycopy(k, 0, this.up, 0, 3);
            this.tanHalf = (float) Math.tan(Math.toRadians(h) / 2.0);
        }

        public float[] project(float f, float g, float h) {
            float i = f - this.eye[0];
            float j = g - this.eye[1];
            float k = h - this.eye[2];
            float l = i * this.fwd[0] + j * this.fwd[1] + k * this.fwd[2];
            if (l < 0.2F) {
                return null;
            }

            float m = i * this.right[0] + j * this.right[1] + k * this.right[2];
            float n = i * this.up[0] + j * this.up[1] + k * this.up[2];
            float o = m / (l * this.tanHalf * this.aspect);
            float p = n / (l * this.tanHalf);
            return new float[] {
                o * 0.5F + 0.5F, 0.5F - p * 0.5F, (float) Math.sqrt(i * i + j * j + k * k)
            };
        }

        float[][] ray(float f, float g) {
            float h = f * 2.0F - 1.0F;
            float i = 1.0F - g * 2.0F;
            float[] j = new float[3];

            for (int k = 0; k < 3; k++) {
                j[k] =
                        this.fwd[k]
                                + h * this.aspect * this.tanHalf * this.right[k]
                                + i * this.tanHalf * this.up[k];
            }

            return new float[][] {(float[]) this.eye.clone(), MenuWorld.norm(j)};
        }
    }

    public enum View {
        MAIN,
        ALTS;

        private static MenuWorld.View[] $values() {
            return new MenuWorld.View[] {MAIN, ALTS};
        }

    }
}
