package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.PerFrameEvents;
import dev.clarity.modules.ModuleBase;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class Freecam extends ModuleBase {
    private static Freecam instance;
    public static volatile Vec3 cameraPos = Vec3.ZERO;
    public static volatile float cameraYaw = 0.0F;
    public static volatile float cameraPitch = 0.0F;
    private static volatile Vec3 frozenPlayerPos = Vec3.ZERO;
    private static volatile float frozenYaw = 0.0F;
    private static volatile float frozenPitch = 0.0F;
    private static volatile boolean active = false;
    private long lastFrameNanos = -1L;
    private ClientLevel activeLevel;
    private LocalPlayer activePlayer;
    private final Runnable frameCallback = this::onRenderFrame;
    private static KeyMapping[] heldKeys;
    private static boolean[] heldState;
    private static boolean restoreRegistered;

    public Freecam() {
        super("Freecam", "Visual");
        instance = this;
    }

    public static boolean isActive() {
        return active;
    }

    public static Vec3 getCameraPos() {
        return cameraPos;
    }

    public static Vec3 getFrozenPlayerPos() {
        return frozenPlayerPos;
    }

    public static float getFrozenYaw() {
        return frozenYaw;
    }

    public static float getFrozenPitch() {
        return frozenPitch;
    }

    private static Freecam self() {
        return instance;
    }

    public static boolean shouldFreezePlayer() {
        Freecam freecam = self();
        return freecam == null || (Boolean) freecam.getSetting("Freeze Player", true);
    }

    public static boolean noClip() {
        Freecam freecam = self();
        return freecam == null || (Boolean) freecam.getSetting("No Clip", true);
    }

    public static float speed() {
        Freecam freecam = self();
        return freecam == null ? 5.0F : (Float) freecam.getSetting("Speed", 5.0F);
    }

    public static float verticalSpeed() {
        Freecam freecam = self();
        return freecam == null ? 5.0F : (Float) freecam.getSetting("Vertical Speed", 5.0F);
    }

    @Override
    public void onEnable() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null) {
            this.activate(minecraft);
        }
    }

    @Override
    public void onDisable() {
        releaseMovementKeys();
        active = false;
        this.lastFrameNanos = -1L;
        this.activeLevel = null;
        this.activePlayer = null;
        PerFrameEvents.unregister(this.frameCallback);
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            minecraft.player.setYRot(frozenYaw);
            minecraft.player.setXRot(frozenPitch);
            minecraft.player.yRotO = frozenYaw;
            minecraft.player.xRotO = frozenPitch;
        }
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null) {
            if (!active) {
                this.activate(minecraft);
            } else if (minecraft.player != this.activePlayer
                    || minecraft.level != this.activeLevel) {
                this.setEnabled(false);
            } else if (minecraft.player.isRemoved() || minecraft.player.isDeadOrDying()) {
                this.setEnabled(false);
            } else if (shouldFreezePlayer()) {
                minecraft.player.setYRot(frozenYaw);
                minecraft.player.setXRot(frozenPitch);
                minecraft.player.yRotO = frozenYaw;
                minecraft.player.xRotO = frozenPitch;
                holdMovementKeys(minecraft);
            }
        } else {
            if (active) {
                this.setEnabled(false);
            }
        }
    }

    private static void holdMovementKeys(Minecraft minecraft) {
        if (!restoreRegistered) {
            restoreRegistered = true;
            ClientTickEvents.END_CLIENT_TICK.register(
                    (ClientTickEvents.EndTick) minecraft1 -> releaseMovementKeys());
        }

        if (heldKeys == null) {
            Options options = minecraft.options;
            heldKeys =
                    new KeyMapping[] {
                        options.keyUp,
                        options.keyDown,
                        options.keyLeft,
                        options.keyRight,
                        options.keyJump,
                        options.keyShift,
                        options.keySprint
                    };
            heldState = new boolean[heldKeys.length];

            for (int i = 0; i < heldKeys.length; i++) {
                heldState[i] = heldKeys[i].isDown();
                heldKeys[i].setDown(false);
            }
        }
    }

    private static void releaseMovementKeys() {
        if (heldKeys != null) {
            KeyMapping[] keyMappings = heldKeys;
            boolean[] bl = heldState;
            heldKeys = null;
            heldState = null;

            for (int i = 0; i < keyMappings.length; i++) {
                try {
                    keyMappings[i].setDown(bl[i] || keyMappings[i].isDown());
                } catch (Throwable throwable) {
                }
            }
        }
    }

    private void activate(Minecraft minecraft) {
        if (!active) {
            cameraPos = minecraft.player.getEyePosition(1.0F);
            frozenPlayerPos = minecraft.player.position();
            frozenYaw = minecraft.player.getYRot();
            frozenPitch = minecraft.player.getXRot();
            cameraYaw = frozenYaw;
            cameraPitch = frozenPitch;
            active = true;
            this.lastFrameNanos = System.nanoTime();
            this.activeLevel = minecraft.level;
            this.activePlayer = minecraft.player;
            PerFrameEvents.register(this.frameCallback);
        }
    }

    private void onRenderFrame() {
        if (active) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null && minecraft.level != null) {
                long l = System.nanoTime();
                double d = (l - this.lastFrameNanos) / 1.0E9;
                this.lastFrameNanos = l;
                if (!(d <= 0.0)) {
                    if (d > 0.1) {
                        d = 0.1;
                    }

                    if (minecraft.gui.screen() == null && !minecraft.isPaused()) {
                        boolean bl = minecraft.options.keyUp.isDown();
                        boolean bl1 = minecraft.options.keyDown.isDown();
                        boolean bl2 = minecraft.options.keyLeft.isDown();
                        boolean bl3 = minecraft.options.keyRight.isDown();
                        boolean bl4 = minecraft.options.keyJump.isDown();
                        boolean bl5 = minecraft.options.keyShift.isDown();
                        boolean bl6 = minecraft.options.keySprint.isDown();
                        if (bl || bl1 || bl2 || bl3 || bl4 || bl5) {
                            double e = speed() * 2.0 * d;
                            double f = verticalSpeed() * 2.0 * d;
                            if (bl6) {
                                e *= 2.0;
                            }

                            double g = Math.toRadians(cameraYaw);
                            double h = Math.sin(g);
                            double i = Math.cos(g);
                            double j = -h;
                            double k = i;
                            double m = -i;
                            double n = -h;
                            double o = 0.0;
                            double p = 0.0;
                            double q = 0.0;
                            if (bl) {
                                o += j;
                                q += k;
                            }

                            if (bl1) {
                                o -= j;
                                q -= k;
                            }

                            if (bl2) {
                                o -= m;
                                q -= n;
                            }

                            if (bl3) {
                                o += m;
                                q += n;
                            }

                            double r = Math.sqrt(o * o + q * q);
                            if (r > 1.0) {
                                o /= r;
                                q /= r;
                            }

                            o *= e;
                            q *= e;
                            if (bl4) {
                                p += f;
                            }

                            if (bl5) {
                                p -= f;
                            }

                            Vec3 vec3 = new Vec3(o, p, q);
                            cameraPos =
                                    noClip()
                                            ? cameraPos.add(vec3)
                                            : collide(minecraft, cameraPos, vec3);
                        }
                    }
                }
            }
        }
    }

    private static Vec3 collide(Minecraft minecraft, Vec3 vec3, Vec3 vec31) {
        Vec3 vec32 = vec3;
        vec32 = clipAxis(minecraft, vec32, new Vec3(vec31.x, 0.0, 0.0));
        vec32 = clipAxis(minecraft, vec32, new Vec3(0.0, vec31.y, 0.0));
        return clipAxis(minecraft, vec32, new Vec3(0.0, 0.0, vec31.z));
    }

    private static Vec3 clipAxis(Minecraft minecraft, Vec3 vec3, Vec3 vec31) {
        if (vec31.lengthSqr() < 1.0E-8) {
            return vec3;
        }

        Vec3 vec32 = vec3.add(vec31);
        BlockHitResult blockHitResult =
                minecraft.level.clip(
                        new ClipContext(vec3, vec32, Block.COLLIDER, Fluid.NONE, minecraft.player));
        if (blockHitResult.getType() == Type.MISS) {
            return vec32;
        }

        Vec3 vec33 = vec31.normalize();
        return blockHitResult.getLocation().subtract(vec33.scale(0.01));
    }
}
