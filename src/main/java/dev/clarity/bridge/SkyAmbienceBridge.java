package dev.clarity.bridge;

import dev.clarity.modules.visual.Ambience;
import dev.clarity.render.worldshader.WorldShaderRenderer;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import org.joml.Vector3f;

public final class SkyAmbienceBridge {
    private SkyAmbienceBridge() {}

    public static void onExtractSkyTail(Object object2, float n, Object object, Object object1) {
        try {
            SkyRenderState skyRenderState = (SkyRenderState) object1;
            if (Ambience.isOverrideTimeEnabled()) {
                long l = Ambience.getOverriddenDayTime();
                float g = (float) l / 24000.0F;
                float h = g * 360.0F;
                float i = h * (float) (Math.PI / 180.0);
                skyRenderState.sunAngle = i;
                skyRenderState.moonAngle = i + (float) Math.PI;
                skyRenderState.starAngle = i;
            }

            WorldShaderRenderer.sunAngle = skyRenderState.sunAngle;
            WorldShaderRenderer.haveSun = true;
            if (!Ambience.isOverrideSkyColourEnabled()) {
                return;
            }

            float[] j = Ambience.getSkyColour();
            if (!Ambience.isSkyGradientEnabled()) {
                skyRenderState.skyColor = colour(j[0], j[1], j[2]);
                return;
            }

            float[] f = Ambience.getSkyGradientColour2();
            float k = ((Camera) object).xRot();
            float m = (float) Math.max(0.0, Math.min(1.0, -k / 90.0));
            skyRenderState.skyColor =
                    colour(
                            j[0] + (f[0] - j[0]) * m,
                            j[1] + (f[1] - j[1]) * m,
                            j[2] + (f[2] - j[2]) * m);
        } catch (Throwable throwable) {
        }
    }

    private static Vector3f colour(float f, float g, float h) {
        return new Vector3f(
                Math.max(0.0F, Math.min(1.0F, f)),
                Math.max(0.0F, Math.min(1.0F, g)),
                Math.max(0.0F, Math.min(1.0F, h)));
    }
}
