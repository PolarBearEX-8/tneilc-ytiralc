package dev.clarity.clickgui;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import dev.clarity.util.ClResource;

public final class IconPaths {
    private static Map<String, List> icons;

    private IconPaths() {}

    public static synchronized List<IconPaths.Part> get(String string) {
        if (icons == null) {
            icons = load();
        }

        return (List) icons.get(string);
    }

    private static Map<String, List> load() {
        HashMap<String, List> hashMap = new HashMap<>();

        try (InputStream inputStream = ClResource.stream(IconPaths.class, "/assets/clarity/gui/icons.json")) {
            if (inputStream == null) {
                return hashMap;
            }

            String string = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
            parseJson(string, hashMap);
        } catch (Throwable throwable) {
        }

        return hashMap;
    }

    static void parseJson(String string, Map<String, List> map) {
        int i = 0;
        int j = string.length();

        while (true) {
            int k = string.indexOf(34, i);
            if (k < 0) {
                return;
            }

            int l = string.indexOf(34, k + 1);
            String string1 = string.substring(k + 1, l);
            int m = string.indexOf(91, l);
            int n = 0;
            int o = m;

            for (int p = m; p < j; p++) {
                char c = string.charAt(p);
                if (c == '[') {
                    n++;
                } else if (c == ']') {
                    if (--n == 0) {
                        o = p;
                        break;
                    }
                }
            }

            String string3 = string.substring(m + 1, o);
            ArrayList<IconPaths.Part> arrayList = new ArrayList<>();
            int q = 0;

            while (true) {
                int r = string3.indexOf(34, q);
                if (r < 0) {
                    map.put(string1, arrayList);
                    i = o + 1;
                    break;
                }

                int s = string3.indexOf(34, r + 1);
                String string2 = string3.substring(r + 1, s);
                int t = string3.indexOf(44, s);
                int u = string3.indexOf(93, s);
                boolean bl = string3.substring(t + 1, u).trim().startsWith("1");

                for (float[][] f : flatten(string2)) {
                    arrayList.add(new IconPaths.Part(f[0], f[1][0] > 0.5F, bl));
                }

                q = u + 1;
            }
        }
    }

    public static List<float[][]> flatten(String string) {
        ArrayList<float[][]> arrayList = new ArrayList<>();
        IconPaths.Tok tok = new IconPaths.Tok(string);
        ArrayList<Float> arrayList1 = new ArrayList<>();
        float f = 0.0F;
        float g = 0.0F;
        float h = 0.0F;
        float i = 0.0F;
        float j = 0.0F;
        float k = 0.0F;
        char c = 0;
        char d = 0;

        while (tok.more()) {
            if (tok.isCmd()) {
                c = tok.cmd();
            } else if (c == 0) {
                break;
            }

            boolean bl = Character.isLowerCase(c);
            char e = Character.toUpperCase(c);
            switch (e) {
                case 'A':
                    float z = tok.num();
                    float bd = tok.num();
                    float bh = tok.num();
                    float bj = tok.num();
                    float bm = tok.num();
                    float bo = tok.num();
                    float bq = tok.num();
                    if (bl) {
                        bo += f;
                        bq += g;
                    }

                    arc(arrayList1, f, g, z, bd, bh, bj != 0.0F, bm != 0.0F, bo, bq);
                    f = bo;
                    g = bq;
                    break;
                case 'B':
                case 'D':
                case 'E':
                case 'F':
                case 'G':
                case 'I':
                case 'J':
                case 'K':
                case 'N':
                case 'O':
                case 'P':
                case 'R':
                case 'U':
                case 'W':
                case 'X':
                case 'Y':
                default:
                    return arrayList;
                case 'C':
                case 'S':
                    float y;
                    float bc;
                    if (e == 'C') {
                        y = tok.num();
                        bc = tok.num();
                        if (bl) {
                            y += f;
                            bc += g;
                        }
                    } else {
                        char bf = Character.toUpperCase(d);
                        if (bf != 'C' && bf != 'S') {
                            y = f;
                            bc = g;
                        } else {
                            y = 2.0F * f - j;
                            bc = 2.0F * g - k;
                        }
                    }

                    float bg = tok.num();
                    float bi = tok.num();
                    float bk = tok.num();
                    float bn = tok.num();
                    if (bl) {
                        bg += f;
                        bi += g;
                        bk += f;
                        bn += g;
                    }

                    for (int bp = 1; bp <= 12; bp++) {
                        float s = bp / 12.0F;
                        float t = 1.0F - s;
                        arrayList1.add(
                                t * t * t * f
                                        + 3.0F * t * t * s * y
                                        + 3.0F * t * s * s * bg
                                        + s * s * s * bk);
                        arrayList1.add(
                                t * t * t * g
                                        + 3.0F * t * t * s * bc
                                        + 3.0F * t * s * s * bi
                                        + s * s * s * bn);
                    }

                    j = bg;
                    k = bi;
                    f = bk;
                    g = bn;
                    break;
                case 'H':
                    float x = tok.num();
                    if (bl) {
                        x += f;
                    }

                    f = x;
                    arrayList1.add(f);
                    arrayList1.add(g);
                    break;
                case 'L':
                    float w = tok.num();
                    float bb = tok.num();
                    if (bl) {
                        w += f;
                        bb += g;
                    }

                    f = w;
                    g = bb;
                    arrayList1.add(f);
                    arrayList1.add(g);
                    break;
                case 'M':
                    if (arrayList1.size() >= 4) {
                        arrayList.add(sub(arrayList1, false));
                    }

                    arrayList1.clear();
                    float v = tok.num();
                    float ba = tok.num();
                    if (bl) {
                        v += f;
                        ba += g;
                    }

                    h = v;
                    f = v;
                    i = ba;
                    g = ba;
                    arrayList1.add(f);
                    arrayList1.add(g);
                    c = (char) (bl ? 108 : 76);
                    break;
                case 'Q':
                case 'T':
                    float m;
                    float u;
                    if (e == 'Q') {
                        u = tok.num();
                        m = tok.num();
                        if (bl) {
                            u += f;
                            m += g;
                        }
                    } else {
                        char n = Character.toUpperCase(d);
                        if (n != 'Q' && n != 'T') {
                            u = f;
                            m = g;
                        } else {
                            u = 2.0F * f - j;
                            m = 2.0F * g - k;
                        }
                    }

                    float be = tok.num();
                    float o = tok.num();
                    if (bl) {
                        be += f;
                        o += g;
                    }

                    for (int p = 1; p <= 10; p++) {
                        float q = p / 10.0F;
                        float r = 1.0F - q;
                        arrayList1.add(r * r * f + 2.0F * r * q * u + q * q * be);
                        arrayList1.add(r * r * g + 2.0F * r * q * m + q * q * o);
                    }

                    j = u;
                    k = m;
                    f = be;
                    g = o;
                    break;
                case 'V':
                    float l = tok.num();
                    if (bl) {
                        l += g;
                    }

                    g = l;
                    arrayList1.add(f);
                    arrayList1.add(g);
                    break;
                case 'Z':
                    if (arrayList1.size() >= 4) {
                        arrayList.add(sub(arrayList1, true));
                    }

                    arrayList1.clear();
                    f = h;
                    g = i;
                    arrayList1.add(f);
                    arrayList1.add(g);
            }

            d = e == 'M' ? 'M' : c;
            if (e == 'Z') {
                c = 0;
            }
        }

        if (arrayList1.size() >= 4) {
            arrayList.add(sub(arrayList1, false));
        }

        return arrayList;
    }

    private static float[][] sub(List<Float> list, boolean bl) {
        float[] f = new float[list.size()];

        for (int i = 0; i < f.length; i++) {
            f[i] = (Float) list.get(i);
        }

        return new float[][] {f, {bl ? 1.0F : 0.0F}};
    }

    private static void arc(
            List<Float> list,
            float f,
            float g,
            float h,
            float i,
            float j,
            boolean bl,
            boolean bl1,
            float k,
            float l) {
        if (h != 0.0F && i != 0.0F && (f != k || g != l)) {
            double d = Math.toRadians(j);
            double e = Math.cos(d);
            double m = Math.sin(d);
            double n = (f - k) / 2.0;
            double o = (g - l) / 2.0;
            double p = e * n + m * o;
            double q = -m * n + e * o;
            double r = Math.abs(h);
            double s = Math.abs(i);
            double t = p * p / (r * r) + q * q / (s * s);
            if (t > 1.0) {
                double u = Math.sqrt(t);
                r *= u;
                s *= u;
            }

            double bj = r * r * s * s - r * r * q * q - s * s * p * p;
            double v = r * r * q * q + s * s * p * p;
            double w = Math.sqrt(Math.max(0.0, bj / v)) * (bl == bl1 ? -1 : 1);
            double x = w * r * q / s;
            double y = -w * s * p / r;
            double z = e * x - m * y + (f + k) / 2.0;
            double ba = m * x + e * y + (g + l) / 2.0;
            double bb = Math.atan2((q - y) / s, (p - x) / r);
            double bc = Math.atan2((-q - y) / s, (-p - x) / r);
            double bd = bc - bb;
            if (bl1 && bd < 0.0) {
                bd += Math.PI * 2;
            } else if (!bl1 && bd > 0.0) {
                bd -= Math.PI * 2;
            }

            int be = Math.max(4, (int) Math.ceil(Math.abs(bd) / Math.toRadians(9.0)));

            for (int bf = 1; bf <= be; bf++) {
                double bg = bb + bd * bf / be;
                double bh = r * Math.cos(bg);
                double bi = s * Math.sin(bg);
                list.add((float) (e * bh - m * bi + z));
                list.add((float) (m * bh + e * bi + ba));
            }
        } else {
            list.add(k);
            list.add(l);
        }
    }

    public static void main(String[] strings) throws Exception {
        LinkedHashMap<String, List> linkedHashMap = new LinkedHashMap<>();
        parseJson(
                new String(Files.readAllBytes(Path.of(strings[0])), StandardCharsets.UTF_8),
                linkedHashMap);
        StringBuilder stringBuilder = new StringBuilder("{");
        boolean bl = true;

        for (var entry : linkedHashMap.entrySet()) {
            if (!bl) {
                stringBuilder.append(',');
            }

            bl = false;
            stringBuilder.append('"').append((String) entry.getKey()).append("\":[");

            for (int i = 0; i < (entry.getValue()).size(); i++) {
                IconPaths.Part part = (IconPaths.Part) (entry.getValue()).get(i);
                if (i > 0) {
                    stringBuilder.append(',');
                }

                stringBuilder
                        .append("{\"closed\":")
                        .append(part.closed())
                        .append(",\"fill\":")
                        .append(part.fill())
                        .append(",\"pts\":[");

                for (int j = 0; j < part.pts().length; j++) {
                    if (j > 0) {
                        stringBuilder.append(',');
                    }

                    stringBuilder.append(part.pts()[j]);
                }

                stringBuilder.append("]}");
            }

            stringBuilder.append(']');
        }

        stringBuilder.append('}');
        Files.writeString(Path.of(strings[1]), stringBuilder.toString());
    }

    public record Part(float[] pts, boolean closed, boolean fill) {}

    private static final class Tok {
        final String s;
        int i = 0;

        Tok(String string) {
            this.s = string;
        }

        void skip() {
            while (this.i < this.s.length()
                    && (Character.isWhitespace(this.s.charAt(this.i))
                            || this.s.charAt(this.i) == ',')) {
                this.i++;
            }
        }

        boolean more() {
            this.skip();
            return this.i < this.s.length();
        }

        boolean isCmd() {
            this.skip();
            return this.i < this.s.length()
                    && Character.isLetter(this.s.charAt(this.i))
                    && this.s.charAt(this.i) != 'e'
                    && this.s.charAt(this.i) != 'E';
        }

        char cmd() {
            this.skip();
            return this.s.charAt(this.i++);
        }

        float num() {
            this.skip();
            int ix = this.i;
            if (this.i < this.s.length()
                    && (this.s.charAt(this.i) == '-' || this.s.charAt(this.i) == '+')) {
                this.i++;
            }

            boolean bl = false;

            while (this.i < this.s.length()) {
                char c = this.s.charAt(this.i);
                if (Character.isDigit(c)) {
                    this.i++;
                } else if (c == '.' && !bl) {
                    bl = true;
                    this.i++;
                } else {
                    if (c != 'e' && c != 'E' || this.i + 1 >= this.s.length()) {
                        break;
                    }

                    this.i++;
                    if (this.s.charAt(this.i) == '-' || this.s.charAt(this.i) == '+') {
                        this.i++;
                    }
                }
            }

            return ix == this.i ? 0.0F : Float.parseFloat(this.s.substring(ix, this.i));
        }
    }
}
