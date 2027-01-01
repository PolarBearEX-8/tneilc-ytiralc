package dev.clarity.render.esp;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.MeshData.DrawState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import dev.clarity.Unload;
import dev.clarity.compat.Depth;
import dev.clarity.compat.Tesselator;
import dev.clarity.compat.VertexMultiConsumer;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.visual.HandShaders;
import dev.clarity.modules.visual.ItemESP;
import dev.clarity.modules.visual.PlayerESP;
import dev.clarity.render.GLCompat;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.render.RawGlStateCapture;
import dev.clarity.render.Shader;
import dev.clarity.render.ShaderHelper;
import dev.clarity.render.StreamProofCameraState;
import dev.clarity.render.StreamProofOverlay;
import dev.clarity.render.compat.GlStateManager;
import dev.clarity.render.handshader.HandFx;
import dev.clarity.render.sky.SkyShaderRenderer;
import dev.clarity.render.worldfx.CorpseFx;
import dev.clarity.util.AccessorCompat;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;

public final class ShaderEspRenderer {
    private static final Map<EntityRenderState, Integer> tagged = new IdentityHashMap<>();
    private static final ArrayList<Entity> taggedEntities = new ArrayList<>();
    private static final ArrayList<Entity> frameEntities = new ArrayList<>();
    private static boolean taggedThisFrame = false;
    private static long frame = 0L;
    private static long maskFrame = -1L;
    private static long compositeFrame = -1L;
    private static long corpseFrame = -1L;
    private static long deferFrame = -1L;
    private static final Map<Entity, Integer> taggedColors = new IdentityHashMap<>();
    private static final Map<Entity, Integer> frameColors = new IdentityHashMap<>();
    private static final Set outlinePasses =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private static Shader downShader;
    private static Shader blurShader;
    private static Shader glowShader;
    private static Shader handMaskShader;
    private static final ShaderEspRenderer.Target espScene = new ShaderEspRenderer.Target();
    private static final ShaderEspRenderer.Target espDepth = new ShaderEspRenderer.Target();
    private static boolean initDone = false;
    private static boolean initFailed = false;
    private static final ShaderEspRenderer.Target mask = new ShaderEspRenderer.Target();
    private static final ShaderEspRenderer.Target g2a = new ShaderEspRenderer.Target();
    private static final ShaderEspRenderer.Target g2b = new ShaderEspRenderer.Target();
    private static final ShaderEspRenderer.Target g4a = new ShaderEspRenderer.Target();
    private static final ShaderEspRenderer.Target g4b = new ShaderEspRenderer.Target();
    private static int samplerLinear = 0;
    private static final long START = System.nanoTime();
    private static double animTime = 0.0;
    private static long lastNanos = 0L;
    public static final int COMBO_TAG = 16646398;
    private static volatile int comboId = Integer.MIN_VALUE;
    private static volatile int comboTagColor = 16646398;
    private static volatile int pendingId = Integer.MIN_VALUE;
    private static volatile int pendingStyle = 0;
    private static volatile long pendingAt = 0L;
    private static final Map<Integer, Long> hidden = new ConcurrentHashMap<>();
    private static Shader capShader;
    private static final ShaderEspRenderer.Target side = new ShaderEspRenderer.Target();
    private static Shader cosMaskShader;
    private static boolean cosFailed = false;
    private static final Matrix4f COS_VP = new Matrix4f();
    private static final Vector4f COS_V = new Vector4f();
    private static final Matrix4f EMO_P = new Matrix4f();
    private static final Vector4f EMO_V = new Vector4f();
    private static final FloatBuffer EMO_M = BufferUtils.createFloatBuffer(16);
    private static final int[] QUAD = new int[] {0, 1, 2, 0, 2, 3};
    private static final double[] EMO_BOX = new double[4];
    private static FloatBuffer emoData = BufferUtils.createFloatBuffer(30720);
    private static BufferBuilder emoBuilder;
    private static int[] segTex = new int[16];
    private static int[] segStart = new int[16];
    private static int segN;
    private static int emoRgb = -1;
    private static int emoTex;
    private static int emoProg;
    private static int emoVao;
    private static int emoVbo;
    private static int emoSampler;
    private static int emoUProj;
    private static int emoUTag;
    private static long emoBoxFrame = -1L;
    private static boolean emoBoxOk;
    private static boolean emoFailed;
    private static final Matrix4f AN_VP = new Matrix4f();
    private static final Matrix4f AN_P = new Matrix4f();
    private static final Matrix4f AN_PREV = new Matrix4f();
    private static final Vector4f AN_V = new Vector4f();
    private static final float[] AN_NOW = new float[32];
    private static final float[] AN_OLD = new float[32];
    private static double anPx;
    private static double anPy;
    private static double anPz;
    private static boolean anHave;
    private static final Matrix4f BOX_VP = new Matrix4f();
    private static final Vector4f BOX_V = new Vector4f();

    private ShaderEspRenderer() {}

    public static void setComboTarget(int i) {
        if (pendingId == Integer.MIN_VALUE) {
            comboId = i;
        }
    }

    public static void requestCorpse(int i, int j) {
        pendingId = i;
        pendingStyle = j;
        pendingAt = System.nanoTime();
        comboId = i;
    }

    public static void hide(int i) {
        hidden.put(i, System.nanoTime());
    }

    public static boolean isHidden(int i) {
        Long long_ = (Long) hidden.get(i);
        if (long_ == null) {
            return false;
        } else if (System.nanoTime() - long_ > 4000000000L) {
            hidden.remove(i);
            return false;
        } else {
            return true;
        }
    }

    private static boolean espOn() {
        return PlayerESP.active() || ItemESP.shaderActive();
    }

    private static boolean anyOn() {
        return espOn() || comboId != Integer.MIN_VALUE;
    }

    public static void tagState(Entity entity, EntityRenderState entityRenderState) {
        int i = -1;
        if (entity instanceof Player player
                && PlayerESP.active()
                && PlayerESP.shouldTarget(player)) {
            i = PlayerESP.colorFor(player) & 16777215;
        } else if (entity instanceof ItemEntity
                && ItemESP.shaderActive()
                && ItemESP.shaderInclude(entity)) {
            i = ItemESP.shaderColor() & 16777215;
        }

        boolean bl = entity != null && entity.getId() == comboId;
        if (i >= 0 || bl) {
            if (i < 0) {
                i = 16646398;
            } else {
                int j = i >> 16 & 0xFF;
                int k = i >> 8 & 0xFF;
                int l = i & 0xFF;
                if (Math.max(j, Math.max(k, l)) < 8) {
                    i = 526344;
                }

                if (i == 0) {
                    i ^= 65793;
                }

                if (i == 16646398) {
                    i ^= 131072;
                }
            }

            if (bl) {
                comboTagColor = i;
            }

            entityRenderState.outlineColor = i;
            synchronized (tagged) {
                tagged.put(entityRenderState, i);
                if (entity != null) {
                    taggedEntities.add(entity);
                    taggedColors.put(entity, i);
                }
            }
        }
    }

    public static void afterExtract(LevelRenderState levelRenderState) {
        frame++;
        boolean bl = false;
        synchronized (tagged) {
            if (!tagged.isEmpty()
                    && anyOn()
                    && levelRenderState != null
                    && levelRenderState.entityRenderStates != null) {
                for (EntityRenderState entityRenderState : levelRenderState.entityRenderStates) {
                    Integer integer = (Integer) tagged.get(entityRenderState);
                    if (integer != null) {
                        entityRenderState.outlineColor = integer;
                        bl = true;
                    }
                }
            }

            tagged.clear();
            frameEntities.clear();
            frameColors.clear();
            if (bl) {
                frameEntities.addAll(taggedEntities);
                frameColors.putAll(taggedColors);
            }

            taggedEntities.clear();
            taggedColors.clear();
        }

        taggedThisFrame = bl;
    }

    public static void captureMask() {
        if (taggedThisFrame && anyOn()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft != null && minecraft.levelRenderer != null) {
                RenderTarget renderTarget =
                        AccessorCompat.entityOutlineTarget(minecraft.levelRenderer);
                if (renderTarget != null && renderTarget.width > 0 && renderTarget.height > 0) {
                    try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                        if (ensure(mask, renderTarget.width, renderTarget.height, false)) {
                            if (RawFramebufferUtil.bindDirect(renderTarget)) {
                                GlStateManager._disableScissorTest();
                                GL30.glBindFramebuffer(36009, mask.fbo);
                                GL30.glBlitFramebuffer(
                                        0,
                                        0,
                                        renderTarget.width,
                                        renderTarget.height,
                                        0,
                                        0,
                                        mask.w,
                                        mask.h,
                                        16384,
                                        9728);
                                maskFrame = frame;
                            }
                        }
                    } catch (Throwable throwable) {
                    }
                }
            }
        }
    }

    public static void registerOutlinePasses(List list) {
        if (list != null) {
            for (Object object : list) {
                if (object != null) {
                    outlinePasses.add(object);
                }
            }
        }
    }

    public static boolean onOutlinePass(Object object) {
        if (taggedThisFrame && anyOn() && outlinePasses.contains(object)) {
            if (compositeFrame != frame && deferFrame != frame) {
                try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                    captureMask();
                    if (maskFrame == frame) {
                        corpse();
                        if (canDefer()) {
                            deferFrame = frame;
                            return true;
                        }

                        if (espOn()) {
                            drawComposite();
                        }
                    }
                } catch (Throwable throwable) {
                }

                compositeFrame = frame;
            }

            return true;
        } else {
            return false;
        }
    }

    private static boolean canDefer() {
        return !StreamProofCameraState.insideStreamPass && !Unload.isUnloaded();
    }

    private static void corpse() {
        if (corpseFrame != frame) {
            corpseFrame = frame;
            processCorpse();
        }
    }

    public static void afterWorldEffects() {
        if (deferFrame == frame && compositeFrame != frame) {
            compositeFrame = frame;
            if (maskFrame == frame && espOn()) {
                try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                    drawComposite();
                } catch (Throwable throwable) {
                }
            }
        }
    }

    public static boolean onDoEntityOutline() {
        if (taggedThisFrame && anyOn()) {
            if (compositeFrame != frame && maskFrame == frame) {
                try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                    corpse();
                    if (espOn()) {
                        drawComposite();
                    }
                } catch (Throwable throwable) {
                }

                compositeFrame = frame;
            }

            return true;
        } else {
            return false;
        }
    }

    private static boolean isCosmetic(String string) {
        return string != null
                && (string.startsWith("sdfhat")
                        || string.startsWith("sdfcos")
                        || string.startsWith("chinahat")
                        || string.startsWith("bandana"));
    }

    public static void tapCosmetic(String string, FloatBuffer floatBuffer, int i, int j) {
        if (!cosFailed && i > 0 && maskFrame == frame && compositeFrame != frame && mask.fbo != 0) {
            if (isCosmetic(string) && espOn()) {
                try {
                    double d = 0.0;
                    double e = 0.0;
                    double f = 0.0;

                    for (int k = 0; k < i; k++) {
                        int l = k * j;
                        d += floatBuffer.get(l);
                        e += floatBuffer.get(l + 1);
                        f += floatBuffer.get(l + 2);
                    }

                    d /= i;
                    e /= i;
                    f /= i;
                    Vec3 vec31 = ClarityRenderUtils.getCameraPos();
                    double w = d + vec31.x;
                    double g = e + vec31.y;
                    double h = f + vec31.z;
                    Minecraft minecraft = Minecraft.getInstance();
                    float m = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
                    int n = -1;
                    synchronized (tagged) {
                        double o = Double.MAX_VALUE;

                        for (Entity entity : (Iterable<Entity>) frameEntities) {
                            if (entity != null && !entity.isRemoved()) {
                                Vec3 vec3 = entity.getPosition(m);
                                AABB aABB =
                                        entity.getBoundingBox()
                                                .move(
                                                        vec3.x - entity.getX(),
                                                        vec3.y - entity.getY(),
                                                        vec3.z - entity.getZ())
                                                .inflate(1.3, 1.0, 1.3);
                                if (aABB.contains(w, g, h)) {
                                    double q =
                                            (aABB.getCenter().x - w) * (aABB.getCenter().x - w)
                                                    + (aABB.getCenter().z - h)
                                                            * (aABB.getCenter().z - h);
                                    Integer integer = (Integer) frameColors.get(entity);
                                    if (integer != null && q < o) {
                                        o = q;
                                        n = integer;
                                    }
                                }
                            }
                        }
                    }

                    if (n < 0 || n == 16646398) {
                        return;
                    }

                    int[] x = null;
                    if (SkyShaderRenderer.levelViewProjection(COS_VP)) {
                        double y = 1.0;
                        double ba = 1.0;
                        double bb = -1.0;
                        double bc = -1.0;
                        boolean bl = true;
                        int r = 0;

                        while (true) {
                            if (r < i && bl) {
                                int s = r * j;
                                COS_V.set(
                                        floatBuffer.get(s),
                                        floatBuffer.get(s + 1),
                                        floatBuffer.get(s + 2),
                                        1.0F);
                                COS_VP.transform(COS_V);
                                if (!(COS_V.w <= 0.05F)) {
                                    double be = COS_V.x / COS_V.w;
                                    double v = COS_V.y / COS_V.w;
                                    y = Math.min(y, be);
                                    bb = Math.max(bb, be);
                                    ba = Math.min(ba, v);
                                    bc = Math.max(bc, v);
                                    r++;
                                    continue;
                                }

                                bl = false;
                            }

                            if (bl) {
                                r = Math.max(0, (int) Math.floor((y * 0.5 + 0.5) * mask.w) - 2);
                                int bd =
                                        Math.max(
                                                0, (int) Math.floor((ba * 0.5 + 0.5) * mask.h) - 2);
                                int t =
                                        Math.min(
                                                mask.w,
                                                (int) Math.ceil((bb * 0.5 + 0.5) * mask.w) + 2);
                                int u =
                                        Math.min(
                                                mask.h,
                                                (int) Math.ceil((bc * 0.5 + 0.5) * mask.h) + 2);
                                if (t <= r || u <= bd) {
                                    return;
                                }

                                x = new int[] {r, bd, t - r, u - bd};
                            }
                            break;
                        }
                    }

                    if (!ensure(side, mask.w, mask.h, false)) {
                        return;
                    }

                    if (cosMaskShader == null) {
                        cosMaskShader = new Shader("esp", "cosmetic_mask");
                    }

                    int z = GL11.glGetInteger(35725);
                    GL30.glBindFramebuffer(36160, side.fbo);
                    GL11.glDrawBuffer(36064);
                    GlStateManager._viewport(0, 0, side.w, side.h);
                    if (x != null) {
                        GlStateManager._enableScissorTest();
                        GlStateManager._scissorBox(x[0], x[1], x[2], x[3]);
                    } else {
                        GlStateManager._disableScissorTest();
                    }

                    GL11.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
                    GL11.glClear(16384);
                    GlStateManager._disableDepthTest();
                    GlStateManager._depthMask(false);
                    GL11.glDrawArrays(4, 0, i);
                    GlStateManager._disableBlend();
                    GL30.glBindFramebuffer(36160, mask.fbo);
                    GL11.glDrawBuffer(36064);
                    GlStateManager._viewport(0, 0, mask.w, mask.h);
                    GlStateManager._activeTexture(33984);
                    int p = GL11.glGetInteger(32873);
                    GlStateManager._bindTexture(side.tex);
                    cosMaskShader.bind();
                    cosMaskShader.setUniform1i("Side", 0);
                    cosMaskShader.setUniform3f(
                            "uTag",
                            (n >> 16 & 0xFF) / 255.0F,
                            (n >> 8 & 0xFF) / 255.0F,
                            (n & 0xFF) / 255.0F);
                    ShaderHelper.drawFullScreenQuad();
                    cosMaskShader.unbind();
                    GlStateManager._bindTexture(p);
                    GL20.glUseProgram(z);
                } catch (Throwable throwable) {
                    cosFailed = true;
                }
            }
        }
    }

    public static boolean emoteBegin() {
        emoRgb = -1;
        emoBuilder = null;
        if (!emoFailed
                && maskFrame == frame
                && compositeFrame != frame
                && mask.fbo != 0
                && espOn()) {
            Minecraft minecraft = Minecraft.getInstance();
            Integer integer;
            synchronized (tagged) {
                integer = (Integer) frameColors.get(minecraft.player);
            }

            if (integer != null && integer != 16646398) {
                emoRgb = integer;
                segN = 0;
                emoData.clear();
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    public static VertexConsumer emoteWrap(VertexConsumer vertexConsumer, Identifier identifier) {
        if (emoRgb >= 0 && vertexConsumer != null) {
            try {
                emoteFlush();
                emoTex = textureId(identifier);
                emoBuilder =
                        Tesselator.getInstance()
                                .begin(
                                        PrimitiveTopology.QUADS,
                                        emoTex != 0
                                                ? DefaultVertexFormat.POSITION_TEX
                                                : DefaultVertexFormat.POSITION);
                return VertexMultiConsumer.create(vertexConsumer, emoBuilder);
            } catch (Throwable throwable) {
                emoBuilder = null;
                emoRgb = -1;
                emoFailed = true;
                return vertexConsumer;
            }
        } else {
            return vertexConsumer;
        }
    }

    private static int textureId(Identifier identifier) {
        if (identifier == null) {
            return 0;
        }

        try {
            TextureHandle textureHandle =
                    Minecraft.getInstance().getTextureManager().getTexture(identifier);
            return textureHandle == null
                    ? 0
                    : RawFramebufferUtil.getGlId(textureHandle.textureView().texture());
        } catch (Throwable throwable) {
            return 0;
        }
    }

    private static void emoteFlush() {
        BufferBuilder bufferBuilder = emoBuilder;
        emoBuilder = null;
        if (bufferBuilder != null) {
            MeshData meshData;
            try {
                meshData = bufferBuilder.buildOrThrow();
            } catch (IllegalStateException illegalStateException) {
                return;
            }

            try {
                DrawState drawState = meshData.drawState();
                int i = drawState.vertexCount() & -4;
                int j =
                        (emoTex != 0
                                        ? DefaultVertexFormat.POSITION_TEX
                                        : DefaultVertexFormat.POSITION)
                                .getVertexSize();
                if (i == 0) {
                    return;
                }

                ByteBuffer byteBuffer = meshData.vertexBuffer().order(ByteOrder.nativeOrder());
                int k = emoData.position() + i / 4 * 30;
                if (k > emoData.capacity()) {
                    FloatBuffer floatBuffer =
                            BufferUtils.createFloatBuffer(Math.max(k, emoData.capacity() * 2));
                    emoData.flip();
                    floatBuffer.put(emoData);
                    emoData = floatBuffer;
                }

                if (segN == segTex.length) {
                    segTex = Arrays.copyOf(segTex, segN * 2);
                    segStart = Arrays.copyOf(segStart, segN * 2);
                }

                segTex[segN] = emoTex;
                segStart[segN++] = emoData.position() / 5;
                boolean bl = emoTex != 0;
                int l = byteBuffer.position();

                for (int b = 0; b < i; b += 4) {
                    for (int m = 0; m < 6; m++) {
                        int n = l + (b + QUAD[m]) * j;
                        emoData.put(byteBuffer.getFloat(n))
                                .put(byteBuffer.getFloat(n + 4))
                                .put(byteBuffer.getFloat(n + 8));
                        if (bl) {
                            emoData.put(byteBuffer.getFloat(n + 12))
                                    .put(byteBuffer.getFloat(n + 16));
                        } else {
                            emoData.put(-1.0F).put(-1.0F);
                        }
                    }
                }
            } finally {
                meshData.close();
            }
        }
    }

    public static void emoteEnd() {
        if (emoRgb >= 0) {
            int i = emoRgb;
            emoRgb = -1;

            try {
                emoteFlush();
                int j = emoData.position() / 5;
                if (j == 0 || maskFrame != frame || compositeFrame == frame || mask.fbo == 0) {
                    return;
                }

                if (!SkyShaderRenderer.projection(EMO_P)) {
                    return;
                }

                if (emoProg != 0 || emoteProgram()) {
                    emoteBounds(j);

                    try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                        GL30.glBindFramebuffer(36160, mask.fbo);
                        GL11.glDrawBuffer(36064);
                        GlStateManager._viewport(0, 0, mask.w, mask.h);
                        GlStateManager._disableScissorTest();
                        GlStateManager._disableDepthTest();
                        GlStateManager._depthMask(false);
                        GlStateManager._disableBlend();
                        GlStateManager._disableCull();
                        GL11.glColorMask(true, true, true, true);
                        GL20.glUseProgram(emoProg);
                        EMO_M.clear();
                        EMO_P.get(EMO_M);
                        GL20.glUniformMatrix4fv(emoUProj, false, EMO_M);
                        GL20.glUniform3f(
                                emoUTag,
                                (i >> 16 & 0xFF) / 255.0F,
                                (i >> 8 & 0xFF) / 255.0F,
                                (i & 0xFF) / 255.0F);
                        GL30.glBindVertexArray(emoVao);
                        GL15.glBindBuffer(34962, emoVbo);
                        emoData.flip();
                        GL15.glBufferData(34962, emoData, 35040);
                        GlStateManager._activeTexture(33984);
                        int k = GL11.glGetInteger(35097);
                        GL33.glBindSampler(0, emoSampler);

                        for (int l = 0; l < segN; l++) {
                            int m = segStart[l];
                            int n = l + 1 < segN ? segStart[l + 1] : j;
                            if (n > m) {
                                GL11.glBindTexture(3553, segTex[l]);
                                GL11.glDrawArrays(4, m, n - m);
                            }
                        }

                        GL33.glBindSampler(0, k);
                        return;
                    }
                }

                emoFailed = true;
            } catch (Throwable throwable1) {
                emoFailed = true;
                return;
            } finally {
                emoData.clear();
                segN = 0;
            }
        }
    }

    private static void emoteBounds(int i) {
        double d = 1.0;
        double e = 1.0;
        double f = -1.0;
        double g = -1.0;
        boolean bl = true;

        for (int b = 0; b < i && bl; b += 6) {
            for (int c = 0; c < 6; c += c == 2 ? 3 : 1) {
                int j = (b + c) * 5;
                EMO_V.set(emoData.get(j), emoData.get(j + 1), emoData.get(j + 2), 1.0F);
                EMO_P.transform(EMO_V);
                if (EMO_V.w <= 0.05F) {
                    bl = false;
                    break;
                }

                double h = EMO_V.x / EMO_V.w;
                double k = EMO_V.y / EMO_V.w;
                d = Math.min(d, h);
                f = Math.max(f, h);
                e = Math.min(e, k);
                g = Math.max(g, k);
            }
        }

        EMO_BOX[0] = d;
        EMO_BOX[1] = e;
        EMO_BOX[2] = f;
        EMO_BOX[3] = g;
        emoBoxOk = bl;
        emoBoxFrame = frame;
    }

    private static boolean emoteProgram() {
        int i = emoteShader(35633, "#version 330 core\nlayout(location = 0) in vec3 Position;\nlayout(location = 1) in vec2 UV;\nuniform mat4 uProj;\nout vec2 vUv;\nvoid main() {\n    vUv = UV;\n    gl_Position = uProj * vec4(Position, 1.0);\n}\n");
        int j = emoteShader(35632, "#version 330 core\nin vec2 vUv;\nuniform sampler2D uTex;\nuniform vec3 uTag;\nout vec4 outColor;\nvoid main() {\n    if (vUv.x > -0.5 && texture(uTex, vUv).a < 0.1) discard;\n    outColor = vec4(uTag, 1.0);\n}\n");
        if (i != 0 && j != 0) {
            int k = GL20.glCreateProgram();
            GL20.glAttachShader(k, i);
            GL20.glAttachShader(k, j);
            GL20.glLinkProgram(k);
            GL20.glDeleteShader(i);
            GL20.glDeleteShader(j);
            if (GL20.glGetProgrami(k, 35714) == 0) {
                GL20.glDeleteProgram(k);
                return false;
            } else {
                emoUProj = GL20.glGetUniformLocation(k, "uProj");
                emoUTag = GL20.glGetUniformLocation(k, "uTag");
                int l = GL11.glGetInteger(35725);
                GL20.glUseProgram(k);
                GL20.glUniform1i(GL20.glGetUniformLocation(k, "uTex"), 0);
                GL20.glUseProgram(l);
                int m = GL11.glGetInteger(34229);
                int n = GL11.glGetInteger(34964);
                emoVao = GL30.glGenVertexArrays();
                emoVbo = GL15.glGenBuffers();
                GL30.glBindVertexArray(emoVao);
                GL15.glBindBuffer(34962, emoVbo);
                GL20.glEnableVertexAttribArray(0);
                GL20.glVertexAttribPointer(0, 3, 5126, false, 20, 0L);
                GL20.glEnableVertexAttribArray(1);
                GL20.glVertexAttribPointer(1, 2, 5126, false, 20, 12L);
                GL30.glBindVertexArray(m);
                GL15.glBindBuffer(34962, n);
                emoSampler = GL33.glGenSamplers();
                GL33.glSamplerParameteri(emoSampler, 10241, 9728);
                GL33.glSamplerParameteri(emoSampler, 10240, 9728);
                GL33.glSamplerParameteri(emoSampler, 10242, 33071);
                GL33.glSamplerParameteri(emoSampler, 10243, 33071);
                emoProg = k;
                return true;
            }
        } else {
            return false;
        }
    }

    private static int emoteShader(int i, String string) {
        int j = GL20.glCreateShader(i);
        GLCompat.shaderSource(j, string);
        GL20.glCompileShader(j);
        if (GL20.glGetShaderi(j, 35713) == 0) {
            GL20.glDeleteShader(j);
            return 0;
        } else {
            return j;
        }
    }

    private static void drawComposite() {
        if (ensureInit()) {
            Minecraft minecraft = Minecraft.getInstance();
            RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
            if (renderTarget != null
                    && renderTarget.width > 0
                    && renderTarget.height > 0
                    && mask.fbo != 0) {
                tick();

                try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                    int[] i = new int[3];

                    for (int j = 0; j < 3; j++) {
                        GlStateManager._activeTexture(33984 + j);
                        i[j] = GL11.glGetInteger(35097);
                    }

                    try {
                        draw(renderTarget);
                    } finally {
                        for (int k = 0; k < 3; k++) {
                            GL33.glBindSampler(k, i[k]);
                        }

                        GlStateManager._activeTexture(33984);
                    }
                } catch (Throwable throwable) {
                }
            }
        }
    }

    private static void processCorpse() {
        if (pendingId != Integer.MIN_VALUE) {
            int i = pendingId;
            if (System.nanoTime() - pendingAt > 1500000000L) {
                pendingId = Integer.MIN_VALUE;
                comboId = Integer.MIN_VALUE;
            } else {
                Minecraft minecraft = Minecraft.getInstance();
                Entity entity = minecraft.level == null ? null : minecraft.level.getEntity(i);
                RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
                if (entity != null && renderTarget != null && mask.fbo != 0) {
                    try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                        if (capShader == null) {
                            capShader = new Shader("esp", "corpse_cap");
                        }

                        if (ensureInit()) {
                            Matrix4f matrix4f = new Matrix4f();
                            if (SkyShaderRenderer.levelViewProjection(matrix4f)) {
                                Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                                float f =
                                        minecraft
                                                .getDeltaTracker()
                                                .getGameTimeDeltaPartialTick(false);
                                Vec3 vec31 = entity.getPosition(f);
                                AABB aABB =
                                        entity.getBoundingBox()
                                                .move(
                                                        vec31.x - entity.getX(),
                                                        vec31.y - entity.getY(),
                                                        vec31.z - entity.getZ());
                                double d = (aABB.minX + aABB.maxX) * 0.5;
                                double e = (aABB.minY + aABB.maxY) * 0.5;
                                double g = (aABB.minZ + aABB.maxZ) * 0.5;
                                double h = Math.max(aABB.getXsize(), aABB.getYsize()) * 0.65 + 0.15;
                                double j = 9.0;
                                double k = 9.0;
                                double l = -9.0;
                                double m = -9.0;
                                Vector4f vector4f = new Vector4f();

                                for (int n = 0; n < 8; n++) {
                                    vector4f.set(
                                            (float) (d + ((n & 1) == 0 ? -h : h) - vec3.x),
                                            (float) (e + ((n & 2) == 0 ? -h : h) - vec3.y),
                                            (float) (g + ((n & 4) == 0 ? -h : h) - vec3.z),
                                            1.0F);
                                    matrix4f.transform(vector4f);
                                    if (vector4f.w <= 0.05F) {
                                        pendingId = Integer.MIN_VALUE;
                                        comboId = Integer.MIN_VALUE;
                                        return;
                                    }

                                    j = Math.min(j, vector4f.x / vector4f.w);
                                    l = Math.max(l, vector4f.x / vector4f.w);
                                    k = Math.min(k, vector4f.y / vector4f.w);
                                    m = Math.max(m, vector4f.y / vector4f.w);
                                }

                                j = Math.max(-1.0, j);
                                k = Math.max(-1.0, k);
                                l = Math.min(1.0, l);
                                m = Math.min(1.0, m);
                                if (!(l - j < 0.005) && !(m - k < 0.005)) {
                                    double bj = (l - j) * 0.5 * renderTarget.width;
                                    double o = (m - k) * 0.5 * renderTarget.height;
                                    double p = Math.min(1.0, 512.0 / Math.max(bj, o));
                                    int q = Math.max(8, (int) Math.round(bj * p));
                                    int r = Math.max(8, (int) Math.round(o * p));
                                    CorpseFx.Slot slot = CorpseFx.acquire(q, r);
                                    int s = RawFramebufferUtil.getDepthTextureId(renderTarget);
                                    Matrix4f matrix4f1 =
                                            Depth.classic(new Matrix4f(matrix4f)).invert();
                                    int[] t = new int[3];

                                    for (int u = 0; u < 3; u++) {
                                        GlStateManager._activeTexture(33984 + u);
                                        t[u] = GL11.glGetInteger(35097);
                                    }

                                    try {
                                        GlStateManager._disableBlend();
                                        GlStateManager._disableDepthTest();
                                        GlStateManager._disableScissorTest();
                                        GlStateManager._disableCull();
                                        GL30.glBindFramebuffer(36160, CorpseFx.fbo(slot));
                                        GL11.glDrawBuffer(36064);
                                        GlStateManager._viewport(0, 0, q, r);
                                        bind(0, mask.tex);
                                        bind(1, RawFramebufferUtil.getColorTextureId(renderTarget));
                                        capShader.bind();
                                        capShader.setUniform1i("Mask", 0);
                                        capShader.setUniform1i("Scene", 1);
                                        if (s != 0) {
                                            bind(2, s);
                                        }

                                        capShader.setUniform1i("Depth", 2);
                                        capShader.setUniformMatrix4f(
                                                "uInvViewProj", matrix4f1.get(new float[16]));
                                        capShader.setUniform3f(
                                                "uCenter",
                                                (float) (d - vec3.x),
                                                (float) (e - vec3.y),
                                                (float) (g - vec3.z));
                                        double bk =
                                                0.5
                                                                * Math.sqrt(
                                                                        aABB.getXsize()
                                                                                        * aABB
                                                                                                .getXsize()
                                                                                + aABB.getYsize()
                                                                                        * aABB
                                                                                                .getYsize()
                                                                                + aABB.getZsize()
                                                                                        * aABB
                                                                                                .getZsize())
                                                        + 0.35;
                                        capShader.setUniform1f("uRadius", s != 0 ? (float) bk : 0.0F);
                                        capShader.setUniform4f(
                                                "uRect",
                                                (float) (j * 0.5 + 0.5),
                                                (float) (k * 0.5 + 0.5),
                                                (float) (l * 0.5 + 0.5),
                                                (float) (m * 0.5 + 0.5));
                                        int w = comboTagColor;
                                        capShader.setUniform3f(
                                                "uTag",
                                                (w >> 16 & 0xFF) / 255.0F,
                                                (w >> 8 & 0xFF) / 255.0F,
                                                (w & 0xFF) / 255.0F);
                                        ShaderHelper.drawFullScreenQuad();
                                        capShader.unbind();
                                    } finally {
                                        for (int y = 0; y < 3; y++) {
                                            GL33.glBindSampler(y, t[y]);
                                        }

                                        GlStateManager._activeTexture(33984);
                                    }

                                    float[] bl = new float[3];
                                    float[] v = new float[3];
                                    float[] bm = new float[3];
                                    SkyShaderRenderer.cameraAxes(bl, v, bm);
                                    double x = d - vec3.x;
                                    double z = e - vec3.y;
                                    double ba = g - vec3.z;
                                    vector4f.set((float) x, (float) z, (float) ba, 1.0F);
                                    matrix4f.transform(vector4f);
                                    double bb = vector4f.x / vector4f.w;
                                    double bc = vector4f.y / vector4f.w;
                                    vector4f.set(
                                            (float) (x + bl[0]),
                                            (float) (z + bl[1]),
                                            (float) (ba + bl[2]),
                                            1.0F);
                                    matrix4f.transform(vector4f);
                                    double bd = vector4f.x / vector4f.w - bb;
                                    vector4f.set(
                                            (float) (x + v[0]),
                                            (float) (z + v[1]),
                                            (float) (ba + v[2]),
                                            1.0F);
                                    matrix4f.transform(vector4f);
                                    double be = vector4f.y / vector4f.w - bc;
                                    if (!(Math.abs(bd) < 1.0E-5) && !(Math.abs(be) < 1.0E-5)) {
                                        double bf = (l - j) / bd;
                                        double bg = (m - k) / be;
                                        double bh = ((j + l) * 0.5 - bb) / bd;
                                        double bi = ((k + m) * 0.5 - bc) / be;
                                        CorpseFx.addAnchored(
                                                slot,
                                                new double[] {d, e, g},
                                                bh,
                                                bi,
                                                bf,
                                                bg,
                                                aABB.minY,
                                                pendingStyle,
                                                aABB.getXsize(),
                                                aABB.getYsize(),
                                                i);
                                        hidden.put(i, System.nanoTime());
                                    }
                                } else {
                                    pendingId = Integer.MIN_VALUE;
                                    comboId = Integer.MIN_VALUE;
                                }
                            }
                        }
                    } catch (Throwable throwable) {
                    } finally {
                        pendingId = Integer.MIN_VALUE;
                        comboId = Integer.MIN_VALUE;
                    }
                } else {
                    pendingId = Integer.MIN_VALUE;
                    comboId = Integer.MIN_VALUE;
                }
            }
        }
    }

    private static double[] unproject(Matrix4f matrix4f, double d, double e, float f, Vec3 vec3) {
        Vector4f vector4f = new Vector4f((float) d, (float) e, f, 1.0F);
        matrix4f.transform(vector4f);
        return new double[] {
            vector4f.x / vector4f.w + vec3.x,
            vector4f.y / vector4f.w + vec3.y,
            vector4f.z / vector4f.w + vec3.z
        };
    }

    private static boolean drawHandStyle(
            RenderTarget renderTarget, ModuleBase moduleBase, String string) {
        int i = renderTarget.width;
        int j = renderTarget.height;
        if (!ensure(espScene, i, j, false) || !ensure(espDepth, i, j, false)) {
            return false;
        }

        if (!RawFramebufferUtil.bindDirect(renderTarget)) {
            return false;
        }

        GlStateManager._disableScissorTest();
        GL30.glBindFramebuffer(36009, espScene.fbo);
        GL30.glBlitFramebuffer(0, 0, i, j, 0, 0, i, j, 16384, 9728);
        GlStateManager._disableBlend();
        GlStateManager._disableDepthTest();
        target(espDepth);
        bind(0, mask.tex);
        handMaskShader.bind();
        handMaskShader.setUniform1i("Mask", 0);
        handMaskShader.setUniform3f("uSkip", 0.99607843F, 0.0F, 0.99607843F);
        ShaderHelper.drawFullScreenQuad();
        handMaskShader.unbind();
        HandShaders.useSource(moduleBase);

        try {
            anchors();
            HandFx.renderEsp(string, renderTarget, espScene.tex, espDepth.tex);
        } finally {
            HandShaders.useSource(null);
        }

        return true;
    }

    private static void anchors() {
        int i = 0;
        Arrays.fill(AN_NOW, 0.0F);
        Arrays.fill(AN_OLD, 0.0F);
        Minecraft minecraft = Minecraft.getInstance();
        Vec3 vec3 = ClarityRenderUtils.getCameraPos();
        boolean bl =
                SkyShaderRenderer.levelViewProjection(AN_VP) && SkyShaderRenderer.projection(AN_P);
        if (bl) {
            float f = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            float g = AN_P.m11();
            ArrayList<Entity> arrayList;
            synchronized (tagged) {
                arrayList = new ArrayList<>(frameEntities);
            }

            Vec3 vec32 = minecraft.player != null ? minecraft.player.getEyePosition(f) : vec3;
            arrayList.sort(
                    Comparator.comparingDouble(
                            entity1 -> entity1.getPosition(f).distanceToSqr(vec32)));

            for (Entity entity : (Iterable<Entity>) arrayList) {
                if (i >= 8) {
                    break;
                }

                if (entity != null && !entity.isRemoved()) {
                    Vec3 vec31 = entity.getPosition(f).add(0.0, entity.getBbHeight() * 0.55, 0.0);
                    AN_V.set(
                            (float) (vec31.x - vec3.x),
                            (float) (vec31.y - vec3.y),
                            (float) (vec31.z - vec3.z),
                            1.0F);
                    AN_VP.transform(AN_V);
                    if (!(AN_V.w <= 0.05F)) {
                        int j = i * 4;
                        AN_NOW[j] = AN_V.x / AN_V.w * 0.5F + 0.5F;
                        AN_NOW[j + 1] = AN_V.y / AN_V.w * 0.5F + 0.5F;
                        AN_NOW[j + 2] = 0.5F * g / AN_V.w;
                        if (anHave) {
                            AN_V.set(
                                    (float) (vec31.x - anPx),
                                    (float) (vec31.y - anPy),
                                    (float) (vec31.z - anPz),
                                    1.0F);
                            AN_PREV.transform(AN_V);
                        }

                        if (anHave && AN_V.w > 0.05F) {
                            AN_OLD[j] = AN_V.x / AN_V.w * 0.5F + 0.5F;
                            AN_OLD[j + 1] = AN_V.y / AN_V.w * 0.5F + 0.5F;
                            AN_OLD[j + 2] = 0.5F * g / AN_V.w;
                        } else {
                            AN_OLD[j] = AN_NOW[j];
                            AN_OLD[j + 1] = AN_NOW[j + 1];
                            AN_OLD[j + 2] = AN_NOW[j + 2];
                        }

                        i++;
                    }
                }
            }

            AN_PREV.set(AN_VP);
            anPx = vec3.x;
            anPy = vec3.y;
            anPz = vec3.z;
            anHave = true;
        }

        HandFx.espAnchors(i, AN_NOW, AN_OLD);
    }

    private static boolean draw(RenderTarget renderTarget) {
        if (PlayerESP.active()) {
            return drawHandStyle(renderTarget, PlayerESP.instance(), PlayerESP.mode());
        }

        int i = renderTarget.width;
        int j = renderTarget.height;
        float f = j / 1080.0F;
        GlStateManager._disableBlend();
        GlStateManager._disableDepthTest();
        GlStateManager._disableScissorTest();
        GlStateManager._disableCull();
        float g = ItemESP.shaderRadius();
        float h = Math.max(0.5F, g * f / 1.6F);
        int k = h <= 6.0F ? 2 : 4;
        ShaderEspRenderer.Target target = k == 2 ? g2a : g4a;
        ShaderEspRenderer.Target target1 = k == 2 ? g2b : g4b;
        if (ensure(target, i / k, j / k, true) && ensure(target1, i / k, j / k, true)) {
            float l = h * 4.0F + 12.0F * f;
            int[] m = screenBox(i, j, l);
            if (m != null) {
                GlStateManager._disableScissorTest();
                GL11.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
                target(target1);
                GL11.glClear(16384);
                target(target);
                GL11.glClear(16384);
                scissor(m, k);
            }

            bind(0, mask.tex);
            target(target);
            downShader.bind();
            downShader.setUniform1i("Mask", 0);
            downShader.setUniform3f("uSkip", 0.99607843F, 0.0F, 0.99607843F);
            downShader.setUniform2f("srcTexel", 1.0F / mask.w, 1.0F / mask.h);
            downShader.setUniform1f("spread", k == 2 ? 0.5F : 1.0F);
            ShaderHelper.drawFullScreenQuad();
            downShader.unbind();
            blur(target, target1, h / k);
            if (m != null) {
                scissor(m, 1);
            }

            if (!StreamProofOverlay.bindWorldLayer(renderTarget)
                    && !RawFramebufferUtil.bindDirect(renderTarget)) {
                return false;
            }

            GlStateManager._enableBlend();
            GlStateManager._blendFuncSeparate(1, 771, 1, 771);
            GL14.glBlendEquation(32774);
            bind(0, mask.tex);
            bind(2, target.tex);
            Shader shader = glowShader;
            float n = (float) (animTime % 3600.0);
            shader.bind();
            shader.setUniform1i("Mask", 0);
            shader.setUniform1i("Scene", 1);
            shader.setUniform1i("Glow", 2);
            shader.setUniform2f("texel", 1.0F / i, 1.0F / j);
            shader.setUniform1f("pxScale", f);
            shader.setUniform1f("time", n);
            shader.setUniform1i("chroma", 0);
            shader.setUniform1f("uTwoTone", 0.0F);
            shader.setUniform3f("uCore", 0.0F, 0.0F, 0.0F);
            shader.setUniform1f("outline", 1.0F);
            shader.setUniform1f("intensity", 1.0F);
            shader.setUniform1f("fill", 0.3F);
            shader.setUniform3f("uSkip", 0.99607843F, 0.0F, 0.99607843F);
            shader.setUniform1f("aspect", (float) i / j);
            shader.setUniform2f("glowTexel", 1.0F / target.w, 1.0F / target.h);
            ShaderHelper.drawFullScreenQuad();
            shader.unbind();
            GlStateManager._disableScissorTest();
            return true;
        } else {
            return false;
        }
    }

    private static void scissor(int[] i, int j) {
        GlStateManager._enableScissorTest();
        int k = i[0] / j;
        int l = i[1] / j;
        int m = (i[2] + j - 1) / j;
        int n = (i[3] + j - 1) / j;
        GlStateManager._scissorBox(k, l, Math.max(1, m - k), Math.max(1, n - l));
    }

    private static int[] screenBox(int i, int j, float f) {
        ArrayList<Entity> arrayList;
        synchronized (tagged) {
            arrayList = new ArrayList<>(frameEntities);
        }

        if (arrayList.isEmpty()) {
            return null;
        }

        Matrix4f matrix4f = BOX_VP;
        if (!SkyShaderRenderer.levelViewProjection(matrix4f)) {
            return null;
        }

        Minecraft minecraft = Minecraft.getInstance();
        Vec3 vec3 = ClarityRenderUtils.getCameraPos();
        float g = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        double d = 1.0;
        double e = 1.0;
        double h = -1.0;
        double k = -1.0;
        Vector4f vector4f = BOX_V;

        for (Entity entity : (Iterable<Entity>) arrayList) {
            if (entity != null && !entity.isRemoved()) {
                Vec3 vec31 = entity.getPosition(g);
                AABB aABB =
                        entity.getBoundingBox()
                                .move(
                                        vec31.x - entity.getX(),
                                        vec31.y - entity.getY(),
                                        vec31.z - entity.getZ())
                                .inflate(0.6);

                for (int l = 0; l < 8; l++) {
                    vector4f.set(
                            (float) (((l & 1) == 0 ? aABB.minX : aABB.maxX) - vec3.x),
                            (float) (((l & 2) == 0 ? aABB.minY : aABB.maxY) - vec3.y),
                            (float) (((l & 4) == 0 ? aABB.minZ : aABB.maxZ) - vec3.z),
                            1.0F);
                    matrix4f.transform(vector4f);
                    if (vector4f.w <= 0.05F) {
                        return null;
                    }

                    double m = vector4f.x / vector4f.w;
                    double n = vector4f.y / vector4f.w;
                    d = Math.min(d, m);
                    h = Math.max(h, m);
                    e = Math.min(e, n);
                    k = Math.max(k, n);
                }
            }
        }

        if (emoBoxFrame == frame) {
            if (!emoBoxOk) {
                return null;
            }

            d = Math.min(d, EMO_BOX[0]);
            e = Math.min(e, EMO_BOX[1]);
            h = Math.max(h, EMO_BOX[2]);
            k = Math.max(k, EMO_BOX[3]);
        }

        if (!(h < d) && !(k < e)) {
            int o = (int) Math.floor((d * 0.5 + 0.5) * i - f);
            int p = (int) Math.ceil((h * 0.5 + 0.5) * i + f);
            int q = (int) Math.floor((e * 0.5 + 0.5) * j - f);
            int r = (int) Math.ceil((k * 0.5 + 0.5) * j + f);
            o = Math.max(0, o);
            q = Math.max(0, q);
            p = Math.min(i, p);
            r = Math.min(j, r);
            if (p <= o || r <= q) {
                return null;
            } else {
                return (long) (p - o) * (r - q) > (long) i * j * 0.8
                        ? null
                        : new int[] {o, q, p, r};
            }
        } else {
            return null;
        }
    }

    private static void blur(
            ShaderEspRenderer.Target target, ShaderEspRenderer.Target target1, float f) {
        f = Math.min(f, 16.0F);
        blurShader.bind();
        blurShader.setUniform1i("Source", 2);
        blurShader.setUniform1f("sigma", f);
        target(target1);
        bind(2, target.tex);
        blurShader.setUniform2f("direction", 1.0F / target.w, 0.0F);
        ShaderHelper.drawFullScreenQuad();
        target(target);
        bind(2, target1.tex);
        blurShader.setUniform2f("direction", 0.0F, 1.0F / target1.h);
        ShaderHelper.drawFullScreenQuad();
        blurShader.unbind();
    }

    private static void tick() {
        long l = System.nanoTime();
        double d = lastNanos == 0L ? 0.0 : Math.min(0.1, (l - lastNanos) / 1.0E9);
        lastNanos = l;
        animTime += d;
    }

    private static boolean ensureInit() {
        if (initDone) {
            return true;
        }

        if (initFailed) {
            return false;
        }

        try {
            downShader = new Shader("esp", "esp_down");
            blurShader = new Shader("hand", "fx_blur");
            glowShader = new Shader("esp", "esp_glow");
            handMaskShader = new Shader("esp", "esp_hmask");
            samplerLinear = GL33.glGenSamplers();
            GL33.glSamplerParameteri(samplerLinear, 10241, 9729);
            GL33.glSamplerParameteri(samplerLinear, 10240, 9729);
            GL33.glSamplerParameteri(samplerLinear, 10242, 33071);
            GL33.glSamplerParameteri(samplerLinear, 10243, 33071);
            initDone = true;
        } catch (Exception exception) {
            initFailed = true;
        }

        return initDone;
    }

    private static void target(ShaderEspRenderer.Target target) {
        GL30.glBindFramebuffer(36160, target.fbo);
        GL11.glDrawBuffer(36064);
        GlStateManager._viewport(0, 0, target.w, target.h);
    }

    private static void bind(int i, int j) {
        GlStateManager._activeTexture(33984 + i);
        GlStateManager._bindTexture(j);
        GL33.glBindSampler(i, samplerLinear);
        GlStateManager._activeTexture(33984);
    }

    private static boolean ensure(ShaderEspRenderer.Target target, int i, int j, boolean bl) {
        i = Math.max(1, i);
        j = Math.max(1, j);
        if (target.fbo != 0 && target.w == i && target.h == j) {
            return true;
        }

        if (target.tex == 0) {
            target.tex = GL11.glGenTextures();
        }

        GlStateManager._activeTexture(33984);
        int k = GL11.glGetInteger(32873);
        GlStateManager._bindTexture(target.tex);
        GL11.glTexParameteri(3553, 10241, 9729);
        GL11.glTexParameteri(3553, 10240, 9729);
        GL11.glTexParameteri(3553, 10242, 33071);
        GL11.glTexParameteri(3553, 10243, 33071);
        GL11.glTexParameteri(3553, 33085, 0);
        int l = GL11.glGetInteger(35055);
        GL15.glBindBuffer(35052, 0);
        if (bl) {
            GL11.glTexImage2D(3553, 0, 34842, i, j, 0, 6408, 5126, (FloatBuffer) null);
        } else {
            GL11.glTexImage2D(3553, 0, 32856, i, j, 0, 6408, 5121, (ByteBuffer) null);
        }

        GL15.glBindBuffer(35052, l);
        GlStateManager._bindTexture(k);
        if (target.fbo == 0) {
            target.fbo = GL30.glGenFramebuffers();
        }

        int m = GL11.glGetInteger(36006);
        GL30.glBindFramebuffer(36160, target.fbo);
        GL30.glFramebufferTexture2D(36160, 36064, 3553, target.tex, 0);
        boolean bl1 = GL30.glCheckFramebufferStatus(36160) == 36053;
        GL30.glBindFramebuffer(36160, m);
        target.w = bl1 ? i : 0;
        target.h = bl1 ? j : 0;
        if (!bl1) {}

        return bl1;
    }

    private static final class Target {
        int tex;
        int fbo;
        int w;
        int h;
    }
}
