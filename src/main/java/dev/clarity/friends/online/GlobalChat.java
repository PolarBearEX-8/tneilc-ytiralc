package dev.clarity.friends.online;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Pattern;
import dev.clarity.friends.Friend;
import dev.clarity.friends.FriendManager;
import dev.clarity.friends.Friends;
import dev.clarity.util.UiSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.ClickEvent.SuggestCommand;
import net.minecraft.network.chat.HoverEvent.ShowText;

public final class GlobalChat {
    public static final int MAX_LENGTH = 256;
    public static final String ADMIN_UUID = "00000000-0000-0000-0000-000000000000";
    private static final int KEEP = 200;
    private static final ArrayDeque<GlobalChat.Message> log = new ArrayDeque<>();
    private static final AtomicLong revision = new AtomicLong();
    private static final AtomicLong systemIds = new AtomicLong(-1L);
    private static volatile int unread = 0;
    private static volatile long lastSentAt = 0L;
    private static volatile boolean admin = false;

    private GlobalChat() {}

    public static boolean isAdmin(GlobalChat.Message message) {
        return message != null && "00000000-0000-0000-0000-000000000000".equals(message.uuid());
    }

    public static List<GlobalChat.Message> messages() {
        ArrayList<GlobalChat.Message> arrayList;
        synchronized (log) {
            arrayList = new ArrayList<>(log);
        }

        boolean bl = "Friends Only".equals(FriendManager.str("Show Messages From"));
        Set<String> set = hiddenUsers();
        ArrayList<GlobalChat.Message> arrayList1 = new ArrayList<>(arrayList.size());

        for (GlobalChat.Message message : (Iterable<GlobalChat.Message>) arrayList) {
            if (message.kind() != GlobalChat.Kind.USER
                    || !set.contains(message.uuid())
                            && (!bl || FriendManager.get(message.uuid(), message.name()) != null)) {
                arrayList1.add(message);
            }
        }

        return arrayList1;
    }

    public static long revision() {
        return revision.get();
    }

    public static int unread() {
        return unread;
    }

    public static void markRead() {
        unread = 0;
    }

    public static boolean isAdmin() {
        return admin && PresenceClient.state() == PresenceClient.State.CONNECTED;
    }

    public static boolean enabled() {
        return FriendManager.bool("Online Features") && FriendManager.bool("Global Chat");
    }

    public static String blockedReason() {
        if (!FriendManager.bool("Online Features")) {
            return "Online features are off";
        } else if (!FriendManager.bool("Global Chat")) {
            return "Global Chat is off";
        } else if (PresenceClient.state() != PresenceClient.State.CONNECTED) {
            return "Not connected to Clarity";
        } else {
            return !PresenceClient.serverHas("chat") ? "The Clarity server is out of date (redeploy it)" : null;
        }
    }

    public static String send(String string) {
        String string1 = clean(string);
        if (string1.isEmpty()) {
            return "Type a message first";
        }

        if (string1.length() > 256) {
            return "Messages are limited to 256 characters";
        }

        String string2 = blockedReason();
        if (string2 != null) {
            return string2;
        }

        long l = System.currentTimeMillis();
        if (l - lastSentAt < 600L) {
            return "Slow down";
        }

        lastSentAt = l;
        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("t", "chat");
        jsonObject.addProperty("text", string1);
        PresenceClient.sendRaw(jsonObject);
        return null;
    }

    public static void delete(GlobalChat.Message message) {
        if (message != null && message.kind() != GlobalChat.Kind.SYSTEM) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("t", "chat_delete");
            jsonObject.addProperty("id", message.id());
            PresenceClient.sendRaw(jsonObject);
        }
    }

    public static void mute(GlobalChat.Message message, int i) {
        if (message != null && message.uuid() != null) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("t", "chat_mute");
            jsonObject.addProperty("uuid", message.uuid());
            jsonObject.addProperty("minutes", i);
            PresenceClient.sendRaw(jsonObject);
        }
    }

    public static Map<String, Object> hiddenEntries() {
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();

        for (String string : FriendManager.str("Chat Hidden Users").split(",")) {
            if (!string.isBlank()) {
                String[] strings = string.trim().split("\\|", 2);
                linkedHashMap.put(
                        strings[0].toLowerCase(Locale.ROOT),
                        strings.length > 1 ? strings[1] : strings[0]);
            }
        }

        return linkedHashMap;
    }

    public static Set<String> hiddenUsers() {
        return hiddenEntries().keySet();
    }

    public static boolean isHidden(String string) {
        return string != null && hiddenUsers().contains(string.toLowerCase(Locale.ROOT));
    }

    public static void setHidden(String string, String string1, boolean bl) {
        if (string != null) {
            Map<String, Object> map = hiddenEntries();
            String string2 = string.toLowerCase(Locale.ROOT);
            if (bl) {
                if (map.containsKey(string2)) {
                    return;
                }

                map.put(string2, string1 == null ? string2 : string1);
            } else if (map.remove(string2) == null) {
                return;
            }

            ArrayList<String> arrayList = new ArrayList<>();

            for (var entry : map.entrySet()) {
                String string4 =
                        String.valueOf(
                                ((String) entry.getValue())
                                        .replace(",", "")
                                        .replace("|", ""));
                String string3 = String.valueOf((String) entry.getKey());
                arrayList.add(string3 + "|" + string4);
            }

            FriendManager.setSetting(
                    "Chat Hidden Users", arrayList.isEmpty() ? null : String.join(",", arrayList));
            revision.incrementAndGet();
        }
    }

    public static boolean intercept(String string, boolean bl) {
        if (string != null && FriendManager.bool("Online Features") && FriendManager.bool("Global Chat")) {
            String string1 = FriendManager.str("Chat Prefix").trim();
            if (!string1.isEmpty() && !string1.startsWith("/")) {
                String string2 = string.trim();
                if (!string2.startsWith(string1)) {
                    return false;
                }

                Minecraft minecraft = Minecraft.getInstance();

                try {
                    if (bl) {
                        minecraft.gui.hud.getChat().addRecentChat(string2);
                    }
                } catch (Throwable throwable) {
                }

                String string3 = string2.substring(string1.length()).trim();
                if (string3.isEmpty()) {
                    return true;
                }

                String string4 = send(string3);
                if (string4 != null) {
                    String string5 = String.valueOf(string4);
                    showLocal(Component.literal("Couldn't send: " + string5).withColor(16747146));
                }

                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private static void showInGame(GlobalChat.Message message) {
        if (FriendManager.bool("Show In Game Chat")) {
            MutableComponent mutableComponent = Component.literal("");
            if (message.kind() == GlobalChat.Kind.SYSTEM) {
                mutableComponent.append(Component.literal(message.text()).withColor(10528952));
                showLocal(mutableComponent);
            } else {
                String string = FriendManager.str("Chat Prefix").trim();
                String string1 =
                        new SimpleDateFormat("HH:mm", Locale.ROOT).format(new Date(message.at()));
                int i = nameColour(message);
                boolean bl = isAdmin(message);
                MutableComponent mutableComponent1 =
                        Component.literal(message.name())
                                .withStyle(
                                        style -> {
                                            Style style1 = style.withColor(i).withBold(bl);
                                            String string5 =
                                                    String.valueOf(
                                                            string.isEmpty() ? "" : "\nClick to reply");
                                            String string4 = String.valueOf(string1);
                                            style1 =
                                                    style1.withHoverEvent(
                                                            new ShowText(
                                                                    Component.literal(
                                                                            "Clarity chat · "
                                                                                    + string4
                                                                                    + string5)));
                                            SuggestCommand suggestCommand;
                                            if (string.isEmpty()) {
                                                suggestCommand = null;
                                            } else {
                                                String string7 = String.valueOf(message.name());
                                                String string6 = String.valueOf(string);
                                                suggestCommand =
                                                        new SuggestCommand(
                                                                string6 + " @" + string7
                                                                        + " ");
                                            }

                                            return style1.withClickEvent(suggestCommand);
                                        });
                mutableComponent.append(mutableComponent1);
                mutableComponent.append(Component.literal(": ").withColor(9080728));
                mutableComponent.append(
                        Component.literal(message.text())
                                .withColor(message.mention() ? 16769658 : 15264496));
                showLocal(mutableComponent);
            }
        }
    }

    private static void showLocal(Component component) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null) {
            MutableComponent mutableComponent = Component.literal("");
            mutableComponent.append(Component.literal("[C] ").withColor(6211839));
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

    public static int nameColour(GlobalChat.Message message) {
        if (isAdmin(message)) {
            return 16728128;
        } else if (message.kind() == GlobalChat.Kind.SELF) {
            return 8377599;
        } else {
            Friend friend = FriendManager.get(message.uuid(), message.name());
            if (friend != null) {
                int j = FriendManager.nameColour(friend);
                return j >= 0 ? j & 16777215 : 8188072;
            } else {
                int i =
                        Math.abs(
                                (message.uuid() == null ? message.name() : message.uuid())
                                        .hashCode());
                return pastel(i % 360 / 360.0F);
            }
        }
    }

    private static int pastel(float f) {
        float g = 0.38F;
        float h = 1.0F;
        float i = (f - (float) Math.floor(f)) * 6.0F;
        int j = (int) i;
        float k = i - j;
        float l = h * (1.0F - g);
        float m = h * (1.0F - g * k);
        float n = h * (1.0F - g * (1.0F - k));
        float o;
        float p;
        float q;
        switch (j) {
            case 0:
                o = h;
                p = n;
                q = l;
                break;
            case 1:
                o = m;
                p = h;
                q = l;
                break;
            case 2:
                o = l;
                p = h;
                q = n;
                break;
            case 3:
                o = l;
                p = m;
                q = h;
                break;
            case 4:
                o = n;
                p = l;
                q = h;
                break;
            default:
                o = h;
                p = l;
                q = m;
        }

        return Math.round(o * 255.0F) << 16 | Math.round(p * 255.0F) << 8 | Math.round(q * 255.0F);
    }

    static void onWelcome(JsonObject jsonObject) {
        admin = jsonObject.has("chatAdmin") && jsonObject.get("chatAdmin").getAsBoolean();
    }

    static void onMessage(JsonObject jsonObject) {
        GlobalChat.Message message = parse(jsonObject);
        if (message != null) {
            add(message);
            if (message.kind() == GlobalChat.Kind.USER) {
                if (isHidden(message.uuid())) {
                    return;
                }

                if ("Friends Only".equals(FriendManager.str("Show Messages From"))
                        && FriendManager.get(message.uuid(), message.name()) == null) {
                    return;
                }

                unread++;
                if (message.mention() && FriendManager.bool("Mention Alerts")) {
                    Friends.alert(message.name(), "mentioned you in Clarity chat", true, UiSounds.Sound.MENTION);
                } else if (message.mention()) {
                    UiSounds.play(UiSounds.Sound.MENTION);
                } else if (UiSounds.chatSounds()) {
                    UiSounds.play(UiSounds.Sound.CHAT);
                }
            }

            showInGame(message);
        }
    }

    static void onHistory(JsonObject jsonObject) {
        ArrayList<GlobalChat.Message> arrayList = new ArrayList<>();
        if (jsonObject.has("list") && jsonObject.get("list").isJsonArray()) {
            for (JsonElement jsonElement : jsonObject.getAsJsonArray("list")) {
                if (jsonElement.isJsonObject()) {
                    GlobalChat.Message message = parse(jsonElement.getAsJsonObject());
                    if (message != null) {
                        arrayList.add(message);
                    }
                }
            }
        }

        synchronized (log) {
            log.removeIf(message2 -> message2.kind() != GlobalChat.Kind.SYSTEM);
            ArrayList<GlobalChat.Message> arrayList1 = new ArrayList<>(log);
            arrayList1.addAll(arrayList);
            arrayList1.sort(Comparator.comparingLong(GlobalChat.Message::at));
            log.clear();

            for (GlobalChat.Message message1 :
                    (Iterable<GlobalChat.Message>) arrayList1) {
                log.addLast(message1);
            }

            while (log.size() > 200) {
                log.removeFirst();
            }
        }

        revision.incrementAndGet();
    }

    static void onDelete(JsonObject jsonObject) {
        long l;
        try {
            l = jsonObject.get("id").getAsLong();
        } catch (Exception exception) {
            return;
        }

        synchronized (log) {
            log.removeIf(message -> message.id() == l && message.kind() != GlobalChat.Kind.SYSTEM);
        }

        revision.incrementAndGet();
    }

    static void onError(String string) {
        String string1 = String.valueOf(string);
        system("Not sent: " + string1);
    }

    static void system(String string) {
        GlobalChat.Message message =
                new GlobalChat.Message(
                        systemIds.getAndDecrement(),
                        null,
                        "Clarity",
                        string,
                        System.currentTimeMillis(),
                        GlobalChat.Kind.SYSTEM,
                        false);
        add(message);
        showInGame(message);
    }

    private static void add(GlobalChat.Message message) {
        synchronized (log) {
            log.addLast(message);

            while (log.size() > 200) {
                log.removeFirst();
            }
        }

        revision.incrementAndGet();
    }

    private static GlobalChat.Message parse(JsonObject jsonObject) {
        try {
            long l = jsonObject.get("id").getAsLong();
            JsonObject jsonObject1 = jsonObject.getAsJsonObject("from");
            String string = jsonObject1.get("uuid").getAsString();
            String string1 = jsonObject1.get("name").getAsString();
            String string2 = clean(jsonObject.get("text").getAsString());
            long m =
                    jsonObject.has("at")
                            ? jsonObject.get("at").getAsLong()
                            : System.currentTimeMillis();
            String string3 = PresenceClient.myUuid();
            boolean bl = string3 != null && string3.equalsIgnoreCase(string);
            return new GlobalChat.Message(
                    l,
                    string,
                    string1,
                    string2,
                    m,
                    bl ? GlobalChat.Kind.SELF : GlobalChat.Kind.USER,
                    !bl && mentions(string2));
        } catch (Exception exception) {
            return null;
        }
    }

    private static boolean mentions(String string) {
        String string1 = PresenceClient.myName();
        if (string1 != null && !string1.isEmpty()) {
            String string2 = String.valueOf(Pattern.quote(string1));
            return Pattern.compile("(?i)(?<![A-Za-z0-9_])@?" + string2 + "(?![A-Za-z0-9_])").matcher(string).find();
        } else {
            return false;
        }
    }

    static String clean(String string) {
        if (string == null) {
            return "";
        }

        StringBuilder stringBuilder = new StringBuilder(string.length());
        boolean bl = false;

        for (int i = 0; i < string.length(); i++) {
            char c = string.charAt(i);
            if (c == 167) {
                i++;
            } else {
                if (c < ' '
                        || c >= 127 && c <= 159
                        || c >= 8203 && c <= 8207
                        || c >= 8232 && c <= 8238
                        || c >= 8294 && c <= 8297) {
                    if (c != '\n' && c != '\t') {
                        continue;
                    }

                    c = ' ';
                }

                if (Character.isWhitespace(c)) {
                    if (!bl && stringBuilder.length() > 0) {
                        stringBuilder.append(' ');
                    }

                    bl = true;
                } else {
                    bl = false;
                    stringBuilder.append(c);
                }
            }
        }

        return stringBuilder.toString().trim();
    }

    public enum Kind {
        USER,
        SELF,
        SYSTEM;

        private static GlobalChat.Kind[] $values() {
            return new GlobalChat.Kind[] {USER, SELF, SYSTEM};
        }

    }

    public record Message(
            long id,
            String uuid,
            String name,
            String text,
            long at,
            GlobalChat.Kind kind,
            boolean mention) {}
}
