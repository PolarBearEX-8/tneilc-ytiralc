package dev.clarity;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public final class PerAttackEvents {
    private static final List<Consumer<EventStartAttack>> LISTENERS = new CopyOnWriteArrayList<>();

    private PerAttackEvents() {}

    public static void register(Consumer<EventStartAttack> consumer) {
        LISTENERS.add(consumer);
    }

    public static void fire(EventStartAttack eventStartAttack) {
        if (!Unload.isUnloaded()) {
            for (Consumer<EventStartAttack> consumer : LISTENERS) {
                try {
                    consumer.accept(eventStartAttack);
                } catch (Exception exception) {
                }
            }
        }
    }

    public static void clear() {
        LISTENERS.clear();
    }
}
