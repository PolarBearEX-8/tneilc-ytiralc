package dev.clarity;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import dev.clarity.event.EventPacketReceive;

public final class PerPacketEvents {
    private static final List<Consumer<EventPacketReceive>> LISTENERS = new CopyOnWriteArrayList<>();

    private PerPacketEvents() {}

    public static void register(Consumer<EventPacketReceive> consumer) {
        LISTENERS.add(consumer);
    }

    public static void unregister(Consumer<EventPacketReceive> consumer) {
        LISTENERS.remove(consumer);
    }

    public static EventPacketReceive fire(EventPacketReceive eventPacketReceive) {
        if (Unload.isUnloaded()) {
            return eventPacketReceive;
        }

        for (Consumer<EventPacketReceive> consumer : LISTENERS) {
            try {
                consumer.accept(eventPacketReceive);
            } catch (Exception exception) {
            }
        }

        return eventPacketReceive;
    }

    public static void clear() {
        LISTENERS.clear();
    }
}
