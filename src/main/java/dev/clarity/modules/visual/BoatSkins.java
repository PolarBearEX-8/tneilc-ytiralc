package dev.clarity.modules.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.WeakHashMap;
import dev.clarity.WorldRenderEvent;
import dev.clarity.compat.Nums;
import dev.clarity.modules.ModuleBase;
import dev.clarity.render.PoseCapture;
import dev.clarity.render.ShaderWarmup;
import dev.clarity.render.light.LightBus;
import dev.clarity.render.worldfx.CosmeticRender;
import dev.clarity.render.worldfx.PropMesh;
import dev.clarity.util.ClarityRenderUtils;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class BoatSkins extends ModuleBase {
    public static BoatSkins INSTANCE;
    private static final double PX = 0.05859375;
    private static final double HIP = 0.703125;
    private static final Map<AbstractBoat, BoatSkins.Ride> RIDES = new WeakHashMap<>();
    private static final Map<Object, BoatSkins.Rider> RIDERS = new WeakHashMap<>();
    private static AbstractBoat mine;
    private final WorldRenderEvent.Listener renderListener = this::onWorldRender;
    private final PropMesh.Look look = new PropMesh.Look();
    private boolean registered;
    private static final Vector3f V = new Vector3f();
    private static final double[] AT = new double[3];
    private static final Quaternionf Q = new Quaternionf();
    private static final Matrix3f T = new Matrix3f();

    public BoatSkins() {
        super("Boat Skins", "Visual");
        INSTANCE = this;
        if (this.isEnabled()) {
            this.listen(true);
        }
    }

    @Override
    public void onEnable() {
        this.listen(true);
    }

    @Override
    public void onDisable() {
        this.listen(false);
        RIDES.clear();
        RIDERS.clear();
        mine = null;
    }

    private void listen(boolean bl) {
        if (bl != this.registered) {
            this.registered = bl;
            if (bl) {
                WorldRenderEvent.register(this.renderListener);
            } else {
                WorldRenderEvent.unregister(this.renderListener);
            }
        }
    }

    private BoatSkins.Skin skin() {
        return switch ((String) this.getSetting("Skin", "Sleigh")) {
            case "Jetski" ->
                    BoatSkins.Skin.JETSKI;
            case "Pirate Ship" ->
                    BoatSkins.Skin.PIRATE;
            case "Hoverboard" ->
                    BoatSkins.Skin.HOVERBOARD;
            case "Skateboard" ->
                    BoatSkins.Skin.SKATEBOARD;
            default -> BoatSkins.Skin.SLEIGH;
        };
    }

    private static boolean ready(BoatSkins.Skin skin) {
        return switch (skin) {
            case SLEIGH -> PropMesh.SLEIGH.ready();
            case JETSKI -> PropMesh.JETSKI.ready() & PropMesh.JETBAR.ready();
            case PIRATE ->
                    PropMesh.PIRATE.ready() & PropMesh.SHIPWHEEL.ready() & PropMesh.CLOTH.ready();
            case HOVERBOARD -> PropMesh.HOVERBOARD.ready();
            case SKATEBOARD -> PropMesh.SKATEBOARD.ready() & PropMesh.SKATEWHEEL.ready();
        };
    }

    private boolean covers(Entity entity) {
        return entity instanceof AbstractBoat abstractBoat && ready(this.skin())
                ? "All Boats".equals(this.getSetting("Apply To", "My Boat")) || abstractBoat == mine
                : false;
    }

    public static boolean hides(Object object) {
        BoatSkins boatSkins = INSTANCE;
        return boatSkins != null
                && boatSkins.isEnabled()
                && boatSkins.covers(PoseCapture.entityOf(object));
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null) {
            if (minecraft.player.getVehicle() instanceof AbstractBoat abstractBoat) {
                mine = abstractBoat;
            } else if (mine != null && (mine.isRemoved() || mine.level() != minecraft.level)) {
                mine = null;
            }

            if ((Boolean) this.getSetting("Trail", true)) {
                BoatSkins.Skin skin = this.skin();
                if (skin == BoatSkins.Skin.SLEIGH || skin == BoatSkins.Skin.JETSKI) {
                    for (Entity entity : minecraft.level.entitiesForRendering()) {
                        if (this.covers(entity)
                                && !(entity.distanceToSqr(minecraft.player) > 2304.0)) {
                            BoatSkins.Ride ride = (BoatSkins.Ride) RIDES.get((AbstractBoat) entity);
                            if (ride != null && !(Math.abs(ride.speed) < 1.5F)) {
                                double d = Math.toRadians(ride.yaw);
                                double e = -Math.sin(d);
                                double f = Math.cos(d);
                                RandomSource randomSource = minecraft.level.getRandom();
                                if (skin == BoatSkins.Skin.SLEIGH) {
                                    for (int b = -1; b <= 1; b += 2) {
                                        double h = entity.getX() + f * b * 0.48 - e * 1.0;
                                        double g = entity.getZ() - e * b * 0.48 - f * 1.0;
                                        minecraft.level.addParticle(
                                                ParticleTypes.SNOWFLAKE,
                                                h,
                                                ride.y + 0.08,
                                                g,
                                                -e * 0.03 + randomSource.nextGaussian() * 0.012,
                                                0.03 + randomSource.nextDouble() * 0.03,
                                                -f * 0.03 + randomSource.nextGaussian() * 0.012);
                                    }
                                } else if (ride.wet > 0.5F) {
                                    int i = 2 + (int) Math.min(6.0F, Math.abs(ride.speed));

                                    for (int j = 0; j < i; j++) {
                                        minecraft.level.addParticle(
                                                ParticleTypes.SPLASH,
                                                entity.getX()
                                                        - e * 1.15
                                                        + randomSource.nextGaussian() * 0.1,
                                                ride.y + 0.28,
                                                entity.getZ()
                                                        - f * 1.15
                                                        + randomSource.nextGaussian() * 0.1,
                                                -e * 0.3 + randomSource.nextGaussian() * 0.05,
                                                0.25 + randomSource.nextDouble() * 0.2,
                                                -f * 0.3 + randomSource.nextGaussian() * 0.05);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            mine = null;
        }
    }

    private static float partial() {
        return Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
    }

    private BoatSkins.Ride ride(AbstractBoat abstractBoat) {
        BoatSkins.Ride ride =
                RIDES.computeIfAbsent(abstractBoat, abstractBoat1 -> new BoatSkins.Ride());
        int i = PoseCapture.frameId();
        if (ride.frame == i) {
            return ride;
        }

        ride.frame = i;
        BoatSkins.Skin skin = this.skin();
        long l = System.nanoTime();
        boolean bl = ride.nanos == 0L || l - ride.nanos > 1000000000L;
        float f = bl ? 0.016F : Math.min(0.05F, (float) (l - ride.nanos) / 1.0E9F);
        float g = partial();
        ride.nanos = l;
        ride.time = (ride.time + f) % 3600.0F;
        ride.yaw = abstractBoat.getYRot(g);
        double d = Math.toRadians(ride.yaw);
        double e = Math.sin(d);
        double h = Math.cos(d);
        double j = abstractBoat.getX() - abstractBoat.xOld;
        double k = abstractBoat.getZ() - abstractBoat.zOld;
        float m = (float) ((-e * j + h * k) * 20.0);
        float n = Mth.wrapDegrees(abstractBoat.getYRot() - abstractBoat.yRotO);
        float o = bl ? 1.0F : 1.0F - (float) Math.exp(-f * 9.0F);
        float p = bl ? 0.0F : (m - ride.speed) * 9.0F;
        ride.speed = ride.speed + (m - ride.speed) * o;
        ride.steer = ride.steer + (n - ride.steer) * o;
        float q = !abstractBoat.isInWater() && !abstractBoat.isUnderWater() ? 0.0F : 1.0F;
        ride.wet =
                ride.wet < 0.0F
                        ? q
                        : ride.wet + (q - ride.wet) * (1.0F - (float) Math.exp(-f * 6.0F));
        float r = Math.max(0.0F, Math.min(2.0F, (Float) this.getSetting("Lean", 1.0F)));
        float s =
                Nums.clamp(
                        ride.steer
                                * skin.bank
                                * Math.min(1.4F, 0.35F + Math.abs(ride.speed) * 0.16F)
                                * 4.2F
                                * r,
                        -skin.maxBank,
                        skin.maxBank);
        float t =
                skin == BoatSkins.Skin.PIRATE
                        ? 1.2F
                        : (skin == BoatSkins.Skin.SLEIGH ? 1.5F : 4.5F);
        float u =
                Nums.clamp(p * t * 0.12F, -t * 1.6F, t * 1.6F) * r
                        + (skin == BoatSkins.Skin.JETSKI
                                ? Nums.clamp(ride.speed * 0.55F, 0.0F, 5.0F) * ride.wet
                                : 0.0F);

        for (int v = 0; v < 4; v++) {
            float w = f / 4.0F;
            ride.leanV = ride.leanV + ((s - ride.lean) * 70.0F - ride.leanV * 11.0F) * w;
            ride.lean = ride.lean + ride.leanV * w;
            ride.pitchV = ride.pitchV + ((u - ride.pitch) * 60.0F - ride.pitchV * 10.0F) * w;
            ride.pitch = ride.pitch + ride.pitchV * w;
        }

        ride.wind =
                ride.wind
                        + (Nums.clamp(0.3F + Math.abs(ride.speed) * 0.085F, 0.0F, 1.0F) - ride.wind)
                                * (1.0F - (float) Math.exp(-f * 2.0F));
        ride.wheel = (ride.wheel + ride.speed * f / 0.056F) % (float) (Math.PI * 2);
        boolean bl1 = abstractBoat.getPaddleState(0) && abstractBoat.getPaddleState(1);
        ride.push = !bl1 && !(ride.push > 0.02F) ? 0.0F : ride.push + f / 1.05F;
        if (ride.push >= 1.0F) {
            ride.push = bl1 ? ride.push - 1.0F : 0.0F;
        }

        float bg = 0.0F;
        float x = 0.0F;
        float y = 0.0F;
        if (skin == BoatSkins.Skin.HOVERBOARD) {
            bg = 0.035F * (float) Math.sin(ride.time * 2.1F);
        } else if (ride.wet > 0.01F) {
            float z = ride.wet * (skin == BoatSkins.Skin.PIRATE ? 1.0F : 0.55F);
            x = 2.2F * z * (float) Math.sin(ride.time * 1.25F);
            y = 1.6F * z * (float) Math.sin(ride.time * 0.93F + 0.8F);
            bg = 0.022F * z * (float) Math.sin(ride.time * 1.6F);
        }

        float bh = 1.0F - ride.wet;
        float ba =
                skin == BoatSkins.Skin.PIRATE
                        ? 1.3F
                        : (skin == BoatSkins.Skin.SLEIGH
                                ? 1.05F
                                : (skin == BoatSkins.Skin.JETSKI ? 0.95F : 0.44F));
        float bb =
                skin == BoatSkins.Skin.PIRATE
                        ? 0.1F
                        : (skin == BoatSkins.Skin.SKATEBOARD ? 0.22F : 0.42F);
        float bc = ride.lean;
        float bd = ride.pitch;
        if (skin != BoatSkins.Skin.HOVERBOARD) {
            bc *= 1.0F - 0.75F * bh;
            bd *= 1.0F - 0.85F * bh;
        }

        float be =
                skin == BoatSkins.Skin.HOVERBOARD
                        ? 0.0F
                        : bh
                                * (0.025F
                                        + Math.abs((float) Math.sin(Math.toRadians(bd))) * ba
                                        + Math.abs((float) Math.sin(Math.toRadians(bc))) * bb);
        float bf = abstractBoat.getHurtTime() - g;
        if (bf > 0.0F) {
            x +=
                    Mth.sin(bf)
                            * bf
                            * Math.max(abstractBoat.getDamage() - g, 0.0F)
                            / 10.0F
                            * abstractBoat.getHurtDir();
        }

        ride.x = Mth.lerp(g, abstractBoat.xOld, abstractBoat.getX());
        ride.y =
                Mth.lerp(g, abstractBoat.yOld, abstractBoat.getY())
                        + Mth.lerp(ride.wet, skin.ground, skin.water)
                        + bg
                        + be;
        ride.z = Mth.lerp(g, abstractBoat.zOld, abstractBoat.getZ());
        ride.rot
                .identity()
                .rotateY((float) (-d))
                .rotateX((float) Math.toRadians(-bd - y))
                .rotateZ((float) Math.toRadians(bc + x));
        ride.tilt.set(ride.rot).rotateY(0.0F);
        ride.tilt.identity().rotateY((float) d);
        ride.tilt.set(new Matrix3f(ride.rot).mul(ride.tilt));
        return ride;
    }

    private static BoatSkins.Rider riderOf(Entity entity) {
        BoatSkins boatSkins = INSTANCE;
        if (boatSkins == null
                || !(boatSkins.isEnabled() && entity instanceof Player player)
                || !(player.getVehicle() instanceof AbstractBoat abstractBoat
                        && boatSkins.covers(abstractBoat))) {
            return null;
        } else {
            if (!(Boolean) boatSkins.getSetting("Rider Pose", true)) {
                return null;
            }

            BoatSkins.Rider rider = RIDERS.computeIfAbsent(player, object -> new BoatSkins.Rider());
            if (rider.frame == PoseCapture.frameId() && rider.ride != null) {
                return rider;
            }

            rider.frame = PoseCapture.frameId();
            BoatSkins.Skin skin = boatSkins.skin();
            BoatSkins.Ride ride = boatSkins.ride(abstractBoat);
            rider.ride = ride;
            rider.skin = skin;
            rider.attack = player.getSwingAnimation(partial());
            float[] f = rider.limbs;
            double d = abstractBoat.getPassengers().indexOf(player) > 0 ? 0.62 : 0.0;
            rider.turn = 0.0F;
            rider.bow = 0.0F;
            float g = Nums.clamp(ride.steer * 7.0F, -28.0F, 28.0F);
            float h = ride.time;
            switch (skin) {
                case SLEIGH:
                    seat(rider, 0.0, 0.6, -0.42 + d);
                    foot(rider, 0, -0.17, 0.33, 0.24 + d);
                    foot(rider, 1, 0.17, 0.33, 0.24 + d);
                    angles(f, 0, -0.62F + 0.03F * (float) Math.sin(h * 1.7F), -0.16F, 0.0F);
                    angles(f, 3, -0.62F + 0.03F * (float) Math.sin(h * 1.7F + 1.0F), 0.16F, 0.0F);
                    break;
                case JETSKI:
                    rider.bow = 0.24F + 0.1F * Nums.clamp(ride.speed * 0.12F, 0.0F, 1.0F);
                    seat(rider, 0.0, 0.735, -0.24 - d * 0.7);
                    foot(rider, 0, -0.36, 0.46, 0.2 - d * 0.7);
                    foot(rider, 1, 0.36, 0.46, 0.2 - d * 0.7);
                    double s = Math.toRadians(-g);

                    for (int t = 0; t < 2; t++) {
                        double v = t == 0 ? -0.29 : 0.29;
                        double w = -0.06;
                        if (d > 0.0) {
                            angles(f, t * 3, -0.9F, t == 0 ? 0.3F : -0.3F, 0.0F);
                        } else {
                            hand(
                                    rider,
                                    t,
                                    v * Math.cos(s) + w * Math.sin(s),
                                    0.865,
                                    0.34 - v * Math.sin(s) + w * Math.cos(s));
                        }
                    }
                    break;
                case PIRATE:
                    stand(rider, 0.0, 0.342, -0.56 - d * 0.8);
                    angles(f, 6, 0.0F, 0.0F, 0.05F + 0.01F * (float) Math.sin(h));
                    angles(f, 9, 0.0F, 0.0F, -0.05F - 0.01F * (float) Math.sin(h));
                    double r = Math.toRadians(ride.steer * 14.0);

                    for (int i = 0; i < 2; i++) {
                        if (d > 0.0) {
                            angles(f, i * 3, 0.0F, 0.0F, i == 0 ? 0.08F : -0.08F);
                        } else {
                            double u = (i == 0 ? 2.791592653589793 : 0.35) + Math.sin(r) * 0.5;
                            hand(rider, i, Math.cos(u) * 0.2, 1.1 + Math.sin(u) * 0.2, -0.16);
                        }
                    }
                    break;
                default:
                    boolean bl = skin == BoatSkins.Skin.HOVERBOARD;
                    rider.turn = 78.0F;
                    double e = bl ? 0.045 : 0.034;
                    double j = 0.27;
                    float k = Math.min(0.1F, Math.abs(ride.lean) * 0.0035F);
                    stand(rider, bl ? 0.02 : 0.0, e - 0.055 - k * 0.2, -d * 0.9);
                    float l = (float) Math.asin(j / 0.703) - 0.16F + k;
                    angles(f, 6, 0.0F, 0.0F, l);
                    angles(f, 9, 0.0F, 0.0F, -l);
                    float m = 0.05F * (float) Math.sin(h * 1.9F);
                    float n = Nums.clamp(ride.lean * 0.018F, -0.35F, 0.35F);
                    angles(f, 0, -0.16F - n * 0.8F, 0.0F, 0.78F + m + Math.abs(n) * 0.5F);
                    angles(f, 3, -0.16F - n * 0.8F, 0.0F, -0.7F + m - Math.abs(n) * 0.5F);
                    if (!bl && ride.push > 0.0F && ride.wet < 0.5F) {
                        float o = ride.push;
                        float p = bell(o, 0.04F, 0.72F);
                        float q = smooth(0.12F, 0.58F, o);
                        f[9] = -0.42F * p;
                        f[11] = Mth.lerp(p, f[11], Mth.lerp(q, 0.1F, -0.72F));
                        f[2] += 0.25F * p;
                        f[5] += 0.3F * p;
                        f[0] -= 0.35F * p * (q - 0.3F);
                        f[3] += 0.45F * p * (q - 0.3F);
                    }
            }

            return rider;
        }
    }

    private static float smooth(float f, float g, float h) {
        float i = Nums.clamp((h - f) / (g - f), 0.0F, 1.0F);
        return i * i * (3.0F - 2.0F * i);
    }

    private static float bell(float f, float g, float h) {
        return smooth(g, g + (h - g) * 0.3F, f) * (1.0F - smooth(h - (h - g) * 0.4F, h, f));
    }

    private static void angles(float[] f, int i, float g, float h, float j) {
        f[i] = g;
        f[i + 1] = h;
        f[i + 2] = j;
    }

    private static void seat(BoatSkins.Rider rider, double d, double e, double f) {
        rider.ox = d;
        rider.oy = e - 0.703125;
        rider.oz = f;
    }

    private static void stand(BoatSkins.Rider rider, double d, double e, double f) {
        rider.ox = d;
        rider.oy = e;
        rider.oz = f;
    }

    private static void foot(BoatSkins.Rider rider, int i, double d, double e, double f) {
        aim(rider, 6 + i * 3, i == 0 ? -1.9 : 1.9, 12.0, 0.0, d, e, f);
    }

    private static void hand(BoatSkins.Rider rider, int i, double d, double e, double f) {
        double g = Math.cos(rider.bow);
        double h = Math.sin(rider.bow);
        aim(rider, i * 3, i == 0 ? -5.0 : 5.0, 12.0 - 10.0 * g, -10.0 * h, d, e, f);
    }

    private static void aim(
            BoatSkins.Rider rider,
            int i,
            double d,
            double e,
            double f,
            double g,
            double h,
            double j) {
        double k = (g - rider.ox) / 0.05859375 - d;
        double l = 24.0 - (h - rider.oy) / 0.05859375 - e;
        double m = -(j - rider.oz) / 0.05859375 - f;
        double n = Math.max(1.0E-4, Math.sqrt(k * k + l * l + m * m));
        k /= n;
        l /= n;
        m /= n;
        rider.limbs[i] = (float) (-Math.acos(Nums.clamp(l, -1.0, 1.0)));
        rider.limbs[i + 1] = (float) Math.atan2(-k, -m);
        rider.limbs[i + 2] = 0.0F;
    }

    private static void place(BoatSkins.Rider rider, double[] d) {
        V.set((float) rider.ox, (float) rider.oy, (float) rider.oz).mul(rider.ride.rot);
        d[0] = rider.ride.x + V.x;
        d[1] = rider.ride.y + V.y;
        d[2] = rider.ride.z + V.z;
    }

    public static double[] riderFrame(Player player) {
        BoatSkins.Rider rider = riderOf(player);
        if (rider == null) {
            return null;
        }

        place(rider, AT);
        return new double[] {
            AT[0], AT[1], AT[2], rider.ride.yaw + rider.turn, rider.skin.stands ? 1.0 : 0.0
        };
    }

    public static float[] limbs(Player player) {
        BoatSkins.Rider rider = riderOf(player);
        return rider == null ? null : rider.limbs;
    }

    public static void onExtract(Object object, AvatarRenderState avatarRenderState) {
        if (INSTANCE != null && INSTANCE.isEnabled()) {
            if (object instanceof Player player) {
                BoatSkins.Rider rider = riderOf(player);
                if (rider == null) {
                    RIDERS.remove(avatarRenderState);
                } else {
                    RIDERS.put(avatarRenderState, rider);
                    place(rider, AT);
                    avatarRenderState.x = AT[0];
                    avatarRenderState.y = AT[1];
                    avatarRenderState.z = AT[2];
                    float f = avatarRenderState.bodyRot + avatarRenderState.yRot;
                    avatarRenderState.bodyRot = rider.ride.yaw + rider.turn;
                    avatarRenderState.yRot =
                            Nums.clamp(
                                    Mth.wrapDegrees(f - avatarRenderState.bodyRot), -88.0F, 88.0F);
                }
            }
        }
    }

    public static void tilt(AvatarRenderState avatarRenderState, PoseStack poseStack) {
        if (INSTANCE != null && INSTANCE.isEnabled()) {
            BoatSkins.Rider rider = (BoatSkins.Rider) RIDERS.get(avatarRenderState);
            if (rider != null && rider.ride != null) {
                poseStack.rotate(Q.setFromNormalized(rider.ride.tilt));
            }
        }
    }

    public static void pose(HumanoidModel humanoidModel, HumanoidRenderState humanoidRenderState) {
        if (INSTANCE != null && INSTANCE.isEnabled()) {
            BoatSkins.Rider rider = (BoatSkins.Rider) RIDERS.get(humanoidRenderState);
            if (rider != null && rider.ride != null) {
                float[] f = rider.limbs;
                float g = (float) Math.cos(rider.bow);
                float h = (float) Math.sin(rider.bow);
                humanoidModel.body.xRot = rider.bow;
                humanoidModel.body.y = 12.0F - 12.0F * g;
                humanoidModel.body.z = -12.0F * h;
                humanoidModel.head.y = humanoidModel.body.y;
                humanoidModel.head.z = humanoidModel.body.z;
                boolean bl = humanoidRenderState.mainArm == HumanoidArm.RIGHT;
                float i = (float) Math.sin(Nums.clamp(rider.attack, 0.0F, 1.0F) * Math.PI);

                for (int j = 0; j < 2; j++) {
                    ModelPart modelPart = j == 0 ? humanoidModel.rightArm : humanoidModel.leftArm;
                    ModelPart modelPart1 = j == 0 ? humanoidModel.rightLeg : humanoidModel.leftLeg;
                    float k = j == 0 == bl ? 1.0F - i : 1.0F;
                    if (humanoidRenderState.isUsingItem) {
                        k = 0.0F;
                    }

                    modelPart.y = 12.0F - 10.0F * g;
                    modelPart.z = -10.0F * h;
                    modelPart.xRot = Mth.lerp(k, modelPart.xRot, f[j * 3]);
                    modelPart.yRot = Mth.lerp(k, modelPart.yRot, f[j * 3 + 1]);
                    modelPart.zRot = Mth.lerp(k, modelPart.zRot, f[j * 3 + 2]);
                    modelPart1.xRot = f[6 + j * 3];
                    modelPart1.yRot = f[7 + j * 3];
                    modelPart1.zRot = f[8 + j * 3];
                }
            }
        }
    }

    private static float[] matrix(
            BoatSkins.Ride ride, Vec3 vec3, double d, double e, double f, Matrix3f matrix3f) {
        V.set((float) d, (float) e, (float) f).mul(ride.rot);
        Matrix3f matrix3f1 = matrix3f == null ? ride.rot : T.set(ride.rot).mul(matrix3f);
        return new float[] {
            matrix3f1.m00,
            matrix3f1.m01,
            matrix3f1.m02,
            0.0F,
            matrix3f1.m10,
            matrix3f1.m11,
            matrix3f1.m12,
            0.0F,
            matrix3f1.m20,
            matrix3f1.m21,
            matrix3f1.m22,
            0.0F,
            (float) (ride.x - vec3.x + V.x),
            (float) (ride.y - vec3.y + V.y),
            (float) (ride.z - vec3.z + V.z),
            1.0F
        };
    }

    private void onWorldRender(PoseStack poseStack, float f) {
        if (this.isEnabled()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.level != null && minecraft.player != null) {
                Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                BoatSkins.Skin skin = this.skin();
                boolean bl = false;

                for (Entity entity : minecraft.level.entitiesForRendering()) {
                    if (this.covers(entity)
                            && !entity.isInvisible()
                            && !(entity.distanceToSqr(vec3) > 16384.0)) {
                        if (!bl) {
                            this.look.tintA =
                                    CosmeticRender.rgb(
                                            ThemeColors.flashRgb(
                                                    this.getSetting("Main Color", "#BE181E"),
                                                    12458014));
                            this.look.tintB =
                                    CosmeticRender.rgb(
                                            ThemeColors.flashRgb(
                                                    this.getSetting("Accent Color", "#ECECF0"),
                                                    15527152));
                            this.look.glow =
                                    CosmeticRender.rgb(
                                            ThemeColors.flashRgb(
                                                    this.getSetting("Glow Color", "#5AC8FF"), 5949695));
                            this.look.glowAmt =
                                    Math.max(
                                            0.0F,
                                            Math.min(2.0F, (Float) this.getSetting("Glow", 1.0F)));
                            this.look.fullbright = (Boolean) this.getSetting("Fullbright", false);
                            bl = true;
                        }

                        BoatSkins.Ride ride = this.ride((AbstractBoat) entity);
                        this.look.light = PropMesh.light(ride.x, ride.y + 0.7, ride.z);
                        this.draw(skin, ride, vec3);
                    }
                }
            }
        }
    }

    private void draw(BoatSkins.Skin skin, BoatSkins.Ride ride, Vec3 vec3) {
        boolean bl = (Boolean) this.getSetting("Lights", true);
        float f = (float) Math.toRadians(Nums.clamp(ride.steer * 7.0F, -28.0F, 28.0F));
        switch (skin) {
            case SLEIGH:
                PropMesh.SLEIGH.draw(matrix(ride, vec3, 0.0, 0.0, 0.0, null), this.look);
                if (bl) {
                    lamp(ride, 0, 0.0, 0.88, 1.15, 1.0F, 0.7F, 0.34F, 0.55F);
                }
                break;
            case JETSKI:
                PropMesh.JETSKI.draw(matrix(ride, vec3, 0.0, 0.0, 0.0, null), this.look);
                PropMesh.JETBAR.draw(
                        matrix(
                                ride,
                                vec3,
                                0.0,
                                0.8,
                                0.34,
                                new Matrix3f().rotateX(-0.35F).rotateY(-f).rotateX(0.35F)),
                        this.look);
                if (bl) {
                    lamp(
                            ride,
                            0,
                            0.0,
                            0.75,
                            1.1,
                            this.look.glow[0],
                            this.look.glow[1],
                            this.look.glow[2],
                            0.35F * this.look.glowAmt);
                }
                break;
            case PIRATE:
                PropMesh.PIRATE.draw(matrix(ride, vec3, 0.0, 0.0, 0.0, null), this.look);
                PropMesh.SHIPWHEEL.draw(
                        matrix(
                                ride,
                                vec3,
                                0.0,
                                1.1,
                                -0.1,
                                new Matrix3f().rotateZ((float) Math.toRadians(ride.steer * 14.0F))),
                        this.look);
                PropMesh.CLOTH.cloth(
                        matrix(ride, vec3, 0.0, 3.4, 0.525, null),
                        this.look,
                        "sail",
                        false,
                        0.62F,
                        0.82F,
                        1.14F,
                        ride.time,
                        ride.wind);
                PropMesh.CLOTH.cloth(
                        matrix(ride, vec3, 0.0, 4.08, 0.4, null),
                        this.look,
                        "flag",
                        true,
                        0.62F,
                        0.62F,
                        0.36F,
                        ride.time,
                        ride.wind);
                if (bl) {
                    lamp(ride, 0, 0.0, 1.05, -1.6, 1.0F, 0.7F, 0.34F, 0.8F);
                }
                break;
            case HOVERBOARD:
                PropMesh.HOVERBOARD.draw(matrix(ride, vec3, 0.0, 0.0, 0.0, null), this.look);
                if (bl) {
                    lamp(
                            ride,
                            0,
                            0.0,
                            -0.16,
                            0.0,
                            this.look.glow[0],
                            this.look.glow[1],
                            this.look.glow[2],
                            0.8F * this.look.glowAmt);
                }
                break;
            case SKATEBOARD:
                PropMesh.SKATEBOARD.draw(matrix(ride, vec3, 0.0, 0.0, 0.0, null), this.look);
                Matrix3f matrix3f = new Matrix3f().rotateX(ride.wheel);

                for (int i = 0; i < 4; i++) {
                    PropMesh.SKATEWHEEL.draw(
                            matrix(
                                    ride,
                                    vec3,
                                    (i & 1) == 0 ? -0.18 : 0.18,
                                    -0.072,
                                    i < 2 ? -0.42 : 0.42,
                                    matrix3f),
                            this.look);
                }
        }
    }

    private static void lamp(
            BoatSkins.Ride ride,
            int i,
            double d,
            double e,
            double f,
            float g,
            float h,
            float j,
            float k) {
        V.set((float) d, (float) e, (float) f).mul(ride.rot);
        LightBus.hold(
                System.identityHashCode(ride) * 4L + i,
                ride.x + V.x,
                ride.y + V.y,
                ride.z + V.z,
                g,
                h,
                j,
                k);
    }

    @Override
    public void warmup(ShaderWarmup.Plan plan) {
        ready(this.skin());
    }

    private static final class Ride {
        int frame = -1;
        long nanos;
        double x;
        double y;
        double z;
        float yaw;
        float steer;
        float speed;
        float lean;
        float leanV;
        float pitch;
        float pitchV;
        float wet = -1.0F;
        float wheel;
        float push;
        float wind;
        float time;
        final Matrix3f rot = new Matrix3f();
        final Matrix3f tilt = new Matrix3f();
    }

    private static final class Rider {
        BoatSkins.Ride ride;
        BoatSkins.Skin skin;
        double ox;
        double oy;
        double oz;
        float turn;
        int frame;
        float attack;
        final float[] limbs = new float[12];
        float bow;
    }

    private enum Skin {
        SLEIGH(0.0F, 0.2F, false, 0.1F, 4.0F),
        JETSKI(0.0F, 0.04F, false, 1.05F, 20.0F),
        PIRATE(0.0F, 0.08F, true, -0.3F, 6.0F),
        HOVERBOARD(0.34F, 0.72F, true, 1.25F, 24.0F),
        SKATEBOARD(0.129F, 0.52F, true, 0.8F, 14.0F);

        final float ground;
        final float water;
        final float bank;
        final float maxBank;
        final boolean stands;

        Skin(float f, float g, boolean bl, float h, float j) {
            this.ground = f;
            this.water = g;
            this.stands = bl;
            this.bank = h;
            this.maxBank = j;
        }

        private static BoatSkins.Skin[] $values() {
            return new BoatSkins.Skin[] {SLEIGH, JETSKI, PIRATE, HOVERBOARD, SKATEBOARD};
        }

    }
}
