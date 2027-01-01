package dev.clarity.mixin;

import dev.clarity.LocalPlayerRotationState;
import dev.clarity.modules.visual.FakeSurroundings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundAddEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSetCursorItemPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSetExperiencePacket;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.network.protocol.game.ClientboundSetPlayerInventoryPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.At.Shift;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class FakeBasePacketMixin {
    @Unique
    private static final String ON_THREAD =
            "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V";

    @Unique
    private static int cl$me() {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        return localPlayer == null ? Integer.MIN_VALUE : localPlayer.getId();
    }

    @Inject(
            method = "handleSetEntityMotion",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V",
                            shift = Shift.AFTER))
    private void cl$handleSetEntityMotion(
            ClientboundSetEntityMotionPacket clientboundSetEntityMotionPacket,
            CallbackInfo callbackInfo) {
        try {
            if (FakeSurroundings.frozen() && clientboundSetEntityMotionPacket.id() == cl$me()) {
                FakeSurroundings.struck();
            }
        } catch (Throwable throwable) {
        }
    }

    @Inject(
            method = "handleDamageEvent",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V",
                            shift = Shift.AFTER))
    private void cl$handleDamageEvent(
            ClientboundDamageEventPacket clientboundDamageEventPacket, CallbackInfo callbackInfo) {
        try {
            if (FakeSurroundings.frozen() && clientboundDamageEventPacket.entityId() == cl$me()) {
                FakeSurroundings.struck();
            }
        } catch (Throwable throwable) {
        }
    }

    @Inject(
            method = "handleMovePlayer",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V",
                            shift = Shift.AFTER))
    private void cl$handleMovePlayer(
            ClientboundPlayerPositionPacket clientboundPlayerPositionPacket,
            CallbackInfo callbackInfo) {
        LocalPlayerRotationState.teleported = true;

        try {
            if (FakeSurroundings.frozen()) {
                FakeSurroundings.struck();
            }
        } catch (Throwable throwable) {
        }
    }

    @Inject(
            method = "handleAddEntityMotion",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V",
                            shift = Shift.AFTER))
    private void cl$handleAddEntityMotion(
            ClientboundAddEntityMotionPacket clientboundAddEntityMotionPacket,
            CallbackInfo callbackInfo) {
        try {
            if (FakeSurroundings.frozen() && clientboundAddEntityMotionPacket.id() == cl$me()) {
                FakeSurroundings.struck();
            }
        } catch (Throwable throwable) {
        }
    }

    @Inject(
            method = "handleSetHealth",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V",
                            shift = Shift.AFTER),
            cancellable = true)
    private void cl$handleSetHealth(
            ClientboundSetHealthPacket clientboundSetHealthPacket, CallbackInfo callbackInfo) {
        try {
            if (FakeSurroundings.serverHealth(
                    clientboundSetHealthPacket.getHealth(),
                    clientboundSetHealthPacket.getFood(),
                    clientboundSetHealthPacket.getSaturation())) {
                callbackInfo.cancel();
            }
        } catch (Throwable throwable) {
        }
    }

    @Inject(
            method = "handleSetExperience",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V",
                            shift = Shift.AFTER),
            cancellable = true)
    private void cl$keepExperience(
            ClientboundSetExperiencePacket clientboundSetExperiencePacket,
            CallbackInfo callbackInfo) {
        try {
            if (FakeSurroundings.serverExperience(
                    clientboundSetExperiencePacket.getExperienceProgress(),
                    clientboundSetExperiencePacket.getTotalExperience(),
                    clientboundSetExperiencePacket.getExperienceLevel())) {
                callbackInfo.cancel();
            }
        } catch (Throwable throwable) {
        }
    }

    @Inject(
            method = "handleContainerSetSlot",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V",
                            shift = Shift.AFTER),
            cancellable = true)
    private void cl$keepSlot(
            ClientboundContainerSetSlotPacket clientboundContainerSetSlotPacket,
            CallbackInfo callbackInfo) {
        if (FakeSurroundings.serverSlot(
                clientboundContainerSetSlotPacket.getContainerId(),
                clientboundContainerSetSlotPacket.getSlot(),
                clientboundContainerSetSlotPacket.getStateId(),
                clientboundContainerSetSlotPacket.getItem())) {
            callbackInfo.cancel();
        }
    }

    @Inject(
            method = "handleContainerContent",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V",
                            shift = Shift.AFTER),
            cancellable = true)
    private void cl$keepContents(
            ClientboundContainerSetContentPacket clientboundContainerSetContentPacket,
            CallbackInfo callbackInfo) {
        if (FakeSurroundings.serverContents(
                clientboundContainerSetContentPacket.containerId(),
                clientboundContainerSetContentPacket.stateId(),
                clientboundContainerSetContentPacket.items(),
                clientboundContainerSetContentPacket.carriedItem())) {
            callbackInfo.cancel();
        }
    }

    @Inject(
            method = "handleSetPlayerInventory",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V",
                            shift = Shift.AFTER),
            cancellable = true)
    private void cl$keepInventory(
            ClientboundSetPlayerInventoryPacket clientboundSetPlayerInventoryPacket,
            CallbackInfo callbackInfo) {
        if (FakeSurroundings.serverInventory(
                clientboundSetPlayerInventoryPacket.slot(),
                clientboundSetPlayerInventoryPacket.contents())) {
            callbackInfo.cancel();
        }
    }

    @Inject(
            method = "handleSetCursorItem",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V",
                            shift = Shift.AFTER),
            cancellable = true)
    private void cl$keepCursor(
            ClientboundSetCursorItemPacket clientboundSetCursorItemPacket,
            CallbackInfo callbackInfo) {
        if (FakeSurroundings.serverCursor(clientboundSetCursorItemPacket.contents())) {
            callbackInfo.cancel();
        }
    }

    @Inject(
            method = "handleSetHeldSlot",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V",
                            shift = Shift.AFTER),
            cancellable = true)
    private void cl$keepHeldSlot(
            ClientboundSetHeldSlotPacket clientboundSetHeldSlotPacket, CallbackInfo callbackInfo) {
        if (FakeSurroundings.serverHeldSlot(clientboundSetHeldSlotPacket.slot())) {
            callbackInfo.cancel();
        }
    }

    @Inject(
            method = "handleLevelChunkWithLight",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/multiplayer/ClientLevel;queueLightUpdate(Ljava/lang/Runnable;)V"))
    private void cl$fakeBaseChunk(
            ClientboundLevelChunkWithLightPacket clientboundLevelChunkWithLightPacket,
            CallbackInfo callbackInfo) {
        try {
            FakeSurroundings.chunkLoaded(
                    clientboundLevelChunkWithLightPacket.x(),
                    clientboundLevelChunkWithLightPacket.z());
        } catch (Throwable throwable) {
        }
    }
}
