package dev.clarity.script;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import need.clarity.lib.luau.LuaError;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class Assets {
    static final int MAX = 16777216;
    static final String KINDS = "png, jpg, obj and glb";

    private Assets() {}

    static Path dir() {
        return ScriptManager.dir().resolve("assets");
    }

    static String name(String string) {
        String string1 = string.trim();
        if (string1.length() <= 64 && string1.matches("(?i)[a-z0-9][a-z0-9 _-]*\\.(png|jpg|jpeg|obj|glb)") && !string1.matches("(?i)(con|prn|aux|nul|com\\d|lpt\\d)\\..*")) {
            return string1;
        } else {
            throw new LuaError("The file name should be like cap.glb. Files can be png, jpg, obj and glb");
        }
    }

    static byte[] read(String string) {
        Path path = dir().resolve(name(string));

        try {
            if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
                String string1 = String.valueOf(string);
                throw new LuaError("There is no file called " + string1 + " in clarity/scripts/assets");
            } else if (Files.size(path) > 16777216L) {
                String string2 = String.valueOf(string);
                throw new LuaError(string2 + " is bigger than 16 MB");
            } else {
                return Files.readAllBytes(path);
            }
        } catch (IOException iOException) {
            String string3 = String.valueOf(string);
            throw new LuaError(string3 + " could not be read");
        }
    }

    static List<String> list() {
        ArrayList<String> arrayList = new ArrayList<>();

        try (Stream<Path> stream = Files.list(dir())) {
            for (Path path : (Iterable<Path>) stream.sorted()::iterator) {
                if (path.getFileName().toString().matches("(?i).*\\.(png|jpe?g|obj|glb)")) {
                    arrayList.add(path.getFileName().toString());
                }
            }
        } catch (IOException iOException) {
        }

        return arrayList;
    }

    static void save(String string, byte[] b) throws IOException {
        String string1 = name(string);
        if (b.length > 16777216) {
            throw new IOException("The file can be at most 16 MB");
        }

        String string2 = string1.substring(string1.lastIndexOf(46) + 1).toLowerCase(Locale.ROOT);

        boolean bl =
                switch (string2) {
                    case "png" ->
                            b.length > 8 && b[0] == -119 && b[1] == 80;
                    case "jpg", "jpeg" ->
                            b.length > 3 && b[0] == -1 && b[1] == -40;
                    case "glb" ->
                            b.length > 12 && b[0] == 103 && b[1] == 108 && b[2] == 84 && b[3] == 70;
                    default -> true;
                };
        if (!bl) {
            String string3 = String.valueOf(string2);
            throw new IOException("That is not a " + string3 + " file");
        }

        Files.createDirectories(dir());
        Path path = dir().resolve(string1);
        Path path2 = dir();
        String string4 = String.valueOf(string1);
        Path path1 = path2.resolve(string4 + ".tmp");
        Files.write(path1, b);
        Files.move(path1, path, StandardCopyOption.REPLACE_EXISTING);
    }

    static Model model(Script script, String string, double d, boolean bl) {
        byte[] b = read(string);
        Model model = new Model(script);
        script.models.add(model);

        try {
            if (string.toLowerCase(Locale.ROOT).endsWith(".glb")) {
                glb(script, model, b, bl);
            } else {
                if (!string.toLowerCase(Locale.ROOT).endsWith(".obj")) {
                    throw new LuaError("A model file should be obj or glb");
                }

                obj(model, new String(b, StandardCharsets.UTF_8));
            }
        } catch (LuaError luaError) {
            throw luaError;
        } catch (RuntimeException runtimeException) {
            String string2 =
                    String.valueOf(
                            runtimeException.getMessage() == null
                                    ? "the file is damaged"
                                    : runtimeException.getMessage());
            String string1 = String.valueOf(string);
            throw new LuaError(string1 + " could not be read: " + string2);
        }

        if (model.count == 0) {
            String string3 = String.valueOf(string);
            throw new LuaError(string3 + " has no triangles");
        }

        if (d > 0.0) {
            model.fit((float) d);
        }

        return model;
    }

    private static void obj(Model model, String string) {
        ArrayList<float[]> arrayList = new ArrayList<>();
        ArrayList<float[]> arrayList1 = new ArrayList<>();
        ArrayList<float[]> arrayList2 = new ArrayList<>();

        for (String string1 : string.split("\n")) {
            String[] strings = string1.strip().split("\\s+");
            switch (strings[0]) {
                case "v":
                    arrayList.add(
                            new float[] {
                                Float.parseFloat(strings[1]),
                                Float.parseFloat(strings[2]),
                                Float.parseFloat(strings[3])
                            });
                    break;
                case "vt":
                    arrayList1.add(
                            new float[] {
                                Float.parseFloat(strings[1]), 1.0F - Float.parseFloat(strings[2])
                            });
                    break;
                case "vn":
                    arrayList2.add(
                            new float[] {
                                Float.parseFloat(strings[1]),
                                Float.parseFloat(strings[2]),
                                Float.parseFloat(strings[3])
                            });
                    break;
                case "f":
                    int i = strings.length - 1;
                    if (i > 256) {
                        throw new LuaError("A face has too many corners");
                    }

                    int[][] j = new int[i][];

                    for (int k = 0; k < i; k++) {
                        String[] strings1 = strings[k + 1].split("/");
                        j[k] =
                                new int[] {
                                    at(strings1, 0, arrayList.size()),
                                    at(strings1, 1, arrayList1.size()),
                                    at(strings1, 2, arrayList2.size())
                                };
                    }

                    for (int l = 1; l + 1 < i; l++) {
                        face(model, arrayList, arrayList1, arrayList2, j[0], j[l], j[l + 1]);
                    }

                default:
                    break;
            }
        }
    }

    private static int at(String[] strings, int i, int j) {
        if (i < strings.length && !strings[i].isEmpty()) {
            int k = Integer.parseInt(strings[i]);
            k = k < 0 ? j + k : k - 1;
            if (k >= 0 && k < j) {
                return k;
            } else {
                throw new LuaError("A face uses a point that is not there");
            }
        } else {
            return -1;
        }
    }

    private static void face(Model model, List<float[]> list, List<float[]> list1, List<float[]> list2, int[]... i) {
        float[] f = new float[9];
        float[] g = new float[6];
        float[] h = new float[9];

        for (int j = 0; j < 3; j++) {
            System.arraycopy(list.get(i[j][0]), 0, f, j * 3, 3);
            if (i[j][1] >= 0) {
                System.arraycopy(list1.get(i[j][1]), 0, g, j * 2, 2);
            }

            if (i[j][2] >= 0) {
                System.arraycopy(list2.get(i[j][2]), 0, h, j * 3, 3);
            }
        }

        if (i[0][2] < 0 || i[1][2] < 0 || i[2][2] < 0) {
            flat(f, h);
        }

        model.tri(f, g, h, null);
    }

    private static void flat(float[] f, float[] g) {
        float h = f[3] - f[0];
        float i = f[4] - f[1];
        float j = f[5] - f[2];
        float k = f[6] - f[0];
        float l = f[7] - f[1];
        float m = f[8] - f[2];

        for (int b = 0; b < 9; b += 3) {
            g[b] = i * m - j * l;
            g[b + 1] = j * k - h * m;
            g[b + 2] = h * l - i * k;
        }
    }

    private static int num(JsonObject jsonObject, String string, int i) {
        return jsonObject.has(string) ? jsonObject.get(string).getAsInt() : i;
    }

    private static Assets.View view(JsonObject jsonObject, ByteBuffer byteBuffer, int i) {
        JsonObject jsonObject1 = jsonObject.getAsJsonArray("accessors").get(i).getAsJsonObject();
        if (jsonObject1.has("bufferView") && !jsonObject1.has("sparse")) {
            JsonObject jsonObject2 =
                    jsonObject
                            .getAsJsonArray("bufferViews")
                            .get(jsonObject1.get("bufferView").getAsInt())
                            .getAsJsonObject();
            int j = jsonObject1.get("componentType").getAsInt();
            int k = j != 5126 && j != 5125 ? (j != 5122 && j != 5123 ? 1 : 2) : 4;

            byte b =
                    switch (jsonObject1.get("type").getAsString()) {
                        case "SCALAR" ->
                                1;
                        case "VEC2" ->
                                2;
                        case "VEC3" ->
                                3;
                        case "VEC4" ->
                                4;
                        default -> throw new LuaError("The file uses an unknown data type");
                    };
            int m = num(jsonObject2, "byteStride", k * b);
            int n = num(jsonObject2, "byteOffset", 0) + num(jsonObject1, "byteOffset", 0);
            int l = jsonObject1.get("count").getAsInt();
            if (num(jsonObject2, "buffer", 0) == 0
                    && n >= 0
                    && l >= 0
                    && l <= 2400000
                    && n + (long) Math.max(0, l - 1) * m + k * b <= byteBuffer.limit()) {
                return new Assets.View(
                        byteBuffer,
                        n,
                        m,
                        j,
                        b,
                        l,
                        jsonObject1.has("normalized") && jsonObject1.get("normalized").getAsBoolean());
            } else {
                throw new LuaError("The file is damaged");
            }
        } else {
            throw new LuaError("The file uses compressed data. Export it without compression");
        }
    }

    private static void glb(Script script, Model model, byte[] b, boolean bl) {
        ByteBuffer byteBuffer = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN);
        if (byteBuffer.limit() >= 20
                && byteBuffer.getInt(0) == 1179937895
                && byteBuffer.getInt(4) == 2) {
            int i = byteBuffer.getInt(12);
            if (i >= 2 && 20L + i <= byteBuffer.limit()) {
                JsonObject jsonObject =
                        JsonParser.parseString(new String(b, 20, i, StandardCharsets.UTF_8))
                                .getAsJsonObject();
                if (jsonObject.has("extensionsRequired")) {
                    for (JsonElement jsonElement : jsonObject.getAsJsonArray("extensionsRequired")) {
                        if (jsonElement.getAsString().matches("KHR_draco_mesh_compression|EXT_meshopt_compression|KHR_texture_basisu")) {
                            throw new LuaError("The file uses compression. Export it without compression");
                        }
                    }
                }

                int j = 20 + i + 8;
                ByteBuffer byteBuffer1 =
                        j <= byteBuffer.limit()
                                ? byteBuffer
                                        .slice(j, byteBuffer.limit() - j)
                                        .order(ByteOrder.LITTLE_ENDIAN)
                                : ByteBuffer.allocate(0);
                HashMap<Integer, Picture> hashMap = new HashMap<>();
                if (jsonObject.has("nodes")) {
                    JsonArray jsonArray = jsonObject.getAsJsonArray("nodes");
                    boolean[] bl1 = new boolean[jsonArray.size()];

                    for (JsonElement jsonElement1 : jsonArray) {
                        if (jsonElement1.getAsJsonObject().has("children")) {
                            for (JsonElement jsonElement2 :
                                    jsonElement1.getAsJsonObject().getAsJsonArray("children")) {
                                bl1[jsonElement2.getAsInt()] = true;
                            }
                        }
                    }

                    int[] k = new int[] {5000};

                    for (int l = 0; l < jsonArray.size(); l++) {
                        if (!bl1[l]) {
                            node(
                                    script,
                                    model,
                                    jsonObject,
                                    byteBuffer1,
                                    jsonArray,
                                    l,
                                    new Matrix4f(),
                                    hashMap,
                                    bl,
                                    0,
                                    k);
                        }
                    }

                    model.image(null);
                    model.material(-1, 0.0F, 0.0F, 0.75F);
                }
            } else {
                throw new LuaError("The file is damaged");
            }
        } else {
            throw new LuaError("That is not a GLB file of version 2");
        }
    }

    private static void node(
            Script script,
            Model model,
            JsonObject jsonObject,
            ByteBuffer byteBuffer,
            JsonArray jsonArray,
            int i,
            Matrix4f matrix4f,
            Map<Integer, Picture> map,
            boolean bl,
            int j,
            int[] k) {
        if (j <= 64 && --k[0] >= 0) {
            JsonObject jsonObject1 = jsonArray.get(i).getAsJsonObject();
            Matrix4f matrix4f1 = new Matrix4f(matrix4f);
            if (jsonObject1.has("matrix")) {
                float[] f = new float[16];

                for (int l = 0; l < 16; l++) {
                    f[l] = jsonObject1.getAsJsonArray("matrix").get(l).getAsFloat();
                }

                matrix4f1.mul(new Matrix4f().set(f));
            }

            if (jsonObject1.has("translation")) {
                JsonArray jsonArray1 = jsonObject1.getAsJsonArray("translation");
                matrix4f1.translate(
                        jsonArray1.get(0).getAsFloat(),
                        jsonArray1.get(1).getAsFloat(),
                        jsonArray1.get(2).getAsFloat());
            }

            if (jsonObject1.has("rotation")) {
                JsonArray jsonArray2 = jsonObject1.getAsJsonArray("rotation");
                matrix4f1.rotate(
                        new Quaternionf(
                                jsonArray2.get(0).getAsFloat(),
                                jsonArray2.get(1).getAsFloat(),
                                jsonArray2.get(2).getAsFloat(),
                                jsonArray2.get(3).getAsFloat()));
            }

            if (jsonObject1.has("scale")) {
                JsonArray jsonArray3 = jsonObject1.getAsJsonArray("scale");
                matrix4f1.scale(
                        jsonArray3.get(0).getAsFloat(),
                        jsonArray3.get(1).getAsFloat(),
                        jsonArray3.get(2).getAsFloat());
            }

            if (jsonObject1.has("mesh")) {
                for (JsonElement jsonElement :
                        jsonObject
                                .getAsJsonArray("meshes")
                                .get(jsonObject1.get("mesh").getAsInt())
                                .getAsJsonObject()
                                .getAsJsonArray("primitives")) {
                    part(
                            script,
                            model,
                            jsonObject,
                            byteBuffer,
                            jsonElement.getAsJsonObject(),
                            matrix4f1,
                            map,
                            bl);
                }
            }

            if (jsonObject1.has("children")) {
                for (JsonElement jsonElement1 : jsonObject1.getAsJsonArray("children")) {
                    node(
                            script,
                            model,
                            jsonObject,
                            byteBuffer,
                            jsonArray,
                            jsonElement1.getAsInt(),
                            matrix4f1,
                            map,
                            bl,
                            j + 1,
                            k);
                }
            }
        } else {
            throw new LuaError("The file has too many parts");
        }
    }

    private static void part(
            Script script,
            Model model,
            JsonObject jsonObject,
            ByteBuffer byteBuffer,
            JsonObject jsonObject1,
            Matrix4f matrix4f,
            Map<Integer, Picture> map,
            boolean bl) {
        if (num(jsonObject1, "mode", 4) == 4) {
            JsonObject jsonObject2 = jsonObject1.getAsJsonObject("attributes");
            if (jsonObject2.has("POSITION")) {
                Assets.View view =
                        view(jsonObject, byteBuffer, jsonObject2.get("POSITION").getAsInt());
                Assets.View view1 =
                        jsonObject2.has("NORMAL")
                                ? view(
                                        jsonObject,
                                        byteBuffer,
                                        jsonObject2.get("NORMAL").getAsInt())
                                : null;
                Assets.View view2 =
                        jsonObject2.has("TEXCOORD_0")
                                ? view(
                                        jsonObject,
                                        byteBuffer,
                                        jsonObject2.get("TEXCOORD_0").getAsInt())
                                : null;
                Assets.View view3 =
                        jsonObject2.has("COLOR_0")
                                ? view(jsonObject, byteBuffer, jsonObject2.get("COLOR_0").getAsInt())
                                : null;
                Assets.View view4 =
                        jsonObject1.has("indices")
                                ? view(
                                        jsonObject,
                                        byteBuffer,
                                        jsonObject1.get("indices").getAsInt())
                                : null;
                float[] f = new float[] {1.0F, 1.0F, 1.0F, 1.0F};
                float g = 1.0F;
                float h = 1.0F;
                float i = 0.0F;
                Picture picture = null;
                boolean bl1 = !jsonObject1.has("material");
                if (!bl1) {
                    JsonObject jsonObject3 =
                            jsonObject
                                    .getAsJsonArray("materials")
                                    .get(jsonObject1.get("material").getAsInt())
                                    .getAsJsonObject();
                    JsonObject jsonObject4 =
                            jsonObject3.has("pbrMetallicRoughness")
                                    ? jsonObject3.getAsJsonObject("pbrMetallicRoughness")
                                    : new JsonObject();
                    if (jsonObject4.has("baseColorFactor")) {
                        for (int j = 0; j < 4; j++) {
                            f[j] = jsonObject4.getAsJsonArray("baseColorFactor").get(j).getAsFloat();
                        }
                    }

                    if (jsonObject4.has("metallicFactor")) {
                        g = jsonObject4.get("metallicFactor").getAsFloat();
                    }

                    if (jsonObject4.has("roughnessFactor")) {
                        h = jsonObject4.get("roughnessFactor").getAsFloat();
                    }

                    if (jsonObject4.has("metallicRoughnessTexture")) {
                        g *= 0.3F;
                        h *= 0.6F;
                    }

                    if (jsonObject3.has("emissiveFactor")) {
                        for (JsonElement jsonElement : jsonObject3.getAsJsonArray("emissiveFactor")) {
                            i = Math.max(i, jsonElement.getAsFloat());
                        }
                    }

                    if (jsonObject3.has("emissiveTexture")) {
                        i = 0.0F;
                    }

                    if (jsonObject4.has("baseColorTexture")) {
                        picture =
                                image(
                                        script,
                                        jsonObject,
                                        byteBuffer,
                                        jsonObject4
                                                .getAsJsonObject("baseColorTexture")
                                                .get("index")
                                                .getAsInt(),
                                        map,
                                        bl);
                    }

                    if (!jsonObject3.has("alphaMode")
                            || jsonObject3.get("alphaMode").getAsString().equals("OPAQUE")) {
                        f[3] = 1.0F;
                    }
                } else {
                    g = 0.0F;
                    h = 0.75F;
                }

                model.image(picture);
                model.material(-16777216, i, g, h);
                int s = view4 == null ? view.count : view4.count;
                Matrix3f matrix3f = matrix4f.normal(new Matrix3f());
                Vector3f vector3f = new Vector3f();

                for (int b = 0; b + 2 < s; b += 3) {
                    float[] k = new float[9];
                    float[] l = new float[6];
                    float[] m = new float[9];
                    int[] n = new int[3];

                    for (int o = 0; o < 3; o++) {
                        int p = view4 == null ? b + o : view4.index(b + o);
                        if (p < 0
                                || p >= view.count
                                || view1 != null && p >= view1.count
                                || view2 != null && p >= view2.count
                                || view3 != null && p >= view3.count) {
                            throw new LuaError("The file is damaged");
                        }

                        matrix4f.transformPosition(
                                view.get(p, 0), view.get(p, 1), view.get(p, 2), vector3f);
                        k[o * 3] = vector3f.x;
                        k[o * 3 + 1] = vector3f.y;
                        k[o * 3 + 2] = vector3f.z;
                        if (view1 != null) {
                            matrix3f.transform(
                                    view1.get(p, 0), view1.get(p, 1), view1.get(p, 2), vector3f);
                            m[o * 3] = vector3f.x;
                            m[o * 3 + 1] = vector3f.y;
                            m[o * 3 + 2] = vector3f.z;
                        }

                        if (view2 != null) {
                            l[o * 2] = view2.get(p, 0);
                            l[o * 2 + 1] = view2.get(p, 1);
                        }

                        int q = 0;

                        for (int r = 0; r < 3; r++) {
                            q =
                                    q << 8
                                            | Math.round(
                                                    255.0F
                                                            * (float)
                                                                    Math.pow(
                                                                            Math.max(
                                                                                    0.0F,
                                                                                    Math.min(
                                                                                            1.0F,
                                                                                            f[r]
                                                                                                    * (view3
                                                                                                                    == null
                                                                                                            ? 1.0F
                                                                                                            : view3
                                                                                                                    .get(
                                                                                                                            p,
                                                                                                                            r)))),
                                                                            0.45454545454545453));
                        }

                        n[o] = Math.round(255.0F * Math.max(0.0F, Math.min(1.0F, f[3]))) << 24 | q;
                    }

                    if (view1 == null) {
                        flat(k, m);
                    }

                    model.tri(k, l, m, n);
                }
            }
        }
    }

    private static Picture image(
            Script script,
            JsonObject jsonObject,
            ByteBuffer byteBuffer,
            int i,
            Map<Integer, Picture> map,
            boolean bl) {
        JsonObject jsonObject1 = jsonObject.getAsJsonArray("textures").get(i).getAsJsonObject();
        if (!jsonObject1.has("source")) {
            return null;
        }

        int j = jsonObject1.get("source").getAsInt();
        if (map.containsKey(j)) {
            return (Picture) map.get(j);
        }

        JsonObject jsonObject2 = jsonObject.getAsJsonArray("images").get(j).getAsJsonObject();
        byte[] b;
        if (jsonObject2.has("bufferView")) {
            JsonObject jsonObject3 =
                    jsonObject
                            .getAsJsonArray("bufferViews")
                            .get(jsonObject2.get("bufferView").getAsInt())
                            .getAsJsonObject();
            int k = num(jsonObject3, "byteOffset", 0);
            int l = jsonObject3.get("byteLength").getAsInt();
            if (k < 0 || l < 0 || (long) k + l > byteBuffer.limit()) {
                throw new LuaError("The file is damaged");
            }

            b = new byte[l];
            byteBuffer.get(k, b);
        } else {
            String string =
                    jsonObject2.has("uri") ? jsonObject2.get("uri").getAsString() : "";
            if (!string.startsWith("data:") || !string.contains("base64,")) {
                throw new LuaError("The textures should be inside the GLB file");
            }

            b = Base64.getDecoder().decode(string.substring(string.indexOf("base64,") + 7));
        }

        Picture picture = script.keep(Picture.decode(b));
        picture.smooth = bl;
        map.put(j, picture);
        return picture;
    }

    private record View(
            ByteBuffer b, int at, int step, int type, int parts, int count, boolean norm) {
        float get(int i, int j) {
            int k = this.at + i * this.step;

            return switch (this.type) {
                case 5120 -> this.b.get(k + j) / (this.norm ? 127.0F : 1.0F);
                case 5121 -> (this.b.get(k + j) & 0xFF) / (this.norm ? 255.0F : 1.0F);
                case 5122 -> this.b.getShort(k + j * 2) / (this.norm ? 32767.0F : 1.0F);
                case 5123 -> (this.b.getShort(k + j * 2) & 65535) / (this.norm ? 65535.0F : 1.0F);
                default -> throw new LuaError("The file uses an unknown number type");
                case 5125 -> (float) (this.b.getInt(k + j * 4) & 4294967295L);
                case 5126 -> this.b.getFloat(k + j * 4);
            };
        }

        int index(int i) {
            return this.type == 5125
                    ? this.b.getInt(this.at + i * this.step)
                    : (this.type == 5123
                            ? this.b.getShort(this.at + i * this.step) & 65535
                            : this.b.get(this.at + i * this.step) & 0xFF);
        }

    }
}
