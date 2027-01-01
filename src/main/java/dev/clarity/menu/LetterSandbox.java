package dev.clarity.menu;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class LetterSandbox {
    private static final int LETTERS = 7;
    private static final float UNIT = 40.0F;
    private static final float GAP = 40.0F;
    private static final float GRAVITY = 2100.0F;
    private static final float STEP = 0.004166667F;
    private static final float MOUSE_R = 20.0F;
    private static final float HOME_AFTER = 9.0F;
    private static final int MAX_BLOCKS = 24;
    private final List<LetterSandbox.Body> bodies = new ArrayList<>();
    private final List<LetterSandbox.Hit> hits = new ArrayList<>();
    private final Random rng = new Random();
    private boolean built;
    private boolean homing;
    private float floor;
    private float width;
    private float height;
    private float debt;
    private float idle;
    private float homeT;
    private float floorW;
    private float mx = -999.0F;
    private float my = -999.0F;
    private float px;
    private float py;
    private float mvx;
    private float mvy;
    private LetterSandbox.Body held;
    private float grabX;
    private float grabY;
    private final List<LetterSandbox.Body> ledges = new ArrayList<>();
    private static final float[][] VA = new float[4][2];
    private static final float[][] VB = new float[4][2];

    public boolean holding() {
        return this.held != null;
    }

    private void build() {
        this.built = true;

        for (int i = 0; i < 7; i++) {
            String[] strings = NightWorld.letter(i);
            LetterSandbox.Body body = new LetterSandbox.Body();
            body.letter = true;
            body.hx = strings[0].length() * 40.0F / 2.0F;
            body.hy = strings.length * 40.0F / 2.0F;
            body.boxes = boxes(strings, body.hx, body.hy);
            mass(body);
            this.bodies.add(body);
        }
    }

    private static float[][] boxes(String[] strings, float f, float g) {
        int i = strings[0].length();
        int j = strings.length;
        boolean[][] bl = new boolean[j][i];

        for (int k = 0; k < j; k++) {
            for (int l = 0; l < i; l++) {
                bl[k][l] = strings[k].charAt(l) == '#';
            }
        }

        ArrayList<float[]> arrayList = new ArrayList<>();

        while (true) {
            int v = 0;
            int m = 0;
            int n = 0;
            int o = 0;
            int p = 0;

            for (int q = 0; q < j; q++) {
                for (int r = 0; r < i; r++) {
                    int s = i - r;

                    for (int t = 1; q + t <= j && bl[q + t - 1][r]; t++) {
                        int u = 0;

                        while (u < s && bl[q + t - 1][r + u]) {
                            u++;
                        }

                        s = Math.min(s, u);
                        if (s * t > v) {
                            v = s * t;
                            m = r;
                            n = q;
                            o = s;
                            p = t;
                        }
                    }
                }
            }

            if (v == 0) {
                return arrayList.toArray(new float[0][]);
            }

            for (int w = n; w < n + p; w++) {
                for (int x = m; x < m + o; x++) {
                    bl[w][x] = false;
                }
            }

            arrayList.add(
                    new float[] {
                        -f + (m + o / 2.0F) * 40.0F,
                        -g + (n + p / 2.0F) * 40.0F,
                        o * 40.0F / 2.0F,
                        p * 40.0F / 2.0F
                    });
        }
    }

    private static void mass(LetterSandbox.Body body) {
        float f = 0.0F;
        float g = 0.0F;

        for (float[] h : body.boxes) {
            float i = h[2] * h[3] * 4.0F;
            f += i;
            g += i * ((h[2] * h[2] + h[3] * h[3]) / 3.0F + h[0] * h[0] + h[1] * h[1]);
            body.reach =
                    Math.max(
                            body.reach,
                            (float) Math.hypot(Math.abs(h[0]) + h[2], Math.abs(h[1]) + h[3]));
        }

        body.inv = 4000.0F / f;
        body.invI = 4000.0F / g;
    }

    private void layout(float f, float g, float h) {
        boolean bl = Math.abs(f - this.width) > 1.0F || Math.abs(h - this.floor) > 1.0F;
        this.width = f;
        this.height = g;
        this.floor = h;
        if (bl) {
            this.ledges.clear();

            for (float[] i : NightScene.ledges(f, g)) {
                LetterSandbox.Body body = new LetterSandbox.Body();
                body.fixed = true;
                body.x = (i[0] + i[2]) / 2.0F;
                body.y = (i[1] + i[3]) / 2.0F;
                body.boxes =
                        new float[][] {{0.0F, 0.0F, (i[2] - i[0]) / 2.0F, (i[3] - i[1]) / 2.0F}};
                this.ledges.add(body);
            }

            float j = -40.0F;

            for (LetterSandbox.Body body1 : this.bodies) {
                if (body1.letter) {
                    j += body1.hx * 2.0F + 40.0F;
                }
            }

            float k = f / 2.0F - j / 2.0F;

            for (LetterSandbox.Body body2 : this.bodies) {
                if (body2.letter) {
                    body2.homeX = k + body2.hx;
                    body2.homeY = this.floor - body2.hy;
                    k += body2.hx * 2.0F + 40.0F;
                    if (body2.atHome) {
                        body2.x = body2.homeX;
                        body2.y = body2.homeY;
                        body2.a = 0.0F;
                        body2.vx = body2.vy = body2.w = 0.0F;
                    } else {
                        body2.x = Math.max(body2.reach, Math.min(f - body2.reach, body2.x));
                        body2.asleep = false;
                    }
                }
            }
        }
    }

    private LetterSandbox.Body at(float f, float g) {
        for (int i = this.bodies.size() - 1; i >= 0; i--) {
            LetterSandbox.Body body = (LetterSandbox.Body) this.bodies.get(i);
            float h = f - body.x;
            float j = g - body.y;
            if (!(h * h + j * j > (body.reach + 6.0F) * (body.reach + 6.0F))) {
                float k = (float) Math.cos(body.a);
                float l = (float) Math.sin(body.a);
                float m = k * h + l * j;
                float n = -l * h + k * j;

                for (float[] o : body.boxes) {
                    if (Math.abs(m - o[0]) < o[2] + 5.0F && Math.abs(n - o[1]) < o[3] + 5.0F) {
                        return body;
                    }
                }
            }
        }

        return null;
    }

    public boolean press(float f, float g) {
        LetterSandbox.Body body = this.at(f, g);
        if (body == null) {
            return false;
        }

        this.stir(body);
        this.held = body;
        float h = f - body.x;
        float i = g - body.y;
        float j = (float) Math.cos(body.a);
        float k = (float) Math.sin(body.a);
        this.grabX = j * h + k * i;
        this.grabY = -k * h + j * i;
        return true;
    }

    public void release() {
        this.held = null;
    }

    public void blast(float f, float g) {
        this.idle = 0.0F;

        for (LetterSandbox.Body body : this.bodies) {
            float h = body.x - f;
            float i = body.y - g;
            float j = (float) Math.sqrt(h * h + i * i);
            if (!(j > 340.0F)) {
                this.stir(body);
                float k = (1.0F - j / 340.0F) * 900.0F / Math.max(j, 1.0F);
                body.vx += h * k;
                body.vy += i * k - 160.0F * (1.0F - j / 340.0F);
                body.w = body.w + (this.rng.nextFloat() - 0.5F) * 9.0F * (1.0F - j / 340.0F);
            }
        }
    }

    public void drop(float f, float g) {
        int i = 0;
        LetterSandbox.Body body = null;

        for (LetterSandbox.Body body1 : this.bodies) {
            if (!body1.letter) {
                if (body == null) {
                    body = body1;
                }

                i++;
            }
        }

        if (i >= 24 && body != this.held) {
            this.bodies.remove(body);
        }

        LetterSandbox.Body body2 = new LetterSandbox.Body();
        float h = 20.0F;
        body2.hx = body2.hy = h;
        body2.boxes = new float[][] {{0.0F, 0.0F, h, h}};
        body2.x = f;
        body2.y = g;
        body2.a = (this.rng.nextFloat() - 0.5F) * 0.7F;
        body2.w = (this.rng.nextFloat() - 0.5F) * 4.0F;
        body2.vy = 60.0F;
        body2.asleep = body2.atHome = false;
        body2.colour = this.rng.nextInt(NightScene.toys());
        mass(body2);
        this.bodies.add(body2);
        this.idle = 0.0F;
        this.homing = false;
    }

    private void stir(LetterSandbox.Body body) {
        if (!body.fixed) {
            body.asleep = body.atHome = false;
            body.still = 0.0F;
            this.idle = 0.0F;
            this.homing = false;
        }
    }

    public void mouse(float f, float g, float h, boolean bl) {
        if (bl && !(f < 0.0F)) {
            if (this.mx < -900.0F) {
                this.mvx = this.mvy = 0.0F;
            } else if (h > 0.0F) {
                float i = 1.0F - (float) Math.exp(-h * 40.0F);
                this.mvx = this.mvx + ((f - this.px) / h - this.mvx) * i;
                this.mvy = this.mvy + ((g - this.py) / h - this.mvy) * i;
            }

            this.mx = this.px = f;
            this.my = this.py = g;
        } else {
            this.mx = this.my = -999.0F;
            this.mvx = this.mvy = 0.0F;
        }
    }

    public void step(float f, float g, float h, float i) {
        if (!this.built) {
            this.build();
        }

        if (!this.bodies.isEmpty()) {
            this.layout(f, g, h);

            for (LetterSandbox.Body body : this.bodies) {
                body.glow =
                        body.glow
                                + ((body == this.held ? 1.0F : 0.0F) - body.glow)
                                        * (1.0F - (float) Math.exp(-i * 12.0F));
            }

            boolean bl = false;

            for (LetterSandbox.Body body1 : this.bodies) {
                bl |= !body1.atHome;
            }

            if (bl && this.held == null) {
                this.idle += i;
            } else if (this.held != null) {
                this.idle = 0.0F;
            }

            if (!this.homing && bl && this.idle > 9.0F) {
                this.homing = true;
                this.homeT = 0.0F;

                for (LetterSandbox.Body body2 : this.bodies) {
                    body2.delay = this.rng.nextFloat() * 0.45F;
                }
            }

            if (this.homing) {
                this.goHome(i);
            } else if (!bl && !this.near()) {
                this.debt = 0.0F;
            } else {
                for (this.debt = Math.min(this.debt + i, 0.05F);
                        this.debt >= 0.004166667F;
                        this.debt -= 0.004166667F) {
                    this.sub();
                }

                for (int j = this.bodies.size() - 1; j >= 0; j--) {
                    LetterSandbox.Body body3 = (LetterSandbox.Body) this.bodies.get(j);
                    if (Float.isNaN(body3.x + body3.y + body3.a)) {
                        body3.x = body3.homeX;
                        body3.y = body3.homeY;
                        body3.a = body3.vx = body3.vy = body3.w = 0.0F;
                    }
                }
            }
        }
    }

    private boolean near() {
        return this.mx > -900.0F
                && this.mvx * this.mvx + this.mvy * this.mvy > 3600.0F
                && this.at2(this.mx, this.my, 70.0F);
    }

    private boolean at2(float f, float g, float h) {
        for (LetterSandbox.Body body : this.bodies) {
            if (Math.abs(f - body.x) < body.reach + h && Math.abs(g - body.y) < body.reach + h) {
                return true;
            }
        }

        return false;
    }

    private void goHome(float f) {
        this.homeT += f;
        boolean bl = true;

        for (int i = this.bodies.size() - 1; i >= 0; i--) {
            LetterSandbox.Body body = (LetterSandbox.Body) this.bodies.get(i);
            if (!body.letter) {
                body.hx -= f * 60.0F;
                body.hy = body.hx;
                body.boxes[0][2] = body.boxes[0][3] = Math.max(1.0F, body.hx);
                if (body.hx <= 1.0F) {
                    this.bodies.remove(i);
                } else {
                    bl = false;
                }
            } else if (!body.atHome) {
                float g = this.homeT - body.delay;
                if (g < 0.0F) {
                    bl = false;
                } else {
                    float h = (float) Math.IEEEremainder(body.a, Math.PI * 2);
                    float j = 46.0F;
                    float k = 13.0F;
                    float l = -70.0F * Math.max(0.0F, 1.0F - g * 1.4F);
                    byte b = 4;

                    for (int m = 0; m < b; m++) {
                        float n = f / b;
                        body.vx = body.vx + ((body.homeX - body.x) * j - body.vx * k) * n;
                        body.vy = body.vy + ((body.homeY + l - body.y) * j - body.vy * k) * n;
                        body.w = body.w + (-h * j - body.w * k) * n;
                        body.x = body.x + body.vx * n;
                        body.y = body.y + body.vy * n;
                        h += body.w * n;
                    }

                    body.a = h;
                    if (g > 0.8F
                            && Math.abs(body.x - body.homeX) < 0.3F
                            && Math.abs(body.y - body.homeY) < 0.3F
                            && Math.abs(h) < 0.003F
                            && Math.abs(body.vx) + Math.abs(body.vy) < 4.0F) {
                        body.x = body.homeX;
                        body.y = body.homeY;
                        body.a = 0.0F;
                        body.vx = body.vy = body.w = 0.0F;
                        body.atHome = body.asleep = true;
                    } else {
                        bl = false;
                    }
                }
            }
        }

        if (bl) {
            this.homing = false;
            this.idle = 0.0F;
        }
    }

    private void sub() {
        float f = 0.004166667F;

        for (LetterSandbox.Body body : this.bodies) {
            if (!body.asleep) {
                body.vy += 2100.0F * f;
                body.vx *= 1.0F - 0.12F * f;
                body.w *= 1.0F - 0.5F * f;
            }
        }

        if (this.held != null && this.mx > -900.0F) {
            LetterSandbox.Body body1 = this.held;
            float q = (float) Math.cos(body1.a);
            float g = (float) Math.sin(body1.a);
            float h = q * this.grabX - g * this.grabY;
            float i = g * this.grabX + q * this.grabY;
            float j = this.mx - body1.x - h;
            float k = this.my - body1.y - i;
            float l = Math.max(-5200.0F, Math.min(5200.0F, j * 34.0F)) - (body1.vx - body1.w * i);
            float m = Math.max(-5200.0F, Math.min(5200.0F, k * 34.0F)) - (body1.vy + body1.w * h);
            float n = 0.34F / (body1.inv + body1.invI * (h * h + i * i));
            push(body1, l * n, m * n, h, i);
            body1.w *= 1.0F - 5.0F * f;
        }

        this.hits.clear();

        for (int o = 0; o < this.bodies.size(); o++) {
            LetterSandbox.Body body2 = (LetterSandbox.Body) this.bodies.get(o);
            if (!body2.asleep) {
                this.walls(body2);
            }

            this.cursor(body2);
            if (!body2.asleep) {
                for (LetterSandbox.Body body5 : this.ledges) {
                    this.pair(body2, body5);
                }
            }

            for (int r = o + 1; r < this.bodies.size(); r++) {
                LetterSandbox.Body body6 = (LetterSandbox.Body) this.bodies.get(r);
                if (!body2.asleep || !body6.asleep) {
                    float v = body6.x - body2.x;
                    float x = body6.y - body2.y;
                    float z = body2.reach + body6.reach;
                    if (v * v + x * x < z * z) {
                        this.pair(body2, body6);
                    }
                }
            }
        }

        for (LetterSandbox.Hit hit : this.hits) {
            this.ready(hit);
        }

        for (int p = 0; p < 9; p++) {
            for (LetterSandbox.Hit hit2 : this.hits) {
                this.solve(hit2);
            }
        }

        for (LetterSandbox.Body body3 : this.bodies) {
            body3.deep = 0.0F;
        }

        for (LetterSandbox.Hit hit1 : this.hits) {
            hit1.a.deep = Math.max(hit1.a.deep, hit1.depth);
            if (hit1.b != null) {
                hit1.b.deep = Math.max(hit1.b.deep, hit1.depth);
            }

            float s = Math.min(6.0F, Math.max(0.0F, hit1.depth - 0.4F) * 0.34F);
            float u = hit1.a.asleep ? 0.0F : hit1.a.inv;
            float w = hit1.b != null && !hit1.b.asleep ? hit1.b.inv : 0.0F;
            float y = u + w;
            if (!(y <= 0.0F)) {
                float ba = s / y;
                hit1.a.x = hit1.a.x - hit1.nx * ba * u;
                hit1.a.y = hit1.a.y - hit1.ny * ba * u;
                if (hit1.b != null) {
                    hit1.b.x = hit1.b.x + hit1.nx * ba * w;
                    hit1.b.y = hit1.b.y + hit1.ny * ba * w;
                }
            }
        }

        for (LetterSandbox.Body body4 : this.bodies) {
            if (!body4.asleep) {
                float t = (float) Math.sqrt(body4.vx * body4.vx + body4.vy * body4.vy);
                if (t > 5200.0F) {
                    body4.vx *= 5200.0F / t;
                    body4.vy *= 5200.0F / t;
                }

                body4.w = Math.max(-26.0F, Math.min(26.0F, body4.w));
                body4.x = body4.x + body4.vx * f;
                body4.y = body4.y + body4.vy * f;
                body4.a = body4.a + body4.w * f;
                body4.still =
                        t < 14.0F
                                        && Math.abs(body4.w) < 0.16F
                                        && body4 != this.held
                                        && body4.deep < 3.0F
                                ? body4.still + f
                                : 0.0F;
                if (body4.still > 0.45F) {
                    body4.asleep = true;
                    body4.vx = body4.vy = body4.w = 0.0F;
                }
            }
        }
    }

    private static void push(LetterSandbox.Body body, float f, float g, float h, float i) {
        if (!body.asleep) {
            body.vx = body.vx + f * body.inv;
            body.vy = body.vy + g * body.inv;
            body.w = body.w + (h * g - i * f) * body.invI;
        }
    }

    private void add(
            LetterSandbox.Body body,
            LetterSandbox.Body body1,
            float f,
            float g,
            float h,
            float i,
            float j) {
        LetterSandbox.Hit hit = new LetterSandbox.Hit();
        hit.a = body;
        hit.b = body1;
        hit.px = f;
        hit.py = g;
        hit.nx = h;
        hit.ny = i;
        hit.depth = j;
        this.hits.add(hit);
    }

    private void walls(LetterSandbox.Body body) {
        float f = (float) Math.cos(body.a);
        float g = (float) Math.sin(body.a);

        for (float[] h : body.boxes) {
            for (int i = 0; i < 4; i++) {
                float j = h[0] + ((i & 1) == 0 ? -h[2] : h[2]);
                float k = h[1] + (i < 2 ? -h[3] : h[3]);
                float l = body.x + f * j - g * k;
                float m = body.y + g * j + f * k;
                if (m > this.floor) {
                    this.add(body, null, l, m, 0.0F, 1.0F, m - this.floor);
                }

                if (m < 4.0F) {
                    this.add(body, null, l, m, 0.0F, -1.0F, 4.0F - m);
                }

                if (l < 4.0F) {
                    this.add(body, null, l, m, -1.0F, 0.0F, 4.0F - l);
                }

                if (l > this.width - 4.0F) {
                    this.add(body, null, l, m, 1.0F, 0.0F, l - this.width + 4.0F);
                }
            }
        }
    }

    private void cursor(LetterSandbox.Body body) {
        if (!(this.mx < -900.0F) && this.held == null) {
            float f = (float) Math.sqrt(this.mvx * this.mvx + this.mvy * this.mvy);
            if (!(f < 60.0F)) {
                float g = this.mx - body.x;
                float h = this.my - body.y;
                if (!(g * g + h * h > (body.reach + 20.0F) * (body.reach + 20.0F))) {
                    float i = (float) Math.cos(body.a);
                    float j = (float) Math.sin(body.a);
                    float k = i * g + j * h;
                    float l = -j * g + i * h;
                    float m = 20.0F;
                    float n = 0.0F;
                    float o = 0.0F;
                    float p = 0.0F;
                    float q = 0.0F;

                    for (float[] r : body.boxes) {
                        float s = Math.max(r[0] - r[2], Math.min(r[0] + r[2], k));
                        float t = Math.max(r[1] - r[3], Math.min(r[1] + r[3], l));
                        float u = s - k;
                        float v = t - l;
                        float w = (float) Math.sqrt(u * u + v * v);
                        if (!(w >= m)) {
                            m = w;
                            p = s;
                            q = t;
                            if (w > 0.01F) {
                                n = u / w;
                                o = v / w;
                            } else {
                                float x = Math.max(1.0F, f);
                                n = (i * this.mvx + j * this.mvy) / x;
                                o = (-j * this.mvx + i * this.mvy) / x;
                            }
                        }
                    }

                    if (!(m >= 20.0F)) {
                        float y = i * n - j * o;
                        float z = j * n + i * o;
                        float ba = i * p - j * q;
                        float bb = j * p + i * q;
                        float bc =
                                Math.min(2600.0F, this.mvx * y + this.mvy * z) * 0.85F
                                        - ((body.vx - body.w * bb) * y
                                                + (body.vy + body.w * ba) * z);
                        if (!(bc <= 0.0F)) {
                            this.stir(body);
                            float bd = ba * z - bb * y;
                            float be = bc / (body.inv + body.invI * bd * bd);
                            push(body, y * be, z * be, ba, bb);
                        }
                    }
                }
            }
        }
    }

    private static void corners(LetterSandbox.Body body, float[] f, float[][] g) {
        float h = (float) Math.cos(body.a);
        float i = (float) Math.sin(body.a);

        for (int j = 0; j < 4; j++) {
            float k = f[0] + (j != 0 && j != 3 ? f[2] : -f[2]);
            float l = f[1] + (j < 2 ? -f[3] : f[3]);
            g[j][0] = body.x + h * k - i * l;
            g[j][1] = body.y + i * k + h * l;
        }
    }

    private void pair(LetterSandbox.Body body, LetterSandbox.Body body1) {
        float f = (float) Math.cos(body.a);
        float g = (float) Math.sin(body.a);
        float h = (float) Math.cos(body1.a);
        float i = (float) Math.sin(body1.a);

        for (float[] j : body.boxes) {
            float k = body.x + f * j[0] - g * j[1];
            float l = body.y + g * j[0] + f * j[1];
            float m = j[2] + j[3];

            for (float[] n : body1.boxes) {
                float o = body1.x + h * n[0] - i * n[1];
                float p = body1.y + i * n[0] + h * n[1];
                float q = m + n[2] + n[3];
                if (!(Math.abs(o - k) > q) && !(Math.abs(p - l) > q)) {
                    corners(body, j, VA);
                    corners(body1, n, VB);
                    this.clip(body, body1, k, l, o, p, f, g, h, i);
                }
            }
        }
    }

    private void clip(
            LetterSandbox.Body body,
            LetterSandbox.Body body1,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float l,
            float m) {
        float n = Float.MAX_VALUE;
        float o = 0.0F;
        float p = 0.0F;

        for (int q = 0; q < 4; q++) {
            float r = q == 0 ? j : (q == 1 ? -k : (q == 2 ? l : -m));
            float s = q == 0 ? k : (q == 1 ? j : (q == 2 ? m : l));
            float t = Float.MAX_VALUE;
            float u = -t;
            float v = t;
            float w = -t;

            for (int x = 0; x < 4; x++) {
                float y = VA[x][0] * r + VA[x][1] * s;
                float z = VB[x][0] * r + VB[x][1] * s;
                t = Math.min(t, y);
                u = Math.max(u, y);
                v = Math.min(v, z);
                w = Math.max(w, z);
            }

            float bk = Math.min(u, w) - Math.max(t, v);
            if (bk <= 0.0F) {
                return;
            }

            if ((body1.x - body.x) * r + (body1.y - body.y) * s < 0.0F
                    != (h - f) * r + (i - g) * s < 0.0F) {
                bk += 7.0F;
            }

            if (bk < n) {
                n = bk;
                float bm = (h - f) * r + (i - g) * s < 0.0F ? -1.0F : 1.0F;
                o = r * bm;
                p = s * bm;
            }
        }

        float bc = -Float.MAX_VALUE;
        float bd = Float.MAX_VALUE;

        for (int be = 0; be < 4; be++) {
            bc = Math.max(bc, VA[be][0] * o + VA[be][1] * p);
            bd = Math.min(bd, VB[be][0] * o + VB[be][1] * p);
        }

        float bf = -p;
        float bg = o;
        float bh = -Float.MAX_VALUE;
        float bi = Float.MAX_VALUE;
        float bj = Float.MAX_VALUE;
        float bl = -bj;
        float bn = bj;
        float bo = -bj;

        for (int ba = 0; ba < 4; ba++) {
            if (VA[ba][0] * o + VA[ba][1] * p > bc - n - 0.5F) {
                float bb = VA[ba][0] * bf + VA[ba][1] * bg;
                bj = Math.min(bj, bb);
                bl = Math.max(bl, bb);
            }

            if (VB[ba][0] * o + VB[ba][1] * p < bd + n + 0.5F) {
                float bq = VB[ba][0] * bf + VB[ba][1] * bg;
                bn = Math.min(bn, bq);
                bo = Math.max(bo, bq);
            }
        }

        bh = Math.max(bj, bn);
        bi = Math.min(bl, bo);
        float bp = (bc + bd) / 2.0F;
        if (bi < bh) {
            float br = (bh + bi) / 2.0F;
            bi = br;
            bh = br;
        }

        this.add(body, body1, o * bp + bf * bh, p * bp + bg * bh, o, p, n);
        if (bi - bh > 1.5F) {
            this.add(body, body1, o * bp + bf * bi, p * bp + bg * bi, o, p, n);
        }
    }

    private void ready(LetterSandbox.Hit hit) {
        LetterSandbox.Body body = hit.a;
        LetterSandbox.Body body1 = hit.b;
        float f = -(body.vx - body.w * (hit.py - body.y));
        float g = -(body.vy + body.w * (hit.px - body.x));
        if (body1 != null) {
            f += body1.vx - body1.w * (hit.py - body1.y);
            g += body1.vy + body1.w * (hit.px - body1.x);
        }

        float h = f * hit.nx + g * hit.ny;
        if (body1 != null && h < -45.0F) {
            if (body.asleep) {
                this.stir(body);
            }

            if (body1.asleep) {
                this.stir(body1);
            }
        }

        float i = (hit.px - body.x) * hit.ny - (hit.py - body.y) * hit.nx;
        float j = (hit.px - body.x) * hit.nx + (hit.py - body.y) * hit.ny;
        float k = body.asleep ? 0.0F : body.inv + body.invI * i * i;
        float l = body.asleep ? 0.0F : body.inv + body.invI * j * j;
        if (body1 != null && !body1.asleep) {
            float m = (hit.px - body1.x) * hit.ny - (hit.py - body1.y) * hit.nx;
            float n = (hit.px - body1.x) * hit.nx + (hit.py - body1.y) * hit.ny;
            k += body1.inv + body1.invI * m * m;
            l += body1.inv + body1.invI * n * n;
        }

        hit.mn = k > 0.0F ? 1.0F / k : 0.0F;
        hit.mt = l > 0.0F ? 1.0F / l : 0.0F;
        hit.bounce = h < -90.0F ? -h * 0.32F : 0.0F;
    }

    private void solve(LetterSandbox.Hit hit) {
        if (hit.mn != 0.0F) {
            LetterSandbox.Body body = hit.a;
            LetterSandbox.Body body1 = hit.b;
            float f = hit.px - body.x;
            float g = hit.py - body.y;
            float h = body1 == null ? 0.0F : hit.px - body1.x;
            float i = body1 == null ? 0.0F : hit.py - body1.y;
            float j = -(body.vx - body.w * g);
            float k = -(body.vy + body.w * f);
            if (body1 != null) {
                j += body1.vx - body1.w * i;
                k += body1.vy + body1.w * h;
            }

            float l = (hit.bounce - (j * hit.nx + k * hit.ny)) * hit.mn;
            float m = hit.sum;
            hit.sum = Math.max(0.0F, m + l);
            l = hit.sum - m;
            push(body, -hit.nx * l, -hit.ny * l, f, g);
            if (body1 != null) {
                push(body1, hit.nx * l, hit.ny * l, h, i);
            }

            j = -(body.vx - body.w * g);
            k = -(body.vy + body.w * f);
            if (body1 != null) {
                j += body1.vx - body1.w * i;
                k += body1.vy + body1.w * h;
            }

            float n = -hit.ny;
            float o = hit.nx;
            float p = -(j * n + k * o) * hit.mt;
            float q = hit.sum * 0.5F;
            float r = hit.slide;
            hit.slide = Math.max(-q, Math.min(q, r + p));
            p = hit.slide - r;
            push(body, -n * p, -o * p, f, g);
            if (body1 != null) {
                push(body1, n * p, o * p, h, i);
            }
        }
    }

    public void feet(LetterSandbox.Foot foot) {
        for (LetterSandbox.Body body : this.bodies) {
            float f = (float) Math.cos(body.a);
            float g = (float) Math.sin(body.a);
            float h = -Float.MAX_VALUE;
            float i = Float.MAX_VALUE;
            float j = -i;

            for (float[] k : body.boxes) {
                h =
                        Math.max(
                                h,
                                body.y
                                        + g * k[0]
                                        + f * k[1]
                                        + Math.abs(g) * k[2]
                                        + Math.abs(f) * k[3]);
            }

            for (float[] p : body.boxes) {
                for (int l = 0; l < 4; l++) {
                    float m = p[0] + ((l & 1) == 0 ? -p[2] : p[2]);
                    float n = p[1] + (l < 2 ? -p[3] : p[3]);
                    if (!(body.y + g * m + f * n < h - 16.0F)) {
                        float o = body.x + f * m - g * n;
                        i = Math.min(i, o);
                        j = Math.max(j, o);
                    }
                }
            }

            foot.at(i, j, h);
        }
    }

    public void each(LetterSandbox.Each each) {
        int i = 0;

        for (LetterSandbox.Body body : this.bodies) {
            int j = body.letter ? i++ : 7 + body.colour;
            each.at(j, body.x, body.y, body.a, body.hx * 2.0F, body.glow);
        }
    }

    private static final class Body {
        float x;
        float y;
        float a;
        float vx;
        float vy;
        float w;
        float inv;
        float invI;
        float reach;
        float hx;
        float hy;
        float still;
        float delay;
        float glow;
        float deep;
        float homeX;
        float homeY;
        float[][] boxes;
        boolean letter;
        boolean fixed;
        boolean asleep = true;
        boolean atHome = true;
        int colour;
    }

    public interface Each {
        void at(int i, float f, float g, float h, float j, float k);
    }

    public interface Foot {
        void at(float f, float g, float h);
    }

    private static final class Hit {
        LetterSandbox.Body a;
        LetterSandbox.Body b;
        float px;
        float py;
        float nx;
        float ny;
        float depth;
        float mn;
        float mt;
        float sum;
        float slide;
        float bounce;
    }
}
