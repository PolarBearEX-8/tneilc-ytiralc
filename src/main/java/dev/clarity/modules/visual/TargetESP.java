package dev.clarity.modules.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import java.util.List;
import dev.clarity.WorldRenderEvent;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.modules.visual.cosmetics.Attach;
import dev.clarity.modules.visual.cosmetics.Col;
import dev.clarity.render.FxTextures;
import dev.clarity.render.ShaderWarmup;
import dev.clarity.render.worldfx.CosmeticRender;
import dev.clarity.render.worldfx.VolFx;
import dev.clarity.util.ClarityRenderUtils;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class TargetESP extends ModuleBase {
    public static TargetESP INSTANCE;
    private final WorldRenderEvent.Listener renderListener = this::onWorldRender;
    private boolean listenerRegistered = false;
    private long lastNanos = 0L;
    private double clock = 0.0;
    private int trackedId = Integer.MIN_VALUE;
    private long acquiredNanos = 0L;
    private int flashTargetId = Integer.MIN_VALUE;
    private int lastHurtTime = 0;
    private long flashStartNanos = 0L;
    private double flashAmt = 0.0;
    private int flashRgb = 16711680;
    private final float[] box = new float[6];
    private final float[] params = new float[4];
    private final float[] extra = new float[4];

    public TargetESP() {
        super("Target ESP", "Visual");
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
        this.lastNanos = 0L;
        this.trackedId = Integer.MIN_VALUE;
        this.resetFlash();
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

    private String mode() {
        String string = (String) this.getSetting("Mode", "Ring");

        return switch (string) {
            case "Box", "Image", "Ring", "Helix", "Ghosts", "Gyro", "Pillar" ->
                    string;
            case "Spinning Ring", "Plasma Ring", "Halo", "Comet Ring", "Ground Glow", "Reticle", "Marker" ->
                    "Ring";
            case "Soul Flame", "Spirit Chains", "Reaper", "Vortex", "Event Horizon" ->
                    "Ghosts";
            case "Light Pillar", "Hologram Scan" ->
                    "Pillar";
            case "Ash Helix", "Chevron Lock-on", "Triangle Slice" ->
                    "Helix";
            case "Corner Brackets", "Brackets" ->
                    "Box";
            default -> "Gyro";
        };
    }

    private void onWorldRender(PoseStack poseStack, float f) {
        if (this.isEnabled()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft != null && minecraft.level != null && minecraft.player != null) {
                LivingEntity livingEntity = null;

                try {
                    livingEntity = AimAssist.getCurrentTarget();
                } catch (Throwable throwable) {
                }

                if (livingEntity != null && livingEntity.isAlive()) {
                    this.updateHitFlash(livingEntity);
                    String string = this.mode();
                    if ("Image".equals(string)) {
                        this.drawImage(poseStack, f, livingEntity);
                    } else {
                        int i = VolFx.index(VolFx.TARGETS, string);
                        if (i >= 0) {
                            this.drawEffect(f, livingEntity, i);
                        } else {
                            boolean bl = (Boolean) this.getSetting("Fill", false);
                            boolean bl1 = (Boolean) this.getSetting("Through Walls", true);
                            int j =
                                    this.flash(
                                            ThemeColors.resolveRgb(
                                                    this.getSetting("Color", ""),
                                                    -50373,
                                                    false));
                            int k =
                                    this.flash(
                                            ThemeColors.resolveRgb(
                                                    this.getSetting("Fill Color", ""), -50373, true));
                            float g = (Float) this.getSetting("Outline Opacity", 0.9F);
                            float h = (Float) this.getSetting("Fill Opacity", 0.2F);
                            int l = Math.round(clamp01(g) * 255.0F) << 24 | j & 16777215;
                            int m = Math.round(clamp01(h) * 255.0F) << 24 | k & 16777215;
                            ClarityRenderUtils.ESPEntry eSPEntry =
                                    new ClarityRenderUtils.ESPEntry(
                                            livingEntity.getBoundingBox().inflate(0.12), l);
                            ClarityRenderUtils.drawEspBoxes(
                                    poseStack,
                                    List.of(eSPEntry),
                                    bl,
                                    m,
                                    true,
                                    bl1,
                                    false,
                                    (Float) this.getSetting("Outline Thickness", 2.0F));
                        }
                    }
                } else {
                    this.trackedId = Integer.MIN_VALUE;
                    this.lastNanos = 0L;
                    this.resetFlash();
                }
            }
        }
    }

    private void drawEffect(float f, LivingEntity livingEntity, int i) {
        long l = System.nanoTime();
        double d = this.lastNanos == 0L ? 0.0 : Math.min(0.1, (l - this.lastNanos) / 1.0E9);
        this.lastNanos = l;
        if (livingEntity.getId() != this.trackedId) {
            this.trackedId = livingEntity.getId();
            this.acquiredNanos = l;
        }

        float g = (float) Math.min(1.0, (l - this.acquiredNanos) / 1.0E9 / 0.25);
        if ((Boolean) this.getSetting("Animate", true)) {
            this.clock = this.clock + d * ((Float) this.getSetting("Speed", 1.0F)).floatValue();
            if (this.clock > 3600.0) {
                this.clock -= 3600.0;
            }

            if (this.clock < 0.0) {
                this.clock += 3600.0;
            }
        }

        float h = Math.max(0.1F, (Float) this.getSetting("Scale", 1.0F));
        float j = clamp01((Float) this.getSetting("Opacity", 0.9F)) * g;
        int k;
        int m;
        if ((Boolean) this.getSetting("Natural Colors", true)) {
            k = VolFx.TARGET_COLORS[i][0];
            m = VolFx.TARGET_COLORS[i][1];
        } else {
            k = ThemeColors.resolveRgb(this.getSetting("Color", ""), -50373, false) & 16777215;
            m = ThemeColors.resolveRgb(this.getSetting("Second Color", ""), -24005, true) & 16777215;
        }

        k = this.flash(k) & 16777215;
        double e = livingEntity.xOld + (livingEntity.getX() - livingEntity.xOld) * f;
        double n = livingEntity.yOld + (livingEntity.getY() - livingEntity.yOld) * f;
        double o = livingEntity.zOld + (livingEntity.getZ() - livingEntity.zOld) * f;
        boolean bl = livingEntity instanceof Player;
        float p = bl ? Mth.rotLerp(f, livingEntity.yBodyRotO, livingEntity.yBodyRot) : 0.0F;
        Attach.Frame frame =
                Attach.FEET.frame(Attach.Subject.standing(e, n, o, p, livingEntity.getBbHeight()));
        float q = livingEntity.getBbWidth() / h;
        float r = livingEntity.getBbHeight() / h;
        this.params[0] = r;
        this.params[1] = q;
        this.params[2] = bl ? 1.0F : 0.0F;
        this.params[3] = 0.0F;
        this.extra[0] = (float) this.flashAmt;
        this.extra[1] = g;
        this.extra[2] = 0.0F;
        this.extra[3] = 0.0F;
        CosmeticRender.sdf(
                "voltarget",
                i,
                VolFx.targetBox(i, q, r, this.box),
                frame,
                h,
                CosmeticRender.rgb(k),
                CosmeticRender.rgb(m),
                this.params,
                this.extra,
                j,
                (Boolean) this.getSetting("Through Walls", true),
                (float) this.clock);
    }

    private void drawImage(PoseStack poseStack, float f, LivingEntity livingEntity) {
        Identifier identifier = FxTextures.get("target");
        if (identifier != null) {
            Vec3 vec3 = ClarityRenderUtils.getCameraPos();
            Vec3 vec31 =
                    new Vec3(
                            livingEntity.xOld + (livingEntity.getX() - livingEntity.xOld) * f,
                            livingEntity.yOld
                                    + (livingEntity.getY() - livingEntity.yOld) * f
                                    + livingEntity.getBbHeight() * 0.5,
                            livingEntity.zOld + (livingEntity.getZ() - livingEntity.zOld) * f);
            double d = vec3.distanceTo(vec31);
            if (!(d < 0.5)) {
                double e = Math.min(d - 0.1, livingEntity.getBbWidth() * 0.5 + 0.35);
                Vec3 vec32 = vec3.subtract(vec31).scale(1.0 / d);
                Vec3 vec33 = vec31.add(vec32.scale(e));
                double g = d / Math.max(0.1, d - e);
                double h = livingEntity.getBbHeight() / 3.0;
                double i =
                        h
                                * 0.5
                                * clampD(
                                        ((Float) this.getSetting("Image Size", 1.0F)).floatValue(),
                                        0.2,
                                        4.0)
                                * g;
                double j = ((Float) this.getSetting("Image Spin", 45.0F)).floatValue();
                double k = Math.toRadians(System.nanoTime() / 1.0E9 * j % 360.0);
                int l =
                        this.flash(
                                        ThemeColors.resolveRgb(
                                                this.getSetting("Image Colour", ""), -50373, false))
                                & 16777215;
                int m = Math.round(clamp01((Float) this.getSetting("Image Opacity", 0.9F)) * 255.0F);
                boolean bl =
                        Chams.INSTANCE != null
                                && Chams.INSTANCE.isEnabled()
                                && Chams.isThroughWalls();
                ClarityRenderUtils.TexBatch texBatch =
                        ClarityRenderUtils.beginTextured(poseStack, identifier, bl);
                texBatch.billboard(vec33, i, i, k, m << 24 | l);
                texBatch.end();
            }
        }
    }

    private void resetFlash() {
        this.flashTargetId = Integer.MIN_VALUE;
        this.lastHurtTime = 0;
        this.flashStartNanos = 0L;
        this.flashAmt = 0.0;
    }

    private void updateHitFlash(LivingEntity livingEntity) {
        if (!(Boolean) this.getSetting("Hit Flash", true)) {
            this.resetFlash();
        } else {
            int i = livingEntity.hurtTime;
            if (livingEntity.getId() != this.flashTargetId) {
                this.flashTargetId = livingEntity.getId();
                this.lastHurtTime = i;
                this.flashStartNanos = 0L;
            } else if (i > this.lastHurtTime) {
                this.flashStartNanos = System.nanoTime();
            }

            this.lastHurtTime = i;
            Object object = this.getSetting("Hit Flash Color", "#FFFFFF");
            this.flashRgb = ThemeColors.flashRgb(object, 16777215);
            if (this.flashStartNanos == 0L) {
                this.flashAmt = 0.0;
            } else {
                double d = Math.max(0.05, ((Float) this.getSetting("Hit Flash Duration", 0.35F)).floatValue());
                double e = (System.nanoTime() - this.flashStartNanos) / 1.0E9 / d;
                if (e >= 1.0) {
                    this.flashAmt = 0.0;
                    this.flashStartNanos = 0L;
                } else {
                    this.flashAmt = 1.0 - e * e;
                }
            }
        }
    }

    private int flash(int i) {
        if (this.flashAmt <= 0.0) {
            return i;
        }

        int j = ThemeColors.contrastFlash(this.flashRgb, i & 16777215);
        int k = Col.mix(0xFF000000 | i & 16777215, 0xFF000000 | j, this.flashAmt);
        return k & 16777215 | i & 0xFF000000;
    }

    private static double clampD(double d, double e, double f) {
        return d < e ? e : (d > f ? f : d);
    }

    private static float clamp01(float f) {
        return f < 0.0F ? 0.0F : (f > 1.0F ? 1.0F : f);
    }

    @Override
    public void warmup(ShaderWarmup.Plan plan) {
        String string = this.mode();
        if ("Image".equals(string)) {
            plan.texture("target");
        } else {
            int i = VolFx.index(VolFx.TARGETS, string);
            if (i >= 0) {
                plan.sdf("voltarget", i, (Boolean) this.getSetting("Through Walls", true));
            }
        }
    }
}
