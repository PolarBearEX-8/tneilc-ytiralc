package dev.clarity.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import dev.clarity.Clarity;
import dev.clarity.compat.DynamicTexture;
import dev.clarity.compat.MultiBufferSource;
import dev.clarity.compat.Textures;
import dev.clarity.emote.EmoteRig;
import dev.clarity.modules.visual.PlayerModel;
import dev.clarity.modules.visual.outfit.Outfit;
import dev.clarity.render.esp.ShaderEspRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.item.ItemStack;

public final class OutfitRenderer {
    private static final Map<Outfit, Identifier> TEXTURES = new HashMap<>();
    private static int texId = 0;
    private static final boolean[] covered = new boolean[4];
    private static EmoteRig rig;
    private static double eox;
    private static double eoy;
    private static double eoz;
    private static float ec;
    private static float es;
    private static final float[] P = new float[3];
    private static final float[] N = new float[3];
    private static final float[] fo = new float[3];
    private static final float[] fu = new float[3];
    private static final float[] fv = new float[3];
    private static Method cutout;
    private static boolean looked;

    private OutfitRenderer() {}

    public static void submit(
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int i,
            AvatarRenderState avatarRenderState,
            HumanoidModel humanoidModel) {
        int j = PlayerModel.fullbright() ? 15728880 : i;

        try {
            Outfit outfit = PlayerModel.outfit();
            if (outfit == null
                    || humanoidModel == null
                    || avatarRenderState == null
                    || avatarRenderState.isInvisible) {
                return;
            }

            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player == null
                    || PoseCapture.entityOf(avatarRenderState) != minecraft.player) {
                return;
            }

            Identifier identifier = texture(outfit);
            if (identifier == null) {
                return;
            }

            boolean bl =
                    avatarRenderState.skin != null
                            && avatarRenderState.skin.model() == PlayerModelType.SLIM;
            boolean bl1 = PlayerModel.outfitOverArmour();
            covered[0] = !bl1 && worn(avatarRenderState.headEquipment);
            covered[1] =
                    !bl1
                            && worn(avatarRenderState.chestEquipment)
                            && !avatarRenderState.chestEquipment.has(DataComponents.GLIDER);
            covered[2] = !bl1 && worn(avatarRenderState.legsEquipment);
            covered[3] = !bl1 && worn(avatarRenderState.feetEquipment);
            RenderType renderType = type(identifier);
            boolean[] bl2 = (boolean[]) covered.clone();
            ModelPart[] modelParts =
                    new ModelPart[] {
                        humanoidModel.head,
                        humanoidModel.body,
                        humanoidModel.rightArm,
                        humanoidModel.leftArm,
                        humanoidModel.rightLeg,
                        humanoidModel.leftLeg
                    };

            for (int k = 0; k < 6; k++) {
                ModelPart modelPart = modelParts[k];
                if (modelPart != null && modelPart.visible) {
                    int l = k;
                    poseStack.pushPose();
                    modelPart.translateAndRotate(poseStack);
                    submitNodeCollector.submitCustomGeometry(
                            poseStack,
                            renderType,
                            (pose, vertexConsumer) ->
                                    emit(outfit, l, pose, vertexConsumer, j, bl, bl2));
                    poseStack.popPose();
                }
            }
        } catch (Throwable throwable) {
        }
    }

    private static boolean worn(ItemStack itemStack) {
        return itemStack != null && !itemStack.isEmpty();
    }

    public static void drawEmote(
            Pose pose,
            Player player,
            boolean bl,
            int i,
            float[] f,
            EmoteRig emoteRig,
            double d,
            double e,
            double g,
            float h,
            boolean bl1) {
        int j = PlayerModel.fullbright() ? 15728880 : i;
        Outfit outfit = PlayerModel.outfit();
        if (outfit != null && player != null) {
            Identifier identifier = texture(outfit);
            if (identifier != null) {
                boolean bl2 = PlayerModel.outfitOverArmour();
                ItemStack itemStack = player.getItemBySlot(EquipmentSlot.CHEST);
                boolean[] bl3 = covered;
                bl3[0] = !bl2 && worn(player.getItemBySlot(EquipmentSlot.HEAD));
                bl3[1] = !bl2 && worn(itemStack) && !itemStack.has(DataComponents.GLIDER);
                bl3[2] = !bl2 && worn(player.getItemBySlot(EquipmentSlot.LEGS));
                bl3[3] = !bl2 && worn(player.getItemBySlot(EquipmentSlot.FEET));
                RenderType renderType = type(identifier);
                MultiBufferSource.BufferSource bufferSource = MultiBufferSource.shared();
                VertexConsumer vertexConsumer =
                        ShaderEspRenderer.emoteWrap(bufferSource.getBuffer(renderType), identifier);
                rig = emoteRig;
                eox = d;
                eoy = e;
                eoz = g;
                ec = (float) Math.cos(h);
                es = (float) Math.sin(h);

                try {
                    for (int k = bl1 ? 0 : 1; k < 6; k++) {
                        emoteRig.bind(f, k);
                        emit(outfit, k, pose, vertexConsumer, j, bl, bl3);
                    }
                } finally {
                    rig = null;
                }

                bufferSource.endBatch(renderType);
            }
        }
    }

    private static void emit(
            Outfit outfit,
            int i,
            Pose pose,
            VertexConsumer vertexConsumer,
            int j,
            boolean bl,
            boolean[] bl1) {
        float f = 1.0F / outfit.texW;
        float g = 1.0F / outfit.texH;

        for (Outfit.Box box : outfit.boxes) {
            if (box.part == i && (box.slot < 0 || !bl1[box.slot])) {
                for (int k = 0; k < 6; k++) {
                    box.frame(k, fo, fu, fv);
                    float[] h = Outfit.NORMALS[k];
                    float l = box.u(k) * f;
                    float m = box.v(k) * g;
                    float n = (box.u(k) + box.w(k)) * f;
                    float o = (box.v(k) + box.h(k)) * g;
                    float p = rig == null ? Float.NaN : -rig.joint();
                    float q = Float.NaN;
                    float r = Float.NaN;
                    if (p == p) {
                        if (Math.abs(fv[1]) > 1.0E-6F) {
                            q = (p - fo[1] - fu[1] * 0.5F) / fv[1];
                        } else if (Math.abs(fu[1]) > 1.0E-6F) {
                            r = (p - fo[1] - fv[1] * 0.5F) / fu[1];
                        }
                    }

                    if (q > 1.0E-4F && q < 0.9999F) {
                        float t = m + (o - m) * q;
                        face(vertexConsumer, pose, box, bl, 0.0F, 1.0F, 0.0F, q, l, n, m, t, h, j);
                        face(vertexConsumer, pose, box, bl, 0.0F, 1.0F, q, 1.0F, l, n, t, o, h, j);
                    } else if (r > 1.0E-4F && r < 0.9999F) {
                        float s = l + (n - l) * r;
                        face(vertexConsumer, pose, box, bl, 0.0F, r, 0.0F, 1.0F, l, s, m, o, h, j);
                        face(vertexConsumer, pose, box, bl, r, 1.0F, 0.0F, 1.0F, s, n, m, o, h, j);
                    } else {
                        face(
                                vertexConsumer,
                                pose,
                                box,
                                bl,
                                0.0F,
                                1.0F,
                                0.0F,
                                1.0F,
                                l,
                                n,
                                m,
                                o,
                                h,
                                j);
                    }
                }
            }
        }
    }

    private static void face(
            VertexConsumer vertexConsumer,
            Pose pose,
            Outfit.Box box,
            boolean bl,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float l,
            float m,
            float[] n,
            int o) {
        vertex(vertexConsumer, pose, box, bl, f, h, j, l, n, o);
        vertex(vertexConsumer, pose, box, bl, f, i, j, m, n, o);
        vertex(vertexConsumer, pose, box, bl, g, i, k, m, n, o);
        vertex(vertexConsumer, pose, box, bl, g, h, k, l, n, o);
    }

    private static void vertex(
            VertexConsumer vertexConsumer,
            Pose pose,
            Outfit.Box box,
            boolean bl,
            float f,
            float g,
            float h,
            float i,
            float[] j,
            int k) {
        float l = fo[0] + fu[0] * f + fv[0] * g;
        float m = fo[1] + fu[1] * f + fv[1] * g;
        float n = fo[2] + fu[2] * f + fv[2] * g;
        if (bl && box.part == 2) {
            l = -2.0F + (l + 3.0F) * 0.75F;
        } else if (bl && box.part == 3) {
            l = -1.0F + (l + 1.0F) * 0.75F;
        }

        if (rig != null) {
            P[0] = l;
            P[1] = box.part == 1 ? 12.0F - m : -m;
            P[2] = -n;
            N[0] = j[0];
            N[1] = -j[1];
            N[2] = -j[2];
            rig.map(P, N);
            float o = 0.05625F;
            vertexConsumer
                    .addVertex(
                            pose,
                            (float) (eox + (ec * P[0] - es * P[2]) * o),
                            (float) (eoy + P[1] * o),
                            (float) (eoz + (es * P[0] + ec * P[2]) * o))
                    .setColor(-1)
                    .setUv(h, i)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(k)
                    .setNormal(pose, ec * N[0] - es * N[2], N[1], es * N[0] + ec * N[2]);
        } else {
            vertexConsumer
                    .addVertex(pose, l / 16.0F, m / 16.0F, n / 16.0F)
                    .setColor(-1)
                    .setUv(h, i)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(k)
                    .setNormal(pose, j[0], j[1], j[2]);
        }
    }

    private static Identifier texture(Outfit outfit) {
        Identifier identifier = (Identifier) TEXTURES.get(outfit);
        if (identifier != null) {
            return identifier;
        }

        try {
            NativeImage nativeImage = new NativeImage(outfit.texW, outfit.texH, false);

            for (int i = 0; i < outfit.texH; i++) {
                for (int j = 0; j < outfit.texW; j++) {
                    nativeImage.setPixel(j, i, outfit.texture[i * outfit.texW + j]);
                }
            }

            String string2 = outfit.name.toLowerCase();
            String string1 = String.valueOf(texId++);
            String string = String.valueOf(string2);
            identifier = Clarity.id("outfit/" + string + "_" + string1);
            Textures.register(identifier, new DynamicTexture(() -> "clarity_outfit", nativeImage));
            TEXTURES.put(outfit, identifier);
            return identifier;
        } catch (Throwable throwable) {
            return null;
        }
    }

    private static RenderType type(Identifier identifier) {
        if (!looked) {
            looked = true;

            for (String string : new String[] {"entityCutoutNoCull", "entityCutout", "armorCutoutNoCull"}) {
                try {
                    Method method = RenderTypes.class.getMethod(string, Identifier.class);
                    if (RenderType.class.isAssignableFrom(method.getReturnType())) {
                        cutout = method;
                        break;
                    }
                } catch (Throwable throwable1) {
                }
            }
        }

        if (cutout != null) {
            try {
                return (RenderType) cutout.invoke(null, identifier);
            } catch (Throwable throwable) {
                cutout = null;
            }
        }

        return RenderTypes.entityTranslucent(identifier);
    }
}
