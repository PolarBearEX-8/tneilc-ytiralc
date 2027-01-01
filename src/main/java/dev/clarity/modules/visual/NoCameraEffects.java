package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;

public class NoCameraEffects extends ModuleBase {
    public static NoCameraEffects INSTANCE;
    private Boolean previousBob;
    private Double previousFov;

    public NoCameraEffects() {
        super("No Camera Effects", "Visual");
        INSTANCE = this;
        if (this.isEnabled()) {
            this.sync();
        }
    }

    public static boolean noHurtCam() {
        return INSTANCE != null
                && INSTANCE.isEnabled()
                && (Boolean) INSTANCE.getSetting("No Hurt Cam", true);
    }

    @Override
    public void onEnable() {
        this.sync();
    }

    @Override
    public void onDisable() {
        Options options = options();
        if (options != null) {
            this.restoreBob(options);
            this.restoreFov(options);
        }
    }

    @Override
    public void onTick() {
        this.sync();
    }

    private void sync() {
        Options options = options();
        if (options != null) {
            if ((Boolean) this.getSetting("No Bob", true)) {
                if (this.previousBob == null) {
                    this.previousBob = (Boolean) options.bobView().get();
                }

                if ((Boolean) options.bobView().get()) {
                    options.bobView().set(false);
                }
            } else {
                this.restoreBob(options);
            }

            if ((Boolean) this.getSetting("No FOV Change", true)) {
                if (this.previousFov == null) {
                    this.previousFov = (Double) options.fovEffectScale().get();
                }

                if ((Double) options.fovEffectScale().get() != 0.0) {
                    options.fovEffectScale().set(0.0);
                }
            } else {
                this.restoreFov(options);
            }
        }
    }

    private void restoreBob(Options options) {
        if (this.previousBob != null) {
            options.bobView().set(this.previousBob);
            this.previousBob = null;
        }
    }

    private void restoreFov(Options options) {
        if (this.previousFov != null) {
            options.fovEffectScale().set(this.previousFov);
            this.previousFov = null;
        }
    }

    private static Options options() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft == null ? null : minecraft.options;
    }
}
