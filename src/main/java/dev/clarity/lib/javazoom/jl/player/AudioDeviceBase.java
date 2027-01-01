package dev.clarity.lib.javazoom.jl.player;

import dev.clarity.lib.javazoom.jl.decoder.Decoder;
import dev.clarity.lib.javazoom.jl.decoder.JavaLayerException;

public abstract class AudioDeviceBase implements AudioDevice {
    private boolean open = false;
    private Decoder decoder = null;

    @Override
    public synchronized void open(Decoder decoder) throws JavaLayerException {
        if (!this.isOpen()) {
            this.decoder = decoder;
            this.openImpl();
            this.setOpen(true);
        }
    }

    protected void openImpl() throws JavaLayerException {}

    protected void setOpen(boolean bl) {
        this.open = bl;
    }

    @Override
    public synchronized boolean isOpen() {
        return this.open;
    }

    @Override
    public synchronized void close() {
        if (this.isOpen()) {
            this.closeImpl();
            this.setOpen(false);
            this.decoder = null;
        }
    }

    protected void closeImpl() {}

    @Override
    public void write(short[] s, int i, int j) throws JavaLayerException {
        if (this.isOpen()) {
            this.writeImpl(s, i, j);
        }
    }

    protected void writeImpl(short[] s, int i, int j) throws JavaLayerException {}

    @Override
    public void flush() {
        if (this.isOpen()) {
            this.flushImpl();
        }
    }

    protected void flushImpl() {}

    protected Decoder getDecoder() {
        return this.decoder;
    }
}
