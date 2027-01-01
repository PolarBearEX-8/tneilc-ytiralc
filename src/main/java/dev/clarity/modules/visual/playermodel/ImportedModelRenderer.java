package dev.clarity.modules.visual.playermodel;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import dev.clarity.Clarity;
import dev.clarity.compat.DynamicTexture;
import dev.clarity.compat.MultiBufferSource;
import dev.clarity.compat.Textures;
import dev.clarity.modules.visual.EmoteModels;
import dev.clarity.modules.visual.PlayerModel;
import dev.clarity.render.ThroughWalls;
import dev.clarity.render.esp.ShaderEspRenderer;
import dev.clarity.util.ClResource;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;

public final class ImportedModelRenderer {
    private static volatile ImportedModel model;
    private static volatile String modelKey = "";
    private static volatile String loadingKey = "";
    private static volatile String error = "";
    private static final Map<ImportedModel, List> uploaded = new WeakHashMap<>();
    private static int textureSlot = 0;
    private static List<Identifier> textures = new ArrayList<>();
    private static Identifier white;
    private static final Map<String, String[]> BUILTIN =
            Map.of("Bacon Hair Boy", new String[] {"bacon/bacon.obj", "bacon/bacon.mtl", "bacon/Bacon1_diff.png", "bacon/Handle1_diff.png"});
    private static final Map<String, String> unpacked = new ConcurrentHashMap<>();
    private static final float[] P3 = new float[3];
    static final float[] STILL = new float[] {1.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 1.0F};
    private static final float[][] HANDS = new float[2][9];
    private static final double[] Q9 = new double[9];
    private static final float[][] RIG = new float[6][9];
    private static final float[] REST = new float[9];
    public static float[][] armRest;

    private ImportedModelRenderer() {}

    public static Path folder() {
        Path path = FabricLoader.getInstance().getGameDir().resolve("clarity").resolve("models");

        try {
            Files.createDirectories(path);
        } catch (Exception exception) {
        }

        return path;
    }

    public static List<String> files() {
        Path path = folder();
        ArrayList<String> arrayList = new ArrayList<>();

        try (Stream<Path> stream = Files.walk(path, 2)) {
            stream.filter(path1 -> Files.isRegularFile(path1))
                    .filter(ImportedModel::supported)
                    .forEach(
                            path2 ->
                                    arrayList.add(
                                            path.relativize(path2).toString().replace('\\', '/')));
        } catch (Exception exception) {
        }

        arrayList.sort(String.CASE_INSENSITIVE_ORDER);
        return arrayList;
    }

    public static String status() {
        if (!error.isEmpty()) {
            return error;
        }

        ImportedModel importedModel = model;
        if (!loadingKey.isEmpty() && !loadingKey.equals(modelKey)) {
            return "Loading…";
        }

        if (importedModel == null) {
            return "No model";
        }

        String string4 = importedModel.name;
        int i = importedModel.triangles;
        String string5;
        if (importedModel.note.isEmpty()) {
            string5 = "";
        } else {
            String string = String.valueOf(importedModel.note);
            string5 = " · " + string;
        }

        String string3 = String.valueOf(string5);
        String string2 = String.valueOf(i);
        String string1 = String.valueOf(string4);
        return string1 + " · " + string2 + " triangles" + string3;
    }

    public static boolean isBuiltin(String string) {
        return string != null && BUILTIN.containsKey(string);
    }

    public static String builtin(String string) {
        String[] strings = (String[]) BUILTIN.get(string);
        if (strings == null) {
            return "";
        }

        String string1 = (String) unpacked.get(string);
        if (string1 != null) {
            return string1;
        }

        try {
            Path path = folder().resolve("builtin");

            for (String string2 : strings) {
                String string3 = String.valueOf(string2);

                try (InputStream inputStream =
                        ClResource.stream(ImportedModelRenderer.class, "/assets/clarity/models/" + string3)) {
                    if (inputStream == null) {
                        String string5 = String.valueOf(string2);
                        String string4 = String.valueOf(string);
                        error = "The built-in model " + string4 + " is missing " + string5;
                        return "";
                    }

                    byte[] b = inputStream.readAllBytes();
                    Path path1 = path.resolve(string2);
                    Files.createDirectories(path1.getParent());
                    if (!Files.exists(path1) || Files.size(path1) != b.length) {
                        Files.write(path1, b);
                    }
                }
            }

            String string6 = String.valueOf(strings[0]);
            String string9 = "builtin/" + string6;
            unpacked.put(string, string9);
            return string9;
        } catch (Exception exception) {
            String string8 = String.valueOf(exception.getMessage());
            String string7 = String.valueOf(string);
            error = "Couldn't unpack " + string7 + ": " + string8;
            return "";
        }
    }

    public static void reload() {
        modelKey = "";
        loadingKey = "";
        error = "";
    }

    public static ImportedModel get(String string, boolean bl) {
        if (string != null && !string.isBlank()) {
            Path path = folder().resolve(string.trim()).normalize();
            if (!path.startsWith(folder())) {
                error = "The model must be in the models folder";
                return null;
            }

            long l;
            try {
                l = Files.getLastModifiedTime(path).toMillis();
            } catch (Exception exception) {
                String string2 = String.valueOf(string.trim());
                error = "Can't find " + string2;
                return null;
            }

            String string6 = String.valueOf(path);
            String string5 = String.valueOf(bl);
            String string4 = String.valueOf(l);
            String string3 = String.valueOf(string6);
            String string1 = string3 + "|" + string4 + "|" + string5;
            if (string1.equals(modelKey)) {
                return model;
            }

            if (!string1.equals(loadingKey)) {
                loadingKey = string1;
                error = "";
                Thread thread =
                        new Thread(
                                () -> {
                                    try {
                                        ImportedModel importedModel = ImportedModel.load(path, bl);
                                        if (string1.equals(loadingKey)) {
                                            model = importedModel;
                                            modelKey = string1;
                                            error = "";
                                        }
                                    } catch (Throwable throwable) {
                                        if (string1.equals(loadingKey)) {
                                            model = null;
                                            modelKey = string1;
                                            String string11 = String.valueOf(path.getFileName());
                                            String string9 =
                                                    String.valueOf(
                                                            throwable.getMessage() == null
                                                                    ? throwable
                                                                            .getClass()
                                                                            .getSimpleName()
                                                                    : throwable.getMessage());
                                            String string8 = String.valueOf(string11);
                                            error = "Couldn't load " + string8 + ": " + string9;
                                            Logger logger = Clarity.LOGGER;
                                            String string10 = String.valueOf(error);
                                            logger.warn("[Clarity] " + string10, throwable);
                                        }
                                    }
                                },
                                "Clarity model loader");
                thread.setDaemon(true);
                thread.start();
            }

            return string1.equals(modelKey) ? model : null;
        } else {
            error = "Pick a model file";
            return null;
        }
    }

    private static void upload(ImportedModel importedModel) {
        List<Identifier> list = (List) uploaded.get(importedModel);
        if (list != null) {
            textures = list;
        } else {
            Minecraft minecraft = Minecraft.getInstance();
            HashMap<String, Identifier> hashMap = new HashMap<>();
            int i = 0;

            for (var entry : importedModel.images.entrySet()) {
                try {
                    NativeImage nativeImage = readImage((byte[]) entry.getValue());
                    String string = String.valueOf(textureSlot++);
                    Identifier identifier = Clarity.id("model/tex_" + string);
                    i++;
                    Textures.register(identifier, new DynamicTexture(() -> "clarity_model_texture", nativeImage));
                    hashMap.put((String) entry.getKey(), identifier);
                } catch (Throwable throwable1) {
                    Logger logger = Clarity.LOGGER;
                    String string1 = String.valueOf((String) entry.getKey());
                    logger.warn("[Clarity] Model texture " + string1 + " couldn't be read", throwable1);
                }
            }

            if (white == null) {
                try {
                    NativeImage nativeImage1 = new NativeImage(1, 1, false);
                    nativeImage1.setPixel(0, 0, -1);
                    white = Clarity.id("model/white");
                    Textures.register(white, new DynamicTexture(() -> "clarity_model_white", nativeImage1));
                } catch (Throwable throwable) {
                }
            }

            ArrayList<Identifier> arrayList = new ArrayList<>();

            for (ImportedModel.Part part : importedModel.parts) {
                arrayList.add(
                        part.image != null && hashMap.containsKey(part.image)
                                ? (Identifier) hashMap.get(part.image)
                                : white);
            }

            uploaded.put(importedModel, arrayList);
            textures = arrayList;
        }
    }

    private static NativeImage readImage(byte[] b) throws Exception {
        boolean bl = b.length > 8 && (b[0] & 255) == 137 && b[1] == 80 && b[2] == 78 && b[3] == 71;
        if (!bl) {
            BufferedImage bufferedImage = ImageIO.read(new ByteArrayInputStream(b));
            if (bufferedImage == null) {
                throw new IllegalArgumentException("unsupported image format");
            }

            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            ImageIO.write(bufferedImage, "png", byteArrayOutputStream);
            b = byteArrayOutputStream.toByteArray();
        }

        return NativeImage.read(new ByteArrayInputStream(b));
    }

    public static void draw(
            PoseStack poseStack,
            ImportedModel importedModel,
            double d,
            double e,
            double f,
            double g,
            float h,
            float i,
            boolean bl,
            boolean bl1,
            float j,
            float[] k,
            float[][] l) {
        upload(importedModel);
        float[][] m = l == null && k != null && importedModel.rigged ? pose(k) : null;
        Minecraft minecraft = Minecraft.getInstance();
        MultiBufferSource.BufferSource bufferSource = MultiBufferSource.shared();
        Pose pose = poseStack.last();
        float n = (float) (-Math.sin(g));
        float o = (float) Math.cos(g);
        float p = (float) Math.cos(i);
        float q = (float) Math.sin(i);
        int r = Math.round(Math.max(0.0F, Math.min(1.0F, j)) * 255.0F);
        int s = 15728880;

        for (int t = 0; t < importedModel.parts.size(); t++) {
            ImportedModel.Part part = (ImportedModel.Part) importedModel.parts.get(t);
            Identifier identifier = t < textures.size() ? (Identifier) textures.get(t) : white;
            if (identifier != null && part.count != 0) {
                RenderType renderType = RenderTypes.entityTranslucentCull(identifier);
                if (bl1) {
                    renderType = ThroughWalls.convert(renderType);
                }

                VertexConsumer vertexConsumer =
                        ShaderEspRenderer.emoteWrap(bufferSource.getBuffer(renderType), identifier);
                int u = part.color;
                float[] v = part.pos;
                float[] w = part.nrm;
                float[] x = part.uv;
                int[] y = part.vcol;
                byte[] b = part.bone;

                for (int c = 0; c + 2 < part.count; c += 3) {
                    for (int z = 0; z < 4; z++) {
                        int ba = c + Math.min(z, 2);
                        float bb = v[ba * 3];
                        float bc = v[ba * 3 + 1];
                        float bd = v[ba * 3 + 2];
                        float be = w[ba * 3];
                        float bf = w[ba * 3 + 1];
                        float bg = w[ba * 3 + 2];
                        if (l != null) {
                            float[] bh = l[b != null ? b[ba] : 0];
                            float bi = bb - bh[12];
                            float bj = bc - bh[13];
                            float bk = bd - bh[14];
                            bb = bh[0] * bi + bh[1] * bj + bh[2] * bk + bh[9];
                            bc = bh[3] * bi + bh[4] * bj + bh[5] * bk + bh[10];
                            bd = bh[6] * bi + bh[7] * bj + bh[8] * bk + bh[11];
                            float bm = bh[0] * be + bh[1] * bf + bh[2] * bg;
                            float bn = bh[3] * be + bh[4] * bf + bh[5] * bg;
                            float bo = bh[6] * be + bh[7] * bf + bh[8] * bg;
                            be = bm;
                            bf = bn;
                            bg = bo;
                        }

                        byte by = m != null && b != null ? b[ba] : 0;
                        if (by != 0) {
                            float[] bz = m[by];
                            float cb = bb - importedModel.pivot[by * 3];
                            float cd = bc - importedModel.pivot[by * 3 + 1];
                            float cf = bd - importedModel.pivot[by * 3 + 2];
                            bb = bz[0] * cb + bz[1] * cd + bz[2] * cf + importedModel.pivot[by * 3];
                            bc =
                                    bz[3] * cb
                                            + bz[4] * cd
                                            + bz[5] * cf
                                            + importedModel.pivot[by * 3 + 1];
                            bd =
                                    bz[6] * cb
                                            + bz[7] * cd
                                            + bz[8] * cf
                                            + importedModel.pivot[by * 3 + 2];
                            float ch = bz[0] * be + bz[1] * bf + bz[2] * bg;
                            float cj = bz[3] * be + bz[4] * bf + bz[5] * bg;
                            float bp = bz[6] * be + bz[7] * bf + bz[8] * bg;
                            be = ch;
                            bf = cj;
                            bg = bp;
                        }

                        float ca = bb * h;
                        float cc = bc * h;
                        float ce = bd * h;
                        float cg = ca * p - cc * q;
                        float ci = ca * q + cc * p;
                        float ck = o * cg + n * ce;
                        float cl = -n * cg + o * ce;
                        float bq = 0.0F;
                        float br = 1.0F;
                        float bs = 0.0F;
                        if (bl) {
                            float bt = be;
                            float bu = bf;
                            float bv = bg;
                            float bw = bt * p - bu * q;
                            float bx = bt * q + bu * p;
                            bq = o * bw + n * bv;
                            br = bx;
                            bs = -n * bw + o * bv;
                        }

                        int cm = y != null ? mulColor(y[ba], u) : u;
                        cm = (cm >>> 24 & 0xFF) * r / 255 << 24 | cm & 16777215;
                        vertexConsumer
                                .addVertex(
                                        pose, (float) (d + ck), (float) (e + ci), (float) (f + cl))
                                .setColor(cm)
                                .setUv(x[ba * 2], x[ba * 2 + 1])
                                .setOverlay(OverlayTexture.NO_OVERLAY)
                                .setLight(15728880)
                                .setNormal(pose, bq, br, bs);
                    }
                }

                bufferSource.endBatch(renderType);
            }
        }
    }

    public static void hand(
            ImportedModel importedModel,
            float[] f,
            float g,
            double d,
            double e,
            boolean bl,
            double[] h) {
        float[][] i = pose(f);
        int j = bl ? 3 : 2;
        float[] k = HANDS[bl ? 1 : 0];
        if (!PlayerModel.armOverride(f, bl, k)) {
            k = i[j];
        }

        point(
                i[j],
                importedModel.pivot,
                j,
                importedModel.gripDX[j],
                -importedModel.grip[j],
                importedModel.gripDZ[j],
                P3);
        place(k, P3, g, d, e, h);
    }

    public static void frames(
            ImportedModel importedModel,
            EmoteModels.Shape shape,
            float[] f,
            float g,
            double d,
            double e,
            double[] h,
            double[] i,
            double[] j) {
        float[] k = f == null ? STILL : pose(f)[1];

        for (int l = 0; l < 3; l++) {
            P3[l] = shape.root[l] + shape.joint[1][l];
        }

        point(k, P3, 0, shape.crown[0], shape.crown[1], shape.crown[2], P3);
        place(k, P3, g, d, e, h);

        for (int m = 0; m < 3; m++) {
            P3[m] = shape.root[m] + shape.back[m];
        }

        place(STILL, P3, g, d, e, i);

        for (int n = 0; n < 3; n++) {
            P3[n] = shape.root[n] + shape.nape[n];
        }

        place(STILL, P3, g, d, e, j);
    }

    static void point(float[] f, float[] g, int i, float h, float j, float k, float[] l) {
        float m = g[i * 3];
        float n = g[i * 3 + 1];
        float o = g[i * 3 + 2];
        l[0] = m + f[0] * h + f[1] * j + f[2] * k;
        l[1] = n + f[3] * h + f[4] * j + f[5] * k;
        l[2] = o + f[6] * h + f[7] * j + f[8] * k;
    }

    static void place(float[] f, float[] g, float h, double d, double e, double[] i) {
        double j = g[0] * h;
        double k = g[1] * h;
        double l = g[2] * h;
        double m = Math.cos(d);
        double n = Math.sin(d);
        double[] o = Q9;

        for (int p = 0; p < 3; p++) {
            o[p] = m * f[p] - n * f[6 + p];
            o[3 + p] = f[3 + p];
            o[6 + p] = n * f[p] + m * f[6 + p];
        }

        i[0] = -(m * j - n * l);
        i[1] = k + e;
        i[2] = n * j + m * l;
        i[3] = o[0];
        i[4] = -o[3];
        i[5] = -o[6];
        i[6] = -o[1];
        i[7] = o[4];
        i[8] = o[7];
        i[9] = -o[2];
        i[10] = o[5];
        i[11] = o[8];
    }

    private static float[][] pose(float[] f) {
        float g = f[0];
        float h = f[1];
        float i = f[2];
        float j = f[3];
        float k = f[4];
        float l = f[5];
        float m = f[6];
        float n = (float) Math.sin(g) * h;
        float o = 0.75F * n;
        float p = 0.6F * n;
        float q = m > 0.0F ? (float) Math.sin(m * Math.PI) : 0.0F;
        euler(RIG[1], l + 0.15F * j, -k, 0.0F);
        euler(RIG[2], p, 0.0F, 0.45F * i);
        euler(RIG[3], -p - 1.4F * q, 0.0F, -0.45F * i);
        euler(RIG[4], -o - 0.4F * i, 0.0F, 0.0F);
        euler(RIG[5], o + 0.4F * i, 0.0F, 0.0F);

        for (int r = 0; r < 4; r++) {
            if (r < 2
                    ? PlayerModel.armOverride(f, r == 1, REST)
                    : PlayerModel.legOverride(f, r == 3, REST)) {
                float[] s = armRest == null ? STILL : armRest[(r < 2 ? 2 : 4) + (r & 1 ^ 1)];
                float[] t = RIG[2 + r];

                for (int u = 0; u < 3; u++) {
                    for (int v = 0; v < 3; v++) {
                        t[u * 3 + v] =
                                REST[u * 3] * s[v]
                                        + REST[u * 3 + 1] * s[3 + v]
                                        + REST[u * 3 + 2] * s[6 + v];
                    }
                }
            }
        }

        return RIG;
    }

    private static void euler(float[] f, float g, float h, float i) {
        float j = (float) Math.cos(g);
        float k = (float) Math.sin(g);
        float l = (float) Math.cos(h);
        float m = (float) Math.sin(h);
        float n = (float) Math.cos(i);
        float o = (float) Math.sin(i);
        float p = n;
        float q = -o * j;
        float r = o * k;
        float s = o;
        float t = n * j;
        float u = -n * k;
        float v = 0.0F;
        float w = k;
        float x = j;
        f[0] = l * p + m * v;
        f[1] = l * q + m * w;
        f[2] = l * r + m * x;
        f[3] = s;
        f[4] = t;
        f[5] = u;
        f[6] = -m * p + l * v;
        f[7] = -m * q + l * w;
        f[8] = -m * r + l * x;
    }

    private static int mulColor(int i, int j) {
        int k = (i >>> 24 & 0xFF) * (j >>> 24 & 0xFF) / 255;
        int l = (i >> 16 & 0xFF) * (j >> 16 & 0xFF) / 255;
        int m = (i >> 8 & 0xFF) * (j >> 8 & 0xFF) / 255;
        int n = (i & 0xFF) * (j & 0xFF) / 255;
        return k << 24 | l << 16 | m << 8 | n;
    }
}
