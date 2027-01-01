package dev.clarity.audio;

import com.sun.jna.Library;
import com.sun.jna.NativeLong;
import com.sun.jna.Pointer;
import com.sun.jna.ptr.IntByReference;

public interface PulseSimpleLib extends Library {
    int PA_STREAM_RECORD = 2;
    int PA_SAMPLE_S16LE = 3;

    Pointer pa_simple_new(
            String string,
            String string1,
            int i,
            String string2,
            String string3,
            PaSampleSpec paSampleSpec,
            Pointer pointer,
            PaBufferAttr paBufferAttr,
            IntByReference intByReference);

    int pa_simple_read(
            Pointer pointer, byte[] b, NativeLong nativeLong, IntByReference intByReference);

    void pa_simple_free(Pointer pointer);
}
