package dev.clarity.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import dev.clarity.compat.Depth;
import dev.clarity.compat.RenderAccess;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import sun.misc.Unsafe;

public final class ThroughWalls {
    private static final Map<RenderType, RenderType> CACHE = new ConcurrentHashMap<>();
    private static final Map<RenderType, Boolean> CONVERTED = new ConcurrentHashMap<>();
    private static final AtomicInteger COUNTER = new AtomicInteger();
    private static final Set<RenderType> FAILED_LOGGED = ConcurrentHashMap.newKeySet();
    private static final Unsafe UNSAFE = loadUnsafe();

    private ThroughWalls() {}

    private static Unsafe loadUnsafe() {
        try {
            Field field = Unsafe.class.getDeclaredField("theUnsafe");
            field.setAccessible(true);
            return (Unsafe) field.get(null);
        } catch (Throwable throwable) {
            return null;
        }
    }

    public static RenderType convert(RenderType renderType) {
        if (renderType == null) {
            return null;
        }

        if (!ChamsRenderer.isOwnType(renderType) && !CONVERTED.containsKey(renderType)) {
            RenderType renderType1 = (RenderType) CACHE.get(renderType);
            if (renderType1 != null) {
                return renderType1;
            }

            RenderType renderType2;
            try {
                renderType2 = build(renderType);
            } catch (Throwable throwable) {
                if (FAILED_LOGGED.add(renderType)) {}

                renderType2 = renderType;
            }

            CACHE.put(renderType, renderType2);
            if (renderType2 != renderType) {
                CONVERTED.put(renderType2, Boolean.TRUE);
            }

            return renderType2;
        } else {
            return renderType;
        }
    }

    private static RenderType build(RenderType renderType) throws Exception {
        if (UNSAFE == null) {
            throw new IllegalStateException("Unsafe unavailable");
        }

        Field field = findFieldOfType(renderType.getClass(), RenderSetup.class);
        if (field == null) {
            throw new IllegalStateException("RenderType has no RenderSetup field");
        }

        Object object = field.get(renderType);
        RenderPipeline renderPipeline = RenderAccess.pipelineOf(object);
        int i = COUNTER.incrementAndGet();
        Object object1 = shallowCopy(renderPipeline);
        setDepthState(object1);
        String string = String.valueOf(i);
        PipelineCopy.identify(object1, "clarity:chams_tw_" + string);
        Object object2 = shallowCopy(object);
        RenderAccess.setPipeline(object2, (RenderPipeline) object1);
        Field field1 = findFieldOfType(object2.getClass(), LayeringTransform.class);
        if (field1 == null) {
            throw new IllegalStateException("RenderSetup has no layering field");
        }

        field1.set(object2, Depth.overWalls((LayeringTransform) field1.get(object2)));
        String string1 = String.valueOf(i);
        return RenderAccess.renderType("clarity:chams_tw_" + string1, (RenderSetup) object2);
    }

    private static void setDepthState(Object object) throws Exception {
        DepthStencilState depthStencilState = ChamsRenderer.throughWallsDepthState();
        Field field = null;

        for (Class class_ = object.getClass();
                class_ != null && class_ != Object.class;
                class_ = class_.getSuperclass()) {
            for (Field field1 : class_.getDeclaredFields()) {
                if (!Modifier.isStatic(field1.getModifiers())) {
                    boolean bl = field1.getType() == DepthStencilState.class;
                    boolean bl1 =
                            field1.getType() == Optional.class
                                    && field1.getName().toLowerCase().contains("depth");
                    if (bl || bl1) {
                        field = field1;
                        break;
                    }
                }
            }

            if (field != null) {
                break;
            }
        }

        if (field == null) {
            throw new IllegalStateException("RenderPipeline has no depth state field");
        }

        field.setAccessible(true);
        if (field.getType() == Optional.class) {
            field.set(
                    object,
                    depthStencilState != null ? Optional.of(depthStencilState) : Optional.empty());
        } else {
            field.set(object, depthStencilState);
        }
    }

    private static Field findFieldOfType(Class owner, Class fieldType) {
        for (Class class_x = owner;
                class_x != null && class_x != Object.class;
                class_x = class_x.getSuperclass()) {
            for (Field field : class_x.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers())
                        && fieldType.isAssignableFrom(field.getType())) {
                    field.setAccessible(true);
                    return field;
                }
            }
        }

        return null;
    }

    private static Object shallowCopy(Object object) throws Exception {
        Object object1 = UNSAFE.allocateInstance(object.getClass());

        for (Class class_ = object.getClass();
                class_ != null && class_ != Object.class;
                class_ = class_.getSuperclass()) {
            for (Field field : class_.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers())) {
                    field.setAccessible(true);
                    field.set(object1, field.get(object));
                }
            }
        }

        return object1;
    }
}
