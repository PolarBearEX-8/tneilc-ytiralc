package dev.clarity;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import dev.clarity.render.gothic.GothicCosmetics;

public final class WorldRenderEvent {
    private static final List<WorldRenderEvent.Listener> LISTENERS = new CopyOnWriteArrayList<>();

    private WorldRenderEvent() {}

    public static void register(WorldRenderEvent.Listener listener) {
        if (!LISTENERS.contains(listener)) {
            LISTENERS.add(listener);
        }
    }

    public static void unregister(WorldRenderEvent.Listener listener) {
        LISTENERS.remove(listener);
    }

    public static void fire(PoseStack poseStack, float f) {
        if (!Unload.isUnloaded()) {
            try {
                GothicCosmetics.frame(poseStack, f);
            } catch (Throwable throwable) {
            }

            for (WorldRenderEvent.Listener listener :
                    (Iterable<WorldRenderEvent.Listener>) LISTENERS) {
                try {
                    listener.onWorldRender(poseStack, f);
                } catch (Exception exception) {
                }
            }
        }
    }

    public static void clear() {
        LISTENERS.clear();

        try {
            GothicCosmetics.release();
        } catch (Throwable throwable) {
        }
    }

    public interface Listener {
        void onWorldRender(PoseStack poseStack, float f);
    }
}
