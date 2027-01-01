package dev.clarity.bridge;

import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import dev.clarity.Unload;
import dev.clarity.modules.ModuleRegistry;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.modules.utility.Overtick;
import dev.clarity.modules.visual.ArmorShaders;
import dev.clarity.modules.visual.Chams;
import dev.clarity.modules.visual.Emotes;
import dev.clarity.modules.visual.HitParticles;
import dev.clarity.modules.visual.ServerRotations;
import dev.clarity.render.ChamsCollector;
import dev.clarity.render.armor.ArmourSnap;
import dev.clarity.render.armor.EmoteArmour;
import dev.clarity.render.worldfx.BodyFx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;

public final class LivingEntityRendererBridge {
    public static final Object RENDERTYPE_HIDE = new Object();

    private LivingEntityRendererBridge() {}

    public static void onExtractRenderStateTail(Object object, Object object1, float f) {
        try {
            if (HitParticles.noHurtFlash()
                    && object1 instanceof LivingEntityRenderState livingEntityRenderState) {
                livingEntityRenderState.hasRedOverlay = false;
            }
        } catch (Throwable throwable2) {
        }

        try {
            if (object instanceof LivingEntity livingEntity
                    && object1 instanceof LivingEntityRenderState livingEntityRenderState1
                    && !Unload.isUnloaded()
                    && BodyFx.suppress(livingEntity.getId())) {
                livingEntityRenderState1.deathTime = 0.0F;
                livingEntityRenderState1.hasRedOverlay = false;
            }
        } catch (Throwable throwable1) {
        }

        try {
            if (!(object instanceof LocalPlayer)) {
                return;
            }

            if (object != Minecraft.getInstance().player) {
                return;
            }

            if (!(object1 instanceof LivingEntityRenderState livingEntityRenderState2)) {
                return;
            }

            if (!ServerRotations.shouldApply()) {
                return;
            }

            if (AimAssist.hasSilentRotation()) {
                livingEntityRenderState2.xRot = ServerRotations.serverPitchLerp(f);
            }
        } catch (Throwable throwable) {
        }
    }

    public static Object overrideRenderType(
            Object object, Object object1, boolean bl, boolean bl1, boolean bl2) {
        try {
            LivingEntityRenderState livingEntityRenderState = (LivingEntityRenderState) object1;
            Object object2 = object;
            RenderType renderType =
                    Chams.beginEntity(
                            livingEntityRenderState,
                            () -> textureOf(object2, livingEntityRenderState),
                            bl,
                            bl1,
                            bl2);
            if (renderType != null) {
                return renderType;
            }

            if (Emotes.isEmoteBody(livingEntityRenderState)) {
                return RENDERTYPE_HIDE;
            }

            Overtick overtick = (Overtick) ModuleRegistry.get("Overtick");
            if (overtick != null && overtick.isGhostState(livingEntityRenderState)) {
                try {
                    Method method =
                            object.getClass().getMethod("getTextureLocation", LivingEntityRenderState.class);
                    method.setAccessible(true);
                    Object object3 = method.invoke(object, livingEntityRenderState);
                    return RenderTypes.class
                            .getMethod("entityTranslucentCull", Identifier.class)
                            .invoke(null, object3);
                } catch (Throwable throwable) {
                    return null;
                }
            }
        } catch (Throwable throwable1) {
        }

        return null;
    }

    private static Identifier textureOf(
            Object object, LivingEntityRenderState livingEntityRenderState) {
        try {
            Method method = object.getClass().getMethod("getTextureLocation", LivingEntityRenderState.class);
            method.setAccessible(true);
            return (Identifier) method.invoke(object, livingEntityRenderState);
        } catch (Throwable throwable) {
            throw new IllegalStateException(throwable);
        }
    }

    public static int overrideModelTint(Object object) {
        try {
            LivingEntityRenderState livingEntityRenderState = (LivingEntityRenderState) object;
            Integer integer = Chams.modelTint(livingEntityRenderState);
            if (integer != null) {
                return integer;
            }

            Overtick overtick = (Overtick) ModuleRegistry.get("Overtick");
            if (overtick != null && overtick.isGhostState(livingEntityRenderState)) {
                int i = overtick.ghostAlpha(livingEntityRenderState);
                return i << 24 | 16777215;
            }
        } catch (Throwable throwable) {
        }

        return Integer.MIN_VALUE;
    }

    public static Object wrapCollector(Object object, Object object1, Object object2) {
        try {
            LivingEntityRenderState livingEntityRenderState = (LivingEntityRenderState) object2;
            SubmitNodeCollector submitNodeCollector = (SubmitNodeCollector) object1;
            object1 =
                    ArmourSnap.wrap(
                            livingEntityRenderState,
                            ArmorShaders.wrap(
                                    livingEntityRenderState,
                                    EmoteArmour.wrap(
                                            livingEntityRenderState, submitNodeCollector)));
        } catch (Throwable throwable1) {
        }

        try {
            if (Chams.active() && object instanceof AvatarRenderer) {
                return ChamsCollector.wrap((SubmitNodeCollector) object1);
            }
        } catch (Throwable throwable) {
        }

        return object1;
    }
}
