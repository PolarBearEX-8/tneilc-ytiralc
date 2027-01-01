package dev.clarity.modules.visual.cosmetics;

import java.nio.charset.StandardCharsets;
import java.util.function.BiConsumer;
import java.util.function.DoubleUnaryOperator;

public final class Prim {
    private static final double TAU = Math.PI * 2;

    private Prim() {}

    public static Prim.Shade solid(int i) {
        return (d, e) -> i;
    }

    public static Prim.Shade byV(int i, int j) {
        return (e, d) -> Col.mix(i, j, d);
    }

    public static Prim.Shade byUloop(int i, int j) {
        return (d, e) -> Col.mix(i, j, 1.0 - Math.abs(2.0 * d - 1.0));
    }

    public static double[] P(double d, double e, double f) {
        return new double[] {d, e, f};
    }

    public static double[] lerp(double[] d, double[] e, double f) {
        return new double[] {
            d[0] + (e[0] - d[0]) * f, d[1] + (e[1] - d[1]) * f, d[2] + (e[2] - d[2]) * f
        };
    }

    public static double[] add(double[] d, double e, double f, double g) {
        return new double[] {d[0] + e, d[1] + f, d[2] + g};
    }

    public static double[] bez(double[] d, double[] e, double[] f, double g) {
        double h = 1.0 - g;
        return new double[] {
            h * h * d[0] + 2.0 * h * g * e[0] + g * g * f[0],
            h * h * d[1] + 2.0 * h * g * e[1] + g * g * f[1],
            h * h * d[2] + 2.0 * h * g * e[2] + g * g * f[2]
        };
    }

    public static double sm(double d) {
        d = Col.clamp01(d);
        return d * d * (3.0 - 2.0 * d);
    }

    public static double rnd(int i) {
        long l = i * -7046029254386353131L;
        l ^= l >>> 29;
        l *= -4658895280553007687L;
        l ^= l >>> 32;
        return (l & 16777215L) / 1.6777216E7;
    }

    public static double[] sub(double[] d, double[] e) {
        return new double[] {d[0] - e[0], d[1] - e[1], d[2] - e[2]};
    }

    public static double dot(double[] d, double[] e) {
        return d[0] * e[0] + d[1] * e[1] + d[2] * e[2];
    }

    public static double[] cross(double[] d, double[] e) {
        return new double[] {
            d[1] * e[2] - d[2] * e[1], d[2] * e[0] - d[0] * e[2], d[0] * e[1] - d[1] * e[0]
        };
    }

    public static double[] unit(double[] d) {
        double e = Math.sqrt(dot(d, d));
        return e < 1.0E-12
                ? new double[] {0.0, 1.0, 0.0}
                : new double[] {d[0] / e, d[1] / e, d[2] / e};
    }

    private static double[] madd(double[] d, double[] e, double f, double[] g, double h) {
        return new double[] {
            d[0] + e[0] * f + g[0] * h, d[1] + e[1] * f + g[1] * h, d[2] + e[2] * f + g[2] * h
        };
    }

    private static double[][] perp(double[] d) {
        double[] e =
                Math.abs(d[1]) < 0.9 ? new double[] {0.0, 1.0, 0.0} : new double[] {1.0, 0.0, 0.0};
        double[] f = unit(cross(d, e));
        return new double[][] {f, cross(d, f)};
    }

    public static void ring(
            Builder builder, double d, double e, double f, int i, Prim.Shade shade) {
        for (int j = 0; j < i; j++) {
            double g = (double) j / i;
            double h = (double) (j + 1) / i;
            double k = g * (Math.PI * 2);
            double l = h * (Math.PI * 2);
            double m = Math.cos(k);
            double n = Math.sin(k);
            double o = Math.cos(l);
            double p = Math.sin(l);
            builder.quad(
                    P(e * m, d, e * n),
                    P(f * m, d, f * n),
                    P(f * o, d, f * p),
                    P(e * o, d, e * p),
                    shade.at(g, 0.0),
                    shade.at(g, 1.0),
                    shade.at(h, 1.0),
                    shade.at(h, 0.0));
        }
    }

    public static void disc(Builder builder, double d, double e, int i, Prim.Shade shade) {
        double[] f = P(0.0, d, 0.0);

        for (int j = 0; j < i; j++) {
            double g = (double) j / i;
            double h = (double) (j + 1) / i;
            builder.tri(
                    f,
                    P(e * Math.cos(g * (Math.PI * 2)), d, e * Math.sin(g * (Math.PI * 2))),
                    P(e * Math.cos(h * (Math.PI * 2)), d, e * Math.sin(h * (Math.PI * 2))),
                    shade.at(g, 0.0),
                    shade.at(g, 1.0),
                    shade.at(h, 1.0));
        }
    }

    public static void star(
            Builder builder, double d, int i, double e, double f, double g, Prim.Shade shade) {
        int j = i * 2;
        double[] h = P(0.0, d, 0.0);

        for (int k = 0; k < j; k++) {
            double l = g + Math.PI * k / i;
            double m = g + Math.PI * (k + 1) / i;
            double n = k % 2 == 0 ? e : f;
            double o = (k + 1) % 2 == 0 ? e : f;
            builder.tri(
                    h,
                    P(n * Math.cos(l), d, n * Math.sin(l)),
                    P(o * Math.cos(m), d, o * Math.sin(m)),
                    shade.at((double) k / j, 0.0),
                    shade.at((double) k / j, n / e),
                    shade.at((double) (k + 1) / j, o / e));
        }
    }

    public static void cone(
            Builder builder, double d, double e, double f, int i, Prim.Shade shade, boolean bl) {
        double[] g = P(0.0, d + f, 0.0);
        double[] h = P(0.0, d, 0.0);

        for (int j = 0; j < i; j++) {
            double k = (double) j / i;
            double l = (double) (j + 1) / i;
            double m = (k + l) * 0.5;
            double[] n = P(e * Math.cos(k * (Math.PI * 2)), d, e * Math.sin(k * (Math.PI * 2)));
            double[] o = P(e * Math.cos(l * (Math.PI * 2)), d, e * Math.sin(l * (Math.PI * 2)));
            builder.tri(n, o, g, shade.at(k, 0.0), shade.at(l, 0.0), shade.at(m, 1.0));
            if (bl) {
                builder.tri(h, o, n, shade.at(m, 0.0), shade.at(l, 0.0), shade.at(k, 0.0));
            }
        }
    }

    public static void cylinder(
            Builder builder,
            double d,
            double e,
            double f,
            double g,
            int i,
            Prim.Shade shade,
            boolean bl,
            boolean bl1) {
        for (int j = 0; j < i; j++) {
            double h = (double) j / i;
            double k = (double) (j + 1) / i;
            double l = (h + k) * 0.5;
            double m = Math.cos(h * (Math.PI * 2));
            double n = Math.sin(h * (Math.PI * 2));
            double o = Math.cos(k * (Math.PI * 2));
            double p = Math.sin(k * (Math.PI * 2));
            builder.quad(
                    P(f * m, d, f * n),
                    P(f * o, d, f * p),
                    P(g * o, e, g * p),
                    P(g * m, e, g * n),
                    shade.at(h, 0.0),
                    shade.at(k, 0.0),
                    shade.at(k, 1.0),
                    shade.at(h, 1.0));
            if (bl && f > 1.0E-9) {
                builder.tri(
                        P(0.0, d, 0.0),
                        P(f * o, d, f * p),
                        P(f * m, d, f * n),
                        shade.at(l, 0.0),
                        shade.at(k, 0.0),
                        shade.at(h, 0.0));
            }

            if (bl1 && g > 1.0E-9) {
                builder.tri(
                        P(0.0, e, 0.0),
                        P(g * m, e, g * n),
                        P(g * o, e, g * p),
                        shade.at(l, 1.0),
                        shade.at(h, 1.0),
                        shade.at(k, 1.0));
            }
        }
    }

    public static void torus(
            Builder builder, double d, double e, double f, int i, int j, Prim.Shade shade) {
        for (int k = 0; k < i; k++) {
            double g = (double) k / i;
            double h = (double) (k + 1) / i;
            double l = Math.cos(g * (Math.PI * 2));
            double m = Math.sin(g * (Math.PI * 2));
            double n = Math.cos(h * (Math.PI * 2));
            double o = Math.sin(h * (Math.PI * 2));

            for (int p = 0; p < j; p++) {
                double q = (double) p / j;
                double r = (double) (p + 1) / j;
                double s = e + f * Math.cos(q * (Math.PI * 2));
                double t = d + f * Math.sin(q * (Math.PI * 2));
                double u = e + f * Math.cos(r * (Math.PI * 2));
                double v = d + f * Math.sin(r * (Math.PI * 2));
                builder.quad(
                        P(s * l, t, s * m),
                        P(s * n, t, s * o),
                        P(u * n, v, u * o),
                        P(u * l, v, u * m),
                        shade.at(g, q),
                        shade.at(h, q),
                        shade.at(h, r),
                        shade.at(g, r));
            }
        }
    }

    public static void sphere(
            Builder builder,
            double d,
            double e,
            double f,
            double g,
            int i,
            int j,
            Prim.Shade shade) {
        ellipsoid(builder, d, e, f, g, g, g, i, j, shade);
    }

    public static void ellipsoid(
            Builder builder,
            double d,
            double e,
            double f,
            double g,
            double h,
            double i,
            int j,
            int k,
            Prim.Shade shade) {
        for (int l = 0; l < k; l++) {
            double m = (double) l / k;
            double n = (double) (l + 1) / k;
            double o = (-Math.PI / 2) + Math.PI * m;
            double p = (-Math.PI / 2) + Math.PI * n;
            double q = Math.cos(o);
            double r = Math.sin(o);
            double s = Math.cos(p);
            double t = Math.sin(p);

            for (int u = 0; u < j; u++) {
                double v = (double) u / j;
                double w = (double) (u + 1) / j;
                double x = Math.cos(v * (Math.PI * 2));
                double y = Math.sin(v * (Math.PI * 2));
                double z = Math.cos(w * (Math.PI * 2));
                double ba = Math.sin(w * (Math.PI * 2));
                builder.quad(
                        P(d + g * q * x, e + h * r, f + i * q * y),
                        P(d + g * q * z, e + h * r, f + i * q * ba),
                        P(d + g * s * z, e + h * t, f + i * s * ba),
                        P(d + g * s * x, e + h * t, f + i * s * y),
                        shade.at(v, m),
                        shade.at(w, m),
                        shade.at(w, n),
                        shade.at(v, n));
            }
        }
    }

    public static void prism(
            Builder builder,
            double d,
            double e,
            double f,
            int i,
            double g,
            Prim.Shade shade,
            boolean bl) {
        for (int j = 0; j < i; j++) {
            double h = (double) j / i;
            double k = (double) (j + 1) / i;
            double l = (h + k) * 0.5;
            double m = g + h * (Math.PI * 2);
            double n = g + k * (Math.PI * 2);
            double o = facet(g + l * (Math.PI * 2));
            double p = Math.cos(m);
            double q = Math.sin(m);
            double r = Math.cos(n);
            double s = Math.sin(n);
            builder.quad(
                    P(f * p, d, f * q),
                    P(f * r, d, f * s),
                    P(f * r, e, f * s),
                    P(f * p, e, f * q),
                    Col.shade(shade.at(l, 0.0), o),
                    Col.shade(shade.at(l, 0.0), o),
                    Col.shade(shade.at(l, 1.0), o),
                    Col.shade(shade.at(l, 1.0), o));
            if (bl) {
                builder.tri(
                        P(0.0, d, 0.0),
                        P(f * r, d, f * s),
                        P(f * p, d, f * q),
                        Col.shade(shade.at(l, 0.0), 0.7),
                        Col.shade(shade.at(l, 0.0), 0.7),
                        Col.shade(shade.at(l, 0.0), 0.7));
                builder.tri(
                        P(0.0, e, 0.0),
                        P(f * p, e, f * q),
                        P(f * r, e, f * s),
                        Col.shade(shade.at(l, 1.0), 1.1),
                        Col.shade(shade.at(l, 1.0), 1.1),
                        Col.shade(shade.at(l, 1.0), 1.1));
            }
        }
    }

    public static void box(
            Builder builder,
            double d,
            double e,
            double f,
            double g,
            double h,
            double i,
            int j,
            int k) {
        double[][] l =
                new double[][] {
                    {d, e, f}, {g, e, f}, {g, h, f}, {d, h, f}, {d, e, i}, {g, e, i}, {g, h, i},
                    {d, h, i}
                };
        int[][] m = new int[][] {{0, 1, 2, 3}, {5, 4, 7, 6}, {4, 0, 3, 7}, {1, 5, 6, 2}};
        double[] n = new double[] {0.8, 0.8, 0.9, 0.9};

        for (int o = 0; o < 4; o++) {
            int[] p = m[o];
            int q = Col.shade(j, n[o]);
            int r = Col.shade(k, n[o]);
            builder.quad(l[p[0]], l[p[1]], l[p[2]], l[p[3]], q, q, r, r);
        }

        int s = Col.shade(k, 1.1);
        int t = Col.shade(j, 0.6);
        builder.quad(l[3], l[2], l[6], l[7], s);
        builder.quad(l[0], l[4], l[5], l[1], t);
    }

    public static void taperedTube(
            Builder builder,
            double[] d,
            double[] e,
            double f,
            double g,
            int i,
            Prim.Shade shade,
            boolean bl) {
        double[] h = unit(sub(e, d));
        double[][] j = perp(h);

        for (int k = 0; k < i; k++) {
            double l = (double) k / i;
            double m = (double) (k + 1) / i;
            double n = (l + m) * 0.5;
            double o = Math.cos(l * (Math.PI * 2));
            double p = Math.sin(l * (Math.PI * 2));
            double q = Math.cos(m * (Math.PI * 2));
            double r = Math.sin(m * (Math.PI * 2));
            double[] s = madd(d, j[0], f * o, j[1], f * p);
            double[] t = madd(d, j[0], f * q, j[1], f * r);
            double[] u = madd(e, j[0], g * o, j[1], g * p);
            double[] v = madd(e, j[0], g * q, j[1], g * r);
            builder.quad(
                    s,
                    t,
                    v,
                    u,
                    shade.at(l, 0.0),
                    shade.at(m, 0.0),
                    shade.at(m, 1.0),
                    shade.at(l, 1.0));
            if (bl && f > 1.0E-9) {
                builder.tri(d, t, s, shade.at(n, 0.0), shade.at(m, 0.0), shade.at(l, 0.0));
            }

            if (bl && g > 1.0E-9) {
                builder.tri(e, u, v, shade.at(n, 1.0), shade.at(l, 1.0), shade.at(m, 1.0));
            }
        }
    }

    public static void spike(
            Builder builder, double[] d, double[] e, double f, int i, Prim.Shade shade) {
        double[][] g = perp(unit(sub(e, d)));

        for (int j = 0; j < i; j++) {
            double h = (double) j / i;
            double k = (double) (j + 1) / i;
            double l = (h + k) * 0.5;
            double m = facet(l * (Math.PI * 2));
            double[] n =
                    madd(
                            d,
                            g[0],
                            f * Math.cos(h * (Math.PI * 2)),
                            g[1],
                            f * Math.sin(h * (Math.PI * 2)));
            double[] o =
                    madd(
                            d,
                            g[0],
                            f * Math.cos(k * (Math.PI * 2)),
                            g[1],
                            f * Math.sin(k * (Math.PI * 2)));
            builder.tri(
                    n,
                    o,
                    e,
                    Col.shade(shade.at(l, 0.0), m),
                    Col.shade(shade.at(l, 0.0), m),
                    Col.shade(shade.at(l, 1.0), m));
        }
    }

    public static void ribbon(
            Builder builder, double[][] d, double e, double f, double[] g, Prim.Shade shade) {
        int i = d.length;
        if (i >= 2) {
            double[][] h = new double[i][];
            double[][] j = new double[i][];

            for (int k = 0; k < i; k++) {
                double[] l = unit(sub(d[Math.min(k + 1, i - 1)], d[Math.max(k - 1, 0)]));
                double[] m =
                        sub(g, new double[] {l[0] * dot(g, l), l[1] * dot(g, l), l[2] * dot(g, l)});
                m = dot(m, m) < 1.0E-10 ? perp(l)[0] : unit(m);
                double n = (e + (f - e) * k / (i - 1.0)) * 0.5;
                h[k] = madd(d[k], m, n, m, 0.0);
                j[k] = madd(d[k], m, -n, m, 0.0);
            }

            for (int o = 0; o < i - 1; o++) {
                double p = o / (i - 1.0);
                double q = (o + 1) / (i - 1.0);
                builder.quad(
                        h[o],
                        j[o],
                        j[o + 1],
                        h[o + 1],
                        shade.at(0.0, p),
                        shade.at(1.0, p),
                        shade.at(1.0, q),
                        shade.at(0.0, q));
            }
        }
    }

    public static double[][] bezier(int i, double[]... d) {
        if (d.length != 3 && d.length != 4) {
            throw new IllegalArgumentException("3 or 4 control points");
        }

        double[][] e = new double[i + 1][];

        for (int j = 0; j <= i; j++) {
            double f = (double) j / i;
            double g = 1.0 - f;
            e[j] =
                    d.length == 3
                            ? bez(d[0], d[1], d[2], f)
                            : new double[] {
                                g * g * g * d[0][0]
                                        + 3.0 * g * g * f * d[1][0]
                                        + 3.0 * g * f * f * d[2][0]
                                        + f * f * f * d[3][0],
                                g * g * g * d[0][1]
                                        + 3.0 * g * g * f * d[1][1]
                                        + 3.0 * g * f * f * d[2][1]
                                        + f * f * f * d[3][1],
                                g * g * g * d[0][2]
                                        + 3.0 * g * g * f * d[1][2]
                                        + 3.0 * g * f * f * d[2][2]
                                        + f * f * f * d[3][2]
                            };
        }

        return e;
    }

    public static double[] tangent(double[][] d, int i) {
        return unit(sub(d[Math.min(i + 1, d.length - 1)], d[Math.max(i - 1, 0)]));
    }

    public static void tube(
            Builder builder,
            double[][] d,
            DoubleUnaryOperator doubleUnaryOperator,
            int i,
            Prim.Shade shade,
            boolean bl,
            boolean bl1) {
        int j = d.length;
        if (j >= 2) {
            double[][] e = new double[j][];
            double[][] f = new double[j][];
            double[] g = perp(tangent(d, 0))[0];

            for (int k = 0; k < j; k++) {
                double[] h = tangent(d, k);
                double l = dot(g, h);
                g = unit(new double[] {g[0] - h[0] * l, g[1] - h[1] * l, g[2] - h[2] * l});
                e[k] = g;
                f[k] = cross(h, g);
            }

            for (int w = 0; w < j - 1; w++) {
                double x = w / (j - 1.0);
                double m = (w + 1) / (j - 1.0);
                double n = doubleUnaryOperator.applyAsDouble(x);
                double o = doubleUnaryOperator.applyAsDouble(m);

                for (int p = 0; p < i; p++) {
                    double q = (double) p / i;
                    double r = (double) (p + 1) / i;
                    double s = Math.cos(q * (Math.PI * 2));
                    double t = Math.sin(q * (Math.PI * 2));
                    double u = Math.cos(r * (Math.PI * 2));
                    double v = Math.sin(r * (Math.PI * 2));
                    builder.quad(
                            madd(d[w], e[w], n * s, f[w], n * t),
                            madd(d[w], e[w], n * u, f[w], n * v),
                            madd(d[w + 1], e[w + 1], o * u, f[w + 1], o * v),
                            madd(d[w + 1], e[w + 1], o * s, f[w + 1], o * t),
                            shade.at(q, x),
                            shade.at(r, x),
                            shade.at(r, m),
                            shade.at(q, m));
                }
            }

            if (bl) {
                tubeCap(
                        builder,
                        d[0],
                        e[0],
                        f[0],
                        doubleUnaryOperator.applyAsDouble(0.0),
                        i,
                        shade,
                        0.0);
            }

            if (bl1) {
                tubeCap(
                        builder,
                        d[j - 1],
                        e[j - 1],
                        f[j - 1],
                        doubleUnaryOperator.applyAsDouble(1.0),
                        i,
                        shade,
                        1.0);
            }
        }
    }

    private static void tubeCap(
            Builder builder,
            double[] d,
            double[] e,
            double[] f,
            double g,
            int i,
            Prim.Shade shade,
            double h) {
        if (!(g < 1.0E-9)) {
            for (int j = 0; j < i; j++) {
                double k = (double) j / i;
                double l = (double) (j + 1) / i;
                builder.tri(
                        d,
                        madd(
                                d,
                                e,
                                g * Math.cos(k * (Math.PI * 2)),
                                f,
                                g * Math.sin(k * (Math.PI * 2))),
                        madd(
                                d,
                                e,
                                g * Math.cos(l * (Math.PI * 2)),
                                f,
                                g * Math.sin(l * (Math.PI * 2))),
                        shade.at((k + l) * 0.5, h),
                        shade.at(k, h),
                        shade.at(l, h));
            }
        }
    }

    public static void taperedTube(
            Builder builder,
            double[][] d,
            double e,
            double f,
            int i,
            Prim.Shade shade,
            boolean bl) {
        tube(builder, d, j -> e + (f - e) * j, i, shade, bl, bl);
    }

    public static void flatTube(
            Builder builder,
            double[][] d,
            double[] e,
            DoubleUnaryOperator doubleUnaryOperator,
            DoubleUnaryOperator doubleUnaryOperator1,
            DoubleUnaryOperator doubleUnaryOperator2,
            int i,
            Prim.Shade shade) {
        int j = d.length;
        if (j >= 2) {
            double[][] f = new double[j][];
            double[][] g = new double[j][];

            for (int k = 0; k < j; k++) {
                double[] h = tangent(d, k);
                double l = dot(e, h);
                double[] n = new double[] {e[0] - h[0] * l, e[1] - h[1] * l, e[2] - h[2] * l};
                f[k] = dot(n, n) < 1.0E-10 ? perp(h)[0] : unit(n);
                g[k] = cross(f[k], h);
            }

            for (int bb = 0; bb < j - 1; bb++) {
                double bc = bb / (j - 1.0);
                double m = (bb + 1) / (j - 1.0);
                double o = doubleUnaryOperator.applyAsDouble(bc);
                double p = doubleUnaryOperator1.applyAsDouble(bc);
                double q = doubleUnaryOperator2.applyAsDouble(bc);
                double r = doubleUnaryOperator.applyAsDouble(m);
                double s = doubleUnaryOperator1.applyAsDouble(m);
                double t = doubleUnaryOperator2.applyAsDouble(m);

                for (int u = 0; u < i; u++) {
                    double v = (double) u / i;
                    double w = (double) (u + 1) / i;
                    double x = Math.cos(v * (Math.PI * 2));
                    double y = Math.sin(v * (Math.PI * 2));
                    double z = Math.cos(w * (Math.PI * 2));
                    double ba = Math.sin(w * (Math.PI * 2));
                    builder.quad(
                            madd(madd(d[bb], g[bb], q, g[bb], 0.0), f[bb], o * x, g[bb], p * y),
                            madd(madd(d[bb], g[bb], q, g[bb], 0.0), f[bb], o * z, g[bb], p * ba),
                            madd(
                                    madd(d[bb + 1], g[bb + 1], t, g[bb + 1], 0.0),
                                    f[bb + 1],
                                    r * z,
                                    g[bb + 1],
                                    s * ba),
                            madd(
                                    madd(d[bb + 1], g[bb + 1], t, g[bb + 1], 0.0),
                                    f[bb + 1],
                                    r * x,
                                    g[bb + 1],
                                    s * y),
                            shade.at(v, bc),
                            shade.at(w, bc),
                            shade.at(w, m),
                            shade.at(v, m));
                }
            }
        }
    }

    public static void flatTube(
            Builder builder,
            double[][] d,
            double[] e,
            DoubleUnaryOperator doubleUnaryOperator,
            DoubleUnaryOperator doubleUnaryOperator1,
            int i,
            Prim.Shade shade) {
        flatTube(builder, d, e, doubleUnaryOperator, doubleUnaryOperator1, f -> 0.0, i, shade);
    }

    public static void spiralCone(
            Builder builder,
            double d,
            double e,
            double f,
            int i,
            double g,
            double h,
            int j,
            int k,
            Prim.Shade shade) {
        for (int l = 0; l < j; l++) {
            double m = (double) l / j;
            double n = (double) (l + 1) / j;

            for (int o = 0; o < k; o++) {
                double p = (double) o / k;
                double q = (double) (o + 1) / k;
                builder.quad(
                        spiralPt(d, e, f, i, g, h, p, m),
                        spiralPt(d, e, f, i, g, h, q, m),
                        spiralPt(d, e, f, i, g, h, q, n),
                        spiralPt(d, e, f, i, g, h, p, n),
                        shade.at(p, m),
                        shade.at(q, m),
                        shade.at(q, n),
                        shade.at(p, n));
            }
        }
    }

    private static double[] spiralPt(
            double d, double e, double f, int i, double g, double h, double j, double k) {
        double l =
                e * (1.0 - k) * (1.0 + h * Math.cos(i * j * (Math.PI * 2) - g * (Math.PI * 2) * k));
        return P(l * Math.cos(j * (Math.PI * 2)), d + f * k, l * Math.sin(j * (Math.PI * 2)));
    }

    public static void branch(
            Builder builder,
            Prim.BranchSpec branchSpec,
            double[] d,
            double[] e,
            double f,
            double g,
            Prim.BranchShade branchShade) {
        limb(builder, branchSpec, d, unit(e), f, g, 0, 1, branchShade);
    }

    private static void limb(
            Builder builder,
            Prim.BranchSpec branchSpec,
            double[] d,
            double[] e,
            double f,
            double g,
            int i,
            int j,
            Prim.BranchShade branchShade) {
        int k = i == 0 ? branchSpec.steps : branchSpec.childSteps;
        double h = f / k;
        double[][] l = new double[k + 1][];
        double[][] m = new double[k + 1][];
        l[0] = d;
        m[0] = e;
        double[] n = e;

        for (int o = 1; o <= k; o++) {
            n =
                    unit(
                            new double[] {
                                n[0] + branchSpec.bendDir[0] * branchSpec.bend * h,
                                n[1] + branchSpec.bendDir[1] * branchSpec.bend * h,
                                n[2] + branchSpec.bendDir[2] * branchSpec.bend * h
                            });
            m[o] = n;
            l[o] = madd(l[o - 1], n, h, n, 0.0);
        }

        double be = g * branchSpec.taper;
        int p = Math.max(3, branchSpec.sides - i);
        tube(
                builder,
                l,
                bi -> g + (be - g) * bi,
                p,
                (bh, bi) -> branchShade.at(i, bh, bi),
                false,
                true);
        boolean bl = i < branchSpec.maxDepth;
        double[] q = m[k];
        if (bl) {
            for (int r = 0; r < branchSpec.tines; r++) {
                double s =
                        branchSpec.tines == 1
                                ? (branchSpec.tineFrom + branchSpec.tineTo) * 0.5
                                : branchSpec.tineFrom
                                        + (branchSpec.tineTo - branchSpec.tineFrom)
                                                * r
                                                / (branchSpec.tines - 1.0);
                double u = s * k;
                int v = Math.min((int) u, k - 1);
                double w = u - v;
                double[] x = lerp(l[v], l[v + 1], w);
                double[] y = unit(lerp(m[v], m[v + 1], w));
                double[][] z = sideBasis(y, branchSpec.sideRef);
                double ba = branchSpec.jitter * (rnd(branchSpec.seed * 977 + j * 31 + r * 7) - 0.5);
                double bb = branchSpec.phases[(r + j) % branchSpec.phases.length] + ba * 2.0;
                double[] bc =
                        unit(
                                madd(
                                        madd(
                                                new double[3],
                                                y,
                                                Math.cos(branchSpec.spread),
                                                z[0],
                                                Math.sin(branchSpec.spread) * Math.cos(bb)),
                                        z[1],
                                        Math.sin(branchSpec.spread) * Math.sin(bb),
                                        z[1],
                                        0.0));
                double bd = f * branchSpec.childLen * (1.0 + ba * 1.2);
                limb(
                        builder,
                        branchSpec,
                        x,
                        bc,
                        bd,
                        (g + (be - g) * s) * branchSpec.childRadius,
                        i + 1,
                        j * 8 + r + 1,
                        branchShade);
            }

            if (branchSpec.forkTip) {
                double[][] bf = sideBasis(q, branchSpec.sideRef);

                for (int b = -1; b <= 1; b += 2) {
                    double[] t =
                            unit(
                                    madd(
                                            new double[3],
                                            q,
                                            Math.cos(branchSpec.tipSpread),
                                            bf[1],
                                            b * Math.sin(branchSpec.tipSpread)));
                    limb(
                            builder,
                            branchSpec,
                            l[k],
                            t,
                            f * branchSpec.childLen * 0.9,
                            be * 0.95,
                            i + 1,
                            j * 8 + 6 + (b + 1) / 2,
                            branchShade);
                }
            }
        }

        if ((!bl || !branchSpec.forkTip) && branchSpec.onTip != null) {
            branchSpec.onTip.accept(l[k], i);
        }
    }

    private static double[][] sideBasis(double[] d, double[] e) {
        double f = dot(e, d);
        double[] g = new double[] {e[0] - d[0] * f, e[1] - d[1] * f, e[2] - d[2] * f};
        g = dot(g, g) < 1.0E-10 ? perp(d)[0] : unit(g);
        return new double[][] {g, cross(d, g)};
    }

    private static double facet(double d) {
        return 0.78 + 0.22 * Math.cos(d - 0.8);
    }

    @FunctionalInterface
    public interface BranchShade {
        int at(int i, double d, double e);
    }

    public static final class BranchSpec {
        public int maxDepth = 1;
        public int tines = 3;
        public int steps = 6;
        public int childSteps = 4;
        public int sides = 5;
        public int seed = 1;
        public double tineFrom = 0.3;
        public double tineTo = 0.85;
        public double spread = 0.9;
        public double childLen = 0.55;
        public double childRadius = 0.72;
        public double taper = 0.3;
        public double bend = 0.0;
        public double tipSpread = 0.5;
        public double jitter = 0.0;
        public double[] bendDir = new double[] {0.0, 0.0, 0.0};
        public double[] sideRef = new double[] {0.0, 0.0, 1.0};
        public double[] phases = new double[] {0.0};
        public boolean forkTip = false;
        public BiConsumer<double[], Integer> onTip = null;
    }

    @FunctionalInterface
    public interface Shade {
        int at(double d, double e);
    }
}
