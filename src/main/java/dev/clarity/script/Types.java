package dev.clarity.script;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import dev.clarity.friends.FriendManager;
import need.clarity.lib.luau.LuaError;
import need.clarity.lib.luau.LuaState;
import dev.clarity.modules.combat.AntiBot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

final class Types {
    static final Map<Class, Types.Type> ALL = new LinkedHashMap<>();

    private Types() {}

    static Types.Type add(String string, Class class_, String string1) {
        Types.Type type = new Types.Type(string, class_, string1);
        ALL.put(class_, type);
        return type;
    }

    static void push(LuaState luaState, Object object) {
        Types.Type type = (Types.Type) ALL.get(object.getClass());
        if (type == null) {
            String string = String.valueOf(object.getClass().getSimpleName());
            throw new LuaError("Cannot give a " + string + " to a script");
        }

        luaState.newUserData(object);
        String string1 = String.valueOf(type.name);
        luaState.getMetaTable("clarity." + string1);
        luaState.setMetaTable(-2);
    }

    static Map<String, Object> item(ItemStack itemStack) {
        if (itemStack != null && !itemStack.isEmpty()) {
            LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
            linkedHashMap.put("id", id(BuiltInRegistries.ITEM.getKey(itemStack.getItem())));
            linkedHashMap.put("name", itemStack.getHoverName().getString());
            linkedHashMap.put("count", itemStack.getCount());
            linkedHashMap.put("damage", itemStack.getDamageValue());
            linkedHashMap.put("maxDamage", itemStack.getMaxDamage());
            LinkedHashMap<String, Integer> linkedHashMap1 = new LinkedHashMap<>();

            for (var holder : itemStack.getEnchantments().keySet()) {
                holder.unwrapKey()
                        .ifPresent(
                                resourceKey ->
                                        linkedHashMap1.put(
                                                id(resourceKey.identifier()),
                                                itemStack.getEnchantments().getLevel(holder)));
            }

            linkedHashMap.put("enchants", linkedHashMap1);
            return linkedHashMap;
        } else {
            return null;
        }
    }

    static String id(Identifier identifier) {
        if (identifier == null) {
            return null;
        } else {
            return "minecraft".equals(identifier.getNamespace())
                    ? identifier.getPath()
                    : identifier.toString();
        }
    }

    private static Entity e(Object object) {
        return ((Types.Ent) object).get();
    }

    private static Function<Object, Object> ent(Function<Entity, ?> function) {
        return object -> {
            Entity entity = e(object);
            return entity == null ? null : function.apply(entity);
        };
    }

    private static Function<Object, Object> live(Function<LivingEntity, ?> function) {
        return object ->
                e(object) instanceof LivingEntity livingEntity
                        ? function.apply(livingEntity)
                        : null;
    }

    static PlayerInfo info(Entity entity) {
        ClientPacketListener clientPacketListener = Minecraft.getInstance().getConnection();
        return clientPacketListener == null
                ? null
                : clientPacketListener.getPlayerInfo(entity.getUUID());
    }

    static Vec3 smooth(Entity entity) {
        float f = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        return new Vec3(
                entity.xOld + (entity.getX() - entity.xOld) * f,
                entity.yOld + (entity.getY() - entity.yOld) * f,
                entity.zOld + (entity.getZ() - entity.zOld) * f);
    }

    static {
        add("Entity", Types.Ent.class, "A player, mob, item or any other thing in the world.")
                .prop("id", "number", "The number the server uses for it.", object -> ((Types.Ent) object).id)
                .prop(
                        "exists",
                        "boolean",
                        "If it is still in the world.",
                        object -> e(object) != null && !e(object).isRemoved())
                .prop("name", "string", "Its name.", ent(entity -> entity.getName().getString()))
                .prop("uuid", "string", "Its unique id.", ent(Entity::getStringUUID))
                .prop(
                        "type",
                        "string",
                        "What it is, like player or zombie.",
                        ent(entity -> id(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()))))
                .prop("pos", "vector", "Its position at its feet.", ent(Entity::position))
                .prop("x", "number", "Its exact X.", ent(Entity::getX))
                .prop("y", "number", "Its exact Y.", ent(Entity::getY))
                .prop("z", "number", "Its exact Z.", ent(Entity::getZ))
                .prop("smoothPos", "vector", "Its position for this frame. Use this when you draw.", ent(Types::smooth))
                .prop("eyes", "vector", "The position of its eyes.", ent(Entity::getEyePosition))
                .prop("velocity", "vector", "How far it moves each tick.", ent(Entity::getDeltaMovement))
                .prop("yaw", "number", "Where it looks sideways.", ent(Entity::getYRot))
                .prop("pitch", "number", "Where it looks up and down.", ent(Entity::getXRot))
                .prop("width", "number", "How wide it is.", ent(Entity::getBbWidth))
                .prop("height", "number", "How tall it is.", ent(Entity::getBbHeight))
                .prop("onGround", "boolean", "If it stands on the ground.", ent(Entity::onGround))
                .prop("sneaking", "boolean", "If it sneaks.", ent(Entity::isCrouching))
                .prop("sprinting", "boolean", "If it sprints.", ent(Entity::isSprinting))
                .prop("invisible", "boolean", "If it is invisible.", ent(Entity::isInvisible))
                .prop("age", "number", "How many ticks it has existed for you.", ent(entity -> entity.tickCount))
                .prop(
                        "distance",
                        "number",
                        "How far it is from you.",
                        ent(
                                entity -> {
                                    LocalPlayer localPlayer = Minecraft.getInstance().player;
                                    return localPlayer == null
                                            ? null
                                            : entity.distanceTo(localPlayer);
                                }))
                .prop("isPlayer", "boolean", "If it is a player.", ent(entity -> entity instanceof Player))
                .prop("isLiving", "boolean", "If it has health.", ent(entity -> entity instanceof LivingEntity))
                .prop(
                        "isSelf",
                        "boolean",
                        "If it is you.",
                        ent(entity -> entity == Minecraft.getInstance().player))
                .prop(
                        "isFriend",
                        "boolean",
                        "If it is on your friends list.",
                        ent(
                                entity ->
                                        entity instanceof Player
                                                && FriendManager.isFriend(
                                                        entity.getStringUUID(),
                                                        entity.getName().getString())))
                .prop(
                        "isBot",
                        "boolean",
                        "If Anti Bot thinks it is fake.",
                        ent(
                                entity ->
                                        entity instanceof LivingEntity livingEntity
                                                && AntiBot.isBot(livingEntity)))
                .prop("alive", "boolean", "If it is alive.", ent(Entity::isAlive))
                .prop("health", "number?", "Its health.", live(LivingEntity::getHealth))
                .prop("maxHealth", "number?", "Its full health.", live(LivingEntity::getMaxHealth))
                .prop("absorption", "number?", "Its golden hearts.", live(LivingEntity::getAbsorptionAmount))
                .prop("armor", "number?", "Its armor points.", live(LivingEntity::getArmorValue))
                .prop("hurtTime", "number?", "Ticks left of the red hurt flash.", live(livingEntity -> livingEntity.hurtTime))
                .prop("usingItem", "boolean?", "If it eats, blocks or draws a bow.", live(LivingEntity::isUsingItem))
                .prop("blocking", "boolean?", "If it blocks with a shield.", live(LivingEntity::isBlocking))
                .prop("gliding", "boolean?", "If it flies with an elytra.", live(LivingEntity::isFallFlying))
                .prop(
                        "ping",
                        "number?",
                        "Its ping. Players only.",
                        ent(
                                entity -> {
                                    PlayerInfo playerInfo = info(entity);
                                    return playerInfo == null ? null : playerInfo.getLatency();
                                }))
                .prop("held", "Item?", "The item in its main hand.", live(LivingEntity::getMainHandItem))
                .prop("offhand", "Item?", "The item in its off hand.", live(LivingEntity::getOffhandItem))
                .prop(
                        "item",
                        "Item?",
                        "The item, if it is a dropped item.",
                        ent(
                                entity ->
                                        entity instanceof ItemEntity itemEntity
                                                ? itemEntity.getItem()
                                                : null))
                .prop(
                        "equipment",
                        "{Item}",
                        "Its armor from head to feet.",
                        live(
                                livingEntity -> {
                                    ArrayList<ItemStack> arrayList = new ArrayList<>();

                                    for (EquipmentSlot equipmentSlot :
                                            new EquipmentSlot[] {
                                                EquipmentSlot.HEAD,
                                                EquipmentSlot.CHEST,
                                                EquipmentSlot.LEGS,
                                                EquipmentSlot.FEET
                                            }) {
                                        if (!livingEntity.getItemBySlot(equipmentSlot).isEmpty()) {
                                            arrayList.add(
                                                    livingEntity.getItemBySlot(equipmentSlot));
                                        }
                                    }

                                    return arrayList;
                                }))
                .fn(
                        "canSee()",
                        "If you can see it without a wall between you.",
                        (object, args) -> {
                            LocalPlayer localPlayer = Minecraft.getInstance().player;
                            Entity entity = e(object);
                            return args.out(
                                    localPlayer != null
                                            && entity != null
                                            && localPlayer.hasLineOfSight(entity));
                        })
                .fn(
                        "distanceTo(target: vector | Entity)",
                        "How far it is from something else.",
                        (object, args) ->
                                args.out(
                                        ((Types.Ent) object)
                                                .need()
                                                .position()
                                                .distanceTo(args.vec())));
    }

    static final class Ent {
        private final WeakReference ref;
        final int id;

        Ent(Entity entity) {
            this.ref = new WeakReference<>(entity);
            this.id = entity.getId();
        }

        Entity get() {
            return (Entity) this.ref.get();
        }

        Entity need() {
            Entity entity = (Entity) this.ref.get();
            if (entity == null) {
                throw new LuaError("That entity is gone");
            } else {
                return entity;
            }
        }

        @Override
        public boolean equals(Object object) {
            return object instanceof Types.Ent ent1 && ent1.ref.get() == this.ref.get();
        }

        @Override
        public int hashCode() {
            return this.id;
        }

        @Override
        public String toString() {
            Entity entity = (Entity) this.ref.get();
            String string1;
            if (entity == null) {
                string1 = "Entity(gone)";
            } else {
                String string = String.valueOf(entity.getName().getString());
                string1 = "Entity(" + string + ")";
            }

            return string1;
        }

    }

    record Fn(String sig, String doc, Perm perm, Types.Method run) {
        String name() {
            return this.sig.substring(0, this.sig.indexOf(40));
        }
    }

    interface Method {
        int call(Object object, Args args);
    }

    record Prop(
            String name, String type, String doc, Function<Object, Object> get, Types.Setter set) {}

    interface Setter {
        void set(Object object, Args args);
    }

    static final class Type {
        final String name;
        final String doc;
        final Class java;
        final Map<String, Types.Prop> props = new LinkedHashMap<>();
        final Map<String, Types.Fn> fns = new LinkedHashMap<>();

        Type(String string, Class class_, String string1) {
            this.name = string;
            this.java = class_;
            this.doc = string1;
        }

        Types.Type prop(String string, String string1, String string2, Function function) {
            return this.prop(string, string1, string2, function, null);
        }

        Types.Type prop(
                String string,
                String string1,
                String string2,
                Function function,
                Types.Setter setter) {
            this.props.put(string, new Types.Prop(string, string1, string2, function, setter));
            return this;
        }

        Types.Type fn(String string, String string1, Types.Method method) {
            return this.fn(string, string1, null, method);
        }

        Types.Type fn(String string, String string1, Perm perm, Types.Method method) {
            Types.Fn fn = new Types.Fn(string, string1, perm, method);
            this.fns.put(fn.name(), fn);
            return this;
        }
    }
}
