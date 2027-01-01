package dev.clarity.modules.combat;

import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import dev.clarity.PerFrameEvents;
import dev.clarity.WorldRenderEvent;
import dev.clarity.compat.Swings;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.client.CustomRotations;
import dev.clarity.render.glow.GlowBoxes;
import dev.clarity.util.AccessorCompat;
import dev.clarity.util.Blast;
import dev.clarity.util.InventoryHelper;
import dev.clarity.util.PlaceArbiter;
import dev.clarity.util.RotationEngine;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResult.Success;
import net.minecraft.world.InteractionResult.SwingSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class AutoAnchor extends ModuleBase {
    private static final int VANILLA_RMB_COOLDOWN = 4;
    private static final double FACE_MARGIN = 0.05;
    private static final int STAGE_TIMEOUT_TICKS = 20;
    private static final float ANCHOR_EXPLOSION_POWER = 5.0F;
    private static final float SHIELD_WORTH = 2.0F;
    private static final Field RIGHT_CLICK_DELAY_FIELD = resolveRightClickDelayField();
    private AutoAnchor.Stage stage = AutoAnchor.Stage.IDLE;
    private BlockPos anchorPos = null;
    private BlockPos shieldPos = null;
    private int savedSlot = -1;
    private int heldSlot = -1;
    private int lastUse = -1000;
    private boolean frameRestore = false;
    private int ticks = 0;
    private int stageStart = 0;
    private boolean aiming = false;
    private boolean aimSilent = true;
    private float aimYaw;
    private float aimPitch;
    private AutoAnchor.Click stageTarget = null;
    private BlockPos stageTargetIntent = null;
    private boolean stageTargetPlacing = false;
    private double mx;
    private double my;
    private double mz;
    private float markA = 0.0F;
    private boolean markInit = false;
    private long markSeenAt = 0L;
    private long lastRenderNs = 0L;

    private static Field resolveRightClickDelayField() {
        try {
            Field field = Minecraft.class.getDeclaredField("rightClickDelay");
            field.setAccessible(true);
            return field;
        } catch (NoSuchFieldException noSuchFieldException) {
            return null;
        }
    }

    public AutoAnchor() {
        super("Auto Anchor", "Combat");
        PerFrameEvents.register(this::onFrame);
        WorldRenderEvent.register(this::onWorldRender);
    }

    private void onFrame() {
        if (this.frameRestore) {
            this.frameRestore = false;
            this.restoreSlotNow(Minecraft.getInstance());
        }

        if (this.isEnabled() && this.aiming && this.aimSilent) {
            AimAssist.setSilentRotation(this.aimYaw, this.aimPitch);
        }
    }

    private void onWorldRender(PoseStack poseStack, float k) {
        if (this.isEnabled() && (Boolean) this.getSetting("Render", false)) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null && minecraft.level != null) {
                long l = System.currentTimeMillis();
                long m = System.nanoTime();
                float f =
                        this.lastRenderNs == 0L
                                ? 0.016F
                                : Math.min(0.1F, (float) (m - this.lastRenderNs) / 1.0E9F);
                this.lastRenderNs = m;
                int i =
                        ThemeColors.resolveRgb(
                                        this.getSetting("Render Color", "#b47cff"), 11828479, false)
                                & 16777215;
                int j =
                        ThemeColors.resolveRgb(
                                        this.getSetting("Shield Color", "#7aa8ff"), 8038655, true)
                                & 16777215;
                boolean bl = (Boolean) this.getSetting("Render Through Walls", false);
                boolean bl1 = (Boolean) this.getSetting("Slide", true);
                BlockPos blockPos = this.anchorPos;
                if (blockPos != null) {
                    this.markSeenAt = l;
                    if (!this.markInit || !bl1 || this.markA < 0.02F) {
                        this.mx = blockPos.getX();
                        this.my = blockPos.getY();
                        this.mz = blockPos.getZ();
                        this.markInit = true;
                    }
                }

                boolean bl2 = l - this.markSeenAt < 250L;
                this.markA += (bl2 ? 1.0F : -1.0F) * f / (bl2 ? 0.12F : 0.3F);
                this.markA = Math.max(0.0F, Math.min(1.0F, this.markA));
                if (blockPos != null && bl1) {
                    float g = 1.0F - (float) Math.exp(-f * 22.0F);
                    this.mx = this.mx + (blockPos.getX() - this.mx) * g;
                    this.my = this.my + (blockPos.getY() - this.my) * g;
                    this.mz = this.mz + (blockPos.getZ() - this.mz) * g;
                }

                if (this.markA > 0.01F && this.markInit) {
                    float h = this.markA * this.markA * (3.0F - 2.0F * this.markA);
                    GlowBoxes.begin();
                    double d = 0.004;
                    GlowBoxes.box(
                            this.mx - d,
                            this.my - d,
                            this.mz - d,
                            this.mx + 1.0 + d,
                            this.my + 1.0 + d,
                            this.mz + 1.0 + d,
                            i,
                            h * 0.85F,
                            bl);
                    if (this.shieldPos != null) {
                        BlockPos blockPos1 = this.shieldPos;
                        GlowBoxes.box(
                                blockPos1.getX() - d,
                                blockPos1.getY() - d,
                                blockPos1.getZ() - d,
                                blockPos1.getX() + 1 + d,
                                blockPos1.getY() + 1 + d,
                                blockPos1.getZ() + 1 + d,
                                j,
                                h * 0.7F,
                                bl);
                    }

                    GlowBoxes.draw(new GlowBoxes.Style(10.0F, 1.25F, 0.12F, true));
                }
            }
        } else {
            this.markInit = false;
            this.markA = 0.0F;
        }
    }

    @Override
    public void onDisable() {
        this.frameRestore = this.savedSlot >= 0;
        this.stopAim();
        this.resetState();
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null && minecraft.gameMode != null) {
            this.ticks++;
            if ((this.stage == AutoAnchor.Stage.IDLE || this.stage == AutoAnchor.Stage.DONE)
                    && this.savedSlot >= 0
                    && this.ticks > this.lastUse) {
                this.restoreSlotNow(minecraft);
            }

            if (minecraft.gui.screen() == null) {
                if (AnchorAura.owns()) {
                    if (this.stage != AutoAnchor.Stage.IDLE) {
                        this.abort(minecraft);
                    }
                } else {
                    this.tickManualMode(minecraft);
                }
            }
        }
    }

    private void tickManualMode(Minecraft minecraft) {
        boolean bl = minecraft.options.keyUse.isDown();
        if (this.stage == AutoAnchor.Stage.DONE) {
            this.suppressVanillaRmb(minecraft);
            if (!bl) {
                this.stopAim();
                this.resetState();
            }
        } else if (!bl) {
            if (this.stage != AutoAnchor.Stage.IDLE) {
                this.abort(minecraft);
            }
        } else {
            if (this.stage == AutoAnchor.Stage.IDLE) {
                BlockHitResult blockHitResult = crosshairBlock(minecraft);
                if (blockHitResult == null
                        || !isAnchor(minecraft, blockHitResult.getBlockPos())
                        || charge(minecraft, blockHitResult.getBlockPos()) != 0) {
                    return;
                }

                if (findSlot(minecraft, Items.GLOWSTONE) == -1) {
                    return;
                }

                this.anchorPos = blockHitResult.getBlockPos();
                this.setStage(AutoAnchor.Stage.CHARGE);
            }

            this.suppressVanillaRmb(minecraft);
            this.runStage(minecraft);
        }
    }

    private void runStage(Minecraft minecraft) {
        if (this.anchorPos == null) {
            this.abort(minecraft);
        } else {
            byte b = 20;
            if (this.ticks - this.stageStart > b) {
                this.abort(minecraft);
            } else {
                switch (this.stage) {
                    case CHARGE:
                        this.tickCharge(minecraft);
                        break;
                    case SHIELD:
                        this.tickShield(minecraft);
                        break;
                    case EXPLODE:
                        this.tickExplode(minecraft);
                }
            }
        }
    }

    private void tickCharge(Minecraft minecraft) {
        if (!isAnchor(minecraft, this.anchorPos)) {
            this.abort(minecraft);
        } else if (charge(minecraft, this.anchorPos) > 0) {
            this.onCharged(minecraft);
        } else {
            int i = findSlot(minecraft, Items.GLOWSTONE);
            if (i == -1) {
                this.abort(minecraft);
            } else {
                boolean bl = this.swapTo(minecraft, i);
                BlockHitResult blockHitResult;
                if (!this.aiming) {
                    blockHitResult = crosshairBlock(minecraft);
                    if (blockHitResult == null
                            || !blockHitResult.getBlockPos().equals(this.anchorPos)) {
                        return;
                    }
                } else {
                    AutoAnchor.Click click =
                            this.resolveTarget(minecraft, this.anchorPos, false, null);
                    if (click == null) {
                        this.abort(minecraft);
                        return;
                    }

                    blockHitResult = this.aimAndRay(minecraft, click, true);
                    if (blockHitResult == null
                            || !blockHitResult.getBlockPos().equals(this.anchorPos)) {
                        return;
                    }
                }

                if (bl && minecraft.player.getMainHandItem().is(Items.GLOWSTONE)) {
                    if (this.useItemOn(minecraft, blockHitResult).consumesAction()) {
                        this.onCharged(minecraft);
                    }
                }
            }
        }
    }

    private void onCharged(Minecraft minecraft) {
        if ("Safe".equals(this.getSetting("Anchor Mode", "Normal")) && this.pickShield(minecraft)) {
            this.setStage(AutoAnchor.Stage.SHIELD);
        } else {
            this.setStageKeepTarget(AutoAnchor.Stage.EXPLODE);
        }
    }

    private float selfDamage(Minecraft minecraft, double d) {
        Vec3 vec3 = Vec3.atCenterOf(this.anchorPos);
        return Blast.damage(
                minecraft, minecraft.player, Blast.raw(vec3, 5.0F, minecraft.player.position(), d));
    }

    private double selfExposure(Minecraft minecraft, BlockPos blockPos) {
        Vec3 vec3 = Vec3.atCenterOf(this.anchorPos);
        return minecraft.player.position().distanceTo(vec3) > 10.0
                ? 0.0
                : Blast.exposure(
                        minecraft.level,
                        vec3,
                        minecraft.player.getBoundingBox(),
                        minecraft.player,
                        this.anchorPos,
                        blockPos);
    }

    private void tickShield(Minecraft minecraft) {
        if (this.shieldPos != null
                && minecraft.level.getBlockState(this.shieldPos).canBeReplaced()) {
            int i = findSlot(minecraft, Items.GLOWSTONE);
            if (i == -1) {
                this.setStage(AutoAnchor.Stage.EXPLODE);
            } else {
                AutoAnchor.Click click =
                        this.resolveTarget(minecraft, this.shieldPos, true, this.anchorPos);
                if (click == null) {
                    this.setStage(AutoAnchor.Stage.EXPLODE);
                } else {
                    boolean bl = this.swapTo(minecraft, i);
                    BlockHitResult blockHitResult = this.aimAndRay(minecraft, click, true);
                    if (bl && blockHitResult != null && matches(blockHitResult, click.hit())) {
                        if (this.useItemOn(minecraft, blockHitResult).consumesAction()) {
                            this.setStage(AutoAnchor.Stage.EXPLODE);
                        }
                    }
                }
            }
        } else {
            this.setStage(AutoAnchor.Stage.EXPLODE);
        }
    }

    private void tickExplode(Minecraft minecraft) {
        if (isAnchor(minecraft, this.anchorPos) && charge(minecraft, this.anchorPos) != 0) {
            int i = AnchorAura.blastSlot(minecraft, this.savedSlot);
            if (i == -1) {
                this.abort(minecraft);
            } else {
                boolean bl = this.swapTo(minecraft, i);
                BlockHitResult blockHitResult;
                if (!this.aiming) {
                    blockHitResult = crosshairBlock(minecraft);
                    if (blockHitResult == null
                            || !blockHitResult.getBlockPos().equals(this.anchorPos)) {
                        return;
                    }
                } else {
                    AutoAnchor.Click click =
                            this.resolveTarget(minecraft, this.anchorPos, false, null);
                    if (click == null) {
                        this.abort(minecraft);
                        return;
                    }

                    blockHitResult = this.aimAndRay(minecraft, click, this.aimSilent);
                    if (blockHitResult == null
                            || !blockHitResult.getBlockPos().equals(this.anchorPos)) {
                        return;
                    }
                }

                if (bl && !minecraft.player.getMainHandItem().is(Items.GLOWSTONE)) {
                    if (this.useItemOn(minecraft, blockHitResult).consumesAction()) {
                        this.finish(minecraft);
                    }
                }
            }
        } else {
            this.finish(minecraft);
        }
    }

    private float[] currentAim(Minecraft minecraft) {
        if (this.aiming) {
            return new float[] {this.aimYaw, this.aimPitch};
        } else {
            return KillAura.isActive()
                    ? new float[] {AimAssist.getSilentServerYaw(), AimAssist.getSilentServerPitch()}
                    : new float[] {minecraft.player.getYRot(), minecraft.player.getXRot()};
        }
    }

    private void finish(Minecraft minecraft) {
        this.stopAim();
        this.stage = AutoAnchor.Stage.DONE;
    }

    private void abort(Minecraft minecraft) {
        this.stopAim();
        this.resetState();
    }

    private void setStage(AutoAnchor.Stage stage) {
        this.stage = stage;
        this.stageStart = this.ticks;
        this.stageTarget = null;
        this.stageTargetIntent = null;
        this.stageTargetPlacing = false;
    }

    private void setStageKeepTarget(AutoAnchor.Stage stage) {
        this.stage = stage;
        this.stageStart = this.ticks;
    }

    private BlockHitResult aimAndRay(Minecraft minecraft, AutoAnchor.Click click, boolean bl) {
        float[] f = null;
        if (this.aiming && this.aimSilent == bl) {
            f =
                    bl
                            ? new float[] {this.aimYaw, this.aimPitch}
                            : new float[] {minecraft.player.getYRot(), minecraft.player.getXRot()};
        }

        float g;
        float h;
        if (this.aiming && this.aimSilent == bl) {
            g = this.aimYaw;
            h = this.aimPitch;
        } else if (bl && KillAura.isActive()) {
            g = AimAssist.getSilentServerYaw();
            h = AimAssist.getSilentServerPitch();
        } else {
            g = minecraft.player.getYRot();
            h = minecraft.player.getXRot();
        }

        float i = Math.max(1.0F, (Float) this.getSetting("Rotation Speed", 180.0F));
        float j = step(g, click.yaw(), i);
        float k = Math.max(-90.0F, Math.min(90.0F, step(h, click.pitch(), i)));
        float[] l =
                CustomRotations.shapeBox(
                        this,
                        g,
                        h,
                        minecraft.player.getEyePosition(),
                        RotationEngine.faceBox(
                                click.hit().getBlockPos(), click.hit().getDirection()),
                        click.hit().getLocation(),
                        j,
                        k);
        float m = l[0];
        float n = Math.max(-90.0F, Math.min(90.0F, l[1]));
        if (this.aiming && this.aimSilent && !bl) {
            AimAssist.clearSilentRotation();
        }

        this.aiming = true;
        this.aimSilent = bl;
        this.aimYaw = m;
        this.aimPitch = n;
        if (bl) {
            AimAssist.setSilentRotation(m, n);
        } else {
            minecraft.player.setYRot(m);
            minecraft.player.setXRot(n);
        }

        return f == null ? null : rayFrom(minecraft, f[0], f[1]);
    }

    private void stopAim() {
        if (this.aiming && this.aimSilent) {
            AimAssist.clearSilentRotation();
        }

        this.aiming = false;
    }

    private static float step(float f, float g, float h) {
        float i = wrapDegrees(g - f);
        return Math.abs(i) <= h ? f + i : f + Math.signum(i) * h;
    }

    private static boolean matches(BlockHitResult blockHitResult, BlockHitResult blockHitResult1) {
        return blockHitResult.getBlockPos().equals(blockHitResult1.getBlockPos())
                && blockHitResult.getDirection() == blockHitResult1.getDirection();
    }

    private static BlockHitResult rayFrom(Minecraft minecraft, float f, float g) {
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

    private AutoAnchor.Click resolveTarget(
            Minecraft minecraft, BlockPos blockPos, boolean bl, BlockPos blockPos1) {
        if (this.stageTarget != null
                && blockPos.equals(this.stageTargetIntent)
                && this.stageTargetPlacing == bl
                && this.isCachedTargetStillValid(minecraft, this.stageTarget, blockPos, bl)) {
            return refreshAngles(minecraft, this.stageTarget);
        }

        float[] f = this.currentAim(minecraft);
        AutoAnchor.Click click =
                bl
                        ? this.findPlacement(minecraft, blockPos, blockPos1, f[0], f[1])
                        : this.findAnchorClick(minecraft, blockPos, f[0], f[1]);
        if (click == null) {
            return null;
        }

        this.stageTarget = click;
        this.stageTargetIntent = blockPos;
        this.stageTargetPlacing = bl;
        return click;
    }

    private boolean isCachedTargetStillValid(
            Minecraft minecraft, AutoAnchor.Click click, BlockPos blockPos, boolean bl) {
        Vec3 vec3 = minecraft.player.getEyePosition();
        if (vec3.distanceToSqr(click.hit().getLocation())
                > sq(Reach.vanillaBlockReach(minecraft.player))) {
            return false;
        }

        if (bl) {
            if (!minecraft.level.getBlockState(blockPos).canBeReplaced()) {
                return false;
            }

            BlockState blockState = minecraft.level.getBlockState(click.hit().getBlockPos());
            if (blockState.canBeReplaced() || !blockState.isSolid()) {
                return false;
            }
        } else if (!minecraft.level.getBlockState(blockPos).is(Blocks.RESPAWN_ANCHOR)) {
            return false;
        }

        Direction direction = click.hit().getDirection();
        Vec3 vec31 = new Vec3(direction.getStepX(), direction.getStepY(), direction.getStepZ());
        return !(vec3.subtract(click.hit().getLocation()).dot(vec31) < 0.05);
    }

    private static AutoAnchor.Click refreshAngles(Minecraft minecraft, AutoAnchor.Click click) {
        float[] f = lookAngles(minecraft.player.getEyePosition(), click.hit().getLocation());
        return new AutoAnchor.Click(click.hit(), f[0], f[1]);
    }

    private AutoAnchor.Click findPlacement(
            Minecraft minecraft, BlockPos blockPos, BlockPos blockPos1, float f, float g) {
        Vec3 vec3 = minecraft.player.getEyePosition();
        double d = sq(Reach.vanillaBlockReach(minecraft.player));
        AutoAnchor.Click click = null;
        double e = Double.MAX_VALUE;

        for (Direction direction : Direction.values()) {
            BlockPos blockPos2 = blockPos.relative(direction);
            if (!blockPos2.equals(blockPos1)) {
                BlockState blockState = minecraft.level.getBlockState(blockPos2);
                if (blockState.isSolid()
                        && !blockState.canBeReplaced()
                        && !blockState.hasBlockEntity()
                        && !blockState.is(Blocks.RESPAWN_ANCHOR)
                        && blockState.isCollisionShapeFullBlock(minecraft.level, blockPos2)) {
                    Direction direction1 = direction.getOpposite();
                    AutoAnchor.Click click1 =
                            this.bestVisiblePoint(minecraft, vec3, d, blockPos2, direction1, f, g);
                    if (click1 != null) {
                        double h =
                                angleCost(click1, f, g)
                                        + vec3.distanceToSqr(click1.hit().getLocation()) * 0.01;
                        if (h < e) {
                            e = h;
                            click = click1;
                        }
                    }
                }
            }
        }

        return click;
    }

    private AutoAnchor.Click findAnchorClick(
            Minecraft minecraft, BlockPos blockPos, float f, float g) {
        Vec3 vec3 = minecraft.player.getEyePosition();
        double d = sq(Reach.vanillaBlockReach(minecraft.player));
        AutoAnchor.Click click = null;
        double e = Double.MAX_VALUE;

        for (Direction direction : Direction.values()) {
            AutoAnchor.Click click1 =
                    this.bestVisiblePoint(minecraft, vec3, d, blockPos, direction, f, g);
            if (click1 != null) {
                double h = angleCost(click1, f, g);
                if (h < e) {
                    e = h;
                    click = click1;
                }
            }
        }

        return click;
    }

    private AutoAnchor.Click bestVisiblePoint(
            Minecraft minecraft,
            Vec3 vec3,
            double d,
            BlockPos blockPos,
            Direction direction,
            float g,
            float h) {
        Vec3 vec31 = new Vec3(direction.getStepX(), direction.getStepY(), direction.getStepZ());
        Vec3 vec32 = Vec3.atCenterOf(blockPos).add(vec31.scale(0.5));
        if (vec3.subtract(vec32).dot(vec31) < 0.05) {
            return null;
        }

        for (Vec3 vec33 : facePoints(vec32, direction)) {
            if (!(vec3.distanceToSqr(vec33) > d)) {
                Vec3 vec34 = vec33.add(vec33.subtract(vec3).normalize().scale(0.05));
                BlockHitResult blockHitResult =
                        minecraft.level.clip(
                                new ClipContext(
                                        vec3, vec34, Block.OUTLINE, Fluid.NONE, minecraft.player));
                if (blockHitResult.getType() == Type.BLOCK
                        && blockHitResult.getBlockPos().equals(blockPos)
                        && blockHitResult.getDirection() == direction) {
                    float[] f = lookAngles(vec3, vec33);
                    return new AutoAnchor.Click(
                            new BlockHitResult(vec33, direction, blockPos, false), f[0], f[1]);
                }
            }
        }

        return null;
    }

    private static List<Vec3> facePoints(Vec3 vec3, Direction direction) {
        ArrayList<Vec3> arrayList = new ArrayList<>(5);
        double[][] d =
                new double[][] {{0.0, 0.0}, {-0.3, 0.0}, {0.3, 0.0}, {0.0, -0.3}, {0.0, 0.3}};

        for (double[] e : d) {
            arrayList.add(
                    switch (direction.getAxis()) {
                        case X -> vec3.add(0.0, e[0], e[1]);
                        case Y -> vec3.add(e[0], 0.0, e[1]);
                        case Z -> vec3.add(e[0], e[1], 0.0);
                        default -> throw new MatchException(null, null);
                    });
        }

        return arrayList;
    }

    private static double angleCost(AutoAnchor.Click click, float f, float g) {
        return Math.abs(wrapDegrees(click.yaw() - f)) + Math.abs(click.pitch() - g);
    }

    private boolean pickShield(Minecraft minecraft) {
        this.shieldPos = null;
        AABB aABB = minecraft.player.getBoundingBox();
        float[] f = this.currentAim(minecraft);
        AutoAnchor.Click click = this.findAnchorClick(minecraft, this.anchorPos, f[0], f[1]);
        float g = click != null ? click.yaw() : f[0];
        float h = click != null ? click.pitch() : f[1];
        double d = this.selfExposure(minecraft, null);
        if (d <= 0.0) {
            return false;
        }

        double e = d;
        double i = Double.MAX_VALUE;

        for (int j = -1; j <= 1; j++) {
            for (int k = -1; k <= 1; k++) {
                for (int l = -1; l <= 1; l++) {
                    if (j != 0 || k != 0 || l != 0) {
                        BlockPos blockPos = this.anchorPos.offset(j, k, l);
                        if (minecraft.level.getBlockState(blockPos).canBeReplaced()
                                && !aABB.intersects(new AABB(blockPos))) {
                            double m = this.selfExposure(minecraft, blockPos);
                            if (!(m > e + 1.0E-6)) {
                                AutoAnchor.Click click1 =
                                        this.findPlacement(
                                                minecraft, blockPos, this.anchorPos, f[0], f[1]);
                                if (click1 != null) {
                                    double n =
                                            angleCost(click1, f[0], f[1]) + angleCost(click1, g, h);
                                    if (m < e - 1.0E-6 || n < i) {
                                        e = m;
                                        i = n;
                                        this.shieldPos = blockPos;
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        return this.shieldPos != null
                && this.selfDamage(minecraft, d) - this.selfDamage(minecraft, e) >= 2.0F;
    }

    private InteractionResult useItemOn(Minecraft minecraft, BlockHitResult blockHitResult) {
        if (!PlaceArbiter.tryPlace()) {
            return InteractionResult.PASS;
        }

        this.lastUse = this.ticks;
        InteractionResult interactionResult =
                minecraft.gameMode.useItemOn(
                        minecraft.player, InteractionHand.MAIN_HAND, blockHitResult);
        if (interactionResult.consumesAction()) {
            if (interactionResult instanceof Success success
                    && success.swingSource() == SwingSource.PREDICTED) {
                Swings.use(minecraft.player, InteractionHand.MAIN_HAND);
            }

            this.setRightClickDelay(minecraft, 4);
        }

        return interactionResult;
    }

    private void suppressVanillaRmb(Minecraft minecraft) {
        AccessorCompat.setClickCount(minecraft.options.keyUse, 0);
        this.setRightClickDelay(minecraft, 4);
    }

    private void setRightClickDelay(Minecraft minecraft, int i) {
        if (RIGHT_CLICK_DELAY_FIELD != null) {
            try {
                RIGHT_CLICK_DELAY_FIELD.setInt(minecraft, i);
            } catch (IllegalAccessException illegalAccessException) {
            }
        }
    }

    private static BlockHitResult crosshairBlock(Minecraft minecraft) {
        return minecraft.hitResult instanceof BlockHitResult blockHitResult
                        && blockHitResult.getType() == Type.BLOCK
                ? blockHitResult
                : null;
    }

    private static boolean isAnchor(Minecraft minecraft, BlockPos blockPos) {
        return blockPos != null
                && minecraft.level.getBlockState(blockPos).is(Blocks.RESPAWN_ANCHOR);
    }

    private static int charge(Minecraft minecraft, BlockPos blockPos) {
        return !isAnchor(minecraft, blockPos)
                ? 0
                : (Integer)
                        minecraft.level.getBlockState(blockPos).getValue(RespawnAnchorBlock.CHARGE);
    }

    private void resetState() {
        this.stage = AutoAnchor.Stage.IDLE;
        this.anchorPos = null;
        this.shieldPos = null;
        this.stageTarget = null;
        this.stageTargetIntent = null;
        this.stageTargetPlacing = false;
        this.stageStart = this.ticks;
    }

    private void restoreSlotNow(Minecraft minecraft) {
        if (this.savedSlot >= 0 && minecraft.player != null) {
            Inventory inventory = minecraft.player.getInventory();
            if (InventoryHelper.getSelected(inventory) == this.heldSlot) {
                InventoryHelper.setSelected(inventory, this.savedSlot);
            }
        }

        this.savedSlot = -1;
        this.heldSlot = -1;
    }

    private static int findSlot(Minecraft minecraft, Item item) {
        Inventory inventory = minecraft.player.getInventory();
        int i = InventoryHelper.getSelected(inventory);
        if (inventory.getItem(i).is(item)) {
            return i;
        }

        for (int j = 0; j < 9; j++) {
            if (inventory.getItem(j).is(item)) {
                return j;
            }
        }

        return -1;
    }

    private boolean swapTo(Minecraft minecraft, int i) {
        Inventory inventory = minecraft.player.getInventory();
        int j = InventoryHelper.getSelected(inventory);
        if (j == i) {
            return this.ticks > this.lastUse;
        }

        if (this.ticks > this.lastUse && !PlaceArbiter.used()) {
            if (this.savedSlot == -1) {
                this.savedSlot = j;
            }

            InventoryHelper.setSelected(inventory, i);
            this.heldSlot = i;
            if (i == this.savedSlot) {
                this.savedSlot = -1;
            }

            return true;
        } else {
            return false;
        }
    }

    private static float[] lookAngles(Vec3 vec3, Vec3 vec31) {
        Vec3 vec32 = vec31.subtract(vec3);
        double d = Math.sqrt(vec32.x * vec32.x + vec32.z * vec32.z);
        return new float[] {
            (float) (Math.atan2(vec32.x * -1.0, vec32.z) * 180.0 / Math.PI),
            (float) (Math.atan2(vec32.y, d) * -1.0 * 180.0 / Math.PI)
        };
    }

    private static float wrapDegrees(float f) {
        f %= 360.0F;
        if (f >= 180.0F) {
            f -= 360.0F;
        }

        if (f < -180.0F) {
            f += 360.0F;
        }

        return f;
    }

    private static double sq(double d) {
        return d * d;
    }

    private record Click(BlockHitResult hit, float yaw, float pitch) {}

    private enum Stage {
        IDLE,
        CHARGE,
        SHIELD,
        EXPLODE,
        DONE;

        private static AutoAnchor.Stage[] $values() {
            return new AutoAnchor.Stage[] {IDLE, CHARGE, SHIELD, EXPLODE, DONE};
        }

    }
}
