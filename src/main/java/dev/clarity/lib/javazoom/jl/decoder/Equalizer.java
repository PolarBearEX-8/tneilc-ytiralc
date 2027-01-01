package dev.clarity.lib.javazoom.jl.decoder;

public final class Equalizer {
    public static final float BAND_NOT_PRESENT = Float.NEGATIVE_INFINITY;
    public static final Equalizer PASS_THRU_EQ = new Equalizer();
    private static final int BANDS = 32;
    private final float[] settings = new float[32];

    public Equalizer() {}

    public Equalizer(float[] f) {
        this.setFrom(f);
    }

    public Equalizer(Equalizer.EQFunction eQFunction) {
        this.setFrom(eQFunction);
    }

    public void setFrom(float[] f) {
        this.reset();
        int i = f.length > 32 ? 32 : f.length;

        for (int j = 0; j < i; j++) {
            this.settings[j] = this.limit(f[j]);
        }
    }

    public void setFrom(Equalizer.EQFunction eQFunction) {
        this.reset();
        byte b = 32;

        for (int i = 0; i < b; i++) {
            this.settings[i] = this.limit(eQFunction.getBand(i));
        }
    }

    public void setFrom(Equalizer equalizer1) {
        if (equalizer1 != this) {
            this.setFrom(equalizer1.settings);
        }
    }

    public void reset() {
        for (int i = 0; i < 32; i++) {
            this.settings[i] = 0.0F;
        }
    }

    public int getBandCount() {
        return this.settings.length;
    }

    public float setBand(int i, float f) {
        float g = 0.0F;
        if (i >= 0 && i < 32) {
            g = this.settings[i];
            this.settings[i] = this.limit(f);
        }

        return g;
    }

    public float getBand(int i) {
        float f = 0.0F;
        if (i >= 0 && i < 32) {
            f = this.settings[i];
        }

        return f;
    }

    private float limit(float f) {
        if (f == Float.NEGATIVE_INFINITY) {
            return f;
        } else if (f > 1.0F) {
            return 1.0F;
        } else {
            return f < -1.0F ? -1.0F : f;
        }
    }

    float[] getBandFactors() {
        float[] f = new float[32];
        int i = 0;

        for (byte b = 32; i < b; i++) {
            f[i] = this.getBandFactor(this.settings[i]);
        }

        return f;
    }

    float getBandFactor(float f) {
        return f == Float.NEGATIVE_INFINITY ? 0.0F : (float) Math.pow(2.0, f);
    }

    public abstract static class EQFunction {
        public float getBand(int i) {
            return 0.0F;
        }
    }
}
