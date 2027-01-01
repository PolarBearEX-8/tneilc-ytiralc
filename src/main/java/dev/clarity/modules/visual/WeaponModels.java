package dev.clarity.modules.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.clarity.render.Shader;
import net.minecraft.tags.ItemTags;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;
import dev.clarity.Clarity;
import dev.clarity.WorldRenderEvent;
import dev.clarity.compat.Depth;
import dev.clarity.compat.Swings;
import dev.clarity.modules.ModuleBase;
import dev.clarity.render.EnvProbe;
import dev.clarity.render.PoseCapture;
import dev.clarity.render.ShaderWarmup;
import dev.clarity.render.light.LightBus;
import dev.clarity.render.sky.SkyShaderRenderer;
import dev.clarity.render.worldfx.CosmeticRender;
import dev.clarity.render.worldfx.GoreFx;
import dev.clarity.render.worldfx.GoreSim;
import dev.clarity.render.worldfx.PuppetRig;
import dev.clarity.render.worldfx.WeaponMesh;
import dev.clarity.render.worldfx.WeaponView;
import dev.clarity.render.worldfx.WorldFx;
import dev.clarity.util.ClarityRenderUtils;
import dev.clarity.util.ClaritySounds;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class WeaponModels extends ModuleBase {
    public static WeaponModels INSTANCE;
    private final WorldRenderEvent.Listener renderListener = (poseStack, f) -> this.render(f);
    private boolean listening;
    private static final float[] ARMS = new float[6];
    private long last = 0L;
    private Runnable kHandDraw;
    private final WeaponView.FirstPerson kfp = new WeaponView.FirstPerson();
    private final WeaponView.FirstPerson kfpOff = new WeaponView.FirstPerson();
    private boolean kSwinging;
    private boolean shootOff;
    private String lastModel = "";
    private long shotAt;
    private float shotSeed;
    private int kSwingTime;
    private boolean karLogged;
    private boolean kHave;
    private float kLastYaw;
    private float kLastPitch;
    private double kFpOffFor;
    private double kYawF;
    private double kPitchF;

    public WeaponModels() {
        super("Weapon Models", "Visual");
        INSTANCE = this;
        if (this.isEnabled()) {
            this.listen(true);
        }
    }

    @Override
    public void onEnable() {
        this.listen(true);
    }

    @Override
    public void onDisable() {
        this.listen(false);
        this.hideKarambit();
    }

    private void listen(boolean bl) {
        if (bl != this.listening) {
            this.listening = bl;
            if (bl) {
                WorldRenderEvent.register(this.renderListener);
            } else {
                WorldRenderEvent.unregister(this.renderListener);
            }
        }
    }

    public static boolean swinging() {
        WeaponModels weaponModels = INSTANCE;
        return weaponModels != null
                && weaponModels.isEnabled()
                && (weaponModels.kfp.moving() || weaponModels.kfpOff.moving());
    }

    public static boolean active() {
        return INSTANCE != null && INSTANCE.isEnabled();
    }

    public static String inspectFor(ItemStack itemStack) {
        WeaponModels weaponModels = INSTANCE;
        if (weaponModels != null
                && weaponModels.isEnabled()
                && (Boolean) weaponModels.getSetting("First Person", true)
                && weaponModels.replaces(itemStack)) {
            return switch (weaponModels.model()) {
                case "Karambit" ->
                        "Karambit";
                case "Butterfly Knife" ->
                        "Butterfly";
                case "Pistol" ->
                        "Twirl";
                default -> null;
            };
        } else {
            return null;
        }
    }

    private String model() {
        return (String) this.getSetting("Model", "Karambit");
    }

    private boolean fullbright() {
        return (Boolean) this.getSetting("Fullbright", false);
    }

    private boolean gun() {
        return "Pistol".equals(this.model());
    }

    private WeaponMesh mesh() {
        return switch (this.model()) {
            case "Butterfly Knife" ->
                    WeaponMesh.BUTTERFLY;
            case "Roblox Knife" ->
                    WeaponMesh.ROBLOX;
            case "Pistol" ->
                    WeaponMesh.PISTOL;
            default -> WeaponMesh.KARAMBIT;
        };
    }

    private WeaponView.Hold hold() {
        return switch (this.model()) {
            case "Butterfly Knife" ->
                    WeaponView.BUTTERFLY;
            case "Roblox Knife" ->
                    WeaponView.ROBLOX;
            case "Pistol" ->
                    this.twoHanded() ? WeaponView.PISTOL_DUAL : WeaponView.PISTOL;
            default -> WeaponView.KARAMBIT;
        };
    }

    public boolean replaces(ItemStack itemStack) {
        if (itemStack != null
                && !itemStack.isEmpty()
                && !TotemDolls.handles(itemStack)
                && !GothicArms.handles(itemStack)) {
            String string = (String) this.getSetting("Replace", "Swords & Axes");

            String string1;
            try {
                string1 = BuiltInRegistries.ITEM.getKey(itemStack.getItem()).getPath();
            } catch (Throwable throwable1) {
                string1 = String.valueOf(itemStack.getItem()).toLowerCase(Locale.ROOT);
            }

            boolean bl = string1.endsWith("_sword");

            try {
                bl |= itemStack.is(ItemTags.SWORDS);
            } catch (Throwable throwable) {
            }

            boolean bl1 = string1.endsWith("_axe") && !string1.endsWith("pickaxe");

            return switch (string) {
                case "Swords" -> bl;
                case "Any Weapon" ->
                        bl
                                || bl1
                                || string1.equals("mace")
                                || string1.equals("trident")
                                || string1.endsWith("_spear");
                case "Everything" ->
                        true;
                default -> bl || bl1;
            };
        } else {
            return false;
        }
    }

    public static boolean hidesFirstPerson(
            AbstractClientPlayer abstractClientPlayer, InteractionHand interactionHand) {
        WeaponModels weaponModels = INSTANCE;
        if (weaponModels != null
                && weaponModels.isEnabled()
                && abstractClientPlayer != null
                && (Boolean) weaponModels.getSetting("First Person", true)) {
            try {
                return weaponModels.replaces(abstractClientPlayer.getMainHandItem());
            } catch (Throwable throwable) {
                return false;
            }
        } else {
            return false;
        }
    }

    public static boolean hidesThirdPerson(Object object) {
        WeaponModels weaponModels = INSTANCE;
        return weaponModels != null
                        && weaponModels.isEnabled()
                        && weaponModels.getSetting("Third Person", true)
                ? PoseCapture.entityOf(object) instanceof LivingEntity livingEntity
                        && weaponModels.shownOn(livingEntity)
                : false;
    }

    private boolean shownOn(LivingEntity livingEntity) {
        if (!(livingEntity instanceof Player)) {
            return false;
        } else {
            Minecraft minecraft = Minecraft.getInstance();
            if (livingEntity != minecraft.player && !(Boolean) this.getSetting("Others", false)) {
                return false;
            } else {
                return !livingEntity.isInvisible() && !livingEntity.isSleeping()
                        ? this.replaces(livingEntity.getMainHandItem())
                        : false;
            }
        }
    }

    public static void pose(HumanoidModel humanoidModel, Object object) {
        if (!GothicArms.pose(humanoidModel, object)) {
            if (INSTANCE != null && INSTANCE.isEnabled()) {
                if (PoseCapture.entityOf(object) instanceof LivingEntity livingEntity) {
                    ModelPart modelPart = humanoidModel.rightArm;
                    ModelPart modelPart1 = humanoidModel.leftArm;
                    float[] f = ARMS;
                    f[0] = modelPart.xRot;
                    f[1] = modelPart.yRot;
                    f[2] = modelPart.zRot;
                    f[3] = modelPart1.xRot;
                    f[4] = modelPart1.yRot;
                    f[5] = modelPart1.zRot;
                    if (arms(livingEntity, humanoidModel.head.xRot, humanoidModel.head.yRot, f)) {
                        modelPart.xRot = f[0];
                        modelPart.yRot = f[1];
                        modelPart.zRot = f[2];
                        modelPart1.xRot = f[3];
                        modelPart1.yRot = f[4];
                        modelPart1.zRot = f[5];
                    }
                }
            }
        }
    }

    static boolean arms(LivingEntity livingEntity, float f, float g, float[] h) {
        if (GothicArms.arms(livingEntity, f, g, h)) {
            return true;
        }

        WeaponModels weaponModels = INSTANCE;
        if (weaponModels == null
                || !weaponModels.isEnabled()
                || !(Boolean) weaponModels.getSetting("Third Person", true)) {
            return false;
        }

        if (!weaponModels.shownOn(livingEntity)) {
            return false;
        }

        if (!livingEntity.isUsingItem()
                && !livingEntity.isPassenger()
                && !livingEntity.isSwimming()
                && !livingEntity.isFallFlying()) {
            float i = 0.0F;

            try {
                i =
                        livingEntity.getSwingAnimation(
                                Minecraft.getInstance()
                                        .getDeltaTracker()
                                        .getGameTimeDeltaPartialTick(false));
            } catch (Throwable throwable) {
            }

            float j =
                    weaponModels.gun()
                            ? 1.0F
                            : 1.0F - (float) Math.sin(Math.max(0.0F, Math.min(1.0F, i)) * Math.PI);
            boolean bl =
                    !(livingEntity instanceof Player player
                            && player.getMainArm() != HumanoidArm.RIGHT);
            int n = bl ? 0 : 3;
            int k = 3 - n;
            float l = bl ? 1.0F : -1.0F;
            float m = -1.5708F;
            boolean bl1 = weaponModels.twoHanded();
            if (weaponModels.gun()) {
                mix(h, n, m + f, g - (bl1 ? -0.04F : 0.1F) * l, 0.0F, j);
                mix(h, k, m + f, g + (bl1 ? -0.04F : 0.5F) * l, 0.0F, j);
            } else if ("Roblox Knife".equals(weaponModels.model())) {
                mix(h, n, m, 0.0F, 0.0F, j);
                if (bl1) {
                    mix(h, k, m, 0.0F, 0.0F, j);
                }
            } else {
                mix(h, n, -0.7F + h[n] * 0.3F, -0.2F * l, 0.05F * l, j);
                if (bl1) {
                    mix(h, k, -0.7F + h[k] * 0.3F, 0.2F * l, -0.05F * l, j);
                }
            }

            return true;
        } else {
            return false;
        }
    }

    private static void mix(float[] f, int i, float g, float h, float j, float k) {
        f[i] += (g - f[i]) * k;
        f[i + 1] = f[i + 1] + (h - f[i + 1]) * k;
        f[i + 2] = f[i + 2] + (j - f[i + 2]) * k;
    }

    private void render(float f) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.player != null) {
            long l = System.nanoTime();
            double d = this.last == 0L ? 0.016 : Math.min(0.05, (l - this.last) / 1.0E9);
            this.last = l;
            float[] g = new float[3];
            float[] h = new float[3];
            float[] i = new float[3];
            WorldFx.axes(g, h, i);
            Vec3 vec3 = ClarityRenderUtils.getCameraPos();
            double[] e = new double[] {vec3.x, vec3.y, vec3.z};
            float[] j = CosmeticRender.sun();
            float k = CosmeticRender.day();
            float m = (float) (l / 1.0E9 % 3600.0);
            LocalPlayer localPlayer = minecraft.player;
            boolean bl = false;

            try {
                bl = GoreFx.cameraActive();
            } catch (Throwable throwable) {
            }

            boolean bl1 =
                    (Boolean) this.getSetting("First Person", true)
                            && minecraft.options.getCameraType().isFirstPerson()
                            && !bl
                            && !Emotes.hidesHand()
                            && minecraft.getCameraEntity() == localPlayer
                            && !Freecam.isActive()
                            && this.replaces(localPlayer.getMainHandItem())
                            && !localPlayer.isSpectator();

            try {
                this.renderKarambit(f, d, l, e, g, h, i, j, k, m, bl1, bl, localPlayer);
            } catch (Throwable throwable1) {
                if (!this.karLogged) {
                    this.karLogged = true;
                    Clarity.LOGGER.warn("[Clarity] karambit render failed", throwable1);
                }
            }
        }
    }

    public static void runHandLayer() {
        WeaponModels weaponModels = INSTANCE;
        if (weaponModels != null) {
            Runnable runnable = weaponModels.kHandDraw;
            weaponModels.kHandDraw = null;
            if (runnable != null && weaponModels.isEnabled()) {
                try {
                    runnable.run();
                } catch (Throwable throwable) {
                    if (!weaponModels.karLogged) {
                        weaponModels.karLogged = true;
                        Clarity.LOGGER.warn("[Clarity] karambit hand layer failed", throwable);
                    }
                }
            }
        }
    }

    private void hideKarambit() {
        this.kfp.hide();
        this.kfpOff.hide();
    }

    private boolean twoHanded() {
        return (Boolean) this.getSetting("Two Handed", false);
    }

    private void updateKarambit(
            WeaponView.FirstPerson firstPerson,
            boolean bl,
            float f,
            boolean bl1,
            double d,
            double e,
            double g,
            double h) {
        firstPerson.hold = this.hold();
        firstPerson.inspect = bl1 ? null : Inspect.values();
        firstPerson.spinT = bl1 && !firstPerson.hold.folding ? Inspect.inspectProgress() : -1.0;
        firstPerson.rate = Math.max(0.5, Math.min(3.0F, Inspect.inspectRate()));
        firstPerson.foldT = bl1 && firstPerson.hold.folding ? Inspect.inspectProgress() : -1.0;
        firstPerson.swayAmount = Math.max(0.0F, (Float) this.getSetting("Sway", 1.0F));
        firstPerson.swingSpeed = Math.max(0.1F, (Float) this.getSetting("Swing Speed", 1.0F));
        firstPerson.userScale = f;
        firstPerson.leftHanded = bl;
        firstPerson.paired = this.twoHanded();
        firstPerson.update(d, bl ? -e : e, g, h);
    }

    private static float[] mat(WeaponView.Xf xf) {
        return new float[] {
            (float) xf.x[0],
            (float) xf.x[1],
            (float) xf.x[2],
            0.0F,
            (float) xf.y[0],
            (float) xf.y[1],
            (float) xf.y[2],
            0.0F,
            (float) xf.z[0],
            (float) xf.z[1],
            (float) xf.z[2],
            0.0F,
            (float) xf.o[0],
            (float) xf.o[1],
            (float) xf.o[2],
            1.0F
        };
    }

    private static double[] vw(float[] f, float[] g, float[] h, double[] d) {
        return new double[] {
            f[0] * d[0] + g[0] * d[1] + h[0] * d[2],
            f[1] * d[0] + g[1] * d[1] + h[1] * d[2],
            f[2] * d[0] + g[2] * d[1] + h[2] * d[2]
        };
    }

    private static double[] nrm(double[] d) {
        double e = Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]);
        return e < 1.0E-9
                ? new double[] {0.0, 1.0, 0.0}
                : new double[] {d[0] / e, d[1] / e, d[2] / e};
    }

    private static double[] crs(double[] d, double[] e) {
        return new double[] {
            d[1] * e[2] - d[2] * e[1], d[2] * e[0] - d[0] * e[2], d[0] * e[1] - d[1] * e[0]
        };
    }

    private void renderKarambit(
            float f,
            double d,
            long l,
            double[] e,
            float[] g,
            float[] h,
            float[] i,
            float[] j,
            float k,
            float m,
            boolean bl,
            boolean bl1,
            AbstractClientPlayer abstractClientPlayer) {
        Minecraft minecraft = Minecraft.getInstance();
        WeaponMesh weaponMesh = this.mesh();
        boolean bl2 = weaponMesh == WeaponMesh.BUTTERFLY;
        if (weaponMesh.ready()
                && (!this.gun() || WeaponMesh.SLIDE.ready())
                && (!bl2 || WeaponMesh.BLADE.ready() & WeaponMesh.HANDLE.ready())) {
            if (!this.model().equals(this.lastModel)) {
                this.lastModel = this.model();
                this.hideKarambit();
            }

            boolean bl3 = this.gun();
            boolean bl4 = this.fullbright();
            float n = 1.0F;

            try {
                n =
                        Math.max(
                                0.15F,
                                minecraft.level.getMaxLocalRawBrightness(
                                                BlockPos.containing(e[0], e[1], e[2]))
                                        / 15.0F);
            } catch (Throwable throwable1) {
            }

            float o = n;
            float p = Math.max(0.3F, Math.min(2.5F, (Float) this.getSetting("Scale", 1.0F)));
            float q = Math.max(0.0F, Math.min(2.0F, (Float) this.getSetting("Shine", 1.0F)));
            boolean bl5 = (Boolean) this.getSetting("Natural Colors", true);
            float[] r =
                    CosmeticRender.rgb(
                            ThemeColors.flashRgb(this.getSetting("Color", "theme"), 10390783));
            double s = 1.0;

            try {
                Matrix4f matrix4f = new Matrix4f();
                if (SkyShaderRenderer.projection(matrix4f) && matrix4f.m11() > 0.2F) {
                    s = Math.max(0.4, Math.min(4.0, 1.4281 / matrix4f.m11()));
                }
            } catch (Throwable throwable) {
            }

            double be = s;
            boolean bl6 =
                    abstractClientPlayer.isSwinging()
                            && (!this.kSwinging
                                    || Swings.time(abstractClientPlayer) < this.kSwingTime);
            this.kSwinging = abstractClientPlayer.isSwinging();
            this.kSwingTime = Swings.time(abstractClientPlayer);
            boolean bl7 =
                    bl6
                            && bl3
                            && this.replaces(abstractClientPlayer.getMainHandItem())
                            && !abstractClientPlayer.isSpectator()
                            && !bl1;
            if (bl7) {
                this.shootOff = this.twoHanded() && !this.shootOff;
                this.shotAt = l;
                this.shotSeed = (float) Math.random();
                this.gunshot(minecraft);
            }

            boolean bl8 = this.shootOff;
            if (bl) {
                this.kFpOffFor = 0.0;
            } else {
                this.kFpOffFor += d;
            }

            boolean bl9 =
                    bl
                            || this.kfp.visible
                                    && this.kFpOffFor < 0.15
                                    && !bl1
                                    && minecraft.options.getCameraType().isFirstPerson();
            if (bl9) {
                float t = abstractClientPlayer.getViewYRot(f);
                float u = abstractClientPlayer.getViewXRot(f);
                double v = 0.0;
                double w = 0.0;
                if (this.kHave && d > 1.0E-4) {
                    double y = Math.max(d, 0.004166666666666667);
                    v = Math.toRadians(Mth.wrapDegrees(t - this.kLastYaw)) / y;
                    w = Math.toRadians(this.kLastPitch - u) / y;
                }

                this.kLastYaw = t;
                this.kLastPitch = u;
                this.kHave = true;
                double bi = 1.0 - Math.exp(-d * 14.0);
                this.kYawF = this.kYawF + (v - this.kYawF) * bi;
                this.kPitchF = this.kPitchF + (w - this.kPitchF) * bi;
                Vec3 vec3 = abstractClientPlayer.getDeltaMovement();
                double ba = vec3.y * 20.0;
                boolean bl10 = this.twoHanded();
                if (bl6) {
                    if (!bl3) {
                        this.kfp.slash();
                        if (bl10) {
                            this.kfpOff.slash();
                            this.kfpOff.crossUnder(this.kfp);
                        }
                    } else {
                        (bl8 && bl10 ? this.kfpOff : this.kfp).slash();
                    }
                }

                boolean bl11 =
                        weaponMesh == WeaponMesh.BUTTERFLY && "Butterfly".equals(Inspect.animation());
                boolean bl12 =
                        bl11
                                || weaponMesh == WeaponMesh.KARAMBIT
                                        && "Karambit".equals(Inspect.animation());
                boolean bl13 = abstractClientPlayer.getMainArm() == HumanoidArm.LEFT;
                this.updateKarambit(this.kfp, bl13, p, bl12, d, v, w, ba);
                if (bl10) {
                    this.updateKarambit(this.kfpOff, !bl13, p, bl12, d, v, w, ba);
                } else if (this.kfpOff.visible) {
                    this.kfpOff.hide();
                }
            } else {
                if (this.kfp.visible) {
                    this.hideKarambit();
                }

                this.kHave = false;
                this.kYawF = 0.0;
                this.kPitchF = 0.0;
            }

            Consumer<Shader> consumer =
                    shader -> {
                        shader.setUniform1i("uTex", 0);
                        shader.setUniform3f("uSun", j[0], j[1], j[2]);
                        shader.setUniform1f("uDay", 1.0F);
                        shader.setUniform1f("uLight", 1.0F);
                        shader.setUniform1f("uTime", m);
                        shader.setUniform3f("uBlood", 0.5F, 0.03F, 0.04F);
                        shader.setUniform3f("uGlow", 0.6F, 0.55F, 1.0F);
                        shader.setUniform1f("uOpacity", 1.0F);
                        shader.setUniform1f("uStainFade", 0.0F);
                        shader.setUniform1f("uGlowAmt", 0.0F);
                    };
            EnvProbe.ensure();
            int bf = EnvProbe.texture();
            int bg = EnvProbe.sampler();
            Function<Float, Consumer<Shader>> function =
                    float1 ->
                            shader -> {
                                shader.setUniform1i("uTex", 0);
                                shader.setUniform3f("uSun", j[0], j[1], j[2]);
                                shader.setUniform1f("uDay", k);
                                shader.setUniform1f("uLight", o);
                                shader.setUniform1f("uStudio", float1);
                                shader.setUniform1f("uShine", q);
                                shader.setUniform1f("uFull", bl4 ? 1.0F : 0.0F);
                                shader.setUniform1f(
                                        "uMetal",
                                        weaponMesh == WeaponMesh.KARAMBIT
                                                ? 1.0F
                                                : (weaponMesh == WeaponMesh.PISTOL ? 0.1F : 0.3F));
                                shader.setUniform1f("uOpacity", 1.0F);
                                shader.setUniform3f("uTint", r[0], r[1], r[2]);
                                shader.setUniform1f("uTintAmt", bl5 ? 0.0F : 1.0F);
                                EnvProbe.touch();
                                shader.setUniform1i("uEnv", 1);
                                shader.setUniform1f("uEnvOn", bf != 0 ? 1.0F : 0.0F);
                            };
            this.kHandDraw = null;
            if (bl9 && this.kfp.visible) {
                float[] bh = (float[]) g.clone();
                float[] x = (float[]) h.clone();
                float[] bj = (float[]) i.clone();
                double[] z = (double[]) e.clone();
                WeaponView.FirstPerson[] firstPersons =
                        this.kfpOff.visible
                                ? new WeaponView.FirstPerson[] {this.kfp, this.kfpOff}
                                : new WeaponView.FirstPerson[] {this.kfp};
                this.kHandDraw =
                        () -> {
                            int bv = 0;

                            try {
                                bv = GoreFx.skinOf(abstractClientPlayer);
                            } catch (Throwable throwable2) {
                            }

                            Depth.handRange();

                            try {
                                if (bv != 0 && (Boolean) this.getSetting("Arms", true)) {
                                    boolean bl18 = GoreFx.slimOf(abstractClientPlayer);
                                    WorldFx.begin();

                                    for (WeaponView.FirstPerson firstPerson1 : firstPersons) {
                                        if (firstPerson1.fist2 != null) {
                                            this.emitKarambitArm(
                                                    z,
                                                    bh,
                                                    x,
                                                    bj,
                                                    new double[] {
                                                        firstPerson1.shoulder2[0] * be,
                                                        firstPerson1.shoulder2[1] * be,
                                                        firstPerson1.shoulder2[2]
                                                    },
                                                    new double[] {
                                                        firstPerson1.fist2[0] * be,
                                                        firstPerson1.fist2[1] * be,
                                                        firstPerson1.fist2[2]
                                                    },
                                                    !firstPerson1.leftHanded,
                                                    PuppetRig.tex(bl18),
                                                    bl18,
                                                    be * 0.72,
                                                    firstPerson1.hold.longArms,
                                                    WorldFx::vertex);
                                        }

                                        this.emitKarambitArm(
                                                z,
                                                bh,
                                                x,
                                                bj,
                                                new double[] {
                                                    firstPerson1.shoulder[0] * be,
                                                    firstPerson1.shoulder[1] * be,
                                                    firstPerson1.shoulder[2]
                                                },
                                                new double[] {
                                                    firstPerson1.fist[0] * be,
                                                    firstPerson1.fist[1] * be,
                                                    firstPerson1.fist[2]
                                                },
                                                firstPerson1.leftHanded,
                                                PuppetRig.tex(bl18),
                                                bl18,
                                                be * 0.72,
                                                firstPerson1.hold.longArms,
                                                WorldFx::vertex);
                                    }

                                    WorldFx.flushTextured(
                                            "gore", false, true, bv, true, consumer);
                                }

                                for (WeaponView.FirstPerson firstPerson2 : firstPersons) {
                                    WeaponView.Xf xf2 = rel(squash(firstPerson2.xf, be), bh, x, bj);
                                    draw(
                                            weaponMesh,
                                            mat(xf2),
                                            bf,
                                            bg,
                                            function.apply(1.0F));
                                    if (bl2) {
                                        draw(
                                                WeaponMesh.BLADE,
                                                mat(
                                                        rel(
                                                                squash(firstPerson2.blade(), be),
                                                                bh,
                                                                x,
                                                                bj)),
                                                bf,
                                                bg,
                                                function.apply(1.0F));
                                        draw(
                                                WeaponMesh.HANDLE,
                                                mat(
                                                        rel(
                                                                squash(firstPerson2.handle(), be),
                                                                bh,
                                                                x,
                                                                bj)),
                                                bf,
                                                bg,
                                                function.apply(1.0F));
                                    }

                                    if (bl3) {
                                        double bw = firstPerson2.slide();
                                        WeaponView.Xf xf1 = new WeaponView.Xf();
                                        xf1.x = xf2.x;
                                        xf1.y = xf2.y;
                                        xf1.z = xf2.z;
                                        xf1.o = xf2.apply(new double[] {0.0, 0.0, bw});
                                        draw(
                                                WeaponMesh.SLIDE,
                                                mat(xf1),
                                                bf,
                                                bg,
                                                function.apply(1.0F));
                                        this.flash(
                                                firstPerson2.hold,
                                                xf2,
                                                (float) firstPerson2.userScale * 0.54F,
                                                firstPerson2.sinceShot,
                                                bh,
                                                x,
                                                bj);
                                    }
                                }
                            } finally {
                                Depth.fullRange();
                            }
                        };
            }

            if (bl7 && bl9) {
                WeaponView.FirstPerson firstPerson =
                        bl8 && this.kfpOff.visible ? this.kfpOff : this.kfp;
                this.light(
                        vw(
                                g,
                                h,
                                i,
                                squash(firstPerson.xf, be).apply(firstPerson.hold.muzzlePoint())),
                        e);
            }

            if ((Boolean) this.getSetting("Third Person", true)) {
                for (AbstractClientPlayer abstractClientPlayer1 : minecraft.level.players()) {
                    if (this.shownOn(abstractClientPlayer1)
                            && (!bl9 || abstractClientPlayer1 != abstractClientPlayer)
                            && (!bl1 || abstractClientPlayer1 != abstractClientPlayer)
                            && !Emotes.hidesHeldItems(abstractClientPlayer1)) {
                        double bk = abstractClientPlayer1.getX() - e[0];
                        double bm = abstractClientPlayer1.getY() - e[1];
                        double bb = abstractClientPlayer1.getZ() - e[2];
                        if (!(bk * bk + bm * bm + bb * bb > 4096.0)) {
                            boolean bl14 = abstractClientPlayer1.getMainArm() == HumanoidArm.RIGHT;

                            for (int bn = this.twoHanded() ? 2 : 1; bn > 0; bn--) {
                                boolean bl15 = bn == 1 == bl14;
                                double[] bc = new double[12];
                                if (PoseCapture.hand(abstractClientPlayer1, bl15, bc)) {
                                    WeaponView.Hold hold = this.hold();
                                    WeaponView.Xf xf =
                                            WeaponView.hand(
                                                    hold,
                                                    new double[] {bc[0], bc[1], bc[2]},
                                                    new double[] {bc[3], bc[4], bc[5]},
                                                    new double[] {bc[6], bc[7], bc[8]},
                                                    new double[] {bc[9], bc[10], bc[11]},
                                                    bl15,
                                                    p);
                                    xf.o =
                                            new double[] {
                                                xf.o[0] - e[0], xf.o[1] - e[1], xf.o[2] - e[2]
                                            };
                                    draw(
                                            weaponMesh,
                                            mat(xf),
                                            bf,
                                            bg,
                                            function.apply(0.0F));
                                    if (bl2) {
                                        draw(
                                                WeaponMesh.BLADE,
                                                mat(xf),
                                                bf,
                                                bg,
                                                function.apply(0.0F));
                                        draw(
                                                WeaponMesh.HANDLE,
                                                mat(xf),
                                                bf,
                                                bg,
                                                function.apply(0.0F));
                                    }

                                    if (bl3) {
                                        draw(
                                                WeaponMesh.SLIDE,
                                                mat(xf),
                                                bf,
                                                bg,
                                                function.apply(0.0F));
                                        if (abstractClientPlayer1 == abstractClientPlayer
                                                && bn == 1 != (bl8 && this.twoHanded())) {
                                            double bd = (l - this.shotAt) / 1.0E9;
                                            this.flash(hold, xf, p * 0.62F, bd, g, h, i);
                                            if (bl7) {
                                                this.light(xf.apply(hold.muzzlePoint()), e);
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private static void draw(WeaponMesh weaponMesh, float[] f, int i, int j, Consumer<Shader> consumer) {
        WorldFx.drawMesh(
                "karambit",
                weaponMesh.vao(),
                weaponMesh.count(),
                weaponMesh.texture(),
                weaponMesh.sampler(),
                i,
                j,
                true,
                consumer.andThen(shader -> shader.setUniformMatrix4f("uModel", f)));
    }

    private float[] flashColor() {
        return CosmeticRender.rgb(
                ThemeColors.flashRgb(this.getSetting("Flash Color", "#FFB347"), 16757575));
    }

    private void flash(
            WeaponView.Hold hold,
            WeaponView.Xf xf,
            float f,
            double d,
            float[] g,
            float[] h,
            float[] i) {
        double e = 0.062;
        if (!(d >= 0.062) && (Boolean) this.getSetting("Muzzle Flash", true)) {
            double[] j = xf.apply(hold.muzzlePoint());
            double[] k = nrm(xf.z);
            float l = (float) (d / 0.062);
            float m = f * (Float) this.getSetting("Flash Size", 1.0F) * (0.75F + 0.5F * l);
            float n = 1.0F - l * l;
            float[] o = this.flashColor();
            WorldFx.begin();
            double[] p = new double[] {g[0], g[1], g[2]};
            double[] q = new double[] {h[0], h[1], h[2]};
            plate(
                    new double[] {
                        j[0] + k[0] * m * 0.12, j[1] + k[1] * m * 0.12, j[2] + k[2] * m * 0.12
                    },
                    p,
                    q,
                    m,
                    o,
                    n,
                    l,
                    0.0F);
            double[] r = nrm(j);
            double s = k[0] * r[0] + k[1] * r[1] + k[2] * r[2];
            double[] t = nrm(crs(k, new double[] {i[0], i[1], i[2]}));
            plate(
                    new double[] {
                        j[0] + k[0] * m * 0.62, j[1] + k[1] * m * 0.62, j[2] + k[2] * m * 0.62
                    },
                    k,
                    t,
                    m * 0.8F,
                    o,
                    n * (float) Math.min(1.0, 2.2 * Math.sqrt(Math.max(0.0, 1.0 - s * s))),
                    l,
                    1.0F);
            WorldFx.flush(
                    "muzzle", false, shader -> shader.setUniform1f("uSeed", this.shotSeed * 37.0F));
        }
    }

    private static void plate(
            double[] d, double[] e, double[] f, float g, float[] h, float i, float j, float k) {
        float[][] l =
                new float[][] {
                    {-1.0F, -1.0F},
                    {1.0F, -1.0F},
                    {1.0F, 1.0F},
                    {-1.0F, -1.0F},
                    {1.0F, 1.0F},
                    {-1.0F, 1.0F}
                };

        for (float[] m : l) {
            WorldFx.vertex(
                    (float) (d[0] + (e[0] * m[0] + f[0] * m[1]) * g),
                    (float) (d[1] + (e[1] * m[0] + f[1] * m[1]) * g),
                    (float) (d[2] + (e[2] * m[0] + f[2] * m[1]) * g),
                    m[0],
                    m[1],
                    h[0],
                    h[1],
                    h[2],
                    i,
                    j,
                    k);
        }
    }

    private void light(double[] d, double[] e) {
        if ((Boolean) this.getSetting("Muzzle Flash", true) && (Boolean) this.getSetting("Flash Light", true)) {
            float[] f = this.flashColor();
            LightBus.emit(6, d[0] + e[0], d[1] + e[1], d[2] + e[2], f);
        }
    }

    private void gunshot(Minecraft minecraft) {
        float f = Math.max(0.0F, Math.min(1.0F, (Float) this.getSetting("Gunshot Volume", 0.5F)));
        if (!(f < 0.01F)) {
            float g = 0.96F + (float) Math.random() * 0.08F;
            minecraft.execute(
                    () -> {
                        try {
                            minecraft
                                    .getSoundManager()
                                    .play(
                                            SimpleSoundInstance.forUI(
                                                    Holder.direct(ClaritySounds.raw("weapon.gunshot")),
                                                    g,
                                                    f));
                        } catch (Throwable throwable) {
                        }
                    });
        }
    }

    private static WeaponView.Xf squash(WeaponView.Xf xf, double d) {
        WeaponView.Xf xf1 = new WeaponView.Xf();
        xf1.x = new double[] {xf.x[0] * d, xf.x[1] * d, xf.x[2]};
        xf1.y = new double[] {xf.y[0] * d, xf.y[1] * d, xf.y[2]};
        xf1.z = new double[] {xf.z[0] * d, xf.z[1] * d, xf.z[2]};
        xf1.o = new double[] {xf.o[0] * d, xf.o[1] * d, xf.o[2]};
        return xf1;
    }

    private static WeaponView.Xf rel(WeaponView.Xf xf, float[] f, float[] g, float[] h) {
        WeaponView.Xf xf1 = new WeaponView.Xf();
        xf1.x = vw(f, g, h, xf.x);
        xf1.y = vw(f, g, h, xf.y);
        xf1.z = vw(f, g, h, xf.z);
        xf1.o = vw(f, g, h, xf.o);
        return xf1;
    }

    private void emitKarambitArm(
            double[] d,
            float[] f,
            float[] g,
            float[] h,
            double[] e,
            double[] i,
            boolean bl,
            int[][] j,
            boolean bl1,
            double k,
            boolean bl2,
            GoreSim.Sink sink) {
        double[] l = new double[] {i[0] - e[0], i[1] - e[1], i[2] - e[2]};
        double[] m = nrm(l);
        double[] n = new double[] {0.0, -1.0, 0.15};
        double o = n[0] * m[0] + n[1] * m[1] + n[2] * m[2];
        double[] p = nrm(new double[] {n[0] - m[0] * o, n[1] - m[1] * o, n[2] - m[2] * o});
        double[] q = vw(f, g, h, m);
        double[] r = vw(f, g, h, p);
        double[] s = nrm(crs(q, r));
        double[] t = vw(f, g, h, i);
        t = new double[] {d[0] + t[0], d[1] + t[1], d[2] + t[2]};
        double u = 0.05859375 * k;
        double v = bl1 ? 1.5 : 2.0;
        double w = bl2 ? 10.5 : 6.0;
        double[] x =
                new double[] {
                    t[0] - q[0] * (w - 2.0) * u,
                    t[1] - q[1] * (w - 2.0) * u,
                    t[2] - q[2] * (w - 2.0) * u
                };
        PuppetRig.Box box = new PuppetRig.Box(x, s, q, r, new double[] {v * u, w * u, 2.0 * u});
        PuppetRig.emitPart(box, bl ? 3 : 2, j, d[0], d[1], d[2], 1.0, false, sink);
    }

    @Override
    public void warmup(ShaderWarmup.Plan plan) {
        plan.flush("gore", false, true);
        plan.task(this.mesh()::ready);
        if (this.mesh() == WeaponMesh.BUTTERFLY) {
            plan.task(WeaponMesh.BLADE::ready);
            plan.task(WeaponMesh.HANDLE::ready);
        }

        if (this.gun()) {
            plan.task(WeaponMesh.SLIDE::ready);
            plan.flush("muzzle", false, false);
        }

        plan.program("worldfx", "karambit");
    }
}
