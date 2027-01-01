package dev.clarity.lib.javazoom.jl.player;

import java.io.InputStream;
import dev.clarity.lib.javazoom.jl.decoder.Bitstream;
import dev.clarity.lib.javazoom.jl.decoder.BitstreamException;
import dev.clarity.lib.javazoom.jl.decoder.Decoder;
import dev.clarity.lib.javazoom.jl.decoder.Header;
import dev.clarity.lib.javazoom.jl.decoder.JavaLayerException;
import dev.clarity.lib.javazoom.jl.decoder.SampleBuffer;

public class Player {
    private int frame = 0;
    private Bitstream bitstream;
    private Decoder decoder;
    private AudioDevice audio;
    private boolean closed = false;
    private boolean complete = false;
    private int lastPosition = 0;

    public Player(InputStream inputStream) throws JavaLayerException {
        this(inputStream, null);
    }

    public Player(InputStream inputStream, AudioDevice audioDevice) throws JavaLayerException {
        this.bitstream = new Bitstream(inputStream);
        this.decoder = new Decoder();
        if (audioDevice != null) {
            this.audio = audioDevice;
        } else {
            FactoryRegistry factoryRegistry = FactoryRegistry.systemRegistry();
            this.audio = factoryRegistry.createAudioDevice();
        }

        this.audio.open(this.decoder);
    }

    public void play() throws JavaLayerException {
        this.play(Integer.MAX_VALUE);
    }

    public boolean play(int i) throws JavaLayerException {
        boolean bl = true;

        while (i-- > 0 && bl) {
            bl = this.decodeFrame();
        }

        if (!bl) {
            AudioDevice audioDevice = this.audio;
            if (audioDevice != null) {
                audioDevice.flush();
                synchronized (this) {
                    this.complete = !this.closed;
                    this.close();
                }
            }
        }

        return bl;
    }

    public synchronized void close() {
        AudioDevice audioDevice = this.audio;
        if (audioDevice != null) {
            this.closed = true;
            this.audio = null;
            audioDevice.close();
            this.lastPosition = audioDevice.getPosition();

            try {
                this.bitstream.close();
            } catch (BitstreamException bitstreamException) {
            }
        }
    }

    public synchronized boolean isComplete() {
        return this.complete;
    }

    public int getPosition() {
        int i = this.lastPosition;
        AudioDevice audioDevice = this.audio;
        if (audioDevice != null) {
            i = audioDevice.getPosition();
        }

        return i;
    }

    protected boolean decodeFrame() throws JavaLayerException {
        try {
            AudioDevice audioDevice = this.audio;
            if (audioDevice == null) {
                return false;
            }

            Header header = this.bitstream.readFrame();
            if (header == null) {
                return false;
            }

            SampleBuffer sampleBuffer =
                    (SampleBuffer) this.decoder.decodeFrame(header, this.bitstream);
            synchronized (this) {
                audioDevice = this.audio;
                if (audioDevice != null) {
                    audioDevice.write(sampleBuffer.getBuffer(), 0, sampleBuffer.getBufferLength());
                }
            }

            this.bitstream.closeFrame();
            return true;
        } catch (RuntimeException runtimeException) {
            throw new JavaLayerException("Exception decoding audio frame", runtimeException);
        }
    }
}
