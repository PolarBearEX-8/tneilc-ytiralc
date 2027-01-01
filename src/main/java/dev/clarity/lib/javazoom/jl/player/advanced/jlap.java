package dev.clarity.lib.javazoom.jl.player.advanced;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import dev.clarity.lib.javazoom.jl.decoder.JavaLayerException;

public class jlap {
    public static void main(String[] strings) {
        jlap jlap1 = new jlap();
        if (strings.length != 1) {
            jlap1.showUsage();
            System.exit(0);
        } else {
            try {
                jlap1.play(strings[0]);
            } catch (Exception exception) {
                System.err.println(exception.getMessage());
                System.exit(0);
            }
        }
    }

    public void play(String string) throws JavaLayerException, IOException {
        jlap.InfoListener infoListener = new jlap.InfoListener();
        playMp3(new File(string), infoListener);
    }

    public void showUsage() {
        System.out.println("Usage: jla <filename>");
        System.out.println("");
        System.out.println(" e.g. : java javazoom.jl.player.advanced.jlap localfile.mp3");
    }

    public static AdvancedPlayer playMp3(File file, PlaybackListener playbackListener)
            throws IOException, JavaLayerException {
        return playMp3(file, 0, Integer.MAX_VALUE, playbackListener);
    }

    public static AdvancedPlayer playMp3(File file, int i, int j, PlaybackListener playbackListener)
            throws IOException, JavaLayerException {
        return playMp3(new BufferedInputStream(new FileInputStream(file)), i, j, playbackListener);
    }

    public static AdvancedPlayer playMp3(
            InputStream inputStream, final int i, final int j, PlaybackListener playbackListener)
            throws JavaLayerException {
        final AdvancedPlayer advancedPlayer = new AdvancedPlayer(inputStream);
        advancedPlayer.setPlayBackListener(playbackListener);
        (new Thread() {
                    @Override
                    public void run() {
                        try {
                            advancedPlayer.play(i, j);
                        } catch (Exception exception) {
                            throw new RuntimeException(exception.getMessage());
                        }
                    }
                })
                .start();
        return advancedPlayer;
    }

    public class InfoListener extends PlaybackListener {
        @Override
        public void playbackStarted(PlaybackEvent playbackEvent) {
            System.out.println("Play started from frame " + playbackEvent.getFrame());
        }

        @Override
        public void playbackFinished(PlaybackEvent playbackEvent) {
            System.out.println("Play completed at frame " + playbackEvent.getFrame());
            System.exit(0);
        }
    }
}
