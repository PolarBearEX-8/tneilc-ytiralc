package dev.clarity.modules.movement;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.visual.Notifications;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

final class DoubleRise extends PullBack {
    private static final double LAST = 0.1;
    private static final double RISING = 0.25;
    private final HighJump module;
    private int asked;

    DoubleRise(HighJump highJump) {
        this.module = highJump;
        this.span = 3;
    }

    void jumped(LocalPlayer localPlayer) {
        this.asked = localPlayer.tickCount;
    }

    @Override
    protected boolean wants(Minecraft minecraft, LocalPlayer localPlayer) {
        return this.asked != 0
                && localPlayer.tickCount - this.asked >= 0
                && localPlayer.tickCount - this.asked <= 1
                && !localPlayer.onGround()
                && localPlayer.getDeltaMovement().y > 0.25
                && this.module.isEnabled()
                && free(minecraft, localPlayer);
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
                if (!this.teleported()) {
                    this.late();
                    return;
                }

                this.answer(true);
                this.accept();
                this.stage = 2;
                break;
            case 2:
                this.ask(localPlayer);
                this.stage = 3;
                break;
            case 3:
                if (!this.teleported()) {
                    this.late();
                    return;
                }

                Vec3 vec31 = this.answer(true);
                this.accept();
                if (vec31 == null) {
                    vec31 = this.vel;
                }

                this.travel(localPlayer, vec31);
                this.stage = vec31.y < 0.1 ? 4 : 2;
                break;
            default:
                Vec3 vec3 = this.answer(true);
                if (vec3 == null) {
                    this.late();
                    return;
                }

                this.travel(localPlayer, vec3);
                this.stop();
        }
    }

    @Override
    protected void reset() {
        this.asked = 0;
    }

    @Override
    protected void unanswered() {
        Notifications.push("High Jump", "This server did not answer. Grim mode only works on Grim", false);
        this.module.setEnabled(false);
    }
}
