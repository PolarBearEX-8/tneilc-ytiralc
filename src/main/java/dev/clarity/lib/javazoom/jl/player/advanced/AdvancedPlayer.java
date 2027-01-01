package dev.clarity.lib.javazoom.jl.player.advanced;

import java.io.InputStream;
import dev.clarity.lib.javazoom.jl.decoder.Bitstream;
import dev.clarity.lib.javazoom.jl.decoder.BitstreamException;
import dev.clarity.lib.javazoom.jl.decoder.Decoder;
import dev.clarity.lib.javazoom.jl.decoder.Header;
import dev.clarity.lib.javazoom.jl.decoder.JavaLayerException;
import dev.clarity.lib.javazoom.jl.decoder.SampleBuffer;
import dev.clarity.lib.javazoom.jl.player.AudioDevice;
import dev.clarity.lib.javazoom.jl.player.FactoryRegistry;

public class AdvancedPlayer {
    private Bitstream bitstream;
    private Decoder decoder;
    private AudioDevice audio;
    private boolean closed = false;
    private boolean complete = false;
    private int lastPosition = 0;
    private PlaybackListener listener;

    public AdvancedPlayer(InputStream inputStream) throws JavaLayerException {
        this(inputStream, null);
    }

    public AdvancedPlayer(InputStream inputStream, AudioDevice audioDevice)
            throws JavaLayerException {
        this.bitstream = new Bitstream(inputStream);
        if (audioDevice != null) {
            this.audio = audioDevice;
        } else {
            this.audio = FactoryRegistry.systemRegistry().createAudioDevice();
        }

        this.audio.open(this.decoder = new Decoder());
    }

    public void play() throws JavaLayerException {
        this.play(Integer.MAX_VALUE);
    }

    public boolean play(int i) throws JavaLayerException {
        boolean bl = true;
        if (this.listener != null) {
            this.listener.playbackStarted(this.createEvent(PlaybackEvent.STARTED));
        }

        while (i-- > 0 && bl) {
            bl = this.decodeFrame();
        }

        AudioDevice audioDevice = this.audio;
        if (audioDevice != null) {
            audioDevice.flush();
            synchronized (this) {
                this.complete = !this.closed;
                this.close();
            }

            if (this.listener != null) {
                this.listener.playbackFinished(
                        this.createEvent(audioDevice, PlaybackEvent.STOPPED));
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

    protected boolean skipFrame() throws JavaLayerException {
        Header header = this.bitstream.readFrame();
        if (header == null) {
            return false;
        }

        this.bitstream.closeFrame();
        return true;
    }

    public boolean play(int i, int j) throws JavaLayerException {
        boolean bl = true;
        int k = i;

        while (k-- > 0 && bl) {
            bl = this.skipFrame();
        }

        return this.play(j - i);
    }

    private PlaybackEvent createEvent(int i) {
        return this.createEvent(this.audio, i);
    }

    private PlaybackEvent createEvent(AudioDevice audioDevice, int i) {
        return new PlaybackEvent(this, i, audioDevice.getPosition());
    }

    public void setPlayBackListener(PlaybackListener playbackListener) {
        this.listener = playbackListener;
    }

    public PlaybackListener getPlayBackListener() {
        return this.listener;
    }

    public void stop() {
        this.listener.playbackFinished(this.createEvent(PlaybackEvent.STOPPED));
        this.close();
    }
}
