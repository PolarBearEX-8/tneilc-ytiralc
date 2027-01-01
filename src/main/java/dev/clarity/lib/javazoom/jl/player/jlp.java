package dev.clarity.lib.javazoom.jl.player;

import java.io.BufferedInputStream;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import dev.clarity.lib.javazoom.jl.decoder.JavaLayerException;

public class jlp {
    private String fFilename = null;
    private boolean remote = false;

    public static void main(String[] strings) {
        byte b = 0;

        try {
            jlp jlp1 = createInstance(strings);
            if (jlp1 != null) {
                jlp1.play();
            }
        } catch (Exception exception) {
            System.err.println(exception);
            exception.printStackTrace(System.err);
            b = 1;
        }

        System.exit(b);
    }

    public static jlp createInstance(String[] strings) {
        jlp jlp1 = new jlp();
        if (!jlp1.parseArgs(strings)) {
            jlp1 = null;
        }

        return jlp1;
    }

    private jlp() {}

    public jlp(String string) {
        this.init(string);
    }

    protected void init(String string) {
        this.fFilename = string;
    }

    protected boolean parseArgs(String[] strings) {
        boolean bl = false;
        if (strings.length == 1) {
            this.init(strings[0]);
            bl = true;
            this.remote = false;
        } else if (strings.length == 2) {
            if (!strings[0].equals("-url")) {
                this.showUsage();
            } else {
                this.init(strings[1]);
                bl = true;
                this.remote = true;
            }
        } else {
            this.showUsage();
        }

        return bl;
    }

    public void showUsage() {
        System.out.println("Usage: jlp [-url] <filename>");
        System.out.println("");
        System.out.println(" e.g. : java javazoom.jl.player.jlp localfile.mp3");
        System.out.println(
                "        java javazoom.jl.player.jlp -url http://www.server.com/remotefile.mp3");
        System.out.println(
                "        java javazoom.jl.player.jlp -url http://www.shoutcastserver.com:8000");
    }

    public void play() throws JavaLayerException {
        try {
            System.out.println("playing " + this.fFilename + "...");
            InputStream inputStream = null;
            if (this.remote) {
                inputStream = this.getURLInputStream();
            } else {
                inputStream = this.getInputStream();
            }

            AudioDevice audioDevice = this.getAudioDevice();
            Player player = new Player(inputStream, audioDevice);
            player.play();
        } catch (IOException iOException) {
            throw new JavaLayerException("Problem playing file " + this.fFilename, iOException);
        } catch (Exception exception) {
            throw new JavaLayerException("Problem playing file " + this.fFilename, exception);
        }
    }

    protected InputStream getURLInputStream() throws Exception {
        URL uRL = new URL(this.fFilename);
        InputStream inputStream = uRL.openStream();
        return new BufferedInputStream(inputStream);
    }

    protected InputStream getInputStream() throws IOException {
        FileInputStream fileInputStream = new FileInputStream(this.fFilename);
        return new BufferedInputStream(fileInputStream);
    }

    protected AudioDevice getAudioDevice() throws JavaLayerException {
        return FactoryRegistry.systemRegistry().createAudioDevice();
    }
}
