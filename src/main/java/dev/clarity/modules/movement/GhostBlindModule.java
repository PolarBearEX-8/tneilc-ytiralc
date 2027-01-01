package dev.clarity.modules.movement;

import java.nio.charset.StandardCharsets;
import java.util.List;
import dev.clarity.modules.ModuleBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.phys.AABB;

public class GhostBlindModule extends ModuleBase {
    private GhostBlindModule.Phase phase = GhostBlindModule.Phase.IDLE;
    private int blindLeft = 0;
    private int resyncLeft = 0;

    public GhostBlindModule() {
        super("GhostBlind", "Movement");
    }

    @Override
    public void onEnable() {
        this.reset();
    }

    @Override
    public void onDisable() {
        this.reset();
    }

    private void reset() {
        this.phase = GhostBlindModule.Phase.IDLE;
        this.blindLeft = 0;
        this.resyncLeft = 0;
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null) {
            LocalPlayer localPlayer = minecraft.player;
            float f = (Float) this.getSetting("Trigger Radius", 12.0F);
            double d = (Double) this.getSetting("Advance Distance", 0.8);
            double e = (Double) this.getSetting("Safety Clamp", 0.01);
            int i = (Integer) this.getSetting("Max Blind Ticks", 10);
            switch (this.phase) {
                case IDLE:
                    if (!boatInRange(minecraft, localPlayer, f)) {
                        return;
                    }

                    PlayerInfo playerInfo =
                            minecraft.player.connection.getPlayerInfo(minecraft.player.getUUID());
                    int j = playerInfo != null ? playerInfo.getLatency() : 50;
                    int k = Math.max(1, Math.min(i, j * 2 / 50));
                    this.blindLeft = k;
                    this.phase = GhostBlindModule.Phase.BLIND;
                    this.tickBlind(minecraft, localPlayer, d, e);
                    break;
                case BLIND:
                    this.tickBlind(minecraft, localPlayer, d, e);
                    break;
                case RESYNC_WAIT:
                    if (--this.resyncLeft <= 0) {
                        this.phase = GhostBlindModule.Phase.IDLE;
                    }
            }
        }
    }

    private void tickBlind(Minecraft minecraft, LocalPlayer localPlayer, double d, double e) {
        this.injectMove(minecraft, localPlayer, d, e);
        if (--this.blindLeft <= 0) {
            PlayerInfo playerInfo =
                    minecraft.player.connection.getPlayerInfo(minecraft.player.getUUID());
            int i = playerInfo != null ? playerInfo.getLatency() : 50;
            this.resyncLeft = Math.max(2, i / 50 + 2);
            this.phase = GhostBlindModule.Phase.RESYNC_WAIT;
        }
    }

    private void injectMove(Minecraft minecraft, LocalPlayer localPlayer, double d, double e) {
        float f = localPlayer.getYRot();
        double g = Math.toRadians(f);
        double h = -Math.sin(g) * d;
        double i = Math.cos(g) * d;
        double j = localPlayer.getX() + h;
        double k = localPlayer.getY();
        double l = localPlayer.getZ() + i;
        AABB aABB = localPlayer.getBoundingBox().move(h, 0.0, i).deflate(e);
        if (minecraft.level.noCollision(localPlayer, aABB)) {
            minecraft.player.connection.send(
                    new Pos(j, k, l, true, localPlayer.horizontalCollision));
        }
    }

    private static boolean boatInRange(Minecraft minecraft, LocalPlayer localPlayer, float f) {
        List<AbstractBoat> list =
                minecraft.level.getEntitiesOfClass(
                        AbstractBoat.class, localPlayer.getBoundingBox().inflate(f));
        return !list.isEmpty();
    }

    private enum Phase {
        IDLE,
        BLIND,
        RESYNC_WAIT;

        private static GhostBlindModule.Phase[] $values() {
            return new GhostBlindModule.Phase[] {IDLE, BLIND, RESYNC_WAIT};
        }

    }
}
