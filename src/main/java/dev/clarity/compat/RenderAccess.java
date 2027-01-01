package dev.clarity.compat;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout.Subpass;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;

public final class RenderAccess {
    public static final Snippet MATRICES_FOG =
            RenderPipeline.builder(new Snippet[0])
                    .withBindGroupLayout(BindGroupLayouts.GLOBALS)
                    .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                    .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                    .withBindGroupLayout(BindGroupLayouts.FOG)
                    .buildSnippet();
    public static final Snippet FILLED =
            RenderPipeline.builder(new Snippet[0])
                    .withBindGroupLayout(BindGroupLayouts.GLOBALS)
                    .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                    .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
                    .withVertexShader("core/position_color")
                    .withFragmentShader("core/position_color")
                    .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                    .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
                    .withPrimitiveTopology(PrimitiveTopology.QUADS)
                    .withDepthStencilState(
                            new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
                    .withCull(false)
                    .buildSnippet();
    private static final Field PROVIDER = field(RenderSetup.class, "pipelineProvider");
    private static final Field STATE = field(RenderType.class, "state");
    private static final Method CREATE =
            method(RenderType.class, "create", String.class, RenderSetup.class);
    private static final long RETRY_NANOS = 2000000000L;
    private static final Map<RenderPipeline, Long> FAILED = new IdentityHashMap<>();

    private RenderAccess() {}

    public static RenderType renderType(String string, RenderSetup renderSetup) {
        try {
            return (RenderType) CREATE.invoke(null, string, renderSetup);
        } catch (ReflectiveOperationException reflectiveOperationException) {
            throw new IllegalStateException(reflectiveOperationException);
        }
    }

    public static RenderPipeline pipeline(RenderType renderType) {
        try {
            return pipelineOf(STATE.get(renderType));
        } catch (IllegalAccessException illegalAccessException) {
            throw new IllegalStateException(illegalAccessException);
        }
    }

    public static RenderPipeline pipelineOf(Object object) {
        try {
            return (RenderPipeline) ((Function) PROVIDER.get(object)).apply(null);
        } catch (IllegalAccessException illegalAccessException) {
            throw new IllegalStateException(illegalAccessException);
        }
    }

    public static void setPipeline(Object object, RenderPipeline renderPipeline)
            throws ReflectiveOperationException {
        Function<Object, RenderPipeline> function = (Function) PROVIDER.get(object);
        Function function1 =
                object1 ->
                        object1 == null ? renderPipeline : (RenderPipeline) function.apply(object1);
        PROVIDER.set(object, function1);
    }

    public static CompiledRenderPipeline compiled(RenderPipeline renderPipeline) {
        return compiled(renderPipeline, RenderPassLayouts.COLOR_DEPTH.subpass(0));
    }

    public static CompiledRenderPipeline compiled(RenderPipeline renderPipeline, Subpass subpass) {
        Long long_ = (Long) FAILED.get(renderPipeline);
        if (long_ != null && System.nanoTime() - long_ < 0L) {
            return null;
        }

        CompiledRenderPipeline compiledRenderPipeline =
                RenderSystem.getCompiledPipelineNullable(renderPipeline, subpass);
        if (compiledRenderPipeline == null) {
            FAILED.put(renderPipeline, System.nanoTime() + 2000000000L);
        } else if (long_ != null) {
            FAILED.remove(renderPipeline);
        }

        return compiledRenderPipeline;
    }

    public static boolean ready(RenderType renderType) {
        return compiled(pipeline(renderType)) != null;
    }

    public static boolean orderIndependent() {
        return (Boolean) Minecraft.getInstance().options.improvedTransparency().get();
    }

    public static RenderType blendedType(String string, RenderSetup renderSetup)
            throws ReflectiveOperationException {
        RenderType renderType = renderType(string, renderSetup);
        if (orderIndependent()) {
            field(RenderType.class, "hasBlending").setBoolean(renderType, false);
        }

        return renderType;
    }

    private static Field field(Class class_, String string) {
        try {
            Field field = class_.getDeclaredField(string);
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException reflectiveOperationException) {
            throw new IllegalStateException(reflectiveOperationException);
        }
    }

    private static Method method(Class owner, String string, Class... parameterTypes) {
        try {
            Method method = owner.getDeclaredMethod(string, parameterTypes);
            method.setAccessible(true);
            return method;
        } catch (ReflectiveOperationException reflectiveOperationException) {
            throw new IllegalStateException(reflectiveOperationException);
        }
    }
}
