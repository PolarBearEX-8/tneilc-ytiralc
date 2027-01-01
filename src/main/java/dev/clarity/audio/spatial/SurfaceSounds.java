package dev.clarity.audio.spatial;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import dev.clarity.modules.visual.Weather;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.levelgen.Heightmap.Types;

final class SurfaceSounds {
    private static final Random RNG = new Random();
    private static final Map<String, SoundEvent> EVENTS = new HashMap<>();
    private static double ownWet = 0.0;
    private static int lastRainHeard = -100000;
    private static int lastLayer = -100;
    private static int rainSoundTime = 0;
    private static int lastDrip = -100;
    private static float weatherRain = 0.0F;
    private static float weatherWet = 0.0F;
    private static final List<SurfaceSounds.Drip> DRIPS = new ArrayList<>();

    private SurfaceSounds() {}

    private static SoundEvent ev(String string) {
        return EVENTS.computeIfAbsent(
                string,
                string1 ->
                        SoundEvent.createVariableRangeEvent(
                                Identifier.fromNamespaceAndPath("minecraft", string1)));
    }

    static void footstep(
            Minecraft minecraft,
            SoundInstance soundInstance,
            String string2,
            int i,
            SpatialAudioEngine.Pending pending) {
        if (SpatialAudioEngine.footsteps) {
            LocalPlayer localPlayer = minecraft.player;
            double d = localPlayer.getX();
            double e = localPlayer.getY();
            double f = localPlayer.getZ();
            double g = soundInstance.getX();
            double h = soundInstance.getY();
            double j = soundInstance.getZ();
            boolean bl = (g - d) * (g - d) + (j - f) * (j - f) < 1.0 && Math.abs(h - e) < 1.5;
            if (!bl) {
                if (i == 1) {
                    pending.pitchMul = SpatialAudioEngine.rnd(0.97F, 1.03F);
                    pending.gainMul = SpatialAudioEngine.rnd(0.9F, 1.0F);
                }
            } else {
                WorldVoxels worldVoxels = SpatialAudioEngine.VOX;
                int k = Dda.floor(d);
                int l = Dda.floor(e - 0.05);
                int m = Dda.floor(f);
                int n = worldVoxels.matAt(k, l, m);
                int o = worldVoxels.matAt(k, Dda.floor(e + 0.05), m);
                float p = n != 6 && n != 18 ? (Mat.soft(n) ? 0.03F : 0.04F) : 0.06F;
                pending.pitchMul = 1.0F + SpatialAudioEngine.rnd(-p, p);
                float q = SpatialAudioEngine.rnd(0.86F, 1.0F);
                if ((n == 5 || n == 17) && worldVoxels.cell(k, l - 1, m) == 0) {
                    pending.pitchMul *= 0.93F;
                    pending.sendBoost = 1.35F;
                }

                if (i == 4) {
                    boolean bl1 = o == 15 && localPlayer.onGround() && !localPlayer.isUnderWater();
                    if (bl1) {
                        q *= 0.55F;
                        pending.pitchMul = pending.pitchMul * SpatialAudioEngine.rnd(1.15F, 1.3F);
                    }

                    pending.gainMul = q;
                } else {
                    float r = (float) ownWet;
                    float s = 0.0F;
                    float t = 0.0F;
                    float u = 0.0F;
                    int v = -1;

                    try {
                        if (Weather.groundActive()) {
                            Weather.Ground ground = Weather.groundState();
                            r = Math.max(r, ground.wet());
                            s = ground.puddles();
                            t = ground.freeze();
                            u = ground.cover();
                            v = ground.coverKind();
                        }
                    } catch (Throwable throwable1) {
                    }

                    boolean bl2 = false;
                    int w = Integer.MIN_VALUE;

                    try {
                        w = minecraft.level.getHeight(Types.MOTION_BLOCKING, k, m);
                        bl2 = e + 0.99 >= w;
                    } catch (Throwable throwable) {
                    }

                    String string = null;
                    float x = 0.0F;
                    float y = 1.0F;
                    if (bl2 && o != 15 && n != 0) {
                        if (u > 0.25F && v >= 1 && v <= 4) {
                            float bd = Math.min(1.0F, (u - 0.25F) / 0.5F);
                            switch (v) {
                                case 1:
                                    string = "block.snow.step";
                                    x = 0.75F * bd;
                                    y = SpatialAudioEngine.rnd(0.95F, 1.1F);
                                    break;
                                case 2:
                                default:
                                    string = "block.gravel.step";
                                    x = 0.35F * bd;
                                    y = SpatialAudioEngine.rnd(1.35F, 1.5F);
                                    break;
                                case 3:
                                    string = "block.sand.step";
                                    x = 0.6F * bd;
                                    y = SpatialAudioEngine.rnd(0.95F, 1.1F);
                                    break;
                                case 4:
                                    string = "block.sand.step";
                                    x = 0.45F * bd;
                                    y = SpatialAudioEngine.rnd(0.75F, 0.85F);
                            }
                        } else if (s > 0.01F && r > 0.05F) {
                            float z = dip(minecraft, k, m, w);
                            float ba =
                                    PuddleField.puddleAt(
                                            d,
                                            f,
                                            SpatialAudioEngine.lx,
                                            SpatialAudioEngine.lz,
                                            s,
                                            r,
                                            z);
                            if (ba > 0.5F) {
                                if (t > 0.5F) {
                                    string = "block.glass.step";
                                    x = 0.35F;
                                    y = SpatialAudioEngine.rnd(1.3F, 1.5F);
                                } else {
                                    float bb =
                                            PuddleField.depthAt(
                                                    d,
                                                    f,
                                                    SpatialAudioEngine.lx,
                                                    SpatialAudioEngine.lz,
                                                    s,
                                                    z);
                                    string = "entity.player.swim";
                                    x = 0.4F + 0.25F * bb;
                                    y = SpatialAudioEngine.rnd(1.5F, 1.8F);
                                }
                            }
                        }

                        if (string == null && r > 0.3F && (n == 3 || n == 4)) {
                            string = "block.mud.step";
                            x = 0.5F * Math.min(1.0F, (r - 0.3F) / 0.5F);
                            y = SpatialAudioEngine.rnd(1.05F, 1.2F);
                        }
                    }

                    int be = SpatialAudioEngine.tick;
                    if (string != null && x > 0.02F && be - lastLayer >= 2) {
                        lastLayer = be;
                        x = Math.min(0.8F, x);
                        q = Math.min(q, (float) Math.sqrt(1.0F - x * x));
                        String string1 = string;
                        float bf = x;
                        float bc = y;
                        SpatialAudioEngine.after(
                                () -> {
                                    float bm;
                                    try {
                                        bm = soundInstance.getVolume();
                                    } catch (Throwable throwable2) {
                                        bm = 0.15F;
                                    }

                                    if (bm > 0.0F) {
                                        minecraft.level.playLocalSound(
                                                d,
                                                e + 0.002,
                                                f,
                                                ev(string1),
                                                SoundSource.PLAYERS,
                                                Math.min(1.0F, bm * bf),
                                                bc,
                                                false);
                                    }
                                });
                    }

                    pending.gainMul = q;
                }
            }
        }
    }

    private static float dip(Minecraft minecraft, int i, int j, int k) {
        try {
            float f =
                    minecraft.level.getHeight(Types.MOTION_BLOCKING, i + 1, j)
                            + minecraft.level.getHeight(Types.MOTION_BLOCKING, i - 1, j)
                            + minecraft.level.getHeight(Types.MOTION_BLOCKING, i, j + 1)
                            + minecraft.level.getHeight(Types.MOTION_BLOCKING, i, j - 1);
            return Math.max(0.0F, Math.min(1.0F, f * 0.25F - k));
        } catch (Throwable throwable) {
            return 0.0F;
        }
    }

    static void rainDrop(
            Minecraft minecraft,
            double d,
            double e,
            double f,
            int k,
            SpatialAudioEngine.Pending pending) {
        lastRainHeard = SpatialAudioEngine.tick;
        if (SpatialAudioEngine.rain) {
            int i = SpatialAudioEngine.VOX.matAt(Dda.floor(d), Dda.floor(e), Dda.floor(f));
            float g = 1.0F;
            float h = 1.0F;
            float j = 1.0F;
            switch (i) {
                case 3:
                case 4:
                    h = 0.9F;
                    j = 0.85F;
                    break;
                case 5:
                case 17:
                    g = 0.96F;
                    break;
                case 6:
                case 18:
                    g = 0.9F;
                    break;
                case 7:
                case 8:
                case 9:
                    g = 1.15F;
                    h = 0.8F;
                    break;
                case 10:
                case 11:
                case 12:
                case 13:
                    h = 0.65F;
                    j = 0.5F;
                    break;
                case 14:
                    g = 1.08F;
                    h = 0.9F;
                    break;
                case 15:
                    g = 0.93F;
                    h = 0.95F;
                case 16:
            }

            pending.pitchMul = g * SpatialAudioEngine.rnd(0.97F, 1.03F);
            pending.gainMul = h;
            pending.hf *= j;
            pending.hfMul = j;
        }
    }

    static void tick(Minecraft minecraft) {
        int i = SpatialAudioEngine.tick;
        boolean bl = i - lastRainHeard < 60;
        ownWet = bl ? Math.min(1.0, ownWet + 0.0025) : Math.max(0.0, ownWet - 5.555555555555556E-4);
        if (!SpatialAudioEngine.rain) {
            DRIPS.clear();
        } else {
            if (i % 5 == 0) {
                weatherRain = 0.0F;
                weatherWet = 0.0F;

                try {
                    if (Weather.groundActive()) {
                        Weather.Ground ground = Weather.groundState();
                        weatherRain = Math.min(1.0F, ground.rainDensity() / 0.65F);
                        weatherWet = Math.min(1.0F, ground.wet());
                    }
                } catch (Throwable throwable1) {
                }
            }

            float k = Math.max((float) ownWet, weatherWet);
            float f = 0.0F;

            try {
                f = minecraft.level.getRainLevel(1.0F);
            } catch (Throwable throwable) {
            }

            if (weatherRain > 0.05F && f < 0.1F) {
                emulateRain(minecraft, weatherRain);
            }

            boolean bl1 = bl || weatherRain > 0.05F;
            float g = bl1 ? 1.0F : Math.max(0.0F, (k - 0.15F) / 0.85F);
            if (g <= 0.01F) {
                DRIPS.clear();
            } else {
                if (i % 6 == 0) {
                    scanDrips(minecraft, i);
                }

                DRIPS.removeIf(drip2 -> i - drip2.born > 300 || dist2(drip2) > 144.0);
                if (i - lastDrip >= 4 && !DRIPS.isEmpty()) {
                    double d = 0.0;

                    for (SurfaceSounds.Drip drip : (Iterable<SurfaceSounds.Drip>) DRIPS) {
                        d += drip.leaves ? 0.25 : 0.5;
                    }

                    d = Math.min(2.0, d * g);
                    if (!(RNG.nextDouble() >= d / 20.0)) {
                        SurfaceSounds.Drip drip1 =
                                (SurfaceSounds.Drip) DRIPS.get(RNG.nextInt(DRIPS.size()));
                        lastDrip = i;
                        String string = "block.pointed_dripstone.drip_water";
                        float h;
                        float j;
                        switch (drip1.mat) {
                            case 3:
                            case 4:
                            case 10:
                            case 11:
                            case 12:
                            case 13:
                            case 14:
                                h = 0.15F;
                                j = SpatialAudioEngine.rnd(0.7F, 0.85F);
                                break;
                            case 5:
                            case 7:
                            case 8:
                            case 9:
                            case 16:
                            case 17:
                            default:
                                h = 0.3F;
                                j = SpatialAudioEngine.rnd(0.95F, 1.3F);
                                break;
                            case 6:
                            case 18:
                                string = "block.pointed_dripstone.drip_water_into_cauldron";
                                h = 0.25F;
                                j = SpatialAudioEngine.rnd(0.9F, 1.2F);
                                break;
                            case 15:
                                h = 0.35F;
                                j = SpatialAudioEngine.rnd(0.8F, 1.0F);
                        }

                        minecraft.level.playLocalSound(
                                drip1.x + SpatialAudioEngine.rnd(-0.3F, 0.3F),
                                drip1.y,
                                drip1.z + SpatialAudioEngine.rnd(-0.3F, 0.3F),
                                ev(string),
                                SoundSource.WEATHER,
                                h,
                                j,
                                false);
                    }
                }
            }
        }
    }

    private static double dist2(SurfaceSounds.Drip drip) {
        double d = drip.x - SpatialAudioEngine.lx;
        double e = drip.y - SpatialAudioEngine.ly;
        double f = drip.z - SpatialAudioEngine.lz;
        return d * d + e * e + f * f;
    }

    private static void scanDrips(Minecraft minecraft, int i) {
        WorldVoxels worldVoxels = SpatialAudioEngine.VOX;
        int j = Dda.floor(SpatialAudioEngine.lx);
        int k = Dda.floor(SpatialAudioEngine.ly);
        int l = Dda.floor(SpatialAudioEngine.lz);

        for (int m = 0; m < 4 && DRIPS.size() < 10; m++) {
            int n = j + RNG.nextInt(15) - 7;
            int o = l + RNG.nextInt(15) - 7;

            int p;
            try {
                p = minecraft.level.getHeight(Types.MOTION_BLOCKING, n, o) - 1;
            } catch (Throwable throwable) {
                return;
            }

            if (p >= k - 3 && p <= k + 8) {
                int q = worldVoxels.matAt(n, p, o);
                if (q != 0 && q != 15 && q != 16 && worldVoxels.matAt(n, p - 1, o) == 0) {
                    boolean bl = q == 14;
                    if (!bl) {
                        boolean bl1 = false;

                        try {
                            bl1 =
                                    minecraft.level.getHeight(Types.MOTION_BLOCKING, n + 1, o) <= p
                                            || minecraft.level.getHeight(
                                                            Types.MOTION_BLOCKING, n - 1, o)
                                                    <= p
                                            || minecraft.level.getHeight(
                                                            Types.MOTION_BLOCKING, n, o + 1)
                                                    <= p
                                            || minecraft.level.getHeight(
                                                            Types.MOTION_BLOCKING, n, o - 1)
                                                    <= p;
                        } catch (Throwable throwable1) {
                        }

                        if (!bl1) {
                            continue;
                        }
                    }

                    for (int s = p - 2; s >= p - 16; s--) {
                        int r = worldVoxels.matAt(n, s, o);
                        if (r != 0 && (r != 14 || s <= p - 3)) {
                            DRIPS.add(new SurfaceSounds.Drip(n + 0.5, s + 1.0, o + 0.5, r, bl, i));
                            break;
                        }
                    }
                }
            }
        }
    }

    private static void emulateRain(Minecraft minecraft, float f) {
        int i = Dda.floor(SpatialAudioEngine.lx);
        int j = Dda.floor(SpatialAudioEngine.ly);
        int k = Dda.floor(SpatialAudioEngine.lz);
        int l = Integer.MIN_VALUE;
        int m = 0;
        int n = 0;
        int o = Math.max(1, (int) (12.0F * f * f));

        for (int p = 0; p < o; p++) {
            int q = i + RNG.nextInt(21) - 10;
            int r = k + RNG.nextInt(21) - 10;

            int s;
            try {
                s = minecraft.level.getHeight(Types.MOTION_BLOCKING, q, r);
            } catch (Throwable throwable) {
                return;
            }

            if (s <= j + 10 && s >= j - 10) {
                l = s - 1;
                m = q;
                n = r;
            }
        }

        if (l != Integer.MIN_VALUE && RNG.nextInt(3) < rainSoundTime++) {
            rainSoundTime = 0;

            boolean bl;
            try {
                bl = l > j + 1 && minecraft.level.getHeight(Types.MOTION_BLOCKING, i, k) > j;
            } catch (Throwable throwable1) {
                bl = false;
            }

            float g = Math.min(1.0F, 0.3F + f);
            if (bl) {
                minecraft.level.playLocalSound(
                        m + 0.5,
                        l + 0.5,
                        n + 0.5,
                        ev("weather.rain.above"),
                        SoundSource.WEATHER,
                        0.1F * g,
                        0.5F,
                        false);
            } else {
                minecraft.level.playLocalSound(
                        m + 0.5,
                        l + 0.5,
                        n + 0.5,
                        ev("weather.rain"),
                        SoundSource.WEATHER,
                        0.2F * g,
                        1.0F,
                        false);
            }
        }
    }

    private record Drip(double x, double y, double z, int mat, boolean leaves, int born) {}
}
