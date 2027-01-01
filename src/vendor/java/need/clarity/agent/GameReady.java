package need.clarity.agent;

import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

final class GameReady {
    private GameReady() {}

    static void await(ClassLoader classLoader) {
        long l = System.nanoTime() + TimeUnit.SECONDS.toNanos(180L);

        try {
            while (!renderThreadStarted()
                    && ManagementFactory.getRuntimeMXBean().getUptime() < 180000L) {
                Thread.sleep(100L);
            }

            var class_ = Class.forName("net.minecraft.client.Minecraft", true, classLoader);

            Object object;
            while ((object = class_.getMethod("getInstance").invoke(null)) == null
                    && System.nanoTime() < l) {
                Thread.sleep(100L);
            }

            if (object == null) {
                return;
            }

            CountDownLatch countDownLatch = new CountDownLatch(1);
            class_.getMethod("execute", Runnable.class)
                    .invoke(object, (Runnable) countDownLatch::countDown);
            countDownLatch.await(Math.max(0L, l - System.nanoTime()), TimeUnit.NANOSECONDS);
        } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
        } catch (Throwable throwable) {
        }
    }

    static boolean rendersWithoutOpenGl(ClassLoader classLoader) {
        try {
            Object object =
                    Class.forName("com.mojang.blaze3d.systems.RenderSystem", true, classLoader).getMethod("getDevice").invoke(null);

            for (String string : new String[] {"com.mojang.renderpearl.api.device.", "com.mojang.blaze3d.systems."}) {
                try {
                    String string1 = String.valueOf(string);
                    Object object1 =
                            Class.forName(string1 + "GpuDevice", true, classLoader)
                                    .getMethod("getDeviceInfo")
                                    .invoke(object);
                    String string2 = String.valueOf(string);
                    Object object2 =
                            Class.forName(string2 + "DeviceInfo", true, classLoader)
                                    .getMethod("backendName")
                                    .invoke(object1);
                    return String.valueOf(object2).toLowerCase(Locale.ROOT).contains("vulkan");
                } catch (ClassNotFoundException | NoSuchMethodException classNotFoundException) {
                }
            }
        } catch (Throwable throwable) {
        }

        return false;
    }

    private static boolean renderThreadStarted() {
        ThreadGroup threadGroup = Thread.currentThread().getThreadGroup();

        while (threadGroup.getParent() != null) {
            threadGroup = threadGroup.getParent();
        }

        Thread[] threads = new Thread[threadGroup.activeCount() + 64];
        int i = threadGroup.enumerate(threads, true);

        for (int j = 0; j < i; j++) {
            if ("Render thread".equals(threads[j].getName())) {
                return true;
            }
        }

        return false;
    }
}
