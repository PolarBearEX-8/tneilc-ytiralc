package dev.clarity.render.worldfx;

import java.util.Arrays;
import dev.clarity.modules.visual.cosmetics.Attach;

public final class ClothStrips {
    public static final int ROWS = 12;
    public static final int PINNED = 2;
    public static final int EASE = 7;
    private static final int UP = 3;
    private static final int GRID_ROWS = 34;
    private static final double H = 0.008333333333333333;
    private static final double KEEP = Math.pow(0.3, 0.008333333333333333);
    private static final int ITERATIONS = 8;
    public static final ClothStrips.Cut BANDANA_TIES =
            new ClothStrips.Cut(
                    3,
                    new double[] {0.47, 0.39},
                    0.03,
                    0.096,
                    0.17,
                    new double[] {0.014, -0.15, -0.294},
                    new double[] {0.42, -0.86, -0.29},
                    new double[] {0.86, 0.42},
                    0.25,
                    -0.006,
                    0.0,
                    true);
    public static final ClothStrips.Cut DURAG_TIES =
            new ClothStrips.Cut(
                    3,
                    new double[] {0.52, 0.44},
                    0.026,
                    0.05,
                    0.12,
                    new double[] {0.014, -0.229, -0.296},
                    new double[] {0.42, -0.86, -0.29},
                    new double[] {0.86, 0.42},
                    0.16,
                    -0.005,
                    0.014,
                    true);
    public static final ClothStrips.Cut DURAG_TAIL =
            new ClothStrips.Cut(
                    7,
                    new double[] {0.56},
                    0.45,
                    0.27,
                    0.0,
                    new double[] {0.0, -0.2, -0.268},
                    new double[] {0.0, -0.995, -0.1},
                    new double[] {1.0, 0.0},
                    0.0,
                    -0.012,
                    0.0,
                    true);
    public static final ClothStrips.Cut SLING_TAIL =
            new ClothStrips.Cut(
                    3,
                    new double[] {0.19},
                    0.03,
                    0.03,
                    0.0,
                    new double[] {-0.222, -0.296, -0.018},
                    new double[] {-0.3, -0.94, -0.16},
                    new double[] {0.94, -0.3},
                    0.05,
                    0.0,
                    0.0,
                    false);
    public static final ClothStrips.Cut PACK_TAILS =
            new ClothStrips.Cut(
                    3,
                    new double[] {0.2, 0.17},
                    0.026,
                    0.026,
                    0.0,
                    new double[] {0.15, -0.458, -0.024},
                    new double[] {0.1, -0.98, -0.12},
                    new double[] {0.98, 0.1},
                    0.05,
                    0.0,
                    0.0,
                    false);
    private final ClothStrips.Cut cut;
    private final double[] x;
    private final double[] y;
    private final double[] z;
    private final double[] px;
    private final double[] py;
    private final double[] pz;
    private final double[] nx;
    private final double[] ny;
    private final double[] nz;
    private final double[] dx;
    private final double[] dy;
    private final double[] dz;
    private final double[] pin;
    private final double[] from;
    private final double[] old = new double[3];
    private final double[] older = new double[3];
    private Attach.Frame last = Attach.Frame.identity();
    private double clock;
    private double scale = 1.0;
    private boolean ready;

    public ClothStrips(ClothStrips.Cut cut) {
        this.cut = cut;
        int i = cut.n;
        this.x = new double[i];
        this.y = new double[i];
        this.z = new double[i];
        this.px = new double[i];
        this.py = new double[i];
        this.pz = new double[i];
        this.nx = new double[i];
        this.ny = new double[i];
        this.nz = new double[i];
        this.dx = new double[i];
        this.dy = new double[i];
        this.dz = new double[i];
        this.pin = new double[cut.strips * 2 * cut.cols * 3];
        this.from = new double[this.pin.length];
    }

    public void reset() {
        this.ready = false;
    }

    public void step(
            Attach.Frame frame,
            double d,
            ClothStrips.Body body,
            ClothStrips clothStrips1,
            double e,
            double f) {
        if (d != this.scale) {
            this.scale = d;
            this.ready = false;
        }

        this.pins(frame, body.helmet);
        if (!this.ready) {
            this.hang(frame, body.helmet);

            for (int i = 0; i < 90; i++) {
                this.substep(
                        1.0,
                        body,
                        clothStrips1,
                        this.old,
                        frame,
                        f - (90 - i) * 0.008333333333333333);
            }
        }

        e = Math.min(e, 0.1);
        this.follow(frame);
        this.clock += e;

        while (this.clock >= 0.008333333333333333) {
            double t = 0.008333333333333333 / this.clock;
            this.clock -= 0.008333333333333333;
            System.arraycopy(this.old, 0, this.older, 0, 3);
            this.old[0] = this.old[0] + (frame.ox - this.old[0]) * t;
            this.old[1] = this.old[1] + (frame.oy - this.old[1]) * t;
            this.old[2] = this.old[2] + (frame.oz - this.old[2]) * t;
            this.substep(t, body, clothStrips1, this.old, frame, f - this.clock);
        }

        double u = this.clock / 0.008333333333333333;
        double g = frame.ox - this.older[0] - (this.old[0] - this.older[0]) * u;
        double h = frame.oy - this.older[1] - (this.old[1] - this.older[1]) * u;
        double j = frame.oz - this.older[2] - (this.old[2] - this.older[2]) * u;

        for (int k = 0; k < this.cut.n; k++) {
            this.dx[k] = this.px[k] + (this.x[k] - this.px[k]) * u + g;
            this.dy[k] = this.py[k] + (this.y[k] - this.py[k]) * u + h;
            this.dz[k] = this.pz[k] + (this.z[k] - this.pz[k]) * u + j;
        }

        int v = 0;
        int b = 0;

        while (v < this.cut.strips) {
            for (int l = 0; l < 2; l++) {
                for (int m = 0; m < this.cut.cols; b += 3) {
                    int n = this.cut.at(v, l, m);
                    double o = this.pin[b] - this.dx[n];
                    double p = this.pin[b + 1] - this.dy[n];
                    double q = this.pin[b + 2] - this.dz[n];
                    this.dx[n] = this.pin[b];
                    this.dy[n] = this.pin[b + 1];
                    this.dz[n] = this.pin[b + 2];
                    if (l >= 1) {
                        for (int r = 1; r < 7; r++) {
                            double s = 1.0 - r / 7.0;
                            this.dx[n + r * this.cut.cols] = this.dx[n + r * this.cut.cols] + o * s;
                            this.dy[n + r * this.cut.cols] = this.dy[n + r * this.cut.cols] + p * s;
                            this.dz[n + r * this.cut.cols] = this.dz[n + r * this.cut.cols] + q * s;
                        }
                    }

                    m++;
                }
            }

            v++;
        }
    }

    private void follow(Attach.Frame frame) {
        double d = frame.ox - this.last.ox;
        double e = frame.oy - this.last.oy;
        double f = frame.oz - this.last.oz;
        boolean bl = d * d + e * e + f * f > 9.0;
        boolean bl1 =
                frame.fx * this.last.fx + frame.fy * this.last.fy + frame.fz * this.last.fz < 0.6
                        || frame.ux * this.last.ux
                                        + frame.uy * this.last.uy
                                        + frame.uz * this.last.uz
                                < 0.6;
        if (bl || bl1) {
            this.carry(frame, this.x, this.y, this.z);
            this.carry(frame, this.px, this.py, this.pz);
            System.arraycopy(this.pin, 0, this.from, 0, this.pin.length);
            this.old[0] = this.older[0] = frame.ox;
            this.old[1] = this.older[1] = frame.oy;
            this.old[2] = this.older[2] = frame.oz;
        }

        this.last = frame;
    }

    private void carry(Attach.Frame frame, double[] d, double[] e, double[] f) {
        Attach.Frame frame1 = this.last;

        for (int i = 0; i < this.cut.n; i++) {
            double g = d[i] - frame1.ox;
            double h = e[i] - frame1.oy;
            double j = f[i] - frame1.oz;
            double k = g * frame1.rx + h * frame1.ry + j * frame1.rz;
            double l = g * frame1.ux + h * frame1.uy + j * frame1.uz;
            double m = g * frame1.fx + h * frame1.fy + j * frame1.fz;
            d[i] = frame.ox + frame.rx * k + frame.ux * l + frame.fx * m;
            e[i] = frame.oy + frame.ry * k + frame.uy * l + frame.fy * m;
            f[i] = frame.oz + frame.rz * k + frame.uz * l + frame.fz * m;
        }
    }

    private void pins(Attach.Frame frame, double d) {
        for (int i = 0; i < this.cut.strips; i++) {
            double e = i == 0 ? 1.0 : -1.0;
            double f = this.cut.along[0] * e;
            double g = this.cut.along[1];
            double h = this.cut.along[2];
            double j = this.cut.side[0] * e;
            double k = this.cut.side[1];

            for (int l = 0; l < 2; l++) {
                for (int m = 0; m < this.cut.cols; m++) {
                    int n = this.cut.at(i, l, m);
                    int o = ((i * 2 + l) * this.cut.cols + m) * 3;
                    double p = this.cut.restV[n];
                    double q = this.cut.restU[n] * e;
                    double r = (m & 1) == 1 ? this.cut.cup : 0.0;
                    double s = this.cut.root[0] * e + f * p + j * q;
                    double t = this.cut.root[1] + g * p + k * q;
                    double u = this.cut.root[2] - d + h * p + r;
                    this.pin[o] =
                            frame.ox + (frame.rx * s + frame.ux * t + frame.fx * u) * this.scale;
                    this.pin[o + 1] =
                            frame.oy + (frame.ry * s + frame.uy * t + frame.fy * u) * this.scale;
                    this.pin[o + 2] =
                            frame.oz + (frame.rz * s + frame.uz * t + frame.fz * u) * this.scale;
                }
            }
        }
    }

    private void hang(Attach.Frame frame, double d) {
        for (int i = 0; i < this.cut.strips; i++) {
            double e = i == 0 ? 1.0 : -1.0;

            for (int j = 0; j < 12; j++) {
                for (int k = 0; k < this.cut.cols; k++) {
                    int l = this.cut.at(i, j, k);
                    double f = this.cut.restV[l];
                    double g = this.cut.restU[l] * e;
                    double h = this.cut.root[0] * e + this.cut.spread * e * f + g;
                    double m = this.cut.root[2] - d - 0.12 * f;
                    this.x[l] = this.px[l] = frame.ox + (frame.rx * h + frame.fx * m) * this.scale;
                    this.y[l] =
                            this.py[l] =
                                    frame.oy
                                            + (frame.ry * h + frame.fy * m + this.cut.root[1] - f)
                                                    * this.scale;
                    this.z[l] = this.pz[l] = frame.oz + (frame.rz * h + frame.fz * m) * this.scale;
                }
            }
        }

        System.arraycopy(this.pin, 0, this.from, 0, this.pin.length);
        this.old[0] = this.older[0] = frame.ox;
        this.old[1] = this.older[1] = frame.oy;
        this.old[2] = this.older[2] = frame.oz;
        this.last = frame;
        this.clock = 0.0;
        this.ready = true;
    }

    private void substep(
            double d,
            ClothStrips.Body body,
            ClothStrips clothStrips1,
            double[] e,
            Attach.Frame frame,
            double f) {
        double g = 0.35 + 0.22 * Math.sin(f * 0.83) + 0.13 * Math.sin(f * 2.1 + 1.3);
        double h = g * Math.cos(f * 0.11);
        double i = g * Math.sin(f * 0.11);
        this.normals();

        for (int j = 0; j < this.cut.n; j++) {
            int k = j % this.cut.per / this.cut.cols;
            if (k >= 2) {
                double l = (this.x[j] - this.px[j]) / 0.008333333333333333;
                double m = (this.y[j] - this.py[j]) / 0.008333333333333333;
                double n = (this.z[j] - this.pz[j]) / 0.008333333333333333;
                double o = l - h;
                double p = m;
                double q = n - i;
                double r = Math.sqrt(o * o + p * p + q * q);
                double s = o * this.nx[j] + p * this.ny[j] + q * this.nz[j];
                double t = Math.min(r, 14.0);
                double u =
                        Math.sin(
                                f * (5.0 + t * 2.2)
                                        - k * 0.75
                                        + j % this.cut.cols * 0.35
                                        + j / this.cut.per * 2.4);
                double v = t * t * 0.55 * u * k / 11.0 - 9.0 * s;
                double w = v * this.nx[j] - 1.2 * o;
                double xx = -23.0 + v * this.ny[j] - 1.2 * p;
                double yx = v * this.nz[j] - 1.2 * q;
                this.px[j] = this.x[j];
                this.py[j] = this.y[j];
                this.pz[j] = this.z[j];
                this.x[j] =
                        this.x[j] + (l * KEEP + w * 0.008333333333333333) * 0.008333333333333333;
                this.y[j] =
                        this.y[j] + (m * KEEP + xx * 0.008333333333333333) * 0.008333333333333333;
                this.z[j] =
                        this.z[j] + (n * KEEP + yx * 0.008333333333333333) * 0.008333333333333333;
            }
        }

        int zx = 0;
        int b = 0;

        while (zx < this.cut.strips) {
            for (int bd = this.cut.at(zx, 0, 0); bd < this.cut.at(zx, 2, 0); b += 3) {
                this.px[bd] = this.x[bd];
                this.py[bd] = this.y[bd];
                this.pz[bd] = this.z[bd];
                this.x[bd] = this.from[b] = this.from[b] + (this.pin[b] - this.from[b]) * d;
                this.y[bd] =
                        this.from[b + 1] =
                                this.from[b + 1] + (this.pin[b + 1] - this.from[b + 1]) * d;
                this.z[bd] =
                        this.from[b + 2] =
                                this.from[b + 2] + (this.pin[b + 2] - this.from[b + 2]) * d;
                bd++;
            }

            zx++;
        }

        for (int ba = 0; ba < 8; ba++) {
            for (int bc = 0; bc < this.cut.linkA.length; bc++) {
                this.link(
                        this.cut.linkA[bc],
                        this.cut.linkB[bc],
                        this.cut.linkRest[bc] * this.scale,
                        this.cut.linkK[bc]);
            }

            if (ba % 3 == 1) {
                this.collide(body, e, frame, false);
            }
        }

        for (int bb = 0; bb < 3; bb++) {
            if (clothStrips1 != null && bb < 2) {
                this.above(clothStrips1, frame);
            }

            this.reach();
            this.collide(body, e, frame, bb == 2);
        }
    }

    private void above(ClothStrips clothStrips1, Attach.Frame frame) {
        int i = clothStrips1.cut.cols / 2;
        int j = 2 * this.cut.cols;
        double d =
                clothStrips1.nx[i] * frame.fx
                                        + clothStrips1.ny[i] * frame.fy
                                        + clothStrips1.nz[i] * frame.fz
                                > 0.0
                        ? -1.0
                        : 1.0;
        double e = this.cut.lift * this.scale;
        double f = 0.005625 * this.scale * this.scale;

        for (int k = 0; k < this.cut.n; k++) {
            if (k % this.cut.per >= j) {
                int l = -1;
                double g = f;
                int m = k % this.cut.per / this.cut.cols;
                int n = Math.min(m + 4, 12) * clothStrips1.cut.cols;

                for (int o = Math.max(m - 3, 0) * clothStrips1.cut.cols; o < n; o++) {
                    double h = this.x[k] - clothStrips1.x[o];
                    double q = this.y[k] - clothStrips1.y[o];
                    double s = this.z[k] - clothStrips1.z[o];
                    double u = h * h + q * q + s * s;
                    if (u < g) {
                        g = u;
                        l = o;
                    }
                }

                if (l >= 0) {
                    double v = clothStrips1.nx[l] * d;
                    double p = clothStrips1.ny[l] * d;
                    double r = clothStrips1.nz[l] * d;
                    double t =
                            (this.x[k] - clothStrips1.x[l]) * v
                                    + (this.y[k] - clothStrips1.y[l]) * p
                                    + (this.z[k] - clothStrips1.z[l]) * r;
                    if (t < e) {
                        this.push(k, v, p, r, e - t);
                    }
                }
            }
        }
    }

    private void link(int i, int j, double d, double e) {
        double f = this.x[j] - this.x[i];
        double g = this.y[j] - this.y[i];
        double h = this.z[j] - this.z[i];
        double k = Math.sqrt(f * f + g * g + h * h);
        if (!(k < 1.0E-9)) {
            double l = (k - d) / k * e;
            if (i % this.cut.per < 2 * this.cut.cols) {
                this.x[j] = this.x[j] - f * l;
                this.y[j] = this.y[j] - g * l;
                this.z[j] = this.z[j] - h * l;
            } else {
                l *= 0.5;
                this.x[i] = this.x[i] + f * l;
                this.y[i] = this.y[i] + g * l;
                this.z[i] = this.z[i] + h * l;
                this.x[j] = this.x[j] - f * l;
                this.y[j] = this.y[j] - g * l;
                this.z[j] = this.z[j] - h * l;
            }
        }
    }

    private void reach() {
        for (int i = 0; i < this.cut.n; i++) {
            if (i % this.cut.per >= 2 * this.cut.cols) {
                int j = i - this.cut.cols;
                double d = (this.cut.restV[i] - this.cut.restV[j]) * this.scale * 1.06;
                double e = this.x[i] - this.x[j];
                double f = this.y[i] - this.y[j];
                double g = this.z[i] - this.z[j];
                double h = Math.sqrt(e * e + f * f + g * g);
                if (h > d) {
                    double k = d / h;
                    this.x[i] = this.x[j] + e * k;
                    this.y[i] = this.y[j] + f * k;
                    this.z[i] = this.z[j] + g * k;
                }
            }
        }
    }

    private void collide(ClothStrips.Body body, double[] d, Attach.Frame frame, boolean bl) {
        for (int i = 0; i < this.cut.n; i++) {
            if (i % this.cut.per >= 2 * this.cut.cols) {
                double e = this.x[i];
                double f = this.y[i];
                double g = this.z[i];
                double h = e - d[0];
                double j = f - d[1];
                double k = g - d[2];
                double l = (h * frame.rx + j * frame.ry + k * frame.rz) / this.scale;
                double m = (h * frame.ux + j * frame.uy + k * frame.uz) / this.scale;
                double n = (h * frame.fx + j * frame.fy + k * frame.fz) / this.scale;
                double o =
                        0.268
                                + this.cut.lift
                                + body.helmet
                                + 0.016 * Math.max(0.0, 1.0 - Math.abs(m + 0.106) / 0.09);
                if (this.cut.head && m < 0.03 && m > -0.5 && Math.abs(l) < o && Math.abs(n) < o) {
                    double p = n + o;
                    double q = o - Math.abs(l);
                    if (p < q + 0.1) {
                        this.push(i, frame.fx, frame.fy, frame.fz, -p * this.scale);
                    } else {
                        this.push(i, frame.rx, frame.ry, frame.rz, (l < 0.0 ? -q : q) * this.scale);
                    }
                }

                if (body.posed) {
                    this.box(
                            i,
                            body.boxes,
                            15,
                            0.014 + this.cut.lift,
                            body.backPad + this.cut.lift,
                            true);
                    this.box(i, body.boxes, 30, 0.02 + this.cut.lift, 0.02 + this.cut.lift, false);
                    this.box(i, body.boxes, 45, 0.02 + this.cut.lift, 0.02 + this.cut.lift, false);
                }

                if (this.y[i] < body.ground + 0.012) {
                    this.y[i] = body.ground + 0.012;
                }

                if (bl && (e != this.x[i] || f != this.y[i] || g != this.z[i])) {
                    this.px[i] = this.px[i] + (this.x[i] - this.px[i]) * 0.12;
                    this.py[i] = this.py[i] + (this.y[i] - this.py[i]) * 0.12;
                    this.pz[i] = this.pz[i] + (this.z[i] - this.pz[i]) * 0.12;
                }
            }
        }
    }

    private void push(int i, double d, double e, double f, double g) {
        this.x[i] = this.x[i] + d * g;
        this.y[i] = this.y[i] + e * g;
        this.z[i] = this.z[i] + f * g;
    }

    private void box(int i, float[] f, int j, double d, double e, boolean bl) {
        double g = this.x[i] - f[j];
        double h = this.y[i] - f[j + 1];
        double k = this.z[i] - f[j + 2];
        double l = g * f[j + 3] + h * f[j + 4] + k * f[j + 5];
        double m = f[j + 12] + d;
        if (!(Math.abs(l) >= m)) {
            double n = g * f[j + 6] + h * f[j + 7] + k * f[j + 8];
            double o = f[j + 13] + d;
            if (!(Math.abs(n) >= o)) {
                double p = g * f[j + 9] + h * f[j + 10] + k * f[j + 11];
                double q = f[j + 14] + d;
                double r = f[j + 14] + e;
                if (!(p <= -q) && !(p >= r)) {
                    double s = n + o;
                    double t = r - p;
                    double u = m - Math.abs(l);
                    if (bl) {
                        u += 0.08;
                    }

                    if (t <= s && t <= u) {
                        this.push(i, f[j + 9], f[j + 10], f[j + 11], t);
                    } else if (s <= u) {
                        this.push(i, f[j + 6], f[j + 7], f[j + 8], -s);
                    } else {
                        double v = m - Math.abs(l);
                        this.push(i, f[j + 3], f[j + 4], f[j + 5], l < 0.0 ? -v : v);
                    }
                }
            }
        }
    }

    private void normals() {
        for (int i = 0; i < this.cut.strips; i++) {
            for (int j = 0; j < 12; j++) {
                for (int k = 0; k < this.cut.cols; k++) {
                    int l = this.cut.at(i, j, k);
                    int m = this.cut.at(i, j, Math.max(k - 1, 0));
                    int n = this.cut.at(i, j, Math.min(k + 1, this.cut.cols - 1));
                    int o = this.cut.at(i, Math.max(j - 1, 0), k);
                    int p = this.cut.at(i, Math.min(j + 1, 11), k);
                    double d = this.x[n] - this.x[m];
                    double e = this.y[n] - this.y[m];
                    double f = this.z[n] - this.z[m];
                    double g = this.x[p] - this.x[o];
                    double h = this.y[p] - this.y[o];
                    double q = this.z[p] - this.z[o];
                    double r = e * q - f * h;
                    double s = f * g - d * q;
                    double t = d * h - e * g;
                    double u = Math.sqrt(r * r + s * s + t * t);
                    if (u < 1.0E-12) {
                        this.nx[l] = this.ny[l] = this.nz[l] = 0.0;
                    } else {
                        this.nx[l] = r / u;
                        this.ny[l] = s / u;
                        this.nz[l] = t / u;
                    }
                }
            }
        }
    }

    private static double curve(double d, double e, double f, double g, double h) {
        return e
                + 0.5
                        * h
                        * (f
                                - d
                                + h
                                        * (2.0 * d
                                                - 5.0 * e
                                                + 4.0 * f
                                                - g
                                                + h * (3.0 * (e - f) + g - d)));
    }

    public void build(TargetFx.Sink sink, double d, double e, double f) {
        for (int i = 0; i < this.cut.strips; i++) {
            for (int j = 0; j < 34; j++) {
                int k = Math.min(j / 3, 10);
                double g = j / 3.0 - k;
                int m = Math.max(k - 1, 0);
                int n = k + 1;
                int o = Math.min(k + 2, 11);

                for (int p = 0; p < this.cut.cols; p++) {
                    int q = this.cut.at(i, m, p);
                    int r = this.cut.at(i, k, p);
                    int s = this.cut.at(i, n, p);
                    int t = this.cut.at(i, o, p);
                    this.cut.lx[p] = curve(this.dx[q], this.dx[r], this.dx[s], this.dx[t], g) - d;
                    this.cut.ly[p] = curve(this.dy[q], this.dy[r], this.dy[s], this.dy[t], g) - e;
                    this.cut.lz[p] = curve(this.dz[q], this.dz[r], this.dz[s], this.dz[t], g) - f;
                }

                for (int bg = 0; bg < this.cut.gridCols; bg++) {
                    int bi = j * this.cut.gridCols + bg;
                    if (this.cut.cols > 3) {
                        int bk = Math.min(bg / 2, this.cut.cols - 2);
                        int bn = Math.max(bk - 1, 0);
                        int bp = bk + 1;
                        int u = Math.min(bk + 2, this.cut.cols - 1);
                        double h = bg * 0.5 - bk;
                        this.cut.gx[bi] =
                                (float)
                                        curve(
                                                this.cut.lx[bn],
                                                this.cut.lx[bk],
                                                this.cut.lx[bp],
                                                this.cut.lx[u],
                                                h);
                        this.cut.gy[bi] =
                                (float)
                                        curve(
                                                this.cut.ly[bn],
                                                this.cut.ly[bk],
                                                this.cut.ly[bp],
                                                this.cut.ly[u],
                                                h);
                        this.cut.gz[bi] =
                                (float)
                                        curve(
                                                this.cut.lz[bn],
                                                this.cut.lz[bk],
                                                this.cut.lz[bp],
                                                this.cut.lz[u],
                                                h);
                    } else {
                        double bl = (double) bg / this.cut.across;
                        double bq = (1.0 - bl) * (1.0 - 2.0 * bl);
                        double bt = 4.0 * bl * (1.0 - bl);
                        double w = bl * (2.0 * bl - 1.0);
                        this.cut.gx[bi] =
                                (float)
                                        (this.cut.lx[0] * bq
                                                + this.cut.lx[1] * bt
                                                + this.cut.lx[2] * w);
                        this.cut.gy[bi] =
                                (float)
                                        (this.cut.ly[0] * bq
                                                + this.cut.ly[1] * bt
                                                + this.cut.ly[2] * w);
                        this.cut.gz[bi] =
                                (float)
                                        (this.cut.lz[0] * bq
                                                + this.cut.lz[1] * bt
                                                + this.cut.lz[2] * w);
                    }
                }
            }

            for (int yx = 0; yx < 34; yx++) {
                for (int ba = 0; ba < this.cut.gridCols; ba++) {
                    int bc = yx * this.cut.gridCols + ba;
                    int l = ba > 0 ? bc - 1 : bc;
                    int bd = ba < this.cut.gridCols - 1 ? bc + 1 : bc;
                    int be = yx > 0 ? bc - this.cut.gridCols : bc;
                    int bf = yx < 33 ? bc + this.cut.gridCols : bc;
                    float bh = this.cut.gx[bd] - this.cut.gx[l];
                    float bj = this.cut.gy[bd] - this.cut.gy[l];
                    float bm = this.cut.gz[bd] - this.cut.gz[l];
                    float bo = this.cut.gx[bf] - this.cut.gx[be];
                    float br = this.cut.gy[bf] - this.cut.gy[be];
                    float bs = this.cut.gz[bf] - this.cut.gz[be];
                    float bu = bj * bs - bm * br;
                    float v = bm * bo - bh * bs;
                    float bv = bh * br - bj * bo;
                    float xx = (float) Math.sqrt(bu * bu + v * v + bv * bv);
                    if (xx < 1.0E-12F) {
                        xx = 1.0F;
                    }

                    this.cut.hx[bc] = bu / xx;
                    this.cut.hy[bc] = v / xx;
                    this.cut.hz[bc] = bv / xx;
                }
            }

            for (int zx = 0; zx < 33; zx++) {
                for (int bb = 0; bb < this.cut.gridCols - 1; bb++) {
                    this.corner(sink, i, zx, bb);
                    this.corner(sink, i, zx + 1, bb);
                    this.corner(sink, i, zx + 1, bb + 1);
                    this.corner(sink, i, zx, bb);
                    this.corner(sink, i, zx + 1, bb + 1);
                    this.corner(sink, i, zx, bb + 1);
                }
            }
        }
    }

    private void corner(TargetFx.Sink sink, int i, int j, int k) {
        int l = j * this.cut.gridCols + k;
        double d = j / 33.0;
        double e = (double) k / this.cut.across;
        double f = i == 0 ? e : 1.0 - e;
        double g = this.cut.length[i] * (1.0 - this.cut.slant * f);
        double h = d * this.cut.length[i] * (1.0 - this.cut.slant * f * d);
        sink.v(
                this.cut.gx[l],
                this.cut.gy[l],
                this.cut.gz[l],
                (float) e,
                (float) h,
                this.cut.hx[l],
                this.cut.hy[l],
                this.cut.hz[l],
                (float) this.cut.width(d),
                (float) (g - h),
                i);
    }

    public static final class Body {
        public final float[] boxes = new float[90];
        public boolean posed;
        public double backPad;
        public double helmet;
        public double ground = Double.NEGATIVE_INFINITY;
    }

    public static final class Cut {
        final int strips;
        final int cols;
        final int per;
        final int n;
        final int across;
        final int gridCols;
        final double[] length;
        final double[] root;
        final double[] along;
        final double[] side;
        final double rootWidth;
        final double tipWidth;
        final double slant;
        final double spread;
        final double cup;
        final double lift;
        final boolean head;
        final double[] restU;
        final double[] restV;
        final double[] linkRest;
        final double[] linkK;
        final int[] linkA;
        final int[] linkB;
        final float[] gx;
        final float[] gy;
        final float[] gz;
        final float[] hx;
        final float[] hy;
        final float[] hz;
        final double[] lx;
        final double[] ly;
        final double[] lz;

        Cut(
                int i,
                double[] d,
                double e,
                double f,
                double g,
                double[] h,
                double[] j,
                double[] k,
                double l,
                double m,
                double n,
                boolean bl) {
            this.strips = d.length;
            this.cols = i;
            this.per = i * 12;
            this.n = this.strips * this.per;
            this.across = (i - 1) * 2;
            this.gridCols = this.across + 1;
            this.length = d;
            this.root = h;
            this.along = j;
            this.side = k;
            this.rootWidth = e;
            this.tipWidth = f;
            this.slant = g;
            this.spread = l;
            this.cup = m;
            this.lift = n;
            this.head = bl;
            this.restU = new double[this.n];
            this.restV = new double[this.n];

            for (int o = 0; o < this.strips; o++) {
                for (int p = 0; p < 12; p++) {
                    for (int q = 0; q < i; q++) {
                        double r = p / 11.0;
                        double t = (double) q / (i - 1);
                        double v = o == 0 ? t : 1.0 - t;
                        this.restU[this.at(o, p, q)] = (t - 0.5) * this.width(r);
                        this.restV[this.at(o, p, q)] = r * d[o] * (1.0 - g * v * r);
                    }
                }
            }

            int[] ba = new int[this.n * 8];
            int[] bb = new int[this.n * 8];
            double[] bc = new double[this.n * 8];
            int[][] bd = new int[][] {{0, 1}, {1, 0}, {1, 1}, {1, -1}, {0, 2}, {2, 0}, {3, 0}};
            double[] s = new double[] {1.0, 1.0, 0.8, 0.8, 0.35, 0.1, 0.03};
            int be = 0;

            for (int u = 0; u < this.strips; u++) {
                for (int bh = 0; bh < 12; bh++) {
                    for (int w = 0; w < i; w++) {
                        for (int x = 0; x < bd.length; x++) {
                            int y = bh + bd[x][0];
                            int z = w + bd[x][1];
                            if (y < 12 && z >= 0 && z < i && y >= 2) {
                                ba[be] = this.at(u, bh, w);
                                bb[be] = this.at(u, y, z);
                                bc[be++] = s[x];
                            }
                        }
                    }
                }
            }

            this.linkA = Arrays.copyOf(ba, be);
            this.linkB = Arrays.copyOf(bb, be);
            this.linkK = Arrays.copyOf(bc, be);
            this.linkRest = new double[be];

            for (int bf = 0; bf < be; bf++) {
                this.linkRest[bf] =
                        Math.hypot(
                                this.restU[this.linkA[bf]] - this.restU[this.linkB[bf]],
                                this.restV[this.linkA[bf]] - this.restV[this.linkB[bf]]);
            }

            int bg = 34 * this.gridCols;
            this.gx = new float[bg];
            this.gy = new float[bg];
            this.gz = new float[bg];
            this.hx = new float[bg];
            this.hy = new float[bg];
            this.hz = new float[bg];
            this.lx = new double[i];
            this.ly = new double[i];
            this.lz = new double[i];
        }

        int at(int i, int j, int k) {
            return i * this.per + j * this.cols + k;
        }

        double width(double d) {
            return this.rootWidth + (this.tipWidth - this.rootWidth) * Math.pow(d, 0.75);
        }
    }
}
