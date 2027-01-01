package dev.clarity.modules.combat;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import dev.clarity.compat.Nums;
import dev.clarity.compat.Swings;
import dev.clarity.friends.Friends;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.client.CustomRotations;
import dev.clarity.modules.utility.Targets;
import dev.clarity.util.InventoryHelper;
import dev.clarity.util.PlaceArbiter;
import dev.clarity.util.RotationEngine;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class StunWeb extends ModuleBase {
    private static final double ATTACK_REACH = 2.95;
    private static final int STUN_TIMEOUT = 20;
    private static final int WEB_TIMEOUT = 25;
    private static volatile StunWeb INSTANCE;
    private StunWeb.Stage stage = StunWeb.Stage.IDLE;
    private LivingEntity target;
    private int ticks;
    private int stageTick;
    private int savedSlot = -1;
    private int heldSlot = -1;
    private int lastAct = -1000;
    private BlockPos webPos;
    private boolean aiming;
    private float aimYaw;
    private float aimPitch;
    private boolean haveSent;
    private float sentYaw;
    private float sentPitch;
    private final List<BlockPos> path = new ArrayList<>();

    public StunWeb() {
        super("Stun Web", "Combat");
        INSTANCE = this;
    }

    @Override
    public void onDisable() {
        this.finish(Minecraft.getInstance());
        this.restoreSlot(Minecraft.getInstance());
    }

    public static boolean onManualAttack(Entity entity) {
        StunWeb stunWeb = INSTANCE;
        if (stunWeb != null
                && stunWeb.isEnabled()
                && stunWeb.stage == StunWeb.Stage.IDLE
                && "Manual".equals(stunWeb.getSetting("Mode", "Manual"))) {
            if (entity instanceof LivingEntity livingEntity
                    && valid(livingEntity)
                    && ShieldBreaker.isBlocking(livingEntity)) {
                Minecraft minecraft = Minecraft.getInstance();
                boolean bl = minecraft.player.getMainHandItem().is(ItemTags.AXES);
                return !bl && !"Anything".equals(stunWeb.getSetting("Trigger", "Axe"))
                        ? false
                        : stunWeb.begin(minecraft, livingEntity, bl);
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private static boolean valid(LivingEntity livingEntity) {
        Minecraft minecraft = Minecraft.getInstance();
        return livingEntity != minecraft.player
                && livingEntity.isAlive()
                && !Friends.isProtected(livingEntity)
                && Targets.isTypeAllowed(livingEntity);
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null && minecraft.gameMode != null) {
            this.ticks++;
            if (this.stage == StunWeb.Stage.IDLE && this.ticks > this.lastAct) {
                this.restoreSlot(minecraft);
            }

            if (minecraft.gui.screen() == null) {
                switch (this.stage) {
                    case IDLE:
                        this.idle(minecraft);
                        break;
                    case STUN:
                        this.stun(minecraft);
                        break;
                    case WEB:
                        this.web(minecraft);
                }

                if (this.aiming && this.silent()) {
                    this.captureSent();
                }
            }
        } else {
            this.stage = StunWeb.Stage.IDLE;
        }
    }

    private boolean silent() {
        return (Boolean) this.getSetting("Silent Aim", true);
    }

    private void idle(Minecraft minecraft) {
        String string = (String) this.getSetting("Mode", "Manual");
        if ("Over Crosshair".equals(string)) {
            if (minecraft.crosshairPickEntity instanceof LivingEntity livingEntity
                    && valid(livingEntity)
                    && ShieldBreaker.isBlocking(livingEntity)) {
                this.begin(
                        minecraft,
                        livingEntity,
                        minecraft.player.getMainHandItem().is(ItemTags.AXES));
            }
        } else if ("Silent".equals(string)) {
            LivingEntity livingEntity1 = this.nearestShielding(minecraft);
            if (livingEntity1 != null) {
                this.begin(minecraft, livingEntity1, false);
            }
        }
    }

    private LivingEntity nearestShielding(Minecraft minecraft) {
        ArrayList<LivingEntity> arrayList = new ArrayList<>();
        Targets.collect(
                minecraft,
                6.0,
                livingEntity2 -> valid(livingEntity2) && ShieldBreaker.isBlocking(livingEntity2),
                arrayList);
        LivingEntity livingEntity = null;
        double d = Double.MAX_VALUE;
        Vec3 vec3 = minecraft.player.getEyePosition();

        for (LivingEntity livingEntity1 : (Iterable<LivingEntity>) arrayList) {
            double e = vec3.distanceToSqr(closest(livingEntity1.getBoundingBox(), vec3));
            if (!(e > 8.7025) && visible(minecraft, vec3, livingEntity1) && e < d) {
                d = e;
                livingEntity = livingEntity1;
            }
        }

        return livingEntity;
    }

    private boolean begin(Minecraft minecraft, LivingEntity livingEntity, boolean bl) {
        int i = this.findSlot(minecraft, true);
        if (i < 0) {
            return false;
        }

        this.target = livingEntity;
        this.swapTo(minecraft, i);
        this.setStage(StunWeb.Stage.STUN);
        if (bl && !"Silent".equals(this.getSetting("Mode", "Manual"))) {
            this.doubleHit(minecraft);
        }

        return true;
    }

    private void stun(Minecraft minecraft) {
        if (this.target == null || !this.target.isAlive() || this.ticks - this.stageTick > 20) {
            this.finish(minecraft);
        } else if (!minecraft.player.getMainHandItem().is(ItemTags.AXES)) {
            int i = this.findSlot(minecraft, true);
            if (i < 0) {
                this.finish(minecraft);
            } else {
                this.swapTo(minecraft, i);
            }
        } else {
            Vec3 vec3 = minecraft.player.getEyePosition();
            AABB aABB = this.target.getBoundingBox();
            if (vec3.distanceToSqr(closest(aABB, vec3)) > 8.7025) {
                if (!"Silent".equals(this.getSetting("Mode", "Manual"))) {
                    this.finish(minecraft);
                }
            } else {
                if ("Silent".equals(this.getSetting("Mode", "Manual"))) {
                    boolean bl =
                            this.haveSent
                                    && lookHits(
                                            vec3, aABB.deflate(0.02), this.sentYaw, this.sentPitch);
                    this.aimAt(
                            minecraft,
                            vec3,
                            aABB,
                            aABB.getCenter().add(0.0, aABB.getYsize() * 0.12, 0.0));
                    if (!bl) {
                        return;
                    }
                } else if (minecraft.crosshairPickEntity != this.target) {
                    return;
                }

                this.doubleHit(minecraft);
            }
        }
    }

    private void doubleHit(Minecraft minecraft) {
        LocalPlayer localPlayer = minecraft.player;
        Vec3 vec3 = this.target.getDeltaMovement();

        for (int i = 0; i < 2; i++) {
            minecraft.gameMode.attack(localPlayer, this.target);
            Swings.attack(localPlayer);
            localPlayer.resetAttackStrengthTicker();
        }

        this.lastAct = this.ticks;
        ShieldBreaker.notifyShieldBroken(this.target);
        this.webPos = this.landing(minecraft, this.target, vec3);
        this.setStage(StunWeb.Stage.WEB);
        if (this.silent() && this.findSlot(minecraft, false) >= 0) {
            BlockPos blockPos = this.reachableWebPos(minecraft);
            BlockHitResult blockHitResult =
                    blockPos == null ? null : this.findClick(minecraft, blockPos);
            if (blockHitResult != null) {
                this.aimAt(
                        minecraft,
                        minecraft.player.getEyePosition(),
                        RotationEngine.faceBox(
                                blockHitResult.getBlockPos(), blockHitResult.getDirection()),
                        blockHitResult.getLocation());
            }
        }
    }

    private void web(Minecraft minecraft) {
        if (this.target != null && this.webPos != null && this.ticks - this.stageTick <= 25) {
            int i = this.findSlot(minecraft, false);
            if (i < 0) {
                this.finish(minecraft);
            } else if (minecraft
                    .level
                    .getBlockState(this.target.blockPosition())
                    .is(Blocks.COBWEB)) {
                this.finish(minecraft);
            } else {
                if (this.target.onGround()
                        && this.ticks - this.stageTick > 4
                        && this.target.blockPosition().distManhattan(this.webPos) > 1) {
                    this.webPos = this.target.blockPosition();
                }

                BlockPos blockPos = this.reachableWebPos(minecraft);
                if (blockPos != null) {
                    this.webPos = blockPos;
                    BlockHitResult blockHitResult = this.findClick(minecraft, this.webPos);
                    if (blockHitResult != null) {
                        this.swapTo(minecraft, i);
                        if (minecraft.player.getMainHandItem().is(Items.COBWEB)) {
                            Vec3 vec3 = minecraft.player.getEyePosition();
                            BlockHitResult blockHitResult1;
                            if (this.silent()) {
                                blockHitResult1 =
                                        this.haveSent
                                                ? ray(minecraft, this.sentYaw, this.sentPitch)
                                                : null;
                                this.aimAt(
                                        minecraft,
                                        vec3,
                                        RotationEngine.faceBox(
                                                blockHitResult.getBlockPos(),
                                                blockHitResult.getDirection()),
                                        blockHitResult.getLocation());
                            } else {
                                blockHitResult1 =
                                        ray(
                                                minecraft,
                                                minecraft.player.getYRot(),
                                                minecraft.player.getXRot());
                                this.aimAt(
                                        minecraft,
                                        vec3,
                                        RotationEngine.faceBox(
                                                blockHitResult.getBlockPos(),
                                                blockHitResult.getDirection()),
                                        blockHitResult.getLocation());
                            }

                            if (blockHitResult1 != null
                                    && blockHitResult1
                                            .getBlockPos()
                                            .equals(blockHitResult.getBlockPos())
                                    && blockHitResult1.getDirection()
                                            == blockHitResult.getDirection()) {
                                if (this.ticks > this.lastAct && PlaceArbiter.tryPlace()) {
                                    this.lastAct = this.ticks;
                                    InteractionResult interactionResult =
                                            minecraft.gameMode.useItemOn(
                                                    minecraft.player,
                                                    InteractionHand.MAIN_HAND,
                                                    blockHitResult1);
                                    if (interactionResult.consumesAction()) {
                                        Swings.use(minecraft.player, InteractionHand.MAIN_HAND);
                                        this.finish(minecraft);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            this.finish(minecraft);
        }
    }

    private void aimAt(Minecraft minecraft, Vec3 vec3, AABB aABB, Vec3 vec31) {
        LocalPlayer localPlayer = minecraft.player;
        boolean bl = this.silent();
        float f;
        float g;
        if (this.aiming) {
            f = this.aimYaw;
            g = this.aimPitch;
        } else if (bl && AimAssist.hasSilentRotation()) {
            f = AimAssist.getSilentServerYaw();
            g = AimAssist.getSilentServerPitch();
        } else {
            f = localPlayer.getYRot();
            g = localPlayer.getXRot();
        }

        double[] d = RotationEngine.angles(vec3, vec31);
        float[] h =
                CustomRotations.shapeBox(this, f, g, vec3, aABB, vec31, (float) d[0], (float) d[1]);
        this.aimYaw = h[0];
        this.aimPitch = Nums.clamp(h[1], -90.0F, 90.0F);
        this.aiming = true;
        if (bl) {
            AimAssist.setSilentRotation(this.aimYaw, this.aimPitch);
        } else {
            localPlayer.setYRot(this.aimYaw);
            localPlayer.setXRot(this.aimPitch);
        }
    }

    private void captureSent() {
        this.sentYaw = this.aimYaw;
        this.sentPitch = this.aimPitch;
        this.haveSent = true;
    }

    private BlockPos landing(Minecraft minecraft, LivingEntity livingEntity, Vec3 vec3) {
        Vec3 vec31 = minecraft.player.position();
        double d = vec31.x - livingEntity.getX();
        double e = vec31.z - livingEntity.getZ();
        double f = Math.sqrt(d * d + e * e);
        if (f < 1.0E-4) {
            d = 0.0;
            e = 1.0;
            f = 1.0;
        }

        d /= f;
        e /= f;
        Vec3 vec32 = livingEntity.position();
        double g = vec3.x * 0.5 - d * 0.4;
        double h = vec3.z * 0.5 - e * 0.4;
        double i = livingEntity.onGround() ? Math.min(0.4, vec3.y * 0.5 + 0.4) : vec3.y;
        BlockPos blockPos = livingEntity.blockPosition();
        this.path.clear();
        this.path.add(blockPos);

        for (int j = 0; j < 40; j++) {
            Vec3 vec33 = vec32.add(g, i, h);
            if (solid(minecraft, BlockPos.containing(vec33.x, vec32.y + 0.05, vec33.z))
                    || solid(minecraft, BlockPos.containing(vec33.x, vec32.y + 1.2, vec33.z))) {
                h = 0.0;
                g = 0.0;
                vec33 = new Vec3(vec32.x, vec33.y, vec32.z);
            }

            if (i < 0.0
                    && solid(minecraft, BlockPos.containing(vec33.x, vec33.y - 0.001, vec33.z))) {
                return BlockPos.containing(vec33.x, Math.floor(vec33.y - 0.001) + 1.0, vec33.z);
            }

            vec32 = vec33;
            blockPos = BlockPos.containing(vec32);
            if (!((BlockPos) this.path.get(this.path.size() - 1)).equals(blockPos)) {
                this.path.add(blockPos);
            }

            i = (i - 0.08) * 0.98;
            g *= 0.91;
            h *= 0.91;
        }

        return blockPos;
    }

    private BlockPos reachableWebPos(Minecraft minecraft) {
        if (this.webPos != null && this.findClick(minecraft, this.webPos) != null) {
            return this.webPos;
        }

        for (int i = this.path.size() - 1; i >= 0; i--) {
            BlockPos blockPos = (BlockPos) this.path.get(i);
            if (minecraft.level.getBlockState(blockPos).canBeReplaced()
                    && this.findClick(minecraft, blockPos) != null) {
                return blockPos;
            }
        }

        BlockPos blockPos1 = this.target.blockPosition();
        return minecraft.level.getBlockState(blockPos1).canBeReplaced()
                        && this.findClick(minecraft, blockPos1) != null
                ? blockPos1
                : null;
    }

    private static boolean solid(Minecraft minecraft, BlockPos blockPos) {
        BlockState blockState = minecraft.level.getBlockState(blockPos);
        return !blockState.getCollisionShape(minecraft.level, blockPos).isEmpty();
    }

    private BlockHitResult findClick(Minecraft minecraft, BlockPos blockPos) {
        Vec3 vec3 = minecraft.player.getEyePosition();
        double d = Reach.vanillaBlockReach(minecraft.player) - 0.2;
        BlockHitResult blockHitResult = null;
        double e = Double.MAX_VALUE;
        float f = this.aiming ? this.aimYaw : minecraft.player.getYRot();
        float g = this.aiming ? this.aimPitch : minecraft.player.getXRot();

        for (Direction direction :
                new Direction[] {
                    Direction.DOWN,
                    Direction.NORTH,
                    Direction.SOUTH,
                    Direction.EAST,
                    Direction.WEST,
                    Direction.UP
                }) {
            BlockPos blockPos1 = blockPos.relative(direction);
            BlockState blockState = minecraft.level.getBlockState(blockPos1);
            if (!blockState.canBeReplaced()
                    && blockState.isCollisionShapeFullBlock(minecraft.level, blockPos1)) {
                Direction direction1 = direction.getOpposite();
                Vec3 vec31 =
                        Vec3.atCenterOf(blockPos1)
                                .add(
                                        direction1.getStepX() * 0.5,
                                        direction1.getStepY() * 0.5,
                                        direction1.getStepZ() * 0.5);
                Vec3 vec32 =
                        new Vec3(
                                direction1.getStepX(),
                                direction1.getStepY(),
                                direction1.getStepZ());
                if (!(vec3.subtract(vec31).dot(vec32) < 0.05) && !(vec3.distanceTo(vec31) > d)) {
                    Vec3 vec33 = vec31.add(vec31.subtract(vec3).normalize().scale(0.05));
                    BlockHitResult blockHitResult1 =
                            minecraft.level.clip(
                                    new ClipContext(
                                            vec3,
                                            vec33,
                                            Block.OUTLINE,
                                            Fluid.NONE,
                                            minecraft.player));
                    if (blockHitResult1.getType() == Type.BLOCK
                            && blockHitResult1.getBlockPos().equals(blockPos1)
                            && blockHitResult1.getDirection() == direction1) {
                        double[] h = RotationEngine.angles(vec3, vec31);
                        double i =
                                Math.abs(Mth.wrapDegrees((float) (h[0] - f))) + Math.abs(h[1] - g);
                        if (i < e) {
                            e = i;
                            blockHitResult =
                                    new BlockHitResult(vec31, direction1, blockPos1, false);
                        }
                    }
                }
            }
        }

        return blockHitResult;
    }

    private static BlockHitResult ray(Minecraft minecraft, float f, float g) {
        Vec3 vec3 = minecraft.player.getEyePosition();
        Vec3 vec31 =
                vec3.add(
                        AimAssist.getRotationVector(g, f)
                                .scale(Reach.vanillaBlockReach(minecraft.player)));
        BlockHitResult blockHitResult =
                minecraft.level.clip(
                        new ClipContext(vec3, vec31, Block.OUTLINE, Fluid.NONE, minecraft.player));
        return blockHitResult.getType() == Type.BLOCK ? blockHitResult : null;
    }

    private static boolean lookHits(Vec3 vec3, AABB aABB, float f, float g) {
        if (aABB.contains(vec3)) {
            return true;
        } else {
            Vec3 vec31 = vec3.add(AimAssist.getRotationVector(g, f).scale(3.95));
            Optional<Vec3> optional = aABB.clip(vec3, vec31);
            if (!optional.isEmpty() && !(vec3.distanceTo((Vec3) optional.get()) > 2.95)) {
                Minecraft minecraft = Minecraft.getInstance();
                return minecraft
                                .level
                                .clip(
                                        new ClipContext(
                                                vec3,
                                                (Vec3) optional.get(),
                                                Block.COLLIDER,
                                                Fluid.NONE,
                                                minecraft.player))
                                .getType()
                        == Type.MISS;
            } else {
                return false;
            }
        }
    }

    private static boolean visible(Minecraft minecraft, Vec3 vec3, LivingEntity livingEntity) {
        Vec3 vec31 = livingEntity.getBoundingBox().getCenter();
        return minecraft
                        .level
                        .clip(
                                new ClipContext(
                                        vec3, vec31, Block.COLLIDER, Fluid.NONE, minecraft.player))
                        .getType()
                == Type.MISS;
    }

    private static Vec3 closest(AABB aABB, Vec3 vec3) {
        return new Vec3(
                Nums.clamp(vec3.x, aABB.minX, aABB.maxX),
                Nums.clamp(vec3.y, aABB.minY, aABB.maxY),
                Nums.clamp(vec3.z, aABB.minZ, aABB.maxZ));
    }

    private int findSlot(Minecraft minecraft, boolean bl) {
        Inventory inventory = minecraft.player.getInventory();
        int i = InventoryHelper.getSelected(inventory);
        if (bl ? !inventory.getItem(i).is(ItemTags.AXES) : !inventory.getItem(i).is(Items.COBWEB)) {
            for (int j = 0; j < 9; j++) {
                if (bl
                        ? inventory.getItem(j).is(ItemTags.AXES)
                        : inventory.getItem(j).is(Items.COBWEB)) {
                    return j;
                }
            }

            return -1;
        } else {
            return i;
        }
    }

    private void swapTo(Minecraft minecraft, int i) {
        Inventory inventory = minecraft.player.getInventory();
        int j = InventoryHelper.getSelected(inventory);
        if (j != i) {
            if (this.savedSlot < 0) {
                this.savedSlot = j;
            }

            InventoryHelper.setSelected(inventory, i);
            this.heldSlot = i;
        }
    }

    private void setStage(StunWeb.Stage stage) {
        this.stage = stage;
        this.stageTick = this.ticks;
    }

    private void restoreSlot(Minecraft minecraft) {
        if (this.savedSlot >= 0
                && minecraft.player != null
                && (Boolean) this.getSetting("Swap Back", true)
                && InventoryHelper.getSelected(minecraft.player.getInventory()) == this.heldSlot) {
            InventoryHelper.setSelected(minecraft.player.getInventory(), this.savedSlot);
        }

        this.savedSlot = -1;
    }

    private void finish(Minecraft minecraft) {
        if (this.aiming && this.silent()) {
            AimAssist.clearSilentRotation();
        }

        this.aiming = false;
        this.haveSent = false;
        this.target = null;
        this.webPos = null;
        this.stage = StunWeb.Stage.IDLE;
    }

    private enum Stage {
        IDLE,
        STUN,
        WEB;

        private static StunWeb.Stage[] $values() {
            return new StunWeb.Stage[] {IDLE, STUN, WEB};
        }

    }
}
