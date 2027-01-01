package dev.clarity.render.inventory;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import dev.clarity.Clarity;
import dev.clarity.compat.BridgeTexture;
import dev.clarity.compat.GlTextures;
import dev.clarity.compat.Textures;
import dev.clarity.modules.visual.CustomInventory;
import dev.clarity.nvg.BackdropBlur;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.render.RawGlStateCapture;
import dev.clarity.render.Shader;
import dev.clarity.util.AccessorCompat;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.NonNullList;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;
import org.joml.Vector2f;
import org.lwjgl.nanovg.NVGColor;
import org.lwjgl.nanovg.NVGLUFramebuffer;
import org.lwjgl.nanovg.NVGPaint;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.nanovg.NanoVGGL3;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.system.MemoryStack;

public final class InventoryFx {
    private static final Identifier BACK_ID = Identifier.fromNamespaceAndPath("clarity", "inventory-backdrop");
    private static final Identifier COVER_ID = Identifier.fromNamespaceAndPath("clarity", "inventory-cover");
    private static final Identifier LAYER_ID = Identifier.fromNamespaceAndPath("clarity", "inventory-layer");
    private static final long START = System.nanoTime();
    private static Screen openScreen;
    private static long openStart;
    private static long lastContainerNs;
    private static boolean animateOpen;
    private static boolean posePushed;
    private static boolean slotPushed;
    private static boolean slotLayerPending;
    private static final Matrix3x2f SCREEN_POSE = new Matrix3x2f();
    private static final Matrix3x2f SLOT_BASE = new Matrix3x2f();
    private static boolean highlightPushed;
    private static final Map<Slot, Float> HOVER = new IdentityHashMap<>();
    private static long lastSlotNs;
    private static int left;
    private static int top;
    private static int imgW;
    private static int imgH;
    private static int guiW;
    private static int guiH;
    private static int physW;
    private static int physH;
    private static float gs = 2.0F;
    private static boolean ghost;
    private static long closeStart;
    private static int snapTex;
    private static int snapFbo;
    private static int snapReadFbo;
    private static int snapW;
    private static int snapH;
    private static float snapX;
    private static float snapY;
    private static float snapGW;
    private static float snapGH;
    private static float ghostPanelX;
    private static float ghostPanelY;
    private static float ghostPanelW;
    private static float ghostPanelH;
    private static long wantBackdropNs;
    private static boolean wantCover;
    private static float coverX;
    private static float coverY;
    private static float coverW;
    private static float coverH;
    private static int backFbo;
    private static int backTex;
    private static int coverFbo;
    private static int coverTex;
    private static int texW;
    private static int texH;
    private static Shader shader;
    private static int vao;
    private static int vbo;
    private static long vg;
    private static NVGLUFramebuffer layer;
    private static int layerW;
    private static int layerH;
    private static int ghostImg;
    private static int ghostImgTex;
    private static boolean failedBackdrop;
    private static boolean failedLayer;
    private static boolean failedGhost;
    private static final NVGColor C1 = NVGColor.create();
    private static final NVGColor C2 = NVGColor.create();
    private static float coverAlpha;
    private static Field fLeft;
    private static Field fTop;
    private static Field fW;
    private static Field fH;
    private static boolean fieldsSearched;
    private static RawGlStateCapture layerState;
    private static volatile boolean resetRequested;

    private InventoryFx() {}

    public static boolean applies(Object object) {
        if (CustomInventory.active() && object instanceof AbstractContainerScreen) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft == null || minecraft.gui.screen() != object || minecraft.player == null) {
                return false;
            } else {
                return !"Inventory Only".equals(CustomInventory.INSTANCE.applyTo())
                        ? true
                        : object instanceof InventoryScreen
                                || object instanceof CreativeModeInventoryScreen;
            }
        } else {
            return false;
        }
    }

    private static boolean customBackground() {
        return !failedBackdrop && !"Vanilla".equals(CustomInventory.INSTANCE.background());
    }

    public static boolean cancelVanillaBackground(Object object) {
        try {
            return applies(object) && customBackground();
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static boolean cancelVanillaHighlight(Object object) {
        try {
            CustomInventory customInventory = CustomInventory.INSTANCE;
            return applies(object) && !failedLayer && customInventory.hoverHighlight();
        } catch (Throwable throwable) {
            return false;
        }
    }

    private static float clamp01(float f) {
        return f < 0.0F ? 0.0F : (f > 1.0F ? 1.0F : f);
    }

    private static float ease(String string, float f) {
        f = clamp01(f);

        return switch (string) {
            case "Linear" -> f;
            case "Cubic" ->
                    1.0F - (1.0F - f) * (1.0F - f) * (1.0F - f);
            case "Back" -> {
                float g = 1.45F;
                float h = f - 1.0F;
                yield 1.0F + (g + 1.0F) * h * h * h + g * h * h;
            }
            case "Spring" ->
                    f >= 1.0F
                            ? 1.0F
                            : (float) (1.0 - Math.exp(-6.5 * f) * Math.cos(9.5 * f))
                                    / (float) (1.0 - Math.exp(-6.5) * Math.cos(9.5));
            default ->
                    f >= 1.0F
                            ? 1.0F
                            : (float)
                                    ((1.0 - Math.pow(2.0, -10.0 * f))
                                            / (1.0 - Math.pow(2.0, -10.0)));
        };
    }

    private static float smooth(float f, float g, float h) {
        float i = clamp01((h - f) / (g - f));
        return i * i * (3.0F - 2.0F * i);
    }

    private static float openT(long l) {
        if (!animateOpen) {
            return 1.0F;
        }

        CustomInventory customInventory = CustomInventory.INSTANCE;
        return "None".equals(customInventory.openAnimation())
                ? 1.0F
                : clamp01((float) (l - openStart) / 1000000.0F / customInventory.openTime());
    }

    public static void beginScreen(Object object, GuiGraphicsExtractor guiGraphicsExtractor) {
        posePushed = false;
        slotLayerPending = false;
        if (applies(object)) {
            AbstractContainerScreen abstractContainerScreen = (AbstractContainerScreen) object;

            try {
                Minecraft minecraft = Minecraft.getInstance();
                long l = System.nanoTime();
                if (abstractContainerScreen != openScreen) {
                    openScreen = abstractContainerScreen;
                    openStart = l;
                    animateOpen = l - lastContainerNs > 150000000L;
                    HOVER.clear();
                    ghost = false;
                }

                lastContainerNs = l;
                readLayout(minecraft, abstractContainerScreen);
                CustomInventory customInventory = CustomInventory.INSTANCE;
                float f = openT(l);
                if (customBackground() && ensureBackdropTargets()) {
                    wantBackdropNs = l;
                    blitFull(guiGraphicsExtractor, BACK_ID, texW, texH);
                }

                guiGraphicsExtractor.pose().pushMatrix();
                posePushed = true;
                if (f < 1.0F) {
                    applyOpenTransform(guiGraphicsExtractor, customInventory, f);
                }

                SCREEN_POSE.set(guiGraphicsExtractor.pose());
                slotLayerPending = !failedLayer;
                boolean bl =
                        customInventory.fade() || "Fade".equals(customInventory.openAnimation());
                wantCover = customBackground() && f < 1.0F && bl;
                if (wantCover) {
                    float g =
                            "Fade".equals(customInventory.openAnimation())
                                    ? ease(customInventory.easing(), f)
                                    : smooth(0.0F, 0.55F, f);
                    coverAlpha = 1.0F - g;
                }
            } catch (Throwable throwable) {
                failedBackdrop = true;
            }
        }
    }

    public static void endScreen(Object object, GuiGraphicsExtractor guiGraphicsExtractor) {
        if (posePushed) {
            posePushed = false;

            try {
                guiGraphicsExtractor.pose().popMatrix();
            } catch (Throwable throwable1) {
            }
        }

        slotLayerPending = false;
        if (wantCover && applies(object)) {
            try {
                float f = left - 4.0F;
                float g = top - 4.0F;
                float h = left + imgW + 4.0F;
                float i = top + imgH + 4.0F;
                if (object instanceof CreativeModeInventoryScreen) {
                    g -= 30.0F;
                    i += 30.0F;
                }

                if (left > (guiW - imgW) / 2 + 20) {
                    f = Math.max(0.0F, left - 152.0F);
                }

                coverX = Math.max(0.0F, f);
                coverY = Math.max(0.0F, g);
                coverW = Math.min(guiW, h) - coverX;
                coverH = Math.min(guiH, i) - coverY;
                if (!ensureCoverTarget()) {
                    return;
                }

                int j = Math.round(coverX * gs);
                int k = Math.round(coverY * gs);
                int l = Math.round(coverW * gs);
                int m = Math.round(coverH * gs);
                guiGraphicsExtractor.pose().pushMatrix();
                guiGraphicsExtractor.pose().scale(1.0F / gs, 1.0F / gs);
                guiGraphicsExtractor.blit(
                        GuiPipeline.TEXTURED_PREMULTIPLIED_ALPHA,
                        COVER_ID,
                        j,
                        k,
                        j,
                        texH - k,
                        l,
                        m,
                        l,
                        -m,
                        texW,
                        texH);
                guiGraphicsExtractor.pose().popMatrix();
            } catch (Throwable throwable) {
                wantCover = false;
            }
        }
    }

    private static void applyOpenTransform(
            GuiGraphicsExtractor guiGraphicsExtractor, CustomInventory customInventory, float f) {
        String string = customInventory.openAnimation();
        float g = ease(customInventory.easing(), f);
        float h = left + imgW * 0.5F;
        float i = top + imgH * 0.5F;
        float j = 0.0F;
        float k = 0.0F;
        float l = 1.0F;
        float m = 0.0F;
        float n = h;
        float o = i;
        switch (string) {
            case "Pop":
                l = 0.86F + 0.14F * ease("Back", f);
                k = (1.0F - g) * 6.0F;
                break;
            case "Scale":
                l = 0.9F + 0.1F * g;
                break;
            case "Slide Up":
                k = (1.0F - g) * 42.0F;
                break;
            case "Slide Down":
                k = -(1.0F - g) * 42.0F;
                break;
            case "Slide Left":
                j = (1.0F - g) * 60.0F;
                break;
            case "Slide Right":
                j = -(1.0F - g) * 60.0F;
                break;
            case "Swing":
                m = (1.0F - g) * -0.14F;
                k = -(1.0F - g) * 10.0F;
                l = 0.96F + 0.04F * g;
                o = top;

            default:
                break;
        }

        Matrix3x2fStack matrix3x2fStack = guiGraphicsExtractor.pose();
        matrix3x2fStack.translate(n + j, o + k);
        if (m != 0.0F) {
            matrix3x2fStack.rotate(m);
        }

        if (l != 1.0F) {
            matrix3x2fStack.scale(l, l);
        }

        matrix3x2fStack.translate(-n, -o);
    }

    private static void readLayout(
            Minecraft minecraft, AbstractContainerScreen abstractContainerScreen) {
        Window window = minecraft.getWindow();
        guiW = window.getGuiScaledWidth();
        guiH = window.getGuiScaledHeight();
        physW = window.getWidth();
        physH = window.getHeight();
        gs = window.getGuiScale();
        if (!fieldsSearched) {
            fieldsSearched = true;
            fLeft = field("leftPos");
            fTop = field("topPos");
            fW = field("imageWidth");
            fH = field("imageHeight");
        }

        imgW = intOf(fW, abstractContainerScreen, 176);
        imgH = intOf(fH, abstractContainerScreen, 166);
        left = intOf(fLeft, abstractContainerScreen, (guiW - imgW) / 2);
        top = intOf(fTop, abstractContainerScreen, (guiH - imgH) / 2);
    }

    private static Field field(String string) {
        try {
            Field field = AbstractContainerScreen.class.getDeclaredField(string);
            field.setAccessible(true);
            return field;
        } catch (Throwable throwable) {
            return null;
        }
    }

    private static int intOf(Field field, Object object, int i) {
        try {
            return field == null ? i : field.getInt(object);
        } catch (Throwable throwable) {
            return i;
        }
    }

    public static void beforeSlot(
            Object object, GuiGraphicsExtractor guiGraphicsExtractor, Slot slot) {
        slotPushed = false;
        if (applies(object)) {
            AbstractContainerScreen abstractContainerScreen = (AbstractContainerScreen) object;

            try {
                if (slotLayerPending) {
                    slotLayerPending = false;
                    drawSlotLayer(abstractContainerScreen, guiGraphicsExtractor);
                }

                CustomInventory customInventory = CustomInventory.INSTANCE;
                if (!customInventory.hoverPop()) {
                    return;
                }

                Float float_ = (Float) HOVER.get(slot);
                if (float_ == null || float_ < 0.002F || !slot.hasItem()) {
                    return;
                }

                float f = ease("Back", float_);
                float g = 1.0F + (customInventory.popScale() - 1.0F) * f;
                Vector2f vector2f =
                        SCREEN_POSE.transformPosition(
                                new Vector2f(left + slot.x + 8.0F, top + slot.y + 8.0F));
                new Matrix3x2f(guiGraphicsExtractor.pose()).invert().transformPosition(vector2f);
                Matrix3x2fStack matrix3x2fStack = guiGraphicsExtractor.pose();
                SLOT_BASE.set(matrix3x2fStack);
                matrix3x2fStack.pushMatrix();
                slotPushed = true;
                matrix3x2fStack.translate(vector2f.x, vector2f.y - customInventory.popLift() * f);
                matrix3x2fStack.scale(g, g);
                matrix3x2fStack.translate(-vector2f.x, -vector2f.y);
            } catch (Throwable throwable1) {
                if (slotPushed) {
                    try {
                        guiGraphicsExtractor.pose().popMatrix();
                    } catch (Throwable throwable) {
                    }

                    slotPushed = false;
                }
            }
        }
    }

    public static void afterSlot(GuiGraphicsExtractor guiGraphicsExtractor) {
        if (slotPushed) {
            slotPushed = false;

            try {
                guiGraphicsExtractor.pose().popMatrix();
            } catch (Throwable throwable) {
            }
        }
    }

    public static void beforeHighlight(GuiGraphicsExtractor guiGraphicsExtractor) {
        highlightPushed = slotPushed;
        if (highlightPushed) {
            guiGraphicsExtractor.pose().pushMatrix().set(SLOT_BASE);
        }
    }

    public static void afterHighlight(GuiGraphicsExtractor guiGraphicsExtractor) {
        if (highlightPushed) {
            highlightPushed = false;
            guiGraphicsExtractor.pose().popMatrix();
        }
    }

    private static void drawSlotLayer(
            AbstractContainerScreen abstractContainerScreen,
            GuiGraphicsExtractor guiGraphicsExtractor) {
        if (!failedLayer) {
            Minecraft minecraft = Minecraft.getInstance();
            CustomInventory customInventory = CustomInventory.INSTANCE;
            long l = System.nanoTime();
            float f = lastSlotNs == 0L ? 0.016F : Math.min(0.1F, (float) (l - lastSlotNs) / 1.0E9F);
            lastSlotNs = l;
            boolean bl = minecraft.getLastInputType().isKeyboard();
            Slot slot =
                    bl
                            ? AccessorCompat.focusedSlot(abstractContainerScreen)
                            : AccessorCompat.hoveredSlot(abstractContainerScreen);
            var nonNullList = abstractContainerScreen.getMenu().slots;

            for (Slot slot1 : nonNullList) {
                float g = HOVER.getOrDefault(slot1, 0.0F);
                float h = slot1 == slot && slot1.isActive() ? 1.0F : 0.0F;
                float i = 1.0F - (float) Math.exp(-f * (h > g ? 22.0F : 12.0F));
                g += (h - g) * i;
                if (g < 0.002F) {
                    HOVER.remove(slot1);
                } else {
                    HOVER.put(slot1, g);
                }
            }

            if (!HOVER.isEmpty()) {
                Set<Slot> set = Collections.newSetFromMap(new IdentityHashMap<>());
                set.addAll(nonNullList);
                HOVER.keySet().retainAll(set);
            }

            String string = customInventory.slotStyle();
            boolean bl1 = !"Vanilla".equals(string);
            boolean bl2 = customInventory.hoverHighlight();
            boolean bl3 = customInventory.rarityGlow();
            if (bl1 || bl2 || bl3 || customInventory.hoverPop()) {
                try {
                    beginLayer(minecraft);
                    int n = accent(customInventory);

                    int j =
                            switch (customInventory.slotColor()) {
                                case "Theme" ->
                                        mix(9145227, ThemeColors.getSurfaceRgb(), 0.62F);
                                case "Custom" ->
                                        ThemeColors.parseHexRgb(
                                                customInventory.slotCustom(), 9145227);
                                default -> 9145227;
                            };
                    float o = customInventory.slotRounding();

                    try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                        NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
                        if (bl1) {
                            for (Slot slot2 : nonNullList) {
                                if (slot2.isActive()) {
                                    float k = left + slot2.x - 1.0F;
                                    float m = top + slot2.y - 1.0F;
                                    rect(k, m, 18.0F, 18.0F, 0.0F, -3750202);
                                    switch (string) {
                                        case "Flat":
                                            rect(
                                                    k + 1.0F,
                                                    m + 1.0F,
                                                    16.0F,
                                                    16.0F,
                                                    o,
                                                    0xFF000000 | j);
                                            break;
                                        case "Glass":
                                            rect(
                                                    k + 0.5F,
                                                    m + 0.5F,
                                                    17.0F,
                                                    17.0F,
                                                    o,
                                                    argb(j, 0.62F));
                                            NanoVG.nvgLinearGradient(
                                                    vg,
                                                    k,
                                                    m,
                                                    k,
                                                    m + 9.0F,
                                                    ClarityRgba(16777215, 0.28F, C1),
                                                    ClarityRgba(16777215, 0.0F, C2),
                                                    nVGPaint);
                                            NanoVG.nvgBeginPath(vg);
                                            NanoVG.nvgRoundedRect(
                                                    vg, k + 0.5F, m + 0.5F, 17.0F, 17.0F, o);
                                            NanoVG.nvgFillPaint(vg, nVGPaint);
                                            NanoVG.nvgFill(vg);
                                            stroke(
                                                    k + 0.75F,
                                                    m + 0.75F,
                                                    16.5F,
                                                    16.5F,
                                                    o,
                                                    0.6F,
                                                    argb(16777215, 0.35F));
                                            break;
                                        default:
                                            rect(
                                                    k + 0.5F,
                                                    m + 0.5F,
                                                    17.0F,
                                                    17.0F,
                                                    o,
                                                    0xFF000000 | j);
                                            NanoVG.nvgLinearGradient(
                                                    vg,
                                                    k,
                                                    m + 0.5F,
                                                    k,
                                                    m + 5.0F,
                                                    ClarityRgba(0, 0.3F, C1),
                                                    ClarityRgba(0, 0.0F, C2),
                                                    nVGPaint);
                                            NanoVG.nvgBeginPath(vg);
                                            NanoVG.nvgRoundedRect(
                                                    vg, k + 0.5F, m + 0.5F, 17.0F, 17.0F, o);
                                            NanoVG.nvgFillPaint(vg, nVGPaint);
                                            NanoVG.nvgFill(vg);
                                            NanoVG.nvgLinearGradient(
                                                    vg,
                                                    k,
                                                    m + 17.5F,
                                                    k,
                                                    m + 14.5F,
                                                    ClarityRgba(16777215, 0.38F, C1),
                                                    ClarityRgba(16777215, 0.0F, C2),
                                                    nVGPaint);
                                            NanoVG.nvgBeginPath(vg);
                                            NanoVG.nvgRoundedRect(
                                                    vg, k + 0.5F, m + 0.5F, 17.0F, 17.0F, o);
                                            NanoVG.nvgFillPaint(vg, nVGPaint);
                                            NanoVG.nvgFill(vg);
                                    }
                                }
                            }
                        }

                        if (bl3) {
                            for (Slot slot3 : nonNullList) {
                                if (slot3.isActive() && slot3.hasItem()) {
                                    int p = rarityColor(slot3.getItem());
                                    if (p >= 0) {
                                        float q = left + slot3.x + 8.0F;
                                        float s = top + slot3.y + 8.0F;
                                        float u = 0.55F * customInventory.rarityStrength();
                                        NanoVG.nvgRadialGradient(
                                                vg,
                                                q,
                                                s,
                                                1.5F,
                                                10.5F,
                                                ClarityRgba(p, u, C1),
                                                ClarityRgba(p, 0.0F, C2),
                                                nVGPaint);
                                        NanoVG.nvgBeginPath(vg);
                                        NanoVG.nvgRoundedRect(
                                                vg, q - 9.0F, s - 9.0F, 18.0F, 18.0F, o);
                                        NanoVG.nvgFillPaint(vg, nVGPaint);
                                        NanoVG.nvgFill(vg);
                                    }
                                }
                            }
                        }

                        if (bl2) {
                            for (var entry : HOVER.entrySet()) {
                                Slot slot4 = (Slot) entry.getKey();
                                if (slot4.isActive()) {
                                    float r = (Float) entry.getValue();
                                    float t = left + slot4.x - 1.0F;
                                    float v = top + slot4.y - 1.0F;
                                    switch (customInventory.hoverStyle()) {
                                        case "Fill":
                                            rect(
                                                    t + 0.5F,
                                                    v + 0.5F,
                                                    17.0F,
                                                    17.0F,
                                                    o,
                                                    argb(16777215, 0.36F * r));
                                            break;
                                        case "Outline":
                                            stroke(
                                                    t + 0.75F,
                                                    v + 0.75F,
                                                    16.5F,
                                                    16.5F,
                                                    o,
                                                    1.1F,
                                                    argb(n, 0.95F * r));
                                            break;
                                        default:
                                            NanoVG.nvgBoxGradient(
                                                    vg,
                                                    t + 0.5F,
                                                    v + 0.5F,
                                                    17.0F,
                                                    17.0F,
                                                    o + 1.0F,
                                                    7.0F,
                                                    ClarityRgba(n, 0.55F * r, C1),
                                                    ClarityRgba(n, 0.0F, C2),
                                                    nVGPaint);
                                            NanoVG.nvgBeginPath(vg);
                                            NanoVG.nvgRect(vg, t - 8.0F, v - 8.0F, 34.0F, 34.0F);
                                            NanoVG.nvgRoundedRect(
                                                    vg, t + 0.5F, v + 0.5F, 17.0F, 17.0F, o);
                                            NanoVG.nvgPathWinding(vg, 2);
                                            NanoVG.nvgFillPaint(vg, nVGPaint);
                                            NanoVG.nvgFill(vg);
                                            rect(
                                                    t + 0.5F,
                                                    v + 0.5F,
                                                    17.0F,
                                                    17.0F,
                                                    o,
                                                    argb(n, 0.22F * r));
                                            stroke(
                                                    t + 0.75F,
                                                    v + 0.75F,
                                                    16.5F,
                                                    16.5F,
                                                    o,
                                                    1.0F,
                                                    argb(n, 0.9F * r));
                                    }
                                }
                            }
                        }
                    }

                    endLayer();
                    Matrix3x2fStack matrix3x2fStack = guiGraphicsExtractor.pose();
                    matrix3x2fStack.pushMatrix();
                    matrix3x2fStack.set(SCREEN_POSE);
                    matrix3x2fStack.scale(1.0F / gs, 1.0F / gs);
                    guiGraphicsExtractor.blit(
                            GuiPipeline.TEXTURED_PREMULTIPLIED_ALPHA,
                            LAYER_ID,
                            0,
                            0,
                            0.0F,
                            layerH,
                            layerW,
                            layerH,
                            layerW,
                            -layerH,
                            layerW,
                            layerH);
                    matrix3x2fStack.popMatrix();
                } catch (Throwable throwable1) {
                    abortLayer();
                    failedLayer = true;
                    Clarity.LOGGER.warn("[Clarity] Custom Inventory slot layer turned off", throwable1);
                }
            }
        }
    }

    private static int rarityColor(ItemStack itemStack) {
        try {
            String string = String.valueOf(itemStack.getRarity()).toUpperCase(Locale.ROOT);
            if (string.contains("EPIC")) {
                return 13917439;
            }

            if (string.contains("RARE")) {
                return 4184562;
            }

            if (string.contains("UNCOMMON")) {
                return 16767050;
            }

            if (itemStack.isEnchanted()) {
                return 10255359;
            }
        } catch (Throwable throwable) {
        }

        return -1;
    }

    private static int accent(CustomInventory customInventory) {
        return customInventory.themeColors()
                ? ThemeColors.getAccentRgb()
                : ThemeColors.parseHexRgb(customInventory.accent(), 8037111);
    }

    public static void onSetScreen(Object object) {
        try {
            Minecraft minecraft = Minecraft.getInstance();
            Screen screen = minecraft.gui.screen();
            if (object instanceof AbstractContainerScreen) {
                ghost = false;
                return;
            }

            if (object != null || screen == null || screen != openScreen || !applies(screen)) {
                return;
            }

            openScreen = null;
            CustomInventory customInventory = CustomInventory.INSTANCE;
            if ("None".equals(customInventory.closeAnimation()) || failedGhost) {
                return;
            }

            if (System.nanoTime() - lastContainerNs > 200000000L) {
                return;
            }

            if (captureSnapshot(minecraft, screen)) {
                ghost = true;
                closeStart = System.nanoTime();
            }
        } catch (Throwable throwable) {
            failedGhost = true;
            ghost = false;
        }
    }

    private static float closeT(long l) {
        return clamp01(
                (float) (l - closeStart) / 1000000.0F / CustomInventory.INSTANCE.closeTime());
    }

    public static void drawGhost(GuiGraphicsExtractor guiGraphicsExtractor) {
        if (ghost) {
            Minecraft minecraft = Minecraft.getInstance();
            if (CustomInventory.active()
                    && minecraft.gui.screen() == null
                    && minecraft.player != null) {
                long l = System.nanoTime();
                float f = closeT(l);
                if (f >= 1.0F) {
                    ghost = false;
                } else {
                    try {
                        CustomInventory customInventory = CustomInventory.INSTANCE;
                        Window window = minecraft.getWindow();
                        guiW = window.getGuiScaledWidth();
                        guiH = window.getGuiScaledHeight();
                        physW = window.getWidth();
                        physH = window.getHeight();
                        gs = window.getGuiScale();
                        if (customBackground() && ensureBackdropTargets()) {
                            wantBackdropNs = l;
                            blitFull(guiGraphicsExtractor, BACK_ID, texW, texH);
                        }

                        if (failedLayer) {
                            return;
                        }

                        beginLayer(minecraft);
                        if (ghostImg == 0 || ghostImgTex != snapTex) {
                            if (ghostImg != 0) {
                                NanoVG.nvgDeleteImage(vg, ghostImg);
                            }

                            ghostImg =
                                    NanoVGGL3.nvglCreateImageFromHandle(
                                            vg, snapTex, snapW, snapH, 65544);
                            ghostImgTex = snapTex;
                        }

                        String string = customInventory.closeAnimation();
                        float g = f * f;
                        float h = 1.0F - smooth(0.0F, 1.0F, f);
                        float i = 1.0F;
                        float j = 0.0F;
                        float k = 0.0F;
                        float m = 0.0F;
                        float n = ghostPanelX + ghostPanelW * 0.5F;
                        float o = ghostPanelY + ghostPanelH * 0.5F;
                        switch (string) {
                            case "Shrink":
                                i = 1.0F - 0.22F * g;
                                break;
                            case "Slide Down":
                                k = 70.0F * g;
                                break;
                            case "Drop":
                                k = guiH * 0.9F * g;
                                m = 0.22F * g;
                                h = 1.0F - smooth(0.45F, 1.0F, f);
                                break;
                            default:
                                i = 1.0F - 0.035F * g;
                        }

                        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                            NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
                            NanoVG.nvgSave(vg);
                            NanoVG.nvgTranslate(vg, n + j, o + k);
                            if (m != 0.0F) {
                                NanoVG.nvgRotate(vg, m);
                            }

                            NanoVG.nvgScale(vg, i, i);
                            NanoVG.nvgTranslate(vg, -n, -o);
                            NanoVG.nvgImagePattern(
                                    vg, snapX, snapY, snapGW, snapGH, 0.0F, ghostImg, h, nVGPaint);
                            NanoVG.nvgBeginPath(vg);
                            NanoVG.nvgRoundedRect(
                                    vg, ghostPanelX, ghostPanelY, ghostPanelW, ghostPanelH, 3.5F);
                            NanoVG.nvgFillPaint(vg, nVGPaint);
                            NanoVG.nvgFill(vg);
                            NanoVG.nvgRestore(vg);
                        }

                        endLayer();
                        blitFull(guiGraphicsExtractor, LAYER_ID, layerW, layerH);
                    } catch (Throwable throwable1) {
                        abortLayer();
                        failedGhost = true;
                        ghost = false;
                    }
                }
            } else {
                ghost = false;
            }
        }
    }

    private static boolean captureSnapshot(Minecraft minecraft, Object object) {
        if (!(object instanceof AbstractContainerScreen abstractContainerScreen)) {
            return false;
        } else {
            readLayout(minecraft, abstractContainerScreen);
            RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
            int i = RawFramebufferUtil.getColorTextureId(renderTarget);
            if (i != 0 && renderTarget.width > 0 && renderTarget.height > 0) {
                float f = left;
                float g = top;
                float h = left + imgW;
                float j = top + imgH;
                if (object instanceof CreativeModeInventoryScreen) {
                    g -= 28.0F;
                    j += 28.0F;
                }

                if (left > (guiW - imgW) / 2 + 20) {
                    f = Math.max(0.0F, left - 152.0F);
                }

                ghostPanelX = left;
                ghostPanelY = top;
                ghostPanelW = imgW;
                ghostPanelH = imgH;
                if (object instanceof CreativeModeInventoryScreen || f < left) {
                    ghostPanelX = f;
                    ghostPanelY = g;
                    ghostPanelW = h - f;
                    ghostPanelH = j - g;
                }

                float k = (float) renderTarget.width / Math.max(1, guiW);
                float l = (float) renderTarget.height / Math.max(1, guiH);
                int m = Math.max(0, (int) Math.floor(f * k));
                int n = Math.min(renderTarget.width, (int) Math.ceil(h * k));
                int o = Math.max(0, (int) Math.floor(g * l));
                int p = Math.min(renderTarget.height, (int) Math.ceil(j * l));
                int q = n - m;
                int r = p - o;
                if (q > 0 && r > 0) {
                    try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                        if (snapTex == 0 || snapW != q || snapH != r) {
                            if (snapTex == 0) {
                                snapTex = GL33C.glGenTextures();
                            }

                            if (snapFbo == 0) {
                                snapFbo = GL33C.glGenFramebuffers();
                            }

                            if (snapReadFbo == 0) {
                                snapReadFbo = GL33C.glGenFramebuffers();
                            }

                            GL33C.glActiveTexture(33984);
                            GL33C.glBindBuffer(35052, 0);
                            GL33C.glBindTexture(3553, snapTex);
                            GL33C.glTexImage2D(
                                    3553, 0, 32856, q, r, 0, 6408, 5121, (ByteBuffer) null);
                            GL33C.glTexParameteri(3553, 10241, 9729);
                            GL33C.glTexParameteri(3553, 10240, 9729);
                            GL33C.glTexParameteri(3553, 10242, 33071);
                            GL33C.glTexParameteri(3553, 10243, 33071);
                            GL33C.glTexParameteri(3553, 33085, 0);
                            GL33C.glBindFramebuffer(36160, snapFbo);
                            GL33C.glFramebufferTexture2D(36160, 36064, 3553, snapTex, 0);
                            if (GL33C.glCheckFramebufferStatus(36160) != 36053) {
                                return false;
                            }

                            snapW = q;
                            snapH = r;
                        }

                        GL33C.glBindFramebuffer(36008, snapReadFbo);
                        GL33C.glFramebufferTexture2D(36008, 36064, 3553, i, 0);
                        GL33C.glBindFramebuffer(36009, snapFbo);
                        GL33C.glDisable(3089);
                        int s = renderTarget.height - p;
                        int t = renderTarget.height - o;
                        GL33C.glBlitFramebuffer(m, s, n, t, 0, 0, q, r, 16384, 9728);
                        GL33C.glBindFramebuffer(36008, snapReadFbo);
                        GL33C.glFramebufferTexture2D(36008, 36064, 3553, 0, 0);
                    }

                    snapX = m / k;
                    snapY = o / l;
                    snapGW = q / k;
                    snapGH = r / l;
                    return true;
                } else {
                    return false;
                }
            } else {
                return false;
            }
        }
    }

    public static void onWorldRendered() {
        if (resetRequested) {
            if (!CustomInventory.active()) {
                doReset();
                return;
            }

            resetRequested = false;
        }

        long l = System.nanoTime();
        if (l - wantBackdropNs <= 150000000L && !failedBackdrop && backFbo != 0) {
            Minecraft minecraft = Minecraft.getInstance();
            CustomInventory customInventory = CustomInventory.INSTANCE;
            if (customInventory != null) {
                try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                    RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
                    int i = RawFramebufferUtil.getColorTextureId(renderTarget);
                    if (i != 0) {
                        int j =
                                customInventory.blur()
                                        ? BackdropBlur.capture(
                                                i,
                                                renderTarget.width,
                                                renderTarget.height,
                                                customInventory.blurStrength())
                                        : 0;
                        if (shader == null) {
                            shader = new Shader("inventory", "backdrop");
                        }

                        if (vao == 0) {
                            vao = GL33C.glGenVertexArrays();
                            vbo = GL33C.glGenBuffers();
                            GL33C.glBindVertexArray(vao);
                            GL33C.glBindBuffer(34962, vbo);
                            GL33C.glBufferData(
                                    34962,
                                    new float[] {
                                        -1.0F, -1.0F, 0.0F, 3.0F, -1.0F, 0.0F, -1.0F, 3.0F, 0.0F
                                    },
                                    35044);
                            GL33C.glEnableVertexAttribArray(0);
                            GL33C.glVertexAttribPointer(0, 3, 5126, false, 12, 0L);
                        }

                        float f;
                        if (ghost) {
                            f = 1.0F - ease("Cubic", closeT(l));
                        } else if (animateOpen
                                && !"None".equals(customInventory.openAnimation())) {
                            f =
                                    ease(
                                            "Cubic",
                                            clamp01(
                                                    (float) (l - openStart)
                                                            / 1000000.0F
                                                            / Math.max(
                                                                    60.0F,
                                                                    customInventory.openTime()
                                                                            * 0.85F)));
                        } else {
                            f = 1.0F;
                        }

                        GL33C.glDisable(3042);
                        GL33C.glDisable(2929);
                        GL33C.glDisable(2884);
                        GL33C.glDisable(3089);
                        GL33C.glDisable(2960);
                        GL33C.glColorMask(true, true, true, true);

                        for (int k = 0; k < 2; k++) {
                            GL33C.glBindSampler(k, 0);
                        }

                        GL33C.glActiveTexture(33985);
                        GL33C.glBindTexture(3553, i);
                        GL33C.glActiveTexture(33984);
                        GL33C.glBindTexture(3553, j != 0 ? j : i);
                        shader.bind();
                        shader.setUniform1i("uBlur", 0);
                        shader.setUniform1i("uSharp", 1);
                        shader.setUniform1i("uHasBlur", j != 0 ? 1 : 0);
                        shader.setUniform1f("uTime", (float) ((l - START) / 1.0E9 % 3600.0));
                        shader.setUniform1f("uAmount", f);
                        shader.setUniform1f("uDim", customInventory.dim());
                        shader.setUniform1f("uVignette", customInventory.vignette());
                        shader.setUniform1f("uStrength", customInventory.shaderStrength());
                        shader.setUniform1f(
                                "uAspect",
                                (float) renderTarget.width / Math.max(1, renderTarget.height));
                        shader.setUniform2f(
                                "uTexel",
                                1.0F / Math.max(1, renderTarget.width),
                                1.0F / Math.max(1, renderTarget.height));
                        Shader shaderx = shader;
                        String string = "uStyle";

                        shaderx.setUniform1i(
                                string,
                                switch (customInventory.shader()) {
                                    case "Aurora" ->
                                            1;
                                    case "Nebula" ->
                                            2;
                                    case "Waves" ->
                                            3;
                                    case "Grain" ->
                                            4;
                                    default -> 0;
                                });
                        int p = accent(customInventory);
                        int q = ThemeColors.getAccent2Rgb();
                        shader.setUniform3f(
                                "uAccent",
                                (p >> 16 & 0xFF) / 255.0F,
                                (p >> 8 & 0xFF) / 255.0F,
                                (p & 0xFF) / 255.0F);
                        shader.setUniform3f(
                                "uAccent2",
                                (q >> 16 & 0xFF) / 255.0F,
                                (q >> 8 & 0xFF) / 255.0F,
                                (q & 0xFF) / 255.0F);
                        float g = (ghost ? ghostPanelX : left) / Math.max(1.0F, guiW);
                        float h =
                                (ghost ? ghostPanelX + ghostPanelW : left + imgW)
                                        / Math.max(1.0F, guiW);
                        float m = 1.0F - (ghost ? ghostPanelY : top) / Math.max(1.0F, guiH);
                        float n =
                                1.0F
                                        - (ghost ? ghostPanelY + ghostPanelH : top + imgH)
                                                / Math.max(1.0F, guiH);
                        shader.setUniform4f("uPanel", g, n, h, m);
                        float o = ghost ? 1.0F - closeT(l) : openT(l);
                        shader.setUniform1f(
                                "uShadow", customInventory.panelShadow() ? 0.55F * o * o : 0.0F);
                        GL33C.glBindVertexArray(vao);
                        GL33C.glBindFramebuffer(36160, backFbo);
                        GL33C.glViewport(0, 0, texW, texH);
                        shader.setUniform1i("uMode", 0);
                        GL33C.glDrawArrays(4, 0, 3);
                        if (wantCover && !ghost && coverFbo != 0) {
                            GL33C.glBindFramebuffer(36160, coverFbo);
                            shader.setUniform1i("uMode", 1);
                            shader.setUniform1f("uCover", coverAlpha);
                            GL33C.glDrawArrays(4, 0, 3);
                        }

                        GL33C.glBindVertexArray(0);
                        shader.unbind();
                        GL33C.glActiveTexture(33985);
                        GL33C.glBindTexture(3553, 0);
                        GL33C.glActiveTexture(33984);
                    }
                } catch (Throwable throwable) {
                    failedBackdrop = true;
                    Clarity.LOGGER.warn("[Clarity] Custom Inventory backdrop turned off", throwable);
                }
            }
        }
    }

    private static boolean ensureBackdropTargets() {
        if (failedBackdrop) {
            return false;
        }

        int i = Math.max(1, physW);
        int j = Math.max(1, physH);
        if (backFbo != 0 && texW == i && texH == j) {
            return true;
        }

        try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
            if (backTex == 0) {
                backTex = GL33C.glGenTextures();
                backFbo = GL33C.glGenFramebuffers();
            }

            if (!allocate(backTex, backFbo, i, j)) {
                failedBackdrop = true;
                return false;
            }

            if (coverTex != 0 && !allocate(coverTex, coverFbo, i, j)) {
                failedBackdrop = true;
                return false;
            }

            texW = i;
            texH = j;
            register(BACK_ID, backTex, i, j);
            if (coverTex != 0) {
                register(COVER_ID, coverTex, i, j);
            }

            return true;
        } catch (Throwable throwable) {
            failedBackdrop = true;
            return false;
        }
    }

    private static boolean ensureCoverTarget() {
        if (coverTex != 0 && texW > 0) {
            return true;
        }

        if (!ensureBackdropTargets()) {
            return false;
        }

        try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
            coverTex = GL33C.glGenTextures();
            coverFbo = GL33C.glGenFramebuffers();
            if (!allocate(coverTex, coverFbo, texW, texH)) {
                failedBackdrop = true;
                return false;
            } else {
                register(COVER_ID, coverTex, texW, texH);
                return true;
            }
        } catch (Throwable throwable) {
            failedBackdrop = true;
            return false;
        }
    }

    private static boolean allocate(int i, int j, int k, int l) {
        GL33C.glActiveTexture(33984);
        GL33C.glBindBuffer(35052, 0);
        GL33C.glBindTexture(3553, i);
        GL33C.glTexImage2D(3553, 0, 32856, k, l, 0, 6408, 5121, (ByteBuffer) null);
        GL33C.glTexParameteri(3553, 10241, 9728);
        GL33C.glTexParameteri(3553, 10240, 9728);
        GL33C.glTexParameteri(3553, 33085, 0);
        GL33C.glBindFramebuffer(36160, j);
        GL33C.glFramebufferTexture2D(36160, 36064, 3553, i, 0);
        boolean bl = GL33C.glCheckFramebufferStatus(36160) == 36053;
        if (bl) {
            GL33C.glDisable(3089);
            GL33C.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
            GL33C.glClear(16384);
        }

        return bl;
    }

    private static void register(Identifier identifier, int i, int j, int k) {
        GpuTexture gpuTexture = GlTextures.wrap("clarity-inventory", i, j, k);
        GpuTextureView gpuTextureView = RenderSystem.getDevice().createTextureView(gpuTexture);
        GpuSampler gpuSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
        Textures.register(identifier, new BridgeTexture(gpuTexture, gpuTextureView, gpuSampler));
    }

    private static void blitFull(
            GuiGraphicsExtractor guiGraphicsExtractor, Identifier identifier, int i, int j) {
        guiGraphicsExtractor.pose().pushMatrix();
        guiGraphicsExtractor.pose().scale(1.0F / gs, 1.0F / gs);
        guiGraphicsExtractor.blit(
                GuiPipeline.TEXTURED_PREMULTIPLIED_ALPHA,
                identifier,
                0,
                0,
                0.0F,
                j,
                i,
                j,
                i,
                -j,
                i,
                j);
        guiGraphicsExtractor.pose().popMatrix();
    }

    private static void beginLayer(Minecraft minecraft) {
        int i = Math.max(1, physW);
        int j = Math.max(1, physH);
        layerState = RawGlStateCapture.capture();
        if (vg == 0L) {
            vg = NanoVGGL3.nvgCreate(3);
            if (vg == 0L) {
                throw new IllegalStateException("nvgCreate failed");
            }
        }

        if (layer == null || layerW != i || layerH != j) {
            if (layer != null) {
                NanoVGGL3.nvgluDeleteFramebuffer(vg, layer);
            }

            if (ghostImg != 0) {
                NanoVG.nvgDeleteImage(vg, ghostImg);
                ghostImg = 0;
                ghostImgTex = 0;
            }

            layer = RawFramebufferUtil.createNvgFramebuffer(vg, i, j, 0);
            if (layer == null) {
                throw new IllegalStateException("nvgluCreateFramebuffer failed");
            }

            layerW = i;
            layerH = j;
            register(LAYER_ID, layer.texture(), i, j);
        }

        NanoVGGL3.nvgluBindFramebuffer(vg, layer);
        GL33C.glViewport(0, 0, i, j);
        GL33C.glDisable(3089);
        GL33C.glColorMask(true, true, true, true);
        GL33C.glStencilMask(255);
        GL33C.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
        GL33C.glClearStencil(0);
        GL33C.glClear(17408);
        GL33C.glDisable(2929);
        GL33C.glDisable(2884);
        GL33C.glBindBuffer(35052, 0);
        GL33C.glPixelStorei(3317, 1);
        GL33C.glPixelStorei(3314, 0);
        GL33C.glPixelStorei(3316, 0);
        GL33C.glPixelStorei(3315, 0);

        for (int k = 0; k < 4; k++) {
            GL33C.glBindSampler(k, 0);
        }

        GL33C.glActiveTexture(33984);
        NanoVG.nvgBeginFrame(vg, i, j, 1.0F);
        NanoVG.nvgSave(vg);
        NanoVG.nvgScale(vg, gs, gs);
    }

    private static void endLayer() {
        try {
            NanoVG.nvgRestore(vg);
            NanoVG.nvgEndFrame(vg);
        } finally {
            RawGlStateCapture rawGlStateCapture = layerState;
            layerState = null;
            if (rawGlStateCapture != null) {
                rawGlStateCapture.close();
            }
        }
    }

    private static void abortLayer() {
        try {
            if (vg != 0L) {
                NanoVG.nvgCancelFrame(vg);
            }
        } catch (Throwable throwable1) {
        }

        RawGlStateCapture rawGlStateCapture = layerState;
        layerState = null;
        if (rawGlStateCapture != null) {
            try {
                rawGlStateCapture.close();
            } catch (Throwable throwable) {
            }
        }
    }

    private static void rect(float f, float g, float h, float i, float j, int k) {
        NanoVG.nvgBeginPath(vg);
        if (j > 0.01F) {
            NanoVG.nvgRoundedRect(vg, f, g, h, i, j);
        } else {
            NanoVG.nvgRect(vg, f, g, h, i);
        }

        NanoVG.nvgFillColor(vg, rgba(k, C1));
        NanoVG.nvgFill(vg);
    }

    private static void stroke(float f, float g, float h, float i, float j, float k, int l) {
        NanoVG.nvgBeginPath(vg);
        NanoVG.nvgRoundedRect(vg, f, g, h, i, j);
        NanoVG.nvgStrokeWidth(vg, k);
        NanoVG.nvgStrokeColor(vg, rgba(l, C1));
        NanoVG.nvgStroke(vg);
    }

    private static NVGColor rgba(int i, NVGColor nVGColor) {
        return NanoVG.nvgRGBA(
                (byte) (i >> 16 & 0xFF),
                (byte) (i >> 8 & 0xFF),
                (byte) (i & 0xFF),
                (byte) (i >>> 24 & 0xFF),
                nVGColor);
    }

    private static NVGColor ClarityRgba(int i, float f, NVGColor nVGColor) {
        return rgba(argb(i, f), nVGColor);
    }

    private static int argb(int i, float f) {
        return Math.round(clamp01(f) * 255.0F) << 24 | i & 16777215;
    }

    private static int mix(int i, int j, float f) {
        int k = i >> 16 & 0xFF;
        int l = i >> 8 & 0xFF;
        int m = i & 0xFF;
        int n = j >> 16 & 0xFF;
        int o = j >> 8 & 0xFF;
        int p = j & 0xFF;
        return Math.round(k + (n - k) * f) << 16
                | Math.round(l + (o - l) * f) << 8
                | Math.round(m + (p - m) * f);
    }

    public static void reset() {
        ghost = false;
        openScreen = null;
        wantCover = false;
        resetRequested = true;
    }

    public static boolean needsCleanup() {
        return resetRequested;
    }

    private static void doReset() {
        resetRequested = false;
        HOVER.clear();
        failedGhost = false;
        failedLayer = false;
        failedBackdrop = false;

        try {
            if (vg != 0L) {
                if (ghostImg != 0) {
                    NanoVG.nvgDeleteImage(vg, ghostImg);
                }

                if (layer != null) {
                    NanoVGGL3.nvgluDeleteFramebuffer(vg, layer);
                }

                NanoVGGL3.nvgDelete(vg);
            }
        } catch (Throwable throwable1) {
        }

        vg = 0L;
        layer = null;
        layerH = 0;
        layerW = 0;
        ghostImg = 0;
        ghostImgTex = 0;

        try {
            if (backTex != 0) {
                GL33C.glDeleteTextures(backTex);
            }

            if (coverTex != 0) {
                GL33C.glDeleteTextures(coverTex);
            }

            if (snapTex != 0) {
                GL33C.glDeleteTextures(snapTex);
            }

            if (backFbo != 0) {
                GL33C.glDeleteFramebuffers(backFbo);
            }

            if (coverFbo != 0) {
                GL33C.glDeleteFramebuffers(coverFbo);
            }

            if (snapFbo != 0) {
                GL33C.glDeleteFramebuffers(snapFbo);
            }

            if (snapReadFbo != 0) {
                GL33C.glDeleteFramebuffers(snapReadFbo);
            }

            if (shader != null) {
                shader.delete();
            }

            if (vao != 0) {
                GL33C.glDeleteVertexArrays(vao);
            }

            if (vbo != 0) {
                GL33C.glDeleteBuffers(vbo);
            }
        } catch (Throwable throwable) {
        }

        snapReadFbo = 0;
        snapFbo = 0;
        coverFbo = 0;
        backFbo = 0;
        snapTex = 0;
        coverTex = 0;
        backTex = 0;
        snapH = 0;
        snapW = 0;
        texH = 0;
        texW = 0;
        shader = null;
        vbo = 0;
        vao = 0;
    }
}
