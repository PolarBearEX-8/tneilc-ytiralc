package dev.clarity.modules.movement;

import java.nio.charset.StandardCharsets;
import java.util.List;
import dev.clarity.LocalPlayerRotationState;
import dev.clarity.PerMovementEvents;
import dev.clarity.compat.Nums;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.bots.BotModule;
import dev.clarity.modules.combat.AimAssist;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Team;
import net.minecraft.world.scores.Team.CollisionRule;

public class Speed extends ModuleBase {
    private static final double GRIM_PUSH = 0.08;
    private static final double GRIM_RANGE = 0.2;
    private static final double SAFETY = 0.99;
    private static final double INPUT_MARGIN = 0.35;
    private static final int SETTLE_TICKS = 3;
    private static final double WALL_GAP = 1.0E-4;
    private static final int WEB_LOOKAHEAD = 5;
    private static final double STILL = 0.003;
    private static final double ATTACK_SLOWDOWN = 0.6;
    private static final double EDGE = 0.01;
    private static final int HOLD = 1;
    private static final int LEAP = 2;
    private static Speed instance;
    private LocalPlayer tracked;
    private int trackedTick;
    private int trackedPushers;
    private int settle;
    private double trackedX;
    private double trackedZ;
    private float trackedFriction;
    private double addedX;
    private double addedZ;
    private int grimPushers;
    private int olderGrimPushers;
    private int grimTick;
    private int glideStage;
    private boolean wasSneaking;
    private int glideTick;
    private Vec3 glideVelocity = Vec3.ZERO;
    private final CeilingBuilder ceiling = new CeilingBuilder(false);
    private boolean building;

    public Speed() {
        super("Speed", "Movement");
        instance = this;
        PerMovementEvents.register(this::onMovementInput);
    }

    @Override
    public void onEnable() {}

    @Override
    public void onDisable() {
        this.stopBuilding();
    }

    static boolean building() {
        return Scaffold.building() || instance != null && instance.building;
    }

    public static boolean handsSwapped() {
        return instance != null && instance.ceiling.handsSwapped();
    }

    private void stopBuilding() {
        if (this.building) {
            this.building = false;
            this.ceiling.stop(Minecraft.getInstance().player);
        }
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null) {
            String string = (String) this.getSetting("Mode", "Normal");
            if ("Grim Ceiling".equals(string) && !Scaffold.active()) {
                this.tickCeiling(minecraft, minecraft.player);
            } else {
                this.stopBuilding();
            }

            this.ceiling.swapBack(minecraft, minecraft.player, 1);
            if (!this.building) {
                this.ceiling.clearGhosts(minecraft, minecraft.player);
            }

            if ("Normal".equals(string) && !Scaffold.boosting() && !Scaffold.flooring()) {
                this.tickNormal(minecraft);
            }
        }
    }

    private void onMovementInput(MoveFix.EventMovementInput eventMovementInput) {
        Minecraft minecraft = Minecraft.getInstance();
        this.ceiling.swapBack(minecraft, minecraft.player, 2);
        String string =
                Scaffold.boosting()
                        ? "Grim Friction"
                        : (this.isEnabled() && !Scaffold.flooring()
                                ? (String) this.getSetting("Mode", "Normal")
                                : "Normal");
        if (minecraft.player != null && minecraft.level != null && !"Normal".equals(string)) {
            if (skipsFriction(string) && !BotModule.fighting()) {
                this.hop(minecraft.player, eventMovementInput);
            }

            if (!this.skipGroundFriction(minecraft, minecraft.player, eventMovementInput, string)) {
                this.pushFromEntities(minecraft, minecraft.player, eventMovementInput);
            }
        } else {
            this.tracked = null;
        }
    }

    private static boolean skipsFriction(String string) {
        return "Grim Friction".equals(string) || "Grim Ceiling".equals(string);
    }

    private void tickCeiling(Minecraft minecraft, LocalPlayer localPlayer) {
        boolean bl = minecraft.options.keyUp.isDown();
        boolean bl1 = minecraft.options.keyDown.isDown();
        boolean bl2 = minecraft.options.keyLeft.isDown();
        boolean bl3 = minecraft.options.keyRight.isDown();
        boolean bl4 =
                BotModule.fighting()
                        || AimAssist.getCurrentTarget() != null
                        || AimAssist.hasSilentRotation() && !Sprint.turning();
        if (!bl4
                && minecraft.gui.screen() == null
                && !minecraft.options.keyShift.isDown()
                && !minecraft.options.keyUse.isDown()
                && !minecraft.options.keyAttack.isDown()
                && !localPlayer.isUsingItem()
                && canHop(localPlayer)
                && (bl != bl1 || bl2 != bl3)
                && CeilingBuilder.hasBlocks(localPlayer)) {
            this.building = true;
            boolean bl5 = leaping(localPlayer);
            float f = wantedYaw(localPlayer.getYRot(), bl, bl1, bl2, bl3);
            Sprint.takeTurn();
            if (!this.ceiling.build(
                    minecraft, localPlayer, f, bl5, (Boolean) this.getSetting("Ghost Blocks", true))) {
                AimAssist.setSilentRotation(f, localPlayer.getXRot());
            }
        } else {
            this.stopBuilding();
        }
    }

    static boolean leaping(LocalPlayer localPlayer) {
        return instance != null
                && instance.glideStage == 1
                && localPlayer.tickCount == instance.glideTick;
    }

    static boolean gliding(LocalPlayer localPlayer) {
        return instance != null
                && instance.glideStage == 1
                && localPlayer.tickCount == instance.glideTick + 1;
    }

    private boolean skipGroundFriction(
            Minecraft minecraft,
            LocalPlayer localPlayer,
            MoveFix.EventMovementInput eventMovementInput,
            String string) {
        int i = localPlayer.tickCount == this.glideTick + 1 ? this.glideStage : 0;
        this.glideStage = 0;
        this.glideTick = localPlayer.tickCount;
        if (i == 1) {
            if (localPlayer.getDeltaMovement().y != this.glideVelocity.y) {
                eventMovementInput.jump = false;
                return false;
            } else if (Scaffold.holding()) {
                this.glideStage = 1;
                localPlayer.setOnGround(false);
                eventMovementInput.jump = false;
                return true;
            } else {
                this.limitPushes(minecraft, localPlayer);
                if (Scaffold.sliding()) {
                    eventMovementInput.jump = false;
                    return false;
                } else {
                    localPlayer.setOnGround(true);
                    eventMovementInput.jump = true;
                    this.glideStage = 2;
                    return false;
                }
            }
        } else {
            boolean bl = this.wasSneaking;
            this.wasSneaking =
                    eventMovementInput.sneak
                            || localPlayer.isCrouching()
                            || localPlayer.isUsingItem();
            if (bl || this.wasSneaking) {
                return false;
            }

            if (skipsFriction(string)
                    && !BotModule.fighting()
                    && localPlayer.onGround()
                    && Scaffold.mayJump()) {
                Vec3 vec3 = localPlayer.getDeltaMovement();
                if (moving(eventMovementInput)
                        && !eventMovementInput.sneak
                        && canHop(localPlayer)
                        && !(vec3.y > 0.0)
                        && !(vec3.y < -0.1)) {
                    if (!(vec3.horizontalDistanceSqr() < 9.0E-6)
                            && canGlideFrom(minecraft, localPlayer)) {
                        this.glideStage = 1;
                        this.glideVelocity = vec3;
                        localPlayer.setOnGround(false);
                        eventMovementInput.jump = false;
                        if (building() && localPlayer.isSprinting()) {
                            eventMovementInput.forwardAmount = 1.0F;
                            eventMovementInput.sidewaysAmount = 0.0F;
                            eventMovementInput.syncBooleansFromFloats();
                        }

                        if (this.trackedTick == localPlayer.tickCount - 1) {
                            this.trackedTick = localPlayer.tickCount;
                        }

                        return true;
                    } else {
                        return false;
                    }
                } else {
                    return false;
                }
            } else {
                return false;
            }
        }
    }

    private void limitPushes(Minecraft minecraft, LocalPlayer localPlayer) {
        int i =
                Math.max(
                        this.trackedPushers,
                        countPushers(minecraft, localPlayer, localPlayer.getBoundingBox(), 0.19));
        if (i != 0) {
            Vec3 vec3 = localPlayer.getDeltaMovement();
            if (!(vec3.distanceToSqr(this.glideVelocity.multiply(0.6, 1.0, 0.6)) < 1.0E-6)) {
                double d = 0.08 * i * 0.99;
                localPlayer.setDeltaMovement(
                        this.glideVelocity.x + Nums.clamp(vec3.x - this.glideVelocity.x, -d, d),
                        vec3.y,
                        this.glideVelocity.z + Nums.clamp(vec3.z - this.glideVelocity.z, -d, d));
            }
        }
    }

    private static boolean canGlideFrom(Minecraft minecraft, LocalPlayer localPlayer) {
        AABB aABB = localPlayer.getBoundingBox();
        if (!minecraft.level.noBlockCollision(
                        localPlayer, aABB.deflate(0.01, 0.0, 0.01).move(0.0, -0.01, 0.0))
                && !slowsMovement(minecraft, aABB)) {
            for (BlockPos blockPos :
                    BlockPos.betweenClosed(
                            new AABB(
                                    aABB.minX,
                                    aABB.minY - 0.6,
                                    aABB.minZ,
                                    aABB.maxX,
                                    aABB.minY + 0.1,
                                    aABB.maxZ))) {
                BlockState blockState = minecraft.level.getBlockState(blockPos);
                if (!blockState.isAir()
                        && (blockState.getBlock().getFriction() >= 0.9F
                                || blockState.getBlock().getSpeedFactor() != 1.0F
                                || blockState.getBlock().getJumpFactor() != 1.0F
                                || blockState.is(Blocks.SLIME_BLOCK))) {
                    return false;
                }
            }

            return true;
        } else {
            return false;
        }
    }

    private void hop(LocalPlayer localPlayer, MoveFix.EventMovementInput eventMovementInput) {
        if (moving(eventMovementInput) && !eventMovementInput.sneak && canHop(localPlayer)) {
            if (eventMovementInput.forward) {
                eventMovementInput.sprint = true;
            }

            if (localPlayer.onGround()) {
                eventMovementInput.jump = Scaffold.mayJump();
            }
        }
    }

    static boolean canHop(LocalPlayer localPlayer) {
        return !localPlayer.isPassenger()
                && !localPlayer.isSpectator()
                && !localPlayer.getAbilities().flying
                && !localPlayer.isFallFlying()
                && !localPlayer.isInWater()
                && !localPlayer.isInLava()
                && !localPlayer.onClimbable();
    }

    static boolean moving(MoveFix.EventMovementInput eventMovementInput) {
        return eventMovementInput.forward != eventMovementInput.back
                || eventMovementInput.left != eventMovementInput.right;
    }

    static float wantedYaw(float f, boolean bl, boolean bl1, boolean bl2, boolean bl3) {
        return (float) Math.toDegrees(movementAngle(f, bl && !bl1, bl1 && !bl, bl2, bl3));
    }

    private void pushFromEntities(
            Minecraft minecraft,
            LocalPlayer localPlayer,
            MoveFix.EventMovementInput eventMovementInput) {
        boolean bl = this.tracked == localPlayer && localPlayer.tickCount == this.trackedTick + 1;
        double d = (localPlayer.getX() - this.trackedX) * this.trackedFriction;
        double e = (localPlayer.getZ() - this.trackedZ) * this.trackedFriction;
        if (d * d + e * e < 9.0E-6) {
            d = 0.0;
            e = 0.0;
        }

        int i =
                countPushers(
                        minecraft,
                        localPlayer,
                        localPlayer.getBoundingBox(),
                        Math.min(((Float) this.getSetting("Shrink Box", 0.2F)).floatValue(), 0.2)
                                - 0.01);
        int j = bl ? Math.max(i, this.trackedPushers) : i;
        BlockState blockState =
                minecraft.level.getBlockState(localPlayer.getBlockPosBelowThatAffectsMyMovement());
        this.tracked = localPlayer;
        this.trackedTick = localPlayer.tickCount;
        this.trackedX = localPlayer.getX();
        this.trackedZ = localPlayer.getZ();
        this.trackedFriction =
                localPlayer.onGround() && this.glideStage != 2
                        ? blockState.getBlock().getFriction() * 0.91F
                        : 0.91F;
        this.trackedPushers = i;
        this.addedX = bl ? localPlayer.getDeltaMovement().x - d : 0.0;
        this.addedZ = bl ? localPlayer.getDeltaMovement().z - e : 0.0;
        if (localPlayer.horizontalCollision
                || localPlayer.isInWater()
                || localPlayer.isInLava()
                || eventMovementInput.sneak
                || slowsMovement(minecraft, localPlayer.getBoundingBox())) {
            this.settle = 3;
        } else if (this.settle > 0) {
            this.settle--;
        }

        if (bl
                && j != 0
                && this.settle <= 0
                && !Scaffold.boosting()
                && canBoost(minecraft, localPlayer, blockState)) {
            if (moving(eventMovementInput)) {
                double f =
                        Math.min(((Float) this.getSetting("Boost Speed", 0.08F)).floatValue(), 0.08)
                                * j
                                * 0.99;
                Vec3 vec3 = localPlayer.getDeltaMovement();
                double g = vec3.x - d;
                double h = vec3.z - e;
                if (!(Math.abs(g) > f) && !(Math.abs(h) > f)) {
                    boolean bl1 =
                            LocalPlayerRotationState.silentActive
                                    && "Camera".equals(this.getSetting("Collision Direction", "Silent Look"));
                    double k =
                            bl1
                                    ? movementAngle(
                                            LocalPlayerRotationState.realYaw,
                                            eventMovementInput.originalForward
                                                    && !eventMovementInput.originalBack,
                                            eventMovementInput.originalBack
                                                    && !eventMovementInput.originalForward,
                                            eventMovementInput.originalLeft,
                                            eventMovementInput.originalRight)
                                    : movementAngle(
                                            localPlayer.getYRot(),
                                            eventMovementInput.forward && !eventMovementInput.back,
                                            eventMovementInput.back && !eventMovementInput.forward,
                                            eventMovementInput.left,
                                            eventMovementInput.right);
                    double l = -Math.sin(k);
                    double m = Math.cos(k);
                    double n = Math.min(room(f, g, l), room(f, h, m));
                    if (!(n <= 0.0)) {
                        Vec3 vec31 = new Vec3(vec3.x + l * n, vec3.y, vec3.z + m * n);
                        if (pathIsClear(minecraft, localPlayer, vec31, l, m)) {
                            localPlayer.setDeltaMovement(vec31);
                            this.addedX = vec31.x - d;
                            this.addedZ = vec31.z - e;
                        }
                    }
                }
            }
        }
    }

    public static boolean beforeTravel(LocalPlayer localPlayer, Vec3 vec3) {
        Speed speed = instance;
        if (speed != null && (speed.isEnabled() || Scaffold.boosting())) {
            if (speed.glideTick == localPlayer.tickCount) {
                if (speed.glideStage == 1) {
                    return true;
                }

                if (speed.glideStage == 2) {
                    if (localPlayer.getDeltaMovement().y <= 0.0) {
                        localPlayer.jumpFromGround();
                    }

                    localPlayer.setOnGround(false);
                }
            }

            if (speed.tracked == localPlayer) {
                speed.stopBeforeWall(Minecraft.getInstance(), localPlayer, vec3);
            }

            return false;
        } else {
            return false;
        }
    }

    private void stopBeforeWall(Minecraft minecraft, LocalPlayer localPlayer, Vec3 vec3) {
        Vec3 vec31 = localPlayer.getDeltaMovement();
        boolean bl = canHop(localPlayer) && minecraft.level != null;
        Vec3 vec32 = bl ? vec31.add(acceleration(localPlayer, vec3)) : vec31;
        AABB aABB = localPlayer.getBoundingBox();
        Vec3 vec33 =
                Entity.collideBoundingBox(localPlayer, vec32, aABB, localPlayer.level(), List.of());
        int i = countPushers(minecraft, localPlayer, aABB.minmax(aABB.move(vec33)), 0.2);
        boolean bl1 = localPlayer.tickCount == this.grimTick + 1;
        int j = bl1 ? Math.max(i, Math.max(this.grimPushers, this.olderGrimPushers)) : i;
        this.olderGrimPushers = bl1 ? this.grimPushers : 0;
        this.grimPushers = i;
        this.grimTick = localPlayer.tickCount;
        if (bl
                && j != 0
                && this.trackedTick == localPlayer.tickCount
                && !slowsMovement(minecraft, aABB)) {
            boolean bl2 = Math.abs(vec33.x - vec32.x) > 1.0E-7;
            boolean bl3 = Math.abs(vec33.z - vec32.z) > 1.0E-7;
            if ((bl2 || bl3) && !stepsUp(localPlayer, vec32, vec33, aABB)) {
                double d = 0.08 * j;
                double e = bl2 ? shorten(vec31.x, vec32.x, vec33.x, this.addedX, d) : vec31.x;
                double f = bl3 ? shorten(vec31.z, vec32.z, vec33.z, this.addedZ, d) : vec31.z;
                localPlayer.setDeltaMovement(e, vec31.y, f);
            }
        }
    }

    private static double shorten(double d, double e, double f, double g, double h) {
        double i = h - Math.abs(f - (e - g));
        if (i <= 0.0) {
            return d;
        }

        double j = f - Math.signum(e) * Math.min(1.0E-4, i * 0.5);
        return d + j - e;
    }

    private static boolean stepsUp(LocalPlayer localPlayer, Vec3 vec3, Vec3 vec31, AABB aABB) {
        if (localPlayer.onGround() || vec3.y < 0.0 && vec31.y != vec3.y) {
            AABB aABB1 = aABB.move(0.0, localPlayer.maxUpStep(), 0.0);
            Vec3 vec32 =
                    Entity.collideBoundingBox(
                            localPlayer,
                            new Vec3(vec3.x, 0.0, vec3.z),
                            aABB1,
                            localPlayer.level(),
                            List.of());
            return vec32.horizontalDistanceSqr() > vec31.horizontalDistanceSqr() + 1.0E-7;
        } else {
            return false;
        }
    }

    private static Vec3 acceleration(LocalPlayer localPlayer, Vec3 vec3) {
        double d = vec3.lengthSqr();
        if (d < 1.0E-7) {
            return Vec3.ZERO;
        }

        float f = localPlayer.isSprinting() ? 0.025999999F : 0.02F;
        if (localPlayer.onGround()) {
            float g =
                    localPlayer
                            .level()
                            .getBlockState(localPlayer.getBlockPosBelowThatAffectsMyMovement())
                            .getBlock()
                            .getFriction();
            f = localPlayer.getSpeed() * (0.21600002F / (g * g * g));
        }

        Vec3 vec31 = (d > 1.0 ? vec3.normalize() : vec3).scale(f);
        float h =
                MoveFix.shouldApplyRotationFix()
                        ? AimAssist.getSilentServerYaw()
                        : localPlayer.getYRot();
        float i = Mth.sin(h * (float) (Math.PI / 180.0));
        float j = Mth.cos(h * (float) (Math.PI / 180.0));
        return new Vec3(vec31.x * j - vec31.z * i, 0.0, vec31.z * j + vec31.x * i);
    }

    private static double room(double d, double e, double f) {
        double g = Math.abs(f);
        return g < 1.0E-4 ? Double.MAX_VALUE : (d - Math.max(0.0, e * Math.signum(f))) / g;
    }

    private static boolean pathIsClear(
            Minecraft minecraft, LocalPlayer localPlayer, Vec3 vec3, double d, double e) {
        AABB aABB = localPlayer.getBoundingBox().deflate(0.0, 0.001, 0.0);
        AABB aABB1 =
                aABB.expandTowards(vec3.x + d * 0.35, 0.0, vec3.z + e * 0.35)
                        .inflate(0.05, 0.0, 0.05);
        if (!minecraft.level.noBlockCollision(localPlayer, aABB1)) {
            return false;
        } else {
            return minecraft.level.containsAnyLiquid(aABB1.expandTowards(0.0, -1.0, 0.0))
                    ? false
                    : !slowsMovement(
                            minecraft, aABB1.expandTowards(vec3.x * 5.0, -1.5, vec3.z * 5.0));
        }
    }

    private static boolean slowsMovement(Minecraft minecraft, AABB aABB) {
        for (BlockPos blockPos : BlockPos.betweenClosed(aABB)) {
            BlockState blockState = minecraft.level.getBlockState(blockPos);
            if (!blockState.isAir()
                    && (blockState.is(Blocks.COBWEB)
                            || blockState.is(Blocks.SWEET_BERRY_BUSH)
                            || blockState.is(Blocks.POWDER_SNOW))) {
                return true;
            }
        }

        return false;
    }

    private static boolean canBoost(
            Minecraft minecraft, LocalPlayer localPlayer, BlockState blockState) {
        if (localPlayer.getHealth() <= 0.0F
                || localPlayer.isPassenger()
                || localPlayer.isSpectator()) {
            return false;
        } else if (localPlayer.getAbilities().flying
                || localPlayer.isFallFlying()
                || localPlayer.isSwimming()) {
            return false;
        } else if (localPlayer.onClimbable()) {
            return false;
        } else {
            return localPlayer.getAttackStrengthScale(0.0F)
                                    * localPlayer.getCurrentItemAttackStrengthDelay()
                            < 1.01F
                    ? false
                    : blockState.getBlock().getSpeedFactor() == 1.0F
                            && !blockState.is(Blocks.SLIME_BLOCK)
                            && minecraft
                                            .level
                                            .getBlockState(localPlayer.blockPosition())
                                            .getBlock()
                                            .getSpeedFactor()
                                    == 1.0F;
        }
    }

    private static int countPushers(
            Minecraft minecraft, LocalPlayer localPlayer, AABB aABB, double d) {
        PlayerTeam playerTeam = localPlayer.getTeam();
        return rule(playerTeam) == CollisionRule.NEVER
                ? 0
                : minecraft
                        .level
                        .getEntities(
                                localPlayer,
                                aABB.inflate(d),
                                entity ->
                                        entity.getId() >= 0
                                                && !(entity instanceof Parrot)
                                                && !(entity instanceof Bat)
                                                && entity.isPushable()
                                                && teamsCollide(playerTeam, entity.getTeam()))
                        .size();
    }

    private static CollisionRule rule(Team team) {
        return team == null ? CollisionRule.ALWAYS : team.getCollisionRule();
    }

    private static boolean teamsCollide(Team team, Team team1) {
        CollisionRule collisionRule = rule(team);
        CollisionRule collisionRule1 = rule(team1);
        if (collisionRule1 == CollisionRule.NEVER) {
            return false;
        } else {
            return team != null && team.isAlliedTo(team1)
                    ? collisionRule != CollisionRule.PUSH_OWN_TEAM
                            && collisionRule1 != CollisionRule.PUSH_OWN_TEAM
                    : collisionRule != CollisionRule.PUSH_OTHER_TEAMS
                            && collisionRule1 != CollisionRule.PUSH_OTHER_TEAMS;
        }
    }

    private float resolveCollisionYaw(LocalPlayer localPlayer) {
        String string = (String) this.getSetting("Collision Direction", "Silent Look");
        return "Silent Look".equals(string) && AimAssist.hasSilentRotation()
                ? AimAssist.getSilentServerYaw()
                : localPlayer.getYRot();
    }

    private void tickNormal(Minecraft minecraft) {
        LocalPlayer localPlayer = minecraft.player;
        MoveFix.EventMovementInput eventMovementInput = PerMovementEvents.lastEvent;
        boolean bl =
                eventMovementInput != null
                        ? eventMovementInput.forward
                        : minecraft.options.keyUp.isDown();
        boolean bl1 =
                eventMovementInput != null
                        ? eventMovementInput.back
                        : minecraft.options.keyDown.isDown();
        boolean bl2 =
                eventMovementInput != null
                        ? eventMovementInput.left
                        : minecraft.options.keyLeft.isDown();
        boolean bl3 =
                eventMovementInput != null
                        ? eventMovementInput.right
                        : minecraft.options.keyRight.isDown();
        if (!bl && !bl1 && !bl2 && !bl3) {
            localPlayer.setDeltaMovement(0.0, localPlayer.getDeltaMovement().y, 0.0);
        } else {
            float f = (Float) this.getSetting("Speed", 4.0F);
            double d = f / 20.0;
            double e = movementAngle(this.resolveCollisionYaw(localPlayer), bl, bl1, bl2, bl3);
            double g = Math.sin(e) * -1.0 * d;
            double h = Math.cos(e) * d;
            localPlayer.setDeltaMovement(g, localPlayer.getDeltaMovement().y, h);
        }
    }

    private static double movementAngle(
            float f, boolean bl, boolean bl1, boolean bl2, boolean bl3) {
        float g = f;
        float h = 0.0F;
        if (bl) {
            if (bl2 && !bl3) {
                h = -45.0F;
            } else if (bl3 && !bl2) {
                h = 45.0F;
            }
        } else if (bl1) {
            if (bl2 && !bl3) {
                h = -135.0F;
            } else if (bl3 && !bl2) {
                h = 135.0F;
            } else {
                h = 180.0F;
            }
        } else if (bl2 && !bl3) {
            h = -90.0F;
        } else if (bl3 && !bl2) {
            h = 90.0F;
        }

        return Math.toRadians(g + h);
    }
}
