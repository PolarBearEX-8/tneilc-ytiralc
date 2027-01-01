package dev.clarity.render.world;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import dev.clarity.Clarity;
import dev.clarity.render.GLCompat;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryUtil;

public final class WorldWave {
    public static final int K_NONE = 0;
    public static final int K_PLANT = 1;
    public static final int K_GRASS = 2;
    public static final int K_TALL_LO = 3;
    public static final int K_TALL_HI = 4;
    public static final int K_TGRASS_LO = 5;
    public static final int K_TGRASS_HI = 6;
    public static final int K_LEAVES = 7;
    public static final int K_VINE = 8;
    public static final int K_HANGING = 9;
    public static final int K_WATER = 10;
    public static final int K_LILY = 11;
    public static final int K_COLUMN = 12;
    private static final float NUDGE = 0.0625F;
    private static final Map<String, WorldWave.Rec> sprites = new ConcurrentHashMap<>();
    private static volatile int atlasW;
    private static volatile int atlasH;
    private static volatile long lastSpriteAt;
    private static volatile int generation;
    private static int maskGen = -1;
    private static int maskTex = 0;
    private static int maskF = 1;
    private static Method mAtlas;
    private static Method mContents;
    private static Method mName;
    private static Method mX;
    private static Method mY;
    private static Method mW;
    private static Method mH;
    private static Field fU0;
    private static Field fU1;
    private static Field fV0;
    private static Field fV1;
    private static boolean reflectFailed;
    private static final Pattern VERTEX = Pattern.compile("\\bVertexData\\s+(\\w+)\\s*=\\s*decodeVertex\\s*\\([^;]*;");
    private static final Pattern MAIN = Pattern.compile("\\bvoid\\s+main\\s*\\(\\s*(void)?\\s*\\)");
    private static volatile boolean patchedAny;
    private static int foreign = -1;
    private static final String DECL = "\nuniform vec4 clarity_W0;\nuniform vec4 clarity_W1;\nuniform vec4 clarity_W2;\nuniform vec4 clarity_W3;\nuniform mat4 clarity_VP;\nuniform mat4 clarity_IVP;\nuniform sampler2D clarity_Mask;\nvec2 clarity_uv;\nfloat clarity_y;\n";
    private static final String BODY = "\nvoid main() {\n    clarity_vanilla_main();\n    if (clarity_W0.x < 0.5) return;\n    ivec2 ms = textureSize(clarity_Mask, 0);\n    vec2 mu = clarity_uv * vec2(ms);\n    vec2 fr = fract(mu * clarity_W2.w);\n    int kind;\n    float t;\n    if (any(lessThan(fr, vec2(0.02))) || any(greaterThan(fr, vec2(0.98)))) {\n\n\n\n        vec2 e = vec2(0.25 / clarity_W2.w);\n        ivec2 lo = clamp(ivec2(floor(mu - e)), ivec2(0), ms - 1), hi = clamp(ivec2(floor(mu + e)), ivec2(0), ms - 1);\n        if (int(texelFetch(clarity_Mask, lo, 0).r * 15.0 + 0.5) != 10\n                || int(texelFetch(clarity_Mask, ivec2(hi.x, lo.y), 0).r * 15.0 + 0.5) != 10\n                || int(texelFetch(clarity_Mask, ivec2(lo.x, hi.y), 0).r * 15.0 + 0.5) != 10\n                || int(texelFetch(clarity_Mask, hi, 0).r * 15.0 + 0.5) != 10) return;\n        kind = 10;\n        t = 0.0;\n    } else {\n        vec2 mk = texelFetch(clarity_Mask, clamp(ivec2(floor(mu)), ivec2(0), ms - 1), 0).rg;\n        kind = int(mk.r * 15.0 + 0.5);\n        if (kind == 0) return;\n        t = 1.0 - mk.g;\n    }\n    vec4 hc = clarity_IVP * gl_Position;\n    vec3 rel = hc.xyz / hc.w;\n    vec3 wp = rel + clarity_W3.xyz;\n    float T = clarity_W0.y, ws = clarity_W0.z;\n    vec2 wd = clarity_W1.xy;\n    float along = dot(wp.xz, wd), across = dot(wp.xz, vec2(-wd.y, wd.x));\n\n    float gust = 0.5 + 0.5 * sin(along * 0.11 - T * (0.9 + 0.6 * ws) + sin(across * 0.07 + T * 0.13) * 2.3);\n    gust = mix(1.0, gust * gust * 1.6 + 0.2, clarity_W0.w);\n    vec3 d = vec3(0.0);\n    float ph = dot(wp, vec3(0.61, 0.37, 0.53));\n    if (kind == 7 || kind == 8 || kind == 9 || kind == 12) {\n\n\n\n        float a = (kind == 7 ? 0.05 : kind == 8 ? 0.03 : kind == 9 ? 0.04 : 0.045)\n                * (kind <= 8 ? clarity_W2.x : clarity_W2.y) * (0.3 + ws);\n        d.x = sin(T * 1.9 + ph * 1.7) * 0.6 + sin(T * 3.3 + ph * 2.9) * 0.4;\n        d.z = sin(T * 2.3 + ph * 2.1 + 1.3) * 0.6 + sin(T * 3.7 + ph * 1.3) * 0.4;\n        d.y = kind >= 9 ? 0.0 : sin(T * 2.7 + ph * 2.4 + 2.1) * 0.35;\n        d *= a * (0.45 + 0.55 * gust);\n        d.xz += wd * ws * gust * a * 0.9;\n\n\n        float cap = kind == 8 ? 0.04 : 0.12, dl = length(d);\n        if (dl > cap) d *= cap / dl;\n    } else if (kind == 10 || kind == 11) {\n\n        float fy = fract(clarity_y);\n        if (kind == 10 && (fy < 0.02 || fy > 0.98)) return;\n        float a = clarity_W2.z * (0.3 + 0.7 * min(ws, 1.5));\n        float w1 = sin(along * 0.8 - T * 1.7 + sin(across * 0.3) * 0.8);\n        float w2 = sin(dot(wp.xz, vec2(0.83, -0.56)) * 1.45 - T * 2.3);\n        float w3 = sin(dot(wp.xz, vec2(-0.31, 0.95)) * 2.6 - T * 3.1);\n        d.y = (w1 * 0.55 + w2 * 0.3 + w3 * 0.15) * 0.035 * a;\n    } else {\n\n        bool tall = kind >= 3 && kind <= 6;\n        float hf = (kind == 3 || kind == 5) ? t * 0.5 : (kind == 4 || kind == 6) ? 0.5 + 0.5 * t : t;\n        float H = tall ? 2.0 : 1.0;\n        float a = clarity_W2.y * (0.25 + ws) * 0.16 * H;\n        vec2 sway = wd * ws * gust * 0.9 + vec2(sin(T * 2.1 + ph * 1.9), sin(T * 2.7 + ph * 1.4 + 1.7)) * (0.25 + 0.35 * gust);\n\n        vec2 lean = sway * a;\n        float ll = length(lean);\n        if (ll > 0.3 * H) lean *= 0.3 * H / ll;\n        d.xz = lean * hf * hf;\n\n        d.y = -dot(d.xz, d.xz) * 0.5 / max(0.2, H * hf);\n\n        if ((kind == 2 || kind == 5 || kind == 6) && clarity_W1.w > 0.0) {\n            float s = smoothstep(clarity_W1.z, clarity_W1.w, length(rel));\n            d.xz *= s;\n            d.y = d.y * s - hf * H * (1.0 - s);\n        }\n    }\n    if (dot(d, d) < 1e-12) return;\n    gl_Position = clarity_VP * vec4(rel + d, 1.0);\n}\n";
    static final int UNIT = 15;
    private static final Map<Integer, int[]> programs = new HashMap<>();
    private static final Map<Integer, Integer> uploaded = new HashMap<>();
    private static final int[] NOT_OURS = new int[0];
    private static int version = 1;
    private static int usedAt = -100;
    private static boolean maskBound;
    private static final float[] w0 = new float[4];
    private static final float[] w1 = new float[4];
    private static final float[] w2 = new float[4];
    private static final float[] w3 = new float[4];
    private static final float[] vp = new float[16];
    private static final float[] ivp = new float[16];
    private static final Matrix4f INV = new Matrix4f();

    private WorldWave() {}

    static int kindOf(String string) {
        if (string.endsWith("_leaves")) {
            return 7;
        }

        switch (string) {
            case "short_grass", "grass":
                return 2;
            case "tall_grass_bottom":
                return 5;
            case "tall_grass_top":
                return 6;
            case "water_still", "water_flow":
                return 10;
            case "lily_pad":
                return 11;
            case "vine":
                return 8;
            case "sugar_cane", "kelp", "kelp_plant", "twisting_vines", "twisting_vines_plant":
                return 12;
            case "weeping_vines", "weeping_vines_plant", "cave_vines", "cave_vines_lit", "cave_vines_plant", "cave_vines_plant_lit", "hanging_roots", "pale_hanging_moss", "pale_hanging_moss_tip":
                return 9;
            case "dandelion", "poppy", "blue_orchid", "allium", "azure_bluet", "red_tulip", "orange_tulip", "white_tulip", "pink_tulip", "oxeye_daisy", "cornflower", "lily_of_the_valley", "wither_rose", "torchflower", "open_eyeblossom", "closed_eyeblossom", "fern", "dead_bush", "seagrass", "nether_sprouts", "crimson_roots", "warped_roots", "short_dry_grass", "tall_dry_grass", "bush", "firefly_bush", "cactus_flower", "mangrove_propagule", "golden_dandelion", "firefly_bush_emissive":
                return 1;
            case "large_fern_bottom", "sunflower_bottom", "lilac_bottom", "rose_bush_bottom", "peony_bottom", "tall_seagrass_bottom", "pitcher_plant_bottom":
                return 3;
            case "large_fern_top", "sunflower_top", "sunflower_front", "sunflower_back", "lilac_top", "rose_bush_top", "peony_top", "tall_seagrass_top", "pitcher_plant_top":
                return 4;
            default:
                if (string.endsWith("_sapling")) {
                    return 1;
                } else {
                    return string.matches("(wheat|carrots|potatoes|beetroots|sweet_berry_bush|torchflower_crop)_stage\\d+") ? 1 : 0;
                }
        }
    }

    public static synchronized void onSprite(Object object) {
        if (!reflectFailed) {
            try {
                if (mAtlas == null) {
                    var class_ = object.getClass();

                    while (class_ != null && !class_.getSimpleName().equals("TextureAtlasSprite")) {
                        class_ = class_.getSuperclass();
                    }

                    if (class_ == null) {
                        class_ = object.getClass();
                    }

                    mAtlas = class_.getMethod("atlasLocation");
                    mContents = class_.getMethod("contents");
                    mX = class_.getMethod("getX");
                    mY = class_.getMethod("getY");
                    fU0 = class_.getDeclaredField("u0");
                    fU1 = class_.getDeclaredField("u1");
                    fV0 = class_.getDeclaredField("v0");
                    fV1 = class_.getDeclaredField("v1");

                    for (Field field : new Field[] {fU0, fU1, fV0, fV1}) {
                        field.setAccessible(true);
                    }
                }

                if (!String.valueOf(mAtlas.invoke(object)).contains("textures/atlas/blocks")) {
                    return;
                }

                Object object1 = mContents.invoke(object);
                if (mName == null) {
                    mName = object1.getClass().getMethod("name");
                    mW = object1.getClass().getMethod("width");
                    mH = object1.getClass().getMethod("height");
                }

                String string = String.valueOf(mName.invoke(object1));
                int s = string.indexOf(58);
                String string1 = s >= 0 ? string.substring(s + 1) : string;
                if (!string1.startsWith("block/")) {
                    return;
                }

                int t = kindOf(string1.substring(6));
                int i = ((Number) mW.invoke(object1)).intValue();
                int j = ((Number) mH.invoke(object1)).intValue();
                float f = fU0.getFloat(object);
                float g = fU1.getFloat(object);
                float h = fV0.getFloat(object);
                float k = fV1.getFloat(object);
                if (g - f <= 0.0F || k - h <= 0.0F) {
                    return;
                }

                int l = Math.round(i / (g - f));
                int m = Math.round(j / (k - h));
                long n = System.nanoTime();
                if (n - lastSpriteAt > 2000000000L || l != atlasW || m != atlasH) {
                    sprites.clear();
                    atlasW = l;
                    atlasH = m;
                }

                lastSpriteAt = n;
                if (t == 0) {
                    return;
                }

                int o = ((Number) mX.invoke(object)).intValue();
                int p = ((Number) mY.invoke(object)).intValue();
                sprites.put(string1, new WorldWave.Rec(t, o, p, i, j));
                float q = 0.0625F / l;
                float r = 0.0625F / m;
                fU0.setFloat(object, f + q);
                fU1.setFloat(object, g - q);
                fV0.setFloat(object, h + r);
                fV1.setFloat(object, k - r);
                generation++;
            } catch (Throwable throwable) {
                reflectFailed = true;
                Clarity.LOGGER.warn("[Clarity] World: couldn't read the block atlas, swaying plants are off", throwable);
            }
        }
    }

    private static void ensureMask() {
        if (maskGen != generation && atlasW > 0 && !sprites.isEmpty()) {
            if (System.nanoTime() - lastSpriteAt >= 500000000L) {
                int i = generation;
                int j = Math.max(atlasW, atlasH) > 4096 ? 2 : 1;
                int k = Math.max(1, atlasW / j);
                int l = Math.max(1, atlasH / j);
                ByteBuffer byteBuffer = MemoryUtil.memCalloc(k * l * 2);
                int m = GL11.glGetInteger(34016);

                try {
                    for (WorldWave.Rec rec : sprites.values()) {
                        int n = rec.x / j;
                        int o = rec.y / j;
                        int p = Math.min(k, (rec.x + rec.w) / j);
                        int q = Math.min(l, (rec.y + rec.h) / j);
                        int r = Math.max(1, q - o);

                        for (int s = o; s < q; s++) {
                            byte b =
                                    (byte)
                                            (r <= 1
                                                    ? 0
                                                    : Math.round(
                                                            (float) (s - o) / (r - 1) * 255.0F));

                            for (int t = n; t < p; t++) {
                                int u = (s * k + t) * 2;
                                byteBuffer.put(u, (byte) (rec.kind * 17));
                                byteBuffer.put(u + 1, b);
                            }
                        }
                    }

                    int v = GL11.glGetInteger(35055);
                    int[] w = unpackState();
                    GL13.glActiveTexture(33999);
                    if (maskTex == 0) {
                        maskTex = GL11.glGenTextures();
                    }

                    GL11.glBindTexture(3553, maskTex);
                    GL15.glBindBuffer(35052, 0);
                    unpackPlain(1);
                    GL11.glTexParameteri(3553, 10241, 9728);
                    GL11.glTexParameteri(3553, 10240, 9728);
                    GL11.glTexParameteri(3553, 33085, 0);
                    GL11.glTexImage2D(3553, 0, 33323, k, l, 0, 33319, 5121, byteBuffer);
                    unpackRestore(w);
                    GL15.glBindBuffer(35052, v);
                    maskF = j;
                    maskGen = i;
                    maskBound = false;
                } finally {
                    GL13.glActiveTexture(m);
                    MemoryUtil.memFree(byteBuffer);
                }
            }
        }
    }

    static int[] unpackState() {
        return new int[] {
            GL11.glGetInteger(3314),
            GL11.glGetInteger(3315),
            GL11.glGetInteger(3316),
            GL11.glGetInteger(3317)
        };
    }

    static void unpackPlain(int i) {
        GL11.glPixelStorei(3314, 0);
        GL11.glPixelStorei(3315, 0);
        GL11.glPixelStorei(3316, 0);
        GL11.glPixelStorei(3317, i);
    }

    static void unpackRestore(int[] i) {
        GL11.glPixelStorei(3314, i[0]);
        GL11.glPixelStorei(3315, i[1]);
        GL11.glPixelStorei(3316, i[2]);
        GL11.glPixelStorei(3317, i[3]);
    }

    static boolean isTerrain(String string) {
        return string.contains("gl_Position")
                && !string.contains("clarity_")
                && string.contains("CameraBlockPos)")
                && string.contains("CameraOffset;")
                && string.contains(" UV0;")
                && VERTEX.matcher(string).find();
    }

    public static String patchSource(String string) {
        if (string != null && isTerrain(string)) {
            try {
                String string1 = build(string);
                if (string1 == null) {
                    return string;
                } else if (!compiles(string1)) {
                    Clarity.LOGGER.warn("[Clarity] World: the terrain shader rewrite didn't compile here, swaying is off");
                    return string;
                } else {
                    patchedAny = true;
                    return string1;
                }
            } catch (Throwable throwable) {
                return string;
            }
        } else {
            return string;
        }
    }

    static String build(String string) {
        Matcher matcher = MAIN.matcher(string);
        if (!matcher.find()) {
            return null;
        }

        Matcher matcher1 = VERTEX.matcher(string);
        if (!matcher1.find(matcher.end())) {
            return null;
        }

        String string6 = string.substring(0, matcher.start());
        String string7 = string.substring(matcher.end(), matcher1.end());
        String string8 = matcher1.group(1);
        String string9 = matcher1.group(1);
        String string5 = String.valueOf(string.substring(matcher1.end()));
        String string4 = String.valueOf(string9);
        String string3 = String.valueOf(string8);
        String string2 = String.valueOf(string7);
        String string1 = String.valueOf(string6);
        return string1
                + "\nuniform vec4 clarity_W0;\nuniform vec4 clarity_W1;\nuniform vec4 clarity_W2;\nuniform vec4 clarity_W3;\nuniform mat4 clarity_VP;\nuniform mat4 clarity_IVP;\nuniform sampler2D clarity_Mask;\nvec2 clarity_uv;\nfloat clarity_y;\n\nvoid clarity_vanilla_main()"
                + string2
                + "\n    clarity_uv = "
                + string3
                + ".UV0;\n    clarity_y = "
                + string4
                + ".position.y;"
                + string5
                + "\nvoid main() {\n    clarity_vanilla_main();\n    if (clarity_W0.x < 0.5) return;\n    ivec2 ms = textureSize(clarity_Mask, 0);\n    vec2 mu = clarity_uv * vec2(ms);\n    vec2 fr = fract(mu * clarity_W2.w);\n    int kind;\n    float t;\n    if (any(lessThan(fr, vec2(0.02))) || any(greaterThan(fr, vec2(0.98)))) {\n\n\n\n        vec2 e = vec2(0.25 / clarity_W2.w);\n        ivec2 lo = clamp(ivec2(floor(mu - e)), ivec2(0), ms - 1), hi = clamp(ivec2(floor(mu + e)), ivec2(0), ms - 1);\n        if (int(texelFetch(clarity_Mask, lo, 0).r * 15.0 + 0.5) != 10\n                || int(texelFetch(clarity_Mask, ivec2(hi.x, lo.y), 0).r * 15.0 + 0.5) != 10\n                || int(texelFetch(clarity_Mask, ivec2(lo.x, hi.y), 0).r * 15.0 + 0.5) != 10\n                || int(texelFetch(clarity_Mask, hi, 0).r * 15.0 + 0.5) != 10) return;\n        kind = 10;\n        t = 0.0;\n    } else {\n        vec2 mk = texelFetch(clarity_Mask, clamp(ivec2(floor(mu)), ivec2(0), ms - 1), 0).rg;\n        kind = int(mk.r * 15.0 + 0.5);\n        if (kind == 0) return;\n        t = 1.0 - mk.g;\n    }\n    vec4 hc = clarity_IVP * gl_Position;\n    vec3 rel = hc.xyz / hc.w;\n    vec3 wp = rel + clarity_W3.xyz;\n    float T = clarity_W0.y, ws = clarity_W0.z;\n    vec2 wd = clarity_W1.xy;\n    float along = dot(wp.xz, wd), across = dot(wp.xz, vec2(-wd.y, wd.x));\n\n    float gust = 0.5 + 0.5 * sin(along * 0.11 - T * (0.9 + 0.6 * ws) + sin(across * 0.07 + T * 0.13) * 2.3);\n    gust = mix(1.0, gust * gust * 1.6 + 0.2, clarity_W0.w);\n    vec3 d = vec3(0.0);\n    float ph = dot(wp, vec3(0.61, 0.37, 0.53));\n    if (kind == 7 || kind == 8 || kind == 9 || kind == 12) {\n\n\n\n        float a = (kind == 7 ? 0.05 : kind == 8 ? 0.03 : kind == 9 ? 0.04 : 0.045)\n                * (kind <= 8 ? clarity_W2.x : clarity_W2.y) * (0.3 + ws);\n        d.x = sin(T * 1.9 + ph * 1.7) * 0.6 + sin(T * 3.3 + ph * 2.9) * 0.4;\n        d.z = sin(T * 2.3 + ph * 2.1 + 1.3) * 0.6 + sin(T * 3.7 + ph * 1.3) * 0.4;\n        d.y = kind >= 9 ? 0.0 : sin(T * 2.7 + ph * 2.4 + 2.1) * 0.35;\n        d *= a * (0.45 + 0.55 * gust);\n        d.xz += wd * ws * gust * a * 0.9;\n\n\n        float cap = kind == 8 ? 0.04 : 0.12, dl = length(d);\n        if (dl > cap) d *= cap / dl;\n    } else if (kind == 10 || kind == 11) {\n\n        float fy = fract(clarity_y);\n        if (kind == 10 && (fy < 0.02 || fy > 0.98)) return;\n        float a = clarity_W2.z * (0.3 + 0.7 * min(ws, 1.5));\n        float w1 = sin(along * 0.8 - T * 1.7 + sin(across * 0.3) * 0.8);\n        float w2 = sin(dot(wp.xz, vec2(0.83, -0.56)) * 1.45 - T * 2.3);\n        float w3 = sin(dot(wp.xz, vec2(-0.31, 0.95)) * 2.6 - T * 3.1);\n        d.y = (w1 * 0.55 + w2 * 0.3 + w3 * 0.15) * 0.035 * a;\n    } else {\n\n        bool tall = kind >= 3 && kind <= 6;\n        float hf = (kind == 3 || kind == 5) ? t * 0.5 : (kind == 4 || kind == 6) ? 0.5 + 0.5 * t : t;\n        float H = tall ? 2.0 : 1.0;\n        float a = clarity_W2.y * (0.25 + ws) * 0.16 * H;\n        vec2 sway = wd * ws * gust * 0.9 + vec2(sin(T * 2.1 + ph * 1.9), sin(T * 2.7 + ph * 1.4 + 1.7)) * (0.25 + 0.35 * gust);\n\n        vec2 lean = sway * a;\n        float ll = length(lean);\n        if (ll > 0.3 * H) lean *= 0.3 * H / ll;\n        d.xz = lean * hf * hf;\n\n        d.y = -dot(d.xz, d.xz) * 0.5 / max(0.2, H * hf);\n\n        if ((kind == 2 || kind == 5 || kind == 6) && clarity_W1.w > 0.0) {\n            float s = smoothstep(clarity_W1.z, clarity_W1.w, length(rel));\n            d.xz *= s;\n            d.y = d.y * s - hf * H * (1.0 - s);\n        }\n    }\n    if (dot(d, d) < 1e-12) return;\n    gl_Position = clarity_VP * vec4(rel + d, 1.0);\n}\n";
    }

    public static boolean available() {
        return patchedAny
                && !reflectFailed
                && maskReady()
                && version - usedAt <= 3
                && !foreignChunks();
    }

    private static boolean maskReady() {
        return maskTex != 0 && maskGen == generation;
    }

    private static boolean foreignChunks() {
        if (foreign < 0) {
            foreign = 0;

            for (String string : new String[] {"net.caffeinemc.mods.sodium.client.SodiumClientMod", "me.jellysquid.mods.sodium.client.SodiumClientMod", "net.irisshaders.iris.Iris", "net.coderbot.iris.Iris"}) {
                try {
                    Class.forName(string, false, WorldWave.class.getClassLoader());
                    foreign = 1;
                    break;
                } catch (Throwable throwable) {
                }
            }
        }

        return foreign == 1;
    }

    private static boolean compiles(String string) {
        int i = GL20.glCreateShader(35633);
        int j = 0;
        int k = 0;

        try {
            GLCompat.shaderSource(i, string);
            GL20.glCompileShader(i);
            if (GL20.glGetShaderi(i, 35713) != 1) {
                return false;
            }

            Matcher matcher = Pattern.compile("(?m)^\\s*#version[^\\n]*").matcher(string);
            j = GL20.glCreateShader(35632);
            String string1 = String.valueOf(matcher.find() ? matcher.group().trim() : "#version 330");
            GLCompat.shaderSource(j, string1 + "\nout vec4 clarity_o;\nvoid main() { clarity_o = vec4(1.0); }\n");
            GL20.glCompileShader(j);
            if (GL20.glGetShaderi(j, 35713) != 1) {
                return true;
            }

            k = GL20.glCreateProgram();
            GL20.glAttachShader(k, i);
            GL20.glAttachShader(k, j);
            GL20.glLinkProgram(k);
            return GL20.glGetProgrami(k, 35714) == 1;
        } finally {
            if (k != 0) {
                GL20.glDeleteProgram(k);
            }

            if (j != 0) {
                GL20.glDeleteShader(j);
            }

            GL20.glDeleteShader(i);
        }
    }

    public static void onUseProgram(int i) {
        if (i != 0 && patchedAny) {
            try {
                useProgram(i);
            } catch (Throwable throwable) {
                programs.put(i, NOT_OURS);
            }
        }
    }

    private static void useProgram(int i) {
        int[] j = (int[]) programs.get(i);
        if (j == null) {
            if (GL20.glGetUniformLocation(i, "clarity_W0") < 0) {
                j = NOT_OURS;
            } else {
                j = new int[7];
                String[] strings =
                        new String[] {
                            "clarity_W0", "clarity_W1", "clarity_W2", "clarity_W3", "clarity_VP", "clarity_IVP", "clarity_Mask"
                        };

                for (int k = 0; k < 7; k++) {
                    j[k] = GL20.glGetUniformLocation(i, strings[k]);
                }

                if (j[6] >= 0) {
                    GL20.glUniform1i(j[6], 15);
                }
            }

            programs.put(i, j);
            uploaded.remove(i);
        }

        if (j.length != 0) {
            usedAt = version;
            Integer integer = (Integer) uploaded.get(i);
            if (integer == null || integer != version) {
                uploaded.put(i, version);
                boolean bl = w0[0] > 0.5F && maskReady();
                GL20.glUniform4f(j[0], bl ? 1.0F : 0.0F, w0[1], w0[2], w0[3]);
                if (bl) {
                    GL20.glUniform4f(j[1], w1[0], w1[1], w1[2], w1[3]);
                    GL20.glUniform4f(j[2], w2[0], w2[1], w2[2], maskF);
                    GL20.glUniform4f(j[3], w3[0], w3[1], w3[2], 0.0F);
                    GL20.glUniformMatrix4fv(j[4], false, vp);
                    GL20.glUniformMatrix4fv(j[5], false, ivp);
                    if (!maskBound) {
                        int l = GL11.glGetInteger(34016);

                        try {
                            GL13.glActiveTexture(33999);
                            GL11.glBindTexture(3553, maskTex);
                            GL33.glBindSampler(15, 0);
                        } finally {
                            GL13.glActiveTexture(l);
                        }

                        maskBound = true;
                    }
                }
            }
        }
    }

    public static void onDeleteProgram(int i) {
        programs.remove(i);
        uploaded.remove(i);
    }

    public static void update(
            boolean bl,
            double d,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float l,
            float m,
            float n,
            Matrix4f matrix4f,
            double e,
            double o,
            double p) {
        if (bl) {
            ensureMask();
        }

        w0[0] = bl ? 1.0F : 0.0F;
        w0[1] = (float) (d % 3600.0);
        w0[2] = f;
        w0[3] = g;
        w1[0] = h;
        w1[1] = i;
        w1[2] = m;
        w1[3] = n;
        w2[0] = j;
        w2[1] = k;
        w2[2] = l;
        w3[0] = (float) (e - Math.floor(e / 1024.0) * 1024.0);
        w3[1] = (float) (o - Math.floor(o / 1024.0) * 1024.0);
        w3[2] = (float) (p - Math.floor(p / 1024.0) * 1024.0);
        matrix4f.get(vp);
        INV.set(matrix4f).invert().get(ivp);
        maskBound = false;
        version++;
    }

    public static void off() {
        if (w0[0] != 0.0F) {
            w0[0] = 0.0F;
            version++;
        }
    }

    public static void rebind() {
        maskBound = false;
    }

    private record Rec(int kind, int x, int y, int w, int h) {}
}
