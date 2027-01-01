package dev.clarity.bridge;

import dev.clarity.modules.visual.Ambience;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.joml.Vector3f;

public final class LightmapAmbienceBridge {
    private LightmapAmbienceBridge() {}

    public static void onExtractTail(Object object) {
        try {
            if (!Ambience.isOverrideLightmapEnabled()) {
                return;
            }

            LightmapRenderState lightmapRenderState = (LightmapRenderState) object;
            float[] f = Ambience.getLightmapColour();
            float g = f[0];
            float h = f[1];
            float i = f[2];
            if (g >= 1.0F && h >= 1.0F && i >= 1.0F) {
                return;
            }

            if (lightmapRenderState.blockLightTint instanceof Vector3f vector3f) {
                vector3f.mul(g, h, i);
            }

            if (lightmapRenderState.skyLightColor instanceof Vector3f vector3f1) {
                vector3f1.mul(g, h, i);
            }

            if (lightmapRenderState.ambientColor instanceof Vector3f vector3f2) {
                vector3f2.mul(g, h, i);
            }
        } catch (Throwable throwable) {
        }
    }
}
