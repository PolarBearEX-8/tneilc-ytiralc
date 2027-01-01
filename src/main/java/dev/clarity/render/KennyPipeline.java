package dev.clarity.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import dev.clarity.compat.RenderAccess;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

public final class KennyPipeline {
    private static RenderType occluded;
    private static RenderType walls;
    private static RenderType depth;

    private KennyPipeline() {}

    private static RenderType make(String string, Optional<DepthStencilState> optional, boolean bl) {
        Builder builder1 = RenderPipeline.builder(new Snippet[] {RenderAccess.FILLED});
        String string1 = String.valueOf(string);
        Builder builder =
                builder1.withLocation(Identifier.parse("clarity:pipeline/" + string1))
                        .withDepthStencilState(optional)
                        .withCull(true);
        if (!bl) {
            builder.withColorTargetState(
                    new ColorTargetState(new BlendFunction(BlendFactor.ZERO, BlendFactor.ONE)));
        }

        RenderPipeline renderPipeline = builder.build();
        String string2 = String.valueOf(string);
        return RenderAccess.renderType(
                "clarity:" + string2,
                RenderSetup.nonOitBuilder(renderPipeline)
                        .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
                        .createRenderSetup());
    }

    public static RenderType occluded() {
        if (occluded == null) {
            occluded =
                    make(
                            "kenny",
                            Optional.of(
                                    new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false)),
                            true);
        }

        return occluded;
    }

    public static RenderType depth() {
        if (depth == null) {
            depth =
                    make(
                            "kenny_depth",
                            Optional.of(
                                    new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true)),
                            false);
        }

        return depth;
    }

    public static RenderType throughWalls() {
        if (walls == null) {
            walls = make("kenny_walls", Optional.empty(), true);
        }

        return walls;
    }
}
