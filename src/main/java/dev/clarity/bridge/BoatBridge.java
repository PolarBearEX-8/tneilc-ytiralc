package dev.clarity.bridge;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.clarity.modules.visual.BoatSkins;
import dev.clarity.render.PoseCapture;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.BoatRenderState;
import net.minecraft.world.entity.Entity;

public final class BoatBridge {
    private BoatBridge() {}

    public static void link(Object object, Object object1) {
        try {
            PoseCapture.link((Entity) object, (BoatRenderState) object1);
        } catch (Throwable throwable) {
        }
    }

    public static boolean hides(Object object) {
        try {
            return BoatSkins.hides((BoatRenderState) object);
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static void tilt(Object object, Object object1) {
        try {
            BoatSkins.tilt((AvatarRenderState) object, (PoseStack) object1);
        } catch (Throwable throwable) {
        }
    }
}
