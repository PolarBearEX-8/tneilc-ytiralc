package dev.clarity.render.worldfx;

import java.nio.charset.StandardCharsets;

public final class VolFx {
    public static final String AURA = "volaura";
    public static final String KILL = "volkill";
    public static final String TARGET = "voltarget";
    public static final String JUMP = "voljump";
    public static final String HIT = "volhit";
    public static final String[] HITS =
            new String[] {"Ripple", "Pulse", "Shock", "Spark", "Slash"};
    public static final float[] HIT_SECONDS = new float[] {0.5F, 0.45F, 0.4F, 0.6F, 0.34F};
    public static final String[] AURAS =
            new String[] {
                "Ki", "Flame", "Frost", "Storm", "Void", "Radiant", "Shield", "Comets"
            };
    public static final int[][] AURA_COLORS =
            new int[][] {
                {16765501, 16742942},
                {16756782, 14693387},
                {12577279, 7321855},
                {12575743, 6982911},
                {11820287, 5906120},
                {16771496, 16761165},
                {7333887, 10841087},
                {7333887, 16739286}
            };
    public static final String[] KILLS =
            new String[] {"Soul", "Nova", "Lightning", "Black Hole", "Ascend"};
    public static final int[][] KILL_COLORS =
            new int[][] {
                {12579839, 7321855},
                {16756782, 14693387},
                {14216447, 8035583},
                {16757611, 10112511},
                {16771496, 16761165}
            };
    public static final float[] KILL_SECONDS = new float[] {2.6F, 1.6F, 1.3F, 2.8F, 2.6F};
    public static final String[] TARGETS =
            new String[] {"Ring", "Helix", "Ghosts", "Gyro", "Pillar"};
    public static final int[][] TARGET_COLORS =
            new int[][] {
                {16731486, 16757611},
                {7333887, 10841087},
                {12579839, 7321855},
                {16731486, 16765803},
                {16731486, 16757611}
            };
    public static final String[] JUMPS =
            new String[] {"Rings", "Blast", "Dust", "Sparks", "Sigil", "Dome"};
    public static final int[][] JUMP_COLORS =
            new int[][] {
                {7324671, 13073919},
                {16777215, 7324671},
                {14274495, 10129280},
                {16765803, 16742942},
                {13073919, 7324671},
                {16777215, 12577279}
            };

    private VolFx() {}

    public static int hitStyle(String string) {
        if (string == null) {
            return -1;
        }

        String string1 =
                switch (string) {
                    case "Slash", "Cross Slash" ->
                            "Slash";
                    case "Impact Star", "Crit Burst" ->
                            "Spark";
                    case "Shockwave" ->
                            "Shock";
                    case "Thunder" ->
                            "Pulse";
                    case "Shatter", "Ink Splash" ->
                            "Ripple";
                    default -> string;
                };
        return index(HITS, string1);
    }

    public static float[] hitBox(float f, float g, float[] h) {
        float i = f * 0.5F + 1.1F;
        h[0] = 0.0F;
        h[1] = g * 0.5F;
        h[2] = 0.0F;
        h[3] = i;
        h[4] = g * 0.5F + 0.9F;
        h[5] = i;
        return h;
    }

    public static int index(String[] strings, String string) {
        if (string != null) {
            for (int i = 0; i < strings.length; i++) {
                if (strings[i].equalsIgnoreCase(string)) {
                    return i;
                }
            }
        }

        return -1;
    }

    public static float[] auraBox(float f, float g, float[] h) {
        float i = Math.max(1.25F * g, 1.2F * g * f / 1.8F) + 0.2F;
        h[0] = 0.0F;
        h[1] = f;
        h[2] = 0.0F;
        h[3] = i;
        h[4] = f + 0.05F;
        h[5] = i;
        return h;
    }

    public static float[] killBox(int i, float f, float g, float[] h) {
        float j =
                switch (i) {
                            case 1 -> 3.2F;
                            case 3 -> 2.2F;
                            default -> 1.6F;
                        }
                        + f * 0.5F;

        float k =
                switch (i) {
                    case 0 -> g + 3.4F;
                    default -> g + 2.2F;
                    case 2 -> 14.0F;
                    case 4 -> 9.0F;
                };
        h[0] = 0.0F;
        h[1] = k * 0.5F;
        h[2] = 0.0F;
        h[3] = j;
        h[4] = k * 0.5F + 0.05F;
        h[5] = j;
        return h;
    }

    public static float[] targetBox(int i, float f, float g, float[] h) {
        float j = f * 0.5F + 0.75F;
        float k = i == 4 ? g + 6.5F : g + 0.7F;
        h[0] = 0.0F;
        h[1] = k * 0.5F - 0.1F;
        h[2] = 0.0F;
        h[3] = j;
        h[4] = k * 0.5F + 0.15F;
        h[5] = j;
        return h;
    }

    public static float[] jumpBox(int i, float f, float[] g) {
        float h = i == 5 ? f + 0.3F : (i != 2 && i != 3 ? 0.7F : 1.7F);
        g[0] = 0.0F;
        g[1] = h * 0.5F - 0.05F;
        g[2] = 0.0F;
        g[3] = f + 0.4F;
        g[4] = h * 0.5F + 0.1F;
        g[5] = f + 0.4F;
        return g;
    }
}
