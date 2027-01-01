package dev.clarity.modules.visual;

import dev.clarity.render.Shader;
import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import dev.clarity.WorldRenderEvent;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.visual.cosmetics.Attach;
import dev.clarity.render.PoseCapture;
import dev.clarity.render.ShaderWarmup;
import dev.clarity.render.worldfx.ChinaHatFx;
import dev.clarity.render.worldfx.GoreFx;
import dev.clarity.render.worldfx.WorldFx;
import dev.clarity.render.worldshader.WorldShaderRenderer;
import dev.clarity.util.ClarityRenderUtils;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class ChinaHat extends ModuleBase {
    public static ChinaHat INSTANCE;
    private final WorldRenderEvent.Listener listener = this::onWorldRender;
    private final long start = System.nanoTime();

    public ChinaHat() {
        super("China Hat", "Visual");
        INSTANCE = this;
        WorldRenderEvent.register(this.listener);
    }

    private void onWorldRender(PoseStack poseStack, float f) {
        if (this.isEnabled()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft != null && minecraft.level != null && minecraft.player != null) {
                boolean bl = (Boolean) this.getSetting("Others Too", false);
                boolean bl1 =
                        minecraft.options.getCameraType().isFirstPerson() && !Freecam.isActive();

                for (Player player : minecraft.level.players()) {
                    boolean bl2 = player == minecraft.player;
                    if ((bl2 || bl)
                            && (!bl2 || !GoreFx.hidesLocalPlayer())
                            && (!bl2 || !bl1 || (Boolean) this.getSetting("Show In First Person", false))
                            && !player.isInvisible()
                            && !player.isSpectator()) {
                        this.draw(minecraft, player, f, bl2);
                    }
                }
            }
        }
    }

    private void draw(Minecraft minecraft, Player player, float f, boolean bl2) {
        double d = Mth.lerp(f, player.xOld, player.getX());
        double e = Mth.lerp(f, player.yOld, player.getY());
        double g = Mth.lerp(f, player.zOld, player.getZ());
        float h = Mth.rotLerp(f, player.yBodyRotO, player.yBodyRot);
        float i = Mth.rotLerp(f, player.yHeadRotO, player.yHeadRot);
        float j = Mth.lerp(f, player.xRotO, player.getXRot());
        Pose pose = player.getPose();
        Attach.Subject subject =
                new Attach.Subject(
                        d,
                        e,
                        g,
                        h,
                        i,
                        j,
                        player.getBbHeight(),
                        pose == Pose.CROUCHING,
                        pose == Pose.SWIMMING,
                        pose == Pose.FALL_FLYING,
                        this.getSetting("Tilt With Head", false) ? 1.0 : 0.0);
        boolean bl = !player.getItemBySlot(EquipmentSlot.HEAD).isEmpty();
        Attach.Frame frame =
                PoseCapture.frame(player, Attach.HEAD, subject)
                        .shifted(
                                0.0,
                                0.234
                                        + ((Float) this.getSetting("Y Offset", 0.0F)).floatValue()
                                        + (bl ? 0.07 : 0.0),
                                0.0);
        Vec3 vec3 = ClarityRenderUtils.getCameraPos();
        float[] k =
                new float[] {
                    (float) (frame.ox - vec3.x),
                    (float) (frame.oy - vec3.y),
                    (float) (frame.oz - vec3.z)
                };
        float[] l = new float[] {(float) frame.rx, (float) frame.ry, (float) frame.rz};
        float[] m = new float[] {(float) frame.ux, (float) frame.uy, (float) frame.uz};
        float[] n = new float[] {(float) frame.fx, (float) frame.fy, (float) frame.fz};
        float o =
                clamp((Float) this.getSetting("Radius", 0.65F), 0.3F, 1.2F)
                        * (bl ? 1.06F : 1.0F)
                        * PoseCapture.headScale(player);
        float p = clamp((Float) this.getSetting("Height", 0.3F), 0.08F, 0.8F);
        boolean bl1 = (Boolean) this.getSetting("Brim Line", true);
        float q = (float) ((System.nanoTime() - this.start) / 1.0E9 % 3600.0);
        int r = ChinaHatFx.variant((String) this.getSetting("Style", "Gradient"));
        int s;
        int t;
        if ("Custom".equals(this.getSetting("Color Mode", "Theme"))) {
            s =
                    ThemeColors.resolveRgb(this.getSetting("Color", "#7AA2F7"), 8037111, false)
                            & 16777215;
            t =
                    ThemeColors.resolveRgb(this.getSetting("Second Color", "#C77DFF"), 13073919, true)
                            & 16777215;
        } else {
            s = ThemeColors.getAccentRgb();
            t = ThemeColors.getAccent2Rgb();
        }

        float[] u = rgb(s);
        float[] v = rgb(t);
        float w = clamp((Float) this.getSetting("Opacity", 0.85F), 0.1F, 1.0F);
        float x = (Float) this.getSetting("Spin Speed", 0.15F);
        float y = o * 0.09F;
        float[] z = new float[] {k[0] + m[0] * p, k[1] + m[1] * p, k[2] + m[2] * p};
        float[] ba = sun();
        WorldFx.begin();
        ChinaHatFx.build(WorldFx::vertex, k, l, m, n, o, p, bl1, q);
        String string = String.valueOf(r);
        WorldFx.flush(
                "chinahat#" + string,
                (Boolean) this.getSetting("Through Walls", false),
                false,
                shader -> {
                    shader.setUniform1f("uTime", q);
                    shader.setUniform3f("uC1", u[0], u[1], u[2]);
                    shader.setUniform3f("uC2", v[0], v[1], v[2]);
                    shader.setUniform1f("uOpacity", w);
                    shader.setUniform3f("uSun", ba[0], ba[1], ba[2]);
                    shader.setUniform3f("uApex", z[0], z[1], z[2]);
                    shader.setUniform3f("uUp", m[0], m[1], m[2]);
                    shader.setUniform1f("uH", p + y);
                    shader.setUniform1f("uR", o);
                    shader.setUniform1f("uSpin", x);
                });
    }

    private static float[] sun() {
        double d = WorldShaderRenderer.sunAngle;
        float f = (float) (-Math.sin(d));
        float g = (float) Math.cos(d);
        if (g < -0.06F) {
            f = -f;
            g = -g;
        }

        float h = f * 0.9F;
        float i = Math.max(0.3F, g);
        float j = 0.35F;
        float k = (float) Math.sqrt(h * h + i * i + j * j);
        return new float[] {h / k, i / k, j / k};
    }

    private static float[] rgb(int i) {
        return new float[] {
            (i >> 16 & 0xFF) / 255.0F, (i >> 8 & 0xFF) / 255.0F, (i & 0xFF) / 255.0F
        };
    }

    private static float clamp(float f, float g, float h) {
        return f < g ? g : (f > h ? h : f);
    }

    @Override
    public void warmup(ShaderWarmup.Plan plan) {
        String string =
                String.valueOf(
                        ChinaHatFx.variant((String) this.getSetting("Style", "Gradient")));
        plan.flush("chinahat#" + string, (Boolean) this.getSetting("Through Walls", false), false);
    }
}
