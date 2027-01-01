package dev.clarity.modules.visual;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import dev.clarity.WorldRenderEvent;
import dev.clarity.compat.MultiBufferSource;
import dev.clarity.compat.Nums;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.client.Debug;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.modules.visual.outfit.Outfit;
import dev.clarity.modules.visual.outfit.Outfits;
import dev.clarity.modules.visual.playermodel.DokiModel;
import dev.clarity.modules.visual.playermodel.DokiRenderer;
import dev.clarity.modules.visual.playermodel.ImportedModel;
import dev.clarity.modules.visual.playermodel.ImportedModelRenderer;
import dev.clarity.modules.visual.playermodel.Kenny;
import dev.clarity.modules.visual.playermodel.KennyRenderer;
import dev.clarity.render.KennyPipeline;
import dev.clarity.render.PoseCapture;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.render.StreamProofOverlay;
import dev.clarity.render.esp.ShaderEspRenderer;
import dev.clarity.render.gothic.GothicCosmetics;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public class PlayerModel extends ModuleBase {
    public static PlayerModel INSTANCE;
    private final WorldRenderEvent.Listener renderListener = this::onWorldRender;
    private boolean listenerRegistered = false;
    private long lastNanos = 0L;
    private double walkPhase = 0.0;
    private double walkAmp = 0.0;
    private double airFactor = 0.0;
    private final float[] anim = new float[21];
    private final double[][] rig = new double[6][12];
    private final double[] world = new double[12];
    private final double[] view = new double[12];
    private static volatile LivingEntityRenderState modelState;
    private static final double[] HAND_R = new double[12];
    private static final double[] HAND_L = new double[12];
    private static volatile boolean handsValid = false;
    static final float DOKI_SCALE = 1.08F;
    private long tAccum;
    private long tFrames;
    private long tLastFrame;
    private long tFrameAccum;
    private long tLastShow;
    private String lastStatus = "";
    private static final double[] HEAD_F = new double[12];
    private static final double[] BACK_F = new double[12];
    private static final double[] NAPE_F = new double[12];
    private static double px;
    private static double py;
    private static double pz;
    private static double pyaw;
    private static double headHalf;
    private static double backHalf;
    private static int posedFrame = -1;
    private static boolean posedOk;
    private static final float[] E6 = new float[6];
    private static final double VANILLA_HEAD = 0.234;
    private DokiModel dokiNow;
    private ImportedModel customNow;
    private float heightNow;
    private float rollNow;
    private double bobNow;
    private double yawNow;
    private boolean limbsNow;
    private static final Matrix3f CAPE = new Matrix3f();
    private static final Quaternionf CAPE_Q = new Quaternionf();
    private static final float[] M9 = new float[9];
    private static final float[] AT3 = new float[3];
    private static final double[] PLACE = new double[4];
    private static final double[] EW = new double[12];
    private static final double[] EV = new double[12];

    private boolean lit() {
        return (Boolean) this.getSetting("Lighting", true)
                && !(Boolean) this.getSetting("Fullbright", false);
    }

    public static boolean fullbright() {
        return INSTANCE != null && (Boolean) INSTANCE.getSetting("Fullbright", false);
    }

    public PlayerModel() {
        super("Player Model", "Visual");
        INSTANCE = this;
        if (this.isEnabled()) {
            this.registerListener();
        }
    }

    public static void markModelState(LivingEntityRenderState livingEntityRenderState) {
        modelState = livingEntityRenderState;
    }

    public static void forget(LivingEntityRenderState livingEntityRenderState) {
        if (modelState == livingEntityRenderState) {
            modelState = null;
        }
    }

    public static boolean isModelState(LivingEntityRenderState livingEntityRenderState) {
        return livingEntityRenderState != null
                && livingEntityRenderState == modelState
                && isActive();
    }

    public static double[] handPose(boolean bl) {
        if (handsValid && isActive()) {
            return bl ? HAND_R : HAND_L;
        } else {
            return null;
        }
    }

    public static boolean isStreamProof() {
        return INSTANCE != null && (Boolean) INSTANCE.getSetting("Stream Proof", false);
    }

    public static boolean isActive() {
        return INSTANCE != null
                && INSTANCE.isEnabled()
                && !INSTANCE.outfitMode()
                && (!gothic() || GothicCosmetics.modelReady());
    }

    public static boolean gothic() {
        return INSTANCE != null
                && INSTANCE.isEnabled()
                && "Gothic Keeper".equals(INSTANCE.getSetting("Model", "Outfit"));
    }

    private boolean outfitMode() {
        return "Outfit".equals(this.getSetting("Model", "Outfit"));
    }

    public boolean isCustomMode() {
        String string = (String) this.getSetting("Model", "Outfit");
        return "Custom".equals(string) || ImportedModelRenderer.isBuiltin(string);
    }

    public String customModelFile() {
        String string = (String) this.getSetting("Model", "Outfit");
        return ImportedModelRenderer.isBuiltin(string)
                ? ImportedModelRenderer.builtin(string)
                : (String) this.getSetting("Custom Model", "");
    }

    public String dokiModel() {
        return switch ((String) this.getSetting("Model", "Outfit")) {
            case "Natsuki" ->
                    "natsuki";
            case "Yuri" ->
                    "yuri";
            case "Monika" ->
                    "monika";
            case "Sayori" ->
                    "sayori";
            default -> null;
        };
    }

    public boolean customZUp() {
        return "Custom".equals(this.getSetting("Model", "Outfit"))
                && (Boolean) this.getSetting("Z Up", false);
    }

    public static Outfit outfit() {
        PlayerModel playerModel = INSTANCE;
        return playerModel != null && playerModel.isEnabled() && playerModel.outfitMode()
                ? Outfits.get((String) playerModel.getSetting("Outfit", "Tactical"))
                : null;
    }

    public static boolean outfitOverArmour() {
        return INSTANCE != null && (Boolean) INSTANCE.getSetting("Over Armour", false);
    }

    @Override
    public void onEnable() {
        this.registerListener();
    }

    @Override
    public void onDisable() {
        this.unregisterListener();
        handsValid = false;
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
            if (this.outfitMode()) {
                handsValid = false;
            } else if (!gothic()) {
                if (Emotes.playing()) {
                    handsValid = false;
                } else if (!Debug.on("Player Model Timing")) {
                    this.render(poseStack, f);
                } else {
                    long l = System.nanoTime();
                    this.render(poseStack, f);
                    long m = System.nanoTime();
                    this.tAccum += m - l;
                    if (this.tLastFrame != 0L) {
                        this.tFrameAccum = this.tFrameAccum + (m - this.tLastFrame);
                    }

                    this.tLastFrame = m;
                    this.tFrames++;
                    if (m - this.tLastShow > 1000000000L && this.tFrames > 1L) {
                        Minecraft minecraft = Minecraft.getInstance();
                        if (minecraft.player != null) {
                            minecraft.player.sendOverlayMessage(
                                    Component.literal(
                                            String.format(
                                                    "Kenny: %.3f ms/frame  |  whole frame: %.1f ms (%.0f fps)",
                                                    this.tAccum / 1000000.0 / this.tFrames,
                                                    this.tFrameAccum
                                                            / 1000000.0
                                                            / (this.tFrames - 1L),
                                                    1.0E9
                                                            * (this.tFrames - 1L)
                                                            / Math.max(1L, this.tFrameAccum))));
                        }

                        this.tAccum = this.tFrameAccum = this.tFrames = 0L;
                        this.tLastShow = m;
                    }
                }
            }
        }
    }

    private void reportModelStatus() {
        String string = ImportedModelRenderer.status();
        if (!string.equals(this.lastStatus) && !string.startsWith("Loading")) {
            this.lastStatus = string;
            if (!string.contains("triangles") && !string.equals("No model")) {
                try {
                    if (Notifications.INSTANCE != null && Notifications.INSTANCE.isEnabled()) {
                        Notifications.push("Player Model", string, false);
                    } else if (Minecraft.getInstance().player != null) {
                        LocalPlayer localPlayer = Minecraft.getInstance().player;
                        String string1 = String.valueOf(string);
                        localPlayer.sendSystemMessage(Component.literal("§b[Player Model]§r " + string1));
                    }
                } catch (Throwable throwable) {
                }
            }
        }
    }

    public static boolean armOverride(float[] f, boolean bl, float[] g) {
        return limb(f, 7, bl, g);
    }

    public static boolean legOverride(float[] f, boolean bl, float[] g) {
        return limb(f, 14, bl, g);
    }

    private static boolean limb(float[] f, int i, boolean bl, float[] g) {
        if (f != null && f.length >= i + 7 && f[i] != 0.0F) {
            int j = i + (bl ? 1 : 4);
            float h = (float) Math.cos(f[j]);
            float k = (float) Math.sin(f[j]);
            float l = (float) Math.cos(f[j + 1]);
            float m = (float) Math.sin(f[j + 1]);
            float n = (float) Math.cos(f[j + 2]);
            float o = (float) Math.sin(f[j + 2]);
            g[0] = n * l;
            g[1] = -(n * m * k - o * h);
            g[2] = -(n * m * h + o * k);
            g[3] = -(o * l);
            g[4] = o * m * k + n * h;
            g[5] = o * m * h - n * k;
            g[6] = m;
            g[7] = l * k;
            g[8] = l * h;
            return true;
        } else {
            return false;
        }
    }

    private void arms(Player player, double d, double e, float f, float g, float h, float i) {
        float[] j = E6;
        float[] k = BoatSkins.limbs(player);
        if (k != null) {
            this.anim[7] = this.anim[14] = 1.0F;
            System.arraycopy(k, 0, this.anim, 8, 6);
            System.arraycopy(k, 6, this.anim, 15, 6);
        } else {
            this.anim[14] = player.isPassenger() ? 1.0F : 0.0F;
            if (player.isPassenger()) {
                f -= 0.63F;
                h -= 0.63F;
                this.anim[15] = this.anim[18] = -1.4137F;
                this.anim[16] = 0.3142F;
                this.anim[19] = -0.3142F;
                this.anim[17] = 0.0785F;
                this.anim[20] = -0.0785F;
            }

            j[0] = f;
            j[1] = 0.0F;
            j[2] = g;
            j[3] = h;
            j[4] = 0.0F;
            j[5] = i;
            this.anim[7] = WeaponModels.arms(player, (float) e, (float) d, j) ? 1.0F : 0.0F;
            System.arraycopy(j, 0, this.anim, 8, 6);
        }
    }

    private static boolean pose(float f) {
        PlayerModel playerModel = INSTANCE;
        if (playerModel != null && isActive() && !Emotes.playing()) {
            int i = PoseCapture.frameId();
            if (gothic()) {
                posedFrame = i;
                return posedOk = handsValid = playerModel.solveGothic(f);
            }

            if (i == posedFrame) {
                return posedOk;
            }

            posedFrame = i;
            posedOk = playerModel.solve(f);
            return posedOk;
        } else {
            return false;
        }
    }

    private static boolean shown() {
        Minecraft minecraft = Minecraft.getInstance();
        return !minecraft.options.getCameraType().isFirstPerson() || Freecam.isActive();
    }

    public static boolean poseFrame(int i, float[] f) {
        if (!shown()
                || !pose(
                        Minecraft.getInstance()
                                .getDeltaTracker()
                                .getGameTimeDeltaPartialTick(false))) {
            return false;
        }

        if (i >= 2 && !handsValid) {
            return false;
        }

        double[] d = i == 0 ? HEAD_F : (i == 1 ? BACK_F : (i == 2 ? HAND_R : HAND_L));
        double e = -Math.sin(pyaw);
        double g = Math.cos(pyaw);
        double h = i == 0 ? 0.234 : 0.0;
        double j = d[0] - d[6] * h;
        double k = d[1] - d[7] * h;
        double l = d[2] - d[8] * h;
        f[0] = (float) (px - g * j + e * l);
        f[1] = (float) (py + k);
        f[2] = (float) (pz + e * j + g * l);

        for (int b = 3; b < 12; b += 3) {
            f[b] = (float) (-g * d[b] + e * d[b + 2]);
            f[b + 1] = (float) d[b + 1];
            f[b + 2] = (float) (e * d[b] + g * d[b + 2]);
        }

        return true;
    }

    public static float headScale() {
        return isActive() && headHalf > 0.0 ? (float) Nums.clamp(headHalf / 0.234, 0.5, 4.0) : 1.0F;
    }

    public static float backScale() {
        return isActive() && backHalf > 0.0 ? (float) Nums.clamp(backHalf / 0.234, 0.5, 4.0) : 1.0F;
    }

    public static boolean capeTransform(PoseStack poseStack, boolean bl) {
        if (isActive() && shown()) {
            if (Emotes.playing()) {
                if (!EmoteModels.active()) {
                    return false;
                }

                EmoteModels.frame(4, M9, AT3);
                float f = Emotes.modelScale();
                poseStack.translate(
                        AT3[0] * f / 16.0F, 1.501F - AT3[1] * f / 16.0F, -AT3[2] * f / 16.0F);
                CAPE.set(M9[0], -M9[3], -M9[6], -M9[1], M9[4], M9[7], -M9[2], M9[5], M9[8]);
            } else {
                if (posedFrame < 0 || !posedOk) {
                    return false;
                }

                double[] d = NAPE_F;
                poseStack.translate(
                        -d[0] / 0.9375,
                        1.501 - (d[1] + (bl ? 0.125 : 0.0)) / 0.9375,
                        -d[2] / 0.9375);
                CAPE.set(
                        (float) d[3],
                        (float) d[4],
                        (float) d[5],
                        (float) d[6],
                        (float) d[7],
                        (float) d[8],
                        (float) d[9],
                        (float) d[10],
                        (float) d[11]);
            }

            poseStack.rotate(CAPE_Q.setFromNormalized(CAPE));
            float g = Math.min(1.3F, backScale());
            poseStack.scale(g, g, g);
            poseStack.translate(0.0F, 0.0F, -0.125F);
            return true;
        } else {
            return false;
        }
    }

    private boolean solveGothic(float f) {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (localPlayer != null
                && GothicCosmetics.modelFrame(
                        localPlayer, f, HEAD_F, BACK_F, NAPE_F, HAND_R, HAND_L, PLACE)) {
            px = PLACE[0];
            py = PLACE[1];
            pz = PLACE[2];
            pyaw = PLACE[3];
            backHalf = 0.234;
            headHalf = 0.234;
            return true;
        } else {
            return false;
        }
    }

    private boolean solve(float f) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.player != null) {
            LocalPlayer localPlayer = minecraft.player;
            double d = ((Float) this.getSetting("Scale", 1.0F)).floatValue();
            long l = System.nanoTime();
            double e = this.lastNanos == 0L ? 0.016 : Math.min(0.1, (l - this.lastNanos) / 1.0E9);
            this.lastNanos = l;
            double g =
                    Math.hypot(
                            localPlayer.getX() - localPlayer.xOld,
                            localPlayer.getZ() - localPlayer.zOld);
            double h = localPlayer.onGround() ? Math.min(1.0, g / 0.2) : 0.25;
            this.walkAmp = this.walkAmp + (h - this.walkAmp) * Math.min(1.0, e * 12.0);
            this.walkPhase += e * g * 20.0 * 3.6;
            if (this.walkPhase > 1000000.0) {
                this.walkPhase -= 1000000.0;
            }

            this.airFactor =
                    this.airFactor
                            + ((localPlayer.onGround() ? 0.0 : 1.0) - this.airFactor)
                                    * Math.min(1.0, e * 10.0);
            px = Mth.lerp(f, localPlayer.xOld, localPlayer.getX());
            py = Mth.lerp(f, localPlayer.yOld, localPlayer.getY());
            pz = Mth.lerp(f, localPlayer.zOld, localPlayer.getZ());
            float i = Mth.rotLerp(f, localPlayer.yBodyRotO, localPlayer.yBodyRot);
            float j = Mth.rotLerp(f, localPlayer.yHeadRotO, localPlayer.yHeadRot);
            float k =
                    ServerRotations.shouldApply() && AimAssist.hasSilentRotation()
                            ? ServerRotations.serverPitchLerp(f)
                            : Mth.lerp(f, localPlayer.xRotO, localPlayer.getXRot());
            double[] m = BoatSkins.riderFrame(localPlayer);
            if (m != null) {
                px = m[0];
                py = m[1];
                pz = m[2];
                i = (float) m[3];
            }

            boolean bl = localPlayer.isPassenger() && (m == null || m[4] == 0.0);
            pyaw = this.yawNow = Math.toRadians(i);
            double n = Math.toRadians(Nums.clamp(Mth.wrapDegrees(j - i), -85.0F, 85.0F));
            double o = Math.toRadians(Nums.clamp(k, -89.0F, 89.0F));
            boolean bl1 = localPlayer.getPose() == Pose.CROUCHING;
            float p = localPlayer.getSwingAnimation(f);
            float q = p > 0.0F ? (float) Math.sin(p * Math.PI) : 0.0F;
            float r = (float) (Math.sin(this.walkPhase) * this.walkAmp);
            float s = (float) this.airFactor;
            double t = Math.toRadians(((Float) this.getSetting("Yaw Offset", 0.0F)).floatValue());
            this.dokiNow = null;
            this.customNow = null;
            this.limbsNow = false;
            this.rollNow = 0.0F;
            this.bobNow = 0.0;
            float[] u = this.anim;
            u[0] = (float) this.walkPhase;
            u[1] = (float) this.walkAmp;
            u[2] = s;
            u[3] = bl1 ? 1.0F : 0.0F;
            u[4] = (float) n;
            u[5] = (float) o;
            u[6] = p;
            String string = this.dokiModel();
            if (string != null) {
                DokiModel dokiModel = DokiModel.get(string);
                EmoteModels.Shape shape = dokiModel == null ? null : EmoteModels.of(dokiModel);
                if (dokiModel != null) {
                    this.heightNow =
                            (float)
                                    (Nums.clamp(
                                                    (Float) this.getSetting("Model Height", 1.85F),
                                                    0.2F,
                                                    8.0F)
                                            * 1.08F
                                            * d
                                            * (bl1 ? 0.9 : 1.0));
                    float z = 0.3F * r;
                    this.arms(localPlayer, n, o, z - 1.3F * q, 0.3F * s, -z, -0.3F * s);
                    DokiRenderer.hand(dokiModel, u, this.heightNow, t, true, HAND_R);
                    DokiRenderer.hand(dokiModel, u, this.heightNow, t, false, HAND_L);
                    handsValid = true;
                    this.dokiNow = dokiModel;
                    this.yawNow += t;
                    if (shape == null) {
                        return false;
                    }

                    if (bl) {
                        py = py + (0.703 - shape.root[1] * this.heightNow);
                    }

                    headHalf = shape.headHalf * this.heightNow;
                    backHalf = shape.backHalf * this.heightNow;
                    DokiRenderer.frames(
                            dokiModel, shape, u, this.heightNow, t, HEAD_F, BACK_F, NAPE_F);
                    return true;
                }
            }

            if (this.isCustomMode()) {
                ImportedModel importedModel =
                        ImportedModelRenderer.get(this.customModelFile(), this.customZUp());
                this.reportModelStatus();
                if (importedModel != null) {
                    handsValid = false;
                    this.heightNow =
                            (float)
                                    (Nums.clamp(
                                                    (Float) this.getSetting("Model Height", 1.85F),
                                                    0.2F,
                                                    8.0F)
                                            * d
                                            * (bl1 ? 0.9 : 1.0));
                    boolean bl2 =
                            this.limbsNow =
                                    importedModel.rigged
                                            && (Boolean) this.getSetting("Animate Limbs", true);
                    boolean bl3 = (Boolean) this.getSetting("Walk Bob", true);
                    this.rollNow = !bl2 && bl3 ? (float) (r * 0.06) : 0.0F;
                    this.bobNow =
                            bl3
                                    ? Math.abs(Math.cos(this.walkPhase))
                                            * (bl2 ? 0.02 : 0.04)
                                            * this.walkAmp
                                            * d
                                    : 0.0;
                    this.yawNow += t;
                    this.customNow = importedModel;
                    EmoteModels.Shape shape2 =
                            importedModel.rigged ? EmoteModels.of(importedModel) : null;
                    ImportedModelRenderer.armRest = shape2 == null ? null : shape2.rest;
                    if (bl2) {
                        float ba = 0.6F * r;
                        if (shape2 == null) {
                            u[7] = 0.0F;
                        } else {
                            this.arms(localPlayer, n, o, -ba - 1.4F * q, 0.45F * s, ba, -0.45F * s);
                        }

                        ImportedModelRenderer.hand(
                                importedModel, u, this.heightNow, t, this.bobNow, true, HAND_R);
                        ImportedModelRenderer.hand(
                                importedModel, u, this.heightNow, t, this.bobNow, false, HAND_L);
                        handsValid = true;
                    }

                    if (shape2 == null) {
                        backHalf = 0.0;
                        headHalf = 0.0;
                        return false;
                    }

                    if (bl && bl2) {
                        py = py + (0.703 - shape2.root[1] * this.heightNow);
                    }

                    headHalf = shape2.headHalf * this.heightNow;
                    backHalf = shape2.backHalf * this.heightNow;
                    ImportedModelRenderer.frames(
                            importedModel,
                            shape2,
                            bl2 ? u : null,
                            this.heightNow,
                            t,
                            this.bobNow,
                            HEAD_F,
                            BACK_F,
                            NAPE_F);
                    return true;
                }
            }

            if (bl) {
                py += 0.703 - 0.27 * d;
            }

            float x = r * 0.7F;
            float y = 0.28F;
            this.arms(localPlayer, n, o, -x - q * 1.6F, y, x, -y);
            Kenny.pose(this.walkPhase, this.walkAmp, p, bl1, n, o, u, this.rig);
            EmoteModels.Shape shape1 = EmoteModels.kennyShape();
            Kenny.hand(this.rig[2], HAND_R);
            Kenny.hand(this.rig[3], HAND_L);
            Kenny.at(this.rig[1], shape1.crown, HEAD_F);
            Kenny.at(this.rig[0], shape1.back, BACK_F);
            Kenny.at(this.rig[0], shape1.nape, NAPE_F);

            for (double[] v : new double[][] {HAND_R, HAND_L, HEAD_F, BACK_F, NAPE_F}) {
                for (int w = 0; w < 3; w++) {
                    v[w] *= d;
                }
            }

            headHalf = shape1.headHalf * d;
            backHalf = shape1.backHalf * d;
            handsValid = true;
            return true;
        } else {
            return false;
        }
    }

    private void render(PoseStack poseStack, float f) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null && minecraft.level != null && minecraft.player != null) {
            if (shown()) {
                pose(f);
                RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
                boolean bl =
                        isStreamProof()
                                && renderTarget != null
                                && StreamProofOverlay.bindWorldLayer(renderTarget);
                double d = ((Float) this.getSetting("Scale", 1.0F)).floatValue();
                boolean bl1 = walls((Boolean) this.getSetting("Through Walls", false));
                Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                if (this.dokiNow != null) {
                    DokiRenderer.draw(
                            poseStack,
                            this.dokiNow,
                            px - vec3.x,
                            py - vec3.y,
                            pz - vec3.z,
                            this.yawNow,
                            this.heightNow,
                            this.lit(),
                            bl1,
                            this.anim,
                            null);
                } else if (this.customNow != null) {
                    ImportedModelRenderer.draw(
                            poseStack,
                            this.customNow,
                            px - vec3.x,
                            py - vec3.y + this.bobNow,
                            pz - vec3.z,
                            this.yawNow,
                            this.heightNow,
                            this.rollNow,
                            this.lit(),
                            bl1,
                            1.0F,
                            this.limbsNow ? this.anim : null,
                            null);
                } else {
                    double e = -Math.sin(this.yawNow);
                    double g = Math.cos(this.yawNow);
                    double[] h = this.world;
                    h[0] = -g * d;
                    h[1] = 0.0;
                    h[2] = e * d;
                    h[3] = px - vec3.x;
                    h[4] = 0.0;
                    h[5] = d;
                    h[6] = 0.0;
                    h[7] = py - vec3.y;
                    h[8] = e * d;
                    h[9] = 0.0;
                    h[10] = g * d;
                    h[11] = pz - vec3.z;
                    Matrix4f matrix4f = poseStack.last().pose();
                    double[] i = this.view;
                    i[0] = matrix4f.m00();
                    i[1] = matrix4f.m10();
                    i[2] = matrix4f.m20();
                    i[3] = matrix4f.m30();
                    i[4] = matrix4f.m01();
                    i[5] = matrix4f.m11();
                    i[6] = matrix4f.m21();
                    i[7] = matrix4f.m31();
                    i[8] = matrix4f.m02();
                    i[9] = matrix4f.m12();
                    i[10] = matrix4f.m22();
                    i[11] = matrix4f.m32();
                    RenderType renderType =
                            bl1 ? KennyPipeline.throughWalls() : KennyPipeline.occluded();
                    MultiBufferSource.BufferSource bufferSource = MultiBufferSource.shared();
                    KennyRenderer.draw(bufferSource.getBuffer(renderType), h, i, this.rig, 1.0F);
                    bufferSource.endBatch(renderType);
                    KennyRenderer.draw(
                            bufferSource.getBuffer(KennyPipeline.depth()), h, i, this.rig, 1.0F);
                    bufferSource.endBatch(KennyPipeline.depth());
                }

                if (bl && renderTarget != null) {
                    RawFramebufferUtil.bindDirect(renderTarget);
                }
            }
        }
    }

    private static boolean walls(boolean bl) {
        return bl
                || Chams.INSTANCE != null
                        && Chams.INSTANCE.isEnabled()
                        && Chams.isThroughWalls()
                        && !Chams.isHideSelf();
    }

    static void drawPosed(
            PoseStack poseStack,
            double d,
            double e,
            double f,
            double g,
            double[][] h,
            ImportedModel importedModel,
            DokiModel dokiModel,
            float i,
            float[][] j) {
        PlayerModel playerModel = INSTANCE;
        Minecraft minecraft = Minecraft.getInstance();
        if (playerModel != null && minecraft.level != null) {
            RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
            boolean bl =
                    isStreamProof()
                            && renderTarget != null
                            && StreamProofOverlay.bindWorldLayer(renderTarget);
            boolean bl1 = walls((Boolean) playerModel.getSetting("Through Walls", false));
            if (dokiModel != null) {
                DokiRenderer.draw(
                        poseStack, dokiModel, d, e, f, g, i, playerModel.lit(), bl1, null, j);
            } else if (importedModel != null) {
                ImportedModelRenderer.draw(
                        poseStack,
                        importedModel,
                        d,
                        e,
                        f,
                        g,
                        i,
                        0.0F,
                        playerModel.lit(),
                        bl1,
                        1.0F,
                        null,
                        j);
            } else {
                double k = ((Float) playerModel.getSetting("Scale", 1.0F)).floatValue();
                double l = -Math.sin(g);
                double m = Math.cos(g);
                double[] n = EW;
                n[0] = -m * k;
                n[1] = 0.0;
                n[2] = l * k;
                n[3] = d;
                n[4] = 0.0;
                n[5] = k;
                n[6] = 0.0;
                n[7] = e;
                n[8] = l * k;
                n[9] = 0.0;
                n[10] = m * k;
                n[11] = f;
                Matrix4f matrix4f = poseStack.last().pose();
                double[] o = EV;
                o[0] = matrix4f.m00();
                o[1] = matrix4f.m10();
                o[2] = matrix4f.m20();
                o[3] = matrix4f.m30();
                o[4] = matrix4f.m01();
                o[5] = matrix4f.m11();
                o[6] = matrix4f.m21();
                o[7] = matrix4f.m31();
                o[8] = matrix4f.m02();
                o[9] = matrix4f.m12();
                o[10] = matrix4f.m22();
                o[11] = matrix4f.m32();
                RenderType renderType =
                        bl1 ? KennyPipeline.throughWalls() : KennyPipeline.occluded();
                MultiBufferSource.BufferSource bufferSource = MultiBufferSource.shared();
                KennyRenderer.draw(
                        ShaderEspRenderer.emoteWrap(bufferSource.getBuffer(renderType), null),
                        n,
                        o,
                        h,
                        1.0F);
                bufferSource.endBatch(renderType);
                KennyRenderer.draw(bufferSource.getBuffer(KennyPipeline.depth()), n, o, h, 1.0F);
                bufferSource.endBatch(KennyPipeline.depth());
            }

            if (bl) {
                RawFramebufferUtil.bindDirect(renderTarget);
            }
        }
    }
}
