package dev.clarity.modules.visual;

import dev.clarity.render.Shader;
import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Consumer;
import dev.clarity.WorldRenderEvent;
import dev.clarity.config.ConfigMigrate;
import dev.clarity.modules.ModuleBase;
import dev.clarity.render.worldfx.GoreFx;
import dev.clarity.render.worldfx.SkyFx;
import dev.clarity.render.worldfx.TrailFx;
import dev.clarity.render.worldfx.WorldFx;
import dev.clarity.util.ClarityRenderUtils;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class PlayerTrails extends ModuleBase {
    public static final String[] STYLES = TrailFx.STYLES;
    public static PlayerTrails INSTANCE;
    private final TrailFx fx = new TrailFx();
    private final TrailFx.Settings set = new TrailFx.Settings();
    private final WorldRenderEvent.Listener renderListener = this::onWorldRender;
    private final float[] axR = new float[3];
    private final float[] axU = new float[3];
    private final float[] axF = new float[3];
    private final double[] cam = new double[3];
    private boolean self = true;
    private boolean others = true;
    private boolean through = false;
    private long lastFrame = 0L;
    private double ambientDir = Math.random() * Math.PI * 2.0;
    private static final long START = System.nanoTime();
    private static final TrailFx.Sink SINK = WorldFx::vertex;
    private float uTime;
    private float uGlow;
    private int uStyle;
    private final Consumer<Shader> ribbonUniforms =
            shader -> {
                shader.setUniform1f("uTime", this.uTime);
                shader.setUniform1i("uStyle", this.uStyle);
                shader.setUniform1f("uGlow", this.uGlow);
            };
    private final Consumer<Shader> particleUniforms =
            shader -> {
                shader.setUniform1f("uTime", this.uTime);
                shader.setUniform1f("uGlow", this.uGlow);
            };

    private static double clock() {
        return (System.nanoTime() - START) / 1.0E9;
    }

    public static boolean hideWalkParticles(Object object) {
        PlayerTrails playerTrails = INSTANCE;
        if (playerTrails == null
                || !playerTrails.isEnabled()
                || !(Boolean) playerTrails.getSetting("Hide Walk Particles", false)) {
            return false;
        }

        if (!(object instanceof Player)) {
            return false;
        }

        if ("Everyone".equals(playerTrails.getSetting("Hide Particles For", "Self"))) {
            return true;
        }

        Minecraft minecraft = Minecraft.getInstance();
        return minecraft != null && object == minecraft.player;
    }

    public PlayerTrails() {
        super("Player Trails", "Visual");
        ConfigMigrate.value(
                "Player Trails",
                "Style",
                string ->
                        "Thorns".equals(string) ? string : TrailFx.STYLES[TrailFx.style(string)]);
        INSTANCE = this;
        this.readSettings();
        if (this.isEnabled()) {
            WorldRenderEvent.register(this.renderListener);
        }
    }

    @Override
    public void onEnable() {
        this.readSettings();
        this.lastFrame = 0L;
        WorldRenderEvent.register(this.renderListener);
    }

    @Override
    public void onDisable() {
        WorldRenderEvent.unregister(this.renderListener);
        this.fx.clear();
        SkyFx.clearTrails();
    }

    @Override
    public void onTick() {
        this.readSettings();
    }

    private void readSettings() {
        TrailFx.Settings settings = this.set;
        int i = TrailFx.style((String) this.getSetting("Style", "Shade"));
        if (i != settings.style) {
            this.fx.clear();
            SkyFx.clearTrails();
        }

        settings.style = i;
        settings.density = clamp(this.f("Density", 1.0F), 0.1F, 4.0F);
        settings.linger = clamp(this.f("Linger", 1.0F), 0.2F, 4.0F);
        settings.size = clamp(this.f("Particle Size", 1.0F), 0.2F, 3.0F);
        settings.windResponse = clamp(this.f("Wind", 1.0F), 0.0F, 3.0F);
        settings.speed = clamp(this.f("Speed", 1.0F), 0.0F, 3.0F);
        settings.opacity = clamp(this.f("Opacity", 0.9F), 0.0F, 1.0F);
        settings.glow = clamp(this.f("Glow", 1.0F), 0.0F, 2.0F);
        settings.width = Math.max(0.03F, this.f("Trail Width", 0.3F));
        settings.length = Math.max(5, (Integer) this.getSetting("Length", 30)) / 20.0;
        settings.height = this.f("Height", 0.15F);
        settings.maxParticles =
                Math.max(100, Math.min(4000, (Integer) this.getSetting("Max Particles", 1500)));
        this.self = (Boolean) this.getSetting("Self", true);
        this.others = (Boolean) this.getSetting("Others", true);
        this.through = (Boolean) this.getSetting("Through Walls", false);
        String string = (String) this.getSetting("Color Mode", "Custom");
        settings.rainbow = false;
        if ((Boolean) this.getSetting("Natural Colors", true)) {
            rgb(TrailFx.NATURAL[i][0], settings.c1);
            rgb(TrailFx.NATURAL[i][1], settings.c2);
        } else {
            rgb(
                    ThemeColors.resolveRgb(this.getSetting("Colour", "#00AAFF"), 43775, false),
                    settings.c1);
            if ("Gradient".equals(string)) {
                rgb(
                        ThemeColors.resolveRgb(
                                this.getSetting("Second Colour", "#B45CFF"), 11820287, true),
                        settings.c2);
            } else {
                for (int j = 0; j < 3; j++) {
                    settings.c2[j] = Math.min(1.0F, settings.c1[j] * 0.55F + 0.45F);
                }
            }

            settings.rainbow = "Rainbow".equals(string);
        }

        double[] e = this.getSetting("Follow Weather Wind", true) ? windNow() : null;
        if (e != null) {
            double d = 1.4 * e[1];
            settings.windX = Math.cos(e[0]) * d;
            settings.windZ = Math.sin(e[0]) * d;
        } else {
            this.ambientDir = this.ambientDir + (Math.random() - 0.5) * 0.02;
            settings.windX = Math.cos(this.ambientDir) * 0.25;
            settings.windZ = Math.sin(this.ambientDir) * 0.25;
        }
    }

    private static double[] windNow() {
        try {
            return Weather.windNow();
        } catch (Throwable throwable) {
            return null;
        }
    }

    private boolean include(AbstractClientPlayer abstractClientPlayer, Minecraft minecraft) {
        if (abstractClientPlayer.isAlive()
                && !abstractClientPlayer.isSpectator()
                && !abstractClientPlayer.isInvisible()) {
            return abstractClientPlayer == minecraft.player ? this.self : this.others;
        } else {
            return false;
        }
    }

    public static boolean gothic() {
        return INSTANCE != null
                && INSTANCE.isEnabled()
                && "Thorns".equals(INSTANCE.getSetting("Style", "Shade"));
    }

    public static boolean on(boolean bl) {
        return gothic() && (Boolean) INSTANCE.getSetting(bl ? "Self" : "Others", true);
    }

    private void onWorldRender(PoseStack poseStack, float f) {
        if (this.isEnabled()) {
            if (gothic()) {
                this.fx.clear();
            } else if (!GoreFx.hidesLocalPlayer()) {
                Minecraft minecraft = Minecraft.getInstance();
                if (minecraft.level == null) {
                    this.fx.clear();
                    SkyFx.clearTrails();
                } else {
                    long l = System.nanoTime();
                    double d =
                            this.lastFrame == 0L
                                    ? 0.016666666666666666
                                    : Math.min(0.1, (l - this.lastFrame) / 1.0E9);
                    this.lastFrame = l;
                    double e = clock();
                    TrailFx.Settings settings = this.set;
                    Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                    this.cam[0] = vec3.x;
                    this.cam[1] = vec3.y;
                    this.cam[2] = vec3.z;
                    List<AbstractClientPlayer> list = minecraft.level.players();
                    int i = 0;

                    for (int j = list.size(); i < j; i++) {
                        AbstractClientPlayer abstractClientPlayer =
                                (AbstractClientPlayer) list.get(i);
                        if (this.include(abstractClientPlayer, minecraft)) {
                            double g =
                                    abstractClientPlayer.xo
                                            + (abstractClientPlayer.getX()
                                                            - abstractClientPlayer.xo)
                                                    * f;
                            double h =
                                    abstractClientPlayer.yo
                                            + (abstractClientPlayer.getY()
                                                            - abstractClientPlayer.yo)
                                                    * f;
                            double k =
                                    abstractClientPlayer.zo
                                            + (abstractClientPlayer.getZ()
                                                            - abstractClientPlayer.zo)
                                                    * f;
                            if (settings.style >= 13) {
                                SkyFx.track(
                                        abstractClientPlayer,
                                        e,
                                        g,
                                        h,
                                        k,
                                        settings.length,
                                        settings.style - 13 == 2);
                            } else {
                                TrailFx.Emitter emitter =
                                        this.fx.emitter(abstractClientPlayer.getId(), e);
                                if (emitter != null) {
                                    double m = g - this.cam[0];
                                    double n = h - this.cam[1];
                                    double o = k - this.cam[2];
                                    this.fx.update(
                                            emitter,
                                            settings,
                                            e,
                                            d,
                                            g,
                                            h,
                                            k,
                                            abstractClientPlayer.getBbHeight(),
                                            abstractClientPlayer.onGround(),
                                            Math.sqrt(m * m + n * n + o * o));
                                }
                            }
                        }
                    }

                    if (settings.style >= 13) {
                        SkyFx.drawTrails(
                                settings.style - 13,
                                e,
                                settings.length,
                                (float) settings.width,
                                (float) settings.opacity);
                    } else {
                        this.fx.step(settings, e, d);
                        this.fx.sweep(e, settings);
                        if (!this.fx.isEmpty()) {
                            this.uTime = (float) (e * settings.speed % 3600.0);
                            this.uGlow = (float) settings.glow;
                            this.uStyle = settings.style;
                            if (TrailFx.isRibbon(settings.style)) {
                                WorldFx.begin();
                                this.fx.buildRibbons(SINK, settings, e, this.cam);
                                if (!WorldFx.isEmpty()) {
                                    WorldFx.flush("trail", this.through, this.ribbonUniforms);
                                }
                            }

                            if (this.fx.particleCount() > 0 || settings.style == 11) {
                                WorldFx.axes(this.axR, this.axU, this.axF);
                                WorldFx.begin();
                                this.fx.buildParticles(
                                        SINK, settings, e, this.cam, this.axR, this.axU, this.axF);
                                if (!WorldFx.isEmpty()) {
                                    WorldFx.flush("trailfx", this.through, this.particleUniforms);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private float f(String string, float f) {
        return ((Number) this.getSetting(string, f)).floatValue();
    }

    private static float clamp(float f, float g, float h) {
        return Math.max(g, Math.min(h, f));
    }

    private static void rgb(int i, float[] f) {
        f[0] = (i >> 16 & 0xFF) / 255.0F;
        f[1] = (i >> 8 & 0xFF) / 255.0F;
        f[2] = (i & 0xFF) / 255.0F;
    }
}
