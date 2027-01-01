package dev.clarity.modules.combat;

import dev.clarity.event.EventPacketReceive;
import java.nio.charset.StandardCharsets;
import dev.clarity.PerPacketEvents;
import dev.clarity.modules.movement.PullBack;
import dev.clarity.modules.visual.Notifications;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec3;

final class AirBrake extends PullBack {
    private static final Input SNEAK = new Input(false, false, false, false, false, true, false);
    private static final double AIR = 0.6;
    private static final double DEEP = 16.0;
    private static final double PUSH = 0.05;
    private static final double SLOW = 0.05;
    private static final double HIGH = 0.1;
    private static final int LIFTED = 6;
    private static final int SHORT = 6;
    private static final int LONG = 8;
    private static final long OWN = 400000000L;
    private final AntiKnockback module;
    private volatile long teleported;
    private int window;
    private int left;
    private Vec3 ground;

    AirBrake(AntiKnockback antiKnockback) {
        this.module = antiKnockback;
        PerPacketEvents.register(
                eventPacketReceive -> {
                    if (eventPacketReceive.getPacket() instanceof ClientboundPlayerPositionPacket) {
                        this.teleported = System.nanoTime();
                    }
                });
    }

    @Override
    protected boolean catches(Packet packet) {
        return this.module.isBraking()
                && packet
                        instanceof ClientboundSetEntityMotionPacket clientboundSetEntityMotionPacket
                && clientboundSetEntityMotionPacket.movement().horizontalDistance() > 0.05
                && System.nanoTime() - this.teleported > 400000000L;
    }

    @Override
    protected boolean wants(Minecraft minecraft, LocalPlayer localPlayer) {
        boolean bl = this.isCatching();
        boolean bl1 =
                this.module.isBraking() && free(minecraft, localPlayer) && !localPlayer.onGround();
        double d = bl1 ? gap(localPlayer, localPlayer.position(), 16.0) : 0.0;
        bl1 &= d >= 0.6 && d < 16.0;
        if (bl && !bl1) {
            this.release();
            this.window = 6;
            return false;
        }

        if (!bl && this.window == 0) {
            return false;
        }

        if (!bl) {
            this.window--;
        }

        if (bl1 && (bl || !(localPlayer.getDeltaMovement().horizontalDistance() < 0.05))) {
            this.window = 0;
            this.ground = localPlayer.position().add(0.0, -d, 0.0);
            this.left = localPlayer.getDeltaMovement().y > 0.1 ? 8 : 6;
            return true;
        } else {
            return false;
        }
    }

    @Override
    protected void step(Minecraft minecraft, LocalPlayer localPlayer) {
        switch (this.stage) {
            case 0:
                this.quiet(localPlayer);
                this.ask(localPlayer);
                this.stage = 1;
                break;
            case 1:
                this.dash(
                        this.left % 2 == 0 ? this.ground : this.ground.add(0.0, 0.001, 0.0), true);
                if (--this.left == 0) {
                    this.stage = 2;
                }
                break;
            case 2:
                this.press(SNEAK);
                this.dash(this.ground, true);
                this.stage = 3;
                break;
            default:
                if (!this.arrived()) {
                    this.late();
                    return;
                }

                Vec3 vec3 = this.finish();
                this.travel(localPlayer, new Vec3(0.0, vec3.y, 0.0));
                this.stop();
        }
    }

    @Override
    protected void unanswered() {
        Notifications.push("Anti Knockback", "This server did not answer. Grim mode only works on Grim", false);
        this.module.setEnabled(false);
    }
}
