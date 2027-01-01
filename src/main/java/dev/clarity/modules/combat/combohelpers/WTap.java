package dev.clarity.modules.combat.combohelpers;

import java.nio.charset.StandardCharsets;
import dev.clarity.EventStartAttack;
import dev.clarity.modules.movement.MoveFix;

public class WTap extends ComboMode {
    @Override
    protected boolean validateAttack(EventStartAttack eventStartAttack) {
        return mc.player != null && mc.player.zza > 0.0F;
    }

    @Override
    protected void applyMovement(MoveFix.EventMovementInput eventMovementInput) {
        int i =
                ComboHelper.instance != null
                        ? (Integer) ComboHelper.instance.getSetting("W-Tap Duration", 3)
                        : 3;
        int j =
                ComboHelper.instance != null
                        ? (Integer) ComboHelper.instance.getSetting("W-Tap Reaction", 0)
                        : 0;
        boolean bl =
                ComboHelper.instance != null
                        && (Boolean) ComboHelper.instance.getSetting("W-Tap Ground Only", false);
        int k = mc.player.tickCount - this.attackTick;
        int l = j + i;
        if (k > l) {
            this.attackTick = -1;
        } else if (k > j) {
            if (!bl || mc.player.onGround()) {
                eventMovementInput.forward = false;
                eventMovementInput.sprint = false;
                if (mc.player.isSprinting()) {
                    mc.player.setSprinting(false);
                }
            }
        }
    }
}
