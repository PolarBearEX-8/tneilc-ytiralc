package dev.clarity.lib.javazoom.jl.decoder;

import java.io.PrintStream;

public class JavaLayerException extends Exception {
    private Throwable exception;

    public JavaLayerException() {}

    public JavaLayerException(String string) {
        super(string);
    }

    public JavaLayerException(String string, Throwable throwable) {
        super(string);
        this.exception = throwable;
    }

    public Throwable getException() {
        return this.exception;
    }

    @Override
    public void printStackTrace() {
        this.printStackTrace(System.err);
    }

    @Override
    public void printStackTrace(PrintStream printStream) {
        if (this.exception == null) {
            super.printStackTrace(printStream);
        } else {
            this.exception.printStackTrace();
        }
    }
}
