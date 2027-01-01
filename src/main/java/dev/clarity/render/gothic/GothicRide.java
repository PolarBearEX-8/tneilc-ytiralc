package dev.clarity.render.gothic;

import java.nio.charset.StandardCharsets;
import java.util.List;
import dev.clarity.modules.visual.Cars;
import dev.clarity.render.gothic.kit.GMath;
import dev.clarity.render.gothic.kit.GothicCar;
import dev.clarity.render.gothic.kit.GothicDrive;
import dev.clarity.render.gothic.kit.GothicFx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

public final class GothicRide {
    private static final double REACH = 3.2;
    private static final double HOVER = 0.75;
    private static final double BESIDE = 2.4;
    private static final Object OWNER = new Object();
    private static GothicCosmetics.Sounds audio;
    private static GothicCar car;
    private static boolean driving;
    private static boolean again;
    private static boolean jet;
    private static double lift;
    private static double climb;
    private static final GMath.V last = new GMath.V();
    private static final GMath.V vel = new GMath.V();

    private GothicRide() {}

    static boolean exists() {
        return car != null;
    }

    public static boolean driving() {
        return driving && car != null;
    }

    static void reset() {
        car = null;
        again = false;
        driving = false;
        vel.set(0.0, 0.0, 0.0);
    }

    private static boolean able(LocalPlayer localPlayer) {
        return localPlayer.isAlive()
                && !localPlayer.isPassenger()
                && !localPlayer.isSwimming()
                && !localPlayer.isSleeping()
                && !localPlayer.isSpectator();
    }

    private static void create(LocalPlayer localPlayer) {
        GothicAudio.want(
                "hearse_rise",
                "dissolve",
                "engine_loop",
                "hover_loop",
                "wheels_fold",
                "wheels_down",
                "land",
                "wind_loop");
        audio = new GothicCosmetics.Sounds(OWNER, false);
        car = new GothicCar(new GothicFx(GothicCosmetics.BLOCKS, audio));
        jet = Cars.jet();
    }

    private static void beside(LocalPlayer localPlayer) {
        Vec3 vec3 = localPlayer.position();
        double d = GothicCosmetics.kitYaw(localPlayer.getYRot());
        double[][] e = new double[][] {{2.4, -0.5}, {-2.4, -0.5}, {0.0, -4.4}, {0.0, 4.4}};
        GMath.V v = null;

        for (double[] f : e) {
            GMath.V v1 =
                    GMath.v(f[0], 0.0, f[1])
                            .rot(GMath.Q.axis(GMath.v(0.0, 1.0, 0.0), d))
                            .add(GMath.v(vec3.x, vec3.y, vec3.z));
            double g = GothicCosmetics.BLOCKS.ground(v1.x, v1.z, vec3.y + 0.2, 0.01);
            if (g > vec3.y - 6.0) {
                v1.y = g;
            }

            if (v == null) {
                v = v1;
            }

            if (GothicDrive.fits(GothicCosmetics.BLOCKS, v1, d)) {
                v = v1;
                break;
            }
        }

        car.p.set(v);
        car.yaw = d;
        car.summon();
    }

    private static void enter(LocalPlayer localPlayer) {
        GothicCosmetics.Worn worn = GothicCosmetics.worn(localPlayer);
        Vec3 vec3 = localPlayer.position();
        car.p.set(vec3.x, vec3.y, vec3.z);
        car.yaw = GothicCosmetics.kitYaw(localPlayer.getYRot());
        car.summon();
        worn.p.enterCar(car);
        last.set(car.p);
        vel.set(0.0, 0.0, 0.0);
        climb = 0.0;
        lift = 0.0;
        again = false;
        driving = true;
    }

    static void leave() {
        if (driving) {
            driving = false;
            LocalPlayer localPlayer = Minecraft.getInstance().player;
            if (localPlayer != null) {
                GothicCosmetics.worn(localPlayer).p.leaveCar(false);
            }

            if (car != null) {
                car.vanish();
                again = Cars.gothic();
            }
        }
    }

    public static void carKey(LocalPlayer localPlayer) {
        if (car != null) {
            if (driving) {
                leave();
            } else if (able(localPlayer) && car.visible && !again) {
                if (Math.hypot(localPlayer.getX() - car.p.x, localPlayer.getZ() - car.p.z) < 3.2
                        && Math.abs(localPlayer.getY() - car.p.y) < 3.0) {
                    GothicCosmetics.stopOrgan();
                    enter(localPlayer);
                } else {
                    car.vanish();
                    again = true;
                }
            }
        }
    }

    public static void poseKey() {
        if (car != null && car.appear > 1.2) {
            jet = !jet;
        }
    }

    static void update(
            Minecraft minecraft,
            LocalPlayer localPlayer,
            double d,
            float f,
            GMath.V v,
            boolean bl) {
        boolean bl1 = Cars.gothic();
        if (car == null) {
            if (!bl1 || !GothicCosmetics.ready("wraith")) {
                return;
            }

            create(localPlayer);
            if (Cars.startInside() && able(localPlayer)) {
                enter(localPlayer);
            } else {
                beside(localPlayer);
            }
        }

        if (!bl1 && car.visible) {
            again = false;
            if (driving) {
                leave();
            }

            again = false;
            car.vanish();
        }

        if (driving && !able(localPlayer)) {
            leave();
        }

        if (!(d <= 0.0)) {
            if (!car.visible) {
                if (again && bl1) {
                    again = false;
                    jet = Cars.jet();
                    beside(localPlayer);
                } else if (!bl1 && car.fx.quiet()) {
                    audio.stop("engine_loop");
                    audio.stop("hover_loop");
                    car = null;
                    return;
                }
            }

            audio.own = driving;
            GothicFx gothicFx = car.fx;
            gothicFx.cam.set(v);
            car.beginFx(d);
            car.begin(d);
            Vec3 vec3 = localPlayer.getPosition(f);
            boolean bl2 = localPlayer.isFallFlying() || localPlayer.getAbilities().flying;
            car.setFlying(car.appear > 1.2 && (jet || driving && bl2));
            if (driving) {
                GMath.V v1 = GMath.v(vec3.x, vec3.y, vec3.z);
                if (v1.distance(last) > 8.0) {
                    last.set(v1);
                    vel.set(0.0, 0.0, 0.0);
                }

                double e = 1.0 - Math.exp(-12.0 * d);
                vel.lerp(v1.copy().sub(last).mul(1.0 / d), e);
                last.set(v1);
                double g =
                        GMath.wrap(GothicCosmetics.kitYaw(localPlayer.getViewYRot(f)) - car.yaw)
                                * (1.0 - Math.exp(-9.0 * d));
                car.yaw += g;
                car.speed = -Math.sin(car.yaw) * vel.x - Math.cos(car.yaw) * vel.z;
                car.steer = GMath.damp(car.steer, GMath.clamp(-g / d * 0.45, -1.0, 1.0), 6.0, d);
                double h = GothicCosmetics.BLOCKS.ground(vec3.x, vec3.z, vec3.y + 0.2, 0.3);
                double i = car.air();
                lift =
                        GMath.damp(
                                lift,
                                car.flying ? Math.max(0.0, 0.75 - Math.max(0.0, vec3.y - h)) : 0.0,
                                5.0,
                                d);
                car.p.set(vec3.x, vec3.y + lift * Math.max(i, 0.2), vec3.z);
                climb = GMath.damp(climb, vel.y, 5.0, d);
                car.climb = climb;
            } else {
                car.speed = GMath.damp(car.speed, 0.0, 6.0, d);
                car.steer = GMath.damp(car.steer, 0.0, 6.0, d);
                climb = car.climb = 0.0;
                double j = GothicCosmetics.BLOCKS.ground(car.p.x, car.p.z, car.p.y + 0.2, 0.3);
                if (j > car.p.y - 40.0) {
                    car.p.y =
                            GMath.damp(car.p.y, j + (car.flying ? 0.75 * car.air() : 0.0), 5.0, d);
                }
            }

            tilt(d);
            car.tracks = bl && driving;
            car.pose(d);
            car.finishFx(d, driving);
        }
    }

    private static void tilt(double d) {
        double e = 0.0;
        double f = 0.0;
        if (car.air() < 0.5) {
            double[] g = new double[4];
            double h = -Math.sin(car.yaw);
            double i = -Math.cos(car.yaw);

            for (int j = 0; j < 4; j++) {
                double k = j < 2 ? 1.42 : -1.36;
                double l = j % 2 == 0 ? 0.86 : -0.86;
                g[j] =
                        Math.max(
                                car.p.y - 1.0,
                                GothicCosmetics.BLOCKS.ground(
                                        car.p.x + h * k - i * l,
                                        car.p.z + i * k + h * l,
                                        car.p.y + 0.35,
                                        0.05));
            }

            e = Math.atan2((g[0] + g[1]) / 2.0 - (g[2] + g[3]) / 2.0, 2.7);
            f = Math.atan2((g[0] + g[2]) / 2.0 - (g[1] + g[3]) / 2.0, 1.76);
            if (Math.abs(e) >= 0.4) {
                e = 0.0;
            }

            f =
                    (Math.abs(f) < 0.4 ? f : 0.0)
                            + GMath.clamp(car.steer * car.speed * 0.0035, -0.05, 0.05);
        } else {
            e = GMath.clamp(climb * 0.045 - car.speed * 0.004, -0.32, 0.32);
            f = car.steer * GMath.clamp(Math.abs(car.speed) / 12.0, 0.15, 1.0) * 0.52;
        }

        car.pitch = GMath.damp(car.pitch, e, 5.0, d);
        car.roll = GMath.damp(car.roll, f, 4.0, d);
    }

    static void scene(List<CosmeticRenderer.Scene> list, GMath.V v, GMath.V v1, GMath.V v2, double d, boolean bl) {
        if (car != null && !(car.p.distance(v) > 96.0)) {
            CosmeticRenderer.Scene scene = new CosmeticRenderer.Scene();
            car.draws(scene.draws);
            scene.fx = car.fx;
            if (car.visible && (Boolean) Minecraft.getInstance().options.entityShadows().get()) {
                car.fx.shade(car.p, car.yaw, 1.3, 2.75, 0.8 * (1.0 - car.dissolve), true);
            }

            scene.fx.build(v, v1, v2, d);
            scene.themed = bl;
            list.add(scene);
        }
    }

    public static Vec3 eye(LocalPlayer localPlayer) {
        if (!driving()) {
            return null;
        }

        float f = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 vec3 = localPlayer.getEyePosition(f);
        Vec3 vec31 = localPlayer.getPosition(f);
        double d = GMath.smooth(0.0, 0.6, car.appear);
        return new Vec3(
                Math.sin(car.yaw) * 0.13 * d,
                (vec31.y + lift * Math.max(car.air(), 0.2) + 1.4 - vec3.y) * d,
                Math.cos(car.yaw) * 0.13 * d);
    }
}
