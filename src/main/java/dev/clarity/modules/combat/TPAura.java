package dev.clarity.modules.combat;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import dev.clarity.PerFrameEvents;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.utility.Targets;
import dev.clarity.util.DirectSend;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class TPAura extends ModuleBase {
    private static TPAura instance;
    private static final int SERVER_TICK_PACKETS = 5;
    private static final double REACH = 3.0;
    private volatile LivingEntity target;
    private double angle = 0.0;
    private final Map<Integer, Integer> unreachable = new HashMap<>();
    private final Random rng = new Random();
    private long windowStart;
    private int windowPackets;
    private Vec3 windowOrigin;
    private float needed = -1.0F;
    private long fireAt = -1L;

    public TPAura() {
        super("TP Aura", "Combat");
        instance = this;
        PerFrameEvents.register(this::onFrame);
    }

    public static LivingEntity getTarget() {
        TPAura tPAura = instance;
        return tPAura != null && tPAura.isEnabled() ? tPAura.target : null;
    }

    @Override
    public void onDisable() {
        this.target = null;
        this.windowOrigin = null;
    }

    private void onFrame() {
        Minecraft minecraft = Minecraft.getInstance();
        LivingEntity livingEntity = this.target;
        if (this.isEnabled()
                && minecraft.player != null
                && livingEntity != null
                && livingEntity.isAlive()) {
            float[] f =
                    AimAssist.lookAt(
                            minecraft.player.getEyePosition(),
                            livingEntity.getBoundingBox().getCenter());
            AimAssist.setSilentRotation(f[0], f[1]);
        }
    }

    private void openWindow(LocalPlayer localPlayer) {
        long l = System.currentTimeMillis();
        if (this.windowOrigin != null && l - this.windowStart < 50L) {
            this.windowPackets++;
        } else {
            this.windowStart = l;
            this.windowPackets = 1;
            this.windowOrigin = localPlayer.position();
        }
    }

    private int budgetLeft() {
        return 5 - this.windowPackets;
    }

    private double allowance() {
        return Math.sqrt(100.0 * (this.windowPackets + 1)) * 0.92;
    }

    private boolean allowed(Vec3 vec3) {
        return this.windowOrigin.distanceTo(vec3) <= this.allowance();
    }

    private boolean attackReady(LocalPlayer localPlayer, LivingEntity livingEntity) {
        if ((Boolean) this.getSetting("Check Shielding", true) && livingEntity.isBlocking()) {
            this.needed = -1.0F;
            this.fireAt = -1L;
            return false;
        }

        float f = (Float) this.getSetting("Cooldown Threshold_lo", 0.85F);
        float g = (Float) this.getSetting("Cooldown Threshold_hi", 1.0F);
        if (this.needed < 0.0F) {
            this.needed = f + this.rng.nextFloat() * Math.max(0.0F, g - f);
        }

        if (localPlayer.getAttackStrengthScale(0.0F) < this.needed) {
            this.fireAt = -1L;
            return false;
        }

        long l = System.currentTimeMillis();
        if (this.fireAt < 0L) {
            int i = (Integer) this.getSetting("Extra Delay_lo", 0);
            int j = (Integer) this.getSetting("Extra Delay_hi", 0);
            this.fireAt = l + (long) (i + (j > i ? this.rng.nextDouble() * (j - i) : 0.0));
        }

        return l >= this.fireAt;
    }

    private void attacked() {
        this.needed = -1.0F;
        this.fireAt = -1L;
    }

    private static boolean inReach(LocalPlayer localPlayer, Vec3 vec3, LivingEntity livingEntity) {
        Vec3 vec31 = vec3.add(0.0, localPlayer.getEyeHeight(), 0.0);
        return vec31.distanceToSqr(closest(livingEntity.getBoundingBox(), vec31)) <= 9.0;
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer localPlayer = minecraft.player;
        if (localPlayer != null
                && minecraft.level != null
                && minecraft.gameMode != null
                && minecraft.gui.screen() == null) {
            if ((Boolean) this.getSetting("Only Weapon", false)
                    && !KillAura.isWeapon(localPlayer.getMainHandItem())) {
                this.target = null;
            } else {
                this.unreachable.values().removeIf(integer -> integer <= localPlayer.tickCount);
                LivingEntity livingEntity = this.pickTarget(localPlayer, minecraft);
                this.target = livingEntity;
                if (livingEntity != null) {
                    this.openWindow(localPlayer);
                    Vec3 vec3 = localPlayer.position();
                    Vec3 vec31 =
                            livingEntity
                                    .position()
                                    .add(0.0, (Double) this.getSetting("Height Offset", 0.0), 0.0);
                    boolean bl = this.attackReady(localPlayer, livingEntity);
                    boolean bl1 = false;
                    int i = 0;
                    if (bl && inReach(localPlayer, vec3, livingEntity)) {
                        KillAura.attack(minecraft, livingEntity);
                        this.attacked();
                        bl1 = true;
                    }

                    int j = (Integer) this.getSetting("Teleports Per Tick", 4);
                    int k = Math.min(j, this.budgetLeft());

                    for (int l = 0; l < k; l++) {
                        Vec3 vec32 = this.nextPoint(localPlayer, vec31);
                        if (vec32 == null) {
                            break;
                        }

                        Vec3 vec33 = vec32;
                        if (!this.allowed(vec33) || vec3.distanceTo(vec33) > 9.5) {
                            Vec3 vec34 = vec32.subtract(vec3);
                            double d = vec34.length();
                            double e = 0.0;
                            double f = Math.min(d, 9.5);

                            for (int m = 0; m < 12; m++) {
                                double g = (e + f) / 2.0;
                                if (this.allowed(vec3.add(vec34.scale(g / d)))) {
                                    e = g;
                                } else {
                                    f = g;
                                }
                            }

                            if (e < 0.5) {
                                break;
                            }

                            vec33 = vec3.add(vec34.scale(e / d));
                            if (!free(localPlayer, vec33)) {
                                break;
                            }
                        }

                        this.send(localPlayer, vec33, livingEntity);
                        vec3 = vec33;
                        i++;
                        if (!bl1 && bl && inReach(localPlayer, vec3, livingEntity)) {
                            localPlayer.setPos(vec3);
                            KillAura.attack(minecraft, livingEntity);
                            this.attacked();
                            bl1 = true;
                        }
                    }

                    if (i == 0 && !bl1 && !inReach(localPlayer, vec3, livingEntity)) {
                        this.unreachable.put(livingEntity.getId(), localPlayer.tickCount + 40);
                        this.target = null;
                    } else {
                        localPlayer.setPos(vec3);
                        localPlayer.setDeltaMovement(0.0, 0.0, 0.0);
                        localPlayer.resetFallDistance();
                        float[] h =
                                AimAssist.lookAt(
                                        vec3.add(0.0, localPlayer.getEyeHeight(), 0.0),
                                        livingEntity.getBoundingBox().getCenter());
                        AimAssist.setSilentRotation(h[0], h[1]);
                    }
                }
            }
        } else {
            this.target = null;
        }
    }

    private LivingEntity pickTarget(LocalPlayer localPlayer, Minecraft minecraft) {
        double d = (Double) this.getSetting("Range", 16.0);
        double e = d * d;
        boolean bl = (Boolean) this.getSetting("Through Walls", true);
        ArrayList<Entity> arrayList = new ArrayList<>();

        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof LivingEntity livingEntity
                    && !(entity.distanceToSqr(localPlayer) > e)
                    && !this.unreachable.containsKey(entity.getId())
                    && (bl || localPlayer.hasLineOfSight(livingEntity))
                    && Targets.isTargetAllowed(livingEntity, localPlayer)) {
                arrayList.add(livingEntity);
            }
        }

        return Targets.getTarget(arrayList, localPlayer);
    }

    private Vec3 nextPoint(LocalPlayer localPlayer, Vec3 vec3) {
        double d = (Double) this.getSetting("Radius", 2.5);
        double e = ((Integer) this.getSetting("Speed", 55)).intValue();

        for (int i = 0; i < 12; i++) {
            this.angle = (this.angle + Math.toRadians(e)) % (Math.PI * 2);
            Vec3 vec31 =
                    new Vec3(
                            vec3.x + Math.cos(this.angle) * d,
                            vec3.y,
                            vec3.z + Math.sin(this.angle) * d);
            if (free(localPlayer, vec31)) {
                return vec31;
            }
        }

        return null;
    }

    private static boolean free(LocalPlayer localPlayer, Vec3 vec3) {
        AABB aABB = localPlayer.getBoundingBox().move(vec3.subtract(localPlayer.position()));
        return localPlayer.level().noCollision(localPlayer, aABB);
    }

    private void send(LocalPlayer localPlayer, Vec3 vec3, LivingEntity livingEntity) {
        float[] f =
                AimAssist.lookAt(
                        vec3.add(0.0, localPlayer.getEyeHeight(), 0.0),
                        livingEntity.getBoundingBox().getCenter());
        DirectSend.sendPosition(new PosRot(vec3.x, vec3.y, vec3.z, f[0], f[1], false, false));
        this.windowPackets++;
    }

    private static Vec3 closest(AABB aABB, Vec3 vec3) {
        return new Vec3(
                Math.max(aABB.minX, Math.min(vec3.x, aABB.maxX)),
                Math.max(aABB.minY, Math.min(vec3.y, aABB.maxY)),
                Math.max(aABB.minZ, Math.min(vec3.z, aABB.maxZ)));
    }
}
