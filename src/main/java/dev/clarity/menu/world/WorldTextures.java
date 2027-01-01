package dev.clarity.menu.world;

import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL30;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;

final class WorldTextures {
    static final String[] NAMES =
            new String[] {
                "grass_block_top",
                "grass_block_side",
                "grass_block_side_overlay",
                "dirt",
                "stone",
                "cobblestone",
                "oak_planks",
                "oak_log",
                "oak_log_top",
                "oak_leaves",
                "glass",
                "water_still",
                "dirt_path_top",
                "dirt_path_side",
                "farmland_moist",
                "wheat_stage7",
                "short_grass|grass",
                "poppy",
                "dandelion",
                "lantern",
                "torch",
                "stone_bricks",
                "spruce_planks",
                "hay_block_side",
                "hay_block_top",
                "oak_door_bottom",
                "oak_door_top",
                "snow",
                "grass_block_snow",
                "ice",
                "gravel",
                "spruce_log",
                "spruce_log_top",
                "spruce_leaves",
                "mossy_cobblestone",
                "glass_pane_top",
                "pumpkin_side",
                "pumpkin_top",
                "lily_pad",
                "sugar_cane",
                "iron_chain|chain",
                "bookshelf",
                "crafting_table_front",
                "crafting_table_side",
                "crafting_table_top",
                "sand",
                "coarse_dirt",
                "andesite",
                "cornflower"
            };
    static final int LAYERS = 64;
    private static int tex = 0;
    private static int size = 16;
    private static boolean[] missing = new boolean[NAMES.length];

    private WorldTextures() {}

    static int texture() {
        return tex;
    }

    static int size() {
        return size;
    }

    static boolean missing(int i) {
        return i < missing.length && missing[i];
    }

    static void load() {
        ByteBuffer[] byteBuffers = new ByteBuffer[NAMES.length];
        int[] i = new int[NAMES.length];
        int j = 0;

        for (int k = 0; k < NAMES.length; k++) {
            for (String string : NAMES[k].split("\\|")) {
                try {
                    ResourceManager resourceManager = Minecraft.getInstance().getResourceManager();
                    String string1 = String.valueOf(string);

                    try (InputStream inputStream =
                            resourceManager.open(Identifier.parse("minecraft:textures/block/" + string1 + ".png"))) {
                        int[] l = new int[1];
                        ByteBuffer byteBuffer = decodeFirstFrame(inputStream.readAllBytes(), l);
                        if (byteBuffer != null) {
                            byteBuffers[k] = byteBuffer;
                            i[k] = l[0];
                            j = Math.max(j, l[0]);
                            break;
                        }
                    }
                } catch (Throwable throwable1) {
                }
            }
        }

        size = Math.max(16, Math.min(128, j == 0 ? 16 : Integer.highestOneBit(j)));
        missing = new boolean[NAMES.length];
        if (tex == 0) {
            tex = GL11.glGenTextures();
        }

        GL11.glBindTexture(35866, tex);
        int m = Math.min(4, Integer.numberOfTrailingZeros(size));
        GL11.glTexParameteri(35866, 33085, m);

        for (int n = 0; n <= m; n++) {
            GL12.glTexImage3D(
                    35866, n, 32856, size >> n, size >> n, 64, 0, 6408, 5121, (ByteBuffer) null);
        }

        int o = GL11.glGetInteger(35055);
        GL15.glBindBuffer(35052, 0);
        GL11.glPixelStorei(3314, 0);
        GL11.glPixelStorei(3316, 0);
        GL11.glPixelStorei(3315, 0);
        GL11.glPixelStorei(3317, 1);

        for (int p = 0; p < NAMES.length; p++) {
            if (byteBuffers[p] == null) {
                missing[p] = true;
            } else {
                ByteBuffer byteBuffer1 = resample(byteBuffers[p], i[p], size);
                bleedTransparent(byteBuffer1, size);
                GL12.glTexSubImage3D(35866, 0, 0, 0, p, size, size, 1, 6408, 5121, byteBuffer1);
            }
        }

        GL15.glBindBuffer(35052, o);
        GL11.glBindTexture(35866, 0);
    }

    static void finish() {
        GL11.glBindTexture(35866, tex);
        GL30.glGenerateMipmap(35866);
        GL11.glTexParameteri(35866, 10241, 9986);
        GL11.glTexParameteri(35866, 10240, 9728);
        GL11.glTexParameteri(35866, 10242, 33071);
        GL11.glTexParameteri(35866, 10243, 33071);
        GL11.glBindTexture(35866, 0);
    }

    private static ByteBuffer decodeFirstFrame(byte[] b, int[] i) {
        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            ByteBuffer byteBuffer = BufferUtils.createByteBuffer(b.length);
            byteBuffer.put(b).flip();
            IntBuffer intBuffer = memoryStack.mallocInt(1);
            IntBuffer intBuffer1 = memoryStack.mallocInt(1);
            IntBuffer intBuffer2 = memoryStack.mallocInt(1);
            ByteBuffer byteBuffer1 =
                    STBImage.stbi_load_from_memory(
                            byteBuffer, intBuffer, intBuffer1, intBuffer2, 4);
            if (byteBuffer1 == null) {
                return null;
            }

            try {
                int j = intBuffer.get(0);
                int k = intBuffer1.get(0);
                if (j >= 1 && k >= j) {
                    ByteBuffer byteBuffer2 = BufferUtils.createByteBuffer(j * j * 4);

                    for (int l = 0; l < j * j * 4; l++) {
                        byteBuffer2.put(l, byteBuffer1.get(l));
                    }

                    i[0] = j;
                    return byteBuffer2;
                } else {
                    return null;
                }
            } finally {
                STBImage.stbi_image_free(byteBuffer1);
            }
        } catch (Throwable throwable) {
            return null;
        }
    }

    private static ByteBuffer resample(ByteBuffer byteBuffer, int i, int j) {
        if (i == j) {
            return byteBuffer;
        }

        ByteBuffer byteBuffer1 = BufferUtils.createByteBuffer(j * j * 4);

        for (int k = 0; k < j; k++) {
            for (int l = 0; l < j; l++) {
                int m = l * i / j;
                int n = k * i / j;

                for (int o = 0; o < 4; o++) {
                    byteBuffer1.put((k * j + l) * 4 + o, byteBuffer.get((n * i + m) * 4 + o));
                }
            }
        }

        return byteBuffer1;
    }

    private static void bleedTransparent(ByteBuffer byteBuffer, int i) {
        long l = 0L;
        long m = 0L;
        long n = 0L;
        long o = 0L;

        for (int j = 0; j < i * i; j++) {
            if ((byteBuffer.get(j * 4 + 3) & 255) >= 128) {
                l += byteBuffer.get(j * 4) & 0xFF;
                m += byteBuffer.get(j * 4 + 1) & 0xFF;
                n += byteBuffer.get(j * 4 + 2) & 0xFF;
                o++;
            }
        }

        if (o != 0L && o != (long) i * i) {
            byte d = (byte) (l / o);
            byte b = (byte) (m / o);
            byte c = (byte) (n / o);

            for (int k = 0; k < i * i; k++) {
                if ((byteBuffer.get(k * 4 + 3) & 255) == 0) {
                    byteBuffer.put(k * 4, d);
                    byteBuffer.put(k * 4 + 1, b);
                    byteBuffer.put(k * 4 + 2, c);
                }
            }
        }
    }

    static void dispose() {
        if (tex != 0) {
            GL11.glDeleteTextures(tex);
            tex = 0;
        }
    }
}
