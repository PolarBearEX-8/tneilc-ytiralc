package dev.clarity.compat;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.systems.RenderSystem;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;
import dev.clarity.render.sky.SkyShaderRenderer;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import org.joml.Matrix4d;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

public final class Depth {
    public static final int NEARER_OR_EQUAL = 518;
    private static final double WALL_SHIFT = 0.06556511F;
    private static final Matrix4f levelProjection = new Matrix4f();
    private static final Matrix4d projection = new Matrix4d();
    private static final Matrix4d shift = new Matrix4d();

    private Depth() {}

    public static boolean zeroToOne() {
        return RenderSystem.getDevice().getDeviceInfo().isZZeroToOne();
    }

    public static Matrix4f classic(Matrix4f matrix4f) {
        if (zeroToOne()) {
            matrix4f.m02(matrix4f.m03() - 2.0F * matrix4f.m02());
            matrix4f.m12(matrix4f.m13() - 2.0F * matrix4f.m12());
            matrix4f.m22(matrix4f.m23() - 2.0F * matrix4f.m22());
            matrix4f.m32(matrix4f.m33() - 2.0F * matrix4f.m32());
        } else {
            matrix4f.m02(-matrix4f.m02());
            matrix4f.m12(-matrix4f.m12());
            matrix4f.m22(-matrix4f.m22());
            matrix4f.m32(-matrix4f.m32());
        }

        return matrix4f;
    }

    public static void handRange() {
        GL11.glDepthRange(0.98, 1.0);
    }

    public static void fullRange() {
        GL11.glDepthRange(0.0, 1.0);
    }

    public static LayeringTransform overWalls(LayeringTransform layeringTransform) {
        Consumer<Matrix4f> consumer = layeringTransform == null ? null : layeringTransform.getModifier();
        return new LayeringTransform(
                "clarity_over_walls",
                matrix4f -> {
                    if (consumer != null) {
                        consumer.accept(matrix4f);
                    }

                    pullForward(matrix4f);
                });
    }

    private static void pullForward(Matrix4f matrix4f) {
        if (RenderSystem.getProjectionType() == ProjectionType.PERSPECTIVE) {
            if (SkyShaderRenderer.levelProjection(levelProjection)) {
                projection.set(levelProjection);
                projection.invert(shift);
                if (shift.isFinite()) {
                    shift.mul(new Matrix4d().m32(zeroToOne() ? 0.06556511F : 0.13113022F))
                            .mul(projection)
                            .mul(new Matrix4d(matrix4f));
                    matrix4f.set(shift);
                }
            }
        }
    }
}
