package dev.clarity.modules.visual;

import java.util.ArrayList;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;
import dev.clarity.modules.ModuleBase;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.numbers.NumberFormat;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

public class CustomScoreboard extends ModuleBase {
    public static CustomScoreboard INSTANCE;
    private static final Comparator<PlayerScoreEntry> ORDER =
            Comparator.comparing(PlayerScoreEntry::value)
                    .reversed()
                    .thenComparing(PlayerScoreEntry::owner, String.CASE_INSENSITIVE_ORDER);
    private static volatile CustomScoreboard.Snapshot snapshot;

    public CustomScoreboard() {
        super("Custom Scoreboard", "HUD");
        INSTANCE = this;
    }

    public static boolean active() {
        return INSTANCE != null && INSTANCE.isEnabled();
    }

    public static boolean bool(String string, boolean bl) {
        return INSTANCE == null ? bl : (Boolean) INSTANCE.getSetting(string, bl);
    }

    public static float num(String string, float f) {
        return INSTANCE == null ? f : (Float) INSTANCE.getSetting(string, f);
    }

    public static String str(String string, String string1) {
        return INSTANCE == null ? string1 : (String) INSTANCE.getSetting(string, string1);
    }

    public static CustomScoreboard.Snapshot current() {
        CustomScoreboard.Snapshot snapshotx = snapshot;
        return snapshotx != null && active() && System.currentTimeMillis() - snapshotx.at() <= 300L
                ? snapshotx
                : null;
    }

    public static boolean render(Object object, Objective objective) {
        if (active() && objective != null) {
            Scoreboard scoreboard = objective.getScoreboard();
            NumberFormat numberFormat =
                    objective.numberFormatOrDefault(StyledFormat.SIDEBAR_DEFAULT);
            ArrayList<CustomScoreboard.Row> arrayList = new ArrayList<>();
            scoreboard.listPlayerScores(objective).stream()
                    .filter(playerScoreEntry -> !playerScoreEntry.isHidden())
                    .sorted(ORDER)
                    .limit(15L)
                    .forEach(
                            playerScoreEntry -> {
                                PlayerTeam playerTeam =
                                        scoreboard.getPlayersTeam(playerScoreEntry.owner());
                                arrayList.add(
                                        new CustomScoreboard.Row(
                                                PlayerTeam.formatNameForTeam(
                                                        playerTeam, playerScoreEntry.ownerName()),
                                                playerScoreEntry.formatValue(numberFormat)));
                            });
            snapshot =
                    new CustomScoreboard.Snapshot(
                            objective.getDisplayName(), arrayList, System.currentTimeMillis());
            return true;
        } else {
            return false;
        }
    }

    public static int signature() {
        CustomScoreboard.Snapshot snapshotx = current();
        if (snapshotx == null) {
            return 0;
        }

        int i = snapshotx.title().getString().hashCode();

        for (CustomScoreboard.Row row : snapshotx.rows()) {
            i = i * 31 + row.name().getString().hashCode() * 7 + row.score().getString().hashCode();
        }

        return i;
    }

    public record Row(Component name, Component score) {}

    public record Snapshot(Component title, List<CustomScoreboard.Row> rows, long at) {}
}
