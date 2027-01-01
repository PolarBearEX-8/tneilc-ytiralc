package dev.clarity.modules.utility;

import com.mojang.brigadier.tree.CommandNode;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import dev.clarity.PerPacketEvents;
import dev.clarity.compat.CommandTree;
import dev.clarity.event.EventPacketReceive;
import dev.clarity.modules.ModuleBase;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientboundCommandSuggestionsPacket;
import net.minecraft.network.protocol.game.ClientboundStartConfigurationPacket;
import net.minecraft.network.protocol.game.ServerboundCommandSuggestionPacket;
import net.minecraft.network.protocol.game.ClientboundCommandSuggestionsPacket.Entry;
import net.minecraft.network.protocol.login.ClientboundLoginFinishedPacket;
import net.minecraft.resources.Identifier;

public class Plugins extends ModuleBase {
    private static final String[] QUERIES =
            new String[] {"/version ", "/bukkit:version ", "/ver ", "/about "};
    private static final Set<String> BUILT_IN =
            Set.of("minecraft", "bukkit", "spigot", "paper", "purpur", "brigadier");
    private static final Set<String> NOT_PLUGINS =
            Set.of(
                    "c",
                    "fml",
                    "forge",
                    "neoforge",
                    "bungeecord",
                    "velocity",
                    "register",
                    "unregister");
    private static final Map<String, String> CHANNEL_NAMES =
            Map.of(
                    "vv",
                    "ViaVersion",
                    "sr",
                    "SkinsRestorer",
                    "plasmo",
                    "PlasmoVoice",
                    "axiom",
                    "AxiomPaper",
                    "grim",
                    "GrimAC",
                    "worldedit",
                    "WorldEdit",
                    "luckperms",
                    "LuckPerms");
    private static final int MAX_CHANNELS = 256;
    private static final int FIRST_ID = 1129074688;
    private static final int TIMEOUT_TICKS = 60;
    private final Set<Integer> waiting = ConcurrentHashMap.newKeySet();
    private final Queue<String> suggested = new ConcurrentLinkedQueue<>();
    private final Set<String> channels = ConcurrentHashMap.newKeySet();
    private ClientPacketListener asked;
    private int nextId = 1129074688;
    private int ticks;

    public Plugins() {
        super("Plugins", "Utility");
        PerPacketEvents.register(this::onPacketReceive);
    }

    @Override
    public void onEnable() {
        this.reset();
    }

    @Override
    public void onDisable() {
        this.reset();
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientPacketListener clientPacketListener = minecraft.getConnection();
        if (minecraft.player != null
                && clientPacketListener != null
                && (this.asked == null || this.asked == clientPacketListener)) {
            if (this.asked == null) {
                this.ask(clientPacketListener);
            } else if (this.waiting.isEmpty() || ++this.ticks >= 60) {
                Collection<String> collection = this.collect(clientPacketListener);
                this.setEnabled(false);
                minecraft.gui.hud.getChat().addClientSystemMessage(format(collection));
            }
        } else {
            this.setEnabled(false);
        }
    }

    private void ask(ClientPacketListener clientPacketListener) {
        this.asked = clientPacketListener;
        int i = this.nextId;
        this.nextId = this.nextId + QUERIES.length;

        for (int j = 0; j < QUERIES.length; j++) {
            this.waiting.add(i + j);
        }

        for (int k = 0; k < QUERIES.length; k++) {
            clientPacketListener.send(new ServerboundCommandSuggestionPacket(i + k, QUERIES[k]));
        }
    }

    private void onPacketReceive(EventPacketReceive eventPacketReceive) {
        Packet packet = eventPacketReceive.getPacket();
        if (packet instanceof ClientboundLoginFinishedPacket
                || packet instanceof ClientboundStartConfigurationPacket) {
            this.channels.clear();
        } else if (packet
                instanceof ClientboundCustomPayloadPacket clientboundCustomPayloadPacket) {
            if (this.channels.size() < 256) {
                this.channels.add(
                        clientboundCustomPayloadPacket.payload().type().id().getNamespace());
            }
        } else if (packet
                instanceof
                ClientboundCommandSuggestionsPacket clientboundCommandSuggestionsPacket) {
            if (clientboundCommandSuggestionsPacket.id() >= 1129074688
                    && clientboundCommandSuggestionsPacket.id() < this.nextId) {
                eventPacketReceive.cancel();
                if (this.waiting.contains(clientboundCommandSuggestionsPacket.id())) {
                    for (var entry : clientboundCommandSuggestionsPacket.suggestions()) {
                        this.suggested.add(entry.text());
                    }

                    this.waiting.remove(clientboundCommandSuggestionsPacket.id());
                }
            }
        }
    }

    private Collection<String> collect(ClientPacketListener clientPacketListener) {
        HashSet<String> hashSet = new HashSet<>();

        for (PlayerInfo playerInfo : clientPacketListener.getOnlinePlayers()) {
            hashSet.add(playerInfo.getProfile().name().toLowerCase(Locale.ROOT));
        }

        TreeMap<String, String> treeMap = new TreeMap<>();

        for (String string : (Iterable<String>) this.suggested) {
            String string1 = string.toLowerCase(Locale.ROOT);
            if (!string.isBlank() && !hashSet.contains(string1)) {
                treeMap.putIfAbsent(string1, string);
            }
        }

        for (CommandNode commandNode : CommandTree.children(clientPacketListener)) {
            int i = commandNode.getName().indexOf(58);
            if (i > 0) {
                String string2 = commandNode.getName().substring(0, i);
                String string3 = string2.toLowerCase(Locale.ROOT);
                if (!BUILT_IN.contains(string3)) {
                    treeMap.putIfAbsent(string3, string2);
                }
            }
        }

        HashSet<String> hashSet1 = new HashSet<>(this.channels);

        try {
            for (Identifier identifier : ClientPlayNetworking.getSendable()) {
                hashSet1.add(identifier.getNamespace());
            }
        } catch (Throwable throwable) {
        }

        for (String string4 : (Iterable<String>) hashSet1) {
            if (!BUILT_IN.contains(string4)
                    && !NOT_PLUGINS.contains(string4)
                    && !string4.startsWith("fabric")) {
                String string5 = CHANNEL_NAMES.getOrDefault(string4, string4);
                treeMap.putIfAbsent(string5.toLowerCase(Locale.ROOT), string5);
            }
        }

        return treeMap.values();
    }

    private static Component format(Collection<String> collection) {
        if (collection.isEmpty()) {
            return Component.literal("No plugins found. The server may be hiding them.").withStyle(ChatFormatting.RED);
        }

        String string1 = String.valueOf(collection.size());
        MutableComponent mutableComponent = Component.literal("Plugins (" + string1 + "): ");
        boolean bl = true;

        for (String string : (Iterable<String>) collection) {
            if (!bl) {
                mutableComponent.append(", ");
            }

            mutableComponent.append(Component.literal(string).withStyle(ChatFormatting.GREEN));
            bl = false;
        }

        return mutableComponent;
    }

    private void reset() {
        this.waiting.clear();
        this.suggested.clear();
        this.asked = null;
        this.ticks = 0;
    }
}
