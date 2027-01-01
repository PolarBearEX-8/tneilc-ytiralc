package dev.clarity.clickgui;

import java.util.HashMap;
import java.util.Map;

public final class Anim {
    private final Map<String, Anim.Val> vals = new HashMap<>();
    private float dt = 0.016666668F;
    private float speed = 1.0F;
    private boolean active;

    public void frame(float f, float g) {
        this.dt = Math.max(0.0F, Math.min(f, 0.05F));
        this.speed = Math.max(0.1F, g);
        this.active = false;
    }

    public boolean busy() {
        return this.active;
    }

    public float to(String string, float f, float g) {
        Anim.Val val = this.vals.computeIfAbsent(string, string1 -> new Anim.Val());
        if (!val.init) {
            val.v = f;
            val.init = true;
            return f;
        }

        float h = 1.0F - (float) Math.exp(-g * 1.5F * this.speed * this.dt);
        val.v = val.v + (f - val.v) * h;
        if (Math.abs(f - val.v) < 0.001F) {
            val.v = f;
        } else {
            this.active = true;
        }

        return val.v;
    }

    public float from(String string, float f, float g, float h) {
        Anim.Val val = (Anim.Val) this.vals.get(string);
        if (val == null) {
            val = new Anim.Val();
            val.v = f;
            val.init = true;
            this.vals.put(string, val);
        }

        return this.to(string, g, h);
    }

    public float spring(String string, float f, float g, float h) {
        Anim.Val val = this.vals.computeIfAbsent(string, string1 -> new Anim.Val());
        if (!val.init) {
            val.v = f;
            val.init = true;
            return f;
        }

        float i = this.dt * this.speed;
        int j = Math.max(1, (int) Math.ceil(i / 0.008F));
        float k = i / j;

        for (int l = 0; l < j; l++) {
            float m = (f - val.v) * g - val.vel * h;
            val.vel += m * k;
            val.v = val.v + val.vel * k;
        }

        if (Math.abs(f - val.v) < 0.001F && Math.abs(val.vel) < 0.001F) {
            val.v = f;
            val.vel = 0.0F;
        } else {
            this.active = true;
        }

        return val.v;
    }

    public void set(String string, float f) {
        Anim.Val val = this.vals.computeIfAbsent(string, string1 -> new Anim.Val());
        val.v = f;
        val.vel = 0.0F;
        val.init = true;
    }

    public void reset(String string) {
        this.vals.remove(string);
    }

    public void resetPrefix(String string) {
        this.vals.keySet().removeIf(string2 -> string2.startsWith(string));
    }

    public static float ease(float f) {
        f = Math.max(0.0F, Math.min(1.0F, f));
        return f * f * f * (f * (f * 6.0F - 15.0F) + 10.0F);
    }

    public static float easeOutBack(float f) {
        f = Math.max(0.0F, Math.min(1.0F, f));
        float g = 1.45F;
        float h = g + 1.0F;
        return 1.0F + h * (float) Math.pow(f - 1.0F, 3.0) + g * (float) Math.pow(f - 1.0F, 2.0);
    }

    public static float easeOutQuart(float f) {
        f = Math.max(0.0F, Math.min(1.0F, f));
        float g = 1.0F - f;
        return 1.0F - g * g * g * g;
    }

    public static float easeOutQuint(float f) {
        f = Math.max(0.0F, Math.min(1.0F, f));
        float g = 1.0F - f;
        return 1.0F - g * g * g * g * g;
    }

    private static final class Val {
        float v;
        float vel;
        boolean init;
    }
}
