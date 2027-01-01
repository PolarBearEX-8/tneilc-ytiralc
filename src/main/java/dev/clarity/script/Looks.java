package dev.clarity.script;

import java.util.ArrayList;
import java.util.List;
import dev.clarity.Unload;
import dev.clarity.modules.visual.SkyShaders;
import dev.clarity.render.sky.CustomSky;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class Looks {
    private static final List<Looks.Look> ALL = new ArrayList<>();
    private static volatile double[] cam;
    private static volatile Vec3 camPos;
    private static volatile long camUntil;
    private static volatile double[] orbit;

    private Looks() {}

    static void set(
            Script script,
            Script.Owner owner,
            Effect.Kind kind,
            Effect effect,
            float[][] f,
            float[] g,
            float h) {
        ALL.removeIf(look -> look.owner == owner && look.effect.kind == kind);
        if (effect != null) {
            ALL.add(
                    new Looks.Look(
                            script,
                            owner,
                            effect,
                            f,
                            g,
                            new float[] {h},
                            kind == Effect.Kind.SKY ? effect.sky(f, g) : null));
        }

        frame();
    }

    static void drop(Script script) {
        if (ALL.removeIf(look -> look.script == script)) {
            frame();
        }
    }

    static void frame() {
        CustomSky customSky = null;

        for (int i = ALL.size() - 1; i >= 0 && customSky == null; i--) {
            Looks.Look look = (Looks.Look) ALL.get(i);
            if (look.sky != null
                    && look.script.running()
                    && look.owner.live()
                    && look.effect.ready()) {
                customSky = look.sky;
            }
        }

        SkyShaders.custom = customSky;
    }

    static void stop() {
        ALL.clear();
        SkyShaders.custom = null;
        cam = null;
        orbit(null);
    }

    public static void screen() {
        if (!ALL.isEmpty()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.level != null && minecraft.player != null && !Unload.isUnloaded()) {
                ArrayList<Effect> arrayList = null;
                ArrayList<Float> arrayList1 = null;

                for (Looks.Look look : (Iterable<Looks.Look>) ALL) {
                    if (look.effect.kind == Effect.Kind.SCREEN
                            && look.script.running()
                            && look.owner.live()
                            && look.effect.broken == null
                            && !(look.amount[0] <= 0.0F)) {
                        if (arrayList == null) {
                            arrayList = new ArrayList<>();
                            arrayList1 = new ArrayList<>();
                        }

                        if (arrayList.size() < 6) {
                            arrayList.add(look.effect);
                            arrayList1.add(look.amount[0]);
                        }
                    }
                }

                if (arrayList != null) {
                    Gfx.screen(arrayList, arrayList1);
                }
            }
        }
    }

    static void lookFrom(Vec3 vec3, Vec3 vec31) {
        cam = facing(vec3, vec31);
        camUntil = System.nanoTime() + 200000000L;
    }

    static void orbit(double[] d) {
        orbit = d;
        if (d == null) {
            camPos = null;
        }
    }

    private static double[] facing(Vec3 vec3, Vec3 vec31) {
        double d = vec31.x - vec3.x;
        double e = vec31.y - vec3.y;
        double f = vec31.z - vec3.z;
        return new double[] {
            vec3.x,
            vec3.y,
            vec3.z,
            Math.toDegrees(Math.atan2(-d, f)),
            Math.toDegrees(-Math.atan2(e, Math.sqrt(d * d + f * f)))
        };
    }

    public static double[] camera(float f) {
        double[] d = null;
        double[] e = orbit;
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (localPlayer != null && e != null) {
            double g =
                    Math.toRadians(
                            Mth.rotLerp(f, localPlayer.yBodyRotO, localPlayer.yBodyRot) + e[0]);
            double h = Math.toRadians(e[1]);
            Vec3 vec3 = localPlayer.getPosition(f).add(0.0, e[3], 0.0);
            d =
                    facing(
                            vec3.add(
                                    -Math.sin(g) * Math.cos(h) * e[2],
                                    Math.sin(h) * e[2],
                                    Math.cos(g) * Math.cos(h) * e[2]),
                            vec3);
        } else if (cam != null && localPlayer != null && System.nanoTime() < camUntil) {
            d = cam;
        }

        camPos = d == null ? null : new Vec3(d[0], d[1], d[2]);
        return d;
    }

    public static Vec3 cameraPos() {
        return camPos;
    }

    private record Look(
            Script script,
            Script.Owner owner,
            Effect effect,
            float[][] colors,
            float[] fog,
            float[] amount,
            CustomSky sky) {}
}
