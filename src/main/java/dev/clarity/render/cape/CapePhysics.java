package dev.clarity.render.cape;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import dev.clarity.modules.ModuleRegistry;
import dev.clarity.modules.utility.Overtick;
import dev.clarity.modules.visual.Capes;
import dev.clarity.modules.visual.Chams;
import dev.clarity.modules.visual.Emotes;
import dev.clarity.modules.visual.PlayerModel;
import dev.clarity.render.chams.ChamsFx;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class CapePhysics {
    private static final Map<AvatarRenderState, Integer> IDS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Integer, CapeCloth> CLOTHS = new HashMap<>();
    private static final Map<Integer, Long> LAST_SEEN = new HashMap<>();
    private static final Map<Integer, Long> LAST_STEP = new HashMap<>();
    private static final long START = System.nanoTime();
    private static final int C = 6;
    private static final int R = 9;
    private static final double[] anchor = new double[18];
    private static final double[] down = new double[3];
    private static final double[] back = new double[3];
    private static final Vector3f v = new Vector3f();
    private static final Matrix4f BODY_M = new Matrix4f();
    private static long lastPrune = 0L;
    private static Method capeTypeFn;
    private static boolean capeTypeLooked;
    private static Method submitGeometry;
    private static Class rendererType;

    private CapePhysics() {}

    public static void track(Avatar avatar, AvatarRenderState avatarRenderState) {
        if (Capes.motionPhysics()) {
            IDS.put(avatarRenderState, avatar.getId());
        }
    }

    public static boolean submit(
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int i,
            AvatarRenderState avatarRenderState) {
        return submit(poseStack, submitNodeCollector, i, avatarRenderState, null);
    }

    public static boolean submit(
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int i,
            AvatarRenderState avatarRenderState,
            ModelPart modelPart) {
        try {
            if (!Capes.motionPhysics()) {
                return false;
            }

            Integer integer = (Integer) IDS.get(avatarRenderState);
            if (integer == null) {
                return false;
            }

            Minecraft minecraft = Minecraft.getInstance();
            if (Capes.physicsForEveryone()
                    || minecraft.player != null && integer == minecraft.player.getId()) {
                if (avatarRenderState.isInvisible
                        && !ghost(avatarRenderState)
                        && !Emotes.isBodyState(avatarRenderState)
                        && !PlayerModel.isModelState(avatarRenderState)) {
                    return false;
                }

                if (avatarRenderState.showCape
                        && avatarRenderState.skin != null
                        && avatarRenderState.skin.cape() != null) {
                    ItemStack itemStack = avatarRenderState.chestEquipment;
                    if (itemStack != null && itemStack.is(Items.ELYTRA)) {
                        return false;
                    }

                    boolean bl = itemStack != null && !itemStack.isEmpty();
                    Identifier identifier = avatarRenderState.skin.cape().texturePath();
                    if (identifier == null) {
                        return false;
                    }

                    anchors(poseStack.last().pose(), avatarRenderState.isCrouching, bl, modelPart);
                    double d = (anchor[0] + anchor[15]) * 0.5 - avatarRenderState.x;
                    double e = (anchor[1] + anchor[16]) * 0.5 - avatarRenderState.y;
                    double f = (anchor[2] + anchor[17]) * 0.5 - avatarRenderState.z;
                    if (!(d * d + f * f > 4.0) && !(e < -1.0) && !(e > 4.0)) {
                        CapeCloth capeCloth =
                                CLOTHS.computeIfAbsent(integer, integer1 -> new CapeCloth());
                        long l = System.nanoTime();
                        Long long1 = LAST_SEEN.put(integer, l);
                        if (long1 == null || l - long1 > 1000000000L) {
                            capeCloth.reset();
                        }

                        Long long2 = LAST_STEP.put(integer, l);
                        double g = long2 == null ? 0.0 : (l - long2) / 1.0E9;
                        prune(l);
                        double h =
                                Emotes.isBodyState(avatarRenderState)
                                        ? Emotes.capeGround(avatarRenderState.y)
                                        : groundY(poseStack.last().pose());
                        capeCloth.step(
                                anchor,
                                down,
                                back,
                                h,
                                g,
                                Capes.physicsParams(),
                                (l - START) / 1.0E9,
                                integer.intValue() * 0.6180339887 % 1.0 * 6.28);
                        if (!capeCloth.ready()) {
                            return false;
                        }

                        CapePhysics.CapeMesh capeMesh = CapePhysics.CapeMesh.of(capeCloth, back);
                        RenderType renderType = capeType(identifier);
                        PoseStack poseStack1 = new PoseStack();
                        Chams.Ctx ctx = Chams.current();
                        if (ctx != null) {
                            if (ctx.hidden) {
                                RenderType renderType1 =
                                        ChamsFx.convert(
                                                renderType, ChamsFx.Pass.HIDDEN, ctx.tuning);
                                if (renderType1 != renderType) {
                                    geometry(
                                            submitNodeCollector.order(-1),
                                            poseStack1,
                                            renderType1,
                                            capeMesh,
                                            ctx.hiddenPacked,
                                            ChamsFx.packLight(i, ctx.color2));
                                }
                            }

                            if (ctx.outline) {
                                RenderType renderType2 =
                                        ChamsFx.convert(
                                                renderType, ChamsFx.Pass.OUTLINE, ctx.tuning);
                                if (renderType2 != renderType) {
                                    geometry(
                                            submitNodeCollector,
                                            poseStack1,
                                            renderType2,
                                            capeMesh,
                                            ctx.outlinePacked,
                                            ChamsFx.packLight(i, ctx.color2));
                                }
                            }
                        }

                        geometry(
                                submitNodeCollector,
                                poseStack1,
                                renderType,
                                capeMesh,
                                OverlayTexture.NO_OVERLAY,
                                i);
                        return true;
                    } else {
                        return false;
                    }
                } else {
                    return false;
                }
            } else {
                return false;
            }
        } catch (Throwable throwable) {
            return false;
        }
    }

    private static void anchors(Matrix4f matrix4f, boolean bl, boolean bl1, ModelPart modelPart) {
        if (modelPart != null) {
            BODY_M.set(matrix4f)
                    .translate(modelPart.x / 16.0F, modelPart.y / 16.0F, modelPart.z / 16.0F);
            if (modelPart.zRot != 0.0F) {
                BODY_M.rotateZ(modelPart.zRot);
            }

            if (modelPart.yRot != 0.0F) {
                BODY_M.rotateY(modelPart.yRot);
            }

            if (modelPart.xRot != 0.0F) {
                BODY_M.rotateX(modelPart.xRot);
            }

            matrix4f = BODY_M;
            bl = false;
        }

        double d = bl ? Math.cos(0.5) : 1.0;
        double e = bl ? Math.sin(0.5) : 0.0;
        double f = (bl ? 3.2 : 0.0) + (bl1 ? -0.85 : 0.0);
        double g = 2.5 + (bl1 ? 1.1 : 0.0);
        Vec3 vec3 = ClarityRenderUtils.getCameraPos();

        for (int i = 0; i < 6; i++) {
            double h = 5.0 - 10.0 * i / 5.0;
            double j = 0.0;
            double k = g;
            double l = j * d - k * e;
            double m = j * e + k * d;
            v.set((float) (h / 16.0), (float) ((l + f) / 16.0), (float) (m / 16.0));
            matrix4f.transformPosition(v);
            anchor[i * 3] = v.x + vec3.x;
            anchor[i * 3 + 1] = v.y + vec3.y;
            anchor[i * 3 + 2] = v.z + vec3.z;
        }

        v.set(0.0F, (float) d, (float) e);
        matrix4f.transformDirection(v);
        v.normalize();
        down[0] = v.x;
        down[1] = v.y;
        down[2] = v.z;
        v.set(0.0F, (float) (-e), (float) d);
        matrix4f.transformDirection(v);
        v.normalize();
        back[0] = v.x;
        back[1] = v.y;
        back[2] = v.z;
    }

    private static double groundY(Matrix4f matrix4f) {
        v.set(0.0F, 1.5F, 0.0F);
        matrix4f.transformPosition(v);
        return v.y + ClarityRenderUtils.getCameraPos().y;
    }

    private static boolean ghost(AvatarRenderState avatarRenderState) {
        try {
            return ModuleRegistry.get("Overtick") instanceof Overtick overtick
                    && overtick.isGhostState(avatarRenderState);
        } catch (Throwable throwable) {
            return false;
        }
    }

    private static void prune(long l) {
        if (l - lastPrune >= 2000000000L) {
            lastPrune = l;
            LAST_SEEN
                    .entrySet()
                    .removeIf(
                            entry -> {
                                boolean bl = l - (Long) entry.getValue() > 5000000000L;
                                if (bl) {
                                    CLOTHS.remove(entry.getKey());
                                    LAST_STEP.remove(entry.getKey());
                                }

                                return bl;
                            });
        }
    }

    private static RenderType capeType(Identifier identifier) {
        if (!capeTypeLooked) {
            capeTypeLooked = true;

            for (String string : new String[] {"entityCutoutNoCull", "entityCutout", "entitySolid"}) {
                try {
                    Method method = RenderTypes.class.getMethod(string, Identifier.class);
                    if (RenderType.class.isAssignableFrom(method.getReturnType())) {
                        capeTypeFn = method;
                        break;
                    }
                } catch (Throwable throwable1) {
                }
            }
        }

        if (capeTypeFn != null) {
            try {
                return (RenderType) capeTypeFn.invoke(null, identifier);
            } catch (Throwable throwable) {
                capeTypeFn = null;
            }
        }

        return RenderTypes.entityTranslucent(identifier);
    }

    private static void geometry(
            Object object,
            PoseStack poseStack,
            RenderType renderType,
            CapePhysics.CapeMesh capeMesh,
            int i,
            int j)
            throws Exception {
        if (submitGeometry == null) {
            for (Method method : SubmitNodeCollector.class.getMethods()) {
                if (method.getName().equals("submitCustomGeometry") && method.getParameterCount() == 3) {
                    submitGeometry = method;
                    break;
                }
            }

            if (submitGeometry == null) {
                throw new IllegalStateException("no submitCustomGeometry");
            }

            rendererType = submitGeometry.getParameterTypes()[2];
        }

        Object object1 =
                Proxy.newProxyInstance(
                        rendererType.getClassLoader(),
                        new Class[] {rendererType},
                        (object2, method2, objects) -> {
                            if (objects != null
                                    && objects.length == 2
                                    && objects[0] instanceof Pose pose
                                    && objects[1] instanceof VertexConsumer vertexConsumer) {
                                capeMesh.emit(pose, vertexConsumer, i, j);
                                return null;
                            }

                            return switch (method2.getName()) {
                                case "hashCode" ->
                                        System.identityHashCode(object2);
                                case "equals" ->
                                        object2 == objects[0];
                                case "toString" ->
                                        "clarity:cape_cloth";
                                default -> null;
                            };
                        });
        Method method1 = submitGeometry;
        if (!submitGeometry.getDeclaringClass().isInstance(object)) {
            method1 = null;

            for (Class class_x = object.getClass();
                    class_x != null && method1 == null;
                    class_x = class_x.getSuperclass()) {
                for (Class<?> interfaceType : class_x.getInterfaces()) {
                    try {
                        method1 =
                                interfaceType.getMethod(
                                        submitGeometry.getName(),
                                        submitGeometry.getParameterTypes());
                        break;
                    } catch (NoSuchMethodException noSuchMethodException) {
                    }
                }
            }

            if (method1 == null) {
                return;
            }
        }

        method1.invoke(object, poseStack, renderType, object1);
    }

    static final class CapeMesh {
        final float[] x = new float[54];
        final float[] y = new float[54];
        final float[] z = new float[54];
        final float[] nx = new float[54];
        final float[] ny = new float[54];
        final float[] nz = new float[54];
        private static final float HALF = 0.03125F;
        private final float[] qx = new float[4];
        private final float[] qy = new float[4];
        private final float[] qz = new float[4];
        private final float[] qu = new float[4];
        private final float[] qv = new float[4];
        private final float[] qnx = new float[4];
        private final float[] qny = new float[4];
        private final float[] qnz = new float[4];

        static CapePhysics.CapeMesh of(CapeCloth capeCloth, double[] d) {
            CapePhysics.CapeMesh capeMesh = new CapePhysics.CapeMesh();
            Vec3 vec3 = ClarityRenderUtils.getCameraPos();

            for (int i = 0; i < 54; i++) {
                capeMesh.x[i] = (float) (capeCloth.x[i] - vec3.x);
                capeMesh.y[i] = (float) (capeCloth.y[i] - vec3.y);
                capeMesh.z[i] = (float) (capeCloth.z[i] - vec3.z);
            }

            for (int w = 0; w < 9; w++) {
                for (int j = 0; j < 6; j++) {
                    int k = CapeCloth.idx(w, j);
                    int l = CapeCloth.idx(w, Math.max(j - 1, 0));
                    int m = CapeCloth.idx(w, Math.min(j + 1, 5));
                    int n = CapeCloth.idx(Math.max(w - 1, 0), j);
                    int o = CapeCloth.idx(Math.min(w + 1, 8), j);
                    float f = capeMesh.x[m] - capeMesh.x[l];
                    float g = capeMesh.y[m] - capeMesh.y[l];
                    float h = capeMesh.z[m] - capeMesh.z[l];
                    float p = capeMesh.x[o] - capeMesh.x[n];
                    float q = capeMesh.y[o] - capeMesh.y[n];
                    float r = capeMesh.z[o] - capeMesh.z[n];
                    float s = g * r - h * q;
                    float t = h * p - f * r;
                    float u = f * q - g * p;
                    float v = (float) Math.sqrt(s * s + t * t + u * u);
                    if (v < 1.0E-7F) {
                        s = (float) d[0];
                        t = (float) d[1];
                        u = (float) d[2];
                        v = 1.0F;
                    }

                    s /= v;
                    t /= v;
                    u /= v;
                    if (s * d[0] + t * d[1] + u * d[2] < 0.0) {
                        s = -s;
                        t = -t;
                        u = -u;
                    }

                    capeMesh.nx[k] = s;
                    capeMesh.ny[k] = t;
                    capeMesh.nz[k] = u;
                }
            }

            return capeMesh;
        }

        private static float uOut(int i) {
            return (1.0F + 10.0F * i / 5.0F) / 64.0F;
        }

        private static float uIn(int i) {
            return (22.0F - 10.0F * i / 5.0F) / 64.0F;
        }

        private static float vRow(int i) {
            return (1.0F + 16.0F * i / 8.0F) / 32.0F;
        }

        void emit(Pose pose, VertexConsumer vertexConsumer, int i, int j) {
            for (int k = 0; k < 8; k++) {
                for (int l = 0; l < 5; l++) {
                    int m = CapeCloth.idx(k, l);
                    int n = CapeCloth.idx(k + 1, l);
                    int o = CapeCloth.idx(k + 1, l + 1);
                    int p = CapeCloth.idx(k, l + 1);
                    float f = this.nx[m] + this.nx[n] + this.nx[o] + this.nx[p];
                    float g = this.ny[m] + this.ny[n] + this.ny[o] + this.ny[p];
                    float h = this.nz[m] + this.nz[n] + this.nz[o] + this.nz[p];
                    this.put(0, m, 1, uOut(l), vRow(k), this.nx[m], this.ny[m], this.nz[m]);
                    this.put(1, n, 1, uOut(l), vRow(k + 1), this.nx[n], this.ny[n], this.nz[n]);
                    this.put(2, o, 1, uOut(l + 1), vRow(k + 1), this.nx[o], this.ny[o], this.nz[o]);
                    this.put(3, p, 1, uOut(l + 1), vRow(k), this.nx[p], this.ny[p], this.nz[p]);
                    this.quad(vertexConsumer, pose, f, g, h, i, j);
                    this.put(0, m, -1, uIn(l), vRow(k), -this.nx[m], -this.ny[m], -this.nz[m]);
                    this.put(1, n, -1, uIn(l), vRow(k + 1), -this.nx[n], -this.ny[n], -this.nz[n]);
                    this.put(
                            2,
                            o,
                            -1,
                            uIn(l + 1),
                            vRow(k + 1),
                            -this.nx[o],
                            -this.ny[o],
                            -this.nz[o]);
                    this.put(3, p, -1, uIn(l + 1), vRow(k), -this.nx[p], -this.ny[p], -this.nz[p]);
                    this.quad(vertexConsumer, pose, -f, -g, -h, i, j);
                }
            }

            for (int q = 0; q < 8; q++) {
                this.edge(
                        vertexConsumer,
                        pose,
                        CapeCloth.idx(q, 0),
                        CapeCloth.idx(q + 1, 0),
                        0.0F,
                        0.015625F,
                        vRow(q),
                        vRow(q + 1),
                        CapeCloth.idx(q, 1),
                        i,
                        j);
                this.edge(
                        vertexConsumer,
                        pose,
                        CapeCloth.idx(q + 1, 5),
                        CapeCloth.idx(q, 5),
                        0.171875F,
                        0.1875F,
                        vRow(q + 1),
                        vRow(q),
                        CapeCloth.idx(q, 4),
                        i,
                        j);
            }

            for (int r = 0; r < 5; r++) {
                float s = (11.0F + 10.0F * r / 5.0F) / 64.0F;
                float t = (11.0F + 10.0F * (r + 1) / 5.0F) / 64.0F;
                this.edge(
                        vertexConsumer,
                        pose,
                        CapeCloth.idx(8, r),
                        CapeCloth.idx(8, r + 1),
                        s,
                        t,
                        0.0F,
                        0.03125F,
                        CapeCloth.idx(7, r),
                        i,
                        j);
                float u = uOut(r);
                float v = uOut(r + 1);
                this.edge(
                        vertexConsumer,
                        pose,
                        CapeCloth.idx(0, r + 1),
                        CapeCloth.idx(0, r),
                        v,
                        u,
                        0.0F,
                        0.03125F,
                        CapeCloth.idx(1, r),
                        i,
                        j);
            }
        }

        private void put(int i, int j, int k, float f, float g, float h, float l, float m) {
            float n = k * 0.03125F;
            this.qx[i] = this.x[j] + this.nx[j] * n;
            this.qy[i] = this.y[j] + this.ny[j] * n;
            this.qz[i] = this.z[j] + this.nz[j] * n;
            this.qu[i] = f;
            this.qv[i] = g;
            this.qnx[i] = h;
            this.qny[i] = l;
            this.qnz[i] = m;
        }

        private void quad(
                VertexConsumer vertexConsumer, Pose pose, float f, float g, float h, int i, int j) {
            float k = this.qx[1] - this.qx[0];
            float l = this.qy[1] - this.qy[0];
            float m = this.qz[1] - this.qz[0];
            float n = this.qx[3] - this.qx[0];
            float o = this.qy[3] - this.qy[0];
            float p = this.qz[3] - this.qz[0];
            float q = l * p - m * o;
            float r = m * n - k * p;
            float s = k * o - l * n;
            boolean bl = q * f + r * g + s * h >= 0.0F;

            for (int t = 0; t < 4; t++) {
                int u = bl ? t : 3 - t;
                vertexConsumer
                        .addVertex(pose, this.qx[u], this.qy[u], this.qz[u])
                        .setColor(-1)
                        .setUv(this.qu[u], this.qv[u])
                        .setOverlay(i)
                        .setLight(j)
                        .setNormal(pose, this.qnx[u], this.qny[u], this.qnz[u]);
            }
        }

        private void edge(
                VertexConsumer vertexConsumer,
                Pose pose,
                int i,
                int j,
                float f,
                float g,
                float h,
                float k,
                int l,
                int m,
                int n) {
            float o = this.x[j] - this.x[i];
            float p = this.y[j] - this.y[i];
            float q = this.z[j] - this.z[i];
            float r = p * this.nz[i] - q * this.ny[i];
            float s = q * this.nx[i] - o * this.nz[i];
            float t = o * this.ny[i] - p * this.nx[i];
            float u = (float) Math.sqrt(r * r + s * s + t * t);
            if (u > 1.0E-7F) {
                r /= u;
                s /= u;
                t /= u;
            }

            if (r * (this.x[i] - this.x[l])
                            + s * (this.y[i] - this.y[l])
                            + t * (this.z[i] - this.z[l])
                    < 0.0F) {
                r = -r;
                s = -s;
                t = -t;
            }

            this.put(0, i, 1, f, h, r, s, t);
            this.put(1, i, -1, g, h, r, s, t);
            this.put(2, j, -1, g, k, r, s, t);
            this.put(3, j, 1, f, k, r, s, t);
            this.quad(vertexConsumer, pose, r, s, t, m, n);
        }
    }
}
