package dev.clarity.modules.movement;

import java.nio.charset.StandardCharsets;
import dev.clarity.PerMovementEvents;
import dev.clarity.compat.GLFW;
import dev.clarity.modules.ModuleBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

public class Fly extends ModuleBase {
    static final int LEVEL_TICKS = 20;
    static final double SINK = -0.03125;
    private static final double DIP = 0.04;
    private static Fly instance;
    private int level;
    private boolean dipped;
    public static volatile double pendingVelX = 0.0;
    public static volatile double pendingVelY = 0.0;
    public static volatile double pendingVelZ = 0.0;
    public static volatile boolean hasPending = false;

    public Fly() {
        super("Fly", "Movement");
        instance = this;
        new GrimFlight(this);
    }

    public static boolean isGrim() {
        return "Grim".equals(getMode()) || isBounce();
    }

    public static boolean isBounce() {
        return "Grim Bounce".equals(getMode());
    }

    public static boolean isSteering() {
        return isActive() && !isGrim();
    }

    public static float getDashSpeed() {
        return instance == null
                ? 9.5F
                : Math.clamp((Float) instance.getSetting("Dash Speed", 9.5F), 1.0F, 9.5F);
    }

    public static boolean isGliding() {
        return instance != null && (Boolean) instance.getSetting("Glide", true);
    }

    public static boolean isInstantBrake() {
        return instance != null && (Boolean) instance.getSetting("Instant Brake", true);
    }

    public static boolean isAntiKick() {
        return instance != null && (Boolean) instance.getSetting("Anti Kick", true);
    }

    public static boolean isDip(double d) {
        return Math.abs(d + 0.04) < 1.0E-6 && isAntiKick();
    }

    public static boolean isActive() {
        return instance != null && instance.isEnabled();
    }

    public static String getMode() {
        return instance == null ? "Creative" : (String) instance.getSetting("Mode", "Creative");
    }

    public static float getSpeed() {
        return instance == null ? 5.0F : (Float) instance.getSetting("Speed", 5.0F);
    }

    @Override
    public void onEnable() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && !isGrim()) {
            minecraft.player.setDeltaMovement(
                    minecraft.player.getDeltaMovement().x,
                    0.0,
                    minecraft.player.getDeltaMovement().z);
            hasPending = false;
        }
    }

    @Override
    public void onDisable() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && !isGrim()) {
            minecraft.player.setDeltaMovement(0.0, 0.0, 0.0);
            minecraft.player.noPhysics = false;
            hasPending = false;
        }
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && !isGrim()) {
            LocalPlayer localPlayer = minecraft.player;
            String string = getMode();
            float f = getSpeed();
            MoveFix.EventMovementInput eventMovementInput = PerMovementEvents.lastEvent;
            boolean bl =
                    eventMovementInput != null
                            ? eventMovementInput.forward
                            : minecraft.options.keyUp.isDown();
            boolean bl1 =
                    eventMovementInput != null
                            ? eventMovementInput.back
                            : minecraft.options.keyDown.isDown();
            boolean bl2 =
                    eventMovementInput != null
                            ? eventMovementInput.left
                            : minecraft.options.keyLeft.isDown();
            boolean bl3 =
                    eventMovementInput != null
                            ? eventMovementInput.right
                            : minecraft.options.keyRight.isDown();
            boolean bl4 =
                    eventMovementInput != null
                            ? eventMovementInput.jump
                            : minecraft.options.keyJump.isDown();
            boolean bl5 =
                    eventMovementInput != null
                            ? eventMovementInput.sneak
                            : minecraft.options.keyShift.isDown();
            if ("Full".equals(string)) {
                computeFull(localPlayer, f, bl, bl1, bl2, bl3, bl4, bl5);
            } else {
                computeCreative(localPlayer, f, bl, bl1, bl2, bl3, bl4, bl5);
            }

            if (isAntiKick()) {
                this.dip(localPlayer);
            }

            hasPending = true;
        }
    }

    private void dip(LocalPlayer localPlayer) {
        if (!localPlayer.onGround()
                && !localPlayer.getAbilities().mayfly
                && !(pendingVelY < -0.03125)) {
            if (this.dipped) {
                this.dipped = false;
                if (pendingVelY == 0.0) {
                    pendingVelY = 0.04;
                }
            } else if (++this.level >= 20) {
                this.level = 0;
                this.dipped = true;
                pendingVelY = -0.04;
            }
        } else {
            this.level = 0;
            this.dipped = false;
        }
    }

    public static boolean isVulcanGrounded() {
        return false;
    }

    public static boolean isVulcanAirWalk(int i) {
        return false;
    }

    public static double vulcanFloorFraction() {
        return 0.0;
    }

    private static Vec3 movementDirection(
            LocalPlayer localPlayer, boolean bl, boolean bl1, boolean bl2, boolean bl3) {
        double d = (bl ? 1.0 : 0.0) - (bl1 ? 1.0 : 0.0);
        double e = (bl2 ? 1.0 : 0.0) - (bl3 ? 1.0 : 0.0);
        if (d == 0.0 && e == 0.0) {
            return null;
        }

        double f = Math.toRadians(localPlayer.getYRot());
        double g = Math.sin(f);
        double h = Math.cos(f);
        double i = e * h - d * g;
        double j = d * h + e * g;
        double k = Math.hypot(i, j);
        return k <= 1.0E-5 ? null : new Vec3(i / k, 0.0, j / k);
    }

    private static void computeFull(
            LocalPlayer localPlayer,
            float f,
            boolean bl,
            boolean bl1,
            boolean bl2,
            boolean bl3,
            boolean bl4,
            boolean bl5) {
        double d = 0.05 * f;
        float g = (bl ? 1.0F : 0.0F) - (bl1 ? 1.0F : 0.0F);
        float h = (bl2 ? 1.0F : 0.0F) - (bl3 ? 1.0F : 0.0F);
        double e = 0.0;
        double i = 0.0;
        if (g != 0.0F || h != 0.0F) {
            double j = Math.sqrt(g * g + h * h);
            g = (float) (g / j);
            h = (float) (h / j);
            double k = Math.toRadians(localPlayer.getYRot());
            double l = Math.sin(k);
            double m = Math.cos(k);
            e = (g * -l + h * m) * d;
            i = (g * m + h * l) * d;
        }

        double n = 0.0;
        if (bl4) {
            n = d;
        }

        if (bl5) {
            n = -d;
        }

        pendingVelX = e;
        pendingVelY = n;
        pendingVelZ = i;
    }

    private static void computeCreative(
            LocalPlayer localPlayer,
            float f,
            boolean bl,
            boolean bl1,
            boolean bl2,
            boolean bl3,
            boolean bl4,
            boolean bl5) {
        double d = 0.05 * f;
        float g = (bl ? 1.0F : 0.0F) - (bl1 ? 1.0F : 0.0F);
        float h = (bl2 ? 1.0F : 0.0F) - (bl3 ? 1.0F : 0.0F);
        double e = 0.0;
        double i = 0.0;
        if (g != 0.0F || h != 0.0F) {
            double j = Math.sqrt(g * g + h * h);
            g = (float) (g / j);
            h = (float) (h / j);
            double k = Math.toRadians(localPlayer.getYRot());
            double l = Math.sin(k);
            double m = Math.cos(k);
            e = (g * -l + h * m) * d;
            i = (g * m + h * l) * d;
        }

        double n = 0.0;
        if (bl4) {
            n = d;
        }

        if (bl5) {
            n = -d;
        }

        pendingVelX = e;
        pendingVelY = n;
        pendingVelZ = i;
    }

    public static boolean isJumpDown(Minecraft minecraft) {
        long l = minecraft.getWindow().handle();
        return GLFW.glfwGetKey(l, 32) == 1;
    }

    public static boolean isDescendDown(Minecraft minecraft) {
        MoveFix.EventMovementInput eventMovementInput = PerMovementEvents.lastEvent;
        return eventMovementInput != null
                ? eventMovementInput.sneak
                : minecraft.options.keyShift.isDown();
    }
}
