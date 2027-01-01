package dev.clarity.bridge;

import java.nio.charset.StandardCharsets;
import dev.clarity.LocalPlayerRotationState;
import dev.clarity.PostPlayerTickEvents;
import dev.clarity.compat.Nums;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.modules.movement.NoSlow;
import dev.clarity.modules.visual.FlagTrace;
import dev.clarity.modules.visual.ServerRotations;
import dev.clarity.util.RotDebug;
import dev.clarity.util.RotationGcd;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

public final class LocalPlayerBridge {
    private static boolean silentApplied;
    private static float tickServerYaw;
    private static float tickServerPitch;
    private static float sYaw;
    private static float sPitch;
    private static float sRenderYaw;
    private static float sRenderPitch;
    private static float sHeadYaw;
    private static float sBodyYaw;
    private static boolean haveLast;
    private static float lastYaw;
    private static float lastPitch;
    private static final float BODY_FOLLOW = 0.22F;
    private static final float MAX_HEAD_YAW = 50.0F;

    private LocalPlayerBridge() {}

    public static void onTickHead() {
        try {
            Minecraft minecraft = Minecraft.getInstance();
            LocalPlayer localPlayer = minecraft.player;
            if (localPlayer == null) {
                return;
            }

            silentApplied = false;
            LocalPlayerRotationState.silentActive = false;
            if (!AimAssist.hasSilentRotation()) {
                LocalPlayerRotationState.teleported = false;
                haveLast = true;
                lastYaw = localPlayer.getYRot();
                lastPitch = localPlayer.getXRot();
                LocalPlayerRotationState.sent(lastYaw, lastPitch);
                return;
            }

            if (!haveLast) {
                lastYaw = localPlayer.getYRot();
                lastPitch = localPlayer.getXRot();
                LocalPlayerRotationState.sent(lastYaw, lastPitch);
                haveLast = true;
            }

            float f = AimAssist.getSilentServerYaw();
            float g = Nums.clamp(AimAssist.getSilentServerPitch(), -90.0F, 90.0F);
            if (!Float.isFinite(f) || !Float.isFinite(g)) {
                lastYaw = localPlayer.getYRot();
                lastPitch = localPlayer.getXRot();
                LocalPlayerRotationState.sent(lastYaw, lastPitch);
                return;
            }

            tickServerYaw = RotationGcd.snapYaw(lastYaw, f);
            tickServerPitch = RotationGcd.snapPitch(lastPitch, g);

            try {
                if (Math.abs(tickServerPitch) > 80.0F && RotDebug.enabled()) {
                    float h = tickServerPitch;
                    float i = lastPitch;
                    String string3 = String.valueOf(localPlayer.getXRot());
                    String string2 = String.valueOf(i);
                    String string1 = String.valueOf(g);
                    String string = String.valueOf(h);
                    RotDebug.report(
                            "TICK applies server pitch="
                                    + string
                                    + " (wanted "
                                    + string1
                                    + ", last sent "
                                    + string2
                                    + ", camera "
                                    + string3
                                    + ")");
                }
            } catch (Throwable throwable) {
            }

            lastYaw = tickServerYaw;
            lastPitch = tickServerPitch;
            LocalPlayerRotationState.sent(lastYaw, lastPitch);
            AimAssist.commitSnappedRotation(tickServerYaw, tickServerPitch);
            sYaw = localPlayer.getYRot();
            sPitch = localPlayer.getXRot();
            sRenderYaw = localPlayer.yBob;
            sRenderPitch = localPlayer.xBob;
            sHeadYaw = localPlayer.yHeadRot;
            sBodyYaw = localPlayer.yBodyRot;
            LocalPlayerRotationState.tickServerYaw = tickServerYaw;
            LocalPlayerRotationState.tickServerPitch = tickServerPitch;
            LocalPlayerRotationState.realYaw = sYaw;
            LocalPlayerRotationState.silentActive = true;
            ServerRotations.captureLastPitch(ServerRotations.serverPitchLerp(1.0F));
            LocalPlayerRotationState.resync(localPlayer);
            localPlayer.setYRot(tickServerYaw);
            localPlayer.setXRot(tickServerPitch);
            ServerRotations.captureCurrentPitch(tickServerPitch);
            silentApplied = true;
            if (FlagTrace.on) {
                FlagTrace.silentApplied();
            }
        } catch (Throwable throwable1) {
        }
    }

    public static void onSendPositionHead() {
        FlagTrace.inSendPosition = true;

        try {
            NoSlow.beforeMovement();
        } catch (Throwable throwable) {
        }
    }

    public static boolean noSlowFullSpeed() {
        try {
            return NoSlow.fullSpeed();
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static void onSendPositionReturn() {
        FlagTrace.inSendPosition = false;
    }

    public static void onTickReturn() {
        try {
            PostPlayerTickEvents.fire();
        } catch (Throwable throwable1) {
        }

        try {
            LocalPlayerRotationState.silentActive = false;
            if (!silentApplied) {
                return;
            }

            silentApplied = false;
            Minecraft minecraft = Minecraft.getInstance();
            LocalPlayer localPlayer = minecraft.player;
            if (localPlayer == null) {
                return;
            }

            float f = RotationGcd.unwrap(tickServerYaw, sYaw);
            float g = f - sYaw;
            localPlayer.setYRot(f);
            localPlayer.setXRot(sPitch);
            localPlayer.yRotO = f;
            localPlayer.xRotO = sPitch;
            float h = ServerRotations.shouldApply() ? tickServerYaw : sYaw;
            localPlayer.yHeadRotO = sHeadYaw;
            localPlayer.yHeadRot = h;
            float i = sBodyYaw + Mth.wrapDegrees(h - sBodyYaw) * 0.22F;
            float j = Mth.wrapDegrees(h - i);
            if (j > 50.0F) {
                i = h - 50.0F;
            } else if (j < -50.0F) {
                i = h + 50.0F;
            }

            localPlayer.yBodyRotO = sBodyYaw;
            localPlayer.yBodyRot = i;
            localPlayer.yBobO = sRenderYaw + g;
            localPlayer.xBobO = sRenderPitch;
            localPlayer.yBob = sRenderYaw + (sYaw - sRenderYaw) * 0.5F + g;
            localPlayer.xBob = sRenderPitch + (sPitch - sRenderPitch) * 0.5F;
        } catch (Throwable throwable) {
        }
    }
}
