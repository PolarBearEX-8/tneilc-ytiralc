package dev.clarity.modules.visual;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;
import dev.clarity.PerPacketEvents;
import dev.clarity.config.ClarityConfig;
import dev.clarity.event.EventPacketReceive;
import dev.clarity.modules.ModuleBase;
import dev.clarity.render.light.LightBus;
import dev.clarity.render.worldshader.ShadowVolume;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.phys.Vec3;

public class Spill extends ModuleBase {
    public static Spill INSTANCE;
    private static final int CRYSTALS = 1;
    private static final int ANCHORS = 2;
    private static final int TNT = 4;
    private static final int PEARLS = 8;
    private static final int TOTEMS = 16;
    private static final int ALL = 31;
    private static final String[] NAMES =
            new String[] {"Crystals", "Anchors", "TNT", "Pearls", "Totems"};
    private static final int REFRESH = 48;
    private static int mask = 31;
    private static int maskRev = -1;
    private final Consumer<EventPacketReceive> packets = this::onPacket;

    public Spill() {
        super("Spill", "Visual");
        INSTANCE = this;
        PerPacketEvents.register(this.packets);
    }

    public static boolean active() {
        Spill spill = INSTANCE;
        return spill != null && spill.isEnabled();
    }

    public static boolean shadows() {
        return (Boolean) INSTANCE.getSetting("Shadows", true);
    }

    public static float intensity() {
        return Math.max(0.25F, Math.min(2.0F, (Float) INSTANCE.getSetting("Intensity", 1.0F)));
    }

    public static boolean wantsVolume() {
        return active() && shadows();
    }

    private static boolean source(int i) {
        int j = ClarityConfig.revision();
        if (j != maskRev) {
            mask = readMask();
            maskRev = j;
        }

        return (mask & i) != 0;
    }

    private static int readMask() {
        try {
            JsonObject jsonObject = ClarityConfig.getCurrent().getAsJsonObject("Spill");
            if (jsonObject == null) {
                return 31;
            }

            JsonObject jsonObject1 = jsonObject.getAsJsonObject("values");
            if (jsonObject1 == null) {
                return 31;
            }

            JsonElement jsonElement = jsonObject1.get("Sources");
            if (jsonElement != null && jsonElement.isJsonArray()) {
                int i = 0;

                for (JsonElement jsonElement1 : jsonElement.getAsJsonArray()) {
                    if (jsonElement1.isJsonPrimitive()) {
                        String string = jsonElement1.getAsString();

                        for (int j = 0; j < NAMES.length; j++) {
                            if (NAMES[j].equals(string)) {
                                i |= 1 << j;
                            }
                        }
                    }
                }

                return i;
            } else {
                return 31;
            }
        } catch (Exception exception) {
            return 31;
        }
    }

    private void onPacket(EventPacketReceive eventPacketReceive) {
        if (this.isEnabled() && !WorldShaders.active() && shadows()) {
            Packet packet = eventPacketReceive.getPacket();
            if (packet instanceof ClientboundBlockUpdatePacket clientboundBlockUpdatePacket) {
                ShadowVolume.touch(clientboundBlockUpdatePacket.getPos());
            } else if (packet
                    instanceof
                    ClientboundSectionBlocksUpdatePacket clientboundSectionBlocksUpdatePacket) {
                clientboundSectionBlocksUpdatePacket.runUpdates(
                        (blockPos, blockState) -> ShadowVolume.touch(blockPos));
            }
        }
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.player != null) {
            if (shadows() && !WorldShaders.active()) {
                ShadowVolume.tick(48);
            }

            if (source(8)) {
                for (Entity entity : minecraft.level.entitiesForRendering()) {
                    if (entity instanceof ThrownEnderpearl && !entity.isRemoved()) {
                        LightBus.follow(3, entity);
                    }
                }
            }

            LightBus.tick();
        } else {
            LightBus.clear();
        }
    }

    @Override
    public void onDisable() {
        LightBus.clear();
    }

    public static void onExplosion(ClientboundExplodePacket clientboundExplodePacket) {
        if (active()) {
            float f = clientboundExplodePacket.radius();
            byte b;
            byte c;
            if (Math.abs(f - 6.0F) < 0.05F) {
                b = 0;
                c = 1;
            } else if (Math.abs(f - 5.0F) < 0.05F) {
                b = 1;
                c = 2;
            } else {
                if (!(Math.abs(f - 4.0F) < 0.05F)) {
                    return;
                }

                b = 2;
                c = 4;
            }

            if (source(c)) {
                Vec3 vec3 = clientboundExplodePacket.center();
                LightBus.emit(b, vec3.x, vec3.y, vec3.z);
            }
        }
    }

    public static void onTotem(Entity entity) {
        if (entity != null && active() && source(16)) {
            LightBus.follow(5, entity);
        }
    }
}
