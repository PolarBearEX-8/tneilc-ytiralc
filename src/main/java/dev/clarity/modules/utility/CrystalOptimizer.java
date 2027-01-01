package dev.clarity.modules.utility;

import net.fabricmc.fabric.api.networking.v1.PacketSender;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import java.nio.charset.StandardCharsets;
import dev.clarity.Unload;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.utility.crystalhelpers.OptimizerPackets;
import dev.clarity.util.AccessorCompat;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.player.LocalPlayer;

public class CrystalOptimizer extends ModuleBase {
    private static CrystalOptimizer instance;
    private static boolean packetsRegistered = false;

    public static boolean isActive() {
        return instance != null && instance.isEnabled();
    }

    public static void applyHitSlowdown(LocalPlayer localPlayer) {
        if (localPlayer.isSprinting()
                && AccessorCompat.wasSprinting(localPlayer)
                && !(localPlayer.getAttackStrengthScale(0.5F) <= 0.9F)) {
            localPlayer.setDeltaMovement(localPlayer.getDeltaMovement().multiply(0.6, 1.0, 0.6));
            localPlayer.setSprinting(false);
        }
    }

    public CrystalOptimizer() {
        super("Crystal Optimizer", "utility");
        instance = this;
        if (!standaloneInstalled()) {
            if (!packetsRegistered) {
                packetsRegistered = true;
                registerPacketTypes();
            }

            this.registerPacketReceivers();
            ClientPlayConnectionEvents.JOIN.register(
                    (ClientPlayConnectionEvents.Join)
                            (clientPacketListener, packetSender, minecraft) -> {
                                if (!Unload.isUnloaded()) {
                                    if (!minecraft.isLocalServer()) {
                                        packetSender.sendPacket(
                                                new OptimizerPackets.Version(1, 0, 0, false));
                                    }
                                }
                            });
        }
    }

    private static boolean standaloneInstalled() {
        try {
            return FabricLoader.getInstance().isModLoaded("marlowcrystal");
        } catch (Throwable throwable) {
            return false;
        }
    }

    private static void registerPacketTypes() {
        PayloadTypeRegistry.clientboundConfiguration()
                .register(OptimizerPackets.OptOut.TYPE, OptimizerPackets.OptOut.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay()
                .register(OptimizerPackets.OptOut.TYPE, OptimizerPackets.OptOut.STREAM_CODEC);
        PayloadTypeRegistry.clientboundPlay()
                .register(OptimizerPackets.Challenge.TYPE, OptimizerPackets.Challenge.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay()
                .register(OptimizerPackets.OptOutAck.TYPE, OptimizerPackets.OptOutAck.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay()
                .register(OptimizerPackets.Version.TYPE, OptimizerPackets.Version.STREAM_CODEC);
        PayloadTypeRegistry.serverboundPlay()
                .register(
                        OptimizerPackets.ChallengeResponse.TYPE,
                        OptimizerPackets.ChallengeResponse.STREAM_CODEC);
    }

    private void registerPacketReceivers() {
        ClientPlayNetworking.registerGlobalReceiver(
                OptimizerPackets.OptOut.TYPE,
                (optOut, context) ->
                        ClientPlayNetworking.send(OptimizerPackets.OptOutAck.INSTANCE));
        ClientPlayNetworking.registerGlobalReceiver(
                OptimizerPackets.Challenge.TYPE,
                (challenge, context) ->
                        ClientPlayNetworking.send(
                                new OptimizerPackets.ChallengeResponse(challenge.id())));
    }
}
