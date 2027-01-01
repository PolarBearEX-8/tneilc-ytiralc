package dev.clarity.render.glow;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import java.util.List;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector.CustomGeometryRenderer;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState.LeashState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay;
import net.minecraft.client.renderer.gizmos.DrawableGizmoPrimitives.Group;
import net.minecraft.client.renderer.item.ItemStackRenderState.FoilType;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class GhostMesh implements SubmitNodeCollector, VertexConsumer {
    private final int rgb;
    private final float strength;
    private final float[] q = new float[12];
    private final Vector3f tmp = new Vector3f();
    private int n;
    private int per = 4;

    public GhostMesh(int i, float f) {
        this.rgb = i;
        this.strength = f;
    }

    private VertexConsumer start(RenderType renderType) {
        this.n = 0;
        this.per = renderType.primitiveTopology() == PrimitiveTopology.TRIANGLES ? 3 : 4;
        return this;
    }

    public void submitModel(
            Model model,
            Object object,
            PoseStack poseStack,
            RenderType renderType,
            int i,
            int j,
            int k,
            UvMapping uvMapping,
            int l) {
        model.setupAnim(object);
        model.renderToBuffer(poseStack, this.start(renderType), i, j, k);
    }

    public void submitCrumblingOverlay(
            Model model,
            Object object,
            PoseStack poseStack,
            RenderType renderType,
            int i,
            int j,
            int k,
            CrumblingOverlay crumblingOverlay) {}

    public void submitModelPart(
            ModelPart modelPart,
            PoseStack poseStack,
            RenderType renderType,
            int i,
            int j,
            UvMapping uvMapping,
            int k,
            int l) {
        modelPart.render(poseStack, this.start(renderType), i, j, k);
    }

    public void submitItem(
            PoseStack poseStack,
            ItemDisplayContext itemDisplayContext,
            int j,
            int k,
            int l,
            int[] m,
            ItemQuads itemQuads,
            FoilType foilType) {
        this.n = 0;
        this.per = 4;

        for (BakedQuad bakedQuad : itemQuads.all()) {
            for (int i = 0; i < 4; i++) {
                poseStack.last().pose().transformPosition(bakedQuad.position(i), this.tmp);
                this.addVertex(this.tmp.x, this.tmp.y, this.tmp.z);
            }
        }
    }

    public void submitCustomGeometry(
            PoseStack poseStack,
            RenderType renderType,
            CustomGeometryRenderer customGeometryRenderer) {
        customGeometryRenderer.render(poseStack.last(), this.start(renderType));
    }

    public VertexConsumer addVertex(float f, float g, float h) {
        this.q[this.n * 3] = f;
        this.q[this.n * 3 + 1] = g;
        this.q[this.n * 3 + 2] = h;
        if (++this.n < this.per) {
            return this;
        }

        this.n = 0;
        GlowBoxes.tri(this.q, 0, 1, 2, this.rgb, this.strength);
        if (this.per == 4) {
            GlowBoxes.tri(this.q, 0, 2, 3, this.rgb, this.strength);
        }

        return this;
    }

    public VertexConsumer setColor(int i, int j, int k, int l) {
        return this;
    }

    public VertexConsumer setColor(int i) {
        return this;
    }

    public VertexConsumer setUv(float f, float g) {
        return this;
    }

    public VertexConsumer setUv1(int i, int j) {
        return this;
    }

    public VertexConsumer setUv2(int i, int j) {
        return this;
    }

    public VertexConsumer setUv3(float f, float g) {
        return this;
    }

    public VertexConsumer setNormal(float f, float g, float h) {
        return this;
    }

    public VertexConsumer setLineWidth(float f) {
        return this;
    }

    public OrderedSubmitNodeCollector order(int i) {
        return this;
    }

    public void submitShadow(PoseStack poseStack, float f, List list) {}

    public void submitNameTag(
            PoseStack poseStack,
            Vec3 vec3,
            int i,
            Component component,
            boolean bl,
            int j,
            CameraRenderState cameraRenderState) {}

    public void submitText(
            PoseStack poseStack,
            float f,
            float g,
            FormattedCharSequence formattedCharSequence,
            boolean bl,
            DisplayMode displayMode,
            int i,
            int j,
            int k,
            int l) {}

    public void submitTextBackground(
            PoseStack poseStack,
            float f,
            float g,
            float h,
            float i,
            int j,
            DisplayMode displayMode,
            int k) {}

    public void submitFlame(
            PoseStack poseStack, EntityRenderState entityRenderState, Quaternionf quaternionf) {}

    public void submitLeash(PoseStack poseStack, LeashState leashState) {}

    public void submitMovingBlock(
            PoseStack poseStack, MovingBlockRenderState movingBlockRenderState, int i) {}

    public void submitBlockModel(
            PoseStack poseStack, RenderType renderType, List list, int[] i, int j, int k, int l) {}

    public void submitBreakingBlockModel(PoseStack poseStack, List list, int i, boolean bl) {}

    public void submitQuadParticleGroup(QuadParticleRenderState quadParticleRenderState) {}

    public void submitShapeOutline(
            PoseStack poseStack,
            VoxelShape voxelShape,
            RenderType renderType,
            int i,
            float f,
            boolean bl) {}

    public void submitGizmoPrimitives(
            Group group, CameraRenderState cameraRenderState, boolean bl) {}
}
