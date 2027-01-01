package dev.clarity.render.armor;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import dev.clarity.render.ChamsCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;

public final class ArmourViewCollector implements InvocationHandler {
    private final Object delegate;
    private final float opacity;
    private static final Map<RenderType, Integer> KIND = new ConcurrentHashMap<>();

    private ArmourViewCollector(Object object, float f) {
        this.delegate = object;
        this.opacity = f;
    }

    public static SubmitNodeCollector wrap(SubmitNodeCollector submitNodeCollector, float f) {
        if (submitNodeCollector != null && SubmitNodeCollector.class.isInterface()) {
            try {
                return (SubmitNodeCollector)
                        Proxy.newProxyInstance(
                                SubmitNodeCollector.class.getClassLoader(),
                                new Class[] {SubmitNodeCollector.class},
                                new ArmourViewCollector(submitNodeCollector, f));
            } catch (Throwable throwable) {
                return submitNodeCollector;
            }
        } else {
            return submitNodeCollector;
        }
    }

    @Override
    public Object invoke(Object object1, Method method, Object[] objects) throws Throwable {
        Object[] objects1 = objects;
        if (objects != null) {
            label80:
            for (int i = 0; i < objects.length; i++) {
                if (objects[i] instanceof RenderType renderType) {
                    int k = kind(renderType);
                    if (k != 0) {
                        if (k == 2) {
                            if (this.opacity < 0.5F) {
                                return null;
                            }
                        } else {
                            RenderType renderType1 =
                                    ArmorFx.isOwn(renderType)
                                            ? renderType
                                            : ArmorFx.translucent(renderType);
                            if (renderType1 != renderType || ArmorFx.isOwn(renderType)) {
                                objects1 = (Object[]) objects.clone();
                                objects1[i] = renderType1;

                                for (int j = i + 1; j < objects1.length; j++) {
                                    if (objects1[j] instanceof Integer integer
                                            && integer >>> 24 != 0) {
                                        int l =
                                                Math.max(
                                                        1,
                                                        Math.round(
                                                                (integer >>> 24) * this.opacity));
                                        objects1[j] = l << 24 | integer & 16777215;
                                        break label80;
                                    }
                                }
                            }
                        }
                    }
                    break;
                }
            }
        }

        Object object;
        try {
            object = method.invoke(this.delegate, objects1);
        } catch (InvocationTargetException invocationTargetException) {
            throw invocationTargetException.getCause() != null
                    ? invocationTargetException.getCause()
                    : invocationTargetException;
        }

        var class_ = method.getReturnType();
        if (object != null
                && class_.isInterface()
                && "order".equals(method.getName())
                && !Proxy.isProxyClass(object.getClass())) {
            try {
                return Proxy.newProxyInstance(
                        class_.getClassLoader(),
                        new Class[] {class_},
                        new ArmourViewCollector(object, this.opacity));
            } catch (Throwable throwable) {
            }
        }

        return object;
    }

    private static int kind(RenderType renderType) {
        Integer integer = (Integer) KIND.get(renderType);
        if (integer != null) {
            return integer;
        }

        byte b;
        if (ArmorFx.isOwn(renderType)) {
            b = 1;
        } else if (ArmorFx.isTranslucentCopy(renderType)) {
            b = 0;
        } else {
            String string = ChamsCollector.renderTypeNameOf(renderType).toLowerCase(Locale.ROOT);
            boolean bl = string.contains("armor") || string.contains("armour");
            b = (byte) (!bl ? 0 : (string.contains("glint") ? 2 : 1));
        }

        KIND.put(renderType, Integer.valueOf(b));
        return b;
    }
}
