package dev.clarity.modules.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.IntSupplier;
import dev.clarity.Clarity;
import dev.clarity.WorldRenderEvent;
import dev.clarity.compat.GLFW;
import dev.clarity.compat.Nums;
import dev.clarity.keybind.KeybindHandler;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.visual.playermodel.ImportedModel;
import dev.clarity.modules.visual.playermodel.ImportedModelRenderer;
import dev.clarity.nvg.CarScreens;
import dev.clarity.render.car.CarModel;
import dev.clarity.render.car.CarRenderer;
import dev.clarity.render.gothic.GothicRide;
import dev.clarity.render.worldfx.CosmeticRender;
import dev.clarity.util.ClarityRenderUtils;
import dev.clarity.util.ThemeColors;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

public class Cars extends ModuleBase {
    public static Cars INSTANCE;
    private static final float RECLINE = 0.38F;
    private static final float HIP = 0.703125F;
    private final WorldRenderEvent.Listener renderListener = this::onWorldRender;
    private boolean listenerRegistered = false;
    private static volatile Cars.Mode mode = Cars.Mode.PARKED;
    private double carX;
    private double carY;
    private double carZ;
    private float carYaw;
    private boolean placed = false;
    private Object placedLevel;
    private double fromX;
    private double fromY;
    private double fromZ;
    private float fromYaw;
    private static volatile float sitT = 0.0F;
    private static volatile float hoodT = 0.0F;
    private float doorL = 0.0F;
    private float doorR = 0.0F;
    private float doorTarget = 0.0F;
    private boolean leftSeat = true;
    private double hoodFromX;
    private double hoodFromZ;
    private long hoodStart;
    private boolean carKeyWas = true;
    private boolean poseKeyWas = true;
    private long lastNanos = 0L;
    private double lastX;
    private double lastZ;
    private float lastYaw;
    private boolean seen = false;
    private float spin = 0.0F;
    private float steer = 0.0F;
    private float lamps = 0.0F;
    private float brake = 0.0F;
    private float speed = 0.0F;
    private float lastSpeed = 0.0F;
    private float rpm = 0.1F;
    private int gear = 1;
    private boolean reverse = false;
    private static volatile float wheelTurn = 0.0F;
    private final CarScreens.State screen = new CarScreens.State();
    private static final float[] GEAR_TOP =
            new float[] {0.0F, 32.0F, 58.0F, 88.0F, 122.0F, 160.0F, 205.0F, 260.0F};
    private static volatile Object seatedState;
    private static volatile Object hoodState;
    private static volatile float frameYaw;
    private static volatile double hoodWX;
    private static volatile double hoodWY;
    private static volatile double hoodWZ;
    private volatile ImportedModel custom;
    private volatile String customKey = "";
    private volatile String loadingKey = "";

    public static boolean fullbright() {
        return INSTANCE != null && (Boolean) INSTANCE.getSetting("Fullbright", false);
    }

    public Cars() {
        super("Cars", "Visual");
        INSTANCE = this;
        if (this.isEnabled()) {
            this.registerListener();
            CarRenderer.prebuild();
        }
    }

    @Override
    public void onEnable() {
        this.registerListener();
        CarRenderer.prebuild();
        this.seen = false;
        this.placed = false;
    }

    @Override
    public void onDisable() {
        this.unregisterListener();
        seatedState = null;
        hoodState = null;
        sitT = 0.0F;
        hoodT = 0.0F;
        mode = Cars.Mode.PARKED;
        this.placed = false;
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

    public static boolean gothic() {
        return INSTANCE != null
                && INSTANCE.isEnabled()
                && ((String) INSTANCE.getSetting("Style", "V12")).startsWith("Wraith");
    }

    public static boolean jet() {
        return gothic() && ((String) INSTANCE.getSetting("Style", "V12")).equals("Wraith Jet");
    }

    public static boolean startInside() {
        return INSTANCE != null && (Boolean) INSTANCE.getSetting("Start Inside", false);
    }

    private int style() {
        String string = (String) this.getSetting("Style", "V12");
        if ("Custom".equals(string)) {
            return -1;
        }

        for (int i = 0; i < CarModel.STYLES.length; i++) {
            if (CarModel.STYLES[i].equals(string)) {
                return i;
            }
        }

        return 0;
    }

    private float recline() {
        int i = this.style();
        return i < 0 ? 0.38F : CarRenderer.layout(i)[12];
    }

    private float seatHeight() {
        int i = this.style();
        return i < 0 ? 0.34F : CarRenderer.layout(i)[2];
    }

    private double seatX() {
        int i = this.style();
        return i < 0
                ? ((Float) this.getSetting("Seat Side", -0.4F)).floatValue()
                : CarRenderer.layout(i)[0];
    }

    private double seatZ() {
        int i = this.style();
        return i < 0
                ? ((Float) this.getSetting("Seat Forward", 0.0F)).floatValue()
                : CarRenderer.layout(i)[1];
    }

    public static boolean active() {
        Cars cars = INSTANCE;
        if (cars != null && cars.isEnabled()) {
            LocalPlayer localPlayer = Minecraft.getInstance().player;
            return localPlayer != null
                    && localPlayer.isAlive()
                    && !localPlayer.isPassenger()
                    && !localPlayer.isFallFlying()
                    && !localPlayer.isSwimming()
                    && !localPlayer.isSleeping()
                    && !localPlayer.isSpectator();
        } else {
            return false;
        }
    }

    private static boolean seated() {
        return active() && sitT > 0.001F;
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null && minecraft.player != null && minecraft.gui.screen() == null) {
            boolean bl = isBindDown(minecraft, (String) this.getSetting("Car Key", "G"));
            boolean bl1 = isBindDown(minecraft, (String) this.getSetting("Pose Key", "H"));
            if (gothic()) {
                if (bl && !this.carKeyWas) {
                    GothicRide.carKey(minecraft.player);
                }

                if (bl1 && !this.poseKeyWas) {
                    GothicRide.poseKey();
                }

                this.carKeyWas = bl;
                this.poseKeyWas = bl1;
            } else {
                if (bl && !this.carKeyWas) {
                    this.onCarKey(minecraft.player);
                }

                if (bl1 && !this.poseKeyWas) {
                    this.onPoseKey(minecraft.player);
                }

                this.carKeyWas = bl;
                this.poseKeyWas = bl1;
            }
        } else {
            this.carKeyWas = this.poseKeyWas = true;
        }
    }

    private static boolean isBindDown(Minecraft minecraft, String string) {
        if (string != null && !string.isEmpty() && !"NONE".equalsIgnoreCase(string)) {
            long l = minecraft.getWindow().handle();
            int i = KeybindHandler.mouseButtonIndex(string);
            if (i >= 0) {
                return GLFW.glfwGetMouseButton(l, i) == 1;
            }

            int j = KeybindHandler.glfwKeyCode(string);
            return j == -1 ? false : GLFW.glfwGetKey(l, j) == 1;
        } else {
            return false;
        }
    }

    private double[] world(double d, double e, double f) {
        double g = Math.toRadians(this.carYaw);
        double h = -Math.sin(g);
        double i = Math.cos(g);
        double j = -Math.cos(g);
        double k = -Math.sin(g);
        return new double[] {this.carX + j * d + h * f, this.carY + e, this.carZ + k * d + i * f};
    }

    private void onCarKey(Player player) {
        if (this.placed && active()) {
            if (mode == Cars.Mode.DRIVE) {
                mode = Cars.Mode.PARKED;
                this.doorTarget = 1.0F;
                this.leftSeat = false;
            } else if (mode == Cars.Mode.HOOD) {
                mode = Cars.Mode.PARKED;
            } else {
                double[] d = this.world(this.seatX(), 0.0, this.seatZ());
                double e = Math.hypot(player.getX() - d[0], player.getZ() - d[2]);
                if (e < 0.75) {
                    this.getIn();
                } else {
                    double f = Math.hypot(player.getX() - this.carX, player.getZ() - this.carZ);
                    if (f < 4.0) {
                        this.doorTarget = this.doorTarget > 0.5F ? 0.0F : 1.0F;
                    }
                }
            }
        }
    }

    private void onPoseKey(Player player) {
        if (this.placed && active() && this.style() >= 0) {
            if (mode == Cars.Mode.HOOD) {
                mode = Cars.Mode.PARKED;
            } else if (mode == Cars.Mode.PARKED && !(sitT > 0.01F)) {
                float[] f = CarRenderer.layout(this.style());
                double[] d = this.world(f[20], f[21], f[22]);
                if (!(Math.hypot(player.getX() - d[0], player.getZ() - d[2]) > 3.5)) {
                    mode = Cars.Mode.HOOD;
                    this.hoodFromX = player.getX();
                    this.hoodFromZ = player.getZ();
                    this.hoodStart = System.nanoTime();
                }
            }
        }
    }

    private void getIn() {
        this.fromX = this.carX;
        this.fromY = this.carY;
        this.fromZ = this.carZ;
        this.fromYaw = this.carYaw;
        mode = Cars.Mode.DRIVE;
        this.leftSeat = true;
    }

    private void onWorldRender(PoseStack poseStack, float f) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer localPlayer = minecraft.player;
        if (minecraft.level == null || localPlayer == null) {
            this.placed = false;
        } else if (gothic()) {
            this.placed = false;
            mode = Cars.Mode.PARKED;
            hoodT = 0.0F;
            sitT = 0.0F;
        } else {
            long l = System.nanoTime();
            float g =
                    this.lastNanos == 0L
                            ? 0.0F
                            : Math.min(0.1F, (float) (l - this.lastNanos) / 1.0E9F);
            this.lastNanos = l;
            double d = Mth.lerp(f, localPlayer.xOld, localPlayer.getX());
            double e = Mth.lerp(f, localPlayer.yOld, localPlayer.getY());
            double h = Mth.lerp(f, localPlayer.zOld, localPlayer.getZ());
            float i = Mth.rotLerp(f, localPlayer.yRotO, localPlayer.getYRot());
            int j = this.style();
            double k = this.seatX();
            double m = this.seatZ();
            if (!this.placed || this.placedLevel != minecraft.level) {
                this.placed = true;
                this.placedLevel = minecraft.level;
                this.carYaw = i;
                double n = Math.toRadians(i);
                double p = -Math.sin(n);
                double r = Math.cos(n);
                double s = -Math.cos(n);
                double t = -Math.sin(n);
                double u = 1.9;
                this.carX = d + s * (u - k) - p * m;
                this.carY = e;
                this.carZ = h + t * (u - k) - r * m;
                mode = this.getSetting("Start Inside", false) ? Cars.Mode.DRIVE : Cars.Mode.PARKED;
                sitT = mode == Cars.Mode.DRIVE ? 1.0F : 0.0F;
                this.fromX = this.carX;
                this.fromY = this.carY;
                this.fromZ = this.carZ;
                this.fromYaw = this.carYaw;
                this.seen = false;
            }

            if (!active() && mode != Cars.Mode.PARKED) {
                mode = Cars.Mode.PARKED;
                this.doorTarget = 1.0F;
                this.leftSeat = false;
            }

            float bc = mode == Cars.Mode.DRIVE ? 1.0F : 0.0F;
            sitT = approach(sitT, bc, g / 0.45F);
            if (mode == Cars.Mode.DRIVE) {
                float o = i;
                float be = Mth.wrapDegrees(o - this.carYaw);
                float q = this.carYaw + be * Math.min(1.0F, g * 9.0F);
                double bj = Math.toRadians(q);
                double bm = -Math.sin(bj);
                double bo = Math.cos(bj);
                double bq = -Math.cos(bj);
                double v = -Math.sin(bj);
                double x = d - bq * k - bm * m;
                double z = h - v * k - bo * m;
                float bb = ease(sitT);
                if (bb < 0.999F) {
                    this.carX = Mth.lerp(bb, this.fromX, x);
                    this.carZ = Mth.lerp(bb, this.fromZ, z);
                    this.carY = Mth.lerp(bb, this.fromY, e);
                    this.carYaw = this.fromYaw + Mth.wrapDegrees(q - this.fromYaw) * bb;
                } else {
                    this.carX = x;
                    this.carZ = z;
                    this.carY = e;
                    this.carYaw = q;
                }

                if (sitT > 0.8F) {
                    this.doorTarget = 0.0F;
                }
            } else {
                double[] bd = this.world(k, 0.0, m);
                double bf = Math.hypot(localPlayer.getX() - bd[0], localPlayer.getZ() - bd[2]);
                if (bf > 0.95) {
                    this.leftSeat = true;
                }

                if (mode == Cars.Mode.PARKED
                        && this.leftSeat
                        && this.doorL + this.doorR > 0.8F
                        && bf < 0.4
                        && active()
                        && j >= 0) {
                    this.getIn();
                }

                if (Math.hypot(localPlayer.getX() - this.carX, localPlayer.getZ() - this.carZ)
                        > 6.0) {
                    this.doorTarget = 0.0F;
                }
            }

            boolean bl1 = k < 0.0;
            this.doorL = approach(this.doorL, bl1 ? this.doorTarget : 0.0F, g / 0.8F);
            this.doorR = approach(this.doorR, bl1 ? 0.0F : this.doorTarget, g / 0.8F);
            if (mode == Cars.Mode.HOOD
                    && (Math.hypot(
                                            localPlayer.getX() - this.hoodFromX,
                                            localPlayer.getZ() - this.hoodFromZ)
                                    > 0.3
                            || !localPlayer.onGround()
                            || !active())) {
                mode = Cars.Mode.PARKED;
            }

            hoodT = approach(hoodT, mode == Cars.Mode.HOOD ? 1.0F : 0.0F, g / 0.5F);
            if (j >= 0) {
                float[] bg = CarRenderer.layout(j);
                double[] bh = this.world(bg[20], bg[21], bg[22]);
                hoodWX = bh[0];
                hoodWY = bh[1];
                hoodWZ = bh[2];
            }

            frameYaw = this.carYaw;
            boolean bl2 = mode == Cars.Mode.DRIVE && sitT > 0.999F;
            float bi = j < 0 ? 0.45F : CarRenderer.layout(j)[3];
            double bk = Math.toRadians(this.carYaw);
            double bn = -Math.sin(bk);
            double bp = Math.cos(bk);
            if (this.seen && g > 1.0E-4F) {
                double br =
                        bl2 ? (this.carX - this.lastX) * bn + (this.carZ - this.lastZ) * bp : 0.0;
                if (Math.abs(br) < 4.0) {
                    this.spin = (float) ((this.spin + br / bi) % 628.3185307179587);
                }

                float bt = bl2 ? Mth.wrapDegrees(this.carYaw - this.lastYaw) : 0.0F;
                float w = Nums.clamp((float) Math.toRadians(bt / g) * 0.09F, -0.5F, 0.5F);
                if (Math.abs(br) < 1.0E-4) {
                    w *= 0.5F;
                }

                this.steer = this.steer + (w - this.steer) * Math.min(1.0F, g * 6.0F);
                float bv = (float) (Math.abs(br) / g * 3.6);
                if (Math.abs(br) < 4.0) {
                    this.speed = this.speed + (bv - this.speed) * Math.min(1.0F, g * 4.0F);
                }

                if (br < -0.001) {
                    this.reverse = true;
                } else if (br > 0.001) {
                    this.reverse = false;
                }

                float y = (this.lastSpeed - this.speed) / g;
                this.brake =
                        this.brake
                                + ((!bl2
                                                                || !(y > 6.0F)
                                                                        && (!(this.speed < 1.0F)
                                                                                || !localPlayer
                                                                                        .isShiftKeyDown())
                                                        ? 0.0F
                                                        : 1.0F)
                                                - this.brake)
                                        * Math.min(1.0F, g * 10.0F);
                this.lastSpeed = this.speed;

                while (this.gear < GEAR_TOP.length - 1 && this.speed > GEAR_TOP[this.gear]) {
                    this.gear++;
                }

                while (this.gear > 1 && this.speed < GEAR_TOP[this.gear - 1] * 0.82F) {
                    this.gear--;
                }

                float by = GEAR_TOP[this.gear - 1] * 0.82F;
                float ba = GEAR_TOP[this.gear];
                float ca =
                        this.speed < 0.5F
                                ? 0.09F
                                : 0.12F
                                        + 0.8F
                                                * Nums.clamp(
                                                        (this.speed - by) / Math.max(1.0F, ba - by),
                                                        0.0F,
                                                        1.0F);
                this.rpm = this.rpm + (ca - this.rpm) * Math.min(1.0F, g * 8.0F);
            }

            wheelTurn = this.steer * 9.0F;
            this.lastX = this.carX;
            this.lastZ = this.carZ;
            this.lastYaw = this.carYaw;
            this.seen = true;
            float bs = CosmeticRender.day();
            String string = (String) this.getSetting("Headlights", "Auto");
            float bu =
                    "On".equals(string)
                            ? 1.0F
                            : ("Off".equals(string)
                                    ? 0.0F
                                    : (bs < 0.35F && mode == Cars.Mode.DRIVE ? 1.0F : 0.0F));
            this.lamps = this.lamps + (bu - this.lamps) * Math.min(1.0F, g * 5.0F);
            boolean bl3 = minecraft.options.getCameraType().isFirstPerson() && !Freecam.isActive();
            if (!bl3 || !(sitT > 0.5F) || !(Boolean) this.getSetting("Hide In First Person", false)) {
                if (j < 0) {
                    this.drawCustom(poseStack, this.carX, this.carY, this.carZ, this.carYaw);
                } else {
                    int[] bw = CarModel.COLORS[j];
                    int bx = bw[0];
                    int bz = bw[1];
                    if (!(Boolean) this.getSetting("Natural Colors", true)) {
                        bx =
                                ThemeColors.resolveRgb(
                                                this.getSetting("Color", ""), -2565924, false)
                                        & 16777215;
                        bz =
                                ThemeColors.resolveRgb(this.getSetting("Second Color", ""), -3661780, true)
                                        & 16777215;
                    }

                    Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                    boolean bl4 = bl3 && sitT > 0.5F;
                    boolean bl = vec3.distanceToSqr(this.carX, this.carY + 1.0, this.carZ) < 36.0;
                    this.screen.speed = this.speed;
                    this.screen.rpm = this.rpm;
                    this.screen.gear =
                            this.reverse && this.speed > 0.5F
                                    ? "R"
                                    : (this.speed < 0.5F ? "N" : String.valueOf(this.gear));
                    this.screen.accent = bright(bx) ? bx : (bright(bz) ? bz : 15906565);
                    IntSupplier intSupplier =
                            mode != Cars.Mode.DRIVE || !bl4 && !bl
                                    ? null
                                    : () -> CarScreens.draw(this.screen);
                    CarRenderer.draw(
                            j,
                            this.carX,
                            this.carY,
                            this.carZ,
                            this.carYaw,
                            this.spin,
                            this.steer,
                            wheelTurn,
                            bx,
                            bz,
                            light(minecraft, this.carX, this.carY, this.carZ, bs),
                            this.lamps,
                            this.brake,
                            bl4,
                            intSupplier,
                            this.doorL,
                            this.doorR,
                            1.0F);
                }
            }
        }
    }

    private static float approach(float f, float g, float h) {
        return f < g ? Math.min(g, f + h) : Math.max(g, f - h);
    }

    private static float ease(float f) {
        f = Nums.clamp(f, 0.0F, 1.0F);
        return f * f * (3.0F - 2.0F * f);
    }

    private static boolean bright(int i) {
        double d = 0.2126 * (i >> 16 & 0xFF) + 0.7152 * (i >> 8 & 0xFF) + 0.0722 * (i & 0xFF);
        return d > 70.0;
    }

    private static float light(Minecraft minecraft, double d, double e, double f, float g) {
        try {
            BlockPos blockPos = BlockPos.containing(d, e + 0.5, f);
            float h = minecraft.level.getBrightness(LightLayer.BLOCK, blockPos) / 15.0F;
            float i = minecraft.level.getBrightness(LightLayer.SKY, blockPos) / 15.0F;
            return Math.max(h, i * (0.15F + 0.85F * g));
        } catch (Throwable throwable) {
            return 1.0F;
        }
    }

    public static Path folder() {
        Path path = FabricLoader.getInstance().getGameDir().resolve("clarity").resolve("cars");

        try {
            Files.createDirectories(path);
        } catch (Exception exception) {
        }

        return path;
    }

    private ImportedModel customModel() {
        String string = (String) this.getSetting("Custom Model", "");
        if (string != null && !string.isBlank()) {
            Path path = folder().resolve(string.trim()).normalize();
            if (!path.startsWith(folder())) {
                return null;
            }

            boolean bl = (Boolean) this.getSetting("Z Up", false);

            long l;
            try {
                l = Files.getLastModifiedTime(path).toMillis();
            } catch (Exception exception) {
                return null;
            }

            String string5 = String.valueOf(path);
            String string4 = String.valueOf(bl);
            String string3 = String.valueOf(l);
            String string2 = String.valueOf(string5);
            String string1 = string2 + "|" + string3 + "|" + string4;
            if (string1.equals(this.customKey)) {
                return this.custom;
            }

            if (!string1.equals(this.loadingKey)) {
                this.loadingKey = string1;
                Thread thread =
                        new Thread(
                                () -> {
                                    try {
                                        ImportedModel importedModel = ImportedModel.load(path, bl);
                                        if (string1.equals(this.loadingKey)) {
                                            this.custom = importedModel;
                                            this.customKey = string1;
                                        }
                                    } catch (Throwable throwable) {
                                        if (string1.equals(this.loadingKey)) {
                                            this.custom = null;
                                            this.customKey = string1;
                                        }

                                        Logger logger = Clarity.LOGGER;
                                        String string7 =
                                                String.valueOf(String.valueOf(path.getFileName()));
                                        logger.warn("[Clarity] Couldn't load car model " + string7, throwable);
                                    }
                                },
                                "Clarity car loader");
                thread.setDaemon(true);
                thread.start();
            }

            return null;
        } else {
            return null;
        }
    }

    private void drawCustom(PoseStack poseStack, double d, double e, double f, float g) {
        ImportedModel importedModel = this.customModel();
        if (importedModel != null) {
            Vec3 vec3 = ClarityRenderUtils.getCameraPos();
            double h = Math.toRadians(g + (Float) this.getSetting("Yaw Offset", 0.0F));
            ImportedModelRenderer.draw(
                    poseStack,
                    importedModel,
                    d - vec3.x,
                    e - vec3.y,
                    f - vec3.z,
                    h,
                    Math.max(0.2F, (Float) this.getSetting("Model Height", 1.5F)),
                    0.0F,
                    true,
                    false,
                    1.0F,
                    null,
                    null);
        }
    }

    public static void onExtract(Object object, AvatarRenderState avatarRenderState) {
        if (object == Minecraft.getInstance().player && INSTANCE != null && active()) {
            float f = ease(sitT);
            float g = ease(hoodT);
            if (f > 0.001F) {
                avatarRenderState.isCrouching = false;
                avatarRenderState.y = avatarRenderState.y - (0.703125F - INSTANCE.seatHeight()) * f;
                turnBody(avatarRenderState, frameYaw, f);
                seatedState = avatarRenderState;
            } else if (avatarRenderState == seatedState) {
                seatedState = null;
            }

            if (g > 0.001F && f <= 0.001F) {
                avatarRenderState.isCrouching = false;
                avatarRenderState.x = Mth.lerp(g, avatarRenderState.x, hoodWX);
                avatarRenderState.z = Mth.lerp(g, avatarRenderState.z, hoodWZ);
                avatarRenderState.y = Mth.lerp(g, avatarRenderState.y, hoodWY - 0.703125);
                turnBody(avatarRenderState, frameYaw, g);
                hoodState = avatarRenderState;
            } else if (avatarRenderState == hoodState) {
                hoodState = null;
            }
        } else {
            if (avatarRenderState == seatedState) {
                seatedState = null;
            }

            if (avatarRenderState == hoodState) {
                hoodState = null;
            }
        }
    }

    private static void turnBody(AvatarRenderState avatarRenderState, float f, float g) {
        float h = avatarRenderState.bodyRot + avatarRenderState.yRot;
        avatarRenderState.bodyRot =
                avatarRenderState.bodyRot + Mth.wrapDegrees(f - avatarRenderState.bodyRot) * g;
        avatarRenderState.yRot =
                Nums.clamp(Mth.wrapDegrees(h - avatarRenderState.bodyRot), -85.0F, 85.0F);
    }

    public static void pose(HumanoidModel humanoidModel, HumanoidRenderState humanoidRenderState) {
        if (humanoidRenderState != null && INSTANCE != null) {
            if (humanoidRenderState == seatedState) {
                seatedPose(humanoidModel, ease(sitT));
            } else if (humanoidRenderState == hoodState) {
                hoodPose(humanoidModel, ease(hoodT));
            }
        }
    }

    private static void seatedPose(HumanoidModel humanoidModel, float f) {
        int i = INSTANCE.style();
        float g = INSTANCE.recline();
        float h = (float) Math.cos(g);
        float j = (float) Math.sin(g);
        ModelPart modelPart = humanoidModel.body;
        ModelPart modelPart1 = humanoidModel.head;
        float k = 12.0F - 12.0F * h;
        float l = 12.0F * j;
        modelPart.xRot = Mth.lerp(f, modelPart.xRot, -g);
        modelPart.y = Mth.lerp(f, modelPart.y, k);
        modelPart.z = Mth.lerp(f, modelPart.z, l);
        modelPart1.y = Mth.lerp(f, modelPart1.y, k);
        modelPart1.z = Mth.lerp(f, modelPart1.z, l);
        modelPart1.xRot -= g * 0.45F * f;
        float m = k + 2.0F * h;
        float n = l - 2.0F * j;
        float[] o = i < 0 ? null : CarRenderer.layout(i);

        for (int p = 0; p < 2; p++) {
            ModelPart modelPart2 = p == 0 ? humanoidModel.rightArm : humanoidModel.leftArm;
            float q;
            float r;
            if (o == null) {
                q = -1.12F;
                r = p == 0 ? -0.24F : 0.24F;
            } else {
                double d = 0.17;
                double e = p == 0 ? Math.toRadians(28.0) : Math.toRadians(152.0);
                double s = o[7];
                double[] t = new double[] {0.0, Math.cos(s), Math.sin(s)};
                double[] u = new double[] {0.0, Math.sin(s), -Math.cos(s)};
                double[] v =
                        new double[] {
                            Math.cos(e) * d, t[1] * Math.sin(e) * d, t[2] * Math.sin(e) * d
                        };
                v = turn(v, u, wheelTurn);
                double w = o[4] + v[0];
                double x = o[5] + v[1];
                double y = o[6] + v[2] + 0.02;
                double z = 17.066666666666666;
                double ba = -(w - o[0]) * z;
                double bb = 12.0 - (x - o[2]) * z;
                double bc = -(y - o[1]) * z;
                double bd = ba - modelPart2.x;
                double be = bb - m;
                double bf = bc - n;
                double bg = Math.sqrt(bd * bd + be * be + bf * bf);
                bd /= bg;
                be /= bg;
                bf /= bg;
                double bh = -Math.sqrt(Math.max(1.0E-6, 1.0 - be * be));
                q = (float) Math.atan2(bh, be);
                r = (float) Math.atan2(bd / bh, bf / bh);
            }

            modelPart2.y = Mth.lerp(f, modelPart2.y, m);
            modelPart2.z = Mth.lerp(f, modelPart2.z, n);
            modelPart2.zRot = Mth.lerp(f, modelPart2.zRot, 0.0F);
            modelPart2.xRot = Mth.lerp(f, modelPart2.xRot, q);
            modelPart2.yRot = Mth.lerp(f, modelPart2.yRot, r);
        }

        legs(humanoidModel, f, -1.4137F, -1.4137F, 0.3142F, 0.07F);
    }

    private static void hoodPose(HumanoidModel humanoidModel, float f) {
        float g = (float) (System.nanoTime() - INSTANCE.hoodStart) / 1.0E9F;
        float h = (float) Math.sin(g * 1.6) * 0.02F;
        float i = (float) Math.sin(g * 1.25) * 0.14F;
        ModelPart modelPart = humanoidModel.body;
        ModelPart modelPart1 = humanoidModel.head;
        float j = 0.2F + h;
        float k = (float) Math.cos(j);
        float l = (float) Math.sin(j);
        float m = 12.0F - 12.0F * k;
        float n = 12.0F * l;
        modelPart.xRot = Mth.lerp(f, modelPart.xRot, -j);
        modelPart.y = Mth.lerp(f, modelPart.y, m);
        modelPart.z = Mth.lerp(f, modelPart.z, n);
        modelPart1.y = Mth.lerp(f, modelPart1.y, m);
        modelPart1.z = Mth.lerp(f, modelPart1.z, n);
        float o = m + 2.0F * k;
        float p = n - 2.0F * l;

        for (int q = 0; q < 2; q++) {
            ModelPart modelPart2 = q == 0 ? humanoidModel.rightArm : humanoidModel.leftArm;
            float r = q == 0 ? 0.22F : -0.22F;
            modelPart2.y = Mth.lerp(f, modelPart2.y, o);
            modelPart2.z = Mth.lerp(f, modelPart2.z, p);
            modelPart2.xRot = Mth.lerp(f, modelPart2.xRot, 0.62F + h);
            modelPart2.yRot = Mth.lerp(f, modelPart2.yRot, 0.0F);
            modelPart2.zRot = Mth.lerp(f, modelPart2.zRot, r);
        }

        float s = CarRenderer.layout(Math.max(0, INSTANCE.style()))[21];
        float t = (float) Math.max(0.28, Math.acos(Math.min(1.0, (s - 0.03) / 0.7)));
        legs(humanoidModel, f, -t - 0.08F + i, -t * 0.85F, 0.14F, 0.05F);
    }

    private static void legs(
            HumanoidModel humanoidModel, float f, float g, float h, float i, float j) {
        humanoidModel.rightLeg.xRot = Mth.lerp(f, humanoidModel.rightLeg.xRot, g);
        humanoidModel.leftLeg.xRot = Mth.lerp(f, humanoidModel.leftLeg.xRot, h);
        humanoidModel.rightLeg.yRot = Mth.lerp(f, humanoidModel.rightLeg.yRot, i);
        humanoidModel.leftLeg.yRot = Mth.lerp(f, humanoidModel.leftLeg.yRot, -i);
        humanoidModel.rightLeg.zRot = Mth.lerp(f, humanoidModel.rightLeg.zRot, j);
        humanoidModel.leftLeg.zRot = Mth.lerp(f, humanoidModel.leftLeg.zRot, -j);
    }

    private static double[] turn(double[] d, double[] e, double f) {
        double g = Math.cos(f);
        double h = Math.sin(f);
        double i = e[1] * d[2] - e[2] * d[1];
        double j = e[2] * d[0] - e[0] * d[2];
        double k = e[0] * d[1] - e[1] * d[0];
        double l = e[0] * d[0] + e[1] * d[1] + e[2] * d[2];
        return new double[] {
            d[0] * g + i * h + e[0] * l * (1.0 - g),
            d[1] * g + j * h + e[1] * l * (1.0 - g),
            d[2] * g + k * h + e[2] * l * (1.0 - g)
        };
    }

    public static boolean hidesHands() {
        if (GothicRide.driving()) {
            return Minecraft.getInstance().options.getCameraType().isFirstPerson()
                    && !Freecam.isActive();
        } else if (active() && (!(sitT < 0.5F) || !(hoodT < 0.5F))) {
            Minecraft minecraft = Minecraft.getInstance();
            return minecraft.options.getCameraType().isFirstPerson()
                    && !Freecam.isActive()
                    && !(Boolean) INSTANCE.getSetting("Hide In First Person", false);
        } else {
            return false;
        }
    }

    public static boolean noBob() {
        return GothicRide.driving() || active() && (sitT > 0.001F || hoodT > 0.001F);
    }

    public static Vec3 firstPersonOffset() {
        if (!GothicRide.driving()) {
            if (active() && INSTANCE != null) {
                Minecraft minecraft1 = Minecraft.getInstance();
                if (minecraft1.options.getCameraType().isFirstPerson() && !Freecam.isActive()) {
                    LocalPlayer localPlayer = minecraft1.player;
                    float f = localPlayer.getEyeHeight();
                    float g = f - 0.703125F;
                    float h = ease(sitT);
                    float i = ease(hoodT);
                    if (h > 0.001F) {
                        if ((Boolean) INSTANCE.getSetting("Hide In First Person", false)) {
                            return null;
                        }

                        float p = INSTANCE.recline();
                        float j = INSTANCE.seatHeight() + g * (float) Math.cos(p);
                        float q = g * (float) Math.sin(p);
                        double r = Math.toRadians(frameYaw);
                        return new Vec3(Math.sin(r) * q * h, (j - f) * h, -Math.cos(r) * q * h);
                    } else if (i > 0.001F) {
                        double d = Math.toRadians(frameYaw);
                        float k = 0.2F;
                        double e = g * Math.sin(k);
                        double l = g * Math.cos(k);
                        double m = hoodWX + Math.sin(d) * e;
                        double n = hoodWY + l;
                        double o = hoodWZ - Math.cos(d) * e;
                        return new Vec3(
                                (m - localPlayer.getX()) * i,
                                (n - (localPlayer.getY() + f)) * i,
                                (o - localPlayer.getZ()) * i);
                    } else {
                        return null;
                    }
                } else {
                    return null;
                }
            } else {
                return null;
            }
        } else {
            Minecraft minecraft = Minecraft.getInstance();
            return minecraft.options.getCameraType().isFirstPerson() && !Freecam.isActive()
                    ? GothicRide.eye(minecraft.player)
                    : null;
        }
    }

    private enum Mode {
        PARKED,
        DRIVE,
        HOOD;

        private static Cars.Mode[] $values() {
            return new Cars.Mode[] {PARKED, DRIVE, HOOD};
        }

    }
}
