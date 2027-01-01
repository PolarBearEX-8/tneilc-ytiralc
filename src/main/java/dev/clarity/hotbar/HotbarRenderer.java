package dev.clarity.hotbar;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.nio.charset.StandardCharsets;
import dev.clarity.Clarity;
import dev.clarity.clickgui.NvgCanvas;
import dev.clarity.clickgui.RawGlState;
import dev.clarity.clickgui.Theme;
import dev.clarity.compat.BridgeTexture;
import dev.clarity.compat.GlTextures;
import dev.clarity.compat.Textures;
import dev.clarity.config.ClarityConfig;
import dev.clarity.modules.visual.CustomHotbar;
import dev.clarity.nvg.ClarityFonts;
import dev.clarity.nvg.HudLayout;
import dev.clarity.nvg.HudStyle;
import dev.clarity.render.GuiItems;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.render.Shader;
import dev.clarity.render.StreamProofOverlay;
import dev.clarity.render.glide.SlotMotion;
import dev.clarity.util.ThemeColors;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.nanovg.NVGLUFramebuffer;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.nanovg.NanoVGGL3;
import org.lwjgl.opengl.GL33C;

public final class HotbarRenderer {
    private static final Identifier TEX_ID =
            Identifier.fromNamespaceAndPath("clarity", "custom_hotbar");
    private static final HotbarState STATE = new HotbarState();
    private static final HotbarPainter PAINTER = new HotbarPainter();
    private static long vg;
    private static NvgCanvas canvas;
    private static NVGLUFramebuffer fb;
    private static int fbW;
    private static int fbH;
    private static boolean valid;
    private static boolean failed;
    private static int lastSig;
    private static int lastCfg = Integer.MIN_VALUE;
    private static int lastTheme;
    private static boolean pendingLate;
    private static boolean waypointsBroken;
    private static boolean fallbackLogged;
    private static int glideOx;
    private static int glideOy;
    private static boolean glideHide;
    private static boolean glideOffLeft;
    private static long glideNs;
    private static boolean deferPending;
    private static int deferGs;
    private static int deferW;
    private static int deferH;
    private static int deferOx;
    private static int deferOy;
    private static int shaderStyle;
    private static int accent2;
    private static float shaderIntensity = 0.6F;
    private static Shader dockShader;
    private static boolean shaderFailed;
    private static int sVao;
    private static int sVbo;
    private static final long START = System.nanoTime();

    private HotbarRenderer() {}

    public static void register() {
        HudElementRegistry.replaceElement(
                VanillaHudElements.HOTBAR,
                hudElement ->
                        guiGraphicsExtractor ->
                                hotbar(
                                        guiGraphicsExtractor,
                                        guiGraphicsExtractor.deltaTracker(),
                                        hudElement));

        for (Identifier identifier :
                new Identifier[] {
                    VanillaHudElements.HEALTH_BAR,
                    VanillaHudElements.ARMOR_BAR,
                    VanillaHudElements.FOOD_BAR,
                    VanillaHudElements.AIR_BAR,
                    VanillaHudElements.MOUNT_HEALTH
                }) {
            HudElementRegistry.replaceElement(
                    identifier,
                    hudElement ->
                            guiGraphicsExtractor -> {
                                if (!replacingStatus()) {
                                    hudElement.extractRenderState(guiGraphicsExtractor);
                                }
                            });
        }

        HudElementRegistry.replaceElement(
                VanillaHudElements.INFO_BAR,
                hudElement ->
                        guiGraphicsExtractor -> {
                            if (!replacingXp()) {
                                hudElement.extractRenderState(guiGraphicsExtractor);
                            }
                        });
        HudElementRegistry.replaceElement(
                VanillaHudElements.EXPERIENCE_LEVEL,
                hudElement ->
                        guiGraphicsExtractor -> {
                            if (!replacingXp()) {
                                hudElement.extractRenderState(guiGraphicsExtractor);
                            }

                            lateDraw(guiGraphicsExtractor, guiGraphicsExtractor.deltaTracker());
                        });
    }

    private static boolean on() {
        return !failed && CustomHotbar.active();
    }

    private static boolean hiding() {
        return StreamProofOverlay.hudSplitActive();
    }

    private static boolean underToolbar() {
        return HudLayout.isEditing() && !HudLayout.draggingElement();
    }

    private static boolean replacingStatus() {
        return on() && !hiding() && CustomHotbar.INSTANCE.statusBars();
    }

    private static boolean replacingXp() {
        if (on() && !hiding() && CustomHotbar.INSTANCE.experience()) {
            LocalPlayer localPlayer = Minecraft.getInstance().player;
            return localPlayer == null || !hasWaypoints(localPlayer);
        } else {
            return false;
        }
    }

    private static boolean hasWaypoints(LocalPlayer localPlayer) {
        if (waypointsBroken) {
            return false;
        }

        try {
            return localPlayer.connection.getWaypointManager().hasWaypoints();
        } catch (Throwable throwable) {
            waypointsBroken = true;
            return false;
        }
    }

    private static void hotbar(
            GuiGraphicsExtractor guiGraphicsExtractor,
            DeltaTracker deltaTracker,
            HudElement hudElement) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer localPlayer = minecraft.player;
        CustomHotbar customHotbar = CustomHotbar.INSTANCE;
        pendingLate = false;
        boolean bl = underToolbar();
        if (on() && localPlayer != null) {
            if (hiding()) {
                hudElement.extractRenderState(guiGraphicsExtractor);
                pendingLate = true;
            } else {
                boolean bl1 =
                        customHotbar.hotbar()
                                && !localPlayer.isSpectator()
                                && GuiItems.available()
                                && !underToolbar();
                boolean bl2 = customHotbar.statusBars();
                boolean bl3 = customHotbar.experience() && !hasWaypoints(localPlayer);
                if (!bl1 && !bl) {
                    hudElement.extractRenderState(guiGraphicsExtractor);
                }

                if (bl1 || bl2 || bl3) {
                    try {
                        draw(
                                guiGraphicsExtractor,
                                deltaTracker,
                                minecraft,
                                localPlayer,
                                customHotbar,
                                bl1,
                                bl2,
                                bl3);
                    } catch (Throwable throwable) {
                        failed = true;
                        Clarity.LOGGER.warn("[Clarity] Custom Hotbar disabled after an error", throwable);
                    }
                }
            }
        } else {
            if (!bl) {
                hudElement.extractRenderState(guiGraphicsExtractor);
            }
        }
    }

    public static void lateFallback(
            GuiGraphicsExtractor guiGraphicsExtractor, DeltaTracker deltaTracker) {
        if (pendingLate) {
            if (!fallbackLogged) {
                fallbackLogged = true;
                Clarity.LOGGER.info("[Clarity] Stream Proof: the EXPERIENCE_LEVEL HUD element didn't run this frame; drawing the custom hotbar at the end of the HUD instead");
            }

            lateDraw(guiGraphicsExtractor, deltaTracker);
        }
    }

    private static void lateDraw(
            GuiGraphicsExtractor guiGraphicsExtractor, DeltaTracker deltaTracker) {
        if (pendingLate) {
            pendingLate = false;
            Minecraft minecraft = Minecraft.getInstance();
            LocalPlayer localPlayer = minecraft.player;
            CustomHotbar customHotbar = CustomHotbar.INSTANCE;
            if (on() && localPlayer != null && hiding()) {
                boolean bl =
                        customHotbar.hotbar()
                                && !localPlayer.isSpectator()
                                && GuiItems.available()
                                && !underToolbar();
                boolean bl1 = customHotbar.statusBars();
                boolean bl2 = customHotbar.experience() && !hasWaypoints(localPlayer);
                if (bl || bl1 || bl2) {
                    try {
                        draw(
                                guiGraphicsExtractor,
                                deltaTracker,
                                minecraft,
                                localPlayer,
                                customHotbar,
                                bl,
                                bl1,
                                bl2,
                                true);
                    } catch (Throwable throwable) {
                        failed = true;
                        Clarity.LOGGER.warn("[Clarity] Custom Hotbar disabled after an error", throwable);
                    }
                }
            }
        }
    }

    private static void draw(
            GuiGraphicsExtractor guiGraphicsExtractor,
            DeltaTracker deltaTracker,
            Minecraft minecraft,
            LocalPlayer localPlayer,
            CustomHotbar customHotbar,
            boolean bl,
            boolean bl1,
            boolean bl2) {
        draw(
                guiGraphicsExtractor,
                deltaTracker,
                minecraft,
                localPlayer,
                customHotbar,
                bl,
                bl1,
                bl2,
                false);
    }

    private static void draw(
            GuiGraphicsExtractor guiGraphicsExtractor,
            DeltaTracker deltaTracker,
            Minecraft minecraft,
            LocalPlayer localPlayer,
            CustomHotbar customHotbar,
            boolean bl,
            boolean bl1,
            boolean bl2,
            boolean bl3) {
        float f = deltaTracker.getGameTimeDeltaPartialTick(true);
        int i = Math.max(1, Math.round(minecraft.getWindow().getGuiScale()));
        int j = minecraft.getWindow().getGuiScaledWidth();
        int k = minecraft.getWindow().getGuiScaledHeight();
        if (bl) {
            glideOx = j / 2 - 130;
            glideOy = k - 64 + (bl3 ? 2 : 0);
            glideHide = bl3;
            glideOffLeft = localPlayer.getMainArm() == HumanoidArm.RIGHT;
            glideNs = System.nanoTime();
        }

        fill(minecraft, localPlayer, f, bl, bl1, bl2);
        applySettings(customHotbar);
        PAINTER.update(STATE, System.nanoTime());
        int l = STATE.signature() * 31 + lastCfg * 17 + lastTheme;
        int m = 260 * i;
        int n = 64 * i * 2;
        int o = j / 2 - 130;
        int p = k - 64 + (bl3 ? 2 : 0);
        if (bl3) {
            ensure(minecraft, m, n);
            deferGs = i;
            deferW = m;
            deferH = n;
            deferOx = o;
            deferOy = p;
            deferPending = true;
        } else if (!valid
                || l != lastSig
                || PAINTER.animating()
                || shaderStyle != 0 && STATE.hotbar
                || m != fbW
                || n != fbH) {
            redraw(minecraft, i, m, n, false, o, p);
            lastSig = l;
        }

        int q = 64 * i;
        blitLayer(guiGraphicsExtractor, i, o, p, fbH, q);
        if (bl) {
            Inventory inventory = localPlayer.getInventory();
            int r = p + HotbarPainter.itemY();

            for (int s = 0; s < 9; s++) {
                ItemStack itemStack = SlotMotion.shownHud(s, inventory.getItem(s));
                if (!itemStack.isEmpty()) {
                    item(
                            guiGraphicsExtractor,
                            localPlayer,
                            itemStack,
                            o + HotbarPainter.slotItemX(s),
                            r,
                            s + 1,
                            f);
                }
            }

            ItemStack itemStack1 = SlotMotion.shownHud(40, localPlayer.getOffhandItem());
            if (!itemStack1.isEmpty()) {
                item(
                        guiGraphicsExtractor,
                        localPlayer,
                        itemStack1,
                        o
                                + HotbarPainter.offhandItemX(STATE.offhandLeft)
                                + (bl3 ? (STATE.offhandLeft ? -1 : 1) : 0),
                        r,
                        10,
                        f);
            }

            blitLayer(guiGraphicsExtractor, i, o, p, q, q);
            SlotMotion.drawHud(guiGraphicsExtractor);
        }
    }

    public static boolean slotsRecent() {
        return glideNs != 0L && System.nanoTime() - glideNs < 100000000L;
    }

    public static float slotItemX(int i) {
        return glideOx + HotbarPainter.slotItemX(i);
    }

    public static float slotItemY() {
        return glideOy + HotbarPainter.itemY();
    }

    public static float offhandItemX() {
        return glideOx
                + HotbarPainter.offhandItemX(glideOffLeft)
                + (glideHide ? (glideOffLeft ? -1 : 1) : 0);
    }

    private static void blitLayer(
            GuiGraphicsExtractor guiGraphicsExtractor, int i, int j, int k, int l, int m) {
        guiGraphicsExtractor.pose().pushMatrix();
        guiGraphicsExtractor.pose().scale(1.0F / i, 1.0F / i);
        guiGraphicsExtractor.blit(
                GuiPipeline.TEXTURED_PREMULTIPLIED_ALPHA,
                TEX_ID,
                j * i,
                k * i,
                0.0F,
                l,
                fbW,
                m,
                fbW,
                -m,
                fbW,
                fbH);
        guiGraphicsExtractor.pose().popMatrix();
    }

    private static void item(
            GuiGraphicsExtractor guiGraphicsExtractor,
            LivingEntity livingEntity,
            ItemStack itemStack,
            int i,
            int j,
            int k,
            float f) {
        float g = itemStack.getPopTime() - f;
        boolean bl = g > 0.0F;
        if (bl) {
            float h = 1.0F + g / 5.0F;
            guiGraphicsExtractor.pose().pushMatrix();
            guiGraphicsExtractor.pose().translate(i + 8.0F, j + 12.0F);
            guiGraphicsExtractor.pose().scale(1.0F / h, (h + 1.0F) / 2.0F);
            guiGraphicsExtractor.pose().translate(-(i + 8.0F), -(j + 12.0F));
        }

        try {
            GuiItems.draw(guiGraphicsExtractor, livingEntity, itemStack, i, j, k);
        } finally {
            if (bl) {
                guiGraphicsExtractor.pose().popMatrix();
            }
        }
    }

    private static void fill(
            Minecraft minecraft,
            LocalPlayer localPlayer,
            float f,
            boolean bl,
            boolean bl1,
            boolean bl2) {
        HotbarState hotbarState = STATE;
        hotbarState.hotbar = bl;
        hotbarState.status = bl1;
        hotbarState.experience = bl2;
        if (bl) {
            Inventory inventory = localPlayer.getInventory();
            hotbarState.selected = Math.floorMod(inventory.getSelectedSlot(), 9);

            for (int i = 0; i < 9; i++) {
                slot(
                        hotbarState.slots[i],
                        SlotMotion.shownHud(i, inventory.getItem(i)),
                        localPlayer,
                        f);
            }

            ItemStack itemStack = localPlayer.getOffhandItem();
            slot(hotbarState.offhand, SlotMotion.shownHud(40, itemStack), localPlayer, f);
            if (!itemStack.isEmpty()) {
                hotbarState.offhand.present = true;
            }

            hotbarState.offhandLeft = localPlayer.getMainArm() == HumanoidArm.RIGHT;
        } else {
            hotbarState.clearSlots();
        }

        hotbarState.survival = minecraft.gameMode != null && minecraft.gameMode.canHurtPlayer();
        hotbarState.hasXp = minecraft.gameMode != null && minecraft.gameMode.hasExperience();
        hotbarState.health = localPlayer.getHealth();
        hotbarState.maxHealth = Math.max(localPlayer.getMaxHealth(), localPlayer.getHealth());
        hotbarState.absorption = localPlayer.getAbsorptionAmount();
        hotbarState.poison = localPlayer.hasEffect(MobEffects.POISON);
        hotbarState.wither = localPlayer.hasEffect(MobEffects.WITHER);
        hotbarState.regen = localPlayer.hasEffect(MobEffects.REGENERATION);
        hotbarState.hungerEffect = localPlayer.hasEffect(MobEffects.HUNGER);
        hotbarState.frozen = localPlayer.isFullyFrozen();
        hotbarState.hardcore =
                minecraft.level != null && minecraft.level.getLevelData().isHardcore();
        hotbarState.armor = localPlayer.getArmorValue();
        FoodData foodData = localPlayer.getFoodData();
        hotbarState.food = foodData.getFoodLevel();
        hotbarState.saturation = foodData.getSaturationLevel();
        hotbarState.maxAir = localPlayer.getMaxAirSupply();
        hotbarState.air = Math.min(localPlayer.getAirSupply(), hotbarState.maxAir);
        hotbarState.airShown =
                localPlayer.isEyeInFluid(FluidTags.WATER) || hotbarState.air < hotbarState.maxAir;
        hotbarState.xp = localPlayer.experienceProgress;
        hotbarState.level = localPlayer.experienceLevel;
        if (localPlayer.getVehicle() instanceof LivingEntity livingEntity
                && livingEntity.showVehicleHealth()) {
            hotbarState.mount = true;
            hotbarState.mountHealth = livingEntity.getHealth();
            hotbarState.mountMax = livingEntity.getMaxHealth();
        } else {
            hotbarState.mount = false;
            hotbarState.mountHealth = hotbarState.mountMax = 0.0F;
        }

        hotbarState.jump = localPlayer.jumpableVehicle() != null;
        hotbarState.jumpScale = hotbarState.jump ? localPlayer.getJumpRidingScale() : 0.0F;
    }

    private static void slot(
            HotbarState.Slot slot, ItemStack itemStack, LocalPlayer localPlayer, float f) {
        if (itemStack.isEmpty()) {
            slot.present = false;
            slot.count = 0;
            slot.bar = -1.0F;
            slot.cooldown = 0.0F;
        } else {
            slot.present = true;
            slot.count = itemStack.getCount();
            if (itemStack.isBarVisible()) {
                slot.bar = Math.min(1.0F, itemStack.getBarWidth() / 13.0F);
                slot.barColor = itemStack.getBarColor();
            } else {
                slot.bar = -1.0F;
            }

            slot.cooldown = localPlayer.getCooldowns().getCooldownPercent(itemStack, f);
        }
    }

    private static void applySettings(CustomHotbar customHotbar) {
        int i = ClarityConfig.valuesHash("Custom Hotbar") * 31 + ClarityConfig.valuesHash("HUD");
        int j =
                customHotbar.themeColors()
                        ? ThemeColors.getAccentRgb()
                        : Theme.hex(customHotbar.accent(), 8037111);
        int k = ThemeColors.getSurfaceRgb();
        int l = j * 31 + k;
        if (i != lastCfg || l != lastTheme) {
            lastCfg = i;
            lastTheme = l;
            HotbarPainter hotbarPainter = PAINTER;
            hotbarPainter.icons = "Icons".equals(customHotbar.style());
            hotbarPainter.accent = 0xFF000000 | j;
            hotbarPainter.surface = 0xFF000000 | k;
            hotbarPainter.bgOpacity = Math.max(0.0F, Math.min(1.0F, customHotbar.bgOpacity()));
            hotbarPainter.rounding = Math.max(0.0F, customHotbar.rounding());
            hotbarPainter.islands = HudStyle.islands();
            hotbarPainter.font = hotbarPainter.islands ? HudStyle.fontFamily() : "Inter";
            if (hotbarPainter.islands) {
                hotbarPainter.surface = 0xFF000000 | HudStyle.surface();
                hotbarPainter.bgOpacity = HudStyle.opacity();
            }

            hotbarPainter.slotNumbers = customHotbar.slotNumbers();
            hotbarPainter.numbers = customHotbar.numbers();
            hotbarPainter.trail = customHotbar.damageTrail();
            hotbarPainter.pulse = customHotbar.lowPulse();
            hotbarPainter.smooth = customHotbar.smooth();
            hotbarPainter.healthCol = 0xFF000000 | Theme.hex(customHotbar.healthColor(), 16731486);
            hotbarPainter.absorbCol = 0xFF000000 | Theme.hex(customHotbar.absorbColor(), 16763200);
            hotbarPainter.hungerCol = 0xFF000000 | Theme.hex(customHotbar.hungerColor(), 15901498);
            hotbarPainter.armorCol = 0xFF000000 | Theme.hex(customHotbar.armorColor(), 11125992);
            hotbarPainter.airCol = 0xFF000000 | Theme.hex(customHotbar.airColor(), 6015231);
            hotbarPainter.xpCol = 0xFF000000 | Theme.hex(customHotbar.xpColor(), 8184667);

            shaderStyle =
                    switch (hotbarPainter.islands ? "None" : customHotbar.shader()) {
                        case "Flow" ->
                                1;
                        case "Aurora" ->
                                2;
                        case "Shimmer" ->
                                3;
                        case "Edge Light" ->
                                4;
                        default -> 0;
                    };
            shaderIntensity = Math.max(0.0F, Math.min(1.0F, customHotbar.shaderIntensity()));
            accent2 = customHotbar.themeColors() ? ThemeColors.getAccent2Rgb() : j;
        }
    }

    public static boolean hasDeferred() {
        return deferPending;
    }

    public static void dropDeferred() {
        deferPending = false;
    }

    public static void renderDeferred() {
        if (deferPending) {
            deferPending = false;
            Minecraft minecraft = Minecraft.getInstance();

            try {
                redraw(minecraft, deferGs, deferW, deferH, true, deferOx, deferOy);
            } catch (Throwable throwable) {
                failed = true;
                throw throwable;
            }
        }
    }

    private static void patchWorld(Minecraft minecraft, int i, int j, int k) {
        short s = 130;
        byte b = 64;
        if (STATE.hotbar) {
            patchRect(minecraft, i, j, k, s - 122, b - 26, s + 122, b - 2);
        }

        if (STATE.status) {
            patchRect(minecraft, i, j, k, s - 96, 0, s + 96, b - 32);
        }

        if (PAINTER.islands && (STATE.status || STATE.experience)) {
            patchRect(minecraft, i, j, k, s - 96, 0, s + 96, b - 26);
        }

        if (STATE.experience) {
            patchRect(minecraft, i, j, k, s - 96, b - 32, s + 96, b - 26);
            patchRect(minecraft, i, j, k, s - 10, b - 40, s + 10, b - 32);
        }
    }

    private static void patchRect(
            Minecraft minecraft, int i, int j, int k, int l, int m, int n, int o) {
        int p = minecraft.getWindow().getWidth();
        int q = minecraft.getWindow().getHeight();
        int r = Math.max(1, minecraft.getWindow().getGuiScaledWidth());
        int s = Math.max(1, minecraft.getWindow().getGuiScaledHeight());
        int t = Math.max(0, Math.round((float) (j + l) * p / r));
        int u = Math.min(p, Math.round((float) (j + n) * p / r));
        int v = Math.min(q, q - Math.round((float) (k + m) * q / s));
        int w = Math.max(0, q - Math.round((float) (k + o) * q / s));
        StreamProofOverlay.copyWorldPatch(
                fb.fbo(), l * i, fbH - o * i, n * i, fbH - m * i, t, w, u, v);
    }

    public static void blankForCapture() {
        if (fb != null && vg != 0L) {
            try (RawGlState rawGlState = RawGlState.capture()) {
                NanoVGGL3.nvgluBindFramebuffer(vg, fb);
                GL33C.glViewport(0, 0, fbW, fbH);
                GL33C.glDisable(3089);
                GL33C.glColorMask(true, true, true, true);
                GL33C.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
                GL33C.glClear(16384);
            }

            valid = false;
        }
    }

    private static void redraw(Minecraft minecraft, int i, int j, int k, boolean bl, int l, int m) {
        ensure(minecraft, j, k);
        canvas.setFontFamily(PAINTER.font);

        try (RawGlState rawGlState = RawGlState.capture()) {
            NanoVGGL3.nvgluBindFramebuffer(vg, fb);
            GL33C.glViewport(0, 0, fbW, fbH);
            GL33C.glDisable(3089);
            GL33C.glDisable(2929);
            GL33C.glColorMask(true, true, true, true);
            GL33C.glStencilMask(255);
            GL33C.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
            GL33C.glClearStencil(0);
            GL33C.glClear(17408);
            GL33C.glBindBuffer(35052, 0);
            GL33C.glPixelStorei(3317, 1);
            GL33C.glPixelStorei(3314, 0);
            GL33C.glPixelStorei(3316, 0);
            GL33C.glPixelStorei(3315, 0);
            GL33C.glBindSampler(0, 0);
            if (bl) {
                patchWorld(minecraft, i, l, m);
                NanoVGGL3.nvgluBindFramebuffer(vg, fb);
                GL33C.glViewport(0, 0, fbW, fbH);
            }

            if (shaderStyle != 0 && STATE.hotbar) {
                NanoVG.nvgBeginFrame(vg, fbW, fbH, 1.0F);
                canvas.begin(fbW, fbH);
                NanoVG.nvgSave(vg);
                NanoVG.nvgScale(vg, i, i);
                PAINTER.panels(canvas, STATE);
                NanoVG.nvgRestore(vg);
                NanoVG.nvgEndFrame(vg);
                drawShader(i);
                NanoVG.nvgBeginFrame(vg, fbW, fbH, 1.0F);
                canvas.begin(fbW, fbH);
                NanoVG.nvgSave(vg);
                NanoVG.nvgScale(vg, i, i);
            } else {
                NanoVG.nvgBeginFrame(vg, fbW, fbH, 1.0F);
                canvas.begin(fbW, fbH);
                NanoVG.nvgSave(vg);
                NanoVG.nvgScale(vg, i, i);
                PAINTER.panels(canvas, STATE);
            }

            PAINTER.base(canvas, STATE);
            NanoVG.nvgTranslate(vg, 0.0F, 64.0F);
            PAINTER.over(canvas, STATE);
            NanoVG.nvgRestore(vg);
            NanoVG.nvgEndFrame(vg);
        }

        valid = true;
    }

    private static void drawShader(int i) {
        if (!shaderFailed) {
            try {
                if (dockShader == null) {
                    dockShader = new Shader("hotbar", "dock");
                }
            } catch (Throwable throwable) {
                shaderFailed = true;
                Clarity.LOGGER.warn("[Clarity] Custom Hotbar shader failed to compile", throwable);
                return;
            }

            int j = 64 * i;
            GL33C.glViewport(0, fbH - j, fbW, j);
            GL33C.glDisable(2929);
            GL33C.glDisable(2884);
            GL33C.glDisable(2960);
            GL33C.glDisable(3089);
            GL33C.glEnable(3042);
            GL33C.glBlendFunc(1, 771);
            dockShader.bind();
            float[] f = HotbarPainter.shaderRects(STATE);
            dockShader.setUniform4f("uRect0", f[0], f[1], f[2], f[3]);
            dockShader.setUniform4f("uRect1", f[4], f[5], f[6], f[7]);
            dockShader.setUniform1f("uRadius", PAINTER.rounding);
            dockShader.setUniform1f("uScale", i);
            dockShader.setUniform1f("uFbH", fbH);
            dockShader.setUniform1f(
                    "uTime", (float) (System.nanoTime() - START) / 1.0E9F % 3600.0F);
            int k = PAINTER.accent;
            int l = accent2;
            dockShader.setUniform3f(
                    "uAccent",
                    (k >> 16 & 0xFF) / 255.0F,
                    (k >> 8 & 0xFF) / 255.0F,
                    (k & 0xFF) / 255.0F);
            dockShader.setUniform3f(
                    "uAccent2",
                    (l >> 16 & 0xFF) / 255.0F,
                    (l >> 8 & 0xFF) / 255.0F,
                    (l & 0xFF) / 255.0F);
            dockShader.setUniform1f("uIntensity", shaderIntensity);
            dockShader.setUniform1i("uStyle", shaderStyle);
            if (sVao == 0) {
                sVao = GL33C.glGenVertexArrays();
                sVbo = GL33C.glGenBuffers();
                GL33C.glBindVertexArray(sVao);
                GL33C.glBindBuffer(34962, sVbo);
                GL33C.glBufferData(
                        34962,
                        new float[] {-1.0F, -1.0F, 0.0F, 3.0F, -1.0F, 0.0F, -1.0F, 3.0F, 0.0F},
                        35044);
                GL33C.glEnableVertexAttribArray(0);
                GL33C.glVertexAttribPointer(0, 3, 5126, false, 12, 0L);
            }

            GL33C.glBindVertexArray(sVao);
            GL33C.glDrawArrays(4, 0, 3);
            GL33C.glBindVertexArray(0);
            dockShader.unbind();
            GL33C.glViewport(0, 0, fbW, fbH);
        }
    }

    private static void ensure(Minecraft minecraft, int i, int j) {
        if (vg == 0L) {
            vg = NanoVGGL3.nvgCreate(3);
            if (vg == 0L) {
                throw new IllegalStateException("nvgCreate failed");
            }

            ClarityFonts.loadInto(vg);
            canvas = new NvgCanvas(vg);
            canvas.setCrisp(true);
        }

        if (fb == null || fbW != i || fbH != j) {
            if (fb != null) {
                NanoVGGL3.nvgluDeleteFramebuffer(vg, fb);
                fb = null;
            }

            fb = RawFramebufferUtil.createNvgFramebuffer(vg, i, j, 0);
            if (fb == null) {
                throw new IllegalStateException("nvgluCreateFramebuffer failed");
            }

            fbW = i;
            fbH = j;
            valid = false;
            GpuTexture gpuTexture = GlTextures.wrap("clarity-custom-hotbar", fb.texture(), fbW, fbH);
            GpuTextureView gpuTextureView = RenderSystem.getDevice().createTextureView(gpuTexture);
            GpuSampler gpuSampler =
                    RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
            Textures.register(TEX_ID, new BridgeTexture(gpuTexture, gpuTextureView, gpuSampler));
        }
    }

    public static void dispose() {
        if (dockShader != null) {
            dockShader.delete();
            dockShader = null;
        }

        if (sVao != 0) {
            GL33C.glDeleteVertexArrays(sVao);
            GL33C.glDeleteBuffers(sVbo);
            sVbo = 0;
            sVao = 0;
        }

        if (vg != 0L) {
            if (fb != null) {
                NanoVGGL3.nvgluDeleteFramebuffer(vg, fb);
                fb = null;
            }

            NanoVGGL3.nvgDelete(vg);
            vg = 0L;
        }

        valid = false;
    }
}
