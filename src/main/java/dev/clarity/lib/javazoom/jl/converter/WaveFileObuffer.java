package dev.clarity.lib.javazoom.jl.converter;

import dev.clarity.lib.javazoom.jl.decoder.Obuffer;

public class WaveFileObuffer extends Obuffer {
    private short[] buffer;
    private short[] bufferp;
    private int channels;
    private WaveFile outWave;
    short[] myBuffer = new short[2];

    public WaveFileObuffer(int i, int j, String string) {
        if (string == null) {
            throw new NullPointerException("FileName");
        }

        this.buffer = new short[2304];
        this.bufferp = new short[2];
        this.channels = i;

        for (int k = 0; k < i; k++) {
            this.bufferp[k] = (short) k;
        }

        this.outWave = new WaveFile();
        int l = this.outWave.OpenForWrite(string, j, (short) 16, (short) this.channels);
    }

    @Override
    public void append(int i, short s) {
        this.buffer[this.bufferp[i]] = s;
        this.bufferp[i] = (short) (this.bufferp[i] + this.channels);
    }

    @Override
    public void write_buffer(int k) {
        boolean bl = false;
        int i = 0;
        i = this.outWave.WriteData(this.buffer, this.bufferp[0]);

        for (int j = 0; j < this.channels; j++) {
            this.bufferp[j] = (short) j;
        }
    }

    @Override
    public void close() {
        this.outWave.Close();
    }

    @Override
    public void clear_buffer() {}

    @Override
    public void set_stop_flag() {}
}
