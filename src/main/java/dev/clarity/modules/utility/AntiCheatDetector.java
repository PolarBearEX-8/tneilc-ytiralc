package dev.clarity.modules.utility;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import dev.clarity.PerPacketEvents;
import dev.clarity.event.EventPacketReceive;
import dev.clarity.modules.ModuleBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ClientboundPingPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundStartConfigurationPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.network.protocol.login.ClientboundLoginFinishedPacket;

public class AntiCheatDetector extends ModuleBase {
    private static AntiCheatDetector instance;
    private final List<String> detectedChannels = new CopyOnWriteArrayList<>();
    private final Queue<String> chatPending = new ConcurrentLinkedQueue<>();
    private final Map<String, Float> chatScores = new HashMap<>();
    private static final int CHAT_PENDING_CAP = 200;
    private static final int PING_CAP = 120;
    private volatile String serverBrand = "";
    private final List<Long> pingTimestamps = new CopyOnWriteArrayList<>();
    private final List<Integer> pingIds = new CopyOnWriteArrayList<>();
    private volatile int rubberbandCount = 0;
    private volatile int teleportCount = 0;
    private volatile boolean restart = true;
    private final Map<String, Float> confidenceMap = new ConcurrentHashMap<>();
    private static final int COLLECTION_TICKS = 100;
    private static final int REFRESH_TICKS = 200;
    private int ticks = 0;
    private boolean scanned = false;
    private String found = "";
    private float confidence = 0.0F;
    private volatile boolean forgetChat;
    private static final Map<String, AntiCheatDetector.ChannelSignature[]> CHANNEL_DB = new LinkedHashMap<>();
    private static final Map<String, String[]> CHAT_NAME_ALIASES = new LinkedHashMap<>();
    private static final Pattern[] EXPLICIT_PATTERNS =
            new Pattern[] {
                Pattern.compile("anticheat\\s+([a-z][a-z0-9+\\-]{2,24})"),
                Pattern.compile("(?:selected|switched to|running|powered by|using)\\s+([a-z][a-z0-9+\\-]{2,24})"),
                Pattern.compile("\\[\\s*([a-z][a-z0-9+\\-]{2,24})\\s*\\]\\s*[a-z0-9_]+\\s+(?:failed|was|has|triggered|flagged)"),
                Pattern.compile("^([a-z][a-z0-9+\\-]{2,24})\\s*[»>]"),
                Pattern.compile("(?:detected|flagged|caught|banned)\\s+by\\s+([a-z][a-z0-9+\\-]{2,24})"),
                Pattern.compile("([a-z][a-z0-9+\\-]{2,24})ac\\s+(?:detected|flagged|caught|banned|is|has)")
            };

    public AntiCheatDetector() {
        super("AC Detector", "HUD");
        instance = this;
        PerPacketEvents.register(this::onPacketReceive);
    }

    public static AntiCheatDetector getInstance() {
        return instance;
    }

    public static boolean active() {
        return instance != null && instance.isEnabled();
    }

    public boolean scanning() {
        return !this.scanned;
    }

    public float progress() {
        return Math.min(1.0F, this.ticks / 100.0F);
    }

    public String found() {
        return this.found;
    }

    public float confidence() {
        return this.confidence;
    }

    public float textSize() {
        return Math.max(8.0F, Math.min(30.0F, (Float) this.getSetting("Text Size", 12.5F)));
    }

    public boolean showConfidence() {
        return (Boolean) this.getSetting("Show Confidence", true);
    }

    public String anchor() {
        return (String) this.getSetting("Anchor", "Top Right");
    }

    public int offsetX() {
        return (int) ((Float) this.getSetting("X Offset", 14.0F)).floatValue();
    }

    public int offsetY() {
        return (int) ((Float) this.getSetting("Y Offset", 14.0F)).floatValue();
    }

    @Override
    public void onEnable() {
        this.restart = true;
    }

    @Override
    public void onDisable() {}

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null) {
            if (this.restart) {
                this.restart = false;
                this.ticks = 0;
                this.scanned = false;
                this.found = "";
                this.confidence = 0.0F;
                this.pingTimestamps.clear();
                this.pingIds.clear();
                this.rubberbandCount = this.teleportCount = 0;
            }

            this.ticks++;
            if (this.ticks == 20) {
                this.scanServerBrand();
            }

            if (this.ticks >= 100 && (!this.scanned || this.ticks % 200 == 0)) {
                this.rescoreFromRawSignals();
                String string = "";
                float f = 0.0F;

                for (Map.Entry<String, Float> entry : this.confidenceMap.entrySet()) {
                    if ((Float) entry.getValue() > f) {
                        f = (Float) entry.getValue();
                        string = (String) entry.getKey();
                    }
                }

                this.found = f >= 0.2F ? string : "";
                this.confidence = f >= 0.2F ? f : 0.0F;
                this.scanned = true;
            }
        }
    }

    private void onPacketReceive(EventPacketReceive eventPacketReceive) {
        Packet packet = eventPacketReceive.getPacket();
        if (packet != null) {
            if (packet instanceof ClientboundLoginFinishedPacket
                    || packet instanceof ClientboundStartConfigurationPacket) {
                this.forgetServer();
            } else if (packet
                    instanceof ClientboundCustomPayloadPacket clientboundCustomPayloadPacket) {
                try {
                    String string = clientboundCustomPayloadPacket.payload().type().id().toString();
                    if (!this.detectedChannels.contains(string)) {
                        this.detectedChannels.add(string);
                    }
                } catch (Throwable throwable) {
                }
            } else if (packet instanceof ClientboundPingPacket clientboundPingPacket) {
                if (!this.isEnabled()) {
                    return;
                }

                this.pingTimestamps.add(System.currentTimeMillis());
                this.pingIds.add(clientboundPingPacket.getId());

                while (this.pingTimestamps.size() > 120) {
                    this.pingTimestamps.remove(0);
                }

                while (this.pingIds.size() > 120) {
                    this.pingIds.remove(0);
                }
            } else if (packet instanceof ClientboundSystemChatPacket clientboundSystemChatPacket) {
                try {
                    String string1 =
                            clientboundSystemChatPacket
                                    .content()
                                    .getString()
                                    .toLowerCase(Locale.ROOT);
                    if (string1.isBlank()) {
                        return;
                    }

                    this.chatPending.add(string1);

                    while (this.chatPending.size() > 200) {
                        this.chatPending.poll();
                    }
                } catch (Throwable throwable1) {
                }
            } else if (packet instanceof ClientboundPlayerPositionPacket
                    && this.isEnabled()
                    && ++this.teleportCount > 1) {
                this.rubberbandCount++;
            }
        }
    }

    private void forgetServer() {
        this.detectedChannels.clear();
        this.chatPending.clear();
        this.serverBrand = "";
        this.restart = true;
        this.forgetChat = true;
    }

    private void rescoreFromRawSignals() {
        this.confidenceMap.clear();

        for (String string : (Iterable<String>) this.detectedChannels) {
            this.scoreChannel(string);
        }

        this.scorePingFingerprint();
        if (this.rubberbandCount > 2) {
            for (String string2 : List.of("Grim", "Polar", "Vulcan", "Intave")) {
                if (this.confidenceMap.containsKey(string2)) {
                    this.addConfidence(string2, 0.1F);
                }
            }
        }

        this.scanNetworkHost();
        if (this.forgetChat) {
            this.forgetChat = false;
            this.chatScores.clear();
        }

        String string1;
        while ((string1 = (String) this.chatPending.poll()) != null) {
            this.scoreChatMessage(string1);
        }

        for (Map.Entry<String, Float> entry : this.chatScores.entrySet()) {
            this.addConfidence((String) entry.getKey(), (Float) entry.getValue());
        }
    }

    private static void ch(String string, float f, String... strings) {
        AntiCheatDetector.ChannelSignature[] channelSignatures =
                new AntiCheatDetector.ChannelSignature[strings.length];

        for (int i = 0; i < strings.length; i++) {
            channelSignatures[i] =
                    new AntiCheatDetector.ChannelSignature(strings[i], f * (1.0F - i * 0.05F));
        }

        CHANNEL_DB.put(string, channelSignatures);
    }

    private static void alias(String string, String... strings) {
        CHAT_NAME_ALIASES.put(string, strings);
    }

    private void scoreChannel(String string) {
        String string1 = string.toLowerCase(Locale.ROOT);
        if (!string1.startsWith("minecraft:")
                && !string1.startsWith("fabric")
                && !string1.startsWith("fabric-")
                && !string1.startsWith("fml:")
                && !string1.startsWith("forge:")
                && !string1.startsWith("voicechat:")
                && !string1.startsWith("bungeecord")
                && !string1.equals("register")
                && !string1.equals("unregister")) {
            for (var entry : CHANNEL_DB.entrySet()) {
                for (AntiCheatDetector.ChannelSignature channelSignature :
                        (AntiCheatDetector.ChannelSignature[]) entry.getValue()) {
                    String string2 = channelSignature.channel.split(":")[0];
                    if (!string1.equals(channelSignature.channel)) {
                        String string3 = String.valueOf(string2);
                        if (!string1.startsWith(string3 + ":")) {
                            continue;
                        }
                    }

                    this.addConfidence((String) entry.getKey(), channelSignature.weight);
                }
            }
        }
    }

    private void scorePingFingerprint() {
        int i = this.pingTimestamps.size();
        if (i >= 5) {
            long l = (Long) this.pingTimestamps.get(i - 1) - (Long) this.pingTimestamps.get(0);
            if (l > 0L) {
                double d = i * 1000.0 / l;
                if (!(d < 3.0)) {
                    float f = d >= 15.0 ? 0.9F : (d >= 10.0 ? 0.8F : (d >= 5.0 ? 0.6F : 0.35F));
                    ArrayList<Integer> arrayList = new ArrayList<>(this.pingIds);
                    if (isGrimIdShape(arrayList)) {
                        this.addConfidence("Grim", Math.min(0.99F, f + 0.15F));
                    } else if (isPolarIdShape(arrayList)) {
                        this.addConfidence("Polar", f);
                    } else if (isIntaveIdShape(arrayList)) {
                        this.addConfidence("Intave", f);
                    } else {
                        this.addConfidence("Grim", f * 0.7F);
                    }
                }
            }
        }
    }

    private static boolean isGrimIdShape(List<Integer> list) {
        if (list.size() < 4) {
            return false;
        }

        int i = 0;
        int j = 0;

        for (int k = 0; k < list.size(); k++) {
            if ((Integer) list.get(k) < 0) {
                i++;
            }

            if (k > 0 && (Integer) list.get(k) == (Integer) list.get(k - 1) - 1) {
                j++;
            }
        }

        double e = (double) i / list.size();
        double d = (double) j / (list.size() - 1);
        return e >= 0.8 && d >= 0.5;
    }

    private static boolean isPolarIdShape(List<Integer> list) {
        if (list.size() < 6) {
            return false;
        }

        int i = 0;

        for (int j : (Iterable<Integer>) list) {
            if (j > 0) {
                i++;
            }
        }

        if (i < list.size() * 0.8) {
            return false;
        }

        double d = 0.0;

        for (int k : (Iterable<Integer>) list) {
            d += k;
        }

        d /= list.size();
        double e = 0.0;

        for (int l : (Iterable<Integer>) list) {
            e += (l - d) * (l - d);
        }

        e /= list.size();
        int m = 0;

        for (int n = 1; n < list.size(); n++) {
            if (Math.abs((Integer) list.get(n) - (Integer) list.get(n - 1)) <= 2) {
                m++;
            }
        }

        return Math.sqrt(e) > 50.0 && m < list.size() * 0.3;
    }

    private static boolean isIntaveIdShape(List<Integer> list) {
        if (list.size() < 6) {
            return false;
        }

        int i = 0;

        for (int j : (Iterable<Integer>) list) {
            if (j > 0 && j < 1024) {
                i++;
            }
        }

        return i >= list.size() * 0.8;
    }

    private void scanNetworkHost() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.player.connection != null) {
            try {
                ServerData serverData = minecraft.getCurrentServer();
                if (serverData != null) {
                    String string =
                            serverData.motd != null
                                    ? serverData.motd.getString().toLowerCase(Locale.ROOT)
                                    : "";
                    String string1 =
                            serverData.ip != null ? serverData.ip.toLowerCase(Locale.ROOT) : "";
                    this.scoreNetwork(string, string1);
                }
            } catch (Throwable throwable) {
            }
        }
    }

    private void scoreNetwork(String string, String string1) {
        LinkedHashMap<String, String> linkedHashMap = new LinkedHashMap<>();
        linkedHashMap.put("hypixel", "Watchdog");
        linkedHashMap.put("mineplex", "GWEN");
        linkedHashMap.put("cubecraft", "Sentinel");
        linkedHashMap.put("hive", "Sentinel");
        linkedHashMap.put("mmc", "Grim");
        linkedHashMap.put("pvpland", "Vulcan");
        linkedHashMap.put("jartex", "Polar");
        linkedHashMap.put("pika", "Polar");
        linkedHashMap.put("blocksmc", "Verus");
        linkedHashMap.put("veltpvp", "Grim");
        linkedHashMap.put("lunar", "Grim");
        linkedHashMap.put("2b2t", "NoCheatPlus");
        linkedHashMap.put("mccentral", "Vulcan");
        String string4 = String.valueOf(string1);
        String string3 = String.valueOf(string);
        String string2 = string3 + " " + string4;

        for (var entry : linkedHashMap.entrySet()) {
            if (string2.contains((CharSequence) entry.getKey())) {
                this.addConfidence((String) entry.getValue(), 0.7F);
            }
        }
    }

    private void scoreChatMessage(String string) {
        if (string != null && !string.isEmpty()) {
            String string1 = string.replaceAll("§[0-9a-fk-or]", "").trim();

            for (Pattern pattern : EXPLICIT_PATTERNS) {
                Matcher matcher = pattern.matcher(string1);

                while (matcher.find()) {
                    String string2 = this.resolveAlias(matcher.group(1).toLowerCase(Locale.ROOT));
                    if (string2 != null) {
                        this.addChat(string2, 0.5F);
                    }
                }
            }

            for (var entry : CHAT_NAME_ALIASES.entrySet()) {
                String string7 = (String) entry.getKey();

                for (String string3 : (String[]) entry.getValue()) {
                    String string4 = String.valueOf(string3);
                    if (!string1.contains("[" + string4 + "]")) {
                        String string5 = String.valueOf(string3);
                        if (!string1.contains(string5 + " »")) {
                            String string6 = String.valueOf(string3);
                            if (!string1.contains(string6 + " > ")) {
                                continue;
                            }
                        }
                    }

                    this.addChat(string7, 0.5F);
                }
            }

            if (string1.contains("watchdog")
                    || string1.contains("hacking") && string1.contains("hypixel")) {
                this.addChat("Watchdog", 0.65F);
            }
        }
    }

    private void addChat(String string, float f) {
        this.chatScores.merge(string, f, (float1, float2) -> Math.min(1.0F, float1 + float2));
    }

    private String resolveAlias(String string) {
        for (var entry : CHAT_NAME_ALIASES.entrySet()) {
            for (String string1 : (String[]) entry.getValue()) {
                if (string1.equalsIgnoreCase(string)) {
                    return (String) entry.getKey();
                }
            }
        }

        return null;
    }

    private void scanServerBrand() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.player.connection != null) {
            try {
                this.serverBrand = minecraft.player.connection.serverBrand();
                if (this.serverBrand == null) {
                    this.serverBrand = "";
                }
            } catch (Throwable throwable1) {
                try {
                    Field field = minecraft.player.connection.getClass().getDeclaredField("serverBrand");
                    field.setAccessible(true);
                    this.serverBrand = (String) field.get(minecraft.player.connection);
                    if (this.serverBrand == null) {
                        this.serverBrand = "";
                    }
                } catch (Throwable throwable) {
                    this.serverBrand = "";
                }
            }
        }
    }

    private void addConfidence(String string, float f) {
        this.confidenceMap.merge(string, f, (float1, float2) -> Math.min(1.0F, float1 + float2));
    }

    static {
        ch(
                "Grim",
                1.0F,
                "grim:update",
                "grim:sync",
                "grim:ping",
                "grim:main",
                "grim:payload",
                "grimac:update",
                "grimac:sync",
                "grimac:main",
                "grimac:payload",
                "grim:transaction");
        ch("Vulcan", 1.0F, "vulcan:main", "vulcan:payload", "vulcan:bungee", "vulcan:update", "vulcan:channel");
        ch("Polar", 1.0F, "polar:main", "polar:payload", "polar:handshake", "polar:polar");
        ch("Intave", 1.0F, "intave:main", "intave:event", "intave:payload");
        ch("Spartan", 0.95F, "spartan:main", "spartan:payload");
        ch("Verus", 1.0F, "verus:main", "verus:payload", "verus:verification");
        ch("Karhu", 1.0F, "karhu:main", "karhu:payload", "karhu:karhu");
        ch("Matrix", 0.95F, "matrix:main", "matrix:payload", "ncp:matrix");
        ch("NoCheatPlus", 0.9F, "nocheatplus:main", "ncp:main", "nocheatplus:nocheatplus");
        ch("AAC", 0.95F, "aac:main", "aac:payload", "aac:data");
        ch("Sentinel", 0.95F, "sentinel:main", "sentinel:payload");
        ch("Themis", 0.9F, "themis:main", "themis:payload");
        ch("Horizon", 0.9F, "horizon:main", "horizon:payload");
        ch("Hawk", 0.9F, "hawk:main", "hawk:payload", "hawkanticheat:main");
        ch("Negativity", 0.85F, "negativity:main", "negativity:payload");
        ch("TakaAntiCheat", 0.9F, "taka:main", "takaac:main", "takaanticheat:main");
        ch("Reflex", 0.9F, "reflex:main", "reflex:payload");
        ch("GodsEye", 0.9F, "godseye:main", "godseye:payload");
        ch("Wraith", 0.9F, "wraith:main", "wraith:payload");
        ch("Watchdog", 0.95F, "hypixel:main", "hypixel:watchdog", "hyp:wdmain");
        ch("KauriAC", 0.85F, "kauri:main", "kauri:payload");
        ch("Artemis", 0.85F, "artemis:main", "artemis:payload");
        ch("Frequency", 0.85F, "frequency:main", "frequency:payload");
        ch("Alice", 0.85F, "alice:main", "alice:payload");
        ch("Cobra", 0.85F, "cobra:main", "cobra:payload");
        ch("Hades", 0.8F, "hades:main", "hades:payload");
        ch("Warden", 0.8F, "warden:main", "warden:payload");
        ch("AntiAura", 0.8F, "antiaura:main");
        ch("Cerberus", 0.8F, "cerberus:main", "cerberus:payload");
        ch("Fairfight", 0.85F, "fairfight:main", "fairfight:payload");
        ch("Panda", 0.85F, "panda:main", "pandawire:main");
        alias("Grim", "grim", "grimac", "grim anticheat", "grim-anticheat");
        alias("Vulcan", "vulcan", "vulcan anticheat");
        alias("Polar", "polar", "polar anticheat");
        alias("Intave", "intave", "intave anticheat");
        alias("Spartan", "spartan", "spartan anticheat", "spartanepe");
        alias("Verus", "verus", "verus anticheat");
        alias("Karhu", "karhu", "karhu anticheat");
        alias("Matrix", "matrix", "matrix anticheat");
        alias("NoCheatPlus", "nocheatplus", "nocheat+", "ncp", "nocheat plus");
        alias("AAC", "aac", "advanced anticheat", "advanced anti cheat", "advanced anti-cheat");
        alias("Sentinel", "sentinel", "sentinel anticheat");
        alias("Watchdog", "watchdog");
        alias("Themis", "themis", "themis anticheat");
        alias("Horizon", "horizon", "horizon anticheat");
        alias("Hawk", "hawk", "hawk anticheat");
        alias("Negativity", "negativity");
        alias("TakaAntiCheat", "taka", "takaanticheat", "taka anticheat");
        alias("Reflex", "reflex", "reflex anticheat");
        alias("GodsEye", "godseye", "gods eye", "gods-eye");
        alias("Wraith", "wraith", "wraith anticheat");
        alias("KauriAC", "kauri", "kauri anticheat");
        alias("Artemis", "artemis", "artemis anticheat");
    }

    private record ChannelSignature(String channel, float weight) {}
}
