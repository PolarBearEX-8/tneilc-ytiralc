package dev.clarity.script;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.modules.combat.Reach;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundAddEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

final class GrimWatch {
    private static final Map<String, GrimWatch.Found> FOUND = new LinkedHashMap<>();
    private static final List<Entity> HITS = new ArrayList<>();
    private static final List<BlockHitResult> PLACES = new ArrayList<>();
    private static boolean on;
    private static boolean moved;
    private static boolean ground;
    private static boolean wasGround2;
    private static boolean skip;
    private static boolean needSwing;
    private static int slot = -1;
    private static int sprint;
    private static int attacks;
    private static int places;
    private static int moves;
    private static int setbacks;
    private static int turns;
    private static int clicks;
    private static int pushed;
    private static int moveTicks;
    private static long tick;
    private static long lastMove;
    private static long since;
    private static float yaw;
    private static float pitch;
    private static float oldYaw;
    private static float oldPitch;
    private static double balance;
    private static double x;
    private static double y;
    private static double z;
    private static double dx;
    private static double dy;
    private static double dz;
    private static boolean seen;
    private static boolean seenRot;
    private static Vec3 eye;
    private static Vec3 oldEye;
    private static float carry = 0.91F;
    private static float lastSpeed;

    private GrimWatch() {}

    static boolean attackedNow() {
        return !HITS.isEmpty();
    }

    static boolean placedNow() {
        return !PLACES.isEmpty();
    }

    static boolean movedNow() {
        return moved;
    }

    static void start() {
        FOUND.clear();
        clicks = 0;
        turns = 0;
        setbacks = 0;
        moves = 0;
        places = 0;
        attacks = 0;
        balance = 0.0;
        lastMove = 0L;
        since = System.nanoTime();
        moveTicks = 0;
        pushed = 5;
        on = true;
    }

    static Map<String, Object> stop() {
        on = false;
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
        linkedHashMap.put("seconds", Math.round((System.nanoTime() - since) / 1.0E8) / 10.0);
        linkedHashMap.put(
                "sent",
                Map.of(
                        "movement",
                        moves,
                        "attacks",
                        attacks,
                        "block clicks",
                        places,
                        "turns",
                        turns,
                        "inventory clicks",
                        clicks));
        linkedHashMap.put("setbacksFromServer", setbacks);
        ArrayList<LinkedHashMap<String, Comparable>> arrayList = new ArrayList<>();

        for (var entry : FOUND.entrySet()) {
            LinkedHashMap<String, Comparable> linkedHashMap1 = new LinkedHashMap<>();
            linkedHashMap1.put("check", entry.getKey());
            linkedHashMap1.put("times", ((GrimWatch.Found) entry.getValue()).count);
            linkedHashMap1.put("what", ((GrimWatch.Found) entry.getValue()).what);
            linkedHashMap1.put("fix", ((GrimWatch.Found) entry.getValue()).fix);
            arrayList.add(linkedHashMap1);
        }

        if (setbacks > 0 && !FOUND.containsKey("Simulation")) {
            arrayList.add(
                    new LinkedHashMap<>(
                            Map.of(
                                    "check",
                                    "Simulation",
                                    "times",
                                    setbacks,
                                    "what",
                                    "The server moved you back, so it does not accept this movement",
                                    "fix",
                                    "Do not set your own speed or position. Change the input in the \"move\" event so the game does the movement")));
        }

        linkedHashMap.put("problems", arrayList);
        boolean bl =
                attacks + places + turns + clicks == 0
                        && moves < (System.nanoTime() - since) / 1.0E9 * 4.0;
        linkedHashMap.put(
                "verdict", !arrayList.isEmpty() ? "Grim would likely flag this. Fix the problems and run the check again." : (bl ? "This says nothing yet, because nothing was done in this time. Make sure the script really acts during the check. If it needs a target, check that one is close and allowed in the Targets module." : "Nothing found. This is a strong hint and not a guarantee, so also test it on the server for a while."));
        return linkedHashMap;
    }

    private static void found(String string, String string1, String string2) {
        if (on) {
            GrimWatch.Found found = FOUND.computeIfAbsent(string, string3 -> new GrimWatch.Found());
            found.count++;
            if (found.what == null || found.count < 3) {
                found.what = string1;
            }

            found.fix = string2;
        }
    }

    private static String r(double d) {
        return String.format(Locale.ROOT, "%.2f", d);
    }

    static void received(Object object) {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (localPlayer != null) {
            if (object instanceof ClientboundPlayerPositionPacket) {
                ScriptManager.main(
                        () -> {
                            if (on && System.nanoTime() - since > 0L) {
                                setbacks++;
                            }

                            pushed = 10;
                            seen = false;
                        });
            } else if (object
                                    instanceof
                                    ClientboundSetEntityMotionPacket
                                                    clientboundSetEntityMotionPacket
                            && clientboundSetEntityMotionPacket.id() == localPlayer.getId()
                    || object
                                    instanceof
                                    ClientboundAddEntityMotionPacket
                                                    clientboundAddEntityMotionPacket
                            && clientboundAddEntityMotionPacket.id() == localPlayer.getId()
                    || object
                                    instanceof
                                    ClientboundAddEntityMotionPacket
                                                    clientboundAddEntityMotionPacket1
                            && clientboundAddEntityMotionPacket1.id() == localPlayer.getId()
                    || object instanceof ClientboundExplodePacket) {
                ScriptManager.main(() -> pushed = 12);
            }
        }
    }

    private static void act(String string) {
        if (moved && !skip) {
            String string2 = "Post";
            String string1 = String.valueOf(string);
            found(string2, "A " + string1 + " was sent after the movement of the same tick", "Do it in the \"tick\" event. Do not use \"afterMove\", \"frame\" or packet events for it");
        }

        if (needSwing) {
            needSwing = false;
            found("PacketOrderB", "An attack was sent without a swing right after it", "Use player.attack, which swings for you");
        }
    }

    static void sent(Object object) {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (localPlayer == null) {
            slot = -1;
            sprint = 0;
            seenRot = false;
            seen = false;
        } else {
            switch (object) {
                case ServerboundAcceptTeleportationPacket serverboundAcceptTeleportationPacket:
                    x = serverboundAcceptTeleportationPacket.x();
                    y = serverboundAcceptTeleportationPacket.y();
                    z = serverboundAcceptTeleportationPacket.z();
                    yaw = oldYaw = serverboundAcceptTeleportationPacket.yRot();
                    pitch = oldPitch = serverboundAcceptTeleportationPacket.xRot();
                    pushed = 10;
                    seen = false;
                    break;
                case ServerboundMovePlayerPacket serverboundMovePlayerPacket:
                    move(localPlayer, serverboundMovePlayerPacket);
                    break;
                case ServerboundAttackPacket serverboundAttackPacket:
                    act("hit");
                    needSwing = true;
                    attacks++;
                    Entity entity =
                            Minecraft.getInstance().level == null
                                    ? null
                                    : Minecraft.getInstance()
                                            .level
                                            .getEntity(serverboundAttackPacket.entityId());
                    if (!HITS.isEmpty() && entity != null && !HITS.contains(entity)) {
                        found("MultiInteractA", "Two different targets were hit in one tick", "Hit one target per tick");
                    }

                    if (!PLACES.isEmpty()) {
                        found("MultiActionsF", "A hit and a block click were sent in the same tick", "Check grim.canAttack and grim.canPlace, and do only one of them per tick");
                    }

                    if (localPlayer.isUsingItem()) {
                        found("MultiActionsA", "A hit was sent while an item is used", "Wait until player.get().usingItem is false, or call player.stopUsing() one tick earlier");
                    }

                    if (entity != null) {
                        HITS.add(entity);
                    }
                    break;
                case ServerboundPunchPacket serverboundPunchPacket:
                    needSwing = false;
                    break;
                case ServerboundInteractPacket serverboundInteractPacket:
                    act("click on an entity");
                    break;
                case ServerboundUseItemOnPacket serverboundUseItemOnPacket:
                    act("block click");
                    places++;
                    BlockHitResult blockHitResult = serverboundUseItemOnPacket.hitResult();
                    if (!HITS.isEmpty()) {
                        found("MultiActionsF", "A hit and a block click were sent in the same tick", "Check grim.canAttack and grim.canPlace, and do only one of them per tick");
                    }

                    for (BlockHitResult blockHitResult1 :
                            (Iterable<BlockHitResult>) PLACES) {
                        if (!blockHitResult1.getBlockPos().equals(blockHitResult.getBlockPos())
                                || blockHitResult1.getDirection()
                                        != blockHitResult.getDirection()) {
                            found("MultiPlace", "Two different blocks were clicked in one tick", "Click one block per tick. world.place returns false when the click of this tick is used");
                            break;
                        }
                    }

                    ClientLevel clientLevel = Minecraft.getInstance().level;
                    if (clientLevel != null
                            && clientLevel.getBlockState(blockHitResult.getBlockPos()).isAir()) {
                        found("AirLiquidPlace", "A block was placed against air", "Only click blocks that are really there");
                    }

                    Vec3 vec3 =
                            blockHitResult
                                    .getLocation()
                                    .subtract(Vec3.atLowerCornerOf(blockHitResult.getBlockPos()));
                    if (vec3.x < -0.001
                            || vec3.y < -0.001
                            || vec3.z < -0.001
                            || vec3.x > 1.001
                            || vec3.y > 1.51
                            || vec3.z > 1.001) {
                        found("InvalidPlace", "The click was outside of the block", "Use world.place or world.useBlock");
                    }

                    PLACES.add(blockHitResult);
                    break;
                case ServerboundUseItemPacket serverboundUseItemPacket:
                    act("item use");
                    break;
                case ServerboundPlayerActionPacket serverboundPlayerActionPacket:
                    act("mining or drop action");
                    break;
                case ServerboundSetCarriedItemPacket serverboundSetCarriedItemPacket:
                    act("slot change");
                    if (serverboundSetCarriedItemPacket.getSlot() == slot) {
                        found("BadPacketsA", "The same hotbar slot was selected again", "Only change the slot when it is another one. inventory.select does this for you");
                    }

                    slot = serverboundSetCarriedItemPacket.getSlot();
                    break;
                case ServerboundPlayerCommandPacket serverboundPlayerCommandPacket:
                    byte b =
                            switch (serverboundPlayerCommandPacket.getAction()) {
                                case START_SPRINTING -> 1;
                                case STOP_SPRINTING -> -1;
                                default -> 0;
                            };
                    if (b != 0 && b == sprint) {
                        String string1 = "BadPacketsF";
                        String string = String.valueOf(b > 0 ? "started" : "stopped");
                        found(string1, "Sprint was " + string + " twice in a row", "Use the \"move\" event and input.sprint instead of sprint packets");
                    }

                    if (b != 0) {
                        sprint = b;
                    }
                    break;
                case ServerboundContainerClickPacket serverboundContainerClickPacket:
                    clicks++;
                    act("inventory click");
                    Input input = localPlayer.input.keyPresses;
                    if (input.forward()
                            || input.backward()
                            || input.left()
                            || input.right()
                            || input.jump()
                            || localPlayer.isSprinting()) {
                        found("InventoryMove", "An item was moved while walking, jumping or sprinting", "Stop for one tick first. Set every field of the input to false in the \"move\" event, then click");
                    }
                    break;
                case ServerboundClientTickEndPacket serverboundClientTickEndPacket:
                    end(localPlayer);
                    break;
                default:
            }
        }
    }

    private static void move(
            LocalPlayer localPlayer, ServerboundMovePlayerPacket serverboundMovePlayerPacket) {
        if (skip) {
            skip = false;
            x = serverboundMovePlayerPacket.getX(x);
            y = serverboundMovePlayerPacket.getY(y);
            z = serverboundMovePlayerPacket.getZ(z);
            yaw = oldYaw = serverboundMovePlayerPacket.getYRot(yaw);
            pitch = oldPitch = serverboundMovePlayerPacket.getXRot(pitch);
            seen = false;
        } else {
            if (moved) {
                found("Timer", "Two movements were sent in one tick", "Do not send movement packets yourself");
            }

            moved = true;
            moves++;
            long l = System.nanoTime();
            if (lastMove != 0L) {
                balance = Math.max(-1500.0, balance + 50.0 - (l - lastMove) / 1000000.0);
                if (balance > 150.0) {
                    found("Timer", "The game ran faster than 20 ticks a second", "Do not speed up the game or send extra movement");
                    balance = 0.0;
                }
            }

            lastMove = l;
            oldYaw = yaw;
            oldPitch = pitch;
            if (serverboundMovePlayerPacket.hasRotation()) {
                turns++;
                float f = serverboundMovePlayerPacket.getYRot(yaw);
                float g = serverboundMovePlayerPacket.getXRot(pitch);
                if (Math.abs(g) > 90.001F) {
                    String string3 = "BadPacketsD";
                    String string = String.valueOf(r(g));
                    found(string3, "The pitch was " + string, "Keep the pitch between -90 and 90. The aim functions do this for you");
                }

                if (seenRot
                        && f == yaw
                        && g == pitch
                        && !serverboundMovePlayerPacket.hasPosition()) {
                    found("AimDuplicateLook", "The same rotation was sent twice", "Use the aim functions and not packets for turning");
                }

                if (seenRot && Math.abs(f - yaw) > 320.0F && Math.abs(oldYaw - yaw) < 30.0F) {
                    String string2 = "AimModulo360";
                    String string1 = String.valueOf(r(f - yaw));
                    found(string2, "The yaw jumped by " + string1 + " degrees", "Do not wrap the yaw to -180 and 180. Use aim.look, which keeps it continuous");
                }

                yaw = f;
                pitch = g;
                seenRot = true;
            }
        }
    }

    private static double reach(Vec3 vec3, AABB aABB) {
        double d = Math.max(0.0, Math.max(aABB.minX - vec3.x, vec3.x - aABB.maxX));
        double e = Math.max(0.0, Math.max(aABB.minY - vec3.y, vec3.y - aABB.maxY));
        double f = Math.max(0.0, Math.max(aABB.minZ - vec3.z, vec3.z - aABB.maxZ));
        return Math.sqrt(d * d + e * e + f * f);
    }

    private static boolean ray(Vec3 vec3, float f, float g, AABB aABB, double d) {
        return aABB.contains(vec3)
                ? true
                : aABB.clip(vec3, vec3.add(AimAssist.getRotationVector(g, f).scale(d))).isPresent();
    }

    private static void end(LocalPlayer localPlayer) {
        tick++;
        if (needSwing) {
            needSwing = false;
            found("PacketOrderB", "An attack was sent without a swing right after it", "Use player.attack, which swings for you");
        }

        oldEye = eye == null ? localPlayer.getEyePosition() : eye;
        eye = localPlayer.getEyePosition();
        if (on) {
            for (Entity entity : (Iterable<Entity>) HITS) {
                double d = Reach.vanillaEntityReach(localPlayer);
                double f =
                        Math.min(
                                reach(eye, entity.getBoundingBox()),
                                reach(oldEye, entity.getBoundingBox()));
                AABB aABB = entity.getBoundingBox().inflate(0.12);
                AABB aABB1 =
                        aABB.move(
                                entity.xOld - entity.getX(),
                                entity.yOld - entity.getY(),
                                entity.zOld - entity.getZ());
                if (f > d + 0.02) {
                    String string6 = "Reach";
                    String string7 = r(f);
                    String string1 = String.valueOf(r(d));
                    String string = String.valueOf(string7);
                    found(string6, "A hit was sent from " + string + " blocks away. The limit is " + string1, "Only hit when grim.canAttack(target) is true");
                } else {
                    boolean bl = false;

                    for (Vec3 vec3 : new Vec3[] {eye, oldEye}) {
                        for (AABB aABB2 : new AABB[] {aABB, aABB1}) {
                            bl |=
                                    ray(vec3, yaw, pitch, aABB2, d + 1.0)
                                            || ray(vec3, oldYaw, oldPitch, aABB2, d + 1.0)
                                            || ray(vec3, yaw, oldPitch, aABB2, d + 1.0);
                        }
                    }

                    if (!bl) {
                        found("Hitboxes", "A hit was sent while the server sees you look past the target", "Call aim.at(target) every tick and only hit when grim.canAttack(target) is true");
                    }
                }
            }

            for (BlockHitResult blockHitResult : (Iterable<BlockHitResult>) PLACES) {
                AABB aABB3 = new AABB(blockHitResult.getBlockPos());
                double e = Reach.vanillaBlockReach(localPlayer);
                double g = Math.min(reach(eye, aABB3), reach(oldEye, aABB3));
                if (g > e + 0.02) {
                    String string4 = "FarPlace";
                    String string5 = r(g);
                    String string3 = String.valueOf(r(e));
                    String string2 = String.valueOf(string5);
                    found(string4, "A block " + string2 + " blocks away was clicked. The limit is " + string3, "Only click blocks within 4.5 blocks");
                }

                boolean bl1 = false;

                for (Vec3 vec31 : new Vec3[] {eye, oldEye}) {
                    bl1 |=
                            ray(vec31, yaw, pitch, aABB3.inflate(0.05), 7.0)
                                    || ray(vec31, oldYaw, oldPitch, aABB3.inflate(0.05), 7.0);
                }

                if (!bl1) {
                    found("RotationPlace", "A block was clicked while the server sees you look somewhere else", "Aim at the block with aim.at first and place when grim.canPlace is true");
                }

                Direction direction = blockHitResult.getDirection();
                double h =
                        direction.getStepX() != 0
                                ? (direction.getStepX() > 0
                                        ? eye.x - aABB3.maxX
                                        : aABB3.minX - eye.x)
                                : (direction.getStepY() != 0
                                        ? (direction.getStepY() > 0
                                                ? eye.y - aABB3.maxY
                                                : aABB3.minY - eye.y)
                                        : (direction.getStepZ() > 0
                                                ? eye.z - aABB3.maxZ
                                                : aABB3.minZ - eye.z));
                if (h < -0.65) {
                    found("PositionPlace", "A side of a block was clicked that you cannot see", "Use world.place, which picks a side you can see");
                }
            }

            walk(localPlayer);
        }

        HITS.clear();
        PLACES.clear();
        moved = false;
        if (pushed > 0) {
            pushed--;
        }
    }

    private static void walk(LocalPlayer localPlayer) {
        double d = localPlayer.getX() - x;
        double e = localPlayer.getY() - y;
        double f = localPlayer.getZ() - z;
        boolean bl = ground;
        boolean bl1 = seen;
        float g = lastSpeed;
        lastSpeed = localPlayer.getSpeed();
        x = localPlayer.getX();
        y = localPlayer.getY();
        z = localPlayer.getZ();
        seen = true;
        ground = localPlayer.onGround();
        BlockState blockState =
                localPlayer.level().getBlockState(BlockPos.containing(x, y - 0.5001, z));
        float h = blockState.getBlock().getFriction();
        boolean bl2 =
                pushed > 0
                        || localPlayer.getAbilities().flying
                        || localPlayer.isFallFlying()
                        || localPlayer.isInWater()
                        || localPlayer.isInLava()
                        || localPlayer.onClimbable()
                        || localPlayer.isPassenger()
                        || localPlayer.isSpectator()
                        || localPlayer.hasEffect(MobEffects.LEVITATION)
                        || localPlayer.hasEffect(MobEffects.SLOW_FALLING)
                        || localPlayer.isAutoSpinAttack()
                        || !localPlayer.level().getBlockState(localPlayer.blockPosition()).isAir()
                                && !localPlayer
                                        .level()
                                        .getBlockState(localPlayer.blockPosition())
                                        .getFluidState()
                                        .isEmpty()
                        || blockState.getBlock().getSpeedFactor() != 1.0F
                        || blockState.getBlock().getJumpFactor() != 1.0F
                        || stuck(localPlayer);
        double i = dx;
        double j = dy;
        double k = dz;
        float l = carry;
        dx = d;
        dy = e;
        dz = f;
        carry = bl ? h * 0.91F : 0.91F;
        moveTicks = !bl2 && bl1 ? moveTicks + 1 : 0;
        if (moveTicks >= 3) {
            double m = Math.hypot(d - i * l, f - k * l);
            double n = Math.hypot(d, f);
            boolean bl3 = bl && e > 0.2;
            double o =
                    (bl
                                    ? Math.max(
                                                    Math.max(localPlayer.getSpeed(), g),
                                                    localPlayer.isSprinting()
                                                            ? 0.0F
                                                            : localPlayer.getSpeed() * 1.3F)
                                            * 0.21600002
                                            / (h * h * h)
                                    : 0.026)
                            + (bl3 ? 0.21 : 0.0)
                            + 0.004;
            if (m > o && n > Math.hypot(i, k) * l && !localPlayer.horizontalCollision) {
                String string11 = "Simulation";
                String string12 = r(m);
                String string13 = bl ? "on the ground" : "in the air";
                String string2 = String.valueOf(r(o));
                String string1 = String.valueOf(string13);
                String string = String.valueOf(string12);
                found(
                        string11,
                        "You sped up by " + string + " blocks in one tick " + string1 + ". Normal movement allows " + string2,
                        "Do not set your own speed. Change the input in the \"move\" event so the game does the movement");
            } else if (m > 0.012
                    && !localPlayer.horizontalCollision
                    && HITS.isEmpty()
                    && attacksQuiet()
                    && !localPlayer.isUsingItem()
                    && !bl3) {
                double p =
                        Mth.wrapDegrees(Math.toDegrees(Math.atan2(-(d - i * l), f - k * l)) - yaw);
                double q = Math.abs(p - Math.round(p / 45.0) * 45L);
                if (q > 6.0 && !bl) {
                    found("Simulation", "You moved in a direction that does not fit the rotation the server sees", "Keep aim.fixMovement(true), which is the default");
                }
            }

            if (!bl && !ground && !localPlayer.verticalCollision && !wasGround2) {
                double s = (j - localPlayer.getGravity()) * 0.98;
                if (Math.abs(e - s) > 0.006 && Math.abs(s) > 0.003) {
                    String string8 = "Simulation";
                    String string10 = r(e);
                    String string4 = String.valueOf(r(s));
                    String string3 = String.valueOf(string10);
                    found(string8, "In the air you moved " + string3 + " up or down in one tick where " + string4 + " is normal", "Do not change your up and down speed on servers with Grim");
                }
            } else if (bl && !ground && e > 0.05) {
                double r =
                        0.42
                                + (localPlayer.hasEffect(MobEffects.JUMP_BOOST)
                                        ? 0.1
                                                * (localPlayer
                                                                .getEffect(MobEffects.JUMP_BOOST)
                                                                .getAmplifier()
                                                        + 1)
                                        : 0.0);
                if (e > r + 0.19) {
                    String string7 = "Simulation";
                    String string9 = r(e);
                    String string6 = String.valueOf(r(r));
                    String string5 = String.valueOf(string9);
                    found(string7, "You went " + string5 + " blocks up in one tick. A jump is " + string6, "Jump with input.jump in the \"move\" event");
                }
            }

            wasGround2 = bl;
        }
    }

    private static boolean attacksQuiet() {
        return Minecraft.getInstance().player.getAttackStrengthScale(0.0F) > 0.12F;
    }

    private static boolean stuck(LocalPlayer localPlayer) {
        AABB aABB = localPlayer.getBoundingBox();

        for (BlockPos blockPos :
                BlockPos.betweenClosed(
                        BlockPos.containing(aABB.minX, aABB.minY, aABB.minZ),
                        BlockPos.containing(aABB.maxX, aABB.maxY, aABB.maxZ))) {
            String string =
                    Types.id(
                            BuiltInRegistries.BLOCK.getKey(
                                    localPlayer.level().getBlockState(blockPos).getBlock()));
            if (string != null && string.matches("cobweb|powder_snow|sweet_berry_bush|bubble_column|honey_block|slime_block|scaffolding|ladder|.*vine.*")) {
                return true;
            }
        }

        return false;
    }

    private static final class Found {
        int count;
        String what;
        String fix;
    }
}
