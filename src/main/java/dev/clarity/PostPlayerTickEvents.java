package dev.clarity;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class PostPlayerTickEvents {
    private static final List<Runnable> CALLBACKS = new CopyOnWriteArrayList<>();

    private PostPlayerTickEvents() {}

    public static void register(Runnable runnable) {
        if (!CALLBACKS.contains(runnable)) {
            CALLBACKS.add(runnable);
        }
    }

    public static void fire() {
        if (!Unload.isUnloaded()) {
            for (Runnable runnable : CALLBACKS) {
                try {
                    runnable.run();
                } catch (Throwable throwable) {
                }
            }
        }
    }

    public static void clear() {
        CALLBACKS.clear();
    }
}
