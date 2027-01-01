package dev.clarity.modules.movement;

import java.nio.charset.StandardCharsets;
import dev.clarity.PerMovementEvents;
import dev.clarity.modules.ModuleBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class Parkour extends ModuleBase {
    public static Parkour INSTANCE;
    private int cooldown = 0;
    private int sprintHold = 0;

    public Parkour() {
        super("Parkour", "Movement");
        INSTANCE = this;
        PerMovementEvents.register(this::onMovementInput);
    }

    private double edgeDistance() {
        return clamp((Double) this.getSetting("Edge Distance", 0.0), 0.0, 1.0);
    }

    private double minDrop() {
        return clamp((Double) this.getSetting("Min Drop", 1.1), 0.6, 6.0);
    }

    private double minSpeed() {
        return clamp((Double) this.getSetting("Min Speed", 0.05), 0.0, 0.5);
    }

    private int cooldownTicks() {
        return (int) Math.round(clamp((Double) this.getSetting("Cooldown", 3.0), 0.0, 20.0));
    }

    private boolean onlyForward() {
        return (Boolean) this.getSetting("Only Forward", true);
    }

    private boolean onlySprinting() {
        return (Boolean) this.getSetting("Only Sprinting", false);
    }

    private boolean notSneaking() {
        return (Boolean) this.getSetting("Not While Sneaking", true);
    }

    private boolean sprintJump() {
        return (Boolean) this.getSetting("Sprint Jump", false);
    }

    private boolean ignoreSmallGaps() {
        return (Boolean) this.getSetting("Skip Tiny Gaps", false);
    }

    @Override
    public void onDisable() {
        this.cooldown = 0;
        this.sprintHold = 0;
    }

    private void onMovementInput(MoveFix.EventMovementInput eventMovementInput) {
        if (this.isEnabled()) {
            if (this.cooldown > 0) {
                this.cooldown--;
            }

            Minecraft minecraft = Minecraft.getInstance();
            LocalPlayer localPlayer = minecraft.player;
            ClientLevel clientLevel = minecraft.level;
            if (localPlayer != null && clientLevel != null && minecraft.gui.screen() == null) {
                if (this.sprintHold > 0) {
                    this.sprintHold--;
                    eventMovementInput.sprint = true;
                }

                if (!eventMovementInput.jump) {
                    if (localPlayer.onGround()) {
                        if (!localPlayer.isInWater()
                                && !localPlayer.isInLava()
                                && !localPlayer.onClimbable()
                                && !localPlayer.isPassenger()
                                && !localPlayer.getAbilities().flying
                                && !localPlayer.isFallFlying()) {
                            if (!this.notSneaking() || !eventMovementInput.sneak) {
                                if (!this.onlyForward() || eventMovementInput.forward) {
                                    if (!this.onlySprinting()
                                            || localPlayer.isSprinting()
                                            || eventMovementInput.sprint) {
                                        if (this.cooldown <= 0) {
                                            double[] d =
                                                    predictMove(
                                                            localPlayer,
                                                            clientLevel,
                                                            eventMovementInput);
                                            if (d != null) {
                                                double e = d[2];
                                                if (!(e < this.minSpeed())) {
                                                    double f = e + this.edgeDistance() + 0.03;
                                                    AABB aABB = localPlayer.getBoundingBox();
                                                    AABB aABB1 = aABB.move(d[0] * f, 0.0, d[1] * f);
                                                    AABB aABB2 =
                                                            aABB.move(
                                                                    d[0] * f * 0.5,
                                                                    0.0,
                                                                    d[1] * f * 0.5);
                                                    double g = this.minDrop();
                                                    if (groundBelow(
                                                            clientLevel, localPlayer, aABB, g)) {
                                                        if (!groundBelow(
                                                                        clientLevel,
                                                                        localPlayer,
                                                                        aABB1,
                                                                        g)
                                                                || !groundBelow(
                                                                        clientLevel,
                                                                        localPlayer,
                                                                        aABB2,
                                                                        g)) {
                                                            if (!this.ignoreSmallGaps()
                                                                    || !landingRightThere(
                                                                            clientLevel,
                                                                            localPlayer,
                                                                            aABB1,
                                                                            d,
                                                                            g)) {
                                                                eventMovementInput.jump = true;
                                                                if (this.sprintJump()
                                                                        && eventMovementInput
                                                                                .forward) {
                                                                    eventMovementInput.sprint =
                                                                            true;
                                                                    this.sprintHold = 3;
                                                                }

                                                                this.cooldown =
                                                                        this.cooldownTicks();
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static double[] predictMove(
            LocalPlayer localPlayer, Level level, MoveFix.EventMovementInput eventMovementInput) {
        Vec3 vec3 = localPlayer.getDeltaMovement();
        double d = vec3.x;
        double e = vec3.z;
        float f = (eventMovementInput.forward ? 1 : 0) - (eventMovementInput.back ? 1 : 0);
        float g = (eventMovementInput.left ? 1 : 0) - (eventMovementInput.right ? 1 : 0);
        if (f != 0.0F || g != 0.0F) {
            double h = Math.sqrt(f * f + g * g);
            double i = f / h * 0.98;
            double j = g / h * 0.98;
            if (eventMovementInput.sneak) {
                i *= 0.3;
                j *= 0.3;
            }

            double k = Math.toRadians(localPlayer.getYRot());
            double l = Math.sin(k);
            double m = Math.cos(k);
            double n = j * m - i * l;
            double o = i * m + j * l;
            float p = 0.6F;

            try {
                p =
                        level.getBlockState(
                                        BlockPos.containing(
                                                localPlayer.getX(),
                                                localPlayer.getBoundingBox().minY - 0.5,
                                                localPlayer.getZ()))
                                .getBlock()
                                .getFriction();
            } catch (Throwable throwable) {
            }

            double q = localPlayer.getSpeed();
            if ((eventMovementInput.sprint || localPlayer.isSprinting())
                    && f > 0.0F
                    && !localPlayer.isSprinting()) {
                q *= 1.3;
            }

            double r = q * (0.21600002 / (p * p * p));
            d += n * r;
            e += o * r;
        }

        double s = Math.sqrt(d * d + e * e);
        return s < 1.0E-4 ? null : new double[] {d / s, e / s, s};
    }

    private static boolean groundBelow(Level level, LocalPlayer localPlayer, AABB aABB, double d) {
        AABB aABB1 =
                new AABB(
                        aABB.minX + 0.001,
                        aABB.minY - d,
                        aABB.minZ + 0.001,
                        aABB.maxX - 0.001,
                        aABB.minY - 0.001,
                        aABB.maxZ - 0.001);
        return !level.noBlockCollision(localPlayer, aABB1);
    }

    private static boolean landingRightThere(
            Level level, LocalPlayer localPlayer, AABB aABB, double[] d, double e) {
        AABB aABB1 = aABB.move(d[0] * 0.5, 0.0, d[1] * 0.5);
        AABB aABB2 =
                new AABB(
                        aABB1.minX,
                        aABB1.minY - 0.6,
                        aABB1.minZ,
                        aABB1.maxX,
                        aABB1.minY - 0.001,
                        aABB1.maxZ);
        return !level.noBlockCollision(localPlayer, aABB2);
    }

    private static double clamp(double d, double e, double f) {
        return d < e ? e : (d > f ? f : d);
    }
}
