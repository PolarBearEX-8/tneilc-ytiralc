package dev.clarity.render;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

public final class SwingEngine {
    public static final int X = 0;
    public static final int Y = 1;
    public static final int Z = 2;
    public static final int YAW = 3;
    public static final int ROLL = 4;
    public static final int CHOP = 5;
    public static final int FLIP = 6;
    public static final int N = 7;
    public static final String[] MODES =
            new String[] {
                "Smooth",
                "Stab",
                "Slice",
                "Windmill",
                "Combo Slash",
                "Blade Dance",
                "Heavy Charge",
                "Momentum",
                "Whirlwind"
            };
    private static final float COMBO_WINDOW = 0.75F;
    private static final float RETURN_TIME = 0.35F;
    public static final float[] pose = new float[7];
    private static final float[] vel = new float[7];
    private static final float[] target = new float[7];
    private static final float[] from = new float[7];
    private static final float[] to = new float[7];
    private static String mode = "";
    private static float lastP = 0.0F;
    private static int combo = 0;
    private static float sinceEnd = 99.0F;
    private static boolean swinging = false;
    private static float momentum = 0.0F;
    private static float spin = 0.0F;
    private static float whirl = 0.0F;
    private static float time = 0.0F;

    private SwingEngine() {}

    public static void step(String string, float f, float g, float h) {
        if (!string.equals(mode)) {
            reset();
            mode = string;
        }

        g = Math.max(0.0F, Math.min(g, 0.05F));
        time += g;
        boolean bl = f > 0.001F && lastP <= 0.001F || f < lastP - 0.25F && f > 0.0F;
        if (bl) {
            boolean bl1 = swinging || sinceEnd < 0.75F;
            combo = bl1 ? combo + 1 : 0;
            swinging = true;
            System.arraycopy(pose, 0, from, 0, 7);
            if ("Momentum".equals(mode)) {
                momentum = Math.min(6.0F, momentum + 1.0F);
            }

            if ("Whirlwind".equals(mode)) {
                whirl += 90.0F;
            }
        }

        if (swinging && f <= 0.001F && !bl) {
            swinging = false;
            sinceEnd = 0.0F;
        }

        if (!swinging) {
            sinceEnd += g;
        }

        lastP = f;
        compute(f, g, 0.75F + 0.5F * h);

        for (int p = 5; p <= 6; p++) {
            while (pose[p] - target[p] > 180.0F) {
                pose[p] = pose[p] - 360.0F;
            }

            while (pose[p] - target[p] < -180.0F) {
                pose[p] = pose[p] + 360.0F;
            }
        }

        boolean bl2 = "Smooth".equals(mode);
        float i = bl2 ? 20.0F : 34.0F;
        float j = bl2 ? 0.55F : 0.82F;
        int k = Math.max(1, (int) Math.ceil(g * 240.0F));
        float l = g / k;

        for (int m = 0; m < k; m++) {
            for (int n = 0; n < 7; n++) {
                float o = i * i * (target[n] - pose[n]) - 2.0F * j * i * vel[n];
                vel[n] = vel[n] + o * l;
                pose[n] = pose[n] + vel[n] * l;
            }
        }
    }

    public static void reset() {
        Arrays.fill(pose, 0.0F);
        Arrays.fill(vel, 0.0F);
        Arrays.fill(target, 0.0F);
        Arrays.fill(from, 0.0F);
        Arrays.fill(to, 0.0F);
        combo = 0;
        sinceEnd = 99.0F;
        swinging = false;
        lastP = 0.0F;
        momentum = 0.0F;
        spin = 0.0F;
        whirl = 0.0F;
    }

    public static boolean handles(String string) {
        for (String string1 : MODES) {
            if (string1.equals(string)) {
                return true;
            }
        }

        return false;
    }

    private static float clamp01(float f) {
        return f < 0.0F ? 0.0F : (f > 1.0F ? 1.0F : f);
    }

    private static float smooth(float f) {
        f = clamp01(f);
        return f * f * (3.0F - 2.0F * f);
    }

    private static float outCubic(float f) {
        f = 1.0F - clamp01(f);
        return 1.0F - f * f * f;
    }

    private static float inOut(float f) {
        f = clamp01(f);
        return f < 0.5F ? 4.0F * f * f * f : 1.0F - (float) Math.pow(-2.0F * f + 2.0F, 3.0) / 2.0F;
    }

    private static float outBack(float f) {
        f = clamp01(f) - 1.0F;
        float g = 1.9F;
        return 1.0F + (g + 1.0F) * f * f * f + g * f * f;
    }

    private static float bump(float f) {
        return (float) Math.sin(Math.PI * clamp01(f));
    }

    private static float sinD(float f) {
        return (float) Math.sin(Math.toRadians(f));
    }

    private static float cosD(float f) {
        return (float) Math.cos(Math.toRadians(f));
    }

    private static void set(
            float[] f, float g, float h, float i, float j, float k, float l, float m) {
        f[0] = g;
        f[1] = h;
        f[2] = i;
        f[3] = j;
        f[4] = k;
        f[5] = l;
        f[6] = m;
    }

    private static void blend(float f) {
        for (int i = 0; i < 7; i++) {
            target[i] = from[i] + (to[i] - from[i]) * f;
        }
    }

    private static boolean settle() {
        if (!swinging && !(sinceEnd < 0.75F)) {
            float f = smooth((sinceEnd - 0.75F) / 0.35F);

            for (int i = 0; i < 7; i++) {
                target[i] = to[i] * (1.0F - f);
            }

            if (f >= 1.0F) {
                combo = 0;
                Arrays.fill(to, 0.0F);
            }

            return true;
        } else {
            return false;
        }
    }

    private static void compute(float f, float g, float h) {
        float i = (float) Math.sqrt(f);
        float j = swinging ? f : 1.0F;
        float k = bump(f);
        switch (mode) {
            case "Smooth":
                set(
                        target,
                        -0.32F * bump(i) * h,
                        0.2F * (float) Math.sin(i * 2.0F * Math.PI),
                        -0.2F * k,
                        -20.0F * (float) Math.sin(f * f * Math.PI),
                        -20.0F * bump(i),
                        -80.0F * bump(i) * h,
                        0.0F);
                break;
            case "Stab":
                float s = f < 0.35F ? outCubic(f / 0.35F) : 1.0F - smooth((f - 0.35F) / 0.65F);
                set(
                        target,
                        -0.08F * s,
                        0.06F * s,
                        -0.42F * s * h,
                        -12.0F * s,
                        70.0F * s,
                        12.0F * s,
                        0.0F);
                break;
            case "Slice":
                float r = inOut(f);
                set(
                        target,
                        (0.15F - 0.55F * r) * k * h,
                        0.05F * k,
                        -0.18F * k,
                        (55.0F - 120.0F * r) * k * h,
                        -45.0F * k,
                        -35.0F * k,
                        0.0F);
                break;
            case "Windmill":
                set(
                        target,
                        -0.12F * k,
                        0.1F * k,
                        -0.15F * k,
                        0.0F,
                        -10.0F * k,
                        -360.0F * inOut(f),
                        0.0F);
                break;
            case "Combo Slash":
                if (settle()) {
                    return;
                }

                int q = combo % 3;
                switch (q) {
                    case 0:
                        set(to, -0.26F * h, -0.04F, -0.08F, -38.0F * h, 32.0F, -68.0F * h, 0.0F);
                        break;
                    case 1:
                        set(to, 0.12F * h, 0.1F, -0.06F, 42.0F * h, -38.0F, -18.0F, 0.0F);
                        break;
                    default:
                        set(to, -0.05F, -0.06F, -0.18F, 0.0F, 0.0F, -100.0F * h, -360.0F);
                }

                blend(q == 2 ? inOut(j) : outBack(j));
                target[2] = target[2] - 0.1F * k;
                if (q == 2) {
                    target[1] = target[1] + 0.12F * bump(Math.min(1.0F, f * 1.6F));
                }
                break;
            case "Blade Dance":
                if (settle()) {
                    return;
                }

                switch (combo % 4) {
                    case 0:
                        set(to, 0.02F, 0.04F, -0.04F, 15.0F, 10.0F, -25.0F, -360.0F);
                        blend(inOut(j));
                        target[0] = target[0] - 0.12F * k;
                        return;
                    case 1:
                        set(to, -0.05F, 0.04F, -0.1F, -8.0F, 80.0F, 10.0F, -360.0F);
                        blend(outBack(j));
                        target[2] = target[2] - 0.3F * k * h;
                        return;
                    case 2:
                        set(to, -0.3F * h, 0.0F, -0.08F, -50.0F * h, 20.0F, -55.0F, -360.0F);
                        blend(outBack(j));
                        return;
                    default:
                        set(to, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -90.0F * h, -1080.0F);
                        blend(inOut(j));
                        target[1] = target[1] + 0.1F * k;
                        target[2] = target[2] - 0.15F * k;
                        return;
                }
            case "Heavy Charge":
                if (settle()) {
                    return;
                }

                int p = combo % 4;
                if (p < 3) {
                    float m = p + 1;
                    set(to, -0.04F * m, 0.05F * m, 0.01F * m, -6.0F * m, 12.0F * m * h, 0.0F, 0.0F);
                    blend(outBack(j));
                    target[5] = target[5] - 14.0F * k;
                    float n = 0.0045F * m * m;
                    target[0] = target[0] + n * (float) Math.sin(time * 61.0F);
                    target[1] = target[1] + n * (float) Math.sin(time * 47.0F + 1.0F);
                } else {
                    set(to, -0.04F, -0.16F, -0.25F, -6.0F, -12.0F, -115.0F * h, -90.0F);
                    blend(j < 0.45F ? outCubic(j / 0.45F) : 1.0F);
                    float t = smooth((j - 0.55F) / 0.45F);

                    for (int u = 0; u < 7; u++) {
                        target[u] = target[u] * (1.0F - 0.75F * t);
                    }
                }
                break;
            case "Momentum":
                momentum = Math.max(0.0F, momentum - g * (swinging ? 0.4F : 1.3F));
                spin = spin - (float) Math.pow(momentum, 1.35) * 120.0F * g;
                if (momentum < 0.05F) {
                    spin = Math.round(spin / 360.0F) * 360.0F;
                }

                if (spin < -36000.0F) {
                    spin += 36000.0F;
                }

                float o = momentum / 6.0F;
                set(
                        target,
                        -0.06F * o - 0.1F * k,
                        0.05F * o + 0.04F * k,
                        -0.1F * o - 0.12F * k,
                        -10.0F * o,
                        20.0F * o,
                        -20.0F * o * h - 30.0F * k,
                        spin);
                break;
            case "Whirlwind":
                if (!swinging && sinceEnd > 0.95F) {
                    whirl = Math.round(whirl / 360.0F) * 360.0F;
                }

                if (whirl > 36000.0F) {
                    whirl -= 36000.0F;
                }

                float l = whirl;
                set(
                        target,
                        0.18F * sinD(l) * h - 0.08F * k,
                        0.06F * k,
                        -0.06F * (1.0F - cosD(l)) - 0.1F * k,
                        30.0F * sinD(l),
                        -15.0F * k + 25.0F * sinD(l),
                        -50.0F * k * h,
                        0.0F);
                break;
            default:
                Arrays.fill(target, 0.0F);
        }
    }
}
