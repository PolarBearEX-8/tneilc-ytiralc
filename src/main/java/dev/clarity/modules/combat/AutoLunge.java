package dev.clarity.modules.combat;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import dev.clarity.PerFrameEvents;
import dev.clarity.compat.GLFW;
import dev.clarity.compat.Swings;
import dev.clarity.keybind.KeybindHandler;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.ModuleRegistry;
import dev.clarity.util.AccessorCompat;
import dev.clarity.util.InventoryHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;

public class AutoLunge extends ModuleBase {
    private static final ResourceKey LUNGE_KEY =
            ResourceKey.create(Registries.ENCHANTMENT, Identifier.withDefaultNamespace("lunge"));
    private AutoLunge.Phase phase = AutoLunge.Phase.IDLE;
    private long phaseStart = 0L;
    private long phaseDelay = 0L;
    private int originalSlot = -1;
    private boolean bindWasDown = false;
    private boolean looping = false;
    private int grimRestoreSlot = -1;
    private int grimSpearSlot = -1;
    private boolean grimPending = false;
    private boolean grimHeld = false;
    private long lastGrimFire = 0L;
    private long grimInterval = 50L;
    private final Random random = new Random();
    private int grimPresses = 0;
    private int normalPresses = 0;
    private float grimTicker = 100.0F;
    private float lastScale = 1.0F;
    private final Map<Item, Float> spearDelay = new HashMap<>();
    private int heldSlotLast = -1;
    private int heldSlotTicks = 0;
    private long grimQueuedAt = 0L;
    private static final long GRIM_QUEUE_TIMEOUT_MS = 2500L;
    private static final float UNKNOWN_SPEAR_DELAY = 20.0F;

    public AutoLunge() {
        super("Auto Lunge", "combat");
        PerFrameEvents.register(this::onFrame);
    }

    @Override
    public void onEnable() {
        this.phase = AutoLunge.Phase.IDLE;
        this.phaseStart = 0L;
        this.originalSlot = -1;
        this.bindWasDown = false;
        this.looping = false;
    }

    @Override
    public void onDisable() {
        Minecraft minecraft = Minecraft.getInstance();
        this.restoreGrimSlot(minecraft);
        if (minecraft.player != null && this.originalSlot != -1) {
            InventoryHelper.setSelected(minecraft.player.getInventory(), this.originalSlot);
        }

        this.phase = AutoLunge.Phase.IDLE;
        this.originalSlot = -1;
        this.bindWasDown = false;
        this.looping = false;
    }

    private void onFrame() {
        Minecraft minecraft = Minecraft.getInstance();
        if (this.isEnabled()) {
            if (minecraft.player != null && minecraft.level != null) {
                if (minecraft.gui.screen() == null) {
                    LocalPlayer localPlayer = minecraft.player;
                    long l = System.currentTimeMillis();
                    if (this.phase == AutoLunge.Phase.IDLE
                            && "Grim".equals(this.getSetting("Mode", "Normal"))) {
                        this.pollGrimBind(minecraft);
                    } else {
                        if (this.phase != AutoLunge.Phase.IDLE
                                && !(Boolean) this.getSetting("Bind Hold Loop", false)) {
                            boolean bl =
                                    isBindDown(
                                            minecraft,
                                            (String) this.getSetting("Lunge Bind", "NONE"));
                            if (bl && !this.bindWasDown) {
                                this.normalPresses = Math.min(this.normalPresses + 1, 8);
                            }

                            this.bindWasDown = bl;
                        }

                        if (this.phase == AutoLunge.Phase.SWAP_BACK_WAITING) {
                            boolean bl4 =
                                    AccessorCompat.getClickCount(minecraft.options.keyAttack) == 0;
                            boolean bl5 = l - this.phaseStart >= this.phaseDelay;
                            boolean bl6 = l - this.phaseStart >= this.phaseDelay + 500L;
                            if (bl4 && bl5 || bl6) {
                                if (this.originalSlot != -1) {
                                    InventoryHelper.setSelected(
                                            localPlayer.getInventory(), this.originalSlot);
                                    this.originalSlot = -1;
                                }

                                this.phase = AutoLunge.Phase.IDLE;
                                this.looping = true;
                                this.phaseStart = l;
                            }
                        } else if (this.phase == AutoLunge.Phase.HOLD_LOOP_WAITING) {
                            String string1 = (String) this.getSetting("Lunge Bind", "NONE");
                            if (!isBindDown(minecraft, string1)) {
                                this.phase = AutoLunge.Phase.IDLE;
                                this.looping = false;
                            } else {
                                if (l - this.phaseStart >= this.phaseDelay) {
                                    if (localPlayer.getAttackStrengthScale(0.0F)
                                            >= this.cooldownThreshold()) {
                                        this.executeLunge(minecraft, localPlayer);
                                    } else {
                                        this.phase = AutoLunge.Phase.IDLE;
                                        this.looping = false;
                                    }
                                }
                            }
                        } else if (this.phase == AutoLunge.Phase.SWAP_WAITING) {
                            if (l - this.phaseStart >= this.phaseDelay) {
                                this.executeLunge(minecraft, localPlayer);
                            }
                        } else {
                            String string = (String) this.getSetting("Lunge Bind", "NONE");
                            boolean bl1 = isBindDown(minecraft, string);
                            boolean bl2 = (Boolean) this.getSetting("Bind Hold Loop", false);
                            if (bl2) {
                                if (!bl1) {
                                    this.bindWasDown = false;
                                    this.looping = false;
                                    return;
                                }

                                this.looping = true;
                                this.triggerLunge(minecraft, localPlayer, l);
                            } else {
                                boolean bl3 = bl1 && !this.bindWasDown;
                                this.bindWasDown = bl1;
                                if (!bl3) {
                                    if (this.normalPresses <= 0) {
                                        return;
                                    }

                                    this.normalPresses--;
                                }

                                this.triggerLunge(minecraft, localPlayer, l);
                            }
                        }
                    }
                }
            }
        }
    }

    private void pollGrimBind(Minecraft minecraft) {
        boolean bl = isBindDown(minecraft, (String) this.getSetting("Lunge Bind", "NONE"));
        boolean bl1 = (Boolean) this.getSetting("Bind Hold Loop", false);
        if (bl1) {
            this.grimHeld = bl;
            if (!bl) {
                this.bindWasDown = false;
            }
        } else {
            if (bl && !this.bindWasDown) {
                this.grimPresses = Math.min(this.grimPresses + 1, 8);
            }

            this.bindWasDown = bl;
        }
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        boolean bl = this.isEnabled() && "Grim".equals(this.getSetting("Mode", "Normal"));
        LocalPlayer localPlayer = minecraft.player;
        if (localPlayer != null) {
            this.trackCharge(localPlayer);
        }

        boolean bl1 = false;
        if (bl
                && localPlayer != null
                && minecraft.level != null
                && minecraft.gui.screen() == null) {
            long l = System.currentTimeMillis();
            boolean bl2 = (Boolean) this.getSetting("Bind Hold Loop", false);
            if (bl2) {
                if (this.grimHeld
                        && this.grimQueuedAt == 0L
                        && l - this.lastGrimFire >= this.grimInterval) {
                    this.grimQueuedAt = l;
                }

                if (!this.grimHeld) {
                    this.grimQueuedAt = 0L;
                }
            } else if (this.grimPresses > 0 && this.grimQueuedAt == 0L) {
                this.grimPresses--;
                this.grimQueuedAt = l;
            }

            if (this.grimQueuedAt != 0L) {
                if (l - this.grimQueuedAt > 2500L) {
                    this.grimQueuedAt = 0L;
                } else if (this.grimReady(localPlayer)) {
                    this.grimQueuedAt = 0L;
                    this.lastGrimFire = l;
                    this.grimInterval =
                            Math.max(
                                    50,
                                    this.randomDelay(
                                            (Integer) this.getSetting("Hold Loop Delay_lo", 0),
                                            (Integer) this.getSetting("Hold Loop Delay_hi", 100)));
                    bl1 = this.sendGrimLunge(minecraft, localPlayer);
                }
            }
        } else {
            this.grimPending = false;
            this.grimPresses = 0;
            this.grimQueuedAt = 0L;
            if (!bl) {
                this.grimHeld = false;
            }
        }

        if (this.grimRestoreSlot != -1 && !bl1) {
            this.restoreGrimSlot(minecraft);
        }
    }

    private void trackCharge(LocalPlayer localPlayer) {
        float f = localPlayer.getAttackStrengthScale(0.0F);
        float g = Math.max(1.0F, localPlayer.getCurrentItemAttackStrengthDelay());
        if (f + 1.0E-4F < this.lastScale) {
            this.grimTicker = f * g;
        } else if (f < 0.999F) {
            this.grimTicker = f * g;
        } else {
            this.grimTicker++;
        }

        this.lastScale = f;
        int i = InventoryHelper.getSelected(localPlayer.getInventory());
        this.heldSlotTicks = i == this.heldSlotLast ? this.heldSlotTicks + 1 : 0;
        this.heldSlotLast = i;
        ItemStack itemStack = localPlayer.getInventory().getItem(i);
        if (this.heldSlotTicks >= 1
                && !itemStack.isEmpty()
                && this.getLungeLevel(itemStack, localPlayer) > 0) {
            this.spearDelay.put(itemStack.getItem(), g);
        }
    }

    private boolean grimReady(LocalPlayer localPlayer) {
        if (!localPlayer.isInWater() && !localPlayer.isFallFlying() && !localPlayer.isPassenger()) {
            int i = this.findBestSpearSlot(localPlayer);
            if (i < 0) {
                return false;
            }

            Float float_ =
                    (Float) this.spearDelay.get(localPlayer.getInventory().getItem(i).getItem());
            float f = float_ != null ? float_ : 20.0F;
            float g =
                    Math.clamp(((Integer) this.getSetting("Charge %", 95)).intValue(), 1, 100)
                            / 100.0F;
            return this.grimTicker >= f * g + 1.0F;
        } else {
            return false;
        }
    }

    private boolean sendGrimLunge(Minecraft minecraft, LocalPlayer localPlayer) {
        int i = this.findBestSpearSlot(localPlayer);
        if (i < 0) {
            return false;
        }

        Inventory inventory = localPlayer.getInventory();
        int j = InventoryHelper.getSelected(inventory);
        int k = this.grimRestoreSlot != -1 ? this.grimRestoreSlot : j;
        boolean bl = (Boolean) this.getSetting("Swap Back", true);
        if (i != j) {
            InventoryHelper.setSelected(inventory, i);
            this.syncCarriedItem(minecraft, i);
        }

        int l = Math.clamp(((Integer) this.getSetting("Stabs Per Swap", 1)).intValue(), 1, 100);

        for (int m = 0; m < l; m++) {
            localPlayer.connection.send(
                    new ServerboundPlayerActionPacket(Action.STAB, BlockPos.ZERO, Direction.DOWN));
            Swings.local(localPlayer);
        }

        localPlayer.resetAttackStrengthTicker();
        this.grimTicker = 0.0F;
        this.lastScale = 0.0F;
        if (i != k && bl) {
            this.grimRestoreSlot = k;
            this.grimSpearSlot = i;
        } else {
            this.grimRestoreSlot = -1;
        }

        return true;
    }

    private void syncCarriedItem(Minecraft minecraft, int i) {
        if (minecraft.gameMode != null) {
            try {
                AccessorCompat.ensureHasSentCarriedItem(minecraft.gameMode);
                return;
            } catch (Throwable throwable) {
            }
        }

        minecraft.player.connection.send(new ServerboundSetCarriedItemPacket(i));
    }

    private void restoreGrimSlot(Minecraft minecraft) {
        int i = this.grimRestoreSlot;
        this.grimRestoreSlot = -1;
        if (i >= 0 && minecraft.player != null) {
            Inventory inventory = minecraft.player.getInventory();
            int j = InventoryHelper.getSelected(inventory);
            if (j == this.grimSpearSlot && j != i) {
                InventoryHelper.setSelected(inventory, i);
                this.syncCarriedItem(minecraft, i);
            }
        }
    }

    private float cooldownThreshold() {
        int i = (Integer) this.getSetting("Cooldown %", 85);
        return Math.clamp(i, 0, 100) / 100.0F;
    }

    private void triggerLunge(Minecraft minecraft, LocalPlayer localPlayer, long l) {
        int i = this.findBestSpearSlot(localPlayer);
        if (i >= 0) {
            boolean bl = (Boolean) this.getSetting("Bind Hold Loop", false);
            if (bl && this.looping) {
                if (localPlayer.getAttackStrengthScale(0.0F) >= this.cooldownThreshold()
                        && this.phase == AutoLunge.Phase.IDLE) {
                    this.originalSlot = InventoryHelper.getSelected(localPlayer.getInventory());
                    this.phase = AutoLunge.Phase.HOLD_LOOP_WAITING;
                    this.phaseStart = l;
                    this.phaseDelay =
                            this.randomDelay(
                                    (Integer) this.getSetting("Hold Loop Delay_lo", 0),
                                    (Integer) this.getSetting("Hold Loop Delay_hi", 100));
                }
            } else if (!(localPlayer.getAttackStrengthScale(0.0F) < this.cooldownThreshold())) {
                this.originalSlot = InventoryHelper.getSelected(localPlayer.getInventory());
                long m =
                        this.randomDelay(
                                (Integer) this.getSetting("Swap Delay_lo", 0),
                                (Integer) this.getSetting("Swap Delay_hi", 0));
                if (m == 0L) {
                    this.executeLunge(minecraft, localPlayer);
                } else {
                    this.phase = AutoLunge.Phase.SWAP_WAITING;
                    this.phaseStart = l;
                    this.phaseDelay = m;
                }
            }
        }
    }

    private void executeLunge(Minecraft minecraft, LocalPlayer localPlayer) {
        Inventory inventory = localPlayer.getInventory();
        boolean bl = (Boolean) this.getSetting("Swap Back", true);
        int i = this.findBestSpearSlot(localPlayer);
        if (i < 0) {
            if (this.originalSlot != -1) {
                InventoryHelper.setSelected(inventory, this.originalSlot);
                this.originalSlot = -1;
            }

            this.phase = AutoLunge.Phase.IDLE;
            this.looping = false;
        } else {
            InventoryHelper.setSelected(inventory, i);
            AccessorCompat.addClick(minecraft.options.keyAttack);
            if (bl && this.originalSlot != -1 && this.originalSlot != i) {
                this.phase = AutoLunge.Phase.SWAP_BACK_WAITING;
                this.phaseStart = System.currentTimeMillis();
                this.phaseDelay =
                        this.randomDelay(
                                (Integer) this.getSetting("Swap Back Delay_lo", 100),
                                (Integer) this.getSetting("Swap Back Delay_hi", 100));
            } else {
                this.originalSlot = -1;
                this.phase = AutoLunge.Phase.IDLE;
                this.looping = true;
                this.phaseStart = System.currentTimeMillis();
            }
        }
    }

    private int findBestSpearSlot(LocalPlayer localPlayer) {
        Inventory inventory = localPlayer.getInventory();
        int i = -1;
        int j = 0;

        for (int k = 0; k < 9; k++) {
            ItemStack itemStack = inventory.getItem(k);
            if (!itemStack.isEmpty()) {
                int l = this.getLungeLevel(itemStack, localPlayer);
                if (l > j) {
                    j = l;
                    i = k;
                }
            }
        }

        return i;
    }

    private int getLungeLevel(ItemStack itemStack, LocalPlayer localPlayer) {
        try {
            RegistryAccess registryAccess = localPlayer.level().registryAccess();
            var registry = registryAccess.lookupOrThrow(Registries.ENCHANTMENT);
            Optional<Holder> optional = registry.get(LUNGE_KEY);
            if (optional.isEmpty()) {
                return 0;
            }

            Holder holder = (Holder) optional.get();
            ItemEnchantments itemEnchantments =
                    (ItemEnchantments) itemStack.get(DataComponents.ENCHANTMENTS);
            return itemEnchantments == null ? 0 : itemEnchantments.getLevel(holder);
        } catch (Exception exception) {
            return 0;
        }
    }

    public static boolean wantsHotbarKey(int i) {
        if (ModuleRegistry.get("Auto Lunge") instanceof AutoLunge autoLunge
                && autoLunge.isEnabled()) {
            Object object = autoLunge.getSetting("Lunge Bind", "NONE");
            if (object == null) {
                return false;
            }

            String string = String.valueOf(object).trim();
            if (!string.equals(String.valueOf(i + 1))) {
                String string1 = String.valueOf(i + 1);
                if (!string.equalsIgnoreCase("slot " + string1)) {
                    return false;
                }
            }

            return true;
        } else {
            return false;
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

    private int randomDelay(int i, int j) {
        return j <= i ? i : i + this.random.nextInt(j - i + 1);
    }

    private enum Phase {
        IDLE,
        HOLD_LOOP_WAITING,
        SWAP_WAITING,
        SWAP_BACK_WAITING;

        private static AutoLunge.Phase[] $values() {
            return new AutoLunge.Phase[] {IDLE, HOLD_LOOP_WAITING, SWAP_WAITING, SWAP_BACK_WAITING};
        }

    }
}
