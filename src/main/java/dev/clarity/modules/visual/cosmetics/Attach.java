package dev.clarity.modules.visual.cosmetics;

import java.nio.charset.StandardCharsets;

public enum Attach {
    HEAD,
    BACK,
    FEET,
    CENTER,
    HAND;

    public static final double HEAD_HALF = 0.234;
    public static final double NECK_TO_EYE = 0.214;
    public static final double HEAD_TOP = 0.234;
    public static final double EYE_STAND = 1.62;
    public static final double EYE_SNEAK = 1.27;
    public static final double EYE_PRONE = 0.4;
    public static final double BACK_OFFSET = 0.14;
    public static final double BACK_HEIGHT = 0.8;

    public Attach.Frame frame(Attach.Subject subject) {
        return switch (this) {
            case HEAD -> head(subject);
            case BACK -> back(subject);
            case FEET -> upright(subject, subject.x(), subject.y(), subject.z());
            case CENTER ->
                    upright(
                            subject,
                            subject.x(),
                            subject.y() + subject.height() * 0.5,
                            subject.z());
            case HAND -> hand(subject);
        };
    }

    private static Attach.Frame upright(Attach.Subject subject, double d, double e, double f) {
        double g = Math.toRadians(subject.bodyYawDeg());
        double h = -Math.sin(g);
        double i = Math.cos(g);
        return new Attach.Frame(d, e, f, -i, 0.0, h, 0.0, 1.0, 0.0, h, 0.0, i);
    }

    private static Attach.Frame back(Attach.Subject subject) {
        double d = Math.toRadians(subject.bodyYawDeg());
        double e = -Math.sin(d);
        double f = Math.cos(d);
        if (!subject.swimming() && !subject.fallFlying()) {
            double w = subject.sneaking() ? 0.72 : 0.8;
            return new Attach.Frame(
                    subject.x() - e * 0.14,
                    subject.y() + subject.height() * w,
                    subject.z() - f * 0.14,
                    -f,
                    0.0,
                    e,
                    0.0,
                    1.0,
                    0.0,
                    e,
                    0.0,
                    f);
        } else {
            double g =
                    Math.toRadians(
                            Math.max(-89.0, Math.min(89.0, subject.headPitchDeg()))
                                    * subject.followTilt());
            double h = Math.cos(g);
            double i = Math.sin(g);
            double j = e * h;
            double k = -i;
            double l = f * h;
            double m = -f;
            double n = 0.0;
            double o = -e;
            double p = n * l - o * k;
            double q = o * j - m * l;
            double r = m * k - n * j;
            double s = 0.4;
            double t = subject.x() - j * 0.14;
            double u = subject.y() + s + q * 0.15 - j * 0.0;
            double v = subject.z() - l * 0.14;
            return new Attach.Frame(t, u, v, m, n, o, p, q, r, j, k, l);
        }
    }

    private static Attach.Frame hand(Attach.Subject subject) {
        Attach.Frame frame = upright(subject, subject.x(), subject.y(), subject.z());
        double d = 0.37;
        double e = subject.height() * 0.42;
        return new Attach.Frame(
                frame.ox + frame.rx * d,
                frame.oy + e,
                frame.oz + frame.rz * d,
                frame.rx,
                frame.ry,
                frame.rz,
                frame.ux,
                frame.uy,
                frame.uz,
                frame.fx,
                frame.fy,
                frame.fz);
    }

    private static Attach.Frame head(Attach.Subject subject) {
        double d = Math.toRadians(subject.headYawDeg());
        double e =
                Math.toRadians(Math.max(-89.0, Math.min(89.0, subject.headPitchDeg())))
                        * subject.followTilt();
        double f = Math.cos(e);
        double g = Math.sin(e);
        double h = -Math.sin(d) * f;
        double i = -g;
        double j = Math.cos(d) * f;
        double k = -Math.cos(d);
        double l = 0.0;
        double m = -Math.sin(d);
        double n = l * j - m * i;
        double o = m * h - k * j;
        double p = k * i - l * h;
        double q = subject.y() + subject.eyeHeight() - 0.214;
        return new Attach.Frame(
                subject.x() + n * 0.234,
                q + o * 0.234,
                subject.z() + p * 0.234,
                k,
                l,
                m,
                n,
                o,
                p,
                h,
                i,
                j);
    }

    private static Attach[] $values() {
        return new Attach[] {HEAD, BACK, FEET, CENTER, HAND};
    }

    public static final class Frame {
        public final double ox;
        public final double oy;
        public final double oz;
        public final double rx;
        public final double ry;
        public final double rz;
        public final double ux;
        public final double uy;
        public final double uz;
        public final double fx;
        public final double fy;
        public final double fz;

        public Frame(
                double d,
                double e,
                double f,
                double g,
                double h,
                double i,
                double j,
                double k,
                double l,
                double m,
                double n,
                double o) {
            this.ox = d;
            this.oy = e;
            this.oz = f;
            this.rx = g;
            this.ry = h;
            this.rz = i;
            this.ux = j;
            this.uy = k;
            this.uz = l;
            this.fx = m;
            this.fy = n;
            this.fz = o;
        }

        public static Attach.Frame identity() {
            return new Attach.Frame(0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 1.0);
        }

        public double[] map(double d, double e, double f) {
            return new double[] {
                this.ox + this.rx * d + this.ux * e + this.fx * f,
                this.oy + this.ry * d + this.uy * e + this.fy * f,
                this.oz + this.rz * d + this.uz * e + this.fz * f
            };
        }

        public double[] map(double[] d) {
            return this.map(d[0], d[1], d[2]);
        }

        public Attach.Frame shifted(double d, double e, double f) {
            double[] g = this.map(d, e, f);
            return new Attach.Frame(
                    g[0], g[1], g[2], this.rx, this.ry, this.rz, this.ux, this.uy, this.uz, this.fx,
                    this.fy, this.fz);
        }
    }

    public record Subject(
            double x,
            double y,
            double z,
            double bodyYawDeg,
            double headYawDeg,
            double headPitchDeg,
            double height,
            boolean sneaking,
            boolean swimming,
            boolean fallFlying,
            double followTilt) {
        public static Attach.Subject standing(double d, double e, double f, double g, double h) {
            return new Attach.Subject(d, e, f, g, g, 0.0, h, false, false, false, 1.0);
        }

        public Attach.Subject withHead(double d, double e) {
            return new Attach.Subject(
                    this.x,
                    this.y,
                    this.z,
                    this.bodyYawDeg,
                    d,
                    e,
                    this.height,
                    this.sneaking,
                    this.swimming,
                    this.fallFlying,
                    this.followTilt);
        }

        public Attach.Subject withPose(boolean bl, boolean bl1, boolean bl2) {
            return new Attach.Subject(
                    this.x,
                    this.y,
                    this.z,
                    this.bodyYawDeg,
                    this.headYawDeg,
                    this.headPitchDeg,
                    this.height,
                    bl,
                    bl1,
                    bl2,
                    this.followTilt);
        }

        public Attach.Subject withTilt(double d) {
            return new Attach.Subject(
                    this.x,
                    this.y,
                    this.z,
                    this.bodyYawDeg,
                    this.headYawDeg,
                    this.headPitchDeg,
                    this.height,
                    this.sneaking,
                    this.swimming,
                    this.fallFlying,
                    d);
        }

        public double eyeHeight() {
            return !this.swimming && !this.fallFlying ? (this.sneaking ? 1.27 : 1.62) : 0.4;
        }
    }
}
