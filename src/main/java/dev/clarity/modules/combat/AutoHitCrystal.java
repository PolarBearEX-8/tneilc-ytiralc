package dev.clarity.modules.combat;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.SplittableRandom;
import dev.clarity.compat.Swings;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.ModuleRegistry;
import dev.clarity.util.AccessorCompat;
import dev.clarity.util.InventoryHelper;
import dev.clarity.util.PlaceArbiter;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult.Type;

public class AutoHitCrystal extends ModuleBase {
    private AutoHitCrystal.Stage stage = AutoHitCrystal.Stage.NONE;
    private long stageReadyAt = 0L;
    private long placeReadyAt = 0L;
    private long breakReadyAt = 0L;
    private boolean placedObsidian = false;
    private BlockPos expectedPlacementPos = null;
    private int savedSlot = -1;
    private int lastAttackedCrystalId = -1;
    private final SplittableRandom rng = new SplittableRandom();
    private static final Field RIGHT_CLICK_DELAY_FIELD = resolveRightClickDelayField();
    private int restoreIn = -1;

    private static Field resolveRightClickDelayField() {
        try {
            Field field = Minecraft.class.getDeclaredField("rightClickDelay");
            field.setAccessible(true);
            return field;
        } catch (NoSuchFieldException noSuchFieldException) {
            return null;
        }
    }

    public AutoHitCrystal() {
        super("Auto Hit Crystal", "Combat");
    }

    @Override
    public void onDisable() {
        this.restoreSlotNow(Minecraft.getInstance());
        this.resetState();
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (this.isEnabled()) {
            if (minecraft.player != null && minecraft.level != null && minecraft.gameMode != null) {
                if (this.restoreIn > 0) {
                    this.restoreIn = -1;
                    if (this.stage == AutoHitCrystal.Stage.NONE) {
                        this.restoreSlotNow(minecraft);
                    }
                }

                if (minecraft.gui.screen() == null) {
                    if (!minecraft.player.isUsingItem()) {
                        long l = System.currentTimeMillis();
                        boolean bl = minecraft.options.keyUse.isDown();
                        if (CrystalAura.busy()) {
                            if (this.stage != AutoHitCrystal.Stage.NONE) {
                                this.savedSlot = -1;
                                this.resetState();
                            }
                        } else if (!bl && this.stage != AutoHitCrystal.Stage.NONE) {
                            this.restoreSlotNow(minecraft);
                            this.resetState();
                        } else if (bl) {
                            int i = 0;

                            AutoHitCrystal.Stage stagex;
                            do {
                                stagex = this.stage;
                                switch (this.stage) {
                                    case NONE:
                                        this.tickNone(minecraft, l);
                                        break;
                                    case SWITCH_OBSIDIAN:
                                        this.tickSwitchObsidian(minecraft, l);
                                        break;
                                    case PLACE_OBSIDIAN:
                                        this.tickPlaceObsidian(minecraft, l);
                                        break;
                                    case SWITCH_CRYSTAL:
                                        this.tickSwitchCrystal(minecraft, l);
                                        break;
                                    case DONE:
                                        this.tickDone(minecraft, l);
                                }
                            } while (this.stage != stagex
                                    && this.stage != AutoHitCrystal.Stage.NONE
                                    && this.stage != AutoHitCrystal.Stage.DONE
                                    && l >= this.stageReadyAt
                                    && ++i < 10);
                        }
                    }
                }
            }
        }
    }

    private void tickNone(Minecraft minecraft, long l) {
        if (this.workWithAllows(minecraft)) {
            if (this.canActivate(minecraft)) {
                this.activate(minecraft, l);
            }
        }
    }

    private boolean canActivate(Minecraft minecraft) {
        if (minecraft.hitResult instanceof EntityHitResult entityHitResult
                && entityHitResult.getEntity() instanceof EndCrystal) {
            return this.hasCrystalInHotbar(minecraft);
        } else if (minecraft.hitResult instanceof BlockHitResult blockHitResult
                && blockHitResult.getType() == Type.BLOCK) {
            BlockPos blockPos1 = blockHitResult.getBlockPos();
            BlockState blockState = minecraft.level.getBlockState(blockPos1);
            if (blockState.isAir() || CrystalAura.shaky(blockPos1, blockState)) {
                return false;
            } else if (blockState.is(Blocks.OBSIDIAN) || blockState.is(Blocks.BEDROCK)) {
                return this.hasCrystalInHotbar(minecraft);
            } else if (this.hasObsidianInHotbar(minecraft) && this.hasCrystalInHotbar(minecraft)) {
                Direction direction = blockHitResult.getDirection();
                BlockPos blockPos =
                        blockState.canBeReplaced() ? blockPos1 : blockPos1.relative(direction);
                BlockState blockState1 = minecraft.level.getBlockState(blockPos);
                return blockState1.isAir() || blockState1.canBeReplaced();
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private void activate(Minecraft minecraft, long l) {
        if (minecraft.hitResult instanceof EntityHitResult entityHitResult
                && entityHitResult.getEntity() instanceof EndCrystal) {
            this.stageReadyAt = l;
            this.stage = AutoHitCrystal.Stage.SWITCH_CRYSTAL;
        } else if (minecraft.hitResult instanceof BlockHitResult blockHitResult) {
            BlockPos blockPos1 = blockHitResult.getBlockPos();
            BlockState blockState = minecraft.level.getBlockState(blockPos1);
            if (blockState.is(Blocks.OBSIDIAN) || blockState.is(Blocks.BEDROCK)) {
                this.stageReadyAt = l;
                this.stage = AutoHitCrystal.Stage.SWITCH_CRYSTAL;
            } else if (!blockState.isAir()) {
                Direction direction = blockHitResult.getDirection();
                BlockPos blockPos =
                        blockState.canBeReplaced() ? blockPos1 : blockPos1.relative(direction);
                BlockState blockState1 = minecraft.level.getBlockState(blockPos);
                if (blockState1.isAir() || blockState1.canBeReplaced()) {
                    this.expectedPlacementPos = blockPos;
                    this.placedObsidian = false;
                    this.stageReadyAt = l;
                    this.stage = AutoHitCrystal.Stage.SWITCH_OBSIDIAN;
                }
            }
        }
    }

    private void tickSwitchObsidian(Minecraft minecraft, long l) {
        if (l >= this.stageReadyAt) {
            int i = this.findSlot(minecraft, Items.OBSIDIAN);
            if (i == -1) {
                i = this.findSlot(minecraft, Items.BEDROCK);
            }

            if (i == -1) {
                this.resetState();
            } else {
                this.swapTo(minecraft, i);
                AccessorCompat.setClickCount(minecraft.options.keyUse, 0);
                this.setRightClickDelay(minecraft, 4);
                this.placedObsidian = false;
                this.stageReadyAt = l + this.placeObsidianDelayMs();
                this.stage = AutoHitCrystal.Stage.PLACE_OBSIDIAN;
            }
        }
    }

    private void tickPlaceObsidian(Minecraft minecraft, long l) {
        if (l >= this.stageReadyAt) {
            if (this.placedObsidian && this.expectedPlacementPos != null) {
                BlockState blockState1 = minecraft.level.getBlockState(this.expectedPlacementPos);
                if (blockState1.is(Blocks.OBSIDIAN) || blockState1.is(Blocks.BEDROCK)) {
                    this.placedObsidian = false;
                    this.stageReadyAt = l;
                    this.stage = AutoHitCrystal.Stage.SWITCH_CRYSTAL;
                }
            } else {
                if (this.expectedPlacementPos == null) {
                    if (!(minecraft.hitResult instanceof BlockHitResult blockHitResult)) {
                        this.resetState();
                        return;
                    }

                    this.expectedPlacementPos = this.resolvePlacementPos(minecraft, blockHitResult);
                    if (this.expectedPlacementPos == null) {
                        this.resetState();
                        return;
                    }
                }

                BlockState blockState = minecraft.level.getBlockState(this.expectedPlacementPos);
                if (blockState.is(Blocks.OBSIDIAN) || blockState.is(Blocks.BEDROCK)) {
                    this.placedObsidian = false;
                    this.expectedPlacementPos = null;
                    this.stageReadyAt = l;
                    this.stage = AutoHitCrystal.Stage.SWITCH_CRYSTAL;
                } else if (!blockState.isAir() && !blockState.canBeReplaced()) {
                    this.resetState();
                } else if (!(minecraft.player.pick(
                                        minecraft.player.blockInteractionRange(), 1.0F, false)
                                instanceof BlockHitResult blockHitResult1
                        && this.expectedPlacementPos.equals(
                                this.resolvePlacementPos(minecraft, blockHitResult1)))) {
                    this.expectedPlacementPos = null;
                } else if (!CrystalAura.shaky(
                        blockHitResult1.getBlockPos(),
                        minecraft.level.getBlockState(blockHitResult1.getBlockPos()))) {
                    if (PlaceArbiter.tryPlace()) {
                        InteractionResult interactionResult =
                                minecraft.gameMode.useItemOn(
                                        minecraft.player,
                                        InteractionHand.MAIN_HAND,
                                        blockHitResult1);
                        if (interactionResult.consumesAction()) {
                            Swings.use(minecraft.player, InteractionHand.MAIN_HAND);
                            this.setRightClickDelay(minecraft, 4);
                        }

                        this.placedObsidian = true;
                    }
                }
            }
        }
    }

    private void tickSwitchCrystal(Minecraft minecraft, long l) {
        if (l >= this.stageReadyAt) {
            int i = this.findSlot(minecraft, Items.END_CRYSTAL);
            if (i == -1) {
                this.resetState();
            } else {
                this.swapTo(minecraft, i);
                this.placeReadyAt = 0L;
                this.breakReadyAt = l + this.breakDelayMs();
                this.stageReadyAt = l;
                this.stage = AutoHitCrystal.Stage.DONE;
            }
        }
    }

    private void tickDone(Minecraft minecraft, long l) {
        if (!minecraft.player.getMainHandItem().is(Items.END_CRYSTAL)) {
            int i = this.findSlot(minecraft, Items.END_CRYSTAL);
            if (i == -1) {
                this.resetState();
            } else {
                this.swapTo(minecraft, i);
            }
        } else {
            if (minecraft.hitResult instanceof BlockHitResult blockHitResult) {
                BlockPos blockPos = blockHitResult.getBlockPos();
                BlockState blockState = minecraft.level.getBlockState(blockPos);
                boolean bl = blockState.is(Blocks.OBSIDIAN) || blockState.is(Blocks.BEDROCK);
                if (bl && l >= this.placeReadyAt) {
                    if (this.lastAttackedCrystalId != -1) {
                        if (this.crystalIsAlive(minecraft, this.lastAttackedCrystalId)) {
                            return;
                        }

                        this.lastAttackedCrystalId = -1;
                    }

                    if (!this.hasCrystalOnBlock(minecraft, blockPos)) {
                        this.simulateUse(minecraft);
                        this.placeReadyAt = l + this.placeDelayMs();
                    }
                }
            }

            if (minecraft.hitResult instanceof EntityHitResult entityHitResult
                    && entityHitResult.getEntity() instanceof EndCrystal endCrystal
                    && !endCrystal.isRemoved()
                    && endCrystal.isAlive()
                    && l >= this.breakReadyAt) {
                this.simulateAttack(minecraft);
                this.lastAttackedCrystalId = endCrystal.getId();
                this.breakReadyAt = l + this.breakDelayMs();
                this.handOffToAutoCrystal();
                this.resetState();
            }
        }
    }

    private void handOffToAutoCrystal() {
        AutoCrystal autoCrystal = (AutoCrystal) ModuleRegistry.get("Auto Crystal");
        if (autoCrystal != null && autoCrystal.isEnabled()) {
            autoCrystal.beginHandoff(this.savedSlot);
            this.savedSlot = -1;
        } else {
            this.restoreIn = 1;
        }
    }

    private void resetState() {
        this.stage = AutoHitCrystal.Stage.NONE;
        this.stageReadyAt = 0L;
        this.placeReadyAt = 0L;
        this.breakReadyAt = 0L;
        this.placedObsidian = false;
        this.expectedPlacementPos = null;
        this.lastAttackedCrystalId = -1;
    }

    private void restoreSlotNow(Minecraft minecraft) {
        if (this.savedSlot >= 0 && minecraft.player != null) {
            setSelected(minecraft.player.getInventory(), this.savedSlot);
        }

        this.savedSlot = -1;
    }

    private void simulateUse(Minecraft minecraft) {
        if (PlaceArbiter.tryPlace()) {
            AccessorCompat.addClick(minecraft.options.keyUse);
        }
    }

    private void simulateAttack(Minecraft minecraft) {
        if (minecraft.hitResult instanceof EntityHitResult entityHitResult) {
            minecraft.gameMode.attack(minecraft.player, entityHitResult.getEntity());
            Swings.attack(minecraft.player);
        }
    }

    private BlockPos resolvePlacementPos(Minecraft minecraft, BlockHitResult blockHitResult) {
        try {
            if (blockHitResult.getType() != Type.BLOCK) {
                return null;
            }

            BlockPos blockPos = blockHitResult.getBlockPos();
            BlockState blockState = minecraft.level.getBlockState(blockPos);
            if (blockState.isAir()) {
                return null;
            }

            Direction direction = blockHitResult.getDirection();
            return blockState.canBeReplaced() ? blockPos : blockPos.relative(direction);
        } catch (Exception exception) {
            return null;
        }
    }

    private EndCrystal findCrystalAbove(Minecraft minecraft, BlockPos blockPos) {
        AABB aABB = new AABB(blockPos.above()).inflate(0.2, 1.0, 0.2);

        for (EndCrystal endCrystal : minecraft.level.getEntitiesOfClass(EndCrystal.class, aABB)) {
            if (!endCrystal.isRemoved()
                    && BlockPos.containing(endCrystal.position()).below().equals(blockPos)) {
                return endCrystal;
            }
        }

        return null;
    }

    private boolean hasCrystalOnBlock(Minecraft minecraft, BlockPos blockPos) {
        return this.findCrystalAbove(minecraft, blockPos) != null;
    }

    private boolean crystalIsAlive(Minecraft minecraft, int i) {
        return minecraft.level.getEntity(i) instanceof EndCrystal endCrystal
                && !endCrystal.isRemoved()
                && endCrystal.isAlive();
    }

    private void setRightClickDelay(Minecraft minecraft, int i) {
        if (RIGHT_CLICK_DELAY_FIELD != null) {
            try {
                RIGHT_CLICK_DELAY_FIELD.setInt(minecraft, i);
            } catch (IllegalAccessException illegalAccessException) {
            }
        }
    }

    private boolean workWithAllows(Minecraft minecraft) {
        boolean bl = (Boolean) this.getSetting("Work with Crystal", true);
        boolean bl1 = (Boolean) this.getSetting("Work with Obsidian", true);
        boolean bl2 = (Boolean) this.getSetting("Work with Sword", true);
        boolean bl3 = (Boolean) this.getSetting("Work with Totem", true);
        boolean bl4 = (Boolean) this.getSetting("Work with Fist", true);
        if (!bl && !bl1 && !bl2 && !bl3 && !bl4) {
            return true;
        } else {
            ItemStack itemStack = minecraft.player.getMainHandItem();
            if (bl && itemStack.is(Items.END_CRYSTAL)) {
                return true;
            } else if (bl1 && itemStack.is(Items.OBSIDIAN)) {
                return true;
            } else if (bl2 && itemStack.is(ItemTags.SWORDS)) {
                return true;
            } else {
                return bl3 && itemStack.is(Items.TOTEM_OF_UNDYING)
                        ? true
                        : bl4 && itemStack.isEmpty();
            }
        }
    }

    private boolean hasCrystalInHotbar(Minecraft minecraft) {
        return this.findSlot(minecraft, Items.END_CRYSTAL) != -1;
    }

    private boolean hasObsidianInHotbar(Minecraft minecraft) {
        return this.findSlot(minecraft, Items.OBSIDIAN) != -1
                || this.findSlot(minecraft, Items.BEDROCK) != -1;
    }

    private int findSlot(Minecraft minecraft, Item item) {
        for (int i = 0; i < 9; i++) {
            if (minecraft.player.getInventory().getItem(i).is(item)) {
                return i;
            }
        }

        return -1;
    }

    private void swapTo(Minecraft minecraft, int i) {
        if (this.savedSlot == -1) {
            this.savedSlot = getSelected(minecraft.player.getInventory());
        }

        setSelected(minecraft.player.getInventory(), i);
    }

    private static int getSelected(Inventory inventory) {
        return InventoryHelper.getSelected(inventory);
    }

    private static void setSelected(Inventory inventory, int i) {
        InventoryHelper.setSelected(inventory, i);
    }

    private long placeObsidianDelayMs() {
        return this.randomMs("Place Obsidian Delay", 0L, 25L);
    }

    private long placeDelayMs() {
        return this.randomMs("Place Delay", 0L, 25L);
    }

    private long breakDelayMs() {
        return this.randomMs("Break Delay", 0L, 25L);
    }

    private long randomMs(String string, long l, long m) {
        String string1 = String.valueOf(string);
        long n = toLong(this.getSetting(string1 + "_lo", l));
        String string2 = String.valueOf(string);
        long o = toLong(this.getSetting(string2 + "_hi", m));
        if (o < n) {
            o = n;
        }

        return n == o ? n : n + this.rng.nextLong(o - n + 1L);
    }

    private static long toLong(Object object) {
        if (object == null) {
            return 0L;
        } else if (object instanceof Number number) {
            return number.longValue();
        } else {
            try {
                return Long.parseLong(object.toString());
            } catch (NumberFormatException numberFormatException) {
                return 0L;
            }
        }
    }

    private enum Stage {
        NONE,
        SWITCH_OBSIDIAN,
        PLACE_OBSIDIAN,
        SWITCH_CRYSTAL,
        DONE;

        private static AutoHitCrystal.Stage[] $values() {
            return new AutoHitCrystal.Stage[] {
                NONE, SWITCH_OBSIDIAN, PLACE_OBSIDIAN, SWITCH_CRYSTAL, DONE
            };
        }

    }
}
