package dev.clarity.mixin;

import dev.clarity.LocalPlayerRotationState;
import dev.clarity.PostPlayerTickEvents;
import dev.clarity.compat.Nums;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.modules.visual.FlagTrace;
import dev.clarity.modules.visual.ServerRotations;
import dev.clarity.util.RotDebug;
import dev.clarity.util.RotationGcd;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
    @Shadow public float yBob;
    @Shadow public float yBobO;
    @Shadow public float xBob;
    @Shadow public float xBobO;
    @Unique private boolean cl$silentApplied;
    @Unique private float cl$tickServerYaw;
    @Unique private float cl$tickServerPitch;
    @Unique private float cl$sYaw;
    @Unique private float cl$sPitch;
    @Unique private float cl$sRenderYaw;
    @Unique private float cl$sRenderPitch;
    @Unique private float cl$sHeadYaw;
    @Unique private float cl$sBodyYaw;
    @Unique private boolean cl$haveLast;
    @Unique private float cl$lastYaw;
    @Unique private float cl$lastPitch;
    @Unique private static final float cl$BODY_FOLLOW = 0.22F;
    @Unique private static final float cl$MAX_HEAD_YAW = 50.0F;

    @Inject(method = "tick", at = @At("HEAD"))
    private void cl$silentRotationHead(CallbackInfo callbackInfo) {
        this.cl$silentApplied = false;
        LocalPlayerRotationState.silentActive = false;
        LocalPlayer localPlayer = (LocalPlayer) (Object) this;
        if (!AimAssist.hasSilentRotation()) {
            LocalPlayerRotationState.teleported = false;
            this.cl$haveLast = true;
            this.cl$lastYaw = localPlayer.getYRot();
            this.cl$lastPitch = localPlayer.getXRot();
            LocalPlayerRotationState.sent(this.cl$lastYaw, this.cl$lastPitch);
        } else {
            if (!this.cl$haveLast) {
                this.cl$lastYaw = localPlayer.getYRot();
                this.cl$lastPitch = localPlayer.getXRot();
                LocalPlayerRotationState.sent(this.cl$lastYaw, this.cl$lastPitch);
                this.cl$haveLast = true;
            }

            float f = AimAssist.getSilentServerYaw();
            float g = Nums.clamp(AimAssist.getSilentServerPitch(), -90.0F, 90.0F);
            if (Float.isFinite(f) && Float.isFinite(g)) {
                this.cl$tickServerYaw = RotationGcd.snapYaw(this.cl$lastYaw, f);
                this.cl$tickServerPitch = RotationGcd.snapPitch(this.cl$lastPitch, g);
                if (Math.abs(this.cl$tickServerPitch) > 80.0F && RotDebug.enabled()) {
                    RotDebug.report(
                            "TICK applies server pitch="
                                    + this.cl$tickServerPitch
                                    + " (wanted "
                                    + g
                                    + ", last sent "
                                    + this.cl$lastPitch
                                    + ", camera "
                                    + localPlayer.getXRot()
                                    + ")");
                }

                this.cl$lastYaw = this.cl$tickServerYaw;
                this.cl$lastPitch = this.cl$tickServerPitch;
                LocalPlayerRotationState.sent(this.cl$lastYaw, this.cl$lastPitch);
                AimAssist.commitSnappedRotation(this.cl$tickServerYaw, this.cl$tickServerPitch);
                this.cl$sYaw = localPlayer.getYRot();
                this.cl$sPitch = localPlayer.getXRot();
                this.cl$sRenderYaw = this.yBob;
                this.cl$sRenderPitch = this.xBob;
                this.cl$sHeadYaw = localPlayer.yHeadRot;
                this.cl$sBodyYaw = localPlayer.yBodyRot;
                LocalPlayerRotationState.tickServerYaw = this.cl$tickServerYaw;
                LocalPlayerRotationState.tickServerPitch = this.cl$tickServerPitch;
                LocalPlayerRotationState.realYaw = this.cl$sYaw;
                LocalPlayerRotationState.silentActive = true;
                ServerRotations.captureLastPitch(ServerRotations.serverPitchLerp(1.0F));
                LocalPlayerRotationState.resync(localPlayer);
                localPlayer.setYRot(this.cl$tickServerYaw);
                localPlayer.setXRot(this.cl$tickServerPitch);
                ServerRotations.captureCurrentPitch(this.cl$tickServerPitch);
                this.cl$silentApplied = true;
                if (FlagTrace.on) {
                    FlagTrace.silentApplied();
                }
            } else {
                this.cl$lastYaw = localPlayer.getYRot();
                this.cl$lastPitch = localPlayer.getXRot();
                LocalPlayerRotationState.sent(this.cl$lastYaw, this.cl$lastPitch);
            }
        }
    }

    @Inject(method = "sendPosition", at = @At("HEAD"))
    private void cl$flagTraceMoveHead(CallbackInfo callbackInfo) {
        FlagTrace.inSendPosition = true;
    }

    @Inject(method = "sendPosition", at = @At("RETURN"))
    private void cl$flagTraceMoveReturn(CallbackInfo callbackInfo) {
        FlagTrace.inSendPosition = false;
    }

    @Inject(method = "sendChanges", at = @At("RETURN"))
    private void cl$silentRotationReturn(CallbackInfo callbackInfo) {
        PostPlayerTickEvents.fire();
        LocalPlayerRotationState.silentActive = false;
        if (this.cl$silentApplied) {
            this.cl$silentApplied = false;
            LocalPlayer localPlayer = (LocalPlayer) (Object) this;
            float f = RotationGcd.unwrap(this.cl$tickServerYaw, this.cl$sYaw);
            float g = f - this.cl$sYaw;
            localPlayer.setYRot(f);
            localPlayer.setXRot(this.cl$sPitch);
            localPlayer.yRotO = f;
            localPlayer.xRotO = this.cl$sPitch;
            float h = ServerRotations.shouldApply() ? this.cl$tickServerYaw : this.cl$sYaw;
            localPlayer.yHeadRotO = this.cl$sHeadYaw;
            localPlayer.yHeadRot = h;
            float i = this.cl$sBodyYaw + Mth.wrapDegrees(h - this.cl$sBodyYaw) * 0.22F;
            float j = Mth.wrapDegrees(h - i);
            if (j > 50.0F) {
                i = h - 50.0F;
            } else if (j < -50.0F) {
                i = h + 50.0F;
            }

            localPlayer.yBodyRotO = this.cl$sBodyYaw;
            localPlayer.yBodyRot = i;
            this.yBobO = this.cl$sRenderYaw + g;
            this.xBobO = this.cl$sRenderPitch;
            this.yBob = this.cl$sRenderYaw + (this.cl$sYaw - this.cl$sRenderYaw) * 0.5F + g;
            this.xBob = this.cl$sRenderPitch + (this.cl$sPitch - this.cl$sRenderPitch) * 0.5F;
        }
    }
}
