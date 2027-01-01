package dev.clarity.util;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import dev.clarity.compat.Depth;
import dev.clarity.compat.MultiBufferSource;
import dev.clarity.compat.RenderAccess;
import dev.clarity.modules.visual.cosmetics.CosmeticSink;
import dev.clarity.render.ChamsRenderer;
import dev.clarity.render.ThroughWalls;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class ClarityRenderUtils {
    private static final Snippet FOGLESS_LINES_SNIPPET =
            RenderPipeline.builder(new Snippet[] {RenderAccess.MATRICES_FOG})
                    .withVertexShader(Identifier.parse("clarity:core/fogless_lines"))
                    .withFragmentShader(Identifier.parse("clarity:core/fogless_lines"))
                    .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                    .withCull(false)
                    .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH)
                    .withPrimitiveTopology(PrimitiveTopology.LINES)
                    .buildSnippet();
    public static final RenderPipeline ESP_FILLED_PIPE =
            RenderPipeline.builder(new Snippet[] {RenderAccess.FILLED})
                    .withLocation(Identifier.parse("clarity:pipeline/esp_filled"))
                    .withDepthStencilState(Optional.empty())
                    .withCull(true)
                    .build();
    public static final RenderPipeline ESP_LINES_PIPE =
            RenderPipeline.builder(new Snippet[] {FOGLESS_LINES_SNIPPET})
                    .withLocation(Identifier.parse("clarity:pipeline/esp_lines"))
                    .build();
    public static final RenderType ESP_QUADS =
            RenderAccess.renderType(
                    "clarity:esp_quads",
                    RenderSetup.nonOitBuilder(ESP_FILLED_PIPE)
                            .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
                            .sortOnUpload()
                            .createRenderSetup());
    public static final RenderType ESP_OUTLINE =
            RenderAccess.renderType(
                    "clarity:esp_outline",
                    RenderSetup.nonOitBuilder(ESP_LINES_PIPE)
                            .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
                            .createRenderSetup());
    private static final DepthStencilState ESP_OCCLUDED_DEPTH =
            new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false);
    public static final RenderPipeline ESP_FILLED_OCCLUDED_PIPE =
            RenderPipeline.builder(new Snippet[] {RenderAccess.FILLED})
                    .withLocation(Identifier.parse("clarity:pipeline/esp_filled_occluded"))
                    .withDepthStencilState(ESP_OCCLUDED_DEPTH)
                    .withCull(true)
                    .build();
    public static final RenderPipeline ESP_LINES_OCCLUDED_PIPE =
            RenderPipeline.builder(new Snippet[] {FOGLESS_LINES_SNIPPET})
                    .withLocation(Identifier.parse("clarity:pipeline/esp_lines_occluded"))
                    .withDepthStencilState(ESP_OCCLUDED_DEPTH)
                    .build();
    public static final RenderType ESP_QUADS_OCCLUDED =
            RenderAccess.renderType(
                    "clarity:esp_quads_occluded",
                    RenderSetup.nonOitBuilder(ESP_FILLED_OCCLUDED_PIPE)
                            .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
                            .sortOnUpload()
                            .createRenderSetup());
    public static final RenderType ESP_OUTLINE_OCCLUDED =
            RenderAccess.renderType(
                    "clarity:esp_outline_occluded",
                    RenderSetup.nonOitBuilder(ESP_LINES_OCCLUDED_PIPE)
                            .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
                            .createRenderSetup());
    public static final int WING_OCCLUDED = 0;
    public static final int WING_THROUGH_WALLS = 1;
    public static final int WING_CHAMS_LAYERED = 2;
    public static final int COSMETIC_OCCLUDED = 0;
    public static final int COSMETIC_THROUGH_WALLS = 1;
    public static final int COSMETIC_CHAMS_LAYERED = 2;
    private static final LayeringTransform OVER_WALLS =
            Depth.overWalls(LayeringTransform.VIEW_OFFSET_Z_LAYERING);
    private static final RenderPipeline WINGS_OCCLUDED_PIPE =
            RenderPipeline.builder(new Snippet[] {RenderAccess.FILLED})
                    .withLocation(Identifier.parse("clarity:pipeline/wings_occluded"))
                    .withDepthStencilState(ESP_OCCLUDED_DEPTH)
                    .withCull(false)
                    .build();
    private static final RenderPipeline WINGS_WALLS_PIPE =
            RenderPipeline.builder(new Snippet[] {RenderAccess.FILLED})
                    .withLocation(Identifier.parse("clarity:pipeline/wings_walls"))
                    .withDepthStencilState(Optional.empty())
                    .withCull(false)
                    .build();
    private static final RenderType WINGS_OCCLUDED = makeWingType("wings_occluded", WINGS_OCCLUDED_PIPE);
    private static final RenderType WINGS_WALLS = makeWingType("wings_walls", WINGS_WALLS_PIPE);
    private static RenderPipeline wingsChamsPipe;
    private static RenderType wingsChams;
    private static final RenderType ORDERED_OCCLUDED =
            makeOrderedType("ordered_occluded", WINGS_OCCLUDED_PIPE);
    private static final RenderType ORDERED_WALLS = makeOrderedType("ordered_walls", WINGS_WALLS_PIPE);
    private static RenderType orderedChams;
    public static final RenderPipeline CHAMS_UV_PIPE =
            RenderPipeline.builder(new Snippet[] {RenderAccess.FILLED})
                    .withLocation(Identifier.parse("clarity:pipeline/chams_uv"))
                    .withColorTargetState(new ColorTargetState(Optional.empty(), 15))
                    .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
                    .withCull(false)
                    .build();
    public static final RenderType CHAMS_UV =
            RenderAccess.renderType(
                    "clarity:chams_uv",
                    RenderSetup.nonOitBuilder(CHAMS_UV_PIPE)
                            .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
                            .sortOnUpload()
                            .createRenderSetup());
    public static final RenderPipeline TRACER_LINES_PIPE =
            RenderPipeline.builder(new Snippet[] {FOGLESS_LINES_SNIPPET})
                    .withLocation(Identifier.parse("clarity:pipeline/tracer_lines"))
                    .withDepthStencilState(DepthStencilState.DEFAULT)
                    .build();
    public static final RenderType TRACER_LINES =
            RenderAccess.renderType(
                    "clarity:tracer_lines",
                    RenderSetup.nonOitBuilder(TRACER_LINES_PIPE)
                            .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
                            .createRenderSetup());
    private static final double TRACER_MIN_DIST = 2.0;

    private static RenderType makeWingType(String string, RenderPipeline renderPipeline) {
        return makeWingType(string, renderPipeline, LayeringTransform.VIEW_OFFSET_Z_LAYERING);
    }

    private static RenderType makeWingType(
            String string, RenderPipeline renderPipeline, LayeringTransform layeringTransform) {
        String string1 = String.valueOf(string);
        return RenderAccess.renderType(
                "clarity:" + string1,
                RenderSetup.nonOitBuilder(renderPipeline)
                        .setLayeringTransform(layeringTransform)
                        .sortOnUpload()
                        .createRenderSetup());
    }

    private static RenderPipeline wingChamsPipe() {
        if (wingsChamsPipe == null) {
            DepthStencilState depthStencilState = ChamsRenderer.throughWallsDepthState();
            Builder builder =
                    RenderPipeline.builder(new Snippet[] {RenderAccess.FILLED})
                            .withLocation(Identifier.parse("clarity:pipeline/wings_chams"))
                            .withCull(false);
            if (depthStencilState != null) {
                builder.withDepthStencilState(depthStencilState);
            } else {
                builder.withDepthStencilState(Optional.empty());
            }

            wingsChamsPipe = builder.build();
        }

        return wingsChamsPipe;
    }

    private static RenderType wingChamsType() {
        if (wingsChams == null) {
            wingsChams = makeWingType("wings_chams", wingChamsPipe(), OVER_WALLS);
        }

        return wingsChams;
    }

    private static RenderType makeOrderedType(String string, RenderPipeline renderPipeline) {
        return makeOrderedType(string, renderPipeline, LayeringTransform.VIEW_OFFSET_Z_LAYERING);
    }

    private static RenderType makeOrderedType(
            String string, RenderPipeline renderPipeline, LayeringTransform layeringTransform) {
        String string1 = String.valueOf(string);
        return RenderAccess.renderType(
                "clarity:" + string1,
                RenderSetup.nonOitBuilder(renderPipeline)
                        .setLayeringTransform(layeringTransform)
                        .createRenderSetup());
    }

    private static RenderType orderedType(int i) {
        if (i == 1) {
            return ORDERED_WALLS;
        }

        if (i == 2) {
            if (orderedChams == null) {
                orderedChams = makeOrderedType("ordered_chams", wingChamsPipe(), OVER_WALLS);
            }

            return orderedChams;
        } else {
            return ORDERED_OCCLUDED;
        }
    }

    public static void drawWingQuad(
            PoseStack poseStack, Vec3 vec3, Vec3 vec31, Vec3 vec32, Vec3 vec33, int i, int j) {
        Vec3 vec34 = getCameraPos().reverse();
        MultiBufferSource.BufferSource bufferSource = getVCP();
        RenderType renderType = j == 2 ? wingChamsType() : (j == 1 ? WINGS_WALLS : WINGS_OCCLUDED);
        VertexConsumer vertexConsumer = bufferSource.getBuffer(renderType);
        drawQuad(
                poseStack,
                vertexConsumer,
                vec3.add(vec34),
                vec31.add(vec34),
                vec32.add(vec34),
                vec33.add(vec34),
                i);
        bufferSource.endBatch(renderType);
    }

    public static ClarityRenderUtils.OrderedBatch beginOrdered(PoseStack poseStack, int i) {
        return new ClarityRenderUtils.OrderedBatch(poseStack, i);
    }

    public static ClarityRenderUtils.CosmeticBatch beginCosmetics(PoseStack poseStack, int i) {
        return new ClarityRenderUtils.CosmeticBatch(poseStack, i);
    }

    public static ClarityRenderUtils.CosmeticBatch beginWings(PoseStack poseStack, int i) {
        return beginCosmetics(poseStack, i);
    }

    public static void drawEspMaskUV(PoseStack poseStack, List<ClarityRenderUtils.ESPEntry> list) {
        if (!list.isEmpty()) {
            Vec3 vec3 = getCameraPos().reverse();
            MultiBufferSource.BufferSource bufferSource = getVCP();
            VertexConsumer vertexConsumer = bufferSource.getBuffer(CHAMS_UV);

            for (var eSPEntry :
                    (Iterable<ClarityRenderUtils.ESPEntry>) list) {
                drawUVBox(poseStack, vertexConsumer, eSPEntry.box().move(vec3.x, vec3.y, vec3.z));
            }

            bufferSource.endBatch(CHAMS_UV);
        }
    }

    private static void drawUVBox(PoseStack poseStack, VertexConsumer vertexConsumer, AABB aABB) {
        Pose pose = poseStack.last();
        float f = (float) aABB.minX;
        float g = (float) aABB.minY;
        float h = (float) aABB.minZ;
        float i = (float) aABB.maxX;
        float j = (float) aABB.maxY;
        float k = (float) aABB.maxZ;
        uvQuad(vertexConsumer, pose, f, g, h, i, g, h, i, g, k, f, g, k);
        uvQuad(vertexConsumer, pose, f, j, h, f, j, k, i, j, k, i, j, h);
        uvQuad(vertexConsumer, pose, f, g, h, f, j, h, i, j, h, i, g, h);
        uvQuad(vertexConsumer, pose, f, g, k, i, g, k, i, j, k, f, j, k);
        uvQuad(vertexConsumer, pose, f, g, h, f, g, k, f, j, k, f, j, h);
        uvQuad(vertexConsumer, pose, i, g, h, i, j, h, i, j, k, i, g, k);
    }

    private static void uvQuad(
            VertexConsumer vertexConsumer,
            Pose pose,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float l,
            float m,
            float n,
            float o,
            float p,
            float q) {
        vertexConsumer.addVertex(pose, f, g, h).setColor(uv(0, 0));
        vertexConsumer.addVertex(pose, i, j, k).setColor(uv(1, 0));
        vertexConsumer.addVertex(pose, l, m, n).setColor(uv(1, 1));
        vertexConsumer.addVertex(pose, o, p, q).setColor(uv(0, 1));
    }

    private static int uv(int i, int j) {
        return 0xFF000000 | (i & 0xFF) << 16 | (j & 0xFF) << 8;
    }

    public static ClarityRenderUtils.TexBatch beginTextured(
            PoseStack poseStack, Identifier identifier) {
        return beginTextured(poseStack, identifier, false);
    }

    public static ClarityRenderUtils.TexBatch beginTextured(
            PoseStack poseStack, Identifier identifier, boolean bl) {
        RenderType renderType = RenderTypes.entityTranslucentCull(identifier);
        if (bl) {
            renderType = ThroughWalls.convert(renderType);
        }

        return new ClarityRenderUtils.TexBatch(getVCP(), renderType, poseStack, getCameraPos());
    }

    private ClarityRenderUtils() {}

    public static Vec3 getCameraPos() {
        Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
        return camera == null ? Vec3.ZERO : camera.position();
    }

    private static MultiBufferSource.BufferSource getVCP() {
        return MultiBufferSource.shared();
    }

    public static void drawBoxes(
            PoseStack poseStack, List<AABB> list, int i, int j, boolean bl, boolean bl1) {
        if (!list.isEmpty()) {
            Vec3 vec3 = getCameraPos().reverse();
            MultiBufferSource.BufferSource bufferSource = getVCP();
            if (bl) {
                VertexConsumer vertexConsumer = bufferSource.getBuffer(ESP_QUADS);

                for (AABB aABB : (Iterable<AABB>) list) {
                    drawFilledBox(poseStack, vertexConsumer, aABB.move(vec3.x, vec3.y, vec3.z), i);
                }

                bufferSource.endBatch(ESP_QUADS);
            }

            if (bl1) {
                VertexConsumer vertexConsumer1 = bufferSource.getBuffer(ESP_OUTLINE);

                for (AABB aABB1 : (Iterable<AABB>) list) {
                    drawOutlineBox(
                            poseStack, vertexConsumer1, aABB1.move(vec3.x, vec3.y, vec3.z), j);
                }

                bufferSource.endBatch(ESP_OUTLINE);
            }
        }
    }

    public static void drawBoxes(PoseStack poseStack, List<AABB> list, int i, int j) {
        drawBoxes(poseStack, list, i, j, true, true);
    }

    public static void drawEspMask(PoseStack poseStack, List<ClarityRenderUtils.ESPEntry> list, boolean bl) {
        if (!list.isEmpty()) {
            Vec3 vec3 = getCameraPos().reverse();
            MultiBufferSource.BufferSource bufferSource = getVCP();
            RenderType renderType = bl ? ESP_QUADS : ESP_QUADS_OCCLUDED;
            VertexConsumer vertexConsumer = bufferSource.getBuffer(renderType);

            for (var eSPEntry :
                    (Iterable<ClarityRenderUtils.ESPEntry>) list) {
                AABB aABB = eSPEntry.box().move(vec3.x, vec3.y, vec3.z);
                drawFilledBox(poseStack, vertexConsumer, aABB, eSPEntry.argb());
            }

            bufferSource.endBatch(renderType);
        }
    }

    public static void drawEspBoxes(
            PoseStack poseStack,
            List<ClarityRenderUtils.ESPEntry> list,
            boolean bl,
            int i,
            boolean bl1,
            boolean bl2,
            boolean bl3,
            float f) {
        if (!list.isEmpty()) {
            Vec3 vec3 = getCameraPos().reverse();
            MultiBufferSource.BufferSource bufferSource = getVCP();
            if (bl) {
                RenderType renderType = bl2 ? ESP_QUADS : ESP_QUADS_OCCLUDED;
                VertexConsumer vertexConsumer = bufferSource.getBuffer(renderType);
                int j = i;

                for (var eSPEntry :
                        (Iterable<ClarityRenderUtils.ESPEntry>) list) {
                    AABB aABB = eSPEntry.box().move(vec3.x, vec3.y, vec3.z);
                    drawFilledBox(poseStack, vertexConsumer, aABB, j);
                }

                bufferSource.endBatch(renderType);
            }

            if (bl1) {
                RenderType renderType1 = bl2 ? ESP_OUTLINE : ESP_OUTLINE_OCCLUDED;
                VertexConsumer vertexConsumer1 = bufferSource.getBuffer(renderType1);

                for (var eSPEntry1 :
                        (Iterable<ClarityRenderUtils.ESPEntry>) list) {
                    AABB aABB1 = eSPEntry1.box().move(vec3.x, vec3.y, vec3.z);
                    int k = eSPEntry1.argb();
                    if (bl3) {
                        drawCornerBox(poseStack, vertexConsumer1, aABB1, k, f);
                    } else {
                        drawOutlineBox(poseStack, vertexConsumer1, aABB1, k, f);
                    }
                }

                bufferSource.endBatch(renderType1);
            }
        }
    }

    public static void drawFilledBoxes(PoseStack poseStack, List<AABB> list, int i, boolean bl) {
        if (!list.isEmpty()) {
            Vec3 vec3 = getCameraPos().reverse();
            MultiBufferSource.BufferSource bufferSource = getVCP();
            RenderType renderType = bl ? ESP_QUADS : ESP_QUADS_OCCLUDED;
            VertexConsumer vertexConsumer = bufferSource.getBuffer(renderType);

            for (AABB aABB : (Iterable<AABB>) list) {
                drawFilledBox(poseStack, vertexConsumer, aABB.move(vec3.x, vec3.y, vec3.z), i);
            }

            bufferSource.endBatch(renderType);
        }
    }

    public static void drawFilledQuad(
            PoseStack poseStack, Vec3 vec3, Vec3 vec31, Vec3 vec32, Vec3 vec33, int i, boolean bl) {
        Vec3 vec34 = getCameraPos().reverse();
        MultiBufferSource.BufferSource bufferSource = getVCP();
        RenderType renderType = bl ? ESP_QUADS : ESP_QUADS_OCCLUDED;
        VertexConsumer vertexConsumer = bufferSource.getBuffer(renderType);
        drawQuad(
                poseStack,
                vertexConsumer,
                vec3.add(vec34),
                vec31.add(vec34),
                vec32.add(vec34),
                vec33.add(vec34),
                i);
        bufferSource.endBatch(renderType);
    }

    private static void drawQuad(
            PoseStack poseStack,
            VertexConsumer vertexConsumer,
            Vec3 vec3,
            Vec3 vec31,
            Vec3 vec32,
            Vec3 vec33,
            int i) {
        Pose pose = poseStack.last();
        vertexConsumer.addVertex(pose, (float) vec3.x, (float) vec3.y, (float) vec3.z).setColor(i);
        vertexConsumer
                .addVertex(pose, (float) vec31.x, (float) vec31.y, (float) vec31.z)
                .setColor(i);
        vertexConsumer
                .addVertex(pose, (float) vec32.x, (float) vec32.y, (float) vec32.z)
                .setColor(i);
        vertexConsumer
                .addVertex(pose, (float) vec33.x, (float) vec33.y, (float) vec33.z)
                .setColor(i);
    }

    public static void drawGroundRing(
            PoseStack poseStack, Vec3 vec3, double d, int i, boolean bl, int j) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null && minecraft.level != null) {
            double e = 0.6;

            for (int k = 0; k < j; k++) {
                double f = (Math.PI * 2) / j * k;
                double g = vec3.x + Math.cos(f) * d;
                double h = vec3.z + Math.sin(f) * d;
                int l = (int) Math.floor(g);
                int m = (int) Math.floor(h);
                int n = minecraft.level.getHeight(Types.MOTION_BLOCKING, l, m);
                double o = n + 0.02;
                Vec3 vec31 = new Vec3(l + 0.5, o, m + 0.5);
                drawFilledQuad(
                        poseStack,
                        vec31.add(-e, 0.0, -e),
                        vec31.add(e, 0.0, -e),
                        vec31.add(e, 0.0, e),
                        vec31.add(-e, 0.0, e),
                        i,
                        bl);
            }
        }
    }

    public static void drawFlatRing(
            PoseStack poseStack, Vec3 vec3, double d, int i, double e, int j) {
        for (int k = 0; k < j; k++) {
            double f = (Math.PI * 2) / j * k;
            double g = vec3.x + Math.cos(f) * d;
            double h = vec3.z + Math.sin(f) * d;
            drawFilledQuad(
                    poseStack,
                    new Vec3(g - e, vec3.y, h - e),
                    new Vec3(g + e, vec3.y, h - e),
                    new Vec3(g + e, vec3.y, h + e),
                    new Vec3(g - e, vec3.y, h + e),
                    i,
                    false);
        }
    }

    private static Vec3 clampTracerEnd(Vec3 vec3) {
        double d = vec3.length();
        if (d < 2.0) {
            return d < 1.0E-6 ? new Vec3(0.0, 0.0, -2.0) : vec3.scale(2.0 / d);
        } else {
            return vec3;
        }
    }

    public static void drawTracer(PoseStack poseStack, float f, Vec3 vec3, int i) {
        drawTracer(poseStack, f, vec3, i, 2.0F);
    }

    public static void drawTracer(PoseStack poseStack, float g, Vec3 vec3, int i, float f) {
        Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
        if (camera != null) {
            Vec3 vec31 = getCameraPos().reverse();
            Vec3 vec32 = clampTracerEnd(vec3.add(vec31));
            Vec3 vec33 =
                    new Vec3(
                                    Math.sin(-Math.toRadians(camera.yRot()))
                                            * Math.cos(Math.toRadians(camera.xRot())),
                                    -Math.sin(Math.toRadians(camera.xRot())),
                                    Math.cos(-Math.toRadians(camera.yRot()))
                                            * Math.cos(Math.toRadians(camera.xRot())))
                            .scale(10.0);
            MultiBufferSource.BufferSource bufferSource = getVCP();
            VertexConsumer vertexConsumer = bufferSource.getBuffer(ESP_OUTLINE);
            drawLine(poseStack, vertexConsumer, vec33, vec32, i, f);
            bufferSource.endBatch(ESP_OUTLINE);
        }
    }

    public static void drawWorldLine(PoseStack poseStack, Vec3 vec3, Vec3 vec31, int i, float f) {
        drawWorldLine(poseStack, vec3, vec31, i, f, true);
    }

    public static void drawWorldLine(
            PoseStack poseStack, Vec3 vec3, Vec3 vec31, int i, float f, boolean bl) {
        Vec3 vec32 = getCameraPos().reverse();
        MultiBufferSource.BufferSource bufferSource = getVCP();
        RenderType renderType = bl ? ESP_OUTLINE : ESP_OUTLINE_OCCLUDED;
        VertexConsumer vertexConsumer = bufferSource.getBuffer(renderType);
        drawLine(poseStack, vertexConsumer, vec3.add(vec32), vec31.add(vec32), i, f);
        bufferSource.endBatch(renderType);
    }

    public static void drawLineList(
            PoseStack poseStack, double[] d, int[] i, int j, float f, boolean bl) {
        if (j > 0) {
            Vec3 vec3 = getCameraPos();
            MultiBufferSource.BufferSource bufferSource = getVCP();
            RenderType renderType = bl ? ESP_OUTLINE : ESP_OUTLINE_OCCLUDED;
            VertexConsumer vertexConsumer = bufferSource.getBuffer(renderType);
            Pose pose = poseStack.last();

            for (int k = 0; k < j; k++) {
                int l = k * 6;
                float g = (float) (d[l] - vec3.x);
                float h = (float) (d[l + 1] - vec3.y);
                float m = (float) (d[l + 2] - vec3.z);
                float n = (float) (d[l + 3] - vec3.x);
                float o = (float) (d[l + 4] - vec3.y);
                float p = (float) (d[l + 5] - vec3.z);
                float q = n - g;
                float r = o - h;
                float s = p - m;
                float t = (float) Math.sqrt(q * q + r * r + s * s);
                if (!(t < 1.0E-6F)) {
                    int u = i[k];
                    line(vertexConsumer, pose, g, h, m, n, o, p, q / t, r / t, s / t, u, f);
                }
            }

            bufferSource.endBatch(renderType);
        }
    }

    public static void drawTracers(PoseStack poseStack, float f, List<Vec3> list, int i) {
        drawTracers(poseStack, f, list, i, 2.0F);
    }

    public static void drawTracers(PoseStack poseStack, float g, List<Vec3> list, int i, float f) {
        if (!list.isEmpty()) {
            Camera camera = Minecraft.getInstance().gameRenderer.mainCamera();
            if (camera != null) {
                Vec3 vec3 = getCameraPos().reverse();
                Vec3 vec31 =
                        new Vec3(
                                        Math.sin(-Math.toRadians(camera.yRot()))
                                                * Math.cos(Math.toRadians(camera.xRot())),
                                        -Math.sin(Math.toRadians(camera.xRot())),
                                        Math.cos(-Math.toRadians(camera.yRot()))
                                                * Math.cos(Math.toRadians(camera.xRot())))
                                .scale(10.0);
                MultiBufferSource.BufferSource bufferSource = getVCP();
                VertexConsumer vertexConsumer = bufferSource.getBuffer(ESP_OUTLINE);

                for (Vec3 vec32 : (Iterable<Vec3>) list) {
                    Vec3 vec33 = clampTracerEnd(vec32.add(vec3));
                    drawLine(poseStack, vertexConsumer, vec31, vec33, i, f);
                }

                bufferSource.endBatch(ESP_OUTLINE);
            }
        }
    }

    private static void drawFilledBox(
            PoseStack poseStack, VertexConsumer vertexConsumer, AABB aABB, int i) {
        Pose pose = poseStack.last();
        float f = (float) aABB.minX;
        float g = (float) aABB.minY;
        float h = (float) aABB.minZ;
        float j = (float) aABB.maxX;
        float k = (float) aABB.maxY;
        float l = (float) aABB.maxZ;
        vertexConsumer.addVertex(pose, f, g, h).setColor(i);
        vertexConsumer.addVertex(pose, j, g, h).setColor(i);
        vertexConsumer.addVertex(pose, j, g, l).setColor(i);
        vertexConsumer.addVertex(pose, f, g, l).setColor(i);
        vertexConsumer.addVertex(pose, f, k, h).setColor(i);
        vertexConsumer.addVertex(pose, f, k, l).setColor(i);
        vertexConsumer.addVertex(pose, j, k, l).setColor(i);
        vertexConsumer.addVertex(pose, j, k, h).setColor(i);
        vertexConsumer.addVertex(pose, f, g, h).setColor(i);
        vertexConsumer.addVertex(pose, f, k, h).setColor(i);
        vertexConsumer.addVertex(pose, j, k, h).setColor(i);
        vertexConsumer.addVertex(pose, j, g, h).setColor(i);
        vertexConsumer.addVertex(pose, f, g, l).setColor(i);
        vertexConsumer.addVertex(pose, j, g, l).setColor(i);
        vertexConsumer.addVertex(pose, j, k, l).setColor(i);
        vertexConsumer.addVertex(pose, f, k, l).setColor(i);
        vertexConsumer.addVertex(pose, f, g, h).setColor(i);
        vertexConsumer.addVertex(pose, f, g, l).setColor(i);
        vertexConsumer.addVertex(pose, f, k, l).setColor(i);
        vertexConsumer.addVertex(pose, f, k, h).setColor(i);
        vertexConsumer.addVertex(pose, j, g, h).setColor(i);
        vertexConsumer.addVertex(pose, j, k, h).setColor(i);
        vertexConsumer.addVertex(pose, j, k, l).setColor(i);
        vertexConsumer.addVertex(pose, j, g, l).setColor(i);
    }

    private static void drawOutlineBox(
            PoseStack poseStack, VertexConsumer vertexConsumer, AABB aABB, int i) {
        drawOutlineBox(poseStack, vertexConsumer, aABB, i, 2.0F);
    }

    private static void drawOutlineBox(
            PoseStack poseStack, VertexConsumer vertexConsumer, AABB aABB, int i, float f) {
        Pose pose = poseStack.last();
        float g = (float) aABB.minX;
        float h = (float) aABB.minY;
        float j = (float) aABB.minZ;
        float k = (float) aABB.maxX;
        float l = (float) aABB.maxY;
        float m = (float) aABB.maxZ;
        line(vertexConsumer, pose, g, h, j, k, h, j, 1.0F, 0.0F, 0.0F, i, f);
        line(vertexConsumer, pose, k, h, j, k, h, m, 0.0F, 0.0F, 1.0F, i, f);
        line(vertexConsumer, pose, k, h, m, g, h, m, -1.0F, 0.0F, 0.0F, i, f);
        line(vertexConsumer, pose, g, h, m, g, h, j, 0.0F, 0.0F, -1.0F, i, f);
        line(vertexConsumer, pose, g, l, j, k, l, j, 1.0F, 0.0F, 0.0F, i, f);
        line(vertexConsumer, pose, k, l, j, k, l, m, 0.0F, 0.0F, 1.0F, i, f);
        line(vertexConsumer, pose, k, l, m, g, l, m, -1.0F, 0.0F, 0.0F, i, f);
        line(vertexConsumer, pose, g, l, m, g, l, j, 0.0F, 0.0F, -1.0F, i, f);
        line(vertexConsumer, pose, g, h, j, g, l, j, 0.0F, 1.0F, 0.0F, i, f);
        line(vertexConsumer, pose, k, h, j, k, l, j, 0.0F, 1.0F, 0.0F, i, f);
        line(vertexConsumer, pose, k, h, m, k, l, m, 0.0F, 1.0F, 0.0F, i, f);
        line(vertexConsumer, pose, g, h, m, g, l, m, 0.0F, 1.0F, 0.0F, i, f);
    }

    private static void drawCornerBox(
            PoseStack poseStack, VertexConsumer vertexConsumer, AABB aABB, int i, float f) {
        Pose pose = poseStack.last();
        float g = (float) aABB.minX;
        float h = (float) aABB.minY;
        float j = (float) aABB.minZ;
        float k = (float) aABB.maxX;
        float l = (float) aABB.maxY;
        float m = (float) aABB.maxZ;
        float n = k - g;
        float o = l - h;
        float p = m - j;
        float q = Math.max(0.1F, Math.min(Math.min(n, o), p) * 0.25F);

        for (int r = 0; r < 2; r++) {
            for (int s = 0; s < 2; s++) {
                for (int t = 0; t < 2; t++) {
                    float u = r == 0 ? g : k;
                    float v = s == 0 ? h : l;
                    float w = t == 0 ? j : m;
                    float x = r == 0 ? q : -q;
                    float y = s == 0 ? q : -q;
                    float z = t == 0 ? q : -q;
                    line(vertexConsumer, pose, u, v, w, u + x, v, w, x, 0.0F, 0.0F, i, f);
                    line(vertexConsumer, pose, u, v, w, u, v + y, w, 0.0F, y, 0.0F, i, f);
                    line(vertexConsumer, pose, u, v, w, u, v, w + z, 0.0F, 0.0F, z, i, f);
                }
            }
        }
    }

    private static void drawLine(
            PoseStack poseStack, VertexConsumer vertexConsumer, Vec3 vec3, Vec3 vec31, int i) {
        drawLine(poseStack, vertexConsumer, vec3, vec31, i, 2.0F);
    }

    private static void drawLine(
            PoseStack poseStack,
            VertexConsumer vertexConsumer,
            Vec3 vec3,
            Vec3 vec31,
            int i,
            float f) {
        Pose pose = poseStack.last();
        float g = (float) vec3.x;
        float h = (float) vec3.y;
        float j = (float) vec3.z;
        float k = (float) vec31.x;
        float l = (float) vec31.y;
        float m = (float) vec31.z;
        Vector3f vector3f = new Vector3f(k - g, l - h, m - j).normalize();
        vertexConsumer
                .addVertex(pose, g, h, j)
                .setColor(i)
                .setNormal(pose, vector3f.x, vector3f.y, vector3f.z)
                .setLineWidth(f);
        vertexConsumer
                .addVertex(pose, k, l, m)
                .setColor(i)
                .setNormal(pose, vector3f.x, vector3f.y, vector3f.z)
                .setLineWidth(f);
    }

    private static void line(
            VertexConsumer vertexConsumer,
            Pose pose,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float l,
            float m,
            float n,
            int o) {
        line(vertexConsumer, pose, f, g, h, i, j, k, l, m, n, o, 2.0F);
    }

    private static void line(
            VertexConsumer vertexConsumer,
            Pose pose,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float l,
            float m,
            float n,
            int o,
            float p) {
        vertexConsumer
                .addVertex(pose, f, g, h)
                .setColor(o)
                .setNormal(pose, l, m, n)
                .setLineWidth(p);
        vertexConsumer
                .addVertex(pose, i, j, k)
                .setColor(o)
                .setNormal(pose, l, m, n)
                .setLineWidth(p);
    }

    public static final class CosmeticBatch implements CosmeticSink {
        private final MultiBufferSource.BufferSource vcp;
        private final RenderType type;
        private final VertexConsumer vc;
        private final Pose pose;
        private final Vec3 cam = ClarityRenderUtils.getCameraPos();

        private CosmeticBatch(PoseStack poseStack, int i) {
            this.vcp = ClarityRenderUtils.getVCP();
            this.type =
                    i == 2
                            ? ClarityRenderUtils.wingChamsType()
                            : (i == 1
                                    ? ClarityRenderUtils.WINGS_WALLS
                                    : ClarityRenderUtils.WINGS_OCCLUDED);
            this.vc = this.vcp.getBuffer(this.type);
            this.pose = poseStack.last();
        }

        private void put(double[] d, int i) {
            this.vc
                    .addVertex(
                            this.pose,
                            (float) (d[0] - this.cam.x),
                            (float) (d[1] - this.cam.y),
                            (float) (d[2] - this.cam.z))
                    .setColor(i);
        }

        @Override
        public void quad(
                double[] d, double[] e, double[] f, double[] g, int i, int j, int k, int l) {
            this.put(d, i);
            this.put(e, j);
            this.put(f, k);
            this.put(g, l);
        }

        public void end() {
            this.vcp.endBatch(this.type);
        }
    }

    public record ESPEntry(AABB box, int argb) {}

    public static final class OrderedBatch implements CosmeticSink {
        private static float[] pos = new float[12288];
        private static int[] col = new int[4096];
        private static long[] keys = new long[1024];
        private final MultiBufferSource.BufferSource vcp;
        private final RenderType type;
        private final VertexConsumer vc;
        private final Pose pose;
        private final Vec3 cam = ClarityRenderUtils.getCameraPos();
        private int n;

        private OrderedBatch(PoseStack poseStack, int i) {
            this.vcp = ClarityRenderUtils.getVCP();
            this.type = ClarityRenderUtils.orderedType(i);
            this.vc = this.vcp.getBuffer(this.type);
            this.pose = poseStack.last();
        }

        @Override
        public void quad(
                double[] d, double[] e, double[] f, double[] g, int i, int j, int k, int l) {
            if (this.n == keys.length) {
                keys = Arrays.copyOf(keys, this.n * 2);
                pos = Arrays.copyOf(pos, this.n * 24);
                col = Arrays.copyOf(col, this.n * 8);
            }

            int m = this.n * 12;
            double h = 0.0;
            double nx = 0.0;
            double o = 0.0;

            for (int p = 0; p < 4; p++) {
                double[] q = p == 0 ? d : (p == 1 ? e : (p == 2 ? f : g));
                float r = (float) (q[0] - this.cam.x);
                float s = (float) (q[1] - this.cam.y);
                float t = (float) (q[2] - this.cam.z);
                pos[m + p * 3] = r;
                pos[m + p * 3 + 1] = s;
                pos[m + p * 3 + 2] = t;
                h += r;
                nx += s;
                o += t;
            }

            h *= 0.25;
            nx *= 0.25;
            o *= 0.25;
            int u = this.n * 4;
            col[u] = i;
            col[u + 1] = j;
            col[u + 2] = k;
            col[u + 3] = l;
            float v = (float) (h * h + nx * nx + o * o);
            keys[this.n] = (long) Float.floatToIntBits(v) << 32 | this.n;
            this.n++;
        }

        public void nextLayer() {
            if (this.n != 0) {
                Arrays.sort(keys, 0, this.n);

                for (int i = this.n - 1; i >= 0; i--) {
                    int j = (int) (keys[i] & 4294967295L);
                    int k = j * 12;
                    int l = j * 4;

                    for (int m = 0; m < 4; m++) {
                        this.vc
                                .addVertex(
                                        this.pose,
                                        pos[k + m * 3],
                                        pos[k + m * 3 + 1],
                                        pos[k + m * 3 + 2])
                                .setColor(col[l + m]);
                    }
                }

                this.n = 0;
            }
        }

        public void end() {
            this.nextLayer();
            this.vcp.endBatch(this.type);
        }
    }

    public static final class TexBatch {
        private final MultiBufferSource.BufferSource vcp;
        private final RenderType type;
        private final VertexConsumer vc;
        private final Pose pose;
        private final Vec3 cam;

        private TexBatch(
                MultiBufferSource.BufferSource bufferSource,
                RenderType renderType,
                PoseStack poseStack,
                Vec3 vec3) {
            this.vcp = bufferSource;
            this.type = renderType;
            this.vc = bufferSource.getBuffer(renderType);
            this.pose = poseStack.last();
            this.cam = vec3;
        }

        public void quad(Vec3 vec3, Vec3 vec31, Vec3 vec32, Vec3 vec33, int i) {
            Vec3 vec34 = vec31.subtract(vec3).cross(vec32.subtract(vec3));
            boolean bl = vec34.dot(this.cam.subtract(vec3)) >= 0.0;
            if (bl) {
                this.vert(vec3, 0.0F, 0.0F, i);
                this.vert(vec31, 1.0F, 0.0F, i);
                this.vert(vec32, 1.0F, 1.0F, i);
                this.vert(vec33, 0.0F, 1.0F, i);
            } else {
                this.vert(vec33, 0.0F, 1.0F, i);
                this.vert(vec32, 1.0F, 1.0F, i);
                this.vert(vec31, 1.0F, 0.0F, i);
                this.vert(vec3, 0.0F, 0.0F, i);
            }
        }

        public void billboard(Vec3 vec3, double d, double e, double f, int i) {
            Vec3 vec31 = this.cam.subtract(vec3);
            double g = vec31.length();
            if (!(g < 1.0E-4)) {
                vec31 = vec31.scale(1.0 / g);
                Vec3 vec32 = new Vec3(0.0, 1.0, 0.0).cross(vec31);
                double h = vec32.length();
                vec32 = h < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : vec32.scale(1.0 / h);
                Vec3 vec33 = vec31.cross(vec32);
                if (f != 0.0) {
                    double j = Math.cos(f);
                    double k = Math.sin(f);
                    Vec3 vec35 = vec32.scale(j).add(vec33.scale(k));
                    Vec3 vec36 = vec33.scale(j).subtract(vec32.scale(k));
                    vec32 = vec35;
                    vec33 = vec36;
                }

                Vec3 vec37 = vec32.scale(d);
                Vec3 vec34 = vec33.scale(e);
                this.quad(
                        vec3.subtract(vec37).add(vec34),
                        vec3.add(vec37).add(vec34),
                        vec3.add(vec37).subtract(vec34),
                        vec3.subtract(vec37).subtract(vec34),
                        i);
            }
        }

        public void flat(Vec3 vec3, double d, double e, int i) {
            double f = Math.cos(e) * d;
            double g = Math.sin(e) * d;
            Vec3 vec31 = vec3.add(-f + g, 0.0, -g - f);
            Vec3 vec32 = vec3.add(f + g, 0.0, g - f);
            Vec3 vec33 = vec3.add(f - g, 0.0, g + f);
            Vec3 vec34 = vec3.add(-f - g, 0.0, -g + f);
            this.quad(vec31, vec32, vec33, vec34, i);
        }

        private void vert(Vec3 vec3, float f, float g, int i) {
            this.vc
                    .addVertex(
                            this.pose,
                            (float) (vec3.x - this.cam.x),
                            (float) (vec3.y - this.cam.y),
                            (float) (vec3.z - this.cam.z))
                    .setColor(i)
                    .setUv(f, g)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(15728880)
                    .setNormal(this.pose, 0.0F, 1.0F, 0.0F);
        }

        public void end() {
            this.vcp.endBatch(this.type);
        }
    }
}
