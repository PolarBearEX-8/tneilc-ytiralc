package dev.clarity.lib.javazoom.jl.decoder;

import java.io.IOException;
import java.io.InputStream;

public class InputStreamSource implements Source {
    private final InputStream in;

    public InputStreamSource(InputStream inputStream) {
        if (inputStream == null) {
            throw new NullPointerException("in");
        }

        this.in = inputStream;
    }

    @Override
    public int read(byte[] b, int i, int j) throws IOException {
        return this.in.read(b, i, j);
    }

    @Override
    public boolean willReadBlock() {
        return true;
    }

    @Override
    public boolean isSeekable() {
        return false;
    }

    @Override
    public long tell() {
        return -1L;
    }

    @Override
    public long seek(long l) {
        return -1L;
    }

    @Override
    public long length() {
        return -1L;
    }
}
