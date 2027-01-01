package dev.clarity.render.worldfx;

import java.nio.charset.StandardCharsets;

public final class TrailFx {
    public static final String[] STYLES =
            new String[] {
                "Tracer",
                "Ribbon",
                "Aurora",
                "Lightning",
                "Shade",
                "Smoke",
                "Cinders",
                "Frost",
                "Stardust",
                "Sparks",
                "Gusts",
                "Wisps",
                "Footprints",
                "Light Strands",
                "Mirror Path",
                "Glass Echo"
            };
    public static final int TRACER = 0;
    public static final int RIBBON = 1;
    public static final int AURORA = 2;
    public static final int LIGHTNING = 3;
    public static final int SHADE = 4;
    public static final int SMOKE = 5;
    public static final int CINDERS = 6;
    public static final int FROST = 7;
    public static final int STARDUST = 8;
    public static final int SPARKS = 9;
    public static final int GUSTS = 10;
    public static final int WISPS = 11;
    public static final int FOOTPRINTS = 12;
    public static final int SKY = 13;
    private static final String[][] OLD_NAMES =
            new String[][] {
                {"Energy", "Tracer"},
                {"Comet", "Tracer"},
                {"Silk", "Ribbon"},
                {"Wind", "Gusts"},
                {"Ethereal", "Shade"},
                {"Smoke Path", "Smoke"},
                {"Wind Gusts", "Gusts"},
                {"Ember Path", "Cinders"},
                {"Frost Path", "Frost"},
                {"Spirit Wisps", "Wisps"},
                {"Glow Footprints", "Footprints"}
            };
    public static final int[][] NATURAL =
            new int[][] {
                {5231359, 10976255},
                {14169167, 15909995},
                {3666598, 8281087},
                {9225471, 15129855},
                {10390783, 12174079},
                {11843519, 9080992},
                {16738844, 16765562},
                {12577023, 16055295},
                {16768926, 11839231},
                {16747050, 16773320},
                {15004159, 11784944},
                {7864282, 12815359},
                {6087167, 16740057},
                {16777215, 16777215},
                {16777215, 16777215},
                {16777215, 16777215}
            };
    static final int PATH = 256;
    static final int ORBS = 3;
    static final int ORB_H = 22;
    private final TrailFx.Emitter[] emitters = new TrailFx.Emitter[64];
    private static final float[] TMP = new float[3];
    static final int K_SMOKE = 0;
    static final int K_SHADE = 1;
    static final int K_FIRE = 2;
    static final int K_MIST = 3;
    static final int K_SPARK = 4;
    static final int K_GLINT = 5;
    static final int K_FROST = 6;
    static final int K_PRINT = 7;
    static final int K_SCORCH = 8;
    static final int K_STRAND = 9;
    static final int K_SHADE_STRAND = 10;
    static final int K_ORB = 11;
    static final int PR_SHADE = 0;
    static final int PR_SHADE_STRAND = 1;
    static final int PR_SMOKE = 2;
    static final int PR_FIRE = 3;
    static final int PR_EMBER = 4;
    static final int PR_MIST = 5;
    static final int PR_SNOW = 6;
    static final int PR_DUST = 7;
    static final int PR_SPARK = 8;
    static final int PR_GUST = 9;
    static final int PR_STILL = 10;
    static final int PR_MOTE = 11;
    private static final float[] GRAV =
            new float[] {0.0F, 0.0F, 0.0F, 0.0F, 0.5F, 0.3F, 0.55F, 0.2F, 13.0F, 0.0F, 0.0F, 0.0F};
    private static final float[] BUOY =
            new float[] {0.5F, 0.8F, 0.5F, 3.4F, 1.9F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.35F};
    private static final float[] DRAG =
            new float[] {1.5F, 1.1F, 1.1F, 2.4F, 1.3F, 1.8F, 3.2F, 1.6F, 0.45F, 2.2F, 0.0F, 2.0F};
    private static final float[] CURL =
            new float[] {
                0.8F, 2.6F, 0.6F, 0.45F, 1.0F, 0.25F, 0.35F, 0.3F, 0.0F, 1.3F, 0.0F, 0.35F
            };
    private static final float[] WIND =
            new float[] {0.75F, 0.8F, 1.0F, 0.5F, 0.8F, 0.6F, 1.0F, 0.4F, 0.1F, 1.2F, 0.0F, 0.5F};
    private static final int[] GMODE = new int[] {2, 2, 2, 0, 1, 2, 3, 3, 1, 0, 0, 0};
    private static final float[] dragK = new float[GRAV.length];
    static final int MAXP = 4096;
    static final int STRANDS = 192;
    static final int SH = 16;
    private int n;
    private final double[] px;
    private final double[] py;
    private final double[] pz;
    private final double[] pt0;
    private final double[] pgy;
    private final float[] vx;
    private final float[] vy;
    private final float[] vz;
    private final float[] life;
    private final float[] size;
    private final float[] seed;
    private final float[] cr;
    private final float[] cg;
    private final float[] cb;
    private final float[] yaw;
    private final byte[] kind;
    private final byte[] prof;
    private final short[] strand;
    private final double[] hx;
    private final double[] hy;
    private final double[] hz;
    private final int[] hHead;
    private final int[] hCount;
    private final double[] hLast;
    private final int[] freeStrand;
    private int strandTop;
    private final int[] ord;
    private final int[] remap;
    private int ordN;
    private final float[] depth;
    private int cap;
    private long rng;
    private final float[] col;
    private final float[] colB;
    private final float[] curlOut;
    private static final float[] LX = new float[64];
    private static final float[] LY = new float[64];
    private static final float[] LZ = new float[64];
    static final int DENSE = 1024;
    private final float[] qx;
    private final float[] qy;
    private final float[] qz;
    private final float[] qa;
    private final float[] qd;
    private final float[] qg;
    private final float[] qnx;
    private final float[] qny;
    private final float[] qnz;
    private final float[] dx;
    private final float[] dy;
    private final float[] dz;
    private final float[] da;
    private final float[] dd;
    private final float[] dg;
    private final float[] dnx;
    private final float[] dny;
    private final float[] dnz;
    private final float[] ds;
    private static final float LX0 = 0.32F;
    private static final float LY0 = 0.86F;
    private static final float LZ0 = 0.4F;
    private static final float LINV = (float) (1.0 / Math.sqrt(1.002F));
    private float cBx;
    private float cBy;
    private float cBz;
    private float cTx;
    private float cTy;
    private float cTz;
    private float cA;
    private float cD;
    private float cR0;
    private float cG0;
    private float cB0;
    private float cA0;
    private float cR1;
    private float cG1;
    private float cB1;
    private float cA1;

    public TrailFx() {
        for (int i = 0; i < this.emitters.length; i++) {
            this.emitters[i] = new TrailFx.Emitter();
        }

        this.n = 0;
        this.px = new double[4096];
        this.py = new double[4096];
        this.pz = new double[4096];
        this.pt0 = new double[4096];
        this.pgy = new double[4096];
        this.vx = new float[4096];
        this.vy = new float[4096];
        this.vz = new float[4096];
        this.life = new float[4096];
        this.size = new float[4096];
        this.seed = new float[4096];
        this.cr = new float[4096];
        this.cg = new float[4096];
        this.cb = new float[4096];
        this.yaw = new float[4096];
        this.kind = new byte[4096];
        this.prof = new byte[4096];
        this.strand = new short[4096];
        this.hx = new double[3072];
        this.hy = new double[3072];
        this.hz = new double[3072];
        this.hHead = new int[192];
        this.hCount = new int[192];
        this.hLast = new double[192];
        this.freeStrand = new int[192];
        this.strandTop = 0;

        for (int j = 0; j < 192; j++) {
            this.freeStrand[this.strandTop++] = 191 - j;
        }

        this.ord = new int[4096];
        this.remap = new int[4096];
        this.ordN = 0;
        this.depth = new float[4096];
        this.cap = 1500;
        this.rng = -7046029254386353131L;
        this.col = new float[3];
        this.colB = new float[3];
        this.curlOut = new float[3];
        this.qx = new float[258];
        this.qy = new float[258];
        this.qz = new float[258];
        this.qa = new float[258];
        this.qd = new float[258];
        this.qg = new float[258];
        this.qnx = new float[258];
        this.qny = new float[258];
        this.qnz = new float[258];
        this.dx = new float[1024];
        this.dy = new float[1024];
        this.dz = new float[1024];
        this.da = new float[1024];
        this.dd = new float[1024];
        this.dg = new float[1024];
        this.dnx = new float[1024];
        this.dny = new float[1024];
        this.dnz = new float[1024];
        this.ds = new float[1024];
    }

    public static int style(String string) {
        if (string == null) {
            return 4;
        }

        for (int i = 0; i < STYLES.length; i++) {
            if (STYLES[i].equalsIgnoreCase(string)) {
                return i;
            }
        }

        for (String[] strings : OLD_NAMES) {
            if (strings[0].equalsIgnoreCase(string)) {
                return style(strings[1]);
            }
        }

        return 0;
    }

    public static boolean isRibbon(int i) {
        return i <= 3;
    }

    public TrailFx.Emitter emitter(int i, double d) {
        TrailFx.Emitter emitter = null;

        for (TrailFx.Emitter emitter1 : this.emitters) {
            if (emitter1.used && emitter1.id == i) {
                emitter1.seen = d;
                return emitter1;
            }

            if (!emitter1.used && emitter == null) {
                emitter = emitter1;
            }
        }

        if (emitter == null) {
            return null;
        }

        emitter.reset();
        emitter.used = true;
        emitter.id = i;
        emitter.seen = d;
        float f = i * 0.6180339F;
        emitter.seed = f - (float) Math.floor(f);
        return emitter;
    }

    public void sweep(double d, TrailFx.Settings settings) {
        for (TrailFx.Emitter emitter : this.emitters) {
            if (emitter.used
                    && !(d - emitter.seen < 0.25)
                    && (emitter.count == 0 || d - emitter.seen > settings.length + 0.5)) {
                emitter.used = false;
            }
        }
    }

    public void clear() {
        for (TrailFx.Emitter emitter : this.emitters) {
            emitter.used = false;
        }

        this.n = 0;
        this.ordN = 0;
        this.strandTop = 0;

        for (int i = 0; i < 192; i++) {
            this.freeStrand[this.strandTop++] = 191 - i;
        }
    }

    public boolean isEmpty() {
        if (this.n > 0) {
            return false;
        }

        for (TrailFx.Emitter emitter : this.emitters) {
            if (emitter.used) {
                return false;
            }
        }

        return true;
    }

    public int particleCount() {
        return this.n;
    }

    public void update(
            TrailFx.Emitter emitter,
            TrailFx.Settings settings,
            double d,
            double e,
            double f,
            double g,
            double h,
            double i,
            boolean bl,
            double j) {
        emitter.seen = d;
        emitter.height = i;
        emitter.onGround = bl;
        if (bl) {
            emitter.ground = g;
        } else if (!Double.isNaN(emitter.ground) && g < emitter.ground - 0.2) {
            emitter.ground = Double.NaN;
        }

        if (!emitter.init) {
            emitter.init = true;
            emitter.x = emitter.lx = f;
            emitter.y = emitter.ly = g;
            emitter.z = emitter.lz = h;
        } else {
            double k = f - emitter.x;
            double l = g - emitter.y;
            double m = h - emitter.z;
            double nx = Math.sqrt(k * k + l * l + m * m);
            if (nx > 10.0) {
                emitter.reset();
                emitter.init = true;
                emitter.x = emitter.lx = f;
                emitter.y = emitter.ly = g;
                emitter.z = emitter.lz = h;
            } else {
                emitter.lx = emitter.x;
                emitter.ly = emitter.y;
                emitter.lz = emitter.z;
                emitter.x = f;
                emitter.y = g;
                emitter.z = h;
                emitter.odo += nx;
                if (emitter.odo > 8192.0) {
                    emitter.odo -= 8192.0;
                }

                double o = e > 1.0E-5 ? nx / e : 0.0;
                emitter.speed =
                        emitter.speed
                                + (Math.min(o, 60.0) - emitter.speed) * (1.0 - Math.exp(-e * 6.0));
                double p = Math.sqrt(k * k + m * m);
                if (p > 1.0E-4) {
                    double q = 1.0 - Math.exp(-e * 10.0);
                    emitter.fx = emitter.fx + (k / p - emitter.fx) * q;
                    emitter.fz = emitter.fz + (m / p - emitter.fz) * q;
                    double r = Math.sqrt(emitter.fx * emitter.fx + emitter.fz * emitter.fz);
                    if (r > 1.0E-4) {
                        emitter.fx /= r;
                        emitter.fz /= r;
                    }
                }

                this.recordPath(emitter, settings, d);
                if (!isRibbon(settings.style)) {
                    double s = clamp(1.4 - j / 40.0, 0.2, 1.0);
                    this.spawn(emitter, settings, d, e, nx, s);
                }
            }
        }
    }

    private void recordPath(TrailFx.Emitter emitter, TrailFx.Settings settings, double d) {
        double e = settings.length;

        while (emitter.count >= 2 && d - emitter.st[emitter.idx(emitter.count - 2)] > e) {
            emitter.count--;
        }

        double f = Math.max(0.1, emitter.speed * e / 170.0);
        if (emitter.count > 0) {
            int i = emitter.idx(0);
            double g = emitter.x - emitter.sx[i];
            double j = emitter.y - emitter.sy[i];
            double l = emitter.z - emitter.sz[i];
            if (g * g + j * j + l * l < f * f) {
                return;
            }
        }

        if (emitter.count == 256) {
            emitter.count--;
        }

        int bh = emitter.head;
        emitter.sx[bh] = emitter.x;
        emitter.sy[bh] = emitter.y;
        emitter.sz[bh] = emitter.z;
        emitter.st[bh] = d;
        emitter.sod[bh] = emitter.odo;
        emitter.sgr[bh] =
                Double.isNaN(emitter.ground) ? Float.NaN : (float) (emitter.ground - emitter.y);
        if (emitter.count == 0) {
            emitter.stx[bh] = (float) emitter.fx;
            emitter.sty[bh] = 0.0F;
            emitter.stz[bh] = (float) emitter.fz;
            emitter.snx[bh] = (float) (-emitter.fz);
            emitter.sny[bh] = 0.0F;
            emitter.snz[bh] = (float) emitter.fx;
        } else {
            int bi = emitter.idx(0);
            float h = (float) (emitter.x - emitter.sx[bi]);
            float bj = (float) (emitter.y - emitter.sy[bi]);
            float k = (float) (emitter.z - emitter.sz[bi]);
            float bk = (float) Math.sqrt(h * h + bj * bj + k * k);
            float m = h / bk;
            float nx = bj / bk;
            float o = k / bk;
            if (emitter.count == 1) {
                emitter.stx[bi] = m;
                emitter.sty[bi] = nx;
                emitter.stz[bi] = o;
                refNormal(m, nx, o, emitter.snx[bi], emitter.sny[bi], emitter.snz[bi], TMP);
                emitter.snx[bi] = TMP[0];
                emitter.sny[bi] = TMP[1];
                emitter.snz[bi] = TMP[2];
            }

            float p = bk * bk;
            float q = emitter.snx[bi];
            float r = emitter.sny[bi];
            float s = emitter.snz[bi];
            float t = 2.0F * (h * q + bj * r + k * s) / p;
            float u = q - t * h;
            float v = r - t * bj;
            float w = s - t * k;
            float x = 2.0F * (h * emitter.stx[bi] + bj * emitter.sty[bi] + k * emitter.stz[bi]) / p;
            float y = emitter.stx[bi] - x * h;
            float z = emitter.sty[bi] - x * bj;
            float ba = emitter.stz[bi] - x * k;
            float bb = m - y;
            float bc = nx - z;
            float bd = o - ba;
            float be = bb * bb + bc * bc + bd * bd;
            if (be > 1.0E-10F) {
                float bf = 2.0F * (bb * u + bc * v + bd * w) / be;
                u -= bf * bb;
                v -= bf * bc;
                w -= bf * bd;
            }

            refNormal(m, nx, o, u, v, w, TMP);
            u += (TMP[0] - u) * 0.06F;
            v += (TMP[1] - v) * 0.06F;
            w += (TMP[2] - w) * 0.06F;
            float bl = u * m + v * nx + w * o;
            u -= bl * m;
            v -= bl * nx;
            w -= bl * o;
            float bg = (float) Math.sqrt(u * u + v * v + w * w);
            if (bg < 1.0E-5F) {
                u = TMP[0];
                v = TMP[1];
                w = TMP[2];
                bg = 1.0F;
            }

            emitter.stx[bh] = m;
            emitter.sty[bh] = nx;
            emitter.stz[bh] = o;
            emitter.snx[bh] = u / bg;
            emitter.sny[bh] = v / bg;
            emitter.snz[bh] = w / bg;
        }

        emitter.head = (emitter.head + 1) % 256;
        emitter.count++;
    }

    private static void refNormal(float f, float o, float g, float h, float i, float j, float[] k) {
        float l = -g;
        float m = f;
        float nx = (float) Math.sqrt(l * l + m * m);
        if (nx < 0.001F) {
            k[0] = h;
            k[1] = i;
            k[2] = j;
        } else {
            l /= nx;
            m /= nx;
            if (l * h + m * j < 0.0F) {
                l = -l;
                m = -m;
            }

            k[0] = l;
            k[1] = 0.0F;
            k[2] = m;
        }
    }

    public void seed(long l) {
        this.rng = l | 1L;
    }

    private double rnd() {
        this.rng = this.rng ^ this.rng << 13;
        this.rng = this.rng ^ this.rng >>> 7;
        this.rng = this.rng ^ this.rng << 17;
        return (this.rng >>> 11) * 1.110223E-16F;
    }

    private int add(
            int i,
            int j,
            double d,
            double e,
            double f,
            double g,
            double h,
            double k,
            double l,
            double m,
            double n,
            double o,
            float[] p) {
        if (this.n >= this.cap) {
            return -1;
        }

        int q = this.n++;
        this.px[q] = d;
        this.py[q] = e;
        this.pz[q] = f;
        this.vx[q] = (float) g;
        this.vy[q] = (float) h;
        this.vz[q] = (float) k;
        this.pt0[q] = l;
        this.life[q] = (float) m;
        this.size[q] = (float) n;
        this.pgy[q] = o;
        this.seed[q] = (float) this.rnd();
        this.yaw[q] = (float) (this.rnd() * Math.PI * 2.0);
        this.cr[q] = p[0];
        this.cg[q] = p[1];
        this.cb[q] = p[2];
        this.kind[q] = (byte) i;
        this.prof[q] = (byte) j;
        this.strand[q] = -1;
        this.ord[this.ordN++] = q;
        return q;
    }

    private void giveStrand(int i, double d) {
        if (i >= 0 && this.strandTop != 0) {
            int j = this.freeStrand[--this.strandTop];
            this.strand[i] = (short) j;
            this.hHead[j] = 0;
            this.hCount[j] = 0;
            this.hLast[j] = d - 1.0;
        }
    }

    private void pick(
            TrailFx.Emitter emitter, TrailFx.Settings settings, double d, double e, float[] f) {
        if (settings.rainbow) {
            hsv((float) (d * 0.08 + emitter.seed + e * 0.18), 0.68F, 1.0F, f);
        } else {
            for (int i = 0; i < 3; i++) {
                f[i] = (float) (settings.c1[i] + (settings.c2[i] - settings.c1[i]) * e);
            }
        }
    }

    private void spawn(
            TrailFx.Emitter emitter,
            TrailFx.Settings settings,
            double d,
            double e,
            double f,
            double g) {
        this.cap = Math.max(100, Math.min(4096, settings.maxParticles));
        double h = settings.density * g;
        double i = settings.size;
        double j = settings.linger;
        double k = emitter.fx;
        double l = emitter.fz;
        double m = -l;
        double nx = k;
        double o = emitter.speed;
        double p = emitter.y;
        double q = emitter.height;
        double r = emitter.onGround ? emitter.y : Double.NaN;
        boolean bl = emitter.onGround;
        switch (settings.style) {
            case 4:
                emitter.ca += (f * 5.0 + e * 3.0) * h;

                while (emitter.ca >= 1.0) {
                    emitter.ca--;
                    double bq = this.rnd();
                    double cd = lerp(emitter.lx, emitter.x, bq);
                    double cq = lerp(emitter.lz, emitter.z, bq);
                    double ddx = lerp(emitter.ly, emitter.y, bq);
                    double dl = (this.rnd() - 0.5) * 0.45;
                    double do_xxxxxx = -0.1 - this.rnd() * 0.2;
                    double do_x = 0.15 + Math.pow(this.rnd(), 1.6) * q * 0.6;
                    this.pick(emitter, settings, d, this.rnd(), this.col);
                    this.add(
                            1,
                            0,
                            cd + m * dl + k * do_xxxxxx,
                            ddx + do_x,
                            cq + nx * dl + l * do_xxxxxx,
                            -k * o * 0.2 + (this.rnd() - 0.5) * 0.3,
                            0.1 + this.rnd() * 0.15,
                            -l * o * 0.2 + (this.rnd() - 0.5) * 0.3,
                            d - (1.0 - bq) * e,
                            (1.4 + 0.8 * this.rnd()) * j,
                            (0.26 + 0.14 * this.rnd()) * i,
                            r,
                            this.col);
                }

                emitter.cb += (f * 1.6 + e * 1.2) * h;

                while (emitter.cb >= 1.0) {
                    emitter.cb--;
                    double br = this.rnd();
                    double ce = lerp(emitter.lx, emitter.x, br);
                    double crx = lerp(emitter.lz, emitter.z, br);
                    double de = lerp(emitter.ly, emitter.y, br);
                    double dm = this.rnd() * Math.PI * 2.0;
                    double do_xxxxxxx = 0.2 + 0.18 * this.rnd();
                    double do_x = Math.cos(dm);
                    double do_xx = Math.sin(dm);
                    this.pick(emitter, settings, d, this.rnd(), this.col);
                    int do_xxx =
                            this.add(
                                    10,
                                    1,
                                    ce + do_x * do_xxxxxxx,
                                    de + 0.2 + this.rnd() * q * 0.7,
                                    crx + do_xx * do_xxxxxxx,
                                    do_x * 0.8 - k * o * 0.1,
                                    0.4 + this.rnd() * 0.4,
                                    do_xx * 0.8 - l * o * 0.1,
                                    d - (1.0 - br) * e,
                                    (1.7 + 0.8 * this.rnd()) * j,
                                    (0.035 + 0.02 * this.rnd()) * i,
                                    r,
                                    this.col);
                    this.giveStrand(do_xxx, d);
                }

                emitter.cc += (f * 3.0 + e * 1.5) * h;

                while (emitter.cc >= 1.0) {
                    emitter.cc--;
                    double bs = this.rnd();
                    double cf = lerp(emitter.lx, emitter.x, bs);
                    double cs = lerp(emitter.lz, emitter.z, bs);
                    double df = lerp(emitter.ly, emitter.y, bs);
                    double dn = this.rnd() * Math.PI * 2.0;
                    double do_xxxxxxxx = 0.15 + 0.3 * this.rnd();
                    this.pick(emitter, settings, d, this.rnd() * 0.4, this.col);
                    this.add(
                            5,
                            11,
                            cf + Math.cos(dn) * do_xxxxxxxx,
                            df + 0.2 + this.rnd() * q * 0.6,
                            cs + Math.sin(dn) * do_xxxxxxxx,
                            -k * o * 0.15,
                            0.15 + 0.15 * this.rnd(),
                            -l * o * 0.15,
                            d - (1.0 - bs) * e,
                            (1.1 + 0.8 * this.rnd()) * j,
                            (0.011 + 0.008 * this.rnd()) * i,
                            r,
                            this.col);
                }
                break;
            case 5:
                emitter.ca += (f * 6.0 + e * 1.5) * h;

                while (emitter.ca >= 1.0) {
                    emitter.ca--;
                    double bp = this.rnd();
                    double cc = lerp(emitter.lx, emitter.x, bp);
                    double cp = lerp(emitter.lz, emitter.z, bp);
                    double dc = lerp(emitter.ly, emitter.y, bp);
                    double dk = (this.rnd() - 0.5) * 0.45;
                    this.pick(emitter, settings, d, this.rnd(), this.col);
                    this.add(
                            0,
                            2,
                            cc + m * dk,
                            dc + 0.12 + this.rnd() * 0.3,
                            cp + nx * dk,
                            -k * o * 0.18 + (this.rnd() - 0.5) * 0.2,
                            0.2 + 0.2 * this.rnd(),
                            -l * o * 0.18 + (this.rnd() - 0.5) * 0.2,
                            d - (1.0 - bp) * e,
                            (2.6 + 1.2 * this.rnd()) * j,
                            (0.2 + 0.1 * this.rnd()) * i,
                            r,
                            this.col);
                }
                break;
            case 6:
                if (!bl) {
                    emitter.ca = 0.0;
                } else {
                    emitter.ca += (f * 12.0 + e * 2.0) * h;

                    while (emitter.ca >= 1.0) {
                        emitter.ca--;
                        double bm = this.rnd();
                        double bz = lerp(emitter.lx, emitter.x, bm);
                        double cm = lerp(emitter.lz, emitter.z, bm);
                        double cz = (this.rnd() - 0.5) * 0.32;
                        this.pick(emitter, settings, d, 0.0, this.col);
                        this.add(
                                2,
                                3,
                                bz + m * cz,
                                p + 0.04,
                                cm + nx * cz,
                                (this.rnd() - 0.5) * 0.25,
                                0.25 + 0.4 * this.rnd(),
                                (this.rnd() - 0.5) * 0.25,
                                d - (1.0 - bm) * e,
                                (0.42 + 0.3 * this.rnd()) * j,
                                (0.17 + 0.09 * this.rnd()) * i,
                                r,
                                this.col);
                    }

                    emitter.cb += (f * 4.0 + e * 0.8) * h;

                    while (emitter.cb >= 1.0) {
                        emitter.cb--;
                        double bn = this.rnd();
                        double ca = lerp(emitter.lx, emitter.x, bn);
                        double cn = lerp(emitter.lz, emitter.z, bn);
                        double dax = (this.rnd() - 0.5) * 0.3;
                        this.add(
                                4,
                                4,
                                ca + m * dax,
                                p + 0.1,
                                cn + nx * dax,
                                (this.rnd() - 0.5) * 0.6,
                                0.8 + 0.9 * this.rnd(),
                                (this.rnd() - 0.5) * 0.6,
                                d - (1.0 - bn) * e,
                                (1.0 + 0.8 * this.rnd()) * j,
                                (0.018 + 0.014 * this.rnd()) * i,
                                r,
                                settings.c2);
                    }

                    emitter.cc += f * 2.2 * h;

                    while (emitter.cc >= 1.0) {
                        emitter.cc--;
                        double bo = this.rnd();
                        double cbx = lerp(emitter.lx, emitter.x, bo);
                        double co = lerp(emitter.lz, emitter.z, bo);
                        double db = (this.rnd() - 0.5) * 0.25;
                        this.add(
                                8,
                                10,
                                cbx + m * db,
                                p,
                                co + nx * db,
                                0.0,
                                0.0,
                                0.0,
                                d - (1.0 - bo) * e,
                                (3.0 + 1.5 * this.rnd()) * j,
                                (0.32 + 0.14 * this.rnd()) * i,
                                r,
                                settings.c1);
                    }
                }
                break;
            case 7:
                if (bl) {
                    emitter.ca += f * 3.2 * h;

                    while (emitter.ca >= 1.0) {
                        emitter.ca--;
                        double bi = this.rnd();
                        double bw = lerp(emitter.lx, emitter.x, bi);
                        double cj = lerp(emitter.lz, emitter.z, bi);
                        double cw = (this.rnd() - 0.5) * 0.6;
                        this.pick(emitter, settings, d, this.rnd() * 0.5, this.col);
                        this.add(
                                6,
                                10,
                                bw + m * cw,
                                p,
                                cj + nx * cw,
                                0.0,
                                0.0,
                                0.0,
                                d - (1.0 - bi) * e,
                                (4.5 + 2.0 * this.rnd()) * j,
                                (0.4 + 0.35 * this.rnd()) * i,
                                r,
                                this.col);
                    }

                    emitter.cb += (f * 2.5 + e * 0.6) * h;

                    while (emitter.cb >= 1.0) {
                        emitter.cb--;
                        double bj = this.rnd();
                        double bx = lerp(emitter.lx, emitter.x, bj);
                        double ck = lerp(emitter.lz, emitter.z, bj);
                        double cx = (this.rnd() - 0.5) * 0.4;
                        this.add(
                                3,
                                5,
                                bx + m * cx,
                                p + 0.25,
                                ck + nx * cx,
                                -k * o * 0.25 + (this.rnd() - 0.5) * 0.3,
                                -0.05,
                                -l * o * 0.25 + (this.rnd() - 0.5) * 0.3,
                                d - (1.0 - bj) * e,
                                (2.2 + this.rnd()) * j,
                                (0.22 + 0.12 * this.rnd()) * i,
                                r,
                                settings.c1);
                    }
                }

                emitter.cc += (f * 4.0 + e * 1.2) * h;

                while (emitter.cc >= 1.0) {
                    emitter.cc--;
                    double bk = this.rnd();
                    double by = lerp(emitter.lx, emitter.x, bk);
                    double cl = lerp(emitter.lz, emitter.z, bk);
                    double cy = lerp(emitter.ly, emitter.y, bk);
                    double dj = this.rnd() * Math.PI * 2.0;
                    double do_xxxxx = 0.2 + 0.25 * this.rnd();
                    this.add(
                            5,
                            6,
                            by + Math.cos(dj) * do_xxxxx,
                            cy + 0.3 + this.rnd() * q * 0.7,
                            cl + Math.sin(dj) * do_xxxxx,
                            -k * o * 0.15,
                            0.0,
                            -l * o * 0.15,
                            d - (1.0 - bk) * e,
                            (1.6 + 0.8 * this.rnd()) * j,
                            (0.03 + 0.025 * this.rnd()) * i,
                            r,
                            settings.c2);
                }
                break;
            case 8:
                emitter.ca += (f * 14.0 + e * 5.0) * h;

                while (emitter.ca >= 1.0) {
                    emitter.ca--;
                    double bh = this.rnd();
                    double bv = lerp(emitter.lx, emitter.x, bh);
                    double ci = lerp(emitter.lz, emitter.z, bh);
                    double cv = lerp(emitter.ly, emitter.y, bh);
                    double di = this.rnd() * Math.PI * 2.0;
                    double do_xxx = 0.38 * Math.sqrt(this.rnd()) * i;
                    this.pick(emitter, settings, d, this.rnd(), this.col);
                    this.add(
                            5,
                            7,
                            bv + Math.cos(di) * do_xxx,
                            cv + q * (0.1 + 0.75 * this.rnd()),
                            ci + Math.sin(di) * do_xxx,
                            -k * o * 0.1 + (this.rnd() - 0.5) * 0.25,
                            (this.rnd() - 0.3) * 0.2,
                            -l * o * 0.1 + (this.rnd() - 0.5) * 0.25,
                            d - (1.0 - bh) * e,
                            (1.5 + 1.3 * this.rnd()) * j,
                            (0.035 + 0.04 * this.rnd()) * i,
                            r,
                            this.col);
                }
                break;
            case 9:
                if (bl && !(o < 0.8)) {
                    emitter.ca = emitter.ca + f * 11.0 * clamp(o / 4.5, 0.5, 1.6) * h;

                    while (emitter.ca >= 1.0) {
                        emitter.ca--;
                        double bg = this.rnd();
                        double bu = lerp(emitter.lx, emitter.x, bg);
                        double ch = lerp(emitter.lz, emitter.z, bg);
                        double cu = (this.rnd() - 0.5) * 2.6;
                        double dh = 1.6 + 2.4 * this.rnd();
                        this.add(
                                4,
                                8,
                                bu + m * (this.rnd() - 0.5) * 0.3,
                                p + 0.05,
                                ch + nx * (this.rnd() - 0.5) * 0.3,
                                -k * o * 0.45 + m * cu,
                                dh,
                                -l * o * 0.45 + nx * cu,
                                d - (1.0 - bg) * e,
                                (0.55 + 0.5 * this.rnd()) * j,
                                (0.022 + 0.012 * this.rnd()) * i,
                                r,
                                settings.c2);
                    }
                } else {
                    emitter.ca = Math.min(emitter.ca, 0.5);
                }
                break;
            case 10:
                emitter.ca += (f * 4.5 + e * 1.5) * h;
                double bf = emitter.seed > 0.5 ? 1 : -1;

                while (emitter.ca >= 1.0) {
                    emitter.ca--;
                    double bt = this.rnd();
                    double cgx = lerp(emitter.lx, emitter.x, bt);
                    double ct = lerp(emitter.lz, emitter.z, bt);
                    double dgx = lerp(emitter.ly, emitter.y, bt);
                    double strandAngle = this.rnd() * Math.PI * 2.0;
                    double do_x = (0.45 + 0.4 * this.rnd()) * i;
                    double ba = Math.cos(strandAngle);
                    double bb = Math.sin(strandAngle);
                    double bc = (1.4 + this.rnd()) * bf;
                    this.pick(emitter, settings, d, this.rnd(), this.col);
                    int bd =
                            this.add(
                                    9,
                                    9,
                                    cgx + ba * do_x,
                                    dgx + q * (0.1 + 0.85 * this.rnd()),
                                    ct + bb * do_x,
                                    -bb * bc - k * o * 0.55,
                                    (this.rnd() - 0.4) * 0.3,
                                    ba * bc - l * o * 0.55,
                                    d - (1.0 - bt) * e,
                                    (1.0 + 0.5 * this.rnd()) * j,
                                    (0.03 + 0.016 * this.rnd()) * i,
                                    Double.NaN,
                                    this.col);
                    this.giveStrand(bd, d);
                }
                break;
            case 11:
                emitter.ca += e * 7.0 * h;

                while (emitter.ca >= 1.0 && emitter.wInit) {
                    emitter.ca--;
                    int be = (int) (this.rnd() * 3.0) % 3;
                    this.pick(emitter, settings, d, be == 1 ? 1.0 : 0.0, this.col);
                    this.add(
                            5,
                            11,
                            emitter.ox[be],
                            emitter.oy[be],
                            emitter.oz[be],
                            (this.rnd() - 0.5) * 0.2,
                            0.05,
                            (this.rnd() - 0.5) * 0.2,
                            d,
                            (0.6 + 0.5 * this.rnd()) * j,
                            (0.025 + 0.02 * this.rnd()) * i,
                            Double.NaN,
                            this.col);
                }
                break;
            case 12:
                if (!bl) {
                    emitter.step = Math.min(emitter.step, 0.4);
                } else {
                    emitter.step += f;
                    double s = 0.62 * Math.max(0.6, Math.min(1.4, i));

                    while (emitter.step >= s) {
                        emitter.step -= s;
                        double t = f > 1.0E-6 ? clamp(1.0 - emitter.step / f, 0.0, 1.0) : 1.0;
                        double u = lerp(emitter.lx, emitter.x, t);
                        double v = lerp(emitter.lz, emitter.z, t);
                        emitter.leftFoot = !emitter.leftFoot;
                        double w = (emitter.leftFoot ? -1 : 1) * 0.13;
                        float[] x = emitter.leftFoot ? settings.c1 : settings.c2;
                        if (settings.rainbow) {
                            this.pick(emitter, settings, d, emitter.leftFoot ? 0.0 : 0.5, this.col);
                            x = this.col;
                        }

                        int y =
                                this.add(
                                        7,
                                        10,
                                        u + m * w,
                                        p,
                                        v + nx * w,
                                        0.0,
                                        0.0,
                                        0.0,
                                        d - (1.0 - t) * e,
                                        5.5 * j,
                                        0.42 * i,
                                        r,
                                        x);
                        if (y >= 0) {
                            this.yaw[y] = (float) Math.atan2(l, k);
                            this.seed[y] = emitter.leftFoot ? 0.25F : 0.75F;
                        }

                        for (int z = 0; z < 2; z++) {
                            this.add(
                                    5,
                                    11,
                                    u + m * w + (this.rnd() - 0.5) * 0.15,
                                    p + 0.05,
                                    v + nx * w + (this.rnd() - 0.5) * 0.15,
                                    0.0,
                                    0.1 + 0.1 * this.rnd(),
                                    0.0,
                                    d - (1.0 - t) * e + 0.1 * z,
                                    (1.0 + 0.6 * this.rnd()) * j,
                                    0.03 * i,
                                    r,
                                    x);
                        }
                    }
                }
        }

        if (settings.style == 11) {
            this.orbs(emitter, settings, d, e);
        }
    }

    private void orbs(TrailFx.Emitter emitter, TrailFx.Settings settings, double d, double e) {
        double f = emitter.x;
        double g = emitter.y + emitter.height * 0.55;
        double h = emitter.z;
        if (!emitter.wInit) {
            emitter.wcx = f;
            emitter.wcy = g;
            emitter.wcz = h;
            emitter.wInit = true;
            emitter.ohLast = d;
        }

        double i = 1.0 - Math.exp(-e / 0.12);
        emitter.wcx = emitter.wcx + (f - emitter.wcx) * i;
        emitter.wcy = emitter.wcy + (g - emitter.wcy) * i;
        emitter.wcz = emitter.wcz + (h - emitter.wcz) * i;
        double j = 0.62 * Math.max(0.5, settings.size);
        boolean bl = d - emitter.ohLast >= 0.022;
        if (bl) {
            emitter.ohLast = d;
        }

        for (int k = 0; k < 3; k++) {
            double l = d * (1.7 + 0.25 * k) * (k == 1 ? -1 : 1) + k * 2.0944 + emitter.seed * 6.283;
            double m = Math.sin(d * 1.3 + k * 2.1 + emitter.seed * 5.0F) * 0.32;
            emitter.ox[k] = emitter.wcx + Math.cos(l) * j;
            emitter.oy[k] = emitter.wcy + m;
            emitter.oz[k] = emitter.wcz + Math.sin(l) * j;
            if (bl) {
                int nx = emitter.ohHead[k] % 22;
                int o = (k * 22 + nx) * 3;
                emitter.oh[o] = emitter.ox[k];
                emitter.oh[o + 1] = emitter.oy[k];
                emitter.oh[o + 2] = emitter.oz[k];
                emitter.ohHead[k] = (nx + 1) % 22;
                if (emitter.ohCount[k] < 22) {
                    emitter.ohCount[k]++;
                }
            }
        }
    }

    public void step(TrailFx.Settings settings, double d, double e) {
        e = Math.min(e, 0.05);

        for (int i = 0; i < dragK.length; i++) {
            dragK[i] = (float) (1.0 - Math.exp(-DRAG[i] * e));
        }

        float x = (float) (settings.windX * settings.windResponse);
        float f = (float) (settings.windZ * settings.windResponse);
        float g = (float) (d * 0.32 * Math.max(0.05, settings.speed) % 2000.0);
        float h = (float) e;
        int j = 0;

        for (int k = 0; k < this.n; k++) {
            double l = d - this.pt0[k];
            float nx = (float) (l / this.life[k]);
            if (nx >= 1.0F) {
                if (this.strand[k] >= 0) {
                    this.freeStrand[this.strandTop++] = this.strand[k];
                }

                this.remap[k] = -1;
            } else {
                byte b = this.prof[k];
                if (b != 10 && l >= 0.0) {
                    float o = -GRAV[b] + BUOY[b] * (1.0F - nx) * (1.0F - nx);
                    this.vy[k] = this.vy[k] + o * h;
                    float p = x * WIND[b];
                    float q = 0.0F;
                    float r = f * WIND[b];
                    float s = CURL[b];
                    if (s > 0.0F) {
                        curl(
                                (float) (this.px[k] % 512.0),
                                (float) this.py[k],
                                (float) (this.pz[k] % 512.0),
                                g + this.seed[k] * 0.3F,
                                b == 1 || b == 9,
                                this.curlOut);
                        float t = s * (0.45F + 0.55F * Math.min(1.0F, nx * 2.0F));
                        p += this.curlOut[0] * t;
                        q += this.curlOut[1] * t;
                        r += this.curlOut[2] * t;
                    }

                    if (b == 1) {
                        float bc =
                                (3.2F + 2.4F * this.seed[k]) * (this.seed[k] > 0.5F ? 1.0F : -1.0F);
                        float u = (float) l * bc + this.seed[k] * 40.0F;
                        float v = 1.1F;
                        p += fsin(u + 1.5708F) * v;
                        r += fsin(u) * v;
                        q += fsin(u * 0.5F + 1.0F) * v * 0.35F;
                    }

                    float bd = dragK[b];
                    this.vx[k] = this.vx[k] + (p - this.vx[k]) * bd;
                    this.vy[k] = this.vy[k] + (q - this.vy[k]) * bd;
                    this.vz[k] = this.vz[k] + (r - this.vz[k]) * bd;
                    this.px[k] = this.px[k] + this.vx[k] * e;
                    this.py[k] = this.py[k] + this.vy[k] * e;
                    this.pz[k] = this.pz[k] + this.vz[k] * e;
                    double be = this.pgy[k];
                    if (!Double.isNaN(be)) {
                        switch (GMODE[b]) {
                            case 1:
                                if (this.py[k] < be + 0.02 && this.vy[k] < 0.0F) {
                                    this.py[k] = be + 0.02;
                                    this.vy[k] = -this.vy[k] * 0.32F;
                                    this.vx[k] = this.vx[k] * 0.62F;
                                    this.vz[k] = this.vz[k] * 0.62F;
                                }
                                break;
                            case 2:
                                double w = be + this.puffRadius(k, nx) * 0.62;
                                if (this.py[k] < w) {
                                    this.py[k] = w;
                                    if (this.vy[k] < 0.0F) {
                                        this.vy[k] = 0.0F;
                                    }
                                }
                                break;
                            case 3:
                                if (this.py[k] < be + 0.03) {
                                    this.py[k] = be + 0.03;
                                    this.vx[k] = this.vy[k] = this.vz[k] = 0.0F;
                                }
                        }
                    }
                }

                short ba = this.strand[k];
                if (ba >= 0 && d - this.hLast[ba] >= (this.prof[k] == 9 ? 0.03 : 0.095)) {
                    this.hLast[ba] = d;
                    int bb = ba * 16 + this.hHead[ba];
                    this.hx[bb] = this.px[k];
                    this.hy[bb] = this.py[k];
                    this.hz[bb] = this.pz[k];
                    this.hHead[ba] = (this.hHead[ba] + 1) % 16;
                    if (this.hCount[ba] < 16) {
                        this.hCount[ba]++;
                    }
                }

                if (j != k) {
                    this.copy(k, j);
                }

                this.remap[k] = j++;
            }
        }

        this.n = j;
        int y = 0;

        for (int z = 0; z < this.ordN; z++) {
            int m = this.ord[z] < 4096 ? this.remap[this.ord[z]] : -1;
            if (m >= 0) {
                this.ord[y++] = m;
            }
        }

        this.ordN = y;
    }

    private void copy(int i, int j) {
        this.px[j] = this.px[i];
        this.py[j] = this.py[i];
        this.pz[j] = this.pz[i];
        this.pt0[j] = this.pt0[i];
        this.pgy[j] = this.pgy[i];
        this.vx[j] = this.vx[i];
        this.vy[j] = this.vy[i];
        this.vz[j] = this.vz[i];
        this.life[j] = this.life[i];
        this.size[j] = this.size[i];
        this.seed[j] = this.seed[i];
        this.cr[j] = this.cr[i];
        this.cg[j] = this.cg[i];
        this.cb[j] = this.cb[i];
        this.yaw[j] = this.yaw[i];
        this.kind[j] = this.kind[i];
        this.prof[j] = this.prof[i];
        this.strand[j] = this.strand[i];
    }

    private float puffRadius(int i, float f) {
        float g = this.size[i];

        return switch (this.kind[i]) {
            case 0 -> g * (1.0F + 2.8F * (1.0F - (float) Math.exp(-2.2F * f)));
            case 1 -> g * (1.0F + 2.0F * (1.0F - (float) Math.exp(-2.6F * f)));
            case 2 -> g * (0.75F + 0.9F * f) * (1.0F - 0.55F * f * f * f);
            case 3 -> g * (1.0F + 2.4F * (1.0F - (float) Math.exp(-2.0F * f)));
            default -> g;
        };
    }

    static void curl(float f, float g, float h, float i, boolean bl, float[] j) {
        float k = 1.9F;
        float l = 1.45F;
        float m = fsin(k * g + i * 1.3F);
        float nx = fsin(k * g + i * 1.3F + 1.5708F);
        float o = fsin(l * h - i * 0.9F + 1.7F);
        float p = fsin(l * h - i * 0.9F + 3.2708F);
        float q = fsin(k * h + i * 1.1F + 0.6F);
        float r = fsin(k * h + i * 1.1F + 2.1708F);
        float s = fsin(l * f - i * 0.7F + 2.9F);
        float t = fsin(l * f - i * 0.7F + 4.4708F);
        float u = fsin(k * f + i * 1.2F + 4.1F);
        float v = fsin(k * f + i * 1.2F + 5.6708F);
        float w = fsin(l * g - i * 0.8F + 0.3F);
        float x = fsin(l * g - i * 0.8F + 1.8708F);
        float y = u * (-l * w) - k * r * t;
        float z = m * (-l * o) - k * v * x;
        float ba = q * (-l * s) - k * nx * p;
        if (bl) {
            float bb = 4.3F;
            float bc = 3.6F;
            float bd = i * 1.7F;
            float be = fsin(bb * g + bd + 2.2F);
            float bf = fsin(bb * g + bd + 3.7708F);
            float bg = fsin(bc * h - bd + 0.4F);
            float bh = fsin(bc * h - bd + 1.9708F);
            float bi = fsin(bb * h + bd + 5.1F);
            float bj = fsin(bb * h + bd + 6.6708F);
            float bk = fsin(bc * f - bd + 1.3F);
            float bm = fsin(bc * f - bd + 2.8708F);
            float bn = fsin(bb * f + bd + 3.3F);
            float bo = fsin(bb * f + bd + 4.8708F);
            float bp = fsin(bc * g - bd + 4.4F);
            float bq = fsin(bc * g - bd + 5.9708F);
            float br = 0.4F;
            y += br * (bn * (-bc * bp) - bb * bj * bm);
            z += br * (be * (-bc * bg) - bb * bo * bq);
            ba += br * (bi * (-bc * bk) - bb * bf * bh);
        }

        j[0] = y * 0.35F;
        j[1] = z * 0.35F;
        j[2] = ba * 0.35F;
    }

    static float fsin(float f) {
        float g = f * 0.15915494F;
        g -= (float) Math.floor(g + 0.5F);
        float h = 8.0F * g - 16.0F * g * Math.abs(g);
        return 0.225F * (h * Math.abs(h) - h) + h;
    }

    public void buildParticles(
            TrailFx.Sink sink,
            TrailFx.Settings settings,
            double d,
            double[] e,
            float[] f,
            float[] g,
            float[] h) {
        float i = (float) settings.opacity;

        for (int j = 0; j < this.ordN; j++) {
            int k = this.ord[j];
            this.depth[k] =
                    (float)
                            ((this.px[k] - e[0]) * h[0]
                                    + (this.py[k] - e[1]) * h[1]
                                    + (this.pz[k] - e[2]) * h[2]);
        }

        for (int nx = 1; nx < this.ordN; nx++) {
            int p = this.ord[nx];
            float l = this.depth[p];

            int m;
            for (m = nx - 1; m >= 0 && this.depth[this.ord[m]] < l; m--) {
                this.ord[m + 1] = this.ord[m];
            }

            this.ord[m + 1] = p;
        }

        for (int o = 0; o < this.ordN; o++) {
            this.particle(sink, this.ord[o], settings, d, e, f, g, h, i);
        }

        for (TrailFx.Emitter emitter : this.emitters) {
            if (emitter.used && emitter.wInit && settings.style == 11 && d - emitter.seen < 0.25) {
                this.drawOrbs(sink, emitter, settings, d, e, f, g, h, i);
            }
        }
    }

    private void particle(
            TrailFx.Sink sink,
            int i,
            TrailFx.Settings settings,
            double d,
            double[] e,
            float[] f,
            float[] g,
            float[] h,
            float j) {
        double k = d - this.pt0[i];
        if (k < 0.0) {
            k = 0.0;
        }

        float l = (float) (k / this.life[i]);
        if (!(l >= 1.0F)) {
            float m = (float) (this.px[i] - e[0]);
            float nx = (float) (this.py[i] - e[1]);
            float o = (float) (this.pz[i] - e[2]);
            float p = (float) Math.sqrt(m * m + nx * nx + o * o);
            float q = this.kind[i] + this.seed[i] * 0.999F;
            float r = this.cr[i];
            float s = this.cg[i];
            float t = this.cb[i];
            switch (this.kind[i]) {
                case 0:
                case 1:
                case 2:
                case 3:
                    float be = this.puffRadius(i, l);
                    float bh = smooth(0.0F, this.kind[i] == 2 ? 0.08F : 0.14F, l);
                    float bk = 1.0F - smooth(this.kind[i] == 2 ? 0.55F : 0.35F, 1.0F, l);
                    float bm = this.kind[i] == 2 ? 1.0F : (float) Math.pow(this.size[i] / be, 0.9);
                    float bp = j * bh * bk * (0.45F + 0.55F * bm);
                    if (this.kind[i] == 3) {
                        bp *= 0.55F;
                    }

                    billboard(sink, m, nx, o, be, be, f, g, r, s, t, bp, q, l);
                    break;
                case 4:
                    float bd = 1.0F - l;
                    if (this.prof[i] == 8) {
                        bd = (float) Math.exp(-l * 2.6F);
                    }

                    float bg = smooth(0.45F, 1.0F, bd);
                    float bj = smooth(0.0F, 0.5F, bd);
                    float[] bl = settings.c1;
                    float[] bo = settings.c2;
                    r = mix(mix(bl[0] * 0.55F, bl[0], bj), bo[0], bg);
                    s = mix(mix(bl[1] * 0.18F, bl[1], bj), bo[1], bg);
                    t = mix(mix(bl[2] * 0.1F, bl[2], bj), bo[2], bg);
                    float br =
                            j
                                    * smooth(0.0F, 0.04F, l)
                                    * (1.0F - smooth(0.6F, 1.0F, l))
                                    * (0.35F + 0.65F * bj);
                    streak(
                            sink,
                            m,
                            nx,
                            o,
                            this.vx[i],
                            this.vy[i],
                            this.vz[i],
                            this.size[i],
                            p,
                            h,
                            f,
                            r,
                            s,
                            t,
                            br,
                            q,
                            this.prof[i] == 8 ? 0.05F : 0.03F);
                    break;
                case 5:
                    float bc = j * smooth(0.0F, 0.12F, l) * (1.0F - smooth(0.55F, 1.0F, l));
                    streak(
                            sink,
                            m,
                            nx,
                            o,
                            this.vx[i],
                            this.vy[i],
                            this.vz[i],
                            this.size[i],
                            p,
                            h,
                            f,
                            r,
                            s,
                            t,
                            bc,
                            q,
                            0.0F);
                    break;
                case 6:
                case 7:
                case 8:
                    float bb;
                    float bf;
                    if (this.kind[i] == 6) {
                        bf = this.size[i] * (0.3F + 0.7F * smooth(0.0F, 0.18F, l));
                        bb = j * (1.0F - smooth(0.6F, 1.0F, l));
                    } else if (this.kind[i] == 7) {
                        bf = this.size[i];
                        bb = j * smooth(0.0F, 0.03F, l) * (1.0F - smooth(0.45F, 1.0F, l));
                    } else {
                        bf = this.size[i] * (0.6F + 0.4F * smooth(0.0F, 0.1F, l));
                        bb = j * smooth(0.0F, 0.05F, l) * (1.0F - smooth(0.4F, 1.0F, l));
                    }

                    double bi = Double.isNaN(this.pgy[i]) ? this.py[i] : this.pgy[i];
                    float bn = (float) (bi - e[1]) + 0.012F + p * 0.0015F;
                    ground(sink, m, bn, o, bf, this.yaw[i], r, s, t, bb, q, l);
                    break;
                case 9:
                case 10:
                    short u = this.strand[i];
                    if (u < 0) {
                        return;
                    }

                    float v = j * smooth(0.0F, 0.15F, l) * (1.0F - smooth(0.45F, 1.0F, l));
                    float w =
                            this.size[i] * (this.kind[i] == 10 ? 1.0F + 1.0F * l : 1.0F - 0.4F * l);
                    int x = this.hCount[u];
                    int y = 0;

                    for (int z = 0; z < x; z++) {
                        int ba = u * 16 + ((this.hHead[u] - x + z) % 16 + 16) % 16;
                        LX[y] = (float) (this.hx[ba] - e[0]);
                        LY[y] = (float) (this.hy[ba] - e[1]);
                        LZ[y] = (float) (this.hz[ba] - e[2]);
                        y++;
                    }

                    LX[y] = m;
                    LY[y] = nx;
                    LZ[y] = o;
                    y++;
                    float bq = 0.0F;

                    for (int bs = 1; bs < y; bs++) {
                        bq +=
                                (float)
                                        Math.sqrt(
                                                sq(LX[bs] - LX[bs - 1])
                                                        + sq(LY[bs] - LY[bs - 1])
                                                        + sq(LZ[bs] - LZ[bs - 1]));
                    }

                    v *= smooth(0.15F, 0.6F, bq);
                    w = Math.min(w, bq * (this.kind[i] == 10 ? 0.05F : 0.12F));
                    line(
                            sink,
                            y,
                            w,
                            p,
                            r,
                            s,
                            t,
                            v,
                            q,
                            l,
                            this.kind[i] == 10 ? -1.0F : 0.6F,
                            this.kind[i] == 10);
            }
        }
    }

    private void drawOrbs(
            TrailFx.Sink sink,
            TrailFx.Emitter emitter,
            TrailFx.Settings settings,
            double d,
            double[] e,
            float[] f,
            float[] g,
            float[] t,
            float h) {
        for (int i = 0; i < 3; i++) {
            this.pick(emitter, settings, d, i == 1 ? 1.0 : 0.0, this.col);
            int j = emitter.ohCount[i];
            int k = 0;

            for (int l = 0; l < j; l++) {
                int m = (i * 22 + ((emitter.ohHead[i] - j + l) % 22 + 22) % 22) * 3;
                LX[k] = (float) (emitter.oh[m] - e[0]);
                LY[k] = (float) (emitter.oh[m + 1] - e[1]);
                LZ[k] = (float) (emitter.oh[m + 2] - e[2]);
                k++;
            }

            float r = (float) (emitter.ox[i] - e[0]);
            float s = (float) (emitter.oy[i] - e[1]);
            float nx = (float) (emitter.oz[i] - e[2]);
            LX[k] = r;
            LY[k] = s;
            LZ[k] = nx;
            k++;
            float o = (float) Math.sqrt(r * r + s * s + nx * nx);
            float p = (float) (0.05 * Math.max(0.5, settings.size));
            line(
                    sink,
                    k,
                    p * 0.9F,
                    o,
                    this.col[0],
                    this.col[1],
                    this.col[2],
                    h * 0.9F,
                    9.0F + emitter.seed * 0.999F,
                    0.2F,
                    1.2F);
            float q = p * 2.6F;
            billboard(
                    sink,
                    r,
                    s,
                    nx,
                    q,
                    q,
                    f,
                    g,
                    this.col[0],
                    this.col[1],
                    this.col[2],
                    h,
                    11.0F + (i * 0.31F + emitter.seed) % 1.0F * 0.999F,
                    0.0F);
        }
    }

    private static void line(
            TrailFx.Sink sink,
            int i,
            float f,
            float g,
            float h,
            float j,
            float k,
            float l,
            float m,
            float n,
            float o) {
        line(sink, i, f, g, h, j, k, l, m, n, o, false);
    }

    private static void line(
            TrailFx.Sink sink,
            int i,
            float f,
            float g,
            float h,
            float j,
            float k,
            float l,
            float m,
            float n,
            float o,
            boolean bl) {
        if (i >= 2 && !(l <= 0.003F)) {
            float p = g * 0.0022F;
            if (f < p) {
                l *= f / p;
                f = p;
            }

            float q = 0.0F;
            float r = 0.0F;
            float s = 0.0F;
            boolean bl1 = false;
            float t = 0.0F;
            float u = 0.0F;
            float v = 0.0F;
            float w = 0.0F;
            float x = 0.0F;
            float y = 0.0F;
            float z = 0.0F;
            float ba = 1.0F;
            float bb = 1.0F;

            for (int bc = 0; bc < i; bc++) {
                int bd = Math.max(0, bc - 1);
                int be = Math.min(i - 1, bc + 1);
                float bf = LX[be] - LX[bd];
                float bg = LY[be] - LY[bd];
                float bh = LZ[be] - LZ[bd];
                float bi = bg * LZ[bc] - bh * LY[bc];
                float bj = bh * LX[bc] - bf * LZ[bc];
                float bk = bf * LY[bc] - bg * LX[bc];
                float bm = (float) Math.sqrt(bi * bi + bj * bj + bk * bk);
                if (bm < 1.0E-7F) {
                    if (!bl1) {
                        continue;
                    }

                    bi = q;
                    bj = r;
                    bk = s;
                } else {
                    bi /= bm;
                    bj /= bm;
                    bk /= bm;
                    if (bl1 && bi * q + bj * r + bk * s < 0.0F) {
                        bi = -bi;
                        bj = -bj;
                        bk = -bk;
                    }
                }

                q = bi;
                r = bj;
                s = bk;
                bl1 = true;
                float bn = (float) bc / (i - 1);
                float bo =
                        o < 0.0F
                                ? f * (float) Math.pow(Math.sin(Math.PI * bn), 0.7)
                                : (bn < 0.3F
                                        ? f * (float) Math.sin((Math.PI / 2) * bn / 0.3)
                                        : f * mix(1.0F, o, smooth(0.5F, 1.0F, bn)));
                float bp = LX[bc] - bi * bo;
                float bq = LY[bc] - bj * bo;
                float br = LZ[bc] - bk * bo;
                float bs = LX[bc] + bi * bo;
                float bt = LY[bc] + bj * bo;
                float bu = LZ[bc] + bk * bo;
                float bv = 1.0F;
                float bw = 1.0F;
                if (bl) {
                    float bx = Math.max(-1.0F, Math.min(1.0F, bj * 1.6F));
                    bw = 0.15F + 0.85F * (0.5F + 0.5F * bx);
                    bv = 0.15F + 0.85F * (0.5F - 0.5F * bx);
                }

                if (bc > 0) {
                    sink.v(t, u, v, z, -1.0F, h * ba, j * ba, k * ba, l, m, n);
                    sink.v(w, x, y, z, 1.0F, h * bb, j * bb, k * bb, l, m, n);
                    sink.v(bs, bt, bu, bn, 1.0F, h * bw, j * bw, k * bw, l, m, n);
                    sink.v(t, u, v, z, -1.0F, h * ba, j * ba, k * ba, l, m, n);
                    sink.v(bs, bt, bu, bn, 1.0F, h * bw, j * bw, k * bw, l, m, n);
                    sink.v(bp, bq, br, bn, -1.0F, h * bv, j * bv, k * bv, l, m, n);
                }

                ba = bv;
                bb = bw;
                t = bp;
                u = bq;
                v = br;
                w = bs;
                x = bt;
                y = bu;
                z = bn;
            }
        }
    }

    private static void billboard(
            TrailFx.Sink sink,
            float f,
            float g,
            float h,
            float i,
            float j,
            float[] k,
            float[] l,
            float m,
            float n,
            float o,
            float p,
            float q,
            float r) {
        if (!(p <= 0.003F)) {
            float s = k[0] * i;
            float t = k[1] * i;
            float u = k[2] * i;
            float v = l[0] * j;
            float w = l[1] * j;
            float x = l[2] * j;
            quad(
                    sink, f - s - v, g - t - w, h - u - x, f + s - v, g + t - w, h + u - x,
                    f + s + v, g + t + w, h + u + x, f - s + v, g - t + w, h - u + x, -1.0F, -1.0F,
                    1.0F, 1.0F, m, n, o, p, q, r);
        }
    }

    private static void streak(
            TrailFx.Sink sink,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float l,
            float m,
            float[] n,
            float[] o,
            float p,
            float q,
            float r,
            float s,
            float t,
            float u) {
        if (!(s <= 0.003F)) {
            float v = m * 0.0024F;
            if (l < v) {
                s *= l / v * (l / v);
                l = v;
            }

            l *= 2.2F;
            float w = i * n[0] + j * n[1] + k * n[2];
            float x = i - n[0] * w;
            float y = j - n[1] * w;
            float z = k - n[2] * w;
            float ba = (float) Math.sqrt(x * x + y * y + z * z);
            float bb = ba * u;
            float bc;
            float bd;
            float be;
            if (ba > 1.0E-4F) {
                bc = x / ba;
                bd = y / ba;
                be = z / ba;
            } else {
                bc = o[0];
                bd = o[1];
                be = o[2];
                bb = 0.0F;
            }

            float bf = n[1] * be - n[2] * bd;
            float bg = n[2] * bc - n[0] * be;
            float bh = n[0] * bd - n[1] * bc;
            float bi = 1.0F + bb / l;
            float bj = l * bi;
            if (bb > 0.0F) {
                s *= Math.max(0.45F, 1.0F / (1.0F + bb / (l * 0.8F)));
            }

            float bk = f - bc * bb * 0.5F;
            float bl = g - bd * bb * 0.5F;
            float bm = h - be * bb * 0.5F;
            float bn = bc * bj;
            float bo = bd * bj;
            float bp = be * bj;
            float bq = bf * l;
            float br = bg * l;
            float bs = bh * l;
            quad(
                    sink,
                    bk - bn - bq,
                    bl - bo - br,
                    bm - bp - bs,
                    bk + bn - bq,
                    bl + bo - br,
                    bm + bp - bs,
                    bk + bn + bq,
                    bl + bo + br,
                    bm + bp + bs,
                    bk - bn + bq,
                    bl - bo + br,
                    bm - bp + bs,
                    -bi,
                    -1.0F,
                    bi,
                    1.0F,
                    p,
                    q,
                    r,
                    s,
                    t,
                    bi);
        }
    }

    private static void ground(
            TrailFx.Sink sink,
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
            float p) {
        if (!(n <= 0.003F)) {
            float q = i * 0.5F;
            float r = (float) Math.cos(j) * q;
            float s = (float) Math.sin(j) * q;
            quad(
                    sink, f - r + s, g, h - s - r, f + r + s, g, h + s - r, f + r - s, g, h + s + r,
                    f - r - s, g, h - s + r, -1.0F, -1.0F, 1.0F, 1.0F, k, l, m, n, o, p);
        }
    }

    private static void quad(
            TrailFx.Sink sink,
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
            float x,
            float y,
            float z,
            float ba) {
        sink.v(f, g, h, r, s, v, w, x, y, z, ba);
        sink.v(i, j, k, t, s, v, w, x, y, z, ba);
        sink.v(l, m, n, t, u, v, w, x, y, z, ba);
        sink.v(f, g, h, r, s, v, w, x, y, z, ba);
        sink.v(l, m, n, t, u, v, w, x, y, z, ba);
        sink.v(o, p, q, r, u, v, w, x, y, z, ba);
    }

    public void buildRibbons(TrailFx.Sink sink, TrailFx.Settings settings, double d, double[] e) {
        if (isRibbon(settings.style)) {
            for (TrailFx.Emitter emitter : this.emitters) {
                if (emitter.used && emitter.init) {
                    this.ribbon(sink, emitter, settings, d, e);
                }
            }
        }
    }

    private void ribbon(
            TrailFx.Sink sink,
            TrailFx.Emitter emitter,
            TrailFx.Settings settings,
            double d,
            double[] e) {
        double f = settings.length;
        float g = (float) (settings.style == 2 ? 0.04 : settings.height);
        int i = 0;
        boolean bl = d - emitter.seen < 0.25;
        if (bl) {
            this.qx[0] = (float) (emitter.x - e[0]);
            this.qy[0] = (float) (emitter.y + g - e[1]);
            this.qz[0] = (float) (emitter.z - e[2]);
            this.qa[0] = 0.0F;
            this.qd[0] = (float) emitter.odo;
            this.qg[0] =
                    Double.isNaN(emitter.ground)
                            ? Float.NaN
                            : (float) (emitter.ground - emitter.y) - g;
            if (emitter.count > 0) {
                int j = emitter.idx(0);
                this.qnx[0] = emitter.snx[j];
                this.qny[0] = emitter.sny[j];
                this.qnz[0] = emitter.snz[j];
            } else {
                this.qnx[0] = (float) (-emitter.fz);
                this.qny[0] = 0.0F;
                this.qnz[0] = (float) emitter.fx;
            }

            i = 1;
        }

        for (int s = 0; s < emitter.count; s++) {
            int k = emitter.idx(s);
            float h = (float) ((d - emitter.st[k]) / f);
            float l = (float) (emitter.sx[k] - e[0]);
            float m = (float) (emitter.sy[k] + g - e[1]);
            float nx = (float) (emitter.sz[k] - e[2]);
            float o = Float.isNaN(emitter.sgr[k]) ? Float.NaN : emitter.sgr[k] - g;
            if (h >= 1.0F) {
                if (i != 0) {
                    float u = this.qa[i - 1];
                    float v = (1.0F - u) / Math.max(1.0E-5F, h - u);
                    this.qx[i] = mix(this.qx[i - 1], l, v);
                    this.qy[i] = mix(this.qy[i - 1], m, v);
                    this.qz[i] = mix(this.qz[i - 1], nx, v);
                    this.qa[i] = 1.0F;
                    this.qd[i] = mix(this.qd[i - 1], (float) emitter.sod[k], v);
                    this.qg[i] = Float.isNaN(o) ? this.qg[i - 1] : o;
                    this.qnx[i] = emitter.snx[k];
                    this.qny[i] = emitter.sny[k];
                    this.qnz[i] = emitter.snz[k];
                    i++;
                }
                break;
            }

            if (i > 0) {
                float p = l - this.qx[i - 1];
                float q = m - this.qy[i - 1];
                float r = nx - this.qz[i - 1];
                if (p * p + q * q + r * r < 4.0E-4F) {
                    continue;
                }
            }

            this.qx[i] = l;
            this.qy[i] = m;
            this.qz[i] = nx;
            this.qa[i] = h;
            this.qd[i] = (float) emitter.sod[k];
            this.qg[i] = o;
            this.qnx[i] = emitter.snx[k];
            this.qny[i] = emitter.sny[k];
            this.qnz[i] = emitter.snz[k];
            if (++i >= 257) {
                break;
            }
        }

        if (i >= 2) {
            int t = this.smoothPath(i);
            this.strip(sink, emitter, settings, d, t);
        }
    }

    private int smoothPath(int i) {
        int j = 0;

        for (int k = 0; k < i - 1 && j < 1016; k++) {
            int l = k - 1;
            int m = k + 1;
            int nx = k + 2;
            float f = this.qx[k];
            float g = this.qy[k];
            float h = this.qz[k];
            float o = this.qx[m];
            float p = this.qy[m];
            float q = this.qz[m];
            float r;
            float s;
            float t;
            if (l >= 0) {
                r = this.qx[l];
                s = this.qy[l];
                t = this.qz[l];
            } else {
                r = 2.0F * f - o;
                s = 2.0F * g - p;
                t = 2.0F * h - q;
            }

            float u;
            float v;
            float w;
            if (nx < i) {
                u = this.qx[nx];
                v = this.qy[nx];
                w = this.qz[nx];
            } else {
                u = 2.0F * o - f;
                v = 2.0F * p - g;
                w = 2.0F * q - h;
            }

            float x = 0.0F;
            float y = x + knot(r, s, t, f, g, h);
            float z = y + knot(f, g, h, o, p, q);
            float ba = z + knot(o, p, q, u, v, w);
            float bb = (float) Math.sqrt(sq(o - f) + sq(p - g) + sq(q - h));
            int bc = Math.max(1, Math.min(5, (int) Math.ceil(bb / 0.07F)));

            for (int bd = 0; bd < bc; bd++) {
                float be = (float) bd / bc;
                float bf = y + (z - y) * be;
                this.dx[j] = cr3(r, f, o, u, x, y, z, ba, bf);
                this.dy[j] = cr3(s, g, p, v, x, y, z, ba, bf);
                this.dz[j] = cr3(t, h, q, w, x, y, z, ba, bf);
                this.da[j] = mix(this.qa[k], this.qa[m], be);
                this.dd[j] = mix(this.qd[k], this.qd[m], be);
                float bg = this.qg[k];
                float bh = this.qg[m];
                this.dg[j] = Float.isNaN(bg) ? bh : (Float.isNaN(bh) ? bg : mix(bg, bh, be));
                float bi = mix(this.qnx[k], this.qnx[m], be);
                float bj = mix(this.qny[k], this.qny[m], be);
                float bk = mix(this.qnz[k], this.qnz[m], be);
                this.dnx[j] = bi;
                this.dny[j] = bj;
                this.dnz[j] = bk;
                j++;
            }
        }

        this.dx[j] = this.qx[i - 1];
        this.dy[j] = this.qy[i - 1];
        this.dz[j] = this.qz[i - 1];
        this.da[j] = this.qa[i - 1];
        this.dd[j] = this.qd[i - 1];
        this.dg[j] = this.qg[i - 1];
        this.dnx[j] = this.qnx[i - 1];
        this.dny[j] = this.qny[i - 1];
        this.dnz[j] = this.qnz[i - 1];
        j++;
        this.ds[0] = 0.0F;

        for (int bl = 1; bl < j; bl++) {
            this.ds[bl] =
                    this.ds[bl - 1]
                            + (float)
                                    Math.sqrt(
                                            sq(this.dx[bl] - this.dx[bl - 1])
                                                    + sq(this.dy[bl] - this.dy[bl - 1])
                                                    + sq(this.dz[bl] - this.dz[bl - 1]));
        }

        return j;
    }

    private static float knot(float f, float g, float h, float i, float j, float k) {
        return (float) Math.max(0.001, Math.pow(sq(i - f) + sq(j - g) + sq(k - h), 0.25));
    }

    private static float cr3(
            float f, float g, float h, float i, float j, float k, float l, float m, float n) {
        float o = ((k - n) * f + (n - j) * g) / (k - j);
        float p = ((l - n) * g + (n - k) * h) / (l - k);
        float q = ((m - n) * h + (n - l) * i) / (m - l);
        float r = ((l - n) * o + (n - j) * p) / (l - j);
        float s = ((m - n) * p + (n - k) * q) / (m - k);
        return ((l - n) * r + (n - k) * s) / (l - k);
    }

    private void strip(
            TrailFx.Sink sink,
            TrailFx.Emitter emitter,
            TrailFx.Settings settings,
            double d,
            int i) {
        int j = settings.style;
        float f = this.ds[i - 1];
        if (!(f < 0.02F)) {
            float g = (float) settings.width;
            float h = (float) settings.opacity;
            float k = (float) (d * settings.speed);
            float l = (float) (1.0 / (1.0 + 0.045 * emitter.speed));
            float m = 0.0F;
            float nx = 0.0F;
            float o = 0.0F;
            boolean bl = false;
            float p = 0.0F;
            float q = 0.0F;
            float r = 0.0F;
            float s = 0.0F;
            float t = 0.0F;
            float u = 0.0F;
            float v = 0.0F;
            float w = 0.0F;
            float x = 0.0F;
            float y = 0.0F;
            float z = 0.0F;
            float ba = 0.0F;
            float bb = 0.0F;
            float bc = 0.0F;
            float bd = 0.0F;
            float be = 0.0F;
            float bf = emitter.seed;
            int bg = 0;

            for (int bh = 0; bh < i; bh++) {
                int bi = Math.max(0, bh - 1);
                int bj = Math.min(i - 1, bh + 1);
                float bk = this.dx[bj] - this.dx[bi];
                float bm = this.dy[bj] - this.dy[bi];
                float bn = this.dz[bj] - this.dz[bi];
                float bo = (float) Math.sqrt(bk * bk + bm * bm + bn * bn);
                if (!(bo < 1.0E-6F)) {
                    bk /= bo;
                    bm /= bo;
                    bn /= bo;
                    float bp = this.da[bh];
                    float bq = this.ds[bh];
                    float br = f - bq;
                    float bs = this.dx[bh];
                    float bt = this.dy[bh];
                    float bu = this.dz[bh];
                    float bv =
                            (float) Math.pow(Math.max(0.0F, 1.0F - bp), 0.6)
                                    * (0.5F + 0.5F * smooth(0.0F, 0.6F, bq))
                                    * smooth(0.0F, 0.5F, br);
                    float bw =
                            h
                                    * smooth(0.0F, 0.2F, bq)
                                    * smooth(0.0F, 0.35F, br)
                                    * (1.0F - smooth(0.4F, 1.0F, bp));
                    float cbx = 0.0F;
                    float cc = 0.0F;
                    float cd = 0.0F;
                    float ce = 0.0F;
                    float cf = 0.0F;
                    float cgx = 0.0F;
                    this.color(emitter, settings, d, bp, this.dd[bh], this.col);
                    if (j == 2) {
                        float ch = g * 4.6F * (0.35F + 0.65F * bv);
                        float ci = -bn;
                        float cj = bk;
                        float ck = (float) Math.sqrt(ci * ci + cj * cj);
                        if (ck > 1.0E-4F) {
                            ci /= ck;
                            cj /= ck;
                        } else {
                            ci = 1.0F;
                            cj = 0.0F;
                        }

                        float cl =
                                (float)
                                                (Math.sin(this.dd[bh] * 0.9 - k * 0.8 + bf * 6.0F)
                                                                * 0.22
                                                        + Math.sin(this.dd[bh] * 2.3 + k * 0.5)
                                                                * 0.08)
                                        * ch;
                        float cm = bs;
                        float cn = bt;
                        float co = bu;
                        float cp = bs + ci * cl;
                        float cq = bt + ch;
                        float crx = bu + cj * cl;
                        this.pick(emitter, settings, d, 1.0, this.colB);
                        if (settings.rainbow) {
                            this.colB[0] = this.col[0];
                            this.colB[1] = this.col[1];
                            this.colB[2] = this.col[2];
                        }

                        float cs = bw * (0.6F + 0.4F * smooth(0.0F, 1.2F, bq));
                        this.emitPair(
                                sink,
                                bg++,
                                cm,
                                cn,
                                co,
                                cp,
                                cq,
                                crx,
                                bp,
                                this.dd[bh],
                                bf,
                                this.col[0],
                                this.col[1],
                                this.col[2],
                                cs,
                                this.colB[0],
                                this.colB[1],
                                this.colB[2],
                                cs);
                    } else {
                        float bx;
                        float by;
                        float bz;
                        float ca;
                        if (j == 1) {
                            float do_xxxxxxxxxxxx = this.dnx[bh];
                            float do_x = this.dny[bh];
                            float do_xx = this.dnz[bh];
                            float do_xxx = do_xxxxxxxxxxxx * bk + do_x * bm + do_xx * bn;
                            do_xxxxxxxxxxxx -= do_xxx * bk;
                            do_x -= do_xxx * bm;
                            do_xx -= do_xxx * bn;
                            float do_xxxx =
                                    (float)
                                            Math.sqrt(
                                                    do_xxxxxxxxxxxx * do_xxxxxxxxxxxx
                                                            + do_x * do_x
                                                            + do_xx * do_xx);
                            if (do_xxxx < 1.0E-5F) {
                                if (!bl) {
                                    continue;
                                }

                                do_xxxxxxxxxxxx = m;
                                do_x = nx;
                                do_xx = o;
                            } else {
                                do_xxxxxxxxxxxx /= do_xxxx;
                                do_x /= do_xxxx;
                                do_xx /= do_xxxx;
                            }

                            float do_xxxxx = bm * do_xx - bn * do_x;
                            float do_xxxxxx = bn * do_xxxxxxxxxxxx - bk * do_xx;
                            float do_xxxxxxx = bk * do_x - bm * do_xxxxxxxxxxxx;
                            float do_xxxxxxxx =
                                    (float)
                                            ((Math.sin(this.dd[bh] * 1.15 - k * 2.4 + bf * 6.2)
                                                                    * 0.85
                                                            + Math.sin(
                                                                            this.dd[bh] * 2.9
                                                                                    - k * 3.7
                                                                                    + 1.3)
                                                                    * 0.22)
                                                    * (0.25 + 0.75 * smooth(0.0F, 1.4F, bq)));
                            float do_xxxxxxxxx = (float) Math.cos(do_xxxxxxxx);
                            float do_xxxxxxxxxx = (float) Math.sin(do_xxxxxxxx);
                            float do_xxxxxxxxxxx =
                                    do_xxxxxxxxxxxx * do_xxxxxxxxx + do_xxxxx * do_xxxxxxxxxx;
                            float ct = do_x * do_xxxxxxxxx + do_xxxxxx * do_xxxxxxxxxx;
                            float cu = do_xx * do_xxxxxxxxx + do_xxxxxxx * do_xxxxxxxxxx;
                            bx = -do_xxxxxxxxxxxx * do_xxxxxxxxxx + do_xxxxx * do_xxxxxxxxx;
                            by = -do_x * do_xxxxxxxxxx + do_xxxxxx * do_xxxxxxxxx;
                            bz = -do_xx * do_xxxxxxxxxx + do_xxxxxxx * do_xxxxxxxxx;
                            m = do_xxxxxxxxxxxx;
                            nx = do_x;
                            o = do_xx;
                            bl = true;
                            ca = g * 0.5F * 1.9F * bv * l;
                            float cv = (float) Math.sqrt(bs * bs + bt * bt + bu * bu);
                            float cw = -bs / cv;
                            float cx = -bt / cv;
                            float cy = -bu / cv;
                            float cz = do_xxxxxxxxxxx * cw + ct * cx + cu * cy;
                            float dax = smooth(-0.12F, 0.12F, cz);
                            float db = cz < 0.0F ? -do_xxxxxxxxxxx : do_xxxxxxxxxxx;
                            float dc = cz < 0.0F ? -ct : ct;
                            float ddx = cz < 0.0F ? -cu : cu;
                            float de = 0.32F * LINV;
                            float df = 0.86F * LINV;
                            float dgx = 0.4F * LINV;
                            float dh = 0.5F + 0.5F * Math.max(0.0F, db * de + dc * df + ddx * dgx);
                            float di = de + cw;
                            float dj = df + cx;
                            float dk = dgx + cy;
                            float dl = (float) Math.sqrt(di * di + dj * dj + dk * dk);
                            float dm =
                                    (float)
                                                    Math.pow(
                                                            Math.max(
                                                                    0.0F,
                                                                    (db * di + dc * dj + ddx * dk)
                                                                            / dl),
                                                            36.0)
                                            * 0.55F;
                            float dn = (float) Math.pow(1.0F - Math.abs(cz), 4.0) * 0.45F;
                            this.pick(emitter, settings, d, 1.0, this.colB);
                            float redChannel = mix(this.colB[0], this.col[0], dax);
                            float do_xxxxxxxxxxxxx = mix(this.colB[1], this.col[1], dax);
                            float do_xxxxxxxxxxxxxx = mix(this.colB[2], this.col[2], dax);
                            if (settings.rainbow) {
                                redChannel = this.col[0];
                                do_xxxxxxxxxxxxx = this.col[1];
                                do_xxxxxxxxxxxxxx = this.col[2];
                            }

                            ce = cbx = redChannel * (dh + dn) + dm;
                            cf = cc = do_xxxxxxxxxxxxx * (dh + dn) + dm;
                            cgx = cd = do_xxxxxxxxxxxxxx * (dh + dn) + dm;
                        } else {
                            bx = bm * bu - bn * bt;
                            by = bn * bs - bk * bu;
                            bz = bk * bt - bm * bs;
                            float do_xxxxxxxxxxxxxxxxxxxxxxxxx =
                                    (float) Math.sqrt(bx * bx + by * by + bz * bz);
                            float do_x = (float) Math.sqrt(bs * bs + bt * bt + bu * bu);
                            if (do_xxxxxxxxxxxxxxxxxxxxxxxxx < 0.04F * do_x) {
                                if (!bl) {
                                    if (do_xxxxxxxxxxxxxxxxxxxxxxxxx < 1.0E-6F) {
                                        continue;
                                    }

                                    bx /= do_xxxxxxxxxxxxxxxxxxxxxxxxx;
                                    by /= do_xxxxxxxxxxxxxxxxxxxxxxxxx;
                                    bz /= do_xxxxxxxxxxxxxxxxxxxxxxxxx;
                                } else {
                                    float do_xx = do_xxxxxxxxxxxxxxxxxxxxxxxxx / (0.04F * do_x);
                                    float do_xxx =
                                            do_xxxxxxxxxxxxxxxxxxxxxxxxx > 1.0E-6F
                                                    ? bx / do_xxxxxxxxxxxxxxxxxxxxxxxxx
                                                    : m;
                                    float do_xxxx =
                                            do_xxxxxxxxxxxxxxxxxxxxxxxxx > 1.0E-6F
                                                    ? by / do_xxxxxxxxxxxxxxxxxxxxxxxxx
                                                    : nx;
                                    float do_xxxxx =
                                            do_xxxxxxxxxxxxxxxxxxxxxxxxx > 1.0E-6F
                                                    ? bz / do_xxxxxxxxxxxxxxxxxxxxxxxxx
                                                    : o;
                                    if (do_xxx * m + do_xxxx * nx + do_xxxxx * o < 0.0F) {
                                        do_xxx = -do_xxx;
                                        do_xxxx = -do_xxxx;
                                        do_xxxxx = -do_xxxxx;
                                    }

                                    bx = mix(m, do_xxx, do_xx);
                                    by = mix(nx, do_xxxx, do_xx);
                                    bz = mix(o, do_xxxxx, do_xx);
                                    float do_xxxxxx =
                                            (float) Math.sqrt(bx * bx + by * by + bz * bz);
                                    bx /= do_xxxxxx;
                                    by /= do_xxxxxx;
                                    bz /= do_xxxxxx;
                                }
                            } else {
                                bx /= do_xxxxxxxxxxxxxxxxxxxxxxxxx;
                                by /= do_xxxxxxxxxxxxxxxxxxxxxxxxx;
                                bz /= do_xxxxxxxxxxxxxxxxxxxxxxxxx;
                                if (bl && bx * m + by * nx + bz * o < 0.0F) {
                                    bx = -bx;
                                    by = -by;
                                    bz = -bz;
                                }
                            }

                            m = bx;
                            nx = by;
                            o = bz;
                            bl = true;
                            float do_xx = j == 3 ? 2.6F : 2.3F;
                            ca = g * 0.5F * do_xx * (0.35F + 0.65F * bv) * l;
                            float do_xxx = do_x * 0.003F;
                            if (ca < do_xxx) {
                                bw *= ca / do_xxx;
                                ca = do_xxx;
                            }

                            ce = cbx = this.col[0];
                            cf = cc = this.col[1];
                            cgx = cd = this.col[2];
                            if (j == 0) {
                                bw *= 0.35F + 0.65F * bv;
                            }
                        }

                        float do_xxxxxxxxxxxxxxxxxxxxxxxxxxxxx = bs - bx * ca;
                        float do_x = bt - by * ca;
                        float do_xx = bu - bz * ca;
                        float do_xxx = bs + bx * ca;
                        float do_xxxx = bt + by * ca;
                        float do_xxxxx = bu + bz * ca;
                        float do_xxxxxx = this.dg[bh];
                        if (!Float.isNaN(do_xxxxxx)) {
                            float do_xxxxxxx = bt + do_xxxxxx + 0.02F;
                            if (do_x < do_xxxxxxx) {
                                do_x = do_xxxxxxx;
                            }

                            if (do_xxxx < do_xxxxxxx) {
                                do_xxxx = do_xxxxxxx;
                            }
                        }

                        if (bg++ > 0) {
                            sink.v(p, q, r, v, -1.0F, x, y, z, ba, w, bf);
                            sink.v(s, t, u, v, 1.0F, bb, bc, bd, be, w, bf);
                            sink.v(
                                    do_xxx,
                                    do_xxxx,
                                    do_xxxxx,
                                    bp,
                                    1.0F,
                                    ce,
                                    cf,
                                    cgx,
                                    bw,
                                    this.dd[bh],
                                    bf);
                            sink.v(p, q, r, v, -1.0F, x, y, z, ba, w, bf);
                            sink.v(
                                    do_xxx,
                                    do_xxxx,
                                    do_xxxxx,
                                    bp,
                                    1.0F,
                                    ce,
                                    cf,
                                    cgx,
                                    bw,
                                    this.dd[bh],
                                    bf);
                            sink.v(
                                    do_xxxxxxxxxxxxxxxxxxxxxxxxxxxxx,
                                    do_x,
                                    do_xx,
                                    bp,
                                    -1.0F,
                                    cbx,
                                    cc,
                                    cd,
                                    bw,
                                    this.dd[bh],
                                    bf);
                        }

                        p = do_xxxxxxxxxxxxxxxxxxxxxxxxxxxxx;
                        q = do_x;
                        r = do_xx;
                        s = do_xxx;
                        t = do_xxxx;
                        u = do_xxxxx;
                        v = bp;
                        w = this.dd[bh];
                        x = cbx;
                        y = cc;
                        z = cd;
                        ba = bw;
                        bb = ce;
                        bc = cf;
                        bd = cgx;
                        be = bw;
                    }
                }
            }
        }
    }

    private void emitPair(
            TrailFx.Sink sink,
            int i,
            float f,
            float g,
            float h,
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
            float w) {
        if (i > 0) {
            sink.v(
                    this.cBx, this.cBy, this.cBz, this.cA, 0.0F, this.cR0, this.cG0, this.cB0,
                    this.cA0, this.cD, o);
            sink.v(
                    this.cTx, this.cTy, this.cTz, this.cA, 1.0F, this.cR1, this.cG1, this.cB1,
                    this.cA1, this.cD, o);
            sink.v(j, k, l, m, 1.0F, t, u, v, w, n, o);
            sink.v(
                    this.cBx, this.cBy, this.cBz, this.cA, 0.0F, this.cR0, this.cG0, this.cB0,
                    this.cA0, this.cD, o);
            sink.v(j, k, l, m, 1.0F, t, u, v, w, n, o);
            sink.v(f, g, h, m, 0.0F, p, q, r, s, n, o);
        }

        this.cBx = f;
        this.cBy = g;
        this.cBz = h;
        this.cTx = j;
        this.cTy = k;
        this.cTz = l;
        this.cA = m;
        this.cD = n;
        this.cR0 = p;
        this.cG0 = q;
        this.cB0 = r;
        this.cA0 = s;
        this.cR1 = t;
        this.cG1 = u;
        this.cB1 = v;
        this.cA1 = w;
    }

    private void color(
            TrailFx.Emitter emitter,
            TrailFx.Settings settings,
            double d,
            float f,
            float g,
            float[] h) {
        if (settings.rainbow) {
            hsv((float) (g * 0.07 - d * 0.25 * settings.speed + emitter.seed), 0.7F, 1.0F, h);
        } else {
            float i = smooth(0.0F, 1.0F, f);

            for (int j = 0; j < 3; j++) {
                h[j] = settings.c1[j] + (settings.c2[j] - settings.c1[j]) * i;
            }
        }
    }

    static float smooth(float f, float g, float h) {
        float i = Math.max(0.0F, Math.min(1.0F, (h - f) / (g - f)));
        return i * i * (3.0F - 2.0F * i);
    }

    private static float mix(float f, float g, float h) {
        return f + (g - f) * h;
    }

    private static double lerp(double d, double e, double f) {
        return d + (e - d) * f;
    }

    private static float sq(float f) {
        return f * f;
    }

    private static double clamp(double d, double e, double f) {
        return Math.max(e, Math.min(f, d));
    }

    public static void hsv(float f, float g, float h, float[] i) {
        f -= (float) Math.floor(f);
        float j = Math.abs(f * 6.0F - 3.0F) - 1.0F;
        float k = 2.0F - Math.abs(f * 6.0F - 2.0F);
        float l = 2.0F - Math.abs(f * 6.0F - 4.0F);
        i[0] = h * (1.0F - g + g * Math.max(0.0F, Math.min(1.0F, j)));
        i[1] = h * (1.0F - g + g * Math.max(0.0F, Math.min(1.0F, k)));
        i[2] = h * (1.0F - g + g * Math.max(0.0F, Math.min(1.0F, l)));
    }

    public static final class Emitter {
        int id;
        boolean used;
        double seen;
        float seed;
        final double[] sx = new double[256];
        final double[] sy = new double[256];
        final double[] sz = new double[256];
        final double[] st = new double[256];
        final double[] sod = new double[256];
        final float[] stx = new float[256];
        final float[] sty = new float[256];
        final float[] stz = new float[256];
        final float[] snx = new float[256];
        final float[] sny = new float[256];
        final float[] snz = new float[256];
        final float[] sgr = new float[256];
        int head;
        int count;
        double odo;
        double x;
        double y;
        double z;
        double lx;
        double ly;
        double lz;
        double height = 1.8;
        double ground = Double.NaN;
        boolean init;
        boolean onGround;
        double speed;
        double fx = 1.0;
        double fz = 0.0;
        double ca;
        double cb;
        double cc;
        double cd;
        double step;
        boolean leftFoot;
        double wcx;
        double wcy;
        double wcz;
        boolean wInit;
        final double[] oh = new double[198];
        final int[] ohHead = new int[3];
        final int[] ohCount = new int[3];
        double ohLast;
        final double[] ox = new double[3];
        final double[] oy = new double[3];
        final double[] oz = new double[3];

        void reset() {
            this.count = 0;
            this.head = 0;
            this.init = false;
            this.wInit = false;
            this.ca = this.cb = this.cc = this.cd = this.step = 0.0;
            this.speed = 0.0;

            for (int i = 0; i < 3; i++) {
                this.ohCount[i] = 0;
                this.ohHead[i] = 0;
            }
        }

        int idx(int i) {
            return ((this.head - 1 - i) % 256 + 256) % 256;
        }
    }

    public static final class Settings {
        public int style = 4;
        public double density = 1.0;
        public double linger = 1.0;
        public double size = 1.0;
        public double windResponse = 1.0;
        public double speed = 1.0;
        public double opacity = 0.9;
        public double glow = 1.0;
        public double width = 0.3;
        public double length = 1.5;
        public double height = 0.15;
        public boolean rainbow = false;
        public final float[] c1 = new float[3];
        public final float[] c2 = new float[3];
        public int maxParticles = 1500;
        public double windX = 0.0;
        public double windZ = 0.0;
    }

    public interface Sink {
        void v(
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
                float p);
    }
}
