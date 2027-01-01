package dev.clarity.lib.javazoom.jl.decoder;

public class BitstreamException extends JavaLayerException implements BitstreamErrors {
    private int errorcode = 256;

    public BitstreamException(String string, Throwable throwable) {
        super(string, throwable);
    }

    public BitstreamException(int i, Throwable throwable) {
        this(getErrorString(i), throwable);
        this.errorcode = i;
    }

    public int getErrorCode() {
        return this.errorcode;
    }

    public static String getErrorString(int i) {
        return "Bitstream errorcode " + Integer.toHexString(i);
    }
}
