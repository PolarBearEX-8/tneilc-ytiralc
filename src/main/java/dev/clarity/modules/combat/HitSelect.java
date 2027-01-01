package dev.clarity.modules.combat;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class HitSelect extends ModuleBase {
    public static HitSelect INSTANCE;

    public HitSelect() {
        super("Hit Select", "Combat");
        INSTANCE = this;
    }

    public static boolean blocks(LocalPlayer localPlayer, HitResult hitResult) {
        HitSelect hitSelect = INSTANCE;
        return hitSelect != null && hitSelect.isEnabled() && localPlayer != null
                ? hitSelect.shouldCancel(localPlayer, hitResult)
                : false;
    }

    private boolean shouldCancel(LocalPlayer localPlayer, HitResult hitResult) {
        if (hitResult == null || hitResult.getType() == Type.MISS) {
            return (Boolean) this.getSetting("Block Air Swings", true);
        } else if (hitResult.getType() == Type.BLOCK) {
            return false;
        } else if (!(hitResult instanceof EntityHitResult entityHitResult)) {
            return false;
        } else if (entityHitResult.getEntity() instanceof LivingEntity livingEntity) {
            if ((Boolean) this.getSetting("Only Players", false) && !(livingEntity instanceof Player)) {
                return false;
            }

            if (!(Boolean) this.getSetting("Skip Dead Targets", true)
                    || livingEntity.isAlive() && !(livingEntity.getHealth() <= 0.0F)) {
                float f = ((Integer) this.getSetting("Min Cooldown", 85)).intValue() / 100.0F;
                if (f > 0.0F && localPlayer.getAttackStrengthScale(0.0F) < f) {
                    return true;
                } else if ((Boolean) this.getSetting("Skip Hurt Targets", true)
                        && livingEntity.hurtTime > (Integer) this.getSetting("Max Hurt Time", 0)) {
                    return true;
                } else {
                    return !this.getSetting("Shield Check", true)
                                    || !ShieldBreaker.isBlocking(livingEntity)
                                    || localPlayer.getMainHandItem().is(ItemTags.AXES)
                                    || this.getSetting("Shield Angle Check", true)
                                            && !shieldCovers(localPlayer, livingEntity)
                            ? (Boolean) this.getSetting("Require Crit", false) && !canCrit(localPlayer)
                            : true;
                }
            } else {
                return true;
            }
        } else {
            return false;
        }
    }

    private static boolean shieldCovers(LocalPlayer localPlayer, LivingEntity livingEntity) {
        Vec3 vec3 = livingEntity.position().subtract(localPlayer.position());
        vec3 = new Vec3(vec3.x, 0.0, vec3.z);
        return vec3.lengthSqr() < 1.0E-6
                ? true
                : vec3.normalize().dot(livingEntity.getViewVector(1.0F)) < 0.0;
    }

    private static boolean canCrit(LocalPlayer localPlayer) {
        return localPlayer.fallDistance > 0.0
                && !localPlayer.onGround()
                && !localPlayer.onClimbable()
                && !localPlayer.isInWater()
                && !localPlayer.isPassenger()
                && !localPlayer.hasEffect(MobEffects.BLINDNESS);
    }
}
