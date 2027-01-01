package dev.clarity.render.chams;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import dev.clarity.compat.RenderAccess;
import dev.clarity.render.PipelineCopy;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

public final class ChamsFx {
    public static final int SKIN = 0;
    public static final int FLAT = 1;
    public static final int SHADED = 2;
    public static final int RIM = 3;
    public static final int HOLOGRAM = 4;
    public static final int TINT = 5;
    public static final int CHROME = 6;
    public static final int GALAXY = 7;
    public static final int LAVA = 8;
    public static final int ECLIPSE = 9;
    public static final int AURORA = 10;
    public static final int WRAITH = 11;
    public static final int VOID = 12;
    private static final Identifier SHADER = Identifier.parse("clarity:core/chams");
    private static final AtomicInteger COUNTER = new AtomicInteger();
    private static final Map<ChamsFx.Key, RenderType> TYPES = new ConcurrentHashMap<>();
    private static final Map<ChamsFx.Key, Optional<RenderPipeline>> PIPES = new ConcurrentHashMap<>();
    private static final Map<RenderType, RenderType> BASE = new ConcurrentHashMap<>();
    private static volatile ChamsFx.Tuning lastTuning;
    private static boolean orderIndependent;
    private static final ThreadLocal PROBE = ThreadLocal.withInitial(ChamsFx.Key::new);

    private ChamsFx() {}

    public static boolean isOwn(RenderType renderType) {
        return renderType != null && BASE.containsKey(renderType);
    }

    public static RenderType baseOf(RenderType renderType) {
        RenderType renderType1 = renderType == null ? null : (RenderType) BASE.get(renderType);
        return renderType1 != null ? renderType1 : renderType;
    }

    public static RenderType convert(
            RenderType renderType, ChamsFx.Pass pass, ChamsFx.Tuning tuning) {
        if (renderType != null && tuning != null) {
            RenderType renderType1 = baseOf(renderType);
            if (tuning != lastTuning) {
                tuning = retune(tuning);
            }

            if (orderIndependent != RenderAccess.orderIndependent()) {
                orderIndependent = !orderIndependent;
                TYPES.clear();
            }

            ChamsFx.Key key = ((ChamsFx.Key) PROBE.get()).set(renderType1, pass, tuning);
            RenderType renderType2 = (RenderType) TYPES.get(key);
            if (renderType2 != null) {
                return renderType2 != renderType1 && RenderAccess.ready(renderType2)
                        ? renderType2
                        : renderType;
            }

            try {
                renderType2 = build(renderType1, pass, tuning);
            } catch (Throwable throwable) {
                renderType2 = renderType1;
            }

            TYPES.put(new ChamsFx.Key().set(renderType1, pass, tuning), renderType2);
            if (renderType2 != renderType1) {
                BASE.put(renderType2, renderType1);
            }

            return renderType2 != renderType1 && RenderAccess.ready(renderType2)
                    ? renderType2
                    : renderType;
        } else {
            return renderType;
        }
    }

    private static synchronized ChamsFx.Tuning retune(ChamsFx.Tuning tuning) {
        ChamsFx.Tuning tuning1 = lastTuning;
        if (tuning1 != null && tuning1.equals(tuning)) {
            return tuning1;
        }

        lastTuning = tuning;
        if (tuning1 != null) {
            TYPES.clear();
            PIPES.clear();
        }

        return tuning;
    }

    public static int pack(int i, int j, ChamsFx.Pass pass, float f) {
        int k = i >> 16 & 0xFF;
        int l = i >> 8 & 0xFF;
        int m = i & 0xFF;
        int n = i >>> 24 & 0xFF;
        int o = (k * 31 + 127) / 255 << 11 | (l * 63 + 127) / 255 << 5 | (m * 31 + 127) / 255;
        int p = Math.round(Math.max(0.0F, Math.min(1.0F, f)) * 7.0F);
        int q =
                (n * 127 + 127) / 255
                        | Math.max(0, Math.min(15, j)) << 7
                        | pass.ordinal() << 11
                        | p << 13;
        return q << 16 | o & 65535;
    }

    public static int packLight(int i, int j) {
        int k = j >> 16 & 0xFF;
        int l = j >> 8 & 0xFF;
        int m = j & 0xFF;
        int n = k & 15 | k >> 4 << 8 | l >> 4 << 12;
        int o = l & 15 | m << 8;
        return i & 15728880 | o << 16 | n;
    }

    private static RenderType build(RenderType renderType, ChamsFx.Pass pass, ChamsFx.Tuning tuning)
            throws Exception {
        if (!PipelineCopy.available()) {
            return renderType;
        }

        Field field = PipelineCopy.fieldOfType(renderType.getClass(), RenderSetup.class);
        Object object = field.get(renderType);
        RenderPipeline renderPipeline = RenderAccess.pipelineOf(object);
        if (renderPipeline != null && entityFormat(renderPipeline)) {
            Optional<RenderPipeline> optional =
                    PIPES.computeIfAbsent(
                            new ChamsFx.Key().set(renderPipeline, pass, tuning),
                            key -> {
                                try {
                                    return Optional.ofNullable(
                                            buildPipeline(renderPipeline, pass, tuning));
                                } catch (Throwable throwable) {
                                    return Optional.empty();
                                }
                            });
            if (optional.isEmpty()) {
                return renderType;
            }

            Object object1 = PipelineCopy.shallowCopy(object);
            RenderAccess.setPipeline(object1, (RenderPipeline) optional.get());
            Field field1 = RenderSetup.class.getDeclaredField("useLightmap");
            field1.setAccessible(true);
            field1.setBoolean(object1, true);
            String string = String.valueOf(COUNTER.incrementAndGet());
            return RenderAccess.blendedType("clarity:chams_" + string, (RenderSetup) object1);
        } else {
            return renderType;
        }
    }

    private static boolean entityFormat(RenderPipeline renderPipeline) {
        return renderPipeline.getVertexFormatBinding(0) == DefaultVertexFormat.ENTITY;
    }

    private static RenderPipeline buildPipeline(
            RenderPipeline renderPipeline, ChamsFx.Pass pass, ChamsFx.Tuning tuning)
            throws Exception {
        Object object = PipelineCopy.shallowCopy(renderPipeline);
        if (!PipelineCopy.addGlobals(object)) {
            return null;
        }

        String string2 = pass.name().toLowerCase(Locale.ROOT);
        String string1 = String.valueOf(COUNTER.incrementAndGet());
        String string = String.valueOf(string2);
        PipelineCopy.identify(object, "clarity:pipeline/chams_" + string + "_" + string1);
        PipelineCopy.setShaders(object, SHADER);
        PipelineCopy.addSampler(object, "Sampler0");
        PipelineCopy.addSampler(object, "Sampler2");
        PipelineCopy.setColorTarget(object, BlendFunction.TRANSLUCENT);
        switch (pass) {
            case HIDDEN:
                DepthStencilState depthStencilState = depthState(CompareOp.LESS_THAN, false);
                if (depthStencilState == null) {
                    return null;
                }

                setDepth(object, depthStencilState);
                break;
            case OUTLINE:
                setDepth(object, DepthStencilState.DEFAULT);
        }

        setCull(object, pass != ChamsFx.Pass.OUTLINE);
        setDefines(object, tuning);
        return (RenderPipeline) object;
    }

    private static void setDepth(Object object, DepthStencilState depthStencilState)
            throws Exception {
        if (depthStencilState != null) {
            for (Class class_ = object.getClass();
                    class_ != null && class_ != Object.class;
                    class_ = class_.getSuperclass()) {
                for (Field field : class_.getDeclaredFields()) {
                    if (!Modifier.isStatic(field.getModifiers())) {
                        if (field.getType() == DepthStencilState.class) {
                            field.setAccessible(true);
                            field.set(object, depthStencilState);
                            return;
                        }

                        if (field.getType() == Optional.class
                                && field.getName().toLowerCase(Locale.ROOT).contains("depth")) {
                            field.setAccessible(true);
                            field.set(object, Optional.of(depthStencilState));
                            return;
                        }
                    }
                }
            }
        }
    }

    private static void setCull(Object object, boolean bl) {
        try {
            for (Field field : PipelineCopy.fieldsOfType(object.getClass(), boolean.class)) {
                if (field.getName().equalsIgnoreCase("cull")) {
                    field.setBoolean(object, bl);
                    return;
                }
            }
        } catch (Throwable throwable) {
        }
    }

    private static DepthStencilState depthState(CompareOp compareOp, boolean bl) {
        try {
            var constructor =
                    DepthStencilState.class.getDeclaredConstructor(
                            CompareOp.class, boolean.class, float.class, float.class);
            constructor.setAccessible(true);
            return (DepthStencilState) constructor.newInstance(compareOp, bl, 0.0F, 0.0F);
        } catch (Throwable throwable) {
            return null;
        }
    }

    private static void setDefines(Object object, ChamsFx.Tuning tuning) {
        try {
            Builder builder =
                    RenderPipeline.builder(new Snippet[0])
                            .withLocation("clarity/chams_defines")
                            .withVertexShader("clarity:core/chams")
                            .withFragmentShader("clarity:core/chams")
                            .withVertexBinding(0, DefaultVertexFormat.ENTITY)
                            .withPrimitiveTopology(PrimitiveTopology.QUADS);
            Method method = builder.getClass().getMethod("withShaderDefine", String.class, float.class);
            Method method1 = builder.getClass().getMethod("withShaderDefine", String.class, int.class);
            method.invoke(builder, "CH_RIM", tuning.rim());
            method.invoke(builder, "CH_SKIN", tuning.skin());
            method.invoke(builder, "CH_BRIGHT", tuning.bright());
            method.invoke(builder, "CH_SAT", tuning.sat());
            method.invoke(builder, "CH_SPEED", tuning.speed());
            method.invoke(builder, "CH_OUTLINE_PX", tuning.outlinePx());
            method1.invoke(builder, "CH_FULLBRIGHT", tuning.fullbright() ? 1 : 0);
            RenderPipeline renderPipeline = builder.build();

            for (Class class_ = renderPipeline.getClass();
                    class_ != null && class_ != Object.class;
                    class_ = class_.getSuperclass()) {
                for (Field field : class_.getDeclaredFields()) {
                    if (!Modifier.isStatic(field.getModifiers())
                            && field.getType().getSimpleName().contains("ShaderDefines")) {
                        field.setAccessible(true);
                        Object object1 = field.get(renderPipeline);
                        Field field1 = PipelineCopy.fieldOfType(object.getClass(), field.getType());
                        field1.set(object, object1);
                        return;
                    }
                }
            }
        } catch (Throwable throwable) {
        }
    }

    private static final class Key {
        Object obj;
        ChamsFx.Pass pass;
        ChamsFx.Tuning tuning;
        int hash;

        ChamsFx.Key set(Object object, ChamsFx.Pass pass, ChamsFx.Tuning tuning) {
            this.obj = object;
            this.pass = pass;
            this.tuning = tuning;
            this.hash =
                    (System.identityHashCode(object) * 31 + pass.ordinal()) * 31
                            + System.identityHashCode(tuning);
            return this;
        }

        @Override
        public int hashCode() {
            return this.hash;
        }

        @Override
        public boolean equals(Object object) {
            return object instanceof ChamsFx.Key key1
                    && key1.obj == this.obj
                    && key1.pass == this.pass
                    && key1.tuning == this.tuning;
        }
    }

    public enum Pass {
        VISIBLE,
        HIDDEN,
        OUTLINE;

        private static ChamsFx.Pass[] $values() {
            return new ChamsFx.Pass[] {VISIBLE, HIDDEN, OUTLINE};
        }

    }

    public record Tuning(
            float rim,
            float skin,
            float bright,
            float sat,
            boolean fullbright,
            float speed,
            float outlinePx) {}
}
