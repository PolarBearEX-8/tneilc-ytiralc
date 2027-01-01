package dev.clarity.modules.visual;

import dev.clarity.render.Shader;
import java.util.ArrayList;
import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import java.util.List;
import dev.clarity.WorldRenderEvent;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.visual.cosmetics.Attach;
import dev.clarity.render.ShaderWarmup;
import dev.clarity.render.worldfx.CosmeticRender;
import dev.clarity.render.worldfx.SkyFx;
import dev.clarity.render.worldfx.VolFx;
import dev.clarity.render.worldfx.WorldFx;
import dev.clarity.util.ClarityRenderUtils;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class JumpEffect extends ModuleBase {
    public static JumpEffect INSTANCE;
    public static final String[] CIRCLES =
            new String[] {
                "Ripple", "Shockwave", "Rune", "Bloom", "Corona", "Vortex", "Spectrum"
            };
    private final List<JumpEffect.Circle> circles = new ArrayList<>();
    private final List<JumpEffect.Circle> bursts = new ArrayList<>();
    private final float[] box = new float[6];
    private final float[] params = new float[4];
    private final float[] extra = new float[4];
    private final WorldRenderEvent.Listener renderListener = this::onWorldRender;
    private boolean listenerRegistered = false;
    private boolean wasOnGround = true;
    private int airTicks = 0;
    private int circleCount = 0;

    public JumpEffect() {
        super("Jump Effect", "Visual");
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
        this.wasOnGround = true;
        this.circles.clear();
        this.bursts.clear();
        SkyFx.clearJumps();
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

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null && minecraft.player != null && minecraft.level != null) {
            LocalPlayer localPlayer = minecraft.player;
            boolean bl = localPlayer.onGround();
            String string = (String) this.getSetting("Trigger", "Jump");
            boolean bl1 = !bl && this.wasOnGround && localPlayer.getDeltaMovement().y > 0.0;
            boolean bl2 = bl && !this.wasOnGround && this.airTicks > 3;
            this.airTicks = bl ? 0 : this.airTicks + 1;
            this.wasOnGround = bl;
            boolean bl3 = bl1 && !"Land".equals(string) || bl2 && !"Jump".equals(string);
            if (bl3) {
                if (!(Boolean) this.getSetting("Only Sprinting", false)
                        || localPlayer.isSprinting()
                        || bl2) {
                    int i = SkyFx.jumpStyle((String) this.getSetting("Particle", "Rings"));
                    if (i >= 0) {
                        SkyFx.jump(
                                i,
                                localPlayer,
                                Math.max(0.1F, (Float) this.getSetting("Circle Size", 1.6F)) / 1.6F);
                    } else if (VolFx.index(
                                    VolFx.JUMPS, (String) this.getSetting("Particle", "Rings"))
                            >= 0) {
                        float f = this.circleCount++ * 0.6180339F % 1.0F;
                        this.bursts.add(
                                new JumpEffect.Circle(
                                        new Vec3(
                                                localPlayer.getX(),
                                                localPlayer.getY(),
                                                localPlayer.getZ()),
                                        System.nanoTime(),
                                        f));
                        if (this.bursts.size() > 8) {
                            this.bursts.remove(0);
                        }
                    } else if (this.circleStyle() >= 0) {
                        float g = this.circleCount++ * 0.6180339F % 1.0F;
                        this.circles.add(
                                new JumpEffect.Circle(
                                        new Vec3(
                                                localPlayer.getX(),
                                                localPlayer.getY(),
                                                localPlayer.getZ()),
                                        System.nanoTime(),
                                        g));
                        if (this.circles.size() > 32) {
                            this.circles.remove(0);
                        }
                    } else {
                        this.spawnRing(minecraft, localPlayer);
                    }
                }
            }
        }
    }

    private int circleStyle() {
        String string = (String) this.getSetting("Particle", "Ripple");
        if ("Jump Circle".equals(string)) {
            return 0;
        }

        for (int i = 0; i < CIRCLES.length; i++) {
            if (CIRCLES[i].equals(string)) {
                return i;
            }
        }

        return -1;
    }

    private void onWorldRender(PoseStack poseStack, float x) {
        if (this.isEnabled()) {
            if (!this.bursts.isEmpty()) {
                this.renderBursts();
            }

            if (!this.circles.isEmpty()) {
                double d = Math.max(0.05, ((Float) this.getSetting("Circle Duration", 0.9F)).floatValue());
                float f = Math.max(0.1F, (Float) this.getSetting("Circle Size", 1.6F));
                int i =
                        ThemeColors.resolveRgb(this.getSetting("Circle Colour", "#6FC3FF"), 7324671, false)
                                & 16777215;
                int j =
                        ThemeColors.resolveRgb(this.getSetting("Circle Colour 2", "#C77DFF"), 13073919, true)
                                & 16777215;
                boolean bl = (Boolean) this.getSetting("Circle Through Walls", false);
                int k = Math.max(0, this.circleStyle());
                long l = System.nanoTime();
                this.circles.removeIf(circle1 -> (l - circle1.time()) / 1.0E9 > d);
                if (!this.circles.isEmpty()) {
                    Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                    float g = (i >> 16 & 0xFF) / 255.0F;
                    float h = (i >> 8 & 0xFF) / 255.0F;
                    float m = (i & 0xFF) / 255.0F;
                    WorldFx.begin();

                    for (JumpEffect.Circle circle :
                            (Iterable<JumpEffect.Circle>) this.circles) {
                        float n = (float) Math.min(1.0, (l - circle.time()) / 1.0E9 / d);
                        float o = (float) (circle.origin().x - vec3.x);
                        float p = (float) (circle.origin().y + 0.02 - vec3.y);
                        float q = (float) (circle.origin().z - vec3.z);
                        float r = 1.25F;
                        float s = f * 1.25F;
                        WorldFx.vertex(
                                o - s, p, q - s, -1.25F, -1.25F, g, h, m, 1.0F, n, circle.seed());
                        WorldFx.vertex(
                                o + s, p, q - s, 1.25F, -1.25F, g, h, m, 1.0F, n, circle.seed());
                        WorldFx.vertex(
                                o + s, p, q + s, 1.25F, 1.25F, g, h, m, 1.0F, n, circle.seed());
                        WorldFx.vertex(
                                o - s, p, q - s, -1.25F, -1.25F, g, h, m, 1.0F, n, circle.seed());
                        WorldFx.vertex(
                                o + s, p, q + s, 1.25F, 1.25F, g, h, m, 1.0F, n, circle.seed());
                        WorldFx.vertex(
                                o - s, p, q + s, -1.25F, 1.25F, g, h, m, 1.0F, n, circle.seed());
                    }

                    float t = (float) (l / 1.0E9 % 3600.0);
                    float u = (j >> 16 & 0xFF) / 255.0F;
                    float v = (j >> 8 & 0xFF) / 255.0F;
                    float w = (j & 0xFF) / 255.0F;
                    WorldFx.flush(
                            "jumpring",
                            bl,
                            shader -> {
                                shader.setUniform1f("uTime", t);
                                shader.setUniform1i("uStyle", k);
                                shader.setUniform3f("uColor2", u, v, w);
                            });
                }
            }
        }
    }

    private void renderBursts() {
        int i = VolFx.index(VolFx.JUMPS, (String) this.getSetting("Particle", "Rings"));
        if (i < 0) {
            this.bursts.clear();
        } else {
            double d = Math.max(0.05, ((Float) this.getSetting("Circle Duration", 0.9F)).floatValue());
            float f = Math.max(0.1F, (Float) this.getSetting("Circle Size", 1.6F));
            boolean bl = (Boolean) this.getSetting("Circle Through Walls", false);
            int j;
            int k;
            if ((Boolean) this.getSetting("Natural Colors", true)) {
                j = VolFx.JUMP_COLORS[i][0];
                k = VolFx.JUMP_COLORS[i][1];
            } else {
                j =
                        ThemeColors.resolveRgb(this.getSetting("Circle Colour", "#6FC3FF"), 7324671, false)
                                & 16777215;
                k =
                        ThemeColors.resolveRgb(this.getSetting("Circle Colour 2", "#C77DFF"), 13073919, true)
                                & 16777215;
            }

            long l = System.nanoTime();
            this.bursts.removeIf(circle1 -> (l - circle1.time()) / 1.0E9 > d);

            for (JumpEffect.Circle circle : (Iterable<JumpEffect.Circle>) this.bursts) {
                float g = (float) ((l - circle.time()) / 1.0E9);
                this.params[0] = f;
                this.params[1] = 0.0F;
                this.params[2] = 0.0F;
                this.params[3] = 0.0F;
                this.extra[0] = (float) Math.min(1.0, g / d);
                this.extra[1] = circle.seed();
                this.extra[2] = 0.0F;
                this.extra[3] = 0.0F;
                Attach.Frame frame =
                        new Attach.Frame(
                                circle.origin().x,
                                circle.origin().y,
                                circle.origin().z,
                                1.0,
                                0.0,
                                0.0,
                                0.0,
                                1.0,
                                0.0,
                                0.0,
                                0.0,
                                1.0);
                CosmeticRender.sdf(
                        "voljump",
                        i,
                        VolFx.jumpBox(i, f, this.box),
                        frame,
                        1.0F,
                        CosmeticRender.rgb(j),
                        CosmeticRender.rgb(k),
                        this.params,
                        this.extra,
                        1.0F,
                        bl,
                        g);
            }
        }
    }

    private void spawnRing(Minecraft minecraft, Player player) {
        ParticleOptions particleOptions = this.resolveParticle();
        if (particleOptions != null) {
            float f = (Float) this.getSetting("Radius", 0.6F);
            int i = (Integer) this.getSetting("Points", 16);
            double d = player.getX();
            double e = player.getY() + 0.05;
            double g = player.getZ();

            for (int j = 0; j < i; j++) {
                double h = (Math.PI * 2) / i * j;
                double k = Math.cos(h) * f;
                double l = Math.sin(h) * f;
                minecraft.level.addParticle(particleOptions, d + k, e, g + l, 0.0, 0.02, 0.0);
            }
        }
    }

    private ParticleOptions resolveParticle() {
        String string = (String) this.getSetting("Particle", "Cloud");

        return switch (string) {
            case "End Rod" ->
                    ParticleTypes.END_ROD;
            case "Crit" ->
                    ParticleTypes.CRIT;
            case "Flame" ->
                    ParticleTypes.FLAME;
            case "Soul Flame" ->
                    ParticleTypes.SOUL_FIRE_FLAME;
            case "Happy Villager" ->
                    ParticleTypes.HAPPY_VILLAGER;
            default -> ParticleTypes.CLOUD;
        };
    }

    @Override
    public void warmup(ShaderWarmup.Plan plan) {
        int i = SkyFx.jumpStyle((String) this.getSetting("Particle", "Rings"));
        if (i >= 0) {
            plan.program("skylink", "scene");
            if (i == 2) {
                plan.program("worldfx", "skyrise");
            }
        } else {
            int j = VolFx.index(VolFx.JUMPS, (String) this.getSetting("Particle", "Rings"));
            boolean bl = (Boolean) this.getSetting("Circle Through Walls", false);
            if (j >= 0) {
                plan.sdf("voljump", j, bl);
            } else if (this.circleStyle() >= 0) {
                plan.flush("jumpring", bl, false);
            }
        }
    }

    private record Circle(Vec3 origin, long time, float seed) {}
}
