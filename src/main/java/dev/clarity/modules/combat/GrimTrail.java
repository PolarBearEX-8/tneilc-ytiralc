package dev.clarity.modules.combat;

import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import dev.clarity.util.DirectSend;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ServerboundPongPacket;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class GrimTrail {
    private static final int LONGEST = 9;
    private static final double SCAN = 6.0;
    private final List packets = new ArrayList<>();
    private final Map<Integer, AABB> boxes = new HashMap<>();
    private Vec3 eyes = Vec3.ZERO;
    private Vec3 look = Vec3.ZERO;
    private ClientPacketListener line;
    private int split;
    private int ticks;
    private int grounded;
    private boolean active;
    private boolean striking;
    private boolean resumeSprint;
    private boolean sending;

    boolean isActive() {
        return this.active;
    }

    boolean isStriking() {
        return this.striking;
    }

    boolean isSending() {
        return this.sending;
    }

    void begin(LocalPlayer localPlayer, Vec3 vec3, float f, float g, List list) {
        this.release();
        this.active = true;
        this.line = Minecraft.getInstance().getConnection();
        this.packets.addAll(list);
        this.split = list.size() > 1 ? list.size() : 0;
        this.ticks = this.grounded = 0;
        this.eyes = vec3.add(0.0, localPlayer.getEyeHeight(), 0.0);
        this.look = Vec3.directionFromRotation(g, f);
        this.boxes.clear();

        for (LivingEntity livingEntity :
                localPlayer
                        .level()
                        .getEntitiesOfClass(
                                LivingEntity.class,
                                localPlayer.getBoundingBox().inflate(6.0),
                                livingEntity1 -> livingEntity1 != localPlayer)) {
            this.boxes.put(
                    livingEntity.getId(),
                    livingEntity
                            .getBoundingBox()
                            .deflate(
                                    KillAura.hitMargin(
                                            livingEntity, livingEntity.getBoundingBox())));
        }
    }

    void add(Packet packet) {
        this.packets.add(packet);
    }

    boolean take(LocalPlayer localPlayer, Packet packet) {
        if (!this.active) {
            return false;
        }

        if (!(packet instanceof ServerboundClientTickEndPacket)) {
            if (!(packet instanceof ServerboundMovePlayerPacket)
                    && !(packet instanceof ServerboundPlayerInputPacket)
                    && !(packet instanceof ServerboundPlayerCommandPacket)
                    && !(packet instanceof ServerboundPongPacket)) {
                this.release();
                return false;
            } else {
                this.packets.add(packet);
                return true;
            }
        } else {
            this.packets.add(packet);
            if (this.split == 0) {
                this.split = this.packets.size();
            } else {
                this.grounded = localPlayer.onGround() ? this.grounded + 1 : 0;
                if (++this.ticks >= 9 || this.grounded > 1) {
                    this.release();
                }
            }

            return true;
        }
    }

    boolean fits(LocalPlayer localPlayer, Entity entity) {
        if (this.active && this.split != 0 && entity != null && !knocksBack(localPlayer)) {
            AABB aABB = (AABB) this.boxes.get(entity.getId());
            if (aABB == null) {
                return false;
            }

            if (aABB.contains(this.eyes)) {
                return true;
            }

            double d =
                    Math.min(
                            3.0,
                            localPlayer.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE));
            return aABB.clip(this.eyes, this.eyes.add(this.look.scale(d - 0.02))).isPresent();
        } else {
            return false;
        }
    }

    void strike(LocalPlayer localPlayer) {
        while (this.split < this.packets.size()
                && this.packets.get(this.split) instanceof ServerboundPongPacket) {
            this.split++;
        }

        this.send(this.packets.subList(0, this.split));
        this.packets.subList(0, this.split).clear();
        this.active = false;
        this.striking = true;
        if (localPlayer.isSprinting()) {
            this.resumeSprint = true;
            localPlayer.setSprinting(false);
        }
    }

    boolean finish(LocalPlayer localPlayer, Packet packet) {
        if (this.striking && !(packet instanceof ServerboundPunchPacket)) {
            this.striking = false;
            if (this.resumeSprint && localPlayer != null) {
                localPlayer.setSprinting(true);
            }

            this.resumeSprint = false;
            this.send(this.packets);
            this.packets.clear();
            return true;
        } else {
            return false;
        }
    }

    void release() {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        this.finish(localPlayer, null);
        if (this.active) {
            this.active = false;
            this.send(this.packets);
            this.packets.clear();
        }
    }

    void drop() {
        this.active = this.striking = this.resumeSprint = false;
        this.packets.removeIf(packet -> !(packet instanceof ServerboundPongPacket));
        if (Minecraft.getInstance().getConnection() == this.line) {
            this.send(this.packets);
        }

        this.packets.clear();
        this.boxes.clear();
    }

    private void send(List list) {
        this.sending = true;

        try {
            for (Packet packet : (Iterable<Packet>) list) {
                DirectSend.send(packet);
            }
        } finally {
            this.sending = false;
        }
    }

    private static boolean knocksBack(LocalPlayer localPlayer) {
        return localPlayer.getAttributeValue(Attributes.ATTACK_KNOCKBACK) > 0.0
                || localPlayer.getMainHandItem().getEnchantments().keySet().stream()
                        .anyMatch(holder -> holder.is(Enchantments.KNOCKBACK));
    }
}
