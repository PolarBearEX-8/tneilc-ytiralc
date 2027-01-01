package dev.clarity.audio.spatial;

import java.nio.charset.StandardCharsets;

public final class Mat {
    public static final int AIR = 0;
    public static final int ROCK = 1;
    public static final int STONE = 2;
    public static final int DIRT = 3;
    public static final int SAND = 4;
    public static final int WOOD = 5;
    public static final int METAL = 6;
    public static final int GLASS = 7;
    public static final int PANE = 8;
    public static final int ICE = 9;
    public static final int WOOL = 10;
    public static final int CARPET = 11;
    public static final int SOFT = 12;
    public static final int SNOW = 13;
    public static final int LEAVES = 14;
    public static final int WATER = 15;
    public static final int LAVA = 16;
    public static final int DOOR_WOOD = 17;
    public static final int DOOR_METAL = 18;
    public static final int GRILLE = 19;
    public static final int COUNT = 20;
    public static final String[] NAME =
            new String[] {
                "Air",
                "Rock",
                "Stone",
                "Dirt",
                "Sand",
                "Wood",
                "Metal",
                "Glass",
                "Pane",
                "Ice",
                "Wool",
                "Carpet",
                "Soft",
                "Snow",
                "Leaves",
                "Water",
                "Lava",
                "Door",
                "Iron Door",
                "Bars"
            };
    static final float[] LOSS_MID =
            new float[] {
                0.0F, 12.0F, 13.0F, 10.0F, 10.0F, 7.0F, 14.0F, 4.0F, 2.5F, 5.0F, 5.0F, 0.5F, 6.0F,
                6.0F, 0.6F, 1.5F, 8.0F, 5.0F, 8.0F, 0.4F
            };
    static final float[] LOSS_HF =
            new float[] {
                0.0F, 22.0F, 24.0F, 20.0F, 20.0F, 14.0F, 26.0F, 10.0F, 7.0F, 10.0F, 16.0F, 2.0F,
                16.0F, 18.0F, 1.6F, 6.0F, 18.0F, 10.0F, 16.0F, 0.8F
            };
    static final float[] ALPHA_MID =
            new float[] {
                1.0F, 0.06F, 0.03F, 0.25F, 0.35F, 0.1F, 0.04F, 0.04F, 0.1F, 0.03F, 0.55F, 0.3F,
                0.45F, 0.5F, 0.25F, 0.01F, 0.05F, 0.1F, 0.05F, 0.1F
            };
    static final float[] ALPHA_HF =
            new float[] {
                1.0F, 0.08F, 0.05F, 0.45F, 0.55F, 0.09F, 0.04F, 0.02F, 0.04F, 0.03F, 0.75F, 0.5F,
                0.65F, 0.85F, 0.4F, 0.02F, 0.05F, 0.08F, 0.04F, 0.1F
            };
    static final float[] PASS =
            new float[] {
                1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.9F, 0.0F, 0.0F,
                0.7F, 0.0F, 0.0F, 0.0F, 0.0F, 0.85F
            };
    static final boolean[] THIN =
            new boolean[] {
                false, false, false, false, false, false, false, false, true, false, false, true,
                false, false, false, false, false, true, true, true
            };

    private Mat() {}

    public static int pack(int i, int j) {
        return i & 0xFF | (j & 15) << 8;
    }

    public static int mat(int i) {
        return i & 0xFF;
    }

    public static float fill(int i) {
        return (i >>> 8 & 15) / 15.0F;
    }

    public static boolean natural(int i) {
        return i == 1 || i == 3 || i == 4;
    }

    public static boolean soft(int i) {
        return i == 3 || i == 4 || i == 12 || i == 13 || i == 10 || i == 11;
    }

    public static boolean hard(int i) {
        return i == 1 || i == 2 || i == 6 || i == 7 || i == 9 || i == 5;
    }
}
