package dev.clarity.modules.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import dev.clarity.friends.Friends;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.ModuleRegistry;
import dev.clarity.util.ClResource;
import dev.clarity.util.DiscordIpc;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public class DiscordRPC extends ModuleBase {
    public static DiscordRPC INSTANCE;
    private final DiscordIpc ipc = new DiscordIpc();
    private long sessionStart = System.currentTimeMillis();
    private long serverStart = 0L;
    private String lastServer = "";
    private String lastSig = "";
    private int tick = 0;
    private DiscordIpc.State shownState = DiscordIpc.State.OFF;
    private static String builtIn;

    public DiscordRPC() {
        super("Discord RPC", "Client");
        INSTANCE = this;
    }

    private String appId() {
        String string =
                ((String) this.getSetting("Custom App ID", (String) this.getSetting("Application ID", ""))).trim();
        return string.matches("\\d{15,21}") ? string : builtInId();
    }

    public static String builtInId() {
        if (builtIn != null) {
            return builtIn;
        }

        String string = "";

        try (InputStream inputStream = ClResource.stream(DiscordRPC.class, "/assets/clarity/discord_app_id.txt")) {
            if (inputStream != null) {
                for (String string1 :
                        new String(inputStream.readAllBytes(), StandardCharsets.UTF_8)
                                .split("\\R")) {
                    String string2 = string1.trim();
                    if (string2.matches("\\d{15,21}")) {
                        string = string2;
                        break;
                    }
                }
            }
        } catch (Exception exception) {
        }

        builtIn = string;
        return string;
    }

    @Override
    public void onEnable() {
        this.sessionStart = System.currentTimeMillis();
        this.lastSig = "";
        String string = this.appId();
        if (!string.matches("\\d{15,21}")) {
            note("Discord RPC: this build has no Application ID (see discord_app_id.txt)", false);
        } else {
            this.ipc.start(string);
        }
    }

    @Override
    public void onDisable() {
        this.ipc.stop();
        this.shownState = DiscordIpc.State.OFF;
    }

    public DiscordIpc.State state() {
        return this.ipc.state();
    }

    public String status() {
        return switch (this.ipc.state()) {
            case CONNECTED -> {
                String string3;
                if (this.ipc.user().isEmpty()) {
                    string3 = "";
                } else {
                    String string = String.valueOf(this.ipc.user());
                    string3 = " as " + string;
                }

                String string1 = String.valueOf(string3);
                yield "Connected" + string1;
            }
            case CONNECTING -> "Connecting…";
            case NO_DISCORD -> this.ipc.lastError();
            case ERROR -> {
                String string2 = String.valueOf(this.ipc.lastError());
                yield "Error: " + string2;
            }
            default -> "Off";
        };
    }

    @Override
    public void onTick() {
        if (this.isEnabled()) {
            DiscordIpc.State state = this.ipc.state();
            if (state != this.shownState) {
                if (state == DiscordIpc.State.CONNECTED) {
                    String string4;
                    if (this.ipc.user().isEmpty()) {
                        string4 = "";
                    } else {
                        String string1 = String.valueOf(this.ipc.user());
                        string4 = " (" + string1 + ")";
                    }

                    String string2 = String.valueOf(string4);
                    note("Discord RPC connected" + string2, true);
                } else if (state == DiscordIpc.State.NO_DISCORD
                        && this.shownState == DiscordIpc.State.CONNECTING) {
                    note("Discord RPC: Discord not found", false);
                } else if (state == DiscordIpc.State.ERROR) {
                    String string3 = String.valueOf(this.ipc.lastError());
                    note("Discord RPC: " + string3, false);
                }

                this.shownState = state;
            }

            if (++this.tick % 20 == 0) {
                if (this.ipc.state() == DiscordIpc.State.OFF && this.appId().matches("\\d{15,21}")) {
                    this.ipc.start(this.appId());
                }

                JsonObject jsonObject = this.build(Minecraft.getInstance());
                String string = jsonObject.toString();
                if (!string.equals(this.lastSig)) {
                    this.lastSig = string;
                    this.ipc.setActivity(jsonObject);
                }
            }
        }
    }

    private JsonObject build(Minecraft minecraft) {
        String string = this.serverKey(minecraft);
        if (!string.equals(this.lastServer)) {
            this.lastServer = string;
            this.serverStart = System.currentTimeMillis();
        }

        JsonObject jsonObject = new JsonObject();
        put(
                jsonObject,
                "details",
                this.fill((String) this.getSetting("Details", "{status}"), minecraft));
        put(
                jsonObject,
                "state",
                this.fill((String) this.getSetting("State", "{health} · {ping}"), minecraft));
        String string1 = (String) this.getSetting("Timer", "Session");
        if (!"Off".equals(string1)) {
            JsonObject jsonObject1 = new JsonObject();
            jsonObject1.addProperty(
                    "start",
                    "Server".equals(string1) && minecraft.level != null
                            ? this.serverStart
                            : this.sessionStart);
            jsonObject.add("timestamps", jsonObject1);
        }

        JsonObject jsonObject3 = new JsonObject();
        put(jsonObject3, "large_image", ((String) this.getSetting("Large Image", "")).trim());
        put(
                jsonObject3,
                "large_text",
                this.fill((String) this.getSetting("Large Text", "Clarity {version}"), minecraft));
        put(jsonObject3, "small_image", ((String) this.getSetting("Small Image", "")).trim());
        put(
                jsonObject3,
                "small_text",
                this.fill((String) this.getSetting("Small Text", "{modules} modules on"), minecraft));
        if (jsonObject3.has("large_image") || jsonObject3.has("small_image")) {
            jsonObject.add("assets", jsonObject3);
        }

        JsonArray jsonArray = new JsonArray();

        for (int i = 1; i <= 2; i++) {
            String string4 = String.valueOf(i);
            String string2 = ((String) this.getSetting("Button " + string4 + " Label", "")).trim();
            String string5 = String.valueOf(i);
            String string3 = ((String) this.getSetting("Button " + string5 + " URL", "")).trim();
            if (!string2.isEmpty() && string3.matches("(?i)https?://\\S+")) {
                JsonObject jsonObject2 = new JsonObject();
                jsonObject2.addProperty("label", cut(string2, 32));
                jsonObject2.addProperty("url", string3);
                jsonArray.add(jsonObject2);
            }
        }

        if (!jsonArray.isEmpty()) {
            jsonObject.add("buttons", jsonArray);
        }

        jsonObject.addProperty("instance", false);
        return jsonObject;
    }

    private String fill(String string, Minecraft minecraft) {
        if (string != null && !string.isEmpty()) {
            boolean bl = minecraft.level != null && minecraft.player != null;
            String string1 = this.serverLabel(minecraft);
            String string6;
            if (!bl) {
                string6 = "In the main menu";
            } else if (minecraft.isLocalServer()) {
                string6 = "Singleplayer";
            } else {
                String string4 = String.valueOf(string1);
                string6 = "Playing on " + string4;
            }

            String string2 = string6;
            string6 =
                    string.replace("{status}", string2)
                            .replace("{server}", bl ? string1 : "Main menu")
                            .replace(
                                    "{players}",
                                    bl && minecraft.getConnection() != null
                                            ? String.valueOf(
                                                    minecraft
                                                            .getConnection()
                                                            .getOnlinePlayers()
                                                            .size())
                                            : "0")
                            .replace(
                                    "{health}",
                                    bl
                                            ? String.format(
                                                    Locale.ROOT,
                                                    "%.0f♥",
                                                    minecraft.player.getHealth() / 2.0F)
                                            : "")
                            .replace(
                                    "{hp}",
                                    bl
                                            ? String.format(
                                                    Locale.ROOT,
                                                    "%.0f",
                                                    minecraft.player.getHealth())
                                            : "")
                            .replace("{dimension}", bl ? dimension(minecraft) : "");
            String string7 = "{ping}";
            String string8;
            if (bl && !minecraft.isLocalServer()) {
                String string5 = String.valueOf(ping(minecraft));
                string8 = string5 + "ms";
            } else {
                string8 = "";
            }

            String string3 =
                    string6.replace(string7, string8)
                            .replace("{fps}", String.valueOf(minecraft.getFps()))
                            .replace(
                                    "{username}",
                                    minecraft.getUser() != null
                                            ? minecraft.getUser().getName()
                                            : "")
                            .replace("{modules}", String.valueOf(enabledModules()))
                            .replace("{version}", "2.1");
            return string3.replaceAll("(\\s*·\\s*)+$", "")
                    .replaceAll("^(\\s*·\\s*)+", "")
                    .replaceAll("(\\s*·\\s*){2,}", " · ")
                    .trim();
        } else {
            return "";
        }
    }

    private String serverKey(Minecraft minecraft) {
        if (minecraft.level == null) {
            return "";
        }

        if (minecraft.isLocalServer()) {
            return "local";
        }

        ServerData serverData = minecraft.getCurrentServer();
        return serverData == null ? "?" : serverData.ip;
    }

    private String serverLabel(Minecraft minecraft) {
        if ((Boolean) this.getSetting("Hide Server IP", false)) {
            return "Multiplayer";
        }

        ServerData serverData = minecraft.getCurrentServer();
        return serverData == null ? "Multiplayer" : serverData.ip;
    }

    private static String dimension(Minecraft minecraft) {
        try {
            var resourceKey = minecraft.level.dimension();
            if (resourceKey == Level.OVERWORLD) {
                return "Overworld";
            }

            if (resourceKey == Level.NETHER) {
                return "Nether";
            }

            if (resourceKey == Level.END) {
                return "The End";
            }
        } catch (Throwable throwable) {
        }

        return "";
    }

    private static int ping(Minecraft minecraft) {
        try {
            PlayerInfo playerInfo =
                    minecraft.getConnection().getPlayerInfo(minecraft.player.getUUID());
            return playerInfo == null ? 0 : playerInfo.getLatency();
        } catch (Throwable throwable) {
            return 0;
        }
    }

    private static int enabledModules() {
        int i = 0;

        try {
            for (ModuleBase moduleBase : ModuleRegistry.all()) {
                if (moduleBase.isEnabled()) {
                    i++;
                }
            }
        } catch (Throwable throwable) {
        }

        return i;
    }

    private static void put(JsonObject jsonObject, String string, String string1) {
        if (string1 != null) {
            string1 = string1.trim();
            if (string1.length() >= 2) {
                jsonObject.addProperty(string, cut(string1, 128));
            }
        }
    }

    private static String cut(String string, int i) {
        String string2;
        if (string.length() <= i) {
            string2 = string;
        } else {
            String string1 = String.valueOf(string.substring(0, i - 1));
            string2 = string1 + "…";
        }

        return string2;
    }

    private static void note(String string, boolean bl) {
        try {
            Friends.alert("Discord RPC", string.replace("Discord RPC: ", "").replace("Discord RPC ", ""), bl);
        } catch (Throwable throwable) {
        }
    }
}
