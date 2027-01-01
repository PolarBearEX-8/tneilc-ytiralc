package dev.clarity.render.gothic;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import dev.clarity.Clarity;
import dev.clarity.compat.Textures;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.FogType;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.slf4j.Logger;

public final class GothicWorld {
    private static final Map<String, GothicWorld.Entry> ENTRIES = new HashMap<>();
    private static final ArrayDeque<Object[]> UPLOADS = new ArrayDeque<>();
    private static RenderType trail;
    private static Identifier trailId;
    private static boolean trailAsked;
    private static int generation;
    private static int trailKey;
    private static final float[] LIN = new float[256];
    private static final byte[] SRGB = new byte[4096];
    private static final float NOCK_Y = 0.065F;
    private static final float NOCK_Z = 0.099F;
    private static final float HALF = 0.541F;
    private static final float BEND = 0.1F;
    private static final float TUCK = 0.05F;
    private static final float DRAW = 0.3F;
    public static final Map<GothicStage.Weapon, float[][]> PLACES;
    private static final SpecialModelRenderer RENDERER;
    private static final Vector3fc[] EXTENTS;

    private GothicWorld() {}

    private static GothicWorld.Entry entry(String string, String string1) {
        String string5;
        if (string.startsWith(string1)) {
            string5 = string;
        } else {
            String string4 = String.valueOf(string1);
            String string3 = String.valueOf(string);
            string5 = string3 + "." + string4;
        }

        String string2 = string5;
        GothicWorld.Entry entry = (GothicWorld.Entry) ENTRIES.get(string2);
        if (entry == null) {
            entry = new GothicWorld.Entry();
            ENTRIES.put(string2, entry);
            bake(entry, string2, string, string1);
        } else if (entry.key != GothicTheme.key() && entry.baked) {
            bake(entry, string2, string, string1);
        }

        return entry;
    }

    private static void bake(
            GothicWorld.Entry entry, String string, String string1, String string2) {
        int i = generation;
        float[] f = GothicTheme.snapshot();
        entry.key = GothicTheme.key();
        entry.baked = false;
        GothicAssets.async(
                () -> {
                    try {
                        int[] k = new int[2];
                        int[] l = new int[2];
                        int[] m = new int[2];
                        String string6 = String.valueOf(string2);
                        byte[] b = GothicAssets.picture("world/" + string6, k);
                        String string7 = String.valueOf(string2);
                        byte[] c = GothicAssets.picture("world/" + string7 + "_e", k);
                        if (entry.mesh == null) {
                            String string8 = String.valueOf(string1);
                            entry.mesh =
                                    parse(
                                            new String(
                                                    GothicAssets.bytes(
                                                            "world/" + string8 + ".obj"),
                                                    StandardCharsets.US_ASCII),
                                            string2,
                                            c,
                                            k[0],
                                            k[1]);
                        }

                        if (f[36] > 0.5F) {
                            String string9 = String.valueOf(string2);
                            byte[] d = GothicAssets.picture("textures/" + string9 + "_albedo", l);
                            String string10 = String.valueOf(string2);
                            byte[] e = GothicAssets.picture("textures/" + string10 + "_orm", m);
                            recolor(f, b, d, e, k[0], k[1], l[0] / k[0], m[0] / k[0]);
                        }

                        curve(c, 0.7F, 2.6F);
                        heat(f, c);
                        queue(i, entry, string, b, k[0], k[1], 0);
                        String string11 = String.valueOf(string);
                        queue(i, entry, string11 + "_e", c, k[0], k[1], 1);
                    } catch (Throwable throwable) {
                        Logger logger = Clarity.LOGGER;
                        String string12 = String.valueOf(string1);
                        logger.warn("[Clarity] Gothic Arms could not load " + string12, throwable);
                    }
                });
    }

    private static byte srgb(float f) {
        return SRGB[Math.max(0, Math.min(4095, Math.round(f * 4095.0F)))];
    }

    private static void recolor(
            float[] f, byte[] b, byte[] c, byte[] d, int i, int j, int k, int l) {
        float[] g = new float[3];

        for (int m = 0; m < j; m++) {
            for (int n = 0; n < i; n++) {
                int o = (m * i + n) * 4;
                int p = (m * k * i + n) * k * 4;
                int q = (m * l * i + n) * l * 4;
                float h = LIN[c[p] & 0xFF];
                float r = LIN[c[p + 1] & 0xFF];
                float s = LIN[c[p + 2] & 0xFF];
                GothicTheme.zones(f, h, r, s, (d[q + 2] & 0xFF) / 255.0F, g);
                float t =
                        GothicTheme.luma(
                                        LIN[b[o] & 0xFF],
                                        LIN[b[o + 1] & 0xFF],
                                        LIN[b[o + 2] & 0xFF])
                                / Math.max(0.0015F, GothicTheme.luma(h, r, s));
                t = 0.35F + 0.65F * Math.min(2.2F, t);

                for (int u = 0; u < 3; u++) {
                    b[o + u] = srgb(g[u] * t);
                }
            }
        }
    }

    private static void heat(float[] f, byte[] b) {
        if (!(f[36] < 0.5F)) {
            float[] g = new float[3];

            for (int c = 0; c < b.length; c += 4) {
                if (b[c] != 0) {
                    for (int i = 0; i < 3; i++) {
                        g[i] = LIN[b[c + i] & 0xFF];
                    }

                    GothicTheme.heat(f, g);

                    for (int j = 0; j < 3; j++) {
                        b[c + j] = srgb(g[j]);
                    }
                }
            }
        }
    }

    private static void curve(byte[] b, float f, float g) {
        byte[] c = new byte[256];

        for (int i = 0; i < 256; i++) {
            c[i] = (byte) Math.min(255, Math.round(255.0F * g * (float) Math.pow(i / 255.0F, f)));
        }

        for (int j = 0; j < b.length; j++) {
            if ((j & 3) != 3) {
                b[j] = c[b[j] & 0xFF];
            }
        }
    }

    private static void queue(
            int i, GothicWorld.Entry entry, String string, byte[] b, int j, int k, int l) {
        ArrayList<byte[]> arrayList = new ArrayList<>();
        arrayList.add(b);
        arrayList.addAll(GothicTextures.mips(b, j, k, true));
        synchronized (UPLOADS) {
            UPLOADS.add(new Object[] {i, entry, string, j, k, arrayList.toArray(new byte[0][]), l});
        }
    }

    public static void pump() {
        Object[] objects;
        synchronized (UPLOADS) {
            objects = (Object[]) UPLOADS.poll();
        }

        if (objects != null && (Integer) objects[0] == generation) {
            GothicWorld.Entry entry = (GothicWorld.Entry) objects[1];
            String string2 = "clarity";
            String string = String.valueOf(String.valueOf(objects[2]));
            Identifier identifier = Identifier.fromNamespaceAndPath(string2, "gothic/" + string);
            String string1 = String.valueOf(String.valueOf(objects[2]));
            Textures.register(
                    identifier,
                    new GothicGpu.WorldTexture(
                            "Gothic " + string1,
                            (Integer) objects[3],
                            (Integer) objects[4],
                            (byte[][]) objects[5]));
            if (entry == null) {
                trailId = identifier;
                trail = RenderTypes.energySwirl(identifier, 0.0F, 0.0F);
            } else if ((Integer) objects[6] == 1) {
                entry.glowId = identifier;
                entry.glow = RenderTypes.energySwirl(identifier, 0.0F, 0.0F);
                entry.baked = true;
            } else {
                entry.solidId = identifier;
                entry.solid = RenderTypes.entityCutoutCull(identifier);
            }
        }
    }

    private static GothicWorld.Mesh parse(String string, String string1, byte[] b, int i, int j) {
        float[] f = new float[12288];
        float[] g = new float[8192];
        float[] h = new float[12288];
        float[] k = new float[98304];
        int l = 0;
        int m = 0;
        int n = 0;
        int o = 0;
        boolean bl = true;
        String string3 = String.valueOf(string1);
        boolean bl1 = string.contains("usemtl " + string3);

        for (String string2 : string.split("\n")) {
            if (string2.length() >= 3) {
                if (bl1 && string2.startsWith("usemtl ")) {
                    bl = string2.substring(7).trim().equals(string1);
                } else {
                    char c = string2.charAt(0);
                    char d = string2.charAt(1);
                    if (c == 'v') {
                        String[] strings2 = string2.trim().split("\\s+");
                        if (d == ' ') {
                            if (l + 3 > f.length) {
                                f = Arrays.copyOf(f, f.length * 2);
                            }

                            for (int x = 0; x < 3; x++) {
                                f[l++] = Float.parseFloat(strings2[x + 1]);
                            }
                        } else if (d == 't') {
                            if (m + 2 > g.length) {
                                g = Arrays.copyOf(g, g.length * 2);
                            }

                            g[m++] = Float.parseFloat(strings2[1]);
                            g[m++] = 1.0F - Float.parseFloat(strings2[2]);
                        } else if (d == 'n') {
                            if (n + 3 > h.length) {
                                h = Arrays.copyOf(h, h.length * 2);
                            }

                            for (int w = 0; w < 3; w++) {
                                h[n++] = Float.parseFloat(strings2[w + 1]);
                            }
                        }
                    } else if (bl && c == 'f' && d == ' ') {
                        String[] strings = string2.trim().split("\\s+");

                        for (int p = 2; p + 1 < strings.length; p++) {
                            for (int q : new int[] {1, p, p + 1}) {
                                String[] strings1 = strings[q].split("/");
                                int r = (Integer.parseInt(strings1[0]) - 1) * 3;
                                int s = (Integer.parseInt(strings1[1]) - 1) * 2;
                                int t = (Integer.parseInt(strings1[2]) - 1) * 3;
                                if (o + 8 > k.length) {
                                    k = Arrays.copyOf(k, k.length * 2);
                                }

                                k[o++] = f[r];
                                k[o++] = f[r + 1];
                                k[o++] = f[r + 2];
                                k[o++] = g[s];
                                k[o++] = g[s + 1];
                                k[o++] = h[t];
                                k[o++] = h[t + 1];
                                k[o++] = h[t + 2];
                            }
                        }
                    }
                }
            }
        }

        GothicWorld.Mesh mesh = new GothicWorld.Mesh();
        mesh.solid = Arrays.copyOf(k, o);
        float[] u = new float[o];
        int e = 0;

        for (int v = 0; v < o; v += 24) {
            if (lit(mesh.solid, v, b, i, j)) {
                System.arraycopy(mesh.solid, v, u, e, 24);
                e += 24;
            }
        }

        mesh.glow = Arrays.copyOf(u, e);
        return mesh;
    }

    private static boolean lit(float[] f, int i, byte[] b, int j, int k) {
        float g = Math.min(f[i + 3], Math.min(f[i + 11], f[i + 19]));
        float h = Math.max(f[i + 3], Math.max(f[i + 11], f[i + 19]));
        float l = Math.min(f[i + 4], Math.min(f[i + 12], f[i + 20]));
        float m = Math.max(f[i + 4], Math.max(f[i + 12], f[i + 20]));
        int n = Math.max(0, (int) (g * j) - 2);
        int o = Math.min(j - 1, (int) (h * j) + 2);
        int p = Math.max(0, (int) (l * k) - 2);
        int q = Math.min(k - 1, (int) (m * k) + 2);

        for (int r = p; r <= q; r++) {
            for (int s = n; s <= o; s++) {
                int t = (r * j + s) * 4;
                if ((b[t] & 255) > 10 || (b[t + 1] & 255) > 10 || (b[t + 2] & 255) > 10) {
                    return true;
                }
            }
        }

        return false;
    }

    private static void emit(
            Pose pose,
            VertexConsumer vertexConsumer,
            float[] f,
            int i,
            int j,
            float g,
            float h,
            int k) {
        for (int b = 0; b < f.length; b += 24) {
            for (int l = 0; l < 4; l++) {
                int m = b + Math.min(l, 2) * 8;
                float n = f[m];
                float o = f[m + 1];
                float p = f[m + 2];
                if (h > 0.0F) {
                    float q = o - 0.065F;
                    float r = Math.min(1.2F, Math.abs(q) / 0.541F);
                    boolean bl = Math.abs(n) < 0.0025F && p > 0.0955F && p < 0.1025F;
                    float s =
                            bl
                                    ? Math.min(1.0F, r)
                                    : (r < 0.2F ? 0.0F : (r - 0.2F) * (r - 0.2F) / 0.64F);
                    p += h * (0.1F * s + (bl ? 0.3F * (1.0F - Math.min(1.0F, r)) : 0.0F));
                    o -= Math.signum(q) * h * 0.05F * s;
                }

                vertexConsumer
                        .addVertex(pose, n + f[m + 5] * g, o + f[m + 6] * g, p + f[m + 7] * g)
                        .setColor(k)
                        .setUv(f[m + 3], f[m + 4])
                        .setOverlay(j)
                        .setLight(i)
                        .setNormal(pose, f[m + 5], f[m + 6], f[m + 7]);
            }
        }
    }

    private static boolean murky(PoseStack poseStack) {
        Vector3f vector3f = poseStack.last().pose().getTranslation(new Vector3f());
        float f = vector3f.lengthSquared();
        if (f < 16.0F) {
            return false;
        }

        if (f > 2304.0F) {
            return true;
        }

        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.gameRenderer.mainCamera().getFogType() instanceof FogType fogType
                && fogType != FogType.NONE
                && fogType != FogType.ATMOSPHERIC;
    }

    private static void submit(
            GothicWorld.Entry entry,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int i,
            int j,
            boolean bl,
            float f,
            float g) {
        GothicWorld.Mesh mesh = entry.mesh;
        int k = GothicTheme.glowTint();
        submitNodeCollector.submitCustomGeometry(
                poseStack,
                entry.solid,
                (pose, vertexConsumer) -> emit(pose, vertexConsumer, mesh.solid, i, j, f, g, -1));
        if (bl && mesh.glow.length > 0) {
            submitNodeCollector.submitCustomGeometry(
                    poseStack,
                    entry.glow,
                    (pose, vertexConsumer) ->
                            emit(
                                    pose,
                                    vertexConsumer,
                                    mesh.glow,
                                    15728880,
                                    OverlayTexture.NO_OVERLAY,
                                    f,
                                    g,
                                    k));
        }
    }

    private static float[] p(
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float l,
            float m,
            float n,
            float o) {
        return new float[] {f, g, h, i, j, k, l, m, n, o};
    }

    private static Matrix4f matrix(GothicStage.Weapon weapon, GothicWorld.Place place, float f) {
        float[] g = ((float[][]) PLACES.get(weapon))[0];
        float h = place == GothicWorld.Place.HAND_LEFT ? -1.0F : 1.0F;
        float i = (float) (Math.PI / 180.0);
        Matrix4f matrix4f =
                new Matrix4f()
                        .translate(0.5F + g[7] * h, 0.5F + g[8], 0.5F + g[9])
                        .rotateXYZ(g[3] * i, g[4] * i * h, g[5] * i * h);
        if (weapon == GothicStage.Weapon.BOW) {
            float j = Math.max(0.0F, 1.0F - f * 7.0F);
            matrix4f.translate(0.01F * h * j, 0.065F - 0.095F * j, -0.03F - 0.035F * j)
                    .rotateX(0.6F * j)
                    .rotateY((float) Math.PI * h * j);
        }

        return matrix4f.scale(g[6]).translate(-g[0], -g[1], -g[2]);
    }

    public static GothicWorld.Place place(ItemDisplayContext itemDisplayContext) {
        return switch (itemDisplayContext) {
            case THIRD_PERSON_RIGHT_HAND -> GothicWorld.Place.HAND_RIGHT;
            case THIRD_PERSON_LEFT_HAND -> GothicWorld.Place.HAND_LEFT;
            default -> null;
        };
    }

    public static boolean item(
            ItemStackRenderState itemStackRenderState,
            GothicStage.Weapon weapon,
            GothicWorld.Place place,
            float f) {
        String string = String.valueOf(weapon.id);
        if (!entry(string + "_lod", weapon.id).ready()) {
            return false;
        }

        itemStackRenderState.clear();
        LayerRenderState layerRenderState = itemStackRenderState.newLayer();
        layerRenderState.setUsesBlockLight(false);
        layerRenderState.setExtents(() -> EXTENTS);
        layerRenderState.setupSpecialModel(RENDERER, new GothicWorld.Item(weapon, place, f));
        itemStackRenderState.appendModelIdentityElement(RENDERER);
        itemStackRenderState.appendModelIdentityElement(weapon);
        itemStackRenderState.appendModelIdentityElement(place);
        return true;
    }

    public static void warmBow() {
        entry("bow_lod", "bow");
        entry("arrow_lod", "arrow");
    }

    public static void preload() {
        for (GothicStage.Weapon weapon : GothicStage.Weapon.values()) {
            String string = String.valueOf(weapon.id);
            entry(string + "_lod", weapon.id);
        }

        entry("sniper_lod", "scope");
    }

    public static boolean arrow(
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            float f,
            float g,
            float h,
            int i,
            double d,
            float j) {
        GothicWorld.Entry entry = entry("arrow", "arrow");
        GothicWorld.Entry entry1 = entry("arrow_lod", "arrow");
        GothicWorld.Entry entry2 = d > 256.0 && entry1.ready() ? entry1 : entry;
        if (!entry2.ready()) {
            return false;
        }

        if (!trailAsked || trailKey != GothicTheme.key()) {
            trailAsked = true;
            trailKey = GothicTheme.key();
            int k = generation;
            float[] l = GothicTheme.snapshot();
            GothicAssets.async(
                    () -> {
                        try {
                            int[] s = new int[2];
                            byte[] b = GothicAssets.picture("textures/fx_trail", s);

                            for (int c = 0; c < b.length; c += 4) {
                                int t = b[c + 3] & 255;

                                for (int u = 0; u < 3; u++) {
                                    b[c + u] =
                                            (byte)
                                                    Math.min(
                                                            255,
                                                            Math.round(
                                                                    (b[c + u] & 255)
                                                                            * t
                                                                            / 255.0F
                                                                            * 1.43F));
                                }

                                b[c + 3] = -1;
                            }

                            heat(l, b);
                            queue(k, null, "trail", b, s[0], s[1], 1);
                        } catch (Throwable throwable) {
                            Clarity.LOGGER.warn("[Clarity] Gothic Arms could not load the arrow trail", throwable);
                        }
                    });
        }

        float p = (float) (Math.PI / 180.0);
        Matrix4f matrix4f = new Matrix4f().rotateY((f - 90.0F) * p).rotateZ(g * p);
        if (h > 0.0F) {
            matrix4f.rotateZ((float) (-Math.sin(h * 3.0F) * h) * p);
        }

        matrix4f.rotateY(-90.0F * p).translate(0.0F, 0.0F, 0.27F);
        poseStack.pushPose();
        poseStack.mulPose(matrix4f);
        boolean bl = !murky(poseStack);
        submit(
                entry2,
                poseStack,
                submitNodeCollector,
                i,
                OverlayTexture.NO_OVERLAY,
                bl,
                entry2 == entry1 ? 0.004F : 0.0F,
                0.0F);
        float m = Math.max(0.0F, Math.min(1.0F, j / 1.5F));
        if (trail != null && bl && m > 0.02F) {
            int n = GothicTheme.glowTint();
            int o =
                    0xFF000000
                            | Math.round((n >> 16 & 0xFF) * m) << 16
                            | Math.round((n >> 8 & 0xFF) * m) << 8
                            | Math.round((n & 0xFF) * m);
            submitNodeCollector.submitCustomGeometry(
                    poseStack,
                    trail,
                    (pose, vertexConsumer) -> {
                        for (int r = 0; r < 2; r++) {
                            for (int s = 0; s < 4; s++) {
                                float t = s != 0 && s != 3 ? 0.89F : -0.00999999F;
                                float u = (s < 2 ? 1.0F : -1.0F) * 0.0375F;
                                vertexConsumer
                                        .addVertex(pose, r == 0 ? u : 0.0F, r == 0 ? 0.0F : u, t)
                                        .setColor(o)
                                        .setUv(
                                                s != 0 && s != 3 ? 0.97F : 0.03F,
                                                s < 2 ? 0.03F : 0.97F)
                                        .setOverlay(OverlayTexture.NO_OVERLAY)
                                        .setLight(15728880)
                                        .setNormal(pose, 0.0F, 1.0F, 0.0F);
                            }
                        }
                    });
        }

        poseStack.popPose();
        return true;
    }

    public static void release() {
        generation++;
        synchronized (UPLOADS) {
            UPLOADS.clear();
        }

        for (var entry : ENTRIES.values()) {
            if (entry.solidId != null) {
                Textures.release(entry.solidId);
            }

            if (entry.glowId != null) {
                Textures.release(entry.glowId);
            }
        }

        ENTRIES.clear();
        if (trailId != null) {
            Textures.release(trailId);
        }

        trailId = null;
        trail = null;
        trailAsked = false;
    }

    static {
        for (int i = 0; i < 256; i++) {
            LIN[i] = GothicTheme.lin(i);
        }

        for (int j = 0; j < 4096; j++) {
            double d = j / 4095.0;
            SRGB[j] =
                    (byte)
                            Math.round(
                                    255.0
                                            * (d <= 0.0031308
                                                    ? d * 12.92
                                                    : 1.055 * Math.pow(d, 0.4166666666666667)
                                                            - 0.055));
        }

        PLACES = new EnumMap<>(GothicStage.Weapon.class);
        PLACES.put(
                GothicStage.Weapon.AK47,
                new float[][] {
                    p(0.0F, -0.11F, 0.105F, 17.2F, -14.3F, 0.0F, 1.05F, 0.0F, -0.005F, 0.08F)
                });
        PLACES.put(
                GothicStage.Weapon.PISTOL,
                new float[][] {
                    p(0.0F, -0.08F, 0.07F, 3.5F, -29.0F, 0.0F, 1.35F, 0.0F, -0.15F, 0.105F)
                });
        PLACES.put(
                GothicStage.Weapon.DAGGER,
                new float[][] {
                    p(0.0F, 0.0F, 0.06F, 70.0F, 0.0F, 0.0F, 1.5F, 0.0F, -0.125F, 0.09F)
                });
        PLACES.put(
                GothicStage.Weapon.BOW,
                new float[][] {p(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, -0.1F, 0.05F)});
        PLACES.put(
                GothicStage.Weapon.SNIPER,
                new float[][] {
                    p(0.0F, -0.12F, 0.115F, 17.2F, -14.3F, 0.0F, 1.05F, 0.0F, -0.005F, 0.08F)
                });
        RENDERER =
                new SpecialModelRenderer<GothicWorld.Item>() {
                    public void submit(
                            GothicWorld.Item item,
                            PoseStack poseStack,
                            SubmitNodeCollector submitNodeCollector,
                            int k,
                            int l,
                            boolean bl1,
                            int m) {
                        if (item != null) {
                            String string = String.valueOf(item.weapon.id);
                            GothicWorld.Entry entry =
                                    GothicWorld.entry(string + "_lod", item.weapon.id);
                            if (entry.ready()) {
                                poseStack.pushPose();
                                poseStack.mulPose(
                                        GothicWorld.matrix(item.weapon, item.place, item.pull));
                                boolean bl = !GothicWorld.murky(poseStack);
                                GothicWorld.submit(
                                        entry,
                                        poseStack,
                                        submitNodeCollector,
                                        k,
                                        l,
                                        bl,
                                        0.0F,
                                        item.pull);
                                if (item.weapon == GothicStage.Weapon.SNIPER) {
                                    GothicWorld.Entry entry1 =
                                            GothicWorld.entry("sniper_lod", "scope");
                                    if (entry1.ready()) {
                                        GothicWorld.submit(
                                                entry1,
                                                poseStack,
                                                submitNodeCollector,
                                                k,
                                                l,
                                                bl,
                                                0.0F,
                                                0.0F);
                                    }
                                }

                                if (item.pull > 0.0F) {
                                    GothicWorld.Entry entry2 =
                                            GothicWorld.entry("arrow_lod", "arrow");
                                    if (entry2.ready()) {
                                        poseStack.translate(
                                                0.0F, 0.065F, 0.099F + 0.3F * item.pull);
                                        GothicWorld.submit(
                                                entry2,
                                                poseStack,
                                                submitNodeCollector,
                                                k,
                                                l,
                                                bl,
                                                0.002F,
                                                0.0F);
                                    }
                                }

                                poseStack.popPose();
                            }
                        }
                    }

                    public void getExtents(Consumer<Vector3fc> consumer) {
                        for (Vector3fc vector3fc : GothicWorld.EXTENTS) {
                            consumer.accept(vector3fc);
                        }
                    }

                    public GothicWorld.Item extractArgument(ItemStack itemStack) {
                        return null;
                    }

                };
        EXTENTS =
                new Vector3fc[] {new Vector3f(0.0F, 0.35F, 0.0F), new Vector3f(1.0F, 0.65F, 1.0F)};
    }

    private static final class Entry {
        volatile GothicWorld.Mesh mesh;
        int key;
        boolean baked;
        RenderType solid;
        RenderType glow;
        Identifier solidId;
        Identifier glowId;

        boolean ready() {
            return this.mesh != null && this.solid != null && this.glow != null;
        }
    }

    private record Item(GothicStage.Weapon weapon, GothicWorld.Place place, float pull) {}

    private static final class Mesh {
        float[] solid;
        float[] glow;
    }

    public enum Place {
        HAND_RIGHT,
        HAND_LEFT;

        private static GothicWorld.Place[] $values() {
            return new GothicWorld.Place[] {HAND_RIGHT, HAND_LEFT};
        }

    }
}
