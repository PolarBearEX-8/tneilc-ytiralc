package dev.clarity.modules.combat;

import dev.clarity.event.EventPacketSend;
import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import dev.clarity.LocalPlayerRotationState;
import dev.clarity.PerFrameEvents;
import dev.clarity.PerPacketSendEvents;
import dev.clarity.WorldRenderEvent;
import dev.clarity.compat.Nums;
import dev.clarity.compat.Swings;
import dev.clarity.friends.FriendManager;
import dev.clarity.friends.Friends;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.client.CustomRotations;
import dev.clarity.modules.client.Debug;
import dev.clarity.modules.utility.Targets;
import dev.clarity.render.glow.GlowBoxes;
import dev.clarity.util.Blast;
import dev.clarity.util.InventoryHelper;
import dev.clarity.util.PlaceArbiter;
import dev.clarity.util.RotationEngine;
import dev.clarity.util.RotationGcd;
import dev.clarity.util.TargetMotion;
import dev.clarity.util.ThemeColors;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResult.Success;
import net.minecraft.world.InteractionResult.SwingSource;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class AnchorAura extends ModuleBase {
    private static final float POWER = 5.0F;
    private static final double SPOT_RANGE = 4.5;
    private static final int MAX_TARGETS = 3;
    private static final int MAX_CHECKED = 24;
    private static final int STAGE_LIMIT = 14;
    private static final double CHAIN_EDGE = 1.1;
    private static final double[][] OFFSETS =
            new double[][] {{0.0, 0.0}, {-0.3, 0.0}, {0.3, 0.0}, {0.0, -0.3}, {0.0, 0.3}};
    private static volatile AnchorAura INSTANCE;
    private AnchorAura.Stage stage = AnchorAura.Stage.IDLE;
    private AnchorAura.Spot spot = null;
    private BlockPos shieldPos = null;
    private AnchorAura.Aim shieldAim = null;
    private boolean shieldTried = false;
    private int ticks = 0;
    private int stageStart = 0;
    private int lastUse = -1000;
    private int savedSlot = -1;
    private int heldSlot = -1;
    private int explodedAt = -1000;
    private BlockPos explodedPos = null;
    private BlockPos skipPos = null;
    private int skipUntil = -1000;
    private boolean attackSent = false;
    private boolean aiming = false;
    private boolean aimSilent = true;
    private float aimYaw;
    private float aimPitch;
    private final double[] turnTime = new double[] {1.0, 2.0, 3.0};
    private int learnTurn = -1;
    private int learnFrom = 0;
    private AnchorAura.Spot next = null;
    private boolean holding = false;
    private double mx;
    private double my;
    private double mz;
    private float markA = 0.0F;
    private boolean markInit = false;
    private long markSeenAt = 0L;
    private long lastRenderNs = 0L;
    private List<LivingEntity> foes = List.of();

    public AnchorAura() {
        super("Anchor Aura", "Combat");
        INSTANCE = this;
        PerFrameEvents.register(this::onFrame);
        WorldRenderEvent.register(this::onWorldRender);
        PerPacketSendEvents.register(
                eventPacketSend -> {
                    if (this.isEnabled()) {
                        Packet packet = eventPacketSend.getPacket();
                        if (packet instanceof ServerboundAttackPacket
                                || packet instanceof ServerboundInteractPacket) {
                            this.attackSent = true;
                        }
                    }
                });
        ClientTickEvents.END_CLIENT_TICK.register(
                (ClientTickEvents.EndTick) minecraft -> this.attackSent = false);
    }

    static boolean on() {
        AnchorAura anchorAura = INSTANCE;
        return anchorAura != null && anchorAura.isEnabled();
    }

    public static boolean owns() {
        AnchorAura anchorAura = INSTANCE;
        return anchorAura != null
                && anchorAura.isEnabled()
                && anchorAura.stage != AnchorAura.Stage.IDLE;
    }

    static boolean attacked() {
        AnchorAura anchorAura = INSTANCE;
        return anchorAura != null && anchorAura.isEnabled() && anchorAura.attackSent;
    }

    static boolean acted() {
        AnchorAura anchorAura = INSTANCE;
        return anchorAura != null
                && anchorAura.isEnabled()
                && anchorAura.lastUse == anchorAura.ticks;
    }

    private void onFrame() {
        if (this.isEnabled()
                && this.aiming
                && this.aimSilent
                && (this.stage != AnchorAura.Stage.IDLE || !CrystalAura.steering())) {
            AimAssist.setSilentRotation(this.aimYaw, this.aimPitch);
        }
    }

    @Override
    public void onEnable() {
        this.stage = AnchorAura.Stage.IDLE;
        this.spot = null;
        this.savedSlot = this.heldSlot = -1;
        this.aiming = false;
    }

    @Override
    public void onDisable() {
        this.stop();
        this.restoreSlot(Minecraft.getInstance());
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null && minecraft.gameMode != null) {
            this.ticks++;
            CrystalAura.sync(minecraft);
            boolean bl =
                    !"Right Click".equals(this.getSetting("Activation", "Normal"))
                            || minecraft.options.keyUse.isDown();
            if (bl
                    && minecraft.gui.screen() == null
                    && minecraft.player.isAlive()
                    && !minecraft.player.isSpectator()
                    && !minecraft.player.isSecondaryUseActive()
                    && !minecraft.player.isUsingItem()
                    && explodesHere(minecraft)) {
                if (this.stage == AnchorAura.Stage.IDLE) {
                    this.restoreSlot(minecraft);
                    AnchorAura.Spot spotx = this.choose(minecraft);
                    if (spotx == null) {
                        if (this.next != null) {
                            this.aimAndRay(minecraft, this.next.aim);
                        } else if (!this.holding) {
                            this.release();
                        }

                        return;
                    }

                    this.learnTurn = spotx.turnTicks > 0 ? bucket(spotx.turn) : -1;
                    this.learnFrom = this.ticks;
                    this.spot = spotx;
                    this.shieldPos = null;
                    this.shieldAim = null;
                    this.shieldTried = false;
                    this.enter(
                            spotx.charge < 0
                                    ? AnchorAura.Stage.PLACE
                                    : (spotx.charge == 0
                                            ? AnchorAura.Stage.CHARGE
                                            : AnchorAura.Stage.EXPLODE));
                }

                TargetMotion.track(this.spot.target);
                if (this.spot.target.isAlive()
                        && !this.spot.target.isRemoved()
                        && this.ticks - this.stageStart <= 14) {
                    switch (this.stage) {
                        case PLACE:
                            this.place(minecraft);
                            break;
                        case CHARGE:
                            this.charge(minecraft);
                            break;
                        case SHIELD:
                            this.shield(minecraft);
                            break;
                        case EXPLODE:
                            this.explode(minecraft);
                    }
                } else {
                    this.giveUp(minecraft);
                }
            } else {
                this.stop();
                this.restoreSlot(minecraft);
            }
        } else {
            this.stage = AnchorAura.Stage.IDLE;
            this.spot = null;
            this.aiming = false;
        }
    }

    private void enter(AnchorAura.Stage stage) {
        this.stage = stage;
        this.stageStart = this.ticks;
    }

    private void release() {
        if (this.aiming && this.aimSilent && !CrystalAura.steering()) {
            AimAssist.clearSilentRotation();
        }

        this.aiming = false;
    }

    private void stop() {
        this.release();
        this.finish();
    }

    private void finish() {
        this.stage = AnchorAura.Stage.IDLE;
        this.spot = null;
        this.shieldPos = null;
        this.shieldAim = null;
    }

    private void giveUp(Minecraft minecraft) {
        if (this.spot != null) {
            this.skipPos = this.spot.pos;
            this.skipUntil = this.ticks + 12;
        }

        this.stop();
        this.restoreSlot(minecraft);
    }

    private static boolean explodesHere(Minecraft minecraft) {
        if (minecraft.level.dimension() == Level.NETHER) {
            return false;
        }

        try {
            return !(Boolean)
                    minecraft
                            .level
                            .environmentAttributes()
                            .getValue(
                                    EnvironmentAttributes.RESPAWN_ANCHOR_WORKS,
                                    minecraft.player.blockPosition());
        } catch (Throwable throwable) {
            return true;
        }
    }

    private void place(Minecraft minecraft) {
        if (isAnchor(minecraft, this.spot.pos)) {
            this.enter(AnchorAura.Stage.CHARGE);
        } else if (minecraft.level.getBlockState(this.spot.pos).canBeReplaced()
                && !occupied(minecraft, this.spot.pos, this.spot.target)) {
            int i = findSlot(minecraft, Items.RESPAWN_ANCHOR);
            if (i == -1) {
                this.giveUp(minecraft);
            } else {
                boolean bl = this.swapTo(minecraft, i);
                BlockHitResult blockHitResult = this.aimAndRay(minecraft, this.spot.aim);
                if (bl
                        && blockHitResult != null
                        && placesAt(minecraft, blockHitResult, this.spot.pos)) {
                    if (!blockHitResult.getBlockPos().equals(this.spot.pos)
                            && CrystalAura.shaky(
                                    blockHitResult.getBlockPos(),
                                    minecraft.level.getBlockState(blockHitResult.getBlockPos()))) {
                        this.giveUp(minecraft);
                    } else {
                        if (this.use(minecraft, blockHitResult)) {
                            this.enter(AnchorAura.Stage.CHARGE);
                        }
                    }
                }
            }
        } else {
            this.giveUp(minecraft);
        }
    }

    private void charge(Minecraft minecraft) {
        if (!isAnchor(minecraft, this.spot.pos)) {
            this.giveUp(minecraft);
        } else if (chargeOf(minecraft, this.spot.pos) > 0) {
            this.afterCharge(minecraft);
        } else {
            int i = findSlot(minecraft, Items.GLOWSTONE);
            if (i == -1) {
                this.giveUp(minecraft);
            } else {
                boolean bl = this.swapTo(minecraft, i);
                BlockHitResult blockHitResult = this.aimAtAnchor(minecraft);
                if (this.stage != AnchorAura.Stage.IDLE
                        && bl
                        && blockHitResult != null
                        && blockHitResult.getBlockPos().equals(this.spot.pos)) {
                    if (this.use(minecraft, blockHitResult)) {
                        this.afterCharge(minecraft);
                    }
                }
            }
        }
    }

    private void afterCharge(Minecraft minecraft) {
        if ("Safe".equals(this.getSetting("Anchor Mode", "Normal")) && !this.shieldTried) {
            this.shieldTried = true;
            if (this.pickShield(minecraft)) {
                this.enter(AnchorAura.Stage.SHIELD);
                return;
            }
        }

        this.enter(AnchorAura.Stage.EXPLODE);
    }

    private void shield(Minecraft minecraft) {
        int i = findSlot(minecraft, Items.GLOWSTONE);
        if (this.shieldPos != null
                && i != -1
                && minecraft.level.getBlockState(this.shieldPos).canBeReplaced()) {
            boolean bl = this.swapTo(minecraft, i);
            BlockHitResult blockHitResult = this.aimAndRay(minecraft, this.shieldAim);
            if (bl
                    && blockHitResult != null
                    && placesAt(minecraft, blockHitResult, this.shieldPos)) {
                if (this.use(minecraft, blockHitResult)) {
                    this.enter(AnchorAura.Stage.EXPLODE);
                }
            }
        } else {
            this.enter(AnchorAura.Stage.EXPLODE);
            this.explode(minecraft);
        }
    }

    private void explode(Minecraft minecraft) {
        if (isAnchor(minecraft, this.spot.pos) && chargeOf(minecraft, this.spot.pos) != 0) {
            int i = blastSlot(minecraft, this.savedSlot);
            if (i == -1) {
                this.giveUp(minecraft);
            } else {
                boolean bl = this.swapTo(minecraft, i);
                BlockHitResult blockHitResult = this.aimAtAnchor(minecraft);
                if (this.stage != AnchorAura.Stage.IDLE
                        && bl
                        && blockHitResult != null
                        && blockHitResult.getBlockPos().equals(this.spot.pos)) {
                    if (!minecraft.player.getMainHandItem().is(Items.GLOWSTONE)) {
                        long l = CrystalAura.fullDamageIn(this.spot.target);
                        if (l <= 0L || l > 700L || !this.fullDamage() && l > 250L) {
                            Vec3 vec3 = Vec3.atCenterOf(this.spot.pos);
                            float f =
                                    targetDamage(
                                            minecraft,
                                            this.spot.target,
                                            vec3,
                                            this.spot.pos,
                                            CrystalAura.pingTicks() + 1);
                            float g =
                                    Blast.damageAt(
                                            minecraft,
                                            minecraft.player,
                                            vec3,
                                            5.0F,
                                            this.spot.pos,
                                            null);
                            if (!(f < Math.min(this.minDamage() * 0.5F, health(this.spot.target)))
                                    && this.selfOk(minecraft, f, g, this.spot.target)
                                    && !hurtsFriend(minecraft, vec3, this.spot.pos)) {
                                float h =
                                        Blast.raw(
                                                vec3,
                                                5.0F,
                                                this.spot.target.position(),
                                                Blast.exposure(
                                                        minecraft.level,
                                                        vec3,
                                                        this.spot.target.getBoundingBox(),
                                                        this.spot.target,
                                                        this.spot.pos,
                                                        null));
                                LivingEntity livingEntity = this.spot.target;
                                BlockPos blockPos = this.spot.pos;
                                if (this.use(minecraft, blockHitResult)) {
                                    CrystalAura.noteAnchor(livingEntity, vec3, h);
                                    this.explodedAt = this.ticks;
                                    this.explodedPos = blockPos;
                                    this.finish();
                                }
                            } else {
                                this.giveUp(minecraft);
                            }
                        }
                    }
                }
            }
        } else {
            this.giveUp(minecraft);
        }
    }

    private BlockHitResult aimAtAnchor(Minecraft minecraft) {
        if (!sees(minecraft, this.spot.aim.point(), this.spot.pos)) {
            AnchorAura.Aim aim = this.anchorAim(minecraft, this.spot.pos, null);
            if (aim == null) {
                this.giveUp(minecraft);
                return null;
            }

            this.spot.aim = aim;
        }

        return this.aimAndRay(minecraft, this.spot.aim);
    }

    private static boolean sees(Minecraft minecraft, Vec3 vec3, BlockPos blockPos) {
        Vec3 vec31 = minecraft.player.getEyePosition();
        BlockHitResult blockHitResult =
                clip(minecraft, vec31, vec3.add(vec3.subtract(vec31).normalize().scale(0.05)));
        return blockHitResult != null
                && blockHitResult.getBlockPos().equals(blockPos)
                && vec31.distanceTo(blockHitResult.getLocation())
                        <= Reach.vanillaBlockReach(minecraft.player);
    }

    private boolean fullDamage() {
        return !"Fastest".equals(this.getSetting("Explode Timing", "Full Damage"));
    }

    private float minDamage() {
        return (Float) this.getSetting("Min Damage", 3.0F);
    }

    private static float health(LivingEntity livingEntity) {
        return livingEntity.getHealth() + livingEntity.getAbsorptionAmount();
    }

    private boolean selfOk(Minecraft minecraft, float f, float g, LivingEntity livingEntity) {
        return this.getSetting("Anti Suicide", true)
                        && g >= health(minecraft.player) - this.getSetting("Safety Margin", 2.0F)
                ? false
                : f >= health(livingEntity) || g <= (Float) this.getSetting("Max Self Damage", 8.0F);
    }

    private static boolean hurtsFriend(Minecraft minecraft, Vec3 vec3, BlockPos blockPos) {
        List<Player> list = Friends.explosionSensitive(minecraft, vec3, 10.0);
        if (list.isEmpty()) {
            return false;
        }

        float f = (float) FriendManager.num("Max Friend Damage", 4.0);

        for (Player player : (Iterable<Player>) list) {
            float g = Blast.damageAt(minecraft, player, vec3, 5.0F, blockPos, null);
            if (g > f || g >= health(player)) {
                return true;
            }
        }

        return false;
    }

    private static float targetDamage(
            Minecraft minecraft, LivingEntity livingEntity, Vec3 vec3, BlockPos blockPos, int i) {
        Vec3 vec31 = TargetMotion.shift(livingEntity, 0.0);
        Vec3 vec32 = TargetMotion.shift(livingEntity, i);
        float f = Blast.damageAt(minecraft, livingEntity, vec31, vec3, 5.0F, blockPos, null);
        if (vec31.distanceToSqr(vec32) < 0.0025) {
            return f;
        }

        float g = TargetMotion.airborne(livingEntity) ? 0.85F : 0.6F;
        return f * (1.0F - g)
                + Blast.damageAt(minecraft, livingEntity, vec32, vec3, 5.0F, blockPos, null) * g;
    }

    private static int bucket(float f) {
        return f < 15.0F ? 0 : (f < 60.0F ? 1 : 2);
    }

    private AnchorAura.Spot choose(Minecraft minecraft) {
        this.next = null;
        this.holding = false;
        if (!this.attackSent && !PlaceArbiter.used()) {
            boolean bl =
                    findSlot(minecraft, Items.GLOWSTONE) != -1
                            && !minecraft.player.getOffhandItem().is(Items.GLOWSTONE);
            boolean bl1 = bl && findSlot(minecraft, Items.RESPAWN_ANCHOR) != -1;
            double d = ((Float) this.getSetting("Target Range", 7.0F)).floatValue();
            ArrayList<LivingEntity> arrayList = new ArrayList<>();
            Targets.collect(
                    minecraft,
                    d,
                    livingEntity2 ->
                            !AimAssist.isSelfLike(livingEntity2)
                                    && livingEntity2.isAlive()
                                    && !livingEntity2.isSpectator()
                                    && !(livingEntity2 instanceof Player player
                                            && player.isCreative())
                                    && minecraft.player.distanceTo(livingEntity2) <= d,
                    arrayList);
            if (arrayList.isEmpty()) {
                return null;
            }

            LivingEntity livingEntity = Targets.getTarget(arrayList, minecraft.player);
            arrayList.sort(
                    Comparator.comparingDouble(
                            livingEntity3 ->
                                    livingEntity3 == livingEntity
                                            ? -1.0
                                            : minecraft.player.distanceToSqr(livingEntity3)));
            CrystalAura.noteFoes(arrayList);
            this.foes =
                    arrayList.size() > 1
                            ? arrayList.subList(0, Math.min(arrayList.size(), 3))
                            : List.of();
            float[][] f = CrystalAura.offers();
            String string = (String) this.getSetting("Priority", "Smart");
            if ("Crystal First".equals(string) && CrystalAura.busy()) {
                return null;
            }

            int i = "Safe".equals(this.getSetting("Anchor Mode", "Normal")) ? 3 : 0;
            int j = 2 * (3 + i) + CrystalAura.pingTicks() + 1;
            boolean bl2 =
                    f == null && !CrystalAura.busy() && (Boolean) this.getSetting("Silent Aim", true);
            AnchorAura.Spot spotx = null;

            for (int k = 0; k < arrayList.size() && k < 3; k++) {
                LivingEntity livingEntity1 = (LivingEntity) arrayList.get(k);
                TargetMotion.track(livingEntity1);
                double e = CrystalAura.fullDamageIn(livingEntity1) / 50.0;
                boolean bl3 = !this.fullDamage() && f == null && e >= j;
                if (!bl3 && e > 6 + i) {
                    this.holding |= bl2;
                } else {
                    AnchorAura.Spot spot1 =
                            this.search(
                                    minecraft,
                                    livingEntity1,
                                    bl,
                                    bl1,
                                    i,
                                    bl3 ? 0 : (int) Math.ceil(e));
                    if (spot1 != null) {
                        if (!bl3 && e > spot1.lead + (bl2 ? 1 : 0)) {
                            if (bl2 && (this.next == null || spot1.score > this.next.score)) {
                                this.next = spot1;
                            }
                        } else {
                            if (spotx == null || spot1.score > spotx.score + 2.0F) {
                                spotx = spot1;
                            }

                            if (spotx.lethal) {
                                break;
                            }
                        }
                    }
                }
            }

            if (spotx != null && f != null && !"Anchor First".equals(string)) {
                double l = CrystalAura.fullDamageIn(spotx.target) / 50.0;
                float m = health(spotx.target);
                double g = value(spotx.score, spotx.lead, l, spotx.damage >= m);
                double n = 0.0;

                for (float[] h : f) {
                    n = Math.max(n, value(h[0], h[1], h[3], h[2] >= h[4]));
                }

                boolean bl4 = g > n * 1.1;
                if (Debug.on("Crystal Aura")) {
                    Debug.chat(
                            "Crystal Aura",
                            String.format(
                                    "CHAIN %s anchor score=%.1f dmg=%.1f lead=%d value=%.2f crystal score=%.1f lead=%.0f value=%.2f wait=%.1f",
                                    bl4 ? "ANCHOR" : "CRYSTAL",
                                    spotx.score,
                                    spotx.damage,
                                    spotx.lead,
                                    g,
                                    f[0][0],
                                    f[0][1],
                                    n,
                                    l));
                }

                return bl4 ? spotx : null;
            } else {
                return spotx;
            }
        } else {
            return null;
        }
    }

    private static double value(double d, double e, double f, boolean bl) {
        double g = Math.max(e, f);
        double h = Math.max(0.01, d) / (g + 10.0);
        return bl ? h + 100.0 / (g + 1.0) : h;
    }

    private AnchorAura.Spot search(
            Minecraft minecraft, LivingEntity livingEntity, boolean bl, boolean bl1, int i, int j) {
        Vec3 vec3 = minecraft.player.getEyePosition();
        double d =
                Math.min(
                        ((Float) this.getSetting("Place Range", 4.5F)).floatValue(),
                        Reach.vanillaBlockReach(minecraft.player));
        int k = CrystalAura.pingTicks() + 4 + i;
        Vec3 vec31 = TargetMotion.at(livingEntity, 0.0);
        Vec3 vec32 = TargetMotion.at(livingEntity, k);
        Vec3 vec33 = TargetMotion.airborne(livingEntity) ? vec32 : vec31.add(vec32).scale(0.5);
        float f = health(livingEntity);
        float g = Math.min(this.minDamage(), f);
        float[] h = this.facing(minecraft);
        BlockHitResult blockHitResult = rayFrom(minecraft, h[0], h[1]);
        ArrayList<AnchorAura.Spot> arrayList = new ArrayList<>();
        BlockPos blockPos = BlockPos.containing(vec33);
        MutableBlockPos mutableBlockPos = new MutableBlockPos();
        byte b = 4;

        for (int l = -b; l <= b; l++) {
            for (int m = -b; m <= b; m++) {
                for (int n = -b; n <= b; n++) {
                    mutableBlockPos.set(
                            blockPos.getX() + l, blockPos.getY() + m, blockPos.getZ() + n);
                    double e = mutableBlockPos.getX() + 0.5;
                    double o = mutableBlockPos.getY() + 0.5;
                    double q = mutableBlockPos.getZ() + 0.5;
                    if (!(vec3.distanceToSqr(e, o, q) > (d + 0.9) * (d + 0.9))
                            && !(vec33.distanceToSqr(e, o, q) > 20.25)) {
                        BlockState blockState = minecraft.level.getBlockState(mutableBlockPos);
                        boolean bl2 = blockState.is(Blocks.RESPAWN_ANCHOR);
                        int s = bl2 ? (Integer) blockState.getValue(RespawnAnchorBlock.CHARGE) : -1;
                        if ((bl2 ? s != 0 || bl : bl1 && blockState.canBeReplaced())
                                && (!mutableBlockPos.equals(this.skipPos)
                                        || this.ticks >= this.skipUntil)
                                && (!mutableBlockPos.equals(this.explodedPos)
                                        || this.ticks - this.explodedAt
                                                >= CrystalAura.pingTicks() + 3)) {
                            Vec3 vec35 = new Vec3(e, o, q);
                            float t =
                                    Blast.damage(
                                            minecraft,
                                            livingEntity,
                                            Math.max(
                                                    Blast.raw(vec35, 5.0F, vec31, 1.0),
                                                    Blast.raw(vec35, 5.0F, vec32, 1.0)));
                            if (!(t < g)) {
                                AnchorAura.Spot spotx = new AnchorAura.Spot();
                                spotx.pos = mutableBlockPos.immutable();
                                spotx.target = livingEntity;
                                spotx.charge = s;
                                spotx.bound = t;
                                arrayList.add(spotx);
                            }
                        }
                    }
                }
            }
        }

        arrayList.sort((spot3, spot4) -> Float.compare(spot4.bound, spot3.bound));
        AnchorAura.Spot spot1 = null;
        int u = 0;

        for (AnchorAura.Spot spot2 : (Iterable<AnchorAura.Spot>) arrayList) {
            if (spot1 != null && Math.min(spot2.bound, f + 1.0F) <= spot1.score || u >= 24) {
                break;
            }

            if (spot2.charge >= 0 || !occupied(minecraft, spot2.pos, livingEntity)) {
                spot2.aim =
                        spot2.charge < 0
                                ? this.placeAim(minecraft, spot2.pos, d, null, h)
                                : this.anchorAim(minecraft, spot2.pos, null);
                if (spot2.aim != null) {
                    u++;
                    Vec3 vec34 = Vec3.atCenterOf(spot2.pos);
                    float v = turn(minecraft, spot2.aim, h);
                    float p = Math.max(1.0F, (Float) this.getSetting("Rotation Speed", 180.0F));
                    spot2.turn = v;
                    boolean bl3 =
                            blockHitResult != null
                                    && (spot2.charge < 0
                                            ? placesAt(minecraft, blockHitResult, spot2.pos)
                                            : blockHitResult.getBlockPos().equals(spot2.pos));
                    spot2.turnTicks =
                            bl3
                                    ? 0
                                    : Math.max(
                                            (int) Math.ceil(v / p),
                                            (int) Math.round(this.turnTime[bucket(v)]));
                    spot2.lead =
                            spot2.turnTicks
                                    + (spot2.charge < 0 ? 2 : (spot2.charge == 0 ? 1 : 0))
                                    + (spot2.charge > 0 ? 0 : i);
                    spot2.damage =
                            targetDamage(
                                    minecraft,
                                    livingEntity,
                                    vec34,
                                    spot2.pos,
                                    CrystalAura.pingTicks() + 1 + Math.max(spot2.lead, j));
                    if (!(spot2.damage < g)) {
                        float r =
                                Blast.damageAt(
                                        minecraft, minecraft.player, vec34, 5.0F, spot2.pos, null);
                        spot2.self = r;
                        if (i > 0 && r > 0.0F) {
                            spot2.self = r * 0.4F;
                        }

                        if (this.selfOk(minecraft, spot2.damage, spot2.self, livingEntity)
                                && !hurtsFriend(minecraft, vec34, spot2.pos)) {
                            spot2.lethal = spot2.damage >= f;
                            spot2.score =
                                    Math.min(spot2.damage, f + 1.0F)
                                            - spot2.self * 0.5F
                                            - v * 0.02F
                                            + (spot2.charge > 0
                                                    ? 1.5F
                                                    : (spot2.charge == 0 ? 0.75F : 0.0F));

                            for (LivingEntity livingEntity1 :
                                    (Iterable<LivingEntity>) this.foes) {
                                if (livingEntity1 != livingEntity
                                        && livingEntity1.isAlive()
                                        && !(livingEntity1.position().distanceToSqr(vec34)
                                                > 100.0)) {
                                    int w = Math.max(spot2.lead, j);
                                    if (CrystalAura.fullDamageIn(livingEntity1) <= w * 50L) {
                                        float x =
                                                targetDamage(
                                                        minecraft,
                                                        livingEntity1,
                                                        vec34,
                                                        spot2.pos,
                                                        CrystalAura.pingTicks() + 1 + w);
                                        if (x >= 1.5F) {
                                            spot2.score =
                                                    spot2.score
                                                            + Math.min(x, health(livingEntity1))
                                                                    * 0.5F;
                                        }
                                    }
                                }
                            }

                            if (spot1 == null || spot2.score > spot1.score) {
                                spot1 = spot2;
                            }
                        }
                    }
                }
            }
        }

        return spot1;
    }

    private static boolean occupied(
            Minecraft minecraft, BlockPos blockPos, LivingEntity livingEntity) {
        AABB aABB = new AABB(blockPos);
        if (CrystalAura.lingering(aABB)) {
            return true;
        }

        Iterator<Entity> iterator =
                minecraft
                        .level
                        .getEntities(
                                (Entity) null,
                                aABB,
                                entity1 ->
                                        !entity1.isRemoved()
                                                && !entity1.isSpectator()
                                                && entity1.blocksBuilding)
                        .iterator();
        if (iterator.hasNext()) {
            Entity entity = (Entity) iterator.next();
            return true;
        }

        AABB aABB1 = minecraft.player.getBoundingBox();
        Vec3 vec3 = minecraft.player.getDeltaMovement();
        if (aABB1.move(vec3).intersects(aABB)) {
            return true;
        }

        int i = CrystalAura.pingTicks() + 1;
        Vec3 vec31 =
                TargetMotion.at(livingEntity, 1.0).subtract(TargetMotion.at(livingEntity, 0.0));
        double d = Math.sqrt(vec31.x * vec31.x + vec31.z * vec31.z);
        double e = d < 0.08 ? 0.0 : Math.min(0.6, d * 0.5 * i);
        double f = Math.min(0.5, Math.abs(vec31.y));
        return TargetMotion.box(livingEntity, 0.0).intersects(aABB)
                || TargetMotion.box(livingEntity, i).inflate(e, f, e).intersects(aABB)
                || TargetMotion.box(livingEntity, i + 1).intersects(aABB);
    }

    private static boolean covers(BlockState blockState) {
        return !blockState.isAir()
                && blockState.canBeReplaced()
                && !(blockState.getBlock() instanceof LiquidBlock);
    }

    private static boolean placesAt(
            Minecraft minecraft, BlockHitResult blockHitResult, BlockPos blockPos) {
        BlockPos blockPos1 = blockHitResult.getBlockPos();
        return blockPos1.equals(blockPos)
                ? covers(minecraft.level.getBlockState(blockPos1))
                : blockPos1.relative(blockHitResult.getDirection()).equals(blockPos)
                        && !minecraft.level.getBlockState(blockPos1).canBeReplaced();
    }

    private static Vec3 facePoint(BlockPos blockPos, Direction direction, double d, double e) {
        double f = blockPos.getX() + 0.5 + direction.getStepX() * 0.5;
        double g = blockPos.getY() + 0.5 + direction.getStepY() * 0.5;
        double h = blockPos.getZ() + 0.5 + direction.getStepZ() * 0.5;

        return switch (direction.getAxis()) {
            case X -> new Vec3(f, g + d, h + e);
            case Y -> new Vec3(f + d, g, h + e);
            case Z -> new Vec3(f + d, g + e, h);
            default -> throw new MatchException(null, null);
        };
    }

    private AnchorAura.Aim placeAim(
            Minecraft minecraft, BlockPos blockPos, double d, BlockPos blockPos1, float[] f) {
        Vec3 vec3 = minecraft.player.getEyePosition();
        AnchorAura.Aim aim = null;
        float g = Float.MAX_VALUE;

        for (Direction direction : Direction.values()) {
            BlockPos blockPos2 = blockPos.relative(direction);
            if (!blockPos2.equals(blockPos1)) {
                BlockState blockState = minecraft.level.getBlockState(blockPos2);
                if (!blockState.isAir()
                        && !blockState.canBeReplaced()
                        && !blockState.hasBlockEntity()
                        && !blockState.is(Blocks.RESPAWN_ANCHOR)
                        && blockState.isCollisionShapeFullBlock(minecraft.level, blockPos2)
                        && !CrystalAura.shaky(blockPos2, blockState)) {
                    Direction direction1 = direction.getOpposite();

                    for (double[] e : OFFSETS) {
                        Vec3 vec31 = facePoint(blockPos2, direction1, e[0], e[1]);
                        if (!(vec3.distanceTo(vec31) > d)) {
                            BlockHitResult blockHitResult =
                                    clip(
                                            minecraft,
                                            vec3,
                                            vec31.add(
                                                    vec31.subtract(vec3).normalize().scale(0.05)));
                            if (blockHitResult != null
                                    && placesAt(minecraft, blockHitResult, blockPos)) {
                                AnchorAura.Aim aim1 =
                                        new AnchorAura.Aim(vec31, blockPos2, direction1);
                                float h = turn(minecraft, aim1, f);
                                if (h < g) {
                                    g = h;
                                    aim = aim1;
                                }
                                break;
                            }
                        }
                    }
                }
            }
        }

        return aim;
    }

    private AnchorAura.Aim anchorAim(Minecraft minecraft, BlockPos blockPos, BlockPos blockPos1) {
        Vec3 vec3 = minecraft.player.getEyePosition();
        double d = Reach.vanillaBlockReach(minecraft.player);
        float[] f = this.facing(minecraft);
        AABB aABB = blockPos1 == null ? null : new AABB(blockPos1);
        AnchorAura.Aim aim = null;
        float g = Float.MAX_VALUE;

        for (Direction direction : Direction.values()) {
            for (double[] e : OFFSETS) {
                Vec3 vec31 = facePoint(blockPos, direction, e[0], e[1]);
                if (!(vec3.distanceTo(vec31) > d)
                        && (aABB == null || !aABB.clip(vec3, vec31).isPresent())) {
                    BlockHitResult blockHitResult =
                            clip(
                                    minecraft,
                                    vec3,
                                    vec31.add(vec31.subtract(vec3).normalize().scale(0.05)));
                    if (blockHitResult != null
                            && blockHitResult.getBlockPos().equals(blockPos)
                            && blockHitResult.getDirection() == direction) {
                        AnchorAura.Aim aim1 = new AnchorAura.Aim(vec31, blockPos, direction);
                        float h = turn(minecraft, aim1, f);
                        if (h < g) {
                            g = h;
                            aim = aim1;
                        }
                        break;
                    }
                }
            }
        }

        return aim;
    }

    private boolean pickShield(Minecraft minecraft) {
        this.shieldPos = null;
        Vec3 vec3 = Vec3.atCenterOf(this.spot.pos);
        AABB aABB = minecraft.player.getBoundingBox();
        float f = Blast.damageAt(minecraft, minecraft.player, vec3, 5.0F, this.spot.pos, null);
        if (f < 2.0F) {
            return false;
        }

        float[] g = this.facing(minecraft);
        double d = Reach.vanillaBlockReach(minecraft.player);
        float h = f - 2.0F;
        float i = Float.MAX_VALUE;

        for (BlockPos blockPos :
                BlockPos.betweenClosed(
                        this.spot.pos.offset(-1, -1, -1), this.spot.pos.offset(1, 1, 1))) {
            if (!blockPos.equals(this.spot.pos)
                    && minecraft.level.getBlockState(blockPos).canBeReplaced()) {
                AABB aABB1 = new AABB(blockPos);
                if (!aABB.intersects(aABB1)
                        && !TargetMotion.box(this.spot.target, 1.0).intersects(aABB1)) {
                    float j =
                            Blast.damageAt(
                                    minecraft,
                                    minecraft.player,
                                    vec3,
                                    5.0F,
                                    this.spot.pos,
                                    blockPos);
                    if (!(j > h + 0.01F)) {
                        BlockPos blockPos1 = blockPos.immutable();
                        AnchorAura.Aim aim =
                                this.placeAim(minecraft, blockPos1, d, this.spot.pos, g);
                        if (aim != null
                                && this.anchorAim(minecraft, this.spot.pos, blockPos1) != null) {
                            float k = turn(minecraft, aim, g);
                            if (j < h - 0.01F || k < i) {
                                h = j;
                                i = k;
                                this.shieldPos = blockPos1;
                                this.shieldAim = aim;
                            }
                        }
                    }
                }
            }
        }

        return this.shieldPos != null;
    }

    private float[] facing(Minecraft minecraft) {
        if (this.aiming) {
            return new float[] {this.aimYaw, this.aimPitch};
        } else {
            return AimAssist.hasSilentRotation()
                    ? new float[] {AimAssist.getSilentServerYaw(), AimAssist.getSilentServerPitch()}
                    : new float[] {minecraft.player.getYRot(), minecraft.player.getXRot()};
        }
    }

    private static float turn(Minecraft minecraft, AnchorAura.Aim aim, float[] f) {
        float[] g = AimAssist.lookAt(minecraft.player.getEyePosition(), aim.point());
        return Math.max(Math.abs(Mth.wrapDegrees(g[0] - f[0])), Math.abs(g[1] - f[1]));
    }

    private BlockHitResult aimAndRay(Minecraft minecraft, AnchorAura.Aim aim) {
        boolean bl = (Boolean) this.getSetting("Silent Aim", true);
        float[] f = this.facing(minecraft);
        BlockHitResult blockHitResult = rayFrom(minecraft, f[0], f[1]);
        Vec3 vec3 = minecraft.player.getDeltaMovement();
        Vec3 vec31 =
                minecraft
                        .player
                        .getEyePosition()
                        .add(vec3.x, minecraft.player.onGround() ? 0.0 : vec3.y, vec3.z);
        float[] g = AimAssist.lookAt(vec31, aim.point());
        float h = Math.max(1.0F, (Float) this.getSetting("Rotation Speed", 180.0F));
        float i = f[0] + Nums.clamp(Mth.wrapDegrees(g[0] - f[0]), -h, h);
        float j = f[1] + Nums.clamp(g[1] - f[1], -h, h);
        AABB aABB =
                new AABB(aim.point(), aim.point())
                        .inflate(0.15)
                        .intersect(RotationEngine.faceBox(aim.block(), aim.face()));
        float[] k = CustomRotations.shapeBox(this, f[0], f[1], vec31, aABB, aim.point(), i, j);
        if (this.aiming && this.aimSilent && !bl) {
            AimAssist.clearSilentRotation();
        }

        this.aiming = true;
        this.aimSilent = bl;
        this.aimYaw = LocalPlayerRotationState.freshTurn(RotationGcd.snapYaw(f[0], k[0]));
        this.aimPitch =
                Nums.clamp(
                        RotationGcd.snapPitch(f[1], Nums.clamp(k[1], -90.0F, 90.0F)),
                        -90.0F,
                        90.0F);
        if (bl) {
            AimAssist.setSilentRotation(this.aimYaw, this.aimPitch);
        } else {
            minecraft.player.setYRot(this.aimYaw);
            minecraft.player.setXRot(this.aimPitch);
        }

        return blockHitResult;
    }

    private static BlockHitResult rayFrom(Minecraft minecraft, float f, float g) {
        Vec3 vec3 = minecraft.player.getEyePosition();
        return clip(
                minecraft,
                vec3,
                vec3.add(
                        AimAssist.getRotationVector(g, f)
                                .scale(Reach.vanillaBlockReach(minecraft.player))));
    }

    private static BlockHitResult clip(Minecraft minecraft, Vec3 vec3, Vec3 vec31) {
        BlockHitResult blockHitResult =
                minecraft.level.clip(
                        new ClipContext(vec3, vec31, Block.OUTLINE, Fluid.NONE, minecraft.player));
        return blockHitResult.getType() == Type.BLOCK ? blockHitResult : null;
    }

    private boolean use(Minecraft minecraft, BlockHitResult blockHitResult) {
        if (!this.attackSent && PlaceArbiter.tryPlace()) {
            this.lastUse = this.ticks;
            if (this.learnTurn >= 0) {
                this.turnTime[this.learnTurn] =
                        this.turnTime[this.learnTurn] * 0.7
                                + Nums.clamp(this.ticks - this.learnFrom, 1, 6) * 0.3;
                this.learnTurn = -1;
            }

            InteractionResult interactionResult =
                    minecraft.gameMode.useItemOn(
                            minecraft.player, InteractionHand.MAIN_HAND, blockHitResult);
            if (interactionResult instanceof Success success
                    && success.swingSource() == SwingSource.PREDICTED) {
                Swings.use(minecraft.player, InteractionHand.MAIN_HAND);
            }

            return interactionResult.consumesAction();
        } else {
            return false;
        }
    }

    private static boolean isAnchor(Minecraft minecraft, BlockPos blockPos) {
        return minecraft.level.getBlockState(blockPos).is(Blocks.RESPAWN_ANCHOR);
    }

    private static int chargeOf(Minecraft minecraft, BlockPos blockPos) {
        BlockState blockState = minecraft.level.getBlockState(blockPos);
        return blockState.is(Blocks.RESPAWN_ANCHOR)
                ? (Integer) blockState.getValue(RespawnAnchorBlock.CHARGE)
                : 0;
    }

    private static int findSlot(Minecraft minecraft, Item item) {
        Inventory inventory = minecraft.player.getInventory();
        int i = InventoryHelper.getSelected(inventory);
        if (inventory.getItem(i).is(item)) {
            return i;
        }

        for (int j = 0; j < 9; j++) {
            if (inventory.getItem(j).is(item)) {
                return j;
            }
        }

        return -1;
    }

    static int blastSlot(Minecraft minecraft, int i) {
        Inventory inventory = minecraft.player.getInventory();
        if (i >= 0 && plainUse(inventory.getItem(i))) {
            return i;
        }

        int j = InventoryHelper.getSelected(inventory);
        if (plainUse(inventory.getItem(j))) {
            return j;
        }

        int k = -1;
        int l = 0;

        for (int m = 0; m < 9; m++) {
            ItemStack itemStack = inventory.getItem(m);
            int n =
                    itemStack.is(Items.GLOWSTONE)
                            ? 0
                            : (!plainUse(itemStack)
                                    ? 1
                                    : (itemStack.is(Items.END_CRYSTAL) ? 3 : 2));
            if (n > l) {
                k = m;
                l = n;
            }
        }

        return k;
    }

    private static boolean plainUse(ItemStack itemStack) {
        return !(itemStack.getItem() instanceof BlockItem)
                && itemStack.getUseAnimation() == ItemUseAnimation.NONE;
    }

    private boolean swapTo(Minecraft minecraft, int i) {
        Inventory inventory = minecraft.player.getInventory();
        int j = InventoryHelper.getSelected(inventory);
        if (j == i) {
            return true;
        }

        if (!this.attackSent && !PlaceArbiter.used()) {
            if (this.savedSlot == -1) {
                this.savedSlot = j;
            }

            InventoryHelper.setSelected(inventory, i);
            this.heldSlot = i;
            if (i == this.savedSlot) {
                this.savedSlot = -1;
            }

            return true;
        } else {
            return false;
        }
    }

    private void restoreSlot(Minecraft minecraft) {
        if (this.savedSlot >= 0 && minecraft.player != null) {
            if (this.attackSent || PlaceArbiter.used()) {
                return;
            }

            Inventory inventory = minecraft.player.getInventory();
            if (InventoryHelper.getSelected(inventory) == this.heldSlot) {
                InventoryHelper.setSelected(inventory, this.savedSlot);
            }
        }

        this.savedSlot = this.heldSlot = -1;
    }

    private void onWorldRender(PoseStack poseStack, float j) {
        if (this.isEnabled() && (Boolean) this.getSetting("Render", false)) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null && minecraft.level != null) {
                long l = System.currentTimeMillis();
                long m = System.nanoTime();
                float f =
                        this.lastRenderNs == 0L
                                ? 0.016F
                                : Math.min(0.1F, (float) (m - this.lastRenderNs) / 1.0E9F);
                this.lastRenderNs = m;
                int i =
                        ThemeColors.resolveRgb(
                                        this.getSetting("Render Color", "#b47cff"), 11828479, false)
                                & 16777215;
                boolean bl = (Boolean) this.getSetting("Render Through Walls", false);
                boolean bl1 = (Boolean) this.getSetting("Slide", true);
                AnchorAura.Spot spotx = this.spot;
                if (spotx != null) {
                    this.markSeenAt = l;
                    float g =
                            this.markInit && bl1 && !(this.markA < 0.02F)
                                    ? 1.0F - (float) Math.exp(-f * 22.0F)
                                    : 1.0F;
                    this.mx =
                            this.markInit
                                    ? this.mx + (spotx.pos.getX() - this.mx) * g
                                    : spotx.pos.getX();
                    this.my =
                            this.markInit
                                    ? this.my + (spotx.pos.getY() - this.my) * g
                                    : spotx.pos.getY();
                    this.mz =
                            this.markInit
                                    ? this.mz + (spotx.pos.getZ() - this.mz) * g
                                    : spotx.pos.getZ();
                    this.markInit = true;
                }

                boolean bl2 = l - this.markSeenAt < 250L;
                this.markA =
                        Nums.clamp(
                                this.markA + (bl2 ? 1.0F : -1.0F) * f / (bl2 ? 0.12F : 0.3F),
                                0.0F,
                                1.0F);
                if (!(this.markA <= 0.01F) && this.markInit) {
                    float h = this.markA * this.markA * (3.0F - 2.0F * this.markA);
                    double d = 0.004;
                    GlowBoxes.begin();
                    GlowBoxes.box(
                            this.mx - d,
                            this.my - d,
                            this.mz - d,
                            this.mx + 1.0 + d,
                            this.my + 1.0 + d,
                            this.mz + 1.0 + d,
                            i,
                            h * 0.85F,
                            bl);
                    GlowBoxes.draw(new GlowBoxes.Style(10.0F, 1.25F, 0.12F, true));
                }
            }
        } else {
            this.markInit = false;
            this.markA = 0.0F;
        }
    }

    private record Aim(Vec3 point, BlockPos block, Direction face) {}

    private static final class Spot {
        BlockPos pos;
        LivingEntity target;
        AnchorAura.Aim aim;
        int charge;
        float bound;
        float damage;
        float self;
        float score;
        int lead;
        int turnTicks;
        float turn;
        boolean lethal;
    }

    private enum Stage {
        IDLE,
        PLACE,
        CHARGE,
        SHIELD,
        EXPLODE;

        private static AnchorAura.Stage[] $values() {
            return new AnchorAura.Stage[] {IDLE, PLACE, CHARGE, SHIELD, EXPLODE};
        }

    }
}
