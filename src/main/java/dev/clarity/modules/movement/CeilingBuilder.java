package dev.clarity.modules.movement;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import dev.clarity.LocalPlayerRotationState;
import dev.clarity.compat.Swings;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.util.AccessorCompat;
import dev.clarity.util.InventoryHelper;
import dev.clarity.util.PlaceArbiter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.Plane;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

final class CeilingBuilder {
    private static final double REACH = 4.4;
    private static final double PAST_FACE = 0.04;
    private static final double HALF_WIDTH = 0.3;
    private static final double CLEARANCE = 0.03;
    private static final int PILLAR_LEAD = 4;
    private static final double LOST = 2.4;
    private static final double BRIDGE_LOST = 3.6;
    private static final int BRIDGE_STEPS = 6;
    private static final int LANDING_TICKS = 30;
    private static final double PILLAR_GAP = 0.9;
    private static final double AIR_PUSH = 0.022;
    private static final double SPRINT_JUMP = 0.2;
    private static final double JUMP = 0.42;
    private static final double STOPPING = 1.55;
    private static final double STEP = 0.1;
    private static final double GROUND_DRAG = 0.546;
    private static final double STILL = 0.003;
    private static final double SPRINT_PUSH = 0.0255;
    private static final double WALK_PUSH = 0.0196;
    private static final int MAX_HOLD = 3;
    private static final int AIM_PASSES = 4;
    private static final int SPRINT_WAIT = 20;
    private static final int LOW_STACK = 8;
    private static final int BURST = 8;
    private static final long BURST_WINDOW = 320L;
    private static final int LIMIT_CLICKS = 10;
    private static final long LIMIT_WINDOW = 300L;
    private static final long LIMIT_MARGIN = 80L;
    private static final long SWAP_ECHO = 1000L;
    private static final int[] KEY_TURNS = new int[] {180, 135, -135, 90, -90};
    private static final double STRAIGHT_JITTER = 30.0;
    private static final double EDGE = 0.08;
    private static final double[] SPOTS = new double[] {0.5, 0.25, 0.75, 0.1, 0.9};
    private final boolean bridging;
    private BlockPos floor;
    private Vec3 push = Vec3.ZERO;
    private boolean jump;
    private boolean braking;
    private int held;
    private double jitterHigh;
    private double jitterWide;
    private boolean holding;
    private boolean sliding;
    private boolean turned;
    private boolean covered;
    private int floorTick = -20;
    private BlockPos front;
    private BlockPos pillar;
    private BlockPos cover;
    private BlockPos aimedBlock;
    private Direction aimedFace;
    private int groundY = Integer.MIN_VALUE;
    private int savedSlot = -1;
    private long limitedAt;
    private long ghostAt;
    private final GhostLink link = new GhostLink();
    private boolean swapping;
    private int swappedSlot = -1;
    private int swappedTick;
    private long swappedAt;
    private boolean offhandWasIdle;
    private final long[] slotUsed = new long[9];
    private final long[] placedAt = new long[8];
    private int placedIndex;

    CeilingBuilder(boolean bl) {
        this.bridging = bl;
    }

    private void reset() {
        this.front = null;
        this.pillar = null;
        this.cover = null;
        this.aimedBlock = null;
    }

    void stop(LocalPlayer localPlayer) {
        this.reset();
        this.groundY = Integer.MIN_VALUE;
        this.floor = null;
        this.link.hold(Minecraft.getInstance(), false);
        if (this.savedSlot >= 0 && localPlayer != null) {
            InventoryHelper.setSelected(localPlayer.getInventory(), this.savedSlot);
        }

        this.savedSlot = -1;
    }

    boolean build(Minecraft minecraft, LocalPlayer localPlayer, float f, boolean bl, boolean bl1) {
        this.jump = true;
        this.braking = false;
        this.sliding = false;
        this.holding = false;
        this.swapBack(minecraft, localPlayer, 1);
        GhostLink.Method method = bl1 ? this.link.method(minecraft) : GhostLink.Method.NONE;
        this.swapping = method == GhostLink.Method.SWAP;
        if (!this.handsSwapped()) {
            this.offhandWasIdle = offhandIdle(localPlayer);
        }

        boolean bl2 =
                this.swapping
                        ? this.offhandWasIdle
                        : method == GhostLink.Method.LIMIT && offhandIdle(localPlayer);
        this.link.hold(minecraft, this.swapping && bl2);
        if (localPlayer.onGround()) {
            int i = Mth.floor(localPlayer.getY() + 0.001);
            boolean bl3 = Math.abs(localPlayer.getY() - i) < 0.001;
            if (!bl3 || i != this.groundY || localPlayer.horizontalCollision) {
                this.reset();
            }

            if (i != this.groundY) {
                this.floor = null;
            }

            this.groundY = bl3 ? i : Integer.MIN_VALUE;
        } else if (this.bridging && localPlayer.getY() < this.groundY - 0.01) {
            this.reset();
            this.floor = null;
            this.groundY = Integer.MIN_VALUE;
        }

        if (this.groundY == Integer.MIN_VALUE) {
            return false;
        }

        this.placeAimed(minecraft, localPlayer, bl2);
        ThreadLocalRandom threadLocalRandom = ThreadLocalRandom.current();
        this.jitterHigh = threadLocalRandom.nextDouble(-0.05, 0.05);
        this.jitterWide = threadLocalRandom.nextDouble(-0.05, 0.05);
        if (!bl) {
            double d = Math.toRadians(f);
            Vec3 vec3 = Float.isNaN(f) ? Vec3.ZERO : new Vec3(-Math.sin(d), 0.0, Math.cos(d));
            Vec3 vec31 = localPlayer.getDeltaMovement();
            if (this.bridging) {
                return this.bridge(minecraft, localPlayer, vec3);
            }

            Vec3 vec32 =
                    localPlayer.onGround()
                            ? Vec3.ZERO
                            : new Vec3(
                                    vec31.x + vec3.x * 0.018,
                                    Math.max(vec31.y, this.groundY - localPlayer.getY()),
                                    vec31.z + vec3.z * 0.018);
            return this.cover(
                    minecraft,
                    localPlayer,
                    vec3,
                    localPlayer.getEyePosition().add(vec32),
                    localPlayer.getBoundingBox().move(vec32));
        } else {
            return this.bridging && Scaffold.boosting() && this.holdOn(minecraft, localPlayer, f);
        }
    }

    void rest(Minecraft minecraft, LocalPlayer localPlayer) {
        int i = Mth.floor(localPlayer.getY() + 0.001);
        boolean bl = Math.abs(localPlayer.getY() - i) < 0.001;
        this.reset();
        this.jump = false;
        this.braking = false;
        if (i != this.groundY) {
            this.floor = null;
        }

        this.groundY = bl ? i : Integer.MIN_VALUE;
        if (bl) {
            this.stand(minecraft, localPlayer);
        }

        if (this.savedSlot >= 0) {
            InventoryHelper.setSelected(localPlayer.getInventory(), this.savedSlot);
        }

        this.savedSlot = -1;
    }

    boolean roofed(Minecraft minecraft, LocalPlayer localPlayer) {
        return this.groundY != Integer.MIN_VALUE
                && this.overhead(minecraft, localPlayer.getBoundingBox()) != null;
    }

    private void stand(Minecraft minecraft, LocalPlayer localPlayer) {
        BlockPos blockPos =
                BlockPos.containing(localPlayer.getX(), this.groundY - 1, localPlayer.getZ());
        if (solid(minecraft, blockPos)) {
            this.floor = blockPos;
        } else if (localPlayer.onGround()
                && (this.floor == null
                        || !solid(minecraft, this.floor)
                        || this.floor.distManhattan(blockPos) > 2)) {
            this.floor = this.footing(minecraft, localPlayer);
        }
    }

    private BlockPos footing(Minecraft minecraft, LocalPlayer localPlayer) {
        double d = Double.MAX_VALUE;
        BlockPos blockPos = null;

        for (BlockPos blockPos1 :
                BlockPos.betweenClosed(
                        Mth.floor(localPlayer.getX() - 0.3),
                        this.groundY - 1,
                        Mth.floor(localPlayer.getZ() - 0.3),
                        Mth.floor(localPlayer.getX() + 0.3),
                        this.groundY - 1,
                        Mth.floor(localPlayer.getZ() + 0.3))) {
            double e = blockPos1.getX() + 0.5 - localPlayer.getX();
            double f = blockPos1.getZ() + 0.5 - localPlayer.getZ();
            double g = e * e + f * f;
            if (!(g >= d) && solid(minecraft, blockPos1)) {
                d = g;
                blockPos = blockPos1.immutable();
            }
        }

        return blockPos;
    }

    private boolean bridge(Minecraft minecraft, LocalPlayer localPlayer, Vec3 vec3) {
        this.stand(minecraft, localPlayer);
        this.choose(minecraft, localPlayer, vec3);
        if (Scaffold.telly()) {
            if (localPlayer.onGround()) {
                this.turned = false;
                this.covered = false;
                if (this.jump) {
                    return false;
                }
            } else {
                this.covered =
                        !this.braking
                                && this.landsOnFloor(minecraft, localPlayer, vec3, !this.covered);
                if (this.covered) {
                    return false;
                }
            }
        }

        return this.aimMoving(minecraft, localPlayer, vec3);
    }

    private boolean aimMoving(Minecraft minecraft, LocalPlayer localPlayer, Vec3 vec3) {
        if (!this.aimNext(
                minecraft,
                localPlayer,
                vec3,
                this.push.scale(localPlayer.onGround() && !this.sliding ? 0.1 : 0.022))) {
            return false;
        }

        for (int i = 0; i < 4 && !this.jump; i++) {
            Vec3 vec31 =
                    this.push.lengthSqr() < 0.5
                            ? Vec3.ZERO
                            : this.keyPush(localPlayer, AimAssist.getSilentServerYaw());
            Vec3 vec32 = localPlayer.getEyePosition().add(this.nextMove(localPlayer, vec31));
            Vec3 vec33 =
                    AimAssist.getRotationVector(
                            AimAssist.getSilentServerPitch(), AimAssist.getSilentServerYaw());
            if (hits(
                    clip(minecraft, localPlayer, vec32, vec32.add(vec33.scale(4.4))),
                    this.aimedBlock,
                    this.aimedFace)) {
                break;
            }

            if (!this.aimNext(minecraft, localPlayer, vec3, vec31)) {
                return false;
            }
        }

        return true;
    }

    private boolean holdOn(Minecraft minecraft, LocalPlayer localPlayer, float f) {
        this.holding = false;
        this.sliding = false;
        double d = Math.toRadians(f);
        Vec3 vec3 = Float.isNaN(f) ? Vec3.ZERO : new Vec3(-Math.sin(d), 0.0, Math.cos(d));
        Vec3 vec31 = localPlayer.getDeltaMovement();
        boolean bl = vec3.lengthSqr() > 0.5 && this.canLand(minecraft, localPlayer, vec3, vec31);
        if (bl && !this.roofless(minecraft, localPlayer)) {
            return false;
        }

        this.stand(minecraft, localPlayer);
        this.jump = true;
        if (this.held < 3
                && vec3.lengthSqr() > 0.5
                && this.aimNext(minecraft, localPlayer, vec3, Vec3.ZERO)) {
            this.held++;
            this.holding = true;
            return true;
        }

        if (bl) {
            return false;
        }

        this.jump = false;
        this.sliding = true;
        this.push = vec3;
        if (!this.canSlide(minecraft, localPlayer, vec3)) {
            this.brakeFrom(vec31);
        }

        return this.aimMoving(minecraft, localPlayer, vec3);
    }

    boolean sliding() {
        return this.sliding;
    }

    private boolean roofless(Minecraft minecraft, LocalPlayer localPlayer) {
        return this.front != null && this.overhead(minecraft, localPlayer.getBoundingBox()) == null;
    }

    private boolean canSlide(Minecraft minecraft, LocalPlayer localPlayer, Vec3 vec3) {
        Vec3 vec31 = localPlayer.getDeltaMovement();
        BlockPos blockPos =
                target(
                        gap(
                                minecraft,
                                this.floor,
                                localPlayer.getX(),
                                localPlayer.getZ(),
                                List.of()));
        return this.supported(
                minecraft,
                localPlayer.getX() + vec31.x + vec3.x * 0.022,
                localPlayer.getZ() + vec31.z + vec3.z * 0.022,
                blockPos == null ? List.of() : List.of(blockPos));
    }

    private void brakeFrom(Vec3 vec3) {
        this.braking = true;
        double d = vec3.horizontalDistance();
        this.push = d < 0.003 ? Vec3.ZERO : new Vec3(-vec3.x / d, 0.0, -vec3.z / d);
    }

    boolean holding() {
        return this.holding;
    }

    private boolean canLand(Minecraft minecraft, LocalPlayer localPlayer, Vec3 vec3, Vec3 vec31) {
        return this.hopLands(minecraft, localPlayer, vec3, vec31, false)
                && (!this.roofless(minecraft, localPlayer)
                        || this.hopLands(minecraft, localPlayer, vec3, vec31, true));
    }

    private boolean hopLands(
            Minecraft minecraft, LocalPlayer localPlayer, Vec3 vec3, Vec3 vec31, boolean bl) {
        return this.landsSafely(minecraft, localPlayer, vec3, vec3, vec31, true, bl)
                || this.landsSafely(
                        minecraft, localPlayer, vec3, vec3.scale(-1.0), vec31, true, bl);
    }

    private boolean aimNext(Minecraft minecraft, LocalPlayer localPlayer, Vec3 vec3, Vec3 vec31) {
        Vec3 vec32 = this.nextMove(localPlayer, vec31);
        AABB aABB = localPlayer.getBoundingBox().move(vec32);
        Vec3 vec33 = localPlayer.getEyePosition().add(vec32);
        BlockHitResult blockHitResult = gap(minecraft, this.floor, vec33.x, vec33.z, List.of());
        if (blockHitResult != null) {
            if (!this.aim(
                    minecraft,
                    localPlayer,
                    vec33,
                    blockHitResult.getBlockPos(),
                    blockHitResult.getDirection())) {
                return false;
            }

            this.turned = !localPlayer.onGround();
            return true;
        } else {
            return !Scaffold.roofing()
                    ? false
                    : vec3.lengthSqr() > 0.5
                            && this.cover(minecraft, localPlayer, vec3, vec33, aABB);
        }
    }

    private Vec3 nextMove(LocalPlayer localPlayer, Vec3 vec3) {
        Vec3 vec31 = localPlayer.getDeltaMovement();
        return this.jump
                ? Vec3.ZERO
                : new Vec3(
                        vec31.x + vec3.x,
                        localPlayer.onGround()
                                ? 0.0
                                : Math.max(vec31.y, this.groundY - localPlayer.getY()),
                        vec31.z + vec3.z);
    }

    private Vec3 keyPush(LocalPlayer localPlayer, float f) {
        float[] g = MoveFix.bestInputFor(f, MoveFix.yawOf(this.push.x, this.push.z));
        double d = MoveFix.getDirection(f, g[0], g[1]);
        boolean bl = g[0] > 0.0F && !this.braking && !Scaffold.laying();
        double e =
                localPlayer.onGround() && !this.sliding
                        ? localPlayer.getSpeed()
                                * (localPlayer.isSprinting() == bl
                                        ? 1.0
                                        : (bl ? 1.3 : 0.7692307692307692))
                                * 0.98
                        : (bl ? 0.0255 : 0.0196);
        return new Vec3(-Math.sin(d) * e, 0.0, Math.cos(d) * e);
    }

    private void choose(Minecraft minecraft, LocalPlayer localPlayer, Vec3 vec3) {
        this.jump = false;
        this.braking = false;
        this.push = vec3;
        boolean bl = Scaffold.telly();
        if (Scaffold.boosting() || bl) {
            Vec3 vec31 = localPlayer.getDeltaMovement();
            if (!localPlayer.onGround()) {
                if (this.landsSafely(minecraft, localPlayer, vec3, vec3, vec31, false, false)) {
                    return;
                }
            } else {
                this.held = 0;
                this.holding = false;
                this.sliding = false;
                this.jump =
                        vec3.lengthSqr() > 0.5
                                && (bl
                                        ? !minecraft.options.keyShift.isDown()
                                                && this.hopLands(
                                                        minecraft, localPlayer, vec3, vec31, false)
                                        : this.canLand(minecraft, localPlayer, vec3, vec31)
                                                || this.canSlide(minecraft, localPlayer, vec3));
                if (this.jump
                        || this.supported(
                                minecraft,
                                localPlayer.getX() + vec31.x * 1.55 + vec3.x * 0.1,
                                localPlayer.getZ() + vec31.z * 1.55 + vec3.z * 0.1,
                                List.of())) {
                    return;
                }
            }

            this.brakeFrom(vec31);
        }
    }

    private BlockPos aimedFloor() {
        return this.aimedBlock != null && this.aimedBlock.getY() == this.groundY - 1
                ? this.aimedBlock.relative(this.aimedFace)
                : null;
    }

    boolean laying(LocalPlayer localPlayer) {
        if (Scaffold.telly() && !localPlayer.onGround()) {
            return this.turned && !this.covered;
        } else {
            return Scaffold.telly() && this.jump
                    ? false
                    : localPlayer.tickCount >= this.floorTick
                                    && localPlayer.tickCount - this.floorTick < 20
                            || this.aimedFloor() != null;
        }
    }

    boolean mayJump() {
        return this.jump;
    }

    Vec3 brake() {
        return this.braking ? this.push : null;
    }

    private boolean cover(
            Minecraft minecraft, LocalPlayer localPlayer, Vec3 vec3, Vec3 vec31, AABB aABB) {
        Vec3 vec32 = localPlayer.getDeltaMovement();
        boolean bl = this.fitsBelow(aABB);
        if (this.front == null && bl) {
            this.front = this.overhead(minecraft, aABB);
        }

        if (this.front != null) {
            return (bl || this.bridging) && this.extend(minecraft, localPlayer, vec31, vec3, aABB);
        }

        if (this.pillar == null) {
            if (!localPlayer.onGround() && vec32.y > 0.1) {
                this.plan(minecraft, localPlayer, vec3);
                if (this.pillar == null && this.bridging) {
                    this.planBehind(minecraft, localPlayer, vec3);
                }
            }

            if (this.pillar == null) {
                return false;
            }
        }

        for (int i = 2; i >= 0 && !solid(minecraft, this.pillar.above(i)); i--) {
            if (i <= 0 || solid(minecraft, this.pillar.above(i - 1))) {
                if (this.swapping && i == 0 && this.ticksUntilBelow(localPlayer) > 4) {
                    return false;
                }

                if (!localPlayer.onGround()) {
                    return this.aim(
                            minecraft, localPlayer, vec31, this.pillar.above(i - 1), Direction.UP);
                }

                this.reset();
                return false;
            }
        }

        if (this.cover == null) {
            this.front = this.pillar.above(2);
            return this.extend(minecraft, localPlayer, vec31, vec3, aABB);
        }

        if (!bl) {
            return false;
        }

        if (!new AABB(this.cover).inflate(-0.02, 1.0, -0.02).intersects(aABB)) {
            if (localPlayer.onGround()) {
                this.reset();
            }

            return false;
        } else {
            return this.aim(
                    minecraft,
                    localPlayer,
                    vec31,
                    this.pillar.above(2),
                    Direction.getNearest(
                            this.cover.getX() - this.pillar.getX(),
                            0,
                            this.cover.getZ() - this.pillar.getZ(),
                            Direction.UP));
        }
    }

    private int ticksUntilBelow(LocalPlayer localPlayer) {
        double d = localPlayer.getY();
        double e = localPlayer.getDeltaMovement().y;

        int i;
        for (i = 0; d > this.groundY + 2 - localPlayer.getBbHeight() && i < 20; i++) {
            d += e;
            e = (e - 0.08) * 0.98;
        }

        return i;
    }

    private boolean fitsBelow(AABB aABB) {
        return aABB.maxY <= this.groundY + 2 + 1.0E-6;
    }

    private BlockPos overhead(Minecraft minecraft, AABB aABB) {
        for (BlockPos blockPos :
                BlockPos.betweenClosed(
                        Mth.floor(aABB.minX),
                        this.groundY + 2,
                        Mth.floor(aABB.minZ),
                        Mth.floor(aABB.maxX),
                        this.groundY + 2,
                        Mth.floor(aABB.maxZ))) {
            if (solid(minecraft, blockPos)) {
                return blockPos.immutable();
            }
        }

        return null;
    }

    private static BlockHitResult gap(
            Minecraft minecraft, BlockPos blockPos, double d, double e, List<BlockPos> list) {
        if (blockPos == null) {
            return null;
        }

        BlockPos blockPos1 = blockPos;

        for (int i = 0; i < 6; i++) {
            double f = d - blockPos1.getX() - 0.5;
            double g = e - blockPos1.getZ() - 0.5;
            boolean bl = Math.abs(f) > Math.abs(g);
            if (Math.max(Math.abs(f), Math.abs(g)) - 0.5 < 0.04) {
                return null;
            }

            Direction direction =
                    bl
                            ? (f > 0.0 ? Direction.EAST : Direction.WEST)
                            : (g > 0.0 ? Direction.SOUTH : Direction.NORTH);
            BlockPos blockPos2 = blockPos1.relative(direction);
            if (!solid(minecraft, blockPos2) && !list.contains(blockPos2)) {
                return open(minecraft, blockPos2)
                        ? new BlockHitResult(
                                Vec3.atCenterOf(blockPos1), direction, blockPos1, false)
                        : null;
            }

            blockPos1 = blockPos2;
        }

        return null;
    }

    private boolean landsSafely(
            Minecraft minecraft,
            LocalPlayer localPlayer,
            Vec3 vec3,
            Vec3 vec31,
            Vec3 vec32,
            boolean bl,
            boolean bl1) {
        double d = localPlayer.getX();
        double e = localPlayer.getY();
        double f = localPlayer.getZ();
        double g = vec32.x;
        double h = vec32.y;
        double i = vec32.z;
        ArrayList<BlockPos> arrayList = new ArrayList<>();
        BlockPos blockPos = null;
        boolean bl2 = bl && !Scaffold.boosting();
        if (bl) {
            blockPos = bl2 ? null : target(gap(minecraft, this.floor, d, f, arrayList));
            double j =
                    bl2
                            ? localPlayer.getSpeed()
                                            * (localPlayer.isSprinting() ? 1.0 : 1.3)
                                            * 0.98
                                    - 0.022
                            : 0.0;
            g += vec3.x * (0.2 + j);
            h = 0.42;
            i += vec3.z * (0.2 + j);
        }

        for (int l = 0; l < 30; l++) {
            if (blockPos != null) {
                arrayList.add(blockPos);
            }

            Vec3 vec33 = l == 0 ? vec3 : vec31;
            g += vec33.x * 0.022;
            i += vec33.z * 0.022;
            d += g;
            f += i;
            e += h;
            if (h > 0.0
                    && e + localPlayer.getBbHeight() > this.groundY + 2
                    && (bl1
                            || this.overhead(
                                            minecraft,
                                            new AABB(
                                                    d - g - 0.3,
                                                    e,
                                                    f - i - 0.3,
                                                    d - g + 0.3,
                                                    e + localPlayer.getBbHeight(),
                                                    f - i + 0.3))
                                    != null)) {
                e = this.groundY + 2 - localPlayer.getBbHeight();
                h = 0.0;
            }

            if (e <= this.groundY) {
                return this.supported(minecraft, d - g, f - i, arrayList)
                        && this.supported(minecraft, d, f, arrayList);
            }

            double k = bl2 && l == 0 ? 0.546 : 0.91;
            g *= k;
            i *= k;
            h = (h - localPlayer.getGravity()) * 0.98;
            blockPos = bl && l == 0 ? null : target(gap(minecraft, this.floor, d, f, arrayList));
        }

        return false;
    }

    private boolean landsOnFloor(
            Minecraft minecraft, LocalPlayer localPlayer, Vec3 vec3, boolean bl) {
        Vec3 vec31 = localPlayer.getDeltaMovement();
        double d = localPlayer.getX();
        double e = localPlayer.getY();
        double f = localPlayer.getZ();
        double g = vec31.x;
        double h = vec31.y;
        double i = vec31.z;

        for (int j = 0; j < 30; j++) {
            g += vec3.x * 0.0255;
            i += vec3.z * 0.0255;
            d += g;
            e += h;
            f += i;
            if (e <= this.groundY) {
                return this.supported(minecraft, d - g, f - i, List.of())
                        && (bl
                                ? solid(minecraft, BlockPos.containing(d, this.groundY - 1, f))
                                : this.supported(minecraft, d, f, List.of()));
            }

            g *= 0.91;
            i *= 0.91;
            h = (h - localPlayer.getGravity()) * 0.98;
        }

        return false;
    }

    private static BlockPos target(BlockHitResult blockHitResult) {
        return blockHitResult == null
                ? null
                : blockHitResult.getBlockPos().relative(blockHitResult.getDirection());
    }

    private boolean supported(Minecraft minecraft, double d, double e, List<BlockPos> list) {
        double f = 0.27;

        for (BlockPos blockPos :
                BlockPos.betweenClosed(
                        Mth.floor(d - f),
                        this.groundY - 1,
                        Mth.floor(e - f),
                        Mth.floor(d + f),
                        this.groundY - 1,
                        Mth.floor(e + f))) {
            if (solid(minecraft, blockPos) || list.contains(blockPos)) {
                return true;
            }
        }

        return false;
    }

    private void planBehind(Minecraft minecraft, LocalPlayer localPlayer, Vec3 vec3) {
        double d = Double.MAX_VALUE;
        int i = Mth.floor(localPlayer.getX());
        int j = Mth.floor(localPlayer.getZ());

        for (int k = i - 2; k <= i + 2; k++) {
            for (int l = j - 2; l <= j + 2; l++) {
                double e = localPlayer.getX() - k - 0.5;
                double f = localPlayer.getZ() - l - 0.5;
                double g = e * vec3.x + f * vec3.z;
                double h = g + Math.abs(e * vec3.z - f * vec3.x);
                if (!(g < 0.9) && !(h >= d)) {
                    BlockPos blockPos = new BlockPos(k, this.groundY, l);
                    if (solid(minecraft, blockPos.below())
                            && open(minecraft, blockPos)
                            && open(minecraft, blockPos.above())
                            && open(minecraft, blockPos.above(2))) {
                        d = h;
                        this.pillar = blockPos;
                    }
                }
            }
        }
    }

    private boolean extend(
            Minecraft minecraft, LocalPlayer localPlayer, Vec3 vec3, Vec3 vec31, AABB aABB) {
        for (int i = 0; i < 4; i++) {
            if (!solid(minecraft, this.front)) {
                this.reset();
                return false;
            }

            double d = vec3.x - this.front.getX() - 0.5;
            double e = vec3.z - this.front.getZ() - 0.5;
            if (d * vec31.x + e * vec31.z > (this.bridging ? 3.6 : 2.4)) {
                this.reset();
                return false;
            }

            Direction direction = null;
            double f = Double.MAX_VALUE;

            for (Direction direction1 : Plane.HORIZONTAL) {
                double g = direction1.getStepX() * vec31.x + direction1.getStepZ() * vec31.z;
                double h = d * direction1.getStepX() + e * direction1.getStepZ() - 0.5;
                if (!(g < 0.15) && !(h < 0.04)) {
                    double j =
                            Math.abs(
                                            (d - direction1.getStepX()) * vec31.z
                                                    - (e - direction1.getStepZ()) * vec31.x)
                                    - g * 0.2;
                    if (!(j >= f)) {
                        f = j;
                        direction = direction1;
                    }
                }
            }

            if (direction == null) {
                return false;
            }

            BlockPos blockPos = this.front.relative(direction);
            if (!solid(minecraft, blockPos)) {
                if (this.bridging && new AABB(blockPos).intersects(aABB)) {
                    return false;
                }

                return this.aim(minecraft, localPlayer, vec3, this.front, direction);
            }

            this.front = blockPos;
        }

        return false;
    }

    private void plan(Minecraft minecraft, LocalPlayer localPlayer, Vec3 vec3) {
        Vec3 vec31 = localPlayer.getDeltaMovement();
        double d = localPlayer.getX();
        double e = localPlayer.getZ();
        double f = localPlayer.getY();
        double g = vec31.x;
        double h = vec31.y;
        double i = vec31.z;

        for (int j = 0; j < 20 && f > this.groundY; j++) {
            g += vec3.x * 0.022;
            i += vec3.z * 0.022;
            d += g;
            f += h;
            e += i;
            g *= 0.91;
            h = (h - 0.08) * 0.98;
            i *= 0.91;
        }

        double t = Double.MAX_VALUE;

        for (int k = Mth.floor(d) - 1; k <= Mth.floor(d) + 1; k++) {
            for (int l = Mth.floor(e) - 1; l <= Mth.floor(e) + 1; l++) {
                double m = k + 0.5 - d;
                double n = l + 0.5 - e;
                if (!(Math.max(Math.abs(m), Math.abs(n)) > 0.65)) {
                    for (Direction direction : Plane.HORIZONTAL) {
                        double o = m + direction.getStepX();
                        double p = n + direction.getStepZ();
                        double q = Math.abs(o * vec3.z - p * vec3.x);
                        double r = 0.8 * (Math.abs(vec3.x) + Math.abs(vec3.z));
                        if (!(q < r + 0.03)) {
                            double s = m * m + n * n + q * 0.2 + (m * vec3.x + n * vec3.z) * -0.2;
                            if (!(s >= t)) {
                                BlockPos blockPos =
                                        new BlockPos(
                                                k + direction.getStepX(),
                                                this.groundY,
                                                l + direction.getStepZ());
                                if (solid(minecraft, blockPos.below())
                                        && open(minecraft, blockPos)
                                        && open(minecraft, blockPos.above())
                                        && open(minecraft, blockPos.above(2))
                                        && open(minecraft, new BlockPos(k, this.groundY + 2, l))) {
                                    t = s;
                                    this.pillar = blockPos;
                                    this.cover = new BlockPos(k, this.groundY + 2, l);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private boolean aim(
            Minecraft minecraft,
            LocalPlayer localPlayer,
            Vec3 vec3,
            BlockPos blockPos,
            Direction direction) {
        if (this.bridging
                && !Scaffold.roofing()
                && this.push.lengthSqr() > 0.5
                && this.aimStraight(minecraft, localPlayer, vec3, blockPos, direction)) {
            return true;
        }

        for (double d : SPOTS) {
            for (double e : SPOTS) {
                if (this.aimAt(
                        minecraft,
                        localPlayer,
                        vec3,
                        blockPos,
                        direction,
                        d + this.jitterHigh,
                        e + this.jitterWide)) {
                    return true;
                }
            }
        }

        return false;
    }

    private boolean aimStraight(
            Minecraft minecraft,
            LocalPlayer localPlayer,
            Vec3 vec3,
            BlockPos blockPos,
            Direction direction) {
        boolean bl = direction.getAxis() == Axis.X;
        double d = bl ? direction.getStepX() : direction.getStepZ();
        double e = (bl ? vec3.x - blockPos.getX() - 0.5 : vec3.z - blockPos.getZ() - 0.5) * d - 0.5;
        float f = MoveFix.yawOf(this.push.x, this.push.z);

        for (int i : KEY_TURNS) {
            double g = Math.toRadians(f + i + this.jitterWide * 30.0);
            double h = -Math.sin(g);
            double j = Math.cos(g);
            double k = -(bl ? h : j) * d;
            if (!(k < 0.2)) {
                double l =
                        bl
                                ? vec3.z - blockPos.getZ() + j * e / k
                                : vec3.x - blockPos.getX() + h * e / k;
                if (!(l < 0.08) && !(l > 0.92)) {
                    for (double m : SPOTS) {
                        if (this.aimAt(
                                minecraft,
                                localPlayer,
                                vec3,
                                blockPos,
                                direction,
                                m + this.jitterHigh,
                                l)) {
                            return true;
                        }
                    }
                }
            }
        }

        return false;
    }

    private boolean aimAt(
            Minecraft minecraft,
            LocalPlayer localPlayer,
            Vec3 vec3,
            BlockPos blockPos,
            Direction direction,
            double d,
            double e) {
        Vec3 vec31 =
                switch (direction.getAxis()) {
                    case X -> new Vec3(direction.getStepX() > 0 ? 1.0 : 0.0, d, e);
                    case Y -> new Vec3(e, direction.getStepY() > 0 ? 1.0 : 0.0, d);
                    case Z -> new Vec3(e, d, direction.getStepZ() > 0 ? 1.0 : 0.0);
                    default -> throw new MatchException(null, null);
                };
        vec31 = vec31.add(blockPos.getX(), blockPos.getY(), blockPos.getZ());
        if (!(vec3.distanceToSqr(vec31) > 19.360000000000003)
                && hits(
                        clip(
                                minecraft,
                                localPlayer,
                                vec3,
                                vec31.add(vec31.subtract(vec3).normalize().scale(0.1))),
                        blockPos,
                        direction)) {
            Vec3 vec32 = vec31.subtract(vec3);
            AimAssist.setSilentRotation(
                    (float) Math.toDegrees(Math.atan2(-vec32.x, vec32.z)),
                    (float) (-Math.toDegrees(Math.atan2(vec32.y, vec32.horizontalDistance()))));
            this.aimedBlock = blockPos;
            this.aimedFace = direction;
            return true;
        } else {
            return false;
        }
    }

    void swapBack(Minecraft minecraft, LocalPlayer localPlayer, int i) {
        if (this.swappedSlot >= 0
                && localPlayer != null
                && (localPlayer.tickCount - this.swappedTick >= i
                        || localPlayer.tickCount < this.swappedTick)) {
            Inventory inventory = localPlayer.getInventory();
            int j = InventoryHelper.getSelected(inventory);
            InventoryHelper.setSelected(inventory, this.swappedSlot);
            swapHands(minecraft);
            InventoryHelper.setSelected(inventory, j);
            this.swappedSlot = -1;
        }
    }

    boolean handsSwapped() {
        return System.currentTimeMillis() - this.swappedAt < 1000L;
    }

    private static void swapHands(Minecraft minecraft) {
        AccessorCompat.ensureHasSentCarriedItem(minecraft.gameMode);
        minecraft
                .getConnection()
                .send(
                        new ServerboundPlayerActionPacket(
                                Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
    }

    private int fullSlot(LocalPlayer localPlayer) {
        Inventory inventory = localPlayer.getInventory();
        int i = InventoryHelper.getSelected(inventory);
        if (full(inventory.getItem(i))) {
            return i;
        }

        for (int j = 0; j < 9; j++) {
            if (full(inventory.getItem(j))) {
                return j;
            }
        }

        return this.freshSlot(localPlayer);
    }

    private static boolean full(ItemStack itemStack) {
        return itemStack.getCount() > 8 && placeable(itemStack);
    }

    private int freshSlot(LocalPlayer localPlayer) {
        int i = -1;

        for (int j = 0; j < 9; j++) {
            if (placeable(localPlayer.getInventory().getItem(j))
                    && (i < 0 || this.slotUsed[j] < this.slotUsed[i])) {
                i = j;
            }
        }

        return i;
    }

    void clearGhosts(Minecraft minecraft, LocalPlayer localPlayer) {
        if (this.ghostAt != 0L && System.currentTimeMillis() - this.ghostAt >= 380L) {
            this.ghostAt = 0L;
            if (offhandIdle(localPlayer)) {
                minecraft.gameMode.useItem(localPlayer, InteractionHand.OFF_HAND);
            }
        }
    }

    private static boolean offhandIdle(LocalPlayer localPlayer) {
        ItemStack itemStack = localPlayer.getOffhandItem();
        return itemStack.isEmpty() || itemStack.is(Items.TOTEM_OF_UNDYING);
    }

    private void fillLimit(
            Minecraft minecraft, LocalPlayer localPlayer, BlockHitResult blockHitResult) {
        long l = System.currentTimeMillis();
        long m = l - this.limitedAt;
        this.ghostAt = l;
        if (m >= 220L) {
            if (m > 380L) {
                this.limitedAt = l;
            }

            for (int i = 0; i < 10; i++) {
                minecraft.gameMode.useItemOn(localPlayer, InteractionHand.OFF_HAND, blockHitResult);
            }
        }
    }

    private void placeAimed(Minecraft minecraft, LocalPlayer localPlayer, boolean bl) {
        BlockPos blockPos = this.aimedBlock;
        this.aimedBlock = null;
        boolean bl1 = bl && this.swapping;
        int i =
                bl1
                        ? this.freshSlot(localPlayer)
                        : (this.bridging ? this.fullSlot(localPlayer) : blockSlot(localPlayer));
        if (blockPos != null && i >= 0) {
            if (!this.bridging
                    || System.currentTimeMillis() - this.placedAt[this.placedIndex] >= 320L) {
                BlockPos blockPos1 = blockPos.relative(this.aimedFace);
                boolean bl2 =
                        blockPos1.getY() == this.groundY + 2
                                && (this.front != null
                                        || solid(minecraft, blockPos)
                                                && blockPos.equals(this.pillar.above(2)));
                if (!bl2
                        || (this.bridging
                                ? !new AABB(blockPos1).intersects(localPlayer.getBoundingBox())
                                : this.fitsBelow(localPlayer.getBoundingBox()))) {
                    Vec3 vec3 = localPlayer.getEyePosition();
                    BlockHitResult blockHitResult =
                            clip(
                                    minecraft,
                                    localPlayer,
                                    vec3,
                                    vec3.add(
                                            AimAssist.getRotationVector(
                                                            LocalPlayerRotationState.sentPitch,
                                                            LocalPlayerRotationState.sentYaw)
                                                    .scale(4.45)));
                    if (hits(blockHitResult, blockPos, this.aimedFace)
                            && PlaceArbiter.tryPlace(blockHitResult)) {
                        Inventory inventory = localPlayer.getInventory();
                        int j = InventoryHelper.getSelected(inventory);
                        if (j != i) {
                            if (this.savedSlot < 0) {
                                this.savedSlot = j;
                            }

                            InventoryHelper.setSelected(inventory, i);
                        }

                        if (bl1) {
                            swapHands(minecraft);
                            this.swappedSlot = i;
                            this.swappedTick = localPlayer.tickCount;
                            this.slotUsed[i] = this.swappedAt = System.currentTimeMillis();
                        } else if (bl) {
                            this.fillLimit(minecraft, localPlayer, blockHitResult);
                        }

                        ItemStack itemStack = localPlayer.getMainHandItem();
                        int k = itemStack.getCount();
                        Block block = Block.byItem(itemStack.getItem());
                        if (minecraft
                                .gameMode
                                .useItemOn(localPlayer, InteractionHand.MAIN_HAND, blockHitResult)
                                .consumesAction()) {
                            if (bl) {
                                this.link.placed(blockPos1, block);
                                itemStack.setCount(k);
                            }

                            this.slotUsed[i] =
                                    this.placedAt[this.placedIndex] = System.currentTimeMillis();
                            this.placedIndex = (this.placedIndex + 1) % 8;
                            Swings.use(localPlayer, InteractionHand.MAIN_HAND);
                            if (bl2) {
                                this.front = blockPos1;
                            } else if (this.bridging && blockPos1.getY() == this.groundY - 1) {
                                this.floor = blockPos1;
                                this.floorTick = localPlayer.tickCount;
                            }
                        }
                    }
                }
            }
        }
    }

    private static BlockHitResult clip(
            Minecraft minecraft, LocalPlayer localPlayer, Vec3 vec3, Vec3 vec31) {
        return minecraft.level.clip(
                new ClipContext(
                        vec3,
                        vec31,
                        ClipContext.Block.OUTLINE,
                        Fluid.NONE,
                        localPlayer));
    }

    private static boolean hits(
            BlockHitResult blockHitResult, BlockPos blockPos, Direction direction) {
        return blockHitResult.getType() == Type.BLOCK
                && blockHitResult.getBlockPos().equals(blockPos)
                && blockHitResult.getDirection() == direction;
    }

    private static boolean solid(Minecraft minecraft, BlockPos blockPos) {
        BlockState blockState = minecraft.level.getBlockState(blockPos);
        return blockState.isCollisionShapeFullBlock(minecraft.level, blockPos)
                && blockState.getMenuProvider(minecraft.level, blockPos) == null;
    }

    private static boolean open(Minecraft minecraft, BlockPos blockPos) {
        BlockState blockState = minecraft.level.getBlockState(blockPos);
        return blockState.canBeReplaced() && blockState.getFluidState().isEmpty();
    }

    static boolean hasBlocks(LocalPlayer localPlayer) {
        return blockSlot(localPlayer) >= 0;
    }

    private static int blockSlot(LocalPlayer localPlayer) {
        Inventory inventory = localPlayer.getInventory();
        int i = InventoryHelper.getSelected(inventory);
        if (placeable(inventory.getItem(i))) {
            return i;
        }

        for (int j = 0; j < 9; j++) {
            if (placeable(inventory.getItem(j))) {
                return j;
            }
        }

        return -1;
    }

    private static boolean placeable(ItemStack itemStack) {
        return !itemStack.isEmpty()
                && itemStack.getItem() instanceof BlockItem blockItem
                && !(blockItem.getBlock() instanceof EntityBlock)
                && !(blockItem.getBlock() instanceof FallingBlock)
                && blockItem
                        .getBlock()
                        .defaultBlockState()
                        .isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    }
}
