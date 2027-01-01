package dev.clarity.lib.javazoom.jl.converter;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;
import dev.clarity.lib.javazoom.jl.decoder.Bitstream;
import dev.clarity.lib.javazoom.jl.decoder.Decoder;
import dev.clarity.lib.javazoom.jl.decoder.Header;
import dev.clarity.lib.javazoom.jl.decoder.JavaLayerException;
import dev.clarity.lib.javazoom.jl.decoder.Obuffer;

public class Converter {
    public synchronized void convert(String string, String string1) throws JavaLayerException {
        this.convert(string, string1, null, null);
    }

    public synchronized void convert(
            String string, String string1, Converter.ProgressListener progressListener)
            throws JavaLayerException {
        this.convert(string, string1, progressListener, null);
    }

    public void convert(
            String string,
            String string1,
            Converter.ProgressListener progressListener,
            Decoder.Params params)
            throws JavaLayerException {
        if (string1.length() == 0) {
            string1 = null;
        }

        try {
            InputStream inputStream = this.openInput(string);
            this.convert(inputStream, string1, progressListener, params);
            inputStream.close();
        } catch (IOException iOException) {
            throw new JavaLayerException(iOException.getLocalizedMessage(), iOException);
        }
    }

    public synchronized void convert(
            InputStream inputStream,
            String string,
            Converter.ProgressListener progressListener,
            Decoder.Params params)
            throws JavaLayerException {
        if (progressListener == null) {
            progressListener = Converter.PrintWriterProgressListener.newStdOut(0);
        }

        try {
            if (!(inputStream instanceof BufferedInputStream)) {
                inputStream = new BufferedInputStream(inputStream);
            }

            int i = -1;
            if (inputStream.markSupported()) {
                inputStream.mark(-1);
                i = this.countFrames(inputStream);
                inputStream.reset();
            }

            progressListener.converterUpdate(1, i, 0);
            WaveFileObuffer waveFileObuffer = null;
            Decoder decoder = new Decoder(params);
            Bitstream bitstream = new Bitstream(inputStream);
            if (i == -1) {
                i = Integer.MAX_VALUE;
            }

            int j = 0;
            long l = System.currentTimeMillis();

            try {
                for (; j < i; j++) {
                    try {
                        Header header = bitstream.readFrame();
                        if (header == null) {
                            break;
                        }

                        progressListener.readFrame(j, header);
                        if (waveFileObuffer == null) {
                            int n = header.mode() == 3 ? 1 : 2;
                            int k = header.frequency();
                            waveFileObuffer = new WaveFileObuffer(n, k, string);
                            decoder.setOutputBuffer(waveFileObuffer);
                        }

                        Obuffer obuffer = decoder.decodeFrame(header, bitstream);
                        if (obuffer != waveFileObuffer) {
                            throw new InternalError("Output buffers are different.");
                        }

                        progressListener.decodedFrame(j, header, waveFileObuffer);
                        bitstream.closeFrame();
                    } catch (Exception exception) {
                        boolean bl = !progressListener.converterException(exception);
                        if (bl) {
                            throw new JavaLayerException(
                                    exception.getLocalizedMessage(), exception);
                        }
                    }
                }
            } finally {
                if (waveFileObuffer != null) {
                    waveFileObuffer.close();
                }
            }

            int m = (int) (System.currentTimeMillis() - l);
            progressListener.converterUpdate(2, m, j);
        } catch (IOException iOException) {
            throw new JavaLayerException(iOException.getLocalizedMessage(), iOException);
        }
    }

    protected int countFrames(InputStream inputStream) {
        return -1;
    }

    protected InputStream openInput(String string) throws IOException {
        File file = new File(string);
        FileInputStream fileInputStream = new FileInputStream(file);
        return new BufferedInputStream(fileInputStream);
    }

    public static class PrintWriterProgressListener implements Converter.ProgressListener {
        public static final int NO_DETAIL = 0;
        public static final int EXPERT_DETAIL = 1;
        public static final int VERBOSE_DETAIL = 2;
        public static final int DEBUG_DETAIL = 7;
        public static final int MAX_DETAIL = 10;
        private PrintWriter pw;
        private int detailLevel;

        public static Converter.PrintWriterProgressListener newStdOut(int i) {
            return new Converter.PrintWriterProgressListener(new PrintWriter(System.out, true), i);
        }

        public PrintWriterProgressListener(PrintWriter printWriter, int i) {
            this.pw = printWriter;
            this.detailLevel = i;
        }

        public boolean isDetail(int i) {
            return this.detailLevel >= i;
        }

        @Override
        public void converterUpdate(int i, int j, int k) {
            if (this.isDetail(2)) {
                switch (i) {
                    case 2:
                        if (k == 0) {
                            k = 1;
                        }

                        this.pw.println();
                        this.pw.println(
                                "Converted "
                                        + k
                                        + " frames in "
                                        + j
                                        + " ms ("
                                        + j / k
                                        + " ms per frame.)");
                }
            }
        }

        @Override
        public void parsedFrame(int i, Header header) {
            if (i == 0 && this.isDetail(2)) {
                String string1 = header.toString();
                this.pw.println("File is a " + string1);
            } else if (this.isDetail(10)) {
                String string = header.toString();
                this.pw.println("Prased frame " + i + ": " + string);
            }
        }

        @Override
        public void readFrame(int i, Header header) {
            if (i == 0 && this.isDetail(2)) {
                String string1 = header.toString();
                this.pw.println("File is a " + string1);
            } else if (this.isDetail(10)) {
                String string = header.toString();
                this.pw.println("Read frame " + i + ": " + string);
            }
        }

        @Override
        public void decodedFrame(int i, Header header, Obuffer obuffer) {
            if (this.isDetail(10)) {
                String string = header.toString();
                this.pw.println("Decoded frame " + i + ": " + string);
                this.pw.println("Output: " + obuffer);
            } else if (this.isDetail(2)) {
                if (i == 0) {
                    this.pw.print("Converting.");
                    this.pw.flush();
                }

                if (i % 10 == 0) {
                    this.pw.print('.');
                    this.pw.flush();
                }
            }
        }

        @Override
        public boolean converterException(Throwable throwable) {
            if (this.detailLevel > 0) {
                throwable.printStackTrace(this.pw);
                this.pw.flush();
            }

            return false;
        }
    }

    public interface ProgressListener {
        int UPDATE_FRAME_COUNT = 1;
        int UPDATE_CONVERT_COMPLETE = 2;

        void converterUpdate(int i, int j, int k);

        void parsedFrame(int i, Header header);

        void readFrame(int i, Header header);

        void decodedFrame(int i, Header header, Obuffer obuffer);

        boolean converterException(Throwable throwable);
    }
}
