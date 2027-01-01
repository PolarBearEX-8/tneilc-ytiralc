package dev.clarity.render;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import dev.clarity.Unload;
import dev.clarity.modules.client.StreamProof;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

public final class StreamTotemVisual {
    private static final long CLICK_DWELL_MS = 90L;
    private static final float AWAY_DISTANCE = 22.0F;
    private static final long MAX_MOVE_MS = 2500L;
    private static final long MAX_LIFETIME_MS = 8000L;
    private static final long TICK_NANOS = 50000000L;
    private static final float SLOT_SIZE = 16.0F;
    private static final Random rng = new Random();
    private static StreamTotemVisual.Phase phase = StreamTotemVisual.Phase.IDLE;
    private static InventoryScreen screen;
    private static int screenW;
    private static int screenH;
    private static int targetSlot = -1;
    private static float x;
    private static float y;
    private static float prevX;
    private static float prevY;
    private static float tx;
    private static float ty;
    private static long lastTickNanos;
    private static double speed = 18.0;
    private static boolean human;
    private static double humanSpeed = 1.0;
    private static double curve = 0.5;
    private static double jitter = 0.6;
    private static boolean overshoot = true;
    private static final List<StreamTotemVisual.Seg> segs = new ArrayList<>();
    private static float restX;
    private static float restY;
    private static float slotX;
    private static float slotY;
    private static double tremorPhaseX;
    private static double tremorPhaseY;
    private static long startedAt;
    private static long openUntil;
    private static long moveStartedAt;
    private static long clickUntil;
    private static boolean reached;

    private StreamTotemVisual() {}

    public static boolean isActive() {
        return phase != StreamTotemVisual.Phase.IDLE;
    }

    public static StreamTotemVisual.Phase phase() {
        return phase;
    }

    public static InventoryScreen screen() {
        return phase != StreamTotemVisual.Phase.IDLE && phase != StreamTotemVisual.Phase.CLOSE
                ? screen
                : null;
    }

    public static float mouseX() {
        return human
                ? humanPos(System.currentTimeMillis(), true)[0]
                : prevX + (x - prevX) * alpha();
    }

    public static float mouseY() {
        return human
                ? humanPos(System.currentTimeMillis(), true)[1]
                : prevY + (y - prevY) * alpha();
    }

    public static float alpha() {
        if (lastTickNanos == 0L) {
            return 1.0F;
        }

        float f = (float) (System.nanoTime() - lastTickNanos) / 5.0E7F;
        return f < 0.0F ? 0.0F : Math.min(1.0F, f);
    }

    public static void setSpeed(double d) {
        speed = Math.max(1.0, d);
    }

    public static double speed() {
        return speed;
    }

    public static boolean shouldRun(Minecraft minecraft) {
        if (!StreamProof.silentTotem()) {
            return false;
        } else if (!StreamProofOverlay.streamOnlyOutputAvailable()
                || StreamTotemRenderer.broken()) {
            return false;
        } else if (Unload.isUnloaded()) {
            return false;
        } else {
            return minecraft.player != null
                            && minecraft.level != null
                            && minecraft.gui.screen() == null
                    ? !minecraft.player.isCreative() && !minecraft.player.isSpectator()
                    : false;
        }
    }

    public static boolean start(Minecraft minecraft, long l, int i) {
        cancel();
        if (!shouldRun(minecraft)) {
            return false;
        }

        int j = minecraft.getWindow().getGuiScaledWidth();
        int k = minecraft.getWindow().getGuiScaledHeight();
        InventoryScreen inventoryScreen = StreamTotemRenderer.buildScreen(minecraft, j, k);
        if (inventoryScreen == null) {
            return false;
        }

        float[] f = StreamTotemRenderer.slotCenter(minecraft, inventoryScreen, i);
        if (f == null) {
            return false;
        }

        screen = inventoryScreen;
        screenW = j;
        screenH = k;
        targetSlot = i;
        human = StreamProof.cursorHuman();
        setSpeed(StreamProof.silentTotemCursorSpeed());
        humanSpeed = StreamProof.cursorHumanSpeed();
        curve = StreamProof.cursorCurve();
        overshoot = StreamProof.cursorOvershoot();
        jitter = StreamProof.cursorJitter();
        tremorPhaseX = rng.nextDouble() * Math.PI * 2.0;
        tremorPhaseY = rng.nextDouble() * Math.PI * 2.0;
        x = prevX = restX = j / 2.0F;
        y = prevY = restY = k / 2.0F;
        slotX = f[0];
        slotY = f[1];
        tx = f[0];
        ty = f[1];
        segs.clear();
        long m = System.currentTimeMillis();
        startedAt = m;
        openUntil = l;
        reached = false;
        lastTickNanos = System.nanoTime();
        phase = StreamTotemVisual.Phase.OPEN;
        return true;
    }

    public static void retarget(Minecraft minecraft, int i) {
        if (i != targetSlot && screen != null) {
            if (phase == StreamTotemVisual.Phase.OPEN
                    || phase == StreamTotemVisual.Phase.MOVE_TO_TOTEM) {
                float[] f = StreamTotemRenderer.slotCenter(minecraft, screen, i);
                if (f != null) {
                    targetSlot = i;
                    slotX = f[0];
                    slotY = f[1];
                    tx = f[0];
                    ty = f[1];
                    if (human && phase == StreamTotemVisual.Phase.MOVE_TO_TOTEM) {
                        long l = System.currentTimeMillis();
                        float[] g = humanPos(l, false);
                        planAim(g[0], g[1], l);
                    }
                }
            }
        }
    }

    public static boolean consumeReached() {
        if (!reached) {
            return false;
        }

        reached = false;
        return true;
    }

    public static void close() {
        if (phase != StreamTotemVisual.Phase.IDLE) {
            phase = StreamTotemVisual.Phase.CLOSE;
            cancel();
        }
    }

    public static void cancel() {
        phase = StreamTotemVisual.Phase.IDLE;
        screen = null;
        reached = false;
        targetSlot = -1;
        segs.clear();
    }

    public static void tick(Minecraft minecraft) {
        if (phase != StreamTotemVisual.Phase.IDLE) {
            if (phase == StreamTotemVisual.Phase.CLOSE) {
                cancel();
            } else {
                long l = System.currentTimeMillis();
                if (minecraft.player != null
                        && minecraft.gui.screen() == null
                        && l - startedAt <= 8000L
                        && !StreamTotemRenderer.broken()
                        && StreamProof.silentTotem()) {
                    relayoutIfResized(minecraft);
                    prevX = x;
                    prevY = y;
                    lastTickNanos = System.nanoTime();
                    switch (phase) {
                        case OPEN:
                            if (l >= openUntil) {
                                phase = StreamTotemVisual.Phase.MOVE_TO_TOTEM;
                                moveStartedAt = l;
                                if (human) {
                                    planAim(restX, restY, l);
                                }

                                advanceMove(l);
                            }
                            break;
                        case MOVE_TO_TOTEM:
                            advanceMove(l);
                            break;
                        case CLICK:
                            if (l >= clickUntil) {
                                float f = human ? restX : x;
                                float g = human ? restY : y;
                                float h = screenW / 2.0F - f;
                                float i = screenH / 2.0F - g;
                                float j = (float) Math.hypot(h, i);
                                if (j < 0.001F) {
                                    h = 1.0F;
                                    i = 0.0F;
                                    j = 1.0F;
                                }

                                float k = f + h / j * 22.0F;
                                float m = g + i / j * 22.0F;
                                if (human) {
                                    segs.clear();
                                    addSeg(
                                            f,
                                            g,
                                            k,
                                            m,
                                            l + 40L + rng.nextInt(80),
                                            (long) ((180 + rng.nextInt(120)) / humanSpeed),
                                            0.3F);
                                } else {
                                    tx = k;
                                    ty = m;
                                }

                                phase = StreamTotemVisual.Phase.MOVE_AWAY;
                            }
                            break;
                        case MOVE_AWAY:
                            if (!human) {
                                moveToward((float) speed * 0.5F);
                            }
                    }
                } else {
                    cancel();
                }
            }
        }
    }

    private static void advanceMove(long l) {
        boolean bl;
        if (human) {
            StreamTotemVisual.Seg seg =
                    segs.isEmpty() ? null : (StreamTotemVisual.Seg) segs.get(segs.size() - 1);
            bl = seg == null || l >= seg.end();
            if (bl && seg != null) {
                restX = seg.x1();
                restY = seg.y1();
            }
        } else {
            bl = moveToward((float) speed);
        }

        if (bl || l - moveStartedAt > 2500L) {
            if (!human) {
                x = tx;
                y = ty;
            } else if (!segs.isEmpty()) {
                StreamTotemVisual.Seg seg1 = (StreamTotemVisual.Seg) segs.get(segs.size() - 1);
                restX = seg1.x1();
                restY = seg1.y1();
            } else {
                restX = slotX;
                restY = slotY;
            }

            segs.clear();
            reached = true;
            phase = StreamTotemVisual.Phase.CLICK;
            clickUntil = l + 90L;
        }
    }

    private static void planAim(float f, float g, long l) {
        segs.clear();
        float h = slotX + (float) (rng.nextGaussian() * 2.0);
        float i = slotY + (float) (rng.nextGaussian() * 2.0);
        h = clamp(h, slotX - 5.5F, slotX + 5.5F);
        i = clamp(i, slotY - 5.5F, slotY + 5.5F);
        float j = h - f;
        float k = i - g;
        float m = (float) Math.hypot(j, k);
        if (m < 1.0F) {
            addSeg(f, g, h, i, l, 40L, 0.0F);
        } else {
            double d = 55.0 + 75.0 * (Math.log(m / 16.0F + 1.0) / Math.log(2.0));
            d *= 0.85 + rng.nextDouble() * 0.3;
            d /= Math.max(0.1, humanSpeed);
            long n = Math.max(60L, Math.round(d));
            boolean bl = overshoot && m > 30.0F && rng.nextFloat() < 0.65F;
            if (bl) {
                float o = j / m;
                float p = k / m;
                float q = Math.min(9.0F, 2.5F + m * 0.045F) * (0.6F + rng.nextFloat() * 0.6F);
                float r = (float) (rng.nextGaussian() * 1.5);
                float s = h + o * q - p * r;
                float t = i + p * q + o * r;
                addSeg(f, g, s, t, l, n, (float) curve);
                long u =
                        Math.max(
                                70L,
                                Math.round((90 + rng.nextInt(70)) / Math.max(0.1, humanSpeed)));
                addSeg(s, t, h, i, l + n + 15L + rng.nextInt(35), u, (float) curve * 0.3F);
            } else {
                addSeg(f, g, h, i, l, n, (float) curve);
            }
        }
    }

    private static void addSeg(float f, float g, float h, float i, long l, long m, float j) {
        float k = h - f;
        float n = i - g;
        float o = (float) Math.hypot(k, n);
        float p = (f + h) / 2.0F;
        float q = (g + i) / 2.0F;
        float r = p;
        float s = q;
        if (o > 0.001F && j > 0.0F) {
            float t =
                    o
                            * 0.22F
                            * j
                            * (0.4F + rng.nextFloat() * 0.6F)
                            * (rng.nextBoolean() ? 1.0F : -1.0F);
            r += -n / o * t;
            s += k / o * t;
        }

        segs.add(new StreamTotemVisual.Seg(f, g, r, s, h, i, l, Math.max(1L, m)));
    }

    private static float[] humanPos(long l, boolean bl) {
        if (segs.isEmpty()) {
            return new float[] {restX, restY};
        }

        StreamTotemVisual.Seg seg = null;

        for (StreamTotemVisual.Seg seg1 : (Iterable<StreamTotemVisual.Seg>) segs) {
            if (l < seg1.t0()) {
                if (seg == null) {
                    return new float[] {seg1.x0(), seg1.y0()};
                }
                break;
            }

            seg = seg1;
        }

        if (seg == null) {
            return new float[] {restX, restY};
        }

        float g = seg.s(l);
        float h = seg.px(g);
        float f = seg.py(g);
        if (bl && jitter > 0.0 && l < seg.end()) {
            double d = 4.0 * g * (1.0 - g);
            double e = l / 1000.0;
            h +=
                    (float)
                            (jitter
                                    * d
                                    * (Math.sin(e * 2.0 * Math.PI * 9.0 + tremorPhaseX) * 0.7
                                            + Math.sin(e * 2.0 * Math.PI * 13.0 + tremorPhaseY)
                                                    * 0.3));
            f +=
                    (float)
                            (jitter
                                    * d
                                    * (Math.sin(e * 2.0 * Math.PI * 10.5 + tremorPhaseY) * 0.7
                                            + Math.sin(e * 2.0 * Math.PI * 7.0 + tremorPhaseX)
                                                    * 0.3));
        }

        return new float[] {h, f};
    }

    private static float clamp(float f, float g, float h) {
        return f < g ? g : Math.min(h, f);
    }

    private static boolean moveToward(float f) {
        float g = tx - x;
        float h = ty - y;
        float i = (float) Math.hypot(g, h);
        if (!(i <= f) && !(i < 0.001F)) {
            x += g / i * f;
            y += h / i * f;
            return false;
        } else {
            x = tx;
            y = ty;
            return true;
        }
    }

    private static void relayoutIfResized(Minecraft minecraft) {
        int i = minecraft.getWindow().getGuiScaledWidth();
        int j = minecraft.getWindow().getGuiScaledHeight();
        if (i != screenW || j != screenH) {
            float f = screenW > 0 ? (float) i / screenW : 1.0F;
            float g = screenH > 0 ? (float) j / screenH : 1.0F;
            long l = System.currentTimeMillis();
            float[] h = human ? humanPos(l, false) : null;
            if (!StreamTotemRenderer.initScreen(minecraft, screen, i, j)) {
                cancel();
            } else {
                screenW = i;
                screenH = j;
                x *= f;
                y *= g;
                prevX *= f;
                prevY *= g;
                restX *= f;
                restY *= g;
                float[] k = StreamTotemRenderer.slotCenter(minecraft, screen, targetSlot);
                if (k != null) {
                    slotX = k[0];
                    slotY = k[1];
                }

                if (human) {
                    if (phase == StreamTotemVisual.Phase.MOVE_TO_TOTEM) {
                        planAim(h[0] * f, h[1] * g, l);
                    } else {
                        segs.clear();
                    }

                    if (phase == StreamTotemVisual.Phase.CLICK) {
                        restX = slotX;
                        restY = slotY;
                    }
                } else if (k != null
                        && (phase == StreamTotemVisual.Phase.OPEN
                                || phase == StreamTotemVisual.Phase.MOVE_TO_TOTEM
                                || phase == StreamTotemVisual.Phase.CLICK)) {
                    tx = k[0];
                    ty = k[1];
                    if (phase == StreamTotemVisual.Phase.CLICK) {
                        x = prevX = tx;
                        y = prevY = ty;
                    }
                } else {
                    tx *= f;
                    ty *= g;
                }
            }
        }
    }

    public enum Phase {
        IDLE,
        OPEN,
        MOVE_TO_TOTEM,
        CLICK,
        MOVE_AWAY,
        CLOSE;

        private static StreamTotemVisual.Phase[] $values() {
            return new StreamTotemVisual.Phase[] {
                IDLE, OPEN, MOVE_TO_TOTEM, CLICK, MOVE_AWAY, CLOSE
            };
        }

    }

    private record Seg(
            float x0, float y0, float cx, float cy, float x1, float y1, long t0, long dur) {
        long end() {
            return this.t0 + this.dur;
        }

        float s(long l) {
            double d =
                    Math.max(0.0, Math.min(1.0, (double) (l - this.t0) / Math.max(1L, this.dur)));
            return (float) (d * d * d * (10.0 - 15.0 * d + 6.0 * d * d));
        }

        float px(float f) {
            float g = 1.0F - f;
            return g * g * this.x0 + 2.0F * g * f * this.cx + f * f * this.x1;
        }

        float py(float f) {
            float g = 1.0F - f;
            return g * g * this.y0 + 2.0F * g * f * this.cy + f * f * this.y1;
        }
    }
}
