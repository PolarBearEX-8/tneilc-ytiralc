package dev.clarity.modules.movement;

import java.nio.charset.StandardCharsets;
import dev.clarity.LocalPlayerRotationState;
import dev.clarity.PerFrameEvents;
import dev.clarity.PerMovementEvents;
import dev.clarity.compat.Nums;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.bots.BotModule;
import dev.clarity.modules.client.CustomRotations;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.modules.combat.KeepSprint;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;

public class Sprint extends ModuleBase {
    private static final float MAX_FRAME_TURN = 40.0F;
    private static boolean turning;

    public Sprint() {
        super("Sprint", "Movement");
        PerMovementEvents.register(this::onMovementInput);
        PerFrameEvents.register(this::onFrame);
    }

    static boolean turning() {
        return turning;
    }

    static void takeTurn() {
        turning = true;
    }

    @Override
    public void onDisable() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            minecraft.player.setSprinting(false);
        }
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null) {
            LocalPlayer localPlayer = minecraft.player;
            if (this.canSprint(minecraft, localPlayer)) {
                localPlayer.setSprinting(true);
            }
        }
    }

    private boolean canSprint(Minecraft minecraft, Player player) {
        MoveFix.EventMovementInput eventMovementInput = PerMovementEvents.lastEvent;
        boolean bl =
                eventMovementInput != null
                        ? eventMovementInput.forward
                        : minecraft.options.keyUp.isDown();
        return bl && allowed(player) && !Scaffold.laying() && !KeepSprint.isDropping()
                ? player.onGround() || player.isSprinting()
                : false;
    }

    static boolean allowed(Player player) {
        return player.getFoodData().getFoodLevel() > 6
                && !player.isShiftKeyDown()
                && !player.isBlocking()
                && (!player.isUsingItem() || NoSlow.fullSpeed())
                && !player.hasEffect(MobEffects.BLINDNESS);
    }

    private void onMovementInput(MoveFix.EventMovementInput eventMovementInput) {
        if (turning
                && LocalPlayerRotationState.silentActive
                && !BotModule.fighting()
                && Speed.moving(eventMovementInput)) {
            float[] f =
                    MoveFix.bestInputFor(
                            LocalPlayerRotationState.tickServerYaw,
                            Speed.wantedYaw(
                                    LocalPlayerRotationState.realYaw,
                                    eventMovementInput.originalForward,
                                    eventMovementInput.originalBack,
                                    eventMovementInput.originalLeft,
                                    eventMovementInput.originalRight));
            eventMovementInput.forwardAmount = f[0];
            eventMovementInput.sidewaysAmount = f[1];
            eventMovementInput.syncBooleansFromFloats();
            if (eventMovementInput.forward
                    && this.isEnabled()
                    && !eventMovementInput.sneak
                    && !Scaffold.laying()) {
                eventMovementInput.sprint = true;
            }
        }
    }

    private void onFrame() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer localPlayer = minecraft.player;
        if (localPlayer == null
                || minecraft.level == null
                || BotModule.fighting()
                || AimAssist.hasSilentRotation()
                || AimAssist.getCurrentTarget() != null) {
            turning = false;
        } else if (!Speed.building()) {
            boolean bl = this.wantsTurn(minecraft, localPlayer);
            if (bl || turning) {
                float f = turning ? AimAssist.getSilentServerYaw() : localPlayer.getYRot();
                float g =
                        bl
                                ? Speed.wantedYaw(
                                        localPlayer.getYRot(),
                                        minecraft.options.keyUp.isDown(),
                                        minecraft.options.keyDown.isDown(),
                                        minecraft.options.keyLeft.isDown(),
                                        minecraft.options.keyRight.isDown())
                                : localPlayer.getYRot();
                float h = Mth.wrapDegrees(g - f);
                if (!bl && Math.abs(h) < 0.5F) {
                    turning = false;
                    AimAssist.clearSilentRotation();
                } else {
                    float i = Nums.clamp(h, -40.0F, 40.0F);
                    float[] j =
                            CustomRotations.shape(
                                    this,
                                    f,
                                    localPlayer.getXRot(),
                                    f + h,
                                    localPlayer.getXRot(),
                                    f + i,
                                    localPlayer.getXRot());
                    AimAssist.setSilentRotation(j[0], localPlayer.getXRot());
                    turning = true;
                }
            }
        }
    }

    private boolean wantsTurn(Minecraft minecraft, LocalPlayer localPlayer) {
        if (!this.isEnabled()
                || minecraft.gui.screen() != null
                || !"Grim Omnisprint".equals(this.getSetting("Mode", "Normal"))) {
            return false;
        } else if (!Speed.canHop(localPlayer) || !allowed(localPlayer)) {
            return false;
        } else if (minecraft.options.keyUse.isDown() || minecraft.options.keyAttack.isDown()) {
            return false;
        } else {
            return !minecraft.options.keyShift.isDown() && !minecraft.options.keyUp.isDown()
                    ? minecraft.options.keyDown.isDown()
                            || minecraft.options.keyLeft.isDown()
                                    != minecraft.options.keyRight.isDown()
                    : false;
        }
    }
}
