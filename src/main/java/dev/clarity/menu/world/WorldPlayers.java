package dev.clarity.menu.world;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import dev.clarity.alts.AltStore;
import dev.clarity.alts.SessionSwapper;
import dev.clarity.clickgui.Canvas;
import dev.clarity.menu.AltSwitcher;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;

final class WorldPlayers {
    static final int MAX = 16;
    static final List<WorldPlayers.P> list = new ArrayList<>();
    private static final Map<String, WorldPlayers.P> STATE = new HashMap<>();
    static final float[] packed = new float[192];
    static int hovered = -1;
    static final float LX = 96.5F;
    static final float LY = 24.0F;
    static final float LZ = 105.2F;
    private static final int[] ORDER = new int[] {0, -1, 1, -2, 2};

    private WorldPlayers() {}

    static void update(float f, float g, boolean bl, String string, boolean bl1, float[] h) {
        Minecraft minecraft = Minecraft.getInstance();
        String string1 = AltSwitcher.currentName();
        ArrayList<WorldPlayers.P> arrayList = new ArrayList<>();
        if (bl) {
            String string2 = string != null && !string.isBlank() ? string.trim() : string1;
            UUID uUID = null;
            if (string == null || string.isBlank()) {
                uUID = currentUuid(minecraft);
            }

            WorldPlayers.P p = entry("self", string2, uUID, null, true, false);
            p.label = string1.isEmpty() ? string2 : string1;
            arrayList.add(p);
        }

        if (bl1) {
            String string5 = SessionSwapper.originalName();
            boolean bl2 = false;

            for (AltStore.Alt alt : AltStore.all()) {
                if (string5 != null && alt.name.equalsIgnoreCase(string5)) {
                    bl2 = true;
                }
            }

            if (string5 != null
                    && !string5.equalsIgnoreCase(string1)
                    && !bl2
                    && arrayList.size() < 16) {
                String string3 = String.valueOf(string5);
                arrayList.add(entry("orig:" + string3, string5, null, null, false, true));
            }

            ArrayList<AltStore.Alt> arrayList1 = new ArrayList<>(AltStore.all());
            arrayList1.sort((alt2, alt3) -> Long.compare(alt3.lastUsed, alt2.lastUsed));

            for (AltStore.Alt alt1 : (Iterable<AltStore.Alt>) arrayList1) {
                if (arrayList.size() >= 16) {
                    break;
                }

                if (!alt1.name.equalsIgnoreCase(string1) || !bl) {
                    String string4 = String.valueOf(alt1.uuid);
                    arrayList.add(
                            entry(
                                    "alt:" + string4,
                                    alt1.name,
                                    parseUuid(alt1.uuid),
                                    alt1,
                                    alt1.name.equalsIgnoreCase(string1),
                                    false));
                }
            }
        }

        list.clear();
        list.addAll(arrayList);
        float s = 1.0F - (float) Math.exp(-f * 3.0F);

        for (int t = 0; t < list.size(); t++) {
            WorldPlayers.P p1 = (WorldPlayers.P) list.get(t);
            int u = t / 5;
            int v = ORDER[t % 5];
            p1.x = 96.5F + v * 1.4F + u % 2 * 0.7F;
            p1.y = 24.0F;
            p1.z = 105.2F - u * 1.8F;
            p1.yaw = (float) Math.sin(p1.phase * 2.3F) * 0.16F;
            p1.appear = Math.min(1.0F, p1.appear + f * 2.5F);
            p1.hover =
                    p1.hover
                            + ((t == hovered ? 1.0F : 0.0F) - p1.hover)
                                    * (1.0F - (float) Math.exp(-f * 10.0F));
            p1.lookTimer -= f;
            if (p1.lookTimer <= 0.0F) {
                p1.lookTimer = 2.5F + rand(p1, g) * 4.0F;
                p1.lookYaw = (rand(p1, g + 1.7F) - 0.5F) * 1.4F;
                p1.lookPitch = (rand(p1, g + 3.1F) - 0.4F) * 0.35F;
            }

            float i = p1.lookYaw;
            float j = p1.lookPitch;
            if (p1.hover > 0.3F || t == hovered) {
                float k = p1.x;
                float l = p1.y + 1.62F;
                float m = p1.z;
                float n = h[0] - k;
                float o = h[1] - l;
                float q = h[2] - m;
                float r = (float) Math.atan2(n, q);
                i = wrap(r - p1.yaw);
                j = (float) (-Math.atan2(o, Math.sqrt(n * n + q * q)));
            }

            i = Math.max(-1.1F, Math.min(1.1F, i));
            j = Math.max(-0.6F, Math.min(0.6F, j));
            p1.headYaw = p1.headYaw + (i - p1.headYaw) * s;
            p1.headPitch = p1.headPitch + (j - p1.headPitch) * s;
            p1.slim = WorldSkins.bind(t, p1.name, p1.uuid);
            float w = g * 20.0F + p1.phase * 37.0F;
            int x = t * 12;
            packed[x] = p1.x;
            packed[x + 1] = p1.y - (1.0F - easeOut(p1.appear)) * 2.2F;
            packed[x + 2] = p1.z;
            packed[x + 3] = p1.yaw;
            packed[x + 4] = p1.headYaw;
            packed[x + 5] = p1.headPitch;
            packed[x + 6] = (float) Math.sin(w * 0.067F) * 0.05F;
            packed[x + 7] = (float) Math.sin(g * 1.4F + p1.phase) * 0.12F;
            packed[x + 8] = t;
            packed[x + 9] = p1.slim ? 1.0F : 0.0F;
            packed[x + 10] = p1.hover;
            packed[x + 11] = (float) Math.cos(w * 0.09F) * 0.05F + 0.05F;
        }
    }

    private static WorldPlayers.P entry(
            String string, String string1, UUID uUID, AltStore.Alt alt, boolean bl, boolean bl1) {
        WorldPlayers.P p =
                STATE.computeIfAbsent(
                        string,
                        string2 -> {
                            WorldPlayers.P p1 = new WorldPlayers.P();
                            p1.key = string2;
                            p1.phase = (string2.hashCode() & 65535) / 6553.6F;
                            p1.headYaw = 0.0F;
                            return p1;
                        });
        p.name = string1 == null ? "" : string1;
        p.label = p.name;
        p.uuid = uUID;
        p.alt = alt;
        p.current = bl;
        p.original = bl1;
        return p;
    }

    static UUID currentUuid(Minecraft minecraft) {
        try {
            User user = minecraft.getUser();
            if (user.getClass().getMethod("getProfileId").invoke(user) instanceof UUID uUID) {
                return uUID;
            }
        } catch (Throwable throwable) {
        }

        return null;
    }

    private static UUID parseUuid(String string) {
        if (string != null && !string.isEmpty()) {
            try {
                if (string.length() == 32) {
                    string = string.replaceFirst("(\\w{8})(\\w{4})(\\w{4})(\\w{4})(\\w{12})", "$1-$2-$3-$4-$5");
                }

                return UUID.fromString(string);
            } catch (Throwable throwable) {
                return null;
            }
        } else {
            return null;
        }
    }

    private static float rand(WorldPlayers.P p, float f) {
        double d = Math.sin(p.phase * 12.9898 + f * 78.233) * 43758.5453;
        return (float) (d - Math.floor(d));
    }

    private static float wrap(float f) {
        while (f > Math.PI) {
            f -= (float) (Math.PI * 2);
        }

        while (f < -Math.PI) {
            f += (float) (Math.PI * 2);
        }

        return f;
    }

    private static float easeOut(float f) {
        float g = 1.0F - f;
        return 1.0F - g * g * g;
    }

    static int pick(float[] f, float[] g) {
        int i = -1;
        float h = Float.MAX_VALUE;

        for (int j = 0; j < list.size(); j++) {
            WorldPlayers.P p = (WorldPlayers.P) list.get(j);
            float[] k = new float[] {p.x - 0.36F, p.y, p.z - 0.36F};
            float[] l = new float[] {p.x + 0.36F, p.y + 1.95F, p.z + 0.36F};
            float m = -Float.MAX_VALUE;
            float n = Float.MAX_VALUE;
            boolean bl = false;

            for (int o = 0; o < 3; o++) {
                if (Math.abs(g[o]) < 1.0E-7F) {
                    if (f[o] < k[o] || f[o] > l[o]) {
                        bl = true;
                        break;
                    }
                } else {
                    float q = (k[o] - f[o]) / g[o];
                    float r = (l[o] - f[o]) / g[o];
                    m = Math.max(m, Math.min(q, r));
                    n = Math.min(n, Math.max(q, r));
                }
            }

            if (!bl && !(n < Math.max(m, 0.0F)) && !(m >= h)) {
                h = m;
                i = j;
            }
        }

        return i;
    }

    static void drawNameTags(Canvas canvas, float f, float g, MenuWorld.Cam cam, String string) {
        for (int i = 0; i < list.size(); i++) {
            WorldPlayers.P p = (WorldPlayers.P) list.get(i);
            if (p.label != null && !p.label.isEmpty() && !(p.appear < 0.2F)) {
                float[] h = cam.project(p.x, packed[i * 12 + 1] + 2.08F, p.z);
                if (h != null) {
                    float j = h[2];
                    float k = Math.max(9.0F, Math.min(20.0F, g * 0.3F / (2.0F * cam.tanHalf * j)));
                    float l = h[0] * f;
                    float m = h[1] * g;
                    String string1 = p.label;
                    float n = canvas.textWidth("inter-med", k, string1);
                    float o = k * 0.35F;
                    float q = k * 1.25F;
                    float r = Math.min(1.0F, (p.appear - 0.2F) * 2.0F);
                    float s = p.hover;
                    int t = Math.round((0.28F + 0.22F * s) * r * 255.0F) << 24;
                    canvas.rect(l - n / 2.0F - o, m - q / 2.0F, n + o * 2.0F, q, 2.0F, t);
                    int u = Math.round(r * 255.0F) << 24 | (p.current ? 16777215 : 15132390);
                    canvas.text("inter-med", k, l, m + 0.5F, 18, u, string1);
                    if (p.current) {
                        canvas.circle(
                                l - n / 2.0F - o - k * 0.45F,
                                m,
                                k * 0.18F,
                                Math.round(r * 230.0F) << 24 | 6017390);
                    }

                    String string2 = null;
                    if (p.alt != null && string != null && string.equals(p.alt.uuid)) {
                        string2 = "Switching…";
                    } else if (s > 0.05F && !p.current) {
                        String string3 = String.valueOf(p.label);
                        string2 = "Click to play as " + string3;
                    }

                    if (string2 != null) {
                        float v = k * 0.72F;
                        canvas.text(
                                "inter",
                                v,
                                l,
                                m + q * 0.5F + v * 0.9F,
                                18,
                                Math.round(r * Math.max(s, 0.6F) * 220.0F) << 24 | 16777215,
                                string2);
                    }
                }
            }
        }
    }

    static final class P {
        String key;
        String name;
        String label;
        UUID uuid;
        AltStore.Alt alt;
        boolean current;
        boolean original;
        float x;
        float y;
        float z;
        float yaw;
        float headYaw;
        float headPitch;
        float lookYaw;
        float lookPitch;
        float lookTimer;
        float hover;
        float phase;
        float appear;
        boolean slim;
    }
}
