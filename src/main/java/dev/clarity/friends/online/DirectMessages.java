package dev.clarity.friends.online;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import dev.clarity.friends.Friend;
import dev.clarity.friends.FriendManager;
import dev.clarity.friends.Friends;
import dev.clarity.util.UiSounds;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.ClickEvent.SuggestCommand;
import net.minecraft.network.chat.HoverEvent.ShowText;

public final class DirectMessages {
    private static final int KEEP = 200;
    private static final Map<String, ArrayDeque<GlobalChat.Message>> convos = new ConcurrentHashMap<>();
    private static final Map<String, String> names = new ConcurrentHashMap<>();
    private static final Map<String, Integer> unread = new ConcurrentHashMap<>();
    private static final Map<Integer, String> inFlight = new ConcurrentHashMap<>();
    private static final AtomicInteger cids = new AtomicInteger();
    private static final AtomicLong localIds = new AtomicLong(-1000000L);
    private static final AtomicLong revision = new AtomicLong();
    private static boolean loaded = false;
    private static volatile long dirtyAt = 0L;

    private DirectMessages() {}

    public static long revision() {
        return revision.get();
    }

    public static List messages(String string) {
        load();
        ArrayDeque<GlobalChat.Message> arrayDeque = convos.get(key(string));
        if (arrayDeque == null) {
            return List.of();
        }

        synchronized (arrayDeque) {
            return new ArrayList<>(arrayDeque);
        }
    }

    public static int unread(String string) {
        return unread.getOrDefault(key(string), 0);
    }

    public static int totalUnread() {
        int i = 0;

        for (int j : unread.values()) {
            i += j;
        }

        return i;
    }

    public static void markRead(String string) {
        if (string != null && unread.remove(key(string)) != null) {
            revision.incrementAndGet();
        }
    }

    public static List<DirectMessages.Conversation> conversations() {
        load();
        LinkedHashMap<String, DirectMessages.Conversation> linkedHashMap = new LinkedHashMap<>();

        for (var entry : convos.entrySet()) {
            GlobalChat.Message message;
            synchronized (entry.getValue()) {
                message = (GlobalChat.Message) (entry.getValue()).peekLast();
            }

            String string = displayName((String) entry.getKey());
            linkedHashMap.put(
                    (String) entry.getKey(),
                    new DirectMessages.Conversation(
                            (String) entry.getKey(),
                            string,
                            unread((String) entry.getKey()),
                            message == null ? 0L : message.at(),
                            message == null ? "" : message.text()));
        }

        for (Friend friend : FriendManager.all()) {
            if (friend.hasUuid() && PresenceClient.confirmed(friend)) {
                String string1 = key(friend.uuid());
                if (!linkedHashMap.containsKey(string1)) {
                    linkedHashMap.put(
                            string1,
                            new DirectMessages.Conversation(
                                    string1, friend.displayName(), 0, 0L, ""));
                }
            }
        }

        ArrayList<DirectMessages.Conversation> arrayList = new ArrayList<>(linkedHashMap.values());
        arrayList.sort(
                (conversation, conversation1) -> {
                    if (conversation.unread() > 0 != conversation1.unread() > 0) {
                        return conversation.unread() > 0 ? -1 : 1;
                    } else {
                        return conversation.lastAt() != conversation1.lastAt()
                                ? Long.compare(conversation1.lastAt(), conversation.lastAt())
                                : conversation.name().compareToIgnoreCase(conversation1.name());
                    }
                });
        return arrayList;
    }

    public static String displayName(String string) {
        Friend friend = FriendManager.get(string, null);
        return friend != null ? friend.displayName() : names.getOrDefault(key(string), string);
    }

    public static String blockedReason(String string) {
        if (!FriendManager.bool("Online Features")) {
            return "Online features are off";
        } else if (PresenceClient.state() != PresenceClient.State.CONNECTED) {
            return "Not connected to Clarity";
        } else if (!PresenceClient.serverHas("dm")) {
            return "The Clarity server is out of date (redeploy it)";
        } else {
            Friend friend = FriendManager.get(string, null);
            if (friend == null) {
                return "They're not on your friends list";
            } else {
                return !PresenceClient.confirmed(friend) ? "You can message them once they add you back" : null;
            }
        }
    }

    public static String send(String string, String string1) {
        String string2 = GlobalChat.clean(string1);
        if (string2.isEmpty()) {
            return "Type a message first";
        }

        if (string2.length() > 256) {
            return "Messages are limited to 256 characters";
        }

        String string3 = blockedReason(string);
        if (string3 != null) {
            return string3;
        }

        int i = cids.incrementAndGet();
        inFlight.put(i, key(string));
        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("t", "dm");
        jsonObject.addProperty("to", string);
        jsonObject.addProperty("text", string2);
        jsonObject.addProperty("cid", i);
        PresenceClient.sendRaw(jsonObject);
        String string4 = PresenceClient.myUuid();
        add(
                string,
                new GlobalChat.Message(
                        localIds.decrementAndGet(),
                        string4,
                        PresenceClient.myName(),
                        string2,
                        System.currentTimeMillis(),
                        GlobalChat.Kind.SELF,
                        false));
        return null;
    }

    public static boolean intercept(String string, boolean bl) {
        if (string != null && FriendManager.bool("Online Features")) {
            String string1 = FriendManager.str("DM Prefix").trim();
            if (!string1.isEmpty() && !string1.startsWith("/")) {
                String string2 = string.trim();
                if (!string2.startsWith(string1)) {
                    return false;
                }

                String string3 = string2.substring(string1.length());
                int i = string3.indexOf(32);
                String string4 = i < 0 ? string3 : string3.substring(0, i);
                if (string4.isEmpty()) {
                    return false;
                }

                Friend friend = null;

                for (Friend friend1 : FriendManager.all()) {
                    if (friend1.name().equalsIgnoreCase(string4)
                            || friend1.displayName().equalsIgnoreCase(string4)) {
                        friend = friend1;
                        break;
                    }
                }

                if (friend != null && friend.hasUuid()) {
                    Minecraft minecraft = Minecraft.getInstance();

                    try {
                        if (bl) {
                            minecraft.gui.hud.getChat().addRecentChat(string2);
                        }
                    } catch (Throwable throwable) {
                    }

                    String string9 = i < 0 ? "" : string3.substring(i + 1).trim();
                    if (string9.isEmpty()) {
                        return true;
                    }

                    String string5 = send(friend.uuid(), string9);
                    if (string5 != null) {
                        String string10 = friend.displayName();
                        String string7 = String.valueOf(string5);
                        String string6 = String.valueOf(string10);
                        local(
                                Component.literal("Couldn't send to " + string6 + ": " + string7)
                                        .withColor(16747146));
                    } else if (FriendManager.bool("Show DMs In Game Chat")) {
                        MutableComponent mutableComponent = Component.literal("");
                        String string8 = String.valueOf(friend.displayName());
                        mutableComponent.append(
                                Component.literal("you → " + string8).withColor(8377599));
                        mutableComponent.append(Component.literal(": ").withColor(9080728));
                        mutableComponent.append(
                                Component.literal(GlobalChat.clean(string9)).withColor(15264496));
                        local(mutableComponent);
                    }

                    return true;
                } else {
                    return false;
                }
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    static void onDm(JsonObject jsonObject) {
        try {
            JsonObject jsonObject1 = jsonObject.getAsJsonObject("from");
            String string = jsonObject1.get("uuid").getAsString();
            String string1 = jsonObject1.get("name").getAsString();
            String string2 = GlobalChat.clean(jsonObject.get("text").getAsString());
            long l =
                    jsonObject.has("at")
                            ? jsonObject.get("at").getAsLong()
                            : System.currentTimeMillis();
            long m =
                    jsonObject.has("id")
                            ? jsonObject.get("id").getAsLong()
                            : localIds.decrementAndGet();
            names.put(key(string), string1);
            if (FriendManager.get(string, string1) == null) {
                return;
            }

            PresenceClient.confirm(string);
            add(
                    string,
                    new GlobalChat.Message(
                            m, string, string1, string2, l, GlobalChat.Kind.USER, false));
            unread.merge(key(string), 1, Integer::sum);
            revision.incrementAndGet();
            String string3 = displayName(string);
            if (FriendManager.bool("DM Notifications")) {
                String string8;
                if (string2.length() > 60) {
                    String string5 = String.valueOf(string2.substring(0, 57));
                    string8 = string5 + "…";
                } else {
                    string8 = string2;
                }

                String string6 = String.valueOf(string8);
                Friends.alert(string3, "» " + string6, true, UiSounds.Sound.MESSAGE);
            } else {
                UiSounds.play(UiSounds.Sound.MESSAGE);
            }

            if (FriendManager.bool("Show DMs In Game Chat")) {
                String string4 = FriendManager.str("DM Prefix").trim();
                String string7 = String.valueOf(string3);
                MutableComponent mutableComponent =
                        Component.literal(string7 + " → you")
                                .withStyle(
                                        style -> {
                                            Style style1 = style.withColor(16758891);
                                            String string11 =
                                                    String.valueOf(
                                                            string4.isEmpty() ? "" : "\nClick to reply");
                                            style1 =
                                                    style1.withHoverEvent(
                                                            new ShowText(
                                                                    Component.literal(
                                                                            "Direct message" + string11)));
                                            SuggestCommand suggestCommand;
                                            if (string4.isEmpty()) {
                                                suggestCommand = null;
                                            } else {
                                                String string13 = String.valueOf(string1);
                                                String string12 = String.valueOf(string4);
                                                suggestCommand =
                                                        new SuggestCommand(
                                                                string12 + string13 + " ");
                                            }

                                            return style1.withClickEvent(suggestCommand);
                                        });
                MutableComponent mutableComponent1 = Component.literal("");
                mutableComponent1.append(mutableComponent);
                mutableComponent1.append(Component.literal(": ").withColor(9080728));
                mutableComponent1.append(Component.literal(string2).withColor(15918808));
                local(mutableComponent1);
            }
        } catch (Exception exception) {
        }
    }

    static void onSent(JsonObject jsonObject) {
        int i;
        try {
            i = jsonObject.get("cid").getAsInt();
        } catch (Exception exception) {
            return;
        }

        String string = (String) inFlight.remove(i);
        if (string != null) {
            if (jsonObject.has("error") && !jsonObject.get("error").isJsonNull()) {
                long l = localIds.decrementAndGet();
                String string2 = "Clarity";
                String string1 = String.valueOf(jsonObject.get("error").getAsString());
                add(
                        string,
                        new GlobalChat.Message(
                                l,
                                null,
                                string2,
                                "Not sent: " + string1,
                                System.currentTimeMillis(),
                                GlobalChat.Kind.SYSTEM,
                                false));
            }
        }
    }

    private static String key(String string) {
        return string == null ? "" : string.toLowerCase(Locale.ROOT);
    }

    private static void add(String string, GlobalChat.Message message) {
        load();
        ArrayDeque<GlobalChat.Message> arrayDeque = convos.computeIfAbsent(key(string), string1 -> new ArrayDeque<>());
        synchronized (arrayDeque) {
            arrayDeque.addLast(message);

            while (arrayDeque.size() > 200) {
                arrayDeque.removeFirst();
            }
        }

        revision.incrementAndGet();
        if (message.kind() != GlobalChat.Kind.SYSTEM) {
            save();
        }
    }

    private static void local(Component component) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null) {
            MutableComponent mutableComponent = Component.literal("");
            mutableComponent.append(Component.literal("[DM] ").withColor(16758891));
            mutableComponent.append(component);
            minecraft.execute(
                    () -> {
                        try {
                            if (minecraft.gui != null && minecraft.level != null) {
                                minecraft
                                        .gui
                                        .hud
                                        .getChat()
                                        .addClientSystemMessage(mutableComponent);
                            }
                        } catch (Throwable throwable) {
                        }
                    });
        }
    }

    private static Path file() {
        return FabricLoader.getInstance().getGameDir().resolve("clarity").resolve("dms.json");
    }

    private static synchronized void load() {
        if (!loaded) {
            loaded = true;

            try {
                Path path = file();
                if (!Files.exists(path)) {
                    return;
                }

                JsonObject jsonObject =
                        JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8))
                                .getAsJsonObject();

                for (var entry : jsonObject.getAsJsonObject("convos").entrySet()) {
                    JsonObject jsonObject1 = ((JsonElement) entry.getValue()).getAsJsonObject();
                    String string = key((String) entry.getKey());
                    if (jsonObject1.has("name")) {
                        names.put(string, jsonObject1.get("name").getAsString());
                    }

                    ArrayDeque<GlobalChat.Message> arrayDeque = new ArrayDeque<>();

                    for (JsonElement jsonElement : jsonObject1.getAsJsonArray("msgs")) {
                        JsonObject jsonObject2 = jsonElement.getAsJsonObject();
                        boolean bl =
                                jsonObject2.has("self")
                                        && jsonObject2.get("self").getAsBoolean();
                        arrayDeque.addLast(
                                new GlobalChat.Message(
                                        localIds.decrementAndGet(),
                                        bl ? PresenceClient.myUuid() : string,
                                        bl ? "you" : names.getOrDefault(string, string),
                                        jsonObject2.get("text").getAsString(),
                                        jsonObject2.get("at").getAsLong(),
                                        bl ? GlobalChat.Kind.SELF : GlobalChat.Kind.USER,
                                        false));
                    }

                    convos.put(string, arrayDeque);
                }
            } catch (Throwable throwable) {
            }
        }
    }

    private static void save() {
        long l = System.nanoTime();
        dirtyAt = l;
        Thread thread =
                new Thread(
                        () -> {
                            try {
                                Thread.sleep(1500L);
                            } catch (InterruptedException interruptedException) {
                            }

                            if (dirtyAt == l) {
                                writeNow();
                            }
                        },
                        "clarity-dm-save");
        thread.setDaemon(true);
        thread.start();
    }

    public static synchronized void writeNow() {
        try {
            JsonObject jsonObject = new JsonObject();
            JsonObject jsonObject1 = new JsonObject();

            for (var entry : convos.entrySet()) {
                JsonObject jsonObject2 = new JsonObject();
                jsonObject2.addProperty(
                        "name",
                        names.getOrDefault(entry.getKey(), displayName((String) entry.getKey())));
                JsonArray jsonArray = new JsonArray();
                synchronized (entry.getValue()) {
                    for (GlobalChat.Message message : entry.getValue()) {
                        if (message.kind() != GlobalChat.Kind.SYSTEM) {
                            JsonObject jsonObject3 = new JsonObject();
                            jsonObject3.addProperty("text", message.text());
                            jsonObject3.addProperty("at", message.at());
                            if (message.kind() == GlobalChat.Kind.SELF) {
                                jsonObject3.addProperty("self", true);
                            }

                            jsonArray.add(jsonObject3);
                        }
                    }
                }

                jsonObject2.add("msgs", jsonArray);
                jsonObject1.add((String) entry.getKey(), jsonObject2);
            }

            jsonObject.add("convos", jsonObject1);
            Path path = file();
            Files.createDirectories(path.getParent());
            Path path1 = path.resolveSibling("dms.json.tmp");
            Files.writeString(path1, new Gson().toJson(jsonObject), StandardCharsets.UTF_8);
            Files.move(
                    path1,
                    path,
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (Throwable throwable) {
        }
    }

    public static void clear(String string) {
        convos.remove(key(string));
        unread.remove(key(string));
        revision.incrementAndGet();
        save();
    }

    public record Conversation(
            String uuid, String name, int unread, long lastAt, String lastText) {}
}
