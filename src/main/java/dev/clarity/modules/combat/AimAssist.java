package dev.clarity.modules.combat;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;
import dev.clarity.PerFrameEvents;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.client.CustomRotations;
import dev.clarity.modules.utility.Targets;
import dev.clarity.modules.visual.FlagTrace;
import dev.clarity.util.RotDebug;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class AimAssist extends ModuleBase {
    private long lastFrameTime = -1L;
    private static float silentServerYaw = 0.0F;
    private static float silentServerPitch = 0.0F;
    private static boolean hasSilentRotation = false;
    private static boolean hadSilentRotationLastFrame = false;
    private static boolean returningToVisual = false;
    private static boolean ownsSilent = false;
    private static boolean isActivelyTracking = false;
    private static volatile LivingEntity currentTarget = null;
    public static float lastInjectedYaw = 0.0F;
    public static float lastInjectedPitch = 0.0F;
    private static boolean pendingUseItem = false;
    private static float pendingUseItemYaw = 0.0F;
    private static float pendingUseItemPitch = 0.0F;
    private static volatile AimAssist INSTANCE;

    public static LivingEntity getCurrentTarget() {
        LivingEntity livingEntity = currentTarget;
        if (livingEntity == null || livingEntity.isAlive() && !livingEntity.isRemoved()) {
            return livingEntity;
        }

        currentTarget = null;
        return null;
    }

    public static void releaseSharedTarget() {
        AimAssist aimAssist = INSTANCE;
        if (aimAssist == null || !aimAssist.isEnabled()) {
            currentTarget = null;
        }
    }

    public static void setCurrentTarget(LivingEntity livingEntity) {
        currentTarget = livingEntity != null && livingEntity.isAlive() ? livingEntity : null;
    }

    public static void clearCurrentTarget() {
        currentTarget = null;
    }

    public static void commitUseItemRotation(float f, float g) {
        pendingUseItem = true;
        pendingUseItemYaw = f;
        pendingUseItemPitch = g;
    }

    public static boolean hasPendingUseItem() {
        return pendingUseItem;
    }

    public static float getPendingUseItemYaw() {
        return pendingUseItemYaw;
    }

    public static float getPendingUseItemPitch() {
        return pendingUseItemPitch;
    }

    public static void clearPendingUseItem() {
        pendingUseItem = false;
    }

    public static boolean isSelfLike(Entity entity) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer localPlayer = minecraft.player;
        if (localPlayer == null || entity == null) {
            return false;
        } else if (entity == localPlayer) {
            return true;
        } else {
            return entity.getUUID().equals(localPlayer.getUUID())
                    ? true
                    : localPlayer.getVehicle() == entity || entity.getVehicle() == localPlayer;
        }
    }

    public static boolean hasSilentRotation() {
        return hasSilentRotation;
    }

    public static boolean ownsSilentRotation() {
        return ownsSilent;
    }

    public static boolean isActivelyTracking() {
        return isActivelyTracking;
    }

    public static float getSilentServerYaw() {
        return silentServerYaw;
    }

    public static float getSilentServerPitch() {
        return silentServerPitch;
    }

    public static Vec3 getRotationVector(float f, float g) {
        float h = f * (float) (Math.PI / 180.0);
        float i = g * (float) (-Math.PI / 180.0);
        float j = Mth.cos(h);
        float k = Mth.sin(h);
        float l = Mth.cos(i);
        float m = Mth.sin(i);
        return new Vec3(m * j, k * -1.0F, l * j);
    }

    public AimAssist() {
        super("Aim Assist", "Combat");
        INSTANCE = this;
        PerFrameEvents.register(this::onRenderFrame);
    }

    public static boolean isActive() {
        AimAssist aimAssist = INSTANCE;
        return aimAssist != null && aimAssist.isEnabled() || KillAura.isActive();
    }

    @Override
    public void onEnable() {
        this.lastFrameTime = -1L;
        returningToVisual = false;
    }

    @Override
    public void onDisable() {
        currentTarget = null;
        if (!hasSilentRotation && !hadSilentRotationLastFrame) {
            hasSilentRotation = false;
            hadSilentRotationLastFrame = false;
            returningToVisual = false;
            isActivelyTracking = false;
        } else {
            isActivelyTracking = false;
        }
    }

    private void onRenderFrame() {
        hadSilentRotationLastFrame = hasSilentRotation;
        hasSilentRotation = false;
        isActivelyTracking = false;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null) {
            long l = System.currentTimeMillis();
            long m = this.lastFrameTime < 0L ? 1L : Math.min(l - this.lastFrameTime, 100L);
            this.lastFrameTime = l;
            if (KillAura.isActive()) {
                returningToVisual = false;
                ownsSilent = false;
            } else {
                boolean bl = (Boolean) this.getSetting("Silent Rotations", false);
                boolean bl1 =
                        this.isEnabled()
                                && (!(Boolean) this.getSetting("Not in GUI", true)
                                        || minecraft.gui.screen() == null)
                                && (!(Boolean) this.getSetting("Not While Using", false)
                                        || !minecraft.player.isUsingItem())
                                && (!(Boolean) this.getSetting("Only Weapon", false)
                                        || isWeapon(minecraft.player));
                if (!bl1) {
                    currentTarget = null;
                    if (bl && hadSilentRotationLastFrame && ownsSilent) {
                        this.runReturnPhase(minecraft, m);
                    } else {
                        returningToVisual = false;
                    }
                } else {
                    int i = (Integer) this.getSetting("Range", 5);
                    double d = (double) i * i;
                    List<Entity> list =
                            StreamSupport.<Entity>stream(
                                            minecraft.level.entitiesForRendering().spliterator(),
                                            false)
                                    .filter(
                                            entity ->
                                                    entity instanceof LivingEntity livingEntity1
                                                            && Targets.isTypeAllowed(livingEntity1)
                                                            && !isSelfLike(entity)
                                                            && entity.distanceToSqr(
                                                                            minecraft.player)
                                                                    <= d
                                                            && !AntiBot.isBot(
                                                                    (LivingEntity) entity))
                                    .map(entity -> (LivingEntity) entity)
                                    .collect(Collectors.toList());
                    LivingEntity livingEntity =
                            list.isEmpty() ? null : Targets.getTarget(list, minecraft.player);
                    if (livingEntity == null) {
                        currentTarget = null;
                        if (bl && hadSilentRotationLastFrame && ownsSilent) {
                            this.runReturnPhase(minecraft, m);
                        } else {
                            returningToVisual = false;
                        }
                    } else {
                        currentTarget = livingEntity;
                        returningToVisual = false;
                        Vec3 vec3 = minecraft.player.getEyePosition();
                        String string = (String) this.getSetting("Aim At", "Closest");
                        Vec3 vec31;
                        if ("Center".equals(string)) {
                            AABB aABB = livingEntity.getBoundingBox();
                            vec31 =
                                    new Vec3(
                                            (aABB.minX + aABB.maxX) / 2.0,
                                            (aABB.minY + aABB.maxY) / 2.0,
                                            (aABB.minZ + aABB.maxZ) / 2.0);
                        } else {
                            AABB aABB1 = livingEntity.getBoundingBox();
                            if (vec3.x > aABB1.minX - 0.25
                                    && vec3.x < aABB1.maxX + 0.25
                                    && vec3.z > aABB1.minZ - 0.25
                                    && vec3.z < aABB1.maxZ + 0.25) {
                                vec31 =
                                        new Vec3(
                                                (aABB1.minX + aABB1.maxX) / 2.0,
                                                aABB1.minY + (aABB1.maxY - aABB1.minY) * 0.6,
                                                (aABB1.minZ + aABB1.maxZ) / 2.0);
                            } else {
                                vec31 =
                                        new Vec3(
                                                Math.max(aABB1.minX, Math.min(vec3.x, aABB1.maxX)),
                                                Math.max(aABB1.minY, Math.min(vec3.y, aABB1.maxY)),
                                                Math.max(aABB1.minZ, Math.min(vec3.z, aABB1.maxZ)));
                            }
                        }

                        Vec3 vec32 = vec31.subtract(vec3);
                        if (!(vec32.lengthSqr() < 1.0E-6)) {
                            double e = Math.sqrt(vec32.x * vec32.x + vec32.z * vec32.z);
                            if (e < 0.05) {
                                if (bl && hadSilentRotationLastFrame && ownsSilent) {
                                    this.runReturnPhase(minecraft, m);
                                }
                            } else {
                                float f =
                                        (float)
                                                (Math.atan2(vec32.x * -1.0, vec32.z)
                                                        * 180.0
                                                        / Math.PI);
                                float g = (float) (Math.atan2(vec32.y, e) * -1.0 * 180.0 / Math.PI);
                                if (bl && !hadSilentRotationLastFrame) {
                                    silentServerYaw = minecraft.player.getYRot();
                                    silentServerPitch = minecraft.player.getXRot();
                                }

                                float h =
                                        bl && hadSilentRotationLastFrame
                                                ? silentServerYaw
                                                : minecraft.player.getYRot();
                                float j =
                                        bl && hadSilentRotationLastFrame
                                                ? silentServerPitch
                                                : minecraft.player.getXRot();
                                float k = wrapDegrees(f - h);
                                float n = wrapDegrees(g - j);
                                int o = (Integer) this.getSetting("FOV", 90);
                                float p = minecraft.player.getYRot();
                                float q = minecraft.player.getXRot();
                                float r = wrapDegrees(f - p);
                                float s = wrapDegrees(g - q);
                                float t = (float) Math.sqrt(r * r + s * s);
                                if (t > o / 2.0F) {
                                    if (bl && hadSilentRotationLastFrame && ownsSilent) {
                                        this.runReturnPhase(minecraft, m);
                                    }
                                } else {
                                    int u = (Integer) this.getSetting("Horizontal Speed", 10);
                                    int v = (Integer) this.getSetting("Vertical Speed", 10);
                                    boolean bl2 = (Boolean) this.getSetting("Aim Horizontally", true);
                                    boolean bl3 = (Boolean) this.getSetting("Aim Vertically", true);
                                    float w = k * (u / 20.0F) * ((float) m / 50.0F);
                                    float x = n * (v / 20.0F) * ((float) m / 50.0F);
                                    w = clampAbs(w, Math.abs(k));
                                    x = clampAbs(x, Math.abs(n));
                                    if (bl) {
                                        double y = bl2 && bl3 ? (u + v) / 2.0 : (bl2 ? u : v);
                                        float[] z =
                                                bl2 && bl3
                                                        ? CustomRotations.trackBox(
                                                                this,
                                                                h,
                                                                j,
                                                                vec3,
                                                                livingEntity.getBoundingBox(),
                                                                vec31,
                                                                y)
                                                        : CustomRotations.track(
                                                                this,
                                                                h,
                                                                j,
                                                                bl2 ? f : h,
                                                                bl3 ? g : j,
                                                                y);
                                        float ba = z[0];
                                        float bb = z[1];
                                        if (Math.abs(bb) > 80.0F && RotDebug.enabled()) {
                                            String string5 = livingEntity.getName().getString();
                                            String string4 = String.valueOf(e);
                                            String string3 = String.valueOf(g);
                                            String string2 = String.valueOf(string5);
                                            String string1 = String.valueOf(bb);
                                            RotDebug.report(
                                                    "Aim Assist silent pitch=" + string1 + " target=" + string2 + " targetPitch="
                                                            + string3 + " hDist=" + string4);
                                        }

                                        silentServerYaw =
                                                silentServerYaw + wrapDegrees(ba - silentServerYaw);
                                        silentServerPitch = Math.max(-90.0F, Math.min(90.0F, bb));
                                        hasSilentRotation = true;
                                        isActivelyTracking = true;
                                        ownsSilent = true;
                                    } else {
                                        float[] bc =
                                                bl2 && bl3
                                                        ? CustomRotations.shapeBox(
                                                                this,
                                                                h,
                                                                j,
                                                                vec3,
                                                                livingEntity.getBoundingBox(),
                                                                vec31,
                                                                h + w,
                                                                j + x)
                                                        : CustomRotations.shapeAim(
                                                                this,
                                                                h,
                                                                j,
                                                                bl2 ? f : h,
                                                                bl3 ? g : j,
                                                                h + w,
                                                                j + x);
                                        if (bl2) {
                                            minecraft.player.setYRot(bc[0]);
                                        }

                                        if (bl3) {
                                            minecraft.player.setXRot(
                                                    Math.max(-90.0F, Math.min(90.0F, bc[1])));
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            returningToVisual = false;
            hadSilentRotationLastFrame = false;
        }
    }

    private void runReturnPhase(Minecraft minecraft, long l) {
        returningToVisual = true;
        float f = minecraft.player.getYRot();
        float g = minecraft.player.getXRot();
        float h = wrapDegrees(f - silentServerYaw);
        float i = wrapDegrees(g - silentServerPitch);
        if (Math.abs(h) < 0.5F && Math.abs(i) < 0.5F) {
            hasSilentRotation = false;
            hadSilentRotationLastFrame = false;
            returningToVisual = false;
            isActivelyTracking = false;
            ownsSilent = false;
            silentServerYaw = f;
            silentServerPitch = g;
            lastInjectedYaw = f;
            lastInjectedPitch = g;
        } else {
            int j = (Integer) this.getSetting("Horizontal Speed", 10);
            int k = (Integer) this.getSetting("Vertical Speed", 10);
            float m = clampAbs(h * (j / 20.0F) * ((float) l / 50.0F), Math.abs(h));
            float n = clampAbs(i * (k / 20.0F) * ((float) l / 50.0F), Math.abs(i));
            float[] o =
                    CustomRotations.shape(
                            this,
                            silentServerYaw,
                            silentServerPitch,
                            f,
                            g,
                            silentServerYaw + m,
                            silentServerPitch + n);
            silentServerYaw = o[0];
            silentServerPitch = Math.max(-90.0F, Math.min(90.0F, o[1]));
            hasSilentRotation = true;
        }
    }

    public static float[] lookAt(Vec3 vec3, Vec3 vec31) {
        Vec3 vec32 = vec31.subtract(vec3);
        double d = Math.sqrt(vec32.x * vec32.x + vec32.z * vec32.z);
        float f = (float) (Math.atan2(-vec32.x, vec32.z) * 180.0 / Math.PI);
        float g = (float) (-Math.atan2(vec32.y, Math.max(d, 1.0E-4)) * 180.0 / Math.PI);
        return new float[] {f, Math.max(-90.0F, Math.min(90.0F, g))};
    }

    public static void setSilentRotation(float f, float g) {
        if (FlagTrace.on) {
            FlagTrace.silentFrom(FlagTrace.CALLER.getCallerClass());
        }

        if (Math.abs(g) > 80.0F && RotDebug.enabled()) {
            String string1 = String.valueOf(RotDebug.callers(2, 3));
            String string = String.valueOf(g);
            RotDebug.report("setSilentRotation pitch=" + string + " by " + string1);
        }

        if (!hasSilentRotation && !hadSilentRotationLastFrame) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null) {
                float h = minecraft.player.getYRot();
                silentServerYaw = h + wrapDegrees(f - h);
            } else {
                silentServerYaw = f;
            }
        } else {
            silentServerYaw = silentServerYaw + wrapDegrees(f - silentServerYaw);
        }

        silentServerPitch = Math.max(-90.0F, Math.min(90.0F, g));
        hasSilentRotation = true;
        isActivelyTracking = true;
        ownsSilent = false;
    }

    public static void commitSnappedRotation(float f, float g) {
        silentServerYaw = f;
        silentServerPitch = Math.max(-90.0F, Math.min(90.0F, g));
    }

    public static void clearSilentRotation() {
        isActivelyTracking = false;
    }

    public static void releaseSilentNow() {
        hasSilentRotation = false;
        hadSilentRotationLastFrame = false;
        isActivelyTracking = false;
    }

    private static boolean isWeapon(LocalPlayer localPlayer) {
        ItemStack itemStack = localPlayer.getMainHandItem();
        Item item = itemStack.getItem();
        return itemStack.is(ItemTags.SWORDS)
                || itemStack.is(ItemTags.AXES)
                || itemStack.is(ItemTags.MACE_ENCHANTABLE)
                || item instanceof TridentItem;
    }

    private static float wrapDegrees(float f) {
        f %= 360.0F;
        if (f >= 180.0F) {
            f -= 360.0F;
        }

        if (f < -180.0F) {
            f += 360.0F;
        }

        return f;
    }

    private static float clampAbs(float f, float g) {
        float h = g * -1.0F;
        if (f > g) {
            return g;
        } else {
            return f < h ? h : f;
        }
    }
}
