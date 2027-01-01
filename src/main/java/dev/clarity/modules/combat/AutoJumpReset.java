package dev.clarity.modules.combat;

import java.nio.charset.StandardCharsets;
import java.util.Random;
import dev.clarity.PerMovementEvents;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.movement.MoveFix;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public class AutoJumpReset extends ModuleBase {
    private static AutoJumpReset INSTANCE;
    private final Random rng = new Random();
    private boolean pending = false;

    public AutoJumpReset() {
        super("Auto Jump Reset", "Combat");
        INSTANCE = this;
        PerMovementEvents.register(this::onMovementInput);
    }

    @Override
    public void onDisable() {
        this.pending = false;
    }

    public static void onKnockback() {
        AutoJumpReset autoJumpReset = INSTANCE;
        if (autoJumpReset != null && autoJumpReset.isEnabled()) {
            LocalPlayer localPlayer = Minecraft.getInstance().player;
            if (localPlayer != null && canJump(localPlayer)) {
                int i = (Integer) autoJumpReset.getSetting("Chance", 100);
                if (i >= 100 || autoJumpReset.rng.nextInt(100) < i) {
                    autoJumpReset.pending = true;
                }
            }
        }
    }

    private static boolean canJump(LocalPlayer localPlayer) {
        return localPlayer.onGround()
                && !localPlayer.isInWater()
                && !localPlayer.isInLava()
                && !localPlayer.onClimbable();
    }

    private void onMovementInput(MoveFix.EventMovementInput eventMovementInput) {
        if (this.pending) {
            this.pending = false;
            if (this.isEnabled()) {
                LocalPlayer localPlayer = Minecraft.getInstance().player;
                if (localPlayer != null && canJump(localPlayer)) {
                    eventMovementInput.jump = true;
                }
            }
        }
    }
}
