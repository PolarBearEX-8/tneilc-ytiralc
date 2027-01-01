package dev.clarity.script;

import need.clarity.lib.luau.LuaState;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import dev.clarity.LocalPlayerRotationState;
import need.clarity.lib.luau.LuaError;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.modules.combat.Reach;
import dev.clarity.modules.movement.MoveFix;
import dev.clarity.modules.visual.Freecam;
import dev.clarity.render.worldfx.GoreFx;
import dev.clarity.render.worldfx.KillCredit;
import dev.clarity.util.PlaceArbiter;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerAbilitiesPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.StatusOnly;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

final class LibAct {
    private static final Map<Integer, Float> HEALTH = new HashMap<>();
    private static boolean ground = true;
    private static boolean tracking;
    private static double top;
    private static final String KINDS = "swing {}, attack {entity}, interact {entity, hand}, slot {slot}, useItem {hand, yaw, pitch}, useOn {pos, side, hand, hit}, action {action, pos, side}, command {action}, input {forward, back, left, right, jump, sneak, sprint}, move {pos, yaw, pitch, onGround, collision}, closeWindow {} and abilities {flying}";

    private LibAct() {}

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

    static void tick() {
        Minecraft minecraft = mc();
        LocalPlayer localPlayer = minecraft.player;
        boolean bl = ScriptManager.listening("kill") || ScriptManager.listening("damage");
        boolean bl1 = ScriptManager.listening("jump") || ScriptManager.listening("land");
        if (localPlayer != null && minecraft.level != null && bl) {
            HEALTH.keySet().removeIf(integer -> minecraft.level.getEntity(integer) == null);

            for (Entity entity : minecraft.level.entitiesForRendering()) {
                if (entity instanceof LivingEntity livingEntity) {
                    float f = livingEntity.getHealth() + livingEntity.getAbsorptionAmount();
                    Float float1 = HEALTH.put(entity.getId(), f);
                    if (float1 != null && !(float1 <= f) && tracking) {
                        each(
                                "damage",
                                luaState -> {
                                    Lua.push(luaState, entity);
                                    luaState.pushNumber(float1 - f);
                                });
                        if (livingEntity.getHealth() <= 0.0F) {
                            boolean bl2 = entity != localPlayer && KillCredit.mine(livingEntity);
                            each(
                                    "kill",
                                    luaState -> {
                                        Lua.push(luaState, entity);
                                        luaState.pushBoolean(bl2);
                                    });
                        }
                    }
                }
            }

            tracking = true;
        } else {
            HEALTH.clear();
            tracking = false;
        }

        if (localPlayer != null && bl1) {
            boolean bl3 = localPlayer.onGround();
            Vec3 vec3 = localPlayer.position();
            if (!bl3 && ground && localPlayer.getDeltaMovement().y > 0.0) {
                each("jump", luaState -> Lua.push(luaState, vec3));
            }

            top = bl3 && ground ? vec3.y : Math.max(top, vec3.y);
            double d = Math.max(0.0, top - vec3.y);
            if (bl3 && !ground) {
                each(
                        "land",
                        luaState -> {
                            Lua.push(luaState, vec3);
                            luaState.pushNumber(d);
                        });
                top = vec3.y;
            }

            ground = bl3;
        }
    }

    private static void each(String string, Consumer<LuaState> consumer) {
        for (Script script : ScriptManager.running()) {
            script.fire(string, null, consumer);
        }
    }

    static void wear() {
        LocalPlayer localPlayer = mc().player;
        if (localPlayer != null) {
            boolean bl =
                    mc().options.getCameraType().isFirstPerson() && !Freecam.isActive()
                            || GoreFx.hidesLocalPlayer();

            for (Script script : ScriptManager.running()) {
                if (script.listens("wear")) {
                    for (Mode mode : List.copyOf(script.modes)) {
                        if (mode.live()
                                && (!bl
                                        || Boolean.FALSE.equals(
                                                LibCore.value(mode.module, "Hide In First Person")))) {
                            LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
                            Object object = LibCore.value(mode.module, "Scale");
                            Object object1 = LibCore.value(mode.module, "Height");
                            Object object2 = LibCore.value(mode.module, "Opacity");
                            linkedHashMap.put(
                                    "scale",
                                    object instanceof Number number ? number.doubleValue() : 1.0);
                            linkedHashMap.put(
                                    "opacity",
                                    object2 instanceof Number number1
                                            ? number1.doubleValue()
                                            : 1.0);
                            linkedHashMap.put(
                                    "offset",
                                    new Vec3(
                                            0.0,
                                            object1 instanceof Number number2
                                                    ? number2.doubleValue() * 16.0
                                                    : 0.0,
                                            0.0));
                            linkedHashMap.put(
                                    "throughWalls",
                                    Boolean.TRUE.equals(LibCore.value(mode.module, "Through Walls")));
                            linkedHashMap.put(
                                    "fullbright",
                                    Boolean.TRUE.equals(LibCore.value(mode.module, "Fullbright")));
                            linkedHashMap.put(
                                    "animate",
                                    !Boolean.FALSE.equals(LibCore.value(mode.module, "Animate")));
                            boolean bl1 =
                                    !Boolean.FALSE.equals(LibCore.value(mode.module, "Natural Colors"));
                            linkedHashMap.put("naturalColors", bl1);
                            if (!bl1) {
                                linkedHashMap.put(
                                        "color1",
                                        Colors.lua(
                                                0xFF000000
                                                        | ThemeColors.resolveRgb(
                                                                LibCore.value(
                                                                        mode.module, "Color"),
                                                                ThemeColors.getAccentRgb(),
                                                                false)));
                                linkedHashMap.put(
                                        "color2",
                                        Colors.lua(
                                                0xFF000000
                                                        | ThemeColors.resolveRgb(
                                                                LibCore.value(
                                                                        mode.module, "Second Color"),
                                                                ThemeColors.getAccent2Rgb(),
                                                                true)));
                            }

                            linkedHashMap.put("firstPerson", !bl);
                            script.fire(
                                    "wear",
                                    mode,
                                    luaState -> {
                                        Lua.push(luaState, localPlayer);
                                        Lua.push(luaState, linkedHashMap);
                                    });
                        }
                    }
                }
            }
        }
    }

    private static String cannotAttack(Entity entity, double d) {
        LocalPlayer localPlayer = me();
        if (entity.isRemoved()
                || entity instanceof LivingEntity livingEntity && !livingEntity.isAlive()) {
            return "it is dead";
        }

        if (GrimWatch.movedNow()) {
            return "your movement of this tick was already sent";
        }

        if (GrimWatch.attackedNow()) {
            return "you already hit something in this tick";
        }

        if (GrimWatch.placedNow() || PlaceArbiter.used()) {
            return "you already clicked a block in this tick";
        }

        if (localPlayer.isUsingItem()) {
            return "you use an item";
        }

        if (mc().gui.screen() != null) {
            return "a menu is open";
        }

        Vec3 vec33 = localPlayer.getEyePosition();
        Vec3 vec3 =
                vec33.add(
                        AimAssist.getRotationVector(
                                        Script.current().aim.pitch(), Script.current().aim.yaw())
                                .scale(d));
        AABB aABB = entity.getBoundingBox();
        if (!aABB.contains(vec33)) {
            Vec3 vec31 = (Vec3) aABB.clip(vec33, vec3).orElse(null);
            if (vec31 == null) {
                return aABB.distanceToSqr(vec33) > d * d ? "it is too far away" : "you do not look at it yet";
            }

            BlockHitResult blockHitResult =
                    localPlayer
                            .level()
                            .clip(
                                    new ClipContext(
                                            vec33, vec31, Block.OUTLINE, Fluid.NONE, localPlayer));
            if (blockHitResult.getType() != Type.MISS
                    && blockHitResult.getLocation().distanceToSqr(vec33)
                            < vec31.distanceToSqr(vec33) - 1.0E-4) {
                return "a wall is in the way";
            }

            InterpolationHandler interpolationHandler = entity.getInterpolation();
            Vec3 vec32 =
                    interpolationHandler != null && interpolationHandler.hasActiveInterpolation()
                            ? interpolationHandler.target().position().subtract(entity.position())
                            : new Vec3(entity.getX() - entity.xo, 0.0, entity.getZ() - entity.zo);

            for (double e :
                    interpolationHandler != null && interpolationHandler.hasActiveInterpolation()
                            ? new double[] {0.3333333333333333, 1.0}
                            : new double[] {1.0}) {
                AABB aABB1 = aABB.move(vec32.scale(e));
                if (!aABB1.contains(vec33) && aABB1.clip(vec33, vec3).isEmpty()) {
                    return "it moves out of your aim or reach";
                }
            }
        }

        return null;
    }

    private static String cannotPlace(BlockPos blockPos) {
        LocalPlayer localPlayer = me();
        if (GrimWatch.movedNow()) {
            return "your movement of this tick was already sent";
        } else if (GrimWatch.placedNow() || PlaceArbiter.used()) {
            return "you already clicked a block in this tick";
        } else if (GrimWatch.attackedNow() || PlaceArbiter.struck()) {
            return "you already hit something in this tick";
        } else if (mc().gui.screen() != null) {
            return "a menu is open";
        } else {
            double d = Reach.vanillaBlockReach(localPlayer);
            Vec3 vec3 = localPlayer.getEyePosition();
            Vec3 vec31 =
                    AimAssist.getRotationVector(
                            Script.current().aim.pitch(), Script.current().aim.yaw());
            AABB aABB = new AABB(blockPos);
            if (aABB.distanceToSqr(vec3) > d * d) {
                return "it is too far away";
            } else {
                BlockHitResult blockHitResult =
                        localPlayer
                                .level()
                                .clip(
                                        new ClipContext(
                                                vec3,
                                                vec3.add(vec31.scale(d)),
                                                Block.OUTLINE,
                                                Fluid.NONE,
                                                localPlayer));
                if (blockHitResult.getType() == Type.MISS) {
                    return "you do not look at a block";
                } else {
                    return !blockHitResult.getBlockPos().equals(blockPos)
                                    && !blockHitResult
                                            .getBlockPos()
                                            .relative(blockHitResult.getDirection())
                                            .equals(blockPos)
                            ? "you do not look at it yet"
                            : null;
                }
            }
        }
    }

    private static Enum pick(Class class_, Object object, Enum enum_) {
        if (object == null && enum_ != null) {
            return enum_;
        }

        for (Enum enum_x : (Enum[]) class_.getEnumConstants()) {
            if (enum_x.name().equalsIgnoreCase(String.valueOf(object).replace(' ', '_'))) {
                return enum_x;
            }
        }

        String string2 = String.valueOf(object);
        String string1 = String.valueOf(Arrays.toString(class_.getEnumConstants()));
        String string = String.valueOf(string2);
        throw new LuaError(string + " is not one of " + string1);
    }

    private static InteractionHand hand(Map<String, Object> map) {
        return "off".equals(map.get("hand"))
                ? InteractionHand.OFF_HAND
                : InteractionHand.MAIN_HAND;
    }

    private static double n(Map<String, Object> map, String string, double d) {
        return map.get(string) instanceof Double double1 && Double.isFinite(double1) ? double1 : d;
    }

    private static boolean b(Map<String, Object> map, String string, boolean bl) {
        return map.get(string) instanceof Boolean boolean1 ? boolean1 : bl;
    }

    private static BlockPos pos(Map<String, Object> map) {
        if (map.get("pos") instanceof Vec3 vec3) {
            return BlockPos.containing(vec3);
        } else {
            throw new LuaError("This packet needs pos");
        }
    }

    private static Direction side(Map<String, Object> map) {
        return (Direction) pick(Direction.class, map.get("side"), Direction.UP);
    }

    private static int entity(Map<String, Object> map) {
        if (map.get("entity") instanceof Types.Ent ent) {
            return ent.need().getId();
        } else {
            throw new LuaError("This packet needs entity");
        }
    }

    private static Packet make(String string, Map<String, Object> map) {
        LocalPlayer localPlayer = me();

        return (switch (string) {
                    case "swing" ->
                            ServerboundPunchPacket.INSTANCE;
                    case "attack" ->
                            new ServerboundAttackPacket(entity(map));
                    case "interact" ->
                            new ServerboundInteractPacket(
                                    entity(map),
                                    hand(map),
                                    map.get("hit") instanceof Vec3 vec32 ? vec32 : Vec3.ZERO,
                                    localPlayer.isShiftKeyDown());
                    case "slot" -> {
                        int i = (int) n(map, "slot", -1.0);
                        if (i < 0 || i > 8) {
                            throw new LuaError("The slot should be 0 to 8");
                        }

                        yield new ServerboundSetCarriedItemPacket(i);
                    }
                    case "useItem" ->
                            new ServerboundUseItemPacket(
                                    hand(map),
                                    (int) n(map, "sequence", 0.0),
                                    (float) n(map, "yaw", localPlayer.getYRot()),
                                    (float) n(map, "pitch", localPlayer.getXRot()));
                    case "useOn" -> {
                        BlockPos blockPos = pos(map);
                        Direction direction = side(map);
                        yield new ServerboundUseItemOnPacket(
                                hand(map),
                                new BlockHitResult(
                                        map.get("hit") instanceof Vec3 vec33
                                                ? vec33
                                                : Vec3.atCenterOf(blockPos)
                                                        .add(
                                                                direction.getStepX() * 0.5,
                                                                direction.getStepY() * 0.5,
                                                                direction.getStepZ() * 0.5),
                                        direction,
                                        blockPos,
                                        false),
                                (int) n(map, "sequence", 0.0));
                    }
                    case "action" ->
                            new ServerboundPlayerActionPacket(
                                    (Action) pick(Action.class, map.get("action"), null),
                                    map.get("pos") instanceof Vec3 vec31
                                            ? BlockPos.containing(vec31)
                                            : BlockPos.ZERO,
                                    (Direction)
                                            pick(
                                                    Direction.class,
                                                    map.get("side"),
                                                    Direction.DOWN),
                                    (int) n(map, "sequence", 0.0));
                    case "command" ->
                            new ServerboundPlayerCommandPacket(
                                    localPlayer,
                                    (ServerboundPlayerCommandPacket.Action)
                                            pick(
                                                    ServerboundPlayerCommandPacket.Action
                                                            .class,
                                                    map.get("action"),
                                                    null),
                                    (int) n(map, "data", 0.0));
                    case "input" ->
                            new ServerboundPlayerInputPacket(
                                    new Input(
                                            b(map, "forward", false),
                                            b(map, "back", false),
                                            b(map, "left", false),
                                            b(map, "right", false),
                                            b(map, "jump", false),
                                            b(map, "sneak", false),
                                            b(map, "sprint", false)));
                    case "move" -> {
                        boolean bl2 = b(map, "onGround", localPlayer.onGround());
                        boolean bl = b(map, "collision", localPlayer.horizontalCollision);
                        boolean bl1 = map.containsKey("yaw") || map.containsKey("pitch");
                        float f = (float) n(map, "yaw", localPlayer.getYRot());
                        float g = (float) n(map, "pitch", localPlayer.getXRot());
                        yield map.get("pos") instanceof Vec3 vec3
                                ? (bl1
                                        ? new PosRot(vec3.x, vec3.y, vec3.z, f, g, bl2, bl)
                                        : new Pos(vec3.x, vec3.y, vec3.z, bl2, bl))
                                : (bl1 ? new Rot(f, g, bl2, bl) : new StatusOnly(bl2, bl));
                    }
                    case "closeWindow" ->
                            new ServerboundContainerClosePacket(
                                    localPlayer.containerMenu.containerId);
                    case "abilities" -> {
                        Abilities abilities = new Abilities();
                        abilities.flying = b(map, "flying", false);
                        yield new ServerboundPlayerAbilitiesPacket(abilities);
                    }
                    default -> {
                        String string1 = String.valueOf(string);
                        throw new LuaError("There is no packet called " + string1 + ". Use swing {}, attack {entity}, interact {entity, hand}, slot {slot}, useItem {hand, yaw, pitch}, useOn {pos, side, hand, hit}, action {action, pos, side}, command {action}, input {forward, back, left, right, jump, sneak, sprint}, move {pos, yaw, pitch, onGround, collision}, closeWindow {} and abilities {flying}");
                    }
                });
    }

    static void register() {
        Api.fn(
                "aim",
                "look(yaw: number, pitch: number, speed: number?)",
                "Aims silently at a yaw and pitch. Call it every tick to keep it. Speed is degrees per tick from 1 to 180.",
                args -> {
                    me();
                    Script script = Script.current();
                    script.aim.owner = script.acting;
                    float f = args.f();
                    float g = args.f();
                    script.aim.look(f, g, args.num(90.0));
                    return 0;
                });
        Api.fn(
                "aim",
                "sent(): (number, number)",
                "The yaw and pitch that were really sent to the server last.",
                args -> {
                    LocalPlayer localPlayer = me();
                    boolean bl = LocalPlayerRotationState.sentAny;
                    args.out(bl ? LocalPlayerRotationState.sentYaw : localPlayer.getYRot());
                    args.out(bl ? LocalPlayerRotationState.sentPitch : localPlayer.getXRot());
                    return 2;
                });
        Api.fn("aim", "active(): boolean", "If your script aims silently now.", args -> args.out(Script.current().aim.active()));
        Api.fn(
                "aim",
                "fixMovement(on: boolean)",
                "While you aim silently, your keys still walk where the camera looks and the movement fits what the server sees. It is on by default. Without it, forward walks to where you aim.",
                args -> {
                    Script.current().aim.fix = args.bool();
                    return 0;
                });
        Types.add("MoveInput", MoveFix.EventMovementInput.class, "What you press this tick. Change it in the \"move\" event.")
                .prop(
                        "forward",
                        "boolean",
                        "Walk forward.",
                        object -> ((MoveFix.EventMovementInput) object).forward,
                        (object, args) -> {
                            ((MoveFix.EventMovementInput) object).forward = args.bool();
                            ((MoveFix.EventMovementInput) object).aimed = false;
                            ((MoveFix.EventMovementInput) object).syncFloatsFromBooleans();
                        })
                .prop(
                        "back",
                        "boolean",
                        "Walk back.",
                        object -> ((MoveFix.EventMovementInput) object).back,
                        (object, args) -> {
                            ((MoveFix.EventMovementInput) object).back = args.bool();
                            ((MoveFix.EventMovementInput) object).aimed = false;
                            ((MoveFix.EventMovementInput) object).syncFloatsFromBooleans();
                        })
                .prop(
                        "left",
                        "boolean",
                        "Walk left.",
                        object -> ((MoveFix.EventMovementInput) object).left,
                        (object, args) -> {
                            ((MoveFix.EventMovementInput) object).left = args.bool();
                            ((MoveFix.EventMovementInput) object).aimed = false;
                            ((MoveFix.EventMovementInput) object).syncFloatsFromBooleans();
                        })
                .prop(
                        "right",
                        "boolean",
                        "Walk right.",
                        object -> ((MoveFix.EventMovementInput) object).right,
                        (object, args) -> {
                            ((MoveFix.EventMovementInput) object).right = args.bool();
                            ((MoveFix.EventMovementInput) object).aimed = false;
                            ((MoveFix.EventMovementInput) object).syncFloatsFromBooleans();
                        })
                .prop(
                        "jump",
                        "boolean",
                        "Jump.",
                        object -> ((MoveFix.EventMovementInput) object).jump,
                        (object, args) -> ((MoveFix.EventMovementInput) object).jump = args.bool())
                .prop(
                        "sneak",
                        "boolean",
                        "Sneak.",
                        object -> ((MoveFix.EventMovementInput) object).sneak,
                        (object, args) -> ((MoveFix.EventMovementInput) object).sneak = args.bool())
                .prop(
                        "sprint",
                        "boolean",
                        "Sprint.",
                        object -> ((MoveFix.EventMovementInput) object).sprint,
                        (object, args) ->
                                ((MoveFix.EventMovementInput) object).sprint = args.bool())
                .fn(
                        "walkTo(target: vector | Entity)",
                        "Presses the keys that bring you closest to a place, also while you aim silently somewhere else.",
                        (object, args) -> {
                            MoveFix.EventMovementInput eventMovementInput =
                                    (MoveFix.EventMovementInput) object;
                            Vec3 vec3 = args.vec();
                            Vec3 vec31 = me().position();
                            float f =
                                    AimAssist.hasSilentRotation()
                                                    && MoveFix.shouldApplyRotationFix()
                                            ? AimAssist.getSilentServerYaw()
                                            : me().getYRot();
                            float[] g =
                                    MoveFix.bestInputFor(
                                            f, MoveFix.yawOf(vec3.x - vec31.x, vec3.z - vec31.z));
                            eventMovementInput.forwardAmount = g[0];
                            eventMovementInput.sidewaysAmount = g[1];
                            eventMovementInput.syncBooleansFromFloats();
                            eventMovementInput.aimed = true;
                            return 0;
                        })
                .fn(
                        "stop()",
                        "Lets go of every key.",
                        (object, args) -> {
                            MoveFix.EventMovementInput eventMovementInput =
                                    (MoveFix.EventMovementInput) object;
                            eventMovementInput.forward =
                                    eventMovementInput.back =
                                            eventMovementInput.left =
                                                    eventMovementInput.right =
                                                            eventMovementInput.jump =
                                                                    eventMovementInput.sneak =
                                                                            eventMovementInput
                                                                                            .sprint =
                                                                                    false;
                            eventMovementInput.syncFloatsFromBooleans();
                            return 0;
                        });
        Api.fn(
                "player",
                "setPos(pos: vector)",
                "Moves you there at once. Servers with an anti cheat put you back.",
                args -> {
                    me().setPos(args.vec());
                    return 0;
                });
        Api.fn(
                "player",
                "stopUsing()",
                "Stops eating, blocking or drawing a bow.",
                args -> {
                    LocalPlayer localPlayer = me();
                    if (localPlayer.isUsingItem()) {
                        mc().gameMode.releaseUsingItem(localPlayer);
                    }

                    return 0;
                });
        Api.fn(
                "player",
                "interact(target: Entity, hand: string?): boolean",
                "Right clicks an entity.",
                args -> {
                    Entity entity = args.entity();
                    InteractionHand interactionHand =
                            args.str("main").equals("off")
                                    ? InteractionHand.OFF_HAND
                                    : InteractionHand.MAIN_HAND;
                    Vec3 vec3 = entity.getBoundingBox().getCenter();
                    return args.out(
                            mc().gameMode
                                    .interact(
                                            me(),
                                            entity,
                                            new EntityHitResult(entity, vec3),
                                            interactionHand)
                                    .consumesAction());
                });
        Api.fn("player", "sprinting(): boolean", "If you sprint.", args -> args.out(me().isSprinting()));
        Api.fn("player", "collided(): boolean", "If you walk against a wall.", args -> args.out(me().horizontalCollision));
        Api.lib("grim", "Helpers that keep a script clean on servers with the Grim anti cheat. Use them in the \"tick\" event. The full rules are in the grim_guide tool of the AI connection.");
        Api.fn(
                "grim",
                "canAttack(target: Entity, reach: number?): (boolean, string?)",
                "If a hit is allowed right now, and why not. It checks distance, aim, where the target moves next, walls, item use and what you already did in this tick. The reach is never more than the normal reach.",
                args -> {
                    Entity entity = args.entity();
                    String string =
                            cannotAttack(
                                    entity,
                                    Math.max(
                                            0.5,
                                            Math.min(Reach.vanillaEntityReach(me()), args.num(6.0))
                                                    - 0.005));
                    args.out(string == null);
                    args.out(string);
                    return 2;
                });
        Api.fn(
                "grim",
                "canPlace(pos: vector): (boolean, string?)",
                "If clicking or placing a block there is allowed right now, and why not.",
                args -> {
                    String string = cannotPlace(args.block());
                    args.out(string == null);
                    args.out(string);
                    return 2;
                });
        Api.fn(
                "grim",
                "watch(on: boolean): any",
                "Starts or stops the checker. When you stop it you get a table with problems, setbacksFromServer and a verdict.",
                args -> {
                    if (args.bool()) {
                        GrimWatch.start();
                        return 0;
                    } else {
                        return args.out(GrimWatch.stop());
                    }
                });
        Api.fn(
                "packets",
                "send(kind: string | Packet, fields: any?)",
                "Sends a packet. Kinds are swing {}, attack {entity}, interact {entity, hand}, slot {slot}, useItem {hand, yaw, pitch}, useOn {pos, side, hand, hit}, action {action, pos, side}, command {action}, input {forward, back, left, right, jump, sneak, sprint}, move {pos, yaw, pitch, onGround, collision}, closeWindow {} and abilities {flying}. You can also give a Packet from the packetSend event to send it later. Sending movement or clicks yourself is easy to notice for an anti cheat, so use the normal functions when there is one.",
                Perm.PACKETS,
                args -> {
                    Script script = Script.current();
                    me();
                    Packet packet;
                    if (args.L.toUserData(args.at) instanceof LibGame.Pkt pkt) {
                        args.at++;
                        if (!(pkt.packet() instanceof Packet packet1)
                                || packet1.type().flow() != PacketFlow.SERVERBOUND) {
                            throw new LuaError("Only packets that the game sends can be sent");
                        }

                        String string = pkt.name();
                        if (string.contains("Chat")
                                || string.contains("Command") && !string.contains("PlayerCommand")
                                || string.contains("Sign")
                                || string.contains("Book")) {
                            script.need(Perm.CHAT);
                        }

                        if (string.contains("Container")) {
                            script.need(Perm.ITEMS);
                        }

                        packet = packet1;
                    } else {
                        packet = make(args.str(), args.opts());
                    }

                    if (packet
                                    instanceof
                                    ServerboundPlayerActionPacket serverboundPlayerActionPacket
                            && serverboundPlayerActionPacket
                                    .getAction()
                                    .name()
                                    .toUpperCase(Locale.ROOT)
                                    .startsWith("DROP")) {
                        script.need(Perm.ITEMS);
                    }

                    if (++script.sentNow > 200) {
                        throw new LuaError("Scripts can send at most 200 packets in a tick");
                    }

                    mc().getConnection().send(packet);
                    return 0;
                });
    }
}
