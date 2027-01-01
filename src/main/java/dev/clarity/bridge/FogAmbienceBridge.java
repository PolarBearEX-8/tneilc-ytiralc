package dev.clarity.bridge;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.visual.Ambience;
import dev.clarity.modules.visual.SkyShaders;
import dev.clarity.render.sky.SkyShaderRenderer;
import net.minecraft.client.renderer.fog.FogData;

public final class FogAmbienceBridge {
    private FogAmbienceBridge() {}

    public static void onSetupFogReturn(Object object) {
        try {
            if (object == null) {
                return;
            }

            FogData fogData = (FogData) object;
            skyFog(fogData);
            if (Ambience.isOverrideFogColourEnabled()) {
                float[] f = Ambience.getFogColour();
                fogData.color.set(f[0], f[1], f[2], 1.0F);
            }

            if (Ambience.isOverrideFogDistanceEnabled()) {
                float g = Ambience.getFogDistanceChunks() * 16.0F;
                fogData.environmentalStart = 0.0F;
                fogData.environmentalEnd = g;
                fogData.renderDistanceStart = 0.0F;
                fogData.renderDistanceEnd = g;
                fogData.skyEnd = g;
                fogData.cloudEnd = g;
            }
        } catch (Throwable throwable) {
        }
    }

    private static void skyFog(FogData fogData) {
        try {
            if (fogData.color == null) {
                return;
            }

            if (!SkyShaders.matchFog() || !SkyShaderRenderer.wasActiveLastFrame()) {
                return;
            }

            if (Ambience.isOverrideFogColourEnabled()) {
                return;
            }

            String string = SkyShaders.preset();
            float[][] f = SkyShaders.colors();
            float[] g = SkyShaders.horizon(string, f[0], f[1]);
            fogData.color.set(g[0], g[1], g[2], fogData.color.w);
            if ("Fog".equals(string)) {
                float h = SkyShaders.fogDistance();
                float i = h * 0.04F;
                fogData.environmentalStart = Math.min(fogData.environmentalStart, i);
                fogData.environmentalEnd = Math.min(fogData.environmentalEnd, h);
                fogData.renderDistanceStart = Math.min(fogData.renderDistanceStart, i);
                fogData.renderDistanceEnd = Math.min(fogData.renderDistanceEnd, h);
                fogData.cloudEnd = Math.min(fogData.cloudEnd, h);
            }
        } catch (Throwable throwable) {
        }
    }
}
