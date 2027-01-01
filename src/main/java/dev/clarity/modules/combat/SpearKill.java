package dev.clarity.modules.combat;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import dev.clarity.PerFrameEvents;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.ModuleRegistry;
import dev.clarity.modules.client.CustomRotations;
import dev.clarity.modules.utility.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.KineticWeapon;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class SpearKill extends ModuleBase {
    private static SpearKill instance;
    private static final double MIN_STRIKE = 0.6;
    private volatile LivingEntity target;
    private int sinceStrike = 100;
    private Vec3 pending;
    private String state = null;
    private double lastAngle = Double.NaN;

    public SpearKill() {
        super("Spear Kill", "Combat");
        instance = this;
        PerFrameEvents.register(this::onFrame);
        ModuleRegistry.POST_MODULE_TICK.add(this::applyMovement);
    }

    private void applyMovement() {
        Vec3 vec3 = this.pending;
        this.pending = null;
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (vec3 != null && localPlayer != null && this.isEnabled()) {
            localPlayer.setDeltaMovement(vec3);
            localPlayer.resetFallDistance();
        }
    }

    public static LivingEntity getTarget() {
        SpearKill spearKill = instance;
        return spearKill != null && spearKill.isEnabled() ? spearKill.target : null;
    }

    @Override
    public void onDisable() {
        this.target = null;
        this.pending = null;
        this.state = null;
    }

    private static boolean chargingSpear(LocalPlayer localPlayer) {
        return localPlayer.isUsingItem()
                && localPlayer.getUseItem().has(DataComponents.KINETIC_WEAPON);
    }

    private void onFrame() {
        Minecraft minecraft = Minecraft.getInstance();
        LivingEntity livingEntity = this.target;
        if (this.isEnabled()
                && minecraft.player != null
                && livingEntity != null
                && livingEntity.isAlive()) {
            this.aimAt(minecraft.player, minecraft.player.getEyePosition(), livingEntity);
        }
    }

    private void aimAt(LocalPlayer localPlayer, Vec3 vec3, LivingEntity livingEntity) {
        float[] f = AimAssist.lookAt(vec3, livingEntity.getBoundingBox().getCenter());
        float g =
                AimAssist.hasSilentRotation()
                        ? AimAssist.getSilentServerYaw()
                        : localPlayer.getYRot();
        float h =
                AimAssist.hasSilentRotation()
                        ? AimAssist.getSilentServerPitch()
                        : localPlayer.getXRot();
        float[] i =
                CustomRotations.shapeBox(
                        this,
                        g,
                        h,
                        vec3,
                        livingEntity.getBoundingBox(),
                        livingEntity.getBoundingBox().getCenter(),
                        f[0],
                        f[1]);
        AimAssist.setSilentRotation(i[0], i[1]);
        if ((Boolean) this.getSetting("Lock Camera", false)) {
            localPlayer.setYRot(i[0]);
            localPlayer.setXRot(i[1]);
        }
    }

    private LivingEntity findTarget(LocalPlayer localPlayer) {
        Minecraft minecraft = Minecraft.getInstance();
        double d = (Double) this.getSetting("Range", 16.0);
        double e = d * d;
        ArrayList<Entity> arrayList = new ArrayList<>();

        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof LivingEntity livingEntity
                    && entity.distanceToSqr(localPlayer) <= e
                    && Targets.isTargetAllowed(livingEntity, localPlayer)) {
                arrayList.add(livingEntity);
            }
        }

        LivingEntity livingEntity3 = Targets.getTarget(arrayList, localPlayer);
        if (livingEntity3 == null && (Boolean) this.getSetting("Crosshair Fallback", true)) {
            Vec3 vec31 = localPlayer.getEyePosition();
            Vec3 vec32 = Vec3.directionFromRotation(localPlayer.getXRot(), localPlayer.getYRot());
            double f = Math.cos(Math.toRadians(20.0));
            LivingEntity livingEntity1 = null;

            for (Entity entity1 : minecraft.level.entitiesForRendering()) {
                if (entity1 instanceof LivingEntity livingEntity2
                        && entity1 != localPlayer
                        && livingEntity2.isAlive()
                        && !(entity1 instanceof ArmorStand)
                        && !entity1.isSpectator()
                        && !AimAssist.isSelfLike(livingEntity2)) {
                    Vec3 vec3 = livingEntity2.getBoundingBox().getCenter().subtract(vec31);
                    double g = vec3.lengthSqr();
                    if (!(g > e) && !(g < 1.0E-6)) {
                        double h = vec3.dot(vec32) / Math.sqrt(g);
                        if (h > f) {
                            f = h;
                            livingEntity1 = livingEntity2;
                        }
                    }
                }
            }

            return livingEntity1;
        } else {
            return livingEntity3;
        }
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer localPlayer = minecraft.player;
        this.sinceStrike++;
        this.pending = null;
        if (localPlayer != null
                && minecraft.level != null
                && minecraft.gameMode != null
                && chargingSpear(localPlayer)) {
            ItemStack itemStack = localPlayer.getUseItem();
            KineticWeapon kineticWeapon =
                    (KineticWeapon) itemStack.get(DataComponents.KINETIC_WEAPON);
            int i = localPlayer.getTicksUsingItem();
            if (kineticWeapon != null && (Boolean) this.getSetting("Auto Recharge", true)) {
                int j = kineticWeapon.computeDamageUseDuration();
                if (j > 0 && i >= j - 1) {
                    minecraft.gameMode.releaseUsingItem(localPlayer);
                    this.target = null;
                    this.state = "Recharge";
                    return;
                }
            }

            LivingEntity livingEntity = this.findTarget(localPlayer);
            this.target = livingEntity;
            if (livingEntity == null) {
                this.state = "No Target";
            } else {
                boolean bl = kineticWeapon == null || i >= kineticWeapon.delayTicks();
                int k = (Integer) this.getSetting("Hit Interval", 10);
                boolean bl1 = bl && this.sinceStrike >= k;
                Vec3 vec3 = localPlayer.position();
                Vec3 vec31 = livingEntity.position();
                double d = (Double) this.getSetting("Velocity", 8.0);
                double e = (Double) this.getSetting("Strike Distance", 3.0);
                double f = d;
                double g = localPlayer.getDeltaMovement().y;
                if ((Boolean) this.getSetting("Match Height", true)) {
                    double h = livingEntity.getY() - localPlayer.getY();
                    if (Math.abs(h) > 0.2) {
                        g = Math.max(-1.5, Math.min(1.5, h * 0.5));
                    }
                }

                double x = Math.atan2(vec3.z - vec31.z, vec3.x - vec31.x);
                double l = this.chooseAngle(localPlayer, vec3, vec31, x, e, e + f);
                if (Double.isNaN(l)) {
                    this.state = "Blocked";
                    this.aimAt(localPlayer, localPlayer.getEyePosition(), livingEntity);
                } else {
                    this.lastAngle = l;
                    double m = Math.cos(l);
                    double n = Math.sin(l);
                    Vec3 vec32 = new Vec3(vec31.x + m * e, vec3.y, vec31.z + n * e);
                    Vec3 vec33 = new Vec3(vec31.x + m * (e + f), vec3.y, vec31.z + n * (e + f));
                    double o;
                    double p;
                    if (Math.abs(Mth.wrapDegrees((float) Math.toDegrees(l - x))) < 1.0F) {
                        double q = Math.hypot(vec31.x - vec3.x, vec31.z - vec3.z);
                        double r = -m;
                        double s = -n;
                        double t = q - e;
                        double u = (Double) this.getSetting("Retreat Speed", 2.5);
                        double v;
                        if (bl1 && t >= 0.6 && t <= f + 0.05) {
                            v = t;
                            this.sinceStrike = 0;
                            this.state = "Strike";
                        } else if (t > f) {
                            v = Math.min(d, t - f);
                            this.state = "Approach";
                        } else {
                            if (!bl && t >= 0.6) {
                                this.state = "Arming";
                                this.aimAt(localPlayer, localPlayer.getEyePosition(), livingEntity);
                                return;
                            }

                            v = -Math.min(u, f - t);
                            this.state = "Retreat";
                        }

                        o = r * v;
                        p = s * v;
                    } else {
                        double y = vec33.x - vec3.x;
                        double z = vec33.z - vec3.z;
                        double ba = Math.hypot(y, z);
                        double bb = vec32.x - vec3.x;
                        double bc = vec32.z - vec3.z;
                        double bd = Math.hypot(bb, bc);
                        if (bl1
                                && ba < 0.75
                                && bd >= 0.6
                                && bd <= d + 0.05
                                && clear(localPlayer, vec3, vec32)) {
                            o = bb;
                            p = bc;
                            this.sinceStrike = 0;
                            this.state = "Strike";
                        } else {
                            double w = Math.min(d, ba);
                            o = ba > 1.0E-4 ? y / ba * w : 0.0;
                            p = ba > 1.0E-4 ? z / ba * w : 0.0;
                            this.state = "Reposition";
                        }
                    }

                    this.pending = new Vec3(o, g, p);
                    Vec3 vec34 = new Vec3(vec3.x + o, localPlayer.getEyeY() + g, vec3.z + p);
                    this.aimAt(localPlayer, vec34, livingEntity);
                }
            }
        } else {
            this.target = null;
            this.state = null;
        }
    }

    private double chooseAngle(
            LocalPlayer localPlayer, Vec3 vec3, Vec3 vec31, double d, double e, double f) {
        ArrayList<Double> arrayList = new ArrayList<>();
        arrayList.add(d);
        if (!Double.isNaN(this.lastAngle)) {
            arrayList.add(this.lastAngle);
        }

        for (int b = 15; b <= 180; b += 15) {
            arrayList.add(d + Math.toRadians(b));
            arrayList.add(d - Math.toRadians(b));
        }

        for (double g : (Iterable<Double>) arrayList) {
            double h = Math.cos(g);
            double i = Math.sin(g);
            Vec3 vec32 = new Vec3(vec31.x + h * e, vec3.y, vec31.z + i * e);
            Vec3 vec33 = new Vec3(vec31.x + h * f, vec3.y, vec31.z + i * f);
            if (clear(localPlayer, vec33, vec32)) {
                if (clear(localPlayer, vec3, vec33) || clear(localPlayer, vec3, vec32)) {
                    return g;
                }
            } else if (g == d && clear(localPlayer, vec3, vec32)) {
                return g;
            }
        }

        return Double.NaN;
    }

    private static boolean clear(LocalPlayer localPlayer, Vec3 vec3, Vec3 vec31) {
        AABB aABB =
                localPlayer
                        .getBoundingBox()
                        .move(vec3.x - localPlayer.getX(), 0.0, vec3.z - localPlayer.getZ());
        double d = vec31.x - vec3.x;
        double e = vec31.z - vec3.z;
        int i = Math.max(1, (int) Math.ceil(Math.hypot(d, e) / 0.3));

        for (int j = 0; j <= i; j++) {
            if (!localPlayer
                    .level()
                    .noCollision(localPlayer, aABB.move(d * j / i, 0.0, e * j / i))) {
                return false;
            }
        }

        return true;
    }
}
