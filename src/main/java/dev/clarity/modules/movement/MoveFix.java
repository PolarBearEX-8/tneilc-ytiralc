package dev.clarity.modules.movement;

import java.nio.charset.StandardCharsets;
import dev.clarity.LocalPlayerRotationState;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.bots.BotModule;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.modules.visual.Freecam;
import dev.clarity.script.ScriptManager;
import net.minecraft.util.Mth;

public class MoveFix extends ModuleBase {
    private static MoveFix instance;
    private static volatile boolean movementFrozen = false;

    public MoveFix() {
        super("MoveFix", "Movement");
        instance = this;
    }

    public static void setMovementFrozen(boolean bl) {
        movementFrozen = bl;
    }

    public static boolean isMovementFrozen() {
        return movementFrozen || Freecam.isActive() && Freecam.shouldFreezePlayer();
    }

    public static boolean canFixRotation() {
        return instance != null && instance.isEnabled()
                ? !"None".equals(instance.getSetting("Mode", "Silent"))
                : false;
    }

    public static boolean correctsInput() {
        return instance != null && instance.isEnabled()
                ? "Silent".equals(instance.getSetting("Mode", "Silent"))
                : false;
    }

    public static boolean shouldApplyRotationFix() {
        if (BotModule.fighting() && AimAssist.hasSilentRotation()) {
            return true;
        }

        if (AimAssist.hasSilentRotation() && ScriptManager.fixesMovement()) {
            return true;
        }

        if (instance == null || !instance.isEnabled()) {
            return false;
        }

        if (!AimAssist.hasSilentRotation()) {
            return false;
        }

        String string = (String) instance.getSetting("Mode", "Silent");
        return !"None".equals(string);
    }

    public static boolean shouldCorrectMovementInput() {
        if (!shouldApplyRotationFix()) {
            return false;
        } else {
            return instance == null
                    ? false
                    : ScriptManager.fixesMovement()
                            || "Silent".equals(instance.getSetting("Mode", "Silent"));
        }
    }

    public static void onMovementInput(MoveFix.EventMovementInput eventMovementInput) {
        ScriptManager.input(eventMovementInput);
        if (!eventMovementInput.aimed) {
            if (shouldCorrectMovementInput()) {
                if (LocalPlayerRotationState.silentActive) {
                    eventMovementInput.syncFloatsFromBooleans();
                    float f = eventMovementInput.forwardAmount;
                    float g = eventMovementInput.sidewaysAmount;
                    if (f != 0.0F || g != 0.0F) {
                        float h = LocalPlayerRotationState.realYaw;
                        float i = LocalPlayerRotationState.tickServerYaw;
                        float j = (float) Math.toDegrees(getDirection(h, f, g));
                        float[] k = bestInputFor(i, j);
                        float l = k[0];
                        float m = k[1];
                        eventMovementInput.forwardAmount = l;
                        eventMovementInput.sidewaysAmount = m;
                        eventMovementInput.syncBooleansFromFloats();
                    }
                }
            }
        }
    }

    public static float[] bestInputFor(float f, float g) {
        float h = 0.0F;
        float i = 0.0F;
        float j = Float.MAX_VALUE;

        for (float k = -1.0F; k <= 1.0F; k++) {
            for (float l = -1.0F; l <= 1.0F; l++) {
                if (k != 0.0F || l != 0.0F) {
                    float m = (float) Math.toDegrees(getDirection(f, k, l));
                    float n = Math.abs(Mth.wrapDegrees(g - m));
                    if (!(n >= j)) {
                        j = n;
                        h = k;
                        i = l;
                    }
                }
            }
        }

        return new float[] {h, i};
    }

    public static float yawOf(double d, double e) {
        return (float) Math.toDegrees(Math.atan2(-d, e));
    }

    public static double getDirection(float f, float g, float h) {
        if (g < 0.0F) {
            f += 180.0F;
        }

        float i = 1.0F;
        if (g < 0.0F) {
            i = -0.5F;
        } else if (g > 0.0F) {
            i = 0.5F;
        }

        if (h > 0.0F) {
            f -= 90.0F * i;
        }

        if (h < 0.0F) {
            f += 90.0F * i;
        }

        return Math.toRadians(f);
    }

    public static class EventMovementInput {
        public boolean aimed;
        public boolean forward;
        public boolean back;
        public boolean left;
        public boolean right;
        public boolean jump;
        public boolean sneak;
        public boolean sprint;
        public float forwardAmount;
        public float sidewaysAmount;
        public final boolean originalForward;
        public final boolean originalBack;
        public final boolean originalLeft;
        public final boolean originalRight;
        public final boolean originalJump;
        public final boolean originalSneak;
        public final boolean originalSprint;

        public EventMovementInput(
                boolean bl,
                boolean bl1,
                boolean bl2,
                boolean bl3,
                boolean bl4,
                boolean bl5,
                boolean bl6) {
            this.forward = bl;
            this.back = bl1;
            this.left = bl2;
            this.right = bl3;
            this.jump = bl4;
            this.sneak = bl5;
            this.sprint = bl6;
            this.originalForward = bl;
            this.originalBack = bl1;
            this.originalLeft = bl2;
            this.originalRight = bl3;
            this.originalJump = bl4;
            this.originalSneak = bl5;
            this.originalSprint = bl6;
            this.syncFloatsFromBooleans();
        }

        public void syncFloatsFromBooleans() {
            this.forwardAmount = this.forward ? 1.0F : (this.back ? -1.0F : 0.0F);
            this.sidewaysAmount = this.left ? 1.0F : (this.right ? -1.0F : 0.0F);
        }

        public void syncBooleansFromFloats() {
            this.forward = this.forwardAmount > 0.0F;
            this.back = this.forwardAmount < 0.0F;
            this.left = this.sidewaysAmount > 0.0F;
            this.right = this.sidewaysAmount < 0.0F;
        }
    }
}
