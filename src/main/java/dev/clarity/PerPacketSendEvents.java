package dev.clarity;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import dev.clarity.event.EventPacketSend;

public final class PerPacketSendEvents {
    private static final List<Consumer<EventPacketSend>> LISTENERS = new CopyOnWriteArrayList<>();

    private PerPacketSendEvents() {}

    public static void register(Consumer<EventPacketSend> consumer) {
        LISTENERS.add(consumer);
    }

    public static void unregister(Consumer<EventPacketSend> consumer) {
        LISTENERS.remove(consumer);
    }

    public static EventPacketSend fire(EventPacketSend eventPacketSend) {
        if (Unload.isUnloaded()) {
            return eventPacketSend;
        }

        for (Consumer<EventPacketSend> consumer : LISTENERS) {
            try {
                consumer.accept(eventPacketSend);
            } catch (Exception exception) {
            }
        }

        return eventPacketSend;
    }

    public static void clear() {
        LISTENERS.clear();
    }
}
