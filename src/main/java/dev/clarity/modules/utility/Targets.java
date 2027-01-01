package dev.clarity.modules.utility;

import net.minecraft.world.entity.Entity;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import dev.clarity.config.ClarityConfig;
import dev.clarity.friends.Friends;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.combat.AntiBot;
import dev.clarity.modules.visual.FakeSurroundings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;

public class Targets extends ModuleBase {
    private static Targets instance;
    private static final Map<LivingEntity, Long> lastHitTime = new WeakHashMap<>();
    public static final int TYPE_PLAYERS = 1;
    public static final int TYPE_MOBS = 2;
    public static final int TYPE_ENTITIES = 4;
    private static int typeMaskRev = Integer.MIN_VALUE;
    private static int typeMask = 1;
    public static final int ALLOW_PLAYERS = 1;
    public static final int ALLOW_HOSTILE = 2;
    public static final int ALLOW_PASSIVE = 4;

    public static void onHit(LivingEntity livingEntity) {
        lastHitTime.put(livingEntity, System.currentTimeMillis());
    }

    public Targets() {
        super("Targets", "Client");
        instance = this;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    public static boolean isTargetAllowed(LivingEntity livingEntity, Player player) {
        if (livingEntity == player) {
            return false;
        }

        if (livingEntity.isRemoved()) {
            return false;
        }

        if (AntiBot.isBot(livingEntity)) {
            return false;
        }

        if (FakeSurroundings.isFake(livingEntity)) {
            return false;
        }

        if (Friends.isProtected(livingEntity)) {
            return false;
        }

        boolean bl = getBool("Don't Target Dead", true);
        if (bl && livingEntity.getHealth() <= 0.0F) {
            return false;
        }

        if (getBool("Ignore Invisible", true) && livingEntity.isInvisible()) {
            return false;
        }

        if (livingEntity instanceof Player player1) {
            if (player1.isSpectator()) {
                return false;
            }

            if (getBool("Survival Only", true) && !isSurvivalLike(player1)) {
                return false;
            }
        }

        return isTypeAllowed(livingEntity);
    }

    private static boolean isSurvivalLike(Player player) {
        try {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.getConnection() == null) {
                return true;
            }

            PlayerInfo playerInfo = minecraft.getConnection().getPlayerInfo(player.getUUID());
            if (playerInfo == null) {
                return true;
            }

            GameType gameType = playerInfo.getGameMode();
            return gameType == null
                    ? true
                    : gameType == GameType.SURVIVAL || gameType == GameType.ADVENTURE;
        } catch (Throwable throwable) {
            return true;
        }
    }

    public static int typeMask() {
        int i = ClarityConfig.revision();
        if (i == typeMaskRev) {
            return typeMask;
        }

        int b = 1;

        try {
            JsonObject jsonObject = ClarityConfig.getCurrent().getAsJsonObject("Targets");
            JsonObject jsonObject1 =
                    jsonObject == null ? null : jsonObject.getAsJsonObject("values");
            JsonElement jsonElement = jsonObject1 == null ? null : jsonObject1.get("Targets");
            if (jsonElement != null && jsonElement.isJsonArray()) {
                b = 0;

                for (JsonElement jsonElement1 : jsonElement.getAsJsonArray()) {
                    if (jsonElement1.isJsonPrimitive()) {
                        switch (jsonElement1.getAsString()) {
                            case "Players":
                                b |= 1;
                                break;
                            case "Mobs":
                                b |= 2;
                                break;
                            case "Entities":
                                b |= 4;

                            default:
                                break;
                        }
                    }
                }
            }
        } catch (Exception exception) {
        }

        typeMask = b;
        typeMaskRev = i;
        return b;
    }

    public static boolean onlyPlayers() {
        return typeMask() == 1;
    }

    public static boolean isTypeAllowed(LivingEntity livingEntity) {
        int i = typeMask();
        if (livingEntity instanceof Player) {
            return (i & 1) != 0;
        } else {
            return livingEntity instanceof Mob ? (i & 2) != 0 : (i & 4) != 0;
        }
    }

    public static void collect(Minecraft minecraft, double d, Predicate<LivingEntity> predicate, List<? super LivingEntity> list) {
        if (minecraft.level != null && minecraft.player != null) {
            LocalPlayer localPlayer = minecraft.player;
            double e = d * d;
            if (onlyPlayers()) {
                for (Player player : minecraft.level.players()) {
                    if (player != localPlayer
                            && !(player.distanceToSqr(localPlayer) > e)
                            && isTargetAllowed(player, localPlayer)
                            && (predicate == null || predicate.test(player))) {
                        list.add(player);
                    }
                }
            } else if (typeMask() != 0) {
                AABB aABB = localPlayer.getBoundingBox().inflate(d);

                for (LivingEntity livingEntity :
                        minecraft.level.getEntitiesOfClass(LivingEntity.class, aABB)) {
                    if (livingEntity != localPlayer
                            && !(livingEntity.distanceToSqr(localPlayer) > e)
                            && isTargetAllowed(livingEntity, localPlayer)
                            && (predicate == null || predicate.test(livingEntity))) {
                        list.add(livingEntity);
                    }
                }
            }
        }
    }

    public static boolean isTypeAllowed(LivingEntity livingEntity, int i) {
        if (livingEntity instanceof Player && (i & 1) != 0) {
            return true;
        } else {
            return livingEntity instanceof Monster && (i & 2) != 0
                    ? true
                    : !(livingEntity instanceof Player)
                            && !(livingEntity instanceof Monster)
                            && (livingEntity instanceof Animal
                                    || livingEntity instanceof AmbientCreature
                                    || livingEntity instanceof Mob)
                            && (i & 4) != 0;
        }
    }

    public static LivingEntity getTarget(List<? extends Entity> list, Player player) {
        if (list != null && !list.isEmpty()) {
            boolean bl = getBool("Don't Target Dead", true);
            boolean bl1 = getBool("Ignore Invisible", true);
            boolean bl2 = getBool("Survival Only", true);
            ArrayList<LivingEntity> arrayList = new ArrayList<>();

            for (Entity candidate : list) {
                if (candidate instanceof LivingEntity livingEntity && isTypeAllowed(livingEntity)
                        && (!bl || !(livingEntity.getHealth() <= 0.0F))
                        && !Friends.isProtected(livingEntity)
                        && (!bl1 || !livingEntity.isInvisible())
                        && !(livingEntity instanceof Player player1
                                && (player1.isSpectator() || bl2 && !isSurvivalLike(player1)))) {
                    arrayList.add(livingEntity);
                }
            }

            if (arrayList.isEmpty()) {
                return null;
            }

            String string = getStr("Mode", "Nearest");

            return switch (string) {
                case "Lowest HP" ->
                        (LivingEntity)
                                arrayList.stream()
                                        .min(Comparator.comparingDouble(LivingEntity::getHealth))
                                        .orElse(null);
                case "Last Hit" ->
                        (LivingEntity)
                                arrayList.stream()
                                        .max(
                                                Comparator.comparingLong(
                                                        livingEntity1 ->
                                                                lastHitTime.getOrDefault(
                                                                        livingEntity1, 0L)))
                                        .orElse(null);
                default ->
                        (LivingEntity)
                                arrayList.stream()
                                        .min(
                                                Comparator.comparingDouble(
                                                        livingEntity1 ->
                                                                livingEntity1.distanceToSqr(
                                                                        player)))
                                        .orElse(null);
            };
        } else {
            return null;
        }
    }

    private static String getStr(String string, String string1) {
        return instance == null ? string1 : (String) instance.getSetting(string, string1);
    }

    private static boolean getBool(String string, boolean bl) {
        return instance == null ? bl : (Boolean) instance.getSetting(string, bl);
    }
}
