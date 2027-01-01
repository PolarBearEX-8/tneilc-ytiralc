package dev.clarity.modules.combat;

import java.nio.charset.StandardCharsets;
import java.util.Random;
import java.util.WeakHashMap;
import dev.clarity.compat.Swings;
import dev.clarity.friends.Friends;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.utility.Targets;
import dev.clarity.util.InventoryHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public class ShieldBreaker extends ModuleBase {
    private static final WeakHashMap<LivingEntity, Long> shieldBrokenAt = new WeakHashMap<>();
    private static final long SHIELD_BROKEN_SUPPRESS_MS = 600L;
    private ShieldBreaker.Phase phase = ShieldBreaker.Phase.IDLE;
    private long phaseStart = 0L;
    private int originalSlot = -1;
    private final Random random = new Random();

    public ShieldBreaker() {
        super("Shield Breaker", "Combat");
    }

    @Override
    public void onEnable() {
        this.resetState(Minecraft.getInstance());
    }

    @Override
    public void onDisable() {
        Minecraft minecraft = Minecraft.getInstance();
        if (this.originalSlot != -1 && minecraft.player != null) {
            setSelected(minecraft.player.getInventory(), this.originalSlot);
        }

        this.resetState(minecraft);
    }

    private void resetState(Minecraft minecraft) {
        if (this.originalSlot != -1 && minecraft.player != null) {
            setSelected(minecraft.player.getInventory(), this.originalSlot);
        }

        this.phase = ShieldBreaker.Phase.IDLE;
        this.phaseStart = 0L;
        this.originalSlot = -1;
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (this.isEnabled()) {
            LocalPlayer localPlayer = minecraft.player;
            if (localPlayer != null && minecraft.level != null) {
                boolean bl = (Boolean) this.getSetting("Not in GUI", true);
                if (!bl || minecraft.gui.screen() == null) {
                    boolean bl1 = (Boolean) this.getSetting("Not While Using", true);
                    if (bl1 && localPlayer.isUsingItem()) {
                        if (this.phase != ShieldBreaker.Phase.IDLE) {
                            if (this.originalSlot != -1) {
                                setSelected(localPlayer.getInventory(), this.originalSlot);
                                this.originalSlot = -1;
                            }

                            this.phase = ShieldBreaker.Phase.IDLE;
                        }
                    } else {
                        String string = (String) this.getSetting("Mode", "Normal");
                        boolean bl2 = (Boolean) this.getSetting("Swap Back", false);
                        int i = (Integer) this.getSetting("Delay_lo", 50);
                        int j = (Integer) this.getSetting("Delay_hi", 75);
                        int k = (Integer) this.getSetting("Swap Back Delay_lo", 50);
                        int l = (Integer) this.getSetting("Swap Back Delay_hi", 75);
                        long m = System.currentTimeMillis();
                        if (this.phase == ShieldBreaker.Phase.WAITING_TO_RESTORE) {
                            if (m - this.phaseStart >= this.randomDelay(k, l)) {
                                if (this.originalSlot != -1) {
                                    setSelected(localPlayer.getInventory(), this.originalSlot);
                                    this.originalSlot = -1;
                                }

                                this.phase = ShieldBreaker.Phase.IDLE;
                            }
                        } else if (this.phase != ShieldBreaker.Phase.WAITING_TO_ATTACK) {
                            LivingEntity livingEntity1 = getCrosshairTarget(minecraft);
                            if (livingEntity1 != null && isBlocking(livingEntity1)) {
                                int n = findAxeSlot(localPlayer.getInventory());
                                if (n >= 0) {
                                    this.originalSlot = getSelected(localPlayer.getInventory());
                                    if (n == this.originalSlot) {
                                        this.originalSlot = -1;
                                        this.executeAttack(
                                                minecraft, localPlayer, livingEntity1, string, bl2);
                                    } else {
                                        setSelected(localPlayer.getInventory(), n);
                                        this.phase = ShieldBreaker.Phase.WAITING_TO_ATTACK;
                                        this.phaseStart = m;
                                    }
                                }
                            }
                        } else {
                            if (m - this.phaseStart >= this.randomDelay(i, j)) {
                                LivingEntity livingEntity = getCrosshairTarget(minecraft);
                                if (livingEntity == null || !isBlocking(livingEntity)) {
                                    if (this.originalSlot != -1) {
                                        setSelected(localPlayer.getInventory(), this.originalSlot);
                                        this.originalSlot = -1;
                                    }

                                    this.phase = ShieldBreaker.Phase.IDLE;
                                    return;
                                }

                                this.executeAttack(
                                        minecraft, localPlayer, livingEntity, string, bl2);
                            }
                        }
                    }
                }
            }
        }
    }

    private void executeAttack(
            Minecraft minecraft,
            LocalPlayer localPlayer,
            LivingEntity livingEntity,
            String string,
            boolean bl) {
        int i = findAxeSlot(localPlayer.getInventory());
        if (i < 0) {
            if (this.originalSlot != -1) {
                setSelected(localPlayer.getInventory(), this.originalSlot);
                this.originalSlot = -1;
            }

            this.phase = ShieldBreaker.Phase.IDLE;
        } else {
            minecraft.gameMode.attack(localPlayer, livingEntity);
            Swings.attack(localPlayer);
            localPlayer.resetAttackStrengthTicker();
            if ("Stun".equals(string)) {
                minecraft.gameMode.attack(localPlayer, livingEntity);
                Swings.attack(localPlayer);
                localPlayer.resetAttackStrengthTicker();
            }

            notifyShieldBroken(livingEntity);
            if (bl && this.originalSlot != -1) {
                this.phase = ShieldBreaker.Phase.WAITING_TO_RESTORE;
                this.phaseStart = System.currentTimeMillis();
            } else {
                this.originalSlot = -1;
                this.phase = ShieldBreaker.Phase.IDLE;
            }
        }
    }

    public static boolean isBlocking(LivingEntity livingEntity) {
        if (livingEntity == null) {
            return false;
        }

        Long long_ = (Long) shieldBrokenAt.get(livingEntity);
        if (long_ != null) {
            long l = System.currentTimeMillis() - long_;
            if (l < 600L) {
                if (livingEntity.isUsingItem()) {
                    return false;
                }

                shieldBrokenAt.remove(livingEntity);
            } else {
                shieldBrokenAt.remove(livingEntity);
            }
        }

        return livingEntity.isBlocking();
    }

    public static void notifyShieldBroken(LivingEntity livingEntity) {
        shieldBrokenAt.put(livingEntity, System.currentTimeMillis());
    }

    private static LivingEntity getCrosshairTarget(Minecraft minecraft) {
        return minecraft.crosshairPickEntity instanceof LivingEntity livingEntity
                        && !Friends.isProtected(livingEntity)
                        && Targets.isTypeAllowed(livingEntity)
                ? livingEntity
                : null;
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

    private static int getSelected(Inventory inventory) {
        return InventoryHelper.getSelected(inventory);
    }

    private static void setSelected(Inventory inventory, int i) {
        InventoryHelper.setSelected(inventory, i);
    }

    private int randomDelay(int i, int j) {
        return j <= i ? i : i + this.random.nextInt(j - i + 1);
    }

    private enum Phase {
        IDLE,
        WAITING_TO_ATTACK,
        WAITING_TO_RESTORE;

        private static ShieldBreaker.Phase[] $values() {
            return new ShieldBreaker.Phase[] {IDLE, WAITING_TO_ATTACK, WAITING_TO_RESTORE};
        }

    }
}
