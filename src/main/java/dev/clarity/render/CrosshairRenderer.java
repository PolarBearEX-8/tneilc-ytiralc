package dev.clarity.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import dev.clarity.compat.BridgeTexture;
import dev.clarity.compat.GlTextures;
import dev.clarity.compat.Textures;
import dev.clarity.modules.visual.CustomCrosshair;
import dev.clarity.render.compat.GlStateManager;
import dev.clarity.util.ClResource;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.HitResult.Type;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

public final class CrosshairRenderer {
    private static final Identifier TEX_ID = Identifier.fromNamespaceAndPath("clarity", "crosshair_overlay");
    private static int program = 0;
    private static int vao = 0;
    private static int vbo = 0;
    private static int tex = 0;
    private static int fbo = 0;
    private static int size = 0;
    private static boolean failed = false;
    private static final Map<String, Integer> loc = new HashMap<>();
    private static float spread = 0.0F;
    private static float target = 0.0F;
    private static float spinAngle = 0.0F;
    private static long lastNanos = 0L;
    private static final long START = System.nanoTime();
    private static Runnable pending;

    private CrosshairRenderer() {}

    public static boolean render(GuiGraphicsExtractor guiGraphicsExtractor) {
        CustomCrosshair customCrosshair = CustomCrosshair.INSTANCE;
        if (customCrosshair == null || !customCrosshair.isEnabled() || failed) {
            return false;
        }

        if (StreamProofOverlay.hudSplitActive()) {
            return false;
        }

        try {
            return draw(guiGraphicsExtractor, customCrosshair, false);
        } catch (Throwable throwable) {
            failed = true;
            return false;
        }
    }

    public static void renderOverVanilla(GuiGraphicsExtractor guiGraphicsExtractor) {
        CustomCrosshair customCrosshair = CustomCrosshair.INSTANCE;
        if (customCrosshair != null
                && customCrosshair.isEnabled()
                && !failed
                && StreamProofOverlay.hudSplitActive()) {
            try {
                draw(guiGraphicsExtractor, customCrosshair, true);
            } catch (Throwable throwable) {
                failed = true;
            }
        }
    }

    public static boolean hasDeferred() {
        return pending != null;
    }

    public static void dropDeferred() {
        pending = null;
    }

    public static void renderDeferred() {
        Runnable runnable = pending;
        pending = null;
        if (runnable != null) {
            try {
                runnable.run();
            } catch (Throwable throwable) {
                failed = true;
                throw throwable;
            }
        }
    }

    public static void blankForCapture() {
        if (fbo != 0 && size != 0) {
            try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                GL30.glBindFramebuffer(36160, fbo);
                GL11.glDrawBuffer(36064);
                GlStateManager._viewport(0, 0, size, size);
                GlStateManager._disableScissorTest();
                GL11.glColorMask(true, true, true, true);
                GL11.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
                GL11.glClear(16384);
            }
        }
    }

    private static boolean draw(
            GuiGraphicsExtractor guiGraphicsExtractor,
            CustomCrosshair customCrosshair,
            boolean bl) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer localPlayer = minecraft.player;
        if (localPlayer == null) {
            return true;
        }

        if (minecraft.options.getCameraType().isFirstPerson() && !localPlayer.isSpectator()) {
            long l = System.nanoTime();
            float f = lastNanos == 0L ? 0.016F : Math.min(0.1F, (float) (l - lastNanos) / 1.0E9F);
            lastNanos = l;
            int i = minecraft.getWindow().getWidth();
            int j = minecraft.getWindow().getHeight();
            double d = minecraft.getWindow().getGuiScale();
            float g = Math.max(0.75F, j / 1080.0F);
            float h = 0.0F;
            if (customCrosshair.dynamic()) {
                double e =
                        Math.hypot(
                                        localPlayer.getDeltaMovement().x,
                                        localPlayer.getDeltaMovement().z)
                                * 20.0;
                h = (float) Math.min(4.0, e * 0.45) + (localPlayer.onGround() ? 0.0F : 2.5F);
            }

            spread = spread + (h - spread) * Math.min(1.0F, f * 12.0F);
            boolean bl1 =
                    minecraft.hitResult != null && minecraft.hitResult.getType() == Type.ENTITY;
            target =
                    target
                            + ((customCrosshair.targetTint() && bl1 ? 1.0F : 0.0F) - target)
                                    * Math.min(1.0F, f * 14.0F);
            spinAngle = (spinAngle + customCrosshair.spinSpeed() * 90.0F * f) % 360.0F;
            float k = customCrosshair.cooldown() ? localPlayer.getAttackStrengthScale(0.0F) : 1.0F;
            float m = customCrosshair.hitAge(l);
            float n = customCrosshair.killAge(l);
            float o =
                    (customCrosshair.gap()
                                    + customCrosshair.size()
                                    + 22.0F
                                    + customCrosshair.glow() * 8.0F
                                    + 4.0F)
                            * g;
            int p = (int) Math.ceil(2.0F * o / d);
            int q = (int) Math.round(p * d);
            if (!ensure(q)) {
                return false;
            }

            int r = q;
            int s = p;
            if (bl) {
                pending =
                        () -> paint(minecraft, customCrosshair, r, s, i, j, d, g, l, k, m, n, true);
            } else {
                paint(minecraft, customCrosshair, q, p, i, j, d, g, l, k, m, n, false);
            }

            int t = minecraft.getWindow().getGuiScaledWidth();
            int u = minecraft.getWindow().getGuiScaledHeight();
            int v = (t - p) / 2;
            int w = (u - p) / 2;
            guiGraphicsExtractor.blit(
                    GuiPipeline.TEXTURED_PREMULTIPLIED_ALPHA,
                    TEX_ID,
                    v,
                    w,
                    0.0F,
                    q,
                    p,
                    p,
                    q,
                    -q,
                    q,
                    q);
            return true;
        } else {
            return true;
        }
    }

    private static void paint(
            Minecraft minecraft,
            CustomCrosshair customCrosshair,
            int i,
            int j,
            int k,
            int l,
            double d,
            float f,
            long m,
            float g,
            float h,
            float n,
            boolean bl) {
        try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
            GL30.glBindFramebuffer(36160, fbo);
            GL11.glDrawBuffer(36064);
            GlStateManager._viewport(0, 0, i, i);
            GlStateManager._disableScissorTest();
            GlStateManager._disableDepthTest();
            GlStateManager._disableBlend();
            GlStateManager._disableCull();
            GL11.glColorMask(true, true, true, true);
            GL11.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
            GL11.glClear(16384);
            GL20.glUseProgram(program);
            int o = minecraft.getWindow().getGuiScaledWidth();
            int p = minecraft.getWindow().getGuiScaledHeight();
            int q = (o - j) / 2;
            int r = (p - j) / 2;
            if (bl) {
                int s = Math.max(0, Math.round((float) q * k / o));
                int t = Math.min(k, Math.round((float) (q + j) * k / o));
                int u = Math.min(l, l - Math.round((float) r * l / p));
                int v = Math.max(0, l - Math.round((float) (r + j) * l / p));
                StreamProofOverlay.copyWorldPatch(fbo, 0, 0, i, i, s, v, t, u);
                GL30.glBindFramebuffer(36160, fbo);
                GL11.glDrawBuffer(36064);
                GL11.glViewport(0, 0, i, i);
                GL11.glDisable(3089);
                GL11.glDisable(2929);
                GL11.glDisable(2960);
                GL11.glDisable(2884);
                GL11.glColorMask(true, true, true, true);
                GL20.glUseProgram(program);
                GL11.glEnable(3042);
                GL14.glBlendFuncSeparate(1, 771, 1, 771);
            }

            float w = (float) (k / 2.0 - (q * d + i / 2.0));
            float x = (float) (-(l / 2.0 - (r * d + i / 2.0)));
            u2("uRes", i, i);
            u2("uOffset", w, x);
            u1("uK", f);
            u1i("uStyle", styleIndex(customCrosshair.style()));
            u1("uLen", customCrosshair.size());
            u1("uGap", customCrosshair.gap());
            u1("uThick", customCrosshair.thickness());
            u1("uDot", customCrosshair.dot());
            u1("uRot", customCrosshair.rotation() + spinAngle);
            u1("uOutline", customCrosshair.outline() ? customCrosshair.outlineWidth() : 0.0F);
            u1("uGlow", customCrosshair.glow());
            u1("uTime", (float) ((m - START) / 1.0E9 % 3600.0));
            u1("uSpread", spread);
            String string = "uColorMode";

            u1i(
                    string,
                    switch (customCrosshair.colorMode()) {
                        case "Gradient" ->
                                1;
                        case "Chroma" ->
                                2;
                        default -> 0;
                    });
            argb("uCol1", ThemeColors.resolveArgb(customCrosshair.color(), -1, false));
            argb("uCol2", ThemeColors.resolveArgb(customCrosshair.color2(), -8745729, true));
            GL20.glUniform3f(loc("uOutCol"), 0.02F, 0.02F, 0.03F);
            rgb("uTargetCol", customCrosshair.targetColor());
            int y = ThemeColors.resolveArgb(customCrosshair.color(), -1, false) & 16777215;
            int z =
                    ThemeColors.contrastFlash(
                            ThemeColors.flashRgb(customCrosshair.hitColor(), 16726843), y);
            GL20.glUniform3f(
                    loc("uHitCol"),
                    (z >> 16 & 0xFF) / 255.0F,
                    (z >> 8 & 0xFF) / 255.0F,
                    (z & 0xFF) / 255.0F);
            if (ThemeColors.isThemeValue(customCrosshair.targetColor())) {
                argb(
                        "uTargetCol",
                        ThemeColors.resolveArgb(customCrosshair.targetColor(), -44976, true));
            }

            u1("uTarget", target);
            u1("uHitAge", h);
            u1("uKillAge", n);
            u1i("uHitmarker", customCrosshair.hitmarker() ? 1 : 0);
            u1i("uExpand", customCrosshair.expand() ? 1 : 0);
            u1i("uFlash", customCrosshair.flash() ? 1 : 0);
            u1i("uShock", customCrosshair.shockwave() ? 1 : 0);
            u1("uCooldown", g);
            GL30.glBindVertexArray(vao);
            GL11.glDrawArrays(4, 0, 3);
            GL30.glBindVertexArray(0);
            if (bl) {
                GL11.glDisable(3042);
            }
        }
    }

    private static int styleIndex(String string) {
        return switch (string) {
            case "Dot" -> 1;
            case "Circle" -> 2;
            case "Cross + Dot" -> 3;
            case "Segments" -> 4;
            case "Chevron" -> 5;
            case "Diamond" -> 6;
            case "Brackets" -> 7;
            default -> 0;
        };
    }

    private static int loc(String string) {
        return loc.computeIfAbsent(string, string1 -> GL20.glGetUniformLocation(program, string1));
    }

    private static void u1(String string, float f) {
        GL20.glUniform1f(loc(string), f);
    }

    private static void u1i(String string, int i) {
        GL20.glUniform1i(loc(string), i);
    }

    private static void u2(String string, float f, float g) {
        GL20.glUniform2f(loc(string), f, g);
    }

    private static void argb(String string, int i) {
        GL20.glUniform3f(
                loc(string),
                (i >> 16 & 0xFF) / 255.0F,
                (i >> 8 & 0xFF) / 255.0F,
                (i & 0xFF) / 255.0F);
    }

    private static void rgb(String string, String string1) {
        int i = 16777215;

        try {
            String string2 = string1.startsWith("#") ? string1.substring(1) : string1;
            i =
                    (int)
                            Long.parseLong(
                                    string2.length() > 6
                                            ? string2.substring(string2.length() - 6)
                                            : string2,
                                    16);
        } catch (Throwable throwable) {
        }

        GL20.glUniform3f(
                loc(string),
                (i >> 16 & 0xFF) / 255.0F,
                (i >> 8 & 0xFF) / 255.0F,
                (i & 0xFF) / 255.0F);
    }

    private static boolean ensure(int i) {
        if (program == 0 && !build()) {
            return false;
        }

        if (tex != 0 && size == i) {
            return true;
        }

        if (tex == 0) {
            tex = GL11.glGenTextures();
        }

        GlStateManager._activeTexture(33984);
        int j = GL11.glGetInteger(32873);
        GlStateManager._bindTexture(tex);
        GL11.glTexParameteri(3553, 10241, 9729);
        GL11.glTexParameteri(3553, 10240, 9729);
        GL11.glTexParameteri(3553, 33085, 0);
        int k = GL11.glGetInteger(35055);
        GL15.glBindBuffer(35052, 0);
        GL11.glTexImage2D(3553, 0, 32856, i, i, 0, 6408, 5121, (ByteBuffer) null);
        GL15.glBindBuffer(35052, k);
        GlStateManager._bindTexture(j);
        if (fbo == 0) {
            fbo = GL30.glGenFramebuffers();
        }

        int l = GL11.glGetInteger(36006);
        GL30.glBindFramebuffer(36160, fbo);
        GL30.glFramebufferTexture2D(36160, 36064, 3553, tex, 0);
        boolean bl = GL30.glCheckFramebufferStatus(36160) == 36053;
        GL30.glBindFramebuffer(36160, l);
        if (!bl) {
            return false;
        }

        size = i;
        GpuTexture gpuTexture = GlTextures.wrap("clarity-crosshair", tex, i, i);
        GpuTextureView gpuTextureView = RenderSystem.getDevice().createTextureView(gpuTexture);
        GpuSampler gpuSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        Textures.register(TEX_ID, new BridgeTexture(gpuTexture, gpuTextureView, gpuSampler));
        return true;
    }

    private static boolean build() {
        try {
            int i = compile(35633, read("crosshair.vsh"));
            int j = compile(35632, read("crosshair.fsh"));
            int k = GL20.glCreateProgram();
            GL20.glAttachShader(k, i);
            GL20.glAttachShader(k, j);
            GL20.glBindAttribLocation(k, 0, "Position");
            GL20.glLinkProgram(k);
            GL20.glDetachShader(k, i);
            GL20.glDetachShader(k, j);
            GL20.glDeleteShader(i);
            GL20.glDeleteShader(j);
            if (GL20.glGetProgrami(k, 35714) == 0) {
                GL20.glDeleteProgram(k);
                failed = true;
                return false;
            } else {
                program = k;
                vao = GL30.glGenVertexArrays();
                vbo = GL15.glGenBuffers();
                int l = GL11.glGetInteger(34229);
                int m = GL11.glGetInteger(34964);
                GL30.glBindVertexArray(vao);
                GL15.glBindBuffer(34962, vbo);
                GL15.glBufferData(
                        34962,
                        new float[] {-1.0F, -1.0F, 0.0F, 3.0F, -1.0F, 0.0F, -1.0F, 3.0F, 0.0F},
                        35044);
                GL20.glEnableVertexAttribArray(0);
                GL20.glVertexAttribPointer(0, 3, 5126, false, 12, 0L);
                GL30.glBindVertexArray(l);
                GL15.glBindBuffer(34962, m);
                return true;
            }
        } catch (Throwable throwable) {
            failed = true;
            return false;
        }
    }

    private static int compile(int i, String string) {
        int j = GL20.glCreateShader(i);
        GLCompat.shaderSource(j, string);
        GL20.glCompileShader(j);
        if (GL20.glGetShaderi(j, 35713) == 0) {
            String string1 = GL20.glGetShaderInfoLog(j);
            GL20.glDeleteShader(j);
            throw new RuntimeException(string1);
        } else {
            return j;
        }
    }

    private static String read(String string) throws IOException {
        String string1 = String.valueOf(string);

        try (InputStream inputStream =
                ClResource.stream(CrosshairRenderer.class, "/assets/clarity/shaders/crosshair/" + string1)) {
            if (inputStream == null) {
                String string2 = String.valueOf(string);
                throw new IOException("missing " + string2);
            } else {
                return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
    }
}
