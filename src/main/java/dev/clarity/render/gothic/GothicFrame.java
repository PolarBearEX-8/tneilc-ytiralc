package dev.clarity.render.gothic;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class GothicFrame {
    public static final int MESH_STRIDE = 32;
    public static final int FX_STRIDE = 24;
    public static final int MAX_CASINGS = 8;
    public static final int FRAME_UBO = 528;
    public static final int MATERIAL_UBO = 16;
    public static final int BLUR_UBO = 16;
    public static final int LENS_UBO = 144;
    public static final String[] FX_TEXTURES =
            new String[] {
                "fx_muzzle_front",
                "fx_muzzle_side",
                "fx_smoke",
                "fx_bling_sheet",
                "fx_trail",
                "fx_ember",
                "fx_sniper_flash",
                "fx_halo",
                "fx_scorch",
                "fx_reticle"
            };
    public static final int FX_SHARED = 6;
    private final Map<GothicStage.Weapon, List<GothicFrame.Batch>> batches =
            new EnumMap<>(GothicStage.Weapon.class);
    private GothicFrame.Batch hands;
    public boolean climbingCharge = false;
    public final List<GothicFrame.Batch> draws = new ArrayList<>();
    public final List<GothicFrame.FxBatch> fx = new ArrayList<>();
    public ByteBuffer fxVertices = bytes(115200);
    public final ByteBuffer frameUbo = bytes(528);
    public final ByteBuffer lensUbo = bytes(144);
    public boolean lensPass;
    public boolean worldFx;
    private boolean bare;
    private double worldZx = 1.0E9;
    private double worldZy = 0.0;
    private static final float[] HEAT = new float[3];
    private int nv;
    public static final int[] BLUR_RADIUS = new int[] {3, 5, 7, 9, 11};

    public static List<GothicFrame.Part> readMesh(InputStream inputStream) throws IOException {
        ByteBuffer byteBuffer =
                ByteBuffer.wrap(inputStream.readAllBytes()).order(ByteOrder.LITTLE_ENDIAN);
        if (byteBuffer.getInt() == 1213418823 && byteBuffer.getInt() == 1) {
            int i = byteBuffer.getInt();
            ArrayList<GothicFrame.Part> arrayList = new ArrayList<>();

            for (int j = 0; j < i; j++) {
                GothicFrame.Part part = new GothicFrame.Part();
                byte[] b = new byte[byteBuffer.getInt()];
                byteBuffer.get(b);
                part.name = new String(b, "UTF-8");
                part.nv = byteBuffer.getInt();
                part.index = new int[byteBuffer.getInt()];
                part.morph = byteBuffer.getInt() != 0;
                part.data = new float[part.nv * (part.morph ? 14 : 8)];
                byteBuffer.asFloatBuffer().get(part.data);
                byteBuffer.position(byteBuffer.position() + part.data.length * 4);
                byteBuffer.asIntBuffer().get(part.index);
                byteBuffer.position(byteBuffer.position() + part.index.length * 4);
                arrayList.add(part);
            }

            return arrayList;
        } else {
            throw new IOException("Not a .gmesh v1 file");
        }
    }

    public void worldDepth(double d, double e, boolean bl) {
        if (bl) {
            this.worldZx = e;
            this.worldZy = d;
        } else {
            this.worldZx = e / 2.0;
            this.worldZy = (d - 1.0) / 2.0;
        }
    }

    public void weapon(GothicStage.Weapon weapon, List<GothicFrame.Part> list) {
        ArrayList<GothicFrame.Part> arrayList = new ArrayList<>();
        ArrayList<GothicFrame.Part> arrayList1 = new ArrayList<>();
        ArrayList<GothicFrame.Part> arrayList2 = new ArrayList<>();

        for (GothicFrame.Part part : list) {
            (part.name.equals("arrow")
                            ? arrayList1
                            : (!part.name.equals("eyepiece") && !part.name.startsWith("petal_")
                                    ? arrayList
                                    : arrayList2))
                    .add(part);
        }

        ArrayList<GothicFrame.Batch> arrayList3 = new ArrayList<>();
        arrayList3.add(new GothicFrame.Batch(weapon.id, arrayList));
        if (!arrayList1.isEmpty()) {
            arrayList3.add(new GothicFrame.Batch("arrow", arrayList1));
        }

        if (!arrayList2.isEmpty()) {
            arrayList3.add(new GothicFrame.Batch("scope", arrayList2));
        }

        this.batches.put(weapon, arrayList3);
    }

    public void hands(List<GothicFrame.Part> list, List<GothicFrame.Part> list1) {
        ArrayList<GothicFrame.Part> arrayList = new ArrayList<>(list);
        arrayList.addAll(list1);
        this.hands = new GothicFrame.Batch("gauntlet", arrayList);
    }

    public void build(GothicStage gothicStage, double d, boolean bl, boolean bl1, boolean bl2) {
        this.bare = bl2;
        gothicStage.collect();
        this.draws.clear();
        if (!this.bare) {
            for (GothicFrame.Batch batch : this.batches.get(gothicStage.weapon)) {
                boolean bl3 = batch.material.equals("arrow");
                batch.visible = true;
                batch.mat[0] = (float) (bl3 ? gothicStage.arrowGlow : gothicStage.glow);
                batch.mat[1] = (float) gothicStage.charge;
                batch.mat[2] = (float) gothicStage.flash;
                batch.mat[3] =
                        this.climbingCharge && batch.material.equals("bow") ? 1.0F : 0.0F;
                this.fill(batch, gothicStage);
                if (batch.visible) {
                    this.draws.add(batch);
                }
            }
        }

        if (gothicStage.handsVisible && !this.bare) {
            this.hands.mat[0] = 0.75F;
            this.fill(this.hands, gothicStage);
            this.draws.add(this.hands);
        }

        this.frame(gothicStage, d, bl, bl1);
        this.effects(gothicStage);
    }

    private void fill(GothicFrame.Batch batch, GothicStage gothicStage) {
        ByteBuffer byteBuffer = batch.vertices;
        byteBuffer.clear();
        boolean bl = false;

        for (GothicFrame.Part part : batch.parts) {
            if (part.name.equals("casing")) {
                for (int j = 0; j < 8; j++) {
                    int k = gothicStage.casings.size() - 8 + j;
                    part(
                            byteBuffer,
                            part,
                            k >= 0 ? (double[]) gothicStage.casings.get(k) : null,
                            0.0);
                }
            } else {
                int i = gothicStage.anim.node(part.name);
                boolean bl1 = i >= 0 && gothicStage.pose.visible(i);
                bl |= bl1;
                part(
                        byteBuffer,
                        part,
                        bl1 ? gothicStage.pose.matrixD(i) : null,
                        part.morph ? gothicStage.draw : 0.0);
            }
        }

        byteBuffer.flip();
        batch.visible = bl;
    }

    private static void part(ByteBuffer byteBuffer, GothicFrame.Part part, double[] d, double e) {
        if (d != null) {
            float bp = (float) d[0];
            float f = (float) d[1];
            float g = (float) d[2];
            float h = (float) d[4];
            float j = (float) d[5];
            float k = (float) d[6];
            float l = (float) d[8];
            float m = (float) d[9];
            float n = (float) d[10];
            float o = (float) d[12];
            float p = (float) d[13];
            float q = (float) d[14];
            float r = (float) e;
            int s = part.morph ? 14 : 8;
            float[] t = part.data;
            float u = j * n - k * m;
            float v = k * l - h * n;
            float w = h * m - j * l;
            float x = g * m - f * n;
            float y = bp * n - g * l;
            float z = f * l - bp * m;
            float ba = f * k - g * j;
            float bb = g * h - bp * k;
            float bc = bp * j - f * h;
            int bd = 0;

            for (int be = 0; bd < part.nv; be += s) {
                float bf = t[be];
                float bg = t[be + 1];
                float bh = t[be + 2];
                float bi = t[be + 3];
                float bj = t[be + 4];
                float bk = t[be + 5];
                if (part.morph) {
                    bf += t[be + 8] * r;
                    bg += t[be + 9] * r;
                    bh += t[be + 10] * r;
                    bi += t[be + 11] * r;
                    bj += t[be + 12] * r;
                    bk += t[be + 13] * r;
                }

                float bl = u * bi + x * bj + ba * bk;
                float bm = v * bi + y * bj + bb * bk;
                float bn = w * bi + z * bj + bc * bk;
                float bo = (float) Math.sqrt(bl * bl + bm * bm + bn * bn);
                bo = bo > 0.0F ? 1.0F / bo : 0.0F;
                byteBuffer
                        .putFloat(bp * bf + h * bg + l * bh + o)
                        .putFloat(f * bf + j * bg + m * bh + p)
                        .putFloat(g * bf + k * bg + n * bh + q)
                        .putFloat(t[be + 6])
                        .putFloat(t[be + 7])
                        .putFloat(bl * bo)
                        .putFloat(bm * bo)
                        .putFloat(bn * bo);
                bd++;
            }
        } else {
            for (int i = 0; i < part.nv; i++) {
                byteBuffer
                        .putFloat(0.0F)
                        .putFloat(0.0F)
                        .putFloat(1.0F)
                        .putFloat(0.0F)
                        .putFloat(0.0F)
                        .putFloat(0.0F)
                        .putFloat(0.0F)
                        .putFloat(1.0F);
            }
        }
    }

    private static float lin(int i) {
        double d = (i & 0xFF) / 255.0;
        return (float) (d <= 0.04045 ? d / 12.92 : Math.pow((d + 0.055) / 1.055, 2.4));
    }

    private static void col(ByteBuffer byteBuffer, int i, double d, double e) {
        byteBuffer
                .putFloat((float) (lin(i >> 16) * d))
                .putFloat((float) (lin(i >> 8) * d))
                .putFloat((float) (lin(i) * d))
                .putFloat((float) e);
    }

    private static void hot(ByteBuffer byteBuffer, int i, double d, double e) {
        for (int j = 0; j < 3; j++) {
            HEAT[j] = lin(i >> 16 - j * 8);
        }

        GothicTheme.heat(GothicTheme.paint(), HEAT);

        for (float f : HEAT) {
            byteBuffer.putFloat((float) (f * d));
        }

        byteBuffer.putFloat((float) e);
    }

    private static void vec(ByteBuffer byteBuffer, double d, double e, double f, double g) {
        byteBuffer.putFloat((float) d).putFloat((float) e).putFloat((float) f).putFloat((float) g);
    }

    private static void unit(ByteBuffer byteBuffer, double d, double e, double f) {
        double g = Math.sqrt(d * d + e * e + f * f);
        vec(byteBuffer, d / g, e / g, f / g, 0.0);
    }

    private void frame(GothicStage gothicStage, double d, boolean bl, boolean bl1) {
        ByteBuffer byteBuffer = this.frameUbo;
        byteBuffer.clear();

        for (float f : gothicStage.projection(d, bl, bl1)) {
            byteBuffer.putFloat(f);
        }

        for (float g : gothicStage.viewMatrix()) {
            byteBuffer.putFloat(g);
        }

        unit(byteBuffer, -0.6, 1.6, 1.1);
        unit(byteBuffer, 1.4, 0.6, -1.2);
        col(byteBuffer, 16773602, 1.9, 0.0);
        col(byteBuffer, 13223130, 0.5, 0.0);
        vec(
                byteBuffer,
                gothicStage.flashPos[0],
                gothicStage.flashPos[1],
                gothicStage.flashPos[2],
                4.0);
        vec(
                byteBuffer,
                gothicStage.emberPos[0],
                gothicStage.emberPos[1],
                gothicStage.emberPos[2],
                1.6);
        vec(byteBuffer, 0.0, -0.9, -6.2, 11.0);
        vec(byteBuffer, 0.0, -0.9, -11.5, 11.0);
        hot(byteBuffer, 16742960, gothicStage.flashPower, 1.6);
        hot(byteBuffer, 16726546, gothicStage.emberPower, 1.8);
        hot(byteBuffer, 16730652, 9.0, 1.7);
        hot(byteBuffer, 16730652, 16.0, 1.7);
        vec(byteBuffer, gothicStage.ribbonTime, 0.0, 0.0, 0.0);
        this.lens(gothicStage, d, bl, bl1, byteBuffer);

        for (float h : GothicTheme.paint()) {
            byteBuffer.putFloat(h);
        }

        byteBuffer.flip();
    }

    private void lens(
            GothicStage gothicStage, double d, boolean bl, boolean bl1, ByteBuffer byteBuffer) {
        ByteBuffer byteBuffer1 = this.lensUbo;
        byteBuffer1.clear();
        boolean bl2 = gothicStage.weapon == GothicStage.Weapon.SNIPER && !this.bare;
        float[] f = gothicStage.projection(d, bl, bl1);
        float[] g = gothicStage.viewMatrix();
        double[] e = new double[] {0.0, 0.0, 1.0};
        double[] h = new double[] {0.0, 0.0, 1.0};
        double[] i = new double[] {1.0, 0.0, 0.0};
        if (bl2) {
            double[] j = gothicStage.pose.matrixD(gothicStage.anim.node("weapon"));
            double[] k = GothicStage.LENS;
            double l = k[0];
            double n = k[1];
            double o = k[2];
            e =
                    eye(
                            g,
                            j[0] * l + j[4] * n + j[8] * o + j[12],
                            j[1] * l + j[5] * n + j[9] * o + j[13],
                            j[2] * l + j[6] * n + j[10] * o + j[14],
                            1.0);
            h = norm(eye(g, j[8], j[9], j[10], 0.0));
            i = norm(eye(g, j[0], j[1], j[2], 0.0));
        }

        double p = bl2 ? 0.027 : 0.0;
        vec(byteBuffer, e[0], e[1], e[2], p);
        vec(byteBuffer, h[0], h[1], h[2], gothicStage.aimS);
        double[] q = gothicStage.ripple;
        if (this.bare) {
            q[3] = 0.0;
            gothicStage.ripplePoint = null;
        }

        if (gothicStage.ripplePoint != null) {
            double[] m = gothicStage.ripplePoint;
            double r = -m[2];
            q[0] = f[0] * m[0] / r * 0.5 + 0.5;
            q[1] = (f[5] * m[1] / r - f[9]) * 0.5 + 0.5;
            gothicStage.ripplePoint = null;
        }

        vec(byteBuffer1, f[0], f[5], f[8], f[9]);
        vec(byteBuffer1, e[0], e[1], e[2], p);
        vec(byteBuffer1, h[0], h[1], h[2], gothicStage.aimS);
        vec(byteBuffer1, i[0], i[1], i[2], d);
        vec(
                byteBuffer1,
                gothicStage.tanWorld(),
                0.45
                        / Math.tan(Math.toRadians(gothicStage.fov) / 2.0)
                        * Math.tan(Math.toRadians(62.0) / 2.0)
                        / gothicStage.magnification,
                0.0,
                0.0);
        vec(byteBuffer1, q[0], q[1], q[2], q[3]);
        light(byteBuffer1, gothicStage, gothicStage.worldLight, gothicStage.worldLightPower);
        light(byteBuffer1, gothicStage, gothicStage.hitLight, gothicStage.hitLightPower);
        vec(byteBuffer1, this.worldZx, this.worldZy, 0.0, 0.0);
        byteBuffer1.flip();
        this.lensPass =
                bl2 || q[3] > 0.0 || gothicStage.worldLightPower + gothicStage.hitLightPower > 0.01;
    }

    private static double[] eye(float[] f, double d, double e, double g, double h) {
        return new double[] {
            f[0] * d + f[4] * e + f[8] * g + f[12] * h,
            f[1] * d + f[5] * e + f[9] * g + f[13] * h,
            f[2] * d + f[6] * e + f[10] * g + f[14] * h
        };
    }

    private static double[] norm(double[] d) {
        double e = Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]);
        return new double[] {d[0] / e, d[1] / e, d[2] / e};
    }

    private static void light(
            ByteBuffer byteBuffer, GothicStage gothicStage, double[] d, double e) {
        double[] f = gothicStage.worldCam;
        double g = d[0] - f[12];
        double h = d[1] - f[13];
        double i = d[2] - f[14];
        vec(
                byteBuffer,
                f[0] * g + f[1] * h + f[2] * i,
                f[4] * g + f[5] * h + f[6] * i,
                f[8] * g + f[9] * h + f[10] * i,
                e);
    }

    private void effects(GothicStage gothicStage) {
        this.fx.clear();
        this.worldFx = false;
        int i = 0;

        for (List list : (List<List<double[]>>) gothicStage.tracers) {
            i += list.size();
        }

        int m =
                (gothicStage.quads.size()
                                + gothicStage.sparks.size()
                                + i
                                + gothicStage.ribbonVerts.size())
                        * 4
                        * 24;
        if (this.fxVertices.capacity() < m) {
            this.fxVertices = bytes(m * 2);
        }

        this.fxVertices.clear();
        this.nv = 0;

        for (int n = 0; n < 2; n++) {
            boolean bl = n == 0;

            for (int j = 0; j < 2; j++) {
                for (GothicStage.Quad quad : (List<GothicStage.Quad>) gothicStage.quads) {
                    if (quad.world == bl && quad.additive == (j == 1) && (!this.bare || bl)) {
                        GothicFrame.FxBatch fxBatch =
                                this.batch("sprite", FX_TEXTURES[quad.tex], quad.additive, bl);
                        float[] f =
                                new float[] {
                                    (float) quad.u0,
                                    (float) quad.u1,
                                    (float) quad.u1,
                                    (float) quad.u0
                                };
                        float[] g =
                                new float[] {
                                    (float) quad.v0,
                                    (float) quad.v0,
                                    (float) quad.v1,
                                    (float) quad.v1
                                };

                        for (int k = 0; k < 4; k++) {
                            this.put(
                                    quad.p[k * 3],
                                    quad.p[k * 3 + 1],
                                    quad.p[k * 3 + 2],
                                    f[k],
                                    g[k],
                                    quad.r,
                                    quad.g,
                                    quad.b,
                                    quad.a);
                        }

                        this.nv += 4;
                        fxBatch.vertexCount += 4;
                    }
                }
            }

            if (bl) {
                for (List<double[]> list2 : (List<List<double[]>>) gothicStage.tracers) {
                    GothicFrame.FxBatch fxBatch2 = this.batch("tracer", null, true, true);

                    for (int c = 0; c + 3 < list2.size(); c += 2) {
                        for (int l : new int[] {c + 1, c + 3, c + 2, c}) {
                            double[] d = (double[]) list2.get(l);
                            this.put(d[0], d[1], d[2], d[3], d[4], d[5], d[6], d[7], d[8]);
                            this.nv++;
                            fxBatch2.vertexCount++;
                        }
                    }
                }
            }

            float[] h = gothicStage.viewMatrix();

            for (float[] o : (List<float[]>) gothicStage.sparks) {
                if (o.length > 7 == bl && (!this.bare || bl)) {
                    GothicFrame.FxBatch fxBatch3 = this.batch("spark", "fx_ember", true, bl);
                    double p = o[3] / 2.0F;

                    for (int s = 0; s < 4; s++) {
                        double t = s != 1 && s != 2 ? -p : p;
                        double e = s > 1 ? p : -p;
                        this.put(
                                o[0] + h[0] * t + h[1] * e,
                                o[1] + h[4] * t + h[5] * e,
                                o[2] + h[8] * t + h[9] * e,
                                s != 1 && s != 2 ? 0.0 : 1.0,
                                s > 1 ? 0.0 : 1.0,
                                o[4],
                                o[5],
                                o[6],
                                1.0);
                    }

                    this.nv += 4;
                    fxBatch3.vertexCount += 4;
                }
            }
        }

        List<double[]> list1 = gothicStage.ribbonVerts;
        if (list1.size() > 3 && !this.bare) {
            GothicFrame.FxBatch fxBatch1 = this.batch("ribbon", null, true, false);

            for (int b = 0; b + 3 < list1.size(); b += 2) {
                for (int q : new int[] {b + 1, b + 3, b + 2, b}) {
                    double[] r = (double[]) list1.get(q);
                    this.put(r[0], r[1], r[2], r[3], r[4], 0.0, 0.0, 0.0, r[5]);
                    this.nv++;
                    fxBatch1.vertexCount++;
                }
            }
        }

        this.fxVertices.flip();
    }

    private GothicFrame.FxBatch batch(String string, String string1, boolean bl, boolean bl1) {
        GothicFrame.FxBatch fxBatch =
                this.fx.isEmpty() ? null : (GothicFrame.FxBatch) this.fx.get(this.fx.size() - 1);
        if (fxBatch != null
                && fxBatch.shader.equals(string)
                && Objects.equals(fxBatch.texture, string1)
                && fxBatch.additive == bl
                && fxBatch.world == bl1) {
            return fxBatch;
        }

        fxBatch = new GothicFrame.FxBatch();
        fxBatch.shader = string;
        fxBatch.texture = string1;
        fxBatch.additive = bl;
        fxBatch.world = bl1;
        this.worldFx |= bl1;
        fxBatch.firstVertex = this.nv;
        this.fx.add(fxBatch);
        return fxBatch;
    }

    private void put(
            double d,
            double e,
            double f,
            double g,
            double h,
            double i,
            double j,
            double k,
            double l) {
        this.fxVertices
                .putFloat((float) d)
                .putFloat((float) e)
                .putFloat((float) f)
                .putFloat((float) g)
                .putFloat((float) h)
                .put(ub(i / 4.0))
                .put(ub(j / 4.0))
                .put(ub(k / 4.0))
                .put(ub(l));
    }

    private static byte ub(double d) {
        return (byte) Math.round(Math.max(0.0, Math.min(1.0, d)) * 255.0);
    }

    private static ByteBuffer bytes(int i) {
        return ByteBuffer.allocateDirect(i).order(ByteOrder.LITTLE_ENDIAN);
    }

    public static int[] bloomSizes(int i, int j) {
        int[] k = new int[10];
        int l = Math.round(i / 2.0F);
        int m = Math.round(j / 2.0F);

        for (int n = 0; n < 5; n++) {
            k[n * 2] = Math.max(1, l);
            k[n * 2 + 1] = Math.max(1, m);
            l = Math.round(l / 2.0F);
            m = Math.round(m / 2.0F);
        }

        return k;
    }

    public static final class Batch {
        public final String material;
        public final IntBuffer indices;
        public final int indexCount;
        public ByteBuffer vertices;
        public boolean visible;
        public final float[] mat = new float[4];
        final List<GothicFrame.Part> parts = new ArrayList<>();
        final int vertexCount;

        Batch(String string, List<GothicFrame.Part> list) {
            this.material = string;
            int i = 0;
            int j = 0;

            for (GothicFrame.Part part : list) {
                int k = part.name.equals("casing") ? 8 : 1;
                i += part.nv * k;
                j += part.index.length * k;
            }

            this.vertexCount = i;
            this.indexCount = j;
            this.indices =
                    ByteBuffer.allocateDirect(j * 4).order(ByteOrder.LITTLE_ENDIAN).asIntBuffer();
            this.vertices = GothicFrame.bytes(i * 32);
            int o = 0;

            for (GothicFrame.Part part1 : list) {
                this.parts.add(part1);
                int l = part1.name.equals("casing") ? 8 : 1;

                for (int m = 0; m < l; m++) {
                    for (int n : part1.index) {
                        this.indices.put(o + n);
                    }

                    o += part1.nv;
                }
            }

            this.indices.flip();
        }

    }

    public static final class FxBatch {
        public String shader;
        public String texture;
        public boolean additive;
        public boolean world;
        public int firstVertex;
        public int vertexCount;
    }

    public static final class Part {
        public String name;
        public int nv;
        public boolean morph;
        public float[] data;
        public int[] index;
    }
}
