package dev.clarity.fakebase;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.numbers.FixedFormat;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;

public final class Money {
    private static final Pattern MONEY = Pattern.compile("\\$(?:\\s|§.)*(\\d[\\d.,]*\\s*[KMBTkmbt]?)(?![\\p{L}\\d])");
    private static final long RECHECK = 250000000L;
    private static final List<Money.Edit> EDITS = new ArrayList<>();
    private static double extra;
    private static Scoreboard board;
    private static PlayerTeam team;
    private static String owner;
    private static long checked;

    private Money() {}

    public static void add(double d) {
        extra += d;
        checked = 0L;
    }

    public static void clear() {
        extra = 0.0;
        undo();
    }

    public static void frame() {
        if (!(extra <= 0.0)) {
            ClientLevel clientLevel = Minecraft.getInstance().level;
            if (clientLevel != null) {
                apply(clientLevel.getScoreboard(), System.nanoTime());
            }
        }
    }

    static void apply(Scoreboard scoreboard, long l) {
        if (checked == 0L || l - checked >= 250000000L || scoreboard != board || !intact()) {
            undo();
            checked = l;
            board = scoreboard;
            Objective objective = scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
            if (objective != null) {
                for (var playerScoreEntry : scoreboard.listPlayerScores(objective)) {
                    if (!playerScoreEntry.isHidden()
                            && edit(scoreboard, objective, playerScoreEntry)) {
                        return;
                    }
                }
            }
        }
    }

    private static boolean intact() {
        if (EDITS.isEmpty()) {
            return true;
        }

        if (owner != null && board.getPlayersTeam(owner) != team) {
            return false;
        }

        for (Money.Edit edit : (Iterable<Money.Edit>) EDITS) {
            if (edit.slot.get.get() != edit.ours) {
                return false;
            }
        }

        return true;
    }

    private static void undo() {
        for (Money.Edit edit : (Iterable<Money.Edit>) EDITS) {
            if (edit.slot.get.get() == edit.ours) {
                edit.slot.undo.run();
            }
        }

        EDITS.clear();
        owner = null;
        team = null;
    }

    private static boolean edit(
            Scoreboard scoreboard, Objective objective, PlayerScoreEntry playerScoreEntry) {
        PlayerTeam playerTeam = scoreboard.getPlayersTeam(playerScoreEntry.owner());
        ScoreAccess scoreAccess =
                scoreboard.getOrCreatePlayerScore(
                        ScoreHolder.forNameOnly(playerScoreEntry.owner()), objective, true);
        ArrayList<Money.Slot> arrayList = new ArrayList<>();
        if (playerTeam != null) {
            Component component = playerTeam.getPlayerPrefix();
            arrayList.add(
                    new Money.Slot(
                            playerTeam::getPlayerPrefix,
                            playerTeam::setPlayerPrefix,
                            () -> playerTeam.setPlayerPrefix(component)));
        }

        Component component4 = playerScoreEntry.display();
        arrayList.add(
                new Money.Slot(
                        () ->
                                scoreAccess.display() == null
                                        ? playerScoreEntry.ownerName()
                                        : scoreAccess.display(),
                        scoreAccess::display,
                        () -> scoreAccess.display(component4)));
        if (playerTeam != null) {
            Component component1 = playerTeam.getPlayerSuffix();
            arrayList.add(
                    new Money.Slot(
                            playerTeam::getPlayerSuffix,
                            playerTeam::setPlayerSuffix,
                            () -> playerTeam.setPlayerSuffix(component1)));
        }

        if (playerScoreEntry.numberFormatOverride() instanceof FixedFormat fixedFormat) {
            Component[] components = new Component[] {fixedFormat.format(0)};
            arrayList.add(
                    new Money.Slot(
                            () -> components[0],
                            component5 -> {
                                components[0] = component5;
                                scoreAccess.numberFormatOverride(new FixedFormat(component5));
                            },
                            () -> scoreAccess.numberFormatOverride(fixedFormat)));
        }

        ArrayList<Component> arrayList1 = new ArrayList<>();
        StringBuilder stringBuilder = new StringBuilder();

        for (Money.Slot slot : (Iterable<Money.Slot>) arrayList) {
            Component component2 = (Component) slot.get.get();
            arrayList1.add(component2);
            stringBuilder.append(component2.getString());
        }

        Matcher matcher = MONEY.matcher(stringBuilder);
        if (!matcher.find()) {
            return false;
        }

        String string = raise(matcher.group(1));
        if (string == null) {
            return false;
        }

        owner = playerScoreEntry.owner();
        team = playerTeam;
        int o = matcher.start(1);
        int i = matcher.end(1);
        int j = 0;

        for (int k = 0; k < arrayList.size(); k++) {
            int l = ((Component) arrayList1.get(k)).getString().length();
            int m = Math.max(o - j, 0);
            int n = Math.min(i - j, l);
            if (m < n) {
                Component component3 =
                        splice((Component) arrayList1.get(k), m, n, o >= j ? string : "");
                ((Money.Slot) arrayList.get(k)).set.accept(component3);
                EDITS.add(new Money.Edit((Money.Slot) arrayList.get(k), component3));
            }

            j += l;
        }

        return true;
    }

    private static String raise(String string) {
        String string1 = string.replaceAll("\\s", "");
        char c = Character.toUpperCase(string1.charAt(string1.length() - 1));
        int i = "KMBT".indexOf(c) + 1;
        String string2 =
                (i > 0 ? string1.substring(0, string1.length() - 1) : string1)
                        .replace(",", "");

        double d;
        try {
            d = Double.parseDouble(string2);
        } catch (NumberFormatException numberFormatException) {
            return null;
        }

        d = d * Math.pow(1000.0, i) + extra;
        if (i == 0 && string1.indexOf(44) >= 0) {
            return String.format(Locale.ROOT, "%,.0f", d);
        }

        int j = string2.indexOf(46);
        int k = Math.max(1, j < 0 ? 0 : string2.length() - j - 1);
        int l = 0;

        for (double e = 1000.0 - 0.5 * Math.pow(10.0, -k); d >= e && l < 4; l++) {
            d /= 1000.0;
        }

        Locale locale = Locale.ROOT;
        String string5 = String.valueOf(l == 0 ? 0 : k);
        String string3 = String.format(locale, "%." + string5 + "f", d);
        if (string3.indexOf(46) >= 0) {
            string3 = string3.replaceAll("\\.?0+$", "");
        }

        String string4 = l == 0 ? "" : "KMBT".substring(l - 1, l);
        String string7 =
                String.valueOf(
                        Character.isLowerCase(string1.charAt(string1.length() - 1))
                                ? string4.toLowerCase(Locale.ROOT)
                                : string4);
        String string6 = String.valueOf(string3);
        return string6 + string7;
    }

    private static Component splice(Component component, int i, int j, String string) {
        MutableComponent mutableComponent = Component.empty();
        int[] k = new int[] {0};
        boolean[] bl = new boolean[] {false};
        component.visitUnbounded(
                (style, string2) -> {
                    int o = k[0];
                    int p = o + string2.length();
                    k[0] = p;
                    StringBuilder stringBuilder = new StringBuilder();
                    if (o < i) {
                        stringBuilder.append(string2, 0, Math.min(i, p) - o);
                    }

                    if (!bl[0] && p > i) {
                        stringBuilder.append(string);
                        bl[0] = true;
                    }

                    if (p > j) {
                        stringBuilder.append(string2, Math.max(j, o) - o, string2.length());
                    }

                    if (!stringBuilder.isEmpty()) {
                        mutableComponent.append(
                                Component.literal(stringBuilder.toString()).withStyle(style));
                    }

                    return Optional.empty();
                },
                Style.EMPTY);
        return mutableComponent;
    }

    private record Edit(Money.Slot slot, Component ours) {}

    private record Slot(Supplier<Component> get, Consumer<Component> set, Runnable undo) {}
}
