package dev.clarity.hotbar;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import dev.clarity.clickgui.Canvas;

public final class HotbarPainter {
    public static final int RW = 260;
    public static final int RH = 64;
    public static final int CX = 130;
    private static final float DOCK_X = 39.0F;
    private static final float DOCK_W = 182.0F;
    private static final float DOCK_H = 22.0F;
    private static final float DOCK_Y = 40.0F;
    private static final float TILE = 18.0F;
    private static final float TILE_Y = 42.0F;
    public boolean islands = false;
    public String font = "Inter";
    public boolean icons = false;
    public int accent = -8740105;
    public int surface = -15328474;
    public float bgOpacity = 0.72F;
    public float rounding = 5.0F;
    public boolean slotNumbers = false;
    public boolean numbers = true;
    public boolean trail = true;
    public boolean pulse = true;
    public boolean smooth = true;
    public int healthCol = -45730;
    public int absorbCol = -14016;
    public int hungerCol = -875718;
    public int armorCol = -5651224;
    public int airCol = -10761985;
    public int xpCol = -8592549;
    public int mountCol = -1538214;
    private float time;
    private long lastNanos;
    private float selX = 0.0F;
    private int lastSelected = -1;
    private int selTo;
    private float selFrom;
    private long selStart;
    private int selFrames;
    private float dispHealth = -1.0F;
    private float trailHealth = -1.0F;
    private float trailHold;
    private float healFlash;
    private float lastHealth = -1.0F;
    private float dispAbs = -1.0F;
    private float dispFood = -1.0F;
    private float dispSat = -1.0F;
    private float dispXp = -1.0F;
    private float dispAir = -1.0F;
    private float dispMount = -1.0F;
    private float trailMount = -1.0F;
    private float armorA;
    private float airA;
    private float mountA;
    private float jumpA;
    private int lastLevel = -1;
    private float levelFlash;
    private boolean animating = true;
    private boolean unsettled;
    private boolean fading;
    private static final int SELECTED = -12698044;
    private static final float RING_D = 17.0F;
    private static final float RING_PAD = 1.75F;
    private static final float RING_GAP = 2.0F;
    private static final float BAR_W = 85.0F;
    private static final float BAR_H = 4.0F;
    private static final float BAR_Y = 30.5F;
    private static final float LABEL_Y = 26.0F;
    private static final float L_X = 39.0F;
    private static final float R_X = 136.0F;
    static final float[] HEART;
    static final float[] HEART_SHADE;
    static final float[] SHIELD;
    static final float[] SHIELD_HI;
    static final float[] MEAT;
    static final float[] MEAT_SHADE;

    public static int slotItemX(int i) {
        return 42 + 20 * i;
    }

    public static int itemY() {
        return 43;
    }

    public static int offhandItemX(boolean bl) {
        return bl ? 14 : 230;
    }

    private static float tileX(float f) {
        return 41.0F + 20.0F * f;
    }

    public void update(HotbarState hotbarState, long l) {
        float f = this.lastNanos == 0L ? 0.016F : (float) (l - this.lastNanos) / 1.0E9F;
        if (!(f > 0.0F) || Float.isInfinite(f)) {
            f = 0.016666668F;
        }

        f = Math.min(0.1F, f);
        this.lastNanos = l;
        this.time += f;
        boolean bl = false;
        int i = Math.max(0, Math.min(8, hotbarState.selected));
        if (this.lastSelected < 0 || !this.smooth) {
            this.lastSelected = i;
            this.selFrom = i;
            this.selTo = i;
            this.selStart = l;
        } else if (i != this.selTo) {
            this.selFrom = this.selX;
            this.selTo = i;
            this.selStart = l;
            this.lastSelected = i;
            this.selFrames = 0;
        }

        this.selFrames++;
        float g = Math.max(0.0F, Math.min(1.0F, (float) (l - this.selStart) / 1.4E8F));
        if (this.selFrames > 60) {
            g = 1.0F;
        }

        float h = 1.0F - (1.0F - g) * (1.0F - g) * (1.0F - g);
        this.selX = Math.max(0.0F, Math.min(8.0F, this.selFrom + (this.selTo - this.selFrom) * h));
        if (Float.isNaN(this.selX)) {
            this.selX = i;
        }

        if (g < 1.0F) {
            bl = true;
        } else {
            this.selX = i;
        }

        float j = hotbarState.health;
        if (this.dispHealth < 0.0F || !this.smooth) {
            this.dispHealth = j;
            this.trailHealth = j;
        }

        if (this.lastHealth >= 0.0F && j > this.lastHealth + 0.49F) {
            this.healFlash = 1.0F;
        }

        if (this.lastHealth >= 0.0F && j < this.lastHealth - 0.01F) {
            this.trailHold = 0.38F;
        }

        this.lastHealth = j;
        if (j < this.dispHealth) {
            this.dispHealth = j;
        } else {
            this.dispHealth = approach(this.dispHealth, j, f, 12.0F);
        }

        if (this.trailHealth < this.dispHealth || !this.trail) {
            this.trailHealth = this.dispHealth;
        } else if (this.trailHold > 0.0F) {
            this.trailHold -= f;
        } else {
            this.trailHealth = approach(this.trailHealth, this.dispHealth, f, 5.0F);
        }

        if (!(Math.abs(this.dispHealth - j) > 0.01F)
                && !(this.trailHealth - this.dispHealth > 0.02F)
                && !(this.trailHold > 0.0F)) {
            this.dispHealth = j;
            this.trailHealth = j;
        } else {
            bl = true;
        }

        if (this.healFlash > 0.0F) {
            this.healFlash = Math.max(0.0F, this.healFlash - f * 2.2F);
            bl = true;
        }

        this.dispAbs = this.settle(this.dispAbs, hotbarState.absorption, f, 12.0F, 0.01F);
        this.dispFood = this.settle(this.dispFood, hotbarState.food, f, 10.0F, 0.01F);
        this.dispSat = this.settle(this.dispSat, hotbarState.saturation, f, 10.0F, 0.01F);
        this.dispAir = this.settle(this.dispAir, hotbarState.air, f, 14.0F, 0.5F);
        this.dispMount =
                this.settle(
                        this.dispMount,
                        hotbarState.mount ? hotbarState.mountHealth : 0.0F,
                        f,
                        12.0F,
                        0.01F);
        if (!(this.trailMount < this.dispMount) && this.trail) {
            this.trailMount = approach(this.trailMount, this.dispMount, f, 5.0F);
        } else {
            this.trailMount = this.dispMount;
        }

        if (hotbarState.level != this.lastLevel) {
            if (this.lastLevel >= 0 && hotbarState.level > this.lastLevel) {
                this.levelFlash = 1.0F;
            }

            this.dispXp =
                    hotbarState.level > this.lastLevel && this.lastLevel >= 0
                            ? 0.0F
                            : hotbarState.xp;
            this.lastLevel = hotbarState.level;
        }

        this.dispXp = this.settle(this.dispXp, hotbarState.xp, f, 9.0F, 0.0015F);
        if (this.levelFlash > 0.0F) {
            this.levelFlash = Math.max(0.0F, this.levelFlash - f * 1.6F);
            bl = true;
        }

        bl |= this.unsettled;
        this.unsettled = false;
        this.armorA = this.fade(this.armorA, hotbarState.armor > 0, f);
        this.airA = this.fade(this.airA, hotbarState.airShown, f);
        this.mountA = this.fade(this.mountA, hotbarState.mount, f);
        this.jumpA = this.fade(this.jumpA, hotbarState.jump, f);
        bl |= this.fading;
        this.fading = false;
        if (this.trailMount - this.dispMount > 0.02F) {
            bl = true;
        }

        if (hotbarState.status && hotbarState.survival) {
            if (this.pulse && lowHealth(hotbarState)) {
                bl = true;
            }

            if (hotbarState.regen) {
                bl = true;
            }
        }

        this.animating = bl;
    }

    public boolean animating() {
        return this.animating;
    }

    private float settle(float f, float g, float h, float i, float j) {
        if (!(f < 0.0F) && this.smooth) {
            float k = approach(f, g, h, i);
            if (Math.abs(k - g) <= j) {
                return g;
            }

            this.unsettled = true;
            return k;
        } else {
            return g;
        }
    }

    private float fade(float f, boolean bl, float g) {
        float h = bl ? 1.0F : 0.0F;
        if (!this.smooth) {
            return h;
        }

        float i = approach(f, h, g, 10.0F);
        if (Math.abs(i - h) < 0.004F) {
            return h;
        }

        this.fading = true;
        return i;
    }

    private static float approach(float f, float g, float h, float i) {
        float j = 1.0F - (float) Math.exp(-h * i);
        if (!(j >= 0.0F)) {
            j = 0.0F;
        }

        if (j > 1.0F) {
            j = 1.0F;
        }

        float k = f + (g - f) * j;
        return Float.isNaN(k) ? g : k;
    }

    private static boolean lowHealth(HotbarState hotbarState) {
        return hotbarState.health > 0.0F
                && (hotbarState.health <= 4.0F
                        || hotbarState.health / Math.max(1.0F, hotbarState.maxHealth) <= 0.2F);
    }

    public void panels(Canvas canvas, HotbarState hotbarState) {
        if (hotbarState.hotbar) {
            if (this.islands) {
                canvas.rect(38.0F, 39.0F, 184.0F, 24.0F, 12.0F, a(this.surface, this.bgOpacity));
                if (hotbarState.offhand.present) {
                    canvas.circle(
                            offhandBoxX(hotbarState.offhandLeft) + 11.0F,
                            51.0F,
                            12.0F,
                            a(this.surface, this.bgOpacity));
                }
            } else {
                this.panel(canvas, 39.0F, 40.0F, 182.0F, 22.0F, this.rounding);
                if (hotbarState.offhand.present) {
                    this.panel(
                            canvas,
                            offhandBoxX(hotbarState.offhandLeft),
                            40.0F,
                            22.0F,
                            22.0F,
                            this.rounding);
                }
            }
        }
    }

    public void base(Canvas canvas, HotbarState hotbarState) {
        if (!this.islands) {
            if (hotbarState.hotbar) {
                this.drawSlots(canvas, hotbarState);
            }

            if (hotbarState.status && hotbarState.survival) {
                if (this.icons) {
                    this.drawIconStatus(canvas, hotbarState);
                } else {
                    this.drawBarStatus(canvas, hotbarState);
                }
            }

            if (hotbarState.experience) {
                this.drawXp(canvas, hotbarState);
            }
        } else {
            if (hotbarState.hotbar) {
                canvas.circle(tileX(this.selX) + 9.0F, 51.0F, 10.0F, -12698044);
                if (this.slotNumbers) {
                    for (int i = 0; i < 9; i++) {
                        canvas.text(
                                "inter-med",
                                4.4F,
                                tileX(i) + 1.8F,
                                47.0F,
                                65,
                                a(-1, i == hotbarState.selected ? 0.6F : 0.3F),
                                String.valueOf(i + 1));
                    }
                }
            }

            this.drawRings(canvas, hotbarState);
        }
    }

    public static float[] shaderRects(HotbarState hotbarState) {
        return new float[] {
            39.0F,
            40.0F,
            182.0F,
            22.0F,
            offhandBoxX(hotbarState.offhandLeft),
            40.0F,
            hotbarState.hotbar && hotbarState.offhand.present ? 22.0F : 0.0F,
            22.0F
        };
    }

    private static float offhandBoxX(boolean bl) {
        return bl ? 11.0F : 227.0F;
    }

    private void drawRings(Canvas canvas, HotbarState hotbarState) {
        ArrayList<HotbarPainter.Dial> arrayList = new ArrayList<>(6);
        if (hotbarState.status && hotbarState.survival) {
            float f = Math.max(1.0F, hotbarState.maxHealth);
            int i = this.healthColour(hotbarState);
            if (this.pulse && lowHealth(hotbarState)) {
                i = mix(i, -1, 0.45F * heartbeat(this.time));
            }

            if (this.healFlash > 0.0F) {
                i = mix(i, -1, 0.4F * this.healFlash);
            }

            arrayList.add(
                    new HotbarPainter.Dial(
                            this.dispHealth / f,
                            this.trailHealth / f,
                            i,
                            whole(hotbarState.health),
                            HotbarPainter.Icon.HEART));
            if (hotbarState.absorption > 0.01F) {
                arrayList.add(
                        new HotbarPainter.Dial(
                                this.dispAbs / 20.0F,
                                0.0F,
                                this.absorbCol,
                                whole(hotbarState.absorption),
                                HotbarPainter.Icon.HEART));
            }

            if (hotbarState.mount) {
                arrayList.add(
                        new HotbarPainter.Dial(
                                this.dispMount / Math.max(1.0F, hotbarState.mountMax),
                                this.trailMount / Math.max(1.0F, hotbarState.mountMax),
                                this.mountCol,
                                whole(hotbarState.mountHealth),
                                HotbarPainter.Icon.HEART));
            } else {
                arrayList.add(
                        new HotbarPainter.Dial(
                                this.dispFood / 20.0F,
                                0.0F,
                                hotbarState.hungerEffect ? -7362486 : this.hungerCol,
                                String.valueOf(hotbarState.food),
                                HotbarPainter.Icon.FOOD));
            }

            if (hotbarState.airShown) {
                arrayList.add(
                        new HotbarPainter.Dial(
                                Math.max(0.0F, this.dispAir) / Math.max(1.0F, hotbarState.maxAir),
                                0.0F,
                                this.airCol,
                                String.valueOf(Math.max(0, Math.round(hotbarState.air / 20.0F))),
                                HotbarPainter.Icon.BUBBLE));
            }
        }

        if (hotbarState.experience && hotbarState.jump) {
            arrayList.add(
                    new HotbarPainter.Dial(hotbarState.jumpScale, 0.0F, this.accent, "", null));
        } else if (hotbarState.experience
                && hotbarState.hasXp
                && (hotbarState.level > 0 || hotbarState.xp > 0.001F)) {
            arrayList.add(
                    new HotbarPainter.Dial(
                            this.dispXp,
                            0.0F,
                            mix(this.xpCol, -1, 0.5F * this.levelFlash),
                            String.valueOf(hotbarState.level),
                            null));
        }

        if (!arrayList.isEmpty()) {
            float m = 20.5F;
            float n = arrayList.size() * 19.0F - 2.0F + 3.5F;
            float g = 38.0F;
            float h = 37.0F - m;
            canvas.rect(g, h, n, m, m * 0.5F, a(this.surface, this.bgOpacity));
            float j = g + 1.75F + 8.5F;
            float k = h + m * 0.5F;
            float l = 7.6F;

            for (HotbarPainter.Dial dial : (Iterable<HotbarPainter.Dial>) arrayList) {
                canvas.ring(j, k, l, 1.7F, -13882319);
                if (dial.trail > dial.frac + 0.005F) {
                    sweep(canvas, j, k, l, dial.trail, a(mix(dial.col, -1, 0.6F), 0.6F));
                }

                if (dial.frac > 0.004F) {
                    sweep(canvas, j, k, l, dial.frac, dial.col);
                }

                if (!this.numbers && dial.icon != null) {
                    this.mark(canvas, dial.icon, j, k, 6.6F, dial.col, false);
                } else if (!dial.label.isEmpty()) {
                    canvas.text(
                            "inter-sb",
                            dial.label.length() > 2 ? 5.2F : 6.6F,
                            j,
                            k + 0.3F,
                            18,
                            -1,
                            dial.label);
                }

                j += 19.0F;
            }
        }
    }

    private static void sweep(Canvas canvas, float f, float g, float h, float i, int j) {
        i = clamp01(i);
        if (i > 0.996F) {
            canvas.ring(f, g, h, 1.7F, j);
        } else {
            canvas.arc(
                    f,
                    g,
                    h,
                    (float) (-Math.PI / 2),
                    (float) ((-Math.PI / 2) + (Math.PI * 2) * i),
                    1.7F,
                    j);
        }
    }

    private static String whole(float f) {
        return String.valueOf((int) Math.ceil(f));
    }

    private void panel(Canvas canvas, float f, float g, float h, float i, float j) {
        canvas.shadow(f, g + 1.0F, h, i, j, 4.0F, a(-16777216, 0.22F));
        canvas.rect(f, g, h, i, j, a(this.surface, this.bgOpacity));
        canvas.stroke(
                f + 0.5F,
                g + 0.5F,
                h - 1.0F,
                i - 1.0F,
                Math.max(0.0F, j - 0.5F),
                1.0F,
                a(-1, 0.06F));
    }

    private void drawSlots(Canvas canvas, HotbarState hotbarState) {
        float f = Math.max(0.0F, this.rounding - 2.0F);

        for (int i = 0; i < 9; i++) {
            float g = tileX(i);
            canvas.rect(g, 42.0F, 18.0F, 18.0F, f, a(-1, 0.03F));
            if (this.slotNumbers) {
                canvas.text(
                        "inter-med",
                        4.4F,
                        g + 1.8F,
                        47.0F,
                        65,
                        a(-1, i == hotbarState.selected ? 0.5F : 0.2F),
                        String.valueOf(i + 1));
            }
        }

        float h = tileX(this.selX);
        canvas.rect(h - 0.5F, 41.5F, 19.0F, 19.0F, f + 0.5F, a(this.accent, 0.14F));
        if (hotbarState.offhand.present) {
            canvas.rect(
                    offhandBoxX(hotbarState.offhandLeft) + 2.0F,
                    42.0F,
                    18.0F,
                    18.0F,
                    f,
                    a(-1, 0.03F));
        }
    }

    public void over(Canvas canvas, HotbarState hotbarState) {
        if (hotbarState.hotbar) {
            float f = Math.max(0.0F, this.rounding - 2.0F);
            float g = tileX(this.selX);
            if (!this.islands) {
                canvas.stroke(g - 0.5F, 41.5F, 19.0F, 19.0F, f + 0.5F, 1.0F, a(this.accent, 0.85F));
            }

            for (int i = 0; i < 9; i++) {
                this.decorate(canvas, hotbarState.slots[i], slotItemX(i), itemY());
            }

            if (hotbarState.offhand.present) {
                this.decorate(
                        canvas,
                        hotbarState.offhand,
                        offhandItemX(hotbarState.offhandLeft),
                        itemY());
            }
        }
    }

    private void decorate(Canvas canvas, HotbarState.Slot slot, float f, float g) {
        if (slot.present) {
            if (slot.cooldown > 0.0F) {
                float h = 18.0F * slot.cooldown;
                canvas.save();
                canvas.scissor(f - 1.0F, g + 17.0F - h, 18.0F, h);
                canvas.rect(
                        f - 1.0F,
                        g - 1.0F,
                        18.0F,
                        18.0F,
                        this.islands ? 9.0F : Math.max(0.0F, this.rounding - 2.0F),
                        a(-1, 0.22F));
                canvas.restore();
            }

            if (slot.bar >= 0.0F) {
                float i = 12.0F;
                canvas.rect(f + 2.0F, g + 14.3F, i, 1.5F, 0.75F, a(-16777216, 0.7F));
                canvas.rect(
                        f + 2.0F,
                        g + 14.3F,
                        Math.max(1.5F, i * slot.bar),
                        1.5F,
                        0.75F,
                        0xFF000000 | slot.barColor);
            }

            if (slot.count > 1) {
                this.textShadow(
                        canvas,
                        "inter-sb",
                        6.6F,
                        f + 16.8F,
                        g + 16.4F,
                        68,
                        -1,
                        String.valueOf(slot.count));
            }
        }
    }

    private void drawBarStatus(Canvas canvas, HotbarState hotbarState) {
        float f = Math.max(1.0F, hotbarState.maxHealth);
        int i = this.healthColour(hotbarState);
        float g = this.pulse && lowHealth(hotbarState) ? heartbeat(this.time) : 0.0F;
        float h = 6.4F;
        this.thinBar(
                canvas,
                39.0F,
                30.5F,
                85.0F,
                this.dispHealth / f,
                this.trailHealth / f,
                i,
                false,
                Math.max(0.0F, this.dispAbs) / f,
                this.absorbCol,
                g,
                hotbarState.regen,
                this.healFlash);
        float j = 40.0F;
        this.mark(
                canvas,
                HotbarPainter.Icon.HEART,
                j + 3.0F,
                26.0F,
                6.0F * (1.0F + 0.12F * g),
                i,
                hotbarState.hardcore);
        j += 8.0F;
        if (this.numbers) {
            j +=
                    this.textShadow(canvas, "inter-sb", h, j, 26.0F, 17, -1, fmt(hotbarState.health))
                            + 2.0F;
            if (hotbarState.absorption > 0.01F) {
                String string1 = "inter-sb";
                float u = h * 0.9F;
                int v = this.absorbCol;
                String string = String.valueOf(fmt(hotbarState.absorption));
                j +=
                        this.textShadow(canvas, string1, u, j, 26.0F, 17, v, "+" + string)
                                + 2.0F;
            }
        }

        if (this.armorA > 0.0F) {
            canvas.save();
            canvas.alpha(this.armorA);
            float k = j + 4.0F;
            this.mark(
                    canvas, HotbarPainter.Icon.ARMOR, k + 3.0F, 26.0F, 6.0F, this.armorCol, false);
            if (this.numbers) {
                this.textShadow(
                        canvas,
                        "inter-sb",
                        h,
                        k + 8.0F,
                        26.0F,
                        17,
                        a(-1, 0.85F),
                        String.valueOf(hotbarState.armor));
            }

            canvas.restore();
        }

        float p = 220.0F;
        float l = p - 10.0F;
        if (this.mountA < 1.0F) {
            canvas.save();
            canvas.alpha(1.0F - this.mountA);
            int m = hotbarState.hungerEffect ? -7362486 : this.hungerCol;
            this.thinBar(
                    canvas,
                    136.0F,
                    30.5F,
                    85.0F,
                    this.dispFood / 20.0F,
                    this.dispFood / 20.0F,
                    m,
                    true,
                    Math.max(0.0F, this.dispSat) / 20.0F,
                    mix(m, -3388, 0.6F),
                    0.0F,
                    false,
                    0.0F);
            this.mark(canvas, HotbarPainter.Icon.FOOD, p - 3.0F, 26.0F, 6.4F, m, false);
            float n =
                    this.numbers
                            ? this.textShadow(
                                    canvas,
                                    "inter-sb",
                                    h,
                                    p - 8.0F,
                                    26.0F,
                                    20,
                                    -1,
                                    String.valueOf(hotbarState.food))
                            : 0.0F;
            l = p - 8.0F - n - 2.0F;
            canvas.restore();
        }

        if (this.mountA > 0.0F) {
            float q = Math.max(1.0F, hotbarState.mountMax);
            canvas.save();
            canvas.alpha(this.mountA);
            this.thinBar(
                    canvas,
                    136.0F,
                    30.5F,
                    85.0F,
                    this.dispMount / q,
                    this.trailMount / q,
                    this.mountCol,
                    true,
                    0.0F,
                    0,
                    0.0F,
                    false,
                    0.0F);
            this.mark(
                    canvas, HotbarPainter.Icon.HEART, p - 3.0F, 26.0F, 6.0F, this.mountCol, false);
            float s =
                    this.numbers
                            ? this.textShadow(
                                    canvas,
                                    "inter-sb",
                                    h,
                                    p - 8.0F,
                                    26.0F,
                                    20,
                                    -1,
                                    fmt(hotbarState.mountHealth))
                            : 0.0F;
            l = Math.min(l, p - 8.0F - s - 2.0F);
            canvas.restore();
        }

        if (this.airA > 0.0F) {
            canvas.save();
            canvas.alpha(this.airA);
            float r = clamp01(Math.max(0.0F, this.dispAir) / Math.max(1.0F, hotbarState.maxAir));
            float t = 22.0F;
            float o = l - 4.0F - t;
            this.mark(canvas, HotbarPainter.Icon.BUBBLE, o - 4.5F, 26.0F, 6.0F, this.airCol, false);
            canvas.rect(o, 25.0F, t, 2.0F, 1.0F, a(-16777216, 0.4F));
            if (r > 0.0F) {
                canvas.rect(o, 25.0F, Math.max(2.0F, t * r), 2.0F, 1.0F, this.airCol);
            }

            canvas.restore();
        }
    }

    private void thinBar(
            Canvas canvas,
            float f,
            float g,
            float h,
            float i,
            float j,
            int k,
            boolean bl,
            float l,
            int m,
            float n,
            boolean bl1,
            float o) {
        float p = 4.0F;
        i = clamp01(i);
        j = clamp01(Math.max(i, j));
        float q = this.rounding > 0.0F ? p * 0.5F : 0.0F;
        canvas.rect(f, g, h, p, q, a(-16777216, 0.3F + 0.25F * this.bgOpacity));
        if (j > i + 0.001F) {
            float r = Math.max(p, h * j);
            canvas.rect(bl ? f + h - r : f, g, r, p, q, a(mix(k, -1, 0.6F), 0.55F));
        }

        if (i > 0.0F) {
            float w = Math.max(p, h * i);
            float s = bl ? f + h - w : f;
            int t = mix(k, -16777216, 0.18F);
            canvas.gradient(s, g, w, p, q, bl ? k : t, bl ? t : k, true);
            if (n > 0.0F) {
                canvas.rect(s, g, w, p, q, a(-1, 0.22F * n));
            }

            if (o > 0.0F) {
                canvas.rect(s, g, w, p, q, a(-1, 0.3F * o));
            }

            if (bl1) {
                float u = this.time * 0.5F % 1.4F - 0.2F;
                float v = s + u * w;
                canvas.save();
                canvas.scissor(s, g, w, p);
                canvas.gradient(v - 8.0F, g, 8.0F, p, 0.0F, 16777215, a(-1, 0.28F), true);
                canvas.gradient(v, g, 8.0F, p, 0.0F, a(-1, 0.28F), 16777215, true);
                canvas.restore();
            }
        }

        if (l > 0.001F) {
            float x = Math.max(p * 0.5F, h * clamp01(l));
            canvas.save();
            canvas.scissor(f, g, h, p);
            canvas.rect(bl ? f + h - x : f, g, x, p * 0.5F, q * 0.5F, a(m, 0.9F));
            canvas.restore();
        }
    }

    private void mark(
            Canvas canvas, HotbarPainter.Icon icon, float f, float g, float h, int i, boolean bl) {
        switch (icon) {
            case HEART:
                shape(canvas, HEART, f + 0.25F, g + 0.4F, h, a(-16777216, 0.4F));
                shape(canvas, HEART, f, g, h, i);
                canvas.circle(f - h * 0.2F, g - h * 0.16F, h * 0.1F, a(-1, 0.6F));
                if (bl) {
                    canvas.circle(f, g - h * 0.32F, h * 0.09F, a(-16777216, 0.55F));
                }
                break;
            case FOOD:
                this.drumstick(canvas, f + 0.25F, g + 0.4F, h, a(-16777216, 0.4F), 1.0F);
                this.drumstick(canvas, f, g, h, i, 1.0F);
                break;
            case ARMOR:
                shape(canvas, SHIELD, f + 0.25F, g + 0.35F, h, a(-16777216, 0.4F));
                shape(canvas, SHIELD, f, g, h, i);
                shape(canvas, SHIELD_HI, f, g, h, a(-1, 0.3F));
                break;
            case BUBBLE:
                canvas.circle(f + 0.25F, g + 0.35F, h * 0.42F, a(-16777216, 0.35F));
                canvas.circle(f, g, h * 0.4F, a(i, 0.5F));
                canvas.ring(f, g, h * 0.36F, 0.7F, mix(i, -1, 0.4F));
                canvas.circle(f - h * 0.13F, g - h * 0.13F, h * 0.1F, -1);
        }
    }

    private void drawIconStatus(Canvas canvas, HotbarState hotbarState) {
        float f = Math.max(1.0F, hotbarState.maxHealth);
        int i = (int) Math.ceil(f / 2.0F);
        int j = (int) Math.ceil(Math.max(0.0F, this.dispAbs) / 2.0F);
        int k = i + j;
        int l = Math.max(1, (k + 9) / 10);
        float g = Math.max(10 - (l - 2), 3);
        float h = 27.5F;
        int m = this.healthColour(hotbarState);
        boolean bl = this.pulse && lowHealth(hotbarState);
        int n = hotbarState.regen ? (int) (this.time * 20.0F) % (i + 5) : -1;

        for (int o = k - 1; o >= 0; o--) {
            int p = o / 10;
            int q = o % 10;
            float r = 39 + q * 8 + 4.5F;
            float s = h - p * g;
            if (bl) {
                s += (float) Math.sin(this.time * 15.0F + o * 2.1F) * 0.7F;
            }

            if (o == n) {
                s -= 2.0F;
            }

            float t = 9.0F;
            if (bl) {
                t *= 1.0F + 0.1F * heartbeat(this.time - o * 0.035F);
            }

            this.heartContainer(canvas, r, s, t, hotbarState.hardcore);
            if (o < i) {
                float u = this.dispHealth - o * 2.0F;
                float v = this.trailHealth - o * 2.0F;
                if (v > u + 0.01F) {
                    this.heartFill(canvas, r, s, t, clampHalf(v), a(-1, 0.85F), false);
                }

                this.heartFill(canvas, r, s, t, clampHalf(u), m, hotbarState.hardcore);
                if (this.healFlash > 0.0F && u > 0.0F) {
                    this.heartFill(
                            canvas, r, s, t, clampHalf(u), a(-1, 0.5F * this.healFlash), false);
                }
            } else {
                float br = this.dispAbs - (o - i) * 2.0F;
                this.heartFill(canvas, r, s, t, clampHalf(br), this.absorbCol, false);
            }
        }

        float x = h - (l - 1) * g;
        if (this.armorA > 0.0F) {
            canvas.save();
            canvas.alpha(this.armorA);

            for (int y = 0; y < 10; y++) {
                float bb = 39 + y * 8 + 4.5F;
                float bf = x - 10.0F;
                float bj = clampHalf(hotbarState.armor - y * 2.0F);
                shape(canvas, SHIELD, bb, bf, 8.6F, a(-16777216, 0.5F));
                if (bj > 0.0F) {
                    canvas.save();
                    if (bj < 1.0F) {
                        canvas.scissor(bb - 4.5F, bf - 5.0F, 4.5F, 10.0F);
                    }

                    shape(canvas, SHIELD, bb, bf, 7.0F, this.armorCol);
                    shape(canvas, SHIELD_HI, bb, bf, 7.0F, a(-1, 0.35F));
                    canvas.restore();
                }
            }

            canvas.restore();
        }

        if (this.mountA < 1.0F) {
            canvas.save();
            canvas.alpha(1.0F - this.mountA);
            int z = hotbarState.hungerEffect ? -7362486 : this.hungerCol;

            for (int bc = 0; bc < 10; bc++) {
                float bg = 221 - bc * 8 - 4.5F;
                float bk = h;
                float bo = clampHalf(this.dispFood - bc * 2.0F);
                this.drumstick(canvas, bg, bk, 9.4F, a(-16777216, 0.5F), 1.0F);
                if (bo > 0.0F) {
                    canvas.save();
                    if (bo < 1.0F) {
                        canvas.scissor(bg, bk - 6.0F, 6.0F, 12.0F);
                    }

                    this.drumstick(canvas, bg, bk, 8.2F, z, 1.0F);
                    canvas.restore();
                }

                if (this.dispSat - bc * 2.0F >= 1.0F) {
                    canvas.ring(bg + 1.2F, bk - 1.2F, 2.9F, 0.6F, a(mix(z, -3388, 0.7F), 0.85F));
                }
            }

            canvas.restore();
        }

        float ba = h;
        if (this.mountA > 0.0F) {
            int bd = (int) Math.ceil(Math.max(1.0F, hotbarState.mountMax) / 2.0F);
            int bh = (bd + 9) / 10;
            canvas.save();
            canvas.alpha(this.mountA);

            for (int bm = 0; bm < bd; bm++) {
                int bp = bm / 10;
                int bs = bm % 10;
                float bu = 221 - bs * 8 - 4.5F;
                float w = h - bp * 10.0F;
                this.heartContainer(canvas, bu, w, 9.0F, false);
                this.heartFill(
                        canvas,
                        bu,
                        w,
                        9.0F,
                        clampHalf(this.dispMount - bm * 2.0F),
                        this.mountCol,
                        false);
            }

            canvas.restore();
            ba = h - (bh - 1) * 10.0F * this.mountA;
        }

        if (this.airA > 0.0F) {
            canvas.save();
            canvas.alpha(this.airA);
            float be = Math.max(0.0F, this.dispAir) / Math.max(1.0F, hotbarState.maxAir) * 10.0F;

            for (int bi = 0; bi < 10; bi++) {
                float bn = 221 - bi * 8 - 4.5F;
                float bq = ba - 10.0F;
                float bt = clamp01(be - (9 - bi));
                if (!(bt <= 0.0F)) {
                    float bv = 3.6F * (0.35F + 0.65F * bt);
                    canvas.circle(bn, bq, bv + 0.6F, a(-16777216, 0.45F));
                    canvas.circle(bn, bq, bv, a(this.airCol, 0.55F));
                    canvas.ring(bn, bq, bv - 0.3F, 0.8F, mix(this.airCol, -1, 0.35F));
                    canvas.circle(bn - bv * 0.35F, bq - bv * 0.38F, bv * 0.28F, a(-1, 0.8F));
                }
            }

            canvas.restore();
        }
    }

    private void heartContainer(Canvas canvas, float f, float g, float h, boolean bl) {
        shape(canvas, HEART, f, g, h, a(-16777216, 0.55F));
        shape(canvas, HEART, f, g, h * 0.8F, a(mix(this.surface, -1, 0.1F), 0.75F));
    }

    private void heartFill(Canvas canvas, float f, float g, float h, float i, int j, boolean bl) {
        if (!(i <= 0.0F)) {
            canvas.save();
            if (i < 1.0F) {
                canvas.scissor(f - h, g - h, h, h * 2.0F);
            }

            float k = h * 0.8F;
            shape(canvas, HEART, f, g, k, j);
            if (j >>> 24 >= 240) {
                shape(canvas, HEART_SHADE, f, g, k, a(-16777216, 0.2F));
                canvas.circle(f - k * 0.2F, g - k * 0.17F, k * 0.11F, a(-1, 0.75F));
                if (bl) {
                    canvas.circle(f, g - k * 0.3F, k * 0.09F, a(-16777216, 0.5F));
                }
            }

            canvas.restore();
        }
    }

    private void drumstick(Canvas canvas, float f, float g, float h, int i, float j) {
        float k = h * j;
        canvas.save();
        canvas.translate(f, g);
        canvas.scale(k);
        int l = i >>> 24 < 240 ? i : mix(-660515, i, 0.15F);
        canvas.line(-0.04F, 0.04F, -0.3F, 0.3F, 0.15F, l);
        canvas.circle(-0.37F, 0.24F, 0.1F, l);
        canvas.circle(-0.24F, 0.37F, 0.1F, l);
        canvas.fillPoly(MEAT, i);
        if (i >>> 24 >= 240) {
            canvas.fillPoly(MEAT_SHADE, a(-16777216, 0.2F));
            canvas.circle(0.0F, -0.22F, 0.07F, a(-1, 0.6F));
        }

        canvas.restore();
    }

    private void drawXp(Canvas canvas, HotbarState hotbarState) {
        boolean bl = this.jumpA > 0.5F;
        if (hotbarState.hasXp || hotbarState.jump) {
            float f = 40.0F;
            float g = 36.2F;
            float h = 180.0F;
            float i = 2.0F;
            int j = bl ? mix(this.accent, -14016, 0.5F) : this.xpCol;
            float k = bl ? clamp01(hotbarState.jumpScale) : clamp01(Math.max(0.0F, this.dispXp));
            canvas.rect(f, g, h, i, i * 0.5F, a(-16777216, 0.4F));
            if (k > 0.0F) {
                float l = Math.max(i, h * k);
                canvas.gradient(f, g, l, i, i * 0.5F, mix(j, -16777216, 0.2F), j, true);
                if (this.levelFlash > 0.0F) {
                    canvas.rect(f, g, l, i, i * 0.5F, a(-1, 0.5F * this.levelFlash));
                }
            }

            if (!bl && hotbarState.level > 0) {
                float n = this.icons ? 30.8F : 26.0F;
                int m = mix(this.xpCol, -1, 0.1F + 0.6F * this.levelFlash);
                this.textShadow(
                        canvas,
                        "inter-sb",
                        6.6F,
                        130.0F,
                        n,
                        18,
                        m,
                        String.valueOf(hotbarState.level));
            }
        }
    }

    private static void shape(Canvas canvas, float[] f, float g, float h, float i, int j) {
        canvas.save();
        canvas.translate(g, h);
        canvas.scale(i);
        canvas.fillPoly(f, j);
        canvas.restore();
    }

    private float textShadow(
            Canvas canvas, String string, float f, float g, float h, int i, int j, String string1) {
        canvas.text(
                string,
                f,
                g + 0.45F,
                h + 0.55F,
                i,
                a(-16777216, 0.6F * ((j >>> 24) / 255.0F)),
                string1);
        return canvas.text(string, f, g, h, i, j, string1);
    }

    private int healthColour(HotbarState hotbarState) {
        if (hotbarState.wither) {
            return -10857120;
        } else if (hotbarState.poison) {
            return -7485889;
        } else {
            return hotbarState.frozen ? -7350017 : this.healthCol;
        }
    }

    private static float heartbeat(float f) {
        float g = f * 1.25F % 1.0F;
        float h = (float) Math.exp(-Math.pow((g - 0.08F) / 0.05F, 2.0));
        float i = 0.6F * (float) Math.exp(-Math.pow((g - 0.28F) / 0.06F, 2.0));
        return Math.min(1.0F, h + i);
    }

    private static String fmt(float f) {
        float g = Math.round(f * 2.0F) / 2.0F;
        return Math.abs(g - Math.round(g)) < 0.01F
                ? String.valueOf(Math.round(g))
                : String.valueOf(g);
    }

    private static float clamp01(float f) {
        return f < 0.0F ? 0.0F : (f > 1.0F ? 1.0F : f);
    }

    private static float clampHalf(float f) {
        return f >= 2.0F ? 1.0F : (f >= 1.0F ? 0.5F : 0.0F);
    }

    static int a(int i, float f) {
        int j = Math.round((i >>> 24 & 0xFF) * Math.max(0.0F, Math.min(1.0F, f)));
        return j << 24 | i & 16777215;
    }

    static int mix(int i, int j, float f) {
        int k = i >>> 24;
        int l = i >> 16 & 0xFF;
        int m = i >> 8 & 0xFF;
        int n = i & 0xFF;
        int o = j >>> 24;
        int p = j >> 16 & 0xFF;
        int q = j >> 8 & 0xFF;
        int r = j & 0xFF;
        return Math.round(k + (o - k) * f) << 24
                | Math.round(l + (p - l) * f) << 16
                | Math.round(m + (q - m) * f) << 8
                | Math.round(n + (r - n) * f);
    }

    private static float[] roundPoly(float[] f, float g) {
        int i = f.length / 2;
        float[] h = new float[i * 4];

        for (int j = 0; j < i; j++) {
            float k = f[j * 2];
            float l = f[j * 2 + 1];
            float m = f[(j - 1 + i) % i * 2];
            float n = f[(j - 1 + i) % i * 2 + 1];
            float o = f[(j + 1) % i * 2];
            float p = f[(j + 1) % i * 2 + 1];
            float q = (float) Math.hypot(m - k, n - l);
            float r = (float) Math.hypot(o - k, p - l);
            float s = Math.min(g, q * 0.45F);
            float t = Math.min(g, r * 0.45F);
            h[j * 4] = k + (m - k) / q * s;
            h[j * 4 + 1] = l + (n - l) / q * s;
            h[j * 4 + 2] = k + (o - k) / r * t;
            h[j * 4 + 3] = l + (p - l) / r * t;
        }

        return h;
    }

    static {
        byte b = 56;
        float[] f = new float[b * 2];
        float g = 1.0E9F;
        float h = -1.0E9F;
        float i = 1.0E9F;
        float j = -1.0E9F;

        for (int k = 0; k < b; k++) {
            double d = k * 2 * Math.PI / b;
            float m = (float) (16.0 * Math.pow(Math.sin(d), 3.0));
            float n =
                    (float)
                            (-(13.0 * Math.cos(d)
                                    - 5.0 * Math.cos(2.0 * d)
                                    - 2.0 * Math.cos(3.0 * d)
                                    - Math.cos(4.0 * d)));
            f[k * 2] = m;
            f[k * 2 + 1] = n;
            g = Math.min(g, m);
            h = Math.max(h, m);
            i = Math.min(i, n);
            j = Math.max(j, n);
        }

        float r = 1.0F / Math.max(h - g, j - i);
        float s = (g + h) / 2.0F;
        float l = (i + j) / 2.0F;
        HEART = new float[b * 2];

        for (int t = 0; t < b; t++) {
            HEART[t * 2] = (f[t * 2] - s) * r;
            HEART[t * 2 + 1] = (f[t * 2 + 1] - l) * r;
        }

        ArrayList<Float> arrayList = new ArrayList<>();

        for (int u = 0; u < b; u++) {
            float o = HEART[u * 2];
            float p = HEART[u * 2 + 1];
            if (o * 0.6F + p > 0.05F) {
                arrayList.add(o);
                arrayList.add(p);
            }
        }

        HEART_SHADE = new float[arrayList.size()];

        for (int v = 0; v < arrayList.size(); v++) {
            HEART_SHADE[v] = (Float) arrayList.get(v);
        }

        SHIELD =
                roundPoly(
                        new float[] {
                            -0.44F, -0.44F, -0.1F, -0.44F, 0.0F, -0.36F, 0.1F, -0.44F, 0.44F,
                            -0.44F, 0.44F, 0.02F, 0.22F, 0.3F, 0.0F, 0.48F, -0.22F, 0.3F, -0.44F,
                            0.02F
                        },
                        0.06F);
        SHIELD_HI = new float[] {-0.36F, -0.36F, -0.12F, -0.36F, -0.12F, 0.2F, -0.36F, -0.02F};
        byte c = 28;
        MEAT = new float[c * 2];

        for (int w = 0; w < c; w++) {
            double e = w * 2 * Math.PI / c;
            float q = 0.34F * (1.0F + 0.12F * (float) Math.cos(e + (Math.PI * 3.0 / 4.0)));
            MEAT[w * 2] = 0.1F + (float) Math.cos(e) * q;
            MEAT[w * 2 + 1] = -0.1F + (float) Math.sin(e) * q;
        }

        ArrayList<Float> arrayList1 = new ArrayList<>();

        for (int x = 0; x < c; x++) {
            if (MEAT[x * 2] - 0.1F + MEAT[x * 2 + 1] + 0.1F > 0.08F) {
                arrayList1.add(MEAT[x * 2]);
                arrayList1.add(MEAT[x * 2 + 1]);
            }
        }

        MEAT_SHADE = new float[arrayList1.size()];

        for (int y = 0; y < arrayList1.size(); y++) {
            MEAT_SHADE[y] = (Float) arrayList1.get(y);
        }
    }

    private record Dial(float frac, float trail, int col, String label, HotbarPainter.Icon icon) {}

    private enum Icon {
        HEART,
        FOOD,
        ARMOR,
        BUBBLE;

        private static HotbarPainter.Icon[] $values() {
            return new HotbarPainter.Icon[] {HEART, FOOD, ARMOR, BUBBLE};
        }

    }
}
