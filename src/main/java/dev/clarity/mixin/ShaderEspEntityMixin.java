package dev.clarity.mixin;

import dev.clarity.modules.visual.ArmorShaders;
import dev.clarity.modules.visual.GothicArms;
import dev.clarity.render.PoseCapture;
import dev.clarity.render.armor.ArmourSnap;
import dev.clarity.render.esp.ShaderEspRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public abstract class ShaderEspEntityMixin {
    @Inject(
            method =
                    "extractRenderState(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;F)V",
            at = @At("TAIL"))
    private void clarity$shaderEspTag(
            Entity entity,
            EntityRenderState entityRenderState,
            float f,
            CallbackInfo callbackInfo) {
        ShaderEspRenderer.tagState(entity, entityRenderState);
        GothicArms.note(entity, entityRenderState);
        if (entity instanceof LivingEntity
                && !(entity instanceof Player)
                && entityRenderState instanceof HumanoidRenderState) {
            PoseCapture.link(entity, entityRenderState);
        }

        ArmorShaders.noteState(entity, entityRenderState);
        ArmourSnap.note(entity, entityRenderState);
    }
}
