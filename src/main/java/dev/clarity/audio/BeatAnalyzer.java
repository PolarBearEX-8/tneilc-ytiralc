package dev.clarity.audio;

import javax.sound.sampled.DataLine;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Mixer;
import javax.sound.sampled.TargetDataLine;
import javax.sound.sampled.Mixer.Info;

public final class BeatAnalyzer {
    public static final int BANDS = 32;
    public static final String DESKTOP = "Desktop Audio";
    private static final int N = 1024;
    private static final int HOP = 512;
    private static final float RATE = 44100.0F;
    private static final String[] LOOPBACK_HINTS =
            new String[] {
                "monitor",
                "stereo mix",
                "loopback",
                "what u hear",
                "wave out",
                "cable output",
                "blackhole",
                "soundflower",
                "mix"
            };
    private static final float[] bands = new float[32];
    private static final float[] peaks = new float[32];
    private static volatile float bass = 0.0F;
    private static final long[] beatTimes = new long[4];
    private static final long[] beatNums = new long[4];
    private static int beatIdx = 0;
    private static long beatCount = 0L;
    private static volatile boolean running = false;
    private static volatile boolean hasAudio = false;
    private static volatile String deviceName = "";
    private static volatile boolean desktop = false;
    private static volatile float sensitivity = 1.0F;
    private static Thread thread;
    private static String wantedDevice = null;
    private static final String[] DESKTOP_NAMES =
            new String[] {
                "monitor", "stereo mix", "loopback", "what u hear", "wave out", "cable output", "blackhole", "soundflower"
            };
    private static volatile long desktopCheckedAt = 0L;
    private static volatile boolean desktopAvailable = false;

    private BeatAnalyzer() {}

    public static synchronized void start(String string) {
        String string1 = string == null ? "" : string.trim();
        if (!running || !string1.equals(wantedDevice)) {
            stop();
            wantedDevice = string1;
            running = true;
            thread = new Thread(() -> loop(string1), "clarity-music-beats");
            thread.setDaemon(true);
            thread.start();
        }
    }

    public static synchronized void stop() {
        running = false;
        if (thread != null) {
            thread.interrupt();
            thread = null;
        }

        hasAudio = false;
    }

    public static void setSensitivity(float f) {
        sensitivity = Math.max(0.1F, f);
    }

    public static boolean hasAudio() {
        return hasAudio;
    }

    public static String device() {
        return deviceName;
    }

    public static float bass() {
        return bass;
    }

    public static void copyBands(float[] f, float[] g) {
        synchronized (bands) {
            System.arraycopy(bands, 0, f, 0, 32);
            System.arraycopy(peaks, 0, g, 0, 32);
        }
    }

    public static void beatAges(float[] f, long l) {
        synchronized (beatTimes) {
            for (int i = 0; i < 4; i++) {
                long m = beatTimes[(beatIdx - 1 - i + 8) % 4];
                f[i] = m == 0L ? -1.0F : (float) ((l - m) / 1.0E9);
            }
        }
    }

    public static void beatIds(float[] f) {
        synchronized (beatTimes) {
            for (int i = 0; i < 4; i++) {
                f[i] = (float) (beatNums[(beatIdx - 1 - i + 8) % 4] % 65536L);
            }
        }
    }

    public static long beatCount() {
        synchronized (beatTimes) {
            return beatCount;
        }
    }

    private static void loop(String string) {
        TargetDataLine targetDataLine = null;
        PulseCapture pulseCapture = null;

        try {
            boolean bl =
                    string.isEmpty()
                            || string.equalsIgnoreCase("auto")
                            || string.equalsIgnoreCase("Desktop Audio");
            if (bl) {
                pulseCapture = PulseCapture.open("@DEFAULT_MONITOR@", 44100, 2, 2048);
                if (pulseCapture != null) {
                    deviceName = "Desktop Audio (what your speakers play)";
                    desktop = true;
                } else if (string.equalsIgnoreCase("Desktop Audio")) {
                }
            }

            if (pulseCapture == null) {
                targetDataLine = open(string.equalsIgnoreCase("Desktop Audio") ? "" : string);
            }

            if (pulseCapture != null || targetDataLine != null) {
                int i = pulseCapture != null ? 2 : targetDataLine.getFormat().getChannels();
                byte[] b = new byte[1024 * i];
                float[] f = new float[1024];
                float[] g = new float[1024];
                float[] h = new float[1024];
                float[] j = new float[1024];

                for (int k = 0; k < 1024; k++) {
                    j[k] = (float) (0.5 - 0.5 * Math.cos((Math.PI * 2) * k / 1023.0));
                }

                float[] bb = new float[32];
                Arrays.fill(bb, 0.001F);
                float l = 0.0F;
                float m = 0.001F;
                long n = 0L;
                int o = 0;
                hasAudio = true;

                while (running && !Thread.currentThread().isInterrupted()) {
                    int p;
                    if (pulseCapture != null) {
                        p = pulseCapture.read(b) ? b.length : -1;
                    } else {
                        p = targetDataLine.read(b, 0, b.length);
                    }

                    if (p < 0) {
                        return;
                    }

                    if (p > 0) {
                        int q = p / (2 * i);
                        System.arraycopy(f, q, f, 0, 1024 - q);

                        for (int r = 0; r < q; r++) {
                            float s = 0.0F;

                            for (int t = 0; t < i; t++) {
                                int u = (r * i + t) * 2;
                                s += (short) (b[u + 1] << 8 | b[u] & 0xFF) / 32768.0F;
                            }

                            f[1024 - q + r] = s / i;
                        }

                        o = Math.min(1024, o + q);
                        if (o >= 1024) {
                            for (int bc = 0; bc < 1024; bc++) {
                                g[bc] = f[bc] * j[bc];
                                h[bc] = 0.0F;
                            }

                            fft(g, h);
                            if (desktop) {
                                VocalOnsets.feed(
                                        g, h, 1024, 44100.0F, System.nanoTime(), 0.011609977F);
                            }

                            float[] bd = new float[32];
                            float be = 0.0F;

                            for (int bf = 0; bf < 32; bf++) {
                                double e = 40.0 * Math.pow(400.0, bf / 32.0);
                                double d = 40.0 * Math.pow(400.0, (bf + 1) / 32.0);
                                int w = Math.max(1, (int) (e * 1024.0 / 44100.0));
                                int x = Math.max(w + 1, (int) (d * 1024.0 / 44100.0));
                                float y = 0.0F;

                                for (int z = w; z < x && z < 512; z++) {
                                    y = Math.max(y, g[z] * g[z] + h[z] * h[z]);
                                }

                                float bk = (float) Math.sqrt(y);
                                bb[bf] = Math.max(Math.max(bk, 0.05F), bb[bf] * 0.9985F);
                                float ba = bk / Math.max(bb[bf], 1.0E-4F);
                                bd[bf] =
                                        (float) Math.pow(Math.min(1.0F, ba), 0.8)
                                                * Math.min(1.0F, bb[bf] * 400.0F);
                                if (d < 160.0) {
                                    be += bk;
                                }
                            }

                            float bg = sensitivity;
                            synchronized (bands) {
                                for (int v = 0; v < 32; v++) {
                                    float bj = Math.min(1.0F, bd[v] * bg);
                                    bands[v] =
                                            bj > bands[v]
                                                    ? bands[v] + (bj - bands[v]) * 0.65F
                                                    : bands[v] * 0.82F;
                                    peaks[v] = Math.max(bands[v], peaks[v] - 0.012F);
                                }
                            }

                            m = Math.max(be, m * 0.999F);
                            l = l * 0.94F + be * 0.06F;
                            float bh = be / Math.max(m, 1.0E-4F);
                            bass = bass * 0.7F + Math.min(1.0F, bh * bg) * 0.3F;
                            long bi = System.nanoTime();
                            boolean bl1 = be > 0.8F;
                            if (bl1
                                    && be > l * (1.35F / Math.max(0.3F, bg))
                                    && bh > 0.3F
                                    && bi - n > 180000000L) {
                                n = bi;
                                synchronized (beatTimes) {
                                    beatTimes[beatIdx] = bi;
                                    beatNums[beatIdx] = ++beatCount;
                                    beatIdx = (beatIdx + 1) % 4;
                                }
                            }
                        }
                    }
                }

                return;
            }
        } catch (Throwable throwable1) {
            return;
        } finally {
            hasAudio = false;
            desktop = false;
            if (targetDataLine != null) {
                try {
                    targetDataLine.stop();
                    targetDataLine.close();
                } catch (Throwable throwable) {
                }
            }

            if (pulseCapture != null) {
                pulseCapture.close();
            }
        }
    }

    private static TargetDataLine open(String string) throws Exception {
        AudioFormat[] audioFormats =
                new AudioFormat[] {
                    new AudioFormat(44100.0F, 16, 2, true, false),
                    new AudioFormat(44100.0F, 16, 1, true, false)
                };
        ArrayList<Info> arrayList = new ArrayList<>();

        for (Info info : AudioSystem.getMixerInfo()) {
            Mixer mixer = AudioSystem.getMixer(info);

            for (AudioFormat audioFormat : audioFormats) {
                if (mixer.isLineSupported(
                        new DataLine.Info(TargetDataLine.class, audioFormat))) {
                    arrayList.add(info);
                    break;
                }
            }
        }

        Info info1 = null;
        String string1 = string.toLowerCase(Locale.ROOT);
        if (!string1.isEmpty() && !string1.equals("auto")) {
            for (Info info2 : arrayList) {
                if (info2.getName().equalsIgnoreCase(string)) {
                    info1 = info2;
                    break;
                }
            }

            if (info1 == null) {
                for (Info info3 : arrayList) {
                    if (label(info3).toLowerCase(Locale.ROOT).contains(string1)) {
                        info1 = info3;
                        break;
                    }
                }
            }

            if (info1 == null) {}
        }

        if (info1 == null) {
            label81:
            for (String string2 : LOOPBACK_HINTS) {
                for (Info info5 : arrayList) {
                    if (label(info5).toLowerCase(Locale.ROOT).contains(string2)) {
                        info1 = info5;
                        break label81;
                    }
                }
            }
        }

        for (AudioFormat audioFormat1 : audioFormats) {
            try {
                DataLine.Info info4 =
                        new DataLine.Info(TargetDataLine.class, audioFormat1);
                TargetDataLine targetDataLine =
                        info1 != null
                                ? (TargetDataLine) AudioSystem.getMixer(info1).getLine(info4)
                                : (TargetDataLine) AudioSystem.getLine(info4);
                targetDataLine.open(audioFormat1, 4096 * audioFormat1.getChannels());
                targetDataLine.start();
                deviceName = info1 != null ? label(info1) : "system default input";
                desktop = info1 != null && isLoopback(label(info1));
                return targetDataLine;
            } catch (Throwable throwable) {
            }
        }

        return null;
    }

    private static String label(Info info) {
        String string1 = String.valueOf(info.getDescription());
        String string = String.valueOf(info.getName());
        return string + " (" + string1 + ")";
    }

    private static boolean isLoopback(String string) {
        String string1 = string.toLowerCase(Locale.ROOT);

        for (String string2 : DESKTOP_NAMES) {
            if (string1.contains(string2)) {
                return true;
            }
        }

        return false;
    }

    public static boolean capturingDesktop() {
        return running && hasAudio && desktop;
    }

    public static boolean desktopCaptureAvailable(String string) {
        String string1 = string == null ? "" : string.trim();
        boolean bl =
                string1.isEmpty()
                        || string1.equalsIgnoreCase("auto")
                        || string1.equalsIgnoreCase("Desktop Audio");
        if (!bl) {
            return isLoopback(string1);
        }

        long l = System.nanoTime();
        if (l - desktopCheckedAt < 30000000000L && desktopCheckedAt != 0L) {
            return desktopAvailable;
        }

        desktopCheckedAt = l;
        boolean bl1 = PulseCapture.available();
        if (!bl1) {
            try {
                AudioFormat audioFormat = new AudioFormat(44100.0F, 16, 2, true, false);

                for (Info info : AudioSystem.getMixerInfo()) {
                    if (isLoopback(label(info))
                            && AudioSystem.getMixer(info)
                                    .isLineSupported(
                                            new DataLine.Info(
                                                    TargetDataLine.class, audioFormat))) {
                        bl1 = true;
                        break;
                    }
                }
            } catch (Throwable throwable) {
            }
        }

        desktopAvailable = bl1;
        return bl1;
    }

    public static List<String> deviceNames() {
        ArrayList<String> arrayList = new ArrayList<>();
        if (PulseCapture.available()) {
            arrayList.add("Desktop Audio");
        }

        AudioFormat audioFormat = new AudioFormat(44100.0F, 16, 2, true, false);
        AudioFormat audioFormat1 = new AudioFormat(44100.0F, 16, 1, true, false);

        for (Info info : AudioSystem.getMixerInfo()) {
            try {
                Mixer mixer = AudioSystem.getMixer(info);
                if ((mixer.isLineSupported(
                                        new DataLine.Info(
                                                TargetDataLine.class, audioFormat))
                                || mixer.isLineSupported(
                                        new DataLine.Info(
                                                TargetDataLine.class, audioFormat1)))
                        && !arrayList.contains(info.getName())) {
                    arrayList.add(info.getName());
                }
            } catch (Throwable throwable) {
            }
        }

        return arrayList;
    }

    public static String listDevices() {
        ArrayList<String> arrayList = new ArrayList<>();
        AudioFormat audioFormat = new AudioFormat(44100.0F, 16, 2, true, false);

        for (Info info : AudioSystem.getMixerInfo()) {
            Mixer mixer = AudioSystem.getMixer(info);
            if (mixer.isLineSupported(
                            new DataLine.Info(
                                    TargetDataLine.class, audioFormat))
                    || mixer.isLineSupported(
                            new DataLine.Info(
                                    TargetDataLine.class,
                                    new AudioFormat(44100.0F, 16, 1, true, false)))) {
                arrayList.add(info.getName());
            }
        }

        return arrayList.toString();
    }

    private static void fft(float[] f, float[] g) {
        int i = f.length;
        int j = 1;
        int k = 0;

        while (j < i) {
            int l;
            for (l = i >> 1; (k & l) != 0; l >>= 1) {
                k ^= l;
            }

            k ^= l;
            if (j < k) {
                float h = f[j];
                f[j] = f[k];
                f[k] = h;
                h = g[j];
                g[j] = g[k];
                g[k] = h;
            }

            j++;
        }

        for (int c = 2; c <= i; c <<= 1) {
            double d = (-Math.PI * 2) / c;
            float v = (float) Math.cos(d);
            float m = (float) Math.sin(d);

            for (int b = 0; b < i; b += c) {
                float n = 1.0F;
                float o = 0.0F;

                for (int p = 0; p < c / 2; p++) {
                    int q = b + p;
                    int r = q + c / 2;
                    float s = f[r] * n - g[r] * o;
                    float t = f[r] * o + g[r] * n;
                    f[r] = f[q] - s;
                    g[r] = g[q] - t;
                    f[q] += s;
                    g[q] += t;
                    float u = n * v - o * m;
                    o = n * m + o * v;
                    n = u;
                }
            }
        }
    }
}
