package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.EventStartAttack;
import dev.clarity.PerAttackEvents;
import dev.clarity.modules.ModuleBase;
import dev.clarity.util.ThemeColors;
import org.lwjgl.nanovg.NVGColor;
import org.lwjgl.nanovg.NanoVG;

public class HitRing extends ModuleBase {
    public static HitRing INSTANCE;
    private static final int MAX_RINGS = 16;
    private static final NVGColor COL = NVGColor.create();
    private final long[] rings = new long[16];
    private int ringCount;

    public HitRing() {
        super("Hit Ring", "Visual");
        INSTANCE = this;
        PerAttackEvents.register(this::onAttack);
    }

    private void onAttack(EventStartAttack eventStartAttack) {
        if (this.isEnabled()) {
            if (!(Boolean) this.getSetting("Only On Hit", false)
                    || eventStartAttack.getTarget() != null
                            && eventStartAttack.getTarget().isAlive()) {
                if (this.ringCount == 16) {
                    System.arraycopy(this.rings, 1, this.rings, 0, 15);
                    this.ringCount--;
                }

                this.rings[this.ringCount++] = System.nanoTime();
            }
        }
    }

    @Override
    public void onDisable() {
        this.ringCount = 0;
    }

    public static boolean active() {
        HitRing hitRing = INSTANCE;
        if (hitRing != null && hitRing.isEnabled() && hitRing.ringCount != 0) {
            long l = System.nanoTime();
            double d = Math.max(0.05F, (Float) hitRing.getSetting("Duration", 0.28F)) * 1.0E9;

            for (int i = 0; i < hitRing.ringCount; i++) {
                if (l - hitRing.rings[i] < d) {
                    return true;
                }
            }

            return false;
        } else {
            return false;
        }
    }

    public static boolean animating() {
        return active();
    }

    public static void draw(long l, float f, float g) {
        HitRing hitRing = INSTANCE;
        if (hitRing != null && hitRing.isEnabled() && hitRing.ringCount != 0) {
            float h = (Float) hitRing.getSetting("Start Radius", 4.0F);
            float i = Math.max(h + 1.0F, (Float) hitRing.getSetting("Max Radius", 24.0F));
            float j = Math.max(0.1F, (Float) hitRing.getSetting("Thickness", 1.6F));
            float k = Math.max(0.05F, (Float) hitRing.getSetting("Duration", 0.28F));
            boolean bl = (Boolean) hitRing.getSetting("Glow", false);
            int m = ThemeColors.resolveArgb(hitRing.getSetting("Color", "#FFFFFF"), -1, false);
            float n = (m >> 16 & 0xFF) / 255.0F;
            float o = (m >> 8 & 0xFF) / 255.0F;
            float p = (m & 0xFF) / 255.0F;
            float q = (m >>> 24 & 0xFF) / 255.0F;
            float r = f * 0.5F;
            float s = g * 0.5F;
            long t = System.nanoTime();
            int u = 0;

            for (int v = 0; v < hitRing.ringCount; v++) {
                long w = hitRing.rings[v];
                float x = (float) (t - w) / 1.0E9F / k;
                if (!(x >= 1.0F)) {
                    if (x < 0.0F) {
                        x = 0.0F;
                    }

                    hitRing.rings[u++] = w;
                    float y = 1.0F - x;
                    float z = 1.0F - y * y;
                    float ba = h + (i - h) * z;
                    float bb = y * q;
                    if (bl) {
                        NanoVG.nvgRGBAf(n, o, p, bb * 0.28F, COL);
                        NanoVG.nvgBeginPath(l);
                        NanoVG.nvgCircle(l, r, s, ba);
                        NanoVG.nvgStrokeWidth(l, j * 3.2F);
                        NanoVG.nvgStrokeColor(l, COL);
                        NanoVG.nvgStroke(l);
                    }

                    NanoVG.nvgRGBAf(n, o, p, bb, COL);
                    NanoVG.nvgBeginPath(l);
                    NanoVG.nvgCircle(l, r, s, ba);
                    NanoVG.nvgStrokeWidth(l, j);
                    NanoVG.nvgStrokeColor(l, COL);
                    NanoVG.nvgStroke(l);
                }
            }

            hitRing.ringCount = u;
        }
    }
}
