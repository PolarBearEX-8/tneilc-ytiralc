package dev.clarity.modules.visual;

import java.util.ArrayList;
import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import dev.clarity.Unload;
import dev.clarity.WorldRenderEvent;
import dev.clarity.modules.ModuleBase;
import dev.clarity.util.ClarityRenderUtils;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class BlockOutline extends ModuleBase {
    public static BlockOutline INSTANCE;
    private static final double GROW = 0.002;
    private double[] segs = new double[72];
    private int[] cols = new int[12];

    public BlockOutline() {
        super("Block Outline", "Visual");
        INSTANCE = this;
        WorldRenderEvent.register(this::render);
    }

    public static boolean active() {
        return INSTANCE != null && INSTANCE.isEnabled() && !Unload.isUnloaded();
    }

    private int color() {
        return !"Custom".equals(this.getSetting("Color Mode", "Theme"))
                ? ThemeColors.getAccentRgb() & 16777215
                : ThemeColors.resolveRgb(this.getSetting("Color", "#FFFFFF"), 16777215, false)
                        & 16777215;
    }

    private void render(PoseStack poseStack, float l) {
        if (active()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.level != null
                    && minecraft.player != null
                    && !minecraft.gui.hud.isHidden()) {
                if (minecraft.hitResult instanceof BlockHitResult blockHitResult
                        && blockHitResult.getType() == Type.BLOCK) {
                    BlockPos blockPos = blockHitResult.getBlockPos();
                    BlockState blockState = minecraft.level.getBlockState(blockPos);
                    if (!blockState.isAir()
                            && minecraft.level.getWorldBorder().isWithinBounds(blockPos)) {
                        VoxelShape voxelShape =
                                blockState.getShape(
                                        minecraft.level,
                                        blockPos,
                                        CollisionContext.of(
                                                (Entity)
                                                        (minecraft.getCameraEntity() != null
                                                                ? minecraft.getCameraEntity()
                                                                : minecraft.player)));
                        if (!voxelShape.isEmpty()) {
                            int i = this.color();
                            float f =
                                    Math.max(
                                            0.0F,
                                            Math.min(
                                                    0.5F,
                                                    (Float) this.getSetting("Fill Opacity", 0.12F)));
                            float g =
                                    Math.max(
                                            1.0F,
                                            Math.min(
                                                    4.0F,
                                                    (Float) this.getSetting("Line Width", 2.0F)));
                            double d = blockPos.getX();
                            double e = blockPos.getY();
                            double h = blockPos.getZ();
                            if (f > 0.004F) {
                                ArrayList<AABB> arrayList = new ArrayList<>();

                                for (AABB aABB : voxelShape.toAabbs()) {
                                    arrayList.add(aABB.move(d, e, h).inflate(0.002));
                                }

                                ClarityRenderUtils.drawFilledBoxes(
                                        poseStack,
                                        arrayList,
                                        Math.round(f * 255.0F) << 24 | i,
                                        false);
                            }

                            int[] j = new int[] {0};
                            int k = 0xFF000000 | i;
                            voxelShape.forAllEdges(
                                    (q, r, s, t, u, v) -> {
                                        int object = j[0]++;
                                        if (object >= this.cols.length) {
                                            this.segs =
                                                    Arrays.copyOf(this.segs, this.segs.length * 2);
                                            this.cols =
                                                    Arrays.copyOf(this.cols, this.cols.length * 2);
                                        }

                                        int w = object * 6;
                                        this.segs[w] = d + q;
                                        this.segs[w + 1] = e + r;
                                        this.segs[w + 2] = h + s;
                                        this.segs[w + 3] = d + t;
                                        this.segs[w + 4] = e + u;
                                        this.segs[w + 5] = h + v;
                                        this.cols[object] = k;
                                    });
                            ClarityRenderUtils.drawLineList(
                                    poseStack, this.segs, this.cols, j[0], g, false);
                        }
                    }
                }
            }
        }
    }
}
