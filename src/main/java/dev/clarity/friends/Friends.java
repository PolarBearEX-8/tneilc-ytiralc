package dev.clarity.friends;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import dev.clarity.Unload;
import dev.clarity.friends.online.PresenceClient;
import dev.clarity.modules.visual.Notifications;
import dev.clarity.util.UiSounds;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public final class Friends {
    private static boolean registered = false;
    private static final Set<String> lastTab = new HashSet<>();
    private static final Set<String> lastNear = new HashSet<>();
    private static Object lastConnection;
    private static int tickCounter;

    private Friends() {}

    public static void init() {
        FriendManager.load();
        PresenceClient.init();
        if (!registered) {
            registered = true;
            ClientTickEvents.END_CLIENT_TICK.register(
                    (ClientTickEvents.EndTick)
                            minecraft -> {
                                if (!Unload.isUnloaded()) {
                                    try {
                                        tick(minecraft);
                                    } catch (Throwable throwable) {
                                    }
                                }
                            });
        }
    }

    public static void shutdown() {
        FriendManager.flushSync();
        PresenceClient.shutdown();
    }

    public static String uuidOf(Entity entity) {
        try {
            return entity.getUUID().toString();
        } catch (Throwable throwable) {
            return null;
        }
    }

    public static String nameOf(Player player) {
        try {
            return player.getGameProfile().name();
        } catch (Throwable throwable) {
            return null;
        }
    }

    public static Friend of(Entity entity) {
        if (Unload.isUnloaded()) {
            return null;
        } else if (entity instanceof Player player && FriendManager.enabled()) {
            Minecraft minecraft = Minecraft.getInstance();
            return minecraft != null && player == minecraft.player
                    ? null
                    : FriendManager.get(uuidOf(player), nameOf(player));
        } else {
            return null;
        }
    }

    public static boolean isFriend(Entity entity) {
        return of(entity) != null;
    }

    public static boolean isProtected(Entity entity) {
        if (Unload.isUnloaded()) {
            return false;
        } else if (entity instanceof Player player) {
            Minecraft minecraft = Minecraft.getInstance();
            return minecraft != null && player == minecraft.player
                    ? false
                    : FriendManager.isProtected(uuidOf(player), nameOf(player));
        } else {
            return false;
        }
    }

    public static boolean avoidExplosions(Entity entity) {
        if (Unload.isUnloaded()) {
            return false;
        } else {
            return entity instanceof Player player
                    ? FriendManager.avoidExplosions(uuidOf(player), nameOf(player))
                    : false;
        }
    }

    public static boolean blockHits(Entity entity) {
        if (Unload.isUnloaded()) {
            return false;
        } else {
            return entity instanceof Player player
                    ? FriendManager.blockHits(uuidOf(player), nameOf(player))
                    : false;
        }
    }

    public static List<Player> explosionSensitive(Minecraft minecraft, Vec3 vec3, double d) {
        if (minecraft.level != null && FriendManager.enabled() && FriendManager.count() != 0) {
            ArrayList<Player> arrayList = null;
            double e = d * d;

            for (Player player : minecraft.level.players()) {
                if (player != minecraft.player
                        && player.isAlive()
                        && !(player.position().distanceToSqr(vec3) > e)
                        && avoidExplosions(player)) {
                    if (arrayList == null) {
                        arrayList = new ArrayList<>(2);
                    }

                    arrayList.add(player);
                }
            }

            return arrayList == null ? List.of() : arrayList;
        } else {
            return List.of();
        }
    }

    public static Component decorate(Component component, Friend friend, String string) {
        if (friend != null && component != null) {
            int i = FriendManager.nameColour(friend);
            String string1 = friend.displayName();
            String string2 = FriendManager.tag(friend);
            boolean bl = !string1.equals(string);
            if (i < 0 && !bl && string2.isEmpty()) {
                return component;
            }

            String string3 = component.getString();
            int j = string != null && !string.isEmpty() ? string3.indexOf(string) : -1;
            Style style = component.getStyle();
            Style style1 = i >= 0 ? style.withColor(i) : style;
            Style style2 = Style.EMPTY.withColor(i >= 0 ? i : 5636095);
            MutableComponent mutableComponent = Component.empty();
            if (!string2.isEmpty()) {
                String string5 = String.valueOf(string2);
                mutableComponent.append(Component.literal(string5 + " ").setStyle(style2));
            }

            if (j < 0) {
                if (string2.isEmpty() && i < 0) {
                    return component;
                }

                mutableComponent.append(
                        i >= 0 && !bl ? component.copy().setStyle(style1) : component.copy());
                return mutableComponent;
            } else {
                if (j > 0) {
                    mutableComponent.append(
                            Component.literal(string3.substring(0, j)).setStyle(style));
                }

                mutableComponent.append(Component.literal(string1).setStyle(style1));
                String string4 = string3.substring(j + string.length());
                if (!string4.isEmpty()) {
                    mutableComponent.append(Component.literal(string4).setStyle(style));
                }

                return mutableComponent;
            }
        } else {
            return component;
        }
    }

    private static void tick(Minecraft minecraft) {
        PresenceClient.clientTick(minecraft);
        if (minecraft.player != null
                && minecraft.getConnection() != null
                && minecraft.level != null) {
            if (++tickCounter % 10 == 0) {
                if (FriendManager.enabled()) {
                    boolean bl = lastConnection != minecraft.getConnection();
                    lastConnection = minecraft.getConnection();
                    boolean bl1 = FriendManager.bool("Join Alerts");
                    HashSet<String> hashSet = new HashSet<>();

                    for (PlayerInfo playerInfo : minecraft.getConnection().getOnlinePlayers()) {
                        String string = playerInfo.getProfile().id().toString();
                        String string1 = playerInfo.getProfile().name();
                        FriendManager.observe(string, string1);
                        Friend friend = FriendManager.get(string, string1);
                        if (friend != null
                                && !string.equals(minecraft.player.getUUID().toString())) {
                            hashSet.add(friend.key());
                            if (!bl
                                    && bl1
                                    && friend.bool("Join Alerts")
                                    && !lastTab.contains(friend.key())) {
                                alert(friend.displayName(), "joined the server", true);
                            }
                        }
                    }

                    if (!bl && bl1) {
                        for (String string2 : (Iterable<String>) lastTab) {
                            if (!hashSet.contains(string2)) {
                                Friend friend1 = FriendManager.byKey(string2);
                                if (friend1 != null && friend1.bool("Join Alerts")) {
                                    alert(friend1.displayName(), "left the server", false);
                                }
                            }
                        }
                    }

                    lastTab.clear();
                    lastTab.addAll(hashSet);
                    HashSet<String> hashSet1 = new HashSet<>();

                    for (Player player : minecraft.level.players()) {
                        if (player != minecraft.player) {
                            Friend friend2 = FriendManager.get(uuidOf(player), nameOf(player));
                            if (friend2 != null) {
                                hashSet1.add(friend2.key());
                                if (!bl
                                        && bl1
                                        && friend2.bool("Join Alerts")
                                        && !lastNear.contains(friend2.key())) {
                                    alert(friend2.displayName(), "is nearby", true);
                                }
                            }
                        }
                    }

                    lastNear.clear();
                    lastNear.addAll(hashSet1);
                }
            }
        } else {
            lastTab.clear();
            lastNear.clear();
            lastConnection = null;
        }
    }

    public static boolean inCurrentServer(Friend friend) {
        return friend != null && lastTab.contains(friend.key());
    }

    public static boolean nearby(Friend friend) {
        return friend != null && lastNear.contains(friend.key());
    }

    public static void alert(String string, String string1, boolean bl) {
        alert(string, string1, bl, null);
    }

    public static void alert(String string, String string1, boolean bl, UiSounds.Sound sound) {
        if (sound != null) {
            UiSounds.play(sound);
        }

        try {
            Notifications notifications = Notifications.INSTANCE;
            if (notifications != null && notifications.isEnabled()) {
                Notifications.push(string, string1, bl, sound != null);
                return;
            }
        } catch (Throwable throwable) {
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null) {
            minecraft.execute(
                    () -> {
                        if (minecraft.player != null) {
                            LocalPlayer localPlayer = minecraft.player;
                            String string5 = String.valueOf(string1);
                            String string4 = String.valueOf(string);
                            localPlayer.sendSystemMessage(
                                    Component.literal("§b[Friends]§r " + string4 + " " + string5));
                        }
                    });
        }
    }
}
