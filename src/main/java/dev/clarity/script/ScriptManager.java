package dev.clarity.script;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.clarity.EventStartAttack;
import need.clarity.lib.luau.LuaState;
import net.minecraft.network.chat.Component;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.stream.Stream;
import dev.clarity.Clarity;
import dev.clarity.PerAttackEvents;
import dev.clarity.PerFrameEvents;
import dev.clarity.PerPacketEvents;
import dev.clarity.PerPacketSendEvents;
import dev.clarity.PostPlayerTickEvents;
import dev.clarity.WorldRenderEvent;
import dev.clarity.event.EventPacketReceive;
import dev.clarity.event.EventPacketSend;
import need.clarity.lib.luau.util.NativeLibraryLoader;
import dev.clarity.modules.ModuleRegistry;
import dev.clarity.modules.movement.MoveFix;
import dev.clarity.modules.visual.Notifications;
import dev.clarity.util.ClResource;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundPlayerChatPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;

public final class ScriptManager {
    public static final int MAX_SOURCE = 262144;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final TreeMap<String, Script> SCRIPTS = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private static final Map<String, ScriptManager.Info> INFO = new HashMap<>();
    private static final Set<String> BLOCKED = ConcurrentHashMap.newKeySet();
    private static final Map<String, ArrayDeque<Long>> SAID = new HashMap<>();
    private static volatile Set<String> dropped = Set.of();
    private static volatile boolean wantsPackets;
    private static volatile boolean wantsChat;
    private static volatile boolean up;
    private static ExecutorService pool;
    private static Script scratch;
    private static boolean broken;
    private static boolean wasIn;
    private static String brokenWhy;
    private static long looked;
    private static long stored;
    private static Set<String> held = Set.of();
    private static volatile long revision;

    private ScriptManager() {}

    public static Path dir() {
        return FabricLoader.getInstance().getGameDir().resolve("clarity").resolve("scripts");
    }

    public static double time() {
        return System.nanoTime() / 1.0E9;
    }

    public static long revision() {
        return revision;
    }

    static void touch() {
        revision++;
    }

    public static String unavailable() {
        return broken ? brokenWhy : null;
    }

    public static void init() {
        if (!up) {
            up = true;
            pool =
                    Executors.newFixedThreadPool(
                            3,
                            runnable -> {
                                Thread thread = new Thread(runnable, "clarity-scripts");
                                thread.setDaemon(true);
                                return thread;
                            });
            NativeLibraryLoader.source(string -> ClResource.stream(ScriptManager.class, string));

            try {
                Files.createDirectories(dir());
            } catch (IOException iOException) {
            }

            loadInfo();
            PerFrameEvents.register(ScriptManager::frame);
            PerPacketEvents.register(ScriptManager::received);
            PerPacketSendEvents.register(ScriptManager::sending);
            PerAttackEvents.register(
                    eventStartAttack -> {
                        if (listening("attack")
                                && onMain()
                                && eventStartAttack.getTarget() != null) {
                            each(
                                    "attack",
                                    luaState -> Lua.push(luaState, eventStartAttack.getTarget()));
                        }
                    });
            WorldRenderEvent.register(
                    (poseStack, f) -> {
                        if (listening("world") || listening("wear")) {
                            LibDraw.world(
                                    poseStack,
                                    () -> {
                                        each("world", null);
                                        LibAct.wear();
                                    });
                        }
                    });
            PostPlayerTickEvents.register(
                    () -> {
                        if (listening("afterMove")) {
                            each("afterMove", null);
                        }
                    });
            ModuleRegistry.POST_MODULE_TICK.add(ScriptManager::tick);
            ScriptCloud.load();
            Modes.tick();
            held = ScriptGuard.crashedLastTime();
            scan(true);
            if (!held.isEmpty()) {
                held = Set.of();
                saveInfo();
            }

            Modes.tick();
            Mcp.init();
        }
    }

    public static void shutdown() {
        if (up) {
            up = false;

            for (Script script : List.copyOf(SCRIPTS.values())) {
                script.stop();
            }

            if (scratch != null) {
                scratch.stop();
            }

            Modes.shutdown();
            Looks.stop();
            ScriptGuard.clear();
            Storage.flush();
            saveInfo();
            pool.shutdown();
            Mcp.stop();
        }
    }

    private static boolean onMain() {
        return Minecraft.getInstance().isSameThread();
    }

    static void main(Runnable runnable) {
        Minecraft.getInstance()
                .execute(
                        () -> {
                            if (up) {
                                runnable.run();
                            }
                        });
    }

    static void io(ScriptManager.Job job) {
        Runnable runnable =
                () -> {
                    try {
                        job.run();
                    } catch (Exception exception) {
                        Clarity.LOGGER.warn("[Clarity] Script file job failed: {}", exception.toString());
                    }
                };
        if (pool.isShutdown()) {
            runnable.run();
        } else {
            pool.execute(runnable);
        }
    }

    static synchronized void write(Path path, String string) throws IOException {
        Files.createDirectories(path.getParent());
        String string1 = String.valueOf(String.valueOf(path.getFileName()));
        Path path1 = path.resolveSibling(string1 + ".tmp");
        Files.writeString(path1, string);

        try {
            Files.move(
                    path1,
                    path,
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException iOException) {
            Files.move(path1, path, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    public static String hash(String string) {
        try {
            return HexFormat.of()
                    .formatHex(
                            MessageDigest.getInstance("SHA-256")
                                    .digest(
                                            string.replace("\r\n", "\n")
                                                    .getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException noSuchAlgorithmException) {
            throw new IllegalStateException(noSuchAlgorithmException);
        }
    }

    public static List<Script> all() {
        return List.copyOf(SCRIPTS.values());
    }

    static List<Script> running() {
        ArrayList<Script> arrayList = new ArrayList<>();

        for (Script script : SCRIPTS.values()) {
            if (script.running()) {
                arrayList.add(script);
            }
        }

        if (scratch != null && scratch.running()) {
            arrayList.add(scratch);
        }

        return arrayList;
    }

    public static Script get(String string) {
        return string == null
                ? null
                : (string.equals("console") && scratch != null
                        ? scratch
                        : (Script) SCRIPTS.get(string));
    }

    public static ScriptManager.Info info(String string) {
        return INFO.computeIfAbsent(string, string1 -> new ScriptManager.Info());
    }

    static boolean granted(Script script, Perm perm) {
        ScriptManager.Info info = info(script.id);
        return info.granted.contains(perm.id)
                && (perm != Perm.WEB || info.sites.containsAll(script.header.sites()));
    }

    public static List<Perm> missing(Script script) {
        ArrayList<Perm> arrayList = new ArrayList<>();

        for (Perm perm : script.header.permissions()) {
            if (!granted(script, perm)) {
                arrayList.add(perm);
            }
        }

        return arrayList;
    }

    public static void allow(Script script) {
        ScriptManager.Info info = info(script.id);

        for (Perm perm : script.header.permissions()) {
            info.granted.add(perm.id);
        }

        info.sites.addAll(script.header.sites());
        info.enabled = true;
        saveInfo();
        start(script);
    }

    public static void revoke(Script script) {
        ScriptManager.Info info = info(script.id);
        info.granted.clear();
        info.sites.clear();
        saveInfo();
        if (script.running() && !script.header.permissions().isEmpty()) {
            start(script);
        }
    }

    public static void enable(Script script, boolean bl) {
        info(script.id).enabled = bl;
        saveInfo();
        if (bl) {
            start(script);
        } else if (script.state != Script.State.BLOCKED) {
            script.stop();
            script.state = Script.State.OFF;
            script.error = null;
            script.errorLine = 0;
        }

        changed();
    }

    static void start(Script script) {
        if (broken) {
            script.state = Script.State.ERROR;
            script.error = brokenWhy;
        } else if (BLOCKED.contains(hash(script.source))) {
            script.block("Clarity blocked this script because it is not safe");
            changed();
        } else {
            script.header = Header.parse(script.source, script.id);
            if (!missing(script).isEmpty()) {
                script.ask();
                changed();
            } else {
                ScriptGuard.starting(script);

                try {
                    script.start();
                } catch (LinkageError linkageError) {
                    broken = true;
                    brokenWhy = "Scripts do not work on this computer";
                    Clarity.LOGGER.error("[Clarity] The script engine could not start", linkageError);
                    script.state = Script.State.ERROR;
                    script.error = brokenWhy;
                }

                changed();
            }
        }
    }

    public static void reload(Script script) {
        info(script.id).enabled = true;
        saveInfo();
        start(script);
    }

    static void block(Collection<String> collection) {
        BLOCKED.addAll(collection);

        for (Script script : List.copyOf(SCRIPTS.values())) {
            if (script.state != Script.State.BLOCKED && BLOCKED.contains(hash(script.source))) {
                script.block("Clarity blocked this script because it is not safe");
                Notifications.push(script.header.name(), "Blocked because it is not safe", false);
            }
        }

        changed();
    }

    static void changed() {
        touch();
        packetsChanged();
    }

    static void packetsChanged() {
        HashSet<String> hashSet = new HashSet<>();
        boolean bl = false;
        boolean bl1 = false;

        for (Script script : running()) {
            hashSet.addAll(script.blockedPackets);
            bl |= script.handlers.containsKey("packetReceive");
            bl1 |= script.handlers.containsKey("chat");
        }

        dropped = Set.copyOf(hashSet);
        wantsPackets = bl;
        wantsChat = bl1;
    }

    public static String validName(String string) {
        String string1 = string == null ? "" : string.trim().replaceAll("(?i)\\.luau?$", "");
        if (string1.isEmpty()
                || string1.length() > 48
                || !string1.matches("[A-Za-z0-9][A-Za-z0-9 _.-]*")
                || string1.endsWith(".")
                || string1.endsWith(" ")) {
            return null;
        } else {
            return string1.matches("(?i)(con|prn|aux|nul|com\\d|lpt\\d|console)(\\..*)?") ? null : string1;
        }
    }

    private static Path file(String string) {
        Path path = dir();
        String string1 = String.valueOf(string);
        return path.resolve(string1 + ".luau");
    }

    public static Script save(String string, String string1) throws IOException {
        String string2 = validName(string);
        if (string2 == null) {
            throw new IOException("Use letters, numbers and spaces for the name");
        }

        if (string1.length() > 262144) {
            throw new IOException("A script can be at most 256 KB");
        }

        Script script = (Script) SCRIPTS.get(string2);
        if (script != null) {
            string2 = script.id;
        }

        write(file(string2), string1);
        ScriptManager.Info info = info(string2);
        info.modified = Files.getLastModifiedTime(file(string2)).toMillis();
        info.size = Files.size(file(string2));
        Script script1 = script;
        if (script1 == null) {
            script1 = new Script(string2, string1, false);
            SCRIPTS.put(string2, script1);
        } else {
            script1.source = string1;
            script1.header = Header.parse(string1, string2);
        }

        if (info.enabled) {
            start(script1);
        }

        changed();
        return script1;
    }

    static String clean(String string) {
        return string.startsWith("\ufeff") ? string.substring(1) : string;
    }

    static Script install(ScriptCloud.Meta meta, String string) throws IOException {
        Script script = ScriptCloud.installed(meta.id());
        String string1 = script == null ? null : script.id;
        if (string1 == null) {
            String string2 = validName(meta.name().replaceAll("[^A-Za-z0-9 _.-]", "").trim());
            if (string2 == null) {
                String string3 = String.valueOf(meta.id());
                string2 = "Script " + string3;
            }

            if (string2.length() > 40) {
                string2 = string2.substring(0, 40).trim();
            }

            string1 = string2;

            for (int i = 2; SCRIPTS.containsKey(string1); i++) {
                String string5 = String.valueOf(i);
                String string4 = String.valueOf(string2);
                string1 = string4 + " " + string5;
            }
        }

        ScriptManager.Info info = info(string1);
        if (!info.hash.equals(meta.hash())) {
            info.granted.clear();
            info.sites.clear();
        }

        info.enabled = false;
        if (script != null) {
            script.stop();
        }

        Script script1 = save(string1, string);
        info.cloud = meta.id();
        info.author = meta.ownerName();
        info.about = meta.description();
        info.hash = meta.hash();
        info.revision = meta.revision();
        info.mine = meta.mine();
        saveInfo();
        return script1;
    }

    public static void delete(Script script) {
        script.stop();
        SCRIPTS.remove(script.id);
        INFO.remove(script.id);
        Storage.forget(script.id);
        saveInfo();

        try {
            Path path = dir().resolve(".data").resolve(".trash");
            Files.createDirectories(path);
            if (Files.isRegularFile(file(script.id))) {
                Path path1 = file(script.id);
                String string2 = script.id;
                String string1 = String.valueOf(System.currentTimeMillis());
                String string = String.valueOf(string2);
                Files.move(
                        path1,
                        path.resolve(string + "-" + string1 + ".luau"),
                        StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException iOException) {
            Clarity.LOGGER.warn("[Clarity] Could not delete script {}", script.id);
        }

        changed();
    }

    public static Script run(String string) {
        if (scratch != null) {
            scratch.stop();
        }

        scratch = new Script("console", string, true);
        start(scratch);
        return scratch;
    }

    public static void stopRun() {
        if (scratch != null) {
            scratch.stop();
            changed();
        }
    }

    private static void scan(boolean bl) {
        LinkedHashMap<String, Path> linkedHashMap = new LinkedHashMap<>();

        try (Stream<Path> stream = Files.list(dir())) {
            for (Path path : (Iterable<Path>) stream.sorted()::iterator) {
                String string = path.getFileName().toString();
                if (string.toLowerCase(Locale.ROOT).endsWith(".luau")
                        && Files.isRegularFile(path)) {
                    String string1 = validName(string);
                    if (string1 != null) {
                        linkedHashMap.put(string1, path);
                    }
                }
            }
        } catch (IOException iOException1) {
            return;
        }

        boolean bl1 = false;

        for (Script script1 : List.copyOf(SCRIPTS.values())) {
            if (!linkedHashMap.containsKey(script1.id)) {
                script1.stop();
                SCRIPTS.remove(script1.id);
                bl1 = true;
            }
        }

        for (var entry : linkedHashMap.entrySet()) {
            try {
                long m = Files.getLastModifiedTime((Path) entry.getValue()).toMillis();
                long l = Files.size((Path) entry.getValue());
                ScriptManager.Info info = info((String) entry.getKey());
                Script script = (Script) SCRIPTS.get(entry.getKey());
                if ((script == null || info.modified != m || info.size != l) && l <= 262144L) {
                    String string2 = clean(Files.readString((Path) entry.getValue()));
                    info.modified = m;
                    info.size = l;
                    if (script == null) {
                        script = new Script((String) entry.getKey(), string2, false);
                        SCRIPTS.put(script.id, script);
                    } else {
                        if (script.source.equals(string2)) {
                            continue;
                        }

                        script.source = string2;
                        script.header = Header.parse(string2, script.id);
                    }

                    bl1 = true;
                    if (info.enabled && held.contains(script.id)) {
                        info.enabled = false;
                        ScriptGuard.held(script);
                    } else if (info.enabled) {
                        start(script);
                    }
                }
            } catch (IOException iOException) {
            }
        }

        if (bl1 || bl) {
            changed();
        }
    }

    private static void tick() {
        if (up) {
            boolean bl = Minecraft.getInstance().player != null;
            List<Script> list = running();
            if (bl != wasIn) {
                wasIn = bl;

                for (Script script : (Iterable<Script>) list) {
                    script.fire(bl ? "join" : "leave", null, null);
                }
            }

            Keys.tick();
            Modes.tick();
            LibAct.tick();
            boolean bl1 = false;

            for (Script script1 : (Iterable<Script>) list) {
                script1.tick();
                bl1 |= !script1.running();
            }

            if (bl1) {
                changed();
            }

            long l = System.currentTimeMillis();
            if (l - looked > 700L) {
                looked = l;
                scan(false);
                packetsChanged();
            }

            if (l - stored > 5000L) {
                stored = l;
                Storage.flush();
            }
        }
    }

    private static void frame() {
        if (up) {
            for (Script script : running()) {
                script.frame();
                script.fire("frame", null, null);
            }

            Looks.frame();
        }
    }

    static boolean listening(String string) {
        for (Script script : SCRIPTS.values()) {
            if (script.listens(string)) {
                return true;
            }
        }

        return scratch != null && scratch.listens(string);
    }

    private static void each(String string, Consumer<LuaState> consumer) {
        for (Script script : running()) {
            script.fire(string, null, consumer);
        }
    }

    public static void key(String string, boolean bl) {
        if (up
                && string != null
                && Minecraft.getInstance().gui.screen() == null
                && listening("key")) {
            each(
                    "key",
                    luaState -> {
                        luaState.pushString(string);
                        luaState.pushBoolean(bl);
                    });
        }
    }

    private static void received(EventPacketReceive eventPacketReceive) {
        Packet packet = eventPacketReceive.getPacket();
        if (up
                && packet instanceof Packet packet1
                && packet1.type().flow() == PacketFlow.CLIENTBOUND) {
            Set<String> set = dropped;
            if (!set.isEmpty()
                    && LibGame.Pkt.open(packet)
                    && set.contains(packet.getClass().getSimpleName())) {
                eventPacketReceive.cancel();
            } else {
                if (wantsChat) {
                    if (packet instanceof ClientboundSystemChatPacket clientboundSystemChatPacket
                            && !clientboundSystemChatPacket.overlay()) {
                        String string2 = clientboundSystemChatPacket.content().getString();
                        main(() -> said(string2, null));
                    } else if (packet
                            instanceof ClientboundPlayerChatPacket clientboundPlayerChatPacket) {
                        String string =
                                clientboundPlayerChatPacket
                                        .unsignedContent()
                                        .map(component -> component.getString())
                                        .orElseGet(
                                                () -> clientboundPlayerChatPacket.body().content());
                        String string1 = clientboundPlayerChatPacket.chatType().name().getString();
                        main(() -> said(string, string1));
                    }
                }

                GrimWatch.received(packet);
                if (wantsPackets && LibGame.Pkt.open(packet)) {
                    main(
                            () ->
                                    each(
                                            "packetReceive",
                                            luaState ->
                                                    Lua.push(luaState, new LibGame.Pkt(packet))));
                }
            }
        }
    }

    private static void said(String string, String string1) {
        each(
                "chat",
                luaState -> {
                    luaState.pushString(string);
                    if (string1 == null) {
                        luaState.pushNil();
                    } else {
                        luaState.pushString(string1);
                    }
                });
    }

    private static void sending(EventPacketSend eventPacketSend) {
        if (up && onMain() && LibGame.Pkt.open(eventPacketSend.getPacket())) {
            for (Script script : running()) {
                if (script.listens("packetSend")
                        && script.fire(
                                "packetSend",
                                null,
                                luaState ->
                                        Lua.push(
                                                luaState,
                                                new LibGame.Pkt(eventPacketSend.getPacket())))) {
                    eventPacketSend.cancel();
                }
            }

            if (!eventPacketSend.isCancelled()) {
                GrimWatch.sent(eventPacketSend.getPacket());
            }
        }
    }

    public static void input(MoveFix.EventMovementInput eventMovementInput) {
        if (up && listening("move")) {
            each("move", luaState -> Lua.push(luaState, eventMovementInput));
        }
    }

    public static boolean fixesMovement() {
        for (Script script : SCRIPTS.values()) {
            if (script.aim.fix && script.aim.active() && script.running()) {
                return true;
            }
        }

        return scratch != null && scratch.aim.fix && scratch.aim.active() && scratch.running();
    }

    static boolean mayChat(Script script) {
        ArrayDeque<Long> arrayDeque = SAID.computeIfAbsent(script.id, string -> new ArrayDeque<>());
        long l = System.currentTimeMillis();

        while (!arrayDeque.isEmpty() && l - arrayDeque.peekFirst() > 10000L) {
            arrayDeque.pollFirst();
        }

        if (arrayDeque.size() >= 10) {
            return false;
        }

        arrayDeque.addLast(l);
        return true;
    }

    private static Path infoFile() {
        return dir().resolve(".data").resolve(".scripts.json");
    }

    private static void loadInfo() {
        try {
            if (!Files.isRegularFile(infoFile())) {
                return;
            }

            for (var entry :
                    JsonParser.parseString(Files.readString(infoFile()))
                            .getAsJsonObject()
                            .entrySet()) {
                JsonObject jsonObject = ((JsonElement) entry.getValue()).getAsJsonObject();
                ScriptManager.Info info = new ScriptManager.Info();
                info.enabled =
                        jsonObject.has("enabled") && jsonObject.get("enabled").getAsBoolean();
                if (jsonObject.has("allowed")) {
                    for (JsonElement jsonElement : jsonObject.getAsJsonArray("allowed")) {
                        info.granted.add(jsonElement.getAsString());
                    }
                }

                if (jsonObject.has("sites")) {
                    for (JsonElement jsonElement1 : jsonObject.getAsJsonArray("sites")) {
                        info.sites.add(jsonElement1.getAsString());
                    }
                }

                info.cloud = text(jsonObject, "cloud");
                info.author = text(jsonObject, "author");
                info.about = text(jsonObject, "about");
                info.hash = text(jsonObject, "hash");
                info.mine = jsonObject.has("mine") && jsonObject.get("mine").getAsBoolean();
                info.revision = jsonObject.has("revision") ? jsonObject.get("revision").getAsInt() : 0;
                INFO.put((String) entry.getKey(), info);
            }
        } catch (Exception exception) {
            Clarity.LOGGER.warn("[Clarity] Could not read the script list: {}", exception.toString());
        }
    }

    private static String text(JsonObject jsonObject, String string) {
        return jsonObject.has(string) ? jsonObject.get(string).getAsString() : "";
    }

    public static void saveInfo() {
        JsonObject jsonObject = new JsonObject();

        for (Script script : SCRIPTS.values()) {
            ScriptManager.Info info = info(script.id);
            JsonObject jsonObject1 = new JsonObject();
            jsonObject1.addProperty("enabled", info.enabled);
            JsonArray jsonArray = new JsonArray();
            JsonArray jsonArray1 = new JsonArray();
            info.granted.forEach(jsonArray::add);
            info.sites.forEach(jsonArray1::add);
            jsonObject1.add("allowed", jsonArray);
            jsonObject1.add("sites", jsonArray1);
            if (!info.cloud.isEmpty()) {
                jsonObject1.addProperty("cloud", info.cloud);
                jsonObject1.addProperty("author", info.author);
                jsonObject1.addProperty("about", info.about);
                jsonObject1.addProperty("hash", info.hash);
                jsonObject1.addProperty("revision", info.revision);
                jsonObject1.addProperty("mine", info.mine);
            }

            jsonObject.add(script.id, jsonObject1);
        }

        String string = GSON.toJson(jsonObject);
        io(() -> write(infoFile(), string));
    }

    public static final class Info {
        public boolean enabled;
        public final Set<String> granted = new TreeSet<>();
        public final Set<String> sites = new TreeSet<>();
        public String cloud = "";
        public String author = "";
        public String about = "";
        public String hash = "";
        public int revision;
        public boolean mine;
        long modified;
        long size;
    }

    public interface Job {
        void run() throws Exception;
    }
}
