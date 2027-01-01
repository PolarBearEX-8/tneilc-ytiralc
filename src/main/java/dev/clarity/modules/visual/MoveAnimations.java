package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.WeakHashMap;
import dev.clarity.modules.ModuleBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;

public class MoveAnimations extends ModuleBase {
    public static MoveAnimations INSTANCE;
    private static final Map<LivingEntity, MoveAnimations.Motion> motions = new WeakHashMap<>();
    private static final Map<AvatarRenderState, MoveAnimations.Motion> byState = new WeakHashMap<>();
    private static final MovePose TMP = new MovePose();
    private static final ModelPart[] PARTS = new ModelPart[6];

    public MoveAnimations() {
        super("Move Animations", "Visual");
        INSTANCE = this;
    }

    public static boolean active() {
        return INSTANCE != null && INSTANCE.isEnabled();
    }

    private static String mode() {
        return MovePose.style((String) INSTANCE.getSetting("Style", "Natural"));
    }

    public static void onExtract(Object object, AvatarRenderState avatarRenderState) {
        if (active() && object instanceof LivingEntity livingEntity) {
            Minecraft minecraft = Minecraft.getInstance();
            boolean bl = livingEntity == minecraft.player;
            if (bl || (Boolean) INSTANCE.getSetting("Others Too", false)) {
                MoveAnimations.Motion motion =
                        motions.computeIfAbsent(
                                livingEntity, livingEntity1 -> new MoveAnimations.Motion());
                long l = System.nanoTime();
                float f =
                        motion.last == 0L
                                ? 0.0F
                                : Math.min(0.1F, (float) (l - motion.last) / 1.0E9F);
                motion.last = l;
                float g = 1.0F - (float) Math.exp(-f * 9.0F);
                boolean bl1 = livingEntity.onClimbable() && !livingEntity.onGround();
                boolean bl2 = !livingEntity.onGround() && !bl1 && !livingEntity.isInWater();
                double d = avatarRenderState.x;
                double e = avatarRenderState.y;
                double h = avatarRenderState.z;
                float i = 0.0F;
                float j = 0.0F;
                float k = 0.0F;
                if (motion.seen && f > 1.0E-4F) {
                    i = (float) ((d - motion.px) / f);
                    j = (float) ((e - motion.py) / f);
                    k = (float) ((h - motion.pz) / f);
                    if (i * i + j * j + k * k > 400.0F) {
                        k = 0.0F;
                        j = 0.0F;
                        i = 0.0F;
                    }
                }

                motion.px = d;
                motion.py = e;
                motion.pz = h;
                float m = avatarRenderState.bodyRot;
                float n = 0.0F;
                if (motion.seen && f > 1.0E-4F) {
                    float o = m - motion.prevYaw;

                    while (o > 180.0F) {
                        o -= 360.0F;
                    }

                    while (o < -180.0F) {
                        o += 360.0F;
                    }

                    n = o / f;
                }

                motion.prevYaw = m;
                double ba = Math.toRadians(m);
                float p = (float) (-Math.sin(ba));
                float q = (float) Math.cos(ba);
                float r = -q;
                float s = p;
                float t = i * p + k * q;
                float u = i * r + k * s;
                float v = f > 1.0E-4F ? (t - motion.fwdSpeed) / f : 0.0F;
                motion.fwdSpeed = motion.fwdSpeed + (t - motion.fwdSpeed) * g;
                motion.air = motion.air + ((bl2 ? 1.0F : 0.0F) - motion.air) * g;
                motion.climb = motion.climb + ((bl1 ? 1.0F : 0.0F) - motion.climb) * g;
                motion.sprint =
                        motion.sprint
                                + ((livingEntity.isSprinting() ? 1.0F : 0.0F) - motion.sprint) * g;
                motion.fall = motion.fall + ((bl2 && j < -1.6F ? 1.0F : 0.0F) - motion.fall) * g;
                float w = 1.0F - (float) Math.exp(-f * 6.0F);
                motion.yawRate = motion.yawRate + (clamp(n, -720.0F, 720.0F) - motion.yawRate) * w;
                motion.lateral = motion.lateral + (clamp(u, -8.0F, 8.0F) - motion.lateral) * w;
                motion.accel = motion.accel + (clamp(v, -30.0F, 30.0F) - motion.accel) * w;
                if (bl2) {
                    motion.minVy = Math.min(motion.minVy, j);
                }

                if (motion.seen && motion.wasAir && !bl2 && !bl1) {
                    float x = clamp(-motion.minVy / 14.0F, 0.12F, 1.0F);
                    motion.dipVel += 9.0F * x;
                }

                if (!bl2) {
                    motion.minVy = 0.0F;
                }

                float bb = 17.0F;
                float y = 0.42F;
                float z = -bb * bb * motion.dip - 2.0F * y * bb * motion.dipVel;
                motion.dipVel += z * f;
                motion.dip = motion.dip + motion.dipVel * f;
                if (Math.abs(motion.dip) < 1.0E-4F && Math.abs(motion.dipVel) < 0.001F) {
                    motion.dip = 0.0F;
                    motion.dipVel = 0.0F;
                }

                motion.wasAir = bl2;
                motion.seen = true;
                byState.put(avatarRenderState, motion);
            }
        }
    }

    public static void apply(HumanoidModel humanoidModel, HumanoidRenderState humanoidRenderState) {
        if (active() && humanoidRenderState instanceof AvatarRenderState) {
            MoveAnimations.Motion motion = (MoveAnimations.Motion) byState.get(humanoidRenderState);
            if (motion != null) {
                if (!humanoidRenderState.isFallFlying
                        && !humanoidRenderState.isVisuallySwimming
                        && !humanoidRenderState.isPassenger
                        && !humanoidRenderState.isAutoSpinAttack
                        && !humanoidRenderState.hasPose(Pose.SLEEPING)
                        && !(humanoidRenderState.swimAmount > 0.05F)
                        && !(humanoidRenderState.deathTime > 0.0F)) {
                    MovePose.In in = motion.in;
                    in.pos = humanoidRenderState.walkAnimationPos;
                    in.spd = Math.min(1.0F, humanoidRenderState.walkAnimationSpeed);
                    in.age = humanoidRenderState.ageInTicks;
                    in.crouching = humanoidRenderState.isCrouching;
                    in.armsFree =
                            humanoidRenderState.swingAnimation <= 0.0F
                                    && !humanoidRenderState.isUsingItem;
                    in.air = motion.air;
                    in.climb = motion.climb;
                    in.sprint = motion.sprint;
                    in.fall = motion.fall;
                    in.yawRate = motion.yawRate;
                    in.lateral = motion.lateral;
                    in.accel = motion.accel;
                    in.dip = Math.max(0.0F, motion.dip);
                    in.turnLean = (Boolean) INSTANCE.getSetting("Turn Lean", true);
                    in.settle = (Boolean) INSTANCE.getSetting("Landing Settle", true);
                    in.bounce = (Boolean) INSTANCE.getSetting("Step Bounce", true);
                    MovePose movePose = read(humanoidModel);
                    movePose.apply(
                            mode(),
                            in,
                            clamp((Float) INSTANCE.getSetting("Strength", 1.0F), 0.0F, 1.0F));
                    write(humanoidModel, movePose);
                }
            }
        }
    }

    private static MovePose read(HumanoidModel humanoidModel) {
        MovePose movePose = TMP;
        ModelPart[] modelParts = parts(humanoidModel);

        for (int i = 0; i < 6; i++) {
            ModelPart modelPart = modelParts[i];
            movePose.x[i] = modelPart.x;
            movePose.y[i] = modelPart.y;
            movePose.z[i] = modelPart.z;
            movePose.xr[i] = modelPart.xRot;
            movePose.yr[i] = modelPart.yRot;
            movePose.zr[i] = modelPart.zRot;
        }

        return movePose;
    }

    private static void write(HumanoidModel humanoidModel, MovePose movePose) {
        ModelPart[] modelParts = parts(humanoidModel);

        for (int i = 0; i < 6; i++) {
            ModelPart modelPart = modelParts[i];
            modelPart.x = movePose.x[i];
            modelPart.y = movePose.y[i];
            modelPart.z = movePose.z[i];
            modelPart.xRot = movePose.xr[i];
            modelPart.yRot = movePose.yr[i];
            modelPart.zRot = movePose.zr[i];
        }
    }

    private static ModelPart[] parts(HumanoidModel humanoidModel) {
        ModelPart[] modelParts = PARTS;
        modelParts[0] = humanoidModel.head;
        modelParts[1] = humanoidModel.body;
        modelParts[2] = humanoidModel.rightArm;
        modelParts[3] = humanoidModel.leftArm;
        modelParts[4] = humanoidModel.rightLeg;
        modelParts[5] = humanoidModel.leftLeg;
        return modelParts;
    }

    private static float clamp(float f, float g, float h) {
        return f < g ? g : (f > h ? h : f);
    }

    private static final class Motion {
        float air;
        float climb;
        float sprint;
        float fall;
        float yawRate;
        float lateral;
        float accel;
        float dip;
        float dipVel;
        float fwdSpeed;
        float minVy;
        double px;
        double py;
        double pz;
        float prevYaw;
        long last;
        boolean wasAir;
        boolean seen;
        final MovePose.In in = new MovePose.In();
    }
}
