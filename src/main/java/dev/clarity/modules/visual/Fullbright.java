package dev.clarity.modules.visual;

import net.minecraft.world.effect.MobEffect;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import dev.clarity.Unload;
import dev.clarity.compat.Nums;
import dev.clarity.modules.ModuleBase;
import dev.clarity.render.worldshader.LightVolume;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

public class Fullbright extends ModuleBase {
    public static Fullbright INSTANCE;
    private static final double FULLBRIGHT_GAMMA = 16.0;
    private double savedGamma = 1.0;
    private boolean gammaSet = false;
    private static Field optionValueField;
    private double sdx = 0.0;
    private double sdy = 0.0;
    private double sdz = -1.0;
    private long lastFrame = 0L;
    private boolean haveDir = false;

    public Fullbright() {
        super("Fullbright", "Visual");
        INSTANCE = this;
    }

    @Override
    public void onEnable() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            if (this.isGammaMode(minecraft)) {
                this.raiseGamma(minecraft);
            } else {
                applyNightVision(minecraft);
            }
        }
    }

    @Override
    public void onDisable() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            if (minecraft.options != null && this.gammaSet) {
                setGammaUnclamped(minecraft, this.savedGamma);
                this.gammaSet = false;
            }

            removeNightVision(minecraft);
        }
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            if (this.isGammaMode(minecraft)) {
                removeNightVision(minecraft);
                this.raiseGamma(minecraft);
            } else {
                if (minecraft.options != null && this.gammaSet) {
                    setGammaUnclamped(minecraft, this.savedGamma);
                    this.gammaSet = false;
                }

                applyNightVision(minecraft);
            }

            if (shaderActive()) {
                LightVolume.tick();
            }
        }
    }

    private void raiseGamma(Minecraft minecraft) {
        if (minecraft.options != null) {
            if (!this.gammaSet) {
                double d = (Double) minecraft.options.gamma().get();
                this.savedGamma = d > 1.0 ? 1.0 : d;
                this.gammaSet = true;
            }

            setGammaUnclamped(minecraft, 16.0);
        }
    }

    private String mode() {
        Object object = this.getSetting("Mode", "Gamma");
        return object == null ? "Gamma" : object.toString();
    }

    private boolean isGammaMode(Minecraft minecraft) {
        return !"Night Vision".equals(this.mode());
    }

    public static boolean shaderActive() {
        Fullbright fullbright = INSTANCE;
        if (fullbright != null && fullbright.isEnabled() && !Unload.isUnloaded()) {
            String string = fullbright.mode();
            return "Torch".equals(string) || "Lantern".equals(string) || "Moonlight".equals(string);
        } else {
            return false;
        }
    }

    private float f(String string, float f, float g, float h) {
        return Nums.clamp((Float) this.getSetting(string, f), g, h);
    }

    private float[] colour(String string, String string1, int i) {
        int j = ThemeColors.parseHexRgb(this.getSetting(string, string1), i) & 16777215;
        return new float[] {
            (j >> 16 & 0xFF) / 255.0F, (j >> 8 & 0xFF) / 255.0F, (j & 0xFF) / 255.0F
        };
    }

    public static Fullbright.Light light() {
        Fullbright fullbright = INSTANCE;
        return fullbright.buildLight();
    }

    private Fullbright.Light buildLight() {
        Minecraft minecraft = Minecraft.getInstance();
        String string = this.mode();
        int i = "Torch".equals(string) ? 1 : ("Lantern".equals(string) ? 2 : 3);
        float f = 1.0F;
        if (minecraft.level != null) {
            f = 1.0F - Nums.clamp(minecraft.level.getSkyDarken() / 11.0F, 0.0F, 1.0F) * 0.8F;
        }

        float g = (float) Nums.clamp(this.savedGamma, 0.0, 1.0);
        float h = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Camera camera = minecraft.gameRenderer.mainCamera();
        Vec3 vec3 = camera.position();
        LocalPlayer localPlayer = minecraft.player;
        boolean bl =
                minecraft.options.getCameraType().isFirstPerson()
                        && !Freecam.isActive()
                        && minecraft.getCameraEntity() == localPlayer;
        float j;
        float k;
        Vec3 vec31;
        if (localPlayer != null && !bl) {
            j = Mth.rotLerp(h, localPlayer.yRotO, localPlayer.getYRot());
            k = Mth.lerp(h, localPlayer.xRotO, localPlayer.getXRot());
            vec31 = localPlayer.getEyePosition(h);
        } else {
            j = camera.yRot();
            k = camera.xRot();
            vec31 = vec3;
        }

        double d = Math.toRadians(j);
        double e = Math.toRadians(k);
        double l = -Math.sin(d) * Math.cos(e);
        double m = -Math.sin(e);
        double n = Math.cos(d) * Math.cos(e);
        double o = -Math.cos(d);
        double p = -Math.sin(d);
        double q = -p * m;
        double r = p * l - o * n;
        double s = o * m;
        double t = Math.sqrt(q * q + r * r + s * s);
        if (t > 1.0E-6) {
            q /= t;
            r /= t;
            s /= t;
        } else {
            q = 0.0;
            r = 1.0;
            s = 0.0;
        }

        double u;
        double v;
        double w;
        if (i == 1) {
            u = o * 0.34 - q * 0.3 + l * 0.15;
            v = -r * 0.3 + m * 0.15;
            w = p * 0.34 - s * 0.3 + n * 0.15;
        } else {
            u = o * 0.32 + l * 0.2;
            v = -0.85;
            w = p * 0.32 + n * 0.2;
        }

        float[] x =
                new float[] {
                    (float) (vec31.x + u - vec3.x),
                    (float) (vec31.y + v - vec3.y),
                    (float) (vec31.z + w - vec3.z)
                };
        long y = System.nanoTime();
        double z = this.lastFrame == 0L ? 0.016 : Math.min(0.1, (y - this.lastFrame) / 1.0E9);
        this.lastFrame = y;
        float ba = this.f("Sway", 0.5F, 0.0F, 1.0F);
        if (this.haveDir && !(ba < 0.01F)) {
            double bb = 1.0 - Math.exp(-z * (40.0 - 32.0 * ba));
            this.sdx = this.sdx + (l - this.sdx) * bb;
            this.sdy = this.sdy + (m - this.sdy) * bb;
            this.sdz = this.sdz + (n - this.sdz) * bb;
            double bc = Math.sqrt(this.sdx * this.sdx + this.sdy * this.sdy + this.sdz * this.sdz);
            if (bc > 1.0E-6) {
                this.sdx /= bc;
                this.sdy /= bc;
                this.sdz /= bc;
            }
        } else {
            this.sdx = l;
            this.sdy = m;
            this.sdz = n;
            this.haveDir = true;
        }

        double bs = 9.0;
        double bt = vec31.x + this.sdx * bs - (vec31.x + u);
        double bd = vec31.y + this.sdy * bs - (vec31.y + v);
        double be = vec31.z + this.sdz * bs - (vec31.z + w);
        double bf = Math.sqrt(bt * bt + bd * bd + be * be);
        float[] bg = new float[] {(float) (bt / bf), (float) (bd / bf), (float) (be / bf)};
        float[] bh;
        float bi;
        float bj;
        if (i == 1) {
            bh = this.colour("Torch Color", "#FFF4E6", 16774374);
            bi = this.f("Torch Brightness", 1.0F, 0.2F, 3.0F);
            bj = this.f("Torch Range", 40.0F, 8.0F, 64.0F);
        } else {
            bh = this.colour("Lantern Color", "#FFCC8C", 16764044);
            float bk = this.f("Flicker", 0.3F, 0.0F, 1.0F);
            double bm = y / 1.0E9;
            float bo =
                    (float)
                            (Math.sin(bm * 7.3) * 0.4
                                    + Math.sin(bm * 13.1 + 1.3) * 0.35
                                    + Math.sin(bm * 2.1) * 0.25);
            bi = this.f("Lantern Brightness", 1.0F, 0.2F, 3.0F) * (1.0F + bo * 0.08F * bk);
            bj = this.f("Lantern Radius", 16.0F, 6.0F, 32.0F);
        }

        float bu = (float) Math.toRadians(this.f("Beam Width", 35.0F, 10.0F, 60.0F));
        float bv = bu * 0.26F;
        float bn = this.getSetting("Shadows", true) ? 1.0F : 0.0F;
        float bw = this.f("Moon Brightness", 0.16F, 0.05F, 0.5F);
        float[] bp = this.colour("Moon Color", "#9EC6FF", 10405631);
        float bq = 0.2126F * bp[0] + 0.7152F * bp[1] + 0.0722F * bp[2];
        float[] br =
                new float[] {
                    bp[0] / Math.max(bq, 0.05F),
                    bp[1] / Math.max(bq, 0.05F),
                    bp[2] / Math.max(bq, 0.05F)
                };
        return new Fullbright.Light(i, f, g, x, bg, bh, bi, bj, bu, bv, bn, bw, br);
    }

    private static void applyNightVision(Minecraft minecraft) {
        if (minecraft.player != null) {
            var holder = MobEffects.NIGHT_VISION;
            MobEffectInstance mobEffectInstance = minecraft.player.getEffect(holder);
            if (mobEffectInstance == null || mobEffectInstance.getDuration() < 40) {
                minecraft.player.addEffect(
                        new MobEffectInstance(holder, Integer.MAX_VALUE, 0, false, false, false));
            }
        }
    }

    private static void removeNightVision(Minecraft minecraft) {
        if (minecraft.player != null) {
            minecraft.player.removeEffect(MobEffects.NIGHT_VISION);
        }
    }

    private static void setGammaUnclamped(Minecraft minecraft, double d) {
        if (minecraft.options != null) {
            if (optionValueField == null) {
                minecraft.options.gamma().set(Math.min(d, 1.0));
            } else {
                try {
                    optionValueField.set(minecraft.options.gamma(), d);
                } catch (IllegalAccessException illegalAccessException) {
                }
            }
        }
    }

    static {
        try {
            optionValueField = OptionInstance.class.getDeclaredField("value");
            optionValueField.setAccessible(true);
        } catch (NoSuchFieldException noSuchFieldException1) {
            try {
                optionValueField = OptionInstance.class.getDeclaredField("f_231548_");
                optionValueField.setAccessible(true);
            } catch (NoSuchFieldException noSuchFieldException) {
            }
        }
    }

    public record Light(
            int mode,
            float skyBright,
            float userGamma,
            float[] pos,
            float[] dir,
            float[] col,
            float power,
            float range,
            float spill,
            float hot,
            float shadows,
            float moonFloor,
            float[] moonTint) {}
}
