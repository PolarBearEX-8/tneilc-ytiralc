package dev.clarity.render.car;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;

public final class CarModel {
    public static final String[] STYLES = CarSpecs.NAMES;
    public static final int[][] COLORS = CarSpecs.COLORS;
    public static final int M_PAINT = 0;
    public static final int M_BLACK = 1;
    public static final int M_TIRE = 2;
    public static final int M_RIM = 3;
    public static final int M_LEATHER = 4;
    public static final int M_CALIPER = 5;
    public static final int M_DISC = 6;
    public static final int M_CARBON = 7;
    public static final int M_UNDER = 8;
    public static final int M_CHROME = 9;
    public static final int M_LAMP = 10;
    public static final int M_LED = 11;
    public static final int M_TAIL = 12;
    public static final int M_GRILLE = 13;
    public static final int M_SCREEN = 14;
    public static final int M_SHADOW = 15;
    public static final int M_ALCANTARA = 16;
    public static final int M_STITCH = 17;
    public static final int M_AMBER = 18;
    public static final int M_RIM_DARK = 19;
    public static final int M_GLASS = 20;
    public static final int M_TAIL_LED = 21;
    public static final int M_PLATE = 22;
    public static final int M_TRIM_INT = 23;
    public static final int M_SATIN = 24;
    public static final int M_BEAM = 25;
    public static final int STRIDE = 12;
    public static final int P_STEERING_WHEEL = 20;
    public static final int P_DOOR_L = 30;
    public static final int P_DOOR_R = 31;
    float[] vb = new float[262144];
    int vn = 0;
    int[] ib = new int[262144];
    int in = 0;
    boolean bodyPass;
    static final int K_SILL = 0;
    static final int K_SKIRT = 1;
    static final int K_WAIST = 2;
    static final int K_SHOULDER = 3;
    static final int K_BELT = 4;
    static final int K_TOP = 5;
    static final int K_CENTRE = 6;
    static final int K = 7;
    static final int[] RUN = new int[] {5, 14, 22, 12, 34, 40};
    static final int CORNER = 7;
    static final int LIP = 3;
    CarSpecs.Spec s;
    int rows;
    int cols;
    double[] gz;
    double[][] gx;
    double[][] gy;
    int[][] gseg;
    double[][] gst;
    static final int TOP = 0;
    static final int SIDE = 1;
    static final int FRONT = 2;
    static final int BACK = 3;

    int vert(
            double d,
            double e,
            double f,
            double g,
            double h,
            double i,
            int j,
            int k,
            double l,
            double m) {
        if (j == 0 && !this.bodyPass) {
            l = -1.0;
            m = 1.0;
        }

        if (this.vn + 12 > this.vb.length) {
            this.vb = Arrays.copyOf(this.vb, this.vb.length * 2);
        }

        double n = Math.sqrt(g * g + h * h + i * i);
        if (!(n > 1.0E-9)) {
            g = 0.0;
            h = 1.0;
            i = 0.0;
            n = 1.0;
        }

        this.vb[this.vn] = (float) d;
        this.vb[this.vn + 1] = (float) e;
        this.vb[this.vn + 2] = (float) f;
        this.vb[this.vn + 3] = (float) (g / n);
        this.vb[this.vn + 4] = (float) (h / n);
        this.vb[this.vn + 5] = (float) (i / n);
        this.vb[this.vn + 6] = j;
        this.vb[this.vn + 7] = k;
        this.vb[this.vn + 8] = (float) l;
        this.vb[this.vn + 9] = (float) m;
        this.vb[this.vn + 10] = 1.0F;
        this.vb[this.vn + 11] = 0.0F;
        this.vn += 12;
        return this.vn / 12 - 1;
    }

    int vcount() {
        return this.vn / 12;
    }

    void tri(int i, int j, int k) {
        if (this.in + 3 > this.ib.length) {
            this.ib = Arrays.copyOf(this.ib, this.ib.length * 2);
        }

        this.ib[this.in++] = i;
        this.ib[this.in++] = j;
        this.ib[this.in++] = k;
    }

    void quad(int i, int j, int k, int l) {
        this.tri(i, j, k);
        this.tri(i, k, l);
    }

    static double curve(double[] d, double e) {
        int i = d.length / 2;
        if (i != 1 && !(e <= d[0])) {
            if (e >= d[(i - 1) * 2]) {
                return d[(i - 1) * 2 + 1];
            }

            int j = 0;

            while (j < i - 2 && e > d[(j + 1) * 2]) {
                j++;
            }

            double f = d[j * 2];
            double g = d[j * 2 + 1];
            double h = d[j * 2 + 2];
            double k = d[j * 2 + 3];
            double l = h - f;
            double m = (k - g) / l;
            double n = slope(d, j);
            double o = slope(d, j + 1);
            if (m == 0.0) {
                n = 0.0;
                o = 0.0;
            } else {
                if (n / m < 0.0) {
                    n = 0.0;
                }

                if (o / m < 0.0) {
                    o = 0.0;
                }

                double p = n / m;
                double q = o / m;
                double r = p * p + q * q;
                if (r > 9.0) {
                    double sx = 3.0 / Math.sqrt(r);
                    n = sx * p * m;
                    o = sx * q * m;
                }
            }

            double t = (e - f) / l;
            double u = t * t;
            double v = u * t;
            return (2.0 * v - 3.0 * u + 1.0) * g
                    + (v - 2.0 * u + t) * l * n
                    + (-2.0 * v + 3.0 * u) * k
                    + (v - u) * l * o;
        } else {
            return d[1];
        }
    }

    private static double slope(double[] d, int i) {
        int j = d.length / 2;
        if (i <= 0) {
            return (d[3] - d[1]) / (d[2] - d[0]);
        }

        if (i >= j - 1) {
            return (d[(j - 1) * 2 + 1] - d[(j - 2) * 2 + 1]) / (d[(j - 1) * 2] - d[(j - 2) * 2]);
        }

        double e = (d[i * 2 + 1] - d[i * 2 - 1]) / (d[i * 2] - d[i * 2 - 2]);
        double f = (d[i * 2 + 3] - d[i * 2 + 1]) / (d[i * 2 + 2] - d[i * 2]);
        return e * f <= 0.0 ? 0.0 : (e + f) * 0.5;
    }

    static double smooth(double d, double e, double f) {
        double g = Math.max(0.0, Math.min(1.0, (f - d) / (e - d)));
        return g * g * (3.0 - 2.0 * g);
    }

    static double clamp(double d, double e, double f) {
        return d < e ? e : (d > f ? f : d);
    }

    static double lerp(double d, double e, double f) {
        return d + (e - d) * f;
    }

    static double sdPoly(double[] d, double e, double f) {
        int i = d.length / 2;
        double g = Double.MAX_VALUE;
        boolean bl = false;
        int j = 0;

        for (int k = i - 1; j < i; k = j++) {
            double h = d[j * 2];
            double l = d[j * 2 + 1];
            double m = d[k * 2];
            double n = d[k * 2 + 1];
            double o = h - m;
            double p = l - n;
            double q = e - m;
            double r = f - n;
            double sx = clamp((q * o + r * p) / (o * o + p * p + 1.0E-12), 0.0, 1.0);
            double t = q - o * sx;
            double u = r - p * sx;
            g = Math.min(g, t * t + u * u);
            if (l > f != n > f && e < (m - h) * (f - l) / (n - l + 1.0E-12) + h) {
                bl = !bl;
            }
        }

        return (bl ? -1 : 1) * Math.sqrt(g);
    }

    static double dPolyline(double[] d, double e, double f) {
        double g = Double.MAX_VALUE;

        for (int b = 0; b + 3 < d.length; b += 2) {
            double h = d[b];
            double i = d[b + 1];
            double j = d[b + 2] - h;
            double k = d[b + 3] - i;
            double l = e - h;
            double m = f - i;
            double n = clamp((l * j + m * k) / (j * j + k * k + 1.0E-12), 0.0, 1.0);
            double o = l - j * n;
            double p = m - k * n;
            g = Math.min(g, o * o + p * p);
        }

        return Math.sqrt(g);
    }

    void keys(double d, double[] e, double[] f, double[] g) {
        for (int i = 0; i < 7; i++) {
            e[i] = curve(this.s.kx[i], d);
            g[i] = curve(this.s.kr[i], d);
            f[i] = this.s.ky[i] != null ? curve(this.s.ky[i], d) : 0.0;
        }

        if (this.s.ky[5] == null) {
            f[5] = f[6] - curve(this.s.dyTop, d);
        }

        e[6] = 0.0;
        double n = this.s.archTop(d);
        if (n > f[0]) {
            int j = 0;

            while (j < 6 && f[j + 1] < n) {
                j++;
            }

            if (j < 6) {
                double h = (n - f[j]) / Math.max(1.0E-6, f[j + 1] - f[j]);
                double k = lerp(e[j], e[j + 1], h);
                double l = n;

                for (int m = 0; m <= j; m++) {
                    e[m] = k;
                    f[m] = l;
                    g[m] = 0.0;
                }
            }
        }
    }

    static int sectionCount() {
        int i = 0;

        for (int j : RUN) {
            i += j;
        }

        i += 35;
        return 2 * (3 + i) + 1;
    }

    int section(double d, double[] e, double[] f, int[] i, double[] g) {
        double[] h = new double[7];
        double[] j = new double[7];
        double[] k = new double[7];
        this.keys(d, h, j, k);
        ArrayList<double[]> arrayList = new ArrayList<>();
        double l = this.s.lip;

        for (int m = 0; m < 3; m++) {
            double n = m / 3.0;
            arrayList.add(new double[] {h[0] - l * (1.0 - n), j[0] + 0.004 * (1.0 - n), 20.0, n});
        }

        arrayList.add(new double[] {h[0], j[0], 0.0, 0.0});

        for (int bo = 0; bo < 6; bo++) {
            double bq = h[bo];
            double p = j[bo];
            double r = h[bo + 1];
            double sx = j[bo + 1];
            double t = Math.hypot(r - bq, sx - p);
            double u = bo == 0 ? 0.0 : cornerCut(h, j, k, bo);
            double v = bo + 1 == 6 ? cornerCut(h, j, k, 6) : cornerCut(h, j, k, bo + 1);
            double w = t < 1.0E-9 ? 0.0 : Math.min(0.49, u / t);
            double x = t < 1.0E-9 ? 1.0 : 1.0 - Math.min(0.49, v / t);
            int y = RUN[bo];

            for (int z = 1; z <= y; z++) {
                double ba = w + (x - w) * z / y;
                double bc = lerp(p, sx, ba);
                if (bo == 5) {
                    bc = p + (sx - p) * (1.0 - (1.0 - ba) * (1.0 - ba));
                }

                arrayList.add(new double[] {lerp(bq, r, ba), bc, bo, (double) z / y});
            }

            if (bo + 1 < 6) {
                double bv = h[bo + 1];
                double bb = j[bo + 1];
                double bd = h[bo + 2];
                double be = j[bo + 2];
                double bf = Math.hypot(bd - bv, be - bb);
                double bg = bf < 1.0E-9 ? 0.0 : Math.min(0.49, cornerCut(h, j, k, bo + 1) / bf);
                double bh = lerp(bq, r, x);
                double bi = lerp(p, sx, x);
                double bj = lerp(bv, bd, bg);
                double bk = lerp(bb, be, bg);
                if (bo + 1 == 5) {
                    bk = bb + (be - bb) * (1.0 - (1.0 - bg) * (1.0 - bg));
                }

                for (int bl = 1; bl <= 7; bl++) {
                    double bm = bl / 8.0;
                    double bn = 1.0 - bm;
                    arrayList.add(
                            new double[] {
                                bn * bn * bh + 2.0 * bn * bm * bv + bm * bm * bj,
                                bn * bn * bi + 2.0 * bn * bm * bb + bm * bm * bk,
                                10 + bo + 1,
                                bm
                            });
                }
            }
        }

        int bp = arrayList.size();
        int br = 0;

        for (int o = 0; o < bp - 1; br++) {
            double[] bt = (double[]) arrayList.get(o);
            e[br] = bt[0];
            f[br] = bt[1];
            i[br] = (int) bt[2];
            g[br] = bt[3];
            o++;
        }

        double[] bs = (double[]) arrayList.get(bp - 1);
        e[br] = 0.0;
        f[br] = bs[1];
        i[br] = 30;
        g[br] = 0.0;
        br++;

        for (int bu = bp - 2; bu >= 0; br++) {
            double[] q = (double[]) arrayList.get(bu);
            e[br] = -q[0];
            f[br] = q[1];
            i[br] = (int) q[2];
            g[br] = q[3];
            bu--;
        }

        return br;
    }

    private static double cornerCut(double[] d, double[] e, double[] f, int i) {
        if (i <= 0) {
            return 0.0;
        }

        double g = f[i];
        if (i == 6) {
            return 0.0;
        }

        double h = Math.hypot(d[i] - d[i - 1], e[i] - e[i - 1]);
        double j = Math.hypot(d[i + 1] - d[i], e[i + 1] - e[i]);
        return Math.min(g, 0.45 * Math.min(h, j));
    }

    void body() {
        double d = this.s.zRear;
        double e = this.s.zFront;
        this.rows = this.s.rows;
        this.cols = sectionCount();
        this.gz = new double[this.rows + 1];
        this.gx = new double[this.rows + 1][this.cols];
        this.gy = new double[this.rows + 1][this.cols];
        this.gseg = new int[this.rows + 1][this.cols];
        this.gst = new double[this.rows + 1][this.cols];
        short sx = 6000;
        double[] f = new double[sx + 1];
        double g = Math.max(this.s.archTop(d), curve(this.s.ky[0], d));

        for (int i = 1; i <= sx; i++) {
            double h = d + (e - d) * i / sx;
            double k = (e - d) / sx;
            double m = Math.max(this.s.archTop(h), curve(this.s.ky[0], h));
            f[i] = f[i - 1] + Math.sqrt(k * k + (m - g) * (m - g) * 1.5);
            g = m;
        }

        int bg = 0;

        for (int bh = 0; bh <= this.rows; bh++) {
            double j = f[sx] * bh / this.rows;

            while (bg < sx && f[bg + 1] < j) {
                bg++;
            }

            double l = bg >= sx ? 0.0 : (j - f[bg]) / Math.max(1.0E-12, f[bg + 1] - f[bg]);
            this.gz[bh] = d + (e - d) * (bg + Math.min(1.0, l)) / sx;
            if (bh == this.rows) {
                this.gz[bh] = e;
            }

            int n =
                    this.section(
                            this.gz[bh], this.gx[bh], this.gy[bh], this.gseg[bh], this.gst[bh]);
            if (n != this.cols) {
                String string1 = String.valueOf(this.cols);
                String string = String.valueOf(n);
                throw new IllegalStateException("section size " + string + " != " + string1);
            }
        }

        for (int bi = 0; bi <= this.rows; bi++) {
            for (int bk = 0; bk < this.cols; bk++) {
                double[] bn =
                        this.s.displace(
                                this.gz[bi], this.gx[bi][bk], this.gy[bi][bk], this.gseg[bi][bk]);
                if (bn != null) {
                    this.gx[bi][bk] = this.gx[bi][bk] + bn[0];
                    this.gy[bi][bk] = this.gy[bi][bk] + bn[1];
                }
            }
        }

        int bj = this.vcount();
        this.bodyPass = true;

        for (int bl = 0; bl <= this.rows; bl++) {
            for (int bo = 0; bo < this.cols; bo++) {
                int bq = Math.min(this.cols - 1, bo + 1);
                int bs = Math.max(0, bo - 1);
                int bu = Math.min(this.rows, bl + 1);
                int o = Math.max(0, bl - 1);
                double p = this.gx[bl][bq] - this.gx[bl][bs];
                double q = this.gy[bl][bq] - this.gy[bl][bs];
                double r = 0.0;
                if (p * p + q * q < 1.0E-10) {
                    p = this.gx[bu][bq] - this.gx[bu][bs];
                    q = this.gy[bu][bq] - this.gy[bu][bs];
                }

                double u = this.gx[bu][bo] - this.gx[o][bo];
                double w = this.gy[bu][bo] - this.gy[o][bo];
                double y = this.gz[bu] - this.gz[o];
                double z = q * y - r * w;
                double ba = r * u - p * y;
                double bb = p * w - q * u;
                int bc = this.gseg[bl][bo];
                int bd = bc == 20 ? 8 : 0;
                double be = this.s.glassDist(this.gz[bl], this.gx[bl][bo], this.gy[bl][bo], bc);
                double bf = this.s.panelDist(this.gz[bl], this.gx[bl][bo], this.gy[bl][bo], bc);
                this.vert(this.gx[bl][bo], this.gy[bl][bo], this.gz[bl], z, ba, bb, bd, 0, be, bf);
            }
        }

        this.bodyPass = false;
        int[] bm = new int[(this.rows + 1) * this.cols];
        Arrays.fill(bm, -1);

        for (int bp = 0; bp < this.rows; bp++) {
            for (int br = 0; br < this.cols - 1; br++) {
                int bt = bj + bp * this.cols + br;
                double bv = (this.gz[bp] + this.gz[bp + 1]) * 0.5;
                double bw =
                        (this.gx[bp][br]
                                        + this.gx[bp][br + 1]
                                        + this.gx[bp + 1][br]
                                        + this.gx[bp + 1][br + 1])
                                * 0.25;
                double bx =
                        (this.gy[bp][br]
                                        + this.gy[bp][br + 1]
                                        + this.gy[bp + 1][br]
                                        + this.gy[bp + 1][br + 1])
                                * 0.25;
                int by = this.s.door(bv, bw, bx, this.gseg[bp][br]);
                if (by == 0) {
                    this.quad(bt, bt + 1, bt + this.cols + 1, bt + this.cols);
                } else {
                    int t = by < 0 ? 30 : 31;
                    int[] bz =
                            new int[] {
                                bp * this.cols + br,
                                bp * this.cols + br + 1,
                                (bp + 1) * this.cols + br + 1,
                                (bp + 1) * this.cols + br
                            };
                    int[] v = new int[4];

                    for (int ca = 0; ca < 4; ca++) {
                        if (bm[bz[ca]] < 0) {
                            int x = (bj + bz[ca]) * 12;
                            bm[bz[ca]] = this.vcount();
                            this.bodyPass = true;
                            this.vert(
                                    this.vb[x],
                                    this.vb[x + 1],
                                    this.vb[x + 2],
                                    this.vb[x + 3],
                                    this.vb[x + 4],
                                    this.vb[x + 5],
                                    (int) this.vb[x + 6],
                                    t,
                                    this.vb[x + 8],
                                    this.vb[x + 9]);
                            this.bodyPass = false;
                        }

                        v[ca] = bm[bz[ca]];
                    }

                    this.quad(v[0], v[1], v[2], v[3]);
                }
            }
        }

        this.cap(0, -1);
        this.cap(this.rows, 1);
    }

    void cap(int i, int j) {
        double d = 0.0;
        double e = 0.0;

        for (int k = 0; k < this.cols; k++) {
            d += this.gx[i][k];
            e += this.gy[i][k];
        }

        d /= this.cols;
        e /= this.cols;
        int n = this.vert(d, e, this.gz[i], 0.0, 0.0, j, 0, 0, -1.0, 1.0);
        int l = this.vcount();

        for (int m = 0; m < this.cols; m++) {
            this.vert(this.gx[i][m], this.gy[i][m], this.gz[i], 0.0, 0.0, j, 0, 0, -1.0, 1.0);
        }

        for (int o = 0; o < this.cols - 1; o++) {
            if (j > 0) {
                this.tri(n, l + o, l + o + 1);
            } else {
                this.tri(n, l + o + 1, l + o);
            }
        }

        if (j > 0) {
            this.tri(n, l + this.cols - 1, l);
        } else {
            this.tri(n, l, l + this.cols - 1);
        }
    }

    double[] topAt(double d, double e) {
        int i = this.rowAt(e);
        double f = this.rowF(i, e);
        int j = this.cols / 2;
        int k = d >= 0.0 ? -1 : 1;
        double g = d >= 0.0 ? d : -d;

        for (int l = j; l + k >= 0 && l + k < this.cols; l += k) {
            double h = lerp(this.gx[i][l], this.gx[i + 1][l], f);
            double m = lerp(this.gx[i][l + k], this.gx[i + 1][l + k], f);
            double n = lerp(this.gy[i][l], this.gy[i + 1][l], f);
            double o = lerp(this.gy[i][l + k], this.gy[i + 1][l + k], f);
            double p = Math.abs(h);
            double q = Math.abs(m);
            if ((p - g) * (q - g) <= 0.0 && Math.abs(q - p) > 1.0E-9) {
                double r = (g - p) / (q - p);
                double sx = lerp(n, o, r);
                double[] t = this.normalAt(i, f, l, k, r);
                return new double[] {d, sx, e, t[0], t[1], t[2]};
            }
        }

        return null;
    }

    double[] sideAt(double d, double e, int i) {
        int j = this.rowAt(d);
        double f = this.rowF(j, d);
        double g = -1.0;
        double[] h = null;
        int k = i > 0 ? 0 : this.cols / 2;
        int l = i > 0 ? this.cols / 2 : this.cols - 1;

        for (int m = k; m < l; m++) {
            double n = lerp(this.gy[j][m], this.gy[j + 1][m], f);
            double o = lerp(this.gy[j][m + 1], this.gy[j + 1][m + 1], f);
            if ((n - e) * (o - e) <= 0.0 && Math.abs(o - n) > 1.0E-9) {
                double p = (e - n) / (o - n);
                double q =
                        lerp(
                                lerp(this.gx[j][m], this.gx[j + 1][m], f),
                                lerp(this.gx[j][m + 1], this.gx[j + 1][m + 1], f),
                                p);
                if (Math.abs(q) > g) {
                    g = Math.abs(q);
                    double[] r = this.normalAt(j, f, m, 1, p);
                    h = new double[] {q, e, d, r[0], r[1], r[2]};
                }
            }
        }

        return h;
    }

    private int rowAt(double d) {
        int i = 0;
        int j = this.rows - 1;

        while (i < j) {
            int k = i + j + 1 >>> 1;
            if (this.gz[k] <= d) {
                i = k;
            } else {
                j = k - 1;
            }
        }

        while (i > 0 && this.gz[i + 1] - this.gz[i] < 1.0E-9) {
            i--;
        }

        return i;
    }

    private double rowF(int i, double d) {
        double e = this.gz[i + 1] - this.gz[i];
        return e < 1.0E-9 ? 0.0 : clamp((d - this.gz[i]) / e, 0.0, 1.0);
    }

    private double[] normalAt(int i, double q, int j, int k, double r) {
        int l = j + k;
        double d = (this.gx[i][l] - this.gx[i][j]) * k;
        double e = (this.gy[i][l] - this.gy[i][j]) * k;
        double f = this.gx[i + 1][j] - this.gx[i][j];
        double g = this.gy[i + 1][j] - this.gy[i][j];
        double h = this.gz[i + 1] - this.gz[i];
        double m = e * h;
        double n = -d * h;
        double o = d * g - e * f;
        double p = Math.sqrt(m * m + n * n + o * o);
        return !(p > 1.0E-12) ? new double[] {0.0, 1.0, 0.0} : new double[] {m / p, n / p, o / p};
    }

    void patch(int i, double[] d, double e, int j, boolean bl, double f) {
        double g = 1.0E9;
        double h = -1.0E9;
        double k = 1.0E9;
        double l = -1.0E9;

        for (int b = 0; b < d.length; b += 2) {
            g = Math.min(g, d[b]);
            h = Math.max(h, d[b]);
            k = Math.min(k, d[b + 1]);
            l = Math.max(l, d[b + 1]);
        }

        int bb = Math.max(2, (int) Math.ceil((h - g) / f));
        int m = Math.max(2, (int) Math.ceil((l - k) / f));

        for (int n = 0; n < (bl ? 2 : 1); n++) {
            int o = n == 0 ? 1 : -1;
            int[][] p = new int[bb + 1][m + 1];

            for (int q = 0; q <= bb; q++) {
                for (int r = 0; r <= m; r++) {
                    double sx = g + (h - g) * q / bb;
                    double u = k + (l - k) * r / m;
                    double w = sdPoly(d, sx, u);
                    p[q][r] = -1;
                    if (!(w > f * 0.75)) {
                        if (w > 0.0) {
                            double x = 1.0E-4;
                            double z = (sdPoly(d, sx + x, u) - w) / x;
                            double ba = (sdPoly(d, sx, u + x) - w) / x;
                            sx -= z * w;
                            u -= ba * w;
                            w = 0.0;
                        }

                        double[] bg = this.project(i, sx, u, o);
                        if (bg != null) {
                            int y = i == 1 ? this.s.door(bg[2], bg[0], bg[1], 2) : 0;
                            p[q][r] =
                                    this.vert(
                                            bg[0] + bg[3] * e,
                                            bg[1] + bg[4] * e,
                                            bg[2] + bg[5] * e,
                                            bg[3],
                                            bg[4],
                                            bg[5],
                                            j,
                                            y == 0 ? 0 : (y < 0 ? 30 : 31),
                                            -w,
                                            sx);
                        }
                    }
                }
            }

            for (int bc = 0; bc < bb; bc++) {
                for (int bd = 0; bd < m; bd++) {
                    int be = p[bc][bd];
                    int t = p[bc + 1][bd];
                    int bf = p[bc + 1][bd + 1];
                    int v = p[bc][bd + 1];
                    boolean bl1 = i == 0 == o > 0;
                    if (i == 1) {
                        bl1 = o < 0;
                    }

                    if (i == 2) {
                        bl1 = o < 0;
                    }

                    if (i == 3) {
                        bl1 = o > 0;
                    }

                    if (be >= 0 && t >= 0 && bf >= 0 && v >= 0) {
                        if (bl1) {
                            this.quad(be, v, bf, t);
                        } else {
                            this.quad(be, t, bf, v);
                        }
                    } else if (be >= 0 && t >= 0 && bf >= 0) {
                        if (bl1) {
                            this.tri(be, bf, t);
                        } else {
                            this.tri(be, t, bf);
                        }
                    } else if (be >= 0 && bf >= 0 && v >= 0) {
                        if (bl1) {
                            this.tri(be, v, bf);
                        } else {
                            this.tri(be, bf, v);
                        }
                    } else if (be >= 0 && t >= 0 && v >= 0) {
                        if (bl1) {
                            this.tri(be, v, t);
                        } else {
                            this.tri(be, t, v);
                        }
                    } else if (t >= 0 && bf >= 0 && v >= 0) {
                        if (bl1) {
                            this.tri(t, v, bf);
                        } else {
                            this.tri(t, bf, v);
                        }
                    }
                }
            }
        }
    }

    double[] project(int i, double d, double e, int j) {
        switch (i) {
            case 0:
                return this.topAt(d * j, e);
            case 1:
                return this.sideAt(d, e, j);
            case 2:
            case 3:
                int k = i == 2 ? this.rows : 0;
                double f = this.gz[k];
                return new double[] {d * j, e, f, 0.0, 0.0, i == 2 ? 1.0 : -1.0};
            default:
                return null;
        }
    }

    void box(
            double d,
            double e,
            double f,
            double g,
            double h,
            double i,
            double j,
            double k,
            double l,
            int m,
            int n) {
        double[][] o =
                new double[][] {
                    {1.0, 0.0, 0.0},
                    {-1.0, 0.0, 0.0},
                    {0.0, 1.0, 0.0},
                    {0.0, -1.0, 0.0},
                    {0.0, 0.0, 1.0},
                    {0.0, 0.0, -1.0}
                };

        for (double[] p : o) {
            double[] q = p[0] != 0.0 ? new double[] {0.0, 1.0, 0.0} : new double[] {1.0, 0.0, 0.0};
            double[] r =
                    new double[] {
                        p[1] * q[2] - p[2] * q[1],
                        p[2] * q[0] - p[0] * q[2],
                        p[0] * q[1] - p[1] * q[0]
                    };
            int sx = this.vcount();

            for (int t = 0; t < 4; t++) {
                double u = t != 0 && t != 3 ? 1.0 : -1.0;
                double v = t < 2 ? -1.0 : 1.0;
                double w = (p[0] + q[0] * u + r[0] * v) * g;
                double x = (p[1] + q[1] * u + r[1] * v) * h;
                double y = (p[2] + q[2] * u + r[2] * v) * i;
                double[] z = rot(w, x, y, j, k, l);
                double[] ba = rot(p[0], p[1], p[2], j, k, l);
                this.vert(d + z[0], e + z[1], f + z[2], ba[0], ba[1], ba[2], m, n, u, v);
            }

            this.quad(sx, sx + 1, sx + 2, sx + 3);
        }
    }

    static double[] rot(double d, double e, double f, double g, double h, double i) {
        double j = Math.cos(g);
        double k = Math.sin(g);
        double l = e * j - f * k;
        double m = e * k + f * j;
        j = Math.cos(h);
        k = Math.sin(h);
        double n = d * j + m * k;
        double o = -d * k + m * j;
        j = Math.cos(i);
        k = Math.sin(i);
        double p = n * j - l * k;
        double q = n * k + l * j;
        return new double[] {p, q, o};
    }

    void revolve(
            double d,
            double e,
            double f,
            int i,
            double g,
            double[][] h,
            int j,
            int k,
            int l,
            double m,
            double n) {
        int o = h.length;
        int p = this.vcount();

        for (int q = 0; q <= j; q++) {
            double r = m + (n - m) * q / j;
            double t = Math.cos(r);
            double v = Math.sin(r);

            for (int w = 0; w < o; w++) {
                double x = h[w][0];
                double y = h[w][1];
                double[] z = h[Math.max(0, w - 1)];
                double[] ba = h[Math.min(o - 1, w + 1)];
                double bb = ba[0] - z[0];
                double bc = ba[1] - z[1];
                double bd = -bc;
                double be = bb;
                double bf = (double) q / j;
                double bg = h.length > 1 ? (double) w / (o - 1) : 0.0;
                if (i == 0) {
                    this.vert(
                            d + g * x, e + v * y, f + t * y, g * bd, v * be, t * be, k, l, bf, bg);
                } else {
                    this.vert(
                            d + t * y, e + v * y, f + g * x, t * be, v * be, g * bd, k, l, bf, bg);
                }
            }
        }

        boolean bl = i == 0 == g < 0.0;

        for (int bh = 0; bh < j; bh++) {
            for (int sx = 0; sx < o - 1; sx++) {
                int bi = p + bh * o + sx;
                int u = p + (bh + 1) * o + sx;
                if (bl) {
                    this.quad(bi, bi + 1, u + 1, u);
                } else {
                    this.quad(bi, u, u + 1, bi + 1);
                }
            }
        }
    }

    void flat(double[] d, double[] e, double[] f, double[] g, int i, int j) {
        double[] h =
                new double[] {
                    e[1] * f[2] - e[2] * f[1], e[2] * f[0] - e[0] * f[2], e[0] * f[1] - e[1] * f[0]
                };
        double k = 0.0;
        double l = 0.0;
        int m = g.length / 2;

        for (int n = 0; n < m; n++) {
            k += g[n * 2];
            l += g[n * 2 + 1];
        }

        k /= m;
        l /= m;
        int sx =
                this.vert(
                        d[0] + e[0] * k + f[0] * l,
                        d[1] + e[1] * k + f[1] * l,
                        d[2] + e[2] * k + f[2] * l,
                        h[0],
                        h[1],
                        h[2],
                        i,
                        j,
                        k,
                        l);
        int o = this.vcount();

        for (int p = 0; p < m; p++) {
            double q = g[p * 2];
            double r = g[p * 2 + 1];
            this.vert(
                    d[0] + e[0] * q + f[0] * r,
                    d[1] + e[1] * q + f[1] * r,
                    d[2] + e[2] * q + f[2] * r,
                    h[0],
                    h[1],
                    h[2],
                    i,
                    j,
                    q,
                    r);
        }

        for (int t = 0; t < m; t++) {
            this.tri(sx, o + t, o + (t + 1) % m);
        }
    }

    void slab(double[] d, double[] e, double[] f, double[] g, double h, int i, int j) {
        double[] k =
                new double[] {
                    e[1] * f[2] - e[2] * f[1], e[2] * f[0] - e[0] * f[2], e[0] * f[1] - e[1] * f[0]
                };
        double l = Math.sqrt(k[0] * k[0] + k[1] * k[1] + k[2] * k[2]);
        double[] m = new double[] {k[0] / l * h, k[1] / l * h, k[2] / l * h};
        double[] n = new double[] {d[0] + m[0], d[1] + m[1], d[2] + m[2]};
        this.flat(n, e, f, g, i, j);
        double[] o = new double[g.length];

        for (int b = 0; b < g.length; b += 2) {
            o[b] = g[b + 1];
            o[b + 1] = g[b];
        }

        this.flat(d, f, e, o, i, j);
        int bh = g.length / 2;

        for (int p = 0; p < bh; p++) {
            int q = (p + 1) % bh;
            double r = g[p * 2];
            double sx = g[p * 2 + 1];
            double t = g[q * 2];
            double u = g[q * 2 + 1];
            double[] v =
                    new double[] {
                        d[0] + e[0] * r + f[0] * sx,
                        d[1] + e[1] * r + f[1] * sx,
                        d[2] + e[2] * r + f[2] * sx
                    };
            double[] w =
                    new double[] {
                        d[0] + e[0] * t + f[0] * u,
                        d[1] + e[1] * t + f[1] * u,
                        d[2] + e[2] * t + f[2] * u
                    };
            double x = w[0] - v[0];
            double y = w[1] - v[1];
            double z = w[2] - v[2];
            double ba = y * m[2] - z * m[1];
            double bb = z * m[0] - x * m[2];
            double bc = x * m[1] - y * m[0];
            int bd = this.vert(v[0], v[1], v[2], ba, bb, bc, i, j, 0.0, 0.0);
            int be = this.vert(w[0], w[1], w[2], ba, bb, bc, i, j, 0.0, 0.0);
            int bf = this.vert(w[0] + m[0], w[1] + m[1], w[2] + m[2], ba, bb, bc, i, j, 0.0, 0.0);
            int bg = this.vert(v[0] + m[0], v[1] + m[1], v[2] + m[2], ba, bb, bc, i, j, 0.0, 0.0);
            this.quad(bd, be, bf, bg);
        }
    }

    void tube(double[] d, double e, int i, int j, int k) {
        int l = d.length / 3;
        int m = this.vcount();

        for (int n = 0; n < l; n++) {
            int o = Math.max(0, n - 1);
            int p = Math.min(l - 1, n + 1);
            double f = d[p * 3] - d[o * 3];
            double g = d[p * 3 + 1] - d[o * 3 + 1];
            double h = d[p * 3 + 2] - d[o * 3 + 2];
            double q = Math.sqrt(f * f + g * g + h * h);
            f /= q;
            g /= q;
            h /= q;
            double[] r =
                    Math.abs(g) < 0.9 ? new double[] {0.0, 1.0, 0.0} : new double[] {1.0, 0.0, 0.0};
            double sx = g * r[2] - h * r[1];
            double t = h * r[0] - f * r[2];
            double u = f * r[1] - g * r[0];
            double v = Math.sqrt(sx * sx + t * t + u * u);
            sx /= v;
            t /= v;
            u /= v;
            double w = g * u - h * t;
            double x = h * sx - f * u;
            double y = f * t - g * sx;

            for (int z = 0; z <= i; z++) {
                double ba = z * Math.PI * 2.0 / i;
                double bb = Math.cos(ba);
                double bc = Math.sin(ba);
                double bd = sx * bb + w * bc;
                double be = t * bb + x * bc;
                double bf = u * bb + y * bc;
                this.vert(
                        d[n * 3] + bd * e,
                        d[n * 3 + 1] + be * e,
                        d[n * 3 + 2] + bf * e,
                        bd,
                        be,
                        bf,
                        j,
                        k,
                        (double) z / i,
                        (double) n / (l - 1));
            }
        }

        for (int bg = 0; bg < l - 1; bg++) {
            for (int bh = 0; bh < i; bh++) {
                int bi = m + bg * (i + 1) + bh;
                int bj = bi + i + 1;
                this.quad(bi, bj, bj + 1, bi + 1);
            }
        }
    }

    public static CarModel.Mesh build(int i) {
        CarModel carModel = new CarModel();
        carModel.s = CarSpecs.spec(i);
        carModel.body();
        CarParts.all(carModel);
        CarInterior.build(carModel);
        CarAO.bake(carModel);
        return new CarModel.Mesh(
                Arrays.copyOf(carModel.vb, carModel.vn), Arrays.copyOf(carModel.ib, carModel.in));
    }

    public static float[] layout(int i) {
        CarSpecs.Spec spec = CarSpecs.spec(i);
        return new float[] {
            (float) spec.seatX,
            (float) spec.seatZ,
            (float) spec.seatH,
            (float) spec.wheelR[1],
            (float) spec.wheelX,
            (float) spec.wheelY,
            (float) spec.wheelZ,
            (float) spec.wheelPitch,
            0.0F,
            0.0F,
            0.0F,
            (float) (spec.zFront - spec.zRear) / 2.0F,
            (float) spec.recline,
            (float) spec.hinge[0],
            (float) spec.hinge[1],
            (float) spec.hinge[2],
            (float) spec.hingeAxis[0],
            (float) spec.hingeAxis[1],
            (float) spec.hingeAxis[2],
            (float) spec.doorMax,
            (float) spec.hoodSeat()[0],
            (float) spec.hoodSeat()[1],
            (float) spec.hoodSeat()[2],
            (float) spec.zFront
        };
    }

    public static float[] footprint(int i) {
        CarSpecs.Spec spec = CarSpecs.spec(i);
        double d = 0.0;

        for (int b = 0; b < spec.kx[2].length; b += 2) {
            d = Math.max(d, spec.kx[2][b + 1]);
        }

        return new float[] {
            (float) d, (float) spec.zRear, (float) spec.zFront, (float) curve(spec.ky[0], 0.0)
        };
    }

    public static float[] wheelCentres(int i) {
        CarSpecs.Spec spec = CarSpecs.spec(i);
        return new float[] {
            (float) (-spec.trackF),
            (float) spec.wheelR[0],
            (float) spec.axleF,
            (float) spec.trackF,
            (float) spec.wheelR[0],
            (float) spec.axleF,
            (float) (-spec.trackR),
            (float) spec.wheelR[1],
            (float) spec.axleR,
            (float) spec.trackR,
            (float) spec.wheelR[1],
            (float) spec.axleR
        };
    }

    public static final class Mesh {
        public final float[] v;
        public final int[] idx;

        Mesh(float[] f, int[] i) {
            this.v = f;
            this.idx = i;
        }

        public int vertexCount() {
            return this.v.length / 12;
        }
    }
}
