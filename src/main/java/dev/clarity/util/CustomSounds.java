package dev.clarity.util;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.AudioFormat.Encoding;
import dev.clarity.Clarity;
import dev.clarity.config.ConfigFiles;
import dev.clarity.lib.javazoom.jl.decoder.Bitstream;
import dev.clarity.lib.javazoom.jl.decoder.Decoder;
import dev.clarity.lib.javazoom.jl.decoder.Header;
import dev.clarity.lib.javazoom.jl.decoder.JavaLayerUtils;
import dev.clarity.lib.javazoom.jl.decoder.SampleBuffer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;
import org.lwjgl.openal.AL10;
import org.lwjgl.stb.STBVorbis;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.libc.LibCStdlib;
import org.slf4j.Logger;

public final class CustomSounds {
    public static final String PREFIX = "custom:";
    public static final String OPEN_FOLDER = "Open sounds folder…";
    private static final String[] EXT =
            new String[] {
                ".ogg", ".oga", ".wav", ".wave", ".aif", ".aiff", ".au", ".mp3"
            };
    private static List<String> cachedList = List.of();
    private static long listedAt = 0L;
    private static final Map<String, CustomSounds.Pcm> CACHE = new HashMap<>();
    private static final Set<String> FAILED = new HashSet<>();
    private static final List<int[]> PLAYING = new ArrayList<>();

    private CustomSounds() {}

    public static Path folder() {
        Path path = FabricLoader.getInstance().getGameDir().resolve("clarity").resolve("sounds");

        try {
            Files.createDirectories(path);
        } catch (Exception exception) {
        }

        return path;
    }

    public static boolean supported(Path path) {
        String string = path.getFileName().toString().toLowerCase(Locale.ROOT);

        for (String string1 : EXT) {
            if (string.endsWith(string1)) {
                return true;
            }
        }

        return false;
    }

    public static List<String> options() {
        long l = System.currentTimeMillis();
        if (l - listedAt < 2000L) {
            return cachedList;
        }

        listedAt = l;
        Path path = folder();
        ArrayList<String> arrayList = new ArrayList<>();

        try (Stream<Path> stream = Files.walk(path, 2)) {
            stream.filter(path1 -> Files.isRegularFile(path1))
                    .filter(CustomSounds::supported)
                    .forEach(
                            path2 -> {
                                String string =
                                        String.valueOf(
                                                path.relativize(path2)
                                                        .toString()
                                                        .replace('\\', '/'));
                                arrayList.add("custom:" + string);
                            });
        } catch (Exception exception) {
        }

        arrayList.sort(String.CASE_INSENSITIVE_ORDER);
        cachedList = arrayList;
        return arrayList;
    }

    public static boolean isCustom(String string) {
        return string != null && string.startsWith("custom:");
    }

    public static String label(String string) {
        String string1 = string.substring("custom:".length());
        int i = string1.lastIndexOf(47);
        String string2 = String.valueOf(i >= 0 ? string1.substring(i + 1) : string1);
        return "♪ " + string2;
    }

    public static void openFolder() {
        try {
            ConfigFiles.openFolder(folder(), boolean_ -> {});
        } catch (Throwable throwable) {
        }
    }

    private static CustomSounds.Pcm pcm(String string) {
        String string1 = string.substring("custom:".length());
        Path path = folder().resolve(string1).normalize();
        if (path.startsWith(folder()) && Files.isRegularFile(path)) {
            long l;
            try {
                l = Files.getLastModifiedTime(path).toMillis();
            } catch (Exception exception) {
                return null;
            }

            synchronized (CACHE) {
                CustomSounds.Pcm pcm = (CustomSounds.Pcm) CACHE.get(string1);
                if (pcm != null && pcm.mtime == l) {
                    return pcm;
                }

                Set<String> set1 = FAILED;
                String string4 = String.valueOf(l);
                String string3 = String.valueOf(string1);
                if (set1.contains(string3 + "|" + string4)) {
                    return null;
                }
            }

            CustomSounds.Pcm pcm1 = null;

            try {
                byte[] b = Files.readAllBytes(path);
                String string2 = path.getFileName().toString().toLowerCase(Locale.ROOT);
                if (string2.endsWith(".ogg") || string2.endsWith(".oga")) {
                    pcm1 = vorbis(b);
                } else if (string2.endsWith(".mp3")) {
                    pcm1 = CustomSounds.Mp3.decode(b);
                } else {
                    pcm1 = javaSound(b);
                }
            } catch (Throwable throwable) {
                Logger logger = Clarity.LOGGER;
                String string9 = String.valueOf(path.getFileName());
                String string6 = String.valueOf(String.valueOf(throwable));
                String string5 = String.valueOf(string9);
                logger.warn("[Clarity] Couldn't read sound " + string5 + ": " + string6);
            }

            synchronized (CACHE) {
                if (pcm1 != null && pcm1.data.length != 0) {
                    pcm1.mtime = l;
                    CACHE.put(string1, pcm1);
                    return pcm1;
                } else {
                    Set<String> set = FAILED;
                    String string8 = String.valueOf(l);
                    String string7 = String.valueOf(string1);
                    set.add(string7 + "|" + string8);
                    return null;
                }
            }
        } else {
            return null;
        }
    }

    private static CustomSounds.Pcm vorbis(byte[] b) {
        ByteBuffer byteBuffer = MemoryUtil.memAlloc(b.length);

        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            byteBuffer.put(b).flip();
            IntBuffer intBuffer = memoryStack.mallocInt(1);
            IntBuffer intBuffer1 = memoryStack.mallocInt(1);
            ShortBuffer shortBuffer =
                    STBVorbis.stb_vorbis_decode_memory(byteBuffer, intBuffer, intBuffer1);
            if (shortBuffer == null) {
                return null;
            }

            try {
                CustomSounds.Pcm pcm = new CustomSounds.Pcm();
                pcm.channels = intBuffer.get(0);
                pcm.rate = intBuffer1.get(0);
                pcm.data = new short[shortBuffer.remaining()];
                shortBuffer.get(pcm.data);
                return pcm;
            } finally {
                LibCStdlib.free(shortBuffer);
            }
        } finally {
            MemoryUtil.memFree(byteBuffer);
        }
    }

    private static CustomSounds.Pcm javaSound(byte[] b) throws Exception {
        AudioInputStream audioInputStream =
                AudioSystem.getAudioInputStream(new ByteArrayInputStream(b));
        AudioFormat audioFormat = audioInputStream.getFormat();
        int i = Math.max(1, Math.min(2, audioFormat.getChannels()));
        AudioFormat audioFormat1 =
                new AudioFormat(
                        Encoding.PCM_SIGNED,
                        audioFormat.getSampleRate(),
                        16,
                        i,
                        i * 2,
                        audioFormat.getSampleRate(),
                        false);

        try (AudioInputStream audioInputStream1 =
                AudioSystem.getAudioInputStream(audioFormat1, audioInputStream)) {
            ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
            audioInputStream1.transferTo(byteArrayOutputStream);
            byte[] c = byteArrayOutputStream.toByteArray();
            CustomSounds.Pcm pcm = new CustomSounds.Pcm();
            pcm.channels = i;
            pcm.rate = Math.round(audioFormat.getSampleRate());
            pcm.data = new short[c.length / 2];

            for (int j = 0; j < pcm.data.length; j++) {
                pcm.data[j] = (short) (c[j * 2] & 0xFF | c[j * 2 + 1] << 8);
            }

            return pcm;
        }
    }

    public static boolean play(String string, float f, float g) {
        if (!isCustom(string)) {
            return false;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null) {
            return false;
        }

        CustomSounds.Pcm pcm = pcm(string);
        if (pcm == null) {
            return false;
        }

        float h = 1.0F;

        try {
            h = minecraft.options.getFinalSoundSourceVolume(SoundSource.MASTER);
        } catch (Throwable throwable) {
        }

        float i = Math.max(0.0F, f) * h;
        float j = Math.max(0.5F, Math.min(2.0F, g));
        if (i <= 1.0E-4F) {
            return true;
        }

        minecraft.execute(
                () -> {
                    try {
                        start(pcm, i, j);
                    } catch (Throwable throwable1) {
                    }
                });
        return true;
    }

    private static void start(CustomSounds.Pcm pcm, float f, float g) {
        cleanup();
        int i = AL10.alGenBuffers();
        ShortBuffer shortBuffer = MemoryUtil.memAllocShort(pcm.data.length);

        try {
            shortBuffer.put(pcm.data).flip();
            AL10.alBufferData(i, pcm.channels == 2 ? 4355 : 4353, shortBuffer, pcm.rate);
        } finally {
            MemoryUtil.memFree(shortBuffer);
        }

        int j = AL10.alGenSources();
        AL10.alSourcei(j, 4105, i);
        AL10.alSourcei(j, 514, 1);
        AL10.alSource3f(j, 4100, 0.0F, 0.0F, 0.0F);
        AL10.alSourcef(j, 4106, Math.min(4.0F, f));
        AL10.alSourcef(j, 4099, g);
        AL10.alSourcePlay(j);
        synchronized (PLAYING) {
            PLAYING.add(new int[] {j, i});
        }
    }

    private static void cleanup() {
        synchronized (PLAYING) {
            Iterator<int[]> iterator = PLAYING.iterator();

            while (iterator.hasNext()) {
                int[] i = (int[]) iterator.next();
                boolean bl = AL10.alGetSourcei(i[0], 4112) != 4114 || PLAYING.size() > 24;
                if (bl) {
                    AL10.alSourceStop(i[0]);
                    AL10.alDeleteSources(i[0]);
                    AL10.alDeleteBuffers(i[1]);
                    iterator.remove();
                }
            }
        }
    }

    private static final class Mp3 {
        static CustomSounds.Pcm decode(byte[] b) throws Exception {
            Bitstream bitstream = new Bitstream(new ByteArrayInputStream(b));
            Decoder decoder = new Decoder();
            short[] s = new short[65536];
            int i = 0;
            int j = 0;
            int k = 0;

            Header header;
            try {
                while ((header = bitstream.readFrame()) != null) {
                    SampleBuffer sampleBuffer =
                            (SampleBuffer) decoder.decodeFrame(header, bitstream);
                    j = sampleBuffer.getChannelCount();
                    k = sampleBuffer.getSampleFrequency();
                    int l = sampleBuffer.getBufferLength();
                    if (i + l > s.length) {
                        s = Arrays.copyOf(s, Math.max(s.length * 2, i + l));
                    }

                    System.arraycopy(sampleBuffer.getBuffer(), 0, s, i, l);
                    i += l;
                    bitstream.closeFrame();
                    if (i > 57600000) {
                        break;
                    }
                }
            } finally {
                try {
                    bitstream.close();
                } catch (Throwable throwable) {
                }
            }

            if (j != 0 && i != 0) {
                CustomSounds.Pcm pcm = new CustomSounds.Pcm();
                pcm.channels = j;
                pcm.rate = k;
                pcm.data = Arrays.copyOf(s, i);
                return pcm;
            } else {
                return null;
            }
        }

        static {
            Class<JavaLayerUtils> class_ = JavaLayerUtils.class;
            JavaLayerUtils.setHook(
                    string -> {
                        String string3 = class_.getPackageName().replace('.', '/');
                        String string2 = String.valueOf(string);
                        String string1 = String.valueOf(string3);
                        return ClResource.stream(
                                class_, "/" + string1 + "/" + string2);
                    });
        }

    }

    private static final class Pcm {
        short[] data;
        int channels;
        int rate;
        long mtime;
    }
}
