package dev.clarity.modules.combat;

import java.nio.charset.StandardCharsets;
import dev.clarity.PerPacketSendEvents;
import dev.clarity.event.EventPacketSend;
import dev.clarity.modules.ModuleBase;
import dev.clarity.util.AccessorCompat;
import dev.clarity.util.DirectSend;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class ProjectileFlinger extends ModuleBase {
    public ProjectileFlinger() {
        super("Projectile Flinger", "Combat");
        PerPacketSendEvents.register(this::onSend);
    }

    private boolean thrown(ItemStack itemStack) {
        if (itemStack.is(Items.SNOWBALL)) {
            return (Boolean) this.getSetting("Snowballs", true);
        } else {
            return !itemStack.is(Items.EGG)
                            && !itemStack.is(Items.BROWN_EGG)
                            && !itemStack.is(Items.BLUE_EGG)
                    ? false
                    : (Boolean) this.getSetting("Eggs", true);
        }
    }

    private void onSend(EventPacketSend eventPacketSend) {
        Minecraft minecraft = Minecraft.getInstance();
        if (this.isEnabled() && minecraft.player != null && minecraft.level != null) {
            LocalPlayer localPlayer = minecraft.player;
            Packet packet = eventPacketSend.getPacket();
            float f;
            float g;
            if (packet instanceof ServerboundUseItemPacket serverboundUseItemPacket) {
                ItemStack itemStack = localPlayer.getItemInHand(serverboundUseItemPacket.hand());
                if (!this.thrown(itemStack) || localPlayer.getCooldowns().isOnCooldown(itemStack)) {
                    return;
                }

                f = serverboundUseItemPacket.yRot();
                g = serverboundUseItemPacket.xRot();
            } else {
                if (!(packet instanceof ServerboundPlayerActionPacket serverboundPlayerActionPacket)
                        || serverboundPlayerActionPacket.getAction() != Action.RELEASE_USE_ITEM) {
                    return;
                }

                ItemStack itemStack1 = localPlayer.getUseItem();
                boolean bl = itemStack1.is(Items.BOW) && (Boolean) this.getSetting("Bows", true);
                boolean bl1 =
                        itemStack1.is(Items.TRIDENT)
                                && (Boolean) this.getSetting("Tridents", true)
                                && localPlayer.getTicksUsingItem() >= 10;
                if (!bl && !bl1) {
                    return;
                }

                f = AccessorCompat.yRotLast(localPlayer);
                g = AccessorCompat.xRotLast(localPlayer);
            }

            if (!localPlayer.isPassenger()) {
                Vec3 vec32 = Vec3.directionFromRotation(g, f);
                if (localPlayer.onGround()) {
                    vec32 = new Vec3(vec32.x, 0.0, vec32.z);
                }

                if (!(vec32.lengthSqr() < 1.0E-6)) {
                    vec32 = vec32.normalize();
                    double d = (Double) this.getSetting("Power", 9.0);
                    double e = clearDistance(localPlayer, vec32.scale(-1.0), d);
                    if (!(e < 0.5)) {
                        Vec3 vec3 = localPlayer.position();
                        Vec3 vec31 = vec3.subtract(vec32.scale(e));
                        boolean bl2 = localPlayer.onGround();
                        boolean bl3 = localPlayer.horizontalCollision;
                        eventPacketSend.cancel();
                        DirectSend.send(new PosRot(vec31.x, vec31.y, vec31.z, f, g, bl2, bl3));
                        DirectSend.send(ServerboundClientTickEndPacket.INSTANCE);
                        DirectSend.send(new PosRot(vec3.x, vec3.y, vec3.z, f, g, bl2, bl3));
                        DirectSend.send(packet);
                        DirectSend.send(ServerboundClientTickEndPacket.INSTANCE);
                    }
                }
            }
        }
    }

    private static double clearDistance(LocalPlayer localPlayer, Vec3 vec3, double d) {
        AABB aABB = localPlayer.getBoundingBox();
        double e = 0.25;

        double f;
        for (f = 0.0; f + e <= d; f += e) {
            AABB aABB1 = aABB.move(vec3.scale(f + e));
            if (!localPlayer.level().noCollision(localPlayer, aABB1)) {
                break;
            }
        }

        return f;
    }
}
