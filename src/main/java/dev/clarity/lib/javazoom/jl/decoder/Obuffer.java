package dev.clarity.lib.javazoom.jl.decoder;

public abstract class Obuffer {
    public static final int OBUFFERSIZE = 2304;
    public static final int MAXCHANNELS = 2;

    public abstract void append(int i, short s);

    public void appendSamples(int i, float[] f) {
        int j = 0;

        while (j < 32) {
            short s = this.clip(f[j++]);
            this.append(i, s);
        }
    }

    private final short clip(float f) {
        return f > 32767.0F ? 32767 : (f < -32768.0F ? -32768 : (short) f);
    }

    public abstract void write_buffer(int i);

    public abstract void close();

    public abstract void clear_buffer();

    public abstract void set_stop_flag();
}
