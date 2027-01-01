package dev.clarity.render.fog;

import com.mojang.blaze3d.pipeline.RenderTarget;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import dev.clarity.modules.visual.Fog;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL20;

final class Veil {
    private int mainProgram;
    private int cosProgram;
    private final Map<Integer, HashMap<String, Integer>> locs = new HashMap<>();
    private final float[] m16 = new float[16];
    private final float[] c1 = new float[3];
    private final float[] c2 = new float[3];
    private final float[] sunDir = new float[3];
    private final float[] sunCol = new float[3];
    private int current = 0;
    private double time = 0.0;
    private float radius;
    private float fade;
    private float lit;
    private float ground;

    void frame(Vec3 vec3, float f, float g, float[] h, float[] i, float j, float k, float l) {
        this.time = (this.time + g * Fog.flowSpeed()) % 100000.0;
        this.fade = l;
        this.radius = Fog.clearRadius() * (1.0F + 1.6F * (1.0F - l));
        this.ground = (float) (vec3.y - f);
        this.lit = (0.42F + 0.68F * j) * (0.7F + 0.3F * k);
        rgb(Fog.mainColor(), this.c1);
        rgb(Fog.secondColor(), this.c2);

        for (int m = 0; m < 3; m++) {
            this.sunDir[m] = h[m];
            this.sunCol[m] = i[m];
        }
    }

    boolean ready() {
        if (this.mainProgram != 0) {
            return true;
        }

        try {
            String string = ShaderFogRenderer.read("fog.vsh");
            String string1 = ShaderFogRenderer.read("veil.fsh");
            String string2 = String.valueOf(string1);
            this.cosProgram = ShaderFogRenderer.link(string, "#version 330 core\n#define CL_COSMETIC\n" + string2);
            String string3 = String.valueOf(string1);
            this.mainProgram = ShaderFogRenderer.link(string, "#version 330 core\n" + string3);
            return true;
        } catch (IOException iOException) {
            throw new RuntimeException(iOException);
        }
    }

    void bind(boolean bl, int i, Matrix4f matrix4f, RenderTarget renderTarget) {
        this.use(bl ? this.cosProgram : this.mainProgram);
        this.shared(matrix4f, renderTarget);
        this.set1i("uScene", 0);
        this.set1i("uSaved", 2);
        ShaderFogRenderer.bindTex3D(3, i);
        this.set1i("uNoise", 3);
    }

    private void shared(Matrix4f matrix4f, RenderTarget renderTarget) {
        this.set1i("uDepth", 1);
        matrix4f.get(this.m16);
        int i = this.u("uInvViewProj");
        if (i >= 0) {
            GL20.glUniformMatrix4fv(i, false, this.m16);
        }

        this.set2f("uTexel", 1.0F / renderTarget.width, 1.0F / renderTarget.height);
        this.set1f("uRadius", this.radius);
        this.set1f("uMaxA", Fog.maxOpacity());
        this.set1f("uFade", this.fade);
        this.set1f("uTime", (float) (this.time % 3600.0));
        this.set1f("uLit", this.lit);
        this.set1f("uGround", this.ground);
        this.set3f("uC1", this.c1);
        this.set3f("uC2", this.c2);
        this.set3f("uSunDir", this.sunDir);
        this.set3f("uSunCol", this.sunCol);
    }

    private static void rgb(int i, float[] f) {
        for (int j = 0; j < 3; j++) {
            f[j] = ShaderFogRenderer.lin((i >> 16 - 8 * j & 0xFF) / 255.0F);
        }
    }

    private void use(int i) {
        GL20.glUseProgram(i);
        this.current = i;
    }

    private int u(String string) {
        return this.locs
                .computeIfAbsent(this.current, integer -> new HashMap<>())
                .computeIfAbsent(
                        string, string1 -> GL20.glGetUniformLocation(this.current, string1));
    }

    private void set1i(String string, int i) {
        int j = this.u(string);
        if (j >= 0) {
            GL20.glUniform1i(j, i);
        }
    }

    private void set1f(String string, float f) {
        int i = this.u(string);
        if (i >= 0) {
            GL20.glUniform1f(i, f);
        }
    }

    private void set2f(String string, float f, float g) {
        int i = this.u(string);
        if (i >= 0) {
            GL20.glUniform2f(i, f, g);
        }
    }

    private void set3f(String string, float[] f) {
        int i = this.u(string);
        if (i >= 0) {
            GL20.glUniform3f(i, f[0], f[1], f[2]);
        }
    }

    void dispose() {
        if (this.mainProgram != 0) {
            GL20.glDeleteProgram(this.mainProgram);
        }

        if (this.cosProgram != 0) {
            GL20.glDeleteProgram(this.cosProgram);
        }

        this.mainProgram = this.cosProgram = 0;
        this.locs.clear();
    }
}
