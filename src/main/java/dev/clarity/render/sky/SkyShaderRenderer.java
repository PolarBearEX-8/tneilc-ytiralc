package dev.clarity.render.sky;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import dev.clarity.audio.AudioDemand;
import dev.clarity.compat.Depth;
import dev.clarity.modules.client.StreamProof;
import dev.clarity.modules.visual.SkyShaders;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.render.RawGlStateCapture;
import dev.clarity.render.compat.GlStateManager;
import dev.clarity.util.ClResource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.level.material.FogType;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryUtil;

public final class SkyShaderRenderer {
    private static final Matrix4f levelProjection = new Matrix4f();
    private static boolean haveProjection = false;
    private static final Matrix4f viewRotation = new Matrix4f();
    private static CameraRenderState cameraState;
    private static boolean activeThisFrame = false;
    private static boolean deferred = false;
    private static boolean depthGate = false;
    private static boolean deferredDrawn = false;
    private static boolean activeLastFrame = false;
    private static final Map<String, SkyProgram> programs = new HashMap<>();
    private static final Set<String> failed = new HashSet<>();
    private static SkyProgram upscaleProgram;
    private static boolean upscaleFailed = false;
    private static int noiseTex = 0;
    private static int samplerRepeat = 0;
    private static int samplerClamp = 0;
    private static int samplerSky = 0;
    private static final Map<String, Integer> skyboxTextures = new HashMap<>();
    private static final Map<String, Float> skyboxAspects = new HashMap<>();
    private static int vao = 0;
    private static int vbo = 0;
    private static int lowFbo = 0;
    private static int lowTex = 0;
    private static int lowW = 0;
    private static int lowH = 0;
    private static long lastNanos = 0L;
    private static double animTime = 0.0;
    private static double celestialAngle = 0.0;
    private static final Matrix4f tmpVP = new Matrix4f();
    private static final Matrix4f tmpInv = new Matrix4f();
    private static final Matrix3f tmpCel = new Matrix3f();
    private static final float[] mat4 = new float[16];
    private static final float[] mat3 = new float[9];
    private static final Vector3f CELESTIAL_AXIS = new Vector3f(0.0F, 0.766F, 0.643F);
    private static final Matrix4f handProjection = new Matrix4f();
    private static final AudioDemand.Frame audio = new AudioDemand.Frame();
    private static float dirSign = 1.0F;
    private static final Matrix4f projForPixel = new Matrix4f();
    private static final Vector4f tmpA = new Vector4f();
    private static final Vector4f tmpB = new Vector4f();

    private SkyShaderRenderer() {}

    public static void beginFrame(Matrix4fc matrix4fc, CameraRenderState cameraRenderState) {
        activeLastFrame = activeThisFrame;
        activeThisFrame = false;
        deferred = false;
        deferredDrawn = false;
        if (matrix4fc != null) {
            viewRotation.set(matrix4fc);
        }

        cameraState = cameraRenderState;
        if (SkyShaders.hideClouds()) {
            Minecraft.getInstance().gameRenderer.gameRenderState().levelRenderState.cloudColor = 0;
        }
    }

    public static void captureProjection(Matrix4fc matrix4fc) {
        levelProjection.set(matrix4fc);
        haveProjection = true;
    }

    public static void captureHandProjection(Matrix4fc matrix4fc) {
        if (matrix4fc != null) {
            handProjection.set(matrix4fc);
        }
    }

    public static boolean handProjection(Matrix4f matrix4f) {
        matrix4f.set(handProjection);
        Depth.classic(matrix4f);
        return handProjection.m23() != 0.0F && handProjection.isFinite();
    }

    public static boolean levelViewProjection(Matrix4f matrix4f) {
        Matrix4f matrix4f1 =
                haveProjection
                        ? levelProjection
                        : (cameraState != null ? cameraState.projectionMatrix : null);
        if (matrix4f1 == null) {
            return false;
        }

        matrix4f1.mul(viewRotation, matrix4f);
        return matrix4f.isFinite();
    }

    public static boolean classicViewProjection(Matrix4f matrix4f) {
        if (!levelViewProjection(matrix4f)) {
            return false;
        }

        Depth.classic(matrix4f);
        return matrix4f.isFinite();
    }

    public static boolean projection(Matrix4f matrix4f) {
        Matrix4f matrix4f1 =
                haveProjection
                        ? levelProjection
                        : (cameraState != null ? cameraState.projectionMatrix : null);
        if (matrix4f1 == null) {
            return false;
        }

        matrix4f.set(matrix4f1);
        return matrix4f.isFinite();
    }

    public static boolean cameraViewProjection(Matrix4f matrix4f) {
        CameraRenderState cameraRenderState = cameraState;
        if (cameraRenderState != null && cameraRenderState.projectionMatrix != null) {
            cameraRenderState.projectionMatrix.mul(viewRotation, matrix4f);
            return matrix4f.isFinite();
        } else {
            return false;
        }
    }

    public static boolean levelProjection(Matrix4f matrix4f) {
        Matrix4f matrix4f1 =
                haveProjection
                        ? levelProjection
                        : (cameraState != null ? cameraState.projectionMatrix : null);
        if (matrix4f1 == null) {
            return false;
        }

        matrix4f.set(matrix4f1);
        return matrix4f.isFinite();
    }

    public static void cameraAxes(float[] f, float[] g, float[] h) {
        f[0] = viewRotation.m00();
        f[1] = viewRotation.m10();
        f[2] = viewRotation.m20();
        g[0] = viewRotation.m01();
        g[1] = viewRotation.m11();
        g[2] = viewRotation.m21();
        h[0] = -viewRotation.m02();
        h[1] = -viewRotation.m12();
        h[2] = -viewRotation.m22();
    }

    public static boolean isActiveThisFrame() {
        return activeThisFrame;
    }

    static boolean drawn() {
        return activeThisFrame || deferredDrawn;
    }

    public static boolean wasActiveLastFrame() {
        return activeLastFrame && SkyShaders.active();
    }

    public static boolean tryRender(boolean bl) {
        if (!SkyShaders.active()) {
            return false;
        }

        if (bl && !SkyShaders.inTheEnd()) {
            return false;
        }

        CameraRenderState cameraRenderState = cameraState;
        if (cameraRenderState != null
                && cameraRenderState.fogType != null
                && cameraRenderState.fogType != FogType.NONE
                && cameraRenderState.fogType != FogType.ATMOSPHERIC) {
            return false;
        }

        if (StreamProof.hideSkyShaders()) {
            deferred = true;
            return false;
        }

        boolean bl1;
        try {
            bl1 = draw();
        } catch (Throwable throwable) {
            bl1 = false;
        }

        activeThisFrame = bl1;
        return bl1;
    }

    public static void drawDeferred() {
        if (deferred) {
            deferred = false;
            depthGate = true;

            try {
                deferredDrawn = draw();
            } catch (Throwable throwable) {
            } finally {
                depthGate = false;
            }
        }
    }

    private static void gate() {
        if (depthGate) {
            GlStateManager._enableDepthTest();
            GL11.glDepthFunc(518);
            GL11.glDepthRange(0.0, 0.0);
        }
    }

    private static void ungate() {
        if (depthGate) {
            GL11.glDepthRange(0.0, 1.0);
            GlStateManager._disableDepthTest();
        }
    }

    private static boolean bindSky(int i, RenderTarget renderTarget) {
        if (i == 0) {
            return RawFramebufferUtil.bindDirect(renderTarget);
        }

        GL30.glBindFramebuffer(36160, i);
        GL11.glViewport(0, 0, renderTarget.width, renderTarget.height);
        return true;
    }

    private static boolean draw() {
        RenderSystem.assertOnRenderThread();
        Minecraft minecraft = Minecraft.getInstance();
        RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
        if (renderTarget != null && renderTarget.width > 0 && renderTarget.height > 0) {
            String string = SkyShaders.preset();
            String string1 = SkyShaders.presetFile(string);
            if (!failed.contains(string1)) {
                Set<String> set = failed;
                String string3 = String.valueOf(string);
                String string2 = String.valueOf(string1);
                if (!set.contains(string2 + ":" + string3)) {
                    if (!computeMatrices()) {
                        return false;
                    }

                    tickClocks();

                    try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                        SkyProgram skyProgram = program(string1);
                        if (skyProgram != null && ensureCommon()) {
                            float f = SkyShaders.resolutionScale();
                            boolean bl = f < 0.999F && !upscaleFailed;
                            int i = renderTarget.width;
                            int j = renderTarget.height;
                            int k = bl ? Math.max(1, Math.round(i * f)) : i;
                            int l = bl ? Math.max(1, Math.round(j * f)) : j;
                            GlStateManager._disableDepthTest();
                            GlStateManager._depthMask(false);
                            GlStateManager._disableBlend();
                            GlStateManager._disableCull();
                            GlStateManager._disableScissorTest();
                            GL11.glColorMask(true, true, true, true);
                            if (bl && !ensureLowTarget(k, l)) {
                                bl = false;
                                k = i;
                                l = j;
                            }

                            int m =
                                    !depthGate
                                                    && minecraft.gameRenderer.gameRenderState()
                                                            .optionsRenderState
                                                            .improvedFog
                                            ? GL11.glGetInteger(36006)
                                            : 0;
                            if (bl) {
                                GL30.glBindFramebuffer(36160, lowFbo);
                                GL11.glDrawBuffer(36064);
                                GlStateManager._viewport(0, 0, k, l);
                            } else if (!bindSky(m, renderTarget)) {
                                return false;
                            }

                            int n = boundSampler0();
                            GlStateManager._activeTexture(33984);
                            GlStateManager._bindTexture(noiseTex);
                            GL33.glBindSampler(0, samplerRepeat);
                            int o = 0;
                            boolean bl1 = SkyShaders.isSkyboxPreset(string);
                            if (bl1) {
                                int p = skyboxTexture(SkyShaders.skyboxImage(string));
                                if (p == 0) {
                                    set = failed;
                                    String string5 = String.valueOf(string);
                                    String string4 = String.valueOf(string1);
                                    set.add(string4 + ":" + string5);
                                    GL33.glBindSampler(0, n);
                                    return false;
                                }

                                GlStateManager._activeTexture(33985);
                                o = GL11.glGetInteger(35097);
                                GlStateManager._bindTexture(p);
                                GL33.glBindSampler(1, samplerSky);
                                GlStateManager._activeTexture(33984);
                            }

                            GL20.glUseProgram(skyProgram.id);
                            setUniforms(skyProgram, string, l);
                            CustomSky customSky = SkyShaders.custom;
                            if (customSky != null) {
                                customSky.begin(skyProgram.id);
                            }

                            if (bl1) {
                                skyProgram.set1i("uSkybox", 1);
                                skyProgram.set1i("uFaceMask", SkyShaders.skyboxFaceMask());
                                Float float_ =
                                        (Float) skyboxAspects.get(SkyShaders.skyboxImage(string));
                                skyProgram.set1f("uSkyAspect", float_ != null ? float_ : 1.0F);
                            }

                            if (!bl) {
                                gate();
                            }

                            drawTriangle();
                            if (!bl) {
                                ungate();
                            }

                            if (customSky != null) {
                                customSky.end();
                            }

                            if (bl1) {
                                GL33.glBindSampler(1, o);
                            }

                            if (bl) {
                                SkyProgram skyProgram1 = upscale();
                                if (skyProgram1 != null && bindSky(m, renderTarget)) {
                                    GlStateManager._bindTexture(lowTex);
                                    GL33.glBindSampler(0, samplerClamp);
                                    GL20.glUseProgram(skyProgram1.id);
                                    skyProgram1.set1i("uSource", 0);
                                    gate();
                                    drawTriangle();
                                    ungate();
                                }
                            }

                            GL33.glBindSampler(0, n);
                            return true;
                        }

                        return false;
                    }
                }
            }

            return false;
        } else {
            return false;
        }
    }

    static float time() {
        return (float) (animTime % 10000.0);
    }

    static int noiseTexture() {
        return noiseTex;
    }

    static int noiseSampler() {
        return samplerRepeat;
    }

    static boolean prepareIdle() {
        if (!ensureCommon()) {
            return false;
        }

        if (!drawn() && System.nanoTime() - lastNanos > 1000000L) {
            tickClocks();
        }

        return true;
    }

    static boolean drawInto(float[] f, float g) {
        String string = SkyShaders.preset();
        SkyProgram skyProgram = (SkyProgram) programs.get(SkyShaders.presetFile(string));
        if (skyProgram != null && noiseTex != 0 && vao != 0) {
            int i = boundSampler0();
            int j = 0;
            GlStateManager._bindTexture(noiseTex);
            GL33.glBindSampler(0, samplerRepeat);
            boolean bl = SkyShaders.isSkyboxPreset(string);
            if (bl) {
                int k = skyboxTexture(SkyShaders.skyboxImage(string));
                if (k == 0) {
                    GL33.glBindSampler(0, i);
                    return false;
                }

                GlStateManager._activeTexture(33985);
                j = GL11.glGetInteger(35097);
                GlStateManager._bindTexture(k);
                GL33.glBindSampler(1, samplerSky);
                GlStateManager._activeTexture(33984);
            }

            GL20.glUseProgram(skyProgram.id);
            setUniforms(skyProgram, string, 1080);
            if (bl) {
                skyProgram.set1i("uSkybox", 1);
                skyProgram.set1i("uFaceMask", SkyShaders.skyboxFaceMask());
                Float float1 = (Float) skyboxAspects.get(SkyShaders.skyboxImage(string));
                skyProgram.set1f("uSkyAspect", float1 != null ? float1 : 1.0F);
            }

            skyProgram.setMat4("uInvViewProj", f);
            skyProgram.set1f("uDirSign", 1.0F);
            skyProgram.set1f("uPixel", g);
            CustomSky customSky = SkyShaders.custom;
            if (customSky != null) {
                customSky.begin(skyProgram.id);
            }

            drawTriangle();
            if (customSky != null) {
                customSky.end();
            }

            if (bl) {
                GL33.glBindSampler(1, j);
            }

            GL33.glBindSampler(0, i);
            return true;
        } else {
            return false;
        }
    }

    private static void setUniforms(SkyProgram skyProgram, String string, int i) {
        float[][] f = SkyShaders.colors();
        float[] g = f[0];
        float[] h = f[1];
        float[] j = SkyShaders.horizon(string, g, h);
        tmpInv.get(mat4);
        skyProgram.setMat4("uInvViewProj", mat4);
        skyProgram.set1i("uNoise", 0);
        skyProgram.set1f("uTime", (float) (animTime % 10000.0));
        skyProgram.set3f("uColor1", lin(g[0]), lin(g[1]), lin(g[2]));
        skyProgram.set3f("uColor2", lin(h[0]), lin(h[1]), lin(h[2]));
        skyProgram.set1f("uIntensity", SkyShaders.intensity());
        skyProgram.set1f("uScale", SkyShaders.scale());
        skyProgram.set1f("uStars", SkyShaders.stars());
        skyProgram.set1f("uBrightness", SkyShaders.brightness());
        skyProgram.set3f("uHorizon", j[0], j[1], j[2]);
        skyProgram.set1f(
                "uHorizonFog",
                !SkyShaders.isSkyboxPreset(string) && !SkyShaders.isScene(string)
                        ? SkyShaders.horizonBlend()
                        : 0.0F);
        skyProgram.set1f("uDirSign", dirSign);
        tmpCel.rotation((float) celestialAngle, CELESTIAL_AXIS).get(mat3);
        skyProgram.setMat3("uCelestial", mat3);
        float k = Math.abs(projForPixel.m11());
        skyProgram.set1f("uPixel", k > 1.0E-4F ? 2.0F / (k * i) : 0.002F);
        if (SkyShaders.isAudioPreset(string)) {
            setAudioUniforms(skyProgram);
        }
    }

    private static void setAudioUniforms(SkyProgram skyProgram) {
        audio.reactivity = SkyShaders.reactivity();
        AudioDemand.sample(audio, animTime, SkyShaders.idleBeat());
        skyProgram.set1fv("uBands", audio.bands);
        skyProgram.set1f("uBass", audio.bass);
        skyProgram.set1fv("uBeatAge", audio.beatAges);
        skyProgram.set1fv("uBeatId", audio.beatIds);
        skyProgram.set1f("uLevel", audio.level);
        skyProgram.set1f("uTreble", audio.treble);
        skyProgram.set1f("uFlash", audio.flash);
        skyProgram.set1f("uPhase", (float) (audio.phase % 10000.0));
        skyProgram.set1f("uReact", audio.reactivity);
    }

    private static boolean computeMatrices() {
        Matrix4f matrix4f;
        if (haveProjection) {
            matrix4f = levelProjection;
        } else {
            if (cameraState == null || cameraState.projectionMatrix == null) {
                return false;
            }

            matrix4f = cameraState.projectionMatrix;
        }

        projForPixel.set(matrix4f);
        Depth.classic(matrix4f.mul(viewRotation, tmpVP));
        if (tmpVP.isFinite() && !(Math.abs(tmpVP.determinant()) < 1.0E-12F)) {
            tmpVP.invert(tmpInv);
            if (!tmpInv.isFinite()) {
                return false;
            }

            tmpInv.transform(0.0F, 0.0F, -1.0F, 1.0F, tmpA);
            tmpInv.transform(0.0F, 0.0F, 1.0F, 1.0F, tmpB);
            float f = tmpB.x * tmpA.w - tmpA.x * tmpB.w;
            float g = tmpB.y * tmpA.w - tmpA.y * tmpB.w;
            float h = tmpB.z * tmpA.w - tmpA.z * tmpB.w;
            float i = -viewRotation.m02();
            float j = -viewRotation.m12();
            float k = -viewRotation.m22();
            dirSign = f * i + g * j + h * k < 0.0F ? -1.0F : 1.0F;
            return true;
        } else {
            return false;
        }
    }

    private static void tickClocks() {
        long l = System.nanoTime();
        double d = lastNanos == 0L ? 0.0 : (l - lastNanos) / 1.0E9;
        lastNanos = l;
        d = Math.max(0.0, Math.min(d, 0.1));
        animTime = animTime + d * SkyShaders.speed();
        celestialAngle =
                (celestialAngle + d * SkyShaders.rotation() * 0.010471975511965976) % (Math.PI * 2);
    }

    private static float lin(float f) {
        return (float) Math.pow(Math.max(f, 0.0F), 2.2);
    }

    public static void install(String string, String string1) {
        if (!ensureCommon()) {
            throw new RuntimeException("no noise texture");
        }

        SkyProgram skyProgram;
        try {
            skyProgram = SkyProgram.custom(string1);
        } catch (IOException iOException) {
            throw new RuntimeException(iOException.getMessage());
        }

        programs.put(string, skyProgram);
    }

    public static int programId(String string) {
        SkyProgram skyProgram = (SkyProgram) programs.get(string);
        return skyProgram == null ? 0 : skyProgram.id;
    }

    public static void drop(String string) {
        SkyProgram skyProgram = (SkyProgram) programs.remove(string);
        if (skyProgram != null) {
            skyProgram.delete();
        }
    }

    public static int sharedNoise() {
        return ensureCommon() ? noiseTex : 0;
    }

    private static SkyProgram program(String string) {
        SkyProgram skyProgram = (SkyProgram) programs.get(string);
        if (skyProgram != null) {
            return skyProgram;
        }

        try {
            skyProgram = SkyProgram.preset(string);
            programs.put(string, skyProgram);
            return skyProgram;
        } catch (Throwable throwable) {
            failed.add(string);
            return null;
        }
    }

    private static SkyProgram upscale() {
        if (upscaleProgram == null && !upscaleFailed) {
            try {
                upscaleProgram = SkyProgram.upscale();
            } catch (Throwable throwable) {
                upscaleFailed = true;
            }

            return upscaleProgram;
        } else {
            return upscaleProgram;
        }
    }

    private static boolean ensureCommon() {
        if (vao == 0) {
            vao = GL30.glGenVertexArrays();
            vbo = GL15.glGenBuffers();
            GL30.glBindVertexArray(vao);
            GL15.glBindBuffer(34962, vbo);
            GL15.glBufferData(
                    34962,
                    new float[] {-1.0F, -1.0F, 0.0F, 3.0F, -1.0F, 0.0F, -1.0F, 3.0F, 0.0F},
                    35044);
            GL20.glEnableVertexAttribArray(0);
            GL20.glVertexAttribPointer(0, 3, 5126, false, 12, 0L);
            GL30.glBindVertexArray(0);
        }

        if (samplerRepeat == 0) {
            samplerRepeat = makeSampler(10497);
            samplerClamp = makeSampler(33071);
        }

        if (samplerSky == 0) {
            samplerSky = makeSampler(33071);
        }

        if (noiseTex == 0) {
            noiseTex = buildNoise();
        }

        return noiseTex != 0;
    }

    private static int skyboxTexture(String string) {
        Integer integer = (Integer) skyboxTextures.get(string);
        if (integer != null) {
            return integer;
        }

        int i = 0;
        ByteBuffer byteBuffer = null;
        ByteBuffer byteBuffer1 = null;

        try {
            String string1 = String.valueOf(string);

            try (InputStream inputStream =
                    ClResource.stream(SkyShaderRenderer.class, "/assets/clarity/skyboxes/" + string1)) {
                if (inputStream == null) {
                    String string2 = String.valueOf(string);
                    throw new IOException("missing skybox " + string2);
                }

                byte[] b = inputStream.readAllBytes();
                byteBuffer = MemoryUtil.memAlloc(b.length);
                byteBuffer.put(b).flip();
                int[] j = new int[1];
                int[] k = new int[1];
                int[] l = new int[1];
                byteBuffer1 = STBImage.stbi_load_from_memory(byteBuffer, j, k, l, 4);
                if (byteBuffer1 == null) {
                    String string3 = String.valueOf(string);
                    throw new IOException("decode failed " + string3);
                }

                int m = GL11.glGetInteger(35055);
                GL15.glBindBuffer(35052, 0);
                int n = GL11.glGetInteger(3314);
                int o = GL11.glGetInteger(3316);
                int p = GL11.glGetInteger(3315);
                int q = GL11.glGetInteger(3317);
                GL11.glPixelStorei(3314, 0);
                GL11.glPixelStorei(3316, 0);
                GL11.glPixelStorei(3315, 0);
                GL11.glPixelStorei(3317, 1);
                int r = GL11.glGetInteger(32873);
                i = GL11.glGenTextures();
                GlStateManager._activeTexture(33984);
                GlStateManager._bindTexture(i);
                GL11.glTexParameteri(3553, 10241, 9987);
                GL11.glTexParameteri(3553, 10240, 9729);
                GL11.glTexImage2D(3553, 0, 32856, j[0], k[0], 0, 6408, 5121, byteBuffer1);
                GL30.glGenerateMipmap(3553);
                skyboxAspects.put(string, (float) j[0] / Math.max(1, k[0]));
                GlStateManager._bindTexture(r);
                GL11.glPixelStorei(3314, n);
                GL11.glPixelStorei(3316, o);
                GL11.glPixelStorei(3315, p);
                GL11.glPixelStorei(3317, q);
                GL15.glBindBuffer(35052, m);
            }
        } catch (Throwable throwable1) {
            if (i != 0) {
                GL11.glDeleteTextures(i);
                i = 0;
            }
        } finally {
            if (byteBuffer1 != null) {
                STBImage.stbi_image_free(byteBuffer1);
            }

            if (byteBuffer != null) {
                MemoryUtil.memFree(byteBuffer);
            }
        }

        skyboxTextures.put(string, i);
        return i;
    }

    private static int makeSampler(int i) {
        int j = GL33.glGenSamplers();
        GL33.glSamplerParameteri(j, 10241, 9729);
        GL33.glSamplerParameteri(j, 10240, 9729);
        GL33.glSamplerParameteri(j, 10242, i);
        GL33.glSamplerParameteri(j, 10243, i);
        return j;
    }

    private static int buildNoise() {
        short s = 256;
        byte[] b = new byte[65536];
        byte[] c = new byte[65536];
        byte[] d = new byte[65536];
        int i = -1640531527;

        for (int j = 0; j < 65536; j++) {
            int q = i ^ i << 13;
            int r = q ^ q >>> 17;
            int t = r ^ r << 5;
            b[j] = (byte) (t >>> 24);
            int u = t ^ t << 13;
            int v = u ^ u >>> 17;
            int w = v ^ v << 5;
            c[j] = (byte) (w >>> 24);
            int x = w ^ w << 13;
            int y = x ^ x >>> 17;
            i = y ^ y << 5;
            d[j] = (byte) (i >>> 24);
        }

        ByteBuffer byteBuffer = MemoryUtil.memAlloc(262144);

        try {
            for (int k = 0; k < 256; k++) {
                for (int l = 0; l < 256; l++) {
                    int m = k * 256 + l;
                    int n = (k - 17 & 0xFF) * 256 + (l - 37 & 0xFF);
                    byteBuffer.put(b[m]).put(b[n]).put(c[m]).put(d[m]);
                }
            }

            byteBuffer.flip();
            int z = GL11.glGetInteger(35055);
            GL15.glBindBuffer(35052, 0);
            int ba = GL11.glGetInteger(3314);
            int bb = GL11.glGetInteger(3316);
            int bc = GL11.glGetInteger(3315);
            int o = GL11.glGetInteger(3317);
            GL11.glPixelStorei(3314, 0);
            GL11.glPixelStorei(3316, 0);
            GL11.glPixelStorei(3315, 0);
            GL11.glPixelStorei(3317, 4);
            int p = GL11.glGenTextures();
            GlStateManager._activeTexture(33984);
            GlStateManager._bindTexture(p);
            GL11.glTexParameteri(3553, 10241, 9729);
            GL11.glTexParameteri(3553, 10240, 9729);
            GL11.glTexParameteri(3553, 10242, 10497);
            GL11.glTexParameteri(3553, 10243, 10497);
            GL11.glTexParameteri(3553, 33085, 0);
            GL11.glTexImage2D(3553, 0, 32856, 256, 256, 0, 6408, 5121, byteBuffer);
            GL11.glPixelStorei(3314, ba);
            GL11.glPixelStorei(3316, bb);
            GL11.glPixelStorei(3315, bc);
            GL11.glPixelStorei(3317, o);
            GL15.glBindBuffer(35052, z);
            return p;
        } finally {
            MemoryUtil.memFree(byteBuffer);
        }
    }

    private static boolean ensureLowTarget(int i, int j) {
        if (lowFbo != 0 && lowW == i && lowH == j) {
            return true;
        }

        if (lowTex == 0) {
            lowTex = GL11.glGenTextures();
        }

        GlStateManager._activeTexture(33984);
        GlStateManager._bindTexture(lowTex);
        GL11.glTexParameteri(3553, 10241, 9729);
        GL11.glTexParameteri(3553, 10240, 9729);
        GL11.glTexParameteri(3553, 33085, 0);
        int k = GL11.glGetInteger(35055);
        GL15.glBindBuffer(35052, 0);
        GL11.glTexImage2D(3553, 0, 34842, i, j, 0, 6408, 5126, (FloatBuffer) null);
        GL15.glBindBuffer(35052, k);
        if (lowFbo == 0) {
            lowFbo = GL30.glGenFramebuffers();
        }

        GL30.glBindFramebuffer(36160, lowFbo);
        GL30.glFramebufferTexture2D(36160, 36064, 3553, lowTex, 0);
        boolean bl = GL30.glCheckFramebufferStatus(36160) == 36053;
        lowW = bl ? i : 0;
        lowH = bl ? j : 0;
        if (!bl) {}

        return bl;
    }

    private static int boundSampler0() {
        GlStateManager._activeTexture(33984);
        return GL11.glGetInteger(35097);
    }

    private static void drawTriangle() {
        GL30.glBindVertexArray(vao);
        GL11.glDrawArrays(4, 0, 3);
        GL30.glBindVertexArray(0);
    }

    public static void dispose() {
        try {
            for (SkyProgram skyProgram : programs.values()) {
                skyProgram.delete();
            }

            programs.clear();
            if (upscaleProgram != null) {
                upscaleProgram.delete();
                upscaleProgram = null;
            }

            if (noiseTex != 0) {
                GL11.glDeleteTextures(noiseTex);
                noiseTex = 0;
            }

            for (int i : skyboxTextures.values()) {
                if (i != 0) {
                    GL11.glDeleteTextures(i);
                }
            }

            skyboxTextures.clear();
            skyboxAspects.clear();
            if (samplerSky != 0) {
                GL33.glDeleteSamplers(samplerSky);
                samplerSky = 0;
            }

            if (lowTex != 0) {
                GL11.glDeleteTextures(lowTex);
                lowTex = 0;
            }

            if (lowFbo != 0) {
                GL30.glDeleteFramebuffers(lowFbo);
                lowFbo = 0;
            }

            if (samplerRepeat != 0) {
                GL33.glDeleteSamplers(samplerRepeat);
                samplerRepeat = 0;
            }

            if (samplerClamp != 0) {
                GL33.glDeleteSamplers(samplerClamp);
                samplerClamp = 0;
            }

            if (vbo != 0) {
                GL15.glDeleteBuffers(vbo);
                vbo = 0;
            }

            if (vao != 0) {
                GL30.glDeleteVertexArrays(vao);
                vao = 0;
            }
        } catch (Throwable throwable) {
        }
    }
}
