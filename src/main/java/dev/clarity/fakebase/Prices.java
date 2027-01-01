package dev.clarity.fakebase;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import dev.clarity.Clarity;
import dev.clarity.modules.visual.FakeSurroundings;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.item.component.ItemLore;

public final class Prices {
    private static final Pattern LINE = Pattern.compile("^[^\\p{L}\\p{N}]{0,6}\\$\\s*(\\p{N}[\\p{N}.,]*)\\s*([KMBTkmbt]?)\\s*$");
    private static final Map<String, Prices.Seen> SEEN = new TreeMap<>();
    private static final Map<String, Double> USUAL =
            Map.ofEntries(
                    Map.entry("elytra", 7.17962663E8),
                    Map.entry("totem_of_undying", 17800.0),
                    Map.entry("end_crystal", 16251.0),
                    Map.entry("ender_pearl", 60.0),
                    Map.entry("experience_bottle", 8497.0),
                    Map.entry("enchanted_golden_apple", 3050763.0),
                    Map.entry("golden_apple", 20835.0),
                    Map.entry("netherite_ingot", 1.9874234E7),
                    Map.entry("netherite_scrap", 8107632.0),
                    Map.entry("netherite_block", 1.8083257E8),
                    Map.entry("diamond_block", 95000.0),
                    Map.entry("emerald_block", 29950.0),
                    Map.entry("emerald", 1728.0),
                    Map.entry("diamond", 16681.0),
                    Map.entry("obsidian", 1017.0),
                    Map.entry("crying_obsidian", 15784.0),
                    Map.entry("respawn_anchor", 106406.0),
                    Map.entry("glowstone", 4653.0),
                    Map.entry("mace", 7289928.0),
                    Map.entry("firework_rocket", 485.0),
                    Map.entry("beacon", 156031.0),
                    Map.entry("nether_star", 96497.0),
                    Map.entry("ancient_debris", 1.0514909E7),
                    Map.entry("shulker_box", 30093.0),
                    Map.entry("golden_carrot", 2749.0),
                    Map.entry("cooked_beef", 7172.0),
                    Map.entry("netherite_sword", 1.4011838E7),
                    Map.entry("netherite_pickaxe", 5506650.0),
                    Map.entry("netherite_helmet", 1.4647975E7),
                    Map.entry("netherite_chestplate", 1.3274505E7),
                    Map.entry("redstone_block", 5100.0),
                    Map.entry("observer", 15373.0),
                    Map.entry("piston", 13720.0),
                    Map.entry("hopper", 12387.0),
                    Map.entry("slime_block", 610.0),
                    Map.entry("coal_block", 3891.0),
                    Map.entry("enchanted_book", 9158.0));
    private static List<Prices.Part> shape;
    private static boolean perStack = true;
    private static boolean loaded;
    private static boolean busy;

    private Prices() {}

    private static Path file() {
        return Schematic.folder().resolveSibling("item_prices.txt");
    }

    private static void load() {
        if (!loaded) {
            loaded = true;

            try {
                if (!Files.exists(file())) {
                    return;
                }

                for (String string : Files.readAllLines(file())) {
                    String[] strings = string.trim().split(" ");
                    if (strings.length == 2 && strings[0].equals("#per_stack")) {
                        perStack = Boolean.parseBoolean(strings[1]);
                    } else if (strings.length == 3) {
                        SEEN.put(
                                strings[0],
                                new Prices.Seen(
                                        Math.max(1, Integer.parseInt(strings[1])),
                                        Double.parseDouble(strings[2])));
                    }
                }
            } catch (Exception exception) {
                Clarity.LOGGER.warn("[Clarity] item prices", exception);
            }
        }
    }

    private static void save() {
        ArrayList<String> arrayList = new ArrayList<>();
        String string = String.valueOf(perStack);
        arrayList.add("#per_stack " + string);
        SEEN.forEach(
                (string1, seen) -> {
                    int i = seen.count;
                    String string4 = String.valueOf(seen.value);
                    String string3 = String.valueOf(i);
                    String string2 = String.valueOf(string1);
                    arrayList.add(string2 + " " + string3 + " " + string4);
                });

        try {
            Files.write(file(), arrayList);
        } catch (Exception exception) {
        }
    }

    private static String id(ItemStack itemStack) {
        return BuiltInRegistries.ITEM.getKey(itemStack.getItem()).getPath();
    }

    private static String key(ItemStack itemStack) {
        String string1;
        if (itemStack.isEnchanted()) {
            String string = String.valueOf(id(itemStack));
            string1 = string + "+";
        } else {
            string1 = id(itemStack);
        }

        return string1;
    }

    private static Component priceLine(ItemStack itemStack) {
        if (itemStack.isEmpty()) {
            return null;
        }

        ItemLore itemLore = (ItemLore) itemStack.get(DataComponents.LORE);
        if (itemLore == null) {
            return null;
        }

        for (Component component : itemLore.lines()) {
            if (LINE.matcher(component.getString()).matches()) {
                return component;
            }
        }

        return null;
    }

    public static void learn(ItemStack itemStack) {
        Component component = priceLine(itemStack);
        if (component != null) {
            load();
            ArrayList<Prices.Part> arrayList = new ArrayList<>();
            component.visitUnbounded(
                    (style, string) -> {
                        if (!string.isEmpty()) {
                            arrayList.add(new Prices.Part(string, style));
                        }

                        return Optional.empty();
                    },
                    Style.EMPTY);
            shape = arrayList;
            Matcher matcher = LINE.matcher(component.getString());
            if (matcher.matches()) {
                double d;
                try {
                    d =
                            Double.parseDouble(matcher.group(1).replace(",", ""))
                                    * unit(matcher.group(2));
                } catch (NumberFormatException numberFormatException) {
                    return;
                }

                Prices.Seen seen = new Prices.Seen(itemStack.getCount(), d);
                Prices.Seen seen1 = (Prices.Seen) SEEN.get(key(itemStack));
                if (!seen.equals(seen1)) {
                    if (seen1 != null
                            && seen1.count != seen.count
                            && d > 0.0
                            && seen1.value > 0.0) {
                        boolean bl = Math.abs(seen1.value / d - 1.0) < 0.02;
                        boolean bl1 =
                                Math.abs(seen1.value / seen1.count / (d / seen.count) - 1.0) < 0.06;
                        if (bl != bl1) {
                            perStack = bl1;
                        }
                    }

                    SEEN.put(key(itemStack), seen);
                    save();
                }
            }
        }
    }

    private static double unit(String string) {
        return switch (string.toUpperCase(Locale.ROOT)) {
            case "K" ->
                    1000.0;
            case "M" ->
                    1000000.0;
            case "B" -> 1.0E9;
            case "T" ->
                    1.0E12;
            default -> 1.0;
        };
    }

    public static ItemStack clean(ItemStack itemStack) {
        if (priceLine(itemStack) == null) {
            return itemStack;
        }

        var arrayList =
                new ArrayList<>(((ItemLore) itemStack.get(DataComponents.LORE)).lines());
        arrayList.removeIf(component -> LINE.matcher(component.getString()).matches());
        itemStack.set(
                DataComponents.LORE,
                arrayList.isEmpty() ? ItemLore.EMPTY : new ItemLore(arrayList));
        return itemStack;
    }

    private static boolean shown() {
        if (shape != null) {
            return true;
        }

        ServerData serverData = Minecraft.getInstance().getCurrentServer();
        return serverData != null && serverData.ip.toLowerCase(Locale.ROOT).contains("donutsmp");
    }

    public static double value(ItemStack itemStack) {
        if (itemStack.isEmpty()) {
            return 0.0;
        }

        load();
        Prices.Seen seen = (Prices.Seen) SEEN.get(key(itemStack));
        if (seen == null) {
            seen = (Prices.Seen) SEEN.get(id(itemStack));
        }

        if (seen != null) {
            return perStack ? seen.value / seen.count * itemStack.getCount() : seen.value;
        }

        String string = id(itemStack);
        Double double_ = (Double) USUAL.get(string.endsWith("_shulker_box") ? "shulker_box" : string);
        return double_ == null ? 0.0 : (perStack ? double_ * itemStack.getCount() : double_);
    }

    public static double sale(ItemStack itemStack) {
        return perStack ? value(itemStack) : value(itemStack) * itemStack.getCount();
    }

    public static String text(double d) {
        String[] strings = new String[] {"", "K", "M", "B", "T"};

        int i;
        for (i = 0; d >= 999.95 && i < strings.length - 1; i++) {
            d /= 1000.0;
        }

        String string = String.format(Locale.ROOT, i == 0 ? "%.0f" : "%.1f", d);
        String string3 =
                string.endsWith(".0") ? string.substring(0, string.length() - 2) : string;
        String string2 = String.valueOf(strings[i]);
        String string1 = String.valueOf(string3);
        return string1 + string2;
    }

    private static Component line(double d) {
        String string = text(d);
        if (shape == null) {
            Style style = Style.EMPTY.withItalic(false);
            MutableComponent mutableComponent1 =
                    Component.empty()
                            .append(
                                    Component.literal("~")
                                            .withStyle(style.withColor(ChatFormatting.GRAY)))
                            .append(
                                    Component.literal("$")
                                            .withStyle(style.withColor(ChatFormatting.GREEN)));
            String string1 = String.valueOf(string);
            return mutableComponent1.append(
                    Component.literal(" " + string1)
                            .withStyle(style.withColor(ChatFormatting.WHITE)));
        }

        MutableComponent mutableComponent = Component.empty();
        boolean bl = false;
        boolean bl1 = false;

        for (Prices.Part part : (Iterable<Prices.Part>) shape) {
            StringBuilder stringBuilder = new StringBuilder();

            for (char c : part.text.toCharArray()) {
                if (bl && (Character.isLetterOrDigit(c) || c == '.' || c == ',')) {
                    if (!bl1) {
                        stringBuilder.append(string);
                        bl1 = true;
                    }
                } else {
                    stringBuilder.append(c);
                }

                bl |= c == '$';
            }

            if (!stringBuilder.isEmpty()) {
                mutableComponent.append(
                        Component.literal(stringBuilder.toString()).withStyle(part.style));
            }
        }

        return mutableComponent;
    }

    public static List<Component> lines(
            ItemStack itemStack,
            TooltipContext tooltipContext,
            Player player,
            TooltipFlag tooltipFlag) {
        if (busy || itemStack.isEmpty() || !Minecraft.getInstance().isSameThread()) {
            return null;
        }

        if (priceLine(itemStack) != null) {
            learn(itemStack);
            return null;
        }

        if (FakeSurroundings.priced(itemStack) && shown()) {
            double d = value(itemStack);
            if (d <= 0.0) {
                return null;
            }

            ItemStack itemStack1 = itemStack.copy();
            ArrayList<Component> arrayList =
                    new ArrayList<>(
                            ((ItemLore) itemStack.getOrDefault(DataComponents.LORE, ItemLore.EMPTY))
                                    .lines());
            arrayList.add(line(d));
            itemStack1.set(DataComponents.LORE, new ItemLore(arrayList));
            busy = true;

            try {
                return itemStack1.getTooltipLines(tooltipContext, player, tooltipFlag);
            } finally {
                busy = false;
            }
        } else {
            return null;
        }
    }

    private record Part(String text, Style style) {}

    private record Seen(int count, double value) {}
}
