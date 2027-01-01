package dev.clarity.modules.movement;

import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import java.nio.charset.StandardCharsets;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedDeque;
import dev.clarity.PerMovementEvents;
import dev.clarity.PerPacketSendEvents;
import dev.clarity.compat.GLFW;
import dev.clarity.event.EventPacketSend;
import dev.clarity.modules.ModuleBase;
import dev.clarity.util.AccessorCompat;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundChatCommandPacket;
import net.minecraft.network.protocol.game.ServerboundChatPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.item.CreativeModeTabs;

public class InventoryWalk extends ModuleBase {
    private final Queue<Packet> queuedPackets = new ConcurrentLinkedDeque<>();
    private boolean flushing = false;
    private boolean waitingToFlush = false;
    private int ticksStopped = 0;

    public InventoryWalk() {
        super("Inventory Walk", "Movement");
        PerMovementEvents.register(this::onMovementInput);
        PerPacketSendEvents.register(this::onPacketSend);
    }

    @Override
    public void onDisable() {
        this.flushPackets();
        this.waitingToFlush = false;
        this.ticksStopped = 0;
    }

    @Override
    public void onEnable() {
        this.queuedPackets.clear();
        this.waitingToFlush = false;
        this.ticksStopped = 0;
    }

    @Override
    public void onTick() {
        if (this.isEnabled() && this.isGrim()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null && minecraft.level != null) {
                if (!this.queuedPackets.isEmpty()
                        && !this.waitingToFlush
                        && !(minecraft.gui.screen() instanceof AbstractContainerScreen)) {
                    this.waitingToFlush = true;
                    this.ticksStopped = 0;
                }
            }
        }
    }

    private void onMovementInput(MoveFix.EventMovementInput eventMovementInput) {
        if (this.isEnabled()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null && minecraft.level != null) {
                if (this.isGrim() && this.waitingToFlush) {
                    eventMovementInput.forward = false;
                    eventMovementInput.back = false;
                    eventMovementInput.left = false;
                    eventMovementInput.right = false;
                    eventMovementInput.sprint = false;
                } else {
                    Screen screen = minecraft.gui.screen();
                    if (screen != null && this.isAllowedScreen(screen)) {
                        long l = minecraft.getWindow().handle();
                        eventMovementInput.forward = this.isKeyDown(l, minecraft.options.keyUp);
                        eventMovementInput.back = this.isKeyDown(l, minecraft.options.keyDown);
                        eventMovementInput.left = this.isKeyDown(l, minecraft.options.keyLeft);
                        eventMovementInput.right = this.isKeyDown(l, minecraft.options.keyRight);
                        eventMovementInput.jump = this.isKeyDown(l, minecraft.options.keyJump);
                        eventMovementInput.sneak = this.isKeyDown(l, minecraft.options.keyShift);
                        eventMovementInput.sprint = this.isKeyDown(l, minecraft.options.keySprint);
                    }
                }
            }
        }
    }

    private void onPacketSend(EventPacketSend eventPacketSend) {
        if (this.isEnabled() && this.isGrim()) {
            if (!this.flushing) {
                Minecraft minecraft = Minecraft.getInstance();
                if (minecraft.player != null && minecraft.level != null) {
                    Packet packet = eventPacketSend.getPacket();
                    if (!(minecraft.gui.screen() instanceof AbstractContainerScreen)
                            || !(packet instanceof ServerboundContainerClickPacket)
                                    && !(packet instanceof ServerboundContainerClosePacket)
                                    && !(packet instanceof ServerboundChatPacket)
                                    && !(packet instanceof ServerboundChatCommandPacket)) {
                        if (this.waitingToFlush && packet instanceof ServerboundMovePlayerPacket) {
                            this.ticksStopped++;
                            if (this.ticksStopped >= 1) {
                                this.flushPackets();
                                this.waitingToFlush = false;
                                this.ticksStopped = 0;
                            }
                        }
                    } else {
                        this.queuedPackets.add(packet);
                        eventPacketSend.cancel();
                        this.waitingToFlush = true;
                        this.ticksStopped = 0;
                    }
                }
            }
        }
    }

    private void flushPackets() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            this.queuedPackets.clear();
        } else {
            ClientPacketListener clientPacketListener = minecraft.getConnection();
            if (clientPacketListener == null) {
                this.queuedPackets.clear();
            } else {
                this.flushing = true;

                while (!this.queuedPackets.isEmpty()) {
                    Packet packet = (Packet) this.queuedPackets.poll();
                    if (packet != null) {
                        clientPacketListener.send(packet);
                    }
                }

                this.flushing = false;
            }
        }
    }

    private boolean isAllowedScreen(Screen screen) {
        if (screen instanceof InventoryScreen) {
            return true;
        } else if (screen instanceof CreativeModeInventoryScreen) {
            return !this.isCreativeSearchTabOpen();
        } else {
            return screen instanceof AbstractContainerScreen ? !this.hasEditBox(screen) : false;
        }
    }

    private boolean isCreativeSearchTabOpen() {
        return AccessorCompat.creativeSelectedTab() == CreativeModeTabs.searchTab();
    }

    private boolean hasEditBox(Screen screen) {
        return screen.children().stream().anyMatch(EditBox.class::isInstance);
    }

    private boolean isKeyDown(long l, KeyMapping keyMapping) {
        Key key = AccessorCompat.getBoundKey(keyMapping);
        if (key == null) {
            return false;
        }

        int i =
                key.getType() == Type.MOUSE
                        ? GLFW.button(key.getValue())
                        : GLFW.key(key.getValue());
        return key.getType() == Type.MOUSE
                ? GLFW.glfwGetMouseButton(l, i) == 1
                : GLFW.glfwGetKey(l, i) == 1;
    }

    private boolean isGrim() {
        return (Boolean) this.getSetting("Grim", false);
    }
}
