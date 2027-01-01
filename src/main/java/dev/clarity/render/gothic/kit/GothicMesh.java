package dev.clarity.render.gothic.kit;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

public final class GothicMesh {
    public final Map<String, GothicMesh.Part> parts = new LinkedHashMap<>();

    public static GothicMesh read(InputStream inputStream) throws IOException {
        ByteBuffer byteBuffer =
                ByteBuffer.wrap(inputStream.readAllBytes()).order(ByteOrder.LITTLE_ENDIAN);
        if (byteBuffer.get() == 71
                && byteBuffer.get() == 77
                && byteBuffer.get() == 83
                && byteBuffer.get() == 72
                && byteBuffer.getInt() == 1) {
            GothicMesh gothicMesh = new GothicMesh();

            for (int i = byteBuffer.getInt(); i > 0; i--) {
                GothicMesh.Part part = new GothicMesh.Part();
                byte[] b = new byte[byteBuffer.getInt()];
                byteBuffer.get(b);
                part.name = new String(b, StandardCharsets.UTF_8);
                int j = byteBuffer.getInt();
                int k = byteBuffer.getInt();
                boolean bl = byteBuffer.getInt() != 0;
                part.vertices = new float[j * 8];

                for (int l = 0; l < j; l++) {
                    float[] f = new float[8];

                    for (int m = 0; m < 8; m++) {
                        f[m] = byteBuffer.getFloat();
                    }

                    float[] g = part.vertices;
                    int n = l * 8;
                    g[n] = f[0];
                    g[n + 1] = f[1];
                    g[n + 2] = f[2];
                    g[n + 3] = f[6];
                    g[n + 4] = f[7];
                    g[n + 5] = f[3];
                    g[n + 6] = f[4];
                    g[n + 7] = f[5];
                    if (bl) {
                        byteBuffer.position(byteBuffer.position() + 24);
                    }
                }

                part.indices = new int[k];

                for (int o = 0; o < k; o++) {
                    part.indices[o] = byteBuffer.getInt();
                }

                gothicMesh.parts.put(part.name, part);
            }

            return gothicMesh;
        } else {
            throw new IOException("not a gmesh");
        }
    }

    public static final class Part {
        public String name;
        public float[] vertices;
        public int[] indices;
    }
}
