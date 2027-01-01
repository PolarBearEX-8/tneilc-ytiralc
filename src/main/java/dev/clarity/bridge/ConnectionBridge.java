package dev.clarity.bridge;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import io.netty.channel.ChannelFutureListener;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import dev.clarity.PerPacketEvents;
import dev.clarity.event.EventPacketReceive;
import dev.clarity.modules.combat.FakeLag;
import dev.clarity.modules.utility.CrystalOptimizer;
import dev.clarity.modules.visual.FakeSurroundings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gameevent.GameEvent;

public final class ConnectionBridge {
    private ConnectionBridge() {}

    public static boolean onPacketReceive(Packet packet, PacketListener packetListener) {
        try {
            EventPacketReceive eventPacketReceive =
                    PerPacketEvents.fire(new EventPacketReceive(packet));
            return eventPacketReceive.isCancelled();
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static boolean holdPacket(Object object, Object object1, Object object2) {
        try {
            Connection connection = (Connection) object;
            Packet packet = (Packet) object1;
            return FakeSurroundings.mutes(connection, packet)
                    ? true
                    : FakeLag.hold(connection, packet, (ChannelFutureListener) object2);
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static void onConnectionSend(Packet packet) {
        try {
            if (!(packet instanceof ServerboundAttackPacket serverboundAttackPacket)) {
                return;
            }

            if (!CrystalOptimizer.isActive()) {
                return;
            }

            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.level == null) {
                return;
            }

            int i;
            try {
                Field field = serverboundAttackPacket.getClass().getDeclaredField("entityId");
                field.setAccessible(true);
                i = field.getInt(serverboundAttackPacket);
            } catch (Throwable throwable1) {
                try {
                    Method method = serverboundAttackPacket.getClass().getMethod("entityId");
                    i = (Integer) method.invoke(serverboundAttackPacket);
                } catch (Throwable throwable) {
                    return;
                }
            }

            if (!(minecraft.level.getEntity(i) instanceof EndCrystal endCrystal)) {
                return;
            }

            LocalPlayer localPlayer = minecraft.player;
            if (localPlayer == null) {
                return;
            }

            double d = localPlayer.getAttributeBaseValue(Attributes.ATTACK_DAMAGE);
            ItemStack itemStack = localPlayer.getMainHandItem();
            if (!itemStack.isEmpty()) {
                double[] e = new double[] {0.0};
                itemStack.forEachModifier(
                        EquipmentSlot.MAINHAND,
                        (holder, attributeModifier) -> {
                            if (Attributes.ATTACK_DAMAGE.equals(holder)) {
                                e[0] += attributeModifier.amount();
                            }
                        });
                d += e[0];
            }

            MobEffectInstance mobEffectInstance1 = localPlayer.getEffect(MobEffects.STRENGTH);
            if (mobEffectInstance1 != null) {
                d += 3.0 * (mobEffectInstance1.getAmplifier() + 1);
            }

            MobEffectInstance mobEffectInstance = localPlayer.getEffect(MobEffects.WEAKNESS);
            if (mobEffectInstance != null) {
                d -= 4.0 * (mobEffectInstance.getAmplifier() + 1);
            }

            if (d <= 0.0) {
                return;
            }

            CrystalOptimizer.applyHitSlowdown(localPlayer);
            endCrystal.remove(RemovalReason.KILLED);
            endCrystal.gameEvent(GameEvent.ENTITY_DIE);
            if (minecraft.hitResult != null && minecraft.crosshairPickEntity == endCrystal) {
                minecraft.crosshairPickEntity = null;
                minecraft.hitResult =
                        localPlayer.pick(localPlayer.blockInteractionRange(), 1.0F, false);
            }
        } catch (Throwable throwable2) {
        }
    }
}
