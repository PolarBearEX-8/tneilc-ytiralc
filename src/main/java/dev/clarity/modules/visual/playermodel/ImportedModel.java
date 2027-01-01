package dev.clarity.modules.visual.playermodel;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URLDecoder;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;

public final class ImportedModel {
    public final String name;
    public final List<ImportedModel.Part> parts = new ArrayList<>();
    public final Map<String, byte[]> images = new LinkedHashMap<>();
    public int triangles;
    public boolean rigged;
    public final float[] pivot = new float[18];
    public boolean fixedRig;
    public final float[] grip = new float[6];
    public final float[] gripDX = new float[6];
    public final float[] gripDZ = new float[6];
    public String note = "";
    public static final int MAX_TRIANGLES = 300000;
    public float widthRatio = 1.0F;

    private ImportedModel(String string) {
        this.name = string;
    }

    public static ImportedModel load(Path path, boolean bl) throws IOException {
        String string = path.getFileName().toString().toLowerCase(Locale.ROOT);
        ImportedModel importedModel = new ImportedModel(path.getFileName().toString());
        if (string.endsWith(".obj")) {
            ImportedModel.ObjLoader.load(importedModel, path);
        } else if (string.endsWith(".glb")) {
            ImportedModel.GltfLoader.loadGlb(importedModel, path);
        } else if (string.endsWith(".gltf")) {
            ImportedModel.GltfLoader.loadGltf(importedModel, path);
        } else if (string.endsWith(".bbmodel")) {
            ImportedModel.BlockbenchLoader.load(importedModel, path);
        } else {
            if (!string.endsWith(".rbxm")) {
                throw new IOException("Unsupported file (use .bbmodel, .obj, .glb, .gltf or .rbxm)");
            }

            RbxmLoader.load(importedModel, path);
        }

        if (importedModel.triangles == 0) {
            throw new IOException("The model has no triangles");
        }

        importedModel.normalise(bl && !importedModel.fixedRig);
        importedModel.rig();
        return importedModel;
    }

    public static boolean supported(Path path) {
        String string = path.getFileName().toString().toLowerCase(Locale.ROOT);
        return string.endsWith(".obj")
                || string.endsWith(".glb")
                || string.endsWith(".gltf")
                || string.endsWith(".bbmodel")
                || string.endsWith(".rbxm");
    }

    static void flatNormals(float[] f, float[] g, int i) {
        float h = f[i * 3 + 3] - f[i * 3];
        float j = f[i * 3 + 4] - f[i * 3 + 1];
        float k = f[i * 3 + 5] - f[i * 3 + 2];
        float l = f[i * 3 + 6] - f[i * 3];
        float m = f[i * 3 + 7] - f[i * 3 + 1];
        float n = f[i * 3 + 8] - f[i * 3 + 2];
        float o = j * n - k * m;
        float p = k * l - h * n;
        float q = h * m - j * l;
        float r = (float) Math.sqrt(o * o + p * p + q * q);
        if (r < 1.0E-12F) {
            o = 0.0F;
            p = 1.0F;
            q = 0.0F;
        } else {
            o /= r;
            p /= r;
            q /= r;
        }

        for (int s = 0; s < 3; s++) {
            g[i * 3 + s * 3] = o;
            g[i * 3 + s * 3 + 1] = p;
            g[i * 3 + s * 3 + 2] = q;
        }
    }

    private void normalise(boolean bl) {
        float f = Float.MAX_VALUE;
        float g = Float.MAX_VALUE;
        float h = Float.MAX_VALUE;
        float i = -Float.MAX_VALUE;
        float j = -Float.MAX_VALUE;
        float k = -Float.MAX_VALUE;

        for (ImportedModel.Part part : (Iterable<ImportedModel.Part>) this.parts) {
            if (bl) {
                for (int l = 0; l < part.count; l++) {
                    float m = part.pos[l * 3 + 1];
                    float n = part.pos[l * 3 + 2];
                    part.pos[l * 3 + 1] = n;
                    part.pos[l * 3 + 2] = -m;
                    float o = part.nrm[l * 3 + 1];
                    float p = part.nrm[l * 3 + 2];
                    part.nrm[l * 3 + 1] = p;
                    part.nrm[l * 3 + 2] = -o;
                }
            }

            for (int s = 0; s < part.count; s++) {
                float u = part.pos[s * 3];
                float w = part.pos[s * 3 + 1];
                float y = part.pos[s * 3 + 2];
                if (u < f) {
                    f = u;
                }

                if (u > i) {
                    i = u;
                }

                if (w < g) {
                    g = w;
                }

                if (w > j) {
                    j = w;
                }

                if (y < h) {
                    h = y;
                }

                if (y > k) {
                    k = y;
                }
            }
        }

        float q = j - g;
        if (!(q > 1.0E-9F)) {
            q = Math.max(i - f, Math.max(k - h, 1.0E-6F));
        }

        float r = 1.0F / q;
        float t = (f + i) / 2.0F;
        float v = (h + k) / 2.0F;

        for (ImportedModel.Part part1 : (Iterable<ImportedModel.Part>) this.parts) {
            for (int z = 0; z < part1.count; z++) {
                part1.pos[z * 3] = (part1.pos[z * 3] - t) * r;
                part1.pos[z * 3 + 1] = (part1.pos[z * 3 + 1] - g) * r;
                part1.pos[z * 3 + 2] = (part1.pos[z * 3 + 2] - v) * r;
            }
        }

        this.widthRatio = Math.max(i - f, k - h) * r;
        if (this.fixedRig) {
            for (int x = 1; x < 6; x++) {
                this.pivot[x * 3] = (this.pivot[x * 3] - t) * r;
                this.pivot[x * 3 + 1] = (this.pivot[x * 3 + 1] - g) * r;
                this.pivot[x * 3 + 2] = (this.pivot[x * 3 + 2] - v) * r;
                this.grip[x] = this.grip[x] * r;
            }
        }
    }

    static byte kindOf(String... strings) {
        for (String string : strings) {
            if (string != null && !string.isEmpty()) {
                String string1 = string.replaceAll("([a-z])([A-Z])", "$1 $2").toLowerCase(Locale.ROOT);

                for (String string2 : string1.split("[^a-z]+")) {
                    switch (string2) {
                        case "head", "hair", "hat", "helmet", "face", "ear", "ears", "horn", "horns", "eye", "eyes", "nose", "mouth", "jaw", "beard", "snout", "skull", "antler", "antlers", "crown":
                            return 1;
                        case "arm", "arms", "hand", "hands", "shoulder", "forearm", "sleeve", "wrist", "elbow", "finger", "fingers":
                            return 2;
                        case "leg", "legs", "foot", "feet", "thigh", "shin", "calf", "knee", "boot", "boots", "shoe", "shoes", "sock", "toe", "toes":
                            return 3;

                        default:
                            break;
                    }
                }
            }
        }

        return 0;
    }

    private void rig() {
        if (this.fixedRig) {
            this.rigged = true;
        } else {
            boolean bl = false;
            boolean bl1 = false;

            for (ImportedModel.Part part : (Iterable<ImportedModel.Part>) this.parts) {
                if (part.bone == null) {
                    part.bone = new byte[part.count];
                }

                for (int i = 0; i < part.count; i++) {
                    byte b = part.bone[i];
                    if (b == 2 || b == 3) {
                        bl = true;
                    } else if (b == 1) {
                        bl1 = true;
                    }
                }
            }

            if (!bl && this.widthRatio <= 1.1F) {
                this.shapeClassify(!bl1);
            }

            HashMap<Integer, float[]> hashMap = new HashMap<>();

            for (ImportedModel.Part part2 : (Iterable<ImportedModel.Part>) this.parts) {
                for (int e = 0; e + 2 < part2.count; e += 3) {
                    byte c = part2.bone[e];
                    int j = part2.piece == null ? -1 : part2.piece[e];
                    if ((c == 2 || c == 3) && j >= 0) {
                        float[] f =
                                hashMap.computeIfAbsent(
                                        j,
                                        integer ->
                                                new float[] {
                                                    Float.MAX_VALUE, -Float.MAX_VALUE, 0.0F, 0.0F
                                                });

                        for (int k = 0; k < 3; k++) {
                            float g = part2.pos[(e + k) * 3];
                            f[0] = Math.min(f[0], g);
                            f[1] = Math.max(f[1], g);
                            f[2] += g;
                            f[3]++;
                        }
                    }
                }
            }

            float[] t = new float[18];
            float[] u = new float[18];
            Arrays.fill(t, Float.MAX_VALUE);
            Arrays.fill(u, -Float.MAX_VALUE);
            int[] v = new int[6];

            for (ImportedModel.Part part3 : (Iterable<ImportedModel.Part>) this.parts) {
                for (int ba = 0; ba + 2 < part3.count; ba += 3) {
                    byte bc = part3.bone[ba];
                    if (bc != 0) {
                        float be =
                                (part3.pos[ba * 3] + part3.pos[ba * 3 + 3] + part3.pos[ba * 3 + 6])
                                        / 3.0F;
                        float[] h =
                                bc != 1 && part3.piece != null && part3.piece[ba] >= 0
                                        ? (float[]) hashMap.get(part3.piece[ba])
                                        : null;
                        boolean bl2 =
                                h != null && (!(h[0] < -0.02F) || !(h[1] > 0.02F))
                                        ? h[2] / h[3] > 0.0F
                                        : be > 0.0F;
                        int l = bc == 1 ? 1 : (bc == 2 ? (bl2 ? 2 : 3) : (bl2 ? 4 : 5));

                        for (int m = 0; m < 3; m++) {
                            part3.bone[ba + m] = (byte) l;

                            for (int n = 0; n < 3; n++) {
                                float o = part3.pos[(ba + m) * 3 + n];
                                if (o < t[l * 3 + n]) {
                                    t[l * 3 + n] = o;
                                }

                                if (o > u[l * 3 + n]) {
                                    u[l * 3 + n] = o;
                                }
                            }

                            v[l]++;
                        }
                    }
                }
            }

            for (int w = 1; w < 6; w++) {
                if (v[w] != 0) {
                    float y = u[w * 3 + 1] - t[w * 3 + 1];
                    this.pivot[w * 3] = (t[w * 3] + u[w * 3]) / 2.0F;
                    this.pivot[w * 3 + 2] = (t[w * 3 + 2] + u[w * 3 + 2]) / 2.0F;
                    this.pivot[w * 3 + 1] =
                            w == 1
                                    ? t[w * 3 + 1] + 0.1F * y
                                    : (w <= 3 ? u[w * 3 + 1] - 0.1F * y : u[w * 3 + 1] - 0.05F * y);
                    if (w == 2 || w == 3) {
                        this.grip[w] =
                                Math.max(0.02F, (this.pivot[w * 3 + 1] - t[w * 3 + 1]) * 0.92F);
                    }

                    this.rigged = true;
                }
            }

            for (int x = 2; x <= 3; x++) {
                if (v[x] != 0) {
                    float z = t[x * 3 + 1];
                    float bb = u[x * 3 + 1];
                    float bd = 0.2F * (bb - z);
                    double bf = 0.0;
                    double bg = 0.0;
                    double bh = 0.0;
                    double bi = 0.0;
                    double d = 0.0;
                    int p = 0;
                    int q = 0;

                    for (ImportedModel.Part part1 :
                            (Iterable<ImportedModel.Part>) this.parts) {
                        for (int r = 0; r < part1.count; r++) {
                            if (part1.bone[r] == x) {
                                float s = part1.pos[r * 3 + 1];
                                if (s >= bb - bd) {
                                    bf += part1.pos[r * 3];
                                    bg += part1.pos[r * 3 + 2];
                                    p++;
                                }

                                if (s <= z + bd) {
                                    bh += part1.pos[r * 3];
                                    bi += s;
                                    d += part1.pos[r * 3 + 2];
                                    q++;
                                }
                            }
                        }
                    }

                    if (p != 0 && q != 0) {
                        this.pivot[x * 3] = (float) (bf / p);
                        this.pivot[x * 3 + 2] = (float) (bg / p);
                        this.gripDX[x] = (float) (bh / q) - this.pivot[x * 3];
                        this.gripDZ[x] = (float) (d / q) - this.pivot[x * 3 + 2];
                        this.grip[x] = Math.max(0.02F, this.pivot[x * 3 + 1] - (float) (bi / q));
                    }
                }
            }
        }
    }

    private void shapeClassify(boolean bl) {
        float f = 0.0F;

        for (ImportedModel.Part part : (Iterable<ImportedModel.Part>) this.parts) {
            for (int b = 0; b + 2 < part.count; b += 3) {
                float g = (part.pos[b * 3 + 1] + part.pos[b * 3 + 4] + part.pos[b * 3 + 7]) / 3.0F;
                if (!(g < 0.45F) && !(g > 0.7F)) {
                    for (int i = 0; i < 3; i++) {
                        f = Math.max(f, Math.abs(part.pos[(b + i) * 3]));
                    }
                }
            }
        }

        for (ImportedModel.Part part1 : (Iterable<ImportedModel.Part>) this.parts) {
            for (int d = 0; d + 2 < part1.count; d += 3) {
                if (part1.bone[d] == 0) {
                    float h =
                            (part1.pos[d * 3] + part1.pos[d * 3 + 3] + part1.pos[d * 3 + 6]) / 3.0F;
                    float k =
                            (part1.pos[d * 3 + 1] + part1.pos[d * 3 + 4] + part1.pos[d * 3 + 7])
                                    / 3.0F;
                    byte c = 0;
                    if (bl && k > 0.77F) {
                        c = 1;
                    } else if (k < 0.4F) {
                        c = 3;
                    } else if (k <= 0.77F && f > 0.0F && Math.abs(h) > 0.55F * f) {
                        c = 2;
                    }

                    if (c != 0) {
                        for (int j = 0; j < 3; j++) {
                            part1.bone[d + j] = c;
                        }
                    }
                }
            }
        }
    }

    static int rgba(float f, float g, float h, float i) {
        int j = Math.round(clamp01(f) * 255.0F);
        int k = Math.round(clamp01(g) * 255.0F);
        int l = Math.round(clamp01(h) * 255.0F);
        int m = Math.round(clamp01(i) * 255.0F);
        return m << 24 | j << 16 | k << 8 | l;
    }

    static float clamp01(float f) {
        return f < 0.0F ? 0.0F : (f > 1.0F ? 1.0F : f);
    }

    static final class BlockbenchLoader {
        private static final String[] FACES =
                new String[] {"north", "east", "south", "west", "up", "down"};
        private final ImportedModel m;
        private final int nTex;
        private final String[] texKeys;
        private final String[] texIds;
        private final float[] texW;
        private final float[] texH;
        private final ImportedModel.PartBuilder[] builders;
        private final Map<String, JsonObject> byId = new HashMap<>();
        private final Set<String> used = new HashSet<>();
        private byte kind;
        private int piece;
        private int pieces;

        private BlockbenchLoader(ImportedModel importedModel, int i) {
            this.m = importedModel;
            this.nTex = i;
            this.texKeys = new String[i];
            this.texIds = new String[i];
            this.texW = new float[i];
            this.texH = new float[i];
            this.builders = new ImportedModel.PartBuilder[i + 1];
        }

        static void load(ImportedModel importedModel, Path path) throws IOException {
            JsonObject jsonObject;
            try {
                jsonObject =
                        JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8))
                                .getAsJsonObject();
            } catch (RuntimeException runtimeException) {
                throw new IOException("Not a valid .bbmodel file");
            }

            JsonArray jsonArray = arr(jsonObject, "textures");
            ImportedModel.BlockbenchLoader blockbenchLoader =
                    new ImportedModel.BlockbenchLoader(importedModel, jsonArray.size());
            float f = 0.0F;
            float g = 0.0F;
            JsonObject jsonObject1 = obj(jsonObject, "resolution");
            if (jsonObject1 != null) {
                f = (float) num(jsonObject1, "width", 0.0);
                g = (float) num(jsonObject1, "height", 0.0);
            }

            if (!(f > 0.0F)) {
                f = (float) num(jsonObject, "texture_width", 0.0);
            }

            if (!(g > 0.0F)) {
                g = (float) num(jsonObject, "texture_height", 0.0);
            }

            Path path1 = path.toAbsolutePath().getParent();

            for (int i = 0; i < blockbenchLoader.nTex; i++) {
                JsonObject jsonObject2 =
                        jsonArray.get(i).isJsonObject()
                                ? jsonArray.get(i).getAsJsonObject()
                                : new JsonObject();
                blockbenchLoader.texIds[i] = str(jsonObject2, "id");
                float h = (float) num(jsonObject2, "uv_width", 0.0);
                float j = (float) num(jsonObject2, "uv_height", 0.0);
                if (!(h > 0.0F)) {
                    h = f > 0.0F ? f : (float) num(jsonObject2, "width", 16.0);
                }

                if (!(j > 0.0F)) {
                    j = g > 0.0F ? g : (float) num(jsonObject2, "height", 16.0);
                }

                blockbenchLoader.texW[i] = Math.max(1.0F, h);
                blockbenchLoader.texH[i] = Math.max(1.0F, j);
                byte[] b = null;
                String string = str(jsonObject2, "source");
                int k = string == null ? -1 : string.indexOf("base64,");
                if (k >= 0) {
                    try {
                        b = Base64.getMimeDecoder().decode(string.substring(k + 7));
                    } catch (IllegalArgumentException illegalArgumentException) {
                    }
                }

                if (b == null) {
                    for (String string1 : new String[] {"relative_path", "path", "name"}) {
                        String string2 = str(jsonObject2, string1);
                        if (string2 != null && !string2.isBlank()) {
                            try {
                                string2 = string2.replace('\\', '/');
                                Path path2 = path1.resolve(string2).normalize();
                                if (!Files.isRegularFile(path2)) {
                                    path2 =
                                            path1.resolve(
                                                    string2.substring(string2.lastIndexOf(47) + 1));
                                }

                                if (Files.isRegularFile(path2)) {
                                    b = Files.readAllBytes(path2);
                                    break;
                                }
                            } catch (Exception exception) {
                            }
                        }
                    }
                }

                if (b != null && b.length > 0) {
                    String[] strings = blockbenchLoader.texKeys;
                    String string3 = String.valueOf(i);
                    strings[i] = "bb:" + string3;
                    importedModel.images.put(blockbenchLoader.texKeys[i], b);
                }
            }

            ArrayList<JsonObject> arrayList = new ArrayList<>();

            for (JsonElement jsonElement : arr(jsonObject, "elements")) {
                if (jsonElement.isJsonObject()) {
                    JsonObject jsonObject4 = jsonElement.getAsJsonObject();
                    arrayList.add(jsonObject4);
                    String string5 = str(jsonObject4, "uuid");
                    if (string5 != null) {
                        blockbenchLoader.byId.put(string5, jsonObject4);
                    }
                }
            }

            blockbenchLoader.walk(
                    arr(jsonObject, "outliner"), new ArrayList<>(), new ArrayList<>(), false);

            for (JsonObject jsonObject3 : (Iterable<JsonObject>) arrayList) {
                String string4 = str(jsonObject3, "uuid");
                if (string4 == null || !blockbenchLoader.used.contains(string4)) {
                    blockbenchLoader.element(jsonObject3, new ArrayList<>(), new ArrayList<>());
                }
            }

            for (ImportedModel.PartBuilder partBuilder : blockbenchLoader.builders) {
                if (partBuilder != null) {
                    partBuilder.finish(importedModel);
                }
            }

            if (importedModel.triangles > 300000) {
                throw new IOException("Too detailed (over 300000 triangles)");
            }
        }

        private void walk(JsonArray jsonArray, List<double[]> list, List<String> list1, boolean bl) {
            for (JsonElement jsonElement : jsonArray) {
                if (jsonElement.isJsonPrimitive()) {
                    String string = jsonElement.getAsString();
                    JsonObject jsonObject1 = (JsonObject) this.byId.get(string);
                    if (jsonObject1 != null && this.used.add(string) && !bl) {
                        this.element(jsonObject1, list, list1);
                    }
                } else if (jsonElement.isJsonObject()) {
                    JsonObject jsonObject = jsonElement.getAsJsonObject();
                    ArrayList<double[]> arrayList = new ArrayList<>(list);
                    double[] d = vec3(jsonObject, "origin");
                    double[] e = vec3(jsonObject, "rotation");
                    arrayList.add(new double[] {d[0], d[1], d[2], e[0], e[1], e[2]});
                    ArrayList<String> arrayList1 = new ArrayList<>(list1);
                    arrayList1.add(str(jsonObject, "name"));
                    boolean bl1 =
                            !bool(jsonObject, "visibility", true)
                                    || !bool(jsonObject, "export", true);
                    this.walk(arr(jsonObject, "children"), arrayList, arrayList1, bl || bl1);
                }
            }
        }

        private void element(JsonObject jsonObject, List<double[]> list, List<String> list1) {
            if (bool(jsonObject, "visibility", true) && bool(jsonObject, "export", true)) {
                String[] strings = new String[list1.size() + 1];
                strings[0] = str(jsonObject, "name");

                for (int i = 0; i < list1.size(); i++) {
                    strings[i + 1] = (String) list1.get(list1.size() - 1 - i);
                }

                this.kind = ImportedModel.kindOf(strings);
                this.piece = this.pieces++;
                String string = str(jsonObject, "type");
                if (string == null || string.equals("cube")) {
                    this.cube(jsonObject, list);
                } else if (string.equals("mesh")) {
                    this.mesh(jsonObject, list);
                }
            }
        }

        private void cube(JsonObject jsonObject, List<double[]> list) {
            JsonArray jsonArray =
                    jsonObject.has("from") && jsonObject.get("from").isJsonArray()
                            ? jsonObject.getAsJsonArray("from")
                            : null;
            JsonArray jsonArray1 =
                    jsonObject.has("to") && jsonObject.get("to").isJsonArray()
                            ? jsonObject.getAsJsonArray("to")
                            : null;
            if (jsonArray != null
                    && jsonArray1 != null
                    && jsonArray.size() >= 3
                    && jsonArray1.size() >= 3) {
                double d = num(jsonObject, "inflate", 0.0);
                double e = jsonArray.get(0).getAsDouble() - d;
                double f = jsonArray.get(1).getAsDouble() - d;
                double g = jsonArray.get(2).getAsDouble() - d;
                double h = jsonArray1.get(0).getAsDouble() + d;
                double i = jsonArray1.get(1).getAsDouble() + d;
                double j = jsonArray1.get(2).getAsDouble() + d;
                double[] k = vec3(jsonObject, "origin");
                double[] l = vec3(jsonObject, "rotation");
                boolean bl = bool(jsonObject, "box_uv", false);
                JsonArray jsonArray2 =
                        jsonObject.has("uv_offset") && jsonObject.get("uv_offset").isJsonArray()
                                ? jsonObject.getAsJsonArray("uv_offset")
                                : null;
                JsonObject jsonObject1 = obj(jsonObject, "faces");

                for (String string : FACES) {
                    JsonObject jsonObject2 = jsonObject1 == null ? null : obj(jsonObject1, string);
                    if (jsonObject2 == null) {
                        if (!bl) {
                            continue;
                        }

                        jsonObject2 = new JsonObject();
                    }

                    int mx = this.textureIndex(jsonObject2);
                    if (mx != -2) {
                        double[] n = rect(jsonObject2, "uv");
                        if (n == null && bl && jsonArray2 != null && jsonArray2.size() >= 2) {
                            n =
                                    boxUv(
                                            string,
                                            jsonArray2.get(0).getAsDouble(),
                                            jsonArray2.get(1).getAsDouble(),
                                            h - e,
                                            i - f,
                                            j - g);
                        }

                        if (n != null) {
                            double[][] o =
                                    switch (string) {
                                        case "north" ->
                                                new double[][] {
                                                    {h, i, g}, {e, i, g}, {e, f, g}, {h, f, g}
                                                };
                                        case "south" ->
                                                new double[][] {
                                                    {e, i, j}, {h, i, j}, {h, f, j}, {e, f, j}
                                                };
                                        case "east" ->
                                                new double[][] {
                                                    {h, i, j}, {h, i, g}, {h, f, g}, {h, f, j}
                                                };
                                        case "west" ->
                                                new double[][] {
                                                    {e, i, g}, {e, i, j}, {e, f, j}, {e, f, g}
                                                };
                                        case "up" ->
                                                new double[][] {
                                                    {e, i, g}, {h, i, g}, {h, i, j}, {e, i, j}
                                                };
                                        default ->
                                                new double[][] {
                                                    {e, f, j}, {h, f, j}, {h, f, g}, {e, f, g}
                                                };
                                    };
                            double[][] v =
                                    new double[][] {
                                        {n[0], n[1]}, {n[2], n[1]}, {n[2], n[3]}, {n[0], n[3]}
                                    };
                            int w =
                                    ((int) Math.round(num(jsonObject2, "rotation", 0.0)) / 90 % 4 + 4)
                                            % 4;
                            boolean bl1 = this.nTex > 0 && mx >= 0;
                            float p = bl1 ? this.texW[mx] : 1.0F;
                            float q = bl1 ? this.texH[mx] : 1.0F;
                            float[][] r = new float[4][];
                            float[][] s = new float[4][];

                            for (int t = 0; t < 4; t++) {
                                r[t] = place(o[t], k, l, list);
                                double[] u = v[(t - w + 4) % 4];
                                s[t] =
                                        bl1
                                                ? new float[] {
                                                    (float) (u[0] / p), (float) (u[1] / q)
                                                }
                                                : new float[] {0.0F, 0.0F};
                            }

                            this.quad(mx, r, s);
                        }
                    }
                }
            }
        }

        private static double[] boxUv(
                String string, double d, double e, double f, double g, double h) {
            return switch (string) {
                case "east" ->
                        new double[] {d, e + h, d + h, e + h + g};
                case "north" ->
                        new double[] {d + h, e + h, d + h + f, e + h + g};
                case "west" ->
                        new double[] {d + h + f, e + h, d + 2.0 * h + f, e + h + g};
                case "south" ->
                        new double[] {d + 2.0 * h + f, e + h, d + 2.0 * h + 2.0 * f, e + h + g};
                case "up" ->
                        new double[] {d + h + f, e + h, d + h, e};
                default -> new double[] {d + h + 2.0 * f, e, d + h + f, e + h};
            };
        }

        private void mesh(JsonObject jsonObject, List<double[]> list) {
            JsonObject jsonObject1 = obj(jsonObject, "vertices");
            JsonObject jsonObject2 = obj(jsonObject, "faces");
            if (jsonObject1 != null && jsonObject2 != null) {
                double[] d = vec3(jsonObject, "origin");
                double[] e = vec3(jsonObject, "rotation");

                for (var entry : jsonObject2.entrySet()) {
                    if (((JsonElement) entry.getValue()).isJsonObject()) {
                        JsonObject jsonObject3 = ((JsonElement) entry.getValue()).getAsJsonObject();
                        int i = this.textureIndex(jsonObject3);
                        if (i != -2) {
                            JsonArray jsonArray = arr(jsonObject3, "vertices");
                            JsonObject jsonObject4 = obj(jsonObject3, "uv");
                            int j = jsonArray.size();
                            if (j >= 3) {
                                float[][] f = new float[j][];
                                float[][] g = new float[j][];
                                boolean bl = true;

                                for (int k = 0; k < j && bl; k++) {
                                    String string = jsonArray.get(k).getAsString();
                                    JsonElement jsonElement = jsonObject1.get(string);
                                    if (jsonElement == null
                                            || !jsonElement.isJsonArray()
                                            || jsonElement.getAsJsonArray().size() < 3) {
                                        bl = false;
                                        break;
                                    }

                                    JsonArray jsonArray1 = jsonElement.getAsJsonArray();
                                    double[] h =
                                            new double[] {
                                                jsonArray1.get(0).getAsDouble() + d[0],
                                                jsonArray1.get(1).getAsDouble() + d[1],
                                                jsonArray1.get(2).getAsDouble() + d[2]
                                            };
                                    f[k] = place(h, d, e, list);
                                    double l = 0.0;
                                    double mx = 0.0;
                                    if (jsonObject4 != null
                                            && jsonObject4.has(string)
                                            && jsonObject4.get(string).isJsonArray()
                                            && jsonObject4.getAsJsonArray(string).size() >= 2) {
                                        l = jsonObject4.getAsJsonArray(string).get(0).getAsDouble();
                                        mx =
                                                jsonObject4
                                                        .getAsJsonArray(string)
                                                        .get(1)
                                                        .getAsDouble();
                                    }

                                    g[k] =
                                            this.nTex != 0 && i >= 0
                                                    ? new float[] {
                                                        (float) (l / this.texW[i]),
                                                        (float) (mx / this.texH[i])
                                                    }
                                                    : new float[] {0.0F, 0.0F};
                                }

                                if (bl) {
                                    ImportedModel.PartBuilder partBuilder = this.builder(i);

                                    for (int n = 1; n + 1 < j; n++) {
                                        int o = partBuilder.n;
                                        int[] p = new int[] {0, n, n + 1};

                                        for (int q : p) {
                                            partBuilder.add(
                                                    f[q][0], f[q][1], f[q][2], 0.0F, 0.0F, 0.0F,
                                                    g[q][0], g[q][1], 0, false);
                                        }

                                        ImportedModel.flatNormals(
                                                partBuilder.pos, partBuilder.nrm, o);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        private int textureIndex(JsonObject jsonObject) {
            JsonElement jsonElement = jsonObject.get("texture");
            if (jsonElement == null || jsonElement.isJsonNull()) {
                return this.nTex > 0 ? 0 : -1;
            }

            if (jsonElement.isJsonPrimitive() && jsonElement.getAsJsonPrimitive().isBoolean()) {
                return jsonElement.getAsBoolean() ? (this.nTex > 0 ? 0 : -1) : -2;
            }

            String string = jsonElement.getAsString();

            try {
                int i = Integer.parseInt(string);
                return i >= 0 && i < this.nTex ? i : (this.nTex > 0 ? 0 : -1);
            } catch (NumberFormatException numberFormatException) {
                for (int j = 0; j < this.nTex; j++) {
                    if (string.equals(this.texIds[j])) {
                        return j;
                    }
                }

                return this.nTex > 0 ? 0 : -1;
            }
        }

        private ImportedModel.PartBuilder builder(int i) {
            int j = i >= 0 && i < this.nTex ? i : this.nTex;
            if (this.builders[j] == null) {
                this.builders[j] =
                        new ImportedModel.PartBuilder(
                                j < this.nTex
                                        ? new ImportedModel.Part(this.texKeys[j], -1)
                                        : new ImportedModel.Part(null, -4934476));
            }

            this.builders[j].curKind = this.kind;
            this.builders[j].curPiece = this.piece;
            return this.builders[j];
        }

        private void quad(int i, float[][] f, float[][] g) {
            ImportedModel.PartBuilder partBuilder = this.builder(i);
            int[][] j = new int[][] {{0, 3, 2}, {0, 2, 1}};

            for (int[] k : j) {
                int l = partBuilder.n;

                for (int mx : k) {
                    partBuilder.add(
                            f[mx][0], f[mx][1], f[mx][2], 0.0F, 0.0F, 0.0F, g[mx][0], g[mx][1], 0,
                            false);
                }

                ImportedModel.flatNormals(partBuilder.pos, partBuilder.nrm, l);
            }
        }

        private static float[] place(double[] d, double[] e, double[] f, List<double[]> list) {
            double[] g = rotate(d, e, f[0], f[1], f[2]);

            for (int i = list.size() - 1; i >= 0; i--) {
                double[] h = (double[]) list.get(i);
                g = rotate(g, h, h[3], h[4], h[5]);
            }

            return new float[] {(float) (-g[0]), (float) g[1], (float) (-g[2])};
        }

        private static double[] rotate(double[] d, double[] e, double f, double g, double h) {
            if (f == 0.0 && g == 0.0 && h == 0.0) {
                return d;
            }

            double i = d[0] - e[0];
            double j = d[1] - e[1];
            double k = d[2] - e[2];
            if (f != 0.0) {
                double l = Math.cos(Math.toRadians(f));
                double mx = Math.sin(Math.toRadians(f));
                double n = j * l - k * mx;
                k = j * mx + k * l;
                j = n;
            }

            if (g != 0.0) {
                double o = Math.cos(Math.toRadians(g));
                double q = Math.sin(Math.toRadians(g));
                double s = i * o + k * q;
                k = -i * q + k * o;
                i = s;
            }

            if (h != 0.0) {
                double p = Math.cos(Math.toRadians(h));
                double r = Math.sin(Math.toRadians(h));
                double t = i * p - j * r;
                j = i * r + j * p;
                i = t;
            }

            return new double[] {i + e[0], j + e[1], k + e[2]};
        }

        private static JsonArray arr(JsonObject jsonObject, String string) {
            JsonElement jsonElement = jsonObject.get(string);
            return jsonElement != null && jsonElement.isJsonArray()
                    ? jsonElement.getAsJsonArray()
                    : new JsonArray();
        }

        private static JsonObject obj(JsonObject jsonObject, String string) {
            JsonElement jsonElement = jsonObject.get(string);
            return jsonElement != null && jsonElement.isJsonObject()
                    ? jsonElement.getAsJsonObject()
                    : null;
        }

        private static String str(JsonObject jsonObject, String string) {
            JsonElement jsonElement = jsonObject.get(string);
            return jsonElement != null && jsonElement.isJsonPrimitive()
                    ? jsonElement.getAsString()
                    : null;
        }

        private static double num(JsonObject jsonObject, String string, double d) {
            JsonElement jsonElement = jsonObject.get(string);

            try {
                return jsonElement != null && jsonElement.isJsonPrimitive()
                        ? jsonElement.getAsDouble()
                        : d;
            } catch (NumberFormatException numberFormatException) {
                return d;
            }
        }

        private static boolean bool(JsonObject jsonObject, String string, boolean bl) {
            JsonElement jsonElement = jsonObject.get(string);
            return jsonElement != null
                            && jsonElement.isJsonPrimitive()
                            && jsonElement.getAsJsonPrimitive().isBoolean()
                    ? jsonElement.getAsBoolean()
                    : bl;
        }

        private static double[] vec3(JsonObject jsonObject, String string) {
            double[] d = new double[3];
            JsonElement jsonElement = jsonObject.get(string);
            if (jsonElement != null && jsonElement.isJsonArray()) {
                JsonArray jsonArray = jsonElement.getAsJsonArray();

                for (int i = 0; i < 3 && i < jsonArray.size(); i++) {
                    try {
                        d[i] = jsonArray.get(i).getAsDouble();
                    } catch (RuntimeException runtimeException) {
                    }
                }
            }

            return d;
        }

        private static double[] rect(JsonObject jsonObject, String string) {
            JsonElement jsonElement = jsonObject.get(string);
            if (jsonElement != null
                    && jsonElement.isJsonArray()
                    && jsonElement.getAsJsonArray().size() >= 4) {
                JsonArray jsonArray = jsonElement.getAsJsonArray();
                double[] d = new double[4];

                for (int i = 0; i < 4; i++) {
                    try {
                        d[i] = jsonArray.get(i).getAsDouble();
                    } catch (RuntimeException runtimeException) {
                        return null;
                    }
                }

                return d;
            } else {
                return null;
            }
        }

    }

    static final class GltfLoader {
        private static final int CHUNK_JSON = 1313821514;
        private static final int CHUNK_BIN = 5130562;

        static void loadGlb(ImportedModel importedModel, Path path) throws IOException {
            ByteBuffer byteBuffer =
                    ByteBuffer.wrap(Files.readAllBytes(path)).order(ByteOrder.LITTLE_ENDIAN);
            if (byteBuffer.remaining() >= 20 && byteBuffer.getInt(0) == 1179937895) {
                int i = 12;
                JsonObject jsonObject = null;
                ByteBuffer byteBuffer1 = null;

                while (i + 8 <= byteBuffer.limit()) {
                    int j = byteBuffer.getInt(i);
                    int k = byteBuffer.getInt(i + 4);
                    if (j < 0 || i + 8 + j > byteBuffer.limit()) {
                        break;
                    }

                    if (k == 1313821514) {
                        jsonObject =
                                JsonParser.parseString(
                                                new String(
                                                        byteBuffer.array(),
                                                        i + 8,
                                                        j,
                                                        StandardCharsets.UTF_8))
                                        .getAsJsonObject();
                    } else if (k == 5130562 && byteBuffer1 == null) {
                        byteBuffer1 =
                                ByteBuffer.wrap(byteBuffer.array(), i + 8, j)
                                        .slice()
                                        .order(ByteOrder.LITTLE_ENDIAN);
                    }

                    i += 8 + j;
                }

                if (jsonObject == null) {
                    throw new IOException("Broken .glb (no JSON)");
                }

                load(importedModel, jsonObject, byteBuffer1, path.toAbsolutePath().getParent());
            } else {
                throw new IOException("Not a .glb file");
            }
        }

        static void loadGltf(ImportedModel importedModel, Path path) throws IOException {
            JsonObject jsonObject =
                    JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8))
                            .getAsJsonObject();
            load(importedModel, jsonObject, null, path.toAbsolutePath().getParent());
        }

        private static void load(
                ImportedModel importedModel,
                JsonObject jsonObject,
                ByteBuffer byteBuffer,
                Path path)
                throws IOException {
            JsonArray jsonArray = jsonObject.getAsJsonArray("extensionsRequired");
            if (jsonArray != null) {
                for (JsonElement jsonElement : jsonArray) {
                    String string = jsonElement.getAsString();
                    if (string.contains("draco") || string.contains("meshopt")) {
                        String string2 = String.valueOf(string);
                        throw new IOException("Compressed glTF (" + string2 + ") isn't supported; re-export without compression");
                    }
                }
            }

            JsonArray jsonArray4 = arr(jsonObject, "buffers");
            ByteBuffer[] byteBuffers = new ByteBuffer[jsonArray4.size()];

            for (int l = 0; l < jsonArray4.size(); l++) {
                JsonObject jsonObject1 = jsonArray4.get(l).getAsJsonObject();
                String string1 =
                        jsonObject1.has("uri")
                                ? jsonObject1.get("uri").getAsString()
                                : null;
                if (string1 == null) {
                    byteBuffers[l] = byteBuffer;
                } else {
                    byte[] b = readUri(string1, path);
                    byteBuffers[l] = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN);
                }
            }

            ImportedModel.GltfLoader.Ctx ctx =
                    new ImportedModel.GltfLoader.Ctx(jsonObject, byteBuffers);
            JsonArray jsonArray5 = arr(jsonObject, "images");
            String[] strings = new String[jsonArray5.size()];

            for (int m = 0; m < jsonArray5.size(); m++) {
                JsonObject jsonObject2 = jsonArray5.get(m).getAsJsonObject();

                try {
                    byte[] c;
                    if (jsonObject2.has("bufferView")) {
                        c = ctx.view(jsonObject2.get("bufferView").getAsInt());
                    } else {
                        if (!jsonObject2.has("uri")) {
                            continue;
                        }

                        c = readUri(jsonObject2.get("uri").getAsString(), path);
                    }

                    String string3 = String.valueOf(m);
                    strings[m] = "gltf:" + string3;
                    importedModel.images.put(strings[m], c);
                } catch (Exception exception) {
                }
            }

            JsonArray jsonArray6 = arr(jsonObject, "textures");
            JsonArray jsonArray7 = arr(jsonObject, "materials");
            int n = jsonObject.has("scene") ? jsonObject.get("scene").getAsInt() : 0;
            JsonArray jsonArray1 = arr(jsonObject, "scenes");
            JsonArray jsonArray2 = arr(jsonObject, "nodes");
            ArrayList<Integer> arrayList = new ArrayList<>();
            if (jsonArray1.size() > n) {
                for (JsonElement jsonElement1 :
                        arr(jsonArray1.get(n).getAsJsonObject(), "nodes")) {
                    arrayList.add(jsonElement1.getAsInt());
                }
            } else {
                for (int o = 0; o < jsonArray2.size(); o++) {
                    arrayList.add(o);
                }
            }

            LinkedHashMap<Integer, ImportedModel.PartBuilder> linkedHashMap = new LinkedHashMap<>();
            ArrayDeque<Object[]> arrayDeque = new ArrayDeque<>();

            for (int i : (Iterable<Integer>) arrayList) {
                arrayDeque.push(new Object[] {i, identity(), (byte) 0});
            }

            int p = 0;

            while (!arrayDeque.isEmpty() && p++ < 100000) {
                Object[] objects = (Object[]) arrayDeque.pop();
                int j = (Integer) objects[0];
                if (j >= 0 && j < jsonArray2.size()) {
                    JsonObject jsonObject3 = jsonArray2.get(j).getAsJsonObject();
                    float[] f = mul((float[]) objects[1], local(jsonObject3));
                    byte d =
                            ImportedModel.kindOf(
                                    jsonObject3.has("name")
                                            ? jsonObject3.get("name").getAsString()
                                            : null);
                    if (d == 0 && jsonObject3.has("mesh")) {
                        JsonArray jsonArray3 = arr(jsonObject, "meshes");
                        int k = jsonObject3.get("mesh").getAsInt();
                        if (k >= 0
                                && k < jsonArray3.size()
                                && jsonArray3.get(k).getAsJsonObject().has("name")) {
                            d =
                                    ImportedModel.kindOf(
                                            jsonArray3
                                                    .get(k)
                                                    .getAsJsonObject()
                                                    .get("name")
                                                    .getAsString());
                        }
                    }

                    if (d == 0) {
                        d = (Byte) objects[2];
                    }

                    if (jsonObject3.has("mesh")) {
                        mesh(
                                importedModel,
                                ctx,
                                jsonObject,
                                jsonObject3.get("mesh").getAsInt(),
                                f,
                                linkedHashMap,
                                jsonArray7,
                                jsonArray6,
                                strings,
                                d,
                                j);
                    }

                    for (JsonElement jsonElement2 : arr(jsonObject3, "children")) {
                        arrayDeque.push(new Object[] {jsonElement2.getAsInt(), f, d});
                    }
                }
            }

            for (ImportedModel.PartBuilder partBuilder : linkedHashMap.values()) {
                partBuilder.finish(importedModel);
            }
        }

        private static void mesh(
                ImportedModel importedModel,
                ImportedModel.GltfLoader.Ctx ctx,
                JsonObject jsonObject,
                int i,
                float[] f,
                Map<Integer, ImportedModel.PartBuilder> map,
                JsonArray jsonArray,
                JsonArray jsonArray1,
                String[] strings,
                byte b,
                int j)
                throws IOException {
            JsonArray jsonArray2 = arr(jsonObject, "meshes");
            if (i >= 0 && i < jsonArray2.size()) {
                float[] g = normalMatrix(f);

                for (JsonElement jsonElement :
                        arr(jsonArray2.get(i).getAsJsonObject(), "primitives")) {
                    JsonObject jsonObject1 = jsonElement.getAsJsonObject();
                    int k =
                            jsonObject1.has("mode")
                                    ? jsonObject1.get("mode").getAsInt()
                                    : 4;
                    if (k == 4 || k == 5 || k == 6) {
                        JsonObject jsonObject2 = jsonObject1.getAsJsonObject("attributes");
                        if (jsonObject2 != null && jsonObject2.has("POSITION")) {
                            float[] h = ctx.floats(jsonObject2.get("POSITION").getAsInt());
                            float[] l =
                                    jsonObject2.has("NORMAL")
                                            ? ctx.floats(jsonObject2.get("NORMAL").getAsInt())
                                            : null;
                            float[] m =
                                    jsonObject2.has("TEXCOORD_0")
                                            ? ctx.floats(jsonObject2.get("TEXCOORD_0").getAsInt())
                                            : null;
                            float[] n =
                                    jsonObject2.has("COLOR_0")
                                            ? ctx.floats(jsonObject2.get("COLOR_0").getAsInt())
                                            : null;
                            int o =
                                    jsonObject2.has("COLOR_0")
                                            ? ctx.components(jsonObject2.get("COLOR_0").getAsInt())
                                            : 0;
                            int p = h.length / 3;
                            int[] q;
                            if (jsonObject1.has("indices")) {
                                q = ctx.ints(jsonObject1.get("indices").getAsInt());
                            } else {
                                q = new int[p];
                                int r = 0;

                                while (r < p) {
                                    q[r] = r++;
                                }
                            }

                            q = triangles(q, k);
                            if (importedModel.triangles + q.length / 3 > 300000) {
                                throw new IOException("Too detailed (over 300000 triangles)");
                            }

                            int bi =
                                    jsonObject1.has("material")
                                            ? jsonObject1.get("material").getAsInt()
                                            : -1;
                            ImportedModel.PartBuilder partBuilder =
                                    map.computeIfAbsent(
                                            bi,
                                            integer ->
                                                    material(
                                                            integer,
                                                            jsonArray,
                                                            jsonArray1,
                                                            strings));
                            partBuilder.curKind = b;
                            partBuilder.curPiece = j;

                            for (int c = 0; c + 2 < q.length; c += 3) {
                                int s = partBuilder.n;
                                boolean bl = l == null;

                                for (int t = 0; t < 3; t++) {
                                    int u = q[c + t];
                                    if (u < 0 || u >= p) {
                                        u = 0;
                                    }

                                    float v = h[u * 3];
                                    float w = h[u * 3 + 1];
                                    float x = h[u * 3 + 2];
                                    float y = f[0] * v + f[4] * w + f[8] * x + f[12];
                                    float z = f[1] * v + f[5] * w + f[9] * x + f[13];
                                    float ba = f[2] * v + f[6] * w + f[10] * x + f[14];
                                    float bb = 0.0F;
                                    float bc = 0.0F;
                                    float bd = 0.0F;
                                    if (!bl) {
                                        float be = l[u * 3];
                                        float bf = l[u * 3 + 1];
                                        float bg = l[u * 3 + 2];
                                        bb = g[0] * be + g[1] * bf + g[2] * bg;
                                        bc = g[3] * be + g[4] * bf + g[5] * bg;
                                        bd = g[6] * be + g[7] * bf + g[8] * bg;
                                        float bh = (float) Math.sqrt(bb * bb + bc * bc + bd * bd);
                                        if (bh > 1.0E-12F) {
                                            bb /= bh;
                                            bc /= bh;
                                            bd /= bh;
                                        }
                                    }

                                    float bj = m != null ? m[u * 2] : 0.0F;
                                    float bk = m != null ? m[u * 2 + 1] : 0.0F;
                                    int bm = -1;
                                    if (n != null) {
                                        float bn = o == 4 ? n[u * 4 + 3] : 1.0F;
                                        bm =
                                                ImportedModel.rgba(
                                                        n[u * o], n[u * o + 1], n[u * o + 2], bn);
                                    }

                                    partBuilder.add(y, z, ba, bb, bc, bd, bj, bk, bm, n != null);
                                }

                                if (bl) {
                                    ImportedModel.flatNormals(partBuilder.pos, partBuilder.nrm, s);
                                }

                                if (det3(f) < 0.0F) {
                                    swap(partBuilder, s + 1, s + 2);
                                }
                            }
                        }
                    }
                }
            }
        }

        private static ImportedModel.PartBuilder material(
                int i, JsonArray jsonArray, JsonArray jsonArray1, String[] strings) {
            int j = -1;
            String string = null;
            if (i >= 0 && i < jsonArray.size()) {
                JsonObject jsonObject = jsonArray.get(i).getAsJsonObject();
                JsonObject jsonObject1 = jsonObject.getAsJsonObject("pbrMetallicRoughness");
                if (jsonObject1 != null) {
                    if (jsonObject1.has("baseColorFactor")) {
                        JsonArray jsonArray2 = jsonObject1.getAsJsonArray("baseColorFactor");
                        j =
                                ImportedModel.rgba(
                                        jsonArray2.get(0).getAsFloat(),
                                        jsonArray2.get(1).getAsFloat(),
                                        jsonArray2.get(2).getAsFloat(),
                                        jsonArray2.size() > 3
                                                ? jsonArray2.get(3).getAsFloat()
                                                : 1.0F);
                    }

                    if (jsonObject1.has("baseColorTexture")) {
                        string =
                                texImage(
                                        jsonObject1.getAsJsonObject("baseColorTexture"),
                                        jsonArray1,
                                        strings);
                    }
                }

                JsonObject jsonObject3 = jsonObject.getAsJsonObject("extensions");
                if (string == null && jsonObject3 != null && jsonObject3.has("KHR_materials_pbrSpecularGlossiness")) {
                    JsonObject jsonObject2 = jsonObject3.getAsJsonObject("KHR_materials_pbrSpecularGlossiness");
                    if (jsonObject2.has("diffuseTexture")) {
                        string =
                                texImage(
                                        jsonObject2.getAsJsonObject("diffuseTexture"),
                                        jsonArray1,
                                        strings);
                    }
                }
            }

            return new ImportedModel.PartBuilder(new ImportedModel.Part(string, j));
        }

        private static String texImage(
                JsonObject jsonObject, JsonArray jsonArray, String[] strings) {
            int i = jsonObject.has("index") ? jsonObject.get("index").getAsInt() : -1;
            if (i >= 0 && i < jsonArray.size()) {
                JsonObject jsonObject1 = jsonArray.get(i).getAsJsonObject();
                int j = jsonObject1.has("source") ? jsonObject1.get("source").getAsInt() : -1;
                JsonObject jsonObject2 = jsonObject1.getAsJsonObject("extensions");
                if (j < 0 && jsonObject2 != null) {
                    for (String string : new String[] {"KHR_texture_basisu", "EXT_texture_webp"}) {
                        if (jsonObject2.has(string)) {
                            return null;
                        }
                    }
                }

                return j >= 0 && j < strings.length ? strings[j] : null;
            } else {
                return null;
            }
        }

        private static void swap(ImportedModel.PartBuilder partBuilder, int i, int j) {
            for (int k = 0; k < 3; k++) {
                float f = partBuilder.pos[i * 3 + k];
                partBuilder.pos[i * 3 + k] = partBuilder.pos[j * 3 + k];
                partBuilder.pos[j * 3 + k] = f;
                f = partBuilder.nrm[i * 3 + k];
                partBuilder.nrm[i * 3 + k] = partBuilder.nrm[j * 3 + k];
                partBuilder.nrm[j * 3 + k] = f;
            }

            for (int l = 0; l < 2; l++) {
                float g = partBuilder.uv[i * 2 + l];
                partBuilder.uv[i * 2 + l] = partBuilder.uv[j * 2 + l];
                partBuilder.uv[j * 2 + l] = g;
            }

            if (partBuilder.col != null) {
                int m = partBuilder.col[i];
                partBuilder.col[i] = partBuilder.col[j];
                partBuilder.col[j] = m;
            }
        }

        private static int[] triangles(int[] i, int j) {
            if (j == 4) {
                return i;
            }

            if (i.length < 3) {
                return new int[0];
            }

            int[] k = new int[(i.length - 2) * 3];

            for (int l = 0; l + 2 < i.length; l++) {
                if (j == 5) {
                    boolean bl = (l & 1) == 0;
                    k[l * 3] = i[l];
                    k[l * 3 + 1] = bl ? i[l + 1] : i[l + 2];
                    k[l * 3 + 2] = bl ? i[l + 2] : i[l + 1];
                } else {
                    k[l * 3] = i[0];
                    k[l * 3 + 1] = i[l + 1];
                    k[l * 3 + 2] = i[l + 2];
                }
            }

            return k;
        }

        private static byte[] readUri(String string, Path path) throws IOException {
            if (string.startsWith("data:")) {
                int i = string.indexOf(44);
                return Base64.getDecoder().decode(string.substring(i + 1));
            } else {
                String string1 = URLDecoder.decode(string, StandardCharsets.UTF_8);
                Path path1 = path.resolve(string1).normalize();
                if (!path1.startsWith(path.normalize())) {
                    String string2 = String.valueOf(string);
                    throw new IOException("Bad file reference in model: " + string2);
                } else {
                    return Files.readAllBytes(path1);
                }
            }
        }

        private static int comps(String string) {
            return switch (string) {
                case "SCALAR" -> 1;
                case "VEC2" -> 2;
                case "VEC3" -> 3;
                case "VEC4", "MAT2" ->
                        4;
                case "MAT3" -> 9;
                case "MAT4" -> 16;
                default -> 1;
            };
        }

        private static int csize(int i) {
            return switch (i) {
                case 5120, 5121 -> 1;
                case 5122, 5123 -> 2;
                default -> 4;
            };
        }

        private static float[] identity() {
            return new float[] {
                1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F,
                0.0F, 1.0F
            };
        }

        private static float[] local(JsonObject jsonObject) {
            if (!jsonObject.has("matrix")) {
                float w = 0.0F;
                float x = 0.0F;
                float y = 0.0F;
                float g = 0.0F;
                float h = 0.0F;
                float j = 0.0F;
                float k = 1.0F;
                float l = 1.0F;
                float m = 1.0F;
                float n = 1.0F;
                if (jsonObject.has("translation")) {
                    JsonArray jsonArray1 = jsonObject.getAsJsonArray("translation");
                    w = jsonArray1.get(0).getAsFloat();
                    x = jsonArray1.get(1).getAsFloat();
                    y = jsonArray1.get(2).getAsFloat();
                }

                if (jsonObject.has("rotation")) {
                    JsonArray jsonArray2 = jsonObject.getAsJsonArray("rotation");
                    g = jsonArray2.get(0).getAsFloat();
                    h = jsonArray2.get(1).getAsFloat();
                    j = jsonArray2.get(2).getAsFloat();
                    k = jsonArray2.get(3).getAsFloat();
                }

                if (jsonObject.has("scale")) {
                    JsonArray jsonArray3 = jsonObject.getAsJsonArray("scale");
                    l = jsonArray3.get(0).getAsFloat();
                    m = jsonArray3.get(1).getAsFloat();
                    n = jsonArray3.get(2).getAsFloat();
                }

                float z = g * g;
                float o = h * h;
                float p = j * j;
                float q = g * h;
                float r = g * j;
                float s = h * j;
                float t = k * g;
                float u = k * h;
                float v = k * j;
                return new float[] {
                    (1.0F - 2.0F * (o + p)) * l,
                    2.0F * (q + v) * l,
                    2.0F * (r - u) * l,
                    0.0F,
                    2.0F * (q - v) * m,
                    (1.0F - 2.0F * (z + p)) * m,
                    2.0F * (s + t) * m,
                    0.0F,
                    2.0F * (r + u) * n,
                    2.0F * (s - t) * n,
                    (1.0F - 2.0F * (z + o)) * n,
                    0.0F,
                    w,
                    x,
                    y,
                    1.0F
                };
            } else {
                JsonArray jsonArray = jsonObject.getAsJsonArray("matrix");
                float[] f = new float[16];

                for (int i = 0; i < 16; i++) {
                    f[i] = jsonArray.get(i).getAsFloat();
                }

                return f;
            }
        }

        private static float[] mul(float[] f, float[] g) {
            float[] h = new float[16];

            for (int i = 0; i < 4; i++) {
                for (int j = 0; j < 4; j++) {
                    h[i * 4 + j] =
                            f[j] * g[i * 4]
                                    + f[4 + j] * g[i * 4 + 1]
                                    + f[8 + j] * g[i * 4 + 2]
                                    + f[12 + j] * g[i * 4 + 3];
                }
            }

            return h;
        }

        private static float det3(float[] f) {
            return f[0] * (f[5] * f[10] - f[9] * f[6])
                    - f[4] * (f[1] * f[10] - f[9] * f[2])
                    + f[8] * (f[1] * f[6] - f[5] * f[2]);
        }

        private static float[] normalMatrix(float[] f) {
            float g = f[0];
            float h = f[4];
            float i = f[8];
            float j = f[1];
            float k = f[5];
            float l = f[9];
            float m = f[2];
            float n = f[6];
            float o = f[10];
            float p = k * o - l * n;
            float q = -(j * o - l * m);
            float r = j * n - k * m;
            float s = g * p + h * q + i * r;
            if (Math.abs(s) < 1.0E-20F) {
                return new float[] {1.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 1.0F};
            }

            float t = 1.0F / s;
            return new float[] {
                p * t,
                q * t,
                r * t,
                -(h * o - i * n) * t,
                (g * o - i * m) * t,
                -(g * n - h * m) * t,
                (h * l - i * k) * t,
                -(g * l - i * j) * t,
                (g * k - h * j) * t
            };
        }

        private static JsonArray arr(JsonObject jsonObject, String string) {
            return jsonObject != null
                            && jsonObject.has(string)
                            && jsonObject.get(string).isJsonArray()
                    ? jsonObject.getAsJsonArray(string)
                    : new JsonArray();
        }

        private static final class Ctx {
            final JsonArray accessors;
            final JsonArray views;
            final ByteBuffer[] buffers;

            Ctx(JsonObject jsonObject, ByteBuffer[] byteBuffers) {
                this.accessors = ImportedModel.GltfLoader.arr(jsonObject, "accessors");
                this.views = ImportedModel.GltfLoader.arr(jsonObject, "bufferViews");
                this.buffers = byteBuffers;
            }

            byte[] view(int i) {
                JsonObject jsonObject = this.views.get(i).getAsJsonObject();
                ByteBuffer byteBuffer = this.buffers[jsonObject.get("buffer").getAsInt()];
                int j = jsonObject.has("byteOffset") ? jsonObject.get("byteOffset").getAsInt() : 0;
                int k = jsonObject.get("byteLength").getAsInt();
                byte[] b = new byte[k];
                ByteBuffer byteBuffer1 = byteBuffer.duplicate();
                byteBuffer1.position(j);
                byteBuffer1.get(b);
                return b;
            }

            int components(int i) {
                return ImportedModel.GltfLoader.comps(
                        this.accessors.get(i).getAsJsonObject().get("type").getAsString());
            }

            float[] floats(int i) {
                JsonObject jsonObject = this.accessors.get(i).getAsJsonObject();
                int j = jsonObject.get("count").getAsInt();
                int k = ImportedModel.GltfLoader.comps(jsonObject.get("type").getAsString());
                int l = jsonObject.get("componentType").getAsInt();
                boolean bl =
                        jsonObject.has("normalized") && jsonObject.get("normalized").getAsBoolean();
                float[] f = new float[j * k];
                if (!jsonObject.has("bufferView")) {
                    return f;
                }

                JsonObject jsonObject1 =
                        this.views.get(jsonObject.get("bufferView").getAsInt()).getAsJsonObject();
                ByteBuffer byteBuffer = this.buffers[jsonObject1.get("buffer").getAsInt()];
                int m =
                        (jsonObject1.has("byteOffset") ? jsonObject1.get("byteOffset").getAsInt() : 0)
                                + (jsonObject.has("byteOffset")
                                        ? jsonObject.get("byteOffset").getAsInt()
                                        : 0);
                int n = ImportedModel.GltfLoader.csize(l);
                int o = jsonObject1.has("byteStride") ? jsonObject1.get("byteStride").getAsInt() : k * n;

                for (int p = 0; p < j; p++) {
                    for (int q = 0; q < k; q++) {
                        int r = m + p * o + q * n;

                        f[p * k + q] =
                                switch (l) {
                                    case 5120 ->
                                            bl
                                                    ? Math.max(byteBuffer.get(r) / 127.0F, -1.0F)
                                                    : byteBuffer.get(r);
                                    case 5121 ->
                                            bl
                                                    ? (byteBuffer.get(r) & 0xFF) / 255.0F
                                                    : byteBuffer.get(r) & 0xFF;
                                    case 5122 ->
                                            bl
                                                    ? Math.max(
                                                            byteBuffer.getShort(r) / 32767.0F,
                                                            -1.0F)
                                                    : byteBuffer.getShort(r);
                                    case 5123 ->
                                            bl
                                                    ? (byteBuffer.getShort(r) & 65535) / 65535.0F
                                                    : byteBuffer.getShort(r) & 65535;
                                    default -> 0.0F;
                                    case 5125 -> (float) (byteBuffer.getInt(r) & 4294967295L);
                                    case 5126 -> byteBuffer.getFloat(r);
                                };
                    }
                }

                return f;
            }

            int[] ints(int i) {
                JsonObject jsonObject = this.accessors.get(i).getAsJsonObject();
                int j = jsonObject.get("count").getAsInt();
                int k = jsonObject.get("componentType").getAsInt();
                JsonObject jsonObject1 =
                        this.views.get(jsonObject.get("bufferView").getAsInt()).getAsJsonObject();
                ByteBuffer byteBuffer = this.buffers[jsonObject1.get("buffer").getAsInt()];
                int l =
                        (jsonObject1.has("byteOffset") ? jsonObject1.get("byteOffset").getAsInt() : 0)
                                + (jsonObject.has("byteOffset")
                                        ? jsonObject.get("byteOffset").getAsInt()
                                        : 0);
                int m = ImportedModel.GltfLoader.csize(k);
                int n = jsonObject1.has("byteStride") ? jsonObject1.get("byteStride").getAsInt() : m;
                int[] o = new int[j];

                for (int p = 0; p < j; p++) {
                    int q = l + p * n;

                    o[p] =
                            switch (k) {
                                case 5121 -> byteBuffer.get(q) & 0xFF;
                                case 5123 -> byteBuffer.getShort(q) & 65535;
                                default -> byteBuffer.getInt(q);
                            };
                }

                return o;
            }

        }
    }

    static final class ObjLoader {
        static void load(ImportedModel importedModel, Path path) throws IOException {
            List<String> list = Files.readAllLines(path, StandardCharsets.UTF_8);
            float[] f = new float[3072];
            float[] g = null;
            float[] h = new float[2048];
            float[] i = new float[3072];
            int j = 0;
            int k = 0;
            int l = 0;
            HashMap<String, ImportedModel.ObjLoader.Mtl> hashMap = new HashMap<>();
            LinkedHashMap<String, ImportedModel.PartBuilder> linkedHashMap = new LinkedHashMap<>();
            String string = "";
            byte b = 0;
            byte c = 0;
            String string1 = "";
            String string2 = "";
            HashMap<String, Integer> hashMap1 = new HashMap<>();
            Path path1 = path.toAbsolutePath().getParent();
            boolean bl = list.stream().limit(8L).anyMatch(string11 -> string11.contains("Roblox"));
            float m = bl ? -1.0F : 1.0F;

            for (String string3 : (Iterable<String>) list) {
                String string4 = string3.trim();
                if (string4.startsWith("mtllib ")) {
                    for (String string5 : string4.substring(7).trim().split("\\s+(?=\\S+\\.mtl)")) {
                        readMtl(path1, string5.trim(), hashMap, importedModel);
                    }
                }
            }

            for (String string8 : (Iterable<String>) list) {
                String string9 = string8.trim();
                if (!string9.isEmpty() && string9.charAt(0) != '#') {
                    String[] strings = string9.split("\\s+");
                    switch (strings[0]) {
                        case "v":
                            if (j * 3 + 3 > f.length) {
                                f = Arrays.copyOf(f, f.length * 2);
                            }

                            f[j * 3] = m * f(strings, 1);
                            f[j * 3 + 1] = f(strings, 2);
                            f[j * 3 + 2] = m * f(strings, 3);
                            if (strings.length >= 7) {
                                if (g == null) {
                                    g = new float[f.length];
                                }

                                if (g.length < f.length) {
                                    g = Arrays.copyOf(g, f.length);
                                }

                                g[j * 3] = f(strings, 4);
                                g[j * 3 + 1] = f(strings, 5);
                                g[j * 3 + 2] = f(strings, 6);
                            }

                            j++;
                            break;
                        case "vt":
                            if (k * 2 + 2 > h.length) {
                                h = Arrays.copyOf(h, h.length * 2);
                            }

                            h[k * 2] = f(strings, 1);
                            h[k * 2 + 1] = strings.length > 2 ? f(strings, 2) : 0.0F;
                            k++;
                            break;
                        case "vn":
                            if (l * 3 + 3 > i.length) {
                                i = Arrays.copyOf(i, i.length * 2);
                            }

                            i[l * 3] = m * f(strings, 1);
                            i[l * 3 + 1] = f(strings, 2);
                            i[l * 3 + 2] = m * f(strings, 3);
                            l++;
                            break;
                        case "o":
                            string1 = string9.length() > 1 ? string9.substring(1).trim() : "";
                            b = ImportedModel.kindOf(string1);
                            break;
                        case "g":
                            string2 = string9.length() > 1 ? string9.substring(1).trim() : "";
                            c = ImportedModel.kindOf(string2);
                            break;
                        case "usemtl":
                            string = strings.length > 1 ? string9.substring(7).trim() : "";
                            break;
                        case "f":
                            if (importedModel.triangles
                                            + linkedHashMap.values().stream()
                                                    .mapToInt(partBuilder2 -> partBuilder2.n / 3)
                                                    .sum()
                                    > 300000) {
                                throw new IOException("Too detailed (over 300000 triangles)");
                            }

                            String string10 = string;
                            ImportedModel.PartBuilder partBuilder =
                                    linkedHashMap.computeIfAbsent(
                                            string10,
                                            string11 -> {
                                                ImportedModel.ObjLoader.Mtl mtl =
                                                        (ImportedModel.ObjLoader.Mtl)
                                                                hashMap.get(string11);
                                                return new ImportedModel.PartBuilder(
                                                        new ImportedModel.Part(
                                                                mtl == null ? null : mtl.map,
                                                                mtl == null ? -1 : mtl.color));
                                            });
                            partBuilder.curKind = c != 0 ? c : b;
                            String string7 = String.valueOf(string2);
                            String string6 = String.valueOf(string1);
                            partBuilder.curPiece =
                                    hashMap1.computeIfAbsent(
                                            string6 + "|" + string7,
                                            string11 -> hashMap1.size());
                            int n = strings.length - 1;
                            int[][] o = new int[n][];

                            for (int p = 0; p < n; p++) {
                                o[p] = corner(strings[p + 1], j, k, l);
                            }

                            for (int bc = 1; bc + 1 < n; bc++) {
                                int q = partBuilder.n;
                                int[][] r = new int[][] {o[0], o[bc], o[bc + 1]};
                                boolean bl1 = false;

                                for (int[] s : r) {
                                    int t = s[0];
                                    int u = s[1];
                                    int v = s[2];
                                    float w = 0.0F;
                                    float x = 0.0F;
                                    float y = 0.0F;
                                    float z = 0.0F;
                                    float ba = 0.0F;
                                    if (u >= 0 && u < k) {
                                        w = h[u * 2];
                                        x = 1.0F - h[u * 2 + 1];
                                    }

                                    if (v >= 0 && v < l) {
                                        y = i[v * 3];
                                        z = i[v * 3 + 1];
                                        ba = i[v * 3 + 2];
                                    } else {
                                        bl1 = true;
                                    }

                                    boolean bl2 = g != null && t * 3 + 2 < g.length;
                                    int bb =
                                            bl2
                                                    ? ImportedModel.rgba(
                                                            g[t * 3],
                                                            g[t * 3 + 1],
                                                            g[t * 3 + 2],
                                                            1.0F)
                                                    : -1;
                                    partBuilder.add(
                                            f[t * 3],
                                            f[t * 3 + 1],
                                            f[t * 3 + 2],
                                            y,
                                            z,
                                            ba,
                                            w,
                                            x,
                                            bb,
                                            bl2);
                                }

                                if (bl1) {
                                    ImportedModel.flatNormals(partBuilder.pos, partBuilder.nrm, q);
                                }
                            }

                        default:
                            break;
                    }
                }
            }

            for (ImportedModel.PartBuilder partBuilder1 : linkedHashMap.values()) {
                partBuilder1.finish(importedModel);
            }
        }

        private static int[] corner(String string, int i, int j, int k) {
            String[] strings = string.split("/", -1);
            int l = idx(strings[0], i);
            int m = strings.length > 1 && !strings[1].isEmpty() ? idx(strings[1], j) : -1;
            int n = strings.length > 2 && !strings[2].isEmpty() ? idx(strings[2], k) : -1;
            if (l >= 0 && l < i) {
                return new int[] {l, m, n};
            }

            String string1 = String.valueOf(string);
            throw new IllegalArgumentException("Bad face index " + string1);
        }

        private static int idx(String string, int i) {
            int j = Integer.parseInt(string);
            return j < 0 ? i + j : j - 1;
        }

        private static float f(String[] strings, int i) {
            return i < strings.length ? Float.parseFloat(strings[i]) : 0.0F;
        }

        private static void readMtl(
                Path path, String string, Map<String, ImportedModel.ObjLoader.Mtl> map, ImportedModel importedModel) {
            Path path1 = path.resolve(string);
            if (Files.exists(path1)) {
                try {
                    ImportedModel.ObjLoader.Mtl mtl = null;
                    float f = 1.0F;
                    float g = 1.0F;
                    float h = 1.0F;
                    float i = 1.0F;
                    boolean bl = false;

                    for (String string1 : Files.readAllLines(path1, StandardCharsets.UTF_8)) {
                        String string2 = string1.trim();
                        if (!string2.isEmpty() && string2.charAt(0) != '#') {
                            String[] strings = string2.split("\\s+");
                            switch (strings[0]) {
                                case "newmtl":
                                    if (mtl != null) {
                                        mtl.color =
                                                bl && mtl.map != null
                                                        ? -1
                                                        : ImportedModel.rgba(f, g, h, i);
                                    }

                                    mtl = new ImportedModel.ObjLoader.Mtl();
                                    i = 1.0F;
                                    h = 1.0F;
                                    g = 1.0F;
                                    f = 1.0F;
                                    bl = false;
                                    map.put(string2.substring(6).trim(), mtl);
                                    break;
                                case "Material":
                                    bl = true;
                                    break;
                                case "Kd":
                                    if (strings.length >= 4) {
                                        f = Float.parseFloat(strings[1]);
                                        g = Float.parseFloat(strings[2]);
                                        h = Float.parseFloat(strings[3]);
                                    }
                                    break;
                                case "d":
                                    if (strings.length >= 2) {
                                        i = Float.parseFloat(strings[1]);
                                    }
                                    break;
                                case "Tr":
                                    if (strings.length >= 2) {
                                        i = 1.0F - Float.parseFloat(strings[1]);
                                    }
                                    break;
                                case "map_Kd":
                                    if (mtl != null) {
                                        String string3 = strings[strings.length - 1];
                                        Path path2 = path.resolve(string3.replace('\\', '/'));
                                        if (!Files.exists(path2)) {
                                            path2 = path.resolve(path2.getFileName().toString());
                                        }

                                        if (Files.exists(path2)) {
                                            String string5 =
                                                    String.valueOf(
                                                            String.valueOf(path2.getFileName()));
                                            String string4 = "obj:" + string5;
                                            if (!importedModel.images.containsKey(string4)) {
                                                importedModel.images.put(
                                                        string4, Files.readAllBytes(path2));
                                            }

                                            mtl.map = string4;
                                        }
                                    }

                                default:
                                    break;
                            }
                        }
                    }

                    if (mtl != null) {
                        mtl.color = bl && mtl.map != null ? -1 : ImportedModel.rgba(f, g, h, i);
                    }
                } catch (Exception exception) {
                }
            }
        }

        private static final class Mtl {
            int color = -1;
            String map;
        }
    }

    public static final class Part {
        public final String image;
        public final int color;
        public float[] pos = new float[0];
        public float[] nrm = new float[0];
        public float[] uv = new float[0];
        public int[] vcol;
        public int count;
        int[] piece;
        public byte[] bone;

        Part(String string, int i) {
            this.image = string;
            this.color = i;
        }
    }

    static final class PartBuilder {
        final ImportedModel.Part part;
        float[] pos = new float[288];
        float[] nrm = new float[288];
        float[] uv = new float[192];
        int[] col;
        byte[] kd = new byte[96];
        byte curKind;
        int[] pc = new int[96];
        int curPiece = -1;
        int n;

        PartBuilder(ImportedModel.Part part) {
            this.part = part;
        }

        void add(
                float f,
                float g,
                float h,
                float i,
                float j,
                float k,
                float l,
                float m,
                int n,
                boolean bl) {
            if (this.n * 3 + 3 > this.pos.length) {
                int o = this.pos.length / 3 * 2;
                this.pos = Arrays.copyOf(this.pos, o * 3);
                this.nrm = Arrays.copyOf(this.nrm, o * 3);
                this.uv = Arrays.copyOf(this.uv, o * 2);
                if (this.col != null) {
                    this.col = Arrays.copyOf(this.col, o);
                }

                this.kd = Arrays.copyOf(this.kd, o);
                this.pc = Arrays.copyOf(this.pc, o);
            }

            if (bl && this.col == null) {
                this.col = new int[this.pos.length / 3];
                Arrays.fill(this.col, 0, this.n, -1);
            }

            this.pos[this.n * 3] = f;
            this.pos[this.n * 3 + 1] = g;
            this.pos[this.n * 3 + 2] = h;
            this.nrm[this.n * 3] = i;
            this.nrm[this.n * 3 + 1] = j;
            this.nrm[this.n * 3 + 2] = k;
            this.uv[this.n * 2] = l;
            this.uv[this.n * 2 + 1] = m;
            if (this.col != null) {
                this.col[this.n] = bl ? n : -1;
            }

            this.kd[this.n] = this.curKind;
            this.pc[this.n] = this.curPiece;
            this.n++;
        }

        void finish(ImportedModel importedModel) {
            if (this.n != 0) {
                this.part.pos = Arrays.copyOf(this.pos, this.n * 3);
                this.part.nrm = Arrays.copyOf(this.nrm, this.n * 3);
                this.part.uv = Arrays.copyOf(this.uv, this.n * 2);
                if (this.col != null) {
                    this.part.vcol = Arrays.copyOf(this.col, this.n);
                }

                this.part.bone = Arrays.copyOf(this.kd, this.n);
                this.part.piece = Arrays.copyOf(this.pc, this.n);
                this.part.count = this.n;
                importedModel.parts.add(this.part);
                importedModel.triangles = importedModel.triangles + this.n / 3;
            }
        }
    }
}
