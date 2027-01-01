package dev.clarity.emote;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import dev.clarity.Clarity;
import dev.clarity.util.ClResource;

public final class EmoteClip {
    public static final int STRIDE = 52;
    public static final int TORSO = 0;
    public static final int HEAD = 7;
    public static final int ARM_R = 14;
    public static final int ARM_L = 22;
    public static final int LEG_R = 30;
    public static final int LEG_L = 38;
    public static final int ITEM = 46;
    public static final int ITEM_UP = 50;
    static final int[] PARTS = new int[] {0, 7, 14, 22, 30, 38};
    public final String id;
    public final String name;
    public final float fps;
    public final int frames;
    public final int loop;
    public final boolean crown;
    public final boolean item;
    public final boolean flex;
    public final boolean rite;
    public final float viewYaw;
    public final float viewPitch;
    public final float[] thumb = new float[52];
    private final float[] data;
    public static final float[] REST = rest();
    private static List<EmoteClip> all;
    private static List<EmoteClip> hidden;

    private EmoteClip(String string, String string1) {
        this.id = string;
        this.name = string1;
        this.fps = 30.0F;
        this.frames = 2;
        this.loop = 0;
        this.crown = this.item = this.flex = false;
        this.rite = true;
        this.viewYaw = 32.0F;
        this.viewPitch = 12.0F;
        System.arraycopy(rest(), 0, this.thumb, 0, 52);

        for (int i : new int[] {14, 22}) {
            this.thumb[i + 3] = -0.6F;
            this.thumb[i + 6] = 0.8F;
        }

        this.thumb[10] = 0.13F;
        this.thumb[13] = 0.9915F;
        this.data = new float[this.frames * 52];

        for (int j = 0; j < this.frames; j++) {
            System.arraycopy(this.thumb, 0, this.data, j * 52, 52);
        }
    }

    private EmoteClip(DataInputStream dataInputStream) throws IOException {
        this.rite = false;
        this.id = dataInputStream.readUTF();
        this.name = dataInputStream.readUTF();
        this.fps = dataInputStream.readFloat();
        this.frames = dataInputStream.readInt();
        this.loop = dataInputStream.readInt();
        int i = dataInputStream.readInt();
        this.crown = (i & 4) != 0;
        this.flex = (i & 8) != 0;
        this.item = (i & 2) != 0;
        dataInputStream.readFloat();
        dataInputStream.readFloat();
        this.viewYaw = dataInputStream.readFloat();
        this.viewPitch = dataInputStream.readFloat();
        dataInputStream.readFloat();
        dataInputStream.readFloat();

        for (int j = 0; j < 52; j++) {
            this.thumb[j] = dataInputStream.readFloat();
        }

        this.data = new float[this.frames * 52];

        for (int k = 0; k < this.data.length; k++) {
            this.data[k] = dataInputStream.readFloat();
        }
    }

    public void sample(double d, float[] f) {
        double e = Math.max(0.0, d) * this.fps;
        if (e >= this.frames) {
            e = this.loop + (e - this.loop) % (this.frames - this.loop);
        }

        int i = (int) e;
        float g = (float) (e - i);
        int j = i + 1 >= this.frames ? this.loop : i + 1;
        mix(this.data, i * 52, this.data, j * 52, g, f);
    }

    public static EmoteClip byId(String string) {
        for (EmoteClip emoteClip : all()) {
            if (emoteClip.id.equals(string)) {
                return emoteClip;
            }
        }

        return null;
    }

    static void mix(float[] f, int i, float[] g, int j, float h, float[] k) {
        for (int l : PARTS) {
            for (int m = 0; m < 3; m++) {
                k[l + m] = f[i + l + m] + (g[j + l + m] - f[i + l + m]) * h;
            }

            slerp(f, i + l + 3, g, j + l + 3, h, k, l + 3);
        }

        slerp(f, i + 46, g, j + 46, h, k, 46);

        for (int b = 21; b < 48; b += 8) {
            k[b] = f[i + b] + (g[j + b] - f[i + b]) * h;
        }

        k[50] = f[i + 50] + (g[j + 50] - f[i + 50]) * h;
    }

    private static void slerp(float[] f, int i, float[] g, int j, float h, float[] k, int l) {
        float m = f[i] * g[j] + f[i + 1] * g[j + 1] + f[i + 2] * g[j + 2] + f[i + 3] * g[j + 3];
        float n = m < 0.0F ? -1.0F : 1.0F;
        m = Math.abs(m);
        float o;
        float p;
        if (m > 0.9995F) {
            o = 1.0F - h;
            p = h;
        } else {
            double d = Math.acos(m);
            double e = Math.sin(d);
            o = (float) (Math.sin((1.0F - h) * d) / e);
            p = (float) (Math.sin(h * d) / e);
        }

        float r = 0.0F;

        for (int q = 0; q < 4; q++) {
            float t = f[i + q] * o + g[j + q] * n * p;
            k[l + q] = t;
            r += t * t;
        }

        r = r > 1.0E-12F ? (float) (1.0 / Math.sqrt(r)) : 1.0F;

        for (int s = 0; s < 4; s++) {
            k[l + s] = k[l + s] * r;
        }
    }

    public static void blend(float[] f, float[] g, float h, float[] i) {
        mix(f, 0, g, 0, h, i);
    }

    private static float[] rest() {
        float[] f = new float[52];
        float[][] g =
                new float[][] {
                    {0.0F, 12.0F, 0.0F},
                    {0.0F, 24.0F, 0.0F},
                    {-5.0F, 22.0F, 0.0F},
                    {5.0F, 22.0F, 0.0F},
                    {-1.9F, 12.0F, 0.0F},
                    {1.9F, 12.0F, 0.0F}
                };

        for (int i = 0; i < PARTS.length; i++) {
            int j = PARTS[i];
            f[j] = g[i][0];
            f[j + 1] = g[i][1];
            f[j + 2] = g[i][2];
            f[j + 6] = 1.0F;
        }

        f[49] = 1.0F;
        return f;
    }

    public static synchronized List<EmoteClip> all() {
        if (all == null) {
            ArrayList<EmoteClip> arrayList = new ArrayList<>(load("emotes"));
            arrayList.add(new EmoteClip("organ_rite", "Organ Rite"));
            all = Collections.unmodifiableList(arrayList);
        }

        return all;
    }

    public static synchronized EmoteClip hidden(String string) {
        if (hidden == null) {
            hidden = load("people");
        }

        for (EmoteClip emoteClip : (Iterable<EmoteClip>) hidden) {
            if (emoteClip.id.equals(string)) {
                return emoteClip;
            }
        }

        return null;
    }

    private static List<EmoteClip> load(String string) {
        ArrayList<EmoteClip> arrayList = new ArrayList<>();

        try {
            String string1 = String.valueOf(string);

            try (InputStream inputStream =
                    ClResource.stream(EmoteClip.class, "/assets/clarity/emotes/" + string1 + ".bin")) {
                if (inputStream != null) {
                    DataInputStream dataInputStream =
                            new DataInputStream(new BufferedInputStream(inputStream));
                    if (dataInputStream.readInt() == 1129071949 && dataInputStream.readInt() == 1) {
                        int i = dataInputStream.readInt();

                        for (int j = 0; j < i; j++) {
                            arrayList.add(new EmoteClip(dataInputStream));
                        }
                    }
                }
            }
        } catch (IOException iOException) {
            Clarity.LOGGER.error("[Clarity] Could not load emotes", iOException);
        }

        return Collections.unmodifiableList(arrayList);
    }
}
