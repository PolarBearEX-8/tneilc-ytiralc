package dev.clarity.nvg;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.io.PrintStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.util.List;
import dev.clarity.compat.BridgeTexture;
import dev.clarity.compat.GlTextures;
import dev.clarity.compat.Textures;
import dev.clarity.config.ClarityConfig;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.ModuleRegistry;
import dev.clarity.modules.visual.ArrayList;
import dev.clarity.modules.visual.ArrayListModes;
import dev.clarity.modules.visual.HudScale;
import dev.clarity.render.GuiItems;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.render.StreamProofOverlay;
import dev.clarity.util.Chroma;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import org.lwjgl.nanovg.NVGLUFramebuffer;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.nanovg.NanoVGGL3;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.system.MemoryStack;

public final class ArrayListRenderer {
    private static final ArrayListRenderer INSTANCE = new ArrayListRenderer();
    private static final Identifier OVERLAY_ID =
            Identifier.fromNamespaceAndPath("clarity", "arraylist-overlay");
    private long vg;
    private boolean disabled;
    private int failures;
    private NVGLUFramebuffer fb;
    private int fbW;
    private int fbH;
    private GpuTextureView bridgeView;
    private boolean fbValid;
    private int lastEnabledHash;
    private boolean animationsSettled;

    private ArrayListRenderer() {}

    public static void render(
            GuiGraphicsExtractor guiGraphicsExtractor, float f, float g, float h, float i) {
        if (!INSTANCE.disabled) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft != null) {
                HudLayout.validate();
            }

            if (minecraft != null && !minecraft.gui.hud.isHidden()) {
                ArrayList arrayList = ArrayList.INSTANCE;
                boolean bl = arrayList != null && arrayList.isEnabled();
                boolean bl1 = HudElements.enabled();
                if (!bl && !bl1) {
                    INSTANCE.fbValid = false;
                } else {
                    try {
                        INSTANCE.ensureContext();
                        int j = HudScale.supersample();
                        int k = Math.max(1, (int) (h * j));
                        int l = Math.max(1, (int) (i * j));
                        INSTANCE.ensureFramebuffer(k, l, minecraft);
                        int m = HudElements.backdropStrength();
                        boolean bl2 =
                                !INSTANCE.fbValid
                                        || !INSTANCE.animationsSettled
                                        || bl1 && HudElements.needsRedraw()
                                        || m > 0
                                        || HudFx.animating()
                                        || HudStyle.animating()
                                        || Chroma.active()
                                        || LiquidGlass.active()
                                        || INSTANCE.hasStateChanged(arrayList, k, l);
                        if (bl2) {
                            ArrayListRenderer.GlState glState = ArrayListRenderer.GlState.capture();

                            try {
                                if (m > 0) {
                                    RenderTarget renderTarget =
                                            minecraft.gameRenderer.mainRenderTarget();
                                    BackdropBlur.capture(
                                            LiquidGlass.sceneTexture(
                                                    RawFramebufferUtil.getColorTextureId(
                                                            renderTarget)),
                                            renderTarget.width,
                                            renderTarget.height,
                                            m);
                                } else {
                                    BackdropBlur.invalidate();
                                }

                                HudFx.prepare(INSTANCE.fbW, INSTANCE.fbH);
                                ArrowFx.prepare();
                                NanoVGGL3.nvgluBindFramebuffer(INSTANCE.vg, INSTANCE.fb);
                                GL33C.glViewport(0, 0, INSTANCE.fbW, INSTANCE.fbH);
                                GL33C.glDisable(3089);
                                GL33C.glColorMask(true, true, true, true);
                                GL33C.glStencilMask(255);
                                GL33C.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
                                GL33C.glClearStencil(0);
                                GL33C.glClear(17408);
                                GL33C.glDisable(2929);
                                GL33C.glBindBuffer(35052, 0);
                                GL33C.glBindBuffer(35051, 0);
                                GL33C.glPixelStorei(3317, 1);
                                GL33C.glPixelStorei(3314, 0);
                                GL33C.glPixelStorei(3316, 0);
                                GL33C.glPixelStorei(3315, 0);
                                GL33C.glBindSampler(0, 0);
                                float t = HudScale.factor(h, i);
                                float n = t * j;
                                float o = h / t;
                                float p = i / t;
                                NanoVG.nvgBeginFrame(INSTANCE.vg, INSTANCE.fbW, INSTANCE.fbH, 1.0F);
                                NanoVG.nvgSave(INSTANCE.vg);
                                NanoVG.nvgScale(INSTANCE.vg, n, n);
                                HudStyle.beginFrame();
                                float q = HudStyle.scale();
                                HudLayout.beginFrame(o / q, p / q);
                                if (bl) {
                                    NanoVG.nvgSave(INSTANCE.vg);
                                    NanoVG.nvgScale(INSTANCE.vg, q, q);
                                    float r = o / q;
                                    float s = p / q;
                                    HudStyle.styled(
                                            INSTANCE.vg,
                                            "ArrayList",
                                            () -> ArrayList.draw(INSTANCE.vg, r, s));
                                    NanoVG.nvgRestore(INSTANCE.vg);
                                }

                                if (bl1) {
                                    HudElements.draw(INSTANCE.vg, o, p);
                                }

                                NanoVG.nvgRestore(INSTANCE.vg);
                                if (LiquidGlass.active()) {
                                    LiquidGlass.render(
                                            LiquidGlass.sceneTexture(
                                                    RawFramebufferUtil.getColorTextureId(
                                                            minecraft.gameRenderer
                                                                    .mainRenderTarget())));
                                    NanoVGGL3.nvgluBindFramebuffer(INSTANCE.vg, INSTANCE.fb);
                                    GL33C.glViewport(0, 0, INSTANCE.fbW, INSTANCE.fbH);
                                }

                                NanoVG.nvgEndFrame(INSTANCE.vg);
                            } finally {
                                glState.restore();
                            }

                            INSTANCE.fbValid = true;
                            INSTANCE.animationsSettled =
                                    bl ? INSTANCE.checkAnimationsSettled(arrayList) : true;
                            INSTANCE.lastEnabledHash = buildEnabledHash();
                        }

                        if (!StreamProofOverlay.take(INSTANCE.fb.texture(), 0)) {
                            guiGraphicsExtractor.blit(
                                    GuiPipeline.TEXTURED_PREMULTIPLIED_ALPHA,
                                    OVERLAY_ID,
                                    0,
                                    0,
                                    0.0F,
                                    INSTANCE.fbH,
                                    (int) f,
                                    (int) g,
                                    INSTANCE.fbW,
                                    -INSTANCE.fbH,
                                    INSTANCE.fbW,
                                    INSTANCE.fbH);
                            if (bl1) {
                                GuiItems.drawIcons(
                                        guiGraphicsExtractor,
                                        HudElements.icons(),
                                        INSTANCE.fbW / Math.max(1.0F, f));
                            }
                        }

                        INSTANCE.failures = 0;
                    } catch (Throwable throwable) {
                        INSTANCE.failures++;
                        PrintStream printStream = System.out;
                        String string = String.valueOf(INSTANCE.failures);
                        printStream.println("[Clarity] HUD overlay render failed (" + string + "/10):");
                        throwable.printStackTrace(System.out);
                        INSTANCE.fbValid = false;
                        if (INSTANCE.failures >= 10) {
                            INSTANCE.disabled = true;
                            System.out.println("[Clarity] HUD overlay disabled after repeated failures");
                        }
                    }
                }
            }
        }
    }

    public static void dispose() {
        BackdropBlur.dispose();
        HudFx.dispose();
        HudFx.onContextDestroyed();
        ArrowFx.dispose();
        LiquidGlass.dispose();
        LiquidGlass.onContextDestroyed();
        HudElements.onContextDestroyed();
        if (INSTANCE.vg != 0L) {
            if (INSTANCE.fb != null) {
                NanoVGGL3.nvgluDeleteFramebuffer(INSTANCE.vg, INSTANCE.fb);
                INSTANCE.fb = null;
            }

            ClarityFonts.free();
            ClarityImages.clear();
            NanoVGGL3.nvgDelete(INSTANCE.vg);
            INSTANCE.vg = 0L;
        }

        INSTANCE.fbValid = false;
    }

    private boolean hasStateChanged(ArrayList arrayList, float f, float g) {
        if ((int) f == this.fbW && (int) g == this.fbH) {
            int i = buildEnabledHash();
            return i != this.lastEnabledHash;
        } else {
            return true;
        }
    }

    private static int buildEnabledHash() {
        List<ModuleBase> list = ModuleRegistry.all();
        int i = 0;
        int j = 0;

        for (int k = 0; k < list.size(); k++) {
            ModuleBase moduleBase = (ModuleBase) list.get(k);
            if (moduleBase.isEnabled() && !(moduleBase instanceof ArrayList)) {
                i ^= moduleBase.getName().hashCode() * 31 + j;
                String string = ArrayListModes.modeOf(moduleBase.getName());
                if (string != null) {
                    i ^= string.hashCode() * 17 + j * 7;
                }

                j++;
            }
        }

        i ^= ClarityConfig.valuesHash("ArrayList") * 131;
        i ^= ClarityConfig.valuesHash("HUD") * 31;
        i ^= ClarityConfig.revision() * 7919;
        return i ^ HudStyle.stateSignature() * 104729;
    }

    private boolean checkAnimationsSettled(ArrayList arrayList) {
        return ArrayList.areAnimationsSettled();
    }

    private void ensureContext() {
        if (this.vg == 0L) {
            this.vg = NanoVGGL3.nvgCreate(3);
            if (this.vg == 0L) {
                throw new IllegalStateException("[clarity/ArrayList] nvgCreate failed");
            }

            ClarityFonts.loadInto(this.vg);
        }
    }

    private void ensureFramebuffer(int i, int j, Minecraft minecraft) {
        if (this.fb == null || this.fbW != i || this.fbH != j) {
            if (this.fb != null) {
                NanoVGGL3.nvgluDeleteFramebuffer(this.vg, this.fb);
                this.fb = null;
            }

            this.fb = RawFramebufferUtil.createNvgFramebuffer(this.vg, i, j, 0);
            if (this.fb == null) {
                String string1 = String.valueOf(j);
                String string = String.valueOf(i);
                throw new IllegalStateException("[clarity/ArrayList] nvgluCreateFramebuffer failed at " + string + "×" + string1);
            }

            this.fbW = i;
            this.fbH = j;
            this.fbValid = false;
            int k = GL33C.glGetInteger(36006);
            NanoVGGL3.nvgluBindFramebuffer(this.vg, this.fb);
            GL33C.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
            GL33C.glClearStencil(0);
            GL33C.glClear(17408);
            GL33C.glBindFramebuffer(36160, k);
            this.registerBridge(minecraft);
        }
    }

    private void registerBridge(Minecraft minecraft) {
        int i = this.fb.texture();
        GpuTexture gpuTexture = GlTextures.wrap("clarity-arraylist-overlay", i, this.fbW, this.fbH);
        this.bridgeView = RenderSystem.getDevice().createTextureView(gpuTexture);
        GpuSampler gpuSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        BridgeTexture bridgeTexture = new BridgeTexture(gpuTexture, this.bridgeView, gpuSampler);
        Textures.register(OVERLAY_ID, bridgeTexture);
    }

    private static final class GlState {
        int program;
        int vao;
        int arrayBuffer;
        int uniformBuffer;
        int activeTexture;
        int texture2d;
        int framebuffer;
        int pixelUnpackBuffer;
        int pixelPackBuffer;
        int sampler0;
        int unpackAlignment;
        int unpackRowLength;
        int unpackSkipPixels;
        int unpackSkipRows;
        int vpX;
        int vpY;
        int vpW;
        int vpH;
        boolean blend;
        boolean depth;
        boolean cull;
        boolean stencil;
        boolean scissor;
        int blendSrcRgb;
        int blendDstRgb;
        int blendSrcA;
        int blendDstA;
        int blendEqRgb;
        int blendEqA;
        int cullMode;
        int frontFace;
        int stencilWriteMask;
        int stencilFunc;
        int stencilRef;
        int stencilValueMask;
        int stencilFail;
        int stencilZFail;
        int stencilZPass;
        final byte[] colorMask = new byte[4];

        static ArrayListRenderer.GlState capture() {
            ArrayListRenderer.GlState glState = new ArrayListRenderer.GlState();
            glState.program = GL33C.glGetInteger(35725);
            glState.vao = GL33C.glGetInteger(34229);
            glState.arrayBuffer = GL33C.glGetInteger(34964);
            glState.uniformBuffer = GL33C.glGetInteger(35368);
            glState.activeTexture = GL33C.glGetInteger(34016);
            glState.texture2d = GL33C.glGetInteger(32873);
            glState.framebuffer = GL33C.glGetInteger(36006);
            glState.pixelUnpackBuffer = GL33C.glGetInteger(35055);
            glState.pixelPackBuffer = GL33C.glGetInteger(35053);
            glState.unpackAlignment = GL33C.glGetInteger(3317);
            glState.unpackRowLength = GL33C.glGetInteger(3314);
            glState.unpackSkipPixels = GL33C.glGetInteger(3316);
            glState.unpackSkipRows = GL33C.glGetInteger(3315);
            GL33C.glActiveTexture(33984);
            glState.sampler0 = GL33C.glGetInteger(35097);
            GL33C.glActiveTexture(glState.activeTexture);

            try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                IntBuffer intBuffer = memoryStack.mallocInt(4);
                GL33C.glGetIntegerv(2978, intBuffer);
                glState.vpX = intBuffer.get(0);
                glState.vpY = intBuffer.get(1);
                glState.vpW = intBuffer.get(2);
                glState.vpH = intBuffer.get(3);
            }

            glState.blend = GL33C.glIsEnabled(3042);
            glState.depth = GL33C.glIsEnabled(2929);
            glState.cull = GL33C.glIsEnabled(2884);
            glState.stencil = GL33C.glIsEnabled(2960);
            glState.scissor = GL33C.glIsEnabled(3089);
            glState.blendSrcRgb = GL33C.glGetInteger(32969);
            glState.blendDstRgb = GL33C.glGetInteger(32968);
            glState.blendSrcA = GL33C.glGetInteger(32971);
            glState.blendDstA = GL33C.glGetInteger(32970);
            glState.blendEqRgb = GL33C.glGetInteger(32777);
            glState.blendEqA = GL33C.glGetInteger(34877);
            glState.cullMode = GL33C.glGetInteger(2885);
            glState.frontFace = GL33C.glGetInteger(2886);
            glState.stencilWriteMask = GL33C.glGetInteger(2968);
            glState.stencilFunc = GL33C.glGetInteger(2962);
            glState.stencilRef = GL33C.glGetInteger(2967);
            glState.stencilValueMask = GL33C.glGetInteger(2963);
            glState.stencilFail = GL33C.glGetInteger(2964);
            glState.stencilZFail = GL33C.glGetInteger(2965);
            glState.stencilZPass = GL33C.glGetInteger(2966);

            try (MemoryStack memoryStack1 = MemoryStack.stackPush()) {
                ByteBuffer byteBuffer = memoryStack1.malloc(4);
                GL33C.glGetBooleanv(3107, byteBuffer);
                byteBuffer.get(glState.colorMask);
            }

            return glState;
        }

        void restore() {
            GL33C.glBindFramebuffer(36160, this.framebuffer);
            GL33C.glViewport(this.vpX, this.vpY, this.vpW, this.vpH);
            GL33C.glUseProgram(this.program);
            GL33C.glBindVertexArray(this.vao);
            GL33C.glBindBuffer(34962, this.arrayBuffer);
            GL33C.glBindBuffer(35345, this.uniformBuffer);
            GL33C.glActiveTexture(this.activeTexture);
            GL33C.glBindTexture(3553, this.texture2d);
            GL33C.glBindBuffer(35052, this.pixelUnpackBuffer);
            GL33C.glBindBuffer(35051, this.pixelPackBuffer);
            GL33C.glPixelStorei(3317, this.unpackAlignment);
            GL33C.glPixelStorei(3314, this.unpackRowLength);
            GL33C.glPixelStorei(3316, this.unpackSkipPixels);
            GL33C.glPixelStorei(3315, this.unpackSkipRows);
            GL33C.glBindSampler(0, this.sampler0);
            toggle(3042, this.blend);
            toggle(2929, this.depth);
            toggle(2884, this.cull);
            toggle(2960, this.stencil);
            toggle(3089, this.scissor);
            GL33C.glBlendFuncSeparate(
                    this.blendSrcRgb, this.blendDstRgb, this.blendSrcA, this.blendDstA);
            GL33C.glBlendEquationSeparate(this.blendEqRgb, this.blendEqA);
            GL33C.glCullFace(this.cullMode);
            GL33C.glFrontFace(this.frontFace);
            GL33C.glStencilMask(this.stencilWriteMask);
            GL33C.glStencilFunc(this.stencilFunc, this.stencilRef, this.stencilValueMask);
            GL33C.glStencilOp(this.stencilFail, this.stencilZFail, this.stencilZPass);
            GL33C.glColorMask(
                    this.colorMask[0] != 0,
                    this.colorMask[1] != 0,
                    this.colorMask[2] != 0,
                    this.colorMask[3] != 0);
        }

        private static void toggle(int i, boolean bl) {
            if (bl) {
                GL33C.glEnable(i);
            } else {
                GL33C.glDisable(i);
            }
        }
    }
}
