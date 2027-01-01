package dev.clarity.render.gothic;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicBoolean;
import dev.clarity.Clarity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.sounds.SoundSource;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC10;
import org.lwjgl.stb.STBVorbis;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.libc.LibCStdlib;
import org.slf4j.Logger;

public final class GothicAudio implements GothicStage.Audio {
    private static final Map<String, Integer> VARIANTS =
            Map.of(
                    "ak_fire",
                    3,
                    "pistol_fire",
                    2,
                    "lock",
                    3,
                    "panel_out",
                    3,
                    "casing",
                    3,
                    "sniper_fire",
                    3,
                    "rib_clack",
                    3,
                    "bell_tink",
                    2);
    private static final String[] SINGLE =
            new String[] {
                "rattle",
                "rattle_soft",
                "cloth",
                "talon_open",
                "whoosh",
                "whoosh_heavy",
                "jaw_snap",
                "bolt_rack",
                "slide_rack",
                "unlock",
                "ritual_rise",
                "mag_out",
                "mag_in",
                "spin_whir",
                "spin_small",
                "ember_summon",
                "catch",
                "hammer_cock",
                "hammer_click",
                "slash",
                "stab_hit",
                "impact_metal",
                "nock",
                "bow_draw",
                "charge_up",
                "charge_bling",
                "charge_loop",
                "bow_release",
                "arrow_fly",
                "arrow_hit",
                "limb_lock",
                "string_ping"
            };
    private static final String[] SNIPER =
            new String[] {
                "sniper_far",
                "bolt_lift",
                "bolt_back",
                "bolt_forward",
                "bolt_lock",
                "casing_big",
                "scope_in",
                "scope_out",
                "petal_open",
                "petal_close",
                "petal_tick",
                "rib_note_0",
                "rib_note_1",
                "rib_note_2",
                "rib_note_3",
                "rib_note_4",
                "rib_note_5",
                "rib_note_6",
                "rib_chord",
                "round_ping",
                "round_catch",
                "bell_strike",
                "rose_rise",
                "scope_heart",
                "tracer_whiz",
                "lantern_break",
                "stone_hit",
                "stone_hit_3d",
                "tracer_whiz_3d",
                "lantern_break_3d"
            };
    private static final Set<String> SNIPER_VARIANTS = Set.of("sniper_fire", "rib_clack", "bell_tink");
    private static final Map<String, GothicAudio.Pcm> PCM = new ConcurrentHashMap<>();
    private static final AtomicBoolean ASKED = new AtomicBoolean();
    private static final AtomicBoolean SNIPER_ASKED = new AtomicBoolean();
    private static final int MAX = 48;
    private final Map<String, Integer> buffers = new HashMap<>();
    private final List<GothicAudio.Voice> voices = new ArrayList<>();
    private long context;
    private boolean paused;
    public float volume = 1.0F;
    private static final Set<String> WANTED = ConcurrentHashMap.newKeySet();

    public static void preload(boolean bl) {
        if ((bl ? SNIPER_ASKED : ASKED).compareAndSet(false, true)) {
            GothicAssets.async(
                    () -> {
                        for (String string : bl ? SNIPER : SINGLE) {
                            decode(string);
                        }

                        VARIANTS.forEach(
                                (string1, integer) -> {
                                    if (SNIPER_VARIANTS.contains(string1) == bl) {
                                        for (int i = 1; i <= integer; i++) {
                                            String string3 = String.valueOf(i);
                                            String string2 = String.valueOf(string1);
                                            decode(string2 + "_" + string3);
                                        }
                                    }
                                });
                    });
        }
    }

    private static void decode(String string) {
        ByteBuffer byteBuffer = null;

        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            String string1 = String.valueOf(string);
            byte[] b = GothicAssets.bytes("sounds/" + string1 + ".ogg");
            byteBuffer = MemoryUtil.memAlloc(b.length).put(b).flip();
            IntBuffer intBuffer = memoryStack.mallocInt(1);
            IntBuffer intBuffer1 = memoryStack.mallocInt(1);
            ShortBuffer shortBuffer =
                    STBVorbis.stb_vorbis_decode_memory(byteBuffer, intBuffer, intBuffer1);
            if (shortBuffer != null) {
                short[] s = new short[shortBuffer.remaining()];
                shortBuffer.get(0, s);
                LibCStdlib.free(shortBuffer);
                PCM.put(string, new GothicAudio.Pcm(s, intBuffer.get(0), intBuffer1.get(0)));
                return;
            }
        } catch (Throwable throwable) {
            Logger logger = Clarity.LOGGER;
            String string2 = String.valueOf(string);
            logger.warn("[Clarity] Gothic Arms could not read sound " + string2, throwable);
            return;
        } finally {
            if (byteBuffer != null) {
                MemoryUtil.memFree(byteBuffer);
            }
        }
    }

    static void want(String... strings) {
        for (String string : strings) {
            if (!PCM.containsKey(string) && WANTED.add(string)) {
                GothicAssets.async(() -> decode(string));
            }
        }
    }

    static boolean loaded(String string) {
        return PCM.containsKey(string);
    }

    void play(Object object, String string, float f, float g, double[] d, float h) {
        want(string);
        GothicAudio.Voice voice = this.start(string, f, g, d, h, false);
        if (voice != null) {
            voice.owner = object;
            voice.id = string;
        }
    }

    void follow(Object object, String string, float f, float g, double[] d, float h) {
        try {
            GothicAudio.Voice voice = null;

            for (GothicAudio.Voice voice1 : (Iterable<GothicAudio.Voice>) this.voices) {
                if (string.equals(voice1.loop) && voice1.owner == object) {
                    voice = voice1;
                    break;
                }
            }

            if (f <= 0.002F) {
                if (voice != null) {
                    voice.volume = 0.0F;
                }

                if (voice != null && voice.fade == 0L) {
                    voice.fade = System.nanoTime();
                }

                return;
            }

            if (voice == null) {
                want(string);
                voice = this.start(string, f, g, d, h, true);
                if (voice == null) {
                    return;
                }

                voice.owner = object;
                voice.id = string;
            }

            voice.volume = f;
            voice.fade = 0L;
            AL10.alSourcef(voice.source, 4099, Math.max(0.05F, g));
            if (d != null) {
                AL10.alSource3f(voice.source, 4100, (float) d[0], (float) d[1], (float) d[2]);
            }
        } catch (Throwable throwable) {
        }
    }

    void fade(Object object, String string) {
        for (GothicAudio.Voice voice : (Iterable<GothicAudio.Voice>) this.voices) {
            if (voice.owner == object
                    && (string == null || string.equals(voice.id))
                    && voice.fade == 0L) {
                voice.fade = System.nanoTime();
            }
        }
    }

    private boolean ready() {
        long l = ALC10.alcGetCurrentContext();
        if (l == 0L) {
            return false;
        }

        if (l != this.context) {
            this.buffers.clear();
            this.voices.clear();
            this.context = l;
        }

        return true;
    }

    private int buffer(String string) {
        Integer integer = (Integer) VARIANTS.get(string);
        String string4;
        if (integer == null) {
            string4 = string;
        } else {
            String string3 = String.valueOf(1 + ThreadLocalRandom.current().nextInt(integer));
            String string2 = String.valueOf(string);
            string4 = string2 + "_" + string3;
        }

        String string1 = string4;
        Integer integer1 = (Integer) this.buffers.get(string1);
        if (integer1 != null) {
            return integer1;
        }

        GothicAudio.Pcm pcm = (GothicAudio.Pcm) PCM.get(string1);
        if (pcm == null) {
            return 0;
        }

        int i = AL10.alGenBuffers();
        ShortBuffer shortBuffer = MemoryUtil.memAllocShort(pcm.data.length);

        try {
            shortBuffer.put(pcm.data).flip();
            AL10.alBufferData(i, pcm.channels == 2 ? 4355 : 4353, shortBuffer, pcm.rate);
        } finally {
            MemoryUtil.memFree(shortBuffer);
        }

        this.buffers.put(string1, i);
        return i;
    }

    private float gain(float f) {
        Options options = Minecraft.getInstance().options;
        float g = options.getSoundSourceVolume(SoundSource.MASTER);
        float h = options.getSoundSourceVolume(SoundSource.PLAYERS);
        return Math.max(0.0F, Math.min(4.0F, f * this.volume * g * h));
    }

    private GothicAudio.Voice start(
            String string, float f, float g, double[] d, float h, boolean bl) {
        try {
            if (!this.ready()) {
                return null;
            }

            float i = this.gain(f);
            if (i <= 1.0E-4F && !bl) {
                return null;
            }

            this.sweep(true);
            int j = this.buffer(string);
            if (j == 0) {
                return null;
            }

            AL10.alGetError();
            int k = AL10.alGenSources();
            if (AL10.alGetError() == 0 && k != 0) {
                AL10.alSourcei(k, 4105, j);
                AL10.alSourcef(k, 4110, 4.0F);
                AL10.alSourcef(k, 4106, i);
                AL10.alSourcef(k, 4099, Math.max(0.05F, g));
                AL10.alSourcei(k, 4103, bl ? 1 : 0);
                if (d == null) {
                    AL10.alSourcei(k, 514, 1);
                    AL10.alSource3f(k, 4100, 0.0F, 0.0F, 0.0F);
                    AL10.alSourcef(k, 4129, 0.0F);
                } else {
                    AL10.alSource3f(k, 4100, (float) d[0], (float) d[1], (float) d[2]);
                    AL10.alSourcei(k, 53248, 53251);
                    AL10.alSourcef(k, 4131, h);
                    AL10.alSourcef(k, 4129, 1.0F);
                    AL10.alSourcef(k, 4128, 0.0F);
                }

                AL10.alSourcePlay(k);
                AL10.alGetError();
                GothicAudio.Voice voice = new GothicAudio.Voice();
                voice.source = k;
                voice.own = d == null;
                voice.volume = f;
                voice.loop = bl ? string : null;
                this.voices.add(voice);
                return voice;
            } else {
                return null;
            }
        } catch (Throwable throwable) {
            return null;
        }
    }

    private static void free(GothicAudio.Voice voice) {
        AL10.alSourceStop(voice.source);
        AL10.alSourcei(voice.source, 4105, 0);
        AL10.alDeleteSources(voice.source);
    }

    private void sweep(boolean bl) {
        Iterator<GothicAudio.Voice> iterator = this.voices.iterator();

        while (iterator.hasNext()) {
            GothicAudio.Voice voice = (GothicAudio.Voice) iterator.next();
            int i = AL10.alGetSourcei(voice.source, 4112);
            if (i == 4116 || bl && voice.loop == null && this.voices.size() >= 48) {
                free(voice);
                iterator.remove();
            }
        }
    }

    public void frame(boolean bl) {
        if (!this.voices.isEmpty() || this.paused != bl) {
            try {
                if (!this.ready()) {
                    return;
                }

                this.sweep(false);

                for (GothicAudio.Voice voice :
                        (Iterable<GothicAudio.Voice>) this.voices) {
                    if (bl != voice.paused) {
                        if (bl) {
                            AL10.alSourcePause(voice.source);
                        } else {
                            AL10.alSourcePlay(voice.source);
                        }

                        voice.paused = bl;
                    }

                    if (voice.loop != null) {
                        AL10.alSourcef(voice.source, 4106, this.gain(voice.volume));
                    }

                    if (voice.fade != 0L) {
                        AL10.alSourcef(
                                voice.source,
                                4106,
                                this.gain(voice.volume)
                                        * Math.max(
                                                0.0F,
                                                1.0F
                                                        - (float) (System.nanoTime() - voice.fade)
                                                                / 1.2E8F));
                    }
                }

                Iterator<GothicAudio.Voice> iterator = this.voices.iterator();

                while (iterator.hasNext()) {
                    GothicAudio.Voice voice1 = (GothicAudio.Voice) iterator.next();
                    if (voice1.fade != 0L && System.nanoTime() - voice1.fade > 120000000L) {
                        free(voice1);
                        iterator.remove();
                    }
                }

                this.paused = bl;
                AL10.alGetError();
            } catch (Throwable throwable) {
            }
        }
    }

    @Override
    public void play(String string, float f, float g) {
        this.start(string, f, g, null, 0.0F, false);
    }

    @Override
    public void startLoop(String string, float f, float g) {
        this.stopLoop(string);
        this.start(string, f, g, null, 0.0F, true);
    }

    @Override
    public void stopLoop(String string) {
        try {
            if (this.voices.isEmpty() || !this.ready()) {
                return;
            }

            Iterator<GothicAudio.Voice> iterator = this.voices.iterator();

            while (iterator.hasNext()) {
                GothicAudio.Voice voice = (GothicAudio.Voice) iterator.next();
                if (string.equals(voice.loop)) {
                    free(voice);
                    iterator.remove();
                }
            }

            AL10.alGetError();
        } catch (Throwable throwable) {
        }
    }

    public void at(String string, float f, float g, double d, double e, double h, float i) {
        this.start(string, f, g, new double[] {d, e, h}, i, false);
    }

    public int playing() {
        return this.voices.size();
    }

    public void stopOwn() {
        this.stop(true);
    }

    public void stopAll() {
        this.stop(false);
    }

    private void stop(boolean bl) {
        try {
            if (this.voices.isEmpty() || !this.ready()) {
                return;
            }

            Iterator<GothicAudio.Voice> iterator = this.voices.iterator();

            while (iterator.hasNext()) {
                GothicAudio.Voice voice = (GothicAudio.Voice) iterator.next();
                if (!bl || voice.own) {
                    free(voice);
                    iterator.remove();
                }
            }

            AL10.alGetError();
        } catch (Throwable throwable) {
        }
    }

    public void close() {
        this.stopAll();

        try {
            if (!this.buffers.isEmpty() && this.ready()) {
                for (int i : this.buffers.values()) {
                    AL10.alDeleteBuffers(i);
                }
            }

            AL10.alGetError();
        } catch (Throwable throwable) {
        }

        this.buffers.clear();
    }

    private record Pcm(short[] data, int channels, int rate) {}

    private static final class Voice {
        int source;
        boolean own;
        float volume;
        String loop;
        String id;
        Object owner;
        boolean paused;
        long fade;
    }
}
