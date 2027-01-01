package dev.clarity.mixin;

import dev.clarity.LocalPlayerRotationState;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.modules.movement.MoveFix;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(FireworkRocketEntity.class)
public class FireworkRocketEntityMixin {
    @Redirect(
            method = "tick",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/entity/LivingEntity;getLookAngle()Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 cl$silentBoostDirection(LivingEntity livingEntity) {
        Minecraft minecraft = Minecraft.getInstance();
        return livingEntity == minecraft.player && MoveFix.shouldApplyRotationFix()
                ? AimAssist.getRotationVector(
                        LocalPlayerRotationState.tickServerPitch,
                        LocalPlayerRotationState.tickServerYaw)
                : livingEntity.getLookAngle();
    }
}
