package dev.clarity.modules.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import dev.clarity.WorldRenderEvent;
import dev.clarity.emote.EmoteClip;
import dev.clarity.emote.EmoteRenderer;
import dev.clarity.emote.EmoteRig;
import dev.clarity.modules.ModuleBase;
import dev.clarity.render.OutfitRenderer;
import dev.clarity.render.esp.ShaderEspRenderer;
import dev.clarity.render.gothic.GothicCosmetics;
import dev.clarity.render.gothic.GothicRide;
import dev.clarity.render.worldfx.PropMesh;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class Emotes extends ModuleBase {
    public static Emotes INSTANCE;
    private static final float EYE = 28.8F;
    private static final float EYE_IN_HEAD = 4.8F;
    private static volatile EmoteClip clip;
    private static long startNs;
    private static long stopNs = -1L;
    private static long camNs;
    private static float yawFrom;
    private static float yawTo;
    private static float yaw;
    private static float crown;
    private static float scale = 1.0F;
    private static double ax;
    private static double ay;
    private static double az;
    private static double camX;
    private static double camY;
    private static double camZ;
    private static double tgtX;
    private static double tgtY;
    private static double tgtZ;
    private static boolean slim;
    private static int light = 15728880;
    private static int lastHurt;
    private static int fxTicks;
    private static float hearts;
    private static float heartsAlpha;
    private static LivingEntityRenderState bodyState;
    private static final float[] POSE = new float[52];
    private static final float[] SAMPLE = new float[52];
    private static final float[] FROM = new float[52];
    private static final double[] HAND_R = new double[12];
    private static final double[] HAND_L = new double[12];
    private static final float[] CROWN = new float[16];
    private static final PropMesh.Look CROWN_LOOK = new PropMesh.Look();
    private static final Matrix3f TM = new Matrix3f();
    private static final Quaternionf TQ = new Quaternionf();
    private static final float[] R3 = new float[9];
    private static final float[] R4 = new float[9];
    private static final EmoteRig OUTFIT = new EmoteRig();
    private static final float[] AT = new float[3];
    private static final float[] FLEX = new float[3];
    private static final float[] FLEX_R = new float[9];
    private static final float[] TMP = new float[3];
    private static final float[] RS = new float[9];
    private static final float[] RE = new float[9];
    private static final float[] RI = new float[9];
    private static final float[] RH = new float[9];
    private static final Quaternionf QA = new Quaternionf();
    private static final Quaternionf QB = new Quaternionf();
    private static final Matrix3f MA = new Matrix3f();
    private static final String LOVE = "love";
    private static int lastSide;

    public Emotes() {
        super("Emotes", "Visual");
        INSTANCE = this;
        WorldRenderEvent.register(Emotes::onWorldRender);
        Thread thread = new Thread(() -> EmoteClip.all(), "clarity-emotes");
        thread.setDaemon(true);
        thread.start();
    }

    public static String wheelKey() {
        return INSTANCE == null ? "B" : (String) INSTANCE.getSetting("Wheel Key", "B");
    }

    public static boolean playing() {
        return clip != null;
    }

    public static void play(EmoteClip emoteClip) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer localPlayer = minecraft.player;
        if (emoteClip != null && localPlayer != null && INSTANCE != null && INSTANCE.isEnabled()) {
            if (localPlayer.onGround()
                    && !localPlayer.isPassenger()
                    && !localPlayer.isFallFlying()
                    && !localPlayer.isSwimming()
                    && !localPlayer.isSleeping()
                    && !localPlayer.getAbilities().flying
                    && !localPlayer.isShiftKeyDown()) {
                if (emoteClip.rite) {
                    clip = null;
                    GothicCosmetics.playOrgan();
                } else {
                    GothicCosmetics.stopOrgan();
                    if (!GothicRide.driving()) {
                        if (emoteClip.flex
                                && localPlayer.getMainHandItem().isEmpty()
                                && EmoteClip.byId("crown") != null) {
                            emoteClip = EmoteClip.byId("crown");
                        }

                        boolean bl = clip != null;
                        System.arraycopy(bl ? POSE : EmoteClip.REST, 0, FROM, 0, 52);
                        startNs = System.nanoTime();
                        stopNs = -1L;
                        yawFrom = bl ? yaw : localPlayer.yBodyRot;
                        yawTo = localPlayer.getYRot();
                        lastHurt = localPlayer.hurtTime;
                        fxTicks = 0;
                        clip = emoteClip;
                    }
                }
            }
        }
    }

    public static void stop() {
        if (clip != null && stopNs < 0L) {
            stopNs = System.nanoTime();
        }
    }

    @Override
    public void onTick() {
        GothicCosmetics.tick();
        if (clip != null) {
            Minecraft minecraft = Minecraft.getInstance();
            LocalPlayer localPlayer = minecraft.player;
            if (localPlayer != null
                    && localPlayer.isAlive()
                    && !localPlayer.isPassenger()
                    && !localPlayer.isFallFlying()
                    && !localPlayer.isSleeping()) {
                int i = localPlayer.hurtTime;
                boolean bl = i > lastHurt;
                lastHurt = i;
                if (stopNs < 0L) {
                    if ("love".equals(clip.id)) {
                        loveParticles(minecraft, localPlayer);
                    }

                    Options options = minecraft.options;
                    if (bl
                            || !localPlayer.onGround()
                            || options.keyUp.isDown()
                            || options.keyDown.isDown()
                            || options.keyLeft.isDown()
                            || options.keyRight.isDown()
                            || options.keyJump.isDown()
                            || options.keyShift.isDown()) {
                        stop();
                    }
                }
            } else {
                clip = null;
            }
        }
    }

    @Override
    public void onDisable() {
        GothicCosmetics.stopOrgan();
        clip = null;
        camZ = 0.0;
        camY = 0.0;
        camX = 0.0;
    }

    private static void update() {
        long l = System.nanoTime();
        EmoteClip emoteClip = clip;
        if (emoteClip != null) {
            double d = (l - startNs) / 1.0E9;
            emoteClip.sample(d, SAMPLE);
            float f = (float) smooth(0.0, 0.25, d);
            EmoteClip.blend(FROM, SAMPLE, f, POSE);
            yaw = yawFrom + Mth.wrapDegrees(yawTo - yawFrom) * f;
            double e = stopNs < 0L ? -1.0 : (l - stopNs) / 1.0E9;
            boolean bl = "love".equals(emoteClip.id);
            heartsAlpha = bl ? (float) smooth(0.3, 0.42, d) : 0.0F;
            crown = emoteClip.crown ? pop((d - 0.42) / 0.3) : 0.0F;
            hearts = (0.7F + 0.3F * (float) smooth(0.3, 0.75, d)) * beat(d);
            if (e >= 0.0) {
                double g = !bl && !emoteClip.crown ? 0.3 : 0.45;
                float h = (float) smooth(0.0, g, e);
                EmoteClip.blend(POSE, EmoteClip.REST, h, POSE);
                heartsAlpha = heartsAlpha * (1.0F - (float) smooth(0.6, 1.0, h));
                hearts *= 1.0F - 0.4F * h;
                crown = crown * (1.0F - (float) smooth(0.0, g * 0.7, e));
                if (e > g) {
                    clip = null;
                    emoteClip = null;
                }
            }

            if (emoteClip != null) {
                scale = EmoteModels.scale();
                EmoteModels.solve(POSE, slim);
                Minecraft minecraft = Minecraft.getInstance();
                if (minecraft.player != null) {
                    Vec3 vec3 =
                            minecraft.player.getPosition(
                                    minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false));
                    ax = vec3.x;
                    ay = vec3.y;
                    az = vec3.z;
                }

                eyeTarget();
                hands(emoteClip);
            }
        }

        if (emoteClip == null) {
            tgtZ = 0.0;
            tgtY = 0.0;
            tgtX = 0.0;
        }

        double i = camNs == 0L ? 0.0 : Math.min(0.1, (l - camNs) / 1.0E9);
        camNs = l;
        double j = 1.0 - Math.exp(-i / (firstPerson() ? 0.07 : 0.3));
        camX = camX + (tgtX - camX) * j;
        camY = camY + (tgtY - camY) * j;
        camZ = camZ + (tgtZ - camZ) * j;
        if (emoteClip == null && Math.abs(camX) + Math.abs(camY) + Math.abs(camZ) < 1.0E-4) {
            camZ = 0.0;
            camY = 0.0;
            camX = 0.0;
        }
    }

    private static void eyeTarget() {
        byte b = 7;
        float f = POSE[b + 3];
        float g = POSE[b + 4];
        float h = POSE[b + 5];
        float i = POSE[b + 6];
        float j = POSE[b] + 2.0F * (f * g - h * i) * 4.8F;
        float k = POSE[b + 1] + (1.0F - 2.0F * (f * f + h * h)) * 4.8F;
        float l = POSE[b + 2] + 2.0F * (g * h + f * i) * 4.8F;
        if (EmoteModels.active()) {
            float[] m = EmoteModels.eye();
            j = m[0];
            k = m[1];
            l = m[2];
        }

        double o = Math.toRadians(yaw);
        double d = Math.cos(o);
        double e = Math.sin(o);
        float n = 0.05625F * scale;
        tgtX = (d * j - e * l) * n;
        tgtY = k * n - 1.6199999F;
        tgtZ = (e * j + d * l) * n;
        if (!firstPerson()) {
            tgtX = 0.0;
            tgtY = 0.0;
            tgtZ = 0.0;
        }
    }

    public static Vec3 cameraOffset() {
        Minecraft minecraft = Minecraft.getInstance();
        if (INSTANCE != null
                && minecraft.player != null
                && minecraft.getCameraEntity() == minecraft.player
                && !Freecam.isActive()) {
            Vec3 vec3 = GothicCosmetics.cameraOffset();
            update();
            if (camX == 0.0 && camY == 0.0 && camZ == 0.0) {
                return vec3;
            } else {
                return vec3 == null ? new Vec3(camX, camY, camZ) : vec3.add(camX, camY, camZ);
            }
        } else {
            return null;
        }
    }

    private static void onWorldRender(PoseStack poseStack, float f) {
        if (clip != null && INSTANCE != null && INSTANCE.isEnabled()) {
            update();
            EmoteClip emoteClip = clip;
            Minecraft minecraft = Minecraft.getInstance();
            LocalPlayer localPlayer = minecraft.player;
            if (emoteClip != null && localPlayer != null) {
                boolean bl = minecraft.options.getCameraType().isFirstPerson();
                Identifier identifier = null;

                try {
                    PlayerSkin playerSkin = localPlayer.getSkin();
                    slim = playerSkin.model() == PlayerModelType.SLIM;
                    if (!bl || (Boolean) INSTANCE.getSetting("First Person Body", true)) {
                        identifier = playerSkin.body().texturePath();
                    }
                } catch (Throwable throwable) {
                }

                if (PlayerModel.gothic() && PlayerModel.isActive()) {
                    identifier = null;
                }

                boolean bl1 = ShaderEspRenderer.emoteBegin();

                try {
                    draw(poseStack, localPlayer, emoteClip, identifier, bl, f);
                } finally {
                    if (bl1) {
                        ShaderEspRenderer.emoteEnd();
                    }
                }
            }
        }
    }

    private static void draw(
            PoseStack poseStack,
            LocalPlayer localPlayer,
            EmoteClip emoteClip,
            Identifier identifier,
            boolean bl,
            float f) {
        Vec3 vec3 = localPlayer.getPosition(f);
        Vec3 vec31 = ClarityRenderUtils.getCameraPos();
        double d = vec3.x - vec31.x;
        double e = vec3.y - vec31.y;
        double g = vec3.z - vec31.z;
        if (EmoteModels.active()) {
            identifier = null;
            if (!bl || Freecam.isActive()) {
                EmoteModels.render(poseStack, d, e, g, Math.toRadians(yaw));
            }
        }

        EmoteRenderer.draw(
                poseStack,
                POSE,
                identifier,
                slim,
                !bl,
                d,
                e,
                g,
                (float) Math.toRadians(yaw),
                light,
                scale);
        if (emoteClip.crown && crown > 0.01F) {
            drawCrown(vec31);
        }

        if (identifier != null) {
            float h = (float) Math.toRadians(yaw);
            if (!bl && heartsAlpha > 0.004F) {
                EmoteRenderer.heartEyes(
                        poseStack, POSE, d, e, g, h, light, scale, hearts, heartsAlpha);
            }

            EmoteRenderer.armour(poseStack, POSE, d, e, g, h, light, !bl);
            OutfitRenderer.drawEmote(
                    poseStack.last(), localPlayer, slim, light, POSE, OUTFIT, d, e, g, h, !bl);
        }
    }

    private static float pop(double d) {
        double e = Math.max(0.0, Math.min(1.0, d)) - 1.0;
        return (float) (1.0 + 2.4 * e * e * e + 1.4 * e * e);
    }

    private static void drawCrown(Vec3 vec3) {
        float f = 2.0F;
        if (EmoteModels.active()) {
            EmoteModels.frame(2, R4, AT);
            f = EmoteModels.handPx();

            for (int i = 0; i < 3; i++) {
                AT[i] = AT[i] - R4[i * 3 + 1] * f;
            }

            crownAt(POSE, AT[0], AT[1], AT[2], f, ax, ay, az, yaw, scale, crown, vec3);
        } else {
            crownAt(POSE, slim, ax, ay, az, yaw, crown, vec3);
        }
    }

    static void crownFor(
            float[] f,
            boolean bl,
            double d,
            double e,
            double g,
            float h,
            double i,
            float j,
            Vec3 vec3) {
        float k = pop((i - 0.42) / 0.3) * j;
        if (k > 0.01F) {
            crownAt(f, bl, d, e, g, h, k, vec3);
        }
    }

    private static void crownAt(
            float[] f, boolean bl, double d, double e, double g, float h, float i, Vec3 vec3) {
        byte b = 14;
        QA.set(f[b + 3], f[b + 4], f[b + 5], f[b + 6]);
        double j = Math.toRadians(f[b + 7]);
        Vector3f vector3f =
                QA.transform(
                        new Vector3f(
                                bl ? -0.5F : -1.0F,
                                (float) (-4.0 - 6.0 * Math.cos(j)),
                                (float) (-6.0 * Math.sin(j))));
        crownAt(
                f,
                f[b] + vector3f.x,
                f[b + 1] + vector3f.y,
                f[b + 2] + vector3f.z,
                2.0F,
                d,
                e,
                g,
                h,
                1.0F,
                i,
                vec3);
    }

    private static void crownAt(
            float[] f,
            float g,
            float h,
            float i,
            float j,
            double d,
            double e,
            double k,
            float l,
            float m,
            float n,
            Vec3 vec3) {
        rot(f, 46, R3);
        double o = Math.toRadians(l);
        float p = (float) Math.cos(o);
        float q = (float) Math.sin(o);
        float r = 0.05625F * m;
        float s = n * j * r / 0.1125F;
        h += f[50] - 0.6F * j;
        double t = d + (p * g - q * i) * r;
        double u = e + h * r;
        double v = k + (q * g + p * i) * r;

        for (int w = 0; w < 3; w++) {
            CROWN[w * 4] = (p * R3[w] - q * R3[6 + w]) * s;
            CROWN[w * 4 + 1] = R3[3 + w] * s;
            CROWN[w * 4 + 2] = (q * R3[w] + p * R3[6 + w]) * s;
        }

        CROWN[12] = (float) (t - vec3.x);
        CROWN[13] = (float) (u - vec3.y);
        CROWN[14] = (float) (v - vec3.z);
        CROWN[15] = 1.0F;
        CROWN_LOOK.light = PropMesh.light(t, u + 0.2, v);
        PropMesh.CROWN.draw(CROWN, CROWN_LOOK);
    }

    public static EmoteClip current() {
        return stopNs < 0L ? clip : null;
    }

    public static float[] pose() {
        return POSE;
    }

    public static float yawDegrees() {
        return yaw;
    }

    public static float worldScale() {
        return scale;
    }

    public static boolean isSlim() {
        return slim;
    }

    public static int light() {
        return light;
    }

    public static boolean overrides(Object object) {
        Minecraft minecraft = Minecraft.getInstance();
        return clip != null
                && object != null
                && object == minecraft.player
                && INSTANCE != null
                && INSTANCE.isEnabled();
    }

    public static void torsoTransform(PoseStack poseStack) {
        float[] f = part(0, R3);
        float g = POSE[0] + f[1] * 12.0F;
        float h = POSE[1] + f[4] * 12.0F;
        float i = POSE[2] + f[7] * 12.0F;
        poseStack.translate(g / 16.0F, 1.5F - h / 16.0F, -i / 16.0F);
        TM.set(f[0], -f[3], -f[6], -f[1], f[4], f[7], -f[2], f[5], f[8]);
        poseStack.rotate(TQ.setFromNormalized(TM));
    }

    public static double capeGround(double d) {
        return clip != null ? ay : d;
    }

    public static boolean hidesHeldItems(Object object) {
        EmoteClip emoteClip = clip;
        return emoteClip != null && !emoteClip.item && overrides(object);
    }

    public static boolean isEmoteBody(Object object) {
        return clip != null && object != null && object == bodyState;
    }

    public static boolean isBodyState(Object object) {
        return clip != null && object != null && object == bodyState && !EmoteModels.active();
    }

    private static float[] part(int i, float[] f) {
        rot(POSE, i + 3, f);
        return f;
    }

    private static void point(float[] f, int i, float g, float h, float j, float[] k, int l) {
        float m = POSE[i] + f[0] * g + f[1] * h + f[2] * j;
        float n = POSE[i + 1] + f[3] * g + f[4] * h + f[5] * j;
        float o = POSE[i + 2] + f[6] * g + f[7] * h + f[8] * j;
        toWorld(m, n, o, k, l);
    }

    private static void toWorld(float f, float g, float h, float[] i, int j) {
        double d = Math.toRadians(yaw);
        double e = Math.cos(d);
        double k = Math.sin(d);
        double l = 0.05625F * scale;
        i[j] = (float) (ax + (e * f - k * h) * l);
        i[j + 1] = (float) (ay + g * l);
        i[j + 2] = (float) (az + (k * f + e * h) * l);
    }

    private static void dir(float f, float g, float h, float i, float[] j, int k) {
        double d = Math.toRadians(yaw);
        double e = Math.cos(d);
        double l = Math.sin(d);
        float m = (float) (e * f - l * h);
        float n = (float) (l * f + e * h);
        float o = (float) Math.sqrt(m * m + g * g + n * n);
        if (o < 1.0E-6F) {
            o = 1.0F;
        }

        j[k] = i * m / o;
        j[k + 1] = i * g / o;
        j[k + 2] = i * n / o;
    }

    private static void frameAxes(float[] f, float[] g) {
        dir(f[0], f[3], f[6], -1.0F, g, 3);
        dir(f[1], f[4], f[7], 1.0F, g, 6);
        dir(f[2], f[5], f[8], 1.0F, g, 9);
    }

    private static int elbow(boolean bl, float[] f, float[] g, float[] h) {
        int i = bl ? 14 : 22;
        float j = bl ? -1.0F : 1.0F;
        float k = slim ? 0.5F : 1.0F;
        part(i, f);
        double d = Math.toRadians(POSE[i + 7]);
        float l = (float) Math.cos(d);
        float m = (float) Math.sin(d);

        for (int n = 0; n < 3; n++) {
            g[n * 3] = f[n * 3];
            g[n * 3 + 1] = f[n * 3 + 1] * l + f[n * 3 + 2] * m;
            g[n * 3 + 2] = -f[n * 3 + 1] * m + f[n * 3 + 2] * l;
        }

        h[0] = POSE[i] + f[0] * j * k - f[1] * 4.0F;
        h[1] = POSE[i + 1] + f[3] * j * k - f[4] * 4.0F;
        h[2] = POSE[i + 2] + f[6] * j * k - f[7] * 4.0F;
        return i;
    }

    private static int knee(boolean bl, float[] f, float[] g, float[] h) {
        int i = bl ? 30 : 38;
        part(i, f);
        double d = Math.toRadians(POSE[i + 7]);
        float j = (float) Math.cos(d);
        float k = (float) Math.sin(d);

        for (int l = 0; l < 3; l++) {
            g[l * 3] = f[l * 3];
            g[l * 3 + 1] = f[l * 3 + 1] * j + f[l * 3 + 2] * k;
            g[l * 3 + 2] = -f[l * 3 + 1] * k + f[l * 3 + 2] * j;
        }

        h[0] = POSE[i] - f[1] * 6.0F;
        h[1] = POSE[i + 1] - f[4] * 6.0F;
        h[2] = POSE[i + 2] - f[7] * 6.0F;
        return i;
    }

    static float modelScale() {
        return scale;
    }

    public static boolean poseFrame(int i, float[] f) {
        if (clip == null) {
            return false;
        }

        if (i == 2 && clip.flex) {
            toWorld(FLEX[0], FLEX[1], FLEX[2], f, 0);
            frameAxes(FLEX_R, f);
            return true;
        }

        if (EmoteModels.active()) {
            EmoteModels.frame(i, R3, AT);
            toWorld(AT[0], AT[1], AT[2], f, 0);
            frameAxes(R3, f);
            return true;
        }

        switch (i) {
            case 0:
                float[] h = part(7, R3);
                point(h, 7, 0.0F, 4.0F, 0.0F, f, 0);
                frameAxes(h, f);
                break;
            case 1:
                float[] g = part(0, R3);
                point(g, 0, 0.0F, 11.5F, -2.4F, f, 0);
                frameAxes(g, f);
                break;
            default:
                elbow(i == 2, R3, R4, AT);
                toWorld(AT[0] - R4[1] * 6.0F, AT[1] - R4[4] * 6.0F, AT[2] - R4[7] * 6.0F, f, 0);
                frameAxes(R4, f);
        }

        return true;
    }

    public static boolean poseBoxes(float[] f) {
        if (clip == null) {
            return false;
        }

        if (EmoteModels.active()) {
            for (int v = 0; v < 6; v++) {
                EmoteModels.box(v == 0 ? 1 : (v == 1 ? 0 : v), R3, AT, TMP);
                int w = v * 15;
                toWorld(AT[0], AT[1], AT[2], f, w);
                dir(R3[0], R3[3], R3[6], 1.0F, f, w + 3);
                dir(R3[1], R3[4], R3[7], -1.0F, f, w + 6);
                dir(R3[2], R3[5], R3[8], -1.0F, f, w + 9);
                float x = 0.05625F * scale;
                f[w + 12] = TMP[0] * x;
                f[w + 13] = TMP[1] * x;
                f[w + 14] = TMP[2] * x;
            }

            return true;
        } else {
            float[] g = part(7, R3);
            box(f, 0, g, 7, 0.0F, 4.0F, 0.0F, 4.0F, 4.0F, 4.0F);
            g = part(0, R3);
            box(f, 15, g, 0, 0.0F, 6.0F, 0.0F, 4.0F, 6.0F, 2.0F);

            for (int i = 0; i < 2; i++) {
                boolean bl = i == 0;
                int j = elbow(bl, R3, R4, AT);
                float h = bl ? -1.0F : 1.0F;
                float k = slim ? 0.5F : 1.0F;
                float l = POSE[j] + R3[0] * h * k + R3[1] * 2.0F;
                float m = POSE[j + 1] + R3[3] * h * k + R3[4] * 2.0F;
                float n = POSE[j + 2] + R3[6] * h * k + R3[7] * 2.0F;
                float o = AT[0] - R4[1] * 8.0F;
                float p = AT[1] - R4[4] * 8.0F;
                float q = AT[2] - R4[7] * 8.0F;
                segBox(f, 30 + i * 15, R3, l, m, n, o, p, q, slim ? 1.5F : 2.0F, 2.0F);
                int r = knee(bl, R3, R4, AT);
                float s = AT[0] - R4[1] * 6.0F;
                float t = AT[1] - R4[4] * 6.0F;
                float u = AT[2] - R4[7] * 6.0F;
                segBox(f, 60 + i * 15, R3, POSE[r], POSE[r + 1], POSE[r + 2], s, t, u, 2.0F, 2.0F);
            }

            return true;
        }
    }

    private static void box(
            float[] f,
            int i,
            float[] g,
            int j,
            float h,
            float k,
            float l,
            float m,
            float n,
            float o) {
        point(g, j, h, k, l, f, i);
        dir(g[0], g[3], g[6], 1.0F, f, i + 3);
        dir(g[1], g[4], g[7], -1.0F, f, i + 6);
        dir(g[2], g[5], g[8], -1.0F, f, i + 9);
        float p = 0.05625F * scale;
        f[i + 12] = m * p;
        f[i + 13] = n * p;
        f[i + 14] = o * p;
    }

    private static void segBox(
            float[] f,
            int i,
            float[] g,
            float h,
            float j,
            float k,
            float l,
            float m,
            float n,
            float o,
            float p) {
        float q = h - l;
        float r = j - m;
        float s = k - n;
        float t = (float) Math.sqrt(q * q + r * r + s * s);
        if (t < 1.0E-4F) {
            q = g[1];
            r = g[4];
            s = g[7];
            t = 1.0F;
        } else {
            q /= t;
            r /= t;
            s /= t;
        }

        float u = g[0] * q + g[3] * r + g[6] * s;
        float v = g[0] - q * u;
        float w = g[3] - r * u;
        float x = g[6] - s * u;
        float y = (float) Math.sqrt(v * v + w * w + x * x);
        if (y < 1.0E-4F) {
            v = g[0];
            w = g[3];
            x = g[6];
            y = 1.0F;
        }

        v /= y;
        w /= y;
        x /= y;
        float z = w * s - x * r;
        float ba = x * q - v * s;
        float bb = v * r - w * q;
        toWorld((h + l) / 2.0F, (j + m) / 2.0F, (k + n) / 2.0F, f, i);
        dir(v, w, x, 1.0F, f, i + 3);
        dir(q, r, s, -1.0F, f, i + 6);
        dir(z, ba, bb, -1.0F, f, i + 9);
        float bc = 0.05625F * scale;
        f[i + 12] = o * bc;
        f[i + 13] = Math.max(t, 2.0F) / 2.0F * bc;
        f[i + 14] = p * bc;
    }

    public static boolean hidesBody(Object object) {
        Minecraft minecraft = Minecraft.getInstance();
        return clip != null
                && object == minecraft.player
                && INSTANCE != null
                && INSTANCE.isEnabled();
    }

    public static void capture(LivingEntityRenderState livingEntityRenderState) {
        bodyState = livingEntityRenderState;
        light = livingEntityRenderState.lightCoords;
        livingEntityRenderState.bodyRot = yaw;
    }

    public static void forget(LivingEntityRenderState livingEntityRenderState) {
        if (bodyState == livingEntityRenderState) {
            bodyState = null;
        }
    }

    private static boolean firstPerson() {
        return Minecraft.getInstance().options.getCameraType().isFirstPerson();
    }

    public static boolean isEmoteState(Object object) {
        EmoteClip emoteClip = clip;
        return emoteClip != null
                && emoteClip.item
                && object != null
                && object == bodyState
                && !firstPerson();
    }

    public static boolean hidesItems(Object object) {
        EmoteClip emoteClip = clip;
        return emoteClip != null
                && object != null
                && object == bodyState
                && (!emoteClip.item || firstPerson());
    }

    public static boolean hidesHand() {
        return GothicCosmetics.hidesHand()
                ? true
                : clip != null && INSTANCE != null && INSTANCE.isEnabled() && firstPerson();
    }

    public static double[] handPose(boolean bl) {
        EmoteClip emoteClip = clip;
        if (emoteClip != null && emoteClip.item) {
            return bl ? HAND_R : HAND_L;
        } else {
            return null;
        }
    }

    private static void hands(EmoteClip emoteClip) {
        if (emoteClip.item) {
            for (int i = 0; i < 2; i++) {
                boolean bl = i == 0;
                int j = bl ? 14 : 22;
                float f = bl ? -1.0F : 1.0F;
                float g = slim ? 0.5F : 1.0F;
                rot(POSE, j + 3, RS);
                double d = Math.toRadians(POSE[j + 7]);
                float h = (float) Math.cos(d);
                float k = (float) Math.sin(d);

                for (int l = 0; l < 3; l++) {
                    RE[l * 3] = RS[l * 3];
                    RE[l * 3 + 1] = RS[l * 3 + 1] * h + RS[l * 3 + 2] * k;
                    RE[l * 3 + 2] = -RS[l * 3 + 1] * k + RS[l * 3 + 2] * h;
                }

                float t = POSE[j] + RS[0] * f * g - RS[1] * 4.0F - RE[1] * 7.0F;
                float m = POSE[j + 1] + RS[3] * f * g - RS[4] * 4.0F - RE[4] * 7.0F;
                float n = POSE[j + 2] + RS[6] * f * g - RS[7] * 4.0F - RE[7] * 7.0F;
                if (EmoteModels.active()) {
                    EmoteModels.hand(bl, RE, AT);
                    t = AT[0];
                    m = AT[1];
                    n = AT[2];
                }

                float[] o = RE;
                float p = bl && !emoteClip.flex ? Math.max(0.0F, Math.min(1.0F, POSE[50])) : 0.0F;
                if (p > 0.0F) {
                    rot(POSE, 46, RI);
                    blendRot(RE, RI, p, RH);
                    o = RH;
                }

                if (bl && emoteClip.flex) {
                    rot(POSE, 46, RI);
                    blendRot(
                            RE,
                            RI,
                            Math.min(
                                    1.0F,
                                    (float)
                                            smooth(
                                                    0.05,
                                                    0.55,
                                                    (System.nanoTime() - startNs) / 1.0E9)),
                            RH);
                    if (stopNs >= 0L) {
                        blendRot(
                                RH,
                                RE,
                                (float) smooth(0.0, 0.3, (System.nanoTime() - stopNs) / 1.0E9),
                                RH);
                    }

                    o = RH;
                    float q = POSE[50];
                    float r = Math.min(1.0F, q / 3.0F) * 8.0F;
                    t -= o[2] * r;
                    m += q + r - o[5] * r;
                    n -= o[8] * r;
                    FLEX[0] = t;
                    FLEX[1] = m;
                    FLEX[2] = n;
                    System.arraycopy(o, 0, FLEX_R, 0, 9);
                }

                float u = t + o[1] + o[2] * 2.0F;
                float v = m + o[4] + o[5] * 2.0F;
                float s = n + o[7] + o[8] * 2.0F;
                double[] e = bl ? HAND_R : HAND_L;
                e[0] = -u / 16.0;
                e[1] = v / 16.0;
                e[2] = s / 16.0;
                e[3] = o[0];
                e[4] = -o[3];
                e[5] = -o[6];
                e[6] = -o[1];
                e[7] = o[4];
                e[8] = o[7];
                e[9] = -o[2];
                e[10] = o[5];
                e[11] = o[8];
            }
        }
    }

    private static void rot(float[] f, int i, float[] g) {
        float h = f[i];
        float j = f[i + 1];
        float k = f[i + 2];
        float l = f[i + 3];
        g[0] = 1.0F - 2.0F * (j * j + k * k);
        g[1] = 2.0F * (h * j - k * l);
        g[2] = 2.0F * (h * k + j * l);
        g[3] = 2.0F * (h * j + k * l);
        g[4] = 1.0F - 2.0F * (h * h + k * k);
        g[5] = 2.0F * (j * k - h * l);
        g[6] = 2.0F * (h * k - j * l);
        g[7] = 2.0F * (j * k + h * l);
        g[8] = 1.0F - 2.0F * (h * h + j * j);
    }

    private static void blendRot(float[] f, float[] g, float h, float[] i) {
        QA.setFromNormalized(MA.set(f[0], f[3], f[6], f[1], f[4], f[7], f[2], f[5], f[8]));
        QB.setFromNormalized(MA.set(g[0], g[3], g[6], g[1], g[4], g[7], g[2], g[5], g[8]));
        Matrix3f matrix3f = MA.set(QA.slerp(QB, h));
        i[0] = matrix3f.m00;
        i[1] = matrix3f.m10;
        i[2] = matrix3f.m20;
        i[3] = matrix3f.m01;
        i[4] = matrix3f.m11;
        i[5] = matrix3f.m21;
        i[6] = matrix3f.m02;
        i[7] = matrix3f.m12;
        i[8] = matrix3f.m22;
    }

    private static float beat(double d) {
        double e = d % 0.9;
        return (float) (0.92 + 0.2 * bump(e, 0.0, 0.28) + 0.12 * bump(e, 0.2, 0.5));
    }

    private static double bump(double d, double e, double f) {
        if (!(d <= e) && !(d >= f)) {
            double g = (d - e) / (f - e);
            return 16.0 * g * g * (1.0 - g) * (1.0 - g);
        } else {
            return 0.0;
        }
    }

    private static void loveParticles(Minecraft minecraft, LocalPlayer localPlayer) {
        int i = ++fxTicks;
        if (minecraft.level != null && i >= 14) {
            RandomSource randomSource = localPlayer.getRandom();
            int j = i % 18;
            if (j == 0 || j == 6 && randomSource.nextFloat() < 0.45F) {
                int k = j != 6 && !(randomSource.nextFloat() < 0.7F) ? lastSide : -lastSide;
                if (k == 0) {
                    k = 1;
                }

                lastSide = k;
                double d;
                double e;
                double f;
                if (firstPerson()) {
                    d =
                            Math.toRadians(localPlayer.getYRot())
                                    + k * (0.25 + randomSource.nextDouble() * 0.5);
                    e = (0.85 + randomSource.nextDouble() * 0.2) * scale;
                    f = (1.2 + randomSource.nextDouble() * 0.2) * scale;
                } else {
                    d =
                            Math.toRadians(yaw)
                                    + k * Math.toRadians(55.0 + randomSource.nextDouble() * 55.0);
                    e = (0.58 + randomSource.nextDouble() * 0.14) * scale;
                    f = (1.55 + randomSource.nextDouble() * 0.4) * scale;
                }

                minecraft.level.addParticle(
                        ParticleTypes.HEART,
                        localPlayer.getX() - Math.sin(d) * e,
                        localPlayer.getY() + f,
                        localPlayer.getZ() + Math.cos(d) * e,
                        0.0,
                        0.0,
                        0.0);
            }
        }
    }

    private static double smooth(double d, double e, double f) {
        double g = Math.max(0.0, Math.min(1.0, (f - d) / (e - d)));
        return g * g * (3.0 - 2.0 * g);
    }
}
