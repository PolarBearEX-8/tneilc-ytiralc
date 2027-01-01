package dev.clarity.render.gothic;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

public final class GothicAnimation {
    public final String[] nodes;
    public final int[] parent;
    private final float[] bind;
    private final Map<String, GothicAnimation.Clip> clips = new LinkedHashMap<>();
    private final Map<String, Integer> index = new HashMap<>();

    public GothicAnimation(InputStream inputStream) throws IOException {
        try (DataInputStream dataInputStream =
                new DataInputStream(new BufferedInputStream(inputStream))) {
            if (dataInputStream.readInt() != 1195462221 || dataInputStream.readInt() != 1) {
                throw new IOException("Not a .ganim v1 file");
            }

            int i = dataInputStream.readUnsignedShort();
            this.nodes = new String[i];
            this.parent = new int[i];
            this.bind = new float[i * 10];

            for (int j = 0; j < i; j++) {
                this.nodes[j] = dataInputStream.readUTF();
                this.index.put(this.nodes[j], j);
                this.parent[j] = dataInputStream.readShort();

                for (int k = 0; k < 10; k++) {
                    this.bind[j * 10 + k] = dataInputStream.readFloat();
                }
            }

            int n = dataInputStream.readUnsignedShort();

            for (int o = 0; o < n; o++) {
                GothicAnimation.Clip clip = new GothicAnimation.Clip();
                clip.name = dataInputStream.readUTF();
                clip.duration = dataInputStream.readFloat();
                clip.seconds = Math.round(clip.duration * 1000.0) / 1000.0;
                clip.loop = dataInputStream.readBoolean();
                clip.tracks = new GothicAnimation.Track[dataInputStream.readUnsignedShort()];

                for (int l = 0; l < clip.tracks.length; l++) {
                    GothicAnimation.Track track = clip.tracks[l] = new GothicAnimation.Track();
                    track.node = dataInputStream.readUnsignedShort();
                    track.kind = dataInputStream.readUnsignedByte();
                    int m = dataInputStream.readUnsignedShort();
                    track.times = floats(dataInputStream, m);
                    track.values = floats(dataInputStream, m * (track.kind == 1 ? 4 : 3));
                }

                int p = dataInputStream.readUnsignedByte();

                for (int q = 0; q < p; q++) {
                    String string = dataInputStream.readUTF();
                    clip.curves.put(
                            string, floats(dataInputStream, dataInputStream.readUnsignedShort()));
                }

                clip.events = new GothicAnimation.Event[dataInputStream.readUnsignedShort()];

                for (int r = 0; r < clip.events.length; r++) {
                    clip.events[r] =
                            new GothicAnimation.Event(
                                    dataInputStream.readFloat(),
                                    dataInputStream.readUTF(),
                                    dataInputStream.readUTF(),
                                    dataInputStream.readFloat(),
                                    dataInputStream.readFloat());
                }

                this.clips.put(clip.name, clip);
            }
        }
    }

    private static float[] floats(DataInputStream dataInputStream, int i) throws IOException {
        float[] f = new float[i];

        for (int j = 0; j < i; j++) {
            f[j] = dataInputStream.readFloat();
        }

        return f;
    }

    public GothicAnimation.Clip clip(String string) {
        return (GothicAnimation.Clip) this.clips.get(string);
    }

    public Set<String> clipNames() {
        return this.clips.keySet();
    }

    public int node(String string) {
        Integer integer = (Integer) this.index.get(string);
        return integer == null ? -1 : integer;
    }

    public GothicAnimation.Pose newPose() {
        return new GothicAnimation.Pose();
    }

    private static void mix(
            float[] f, int i, float[] g, int j, float h, float[] k, int l, boolean bl) {
        if (!bl) {
            for (int s = 0; s < 3; s++) {
                k[l + s] = f[i + s] + (g[j + s] - f[i + s]) * h;
            }
        } else {
            float m = 0.0F;

            for (int n = 0; n < 4; n++) {
                m += f[i + n] * g[j + n];
            }

            float t = m < 0.0F ? -1.0F : 1.0F;
            float o = 0.0F;
            m = Math.abs(m);
            float p = 1.0F - h;
            float q = h;
            if (m < 0.9995F) {
                double d = Math.acos(m);
                double e = Math.sin(d);
                p = (float) (Math.sin((1.0F - h) * d) / e);
                q = (float) (Math.sin(h * d) / e);
            }

            float[] u = new float[4];

            for (int r = 0; r < 4; r++) {
                u[r] = f[i + r] * p + g[j + r] * q * t;
                o += u[r] * u[r];
            }

            o = (float) Math.sqrt(o);

            for (int v = 0; v < 4; v++) {
                k[l + v] = u[v] / o;
            }
        }
    }

    public static final class Clip {
        public String name;
        public float duration;
        public double seconds;
        public boolean loop;
        public GothicAnimation.Event[] events;
        GothicAnimation.Track[] tracks;
        final Map<String, float[]> curves = new HashMap<>();

        public float curve(String string, float f, float g) {
            float[] h = (float[]) this.curves.get(string);
            if (h == null) {
                return g;
            }

            float i = Math.max(0.0F, Math.min(f * 60.0F, h.length - 1));
            int j = (int) i;
            int k = Math.min(j + 1, h.length - 1);
            return h[j] + (h[k] - h[j]) * (i - j);
        }
    }

    public static final class Event {
        public final float time;
        public final String type;
        public final String id;
        public final float volume;
        public final float pitch;

        Event(float f, String string, String string1, float g, float h) {
            this.time = f;
            this.type = string;
            this.id = string1;
            this.volume = g;
            this.pitch = h;
        }
    }

    public final class Pose {
        final float[] local = (float[]) GothicAnimation.this.bind.clone();
        private final float[] world = new float[GothicAnimation.this.nodes.length * 16];

        public void sample(GothicAnimation.Clip clip, float f) {
            System.arraycopy(
                    GothicAnimation.this.bind, 0, this.local, 0, GothicAnimation.this.bind.length);

            for (GothicAnimation.Track track : clip.tracks) {
                int i = track.kind == 1 ? 4 : 3;
                int j = track.node * 10 + (track.kind == 0 ? 0 : (track.kind == 1 ? 3 : 7));
                int k = track.times.length;
                byte b = 0;
                if (k > 1 && f > track.times[0]) {
                    int l = 0;
                    int m = k - 1;

                    while (m - l > 1) {
                        int n = l + m >>> 1;
                        if (track.times[n] <= f) {
                            l = n;
                        } else {
                            m = n;
                        }
                    }

                    b = (byte) (f >= track.times[k - 1] ? k - 1 : l);
                }

                if (b < k - 1 && !(f <= track.times[0])) {
                    float g = (f - track.times[b]) / (track.times[b + 1] - track.times[b]);
                    GothicAnimation.mix(
                            track.values,
                            b * i,
                            track.values,
                            (b + 1) * i,
                            g,
                            this.local,
                            j,
                            track.kind == 1);
                } else {
                    System.arraycopy(track.values, b * i, this.local, j, i);
                }
            }
        }

        public void blend(GothicAnimation.Pose pose1, float f) {
            for (int i = 0; i < GothicAnimation.this.nodes.length; i++) {
                int j = i * 10;
                GothicAnimation.mix(this.local, j, pose1.local, j, f, this.local, j, false);
                GothicAnimation.mix(
                        this.local, j + 3, pose1.local, j + 3, f, this.local, j + 3, true);
                GothicAnimation.mix(
                        this.local, j + 7, pose1.local, j + 7, f, this.local, j + 7, false);
            }
        }

        public double[] matrixD(int i) {
            double[] d = new double[16];

            for (int j = 0; j < 16; j++) {
                d[j] = this.world[i * 16 + j];
            }

            return d;
        }

        void place(int i, double[] d) {
            for (int j = 0; j < 16; j++) {
                this.world[i * 16 + j] = (float) d[j];
            }
        }

        public void copy(GothicAnimation.Pose pose1) {
            System.arraycopy(pose1.local, 0, this.local, 0, this.local.length);
        }

        public void solve() {
            float[] f = new float[16];

            for (int i = 0; i < GothicAnimation.this.nodes.length; i++) {
                int j = i * 10;
                float g = this.local[j + 3];
                float h = this.local[j + 4];
                float k = this.local[j + 5];
                float l = this.local[j + 6];
                float m = this.local[j + 7];
                float n = this.local[j + 8];
                float o = this.local[j + 9];
                f[0] = (1.0F - 2.0F * (h * h + k * k)) * m;
                f[1] = 2.0F * (g * h + k * l) * m;
                f[2] = 2.0F * (g * k - h * l) * m;
                f[3] = 0.0F;
                f[4] = 2.0F * (g * h - k * l) * n;
                f[5] = (1.0F - 2.0F * (g * g + k * k)) * n;
                f[6] = 2.0F * (h * k + g * l) * n;
                f[7] = 0.0F;
                f[8] = 2.0F * (g * k + h * l) * o;
                f[9] = 2.0F * (h * k - g * l) * o;
                f[10] = (1.0F - 2.0F * (g * g + h * h)) * o;
                f[11] = 0.0F;
                f[12] = this.local[j];
                f[13] = this.local[j + 1];
                f[14] = this.local[j + 2];
                f[15] = 1.0F;
                int p = GothicAnimation.this.parent[i];
                if (p < 0) {
                    System.arraycopy(f, 0, this.world, i * 16, 16);
                } else {
                    for (int q = 0; q < 4; q++) {
                        for (int r = 0; r < 4; r++) {
                            float s = 0.0F;

                            for (int t = 0; t < 4; t++) {
                                s += this.world[p * 16 + t * 4 + r] * f[q * 4 + t];
                            }

                            this.world[i * 16 + q * 4 + r] = s;
                        }
                    }
                }
            }
        }

        public float[] matrix(int i) {
            return Arrays.copyOfRange(this.world, i * 16, i * 16 + 16);
        }

        public boolean visible(int i) {
            int j = i * 10 + 7;
            return Math.abs(this.local[j]) > 0.004F;
        }
    }

    private static final class Track {
        int node;
        int kind;
        float[] times;
        float[] values;
    }
}
