package dev.clarity.bridge;

import dev.clarity.PerMovementEvents;
import dev.clarity.Unload;
import dev.clarity.modules.movement.MoveFix;
import dev.clarity.modules.visual.FakeSurroundings;
import dev.clarity.render.worldfx.GoreFx;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.ToggleKeyMapping;
import net.minecraft.client.player.ClientInput;
import net.minecraft.world.entity.player.Input;

public final class KeyboardInputBridge {
    private static boolean origForward;
    private static boolean origBack;
    private static boolean origLeft;
    private static boolean origRight;
    private static boolean origJump;
    private static boolean origSneak;
    private static boolean origSprint;

    private KeyboardInputBridge() {}

    public static void onTickHead() {
        try {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft == null || minecraft.options == null || Unload.isUnloaded()) {
                return;
            }

            Options options = minecraft.options;
            origForward = options.keyUp.isDown();
            origBack = options.keyDown.isDown();
            origLeft = options.keyLeft.isDown();
            origRight = options.keyRight.isDown();
            origJump = options.keyJump.isDown();
            origSneak = options.keyShift.isDown();
            origSprint = options.keySprint.isDown();
            MoveFix.EventMovementInput eventMovementInput =
                    new MoveFix.EventMovementInput(
                            origForward,
                            origBack,
                            origLeft,
                            origRight,
                            origJump,
                            origSneak,
                            origSprint);
            MoveFix.onMovementInput(eventMovementInput);
            PerMovementEvents.fire(eventMovementInput);
            if (MoveFix.isMovementFrozen()
                    || FakeSurroundings.settling()
                    || GoreFx.cameraActive()) {
                eventMovementInput.forward = false;
                eventMovementInput.back = false;
                eventMovementInput.left = false;
                eventMovementInput.right = false;
                eventMovementInput.jump = false;
                eventMovementInput.sneak = false;
                eventMovementInput.sprint = false;
            }

            options.keyUp.setDown(eventMovementInput.forward);
            options.keyDown.setDown(eventMovementInput.back);
            options.keyLeft.setDown(eventMovementInput.left);
            options.keyRight.setDown(eventMovementInput.right);
            options.keyJump.setDown(eventMovementInput.jump);
            setKey(
                    options.keyShift,
                    eventMovementInput.sneak,
                    (Boolean) options.toggleCrouch().get());
            setKey(
                    options.keySprint,
                    eventMovementInput.sprint,
                    (Boolean) options.toggleSprint().get());
        } catch (Throwable throwable) {
        }
    }

    public static void onTickReturn() {
        try {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft == null || minecraft.options == null || Unload.isUnloaded()) {
                return;
            }

            Options options = minecraft.options;
            options.keyUp.setDown(origForward);
            options.keyDown.setDown(origBack);
            options.keyLeft.setDown(origLeft);
            options.keyRight.setDown(origRight);
            options.keyJump.setDown(origJump);
            setKey(options.keyShift, origSneak, (Boolean) options.toggleCrouch().get());
            setKey(options.keySprint, origSprint, (Boolean) options.toggleSprint().get());
            if ((MoveFix.isMovementFrozen() || FakeSurroundings.settling() || GoreFx.cameraActive())
                    && minecraft.player != null
                    && minecraft.player.input instanceof ClientInput clientInput) {
                clientInput.keyPresses = Input.EMPTY;
            }
        } catch (Throwable throwable) {
        }
    }

    private static void setKey(KeyMapping keyMapping, boolean bl, boolean bl1) {
        try {
            if (keyMapping instanceof ToggleKeyMapping && bl1) {
                if (keyMapping.isDown() != bl) {
                    keyMapping.setDown(true);
                }

                return;
            }

            keyMapping.setDown(bl);
        } catch (Throwable throwable) {
        }
    }
}
