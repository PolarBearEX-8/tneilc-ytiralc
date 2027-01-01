package dev.clarity.modules.visual.itemphysics;

public final class ItemBody {
    public final float[] q = new float[] {0.0F, 0.0F, 0.0F, 1.0F};
    public final float[] w = new float[] {0.0F, 0.0F, 0.0F};
    public boolean init;
    public long last;
    public boolean resting;

    public void start(boolean bl, boolean bl1, float f, float g) {
        this.init = true;
        float h = (float) (hash(f) * Math.PI * 2.0);
        setYaw(this.q, h);
        if (bl) {
            if (bl1) {
                mulLeftAxis(this.q, 1.0F, 0.0F, 0.0F, (float) (-Math.PI / 2));
            }

            this.resting = true;
        } else {
            mulLeftAxis(this.q, 1.0F, 0.0F, 0.0F, (float) (hash(f * 1.7F) * Math.PI * 2.0));
            double d = hash(f * 3.1F) * Math.PI * 2.0;
            float i = (5.0F + 5.0F * (float) hash(f * 5.3F)) * g;
            this.w[0] = (float) Math.cos(d) * i;
            this.w[1] = (float) (hash(f * 7.7F) - 0.5) * i * 0.4F;
            this.w[2] = (float) Math.sin(d) * i;
        }
    }

    public void step(float f, boolean bl, boolean bl1, boolean bl2, float g, float h, float i) {
        if (!(f <= 0.0F)) {
            if (!bl1) {
                this.resting = false;
                float j = bl2 ? 2.2F : 0.25F;
                float k = (float) Math.exp(-j * f);
                this.w[0] = this.w[0] * k;
                this.w[1] = this.w[1] * k;
                this.w[2] = this.w[2] * k;
                float l =
                        (float)
                                Math.sqrt(
                                        this.w[0] * this.w[0]
                                                + this.w[1] * this.w[1]
                                                + this.w[2] * this.w[2]);
                float m = Math.min(9.0F, g * 1.6F) * h * (bl2 ? 0.25F : 1.0F);
                if (l < m && l > 1.0E-4F) {
                    float n = m / l;
                    this.w[0] = this.w[0] * n;
                    this.w[1] = this.w[1] * n;
                    this.w[2] = this.w[2] * n;
                } else if (l <= 1.0E-4F && m > 0.5F) {
                    this.w[0] = m;
                }
            } else if (!this.resting) {
                float[] s = null;
                float u = -2.0F;
                int v = bl ? 1 : 3;

                for (int wx = 0; wx < v; wx++) {
                    byte c = (byte) (bl ? 2 : wx);
                    float[] o =
                            rotate(
                                    this.q,
                                    c == 0 ? 1.0F : 0.0F,
                                    c == 1 ? 1.0F : 0.0F,
                                    c == 2 ? 1.0F : 0.0F);

                    for (int b = -1; b <= 1; b += 2) {
                        float p = o[1] * b;
                        if (p > u) {
                            u = p;
                            s = new float[] {o[0] * b, o[1] * b, o[2] * b};
                        }
                    }
                }

                float x = -s[2];
                float y = s[0];
                float z = (float) Math.sqrt(x * x + y * y);
                float ba = (float) Math.atan2(z, Math.max(-1.0F, Math.min(1.0F, s[1])));
                float bb = 15.0F;
                float qx = 0.0F;
                float r = 0.0F;
                if (z > 1.0E-5F) {
                    qx = x / z * ba;
                    r = y / z * ba;
                }

                this.w[0] = this.w[0] + (bb * bb * qx - 2.0F * i * bb * this.w[0]) * f;
                this.w[2] = this.w[2] + (bb * bb * r - 2.0F * i * bb * this.w[2]) * f;
                this.w[1] = this.w[1] * (float) Math.exp(-6.0F * f);
                if (ba < 0.004F
                        && Math.abs(this.w[0]) + Math.abs(this.w[1]) + Math.abs(this.w[2])
                                < 0.02F) {
                    this.w[0] = this.w[1] = this.w[2] = 0.0F;
                    if (z > 1.0E-6F) {
                        mulLeftAxis(this.q, x / z, 0.0F, y / z, ba);
                    }

                    this.resting = true;
                }
            }

            float t =
                    (float)
                            Math.sqrt(
                                    this.w[0] * this.w[0]
                                            + this.w[1] * this.w[1]
                                            + this.w[2] * this.w[2]);
            if (t > 1.0E-6F) {
                mulLeftAxis(this.q, this.w[0] / t, this.w[1] / t, this.w[2] / t, t * f);
            }
        }
    }

    public float support(float f, float g, float h) {
        float[] i = rotate(this.q, 1.0F, 0.0F, 0.0F);
        float[] j = rotate(this.q, 0.0F, 1.0F, 0.0F);
        float[] k = rotate(this.q, 0.0F, 0.0F, 1.0F);
        return Math.abs(i[1]) * f + Math.abs(j[1]) * g + Math.abs(k[1]) * h;
    }

    static void setYaw(float[] f, float g) {
        f[0] = 0.0F;
        f[1] = (float) Math.sin(g / 2.0F);
        f[2] = 0.0F;
        f[3] = (float) Math.cos(g / 2.0F);
    }

    static void mulLeftAxis(float[] f, float g, float h, float i, float j) {
        float k = (float) Math.sin(j / 2.0F);
        float l = (float) Math.cos(j / 2.0F);
        float m = g * k;
        float n = h * k;
        float o = i * k;
        float p = l;
        float qx = p * f[0] + m * f[3] + n * f[2] - o * f[1];
        float r = p * f[1] - m * f[2] + n * f[3] + o * f[0];
        float s = p * f[2] + m * f[1] - n * f[0] + o * f[3];
        float t = p * f[3] - m * f[0] - n * f[1] - o * f[2];
        float u = (float) Math.sqrt(qx * qx + r * r + s * s + t * t);
        f[0] = qx / u;
        f[1] = r / u;
        f[2] = s / u;
        f[3] = t / u;
    }

    static float[] rotate(float[] f, float g, float h, float i) {
        float j = f[0];
        float k = f[1];
        float l = f[2];
        float m = f[3];
        float n = 2.0F * (k * i - l * h);
        float o = 2.0F * (l * g - j * i);
        float p = 2.0F * (j * h - k * g);
        return new float[] {
            g + m * n + (k * p - l * o), h + m * o + (l * n - j * p), i + m * p + (j * o - k * n)
        };
    }

    static double hash(float f) {
        double d = Math.sin(f * 127.1 + 311.7) * 43758.5453;
        return d - Math.floor(d);
    }
}
