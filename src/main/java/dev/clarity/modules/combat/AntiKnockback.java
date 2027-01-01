package dev.clarity.modules.combat;

import java.nio.charset.StandardCharsets;
import dev.clarity.PerPacketEvents;
import dev.clarity.event.EventPacketReceive;
import dev.clarity.modules.ModuleBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;

public class AntiKnockback extends ModuleBase {
    private static AntiKnockback instance;
    private final GrimAntiKnockback grim = new GrimAntiKnockback(this);
    private final AirBrake brake = new AirBrake(this);

    public AntiKnockback() {
        super("Anti Knockback", "Combat");
        instance = this;
        PerPacketEvents.register(this::onReceive);
    }

    public static boolean ignoresPush() {
        return instance != null && instance.isGrim() && instance.grim.blind();
    }

    boolean isGrim() {
        return this.isEnabled() && ((String) this.getSetting("Mode", "Normal")).equals("Grim Hide");
    }

    boolean isBraking() {
        return this.isEnabled() && ((String) this.getSetting("Mode", "Normal")).equals("Grim Air Brake");
    }

    public static boolean yields() {
        return instance == null || instance.grim.yields();
    }

    @Override
    public void onDisable() {
        this.grim.release();
    }

    @Override
    public void onTick() {
        if (this.isGrim()) {
            this.grim.tick();
        } else {
            this.grim.release();
        }
    }

    private void onReceive(EventPacketReceive eventPacketReceive) {
        if (this.isEnabled()
                && !this.isGrim()
                && !this.isBraking()
                && !eventPacketReceive.isCancelled()) {
            Packet packet = eventPacketReceive.getPacket();
            LocalPlayer localPlayer = Minecraft.getInstance().player;
            if (localPlayer != null) {
                if (packet
                                instanceof
                                ClientboundSetEntityMotionPacket clientboundSetEntityMotionPacket
                        && clientboundSetEntityMotionPacket.id() == localPlayer.getId()) {
                    eventPacketReceive.cancel();
                } else if (packet
                                instanceof
                                ClientboundAddEntityMotionPacket clientboundAddEntityMotionPacket
                        && clientboundAddEntityMotionPacket.id() == localPlayer.getId()) {
                    eventPacketReceive.cancel();
                }
            }
        }
    }
}
