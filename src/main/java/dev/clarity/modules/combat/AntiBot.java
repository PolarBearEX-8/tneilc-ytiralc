package dev.clarity.modules.combat;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.utility.FakePlayer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class AntiBot extends ModuleBase {
    private static AntiBot instance;
    private static final Set<UUID> manuallyFlagged = ConcurrentHashMap.newKeySet();
    private static final Pattern VALID_NAME = Pattern.compile("^[.*]?[A-Za-z0-9_]{1,16}$");
    private static final int STRONG = 10;
    private static final int SPAWN_CLOSE_DIST_SQ = 36;
    private static final int JOIN_GRACE_TICKS = 60;
    private static final int ESTABLISHED_TICKS = 100;
    private static final int STILL_NPC_TICKS = 600;
    private final Map<Integer, AntiBot.Track> tracks = new HashMap<>();
    private final Map<Integer, Boolean> verdicts = new HashMap<>();
    private final Map<String, UUID> tabNames = new HashMap<>();
    private final Map<String, Integer> worldNames = new HashMap<>();
    private ClientLevel trackedLevel;
    private int tick;
    private int joinTick;
    private boolean tabReliable = true;

    public AntiBot() {
        super("Anti Bot", "Combat");
        instance = this;
    }

    @Override
    public void onDisable() {
        this.reset();
    }

    private void reset() {
        this.tracks.clear();
        this.verdicts.clear();
        this.tabNames.clear();
        this.worldNames.clear();
        this.trackedLevel = null;
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientPacketListener clientPacketListener = minecraft.getConnection();
        if (minecraft.level != null && minecraft.player != null && clientPacketListener != null) {
            if (minecraft.level != this.trackedLevel) {
                this.reset();
                this.trackedLevel = minecraft.level;
                this.joinTick = this.tick;
            }

            this.tick++;
            this.verdicts.clear();
            int i = 0;
            int j = 0;
            this.worldNames.clear();

            for (Player player : minecraft.level.players()) {
                if (player != minecraft.player) {
                    AntiBot.Track track = this.track(minecraft, player);
                    double d = player.getX() - track.x;
                    double e = player.getY() - track.y;
                    double f = player.getZ() - track.z;
                    if (d * d + e * e + f * f > 1.0E-4) {
                        track.stillTicks = 0;
                        track.x = player.getX();
                        track.y = player.getY();
                        track.z = player.getZ();
                    } else {
                        track.stillTicks++;
                    }

                    if (player.isSwinging() || player.hurtTime > 0) {
                        track.acted = true;
                    }

                    this.worldNames.merge(player.getGameProfile().name(), 1, Integer::sum);
                    if (this.tick - track.firstTick >= 100) {
                        i++;
                        if (clientPacketListener.getPlayerInfo(player.getUUID()) != null) {
                            j++;
                        }
                    }
                }
            }

            if ((this.tick & 15) == 0 || this.tabNames.isEmpty()) {
                this.tabNames.clear();

                for (PlayerInfo playerInfo : clientPacketListener.getOnlinePlayers()) {
                    this.tabNames.put(
                            playerInfo.getProfile().name().toLowerCase(Locale.ROOT),
                            playerInfo.getProfile().id());
                }
            }

            this.tabReliable =
                    i > 0 ? j * 5 >= i * 4 : clientPacketListener.getOnlinePlayers().size() < 60;
            if ((this.tick & 63) == 0) {
                this.tracks
                        .keySet()
                        .removeIf(integer -> minecraft.level.getEntity(integer) == null);
            }
        } else {
            this.reset();
        }
    }

    private AntiBot.Track track(Minecraft minecraft, Player player) {
        AntiBot.Track track = (AntiBot.Track) this.tracks.get(player.getId());
        if (track != null) {
            return track;
        }

        track = new AntiBot.Track();
        track.firstTick = this.tick;
        track.x = player.getX();
        track.y = player.getY();
        track.z = player.getZ();
        track.spawnedClose =
                this.tick - this.joinTick > 60
                        && minecraft.player != null
                        && player.distanceToSqr(minecraft.player) <= 36.0;
        this.tracks.put(player.getId(), track);
        return track;
    }

    public static boolean isBot(LivingEntity livingEntity) {
        AntiBot antiBot = instance;
        if (antiBot == null || !antiBot.isEnabled()) {
            return false;
        }

        if (livingEntity instanceof Player player) {
            Minecraft minecraft = Minecraft.getInstance();
            if (livingEntity == minecraft.player) {
                return false;
            }

            if (FakePlayer.isFake(livingEntity)) {
                return false;
            }

            if (manuallyFlagged.contains(livingEntity.getUUID())) {
                return true;
            }

            if (minecraft.level != null && minecraft.getConnection() != null) {
                Boolean boolean_ = (Boolean) antiBot.verdicts.get(livingEntity.getId());
                if (boolean_ != null) {
                    return boolean_;
                }

                boolean bl = antiBot.score(minecraft, player) >= antiBot.threshold();
                antiBot.verdicts.put(livingEntity.getId(), bl);
                return bl;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private int threshold() {
        return switch ((String) this.getSetting("Mode", "Balanced")) {
            case "Lenient" -> 10;
            case "Strict" -> 4;
            default -> 6;
        };
    }

    private int score(Minecraft minecraft, Player player) {
        UUID uUID = player.getUUID();
        int i = uUID.version();
        if (i == 2) {
            return 10;
        }

        String string = player.getGameProfile().name();
        if (string != null && VALID_NAME.matcher(string).matches()) {
            UUID uUID1 = (UUID) this.tabNames.get(string.toLowerCase(Locale.ROOT));
            if (uUID1 != null && !uUID1.equals(uUID)) {
                return 10;
            }

            PlayerInfo playerInfo = minecraft.getConnection().getPlayerInfo(uUID);
            if (playerInfo == null && this.worldNames.getOrDefault(string, 0) > 1) {
                return 10;
            }

            AntiBot.Track track = this.track(minecraft, player);
            int j = 0;
            if (playerInfo == null) {
                j += this.tabReliable ? 6 : 2;
            }

            if (track.spawnedClose) {
                j += 3;
            }

            if (player.isInvisible() && this.tick - track.firstTick < 100) {
                j += 3;
            }

            if (track.stillTicks >= 600 && !track.acted) {
                j += 3;
            }

            if (i != 3 && i != 4) {
                j += 2;
            }

            if (playerInfo != null && playerInfo.getLatency() == 0) {
                j++;
            }

            return j;
        } else {
            return 10;
        }
    }

    public static void toggleManualFlag(UUID uUID) {
        if (!manuallyFlagged.remove(uUID)) {
            manuallyFlagged.add(uUID);
        }
    }

    public static void clearManualFlags() {
        manuallyFlagged.clear();
    }

    private static final class Track {
        int firstTick;
        boolean spawnedClose;
        double x;
        double y;
        double z;
        int stillTicks;
        boolean acted;
    }
}
