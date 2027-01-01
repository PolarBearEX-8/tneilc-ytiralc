package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;

public class Drugs extends ModuleBase {
    public static Drugs INSTANCE;
    public static final String[] STYLES =
            new String[] {
                "Shrooms", "Acid", "Weed", "Drunk", "DMT", "Ketamine", "Caffeine"
            };
    private static final long START = System.nanoTime();
    private long enabledAt = System.nanoTime();

    public Drugs() {
        super("Drugs", "Visual");
        INSTANCE = this;
    }

    @Override
    public void onEnable() {
        this.enabledAt = System.nanoTime();
    }

    public static boolean active() {
        Drugs drugs = INSTANCE;
        return drugs != null && drugs.isEnabled();
    }

    public static int style() {
        String string =
                INSTANCE == null ? STYLES[0] : (String) INSTANCE.getSetting("Drug", STYLES[0]);

        for (int i = 0; i < STYLES.length; i++) {
            if (STYLES[i].equals(string)) {
                return i;
            }
        }

        return 0;
    }

    public static float amount() {
        Drugs drugs = INSTANCE;
        if (drugs == null) {
            return 0.0F;
        }

        float f =
                Math.max(0.0F, Math.min(100.0F, (Float) drugs.getSetting("Intensity", 70.0F)))
                        / 100.0F;
        float g = Math.max(0.0F, (Float) drugs.getSetting("Come Up", 3.0F));
        if (g > 0.0F) {
            float h = (float) (System.nanoTime() - drugs.enabledAt) / 1.0E9F / g;
            if (h < 1.0F) {
                f *= h * h * (3.0F - 2.0F * h);
            }
        }

        return f;
    }

    public static float time() {
        float f =
                INSTANCE == null
                        ? 1.0F
                        : Math.max(0.0F, (Float) INSTANCE.getSetting("Speed", 1.0F));
        return (float) ((System.nanoTime() - START) / 1.0E9 * f % 3600.0);
    }
}
