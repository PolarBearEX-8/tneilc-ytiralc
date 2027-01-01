package dev.clarity.render.worldfx;

import org.joml.Matrix4f;

public final class DollHop {
    private static final double TOY = 0.45;
    private static final double GRAV = 288.3665322580645;
    private static final double SPEED = Math.sqrt(5190.5975806451615);
    private static final double PUSH = 0.12;
    private boolean active;
    private double t;
    private double y;
    private double v;
    private double prevY;
    private double prevT;
    private double prevV;
    private double accum;
    private double land;
    private long last;

    public boolean active() {
        return this.active;
    }

    public void start(long l) {
        this.active = true;
        this.t = this.prevT = 0.0;
        this.y = this.prevY = 0.0;
        this.v = this.prevV = 0.0;
        this.accum = 0.0;
        this.last = l;
        double d = SPEED * 0.12 * 0.5;
        this.land =
                0.12
                        + (SPEED + Math.sqrt(SPEED * SPEED + 576.733064516129 * d))
                                / 288.3665322580645;
    }

    public void stop() {
        this.active = false;
    }

    public boolean tick(long l) {
        if (!this.active) {
            return false;
        }

        this.accum = this.accum + Math.min(0.1, (l - this.last) / 1.0E9);
        this.last = l;
        double d = 0.004166666666666667;
        double e = 2.0 * SPEED / 0.12;

        while (this.accum >= d) {
            this.accum -= d;
            this.prevY = this.y;
            this.prevT = this.t;
            this.prevV = this.v;
            double f;
            if (this.t < 0.12) {
                double g = Math.sin(Math.PI * this.t / 0.12);
                f = e * g * g;
            } else if (this.y > 0.0) {
                f = -288.3665322580645;
            } else {
                f = -600.0 * this.y - 25.0 * this.v;
            }

            this.v += f * d;
            this.y = this.y + this.v * d;
            this.t += d;
            if (this.t > this.land + 0.05 && Math.abs(this.y) < 0.01 && Math.abs(this.v) < 0.2
                    || this.t > this.land + 0.6) {
                this.active = false;
                this.y = this.prevY = 0.0;
                return true;
            }
        }

        return false;
    }

    private double time() {
        return this.prevT
                + (this.t - this.prevT) * Math.min(1.0, this.accum / 0.004166666666666667);
    }

    private double height() {
        return this.prevY
                + (this.y - this.prevY) * Math.min(1.0, this.accum / 0.004166666666666667);
    }

    private double speed() {
        return this.prevV
                + (this.v - this.prevV) * Math.min(1.0, this.accum / 0.004166666666666667);
    }

    public double wipe() {
        if (!this.active) {
            return 1.0;
        }

        double d =
                Math.max(
                        0.0,
                        Math.min(
                                1.0,
                                (this.time() - 0.12 - (this.land - 0.12) * 0.15)
                                        / ((this.land - 0.12) * 0.85 + 0.04)));
        return d * d * (3.0 - 2.0 * d);
    }

    public double gravity() {
        if (!this.active) {
            return 1.0;
        }

        double d = this.time();
        double e = Math.min(1.0, d / 0.12);
        double f = Math.max(0.0, Math.min(1.0, (d - this.land) / 0.12));
        double g = smooth(e) * (1.0 - smooth(f));
        return 1.0 - 0.55 * g;
    }

    private static double smooth(double d) {
        return d * d * (3.0 - 2.0 * d);
    }

    public void apply(Matrix4f matrix4f) {
        if (this.active) {
            double d = this.time();
            double e = this.height();
            double f = this.speed() / SPEED;
            double g = smooth(Math.max(0.0, Math.min(1.0, e / 3.0)));
            float h = (float) (1.0 + 0.06 * f * f * g + (e < 0.0 ? e / 24.0 : 0.0));
            if (d < 0.12) {
                double i = Math.sin(Math.PI * d / 0.12);
                h -= (float) (0.05 * i * i);
            }

            float l = (float) (1.0 / Math.sqrt(h));
            double j = Math.max(0.0, Math.min(1.0, (d - 0.06) / (this.land - 0.06)));
            float k = (float) ((Math.PI * 2) * j * j * j * (j * (j * 6.0 - 15.0) + 10.0));
            matrix4f.translate(0.0F, (float) Math.max(0.0, e) + -5.0F, 0.0F)
                    .scale(l, h, l)
                    .translate(0.0F, 5.0F, 0.0F)
                    .rotateY(k);
        }
    }
}
