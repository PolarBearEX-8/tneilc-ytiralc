package dev.clarity.fakebase;

import net.minecraft.core.Holder;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.enchantment.Enchantment;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.Fireworks;

public final class Loot {
    private static final String[] KINDS =
            new String[] {
                "crystals",
                "crystals",
                "netherite",
                "netherite",
                "totems",
                "totems",
                "gapples",
                "xp",
                "pearls",
                "anchors",
                "elytra",
                "shulkers",
                "shulkers",
                "ingots",
                "blocks",
                "mace",
                "rockets",
                "books",
                "emeralds",
                "food",
                "redstone",
                "ores",
                "beacons",
                "potions",
                "obsidian"
            };
    private static final String[] BREWS =
            new String[] {"strong_healing", "long_fire_resistance", "strong_strength", "strong_swiftness", "long_invisibility", "strong_regeneration"};
    private static final Object[][] TOMES =
            new Object[][] {
                {"mending", 1},
                {"sharpness", 5},
                {"protection", 4},
                {"unbreaking", 3},
                {"efficiency", 5},
                {"fortune", 3},
                {"silk_touch", 1},
                {"looting", 3},
                {"feather_falling", 4}
            };

    private Loot() {}

    public static String kind(Random random) {
        return KINDS[random.nextInt(KINDS.length)];
    }

    public static ItemStack item(String string, int i) {
        Item item =
                (Item)
                        BuiltInRegistries.ITEM
                                .getOptional(Identifier.withDefaultNamespace(string))
                                .orElse(null);
        if (item == null) {
            return ItemStack.EMPTY;
        }

        ItemStack itemStack = new ItemStack(item);
        itemStack.setCount(Math.min(i, itemStack.getMaxStackSize()));
        return itemStack;
    }

    public static ItemStack item(String string, int i, Object... objects) {
        ItemStack itemStack = item(string, i);
        ClientLevel clientLevel = Minecraft.getInstance().level;
        if (clientLevel != null && !itemStack.isEmpty()) {
            var registry = clientLevel.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);

            for (int b = 0; b + 1 < objects.length; b += 2) {
                var resourceKey =
                        ResourceKey.create(
                                Registries.ENCHANTMENT,
                                Identifier.withDefaultNamespace((String) objects[b]));
                int j = (Integer) objects[b + 1];
                registry.get(resourceKey).ifPresent(reference -> itemStack.enchant(reference, j));
            }

            return itemStack;
        } else {
            return itemStack;
        }
    }

    private static ItemStack potion(String string, int i) {
        ItemStack itemStack = item(string, 1);
        BuiltInRegistries.POTION
                .get(Identifier.withDefaultNamespace(BREWS[i % BREWS.length]))
                .ifPresent(
                        reference ->
                                itemStack.set(
                                        DataComponents.POTION_CONTENTS,
                                        new PotionContents(reference)));
        return itemStack;
    }

    private static ItemStack book(int i) {
        Object[] objects = TOMES[i % TOMES.length];
        return item("enchanted_book", 1, objects[0], objects[1]);
    }

    public static ItemStack gear(int i) {
        return switch (i) {
            case 0 ->
                    item(
                            "netherite_helmet",
                            1,
                            "protection",
                            4,
                            "unbreaking",
                            3,
                            "mending",
                            1,
                            "respiration",
                            3,
                            "aqua_affinity",
                            1);
            case 1 -> item("netherite_chestplate", 1, "protection", 4, "unbreaking", 3, "mending", 1);
            case 2 -> item("netherite_leggings", 1, "blast_protection", 4, "unbreaking", 3, "mending", 1, "swift_sneak", 3);
            case 3 ->
                    item(
                            "netherite_boots",
                            1,
                            "protection",
                            4,
                            "feather_falling",
                            4,
                            "unbreaking",
                            3,
                            "mending",
                            1,
                            "depth_strider",
                            3);
            case 4 ->
                    item(
                            "netherite_sword",
                            1,
                            "sharpness",
                            5,
                            "fire_aspect",
                            2,
                            "looting",
                            3,
                            "unbreaking",
                            3,
                            "mending",
                            1,
                            "sweeping_edge",
                            3);
            case 5 -> item("netherite_pickaxe", 1, "efficiency", 5, "fortune", 3, "unbreaking", 3, "mending", 1);
            case 6 -> item("netherite_axe", 1, "efficiency", 5, "sharpness", 5, "unbreaking", 3, "mending", 1);
            default -> item("netherite_shovel", 1, "efficiency", 5, "silk_touch", 1, "unbreaking", 3, "mending", 1);
        };
    }

    public static List<ItemStack> stock(boolean bl, int i) {
        ItemStack itemStack = bl ? item("elytra", 1) : item("firework_rocket", 64);
        if (!bl) {
            itemStack.set(DataComponents.FIREWORKS, new Fireworks(3, List.of()));
        }

        ArrayList<ItemStack> arrayList = new ArrayList<>(i);

        for (int j = 0; j < i; j++) {
            arrayList.add(itemStack.copy());
        }

        return arrayList;
    }

    public static List<ItemStack> fill(Random random, String string, int i) {
        ArrayList<ItemStack> arrayList = new ArrayList<>(i);
        double d = 0.7 + random.nextDouble() * 0.3;
        String[] strings =
                new String[] {
                    "purple",
                    "black",
                    "red",
                    "lime",
                    "cyan",
                    "magenta",
                    "light_blue",
                    "orange",
                    "white"
                };
        String[] strings1 =
                new String[] {"raw_gold_block", "raw_iron_block", "raw_copper_block", "coal_block", "lapis_block", "ancient_debris"};
        String[] strings2 =
                new String[] {
                    "redstone_block",
                    "observer",
                    "piston",
                    "sticky_piston",
                    "hopper",
                    "comparator",
                    "repeater",
                    "dispenser",
                    "slime_block"
                };
        String[] strings3 =
                new String[] {"golden_carrot", "cooked_beef", "cooked_porkchop", "golden_apple", "bread", "cake"};

        for (int j = 0; j < i; j++) {
            if (j >= i * d && !string.equals("netherite")) {
                arrayList.add(ItemStack.EMPTY);
            } else {
                int k = j / 9;

                ItemStack itemStack =
                        switch (string) {
                            case "crystals" ->
                                    item("end_crystal", 64);
                            case "netherite" ->
                                    j < i * Math.max(0.5, d) ? gear(k % 8) : ItemStack.EMPTY;
                            case "totems" ->
                                    item("totem_of_undying", 1);
                            case "gapples" ->
                                    item(k % 3 == 2 ? "golden_apple" : "enchanted_golden_apple", 64);
                            case "xp" ->
                                    item("experience_bottle", 64);
                            case "pearls" ->
                                    item("ender_pearl", 16);
                            case "anchors" ->
                                    item(k % 2 == 0 ? "respawn_anchor" : "glowstone", 64);
                            case "elytra" ->
                                    item("elytra", 1, "unbreaking", 3, "mending", 1);
                            case "shulkers" -> {
                                String string1 =
                                        String.valueOf(strings[(j / 3 + k) % strings.length]);
                                yield item(string1 + "_shulker_box", 1);
                            }
                            case "ingots" ->
                                    item(k < 3 ? "netherite_ingot" : "netherite_scrap", 64);
                            case "blocks" ->
                                    item(
                                            k % 3 == 0
                                                    ? "netherite_block"
                                                    : (k % 3 == 1 ? "diamond_block" : "emerald_block"),
                                            64);
                            case "mace" ->
                                    k % 3 == 2
                                            ? item("wind_charge", 64)
                                            : item(
                                                    "mace",
                                                    1,
                                                    k % 3 == 0 ? "density" : "breach",
                                                    k % 3 == 0 ? 5 : 4,
                                                    "unbreaking",
                                                    3,
                                                    "mending",
                                                    1,
                                                    "wind_burst",
                                                    3);
                            case "rockets" ->
                                    item("firework_rocket", 64);
                            case "books" ->
                                    book(j);
                            case "emeralds" ->
                                    item(k % 2 == 0 ? "emerald_block" : "emerald", 64);
                            case "food" ->
                                    item(strings3[k % strings3.length], 64);
                            case "redstone" ->
                                    item(strings2[j % strings2.length], 64);
                            case "ores" ->
                                    item(strings1[k % strings1.length], 64);
                            case "beacons" ->
                                    item(k % 2 == 0 ? "beacon" : "nether_star", 64);
                            case "potions" ->
                                    potion(k % 2 == 0 ? "splash_potion" : "potion", k);
                            case "logs" ->
                                    item(k % 2 == 0 ? "oak_log" : "spruce_log", 64);
                            default -> item(k % 2 == 0 ? "obsidian" : "crying_obsidian", 64);
                        };
                if (itemStack.getCount() == 64 && random.nextDouble() < 0.06) {
                    itemStack.setCount(9 + random.nextInt(55));
                }

                arrayList.add(itemStack);
            }
        }

        return arrayList;
    }
}
