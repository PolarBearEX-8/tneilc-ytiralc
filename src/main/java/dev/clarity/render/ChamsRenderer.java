package dev.clarity.render;

import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import dev.clarity.render.chams.ChamsFx;
import net.minecraft.client.renderer.rendertype.RenderType;

public final class ChamsRenderer {
    private static final DepthStencilState THROUGH_WALLS_STATE =
            new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true);

    private ChamsRenderer() {}

    public static DepthStencilState throughWallsDepthState() {
        return THROUGH_WALLS_STATE;
    }

    public static boolean isOwnType(RenderType renderType) {
        return ChamsFx.isOwn(renderType);
    }

    public static void dispose() {}
}
