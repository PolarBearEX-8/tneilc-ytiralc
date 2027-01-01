package dev.clarity.render.gothic.kit;

import java.util.ArrayList;
import java.util.List;

public final class GMath {
    public static final double D = Math.PI / 180.0;
    public static final double TAU = Math.PI * 2;

    private GMath() {}

    public static double clamp(double d, double e, double f) {
        return Math.min(f, Math.max(e, d));
    }

    public static double clamp(double d) {
        return clamp(d, 0.0, 1.0);
    }

    public static double lerp(double d, double e, double f) {
        return d + (e - d) * f;
    }

    public static double smooth(double d, double e, double f) {
        double g = clamp((f - d) / (e - d));
        return g * g * (3.0 - 2.0 * g);
    }

    public static double damp(double d, double e, double f, double g) {
        return d + (e - d) * (1.0 - Math.exp(-f * g));
    }

    public static double wrap(double d) {
        return ((d + Math.PI) % (Math.PI * 2) + (Math.PI * 2)) % (Math.PI * 2) - Math.PI;
    }

    public static GMath.V v(double d, double e, double f) {
        return new GMath.V(d, e, f);
    }

    public static GMath.Q e(double d, double e, double f) {
        return GMath.Q.yxz(d * (Math.PI / 180.0), e * (Math.PI / 180.0), f * (Math.PI / 180.0));
    }

    public static final class M {
        public final double[] e =
                new double[] {
                    1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 0.0, 1.0
                };

        public static GMath.M of(GMath.V v, GMath.Q q, GMath.V v1) {
            GMath.M m = new GMath.M();
            double d = q.x + q.x;
            double ex = q.y + q.y;
            double f = q.z + q.z;
            double g = q.x * d;
            double h = q.x * ex;
            double i = q.x * f;
            double j = q.y * ex;
            double k = q.y * f;
            double l = q.z * f;
            double n = q.w * d;
            double o = q.w * ex;
            double p = q.w * f;
            double[] r = m.e;
            double s = v1 == null ? 1.0 : v1.x;
            double t = v1 == null ? 1.0 : v1.y;
            double u = v1 == null ? 1.0 : v1.z;
            r[0] = (1.0 - j - l) * s;
            r[1] = (h + p) * s;
            r[2] = (i - o) * s;
            r[4] = (h - p) * t;
            r[5] = (1.0 - g - l) * t;
            r[6] = (k + n) * t;
            r[8] = (i + o) * u;
            r[9] = (k - n) * u;
            r[10] = (1.0 - g - j) * u;
            r[12] = v.x;
            r[13] = v.y;
            r[14] = v.z;
            return m;
        }

        public static GMath.M of(GMath.V v, GMath.Q q) {
            return of(v, q, null);
        }

        public GMath.M set(GMath.M m1) {
            System.arraycopy(m1.e, 0, this.e, 0, 16);
            return this;
        }

        public GMath.M mul(GMath.M m1) {
            GMath.M m2 = new GMath.M();
            double[] d = this.e;
            double[] ex = m1.e;
            double[] f = m2.e;

            for (int i = 0; i < 4; i++) {
                for (int j = 0; j < 4; j++) {
                    f[i * 4 + j] =
                            d[j] * ex[i * 4]
                                    + d[4 + j] * ex[i * 4 + 1]
                                    + d[8 + j] * ex[i * 4 + 2]
                                    + d[12 + j] * ex[i * 4 + 3];
                }
            }

            return m2;
        }

        public double det() {
            return this.e[0] * (this.e[5] * this.e[10] - this.e[9] * this.e[6])
                    - this.e[4] * (this.e[1] * this.e[10] - this.e[9] * this.e[2])
                    + this.e[8] * (this.e[1] * this.e[6] - this.e[5] * this.e[2]);
        }

        public GMath.M inv() {
            double d = 1.0 / this.det();
            GMath.M m1 = new GMath.M();
            double[] ex = m1.e;
            ex[0] = (this.e[5] * this.e[10] - this.e[9] * this.e[6]) * d;
            ex[4] = (this.e[8] * this.e[6] - this.e[4] * this.e[10]) * d;
            ex[8] = (this.e[4] * this.e[9] - this.e[8] * this.e[5]) * d;
            ex[1] = (this.e[9] * this.e[2] - this.e[1] * this.e[10]) * d;
            ex[5] = (this.e[0] * this.e[10] - this.e[8] * this.e[2]) * d;
            ex[9] = (this.e[8] * this.e[1] - this.e[0] * this.e[9]) * d;
            ex[2] = (this.e[1] * this.e[6] - this.e[5] * this.e[2]) * d;
            ex[6] = (this.e[4] * this.e[2] - this.e[0] * this.e[6]) * d;
            ex[10] = (this.e[0] * this.e[5] - this.e[4] * this.e[1]) * d;

            for (int i = 0; i < 3; i++) {
                ex[12 + i] =
                        -(ex[i] * this.e[12] + ex[4 + i] * this.e[13] + ex[8 + i] * this.e[14]);
            }

            return m1;
        }

        public GMath.V pos() {
            return new GMath.V(this.e[12], this.e[13], this.e[14]);
        }

        public GMath.Q rot() {
            return GMath.Q.of(this);
        }
    }

    public static final class Node {
        public final String name;
        public final String mesh;
        public final GMath.Node parent;
        public final GMath.V rest;
        public final GMath.V p;
        public final GMath.Q q = new GMath.Q();
        public final GMath.V s = new GMath.V(1.0, 1.0, 1.0);
        public final GMath.V meshScale = new GMath.V(1.0, 1.0, 1.0);
        public boolean visible = true;
        public final GMath.M world = new GMath.M();
        public final List<GMath.Node> kids = new ArrayList<>();

        public Node(String string, GMath.Node node1, GMath.V v, String string1) {
            this.name = string;
            this.parent = node1;
            this.rest = v.copy();
            this.p = v.copy();
            this.mesh = string1;
            if (node1 != null) {
                node1.kids.add(this);
            }
        }

        public void update() {
            GMath.M m = GMath.M.of(this.p, this.q, this.s);
            this.world.set(this.parent == null ? m : this.parent.world.mul(m));

            for (GMath.Node node1 : this.kids) {
                node1.update();
            }
        }

        public GMath.M fresh() {
            GMath.M m = GMath.M.of(this.p, this.q, this.s);
            return this.world.set(this.parent == null ? m : this.parent.fresh().mul(m));
        }
    }

    public static final class Q {
        public double x;
        public double y;
        public double z;
        public double w = 1.0;

        public Q() {}

        public Q(double d, double e, double f, double g) {
            this.x = d;
            this.y = e;
            this.z = f;
            this.w = g;
        }

        public GMath.Q set(double d, double e, double f, double g) {
            this.x = d;
            this.y = e;
            this.z = f;
            this.w = g;
            return this;
        }

        public GMath.Q set(GMath.Q q1) {
            return this.set(q1.x, q1.y, q1.z, q1.w);
        }

        public GMath.Q copy() {
            return new GMath.Q(this.x, this.y, this.z, this.w);
        }

        public GMath.Q inv() {
            return new GMath.Q(-this.x, -this.y, -this.z, this.w);
        }

        public GMath.Q mul(GMath.Q q1) {
            return new GMath.Q(
                    this.x * q1.w + this.w * q1.x + this.y * q1.z - this.z * q1.y,
                    this.y * q1.w + this.w * q1.y + this.z * q1.x - this.x * q1.z,
                    this.z * q1.w + this.w * q1.z + this.x * q1.y - this.y * q1.x,
                    this.w * q1.w - this.x * q1.x - this.y * q1.y - this.z * q1.z);
        }

        public GMath.Q norm() {
            double d =
                    Math.sqrt(
                            this.x * this.x + this.y * this.y + this.z * this.z + this.w * this.w);
            return d == 0.0
                    ? this.set(0.0, 0.0, 0.0, 1.0)
                    : this.set(this.x / d, this.y / d, this.z / d, this.w / d);
        }

        public static GMath.Q yxz(double d, double e, double f) {
            double g = Math.cos(d / 2.0);
            double h = Math.cos(e / 2.0);
            double i = Math.cos(f / 2.0);
            double j = Math.sin(d / 2.0);
            double k = Math.sin(e / 2.0);
            double l = Math.sin(f / 2.0);
            return new GMath.Q(
                    j * h * i + g * k * l,
                    g * k * i - j * h * l,
                    g * h * l - j * k * i,
                    g * h * i + j * k * l);
        }

        public static GMath.Q xyz(double d, double e, double f) {
            double g = Math.cos(d / 2.0);
            double h = Math.cos(e / 2.0);
            double i = Math.cos(f / 2.0);
            double j = Math.sin(d / 2.0);
            double k = Math.sin(e / 2.0);
            double l = Math.sin(f / 2.0);
            return new GMath.Q(
                    j * h * i + g * k * l,
                    g * k * i - j * h * l,
                    g * h * l + j * k * i,
                    g * h * i - j * k * l);
        }

        public static GMath.Q axis(GMath.V v, double d) {
            double e = Math.sin(d / 2.0);
            return new GMath.Q(v.x * e, v.y * e, v.z * e, Math.cos(d / 2.0));
        }

        public static GMath.Q between(GMath.V v, GMath.V v1) {
            double d = v.dot(v1) + 1.0;
            if (d < 2.220446E-16F) {
                return (Math.abs(v.x) > Math.abs(v.z)
                                ? new GMath.Q(-v.y, v.x, 0.0, 0.0)
                                : new GMath.Q(0.0, -v.z, v.y, 0.0))
                        .norm();
            }

            GMath.V v2 = v.cross(v1);
            return new GMath.Q(v2.x, v2.y, v2.z, d).norm();
        }

        public GMath.Q slerp(GMath.Q q1, double d) {
            if (d == 0.0) {
                return this;
            }

            if (d == 1.0) {
                return this.set(q1);
            }

            double e = this.w * q1.w + this.x * q1.x + this.y * q1.y + this.z * q1.z;
            double f = e < 0.0 ? -1.0 : 1.0;
            e *= f;
            double g = q1.x * f;
            double h = q1.y * f;
            double i = q1.z * f;
            double j = q1.w * f;
            if (e >= 1.0) {
                return this;
            }

            double k = 1.0 - e * e;
            if (k <= 2.220446E-16F) {
                return this.set(
                                this.x * (1.0 - d) + g * d,
                                this.y * (1.0 - d) + h * d,
                                this.z * (1.0 - d) + i * d,
                                this.w * (1.0 - d) + j * d)
                        .norm();
            }

            double l = Math.sqrt(k);
            double m = Math.atan2(l, e);
            double n = Math.sin((1.0 - d) * m) / l;
            double o = Math.sin(d * m) / l;
            return this.set(
                    this.x * n + g * o, this.y * n + h * o, this.z * n + i * o, this.w * n + j * o);
        }

        public static GMath.Q of(GMath.M m) {
            double[] d = m.e;
            double e = Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]);
            double f = Math.sqrt(d[4] * d[4] + d[5] * d[5] + d[6] * d[6]);
            double g = Math.sqrt(d[8] * d[8] + d[9] * d[9] + d[10] * d[10]);
            if (m.det() < 0.0) {
                e = -e;
            }

            return basis(
                    new GMath.V(d[0] / e, d[1] / e, d[2] / e),
                    new GMath.V(d[4] / f, d[5] / f, d[6] / f),
                    new GMath.V(d[8] / g, d[9] / g, d[10] / g));
        }

        public static GMath.Q basis(GMath.V v, GMath.V v1, GMath.V v2) {
            double d = v.x;
            double e = v.y;
            double f = v.z;
            double g = v1.x;
            double h = v1.y;
            double i = v1.z;
            double j = v2.x;
            double k = v2.y;
            double l = v2.z;
            double m = d + h + l;
            if (m > 0.0) {
                double q = 0.5 / Math.sqrt(m + 1.0);
                return new GMath.Q((i - k) * q, (j - f) * q, (e - g) * q, 0.25 / q);
            } else if (d > h && d > l) {
                double p = 2.0 * Math.sqrt(1.0 + d - h - l);
                return new GMath.Q(0.25 * p, (g + e) / p, (j + f) / p, (i - k) / p);
            } else if (h > l) {
                double o = 2.0 * Math.sqrt(1.0 + h - d - l);
                return new GMath.Q((g + e) / o, 0.25 * o, (k + i) / o, (j - f) / o);
            } else {
                double n = 2.0 * Math.sqrt(1.0 + l - d - h);
                return new GMath.Q((j + f) / n, (k + i) / n, 0.25 * n, (e - g) / n);
            }
        }
    }

    public static final class V {
        public double x;
        public double y;
        public double z;

        public V() {}

        public V(double d, double e, double f) {
            this.x = d;
            this.y = e;
            this.z = f;
        }

        public GMath.V set(double d, double e, double f) {
            this.x = d;
            this.y = e;
            this.z = f;
            return this;
        }

        public GMath.V set(GMath.V v1) {
            return this.set(v1.x, v1.y, v1.z);
        }

        public GMath.V copy() {
            return new GMath.V(this.x, this.y, this.z);
        }

        public GMath.V add(GMath.V v1) {
            this.x = this.x + v1.x;
            this.y = this.y + v1.y;
            this.z = this.z + v1.z;
            return this;
        }

        public GMath.V add(GMath.V v1, double d) {
            this.x = this.x + v1.x * d;
            this.y = this.y + v1.y * d;
            this.z = this.z + v1.z * d;
            return this;
        }

        public GMath.V sub(GMath.V v1) {
            this.x = this.x - v1.x;
            this.y = this.y - v1.y;
            this.z = this.z - v1.z;
            return this;
        }

        public GMath.V mul(double d) {
            this.x *= d;
            this.y *= d;
            this.z *= d;
            return this;
        }

        public double dot(GMath.V v1) {
            return this.x * v1.x + this.y * v1.y + this.z * v1.z;
        }

        public double length() {
            return Math.sqrt(this.dot(this));
        }

        public double distance(GMath.V v1) {
            double d = this.x - v1.x;
            double e = this.y - v1.y;
            double f = this.z - v1.z;
            return Math.sqrt(d * d + e * e + f * f);
        }

        public GMath.V norm() {
            double d = this.length();
            return d == 0.0 ? this : this.mul(1.0 / d);
        }

        public GMath.V cross(GMath.V v1) {
            return new GMath.V(
                    this.y * v1.z - this.z * v1.y,
                    this.z * v1.x - this.x * v1.z,
                    this.x * v1.y - this.y * v1.x);
        }

        public GMath.V lerp(GMath.V v1, double d) {
            this.x = this.x + (v1.x - this.x) * d;
            this.y = this.y + (v1.y - this.y) * d;
            this.z = this.z + (v1.z - this.z) * d;
            return this;
        }

        public GMath.V rot(GMath.Q q) {
            double d = 2.0 * (q.y * this.z - q.z * this.y);
            double e = 2.0 * (q.z * this.x - q.x * this.z);
            double f = 2.0 * (q.x * this.y - q.y * this.x);
            return this.set(
                    this.x + q.w * d + q.y * f - q.z * e,
                    this.y + q.w * e + q.z * d - q.x * f,
                    this.z + q.w * f + q.x * e - q.y * d);
        }

        public GMath.V at(GMath.M m) {
            double[] d = m.e;
            return this.set(
                    d[0] * this.x + d[4] * this.y + d[8] * this.z + d[12],
                    d[1] * this.x + d[5] * this.y + d[9] * this.z + d[13],
                    d[2] * this.x + d[6] * this.y + d[10] * this.z + d[14]);
        }
    }
}
