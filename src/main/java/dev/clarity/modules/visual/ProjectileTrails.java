package dev.clarity.modules.visual;

import dev.clarity.render.Shader;
import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;
import dev.clarity.WorldRenderEvent;
import dev.clarity.modules.ModuleBase;
import dev.clarity.render.worldfx.TrailFx;
import dev.clarity.render.worldfx.WorldFx;
import dev.clarity.util.ClarityRenderUtils;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.phys.Vec3;

public class ProjectileTrails extends ModuleBase {
    public static ProjectileTrails INSTANCE;
    private final TrailFx fx = new TrailFx();
    private final TrailFx.Settings set = new TrailFx.Settings();
    private final WorldRenderEvent.Listener renderListener = this::onWorldRender;
    private final double[] cam = new double[3];
    private long lastFrame = 0L;
    private float uTime;
    private float uGlow;
    private final Consumer<Shader> uniforms =
            shader -> {
                shader.setUniform1f("uTime", this.uTime);
                shader.setUniform1i("uStyle", 0);
                shader.setUniform1f("uGlow", this.uGlow);
            };
    private static final long START = System.nanoTime();
    private static final TrailFx.Sink SINK = WorldFx::vertex;

    public ProjectileTrails() {
        super("Projectile Trails", "Visual");
        INSTANCE = this;
        this.set.style = 0;
        this.set.height = 0.0;
        this.set.opacity = 0.95;
        this.set.speed = 1.0;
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
    }

    @Override
    public void onTick() {
        this.readSettings();
    }

    private void readSettings() {
        int i =
                "Custom".equals(this.getSetting("Color Mode", "Theme"))
                        ? ThemeColors.resolveRgb(
                                this.getSetting("Color", "#B57CFF"), 11894015, false)
                        : ThemeColors.getAccentRgb();
        this.set.c1[0] = (i >> 16 & 0xFF) / 255.0F;
        this.set.c1[1] = (i >> 8 & 0xFF) / 255.0F;
        this.set.c1[2] = (i & 0xFF) / 255.0F;

        for (int j = 0; j < 3; j++) {
            this.set.c2[j] = Math.min(1.0F, this.set.c1[j] * 0.6F + 0.4F);
        }

        this.set.length =
                clamp(((Number) this.getSetting("Length", 0.8F)).floatValue(), 0.2F, 3.0F);
        this.set.width =
                clamp(((Number) this.getSetting("Width", 0.12F)).floatValue(), 0.04F, 0.4F);
        this.set.glow = clamp(((Number) this.getSetting("Glow", 1.0F)).floatValue(), 0.0F, 2.0F);
    }

    private boolean include(Entity entity, Minecraft minecraft) {
        if (entity instanceof Projectile projectile && !entity.isRemoved()) {
            boolean bl =
                    entity instanceof ThrownEnderpearl
                            ? (Boolean) this.getSetting("Ender Pearls", true)
                            : (entity instanceof ThrownTrident
                                    ? (Boolean) this.getSetting("Tridents", true)
                                    : entity instanceof AbstractArrow
                                            && (Boolean) this.getSetting("Arrows", true));
            return !bl
                    ? false
                    : !"Mine".equals(this.getSetting("Projectiles", "Everyone"))
                            || projectile.getOwner() == minecraft.player;
        } else {
            return false;
        }
    }

    private void onWorldRender(PoseStack poseStack, float f) {
        if (this.isEnabled()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.level == null) {
                this.fx.clear();
            } else {
                long l = System.nanoTime();
                double d =
                        this.lastFrame == 0L
                                ? 0.016666666666666666
                                : Math.min(0.1, (l - this.lastFrame) / 1.0E9);
                this.lastFrame = l;
                double e = (l - START) / 1.0E9;
                Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                this.cam[0] = vec3.x;
                this.cam[1] = vec3.y;
                this.cam[2] = vec3.z;

                for (Entity entity : minecraft.level.entitiesForRendering()) {
                    if (this.include(entity, minecraft)) {
                        double g = entity.xo + (entity.getX() - entity.xo) * f;
                        double h =
                                entity.yo
                                        + (entity.getY() - entity.yo) * f
                                        + entity.getBbHeight() * 0.5;
                        double i = entity.zo + (entity.getZ() - entity.zo) * f;
                        TrailFx.Emitter emitter = this.fx.emitter(entity.getId(), e);
                        if (emitter != null) {
                            double j = g - this.cam[0];
                            double k = h - this.cam[1];
                            double m = i - this.cam[2];
                            this.fx.update(
                                    emitter,
                                    this.set,
                                    e,
                                    d,
                                    g,
                                    h,
                                    i,
                                    0.0,
                                    false,
                                    Math.sqrt(j * j + k * k + m * m));
                        }
                    }
                }

                this.fx.sweep(e, this.set);
                if (!this.fx.isEmpty()) {
                    this.uTime = (float) (e % 3600.0);
                    this.uGlow = (float) this.set.glow;
                    WorldFx.begin();
                    this.fx.buildRibbons(SINK, this.set, e, this.cam);
                    if (!WorldFx.isEmpty()) {
                        WorldFx.flush("trail", false, this.uniforms);
                    }
                }
            }
        }
    }

    private static float clamp(float f, float g, float h) {
        return Math.max(g, Math.min(h, f));
    }
}
