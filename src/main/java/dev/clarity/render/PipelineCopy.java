package dev.clarity.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout.UniformDescription;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.resources.Identifier;
import sun.misc.Unsafe;

public final class PipelineCopy {
    private static final Unsafe UNSAFE = unsafe();

    private PipelineCopy() {}

    public static boolean available() {
        return UNSAFE != null;
    }

    public static Field fieldOfType(Class owner, Class fieldType) {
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

        String string2 = fieldType.getSimpleName();
        String string1 = String.valueOf(owner.getSimpleName());
        String string = String.valueOf(string2);
        throw new IllegalStateException("no " + string + " field in " + string1);
    }

    public static List<Field> fieldsOfType(Class owner, Class fieldType) {
        ArrayList<Field> arrayList = new ArrayList<>();

        for (Class class_x = owner;
                class_x != null && class_x != Object.class;
                class_x = class_x.getSuperclass()) {
            for (Field field : class_x.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers()) && field.getType() == fieldType) {
                    field.setAccessible(true);
                    arrayList.add(field);
                }
            }
        }

        return arrayList;
    }

    public static Object shallowCopy(Object object) throws Exception {
        if (UNSAFE == null) {
            throw new IllegalStateException("no Unsafe");
        }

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

    public static boolean addGlobals(Object object) {
        try {
            if (!declares(object, "Globals")) {
                addLayout(object, BindGroupLayouts.GLOBALS);
            }

            return true;
        } catch (Throwable throwable) {
            return false;
        }
    }

    private static boolean declares(Object object, String string) {
        for (BindGroupLayout bindGroupLayout : ((RenderPipeline) object).getBindGroupLayouts()) {
            for (UniformDescription uniformDescription : bindGroupLayout.uniforms()) {
                if (string.equals(uniformDescription.name())) {
                    return true;
                }
            }
        }

        return false;
    }

    public static void addSampler(Object object, String string) throws Exception {
        if (!declares(object, string)) {
            addLayout(
                    object,
                    BindGroupLayout.builder()
                            .withUniform(string, UniformType.COMBINED_IMAGE_SAMPLER)
                            .build());
        }
    }

    private static void addLayout(Object object, BindGroupLayout bindGroupLayout) throws Exception {
        ArrayList<BindGroupLayout> arrayList = new ArrayList<>(((RenderPipeline) object).getBindGroupLayouts());
        arrayList.add(bindGroupLayout);
        listField(object, "bindGroupLayouts").set(object, List.copyOf(arrayList));
    }

    public static void identify(Object object, String string) throws Exception {
        field("location").set(object, Identifier.parse(string));
    }

    public static void setShaders(Object object, Identifier identifier) throws Exception {
        field("shaders")
                .set(
                        object,
                        Map.of(ShaderType.VERTEX, identifier, ShaderType.FRAGMENT, identifier));
    }

    private static Field field(String string) throws NoSuchFieldException {
        Field field = RenderPipeline.class.getDeclaredField(string);
        field.setAccessible(true);
        return field;
    }

    public static void setColorTarget(Object object, BlendFunction blendFunction) throws Exception {
        ArrayList arrayList = new ArrayList<>(((RenderPipeline) object).getColorTargetStates());
        arrayList.replaceAll(
                colorTargetState ->
                        colorTargetState == null
                                ? null
                                : new ColorTargetState(Optional.of(blendFunction), 15));
        listField(object, "colorTargetStates").set(object, Collections.unmodifiableList(arrayList));
    }

    private static Field listField(Object object, String string) {
        for (Class class_ = object.getClass();
                class_ != null && class_ != Object.class;
                class_ = class_.getSuperclass()) {
            for (Field field : class_.getDeclaredFields()) {
                if (field.getName().equals(string) && field.getType() == List.class) {
                    field.setAccessible(true);
                    return field;
                }
            }
        }

        String string2 = String.valueOf(object.getClass().getSimpleName());
        String string1 = String.valueOf(string);
        throw new IllegalStateException("no " + string1 + " list in " + string2);
    }

    private static Unsafe unsafe() {
        try {
            Field field = Unsafe.class.getDeclaredField("theUnsafe");
            field.setAccessible(true);
            return (Unsafe) field.get(null);
        } catch (Throwable throwable) {
            return null;
        }
    }
}
