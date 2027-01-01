package dev.clarity.fakebase;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.world.item.enchantment.Enchantment;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

public final class Drops {
    private static final JsonObject NONE = new JsonObject();
    private static final Map<String, JsonElement> FILES = new HashMap<>();
    private static CompletableFuture<ArrayList<CraftingRecipe>> recipes;
    private final ClientLevel level;
    private final BlockPos pos;
    private final BlockState state;
    private final BlockEntity data;
    private final ItemStack tool;
    private final float blast;
    private final RandomSource rng;
    private final List<ItemStack> out = new ArrayList<>();

    private Drops(
            ClientLevel clientLevel,
            BlockPos blockPos,
            BlockState blockState,
            BlockEntity blockEntity,
            ItemStack itemStack,
            float f) {
        this.level = clientLevel;
        this.pos = blockPos;
        this.state = blockState;
        this.data = blockEntity;
        this.tool = itemStack;
        this.blast = f;
        this.rng = clientLevel.getRandom();
    }

    public static List<ItemStack> of(
            ClientLevel clientLevel,
            BlockPos blockPos,
            BlockState blockState,
            BlockEntity blockEntity,
            List<ItemStack> list,
            ItemStack itemStack,
            float f) {
        ResourceKey resourceKey = blockState.getBlock().getLootTable().orElse(null);
        if (resourceKey == null) {
            return List.of();
        }

        String string = String.valueOf(resourceKey.identifier().getPath());
        JsonElement jsonElement = file("loot_table/" + string + ".json");
        if (jsonElement == NONE) {
            return List.of(new ItemStack(blockState.getBlock()));
        }

        Drops drops = new Drops(clientLevel, blockPos, blockState, blockEntity, itemStack, f);

        for (JsonElement jsonElement1 : list(jsonElement.getAsJsonObject().get("pools"))) {
            drops.pool(jsonElement1.getAsJsonObject());
        }

        if (list != null) {
            for (ItemStack itemStack1 : drops.out) {
                if (itemStack1.has(DataComponents.CONTAINER)) {
                    itemStack1.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(list));
                }
            }
        }

        return drops.out;
    }

    public static int level(ItemStack itemStack, String string) {
        Identifier identifier = Identifier.withDefaultNamespace(string);

        for (var entry : itemStack.getEnchantments().entrySet()) {
            if (((Holder) entry.getKey()).is(identifier)) {
                return entry.getIntValue();
            }
        }

        return 0;
    }

    private static JsonElement file(String string) {
        return FILES.computeIfAbsent(
                string,
                string1 -> {
                    try (InputStream inputStream = open(string1)) {
                        return (JsonElement)
                                (inputStream == null
                                        ? NONE
                                        : JsonParser.parseReader(
                                                new InputStreamReader(
                                                        inputStream, StandardCharsets.UTF_8)));
                    } catch (Exception exception) {
                        return NONE;
                    }
                });
    }

    private static InputStream open(String string) throws Exception {
        var ioSupplier =
                Minecraft.getInstance()
                        .getVanillaPackResources()
                        .fullResources()
                        .getResource(PackType.SERVER_DATA, Identifier.withDefaultNamespace(string));
        InputStream inputStream;
        if (ioSupplier != null) {
            inputStream = (InputStream) ioSupplier.get();
        } else {
            String string1 = String.valueOf(string);
            inputStream = Minecraft.class.getResourceAsStream("/data/minecraft/" + string1);
        }

        return inputStream;
    }

    private static Iterable<JsonElement> list(JsonElement jsonElement) {
        if (jsonElement == null) {
            return List.of();
        } else {
            return (jsonElement instanceof JsonArray jsonArray ? jsonArray : List.of(jsonElement));
        }
    }

    private static String bare(String string) {
        return string.startsWith("minecraft:") ? string.substring(10) : string;
    }

    private static String text(JsonObject jsonObject, String string) {
        return jsonObject.has(string) && jsonObject.get(string).isJsonPrimitive()
                ? bare(jsonObject.get(string).getAsString())
                : null;
    }

    private void pool(JsonObject jsonObject) {
        if (this.allowed(jsonObject)) {
            int i = Math.round(this.number(jsonObject.get("rolls"), 1.0F));

            for (int j = 0; j < i; j++) {
                ArrayList<JsonObject> arrayList = new ArrayList<>();

                for (JsonElement jsonElement : list(jsonObject.get("entries"))) {
                    this.expand(jsonElement.getAsJsonObject(), arrayList);
                }

                if (!arrayList.isEmpty()) {
                    int b = 0;

                    for (JsonObject jsonObject1 : (Iterable<JsonObject>) arrayList) {
                        b += jsonObject1.has("weight") ? jsonObject1.get("weight").getAsInt() : 1;
                    }

                    int k = this.rng.nextInt(Math.max(1, b));

                    for (JsonObject jsonObject2 : (Iterable<JsonObject>) arrayList) {
                        if ((k -=
                                        jsonObject2.has("weight")
                                                ? jsonObject2.get("weight").getAsInt()
                                                : 1)
                                < 0) {
                            this.item(jsonObject2, jsonObject);
                            break;
                        }
                    }
                }
            }
        }
    }

    private boolean expand(JsonObject jsonObject, List<JsonObject> list) {
        if (!this.allowed(jsonObject)) {
            return false;
        }

        if (!jsonObject.has("children")) {
            list.add(jsonObject);
            return true;
        }

        boolean bl = "alternatives".equals(text(jsonObject, "type"));

        for (JsonElement jsonElement : list(jsonObject.get("children"))) {
            if (this.expand(jsonElement.getAsJsonObject(), list) && bl) {
                return true;
            }
        }

        return true;
    }

    private void item(JsonObject jsonObject, JsonObject jsonObject1) {
        if ("item".equals(text(jsonObject, "type"))) {
            ItemStack itemStack = Loot.item(text(jsonObject, "name"), 1);
            if (!itemStack.isEmpty()) {
                int i = 1;

                for (JsonObject jsonObject2 : new JsonObject[] {jsonObject, jsonObject1}) {
                    for (JsonElement jsonElement :
                            list(
                                    jsonObject2.has("functions")
                                            ? jsonObject2.get("functions")
                                            : jsonObject2.get("modifier"))) {
                        if (jsonElement instanceof JsonObject jsonObject3
                                && this.allowed(jsonObject3)) {
                            i = this.change(itemStack, i, jsonObject3);
                        }
                    }
                }

                while (i > 0) {
                    int j = Math.min(i, itemStack.getMaxStackSize());
                    this.out.add(itemStack.copyWithCount(j));
                    i -= j;
                }
            }
        }
    }

    private int change(ItemStack itemStack, int i, JsonObject jsonObject) {
        String string =
                jsonObject.has("function") ? text(jsonObject, "function") : text(jsonObject, "type");
        switch (string == null ? "" : string) {
            case "set_count":
                i =
                        Math.round(this.number(jsonObject.get("count"), 1.0F))
                                + (jsonObject.has("add")
                                                && jsonObject.get("add").getAsBoolean()
                                        ? i
                                        : 0);
                break;
            case "explosion_decay":
                if (this.blast > 0.0F) {
                    int l = 0;

                    for (int m = 0; m < i; m++) {
                        if (this.rng.nextFloat() <= 1.0F / this.blast) {
                            l++;
                        }
                    }

                    i = l;
                }
                break;
            case "limit_count":
                JsonElement jsonElement1 = jsonObject.get("limit");
                if (jsonElement1 instanceof JsonObject jsonObject2) {
                    if (jsonObject2.has("min")) {
                        i = Math.max(i, Math.round(this.number(jsonObject2.get("min"), i)));
                    }

                    if (jsonObject2.has("max")) {
                        i = Math.min(i, Math.round(this.number(jsonObject2.get("max"), i)));
                    }
                } else {
                    i = Math.round(this.number(jsonElement1, i));
                }
                break;
            case "apply_bonus":
                int k = level(this.tool, "fortune");
                JsonObject jsonObject1 =
                        jsonObject.has("parameters") ? jsonObject.getAsJsonObject("parameters") : NONE;
                switch (String.valueOf(text(jsonObject, "formula"))) {
                    case "ore_drops":
                        if (k > 0) {
                            i *= Math.max(0, this.rng.nextInt(k + 2) - 1) + 1;
                        }

                        return i;
                    case "uniform_bonus_count":
                        i +=
                                this.rng.nextInt(
                                        Math.round(this.number(jsonObject1.get("bonusMultiplier"), 1.0F))
                                                        * k
                                                + 1);
                        return i;
                    default:
                        float f = this.number(jsonObject1.get("probability"), 0.0F);

                        for (int j = k + Math.round(this.number(jsonObject1.get("extra"), 0.0F));
                                j > 0;
                                j--) {
                            if (this.rng.nextFloat() < f) {
                                i++;
                            }
                        }

                        return i;
                }
            case "copy_components":
                if (this.data != null) {
                    DataComponentMap dataComponentMap = this.data.collectComponents();

                    for (JsonElement jsonElement2 : list(jsonObject.get("include"))) {
                        copy(
                                dataComponentMap,
                                itemStack,
                                BuiltInRegistries.DATA_COMPONENT_TYPE.getValue(
                                                Identifier.parse(jsonElement2.getAsString())));
                    }
                }
                break;
            case "copy_state":
                BlockItemStateProperties blockItemStateProperties =
                        (BlockItemStateProperties)
                                itemStack.getOrDefault(
                                        DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY);

                for (JsonElement jsonElement : list(jsonObject.get("properties"))) {
                    Property property = this.property(jsonElement.getAsString());
                    if (property != null) {
                        blockItemStateProperties =
                                blockItemStateProperties.with(property, this.state);
                    }
                }

                itemStack.set(DataComponents.BLOCK_STATE, blockItemStateProperties);

            default:
                break;
        }

        return i;
    }

    private static void copy(
            DataComponentMap dataComponentMap,
            ItemStack itemStack,
            DataComponentType dataComponentType) {
        Object object = dataComponentType == null ? null : dataComponentMap.get(dataComponentType);
        if (object != null) {
            itemStack.set(dataComponentType, object);
        }
    }

    private Property property(String string) {
        return this.state.getBlock().getStateDefinition().getProperty(string);
    }

    private float number(JsonElement jsonElement, float f) {
        if (jsonElement == null) {
            return f;
        }

        if (jsonElement.isJsonPrimitive()) {
            return jsonElement.getAsFloat();
        }

        JsonObject jsonObject = jsonElement.getAsJsonObject();
        if (jsonObject.has("value")) {
            return this.number(jsonObject.get("value"), f);
        }

        if (jsonObject.has("p")) {
            float g = this.number(jsonObject.get("p"), 0.0F);
            int l = 0;

            for (int k = Math.round(this.number(jsonObject.get("n"), 0.0F)); k > 0; k--) {
                if (this.rng.nextFloat() < g) {
                    l++;
                }
            }

            return l;
        } else {
            int i = Math.round(this.number(jsonObject.get("min"), 0.0F));
            int j = Math.round(this.number(jsonObject.get("max"), i));
            return i + this.rng.nextInt(Math.max(1, j - i + 1));
        }
    }

    private boolean allowed(JsonObject jsonObject) {
        for (JsonElement jsonElement :
                list(
                        jsonObject.has("conditions")
                                ? jsonObject.get("conditions")
                                : jsonObject.get("condition"))) {
            if (!this.test(jsonElement)) {
                return false;
            }
        }

        return true;
    }

    private boolean test(JsonElement jsonElement) {
        if (jsonElement instanceof JsonArray) {
            for (JsonElement jsonElement3 : (JsonArray) jsonElement) {
                if (!this.test(jsonElement3)) {
                    return false;
                }
            }

            return true;
        } else {
            if (jsonElement.isJsonPrimitive()) {
                String string1 = String.valueOf(bare(jsonElement.getAsString()));
                JsonElement jsonElement2 = file("predicate/" + string1 + ".json");
                return jsonElement2 != NONE && this.test(jsonElement2);
            }

            JsonObject jsonObject = jsonElement.getAsJsonObject();
            String string =
                    jsonObject.has("condition")
                            ? text(jsonObject, "condition")
                            : text(jsonObject, "type");
            switch (string == null ? "" : string) {
                case "survives_explosion":
                    return this.blast <= 0.0F || this.rng.nextFloat() <= 1.0F / this.blast;
                case "block_state_property":
                    return matches(this.state, null, jsonObject.get("properties"));
                case "match_block":
                    return matches(this.state, jsonObject.get("blocks"), jsonObject.get("state"));
                case "location_check":
                    BlockPos blockPos =
                            this.pos.offset(
                                    Math.round(this.number(jsonObject.get("offsetX"), 0.0F)),
                                    Math.round(this.number(jsonObject.get("offsetY"), 0.0F)),
                                    Math.round(this.number(jsonObject.get("offsetZ"), 0.0F)));
                    JsonObject jsonObject1 =
                            jsonObject.has("predicate")
                                            && jsonObject.getAsJsonObject("predicate").has("block")
                                    ? jsonObject.getAsJsonObject("predicate").getAsJsonObject("block")
                                    : NONE;
                    return matches(
                            this.level.getBlockState(blockPos),
                            jsonObject1.get("blocks"),
                            jsonObject1.get("state"));
                case "match_tool":
                    return this.tool(
                            jsonObject.has("predicate")
                                    ? jsonObject.getAsJsonObject("predicate")
                                    : NONE);
                case "table_bonus":
                    JsonArray jsonArray = jsonObject.getAsJsonArray("chances");
                    return this.rng.nextFloat()
                            < jsonArray
                                    .get(
                                            Math.min(
                                                    level(this.tool, "fortune"),
                                                    jsonArray.size() - 1))
                                    .getAsFloat();
                case "random_chance":
                    return this.rng.nextFloat() < this.number(jsonObject.get("chance"), 1.0F);
                case "inverted":
                    return !this.test(jsonObject.get("term"));
                case "any_of":
                    for (JsonElement jsonElement4 : list(jsonObject.get("terms"))) {
                        if (this.test(jsonElement4)) {
                            return true;
                        }
                    }

                    return false;
                case "all_of":
                    for (JsonElement jsonElement1 : list(jsonObject.get("terms"))) {
                        if (!this.test(jsonElement1)) {
                            return false;
                        }
                    }

                    return true;
                default:
                    return true;
            }
        }
    }

    private static boolean matches(
            BlockState blockState, JsonElement jsonElement, JsonElement jsonElement1) {
        if (jsonElement != null) {
            boolean bl = false;

            for (JsonElement jsonElement2 : list(jsonElement)) {
                String string = jsonElement2.getAsString();
                bl |=
                        string.startsWith("#")
                                ? blockState.is(
                                        TagKey.create(
                                                Registries.BLOCK,
                                                Identifier.parse(string.substring(1))))
                                : BuiltInRegistries.BLOCK
                                        .getKey(blockState.getBlock())
                                        .equals(Identifier.parse(string));
            }

            if (!bl) {
                return false;
            }
        }

        if (jsonElement1 instanceof JsonObject jsonObject1) {
            for (String string2 : jsonObject1.keySet()) {
                var property = blockState.getBlock().getStateDefinition().getProperty(string2);
                if (property == null) {
                    return false;
                }

                String string1 = name(blockState, property);
                JsonElement jsonElement3 = jsonObject1.get(string2);
                if (jsonElement3 instanceof JsonObject jsonObject) {
                    int i;
                    try {
                        i = Integer.parseInt(string1);
                    } catch (NumberFormatException numberFormatException) {
                        return false;
                    }

                    if (jsonObject.has("min") && i < jsonObject.get("min").getAsInt()
                            || jsonObject.has("max")
                                    && i > jsonObject.get("max").getAsInt()) {
                        return false;
                    }
                } else if (!jsonElement3.getAsString().equals(string1)) {
                    return false;
                }
            }
        }

        return true;
    }

    private static String name(BlockState blockState, Property property) {
        return property.getName(blockState.getValue(property));
    }

    private boolean tool(JsonObject jsonObject) {
        if (jsonObject.has("items")) {
            boolean bl = false;

            for (JsonElement jsonElement : list(jsonObject.get("items"))) {
                String string = jsonElement.getAsString();
                bl |=
                        string.startsWith("#")
                                ? this.tool.is(
                                        TagKey.create(
                                                Registries.ITEM,
                                                Identifier.parse(string.substring(1))))
                                : BuiltInRegistries.ITEM
                                        .getKey(this.tool.getItem())
                                        .equals(Identifier.parse(string));
            }

            if (!bl) {
                return false;
            }
        }

        JsonObject jsonObject1 =
                jsonObject.has("predicates") ? jsonObject.getAsJsonObject("predicates") : NONE;

        for (JsonElement jsonElement2 : list(jsonObject1.get("minecraft:enchantments"))) {
            JsonObject jsonObject2 = jsonElement2.getAsJsonObject();
            boolean bl1 = false;

            for (JsonElement jsonElement1 : list(jsonObject2.get("enchantments"))) {
                bl1 |= level(this.tool, bare(jsonElement1.getAsString())) > 0;
            }

            if (!bl1) {
                return false;
            }
        }

        return true;
    }

    public static void warm(ClientLevel clientLevel) {
        if (recipes == null) {
            var registryOps =
                    clientLevel.registryAccess().createSerializationContext(JsonOps.INSTANCE);
            recipes =
                    CompletableFuture.supplyAsync(
                            () -> {
                                ArrayList<CraftingRecipe> arrayList = new ArrayList<>();

                                try {
                                    Minecraft.getInstance()
                                            .getVanillaPackResources()
                                            .fullResources()
                                            .listResources(
                                                    PackType.SERVER_DATA,
                                                    "minecraft",
                                                    "recipe",
                                                    (identifier, ioSupplier) -> {
                                                        try (InputStreamReader inputStreamReader =
                                                                new InputStreamReader(
                                                                        (InputStream)
                                                                                ioSupplier.get(),
                                                                        StandardCharsets.UTF_8)) {
                                                            JsonObject jsonObject =
                                                                    JsonParser.parseReader(
                                                                                    inputStreamReader)
                                                                            .getAsJsonObject();
                                                            if (String.valueOf(
                                                                                    text(
                                                                                            jsonObject,
                                                                                            "type"))
                                                                            .startsWith("crafting_")
                                                                    && Recipe.CODEC
                                                                                    .parse(
                                                                                            registryOps,
                                                                                            jsonObject)
                                                                                    .result()
                                                                                    .orElse(null)
                                                                            instanceof
                                                                            CraftingRecipe
                                                                                            craftingRecipe) {
                                                                arrayList.add(craftingRecipe);
                                                            }
                                                        } catch (Throwable throwable1) {
                                                        }
                                                    });
                                } catch (Throwable throwable) {
                                }

                                return arrayList;
                            });
        }
    }

    public static ItemStack craft(CraftingInput craftingInput, ClientLevel clientLevel) {
        if (!craftingInput.isEmpty() && recipes != null) {
            for (CraftingRecipe craftingRecipe : recipes.join()) {
                if (craftingRecipe.matches(craftingInput, clientLevel)) {
                    return craftingRecipe.assemble(craftingInput);
                }
            }

            return ItemStack.EMPTY;
        } else {
            return ItemStack.EMPTY;
        }
    }
}
