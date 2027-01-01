package dev.clarity.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.clarity.modules.visual.ArmorShaders;
import dev.clarity.render.armor.ArmourSnap;
import dev.clarity.render.armor.EmoteArmour;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = LivingEntityRenderer.class, priority = 900)
public abstract class ArmorShadersMixin {
    @ModifyVariable(
            method =
                    "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At("HEAD"),
            argsOnly = true,
            require = 0)
    private SubmitNodeCollector clarity$armorShaders(
            SubmitNodeCollector submitNodeCollector,
            @Local(argsOnly = true) LivingEntityRenderState livingEntityRenderState) {
        try {
            return ArmourSnap.wrap(
                    livingEntityRenderState,
                    ArmorShaders.wrap(
                            livingEntityRenderState,
                            EmoteArmour.wrap(livingEntityRenderState, submitNodeCollector)));
        } catch (Throwable throwable) {
            return submitNodeCollector;
        }
    }
}
