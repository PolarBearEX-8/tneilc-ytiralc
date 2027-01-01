package dev.clarity.script;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.level.biome.Biome;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import dev.clarity.compat.Swings;
import dev.clarity.friends.FriendManager;
import need.clarity.lib.luau.LuaError;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.modules.combat.AntiBot;
import dev.clarity.modules.combat.KillAura;
import dev.clarity.modules.utility.Targets;
import dev.clarity.util.InventoryHelper;
import dev.clarity.util.PlaceArbiter;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResult.Success;
import net.minecraft.world.InteractionResult.SwingSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

final class LibGame {
    private LibGame() {}

    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    private static LocalPlayer me() {
        LocalPlayer localPlayer = mc().player;
        if (localPlayer != null && mc().level != null) {
            return localPlayer;
        } else {
            throw new LuaError("You are not in a world. Check world.loaded() first");
        }
    }

    private static ClientLevel level() {
        me();
        return mc().level;
    }

    static Identifier id(String string) {
        Identifier identifier = Identifier.tryParse(string);
        if (identifier == null) {
            String string1 = String.valueOf(string);
            throw new LuaError(string1 + " is not a valid id");
        } else {
            return identifier;
        }
    }

    static Block block(String string) {
        return (Block)
                BuiltInRegistries.BLOCK
                        .getOptional(id(string))
                        .orElseThrow(
                                () -> {
                                    String string2 = String.valueOf(string);
                                    return new LuaError("There is no block called " + string2);
                                });
    }

    private static String name(BlockState blockState) {
        return Types.id(BuiltInRegistries.BLOCK.getKey(blockState.getBlock()));
    }

    private static Object hit(HitResult hitResult) {
        if (hitResult != null && hitResult.getType() != Type.MISS) {
            LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
            linkedHashMap.put("pos", hitResult.getLocation());
            linkedHashMap.put("distance", hitResult.getLocation().distanceTo(me().getEyePosition()));
            if (hitResult instanceof EntityHitResult entityHitResult) {
                linkedHashMap.put("type", "entity");
                linkedHashMap.put("entity", entityHitResult.getEntity());
            } else if (hitResult instanceof BlockHitResult blockHitResult) {
                linkedHashMap.put("type", "block");
                linkedHashMap.put(
                        "block", name(level().getBlockState(blockHitResult.getBlockPos())));
                linkedHashMap.put("blockPos", Vec3.atLowerCornerOf(blockHitResult.getBlockPos()));
                linkedHashMap.put("side", blockHitResult.getDirection().getName());
            }

            return linkedHashMap;
        } else {
            return null;
        }
    }

    private static HitResult look(double d) {
        LocalPlayer localPlayer = me();
        Aim aim = Script.current().aim;
        Vec3 vec3 = localPlayer.getEyePosition();
        Vec3 vec31 = vec3.add(AimAssist.getRotationVector(aim.pitch(), aim.yaw()).scale(d));
        BlockHitResult blockHitResult =
                level().clip(
                                new ClipContext(
                                        vec3,
                                        vec31,
                                        ClipContext.Block.OUTLINE,
                                        Fluid.NONE,
                                        localPlayer));
        double e =
                blockHitResult.getType() == Type.MISS
                        ? d
                        : blockHitResult.getLocation().distanceTo(vec3);
        Object object = blockHitResult;

        for (Entity entity :
                level().getEntities(
                                localPlayer,
                                new AABB(vec3, vec31).inflate(1.5),
                                entity1 -> entity1.isPickable() && !entity1.isSpectator())) {
            AABB aABB = entity.getBoundingBox();
            Vec3 vec32 = aABB.contains(vec3) ? vec3 : (Vec3) aABB.clip(vec3, vec31).orElse(null);
            if (vec32 != null) {
                double f = vec32.distanceTo(vec3);
                if (f <= e) {
                    e = f;
                    object = new EntityHitResult(entity, vec32);
                }
            }
        }

        return (HitResult) object;
    }

    private static boolean swing(
            InteractionResult interactionResult, InteractionHand interactionHand) {
        if (interactionResult instanceof Success success) {
            if (success.swingSource() == SwingSource.PREDICTED) {
                Swings.use(me(), interactionHand);
            }

            return true;
        } else {
            return false;
        }
    }

    private static InteractionHand hand(Args args) {
        return args.str("main").equals("off")
                ? InteractionHand.OFF_HAND
                : InteractionHand.MAIN_HAND;
    }

    private static boolean place(BlockPos blockPos, InteractionHand interactionHand) {
        ClientLevel clientLevel = level();
        if (!clientLevel.getBlockState(blockPos).canBeReplaced()) {
            return false;
        }

        Vec3 vec3 = me().getEyePosition();
        BlockHitResult blockHitResult = null;
        double d = 1.0E9;

        for (Direction direction : Direction.values()) {
            BlockPos blockPos1 = blockPos.relative(direction);
            BlockState blockState = clientLevel.getBlockState(blockPos1);
            if (!blockState.canBeReplaced()
                    && !blockState.getShape(clientLevel, blockPos1).isEmpty()) {
                Direction direction1 = direction.getOpposite();
                Vec3 vec31 =
                        Vec3.atCenterOf(blockPos1)
                                .add(
                                        direction1.getStepX() * 0.5,
                                        direction1.getStepY() * 0.5,
                                        direction1.getStepZ() * 0.5);
                double e =
                        (vec3.x - vec31.x) * direction1.getStepX()
                                + (vec3.y - vec31.y) * direction1.getStepY()
                                + (vec3.z - vec31.z) * direction1.getStepZ();
                double f = vec31.distanceTo(vec3);
                if (!(e <= 0.0) && !(f > 4.5) && !(f >= d)) {
                    d = f;
                    blockHitResult = new BlockHitResult(vec31, direction1, blockPos1, false);
                }
            }
        }

        return blockHitResult != null
                && PlaceArbiter.tryPlace(blockHitResult)
                && swing(
                        mc().gameMode.useItemOn(me(), interactionHand, blockHitResult),
                        interactionHand);
    }

    private static List<Vec3> find(Set<Block> set, int i, int j) {
        ClientLevel clientLevel = level();
        BlockPos blockPos = me().blockPosition();
        long l = (long) i * i;
        ArrayList<long[]> arrayList = new ArrayList<>();
        int k = Math.max(clientLevel.getMinY(), blockPos.getY() - i);
        int m = Math.min(clientLevel.getMaxY(), blockPos.getY() + i);

        label95:
        for (int n = blockPos.getX() - i >> 4; n <= blockPos.getX() + i >> 4; n++) {
            for (int o = blockPos.getZ() - i >> 4; o <= blockPos.getZ() + i >> 4; o++) {
                if (clientLevel.hasChunk(n, o)) {
                    LevelChunk levelChunk = clientLevel.getChunk(n, o);

                    for (int p = k >> 4; p <= m >> 4; p++) {
                        int q = levelChunk.getSectionIndexFromSectionY(p);
                        if (q >= 0 && q < levelChunk.getSectionsCount()) {
                            LevelChunkSection levelChunkSection = levelChunk.getSection(q);
                            if (!levelChunkSection.hasOnlyAir()
                                    && levelChunkSection.maybeHas(
                                            blockState -> set.contains(blockState.getBlock()))) {
                                for (int r = 0; r < 16; r++) {
                                    for (int s = 0; s < 16; s++) {
                                        for (int t = 0; t < 16; t++) {
                                            if (set.contains(
                                                    levelChunkSection
                                                            .getBlockState(t, r, s)
                                                            .getBlock())) {
                                                long u = (n << 4) + t;
                                                long v = (p << 4) + r;
                                                long w = (o << 4) + s;
                                                long x = u - blockPos.getX();
                                                long y = v - blockPos.getY();
                                                long z = w - blockPos.getZ();
                                                long ba = x * x + y * y + z * z;
                                                if (ba <= l) {
                                                    arrayList.add(new long[] {ba, u, v, w});
                                                }
                                            }
                                        }
                                    }
                                }

                                if (arrayList.size() > 50000) {
                                    break label95;
                                }
                            }
                        }
                    }
                }
            }
        }

        arrayList.sort((bc, bd) -> Long.compare(bc[0], bd[0]));
        ArrayList<Vec3> arrayList1 = new ArrayList<>();

        for (long[] bb : (Iterable<long[]>) arrayList) {
            if (arrayList1.size() >= j) {
                break;
            }

            arrayList1.add(new Vec3(bb[1], bb[2], bb[3]));
        }

        return arrayList1;
    }

    private static Slot slot(int i) {
        AbstractContainerMenu abstractContainerMenu = me().containerMenu;
        if (i >= 0 && i < abstractContainerMenu.slots.size()) {
            return (Slot) abstractContainerMenu.slots.get(i);
        }

        String string1 = String.valueOf(abstractContainerMenu.slots.size() - 1);
        String string = String.valueOf(i);
        throw new LuaError("There is no slot " + string + ". This window has slots 0 to " + string1);
    }

    private static void click(int i, int j, ContainerInput containerInput) {
        mc().gameMode
                .handleContainerInput(me().containerMenu.containerId, i, j, containerInput, me());
    }

    static void register() {
        Api.lib("player", "You. Most of these fail when you are not in a world, so check world.loaded() first.");
        Api.fn("player", "get(): Entity", "You as an entity, with your position, health and items.", args -> args.out(me()));
        Api.fn("player", "pos(): vector", "Your position.", args -> args.out(me().position()));
        Api.fn("player", "eyes(): vector", "The position of your eyes.", args -> args.out(me().getEyePosition()));
        Api.fn(
                "player",
                "health(): number",
                "Your health with golden hearts.",
                args -> args.out(me().getHealth() + me().getAbsorptionAmount()));
        Api.fn(
                "player",
                "food(): number",
                "Your hunger from 0 to 20.",
                args -> args.out(me().getFoodData().getFoodLevel()));
        Api.fn("player", "level(): number", "Your XP level.", args -> args.out(me().experienceLevel));
        Api.fn("player", "velocity(): vector", "How far you move each tick.", args -> args.out(me().getDeltaMovement()));
        Api.fn(
                "player",
                "setVelocity(velocity: vector)",
                "Changes how you move. Anti cheats notice this.",
                args -> {
                    me().setDeltaMovement(args.vec());
                    return 0;
                });
        Api.fn(
                "player",
                "speed(): number",
                "Your speed in blocks per second.",
                args -> args.out(Math.hypot(me().getX() - me().xo, me().getZ() - me().zo) * 20.0));
        Api.fn("player", "onGround(): boolean", "If you stand on the ground.", args -> args.out(me().onGround()));
        Api.fn("player", "fallDistance(): number", "How far you fell so far.", args -> args.out(me().fallDistance));
        Api.fn("player", "inWater(): boolean", "If you are in water.", args -> args.out(me().isInWater()));
        Api.fn(
                "player",
                "jump()",
                "Jumps if you stand on the ground.",
                args -> {
                    if (me().onGround()) {
                        me().jumpFromGround();
                    }

                    return 0;
                });
        Api.fn(
                "player",
                "setSprinting(on: boolean)",
                "Starts or stops sprinting.",
                args -> {
                    me().setSprinting(args.bool());
                    return 0;
                });
        Api.fn("player", "yaw(): number", "Where your camera looks sideways.", args -> args.out(me().getYRot()));
        Api.fn("player", "pitch(): number", "Where your camera looks up and down.", args -> args.out(me().getXRot()));
        Api.fn(
                "player",
                "turn(yaw: number, pitch: number)",
                "Turns your camera. Use aim.at to aim without moving it.",
                args -> {
                    me().setYRot(args.f());
                    me().setXRot(Math.max(-90.0F, Math.min(90.0F, args.f())));
                    return 0;
                });
        Api.fn(
                "player",
                "lookingAt(reach: number?): Hit?",
                "What you aim at, also with silent aim. A Hit has type, pos, distance and entity or block, blockPos and side.",
                args -> args.out(hit(look(Math.max(0.0, Math.min(100.0, args.num(4.5)))))));
        Api.fn(
                "player",
                "attackCharge(): number",
                "How charged your next hit is from 0 to 1.",
                args -> args.out(me().getAttackStrengthScale(0.5F)));
        Api.fn(
                "player",
                "attack(target: Entity)",
                "Hits an entity once.",
                args -> {
                    Entity entity = args.entity();
                    if (entity == me()) {
                        throw new LuaError("You cannot hit yourself");
                    }

                    KillAura.attack(mc(), entity);
                    return 0;
                });
        Api.fn(
                "player",
                "use(hand: string?): boolean",
                "Uses the item in your \"main\" or \"off\" hand.",
                args -> {
                    InteractionHand interactionHand = hand(args);
                    return args.out(
                            swing(mc().gameMode.useItem(me(), interactionHand), interactionHand));
                });
        Api.fn(
                "player",
                "swing(hand: string?)",
                "Swings your hand.",
                args -> {
                    InteractionHand interactionHand = hand(args);
                    if (interactionHand == InteractionHand.MAIN_HAND) {
                        Swings.attack(me());
                    } else {
                        Swings.use(me(), interactionHand);
                    }

                    return 0;
                });
        Api.fn(
                "player",
                "effects(): {[string]: {level: number, seconds: number}}",
                "Your potion effects.",
                args -> {
                    LinkedHashMap<String, Map<String, Object>> linkedHashMap = new LinkedHashMap<>();

                    for (MobEffectInstance mobEffectInstance : me().getActiveEffects()) {
                        mobEffectInstance
                                .getEffect()
                                .unwrapKey()
                                .ifPresent(
                                        resourceKey ->
                                                linkedHashMap.put(
                                                        Types.id(resourceKey.identifier()),
                                                        Map.of(
                                                                "level",
                                                                mobEffectInstance.getAmplifier()
                                                                        + 1,
                                                                "seconds",
                                                                mobEffectInstance
                                                                                .isInfiniteDuration()
                                                                        ? Double.POSITIVE_INFINITY
                                                                        : mobEffectInstance
                                                                                        .getDuration()
                                                                                / 20.0)));
                    }

                    return args.out(linkedHashMap);
                });
        Api.fn(
                "player",
                "gamemode(): string",
                "Your game mode.",
                args -> {
                    me();
                    return args.out(mc().gameMode.getPlayerMode().getName());
                });
        Api.fn("player", "menuOpen(): boolean", "If a menu or chat is open.", args -> args.out(mc().gui.screen() != null));
        Api.lib("aim", "Silent aim through Clarity's rotation engine. Your camera stays free.");
        Api.fn(
                "aim",
                "at(target: Entity | vector, speed: number?)",
                "Aims at something. Call it every tick to keep aiming. Speed is degrees per tick from 1 to 180.",
                args -> {
                    Script script = Script.current();
                    Entity entity = args.entityOrNull();
                    Vec3 vec3 = entity == null ? args.vec() : null;
                    if (entity != null) {
                        args.at++;
                    }

                    me();
                    script.aim.owner = script.acting;
                    script.aim.at(entity, vec3, args.num(90.0));
                    return 0;
                });
        Api.fn(
                "aim",
                "release()",
                "Stops aiming.",
                args -> {
                    Script.current().aim.release();
                    return 0;
                });
        Api.fn(
                "aim",
                "yaw(): number",
                "The yaw the server sees.",
                args -> {
                    me();
                    return args.out(Script.current().aim.yaw());
                });
        Api.fn(
                "aim",
                "pitch(): number",
                "The pitch the server sees.",
                args -> {
                    me();
                    return args.out(Script.current().aim.pitch());
                });
        Api.fn(
                "aim",
                "isOn(target: Entity, reach: number?): boolean",
                "If your aim is on this entity within reach.",
                args -> {
                    Entity entity = args.entity();
                    return args.out(
                            look(Math.min(6.0, args.num(3.0)))
                                            instanceof EntityHitResult entityHitResult
                                    && entityHitResult.getEntity() == entity);
                });
        Api.fn(
                "aim",
                "anglesTo(pos: vector | Entity): (number, number)",
                "The yaw and pitch from your eyes to a position.",
                args -> {
                    float[] f = AimAssist.lookAt(me().getEyePosition(), args.vec());
                    args.out(f[0]);
                    args.out(f[1]);
                    return 2;
                });
        Api.lib("world", "The world around you.");
        Api.fn(
                "world",
                "loaded(): boolean",
                "If you are in a world.",
                args -> args.out(mc().player != null && mc().level != null));
        Api.fn(
                "world",
                "block(pos: vector): string",
                "The block at a position, like stone or air.",
                args -> args.out(name(level().getBlockState(args.block()))));
        Api.fn(
                "world",
                "isAir(pos: vector): boolean",
                "If there is no block.",
                args -> args.out(level().getBlockState(args.block()).isAir()));
        Api.fn(
                "world",
                "isSolid(pos: vector): boolean",
                "If you would bump into the block.",
                args -> {
                    BlockPos blockPos = args.block();
                    return args.out(
                            !level().getBlockState(blockPos)
                                    .getCollisionShape(level(), blockPos)
                                    .isEmpty());
                });
        Api.fn(
                "world",
                "findBlocks(blocks: string | {string}, radius: number?, limit: number?): {vector}",
                "Finds blocks near you, nearest first. The radius is at most 64.",
                args -> {
                    Object object = args.any();
                    HashSet<Block> hashSet = new HashSet<>();
                    if (object instanceof String string) {
                        hashSet.add(block(string));
                    } else {
                        if (!(object instanceof List)) {
                            throw new LuaError("Give a block name or a list of names");
                        }

                        for (Object object1 : (List) object) {
                            hashSet.add(block(String.valueOf(object1)));
                        }
                    }

                    return args.out(
                            find(
                                    hashSet,
                                    Math.max(1, Math.min(64, args.i(16))),
                                    Math.max(1, Math.min(2000, args.i(200)))));
                });
        Api.fn(
                "world",
                "place(pos: vector, hand: string?): boolean",
                "Places the block in your hand there. Aim at it first on servers with an anti cheat.",
                args -> {
                    BlockPos blockPos = args.block();
                    return args.out(place(blockPos, hand(args)));
                });
        Api.fn(
                "world",
                "useBlock(pos: vector, hand: string?): boolean",
                "Right clicks a block, like a chest or a button.",
                args -> {
                    BlockPos blockPos = args.block();
                    InteractionHand interactionHand = hand(args);
                    Vec3 vec3 = Vec3.atCenterOf(blockPos);
                    Vec3 vec31 = me().getEyePosition();
                    if (vec3.distanceTo(vec31) > 5.5) {
                        return args.out(false);
                    }

                    BlockHitResult blockHitResult =
                            level().clip(
                                            new ClipContext(
                                                    vec31,
                                                    vec3,
                                                    ClipContext.Block
                                                            .OUTLINE,
                                                    Fluid.NONE,
                                                    me()));
                    if (blockHitResult.getType() == Type.MISS
                            || !blockHitResult.getBlockPos().equals(blockPos)) {
                        blockHitResult =
                                new BlockHitResult(
                                        vec3,
                                        Direction.getApproximateNearest(vec31.subtract(vec3)),
                                        blockPos,
                                        false);
                    }

                    return args.out(
                            PlaceArbiter.tryPlace(blockHitResult)
                                    && swing(
                                            mc().gameMode
                                                    .useItemOn(
                                                            me(), interactionHand, blockHitResult),
                                            interactionHand));
                });
        Api.fn(
                "world",
                "mine(pos: vector): boolean",
                "Mines a block. Call it every tick until the block is gone.",
                args -> {
                    BlockPos blockPos = args.block();
                    if (!level().getBlockState(blockPos).isAir()
                            && !(Vec3.atCenterOf(blockPos).distanceTo(me().getEyePosition())
                                    > 5.5)) {
                        boolean bl =
                                mc().gameMode
                                        .continueDestroyBlock(
                                                blockPos,
                                                Direction.getApproximateNearest(
                                                        me().getEyePosition()
                                                                .subtract(
                                                                        Vec3.atCenterOf(
                                                                                blockPos))));
                        if (bl) {
                            Swings.attack(me());
                        }

                        return args.out(bl);
                    } else {
                        return args.out(false);
                    }
                });
        Api.fn(
                "world",
                "entities(filter: {type: string?, range: number?, living: boolean?}?): {Entity}",
                "Every loaded entity except you, nearest first.",
                args -> {
                    Map<String, Object> map = args.opts();
                    String string =
                            map.get("type") instanceof String string1
                                    ? Types.id(id(string1))
                                    : null;
                    double d = map.get("range") instanceof Double double_ ? double_ : 1.0E9;
                    boolean bl = Boolean.TRUE.equals(map.get("living"));
                    LocalPlayer localPlayer = me();
                    ArrayList<Entity> arrayList = new ArrayList<>();

                    for (Entity entity : level().entitiesForRendering()) {
                        if (entity != localPlayer
                                && (!bl
                                        || entity instanceof LivingEntity livingEntity
                                                && livingEntity.isAlive())
                                && !(entity.distanceToSqr(localPlayer) > d * d)
                                && (string == null
                                        || string.equals(
                                                Types.id(
                                                        BuiltInRegistries.ENTITY_TYPE.getKey(
                                                                entity.getType()))))) {
                            arrayList.add(entity);
                        }
                    }

                    arrayList.sort(
                            Comparator.comparingDouble(
                                    entity1 -> entity1.distanceToSqr(localPlayer)));
                    return args.out(arrayList);
                });
        Api.fn(
                "world",
                "players(range: number?): {Entity}",
                "Other players near you, nearest first.",
                args -> {
                    double d = args.num(1000000.0);
                    LocalPlayer localPlayer = me();
                    ArrayList<Player> arrayList = new ArrayList<>();

                    for (Player player : level().players()) {
                        if (player != localPlayer && player.distanceToSqr(localPlayer) <= d * d) {
                            arrayList.add(player);
                        }
                    }

                    arrayList.sort(
                            Comparator.comparingDouble(
                                    entity -> entity.distanceToSqr(localPlayer)));
                    return args.out(arrayList);
                });
        Api.fn(
                "world",
                "target(range: number?): LivingEntity?".replace("LivingEntity", "Entity"),
                "The nearest entity you may fight. It skips friends and bots and follows the Targets module, so mobs only count when they are on there.",
                args -> {
                    double d = args.num(6.0);
                    double e = d * d;
                    LocalPlayer localPlayer = me();
                    LivingEntity livingEntity = null;

                    for (Entity entity : level().entitiesForRendering()) {
                        if (entity instanceof LivingEntity livingEntity1
                                && entity != localPlayer
                                && livingEntity1.isAlive()
                                && !AntiBot.isBot(livingEntity1)
                                && Targets.isTargetAllowed(livingEntity1, localPlayer)
                                && !FriendManager.isProtected(
                                        livingEntity1.getStringUUID(),
                                        livingEntity1.getName().getString())) {
                            double f = livingEntity1.distanceToSqr(localPlayer);
                            if (f < e) {
                                e = f;
                                livingEntity = livingEntity1;
                            }
                        }
                    }

                    return args.out(livingEntity);
                });
        Api.fn(
                "world",
                "raycast(from: vector, to: vector): Hit?",
                "The first block between two positions.",
                args -> {
                    Vec3 vec3 = args.vec();
                    Vec3 vec31 = args.vec();
                    return args.out(
                            hit(
                                    level().clip(
                                                    new ClipContext(
                                                            vec3,
                                                            vec31,
                                                            ClipContext.Block.COLLIDER,
                                                            Fluid.NONE,
                                                            me()))));
                });
        Api.fn(
                "world",
                "time(): number",
                "The time of day in ticks from 0 to 24000.",
                args -> args.out(level().getDefaultClockTime() % 24000L));
        Api.fn("world", "raining(): boolean", "If it rains.", args -> args.out(level().isRaining()));
        Api.fn(
                "world",
                "dimension(): string",
                "The dimension, like overworld or the_nether.",
                args -> args.out(Types.id(level().dimension().identifier())));
        Api.fn(
                "world",
                "biome(): string?",
                "The biome you are in.",
                args ->
                        args.out(
                                level().getBiome(me().blockPosition())
                                        .unwrapKey()
                                        .map(resourceKey -> Types.id(resourceKey.identifier()))
                                        .orElse(null)));
        Api.fn(
                "world",
                "server(): string?",
                "The address of the server, or nothing in singleplayer.",
                args -> {
                    ServerData serverData = mc().getCurrentServer();
                    return args.out(serverData == null ? null : serverData.ip);
                });
        Api.fn(
                "world",
                "tab(): {{name: string, ping: number}}",
                "Everyone in the player list.",
                args -> {
                    me();
                    ArrayList<Map<String, Object>> arrayList = new ArrayList<>();

                    for (PlayerInfo playerInfo : mc().getConnection().getOnlinePlayers()) {
                        arrayList.add(
                                Map.of(
                                        "name",
                                        playerInfo.getProfile().name(),
                                        "ping",
                                        playerInfo.getLatency()));
                    }

                    return args.out(arrayList);
                });
        Api.fn(
                "world",
                "particle(name: string, pos: vector, velocity: vector?)",
                "Shows a particle that only you see, like flame or heart.",
                args -> {
                    String string = args.str();
                    Vec3 vec3 = args.vec();
                    Vec3 vec31 = args.more() ? args.vec() : Vec3.ZERO;
                    if (BuiltInRegistries.PARTICLE_TYPE.getOptional(id(string)).orElse(null)
                            instanceof SimpleParticleType simpleParticleType) {
                        level().addParticle(
                                        simpleParticleType,
                                        vec3.x,
                                        vec3.y,
                                        vec3.z,
                                        vec31.x,
                                        vec31.y,
                                        vec31.z);
                        return 0;
                    } else {
                        String string1 = String.valueOf(string);
                        throw new LuaError("There is no simple particle called " + string1);
                    }
                });
        Api.lib("inventory", "Your items. Hotbar slots are 0 to 8, then 9 to 35, armor is 36 to 39 and the off hand is 40.");
        Api.fn(
                "inventory",
                "get(slot: number): Item?",
                "The item in a slot. An Item has id, name, count, damage, maxDamage and enchants.",
                args -> {
                    int i = args.i();
                    if (i >= 0 && i < me().getInventory().getContainerSize()) {
                        return args.out(me().getInventory().getItem(i));
                    }

                    String string = String.valueOf(me().getInventory().getContainerSize() - 1);
                    throw new LuaError("Slots go from 0 to " + string);
                });
        Api.fn(
                "inventory",
                "find(item: string, hotbarOnly: boolean?): number?",
                "The first slot with this item.",
                args -> {
                    String string = Types.id(id(args.str()));
                    int i = args.bool(false) ? 9 : 36;

                    for (int j = 0; j < i; j++) {
                        if (string.equals(
                                        Types.id(
                                                BuiltInRegistries.ITEM.getKey(
                                                        me().getInventory().getItem(j).getItem())))
                                && !me().getInventory().getItem(j).isEmpty()) {
                            return args.out(j);
                        }
                    }

                    return args.out(null);
                });
        Api.fn(
                "inventory",
                "count(item: string): number",
                "How many of an item you have.",
                args -> {
                    String string = Types.id(id(args.str()));
                    int i = 0;

                    for (int j = 0; j < me().getInventory().getContainerSize(); j++) {
                        ItemStack itemStack = me().getInventory().getItem(j);
                        if (!itemStack.isEmpty()
                                && string.equals(
                                        Types.id(
                                                BuiltInRegistries.ITEM.getKey(
                                                        itemStack.getItem())))) {
                            i += itemStack.getCount();
                        }
                    }

                    return args.out(i);
                });
        Api.fn(
                "inventory",
                "selected(): number",
                "Your hotbar slot from 0 to 8.",
                args -> args.out(InventoryHelper.getSelected(me().getInventory())));
        Api.fn(
                "inventory",
                "select(slot: number)",
                "Switches to a hotbar slot from 0 to 8.",
                args -> {
                    int i = args.i();
                    if (i >= 0 && i <= 8) {
                        if (InventoryHelper.getSelected(me().getInventory()) != i) {
                            InventoryHelper.setSelected(me().getInventory(), i);
                        }

                        return 0;
                    } else {
                        throw new LuaError("Hotbar slots go from 0 to 8");
                    }
                });
        Api.fn(
                "inventory",
                "container(): {title: string, slots: number}?",
                "The open chest or other window.",
                args ->
                        me().containerMenu == me().inventoryMenu
                                ? args.out(null)
                                : args.out(
                                        Map.of(
                                                "title",
                                                mc().gui.screen() == null
                                                        ? ""
                                                        : mc().gui.screen().getTitle().getString(),
                                                "slots",
                                                me().containerMenu.slots.size())));
        Api.fn("inventory", "windowItem(slot: number): Item?", "The item in a slot of the open window. Window slots are counted from the top left.", args -> args.out(slot(args.i()).getItem()));
        Api.fn(
                "inventory",
                "click(slot: number, button: number?)",
                "Clicks a window slot with button 0 for left or 1 for right.",
                Perm.ITEMS,
                args -> {
                    int i = args.i();
                    slot(i);
                    click(i, args.i(0) == 1 ? 1 : 0, ContainerInput.PICKUP);
                    return 0;
                });
        Api.fn(
                "inventory",
                "shiftClick(slot: number)",
                "Shift clicks a window slot.",
                Perm.ITEMS,
                args -> {
                    int i = args.i();
                    slot(i);
                    click(i, 0, ContainerInput.QUICK_MOVE);
                    return 0;
                });
        Api.fn(
                "inventory",
                "swap(slot: number, hotbar: number)",
                "Swaps a window slot with a hotbar slot from 0 to 8, or 40 for the off hand.",
                Perm.ITEMS,
                args -> {
                    int i = args.i();
                    int j = args.i();
                    slot(i);
                    if (j == 40 || j >= 0 && j <= 8) {
                        click(i, j, ContainerInput.SWAP);
                        return 0;
                    } else {
                        throw new LuaError("The hotbar slot should be 0 to 8, or 40");
                    }
                });
        Api.fn(
                "inventory",
                "drop(slot: number, all: boolean?)",
                "Drops an item from a window slot.",
                Perm.ITEMS,
                args -> {
                    int i = args.i();
                    slot(i);
                    click(i, args.bool(false) ? 1 : 0, ContainerInput.THROW);
                    return 0;
                });
        Api.fn(
                "inventory",
                "close()",
                "Closes the open window.",
                Perm.ITEMS,
                args -> {
                    me().closeContainer();
                    return 0;
                });
        Api.lib("input", "Keys and mouse.");
        Api.fn(
                "input",
                "isDown(key: string): boolean",
                "If a key is held, like \"R\", \"Space\" or \"Mouse 4\".",
                args -> args.out(mc().gui.screen() == null && Keys.down(args.str())));
        Api.fn(
                "input",
                "hold(action: string, down: boolean)",
                "Holds or lets go of a game action. Actions are forward, back, left, right, jump, sneak, sprint, attack, use.",
                args -> {
                    Keys.hold(Script.current(), args.str(), args.bool());
                    return 0;
                });
        Api.fn("input", "holding(action: string): boolean", "If a game action is held now.", args -> args.out(Keys.mapping(args.str()).isDown()));
        Api.lib("chat", "The chat.");
        Api.fn(
                "chat",
                "show(text: string)",
                "Shows a message that only you see.",
                args -> {
                    String string = args.str();
                    if (mc().player != null) {
                        mc().player
                                .sendSystemMessage(
                                        Component.literal(
                                                string.length() > 1000
                                                        ? string.substring(0, 1000)
                                                        : string));
                    }

                    return 0;
                });
        Api.fn(
                "chat",
                "send(text: string)",
                "Sends a chat message. Text that starts with / runs a command.",
                Perm.CHAT,
                args -> {
                    String string = args.str().replaceAll("[\\p{Cntrl}§]", "").strip();
                    if (!string.isEmpty() && string.length() <= 256) {
                        Script script = Script.current();
                        if (!ScriptManager.mayChat(script)) {
                            throw new LuaError("Scripts can send at most 10 messages in 10 seconds");
                        }

                        me();
                        if (string.startsWith("/")) {
                            mc().getConnection().sendCommand(string.substring(1));
                        } else {
                            mc().getConnection().sendChat(string);
                        }

                        return 0;
                    } else {
                        throw new LuaError("A message should be 1 to 256 letters long");
                    }
                });
        Api.lib("sound", "Sounds that only you hear.");
        Api.fn(
                "sound",
                "play(name: string, volume: number?, pitch: number?)",
                "Plays a game sound, like block.note_block.bell.",
                args -> {
                    String string = args.str();
                    float f = Math.max(0.0F, Math.min(1.0F, args.f(1.0)));
                    float g = Math.max(0.5F, Math.min(2.0F, args.f(1.0)));
                    SoundEvent soundEvent =
                            (SoundEvent)
                                    BuiltInRegistries.SOUND_EVENT
                                            .getOptional(id(string))
                                            .orElseThrow(
                                                    () -> {
                                                        String string2 = String.valueOf(string);
                                                        return new LuaError("There is no sound called " + string2);
                                                    });
                    mc().getSoundManager()
                            .play(SimpleSoundInstance.forUI(Holder.direct(soundEvent), g, f));
                    return 0;
                });
        Api.lib("friends", "Your Clarity friends list.");
        Api.fn(
                "friends",
                "has(name: string): boolean",
                "If a player is your friend.",
                args -> args.out(FriendManager.isFriend(null, args.str())));
        Api.lib("packets", "What the game sends and receives. Names are like ServerboundSwingPacket.");
        Api.fn(
                "packets",
                "block(name: string, on: boolean?)",
                "Stops every incoming packet with this name until you turn it off.",
                Perm.PACKETS,
                args -> {
                    Script script = Script.current();
                    String string = args.str();
                    if (args.bool(true)) {
                        if (script.blockedPackets.size() > 100) {
                            throw new LuaError("Too many blocked packets");
                        }

                        script.blockedPackets.add(string);
                    } else {
                        script.blockedPackets.remove(string);
                    }

                    ScriptManager.packetsChanged();
                    return 0;
                });
        Types.add("Packet", LibGame.Pkt.class, "A packet.")
                .prop("name", "string", "Its name.", object -> ((LibGame.Pkt) object).name())
                .prop("fields", "{string}", "The names of what is in it.", object -> ((LibGame.Pkt) object).fields())
                .fn(
                        "get(field: string): any",
                        "Reads something in it.",
                        (object, args) -> args.out(((LibGame.Pkt) object).get(args.str())));
    }

    record Pkt(Object packet) {
        private static final Map<Class, Map<String, Field>> CACHE = new HashMap<>();

        String name() {
            return this.packet.getClass().getSimpleName();
        }

        static boolean open(Object object) {
            String string = object.getClass().getName();
            return string.startsWith("net.minecraft.network.protocol.game.") && !string.contains("ChatSession");
        }

        private static Map<String, Field> of(Class class_) {
            return CACHE.computeIfAbsent(
                            class_,
                            parameterClass -> {
                                LinkedHashMap<String, Field> linkedHashMap = new LinkedHashMap<>();

                                for (Class class_xx = (Class) parameterClass;
                                        class_xx != null && class_xx != Object.class;
                                        class_xx = class_xx.getSuperclass()) {
                                    for (Field field : class_xx.getDeclaredFields()) {
                                        if (!Modifier.isStatic(field.getModifiers())) {
                                            try {
                                                field.setAccessible(true);
                                                linkedHashMap.putIfAbsent(field.getName(), field);
                                            } catch (RuntimeException runtimeException) {
                                            }
                                        }
                                    }
                                }

                                return linkedHashMap;
                            });
        }

        List fields() {
            return new ArrayList<>(of(this.packet.getClass()).keySet());
        }

        Object get(String string) {
            Field field = (Field) of(this.packet.getClass()).get(string);
            if (field == null) {
                String string5 = this.name();
                String string4 =
                        String.valueOf(
                                String.join(", ", of(this.packet.getClass()).keySet()));
                String string3 = String.valueOf(string);
                String string2 = String.valueOf(string5);
                throw new LuaError(string2 + " has no " + string3 + ". It has " + string4);
            }

            Object object;
            try {
                object = field.get(this.packet);
            } catch (IllegalAccessException illegalAccessException) {
                return null;
            }
            return switch (object) {
                case null -> null;
                case Boolean boolean_ -> boolean_;
                case Number number -> number;
                case String string1 -> string1;
                case Vec3 vec3 -> vec3;
                case BlockPos blockPos -> Vec3.atLowerCornerOf(blockPos);
                case Component component -> component.getString();
                case ItemStack itemStack -> itemStack;
                case Enum enum_ -> enum_.name();
                default -> String.valueOf(object);
            };
        }

        @Override
        public String toString() {
            return this.name();
        }

    }
}
