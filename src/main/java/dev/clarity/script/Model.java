package dev.clarity.script;

import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.List;
import need.clarity.lib.luau.LuaError;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

final class Model {
    static final int FLOATS = 8;
    static final int INTS = 2;
    static final int STRIDE = 40;
    static final int MAX = 600000;
    final Script script;
    final List<Model.Group> groups = new ArrayList<>();
    float[] v = new float[2048];
    int[] m = new int[512];
    int count;
    final float[] lo = new float[] {1.0E9F, 1.0E9F, 1.0E9F};
    final float[] hi = new float[] {-1.0E9F, -1.0E9F, -1.0E9F};
    boolean dirty = true;
    boolean closed;
    boolean shaded;
    volatile byte[] shade;
    volatile int shadeFor = -1;
    int vao;
    int vbo;
    int sent;
    private final ArrayDeque<Matrix4f> stack = new ArrayDeque<>();
    private Matrix4f at = new Matrix4f();
    private int color = -1;
    private float glow;
    private float metal;
    private float rough = 0.75F;
    private Picture image;
    private final Vector3f a = new Vector3f();
    private final Vector3f b = new Vector3f();
    private static final int[][] SIDES =
            new int[][] {
                {0, 1, 2, 1},
                {0, 1, 2, -1},
                {1, 2, 0, 1},
                {1, 2, 0, -1},
                {2, 0, 1, 1},
                {2, 0, 1, -1}
            };

    Model(Script script) {
        this.script = script;
    }

    void clear() {
        this.script.vertices = this.script.vertices - this.count;
        this.count = 0;
        this.groups.clear();
        this.stack.clear();
        this.at = new Matrix4f();
        Arrays.fill(this.lo, 1.0E9F);
        Arrays.fill(this.hi, -1.0E9F);
        this.shade = null;
        this.shadeFor = -1;
        this.dirty = true;
    }

    void push() {
        if (this.stack.size() >= 64) {
            throw new LuaError("Too many push calls without pop");
        }

        this.stack.push(new Matrix4f(this.at));
    }

    void pop() {
        if (this.stack.isEmpty()) {
            throw new LuaError("There is a pop without a push");
        }

        this.at = (Matrix4f) this.stack.pop();
    }

    Matrix4f matrix() {
        return this.at;
    }

    void image(Picture picture) {
        this.image = picture;
    }

    void color(int i) {
        this.color = i;
    }

    void material(int i, float f, float g, float h) {
        this.color = i;
        this.glow = c01(f);
        this.metal = c01(g);
        this.rough = c01(h);
    }

    float glow() {
        return this.glow;
    }

    float metal() {
        return this.metal;
    }

    float rough() {
        return this.rough;
    }

    int color() {
        return this.color;
    }

    private static float c01(float f) {
        return Math.max(0.0F, Math.min(1.0F, f));
    }

    private void room(int i) {
        if (this.count + i > 600000) {
            throw new LuaError("A model can have at most 200000 triangles");
        }

        this.script.grow(i);
        if ((this.count + i) * 8 > this.v.length) {
            int j = Math.max(this.count + i, this.v.length / 8 * 2);
            this.v = Arrays.copyOf(this.v, j * 8);
            this.m = Arrays.copyOf(this.m, j * 2);
        }

        boolean bl = this.color >>> 24 < 250 || this.image != null && this.image.clearPixels();
        if (this.groups.isEmpty()
                || ((Model.Group) this.groups.getLast()).image != this.image
                || ((Model.Group) this.groups.getLast()).clear != bl) {
            this.groups.add(new Model.Group(this.image, bl, this.count));
        }

        ((Model.Group) this.groups.getLast()).to = this.count + i;
        this.dirty = true;
    }

    private void vertex(
            float f, float g, float h, float i, float j, float k, float l, float m, int n) {
        int o = this.count * 8;
        this.v[o] = f;
        this.v[o + 1] = g;
        this.v[o + 2] = h;
        this.v[o + 3] = i;
        this.v[o + 4] = j;
        this.v[o + 5] = k;
        this.v[o + 6] = l;
        this.v[o + 7] = m;
        this.m[this.count * 2] = n >>> 24 << 24 | (n & 0xFF) << 16 | n & 0xFF00 | n >> 16 & 0xFF;
        this.m[this.count * 2 + 1] =
                0xFF000000
                        | Math.round(this.rough * 255.0F) << 16
                        | Math.round(this.metal * 255.0F) << 8
                        | Math.round(this.glow * 255.0F);
        this.lo[0] = Math.min(this.lo[0], f);
        this.lo[1] = Math.min(this.lo[1], g);
        this.lo[2] = Math.min(this.lo[2], h);
        this.hi[0] = Math.max(this.hi[0], f);
        this.hi[1] = Math.max(this.hi[1], g);
        this.hi[2] = Math.max(this.hi[2], h);
        this.count++;
    }

    void tri(float[] f, float[] g, float[] h, int[] i) {
        for (float j : f) {
            if (!Float.isFinite(j)) {
                throw new LuaError("A position in the model is not a number");
            }
        }

        this.room(3);
        Matrix3f matrix3f = this.at.normal(new Matrix3f());

        for (int k = 0; k < 3; k++) {
            this.at.transformPosition(f[k * 3], f[k * 3 + 1], f[k * 3 + 2], this.a);
            matrix3f.transform(h[k * 3], h[k * 3 + 1], h[k * 3 + 2], this.b);
            if (this.b.lengthSquared() > 1.0E-12F) {
                this.b.normalize();
            } else {
                this.b.set(0.0F, 1.0F, 0.0F);
            }

            this.vertex(
                    this.a.x,
                    this.a.y,
                    this.a.z,
                    g == null ? 0.0F : g[k * 2],
                    g == null ? 0.0F : g[k * 2 + 1],
                    this.b.x,
                    this.b.y,
                    this.b.z,
                    i == null ? this.color : i[k]);
        }
    }

    void flat(Vec3 vec3, Vec3 vec31, Vec3 vec32, float[] f) {
        Vec3 vec33 = vec31.subtract(vec3).cross(vec32.subtract(vec3));
        float g = (float) vec33.x;
        float h = (float) vec33.y;
        float i = (float) vec33.z;
        this.tri(
                new float[] {
                    (float) vec3.x,
                    (float) vec3.y,
                    (float) vec3.z,
                    (float) vec31.x,
                    (float) vec31.y,
                    (float) vec31.z,
                    (float) vec32.x,
                    (float) vec32.y,
                    (float) vec32.z
                },
                f,
                new float[] {g, h, i, g, h, i, g, h, i},
                null);
    }

    void grid(float[][] f, float[][] g, int[] i, int j, int k, boolean bl, boolean bl1) {
        int l = j + 1;
        int mx = l * (k + 1);
        Vector3f[] vector3fs = new Vector3f[mx];

        for (int n = 0; n < mx; n++) {
            vector3fs[n] = new Vector3f();
        }

        Vector3f vector3f2 = new Vector3f();
        Vector3f vector3f = new Vector3f();
        Vector3f vector3f1 = new Vector3f();

        for (int o = 0; o < k; o++) {
            for (int p = 0; p < j; p++) {
                int q = o * l + p;
                int r = q + 1;
                int s = q + l;
                int t = s + 1;

                for (int[] u : new int[][] {{q, r, t}, {q, t, s}}) {
                    float[] h = f[u[0]];
                    float[] vx = f[u[1]];
                    float[] w = f[u[2]];
                    vector3f2.set(vx[0] - h[0], vx[1] - h[1], vx[2] - h[2]);
                    vector3f.set(w[0] - h[0], w[1] - h[1], w[2] - h[2]);
                    vector3f2.cross(vector3f, vector3f1);

                    for (int x : u) {
                        vector3fs[x].add(vector3f1);
                    }
                }
            }
        }

        if (bl) {
            for (int y = 0; y <= k; y++) {
                Vector3f vector3f3 = vector3fs[y * l];
                Vector3f vector3f5 = vector3fs[y * l + j];
                vector3f3.add(vector3f5);
                vector3f5.set(vector3f3);
            }
        }

        if (bl1) {
            for (int z = 0; z <= j; z++) {
                Vector3f vector3f4 = vector3fs[z];
                Vector3f vector3f6 = vector3fs[k * l + z];
                vector3f4.add(vector3f6);
                vector3f6.set(vector3f4);
            }
        }

        for (int ba = 0; ba <= k; ba += k) {
            boolean bl2 = true;
            float[] bd = f[ba * l];

            for (int bf = 1; bf <= j && bl2; bf++) {
                float[] bh = f[ba * l + bf];
                bl2 =
                        Math.abs(bh[0] - bd[0]) + Math.abs(bh[1] - bd[1]) + Math.abs(bh[2] - bd[2])
                                < 1.0E-4F;
            }

            if (bl2) {
                Vector3f vector3f7 = new Vector3f();

                for (int bi = 0; bi < j; bi++) {
                    vector3f7.add(vector3fs[ba * l + bi]);
                }

                for (int bj = 0; bj <= j; bj++) {
                    vector3fs[ba * l + bj].set(vector3f7);
                }
            }
        }

        for (Vector3f vector3f8 : vector3fs) {
            if (vector3f8.lengthSquared() > 1.0E-20F) {
                vector3f8.normalize();
            }
        }

        for (int bb = 0; bb < k; bb++) {
            for (int bc = 0; bc < j; bc++) {
                int be = bb * l + bc;
                int bg = be + 1;
                int bk = be + l;
                int bm = bk + 1;
                this.face(f, g, vector3fs, i, be, bg, bm);
                this.face(f, g, vector3fs, i, be, bm, bk);
            }
        }
    }

    private void face(
            float[][] f, float[][] g, Vector3f[] vector3fs, int[] i, int j, int k, int l) {
        float[] h = f[j];
        float[] mx = f[k];
        float[] n = f[l];
        float o = mx[0] - h[0];
        float p = mx[1] - h[1];
        float q = mx[2] - h[2];
        float r = n[0] - h[0];
        float s = n[1] - h[1];
        float t = n[2] - h[2];
        float u = p * t - q * s;
        float vx = q * r - o * t;
        float w = o * s - p * r;
        if (!(u * u + vx * vx + w * w < 1.0E-14F)) {
            this.tri(
                    new float[] {h[0], h[1], h[2], mx[0], mx[1], mx[2], n[0], n[1], n[2]},
                    new float[] {g[j][0], g[j][1], g[k][0], g[k][1], g[l][0], g[l][1]},
                    new float[] {
                        vector3fs[j].x,
                        vector3fs[j].y,
                        vector3fs[j].z,
                        vector3fs[k].x,
                        vector3fs[k].y,
                        vector3fs[k].z,
                        vector3fs[l].x,
                        vector3fs[l].y,
                        vector3fs[l].z
                    },
                    i == null ? null : new int[] {i[j], i[k], i[l]});
        }
    }

    void surface(int i, int j, boolean bl, boolean bl1, Model.Surface surface) {
        float[][] f = new float[(i + 1) * (j + 1)][];
        float[][] g = new float[f.length][];

        for (int k = 0; k <= j; k++) {
            for (int l = 0; l <= i; l++) {
                double d = (double) l / i;
                double e = (double) k / j;
                f[k * (i + 1) + l] = surface.at(bl && l == i ? 0.0 : d, bl1 && k == j ? 0.0 : e);
                g[k * (i + 1) + l] = new float[] {(float) d, (float) e};
            }
        }

        this.grid(f, g, null, i, j, bl, bl1);
    }

    void box(float f, float g, float h, float i, float j, float k, float l) {
        float[] mx = new float[] {f, g, h};
        float[] n = new float[] {i / 2.0F, j / 2.0F, k / 2.0F};
        float o = Math.max(0.0F, Math.min(l, Math.min(n[0], Math.min(n[1], n[2]))));

        for (int[] p : SIDES) {
            int q = p[0];
            int r = p[1];
            int s = p[2];
            int t = p[3];
            int u = o > 0.001F ? 4 : 0;
            float[] vx = ring(n[r], o, u);
            float[] w = ring(n[s], o, u);
            int x = vx.length - 1;
            int y = w.length - 1;

            for (int z = 0; z < y; z++) {
                for (int ba = 0; ba < x; ba++) {
                    float[][] bb = new float[4][3];
                    float[][] bc = new float[4][3];
                    float[] bd = new float[8];

                    for (int be = 0; be < 4; be++) {
                        float bf = vx[ba + (be != 1 && be != 2 ? 0 : 1)];
                        float bg = w[z + (be >= 2 ? 1 : 0)];
                        float[] bh = new float[3];
                        bh[q] = n[q] * t;
                        bh[r] = bf;
                        bh[s] = bg;
                        round(bh, n, o, bb[be], bc[be], q, t);
                        bd[be * 2] = bf / (n[r] * 2.0F) + 0.5F;
                        bd[be * 2 + 1] = 0.5F - bg / (n[s] * 2.0F);

                        for (int bi = 0; bi < 3; bi++) {
                            bb[be][bi] = bb[be][bi] + mx[bi];
                        }
                    }

                    this.quad(bb, bd, bc, 0, 1, 2);
                    this.quad(bb, bd, bc, 0, 2, 3);
                }
            }
        }
    }

    private void quad(float[][] f, float[] g, float[][] h, int i, int j, int k) {
        this.tri(
                new float[] {
                    f[i][0], f[i][1], f[i][2], f[j][0], f[j][1], f[j][2], f[k][0], f[k][1], f[k][2]
                },
                new float[] {
                    g[i * 2], g[i * 2 + 1], g[j * 2], g[j * 2 + 1], g[k * 2], g[k * 2 + 1]
                },
                new float[] {
                    h[i][0], h[i][1], h[i][2], h[j][0], h[j][1], h[j][2], h[k][0], h[k][1], h[k][2]
                },
                null);
    }

    private static float[] ring(float f, float g, int i) {
        if (i == 0) {
            return new float[] {-f, f};
        }

        ArrayList<Float> arrayList = new ArrayList<>();

        for (int j = 0; j <= i; j++) {
            arrayList.add(-f + g - g * (float) Math.tan((Math.PI / 4) * (1.0 - (double) j / i)));
        }

        for (int k = i; k >= 0; k--) {
            float h = f - g + g * (float) Math.tan((Math.PI / 4) * (1.0 - (double) k / i));
            if (h - (Float) arrayList.getLast() > 1.0E-5F) {
                arrayList.add(h);
            }
        }

        float[] l = new float[arrayList.size()];

        for (int mx = 0; mx < l.length; mx++) {
            l[mx] = (Float) arrayList.get(mx);
        }

        return l;
    }

    private static void round(float[] f, float[] g, float h, float[] i, float[] j, int k, int l) {
        if (h <= 0.001F) {
            System.arraycopy(f, 0, i, 0, 3);
            j[k] = l;
        } else {
            float mx = 0.0F;
            float[] n = new float[3];

            for (int o = 0; o < 3; o++) {
                n[o] = Math.max(-g[o] + h, Math.min(g[o] - h, f[o]));
                j[o] = f[o] - n[o];
                mx += j[o] * j[o];
            }

            mx = (float) Math.sqrt(mx);

            for (int p = 0; p < 3; p++) {
                j[p] /= mx;
                i[p] = n[p] + j[p] * h;
            }
        }
    }

    void sphere(float f, float g, float h, float i, float j, float k, int l) {
        this.surface(
                l,
                Math.max(3, l / 2),
                true,
                false,
                (d, e) -> {
                    double s = d * Math.PI * 2.0;
                    double t = e * Math.PI;
                    return new float[] {
                        (float) (f + Math.sin(s) * Math.sin(t) * i),
                        (float) (g + Math.cos(t) * j),
                        (float) (h + Math.cos(s) * Math.sin(t) * k)
                    };
                });
    }

    void lathe(double[][] d, int i, double e, double f) {
        boolean bl = Math.abs(f - e) >= 359.999;
        ArrayList<double[]> arrayList = new ArrayList<>();
        double g = 0.0;

        for (int j = 1; j < d.length; j++) {
            g += Math.hypot(d[j][0] - d[j - 1][0], d[j][1] - d[j - 1][1]);
        }

        double[] t = new double[] {0.0};

        for (int k = 0; k < d.length; k++) {
            arrayList.add(d[k]);
            boolean bl1 = false;
            if (k > 0 && k + 1 < d.length) {
                double h = d[k][0] - d[k - 1][0];
                double mx = d[k][1] - d[k - 1][1];
                double o = d[k + 1][0] - d[k][0];
                double q = d[k + 1][1] - d[k][1];
                bl1 =
                        (h * o + mx * q) / Math.max(1.0E-9, Math.hypot(h, mx) * Math.hypot(o, q))
                                < 0.72;
            }

            if ((bl1 || k + 1 >= d.length) && arrayList.size() >= 2) {
                double[][] u = arrayList.toArray(new double[0][]);
                double[] l = new double[u.length];

                for (int vx = 1; vx < u.length; vx++) {
                    l[vx] =
                            l[vx - 1]
                                    + Math.hypot(u[vx][0] - u[vx - 1][0], u[vx][1] - u[vx - 1][1]);
                }

                int w = u.length - 1;
                int n = i + 1;
                float[][] x = new float[n * (w + 1)][];
                float[][] p = new float[x.length][];

                for (int y = 0; y <= w; y++) {
                    for (int r = 0; r <= i; r++) {
                        double s = Math.toRadians(e + (f - e) * (bl && r == i ? 0 : r) / i);
                        x[y * n + r] =
                                new float[] {
                                    (float) (Math.sin(s) * u[y][0]),
                                    (float) u[y][1],
                                    (float) (Math.cos(s) * u[y][0])
                                };
                        p[y * n + r] =
                                new float[] {
                                    (float) r / i, (float) ((t[0] + l[y]) / Math.max(1.0E-9, g))
                                };
                    }
                }

                this.grid(x, p, null, i, w, bl, false);
                t[0] += l[w];
                arrayList.clear();
                arrayList.add(d[k]);
            }
        }
    }

    void tube(Vec3[] vec3s, double[] d, int i, boolean bl) {
        int j = vec3s.length;
        int k = i + 1;
        int l = bl ? j + 1 : j;
        Vec3 vec3 = null;
        ArrayList<float[]> arrayList = new ArrayList<>();
        ArrayList<float[]> arrayList1 = new ArrayList<>();

        for (int mx = 0; mx < l; mx++) {
            int n = mx % j;
            Vec3 vec31 = vec3s[bl ? (n + 1) % j : Math.min(j - 1, n + 1)];
            Vec3 vec32 = vec3s[bl ? (n + j - 1) % j : Math.max(0, n - 1)];
            Vec3 vec33 = vec31.subtract(vec32);
            if (vec33.lengthSqr() < 1.0E-12) {
                vec33 = new Vec3(0.0, 1.0, 0.0);
            }

            vec33 = vec33.normalize();
            if (vec3 == null) {
                vec3 =
                        Math.abs(vec33.y) < 0.9
                                ? vec33.cross(new Vec3(0.0, 1.0, 0.0)).normalize()
                                : vec33.cross(new Vec3(1.0, 0.0, 0.0)).normalize();
            }

            vec3 = vec3.subtract(vec33.scale(vec3.dot(vec33)));
            if (vec3.lengthSqr() < 1.0E-9) {
                vec3 = vec33.cross(new Vec3(1.0, 0.3, 0.2));
            }

            vec3 = vec3.normalize();
            Vec3 vec34 = vec33.cross(vec3);

            for (int o = 0; o <= i; o++) {
                double e = (Math.PI * 2) * (o == i ? 0 : o) / i;
                double f = d[n];
                Vec3 vec35 =
                        vec3s[n].add(vec3.scale(Math.cos(e) * f)).add(vec34.scale(Math.sin(e) * f));
                arrayList.add(new float[] {(float) vec35.x, (float) vec35.y, (float) vec35.z});
                arrayList1.add(new float[] {(float) o / i, (float) mx / (l - 1)});
            }
        }

        this.grid(
                arrayList.toArray(new float[0][]),
                arrayList1.toArray(new float[0][]),
                null,
                i,
                l - 1,
                true,
                false);
        if (!bl) {
            for (int r = 0; r < 2; r++) {
                int s = r == 0 ? 0 : l - 1;
                Vec3 vec36 = vec3s[s];
                Vec3 vec37 =
                        r == 0 ? vec3s[0].subtract(vec3s[1]) : vec3s[j - 1].subtract(vec3s[j - 2]);
                if (!(d[s] < 1.0E-4) && !(vec37.lengthSqr() < 1.0E-12)) {
                    Vec3 vec38 = vec37.normalize();
                    int t = Math.max(2, i / 4);
                    float[][] u = new float[k * (t + 1)][];
                    float[][] vx = new float[u.length][];

                    for (int p = 0; p <= t; p++) {
                        for (int w = 0; w <= i; w++) {
                            float[] g = (float[]) arrayList.get(s * k + w);
                            double x = (Math.PI / 2) * p / t;
                            double h = Math.cos(x);
                            double q = Math.sin(x) * d[s];
                            u[p * k + w] =
                                    new float[] {
                                        (float) (vec36.x + (g[0] - vec36.x) * h + vec38.x * q),
                                        (float) (vec36.y + (g[1] - vec36.y) * h + vec38.y * q),
                                        (float) (vec36.z + (g[2] - vec36.z) * h + vec38.z * q)
                                    };
                            vx[p * k + w] = new float[] {(float) w / i, r};
                        }
                    }

                    this.grid(u, vx, null, i, t, true, false);
                }
            }
        }
    }

    void extrude(double[][] d, double e, double f) {
        int i = d.length;
        double g = 0.0;

        for (int j = 0; j < i; j++) {
            double[] h = d[j];
            double[] k = d[(j + 1) % i];
            g += h[0] * k[1] - k[0] * h[1];
        }

        if (Math.abs(g) < 1.0E-9) {
            throw new LuaError("The outline has no area");
        }

        double[][] be = new double[i][];

        for (int bf = 0; bf < i; bf++) {
            be[bf] = g > 0.0 ? d[bf] : d[i - 1 - bf];
        }

        double bg = Math.max(0.0, Math.min(f, e / 2.0));
        double[][] l = be;
        if (bg > 0.0) {
            l = new double[i][];

            for (int mx = 0; mx < i; mx++) {
                double[] n = be[(mx + i - 1) % i];
                double[] o = be[mx];
                double[] p = be[(mx + 1) % i];
                double q = o[0] - n[0];
                double s = o[1] - n[1];
                double u = p[0] - o[0];
                double w = p[1] - o[1];
                double x = Math.max(1.0E-9, Math.hypot(q, s));
                double y = Math.max(1.0E-9, Math.hypot(u, w));
                double ba = -s / x - w / y;
                double bc = q / x + u / y;
                double bd = Math.max(0.35, (ba * ba + bc * bc) / 2.0);
                l[mx] = new double[] {o[0] + ba / bd * bg, o[1] + bc / bd * bg};
            }
        }

        double bh = e / 2.0;
        List<int[]> list = ears(l);
        double bi = 1.0E9;
        double r = 1.0E9;
        double t = -1.0E9;
        double vx = -1.0E9;

        for (double[] bn : be) {
            bi = Math.min(bi, bn[0]);
            t = Math.max(t, bn[0]);
            r = Math.min(r, bn[1]);
            vx = Math.max(vx, bn[1]);
        }

        for (int bx = 1; bx >= -1; bx -= 2) {
            for (int[] bl : (Iterable<int[]>) list) {
                Vec3[] vec3s = new Vec3[3];
                float[] z = new float[6];

                for (int bq = 0; bq < 3; bq++) {
                    double[] bb = l[bl[bx > 0 ? bq : 2 - bq]];
                    vec3s[bq] = new Vec3(bb[0], bb[1], bh * bx);
                    z[bq * 2] = (float) ((bb[0] - bi) / Math.max(1.0E-9, t - bi));
                    z[bq * 2 + 1] = (float) (1.0 - (bb[1] - r) / Math.max(1.0E-9, vx - r));
                }

                this.flat(vec3s[0], vec3s[1], vec3s[2], z);
            }
        }

        double[][][] bj = bg > 0.0 ? new double[][][] {l, be, be, l} : new double[][][] {be, be};
        double[] bk = bg > 0.0 ? new double[] {bh, bh - bg, -bh + bg, -bh} : new double[] {bh, -bh};

        for (int bm = 0; bm + 1 < bj.length; bm++) {
            for (int bo = 0; bo < i; bo++) {
                int bp = (bo + 1) % i;
                Vec3 vec31 = new Vec3(bj[bm][bo][0], bj[bm][bo][1], bk[bm]);
                Vec3 vec32 = new Vec3(bj[bm][bp][0], bj[bm][bp][1], bk[bm]);
                Vec3 vec33 = new Vec3(bj[bm + 1][bp][0], bj[bm + 1][bp][1], bk[bm + 1]);
                Vec3 vec3 = new Vec3(bj[bm + 1][bo][0], bj[bm + 1][bo][1], bk[bm + 1]);
                if (!(Math.abs(bk[bm] - bk[bm + 1]) < 1.0E-9)) {
                    this.flat(vec31, vec3, vec33, null);
                    this.flat(vec31, vec33, vec32, null);
                }
            }
        }
    }

    private static List<int[]> ears(double[][] d) {
        ArrayList<Integer> arrayList = new ArrayList<>();

        for (int i = 0; i < d.length; i++) {
            arrayList.add(i);
        }

        ArrayList<int[]> arrayList1 = new ArrayList<>();
        int j = 0;

        for (int k = 0;
                arrayList.size() > 3 && j <= arrayList.size();
                k %= Math.max(1, arrayList.size())) {
            int l = arrayList.size();
            int mx = (Integer) arrayList.get((k + l - 1) % l);
            int n = (Integer) arrayList.get(k % l);
            int o = (Integer) arrayList.get((k + 1) % l);
            boolean bl = cross(d[mx], d[n], d[o]) > 1.0E-12;

            for (int p = 0; bl && p < l; p++) {
                int q = (Integer) arrayList.get(p);
                if (q != mx
                        && q != n
                        && q != o
                        && cross(d[mx], d[n], d[q]) >= 0.0
                        && cross(d[n], d[o], d[q]) >= 0.0
                        && cross(d[o], d[mx], d[q]) >= 0.0) {
                    bl = false;
                }
            }

            if (bl) {
                arrayList1.add(new int[] {mx, n, o});
                arrayList.remove(k % l);
                j = 0;
            } else {
                k++;
                j++;
            }
        }

        if (arrayList.size() == 3) {
            arrayList1.add(
                    new int[] {
                        (Integer) arrayList.get(0),
                        (Integer) arrayList.get(1),
                        (Integer) arrayList.get(2)
                    });
        }

        return arrayList1;
    }

    private static double cross(double[] d, double[] e, double[] f) {
        return (e[0] - d[0]) * (f[1] - d[1]) - (e[1] - d[1]) * (f[0] - d[0]);
    }

    void append(Model model1) {
        if (model1 == this) {
            throw new LuaError("A model cannot be added to itself");
        }

        Picture picture = this.image;
        float f = this.glow;
        float g = this.metal;
        float h = this.rough;
        int i = this.color;

        for (Model.Group group : model1.groups) {
            this.image = group.image;

            for (int j = group.from; j < group.to; j += 3) {
                float[] k = new float[9];
                float[] l = new float[6];
                float[] mx = new float[9];
                int[] n = new int[3];

                for (int o = 0; o < 3; o++) {
                    int p = (j + o) * 8;
                    int q = model1.m[(j + o) * 2];
                    int r = model1.m[(j + o) * 2 + 1];
                    System.arraycopy(model1.v, p, k, o * 3, 3);
                    System.arraycopy(model1.v, p + 3, l, o * 2, 2);
                    System.arraycopy(model1.v, p + 5, mx, o * 3, 3);
                    n[o] = q >>> 24 << 24 | (q & 0xFF) << 16 | q & 0xFF00 | q >> 16 & 0xFF;
                    this.glow = (r & 0xFF) / 255.0F;
                    this.metal = (r >> 8 & 0xFF) / 255.0F;
                    this.rough = (r >> 16 & 0xFF) / 255.0F;
                }

                this.color = n[0];
                this.tri(k, l, mx, n);
            }
        }

        this.image = picture;
        this.glow = f;
        this.metal = g;
        this.rough = h;
        this.color = i;
    }

    void fit(float f) {
        float g =
                Math.max(
                        this.hi[0] - this.lo[0],
                        Math.max(this.hi[1] - this.lo[1], this.hi[2] - this.lo[2]));
        float h = f / Math.max(1.0E-6F, g);
        float i = (this.lo[0] + this.hi[0]) / 2.0F;
        float j = (this.lo[2] + this.hi[2]) / 2.0F;
        float k = this.lo[1];

        for (int l = 0; l < this.count; l++) {
            this.v[l * 8] = (this.v[l * 8] - i) * h;
            this.v[l * 8 + 1] = (this.v[l * 8 + 1] - k) * h;
            this.v[l * 8 + 2] = (this.v[l * 8 + 2] - j) * h;
        }

        float[] p = (float[]) this.lo.clone();
        float[] mx = (float[]) this.hi.clone();
        float[] n = new float[] {i, k, j};

        for (int o = 0; o < 3; o++) {
            this.lo[o] = (p[o] - n[o]) * h;
            this.hi[o] = (mx[o] - n[o]) * h;
        }

        this.dirty = true;
        this.shadeFor = -1;
    }

    void shadeLater() {
        if (this.shadeFor != this.count && this.count != 0 && this.count <= 200000) {
            this.shadeFor = this.count;
            int i = this.count;
            float[] f = Arrays.copyOf(this.v, i * 8);
            float[] g = (float[]) this.lo.clone();
            float[] h = (float[]) this.hi.clone();
            BitSet bitSet = new BitSet();

            for (Model.Group group : (Iterable<Model.Group>) this.groups) {
                if (group.clear) {
                    bitSet.set(group.from / 3, group.to / 3);
                }
            }

            ScriptManager.io(
                    () -> {
                        byte[] bx = Shade.bake(f, i, g, h, bitSet);
                        ScriptManager.main(
                                () -> {
                                    if (!this.closed && this.shadeFor == i && this.count == i) {
                                        this.shade = bx;
                                        this.dirty = true;
                                    }
                                });
                    });
        }
    }

    @Override
    public String toString() {
        String string = String.valueOf(this.count / 3);
        return "Model(" + string + " triangles)";
    }

    static final class Group {
        final Picture image;
        final boolean clear;
        final int from;
        int to;

        Group(Picture picture, boolean bl, int i) {
            this.image = picture;
            this.clear = bl;
            this.from = i;
            this.to = i;
        }
    }

    interface Surface {
        float[] at(double d, double e);
    }
}
