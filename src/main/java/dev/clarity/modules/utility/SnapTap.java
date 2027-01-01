package dev.clarity.modules.utility;

import java.nio.charset.StandardCharsets;
import dev.clarity.PerMovementEvents;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.movement.MoveFix;
import net.minecraft.client.Minecraft;

public class SnapTap extends ModuleBase {
    private boolean wasLeftPressed = false;
    private boolean wasRightPressed = false;
    private boolean wasForwardPressed = false;
    private boolean wasBackPressed = false;
    private boolean lastHorizontal = false;
    private boolean lastVertical = false;

    public SnapTap() {
        super("Snap Tap", "Utility");
        PerMovementEvents.register(this::onMove);
    }

    @Override
    public void onDisable() {
        this.wasLeftPressed = false;
        this.wasRightPressed = false;
        this.wasForwardPressed = false;
        this.wasBackPressed = false;
    }

    private void onMove(MoveFix.EventMovementInput eventMovementInput) {
        if (this.isEnabled()) {
            if (Minecraft.getInstance().gui.screen() == null) {
                boolean bl = eventMovementInput.left && !this.wasLeftPressed;
                boolean bl1 = eventMovementInput.right && !this.wasRightPressed;
                if (bl && !bl1) {
                    this.lastHorizontal = false;
                }

                if (bl1 && !bl) {
                    this.lastHorizontal = true;
                }

                if (eventMovementInput.left && eventMovementInput.right) {
                    if (this.lastHorizontal) {
                        eventMovementInput.left = false;
                    } else {
                        eventMovementInput.right = false;
                    }
                }

                boolean bl2 = eventMovementInput.forward && !this.wasForwardPressed;
                boolean bl3 = eventMovementInput.back && !this.wasBackPressed;
                if (bl2 && !bl3) {
                    this.lastVertical = true;
                }

                if (bl3 && !bl2) {
                    this.lastVertical = false;
                }

                if (eventMovementInput.forward && eventMovementInput.back) {
                    if (this.lastVertical) {
                        eventMovementInput.back = false;
                    } else {
                        eventMovementInput.forward = false;
                    }
                }

                this.wasLeftPressed = eventMovementInput.originalLeft;
                this.wasRightPressed = eventMovementInput.originalRight;
                this.wasForwardPressed = eventMovementInput.originalForward;
                this.wasBackPressed = eventMovementInput.originalBack;
            }
        }
    }
}
