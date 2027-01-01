package dev.clarity.modules.combat;

import net.minecraft.world.item.enchantment.Enchantment;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Random;
import java.util.function.Predicate;
import dev.clarity.PerFrameEvents;
import dev.clarity.PerMovementEvents;
import dev.clarity.compat.Nums;
import dev.clarity.compat.Swings;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.ModuleRegistry;
import dev.clarity.modules.client.CustomRotations;
import dev.clarity.modules.client.Debug;
import dev.clarity.modules.movement.MoveFix;
import dev.clarity.modules.utility.Targets;
import dev.clarity.util.AccessorCompat;
import dev.clarity.util.ContainerScreenHelper;
import dev.clarity.util.InventoryHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.PositionAndRotation;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class AutoElytraMace extends ModuleBase {
    private static final int CHEST_CONTAINER_SLOT = 6;
    private static final double REACH_MARGIN = 0.05;
    private static final double GLIDE_EYE = 0.4;
    private static final int PLAN_TICKS = 10;
    private static final int HURT_TICKS = 11;
    private static final double FALL_LAG = 0.5;
    private static final double DIVE_BOOST_SPEED = 1.7;
    private static final int GLIDE_LEAD = 2;
    private final Random rng = new Random();
    private AutoElytraMace.State state = AutoElytraMace.State.IDLE;
    private int tickCount = 0;
    private int stateStart = 0;
    private LivingEntity target = null;
    private int originalSlot = -1;
    private int maceSlot = -1;
    private int fwSlot = -1;
    private int windBurst = 0;
    private int loadoutTick = -100;
    private boolean useRockets = true;
    private boolean committed = false;
    private int equipAttempts = 0;
    private int unequipAttempts = 0;
    private int lastJumpTick = -100;
    private int lastGlideTry = -100;
    private int lastRocketTick = -100;
    private int airTicks = 0;
    private int unequipDoneTick = -1;
    private int hitTick = -1;
    private boolean burstRide = false;
    private boolean rideLaunched = false;
    private int rideStart = -100;
    private boolean diveForce = false;
    private int glideTries = 0;
    private int lastWearTick = -100;
    private static final int WEAR_WAIT = 2;
    private final ArrayDeque<AutoElytraMace.Act> queue = new ArrayDeque<>();
    private long nextActionAt = 0L;
    private final int[] lastKindTick = new int[] {-100, -100, -100, -100, -100};
    private volatile boolean hookWorks = false;
    private boolean postArmed = false;
    private int lastInputTick = -100;
    private volatile int restoreSlot = -1;
    private volatile boolean wantJump = false;
    private volatile boolean steer = false;
    private volatile float wantYaw = 0.0F;
    private volatile float wantPitch = 0.0F;
    private volatile float speedMul = 1.0F;
    private float residYaw = 0.0F;
    private float residPitch = 0.0F;
    private long lastFrameNs = 0L;
    private volatile boolean snap = false;
    private int steppedTick = -1;
    private Vec3 srvVel = Vec3.ZERO;
    private double srvFall = 0.0;
    private double lastY = 0.0;
    private int burnStart = -100;
    private int burnTicks = 20;
    private Vec3 lerpGoal = null;
    private int lerpLeft = 0;
    private int lerpId = Integer.MIN_VALUE;
    private boolean stepOpen = false;
    private float stepYaw = 0.0F;
    private float stepPitch = 0.0F;
    private long stepNs = 0L;
    private boolean glideStale = false;
    private int glideStaleTick = -100;
    private int rocketTick = -1;
    private boolean rocketNear = false;
    private int planFirst = -1;
    private int planLast = -1;
    private double prevAttackDist = Double.MAX_VALUE;
    private boolean silentMode = false;
    private boolean vInit = false;
    private float vYaw = 0.0F;
    private float vPitch = 0.0F;
    private boolean warnedSilent = false;
    private int groundTick = -1;
    private double groundVal = 400.0;
    private int idleUntil = -100;

    private static double riseOver(double d, int i) {
        double e = 0.0;
        double f = d;

        for (int j = 0; j < i; j++) {
            e += f;
            f = (f - 0.08) * 0.98;
        }

        return e;
    }

    private static Item[] chestplates() {
        return new Item[] {
            Items.NETHERITE_CHESTPLATE,
            Items.DIAMOND_CHESTPLATE,
            Items.GOLDEN_CHESTPLATE,
            Items.IRON_CHESTPLATE,
            Items.CHAINMAIL_CHESTPLATE,
            Items.LEATHER_CHESTPLATE
        };
    }

    public AutoElytraMace() {
        super("Auto Elytra Mace", "Combat");
        PerFrameEvents.register(this::onFrame);
        PerMovementEvents.register(this::onMove);
    }

    @Override
    public void onEnable() {
        this.hardReset();
        this.originalSlot = -1;
        this.warnedSilent = false;
    }

    @Override
    public void onDisable() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer localPlayer = minecraft.player;
        this.queue.clear();
        this.steer = false;
        this.wantJump = false;
        this.lastFrameNs = 0L;
        this.vInit = false;
        this.snap = false;
        if (localPlayer != null && minecraft.gameMode != null) {
            if ((Boolean) this.getSetting("Restore Chestplate", true)
                    && wornElytra(localPlayer)
                    && localPlayer.onGround()
                    && !this.gliding(localPlayer)) {
                int i = findChestplate(localPlayer);
                if (i >= 0) {
                    this.swapChest(minecraft, localPlayer, i);
                } else {
                    ContainerScreenHelper.shiftClick(
                            minecraft.gameMode,
                            localPlayer.inventoryMenu.containerId,
                            6,
                            localPlayer);
                }
            }

            if (this.originalSlot >= 0
                    && this.originalSlot <= 8
                    && selected(localPlayer) != this.originalSlot) {
                this.restoreSlot = this.originalSlot;
            }
        }

        this.originalSlot = -1;
        this.hardReset();
    }

    private void hardReset() {
        this.state = AutoElytraMace.State.IDLE;
        this.stateStart = this.tickCount;
        this.target = null;
        this.queue.clear();
        this.steer = false;
        this.wantJump = false;
        this.residYaw = this.residPitch = 0.0F;
        this.lastFrameNs = 0L;
        this.vInit = false;
        this.silentMode = false;
        this.snap = false;
        this.steppedTick = -1;
        this.stepOpen = false;
        this.glideStale = false;
        this.useRockets = true;
        this.committed = false;
        this.equipAttempts = 0;
        this.unequipAttempts = 0;
        this.unequipDoneTick = -1;
        this.hitTick = -1;
        this.airTicks = 0;
        this.loadoutTick = -100;
        this.burstRide = false;
        this.rideLaunched = false;
        this.diveForce = false;
        this.glideTries = 0;
    }

    private void fail(String string) {
        this.dbg(string);
        this.queue.clear();
        this.hardReset();
        this.idleUntil = this.tickCount + 40;
    }

    private void dbg(String string) {
        Debug.chat("Auto Elytra Mace", string);
    }

    private void go(AutoElytraMace.State state) {
        this.state = state;
        this.stateStart = this.tickCount;
        this.glideTries = 0;
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer localPlayer = minecraft.player;
        if (localPlayer != null
                && minecraft.level != null
                && minecraft.gameMode != null
                && localPlayer.isAlive()) {
            this.tickCount++;
            if (this.burstRide && localPlayer.getDeltaMovement().y > 0.15) {
                this.rideLaunched = true;
            }

            this.airTicks = localPlayer.onGround() ? 0 : this.airTicks + 1;
            if (this.glideStale
                    && (!localPlayer.isFallFlying() || this.tickCount - this.glideStaleTick > 20)) {
                this.glideStale = false;
            }

            if (minecraft.gui.screen() == null) {
                if (!localPlayer.getAbilities().flying
                        && !localPlayer.isPassenger()
                        && !localPlayer.isInWater()
                        && !localPlayer.isInLava()
                        && !localPlayer.hasEffect(MobEffects.LEVITATION)) {
                    this.silentMode = this.silentWanted();
                    if (!this.silentMode) {
                        this.closeStep(minecraft, localPlayer);
                    }

                    this.refreshLoadout(minecraft, localPlayer);
                    this.queue.removeIf(act -> this.tickCount - act.born() > 6);
                    if (this.hookWorks && this.tickCount - this.lastInputTick > 3) {
                        this.hookWorks = false;
                    }

                    if (this.state != AutoElytraMace.State.IDLE
                            && this.state != AutoElytraMace.State.ASCEND
                            && this.state != AutoElytraMace.State.DIVE
                            && this.state != AutoElytraMace.State.LAUNCH
                            && this.tickCount - this.stateStart > 100) {
                        String string = String.valueOf(String.valueOf(this.state));
                        this.dbg("stuck in " + string + ", restarting the cycle");
                        this.queue.clear();
                        this.equipAttempts = 0;
                        this.unequipAttempts = 0;
                        this.go(AutoElytraMace.State.EQUIP);
                    }

                    this.trackServer(localPlayer);
                    this.refreshTarget(minecraft, localPlayer);
                    this.trackLerp();
                    if (this.target != null
                            || this.state != AutoElytraMace.State.IDLE
                                    && this.state != AutoElytraMace.State.EQUIP
                                    && this.state != AutoElytraMace.State.LAUNCH
                                    && this.state != AutoElytraMace.State.ASCEND
                                    && this.state != AutoElytraMace.State.DIVE) {
                        if (this.state == AutoElytraMace.State.IDLE) {
                            this.begin(minecraft, localPlayer);
                            if (this.state == AutoElytraMace.State.IDLE) {
                                return;
                            }
                        }

                        switch (this.state) {
                            case EQUIP:
                                this.tickEquip(minecraft, localPlayer);
                                break;
                            case LAUNCH:
                                this.tickLaunch(minecraft, localPlayer);
                                break;
                            case ASCEND:
                                this.tickAscend(minecraft, localPlayer);
                                break;
                            case DIVE:
                                this.tickDive(minecraft, localPlayer);
                                break;
                            case UNEQUIP:
                                this.tickUnequip(minecraft, localPlayer);
                                break;
                            case ATTACK:
                                this.tickAttack(minecraft, localPlayer);
                                break;
                            case REEQUIP:
                                this.tickReequip(minecraft, localPlayer);
                        }

                        if (this.silentWanted()) {
                            this.rotateNow(minecraft, localPlayer);
                        } else {
                            this.openStep(localPlayer);
                        }

                        this.postArmed = true;
                        this.pump(false);
                    } else {
                        if (this.state != AutoElytraMace.State.IDLE) {
                            this.dbg("no target, stopping");
                            this.hardReset();
                        }
                    }
                } else {
                    this.steer = false;
                    this.queue.clear();
                }
            }
        } else {
            if (this.state != AutoElytraMace.State.IDLE) {
                this.hardReset();
            }
        }
    }

    private void begin(Minecraft minecraft, LocalPlayer localPlayer) {
        if (this.tickCount >= this.idleUntil) {
            if (this.originalSlot < 0) {
                this.originalSlot = selected(localPlayer);
            }

            if (!wornElytra(localPlayer)
                    && findInv(localPlayer, AutoElytraMace::usableElytra) < 0) {
                this.fail("No usable elytra found in your inventory.");
            } else if (this.maceSlot < 0) {
                this.fail("No mace in your hotbar.");
            } else if (this.fwSlot < 0) {
                this.fail("No fireworks in your hotbar (needed for the climb).");
            } else {
                this.useRockets = true;
                this.committed = false;
                this.equipAttempts = 0;
                this.unequipAttempts = 0;
                this.wantYaw = localPlayer.getYRot();
                this.wantPitch = localPlayer.getXRot();
                this.go(
                        wornElytra(localPlayer)
                                ? AutoElytraMace.State.LAUNCH
                                : AutoElytraMace.State.EQUIP);
            }
        }
    }

    private void tickEquip(Minecraft minecraft, LocalPlayer localPlayer) {
        this.steerClimb(localPlayer);
        if (!this.busy()) {
            if (wornElytra(localPlayer)) {
                this.equipAttempts = 0;
                this.go(AutoElytraMace.State.LAUNCH);
            } else if (this.tickCount - this.lastWearTick >= 2) {
                if (++this.equipAttempts > 8) {
                    this.fail("Couldn't put the elytra on.");
                } else {
                    this.enqueueEquip(minecraft, localPlayer, false);
                }
            }
        }
    }

    private void tickLaunch(Minecraft minecraft, LocalPlayer localPlayer) {
        if (!wornElytra(localPlayer)) {
            this.equipAttempts = 0;
            this.go(AutoElytraMace.State.EQUIP);
        } else if (!this.burstRide || !this.tickRide(minecraft, localPlayer)) {
            this.useRockets = true;
            this.steerClimb(localPlayer);
            if (this.gliding(localPlayer)) {
                this.go(this.flightStateForHeight(localPlayer));
            } else {
                this.preselectRocket(minecraft, localPlayer);
                if (!this.busy()) {
                    if (localPlayer.onGround()) {
                        if (this.tickCount - this.lastJumpTick >= 6) {
                            this.wantJump = true;
                            this.lastJumpTick = this.tickCount;
                        }
                    } else if (this.airTicks >= 2
                            && this.tickCount - this.lastGlideTry >= 2
                            && !this.glideStale) {
                        this.glideViaJump(localPlayer);
                        this.lastGlideTry = this.tickCount;
                    }

                    if (this.tickCount - this.stateStart > 120) {
                        this.equipAttempts = 0;
                        this.go(AutoElytraMace.State.EQUIP);
                    }
                }
            }
        }
    }

    private boolean tickRide(Minecraft minecraft, LocalPlayer localPlayer) {
        if (this.target != null
                && !localPlayer.onGround()
                && this.tickCount - this.rideStart <= 80) {
            double d = localPlayer.getDeltaMovement().y;
            if (d > 0.15) {
                this.rideLaunched = true;
            }

            if (!this.rideLaunched && this.tickCount - this.rideStart > 14) {
                this.burstRide = false;
                this.useRockets = true;
                return false;
            }

            double e = this.height(localPlayer);
            double f = this.ascentThreshold();
            int i = 2 + (d > 1.0 ? 2 : 0);
            boolean bl = this.rideLaunched && (d <= 0.2 || e + riseOver(d, i) >= f);
            if (!bl && localPlayer.isFallFlying()) {
                this.steerClimb(localPlayer);
            } else {
                this.steerDive(localPlayer);
            }

            this.preselectRocket(minecraft, localPlayer);
            if (this.gliding(localPlayer)) {
                this.burstRide = false;
                this.committed = true;
                this.diveForce = true;
                String string = String.valueOf(String.format("%.2f", d));
                this.dbg("ride over, diving vy=" + string);
                this.go(AutoElytraMace.State.DIVE);
                this.tickDive(minecraft, localPlayer);
                return true;
            }

            if (bl && !this.glideStale && this.tickCount - this.lastGlideTry >= 2) {
                String string4 = String.format("%.1f", e);
                String string5 = String.format("%.1f", f);
                String string3 = String.valueOf(String.format("%.2f", d));
                String string2 = String.valueOf(string5);
                String string1 = String.valueOf(string4);
                this.dbg("ride: glide at height=" + string1 + " (set " + string2 + ") vy=" + string3);
                this.glideViaJump(localPlayer);
                this.lastGlideTry = this.tickCount;
            }

            return true;
        } else {
            this.burstRide = false;
            this.useRockets = true;
            return false;
        }
    }

    private void glideViaJump(LocalPlayer localPlayer) {
        if (this.glideTries++ >= 4) {
            this.startGliding(localPlayer);
            this.glideTries = 0;
        } else {
            this.wantJump = true;
        }
    }

    private AutoElytraMace.State flightStateForHeight(LocalPlayer localPlayer) {
        if (this.target != null && this.climbedEnough(localPlayer)) {
            this.committed = false;
            return AutoElytraMace.State.DIVE;
        } else {
            return AutoElytraMace.State.ASCEND;
        }
    }

    private void tickAscend(Minecraft minecraft, LocalPlayer localPlayer) {
        if (!this.gliding(localPlayer)) {
            this.go(AutoElytraMace.State.LAUNCH);
        } else {
            double d = this.height(localPlayer);
            double e = this.ascentThreshold();
            boolean bl = this.climbedEnough(localPlayer);
            Vec3 vec3 = localPlayer.getDeltaMovement();
            double f = vec3.length();
            boolean bl1 =
                    this.windBurst > 0
                            && !this.useRockets
                            && vec3.y < 0.0
                            && d >= Math.min(e, 10.0);
            if (!this.useRockets
                    && !bl
                    && !bl1
                    && (this.hitTick < 0 || this.tickCount - this.hitTick > 12 || vec3.y < 0.3)
                    && this.tickCount - this.stateStart > 3) {
                this.useRockets = true;
            }

            if (this.target == null || !bl && !bl1) {
                if (!this.useRockets
                        && !bl
                        && vec3.y < -0.1
                        && (this.windBurst <= 0
                                || vec3.y < -0.4
                                        && this.groundDistance(minecraft, localPlayer)
                                                < this.num("Safe Altitude", 6.0))) {
                    this.useRockets = true;
                }

                float g =
                        this.target != null
                                ? yawTo(localPlayer, centre(this.target))
                                : this.wantYaw;
                float h;
                if (bl) {
                    h = 6.0F;
                } else if (!this.useRockets) {
                    h = -45.0F;
                } else {
                    h = -((float) this.num("Ascent Pitch", 85.0));
                }

                this.aim(g, h, 1.0F);
                this.tryRocket(
                        minecraft,
                        localPlayer,
                        f,
                        this.useRockets && !this.rocketActive(minecraft, localPlayer));
            } else {
                this.committed = false;
                this.go(AutoElytraMace.State.DIVE);
            }
        }
    }

    private void tickDive(Minecraft minecraft, LocalPlayer localPlayer) {
        if (!this.gliding(localPlayer)) {
            this.go(AutoElytraMace.State.LAUNCH);
        } else if (this.target == null) {
            this.useRockets = true;
            this.go(AutoElytraMace.State.ASCEND);
        } else {
            Vec3 vec3 = localPlayer.getDeltaMovement();
            double d = vec3.length();
            double e = distanceToBox(localPlayer, this.target);
            double f = localPlayer.entityInteractionRange();
            int i = this.swapWait();
            Vec3 vec31 = localPlayer.getEyePosition();
            Vec3 vec32 = this.aimPoint(this.target, localPlayer.position(), 0);
            double g = vec32.x - vec31.x;
            double h = vec32.z - vec31.z;
            double j = Math.sqrt(g * g + h * h);
            double k = Math.max(1.0, vec31.y - vec32.y);
            double l = this.groundDistance(minecraft, localPlayer);
            float m = (float) this.num("Dive Min Pitch", 40.0);
            double n = k / Math.tan(Math.toRadians(Math.max(5.0, m))) * 1.1;
            if (!this.committed && j <= n) {
                this.committed = true;
            }

            if (this.committed && j > n * 1.7) {
                this.committed = false;
            }

            if (this.diveForce && j <= n * 2.5 + 8.0) {
                this.committed = true;
            }

            this.planFirst = this.planLast = -1;
            if (this.committed && e <= f + 20.0) {
                this.plan(minecraft, localPlayer);
            }

            double o = Math.max(this.num("Unequip Distance", 12.0), f + d * i + 1.0);
            if (this.planFirst >= 0
                    && this.planFirst <= i + 1
                    && this.planLast >= i
                    && this.planLast > this.planFirst
                    && vec3.y <= -0.8
                    && l + vec3.y * (i + 1) > 0.5
                    && e <= o) {
                this.unequipAttempts = 0;
                this.diveForce = false;
                String string5 = String.format("%.1f", e);
                String string6 = String.format("%.2f", vec3.y);
                String string7 = String.format("%.1f", localPlayer.fallDistance);
                int t = this.planFirst;
                String string4 = String.valueOf(this.planLast);
                String string3 = String.valueOf(t);
                String string2 = String.valueOf(string7);
                String string1 = String.valueOf(string6);
                String string = String.valueOf(string5);
                this.dbg(
                        "unequip at dist="
                                + string
                                + " vy="
                                + string1
                                + " fall="
                                + string2
                                + " window="
                                + string3
                                + "-"
                                + string4);
                this.queue.clear();
                this.go(AutoElytraMace.State.UNEQUIP);
                this.tickUnequip(minecraft, localPlayer);
            } else if (this.planFirst <= i + 1
                    && vec3.y < 0.0
                    && l < Math.max(this.num("Safe Altitude", 6.0) * 0.5, -vec3.y * 3.5)) {
                this.dbg("no hit from here, climbing again");
                this.committed = false;
                this.diveForce = false;
                this.useRockets = true;
                this.go(AutoElytraMace.State.ASCEND);
                this.tickAscend(minecraft, localPlayer);
            } else {
                boolean bl = this.planFirst >= 0 && this.planFirst <= i + 4;
                if (bl
                        && this.maceSlot >= 0
                        && selected(localPlayer) != this.maceSlot
                        && !this.busy()) {
                    int p = this.maceSlot;
                    this.enqueue(
                            AutoElytraMace.Kind.SLOT,
                            () -> this.select(minecraft, localPlayer, p),
                            true);
                }

                boolean bl3 = this.rocketActive(minecraft, localPlayer);
                boolean bl1 = vec3.y > 0.3 && this.climbedEnough(localPlayer);
                if (!this.committed && !bl1) {
                    float s =
                            (float)
                                    clampD(
                                            (this.height(localPlayer) - this.ascentThreshold())
                                                    * 0.5,
                                            -20.0,
                                            14.0);
                    this.aim(lookAt(vec31, vec32)[0], s, 1.0F);
                } else {
                    float[] q =
                            lookAt(
                                    Vec3.ZERO,
                                    this.steerLook(minecraft, localPlayer, e > 10.0 ? m : 0.0F));
                    this.aim(q[0], q[1], 1.0F);
                }

                if (!this.serverRocket(2) && !bl) {
                    if (!bl3 || this.committed) {
                        if (bl3 && e > f + 3.0) {
                            this.tryRocket(minecraft, localPlayer, 0.0, this.boosts(), true, 1.7);
                        } else {
                            Vec3 vec33 =
                                    AimAssist.getRotationVector(
                                            this.curPitch(localPlayer), this.curYaw(localPlayer));
                            double r = Math.max(0.0, vec3.dot(vec33));
                            boolean bl2 = this.boosts() || bl1;
                            if (!this.committed && !bl1) {
                                this.tryRocket(minecraft, localPlayer, r, d < 1.2, true, 1.7);
                            } else {
                                this.tryRocket(
                                        minecraft, localPlayer, r, bl2 && e > f + 3.0, true, 1.7);
                            }
                        }
                    }
                }
            }
        }
    }

    private void tickUnequip(Minecraft minecraft, LocalPlayer localPlayer) {
        if (this.target == null) {
            this.go(AutoElytraMace.State.ASCEND);
        } else {
            this.steerIn(minecraft, localPlayer);
            if (!this.busy()) {
                if (wornElytra(localPlayer)) {
                    if (this.unequipAttempts++ >= 4) {
                        this.fail("Couldn't take the elytra off (is your inventory full?).");
                        return;
                    }

                    this.unequipDoneTick = -1;
                    this.enqueueUnequip(minecraft, localPlayer);
                } else {
                    this.unequipDoneTick = this.tickCount - 2;
                }

                if (this.maceSlot >= 0 && selected(localPlayer) != this.maceSlot) {
                    int i = this.maceSlot;
                    this.enqueue(
                            AutoElytraMace.Kind.SLOT,
                            () -> this.select(minecraft, localPlayer, i),
                            true);
                }

                this.pump(false);
                this.prevAttackDist = Double.MAX_VALUE;
                this.go(AutoElytraMace.State.ATTACK);
            }
        }
    }

    private Vec3 nextEyes(LocalPlayer localPlayer) {
        Vec3 vec3 = localPlayer.getDeltaMovement();
        double d = localPlayer.isFallFlying() ? vec3.y : (vec3.y - 0.08) * 0.98;
        double e = localPlayer.getY() - this.groundDistance(Minecraft.getInstance(), localPlayer);
        return new Vec3(
                localPlayer.getX() + vec3.x,
                Math.max(e, localPlayer.getY() + d) + localPlayer.getEyeHeight(),
                localPlayer.getZ() + vec3.z);
    }

    private double distanceNext(Vec3 vec3) {
        return closest(this.target.getBoundingBox().move(this.ahead(1)), vec3).distanceTo(vec3);
    }

    private void aimNext(Vec3 vec3, Vec3 vec31) {
        AABB aABB = this.target.getBoundingBox().move(vec31);
        aABB = aABB.deflate(aABB.getXsize() * 0.45, 0.2, aABB.getZsize() * 0.45);
        Vec3 vec32 = closest(aABB, vec3);
        if (!(vec3.distanceToSqr(vec32) < 0.01)) {
            float[] f = lookAt(vec3, vec32);
            this.aim(f[0], f[1], 3.0F, true);
        }
    }

    private void steerIn(Minecraft minecraft, LocalPlayer localPlayer) {
        if (!localPlayer.isFallFlying()) {
            this.aimAtTarget(localPlayer, 3.0F, true);
        } else {
            float[] f = lookAt(Vec3.ZERO, this.steerLook(minecraft, localPlayer, 0.0F));
            this.aim(f[0], f[1], 1.0F);
        }
    }

    private void tickAttack(Minecraft minecraft, LocalPlayer localPlayer) {
        if (this.target == null) {
            this.toReequipMiss(localPlayer, true);
        } else {
            Vec3 vec3 = localPlayer.getEyePosition();
            double d = closest(this.target.getBoundingBox(), vec3).distanceTo(vec3);
            double e = this.prevAttackDist;
            this.prevAttackDist = d;
            double f = localPlayer.entityInteractionRange() - 0.05;
            int i = this.unequipDoneTick < 0 ? 0 : this.tickCount - this.unequipDoneTick;
            boolean bl =
                    this.unequipDoneTick >= 0 && i >= this.swapWait() && !wornElytra(localPlayer);
            if (Debug.on("Auto Elytra Mace")) {
                String string7 = String.format("%.2f", d);
                boolean bl4 = localPlayer.onGround();
                String string8 = String.format("%.2f", localPlayer.fallDistance);
                String string9 = String.format("%.2f", localPlayer.getDeltaMovement().y);
                String string6 = String.valueOf(selected(localPlayer) == this.maceSlot);
                String string5 = String.valueOf(bl);
                String string4 = String.valueOf(string9);
                String string3 = String.valueOf(string8);
                String string2 = String.valueOf(bl4);
                String string1 = String.valueOf(string7);
                String string = String.valueOf(i);
                this.dbg(
                        "atk +"
                                + string
                                + " dist="
                                + string1
                                + " ground="
                                + string2
                                + " fall="
                                + string3
                                + " vy="
                                + string4
                                + " ready="
                                + string5
                                + " mace="
                                + string6);
            }

            Vec3 vec31 = this.nextEyes(localPlayer);
            boolean bl1 =
                    this.distanceNext(vec31) <= f
                            && vec31.y - localPlayer.getEyeHeight()
                                    > localPlayer.getY()
                                            - this.groundDistance(minecraft, localPlayer)
                                            + 0.05;
            if (!(this.distanceNext(vec31) <= f) && !(d <= f)) {
                this.steerIn(minecraft, localPlayer);
            } else {
                this.aimNext(vec31, this.ahead(1));
            }

            if (!this.busy()) {
                if (this.maceSlot < 0) {
                    this.toReequipMiss(localPlayer, true);
                } else if (selected(localPlayer) != this.maceSlot) {
                    int k = this.maceSlot;
                    this.enqueue(
                            AutoElytraMace.Kind.SLOT,
                            () -> this.select(minecraft, localPlayer, k),
                            true);
                } else {
                    if (bl
                            && d <= f
                            && distanceToBox(localPlayer, this.target) <= f
                            && !localPlayer.onGround()
                            && this.srvFall >= this.minFall()
                            && this.canHurt(0)
                            && !this.conflicts(AutoElytraMace.Kind.ATTACK)) {
                        boolean bl2 = !bl1 || i > this.swapWait();
                        boolean bl3 =
                                this.rayHits(
                                        localPlayer,
                                        this.target,
                                        bl2 ? f : f - 0.12,
                                        bl2 ? 0.06 : 0.16);
                        if (!bl3 && bl2) {
                            this.aimNext(vec3, Vec3.ZERO);
                            this.rotateNow(minecraft, localPlayer);
                            bl3 = this.rayHits(localPlayer, this.target, f, 0.06);
                        }

                        if (bl3) {
                            this.attack(minecraft, localPlayer);
                            return;
                        }
                    }

                    if (wornElytra(localPlayer)
                            && i >= 5
                            && this.tickCount - this.lastWearTick >= 2) {
                        if (this.unequipAttempts++ >= 4) {
                            this.fail("Couldn't take the elytra off.");
                        } else {
                            this.unequipDoneTick = -1;
                            this.enqueueUnequip(minecraft, localPlayer);
                        }
                    } else {
                        int j = (int) this.num("Attack Timeout", 20.0);
                        if (this.tickCount - this.stateStart > j) {
                            this.dbg("attack timed out");
                            this.toReequipMiss(localPlayer, true);
                        } else if (localPlayer.onGround()
                                && this.tickCount - this.stateStart >= 1) {
                            this.dbg("landed without a hit");
                            this.toReequipMiss(localPlayer, false);
                        } else {
                            if (bl && d > f + 1.0 && d > e + 0.3) {
                                this.dbg("flew past the target: re-equipping");
                                this.toReequipMiss(localPlayer, true);
                            }
                        }
                    }
                }
            }
        }
    }

    private void attack(Minecraft minecraft, LocalPlayer localPlayer) {
        String string2 = String.format("%.2f", distanceToBox(localPlayer, this.target));
        String string1 = String.valueOf(String.format("%.2f", localPlayer.fallDistance));
        String string = String.valueOf(string2);
        this.dbg("SMASH dist=" + string + " fall=" + string1);
        Targets.onHit(this.target);
        minecraft.gameMode.attack(localPlayer, this.target);
        Swings.attack(localPlayer);
        this.lastKindTick[AutoElytraMace.Kind.ATTACK.ordinal()] = this.tickCount;
        this.hitTick = this.tickCount;
        this.useRockets = this.windBurst <= 0;
        this.committed = false;
        this.burstRide = this.windBurst > 0 && this.validTarget(localPlayer, this.target);
        this.rideLaunched = false;
        this.rideStart = this.tickCount;
        this.toReequip(localPlayer, true);
    }

    private void toReequip(LocalPlayer localPlayer, boolean bl) {
        this.equipAttempts = bl ? 99 : 0;
        this.unequipAttempts = 0;
        this.unequipDoneTick = -1;
        this.go(AutoElytraMace.State.REEQUIP);
    }

    private void toReequipMiss(LocalPlayer localPlayer, boolean bl) {
        this.useRockets = true;
        this.burstRide = false;
        this.rideLaunched = false;
        this.diveForce = false;
        this.committed = false;
        this.toReequip(localPlayer, bl);
    }

    private void tickReequip(Minecraft minecraft, LocalPlayer localPlayer) {
        this.steerClimb(localPlayer);
        if (!this.busy()) {
            if (wornElytra(localPlayer)) {
                this.equipAttempts = 0;
                this.go(AutoElytraMace.State.LAUNCH);
                if (this.burstRide) {
                    this.tickLaunch(minecraft, localPlayer);
                }
            } else if (this.tickCount - this.lastWearTick >= 2) {
                if (this.equipAttempts == 99) {
                    this.equipAttempts = 3;
                } else if (++this.equipAttempts > 10) {
                    this.fail("Couldn't put the elytra back on.");
                    return;
                }

                boolean bl = !localPlayer.onGround();
                this.enqueueEquip(minecraft, localPlayer, bl);
                if (bl) {
                    this.pump(false);
                }

                if (wornElytra(localPlayer) && !this.busy()) {
                    this.equipAttempts = 0;
                    this.go(AutoElytraMace.State.LAUNCH);
                    this.tickLaunch(minecraft, localPlayer);
                }
            }
        }
    }

    private void enqueueEquip(Minecraft minecraft, LocalPlayer localPlayer, boolean bl) {
        int i = findInv(localPlayer, AutoElytraMace::usableElytra);
        if (i >= 0) {
            this.enqueue(
                    AutoElytraMace.Kind.CLICK,
                    () -> {
                        if (minecraft.gameMode != null) {
                            this.swapChest(minecraft, localPlayer, i);
                            this.lastKindTick[AutoElytraMace.Kind.CLICK.ordinal()] = this.tickCount;
                            this.lastWearTick = this.tickCount;
                        }
                    },
                    bl);
        }
    }

    private void enqueueUnequip(Minecraft minecraft, LocalPlayer localPlayer) {
        int i = findChestplate(localPlayer);
        this.enqueue(
                AutoElytraMace.Kind.CLICK,
                () -> {
                    if (minecraft.gameMode != null) {
                        if (i >= 0) {
                            this.swapChest(minecraft, localPlayer, i);
                        } else {
                            ContainerScreenHelper.shiftClick(
                                    minecraft.gameMode,
                                    localPlayer.inventoryMenu.containerId,
                                    6,
                                    localPlayer);
                        }

                        this.lastKindTick[AutoElytraMace.Kind.CLICK.ordinal()] = this.tickCount;
                        this.unequipDoneTick = this.tickCount;
                        this.glideStale = localPlayer.isFallFlying();
                        this.glideStaleTick = this.tickCount;
                        this.lastWearTick = this.tickCount;
                    }
                },
                true);
    }

    private static boolean isChestplate(ItemStack itemStack) {
        if (itemStack != null && !itemStack.isEmpty()) {
            for (Item item : chestplates()) {
                if (itemStack.is(item)) {
                    return true;
                }
            }

            return false;
        } else {
            return false;
        }
    }

    private void useHeld(Minecraft minecraft, LocalPlayer localPlayer) {
        if (minecraft.gameMode != null) {
            minecraft.gameMode.useItem(localPlayer, InteractionHand.MAIN_HAND);
            this.lastKindTick[AutoElytraMace.Kind.USE.ordinal()] = this.tickCount;
            this.burnStart = this.tickCount;
            Fireworks fireworks =
                    (Fireworks)
                            localPlayer
                                    .getInventory()
                                    .getItem(selected(localPlayer))
                                    .get(DataComponents.FIREWORKS);
            this.burnTicks = 10 * (1 + (fireworks == null ? 1 : fireworks.flightDuration()));
        }
    }

    private void swapChest(Minecraft minecraft, LocalPlayer localPlayer, int i) {
        if (minecraft.gameMode != null) {
            int j = localPlayer.inventoryMenu.containerId;
            if (i < 9) {
                ContainerScreenHelper.swapToHotbar(minecraft.gameMode, j, 6, i, localPlayer);
            } else {
                if (!localPlayer.inventoryMenu.getCarried().isEmpty()) {
                    return;
                }

                ContainerScreenHelper.pickup(minecraft.gameMode, j, i, localPlayer);
                ContainerScreenHelper.pickup(minecraft.gameMode, j, 6, localPlayer);
                ContainerScreenHelper.pickup(minecraft.gameMode, j, i, localPlayer);
            }
        }
    }

    private void startGliding(LocalPlayer localPlayer) {
        if (localPlayer.connection != null && !this.conflicts(AutoElytraMace.Kind.GLIDE)) {
            this.lastKindTick[AutoElytraMace.Kind.GLIDE.ordinal()] = this.tickCount;
            localPlayer.startFallFlying();
            localPlayer.connection.send(
                    new ServerboundPlayerCommandPacket(localPlayer, Action.START_FALL_FLYING));
        }
    }

    private boolean useRocketsAllowed() {
        return this.useRockets;
    }

    private void tryRocket(Minecraft minecraft, LocalPlayer localPlayer, double d, boolean bl) {
        this.tryRocket(minecraft, localPlayer, d, bl, false, this.num("Refire Speed", 1.3));
    }

    private void tryRocket(
            Minecraft minecraft,
            LocalPlayer localPlayer,
            double d,
            boolean bl,
            boolean bl1,
            double e) {
        if (bl && (bl1 || this.useRocketsAllowed()) && this.fwSlot >= 0 && !this.busy()) {
            if (this.gliding(localPlayer)) {
                if (this.tickCount - this.lastRocketTick >= (int) this.num("Firework Interval", 6.0)) {
                    if (!(d >= e)) {
                        if (!(Math.abs(this.wantPitch - this.curPitch(localPlayer)) > 22.0F)) {
                            this.lastRocketTick = this.tickCount;
                            int i = this.fwSlot;
                            int j;
                            if (selected(localPlayer) == i) {
                                j = this.tickCount;
                            } else {
                                this.enqueue(
                                        AutoElytraMace.Kind.SLOT,
                                        () -> this.select(minecraft, localPlayer, i),
                                        bl1);
                                j = this.tickCount + 1;
                            }

                            this.queue.add(
                                    new AutoElytraMace.Act(
                                            AutoElytraMace.Kind.USE,
                                            () -> {
                                                ItemStack itemStack =
                                                        localPlayer
                                                                .getInventory()
                                                                .getItem(selected(localPlayer));
                                                if (itemStack.is(Items.FIREWORK_ROCKET)) {
                                                    this.useHeld(minecraft, localPlayer);
                                                }
                                            },
                                            bl1,
                                            j,
                                            this.tickCount));
                        }
                    }
                }
            }
        }
    }

    private boolean busy() {
        return !this.queue.isEmpty();
    }

    private void enqueue(AutoElytraMace.Kind kind, Runnable runnable, boolean bl) {
        this.queue.add(new AutoElytraMace.Act(kind, runnable, bl, 0, this.tickCount));
    }

    private boolean conflicts(AutoElytraMace.Kind kind) {
        for (AutoElytraMace.Kind kind1 : AutoElytraMace.Kind.values()) {
            if (kind1 != kind && this.lastKindTick[kind1.ordinal()] == this.tickCount) {
                return true;
            }
        }

        return false;
    }

    private void pump(boolean bl) {
        long l = System.currentTimeMillis();

        while (!this.queue.isEmpty() && l >= this.nextActionAt) {
            AutoElytraMace.Act act = (AutoElytraMace.Act) this.queue.peek();
            if (act.notBefore() > this.tickCount
                    || act.kind() == AutoElytraMace.Kind.CLICK && !inputQuiet()) {
                break;
            }

            boolean bl1 = act.kind() == AutoElytraMace.Kind.USE && this.hookWorks;
            if (bl1 != bl || this.conflicts(act.kind())) {
                break;
            }

            this.queue.poll();

            try {
                act.run().run();
            } catch (Throwable throwable) {
            }

            this.nextActionAt = act.urgent() ? l : l + this.randomMs("Action Delay", 0, 20);
        }
    }

    private static boolean inputQuiet() {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (localPlayer == null) {
            return false;
        }

        Input input = localPlayer.input.keyPresses;
        return !localPlayer.isSprinting()
                && !input.forward()
                && !input.backward()
                && !input.left()
                && !input.right()
                && !input.jump()
                && !input.shift();
    }

    private static boolean usableElytra(ItemStack itemStack) {
        return itemStack != null
                && itemStack.is(Items.ELYTRA)
                && itemStack.getMaxDamage() - itemStack.getDamageValue() > 1;
    }

    private static boolean wornElytra(LocalPlayer localPlayer) {
        return usableElytra(localPlayer.getItemBySlot(EquipmentSlot.CHEST));
    }

    private static int selected(LocalPlayer localPlayer) {
        return InventoryHelper.getSelected(localPlayer.getInventory());
    }

    private void select(Minecraft minecraft, LocalPlayer localPlayer, int i) {
        if (i >= 0 && i <= 8) {
            if (selected(localPlayer) != i) {
                this.lastKindTick[AutoElytraMace.Kind.SLOT.ordinal()] = this.tickCount;
                InventoryHelper.setSelected(localPlayer.getInventory(), i);
                if (minecraft.gameMode != null) {
                    try {
                        AccessorCompat.ensureHasSentCarriedItem(minecraft.gameMode);
                    } catch (Throwable throwable) {
                        localPlayer.connection.send(new ServerboundSetCarriedItemPacket(i));
                    }
                }
            }
        }
    }

    private static int findHotbar(LocalPlayer localPlayer, Predicate<ItemStack> predicate) {
        Inventory inventory = localPlayer.getInventory();

        for (int i = 0; i < 9; i++) {
            ItemStack itemStack = inventory.getItem(i);
            if (!itemStack.isEmpty() && predicate.test(itemStack)) {
                return i;
            }
        }

        return -1;
    }

    private static int findInv(LocalPlayer localPlayer, Predicate<ItemStack> predicate) {
        int i = findHotbar(localPlayer, predicate);
        if (i >= 0) {
            return i;
        }

        Inventory inventory = localPlayer.getInventory();

        for (int j = 9; j < 36; j++) {
            ItemStack itemStack = inventory.getItem(j);
            if (!itemStack.isEmpty() && predicate.test(itemStack)) {
                return j;
            }
        }

        return -1;
    }

    private static int findChestplate(LocalPlayer localPlayer) {
        Inventory inventory = localPlayer.getInventory();

        for (Item item : chestplates()) {
            int i = findHotbar(localPlayer, itemStack -> itemStack.is(item));
            if (i >= 0) {
                return i;
            }

            for (int j = 9; j < 36; j++) {
                if (inventory.getItem(j).is(item)) {
                    return j;
                }
            }
        }

        return -1;
    }

    private void refreshLoadout(Minecraft minecraft, LocalPlayer localPlayer) {
        if (this.tickCount - this.loadoutTick >= 5) {
            this.loadoutTick = this.tickCount;
            int i = -1;
            int j = -1;
            Inventory inventory = localPlayer.getInventory();

            for (int k = 0; k < 9; k++) {
                ItemStack itemStack = inventory.getItem(k);
                if (!itemStack.isEmpty() && itemStack.is(Items.MACE)) {
                    int l = windBurstLevel(minecraft, itemStack);
                    if (l > j) {
                        j = l;
                        i = k;
                    }
                }
            }

            this.maceSlot = i;
            this.windBurst = Math.max(0, j);
            this.fwSlot =
                    findHotbar(localPlayer, itemStack1 -> itemStack1.is(Items.FIREWORK_ROCKET));
        }
    }

    private static int windBurstLevel(Minecraft minecraft, ItemStack itemStack) {
        try {
            var registry =
                    minecraft.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
            Holder holder = (Holder) registry.get(Enchantments.WIND_BURST).orElse(null);
            return holder == null
                    ? 0
                    : EnchantmentHelper.getItemEnchantmentLevel(holder, itemStack);
        } catch (Throwable throwable) {
            return 0;
        }
    }

    private boolean validTarget(LocalPlayer localPlayer, LivingEntity livingEntity) {
        return livingEntity != null
                && livingEntity != localPlayer
                && livingEntity.isAlive()
                && !livingEntity.isRemoved()
                && !livingEntity.isSpectator()
                && Targets.isTargetAllowed(livingEntity, localPlayer);
    }

    private void refreshTarget(Minecraft minecraft, LocalPlayer localPlayer) {
        double d = this.num("Target Range", 120.0);
        double e = d * d;
        boolean bl =
                this.state == AutoElytraMace.State.DIVE
                        || this.state == AutoElytraMace.State.UNEQUIP
                        || this.state == AutoElytraMace.State.ATTACK;
        if (!bl
                || !this.validTarget(localPlayer, this.target)
                || !(localPlayer.distanceToSqr(this.target) <= e * 1.5)) {
            LivingEntity livingEntity = null;
            double f = Double.MAX_VALUE;
            ArrayList<LivingEntity> arrayList = new ArrayList<>();
            Targets.collect(
                    minecraft,
                    d,
                    livingEntity2 -> this.validTarget(localPlayer, livingEntity2),
                    arrayList);

            for (LivingEntity livingEntity1 : (Iterable<LivingEntity>) arrayList) {
                double g = localPlayer.distanceToSqr(livingEntity1);
                if (g < f) {
                    f = g;
                    livingEntity = livingEntity1;
                }
            }

            this.target = livingEntity;
        }
    }

    private static Vec3 centre(LivingEntity livingEntity) {
        return livingEntity.getBoundingBox().getCenter();
    }

    private static Vec3 lerpTarget(LivingEntity livingEntity) {
        InterpolationHandler interpolationHandler = livingEntity.getInterpolation();
        PositionAndRotation positionAndRotation =
                interpolationHandler == null ? null : interpolationHandler.target();
        return positionAndRotation == null ? null : positionAndRotation.position();
    }

    private void trackLerp() {
        if (this.target == null) {
            this.lerpId = Integer.MIN_VALUE;
        } else {
            Vec3 vec3 = lerpTarget(this.target);
            if (vec3 == null) {
                this.lerpLeft = 0;
            } else if (this.target.getId() == this.lerpId && vec3.equals(this.lerpGoal)) {
                this.lerpLeft = Math.max(1, this.lerpLeft - 1);
            } else {
                this.lerpLeft = Math.max(1, this.target.getType().updateInterval());
            }

            this.lerpGoal = vec3;
            this.lerpId = this.target.getId();
        }
    }

    private Vec3 ahead(int i) {
        if (this.lerpGoal != null && this.lerpLeft > 0) {
            Vec3 vec3 = this.lerpGoal.subtract(this.target.position());
            return i <= this.lerpLeft
                    ? vec3.scale((double) i / this.lerpLeft)
                    : vec3.add(this.targetVelocity(this.target).scale(i - this.lerpLeft));
        } else {
            return this.targetVelocity(this.target).scale(this.lerpGoal == null ? 0.0 : i);
        }
    }

    private Vec3 targetVelocity(LivingEntity livingEntity) {
        if (!(Boolean) this.getSetting("Predict Target", true)) {
            return Vec3.ZERO;
        }

        double d = livingEntity.getX() - livingEntity.xo;
        double e = livingEntity.getY() - livingEntity.yo;
        double f = livingEntity.getZ() - livingEntity.zo;
        if (livingEntity.onGround()) {
            e = 0.0;
        }

        double g = Math.sqrt(d * d + e * e + f * f);
        if (g > 4.0) {
            double h = 4.0 / g;
            d *= h;
            e *= h;
            f *= h;
        }

        return new Vec3(d, e, f);
    }

    private static double distanceToBox(LocalPlayer localPlayer, LivingEntity livingEntity) {
        Vec3 vec3 = localPlayer.getEyePosition();
        AABB aABB = livingEntity.getBoundingBox();
        double d = Nums.clamp(vec3.x, aABB.minX, aABB.maxX);
        double e = Nums.clamp(vec3.y, aABB.minY, aABB.maxY);
        double f = Nums.clamp(vec3.z, aABB.minZ, aABB.maxZ);
        return Math.sqrt(vec3.distanceToSqr(d, e, f));
    }

    private boolean rayHits(
            LocalPlayer localPlayer, LivingEntity livingEntity, double d, double e) {
        Vec3 vec3 = localPlayer.getEyePosition();
        Vec3 vec31 =
                vec3.add(
                        AimAssist.getRotationVector(
                                        this.curPitch(localPlayer), this.curYaw(localPlayer))
                                .scale(d));
        Vec3 vec32 = this.targetVelocity(livingEntity);
        AABB aABB = livingEntity.getBoundingBox();
        double f = vec32.horizontalDistance();
        Vec3 vec33 = f < 0.001 ? Vec3.ZERO : new Vec3(vec32.x / f * e, 0.0, vec32.z / f * e);
        if (crosses(aABB, vec3, vec31)
                && crosses(aABB.move(vec33), vec3, vec31)
                && crosses(aABB.move(vec33.scale(-1.0)), vec3, vec31)) {
            Vec3 vec34 = aABB.clip(vec3, vec31).orElse(vec3);
            BlockHitResult blockHitResult =
                    Minecraft.getInstance()
                            .level
                            .clip(
                                    new ClipContext(
                                            vec3, vec34, Block.COLLIDER, Fluid.NONE, localPlayer));
            return blockHitResult.getType() == Type.MISS;
        } else {
            return false;
        }
    }

    private static boolean crosses(AABB aABB, Vec3 vec3, Vec3 vec31) {
        return aABB.contains(vec3) || aABB.clip(vec3, vec31).isPresent();
    }

    private double height(LocalPlayer localPlayer) {
        return this.target != null
                ? localPlayer.getY() - this.target.getY()
                : this.groundDistance(Minecraft.getInstance(), localPlayer);
    }

    private double ascentThreshold() {
        double d = this.windBurst > 0 ? this.num("Wind Burst Height", 10.0) : this.num("Ascent Height", 25.0);
        return Math.max(d, this.minFall() + 6.5);
    }

    private double minFall() {
        return Math.max(1.6, this.num("Min Fall Distance", 1.7));
    }

    private boolean climbedEnough(LocalPlayer localPlayer) {
        return this.height(localPlayer) + Math.max(0.0, localPlayer.getDeltaMovement().y) * 2.0
                >= this.ascentThreshold();
    }

    private boolean gliding(LocalPlayer localPlayer) {
        return localPlayer.isFallFlying() && !this.glideStale;
    }

    private boolean rocketActive(Minecraft minecraft, LocalPlayer localPlayer) {
        if (this.rocketTick == this.tickCount) {
            return this.rocketNear;
        }

        this.rocketTick = this.tickCount;
        this.rocketNear =
                !minecraft
                        .level
                        .getEntitiesOfClass(
                                FireworkRocketEntity.class,
                                localPlayer.getBoundingBox().inflate(2.5),
                                fireworkRocketEntity -> !fireworkRocketEntity.isRemoved())
                        .isEmpty();
        return this.rocketNear;
    }

    private boolean boosts() {
        return (Boolean) this.getSetting("Boost Dive", true) || this.windBurst > 0;
    }

    private boolean serverRocket(int i) {
        int j = this.tickCount + i - this.burnStart;
        return j >= 0 && j < this.burnTicks;
    }

    private void trackServer(LocalPlayer localPlayer) {
        double d = this.lastY - localPlayer.getY();
        this.lastY = localPlayer.getY();
        if (localPlayer.onGround()) {
            this.srvFall = 0.0;
        } else if (d > 0.0 && d < 8.0) {
            this.srvFall += d;
        }

        if (!localPlayer.isFallFlying()) {
            this.srvVel = localPlayer.getDeltaMovement();
        } else {
            this.srvVel =
                    serverStep(
                            this.srvVel,
                            AimAssist.getRotationVector(
                                    this.curPitch(localPlayer), this.curYaw(localPlayer)),
                            this.curPitch(localPlayer),
                            this.serverRocket(-1));
            if (this.srvVel.y > -0.5) {
                this.srvFall = Math.min(this.srvFall, 1.0);
            }

            this.srvFall = Math.min(this.srvFall, localPlayer.fallDistance);
        }
    }

    private static Vec3 serverStep(Vec3 vec3, Vec3 vec31, float f, boolean bl) {
        Vec3 vec32 = glideStep(vec3, vec31, f);
        return bl ? vec32.scale(0.5).add(vec31.scale(0.85)) : vec32;
    }

    private void preselectRocket(Minecraft minecraft, LocalPlayer localPlayer) {
        if (this.fwSlot >= 0
                && selected(localPlayer) != this.fwSlot
                && !this.busy()
                && !this.rocketActive(minecraft, localPlayer)) {
            int i = this.fwSlot;
            this.enqueue(
                    AutoElytraMace.Kind.SLOT, () -> this.select(minecraft, localPlayer, i), true);
        }
    }

    private Vec3 guide(Vec3 vec3, Vec3 vec31, Vec3 vec32, boolean bl, float f) {
        Vec3 vec33 = vec3.add(0.0, 0.4, 0.0);
        Vec3 vec34 = vec32.subtract(vec33.add(vec31));
        if (vec34.lengthSqr() < 1.0 || vec34.dot(vec32.subtract(vec33)) <= 0.0) {
            vec34 = vec32.subtract(vec33);
        }

        float[] g = lookAt(Vec3.ZERO, vec34);
        Vec3 vec35 = AimAssist.getRotationVector(Nums.clamp(g[1], f, 90.0F), g[0]);
        Vec3 vec36 = vec31.subtract(vec35.scale(vec31.dot(vec35)));
        double d = bl ? 0.5882352941176471 : 0.5;
        double e = vec36.length() * d;
        if (e < 1.0E-4) {
            return vec35;
        }

        double h = Math.min(e, vec32.distanceToSqr(vec33) < 64.0 ? 0.6 : 0.9);
        return vec36.scale(-d * h / e).add(vec35.scale(Math.sqrt(1.0 - h * h)));
    }

    private Vec3 steerLook(Minecraft minecraft, LocalPlayer localPlayer, float f) {
        Vec3 vec3 = localPlayer.position();
        Vec3 vec31 = localPlayer.getDeltaMovement();
        boolean bl = this.rocketActive(minecraft, localPlayer);
        byte b = 0;
        if (!this.silentMode) {
            Vec3 vec32 =
                    AimAssist.getRotationVector(
                            this.curPitch(localPlayer), this.curYaw(localPlayer));
            vec31 = glideStep(vec31, vec32, this.curPitch(localPlayer));
            vec3 = vec3.add(vec31);
            if (bl) {
                vec31 = vec31.scale(0.5).add(vec32.scale(0.85));
            }

            b = 1;
        }

        return this.guide(vec3, vec31, this.aimPoint(this.target, vec3, b), bl, f);
    }

    private static Vec3 glideStep(Vec3 vec3, Vec3 vec31, float f) {
        double d = Math.sqrt(vec31.x * vec31.x + vec31.z * vec31.z);
        double e = vec3.horizontalDistance();
        double g = Math.toRadians(f);
        double h = Math.cos(g) * Math.cos(g);
        double i = vec3.x;
        double j = vec3.y + 0.08 * (-1.0 + h * 0.75);
        double k = vec3.z;
        if (j < 0.0 && d > 0.0) {
            double l = j * -0.1 * h;
            i += vec31.x * l / d;
            j += l;
            k += vec31.z * l / d;
        }

        if (g < 0.0 && d > 0.0) {
            double m = e * -Math.sin(g) * 0.04;
            i -= vec31.x * m / d;
            j += m * 3.2;
            k -= vec31.z * m / d;
        }

        if (d > 0.0) {
            i += (vec31.x / d * e - i) * 0.1;
            k += (vec31.z / d * e - k) * 0.1;
        }

        return new Vec3(i * 0.99, j * 0.98, k * 0.99);
    }

    private void plan(Minecraft minecraft, LocalPlayer localPlayer) {
        this.planFirst = this.planLast = -1;
        boolean bl = this.rocketActive(minecraft, localPlayer);
        double d = localPlayer.entityInteractionRange() - 0.35;
        double e = localPlayer.getY() - this.groundDistance(minecraft, localPlayer);
        Vec3 vec3 = localPlayer.position();
        Vec3 vec31 = localPlayer.getDeltaMovement();
        Vec3 vec32 = this.targetVelocity(this.target);
        AABB aABB = this.target.getBoundingBox();
        float f = this.curYaw(localPlayer);
        float g = this.curPitch(localPlayer);
        double h = this.srvFall;
        Vec3 vec33 = this.srvVel;

        for (int i = 1; i <= 10; i++) {
            if (i > 1 || this.silentMode) {
                float[] j =
                        lookAt(
                                Vec3.ZERO,
                                this.guide(
                                        vec3,
                                        vec31,
                                        this.aimPoint(this.target, vec3, i - 1),
                                        bl,
                                        0.0F));
                f += this.stepOf(Mth.wrapDegrees(j[0] - f), 1.0F, false);
                g += this.stepOf(j[1] - g, 1.0F, false);
            }

            Vec3 vec35 = AimAssist.getRotationVector(g, f);
            vec31 = glideStep(vec31, vec35, g);
            vec3 = vec3.add(vec31);
            if (vec3.y <= e + 0.01) {
                return;
            }

            vec33 = serverStep(vec33, vec35, g, this.serverRocket(i - 1));
            h += Math.max(0.0, -vec31.y);
            if (vec33.y > -0.5) {
                h = Math.min(h, 1.0);
            }

            if (bl) {
                vec31 = vec31.scale(0.5).add(vec35.scale(0.85));
            }

            Vec3 vec34 = vec3.add(0.0, 0.4, 0.0);
            if (closest(aABB.move(vec32.scale(i)), vec34).distanceToSqr(vec34) <= d * d
                    && h >= this.minFall() + 0.5
                    && this.canHurt(i)) {
                if (this.planFirst < 0) {
                    this.planFirst = i;
                }

                this.planLast = i;
            } else if (this.planFirst >= 0) {
                return;
            }
        }
    }

    private boolean canHurt(int i) {
        return this.hitTick < 0 || this.tickCount + i - this.hitTick >= 11;
    }

    private Vec3 aimPoint(LivingEntity livingEntity, Vec3 vec3, int i) {
        AABB aABB = livingEntity.getBoundingBox();
        Vec3 vec31 =
                new Vec3(
                        (aABB.minX + aABB.maxX) * 0.5,
                        aABB.minY + (aABB.maxY - aABB.minY) * 0.8,
                        (aABB.minZ + aABB.maxZ) * 0.5);
        Vec3 vec32 = this.targetVelocity(livingEntity);
        vec31 = vec31.add(vec32.scale(i));
        return vec31.add(vec32.scale(clampD((vec31.distanceTo(vec3) - 2.5) / 1.6, 0.0, 8.0)));
    }

    private static Vec3 closest(AABB aABB, Vec3 vec3) {
        return new Vec3(
                Nums.clamp(vec3.x, aABB.minX, aABB.maxX),
                Nums.clamp(vec3.y, aABB.minY, aABB.maxY),
                Nums.clamp(vec3.z, aABB.minZ, aABB.maxZ));
    }

    private float stepOf(float f, float g, boolean bl) {
        float h = bl ? 1.0F : Nums.clamp((float) this.num("Smoothing", 0.6), 0.02F, 1.0F);
        float i = bl ? 1.0F : 1.0F - (float) Math.pow(1.0F - h, g);
        float j = (float) this.num("Rotation Speed", 60.0) * this.speedMul;
        float k = (bl ? Math.max(j, 120.0F) : j) * g;
        return Nums.clamp(f * i, -k, k);
    }

    private double groundDistance(Minecraft minecraft, LocalPlayer localPlayer) {
        if (this.groundTick == this.tickCount) {
            return this.groundVal;
        }

        this.groundTick = this.tickCount;
        Vec3 vec3 = localPlayer.position();
        Vec3 vec31 = vec3.add(0.0, -400.0, 0.0);
        BlockHitResult blockHitResult =
                minecraft.level.clip(
                        new ClipContext(vec3, vec31, Block.COLLIDER, Fluid.NONE, localPlayer));
        this.groundVal =
                blockHitResult.getType() == Type.MISS
                        ? 400.0
                        : vec3.y - blockHitResult.getLocation().y;
        return this.groundVal;
    }

    private static float[] lookAt(Vec3 vec3, Vec3 vec31) {
        Vec3 vec32 = vec31.subtract(vec3);
        double d = Math.sqrt(vec32.x * vec32.x + vec32.z * vec32.z);
        return new float[] {
            (float) (Math.atan2(-vec32.x, vec32.z) * 180.0 / Math.PI),
            (float) (Math.atan2(vec32.y, d) * -180.0 / Math.PI)
        };
    }

    private static float yawTo(LocalPlayer localPlayer, Vec3 vec3) {
        return lookAt(localPlayer.getEyePosition(), vec3)[0];
    }

    private boolean silentWanted() {
        return (Boolean) this.getSetting("Silent Rotations", false) && MoveFix.canFixRotation();
    }

    private float curYaw(LocalPlayer localPlayer) {
        return this.silentMode && this.vInit ? this.vYaw : localPlayer.getYRot();
    }

    private float curPitch(LocalPlayer localPlayer) {
        return this.silentMode && this.vInit ? this.vPitch : localPlayer.getXRot();
    }

    private void aim(float f, float g, float h) {
        this.aim(f, g, h, false);
    }

    private void aim(float f, float g, float h, boolean bl) {
        this.wantYaw = f;
        this.wantPitch = Nums.clamp(g, -90.0F, 90.0F);
        this.speedMul = h;
        this.snap = bl;
        this.steer = true;
    }

    private void aimAtTarget(LocalPlayer localPlayer, float f, boolean bl) {
        if (this.target != null) {
            Vec3 vec3 = localPlayer.getEyePosition();
            AABB aABB = this.target.getBoundingBox().deflate(0.1);
            Vec3 vec31 =
                    new Vec3(
                            Nums.clamp(vec3.x, aABB.minX, aABB.maxX),
                            Nums.clamp(vec3.y, aABB.minY, aABB.maxY),
                            Nums.clamp(vec3.z, aABB.minZ, aABB.maxZ));
            if (vec3.distanceToSqr(vec31) < 0.01) {
                vec31 = centre(this.target);
            }

            float[] g = lookAt(vec3, vec31);
            this.aim(g[0], g[1], f, bl);
        }
    }

    private void steerClimb(LocalPlayer localPlayer) {
        if (this.burstRide && this.target != null && !localPlayer.isFallFlying()) {
            this.steerDive(localPlayer);
        } else {
            float f = this.target != null ? yawTo(localPlayer, centre(this.target)) : this.wantYaw;
            this.aim(f, -((float) this.num("Ascent Pitch", 85.0)), 1.0F);
        }
    }

    private void steerDive(LocalPlayer localPlayer) {
        if (this.target != null) {
            Vec3 vec3 = localPlayer.getEyePosition();
            double d = Math.max(1.0, vec3.distanceTo(centre(this.target)));
            Vec3 vec31 =
                    centre(this.target)
                            .add(this.targetVelocity(this.target).scale(clampD(d / 1.5, 0.0, 6.0)));
            float[] f = lookAt(vec3, vec31);
            this.aim(f[0], Nums.clamp(f[1], (float) this.num("Dive Min Pitch", 40.0), 90.0F), 2.5F);
        }
    }

    private void onFrame() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer localPlayer = minecraft.player;
        if (this.isEnabled()
                && this.steer
                && localPlayer != null
                && this.state != AutoElytraMace.State.IDLE) {
            boolean bl = this.silentWanted();
            if (bl != this.silentMode) {
                this.silentMode = bl;
                this.vInit = false;
                this.residYaw = this.residPitch = 0.0F;
                this.lastFrameNs = 0L;
            }

            if (bl && !this.vInit) {
                this.vYaw = localPlayer.getYRot();
                this.vPitch = localPlayer.getXRot();
                this.vInit = true;
            }

            long l = System.nanoTime();
            if (this.lastFrameNs == 0L) {
                this.lastFrameNs = l;
                if (bl) {
                    AimAssist.setSilentRotation(this.vYaw, this.vPitch);
                }
            } else {
                long m = this.lastFrameNs;
                this.lastFrameNs = l;
                if (bl) {
                    AimAssist.setSilentRotation(this.vYaw, this.vPitch);
                } else if (this.stepOpen) {
                    double d = 5.0E7 - (Math.max(m, this.stepNs) - this.stepNs);
                    float f =
                            d <= 0.0
                                    ? 1.0F
                                    : (float) clampD((l - Math.max(m, this.stepNs)) / d, 0.0, 1.0);
                    this.applyRotation(
                            minecraft,
                            localPlayer,
                            Mth.wrapDegrees(this.stepYaw - localPlayer.getYRot()) * f,
                            (this.stepPitch - localPlayer.getXRot()) * f);
                }
            }
        } else {
            this.lastFrameNs = 0L;
            this.vInit = false;
        }
    }

    private void rotateNow(Minecraft minecraft, LocalPlayer localPlayer) {
        if (this.steer && this.steppedTick != this.tickCount) {
            this.steppedTick = this.tickCount;
            this.silentMode = this.silentWanted();
            if (this.silentMode && !this.vInit) {
                this.vYaw = localPlayer.getYRot();
                this.vPitch = localPlayer.getXRot();
                this.vInit = true;
            }

            this.turn(minecraft, localPlayer, 1.0F);
            if (this.silentMode) {
                AimAssist.setSilentRotation(this.vYaw, this.vPitch);
            }
        }
    }

    private static boolean customCurve() {
        ModuleBase moduleBase = ModuleRegistry.get("Custom Rotations");
        return moduleBase != null && moduleBase.isEnabled() && CustomRotations.active();
    }

    private void openStep(LocalPlayer localPlayer) {
        this.stepOpen = false;
        if (this.steer && this.steppedTick != this.tickCount) {
            float f = localPlayer.getYRot();
            float g = localPlayer.getXRot();
            float h = Mth.wrapDegrees(this.wantYaw - f);
            this.stepYaw = f + this.stepOf(h, 1.0F, this.snap);
            this.stepPitch =
                    Nums.clamp(g + this.stepOf(this.wantPitch - g, 1.0F, this.snap), -90.0F, 90.0F);
            if (!this.snap && customCurve()) {
                float[] i =
                        CustomRotations.shape(
                                this, f, g, f + h, this.wantPitch, this.stepYaw, this.stepPitch);
                this.stepYaw = i[0];
                this.stepPitch = Nums.clamp(i[1], -90.0F, 90.0F);
            }

            this.stepNs = System.nanoTime();
            this.stepOpen = true;
        }
    }

    private void closeStep(Minecraft minecraft, LocalPlayer localPlayer) {
        if (this.stepOpen) {
            this.stepOpen = false;
            this.applyRotation(
                    minecraft,
                    localPlayer,
                    Mth.wrapDegrees(this.stepYaw - localPlayer.getYRot()),
                    this.stepPitch - localPlayer.getXRot());
        }
    }

    private void turn(Minecraft minecraft, LocalPlayer localPlayer, float f) {
        float g = this.curYaw(localPlayer);
        float h = this.curPitch(localPlayer);
        float i = Mth.wrapDegrees(this.wantYaw - g);
        float j = this.stepOf(i, f, this.snap);
        float k = this.stepOf(this.wantPitch - h, f, this.snap);
        if (!this.snap && customCurve()) {
            float[] l = CustomRotations.shape(this, g, h, g + i, this.wantPitch, g + j, h + k);
            j = l[0] - g;
            k = Nums.clamp(l[1], -90.0F, 90.0F) - h;
        }

        if (this.silentMode) {
            this.vYaw += j;
            this.vPitch = Nums.clamp(this.vPitch + k, -90.0F, 90.0F);
        } else {
            this.applyRotation(minecraft, localPlayer, j, k);
        }
    }

    private void applyRotation(Minecraft minecraft, LocalPlayer localPlayer, float f, float g) {
        float h = mouseStep(minecraft);
        float i = f + this.residYaw;
        float j = g + this.residPitch;
        float k = h > 0.0F ? Math.round(i / h) * h : i;
        float l = h > 0.0F ? Math.round(j / h) * h : j;
        this.residYaw = i - k;
        this.residPitch = j - l;
        if (k != 0.0F || l != 0.0F) {
            float m = Nums.clamp(localPlayer.getXRot() + l, -90.0F, 90.0F);
            float n = m - localPlayer.getXRot();
            localPlayer.setYRot(localPlayer.getYRot() + k);
            localPlayer.setXRot(m);
            localPlayer.yRotO += k;
            localPlayer.xRotO += n;
        }
    }

    private static float mouseStep(Minecraft minecraft) {
        try {
            double d = (Double) minecraft.options.sensitivity().get();
            float f = (float) d * 0.6F + 0.2F;
            return f * f * f * 8.0F * 0.15F;
        } catch (Throwable throwable) {
            return 0.15F;
        }
    }

    private void onMove(MoveFix.EventMovementInput eventMovementInput) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer localPlayer = minecraft.player;
        if (this.restoreSlot >= 0) {
            int i = this.restoreSlot;
            this.restoreSlot = -1;
            if (localPlayer != null && minecraft.gameMode != null) {
                this.select(minecraft, localPlayer, i);
            }
        }

        if (this.isEnabled() && this.state != AutoElytraMace.State.IDLE) {
            this.hookWorks = true;
            this.lastInputTick = this.tickCount;
            if (this.postArmed) {
                this.postArmed = false;
                if (localPlayer != null && minecraft.gui.screen() == null) {
                    this.pump(true);
                }
            }

            eventMovementInput.forward =
                    eventMovementInput.back =
                            eventMovementInput.left = eventMovementInput.right = false;
            eventMovementInput.jump = eventMovementInput.sneak = eventMovementInput.sprint = false;
            if (this.wantJump) {
                boolean bl =
                        localPlayer != null
                                && !localPlayer.onGround()
                                && !localPlayer.isFallFlying();
                if (!bl) {
                    eventMovementInput.jump = true;
                    this.wantJump = false;
                } else if (!this.conflicts(AutoElytraMace.Kind.GLIDE)) {
                    eventMovementInput.jump = true;
                    this.wantJump = false;
                    this.lastKindTick[AutoElytraMace.Kind.GLIDE.ordinal()] = this.tickCount;
                }
            }
        }
    }

    private int swapWait() {
        return (int) clampD(Math.round(this.num("Swap Wait", 2.0)), 1.0, 4.0);
    }

    private double num(String string, double d) {
        Double double1 = (Double) this.getSetting(string, d);
        return double1 == null ? d : double1;
    }

    private long randomMs(String string, int i, int j) {
        String string1 = String.valueOf(string);
        int k = (Integer) this.getSetting(string1 + "_lo", i);
        String string2 = String.valueOf(string);
        int l = (Integer) this.getSetting(string2 + "_hi", j);
        return l <= k ? k : k + this.rng.nextInt(l - k + 1);
    }

    private static double clampD(double d, double e, double f) {
        return d < e ? e : Math.min(d, f);
    }

    private record Act(
            AutoElytraMace.Kind kind, Runnable run, boolean urgent, int notBefore, int born) {}

    private enum Kind {
        SLOT,
        USE,
        CLICK,
        ATTACK,
        GLIDE;

        private static AutoElytraMace.Kind[] $values() {
            return new AutoElytraMace.Kind[] {SLOT, USE, CLICK, ATTACK, GLIDE};
        }

    }

    private enum State {
        IDLE,
        EQUIP,
        LAUNCH,
        ASCEND,
        DIVE,
        UNEQUIP,
        ATTACK,
        REEQUIP;

        private static AutoElytraMace.State[] $values() {
            return new AutoElytraMace.State[] {
                IDLE, EQUIP, LAUNCH, ASCEND, DIVE, UNEQUIP, ATTACK, REEQUIP
            };
        }

    }
}
