package need.clarity.agent;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;

public final class ClarityBootstrap {
    private static final String[] OPTIMIZER_PACKET_IDS =
            new String[] {
                "crystaloptimizer:version",
                "crystaloptimizer:optout",
                "crystaloptimizer:optoutack",
                "crystaloptimizer:challenge",
                "crystaloptimizer:challengeresponse"
            };
    private static final long RELOAD_WAIT_MS = 180000L;

    private ClarityBootstrap() {}

    public static void initialize(ClassLoader classLoader) {
        try {
            tryPreClearPayloadRegistry(classLoader);
        } catch (Throwable throwable1) {
        }

        try {
            var class_xx = Class.forName("dev.clarity.Clarity", true, classLoader);

            Object object;
            try {
                Constructor constructor = class_xx.getDeclaredConstructor();
                constructor.setAccessible(true);
                object = constructor.newInstance();
            } catch (InvocationTargetException invocationTargetException1) {
                throw invocationTargetException1.getCause() != null
                        ? invocationTargetException1.getCause()
                        : invocationTargetException1;
            }

            Method method1 = class_xx.getDeclaredMethod("onInitialize");
            method1.setAccessible(true);

            try {
                method1.invoke(object);
            } catch (InvocationTargetException invocationTargetException) {
                throw invocationTargetException.getCause() != null
                        ? invocationTargetException.getCause()
                        : invocationTargetException;
            }

            try {
                var class_x = Class.forName("net.minecraft.client.Minecraft", true, classLoader);
                Object object1 = class_x.getMethod("getInstance").invoke(null);
                Object object2 = class_x.getField("gui").get(object1);
                var guiClass = Class.forName("net.minecraft.client.gui.Gui", true, classLoader);
                Object object3 = guiClass.getMethod("screen").invoke(object2);
                if (object3 != null) {
                    String string = object3.getClass().getName();
                    if (string.contains("TitleScreen")) {
                        Method method =
                                guiClass.getMethod(
                                        "setScreen",
                                        Class.forName(
                                                "net.minecraft.client.gui.screens.Screen",
                                                true,
                                                classLoader));
                        ((Executor) object1)
                                .execute(
                                        () -> {
                                            try {
                                                if (guiClass.getMethod("screen").invoke(object2)
                                                        == object3) {
                                                    method.invoke(object2, object3);
                                                }
                                            } catch (Throwable throwable3) {
                                            }
                                        });
                    }
                }
            } catch (Throwable throwable) {
            }

            scheduleSoundReload(classLoader);
        } catch (Throwable throwable2) {
            throw new IllegalStateException("Clarity could not start: " + throwable2, throwable2);
        }
    }

    private static void scheduleSoundReload(ClassLoader classLoader) {
        Thread thread =
                new Thread(
                        () -> awaitAndReload(classLoader, System.currentTimeMillis() + 180000L),
                        "resource-wait");
        thread.setDaemon(true);
        thread.start();
    }

    private static void awaitAndReload(ClassLoader classLoader, long l) {
        try {
            var class_ = Class.forName("net.minecraft.client.Minecraft", true, classLoader);
            Object object = class_.getMethod("getInstance").invoke(null);
            if (object == null) {
                return;
            }

            Method method =
                    Class.forName("dev.clarity.bridge.MiscBridge", true, classLoader)
                            .getMethod("gameLoading");
            Method method1 = class_.getMethod("execute", Runnable.class);
            AtomicBoolean atomicBoolean = new AtomicBoolean();

            while (!atomicBoolean.get()) {
                while (System.currentTimeMillis() < l && (Boolean) method.invoke(null)) {
                    Thread.sleep(100L);
                }

                CountDownLatch countDownLatch = new CountDownLatch(1);
                method1.invoke(
                        object,
                        (Runnable)
                                () -> {
                                    try {
                                        if (System.currentTimeMillis() >= l
                                                || !(Boolean) method.invoke(null)) {
                                            atomicBoolean.set(true);
                                            reloadSounds(class_, object, classLoader);
                                            return;
                                        }
                                    } catch (Throwable throwable1) {
                                        atomicBoolean.set(true);
                                        System.err.println(
                                                "[Clarity] sound reload failed: " + throwable1);
                                        return;
                                    } finally {
                                        countDownLatch.countDown();
                                    }
                                });
                countDownLatch.await();
            }
        } catch (Throwable throwable) {
            System.err.println("[Clarity] could not schedule sound reload: " + throwable);
        }
    }

    private static void reloadSounds(Class class_, Object object, ClassLoader classLoader)
            throws Exception {
        Object object1 = class_.getMethod("getResourceManager").invoke(object);
        if (object1 != null) {
            if (!Proxy.isProxyClass(object1.getClass())) {
                try {
                    var class_x =
                            Class.forName("dev.clarity.bridge.MiscBridge", true, classLoader);
                    object1 =
                            class_x.getMethod("wrapResourceManager", Object.class)
                                    .invoke(null, object1);
                } catch (Throwable throwable1) {
                }
            }

            System.out.println(
                    "[Clarity] reload: resource manager wrapped="
                            + Proxy.isProxyClass(object1.getClass())
                            + " jar="
                            + System.getProperty("clarity.resources.jar"));
            reloadListener(class_, object, "getSoundManager", object1, classLoader);

            try {
                Class.forName("dev.clarity.bridge.MiscBridge", true, classLoader)
                        .getMethod("reloadShaders", Object.class)
                        .invoke(null, object1);
            } catch (Throwable throwable) {
                System.out.println("[Clarity] reload: getShaderManager failed: " + throwable);
            }
        }
    }

    private static void reloadListener(
            Class class_, Object object, String string, Object object1, ClassLoader classLoader) {
        try {
            Object object2 = class_.getMethod(string).invoke(object);
            if (object2 == null) {
                System.out.println("[Clarity] reload: " + string + " returned null");
                return;
            }

            Method method2 = null;
            Method method = null;

            for (Class class_x = object2.getClass();
                    class_x != null && class_x != Object.class;
                    class_x = class_x.getSuperclass()) {
                for (Method method1 : class_x.getDeclaredMethods()) {
                    if (!method1.isSynthetic() && !method1.isBridge()) {
                        if (method2 == null
                                && method1.getName().equals("prepare")
                                && method1.getParameterCount() == 2) {
                            method2 = method1;
                        }

                        if (method == null
                                && method1.getName().equals("apply")
                                && method1.getParameterCount() == 3) {
                            method = method1;
                        }
                    }
                }
            }

            if (method2 == null || method == null) {
                System.out.println(
                        "[Clarity] reload: "
                                + object2.getClass().getName()
                                + " has no prepare/apply (prepare="
                                + method2
                                + ", apply="
                                + method
                                + ")");
                return;
            }

            method2.setAccessible(true);
            method.setAccessible(true);
            Object object3 = inactiveProfiler(method2.getParameterTypes()[1], classLoader);
            Object object4 = method2.invoke(object2, object1, object3);
            method.invoke(object2, object4, object1, object3);
            System.out.println(
                    "[Clarity] reload: " + object2.getClass().getSimpleName() + " reloaded");
        } catch (Throwable throwable1) {
            Throwable throwable =
                    throwable1 instanceof InvocationTargetException && throwable1.getCause() != null
                            ? throwable1.getCause()
                            : throwable1;
            System.out.println("[Clarity] reload: " + string + " failed: " + throwable);
            throwable.printStackTrace(System.out);
        }
    }

    private static Object inactiveProfiler(Class class_, ClassLoader classLoader) {
        try {
            var class_x =
                    Class.forName(
                            "net.minecraft.util.profiling.InactiveProfiler", true, classLoader);
            Object object = class_x.getField("INSTANCE").get(null);
            if (class_.isInstance(object)) {
                return object;
            }
        } catch (Throwable throwable) {
        }

        return null;
    }

    private static void tryPreClearPayloadRegistry(ClassLoader classLoader) throws Exception {
        Class class_x;
        try {
            class_x =
                    Class.forName(
                            "net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry",
                            true,
                            classLoader);
        } catch (ClassNotFoundException classNotFoundException) {
            return;
        }

        Method method = class_x.getDeclaredMethod("playC2S");
        Method method1 = class_x.getDeclaredMethod("playS2C");
        method.setAccessible(true);
        method1.setAccessible(true);
        Object object = method.invoke(null);
        Object object1 = method1.invoke(null);
        var resourceLocationClass =
                Class.forName("net.minecraft.resources.ResourceLocation", true, classLoader);
        Method method2 = findResourceLocationFactory(resourceLocationClass);

        for (Object object2 : new Object[] {object, object1}) {
            removeKeys(object2, resourceLocationClass, method2);
        }
    }

    private static Method findResourceLocationFactory(Class class_) {
        for (String string : new String[] {"parse", "of", "tryParse", "fromNamespaceAndPath"}) {
            try {
                Method method;
                if ("fromNamespaceAndPath".equals(string)) {
                    method = class_.getDeclaredMethod(string, String.class, String.class);
                } else {
                    method = class_.getDeclaredMethod(string, String.class);
                }

                method.setAccessible(true);
                return method;
            } catch (NoSuchMethodException noSuchMethodException) {
            }
        }

        throw new IllegalStateException("Cannot find ResourceLocation factory method");
    }

    private static void removeKeys(Object object, Class class_, Method method) {
        for (Class currentClass = object.getClass();
                currentClass != null && currentClass != Object.class;
                currentClass = currentClass.getSuperclass()) {
            for (Field field : currentClass.getDeclaredFields()) {
                if (Map.class.isAssignableFrom(field.getType())
                        || Set.class.isAssignableFrom(field.getType())) {
                    field.setAccessible(true);

                    try {
                        Object object1 = field.get(object);
                        if (object1 != null) {
                            for (String string : OPTIMIZER_PACKET_IDS) {
                                try {
                                    Object object2 = buildResourceLocation(method, string);
                                    if (object1 instanceof Map map) {
                                        map.remove(object2);
                                    } else if (object1 instanceof Set set) {
                                        set.remove(object2);
                                    }
                                } catch (Exception exception) {
                                }
                            }
                        }
                    } catch (Exception exception1) {
                    }
                }
            }
        }
    }

    private static Object buildResourceLocation(Method method, String string) throws Exception {
        if (method.getParameterCount() == 2) {
            String[] strings = string.split(":", 2);
            return method.invoke(null, strings[0], strings.length > 1 ? strings[1] : string);
        } else {
            return method.invoke(null, string);
        }
    }
}
