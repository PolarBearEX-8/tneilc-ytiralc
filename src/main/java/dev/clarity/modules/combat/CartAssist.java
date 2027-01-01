package dev.clarity.modules.combat;

import net.minecraft.world.item.enchantment.Enchantment;
import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import dev.clarity.PerFrameEvents;
import dev.clarity.WorldRenderEvent;
import dev.clarity.compat.Nums;
import dev.clarity.compat.Swings;
import dev.clarity.friends.Friends;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.client.CustomRotations;
import dev.clarity.render.glow.GlowBoxes;
import dev.clarity.util.ClarityRenderUtils;
import dev.clarity.util.InventoryHelper;
import dev.clarity.util.PlaceArbiter;
import dev.clarity.util.RotationEngine;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.Holder.Reference;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class CartAssist extends ModuleBase {
    private static final double FACE_MARGIN = 0.05;
    private static final int MAX_SIM_TICKS = 200;
    private static final int STAGE_TIMEOUT = 30;
    private static final Item[] RAILS =
            new Item[] {Items.RAIL, Items.POWERED_RAIL, Items.DETECTOR_RAIL, Items.ACTIVATOR_RAIL};
    private static final Field RIGHT_CLICK_DELAY_FIELD;
    private final Random rng = new Random();
    private final Set<Integer> seenArrows = new HashSet<>();
    private final Map<Integer, Integer> arrowFirstSeen = new HashMap<>();
    private static final int FIRE_WAIT_TICKS = 6;
    private boolean wasUsingBow = false;
    private int bowTicks = 0;
    private boolean bowFlame = false;
    private CartAssist.Stage stage = CartAssist.Stage.IDLE;
    private BlockPos railPos = null;
    private int arrowId = -1;
    private int landTicks = 0;
    private int jobStart = 0;
    private int ticks = 0;
    private int stageStart = 0;
    private long actAfterMs = 0L;
    private CartAssist.Click click = null;
    private int savedSlot = -1;
    private int lastSetSlot = -1;
    private long swapBackAt = 0L;
    private boolean aiming = false;
    private boolean aimSilent = true;
    private float aimYaw;
    private float aimPitch;

    public CartAssist() {
        super("Cart Assist", "Combat");
        PerFrameEvents.register(this::onFrame);
        WorldRenderEvent.register(this::onWorldRender);
    }

    @Override
    public void onEnable() {
        this.reset();
        this.seenArrows.clear();
        this.arrowFirstSeen.clear();
        this.wasUsingBow = false;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null) {
            for (Entity entity : minecraft.level.entitiesForRendering()) {
                if (isArrow(entity)) {
                    this.seenArrows.add(entity.getId());
                }
            }
        }
    }

    @Override
    public void onDisable() {
        this.restoreSlot(Minecraft.getInstance());
        this.stopAim();
        this.reset();
    }

    private void reset() {
        this.stage = CartAssist.Stage.IDLE;
        this.railPos = null;
        this.arrowId = -1;
        this.click = null;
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
            if (this.savedSlot != -1
                    && this.lastSetSlot != -1
                    && InventoryHelper.getSelected(minecraft.player.getInventory())
                            != this.lastSetSlot) {
                this.savedSlot = -1;
                this.swapBackAt = 0L;
            }

            boolean bl =
                    minecraft.player.isUsingItem() && minecraft.player.getUseItem().is(Items.BOW);
            boolean bl1 = !bl && this.wasUsingBow;
            if (bl) {
                this.bowTicks = minecraft.player.getTicksUsingItem();
                this.bowFlame = hasFlame(minecraft, minecraft.player.getUseItem());
            }

            this.wasUsingBow = bl;
            if (this.stage != CartAssist.Stage.IDLE && this.stage != CartAssist.Stage.DONE) {
                this.scanArrows(minecraft, l);
            } else {
                if (this.swapBackAt > 0L && l >= this.swapBackAt) {
                    this.restoreSlot(minecraft);
                }

                if (this.stage == CartAssist.Stage.DONE) {
                    this.stopAim();
                    this.stage = CartAssist.Stage.IDLE;
                }

                if (bl1 && this.bowFlame) {
                    this.onBowRelease(minecraft, l);
                }

                this.scanArrows(minecraft, l);
                if (this.stage == CartAssist.Stage.IDLE) {
                    return;
                }
            }

            if (minecraft.gui.screen() == null) {
                if (this.ticks - this.stageStart > 30
                        || this.ticks - this.jobStart > this.landTicks + 3) {
                    this.finish();
                } else if (l >= this.actAfterMs) {
                    switch (this.stage) {
                        case RAIL:
                            this.tickRail(minecraft, l);
                            break;
                        case CART:
                            this.tickCart(minecraft, l);
                    }
                }
            }
        } else {
            this.seenArrows.clear();
        }
    }

    private void scanArrows(Minecraft minecraft, long l) {
        HashSet<Integer> hashSet = new HashSet<>();

        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (isArrow(entity)) {
                int i = entity.getId();
                hashSet.add(i);
                if (!this.seenArrows.contains(i)) {
                    this.arrowFirstSeen.putIfAbsent(i, this.ticks);
                    if (!(entity instanceof TraceableEntity traceableEntity
                            && traceableEntity.getOwner() == minecraft.player)) {
                        this.seenArrows.add(i);
                    } else if (!entity.isOnFire()) {
                        if (this.ticks - (Integer) this.arrowFirstSeen.get(i) > 6) {
                            this.seenArrows.add(i);
                        }
                    } else {
                        this.seenArrows.add(i);
                        if (this.stage == CartAssist.Stage.IDLE) {
                            this.tryStart(
                                    minecraft,
                                    l,
                                    this.predict(
                                            minecraft,
                                            entity.position(),
                                            entity.getDeltaMovement(),
                                            entity),
                                    0);
                        }
                    }
                }
            }
        }

        this.seenArrows.retainAll(hashSet);
        this.arrowFirstSeen.keySet().retainAll(hashSet);
    }

    private void onBowRelease(Minecraft minecraft, long l) {
        float f = this.bowTicks / 20.0F;
        f = (f * f + f * 2.0F) / 3.0F;
        if (f > 1.0F) {
            f = 1.0F;
        }

        if (!(f < 0.1F)) {
            LocalPlayer localPlayer = minecraft.player;
            Vec3 vec3 =
                    new Vec3(localPlayer.getX(), localPlayer.getEyeY() - 0.1, localPlayer.getZ());
            Vec3 vec31 = AimAssist.getRotationVector(localPlayer.getXRot(), localPlayer.getYRot());
            Vec3 vec32 = localPlayer.getDeltaMovement();
            Vec3 vec33 =
                    vec31.scale(f * 3.0)
                            .add(vec32.x, localPlayer.onGround() ? 0.0 : vec32.y, vec32.z);
            int i = 0;

            try {
                if (minecraft.getConnection() != null) {
                    PlayerInfo playerInfo =
                            minecraft.getConnection().getPlayerInfo(localPlayer.getUUID());
                    if (playerInfo != null) {
                        i = Math.max(0, playerInfo.getLatency() / 50);
                    }
                }
            } catch (Throwable throwable) {
            }

            this.tryStart(minecraft, l, this.predict(minecraft, vec3, vec33, localPlayer), i);
        }
    }

    private void tryStart(Minecraft minecraft, long l, CartAssist.Landing landing, int i) {
        if (landing != null && landing.ticks >= 1) {
            if (this.validRailSpot(minecraft, landing.pos)) {
                if (findSlot(minecraft, Items.TNT_MINECART) >= 0) {
                    if (!hasTntCart(minecraft, landing.pos)) {
                        boolean bl = isRail(minecraft, landing.pos);
                        if (bl || findRailSlot(minecraft) >= 0) {
                            if (bl || this.findPlacement(minecraft, landing.pos) != null) {
                                if (!bl || this.railClick(minecraft, landing.pos) != null) {
                                    this.railPos = landing.pos;
                                    this.landTicks = landing.ticks + i;
                                    this.jobStart = this.ticks;
                                    this.click = null;
                                    this.setStage(
                                            bl ? CartAssist.Stage.CART : CartAssist.Stage.RAIL);
                                    this.actAfterMs = l;
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static boolean hasFlame(Minecraft minecraft, ItemStack itemStack) {
        try {
            var registry =
                    minecraft.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
            Reference reference = (Reference) registry.get(Enchantments.FLAME).orElse(null);
            return reference != null
                    && EnchantmentHelper.getItemEnchantmentLevel(reference, itemStack) > 0;
        } catch (Throwable throwable) {
            return false;
        }
    }

    private void tickRail(Minecraft minecraft, long l) {
        if (isRail(minecraft, this.railPos)) {
            this.setStage(CartAssist.Stage.CART);
            this.click = null;
        } else if (!minecraft.level.getBlockState(this.railPos).canBeReplaced()) {
            this.finish();
        } else {
            int i = findRailSlot(minecraft);
            if (i < 0) {
                this.finish();
            } else {
                if (this.click == null) {
                    this.click = this.findPlacement(minecraft, this.railPos);
                }

                if (this.click == null) {
                    this.finish();
                } else {
                    this.select(minecraft, i);
                    BlockHitResult blockHitResult = this.aimAndRay(minecraft, this.click);
                    if (blockHitResult != null) {
                        if (blockHitResult.getBlockPos().equals(this.click.hit().getBlockPos())
                                && blockHitResult.getDirection()
                                        == this.click.hit().getDirection()) {
                            if (this.use(minecraft, blockHitResult)) {
                                this.setStage(CartAssist.Stage.CART);
                                this.click = null;
                                this.actAfterMs = l + this.randomMs("Place Delay", 0, 40);
                            }
                        }
                    }
                }
            }
        }
    }

    private void tickCart(Minecraft minecraft, long l) {
        if (!isRail(minecraft, this.railPos)) {
            this.finish();
        } else if (hasTntCart(minecraft, this.railPos)) {
            this.finish();
        } else {
            int i = findSlot(minecraft, Items.TNT_MINECART);
            if (i < 0) {
                this.finish();
            } else {
                if (this.click == null) {
                    this.click = this.railClick(minecraft, this.railPos);
                }

                if (this.click == null) {
                    this.finish();
                } else {
                    this.select(minecraft, i);
                    BlockHitResult blockHitResult = this.aimAndRay(minecraft, this.click);
                    if (blockHitResult != null
                            && blockHitResult.getBlockPos().equals(this.railPos)) {
                        if (this.use(minecraft, blockHitResult)) {
                            this.finish();
                        }
                    }
                }
            }
        }
    }

    private void finish() {
        this.stage = CartAssist.Stage.DONE;
        this.click = null;
        if (this.savedSlot != -1 && (Boolean) this.getSetting("Swap Back", true)) {
            this.swapBackAt = System.currentTimeMillis() + this.randomMs("Swap Back Delay", 50, 150);
        } else if (!(Boolean) this.getSetting("Swap Back", true)) {
            this.savedSlot = -1;
        }
    }

    private void setStage(CartAssist.Stage stage) {
        this.stage = stage;
        this.stageStart = this.ticks;
    }

    private CartAssist.Landing predict(Minecraft minecraft, Vec3 vec3, Vec3 vec31, Entity entity) {
        Vec3 vec32 = vec3;
        Vec3 vec33 = vec31;

        for (int i = 1; i <= 200; i++) {
            Vec3 vec34 = vec32.add(vec33);
            BlockHitResult blockHitResult =
                    minecraft.level.clip(
                            new ClipContext(vec32, vec34, Block.COLLIDER, Fluid.NONE, entity));
            Vec3 vec35 =
                    blockHitResult.getType() == Type.BLOCK ? blockHitResult.getLocation() : vec34;
            LivingEntity livingEntity = null;
            double d = Double.MAX_VALUE;
            AABB aABB = new AABB(vec32, vec35).inflate(1.0);

            for (Entity entity1 :
                    minecraft.level.getEntities(
                            entity,
                            aABB,
                            entity2 ->
                                    entity2 instanceof LivingEntity
                                            && entity2 != minecraft.player
                                            && entity2.isAlive()
                                            && !Friends.isProtected(entity2))) {
                Optional<Vec3> optional = entity1.getBoundingBox().inflate(0.3).clip(vec32, vec35);
                if (!optional.isEmpty()) {
                    double e = vec32.distanceToSqr((Vec3) optional.get());
                    if (e < d) {
                        d = e;
                        livingEntity = (LivingEntity) entity1;
                    }
                }
            }

            if (livingEntity != null) {
                BlockPos blockPos1 =
                        BlockPos.containing(
                                livingEntity.getX(),
                                livingEntity.getY() + 0.01,
                                livingEntity.getZ());
                return new CartAssist.Landing(blockPos1, i);
            }

            if (blockHitResult.getType() == Type.BLOCK) {
                BlockPos blockPos = spotFromHit(minecraft, blockHitResult);
                return blockPos == null ? null : new CartAssist.Landing(blockPos, i);
            }

            vec32 = vec34;
            boolean bl = !minecraft.level.getFluidState(BlockPos.containing(vec32)).isEmpty();
            vec33 = vec33.scale(bl ? 0.6 : 0.99).add(0.0, -0.05, 0.0);
            if (vec32.y < minecraft.level.getMinY() - 8) {
                return null;
            }
        }

        return null;
    }

    private static BlockPos spotFromHit(Minecraft minecraft, BlockHitResult blockHitResult) {
        Direction direction = blockHitResult.getDirection();
        if (direction == Direction.DOWN) {
            return null;
        }

        if (direction == Direction.UP) {
            return blockHitResult.getBlockPos().above();
        }

        BlockPos blockPos = blockHitResult.getBlockPos().relative(direction);

        for (int i = 0; i < 4; i++) {
            if (sturdyTop(minecraft, blockPos.below())) {
                return blockPos;
            }

            blockPos = blockPos.below();
        }

        return null;
    }

    private static boolean sturdyTop(Minecraft minecraft, BlockPos blockPos) {
        return minecraft
                .level
                .getBlockState(blockPos)
                .isFaceSturdy(minecraft.level, blockPos, Direction.UP);
    }

    private static boolean isArrow(Entity entity) {
        return entity.getType() == EntityTypes.ARROW
                || entity.getType() == EntityTypes.SPECTRAL_ARROW;
    }

    private static boolean isRail(Minecraft minecraft, BlockPos blockPos) {
        return minecraft.level.getBlockState(blockPos).getBlock() instanceof BaseRailBlock;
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

    private static boolean hasTntCart(Minecraft minecraft, BlockPos blockPos) {
        return !minecraft
                .level
                .getEntities(
                        (Entity) null,
                        new AABB(blockPos).inflate(0.2),
                        entity -> entity.getType() == EntityTypes.TNT_MINECART && entity.isAlive())
                .isEmpty();
    }

    private CartAssist.Click findPlacement(Minecraft minecraft, BlockPos blockPos) {
        Vec3 vec3 = minecraft.player.getEyePosition();
        double d = sq(Reach.vanillaBlockReach(minecraft.player));
        CartAssist.Click clickx = null;
        double e = Double.MAX_VALUE;

        for (Direction direction : Direction.values()) {
            BlockPos blockPos1 = blockPos.relative(direction);
            BlockState blockState = minecraft.level.getBlockState(blockPos1);
            if (blockState.isSolid()
                    && !blockState.canBeReplaced()
                    && !blockState.hasBlockEntity()
                    && blockState.isCollisionShapeFullBlock(minecraft.level, blockPos1)) {
                CartAssist.Click click1 =
                        this.visiblePoint(
                                minecraft,
                                vec3,
                                d,
                                blockPos1,
                                direction.getOpposite(),
                                Vec3.atCenterOf(blockPos1)
                                        .add(
                                                direction.getOpposite().getStepX() * 0.5,
                                                direction.getOpposite().getStepY() * 0.5,
                                                direction.getOpposite().getStepZ() * 0.5));
                if (click1 != null) {
                    double f =
                            this.angleCost(minecraft, click1)
                                    + (direction == Direction.DOWN ? 0 : 5);
                    if (f < e) {
                        e = f;
                        clickx = click1;
                    }
                }
            }
        }

        return clickx;
    }

    private CartAssist.Click railClick(Minecraft minecraft, BlockPos blockPos) {
        Vec3 vec3 = minecraft.player.getEyePosition();
        double d = sq(Reach.vanillaBlockReach(minecraft.player));
        Vec3 vec31 =
                new Vec3(blockPos.getX() + 0.5, blockPos.getY() + 0.0625, blockPos.getZ() + 0.5);
        return vec3.y <= vec31.y + 0.05
                ? null
                : this.visiblePoint(minecraft, vec3, d, blockPos, Direction.UP, vec31);
    }

    private CartAssist.Click visiblePoint(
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
                    return new CartAssist.Click(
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

    private BlockHitResult aimAndRay(Minecraft minecraft, CartAssist.Click click) {
        boolean bl = (Boolean) this.getSetting("Silent Rotations", true);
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
        } else {
            g = minecraft.player.getYRot();
            h = minecraft.player.getXRot();
        }

        float i = Math.max(1.0F, (Float) this.getSetting("Rotation Speed", 180.0F));
        float j = step(g, click.yaw(), i);
        float k = Nums.clamp(step(h, click.pitch(), i), -90.0F, 90.0F);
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
        j = l[0];
        k = Nums.clamp(l[1], -90.0F, 90.0F);
        if (this.aiming && this.aimSilent && !bl) {
            AimAssist.clearSilentRotation();
        }

        this.aiming = true;
        this.aimSilent = bl;
        this.aimYaw = j;
        this.aimPitch = k;
        if (bl) {
            AimAssist.setSilentRotation(j, k);
        } else {
            minecraft.player.setYRot(j);
            minecraft.player.setXRot(k);
        }

        return f == null ? null : rayFrom(minecraft, f[0], f[1]);
    }

    private void stopAim() {
        if (this.aiming && this.aimSilent) {
            AimAssist.clearSilentRotation();
        }

        this.aiming = false;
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

    private boolean use(Minecraft minecraft, BlockHitResult blockHitResult) {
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

    private void select(Minecraft minecraft, int i) {
        Inventory inventory = minecraft.player.getInventory();
        int j = InventoryHelper.getSelected(inventory);
        if (j != i) {
            if (this.savedSlot == -1) {
                this.savedSlot = j;
            }

            InventoryHelper.setSelected(inventory, i);
        }

        this.lastSetSlot = i;
        this.swapBackAt = 0L;
    }

    private void restoreSlot(Minecraft minecraft) {
        if (this.savedSlot >= 0 && minecraft.player != null) {
            InventoryHelper.setSelected(minecraft.player.getInventory(), this.savedSlot);
        }

        this.savedSlot = -1;
        this.lastSetSlot = -1;
        this.swapBackAt = 0L;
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

    private static int findRailSlot(Minecraft minecraft) {
        Inventory inventory = minecraft.player.getInventory();
        int i = InventoryHelper.getSelected(inventory);

        for (Item item : RAILS) {
            if (inventory.getItem(i).is(item)) {
                return i;
            }
        }

        for (int j = 0; j < 9; j++) {
            ItemStack itemStack = inventory.getItem(j);

            for (Item item1 : RAILS) {
                if (itemStack.is(item1)) {
                    return j;
                }
            }
        }

        return -1;
    }

    private void onWorldRender(PoseStack poseStack, float f) {
        if (this.isEnabled() && (Boolean) this.getSetting("Render", true)) {
            if (this.railPos != null
                    && (this.stage == CartAssist.Stage.RAIL
                            || this.stage == CartAssist.Stage.CART)) {
                int i =
                        ThemeColors.resolveRgb(
                                this.getSetting("Render Color", "#ff5533"), 16733491, false);
                AABB aABB =
                        new AABB(
                                this.railPos.getX(),
                                this.railPos.getY(),
                                this.railPos.getZ(),
                                this.railPos.getX() + 1,
                                this.railPos.getY() + 0.125,
                                this.railPos.getZ() + 1);
                if ("Box".equals(this.getSetting("Render Style", "Shader"))) {
                    ClarityRenderUtils.drawBoxes(
                            poseStack,
                            List.of(aABB),
                            1426063360 | i & 16777215,
                            -587202560 | i & 16777215,
                            true,
                            true);
                } else {
                    GlowBoxes.drawBoxes(List.of(aABB), i, 1.0F, false);
                }
            }
        }
    }

    private float angleCost(Minecraft minecraft, CartAssist.Click click) {
        float f = this.aiming ? this.aimYaw : minecraft.player.getYRot();
        float g = this.aiming ? this.aimPitch : minecraft.player.getXRot();
        return Math.abs(Mth.wrapDegrees(click.yaw() - f)) + Math.abs(click.pitch() - g);
    }

    private static float step(float f, float g, float h) {
        float i = Mth.wrapDegrees(g - f);
        return Math.abs(i) <= h ? f + i : f + Math.signum(i) * h;
    }

    private static float[] lookAt(Vec3 vec3, Vec3 vec31) {
        Vec3 vec32 = vec31.subtract(vec3);
        double d = Math.sqrt(vec32.x * vec32.x + vec32.z * vec32.z);
        return new float[] {
            (float) (Math.atan2(-vec32.x, vec32.z) * 180.0 / Math.PI),
            (float) (Math.atan2(vec32.y, d) * -180.0 / Math.PI)
        };
    }

    private long randomMs(String string, int i, int j) {
        String string1 = String.valueOf(string);
        int k = (Integer) this.getSetting(string1 + "_lo", i);
        String string2 = String.valueOf(string);
        int l = (Integer) this.getSetting(string2 + "_hi", j);
        return l <= k ? Math.max(0, k) : k + this.rng.nextInt(l - k + 1);
    }

    private static void setRightClickDelay(Minecraft minecraft, int i) {
        if (RIGHT_CLICK_DELAY_FIELD != null) {
            try {
                RIGHT_CLICK_DELAY_FIELD.setInt(minecraft, i);
            } catch (IllegalAccessException illegalAccessException) {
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

    private record Landing(BlockPos pos, int ticks) {}

    private enum Stage {
        IDLE,
        RAIL,
        CART,
        DONE;

        private static CartAssist.Stage[] $values() {
            return new CartAssist.Stage[] {IDLE, RAIL, CART, DONE};
        }

    }
}
