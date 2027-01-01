package dev.clarity.menu.world;

import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import dev.clarity.render.SkinFetch;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL15;

final class WorldSkins {
    static final int SLOTS = 16;
    private static final Map<Integer, ByteBuffer> DEFAULTS = new ConcurrentHashMap<>();
    private static int tex = 0;
    private static final String[] slotKey = new String[16];
    private static final boolean[] slotSlim = new boolean[16];
    private static final String[] DEFAULT_NAMES =
            new String[] {
                "alex",
                "ari",
                "efe",
                "kai",
                "makena",
                "noor",
                "steve",
                "sunny",
                "zuri"
            };

    private WorldSkins() {}

    static int texture() {
        if (tex == 0) {
            tex = GL11.glGenTextures();
            GL11.glBindTexture(35866, tex);
            GL12.glTexImage3D(35866, 0, 32856, 64, 64, 16, 0, 6408, 5121, (ByteBuffer) null);
            GL11.glTexParameteri(35866, 10241, 9728);
            GL11.glTexParameteri(35866, 10240, 9728);
            GL11.glTexParameteri(35866, 33085, 0);
            GL11.glBindTexture(35866, 0);
            Arrays.fill(slotKey, null);
        }

        return tex;
    }

    static UUID offlineUuid(String string) {
        String string1 = String.valueOf(string);
        return UUID.nameUUIDFromBytes(("OfflinePlayer:" + string1).getBytes(StandardCharsets.UTF_8));
    }

    static boolean bind(int i, String string, UUID uUID) {
        texture();
        String string1 = SkinFetch.key(string, uUID);
        SkinFetch.Entry entry = SkinFetch.request(string, uUID);
        ByteBuffer byteBuffer = entry.rgba;
        UUID uUID1 = uUID != null ? uUID : offlineUuid(string == null ? "" : string);
        int j = Math.floorMod(uUID1.hashCode(), DEFAULT_NAMES.length * 2);
        String string4;
        if (byteBuffer != null) {
            string4 = string1;
        } else {
            String string3 = String.valueOf(j);
            string4 = "default:" + string3;
        }

        String string2 = string4;
        if (!string2.equals(slotKey[i])) {
            boolean bl;
            if (byteBuffer != null) {
                bl = entry.slim;
            } else {
                byteBuffer = defaultSkin(j);
                bl = j < DEFAULT_NAMES.length;
            }

            upload(i, byteBuffer);
            slotKey[i] = string2;
            slotSlim[i] = bl;
        }

        return slotSlim[i];
    }

    private static ByteBuffer defaultSkin(int i) {
        return DEFAULTS.computeIfAbsent(
                i,
                integer -> {
                    String string = DEFAULT_NAMES[integer % DEFAULT_NAMES.length];
                    String string1 = integer < DEFAULT_NAMES.length ? "slim" : "wide";
                    String[] strings = new String[2];
                    String string4 = String.valueOf(string);
                    String string3 = String.valueOf(string1);
                    strings[0] = "textures/entity/player/" + string3 + "/" + string4 + ".png";
                    String string5 = String.valueOf(string);
                    strings[1] = "textures/entity/" + string5 + ".png";

                    for (String string2 : strings) {
                        try {
                            ResourceManager resourceManager =
                                    Minecraft.getInstance().getResourceManager();
                            String string6 = String.valueOf(string2);

                            try (InputStream inputStream =
                                    resourceManager.open(Identifier.parse("minecraft:" + string6))) {
                                ByteBuffer byteBuffer =
                                        SkinFetch.decode(inputStream.readAllBytes());
                                if (byteBuffer != null) {
                                    return byteBuffer;
                                }
                            }
                        } catch (Throwable throwable1) {
                        }
                    }

                    return builtInDefault();
                });
    }

    private static void upload(int i, ByteBuffer byteBuffer) {
        int j = GL11.glGetInteger(35055);
        int k = GL11.glGetInteger(3314);
        int l = GL11.glGetInteger(3316);
        int m = GL11.glGetInteger(3315);
        int n = GL11.glGetInteger(3317);
        GL15.glBindBuffer(35052, 0);
        GL11.glPixelStorei(3314, 0);
        GL11.glPixelStorei(3316, 0);
        GL11.glPixelStorei(3315, 0);
        GL11.glPixelStorei(3317, 1);
        GL11.glBindTexture(35866, tex);
        GL12.glTexSubImage3D(35866, 0, 0, 0, i, 64, 64, 1, 6408, 5121, byteBuffer);
        GL11.glBindTexture(35866, 0);
        GL11.glPixelStorei(3314, k);
        GL11.glPixelStorei(3316, l);
        GL11.glPixelStorei(3315, m);
        GL11.glPixelStorei(3317, n);
        GL15.glBindBuffer(35052, j);
    }

    private static ByteBuffer builtInDefault() {
        ByteBuffer byteBuffer = BufferUtils.createByteBuffer(16384);
        int i = 12883574;
        int j = 4335638;
        int k = 2528928;
        int l = 3423884;
        int m = 4605516;
        fill(byteBuffer, 0, 0, 32, 16, i);
        fill(byteBuffer, 8, 0, 8, 8, j);
        fill(byteBuffer, 24, 8, 8, 8, j);
        fill(byteBuffer, 0, 8, 8, 3, j);
        fill(byteBuffer, 16, 8, 8, 3, j);
        fill(byteBuffer, 8, 8, 8, 2, j);
        fill(byteBuffer, 9, 12, 2, 1, 16777215);
        fill(byteBuffer, 13, 12, 2, 1, 16777215);
        fill(byteBuffer, 10, 12, 1, 1, 3945100);
        fill(byteBuffer, 13, 12, 1, 1, 3945100);
        fill(byteBuffer, 16, 16, 24, 16, k);
        fill(byteBuffer, 40, 16, 16, 16, k);
        fill(byteBuffer, 40, 26, 16, 6, i);
        fill(byteBuffer, 32, 48, 16, 16, k);
        fill(byteBuffer, 32, 58, 16, 6, i);
        fill(byteBuffer, 0, 16, 16, 16, l);
        fill(byteBuffer, 0, 29, 16, 3, m);
        fill(byteBuffer, 16, 48, 16, 16, l);
        fill(byteBuffer, 16, 61, 16, 3, m);
        return byteBuffer;
    }

    private static void fill(ByteBuffer byteBuffer, int i, int j, int k, int l, int m) {
        for (int n = j; n < j + l; n++) {
            for (int o = i; o < i + k; o++) {
                int p = (n * 64 + o) * 4;
                byteBuffer.put(p, (byte) (m >> 16));
                byteBuffer.put(p + 1, (byte) (m >> 8));
                byteBuffer.put(p + 2, (byte) m);
                byteBuffer.put(p + 3, (byte) -1);
            }
        }
    }

    static void dispose() {
        if (tex != 0) {
            GL11.glDeleteTextures(tex);
            tex = 0;
        }

        Arrays.fill(slotKey, null);
    }
}
