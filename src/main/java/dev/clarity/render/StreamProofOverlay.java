package dev.clarity.render;

import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.sun.jna.Function;
import com.sun.jna.Memory;
import com.sun.jna.Pointer;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import dev.clarity.Clarity;
import dev.clarity.compat.GLFW;
import dev.clarity.hotbar.HotbarRenderer;
import dev.clarity.modules.client.StreamProof;
import dev.clarity.modules.visual.CustomCrosshair;
import dev.clarity.modules.visual.CustomHotbar;
import dev.clarity.modules.visual.HandShaders;
import dev.clarity.modules.visual.Notifications;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.opengl.GLCapabilities;
import org.lwjgl.system.MemoryStack;
import org.slf4j.Logger;

public final class StreamProofOverlay {
    public static final int LAYER_HUD = 0;
    public static final int LAYER_CLICKGUI = 1;
    public static final int LAYER_WORLD = 2;
    public static final int LAYER_HAND = 3;
    public static final int LAYER_CUSTOM_HUD = 4;
    public static final int MODE_OVERLAY = 0;
    public static final int MODE_CLEAN = 1;
    private static final boolean WINDOWS = os().contains("win");
    private static final int[] layers = new int[8];
    private static int layerCount = 0;
    private static volatile int modeNow = -1;
    private static volatile boolean fullscreen;
    private static boolean failed;
    private static boolean warnedFullscreen;
    private static boolean warnedClose;
    private static boolean announcedClean;
    private static boolean announcedOverlay;
    private static long shownAt = 0L;
    private static int focusStrikes = 0;
    private static boolean excluded;
    private static final StreamProofOverlay.Win overlay = new StreamProofOverlay.Win();
    private static final StreamProofOverlay.Win stream = new StreamProofOverlay.Win();
    private static int visFbo = 0;
    private static int visTex = 0;
    private static int visW = 0;
    private static int visH = 0;
    private static boolean visFrame;
    private static boolean worldWanted;
    private static boolean handWanted;
    private static boolean hudSplit;
    private static boolean hudLogged;
    private static TextureTarget splitPre;
    private static TextureTarget splitPlayer;
    private static int splitReadFbo = 0;
    private static boolean splitInProgress;
    private static boolean keepGuiState;
    private static boolean splitFrame;
    private static boolean splitBroken;
    private static boolean splitLogged;
    private static boolean opaqueFirstLayer;
    private static boolean splitThisPresent;
    private static Boolean nativeWaylandCached;
    private static boolean warnedWayland;
    private static int overlayTotemTail = 0;
    private static int overlayReadFbo = 0;
    private static final int[] fpos = new int[] {Integer.MIN_VALUE, 0, 0, 0};
    private static int cleanFbo = 0;
    private static int cleanTex = 0;
    private static int cleanW = 0;
    private static int cleanH = 0;
    private static int mainProg = 0;
    private static int mainVao = 0;
    private static int mainUTex = -1;
    private static int mainURect = -1;
    public static boolean streamFrameCaptured = false;

    private StreamProofOverlay() {}

    public static boolean excludedFromCapture() {
        return excluded;
    }

    public static boolean failed() {
        return failed;
    }

    public static boolean take(int i, int j) {
        if (!failed && i != 0 && StreamProof.hides(j)) {
            int k = modeNow >= 0 ? modeNow : resolveMode();
            if (k != 0 || !fullscreen && !Boolean.TRUE.equals(nativeWaylandCached)) {
                if (layerCount < layers.length) {
                    layers[layerCount++] = i;
                }

                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    public static void beginWorld() {
        visFrame = false;
        hudSplit = false;
        handWanted = false;
        worldWanted = false;
        if (!failed) {
            boolean bl =
                    StreamProof.hides(4)
                            && !splitBroken
                            && (CustomHotbar.active() || CustomCrosshair.active());
            boolean bl1 = StreamProof.hides(2) || StreamProof.anyEspStreamProof();
            boolean bl2 =
                    StreamProof.hides(3)
                            && HandShaders.INSTANCE != null
                            && HandShaders.INSTANCE.isEnabled();
            if (bl1 || bl2 || bl) {
                int i = modeNow >= 0 ? modeNow : resolveMode();
                if (i != 0 || !fullscreen && !Boolean.TRUE.equals(nativeWaylandCached)) {
                    RenderTarget renderTarget =
                            Minecraft.getInstance().gameRenderer.mainRenderTarget();
                    if (renderTarget != null && renderTarget.width > 0 && renderTarget.height > 0) {
                        int j = GL33C.glGetInteger(36006);
                        if (visTex == 0) {
                            visTex = GL33C.glGenTextures();
                        }

                        if (visFbo == 0) {
                            visFbo = GL33C.glGenFramebuffers();
                        }

                        if (visW != renderTarget.width || visH != renderTarget.height) {
                            int k = GL33C.glGetInteger(32873);
                            GL33C.glBindTexture(3553, visTex);
                            GL33C.glTexImage2D(
                                    3553,
                                    0,
                                    32856,
                                    renderTarget.width,
                                    renderTarget.height,
                                    0,
                                    6408,
                                    5121,
                                    (ByteBuffer) null);
                            GL33C.glTexParameteri(3553, 10241, 9729);
                            GL33C.glTexParameteri(3553, 10240, 9729);
                            GL33C.glBindTexture(3553, k);
                            visW = renderTarget.width;
                            visH = renderTarget.height;
                        }

                        GL33C.glBindFramebuffer(36009, visFbo);
                        GL33C.glFramebufferTexture2D(36009, 36064, 3553, visTex, 0);
                        GL33C.glFramebufferTexture2D(36009, 36096, 3553, 0, 0);
                        boolean[] bl3 = new boolean[4];
                        float[] f = new float[4];

                        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                            ByteBuffer byteBuffer = memoryStack.malloc(4);
                            GL33C.glGetBooleanv(3107, byteBuffer);

                            for (int l = 0; l < 4; l++) {
                                bl3[l] = byteBuffer.get(l) != 0;
                            }

                            FloatBuffer floatBuffer = memoryStack.mallocFloat(4);
                            GL33C.glGetFloatv(3106, floatBuffer);

                            for (int m = 0; m < 4; m++) {
                                f[m] = floatBuffer.get(m);
                            }
                        }

                        boolean bl4 = GL33C.glIsEnabled(3089);
                        GL33C.glDisable(3089);
                        GL33C.glColorMask(true, true, true, true);
                        GL33C.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
                        GL33C.glClear(16384);
                        GL33C.glClearColor(f[0], f[1], f[2], f[3]);
                        GL33C.glColorMask(bl3[0], bl3[1], bl3[2], bl3[3]);
                        if (bl4) {
                            GL33C.glEnable(3089);
                        }

                        GL33C.glBindFramebuffer(36009, j);
                        visFrame = true;
                        worldWanted = bl1;
                        handWanted = bl2;
                        hudSplit = bl;
                    }
                }
            }
        }
    }

    public static boolean hudSplitActive() {
        if (!failed && !splitBroken && StreamProof.hides(4)) {
            int i = modeNow >= 0 ? modeNow : resolveMode();
            return i != 0 || !fullscreen && !Boolean.TRUE.equals(nativeWaylandCached);
        } else {
            return false;
        }
    }

    public static boolean scoreboardSplitActive() {
        if (!failed && !splitBroken && StreamProof.hides(0)) {
            int i = modeNow >= 0 ? modeNow : resolveMode();
            return i != 0 || !fullscreen && !Boolean.TRUE.equals(nativeWaylandCached);
        } else {
            return false;
        }
    }

    public static boolean copyWorldPatch(
            int i, int j, int k, int l, int m, int n, int o, int p, int q) {
        RenderTarget renderTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        if (renderTarget == null || i == 0 || l <= j || m <= k || p <= n || q <= o) {
            return false;
        }

        if (!RawFramebufferUtil.bindDirect(renderTarget)) {
            return false;
        }

        int r = GL33C.glGetInteger(36006);
        float[] f = new float[4];

        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            FloatBuffer floatBuffer = memoryStack.mallocFloat(4);
            GL33C.glGetFloatv(3106, floatBuffer);

            for (int s = 0; s < 4; s++) {
                f[s] = floatBuffer.get(s);
            }
        }

        GL33C.glBindFramebuffer(36008, r);
        GL33C.glReadBuffer(36064);
        GL33C.glBindFramebuffer(36009, i);
        GL33C.glDrawBuffer(36064);
        GL33C.glDisable(3089);
        GL33C.glColorMask(true, true, true, true);
        GL33C.glBlitFramebuffer(n, o, p, q, j, k, l, m, 16384, 9728);
        GL33C.glBindFramebuffer(36160, i);
        GL33C.glEnable(3089);
        GL33C.glScissor(j, k, l - j, m - k);
        GL33C.glColorMask(false, false, false, true);
        GL33C.glClearColor(0.0F, 0.0F, 0.0F, 1.0F);
        GL33C.glClear(16384);
        GL33C.glColorMask(true, true, true, true);
        GL33C.glDisable(3089);
        GL33C.glClearColor(f[0], f[1], f[2], f[3]);
        return true;
    }

    private static void renderCustomHud() {
        if (!hudLogged) {
            hudLogged = true;
            Clarity.LOGGER.info("[Clarity] Stream Proof: custom hotbar / crosshair are kept out of the capture");
        }

        try {
            HotbarRenderer.renderDeferred();
        } catch (Throwable throwable2) {
            Clarity.LOGGER.warn("[Clarity] Stream Proof: custom hotbar draw failed", throwable2);
        }

        try {
            CrosshairRenderer.renderDeferred();
        } catch (Throwable throwable1) {
            Clarity.LOGGER.warn("[Clarity] Stream Proof: custom crosshair draw failed", throwable1);
        }

        try {
            ScoreboardCover.renderDeferred();
        } catch (Throwable throwable) {
            Clarity.LOGGER.warn("[Clarity] Stream Proof: scoreboard cover draw failed", throwable);
        }
    }

    private static void blankCustomHud() {
        try {
            HotbarRenderer.blankForCapture();
        } catch (Throwable throwable2) {
        }

        try {
            CrosshairRenderer.blankForCapture();
        } catch (Throwable throwable1) {
        }

        try {
            ScoreboardCover.blankForCapture();
        } catch (Throwable throwable) {
        }
    }

    public static boolean bindWorldLayer(RenderTarget renderTarget) {
        return !worldWanted ? false : bindLayer(renderTarget);
    }

    public static boolean bindHandLayer(RenderTarget renderTarget) {
        if (handWanted && bindLayer(renderTarget)) {
            GL33C.glEnable(3042);
            GL33C.glBlendFuncSeparate(770, 771, 1, 771);
            return true;
        } else {
            return false;
        }
    }

    public static boolean handLayerActive() {
        return visFrame && handWanted && visFbo != 0;
    }

    public static boolean worldLayerActive() {
        return visFrame && worldWanted && visFbo != 0;
    }

    private static boolean bindLayer(RenderTarget renderTarget) {
        if (visFrame && visFbo != 0 && renderTarget.width == visW && renderTarget.height == visH) {
            int i = RawFramebufferUtil.getDepthTextureId(renderTarget);
            GL33C.glBindFramebuffer(36160, visFbo);
            GL33C.glFramebufferTexture2D(36160, 36096, 3553, i, 0);
            GL33C.glDrawBuffer(36064);
            GL33C.glViewport(0, 0, visW, visH);
            return true;
        } else {
            return false;
        }
    }

    public static boolean keepGuiState() {
        return keepGuiState;
    }

    private static boolean hudDeferredPending() {
        return HotbarRenderer.hasDeferred()
                || CrosshairRenderer.hasDeferred()
                || ScoreboardCover.hasDeferred();
    }

    public static boolean wantsGuiSplit() {
        if (!splitInProgress && !splitBroken && !failed) {
            Minecraft minecraft = Minecraft.getInstance();
            RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
            if (renderTarget != null && renderTarget.width > 0 && renderTarget.height > 0) {
                boolean bl =
                        visFrame
                                && visTex != 0
                                && renderTarget.width == visW
                                && renderTarget.height == visH;
                return minecraft.gui.screen() == null
                        ? hudDeferredPending()
                        : bl && (worldWanted || handWanted) || hudDeferredPending();
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    public static boolean guiSplit(Runnable runnable) {
        Minecraft minecraft = Minecraft.getInstance();
        RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
        int i = renderTarget.width;
        int j = renderTarget.height;
        GpuTexture gpuTexture = renderTarget.getColorTexture();
        if (gpuTexture != null && !gpuTexture.isClosed()) {
            boolean bl = false;
            boolean bl1 = false;
            boolean bl2 = false;

            try {
                if (splitPre == null || splitPre.width != i || splitPre.height != j) {
                    if (splitPre != null) {
                        RawFramebufferUtil.invalidate();
                        splitPre.destroyBuffers();
                    }

                    splitPre = new TextureTarget("clarity_stream_split_pre", i, j, GpuFormat.RGBA8_UNORM, null);
                }

                if (splitPlayer == null || splitPlayer.width != i || splitPlayer.height != j) {
                    if (splitPlayer != null) {
                        RawFramebufferUtil.invalidate();
                        splitPlayer.destroyBuffers();
                    }

                    splitPlayer = new TextureTarget("clarity_stream_split_player", i, j, GpuFormat.RGBA8_UNORM, null);
                }

                CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();
                commandEncoder.copyTextureToTexture(
                        gpuTexture, splitPre.getColorTexture(), 0, 0, 0, 0, 0, i, j);
                bl = true;
                if (visFrame
                        && visTex != 0
                        && renderTarget.width == visW
                        && renderTarget.height == visH) {
                    compositeInto(renderTarget, visTex);
                }

                bl2 = hudDeferredPending();
                if (bl2) {
                    renderCustomHud();
                }

                GuiRenderState guiRenderState =
                        minecraft.gameRenderer.gameRenderState().guiRenderState;
                int k = countGui(guiRenderState);
                splitInProgress = true;
                keepGuiState = true;

                try {
                    runnable.run();
                } finally {
                    keepGuiState = false;
                    splitInProgress = false;
                }

                bl1 = k > 0 && countGui(guiRenderState) == 0;
                if (bl2 && !bl1) {
                    blankCustomHud();
                }

                commandEncoder.copyTextureToTexture(
                        gpuTexture, splitPlayer.getColorTexture(), 0, 0, 0, 0, 0, i, j);
                if (bl1) {
                    splitBroken = true;
                    logSplit("the GUI state didn't survive the first pass", null);
                    return true;
                } else {
                    splitFrame = true;
                    return false;
                }
            } catch (Throwable throwable1) {
                splitBroken = true;
                splitFrame = false;
                logSplit("GUI split failed", throwable1);
                return false;
            } finally {
                if (bl && !bl1) {
                    try {
                        RenderSystem.getDevice()
                                .createCommandEncoder()
                                .copyTextureToTexture(
                                        splitPre.getColorTexture(),
                                        gpuTexture,
                                        0,
                                        0,
                                        0,
                                        0,
                                        0,
                                        i,
                                        j);
                    } catch (Throwable throwable) {
                        splitBroken = true;
                        splitFrame = false;
                    }
                }
            }
        } else {
            return false;
        }
    }

    private static int countGui(GuiRenderState guiRenderState) {
        int[] i = new int[] {0};
        guiRenderState.forEachText(guiTextRenderState -> i[0]++);
        guiRenderState.forEachItem(guiItemRenderState -> i[0]++);
        guiRenderState.forEachPictureInPicture(pictureInPictureRenderState -> i[0]++);
        return i[0];
    }

    private static void logSplit(String string, Throwable throwable) {
        if (!splitLogged) {
            splitLogged = true;
            String string2 = String.valueOf(string);
            String string1 = "[Clarity] Stream Proof: splitting the frame stopped working, falling back (every hidden element now shows in the capture) (" + string2 + ")";
            if (throwable != null) {
                Clarity.LOGGER.warn(string1, throwable);
            } else {
                Clarity.LOGGER.warn(string1);
            }
        }
    }

    private static void compositeInto(RenderTarget renderTarget, int i) {
        try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
            int j = GL33C.glGetInteger(35097);

            try {
                ensureProgram();
                if (!RawFramebufferUtil.bindDirect(renderTarget)) {
                    throw new IllegalStateException("main target not bindable");
                }

                GL33C.glViewport(0, 0, renderTarget.width, renderTarget.height);
                GL33C.glDisable(3089);
                GL33C.glDisable(2929);
                GL33C.glDisable(2884);
                GL33C.glColorMask(true, true, true, false);
                GL33C.glEnable(3042);
                GL33C.glBlendFuncSeparate(1, 771, 0, 1);
                GL33C.glUseProgram(mainProg);
                GL33C.glBindVertexArray(mainVao);
                GL33C.glActiveTexture(33984);
                GL33C.glBindSampler(0, 0);
                GL33C.glUniform1i(mainUTex, 0);
                GL33C.glUniform4f(mainURect, 0.0F, 0.0F, 0.0F, 0.0F);
                GL33C.glBindTexture(3553, i);
                GL33C.glDrawArrays(4, 0, 3);
                GL33C.glColorMask(true, true, true, true);
            } finally {
                GL33C.glBindSampler(0, j);
            }
        }
    }

    private static void restorePlayerFrame(int i, int j, int k) {
        if (splitPlayer != null && splitPlayer.width == j && splitPlayer.height == k) {
            int l = RawFramebufferUtil.getColorTextureId(splitPlayer);
            if (l != 0) {
                if (splitReadFbo == 0) {
                    splitReadFbo = GL33C.glGenFramebuffers();
                }

                GL33C.glBindFramebuffer(36008, splitReadFbo);
                GL33C.glFramebufferTexture2D(36008, 36064, 3553, l, 0);
                GL33C.glReadBuffer(36064);
                GL33C.glBindFramebuffer(36009, i);
                GL33C.glDisable(3089);
                GL33C.glBlitFramebuffer(0, 0, j, k, 0, 0, j, k, 16384, 9728);
            }
        }
    }

    public static void present() {
        Minecraft minecraft = Minecraft.getInstance();
        boolean bl = splitFrame;
        splitFrame = false;
        opaqueFirstLayer = false;
        if (bl && resolveMode() == 0 && splitPlayer != null) {
            int k = RawFramebufferUtil.getColorTextureId(splitPlayer);
            if (k != 0) {
                int j = Math.min(layerCount, layers.length - 1);
                System.arraycopy(layers, 0, layers, 1, j);
                layers[0] = k;
                layerCount = j + 1;
                opaqueFirstLayer = true;
            }
        } else if (visFrame && visTex != 0 && minecraft.gui.screen() == null && !bl) {
            int i = Math.min(layerCount, layers.length - 1);
            System.arraycopy(layers, 0, layers, 1, i);
            layers[0] = visTex;
            layerCount = i + 1;
        }

        visFrame = false;
        hudSplit = false;
        handWanted = false;
        worldWanted = false;

        try {
            HotbarRenderer.dropDeferred();
        } catch (Throwable throwable3) {
        }

        CrosshairRenderer.dropDeferred();
        ScoreboardCover.dropDeferred();
        splitThisPresent = bl;
        int m = layerCount;
        layerCount = 0;
        if (!failed) {
            if (!StreamProof.active()) {
                overlay.hide();
                stream.destroyIfAny();
                modeNow = -1;
            } else {
                int n = resolveMode();
                if (n != modeNow) {
                    overlay.destroyIfAny();
                    stream.destroyIfAny();
                    modeNow = n;
                }

                long l = minecraft.getWindow().handle();
                fullscreen = GLFW.fullscreen(minecraft.getWindow().handle());

                try {
                    if (n == 1) {
                        presentClean(minecraft, l, m);
                    } else {
                        presentOverlay(l, m);
                    }
                } catch (Throwable throwable2) {
                    failed = true;
                    Clarity.LOGGER.warn("[Clarity] Stream Proof failed; the HUD goes back into the game frame", throwable2);

                    try {
                        GLFW.glfwMakeContextCurrent(l);
                    } catch (Throwable throwable1) {
                    }

                    try {
                        overlay.destroyIfAny();
                        stream.destroyIfAny();
                    } catch (Throwable throwable) {
                    }

                    String string1 = "Stream Proof off";
                    String string = String.valueOf(throwable2.getClass().getSimpleName());
                    Notifications.push(string1, "It couldn't start here: " + string, false);
                }
            }
        }
    }

    public static void reset() {
        failed = false;
        warnedFullscreen = false;
        warnedClose = false;
        announcedClean = false;
        announcedOverlay = false;
        focusStrikes = 0;
    }

    public static boolean streamOnlyOutputAvailable() {
        if (!failed && StreamProof.active()) {
            if (resolveMode() == 1) {
                return true;
            }

            if (nativeWaylandCached == null) {
                nativeWaylandCached = nativeWayland();
            }

            if (nativeWaylandCached) {
                return false;
            }

            try {
                return !GLFW.fullscreen(Minecraft.getInstance().getWindow().handle());
            } catch (Throwable throwable) {
                return false;
            }
        } else {
            return false;
        }
    }

    private static int resolveMode() {
        return "Clean Window".equals(StreamProof.mode()) ? 1 : 0;
    }

    private static boolean nativeWayland() {
        if (!WINDOWS && !os().contains("mac")) {
            try {
                return GLFW.wayland();
            } catch (Throwable throwable) {
                return false;
            }
        } else {
            return false;
        }
    }

    public static boolean isWayland() {
        if (!os().contains("win") && !os().contains("mac")) {
            String string = System.getenv("XDG_SESSION_TYPE");
            if (string != null && string.equalsIgnoreCase("wayland")) {
                return true;
            }

            String string1 = System.getenv("WAYLAND_DISPLAY");
            if (string1 != null && !string1.isEmpty()) {
                return true;
            }

            try {
                return GLFW.wayland();
            } catch (Throwable throwable) {
                return false;
            }
        } else {
            return false;
        }
    }

    private static String os() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
    }

    private static void presentOverlay(long l, int i) {
        if (nativeWaylandCached == null) {
            nativeWaylandCached = nativeWayland();
        }

        if (nativeWaylandCached) {
            if (!warnedWayland) {
                warnedWayland = true;
                Notifications.push("Stream Proof: restart once", "On Wayland the game must run through XWayland. Restart Minecraft (if this keeps showing, your launcher forces Wayland)", false);
            }
        } else if (fullscreen) {
            overlay.destroyIfAny();
            if (!warnedFullscreen) {
                warnedFullscreen = true;
                Notifications.push("Stream Proof paused", "Fullscreen doesn't allow an overlay. Use windowed, or Stream Proof → Mode: Clean Window", false);
            }
        } else {
            if (overlay.handle == 0L) {
                if (!overlay.create(l, true, 0, 0, "Clarity Overlay")) {
                    failNotify("Couldn't create the overlay window");
                    return;
                }

                if (WINDOWS) {
                    excluded = StreamProofOverlay.Win32.setup(overlay.handle, l);
                } else if (os().contains("mac")) {
                    StreamProofOverlay.Mac.setup(overlay.handle);
                } else {
                    StreamProofOverlay.X11.setup(overlay.handle, l);
                }
            }

            boolean bl = GLFW.glfwGetWindowAttrib(l, 131074) == 1;
            boolean bl1 = GLFW.glfwGetWindowAttrib(l, 131073) == 1;
            if (overlay.shown
                    && !bl1
                    && shownAt != 0L
                    && System.nanoTime() - shownAt < 600000000L) {
                shownAt = 0L;
                if (++focusStrikes >= 2) {
                    overlay.destroyIfAny();
                    failNotify("Your window manager focuses the overlay. Try Stream Proof → Mode: Clean Window");
                    return;
                }
            }

            if (!bl && (WINDOWS || bl1)) {
                follow(l, overlay.handle);
                i = overlayTotem(i);
                if (i != 0 || overlay.hadContent || !overlay.shown) {
                    overlay.draw(l, layers, i, 0, 0, false, true, opaqueFirstLayer);
                    overlay.hadContent = i > 0;
                    if (!overlay.shown) {
                        GLFW.glfwShowWindow(overlay.handle);
                        overlay.shown = true;
                        shownAt = System.nanoTime();
                        if (!announcedOverlay) {
                            announcedOverlay = true;
                            Notifications.push(
                                    "Stream Proof on",
                                    WINDOWS ? (excluded ? "Hidden from every capture" : "Capture the Minecraft window (not the whole screen)") : "Capture the Minecraft window (screen capture can't leave windows out)",
                                    true);
                        }
                    }
                }
            } else {
                overlay.hide();
            }
        }
    }

    private static int overlayTotem(int i) {
        Minecraft minecraft = Minecraft.getInstance();
        RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
        if (renderTarget != null
                && renderTarget.width > 0
                && renderTarget.height > 0
                && !opaqueFirstLayer) {
            int j = renderTarget.width;
            int k = renderTarget.height;
            int l = 0;
            if (StreamTotemVisual.screen() != null
                    && overlay.shown
                    && minecraft.gui.screen() == null) {
                RenderTarget renderTarget1 = null;

                try {
                    renderTarget1 = StreamTotemRenderer.compose(minecraft, renderTarget);
                } catch (Throwable throwable) {
                }

                int m = StreamTotemRenderer.backupTextureId();
                int n =
                        renderTarget1 == null
                                ? 0
                                : RawFramebufferUtil.getColorTextureId(renderTarget1);
                if (n != 0 && m != 0 && renderTarget1.width == j && renderTarget1.height == k) {
                    try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                        int o = GL33C.glGetInteger(35097);

                        try {
                            ensureProgram();
                            if (RawFramebufferUtil.bindDirect(renderTarget)) {
                                int p = GL33C.glGetInteger(36006);
                                if (overlayReadFbo == 0) {
                                    overlayReadFbo = GL33C.glGenFramebuffers();
                                }

                                GL33C.glBindFramebuffer(36008, overlayReadFbo);
                                GL33C.glFramebufferTexture2D(36008, 36064, 3553, n, 0);
                                GL33C.glReadBuffer(36064);
                                GL33C.glBindFramebuffer(36009, p);
                                GL33C.glDisable(3089);
                                GL33C.glBlitFramebuffer(0, 0, j, k, 0, 0, j, k, 16384, 9728);
                                StreamTotemRenderer.drawCursor(
                                        p,
                                        j,
                                        k,
                                        minecraft,
                                        mainProg,
                                        mainVao,
                                        mainUTex,
                                        mainURect,
                                        cursorScale(minecraft.getWindow().handle()));
                                l = m;
                                overlayTotemTail = 3;
                            }
                        } finally {
                            GL33C.glBindSampler(0, o);
                        }
                    }
                }
            }

            if (l == 0 && overlayTotemTail > 0) {
                overlayTotemTail--;
                l = RawFramebufferUtil.getColorTextureId(renderTarget);
            }

            if (l == 0) {
                return i;
            }

            int q = Math.min(i, layers.length - 1);
            System.arraycopy(layers, 0, layers, 1, q);
            layers[0] = l;
            opaqueFirstLayer = true;
            return q + 1;
        } else {
            return i;
        }
    }

    private static void follow(long l, long m) {
        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            IntBuffer intBuffer = memoryStack.mallocInt(1);
            IntBuffer intBuffer1 = memoryStack.mallocInt(1);
            IntBuffer intBuffer2 = memoryStack.mallocInt(1);
            IntBuffer intBuffer3 = memoryStack.mallocInt(1);
            GLFW.glfwGetWindowPos(l, intBuffer, intBuffer1);
            GLFW.glfwGetWindowSize(l, intBuffer2, intBuffer3);
            if (intBuffer.get(0) != fpos[0] || intBuffer1.get(0) != fpos[1]) {
                GLFW.glfwSetWindowPos(m, intBuffer.get(0), intBuffer1.get(0));
                fpos[0] = intBuffer.get(0);
                fpos[1] = intBuffer1.get(0);
            }

            if (intBuffer2.get(0) != fpos[2] || intBuffer3.get(0) != fpos[3]) {
                GLFW.glfwSetWindowSize(
                        m, Math.max(1, intBuffer2.get(0)), Math.max(1, intBuffer3.get(0)));
                fpos[2] = intBuffer2.get(0);
                fpos[3] = intBuffer3.get(0);
            }
        }
    }

    private static int cursorScale(long l) {
        try {
            float f = GLFW.contentScale(l);
            return f > 0.0F ? Math.max(1, Math.round(f)) : 1;
        } catch (Throwable throwable) {
            return 1;
        }
    }

    public static void captureCleanFrameIfNeeded() {
        if (!failed && !streamFrameCaptured) {
            if (StreamProof.active()) {
                int i = modeNow >= 0 ? modeNow : resolveMode();
                if (i == 1) {
                    captureStreamFrame();
                }
            }
        }
    }

    public static void captureStreamFrame() {
        Minecraft minecraft = Minecraft.getInstance();
        RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
        if (renderTarget != null) {
            int i = renderTarget.width;
            int j = renderTarget.height;
            if (i > 0 && j > 0) {
                try {
                    ensureClean(i, j);
                    if (!RawFramebufferUtil.bindDirect(renderTarget)) {
                        return;
                    }

                    int k = GL33C.glGetInteger(36006);
                    GL33C.glBindFramebuffer(36008, k);
                    GL33C.glBindFramebuffer(36009, cleanFbo);
                    GL33C.glDisable(3089);
                    GL33C.glBlitFramebuffer(0, 0, i, j, 0, 0, i, j, 16384, 9728);
                    GL33C.glBindFramebuffer(36009, k);
                    streamFrameCaptured = true;
                } catch (Throwable throwable) {
                }
            }
        }
    }

    private static void presentClean(Minecraft minecraft, long l, int i) {
        RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
        if (renderTarget != null) {
            int j = renderTarget.width;
            int k = renderTarget.height;
            if (j > 0 && k > 0) {
                RenderTarget renderTarget1 = null;
                if (!streamFrameCaptured && StreamTotemVisual.screen() != null) {
                    try {
                        renderTarget1 = StreamTotemRenderer.compose(minecraft, renderTarget);
                    } catch (Throwable throwable) {
                        renderTarget1 = null;
                    }
                }

                try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                    int m = GL33C.glGetInteger(35097);

                    try {
                        ensureClean(j, k);
                        if (renderTarget1 != null
                                && (renderTarget1.width != j
                                        || renderTarget1.height != k
                                        || !RawFramebufferUtil.bindDirect(renderTarget1))) {
                            renderTarget1 = null;
                        }

                        if (renderTarget1 == null && !RawFramebufferUtil.bindDirect(renderTarget)) {
                            return;
                        }

                        int n = GL33C.glGetInteger(36006);
                        if (streamFrameCaptured) {
                            streamFrameCaptured = false;
                        } else {
                            GL33C.glBindFramebuffer(36008, n);
                            GL33C.glBindFramebuffer(36009, cleanFbo);
                            GL33C.glDisable(3089);
                            GL33C.glBlitFramebuffer(0, 0, j, k, 0, 0, j, k, 16384, 9728);
                        }

                        if (renderTarget1 != null) {
                            StreamTotemRenderer.drawCursor(
                                    cleanFbo,
                                    j,
                                    k,
                                    minecraft,
                                    mainProg,
                                    mainVao,
                                    mainUTex,
                                    mainURect,
                                    cursorScale(l));
                        }

                        int o = n;
                        boolean bl = splitThisPresent && renderTarget1 == null;
                        if (renderTarget1 != null || bl) {
                            if (!RawFramebufferUtil.bindDirect(renderTarget)) {
                                return;
                            }

                            o = GL33C.glGetInteger(36006);
                        }

                        if (bl) {
                            restorePlayerFrame(o, j, k);
                        }

                        if (i > 0) {
                            GL33C.glBindFramebuffer(36160, o);
                            GL33C.glViewport(0, 0, j, k);
                            GL33C.glDisable(2929);
                            GL33C.glDisable(2884);
                            GL33C.glColorMask(true, true, true, false);
                            GL33C.glEnable(3042);
                            GL33C.glBlendFuncSeparate(1, 771, 0, 1);
                            GL33C.glUseProgram(mainProg);
                            GL33C.glBindVertexArray(mainVao);
                            GL33C.glActiveTexture(33984);
                            GL33C.glBindSampler(0, 0);
                            GL33C.glUniform1i(mainUTex, 0);

                            for (int p = 0; p < i; p++) {
                                GL33C.glBindTexture(3553, layers[p]);
                                GL33C.glDrawArrays(4, 0, 3);
                            }

                            GL33C.glColorMask(true, true, true, true);
                        }
                    } finally {
                        GL33C.glBindSampler(0, m);
                    }
                }

                if (stream.handle == 0L) {
                    int q = Math.max(320, j);
                    int r = Math.max(180, k);
                    if (!stream.create(l, false, q, r, "Clarity Stream - capture this window")) {
                        failNotify("Couldn't create the stream window");
                        return;
                    }

                    GLFW.glfwShowWindow(stream.handle);
                    stream.shown = true;
                    if (!announcedClean) {
                        announcedClean = true;
                        Notifications.push("Stream Proof: Clean Window", "Capture the \"Clarity Stream\" window in OBS / Discord. It shows the game without Clarity's HUD", true);
                    }
                }

                if (GLFW.glfwWindowShouldClose(stream.handle)) {
                    GLFW.glfwSetWindowShouldClose(stream.handle, false);
                    if (!warnedClose) {
                        warnedClose = true;
                        Notifications.push("Stream Proof", "Turn Stream Proof off to close the stream window", false);
                    }
                }

                if (GLFW.glfwGetWindowAttrib(stream.handle, 131074) != 1) {
                    stream.draw(l, new int[] {cleanTex}, 1, j, k, true, false, false);
                }
            }
        }
    }

    private static void ensureProgram() {
        if (mainProg == 0) {
            mainProg = program();
            mainUTex = GL33C.glGetUniformLocation(mainProg, "uTex");
            mainURect = GL33C.glGetUniformLocation(mainProg, "uRect");
            mainVao = GL33C.glGenVertexArrays();
        }
    }

    private static void ensureClean(int i, int j) {
        ensureProgram();
        if (cleanTex == 0 || cleanW != i || cleanH != j) {
            if (cleanTex == 0) {
                cleanTex = GL33C.glGenTextures();
            }

            if (cleanFbo == 0) {
                cleanFbo = GL33C.glGenFramebuffers();
            }

            GL33C.glActiveTexture(33984);
            GL33C.glBindTexture(3553, cleanTex);
            GL33C.glTexImage2D(3553, 0, 32856, i, j, 0, 6408, 5121, (ByteBuffer) null);
            GL33C.glTexParameteri(3553, 10241, 9729);
            GL33C.glTexParameteri(3553, 10240, 9729);
            GL33C.glTexParameteri(3553, 10242, 33071);
            GL33C.glTexParameteri(3553, 10243, 33071);
            GL33C.glBindFramebuffer(36009, cleanFbo);
            GL33C.glFramebufferTexture2D(36009, 36064, 3553, cleanTex, 0);
            cleanW = i;
            cleanH = j;
        }
    }

    private static void failNotify(String string) {
        failed = true;
        Logger logger = Clarity.LOGGER;
        String string1 = String.valueOf(string);
        logger.warn("[Clarity] Stream Proof: " + string1);
        String string3 = "Stream Proof off";
        String string2 = String.valueOf(string);
        Notifications.push(string3, string2 + ". HUD is back in the game", false);
    }

    static int program() {
        String string = "#version 330 core\nuniform vec4 uRect;\nout vec2 uv;\nvoid main(){ vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2); uv = p; vec2 q = p * 2.0 - 1.0; vec4 r = uRect == vec4(0.0) ? vec4(-1.0, -1.0, 1.0, 1.0) : uRect; vec2 c = mix(r.xy, r.zw, (q + 1.0) * 0.5); gl_Position = vec4(c, 0.0, 1.0); }\n";
        String string1 = "#version 330 core\nin vec2 uv;\nuniform sampler2D uTex;\nuniform float uOpaque;\nout vec4 o;\nvoid main(){ if (uv.x > 1.0 || uv.y > 1.0) discard; vec4 c = texture(uTex, uv); o = uOpaque > 0.5 ? vec4(c.rgb, 1.0) : c; }\n";
        int i = shader(35633, string);
        int j = shader(35632, string1);
        int k = GL33C.glCreateProgram();
        GL33C.glAttachShader(k, i);
        GL33C.glAttachShader(k, j);
        GL33C.glLinkProgram(k);
        if (GL33C.glGetProgrami(k, 35714) == 0) {
            String string2 = String.valueOf(GL33C.glGetProgramInfoLog(k));
            throw new IllegalStateException("stream proof link: " + string2);
        } else {
            GL33C.glDeleteShader(i);
            GL33C.glDeleteShader(j);
            return k;
        }
    }

    private static int shader(int i, String string) {
        int j = GL33C.glCreateShader(i);
        GLCompat.shaderSource(j, string);
        GL33C.glCompileShader(j);
        if (GL33C.glGetShaderi(j, 35713) == 0) {
            String string1 = String.valueOf(GL33C.glGetShaderInfoLog(j));
            throw new IllegalStateException("stream proof shader: " + string1);
        } else {
            return j;
        }
    }

    private static final class Mac {
        static void setup(long l) {
            try {
                long m = GLFW.pointerProperty(l, "SDL.window.cocoa.window");
                if (m == 0L) {
                    return;
                }

                Pointer pointer =
                        (Pointer)
                                Function.getFunction("objc", "sel_registerName")
                                        .invoke(Pointer.class, new Object[] {"setIgnoresMouseEvents:"});
                Function.getFunction("objc", "objc_msgSend")
                        .invokeVoid(new Object[] {new Pointer(m), pointer, (byte) 1});
            } catch (Throwable throwable) {
                Logger logger = Clarity.LOGGER;
                String string = String.valueOf(String.valueOf(throwable));
                logger.info("[Clarity] Stream Proof: macOS window hints unavailable (" + string + ")");
            }
        }

    }

    private static final class Win {
        long handle;
        GLCapabilities caps;
        int prog;
        int vao;
        int uTex = -1;
        int uRect = -1;
        int uOpaque = -1;
        boolean shown;
        boolean hadContent;

        boolean create(long l, boolean bl, int i, int j, String string) {
            if (i <= 0 || j <= 0) {
                int[] k = new int[1];
                int[] m = new int[1];
                GLFW.glfwGetWindowSize(l, k, m);
                i = Math.max(1, k[0]);
                j = Math.max(1, m[0]);
            }

            long n =
                    GLFW.createSharedWindow(l, bl, bl && !StreamProofOverlay.WINDOWS, i, j, string);
            if (n == 0L) {
                return false;
            }

            this.handle = n;
            GL33C.glFlush();
            return true;
        }

        void draw(long l, int[] i, int j, int k, int m, boolean bl, boolean bl1, boolean bl2) {
            GLCapabilities gLCapabilities = GL.getCapabilities();
            long n = GL33C.glFenceSync(37143, 0);
            GL33C.glFlush();
            long o = 0L;
            GLFW.glfwMakeContextCurrent(this.handle);

            try {
                if (this.caps == null) {
                    this.caps = GL.createCapabilities();
                    GLFW.glfwSwapInterval(0);
                    this.prog = StreamProofOverlay.program();
                    this.uTex = GL33C.glGetUniformLocation(this.prog, "uTex");
                    this.uRect = GL33C.glGetUniformLocation(this.prog, "uRect");
                    this.uOpaque = GL33C.glGetUniformLocation(this.prog, "uOpaque");
                    this.vao = GL33C.glGenVertexArrays();
                } else {
                    GL.setCapabilities(this.caps);
                }

                GL33C.glWaitSync(n, 0, -1L);
                int[] p = new int[1];
                int[] q = new int[1];
                GLFW.glfwGetFramebufferSize(this.handle, p, q);
                GL33C.glBindFramebuffer(36160, 0);
                GL33C.glViewport(0, 0, Math.max(1, p[0]), Math.max(1, q[0]));
                GL33C.glDisable(3089);
                GL33C.glDisable(2929);
                GL33C.glColorMask(true, true, true, true);
                GL33C.glClearColor(0.0F, 0.0F, 0.0F, bl1 ? 0.0F : 1.0F);
                GL33C.glClear(16384);
                if (j > 0) {
                    GL33C.glUseProgram(this.prog);
                    GL33C.glBindVertexArray(this.vao);
                    GL33C.glActiveTexture(33984);
                    GL33C.glBindSampler(0, 0);
                    GL33C.glUniform1i(this.uTex, 0);
                    GL33C.glUniform1f(this.uOpaque, bl1 ? 0.0F : 1.0F);
                    if (bl && k > 0 && m > 0 && p[0] > 0 && q[0] > 0) {
                        float f = (float) k / m;
                        float g = (float) p[0] / q[0];
                        float h = f > g ? 1.0F : f / g;
                        float r = f > g ? g / f : 1.0F;
                        GL33C.glUniform4f(this.uRect, -h, -r, h, r);
                    } else {
                        GL33C.glUniform4f(this.uRect, 0.0F, 0.0F, 0.0F, 0.0F);
                    }

                    if (bl1) {
                        GL33C.glEnable(3042);
                        GL33C.glBlendFuncSeparate(1, 771, 1, 771);
                    } else {
                        GL33C.glDisable(3042);
                    }

                    for (int s = 0; s < j; s++) {
                        if (bl2 && bl1) {
                            GL33C.glUniform1f(this.uOpaque, s == 0 ? 1.0F : 0.0F);
                        }

                        GL33C.glBindTexture(3553, i[s]);
                        GL33C.glDrawArrays(4, 0, 3);
                    }

                    GL33C.glBindTexture(3553, 0);
                    GL33C.glBindVertexArray(0);
                    GL33C.glUseProgram(0);
                }

                o = GL33C.glFenceSync(37143, 0);
                GLFW.glfwSwapBuffers(this.handle);
            } finally {
                GLFW.glfwMakeContextCurrent(l);
                GL.setCapabilities(gLCapabilities);
                if (o != 0L) {
                    GL33C.glWaitSync(o, 0, -1L);
                    GL33C.glDeleteSync(o);
                }

                GL33C.glDeleteSync(n);
            }
        }

        void hide() {
            if (this.handle != 0L && this.shown) {
                GLFW.glfwHideWindow(this.handle);
                this.shown = false;
                this.hadContent = false;
            }
        }

        void destroyIfAny() {
            if (this.handle != 0L) {
                long l = this.handle;
                this.handle = 0L;
                this.caps = null;
                this.prog = 0;
                this.vao = 0;
                this.shown = false;
                this.hadContent = false;
                StreamProofOverlay.fpos[0] = Integer.MIN_VALUE;
                StreamProofOverlay.fpos[2] = 0;
                StreamProofOverlay.fpos[3] = 0;
                GLFW.glfwDestroyWindow(l);
            }
        }

    }

    private static final class Win32 {
        static boolean setup(long l, long m) {
            try {
                long n = GLFW.pointerProperty(l, "SDL.window.win32.hwnd");
                long o = GLFW.pointerProperty(m, "SDL.window.win32.hwnd");
                Pointer pointer = new Pointer(n);
                Function function = Function.getFunction("user32", "SetWindowLongPtrW");
                Function function1 = Function.getFunction("user32", "GetWindowLongPtrW");
                function.invokeLong(new Object[] {pointer, -8, new Pointer(o)});
                long p = function1.invokeLong(new Object[] {pointer, -20});
                p |= 134742176L;
                p &= -262145L;
                function.invokeLong(new Object[] {pointer, -20, p});
                Function.getFunction("user32", "SetLayeredWindowAttributes")
                        .invokeInt(new Object[] {pointer, 0, (byte) 0, 0});
                int i =
                        Function.getFunction("user32", "SetWindowDisplayAffinity")
                                .invokeInt(new Object[] {pointer, 17});
                if (i == 0) {
                    Clarity.LOGGER.info("[Clarity] Stream Proof: Windows refused capture exclusion (needs Windows 10 2004+); Game/Window Capture still skip the overlay");
                }

                return i != 0;
            } catch (Throwable throwable) {
                Logger logger = Clarity.LOGGER;
                String string = String.valueOf(String.valueOf(throwable));
                logger.info("[Clarity] Stream Proof: Windows window setup unavailable (" + string + "); Game/Window Capture still skip the overlay");
                return false;
            }
        }

    }

    private static final class X11 {
        static void setup(long l, long m) {
            try {
                long n = GLFW.pointerProperty(m, "SDL.window.x11.display");
                long o = GLFW.numberProperty(l, "SDL.window.x11.window");
                long p = GLFW.numberProperty(m, "SDL.window.x11.window");
                if (n == 0L || o == 0L || p == 0L) {
                    return;
                }

                Pointer pointer = new Pointer(n);
                Memory memory = new Memory(112L);
                memory.clear();
                memory.setInt(88L, 1);
                Function.getFunction("X11", "XChangeWindowAttributes")
                        .invokeInt(new Object[] {pointer, o, 512L, memory});
                Function.getFunction("X11", "XSetTransientForHint").invokeInt(new Object[] {pointer, o, p});
                Function.getFunction("Xext", "XShapeCombineRectangles")
                        .invokeVoid(new Object[] {pointer, o, 2, 0, 0, Pointer.NULL, 0, 0, 0});
                Function.getFunction("X11", "XFlush").invokeInt(new Object[] {pointer});
            } catch (Throwable throwable) {
                Logger logger = Clarity.LOGGER;
                String string = String.valueOf(String.valueOf(throwable));
                logger.info("[Clarity] Stream Proof: X11 window hints unavailable (" + string + ")");
            }
        }

    }
}
