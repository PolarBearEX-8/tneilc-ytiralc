package dev.clarity.modules.combat;

import net.minecraft.world.entity.Entity;
import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import dev.clarity.LocalPlayerRotationState;
import dev.clarity.PerMovementEvents;
import dev.clarity.WorldRenderEvent;
import dev.clarity.compat.Nums;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.movement.MoveFix;
import dev.clarity.modules.utility.Targets;
import dev.clarity.render.glow.GlowBoxes;
import dev.clarity.util.ClarityRenderUtils;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class TargetStrafe extends ModuleBase {
    private static TargetStrafe instance;
    private static final int FLIP_COOLDOWN_TICKS = 8;
    private static final int RING_SEGMENTS = 72;
    private int direction = 1;
    private int flipCooldown = 0;
    private boolean strafingThisTick = false;
    private volatile LivingEntity renderTarget = null;

    public TargetStrafe() {
        super("Target Strafe", "Combat");
        instance = this;
        PerMovementEvents.register(this::onMovement);
        WorldRenderEvent.register(this::onWorldRender);
    }

    public static TargetStrafe getInstance() {
        return instance;
    }

    public static boolean isStrafing() {
        return instance != null && instance.isEnabled() && instance.strafingThisTick;
    }

    @Override
    public void onEnable() {
        this.flipCooldown = 0;
        this.strafingThisTick = false;
        String string = (String) this.getSetting("Start Direction", "Left");
        this.direction = "Right".equals(string) ? -1 : 1;
    }

    @Override
    public void onDisable() {
        this.strafingThisTick = false;
        this.renderTarget = null;
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null) {
            if (this.flipCooldown > 0) {
                this.flipCooldown--;
            }

            this.renderTarget = this.findTarget(minecraft);
            if (this.strafingThisTick
                    && minecraft.player.horizontalCollision
                    && (Boolean) this.getSetting("Switch On Collision", true)) {
                this.flip();
            }
        } else {
            this.renderTarget = null;
        }
    }

    private void onMovement(MoveFix.EventMovementInput eventMovementInput) {
        this.strafingThisTick = false;
        if (this.isEnabled()) {
            Minecraft minecraft = Minecraft.getInstance();
            LocalPlayer localPlayer = minecraft.player;
            if (localPlayer != null && minecraft.level != null) {
                if (!localPlayer.getAbilities().flying
                        && !localPlayer.isFallFlying()
                        && !localPlayer.isPassenger()) {
                    if (this.activationHeld(eventMovementInput)) {
                        LivingEntity livingEntity = this.findTarget(minecraft);
                        this.renderTarget = livingEntity;
                        if (livingEntity != null) {
                            double d = (Double) this.getSetting("Distance", 2.5);
                            d = Math.max(0.1, d);
                            Vec3 vec3 = this.targetPosition(livingEntity);
                            double e = localPlayer.getX();
                            double f = localPlayer.getZ();
                            double g = e - vec3.x;
                            double h = f - vec3.z;
                            double i = Math.sqrt(g * g + h * h);
                            if (i < 1.0E-4) {
                                g = 1.0E-4;
                                h = 0.0;
                                i = 1.0E-4;
                            }

                            double j = g / i;
                            double k = h / i;
                            if ((Boolean) this.getSetting("Manual Direction", true)) {
                                int l = leftOrbitSign(j, k);
                                boolean bl = eventMovementInput.originalLeft;
                                boolean bl1 = eventMovementInput.originalRight;
                                if (bl && !bl1) {
                                    this.direction = l;
                                } else if (bl1 && !bl) {
                                    this.direction = -l;
                                }
                            }

                            Vec3 vec31 = carrotDirection(e, f, vec3, j, k, d, this.direction);
                            if ((Boolean) this.getSetting("Avoid Edges", true)
                                    && !isSafe(minecraft, localPlayer, vec31)) {
                                if (this.flipCooldown != 0) {
                                    return;
                                }

                                Vec3 vec32 = carrotDirection(e, f, vec3, j, k, d, -this.direction);
                                if (!isSafe(minecraft, localPlayer, vec32)) {
                                    return;
                                }

                                this.flip();
                                vec31 = vec32;
                            }

                            if (!(vec31.lengthSqr() < 1.0E-8)) {
                                float n = localPlayer.getYRot();
                                float o = MoveFix.yawOf(vec31.x, vec31.z);
                                float[] m = MoveFix.bestInputFor(n, o);
                                eventMovementInput.forwardAmount = m[0];
                                eventMovementInput.sidewaysAmount = m[1];
                                eventMovementInput.syncBooleansFromFloats();
                                if (!eventMovementInput.forward) {
                                    eventMovementInput.sprint = false;
                                    if (localPlayer.isSprinting()) {
                                        localPlayer.setSprinting(false);
                                    }
                                }

                                if ((Boolean) this.getSetting("Auto Jump", false)
                                        && localPlayer.onGround()) {
                                    eventMovementInput.jump = true;
                                }

                                this.strafingThisTick = true;
                            }
                        }
                    }
                }
            }
        }
    }

    private boolean activationHeld(MoveFix.EventMovementInput eventMovementInput) {
        String string = (String) this.getSetting("Activation", "Holding Forward");

        return switch (string) {
            case "Always" -> true;
            case "Holding Jump" ->
                    eventMovementInput.originalJump;
            default -> eventMovementInput.originalForward;
        };
    }

    private static Vec3 carrotDirection(
            double d, double e, Vec3 vec3, double f, double g, double h, int i) {
        double j = Nums.clamp(0.9 / h, 0.15, 1.2) * i;
        double k = Math.cos(j);
        double l = Math.sin(j);
        double m = f * k - g * l;
        double n = f * l + g * k;
        double o = vec3.x + m * h;
        double p = vec3.z + n * h;
        return new Vec3(o - d, 0.0, p - e);
    }

    private static int leftOrbitSign(double d, double e) {
        float f =
                LocalPlayerRotationState.silentActive
                        ? LocalPlayerRotationState.realYaw
                        : Minecraft.getInstance().player.getYRot();
        double g = Math.toRadians(f);
        double h = Math.cos(g);
        double i = Math.sin(g);
        double j = -e;
        double k = d;
        return j * h + k * i >= 0.0 ? 1 : -1;
    }

    private void flip() {
        if (this.flipCooldown <= 0) {
            this.direction = -this.direction;
            this.flipCooldown = 8;
        }
    }

    private static boolean isSafe(Minecraft minecraft, LocalPlayer localPlayer, Vec3 vec3) {
        double d = Math.sqrt(vec3.x * vec3.x + vec3.z * vec3.z);
        if (d < 1.0E-6) {
            return true;
        }

        double e = localPlayer.getX() + vec3.x / d * 0.8;
        double f = localPlayer.getZ() + vec3.z / d * 0.8;
        BlockPos blockPos = BlockPos.containing(e, localPlayer.getY() + 0.01, f);
        if (isHazard(minecraft.level.getBlockState(blockPos))
                || isHazard(minecraft.level.getBlockState(blockPos.below()))) {
            return false;
        }

        if (!localPlayer.onGround()) {
            return true;
        }

        for (int i = 1; i <= 3; i++) {
            BlockState blockState = minecraft.level.getBlockState(blockPos.below(i));
            if (blockState.isSolid() || !blockState.getFluidState().isEmpty()) {
                return true;
            }

            if (isHazard(blockState)) {
                return false;
            }
        }

        return false;
    }

    private static boolean isHazard(BlockState blockState) {
        return blockState.is(Blocks.LAVA)
                || blockState.is(Blocks.FIRE)
                || blockState.is(Blocks.SOUL_FIRE)
                || blockState.is(Blocks.MAGMA_BLOCK)
                || blockState.is(Blocks.CACTUS)
                || blockState.is(Blocks.SWEET_BERRY_BUSH)
                || blockState.is(Blocks.COBWEB);
    }

    private LivingEntity findTarget(Minecraft minecraft) {
        double d = (Double) this.getSetting("Range", 6.0);
        double e = d * d;
        LivingEntity livingEntity = KillAura.getTarget();
        if (KillAura.isActive() && valid(minecraft, livingEntity, e)) {
            return livingEntity;
        }

        if ((Boolean) this.getSetting("Only With Kill Aura", false)) {
            return null;
        }

        LivingEntity livingEntity1 = AimAssist.getCurrentTarget();
        if (valid(minecraft, livingEntity1, e)) {
            return livingEntity1;
        }

        ArrayList<Entity> arrayList = new ArrayList<>();
        Targets.collect(
                minecraft, d, livingEntity2 -> valid(minecraft, livingEntity2, e), arrayList);
        return arrayList.isEmpty() ? null : Targets.getTarget(arrayList, minecraft.player);
    }

    private static boolean valid(Minecraft minecraft, LivingEntity livingEntity, double d) {
        if (livingEntity == null || !livingEntity.isAlive() || livingEntity.isRemoved()) {
            return false;
        } else {
            return !Targets.isTargetAllowed(livingEntity, minecraft.player)
                    ? false
                    : minecraft.player.distanceToSqr(livingEntity) <= d;
        }
    }

    private Vec3 targetPosition(LivingEntity livingEntity) {
        if (!(Boolean) this.getSetting("Prediction", true)) {
            return livingEntity.position();
        }

        double d = livingEntity.getX() - livingEntity.xo;
        double e = livingEntity.getZ() - livingEntity.zo;
        double f = (Double) this.getSetting("Prediction Ticks", 2.0);
        return new Vec3(
                livingEntity.getX() + d * f, livingEntity.getY(), livingEntity.getZ() + e * f);
    }

    private void onWorldRender(PoseStack poseStack, float f) {
        if (this.isEnabled() && (Boolean) this.getSetting("Render", true)) {
            LivingEntity livingEntity = this.renderTarget;
            if (livingEntity != null && livingEntity.isAlive()) {
                double d = Math.max(0.1, (Double) this.getSetting("Distance", 2.5));
                double e = Mth.lerp(f, livingEntity.xo, livingEntity.getX());
                double g = Mth.lerp(f, livingEntity.yo, livingEntity.getY()) + 0.05;
                double h = Mth.lerp(f, livingEntity.zo, livingEntity.getZ());
                int i = ThemeColors.resolveRgb(this.getSetting("Render Color", "#3a7fcc"), 3833804, false);
                int j = this.strafingThisTick ? 200 : 110;
                int k = j << 24 | i & 16777215;
                if (!"Box".equals(this.getSetting("Render Style", "Shader"))) {
                    Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                    byte b = 72;
                    float s = (float) (Math.PI * d / b) + 0.01F;
                    float t = this.strafingThisTick ? 1.0F : 0.6F;
                    GlowBoxes.begin();

                    for (int u = 0; u < b; u++) {
                        double o = (Math.PI * 2) * (u + 0.5) / b;
                        float q = (float) (-Math.sin(o));
                        float v = (float) Math.cos(o);
                        GlowBoxes.obb(
                                (float) (e + Math.cos(o) * d - vec3.x),
                                (float) (g - vec3.y),
                                (float) (h + Math.sin(o) * d - vec3.z),
                                q,
                                0.0F,
                                v,
                                0.0F,
                                1.0F,
                                0.0F,
                                -v,
                                0.0F,
                                q,
                                s,
                                0.012F,
                                0.012F,
                                i & 16777215,
                                t,
                                true);
                    }

                    GlowBoxes.draw(new GlowBoxes.Style(10.0F, 1.2F, 0.6F, false));
                } else {
                    double l = 0.035;
                    ArrayList<AABB> arrayList = new ArrayList<>(72);

                    for (int m = 0; m < 72; m++) {
                        double n = (Math.PI * 2) * m / 72.0;
                        double p = e + Math.cos(n) * d;
                        double r = h + Math.sin(n) * d;
                        arrayList.add(new AABB(p - l, g, r - l, p + l, g + l, r + l));
                    }

                    ClarityRenderUtils.drawBoxes(poseStack, arrayList, k, 0, true, false);
                }
            }
        }
    }
}
