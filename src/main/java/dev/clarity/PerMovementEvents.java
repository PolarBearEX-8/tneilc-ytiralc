package dev.clarity;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import dev.clarity.modules.movement.MoveFix;

public final class PerMovementEvents {
    private static final List<Consumer<MoveFix.EventMovementInput>> LISTENERS = new CopyOnWriteArrayList<>();
    public static MoveFix.EventMovementInput lastEvent = null;

    private PerMovementEvents() {}

    public static void register(Consumer<MoveFix.EventMovementInput> consumer) {
        LISTENERS.add(consumer);
    }

    public static void fire(MoveFix.EventMovementInput eventMovementInput) {
        if (!Unload.isUnloaded()) {
            lastEvent = eventMovementInput;

            for (Consumer<MoveFix.EventMovementInput> consumer : LISTENERS) {
                try {
                    consumer.accept(eventMovementInput);
                } catch (Exception exception) {
                }
            }
        }
    }

    public static void clear() {
        LISTENERS.clear();
    }
}
