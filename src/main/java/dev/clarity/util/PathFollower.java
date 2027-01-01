package dev.clarity.util;

public final class PathFollower {
    private boolean valid;
    private long lastNs;
    private double outYaw;
    private double outPitch;
    private double startRelYaw;
    private double startRelPitch;
    private double lastTargetYaw;
    private double lastTargetPitch;
    private double progress;
    private double durationMs;

    public double yaw() {
        return this.outYaw;
    }

    public double pitch() {
        return this.outPitch;
    }

    public void reset() {
        this.valid = false;
    }

    public void step(
            long l, double d, double e, double f, double g, PathFollower.Params params, double h) {
        double i = Math.max(-90.0, Math.min(90.0, g));
        double j = this.valid ? (l - this.lastNs) / 1000000.0 : Double.MAX_VALUE;
        double k = Math.min(Math.max(j, 0.0), 60.0);
        boolean bl = !this.valid || j > params.idleGapMs;
        double m = d + wrap(f - d);
        if (!bl) {
            double n = wrap(d - this.outYaw);
            double o = e - this.outPitch;
            if (Math.hypot(n, o) > 45.0) {
                bl = true;
            } else if (Math.hypot(wrap(m - this.lastTargetYaw), i - this.lastTargetPitch)
                    > params.retargetDeg) {
                bl = true;
            }
        }

        double u;
        double v;
        if (bl) {
            u = d;
            v = e;
            double p = Math.hypot(m - u, i - v);
            double q = 1.0 + Math.max(-1.0, Math.min(1.0, h)) * (params.variationPct / 100.0);
            this.durationMs = Math.max(1.0, (params.baseMs + p / 90.0 * params.per90Ms) * q);
            this.progress = p < 0.02 ? 1.0 : 0.0;
        } else {
            u = d + this.startRelYaw;
            v = e + this.startRelPitch;
            this.progress = Math.min(1.0, this.progress + k / this.durationMs);
        }

        double w = m - u;
        double x = i - v;
        double r;
        double s;
        if (this.progress >= 1.0) {
            r = m;
            s = i;
        } else {
            double t = params.curve == null ? this.progress : params.curve.sample(this.progress);
            r = u + w * t;
            s = v + x * t;
        }

        s = Math.max(-90.0, Math.min(90.0, s));
        this.outYaw = r;
        this.outPitch = s;
        this.startRelYaw = u - r;
        this.startRelPitch = v - s;
        this.lastTargetYaw = m;
        this.lastTargetPitch = i;
        this.lastNs = l;
        this.valid = true;
    }

    private static double wrap(double d) {
        double e = d % 360.0;
        if (e >= 180.0) {
            e -= 360.0;
        }

        if (e < -180.0) {
            e += 360.0;
        }

        return e;
    }

    public static final class Params {
        public EasingCurve curve = EasingCurve.LINEAR;
        public double baseMs = 60.0;
        public double per90Ms = 90.0;
        public double variationPct = 10.0;
        public double retargetDeg = 12.0;
        public double idleGapMs = 250.0;
    }
}
