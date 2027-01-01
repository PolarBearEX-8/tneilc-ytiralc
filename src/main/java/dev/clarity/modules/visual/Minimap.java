package dev.clarity.modules.visual;

import dev.clarity.event.EventPacketReceive;
import net.minecraft.world.level.block.state.BlockState;
import java.nio.charset.StandardCharsets;
import dev.clarity.PerPacketEvents;
import dev.clarity.hud.minimap.MinimapData;
import dev.clarity.modules.ModuleBase;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;

public class Minimap extends ModuleBase {
    public static Minimap INSTANCE;
    private static volatile double deathX;
    private static volatile double deathY;
    private static volatile double deathZ;
    private static volatile String deathDim;
    private boolean wasDead;

    public Minimap() {
        super("Minimap", "HUD");
        INSTANCE = this;
        PerPacketEvents.register(
                eventPacketReceive -> {
                    if (this.isEnabled()) {
                        Packet packet = eventPacketReceive.getPacket();

                        try {
                            if (packet
                                    instanceof
                                    ClientboundBlockUpdatePacket clientboundBlockUpdatePacket) {
                                MinimapData.touch(
                                        clientboundBlockUpdatePacket.getPos().getX(),
                                        clientboundBlockUpdatePacket.getPos().getZ());
                            } else if (packet
                                    instanceof
                                    ClientboundSectionBlocksUpdatePacket
                                                    clientboundSectionBlocksUpdatePacket) {
                                clientboundSectionBlocksUpdatePacket.runUpdates(
                                        (blockPos, blockState) ->
                                                MinimapData.touch(
                                                        blockPos.getX(), blockPos.getZ()));
                            } else if (packet
                                    instanceof
                                    ClientboundLevelChunkWithLightPacket
                                                    clientboundLevelChunkWithLightPacket) {
                                MinimapData.touchChunk(
                                        clientboundLevelChunkWithLightPacket.x(),
                                        clientboundLevelChunkWithLightPacket.z());
                            }
                        } catch (Throwable throwable) {
                        }
                    }
                });
    }

    public static boolean active() {
        Minimap minimap = INSTANCE;
        return minimap != null && minimap.isEnabled();
    }

    @Override
    public void onDisable() {
        MinimapData.release();
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null && minecraft.player != null && minecraft.level != null) {
            boolean bl = minecraft.player.isDeadOrDying();
            if (bl && !this.wasDead) {
                deathX = minecraft.player.getX();
                deathY = minecraft.player.getY();
                deathZ = minecraft.player.getZ();
                deathDim = dimKey(minecraft);
            }

            this.wasDead = bl;
        }
    }

    public static double[] deathPoint() {
        Minecraft minecraft = Minecraft.getInstance();
        String string = deathDim;
        return string != null
                        && minecraft != null
                        && minecraft.level != null
                        && string.equals(dimKey(minecraft))
                ? new double[] {deathX, deathY, deathZ}
                : null;
    }

    private static String dimKey(Minecraft minecraft) {
        try {
            return String.valueOf(minecraft.level.dimension());
        } catch (Throwable throwable) {
            return "?";
        }
    }

    public static BlockPos deathBlock() {
        double[] d = deathPoint();
        return d == null ? null : BlockPos.containing(d[0], d[1], d[2]);
    }

    private static float clamp(float f, float g, float h) {
        return f < g ? g : (f > h ? h : f);
    }

    public String shape() {
        return (String) this.getSetting("Map Shape", "Square");
    }

    public String rotation() {
        return (String) this.getSetting("Map Rotation", "Rotate");
    }

    public float size() {
        return clamp((Float) this.getSetting("Size", 140.0F), 64.0F, 320.0F);
    }

    public float zoom() {
        return clamp((Float) this.getSetting("Zoom", 1.25F), 0.25F, 8.0F);
    }

    public boolean smoothZoom() {
        return (Boolean) this.getSetting("Smooth Zoom", true);
    }

    public boolean speedZoom() {
        return (Boolean) this.getSetting("Speed Zoom", true);
    }

    public float mapOpacity() {
        return clamp((Float) this.getSetting("Map Opacity", 1.0F), 0.1F, 1.0F);
    }

    public String pixelFilter() {
        return (String) this.getSetting("Pixel Filter", "Crisp");
    }

    public float frameWidth() {
        return clamp((Float) this.getSetting("Frame Width", 3.0F), 0.0F, 10.0F);
    }

    public String colorAccuracy() {
        return (String) this.getSetting("Color Accuracy", "Per Block");
    }

    public boolean biomeColors() {
        return (Boolean) this.getSetting("Biome Colors", true);
    }

    public float heightShading() {
        return clamp((Float) this.getSetting("Height Shading", 1.0F), 0.0F, 2.0F);
    }

    public boolean heightTint() {
        return (Boolean) this.getSetting("Height Tint", true);
    }

    public boolean waterDepth() {
        return (Boolean) this.getSetting("Water Depth", true);
    }

    public boolean chunkGrid() {
        return (Boolean) this.getSetting("Chunk Grid", false);
    }

    public String caveMode() {
        return (String) this.getSetting("Cave Mode", "Auto");
    }

    public float updateSpeed() {
        return clamp((Float) this.getSetting("Update Speed", 4.0F), 1.0F, 10.0F);
    }

    public String entities() {
        return (String) this.getSetting("Entities", "All");
    }

    public boolean hostileMobs() {
        return (Boolean) this.getSetting("Hostile Mobs", true);
    }

    public boolean passiveMobs() {
        return (Boolean) this.getSetting("Passive Mobs", true);
    }

    public boolean items() {
        return (Boolean) this.getSetting("Items", false);
    }

    public boolean playerHeads() {
        return (Boolean) this.getSetting("Player Heads", true);
    }

    public boolean playerNames() {
        return (Boolean) this.getSetting("Player Names", true);
    }

    public boolean edgePlayers() {
        return (Boolean) this.getSetting("Edge Players", true);
    }

    public float markerSize() {
        return clamp((Float) this.getSetting("Marker Size", 1.0F), 0.5F, 2.5F);
    }

    public String selfMarker() {
        return (String) this.getSetting("Self Marker", "Arrow");
    }

    public boolean compass() {
        return (Boolean) this.getSetting("Compass", true);
    }

    public boolean coordinates() {
        return (Boolean) this.getSetting("Coordinates", true);
    }

    public boolean biomeName() {
        return (Boolean) this.getSetting("Biome Name", false);
    }

    public boolean deathWaypoint() {
        return (Boolean) this.getSetting("Death Waypoint", true);
    }

    public String anchor() {
        return (String) this.getSetting("Anchor", "Top Right");
    }

    public int offsetX() {
        return (Integer) this.getSetting("X Offset", 10);
    }

    public int offsetY() {
        return (Integer) this.getSetting("Y Offset", 10);
    }
}
