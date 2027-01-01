package dev.clarity.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.clarity.modules.visual.BoatSkins;
import dev.clarity.render.PoseCapture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.AbstractBoatRenderer;
import net.minecraft.client.renderer.entity.state.BoatRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractBoatRenderer.class)
public class BoatSkinMixin {
    @Inject(
            method =
                    "extractRenderState(Lnet/minecraft/world/entity/vehicle/boat/AbstractBoat;Lnet/minecraft/client/renderer/entity/state/BoatRenderState;F)V",
            at = @At("TAIL"))
    private void cl$linkBoat(
            AbstractBoat abstractBoat,
            BoatRenderState boatRenderState,
            float f,
            CallbackInfo callbackInfo) {
        try {
            PoseCapture.link(abstractBoat, boatRenderState);
        } catch (Throwable throwable) {
        }
    }

    @Inject(
            method =
                    "submit(Lnet/minecraft/client/renderer/entity/state/BoatRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At("HEAD"),
            cancellable = true)
    private void cl$boatSkin(
            BoatRenderState boatRenderState,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            CameraRenderState cameraRenderState,
            CallbackInfo callbackInfo) {
        try {
            if (BoatSkins.hides(boatRenderState)) {
                callbackInfo.cancel();
            }
        } catch (Throwable throwable) {
        }
    }
}
