package dev.clarity.modules.movement;

import java.nio.charset.StandardCharsets;
import java.util.List;
import dev.clarity.PerMovementEvents;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.bots.BotModule;
import dev.clarity.modules.combat.AntiKnockback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.happyghast.HappyGhast;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class HighJump extends ModuleBase {
    private static final double LIFT = 1.15;
    private static final double RANGE = 0.9;
    private static final double BONUS = 0.1;
    private static final int BONUS_TICKS = 2;
    private static final int LIFT_TICKS = 3;
    private static final double DRAG = 0.98;
    private static final int PATIENT = 24;
    private static final int CALM = 4;
    private final DoubleRise rise = new DoubleRise(this);
    private int wish;
    private int calm;
    private int nearAgo = 99;
    private int lastTick;
    private double carried;
    private boolean lifting;
    private boolean started;

    public HighJump() {
        super("High Jump", "Movement");
        PerMovementEvents.register(this::onMovementInput);
    }

    @Override
    public void onDisable() {
        this.lifting = false;
    }

    private void onMovementInput(MoveFix.EventMovementInput eventMovementInput) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer localPlayer = minecraft.player;
        if (this.isEnabled()
                && localPlayer != null
                && minecraft.level != null
                && !BotModule.fighting()
                && canJump(localPlayer)) {
            switch ((String) this.getSetting("Mode", "Normal")) {
                case "Boat Grim":
                    this.lift(minecraft, localPlayer, eventMovementInput);
                    break;
                case "Grim":
                    if (localPlayer.onGround()
                            && !PullBack.busy()
                            && this.ready(eventMovementInput)) {
                        this.rise.jumped(localPlayer);
                    }
                    break;
                default:
                    this.lifting = false;
                    if (eventMovementInput.jump && localPlayer.onGround()) {
                        jump(localPlayer, ((Float) this.getSetting("Height", 3.0F)).floatValue());
                    }
            }
        } else {
            this.lifting = false;
        }
    }

    private boolean ready(MoveFix.EventMovementInput eventMovementInput) {
        if (eventMovementInput.jump || eventMovementInput.originalJump) {
            this.wish = 24;
        }

        if (this.wish == 0) {
            return false;
        } else {
            this.wish--;
            eventMovementInput.jump = false;
            if (!AntiKnockback.yields()) {
                this.calm = 4;
                return false;
            } else if (this.calm > 0) {
                this.calm--;
                return false;
            } else {
                this.wish = 0;
                eventMovementInput.jump = true;
                return true;
            }
        }
    }

    private static void jump(LocalPlayer localPlayer, double d) {
        Vec3 vec3 = localPlayer.getDeltaMovement();
        localPlayer.setDeltaMovement(vec3.x, launch(d, localPlayer.getGravity()), vec3.z);
    }

    private static double launch(double d, double e) {
        double f = 0.0;
        double g = 12.0;

        for (int i = 0; i < 40; i++) {
            double h = (f + g) / 2.0;
            if (peak(h, e) < d) {
                f = h;
            } else {
                g = h;
            }
        }

        return g;
    }

    private static double peak(double d, double e) {
        double f = 0.0;

        for (int i = 0; i < 400 && d > 0.0; i++) {
            f += d;
            d = (d - e) * 0.98;
        }

        return f;
    }

    private void lift(
            Minecraft minecraft,
            LocalPlayer localPlayer,
            MoveFix.EventMovementInput eventMovementInput) {
        boolean bl = localPlayer.tickCount == this.lastTick + 1;
        this.lastTick = localPlayer.tickCount;
        this.nearAgo =
                nearLift(minecraft, localPlayer) ? 0 : (bl ? Math.min(this.nearAgo + 1, 99) : 99);
        Vec3 vec3 = localPlayer.getDeltaMovement();
        if (localPlayer.onGround()) {
            this.lifting = eventMovementInput.jump && this.nearAgo == 0;
            this.started = false;
        } else if (this.lifting) {
            if (!this.started) {
                this.started = true;
                this.carried = vec3.y;
                this.lifting = bl && vec3.y > 0.2;
                if (!this.lifting) {
                    return;
                }
            }

            double d = this.carried + (this.nearAgo <= 2 ? 0.1 : 0.0);
            if (this.nearAgo <= 3 && !(d < 0.0)) {
                localPlayer.setDeltaMovement(vec3.x, d + 1.15, vec3.z);
                double e =
                        Entity.collideBoundingBox(
                                        localPlayer,
                                        new Vec3(0.0, d, 0.0),
                                        localPlayer.getBoundingBox(),
                                        localPlayer.level(),
                                        List.of())
                                .y;
                this.carried = ((e < d ? 0.0 : d) - localPlayer.getGravity()) * 0.98;
            } else {
                this.lifting = false;
                localPlayer.setDeltaMovement(vec3.x, this.carried, vec3.z);
            }
        }
    }

    private static boolean nearLift(Minecraft minecraft, LocalPlayer localPlayer) {
        AABB aABB = localPlayer.getBoundingBox();
        return !minecraft
                .level
                .getEntities(
                        localPlayer,
                        aABB.inflate(0.9),
                        entity -> entity instanceof AbstractBoat || entity instanceof HappyGhast)
                .isEmpty();
    }

    private static boolean canJump(LocalPlayer localPlayer) {
        if (!localPlayer.isPassenger()
                && !localPlayer.isSpectator()
                && !localPlayer.getAbilities().flying
                && !localPlayer.isFallFlying()
                && !localPlayer.isInWater()
                && !localPlayer.isInLava()
                && !localPlayer.onClimbable()) {
            for (BlockPos blockPos : BlockPos.betweenClosed(localPlayer.getBoundingBox())) {
                BlockState blockState = localPlayer.level().getBlockState(blockPos);
                if (blockState.is(Blocks.COBWEB)
                        || blockState.is(Blocks.SWEET_BERRY_BUSH)
                        || blockState.is(Blocks.POWDER_SNOW)) {
                    return false;
                }
            }

            return true;
        } else {
            return false;
        }
    }
}
