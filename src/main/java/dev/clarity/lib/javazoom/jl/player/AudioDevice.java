package dev.clarity.lib.javazoom.jl.player;

import dev.clarity.lib.javazoom.jl.decoder.Decoder;
import dev.clarity.lib.javazoom.jl.decoder.JavaLayerException;

public interface AudioDevice {
    void open(Decoder decoder) throws JavaLayerException;

    boolean isOpen();

    void write(short[] s, int i, int j) throws JavaLayerException;

    void close();

    void flush();

    int getPosition();
}
