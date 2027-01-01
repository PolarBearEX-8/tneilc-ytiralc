package dev.clarity.render;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import dev.clarity.modules.visual.Chams;
import dev.clarity.render.chams.ChamsFx;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;

public final class ChamsCollector implements InvocationHandler {
    public static volatile boolean inHeldItem = false;
    private final Object delegate;
    private Object hiddenBucket;
    private static final Method ORDER = orderMethod();
    private static final Map<RenderType, ChamsCollector.Part> KINDS = new ConcurrentHashMap<>();
    private static final Map<Method, ChamsCollector.Slots> SLOTS = new ConcurrentHashMap<>();

    private ChamsCollector(Object object) {
        this.delegate = object;
    }

    private static Method orderMethod() {
        try {
            return SubmitNodeCollector.class.getMethod("order", int.class);
        } catch (Throwable throwable) {
            return null;
        }
    }

    public static SubmitNodeCollector wrap(SubmitNodeCollector submitNodeCollector) {
        if (submitNodeCollector == null || !SubmitNodeCollector.class.isInterface()) {
            return submitNodeCollector;
        }

        if (isWrapped(submitNodeCollector)) {
            return submitNodeCollector;
        }

        try {
            return (SubmitNodeCollector)
                    Proxy.newProxyInstance(
                            SubmitNodeCollector.class.getClassLoader(),
                            new Class[] {SubmitNodeCollector.class},
                            new ChamsCollector(submitNodeCollector));
        } catch (Throwable throwable) {
            return submitNodeCollector;
        }
    }

    private static boolean isWrapped(Object object) {
        return Proxy.isProxyClass(object.getClass())
                && Proxy.getInvocationHandler(object) instanceof ChamsCollector;
    }

    @Override
    public Object invoke(Object object, Method method, Object[] objects) throws Throwable {
        Chams.Ctx ctx = Chams.current();
        if (ctx != null && objects != null && !"submitCrumblingOverlay".equals(method.getName())) {
            ChamsCollector.Slots slots = slots(method);
            if (slots.rt < 0) {
                return this.forward(method, objects);
            }

            int i = slots.rt;
            if (objects[i] instanceof RenderType renderType) {
                ChamsCollector.Part part = classify(ctx, method, renderType);
                int j = slots.overlay;
                if (ctx.hidden && j >= 0 && hiddenFor(ctx, part)) {
                    this.submitCopy(
                            null,
                            method,
                            objects,
                            slots,
                            ChamsFx.Pass.HIDDEN,
                            ctx.hiddenPacked,
                            ctx);
                }

                if (ctx.outline
                        && j >= 0
                        && (part == ChamsCollector.Part.BODY
                                || part == ChamsCollector.Part.OTHER
                                || part == ChamsCollector.Part.ARMOUR && ctx.armour != 2
                                || part == ChamsCollector.Part.ITEM && ctx.items != 2)) {
                    this.submitCopy(
                            this.delegate,
                            method,
                            objects,
                            slots,
                            ChamsFx.Pass.OUTLINE,
                            ctx.outlinePacked,
                            ctx);
                }

                Object[] objects1 = objects;
                switch (part) {
                    case BODY:
                        if (j >= 0 && ChamsFx.isOwn(renderType)) {
                            objects1 = (Object[]) objects.clone();
                            objects1[j] = ctx.visiblePacked;
                            objects1[slots.light] =
                                    ChamsFx.packLight((Integer) objects[slots.light], ctx.color2);
                        }
                        break;
                    case ARMOUR:
                    case ITEM:
                        int k = part == ChamsCollector.Part.ARMOUR ? ctx.armour : ctx.items;
                        if (k == 2) {
                            return defaultValue(method.getReturnType());
                        }

                        if (k == 1 && ctx.visibleStyle >= 0 && j >= 0) {
                            RenderType renderType1 =
                                    ChamsFx.convert(renderType, ChamsFx.Pass.VISIBLE, ctx.tuning);
                            if (renderType1 != renderType) {
                                objects1 = (Object[]) objects.clone();
                                objects1[i] = renderType1;
                                objects1[j] = ctx.visiblePacked;
                                objects1[slots.light] =
                                        ChamsFx.packLight(
                                                (Integer) objects[slots.light], ctx.color2);
                            }
                        }
                        break;
                    case GLINT:
                        boolean bl = inHeldItem;
                        if ((bl ? ctx.items : ctx.armour) == 2) {
                            return defaultValue(method.getReturnType());
                        }
                }

                return this.forward(method, objects1);
            } else {
                return this.forward(method, objects);
            }
        } else {
            return this.forward(method, objects);
        }
    }

    private static ChamsCollector.Part classify(
            Chams.Ctx ctx, Method method, RenderType renderType) {
        ChamsCollector.Part part = kindOf(renderType);
        if (part == ChamsCollector.Part.BODY) {
            ctx.expectBody = false;
            return ChamsCollector.Part.BODY;
        } else if (ctx.expectBody && "submitModel".equals(method.getName())) {
            ctx.expectBody = false;
            return ChamsCollector.Part.BODY;
        } else if (part == ChamsCollector.Part.GLINT) {
            return ChamsCollector.Part.GLINT;
        } else {
            return inHeldItem ? ChamsCollector.Part.ITEM : part;
        }
    }

    private static ChamsCollector.Part kindOf(RenderType renderType) {
        ChamsCollector.Part part = (ChamsCollector.Part) KINDS.get(renderType);
        if (part != null) {
            return part;
        }

        if (ChamsFx.isOwn(renderType)) {
            part = ChamsCollector.Part.BODY;
        } else {
            String string = renderTypeNameOf(renderType).toLowerCase(Locale.ROOT);
            part =
                    string.contains("glint")
                            ? ChamsCollector.Part.GLINT
                            : (!string.contains("armor") && !string.contains("armour")
                                    ? ChamsCollector.Part.OTHER
                                    : ChamsCollector.Part.ARMOUR);
        }

        KINDS.put(renderType, part);
        return part;
    }

    private static boolean hiddenFor(Chams.Ctx ctx, ChamsCollector.Part part) {
        return switch (part) {
            case BODY, OTHER -> true;
            case ARMOUR -> ctx.armour != 2 && ctx.armourThroughWalls;
            case ITEM -> ctx.items != 2 && ctx.itemsThroughWalls;
            case GLINT -> false;
        };
    }

    private void submitCopy(
            Object object,
            Method method,
            Object[] objects,
            ChamsCollector.Slots slots,
            ChamsFx.Pass pass,
            int i,
            Chams.Ctx ctx) {
        RenderType renderType = (RenderType) objects[slots.rt];
        RenderType renderType1 = ChamsFx.convert(renderType, pass, ctx.tuning);
        if (renderType1 != renderType) {
            Object[] objects1 = (Object[]) objects.clone();
            objects1[slots.rt] = renderType1;
            objects1[slots.overlay] = i;
            objects1[slots.light] = ChamsFx.packLight((Integer) objects[slots.light], ctx.color2);
            if (slots.foil >= 0) {
                objects1[slots.foil] = noFoil(objects1[slots.foil]);
            }

            try {
                invokeOn(object != null ? object : this.hiddenBucket(), method, objects1);
            } catch (Throwable throwable) {
            }
        }
    }

    private Object hiddenBucket() {
        Object object = this.hiddenBucket;
        if (object != null) {
            return object;
        }

        try {
            object = ORDER != null ? ORDER.invoke(this.delegate, -1) : null;
        } catch (Throwable throwable) {
            object = null;
        }

        if (object == null) {
            object = this.delegate;
        }

        this.hiddenBucket = object;
        return object;
    }

    private Object forward(Method method, Object[] objects) throws Throwable {
        Object object;
        try {
            object = method.invoke(this.delegate, objects);
        } catch (InvocationTargetException invocationTargetException) {
            throw invocationTargetException.getCause() != null
                    ? invocationTargetException.getCause()
                    : invocationTargetException;
        }

        if (object != null && !isWrapped(object) && "order".equals(method.getName())) {
            var class_ = method.getReturnType();
            if (class_.isInterface() && class_ != Object.class) {
                try {
                    return Proxy.newProxyInstance(
                            class_.getClassLoader(),
                            new Class[] {class_},
                            new ChamsCollector(object));
                } catch (Throwable throwable) {
                }
            }
        }

        return object;
    }

    private static void invokeOn(Object object, Method method, Object[] objects) throws Throwable {
        try {
            method.invoke(object, objects);
        } catch (IllegalArgumentException illegalArgumentException) {
            for (Class class_x = object.getClass();
                    class_x != null;
                    class_x = class_x.getSuperclass()) {
                for (Class<?> interfaceType : class_x.getInterfaces()) {
                    try {
                        Method method1 =
                                interfaceType.getMethod(method.getName(), method.getParameterTypes());
                        method1.invoke(object, objects);
                        return;
                    } catch (NoSuchMethodException noSuchMethodException) {
                    }
                }
            }
        } catch (InvocationTargetException invocationTargetException) {
            throw invocationTargetException.getCause() != null
                    ? invocationTargetException.getCause()
                    : invocationTargetException;
        }
    }

    private static ChamsCollector.Slots slots(Method method) {
        ChamsCollector.Slots slots = (ChamsCollector.Slots) SLOTS.get(method);
        if (slots != null) {
            return slots;
        }

        Class[] class_ = method.getParameterTypes();
        int i = -1;
        int j = -1;
        int k = -1;
        int l = -1;
        int m = 0;

        for (int n = 0; n < class_.length; n++) {
            if (i < 0 && RenderType.class.isAssignableFrom(class_[n])) {
                i = n;
            } else if (class_[n] == int.class) {
                if (++m == 1) {
                    j = n;
                } else if (m == 2) {
                    k = n;
                }
            } else if (class_[n].isEnum()
                    && class_[n].getSimpleName().toLowerCase(Locale.ROOT).contains("foil")) {
                l = n;
            }
        }

        slots = new ChamsCollector.Slots(i, j, k, l);
        SLOTS.put(method, slots);
        return slots;
    }

    private static Object noFoil(Object object) {
        if (object instanceof Enum enum_) {
            try {
                return Enum.valueOf(enum_.getDeclaringClass(), "NONE");
            } catch (Throwable throwable) {
                return object;
            }
        } else {
            return object;
        }
    }

    public static String renderTypeNameOf(RenderType renderType) {
        try {
            return renderTypeName(renderType);
        } catch (Throwable throwable) {
            return String.valueOf(renderType);
        }
    }

    private static String renderTypeName(RenderType renderType) throws IllegalAccessException {
        for (Class class_ = renderType.getClass();
                class_ != null && class_ != Object.class;
                class_ = class_.getSuperclass()) {
            for (Field field : class_.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers())
                        && field.getType() == String.class
                        && field.getName().equalsIgnoreCase("name")) {
                    field.setAccessible(true);
                    Object object = field.get(renderType);
                    if (object != null) {
                        return (String) object;
                    }
                }
            }
        }

        return String.valueOf(renderType);
    }

    private static Object defaultValue(Class class_) {
        if (!class_.isPrimitive() || class_ == void.class) {
            return null;
        } else if (class_ == boolean.class) {
            return false;
        } else if (class_ == char.class) {
            return '\u0000';
        } else if (class_ == byte.class) {
            return (byte) 0;
        } else if (class_ == short.class) {
            return (short) 0;
        } else if (class_ == int.class) {
            return 0;
        } else if (class_ == long.class) {
            return 0L;
        } else {
            return class_ == float.class ? 0.0F : 0.0;
        }
    }

    private enum Part {
        BODY,
        ARMOUR,
        ITEM,
        GLINT,
        OTHER;

        private static ChamsCollector.Part[] $values() {
            return new ChamsCollector.Part[] {BODY, ARMOUR, ITEM, GLINT, OTHER};
        }

    }

    private record Slots(int rt, int light, int overlay, int foil) {}
}
