package dev.clarity.lib.javazoom.jl.decoder;

public class SampleBuffer extends Obuffer {
    private short[] buffer = new short[2304];
    private int[] bufferp = new int[2];
    private int channels;
    private int frequency;

    public SampleBuffer(int i, int j) {
        this.channels = j;
        this.frequency = i;

        for (int k = 0; k < j; k++) {
            this.bufferp[k] = (short) k;
        }
    }

    public int getChannelCount() {
        return this.channels;
    }

    public int getSampleFrequency() {
        return this.frequency;
    }

    public short[] getBuffer() {
        return this.buffer;
    }

    public int getBufferLength() {
        return this.bufferp[0];
    }

    @Override
    public void append(int i, short s) {
        this.buffer[this.bufferp[i]] = s;
        this.bufferp[i] = this.bufferp[i] + this.channels;
    }

    @Override
    public void appendSamples(int i, float[] f) {
        int j = this.bufferp[i];

        for (int k = 0; k < 32; j += this.channels) {
            float g = f[k++];
            g = g > 32767.0F ? 32767.0F : (g < -32767.0F ? -32767.0F : g);
            short s = (short) g;
            this.buffer[j] = s;
        }

        this.bufferp[i] = j;
    }

    @Override
    public void write_buffer(int i) {}

    @Override
    public void close() {}

    @Override
    public void clear_buffer() {
        for (int i = 0; i < this.channels; i++) {
            this.bufferp[i] = (short) i;
        }
    }

    @Override
    public void set_stop_flag() {}
}
