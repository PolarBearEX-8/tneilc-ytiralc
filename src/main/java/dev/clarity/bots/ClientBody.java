package dev.clarity.bots;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import dev.clarity.compat.Nums;
import dev.clarity.compat.Swings;
import dev.clarity.modules.client.CustomRotations;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.modules.combat.KillAura;
import dev.clarity.modules.movement.MoveFix;
import dev.clarity.util.AccessorCompat;
import dev.clarity.util.InventoryHelper;
import dev.clarity.util.RotationEngine;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResult.Fail;
import net.minecraft.world.InteractionResult.Success;
import net.minecraft.world.InteractionResult.SwingSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.PiercingWeapon;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class ClientBody implements Body {
    private final Minecraft mc = Minecraft.getInstance();
    private final Map<Integer, Long> struck = new HashMap<>();
    public LivingEntity target;
    private int forward;
    private int side;
    private boolean jump;
    private boolean sneak;
    private boolean sprint;
    private boolean driving;
    private boolean heldUse;
    private boolean silent;
    private boolean struckNow;
    private boolean usedNow;
    private double limit = 90.0;
    private Body.Aim aim;
    private long turnedAt;
    private static final double EDGE = 0.1;

    @Override
    public Player me() {
        return this.mc.player;
    }

    @Override
    public LivingEntity foe() {
        return this.target;
    }

    @Override
    public Vec3 foePos() {
        return this.target.position();
    }

    @Override
    public Vec3 foeRaw() {
        InterpolationHandler interpolationHandler = this.target.getInterpolation();
        return interpolationHandler != null
                        && interpolationHandler.hasActiveInterpolation()
                        && interpolationHandler.target() != null
                ? interpolationHandler.target().position()
                : this.target.position();
    }

    public void begin() {
        this.driving = this.struckNow = this.usedNow = false;
        this.aim = null;
    }

    public void stop() {
        this.driving = false;
        this.aim = null;
        if (this.heldUse) {
            this.heldUse = false;
            this.mc.options.keyUse.setDown(false);
        }
    }

    @Override
    public void turnLimit(double d) {
        this.limit = d;
    }

    @Override
    public void look(Body.Aim aim) {
        this.aim = aim;
        this.turn();
    }

    public void frame() {
        if (this.mc.player != null && this.mc.level != null) {
            if (this.aim != null && this.target != null && this.mc.gui.screen() == null) {
                this.turn();
            } else if (this.silent) {
                this.release();
            }
        } else {
            this.silent = false;
            this.aim = null;
        }
    }

    private float share() {
        long l = System.nanoTime();
        float f = Math.min(2.0F, (float) (l - this.turnedAt) / 5.0E7F);
        this.turnedAt = l;
        return f;
    }

    private void turn() {
        Vec3 vec3 = this.mc.player.getEyePosition();
        Vec3 vec31 = this.aim.point(vec3);
        AABB aABB = this.lead(this.aim.box());
        float f = this.yaw();
        float g = this.pitch();
        double[] d = RotationEngine.angles(vec3, vec31);
        double e =
                Math.hypot(vec31.x - vec3.x, vec31.z - vec3.z) < 0.05
                        ? 0.0
                        : Mth.wrapDegrees(d[0] - f);
        double h = d[1] - g;
        double i = Math.hypot(e, h);
        double j = this.limit * this.share();
        double k = i > j ? j / i : 1.0;
        float[] l =
                CustomRotations.shapeBox(
                        this, f, g, vec3, aABB, vec31, (float) (f + e * k), (float) (g + h * k));
        if (Float.isFinite(l[0]) && Float.isFinite(l[1])) {
            AimAssist.setCurrentTarget(this.target);
            AimAssist.setSilentRotation(l[0], Nums.clamp(l[1], -90.0F, 90.0F));
            this.silent = true;
        }
    }

    private void release() {
        float f = this.yaw();
        float g = this.pitch();
        float h = this.mc.player.getYRot();
        float i = this.mc.player.getXRot();
        double d = Mth.wrapDegrees(h - f);
        double e = i - g;
        double j = Math.hypot(d, e);
        double k = 60.0F * this.share();
        double l = j > k ? k / j : 1.0;
        AimAssist.releaseSharedTarget();
        if (j < 0.5) {
            this.silent = false;
            AimAssist.clearSilentRotation();
        } else {
            float[] m =
                    CustomRotations.shape(
                            this, f, g, h, i, (float) (f + d * l), (float) (g + e * l));
            AimAssist.setSilentRotation(m[0], m[1]);
            AimAssist.clearSilentRotation();
        }
    }

    @Override
    public float yaw() {
        return this.silent ? AimAssist.getSilentServerYaw() : this.mc.player.getYRot();
    }

    @Override
    public float pitch() {
        return this.silent ? AimAssist.getSilentServerPitch() : this.mc.player.getXRot();
    }

    @Override
    public void move(int i, int j, boolean bl, boolean bl1, boolean bl2) {
        this.forward = i;
        this.side = j;
        this.jump = bl;
        this.sneak = bl1;
        this.sprint = bl2;
        this.driving = true;
    }

    public void input(MoveFix.EventMovementInput eventMovementInput) {
        if (this.driving) {
            eventMovementInput.forward = this.forward > 0;
            eventMovementInput.back = this.forward < 0;
            eventMovementInput.left = this.side > 0;
            eventMovementInput.right = this.side < 0;
            eventMovementInput.jump = this.jump;
            eventMovementInput.sneak = this.sneak;
            eventMovementInput.sprint =
                    this.sprint
                            && (this.mc.player.isSprinting()
                                    || !this.mc.player.horizontalCollision);
            eventMovementInput.syncFloatsFromBooleans();
        }
    }

    private Vec3 drift() {
        Vec3 vec3 = this.mc.player.getDeltaMovement();
        boolean bl = this.mc.player.onGround();
        double d = Math.toRadians(this.yaw());
        double e = Math.sin(d);
        double f = Math.cos(d);
        double g = Math.max(1.0, Math.hypot(this.forward, this.side));
        double h =
                this.mc.player.getAttributeValue(Attributes.MOVEMENT_SPEED)
                        * (this.sprint && this.forward > 0 && !this.mc.player.isSprinting()
                                ? 1.3
                                : 1.0)
                        * 0.98;
        double i = this.driving && (this.forward != 0 || this.side != 0) ? (bl ? h : 0.026) : 0.0;
        double j = this.driving && this.jump && bl ? 1.0 : 0.0;
        double k =
                vec3.x
                        + (this.side * f - this.forward * e) / g * i
                        - (this.sprint && this.forward > 0 ? e * 0.2 * j : 0.0);
        double l =
                vec3.z
                        + (this.forward * f + this.side * e) / g * i
                        + (this.sprint && this.forward > 0 ? f * 0.2 * j : 0.0);
        return new Vec3(
                k, j > 0.0 ? Math.max(0.42, vec3.y) : (bl ? Math.max(0.0, vec3.y) : vec3.y), l);
    }

    private static double low(double d, double e, double f) {
        return e - d < 0.05 ? d : Math.min(d + 0.1 + Math.max(0.0, -f), (d + e) / 2.0 - 0.01);
    }

    private static double high(double d, double e, double f) {
        return e - d < 0.05 ? e : Math.max(e - 0.1 - Math.max(0.0, f), (d + e) / 2.0 + 0.01);
    }

    private AABB lead(AABB aABB) {
        if (aABB != null
                && !(Math.min(aABB.getXsize(), Math.min(aABB.getYsize(), aABB.getZsize()))
                        > 0.05)) {
            Vec3 vec3 = this.drift();
            return new AABB(
                    low(aABB.minX, aABB.maxX, vec3.x),
                    low(aABB.minY, aABB.maxY, vec3.y),
                    low(aABB.minZ, aABB.maxZ, vec3.z),
                    high(aABB.minX, aABB.maxX, vec3.x),
                    high(aABB.minY, aABB.maxY, vec3.y),
                    high(aABB.minZ, aABB.maxZ, vec3.z));
        } else {
            return aABB;
        }
    }

    private boolean steady(Vec3 vec3, Vec3 vec31, BlockPos blockPos) {
        AABB aABB = new AABB(blockPos).deflate(0.04);
        Vec3 vec32 = this.drift();

        for (int i = 0; i < 4; i++) {
            double d = i == 0 ? 0.0 : 1.0;
            double e = i == 3 ? 0.0 : d;
            Vec3 vec33 =
                    vec3.add(i == 2 ? 0.0 : vec32.x * d, vec32.y * e, i == 2 ? 0.0 : vec32.z * d);
            if (aABB.clip(vec33, vec33.add(vec31.scale(4.5))).isEmpty()) {
                return false;
            }
        }

        return true;
    }

    @Override
    public List<Body.Gem> gems() {
        long l = this.mc.level.getGameTime();
        this.struck.values().removeIf(long1 -> l - long1 > this.lag() + 6);
        ArrayList<Body.Gem> arrayList = new ArrayList<>();

        for (Entity entity :
                this.mc.level.getEntities(
                        (Entity) null,
                        this.mc.player.getBoundingBox().inflate(9.0),
                        entity1 -> entity1 instanceof EndCrystal && entity1.isAlive())) {
            if (!this.struck.containsKey(entity.getId())) {
                arrayList.add(new Body.Gem(entity.getId(), entity.position()));
            }
        }

        return arrayList;
    }

    @Override
    public HitResult aimed(double d) {
        Vec3 vec3 = this.mc.player.getEyePosition();
        Vec3 vec31 = AimAssist.getRotationVector(this.pitch(), this.yaw());
        Vec3 vec32 = vec3.add(vec31.scale(Math.max(d, 4.5)));
        BlockHitResult blockHitResult =
                this.mc.level.clip(
                        new ClipContext(vec3, vec32, Block.OUTLINE, Fluid.NONE, this.mc.player));
        if (blockHitResult.getType() == Type.BLOCK
                && !this.steady(vec3, vec31, blockHitResult.getBlockPos())) {
            blockHitResult =
                    BlockHitResult.miss(
                            blockHitResult.getLocation(),
                            blockHitResult.getDirection(),
                            blockHitResult.getBlockPos());
        }

        double e =
                blockHitResult.getType() == Type.MISS
                        ? 1.0E9
                        : blockHitResult.getLocation().distanceTo(vec3);
        Object object = blockHitResult;
        Vec3 vec33 = vec3.add(vec31.scale(d));

        for (Entity entity :
                this.mc.level.getEntities(
                        this.mc.player,
                        new AABB(vec3, vec32).inflate(2.0),
                        entity1 ->
                                entity1.isPickable()
                                        && !entity1.isSpectator()
                                        && !this.struck.containsKey(entity1.getId()))) {
            AABB aABB = entity.getBoundingBox();
            Optional<Vec3> optional = aABB.contains(vec3) ? Optional.of(vec3) : aABB.clip(vec3, vec33);
            if (!optional.isEmpty()) {
                double f = ((Vec3) optional.get()).distanceTo(vec3);
                if (f < e) {
                    e = f;
                    object = new EntityHitResult(entity, (Vec3) optional.get());
                }
            }
        }

        return (HitResult) object;
    }

    @Override
    public void attack() {
        this.strike(3.0);
    }

    @Override
    public void strike(double d) {
        if (!this.usedNow
                && !this.mc.player.isUsingItem()
                && this.aimed(d) instanceof EntityHitResult entityHitResult
                && !gliding(entityHitResult.getEntity())) {
            this.struckNow = true;
            KillAura.attack(this.mc, entityHitResult.getEntity());
            if (entityHitResult.getEntity() instanceof EndCrystal endCrystal) {
                this.struck.put(endCrystal.getId(), this.mc.level.getGameTime());
            }
        }
    }

    private static boolean gliding(Entity entity) {
        return entity.position().distanceToSqr(entity.xo, entity.yo, entity.zo) > 9.0;
    }

    @Override
    public void jab() {
        ItemStack itemStack = this.mc.player.getMainHandItem();
        PiercingWeapon piercingWeapon =
                (PiercingWeapon) itemStack.get(DataComponents.PIERCING_WEAPON);
        if (piercingWeapon != null
                && !this.usedNow
                && !this.struckNow
                && !this.mc.player.isUsingItem()
                && !this.mc.player.cannotAttackWithItem(itemStack, 0)) {
            this.struckNow = true;
            this.mc.gameMode.piercingAttack(itemStack.getAttackAnimation(), piercingWeapon);
        }
    }

    @Override
    public void use() {
        if (!this.struckNow && !this.mc.player.isUsingItem()) {
            this.usedNow = true;
            HitResult hitResult = this.aimed(3.0);

            for (InteractionHand interactionHand : InteractionHand.values()) {
                if (hitResult instanceof BlockHitResult blockHitResult
                        && blockHitResult.getType() == Type.BLOCK) {
                    InteractionResult interactionResult =
                            this.mc.gameMode.useItemOn(
                                    this.mc.player, interactionHand, blockHitResult);
                    if (interactionResult instanceof Success success) {
                        if (success.swingSource() == SwingSource.PREDICTED) {
                            Swings.use(this.mc.player, interactionHand);
                        }

                        return;
                    }

                    if (interactionResult instanceof Fail) {
                        return;
                    }
                }

                if (!this.mc.player.getItemInHand(interactionHand).isEmpty()
                        && this.mc.gameMode.useItem(this.mc.player, interactionHand)
                                instanceof Success success1) {
                    if (success1.swingSource() == SwingSource.PREDICTED) {
                        Swings.use(this.mc.player, interactionHand);
                    }

                    return;
                }
            }
        }
    }

    @Override
    public void toss() {
        if (!this.struckNow && !this.mc.player.isUsingItem()) {
            this.usedNow = true;
            if (this.mc.gameMode.useItem(this.mc.player, InteractionHand.MAIN_HAND)
                    instanceof Success) {
                Swings.use(this.mc.player, InteractionHand.MAIN_HAND);
            }
        }
    }

    @Override
    public void holdUse(boolean bl) {
        if (bl != this.heldUse) {
            this.heldUse = bl;
            if (bl) {
                this.toss();
            }

            this.mc.options.keyUse.setDown(bl);
        }
    }

    @Override
    public void slot(int i) {
        if (!this.struckNow) {
            InventoryHelper.setSelected(this.mc.player.getInventory(), i);
        }
    }

    @Override
    public void swapHands() {
        AccessorCompat.ensureHasSentCarriedItem(this.mc.gameMode);
        this.mc.player.connection.send(
                new ServerboundPlayerActionPacket(
                        Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.DOWN));
    }

    @Override
    public boolean still() {
        Input input = this.mc.player.input.keyPresses;
        return !this.mc.player.isSprinting()
                && !input.forward()
                && !input.backward()
                && !input.left()
                && !input.right()
                && !input.jump()
                && !input.shift()
                && !input.sprint();
    }

    @Override
    public void swapInventory(int i, int j) {
        InventoryMenu inventoryMenu = this.mc.player.inventoryMenu;
        if (this.mc.player.containerMenu == inventoryMenu) {
            int k = i < 9 ? i + 36 : i;
            this.mc.gameMode.handleContainerInput(
                    inventoryMenu.containerId, k, j, ContainerInput.SWAP, this.mc.player);
        }
    }

    private int ping() {
        double d = Echo.ping(this.mc.getConnection());
        if (d > 0.0) {
            return (int) Math.min(d, 600.0);
        }

        PlayerInfo playerInfo =
                this.mc.getConnection() == null
                        ? null
                        : this.mc.getConnection().getPlayerInfo(this.mc.player.getUUID());
        return playerInfo != null && playerInfo.getLatency() > 0
                ? Math.min(playerInfo.getLatency(), 600)
                : 50;
    }

    @Override
    public int trip() {
        return Math.round(this.ping() / 50.0F);
    }

    @Override
    public int lag() {
        PlayerInfo playerInfo =
                this.target != null && this.mc.getConnection() != null
                        ? this.mc.getConnection().getPlayerInfo(this.target.getUUID())
                        : null;
        return 1
                + Math.round(
                        Math.min(
                                        this.ping()
                                                + (playerInfo == null
                                                        ? 0
                                                        : playerInfo.getLatency()),
                                        600)
                                / 2.0F
                                / 50.0F);
    }
}
