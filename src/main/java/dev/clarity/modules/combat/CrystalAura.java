package dev.clarity.modules.combat;

import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;
import dev.clarity.LocalPlayerRotationState;
import dev.clarity.PerFrameEvents;
import dev.clarity.PerPacketEvents;
import dev.clarity.PerPacketSendEvents;
import dev.clarity.Unload;
import dev.clarity.WorldRenderEvent;
import dev.clarity.compat.Nums;
import dev.clarity.compat.Swings;
import dev.clarity.config.ClarityConfig;
import dev.clarity.event.EventPacketReceive;
import dev.clarity.event.EventPacketSend;
import dev.clarity.friends.FriendManager;
import dev.clarity.friends.Friends;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.ModuleRegistry;
import dev.clarity.modules.client.CustomRotations;
import dev.clarity.modules.client.Debug;
import dev.clarity.modules.utility.Targets;
import dev.clarity.render.glow.GlowBoxes;
import dev.clarity.render.placefx.PlaceFxRenderer;
import dev.clarity.util.AccessorCompat;
import dev.clarity.util.Blast;
import dev.clarity.util.ClarityRenderUtils;
import dev.clarity.util.InventoryHelper;
import dev.clarity.util.PlaceArbiter;
import dev.clarity.util.RotationEngine;
import dev.clarity.util.RotationGcd;
import dev.clarity.util.TargetMotion;
import dev.clarity.util.ThemeColors;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction.Plane;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundSetTimePacket;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class CrystalAura extends ModuleBase {
    private static final double CRYSTAL_POWER_DIAMETER = 12.0;
    private static final float SELF_WEIGHT = 0.5F;
    private static final float SELF_WEIGHT_MINIMIZE = 2.5F;
    private static final int FACE_LIMIT = 40;
    private static final long HOLD_AIM_MS = 80L;
    private static final double MAX_SPOT_TARGET_DIST = 3.5;
    private static final float TURN_PENALTY_PER_DEG = 0.012F;
    private static final float LATE_COST = 0.075F;
    private static final float DEG_PER_TICK = 35.0F;
    private static final float MAX_YAW_TURN = 110.0F;
    private static final int RESCAN_TICKS = 3;
    private static final long GIVE_UP_MS = 1200L;
    private static final float HYST = 1.5F;
    private static final float STICKY = 1.0F;
    private static final float COVER_WEIGHT = 0.4F;
    private static final float SHOVE_LIMIT = 0.12F;
    private static final float SHOVE_WEIGHT = 1.5F;
    private static final float HOLE_SHARE = 0.6F;
    private static final float LAUNCH_SHARE = 0.4F;
    private static final float LAUNCH_GAIN = 0.5F;
    private static final float CLEAR_COST = 1.0F;
    private static final float AIR_WEIGHT = 0.85F;
    private static final float GROUND_WEIGHT = 0.6F;
    private static final float GRIM_ENTITY_REACH = 3.0F;
    private static final float GRIM_BLOCK_REACH = 4.5F;
    private static final float GRIM_REACH_MARGIN = 0.1F;
    private static final float FRESH_COST = 3.0F;
    private static final float TARGET_SWITCH = 2.0F;
    private static final float PLACE_OVER_BREAK = 4.0F;
    private static final int MAX_TARGETS = 3;
    private static final byte TOTEM_POP_EVENT = 35;
    private static final float BEST_ARMOR_VALUE = 20.0F;
    private static final float BEST_TOUGHNESS_VALUE = 8.0F;
    private static final int BEST_EPF = 20;
    private static final Direction[] DIRS = Direction.values();
    private static final Predicate<Entity> LIVE = entity -> !entity.isRemoved();
    private static final Comparator<Cand> BY_BOUND =
            (cand, cand1) -> {
                int i = Float.compare(cand1.bound, cand.bound);
                if (i != 0) {
                    return i;
                }

                boolean bl = cand.sortKey > cand.ub + 500.0F;
                boolean bl1 = cand1.sortKey > cand1.ub + 500.0F;
                return bl == bl1 ? 0 : (bl ? -1 : 1);
            };
    private static final BiFunction<RayCtx, BlockPos, Boolean> RAY_TEST =
            (rayCtx, blockPos) -> {
                BlockState blockState = rayCtx.level.getBlockState(blockPos);
                if (!blockState.isAir()
                        && (rayCtx.soft == null
                                || !blastOpens(blockState, blockPos, rayCtx.soft))) {
                    VoxelShape voxelShape =
                            blockState.getCollisionShape(rayCtx.level, blockPos, rayCtx.cc);
                    if (voxelShape.isEmpty()) {
                        return null;
                    } else {
                        return voxelShape.clip(rayCtx.from, rayCtx.to, blockPos) != null
                                ? Boolean.TRUE
                                : null;
                    }
                } else {
                    return null;
                }
            };
    private static final Function<RayCtx, Boolean> RAY_MISS = rayCtx -> Boolean.FALSE;
    private final CrystalAura.RayCtx rayCtx = new CrystalAura.RayCtx();
    private final SplittableRandom rng = new SplittableRandom();
    private final CrystalAura.Cfg cfg = new CrystalAura.Cfg();
    private int cfgRev = Integer.MIN_VALUE;
    private static volatile CrystalAura INSTANCE;
    private String lastDebug = "";
    private boolean dbg = false;
    private static final String[] WHY =
            new String[] {
                "reach",
                "far",
                "weak",
                "notbase",
                "airborne",
                "noobs",
                "black",
                "pending",
                "fresh",
                "headroom",
                "occupied",
                "entity",
                "face",
                "dmg",
                "factor",
                "unsafe",
                "friend",
                "beaten"
            };
    private final int[] why = new int[WHY.length];
    private float weakest = 0.0F;
    private volatile CrystalAura.Plan plan = null;
    private CrystalAura.PlanType planType = null;
    private long planId = Long.MIN_VALUE;
    private long planSince = 0L;
    private long aimedSince = 0L;
    private long lastPlanAt = 0L;
    private long lastActionAt = 0L;
    private long engagedSince = 0L;
    private BlockPos stickyBase = null;
    private final Map<BlockPos, Long> unconfirmedPlaces = new HashMap<>();
    private float usualScore = 0.0F;
    private float usualDmg = 0.0F;
    private int dryTicks = 3;
    private boolean releaseAim = false;
    private long lastSuccessAt = 0L;
    private final Map[] blacklist =
            new Map[] {new HashMap<>(), new HashMap<>(), new HashMap<>(), new HashMap<>()};
    private final Map<Integer, Long> brokenIds = new HashMap<>();
    private final Map<BlockPos, Long> recentPlaces = new HashMap<>();
    private final Map<Integer, Long> swungIds = new HashMap<>();
    private BlockPos pendingObsidian = null;
    private long pendingUntil = 0L;
    private volatile BlockPos unconfirmedObs = null;
    private volatile long obsVerdict = 0L;
    private volatile long boomAt = 0L;
    private final AABB[] goneBoxes = new AABB[6];
    private final long[] goneAt = new long[6];
    private int goneNext = 0;
    private long unconfirmedUntil = 0L;
    private int tick = 0;
    private int breakTick = -1000;
    private int placeTick = -1000;
    private int swapTick = -1000;
    private int placeFrom = -1000;
    private boolean inTick = false;
    private int actCountTick = -1000;
    private int actCount = 0;
    private volatile CrystalAura.EarlySnap earlySnap = null;
    private final AtomicBoolean earlyArmed = new AtomicBoolean(false);
    private final AtomicInteger earlyInFlight = new AtomicInteger(0);
    private int lastCrystalTargetId = -1;
    private long lastTickNs = -1L;
    private long waitMs = 100L;
    private double lagTicks = 1.0;
    private double spawnEma = -1.0;
    private double spawnPeak = 0.0;
    private long rttMs = 50L;
    private long peakAt = 0L;
    private final ConcurrentHashMap<Integer, Long> hurtAt = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Integer, CrystalAura.Win> wins = new ConcurrentHashMap<>();
    private List<LivingEntity> foes = List.of();
    private volatile double msPerTick = 50.0;
    private long timeGame = -1L;
    private long timeAt = 0L;
    private double holdPad = 0.0;
    private long fullAt = 0L;
    private int fullTarget = -1;
    private final ArrayList<CrystalAura.Pend> pend = new ArrayList<>();
    private int pendTargetId = -1;
    private float lastMyHp = -1.0F;
    private float lastTgtHp = -1.0F;
    private int lastScanTick = -1000;
    private LivingEntity lastScanTarget = null;
    private Vec3 lastScanTargetPos = Vec3.ZERO;
    private Vec3 lastScanEyes = Vec3.ZERO;
    private Vec3 lastExplosionPos = null;
    private long lastExplosionAt = 0L;
    private final Map<Integer, Vec3> seenCrystals = new HashMap<>();
    private LivingEntity checkTarget = null;
    private float checkHealth = 0.0F;
    private float checkEst = 0.0F;
    private long checkAt = 0L;
    private int noEffect = 0;
    private long suspendUntil = 0L;
    private BlockPos lastCrystalBase = null;
    private long lastCrystalAt = 0L;
    private int popTargetId = -1;
    private long lastPopAt = 0L;
    private boolean totemAggro = false;
    private long nextPlaceAt = 0L;
    private long nextBreakAt = 0L;
    private long nextObsidianAt = 0L;
    private long nextSwapAt = 0L;
    private long swapBackAt = 0L;
    private int savedSlot = -1;
    private int playerActionTick = -1000;
    private boolean attackSent = false;
    private boolean rotating = false;
    private float curYaw = 0.0F;
    private float curPitch = 0.0F;
    private float sentYaw = 0.0F;
    private float sentPitch = 0.0F;
    private boolean sentValid = false;
    private final double[] aimOff = new double[2];
    private AABB hypoBox = null;
    private volatile boolean engaged = true;
    private boolean rightClickMode = false;
    private HashMap<Long, ArrayList<Entity>> entGrid;
    private BlockState[] stCache;
    private int stOx;
    private int stOy;
    private int stOz;
    private int stSx;
    private int stSz;
    private int stSy;
    private int arrivalTick = -1;
    private boolean lastRayWall = false;
    private static final double[] FACE_STEPS = new double[] {0.06, 0.28, 0.5, 0.72, 0.94};
    private static final EquipmentSlot[] ARMOR_SLOTS =
            new EquipmentSlot[] {
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
            };
    private Vec3 softOpen = null;
    private final CopyOnWriteArrayList<CrystalAura.Fx> fx = new CopyOnWriteArrayList<>();
    private double mx;
    private double my;
    private double mz;
    private float markA = 0.0F;
    private boolean markInit = false;
    private long markSeenAt = 0L;
    private long lastRenderNs = 0L;

    private void why(int i) {
        if (this.dbg) {
            this.why[i]++;
        }
    }

    private String whySummary() {
        StringBuilder stringBuilder = new StringBuilder();

        for (int i = 0; i < WHY.length; i++) {
            if (this.why[i] > 0) {
                stringBuilder.append(' ').append(WHY[i]).append('=').append(this.why[i]);
            }
        }

        if (this.weakest > 0.0F) {
            stringBuilder.append(String.format(" weak=%.1f", this.weakest));
        }

        this.weakest = 0.0F;
        Arrays.fill(this.why, 0);
        return stringBuilder.toString();
    }

    public CrystalAura() {
        super("Crystal Aura", "Combat");
        INSTANCE = this;
        PerFrameEvents.register(this::onFrame);
        WorldRenderEvent.register(this::onWorldRender);
        ClientTickEvents.END_CLIENT_TICK.register(
                (ClientTickEvents.EndTick)
                        minecraft -> {
                            if (!Unload.isUnloaded()) {
                                try {
                                    this.onTickEnd();
                                } catch (Throwable throwable) {
                                }
                            }
                        });
        PerPacketEvents.register(this::onNetPacket);
        PerPacketSendEvents.register(this::onPacketSend);
        ModuleRegistry.POST_MODULE_TICK.add(
                () -> {
                    if (!Unload.isUnloaded() && this.isEnabled() && this.arrivalTick == this.tick) {
                        this.arrivalTick = -1;
                        Minecraft minecraft = Minecraft.getInstance();
                        if (minecraft.player != null
                                && minecraft.level != null
                                && minecraft.gameMode != null) {
                            this.inTick = true;

                            try {
                                this.breakOnArrival(minecraft, System.currentTimeMillis());
                            } catch (Throwable throwable) {
                            } finally {
                                this.inTick = false;
                            }
                        }
                    }
                });
    }

    private void onPacketSend(EventPacketSend eventPacketSend) {
        if (this.isEnabled()) {
            try {
                Packet packet = eventPacketSend.getPacket();
                if (packet instanceof ServerboundAttackPacket
                        || packet instanceof ServerboundInteractPacket
                        || packet instanceof ServerboundUseItemOnPacket
                        || packet instanceof ServerboundUseItemPacket) {
                    this.playerActionTick = this.actTick();
                    if (!(packet instanceof ServerboundUseItemOnPacket)
                            && !(packet instanceof ServerboundUseItemPacket)) {
                        this.attackSent = true;
                    }
                }
            } catch (Throwable throwable) {
            }
        }
    }

    private void refreshCfg() {
        int i = ClarityConfig.revision();
        if (i != this.cfgRev) {
            this.cfgRev = i;
            CrystalAura.Cfg cfgx = this.cfg;
            cfgx.targetRange = (Float) this.getSetting("Target Range", 9.0F);
            cfgx.breakRange = (Float) this.getSetting("Break Range", 4.5F);
            cfgx.minDmg = (Float) this.getSetting("Min Damage", 3.0F);
            cfgx.maxSelf = (Float) this.getSetting("Max Self Damage", 8.0F);
            cfgx.antiSuicide = (Boolean) this.getSetting("Anti Suicide", true);
            cfgx.margin = (Float) this.getSetting("Safety Margin", 2.0F);
            cfgx.placeObs = (Boolean) this.getSetting("Place Obsidian", true);
            cfgx.autoSwitch = (Boolean) this.getSetting("Auto Switch", true);
            cfgx.swapBack = (Boolean) this.getSetting("Swap Back", true);
            cfgx.instantBreak = (Boolean) this.getSetting("Instant Break", true);
            cfgx.pauseIneffective = (Boolean) this.getSetting("Pause When Ineffective", false);
            cfgx.maxTurn = (Integer) this.getSetting("Max Turn Speed", 1800);
            cfgx.actionsPerTick = Nums.clamp((Integer) this.getSetting("Actions Per Tick", 2), 1, 3);
            cfgx.pingComp = (Boolean) this.getSetting("Ping Compensation", true);
            long[] l = this.range("Obsidian Delay", 0L, 0L);
            cfgx.obsLo = l[0];
            cfgx.obsHi = l[1];
            l = this.range("Place Delay", 0L, 0L);
            cfgx.placeLo = l[0];
            cfgx.placeHi = l[1];
            l = this.range("Break Delay", 0L, 0L);
            cfgx.breakLo = l[0];
            cfgx.breakHi = l[1];
            l = this.range("Swap Delay", 0L, 0L);
            cfgx.swapLo = l[0];
            cfgx.swapHi = l[1];
            l = this.range("Swap Back Delay", 50L, 100L);
            cfgx.swapBackLo = l[0];
            cfgx.swapBackHi = l[1];
            cfgx.facePlaceHealth = (Float) this.getSetting("Face Place Health", 6.0F);
            cfgx.overrideSelfDmg = (Boolean) this.getSetting("Override Self Damage", false);
            cfgx.minDmgFactor = Nums.clamp((Float) this.getSetting("Min Damage Factor", 0.0F), 0.0F, 1.0F);
            cfgx.pauseMining = (Boolean) this.getSetting("Pause Mining", false);
            cfgx.pauseEating = (Boolean) this.getSetting("Pause Eating", true);
            cfgx.pauseInventory = (Boolean) this.getSetting("Pause Inventory", true);
            cfgx.grimBreakRange = (Boolean) this.getSetting("Grim Break Range", false);
            if (cfgx.grimBreakRange) {
                cfgx.breakRange = Math.min(cfgx.breakRange, 4.0F);
            }

            cfgx.assumeBestArmor = (Boolean) this.getSetting("Assume Best Armor", false);
            cfgx.targetSort = (String) this.getSetting("Target Sort", "Damage");
            cfgx.ignoreNaked = (Boolean) this.getSetting("Ignore Naked", false);
            cfgx.swingOnce = (Boolean) this.getSetting("Swing Once", false);
            cfgx.onlyBreakingSurround = (Boolean) this.getSetting("Only Breaking Surround", false);
            cfgx.predictTicks = Nums.clamp((Integer) this.getSetting("Predict Ticks", 0), 0, 10);
            cfgx.minimizeSelfDmg = (Boolean) this.getSetting("Minimize Self Damage", false);
            cfgx.gappleSwitch = (Boolean) this.getSetting("Gapple Switch", false);
            cfgx.antiWeakness = (Boolean) this.getSetting("Anti Weakness", false);
            cfgx.fastCycle = (Boolean) this.getSetting("Fast Cycle", true);
            String string = (String) this.getSetting("Break Timing", "Smart");
            cfgx.fastest = "Fastest".equals(string);
            cfgx.fullDamage = "Full Damage".equals(string);
            cfgx.clearFire = (Boolean) this.getSetting("Clear Fire", true);
            cfgx.breakCover = (Boolean) this.getSetting("Break Cover", true);
            cfgx.earlySpawn = (Boolean) this.getSetting("Early Spawn Break", false);
            cfgx.explosionRemove = (Boolean) this.getSetting("Explosion Remove", true);
            cfgx.scanRadius = Nums.clamp((Integer) this.getSetting("Scan Radius", 4), 3, 6);
            cfgx.evalLimit = Nums.clamp((Integer) this.getSetting("Eval Limit", 32), 12, 64);
            cfgx.placeRange = Nums.clamp((Float) this.getSetting("Place Range", 4.0F), 3.0F, 5.0F);
            cfgx.throughWalls = (Boolean) this.getSetting("Through Walls", false);
            cfgx.breakThroughWalls = (Boolean) this.getSetting("Break Through Walls", false);
            cfgx.wallRange = Nums.clamp((Float) this.getSetting("Wall Range", 3.0F), 1.0F, 5.0F);
            cfgx.grimStrict = (Boolean) this.getSetting("Grim Strict", true);
            cfgx.antiTotem = (Boolean) this.getSetting("Anti Totem", true);
            cfgx.obsConfirmMs = Math.max(0L, ((Integer) this.getSetting("Obsidian Confirm", 0)).intValue());
            if (cfgx.grimStrict) {
                cfgx.breakRange = Math.min(cfgx.breakRange, 2.9F);
                cfgx.placeRange = Math.min(cfgx.placeRange, 4.5F);
                cfgx.throughWalls = false;
                cfgx.breakThroughWalls = false;
                cfgx.earlySpawn = false;
                cfgx.actionsPerTick = 1;
            }
        }
    }

    private long[] range(String string, long l, long m) {
        String string1 = String.valueOf(string);
        long n = (Long) this.getSetting(string1 + "_lo", l);
        String string2 = String.valueOf(string);
        long o = (Long) this.getSetting(string2 + "_hi", m);
        if (o < n) {
            o = n;
        }

        return new long[] {n, o};
    }

    private long randMs(long l, long m) {
        return m <= l ? l : l + this.rng.nextLong(m - l + 1L);
    }

    private int actTick() {
        return this.inTick ? this.tick : this.tick + 1;
    }

    private int spareTicks() {
        if (this.cfg.fullDamage && !(this.spawnEma < 0.0)) {
            int i = 10 - (int) Math.ceil(Math.max(this.spawnEma, this.spawnPeak) / 50.0) - 3;
            return i <= 0 ? 0 : this.rng.nextInt(Math.min(2, i) + 1);
        } else {
            return 0;
        }
    }

    private int acts() {
        int i = this.actCountTick == this.actTick() ? this.actCount : 0;
        return i + this.earlyInFlight.get();
    }

    private void spend() {
        int i = this.actTick();
        if (this.actCountTick != i) {
            this.actCountTick = i;
            this.actCount = 0;
        }

        this.actCount++;
        if (!this.inTick && this.actCount >= this.cfg.actionsPerTick) {
            this.earlyArmed.set(false);
        }
    }

    private boolean breakBudget() {
        int i = this.actTick();
        return this.breakTick == i ? false : this.acts() < this.cfg.actionsPerTick;
    }

    private boolean placeBudget() {
        int i = this.actTick();
        if (this.placeTick == i) {
            return false;
        } else {
            return !this.cfg.fastCycle && this.swapTick == i
                    ? false
                    : this.acts() < this.cfg.actionsPerTick;
        }
    }

    private boolean swapBudget() {
        int i = this.actTick();
        if (this.swapTick == i) {
            return false;
        } else {
            return this.breakTick == i || this.placeTick == i || this.earlyInFlight.get() > 0
                    ? false
                    : this.playerActionTick != i && !PlaceArbiter.used();
        }
    }

    public static void onEntitySpawn(int i) {
        CrystalAura crystalAura = INSTANCE;
        if (crystalAura != null && crystalAura.isEnabled()) {
            crystalAura.refreshCfg();
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null && minecraft.level != null && minecraft.gameMode != null) {
                Entity entity = minecraft.level.getEntity(i);
                if (entity instanceof EndCrystal endCrystal
                        && crystalAura.brokenIds.containsKey(i)) {
                    if (crystalAura.cfg.fastCycle) {
                        crystalAura.removeLocally(endCrystal);
                    }
                } else {
                    crystalAura.noteSpawn(minecraft, i);
                    if (crystalAura.engaged) {
                        if (crystalAura.cfg.instantBreak
                                && !crystalAura.cfg.grimStrict
                                && minecraft.gui.screen() == null) {
                            if (!minecraft.player.isUsingItem() && minecraft.player.isAlive()) {
                                if (entity instanceof EndCrystal endCrystal1) {
                                    try {
                                        crystalAura.instantBreak(minecraft, endCrystal1);
                                    } catch (Throwable throwable) {
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private void noteSpawn(Minecraft minecraft, int i) {
        if (minecraft.level.getEntity(i) instanceof EndCrystal endCrystal) {
            BlockPos blockPos = endCrystal.blockPosition().below();
            this.unconfirmedPlaces.remove(blockPos);
            Long long_ = (Long) this.recentPlaces.remove(blockPos);
            if (long_ != null) {
                double d = Nums.clamp(System.currentTimeMillis() - long_, 20.0, 800.0);
                this.spawnEma = this.spawnEma < 0.0 ? d : this.spawnEma * 0.7 + d * 0.3;
                this.spawnPeak = Math.max(d, this.spawnPeak * 0.97);
            }
        }
    }

    private long flightMs() {
        return this.spawnPeak <= 0.0
                ? 600L
                : Math.min(900L, Math.max(this.waitMs, Math.round(this.spawnPeak * 1.5) + 50L));
    }

    private void onNetPacket(EventPacketReceive eventPacketReceive) {
        if (this.isEnabled() || AnchorAura.on()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft != null && !minecraft.isSameThread()) {
                Packet packet = eventPacketReceive.getPacket();
                if (packet instanceof ClientboundBundlePacket clientboundBundlePacket) {
                    for (Packet packet1 : clientboundBundlePacket.subPackets()) {
                        this.netPacket(minecraft, packet1);
                    }
                } else {
                    this.netPacket(minecraft, packet);
                }
            }
        }
    }

    private void netPacket(Minecraft minecraft, Packet packet) {
        if (packet instanceof ClientboundAddEntityPacket clientboundAddEntityPacket) {
            if (clientboundAddEntityPacket.getType() == EntityTypes.END_CRYSTAL) {
                this.earlyBreak(minecraft, clientboundAddEntityPacket);
            }
        } else if (packet instanceof ClientboundExplodePacket clientboundExplodePacket) {
            this.boomAt = System.currentTimeMillis();
            if (!this.cfg.explosionRemove) {
                return;
            }

            Vec3 vec3 = clientboundExplodePacket.center();
            minecraft.execute(() -> this.onExplosionPacket(minecraft, vec3));
        } else if (packet instanceof ClientboundBlockUpdatePacket clientboundBlockUpdatePacket) {
            BlockPos blockPos = this.unconfirmedObs;
            if (blockPos != null && clientboundBlockUpdatePacket.getPos().equals(blockPos)) {
                this.obsVerdict =
                        clientboundBlockUpdatePacket.getBlockState().is(Blocks.OBSIDIAN)
                                ? blockPos.asLong() * 2L + 1L
                                : blockPos.asLong() * 2L;
            }
        } else if (packet instanceof ClientboundSetTimePacket clientboundSetTimePacket) {
            long m = System.nanoTime();
            long l = clientboundSetTimePacket.gameTime();
            if (this.timeGame >= 0L && l > this.timeGame) {
                double d = (m - this.timeAt) / 1000000.0 / (l - this.timeGame);
                if (d > 40.0 && d < 250.0) {
                    this.msPerTick = this.msPerTick * 0.6 + d * 0.4;
                }
            }

            this.timeGame = l;
            this.timeAt = m;
        } else if (packet instanceof ClientboundDamageEventPacket clientboundDamageEventPacket) {
            this.hurtAt.put(clientboundDamageEventPacket.entityId(), System.currentTimeMillis());
        } else if (packet instanceof ClientboundEntityEventPacket clientboundEntityEventPacket
                && clientboundEntityEventPacket.getEventId() == 35) {
            minecraft.execute(
                    () -> {
                        if (this.isEnabled() && minecraft.level != null) {
                            Entity entity = clientboundEntityEventPacket.getEntity(minecraft.level);
                            if (entity != null) {
                                this.popTargetId = entity.getId();
                                this.lastPopAt = System.currentTimeMillis();
                                this.noEffect = 0;
                                this.suspendUntil = 0L;
                            }
                        }
                    });
        }
    }

    private void earlyBreak(
            Minecraft minecraft, ClientboundAddEntityPacket clientboundAddEntityPacket) {
        if (this.engaged) {
            CrystalAura.EarlySnap earlySnapx = this.earlySnap;
            if (earlySnapx != null && System.currentTimeMillis() <= earlySnapx.expires) {
                BlockPos blockPos =
                        BlockPos.containing(
                                        clientboundAddEntityPacket.getX(),
                                        clientboundAddEntityPacket.getY(),
                                        clientboundAddEntityPacket.getZ())
                                .below();
                if (blockPos.equals(earlySnapx.base)) {
                    ClientPacketListener clientPacketListener = minecraft.getConnection();
                    if (clientPacketListener != null) {
                        if (this.earlyArmed.compareAndSet(true, false)) {
                            this.earlySnap = null;
                            this.earlyInFlight.incrementAndGet();
                            int i = clientboundAddEntityPacket.getId();
                            clientPacketListener.send(new ServerboundAttackPacket(i));
                            if (earlySnapx.swing) {
                                clientPacketListener.send(ServerboundPunchPacket.INSTANCE);
                            }

                            minecraft.execute(() -> this.afterEarlyBreak(minecraft, i, earlySnapx));
                        }
                    }
                }
            }
        }
    }

    private void afterEarlyBreak(Minecraft minecraft, int i, CrystalAura.EarlySnap earlySnap) {
        this.earlyInFlight.decrementAndGet();
        if (minecraft.player != null && minecraft.level != null) {
            long l = System.currentTimeMillis();
            this.brokenIds.put(i, l);
            if (minecraft.level.getEntity(i) instanceof EndCrystal endCrystal) {
                this.noteGone(endCrystal, l);
            }

            if (earlySnap.swing) {
                Swings.local(minecraft.player);
                if (this.cfg.swingOnce) {
                    this.swungIds.put(i, l);
                }
            }

            if (this.pendTargetId != earlySnap.targetId) {
                for (CrystalAura.Pend pend1 : (Iterable<CrystalAura.Pend>) this.pend) {
                    pend1.tgt = 0.0F;
                }

                this.pendTargetId = earlySnap.targetId;
                this.lastTgtHp = -1.0F;
            }

            CrystalAura.Pend pendx = new CrystalAura.Pend();
            pendx.until = l + this.waitMs + 100L;
            pendx.tgt = Math.max(0.0F, earlySnap.tDmg);
            pendx.self = Math.max(0.0F, earlySnap.sDmg);
            this.pend.add(pendx);
            this.recentPlaces.remove(earlySnap.base);
            if (earlySnap.base.equals(this.lastCrystalBase)) {
                this.lastCrystalBase = null;
            }

            this.breakTick = this.actTick();
            this.spend();
            this.noteExplosion(Vec3.atBottomCenterOf(earlySnap.base.above()), l);
            this.nextBreakAt = l + this.randMs(this.cfg.breakLo, this.cfg.breakHi);
            this.lastActionAt = l;
            this.lastSuccessAt = l;
            if (this.dbg) {
                String string = String.valueOf(i);
                this.debug(minecraft, "early spawn break id=" + string);
            }

            this.followUpPlace(minecraft, l);
        }
    }

    private void onExplosionPacket(Minecraft minecraft, Vec3 vec3) {
        if (this.isEnabled() && minecraft.level != null && minecraft.player != null) {
            long l = System.currentTimeMillis();
            AABB aABB = new AABB(vec3, vec3).inflate(0.25);

            for (EndCrystal endCrystal :
                    minecraft.level.getEntitiesOfClass(
                            EndCrystal.class, aABB, endCrystal1 -> !endCrystal1.isRemoved())) {
                if (!(endCrystal.position().distanceToSqr(vec3) > 0.001)
                        && endCrystal.tickCount != 0) {
                    BlockPos blockPos = endCrystal.blockPosition().below();
                    this.brokenIds.put(endCrystal.getId(), l);
                    this.noteGone(endCrystal, l);
                    this.recentPlaces.remove(blockPos);
                    if (blockPos.equals(this.lastCrystalBase)) {
                        this.lastCrystalBase = null;
                    }

                    if (this.cfg.fastCycle) {
                        this.removeLocally(endCrystal);
                    }
                }
            }

            if (this.lastExplosionPos == null || l - this.lastExplosionAt > this.waitMs + 250L) {
                this.noteExplosion(vec3, l - this.waitMs - 190L);
            }
        }
    }

    private void removeLocally(EndCrystal endCrystal) {
        if (!endCrystal.isRemoved()) {
            endCrystal.remove(RemovalReason.KILLED);
        }
    }

    private boolean canDestroyCrystal(Minecraft minecraft) {
        try {
            return minecraft.player.getAttributeValue(Attributes.ATTACK_DAMAGE) > 0.0;
        } catch (Throwable throwable) {
            return false;
        }
    }

    private void followUpPlace(Minecraft minecraft, long l) {
        if (this.cfg.fastCycle && this.acts() < this.cfg.actionsPerTick) {
            if (minecraft.gui.screen() == null
                    && !minecraft.player.isUsingItem()
                    && minecraft.player.isAlive()) {
                CrystalAura.Plan planx = this.computePlan(minecraft, l);
                if (planx != null && planx.type != CrystalAura.PlanType.BREAK) {
                    this.setPlan(planx, l);
                    this.lastPlanAt = l;
                    if (this.aimHitsPlan(minecraft, planx)
                            && this.act(minecraft, planx, l)
                            && this.dbg) {
                        String string = String.valueOf(String.valueOf(planx.type));
                        this.debug(minecraft, "same-tick re-place " + string);
                    }
                }
            }
        }
    }

    private void buildEarlySnap(Minecraft minecraft) {
        this.earlySnap = null;
        this.earlyArmed.set(false);
        if (this.cfg.earlySpawn && this.cfg.instantBreak && this.sentValid) {
            if (this.lastCrystalBase != null && this.lastCrystalTargetId >= 0) {
                long l = System.currentTimeMillis();
                if (l - this.lastCrystalAt <= this.waitMs + 250L && l >= this.suspendUntil) {
                    if (minecraft.gui.screen() == null
                            && !minecraft.player.isUsingItem()
                            && minecraft.player.isAlive()) {
                        if (this.swapTick != this.tick) {
                            if (this.canDestroyCrystal(minecraft)) {
                                if (l >= this.nextBreakAt) {
                                    BlockPos blockPos = this.lastCrystalBase;
                                    double d = blockPos.getX() + 0.5;
                                    double e = blockPos.getY() + 1.0;
                                    double f = blockPos.getZ() + 0.5;
                                    AABB aABB =
                                            new AABB(
                                                    d - 1.0, e, f - 1.0, d + 1.0, e + 2.0, f + 1.0);
                                    Vec3 vec3 = minecraft.player.getEyePosition();
                                    double g = this.cfg.breakRange;
                                    if (!(vec3.distanceToSqr(closestPoint(aABB, vec3)) > g * g)) {
                                        Vec3 vec31;
                                        if (aABB.contains(vec3)) {
                                            vec31 = vec3;
                                        } else {
                                            Optional<Vec3> optional =
                                                    aABB.clip(
                                                            vec3,
                                                            vec3.add(this.sentLook().scale(g)));
                                            if (optional.isEmpty()) {
                                                return;
                                            }

                                            vec31 = (Vec3) optional.get();
                                        }

                                        if (this.lineClear(minecraft, vec3, vec31)
                                                || this.cfg.breakThroughWalls
                                                        && !(vec3.distanceTo(vec31)
                                                                > this.cfg.wallRange)) {
                                            if (minecraft.level.getEntity(this.lastCrystalTargetId)
                                                            instanceof LivingEntity livingEntity
                                                    && livingEntity.isAlive()) {
                                                Vec3 vec32 = new Vec3(d, e, f);
                                                float h =
                                                        this.targetDamage(
                                                                minecraft,
                                                                vec32,
                                                                livingEntity,
                                                                this.hitTicks());
                                                float i =
                                                        this.damageAt(
                                                                minecraft,
                                                                vec32,
                                                                minecraft.player,
                                                                true);
                                                if (this.valid(
                                                        h,
                                                        i,
                                                        this.effectiveHealth(livingEntity),
                                                        this.effectiveHealth(minecraft.player),
                                                        this.cfg.minDmg,
                                                        this.cfg.maxSelf,
                                                        this.cfg.antiSuicide,
                                                        this.cfg.margin,
                                                        true)) {
                                                    if (!this.hurtsFriend(minecraft, vec32)) {
                                                        CrystalAura.EarlySnap earlySnapx =
                                                                new CrystalAura.EarlySnap();
                                                        earlySnapx.base = blockPos;
                                                        earlySnapx.expires =
                                                                this.lastCrystalAt
                                                                        + this.waitMs
                                                                        + 250L;
                                                        earlySnapx.targetId = livingEntity.getId();
                                                        earlySnapx.tDmg = h;
                                                        earlySnapx.sDmg = i;
                                                        earlySnapx.swing = true;
                                                        this.earlySnap = earlySnapx;
                                                        this.earlyArmed.set(true);
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private void instantBreak(Minecraft minecraft, EndCrystal endCrystal) {
        long l = System.currentTimeMillis();
        if (l >= this.suspendUntil
                && l >= this.nextBreakAt
                && this.breakBudget()
                && this.sentValid) {
            if (!this.brokenIds.containsKey(endCrystal.getId())) {
                BlockPos blockPos = endCrystal.blockPosition().below();
                if (this.lastCrystalBase != null && blockPos.equals(this.lastCrystalBase)) {
                    CrystalAura.Plan planx = this.plan;
                    LivingEntity livingEntity = planx != null ? planx.target : null;
                    if (livingEntity != null
                            && livingEntity.isAlive()
                            && !livingEntity.isRemoved()) {
                        Vec3 vec3 = minecraft.player.getEyePosition();
                        if (!(vec3.distanceToSqr(closestPoint(endCrystal.getBoundingBox(), vec3))
                                > (double) this.cfg.breakRange * this.cfg.breakRange)) {
                            Vec3 vec31 = endCrystal.position();
                            float f =
                                    this.targetDamage(
                                            minecraft, vec31, livingEntity, this.hitTicks());
                            float g = this.damageAt(minecraft, vec31, minecraft.player, true);
                            float h = this.effectiveHealth(livingEntity);
                            float i = this.effectiveHealth(minecraft.player);
                            if (this.valid(
                                    f,
                                    g,
                                    h,
                                    i,
                                    this.cfg.minDmg,
                                    this.cfg.maxSelf,
                                    this.cfg.antiSuicide,
                                    this.cfg.margin,
                                    true)) {
                                if (!this.hurtsFriend(minecraft, vec31)) {
                                    CrystalAura.Plan plan1 = new CrystalAura.Plan();
                                    plan1.type = CrystalAura.PlanType.BREAK;
                                    plan1.id = endCrystal.getId();
                                    plan1.crystal = endCrystal;
                                    plan1.target = livingEntity;
                                    plan1.aim = endCrystal.getBoundingBox().getCenter();
                                    plan1.targetDmg = f;
                                    plan1.selfDmg = g;
                                    if (this.doBreak(minecraft, plan1, l)) {
                                        if (this.dbg) {
                                            String string =
                                                    String.valueOf(String.format("%.1f", f));
                                            this.debug(minecraft, "instant break dmg=" + string);
                                        }

                                        this.followUpPlace(minecraft, l);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private void debug(Minecraft minecraft, String string) {
        if (this.dbg) {
            if (!string.equals(this.lastDebug)) {
                this.lastDebug = string;
                Debug.chat("Crystal Aura", string);
            }
        }
    }

    @Override
    public void onEnable() {
        this.resetAll();
    }

    @Override
    public void onDisable() {
        Minecraft minecraft = Minecraft.getInstance();
        this.plan = null;
        this.rotating = false;
        AimAssist.clearSilentRotation();
        this.restoreSlotNow(minecraft);
        this.resetAll();
    }

    private void resetAll() {
        this.plan = null;
        this.planType = null;
        this.planId = Long.MIN_VALUE;
        this.planSince = 0L;
        this.lastPlanAt = 0L;
        this.lastActionAt = 0L;
        this.engagedSince = 0L;
        this.lastSuccessAt = 0L;
        this.stickyBase = null;
        this.releaseAim = false;
        this.unconfirmedPlaces.clear();

        for (Map<?, Long> map : this.blacklist) {
            map.clear();
        }

        this.brokenIds.clear();
        this.recentPlaces.clear();
        this.swungIds.clear();
        this.pendingObsidian = null;
        this.pendingUntil = 0L;
        this.unconfirmedObs = null;
        this.unconfirmedUntil = 0L;
        this.obsVerdict = 0L;
        this.lastCrystalBase = null;
        this.lastCrystalAt = 0L;
        this.popTargetId = -1;
        this.lastPopAt = 0L;
        this.totemAggro = false;
        this.checkTarget = null;
        this.noEffect = 0;
        this.suspendUntil = 0L;
        this.breakTick = this.placeTick = this.swapTick = -1000;
        this.placeFrom = -1000;
        this.actCountTick = -1000;
        this.actCount = 0;
        this.inTick = false;
        this.earlySnap = null;
        this.earlyArmed.set(false);
        this.earlyInFlight.set(0);
        this.lastCrystalTargetId = -1;
        this.lastScanTick = -1000;
        this.lastScanTarget = null;
        this.lastExplosionPos = null;
        this.lastExplosionAt = 0L;
        this.seenCrystals.clear();
        this.nextPlaceAt =
                this.nextBreakAt = this.nextObsidianAt = this.nextSwapAt = this.swapBackAt = 0L;
        this.playerActionTick = -1000;
        this.lastTickNs = -1L;
        this.pend.clear();
        this.pendTargetId = -1;
        this.lastMyHp = this.lastTgtHp = -1.0F;
        this.spawnEma = -1.0;
        this.spawnPeak = 0.0;
        this.hurtAt.clear();
        this.wins.clear();
        this.foes = List.of();
        this.peakAt = 0L;
        this.holdPad = 0.0;
        this.fullAt = 0L;
        this.fullTarget = -1;
        this.timeGame = -1L;
        this.usualScore = this.usualDmg = 0.0F;
        this.dryTicks = 3;
        this.sentValid = false;
        this.cfgRev = Integer.MIN_VALUE;
        this.entGrid = null;
        this.stCache = null;
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (this.isEnabled()) {
            if (minecraft.player != null && minecraft.level != null && minecraft.gameMode != null) {
                this.tick++;
                long l = System.currentTimeMillis();
                long m = System.nanoTime();
                double d =
                        this.lastTickNs < 0L
                                ? 50.0
                                : Nums.clamp((m - this.lastTickNs) / 1000000.0, 20.0, 100.0);
                this.lastTickNs = m;
                this.earlyArmed.set(false);
                this.earlySnap = null;
                this.refreshCfg();
                this.dbg = Debug.on("Crystal Aura");
                this.waitMs = this.pingWait(minecraft);
                if (!this.sentValid) {
                    this.captureSent(minecraft);
                    this.sentValid = true;
                }

                this.rightClickMode = "Right Click".equals(this.getSetting("Activation", "Normal"));
                boolean bl =
                        !this.rightClickMode
                                || minecraft.gui.screen() == null
                                        && minecraft.options.keyUse.isDown();
                if (!bl) {
                    if (this.engaged) {
                        this.setPlan(null, l);
                        this.releaseAim = true;
                        this.stickyBase = null;
                    }

                    this.engaged = false;
                    this.handleSwapBack(minecraft, l);
                    this.rotateTick(minecraft, l, m, d);
                } else {
                    this.engaged = true;
                    if (AnchorAura.owns()) {
                        this.prune(l);
                        this.settleTiming(minecraft, l);
                        this.settlePending(minecraft, l);
                        this.checkUnconfirmed(minecraft, l);
                        this.plan = null;
                        this.rotating = false;
                        this.releaseAim = false;
                        this.lastPlanAt = this.lastSuccessAt = l;
                        this.swapBackAt = 0L;
                        this.dryTicks = 0;
                    } else {
                        this.inTick = true;

                        try {
                            this.think(minecraft, l);
                            this.dryTicks = this.plan != null ? 0 : this.dryTicks + 1;
                        } finally {
                            this.rotateTick(minecraft, l, m, d);
                            this.inTick = false;
                            this.arrivalTick = this.tick;
                        }
                    }
                }
            } else {
                this.plan = null;
                this.rotating = false;
                this.sentValid = false;
            }
        }
    }

    private void think(Minecraft minecraft, long l) {
        this.prune(l);
        this.settleTiming(minecraft, l);
        this.settleObsidian(minecraft, l);
        this.settlePending(minecraft, l);
        this.checkUnconfirmed(minecraft, l);
        boolean bl = minecraft.gui.screen() != null;
        boolean bl1 = minecraft.player.isUsingItem();
        boolean bl2 = this.cfg.pauseMining && this.isPlayerMining(minecraft);
        if ((!this.cfg.pauseInventory || !bl)
                && (!this.cfg.pauseEating || !bl1)
                && !bl2
                && minecraft.player.isAlive()) {
            this.evaluateEffect(minecraft, l);
            if (l < this.suspendUntil) {
                this.setPlan(null, l);
                this.handleSwapBack(minecraft, l);
            } else {
                this.handleGappleSwitch(minecraft, l);
                CrystalAura.Plan planx = this.computePlan(minecraft, l);
                if (this.dbg) {
                    if (planx == null) {
                        String string = String.valueOf(this.whySummary());
                        this.debug(minecraft, "no good play:" + string);
                    } else {
                        String string21 = String.valueOf(planx.type);
                        String string22 = String.format("%.1f", planx.targetDmg);
                        String string23 = String.format("%.1f", planx.selfDmg);
                        String string24 = planx.pos != null ? planx.pos.toShortString() : "crystal";
                        String string5 = String.valueOf(this.whySummary());
                        String string4 = String.valueOf(string24);
                        String string3 = String.valueOf(string23);
                        String string2 = String.valueOf(string22);
                        String string1 = String.valueOf(string21);
                        this.debug(
                                minecraft,
                                string1
                                        + " dmg="
                                        + string2
                                        + " self="
                                        + string3
                                        + " at "
                                        + string4
                                        + " |"
                                        + string5);
                    }
                }

                this.setPlan(planx, l);
                if (planx == null) {
                    if (l - this.lastPlanAt >= 80L) {
                        this.handleSwapBack(minecraft, l);
                    }
                } else {
                    this.swapBackAt = 0L;
                    this.lastPlanAt = l;
                    if (l - Math.max(this.engagedSince, this.lastSuccessAt) > 1200L) {
                        this.black(planx.type, planx.id, l + 1200L);
                        this.stickyBase = null;
                        this.releaseAim = true;
                        this.suspendUntil = l + 400L;
                        if (this.dbg) {
                            String string18 = String.valueOf(planx.type);
                            String string7 = String.valueOf(planx.id);
                            String string6 = String.valueOf(string18);
                            this.debug(minecraft, "no successful place/break in 1200ms - dropping " + string6 + " " + string7);
                        }

                        this.setPlan(null, l);
                    } else if (planx.type == CrystalAura.PlanType.BREAK
                            && this.immuneHold(minecraft, planx, l)) {
                        this.planSince = l;
                        if (this.dbg) {
                            this.debug(minecraft, "holding crystal for hurt immunity");
                        }

                        this.prepare(minecraft, this.plan, l);
                    } else if (!planx.waiting
                            && (planx.type != CrystalAura.PlanType.CRYSTAL
                                    || !this.crystalInFlight(l))) {
                        long m = Math.max(this.planSince, this.lastActionAt);
                        boolean bl3 = this.aimHitsPlan(minecraft, planx);
                        if (!bl3 || this.aimedSince < this.planSince) {
                            this.aimedSince = l;
                        }

                        if (bl3) {
                            m = Math.max(m, this.aimedSince);
                        }

                        long n = bl3 ? 250L : 1000L;
                        if (l - m > n
                                && planx.type == CrystalAura.PlanType.CRYSTAL
                                && this.brokenCrystalOn(minecraft, planx.pos)) {
                            this.planSince = l;
                            m = l;
                        }

                        if (l - m > n) {
                            if (this.dbg && planx.type != CrystalAura.PlanType.BREAK) {
                                BlockHitResult blockHitResult =
                                        this.rayBlock(minecraft, this.cfg.placeRange);
                                String string16 =
                                        String.format(
                                                "%.2f", this.aimError(minecraft, planx.aim));
                                String string19;
                                if (blockHitResult == null) {
                                    string19 = "MISS";
                                } else {
                                    String string9 =
                                            String.valueOf(
                                                    String.valueOf(blockHitResult.getDirection()));
                                    String string8 =
                                            String.valueOf(
                                                    blockHitResult.getBlockPos().toShortString());
                                    string19 = string8 + " " + string9;
                                }

                                String string20 = planx.pos.toShortString();
                                String string13 =
                                        String.valueOf(
                                                String.format(
                                                        "%.2f",
                                                        minecraft
                                                                .player
                                                                .getEyePosition()
                                                                .distanceTo(planx.aim)));
                                String string12 = String.valueOf(string20);
                                String string11 = String.valueOf(string19);
                                String string10 = String.valueOf(string16);
                                this.debug(
                                        minecraft,
                                        "stall detail: aimErr="
                                                + string10
                                                + " ray="
                                                + string11
                                                + " want="
                                                + string12
                                                + " aimDist="
                                                + string13);
                            }

                            this.black(planx.type, planx.id, l + (bl3 ? 700L : 1200L));
                            if (this.dbg) {
                                String string17 = String.valueOf(planx.type);
                                String string15 = String.valueOf(bl3 ? " (aimed but could not act)" : " (never got aimed)");
                                String string14 = String.valueOf(string17);
                                this.debug(minecraft, "stalled on " + string14 + string15 + " - skipping");
                            }

                            this.setPlan(null, l);
                        } else {
                            boolean bl4 = this.act(minecraft, planx, l);
                            if (bl4
                                    && planx.type == CrystalAura.PlanType.BREAK
                                    && this.cfg.fastCycle) {
                                this.followUpPlace(minecraft, l);
                            } else if (bl4
                                    && planx.type == CrystalAura.PlanType.BREAK
                                    && this.cfg.actionsPerTick >= 2) {
                                CrystalAura.Plan plan1 = this.computePlan(minecraft, l);
                                this.setPlan(plan1, l);
                                if (plan1 != null) {
                                    this.lastPlanAt = l;
                                    if (plan1.type != CrystalAura.PlanType.BREAK
                                            && this.aimHitsPlan(minecraft, plan1)) {
                                        this.act(minecraft, plan1, l);
                                    }
                                }
                            }

                            this.prepare(minecraft, this.plan, l);
                        }
                    } else {
                        this.planSince = l;
                        this.prepare(minecraft, this.plan, l);
                    }
                }
            }
        } else {
            this.setPlan(null, l);
            this.handleSwapBack(minecraft, l);
        }
    }

    private void breakOnArrival(Minecraft minecraft, long l) {
        CrystalAura.Plan planx = this.plan;
        if (planx != null
                && planx.type == CrystalAura.PlanType.BREAK
                && this.rotating
                && this.breakTick != this.actTick()) {
            if (AimAssist.hasSilentRotation()
                    && !(Math.abs(Mth.wrapDegrees(AimAssist.getSilentServerYaw() - this.curYaw))
                            > 0.05F)
                    && !(Math.abs(AimAssist.getSilentServerPitch() - this.curPitch) > 0.05F)) {
                if (l >= this.suspendUntil) {
                    if (minecraft.gui.screen() == null || !this.cfg.pauseInventory) {
                        float f = this.sentYaw;
                        float g = this.sentPitch;
                        this.sentYaw = AimAssist.getSilentServerYaw();
                        this.sentPitch = AimAssist.getSilentServerPitch();

                        try {
                            if (this.aimHitsPlan(minecraft, planx)
                                    && this.doBreak(minecraft, planx, l)) {
                                if (this.dbg) {
                                    String string = String.valueOf(planx.id);
                                    this.debug(minecraft, "break on arrival id=" + string);
                                }

                                this.lastPlanAt = l;
                            }
                        } finally {
                            this.sentYaw = f;
                            this.sentPitch = g;
                        }
                    }
                }
            }
        }
    }

    private void settleObsidian(Minecraft minecraft, long l) {
        long m = this.obsVerdict;
        BlockPos blockPos = this.unconfirmedObs;
        if (m != 0L && blockPos != null) {
            this.obsVerdict = 0L;
            if (m >> 1 == blockPos.asLong()) {
                if ((m & 1L) == 1L) {
                    if (l < this.unconfirmedUntil) {
                        this.unconfirmedUntil =
                                Math.min(this.unconfirmedUntil, l + this.cfg.obsConfirmMs);
                    }

                    if (blockPos.equals(this.pendingObsidian)) {
                        this.pendingUntil = 0L;
                    }

                    if (this.cfg.obsConfirmMs <= 0L) {
                        this.unconfirmedObs = null;
                    }

                    if (this.dbg) {
                        String string = String.valueOf(blockPos.toShortString());
                        this.debug(minecraft, "obsidian confirmed " + string);
                    }
                } else {
                    this.unconfirmedObs = null;
                    if (blockPos.equals(this.pendingObsidian)) {
                        this.pendingObsidian = null;
                    }

                    if (this.dbg) {
                        String string1 = String.valueOf(blockPos.toShortString());
                        this.debug(minecraft, "obsidian not there yet at " + string1);
                    }
                }
            }
        }
    }

    private void checkUnconfirmed(Minecraft minecraft, long l) {
        if (!this.unconfirmedPlaces.isEmpty()) {
            long m = this.flightMs() + 100L;
            Iterator<Map.Entry<BlockPos, Long>> iterator = this.unconfirmedPlaces.entrySet().iterator();

            while (iterator.hasNext()) {
                Map.Entry<BlockPos, Long> entry = iterator.next();
                if (l - (Long) entry.getValue() > m) {
                    BlockPos blockPos = (BlockPos) entry.getKey();
                    iterator.remove();
                    this.black(CrystalAura.PlanType.CRYSTAL, blockPos.asLong(), l + 1500L);
                    if (blockPos.equals(this.stickyBase)) {
                        this.stickyBase = null;
                    }

                    if (this.dbg) {
                        String string = String.valueOf(blockPos.toShortString());
                        this.debug(minecraft, "crystal on " + string + " never spawned - avoiding that spot");
                    }
                }
            }
        }
    }

    private boolean isPlayerMining(Minecraft minecraft) {
        try {
            return minecraft.gameMode != null && minecraft.gameMode.isDestroying();
        } catch (Throwable throwable) {
            return false;
        }
    }

    private void evaluateEffect(Minecraft minecraft, long l) {
        if (this.checkTarget != null) {
            if (l - this.checkAt >= this.waitMs + 350L) {
                LivingEntity livingEntity = this.checkTarget;
                this.checkTarget = null;
                if (livingEntity.isAlive() && !livingEntity.isRemoved()) {
                    float f = livingEntity.getHealth() + livingEntity.getAbsorptionAmount();
                    float g = this.checkHealth - f;
                    if (!this.cfg.pauseIneffective
                            || !(g < Math.min(this.checkEst * 0.25F, 2.0F))) {
                        this.noEffect = 0;
                    } else if (++this.noEffect >= 5) {
                        this.suspendUntil = l + 1500L;
                        this.noEffect = 0;
                        if (this.dbg) {
                            this.debug(minecraft, "explosions are not hurting the target - pausing");
                        }
                    }
                } else {
                    this.noEffect = 0;
                }
            }
        }
    }

    private void setPlan(CrystalAura.Plan plan, long l) {
        if (plan == null) {
            this.plan = null;
        } else {
            boolean bl = this.plan == null && l - this.lastPlanAt > 80L;
            if (bl) {
                this.engagedSince = l;
            }

            this.releaseAim = false;
            this.stickyBase =
                    plan.type == CrystalAura.PlanType.BREAK && plan.crystal != null
                            ? plan.crystal.blockPosition().below()
                            : plan.pos;
            if (this.planType != plan.type || this.planId != plan.id) {
                this.planType = plan.type;
                this.planId = plan.id;
                this.planSince = l;
            }

            this.plan = plan;
            if (!plan.waiting) {
                this.usualScore =
                        this.dryTicks >= 3
                                ? plan.score
                                : this.usualScore * 0.88F + plan.score * 0.12F;
                this.usualDmg =
                        this.dryTicks >= 3
                                ? plan.targetDmg
                                : this.usualDmg * 0.88F + plan.targetDmg * 0.12F;
            }
        }
    }

    private void prune(long l) {
        if (!this.brokenIds.isEmpty()) {
            long m = Math.max(300L, this.waitMs + 100L);
            this.brokenIds.values().removeIf(long1 -> l - long1 > m);
        }

        if (!this.recentPlaces.isEmpty()) {
            long n = this.flightMs();
            this.recentPlaces.values().removeIf(long1 -> l - long1 > n);
        }

        for (Map<?, Long> map : this.blacklist) {
            if (!map.isEmpty()) {
                map.values().removeIf(long1 -> long1 < l);
            }
        }

        if (this.pendingObsidian != null && l > this.pendingUntil) {
            this.pendingObsidian = null;
        }

        if (!this.swungIds.isEmpty()) {
            this.swungIds.values().removeIf(long1 -> l - long1 > 2000L);
        }

        if (!this.hurtAt.isEmpty()) {
            this.hurtAt.values().removeIf(long1 -> l - long1 > 2000L);
        }

        if (!this.wins.isEmpty()) {
            this.wins.values().removeIf(win -> l - win.at > 3000L);
        }
    }

    private boolean isBlack(CrystalAura.PlanType planType, long l) {
        return this.blacklist[planType.ordinal()].containsKey(l);
    }

    private void black(CrystalAura.PlanType planType, long l, long m) {
        this.blacklist[planType.ordinal()].put(l, m);
    }

    private CrystalAura.Plan computePlan(Minecraft minecraft, long l) {
        LocalPlayer localPlayer = minecraft.player;
        Vec3 vec3 = localPlayer.getEyePosition();
        List<LivingEntity> list = this.pickTargets(minecraft);
        if (list.isEmpty()) {
            this.loseTarget();
            return null;
        }

        for (int i = 0; i < list.size(); i++) {
            TargetMotion.track((LivingEntity) list.get(i));
        }

        AABB aABB = localPlayer.getBoundingBox().inflate(this.cfg.breakRange + 1.0);
        List<EndCrystal> list1 = minecraft.level.getEntitiesOfClass(EndCrystal.class, aABB, Entity::isAlive);
        if (!this.seenCrystals.isEmpty()) {
            for (var entry : this.seenCrystals.entrySet()) {
                boolean bl = false;

                for (int j = 0; j < list1.size(); j++) {
                    if (((EndCrystal) list1.get(j)).getId() == (Integer) entry.getKey()) {
                        bl = true;
                        break;
                    }
                }

                if (!bl) {
                    this.noteExplosion((Vec3) entry.getValue(), l);
                }
            }

            this.seenCrystals.clear();
        }

        for (int k = 0; k < list1.size(); k++) {
            this.seenCrystals.put(
                    ((EndCrystal) list1.get(k)).getId(), ((EndCrystal) list1.get(k)).position());
        }

        CrystalAura.Plan planx = null;
        this.foes = list;

        for (int m = 0; m < list.size(); m++) {
            CrystalAura.Plan plan1 =
                    this.planFor(minecraft, l, (LivingEntity) list.get(m), list1, vec3);
            if (plan1 != null) {
                if (planx == null
                        || this.soon(plan1, l)
                                > this.soon(planx, l)
                                        + (plan1.target == this.lastScanTarget ? 0.0F : 1.0F)) {
                    planx = plan1;
                }

                if (planx.lethal) {
                    break;
                }
            }
        }

        if (planx == null) {
            this.loseTarget();
            return null;
        } else {
            this.totemAggro = this.recentlyPopped(planx.target, l);
            this.lastScanTarget = planx.target;
            return planx;
        }
    }

    private float soon(CrystalAura.Plan plan, long l) {
        if (plan.score <= 0.0F) {
            return plan.score;
        }

        double d =
                plan.type == CrystalAura.PlanType.BREAK
                        ? 1.0
                        : (plan.type == CrystalAura.PlanType.CRYSTAL
                                ? 2.0 + this.lagTicks
                                : 3.0 + this.lagTicks);
        return (float)
                (plan.score
                        * (d + 3.0)
                        / (Math.max(d, this.readyIn(plan.target, l) / 50.0) + 3.0));
    }

    private CrystalAura.Plan planFor(
            Minecraft minecraft, long l, LivingEntity livingEntity, List<EndCrystal> list, Vec3 vec3) {
        LocalPlayer localPlayer = minecraft.player;
        this.totemAggro = this.recentlyPopped(livingEntity, l);
        if (this.cfg.onlyBreakingSurround && !this.isSurrounded(minecraft, livingEntity)) {
            return null;
        }

        float f = this.cfg.breakRange;
        float g = this.leastDamage(minecraft, livingEntity);
        float h = this.cfg.maxSelf;
        boolean bl = this.cfg.antiSuicide;
        float i = this.cfg.margin;
        float j = this.effectiveHealth(livingEntity);
        float k = this.effectiveHealth(localPlayer);
        float m = livingEntity.getHealth() + livingEntity.getAbsorptionAmount();
        List<Entity> list1 =
                minecraft.level.getEntities(
                        (Entity) null,
                        livingEntity
                                .getBoundingBox()
                                .inflate(this.cfg.scanRadius + 3.0, 7.0, this.cfg.scanRadius + 3.0),
                        LIVE);
        CrystalAura.Plan planx = null;
        float n = -Float.MAX_VALUE;

        for (int o = 0; o < list.size(); o++) {
            EndCrystal endCrystal = (EndCrystal) list.get(o);
            if (!this.brokenIds.containsKey(endCrystal.getId())
                    && !this.isBlack(CrystalAura.PlanType.BREAK, endCrystal.getId())) {
                AABB aABB = endCrystal.getBoundingBox();
                Vec3 vec31 = closestPoint(aABB, vec3);
                if (!(vec3.distanceToSqr(vec31) > (double) f * f)) {
                    Vec3 vec32 = endCrystal.position();
                    float p = this.targetDamage(minecraft, vec32, livingEntity, this.hitTicks());
                    if (!(p <= 0.0F)) {
                        float q = this.damageAt(minecraft, vec32, localPlayer, true);
                        boolean bl1 = this.sticky(endCrystal.blockPosition().below());
                        float r =
                                this.coverGain(
                                        minecraft, vec32, livingEntity, m, j, p, this.hitTicks());
                        if (this.valid(r > 0.0F ? Math.max(p, g) : p, q, j, k, g, h, bl, i, bl1)
                                && !this.hurtsFriend(minecraft, vec32)
                                && (!(r <= 0.0F)
                                        || this.passesFactorCheck(p, vec32, livingEntity))) {
                            BlockPos blockPos = endCrystal.blockPosition().below();
                            Vec3 vec33 = this.breakAim(minecraft, vec3, aABB, blockPos, null);
                            if (vec33 == null) {
                                if (!this.cfg.breakThroughWalls) {
                                    continue;
                                }

                                vec33 = aABB.getCenter();
                                Vec3 vec34 = aABB.clip(vec3, vec33).orElse(vec31);
                                if (vec3.distanceToSqr(vec34)
                                        > (double) this.cfg.wallRange * this.cfg.wallRange) {
                                    continue;
                                }
                            }

                            float ba = Math.min(p + r, m + 1.0F) - q * this.selfWeight();
                            if (ba > n) {
                                n = ba;
                                CrystalAura.Plan plan1 = new CrystalAura.Plan();
                                plan1.type = CrystalAura.PlanType.BREAK;
                                plan1.id = endCrystal.getId();
                                plan1.crystal = endCrystal;
                                plan1.target = livingEntity;
                                plan1.aim = vec33;
                                plan1.targetDmg = p;
                                plan1.selfDmg = q;
                                plan1.score = ba;
                                plan1.lethal = p >= m;
                                plan1.tight =
                                        vec3.distanceToSqr(aABB.getCenter()) > 9.0
                                                || !this.lineClear(
                                                        minecraft, vec3, aABB.getCenter());
                                planx = plan1;
                            }
                        }
                    }
                }
            }
        }

        if (planx != null && planx.lethal) {
            return planx;
        }

        if (localPlayer.distanceTo(livingEntity) > this.cfg.placeRange + this.spotDist() + 1.0) {
            return planx;
        }

        if (!this.crystalInFlight(l)) {
            boolean bl2 = this.canUse(minecraft, Items.END_CRYSTAL);
            boolean bl3 = this.cfg.placeObs && this.canUse(minecraft, Items.OBSIDIAN);
            if (!bl2) {
                return planx;
            }

            CrystalAura.Scan scan = new CrystalAura.Scan();
            scan.target = livingEntity;
            scan.eyes = vec3;
            int v = this.crystalTicks();
            int w = this.freshTicks();
            scan.room = shoveRoom(livingEntity);
            scan.spare = this.readyIn(livingEntity, l) / 50.0 - this.lag() * 2 - 2.0;
            scan.from = TargetMotion.at(livingEntity, 0.0);
            scan.atCrystal = TargetMotion.at(livingEntity, v);
            scan.atFresh = TargetMotion.at(livingEntity, w);
            scan.tpos =
                    TargetMotion.airborne(livingEntity)
                            ? scan.atCrystal
                            : scan.from.add(scan.atCrystal).scale(0.5);
            int x = this.arriveTicks();
            scan.placeBoxes[0] = TargetMotion.box(livingEntity, x).deflate(0.05);
            scan.placeBoxes[1] = TargetMotion.box(livingEntity, x + 1).deflate(0.05);
            scan.nowBox = TargetMotion.box(livingEntity, 0.0);
            scan.freshBoxes[0] = scan.placeBoxes[0];
            scan.freshBoxes[1] = TargetMotion.box(livingEntity, x + 2).deflate(0.05);
            double d = this.cfg.placeRange - 0.15;
            scan.reach = (float) d;
            scan.reachSqr = (d + 1.0) * (d + 1.0);
            scan.breakSqr = (double) f * f;
            scan.tHealth = j;
            scan.realHealth = livingEntity.getHealth() + livingEntity.getAbsorptionAmount();
            scan.myHp = k;
            scan.minDmg = g;
            scan.maxSelf = h;
            scan.margin = i;
            scan.antiSuicide = bl;
            scan.haveObsidian = bl3;
            scan.obsidianBusy = this.pendingObsidian != null && l <= this.pendingUntil;
            scan.inFlight = this.crystalInFlight(l);
            scan.now = l;
            scan.ents = list1;
            this.buildEntityGrid(list1);
            int y = Mth.floor(Math.min(scan.from.y, scan.atCrystal.y)) - 3;
            int z =
                    Mth.floor(Math.max(scan.from.y, scan.atCrystal.y))
                            + (this.cfg.scanRadius > 3 ? 1 : 0);
            z = Math.min(z, y + 7);
            BlockPos blockPos1 = BlockPos.containing(scan.tpos);
            this.buildBlockCache(minecraft.level, blockPos1, this.cfg.scanRadius, y - 1, z + 1);
            ArrayList<CrystalAura.Cand> arrayList = new ArrayList<>();
            ArrayList<CrystalAura.Cand> arrayList1 = new ArrayList<>();
            MutableBlockPos mutableBlockPos = new MutableBlockPos();

            for (int s = -this.cfg.scanRadius; s <= this.cfg.scanRadius; s++) {
                for (int t = -this.cfg.scanRadius; t <= this.cfg.scanRadius; t++) {
                    for (int u = y; u <= z; u++) {
                        mutableBlockPos.set(blockPos1.getX() + s, u, blockPos1.getZ() + t);
                        CrystalAura.Cand cand = this.makeCand(minecraft, mutableBlockPos, scan);
                        if (cand != null) {
                            (cand.fresh ? arrayList1 : arrayList).add(cand);
                        }
                    }
                }
            }

            this.lastScanTick = this.tick;
            this.lastScanTargetPos = scan.tpos;
            this.lastScanEyes = vec3;
            CrystalAura.Cand cand1 = this.evaluate(minecraft, arrayList, scan);
            if (cand1 == null && scan.obsidianBusy) {
                return planx != null ? planx : this.waitForObsidian(livingEntity, l);
            }

            if (cand1 == null) {
                cand1 = this.evaluate(minecraft, arrayList1, scan);
            } else if (!arrayList1.isEmpty() && cand1.t < scan.realHealth) {
                CrystalAura.Cand cand2 = this.evaluate(minecraft, arrayList1, scan);
                if (cand2 != null
                        && (cand2.t >= scan.realHealth || cand2.score > cand1.score + 3.0F)) {
                    cand1 = cand2;
                }
            }

            if (cand1 == null) {
                return planx;
            }

            this.settleAim(minecraft, cand1, vec3, scan.reach);
            if (planx != null
                    && (!this.immuneHold(minecraft, planx, l) || cand1.score <= planx.score + 4.0F)
                    && cand1.t < m) {
                return planx;
            }

            CrystalAura.Plan plan3 = new CrystalAura.Plan();
            plan3.type =
                    cand1.fresh
                            ? CrystalAura.PlanType.OBSIDIAN
                            : (cand1.clear
                                    ? CrystalAura.PlanType.CLEAR
                                    : CrystalAura.PlanType.CRYSTAL);
            plan3.tight = cand1.tight;
            plan3.id = cand1.id;
            plan3.pos = cand1.base;
            plan3.clickPos = cand1.clickPos;
            plan3.face = cand1.face;
            plan3.aim = cand1.aim;
            plan3.target = livingEntity;
            plan3.targetDmg = cand1.t;
            plan3.selfDmg = cand1.s;
            plan3.score = cand1.score;
            plan3.lethal = cand1.t >= m;
            return plan3;
        } else {
            if (planx != null) {
                return planx;
            }

            CrystalAura.Plan plan2 = this.plan;
            return plan2 != null
                            && plan2.type == CrystalAura.PlanType.CRYSTAL
                            && plan2.target == livingEntity
                    ? plan2
                    : null;
        }
    }

    private void settleAim(Minecraft minecraft, CrystalAura.Cand cand, Vec3 vec3, float f) {
        if (!this.cfg.throughWalls) {
            BlockPos blockPos =
                    cand.clear
                            ? cand.base.above()
                            : (cand.fresh && coversCell(this.cachedState(cand.base))
                                    ? cand.base
                                    : null);
            boolean[] bl = new boolean[25];
            int i = 0;

            for (int j = 0; j < 25; j++) {
                Vec3 vec31 =
                        facePoint(cand.clickPos, cand.face, (j / 5 - 2) * 0.22, (j % 5 - 2) * 0.22);
                bl[j] =
                        vec3.distanceToSqr(vec31) <= (double) f * f
                                && this.visibleFace(
                                        minecraft, vec3, cand.clickPos, cand.face, vec31, blockPos);
                if (bl[j]) {
                    i++;
                }
            }

            if (i == 25) {
                cand.tight = false;
            } else {
                cand.tight = true;
                double d = -1.0;

                for (int k = 0; k < 25; k++) {
                    if (bl[k]) {
                        int l = k / 5;
                        int m = k % 5;
                        int n = 0;

                        for (int o = -1; o <= 1; o++) {
                            for (int p = -1; p <= 1; p++) {
                                int q = l + o;
                                int r = m + p;
                                if (q >= 0 && r >= 0 && q <= 4 && r <= 4 && bl[q * 5 + r]) {
                                    n++;
                                }
                            }
                        }

                        double e = n - 0.1 * (Math.abs(l - 2) + Math.abs(m - 2));
                        if (e > d) {
                            d = e;
                            cand.aim =
                                    facePoint(
                                            cand.clickPos,
                                            cand.face,
                                            (l - 2) * 0.22,
                                            (m - 2) * 0.22);
                        }
                    }
                }
            }
        }
    }

    private CrystalAura.Plan waitForObsidian(LivingEntity livingEntity, long l) {
        BlockPos blockPos = this.pendingObsidian;
        if (blockPos == null) {
            return null;
        }

        CrystalAura.Plan planx = new CrystalAura.Plan();
        planx.type = CrystalAura.PlanType.CRYSTAL;
        planx.id = blockPos.asLong();
        planx.pos = blockPos;
        planx.clickPos = blockPos;
        planx.face = Direction.UP;
        planx.aim = facePoint(blockPos, Direction.UP, 0.0, 0.0);
        planx.target = livingEntity;
        planx.waiting = true;
        return planx;
    }

    private int lag() {
        return this.cfg.pingComp ? (int) Math.round(this.lagTicks) : 0;
    }

    private int arriveTicks() {
        return this.lag() + 1;
    }

    private int hitTicks() {
        return this.cfg.predictTicks > 0 ? this.cfg.predictTicks : this.lag() + 1;
    }

    private int crystalTicks() {
        return this.cfg.predictTicks > 0 ? this.cfg.predictTicks : this.lag() * 2 + 2;
    }

    private int freshTicks() {
        return this.cfg.predictTicks > 0 ? this.cfg.predictTicks : this.lag() * 2 + 3;
    }

    private boolean clearable(BlockState blockState) {
        if (!this.cfg.clearFire || blockState.isAir() || !blockState.getFluidState().isEmpty()) {
            return false;
        } else {
            return blockState.is(BlockTags.FIRE)
                    ? true
                    : blockState.canBeReplaced()
                            && blockState.getBlock().defaultDestroyTime() == 0.0F;
        }
    }

    private static boolean coversCell(BlockState blockState) {
        return !blockState.isAir()
                && blockState.canBeReplaced()
                && !(blockState.getBlock() instanceof LiquidBlock);
    }

    private static boolean placesAt(
            Minecraft minecraft, BlockHitResult blockHitResult, BlockPos blockPos) {
        BlockPos blockPos1 = blockHitResult.getBlockPos();
        return blockPos1.equals(blockPos)
                ? coversCell(minecraft.level.getBlockState(blockPos1))
                : blockPos1.relative(blockHitResult.getDirection()).equals(blockPos)
                        && !minecraft.level.getBlockState(blockPos1).canBeReplaced();
    }

    private static boolean hitsAny(AABB[] aABBs, AABB aABB) {
        for (AABB aABB1 : aABBs) {
            if (aABB1 != null && aABB1.intersects(aABB)) {
                return true;
            }
        }

        return false;
    }

    private float leastDamage(Minecraft minecraft, LivingEntity livingEntity) {
        if (this.cfg.facePlaceHealth > 0.0F
                && this.effectiveHealth(livingEntity) <= this.cfg.facePlaceHealth) {
            return Math.min(this.cfg.minDmg, 1.0F);
        } else {
            return this.isSurrounded(minecraft, livingEntity)
                    ? this.cfg.minDmg * 0.6F
                    : this.cfg.minDmg;
        }
    }

    private boolean isSurrounded(Minecraft minecraft, LivingEntity livingEntity) {
        BlockPos blockPos = livingEntity.blockPosition();

        for (Direction direction : Plane.HORIZONTAL) {
            BlockState blockState = minecraft.level.getBlockState(blockPos.relative(direction));
            if (!blockState.isSolid()) {
                return false;
            }
        }

        return true;
    }

    private boolean passesFactorCheck(float f, Vec3 vec3, LivingEntity livingEntity) {
        if (this.cfg.minDmgFactor <= 0.0F) {
            return true;
        }

        float g = this.rawDamage(vec3.x, vec3.y, vec3.z, livingEntity);
        return g <= 0.0F ? true : f >= g * this.cfg.minDmgFactor;
    }

    private float selfWeight() {
        float f = this.cfg.minimizeSelfDmg ? 2.5F : 0.5F;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return f;
        }

        float g = Nums.clamp(1.0F - this.effectiveHealth(minecraft.player) / 20.0F, 0.0F, 1.0F);
        return f * (1.0F + 2.0F * g);
    }

    private boolean recentlyPopped(LivingEntity livingEntity, long l) {
        return this.cfg.antiTotem
                && livingEntity != null
                && livingEntity.getId() == this.popTargetId
                && l - this.lastPopAt <= 700L;
    }

    private CrystalAura.Cand makeCand(
            Minecraft minecraft, BlockPos blockPos, CrystalAura.Scan scan) {
        double d = blockPos.getX() + 0.5;
        double e = blockPos.getY() + 1.0;
        double f = blockPos.getZ() + 0.5;
        if (scan.eyes.distanceToSqr(d, e - 0.5, f) > scan.reachSqr) {
            this.why(0);
            return null;
        }

        double g = scan.eyes.x - Nums.clamp(scan.eyes.x, d - 1.0, d + 1.0);
        double h = scan.eyes.y - Nums.clamp(scan.eyes.y, e, e + 2.0);
        double i = scan.eyes.z - Nums.clamp(scan.eyes.z, f - 1.0, f + 1.0);
        if (g * g + h * h + i * i > scan.breakSqr) {
            this.why(0);
            return null;
        }

        double j = this.spotDist();
        if (scan.tpos.distanceToSqr(d, e, f) > j * j) {
            this.why(1);
            return null;
        }

        BlockState blockState = this.cachedState(blockPos);
        boolean bl = this.isBase(blockState);
        boolean bl1 = !bl && (blockState.isAir() || blockState.canBeReplaced());
        if (!bl && !bl1) {
            this.why(3);
            return null;
        }

        boolean bl2 = this.sticky(blockPos);
        float k =
                this.reduce(
                        Minecraft.getInstance(),
                        scan.target,
                        Math.max(
                                rawFrom(scan.from, d, e, f),
                                rawFrom(bl1 ? scan.atFresh : scan.atCrystal, d, e, f)),
                        false);
        if (k < Math.min(scan.minDmg - (bl2 ? 0.75F : 0.0F), scan.tHealth)) {
            this.why(2);
            return null;
        }

        if (!bl1 || scan.haveObsidian && !scan.obsidianBusy) {
            if (scan.inFlight) {
                this.why(7);
                return null;
            }

            long l = blockPos.asLong();
            BlockState blockState1 =
                    this.cachedState(blockPos.getX(), blockPos.getY() + 1, blockPos.getZ());
            boolean bl3 = !blockState1.isAir();
            if (!bl3 || !bl1 && this.clearable(blockState1)) {
                if (this.isBlack(
                        bl1
                                ? CrystalAura.PlanType.OBSIDIAN
                                : (bl3 ? CrystalAura.PlanType.CLEAR : CrystalAura.PlanType.CRYSTAL),
                        l)) {
                    this.why(6);
                    return null;
                } else if (bl
                        && this.unconfirmedObs != null
                        && scan.now < this.unconfirmedUntil
                        && this.unconfirmedObs.equals(blockPos)) {
                    this.why(7);
                    return null;
                } else if (bl
                        && this.lastCrystalBase != null
                        && blockPos.equals(this.lastCrystalBase)
                        && scan.now - this.lastCrystalAt < this.waitMs) {
                    this.why(8);
                    return null;
                } else if (this.crystalSpotBlockedFast(minecraft, blockPos, scan.now)) {
                    this.why(10);
                    return null;
                } else if (bl1 && this.blockedByEntityFast(minecraft, blockPos)) {
                    this.why(11);
                    return null;
                } else if (bl1
                        && scan.nowBox.intersects(
                                blockPos.getX(),
                                blockPos.getY(),
                                blockPos.getZ(),
                                blockPos.getX() + 1.0,
                                blockPos.getY() + 1.0,
                                blockPos.getZ() + 1.0)) {
                    this.why(11);
                    return null;
                } else {
                    AABB aABB =
                            new AABB(
                                    blockPos.getX(),
                                    blockPos.getY() + (bl1 ? 0.0 : 1.0),
                                    blockPos.getZ(),
                                    blockPos.getX() + 1.0,
                                    blockPos.getY() + 3.0,
                                    blockPos.getZ() + 1.0);
                    if (hitsAny(bl1 ? scan.freshBoxes : scan.placeBoxes, aABB)) {
                        this.why(10);
                        return null;
                    } else {
                        CrystalAura.Cand cand = new CrystalAura.Cand();
                        cand.base = blockPos.immutable();
                        cand.fresh = bl1;
                        cand.clear = bl3;
                        cand.id = l;
                        cand.ub = k;
                        cand.sortKey = k + (bl2 ? 1000.0F : 0.0F);
                        cand.bound = k + (bl2 ? 1.0F : 0.0F) + scan.room * 1.5F;
                        return cand;
                    }
                }
            } else {
                this.why(9);
                return null;
            }
        } else {
            this.why(5);
            return null;
        }
    }

    private CrystalAura.Cand evaluate(Minecraft minecraft, List<CrystalAura.Cand> list, CrystalAura.Scan scan) {
        if (list.isEmpty()) {
            return null;
        }

        list.sort(BY_BOUND);
        float f = this.rotating ? this.curYaw : minecraft.player.getYRot();
        float g = this.rotating ? this.curPitch : minecraft.player.getXRot();
        Vec3 vec3 = scan.eyes;
        CrystalAura.Cand cand = null;
        int i = 0;
        int j = 0;

        for (int k = 0; k < list.size(); k++) {
            CrystalAura.Cand cand1 = (CrystalAura.Cand) list.get(k);
            if (cand != null && cand1.bound <= cand.score
                    || i >= this.cfg.evalLimit
                    || j >= Math.max(40, this.cfg.evalLimit * 3)) {
                break;
            }

            j++;
            if (!this.pickFace(minecraft, cand1, vec3, scan.reach, scan.target, f, g)) {
                this.why(12);
            } else {
                float[] h = angles(vec3, cand1.aim);
                cand1.yawTurn = Math.abs(Mth.wrapDegrees(h[0] - f));
                cand1.turn = cand1.yawTurn + Math.abs(h[1] - g) * 0.5F;
                i++;
                Vec3 vec31 =
                        new Vec3(
                                cand1.base.getX() + 0.5,
                                cand1.base.getY() + 1.0,
                                cand1.base.getZ() + 0.5);
                this.hypoBox = cand1.fresh ? new AABB(cand1.base).deflate(0.001) : null;

                float l;
                float m;
                try {
                    l =
                            this.targetDamage(
                                    minecraft,
                                    vec31,
                                    scan.target,
                                    cand1.fresh ? this.freshTicks() : this.crystalTicks());
                    boolean bl = this.sticky(cand1.base);
                    cand1.pull = pull(cand1.base, scan);
                    cand1.opens =
                            this.coverGain(
                                    minecraft,
                                    vec31,
                                    scan.target,
                                    scan.realHealth,
                                    scan.tHealth,
                                    l,
                                    cand1.fresh ? this.freshTicks() : this.crystalTicks());
                    float n = l + cand1.opens;
                    if (l < Math.min(scan.minDmg - (bl ? 0.75F : 0.0F), scan.tHealth)
                            && cand1.opens <= 0.0F) {
                        this.why(13);
                        if (this.dbg) {
                            this.weakest = Math.max(this.weakest, l);
                        }
                        continue;
                    }

                    if (cand1.opens <= 0.0F && !this.passesFactorCheck(l, vec31, scan.target)) {
                        this.why(14);
                        continue;
                    }

                    if (cand != null
                            && Math.min(n, scan.realHealth + 1.0F)
                                            + cand1.pull
                                            - turnCost(cand1, scan, l)
                                            + (bl ? 1.0F : 0.0F)
                                            - (cand1.yawTurn > 110.0F ? 1000.0F : 0.0F)
                                    <= cand.score) {
                        this.why(17);
                        continue;
                    }

                    m = this.damageAt(minecraft, vec31, minecraft.player, true);
                    if (!this.valid(
                            cand1.opens > 0.0F ? Math.max(l, scan.minDmg) : l,
                            m,
                            scan.tHealth,
                            scan.myHp,
                            scan.minDmg,
                            scan.maxSelf,
                            scan.antiSuicide,
                            scan.margin,
                            bl)) {
                        this.why(15);
                        continue;
                    }

                    if (!this.breakable(minecraft, vec3, cand1.base, cand1.fresh)) {
                        this.why(9);
                        continue;
                    }

                    if (this.hurtsFriend(minecraft, vec31)) {
                        this.why(16);
                        continue;
                    }
                } finally {
                    this.hypoBox = null;
                }

                cand1.t = l;
                cand1.s = m;
                cand1.score =
                        Math.min(l + cand1.opens, scan.realHealth + 1.0F)
                                + cand1.pull
                                - m * this.selfWeight()
                                - turnCost(cand1, scan, l)
                                + (this.sticky(cand1.base) ? 1.0F : 0.0F)
                                - (cand1.clear ? 1.0F : 0.0F)
                                - (cand1.yawTurn > 110.0F ? 1000.0F : 0.0F);
                if (cand == null || cand1.score > cand.score) {
                    cand = cand1;
                }
            }
        }

        return cand;
    }

    private static float turnCost(CrystalAura.Cand cand, CrystalAura.Scan scan, float f) {
        double d =
                Math.max(
                        0.0,
                        cand.turn / 35.0F + (cand.fresh ? 2.0 : 0.0) - Math.max(0.0, scan.spare));
        return cand.turn * 0.012F + (float) d * 0.075F * Math.min(f, scan.realHealth);
    }

    private void loseTarget() {
        this.stickyBase = null;
        this.planType = null;
        this.planId = Long.MIN_VALUE;
        this.releaseAim = true;
    }

    private boolean sticky(BlockPos blockPos) {
        return this.stickyBase != null && this.stickyBase.equals(blockPos);
    }

    private boolean valid(
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            boolean bl,
            float l,
            boolean bl1) {
        float m = h;
        if (bl1) {
            j -= 0.75F;
        } else {
            h += 1.5F;
            k -= 1.5F;
            l += 1.5F;
        }

        boolean bl2 = f >= m;
        boolean bl3 = this.cfg.facePlaceHealth > 0.0F && m <= this.cfg.facePlaceHealth;
        if (!bl2 && !bl3 && f < j) {
            return false;
        } else if (this.cfg.overrideSelfDmg && bl2) {
            return true;
        } else if (bl && g >= i - l) {
            return false;
        } else if (bl2) {
            return true;
        } else {
            return g > f * 0.7F && g * Math.max(m, 1.0F) > f * Math.max(i, 1.0F)
                    ? false
                    : g <= k || this.cfg.antiTotem && this.totemAggro;
        }
    }

    private List<LivingEntity> pickTargets(Minecraft minecraft) {
        float f = this.cfg.targetRange;
        ArrayList<LivingEntity> arrayList = new ArrayList<>();
        Targets.collect(
                minecraft,
                f,
                livingEntity1 ->
                        !AimAssist.isSelfLike(livingEntity1)
                                && livingEntity1.isAlive()
                                && !livingEntity1.isSpectator()
                                && !(livingEntity1 instanceof Player player && player.isCreative())
                                && minecraft.player.distanceTo(livingEntity1) <= f
                                && (!this.cfg.ignoreNaked || !this.isNaked(livingEntity1)),
                arrayList);
        if (arrayList.isEmpty()) {
            return arrayList;
        }

        LivingEntity livingEntity =
                switch (this.cfg.targetSort) {
                    case "Health" -> {
                        arrayList.sort(
                                Comparator.comparingDouble(
                                        livingEntity1 ->
                                                livingEntity1.getHealth()
                                                        + livingEntity1.getAbsorptionAmount()));
                        yield (LivingEntity) arrayList.get(0);
                    }
                    case "Distance" -> {
                        arrayList.sort(
                                Comparator.comparingDouble(
                                        livingEntity1 ->
                                                minecraft.player.distanceToSqr(livingEntity1)));
                        yield (LivingEntity) arrayList.get(0);
                    }
                    default -> Targets.getTarget(arrayList, minecraft.player);
                };
        ArrayList<LivingEntity> arrayList1 = new ArrayList<>(3);
        if (livingEntity != null) {
            arrayList1.add(livingEntity);
        }

        arrayList.sort(
                Comparator.comparingDouble(
                        livingEntity1 -> minecraft.player.distanceToSqr(livingEntity1)));

        for (int i = 0; i < arrayList.size() && arrayList1.size() < 3; i++) {
            if (arrayList.get(i) != livingEntity) {
                arrayList1.add((LivingEntity) arrayList.get(i));
            }
        }

        return arrayList1;
    }

    private boolean isNaked(LivingEntity livingEntity) {
        for (EquipmentSlot equipmentSlot : ARMOR_SLOTS) {
            if (!livingEntity.getItemBySlot(equipmentSlot).isEmpty()) {
                return false;
            }
        }

        return true;
    }

    private boolean brokenCrystalOn(Minecraft minecraft, BlockPos blockPos) {
        if (this.brokenIds.isEmpty()) {
            return false;
        }

        AABB aABB =
                new AABB(
                        blockPos.getX(),
                        blockPos.getY() + 1.0,
                        blockPos.getZ(),
                        blockPos.getX() + 1.0,
                        blockPos.getY() + 3.0,
                        blockPos.getZ() + 1.0);

        for (EndCrystal endCrystal :
                minecraft.level.getEntitiesOfClass(
                        EndCrystal.class, aABB, endCrystal1 -> !endCrystal1.isRemoved())) {
            if (this.brokenIds.containsKey(endCrystal.getId())) {
                return true;
            }
        }

        return false;
    }

    private boolean isBase(BlockState blockState) {
        return blockState.is(Blocks.OBSIDIAN) || blockState.is(Blocks.BEDROCK);
    }

    private boolean selfIn(Minecraft minecraft, AABB aABB) {
        if (minecraft.player == null) {
            return false;
        }

        AABB aABB1 = minecraft.player.getBoundingBox();
        if (aABB1.intersects(aABB)) {
            return true;
        }

        Vec3 vec3 = minecraft.player.getDeltaMovement();
        return aABB1.move(vec3.x, vec3.y, vec3.z).intersects(aABB);
    }

    private boolean crystalSpotBlocked(Minecraft minecraft, List<Entity> list, BlockPos blockPos, long l) {
        if (!this.recentPlaces.isEmpty() && this.pendingOverlap(blockPos, l)) {
            return true;
        }

        AABB aABB =
                new AABB(
                        blockPos.getX(),
                        blockPos.getY() + 1.0,
                        blockPos.getZ(),
                        blockPos.getX() + 1.0,
                        blockPos.getY() + 3.0,
                        blockPos.getZ() + 1.0);
        if (this.selfIn(minecraft, aABB)) {
            return true;
        }

        for (int i = 0; i < list.size(); i++) {
            Entity entity = (Entity) list.get(i);
            if (!entity.isRemoved()
                    && entity != minecraft.player
                    && (!(entity instanceof EndCrystal)
                            || !this.brokenIds.containsKey(entity.getId()))
                    && entity.getBoundingBox().intersects(aABB)) {
                return true;
            }
        }

        return false;
    }

    private boolean blockedByEntity(Minecraft minecraft, List<Entity> list, BlockPos blockPos) {
        AABB aABB = new AABB(blockPos);
        if (this.selfIn(minecraft, aABB)) {
            return true;
        }

        for (int i = 0; i < list.size(); i++) {
            Entity entity = (Entity) list.get(i);
            if (!entity.isRemoved()
                    && !entity.isSpectator()
                    && entity != minecraft.player
                    && !(entity instanceof ItemEntity)
                    && entity.getBoundingBox().intersects(aABB)) {
                return true;
            }
        }

        return false;
    }

    private void buildEntityGrid(List<Entity> list) {
        HashMap<Long, ArrayList<Entity>> hashMap = new HashMap<>(list.size() * 2);

        for (int i = 0; i < list.size(); i++) {
            Entity entity = (Entity) list.get(i);
            if (!entity.isRemoved()) {
                AABB aABB = entity.getBoundingBox();
                int j = Mth.floor(aABB.minX);
                int k = Mth.floor(aABB.maxX);
                int l = Mth.floor(aABB.minY);
                int m = Mth.floor(aABB.maxY);
                int n = Mth.floor(aABB.minZ);
                int o = Mth.floor(aABB.maxZ);

                for (int p = j; p <= k; p++) {
                    for (int q = l; q <= m; q++) {
                        for (int r = n; r <= o; r++) {
                            hashMap.computeIfAbsent(
                                            BlockPos.asLong(p, q, r), long_ -> new ArrayList<>(4))
                                    .add(entity);
                        }
                    }
                }
            }
        }

        this.entGrid = hashMap;
    }

    private boolean crystalInFlight(long l) {
        long m = this.flightMs();

        for (Long long1 : this.recentPlaces.values()) {
            if (l - long1 < m) {
                return true;
            }
        }

        return false;
    }

    private boolean pendingOverlap(BlockPos blockPos, long l) {
        long m = this.flightMs();

        for (var entry : this.recentPlaces.entrySet()) {
            if (l - (Long) entry.getValue() < m) {
                BlockPos blockPos1 = (BlockPos) entry.getKey();
                if (Math.abs(blockPos1.getX() - blockPos.getX()) <= 1
                        && Math.abs(blockPos1.getY() - blockPos.getY()) <= 1
                        && Math.abs(blockPos1.getZ() - blockPos.getZ()) <= 1) {
                    return true;
                }
            }
        }

        return false;
    }

    private boolean crystalSpotBlockedFast(Minecraft minecraft, BlockPos blockPos, long l) {
        if (!this.recentPlaces.isEmpty() && this.pendingOverlap(blockPos, l)) {
            return true;
        }

        int i = blockPos.getX();
        int j = blockPos.getY();
        int k = blockPos.getZ();
        AABB aABB = new AABB(i, j + 1.0, k, i + 1.0, j + 3.0, k + 1.0);
        if (this.selfIn(minecraft, aABB)) {
            return true;
        }

        HashMap<Long, ArrayList<Entity>> hashMap = this.entGrid;
        if (hashMap == null) {
            return false;
        }

        for (int m = j + 1; m <= j + 2; m++) {
            ArrayList<Entity> arrayList = hashMap.get(BlockPos.asLong(i, m, k));
            if (arrayList != null) {
                for (int n = 0; n < arrayList.size(); n++) {
                    Entity entity = (Entity) arrayList.get(n);
                    if (entity != minecraft.player
                            && (!(entity instanceof EndCrystal)
                                    || !this.brokenIds.containsKey(entity.getId()))
                            && entity.getBoundingBox().intersects(aABB)) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    private boolean blockedByEntityFast(Minecraft minecraft, BlockPos blockPos) {
        AABB aABB = new AABB(blockPos);
        if (this.selfIn(minecraft, aABB)) {
            return true;
        }

        HashMap<Long, ArrayList<Entity>> hashMap = this.entGrid;
        if (hashMap == null) {
            return false;
        }

        ArrayList<Entity> arrayList = hashMap.get(blockPos.asLong());
        if (arrayList == null) {
            return false;
        }

        for (int i = 0; i < arrayList.size(); i++) {
            Entity entity = (Entity) arrayList.get(i);
            if (!entity.isSpectator()
                    && entity != minecraft.player
                    && !(entity instanceof ItemEntity)
                    && entity.getBoundingBox().intersects(aABB)) {
                return true;
            }
        }

        return false;
    }

    private void buildBlockCache(Level level, BlockPos blockPos, int i, int j, int k) {
        this.stOx = blockPos.getX() - i - 1;
        this.stOz = blockPos.getZ() - i - 1;
        this.stOy = j;
        this.stSx = this.stSz = i * 2 + 3;
        this.stSy = k - j + 1;
        int l = this.stSx * this.stSz * this.stSy;
        if (this.stCache == null || this.stCache.length < l) {
            this.stCache = new BlockState[l];
        }

        MutableBlockPos mutableBlockPos = new MutableBlockPos();

        for (int m = 0; m < this.stSy; m++) {
            for (int n = 0; n < this.stSz; n++) {
                for (int o = 0; o < this.stSx; o++) {
                    this.stCache[o + n * this.stSx + m * this.stSx * this.stSz] =
                            level.getBlockState(
                                    mutableBlockPos.set(
                                            this.stOx + o, this.stOy + m, this.stOz + n));
                }
            }
        }
    }

    private BlockState cachedState(BlockPos blockPos) {
        return this.cachedState(blockPos.getX(), blockPos.getY(), blockPos.getZ());
    }

    private BlockState cachedState(int i, int j, int k) {
        int l = i - this.stOx;
        int m = k - this.stOz;
        int n = j - this.stOy;
        return l >= 0 && m >= 0 && n >= 0 && l < this.stSx && m < this.stSz && n < this.stSy
                ? this.stCache[l + m * this.stSx + n * this.stSx * this.stSz]
                : Minecraft.getInstance().level.getBlockState(new BlockPos(i, j, k));
    }

    private static Vec3 closestPoint(AABB aABB, Vec3 vec3) {
        return new Vec3(
                Nums.clamp(vec3.x, aABB.minX, aABB.maxX),
                Nums.clamp(vec3.y, aABB.minY, aABB.maxY),
                Nums.clamp(vec3.z, aABB.minZ, aABB.maxZ));
    }

    private double spotDist() {
        return Math.max(3.5, this.cfg.scanRadius + 0.5);
    }

    private BlockHitResult rayTarget(Minecraft minecraft, BlockPos blockPos, double d) {
        if (blockPos == null) {
            return null;
        }

        Vec3 vec3 = minecraft.player.getEyePosition();
        Vec3 vec31 = vec3.add(this.sentLook().scale(d));
        BlockState blockState = minecraft.level.getBlockState(blockPos);
        if (blockState.isAir()) {
            return null;
        }

        VoxelShape voxelShape = blockState.getShape(minecraft.level, blockPos);
        if (voxelShape.isEmpty()) {
            return null;
        }

        BlockHitResult blockHitResult = voxelShape.clip(vec3, vec31, blockPos);
        return blockHitResult != null && blockHitResult.getType() == Type.BLOCK
                ? blockHitResult
                : null;
    }

    private boolean wallFace(
            Minecraft minecraft, Vec3 vec3, BlockPos blockPos, Direction direction, Vec3 vec31) {
        if (vec3.distanceToSqr(vec31) > (double) this.cfg.wallRange * this.cfg.wallRange) {
            return false;
        }

        Vec3 vec32 = vec31.subtract(vec3);
        double d = vec32.length();
        if (d < 1.0E-4) {
            return false;
        }

        Vec3 vec33 = vec31.add(vec32.scale(0.15 / d));
        BlockState blockState = minecraft.level.getBlockState(blockPos);
        VoxelShape voxelShape = blockState.getShape(minecraft.level, blockPos);
        if (voxelShape.isEmpty()) {
            return false;
        }

        BlockHitResult blockHitResult = voxelShape.clip(vec3, vec33, blockPos);
        return blockHitResult != null
                && blockHitResult.getType() == Type.BLOCK
                && blockHitResult.getDirection() == direction;
    }

    private BlockHitResult placeRay(Minecraft minecraft, CrystalAura.Plan plan) {
        this.lastRayWall = false;
        boolean bl = plan.type == CrystalAura.PlanType.CRYSTAL;
        BlockHitResult blockHitResult = this.rayBlock(minecraft, this.cfg.placeRange);
        if (blockHitResult == null
                || (bl
                        ? !blockHitResult.getBlockPos().equals(plan.pos)
                        : !placesAt(minecraft, blockHitResult, plan.pos))) {
            if (!this.cfg.throughWalls) {
                return blockHitResult;
            }

            BlockHitResult blockHitResult1 =
                    this.rayTarget(minecraft, bl ? plan.pos : plan.clickPos, this.cfg.wallRange);
            if (blockHitResult1 == null) {
                return blockHitResult;
            }

            if (!bl
                    && !blockHitResult1
                            .getBlockPos()
                            .relative(blockHitResult1.getDirection())
                            .equals(plan.pos)) {
                return blockHitResult;
            }

            this.lastRayWall = true;
            return blockHitResult1;
        } else {
            return blockHitResult;
        }
    }

    private Vec3 breakPoint(Minecraft minecraft, Vec3 vec3, AABB aABB, AABB aABB1) {
        double d = (this.cfg.breakRange - 0.06) * (this.cfg.breakRange - 0.06);
        aABB = aABB.deflate(0.03);
        Vec3 vec31 = this.sentLook();
        Vec3 vec32 = null;
        double e = -2.0;

        for (int i = 0; i < 6; i++) {
            int j = i >> 1;
            boolean bl = (i & 1) == 1;
            double f =
                    j == 0
                            ? (bl ? aABB.maxX : aABB.minX)
                            : (j == 1
                                    ? (bl ? aABB.maxY : aABB.minY)
                                    : (bl ? aABB.maxZ : aABB.minZ));
            double g = j == 0 ? vec3.x : (j == 1 ? vec3.y : vec3.z);
            if (bl ? !(g <= f) : !(g >= f)) {
                for (double h : FACE_STEPS) {
                    for (double k : FACE_STEPS) {
                        double l = j == 0 ? f : Mth.lerp(h, aABB.minX, aABB.maxX);
                        double m = j == 1 ? f : Mth.lerp(j == 0 ? h : k, aABB.minY, aABB.maxY);
                        double n = j == 2 ? f : Mth.lerp(k, aABB.minZ, aABB.maxZ);
                        Vec3 vec33 = new Vec3(l, m, n);
                        if (!(vec3.distanceToSqr(vec33) > d)) {
                            Vec3 vec34 = vec33.subtract(vec3).normalize();
                            double o = vec34.dot(vec31);
                            if (!(o <= e)
                                    && (aABB1 == null || !aABB1.clip(vec3, vec33).isPresent())
                                    && this.lineClear(minecraft, vec3, vec33)) {
                                e = o;
                                vec32 = vec33;
                            }
                        }
                    }
                }
            }
        }

        return vec32;
    }

    private boolean breakable(Minecraft minecraft, Vec3 vec3, BlockPos blockPos, boolean bl) {
        double d = blockPos.getX() + 0.5;
        double e = blockPos.getY() + 1.0;
        double f = blockPos.getZ() + 0.5;
        AABB aABB = new AABB(d - 1.0, e, f - 1.0, d + 1.0, e + 2.0, f + 1.0);
        return this.breakAim(minecraft, vec3, aABB, blockPos, bl ? new AABB(blockPos) : null)
                != null;
    }

    private boolean lineClear(Minecraft minecraft, Vec3 vec3, Vec3 vec31) {
        BlockHitResult blockHitResult =
                minecraft.level.clip(
                        new ClipContext(vec3, vec31, Block.COLLIDER, Fluid.NONE, minecraft.player));
        return blockHitResult.getType() == Type.MISS;
    }

    private boolean pickFace(
            Minecraft minecraft,
            CrystalAura.Cand cand,
            Vec3 vec3,
            float f,
            LivingEntity livingEntity,
            float g,
            float h) {
        float i = Float.MAX_VALUE;
        BlockPos blockPos = null;
        Direction direction = null;
        Vec3 vec31 = null;
        boolean bl = false;
        double d = (double) f * f;
        AABB aABB = livingEntity != null ? livingEntity.getBoundingBox().inflate(0.1) : null;
        BlockPos blockPos1 =
                cand.clear
                        ? cand.base.above()
                        : (cand.fresh && coversCell(this.cachedState(cand.base))
                                ? cand.base
                                : null);

        for (int j = 0; j < DIRS.length; j++) {
            Direction direction1 = DIRS[j];
            BlockPos blockPos2;
            Direction direction2;
            if (cand.fresh) {
                blockPos2 = cand.base.relative(direction1);
                BlockState blockState = this.cachedState(blockPos2);
                if (blockState.isAir()
                        || blockState.canBeReplaced()
                        || blockState.getBlock() instanceof LiquidBlock
                        || this.unreliableSupport(blockPos2, blockState)
                        || blockPos2.equals(this.pendingObsidian)
                                && System.currentTimeMillis() <= this.pendingUntil) {
                    continue;
                }

                direction2 = direction1.getOpposite();
            } else {
                blockPos2 = cand.base;
                direction2 = direction1;
                if (cand.clear && direction1 != Direction.UP
                        || this.cachedState(cand.base.relative(direction1)).isSolid()) {
                    continue;
                }
            }

            Vec3 vec34 = facePoint(blockPos2, direction2, 0.0, 0.0);
            double e =
                    direction2.getStepX() * (vec3.x - vec34.x)
                            + direction2.getStepY() * (vec3.y - vec34.y)
                            + direction2.getStepZ() * (vec3.z - vec34.z);
            if (!(e <= 0.01) && !(vec3.distanceToSqr(nearFace(blockPos2, direction2, vec3)) > d)) {
                Vec3 vec32 = null;
                boolean bl1 = false;
                boolean bl2 = false;

                for (int k = 0; k < 6 && vec32 == null; k++) {
                    Vec3 vec33 =
                            k == 0
                                    ? vec34
                                    : (k == 1
                                            ? nearFace(blockPos2, direction2, vec3)
                                            : facePoint(
                                                    blockPos2,
                                                    direction2,
                                                    k == 2 ? -0.3 : (k == 3 ? 0.3 : 0.0),
                                                    k == 4 ? -0.3 : (k == 5 ? 0.3 : 0.0)));
                    if (!(vec3.distanceToSqr(vec33) > d)) {
                        if (aABB != null) {
                            Optional<Vec3> optional = aABB.clip(vec3, vec33);
                            if (optional.isPresent()
                                    && vec3.distanceToSqr((Vec3) optional.get())
                                            < vec3.distanceToSqr(vec33)) {
                                continue;
                            }
                        }

                        if (this.visibleFace(
                                minecraft, vec3, blockPos2, direction2, vec33, blockPos1)) {
                            vec32 = vec33;
                            bl2 = k > 0;
                        }
                    }
                }

                if (vec32 == null) {
                    if (!this.cfg.throughWalls
                            || vec3.distanceToSqr(vec34) > d
                            || !this.wallFace(minecraft, vec3, blockPos2, direction2, vec34)) {
                        continue;
                    }

                    vec32 = vec34;
                    bl1 = true;
                }

                float[] l = angles(vec3, vec32);
                float m = Math.abs(Mth.wrapDegrees(l[0] - g)) + Math.abs(l[1] - h);
                if (bl1) {
                    m += 8.0F;
                }

                if (!cand.fresh) {
                    if (direction2 == Direction.UP) {
                        m -= 10000.0F;
                    }
                } else {
                    m +=
                            12.0F
                                    * (float)
                                            vec32.distanceTo(
                                                    new Vec3(
                                                            cand.base.getX() + 0.5,
                                                            cand.base.getY() + 1.0,
                                                            cand.base.getZ() + 0.5));
                    if (new AABB(cand.base)
                            .clip(vec3, vec32)
                            .filter(vec35 -> Math.abs(vec35.y - (cand.base.getY() + 1.0)) < 1.0E-6)
                            .isPresent()) {
                        m -= 25.0F;
                    }
                }

                if (m < i) {
                    i = m;
                    blockPos = blockPos2;
                    direction = direction2;
                    vec31 = vec32;
                    bl = bl2;
                }
            }
        }

        if (blockPos == null) {
            return false;
        }

        cand.clickPos = blockPos;
        cand.face = direction;
        cand.aim = vec31;
        cand.tight = bl;
        return true;
    }

    private static Vec3 facePoint(BlockPos blockPos, Direction direction, double d, double e) {
        double f = blockPos.getX() + 0.5 + direction.getStepX() * 0.5;
        double g = blockPos.getY() + 0.5 + direction.getStepY() * 0.5;
        double h = blockPos.getZ() + 0.5 + direction.getStepZ() * 0.5;
        switch (direction.getAxis()) {
            case X:
                g += d;
                h += e;
                break;
            case Y:
                f += d;
                h += e;
                break;
            case Z:
                f += d;
                g += e;
        }

        return new Vec3(f, g, h);
    }

    private static Vec3 nearFace(BlockPos blockPos, Direction direction, Vec3 vec3) {
        double d = 0.1;
        double e = Nums.clamp(vec3.x, blockPos.getX() + d, blockPos.getX() + 1 - d);
        double f = Nums.clamp(vec3.y, blockPos.getY() + d, blockPos.getY() + 1 - d);
        double g = Nums.clamp(vec3.z, blockPos.getZ() + d, blockPos.getZ() + 1 - d);

        return switch (direction) {
            case UP -> new Vec3(e, blockPos.getY() + 1.0, g);
            case DOWN -> new Vec3(e, blockPos.getY(), g);
            case NORTH -> new Vec3(e, f, blockPos.getZ());
            case SOUTH -> new Vec3(e, f, blockPos.getZ() + 1.0);
            case WEST -> new Vec3(blockPos.getX(), f, g);
            case EAST -> new Vec3(blockPos.getX() + 1.0, f, g);
            default -> throw new MatchException(null, null);
        };
    }

    private boolean visibleFace(
            Minecraft minecraft, Vec3 vec3, BlockPos blockPos, Direction direction, Vec3 vec31) {
        return this.visibleFace(minecraft, vec3, blockPos, direction, vec31, null);
    }

    private boolean visibleFace(
            Minecraft minecraft,
            Vec3 vec3,
            BlockPos blockPos,
            Direction direction,
            Vec3 vec31,
            BlockPos blockPos1) {
        Vec3 vec32 = vec31.subtract(vec3);
        double d = vec32.length();
        if (d < 1.0E-4) {
            return false;
        } else {
            Vec3 vec33 = vec31.add(vec32.scale(0.15 / d));
            if (!(minecraft.level.clip(
                                    new ClipContext(
                                            vec3,
                                            vec33,
                                            Block.OUTLINE,
                                            Fluid.NONE,
                                            minecraft.player))
                            instanceof BlockHitResult blockHitResult
                    && blockHitResult.getType() == Type.BLOCK)) {
                return false;
            } else {
                return blockPos1 != null && blockHitResult.getBlockPos().equals(blockPos1)
                        ? true
                        : blockHitResult.getBlockPos().equals(blockPos)
                                && blockHitResult.getDirection() == direction;
            }
        }
    }

    private double[] aimOffsets(long l) {
        this.aimOff[0] = 0.0;
        this.aimOff[1] = 0.0;
        return this.aimOff;
    }

    private static float[] angles(Vec3 vec3, Vec3 vec31) {
        Vec3 vec32 = vec31.subtract(vec3);
        double d = Math.sqrt(vec32.x * vec32.x + vec32.z * vec32.z);
        float f = (float) (Math.atan2(-vec32.x, vec32.z) * 180.0 / Math.PI);
        float g = (float) (-Math.atan2(vec32.y, d) * 180.0 / Math.PI);
        return new float[] {f, g};
    }

    private boolean hurtsFriend(Minecraft minecraft, Vec3 vec3) {
        List<Player> list = Friends.explosionSensitive(minecraft, vec3, 12.0);
        if (list.isEmpty()) {
            return false;
        }

        float f = (float) FriendManager.num("Max Friend Damage", 4.0);

        for (Player player : (Iterable<Player>) list) {
            float g = this.damageAt(minecraft, vec3, player, false);
            if (!(g <= 0.0F) && (g > f || g >= player.getHealth() + player.getAbsorptionAmount())) {
                return true;
            }
        }

        return false;
    }

    private static float rawFrom(Vec3 vec3, double d, double e, double f) {
        double g = Math.sqrt(vec3.distanceToSqr(d, e, f)) / 12.0;
        if (g > 1.0) {
            return 0.0F;
        }

        double h = 1.0 - g;
        return (int) ((h * h + h) / 2.0 * 7.0 * 12.0 + 1.0);
    }

    private float rawDamage(double d, double e, double f, LivingEntity livingEntity) {
        double g = Math.sqrt(livingEntity.distanceToSqr(d, e, f)) / 12.0;
        if (g > 1.0) {
            return 0.0F;
        }

        double h = 1.0 - g;
        return (int) ((h * h + h) / 2.0 * 7.0 * 12.0 + 1.0);
    }

    private float damageAt(Minecraft minecraft, Vec3 vec3, LivingEntity livingEntity, boolean bl) {
        return this.damageAt(minecraft, vec3, livingEntity, Vec3.ZERO, bl);
    }

    private float damageAt(
            Minecraft minecraft, Vec3 vec3, LivingEntity livingEntity, Vec3 vec31, boolean bl) {
        double d = livingEntity.position().add(vec31).distanceTo(vec3) / 12.0;
        if (d > 1.0) {
            return 0.0F;
        }

        double e =
                this.seenPercent(
                        minecraft, vec3, livingEntity.getBoundingBox().move(vec31), livingEntity);
        double f = (1.0 - d) * e;
        float g = (int) ((f * f + f) / 2.0 * 7.0 * 12.0 + 1.0);
        return this.reduce(minecraft, livingEntity, g, bl);
    }

    private float reduce(Minecraft minecraft, LivingEntity livingEntity, float f, boolean bl) {
        if (!bl && this.cfg.assumeBestArmor && livingEntity instanceof Player) {
            float i = f;
            Difficulty difficulty = minecraft.level.getDifficulty();
            if (difficulty == Difficulty.PEACEFUL) {
                return 0.0F;
            }

            if (difficulty == Difficulty.EASY) {
                i = Math.min(i / 2.0F + 1.0F, i);
            } else if (difficulty == Difficulty.HARD) {
                i *= 1.5F;
            }

            float h = Nums.clamp(20.0F - i / 4.0F, 4.0F, 20.0F);
            i *= 1.0F - h / 25.0F;
            return Math.max(0.0F, i * 0.19999999F);
        } else {
            float g = Blast.damage(minecraft, livingEntity, f);
            return bl ? g * 1.1F : g;
        }
    }

    private float pendingSum(boolean bl) {
        float f = 0.0F;

        for (int i = 0; i < this.pend.size(); i++) {
            f +=
                    bl
                            ? ((CrystalAura.Pend) this.pend.get(i)).self
                            : ((CrystalAura.Pend) this.pend.get(i)).tgt;
        }

        return f;
    }

    private float effectiveHealth(LivingEntity livingEntity) {
        float f = livingEntity.getHealth() + livingEntity.getAbsorptionAmount();
        if (this.pend.isEmpty()) {
            return f;
        } else {
            Minecraft minecraft = Minecraft.getInstance();
            if (livingEntity == minecraft.player) {
                return Math.max(0.5F, f - this.pendingSum(true));
            } else {
                return livingEntity.getId() == this.pendTargetId
                        ? Math.max(0.5F, f - this.pendingSum(false))
                        : f;
            }
        }
    }

    private void settlePending(Minecraft minecraft, long l) {
        this.pend.removeIf(pend -> l > pend.until);
        float f = minecraft.player.getHealth() + minecraft.player.getAbsorptionAmount();
        if (this.lastMyHp >= 0.0F && f < this.lastMyHp) {
            this.consume(this.lastMyHp - f, true);
        }

        this.lastMyHp = f;
        if ((this.pendTargetId >= 0 ? minecraft.level.getEntity(this.pendTargetId) : null)
                        instanceof LivingEntity livingEntity
                && livingEntity.isAlive()) {
            float g = livingEntity.getHealth() + livingEntity.getAbsorptionAmount();
            if (this.lastTgtHp >= 0.0F && g < this.lastTgtHp) {
                this.consume(this.lastTgtHp - g, false);
            }

            this.lastTgtHp = g;
        } else {
            this.lastTgtHp = -1.0F;
        }
    }

    private void consume(float f, boolean bl) {
        for (int i = 0; i < this.pend.size() && f > 0.0F; i++) {
            CrystalAura.Pend pendx = (CrystalAura.Pend) this.pend.get(i);
            float g = bl ? pendx.self : pendx.tgt;
            float h = Math.min(g, f);
            if (bl) {
                pendx.self -= h;
            } else {
                pendx.tgt -= h;
            }

            f -= h;
        }

        this.pend.removeIf(pend1 -> pend1.self <= 0.01F && pend1.tgt <= 0.01F);
    }

    private float targetDamage(Minecraft minecraft, Vec3 vec3, LivingEntity livingEntity, int i) {
        Vec3 vec31 = TargetMotion.shift(livingEntity, 0.0);
        Vec3 vec32 = TargetMotion.shift(livingEntity, i);
        float f = this.damageAt(minecraft, vec3, livingEntity, vec31, false);
        if (vec31.distanceToSqr(vec32) < 0.0025) {
            return f;
        }

        float g = TargetMotion.airborne(livingEntity) ? 0.85F : 0.6F;
        return f * (1.0F - g) + this.damageAt(minecraft, vec3, livingEntity, vec32, false) * g;
    }

    private float coverGain(
            Minecraft minecraft,
            Vec3 vec3,
            LivingEntity livingEntity,
            float f,
            float g,
            float h,
            int i) {
        if (this.cfg.breakCover && !(h >= f)) {
            float j = Math.min(this.leastDamage(minecraft, livingEntity), g);
            Vec3 vec31 = TargetMotion.at(livingEntity, i);
            float k =
                    this.reduce(
                            minecraft, livingEntity, rawFrom(vec31, vec3.x, vec3.y, vec3.z), false);
            if (!(k <= h + 2.0F) && !(k < j)) {
                this.softOpen = vec3;

                float l;
                try {
                    l =
                            this.damageAt(
                                    minecraft,
                                    vec3,
                                    livingEntity,
                                    vec31.subtract(livingEntity.position()),
                                    false);
                } finally {
                    this.softOpen = null;
                }

                if (l > h + 2.0F && l >= j) {
                    return (l - h) * 0.4F;
                }

                double d = vec3.y - vec31.y;
                return h < j
                                && h >= j * 0.4F
                                && d > -0.5
                                && d <= 2.0
                                && shoveRoom(livingEntity) > 0.05F
                        ? 0.5F
                        : 0.0F;
            } else {
                return 0.0F;
            }
        } else {
            return 0.0F;
        }
    }

    private Vec3 breakAim(
            Minecraft minecraft, Vec3 vec3, AABB aABB, BlockPos blockPos, AABB aABB1) {
        if (aABB.contains(vec3)) {
            return aABB.getCenter();
        } else {
            Vec3 vec31 = facePoint(blockPos, Direction.UP, 0.0, 0.0);
            if (!(vec3.y > vec31.y + 0.02)
                    || !this.entersWithin(vec3, aABB, vec31, 0.3)
                    || (aABB1 != null
                            ? !this.lineClear(minecraft, vec3, vec31)
                            : !this.visibleFace(minecraft, vec3, blockPos, Direction.UP, vec31)
                                    && !this.lineClear(minecraft, vec3, vec31))) {
                Vec3 vec32 = aABB.getCenter();
                return this.entersWithin(vec3, aABB, vec32, 0.0)
                                && (aABB1 == null || aABB1.clip(vec3, vec32).isEmpty())
                                && this.lineClear(minecraft, vec3, vec32)
                        ? vec32
                        : this.breakPoint(minecraft, vec3, aABB, aABB1);
            } else {
                return vec31;
            }
        }
    }

    private boolean entersWithin(Vec3 vec3, AABB aABB, Vec3 vec31, double d) {
        Vec3 vec32 = vec31.subtract(vec3);
        double e = vec32.length();
        if (e < 1.0E-4) {
            return true;
        }

        Optional<Vec3> optional = aABB.deflate(0.03).clip(vec3, vec31.add(vec32.scale(d / e)));
        double f = this.cfg.breakRange - 0.04;
        return optional.isPresent() && vec3.distanceToSqr((Vec3) optional.get()) <= f * f;
    }

    private static float pull(BlockPos blockPos, CrystalAura.Scan scan) {
        if (scan.room < 0.05F) {
            return 0.0F;
        }

        double d = scan.atCrystal.x - blockPos.getX() - 0.5;
        double e = scan.atCrystal.z - blockPos.getZ() - 0.5;
        double f = scan.eyes.x - scan.atCrystal.x;
        double g = scan.eyes.z - scan.atCrystal.z;
        double h = Math.sqrt((d * d + e * e) * (f * f + g * g));
        return h < 0.001 ? 0.0F : (float) ((d * f + e * g) / h) * scan.room * 1.5F;
    }

    private static boolean blastOpens(BlockState blockState, BlockPos blockPos, Vec3 vec3) {
        return blockPos.getY() >= Mth.floor(vec3.y + 1.0E-4)
                && blockState.getBlock().getExplosionResistance() <= 9.0F
                && Vec3.atCenterOf(blockPos).distanceToSqr(vec3) <= 9.0;
    }

    private double seenPercent(Minecraft minecraft, Vec3 vec3, AABB aABB, Entity entity) {
        double d = 1.0 / ((aABB.maxX - aABB.minX) * 2.0 + 1.0);
        double e = 1.0 / ((aABB.maxY - aABB.minY) * 2.0 + 1.0);
        double f = 1.0 / ((aABB.maxZ - aABB.minZ) * 2.0 + 1.0);
        if (!(d < 0.0) && !(e < 0.0) && !(f < 0.0)) {
            double g = (1.0 - Math.floor(1.0 / d) * d) / 2.0;
            double h = (1.0 - Math.floor(1.0 / f) * f) / 2.0;
            CrystalAura.RayCtx rayCtxx = this.rayCtx;
            rayCtxx.level = minecraft.level;
            rayCtxx.cc = CollisionContext.of(entity);
            rayCtxx.to = vec3;
            rayCtxx.soft = this.softOpen;
            AABB aABB1 = this.hypoBox;
            int i = 0;
            int j = 0;

            for (double k = 0.0; k <= 1.0; k += d) {
                for (double l = 0.0; l <= 1.0; l += e) {
                    for (double m = 0.0; m <= 1.0; m += f) {
                        Vec3 vec31 =
                                new Vec3(
                                        Mth.lerp(k, aABB.minX, aABB.maxX) + g,
                                        Mth.lerp(l, aABB.minY, aABB.maxY),
                                        Mth.lerp(m, aABB.minZ, aABB.maxZ) + h);
                        rayCtxx.from = vec31;
                        Boolean boolean_ =
                                (Boolean)
                                        BlockGetter.traverseBlocks(
                                                vec31, vec3, rayCtxx, RAY_TEST, RAY_MISS);
                        if (!boolean_ && (aABB1 == null || aABB1.clip(vec31, vec3).isEmpty())) {
                            i++;
                        }

                        j++;
                    }
                }

                if (j >= 15 && (i == 0 || i == j)) {
                    break;
                }
            }

            rayCtxx.level = null;
            rayCtxx.cc = null;
            rayCtxx.from = null;
            rayCtxx.to = null;
            return j == 0 ? 0.0 : (double) i / j;
        } else {
            return 0.0;
        }
    }

    private void noteRender(BlockPos blockPos, boolean bl, long l) {
        if ((Boolean) this.getSetting("Render", false) && blockPos != null) {
            if (this.fx.size() > 32) {
                this.fx.remove(0);
            }

            this.fx.add(new CrystalAura.Fx(blockPos.immutable(), bl, l));
        }
    }

    private BlockPos renderBase() {
        CrystalAura.Plan planx = this.plan;
        if (planx == null) {
            return null;
        } else if (planx.type == CrystalAura.PlanType.BREAK) {
            return planx.crystal != null ? planx.crystal.blockPosition().below() : null;
        } else {
            return planx.pos;
        }
    }

    private void onWorldRender(PoseStack poseStack, float be) {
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
                int j =
                        ThemeColors.resolveRgb(
                                        this.getSetting("Obsidian Color", "#7aa8ff"), 8038655, true)
                                & 16777215;
                boolean bl = (Boolean) this.getSetting("Render Through Walls", false);
                boolean bl1 = (Boolean) this.getSetting("Slide", true);
                long n = Math.max(150L, ((Integer) this.getSetting("Effect Time", 550)).intValue());
                BlockPos blockPos = this.renderBase();
                if (blockPos != null) {
                    this.markSeenAt = l;
                    if (!this.markInit || !bl1 || this.markA < 0.02F) {
                        this.mx = blockPos.getX();
                        this.my = blockPos.getY();
                        this.mz = blockPos.getZ();
                        this.markInit = true;
                    }
                }

                boolean bl2 = l - this.markSeenAt < 250L;
                this.markA += (bl2 ? 1.0F : -1.0F) * f / (bl2 ? 0.12F : 0.3F);
                this.markA = Nums.clamp(this.markA, 0.0F, 1.0F);
                if (blockPos != null && bl1) {
                    float g = 1.0F - (float) Math.exp(-f * 22.0F);
                    this.mx = this.mx + (blockPos.getX() - this.mx) * g;
                    this.my = this.my + (blockPos.getY() - this.my) * g;
                    this.mz = this.mz + (blockPos.getZ() - this.mz) * g;
                }

                float bc = 0.0F;
                ArrayList<AABB> arrayList = new ArrayList<>();
                float h = 1.0F;

                for (CrystalAura.Fx fxx : (Iterable<CrystalAura.Fx>) this.fx) {
                    float k = (float) (l - fxx.at()) / (float) n;
                    if (k >= 1.0F) {
                        this.fx.remove(fxx);
                    } else if (fxx.crystal()) {
                        bc = Math.max(bc, (1.0F - k) * (1.0F - k));
                    } else {
                        arrayList.add(new AABB(fxx.pos()));
                        h = Math.min(h, k);
                    }
                }

                if (this.markA > 0.01F && this.markInit) {
                    float bd = this.markA * this.markA * (3.0F - 2.0F * this.markA);
                    GlowBoxes.begin();
                    double d = 0.004;
                    GlowBoxes.box(
                            this.mx - d,
                            this.my - d,
                            this.mz - d,
                            this.mx + 1.0 + d,
                            this.my + 1.0 + d,
                            this.mz + 1.0 + d,
                            i,
                            bd * (0.85F + 0.6F * bc),
                            bl);
                    if ((Boolean) this.getSetting("Crystal Preview", true)) {
                        Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                        float o = (float) (m % 6000000000L) / 6.0E9F * (float) (Math.PI * 2);
                        float p = (float) Math.sin(o * 2.0F) * 0.04F;
                        float q = (float) Math.cos(o);
                        float r = (float) Math.sin(o);
                        float s = 0.70710677F;
                        float t = q;
                        float u = r;
                        float v = -r * s;
                        float w = s;
                        float x = q * s;
                        float y = r * s;
                        float z = s;
                        float ba = -q * s;
                        float bb = 0.17F;
                        GlowBoxes.obb(
                                (float) (this.mx + 0.5 - vec3.x),
                                (float) (this.my + 1.62 + p - vec3.y),
                                (float) (this.mz + 0.5 - vec3.z),
                                t,
                                0.0F,
                                u,
                                v,
                                w,
                                x,
                                y,
                                z,
                                ba,
                                bb,
                                bb,
                                bb,
                                i,
                                bd * 0.7F,
                                bl);
                    }

                    GlowBoxes.draw(
                            new GlowBoxes.Style(10.0F, 1.25F + 0.9F * bc, 0.12F + 0.2F * bc, true));
                }

                if (!arrayList.isEmpty()) {
                    PlaceFxRenderer.draw(arrayList, h, j, 16777215, 1.0F, false);
                    GlowBoxes.begin();

                    for (AABB aABB : (Iterable<AABB>) arrayList) {
                        GlowBoxes.box(
                                aABB.minX,
                                aABB.minY,
                                aABB.minZ,
                                aABB.maxX,
                                aABB.maxY,
                                aABB.maxZ,
                                j,
                                (1.0F - h) * 0.9F,
                                bl);
                    }

                    GlowBoxes.draw(new GlowBoxes.Style(10.0F, 1.0F, 0.06F, false));
                }
            }
        } else {
            this.fx.clear();
            this.markInit = false;
            this.markA = 0.0F;
        }
    }

    private boolean act(Minecraft minecraft, CrystalAura.Plan plan, long l) {
        return switch (plan.type) {
            case BREAK -> this.doBreak(minecraft, plan, l);
            case CRYSTAL -> this.doPlace(minecraft, plan, l, Items.END_CRYSTAL);
            case OBSIDIAN -> this.doPlace(minecraft, plan, l, Items.OBSIDIAN);
            case CLEAR -> this.doClear(minecraft, plan, l);
        };
    }

    private boolean doClear(Minecraft minecraft, CrystalAura.Plan plan, long l) {
        if (l >= this.nextPlaceAt
                && this.placeBudget()
                && !this.attackSent
                && this.actTick() >= this.placeFrom
                && !PlaceArbiter.used()) {
            BlockPos blockPos = plan.pos.above();
            BlockHitResult blockHitResult = this.rayBlock(minecraft, this.cfg.placeRange);
            if (blockHitResult != null
                    && blockHitResult.getBlockPos().equals(blockPos)
                    && this.clearable(minecraft.level.getBlockState(blockPos))) {
                if (this.cfg.autoSwitch
                        && !this.holds(minecraft, Items.END_CRYSTAL)
                        && this.swapBudget()) {
                    int i = this.findSlot(minecraft, Items.END_CRYSTAL);
                    if (i != -1) {
                        this.swapTo(minecraft, i, l);
                    }
                }

                if (!PlaceArbiter.tryPlace()) {
                    return false;
                }

                minecraft.gameMode.startDestroyBlock(blockPos, blockHitResult.getDirection());
                Swings.attack(minecraft.player);
                this.placeTick = this.actTick();
                this.spend();
                this.lastActionAt = l;
                this.lastSuccessAt = l;
                if (this.dbg) {
                    String string = String.valueOf(blockPos.toShortString());
                    this.debug(minecraft, "cleared " + string);
                }

                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private void prepare(Minecraft minecraft, CrystalAura.Plan plan, long l) {
        if (plan != null && plan.type != CrystalAura.PlanType.BREAK && this.cfg.autoSwitch) {
            Item item =
                    plan.type == CrystalAura.PlanType.OBSIDIAN
                            ? Items.OBSIDIAN
                            : Items.END_CRYSTAL;
            if (!this.holds(minecraft, item)) {
                if (this.swapBudget() && l >= this.nextSwapAt) {
                    int i = this.findSlot(minecraft, item);
                    if (i != -1) {
                        this.swapTo(minecraft, i, l);
                    }
                }
            }
        }
    }

    private boolean holds(Minecraft minecraft, Item item) {
        return minecraft.player.getMainHandItem().is(item)
                ? true
                : item == Items.END_CRYSTAL && minecraft.player.getOffhandItem().is(item);
    }

    private void swapTo(Minecraft minecraft, int i, long l) {
        if (this.savedSlot == -1) {
            this.savedSlot = InventoryHelper.getSelected(minecraft.player.getInventory());
        }

        InventoryHelper.setSelected(minecraft.player.getInventory(), i);
        this.commitCarried(minecraft);
        this.swapTick = this.actTick();
        this.nextSwapAt = l + this.randMs(this.cfg.swapLo, this.cfg.swapHi);
        this.lastActionAt = l;
    }

    private void commitCarried(Minecraft minecraft) {
        try {
            if (minecraft.gameMode != null) {
                AccessorCompat.ensureHasSentCarriedItem(minecraft.gameMode);
            }
        } catch (Throwable throwable) {
        }
    }

    private void noteExplosion(Vec3 vec3, long l) {
        this.lastExplosionPos = vec3;
        this.lastExplosionAt = l;
    }

    private boolean blastSettled(long l) {
        return this.boomAt > this.lastExplosionAt + 15L && l - this.boomAt >= 60L;
    }

    private static boolean blastProof(BlockState blockState) {
        return blockState.is(Blocks.OBSIDIAN)
                || blockState.is(Blocks.CRYING_OBSIDIAN)
                || blockState.is(Blocks.BEDROCK)
                || blockState.is(Blocks.NETHERITE_BLOCK)
                || blockState.is(Blocks.ANCIENT_DEBRIS)
                || blockState.is(Blocks.REINFORCED_DEEPSLATE);
    }

    private boolean unreliableSupport(BlockPos blockPos, BlockState blockState) {
        if (this.lastExplosionPos == null) {
            return false;
        } else {
            long l = System.currentTimeMillis();
            if (l - this.lastExplosionAt > this.waitMs + 250L || this.blastSettled(l)) {
                return false;
            } else {
                return blastProof(blockState)
                        ? false
                        : Vec3.atCenterOf(blockPos).distanceToSqr(this.lastExplosionPos) <= 16.0;
            }
        }
    }

    private long pingWait(Minecraft minecraft) {
        long l = 50L;

        try {
            if (minecraft.getConnection() != null && minecraft.player != null) {
                PlayerInfo playerInfo =
                        minecraft.getConnection().getPlayerInfo(minecraft.player.getUUID());
                if (playerInfo != null) {
                    l = playerInfo.getLatency();
                }
            }
        } catch (Throwable throwable) {
        }

        double d = Math.max(l, this.spawnEma > 0.0 ? this.spawnEma - 25.0 : 0.0);
        this.rttMs = Math.round(d);
        long m = System.currentTimeMillis();
        if (this.peakAt != 0L) {
            this.spawnPeak = this.spawnPeak * Math.exp(-(m - this.peakAt) / 3000.0);
        }

        this.peakAt = m;
        this.lagTicks = Nums.clamp(d / 50.0, 0.0, 8.0);
        return Nums.clamp(
                Math.max(Math.round(d * 1.25) + 40L, Math.round(this.spawnPeak * 1.15) + 15L),
                60L,
                450L);
    }

    private double aimError(Minecraft minecraft, Vec3 vec3) {
        if (vec3 == null) {
            return 180.0;
        }

        Vec3 vec31 = minecraft.player.getEyePosition();
        if (vec3.subtract(vec31).lengthSqr() < 1.0E-6) {
            return 0.0;
        }

        float[] f = angles(vec31, vec3);
        return Math.hypot(Mth.wrapDegrees(f[0] - this.sentYaw), f[1] - this.sentPitch);
    }

    private boolean aimHitsPlan(Minecraft minecraft, CrystalAura.Plan plan) {
        if (plan.type == CrystalAura.PlanType.BREAK) {
            EndCrystal endCrystal = plan.crystal;
            if (endCrystal != null && !endCrystal.isRemoved() && endCrystal.isAlive()) {
                Vec3 vec3 = minecraft.player.getEyePosition();
                AABB aABB = endCrystal.getBoundingBox().deflate(0.02);
                if (aABB.contains(vec3)) {
                    return true;
                }

                Vec3 vec31 = vec3.add(this.sentLook().scale(this.cfg.breakRange));
                return aABB.clip(vec3, vec31).isPresent();
            } else {
                return false;
            }
        } else if (plan.type != CrystalAura.PlanType.CLEAR) {
            BlockHitResult blockHitResult1 = this.placeRay(minecraft, plan);
            if (blockHitResult1 == null) {
                return false;
            } else {
                return plan.type == CrystalAura.PlanType.CRYSTAL
                        ? blockHitResult1.getBlockPos().equals(plan.pos)
                        : placesAt(minecraft, blockHitResult1, plan.pos);
            }
        } else {
            BlockHitResult blockHitResult = this.rayBlock(minecraft, this.cfg.placeRange);
            return blockHitResult != null && blockHitResult.getBlockPos().equals(plan.pos.above());
        }
    }

    private Vec3 sentLook() {
        return AimAssist.getRotationVector(this.sentPitch, this.sentYaw);
    }

    private BlockHitResult rayBlock(Minecraft minecraft, double d) {
        Vec3 vec3 = minecraft.player.getEyePosition();
        Vec3 vec31 = vec3.add(this.sentLook().scale(d));
        return minecraft.level.clip(
                                        new ClipContext(
                                                vec3,
                                                vec31,
                                                Block.OUTLINE,
                                                Fluid.NONE,
                                                minecraft.player))
                                instanceof BlockHitResult blockHitResult
                        && blockHitResult.getType() == Type.BLOCK
                ? blockHitResult
                : null;
    }

    private float rawHit(Minecraft minecraft, Vec3 vec3, LivingEntity livingEntity) {
        double d = livingEntity.position().distanceTo(vec3) / 12.0;
        if (d > 1.0) {
            return 0.0F;
        }

        double e =
                (1.0 - d)
                        * this.seenPercent(
                                minecraft, vec3, livingEntity.getBoundingBox(), livingEntity);
        float f = (int) ((e * e + e) / 2.0 * 7.0 * 12.0 + 1.0);
        if (livingEntity instanceof Player) {
            Difficulty difficulty = minecraft.level.getDifficulty();
            if (difficulty == Difficulty.PEACEFUL) {
                f = 0.0F;
            } else if (difficulty == Difficulty.EASY) {
                f = Math.min(f / 2.0F + 1.0F, f);
            } else if (difficulty == Difficulty.HARD) {
                f *= 1.5F;
            }
        }

        return f;
    }

    private long windowMs() {
        return Math.round(Math.max(50.0, this.msPerTick) * 10.0 + this.holdPad);
    }

    private boolean ownWindow(LivingEntity livingEntity, long l) {
        Long long1 = (Long) this.hurtAt.get(livingEntity.getId());
        CrystalAura.Win win = (CrystalAura.Win) this.wins.get(livingEntity.getId());
        return long1 != null
                && win != null
                && long1 >= win.at
                && long1 - win.at <= this.waitMs * 2L + 200L
                && l < long1 + this.windowMs() + 50L;
    }

    private long readyAt(LivingEntity livingEntity) {
        Long long_ = (Long) this.hurtAt.get(livingEntity.getId());
        return long_ == null
                ? 0L
                : long_
                        + Math.round(Math.max(50.0, this.msPerTick) * 9.5 + this.holdPad)
                        - Math.min(400L, this.rttMs);
    }

    private boolean awaitingWindow(LivingEntity livingEntity, long l) {
        CrystalAura.Win win = (CrystalAura.Win) this.wins.get(livingEntity.getId());
        if (win != null && l - win.at <= this.waitMs * 2L + 200L) {
            Long long1 = (Long) this.hurtAt.get(livingEntity.getId());
            if (long1 != null && long1 >= win.at) {
                return false;
            }

            long m = this.boomAt;
            return m < win.at || l - m <= 60L;
        } else {
            return false;
        }
    }

    private boolean immuneHold(Minecraft minecraft, CrystalAura.Plan plan, long l) {
        LivingEntity livingEntity = plan.target;
        EndCrystal endCrystal = plan.crystal;
        if (livingEntity != null && endCrystal != null) {
            if (!this.refillFits(livingEntity, l)
                    || !this.cfg.fastest && this.shoves(minecraft, plan)) {
                if (this.awaitingWindow(livingEntity, l)) {
                    float i = this.rawHit(minecraft, endCrystal.position(), livingEntity);
                    float j = ((CrystalAura.Win) this.wins.get(livingEntity.getId())).raw;
                    return i <= j || plan.targetDmg * (i - j) / i < this.cfg.minDmg;
                }

                if (this.ownWindow(livingEntity, l) && l < this.readyAt(livingEntity)) {
                    float f = this.rawHit(minecraft, endCrystal.position(), livingEntity);
                    float g = ((CrystalAura.Win) this.wins.get(livingEntity.getId())).raw;
                    if (f <= g) {
                        return true;
                    }

                    float h = plan.targetDmg * (f - g) / f;
                    return h >= livingEntity.getHealth() + livingEntity.getAbsorptionAmount()
                            ? false
                            : h < this.cfg.minDmg;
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

    private static float shoveRoom(LivingEntity livingEntity) {
        try {
            return 1.0F
                    - (float)
                            Nums.clamp(
                                    livingEntity.getAttributeValue(
                                            Attributes.EXPLOSION_KNOCKBACK_RESISTANCE),
                                    0.0,
                                    1.0);
        } catch (Throwable throwable) {
            return 1.0F;
        }
    }

    private boolean shoves(Minecraft minecraft, CrystalAura.Plan plan) {
        return shoveRoom(plan.target)
                        * this.rawHit(minecraft, plan.crystal.position(), plan.target)
                        / 85.0F
                > 0.12F;
    }

    private boolean refillFits(LivingEntity livingEntity, long l) {
        if (!this.cfg.fullDamage && this.canUse(Minecraft.getInstance(), Items.END_CRYSTAL)) {
            double d = Math.max(this.spawnEma, this.rttMs) + 100.0;
            return this.readyIn(livingEntity, l) >= d;
        } else {
            return false;
        }
    }

    private long readyIn(LivingEntity livingEntity, long l) {
        if (this.awaitingWindow(livingEntity, l)) {
            return Math.max(
                    0L,
                    ((CrystalAura.Win) this.wins.get(livingEntity.getId())).at
                            + this.rttMs
                            + 475L
                            - Math.min(400L, this.rttMs)
                            - l);
        } else {
            return !this.ownWindow(livingEntity, l)
                    ? 0L
                    : Math.max(0L, this.readyAt(livingEntity) - l);
        }
    }

    static void sync(Minecraft minecraft) {
        CrystalAura crystalAura = INSTANCE;
        if (crystalAura != null && !crystalAura.isEnabled()) {
            crystalAura.waitMs = crystalAura.pingWait(minecraft);
            long l = System.currentTimeMillis();
            if (!crystalAura.hurtAt.isEmpty()) {
                crystalAura.hurtAt.values().removeIf(long1 -> l - long1 > 2000L);
            }

            if (!crystalAura.wins.isEmpty()) {
                crystalAura.wins.values().removeIf(win -> l - win.at > 3000L);
            }

            crystalAura.settleTiming(minecraft, l);
        }
    }

    static long fullDamageIn(LivingEntity livingEntity) {
        CrystalAura crystalAura = INSTANCE;
        return crystalAura == null
                ? 0L
                : crystalAura.readyIn(livingEntity, System.currentTimeMillis());
    }

    static boolean steering() {
        CrystalAura crystalAura = INSTANCE;
        return crystalAura != null && crystalAura.isEnabled() && crystalAura.rotating;
    }

    static int pingTicks() {
        CrystalAura crystalAura = INSTANCE;
        return crystalAura == null ? 1 : (int) Math.round(crystalAura.lagTicks);
    }

    static void noteFoes(List<LivingEntity> list) {
        CrystalAura crystalAura = INSTANCE;
        if (crystalAura != null && !crystalAura.isEnabled()) {
            crystalAura.foes = list;
        }
    }

    static void noteAnchor(LivingEntity livingEntity, Vec3 vec3, float f) {
        CrystalAura crystalAura = INSTANCE;
        if (crystalAura != null) {
            long l = System.currentTimeMillis();
            crystalAura.noteExplosion(vec3, l);
            crystalAura.noteHit(livingEntity, f, l);

            for (LivingEntity livingEntity1 : crystalAura.foes) {
                if (livingEntity1 != livingEntity && livingEntity1.isAlive()) {
                    crystalAura.splash(
                            livingEntity1,
                            Blast.raw(
                                    vec3,
                                    5.0F,
                                    livingEntity1.position(),
                                    Blast.exposure(
                                            livingEntity1.level(),
                                            vec3,
                                            livingEntity1.getBoundingBox(),
                                            livingEntity1,
                                            BlockPos.containing(vec3),
                                            null)),
                            l);
                }
            }
        }
    }

    static float[][] offers() {
        CrystalAura crystalAura = INSTANCE;
        if (crystalAura != null && crystalAura.isEnabled() && crystalAura.engaged) {
            CrystalAura.Plan planx = crystalAura.plan;
            int i = (int) Math.round(crystalAura.lagTicks);
            LivingEntity livingEntity =
                    planx != null && planx.target != null
                            ? planx.target
                            : crystalAura.lastScanTarget;
            float f =
                    livingEntity == null
                            ? 0.0F
                            : (float) crystalAura.readyIn(livingEntity, System.currentTimeMillis())
                                    / 50.0F;
            float g =
                    livingEntity == null
                            ? Float.MAX_VALUE
                            : livingEntity.getHealth() + livingEntity.getAbsorptionAmount();
            float[] h = new float[] {crystalAura.usualScore, 3 + i, crystalAura.usualDmg, f, g};
            if (planx == null) {
                return crystalAura.dryTicks < 3 && crystalAura.usualScore > 0.0F
                        ? new float[][] {h}
                        : null;
            }

            if (planx.target == null) {
                return null;
            }

            if (planx.waiting) {
                return new float[][] {h};
            }

            int j =
                    switch (planx.type) {
                        case BREAK -> 1;
                        case CRYSTAL ->
                                crystalAura.crystalInFlight(System.currentTimeMillis())
                                        ? 1 + i / 2
                                        : 2 + i;
                        case OBSIDIAN, CLEAR -> 3 + i;
                    };
            return new float[][] {{planx.score, j, planx.targetDmg, f, g}, h};
        } else {
            return null;
        }
    }

    private void noteHit(Minecraft minecraft, CrystalAura.Plan plan, long l) {
        if (plan.target != null && plan.crystal != null) {
            this.noteHit(
                    plan.target,
                    this.rawHit(minecraft, plan.crystal.position(), plan.target),
                    l);

            for (LivingEntity livingEntity : (Iterable<LivingEntity>) this.foes) {
                if (livingEntity != plan.target && livingEntity.isAlive()) {
                    this.splash(
                            livingEntity,
                            this.rawHit(minecraft, plan.crystal.position(), livingEntity),
                            l);
                }
            }
        }
    }

    private void splash(LivingEntity livingEntity, float f, long l) {
        if (!(f <= 1.0F)) {
            CrystalAura.Win win = (CrystalAura.Win) this.wins.get(livingEntity.getId());
            boolean bl =
                    win == null
                            || (!this.ownWindow(livingEntity, l) || l >= this.readyAt(livingEntity))
                                    && !this.awaitingWindow(livingEntity, l);
            this.wins.put(
                    livingEntity.getId(),
                    bl
                            ? new CrystalAura.Win(l, f)
                            : new CrystalAura.Win(win.at, Math.max(win.raw, f)));
        }
    }

    private void noteHit(LivingEntity livingEntity, float f, long l) {
        if ((!this.ownWindow(livingEntity, l) || l >= this.readyAt(livingEntity))
                && !this.awaitingWindow(livingEntity, l)) {
            this.wins.put(livingEntity.getId(), new CrystalAura.Win(l, f));
            this.fullTarget = livingEntity.getId();
            this.fullAt = l;
        } else {
            this.wins.computeIfPresent(
                    livingEntity.getId(),
                    (integer, win) -> new CrystalAura.Win(win.at, Math.max(win.raw, f)));
        }
    }

    private void settleTiming(Minecraft minecraft, long l) {
        if (this.fullAt != 0L) {
            if (minecraft.level.getEntity(this.fullTarget) instanceof LivingEntity livingEntity
                    && livingEntity.isAlive()
                    && !livingEntity.isDeadOrDying()) {
                Long long1 = (Long) this.hurtAt.get(this.fullTarget);
                double d = Math.max(50.0, this.msPerTick);
                if (long1 != null && long1 >= this.fullAt) {
                    this.holdPad *= 0.9;
                    this.fullAt = 0L;
                } else {
                    if (l - this.fullAt > this.waitMs * 2L + 150L) {
                        this.holdPad = Math.min(d * 3.0, this.holdPad + d * 0.5);
                        this.fullAt = 0L;
                    }
                }
            } else {
                this.fullAt = 0L;
            }
        }
    }

    private boolean doBreak(Minecraft minecraft, CrystalAura.Plan plan, long l) {
        if (l >= this.nextBreakAt && this.breakBudget() && !PlaceArbiter.used()) {
            EndCrystal endCrystal = plan.crystal;
            if (endCrystal == null || endCrystal.isRemoved() || !endCrystal.isAlive()) {
                return false;
            }

            if (this.immuneHold(minecraft, plan, l)) {
                return false;
            }

            Vec3 vec3 = minecraft.player.getEyePosition();
            AABB aABB = endCrystal.getBoundingBox().deflate(0.02);
            if (!aABB.contains(vec3)) {
                Vec3 vec31 = vec3.add(this.sentLook().scale(this.cfg.breakRange));
                Optional<Vec3> optional = aABB.clip(vec3, vec31);
                if (optional.isEmpty()) {
                    return false;
                }

                if (!this.lineClear(minecraft, vec3, (Vec3) optional.get())) {
                    if (!this.cfg.breakThroughWalls
                            || vec3.distanceTo((Vec3) optional.get()) > this.cfg.wallRange) {
                        if (this.dbg) {
                            this.debug(minecraft, "break ray blocked by a block");
                        }

                        return false;
                    }

                    if (this.dbg) {
                        String string = String.valueOf(endCrystal.getId());
                        this.debug(minecraft, "through-wall break id=" + string);
                    }
                }
            }

            boolean bl = this.cfg.fastCycle && this.canDestroyCrystal(minecraft);
            this.noteHit(minecraft, plan, l);
            if (this.dbg) {
                int i = endCrystal.getId();
                String string5 = String.format("%.1f", plan.targetDmg);
                String string6 = String.format("%.1f", plan.selfDmg);
                String string4 =
                        String.valueOf(
                                String.format(
                                        "%.1f",
                                        minecraft.player.getHealth()
                                                + minecraft.player.getAbsorptionAmount()));
                String string3 = String.valueOf(string6);
                String string2 = String.valueOf(string5);
                String string1 = String.valueOf(i);
                this.debug(
                        minecraft,
                        "hit " + string1 + " t=" + string2 + " s=" + string3 + " hp="
                                + string4);
            }

            minecraft.gameMode.attack(minecraft.player, endCrystal);
            boolean bl1 = !this.cfg.swingOnce || !this.swungIds.containsKey(endCrystal.getId());
            if (bl1) {
                Swings.attack(minecraft.player);
                if (this.cfg.swingOnce) {
                    this.swungIds.put(endCrystal.getId(), l);
                }
            }

            this.brokenIds.put(endCrystal.getId(), l);
            this.noteGone(endCrystal, l);
            if (plan.target != null) {
                if (this.pendTargetId != plan.target.getId()) {
                    for (CrystalAura.Pend pendx :
                            (Iterable<CrystalAura.Pend>) this.pend) {
                        pendx.tgt = 0.0F;
                    }

                    this.pendTargetId = plan.target.getId();
                    this.lastTgtHp = -1.0F;
                }

                CrystalAura.Pend pend1 = new CrystalAura.Pend();
                pend1.until = l + this.waitMs + 100L;
                pend1.tgt = Math.max(0.0F, plan.targetDmg);
                pend1.self = Math.max(0.0F, plan.selfDmg);
                this.pend.add(pend1);
            }

            BlockPos blockPos = endCrystal.blockPosition().below();
            this.recentPlaces.remove(blockPos);
            if (blockPos.equals(this.lastCrystalBase)) {
                this.lastCrystalBase = null;
            }

            this.breakTick = this.actTick();
            this.spend();
            this.noteExplosion(endCrystal.position(), l);
            if (this.cfg.grimStrict) {
                this.placeFrom = this.breakTick + 1 + this.spareTicks();
            }

            if (bl) {
                this.removeLocally(endCrystal);
            }

            if (plan.target != null && plan.targetDmg >= 3.0F && this.checkTarget == null) {
                this.checkTarget = plan.target;
                this.checkHealth = plan.target.getHealth() + plan.target.getAbsorptionAmount();
                this.checkEst = plan.targetDmg;
                this.checkAt = l;
            }

            this.nextBreakAt = l + this.randMs(this.cfg.breakLo, this.cfg.breakHi);
            this.lastActionAt = l;
            this.lastSuccessAt = l;
            return true;
        } else {
            return false;
        }
    }

    private boolean doPlace(Minecraft minecraft, CrystalAura.Plan plan, long l, Item item) {
        boolean bl = item == Items.END_CRYSTAL;
        if (l < (bl ? this.nextPlaceAt : this.nextObsidianAt)) {
            return false;
        }

        if (this.crystalInFlight(l)) {
            return false;
        }

        if (this.placeBudget() && !this.attackSent) {
            InteractionHand interactionHand = InteractionHand.MAIN_HAND;
            if (bl
                    && minecraft.player.getOffhandItem().is(Items.END_CRYSTAL)
                    && !minecraft.player.getMainHandItem().is(Items.END_CRYSTAL)) {
                interactionHand = InteractionHand.OFF_HAND;
            } else if (!minecraft.player.getMainHandItem().is(item)) {
                if (!this.cfg.autoSwitch) {
                    return false;
                }

                int i = this.findSlot(minecraft, item);
                if (i == -1 || !this.swapBudget()) {
                    return false;
                }

                this.swapTo(minecraft, i, l);
                if (!this.cfg.fastCycle) {
                    return false;
                }
            }

            if (l >= this.nextSwapAt && this.actTick() >= this.placeFrom) {
                BlockHitResult blockHitResult1 = this.placeRay(minecraft, plan);
                if (blockHitResult1 == null) {
                    if (this.dbg) {
                        String string = String.valueOf(String.valueOf(plan.type));
                        this.debug(minecraft, "aim ray hit nothing (out of reach?) for " + string);
                    }

                    return false;
                } else {
                    boolean bl1 = this.lastRayWall;
                    BlockPos blockPos = blockHitResult1.getBlockPos();
                    BlockState blockState = minecraft.level.getBlockState(blockPos);
                    if (blockState.isAir() || blockState.getBlock() instanceof LiquidBlock) {
                        return false;
                    }

                    if (bl
                            ? this.isBase(blockState)
                            : placesAt(minecraft, blockHitResult1, plan.pos)
                                    && (blockPos.equals(plan.pos)
                                            || !this.unreliableSupport(blockPos, blockState))) {
                        if (bl) {
                            if (!blockPos.equals(plan.pos)) {
                                if (this.dbg) {
                                    String string11 = blockPos.toShortString();
                                    String string12 =
                                            String.valueOf(blockHitResult1.getDirection());
                                    String string13 = plan.pos.toShortString();
                                    String string14 = String.valueOf(plan.face);
                                    String string6 =
                                            String.valueOf(
                                                    String.format(
                                                            "%.2f",
                                                            this.aimError(minecraft, plan.aim)));
                                    String string5 = String.valueOf(string14);
                                    String string4 = String.valueOf(string13);
                                    String string3 = String.valueOf(string12);
                                    String string2 = String.valueOf(string11);
                                    this.debug(
                                            minecraft,
                                            "ray hits " + string2 + " " + string3 + " not base "
                                                    + string4 + " " + string5 + " err="
                                                    + string6);
                                }

                                return false;
                            }
                        } else if (!placesAt(minecraft, blockHitResult1, plan.pos)) {
                            if (this.dbg) {
                                this.debug(minecraft, "ray would put obsidian elsewhere");
                            }

                            return false;
                        }

                        BlockHitResult blockHitResult =
                                new BlockHitResult(
                                        blockHitResult1.getLocation(),
                                        blockHitResult1.getDirection(),
                                        blockPos,
                                        false);
                        boolean bl2 = !bl && this.surePlace(minecraft, plan);
                        if (!PlaceArbiter.tryPlace()) {
                            return false;
                        }

                        InteractionResult interactionResult =
                                minecraft.gameMode.useItemOn(
                                        minecraft.player, interactionHand, blockHitResult);
                        if (!interactionResult.consumesAction()) {
                            if (this.dbg) {
                                String string7 = String.valueOf(String.valueOf(plan.type));
                                this.debug(minecraft, "server/client refused " + string7);
                            }

                            return false;
                        } else {
                            Swings.use(minecraft.player, interactionHand);
                            if (bl1 && this.dbg) {
                                String string10 = String.valueOf(plan.type);
                                String string9 = String.valueOf(plan.pos.toShortString());
                                String string8 = String.valueOf(string10);
                                this.debug(minecraft, "through-wall place " + string8 + " " + string9);
                            }

                            this.placeTick = this.actTick();
                            this.spend();
                            this.lastActionAt = l;
                            this.lastSuccessAt = l;
                            this.noteRender(plan.pos, bl, l);
                            if (bl) {
                                Long long1 = (Long) this.recentPlaces.get(plan.pos);
                                if (long1 == null || l - long1 >= this.flightMs()) {
                                    this.recentPlaces.put(plan.pos, l);
                                }

                                this.lastCrystalBase = plan.pos;
                                this.lastCrystalAt = l;
                                this.unconfirmedPlaces.putIfAbsent(plan.pos, l);
                                this.lastCrystalTargetId =
                                        plan.target != null ? plan.target.getId() : -1;
                                if (plan.pos.equals(this.pendingObsidian)) {
                                    this.pendingObsidian = null;
                                }

                                this.nextPlaceAt =
                                        l + this.randMs(this.cfg.placeLo, this.cfg.placeHi);
                            } else {
                                this.obsVerdict = 0L;
                                if (bl2 && this.cfg.obsConfirmMs <= 0L) {
                                    this.pendingObsidian = null;
                                    this.unconfirmedObs = null;
                                    this.pendingUntil = this.unconfirmedUntil = 0L;
                                } else {
                                    this.pendingObsidian = plan.pos;
                                    this.unconfirmedObs = plan.pos;
                                    this.unconfirmedUntil =
                                            l + Math.max(this.cfg.obsConfirmMs, this.waitMs + 50L);
                                    this.pendingUntil = this.unconfirmedUntil;
                                }

                                this.nextObsidianAt =
                                        l + this.randMs(this.cfg.obsLo, this.cfg.obsHi);
                            }

                            return true;
                        }
                    } else {
                        if (this.dbg) {
                            String string1 = String.valueOf(String.valueOf(plan.type));
                            this.debug(minecraft, "ray hit an unusable block for " + string1);
                        }

                        return false;
                    }
                }
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private void noteGone(EndCrystal endCrystal, long l) {
        this.goneBoxes[this.goneNext] = endCrystal.getBoundingBox();
        this.goneAt[this.goneNext] = l;
        this.goneNext = (this.goneNext + 1) % this.goneBoxes.length;
    }

    static boolean lingering(AABB aABB) {
        CrystalAura crystalAura = INSTANCE;
        if (crystalAura == null) {
            return false;
        }

        long l = System.currentTimeMillis();

        for (int i = 0; i < crystalAura.goneBoxes.length; i++) {
            if (crystalAura.goneBoxes[i] != null
                    && l - crystalAura.goneAt[i] <= crystalAura.waitMs
                    && (crystalAura.boomAt <= crystalAura.goneAt[i] + 15L
                            || !crystalAura.blastSettled(l))
                    && crystalAura.goneBoxes[i].intersects(aABB)) {
                return true;
            }
        }

        return false;
    }

    private boolean surePlace(Minecraft minecraft, CrystalAura.Plan plan) {
        if (lingering(new AABB(plan.pos))) {
            return false;
        }

        AABB aABB = new AABB(plan.pos).inflate(1.2, 0.8, 1.2);

        for (Entity entity :
                minecraft.level.getEntities(minecraft.player, aABB.inflate(4.0), LIVE)) {
            if (entity.blocksBuilding
                    && (!(entity instanceof EndCrystal)
                            || !this.brokenIds.containsKey(entity.getId()))) {
                if (entity.getBoundingBox().intersects(aABB)) {
                    return false;
                }

                if (entity instanceof LivingEntity livingEntity) {
                    for (int i = 0; i <= this.arriveTicks() + 1; i++) {
                        if (TargetMotion.box(livingEntity, i).intersects(aABB)) {
                            return false;
                        }
                    }
                }
            }
        }

        return true;
    }

    private boolean canUse(Minecraft minecraft, Item item) {
        if (minecraft.player.getMainHandItem().is(item)) {
            return true;
        } else {
            return item == Items.END_CRYSTAL && minecraft.player.getOffhandItem().is(item)
                    ? true
                    : this.cfg.autoSwitch && this.findSlot(minecraft, item) != -1;
        }
    }

    private int findSlot(Minecraft minecraft, Item item) {
        for (int i = 0; i < 9; i++) {
            if (minecraft.player.getInventory().getItem(i).is(item)) {
                return i;
            }
        }

        return -1;
    }

    private void handleSwapBack(Minecraft minecraft, long l) {
        if (this.savedSlot >= 0 && minecraft.player != null) {
            if (!this.cfg.swapBack) {
                this.savedSlot = -1;
            } else if (!this.cfg.antiWeakness || !this.hasWeakness(minecraft)) {
                if (this.swapBackAt == 0L) {
                    this.swapBackAt = l + this.randMs(this.cfg.swapBackLo, this.cfg.swapBackHi);
                }

                if (l >= this.swapBackAt && this.swapBudget()) {
                    this.swapTick = this.actTick();
                    this.restoreSlotNow(minecraft);
                }
            }
        }
    }

    private void handleGappleSwitch(Minecraft minecraft, long l) {
        if (this.cfg.gappleSwitch && minecraft.player != null) {
            float f = minecraft.player.getHealth() + minecraft.player.getAbsorptionAmount();
            if (!(f > this.cfg.maxSelf)) {
                int i = this.findSlot(minecraft, Items.ENCHANTED_GOLDEN_APPLE);
                if (i == -1) {
                    i = this.findSlot(minecraft, Items.GOLDEN_APPLE);
                }

                if (i != -1) {
                    if (this.swapBudget() && l >= this.nextSwapAt) {
                        this.swapTo(minecraft, i, l);
                    }
                }
            }
        }
    }

    private boolean hasWeakness(Minecraft minecraft) {
        if (minecraft.player == null) {
            return false;
        }

        try {
            return minecraft.player.hasEffect(MobEffects.WEAKNESS);
        } catch (Throwable throwable) {
            return false;
        }
    }

    private void restoreSlotNow(Minecraft minecraft) {
        if (this.savedSlot >= 0 && minecraft.player != null) {
            InventoryHelper.setSelected(minecraft.player.getInventory(), this.savedSlot);
        }

        this.savedSlot = -1;
        this.swapBackAt = 0L;
    }

    private void onTickEnd() {
        this.attackSent = false;
        if (this.isEnabled()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null && minecraft.level != null) {
                this.captureSent(minecraft);
                this.sentValid = true;
                if (!this.engaged) {
                    this.earlySnap = null;
                    this.earlyArmed.set(false);
                } else {
                    try {
                        this.buildEarlySnap(minecraft);
                    } catch (Throwable throwable) {
                        this.earlySnap = null;
                        this.earlyArmed.set(false);
                    }
                }
            } else {
                this.sentValid = false;
                this.earlySnap = null;
                this.earlyArmed.set(false);
            }
        }
    }

    private void captureSent(Minecraft minecraft) {
        if (AimAssist.hasSilentRotation()) {
            this.sentYaw = LocalPlayerRotationState.tickServerYaw;
            this.sentPitch = LocalPlayerRotationState.tickServerPitch;
        } else {
            this.sentYaw = minecraft.player.getYRot();
            this.sentPitch = minecraft.player.getXRot();
        }
    }

    private boolean actedNow() {
        return this.breakTick == this.tick
                || this.placeTick == this.tick
                || this.swapTick == this.tick;
    }

    public static boolean suppressAttack() {
        if (AnchorAura.acted()) {
            return true;
        }

        CrystalAura crystalAura = INSTANCE;
        return crystalAura != null && crystalAura.isEnabled() && crystalAura.actedNow()
                ? true
                : (AnchorAura.on() || crystalAura != null && crystalAura.isEnabled())
                        && silentMisses();
    }

    private static boolean aimedAway() {
        return AimAssist.hasSilentRotation()
                || LocalPlayerRotationState.sentAny
                        && LocalPlayerRotationState.sentYaw
                                == LocalPlayerRotationState.tickServerYaw
                        && LocalPlayerRotationState.sentPitch
                                == LocalPlayerRotationState.tickServerPitch;
    }

    private static boolean silentMisses() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null
                && aimedAway()
                && minecraft.hitResult instanceof EntityHitResult entityHitResult) {
            AABB aABB = entityHitResult.getEntity().getBoundingBox();
            Vec3 vec3 = minecraft.player.getEyePosition();
            return !aABB.contains(vec3)
                    && aABB.clip(
                                    vec3,
                                    vec3.add(
                                            AimAssist.getRotationVector(
                                                            LocalPlayerRotationState
                                                                    .tickServerPitch,
                                                            LocalPlayerRotationState.tickServerYaw)
                                                    .scale(3.0)))
                            .isEmpty();
        } else {
            return false;
        }
    }

    private static boolean placeMisses() {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (localPlayer != null
                && Minecraft.getInstance().hitResult instanceof BlockHitResult blockHitResult
                && blockHitResult.getType() == Type.BLOCK) {
            ItemStack itemStack = localPlayer.getMainHandItem();
            if (!itemStack.is(Items.END_CRYSTAL) && !(itemStack.getItem() instanceof BlockItem)) {
                return false;
            }

            if (itemStack.getUseAnimation() != ItemUseAnimation.NONE
                    || localPlayer.getOffhandItem().getUseAnimation() != ItemUseAnimation.NONE) {
                return false;
            }

            if (shaky(
                    blockHitResult.getBlockPos(),
                    localPlayer.level().getBlockState(blockHitResult.getBlockPos()))) {
                return true;
            }

            if (!aimedAway()) {
                return false;
            }

            AABB aABB = new AABB(blockHitResult.getBlockPos());
            Vec3 vec3 = localPlayer.getEyePosition();
            return !aABB.contains(vec3)
                    && aABB.clip(
                                    vec3,
                                    vec3.add(
                                            AimAssist.getRotationVector(
                                                            LocalPlayerRotationState
                                                                    .tickServerPitch,
                                                            LocalPlayerRotationState.tickServerYaw)
                                                    .scale(
                                                            localPlayer.blockInteractionRange()
                                                                    + 1.0)))
                            .isEmpty();
        } else {
            return false;
        }
    }

    static boolean shaky(BlockPos blockPos, BlockState blockState) {
        CrystalAura crystalAura = INSTANCE;
        return crystalAura != null && crystalAura.unreliableSupport(blockPos, blockState);
    }

    public static boolean busy() {
        if (AnchorAura.owns()) {
            return true;
        }

        CrystalAura crystalAura = INSTANCE;
        return crystalAura != null
                && crystalAura.isEnabled()
                && crystalAura.engaged
                && (crystalAura.plan != null
                        || crystalAura.rotating
                        || System.currentTimeMillis() - crystalAura.lastPlanAt < 80L);
    }

    public static boolean suppressUse() {
        if (!PlaceArbiter.struck() && !AnchorAura.owns() && !AnchorAura.acted()) {
            CrystalAura crystalAura = INSTANCE;
            if (!AnchorAura.attacked()
                    && (crystalAura == null
                            || !crystalAura.isEnabled()
                            || !crystalAura.attackSent)) {
                if (!AnchorAura.on() && (crystalAura == null || !crystalAura.isEnabled())
                        || !silentMisses() && !placeMisses()) {
                    CrystalAura crystalAura1 = INSTANCE;
                    if (crystalAura1 == null || !crystalAura1.isEnabled()) {
                        return false;
                    }

                    if (crystalAura1.actedNow()) {
                        return true;
                    }

                    Minecraft minecraft = Minecraft.getInstance();
                    if (crystalAura1.rotating
                            && minecraft.player != null
                            && minecraft.hitResult instanceof BlockHitResult blockHitResult
                            && blockHitResult.getType() == Type.BLOCK) {
                        ItemStack itemStack = minecraft.player.getMainHandItem();
                        if ((itemStack.isEmpty()
                                        || itemStack.is(Items.END_CRYSTAL)
                                        || itemStack.getItem() instanceof BlockItem
                                        || itemStack.is(ItemTags.SWORDS))
                                && minecraft.player.getOffhandItem().getUseAnimation()
                                        == ItemUseAnimation.NONE) {
                            return true;
                        }
                    }

                    if (crystalAura1.engaged && crystalAura1.plan != null) {
                        Minecraft minecraft1 = Minecraft.getInstance();
                        if (minecraft1.player == null) {
                            return false;
                        } else {
                            ItemStack itemStack1 = minecraft1.player.getMainHandItem();
                            if (itemStack1.is(Items.END_CRYSTAL) || itemStack1.is(Items.OBSIDIAN)) {
                                return true;
                            } else {
                                return crystalAura1.rightClickMode && crystalAura1.cfg.autoSwitch
                                        ? itemStack1.getUseAnimation() == ItemUseAnimation.NONE
                                                && minecraft1
                                                                .player
                                                                .getOffhandItem()
                                                                .getUseAnimation()
                                                        == ItemUseAnimation.NONE
                                        : false;
                            }
                        }
                    } else {
                        return false;
                    }
                } else {
                    return true;
                }
            } else {
                return true;
            }
        } else {
            return true;
        }
    }

    private void onFrame() {
        if (this.isEnabled() && this.rotating) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null && minecraft.level != null) {
                AimAssist.setSilentRotation(this.curYaw, this.curPitch);
            } else {
                this.rotating = false;
            }
        }
    }

    private void rotateTick(Minecraft minecraft, long l, long m, double d) {
        if (minecraft.player == null) {
            this.rotating = false;
        } else {
            CrystalAura.Plan planx = this.plan;
            if (planx == null) {
                this.idleRotation(minecraft, l, d);
            } else {
                this.aimRotation(minecraft, planx, l, m, d);
            }
        }
    }

    private void idleRotation(Minecraft minecraft, long l, double d) {
        if (this.rotating) {
            if (KillAura.isActive() && KillAura.getTarget() != null && l - this.lastPlanAt >= 80L) {
                this.rotating = false;
            } else if (!this.releaseAim && l - this.lastPlanAt < 80L) {
                AimAssist.setSilentRotation(this.curYaw, this.curPitch);
            } else {
                this.returnToCamera(minecraft, d);
            }
        }
    }

    private void aimRotation(Minecraft minecraft, CrystalAura.Plan plan, long p, long q, double d) {
        if (!this.rotating) {
            boolean bl = AimAssist.hasSilentRotation();
            this.curYaw = bl ? this.sentYaw : minecraft.player.getYRot();
            this.curPitch = bl ? this.sentPitch : minecraft.player.getXRot();
            this.rotating = true;
        }

        Vec3 vec32 = minecraft.player.getDeltaMovement();
        Vec3 vec3 =
                minecraft
                        .player
                        .getEyePosition()
                        .add(vec32.x, minecraft.player.onGround() ? 0.0 : vec32.y, vec32.z);
        Vec3 vec31 = plan.aim;
        if (vec31 != null && !(vec31.subtract(vec3).lengthSqr() < 1.0E-6)) {
            float[] f = angles(vec3, vec31);
            float g = Mth.wrapDegrees(f[0] - this.curYaw);
            float h = Nums.clamp(f[1], -90.0F, 90.0F) - this.curPitch;
            double e = this.cfg.maxTurn * (d / 1000.0);
            double i = Math.sqrt(g * g + h * h);
            double j = i > e && i > 1.0E-6 ? e / i : 1.0;
            float k = this.curYaw + (float) (g * j);
            float l = Nums.clamp(this.curPitch + (float) (h * j), -90.0F, 90.0F);
            float[] m =
                    CustomRotations.shapeBox(
                            this,
                            this.curYaw,
                            this.curPitch,
                            vec3,
                            this.planBox(plan),
                            vec31,
                            k,
                            l);
            float n = LocalPlayerRotationState.freshTurn(RotationGcd.snapYaw(this.curYaw, m[0]));
            float o = RotationGcd.snapPitch(this.curPitch, Nums.clamp(m[1], -90.0F, 90.0F));
            this.curYaw = Mth.wrapDegrees(n);
            this.curPitch = o;
            AimAssist.setSilentRotation(this.curYaw, this.curPitch);
        }
    }

    private AABB planBox(CrystalAura.Plan plan) {
        if (plan.type == CrystalAura.PlanType.BREAK) {
            if (plan.crystal == null) {
                return null;
            }

            AABB aABB = plan.crystal.getBoundingBox().deflate(0.05);
            return plan.aim != null && plan.tight
                    ? new AABB(plan.aim, plan.aim).inflate(0.12)
                    : aABB;
        } else if (plan.tight && plan.aim != null) {
            return new AABB(plan.aim, plan.aim).inflate(0.06);
        } else if (plan.type == CrystalAura.PlanType.CLEAR) {
            return RotationEngine.faceBox(plan.pos, Direction.UP);
        } else {
            return plan.clickPos != null && plan.face != null
                    ? RotationEngine.faceBox(plan.clickPos, plan.face)
                    : null;
        }
    }

    private void returnToCamera(Minecraft minecraft, double d) {
        float f = minecraft.player.getYRot();
        float g = minecraft.player.getXRot();
        float h = Mth.wrapDegrees(f - this.curYaw);
        float i = Mth.wrapDegrees(g - this.curPitch);
        if (Math.abs(h) < 0.5F && Math.abs(i) < 0.5F) {
            this.rotating = false;
            AimAssist.clearSilentRotation();
        } else {
            float[] j = CustomRotations.shape(this, this.curYaw, this.curPitch, f, g, f, g);
            this.curYaw = Mth.wrapDegrees(j[0]);
            this.curPitch = Nums.clamp(j[1], -90.0F, 90.0F);
            AimAssist.setSilentRotation(this.curYaw, this.curPitch);
            AimAssist.clearSilentRotation();
        }
    }

    private static final class Cand {
        BlockPos base;
        boolean fresh;
        BlockPos clickPos;
        Direction face;
        Vec3 aim;
        float ub;
        float sortKey;
        float bound;
        float t;
        float s;
        float score;
        float opens;
        float pull;
        float turn;
        float yawTurn;
        long id;
        boolean clear;
        boolean tight;
    }

    private static final class Cfg {
        float targetRange = 9.0F;
        float breakRange = 4.5F;
        float minDmg = 6.0F;
        float maxSelf = 8.0F;
        float margin = 2.0F;
        boolean antiSuicide = true;
        boolean placeObs = true;
        boolean autoSwitch = true;
        boolean swapBack = true;
        boolean instantBreak = true;
        boolean pauseIneffective = false;
        int maxTurn = 1800;
        int actionsPerTick = 1;
        boolean pingComp = true;
        long obsLo;
        long obsHi;
        long placeLo;
        long placeHi;
        long breakLo;
        long breakHi;
        long swapLo;
        long swapHi;
        long swapBackLo = 50L;
        long swapBackHi = 100L;
        float facePlaceHealth = 6.0F;
        boolean overrideSelfDmg = false;
        float minDmgFactor = 0.0F;
        boolean pauseMining = false;
        boolean pauseEating = true;
        boolean pauseInventory = true;
        boolean grimBreakRange = false;
        boolean grimStrict = true;
        boolean antiTotem = true;
        long obsConfirmMs = 0L;
        boolean assumeBestArmor = false;
        String targetSort = "Damage";
        boolean ignoreNaked = false;
        boolean swingOnce = false;
        boolean onlyBreakingSurround = false;
        int predictTicks = 0;
        boolean minimizeSelfDmg = false;
        boolean gappleSwitch = false;
        boolean antiWeakness = false;
        boolean fastCycle = true;
        boolean fastest = false;
        boolean fullDamage = false;
        boolean clearFire = true;
        boolean breakCover = true;
        boolean earlySpawn = false;
        boolean explosionRemove = true;
        int scanRadius = 4;
        int evalLimit = 32;
        float placeRange = 4.0F;
        boolean throughWalls = false;
        boolean breakThroughWalls = false;
        float wallRange = 3.0F;

    }

    private static final class EarlySnap {
        BlockPos base;
        long expires;
        int targetId;
        float tDmg;
        float sDmg;
        boolean swing;
    }

    private record Fx(BlockPos pos, boolean crystal, long at) {}

    private static final class Pend {
        long until;
        float tgt;
        float self;
    }

    private static final class Plan {
        CrystalAura.PlanType type;
        long id;
        BlockPos pos;
        BlockPos clickPos;
        Direction face;
        EndCrystal crystal;
        LivingEntity target;
        Vec3 aim;
        float targetDmg;
        float selfDmg;
        float score;
        boolean lethal;
        boolean tight;
        boolean waiting;
    }

    private enum PlanType {
        BREAK,
        CRYSTAL,
        OBSIDIAN,
        CLEAR;

        private static CrystalAura.PlanType[] $values() {
            return new CrystalAura.PlanType[] {BREAK, CRYSTAL, OBSIDIAN, CLEAR};
        }

    }

    private static final class RayCtx {
        Level level;
        CollisionContext cc;
        Vec3 from;
        Vec3 to;
        Vec3 soft;
    }

    private static final class Scan {
        LivingEntity target;
        Vec3 eyes;
        Vec3 tpos;
        double reachSqr;
        double breakSqr;
        float reach;
        float tHealth;
        float myHp;
        float realHealth;
        float minDmg;
        float maxSelf;
        float margin;
        boolean antiSuicide;
        boolean haveObsidian;
        boolean obsidianBusy;
        boolean inFlight;
        long now;
        List<Entity> ents;
        Vec3 from;
        Vec3 atCrystal;
        Vec3 atFresh;
        float room;
        double spare;
        final AABB[] placeBoxes = new AABB[2];
        final AABB[] freshBoxes = new AABB[2];
        AABB nowBox;
    }

    private record Win(long at, float raw) {}
}
