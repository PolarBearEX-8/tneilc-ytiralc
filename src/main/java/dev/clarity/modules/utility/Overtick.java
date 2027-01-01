package dev.clarity.modules.utility;

import net.minecraft.core.Holder;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import com.mojang.blaze3d.vertex.PoseStack;
import it.unimi.dsi.fastutil.ints.IntListIterator;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import dev.clarity.PerPacketEvents;
import dev.clarity.WorldRenderEvent;
import dev.clarity.compat.GLFW;
import dev.clarity.event.EventPacketReceive;
import dev.clarity.keybind.KeybindHandler;
import dev.clarity.modules.ModuleBase;
import dev.clarity.render.glow.GlowBoxes;
import dev.clarity.util.ClarityRenderUtils;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundDisconnectPacket;
import net.minecraft.network.protocol.common.ClientboundPingPacket;
import net.minecraft.network.protocol.game.ClientboundAddEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import net.minecraft.network.protocol.game.ClientboundBlockEventPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundCooldownPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundForgetLevelChunkPacket;
import net.minecraft.network.protocol.game.ClientboundGameEventPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveMobEffectPacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.network.protocol.game.ClientboundSetPlayerInventoryPacket;
import net.minecraft.network.protocol.game.ClientboundSwingAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket.AttributeSnapshot;
import net.minecraft.network.syncher.SynchedEntityData.DataValue;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class Overtick extends ModuleBase {
    private static final int KIND_NONE = 0;
    private static final int KIND_CHAT = 1;
    private static final int KIND_PLAYERCHAT = 2;
    private static final int KIND_DISCONNECT = 3;
    private static final int KIND_COSMETIC = 4;
    private static final int KIND_KEEPALIVE = 5;
    private static final int KIND_RESPAWN = 6;
    private static final int KIND_TP = 7;
    private static final int KIND_ANIMATE = 8;
    private static final int CAT_TRANSACTION = 1;
    private static final int CAT_MOVE = 2;
    private static final int CAT_LIFECYCLE = 4;
    private static final int CAT_STATE = 8;
    private static final int CAT_VELOCITY = 16;
    private static final int CAT_BLOCKS = 32;
    private static final int CAT_GAMESTATE = 64;
    private static final int CAT_INVENTORY = 128;
    private static final int CAT_ENTITYEVENT = 256;
    private static final int CAT_HEALTH = 512;
    private static final int CAT_XP = 1024;
    private static final int CAT_COOLDOWN = 2048;
    private static final int CAT_HELD = 4096;
    private static final int CAT_CAMERA = 8192;
    private static final int CAT_COMBAT = 16384;
    private static final Map<Class, Integer> CLASS_INFO = new HashMap<>();
    private static final long NO_CHUNK = Long.MIN_VALUE;
    private static final int FAR_CHUNKS = 2;
    private static final int INVENTORY_SLOTS = 43;
    private final Object lock = new Object();
    private final ArrayDeque<Overtick.Entry> queue = new ArrayDeque<>();
    private final Set<Integer> heldAdds = new HashSet<>();
    private final Map<Long, Integer> heldChunks = new HashMap<>();
    private final int[] heldSlots = new int[43];
    private final Map<Long, Long> earlyChunks = new HashMap<>();
    private final Map<Long, Long> earlySections = new HashMap<>();
    private final Map<Long, BlockState> serverBlocks = new HashMap<>();
    private final OvertickGhosts ghosts = new OvertickGhosts();
    private volatile List<AABB> differing = List.of();
    private volatile boolean holding = false;
    private boolean barrier = false;
    private long nextSeq = 1L;
    private long releasedSeq = 0L;
    private long releasedPing = 0L;
    private int heldFood = 0;
    private int shownFood = 20;
    private int pingArrivals = 0;
    private volatile boolean elytraStopHeld = false;
    private boolean flowing = false;
    private long flowStartReal = 0L;
    private long flowStartQueue = 0L;
    private int flowSpeedOverride = 0;
    private boolean tickingActive = false;
    private int pingCount = 0;
    private boolean inUpDownDelay = false;
    private int delayPings = 0;
    private boolean jetpackKeyHeld = false;
    private int jetpackPings = 0;
    private boolean steadyReleasing = false;
    private boolean releaseKeyWasDown = false;
    private String lastMode = "";
    private long lastKeyMs = 0L;
    private ClientPacketListener lastConnection = null;
    private ResourceKey lastDimension = null;
    private volatile int enabledMask = 0;
    private volatile int neverMask = 0;
    private volatile int overrideMask = 0;
    private volatile String releaseModeStr = "Flow";
    private volatile int selfId = -1;
    private volatile boolean flagDisables = true;
    private final WorldRenderEvent.Listener renderListener = this::onWorldRender;
    private static final Set<Holder<Attribute>> FREE_ATTRIBUTES =
            Set.of(
                    Attributes.ATTACK_DAMAGE,
                    Attributes.ATTACK_SPEED,
                    Attributes.ATTACK_KNOCKBACK,
                    Attributes.SWEEPING_DAMAGE_RATIO,
                    Attributes.MAX_HEALTH,
                    Attributes.MAX_ABSORPTION,
                    Attributes.ARMOR,
                    Attributes.ARMOR_TOUGHNESS,
                    Attributes.LUCK);
    public static final int MASK_LAUNCH = 17;

    private static Class safeClass(String string) {
        try {
            return Class.forName(string);
        } catch (Throwable throwable) {
            return null;
        }
    }

    private static void reg(Class class_, int i, int j) {
        if (class_ != null) {
            CLASS_INFO.put(class_, i & 0xFF | j << 8);
        }
    }

    public void setOverrideMask(int i) {
        this.overrideMask = i;
    }

    public void clearOverrideMask() {
        this.overrideMask = 0;
    }

    public Overtick() {
        super("Overtick", "utility");
        PerPacketEvents.register(this::onPacketReceive);
    }

    private String mode() {
        return (String) this.getSetting("Release Mode", "Flow");
    }

    private int flowSpeed() {
        return (Integer) this.getSetting("Flow Speed", 3);
    }

    private int releaseSpeed() {
        return (Integer) this.getSetting("Release Speed", 2);
    }

    private int interval() {
        return (Integer) this.getSetting("Interval", 5);
    }

    private int delay() {
        return (Integer) this.getSetting("Delay", 10);
    }

    private boolean disableOnFlag() {
        return (Boolean) this.getSetting("Disable On Flag", true);
    }

    private boolean disableOnDeath() {
        return (Boolean) this.getSetting("Disable On Death", true);
    }

    private boolean disableOnConnect() {
        return (Boolean) this.getSetting("Disable On Connect", true);
    }

    private boolean disableOnDim() {
        return (Boolean) this.getSetting("Disable On Dimension Change", true);
    }

    private int queueTimeout() {
        return (Integer) this.getSetting("Queue Timeout", 29);
    }

    private boolean flushAllOnTimeout() {
        return (Boolean) this.getSetting("Flush All On Timeout", false);
    }

    private boolean safeReleaseOnTimeout() {
        return (Boolean) this.getSetting("Safe Release On Timeout", true);
    }

    private boolean ghostEnabled() {
        return (Boolean) this.getSetting("Ghost Entities", true);
    }

    private boolean ghostEsp() {
        return (Boolean) this.getSetting("Ghost ESP", true);
    }

    private String ghostStyle() {
        return (String) this.getSetting("Ghost Style", "Player Copy");
    }

    private int ghostAlpha() {
        return (Integer) this.getSetting("Ghost Alpha", 60);
    }

    private float ghostOpacity() {
        return (Float) this.getSetting("Ghost Opacity", 0.6F);
    }

    private String ghostColor() {
        return (String) this.getSetting("Ghost Color", "#64b4ff");
    }

    private boolean advanced() {
        return (Boolean) this.getSetting("Advanced Packet Control", false);
    }

    private int getReleaseKey() {
        String string = (String) this.getSetting("Release Key", "NONE");
        return string != null && !string.isEmpty() && !string.equals("NONE")
                ? KeybindHandler.glfwKeyCode(string)
                : -1;
    }

    private void refreshRuntime() {
        int s = 0;
        if (this.advanced()) {
            if ((Boolean) this.getSetting("Queue Transactions", true)) {
                s |= 1;
            }

            if ((Boolean) this.getSetting("Queue Entity Movement", true)) {
                s |= 2;
            }

            if ((Boolean) this.getSetting("Queue Entity Lifecycle", true)) {
                s |= 4;
            }

            if ((Boolean) this.getSetting("Queue Entity State", true)) {
                s |= 8;
            }

            if ((Boolean) this.getSetting("Queue Velocity", true)) {
                s |= 16;
            }

            if ((Boolean) this.getSetting("Queue Blocks", true)) {
                s |= 32;
            }

            if ((Boolean) this.getSetting("Queue Game State", true)) {
                s |= 64;
            }

            if ((Boolean) this.getSetting("Queue Inventory", true)) {
                s |= 128;
            }

            if ((Boolean) this.getSetting("Queue Entity Events", true)) {
                s |= 256;
            }

            if ((Boolean) this.getSetting("Queue Health", true)) {
                s |= 512;
            }

            if ((Boolean) this.getSetting("Queue Experience", true)) {
                s |= 1024;
            }

            if ((Boolean) this.getSetting("Queue Cooldowns", true)) {
                s |= 2048;
            }

            if ((Boolean) this.getSetting("Queue Held Slot", true)) {
                s |= 4096;
            }

            if ((Boolean) this.getSetting("Queue Camera", false)) {
                s |= 8192;
            }

            if ((Boolean) this.getSetting("Queue Combat Events", false)) {
                s |= 16384;
            }
        } else {
            s = 255;
        }

        int i = this.overrideMask;
        this.enabledMask = i != 0 ? i : s;
        int t = 0;
        if (this.advanced()) {
            if ((Boolean) this.getSetting("Never Queue Inventory", false)) {
                t |= 128;
            }

            if ((Boolean) this.getSetting("Never Queue Velocity", false)) {
                t |= 16;
            }

            if ((Boolean) this.getSetting("Never Queue Blocks", false)) {
                t |= 32;
            }
        }

        this.neverMask = t;
        this.releaseModeStr = this.mode();
        this.flagDisables = this.disableOnFlag();

        try {
            this.selfId =
                    Minecraft.getInstance().player != null
                            ? Minecraft.getInstance().player.getId()
                            : -1;
        } catch (Exception exception) {
            this.selfId = -1;
        }
    }

    @Override
    public void onEnable() {
        Minecraft minecraft = Minecraft.getInstance();
        this.flowing = false;
        this.flowStartReal = 0L;
        this.flowStartQueue = 0L;
        this.flowSpeedOverride = 0;
        this.tickingActive = this.inUpDownDelay = this.steadyReleasing = false;
        this.pingCount = this.delayPings = this.jetpackPings = 0;
        this.jetpackKeyHeld = false;
        this.releaseKeyWasDown = false;
        this.lastMode = "";
        this.lastKeyMs = 0L;
        this.lastConnection = minecraft.getConnection();
        this.lastDimension = minecraft.level != null ? minecraft.level.dimension() : null;
        this.refreshRuntime();
        synchronized (this.lock) {
            this.queue.clear();
            this.forgetHeld();
            this.earlyChunks.clear();
            this.earlySections.clear();
            this.barrier = false;
            this.pingArrivals = 0;
            this.shownFood =
                    minecraft.player != null ? minecraft.player.getFoodData().getFoodLevel() : 20;
            this.holding = true;
        }

        WorldRenderEvent.register(this.renderListener);
    }

    @Override
    public void onDisable() {
        WorldRenderEvent.unregister(this.renderListener);
        this.drain(true);
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null
                && minecraft.level != null
                && minecraft.player.connection != null) {
            this.refreshRuntime();
            if (this.disableOnDeath() && minecraft.player.isDeadOrDying()) {
                this.setEnabled(false);
            } else {
                ClientPacketListener clientPacketListener = minecraft.getConnection();
                if (clientPacketListener != this.lastConnection) {
                    if (this.disableOnConnect() && this.lastConnection != null) {
                        this.setEnabled(false);
                        return;
                    }

                    this.lastConnection = clientPacketListener;
                }

                var resourceKey = minecraft.level.dimension();
                if (!Objects.equals(resourceKey, this.lastDimension)) {
                    if (this.disableOnDim() && this.lastDimension != null) {
                        this.setEnabled(false);
                        return;
                    }

                    this.lastDimension = resourceKey;
                }

                this.ghosts.tick(minecraft);
                this.handleReleaseKey();
                this.jetpackKeyHeld =
                        "Jetpack".equals(this.releaseModeStr) && this.releaseKeyWasDown;
                int i;
                synchronized (this.lock) {
                    i = this.pingArrivals;
                    this.pingArrivals = 0;
                }

                for (int j = 0; j < i && this.holding; j++) {
                    this.onPingHeld();
                }

                if (this.holding) {
                    this.releaseNearTerrain(minecraft);
                    if (this.steadyReleasing && "Steady".equals(this.releaseModeStr)) {
                        this.release(Math.max(1, this.releaseSpeed()));
                    }

                    if (this.flowing) {
                        int k =
                                this.flowSpeedOverride > 0
                                        ? this.flowSpeedOverride
                                        : Math.max(1, this.flowSpeed());
                        this.releaseUntil(
                                this.flowStartQueue
                                        + (System.currentTimeMillis() - this.flowStartReal) * k);
                    }

                    this.checkTimeout();
                    this.refreshBlockDiff(minecraft);
                }
            }
        } else {
            if (this.isEnabled()) {
                this.setEnabled(false);
            }
        }
    }

    private void checkTimeout() {
        int i = this.queueTimeout();
        if (i > 0) {
            Overtick.Entry entry;
            synchronized (this.lock) {
                entry = (Overtick.Entry) this.queue.peekFirst();
            }

            long l = System.currentTimeMillis() - i * 1000L;
            if (entry != null && entry.ts <= l) {
                if (this.safeReleaseOnTimeout()) {
                    if (!this.flowing) {
                        this.startFlow(1);
                    }
                } else if (this.flushAllOnTimeout()) {
                    this.flushAll();
                } else {
                    this.releaseUntil(l);
                }
            }
        }
    }

    private void handleReleaseKey() {
        int i = this.getReleaseKey();
        if (i <= 0) {
            this.releaseKeyWasDown = false;
        } else {
            boolean bl = GLFW.glfwGetKey(Minecraft.getInstance().getWindow().handle(), i) == 1;
            boolean bl1 = bl && !this.releaseKeyWasDown;
            boolean bl2 = !bl && this.releaseKeyWasDown;
            this.releaseKeyWasDown = bl;
            String string = this.releaseModeStr;
            if (!string.equals(this.lastMode)) {
                this.resetToggle();
                this.lastMode = string;
            }

            if (bl1) {
                switch (string) {
                    case "Flow":
                        this.startFlow();
                        break;
                    case "Steady":
                        this.steadyReleasing = true;
                        break;
                    case "Jetpack":
                        this.flushAll();
                        break;
                    case "Tick":
                        this.tickingActive = !this.tickingActive;
                        this.pingCount = 0;
                        break;
                    case "One by One":
                        if (this.debounce()) {
                            if (!this.hasExplosion()) {
                                this.flushAll();
                            } else {
                                this.releaseOne();
                                if (!this.hasExplosion()) {
                                    this.flushAll();
                                }
                            }
                        }
                        break;
                    case "Up/Down":
                        if (this.debounce() && !this.inUpDownDelay) {
                            this.releaseUpPhase();
                            if (this.hasExplosion()) {
                                this.inUpDownDelay = true;
                                this.delayPings = 0;
                            } else {
                                this.flushAll();
                            }
                        }
                        break;
                    default:
                        if (this.debounce()) {
                            this.flushAll();
                        }
                }
            }

            if (bl2) {
                if ("Flow".equals(string)) {
                    this.flowing = false;
                    this.flowSpeedOverride = 0;
                }

                if ("Steady".equals(string)) {
                    this.steadyReleasing = false;
                }
            }
        }
    }

    private boolean debounce() {
        long l = System.currentTimeMillis();
        if (l - this.lastKeyMs < 250L) {
            return false;
        }

        this.lastKeyMs = l;
        return true;
    }

    private void startFlow() {
        this.startFlow(0);
    }

    private void startFlow(int i) {
        Overtick.Entry entry;
        synchronized (this.lock) {
            entry = (Overtick.Entry) this.queue.peekFirst();
        }

        this.flowing = entry != null;
        this.flowSpeedOverride = this.flowing ? Math.max(0, i) : 0;
        if (this.flowing) {
            this.flowStartReal = System.currentTimeMillis();
            this.flowStartQueue = entry.ts;
        }
    }

    private void resetToggle() {
        this.tickingActive = false;
        this.pingCount = 0;
        this.delayPings = 0;
        this.jetpackPings = 0;
        this.inUpDownDelay = false;
    }

    private void onPingHeld() {
        String string = this.releaseModeStr;
        if (!string.equals(this.lastMode)) {
            this.resetToggle();
            this.lastMode = string;
        }

        if ("Tick".equals(string) && this.tickingActive) {
            if (++this.pingCount >= Math.max(1, this.interval())) {
                this.pingCount = 0;
                if (!this.releaseOne()) {
                    this.tickingActive = false;
                    this.flushAll();
                }
            }
        } else if ("Jetpack".equals(string)) {
            if (!this.jetpackKeyHeld) {
                this.jetpackPings = 0;
                return;
            }

            if (++this.jetpackPings >= Math.max(1, this.interval())) {
                this.jetpackPings = 0;
                if (!this.releaseOne()) {
                    this.flushAll();
                }
            }
        } else if ("Up/Down".equals(string)
                && this.inUpDownDelay
                && ++this.delayPings >= Math.max(1, this.delay())) {
            this.inUpDownDelay = false;
            this.delayPings = 0;
            this.setEnabled(false);
        }
    }

    private void onPacketReceive(EventPacketReceive eventPacketReceive) {
        if (this.holding && !eventPacketReceive.isCancelled()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null && minecraft.level != null) {
                Packet packet = eventPacketReceive.getPacket();
                if (packet.type().flow() == PacketFlow.CLIENTBOUND) {
                    ArrayList<Packet> arrayList = new ArrayList<>(2);
                    boolean bl = false;
                    synchronized (this.lock) {
                        if (!this.holding) {
                            return;
                        }

                        if (packet instanceof ClientboundBundlePacket clientboundBundlePacket) {
                            for (Packet packet1 : clientboundBundlePacket.subPackets()) {
                                bl |= !this.routeInto(packet1, minecraft, arrayList);
                            }
                        } else {
                            bl = !this.routeInto(packet, minecraft, arrayList);
                        }
                    }

                    if (bl) {
                        eventPacketReceive.cancel();

                        for (Packet packet2 : (Iterable<Packet>) arrayList) {
                            replay(packet2);
                        }
                    }
                }
            }
        }
    }

    private boolean routeInto(Packet packet, Minecraft minecraft, List<Packet> list) {
        Packet packet1;
        try {
            packet1 = this.route(packet, minecraft);
        } catch (RuntimeException runtimeException) {
            this.hold(packet);
            packet1 = null;
        }

        if (packet1 != null) {
            list.add(packet1);
        }

        return packet1 == packet;
    }

    private boolean on(int i) {
        return (i & this.neverMask) == 0 && (i & this.enabledMask) != 0;
    }

    private Packet route(Packet packet, Minecraft minecraft) {
        if (this.barrier) {
            return packet instanceof ClientboundDisconnectPacket ? packet : this.hold(packet);
        }

        Integer integer = (Integer) CLASS_INFO.get(packet.getClass());
        if (integer == null) {
            return packet;
        }

        int i = integer & 0xFF;
        int j = integer >>> 8;
        if (i != 7 && i != 6) {
            if (i == 8) {
                if (packet instanceof ClientboundAnimatePacket clientboundAnimatePacket
                        && this.heldAdds.contains(clientboundAnimatePacket.getId())) {
                    return this.hold(packet);
                } else if (packet
                                instanceof
                                ClientboundSwingAnimationPacket clientboundSwingAnimationPacket
                        && this.heldAdds.contains(clientboundSwingAnimationPacket.entityId())) {
                    return this.hold(packet);
                } else {
                    this.ghosts.offer(packet, 0L);
                    return packet;
                }
            } else if (i == 0 && j != 0) {
                boolean bl = this.on(1);
                if (packet instanceof ClientboundPingPacket) {
                    if (!bl) {
                        return packet;
                    }

                    this.pingArrivals++;
                    return this.hold(packet);
                } else if (packet
                        instanceof ClientboundSetHealthPacket clientboundSetHealthPacket) {
                    return this.on(512)
                            ? this.hold(packet)
                            : (bl ? this.routeHealth(clientboundSetHealthPacket) : packet);
                } else if (packet instanceof ClientboundCooldownPacket clientboundCooldownPacket) {
                    return !this.on(2048) && (!bl || clientboundCooldownPacket.duration() != 0)
                            ? packet
                            : this.hold(packet);
                } else if (packet
                        instanceof ClientboundEntityEventPacket clientboundEntityEventPacket) {
                    if (!this.on(256)
                            && (!bl
                                    || clientboundEntityEventPacket.getEventId() != 9
                                    || clientboundEntityEventPacket.getEntity(minecraft.level)
                                            != minecraft.player)) {
                        this.ghosts.offer(packet, 0L);
                        return packet;
                    } else {
                        return this.hold(packet);
                    }
                } else if (!this.on(j)) {
                    if (j != 2) {
                        this.ghosts.offer(packet, 0L);
                    }

                    return packet;
                } else {
                    return switch (j) {
                        case 2 -> this.holdEntity(packet);
                        case 4 -> this.routeLifecycle(packet, minecraft);
                        case 8 -> this.routeState(packet, minecraft);
                        case 16 ->
                                packet instanceof ClientboundExplodePacket
                                        ? packet
                                        : this.hold(packet);
                        case 32 -> this.routeTerrain(packet, minecraft);
                        case 64 -> {
                            if (packet
                                            instanceof
                                            ClientboundGameEventPacket clientboundGameEventPacket
                                    && clientboundGameEventPacket.getEvent()
                                            != ClientboundGameEventPacket.CHANGE_GAME_MODE) {
                                yield packet;
                            }

                            yield this.hold(packet);
                        }
                        case 128 -> this.routeInventory(packet, minecraft);
                        default -> this.hold(packet);
                    };
                }
            } else {
                return packet;
            }
        } else {
            return this.flushPoint(packet, minecraft, i == 7 && this.flagDisables);
        }
    }

    private Packet flushPoint(Packet packet, Minecraft minecraft, boolean bl) {
        boolean bl1 = this.queue.isEmpty();
        if (!bl1) {
            this.hold(packet);
            this.barrier = true;
        }

        if (!bl1 || bl) {
            minecraft.execute(
                    () -> {
                        if (this.holding) {
                            if (bl) {
                                this.setEnabled(false);
                            } else {
                                this.flushAll();
                            }
                        }
                    });
        }

        return bl1 ? packet : null;
    }

    private Packet hold(Packet packet) {
        this.add(new Overtick.Entry(packet));
        return null;
    }

    private void add(Overtick.Entry entry) {
        entry.seq = this.nextSeq++;
        this.queue.addLast(entry);
    }

    private Packet holdEntity(Packet packet) {
        this.hold(packet);
        this.ghosts.offer(packet, this.nextSeq - 1L);
        return null;
    }

    private Packet routeHealth(ClientboundSetHealthPacket clientboundSetHealthPacket) {
        if (this.heldFood == 0
                && foodStep(clientboundSetHealthPacket.getFood()) == foodStep(this.shownFood)) {
            this.shownFood = clientboundSetHealthPacket.getFood();
            return clientboundSetHealthPacket;
        } else {
            Overtick.Entry entry = new Overtick.Entry(clientboundSetHealthPacket);
            entry.food = true;
            this.heldFood++;
            this.add(entry);
            return new ClientboundSetHealthPacket(
                    clientboundSetHealthPacket.getHealth(),
                    this.shownFood,
                    clientboundSetHealthPacket.getSaturation());
        }
    }

    private static int foodStep(int i) {
        return i <= 6 ? 0 : (i < 20 ? 1 : 2);
    }

    private Packet routeLifecycle(Packet packet, Minecraft minecraft) {
        if (packet instanceof ClientboundAddEntityPacket clientboundAddEntityPacket) {
            Overtick.Entry entry = new Overtick.Entry(packet);
            entry.addId = clientboundAddEntityPacket.getId();
            this.heldAdds.add(clientboundAddEntityPacket.getId());
            this.add(entry);
            this.ghosts.offer(packet, entry.seq);
            return null;
        } else if (packet
                instanceof ClientboundRemoveEntitiesPacket clientboundRemoveEntitiesPacket) {
            this.ghosts.offer(packet, 0L);
            ArrayList arrayList = new ArrayList<>();
            ArrayList arrayList1 = new ArrayList<>();
            IntListIterator intListIterator =
                    clientboundRemoveEntitiesPacket.entityIds().iterator();

            while (intListIterator.hasNext()) {
                int i = (Integer) intListIterator.next();
                (this.removalMatters(i, minecraft) ? arrayList : arrayList1).add(i);
            }

            if (arrayList.isEmpty()) {
                return packet;
            }

            this.hold(
                    (Packet)
                            (arrayList1.isEmpty()
                                    ? packet
                                    : new ClientboundRemoveEntitiesPacket(ints(arrayList))));
            return arrayList1.isEmpty()
                    ? null
                    : new ClientboundRemoveEntitiesPacket(ints(arrayList1));
        } else {
            return this.hold(packet);
        }
    }

    private static int[] ints(List<Integer> list) {
        return list.stream().mapToInt(Integer::intValue).toArray();
    }

    private boolean removalMatters(int i, Minecraft minecraft) {
        if (this.heldAdds.contains(i)) {
            return true;
        }

        Entity entity = minecraft.level.getEntity(i);
        return entity == null
                ? false
                : entity instanceof FireworkRocketEntity
                        || entity.hasIndirectPassenger(minecraft.player)
                        || entity.canBeCollidedWith(minecraft.player);
    }

    private Packet routeState(Packet packet, Minecraft minecraft) {
        if (packet instanceof ClientboundSetEntityDataPacket clientboundSetEntityDataPacket) {
            return this.routeData(clientboundSetEntityDataPacket, minecraft);
        } else if (packet instanceof ClientboundSetEquipmentPacket clientboundSetEquipmentPacket) {
            return this.routeCosmetic(packet, clientboundSetEquipmentPacket.getEntity());
        } else if (packet
                instanceof ClientboundUpdateMobEffectPacket clientboundUpdateMobEffectPacket) {
            return this.routeCosmetic(packet, clientboundUpdateMobEffectPacket.getEntityId());
        } else if (packet
                instanceof ClientboundRemoveMobEffectPacket clientboundRemoveMobEffectPacket) {
            return this.routeCosmetic(packet, clientboundRemoveMobEffectPacket.entityId());
        } else if (packet
                instanceof ClientboundUpdateAttributesPacket clientboundUpdateAttributesPacket) {
            return clientboundUpdateAttributesPacket.getEntityId() == this.selfId
                    ? this.routeSelfAttributes(clientboundUpdateAttributesPacket)
                    : this.holdEntity(packet);
        } else {
            return this.hold(packet);
        }
    }

    private Packet routeCosmetic(Packet packet, int i) {
        if (i != this.selfId && !this.heldAdds.contains(i)) {
            this.ghosts.offer(packet, 0L);
            return packet;
        } else {
            return this.holdEntity(packet);
        }
    }

    private Packet routeData(
            ClientboundSetEntityDataPacket clientboundSetEntityDataPacket, Minecraft minecraft) {
        int i = clientboundSetEntityDataPacket.id();
        boolean bl = i == this.selfId;
        Object object = bl ? minecraft.player : minecraft.level.getEntity(i);
        if (bl || !this.heldAdds.contains(i) && object instanceof LivingEntity) {
            boolean bl1 = object instanceof Player;
            ArrayList<SynchedEntityData.DataValue<?>> arrayList = new ArrayList<>();
            ArrayList arrayList1 = new ArrayList<>();

            for (DataValue dataValue : clientboundSetEntityDataPacket.packedItems()) {
                (dataMatters(dataValue.id(), bl, bl1) ? arrayList : arrayList1).add(dataValue);
            }

            if (bl) {
                this.noteGliding(arrayList, minecraft);
            }

            if (arrayList.isEmpty()) {
                this.ghosts.offer(clientboundSetEntityDataPacket, 0L);
                return clientboundSetEntityDataPacket;
            }

            if (arrayList1.isEmpty()) {
                return this.holdEntity(clientboundSetEntityDataPacket);
            }

            this.holdEntity(new ClientboundSetEntityDataPacket(i, arrayList));
            ClientboundSetEntityDataPacket clientboundSetEntityDataPacket1 =
                    new ClientboundSetEntityDataPacket(i, arrayList1);
            this.ghosts.offer(clientboundSetEntityDataPacket1, 0L);
            return clientboundSetEntityDataPacket1;
        } else {
            return this.holdEntity(clientboundSetEntityDataPacket);
        }
    }

    private static boolean dataMatters(int i, boolean bl, boolean bl1) {
        if (i == 0 || i == 6) {
            return true;
        } else {
            return bl ? i == 5 || i == 7 || i == 8 || i == 14 : !bl1 && (i == 5 || i > 14);
        }
    }

    private void noteGliding(List<SynchedEntityData.DataValue<?>> list, Minecraft minecraft) {
        for (DataValue<?> dataValue : list) {
            if (dataValue.id() == 0 && dataValue.value() instanceof Byte byte_) {
                this.elytraStopHeld = (byte_ & 128) == 0 && minecraft.player.isFallFlying();
            }
        }
    }

    private Packet routeSelfAttributes(
            ClientboundUpdateAttributesPacket clientboundUpdateAttributesPacket) {
        ArrayList arrayList = new ArrayList<>();
        ArrayList arrayList1 = new ArrayList<>();

        for (AttributeSnapshot attributeSnapshot : clientboundUpdateAttributesPacket.getValues()) {
            AttributeInstance attributeInstance =
                    new AttributeInstance(attributeSnapshot.attribute(), attributeInstance1 -> {});
            attributeInstance.setBaseValue(attributeSnapshot.base());

            for (AttributeModifier attributeModifier : attributeSnapshot.modifiers()) {
                attributeInstance.addOrUpdateTransientModifier(attributeModifier);
            }

            (FREE_ATTRIBUTES.contains(attributeSnapshot.attribute()) ? arrayList1 : arrayList)
                    .add(attributeInstance);
        }

        if (arrayList.isEmpty()) {
            return clientboundUpdateAttributesPacket;
        }

        if (arrayList1.isEmpty()) {
            return this.hold(clientboundUpdateAttributesPacket);
        }

        this.hold(
                new ClientboundUpdateAttributesPacket(
                        clientboundUpdateAttributesPacket.getEntityId(), arrayList));
        return new ClientboundUpdateAttributesPacket(
                clientboundUpdateAttributesPacket.getEntityId(), arrayList1);
    }

    private Packet routeTerrain(Packet packet, Minecraft minecraft) {
        if (!(packet
                instanceof
                ClientboundLevelChunkWithLightPacket clientboundLevelChunkWithLightPacket)) {
            if (packet
                    instanceof
                    ClientboundForgetLevelChunkPacket clientboundForgetLevelChunkPacket) {
                return this.routeChunk(
                        packet,
                        clientboundForgetLevelChunkPacket.pos().x(),
                        clientboundForgetLevelChunkPacket.pos().z(),
                        near(
                                clientboundForgetLevelChunkPacket.pos().x(),
                                clientboundForgetLevelChunkPacket.pos().z(),
                                minecraft));
            } else if (packet instanceof ClientboundBlockEventPacket clientboundBlockEventPacket) {
                return this.routeBlock(packet, clientboundBlockEventPacket.getPos(), minecraft);
            } else if (packet
                    instanceof ClientboundBlockUpdatePacket clientboundBlockUpdatePacket) {
                Packet packet1 =
                        this.routeBlock(packet, clientboundBlockUpdatePacket.getPos(), minecraft);
                if (packet1 == null) {
                    this.serverBlocks.put(
                            clientboundBlockUpdatePacket.getPos().asLong(),
                            clientboundBlockUpdatePacket.getBlockState());
                }

                return packet1;
            } else if (packet
                    instanceof
                    ClientboundSectionBlocksUpdatePacket clientboundSectionBlocksUpdatePacket) {
                BlockPos[] blockPos = new BlockPos[1];
                clientboundSectionBlocksUpdatePacket.runUpdates(
                        (blockPos2, blockState) -> {
                            if (blockPos[0] == null) {
                                blockPos[0] = blockPos2.immutable();
                            }
                        });
                if (blockPos[0] == null) {
                    return packet;
                }

                Packet packet2 = this.routeBlock(packet, blockPos[0], minecraft);
                if (packet2 == null) {
                    clientboundSectionBlocksUpdatePacket.runUpdates(
                            (blockPos1, blockState) ->
                                    this.serverBlocks.put(blockPos1.asLong(), blockState));
                }

                return packet2;
            } else {
                return this.hold(packet);
            }
        } else {
            int i = clientboundLevelChunkWithLightPacket.x();
            int j = clientboundLevelChunkWithLightPacket.z();
            return this.routeChunk(
                    packet,
                    i,
                    j,
                    near(i, j, minecraft) && minecraft.level.getChunkSource().hasChunk(i, j));
        }
    }

    private static boolean near(int i, int j, Minecraft minecraft) {
        int k = SectionPos.blockToSectionCoord(minecraft.player.getX());
        int l = SectionPos.blockToSectionCoord(minecraft.player.getZ());
        return Math.max(Math.abs(i - k), Math.abs(j - l)) <= 2;
    }

    private Packet routeChunk(Packet packet, int i, int j, boolean bl) {
        long l = ChunkPos.pack(i, j);
        if (!bl && !this.heldChunks.containsKey(l)) {
            this.earlyChunks.put(l, this.nextSeq - 1L);
            return packet;
        } else {
            return this.holdTerrain(packet, l);
        }
    }

    private Packet routeBlock(Packet packet, BlockPos blockPos, Minecraft minecraft) {
        int i = SectionPos.blockToSectionCoord(blockPos.getX());
        int j = SectionPos.blockToSectionCoord(blockPos.getZ());
        long l = ChunkPos.pack(i, j);
        if (!near(i, j, minecraft) && !this.heldChunks.containsKey(l)) {
            this.earlySections.put(
                    SectionPos.asLong(i, SectionPos.blockToSectionCoord(blockPos.getY()), j),
                    this.nextSeq - 1L);
            return packet;
        } else {
            return this.holdTerrain(packet, l);
        }
    }

    private Packet holdTerrain(Packet packet, long l) {
        Overtick.Entry entry = new Overtick.Entry(packet);
        entry.chunk = l;
        this.heldChunks.merge(l, 1, Integer::sum);
        this.add(entry);
        return null;
    }

    private Packet routeInventory(Packet packet, Minecraft minecraft) {
        if (packet
                instanceof
                ClientboundSetPlayerInventoryPacket clientboundSetPlayerInventoryPacket) {
            if (!this.slotMatters(
                    clientboundSetPlayerInventoryPacket.slot(),
                    clientboundSetPlayerInventoryPacket.contents(),
                    minecraft)) {
                return packet;
            }

            this.holdSlot(
                    clientboundSetPlayerInventoryPacket.slot(),
                    clientboundSetPlayerInventoryPacket.contents());
            return null;
        } else if (packet
                instanceof ClientboundContainerSetSlotPacket clientboundContainerSetSlotPacket) {
            int k =
                    inventorySlot(
                            clientboundContainerSetSlotPacket.getContainerId(),
                            clientboundContainerSetSlotPacket.getSlot(),
                            -1,
                            minecraft);
            if (!this.slotMatters(k, clientboundContainerSetSlotPacket.getItem(), minecraft)) {
                return packet;
            }

            this.holdSlot(k, clientboundContainerSetSlotPacket.getItem());
            return new ClientboundContainerSetSlotPacket(
                    clientboundContainerSetSlotPacket.getContainerId(),
                    clientboundContainerSetSlotPacket.getStateId(),
                    clientboundContainerSetSlotPacket.getSlot(),
                    minecraft.player.getInventory().getItem(k));
        } else if (packet
                instanceof
                ClientboundContainerSetContentPacket clientboundContainerSetContentPacket) {
            ArrayList arrayList = null;

            for (int i = 0; i < clientboundContainerSetContentPacket.items().size(); i++) {
                ItemStack itemStack =
                        (ItemStack) clientboundContainerSetContentPacket.items().get(i);
                int j =
                        inventorySlot(
                                clientboundContainerSetContentPacket.containerId(),
                                i,
                                clientboundContainerSetContentPacket.items().size(),
                                minecraft);
                if (this.slotMatters(j, itemStack, minecraft)) {
                    if (arrayList == null) {
                        arrayList = new ArrayList<>(clientboundContainerSetContentPacket.items());
                    }

                    arrayList.set(i, minecraft.player.getInventory().getItem(j));
                    this.holdSlot(j, itemStack);
                }
            }

            return (Packet)
                    (arrayList == null
                            ? packet
                            : new ClientboundContainerSetContentPacket(
                                    clientboundContainerSetContentPacket.containerId(),
                                    clientboundContainerSetContentPacket.stateId(),
                                    arrayList,
                                    clientboundContainerSetContentPacket.carriedItem()));
        } else {
            return this.hold(packet);
        }
    }

    private void holdSlot(int i, ItemStack itemStack) {
        Overtick.Entry entry =
                new Overtick.Entry(new ClientboundSetPlayerInventoryPacket(i, itemStack.copy()));
        entry.slot = i;
        this.heldSlots[i]++;
        this.add(entry);
    }

    private static int inventorySlot(int i, int j, int k, Minecraft minecraft) {
        Object object = i == 0 ? minecraft.player.inventoryMenu : minecraft.player.containerMenu;
        if (((AbstractContainerMenu) object).containerId == i
                && j >= 0
                && j < ((AbstractContainerMenu) object).slots.size()) {
            Slot slot = (Slot) ((AbstractContainerMenu) object).slots.get(j);
            return slot.container == minecraft.player.getInventory() ? slot.getContainerSlot() : -1;
        } else {
            int l = j - (k - 36);
            return k >= 36 && l >= 0 ? (l < 27 ? l + 9 : l - 27) : -1;
        }
    }

    private boolean slotMatters(int i, ItemStack itemStack, Minecraft minecraft) {
        if (i < 0 || i >= 43) {
            return false;
        } else if (this.heldSlots[i] > 0) {
            return true;
        } else {
            Inventory inventory = minecraft.player.getInventory();
            ItemStack itemStack1 = inventory.getItem(i);
            if (ItemStack.matches(itemStack1, itemStack)) {
                return false;
            } else if (minecraft.player.isUsingItem()
                    && i
                            == (minecraft.player.getUsedItemHand() == InteractionHand.OFF_HAND
                                    ? 40
                                    : inventory.getSelectedSlot())) {
                return true;
            } else {
                boolean bl = i >= 36 && i != 40;
                if (itemStack.isEmpty()) {
                    return bl;
                } else {
                    return ItemStack.isSameItem(itemStack1, itemStack)
                                    && itemStack1
                                            .getEnchantments()
                                            .equals(itemStack.getEnchantments())
                            ? bl && itemStack.nextDamageWillBreak()
                            : true;
                }
            }
        }
    }

    private static void replay(Packet packet) {
        ClientPacketListener clientPacketListener = Minecraft.getInstance().getConnection();
        if (clientPacketListener != null) {
            try {
                packet.handle(clientPacketListener);
            } catch (Exception exception) {
            }
        }
    }

    private Overtick.Entry poll() {
        Overtick.Entry entry = (Overtick.Entry) this.queue.pollFirst();
        if (entry == null) {
            return null;
        }

        this.releasedSeq = entry.seq;
        if (entry.pkt instanceof ClientboundPingPacket) {
            this.releasedPing = entry.seq;
        }

        if (entry.addId >= 0) {
            this.heldAdds.remove(entry.addId);
        }

        if (entry.slot >= 0) {
            this.heldSlots[entry.slot]--;
        }

        if (entry.chunk != Long.MIN_VALUE) {
            this.heldChunks.computeIfPresent(
                    entry.chunk, (long_, integer) -> integer > 1 ? integer - 1 : null);
        }

        if (entry.food) {
            this.heldFood--;
        }

        return entry;
    }

    private void apply(Overtick.Entry entry) {
        if (!entry.food) {
            replay(entry.pkt);
        } else {
            ClientboundSetHealthPacket clientboundSetHealthPacket =
                    (ClientboundSetHealthPacket) entry.pkt;
            LocalPlayer localPlayer = Minecraft.getInstance().player;
            if (localPlayer != null) {
                localPlayer.getFoodData().setFoodLevel(clientboundSetHealthPacket.getFood());
                localPlayer.getFoodData().setSaturation(clientboundSetHealthPacket.getSaturation());
            }

            synchronized (this.lock) {
                this.shownFood = clientboundSetHealthPacket.getFood();
            }
        }
    }

    private void forgetHeld() {
        this.heldAdds.clear();
        this.heldChunks.clear();
        Arrays.fill(this.heldSlots, 0);
        this.dropSettledTerrain();
        this.serverBlocks.clear();
        this.heldFood = 0;
        this.elytraStopHeld = false;
        this.differing = List.of();
        this.ghosts.clear();
    }

    private void drain(boolean bl) {
        while (true) {
            Overtick.Entry entry;
            label29:
            {
                synchronized (this.lock) {
                    entry = this.poll();
                    if (entry != null) {
                        break label29;
                    }

                    this.barrier = false;
                    if (bl) {
                        this.holding = false;
                    }

                    this.forgetHeld();
                }

                this.emptied();
                return;
            }

            this.apply(entry);
        }
    }

    private void emptied() {
        this.flowing = false;
        this.flowSpeedOverride = 0;
        this.steadyReleasing = false;
        this.inUpDownDelay = false;
    }

    private void releaseWhile(Overtick.Until until) {
        while (true) {
            Overtick.Entry entry;
            label32:
            {
                synchronized (this.lock) {
                    Overtick.Entry entry1 = (Overtick.Entry) this.queue.peekFirst();
                    if (entry1 != null) {
                        if (until.stop(entry1)) {
                            this.ghosts.released(this.releasedSeq);
                            return;
                        }

                        entry = this.poll();
                        break label32;
                    }

                    this.forgetHeld();
                }

                this.emptied();
                return;
            }

            this.apply(entry);
        }
    }

    private void release(int i) {
        int[] j = new int[] {i};
        this.releaseWhile(entry -> j[0]-- <= 0);
    }

    private void releaseUntil(long l) {
        this.releaseWhile(entry -> entry.ts > l);
    }

    private void flushAll() {
        this.drain(false);
    }

    public void releaseAll() {
        this.flushAll();
    }

    public boolean hasQueued() {
        synchronized (this.lock) {
            return !this.queue.isEmpty();
        }
    }

    private boolean hasExplosion() {
        return this.throughExplosion(false) != -1L;
    }

    private long throughExplosion(boolean bl) {
        synchronized (this.lock) {
            boolean bl1 = false;

            for (var entry : (Iterable<Overtick.Entry>) this.queue) {
                if (!bl1
                        && entry.pkt
                                instanceof
                                ClientboundAddEntityMotionPacket clientboundAddEntityMotionPacket
                        && Minecraft.getInstance().player != null
                        && clientboundAddEntityMotionPacket.id()
                                == Minecraft.getInstance().player.getId()) {
                    if (bl && clientboundAddEntityMotionPacket.impulse().y <= 0.0) {
                        return -1L;
                    }

                    bl1 = true;
                } else if (bl1 && entry.pkt instanceof ClientboundPingPacket) {
                    return entry.seq;
                }
            }

            return bl1 ? 0L : -1L;
        }
    }

    private boolean releaseOne() {
        long l = this.throughExplosion(false);
        if (l <= 0L) {
            return false;
        }

        this.releaseWhile(entry -> entry.seq > l);
        return true;
    }

    private void releaseUpPhase() {
        long l;
        while ((l = this.throughExplosion(true)) > 0L) {
            long m = l;
            this.releaseWhile(entry -> entry.seq > m);
        }
    }

    private void releaseNearTerrain(Minecraft minecraft) {
        long l = 0L;
        synchronized (this.lock) {
            if (this.earlyChunks.size() + this.earlySections.size() > 512) {
                this.dropSettledTerrain();
            }

            if (this.earlyChunks.isEmpty() && this.earlySections.isEmpty()) {
                return;
            }

            Vec3 vec3 = minecraft.player.getDeltaMovement();
            AABB aABB =
                    minecraft.player.getBoundingBox().expandTowards(vec3.scale(3.0)).inflate(5.0);
            int i = SectionPos.blockToSectionCoord(aABB.minX);
            int j = SectionPos.blockToSectionCoord(aABB.maxX);
            int k = SectionPos.blockToSectionCoord(aABB.minY);
            int m = SectionPos.blockToSectionCoord(aABB.maxY);
            int n = SectionPos.blockToSectionCoord(aABB.minZ);
            int o = SectionPos.blockToSectionCoord(aABB.maxZ);

            for (int p = i; p <= j; p++) {
                for (int q = n; q <= o; q++) {
                    l = Math.max(l, this.earlyChunks.getOrDefault(ChunkPos.pack(p, q), 0L));

                    for (int r = k; r <= m; r++) {
                        l =
                                Math.max(
                                        l,
                                        this.earlySections.getOrDefault(
                                                SectionPos.asLong(p, r, q), 0L));
                    }
                }
            }

            if (l < this.releasedPing) {
                return;
            }

            long t = l;
            l = 0L;

            for (var entry : (Iterable<Overtick.Entry>) this.queue) {
                if (entry.seq > t && entry.pkt instanceof ClientboundPingPacket) {
                    l = entry.seq;
                    break;
                }
            }

            if (l == 0L) {
                return;
            }
        }

        long s = l;
        this.releaseWhile(entry1 -> entry1.seq > s);
    }

    private void dropSettledTerrain() {
        this.earlyChunks.values().removeIf(long_ -> long_ < this.releasedPing);
        this.earlySections.values().removeIf(long_ -> long_ < this.releasedPing);
    }

    private void refreshBlockDiff(Minecraft minecraft) {
        if (!this.blockDiff()) {
            this.differing = List.of();
        } else {
            ArrayList<AABB> arrayList = new ArrayList<>();
            synchronized (this.lock) {
                Iterator<Map.Entry<Long, BlockState>> iterator = this.serverBlocks.entrySet().iterator();

                while (iterator.hasNext()) {
                    Map.Entry<Long, BlockState> entry = iterator.next();
                    BlockPos blockPos = BlockPos.of((Long) entry.getKey());
                    if (!this.heldChunks.containsKey(ChunkPos.pack(blockPos))) {
                        iterator.remove();
                    } else if (minecraft.level.getBlockState(blockPos) != entry.getValue()) {
                        arrayList.add(new AABB(blockPos));
                        if (arrayList.size() >= 2048) {
                            break;
                        }
                    }
                }
            }

            this.differing = arrayList;
        }
    }

    public boolean isElytraStopHeld() {
        return this.elytraStopHeld;
    }

    public boolean isGhostEntity(int i) {
        synchronized (this.lock) {
            if (this.heldAdds.contains(i)) {
                return true;
            }
        }

        return this.ghosts.has(i);
    }

    public static boolean isGatedPacket(Packet packet) {
        if (packet == null) {
            return false;
        } else {
            Integer integer = (Integer) CLASS_INFO.get(packet.getClass());
            if (integer == null) {
                return false;
            } else {
                int i = integer & 0xFF;
                int j = integer >>> 8;
                if (i == 0 && j != 0) {
                    short s = 255;
                    return (j & s) != 0;
                } else {
                    return false;
                }
            }
        }
    }

    public static boolean isGatedPacket(Packet packet, int i) {
        if (packet == null) {
            return false;
        }

        Integer integer = (Integer) CLASS_INFO.get(packet.getClass());
        if (integer == null) {
            return false;
        }

        int j = integer & 0xFF;
        int k = integer >>> 8;
        return j == 0 && k != 0 ? (k & i) != 0 : false;
    }

    public boolean isGhostState(Object object) {
        return this.ghosts.isGhost(object);
    }

    public int ghostAlpha(Object object) {
        return (int)
                (Math.max(0.0F, Math.min(1.0F, this.ghostOpacity() * this.ghosts.fade(object)))
                                * 255.0F
                        + 0.5F);
    }

    public void addGhostRenderStates(LevelRenderState levelRenderState, float f) {
        this.ghosts.newFrame();
        if (this.holding && this.isEnabled() && levelRenderState != null) {
            if (this.ghostEnabled() && !"Box".equals(this.ghostStyle())) {
                this.ghosts.addStates(levelRenderState, f);
            }
        }
    }

    private boolean blockDiff() {
        return (Boolean) this.getSetting("Block Diff", true);
    }

    private String blockDiffColor() {
        return (String) this.getSetting("Block Diff Color", "#FF4D4D");
    }

    private void onWorldRender(PoseStack poseStack, float f) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null) {
            List<AABB> list = this.differing;
            if (!list.isEmpty()) {
                int i = parseRgb(this.blockDiffColor()) & 16777215;
                if ("Box".equals(this.getSetting("Block Diff Style", "Shader"))) {
                    ClarityRenderUtils.drawBoxes(poseStack, list, 1845493760 | i, 0xFF000000 | i);
                } else {
                    GlowBoxes.drawBoxes(list, i, 0.9F, true);
                }
            }

            if (this.ghostEnabled()) {
                int k = parseRgb(this.ghostColor()) & 16777215;
                String string = this.ghostStyle();
                if ("Shader".equals(string)) {
                    this.ghosts.glow(
                            k,
                            Math.max(
                                    2.0F,
                                    Math.min(30.0F, (Float) this.getSetting("Ghost Glow Radius", 9.0F))));
                } else if (!"Player Copy".equals(string) || this.ghostEsp()) {
                    int j = Math.max(0, Math.min(255, this.ghostAlpha()));
                    this.ghosts.boxes(
                            minecraft,
                            poseStack,
                            f,
                            Math.min(120, j) << 24 | k,
                            Math.min(255, j + 140) << 24 | k);
                }
            }
        }
    }

    private static int parseRgb(String string) {
        return ThemeColors.resolveRgb(string, 6599935, false);
    }

    static {
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundSystemChatPacket"), 1, 0);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundPlayerChatPacket"), 2, 0);
        reg(safeClass("net.minecraft.network.protocol.common.ClientboundDisconnectPacket"), 3, 0);
        reg(safeClass("net.minecraft.network.protocol.common.ClientboundKeepAlivePacket"), 5, 0);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundRespawnPacket"), 6, 0);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundLoginPacket"), 6, 0);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundStartConfigurationPacket"), 6, 0);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket"), 7, 0);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundAnimatePacket"), 8, 0);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundSwingAnimationPacket"), 8, 0);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundSoundPacket"), 4, 0);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundSoundEntityPacket"), 4, 0);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundStopSoundPacket"), 4, 0);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket"), 4, 0);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundLevelEventPacket"), 4, 0);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundBossEventPacket"), 4, 0);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundTabListPacket"), 4, 0);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket"), 4, 0);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket"), 4, 0);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket"), 4, 0);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundClearTitlesPacket"), 4, 0);
        reg(safeClass("net.minecraft.network.protocol.common.ClientboundPingPacket"), 0, 1);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundMoveEntityPacket$Pos"), 0, 2);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundMoveEntityPacket$PosRot"), 0, 2);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundMoveEntityPacket$Rot"), 0, 2);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket"), 0, 2);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket"), 0, 2);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundRotateHeadPacket"), 0, 2);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundAddEntityPacket"), 0, 4);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket"), 0, 4);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundSetPassengersPacket"), 0, 4);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundSetEntityLinkPacket"), 0, 4);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket"), 0, 8);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket"), 0, 8);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket"), 0, 8);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundRemoveMobEffectPacket"), 0, 8);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket"), 0, 8);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket"), 0, 16);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundAddEntityMotionPacket"), 0, 16);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundExplodePacket"), 0, 16);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket"), 0, 32);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket"), 0, 32);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket"), 0, 32);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundForgetLevelChunkPacket"), 0, 32);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundBlockEventPacket"), 0, 32);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundBlockChangedAckPacket"), 0, 32);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundGameEventPacket"), 0, 64);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundPlayerAbilitiesPacket"), 0, 64);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundSetCameraPacket"), 0, 8192);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket"), 0, 128);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket"), 0, 128);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundSetPlayerInventoryPacket"), 0, 128);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket"), 0, 4096);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundCooldownPacket"), 0, 2048);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundEntityEventPacket"), 0, 256);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundHurtAnimationPacket"), 0, 256);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundDamageEventPacket"), 0, 256);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundSetHealthPacket"), 0, 512);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundSetExperiencePacket"), 0, 1024);
        reg(safeClass("net.minecraft.network.protocol.game.ClientboundPlayerCombatKillPacket"), 0, 16384);
    }

    private static final class Entry {
        final Packet pkt;
        final long ts = System.currentTimeMillis();
        long seq;
        int addId = -1;
        int slot = -1;
        long chunk = Long.MIN_VALUE;
        boolean food;

        Entry(Packet packet) {
            this.pkt = packet;
        }
    }

    private interface Until {
        boolean stop(Overtick.Entry entry);
    }
}
