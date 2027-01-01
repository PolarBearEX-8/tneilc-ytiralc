package dev.clarity.bridge;

import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.invoke.MethodHandles.Lookup;
import java.nio.charset.StandardCharsets;
import dev.clarity.render.AnimationsRenderer;
import dev.clarity.render.FirstPersonHands;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity.SwingDescription;

public final class AnimationsHeldItemRendererBridge {
    private static volatile MethodHandle APPLY_ARM;
    private static volatile MethodHandle SWING;

    private AnimationsHeldItemRendererBridge() {}

    private static MethodHandle applyArm() throws Throwable {
        MethodHandle methodHandle = APPLY_ARM;
        if (methodHandle == null) {
            Lookup lookup =
                    MethodHandles.privateLookupIn(
                            FirstPersonHandsAndItemsRenderer.class, MethodHandles.lookup());
            methodHandle =
                    lookup.findVirtual(
                            FirstPersonHandsAndItemsRenderer.class,
                            "applyItemArmTransform",
                            MethodType.methodType(
                                    void.class, PoseStack.class, HumanoidArm.class, float.class));
            APPLY_ARM = methodHandle;
        }

        return methodHandle;
    }

    private static MethodHandle swing() throws Throwable {
        MethodHandle methodHandle = SWING;
        if (methodHandle == null) {
            Lookup lookup =
                    MethodHandles.privateLookupIn(
                            FirstPersonHandsAndItemsRenderer.class, MethodHandles.lookup());
            methodHandle =
                    lookup.findVirtual(
                            FirstPersonHandsAndItemsRenderer.class,
                            "applyItemSwingAnimation",
                            MethodType.methodType(
                                    void.class,
                                    InteractionHand.class,
                                    float.class,
                                    PoseStack.class,
                                    SwingDescription.class,
                                    int.class,
                                    HumanoidArm.class));
            SWING = methodHandle;
        }

        return methodHandle;
    }

    public static void applyItemArmTransform(
            FirstPersonHandsAndItemsRenderer firstPersonHandsAndItemsRenderer,
            PoseStack poseStack,
            HumanoidArm humanoidArm,
            float f) {
        try {
            if (FirstPersonHands.replacesEquip(poseStack, humanoidArm)) {
                return;
            }
        } catch (Throwable throwable1) {
        }

        try {
            applyArm()
                    .invoke(
                            (FirstPersonHandsAndItemsRenderer) firstPersonHandsAndItemsRenderer,
                            (PoseStack) poseStack,
                            (HumanoidArm) humanoidArm,
                            (float) f);
        } catch (Throwable throwable) {
            throw sneaky(throwable);
        }
    }

    public static void applySwing(
            FirstPersonHandsAndItemsRenderer firstPersonHandsAndItemsRenderer,
            InteractionHand interactionHand,
            float f,
            PoseStack poseStack,
            SwingDescription swingDescription,
            int i,
            HumanoidArm humanoidArm) {
        try {
            if (AnimationsRenderer.replacesSwing(
                    poseStack, interactionHand, swingDescription, humanoidArm, f)) {
                return;
            }
        } catch (Throwable throwable1) {
        }

        try {
            swing().invoke(
                            (FirstPersonHandsAndItemsRenderer) firstPersonHandsAndItemsRenderer,
                            (InteractionHand) interactionHand,
                            (float) f,
                            (PoseStack) poseStack,
                            (SwingDescription) swingDescription,
                            (int) i,
                            (HumanoidArm) humanoidArm);
        } catch (Throwable throwable) {
            throw sneaky(throwable);
        }
    }

    private static <Failure extends Throwable> RuntimeException sneaky(Throwable throwable) throws Failure {
        throw (Failure) throwable;
    }
}
