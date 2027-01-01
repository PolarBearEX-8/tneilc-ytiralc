package dev.clarity.friends;

import java.util.Map;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map.Entry;
import dev.clarity.clickgui.GuiData;
import dev.clarity.friends.online.PresenceClient;

public final class FriendsWeb {
    private static final Gson GSON = new Gson();

    private FriendsWeb() {}

    public static String model() {
        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("rev", FriendManager.revision());
        JsonObject jsonObject1 = new JsonObject();
        jsonObject1.addProperty("state", PresenceClient.state().name());
        jsonObject1.addProperty("line", PresenceClient.statusLine());
        jsonObject1.addProperty("count", PresenceClient.userCount());
        jsonObject1.addProperty(
                "connected", PresenceClient.state() == PresenceClient.State.CONNECTED);
        jsonObject.add("presence", jsonObject1);
        JsonObject jsonObject2 = new JsonObject();
        JsonArray jsonArray = new JsonArray();

        for (var entry : FriendSettings.GLOBAL_SECTIONS.entrySet()) {
            JsonArray jsonArray1 = new JsonArray();
            jsonArray1.add((String) entry.getKey());
            JsonArray jsonArray2 = new JsonArray();

            for (GuiData.Setting setting : entry.getValue()) {
                jsonArray2.add(GSON.toJsonTree(setting.raw));
                jsonObject2.add(setting.name, GSON.toJsonTree(FriendManager.setting(setting.name)));
            }

            jsonArray1.add(jsonArray2);
            jsonArray.add(jsonArray1);
        }

        jsonObject.add("settings", jsonObject2);
        JsonObject jsonObject4 = new JsonObject();
        jsonObject4.add("global", jsonArray);
        JsonArray jsonArray3 = new JsonArray();

        for (GuiData.Setting setting2 : FriendSettings.PER_FRIEND) {
            jsonArray3.add(GSON.toJsonTree(setting2.raw));
        }

        jsonObject4.add("friend", jsonArray3);
        jsonObject.add("schema", jsonObject4);
        JsonArray jsonArray4 = new JsonArray();

        for (Friend friend : FriendManager.sorted(FriendsWeb::online)) {
            JsonObject jsonObject5 = new JsonObject();
            jsonObject5.addProperty("key", friend.key());
            jsonObject5.addProperty("uuid", friend.uuid());
            jsonObject5.addProperty("name", friend.name());
            jsonObject5.addProperty("display", friend.displayName());
            int i = FriendManager.nameColour(friend);
            jsonObject5.addProperty("color", i < 0 ? null : String.format("#%06x", i));
            jsonObject5.addProperty("status", statusText(friend));
            jsonObject5.addProperty("statusColor", String.format("#%06x", statusRgb(friend)));
            jsonObject5.addProperty("online", online(friend));
            jsonObject5.addProperty("favourite", friend.favourite());
            jsonObject5.addProperty("addedAt", friend.addedAt());
            JsonObject jsonObject3 = new JsonObject();

            for (GuiData.Setting setting1 : FriendSettings.PER_FRIEND) {
                jsonObject3.add(setting1.name, GSON.toJsonTree(friend.option(setting1.name)));
            }

            jsonObject5.add("options", jsonObject3);
            jsonArray4.add(jsonObject5);
        }

        jsonObject.add("friends", jsonArray4);
        JsonArray jsonArray5 = new JsonArray();

        for (PresenceClient.Request request : PresenceClient.incomingRequests()) {
            JsonObject jsonObject6 = new JsonObject();
            jsonObject6.addProperty("uuid", request.uuid());
            jsonObject6.addProperty("name", request.name());
            jsonArray5.add(jsonObject6);
        }

        jsonObject.add("requests", jsonArray5);
        JsonArray jsonArray6 = new JsonArray();

        for (String string : PresenceClient.outgoingRequests()) {
            jsonArray6.add(string);
        }

        jsonObject.add("outgoing", jsonArray6);
        return GSON.toJson(jsonObject);
    }

    public static String apply(String string) {
        String string1 = null;
        boolean bl = true;

        try {
            JsonObject jsonObject = JsonParser.parseString(string).getAsJsonObject();
            String string2 = str(jsonObject, "action");
            label97:
            switch (string2) {
                case "add":
                    String string9 = str(jsonObject, "name").trim();
                    switch (FriendManager.add(null, string9)) {
                        case ADDED:
                            String string4 = String.valueOf(string9);
                            string1 = "Added " + string4;
                            break label97;
                        case ALREADY:
                            String string5 = String.valueOf(string9);
                            string1 = string5 + " is already a friend";
                            break label97;
                        default:
                            bl = false;
                            string1 = "That isn't a valid Minecraft name";
                            break label97;
                    }
                case "remove":
                    bl = FriendManager.removeByKey(str(jsonObject, "key"));
                    string1 = bl ? "Removed" : "Not found";
                    break;
                case "set":
                    FriendManager.setFriendOption(
                            str(jsonObject, "key"),
                            str(jsonObject, "option"),
                            value(jsonObject.get("value")));
                    break;
                case "global":
                    FriendManager.setSetting(
                            str(jsonObject, "option"), value(jsonObject.get("value")));
                    break;
                case "reset":
                    FriendManager.resetFriend(str(jsonObject, "key"));
                    break;
                case "clear":
                    FriendManager.clear();
                    string1 = "Friends list cleared";
                    break;
                case "request":
                    string1 = PresenceClient.sendRequest(str(jsonObject, "name"));
                    bl = string1 == null;
                    if (bl) {
                        String string6 = String.valueOf(str(jsonObject, "name"));
                        string1 = "Request sent to " + string6;
                    }
                    break;
                case "respond":
                    String string3 = str(jsonObject, "uuid");
                    boolean bl1 =
                            jsonObject.has("accept") && jsonObject.get("accept").getAsBoolean();

                    for (PresenceClient.Request request : PresenceClient.incomingRequests()) {
                        if (request.uuid().equals(string3)) {
                            PresenceClient.respond(request, bl1);
                            String string10;
                            if (bl1) {
                                String string7 = String.valueOf(request.name());
                                string10 = string7 + " is now your friend";
                            } else {
                                String string8 = String.valueOf(request.name());
                                string10 = "Declined " + string8;
                            }

                            string1 = string10;
                        }
                    }
                    break;
                case "cancel":
                    PresenceClient.cancelRequest(str(jsonObject, "name"));
                    break;
                default:
                    bl = false;
                    string1 = "Unknown action";
            }
        } catch (Exception exception) {
            bl = false;
            string1 = "Bad request";
        }

        JsonObject jsonObject1 = new JsonObject();
        jsonObject1.addProperty("ok", bl);
        if (string1 != null) {
            jsonObject1.addProperty("msg", string1);
        }

        jsonObject1.add("model", JsonParser.parseString(model()));
        return GSON.toJson(jsonObject1);
    }

    static boolean online(Friend friend) {
        return !PresenceClient.confirmed(friend)
                ? false
                : PresenceClient.onlineOnClarity(friend) || Friends.inCurrentServer(friend);
    }

    static String statusText(Friend friend) {
        if (!PresenceClient.confirmed(friend)) {
            return "Waiting for them to add you back";
        }

        if (Friends.nearby(friend)) {
            return "Nearby";
        }

        if (Friends.inCurrentServer(friend)) {
            return "In your server";
        }

        PresenceClient.Presence presence = PresenceClient.presenceOf(friend);
        if (presence != null && presence.online()) {
            String string =
                    switch (presence.status()) {
                        case "away" ->
                                "Away";
                        case "busy" ->
                                "Busy";
                        default -> "Online";
                    };
            String string4;
            if (presence.server() != null && !presence.server().isEmpty()) {
                String string2 = String.valueOf(presence.server());
                String string1 = String.valueOf(string);
                string4 = string1 + " on " + string2;
            } else {
                String string3 = String.valueOf(string);
                string4 = string3 + " on Clarity";
            }

            return string4;
        } else {
            return friend.hasUuid() ? "Offline" : "Not seen yet";
        }
    }

    static int statusRgb(Friend friend) {
        if (!PresenceClient.confirmed(friend)) {
            return 5922664;
        }

        if (!Friends.nearby(friend) && !Friends.inCurrentServer(friend)) {
            PresenceClient.Presence presence = PresenceClient.presenceOf(friend);
            if (presence != null && presence.online()) {
                return switch (presence.status()) {
                    case "away" ->
                            16103485;
                    case "busy" ->
                            16733296;
                    default -> 3921530;
                };
            } else {
                return 9080728;
            }
        } else {
            return 3921530;
        }
    }

    private static Object value(JsonElement jsonElement) {
        if (jsonElement != null && !jsonElement.isJsonNull() && jsonElement.isJsonPrimitive()) {
            JsonPrimitive jsonPrimitive = jsonElement.getAsJsonPrimitive();
            if (jsonPrimitive.isBoolean()) {
                return jsonPrimitive.getAsBoolean();
            } else {
                return jsonPrimitive.isNumber()
                        ? jsonPrimitive.getAsDouble()
                        : jsonPrimitive.getAsString();
            }
        } else {
            return null;
        }
    }

    private static String str(JsonObject jsonObject, String string) {
        return jsonObject.has(string) && !jsonObject.get(string).isJsonNull()
                ? jsonObject.get(string).getAsString()
                : "";
    }
}
