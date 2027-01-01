package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;

public class NoRender extends ModuleBase {
    public static volatile NoRender INSTANCE;

    public NoRender() {
        super("NoRender", "Visual");
        INSTANCE = this;
    }

    public boolean shouldCancelFire() {
        return !this.isEnabled() ? false : (Boolean) this.getSetting("Fire Overlay", true);
    }

    public boolean shouldCancelNausea() {
        return !this.isEnabled() ? false : (Boolean) this.getSetting("Nausea Overlay", true);
    }

    public boolean shouldCancelPortal() {
        return !this.isEnabled() ? false : (Boolean) this.getSetting("Portal Overlay", true);
    }

    public boolean shouldCancelSpyglass() {
        return !this.isEnabled() ? false : (Boolean) this.getSetting("Spyglass Overlay", true);
    }

    public boolean shouldCancelScoreboard() {
        return !this.isEnabled() ? false : (Boolean) this.getSetting("Scoreboard", false);
    }

    public boolean shouldCancelVignette() {
        return !this.isEnabled() ? false : (Boolean) this.getSetting("Vignette", false);
    }

    public boolean shouldCancelTotemAnimation() {
        return !this.isEnabled() ? false : (Boolean) this.getSetting("Totem Animation", false);
    }

    public static boolean hideExplosionParticlesAt(double d, double e, double f) {
        NoRender noRender = INSTANCE;
        return noRender != null && noRender.shouldCancelExplosionParticles()
                ? true
                : CrystalView.hideParticlesAt(d, e, f);
    }

    public boolean shouldCancelExplosionParticles() {
        return !this.isEnabled() ? false : (Boolean) this.getSetting("Explosion Particles", false);
    }
}
