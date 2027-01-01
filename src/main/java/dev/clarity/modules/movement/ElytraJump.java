package dev.clarity.modules.movement;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;
import dev.clarity.util.ContainerScreenHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public class ElytraJump extends ModuleBase {
    private static final String AUTO_SETTING = "Auto Swap";
    private boolean hasFiredOnStart = false;

    public ElytraJump() {
        super("Elytra Jump", "Movement");
    }

    private int getItemSlot(Item item) {
        Minecraft minecraft = Minecraft.getInstance();
        int i = -1;

        for (int j = 0; j < 36; j++) {
            if (minecraft.player.getInventory().getItem(j).getItem() == item) {
                i = j;
                break;
            }
        }

        if (i < 9 && i != -1) {
            i += 36;
        }

        return i;
    }

    private int getChestPlateSlot() {
        Minecraft minecraft = Minecraft.getInstance();
        Item[] items =
                new Item[] {
                    Items.NETHERITE_CHESTPLATE,
                    Items.DIAMOND_CHESTPLATE,
                    Items.GOLDEN_CHESTPLATE,
                    Items.IRON_CHESTPLATE,
                    Items.LEATHER_CHESTPLATE,
                    Items.CHAINMAIL_CHESTPLATE
                };

        for (Item item : items) {
            for (int i = 0; i < 36; i++) {
                Item item1 = minecraft.player.getInventory().getItem(i).getItem();
                if (item1 == item) {
                    if (i < 9) {
                        i += 36;
                    }

                    return i;
                }
            }
        }

        return -1;
    }

    private void swapToElytra() {
        Minecraft minecraft = Minecraft.getInstance();
        int i = this.getItemSlot(Items.ELYTRA);
        if (i != -1 && minecraft.gameMode != null) {
            int j = i >= 36 ? i - 36 : i;
            int k = j < 9 ? j + 36 : j;
            ContainerScreenHelper.shiftClick(
                    minecraft.gameMode,
                    minecraft.player.inventoryMenu.containerId,
                    k,
                    minecraft.player);
        }
    }

    private void swapToChestplate() {
        Minecraft minecraft = Minecraft.getInstance();
        int i = this.getChestPlateSlot();
        if (i != -1 && minecraft.gameMode != null) {
            int j = i >= 36 ? i - 36 : i;
            int k = j < 9 ? j + 36 : j;
            ContainerScreenHelper.shiftClick(
                    minecraft.gameMode,
                    minecraft.player.inventoryMenu.containerId,
                    k,
                    minecraft.player);
        }
    }

    @Override
    public void onEnable() {
        this.hasFiredOnStart = false;
        if ((Boolean) this.getSetting("Auto Swap", false)) {
            this.swapToElytra();
        }

        super.onEnable();
    }

    @Override
    public void onDisable() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            if ((Boolean) this.getSetting("Auto Swap", false)
                    && minecraft.player.getItemBySlot(EquipmentSlot.CHEST).getItem()
                            == Items.ELYTRA) {
                this.swapToChestplate();
            }

            super.onDisable();
        }
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null) {
            if (!minecraft.player.getAbilities().flying
                    && minecraft.player.onGround()
                    && !minecraft.player.isInWater()
                    && !minecraft.player.isInLava()
                    && minecraft.player.getItemBySlot(EquipmentSlot.CHEST).getItem() == Items.ELYTRA
                    && !minecraft.options.keyJump.isDown()) {
                minecraft.player.jumpFromGround();
            }

            if (!minecraft.player.getAbilities().flying
                    && !minecraft.player.onGround()
                    && !minecraft.player.isInWater()
                    && !minecraft.player.isFallFlying()
                    && minecraft.player.getItemBySlot(EquipmentSlot.CHEST).getItem()
                            == Items.ELYTRA) {
                minecraft.player.startFallFlying();
                minecraft.player.connection.send(
                        new ServerboundPlayerCommandPacket(
                                minecraft.player, Action.START_FALL_FLYING));
            }

            if (minecraft.player.onGround()
                    || minecraft.player.isInWater()
                    || minecraft.player.isInLava()) {
                this.hasFiredOnStart = false;
            }

            if (minecraft.player.hurtTime > 0
                    && (Boolean) this.getSetting("Auto Swap", false)
                    && minecraft.player.getItemBySlot(EquipmentSlot.CHEST).getItem()
                            == Items.ELYTRA) {
                this.swapToChestplate();
            } else {
                if (minecraft.player.getInventory() != null
                        && this.getItemSlot(Items.ELYTRA) == 38
                        && minecraft.options.keyJump.isDown()
                        && !minecraft.player.isFallFlying()) {
                    minecraft.options.keyJump.setDown(false);
                }

                if (minecraft.player.getItemBySlot(EquipmentSlot.CHEST).getItem() == Items.ELYTRA) {
                    minecraft.player.setDeltaMovement(
                            0.0, minecraft.player.getDeltaMovement().y, 0.0);
                    minecraft.options.keyJump.setDown(true);
                    if (minecraft.player.isFallFlying()) {
                        float f = 0.06F + (float) (Math.random() * 0.001F);
                        minecraft.player.setDeltaMovement(
                                minecraft.player.getDeltaMovement().x,
                                minecraft.player.getDeltaMovement().y + f,
                                minecraft.player.getDeltaMovement().z);
                    }
                } else if ((Boolean) this.getSetting("Auto Swap", false)) {
                    this.swapToElytra();
                }
            }
        }
    }
}
