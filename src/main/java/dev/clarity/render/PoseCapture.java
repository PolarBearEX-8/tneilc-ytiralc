package dev.clarity.render;

import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import dev.clarity.modules.visual.Emotes;
import dev.clarity.modules.visual.PlayerModel;
import dev.clarity.modules.visual.cosmetics.Attach;
import dev.clarity.render.gothic.GothicCosmetics;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class PoseCapture {
    public static final int BOX = 15;
    private static final float[][] CUBES =
            new float[][] {
                {0.0F, -4.0F, 0.0F, 4.0F, 4.0F, 4.0F},
                {0.0F, 6.0F, 0.0F, 4.0F, 6.0F, 2.0F},
                {-1.0F, 4.0F, 0.0F, 2.0F, 6.0F, 2.0F},
                {1.0F, 4.0F, 0.0F, 2.0F, 6.0F, 2.0F},
                {0.0F, 6.0F, 0.0F, 2.0F, 6.0F, 2.0F},
                {0.0F, 6.0F, 0.0F, 2.0F, 6.0F, 2.0F}
            };
    private static final Map<Object, Entity> stateToEntity = new WeakHashMap<>();
    private static final Map<Entity, PoseCapture.Cap> caps = new WeakHashMap<>();
    private static int frame = 0;
    private static final Matrix4f M = new Matrix4f();
    private static final Matrix4f T = new Matrix4f();
    private static final float[][] SLIM =
            new float[][] {
                {0.0F, -4.0F, 0.0F, 4.0F, 4.0F, 4.0F},
                {0.0F, 6.0F, 0.0F, 4.0F, 6.0F, 2.0F},
                {-0.5F, 4.0F, 0.0F, 1.5F, 6.0F, 2.0F},
                {0.5F, 4.0F, 0.0F, 1.5F, 6.0F, 2.0F},
                {0.0F, 6.0F, 0.0F, 2.0F, 6.0F, 2.0F},
                {0.0F, 6.0F, 0.0F, 2.0F, 6.0F, 2.0F}
            };
    private static final float[][] THIN =
            new float[][] {
                {0.0F, -4.0F, 0.0F, 4.0F, 4.0F, 4.0F},
                {0.0F, 6.0F, 0.0F, 4.0F, 6.0F, 2.0F},
                {0.0F, 4.0F, 0.0F, 1.0F, 6.0F, 1.0F},
                {0.0F, 4.0F, 0.0F, 1.0F, 6.0F, 1.0F},
                {0.0F, 6.0F, 0.0F, 1.0F, 6.0F, 1.0F},
                {0.0F, 6.0F, 0.0F, 1.0F, 6.0F, 1.0F}
            };
    private static final Map<Class<?>, Optional<Field>> SKIN_FIELD = new ConcurrentHashMap<>();
    private static final float[] EMOTE = new float[12];

    private PoseCapture() {}

    private static float[][] cubesFor(Object object, HumanoidModel humanoidModel) {
        String string = humanoidModel.getClass().getSimpleName();
        if (!string.contains("Skeleton") && !string.contains("Stray") && !string.contains("Bogged")) {
            return isSlim(object) ? SLIM : CUBES;
        } else {
            return THIN;
        }
    }

    static boolean isSlim(Object object) {
        if (object == null) {
            return false;
        }

        try {
            Field field =
                    SKIN_FIELD
                            .computeIfAbsent(
                                    object.getClass(),
                                    class_ -> {
                                        for (Class class_x = class_;
                                                class_x != null && class_x != Object.class;
                                                class_x = class_x.getSuperclass()) {
                                            for (Field field1 : class_x.getDeclaredFields()) {
                                                if (field1.getName().equals("skin")
                                                        || field1.getName().equals("skinTextures")) {
                                                    field1.setAccessible(true);
                                                    return Optional.of(field1);
                                                }
                                            }
                                        }

                                        return Optional.empty();
                                    })
                            .orElse(null);
            if (field == null) {
                return false;
            }

            Object object1 = field.get(object);
            if (object1 == null) {
                return false;
            }

            for (String string : new String[] {"model", "modelType"}) {
                try {
                    Method method = object1.getClass().getMethod(string);
                    Object object2 = method.invoke(object1);
                    if (object2 != null) {
                        return String.valueOf(object2).toLowerCase(Locale.ROOT).contains("slim");
                    }
                } catch (NoSuchMethodException noSuchMethodException) {
                }
            }
        } catch (Throwable throwable) {
        }

        return false;
    }

    public static void newFrame() {
        frame++;
    }

    public static int frameId() {
        return frame;
    }

    private static boolean self(Entity entity) {
        return entity != null && entity == Minecraft.getInstance().player && PlayerModel.isActive();
    }

    public static float headScale(Entity entity) {
        return self(entity) ? PlayerModel.headScale() : 1.0F;
    }

    public static void link(Entity entity, Object object) {
        synchronized (stateToEntity) {
            stateToEntity.put(object, entity);
        }
    }

    public static void capture(Object object, PoseStack poseStack, HumanoidModel humanoidModel) {
        Entity entity;
        synchronized (stateToEntity) {
            entity = (Entity) stateToEntity.get(object);
        }

        if (entity != null && humanoidModel != null) {
            if (object instanceof HumanoidRenderState humanoidRenderState) {
                try {
                    setup(humanoidModel, humanoidRenderState);
                } catch (Throwable throwable) {
                }
            }

            PoseCapture.Cap cap = caps.computeIfAbsent(entity, entity1 -> new PoseCapture.Cap());
            Vec3 vec3 = ClarityRenderUtils.getCameraPos();
            M.set(poseStack.last().pose());
            GothicCosmetics.capture(entity, M, humanoidModel, vec3);
            frameOf(humanoidModel.head, 0.0F, -4.0F, 0.0F, vec3, cap.head);
            frameOf(humanoidModel.body, 0.0F, 0.5F, 2.4F, vec3, cap.back);
            frameOf(humanoidModel.rightArm, -1.0F, 10.0F, 0.0F, vec3, cap.handR);
            frameOf(humanoidModel.leftArm, 1.0F, 10.0F, 0.0F, vec3, cap.handL);
            ModelPart[] modelParts =
                    new ModelPart[] {
                        humanoidModel.head,
                        humanoidModel.body,
                        humanoidModel.rightArm,
                        humanoidModel.leftArm,
                        humanoidModel.rightLeg,
                        humanoidModel.leftLeg
                    };
            float[][] f = cubesFor(object, humanoidModel);

            for (int i = 0; i < 6; i++) {
                boxOf(modelParts[i], f[i], vec3, cap.boxes, i * 15);
            }

            cap.frame = frame;
        }
    }

    public static void setup(HumanoidModel humanoidModel, HumanoidRenderState humanoidRenderState) {
        humanoidModel.setupAnim(humanoidRenderState);
    }

    private static void frameOf(
            ModelPart modelPart, float f, float g, float h, Vec3 vec3, float[] i) {
        T.set(M).translate(modelPart.x / 16.0F, modelPart.y / 16.0F, modelPart.z / 16.0F);
        if (modelPart.zRot != 0.0F) {
            T.rotateZ(modelPart.zRot);
        }

        if (modelPart.yRot != 0.0F) {
            T.rotateY(modelPart.yRot);
        }

        if (modelPart.xRot != 0.0F) {
            T.rotateX(modelPart.xRot);
        }

        float j = f / 16.0F;
        float k = g / 16.0F;
        float l = h / 16.0F;
        i[0] = (float) (T.m00() * j + T.m10() * k + T.m20() * l + T.m30() + vec3.x);
        i[1] = (float) (T.m01() * j + T.m11() * k + T.m21() * l + T.m31() + vec3.y);
        i[2] = (float) (T.m02() * j + T.m12() * k + T.m22() * l + T.m32() + vec3.z);
        dir(-T.m00(), -T.m01(), -T.m02(), i, 3);
        dir(-T.m10(), -T.m11(), -T.m12(), i, 6);
        dir(-T.m20(), -T.m21(), -T.m22(), i, 9);
    }

    private static void boxOf(ModelPart modelPart, float[] f, Vec3 vec3, float[] g, int i) {
        T.set(M).translate(modelPart.x / 16.0F, modelPart.y / 16.0F, modelPart.z / 16.0F);
        if (modelPart.zRot != 0.0F) {
            T.rotateZ(modelPart.zRot);
        }

        if (modelPart.yRot != 0.0F) {
            T.rotateY(modelPart.yRot);
        }

        if (modelPart.xRot != 0.0F) {
            T.rotateX(modelPart.xRot);
        }

        float h = f[0] / 16.0F;
        float j = f[1] / 16.0F;
        float k = f[2] / 16.0F;
        g[i] = (float) (T.m00() * h + T.m10() * j + T.m20() * k + T.m30() + vec3.x);
        g[i + 1] = (float) (T.m01() * h + T.m11() * j + T.m21() * k + T.m31() + vec3.y);
        g[i + 2] = (float) (T.m02() * h + T.m12() * j + T.m22() * k + T.m32() + vec3.z);
        float[][] l =
                new float[][] {
                    {T.m00(), T.m01(), T.m02()},
                    {T.m10(), T.m11(), T.m12()},
                    {T.m20(), T.m21(), T.m22()}
                };

        for (int m = 0; m < 3; m++) {
            float n = (float) Math.sqrt(l[m][0] * l[m][0] + l[m][1] * l[m][1] + l[m][2] * l[m][2]);
            if (n < 1.0E-6F) {
                n = 1.0F;
            }

            g[i + 3 + m * 3] = l[m][0] / n;
            g[i + 4 + m * 3] = l[m][1] / n;
            g[i + 5 + m * 3] = l[m][2] / n;
            g[i + 12 + m] = f[3 + m] / 16.0F * n;
        }
    }

    public static boolean body(Entity entity, float[] f) {
        if (Emotes.overrides(entity)) {
            return Emotes.poseBoxes(f);
        } else {
            PoseCapture.Cap cap = entity == null ? null : (PoseCapture.Cap) caps.get(entity);
            if (cap != null && cap.frame >= frame - 1) {
                System.arraycopy(cap.boxes, 0, f, 0, 90);
                return true;
            } else {
                return false;
            }
        }
    }

    private static void dir(float f, float g, float h, float[] i, int j) {
        float k = (float) Math.sqrt(f * f + g * g + h * h);
        if (k < 1.0E-6F) {
            k = 1.0F;
        }

        i[j] = f / k;
        i[j + 1] = g / k;
        i[j + 2] = h / k;
    }

    public static Attach.Frame frame(Entity entity, Attach attach, Attach.Subject subject) {
        if (entity != null
                && (attach == Attach.HEAD || attach == Attach.BACK)
                && Emotes.overrides(entity)
                && Emotes.poseFrame(attach == Attach.HEAD ? 0 : 1, EMOTE)) {
            float[] h = EMOTE;
            return new Attach.Frame(
                    h[0], h[1], h[2], h[3], h[4], h[5], h[6], h[7], h[8], h[9], h[10], h[11]);
        }

        if ((attach == Attach.HEAD || attach == Attach.BACK)
                && self(entity)
                && PlayerModel.poseFrame(attach == Attach.HEAD ? 0 : 1, EMOTE)) {
            float[] g = EMOTE;
            return new Attach.Frame(
                    g[0], g[1], g[2], g[3], g[4], g[5], g[6], g[7], g[8], g[9], g[10], g[11]);
        }

        if (entity != null && (attach == Attach.HEAD || attach == Attach.BACK)) {
            PoseCapture.Cap cap = (PoseCapture.Cap) caps.get(entity);
            if (cap != null && cap.frame == frame) {
                float[] f = attach == Attach.HEAD ? cap.head : cap.back;
                return new Attach.Frame(
                        f[0], f[1], f[2], f[3], f[4], f[5], f[6], f[7], f[8], f[9], f[10], f[11]);
            }
        }

        return attach.frame(subject);
    }

    public static Entity entityOf(Object object) {
        synchronized (stateToEntity) {
            return (Entity) stateToEntity.get(object);
        }
    }

    public static boolean hand(Entity entity, boolean bl, double[] d) {
        if (Emotes.overrides(entity) && Emotes.poseFrame(bl ? 2 : 3, EMOTE)) {
            for (int k = 0; k < 12; k++) {
                d[k] = EMOTE[k];
            }

            return true;
        } else if (self(entity) && PlayerModel.poseFrame(bl ? 2 : 3, EMOTE)) {
            for (int j = 0; j < 12; j++) {
                d[j] = EMOTE[j];
            }

            return true;
        } else {
            PoseCapture.Cap cap = entity == null ? null : (PoseCapture.Cap) caps.get(entity);
            if (cap != null && cap.frame >= frame - 1) {
                float[] f = bl ? cap.handR : cap.handL;

                for (int i = 0; i < 12; i++) {
                    d[i] = f[i];
                }

                return true;
            } else {
                return false;
            }
        }
    }

    public static boolean captured(Entity entity) {
        if (Emotes.overrides(entity)) {
            return true;
        }

        PoseCapture.Cap cap = entity == null ? null : (PoseCapture.Cap) caps.get(entity);
        return cap != null && cap.frame == frame;
    }

    private static final class Cap {
        final float[] head = new float[12];
        final float[] back = new float[12];
        final float[] handR = new float[12];
        final float[] handL = new float[12];
        final float[] boxes = new float[90];
        int frame = -1;
    }
}
