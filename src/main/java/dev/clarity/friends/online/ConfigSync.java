package dev.clarity.friends.online;

import java.util.Map;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.util.Map.Entry;
import dev.clarity.config.ClarityConfig;
import dev.clarity.config.ConfigSchema;
import net.minecraft.client.Minecraft;

public final class ConfigSync {
    private static final long PUSH_DELAY_MS = 5000L;
    private static volatile boolean pulled;
    private static volatile boolean inFlight;
    private static volatile long syncedRev;
    private static volatile long pushedRev;
    private static long seenRevision = -1L;
    private static long changedAt;
    private static int reqId;

    private ConfigSync() {}

    static void onWelcome() {
        pulled = false;
        inFlight = false;
        if (PresenceClient.serverHas("sync")) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("t", "sync_pull");
            jsonObject.addProperty("req", ++reqId);
            inFlight = true;
            PresenceClient.sendRaw(jsonObject);
        }
    }

    static void onResult(JsonObject jsonObject) {
        inFlight = false;
        if (!jsonObject.has("error")) {
            String string = jsonObject.has("op") ? jsonObject.get("op").getAsString() : "";
            long l = jsonObject.has("rev") ? jsonObject.get("rev").getAsLong() : 0L;
            JsonElement jsonElement = jsonObject.get("config");
            long m = localRev();
            if ("sync_pull".equals(string)) {
                pulled = true;
                if (jsonElement != null && jsonElement.isJsonObject() && l > m) {
                    apply(jsonElement.getAsJsonObject(), l);
                } else {
                    syncedRev = l;
                }
            } else {
                if ("sync_push".equals(string)) {
                    if (jsonObject.has("stale")
                            && jsonElement != null
                            && jsonElement.isJsonObject()
                            && l > m) {
                        apply(jsonElement.getAsJsonObject(), l);
                    } else if (jsonObject.has("ok")) {
                        syncedRev = l;
                        if (m == pushedRev) {
                            ClarityConfig.stampRev(l);
                        }
                    }
                }
            }
        }
    }

    static void tick() {
        if (pulled && !inFlight && PresenceClient.state() == PresenceClient.State.CONNECTED) {
            int i = ClarityConfig.revision();
            long l = System.currentTimeMillis();
            if (i != seenRevision) {
                seenRevision = i;
                changedAt = l;
            } else if (l - changedAt >= 5000L) {
                long m = localRev();
                if (m > 0L && m != syncedRev) {
                    JsonObject jsonObject = new JsonObject();
                    jsonObject.addProperty("t", "sync_push");
                    jsonObject.addProperty("req", ++reqId);
                    pushedRev = m;
                    jsonObject.addProperty("rev", m);
                    jsonObject.addProperty("base", syncedRev);
                    jsonObject.add("config", outgoing());
                    inFlight = true;
                    PresenceClient.sendRaw(jsonObject);
                }
            }
        }
    }

    private static void apply(JsonObject jsonObject, long l) {
        syncedRev = l;
        Minecraft minecraft = Minecraft.getInstance();
        Runnable runnable = () -> ClarityConfig.applyCloud(jsonObject, l);
        if (minecraft != null) {
            minecraft.execute(runnable);
        } else {
            runnable.run();
        }
    }

    private static JsonObject outgoing() {
        JsonObject jsonObject = ClarityConfig.getCurrent().deepCopy();
        ConfigSchema.stripSecrets(jsonObject);
        JsonElement jsonElement = jsonObject.get("__profiles");
        if (jsonElement != null && jsonElement.isJsonObject()) {
            for (var entry : jsonElement.getAsJsonObject().entrySet()) {
                if (((JsonElement) entry.getValue()).isJsonObject()) {
                    ConfigSchema.stripSecrets(((JsonElement) entry.getValue()).getAsJsonObject());
                }
            }
        }

        return jsonObject;
    }

    private static long localRev() {
        try {
            JsonElement jsonElement = ClarityConfig.getCurrent().get("__rev");
            return jsonElement != null && jsonElement.isJsonPrimitive()
                    ? jsonElement.getAsLong()
                    : 0L;
        } catch (Exception exception) {
            return 0L;
        }
    }
}
