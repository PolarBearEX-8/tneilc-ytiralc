package dev.clarity.render.cape;

public final class CapeCloth {
    public static final int COLS = 6;
    public static final int ROWS = 9;
    private static final int N = 54;
    private static final double CELL = 0.125;
    private static final double DIAG = 0.125 * Math.sqrt(2.0);
    private static final double MAX_H = 0.008333333333333333;
    public final double[] x = new double[54];
    public final double[] y = new double[54];
    public final double[] z = new double[54];
    private final double[] px = new double[54];
    private final double[] py = new double[54];
    private final double[] pz = new double[54];
    private final double[] nx = new double[54];
    private final double[] ny = new double[54];
    private final double[] nz = new double[54];
    private final double[] lastAnchor = new double[18];
    private boolean ready = false;
    private double lastH = 0.008333333333333333;

    public static int idx(int i, int j) {
        return i * 6 + j;
    }

    public boolean ready() {
        return this.ready;
    }

    public void reset() {
        this.ready = false;
    }

    public void step(
            double[] d,
            double[] e,
            double[] f,
            double g,
            double h,
            CapeCloth.Params params,
            double i,
            double j) {
        if (this.ready && !this.farFrom(d)) {
            h = Math.min(Math.max(h, 0.0), 0.1);
            if (h <= 1.0E-6) {
                this.pin(d, 1.0);
            } else {
                int k = Math.max(1, (int) Math.ceil(h / 0.008333333333333333));
                double l = h / k;
                double m = 30.0 * params.gravity();
                double n = 11.0;
                double o = 1.0;
                int p = 3 + (int) Math.round(5.0 * params.stiffness());
                double q = 0.3 + 0.6 * params.stiffness();
                double r = 0.45 - 0.25 * params.stiffness();

                for (int s = 1; s <= k; s++) {
                    double t = i - (k - s) * l;
                    double u =
                            params.wind()
                                    * (0.55
                                            + 0.35 * Math.sin(t * 0.9 + j)
                                            + 0.2 * Math.sin(t * 2.3 + j * 1.7));
                    double v = params.wind() * 0.3 * Math.sin(t * 0.7 + j * 2.9);
                    double w = -f[2];
                    double xx = f[0];
                    double yx = f[0] * u + w * v;
                    double zx = 0.15 * u;
                    double ba = f[2] * u + xx * v;
                    this.normals(f);

                    for (int bb = 6; bb < 54; bb++) {
                        double bc = (this.x[bb] - this.px[bb]) / this.lastH;
                        double be = (this.y[bb] - this.py[bb]) / this.lastH;
                        double bf = (this.z[bb] - this.pz[bb]) / this.lastH;
                        double bg = bc - yx;
                        double bh = be - zx;
                        double bi = bf - ba;
                        double bj =
                                (bg * this.nx[bb] + bh * this.ny[bb] + bi * this.nz[bb])
                                        * (1.0
                                                + r
                                                        * Math.sin(
                                                                t * 9.0
                                                                        + j
                                                                        - bb / 6 * 0.9
                                                                        + bb % 6 * 0.45));
                        double bk = -n * bj * this.nx[bb] - o * bg;
                        double bl = -m - n * bj * this.ny[bb] - o * bh;
                        double bm = -n * bj * this.nz[bb] - o * bi;
                        this.px[bb] = this.x[bb];
                        this.py[bb] = this.y[bb];
                        this.pz[bb] = this.z[bb];
                        this.x[bb] = this.x[bb] + (bc * l * 0.998 + bk * l * l);
                        this.y[bb] = this.y[bb] + (be * l * 0.998 + bl * l * l);
                        this.z[bb] = this.z[bb] + (bf * l * 0.998 + bm * l * l);
                    }

                    this.lastH = l;
                    this.pin(d, (double) s / k);

                    for (int bn = 0; bn < p; bn++) {
                        for (int bo = 0; bo < 9; bo++) {
                            for (int bd = 0; bd < 6; bd++) {
                                if (bd + 1 < 6) {
                                    this.link(idx(bo, bd), idx(bo, bd + 1), 0.125, 1.0);
                                }

                                if (bo + 1 < 9) {
                                    this.link(idx(bo, bd), idx(bo + 1, bd), 0.125, 1.0);
                                }

                                if (bo + 1 < 9 && bd + 1 < 6) {
                                    this.link(idx(bo, bd), idx(bo + 1, bd + 1), DIAG, 0.7);
                                    this.link(idx(bo, bd + 1), idx(bo + 1, bd), DIAG, 0.7);
                                }

                                if (bo + 2 < 9) {
                                    this.link(idx(bo, bd), idx(bo + 2, bd), 0.25, q);
                                }

                                if (bd + 2 < 6) {
                                    this.link(idx(bo, bd), idx(bo, bd + 2), 0.25, q);
                                }
                            }
                        }

                        this.collide(d, f, g);
                    }

                    this.limitStretch();
                    this.collide(d, f, g);
                }

                System.arraycopy(d, 0, this.lastAnchor, 0, 18);
            }
        } else {
            this.hang(d, e, f);
        }
    }

    private void normals(double[] d) {
        for (int i = 0; i < 9; i++) {
            for (int j = 0; j < 6; j++) {
                int k = idx(i, j);
                int l = idx(i, Math.max(j - 1, 0));
                int m = idx(i, Math.min(j + 1, 5));
                int n = idx(Math.max(i - 1, 0), j);
                int o = idx(Math.min(i + 1, 8), j);
                double e = this.x[m] - this.x[l];
                double f = this.y[m] - this.y[l];
                double g = this.z[m] - this.z[l];
                double h = this.x[o] - this.x[n];
                double p = this.y[o] - this.y[n];
                double q = this.z[o] - this.z[n];
                double r = f * q - g * p;
                double s = g * h - e * q;
                double t = e * p - f * h;
                double u = Math.sqrt(r * r + s * s + t * t);
                if (u < 1.0E-9) {
                    r = d[0];
                    s = d[1];
                    t = d[2];
                    u = 1.0;
                }

                r /= u;
                s /= u;
                t /= u;
                if (r * d[0] + s * d[1] + t * d[2] < 0.0) {
                    r = -r;
                    s = -s;
                    t = -t;
                }

                this.nx[k] = r;
                this.ny[k] = s;
                this.nz[k] = t;
            }
        }
    }

    private void pin(double[] d, double e) {
        for (int i = 0; i < 6; i++) {
            int j = idx(0, i);
            int k = i * 3;
            this.px[j] = this.x[j];
            this.py[j] = this.y[j];
            this.pz[j] = this.z[j];
            this.x[j] = this.lastAnchor[k] + (d[k] - this.lastAnchor[k]) * e;
            this.y[j] = this.lastAnchor[k + 1] + (d[k + 1] - this.lastAnchor[k + 1]) * e;
            this.z[j] = this.lastAnchor[k + 2] + (d[k + 2] - this.lastAnchor[k + 2]) * e;
        }

        if (e >= 1.0) {
            System.arraycopy(d, 0, this.lastAnchor, 0, 18);
        }
    }

    private void link(int i, int j, double d, double e) {
        double f = this.x[j] - this.x[i];
        double g = this.y[j] - this.y[i];
        double h = this.z[j] - this.z[i];
        double k = Math.sqrt(f * f + g * g + h * h);
        if (!(k < 1.0E-9)) {
            double l = (k - d) / k * e;
            boolean bl = i < 6;
            boolean bl1 = j < 6;
            if (!bl || !bl1) {
                double m = bl ? 0.0 : (bl1 ? 1.0 : 0.5);
                double n = bl1 ? 0.0 : (bl ? 1.0 : 0.5);
                this.x[i] = this.x[i] + f * l * m;
                this.y[i] = this.y[i] + g * l * m;
                this.z[i] = this.z[i] + h * l * m;
                this.x[j] = this.x[j] - f * l * n;
                this.y[j] = this.y[j] - g * l * n;
                this.z[j] = this.z[j] - h * l * n;
            }
        }
    }

    private void limitStretch() {
        double d = 0.13;

        for (int i = 1; i < 9; i++) {
            for (int j = 0; j < 6; j++) {
                int k = idx(i - 1, j);
                int l = idx(i, j);
                double e = this.x[l] - this.x[k];
                double f = this.y[l] - this.y[k];
                double g = this.z[l] - this.z[k];
                double h = Math.sqrt(e * e + f * f + g * g);
                if (h > d) {
                    double m = d / h;
                    this.x[l] = this.x[k] + e * m;
                    this.y[l] = this.y[k] + f * m;
                    this.z[l] = this.z[k] + g * m;
                }
            }
        }
    }

    private void collide(double[] d, double[] e, double f) {
        double g = (d[0] + d[15]) * 0.5;
        double h = (d[1] + d[16]) * 0.5;
        double i = (d[2] + d[17]) * 0.5;

        for (int j = 1; j < 9; j++) {
            double k = 0.012 + 0.07 * Math.max(0.0, (j - 4.0) / 4.0);

            for (int l = 0; l < 6; l++) {
                int m = idx(j, l);
                double n = (this.x[m] - g) * e[0] + (this.y[m] - h) * e[1] + (this.z[m] - i) * e[2];
                if (n < k) {
                    double o = k - n;
                    this.x[m] = this.x[m] + e[0] * o;
                    this.y[m] = this.y[m] + e[1] * o;
                    this.z[m] = this.z[m] + e[2] * o;
                }

                if (this.y[m] < f + 0.03) {
                    this.y[m] = f + 0.03;
                    this.px[m] = this.px[m] + (this.x[m] - this.px[m]) * 0.6;
                    this.pz[m] = this.pz[m] + (this.z[m] - this.pz[m]) * 0.6;
                    this.py[m] = this.y[m];
                }
            }
        }
    }

    private void hang(double[] d, double[] e, double[] f) {
        for (int i = 0; i < 9; i++) {
            for (int j = 0; j < 6; j++) {
                int k = idx(i, j);
                int l = j * 3;
                double g = i * 0.125;
                this.x[k] = this.px[k] = d[l] + e[0] * g + f[0] * g * 0.12;
                this.y[k] = this.py[k] = d[l + 1] + e[1] * g + f[1] * g * 0.12;
                this.z[k] = this.pz[k] = d[l + 2] + e[2] * g + f[2] * g * 0.12;
            }
        }

        System.arraycopy(d, 0, this.lastAnchor, 0, 18);
        this.ready = true;
        this.lastH = 0.008333333333333333;
    }

    private boolean farFrom(double[] d) {
        double e = d[0] - this.lastAnchor[0];
        double f = d[1] - this.lastAnchor[1];
        double g = d[2] - this.lastAnchor[2];
        return e * e + f * f + g * g > 9.0;
    }

    public record Params(double stiffness, double gravity, double wind) {}
}
