package dev.clarity.modules.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import dev.clarity.WorldRenderEvent;
import dev.clarity.config.ConfigMigrate;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.modules.visual.cosmetics.Attach;
import dev.clarity.render.PoseCapture;
import dev.clarity.render.ShaderWarmup;
import dev.clarity.render.worldfx.CosmeticRender;
import dev.clarity.render.worldfx.GoreFx;
import dev.clarity.render.worldfx.HeadWrap;
import dev.clarity.render.worldfx.SdfCosmetic;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;

public class Hats extends ModuleBase {
    public static Hats INSTANCE;
    private final WorldRenderEvent.Listener renderListener = this::onWorldRender;
    private boolean listenerRegistered = false;
    private final long startNanos = System.nanoTime();
    private long lastNanos = 0L;
    private double lastX;
    private double lastZ;
    private double prevVx;
    private double prevVz;
    private double lastYaw = Double.NaN;
    private boolean havePrev = false;
    private double swayR;
    private double swayF;
    private double swayVR;
    private double swayVF;
    private static final float[] QARAMS = new float[4];
    private static final float[] PARAMS = new float[4];

    public Hats() {
        super("Hats", "Visual");
        ConfigMigrate.value("Hats", "Hat", Hats::current);
        INSTANCE = this;
        if (this.isEnabled()) {
            this.registerListener();
        }
    }

    @Override
    public void onEnable() {
        this.registerListener();
    }

    @Override
    public void onDisable() {
        this.unregisterListener();
    }

    private void registerListener() {
        if (!this.listenerRegistered) {
            this.listenerRegistered = true;
            WorldRenderEvent.register(this.renderListener);
        }
    }

    private void unregisterListener() {
        if (this.listenerRegistered) {
            this.listenerRegistered = false;
            WorldRenderEvent.unregister(this.renderListener);
        }
    }

    private void onWorldRender(PoseStack poseStack, float f) {
        if (this.isEnabled()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft != null && minecraft.level != null && minecraft.player != null) {
                boolean bl =
                        minecraft.options.getCameraType().isFirstPerson() && !Freecam.isActive();
                if (!GoreFx.hidesLocalPlayer()
                        && (!bl || !(Boolean) this.getSetting("Hide In First Person", true))) {
                    this.draw(minecraft.player, f, true);
                }
            }
        }
    }

    private int selected() {
        return Math.max(
                0, SdfCosmetic.hat(current((String) this.getSetting("Hat", "Halo"))));
    }

    private void draw(Player player, float f, boolean bl) {
        int i = this.selected();
        float g = Math.max(0.2F, Math.min(3.0F, (Float) this.getSetting("Scale", 1.0F)));
        float h = clamp01((Float) this.getSetting("Opacity", 1.0F));
        float j = (Float) this.getSetting("Height", 0.0F);
        boolean bl1 = (Boolean) this.getSetting("Animate", true);
        boolean bl2 = (Boolean) this.getSetting("Through Walls", false);
        boolean bl3 = (Boolean) this.getSetting("Follow Head Tilt", true);
        int k;
        int l;
        if ((Boolean) this.getSetting("Natural Colors", true)) {
            k = SdfCosmetic.HAT_COLORS[i][0];
            l = SdfCosmetic.HAT_COLORS[i][1];
        } else {
            k = ThemeColors.resolveRgb(this.getSetting("Color", ""), -8090, false) & 16777215;
            l = ThemeColors.resolveRgb(this.getSetting("Second Color", ""), -26052, true) & 16777215;
        }

        double d = player.xOld + (player.getX() - player.xOld) * f;
        double e = player.yOld + (player.getY() - player.yOld) * f;
        double m = player.zOld + (player.getZ() - player.zOld) * f;
        float n = Mth.rotLerp(f, player.yBodyRotO, player.yBodyRot);
        float o = Mth.rotLerp(f, player.yHeadRotO, player.yHeadRot);
        float p =
                bl && ServerRotations.shouldApply() && AimAssist.hasSilentRotation()
                        ? ServerRotations.serverPitchLerp(f)
                        : Mth.lerp(f, player.xRotO, player.getXRot());
        Pose pose = player.getPose();
        Attach.Subject subject =
                new Attach.Subject(
                        d,
                        e,
                        m,
                        n,
                        o,
                        p,
                        player.getBbHeight(),
                        pose == Pose.CROUCHING,
                        pose == Pose.SWIMMING,
                        pose == Pose.FALL_FLYING,
                        bl3 ? 1.0 : 0.0);
        Attach.Frame frame =
                PoseCapture.frame(player, Attach.HEAD, subject).shifted(0.0, 0.234 + j, 0.0);
        g *= PoseCapture.headScale(player);
        if (SdfCosmetic.wraps(i)) {
            CosmeticRender.fullbright = (Boolean) this.getSetting("Fullbright", false);
            HeadWrap.draw(
                    i, player, frame, g, CosmeticRender.rgb(k), CosmeticRender.rgb(l), h, bl2);
            CosmeticRender.fullbright = false;
        } else {
            long q = System.nanoTime();
            double r = (q - this.startNanos) / 1.0E9;
            if (bl) {
                double s =
                        this.lastNanos == 0L ? 0.016 : Math.min(0.05, (q - this.lastNanos) / 1.0E9);
                this.lastNanos = q;
                double t = (frame.ox - this.lastX) / Math.max(s, 0.001);
                double u = (frame.oz - this.lastZ) / Math.max(s, 0.001);
                if (!this.havePrev || Math.abs(t) > 40.0 || Math.abs(u) > 40.0) {
                    t = 0.0;
                    u = 0.0;
                    this.prevVx = 0.0;
                    this.prevVz = 0.0;
                }

                this.havePrev = true;
                this.lastX = frame.ox;
                this.lastZ = frame.oz;
                double v = (t - this.prevVx) / Math.max(s, 0.001);
                double w = (u - this.prevVz) / Math.max(s, 0.001);
                this.prevVx = t;
                this.prevVz = u;
                double x = v * frame.rx + w * frame.rz;
                double y = v * frame.fx + w * frame.fz;
                double z = Math.toRadians(o);
                double ba =
                        Double.isNaN(this.lastYaw)
                                ? 0.0
                                : Math.atan2(Math.sin(z - this.lastYaw), Math.cos(z - this.lastYaw))
                                        / Math.max(s, 0.001);
                this.lastYaw = z;
                if (!bl1) {
                    x = 0.0;
                    y = 0.0;
                    ba = 0.0;
                }

                double bb = 60.0;
                double bc = 7.0;
                this.swayVR =
                        this.swayVR
                                + (-bb * this.swayR - bc * this.swayVR - x * 0.9 + ba * 0.25) * s;
                this.swayVF = this.swayVF + (-bb * this.swayF - bc * this.swayVF - y * 0.9) * s;
                this.swayR = clampD(this.swayR + this.swayVR * s, -0.15, 0.15);
                this.swayF = clampD(this.swayF + this.swayVF * s, -0.15, 0.15);
            }

            PARAMS[1] = bl1 ? 1.0F : 0.0F;
            QARAMS[0] = (float) this.swayR;
            QARAMS[2] = (float) this.swayF;
            CosmeticRender.fullbright = (Boolean) this.getSetting("Fullbright", false);
            CosmeticRender.sdf(
                    "sdfhat",
                    SdfCosmetic.hatVariant(i),
                    SdfCosmetic.hatBox(i),
                    frame,
                    g,
                    CosmeticRender.rgb(k),
                    CosmeticRender.rgb(l),
                    PARAMS,
                    QARAMS,
                    h,
                    bl2,
                    (float) (bl1 ? r % 3600.0 : 1.3));
            CosmeticRender.fullbright = false;
        }
    }

    private static double clampD(double d, double e, double f) {
        return d < e ? e : (d > f ? f : d);
    }

    private static String current(String string) {
        return switch (string) {
            case "Bandana", "Durag", "Candles" ->
                    string;
            case "Candle Crown", "Crown", "Royal Crown", "Spiked Crown", "Laurel Wreath", "Tiara", "Flame Crown", "Ice Crown", "Floating Crown", "Celestial Crown", "Nebula Crown" ->
                    "Candles";
            default -> "Halo";
        };
    }

    private static float clamp01(float f) {
        return f < 0.0F ? 0.0F : (f > 1.0F ? 1.0F : f);
    }

    @Override
    public void warmup(ShaderWarmup.Plan plan) {
        int i = this.selected();
        boolean bl = (Boolean) this.getSetting("Through Walls", false);
        String string = String.valueOf(SdfCosmetic.hatVariant(i));
        plan.flush("sdfhat#" + string, bl, SdfCosmetic.wraps(i));
        if (SdfCosmetic.wraps(i)) {
            plan.flush("bandana", bl, true);
        }
    }
}
