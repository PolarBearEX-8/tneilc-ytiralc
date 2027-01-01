package dev.clarity.media;

import java.util.Arrays;

public final class LyricAutoSync {
    private static final int CAP = 24000;
    private static final double RANGE = 1.5;
    private static final double STEP = 0.01;
    private static final double ONSET_DELAY = 0.03;
    private final long[] nanos = new long[24000];
    private final float[] vals = new float[24000];
    private final float[] ens = new float[24000];
    private int n = 0;
    private String song = "";
    private double anchorAtStart = Double.NaN;
    private double lastShift = Double.NaN;
    private int agree = 0;
    private double shift = Double.NaN;
    private double prominence = 0.0;
    private int linesUsed = 0;
    private double support = 0.0;
    public double[] lastScore;

    public double support() {
        return this.support;
    }

    public double shift() {
        return this.shift;
    }

    public double prominence() {
        return this.prominence;
    }

    public int linesUsed() {
        return this.linesUsed;
    }

    public int samples() {
        return this.n;
    }

    public void song(String string, double d) {
        if (!string.equals(this.song)) {
            this.song = string;
            this.n = 0;
            this.anchorAtStart = Double.NaN;
            this.lastShift = Double.NaN;
            this.agree = 0;
            this.shift = d;
            this.prominence = 0.0;
            this.linesUsed = 0;
        }
    }

    public void add(long[] l, float[] f, float[] g, int i, double d, boolean bl) {
        if (bl && !Double.isNaN(d)) {
            if (Double.isNaN(this.anchorAtStart) || Math.abs(d - this.anchorAtStart) > 1.0) {
                this.n = 0;
                this.anchorAtStart = d;
            }

            for (int j = 0; j < i; j++) {
                if (this.n == 24000) {
                    short s = 18000;
                    System.arraycopy(this.nanos, 6000, this.nanos, 0, s);
                    System.arraycopy(this.vals, 6000, this.vals, 0, s);
                    System.arraycopy(this.ens, 6000, this.ens, 0, s);
                    this.n = s;
                }

                this.nanos[this.n] = l[j];
                this.vals[this.n] = f[j];
                this.ens[this.n] = g[j];
                this.n++;
            }
        } else {
            this.n = 0;
            this.anchorAtStart = Double.NaN;
        }
    }

    private static float[] robustZ(float[] f) {
        int i = f.length;
        float[] g = (float[]) f.clone();
        Arrays.sort(g);
        float h = g[i / 2];
        float[] j = new float[i];

        for (int k = 0; k < i; k++) {
            j[k] = Math.abs(f[k] - h);
        }

        Arrays.sort(j);
        float nx = Math.max(1.0E-6F, j[i / 2] * 1.4826F);
        float[] l = new float[i];

        for (int m = 0; m < i; m++) {
            l[m] = Math.min(8.0F, Math.max(0.0F, (f[m] - h) / nx));
        }

        return l;
    }

    public boolean evaluate(double[] d, double e) {
        if (this.n >= 400 && !Double.isNaN(e)) {
            double f = e + this.nanos[0] / 1.0E9;
            double g = e + this.nanos[this.n - 1] / 1.0E9;
            if (g - f < 8.0) {
                return false;
            }

            int i = (int) Math.ceil((g - f) / 0.01) + 1;
            float[] h = new float[i];
            float[] j = new float[i];
            boolean[] bl = new boolean[i];

            for (int k = 0; k < this.n; k++) {
                int l = (int) Math.round((e + this.nanos[k] / 1.0E9 - f) / 0.01);
                if (l >= 0 && l < i) {
                    h[l] = Math.max(h[l], this.vals[k]);
                    j[l] = bl[l] ? Math.max(j[l], this.ens[k]) : this.ens[k];
                    bl[l] = true;
                }
            }

            for (int bg = 1; bg < i; bg++) {
                if (!bl[bg]) {
                    j[bg] = j[bg - 1];
                }
            }

            double[] bh = new double[i + 1];

            for (int bi = 0; bi < i; bi++) {
                bh[bi + 1] = bh[bi] + j[bi];
            }

            float[] bj = robustZ(h);
            float[] m = new float[i];

            for (int nx = 0; nx < i; nx++) {
                int o = Math.max(0, nx - 30);
                int p = Math.max(0, nx - 1);
                int q = nx + 1;
                int r = Math.min(i, nx + 16);
                if (p > o && r > q) {
                    double s = (bh[p] - bh[o]) / (p - o);
                    double u = (bh[r] - bh[q]) / (r - q);
                    m[nx] = (float) Math.max(0.0, u - s);
                }
            }

            float[] bk = robustZ(m);
            float[] bm = new float[i];

            for (int bn = 0; bn < i; bn++) {
                bm[bn] = bk[bn] * (0.4F + 0.6F * Math.min(1.0F, bj[bn] / 3.0F));
            }

            float[] bo = new float[i];
            float[] bp = new float[] {0.05F, 0.12F, 0.2F, 0.26F, 0.2F, 0.12F, 0.05F};

            for (int bq = 0; bq < i; bq++) {
                float bs = 0.0F;

                for (int t = -3; t <= 3; t++) {
                    int bv = bq + t;
                    if (bv >= 0 && bv < i) {
                        bs += bm[bv] * bp[t + 3];
                    }
                }

                bo[bq] = bs;
            }

            int br = 0;
            double[] bt = new double[d.length];

            for (double v : d) {
                if (v - 1.5 - 0.1 >= f && v + 1.5 + 0.1 <= g) {
                    bt[br++] = v;
                }
            }

            this.linesUsed = br;
            if (br < 6) {
                return false;
            }

            int bu = (int) Math.round(300.0) + 1;
            double[] bw = new double[bu];
            double[] bx = new double[br];
            int by = 0;

            for (int w = 0; w < br; w++) {
                int x = -1;
                float y = 0.0F;
                float z = 0.0F;

                for (int ba = 0; ba < bu; ba++) {
                    int bb = (int) Math.round((bt[w] - 1.5 + ba * 0.01 - f) / 0.01);
                    float bc = bb >= 0 && bb < i ? bo[bb] : 0.0F;
                    z += bc;
                    if (bc > y) {
                        y = bc;
                        x = ba;
                    }
                }

                if (x >= 0) {
                    float ce = z / bu;
                    if (!(y < 1.5F) && !(y < ce * 2.5F)) {
                        bx[by++] = -1.5 + x * 0.01;

                        for (int cf = -8; cf <= 8; cf++) {
                            int ch = x + cf;
                            if (ch >= 0 && ch < bu) {
                                bw[ch] +=
                                        Math.exp(-0.5 * (cf * 0.01 / 0.025) * (cf * 0.01 / 0.025));
                            }
                        }
                    }
                }
            }

            this.lastScore = bw;
            int bz = 0;

            for (int ca = 1; ca < bu; ca++) {
                if (bw[ca] > bw[bz]) {
                    bz = ca;
                }
            }

            double cb = 0.0;

            for (int cc = 0; cc < bu; cc++) {
                if (Math.abs(cc - bz) * 0.01 > 0.15) {
                    cb = Math.max(cb, bw[cc]);
                }
            }

            double cd = -1.5 + bz * 0.01;
            double[] cg = new double[by];
            int ci = 0;

            for (int bd = 0; bd < by; bd++) {
                if (Math.abs(bx[bd] - cd) <= 0.12) {
                    cg[ci++] = bx[bd];
                }
            }

            this.support = (double) ci / br;
            this.prominence = bw[bz] <= 0.0 ? 0.0 : 1.0 - cb / bw[bz];
            boolean bl2 = Math.abs(cd) > 1.44;
            if (ci >= 5 && !(this.support < 0.15) && !(this.prominence < 0.4) && !bl2) {
                Arrays.sort(cg, 0, ci);
                double be = ci % 2 == 1 ? cg[ci / 2] : (cg[ci / 2 - 1] + cg[ci / 2]) * 0.5;
                double bf = be - 0.03;
                if (!Double.isNaN(this.lastShift) && Math.abs(bf - this.lastShift) < 0.08) {
                    this.agree++;
                } else {
                    this.agree = 1;
                }

                this.lastShift = bf;
                if (this.agree < 2) {
                    return false;
                }

                boolean bl1 = Double.isNaN(this.shift) || Math.abs(this.shift - bf) > 0.015;
                this.shift = bf;
                return bl1;
            } else {
                this.agree = 0;
                return false;
            }
        } else {
            return false;
        }
    }
}
