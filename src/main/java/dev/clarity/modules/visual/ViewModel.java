package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;
import net.minecraft.world.InteractionHand;

public class ViewModel extends ModuleBase {
    public static volatile ViewModel INSTANCE;

    public ViewModel() {
        super("ViewModel", "Visual");
        INSTANCE = this;
    }

    public boolean isMirror() {
        return (Boolean) this.getSetting("Mirror", false);
    }

    public float getPosX(InteractionHand interactionHand) {
        if (this.isMirror()) {
            float f = (Float) this.getSetting("PosX", 0.0F);
            return interactionHand == InteractionHand.MAIN_HAND ? f : f * -1.0F;
        } else {
            return interactionHand == InteractionHand.MAIN_HAND
                    ? (Float) this.getSetting("Main PosX", 0.0F)
                    : (Float) this.getSetting("Off PosX", 0.0F);
        }
    }

    public float getPosY(InteractionHand interactionHand) {
        if (this.isMirror()) {
            return (Float) this.getSetting("PosY", 0.0F);
        } else {
            return interactionHand == InteractionHand.MAIN_HAND
                    ? (Float) this.getSetting("Main PosY", 0.0F)
                    : (Float) this.getSetting("Off PosY", 0.0F);
        }
    }

    public float getPosZ(InteractionHand interactionHand) {
        if (this.isMirror()) {
            return (Float) this.getSetting("PosZ", 0.0F);
        } else {
            return interactionHand == InteractionHand.MAIN_HAND
                    ? (Float) this.getSetting("Main PosZ", 0.0F)
                    : (Float) this.getSetting("Off PosZ", 0.0F);
        }
    }

    public float getRotX(InteractionHand interactionHand) {
        if (this.isMirror()) {
            return (Float) this.getSetting("RotX", 0.0F);
        } else {
            return interactionHand == InteractionHand.MAIN_HAND
                    ? (Float) this.getSetting("Main RotX", 0.0F)
                    : (Float) this.getSetting("Off RotX", 0.0F);
        }
    }

    public float getRotY(InteractionHand interactionHand) {
        if (this.isMirror()) {
            return (Float) this.getSetting("RotY", 0.0F);
        } else {
            return interactionHand == InteractionHand.MAIN_HAND
                    ? (Float) this.getSetting("Main RotY", 0.0F)
                    : (Float) this.getSetting("Off RotY", 0.0F);
        }
    }

    public float getRotZ(InteractionHand interactionHand) {
        if (this.isMirror()) {
            return (Float) this.getSetting("RotZ", 0.0F);
        } else {
            return interactionHand == InteractionHand.MAIN_HAND
                    ? (Float) this.getSetting("Main RotZ", 0.0F)
                    : (Float) this.getSetting("Off RotZ", 0.0F);
        }
    }

    public float getScale(InteractionHand interactionHand) {
        if (this.isMirror()) {
            return (Float) this.getSetting("Scale", 1.0F);
        } else {
            return interactionHand == InteractionHand.MAIN_HAND
                    ? (Float) this.getSetting("Main Scale", 1.0F)
                    : (Float) this.getSetting("Off Scale", 1.0F);
        }
    }

    public static boolean isActive() {
        ViewModel viewModel = INSTANCE;
        return viewModel != null && viewModel.isEnabled();
    }
}
