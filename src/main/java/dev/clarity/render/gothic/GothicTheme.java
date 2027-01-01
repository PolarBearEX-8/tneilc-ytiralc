package dev.clarity.render.gothic;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import dev.clarity.clickgui.Theme;
import dev.clarity.config.ClarityConfig;
import dev.clarity.util.Chroma;

public final class GothicTheme {
    public static final int ZONES = 9;
    public static final int SIZE = 40;
    static final int PLATE = 0;
    static final int PANEL = 1;
    static final int STEEL = 2;
    static final int TRIM = 3;
    static final int GRIP = 4;
    static final int VEIN = 5;
    static final int DEEP = 6;
    static final int GLOW = 7;
    static final int HOT = 8;
    private static final Map<Long, int[]> DESIGNS = new HashMap<>();
    private static final GothicTheme.Mood WEAPONS = new GothicTheme.Mood();
    private static final GothicTheme.Mood COSMETICS = new GothicTheme.Mood();

    private GothicTheme() {}

    private static void design(int i, int j, int... k) {
        DESIGNS.put((long) i << 24 | j, k);
    }

    static float lin(int i) {
        double d = (i & 0xFF) / 255.0;
        return (float) (d <= 0.04045 ? d / 12.92 : Math.pow((d + 0.055) / 1.055, 2.4));
    }

    static float luma(float f, float g, float h) {
        return f * 0.2126F + g * 0.7152F + h * 0.0722F;
    }

    private static int mix(int i, int j, float f) {
        return Theme.mix(i, j, f) & 16777215;
    }

    private static int tone(int i, float f, float g) {
        float[] h = Theme.rgbToHsv(i);
        return Theme.hsvToRgb(h[0], Math.min(1.0F, h[1] * f), g);
    }

    private static int[] custom(int i, int j, int k, int l, boolean bl) {
        float[] f = Theme.rgbToHsv(l);
        int m = Theme.hsvToRgb(f[0], Math.min(1.0F, f[1] * 1.15F), Math.max(0.75F, f[2]));
        float[] g = Theme.rgbToHsv(j);
        return new int[] {
            bl ? tone(j, 0.9F, 0.4F) : mix(tone(k, 1.1F, 0.1F), i, 0.04F),
            bl ? tone(i, 1.0F, Math.max(0.45F, Theme.rgbToHsv(i)[2])) : tone(j, 0.95F, 0.32F),
            bl ? mix(13027020, i, 0.08F) : tone(mix(k, i, 0.4F), 1.0F, 0.27F),
            bl ? tone(i, 0.95F, Math.min(0.75F, Theme.rgbToHsv(i)[2])) : tone(i, 0.75F, 0.84F),
            bl ? tone(j, 0.9F, 0.3F) : tone(j, 0.9F, 0.1F),
            tone(j, 1.1F, 0.95F),
            Theme.hsvToRgb(
                    g[1] < 0.05F ? f[0] : g[0],
                    Math.min(1.0F, g[1] * 1.3F),
                    Math.max(0.5F, g[2] * 0.85F)),
            m,
            mix(m, 16777215, 0.84F)
        };
    }

    private static int[] rainbow() {
        float f = Chroma.hue(0.0F);
        return new int[] {
            789520,
            1710626,
            Chroma.hsv(f + 0.66F, 0.6F, 0.26F),
            Chroma.hsv(f + 0.33F, 0.62F, 0.88F),
            Chroma.hsv(f + 0.5F, 0.5F, 0.1F),
            Chroma.hsv(f + 0.66F, 0.85F, 1.0F),
            Chroma.hsv(f - 0.12F, 1.0F, 0.85F),
            Chroma.hsv(f, 0.78F, 1.0F),
            Chroma.hsv(f + 0.08F, 0.16F, 1.0F)
        };
    }

    private static void fill(int[] i, float[] f) {
        for (int j = 0; j < 9; j++) {
            float g = lin(i[j] >> 16);
            float h = lin(i[j] >> 8);
            float k = lin(i[j]);
            float l = 1.0F;
            if (j == 6 || j == 7) {
                l =
                        Math.max(
                                0.8F,
                                Math.min(
                                        1.7F,
                                        (float)
                                                Math.pow(
                                                        (j == 7 ? 0.34F : 0.1F)
                                                                / Math.max(0.01F, luma(g, h, k)),
                                                        0.35)));
            }

            float m = 1.0F - 0.8F * Math.max(0.0F, Math.min(1.0F, (luma(g, h, k) - 0.25F) / 0.35F));
            f[j * 4] = g * l;
            f[j * 4 + 1] = h * l;
            f[j * 4 + 2] = k * l;
            f[j * 4 + 3] = m;
        }

        f[36] = 1.0F;
    }

    private static int[] pick(JsonObject jsonObject) {
        int i = read(jsonObject, "accent", 8037111);
        int j = read(jsonObject, "accent2", 4020641);
        int[] k = (int[]) DESIGNS.get((long) i << 24 | j);
        if (k != null) {
            return k;
        }

        int l = read(jsonObject, "surface", 1448742);
        return custom(i, j, l, read(jsonObject, "fx1", i), Theme.luma(l) > 0.55F);
    }

    private static int read(JsonObject jsonObject, String string, int i) {
        JsonElement jsonElement = jsonObject == null ? null : jsonObject.get(string);
        return jsonElement != null && jsonElement.isJsonPrimitive()
                ? Theme.hex(jsonElement.getAsString(), i)
                : i;
    }

    public static void update(boolean bl, double d) {
        WEAPONS.update(bl, d);
    }

    static float[] cosmetics(double d) {
        COSMETICS.update(true, d);
        return COSMETICS.live;
    }

    static float[] paint() {
        return WEAPONS.live;
    }

    static int key() {
        return WEAPONS.key;
    }

    static int glowTint() {
        return WEAPONS.key != 1 ? -1 : 0xFF000000 | Chroma.hsv(Chroma.hue(0.0F), 0.7F, 1.0F);
    }

    static float[] snapshot() {
        float[] f = (float[]) WEAPONS.target.clone();
        if (WEAPONS.key == 1) {
            int[] i =
                    new int[] {
                        789520, 1710626, 1973798, 10132134, 1184280, 5263452, 6316128, 13684944,
                        16777215
                    };
            fill(i, f);
        }

        return f;
    }

    private static float step(float f, float g, float h) {
        h = Math.max(0.0F, Math.min(1.0F, (h - f) / (g - f)));
        return h * h * (3.0F - 2.0F * h);
    }

    static void heat(float[] f, float[] g) {
        if (!(f[36] < 0.5F)) {
            float h = Math.max(g[0], Math.max(g[1], g[2]));
            if (!(h < 1.0E-5F)) {
                float i = step(0.08F, 0.45F, (g[0] - g[2]) / h);
                float j = g[1] / Math.max(g[0], 1.0E-5F);
                float k = step(0.02F, 0.22F, j);
                float l = step(0.35F, 0.85F, j);

                for (int m = 0; m < 3; m++) {
                    float n = f[24 + m] + (f[28 + m] - f[24 + m]) * k;
                    n += (f[32 + m] - n) * l;
                    g[m] += (n * h - g[m]) * i;
                }
            }
        }
    }

    static void zones(float[] f, float g, float h, float i, float j, float[] k) {
        float l = Math.max(g, Math.max(h, i));
        float m = Math.min(g, Math.min(h, i));
        float n = (l - m) / Math.max(l, 1.0E-4F);
        float o = luma(g, h, i);
        float p = step(0.78F, 0.9F, n) * step(0.008F, 0.02F, l);
        float q = step(0.2F, 0.42F, n);
        float r = step(0.28F, 0.42F, j);
        float s = step(0.7F, 0.82F, j);
        float t = step(0.14F, 0.3F, o) * r;
        float u = Math.min(3.0F, o / 0.0155F);
        float v = Math.min(2.2F, o / 0.105F);
        float w = Math.min(1.4F, o / 0.36F);
        float x = Math.min(2.5F, (float) Math.pow(o / 0.003F, 0.7));
        float y = Math.min(1.6F, l / 0.12F);

        for (int z = 0; z < 3; z++) {
            float ba = (f[z] + (f[4 + z] - f[z]) * q) * u;
            float bb = f[16 + z] * x;
            bb += (ba - bb) * r;
            bb += (f[8 + z] * v - bb) * s;
            bb += (f[12 + z] * w - bb) * t;
            bb += (f[20 + z] * y - bb) * p;
            k[z] = bb;
        }
    }

    static {
        design(
                10592682, 7434618, 1579035, 2565930, 8684686, 14342884, 1579035, 7434618, 5922674,
                12897504, 16777215);
        design(
                8037111, 4020641, 1185322, 2759498, 2766176, 8037111, 3021390, 16217742, 6959056,
                7119615, 14218495);
        design(
                13346551, 10513621, 1973806, 4534351, 4540250, 13933764, 3813202, 9757397, 8015840,
                13346551, 16770292);
        design(
                8962256, 6193580, 2370102, 2907268, 5003890, 12898012, 2241614, 6349055, 3107496,
                6083828, 15793151);
        design(
                16758062, 14256384, 1314310, 3809798, 3024672, 14719532, 1182212, 12741120,
                12601856, 16754718, 16773304);
        design(
                16743998, 13061391, 1837598, 4854320, 4857670, 15763528, 3019808, 14692458,
                12587130, 16742960, 16769162);
        design(
                16720452, 11210019, 1180678, 3672080, 3803666, 10259598, 2754572, 12585504, 9437210,
                16718390, 16756896);
        design(
                16729343, 12255419, 656920, 2361936, 1970752, 14703848, 1444902, 2148607, 3809535,
                16727295, 13169919);
        design(
                16739226, 12990569, 1969684, 4856876, 8276568, 15774876, 4069928, 14698616,
                12589144, 16736916, 16770784);
        design(
                8086015, 4465356, 328716, 1576000, 789274, 10654975, 919586, 5908735, 2754768,
                8017407, 15261951);
        design(
                13988095, 9449676, 1444386, 4854896, 5909632, 13215964, 1840166, 11546864, 7999712,
                14182655, 16771839);
        design(
                5093631, 2519728, 398368, 670298, 1327198, 10274008, 667704, 2154751, 20696,
                3716351, 14221306);
        design(
                7397375, 2855347, 3690590, 6196388, 10796744, 11850976, 1849932, 2148607, 1081552,
                5297407, 16777215);
        design(
                2746576, 1544830, 268314, 6957596, 940636, 6346948, 1844262, 16742994, 32912,
                2289876, 15269876);
        design(
                65345, 47920, 198148, 270348, 1054226, 2664522, 399372, 41008, 31266, 65345,
                13696988);
        design(
                11075410, 6734870, 922632, 2902540, 2763804, 13691964, 1976848, 11067408, 6987776,
                12910396, 16449496);
        design(
                16766720, 12886016, 2759688, 6964232, 11568160, 14204016, 3413000, 14715392,
                13658112, 16762912, 16775384);
        design(
                4878245, 2771072, 1055274, 1849976, 2903176, 11056324, 2765890, 3832032, 1591504,
                5937407, 14741759);
        design(
                15263976, 8947848, 526344, 3158064, 1710618, 12500670, 5263440, 10526880, 7368816,
                14737632, 16777215);
        design(
                3816000, 1842208, 394759, 921105, 1381656, 9213350, 657932, 2500140, 2763316,
                8423584, 14474470);
        design(
                1118481, 4473924, 11053232, 13684950, 15000810, 2763310, 10132130, 8026756, 8161960,
                15266047, 16777215);
        design(
                16729344, 13378048, 656386, 9052164, 2234904, 14176284, 1181702, 16734736, 15215104,
                16737296, 16769120);
        design(
                16755400, 13915770, 4857904, 12083326, 14719668, 12891312, 2758182, 15228044,
                14692460, 16748728, 16774392);
        design(
                16032353, 12607520, 1444870, 4857872, 9062948, 6072464, 2759184, 3711112, 12599304,
                16752720, 16773328);
        design(
                14753070, 11735583, 6948880, 11538464, 12895434, 12063780, 5901334, 14753070,
                12582928, 16722492, 16771300);
        design(
                16106818, 12092939, 789258, 1709584, 2236187, 14200392, 920586, 6966280, 13137920,
                16758784, 16774338);
        design(
                2046568, 3825566, 792628, 2375802, 1848420, 14207136, 10260600, 4089544, 2113744,
                6983935, 16774362);
        design(
                4973488, 2792568, 1317147, 1854012, 2896438, 13168864, 2237992, 2797704, 39024,
                3997632, 15400952);
        design(
                15222140, 15895216, 10102864, 15222140, 15258842, 14438016, 11569300, 15895216,
                15212656, 16738978, 16777215);
        design(
                10185727, 15909198, 1575984, 3808384, 3678316, 13672504, 2100794, 9064703, 6299888,
                10514687, 16770186);
        design(
                16734774, 3847935, 660508, 5903368, 2379882, 10013920, 5901830, 16730650, 14688256,
                16738864, 16771232);
        design(
                950182, 3453910, 678520, 1873080, 10277068, 1738408, 403004, 3459304, 37072,
                2673904, 16056319);
        design(
                6196026, 9286751, 2768412, 6982204, 5796924, 13947572, 1972752, 9286751, 3837984,
                10020968, 16449504);
    }

    private static final class Mood {
        final float[] target = new float[40];
        final float[] live = new float[40];
        int revision = Integer.MIN_VALUE;
        int key;
        boolean chroma;
        boolean started;

        void update(boolean bl, double d) {
            boolean bl1 = bl && Chroma.active();
            int i = ClarityConfig.revision() * 2 + (bl ? 1 : 0);
            if (bl1) {
                GothicTheme.fill(GothicTheme.rainbow(), this.target);
                this.chroma = true;
                this.revision = Integer.MIN_VALUE;
                this.key = 1;
            } else if (i != this.revision || this.chroma) {
                this.revision = i;
                this.chroma = false;
                JsonElement jsonElement = ClarityConfig.getCurrent().get("__theme");
                JsonObject jsonObject =
                        jsonElement != null && jsonElement.isJsonObject()
                                ? jsonElement.getAsJsonObject()
                                : null;
                JsonElement jsonElement1 = jsonObject == null ? null : jsonObject.get("enabled");
                boolean bl2 =
                        bl
                                && (jsonElement1 == null
                                        || !jsonElement1.isJsonPrimitive()
                                        || jsonElement1.getAsBoolean());
                if (bl2) {
                    int[] j = GothicTheme.pick(jsonObject);
                    GothicTheme.fill(j, this.target);
                    this.key = Arrays.hashCode(j) | 2;
                } else {
                    this.target[36] = 0.0F;
                    this.key = 0;
                }
            }

            if (this.started && this.live[36] == this.target[36]) {
                float f = (float) (1.0 - Math.exp(-d * 9.0));

                for (int k = 0; k < 36; k++) {
                    this.live[k] = this.live[k] + (this.target[k] - this.live[k]) * f;
                }
            } else {
                System.arraycopy(this.target, 0, this.live, 0, 40);
                this.started = true;
            }
        }

    }
}
