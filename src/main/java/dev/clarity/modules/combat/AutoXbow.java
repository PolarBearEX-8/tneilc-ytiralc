package dev.clarity.modules.combat;

import net.minecraft.world.entity.LivingEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import dev.clarity.PerFrameEvents;
import dev.clarity.PostPlayerTickEvents;
import dev.clarity.WorldRenderEvent;
import dev.clarity.compat.GLFW;
import dev.clarity.compat.Nums;
import dev.clarity.compat.Swings;
import dev.clarity.keybind.KeybindHandler;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.client.CustomRotations;
import dev.clarity.modules.utility.Targets;
import dev.clarity.modules.visual.Notifications;
import dev.clarity.render.glow.GlowBoxes;
import dev.clarity.util.ClarityRenderUtils;
import dev.clarity.util.InventoryHelper;
import dev.clarity.util.PlaceArbiter;
import dev.clarity.util.RotationGcd;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class AutoXbow extends ModuleBase {
    private static final int STAGE_TIMEOUT = 40;
    private static final int JOB_TIMEOUT = 240;
    private static final int SHOOT_TIMEOUT = 100;
    private static final int CART_WAIT = 30;
    private static final double FACE_MARGIN = 0.05;
    private static final double ARROW_SPEED = 3.15;
    private static final Item[] RAILS =
            new Item[] {Items.RAIL, Items.POWERED_RAIL, Items.DETECTOR_RAIL, Items.ACTIVATOR_RAIL};
    private static final Direction[] HORIZONTAL =
            new Direction[] {Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};
    private static final Field RIGHT_CLICK_DELAY_FIELD;
    private final Random rng = new Random();
    private String shotWhy = "";
    private String bestWhy = "";
    private String fireWhy = "";
    private String fireDiag = "";
    private AutoXbow.Stage stage = AutoXbow.Stage.IDLE;
    private BlockPos railPos = null;
    private BlockPos firePos = null;
    private BlockPos slabPos = null;
    private int ticks = 0;
    private int jobStart = 0;
    private int stageStart = 0;
    private long actAfterMs = 0L;
    private long cooldownUntil = 0L;
    private final ArrayDeque<AutoXbow.RailCand> cands = new ArrayDeque<>();
    private int lastUseTick = -100;
    private boolean bindWasDown = false;
    private int savedSlot = -1;
    private int lastSetSlot = -1;
    private long swapBackAt = 0L;
    private boolean aiming = false;
    private boolean aimSilent = true;
    private float aimYaw;
    private float aimPitch;
    private boolean haveSent = false;
    private float sentYaw;
    private float sentPitch;
    private int aimStable = 0;

    private boolean no(String string) {
        this.shotWhy = string;
        return false;
    }

    public AutoXbow() {
        super("Auto Xbow", "Combat");
        PerFrameEvents.register(this::onFrame);
        PostPlayerTickEvents.register(this::onPostTick);
        WorldRenderEvent.register(this::onWorldRender);
    }

    private boolean bindMode() {
        return "Bind".equals(this.getSetting("Mode", "Rail"));
    }

    private boolean silent() {
        return (Boolean) this.getSetting("Silent Rotations", true);
    }

    private boolean safe() {
        return (Boolean) this.getSetting("Safe", false);
    }

    private boolean autoAim() {
        return this.bindMode() && (Boolean) this.getSetting("Auto Aim", false);
    }

    private int shotHold() {
        return Nums.clamp((Integer) this.getSetting("Shot Hold", 2), 0, 6);
    }

    @Override
    public void onEnable() {
        this.hardReset();
        Minecraft minecraft = Minecraft.getInstance();
        this.bindWasDown =
                minecraft.getWindow() != null
                        && isBindDown(minecraft, (String) this.getSetting("Bind", "NONE"));
    }

    @Override
    public void onDisable() {
        Minecraft minecraft = Minecraft.getInstance();
        this.restoreSlot(minecraft);
        this.stopAim();
        this.hardReset();
    }

    private void hardReset() {
        this.stage = AutoXbow.Stage.IDLE;
        this.railPos = null;
        this.firePos = null;
        this.slabPos = null;
        this.cands.clear();
        this.actAfterMs = 0L;
        this.swapBackAt = 0L;
    }

    private void onFrame() {
        if (this.isEnabled() && this.aiming && this.aimSilent) {
            AimAssist.setSilentRotation(this.aimYaw, this.aimPitch);
        }
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null && minecraft.gameMode != null) {
            this.ticks++;
            long l = System.currentTimeMillis();
            Inventory inventory = minecraft.player.getInventory();
            if (this.lastSetSlot != -1
                    && InventoryHelper.getSelected(inventory) != this.lastSetSlot) {
                this.lastSetSlot = -1;
                this.savedSlot = -1;
                this.swapBackAt = 0L;
                if (this.stage != AutoXbow.Stage.IDLE) {
                    this.finish(l);
                    return;
                }
            }

            boolean bl = isBindDown(minecraft, (String) this.getSetting("Bind", "NONE"));
            boolean bl1 = bl && !this.bindWasDown;
            this.bindWasDown = bl;
            if (this.stage == AutoXbow.Stage.IDLE) {
                if (this.swapBackAt > 0L && l >= this.swapBackAt) {
                    this.restoreSlot(minecraft);
                }

                if (minecraft.gui.screen() == null && l >= this.cooldownUntil) {
                    if (this.bindMode()) {
                        this.cands.clear();
                        if (bl1) {
                            this.startBind(minecraft, l);
                        }
                    } else {
                        this.trackRails(minecraft, l);
                    }
                } else {
                    this.cands.clear();
                }
            } else {
                LocalPlayer localPlayer = minecraft.player;
                if (minecraft.gui.screen() == null
                        && localPlayer.isAlive()
                        && !localPlayer.isSpectator()) {
                    if (this.ticks - this.jobStart <= 240
                            && this.ticks - this.stageStart
                                    <= (this.stage == AutoXbow.Stage.SHOOT ? 100 : 40)) {
                        setRightClickDelay(minecraft, 4);
                        if (!localPlayer.isUsingItem()) {
                            if (l >= this.actAfterMs) {
                                switch (this.stage) {
                                    case RAIL:
                                        this.planRail(minecraft, l);
                                        break;
                                    case CART:
                                        this.planCart(minecraft, l);
                                        break;
                                    case FIRE:
                                        this.planFire(minecraft, l);
                                        break;
                                    case SLAB:
                                        this.planSlab(minecraft, l);
                                        break;
                                    case SHOOT:
                                        this.planShoot(minecraft, l);
                                }
                            }
                        }
                    } else {
                        this.timedOut();
                        this.finish(l);
                    }
                } else {
                    this.finish(l);
                }
            }
        } else {
            this.hardReset();
        }
    }

    private void trackRails(Minecraft minecraft, long l) {
        if (minecraft.options.keyUse.isDown()) {
            this.lastUseTick = this.ticks;
        }

        Iterator<AutoXbow.RailCand> iterator = this.cands.iterator();

        while (iterator.hasNext()) {
            AutoXbow.RailCand railCand = (AutoXbow.RailCand) iterator.next();
            if (this.ticks - railCand.tick() > 4) {
                iterator.remove();
            } else if (railCand.tick() < this.ticks
                    && !railCand.wasRail()
                    && this.lastUseTick >= railCand.tick()
                    && isRail(minecraft, railCand.pos())) {
                this.cands.clear();
                this.startJob(minecraft, l, railCand.pos(), true, false);
                return;
            }
        }

        if (isRailItem(minecraft.player.getMainHandItem())
                && minecraft.hitResult instanceof BlockHitResult blockHitResult
                && blockHitResult.getType() == Type.BLOCK) {
            BlockPos blockPos1 = blockHitResult.getBlockPos();
            BlockPos blockPos =
                    minecraft.level.getBlockState(blockPos1).canBeReplaced()
                            ? blockPos1
                            : blockPos1.relative(blockHitResult.getDirection());
            this.cands.addLast(
                    new AutoXbow.RailCand(blockPos, isRail(minecraft, blockPos), this.ticks));

            while (this.cands.size() > 6) {
                this.cands.removeFirst();
            }
        }
    }

    private void startBind(Minecraft minecraft, long l) {
        if (this.autoAim()) {
            this.startAuto(minecraft, l);
        } else if (minecraft.hitResult instanceof BlockHitResult blockHitResult
                && blockHitResult.getType() == Type.BLOCK) {
            BlockPos blockPos1 = blockHitResult.getBlockPos();
            if (isRail(minecraft, blockPos1)) {
                this.startJob(minecraft, l, blockPos1, true, true);
            } else {
                BlockPos blockPos =
                        minecraft.level.getBlockState(blockPos1).canBeReplaced()
                                ? blockPos1
                                : blockPos1.relative(blockHitResult.getDirection());
                this.startJob(minecraft, l, blockPos, isRail(minecraft, blockPos), true);
            }
        } else {
            note("Look at a block to place the rail on");
        }
    }

    private void startAuto(Minecraft minecraft, long l) {
        LocalPlayer localPlayer = minecraft.player;
        Vec3 vec3 = this.autoTarget(minecraft);
        Vec3 vec31 = localPlayer.getEyePosition();
        double d = sq(Reach.vanillaBlockReach(localPlayer));
        BlockPos blockPos = localPlayer.blockPosition();
        ArrayList<AutoXbow.Spot> arrayList = new ArrayList<>();

        for (int i = -6; i <= 6; i++) {
            for (int j = -6; j <= 6; j++) {
                for (int k = -2; k <= 2; k++) {
                    BlockPos blockPos1 = blockPos.offset(i, k, j);
                    Vec3 vec32 = Vec3.atCenterOf(blockPos1);
                    if (!(Math.hypot(vec32.x - vec31.x, vec32.z - vec31.z) < 1.5)
                            && !(vec31.distanceToSqr(vec32) > d)) {
                        boolean bl = isRail(minecraft, blockPos1);
                        if (bl
                                ? this.railClick(minecraft, blockPos1) != null
                                : this.validRailSpot(minecraft, blockPos1)
                                        && this.findPlacement(minecraft, blockPos1) != null) {
                            arrayList.add(
                                    new AutoXbow.Spot(
                                            blockPos1, vec32.distanceTo(vec3) - (bl ? 0.5 : 0.0)));
                        }
                    }
                }
            }
        }

        if (arrayList.isEmpty()) {
            note("Auto Aim: no rail spot in reach");
        } else {
            arrayList.sort((spot1, spot2) -> Double.compare(spot1.score(), spot2.score()));
            BlockPos blockPos3 = null;
            BlockPos blockPos4 = null;
            String string2 = "";
            int m = 0;

            for (AutoXbow.Spot spot : (Iterable<AutoXbow.Spot>) arrayList) {
                if (m++ >= 10) {
                    break;
                }

                BlockPos blockPos2 = this.chooseFire(minecraft, spot.pos());
                if (blockPos2 == null) {
                    string2 = this.fireDiag;
                } else {
                    if (!this.safe() || this.chooseSlab(minecraft, blockPos2, spot.pos()) != null) {
                        blockPos3 = spot.pos();
                        break;
                    }

                    if (blockPos4 == null) {
                        blockPos4 = spot.pos();
                    }
                }
            }

            if (blockPos3 == null) {
                blockPos3 = blockPos4;
            }

            if (blockPos3 == null) {
                String string3;
                if (string2.isEmpty()) {
                    string3 = "";
                } else {
                    String string = String.valueOf(string2);
                    string3 = " - " + string;
                }

                String string1 = String.valueOf(string3);
                note("Auto Aim: no spot works" + string1);
            } else {
                this.startJob(minecraft, l, blockPos3, isRail(minecraft, blockPos3), true);
            }
        }
    }

    private Vec3 autoTarget(Minecraft minecraft) {
        LocalPlayer localPlayer = minecraft.player;
        Entity entity = null;
        double d = 256.0;
        ArrayList<Entity> arrayList = new ArrayList<>();
        Targets.collect(
                minecraft,
                16.0,
                livingEntity -> livingEntity.isAlive() && !livingEntity.isSpectator(),
                arrayList);

        for (Entity entity1 : (Iterable<Entity>) arrayList) {
            double e = entity1.distanceToSqr(localPlayer);
            if (e < d) {
                d = e;
                entity = entity1;
            }
        }

        if (entity != null) {
            return entity.position();
        }

        Vec3 vec3 = AimAssist.getRotationVector(0.0F, localPlayer.getYRot());
        return localPlayer.position().add(vec3.x * 3.5, 0.0, vec3.z * 3.5);
    }

    private void startJob(Minecraft minecraft, long l, BlockPos blockPos, boolean bl, boolean bl1) {
        LocalPlayer localPlayer = minecraft.player;
        if (minecraft.gui.screen() == null
                && !localPlayer.isSpectator()
                && localPlayer.isAlive()
                && !localPlayer.isUsingItem()) {
            String string = null;
            if (findSlot(minecraft, Items.TNT_MINECART) < 0) {
                string = "No TNT minecart in your hotbar";
            } else if (findSlot(minecraft, Items.FLINT_AND_STEEL) < 0) {
                string = "No flint and steel in your hotbar";
            } else if (findLoadedCrossbow(minecraft) < 0) {
                string = "No loaded crossbow in your hotbar";
            } else if (!bl && findRailSlot(minecraft) < 0) {
                string = "No rails in your hotbar";
            }

            if (string != null) {
                if (bl1) {
                    note(string);
                }
            } else {
                if (!this.validRailSpot(minecraft, blockPos)) {
                    string = "Rail spot isn't valid or is out of reach";
                }

                if (string != null) {
                    if (bl1) {
                        note(string);
                    }
                } else {
                    this.railPos = blockPos;
                    this.firePos = null;
                    this.slabPos = null;
                    if (bl
                            ? this.railClick(minecraft, blockPos) != null
                            : this.findPlacement(minecraft, blockPos) != null) {
                        this.firePos = this.chooseFire(minecraft, blockPos);
                        if (this.firePos == null) {
                            String string1 = String.valueOf(this.fireDiag);
                            string = "No clear shot through fire: " + string1;
                        }
                    } else {
                        string = "Can't see a face to click for the rail";
                    }

                    if (string != null) {
                        this.railPos = null;
                        this.firePos = null;
                        if (bl1) {
                            note(string);
                        }
                    } else {
                        this.jobStart = this.ticks;
                        this.setStage(bl ? AutoXbow.Stage.CART : AutoXbow.Stage.RAIL);
                        this.actAfterMs = l;
                    }
                }
            }
        }
    }

    private void planRail(Minecraft minecraft, long l) {
        if (isRail(minecraft, this.railPos)) {
            this.advance(AutoXbow.Stage.CART, l, "Step Delay");
        } else {
            BlockState blockState = minecraft.level.getBlockState(this.railPos);
            if (blockState.canBeReplaced() && blockState.getFluidState().isEmpty()) {
                int i = findRailSlot(minecraft);
                if (i < 0) {
                    this.finish(l);
                } else if (this.ensureSelected(minecraft, i, l)) {
                    AutoXbow.Click click = this.findPlacement(minecraft, this.railPos);
                    if (click == null) {
                        this.finish(l);
                    } else {
                        if (this.blockStep(
                                minecraft,
                                click,
                                click.hit().getBlockPos(),
                                click.hit().getDirection())) {
                            this.advance(AutoXbow.Stage.CART, l, "Step Delay");
                        }
                    }
                }
            } else {
                this.finish(l);
            }
        }
    }

    private void planCart(Minecraft minecraft, long l) {
        if (!isRail(minecraft, this.railPos)) {
            this.finish(l);
        } else if (findCart(minecraft, this.railPos) != null) {
            this.advance(AutoXbow.Stage.FIRE, l, "Step Delay");
        } else {
            int i = findSlot(minecraft, Items.TNT_MINECART);
            if (i < 0) {
                this.finish(l);
            } else if (this.ensureSelected(minecraft, i, l)) {
                AutoXbow.Click click = this.railClick(minecraft, this.railPos);
                if (click == null) {
                    this.finish(l);
                } else {
                    if (this.blockStep(minecraft, click, this.railPos, null)) {
                        this.advance(AutoXbow.Stage.FIRE, l, "Step Delay");
                    }
                }
            }
        }
    }

    private void planFire(Minecraft minecraft, long l) {
        if (!isRail(minecraft, this.railPos)) {
            this.finish(l);
        } else {
            if (this.firePos == null || !this.firePlaceable(minecraft, this.firePos)) {
                this.firePos = this.chooseFire(minecraft, this.railPos);
                if (this.firePos == null) {
                    this.finish(l);
                    return;
                }
            }

            if (isFire(minecraft, this.firePos)) {
                this.afterFire(l);
            } else {
                int i = findSlot(minecraft, Items.FLINT_AND_STEEL);
                if (i < 0) {
                    this.finish(l);
                } else if (this.ensureSelected(minecraft, i, l)) {
                    AutoXbow.Click click = this.findPlacement(minecraft, this.firePos);
                    if (click == null) {
                        this.finish(l);
                    } else {
                        if (this.blockStep(
                                minecraft,
                                click,
                                click.hit().getBlockPos(),
                                click.hit().getDirection())) {
                            this.afterFire(l);
                        }
                    }
                }
            }
        }
    }

    private void afterFire(long l) {
        if (this.safe()) {
            this.advance(AutoXbow.Stage.SLAB, l, "Step Delay");
        } else {
            this.advance(AutoXbow.Stage.SHOOT, l, "Shot Delay");
        }
    }

    private void planSlab(Minecraft minecraft, long l) {
        if (!this.safe()) {
            this.advance(AutoXbow.Stage.SHOOT, l, "Shot Delay");
        } else {
            if (this.slabPos == null) {
                this.slabPos = this.chooseSlab(minecraft, this.firePos, this.railPos);
            }

            if (this.slabPos == null) {
                this.advance(AutoXbow.Stage.SHOOT, l, "Shot Delay");
            } else if (isSlab(minecraft, this.slabPos)) {
                this.advance(AutoXbow.Stage.SHOOT, l, "Shot Delay");
            } else if (!minecraft.level.getBlockState(this.slabPos).isAir()) {
                this.slabPos = null;
                this.advance(AutoXbow.Stage.SHOOT, l, "Shot Delay");
            } else {
                int i = findSlabSlot(minecraft);
                if (i < 0) {
                    this.advance(AutoXbow.Stage.SHOOT, l, "Shot Delay");
                } else if (this.ensureSelected(minecraft, i, l)) {
                    AutoXbow.Click click = this.topClick(minecraft, this.slabPos);
                    if (click == null) {
                        this.slabPos = null;
                        this.advance(AutoXbow.Stage.SHOOT, l, "Shot Delay");
                    } else {
                        if (this.blockStep(
                                minecraft, click, click.hit().getBlockPos(), Direction.UP)) {
                            this.advance(AutoXbow.Stage.SHOOT, l, "Shot Delay");
                        }
                    }
                }
            }
        }
    }

    private BlockPos chooseSlab(Minecraft minecraft, BlockPos blockPos, BlockPos blockPos1) {
        if (blockPos != null && blockPos1 != null && findSlabSlot(minecraft) >= 0) {
            int i = blockPos.getX() - blockPos1.getX();
            int j = blockPos.getZ() - blockPos1.getZ();
            BlockPos blockPos2 = blockPos.offset(i, 0, j);
            Vec3 vec3 = minecraft.player.getEyePosition();
            if ((vec3.x - (blockPos.getX() + 0.5)) * i + (vec3.z - (blockPos.getZ() + 0.5)) * j
                    <= 0.0) {
                return null;
            }

            if (minecraft.level.getBlockState(blockPos2).isAir()
                    && sturdyTop(minecraft, blockPos2.below())) {
                AABB aABB = slabBox(blockPos2);
                if (minecraft.player.getBoundingBox().intersects(aABB)) {
                    return null;
                }

                if (this.topClick(minecraft, blockPos2) == null) {
                    return null;
                }

                Entity entity = findCart(minecraft, blockPos1);
                return this.bestShot(
                                        minecraft,
                                        entity != null
                                                ? entity.getBoundingBox()
                                                : assumedCartBox(blockPos1),
                                        blockPos,
                                        entity,
                                        aABB)
                                != null
                        ? blockPos2
                        : null;
            } else {
                return null;
            }
        } else {
            return null;
        }
    }

    private static AABB slabBox(BlockPos blockPos) {
        return new AABB(
                blockPos.getX(),
                blockPos.getY(),
                blockPos.getZ(),
                blockPos.getX() + 1,
                blockPos.getY() + 0.5,
                blockPos.getZ() + 1);
    }

    private void planShoot(Minecraft minecraft, long l) {
        Entity entity = findCart(minecraft, this.railPos);
        if (entity == null) {
            if (this.ticks - this.stageStart > 30) {
                this.finish(l);
            }
        } else if (!isFire(minecraft, this.firePos)) {
            if (this.ticks - this.stageStart > 12) {
                this.finish(l);
            }
        } else {
            int i = findLoadedCrossbow(minecraft);
            if (i < 0) {
                this.finish(l);
            } else if (this.ensureSelected(minecraft, i, l)) {
                AABB aABB = entity.getBoundingBox();
                if (this.haveSent
                        && this.shotWorks(
                                minecraft,
                                this.sentYaw,
                                this.sentPitch,
                                this.firePos,
                                aABB,
                                entity,
                                null)) {
                    this.holdAim(minecraft);
                    if (this.aimStable >= this.shotHold()) {
                        this.fireShot(minecraft, l);
                    }
                } else {
                    AutoXbow.Shot shot = this.bestShot(minecraft, aABB, this.firePos, entity, null);
                    if (shot != null) {
                        this.rotateToward(minecraft, shot.yaw(), shot.pitch());
                    }
                }
            }
        }
    }

    private void fireShot(Minecraft minecraft, long l) {
        LocalPlayer localPlayer = minecraft.player;
        if (findLoadedCrossbow(minecraft)
                == InventoryHelper.getSelected(localPlayer.getInventory())) {
            float f = localPlayer.getYRot();
            float g = localPlayer.getXRot();
            localPlayer.setYRot(this.sentYaw);
            localPlayer.setXRot(this.sentPitch);

            InteractionResult interactionResult;
            try {
                interactionResult =
                        minecraft.gameMode.useItem(localPlayer, InteractionHand.MAIN_HAND);
            } finally {
                localPlayer.setYRot(f);
                localPlayer.setXRot(g);
            }

            if (interactionResult.consumesAction()) {
                this.finish(l);
            }
        }
    }

    private boolean blockStep(
            Minecraft minecraft, AutoXbow.Click click, BlockPos blockPos, Direction direction) {
        LocalPlayer localPlayer = minecraft.player;
        if (this.haveSent) {
            BlockHitResult blockHitResult =
                    lookHit(minecraft, localPlayer, this.sentYaw, this.sentPitch);
            if (blockHitResult != null
                    && blockHitResult.getBlockPos().equals(blockPos)
                    && (direction == null || blockHitResult.getDirection() == direction)) {
                this.holdAim(minecraft);
                return this.useOn(minecraft, blockHitResult);
            }
        }

        this.rotateToward(minecraft, click.yaw(), click.pitch());
        return false;
    }

    private void holdAim(Minecraft minecraft) {
        boolean bl = this.silent();
        if (this.aiming && this.aimSilent && !bl) {
            AimAssist.clearSilentRotation();
        }

        this.aiming = true;
        this.aimSilent = bl;
        this.aimYaw = this.sentYaw;
        this.aimPitch = this.sentPitch;
        if (bl) {
            AimAssist.setSilentRotation(this.sentYaw, this.sentPitch);
        } else {
            minecraft.player.setYRot(this.sentYaw);
            minecraft.player.setXRot(this.sentPitch);
        }
    }

    private void onPostTick() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer localPlayer = minecraft.player;
        if (localPlayer != null && this.isEnabled()) {
            float f = localPlayer.getYRot();
            float g = localPlayer.getXRot();
            if (this.haveSent
                    && Math.abs(Mth.wrapDegrees(f - this.sentYaw)) < 0.01F
                    && Math.abs(g - this.sentPitch) < 0.01F) {
                this.aimStable++;
            } else {
                this.aimStable = 0;
            }

            this.sentYaw = f;
            this.sentPitch = g;
            this.haveSent = true;
        } else {
            this.haveSent = false;
            this.aimStable = 0;
        }
    }

    private void timedOut() {
        String string =
                switch (this.stage) {
                    case RAIL, CART, FIRE, SLAB -> " - couldn't line up a click on the face";
                    case SHOOT -> {
                        String string1 =
                                String.valueOf(this.bestWhy.isEmpty() ? "no clear shot" : this.bestWhy);
                        yield " - " + string1;
                    }
                    default -> "";
                };
        String string4 = this.stage.name().toLowerCase();
        String string3 = String.valueOf(string);
        String string2 = String.valueOf(string4);
        note("Timed out at " + string2 + string3);
    }

    private void finish(long l) {
        this.stopAim();
        this.stage = AutoXbow.Stage.IDLE;
        this.railPos = null;
        this.firePos = null;
        this.slabPos = null;
        this.cands.clear();
        this.cooldownUntil = l + Math.max(0, (Integer) this.getSetting("Cooldown", 1000));
        if (this.savedSlot != -1 && (Boolean) this.getSetting("Swap Back", true)) {
            this.swapBackAt = l + this.randomMs("Swap Back Delay", 50, 150);
        } else {
            this.savedSlot = -1;
            this.lastSetSlot = -1;
            this.swapBackAt = 0L;
        }
    }

    private void advance(AutoXbow.Stage stage, long l, String string) {
        this.setStage(stage);
        this.actAfterMs =
                l
                        + (string.equals("Shot Delay")
                                ? this.randomMs(string, 60, 160)
                                : this.randomMs(string, 50, 130));
    }

    private void setStage(AutoXbow.Stage stage) {
        this.stage = stage;
        this.stageStart = this.ticks;
    }

    private BlockPos chooseFire(Minecraft minecraft, BlockPos blockPos) {
        Vec3 vec3 = minecraft.player.getEyePosition();
        double d = blockPos.getX() + 0.5;
        double e = blockPos.getZ() + 0.5;
        double f = vec3.x - d;
        double g = vec3.z - e;
        double h = Math.hypot(f, g);
        if (h < 0.001) {
            this.fireDiag = "you are standing on the rail";
            return null;
        }

        double i = f / h;
        double j = g / h;
        ArrayList<BlockPos> arrayList = new ArrayList<>();

        for (int k = -1; k <= 1; k++) {
            for (int l = -1; l <= 1; l++) {
                if ((k != 0 || l != 0) && !(k * i + l * j <= 0.0)) {
                    arrayList.add(blockPos.offset(k, 0, l));
                }
            }
        }

        arrayList.sort(
                (blockPos2, blockPos3) ->
                        Double.compare(
                                lineScore(blockPos2, d, e, i, j),
                                lineScore(blockPos3, d, e, i, j)));
        StringBuilder stringBuilder = new StringBuilder();
        int m = 0;

        for (BlockPos blockPos1 : (Iterable<BlockPos>) arrayList) {
            if (this.fireOk(minecraft, blockPos1, blockPos)) {
                return blockPos1;
            }

            if (m++ < 3) {
                if (stringBuilder.length() > 0) {
                    stringBuilder.append("; ");
                }

                stringBuilder
                        .append('(')
                        .append(blockPos1.getX() - blockPos.getX())
                        .append(',')
                        .append(blockPos1.getZ() - blockPos.getZ())
                        .append(") ")
                        .append(this.fireWhy);
            }
        }

        this.fireDiag = arrayList.isEmpty() ? "no spot on your side of the rail" : stringBuilder.toString();
        return null;
    }

    private static double lineScore(BlockPos blockPos, double d, double e, double f, double g) {
        double h = blockPos.getX() + 0.5 - d;
        double i = blockPos.getZ() + 0.5 - e;
        double j = h * f + i * g;
        double k = Math.abs(h * g - i * f);
        return k + 0.05 * j;
    }

    private boolean fireOk(Minecraft minecraft, BlockPos blockPos, BlockPos blockPos1) {
        if (!isFire(minecraft, blockPos)) {
            BlockState blockState = minecraft.level.getBlockState(blockPos);
            if (!blockState.isAir()) {
                this.fireWhy = "not empty";
                return false;
            }

            if (!sturdyTop(minecraft, blockPos.below())) {
                this.fireWhy = "no solid floor";
                return false;
            }

            if (minecraft.player.getBoundingBox().intersects(new AABB(blockPos).inflate(0.1))) {
                this.fireWhy = "you are in it";
                return false;
            }

            if (this.findPlacement(minecraft, blockPos) == null) {
                this.fireWhy = "can't click a face (reach/view)";
                return false;
            }
        }

        Entity entity = findCart(minecraft, blockPos1);
        AABB aABB = entity != null ? entity.getBoundingBox() : assumedCartBox(blockPos1);
        if (this.bestShot(minecraft, aABB, blockPos, entity, null) != null) {
            return true;
        }

        String string = String.valueOf(this.bestWhy);
        this.fireWhy = "shot: " + string;
        return false;
    }

    private boolean firePlaceable(Minecraft minecraft, BlockPos blockPos) {
        if (isFire(minecraft, blockPos)) {
            return true;
        } else if (!minecraft.level.getBlockState(blockPos).isAir()) {
            return false;
        } else {
            return !sturdyTop(minecraft, blockPos.below())
                    ? false
                    : this.findPlacement(minecraft, blockPos) != null;
        }
    }

    private static AABB assumedCartBox(BlockPos blockPos) {
        double d = blockPos.getX() + 0.5;
        double e = blockPos.getZ() + 0.5;
        double f = blockPos.getY() + 0.0625;
        return new AABB(d - 0.49, f, e - 0.49, d + 0.49, f + 0.7, e + 0.49);
    }

    private static Vec3 shotStart(LocalPlayer localPlayer) {
        return new Vec3(localPlayer.getX(), localPlayer.getEyeY() - 0.1, localPlayer.getZ());
    }

    private static Vec3 shotVelocity(LocalPlayer localPlayer, float f, float g) {
        Vec3 vec3 = AimAssist.getRotationVector(g, f);
        Vec3 vec31 = localPlayer.getDeltaMovement();
        return vec3.scale(3.15).add(vec31.x, localPlayer.onGround() ? 0.0 : vec31.y, vec31.z);
    }

    private AutoXbow.Shot bestShot(
            Minecraft minecraft, AABB aABB, BlockPos blockPos, Entity entity, AABB aABB1) {
        Vec3 vec3 = aABB.getCenter();
        ArrayList<Vec3> arrayList = new ArrayList<>();
        arrayList.add(vec3);
        double[] d = new double[] {-0.4, -0.2, 0.0, 0.2, 0.4};
        double[] e = new double[] {0.0, 0.2, -0.15, 0.3, -0.25};

        for (double f : e) {
            for (double g : d) {
                for (double h : d) {
                    if (f != 0.0 || g != 0.0 || h != 0.0) {
                        arrayList.add(vec3.add(g, f, h));
                    }
                }
            }
        }

        String string = null;

        for (Vec3 vec31 : (Iterable<Vec3>) arrayList) {
            AutoXbow.Shot shot = this.solve(minecraft, vec31);
            if (shot == null) {
                if (string == null) {
                    string = "no aim angle (too close or too steep)";
                }
            } else {
                if (this.shotWorks(
                        minecraft, shot.yaw(), shot.pitch(), blockPos, aABB, entity, aABB1)) {
                    return shot;
                }

                if (string == null) {
                    string = this.shotWhy;
                }
            }
        }

        this.bestWhy = string == null ? "no aim points" : string;
        return null;
    }

    private AutoXbow.Shot solve(Minecraft minecraft, Vec3 vec3) {
        LocalPlayer localPlayer = minecraft.player;
        Vec3 vec31 = shotStart(localPlayer);
        double d = Math.hypot(vec3.x - vec31.x, vec3.z - vec31.z);
        if (d < 0.75) {
            return null;
        }

        Vec3 vec32 = vec3;
        float[] f = lookAt(vec31, vec32);

        for (int i = 0; i < 6; i++) {
            f = lookAt(vec31, vec32);
            Vec3 vec33 = trajectoryAtRange(vec31, shotVelocity(localPlayer, f[0], f[1]), d);
            if (vec33 == null) {
                return null;
            }

            Vec3 vec34 = vec3.subtract(vec33);
            if (vec34.lengthSqr() < 1.0E-4) {
                break;
            }

            vec32 = vec32.add(vec34);
        }

        return Math.abs(f[1]) > 89.0F ? null : new AutoXbow.Shot(f[0], f[1]);
    }

    private static Vec3 trajectoryAtRange(Vec3 vec3, Vec3 vec31, double d) {
        Vec3 vec32 = vec3;
        Vec3 vec33 = vec31;

        for (int i = 0; i < 120; i++) {
            Vec3 vec34 = vec32.add(vec33);
            double e = Math.hypot(vec32.x - vec3.x, vec32.z - vec3.z);
            double f = Math.hypot(vec34.x - vec3.x, vec34.z - vec3.z);
            if (f >= d) {
                double g = f - e < 1.0E-6 ? 1.0 : (d - e) / (f - e);
                return vec32.add(vec34.subtract(vec32).scale(g));
            }

            vec32 = vec34;
            vec33 = vec33.scale(0.99).add(0.0, -0.05, 0.0);
        }

        return null;
    }

    private boolean shotWorks(
            Minecraft minecraft,
            float f,
            float g,
            BlockPos blockPos,
            AABB aABB,
            Entity entity,
            AABB aABB1) {
        LocalPlayer localPlayer = minecraft.player;
        Vec3 vec3 = shotStart(localPlayer);
        Vec3 vec31 = shotVelocity(localPlayer, f, g);
        AABB aABB2 = new AABB(blockPos).inflate(0.05);
        AABB aABB3 = aABB.inflate(0.3);
        boolean bl = false;

        for (int i = 0; i < 100; i++) {
            Vec3 vec32 = vec3.add(vec31);
            BlockHitResult blockHitResult =
                    minecraft.level.clip(
                            new ClipContext(vec3, vec32, Block.COLLIDER, Fluid.NONE, localPlayer));
            boolean bl1 = blockHitResult.getType() == Type.BLOCK;
            Vec3 vec33 = bl1 ? blockHitResult.getLocation() : vec32;
            double d = distanceInto(aABB3, vec3, vec33);
            if (aABB1 != null) {
                double e = distanceInto(aABB1, vec3, vec33);
                if (e >= 0.0 && (d < 0.0 || e <= d)) {
                    return this.no("the slab is in the way");
                }
            }

            double k = bl ? -1.0 : distanceInto(aABB2, vec3, vec33);
            double h = Double.MAX_VALUE;
            AABB aABB4 = new AABB(vec3, vec33).inflate(1.0);

            for (Entity entity1 :
                    minecraft.level.getEntities(
                            localPlayer,
                            aABB4,
                            entity3 ->
                                    entity3 != entity
                                            && entity3.isAlive()
                                            && entity3.isPickable()
                                            && !entity3.isSpectator())) {
                double j = distanceInto(entity1.getBoundingBox().inflate(0.3), vec3, vec33);
                if (j < h) {
                    h = j;
                }
            }

            if (d >= 0.0) {
                if (h < d) {
                    return this.no("an entity is in the way");
                }

                if (!bl && (!(k >= 0.0) || !(k <= d))) {
                    return this.no("the arrow reaches the cart without crossing the fire block");
                }

                return true;
            }

            if (h < Double.MAX_VALUE) {
                return this.no("an entity is in the way");
            }

            if (k >= 0.0) {
                bl = true;
            }

            if (bl1) {
                BlockPos blockPos1 = blockHitResult.getBlockPos();
                String string4 =
                        minecraft.level.getBlockState(blockPos1).getBlock().getName().getString();
                int l = blockPos1.getX();
                String string3 = String.valueOf(blockPos1.getZ());
                String string2 = String.valueOf(blockPos1.getY());
                String string1 = String.valueOf(l);
                String string = String.valueOf(string4);
                return this.no(
                        "blocked by "
                                + string
                                + " at "
                                + string1
                                + " "
                                + string2
                                + " "
                                + string3);
            }

            vec3 = vec32;
            vec31 = vec31.scale(0.99).add(0.0, -0.05, 0.0);
            if (vec3.y < minecraft.level.getMinY() - 8) {
                return this.no("the arrow falls out of the world");
            }
        }

        return this.no("the arrow never reaches the cart");
    }

    private static double distanceInto(AABB aABB, Vec3 vec3, Vec3 vec31) {
        if (aABB.contains(vec3)) {
            return 0.0;
        }

        Optional<Vec3> optional = aABB.clip(vec3, vec31);
        return optional.<Double>map(vec33 -> vec3.distanceToSqr(vec33)).orElse(-1.0);
    }

    private void rotateToward(Minecraft minecraft, float f, float g) {
        boolean bl = this.silent();
        float h;
        float i;
        if (this.aiming && this.aimSilent == bl) {
            h = this.aimYaw;
            i = this.aimPitch;
        } else {
            h = minecraft.player.getYRot();
            i = minecraft.player.getXRot();
        }

        float j = Math.max(1.0F, (Float) this.getSetting("Rotation Speed", 60.0F));
        boolean bl1 = j >= 180.0F;
        float k = Mth.wrapDegrees(f - h);
        float l = g - i;
        float m = Math.max(Math.abs(k), Math.abs(l));
        float n = m;
        if (m > 1.0E-4F) {
            n = Math.min(m, j);
        }

        float o = m < 1.0E-4F ? 1.0F : Math.min(1.0F, n / m);
        float p = h + k * o;
        float q = Nums.clamp(i + l * o, -90.0F, 90.0F);
        float[] r = CustomRotations.shape(this, h, i, f, g, p, q);
        p = r[0];
        q = Nums.clamp(r[1], -90.0F, 90.0F);
        if (this.aiming && this.aimSilent && !bl) {
            AimAssist.clearSilentRotation();
        }

        if (!bl) {
            p = RotationGcd.snapYaw(minecraft.player.getYRot(), p);
            q = RotationGcd.snapPitch(minecraft.player.getXRot(), q);
        }

        this.aiming = true;
        this.aimSilent = bl;
        this.aimYaw = p;
        this.aimPitch = q;
        if (bl) {
            AimAssist.setSilentRotation(p, q);
        } else {
            minecraft.player.setYRot(p);
            minecraft.player.setXRot(q);
        }
    }

    private void stopAim() {
        if (this.aiming && this.aimSilent) {
            AimAssist.clearSilentRotation();
        }

        this.aiming = false;
    }

    private static float[] lookAt(Vec3 vec3, Vec3 vec31) {
        Vec3 vec32 = vec31.subtract(vec3);
        double d = Math.sqrt(vec32.x * vec32.x + vec32.z * vec32.z);
        return new float[] {
            (float) (Math.atan2(-vec32.x, vec32.z) * 180.0 / Math.PI),
            (float) (Math.atan2(vec32.y, d) * -180.0 / Math.PI)
        };
    }

    private static BlockHitResult lookHit(
            Minecraft minecraft, LocalPlayer localPlayer, float f, float g) {
        Vec3 vec3 = localPlayer.getEyePosition();
        Vec3 vec31 =
                vec3.add(
                        AimAssist.getRotationVector(g, f)
                                .scale(Reach.vanillaBlockReach(localPlayer)));
        BlockHitResult blockHitResult =
                minecraft.level.clip(
                        new ClipContext(vec3, vec31, Block.OUTLINE, Fluid.NONE, localPlayer));
        return blockHitResult.getType() == Type.BLOCK ? blockHitResult : null;
    }

    private AutoXbow.Click findPlacement(Minecraft minecraft, BlockPos blockPos) {
        Vec3 vec3 = minecraft.player.getEyePosition();
        double d = sq(Reach.vanillaBlockReach(minecraft.player));
        AutoXbow.Click click = null;
        double e = Double.MAX_VALUE;

        for (Direction direction : Direction.values()) {
            BlockPos blockPos1 = blockPos.relative(direction);
            BlockState blockState = minecraft.level.getBlockState(blockPos1);
            if (blockState.isSolid()
                    && !blockState.canBeReplaced()
                    && !blockState.hasBlockEntity()
                    && blockState.isCollisionShapeFullBlock(minecraft.level, blockPos1)) {
                Direction direction1 = direction.getOpposite();
                AutoXbow.Click click1 =
                        this.visiblePoint(
                                minecraft,
                                vec3,
                                d,
                                blockPos1,
                                direction1,
                                Vec3.atCenterOf(blockPos1)
                                        .add(
                                                direction1.getStepX() * 0.5,
                                                direction1.getStepY() * 0.5,
                                                direction1.getStepZ() * 0.5));
                if (click1 != null) {
                    double f =
                            this.angleCost(minecraft, click1)
                                    + (direction == Direction.DOWN ? 0 : 5);
                    if (f < e) {
                        e = f;
                        click = click1;
                    }
                }
            }
        }

        return click;
    }

    private AutoXbow.Click railClick(Minecraft minecraft, BlockPos blockPos) {
        Vec3 vec3 = minecraft.player.getEyePosition();
        double d = sq(Reach.vanillaBlockReach(minecraft.player));
        double e = blockPos.getX() + 0.5;
        double f = blockPos.getZ() + 0.5;
        double g = blockPos.getY() + 0.0625;
        ArrayList<Vec3> arrayList = new ArrayList<>();
        arrayList.add(new Vec3(e, g, f));
        double[] h = new double[] {-0.4, 0.0, 0.4};

        for (double i : h) {
            for (double k : h) {
                if (i != 0.0 || k != 0.0) {
                    arrayList.add(new Vec3(e + i, g, f + k));
                }
            }
        }

        arrayList.add(new Vec3(e, blockPos.getY() + 0.03, f));

        for (Vec3 vec31 : (Iterable<Vec3>) arrayList) {
            if (!(vec3.distanceToSqr(vec31) > d)) {
                Vec3 vec32 = vec31.add(vec31.subtract(vec3).normalize().scale(0.3));
                BlockHitResult blockHitResult =
                        minecraft.level.clip(
                                new ClipContext(
                                        vec3, vec32, Block.OUTLINE, Fluid.NONE, minecraft.player));
                if (blockHitResult.getType() == Type.BLOCK
                        && blockHitResult.getBlockPos().equals(blockPos)) {
                    float[] j = lookAt(vec3, blockHitResult.getLocation());
                    return new AutoXbow.Click(
                            new BlockHitResult(
                                    blockHitResult.getLocation(),
                                    blockHitResult.getDirection(),
                                    blockPos,
                                    false),
                            j[0],
                            j[1]);
                }
            }
        }

        return null;
    }

    private AutoXbow.Click topClick(Minecraft minecraft, BlockPos blockPos) {
        Vec3 vec3 = minecraft.player.getEyePosition();
        double d = sq(Reach.vanillaBlockReach(minecraft.player));
        BlockPos blockPos1 = blockPos.below();
        return this.visiblePoint(
                minecraft,
                vec3,
                d,
                blockPos1,
                Direction.UP,
                Vec3.atCenterOf(blockPos1).add(0.0, 0.5, 0.0));
    }

    private AutoXbow.Click visiblePoint(
            Minecraft minecraft,
            Vec3 vec3,
            double d,
            BlockPos blockPos,
            Direction direction,
            Vec3 vec31) {
        Vec3 vec32 = new Vec3(direction.getStepX(), direction.getStepY(), direction.getStepZ());
        if (vec3.subtract(vec31).dot(vec32) < 0.05) {
            return null;
        }

        ArrayList<Vec3> arrayList = new ArrayList<>();
        arrayList.add(vec31);
        double[] e = new double[] {-0.3, 0.0, 0.3};

        for (double f : e) {
            for (double h : e) {
                if (f != 0.0 || h != 0.0) {
                    arrayList.add(offsetOnFace(vec31, direction, f, h));
                }
            }
        }

        for (Vec3 vec33 : (Iterable<Vec3>) arrayList) {
            if (!(vec3.distanceToSqr(vec33) > d)) {
                Vec3 vec34 = vec33.add(vec33.subtract(vec3).normalize().scale(0.05));
                BlockHitResult blockHitResult =
                        minecraft.level.clip(
                                new ClipContext(
                                        vec3, vec34, Block.OUTLINE, Fluid.NONE, minecraft.player));
                if (blockHitResult.getType() == Type.BLOCK
                        && blockHitResult.getBlockPos().equals(blockPos)
                        && (direction == Direction.UP
                                        && minecraft.level.getBlockState(blockPos).getBlock()
                                                instanceof BaseRailBlock
                                || blockHitResult.getDirection() == direction)) {
                    float[] g = lookAt(vec3, vec33);
                    return new AutoXbow.Click(
                            new BlockHitResult(vec33, direction, blockPos, false), g[0], g[1]);
                }
            }
        }

        return null;
    }

    private static Vec3 offsetOnFace(Vec3 vec3, Direction direction, double d, double e) {
        return switch (direction.getAxis()) {
            case X -> vec3.add(0.0, d, e);
            case Y -> vec3.add(d, 0.0, e);
            case Z -> vec3.add(d, e, 0.0);
            default -> throw new MatchException(null, null);
        };
    }

    private float angleCost(Minecraft minecraft, AutoXbow.Click click) {
        float f = this.aiming ? this.aimYaw : minecraft.player.getYRot();
        float g = this.aiming ? this.aimPitch : minecraft.player.getXRot();
        return Math.abs(Mth.wrapDegrees(click.yaw() - f)) + Math.abs(click.pitch() - g);
    }

    private static boolean isRail(Minecraft minecraft, BlockPos blockPos) {
        return minecraft.level.getBlockState(blockPos).getBlock() instanceof BaseRailBlock;
    }

    private static boolean isSlab(Minecraft minecraft, BlockPos blockPos) {
        return blockPos != null
                && minecraft.level.getBlockState(blockPos).getBlock() instanceof SlabBlock;
    }

    private static boolean isFire(Minecraft minecraft, BlockPos blockPos) {
        return blockPos != null
                && minecraft.level.getBlockState(blockPos).getBlock() instanceof BaseFireBlock;
    }

    private static boolean sturdyTop(Minecraft minecraft, BlockPos blockPos) {
        return minecraft
                .level
                .getBlockState(blockPos)
                .isFaceSturdy(minecraft.level, blockPos, Direction.UP);
    }

    private boolean validRailSpot(Minecraft minecraft, BlockPos blockPos) {
        BlockState blockState = minecraft.level.getBlockState(blockPos);
        if (!(blockState.getBlock() instanceof BaseRailBlock)) {
            if (!blockState.canBeReplaced() || !blockState.getFluidState().isEmpty()) {
                return false;
            }

            if (!sturdyTop(minecraft, blockPos.below())) {
                return false;
            }
        }

        double d = Reach.vanillaBlockReach(minecraft.player);
        return minecraft.player.getEyePosition().distanceToSqr(Vec3.atCenterOf(blockPos))
                <= (d + 0.5) * (d + 0.5);
    }

    private static Entity findCart(Minecraft minecraft, BlockPos blockPos) {
        List<Entity> list =
                minecraft.level.getEntities(
                        (Entity) null,
                        new AABB(blockPos).inflate(0.2),
                        entity -> entity.getType() == EntityTypes.TNT_MINECART && entity.isAlive());
        return list.isEmpty() ? null : (Entity) list.get(0);
    }

    private static boolean isRailItem(ItemStack itemStack) {
        for (Item item : RAILS) {
            if (itemStack.is(item)) {
                return true;
            }
        }

        return false;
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

    private static int findSlabSlot(Minecraft minecraft) {
        Inventory inventory = minecraft.player.getInventory();
        int i = InventoryHelper.getSelected(inventory);
        if (isSlabItem(inventory.getItem(i))) {
            return i;
        }

        for (int j = 0; j < 9; j++) {
            if (isSlabItem(inventory.getItem(j))) {
                return j;
            }
        }

        return -1;
    }

    private static boolean isSlabItem(ItemStack itemStack) {
        return !itemStack.isEmpty()
                && itemStack.getItem() instanceof BlockItem blockItem
                && blockItem.getBlock() instanceof SlabBlock;
    }

    private static int findRailSlot(Minecraft minecraft) {
        Inventory inventory = minecraft.player.getInventory();
        int i = InventoryHelper.getSelected(inventory);
        if (isRailItem(inventory.getItem(i))) {
            return i;
        }

        for (int j = 0; j < 9; j++) {
            if (isRailItem(inventory.getItem(j))) {
                return j;
            }
        }

        return -1;
    }

    private static int findLoadedCrossbow(Minecraft minecraft) {
        Inventory inventory = minecraft.player.getInventory();
        int i = InventoryHelper.getSelected(inventory);
        ItemStack itemStack = inventory.getItem(i);
        if (itemStack.is(Items.CROSSBOW) && CrossbowItem.isCharged(itemStack)) {
            return i;
        }

        for (int j = 0; j < 9; j++) {
            ItemStack itemStack1 = inventory.getItem(j);
            if (itemStack1.is(Items.CROSSBOW) && CrossbowItem.isCharged(itemStack1)) {
                return j;
            }
        }

        return -1;
    }

    private boolean ensureSelected(Minecraft minecraft, int i, long l) {
        Inventory inventory = minecraft.player.getInventory();
        int j = InventoryHelper.getSelected(inventory);
        if (j == i) {
            this.lastSetSlot = i;
            return true;
        }

        if (this.savedSlot == -1) {
            this.savedSlot = j;
        }

        InventoryHelper.setSelected(inventory, i);
        this.lastSetSlot = i;
        this.swapBackAt = 0L;
        long m = this.randomMs("Step Delay", 50, 130);
        if (m <= 0L) {
            return true;
        }

        this.actAfterMs = l + m;
        return false;
    }

    private void restoreSlot(Minecraft minecraft) {
        if (this.savedSlot >= 0 && minecraft.player != null) {
            InventoryHelper.setSelected(minecraft.player.getInventory(), this.savedSlot);
        }

        this.savedSlot = -1;
        this.lastSetSlot = -1;
        this.swapBackAt = 0L;
    }

    private boolean useOn(Minecraft minecraft, BlockHitResult blockHitResult) {
        if (!PlaceArbiter.tryPlace()) {
            return false;
        }

        setRightClickDelay(minecraft, 0);
        InteractionResult interactionResult =
                minecraft.gameMode.useItemOn(
                        minecraft.player, InteractionHand.MAIN_HAND, blockHitResult);
        setRightClickDelay(minecraft, 4);
        if (!interactionResult.consumesAction()) {
            return false;
        }

        Swings.use(minecraft.player, InteractionHand.MAIN_HAND);
        return true;
    }

    private static void setRightClickDelay(Minecraft minecraft, int i) {
        if (RIGHT_CLICK_DELAY_FIELD != null) {
            try {
                RIGHT_CLICK_DELAY_FIELD.setInt(minecraft, i);
            } catch (IllegalAccessException illegalAccessException) {
            }
        }
    }

    private static boolean isBindDown(Minecraft minecraft, String string) {
        if (string != null
                && !string.isEmpty()
                && !"NONE".equalsIgnoreCase(string)
                && !"None".equalsIgnoreCase(string)) {
            long l = minecraft.getWindow().handle();
            int i = KeybindHandler.mouseButtonIndex(string);
            if (i >= 0) {
                return GLFW.glfwGetMouseButton(l, i) == 1;
            }

            int j = KeybindHandler.glfwKeyCode(string);
            return j == -1 ? false : GLFW.glfwGetKey(l, j) == 1;
        } else {
            return false;
        }
    }

    private long randomMs(String string, int i, int j) {
        String string1 = String.valueOf(string);
        int k = (Integer) this.getSetting(string1 + "_lo", i);
        String string2 = String.valueOf(string);
        int l = (Integer) this.getSetting(string2 + "_hi", j);
        return l <= k ? Math.max(0, k) : k + this.rng.nextInt(l - k + 1);
    }

    private static void note(String string) {
        try {
            Notifications.push("Auto Xbow", string, false);
        } catch (Throwable throwable) {
        }
    }

    private void onWorldRender(PoseStack poseStack, float f) {
        if (this.isEnabled()
                && (Boolean) this.getSetting("Render", true)
                && this.stage != AutoXbow.Stage.IDLE) {
            int i = ThemeColors.resolveRgb(this.getSetting("Render Color", "#ff5533"), 16733491, false);
            ArrayList<AABB> arrayList = new ArrayList<>();
            if (this.railPos != null) {
                arrayList.add(
                        new AABB(
                                this.railPos.getX(),
                                this.railPos.getY(),
                                this.railPos.getZ(),
                                this.railPos.getX() + 1,
                                this.railPos.getY() + 0.125,
                                this.railPos.getZ() + 1));
            }

            if (this.firePos != null) {
                arrayList.add(new AABB(this.firePos));
            }

            if (this.slabPos != null) {
                arrayList.add(slabBox(this.slabPos));
            }

            if (!arrayList.isEmpty()) {
                if ("Box".equals(this.getSetting("Render Style", "Shader"))) {
                    ClarityRenderUtils.drawBoxes(
                            poseStack,
                            arrayList,
                            1426063360 | i & 16777215,
                            -587202560 | i & 16777215,
                            true,
                            true);
                } else {
                    GlowBoxes.drawBoxes(arrayList, i, 1.0F, false);
                }
            }
        }
    }

    private static double sq(double d) {
        return d * d;
    }

    static {
        Field field = null;

        try {
            field = Minecraft.class.getDeclaredField("rightClickDelay");
            field.setAccessible(true);
        } catch (NoSuchFieldException noSuchFieldException) {
        }

        RIGHT_CLICK_DELAY_FIELD = field;
    }

    private record Click(BlockHitResult hit, float yaw, float pitch) {}

    private record RailCand(BlockPos pos, boolean wasRail, int tick) {}

    private record Shot(float yaw, float pitch) {}

    private record Spot(BlockPos pos, double score) {}

    private enum Stage {
        IDLE,
        RAIL,
        CART,
        FIRE,
        SLAB,
        SHOOT;

        private static AutoXbow.Stage[] $values() {
            return new AutoXbow.Stage[] {IDLE, RAIL, CART, FIRE, SLAB, SHOOT};
        }

    }
}
