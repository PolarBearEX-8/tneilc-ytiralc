package dev.clarity.lib.javazoom.jl.decoder;

import java.io.InputStream;

public interface JavaLayerHook {
    InputStream getResourceAsStream(String string);
}
