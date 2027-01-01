package dev.clarity.audio.spatial;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;

public final class SpatialAudioEngine {
    public static final int K_OTHER = 0;
    public static final int K_STEP = 1;
    public static final int K_RAIN = 2;
    public static final int K_RAIN_ABOVE = 3;
    public static final int K_SWIM = 4;
    public static final int K_OURS = 5;
    static volatile boolean active = false;
    static volatile float reverbAmount = 0.6F;
    static volatile float occlusionAmount = 1.0F;
    static volatile float underwaterAmount = 0.8F;
    static volatile boolean footsteps = true;
    static volatile boolean rain = true;
    static volatile boolean echoes = true;
    static volatile int quality = 1;
    static final Set<SourceState> ACTIVE = ConcurrentHashMap.newKeySet();
    private static final Map<Long, SpatialAudioEngine.Pending> PENDING = new ConcurrentHashMap<>();
    static volatile ReverbParams targetReverb = ReverbParams.dry();
    static volatile float underwaterTarget = 0.0F;
    static final WorldVoxels VOX = new WorldVoxels();
    private static final Occlusion OCC = new Occlusion();
    private static final Occlusion.Result RES = new Occlusion.Result();
    private static AcousticProbe probe;
    private static int probeRays = 0;
    static final AcousticProbe.Stats ROOM = new AcousticProbe.Stats();
    private static boolean roomValid = false;
    static int tick = 0;
    private static int playBudget = 0;
    static double lx;
    static double ly;
    static double lz;
    static boolean listenerInWater;
    static boolean listenerValid;
    private static final Map<Long, float[]> CACHE = new HashMap<>();
    private static int cacheTick = 0;
    static int lastSourceCount;
    static int lastMuffled;
    private static boolean nestedPlay = false;
    private static Runnable afterPlay = null;
    private static final Map<Object, SourceState> INJECTED = Collections.synchronizedMap(new WeakHashMap<>());
    private static float uw = 0.0F;
    private static final ReverbParams curReverb = ReverbParams.dry();
    private static final ReverbParams uploaded = ReverbParams.dry();
    private static final ReverbParams UNDERWATER = ReverbParams.underwater();
    private static final ReverbParams mixed = ReverbParams.dry();
    private static long lastGlobal = 0L;
    private static float uploadedSlot = -1.0F;
    private static volatile boolean resetUpload = false;

    private SpatialAudioEngine() {}

    public static void tick(Minecraft minecraft) {
        tick++;
        playBudget = 0;
        if (minecraft.level != null && minecraft.player != null) {
            VOX.bind(minecraft.level);
            Camera camera =
                    minecraft.gameRenderer == null ? null : minecraft.gameRenderer.mainCamera();
            Vec3 vec3 = camera != null ? camera.position() : minecraft.player.getEyePosition();
            lx = vec3.x;
            ly = vec3.y;
            lz = vec3.z;
            listenerInWater = cameraInWater(minecraft, camera);
            listenerValid = true;
            underwaterTarget = listenerInWater ? 1.0F : 0.0F;
            if (tick - cacheTick > 10 || CACHE.size() > 4096) {
                CACHE.clear();
                cacheTick = tick;
            }

            int i = quality == 0 ? 24 : (quality == 2 ? 96 : 48);
            if (probe == null || probeRays != i) {
                probe = new AcousticProbe(i, System.nanoTime());
                probeRays = i;
            }

            if (probe.step(VOX, lx, ly, lz, listenerInWater, (i + 3) / 4)) {
                AcousticProbe.Stats stats = probe.stats();
                stats.underwater = listenerInWater;
                if (!roomValid) {
                    ROOM.copy(stats);
                    roomValid = true;
                } else {
                    ROOM.mix(stats, 0.35);
                }

                ROOM.underwater = listenerInWater;
                probe.reshuffle();
                targetReverb = ReverbParams.design(ROOM, echoes);
            }

            int m = quality == 0 ? 8 : (quality == 2 ? 32 : 16);
            int j = quality == 2 ? 3 : 5;
            int k = 0;
            int l = 0;

            for (SourceState sourceState : (Iterable<SourceState>) ACTIVE) {
                if (sourceState.playing && !sourceState.relative && sourceState.attenuated) {
                    k++;
                    if (sourceState.muffled) {
                        l++;
                    }

                    if (m > 0 && tick - sourceState.lastEval >= j) {
                        m--;
                        sourceState.lastEval = tick;
                        SpatialAudioEngine.Pending pending =
                                evaluate(
                                        sourceState.x,
                                        sourceState.y,
                                        sourceState.z,
                                        sourceState.kind,
                                        sourceState.sendBoost,
                                        quality >= 1 ? 1 : 0);
                        sourceState.tGain = pending.gain;
                        sourceState.tHf = pending.hf * sourceState.hfMul;
                        sourceState.tSend = pending.send;
                        sourceState.tSendHf = pending.sendHf;
                        sourceState.muffled = pending.muffled;
                    }
                }
            }

            lastSourceCount = k;
            lastMuffled = l;
            long n = System.nanoTime();
            if (!PENDING.isEmpty()) {
                PENDING.values().removeIf(pending1 -> n - pending1.born > 3000000000L);
            }

            SurfaceSounds.tick(minecraft);
        } else {
            roomValid = false;
            listenerValid = false;
        }
    }

    private static boolean cameraInWater(Minecraft minecraft, Camera camera) {
        try {
            if (camera != null) {
                FogType fogType = camera.getFogType();
                if (fogType != null) {
                    return String.valueOf(fogType).toUpperCase(Locale.ROOT).contains("WATER");
                }
            }
        } catch (Throwable throwable1) {
        }

        try {
            return minecraft.player.isUnderWater();
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static void onPlay(SoundInstance soundInstance) {
        if (active && soundInstance != null) {
            try {
                if (soundInstance.isRelative()) {
                    return;
                }

                String string = String.valueOf(soundInstance.getSource());
                if (string.equals("MUSIC")
                        || string.equals("MASTER")
                        || string.equals("UI")
                        || string.equals("VOICE")) {
                    return;
                }

                if (String.valueOf(soundInstance.getAttenuation()).equals("NONE")) {
                    return;
                }

                Minecraft minecraft = Minecraft.getInstance();
                if (minecraft == null
                        || minecraft.level == null
                        || minecraft.player == null
                        || !listenerValid
                        || !minecraft.isSameThread()) {
                    return;
                }

                String string1 = soundInstance.getIdentifier().getPath();
                double d = soundInstance.getX();
                double e = soundInstance.getY();
                double f = soundInstance.getZ();
                boolean bl = soundInstance instanceof TickableSoundInstance;
                int i =
                        nestedPlay
                                ? 5
                                : (string1.equals("weather.rain")
                                        ? 2
                                        : (string1.equals("weather.rain.above")
                                                ? 3
                                                : (!string1.endsWith(".step")
                                                                && !string1.endsWith(".fall")
                                                        ? (string1.endsWith(".swim") ? 4 : 0)
                                                        : 1)));
                int j = playBudget < 24 ? quality : (playBudget < 64 ? 0 : -1);
                playBudget++;
                SpatialAudioEngine.Pending pending;
                if (j < 0) {
                    pending = new SpatialAudioEngine.Pending();
                    pending.kind = i;
                } else {
                    pending = evaluate(d, e, f, i, 1.0F, j);
                }

                if (!bl && !nestedPlay) {
                    if (i == 1 || i == 4) {
                        SurfaceSounds.footstep(minecraft, soundInstance, string1, i, pending);
                    } else if (i == 2 || i == 3) {
                        SurfaceSounds.rainDrop(minecraft, d, e, f, i, pending);
                    }
                }

                if (pending.sendBoost != 1.0F) {
                    pending.send = Math.min(1.0F, pending.send * pending.sendBoost);
                }

                PENDING.put(key(d, e, f), pending);
            } catch (Throwable throwable) {
            }
        }
    }

    public static void onPlayReturn(SoundInstance soundInstance) {
        Runnable runnable = afterPlay;
        if (runnable != null) {
            afterPlay = null;
            nestedPlay = true;

            try {
                runnable.run();
            } catch (Throwable throwable) {
            } finally {
                nestedPlay = false;
            }
        }
    }

    static void after(Runnable runnable) {
        afterPlay = runnable;
    }

    static SpatialAudioEngine.Pending evaluate(
            double d, double e, double f, int i, float g, int j) {
        SpatialAudioEngine.Pending pending = new SpatialAudioEngine.Pending();
        pending.kind = i;
        pending.sendBoost = g;
        double h = e;
        if (i == 2 || i == 3) {
            h = Math.floor(e) + 1.05;
        }

        double k = d - lx;
        double l = h - ly;
        double m = f - lz;
        double n = Math.sqrt(k * k + l * l + m * m);
        float o = 0.0F;
        float p = 0.0F;
        if (n > 0.9 && occlusionAmount > 0.001F) {
            long q =
                    cellKey(lx, ly, lz) * -7046029254386353131L
                            ^ Long.rotateLeft(cellKey(d, h, f), 17)
                            ^ (long) j << 61
                            ^ (long) i << 58;
            float[] r = (float[]) CACHE.get(q);
            if (r == null) {
                OCC.compute(VOX, lx, ly, lz, d, h, f, listenerInWater, j, RES);
                r = new float[] {RES.midDb, RES.hfDb};
                CACHE.put(q, r);
            }

            o = r[0] * occlusionAmount;
            p = r[1] * occlusionAmount;
            if (i == 3) {
                o *= 0.5F;
                p *= 0.6F;
            }
        }

        pending.gain = (float) Math.pow(10.0, -o / 20.0);
        pending.hf = (float) Math.pow(10.0, -Math.max(0.0F, p - o) / 20.0);
        pending.muffled = o > 3.0F;
        double t = 0.35 + 0.65 * n / (n + 4.0);
        pending.send = (float) Math.min(1.0, t * g * Math.max(0.2, Math.sqrt(pending.gain)));
        pending.sendHf = (float) Math.sqrt(pending.hf);
        ReverbParams reverbParams = targetReverb;
        double s = Math.pow(reverbParams.wet * reverbAmount * pending.send, 2.0) * 0.5;
        pending.gain = pending.gain * (float) (1.0 / Math.sqrt(1.0 + s));
        return pending;
    }

    static long key(double d, double e, double f) {
        long l = Double.doubleToLongBits(d);
        l = l * -7046029254386353131L + Double.doubleToLongBits(e);
        return l * -7046029254386353131L + Double.doubleToLongBits(f);
    }

    private static long cellKey(double d, double e, double f) {
        return ((long) Math.floor(d) & 4194303L) << 42
                | ((long) Math.floor(e) & 1048575L) << 22
                | (long) Math.floor(f) & 4194303L;
    }

    public static String debugLine() {
        if (!roomValid) {
            String string = String.valueOf(Efx.status());
            return "Spatial Audio: " + string;
        }

        AcousticProbe.Stats stats = ROOM;
        ReverbParams reverbParams = targetReverb;
        int i = 0;

        for (int j = 1; j < 20; j++) {
            if (stats.share[j] > stats.share[i]) {
                i = j;
            }
        }

        return String.format(
                Locale.ROOT,
                "%s | RT60 %.1fs | %s%s | sky %d%% | %.0f m³ | %s %d%% | wet %.2f%s | %d sounds, %d muffled",
                stats.label(),
                reverbParams.decayTime,
                Efx.reverbReady() ? "" : "no reverb, ",
                Efx.eaxReverb() ? "EAX" : "std",
                Math.round(stats.sky * 100.0),
                stats.volume,
                Mat.NAME[i],
                Math.round(stats.share[i] * 100.0),
                reverbParams.wet * reverbAmount,
                reverbParams.echoDepth > 0.05
                        ? String.format(Locale.ROOT, " | echo %.0f ms", reverbParams.echoTime * 1000.0F)
                        : "",
                lastSourceCount,
                lastMuffled);
    }

    public static SourceState newState(Object object) {
        return new SourceState(object);
    }

    private static SourceState st(Object object) {
        return object instanceof SpatialChannel spatialChannel
                ? spatialChannel.clarity$spatial()
                : INJECTED.computeIfAbsent(object, SpatialAudioEngine::newState);
    }

    public static void onPosition(Object object, Vec3 vec3) {
        SourceState sourceState = st(object);
        if (sourceState != null && vec3 != null) {
            sourceState.x = vec3.x;
            sourceState.y = vec3.y;
            sourceState.z = vec3.z;
        }
    }

    public static void onRelative(Object object, boolean bl) {
        SourceState sourceState = st(object);
        if (sourceState != null) {
            sourceState.relative = bl;
        }
    }

    public static void onAttenuation(Object object, boolean bl) {
        SourceState sourceState = st(object);
        if (sourceState != null) {
            sourceState.attenuated = bl;
        }
    }

    public static void onStart(Object object) {
        SourceState sourceState = st(object);
        if (sourceState != null) {
            if (!sourceState.playing) {
                sourceState.playing = true;
                ACTIVE.add(sourceState);
            }

            if (active && !sourceState.relative && sourceState.attenuated && Efx.ensure()) {
                SpatialAudioEngine.Pending pending =
                        (SpatialAudioEngine.Pending)
                                PENDING.remove(key(sourceState.x, sourceState.y, sourceState.z));
                if (pending != null) {
                    sourceState.kind = pending.kind;
                    sourceState.sendBoost = pending.sendBoost;
                    sourceState.muffled = pending.muffled;
                    sourceState.hfMul = pending.hfMul;
                    sourceState.tGain = pending.gain;
                    sourceState.tHf = pending.hf;
                    sourceState.tSend = pending.send;
                    sourceState.tSendHf = pending.sendHf;
                    Efx.scale(sourceState, pending.gainMul, pending.pitchMul);
                }

                sourceState.cGain = sourceState.tGain;
                sourceState.cHf = sourceState.tHf;
                sourceState.cSend = sourceState.tSend;
                sourceState.cSendHf = sourceState.tSendHf;
                globalUpdate(true);
                push(sourceState, true);
            }
        }
    }

    public static void onChannelTick(Object object) {
        SourceState sourceState = st(object);
        if (sourceState != null) {
            globalUpdate(false);
            if (!active) {
                if (sourceState.attached) {
                    Efx.detach(sourceState);
                }
            } else if (sourceState.playing && !sourceState.relative && sourceState.attenuated) {
                if (Efx.ensure()) {
                    float f = 0.3F;
                    sourceState.cGain =
                            sourceState.cGain + (sourceState.tGain - sourceState.cGain) * 0.3F;
                    sourceState.cHf = sourceState.cHf + (sourceState.tHf - sourceState.cHf) * 0.3F;
                    sourceState.cSend =
                            sourceState.cSend + (sourceState.tSend - sourceState.cSend) * 0.3F;
                    sourceState.cSendHf =
                            sourceState.cSendHf
                                    + (sourceState.tSendHf - sourceState.cSendHf) * 0.3F;
                    push(sourceState, !sourceState.attached);
                }
            }
        }
    }

    public static void onDestroy(Object object) {
        SourceState sourceState = st(object);
        if (sourceState != null) {
            sourceState.playing = false;
            sourceState.attached = false;
            ACTIVE.remove(sourceState);
            INJECTED.remove(object);
        }
    }

    private static void push(SourceState sourceState, boolean bl) {
        float f = uw * underwaterAmount;
        float g = sourceState.cGain * (1.0F - 0.35F * f);
        float h = sourceState.cHf * (1.0F - 0.88F * f);
        float i = sourceState.cSend;
        float j = sourceState.cSendHf * (1.0F - 0.8F * f);
        if (bl
                || !(Math.abs(g - sourceState.aGain) < 0.004F)
                || !(Math.abs(h - sourceState.aHf) < 0.004F)
                || !(Math.abs(i - sourceState.aSend) < 0.004F)
                || !(Math.abs(j - sourceState.aSendHf) < 0.004F)) {
            sourceState.aGain = g;
            sourceState.aHf = h;
            sourceState.aSend = i;
            sourceState.aSendHf = j;
            Efx.apply(sourceState, g, h, i, j, occlusionAmount > 0.0F ? 1.0F : 0.0F, bl);
        }
    }

    private static void globalUpdate(boolean bl) {
        long l = System.nanoTime();
        if (bl || l - lastGlobal >= 90000000L) {
            float f = lastGlobal == 0L ? 1.0F : Math.min(1.0F, (float) (l - lastGlobal) / 1.0E9F);
            lastGlobal = l;
            if (Efx.ensure()) {
                if (resetUpload) {
                    resetUpload = false;
                    uploadedSlot = -1.0F;
                    uploaded.set(ReverbParams.dry());
                }

                uw =
                        uw
                                + ((active ? underwaterTarget : 0.0F) - uw)
                                        * (1.0F - (float) Math.exp(-f / 0.15F));
                if (Efx.reverbReady()) {
                    if (!active) {
                        if (uploadedSlot != 0.0F) {
                            Efx.slotGain(0.0F);
                            uploadedSlot = 0.0F;
                        }
                    } else {
                        curReverb.lerp(targetReverb, 1.0F - (float) Math.exp(-f / 0.4F));
                        mixed.set(curReverb);
                        mixed.lerp(UNDERWATER, uw * Math.min(1.0F, underwaterAmount * 1.25F));
                        mixed.clampAll();
                        float g = Math.min(1.0F, mixed.wet * reverbAmount);
                        if (mixed.diff(uploaded) > 0.02F || Math.abs(g - uploadedSlot) > 0.01F) {
                            Efx.upload(mixed, g);
                            uploaded.set(mixed);
                            uploadedSlot = g;
                        }
                    }
                }
            }
        }
    }

    public static void onLibraryInit() {
        try {
            Efx.ensure();
        } catch (Throwable throwable) {
        }

        resetUpload = true;
    }

    public static void onLibraryCleanup() {
        try {
            Efx.shutdown(ACTIVE);
        } catch (Throwable throwable) {
        }

        ACTIVE.clear();
        PENDING.clear();
    }

    public static void configure(
            float f, float g, float h, boolean bl, boolean bl1, boolean bl2, int i) {
        reverbAmount = Math.max(0.0F, Math.min(1.5F, f));
        occlusionAmount = Math.max(0.0F, Math.min(1.5F, g));
        underwaterAmount = Math.max(0.0F, Math.min(1.0F, h));
        footsteps = bl;
        rain = bl1;
        echoes = bl2;
        quality = Math.max(0, Math.min(2, i));
    }

    public static void setActive(boolean bl) {
        active = bl;
        if (!bl) {
            PENDING.clear();
            roomValid = false;
            listenerValid = false;
        }
    }

    static float rnd(float f, float g) {
        return f + ThreadLocalRandom.current().nextFloat() * (g - f);
    }

    static final class Pending {
        final long born = System.nanoTime();
        int kind = 0;
        float gain = 1.0F;
        float hf = 1.0F;
        float send = 0.5F;
        float sendHf = 1.0F;
        float gainMul = 1.0F;
        float pitchMul = 1.0F;
        float sendBoost = 1.0F;
        float hfMul = 1.0F;
        boolean muffled;
    }
}
