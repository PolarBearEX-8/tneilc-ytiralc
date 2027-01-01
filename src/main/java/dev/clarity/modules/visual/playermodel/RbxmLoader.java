package dev.clarity.modules.visual.playermodel;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.channels.UnresolvedAddressException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;

final class RbxmLoader {
    static final int TORSO = 0;
    static final int HEAD = 1;
    static final int L_ARM = 2;
    static final int R_ARM = 3;
    static final int L_LEG = 4;
    static final int R_LEG = 5;
    private static final Logger LOG = System.getLogger("clarity");
    private static final Map<Integer, float[]> ROT = new HashMap<>();
    private static final Pattern URL_ID;
    private static final Pattern BRACKET;
    private static final String[] PART_NAMES;
    private static final int[] BODY_PART_ENUM;
    private static final String[] BODY_COLOR;
    private final ImportedModel m;
    private final RbxmLoader.Assets A;
    private final Map<Integer, RbxmLoader.Inst> all;
    private final RbxmLoader.Inst root;
    private final RbxmLoader.Inst[] parts = new RbxmLoader.Inst[6];
    private BufferedImage shirt;
    private BufferedImage pants;
    private final Map<Integer, String> clothed = new HashMap<>();
    private final List notes = new ArrayList<>();
    private RbxmLoader.RMesh headModel;
    private static final float[] ONE;
    private static final float[] ZERO;

    static byte[] lz4(byte[] b, int i, int j, int k) throws IOException {
        byte[] c = new byte[k];
        int l = i;
        int mx = i + j;
        int n = 0;

        try {
            while (l < mx) {
                int o = b[l++] & 255;
                int p = o >>> 4;
                int q;
                if (p == 15) {
                    do {
                        q = b[l++] & 255;
                        p += q;
                    } while (q == 255);
                }

                System.arraycopy(b, l, c, n, p);
                l += p;
                n += p;
                if (l < mx) {
                    q = b[l] & 255 | (b[l + 1] & 255) << 8;
                    l += 2;
                    int r = o & 15;
                    int s;
                    if (r == 15) {
                        do {
                            s = b[l++] & 255;
                            r += s;
                        } while (s == 255);
                    }

                    r += 4;
                    s = n - q;
                    if (q != 0 && s >= 0) {
                        for (int t = 0; t < r; t++) {
                            c[n++] = c[s++];
                        }
                        continue;
                    }

                    throw new IOException("corrupt compressed data");
                }
                break;
            }
        } catch (IndexOutOfBoundsException indexOutOfBoundsException) {
            throw new IOException("corrupt compressed data");
        }

        if (n != k) {
            throw new IOException("corrupt compressed data");
        } else {
            return c;
        }
    }

    static Map<Integer, RbxmLoader.Inst> parse(byte[] b) throws IOException {
        byte[] c = "<roblox!".getBytes(StandardCharsets.US_ASCII);
        if (b.length >= 32 && Arrays.equals(Arrays.copyOf(b, 8), c)) {
            LinkedHashMap<Integer, RbxmLoader.Inst> linkedHashMap = new LinkedHashMap<>();
            HashMap<Integer, String> hashMap = new HashMap<>();
            HashMap<Integer, int[]> hashMap1 = new HashMap<>();
            int i = 32;

            while (i + 16 <= b.length) {
                String string = new String(b, i, 4, StandardCharsets.US_ASCII);
                RbxmLoader.Buf buf = new RbxmLoader.Buf(b, i + 4);
                int j = buf.i32();
                int k = buf.i32();
                i += 16;
                byte[] d;
                if (j > 0) {
                    d = lz4(b, i, j, k);
                    i += j;
                } else {
                    d = Arrays.copyOfRange(b, i, i + k);
                    i += k;
                }

                if (string.startsWith("END")) {
                    break;
                }

                try {
                    RbxmLoader.Buf buf1 = new RbxmLoader.Buf(d, 0);
                    switch (string) {
                        case "INST":
                            int r = buf1.i32();
                            String string4 = buf1.str();
                            buf1.u8();
                            int t = buf1.i32();
                            int[] v = buf1.refs(t);
                            hashMap.put(r, string4);
                            hashMap1.put(r, v);

                            for (int p : v) {
                                RbxmLoader.Inst inst2 = new RbxmLoader.Inst();
                                inst2.id = p;
                                inst2.cls = string4;
                                linkedHashMap.put(p, inst2);
                            }
                            break;
                        case "PROP":
                            int q = buf1.i32();
                            String string3 = buf1.str();
                            int s = buf1.u8();
                            int[] u = (int[]) hashMap1.get(q);
                            if (u != null) {
                                readProp(linkedHashMap, u, string3, s, buf1);
                            }
                            break;
                        case "PRNT":
                            buf1.u8();
                            int l = buf1.i32();
                            int[] mx = buf1.refs(l);
                            int[] n = buf1.refs(l);

                            for (int o = 0; o < l; o++) {
                                RbxmLoader.Inst inst = (RbxmLoader.Inst) linkedHashMap.get(mx[o]);
                                RbxmLoader.Inst inst1 = (RbxmLoader.Inst) linkedHashMap.get(n[o]);
                                if (inst != null) {
                                    inst.parent = inst1;
                                    if (inst1 != null) {
                                        inst1.kids.add(inst);
                                    }
                                }
                            }

                        default:
                            break;
                    }
                } catch (RuntimeException runtimeException) {
                    Logger logger = LOG;
                    Level level = Level.WARNING;
                    String string2 = String.valueOf(String.valueOf(runtimeException));
                    String string1 = String.valueOf(string);
                    logger.log(level, "[Clarity] rbxm chunk " + string1 + " couldn't be read: " + string2);
                }
            }

            return linkedHashMap;
        } else {
            throw new IOException("Not a binary .rbxm file (re-save it from Studio as .rbxm, not .rbxmx)");
        }
    }

    private static void readProp(Map<Integer, RbxmLoader.Inst> map, int[] i, String string, int j, RbxmLoader.Buf buf) {
        int k = i.length;
        Object[] objects = new Object[k];
        switch (j) {
            case 1:
                for (int u = 0; u < k; u++) {
                    objects[u] = buf.str();
                }
                break;
            case 2:
                for (int t = 0; t < k; t++) {
                    objects[t] = buf.u8() != 0;
                }
                break;
            case 3:
                int[] s = buf.zigzag(k);

                for (int bd = 0; bd < k; bd++) {
                    objects[bd] = s[bd];
                }
                break;
            case 4:
                float[] h = buf.floats(k);

                for (int bc = 0; bc < k; bc++) {
                    objects[bc] = h[bc];
                }
                break;
            case 5:
            case 6:
            case 7:
            case 8:
            case 9:
            case 10:
            case 11:
            case 13:
            case 15:
            case 17:
            case 20:
            case 21:
            case 22:
            case 23:
            case 24:
            case 25:
            case 27:
            case 28:
            case 29:
            case 30:
            case 31:
            case 32:
            case 33:
            default:
                return;
            case 12:
            case 14:
                float[] g = buf.floats(k);
                float[] bb = buf.floats(k);
                float[] bg = buf.floats(k);

                for (int bk = 0; bk < k; bk++) {
                    objects[bk] = new float[] {g[bk], bb[bk], bg[bk]};
                }
                break;
            case 16:
                float[][] f = new float[k][];

                for (int z = 0; z < k; z++) {
                    int be = buf.u8();
                    if (be != 0) {
                        f[z] = ROT.getOrDefault(be, RbxmLoader.CF.IDENTITY.r);
                    } else {
                        float[] bi = new float[9];

                        for (int bl = 0; bl < 9; bl++) {
                            bi[bl] = buf.rawFloat();
                        }

                        f[z] = bi;
                    }
                }

                float[] ba = buf.floats(k);
                float[] bf = buf.floats(k);
                float[] bj = buf.floats(k);

                for (int bm = 0; bm < k; bm++) {
                    objects[bm] = new RbxmLoader.CF(f[bm], ba[bm], bf[bm], bj[bm]);
                }
                break;
            case 18:
                int[] r = buf.ints(k);

                for (int y = 0; y < k; y++) {
                    objects[y] = r[y];
                }
                break;
            case 19:
                int[] q = buf.refs(k);

                for (int x = 0; x < k; x++) {
                    objects[x] = new RbxmLoader.Ref(q[x]);
                }
                break;
            case 26:
                int p = buf.p;

                for (int w = 0; w < k; w++) {
                    objects[w] =
                            new float[] {
                                (buf.b[p + w] & 0xFF) / 255.0F,
                                (buf.b[p + k + w] & 0xFF) / 255.0F,
                                (buf.b[p + 2 * k + w] & 0xFF) / 255.0F
                            };
                }
                break;
            case 34:
                int[] l = buf.ints(k);
                int mx = buf.i32();
                String[] strings = new String[mx];

                for (int n = 0; n < mx; n++) {
                    strings[n] = buf.str();
                }

                int bh = 0;

                for (int o = 0; o < k; o++) {
                    objects[o] = l[o] == 2 && bh < mx ? strings[bh++] : null;
                }
        }

        for (int v = 0; v < k; v++) {
            RbxmLoader.Inst inst = (RbxmLoader.Inst) map.get(i[v]);
            if (inst != null && objects[v] != null) {
                inst.p.put(string, objects[v]);
            }
        }
    }

    static long assetId(String string) {
        if (string == null) {
            return -1L;
        }

        Matcher matcher = URL_ID.matcher(string);
        if (matcher.find()) {
            try {
                return Long.parseLong(matcher.group(1));
            } catch (NumberFormatException numberFormatException) {
            }
        }

        return -1L;
    }

    private static boolean isImage(byte[] b) {
        return b.length < 4
                ? false
                : (b[0] & 255) == 137 && b[1] == 80 && b[2] == 78 && b[3] == 71
                        || (b[0] & 255) == 255 && (b[1] & 255) == 216
                        || b[0] == 71 && b[1] == 73 && b[2] == 70
                        || b[0] == 66 && b[1] == 77;
    }

    static RbxmLoader.RMesh parseMesh(byte[] b) throws IOException {
        if (b.length >= 16 && new String(b, 0, 8, StandardCharsets.US_ASCII).equals("version ")) {
            int i = 0;

            while (i < b.length && b[i] != 10) {
                i++;
            }

            String string = new String(b, 8, Math.max(0, i - 8), StandardCharsets.US_ASCII).trim();

            int j;
            try {
                j = Integer.parseInt(string.substring(0, string.indexOf(46)));
            } catch (RuntimeException runtimeException) {
                String string1 = String.valueOf(string);
                throw new IOException("unknown mesh version " + string1);
            }

            int k = i + 1;
            if (j == 1) {
                return parseV1(new String(b, k, b.length - k, StandardCharsets.US_ASCII), string);
            }

            if (j >= 2 && j <= 5) {
                RbxmLoader.Buf buf = new RbxmLoader.Buf(b, k);
                int l = b[k] & 255 | (b[k + 1] & 255) << 8;
                int p = 0;
                int q = 0;
                int mx;
                int n;
                int o;
                if (j == 2) {
                    buf.p = k + 2;
                    o = buf.u8();
                    buf.u8();
                    mx = buf.i32();
                    n = buf.i32();
                } else if (j == 3) {
                    buf.p = k + 2;
                    o = buf.u8();
                    buf.u8();
                    buf.p += 2;
                    p = b[buf.p] & 255 | (b[buf.p + 1] & 255) << 8;
                    buf.p += 2;
                    mx = buf.i32();
                    n = buf.i32();
                } else {
                    buf.p = k + 4;
                    mx = buf.i32();
                    n = buf.i32();
                    p = b[buf.p] & 255 | (b[buf.p + 1] & 255) << 8;
                    buf.p += 2;
                    q = b[buf.p] & 255 | (b[buf.p + 1] & 255) << 8;
                    o = 40;
                }

                if (mx > 0 && n > 0 && mx <= 2000000 && n <= 2000000) {
                    int r = k + l;
                    long s = r + (long) mx * o + (q > 0 ? mx * 8L : 0L);
                    if (s + n * 12L > b.length) {
                        throw new IOException("truncated mesh");
                    }

                    int t = 0;
                    int u = n;
                    if (p >= 2) {
                        long v = s + n * 12L;
                        if (v + 8L <= b.length) {
                            int w = new RbxmLoader.Buf(b, (int) v).i32();
                            int x = new RbxmLoader.Buf(b, (int) v + 4).i32();
                            if (w >= 0 && x > w && x <= n) {
                                t = w;
                                u = x;
                            }
                        }
                    }

                    float[][] g = new float[mx][];
                    float[][] f = new float[mx][];
                    float[][] h = new float[mx][];
                    RbxmLoader.Buf buf1 = new RbxmLoader.Buf(b, r);

                    for (int y = 0; y < mx; y++) {
                        int z = r + y * o;
                        buf1.p = z;
                        g[y] = new float[] {buf1.rawFloat(), buf1.rawFloat(), buf1.rawFloat()};
                        f[y] = new float[] {buf1.rawFloat(), buf1.rawFloat(), buf1.rawFloat()};
                        h[y] = new float[] {buf1.rawFloat(), buf1.rawFloat()};
                    }

                    RbxmLoader.RMesh rMesh = new RbxmLoader.RMesh((u - t) * 3);
                    RbxmLoader.Buf buf2 = new RbxmLoader.Buf(b, (int) s + t * 12);

                    for (int ba = 0; ba < rMesh.count; ba++) {
                        int bb = buf2.i32();
                        if (bb < 0 || bb >= mx) {
                            throw new IOException("bad mesh index");
                        }

                        System.arraycopy(g[bb], 0, rMesh.p, ba * 3, 3);
                        System.arraycopy(f[bb], 0, rMesh.n, ba * 3, 3);
                        rMesh.t[ba * 2] = h[bb][0];
                        rMesh.t[ba * 2 + 1] = h[bb][1];
                    }

                    return rMesh;
                } else {
                    throw new IOException("empty or oversized mesh");
                }
            } else {
                String string2 = String.valueOf(string);
                throw new IOException("unsupported mesh version " + string2);
            }
        } else {
            throw new IOException("not a Roblox mesh");
        }
    }

    private static RbxmLoader.RMesh parseV1(String string, String string1) throws IOException {
        ArrayList<float[]> arrayList = new ArrayList<>();
        Matcher matcher = BRACKET.matcher(string);

        while (matcher.find()) {
            String[] strings = matcher.group(1).split(",");
            float[] f = new float[3];

            for (int i = 0; i < 3 && i < strings.length; i++) {
                f[i] = Float.parseFloat(strings[i].trim());
            }

            arrayList.add(f);
        }

        int k = arrayList.size() / 3;
        k -= k % 3;
        if (k == 0) {
            throw new IOException("empty mesh");
        }

        RbxmLoader.RMesh rMesh = new RbxmLoader.RMesh(k);

        for (int l = 0; l < k; l++) {
            float[] g = (float[]) arrayList.get(l * 3);
            float[] h = (float[]) arrayList.get(l * 3 + 1);
            float[] j = (float[]) arrayList.get(l * 3 + 2);
            rMesh.p[l * 3] = g[0] * 0.5F;
            rMesh.p[l * 3 + 1] = g[1] * 0.5F;
            rMesh.p[l * 3 + 2] = g[2] * 0.5F;
            rMesh.n[l * 3] = h[0];
            rMesh.n[l * 3 + 1] = h[1];
            rMesh.n[l * 3 + 2] = h[2];
            rMesh.t[l * 2] = j[0];
            rMesh.t[l * 2 + 1] = j[1];
        }

        return rMesh;
    }

    private static boolean windsBackwards(RbxmLoader.RMesh rMesh) {
        double d = 0.0;

        for (int b = 0; b + 2 < rMesh.count; b += 3) {
            int i = b * 3;
            int j = i + 3;
            int k = i + 6;
            double e = rMesh.p[j] - rMesh.p[i];
            double f = rMesh.p[j + 1] - rMesh.p[i + 1];
            double g = rMesh.p[j + 2] - rMesh.p[i + 2];
            double h = rMesh.p[k] - rMesh.p[i];
            double l = rMesh.p[k + 1] - rMesh.p[i + 1];
            double mx = rMesh.p[k + 2] - rMesh.p[i + 2];
            double n = f * mx - g * l;
            double o = g * h - e * mx;
            double p = e * l - f * h;
            double q = rMesh.n[i] + rMesh.n[j] + rMesh.n[k];
            double r = rMesh.n[i + 1] + rMesh.n[j + 1] + rMesh.n[k + 1];
            double s = rMesh.n[i + 2] + rMesh.n[j + 2] + rMesh.n[k + 2];
            d += n * q + o * r + p * s;
        }

        return d < 0.0;
    }

    static RbxmLoader.RMesh toModel(
            RbxmLoader.RMesh rMesh, RbxmLoader.CF cF, float[] f, float[] g) {
        RbxmLoader.RMesh rMesh1 = new RbxmLoader.RMesh(rMesh.count);
        boolean bl = windsBackwards(rMesh) ^ f[0] * f[1] * f[2] < 0.0F;

        for (int b = 0; b + 2 < rMesh.count; b += 3) {
            for (int i = 0; i < 3; i++) {
                int j = b + (bl && i > 0 ? 3 - i : i);
                int k = b + i;
                float[] h =
                        cF.pt(
                                rMesh.p[j * 3] * f[0] + g[0],
                                rMesh.p[j * 3 + 1] * f[1] + g[1],
                                rMesh.p[j * 3 + 2] * f[2] + g[2]);
                rMesh1.p[k * 3] = -h[0];
                rMesh1.p[k * 3 + 1] = h[1];
                rMesh1.p[k * 3 + 2] = -h[2];
                float l = rMesh.n[j * 3] / f[0];
                float mx = rMesh.n[j * 3 + 1] / f[1];
                float n = rMesh.n[j * 3 + 2] / f[2];
                float[] o = cF.dir(l, mx, n);
                float p = (float) Math.sqrt(o[0] * o[0] + o[1] * o[1] + o[2] * o[2]);
                if (p < 1.0E-9F) {
                    o[0] = 0.0F;
                    o[1] = 1.0F;
                    o[2] = 0.0F;
                    p = 1.0F;
                }

                rMesh1.n[k * 3] = -o[0] / p;
                rMesh1.n[k * 3 + 1] = o[1] / p;
                rMesh1.n[k * 3 + 2] = -o[2] / p;
                rMesh1.t[k * 2] = rMesh.t[j * 2];
                rMesh1.t[k * 2 + 1] = rMesh.t[j * 2 + 1];
            }
        }

        return rMesh1;
    }

    private static void quad(
            RbxmLoader.RMesh rMesh, int i, float[][] f, float g, float h, float j) {
        int[] k = new int[] {0, 1, 2, 0, 2, 3};

        for (int l = 0; l < 6; l++) {
            int mx = i + l;
            float[] n = f[k[l]];
            rMesh.p[mx * 3] = n[0];
            rMesh.p[mx * 3 + 1] = n[1];
            rMesh.p[mx * 3 + 2] = n[2];
            rMesh.n[mx * 3] = g;
            rMesh.n[mx * 3 + 1] = h;
            rMesh.n[mx * 3 + 2] = j;
        }
    }

    static RbxmLoader.RMesh box(float f, float g, float h) {
        float i = f / 2.0F;
        float j = g / 2.0F;
        float k = h / 2.0F;
        RbxmLoader.RMesh rMesh = new RbxmLoader.RMesh(36);
        quad(
                rMesh,
                0,
                new float[][] {{i, -j, -k}, {i, j, -k}, {i, j, k}, {i, -j, k}},
                1.0F,
                0.0F,
                0.0F);
        quad(
                rMesh,
                6,
                new float[][] {{-i, -j, k}, {-i, j, k}, {-i, j, -k}, {-i, -j, -k}},
                -1.0F,
                0.0F,
                0.0F);
        quad(
                rMesh,
                12,
                new float[][] {{-i, j, -k}, {-i, j, k}, {i, j, k}, {i, j, -k}},
                0.0F,
                1.0F,
                0.0F);
        quad(
                rMesh,
                18,
                new float[][] {{-i, -j, k}, {-i, -j, -k}, {i, -j, -k}, {i, -j, k}},
                0.0F,
                -1.0F,
                0.0F);
        quad(
                rMesh,
                24,
                new float[][] {{i, -j, k}, {i, j, k}, {-i, j, k}, {-i, -j, k}},
                0.0F,
                0.0F,
                1.0F);
        quad(
                rMesh,
                30,
                new float[][] {{-i, -j, -k}, {-i, j, -k}, {i, j, -k}, {i, -j, -k}},
                0.0F,
                0.0F,
                -1.0F);
        return rMesh;
    }

    static RbxmLoader.RMesh roundedHead() {
        byte b = 20;
        float f = 0.62F;
        float g = 0.6F;
        float h = 0.2F;
        float[][] i =
                new float[][] {
                    {0.0F, g}, {f - h, g}, {f, g - h}, {f, -g + h}, {f - h, -g}, {0.0F, -g}
                };
        float[][] j =
                new float[][] {
                    {0.0F, 1.0F},
                    {0.7071F, 0.7071F},
                    {1.0F, 0.0F},
                    {0.7071F, -0.7071F},
                    {0.0F, -1.0F}
                };
        RbxmLoader.RMesh rMesh = new RbxmLoader.RMesh((i.length - 1) * 20 * 6);
        int c = 0;

        for (int k = 0; k < i.length - 1; k++) {
            for (int l = 0; l < 20; l++) {
                double d = (Math.PI * 2) * l / 20.0;
                double e = (Math.PI * 2) * (l + 1) / 20.0;
                float mx = (float) Math.cos(d);
                float n = (float) Math.sin(d);
                float o = (float) Math.cos(e);
                float p = (float) Math.sin(e);
                float[][] q =
                        new float[][] {
                            {i[k][0] * mx, i[k][1], i[k][0] * n},
                            {i[k][0] * o, i[k][1], i[k][0] * p},
                            {i[k + 1][0] * o, i[k + 1][1], i[k + 1][0] * p},
                            {i[k + 1][0] * mx, i[k + 1][1], i[k + 1][0] * n}
                        };
                float r = (float) ((d + e) / 2.0);
                float s = (float) Math.cos(r);
                float t = (float) Math.sin(r);
                quad(rMesh, c, q, j[k][0] * s, j[k][1], j[k][0] * t);
                c += 6;
            }
        }

        return rMesh;
    }

    private RbxmLoader(
            ImportedModel importedModel, RbxmLoader.Assets assets, Map<Integer, RbxmLoader.Inst> map, RbxmLoader.Inst inst) {
        this.m = importedModel;
        this.A = assets;
        this.all = map;
        this.root = inst;
    }

    static Path cacheFolder(Path path) {
        Path path1 = path.toAbsolutePath().getParent();
        if (path1.getFileName() != null
                && path1.getFileName().toString().equals("builtin")
                && path1.getParent() != null) {
            path1 = path1.getParent();
        }

        return path1.resolve("rbxcache");
    }

    static void load(ImportedModel importedModel, Path path) throws IOException {
        Map<Integer, RbxmLoader.Inst> map = parse(Files.readAllBytes(path));
        RbxmLoader.Inst inst = null;

        for (RbxmLoader.Inst inst1 : map.values()) {
            if (inst1.cls.equals("Model")
                    && child(inst1, "Torso") != null
                    && child(inst1, "Head") != null) {
                inst = inst1;
                break;
            }
        }

        if (inst == null) {
            throw new IOException("No R6 character found (needs a Model with Head, Torso, Left/Right Arm and Left/Right Leg)");
        }

        RbxmLoader.Inst inst2 = firstOfClass(inst, "Humanoid");
        if (inst2 != null && inst2.num("RigType", 0) == 1) {
            throw new IOException("R15 rigs aren't supported, use an R6 character");
        }

        RbxmLoader rbxmLoader =
                new RbxmLoader(importedModel, new RbxmLoader.Assets(cacheFolder(path)), map, inst);
        rbxmLoader.build();
    }

    private static RbxmLoader.Inst child(RbxmLoader.Inst inst, String string) {
        for (RbxmLoader.Inst inst1 : inst.kids) {
            if (inst1.name().equals(string)) {
                return inst1;
            }
        }

        return null;
    }

    private static RbxmLoader.Inst firstOfClass(RbxmLoader.Inst inst, String string) {
        for (RbxmLoader.Inst inst1 : inst.kids) {
            if (inst1.cls.equals(string)) {
                return inst1;
            }
        }

        return null;
    }

    private static int rgb(float[] f) {
        return 0xFF000000
                | Math.round(clamp(f[0]) * 255.0F) << 16
                | Math.round(clamp(f[1]) * 255.0F) << 8
                | Math.round(clamp(f[2]) * 255.0F);
    }

    private static float clamp(float f) {
        return f < 0.0F ? 0.0F : Math.min(f, 1.0F);
    }

    private void build() throws IOException {
        for (int i = 0; i < 6; i++) {
            this.parts[i] = child(this.root, PART_NAMES[i]);
            if (this.parts[i] == null) {
                String string = String.valueOf(PART_NAMES[i]);
                throw new IOException("The character has no \"" + string + "\" (R6 rig expected)");
            }
        }

        RbxmLoader.Inst inst2 = firstOfClass(this.root, "BodyColors");
        RbxmLoader.Inst inst = firstOfClass(this.root, "Shirt");
        RbxmLoader.Inst inst1 = firstOfClass(this.root, "Pants");
        if (inst != null) {
            this.shirt = this.decode(this.A.image(assetId(inst.str("ShirtTemplateContent"))), "shirt");
        }

        if (inst1 != null) {
            this.pants = this.decode(this.A.image(assetId(inst1.str("PantsTemplateContent"))), "pants");
        }

        int[] j = new int[] {0, 2, 3, 4, 5, 1};

        for (int k : j) {
            this.bodyPart(k, inst2);
        }

        for (RbxmLoader.Inst inst3 : this.root.kids) {
            if (inst3.cls.equals("Accessory")) {
                this.accessory(inst3);
            }
        }

        this.pivots();
        this.m.fixedRig = true;
        if (!this.A.missing.isEmpty()) {
            ImportedModel importedModel = this.m;
            String string2 = String.valueOf(this.A.missing.size() == 1 ? "" : "s");
            String string1 = String.valueOf(this.A.missing.size());
            importedModel.note = string1 + " Roblox asset" + string2 + " unavailable, using placeholders (drop files named by id into clarity/models/rbxcache)";
            Logger logger = LOG;
            Level level = Level.WARNING;
            String string5 = this.m.name;
            String string4 = String.valueOf(String.valueOf(this.A.missing));
            String string3 = String.valueOf(string5);
            logger.log(level, "[Clarity] " + string3 + ": missing Roblox assets " + string4);
        }
    }

    private BufferedImage decode(byte[] b, String string) {
        if (b == null) {
            return null;
        }

        try {
            return ImageIO.read(new ByteArrayInputStream(b));
        } catch (Exception exception) {
            return null;
        }
    }

    private int bodyColor(int i, RbxmLoader.Inst inst) {
        float[] f = inst == null ? null : inst.vec(BODY_COLOR[i]);
        if (f == null) {
            f = this.parts[i].vec("Color3uint8");
        }

        return f == null ? -6053211 : rgb(f);
    }

    private RbxmLoader.Inst characterMesh(int i) {
        for (RbxmLoader.Inst inst : this.root.kids) {
            if (inst.cls.equals("CharacterMesh") && inst.num("BodyPart", -1) == BODY_PART_ENUM[i]) {
                return inst;
            }
        }

        return null;
    }

    private RbxmLoader.RMesh meshAsset(String string) {
        long l = assetId(string);
        byte[] b = this.A.get(l);
        if (b == null) {
            return null;
        }

        try {
            return parseMesh(b);
        } catch (Exception exception) {
            Logger logger = LOG;
            Level level = Level.WARNING;
            String string2 = String.valueOf(exception.getMessage());
            String string1 = String.valueOf(l);
            logger.log(level, "[Clarity] Roblox mesh " + string1 + " couldn't be read: " + string2);
            this.A.missing.add(l);
            return null;
        }
    }

    private String imageKey(long l, float[] f, int p) {
        byte[] b = this.A.image(l);
        if (b == null) {
            return null;
        }

        boolean bl = f != null && (f[0] != 1.0F || f[1] != 1.0F || f[2] != 1.0F);
        String string4;
        if (bl) {
            String string1 = String.valueOf(Arrays.hashCode(f));
            string4 = ":" + string1;
        } else {
            string4 = "";
        }

        String string3 = String.valueOf(string4);
        String string2 = String.valueOf(l);
        String string = "rbx:" + string2 + string3;
        if (this.m.images.containsKey(string)) {
            return string;
        }

        if (!bl) {
            this.m.images.put(string, b);
            return string;
        }

        BufferedImage bufferedImage = this.decode(b, "texture");
        if (bufferedImage == null) {
            this.m.images.put(string, b);
            return string;
        }

        BufferedImage bufferedImage1 =
                new BufferedImage(bufferedImage.getWidth(), bufferedImage.getHeight(), 2);

        for (int i = 0; i < bufferedImage.getHeight(); i++) {
            for (int j = 0; j < bufferedImage.getWidth(); j++) {
                int k = bufferedImage.getRGB(j, i);
                int mx = Math.min(255, Math.round((k >> 16 & 0xFF) * f[0]));
                int n = Math.min(255, Math.round((k >> 8 & 0xFF) * f[1]));
                int o = Math.min(255, Math.round((k & 0xFF) * f[2]));
                bufferedImage1.setRGB(j, i, k & 0xFF000000 | mx << 16 | n << 8 | o);
            }
        }

        this.m.images.put(string, png(bufferedImage1));
        return string;
    }

    private static byte[] png(BufferedImage bufferedImage) {
        try {
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            ImageIO.write(bufferedImage, "png", byteArrayOutputStream);
            return byteArrayOutputStream.toByteArray();
        } catch (IOException iOException) {
            throw new IllegalStateException(iOException);
        }
    }

    private String clothedTexture(int i) {
        if (this.shirt == null && this.pants == null) {
            return null;
        }

        String string = (String) this.clothed.get(i);
        if (string != null) {
            return string;
        }

        BufferedImage bufferedImage = this.shirt != null ? this.shirt : this.pants;
        int j = bufferedImage.getWidth();
        int k = bufferedImage.getHeight();
        BufferedImage bufferedImage1 = new BufferedImage(j, k, 2);
        Graphics2D graphics2D = bufferedImage1.createGraphics();
        graphics2D.setColor(new Color(i));
        graphics2D.fillRect(0, 0, j, k);
        if (this.pants != null) {
            graphics2D.drawImage(this.pants, 0, 0, j, k, null);
        }

        if (this.shirt != null) {
            graphics2D.drawImage(this.shirt, 0, 0, j, k, null);
        }

        graphics2D.dispose();
        String string2 = String.valueOf(Integer.toHexString(i));
        String string1 = "rbx:body:" + string2;
        this.m.images.put(string1, png(bufferedImage1));
        this.clothed.put(i, string1);
        return string1;
    }

    private void emit(RbxmLoader.RMesh rMesh, String string, int i, int j) {
        ImportedModel.PartBuilder partBuilder =
                new ImportedModel.PartBuilder(
                        new ImportedModel.Part(string, string != null ? -1 : i));
        partBuilder.curKind = (byte) j;

        for (int k = 0; k < rMesh.count; k++) {
            partBuilder.add(
                    rMesh.p[k * 3],
                    rMesh.p[k * 3 + 1],
                    rMesh.p[k * 3 + 2],
                    rMesh.n[k * 3],
                    rMesh.n[k * 3 + 1],
                    rMesh.n[k * 3 + 2],
                    rMesh.t[k * 2],
                    rMesh.t[k * 2 + 1],
                    0,
                    false);
        }

        partBuilder.finish(this.m);
    }

    private void bodyPart(int i, RbxmLoader.Inst inst) {
        RbxmLoader.Inst inst1 = this.parts[i];
        RbxmLoader.CF cF = inst1.cf("CFrame");
        float[] f = inst1.vec("size");
        if (f == null) {
            f = new float[] {1.0F, 2.0F, 1.0F};
        }

        int j = this.bodyColor(i, inst);
        RbxmLoader.RMesh rMesh = null;
        float[] g = ONE;
        float[] h = ZERO;
        String string = null;
        RbxmLoader.Inst inst2 = i == 1 ? null : this.characterMesh(i);
        if (inst2 != null) {
            rMesh = this.meshAsset(inst2.str("MeshContent"));
            if (rMesh != null) {
                long l = assetId(inst2.str("BaseTextureContent"));
                if (l >= 0L) {
                    string = this.imageKey(l, null, 0);
                } else {
                    string = this.clothedTexture(j);
                }
            }
        }

        if (rMesh == null && i == 1) {
            RbxmLoader.Inst inst5 = null;
            RbxmLoader.Inst inst3 = null;

            for (RbxmLoader.Inst inst4 : inst1.kids) {
                if (inst4.cls.equals("SpecialMesh")) {
                    if (inst4.num("MeshType", 0) == 5 && assetId(inst4.str("MeshContent")) >= 0L) {
                        if (inst5 == null) {
                            inst5 = inst4;
                        }
                    } else if (inst3 == null) {
                        inst3 = inst4;
                    }
                }
            }

            if (inst5 != null) {
                rMesh = this.meshAsset(inst5.str("MeshContent"));
                if (rMesh != null) {
                    g = vec3(inst5.vec("Scale"), ONE);
                    h = vec3(inst5.vec("Offset"), ZERO);
                    long mx = assetId(inst5.str("TextureContent"));
                    if (mx >= 0L) {
                        string = this.imageKey(mx, inst5.vec("VertexColor"), 0);
                    }
                }
            }

            if (rMesh == null) {
                rMesh = roundedHead();
                RbxmLoader.Inst inst6 = inst3 != null ? inst3 : inst5;
                g = inst6 == null ? ONE : vec3(inst6.vec("Scale"), ONE);
                h = ZERO;
            }
        }

        if (rMesh == null) {
            rMesh = box(f[0], f[1], f[2]);
            string = null;
        }

        RbxmLoader.RMesh rMesh1 = toModel(rMesh, cF, g, h);
        this.emit(rMesh1, string, j, i);
        if (i == 1) {
            this.headModel = rMesh1;
            this.face(inst1, rMesh1);
        }
    }

    private static float[] vec3(float[] f, float[] g) {
        return f == null ? g : f;
    }

    private void face(RbxmLoader.Inst inst, RbxmLoader.RMesh rMesh) {
        RbxmLoader.Inst inst1 = null;

        for (RbxmLoader.Inst inst2 : inst.kids) {
            if (inst2.cls.equals("Decal")
                    && inst2.num("Face", 5) == 5
                    && assetId(inst2.str("TextureContent")) >= 0L) {
                inst1 = inst2;
                break;
            }
        }

        if (inst1 != null) {
            String string = this.imageKey(assetId(inst1.str("TextureContent")), null, 0);
            if (string != null) {
                float q = Float.MAX_VALUE;
                float f = -Float.MAX_VALUE;
                float g = Float.MAX_VALUE;
                float h = -Float.MAX_VALUE;

                for (int i = 0; i < rMesh.count; i++) {
                    q = Math.min(q, rMesh.p[i * 3]);
                    f = Math.max(f, rMesh.p[i * 3]);
                    g = Math.min(g, rMesh.p[i * 3 + 1]);
                    h = Math.max(h, rMesh.p[i * 3 + 1]);
                }

                float r = Math.max(1.0E-6F, f - q);
                float j = Math.max(1.0E-6F, h - g);
                ImportedModel.PartBuilder partBuilder =
                        new ImportedModel.PartBuilder(new ImportedModel.Part(string, -1));
                partBuilder.curKind = 1;
                float k = 0.012F;

                for (int b = 0; b + 2 < rMesh.count; b += 3) {
                    if (!(rMesh.n[b * 3 + 2] < 0.25F)
                            && !(rMesh.n[(b + 1) * 3 + 2] < 0.25F)
                            && !(rMesh.n[(b + 2) * 3 + 2] < 0.25F)) {
                        for (int l = 0; l < 3; l++) {
                            int mx = b + l;
                            float n = rMesh.p[mx * 3];
                            float o = rMesh.p[mx * 3 + 1];
                            float p = rMesh.p[mx * 3 + 2];
                            partBuilder.add(
                                    n + rMesh.n[mx * 3] * 0.012F,
                                    o + rMesh.n[mx * 3 + 1] * 0.012F,
                                    p + rMesh.n[mx * 3 + 2] * 0.012F,
                                    rMesh.n[mx * 3],
                                    rMesh.n[mx * 3 + 1],
                                    rMesh.n[mx * 3 + 2],
                                    (n - q) / r,
                                    (h - o) / j,
                                    0,
                                    false);
                        }
                    }
                }

                partBuilder.finish(this.m);
            }
        }
    }

    private static int boneOf(RbxmLoader.Inst inst) {
        if (inst == null) {
            return 1;
        }

        for (int i = 0; i < 6; i++) {
            if (PART_NAMES[i].equals(inst.name())) {
                return i;
            }
        }

        return 1;
    }

    private void accessory(RbxmLoader.Inst inst) {
        RbxmLoader.Inst inst1 = child(inst, "Handle");
        if (inst1 != null && inst1.cls.equals("Part")) {
            RbxmLoader.Inst inst2 = firstOfClass(inst1, "SpecialMesh");
            if (inst2 != null && assetId(inst2.str("MeshContent")) >= 0L) {
                RbxmLoader.RMesh rMesh = this.meshAsset(inst2.str("MeshContent"));
                if (rMesh != null) {
                    RbxmLoader.CF cF = inst1.cf("CFrame");
                    int i = 1;
                    RbxmLoader.Inst inst3 = null;

                    for (RbxmLoader.Inst inst4 : inst1.kids) {
                        if (inst4.cls.equals("Weld") || inst4.cls.equals("ManualWeld")) {
                            inst3 = inst4;
                            break;
                        }
                    }

                    if (inst3 != null) {
                        RbxmLoader.Inst inst5 = inst3.ref("Part0", this.all);
                        RbxmLoader.Inst inst6 = inst3.ref("Part1", this.all);
                        if (inst5 == inst1 && inst6 != null) {
                            i = boneOf(inst6);
                            cF =
                                    inst6.cf("CFrame")
                                            .mul(inst3.cf("C1"))
                                            .mul(inst3.cf("C0").inverse());
                        }
                    }

                    float[] h = inst2.vec("VertexColor");
                    String string = null;
                    long l = assetId(inst2.str("TextureContent"));
                    if (l >= 0L) {
                        string = this.imageKey(l, h, 0);
                    }

                    byte b = -1;
                    if (string == null) {
                        float[] f = inst1.vec("Color3uint8");
                        float[] g = h == null ? ONE : h;
                        b =
                                (byte)
                                        (f == null
                                                ? -6053211
                                                : rgb(
                                                        new float[] {
                                                            f[0] * g[0], f[1] * g[1], f[2] * g[2]
                                                        }));
                    }

                    RbxmLoader.RMesh rMesh1 =
                            toModel(
                                    rMesh,
                                    cF,
                                    vec3(inst2.vec("Scale"), ONE),
                                    vec3(inst2.vec("Offset"), ZERO));
                    this.emit(rMesh1, string, b, i);
                }
            }
        }
    }

    private void pivots() {
        RbxmLoader.Inst inst = this.parts[0];
        String[] strings = new String[] {null, "Neck", "Left Shoulder", "Right Shoulder", "Left Hip", "Right Hip"};
        float[][] f =
                new float[][] {
                    null,
                    {0.0F, 1.0F, 0.0F},
                    {-1.0F, 0.5F, 0.0F},
                    {1.0F, 0.5F, 0.0F},
                    {-1.0F, -1.0F, 0.0F},
                    {1.0F, -1.0F, 0.0F}
                };

        for (int i = 1; i < 6; i++) {
            float[] g = null;
            RbxmLoader.Inst inst1 = child(inst, strings[i]);
            if (inst1 != null) {
                RbxmLoader.Inst inst2 = inst1.ref("Part0", this.all);
                if (inst2 != null) {
                    RbxmLoader.CF cF = inst1.cf("C0");
                    g = inst2.cf("CFrame").pt(cF.x, cF.y, cF.z);
                }
            }

            if (g == null) {
                g = inst.cf("CFrame").pt(f[i][0], f[i][1], f[i][2]);
            }

            this.m.pivot[i * 3] = -g[0];
            this.m.pivot[i * 3 + 1] = g[1];
            this.m.pivot[i * 3 + 2] = -g[2];
        }

        for (int j = 2; j <= 3; j++) {
            RbxmLoader.Inst inst3 = this.parts[j];
            float[] h = inst3.vec("size");
            float k = inst3.cf("CFrame").y - (h == null ? 2.0F : h[1]) / 2.0F;
            this.m.grip[j] = Math.max(0.2F, this.m.pivot[j * 3 + 1] - k - 0.1F);
        }
    }

    static {
        int[][] i =
                new int[][] {
                    {2, 1, 0, 0, 0, 1, 0, 0, 0, 1},
                    {3, 1, 0, 0, 0, 0, -1, 0, 1, 0},
                    {5, 1, 0, 0, 0, -1, 0, 0, 0, -1},
                    {6, 1, 0, 0, 0, 0, 1, 0, -1, 0},
                    {7, 0, 1, 0, 1, 0, 0, 0, 0, -1},
                    {9, 0, 0, 1, 1, 0, 0, 0, 1, 0},
                    {10, 0, -1, 0, 1, 0, 0, 0, 0, 1},
                    {12, 0, 0, -1, 1, 0, 0, 0, -1, 0},
                    {13, 0, 1, 0, 0, 0, 1, 1, 0, 0},
                    {14, 0, 0, -1, 0, 1, 0, 1, 0, 0},
                    {16, 0, -1, 0, 0, 0, -1, 1, 0, 0},
                    {17, 0, 0, 1, 0, -1, 0, 1, 0, 0},
                    {20, -1, 0, 0, 0, 1, 0, 0, 0, -1},
                    {21, -1, 0, 0, 0, 0, 1, 0, 1, 0},
                    {23, -1, 0, 0, 0, -1, 0, 0, 0, 1},
                    {24, -1, 0, 0, 0, 0, -1, 0, -1, 0},
                    {25, 0, 1, 0, -1, 0, 0, 0, 0, 1},
                    {27, 0, 0, -1, -1, 0, 0, 0, 1, 0},
                    {28, 0, -1, 0, -1, 0, 0, 0, 0, -1},
                    {30, 0, 0, 1, -1, 0, 0, 0, -1, 0},
                    {31, 0, 1, 0, 0, 0, -1, -1, 0, 0},
                    {32, 0, 0, 1, 0, 1, 0, -1, 0, 0},
                    {34, 0, -1, 0, 0, 0, 1, -1, 0, 0},
                    {35, 0, 0, -1, 0, -1, 0, -1, 0, 0}
                };

        for (int[] j : i) {
            float[] f = new float[9];

            for (int k = 0; k < 9; k++) {
                f[k] = j[k + 1];
            }

            ROT.put(j[0], f);
        }

        URL_ID = Pattern.compile("(?:[?&]id=|rbxassetid://)(\\d+)");
        BRACKET = Pattern.compile("\\[([^\\]]*)]");
        PART_NAMES = new String[] {"Torso", "Head", "Left Arm", "Right Arm", "Left Leg", "Right Leg"};
        BODY_PART_ENUM = new int[] {1, 0, 2, 3, 4, 5};
        BODY_COLOR = new String[] {"TorsoColor3", "HeadColor3", "LeftArmColor3", "RightArmColor3", "LeftLegColor3", "RightLegColor3"};
        ONE = new float[] {1.0F, 1.0F, 1.0F};
        ZERO = new float[] {0.0F, 0.0F, 0.0F};
    }

    private static final class Assets {
        final Path cache;
        final Map<Long, byte[]> memo = new HashMap<>();
        final Set<Long> missing = new LinkedHashSet<>();
        HttpClient http;
        boolean offline;

        Assets(Path path) {
            this.cache = path;
        }

        byte[] get(long l) {
            if (l < 0L) {
                return null;
            }

            if (this.memo.containsKey(l)) {
                return (byte[]) this.memo.get(l);
            }

            byte[] b = this.fromDisk(l);
            if (b == null) {
                b = this.download(l);
            }

            this.memo.put(l, b);
            if (b == null) {
                this.missing.add(l);
            }

            return b;
        }

        private byte[] fromDisk(long l) {
            for (String string : new String[] {"", ".mesh", ".png", ".jpg", ".jpeg"}) {
                try {
                    Path path1 = this.cache;
                    String string2 = String.valueOf(string);
                    String string1 = String.valueOf(l);
                    Path path = path1.resolve(string1 + string2);
                    if (Files.isRegularFile(path)) {
                        byte[] b = Files.readAllBytes(path);
                        if (b.length > 0) {
                            return b;
                        }
                    }
                } catch (Exception exception) {
                }
            }

            return null;
        }

        private byte[] download(long l) {
            if (this.offline) {
                return null;
            }

            try {
                if (this.http == null) {
                    this.http =
                            HttpClient.newBuilder()
                                    .followRedirects(Redirect.NORMAL)
                                    .connectTimeout(Duration.ofSeconds(8L))
                                    .build();
                }

                String string = String.valueOf(l);
                byte[] b = this.fetch("https://assetdelivery.roblox.com/v1/asset/?id=" + string);
                if (b == null) {
                    String string1 = String.valueOf(l);
                    byte[] c = this.fetch("https://assetdelivery.roblox.com/v2/assetId/" + string1);
                    if (c != null) {
                        JsonObject jsonObject =
                                JsonParser.parseString(new String(c, StandardCharsets.UTF_8))
                                        .getAsJsonObject();
                        JsonArray jsonArray =
                                jsonObject.has("locations") ? jsonObject.getAsJsonArray("locations") : null;
                        if (jsonArray != null && !jsonArray.isEmpty()) {
                            JsonElement jsonElement =
                                    jsonArray.get(0).getAsJsonObject().get("location");
                            if (jsonElement != null) {
                                b = this.fetch(jsonElement.getAsString());
                            }
                        }
                    }
                }

                if (b == null) {
                    return null;
                }

                try {
                    Files.createDirectories(this.cache);
                    Files.write(this.cache.resolve(Long.toString(l)), b);
                } catch (Exception exception) {
                }

                return b;
            } catch (ConnectException
                    | HttpConnectTimeoutException
                    | UnresolvedAddressException connectException) {
                this.offline = true;
                Logger logger = RbxmLoader.LOG;
                Level level = Level.WARNING;
                String string2 = String.valueOf(String.valueOf(connectException));
                logger.log(level, "[Clarity] Can't reach Roblox, using placeholder body parts: " + string2);
                return null;
            } catch (Exception exception1) {
                Logger logger1 = RbxmLoader.LOG;
                Level level1 = Level.WARNING;
                String string4 = String.valueOf(String.valueOf(exception1));
                String string3 = String.valueOf(l);
                logger1.log(level1, "[Clarity] Roblox asset " + string3 + " couldn't be downloaded: " + string4);
                return null;
            }
        }

        private byte[] fetch(String string) throws Exception {
            HttpRequest httpRequest =
                    HttpRequest.newBuilder(URI.create(string))
                            .timeout(Duration.ofSeconds(20L))
                            .header("User-Agent", "Mozilla/5.0 (Clarity)")
                            .header("Accept", "*/*")
                            .GET()
                            .build();
            var httpResponse = this.http.send(httpRequest, BodyHandlers.ofByteArray());
            return httpResponse.statusCode() / 100 == 2
                            && ((byte[]) httpResponse.body()).length != 0
                            && ((byte[]) httpResponse.body()).length <= 33554432
                    ? (byte[]) httpResponse.body()
                    : null;
        }

        byte[] image(long l) {
            byte[] b = this.get(l);

            for (int i = 0; i < 3 && b != null; i++) {
                if (RbxmLoader.isImage(b)) {
                    return b;
                }

                Matcher matcher =
                        RbxmLoader.URL_ID.matcher(
                                new String(b, 0, Math.min(b.length, 4096), StandardCharsets.UTF_8));
                if (!matcher.find()) {
                    return null;
                }

                long m = Long.parseLong(matcher.group(1));
                if (m == l) {
                    return null;
                }

                b = this.get(m);
            }

            return b != null && RbxmLoader.isImage(b) ? b : null;
        }

    }

    private static final class Buf {
        final byte[] b;
        int p;

        Buf(byte[] b, int i) {
            this.b = b;
            this.p = i;
        }

        int i32() {
            int i =
                    this.b[this.p] & 255
                            | (this.b[this.p + 1] & 255) << 8
                            | (this.b[this.p + 2] & 255) << 16
                            | (this.b[this.p + 3] & 255) << 24;
            this.p += 4;
            return i;
        }

        int u8() {
            return this.b[this.p++] & 0xFF;
        }

        String str() {
            int i = this.i32();
            if (i >= 0 && this.p + i <= this.b.length) {
                String string = new String(this.b, this.p, i, StandardCharsets.UTF_8);
                this.p += i;
                return string;
            } else {
                throw new IllegalStateException("bad string length");
            }
        }

        int[] ints(int i) {
            if (i >= 0 && this.p + 4L * i <= this.b.length) {
                int[] j = new int[i];

                for (int k = 0; k < i; k++) {
                    j[k] =
                            (this.b[this.p + k] & 255) << 24
                                    | (this.b[this.p + i + k] & 255) << 16
                                    | (this.b[this.p + 2 * i + k] & 255) << 8
                                    | this.b[this.p + 3 * i + k] & 255;
                }

                this.p += 4 * i;
                return j;
            } else {
                throw new IllegalStateException("bad array length");
            }
        }

        int[] zigzag(int i) {
            int[] j = this.ints(i);

            for (int k = 0; k < i; k++) {
                j[k] = j[k] >>> 1 ^ -(j[k] & 1);
            }

            return j;
        }

        int[] refs(int i) {
            int[] j = this.zigzag(i);

            for (int k = 1; k < i; k++) {
                j[k] += j[k - 1];
            }

            return j;
        }

        float[] floats(int i) {
            int[] j = this.ints(i);
            float[] f = new float[i];

            for (int k = 0; k < i; k++) {
                f[k] = Float.intBitsToFloat(Integer.rotateRight(j[k], 1));
            }

            return f;
        }

        float rawFloat() {
            return Float.intBitsToFloat(this.i32());
        }

    }

    static final class CF {
        final float[] r;
        final float x;
        final float y;
        final float z;
        static final RbxmLoader.CF IDENTITY =
                new RbxmLoader.CF(
                        new float[] {1.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 1.0F},
                        0.0F,
                        0.0F,
                        0.0F);

        CF(float[] f, float g, float h, float i) {
            this.r = f;
            this.x = g;
            this.y = h;
            this.z = i;
        }

        float[] pt(float f, float g, float h) {
            return new float[] {
                this.r[0] * f + this.r[1] * g + this.r[2] * h + this.x,
                this.r[3] * f + this.r[4] * g + this.r[5] * h + this.y,
                this.r[6] * f + this.r[7] * g + this.r[8] * h + this.z
            };
        }

        float[] dir(float f, float g, float h) {
            return new float[] {
                this.r[0] * f + this.r[1] * g + this.r[2] * h,
                this.r[3] * f + this.r[4] * g + this.r[5] * h,
                this.r[6] * f + this.r[7] * g + this.r[8] * h
            };
        }

        RbxmLoader.CF mul(RbxmLoader.CF cF1) {
            float[] f = new float[9];

            for (int i = 0; i < 3; i++) {
                for (int j = 0; j < 3; j++) {
                    f[i * 3 + j] =
                            this.r[i * 3] * cF1.r[j]
                                    + this.r[i * 3 + 1] * cF1.r[3 + j]
                                    + this.r[i * 3 + 2] * cF1.r[6 + j];
                }
            }

            float[] g = this.pt(cF1.x, cF1.y, cF1.z);
            return new RbxmLoader.CF(f, g[0], g[1], g[2]);
        }

        RbxmLoader.CF inverse() {
            float[] f =
                    new float[] {
                        this.r[0], this.r[3], this.r[6], this.r[1], this.r[4], this.r[7], this.r[2],
                        this.r[5], this.r[8]
                    };
            float g = -(f[0] * this.x + f[1] * this.y + f[2] * this.z);
            float h = -(f[3] * this.x + f[4] * this.y + f[5] * this.z);
            float i = -(f[6] * this.x + f[7] * this.y + f[8] * this.z);
            return new RbxmLoader.CF(f, g, h, i);
        }
    }

    static final class Inst {
        int id;
        String cls;
        RbxmLoader.Inst parent;
        final List<RbxmLoader.Inst> kids = new ArrayList<>();
        final Map<String, Object> p = new HashMap<>();

        String name() {
            Object object = this.p.get("Name");
            return object == null ? this.cls : object.toString();
        }

        String str(String string) {
            return this.p.get(string) instanceof String string1 ? string1 : null;
        }

        int num(String string, int i) {
            return this.p.get(string) instanceof Integer integer ? integer : i;
        }

        float flt(String string, float f) {
            return this.p.get(string) instanceof Float float1 ? float1 : f;
        }

        float[] vec(String string) {
            return this.p.get(string) instanceof float[] f ? f : null;
        }

        RbxmLoader.CF cf(String string) {
            return this.p.get(string) instanceof RbxmLoader.CF cF ? cF : RbxmLoader.CF.IDENTITY;
        }

        RbxmLoader.Inst ref(String string, Map<Integer, RbxmLoader.Inst> map) {
            return this.p.get(string) instanceof RbxmLoader.Ref ref
                    ? (RbxmLoader.Inst) map.get(ref.id)
                    : null;
        }

    }

    static final class RMesh {
        float[] p;
        float[] n;
        float[] t;
        int count;

        RMesh(int i) {
            this.count = i;
            this.p = new float[i * 3];
            this.n = new float[i * 3];
            this.t = new float[i * 2];
        }
    }

    private record Ref(int id) {}
}
