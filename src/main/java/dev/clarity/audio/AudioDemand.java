package dev.clarity.audio;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import dev.clarity.config.ClarityConfig;

public final class AudioDemand {
    private static float wantedSensitivity = 0.0F;
    private static boolean wantedThisTick = false;

    private AudioDemand() {}

    public static void want(float f) {
        wantedThisTick = true;
        wantedSensitivity = Math.max(wantedSensitivity, f);
    }

    public static void endTick() {
        if (wantedThisTick) {
            BeatAnalyzer.setSensitivity(wantedSensitivity <= 0.0F ? 1.0F : wantedSensitivity);
            Object object = ClarityConfig.getSetting("Music Player", "Audio Device");
            BeatAnalyzer.start(object == null ? "" : String.valueOf(object));
        } else {
            BeatAnalyzer.stop();
        }

        wantedThisTick = false;
        wantedSensitivity = 0.0F;
    }

    private static float approach(float f, float g, float h, float i, float j) {
        float k = g > f ? i : j;
        return f + (g - f) * (1.0F - (float) Math.exp(-h / k));
    }

    public static float envelope(float f) {
        if (f < 0.0F) {
            return 0.0F;
        }

        float g = Math.min(1.0F, f / 0.1F);
        g = g * g * (3.0F - 2.0F * g);
        return g * (float) Math.exp(-Math.max(0.0F, f - 0.1F) * 2.4F);
    }

    public static void sample(AudioDemand.Frame frame, double d, float f) {
        long l = System.nanoTime();
        float g =
                frame.lastNanos == 0L
                        ? 0.0F
                        : Math.min(0.1F, (float) (l - frame.lastNanos) / 1.0E9F);
        frame.lastNanos = l;
        float h;
        if (BeatAnalyzer.hasAudio()) {
            BeatAnalyzer.copyBands(frame.raw, frame.peaks);
            BeatAnalyzer.beatAges(frame.beatAges, l);
            BeatAnalyzer.beatIds(frame.beatIds);
            h = BeatAnalyzer.bass();
            frame.live = true;
        } else {
            float i = (float) d;

            for (int j = 0; j < frame.raw.length; j++) {
                frame.raw[j] =
                        0.1F
                                + 0.07F * (float) Math.sin(i * 1.6 + j * 0.45)
                                + 0.04F * (float) Math.sin(i * 0.7 - j * 0.2);
                frame.peaks[j] = frame.raw[j];
            }

            if (!(f > 0.0F)) {
                Arrays.fill(frame.beatAges, -1.0F);
                Arrays.fill(frame.beatIds, 0.0F);
                h = 0.15F + 0.05F * (float) Math.sin(i * 1.3);
            } else {
                double e = f;
                long m = (long) Math.floor(d / e);

                for (int o = 0; o < 4; o++) {
                    long p = m - o;
                    frame.beatAges[o] = p < 0L ? -1.0F : (float) (d - p * e);
                    frame.beatIds[o] = p < 0L ? 0.0F : (float) (p % 65536L);
                }

                float t = frame.beatAges[0] < 0.0F ? 9.0F : frame.beatAges[0];
                h = 0.12F + 0.4F * envelope(t);
            }

            frame.live = false;
        }

        boolean bl = g == 0.0F;
        float q = Math.max(0.0F, Math.min(1.5F, frame.reactivity));
        float k = 0.0F;
        float r = 0.0F;

        for (int n = 0; n < frame.raw.length; n++) {
            frame.smooth[n] =
                    bl ? frame.raw[n] : approach(frame.smooth[n], frame.raw[n], g, 0.1F, 0.45F);
            frame.bands[n] = Math.min(1.0F, frame.smooth[n] * q);
            k += frame.bands[n];
            if (n >= 22) {
                r += frame.bands[n];
            }
        }

        frame.sBass = bl ? h : approach(frame.sBass, h, g, 0.12F, 0.5F);
        frame.bass = Math.min(1.0F, frame.sBass * q);
        frame.level = k / frame.bands.length;
        frame.treble = r / 10.0F;
        float s = envelope(frame.beatAges[0]);
        frame.sFlash = bl ? s : approach(frame.sFlash, s, g, 0.05F, 0.25F);
        frame.flash = Math.min(1.0F, frame.sFlash * q);
        frame.phase = frame.phase + g * (0.5 + 0.9 * frame.bass);
    }

    public static final class Frame {
        public final float[] bands = new float[32];
        public final float[] peaks = new float[32];
        public final float[] beatAges = new float[4];
        public final float[] beatIds = new float[4];
        public float bass;
        public float level;
        public float treble;
        public float flash;
        public double phase;
        public boolean live;
        public float reactivity = 1.0F;
        private final float[] raw = new float[32];
        private final float[] smooth = new float[32];
        private float sBass;
        private float sFlash;
        private long lastNanos;
    }
}
