package dev.clarity.modules.visual;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import dev.clarity.WorldRenderEvent;
import dev.clarity.compat.Nums;
import dev.clarity.modules.ModuleBase;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.render.StreamProofOverlay;
import dev.clarity.render.esp.SkeletonGlowRenderer;
import dev.clarity.util.ClarityRenderUtils;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;

public class SkeletonESP extends ModuleBase {
    public static SkeletonESP INSTANCE;
    private final WorldRenderEvent.Listener renderListener = this::onWorldRender;
    private boolean listenerRegistered = false;
    private double[] segs = new double[1536];
    private int[] cols = new int[256];
    private int[] hidCols = new int[256];
    private int count = 0;
    private static final int CIRCLE_SEGMENTS = 14;
    private static final double PX = 0.05859375;

    public SkeletonESP() {
        super("Skeleton ESP", "Visual");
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
                LocalPlayer localPlayer = minecraft.player;
                boolean bl =
                        minecraft.options.getCameraType().isFirstPerson() && !Freecam.isActive();
                float g = getMaxDistance();
                boolean bl1 = isDistanceFade();
                float h = g > 0.5F ? g : 48.0F;
                boolean bl2 = isVisibilityColors();
                Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                double d = System.nanoTime() / 1.0E9;
                this.count = 0;

                for (Player player : minecraft.level.players()) {
                    if ((player != localPlayer || !isHideSelf() && !bl)
                            && player.isAlive()
                            && !player.isSpectator()
                            && (!isHideInvisible() || !player.isInvisible())
                            && (player == localPlayer
                                    || !isHideTeammates()
                                    || !isTeammate(player, localPlayer))) {
                        Vec3 vec31 = isSmooth() ? player.getPosition(f) : player.position();
                        double e = vec3.distanceTo(vec31);
                        if (!(g > 0.5F) || !(e > g)) {
                            float j = 1.0F;
                            if (bl1) {
                                j = clamp01((float) (1.0 - e / h));
                            }

                            if (!(j <= 0.01F)) {
                                int k = colorFor(player, d, vec31);
                                int l = bl2 ? getHiddenColor() & 16777215 : k;
                                int m = Math.round(255.0F * j * getOpacity());
                                int n = this.count;
                                this.buildSkeleton(player, f, vec31, vec3);
                                int o = m << 24 | k & 16777215;
                                int p = m << 24 | l;

                                for (int q = n; q < this.count; q++) {
                                    this.cols[q] = o;
                                    this.hidCols[q] = p;
                                }
                            }
                        }
                    }
                }

                if (this.count != 0) {
                    boolean bl3 = isThroughWalls();
                    float r = getLineWidth();
                    RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
                    boolean bl4 =
                            isStreamProof()
                                    && renderTarget != null
                                    && StreamProofOverlay.bindWorldLayer(renderTarget);
                    if (isGlow()) {
                        int i =
                                "Custom".equals(getGlowColorMode())
                                        ? getGlowColor() & 16777215
                                        : -1;
                        SkeletonGlowRenderer.render(
                                poseStack,
                                this.segs,
                                this.cols,
                                this.count,
                                bl3,
                                r,
                                getGlowRadius(),
                                getGlowIntensity(),
                                i);
                    }

                    if (bl3 && bl2) {
                        ClarityRenderUtils.drawLineList(
                                poseStack, this.segs, this.hidCols, this.count, r, true);
                        ClarityRenderUtils.drawLineList(
                                poseStack, this.segs, this.cols, this.count, r, false);
                    } else {
                        ClarityRenderUtils.drawLineList(
                                poseStack, this.segs, this.cols, this.count, r, bl3);
                    }

                    if (bl4 && renderTarget != null) {
                        RawFramebufferUtil.bindDirect(renderTarget);
                    }
                }
            }
        }
    }

    private void buildSkeleton(Player player, float f, Vec3 vec3, Vec3 vec31) {
        float g = Mth.rotLerp(f, player.yBodyRotO, player.yBodyRot);
        float h = Mth.rotLerp(f, player.yHeadRotO, player.yHeadRot);
        float i = Mth.lerp(f, player.xRotO, player.getXRot());
        double d = player.walkAnimation.position(f);
        double e = Math.min(1.0, player.walkAnimation.speed(f));
        double j = d * 0.6662;
        double k = Math.cos(j) * e;
        double l = Math.cos(j) * 1.4 * e;
        boolean bl = player.getPose() == Pose.CROUCHING;
        boolean bl1 = player.isFallFlying() || player.isVisuallySwimming();
        boolean bl2 = player.getMainArm() == HumanoidArm.LEFT;
        float m = player.getSwingAnimation(f);
        double n = m > 0.0F ? Math.sin(Math.sqrt(m) * Math.PI) * 1.3 : 0.0;
        double o = Math.toRadians(g);
        double p = -Math.sin(o);
        double q = Math.cos(o);
        double r = -q;
        double s = p;
        double t = 0.05859375 * player.getScale();
        double u = bl ? -0.5 : 0.0;
        double v = bl ? 10.0 : 12.0;
        double[] w = new double[] {0.0, v, bl ? -1.0 : 0.0};
        double[] x = rotAbout(new double[] {0.0, v + 12.0, w[2]}, w, u);
        double[] y = rotAbout(new double[] {5.0, v + 11.0, w[2]}, w, u);
        double[] z = rotAbout(new double[] {-5.0, v + 11.0, w[2]}, w, u);
        double ba = Math.toRadians(Nums.clamp(Mth.wrapDegrees(h - g), -85.0F, 85.0F));
        double bb = Math.toRadians(Nums.clamp(i, -89.0F, 89.0F));
        double[] bc = offset(x, yawVec(pitchVec(new double[] {0.0, 4.2, 0.0}, -bb), ba));
        double[] bd = offset(x, yawVec(pitchVec(new double[] {0.0, 8.0, 0.0}, -bb), ba));
        double be = k + (bl ? 0.4 : 0.0) + (bl2 ? 0.0 : n);
        double bf = -k + (bl ? 0.4 : 0.0) + (bl2 ? n : 0.0);
        double[] bg = offset(y, pitchVec(new double[] {0.0, -5.5, 0.0}, be));
        double[] bh = offset(y, pitchVec(new double[] {0.0, -11.0, 0.0}, be));
        double[] bi = offset(z, pitchVec(new double[] {0.0, -5.5, 0.0}, bf));
        double[] bj = offset(z, pitchVec(new double[] {0.0, -11.0, 0.0}, bf));
        double[] bk = new double[] {2.0, v, w[2]};
        double[] bm = new double[] {-2.0, v, w[2]};
        double bn = bl ? 3.0 : 0.0;
        double bo = bl ? -v * 0.5 : -6.0;
        double[] bp = offset(bk, pitchVec(new double[] {0.0, bo, bn}, -l));
        double[] bq = offset(bk, pitchVec(new double[] {0.0, -v, 0.0}, -l));
        double[] br = offset(bm, pitchVec(new double[] {0.0, bo, bn}, l));
        double[] bs = offset(bm, pitchVec(new double[] {0.0, -v, 0.0}, l));
        double[][] bt = new double[][] {w, x, y, z, bc, bd, bg, bh, bi, bj, bk, bm, bp, bq, br, bs};
        if (bl1) {
            double bu = -Math.toRadians(90.0 + i);
            double[] bv = new double[] {0.0, 4.0, 0.0};

            for (double[] bw : bt) {
                double[] bx = rotAbout(bw, bv, bu);
                bw[0] = bx[0];
                bw[1] = bx[1];
                bw[2] = bx[2];
            }
        }

        this.bone(x, w, vec3, r, s, p, q, t);
        this.bone(z, y, vec3, r, s, p, q, t);
        this.bone(y, bg, vec3, r, s, p, q, t);
        this.bone(bg, bh, vec3, r, s, p, q, t);
        this.bone(z, bi, vec3, r, s, p, q, t);
        this.bone(bi, bj, vec3, r, s, p, q, t);
        this.bone(bm, bk, vec3, r, s, p, q, t);
        this.bone(bk, bp, vec3, r, s, p, q, t);
        this.bone(bp, bq, vec3, r, s, p, q, t);
        this.bone(bm, br, vec3, r, s, p, q, t);
        this.bone(br, bs, vec3, r, s, p, q, t);
        if (isHeadCircle()) {
            double[] by = offsetToward(x, bc, 3.4);
            this.bone(x, by, vec3, r, s, p, q, t);
            this.headCircle(this.toWorld(bc, vec3, r, s, p, q, t), 3.4 * t, vec31);
        } else {
            this.bone(x, bd, vec3, r, s, p, q, t);
        }
    }

    private void headCircle(double[] d, double e, Vec3 vec3) {
        double f = d[0] - vec3.x;
        double g = d[1] - vec3.y;
        double h = d[2] - vec3.z;
        double i = Math.sqrt(f * f + g * g + h * h);
        if (!(i < 1.0E-4)) {
            f /= i;
            g /= i;
            h /= i;
            double j = -g * f;
            double k = 1.0 - g * g;
            double l = -g * h;
            double m = Math.sqrt(j * j + k * k + l * l);
            if (m < 1.0E-4) {
                j = 1.0;
                k = 0.0;
                l = 0.0;
                m = 1.0;
            }

            j /= m;
            k /= m;
            l /= m;
            double n = g * l - h * k;
            double o = h * j - f * l;
            double p = f * k - g * j;
            double q = 0.0;
            double r = 0.0;
            double s = 0.0;

            for (int t = 0; t <= 14; t++) {
                double u = (Math.PI * 2) * t / 14.0;
                double v = Math.cos(u) * e;
                double w = Math.sin(u) * e;
                double x = d[0] + j * v + n * w;
                double y = d[1] + k * v + o * w;
                double z = d[2] + l * v + p * w;
                if (t > 0) {
                    this.push(q, r, s, x, y, z);
                }

                q = x;
                r = y;
                s = z;
            }
        }
    }

    private void bone(
            double[] d, double[] e, Vec3 vec3, double f, double g, double h, double i, double j) {
        double[] k = this.toWorld(d, vec3, f, g, h, i, j);
        double l = k[0];
        double m = k[1];
        double n = k[2];
        double[] o = this.toWorld(e, vec3, f, g, h, i, j);
        if (!(Math.abs(l - o[0]) + Math.abs(m - o[1]) + Math.abs(n - o[2]) < 1.0E-6)) {
            this.push(l, m, n, o[0], o[1], o[2]);
        }
    }

    private double[] toWorld(
            double[] d, Vec3 vec3, double e, double f, double g, double h, double i) {
        return new double[] {
            vec3.x + (d[0] * e + d[2] * g) * i,
            vec3.y + d[1] * i,
            vec3.z + (d[0] * f + d[2] * h) * i
        };
    }

    private void push(double d, double e, double f, double g, double h, double i) {
        if (this.count >= this.cols.length) {
            int j = this.cols.length * 2;
            this.segs = Arrays.copyOf(this.segs, j * 6);
            this.cols = Arrays.copyOf(this.cols, j);
            this.hidCols = Arrays.copyOf(this.hidCols, j);
        }

        int k = this.count * 6;
        this.segs[k] = d;
        this.segs[k + 1] = e;
        this.segs[k + 2] = f;
        this.segs[k + 3] = g;
        this.segs[k + 4] = h;
        this.segs[k + 5] = i;
        this.count++;
    }

    private static double[] pitchVec(double[] d, double e) {
        double f = Math.cos(e);
        double g = Math.sin(e);
        return new double[] {d[0], d[1] * f + d[2] * g, -d[1] * g + d[2] * f};
    }

    private static double[] yawVec(double[] d, double e) {
        double f = Math.cos(e);
        double g = Math.sin(e);
        return new double[] {d[0] * f + d[2] * g, d[1], -d[0] * g + d[2] * f};
    }

    private static double[] rotAbout(double[] d, double[] e, double f) {
        double[] g = pitchVec(new double[] {d[0] - e[0], d[1] - e[1], d[2] - e[2]}, f);
        return new double[] {e[0] + g[0], e[1] + g[1], e[2] + g[2]};
    }

    private static double[] offset(double[] d, double[] e) {
        return new double[] {d[0] + e[0], d[1] + e[1], d[2] + e[2]};
    }

    private static double[] offsetToward(double[] d, double[] e, double f) {
        double g = e[0] - d[0];
        double h = e[1] - d[1];
        double i = e[2] - d[2];
        double j = Math.sqrt(g * g + h * h + i * i);
        if (!(j < 1.0E-6) && !(f <= 0.0)) {
            double k = Math.max(0.0, j - f) / j;
            return new double[] {d[0] + g * k, d[1] + h * k, d[2] + i * k};
        } else {
            return new double[] {e[0], e[1], e[2]};
        }
    }

    private static int colorFor(Player player, double d, Vec3 vec3) {
        switch (getColorMode()) {
            case "Health":
                float g =
                        player.getMaxHealth() > 0.0F
                                ? clamp01(player.getHealth() / player.getMaxHealth())
                                : 1.0F;
                int i = Math.round(255.0F * Math.min(1.0F, 2.0F - 2.0F * g));
                int j = Math.round(255.0F * Math.min(1.0F, 2.0F * g));
                return i << 16 | j << 8;
            case "Team":
                int k = player.getTeamColor() & 16777215;
                return k == 16777215 && player.getTeam() == null ? getColor() & 16777215 : k;
            case "Chroma":
                float f = (float) (d * getChromaSpeed() + vec3.x * 0.03 + vec3.z * 0.03);
                return hsv(f);
            default:
                return getColor() & 16777215;
        }
    }

    private static int hsv(float f) {
        float g = (f - (float) Math.floor(f)) * 6.0F;
        int i = (int) g;
        float h = g - i;
        float j = 1.0F - h;
        float k = h;
        float l;
        float m;
        float n;
        switch (i % 6) {
            case 0:
                l = 1.0F;
                m = k;
                n = 0.0F;
                break;
            case 1:
                l = j;
                m = 1.0F;
                n = 0.0F;
                break;
            case 2:
                l = 0.0F;
                m = 1.0F;
                n = k;
                break;
            case 3:
                l = 0.0F;
                m = j;
                n = 1.0F;
                break;
            case 4:
                l = k;
                m = 0.0F;
                n = 1.0F;
                break;
            default:
                l = 1.0F;
                m = 0.0F;
                n = j;
        }

        return Math.round(l * 255.0F) << 16 | Math.round(m * 255.0F) << 8 | Math.round(n * 255.0F);
    }

    private static boolean isTeammate(Player player, Player player1) {
        PlayerTeam playerTeam = player.getTeam();
        PlayerTeam playerTeam1 = player1.getTeam();
        if (playerTeam != null && playerTeam1 != null) {
            String string = playerTeam.getName();
            return string != null && string.equals(playerTeam1.getName());
        } else {
            return false;
        }
    }

    private static float clamp01(float f) {
        return f < 0.0F ? 0.0F : (f > 1.0F ? 1.0F : f);
    }

    public static String getColorMode() {
        return (String) INSTANCE.getSetting("Color Mode", "Custom");
    }

    public static int getColor() {
        return ThemeColors.resolveArgb(INSTANCE.getSetting("Color", ""), -1, false);
    }

    public static float getChromaSpeed() {
        return (Float) INSTANCE.getSetting("Chroma Speed", 0.3F);
    }

    public static float getLineWidth() {
        return Math.max(0.5F, (Float) INSTANCE.getSetting("Line Width", 1.5F));
    }

    public static float getOpacity() {
        return clamp01((Float) INSTANCE.getSetting("Opacity", 1.0F));
    }

    public static boolean isHeadCircle() {
        return (Boolean) INSTANCE.getSetting("Head Circle", true);
    }

    public static boolean isThroughWalls() {
        return (Boolean) INSTANCE.getSetting("Through Walls", true);
    }

    public static boolean isVisibilityColors() {
        return (Boolean) INSTANCE.getSetting("Visibility Colors", false);
    }

    public static int getHiddenColor() {
        return ThemeColors.resolveArgb(INSTANCE.getSetting("Hidden Color", ""), -50373, true);
    }

    public static boolean isGlow() {
        return (Boolean) INSTANCE.getSetting("Glow", false);
    }

    public static String getGlowColorMode() {
        return (String) INSTANCE.getSetting("Glow Color Mode", "Match Lines");
    }

    public static int getGlowColor() {
        return ThemeColors.resolveArgb(INSTANCE.getSetting("Glow Color", ""), -16733441, true);
    }

    public static float getGlowRadius() {
        return Math.max(1.0F, Math.min(40.0F, (Float) INSTANCE.getSetting("Glow Radius", 8.0F)));
    }

    public static float getGlowIntensity() {
        return Math.max(0.0F, Math.min(3.0F, (Float) INSTANCE.getSetting("Glow Intensity", 1.2F)));
    }

    public static float getMaxDistance() {
        return (Float) INSTANCE.getSetting("Max Distance", 0.0F);
    }

    public static boolean isDistanceFade() {
        return (Boolean) INSTANCE.getSetting("Distance Fade", false);
    }

    public static boolean isHideInvisible() {
        return (Boolean) INSTANCE.getSetting("Hide Invisible", true);
    }

    public static boolean isHideTeammates() {
        return (Boolean) INSTANCE.getSetting("Hide Teammates", false);
    }

    public static boolean isHideSelf() {
        return (Boolean) INSTANCE.getSetting("Hide Self", true);
    }

    public static boolean isSmooth() {
        return (Boolean) INSTANCE.getSetting("Smooth", true);
    }

    public static boolean isStreamProof() {
        return (Boolean) INSTANCE.getSetting("Stream Proof", false);
    }
}
