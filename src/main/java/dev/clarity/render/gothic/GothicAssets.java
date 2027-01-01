package dev.clarity.render.gothic;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.Semaphore;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import dev.clarity.Clarity;
import dev.clarity.util.ClResource;
import dev.clarity.util.Packed;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;

public final class GothicAssets {
    private static final int BUDGET = 4194304;
    private static final String ROOT = "/assets/clarity/gothic/";
    private static final ExecutorService WORKERS = workers();
    private static final Semaphore IN_FLIGHT = new Semaphore(3);
    private static final Map<String, GothicGpu.Tex> TEXTURES = new HashMap<>();
    private static final Map<String, Boolean> REQUESTED = new HashMap<>();
    private static final ArrayDeque<Object[]> DECODED = new ArrayDeque<>();
    private static GothicAssets.Upload current;
    private static volatile int generation;
    private static volatile boolean failed;
    private static boolean low;
    private static volatile GothicAssets.Kit kit;
    private static final AtomicBoolean KIT_ASKED = new AtomicBoolean();

    private GothicAssets() {}

    private static ThreadPoolExecutor workers() {
        AtomicInteger atomicInteger = new AtomicInteger();
        ThreadPoolExecutor threadPoolExecutor =
                new ThreadPoolExecutor(
                        2,
                        2,
                        20L,
                        TimeUnit.SECONDS,
                        new LinkedBlockingQueue<>(),
                        runnable -> {
                            String string = String.valueOf(atomicInteger.incrementAndGet());
                            Thread thread = new Thread(runnable, "Clarity Gothic " + string);
                            thread.setDaemon(true);
                            thread.setPriority(1);
                            return thread;
                        });
        threadPoolExecutor.allowCoreThreadTimeOut(true);
        return threadPoolExecutor;
    }

    public static void async(Runnable runnable) {
        WORKERS.execute(runnable);
    }

    public static byte[] bytes(String string) throws IOException {
        String string1 = String.valueOf(string);
        byte[] b = ClResource.bytes(GothicAssets.class, "/assets/clarity/gothic/" + string1);
        if (b == null) {
            String string2 = String.valueOf(string);
            throw new IOException("missing " + string2);
        } else {
            return b;
        }
    }

    static byte[] decode(byte[] b, int[] i) throws IOException {
        ByteBuffer byteBuffer = MemoryUtil.memAlloc(b.length);

        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            byteBuffer.put(b).flip();
            IntBuffer intBuffer = memoryStack.mallocInt(1);
            IntBuffer intBuffer1 = memoryStack.mallocInt(1);
            IntBuffer intBuffer2 = memoryStack.mallocInt(1);
            ByteBuffer byteBuffer1 =
                    STBImage.stbi_load_from_memory(
                            byteBuffer, intBuffer, intBuffer1, intBuffer2, 4);
            if (byteBuffer1 == null) {
                throw new IOException(STBImage.stbi_failure_reason());
            }

            try {
                byte[] c = new byte[byteBuffer1.remaining()];
                byteBuffer1.get(0, c);
                i[0] = intBuffer.get(0);
                i[1] = intBuffer1.get(0);
                return c;
            } finally {
                STBImage.stbi_image_free(byteBuffer1);
            }
        } finally {
            MemoryUtil.memFree(byteBuffer);
        }
    }

    static byte[] picture(String string, int[] i) throws IOException {
        String string1 = String.valueOf(string);
        byte[] b = ClResource.bytes(GothicAssets.class, "/assets/clarity/gothic/" + string1 + ".jpg");
        if (b == null) {
            String string2 = String.valueOf(string);
            return decode(bytes(string2 + ".png"), i);
        }

        byte[] c = decode(b, i);
        boolean bl = string.endsWith("_orm");
        if (!bl && !string.contains("/fx_") && !string.endsWith("env_rgbm")) {
            return c;
        }

        int j = c.length / 2;
        byte[] d = new byte[j];

        for (int e = 0; e < j; e += 4) {
            d[e] = c[e];
            d[e + 1] = c[e + 1];
            d[e + 2] = bl ? c[j + e] : c[e + 2];
            d[e + 3] = bl ? -1 : c[j + e];
        }

        i[1] /= 2;
        return d;
    }

    static InputStream mesh(String string) throws IOException {
        String string1 = String.valueOf(string);
        ByteBuffer byteBuffer =
                ByteBuffer.wrap(bytes("meshes/" + string1 + ".gmesh")).order(ByteOrder.LITTLE_ENDIAN);
        if (byteBuffer.getInt(4) != 2) {
            return new ByteArrayInputStream(byteBuffer.array());
        }

        int i = byteBuffer.getInt();
        int j = byteBuffer.position(8).getInt();
        ByteArrayOutputStream byteArrayOutputStream =
                new ByteArrayOutputStream(byteBuffer.capacity() * 2);
        byteArrayOutputStream.writeBytes(
                ByteBuffer.allocate(12)
                        .order(ByteOrder.LITTLE_ENDIAN)
                        .putInt(i)
                        .putInt(1)
                        .putInt(j)
                        .array());

        for (int k = 0; k < j; k++) {
            byte[] b = new byte[byteBuffer.getInt()];
            byteBuffer.get(b);
            int l = byteBuffer.getInt();
            int m = byteBuffer.getInt();
            int n = byteBuffer.getInt();
            int o = n != 0 ? 14 : 8;
            ByteBuffer byteBuffer1 =
                    ByteBuffer.allocate(16 + b.length + (l * o + m) * 4)
                            .order(ByteOrder.LITTLE_ENDIAN);
            byteBuffer1.putInt(b.length).put(b).putInt(l).putInt(m).putInt(n);
            int p = byteBuffer1.position();

            for (int q = 0; q < o; q++) {
                float[] f = Packed.floats(byteBuffer, l);

                for (int r = 0; r < l; r++) {
                    byteBuffer1.putFloat(p + (r * o + q) * 4, f[r]);
                }
            }

            byteBuffer1.position(p + l * o * 4);

            for (int s : Packed.indices(byteBuffer, m)) {
                byteBuffer1.putInt(s);
            }

            byteArrayOutputStream.writeBytes(byteBuffer1.array());
        }

        return new ByteArrayInputStream(byteArrayOutputStream.toByteArray());
    }

    private static GothicAssets.Image load(String string, boolean bl) throws IOException {
        int[] i = new int[2];
        String string1 = String.valueOf(string);
        byte[] b = picture("textures/" + string1, i);
        if (string.endsWith("env_rgbm")) {
            return new GothicAssets.Image(string, i[0], i[1], new byte[][] {b});
        }

        List<byte[]> list =
                GothicTextures.mips(
                        b,
                        i[0],
                        i[1],
                        GothicTextures.isColor(string.substring(string.lastIndexOf(47) + 1)));
        ArrayList<byte[]> arrayList = new ArrayList<>();
        boolean bl1 = bl && !kept(string) && Math.max(i[0], i[1]) > 512;
        if (!bl1) {
            arrayList.add(b);
        }

        arrayList.addAll(list);
        int j =
                32
                        - Integer.numberOfLeadingZeros(
                                Math.min(bl1 ? i[0] >> 1 : i[0], bl1 ? i[1] >> 1 : i[1]));

        while (arrayList.size() > j) {
            arrayList.remove(arrayList.size() - 1);
        }

        return new GothicAssets.Image(
                string,
                bl1 ? i[0] >> 1 : i[0],
                bl1 ? i[1] >> 1 : i[1],
                arrayList.toArray(new byte[0][]));
    }

    private static boolean kept(String string) {
        return string.startsWith("c/");
    }

    public static boolean failed() {
        return failed;
    }

    private static void fail(String string, Throwable throwable) {
        if (!failed) {
            Logger logger = Clarity.LOGGER;
            String string1 = String.valueOf(string);
            logger.warn("[Clarity] Gothic Arms could not load " + string1, throwable);
        }

        failed = true;
    }

    public static void quality(boolean bl) {
        if (low != bl) {
            low = bl;
            releaseTextures();
        }
    }

    public static GothicGpu.Tex texture(String string) {
        GothicGpu.Tex tex = (GothicGpu.Tex) TEXTURES.get(string);
        if (tex == null && REQUESTED.putIfAbsent(string, Boolean.TRUE) == null) {
            int i = generation;
            boolean bl = low;
            async(
                    () -> {
                        boolean bl2 = false;
                        IN_FLIGHT.acquireUninterruptibly();

                        try {
                            if (i == generation || kept(string)) {
                                GothicAssets.Image image = load(string, bl);
                                synchronized (DECODED) {
                                    DECODED.add(new Object[] {image, i});
                                }

                                bl2 = true;
                                return;
                            }
                        } catch (Throwable throwable) {
                            fail(string, throwable);
                            return;
                        } finally {
                            if (!bl2) {
                                IN_FLIGHT.release();
                            }
                        }
                    });
        }

        return tex;
    }

    public static boolean pending() {
        synchronized (DECODED) {
            return current != null || !DECODED.isEmpty();
        }
    }

    public static void pump() {
        int i = 4194304;

        while (i > 0) {
            if (current == null) {
                Object[] objects;
                synchronized (DECODED) {
                    objects = (Object[]) DECODED.poll();
                }

                if (objects == null) {
                    return;
                }

                if ((Integer) objects[1] != generation
                        && !kept(((GothicAssets.Image) objects[0]).name)) {
                    IN_FLIGHT.release();
                    continue;
                }

                current =
                        new GothicAssets.Upload(
                                (GothicAssets.Image) objects[0], (Integer) objects[1]);
            }

            GothicAssets.Upload upload = current;
            if (upload.generation != generation && !kept(upload.image.name)) {
                upload.texture.close();
                current = null;
                IN_FLIGHT.release();
            } else {
                int m = Math.max(1, upload.image.width >> upload.level);
                int j = Math.max(1, upload.image.height >> upload.level);
                int k = Math.min(j - upload.row, Math.max(1, i / (m * 4)));
                int l = k * m * 4;
                ByteBuffer byteBuffer = MemoryUtil.memAlloc(l);

                try {
                    byteBuffer.put(upload.image.levels[upload.level], upload.row * m * 4, l).flip();
                    GothicGpu.upload(upload.texture, byteBuffer, upload.level, upload.row, m, k);
                } finally {
                    MemoryUtil.memFree(byteBuffer);
                }

                i -= l;
                upload.row += k;
                if (upload.row >= j) {
                    upload.row = 0;
                    upload.image.levels[upload.level] = null;
                    upload.level++;
                }

                if (upload.level >= upload.image.levels.length) {
                    TEXTURES.put(upload.image.name, upload.texture);
                    current = null;
                    IN_FLIGHT.release();
                }
            }
        }
    }

    public static void releaseTextures() {
        generation++;
        TEXTURES.entrySet()
                .removeIf(
                        entry -> {
                            if (kept((String) entry.getKey())) {
                                return false;
                            }

                            ((GothicGpu.Tex) entry.getValue()).close();
                            return true;
                        });
        REQUESTED.keySet().removeIf(string -> !kept(string));
        failed = false;
    }

    static void release(String string) {
        TEXTURES.entrySet()
                .removeIf(
                        entry -> {
                            if (!((String) entry.getKey()).startsWith(string)) {
                                return false;
                            }

                            ((GothicGpu.Tex) entry.getValue()).close();
                            REQUESTED.remove(entry.getKey());
                            return true;
                        });
    }

    public static GothicAssets.Kit kit() {
        if (kit == null && KIT_ASKED.compareAndSet(false, true)) {
            async(
                    () -> {
                        try {
                            GothicAssets.Kit kitx = new GothicAssets.Kit();

                            for (GothicStage.Weapon weapon : GothicStage.Weapon.values()) {
                                Map<GothicStage.Weapon, GothicAnimation> map = kitx.animations;
                                String string = String.valueOf(weapon.id);
                                map.put(
                                        weapon,
                                        new GothicAnimation(
                                                new ByteArrayInputStream(
                                                        bytes("animations/" + string + ".ganim"))));
                                kitx.meshes.put(weapon, GothicFrame.readMesh(mesh(weapon.id)));
                            }

                            kitx.right = GothicFrame.readMesh(mesh("gauntlet_r"));
                            kitx.left = GothicFrame.readMesh(mesh("gauntlet_l"));
                            kit = kitx;
                        } catch (Throwable throwable) {
                            fail("models", throwable);
                        }
                    });
        }

        return kit;
    }

    public static final class Image {
        final String name;
        final int width;
        final int height;
        final byte[][] levels;

        Image(String string, int i, int j, byte[][] b) {
            this.name = string;
            this.width = i;
            this.height = j;
            this.levels = b;
        }
    }

    public static final class Kit {
        public final Map<GothicStage.Weapon, GothicAnimation> animations = new EnumMap<>(GothicStage.Weapon.class);
        public final Map<GothicStage.Weapon, List<GothicFrame.Part>> meshes = new EnumMap<>(GothicStage.Weapon.class);
        public List<GothicFrame.Part> right;
        public List<GothicFrame.Part> left;
    }

    private static final class Upload {
        final GothicAssets.Image image;
        final GothicGpu.Tex texture;
        final int generation;
        int level;
        int row;

        Upload(GothicAssets.Image image, int i) {
            this.image = image;
            this.generation = i;
            String string = String.valueOf(image.name);
            this.texture =
                    GothicGpu.image(
                            "Gothic " + string, image.width, image.height, image.levels.length);
        }

    }
}
