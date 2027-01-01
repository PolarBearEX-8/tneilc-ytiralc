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

public final class ArmorCollector implements InvocationHandler {
    private final Object delegate;
    private final int material;
    private final int argb;
    private static final Map<RenderType, Boolean> ARMOUR = new ConcurrentHashMap<>();

    private ArmorCollector(Object object, int i, int j) {
        this.delegate = object;
        this.material = i;
        this.argb = j;
    }

    public static SubmitNodeCollector wrap(SubmitNodeCollector submitNodeCollector, int i, int j) {
        if (submitNodeCollector != null && i >= 0 && SubmitNodeCollector.class.isInterface()) {
            try {
                return (SubmitNodeCollector)
                        Proxy.newProxyInstance(
                                SubmitNodeCollector.class.getClassLoader(),
                                new Class[] {SubmitNodeCollector.class},
                                new ArmorCollector(submitNodeCollector, i, j));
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
            label66:
            for (int i = 0; i < objects.length; i++) {
                if (objects[i] instanceof RenderType renderType && isArmour(renderType)) {
                    RenderType renderType1 = ArmorFx.convert(renderType, this.material);
                    if (renderType1 != renderType) {
                        objects1 = (Object[]) objects.clone();
                        objects1[i] = renderType1;

                        for (int j = i + 1; j < objects1.length; j++) {
                            if (objects1[j] instanceof Integer integer && integer >>> 24 == 255) {
                                objects1[j] = this.argb;
                                break label66;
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
                        new ArmorCollector(object, this.material, this.argb));
            } catch (Throwable throwable) {
            }
        }

        return object;
    }

    private static boolean isArmour(RenderType renderType) {
        Boolean boolean_ = (Boolean) ARMOUR.get(renderType);
        if (boolean_ != null) {
            return boolean_;
        }

        String string = ChamsCollector.renderTypeNameOf(renderType).toLowerCase(Locale.ROOT);
        boolean bl =
                (string.contains("armor") || string.contains("armour"))
                        && !string.contains("glint")
                        && !ArmorFx.isOwn(renderType)
                        && !ArmorFx.isTranslucentCopy(renderType);
        ARMOUR.put(renderType, bl);
        return bl;
    }
}
