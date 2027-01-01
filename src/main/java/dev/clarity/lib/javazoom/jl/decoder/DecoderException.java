package dev.clarity.lib.javazoom.jl.decoder;

public class DecoderException extends JavaLayerException implements DecoderErrors {
    private int errorcode = 512;

    public DecoderException(String string, Throwable throwable) {
        super(string, throwable);
    }

    public DecoderException(int i, Throwable throwable) {
        this(getErrorString(i), throwable);
        this.errorcode = i;
    }

    public int getErrorCode() {
        return this.errorcode;
    }

    public static String getErrorString(int i) {
        return "Decoder errorcode " + Integer.toHexString(i);
    }
}
