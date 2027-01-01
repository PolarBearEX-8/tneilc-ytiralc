package dev.clarity.emote;

public final class EmoteRig {
    public static final int Q = 21;
    private static final int MAX = 160;
    public final float[] quads = new float[3360];
    public int count;
    private final float[] m = new float[12];
    private int mode;
    private int box;
    private boolean overlay;
    private boolean mirror;
    private float jy;
    private float hc;
    private float hs;
    private float hk;
    private float ac;
    private float as;
    private float tc;
    private float hi;
    private final float[] tmp = new float[12];
    private static final int[] PART = new int[] {7, 0, 14, 22, 30, 38};

    public int build(float[] f, boolean bl, boolean bl1) {
        this.count = 0;

        for (int i = 0; i < 2; i++) {
            this.overlay = i == 1;
            this.mode = 0;
            if (bl1) {
                this.frame(f, 7);
                float g = this.overlay ? 0.5F : 0.0F;
                this.box = 0;
                this.box(
                        -4.0F - g,
                        4.0F + g,
                        -g,
                        8.0F + g,
                        -4.0F - g,
                        4.0F + g,
                        this.overlay ? 32 : 0,
                        0,
                        8,
                        8,
                        8,
                        0,
                        8,
                        true,
                        true);
            }

            this.frame(f, 0);
            float l = this.overlay ? 0.25F : 0.0F;
            this.box = 1;
            this.box(
                    -4.0F - l,
                    4.0F + l,
                    -l,
                    12.0F + l,
                    -2.0F - l,
                    2.0F + l,
                    16,
                    this.overlay ? 32 : 16,
                    8,
                    12,
                    4,
                    0,
                    12,
                    true,
                    true);
            float h = this.overlay ? 0.25F : 0.0F;
            int j = bl ? 3 : 4;
            float k = bl ? 0.5F : 1.0F;
            this.frame(f, 14);
            this.limb(-k, 2.0F, h, f[21], 40, this.overlay ? 32 : 16, j, 2);
            this.frame(f, 22);
            this.limb(k, 2.0F, h, f[29], this.overlay ? 48 : 32, 48, j, 4);
            this.frame(f, 30);
            this.limb(0.0F, 0.0F, h, f[37], 0, this.overlay ? 32 : 16, 4, 6);
            this.frame(f, 38);
            this.limb(0.0F, 0.0F, h, f[45], this.overlay ? 0 : 16, 48, 4, 8);
        }

        return this.count;
    }

    public int buildArmour(float[] f, int i) {
        this.count = 0;
        this.overlay = false;
        this.mirror = false;
        this.mode = 0;
        if (i == 0) {
            this.frame(f, 7);
            this.box = 0;
            this.box(-5.0F, 5.0F, -1.0F, 9.0F, -5.0F, 5.0F, 0, 0, 8, 8, 8, 0, 8, true, true);
            this.box(-5.5F, 5.5F, -1.5F, 9.5F, -5.5F, 5.5F, 32, 0, 8, 8, 8, 0, 8, true, true);
            return this.count;
        }

        float g = i == 2 ? 0.5F : 1.0F;
        if (i != 3) {
            this.frame(f, 0);
            this.box = 1;
            this.box(
                    -4.0F - g, 4.0F + g, -g, 12.0F + g, -2.0F - g, 2.0F + g, 16, 16, 8, 12, 4, 0,
                    12, true, true);
        }

        if (i == 1) {
            this.frame(f, 14);
            this.limb(-1.0F, 2.0F, g, f[21], 40, 16, 4, 2);
            this.frame(f, 22);
            this.mirror = true;
            this.limb(-1.0F, 2.0F, g, f[29], 40, 16, 4, 4);
            this.mirror = false;
        } else {
            this.frame(f, 30);
            this.limb(0.0F, 0.0F, g, f[37], 0, 16, 4, 6);
            this.frame(f, 38);
            this.mirror = true;
            this.limb(0.0F, 0.0F, g, f[45], 0, 16, 4, 8);
            this.mirror = false;
        }

        return this.count;
    }

    public void bind(float[] f, int i) {
        int j = PART[i];
        this.frame(f, j);
        this.mirror = false;
        this.mode = 0;
        if (i >= 2) {
            float g = f[j + 7];
            if (!(Math.abs(g) < 1.0E-4F)) {
                this.bendAt(i < 4 ? -4.0F : -6.0F, g);
                this.mode = 3;
            }
        }
    }

    public void map(float[] f, float[] g) {
        boolean bl = this.mode == 3 && f[1] - this.jy < -1.0E-5F;
        this.vtx(0, f[0], f[1], f[2], f);
        if (bl) {
            float h = this.ac * g[1] - this.as * g[2];
            float i = this.as * g[1] + this.ac * g[2];
            g[1] = h;
            g[2] = i;
        }

        float k = this.m[0] * g[0] + this.m[1] * g[1] + this.m[2] * g[2];
        float l = this.m[4] * g[0] + this.m[5] * g[1] + this.m[6] * g[2];
        float j = this.m[8] * g[0] + this.m[9] * g[1] + this.m[10] * g[2];
        g[0] = k;
        g[1] = l;
        g[2] = j;
    }

    public float joint() {
        return this.mode == 3 ? this.jy : Float.NaN;
    }

    private void bendAt(float f, float g) {
        double d = Math.toRadians(g);
        double e = d / 2.0;
        this.jy = f;
        this.hc = (float) Math.cos(e);
        this.hs = (float) Math.sin(e);
        this.hk = (float) Math.min(1.0 / Math.max(Math.cos(e), 0.01), 1.12);
        this.ac = (float) Math.cos(d);
        this.as = (float) Math.sin(d);
        this.tc = (float) Math.min(Math.abs(Math.tan(e)), 1.0);
        this.hi = (float) Math.min(1.0 / Math.max(Math.cos(e), 0.01), 2.6);
    }

    private void frame(float[] f, int i) {
        float g = f[i + 3];
        float h = f[i + 4];
        float j = f[i + 5];
        float k = f[i + 6];
        this.m[0] = 1.0F - 2.0F * (h * h + j * j);
        this.m[1] = 2.0F * (g * h - j * k);
        this.m[2] = 2.0F * (g * j + h * k);
        this.m[4] = 2.0F * (g * h + j * k);
        this.m[5] = 1.0F - 2.0F * (g * g + j * j);
        this.m[6] = 2.0F * (h * j - g * k);
        this.m[8] = 2.0F * (g * j - h * k);
        this.m[9] = 2.0F * (h * j + g * k);
        this.m[10] = 1.0F - 2.0F * (g * g + h * h);
        this.m[3] = f[i];
        this.m[7] = f[i + 1];
        this.m[11] = f[i + 2];
    }

    private void limb(float f, float g, float h, float i, int j, int k, int l, int m) {
        float n = f - l / 2.0F - h;
        float o = f + l / 2.0F + h;
        float p = -2.0F - h;
        float q = 2.0F + h;
        float r = g + h;
        float s = g - 6.0F;
        float t = g - 12.0F - h;
        boolean bl = Math.abs(i) > 1.0E-4F;
        if (bl) {
            this.bendAt(s, i);
        }

        this.mode = bl ? 1 : 0;
        this.box = m;
        this.box(n, o, s, r, p, q, j, k, l, 12, 4, 0, 6, true, false);
        this.mode = bl ? 2 : 0;
        this.box = m + 1;
        this.box(n, o, t, s, p, q, j, k, l, 12, 4, 6, 12, false, true);
        if (bl && Math.abs(Math.tan(Math.toRadians(i) / 2.0)) > 1.0001) {
            this.bevel(n, o, p, q, j, k, l, 4);
        }

        this.mode = 0;
    }

    private void bevel(float f, float g, float h, float i, int j, int k, int l, int m) {
        boolean bl = this.hs > 0.0F;
        float n = bl ? i : h;
        float o = bl ? h : i;
        float p = bl ? 1.0F : -1.0F;
        float q = -p * this.as;
        float r = p * (1.0F + this.ac);
        float s = (float) Math.sqrt(q * q + r * r);
        float t = k + m + 5.5F;
        this.joint(0, 1, f, n);
        this.joint(3, 1, g, n);
        this.joint(6, 2, g, n);
        this.joint(9, 2, f, n);
        this.emit(0.0F, q / s, r / s, bl ? j + m : j + 2 * m + 2 * l, t, bl ? l : -l);
        this.joint(0, 1, f, n);
        this.joint(3, 1, f, o);
        this.joint(6, 2, f, o);
        this.joint(9, 2, f, n);
        this.emit(-1.0F, 0.0F, 0.0F, bl ? j + m : j, t, bl ? -m : m);
        this.joint(0, 1, g, n);
        this.joint(3, 1, g, o);
        this.joint(6, 2, g, o);
        this.joint(9, 2, g, n);
        this.emit(1.0F, 0.0F, 0.0F, bl ? j + m + l : j + 2 * m + l, t, bl ? m : -m);
    }

    private void joint(int i, int j, float f, float g) {
        this.mode = j;
        this.vtx(i, f, this.jy, g, this.tmp);
    }

    private void emit(float f, float g, float h, float i, float j, float k) {
        if (this.count < 160) {
            int l = this.count * 21;
            System.arraycopy(this.tmp, 0, this.quads, l, 12);
            if (this.mirror) {
                f = -f;
            }

            this.quads[l + 12] = this.m[0] * f + this.m[1] * g + this.m[2] * h;
            this.quads[l + 13] = this.m[4] * f + this.m[5] * g + this.m[6] * h;
            this.quads[l + 14] = this.m[8] * f + this.m[9] * g + this.m[10] * h;
            this.quads[l + 15] = i;
            this.quads[l + 16] = j;
            this.quads[l + 17] = i + k;
            this.quads[l + 18] = j + 1.0F;
            this.quads[l + 19] = this.box;
            this.quads[l + 20] = this.overlay ? 1.0F : 0.0F;
            this.count++;
        }
    }

    private void box(
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            int l,
            int m,
            int n,
            int t,
            int o,
            int p,
            int q,
            boolean bl,
            boolean bl1) {
        float r = m + o + p;
        float s = q - p;
        this.quad(f, i, k, g, i, k, g, h, k, f, h, k, 0.0F, 0.0F, 1.0F, l + o, r, n, s);
        this.quad(g, i, j, f, i, j, f, h, j, g, h, j, 0.0F, 0.0F, -1.0F, l + 2 * o + n, r, n, s);
        this.quad(f, i, j, f, i, k, f, h, k, f, h, j, -1.0F, 0.0F, 0.0F, l, r, o, s);
        this.quad(g, i, k, g, i, j, g, h, j, g, h, k, 1.0F, 0.0F, 0.0F, l + o + n, r, o, s);
        if (bl) {
            this.quad(f, i, j, g, i, j, g, i, k, f, i, k, 0.0F, 1.0F, 0.0F, l + o, m, n, o);
        }

        if (bl1) {
            this.quad(f, h, k, g, h, k, g, h, j, f, h, j, 0.0F, -1.0F, 0.0F, l + o + n, m, n, o);
        }
    }

    private void quad(
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float l,
            float m,
            float n,
            float o,
            float p,
            float q,
            float r,
            float s,
            float t,
            float u,
            float v,
            float w,
            float x) {
        if (this.count < 160) {
            int y = this.count * 21;
            this.vtx(y, f, g, h);
            this.vtx(y + 3, i, j, k);
            this.vtx(y + 6, l, m, n);
            this.vtx(y + 9, o, p, q);
            if (this.mode == 2) {
                float z = this.ac * s - this.as * t;
                float ba = this.as * s + this.ac * t;
                s = z;
                t = ba;
            }

            if (this.mirror) {
                r = -r;
            }

            this.quads[y + 12] = this.m[0] * r + this.m[1] * s + this.m[2] * t;
            this.quads[y + 13] = this.m[4] * r + this.m[5] * s + this.m[6] * t;
            this.quads[y + 14] = this.m[8] * r + this.m[9] * s + this.m[10] * t;
            this.quads[y + 15] = u;
            this.quads[y + 16] = v;
            this.quads[y + 17] = u + w;
            this.quads[y + 18] = v + x;
            this.quads[y + 19] = this.box;
            this.quads[y + 20] = this.overlay ? 1.0F : 0.0F;
            this.count++;
        }
    }

    private void vtx(int i, float f, float g, float h) {
        this.vtx(i, f, g, h, this.quads);
    }

    private void vtx(int i, float f, float g, float h, float[] j) {
        if (this.mode != 0) {
            float k = g - this.jy;
            if (Math.abs(k) < 1.0E-5F && this.mode != 3 && h * this.hs > 0.0F) {
                float o = Math.abs(h) * this.tc;
                if (this.mode == 1) {
                    g = this.jy - o;
                } else {
                    float p = this.jy + o * this.ac - h * this.as;
                    h = o * this.as + h * this.ac;
                    g = p;
                }
            } else if (Math.abs(k) < 1.0E-5F) {
                float l =
                        this.mode == 3 ? h * this.hk : Math.max(-2.0F, Math.min(2.0F, h)) * this.hi;
                g = this.jy - l * this.hs;
                h = l * this.hc;
            } else if (this.mode == 2 || this.mode == 3 && k < 0.0F) {
                float n = this.jy + k * this.ac - h * this.as;
                float mx = k * this.as + h * this.ac;
                g = n;
                h = mx;
            }
        }

        if (this.mirror) {
            f = -f;
        }

        j[i] = this.m[0] * f + this.m[1] * g + this.m[2] * h + this.m[3];
        j[i + 1] = this.m[4] * f + this.m[5] * g + this.m[6] * h + this.m[7];
        j[i + 2] = this.m[8] * f + this.m[9] * g + this.m[10] * h + this.m[11];
    }
}
