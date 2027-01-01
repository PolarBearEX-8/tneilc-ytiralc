package dev.clarity.modules.visual.outfit;

import java.util.ArrayList;
import java.util.List;

public final class Outfit {
    public static final int HEAD = 0;
    public static final int BODY = 1;
    public static final int ARM_R = 2;
    public static final int ARM_L = 3;
    public static final int LEG_R = 4;
    public static final int LEG_L = 5;
    public static final int PARTS = 6;
    public static final int S_HEAD = 0;
    public static final int S_CHEST = 1;
    public static final int S_LEGS = 2;
    public static final int S_FEET = 3;
    public static final int F_FRONT = 0;
    public static final int F_BACK = 1;
    public static final int F_RIGHT = 2;
    public static final int F_LEFT = 3;
    public static final int F_TOP = 4;
    public static final int F_BOTTOM = 5;
    public static final float[][] NORMALS =
            new float[][] {
                {0.0F, 0.0F, -1.0F},
                {0.0F, 0.0F, 1.0F},
                {-1.0F, 0.0F, 0.0F},
                {1.0F, 0.0F, 0.0F},
                {0.0F, -1.0F, 0.0F},
                {0.0F, 1.0F, 0.0F}
            };
    public final String name;
    public final List<Outfit.Box> boxes = new ArrayList<>();
    public int texW;
    public int texH;
    public int[] texture;

    Outfit(String string) {
        this.name = string;
    }

    Outfit.Box box(
            int i,
            int j,
            double d,
            double e,
            double f,
            double g,
            double h,
            double k,
            double l,
            Outfit.Paint paint) {
        Outfit.Box box =
                new Outfit.Box(
                        i,
                        j,
                        (float) (d - l),
                        (float) (e - l),
                        (float) (f - l),
                        (float) (d + g + l),
                        (float) (e + h + l),
                        (float) (f + k + l),
                        paint);
        this.boxes.add(box);
        return box;
    }

    Outfit.Box span(
            int i,
            int j,
            double d,
            double e,
            double f,
            double g,
            double h,
            double k,
            Outfit.Paint paint) {
        Outfit.Box box =
                new Outfit.Box(
                        i, j, (float) d, (float) e, (float) f, (float) g, (float) h, (float) k,
                        paint);
        this.boxes.add(box);
        return box;
    }

    void mirror(Outfit.Box box, Outfit.Paint paint) {
        int i =
                switch (box.part) {
                    case 2 -> 3;
                    case 3 -> 2;
                    case 4 -> 5;
                    case 5 -> 4;
                    default -> box.part;
                };
        this.boxes.add(
                new Outfit.Box(
                        i, box.slot, -box.x1, box.y0, box.z0, -box.x0, box.y1, box.z1, paint));
    }

    Outfit bake() {
        record F(Outfit.Box b, int f, int w, int h) {}

        ArrayList<F> arrayList = new ArrayList<>();

        for (Outfit.Box box : this.boxes) {
            for (int i = 0; i < 6; i++) {
                arrayList.add(new F(box, i, box.texW(i), box.texH(i)));
            }
        }

        arrayList.sort(
                (first, second) -> second.h != first.h ? second.h - first.h : second.w - first.w);
        int b = 64;

        while (true) {
            int q = 0;
            int s = 0;
            int j = 0;
            boolean bl = true;

            for (F var8 : arrayList) {
                if (var8.w > b) {
                    bl = false;
                    break;
                }

                if (q + var8.w > b) {
                    q = 0;
                    s += j;
                    j = 0;
                }

                var8.b.uv[var8.f * 4] = q;
                var8.b.uv[var8.f * 4 + 1] = s;
                var8.b.uv[var8.f * 4 + 2] = var8.w;
                var8.b.uv[var8.f * 4 + 3] = var8.h;
                q += var8.w;
                j = Math.max(j, var8.h);
            }

            int v = s + j;
            if (bl && v <= b) {
                this.texW = b;
                this.texH = b;
                this.texture = new int[this.texW * this.texH];
                float[] r = new float[3];
                float[] t = new float[3];
                float[] u = new float[3];

                for (Outfit.Box box1 : this.boxes) {
                    for (int w = 0; w < 6; w++) {
                        box1.frame(w, r, t, u);
                        int k = box1.w(w);
                        int l = box1.h(w);
                        int m = box1.u(w);
                        int n = box1.v(w);

                        for (int o = 0; o < l; o++) {
                            for (int p = 0; p < k; p++) {
                                double d = (p + 0.5) / k;
                                double e = (o + 0.5) / l;
                                double f = r[0] + t[0] * d + u[0] * e;
                                double g = r[1] + t[1] * d + u[1] * e;
                                double h = r[2] + t[2] * d + u[2] * e;
                                this.texture[(n + o) * this.texW + m + p] =
                                        box1.paint.at(box1, w, f, g, h, p, o, k, l);
                            }
                        }
                    }
                }

                return this;
            }

            b *= 2;
        }
    }

    public static final class Box {
        public final int part;
        public final int slot;
        public final float x0;
        public final float y0;
        public final float z0;
        public final float x1;
        public final float y1;
        public final float z1;
        final Outfit.Paint paint;
        final int[] uv = new int[24];

        Box(
                int i,
                int j,
                float f,
                float g,
                float h,
                float k,
                float l,
                float m,
                Outfit.Paint paint) {
            this.part = i;
            this.slot = j;
            this.paint = paint;
            this.x0 = Math.min(f, k);
            this.y0 = Math.min(g, l);
            this.z0 = Math.min(h, m);
            this.x1 = Math.max(f, k);
            this.y1 = Math.max(g, l);
            this.z1 = Math.max(h, m);
        }

        int texW(int i) {
            double d =
                    switch (i) {
                        case 2, 3 -> this.z1 - this.z0;
                        default -> this.x1 - this.x0;
                    };
            return Math.max(1, (int) Math.round(d));
        }

        int texH(int i) {
            double d = i != 4 && i != 5 ? this.y1 - this.y0 : this.z1 - this.z0;
            return Math.max(1, (int) Math.round(d));
        }

        public void frame(int i, float[] f, float[] g, float[] h) {
            switch (i) {
                case 0:
                    set(f, this.x0, this.y0, this.z0);
                    set(g, this.x1 - this.x0, 0.0F, 0.0F);
                    set(h, 0.0F, this.y1 - this.y0, 0.0F);
                    break;
                case 1:
                    set(f, this.x1, this.y0, this.z1);
                    set(g, this.x0 - this.x1, 0.0F, 0.0F);
                    set(h, 0.0F, this.y1 - this.y0, 0.0F);
                    break;
                case 2:
                    set(f, this.x0, this.y0, this.z1);
                    set(g, 0.0F, 0.0F, this.z0 - this.z1);
                    set(h, 0.0F, this.y1 - this.y0, 0.0F);
                    break;
                case 3:
                    set(f, this.x1, this.y0, this.z0);
                    set(g, 0.0F, 0.0F, this.z1 - this.z0);
                    set(h, 0.0F, this.y1 - this.y0, 0.0F);
                    break;
                case 4:
                    set(f, this.x0, this.y0, this.z1);
                    set(g, this.x1 - this.x0, 0.0F, 0.0F);
                    set(h, 0.0F, 0.0F, this.z0 - this.z1);
                    break;
                default:
                    set(f, this.x0, this.y1, this.z0);
                    set(g, this.x1 - this.x0, 0.0F, 0.0F);
                    set(h, 0.0F, 0.0F, this.z1 - this.z0);
            }
        }

        private static void set(float[] f, float g, float h, float i) {
            f[0] = g;
            f[1] = h;
            f[2] = i;
        }

        public int u(int i) {
            return this.uv[i * 4];
        }

        public int v(int i) {
            return this.uv[i * 4 + 1];
        }

        public int w(int i) {
            return this.uv[i * 4 + 2];
        }

        public int h(int i) {
            return this.uv[i * 4 + 3];
        }
    }

    public interface Paint {
        int at(Outfit.Box box, int i, double d, double e, double f, int j, int k, int l, int m);
    }
}
