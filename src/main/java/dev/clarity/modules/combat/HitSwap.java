package dev.clarity.modules.combat;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.Random;
import dev.clarity.EventStartAttack;
import dev.clarity.PerAttackEvents;
import dev.clarity.PerFrameEvents;
import dev.clarity.compat.Swings;
import dev.clarity.config.ClarityConfig;
import dev.clarity.friends.Friends;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.utility.Targets;
import dev.clarity.util.AccessorCompat;
import dev.clarity.util.InventoryHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public class HitSwap extends ModuleBase {
    private static final double DEFAULT_DYNAMIC_THRESHOLD = -0.25;
    private HitSwap.Phase phase = HitSwap.Phase.IDLE;
    private long phaseStart = 0L;
    private int originalSlot = -1;
    private int maceSlot = -1;
    private LivingEntity slamTarget = null;
    private int slamTick = -1;
    private final Random rng = new Random();
    private int reachRestore = -1;
    private long reachAt = 0L;
    private long reachDelay = 0L;
    private boolean reachActive = false;
    private static HitSwap INSTANCE;

    public HitSwap() {
        super("Hit Swap", "Combat");
        INSTANCE = this;
        PerAttackEvents.register(this::onAttack);
        PerFrameEvents.register(this::onFrame);
    }

    private boolean spearReach() {
        return "Spear Reach".equals(this.getSetting("Mode", "Breach"));
    }

    private void onFrame() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null) {
            LocalPlayer localPlayer = minecraft.player;
            long l = System.currentTimeMillis();
            if (this.reachActive) {
                boolean bl = AccessorCompat.getClickCount(minecraft.options.keyAttack) == 0;
                if (bl && l - this.reachAt >= this.reachDelay
                        || l - this.reachAt >= this.reachDelay + 500L
                        || !this.isEnabled()) {
                    if (this.reachRestore >= 0) {
                        InventoryHelper.setSelected(localPlayer.getInventory(), this.reachRestore);
                    }

                    this.reachRestore = -1;
                    this.reachActive = false;
                }
            }
        } else {
            this.reachActive = false;
            this.reachRestore = -1;
        }
    }

    public static HitResult spearReachHit(LocalPlayer localPlayer, HitResult hitResult) {
        HitSwap hitSwap = INSTANCE;
        return hitSwap != null
                        && hitSwap.isEnabled()
                        && !hitSwap.reachActive
                        && hitSwap.spearReach()
                ? hitSwap.trySpearReach(localPlayer, hitResult)
                : null;
    }

    private HitResult trySpearReach(LocalPlayer localPlayer, HitResult hitResult) {
        if (hitResult instanceof EntityHitResult) {
            return null;
        }

        if (localPlayer.isUsingItem()) {
            return null;
        }

        if (isSpear(localPlayer.getMainHandItem())) {
            return null;
        }

        if ((Boolean) this.getSetting("Only Weapon", false) && !isWeapon(localPlayer)) {
            return null;
        }

        long l = System.currentTimeMillis();
        Inventory inventory = localPlayer.getInventory();
        int i = this.findSpearSlot(inventory, localPlayer);
        if (i < 0) {
            return null;
        }

        if (localPlayer.cannotAttackWithItem(inventory.getItem(i), 0)) {
            return null;
        }

        if (localPlayer
                        .getAttackRangeWith(inventory.getItem(i))
                        .getClosesetHit(
                                localPlayer,
                                1.0F,
                                entity -> !entity.isSpectator() && entity.isPickable())
                instanceof EntityHitResult entityHitResult) {
            if (entityHitResult.getEntity() instanceof LivingEntity livingEntity) {
                if (this.isTargetTypeAllowed(livingEntity)
                        && Targets.isTargetAllowed(livingEntity, localPlayer)) {
                    int j = InventoryHelper.getSelected(inventory);
                    InventoryHelper.setSelected(inventory, i);
                    if ((Boolean) this.getSetting("Swap Back", true) && j != i) {
                        this.reachRestore = j;
                        this.reachAt = l;
                        this.reachDelay =
                                this.randomIn(
                                        (Integer) this.getSetting("Swap Back Delay_lo", 100),
                                        (Integer) this.getSetting("Swap Back Delay_hi", 150));
                        this.reachActive = true;
                    }

                    return entityHitResult;
                } else {
                    return null;
                }
            } else {
                return null;
            }
        } else {
            return null;
        }
    }

    private static boolean isSpear(ItemStack itemStack) {
        return !itemStack.isEmpty()
                && itemStack.has(DataComponents.KINETIC_WEAPON)
                && itemStack.has(DataComponents.ATTACK_RANGE);
    }

    private int findSpearSlot(Inventory inventory, LocalPlayer localPlayer) {
        Holder holder = null;

        try {
            holder =
                    localPlayer
                                    .level()
                                    .registryAccess()
                                    .lookupOrThrow(Registries.ENCHANTMENT)
                                    .get(Enchantments.LUNGE)
                                    .orElse(null);
        } catch (Exception exception) {
        }

        boolean bl = (Boolean) this.getSetting("Non-Lunge Only", false);
        int i = -1;

        for (int j = 0; j < 9; j++) {
            ItemStack itemStack = inventory.getItem(j);
            if (isSpear(itemStack)) {
                boolean bl1 =
                        holder != null
                                && EnchantmentHelper.getItemEnchantmentLevel(holder, itemStack) > 0;
                if (!bl1) {
                    return j;
                }

                if (i < 0) {
                    i = j;
                }
            }
        }

        return bl ? -1 : i;
    }

    @Override
    public void onEnable() {
        this.resetState(Minecraft.getInstance());
    }

    @Override
    public void onDisable() {
        this.resetState(Minecraft.getInstance());
    }

    private void resetState(Minecraft minecraft) {
        if (minecraft.player != null && this.originalSlot >= 0) {
            InventoryHelper.setSelected(minecraft.player.getInventory(), this.originalSlot);
        }

        if (minecraft.player != null && this.reachRestore >= 0) {
            InventoryHelper.setSelected(minecraft.player.getInventory(), this.reachRestore);
        }

        this.reachRestore = -1;
        this.reachActive = false;
        this.phase = HitSwap.Phase.IDLE;
        this.phaseStart = 0L;
        this.originalSlot = -1;
        this.maceSlot = -1;
        this.slamTarget = null;
    }

    private void onAttack(EventStartAttack eventStartAttack) {
        if (this.isEnabled()) {
            if (!this.spearReach()) {
                if (this.phase == HitSwap.Phase.IDLE) {
                    Entity entity = eventStartAttack.getTarget();
                    if (entity != null) {
                        if (this.isTargetTypeAllowed(entity)) {
                            if (entity instanceof LivingEntity livingEntity) {
                                if (!Friends.isProtected(livingEntity)) {
                                    Minecraft minecraft = Minecraft.getInstance();
                                    if (minecraft.player != null) {
                                        if (!(Boolean) this.getSetting("Only Weapon", false)
                                                || isWeapon(minecraft.player)) {
                                            boolean bl =
                                                    (Boolean) this.getSetting("Stun Slam", false)
                                                            && isEntityShielding(livingEntity);
                                            boolean bl1 =
                                                    !bl
                                                            && (Boolean)
                                                                    this.getSetting(
                                                                            "Check Shield", false);
                                            if (!bl1 || !isEntityShielding(livingEntity)) {
                                                this.originalSlot =
                                                        InventoryHelper.getSelected(
                                                                minecraft.player.getInventory());
                                                boolean bl2 =
                                                        this.wantsDensityMace(minecraft.player);
                                                this.maceSlot =
                                                        this.findMaceSlot(
                                                                minecraft.player.getInventory(),
                                                                bl2);
                                                if (this.maceSlot >= 0) {
                                                    if (bl) {
                                                        int i =
                                                                findAxeSlot(
                                                                        minecraft.player
                                                                                .getInventory());
                                                        if (i < 0) {
                                                            return;
                                                        }

                                                        this.slamTarget = livingEntity;
                                                        this.slamTick = minecraft.player.tickCount;
                                                        if (i != this.originalSlot) {
                                                            InventoryHelper.setSelected(
                                                                    minecraft.player.getInventory(),
                                                                    i);
                                                        }

                                                        this.setPhase(
                                                                HitSwap.Phase.SLAM_WAIT_TO_FIRE);
                                                    } else {
                                                        InventoryHelper.setSelected(
                                                                minecraft.player.getInventory(),
                                                                this.maceSlot);
                                                        int k =
                                                                (Integer)
                                                                        this.getSetting("Swap Delay_lo", 0);
                                                        int j =
                                                                (Integer)
                                                                        this.getSetting(
                                                                                "Swap Delay_hi", 0);
                                                        if (k == 0 && j == 0) {
                                                            this.scheduleRestore();
                                                        } else {
                                                            this.setPhase(HitSwap.Phase.WAIT_SWAP);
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

    @Override
    public void onTick() {
        if (this.isEnabled()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null) {
                long l = System.currentTimeMillis();
                switch (this.phase) {
                    case WAIT_SWAP:
                        int m = (Integer) this.getSetting("Swap Delay_lo", 0);
                        int o = (Integer) this.getSetting("Swap Delay_hi", 0);
                        if (l - this.phaseStart >= this.randomIn(m, o)) {
                            this.scheduleRestore();
                        }
                        break;
                    case WAIT_RESTORE:
                        int k = (Integer) this.getSetting("Swap Back Delay_lo", 100);
                        int n = (Integer) this.getSetting("Swap Back Delay_hi", 150);
                        if (l - this.phaseStart >= this.randomIn(k, n)) {
                            this.restoreSlot(minecraft);
                        }
                        break;
                    case SLAM_WAIT_TO_FIRE:
                        if (minecraft.player.tickCount > this.slamTick) {
                            if (this.maceSlot >= 0) {
                                InventoryHelper.setSelected(
                                        minecraft.player.getInventory(), this.maceSlot);
                            }

                            if (this.slamTarget != null && this.slamTarget.isAlive()) {
                                fireAttack(minecraft, this.slamTarget);
                            }

                            this.slamTarget = null;
                            boolean bl = (Boolean) this.getSetting("Swap Back", true);
                            if (bl && this.originalSlot >= 0) {
                                this.setPhase(HitSwap.Phase.SLAM_WAIT_RESTORE);
                            } else {
                                this.originalSlot = -1;
                                this.phase = HitSwap.Phase.IDLE;
                            }
                        }
                        break;
                    case SLAM_WAIT_RESTORE:
                        int i = (Integer) this.getSetting("Swap Back Delay_lo", 100);
                        int j = (Integer) this.getSetting("Swap Back Delay_hi", 150);
                        if (l - this.phaseStart >= this.randomIn(i, j)) {
                            this.restoreSlot(minecraft);
                        }
                }
            }
        }
    }

    private void setPhase(HitSwap.Phase phase) {
        this.phase = phase;
        this.phaseStart = System.currentTimeMillis();
    }

    private void scheduleRestore() {
        boolean bl = (Boolean) this.getSetting("Swap Back", true);
        if (bl && this.originalSlot >= 0) {
            this.setPhase(HitSwap.Phase.WAIT_RESTORE);
        } else {
            this.originalSlot = -1;
            this.phase = HitSwap.Phase.IDLE;
        }
    }

    private void restoreSlot(Minecraft minecraft) {
        if (this.originalSlot >= 0 && minecraft.player != null) {
            InventoryHelper.setSelected(minecraft.player.getInventory(), this.originalSlot);
            this.originalSlot = -1;
        }

        this.phase = HitSwap.Phase.IDLE;
    }

    private static void fireAttack(Minecraft minecraft, LivingEntity livingEntity) {
        if (minecraft.player != null) {
            minecraft.gameMode.attack(minecraft.player, livingEntity);
            Swings.attack(minecraft.player);
            minecraft.player.resetAttackStrengthTicker();
        }
    }

    private static boolean isEntityShielding(LivingEntity livingEntity) {
        if (livingEntity.isBlocking()) {
            return true;
        }

        if (!livingEntity.isUsingItem()) {
            return false;
        }

        ItemStack itemStack = livingEntity.getUseItem();
        return !itemStack.isEmpty() && itemStack.is(Items.SHIELD)
                ? livingEntity.getTicksUsingItem() >= 5
                : false;
    }

    private boolean wantsDensityMace(LocalPlayer localPlayer) {
        String string = (String) this.getSetting("Mode", "Breach");

        return switch (string) {
            case "Density" -> true;
            case "Dynamic" -> {
                double d = localPlayer.getDeltaMovement().y;
                double e = (Double) this.getSetting("Dynamic Threshold", -0.25);
                yield d < e;
            }
            default -> false;
        };
    }

    private int findMaceSlot(Inventory inventory, boolean bl) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return -1;
        }

        String string = (String) this.getSetting("Mode", "Breach");
        if ("Any".equals(string)) {
            for (int k = 0; k < 9; k++) {
                ItemStack itemStack1 = inventory.getItem(k);
                if (!itemStack1.isEmpty() && itemStack1.is(Items.MACE)) {
                    return k;
                }
            }

            return -1;
        } else {
            Registry registry;
            try {
                registry = minecraft.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
            } catch (Exception exception) {
                return -1;
            }

            Holder holder = resolveEnchant(registry, bl);
            int i = -1;

            for (int j = 0; j < 9; j++) {
                ItemStack itemStack = inventory.getItem(j);
                if (!itemStack.isEmpty() && itemStack.is(Items.MACE)) {
                    if (holder != null
                            && EnchantmentHelper.getItemEnchantmentLevel(holder, itemStack) > 0) {
                        return j;
                    }

                    if (i < 0) {
                        i = j;
                    }
                }
            }

            return i;
        }
    }

    private static int findAxeSlot(Inventory inventory) {
        for (int i = 0; i < 9; i++) {
            ItemStack itemStack = inventory.getItem(i);
            if (!itemStack.isEmpty() && itemStack.is(ItemTags.AXES)) {
                return i;
            }
        }

        return -1;
    }

    private static Holder resolveEnchant(Registry registry, boolean bl) {
        try {
            Optional<Holder> optional =
                    bl ? registry.get(Enchantments.DENSITY) : registry.get(Enchantments.BREACH);
            return (Holder) optional.orElse(null);
        } catch (Exception exception) {
            return null;
        }
    }

    private static boolean isWeapon(LocalPlayer localPlayer) {
        ItemStack itemStack = localPlayer.getMainHandItem();
        return itemStack.isEmpty()
                ? false
                : itemStack.is(ItemTags.SWORDS)
                        || itemStack.is(ItemTags.AXES)
                        || itemStack.is(ItemTags.MACE_ENCHANTABLE)
                        || itemStack.getItem() instanceof TridentItem;
    }

    private boolean isTargetTypeAllowed(Entity entity) {
        boolean bl = this.isTargeting("Players");
        boolean bl1 = this.isTargeting("Mobs");
        boolean bl2 = this.isTargeting("Entities");
        if (entity instanceof Player) {
            return bl;
        } else if (entity instanceof Mob) {
            return bl1;
        } else {
            return entity instanceof LivingEntity ? bl2 : bl2;
        }
    }

    private boolean isTargeting(String string) {
        try {
            JsonObject jsonObject = ClarityConfig.getCurrent().getAsJsonObject("Hit Swap");
            if (jsonObject == null) {
                return true;
            }

            JsonObject jsonObject1 = jsonObject.getAsJsonObject("values");
            if (jsonObject1 == null) {
                return true;
            }

            JsonElement jsonElement = jsonObject1.get("Targets");
            if (jsonElement != null && jsonElement.isJsonArray()) {
                for (JsonElement jsonElement1 : jsonElement.getAsJsonArray()) {
                    if (jsonElement1.isJsonPrimitive()
                            && jsonElement1.getAsString().equals(string)) {
                        return true;
                    }
                }

                return false;
            } else {
                return true;
            }
        } catch (Exception exception) {
            return true;
        }
    }

    private int randomIn(int i, int j) {
        return j <= i ? i : i + this.rng.nextInt(j - i + 1);
    }

    private enum Phase {
        IDLE,
        WAIT_SWAP,
        WAIT_RESTORE,
        SLAM_WAIT_TO_FIRE,
        SLAM_WAIT_RESTORE;

        private static HitSwap.Phase[] $values() {
            return new HitSwap.Phase[] {
                IDLE, WAIT_SWAP, WAIT_RESTORE, SLAM_WAIT_TO_FIRE, SLAM_WAIT_RESTORE
            };
        }

    }
}
