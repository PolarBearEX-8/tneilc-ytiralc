package dev.clarity.audio.spatial;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Random;

public final class AcousticProbe {
    public static final double MAX_DIST = 48.0;
    private final int n;
    private final double[] base;
    private final double[] dir;
    private final float[] dist;
    private final float[] cosv;
    private final float[] foliage;
    private final byte[] mat;
    private int next = 0;
    private final Random rnd;
    private final Dda dda = new Dda();
    static final double PERSON_SABINS = 2.0;
    static final double AIR_M_MID = 0.001;
    static final double AIR_M_HF = 0.006;

    public AcousticProbe(int i, long l) {
        this.n = Math.max(8, i);
        this.base = new double[this.n * 3];
        this.dir = new double[this.n * 3];
        this.dist = new float[this.n];
        this.cosv = new float[this.n];
        this.foliage = new float[this.n];
        this.mat = new byte[this.n];
        this.rnd = new Random(l);
        double d = Math.PI * (3.0 - Math.sqrt(5.0));

        for (int j = 0; j < this.n; j++) {
            double e = 1.0 - (j + 0.5) * 2.0 / this.n;
            double f = Math.sqrt(Math.max(0.0, 1.0 - e * e));
            double g = d * j;
            this.base[j * 3] = Math.cos(g) * f;
            this.base[j * 3 + 1] = e;
            this.base[j * 3 + 2] = Math.sin(g) * f;
        }

        this.rotate();
    }

    public int rays() {
        return this.n;
    }

    private void rotate() {
        double d = this.rnd.nextDouble();
        double e = this.rnd.nextDouble() * Math.PI * 2.0;
        double f = this.rnd.nextDouble() * Math.PI * 2.0;
        double g = Math.sqrt(1.0 - d);
        double h = Math.sqrt(d);
        double i = g * Math.sin(e);
        double j = g * Math.cos(e);
        double k = h * Math.sin(f);
        double l = h * Math.cos(f);
        double m = i * i;
        double nx = j * j;
        double o = k * k;
        double p = i * j;
        double q = i * k;
        double r = j * k;
        double s = l * i;
        double t = l * j;
        double u = l * k;
        double v = 1.0 - 2.0 * (nx + o);
        double w = 2.0 * (p - u);
        double x = 2.0 * (q + t);
        double y = 2.0 * (p + u);
        double z = 1.0 - 2.0 * (m + o);
        double ba = 2.0 * (r - s);
        double bb = 2.0 * (q - t);
        double bc = 2.0 * (r + s);
        double bd = 1.0 - 2.0 * (m + nx);

        for (int be = 0; be < this.n; be++) {
            double bf = this.base[be * 3];
            double bg = this.base[be * 3 + 1];
            double bh = this.base[be * 3 + 2];
            this.dir[be * 3] = v * bf + w * bg + x * bh;
            this.dir[be * 3 + 1] = y * bf + z * bg + ba * bh;
            this.dir[be * 3 + 2] = bb * bf + bc * bg + bd * bh;
        }
    }

    public boolean step(Voxels voxels, double d, double e, double f, boolean bl, int i) {
        for (int j = 0; j < i; j++) {
            this.cast(voxels, this.next, d, e, f, bl);
            if (++this.next >= this.n) {
                this.next = 0;
                return true;
            }
        }

        return false;
    }

    public void sweep(Voxels voxels, double d, double e, double f, boolean bl) {
        for (int i = 0; i < this.n; i++) {
            this.cast(voxels, i, d, e, f, bl);
        }

        this.next = 0;
    }

    public void reshuffle() {
        this.rotate();
    }

    private void cast(Voxels voxels, int i, double d, double e, double f, boolean bl) {
        double g = this.dir[i * 3];
        double h = this.dir[i * 3 + 1];
        double j = this.dir[i * 3 + 2];
        this.dda.init(d, e, f, g, h, j, 48.0);
        double k = 1.0;
        boolean bl1 = true;
        this.dist[i] = -1.0F;
        this.mat[i] = 0;
        this.foliage[i] = 0.0F;
        this.cosv[i] = 1.0F;

        while (true) {
            int l;
            int m;
            boolean bl2;
            while (true) {
                if (!this.dda.next()) {
                    this.foliage[i] = (float) (1.0 - k);
                    return;
                }

                l = voxels.cell(this.dda.x, this.dda.y, this.dda.z);
                m = Mat.mat(l);
                bl2 = bl1;
                bl1 = false;
                if (bl) {
                    if (m != 15) {
                        if (m == 0) {
                            this.hit(
                                    i,
                                    bl2 ? 0.3 : this.dda.t0,
                                    15,
                                    bl2 ? -1 : this.dda.axis,
                                    g,
                                    h,
                                    j,
                                    k);
                            return;
                        }
                        break;
                    }
                } else {
                    if (m == 0) {
                        continue;
                    }
                    break;
                }
            }

            if (!bl2 || m == 15) {
                float nx = Mat.fill(l);
                float o = Mat.PASS[m];
                if (!(o > 0.0F)) {
                    if (Mat.THIN[m] || !(nx < 0.45F)) {
                        this.hit(i, Math.max(0.3, this.dda.t0), m, this.dda.axis, g, h, j, k);
                        return;
                    }

                    k *= 1.0F - nx;
                    if (k < 0.3) {
                        this.hit(i, this.dda.t0, m, this.dda.axis, g, h, j, k);
                        return;
                    }
                } else {
                    k *= o;
                    if (k < 0.3) {
                        this.hit(i, this.dda.t0, m, this.dda.axis, g, h, j, k);
                        return;
                    }
                }
            }
        }
    }

    private void hit(int i, double d, int j, int k, double e, double f, double g, double h) {
        this.dist[i] = (float) Math.max(0.3, d);
        this.mat[i] = (byte) j;
        this.cosv[i] = k < 0 ? 1.0F : (float) Math.abs(k == 0 ? e : (k == 1 ? f : g));
        this.foliage[i] = (float) (1.0 - h);
    }

    public AcousticProbe.Stats stats() {
        AcousticProbe.Stats stats = new AcousticProbe.Stats();
        this.fill(stats);
        return stats;
    }

    public void fill(AcousticProbe.Stats stats) {
        double d = (Math.PI * 4) / this.n;
        int i = 0;
        double e = 0.0;

        for (int j = 0; j < this.n; j++) {
            if (this.dist[j] >= 0.0F) {
                i++;
                e += this.dist[j];
            }
        }

        double bl = i > 0 ? e / i : 48.0;
        double f = Math.max(2.0, Math.min(48.0, bl));
        double g = 0.0;
        double h = 0.0;
        double k = 0.0;
        double l = 0.0;
        double m = 0.0;
        double nx = 0.0;
        double o = 0.0;
        double p = 0.0;
        double q = 0.0;
        double r = 0.0;
        int s = 0;
        int t = 0;
        Arrays.fill(stats.share, 0.0);
        double u = 0.0;
        double v = 0.0;
        double w = 0.0;
        double x = 0.0;
        double y = 0.0;
        double z = 0.0;
        float[] ba = new float[i];
        int bb = 0;

        for (int bc = 0; bc < this.n; bc++) {
            double bd = this.dir[bc * 3];
            double be = this.dir[bc * 3 + 1];
            double bf = this.dir[bc * 3 + 2];
            double bg = this.dist[bc];
            q += this.foliage[bc];
            if (be > 0.3) {
                s++;
                if (bg < 0.0) {
                    t++;
                }
            }

            double bh;
            if (bg < 0.0) {
                g += d / 3.0 * f * f * f;
                m += d * f * f;
                bh = 48.0;
            } else {
                byte b = this.mat[bc];
                double bi = d * bg * bg / Math.max(0.25, this.cosv[bc]);
                g += d / 3.0 * bg * bg * bg;
                h += bi;
                k += bi * Mat.ALPHA_MID[b];
                l += bi * Mat.ALPHA_HF[b];
                stats.share[b] = stats.share[b] + bi;
                if (Mat.natural(b)) {
                    r += bi;
                }

                nx += (1.0F - Mat.ALPHA_MID[b]) * Math.min(1.0, 2.0 / bg);
                if (bg >= 10.0 && this.cosv[bc] > 0.5F && Mat.ALPHA_MID[b] < 0.3 && b != 14) {
                    o++;
                    p += bg;
                }

                ba[bb++] = (float) bg;
                bh = bg;
            }

            double bt = bd * bh;
            double bj = be * bh;
            double bk = bf * bh;
            u += bt * bt;
            v += bj * bj;
            w += bk * bk;
            x += bt * bj;
            y += bt * bk;
            z += bj * bk;
        }

        Arrays.sort(ba);
        int bm = Math.max(1, Math.min(i, Math.max(4, i / 4)));
        double bn = 0.0;

        for (int bo = 0; bo < bm && bo < i; bo++) {
            bn += ba[bo];
        }

        bn = i > 0 ? bn / Math.min(bm, i) : 48.0;
        double bp = h + m;
        stats.enclosure = (double) i / this.n;
        stats.escaped = 1.0 - stats.enclosure;
        stats.sky = s > 0 ? (double) t / s : 0.0;
        stats.volume = Math.max(1.0, g);
        stats.surface = Math.max(1.0, bp);
        stats.openArea = m;
        stats.alphaMid = h > 0.0 ? k / h : 1.0;
        stats.alphaHf = h > 0.0 ? l / h : 1.0;
        double bq = 1.0 - (double) i / this.n;
        double br = Math.min(0.95, Math.max(bq, (k + m) / Math.max(1.0E-6, bp)));
        double bs = Math.min(0.95, Math.max(bq, (l + m) / Math.max(1.0E-6, bp)));
        stats.absorbMid = -bp * Math.log(1.0 - br) + 0.004 * stats.volume + 2.0;
        stats.absorbHf = -bp * Math.log(1.0 - bs) + 0.024 * stats.volume + 2.0;
        stats.t60 = 0.161 * stats.volume / stats.absorbMid;
        stats.t60Hf = 0.161 * stats.volume / stats.absorbHf;
        stats.meanFreePath = 4.0 * stats.volume / stats.surface;
        stats.nearDist = bn;
        stats.meanDist = bl;
        stats.early = nx / this.n;
        stats.farFrac = o / this.n;
        stats.farDist = o > 0.0 ? p / o : 0.0;
        stats.foliage = q / this.n;
        stats.natural = h > 0.0 ? r / h : 0.0;

        for (int bu = 0; bu < 20; bu++) {
            stats.share[bu] = h > 0.0 ? stats.share[bu] / h : 0.0;
        }

        stats.elongation =
                elongation(u / this.n, v / this.n, w / this.n, x / this.n, y / this.n, z / this.n);
    }

    static double elongation(double d, double e, double f, double g, double h, double i) {
        double j = g * g + h * h + i * i;
        double k = (d + e + f) / 3.0;
        double l = (d - k) * (d - k) + (e - k) * (e - k) + (f - k) * (f - k) + 2.0 * j;
        double m = Math.sqrt(l / 6.0);
        if (m < 1.0E-9) {
            return 1.0;
        }

        double nx = (d - k) / m;
        double o = (e - k) / m;
        double p = (f - k) / m;
        double q = g / m;
        double r = h / m;
        double s = i / m;
        double t = nx * (o * p - s * s) - q * (q * p - s * r) + r * (q * s - o * r);
        double u = Math.max(-1.0, Math.min(1.0, t / 2.0));
        double v = Math.acos(u) / 3.0;
        double w = k + 2.0 * m * Math.cos(v);
        double x = k + 2.0 * m * Math.cos(v + (Math.PI * 2.0 / 3.0));
        double y = 3.0 * k - w - x;
        return w / Math.max(1.0E-6, y);
    }

    public double dirX(int i) {
        return this.dir[i * 3];
    }

    public double dirY(int i) {
        return this.dir[i * 3 + 1];
    }

    public double dirZ(int i) {
        return this.dir[i * 3 + 2];
    }

    public float hitDist(int i) {
        return this.dist[i];
    }

    public int hitMat(int i) {
        return this.mat[i];
    }

    public static final class Stats {
        public double enclosure;
        public double sky;
        public double volume;
        public double surface;
        public double openArea;
        public double alphaMid;
        public double alphaHf;
        public double absorbMid;
        public double absorbHf;
        public double t60;
        public double t60Hf;
        public double meanFreePath;
        public double nearDist;
        public double meanDist;
        public double early;
        public double farFrac;
        public double farDist;
        public double escaped;
        public double foliage;
        public double natural;
        public double elongation;
        public final double[] share = new double[20];
        public boolean underwater;

        public void mix(AcousticProbe.Stats stats1, double d) {
            this.enclosure = this.enclosure + (stats1.enclosure - this.enclosure) * d;
            this.sky = this.sky + (stats1.sky - this.sky) * d;
            this.volume =
                    Math.exp(
                            Math.log(Math.max(1.0, this.volume))
                                    + (Math.log(Math.max(1.0, stats1.volume))
                                                    - Math.log(Math.max(1.0, this.volume)))
                                            * d);
            this.surface =
                    Math.exp(
                            Math.log(Math.max(1.0, this.surface))
                                    + (Math.log(Math.max(1.0, stats1.surface))
                                                    - Math.log(Math.max(1.0, this.surface)))
                                            * d);
            this.openArea = this.openArea + (stats1.openArea - this.openArea) * d;
            this.alphaMid = this.alphaMid + (stats1.alphaMid - this.alphaMid) * d;
            this.alphaHf = this.alphaHf + (stats1.alphaHf - this.alphaHf) * d;
            this.absorbMid = this.absorbMid + (stats1.absorbMid - this.absorbMid) * d;
            this.absorbHf = this.absorbHf + (stats1.absorbHf - this.absorbHf) * d;
            this.t60 = this.t60 + (stats1.t60 - this.t60) * d;
            this.t60Hf = this.t60Hf + (stats1.t60Hf - this.t60Hf) * d;
            this.meanFreePath = this.meanFreePath + (stats1.meanFreePath - this.meanFreePath) * d;
            this.nearDist = this.nearDist + (stats1.nearDist - this.nearDist) * d;
            this.meanDist = this.meanDist + (stats1.meanDist - this.meanDist) * d;
            this.early = this.early + (stats1.early - this.early) * d;
            this.farFrac = this.farFrac + (stats1.farFrac - this.farFrac) * d;
            this.farDist = this.farDist + (stats1.farDist - this.farDist) * d;
            this.escaped = this.escaped + (stats1.escaped - this.escaped) * d;
            this.foliage = this.foliage + (stats1.foliage - this.foliage) * d;
            this.natural = this.natural + (stats1.natural - this.natural) * d;
            this.elongation = this.elongation + (stats1.elongation - this.elongation) * d;

            for (int i = 0; i < this.share.length; i++) {
                this.share[i] = this.share[i] + (stats1.share[i] - this.share[i]) * d;
            }

            this.underwater = stats1.underwater;
        }

        public void copy(AcousticProbe.Stats stats1) {
            this.mix(stats1, 1.0);
            this.volume = stats1.volume;
            this.surface = stats1.surface;
        }

        public String label() {
            if (this.underwater) {
                return "Underwater";
            }

            if (this.foliage + this.share[14] > 0.3) {
                return this.enclosure > 0.8 && this.sky < 0.2 ? "Canopy" : "Forest";
            }

            if (this.enclosure < 0.62) {
                if (this.farFrac > 0.04) {
                    return "Valley";
                } else {
                    return this.enclosure > 0.5 && this.sky < 0.6 ? "Overhang" : "Open";
                }
            } else if (this.sky > 0.35) {
                return this.farFrac > 0.1 ? "Canyon" : "Courtyard";
            } else if (this.elongation > 6.0 && this.volume < 4000.0) {
                return "Tunnel";
            } else {
                boolean bl = this.natural > 0.5;
                if (this.volume > 4000.0) {
                    return bl ? "Huge Cave" : "Great Hall";
                } else if (this.volume > 600.0) {
                    return bl ? "Cave" : "Hall";
                } else {
                    return bl ? "Small Cave" : "Room";
                }
            }
        }

    }
}
