package dev.clarity.render.armor;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.textures.FilterMode;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import dev.clarity.compat.RenderAccess;
import dev.clarity.render.EnvProbe;
import dev.clarity.render.PipelineCopy;
import net.minecraft.client.renderer.ShaderDefines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;

public final class ArmorFx {
    public static final String[] MATERIALS =
            new String[] {
                "Glass", "Crystal", "Hologram", "Molten", "Void", "Chrome", "Neon Wire", "Frost"
            };
    private static final String[] FILES =
            new String[] {
                "glass", "crystal", "hologram", "molten", "void", "chrome", "neon", "frost"
            };
    public static final int[] NATURAL =
            new int[] {
                12576511, 11566335, 5042943, 16738842, 10112511, 14214399, 3407769, 12774399
            };
    private static final Map<Long, RenderType> CACHE = new ConcurrentHashMap<>();
    private static final Map<RenderType, Integer> OWN = new ConcurrentHashMap<>();
    private static final AtomicInteger COUNTER = new AtomicInteger();
    private static boolean orderIndependent;
    private static final Map<RenderType, RenderType> TRANSLUCENT = new ConcurrentHashMap<>();
    private static final Map<RenderType, Boolean> TRANSLUCENT_OWN = new ConcurrentHashMap<>();
    public static final int CHROME = 5;

    private ArmorFx() {}

    public static int material(String string) {
        if (string != null) {
            for (int i = 0; i < MATERIALS.length; i++) {
                if (MATERIALS[i].equalsIgnoreCase(string)) {
                    return i;
                }
            }
        }

        return -1;
    }

    public static boolean isOwn(RenderType renderType) {
        return OWN.containsKey(renderType);
    }

    public static RenderType convert(RenderType renderType, int i) {
        if (renderType != null && i >= 0 && !isOwn(renderType)) {
            followTransparency();
            long l = (long) System.identityHashCode(renderType) << 8 | i;
            RenderType renderType1 = (RenderType) CACHE.get(l);
            if (renderType1 != null) {
                return renderType1 != renderType && !RenderAccess.ready(renderType1)
                        ? renderType
                        : renderType1;
            }

            RenderType renderType2;
            try {
                renderType2 = build(renderType, i);
            } catch (Throwable throwable) {
                renderType2 = renderType;
            }

            CACHE.put(l, renderType2);
            if (renderType2 != renderType) {
                OWN.put(renderType2, i);
            }

            return renderType2 != renderType && !RenderAccess.ready(renderType2)
                    ? renderType
                    : renderType2;
        } else {
            return renderType;
        }
    }

    private static void followTransparency() {
        if (orderIndependent != RenderAccess.orderIndependent()) {
            orderIndependent = !orderIndependent;
            CACHE.clear();
            TRANSLUCENT.clear();
        }
    }

    public static boolean isTranslucentCopy(RenderType renderType) {
        return TRANSLUCENT_OWN.containsKey(renderType);
    }

    public static RenderType translucent(RenderType renderType) {
        if (renderType != null && !isOwn(renderType) && !isTranslucentCopy(renderType)) {
            followTransparency();
            RenderType renderType1 = (RenderType) TRANSLUCENT.get(renderType);
            if (renderType1 != null) {
                return renderType1;
            }

            RenderType renderType2;
            try {
                renderType2 = buildTranslucent(renderType);
            } catch (Throwable throwable) {
                renderType2 = renderType;
            }

            TRANSLUCENT.put(renderType, renderType2);
            if (renderType2 != renderType) {
                TRANSLUCENT_OWN.put(renderType2, Boolean.TRUE);
            }

            return renderType2;
        } else {
            return renderType;
        }
    }

    private static RenderType buildTranslucent(RenderType renderType) throws Exception {
        Field field = PipelineCopy.fieldOfType(renderType.getClass(), RenderSetup.class);
        Object object = field.get(renderType);
        Object object1 = PipelineCopy.shallowCopy(RenderAccess.pipelineOf(object));
        int i = COUNTER.incrementAndGet();
        String string = String.valueOf(i);
        PipelineCopy.identify(object1, "clarity:pipeline/armor_view_" + string);
        PipelineCopy.setColorTarget(object1, BlendFunction.TRANSLUCENT);
        Object object2 = PipelineCopy.shallowCopy(object);
        RenderAccess.setPipeline(object2, (RenderPipeline) object1);
        String string1 = String.valueOf(i);
        return RenderAccess.blendedType("clarity:armor_view_" + string1, (RenderSetup) object2);
    }

    private static void bindProbe(Object object, Object object1) throws Exception {
        Field field = PipelineCopy.fieldOfType(object1.getClass(), Map.class);
        Field field1 = PipelineCopy.fieldOfType(object.getClass(), ShaderDefines.class);
        String string = String.valueOf(RenderSetup.class.getName());
        var class_ = Class.forName(string + "$TextureBinding");
        Constructor constructor = class_.getDeclaredConstructor(Identifier.class, Supplier.class);
        constructor.setAccessible(true);
        Supplier supplier =
                () -> RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR, true);
        Object object2 = constructor.newInstance(EnvProbe.ID, supplier);
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>((Map) field.get(object1));
        linkedHashMap.put("ClarityEnv", object2);
        ShaderDefines shaderDefines = (ShaderDefines) field1.get(object);
        HashSet<String> hashSet = new HashSet<>(shaderDefines.flags());
        hashSet.add("CLARITY_ENV");
        PipelineCopy.addSampler(object, "ClarityEnv");
        field.set(object1, linkedHashMap);
        field1.set(object, new ShaderDefines(shaderDefines.values(), hashSet));
    }

    private static RenderType build(RenderType renderType, int i) throws Exception {
        Field field = PipelineCopy.fieldOfType(renderType.getClass(), RenderSetup.class);
        Object object = field.get(renderType);
        RenderPipeline renderPipeline = RenderAccess.pipelineOf(object);
        Object object1 = PipelineCopy.shallowCopy(renderPipeline);
        int j = COUNTER.incrementAndGet();
        boolean bl = PipelineCopy.addGlobals(object1);
        String string4 = FILES[i];
        String string1 = String.valueOf(bl ? "" : "_s");
        String string = String.valueOf(string4);
        Identifier identifier = Identifier.parse("clarity:core/armor_" + string + string1);
        String string2 = String.valueOf(j);
        PipelineCopy.identify(object1, "clarity:pipeline/armor_fx_" + string2);
        PipelineCopy.setShaders(object1, identifier);
        PipelineCopy.setColorTarget(object1, BlendFunction.TRANSLUCENT);
        Object object2 = PipelineCopy.shallowCopy(object);
        RenderAccess.setPipeline(object2, (RenderPipeline) object1);
        if (i == 5 && EnvProbe.ensure()) {
            bindProbe(object1, object2);
        }

        String string3 = String.valueOf(j);
        return RenderAccess.blendedType("clarity:armor_fx_" + string3, (RenderSetup) object2);
    }
}
