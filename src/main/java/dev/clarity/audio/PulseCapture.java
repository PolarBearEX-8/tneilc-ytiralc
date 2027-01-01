package dev.clarity.audio;

import com.sun.jna.Native;
import com.sun.jna.NativeLong;
import com.sun.jna.Pointer;
import com.sun.jna.ptr.IntByReference;
import java.nio.charset.StandardCharsets;

public final class PulseCapture {
    public static final String MONITOR = "@DEFAULT_MONITOR@";
    private static volatile Boolean available = null;
    private static PulseSimpleLib lib;
    private final Pointer handle;
    private final IntByReference err = new IntByReference();

    private PulseCapture(Pointer pointer) {
        this.handle = pointer;
    }

    public static synchronized boolean available() {
        if (available != null) {
            return available;
        }

        String string = System.getProperty("os.name", "").toLowerCase();
        if (!string.contains("linux") && !string.contains("bsd")) {
            available = false;
            return false;
        }

        for (String string1 : new String[] {"pulse-simple", "libpulse-simple.so.0"}) {
            try {
                lib = (PulseSimpleLib) Native.load(string1, PulseSimpleLib.class);
                available = true;
                return true;
            } catch (Throwable throwable) {
            }
        }

        available = false;
        return false;
    }

    public static PulseCapture open(String string, int i, int j, int k) {
        if (!available()) {
            return null;
        }

        PaSampleSpec paSampleSpec = new PaSampleSpec();
        paSampleSpec.format = 3;
        paSampleSpec.rate = i;
        paSampleSpec.channels = (byte) j;
        PaBufferAttr paBufferAttr = new PaBufferAttr();
        paBufferAttr.fragsize = k;
        IntByReference intByReference = new IntByReference();
        Pointer pointer =
                lib.pa_simple_new(
                        null,
                        "Minecraft (Clarity Music Beats)",
                        2,
                        string,
                        "Clarity",
                        paSampleSpec,
                        null,
                        paBufferAttr,
                        intByReference);
        return pointer == null ? null : new PulseCapture(pointer);
    }

    public boolean read(byte[] b) {
        return lib.pa_simple_read(this.handle, b, new NativeLong(b.length), this.err) >= 0;
    }

    public void close() {
        try {
            lib.pa_simple_free(this.handle);
        } catch (Throwable throwable) {
        }
    }
}
