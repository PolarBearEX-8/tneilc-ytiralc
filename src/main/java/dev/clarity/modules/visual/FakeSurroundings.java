package dev.clarity.modules.visual;

import java.util.ArrayList;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ServerGamePacketListener;
import com.mojang.blaze3d.vertex.PoseStack;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import dev.clarity.Clarity;
import dev.clarity.PerFrameEvents;
import dev.clarity.Unload;
import dev.clarity.WorldRenderEvent;
import dev.clarity.compat.Moves;
import dev.clarity.compat.Nums;
import dev.clarity.fakebase.Drops;
import dev.clarity.fakebase.Loot;
import dev.clarity.fakebase.Money;
import dev.clarity.fakebase.Prices;
import dev.clarity.fakebase.Rules;
import dev.clarity.fakebase.Schematic;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.utility.FakePlayer;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.render.ShaderWarmup;
import dev.clarity.render.glow.GlowBoxes;
import dev.clarity.render.worldfx.BuildFx;
import dev.clarity.util.AccessorCompat;
import dev.clarity.util.ClarityRenderUtils;
import dev.clarity.util.ThemeColors;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.prediction.PredictiveAction;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ServerboundClientInformationPacket;
import net.minecraft.network.protocol.common.ServerboundCustomClickActionPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundKeepAlivePacket;
import net.minecraft.network.protocol.common.ServerboundPongPacket;
import net.minecraft.network.protocol.common.ServerboundResourcePackPacket;
import net.minecraft.network.protocol.cookie.ServerboundCookieResponsePacket;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundChatAckPacket;
import net.minecraft.network.protocol.game.ServerboundChatCommandPacket;
import net.minecraft.network.protocol.game.ServerboundChatCommandSignedPacket;
import net.minecraft.network.protocol.game.ServerboundChatPacket;
import net.minecraft.network.protocol.game.ServerboundChatSessionUpdatePacket;
import net.minecraft.network.protocol.game.ServerboundChunkBatchReceivedPacket;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.network.protocol.game.ServerboundClientTickEndPacket;
import net.minecraft.network.protocol.game.ServerboundCommandSuggestionPacket;
import net.minecraft.network.protocol.game.ServerboundConfigurationAcknowledgedPacket;
import net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClickPacket;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.network.protocol.game.ServerboundRenameItemPacket;
import net.minecraft.network.protocol.game.ServerboundSelectTradePacket;
import net.minecraft.network.protocol.game.ServerboundSignUpdatePacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action;
import net.minecraft.network.protocol.ping.ServerboundPingRequestPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.Nameable;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.GlowItemFrame;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.component.Weapon;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlastFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.SmokerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.Vec3;

public class FakeSurroundings extends ModuleBase {
    public static FakeSurroundings INSTANCE;
    private static final int FIRST_ID = -1500000;
    private static final int IDS = 40000;
    private static final int FLAGS = 18;
    private static final int INVENTORY = 43;
    private static final Long2ObjectOpenHashMap FAKE = new Long2ObjectOpenHashMap<>();
    private static final Long2ObjectOpenHashMap REAL = new Long2ObjectOpenHashMap<>();
    private static final Long2ObjectOpenHashMap CHUNKS = new Long2ObjectOpenHashMap<>();
    private static final Map<Long, SimpleContainer> BOXES = new HashMap<>();
    private static final LongOpenHashSet STOCKED = new LongOpenHashSet();
    private static final long ENDER = Long.MIN_VALUE;
    private static FakeSurroundings.Held breaking;
    private static volatile boolean any;
    private static volatile boolean desync;
    private static volatile boolean speaking;
    private static boolean settling;
    private static boolean placing;
    private final List<Entity> spawned = new ArrayList<>();
    private final Map<Integer, Integer> dying = new HashMap<>();
    private final Random rng = new Random();
    private CompletableFuture<FakeSurroundings.Plan> making;
    private FakeSurroundings.Plan plan;
    private int cursor;
    private int entCursor;
    private int ids;
    private float clock;
    private float shown;
    private long shownAt;
    private BuildFx.Mesh fx;
    private boolean removing;
    private ClientLevel level;
    private String look = "";
    private String built = "";
    private long lookAt;
    private long last;
    private Vec3 body = Vec3.ZERO;
    private final Rules rules = new Rules(this);
    private int reminder;
    private int calm;
    private int waited;
    private int released = -1;
    private BlockPos anchor;
    private BlockState aimed;
    private Direction facing = Direction.SOUTH;
    private final ItemStack[] pack = new ItemStack[43];
    private ItemStack cursorItem = ItemStack.EMPTY;
    private int heldSlot;
    private int sentSlot;
    private int menuState;
    private AbstractContainerMenu open;
    private BlockPos openAt;
    private BlockPos openPair;
    private static final int LOCAL_MENU = 9090;
    private static final Pattern SELL_NOW = Pattern.compile("sell ?(hand|all)", 2);
    private static final Pattern LIST_HELD = Pattern.compile("(ah|auction|auctionhouse) (sell|list)( .*)?", 2);
    private AbstractContainerMenu server;
    private final Map<Integer, ItemStack> theirs = new HashMap<>();
    private final ItemStack[] before = new ItemStack[43];
    private ItemStack carriedBefore = ItemStack.EMPTY;
    private boolean selling;
    private boolean theirCursor;
    private String lastCommand = "";
    private long commandAt;
    private final ItemStack[] worn = new ItemStack[EquipmentSlot.values().length];

    public FakeSurroundings() {
        super("Fake Surroundings", "Visual");
        INSTANCE = this;
        WorldRenderEvent.register(this::onRender);
        PerFrameEvents.register(Money::frame);
        ClientTickEvents.END_CLIENT_TICK.register(
                (ClientTickEvents.EndTick)
                        minecraft -> {
                            if (!Unload.isUnloaded()) {
                                try {
                                    this.step();
                                } catch (Throwable throwable) {
                                    Clarity.LOGGER.warn("[Clarity] fake surroundings", throwable);
                                }
                            }
                        });
        Schematic.folder();
    }

    @Override
    public void onEnable() {
        this.calm = this.waited = 0;
    }

    @Override
    public void warmup(ShaderWarmup.Plan plan) {
        BuildFx.warmup(plan);
    }

    @Override
    public void onDisable() {
        Money.clear();
        settling = false;
        this.thaw();
        if (!Unload.isUnloaded() && any) {
            this.removing = true;
            this.clock = 0.0F;
        } else {
            this.wipe();
        }

        this.making = null;
    }

    private boolean wantsDesync() {
        return (Boolean) this.getSetting("Desync", true);
    }

    public static boolean isFake(Entity entity) {
        return entity != null && fakeId(entity.getId());
    }

    private static boolean fakeId(int i) {
        return i <= -1500000 && i > -1540000;
    }

    public static boolean frozen() {
        return desync;
    }

    public static boolean settling() {
        return settling;
    }

    public static BlockState walkState(BlockState blockState, BlockPos blockPos) {
        if (any && !desync) {
            FakeSurroundings.Kept kept = (FakeSurroundings.Kept) REAL.get(blockPos.asLong());
            return kept == null ? blockState : kept.state;
        } else {
            return blockState;
        }
    }

    public static boolean serverChanged(BlockPos blockPos, BlockState blockState) {
        FakeSurroundings fakeSurroundings = INSTANCE;
        if (fakeSurroundings != null && (any || desync)) {
            long l = blockPos.asLong();
            boolean bl = FAKE.containsKey(l);
            if (bl) {
                REAL.put(l, new FakeSurroundings.Kept(blockState, null));
            }

            if (desync) {
                double d = blockPos.getX() + 0.5 - fakeSurroundings.body.x;
                double e = blockPos.getY() - fakeSurroundings.body.y;
                double f = blockPos.getZ() + 0.5 - fakeSurroundings.body.z;
                if (Math.abs(d) < 1.4 && Math.abs(f) < 1.4 && e > -1.6 && e < 2.2) {
                    fakeSurroundings.interrupted();
                }
            }

            return bl && FAKE.containsKey(l);
        } else {
            return false;
        }
    }

    public static void localChange(ClientLevel clientLevel, BlockPos blockPos) {
        if (desync && !placing && clientLevel == Minecraft.getInstance().level) {
            keep(clientLevel, blockPos);
        }
    }

    public static void localChanged(ClientLevel clientLevel, BlockPos blockPos) {
        if (desync && !placing && clientLevel == Minecraft.getInstance().level) {
            FAKE.put(blockPos.asLong(), clientLevel.getBlockState(blockPos));
            any = true;
            INSTANCE.rules.touched(blockPos);
        }
    }

    private static void keep(ClientLevel clientLevel, BlockPos blockPos) {
        long l = blockPos.asLong();
        if (!REAL.containsKey(l)) {
            BlockState blockState = clientLevel.getBlockState(blockPos);
            REAL.put(
                    l,
                    new FakeSurroundings.Kept(
                            blockState,
                            blockState.hasBlockEntity()
                                    ? clientLevel.getBlockEntity(blockPos)
                                    : null));
            ((LongArrayList)
                            CHUNKS.computeIfAbsent(
                                    ChunkPos.pack(
                                            SectionPos.blockToSectionCoord(blockPos.getX()),
                                            SectionPos.blockToSectionCoord(blockPos.getZ())),
                                    m -> new LongArrayList()))
                    .add(l);
        }
    }

    private static void write(ClientLevel clientLevel, BlockPos blockPos, BlockState blockState) {
        placing = true;

        try {
            clientLevel.setBlock(blockPos, blockState, 18, 512);
        } finally {
            placing = false;
        }
    }

    public static void chunkLoaded(int i, int j) {
        FakeSurroundings fakeSurroundings = INSTANCE;
        ClientLevel clientLevel = Minecraft.getInstance().level;
        if (fakeSurroundings != null && any && clientLevel != null) {
            LongArrayList longArrayList = (LongArrayList) CHUNKS.get(ChunkPos.pack(i, j));
            if (longArrayList != null) {
                for (int k = 0; k < longArrayList.size(); k++) {
                    long l = longArrayList.getLong(k);
                    BlockState blockState = (BlockState) FAKE.get(l);
                    if (blockState != null) {
                        BlockPos blockPos = BlockPos.of(l);
                        REAL.put(
                                l,
                                new FakeSurroundings.Kept(
                                        clientLevel.getBlockState(blockPos),
                                        clientLevel.getBlockEntity(blockPos)));
                        write(clientLevel, blockPos, blockState);
                    }
                }
            }
        }
    }

    public static void struck() {
        FakeSurroundings fakeSurroundings = INSTANCE;
        if (fakeSurroundings != null && desync) {
            fakeSurroundings.interrupted();
        }
    }

    private void interrupted() {
        this.thaw();
        if ("Remove Base".equals(this.getSetting("When Hit", "Remove Base"))) {
            this.setEnabled(false);
        } else {
            this.putSetting("Desync", false);
        }
    }

    private void freeze(LocalPlayer localPlayer) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.gameMode.stopDestroyBlock();
        this.body = localPlayer.position();
        this.reminder = 0;
        Inventory inventory = localPlayer.getInventory();

        for (int i = 0; i < 43; i++) {
            this.pack[i] = inventory.getItem(i).copy();
            Prices.learn(this.pack[i]);
            Prices.clean(inventory.getItem(i));
        }

        this.server = null;
        this.cursorItem = localPlayer.inventoryMenu.getCarried().copy();
        this.heldSlot = inventory.getSelectedSlot();
        this.sentSlot = AccessorCompat.carriedIndex(minecraft.gameMode);
        this.menuState = localPlayer.inventoryMenu.getStateId();
        settling = false;

        for (EquipmentSlot equipmentSlot : EquipmentSlot.values()) {
            this.worn[equipmentSlot.ordinal()] = localPlayer.getItemBySlot(equipmentSlot).copy();
        }

        desync = true;
        this.rules.begin(localPlayer);
    }

    private void equipSounds(LocalPlayer localPlayer) {
        for (EquipmentSlot equipmentSlot : EquipmentSlot.values()) {
            ItemStack itemStack = localPlayer.getItemBySlot(equipmentSlot);
            ItemStack itemStack1 = this.worn[equipmentSlot.ordinal()];
            if (itemStack != itemStack1) {
                this.worn[equipmentSlot.ordinal()] = itemStack;
                if (!same(itemStack, itemStack1)) {
                    Equippable equippable = (Equippable) itemStack.get(DataComponents.EQUIPPABLE);
                    if (equippable != null && equippable.slot() == equipmentSlot) {
                        equippable
                                .equipSound()
                                .ifPresent(
                                        holder ->
                                                this.level.playLocalSound(
                                                        localPlayer.getX(),
                                                        localPlayer.getY(),
                                                        localPlayer.getZ(),
                                                        (SoundEvent) holder.value(),
                                                        SoundSource.PLAYERS,
                                                        1.0F,
                                                        1.0F,
                                                        false));
                    }
                }
            }
        }
    }

    private static boolean same(ItemStack itemStack, ItemStack itemStack1) {
        if (!ItemStack.isSameItem(itemStack, itemStack1)) {
            return false;
        }

        if (itemStack.getDamageValue() == itemStack1.getDamageValue()) {
            return ItemStack.isSameItemSameComponents(itemStack, itemStack1);
        }

        ItemStack itemStack2 = itemStack.copy();
        ItemStack itemStack3 = itemStack1.copy();
        itemStack2.setDamageValue(0);
        itemStack3.setDamageValue(0);
        return ItemStack.isSameItemSameComponents(itemStack2, itemStack3);
    }

    private void home(LocalPlayer localPlayer) {
        if (localPlayer.isFallFlying()) {
            localPlayer.stopFallFlying();
        }

        localPlayer.setPos(this.body.x, this.body.y, this.body.z);
        localPlayer.setOldPosAndRot();
        localPlayer.setDeltaMovement(Vec3.ZERO);
        this.rules.rest(localPlayer);
    }

    private void thaw() {
        if (desync) {
            Minecraft minecraft = Minecraft.getInstance();
            LocalPlayer localPlayer = minecraft.player;
            if (localPlayer != null && minecraft.gameMode != null) {
                this.closeMenu(localPlayer);
                this.server = null;
                if (minecraft.gui.screen() instanceof AbstractContainerScreen) {
                    localPlayer.closeContainer();
                }

                minecraft.gameMode.stopDestroyBlock();
                if (localPlayer.isUsingItem()) {
                    localPlayer.stopUsingItem();
                }

                localPlayer.setPos(this.body.x, this.body.y, this.body.z);
                localPlayer.setOldPosAndRot();
                localPlayer.setDeltaMovement(0.0, -0.0784000015258789, 0.0);
                localPlayer.setOnGround(true);
                localPlayer.setSprinting(false);
                localPlayer.getAbilities().flying = false;
                localPlayer.clearFire();
                localPlayer.resetFallDistance();
                this.rules.end(localPlayer);
                Inventory inventory = localPlayer.getInventory();

                for (Slot slot : localPlayer.inventoryMenu.slots) {
                    if (slot.container == inventory) {
                        localPlayer.inventoryMenu.setItem(
                                slot.index, this.menuState, this.pack[slot.getContainerSlot()]);
                    }
                }

                for (int i = 0; i < 43; i++) {
                    inventory.setItem(i, this.pack[i]);
                }

                localPlayer.inventoryMenu.setCarried(this.cursorItem);
                inventory.setSelectedSlot(this.heldSlot);
                AccessorCompat.setCarriedIndex(minecraft.gameMode, this.sentSlot);
                desync = false;
                this.solid();
                localPlayer.makeStuckInBlock(Blocks.AIR.defaultBlockState(), Vec3.ZERO);
                localPlayer.setSwimming(false);
                if (localPlayer.getPose() != Pose.STANDING) {
                    localPlayer.setPose(Pose.STANDING);
                }

                localPlayer.setPos(this.body.x, this.body.y, this.body.z);
                localPlayer.setOnGround(true);
                localPlayer.input.keyPresses = Input.EMPTY;
                AccessorCompat.setLastSentInput(localPlayer, Input.EMPTY);
                unwind(localPlayer);
            } else {
                desync = false;
            }
        }
    }

    private void solid() {
        ClientLevel clientLevel = Minecraft.getInstance().level;
        if (clientLevel != null && clientLevel == this.level) {
            for (long l : REAL.keySet().toLongArray()) {
                BlockState blockState = (BlockState) FAKE.get(l);
                if (sticky(((FakeSurroundings.Kept) REAL.get(l)).state)
                        || blockState != null && sticky(blockState)) {
                    giveBack(clientLevel, l);
                }
            }
        }
    }

    private static void unwind(LocalPlayer localPlayer) {
        float f = AccessorCompat.yRotLast(localPlayer);
        float g = Math.round((localPlayer.getYRot() - f) / 360.0F) * 360.0F;
        if (g != 0.0F) {
            localPlayer.setYRot(localPlayer.getYRot() - g);
            localPlayer.yRotO -= g;
            localPlayer.yHeadRot -= g;
            localPlayer.yHeadRotO -= g;
            localPlayer.yBodyRot -= g;
            localPlayer.yBodyRotO -= g;
            localPlayer.yBob -= g;
            localPlayer.yBobO -= g;
        }
    }

    private static void say(Packet packet) {
        ClientPacketListener clientPacketListener = Minecraft.getInstance().getConnection();
        if (clientPacketListener != null) {
            speaking = true;

            try {
                clientPacketListener.getConnection().send(packet);
            } finally {
                speaking = false;
            }
        }
    }

    public static boolean mutes(Connection connection, Packet packet) {
        if ((any || desync) && !speaking) {
            ClientPacketListener clientPacketListener = Minecraft.getInstance().getConnection();
            if (clientPacketListener != null
                    && clientPacketListener.getConnection() == connection) {
                if (!(packet instanceof ServerboundAttackPacket serverboundAttackPacket
                                && fakeId(serverboundAttackPacket.entityId()))
                        && !(packet instanceof ServerboundInteractPacket serverboundInteractPacket
                                && fakeId(serverboundInteractPacket.entityId()))) {
                    if (desync) {
                        Boolean boolean_ = INSTANCE.menuPacket(packet);
                        if (boolean_ != null) {
                            return boolean_;
                        }
                    }

                    if (!desync) {
                        return packet
                                                instanceof
                                                ServerboundUseItemOnPacket
                                                                serverboundUseItemOnPacket
                                        && FAKE.containsKey(
                                                serverboundUseItemOnPacket
                                                        .hitResult()
                                                        .getBlockPos()
                                                        .asLong())
                                || packet
                                                instanceof
                                                ServerboundPlayerActionPacket
                                                                serverboundPlayerActionPacket1
                                        && serverboundPlayerActionPacket1.getAction()
                                                != Action.ABORT_DESTROY_BLOCK
                                        && FAKE.containsKey(
                                                serverboundPlayerActionPacket1.getPos().asLong());
                    }

                    if (packet
                                    instanceof
                                    ServerboundPlayerActionPacket serverboundPlayerActionPacket
                            && serverboundPlayerActionPacket.getAction()
                                    == Action.RELEASE_USE_ITEM) {
                        INSTANCE.release();
                    }

                    return !(packet instanceof ServerboundKeepAlivePacket)
                            && !(packet instanceof ServerboundPongPacket)
                            && !(packet instanceof ServerboundPingRequestPacket)
                            && !(packet instanceof ServerboundClientTickEndPacket)
                            && !(packet instanceof ServerboundAcceptTeleportationPacket)
                            && !(packet instanceof ServerboundChunkBatchReceivedPacket)
                            && !(packet instanceof ServerboundPlayerLoadedPacket)
                            && !(packet instanceof ServerboundClientCommandPacket)
                            && !(packet instanceof ServerboundChatPacket)
                            && !(packet instanceof ServerboundChatCommandPacket)
                            && !(packet instanceof ServerboundChatCommandSignedPacket)
                            && !(packet instanceof ServerboundChatAckPacket)
                            && !(packet instanceof ServerboundChatSessionUpdatePacket)
                            && !(packet instanceof ServerboundCommandSuggestionPacket)
                            && !(packet instanceof ServerboundClientInformationPacket)
                            && !(packet instanceof ServerboundCustomPayloadPacket)
                            && !(packet instanceof ServerboundCustomClickActionPacket)
                            && !(packet instanceof ServerboundResourcePackPacket)
                            && !(packet instanceof ServerboundCookieResponsePacket)
                            && !(packet instanceof ServerboundConfigurationAcknowledgedPacket);
                } else {
                    return true;
                }
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private void release() {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (localPlayer != null
                && Minecraft.getInstance().isSameThread()
                && this.released != localPlayer.tickCount) {
            this.released = localPlayer.tickCount;

            try {
                this.rules.release(localPlayer);
            } catch (Throwable throwable) {
                Clarity.LOGGER.warn("[Clarity] fake surroundings", throwable);
            }
        }
    }

    public static void act(PredictiveAction predictiveAction) {
        FakeSurroundings fakeSurroundings = INSTANCE;
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        ItemStack[] itemStacks =
                new ItemStack[] {
                    localPlayer.getMainHandItem().copy(), localPlayer.getOffhandItem().copy()
                };
        boolean[] bl =
                new boolean[] {
                    localPlayer.getCooldowns().isOnCooldown(itemStacks[0]),
                    localPlayer.getCooldowns().isOnCooldown(itemStacks[1])
                };
        var packet = predictiveAction.predict(0);
        if (desync) {
            try {
                if (packet instanceof ServerboundUseItemPacket serverboundUseItemPacket) {
                    fakeSurroundings.rules.used(
                            localPlayer,
                            serverboundUseItemPacket.hand(),
                            itemStacks[serverboundUseItemPacket.hand().ordinal()],
                            bl[serverboundUseItemPacket.hand().ordinal()]);
                } else if (packet
                        instanceof ServerboundUseItemOnPacket serverboundUseItemOnPacket) {
                    fakeSurroundings.rules.usedOn(
                            localPlayer,
                            serverboundUseItemOnPacket.hand(),
                            serverboundUseItemOnPacket.hitResult(),
                            itemStacks[serverboundUseItemOnPacket.hand().ordinal()],
                            fakeSurroundings.aimed);
                }
            } catch (Throwable throwable) {
                Clarity.LOGGER.warn("[Clarity] fake surroundings", throwable);
            }
        }
    }

    public static boolean serverHealth(float f, int i, float g) {
        if (!desync) {
            return false;
        }

        if (!INSTANCE.rules.serverHealth(f, i, g)) {
            return true;
        }

        INSTANCE.interrupted();
        return false;
    }

    public static boolean serverExperience(float f, int i, int j) {
        if (!desync) {
            return false;
        }

        INSTANCE.rules.serverExperience(f, i, j);
        return true;
    }

    public static boolean sendStill() {
        FakeSurroundings fakeSurroundings = INSTANCE;
        if (fakeSurroundings != null && desync) {
            if (++fakeSurroundings.reminder >= 20) {
                fakeSurroundings.reminder = 0;
                say(new Pos(fakeSurroundings.body, true, false));
            }

            return true;
        } else {
            return false;
        }
    }

    public static boolean serverSlot(int i, int j, int k, ItemStack itemStack) {
        FakeSurroundings fakeSurroundings = INSTANCE;
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (fakeSurroundings != null && desync && localPlayer != null) {
            if (i == 0 && j >= 0 && j < localPlayer.inventoryMenu.slots.size()) {
                Slot slot1 = localPlayer.inventoryMenu.getSlot(j);
                if (slot1.container == localPlayer.getInventory()) {
                    fakeSurroundings.arrive(localPlayer, slot1.getContainerSlot(), itemStack);
                }

                fakeSurroundings.menuState = k;
            } else if (i != 0) {
                AbstractContainerMenu abstractContainerMenu =
                        fakeSurroundings.serverMenu(localPlayer);
                if (abstractContainerMenu == null
                        || abstractContainerMenu.containerId != i
                        || j < 0
                        || j >= abstractContainerMenu.slots.size()) {
                    return true;
                }

                Slot slot = abstractContainerMenu.getSlot(j);
                if (slot.container == localPlayer.getInventory()) {
                    fakeSurroundings.arrive(localPlayer, slot.getContainerSlot(), itemStack);
                    itemStack = slot.getItem();
                } else if (!itemStack.isEmpty()) {
                    fakeSurroundings.theirs.put(j, itemStack.copy());
                } else {
                    ItemStack itemStack1 = (ItemStack) fakeSurroundings.theirs.remove(j);
                    if (!slot.getItem().isEmpty()
                            && (itemStack1 == null
                                    || !ItemStack.isSameItemSameComponents(
                                            itemStack1, slot.getItem()))) {
                        itemStack = slot.getItem();
                    }
                }

                abstractContainerMenu.setItem(j, k, itemStack);
            }

            return true;
        } else {
            return false;
        }
    }

    public static boolean serverContents(int i, int j, List<ItemStack> list, ItemStack itemStack) {
        if (!desync) {
            return false;
        }

        for (int k = 0; k < list.size(); k++) {
            serverSlot(i, k, j, (ItemStack) list.get(k));
        }

        if (i == 0) {
            INSTANCE.cursorItem = itemStack.copy();
        } else {
            INSTANCE.serverCarried(i, itemStack);
        }

        return true;
    }

    public static boolean serverInventory(int i, ItemStack itemStack) {
        if (!desync) {
            return false;
        }

        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (i >= 0 && i < 43 && localPlayer != null) {
            INSTANCE.arrive(localPlayer, i, itemStack);
        }

        return true;
    }

    public static boolean serverCursor(ItemStack itemStack) {
        if (!desync) {
            return false;
        }

        LocalPlayer localPlayer = Minecraft.getInstance().player;
        AbstractContainerMenu abstractContainerMenu =
                localPlayer == null ? null : INSTANCE.serverMenu(localPlayer);
        if (abstractContainerMenu != null) {
            INSTANCE.serverCarried(abstractContainerMenu.containerId, itemStack);
        } else {
            INSTANCE.cursorItem = itemStack.copy();
        }

        return true;
    }

    public static boolean serverHeldSlot(int i) {
        if (!desync) {
            return false;
        }

        INSTANCE.heldSlot = i;
        return true;
    }

    public static InteractionResult use(
            LocalPlayer localPlayer, InteractionHand interactionHand, BlockPos blockPos) {
        FakeSurroundings fakeSurroundings = INSTANCE;
        if (fakeSurroundings != null && (any || desync)) {
            if (!desync) {
                return FAKE.containsKey(blockPos.asLong()) ? InteractionResult.FAIL : null;
            } else {
                fakeSurroundings.aimed = fakeSurroundings.level.getBlockState(blockPos);
                if (!localPlayer.isShiftKeyDown()
                        || localPlayer.getMainHandItem().isEmpty()
                                && localPlayer.getOffhandItem().isEmpty()) {
                    return !fakeSurroundings.rules.press(
                                            localPlayer, interactionHand, blockPos.immutable())
                                    && !fakeSurroundings.press(localPlayer, blockPos.immutable())
                            ? null
                            : InteractionResult.SUCCESS;
                } else {
                    return null;
                }
            }
        } else {
            return null;
        }
    }

    public static boolean blocksDigging(BlockPos blockPos) {
        return !desync && any && FAKE.containsKey(blockPos.asLong());
    }

    private boolean press(LocalPlayer localPlayer, BlockPos blockPos) {
        ClientLevel clientLevel = this.level;
        BlockState blockState = clientLevel.getBlockState(blockPos);
        if (!(blockState.getBlock() instanceof LeverBlock)
                && !(blockState.getBlock() instanceof ButtonBlock)) {
            MenuType menuType =
                    blockState.is(Blocks.CRAFTING_TABLE)
                            ? MenuType.CRAFTING
                            : (blockState.is(BlockTags.ANVIL)
                                    ? MenuType.ANVIL
                                    : (blockState.is(Blocks.SMITHING_TABLE)
                                            ? MenuType.SMITHING
                                            : (blockState.is(Blocks.GRINDSTONE)
                                                    ? MenuType.GRINDSTONE
                                                    : (blockState.is(Blocks.STONECUTTER)
                                                            ? MenuType.STONECUTTER
                                                            : (blockState.is(Blocks.LOOM)
                                                                    ? MenuType.LOOM
                                                                    : (blockState.is(
                                                                                    Blocks
                                                                                            .CARTOGRAPHY_TABLE)
                                                                            ? MenuType
                                                                                    .CARTOGRAPHY_TABLE
                                                                            : (blockState.is(
                                                                                            Blocks
                                                                                                    .ENCHANTING_TABLE)
                                                                                    ? MenuType
                                                                                            .ENCHANTMENT
                                                                                    : null)))))));
            if (menuType != null) {
                this.show(menuType, blockState.getBlock().getName(), blockPos, null);
                return true;
            }

            BlockEntity blockEntity = clientLevel.getBlockEntity(blockPos);
            if (blockEntity == null) {
                return false;
            }

            BlockPos blockPos1 = null;
            Object object =
                    blockEntity instanceof Nameable nameable
                            ? nameable.getDisplayName()
                            : blockState.getBlock().getName();
            MenuType menuType1;
            if (blockEntity instanceof ChestBlockEntity) {
                blockPos1 = pair(blockState, blockPos);
                if (blockPos1 != null
                        && blockState.getValue(BlockStateProperties.CHEST_TYPE) == ChestType.LEFT) {
                    BlockPos blockPos2 = blockPos1;
                    blockPos1 = blockPos;
                    blockPos = blockPos2;
                }

                if (ChestBlock.isChestBlockedAt(clientLevel, blockPos)
                        || blockPos1 != null
                                && ChestBlock.isChestBlockedAt(clientLevel, blockPos1)) {
                    return true;
                }

                menuType1 = blockPos1 == null ? MenuType.GENERIC_9x3 : MenuType.GENERIC_9x6;
                if (blockPos1 != null
                        && !((BaseContainerBlockEntity) blockEntity).hasCustomName()) {
                    object = Component.translatable("container.chestDouble");
                }
            } else {
                if (blockEntity instanceof EnderChestBlockEntity
                        && ChestBlock.isChestBlockedAt(clientLevel, blockPos)) {
                    return true;
                }

                if (blockEntity instanceof BarrelBlockEntity
                        || blockEntity instanceof EnderChestBlockEntity) {
                    menuType1 = MenuType.GENERIC_9x3;
                } else if (blockEntity instanceof ShulkerBoxBlockEntity) {
                    menuType1 = MenuType.SHULKER_BOX;
                } else if (blockEntity instanceof HopperBlockEntity) {
                    menuType1 = MenuType.HOPPER;
                } else if (blockEntity instanceof DispenserBlockEntity) {
                    menuType1 = MenuType.GENERIC_3x3;
                } else if (blockEntity instanceof SmokerBlockEntity) {
                    menuType1 = MenuType.SMOKER;
                } else if (blockEntity instanceof BlastFurnaceBlockEntity) {
                    menuType1 = MenuType.BLAST_FURNACE;
                } else if (blockEntity instanceof FurnaceBlockEntity) {
                    menuType1 = MenuType.FURNACE;
                } else {
                    if (!(blockEntity instanceof BrewingStandBlockEntity)) {
                        return false;
                    }

                    menuType1 = MenuType.BREWING_STAND;
                }
            }

            this.show(menuType1, (Component) object, blockPos, blockPos1);
            this.lid(true);
            return true;
        } else {
            boolean bl = !(Boolean) blockState.getValue(BlockStateProperties.POWERED);
            clientLevel.setBlock(
                    blockPos,
                    (BlockState) blockState.setValue(BlockStateProperties.POWERED, bl),
                    3);
            this.sound(
                    blockPos,
                    blockState.getBlock() instanceof LeverBlock
                            ? SoundEvents.LEVER_CLICK
                            : (bl
                                    ? SoundEvents.STONE_BUTTON_CLICK_ON
                                    : SoundEvents.STONE_BUTTON_CLICK_OFF));
            return true;
        }
    }

    private void show(
            MenuType menuType, Component component, BlockPos blockPos, BlockPos blockPos1) {
        Minecraft minecraft = Minecraft.getInstance();
        this.closeMenu(minecraft.player);
        MenuScreens.create(menuType, minecraft, 9090, component);
        if (minecraft.player.containerMenu != minecraft.player.inventoryMenu) {
            this.open = minecraft.player.containerMenu;
            this.openAt = blockPos;
            this.openPair = blockPos1;
            SimpleContainer simpleContainer = this.box(blockPos);
            SimpleContainer simpleContainer1 = blockPos1 == null ? null : this.box(blockPos1);
            int i = 0;

            for (Slot slot : this.open.slots) {
                if (slot.container == minecraft.player.getInventory()) {
                    break;
                }

                if (simpleContainer != null && i < simpleContainer.getContainerSize()) {
                    slot.set(simpleContainer.getItem(i));
                } else if (simpleContainer1 != null
                        && i - 27 < simpleContainer1.getContainerSize()) {
                    slot.set(simpleContainer1.getItem(i - 27));
                }

                i++;
            }
        }
    }

    private void closeMenu(LocalPlayer localPlayer) {
        if (this.open != null) {
            AbstractContainerMenu abstractContainerMenu = this.open;
            SimpleContainer simpleContainer = this.box(this.openAt);
            SimpleContainer simpleContainer1 =
                    this.openPair == null ? null : this.box(this.openPair);
            int i = 0;

            for (Slot slot : abstractContainerMenu.slots) {
                if (slot.container == localPlayer.getInventory()) {
                    break;
                }

                ItemStack itemStack = slot.getItem().copy();
                if (simpleContainer != null && i < simpleContainer.getContainerSize()) {
                    simpleContainer.setItem(i, itemStack);
                } else if (simpleContainer1 != null
                        && i - 27 < simpleContainer1.getContainerSize()) {
                    simpleContainer1.setItem(i - 27, itemStack);
                } else if (simpleContainer == null
                        && !itemStack.isEmpty()
                        && slot.mayPlace(itemStack)) {
                    this.give(localPlayer, itemStack);
                }

                i++;
            }

            if (!abstractContainerMenu.getCarried().isEmpty()) {
                this.give(localPlayer, abstractContainerMenu.getCarried().copy());
                abstractContainerMenu.setCarried(ItemStack.EMPTY);
            }

            this.lid(false);
            this.open = null;
            this.openAt = this.openPair = null;
        }
    }

    private void lid(boolean bl) {
        if (this.openAt != null && this.level != null) {
            BlockState blockState = this.level.getBlockState(this.openAt);
            if (blockState.is(Blocks.BARREL)) {
                this.level.setBlock(
                        this.openAt,
                        (BlockState) blockState.setValue(BlockStateProperties.OPEN, bl),
                        18,
                        512);
                this.sound(this.openAt, bl ? SoundEvents.BARREL_OPEN : SoundEvents.BARREL_CLOSE);
            } else {
                BlockEntity blockEntity = this.level.getBlockEntity(this.openAt);
                boolean bl1 =
                        blockEntity instanceof ChestBlockEntity
                                || blockEntity instanceof EnderChestBlockEntity;
                boolean bl2 = blockEntity instanceof ShulkerBoxBlockEntity;
                if (bl1 || bl2) {
                    this.level.blockEvent(this.openAt, blockState.getBlock(), 1, bl ? 1 : 0);
                    if (this.openPair != null) {
                        this.level.blockEvent(this.openPair, blockState.getBlock(), 1, bl ? 1 : 0);
                    }

                    if (this.openPair != null) {
                        Vec3 vec3 =
                                Vec3.atCenterOf(this.openAt)
                                        .add(Vec3.atCenterOf(this.openPair))
                                        .scale(0.5);
                        this.level.playLocalSound(
                                vec3.x,
                                vec3.y,
                                vec3.z,
                                bl ? SoundEvents.CHEST_OPEN : SoundEvents.CHEST_CLOSE,
                                SoundSource.BLOCKS,
                                0.5F,
                                0.9F + this.rng.nextFloat() * 0.1F,
                                false);
                    } else {
                        this.sound(
                                this.openAt,
                                blockEntity instanceof EnderChestBlockEntity
                                        ? (bl
                                                ? SoundEvents.ENDER_CHEST_OPEN
                                                : SoundEvents.ENDER_CHEST_CLOSE)
                                        : (bl2
                                                ? (bl
                                                        ? SoundEvents.SHULKER_BOX_OPEN
                                                        : SoundEvents.SHULKER_BOX_CLOSE)
                                                : (bl
                                                        ? SoundEvents.CHEST_OPEN
                                                        : SoundEvents.CHEST_CLOSE)));
                    }
                }
            }
        }
    }

    private SimpleContainer box(BlockPos blockPos) {
        BlockEntity blockEntity = this.level.getBlockEntity(blockPos);
        boolean bl = blockEntity instanceof EnderChestBlockEntity;
        long l = bl ? Long.MIN_VALUE : blockPos.asLong();
        SimpleContainer simpleContainer = (SimpleContainer) BOXES.get(l);
        if (simpleContainer != null) {
            return simpleContainer;
        }

        int i =
                blockEntity instanceof Container container
                        ? container.getContainerSize()
                        : (bl ? 27 : 0);
        if (i == 0) {
            return null;
        }

        SimpleContainer simpleContainer1 = new SimpleContainer(i);
        boolean bl1 = true;
        if (blockEntity instanceof Container container1) {
            for (int j = 0; j < i; j++) {
                simpleContainer1.setItem(j, container1.getItem(j).copy());
                bl1 &= simpleContainer1.getItem(j).isEmpty();
            }
        }

        if (bl1
                && i == 27
                && (Boolean) this.getSetting("Fill Chests", true)
                && STOCKED.contains(blockPos.asLong())
                && this.plan != null) {
            BlockState blockState = this.level.getBlockState(blockPos);
            BlockPos blockPos1 = pair(blockState, blockPos);
            boolean bl2 =
                    blockPos1 != null
                            && blockState.getValue(BlockStateProperties.CHEST_TYPE)
                                    == ChestType.LEFT;
            Random random =
                    new Random(
                            (blockPos1 == null
                                                    ? blockPos.asLong()
                                                    : Math.min(
                                                            blockPos.asLong(), blockPos1.asLong()))
                                            * 31L
                                    + this.plan.origin.asLong());
            List<ItemStack> list =
                    this.plan.stock != null
                            ? Loot.stock(blockEntity instanceof ChestBlockEntity, 54)
                            : Loot.fill(random, Loot.kind(random), blockPos1 == null ? 27 : 54);

            for (int k = 0; k < i; k++) {
                simpleContainer1.setItem(k, (ItemStack) list.get(bl2 ? k + 27 : k));
            }
        }

        BOXES.put(l, simpleContainer1);
        return simpleContainer1;
    }

    private FakeSurroundings.Held hold(BlockPos blockPos) {
        BlockEntity blockEntity = this.level.getBlockEntity(blockPos);
        SimpleContainer simpleContainer = blockEntity == null ? null : this.box(blockPos);
        BlockPos blockPos1 =
                simpleContainer == null ? null : pair(this.level.getBlockState(blockPos), blockPos);
        if (blockPos1 != null) {
            this.box(blockPos1);
        }

        ArrayList<ItemStack> arrayList = null;
        if (simpleContainer != null && !(blockEntity instanceof EnderChestBlockEntity)) {
            arrayList = new ArrayList<>();

            for (int i = 0; i < simpleContainer.getContainerSize(); i++) {
                arrayList.add(simpleContainer.getItem(i).copy());
            }
        }

        return new FakeSurroundings.Held(
                blockEntity,
                arrayList,
                arrayList != null && !(blockEntity instanceof ShulkerBoxBlockEntity));
    }

    private List<ItemStack> reap(
            BlockPos blockPos,
            BlockState blockState,
            FakeSurroundings.Held held,
            ItemStack itemStack,
            float f) {
        BOXES.remove(blockPos.asLong());
        STOCKED.remove(blockPos.asLong());
        if (blockPos.equals(this.openAt) || blockPos.equals(this.openPair)) {
            this.open = null;
            this.openAt = this.openPair = null;
            Minecraft.getInstance().player.closeContainer();
        }

        if (held.spills) {
            for (ItemStack itemStack1 : held.inside) {
                double d = blockPos.getX() + this.rng.nextDouble() * 0.75 + 0.125;
                double e = blockPos.getY() + this.rng.nextDouble() * 0.75;
                double g = blockPos.getZ() + this.rng.nextDouble() * 0.75 + 0.125;

                while (!itemStack1.isEmpty()) {
                    this.toss(
                            d,
                            e,
                            g,
                            itemStack1.split(this.rng.nextInt(21) + 10),
                            new Vec3(this.spread(), 0.2 + this.spread(), this.spread()),
                            0);
                }
            }
        }

        return Drops.of(this.level, blockPos, blockState, held.data, held.inside, itemStack, f);
    }

    private double spread() {
        return 0.11485000171139836 * (this.rng.nextDouble() - this.rng.nextDouble());
    }

    public List<ItemStack> take(BlockPos blockPos, BlockState blockState, ItemStack itemStack, float f) {
        return this.reap(blockPos, blockState, this.hold(blockPos), itemStack, f);
    }

    public void pop(BlockPos blockPos, ItemStack itemStack) {
        this.toss(
                blockPos.getX() + 0.25 + this.rng.nextDouble() * 0.5,
                blockPos.getY() + 0.125 + this.rng.nextDouble() * 0.5,
                blockPos.getZ() + 0.25 + this.rng.nextDouble() * 0.5,
                itemStack,
                this.scatter(),
                10);
    }

    public List<Entity> things() {
        return this.spawned;
    }

    private static BlockPos pair(BlockState blockState, BlockPos blockPos) {
        if (!blockState.hasProperty(BlockStateProperties.CHEST_TYPE)) {
            return null;
        }

        Direction direction =
                (Direction) blockState.getValue(BlockStateProperties.HORIZONTAL_FACING);
        ChestType chestType = (ChestType) blockState.getValue(BlockStateProperties.CHEST_TYPE);
        return chestType == ChestType.LEFT
                ? blockPos.relative(direction.getClockWise())
                : (chestType == ChestType.RIGHT
                        ? blockPos.relative(direction.getCounterClockWise())
                        : null);
    }

    private void give(LocalPlayer localPlayer, ItemStack itemStack) {
        if (!itemStack.isEmpty()
                && (!localPlayer.getInventory().add(itemStack) || !itemStack.isEmpty())) {
            this.toss(
                    localPlayer.getX(),
                    localPlayer.getEyeY() - 0.3,
                    localPlayer.getZ(),
                    itemStack,
                    localPlayer.getLookAngle().scale(0.3),
                    40);
        }
    }

    private void toss(double d, double e, double f, ItemStack itemStack, Vec3 vec3) {
        this.toss(d, e, f, itemStack, vec3, 10);
    }

    private void toss(double d, double e, double f, ItemStack itemStack, Vec3 vec3, int i) {
        if (!itemStack.isEmpty() && this.level != null) {
            ItemEntity itemEntity =
                    new ItemEntity(this.level, d, e, f, itemStack.copy(), vec3.x, vec3.y, vec3.z);
            itemEntity.setPickUpDelay(i);
            this.add(itemEntity);
        }
    }

    public static void dropped(LocalPlayer localPlayer, ItemStack itemStack) {
        FakeSurroundings fakeSurroundings = INSTANCE;
        if (fakeSurroundings != null && desync && !itemStack.isEmpty()) {
            Vec3 vec3 = localPlayer.getLookAngle();
            fakeSurroundings.toss(
                    localPlayer.getX(),
                    localPlayer.getEyeY() - 0.3,
                    localPlayer.getZ(),
                    itemStack,
                    new Vec3(vec3.x * 0.3, vec3.y * 0.3 + 0.1, vec3.z * 0.3),
                    40);
        }
    }

    public static BlockState breaking(BlockPos blockPos) {
        FakeSurroundings fakeSurroundings = INSTANCE;
        breaking = null;
        if (fakeSurroundings != null && desync && fakeSurroundings.level != null) {
            breaking = fakeSurroundings.hold(blockPos.immutable());
            return fakeSurroundings.level.getBlockState(blockPos);
        } else {
            return null;
        }
    }

    public static void broke(BlockPos blockPos, BlockState blockState) {
        FakeSurroundings fakeSurroundings = INSTANCE;
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        FakeSurroundings.Held held = breaking;
        breaking = null;
        if (fakeSurroundings != null && desync && localPlayer != null && held != null) {
            ItemStack itemStack = localPlayer.getMainHandItem();
            ItemStack itemStack1 = itemStack.copy();
            List<ItemStack> list = fakeSurroundings.reap(blockPos, blockState, held, itemStack1, 0.0F);
            if (localPlayer.hasInfiniteMaterials()) {
                if (held.data instanceof ShulkerBoxBlockEntity
                        && held.inside.stream().anyMatch(itemStack4 -> !itemStack4.isEmpty())) {
                    for (ItemStack itemStack3 : (Iterable<ItemStack>) list) {
                        fakeSurroundings.pop(blockPos, itemStack3);
                    }
                }
            } else {
                Tool tool = (Tool) itemStack1.get(DataComponents.TOOL);
                if (tool != null
                        && blockState.getDestroySpeed(fakeSurroundings.level, blockPos) != 0.0F) {
                    fakeSurroundings.rules.wear(localPlayer, itemStack, tool.damagePerBlock());
                }

                if (!blockState.requiresCorrectToolForDrops()
                        || itemStack1.isCorrectToolForDrops(blockState)) {
                    for (ItemStack itemStack2 : (Iterable<ItemStack>) list) {
                        fakeSurroundings.pop(blockPos, itemStack2);
                    }

                    if (Drops.level(itemStack1, "silk_touch") <= 0) {
                        int i = Rules.worth(blockState);
                        if (i > 0) {
                            fakeSurroundings.rules.orbs(Vec3.atCenterOf(blockPos), i);
                        }

                        if (blockState.is(Blocks.ICE)
                                && Moves.blocksMotion(
                                        fakeSurroundings.level.getBlockState(blockPos.below()))) {
                            fakeSurroundings.level.setBlock(
                                    blockPos, Blocks.WATER.defaultBlockState(), 3);
                        }
                    }
                }
            }
        }
    }

    private Vec3 scatter() {
        return new Vec3(this.rng.nextDouble() * 0.2 - 0.1, 0.2, this.rng.nextDouble() * 0.2 - 0.1);
    }

    public static boolean touch(
            LocalPlayer localPlayer, InteractionHand interactionHand, Entity entity) {
        FakeSurroundings fakeSurroundings = INSTANCE;
        if (fakeSurroundings == null || !isFake(entity)) {
            return false;
        }

        if (!desync) {
            return true;
        }

        if (entity instanceof ItemFrame itemFrame) {
            ItemStack itemStack1 = localPlayer.getItemInHand(interactionHand);
            if (!itemFrame.getItem().isEmpty()) {
                itemFrame.setRotation(itemFrame.getRotation() + 1);
                fakeSurroundings.sound(
                        itemFrame.blockPosition(), SoundEvents.ITEM_FRAME_ROTATE_ITEM);
            } else if (!itemStack1.isEmpty()) {
                itemFrame.setItem(itemStack1.copyWithCount(1), false);
                if (!localPlayer.hasInfiniteMaterials()) {
                    itemStack1.shrink(1);
                }

                fakeSurroundings.sound(itemFrame.blockPosition(), SoundEvents.ITEM_FRAME_ADD_ITEM);
            }

            return true;
        } else if (entity instanceof ArmorStand armorStand) {
            ItemStack itemStack = localPlayer.getItemInHand(interactionHand);
            EquipmentSlot equipmentSlot =
                    itemStack.isEmpty() ? null : armorStand.getEquipmentSlotForItem(itemStack);
            if (itemStack.isEmpty()) {
                for (EquipmentSlot equipmentSlot1 :
                        new EquipmentSlot[] {
                            EquipmentSlot.HEAD,
                            EquipmentSlot.CHEST,
                            EquipmentSlot.LEGS,
                            EquipmentSlot.FEET,
                            EquipmentSlot.MAINHAND
                        }) {
                    if (!armorStand.getItemBySlot(equipmentSlot1).isEmpty()) {
                        equipmentSlot = equipmentSlot1;
                        break;
                    }
                }
            }

            if (equipmentSlot == null) {
                return true;
            }

            ItemStack itemStack2 = armorStand.getItemBySlot(equipmentSlot).copy();
            armorStand.setItemSlot(equipmentSlot, itemStack.copy());
            localPlayer.setItemInHand(interactionHand, itemStack2);
            fakeSurroundings.sound(
                    armorStand.blockPosition(),
                    (SoundEvent) SoundEvents.ARMOR_EQUIP_GENERIC.value());
            return true;
        } else {
            return true;
        }
    }

    public static boolean punch(LocalPlayer localPlayer, Entity entity) {
        FakeSurroundings fakeSurroundings = INSTANCE;
        if (fakeSurroundings != null && isFake(entity)) {
            if (desync) {
                fakeSurroundings.hit(localPlayer, entity);
            }

            return true;
        } else {
            return false;
        }
    }

    private void hit(LocalPlayer localPlayer, Entity entity) {
        float f = localPlayer.getAttackStrengthScale(0.5F);
        float g =
                FakePlayer.attackDamage(localPlayer, localPlayer.getMainHandItem())
                        * (0.2F + f * f * 0.8F);
        boolean bl = f > 0.9F;
        boolean bl1 =
                bl
                        && localPlayer.fallDistance > 0.0
                        && !localPlayer.onGround()
                        && !localPlayer.isSprinting();
        if (entity instanceof ItemFrame itemFrame) {
            if (!itemFrame.getItem().isEmpty()) {
                this.toss(
                        itemFrame.getX(),
                        itemFrame.getY(),
                        itemFrame.getZ(),
                        itemFrame.getItem(),
                        this.scatter());
                itemFrame.setItem(ItemStack.EMPTY, false);
                this.sound(itemFrame.blockPosition(), SoundEvents.ITEM_FRAME_REMOVE_ITEM);
            } else {
                this.toss(
                        itemFrame.getX(),
                        itemFrame.getY(),
                        itemFrame.getZ(),
                        new ItemStack(
                                itemFrame instanceof GlowItemFrame
                                        ? Items.GLOW_ITEM_FRAME
                                        : Items.ITEM_FRAME),
                        this.scatter());
                this.gone(itemFrame);
                this.sound(itemFrame.blockPosition(), SoundEvents.ITEM_FRAME_BREAK);
            }
        } else if (entity instanceof EndCrystal) {
            this.gone(entity);
            this.rules.explode(localPlayer, entity.position(), 6.0F, false);
        } else if (entity instanceof ArmorStand armorStand) {
            for (EquipmentSlot equipmentSlot : EquipmentSlot.values()) {
                this.toss(
                        armorStand.getX(),
                        armorStand.getY() + 1.0,
                        armorStand.getZ(),
                        armorStand.getItemBySlot(equipmentSlot),
                        this.scatter());
            }

            this.toss(
                    armorStand.getX(),
                    armorStand.getY() + 0.5,
                    armorStand.getZ(),
                    new ItemStack(Items.ARMOR_STAND),
                    this.scatter());
            this.sound(armorStand.blockPosition(), SoundEvents.ARMOR_STAND_BREAK);
            this.poof(armorStand);
            this.gone(armorStand);
        } else if (entity instanceof LivingEntity livingEntity
                && !this.dying.containsKey(livingEntity.getId())
                && livingEntity.hurtTime <= 5) {
            if (bl1) {
                g *= 1.5F;
            }

            this.strike(localPlayer, livingEntity, g);
            Weapon weapon = (Weapon) localPlayer.getMainHandItem().get(DataComponents.WEAPON);
            if (weapon != null) {
                this.rules.wear(
                        localPlayer, localPlayer.getMainHandItem(), weapon.itemDamagePerAttack());
            }

            double d = livingEntity.getX() - localPlayer.getX();
            double e = livingEntity.getZ() - localPlayer.getZ();
            double h = Math.max(0.01, Math.sqrt(d * d + e * e));
            double i = localPlayer.isSprinting() && bl ? 0.8 : 0.4;
            livingEntity.setDeltaMovement(d / h * i, 0.36, e / h * i);
            SoundEvent soundEvent =
                    bl1
                            ? SoundEvents.PLAYER_ATTACK_CRIT
                            : (localPlayer.isSprinting() && bl
                                    ? SoundEvents.PLAYER_ATTACK_KNOCKBACK
                                    : (bl
                                            ? SoundEvents.PLAYER_ATTACK_STRONG
                                            : SoundEvents.PLAYER_ATTACK_WEAK));
            this.level.playLocalSound(
                    localPlayer.getX(),
                    localPlayer.getY(),
                    localPlayer.getZ(),
                    soundEvent,
                    SoundSource.PLAYERS,
                    1.0F,
                    1.0F,
                    false);
            if (bl1) {
                Minecraft.getInstance()
                        .particleEngine
                        .createTrackingEmitter(livingEntity, ParticleTypes.CRIT);
            }
        }
    }

    public void strike(LocalPlayer localPlayer, LivingEntity livingEntity, float f) {
        if (!this.dying.containsKey(livingEntity.getId())) {
            livingEntity.setHealth(livingEntity.getHealth() - f);
            livingEntity.animateHurt(
                    (float)
                                    Math.toDegrees(
                                            Math.atan2(
                                                    localPlayer.getZ() - livingEntity.getZ(),
                                                    localPlayer.getX() - livingEntity.getX()))
                            - livingEntity.getYRot());
            if (livingEntity.getHealth() <= 0.0F) {
                this.dying.put(livingEntity.getId(), 0);
            }
        }
    }

    public void unhang(ItemFrame itemFrame) {
        this.toss(
                itemFrame.getX(),
                itemFrame.getY(),
                itemFrame.getZ(),
                itemFrame.getItem(),
                this.scatter());
        this.toss(
                itemFrame.getX(),
                itemFrame.getY(),
                itemFrame.getZ(),
                new ItemStack(
                        itemFrame instanceof GlowItemFrame
                                ? Items.GLOW_ITEM_FRAME
                                : Items.ITEM_FRAME),
                this.scatter());
        this.gone(itemFrame);
        this.sound(itemFrame.blockPosition(), SoundEvents.ITEM_FRAME_BREAK);
    }

    public Entity create(String string) {
        return (BuiltInRegistries.ENTITY_TYPE.getValue(
                                Identifier.withDefaultNamespace(string)))
                .create(this.level, new EntitySpawnRequest(EntitySpawnReason.LOAD, false));
    }

    public void gone(Entity entity) {
        this.spawned.remove(entity);
        this.level.removeEntity(entity.getId(), RemovalReason.DISCARDED);
    }

    private void sound(BlockPos blockPos, SoundEvent soundEvent) {
        this.level.playLocalSound(
                blockPos.getX() + 0.5,
                blockPos.getY() + 0.5,
                blockPos.getZ() + 0.5,
                soundEvent,
                SoundSource.BLOCKS,
                0.5F,
                0.9F + this.rng.nextFloat() * 0.1F,
                false);
    }

    private String text(String string, String string1) {
        return (String) this.getSetting(string, string1);
    }

    private String settings() {
        String string5 = this.text("Base", "Bastion Stash");
        String string6 =
                "Custom".equals(this.text("Base", "")) ? this.text("Schematic File", "") : "";
        String string7 = this.text("Main Block", "Original");
        String string4 = String.valueOf(String.valueOf(this.getSetting("Entities", true)));
        String string3 = String.valueOf(String.valueOf(this.getSetting("Fill Chests", true)));
        String string2 = String.valueOf(string7);
        String string1 = String.valueOf(string6);
        String string = String.valueOf(string5);
        return string
                + "|"
                + string1
                + "|"
                + string2
                + "|"
                + string3
                + "|"
                + string4;
    }

    private FakeSurroundings.Plan make(BlockPos blockPos, Direction direction) throws Exception {
        String string = this.text("Base", "Bastion Stash");

        Schematic schematic =
                switch (string) {
                    case "Custom" ->
                            Schematic.custom(this.text("Schematic File", ""));
                    case "Donut Stash" ->
                            Schematic.builtin("donut_stash");
                    case "Gambling Stash" ->
                            Schematic.builtin("gambling_stash");
                    case "Japan Casino" ->
                            Schematic.builtin("japan_casino");
                    case "Spawn" ->
                            Schematic.builtin("spawn");
                    case "Ely spam" ->
                            Schematic.builtin("ely_spam");
                    case "Ruined Cathedral" ->
                            Schematic.builtin("ruined_cathedral");
                    default -> Schematic.builtin("bastion_stash");
                };
        String string2 = this.text("Main Block", "Original");
        if (!"Original".equals(string2)) {
            BuiltInRegistries.BLOCK
                    .getOptional(
                            Identifier.withDefaultNamespace(
                                    string2.toLowerCase(Locale.ROOT).trim().replace(' ', '_')))
                    .ifPresent(schematic::swapMain);
        }

        FakeSurroundings.Plan planx = new FakeSurroundings.Plan();
        planx.origin = blockPos;
        planx.stock = schematic.stock;
        planx.sx = schematic.standX;
        planx.sy = schematic.standY;
        planx.sz = schematic.standZ;
        planx.turn =
                Rotation.values()[Math.floorMod(direction.get2DDataValue() - schematic.face, 4)];
        int i = 0;

        for (int j = 0; j < schematic.cells.length; j++) {
            if (!schematic.keepsWorld(j)) {
                i++;
            }
        }

        long[] p = new long[i];
        BlockState[] blockStates = new BlockState[i];
        CompoundTag[] compoundTags = new CompoundTag[i];
        float[] f = new float[i];
        String string1 = this.text("Build Style", "Wave");
        Random random = new Random();
        float g = 0.01F;
        int k = 0;
        int l = 0;

        while (k < schematic.cells.length) {
            if (!schematic.keepsWorld(k)) {
                int m = k % schematic.w - schematic.standX;
                int n = k / schematic.w % schematic.l - schematic.standZ;
                int o = k / (schematic.w * schematic.l) - schematic.standY;
                p[l] = new BlockPos(m, o, n).rotate(planx.turn).offset(blockPos).asLong();
                blockStates[l] = schematic.cells[k].rotate(planx.turn);
                compoundTags[l] = (CompoundTag) schematic.tiles.get(k);
                float h = (float) Math.sqrt(m * m + n * n);
                boolean bl = h < 2.5F && o < 0 && o > -4;
                float w;
                if (bl) {
                    w = 0.0F;
                } else {
                    switch (string1) {
                        case "Rise":
                            w =
                                    (o + schematic.standY) * 3.0F
                                            + h * 0.08F
                                            + random.nextFloat() * 1.5F;
                            break;
                        case "Scatter":
                            w =
                                    blockStates[l].isAir()
                                            ? random.nextFloat() * 14.0F
                                            : random.nextFloat() * 22.0F
                                                    + Math.min(
                                                            12.0F,
                                                            h * 0.15F + Math.max(0, o) * 0.5F);
                            break;
                        default:
                            w =
                                    Math.max(
                                            0.0F,
                                            h
                                                    - 2.0F
                                                    + Math.abs(o + 1) * 1.1F
                                                    + random.nextFloat() * 2.2F);
                    }
                }

                f[l] = w;
                g = Math.max(g, f[l]);
                l++;
            }

            k++;
        }

        HashMap<Long, Integer> hashMap = new HashMap<>();

        for (int q = 0; q < i; q++) {
            if (blockStates[q].getBlock() instanceof ChestBlock
                    && blockStates[q].getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
                hashMap.put(p[q], q);
            }
        }

        for (var entry : hashMap.entrySet()) {
            int s = (Integer) entry.getValue();
            Integer integer =
                    (Integer)
                            hashMap.get(
                                    BlockPos.of(p[s])
                                            .relative(
                                                    ChestBlock.getConnectedDirection(
                                                            blockStates[s]))
                                            .asLong());
            if (integer != null) {
                f[s] = f[integer] = Math.max(f[s], f[integer]);
            }
        }

        float r = Nums.clamp((Float) this.getSetting("Build Time", 4.0F), 0.5F, 20.0F);
        Integer[] integers = new Integer[i];

        for (int t = 0; t < i; t++) {
            f[t] = f[t] / g * r;
            integers[t] = t;
        }

        Arrays.sort(integers, (integer1, integer2) -> Float.compare(f[integer1], f[integer2]));
        planx.pos = new long[i];
        planx.state = new BlockState[i];
        planx.at = new float[i];
        planx.tile = new CompoundTag[i];

        for (int u = 0; u < i; u++) {
            int v = integers[u];
            planx.pos[u] = p[v];
            planx.state[u] = blockStates[v];
            planx.at[u] = f[v];
            planx.tile[u] = compoundTags[v];
        }

        planx.ents = this.getSetting("Entities", true) ? schematic.entities : List.of();
        planx.entAt = new float[planx.ents.size()];
        Arrays.fill(planx.entAt, r);

        try {
            planx.fx =
                    BuildFx.bake(
                            planx.pos, planx.state, planx.at, blockPos, FakeSurroundings::sprite);
        } catch (Throwable throwable) {
            Clarity.LOGGER.warn("[Clarity] build effect", throwable);
        }

        return planx;
    }

    private static boolean sticky(BlockState blockState) {
        Block block = blockState.getBlock();
        return !blockState.getFluidState().isEmpty()
                || blockState.is(BlockTags.CLIMBABLE)
                || block.getFriction() != 0.6F
                || block.getSpeedFactor() != 1.0F
                || block.getJumpFactor() != 1.0F
                || blockState.is(Blocks.COBWEB)
                || blockState.is(Blocks.POWDER_SNOW)
                || blockState.is(Blocks.SWEET_BERRY_BUSH)
                || blockState.is(Blocks.BUBBLE_COLUMN)
                || blockState.is(Blocks.MOVING_PISTON);
    }

    private void put(
            ClientLevel clientLevel, long l, BlockState blockState, CompoundTag compoundTag) {
        BlockPos blockPos = BlockPos.of(l);
        if (blockPos.getY() >= clientLevel.getMinY()
                && blockPos.getY() <= clientLevel.getMaxY()
                && clientLevel.hasChunkAt(blockPos)) {
            BlockState blockState1 = clientLevel.getBlockState(blockPos);
            if (blockState1 != blockState || compoundTag != null) {
                if (desync || FAKE.containsKey(l) || !sticky(blockState1) && !sticky(blockState)) {
                    keep(clientLevel, blockPos);
                    FAKE.put(l, blockState);
                    if (blockState.hasBlockEntity()) {
                        STOCKED.add(l);
                    }

                    any = true;
                    write(clientLevel, blockPos, blockState);
                    if (compoundTag != null && blockState.hasBlockEntity()) {
                        try {
                            BlockEntity blockEntity =
                                    BlockEntity.loadStatic(
                                            blockPos,
                                            blockState,
                                            compoundTag,
                                            clientLevel.registryAccess());
                            if (blockEntity != null) {
                                clientLevel.setBlockEntity(blockEntity);
                            }
                        } catch (Throwable throwable) {
                        }
                    }
                }
            }
        }
    }

    private static void giveBack(ClientLevel clientLevel, long l) {
        FAKE.remove(l);
        STOCKED.remove(l);
        FakeSurroundings.Kept kept = (FakeSurroundings.Kept) REAL.remove(l);
        BlockPos blockPos = BlockPos.of(l);
        if (kept != null && clientLevel.hasChunkAt(blockPos)) {
            write(clientLevel, blockPos, kept.state);
            if (kept.data != null) {
                try {
                    kept.data.clearRemoved();
                    clientLevel.setBlockEntity(kept.data);
                } catch (Throwable throwable) {
                }
            }
        }
    }

    private void wipe() {
        ClientLevel clientLevel = Minecraft.getInstance().level;
        if (clientLevel != null && clientLevel == this.level) {
            for (long l : REAL.keySet().toLongArray()) {
                giveBack(clientLevel, l);
            }

            this.dropEntities(clientLevel, false);
        }

        this.forget();
    }

    private void forget() {
        FAKE.clear();
        REAL.clear();
        CHUNKS.clear();
        BOXES.clear();
        STOCKED.clear();
        this.spawned.clear();
        this.dying.clear();
        this.rules.reset();
        breaking = null;
        BuildFx.free(this.fx);
        this.fx = null;
        any = false;
        this.plan = null;
        this.cursor = this.entCursor = 0;
        this.clock = 0.0F;
        this.removing = false;
        this.making = null;
        this.open = null;
        this.openAt = this.openPair = null;
    }

    private void dropEntities(ClientLevel clientLevel, boolean bl) {
        for (Entity entity : (Iterable<Entity>) this.spawned) {
            if (bl && entity instanceof LivingEntity) {
                this.poof(entity);
            }

            try {
                clientLevel.removeEntity(entity.getId(), RemovalReason.DISCARDED);
            } catch (Throwable throwable) {
            }
        }

        this.spawned.clear();
        this.dying.clear();
    }

    private void poof(Entity entity) {
        for (int i = 0; i < 8; i++) {
            this.level.addParticle(
                    ParticleTypes.POOF,
                    entity.getX() + this.rng.nextGaussian() * 0.3,
                    entity.getY() + this.rng.nextDouble() * entity.getBbHeight(),
                    entity.getZ() + this.rng.nextGaussian() * 0.3,
                    0.0,
                    0.02,
                    0.0);
        }
    }

    private void fail(String string) {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (localPlayer != null) {
            localPlayer.sendOverlayMessage(Component.literal(string));
        }

        this.setEnabled(false);
    }

    private void step() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel clientLevel = minecraft.level;
        LocalPlayer localPlayer = minecraft.player;
        if (clientLevel != this.level) {
            settling = false;
            desync = false;
            this.rules.clear();
            this.forget();
            Money.clear();
            this.level = clientLevel;
            if (clientLevel != null && this.isEnabled()) {
                this.setEnabled(false);
                return;
            }
        }

        if (clientLevel != null && localPlayer != null) {
            if (this.removing) {
                this.takeDown(clientLevel);
            } else if (this.isEnabled()) {
                if (!this.wantsDesync()) {
                    settling = false;
                    if (desync) {
                        this.thaw();
                    }
                } else if (!desync && !this.settle(localPlayer)) {
                    return;
                }

                String string = this.settings();
                long l = System.currentTimeMillis();
                if (!string.equals(this.look)) {
                    this.look = string;
                    this.lookAt = l;
                }

                if (this.plan == null && this.making == null) {
                    this.anchor =
                            desync
                                    ? BlockPos.containing(
                                            this.body.x, this.body.y + 0.01, this.body.z)
                                    : localPlayer.blockPosition();
                    if (!any) {
                        this.facing = Direction.fromYRot(localPlayer.getYRot());
                    }

                    BlockPos blockPos = this.anchor;
                    Direction direction = this.facing;
                    this.making =
                            CompletableFuture.supplyAsync(
                                    () -> {
                                        try {
                                            return this.make(blockPos, direction);
                                        } catch (Exception exception) {
                                            throw new CompletionException(exception);
                                        }
                                    });
                    this.built = string;
                }

                if (this.making != null && this.making.isDone()) {
                    try {
                        this.plan = (FakeSurroundings.Plan) this.making.join();
                    } catch (Throwable throwable) {
                        Throwable throwable1 =
                                throwable.getCause() == null ? throwable : throwable.getCause();
                        Clarity.LOGGER.warn("[Clarity] could not build the schematic", throwable1);
                        this.making = null;
                        this.fail(
                                throwable1 instanceof IOException && throwable1.getMessage() != null
                                        ? throwable1.getMessage()
                                        : "That schematic couldn't be read");
                        return;
                    }

                    this.making = null;
                    this.cursor = this.entCursor = 0;
                    this.clock = this.shown = -0.55F;
                    BuildFx.free(this.fx);
                    this.fx = this.plan.fx;
                    this.plan.fx = null;
                    this.last = this.shownAt = System.nanoTime();
                }

                if (this.plan != null && !string.equals(this.built) && l - this.lookAt > 500L) {
                    this.closeMenu(localPlayer);

                    for (long m : REAL.keySet().toLongArray()) {
                        giveBack(clientLevel, m);
                    }

                    this.dropEntities(clientLevel, false);
                    this.forget();
                    if (desync) {
                        this.home(localPlayer);
                    }
                } else {
                    if (this.plan != null) {
                        this.buildUp(clientLevel);
                    }

                    if (desync) {
                        this.live(minecraft, localPlayer);
                    }

                    this.faces(localPlayer);
                }
            }
        }
    }

    private boolean settle(LocalPlayer localPlayer) {
        boolean bl =
                localPlayer.onGround()
                        && !localPlayer.isPassenger()
                        && !localPlayer.isInWater()
                        && !localPlayer.isInLava()
                        && !localPlayer.isFallFlying();
        settling = bl;
        if (!bl) {
            this.calm = 0;
            if (this.waited++ % 40 == 10) {
                localPlayer.sendOverlayMessage(Component.literal("Stand on solid ground to start Fake Surroundings"));
            }

            return false;
        } else {
            boolean bl1 =
                    !localPlayer.isSprinting()
                            && !localPlayer.isShiftKeyDown()
                            && !localPlayer.isUsingItem()
                            && localPlayer.getDeltaMovement().horizontalDistanceSqr() < 1.0E-6
                            && localPlayer
                                            .position()
                                            .distanceToSqr(
                                                    localPlayer.xo, localPlayer.yo, localPlayer.zo)
                                    < 1.0E-7
                            && localPlayer.getLastSentInput().equals(Input.EMPTY);
            this.calm = bl1 ? this.calm + 1 : 0;
            if (this.calm < 3) {
                return false;
            }

            this.freeze(localPlayer);
            return true;
        }
    }

    private void live(Minecraft minecraft, LocalPlayer localPlayer) {
        if (this.open != null && localPlayer.containerMenu != this.open) {
            this.closeMenu(localPlayer);
        }

        this.menus(localPlayer);
        this.equipSounds(localPlayer);
        if (localPlayer.isUsingItem() && localPlayer.getUseItemRemainingTicks() <= 1) {
            InteractionHand interactionHand = localPlayer.getUsedItemHand();
            ItemStack itemStack = localPlayer.getUseItem();
            if (!itemStack.useOnRelease()) {
                ItemStack itemStack1 = itemStack.copy();
                ItemStack itemStack2 = itemStack.finishUsingItem(this.level, localPlayer);
                localPlayer.setItemInHand(interactionHand, itemStack2);
                localPlayer.stopUsingItem();
                this.rules.finish(localPlayer, itemStack1);
            }
        }

        if (localPlayer.getY() < this.level.getMinY() - 20) {
            this.home(localPlayer);
        }

        if (this.open == null && !(minecraft.gui.screen() instanceof AbstractContainerScreen)) {
            for (Slot slot : localPlayer.inventoryMenu.getInputGridSlots()) {
                if (slot.hasItem()) {
                    ItemStack itemStack5 = slot.getItem().copy();
                    slot.set(ItemStack.EMPTY);
                    this.give(localPlayer, itemStack5);
                }
            }

            if (!localPlayer.inventoryMenu.getCarried().isEmpty()) {
                ItemStack itemStack4 = localPlayer.inventoryMenu.getCarried().copy();
                localPlayer.inventoryMenu.setCarried(ItemStack.EMPTY);
                this.give(localPlayer, itemStack4);
            }
        }

        this.rules.tick(localPlayer);
        if (localPlayer.tickCount % 20 == 0) {
            this.merge();
        }

        for (int i = this.spawned.size() - 1; i >= 0; i--) {
            Entity entity = (Entity) this.spawned.get(i);
            if (entity.isRemoved()) {
                this.spawned.remove(i);
            } else if (entity instanceof ItemEntity itemEntity) {
                if (!itemEntity.hasPickUpDelay()
                        && localPlayer
                                .getBoundingBox()
                                .inflate(1.0, 0.5, 1.0)
                                .intersects(itemEntity.getBoundingBox())) {
                    int j = itemEntity.getItem().getCount();
                    ItemStack itemStack3 = itemEntity.getItem().copy();
                    localPlayer.getInventory().add(itemStack3);
                    if (itemStack3.getCount() != j) {
                        this.rules.take(localPlayer, itemEntity, j - itemStack3.getCount());
                    }
                }
            } else if (entity instanceof ExperienceOrb experienceOrb) {
                this.rules.orb(localPlayer, experienceOrb);
            } else if (entity instanceof LivingEntity livingEntity
                    && !(entity instanceof ArmorStand)) {
                Integer integer = (Integer) this.dying.get(livingEntity.getId());
                if (integer != null) {
                    livingEntity.deathTime = integer;
                    if (integer >= 20) {
                        this.poof(livingEntity);
                        this.dying.remove(livingEntity.getId());
                        this.gone(livingEntity);
                        continue;
                    }

                    this.dying.put(livingEntity.getId(), integer + 1);
                }

                Vec3 vec3 = livingEntity.getDeltaMovement();
                if (vec3.lengthSqr() > 1.0E-5) {
                    livingEntity.move(MoverType.SELF, vec3);
                    double d = livingEntity.onGround() ? 0.546 : 0.91;
                    vec3 =
                            new Vec3(
                                    vec3.x * d,
                                    livingEntity.onGround() ? 0.0 : (vec3.y - 0.08) * 0.98,
                                    vec3.z * d);
                    livingEntity.setDeltaMovement(
                            livingEntity.onGround() && vec3.horizontalDistanceSqr() < 1.0E-4
                                    ? Vec3.ZERO
                                    : vec3);
                }
            }
        }
    }

    private AbstractContainerMenu serverMenu(LocalPlayer localPlayer) {
        AbstractContainerMenu abstractContainerMenu = localPlayer.containerMenu;
        if (abstractContainerMenu == localPlayer.inventoryMenu
                || abstractContainerMenu == this.open) {
            abstractContainerMenu = null;
        }

        if (abstractContainerMenu == this.server) {
            return abstractContainerMenu;
        }

        this.finish(localPlayer);
        this.server = abstractContainerMenu;
        this.theirs.clear();
        this.theirCursor = false;
        if (abstractContainerMenu == null) {
            return null;
        }

        Screen screen = Minecraft.getInstance().gui.screen();
        String string =
                screen == null ? "" : screen.getTitle().getString().toLowerCase(Locale.ROOT);
        boolean bl =
                System.currentTimeMillis() - this.commandAt < 10000L
                        && this.lastCommand.equalsIgnoreCase("sell");
        this.selling = bl || string.matches("sell( items?)?");
        this.lastCommand = "";
        this.remember(localPlayer);
        return abstractContainerMenu;
    }

    private void remember(LocalPlayer localPlayer) {
        for (int i = 0; i < 43; i++) {
            this.before[i] = localPlayer.getInventory().getItem(i).copy();
        }

        this.carriedBefore = localPlayer.containerMenu.getCarried().copy();
    }

    private void menus(LocalPlayer localPlayer) {
        Inventory inventory = localPlayer.getInventory();

        for (int i = 0; i < 43; i++) {
            Prices.clean(inventory.getItem(i));
        }

        if (this.serverMenu(localPlayer) != null) {
            this.remember(localPlayer);
        }
    }

    private void finish(LocalPlayer localPlayer) {
        AbstractContainerMenu abstractContainerMenu = this.server;
        this.server = null;
        if (abstractContainerMenu != null) {
            double d = 0.0;

            for (Slot slot : abstractContainerMenu.slots) {
                if (slot.container != localPlayer.getInventory() && slot.hasItem()) {
                    ItemStack itemStack = slot.getItem();
                    ItemStack itemStack1 = (ItemStack) this.theirs.get(slot.index);
                    if (itemStack1 == null
                            || !ItemStack.isSameItemSameComponents(itemStack1, itemStack)) {
                        double e = this.selling ? Prices.sale(itemStack) : 0.0;
                        if (e > 0.0) {
                            d += e;
                        } else {
                            this.give(localPlayer, itemStack.copy());
                        }
                    }
                }
            }

            if (!abstractContainerMenu.getCarried().isEmpty() && !this.theirCursor) {
                this.give(localPlayer, abstractContainerMenu.getCarried().copy());
            }

            abstractContainerMenu.setCarried(ItemStack.EMPTY);
            this.sold(localPlayer, d);
        }
    }

    private void sold(LocalPlayer localPlayer, double d) {
        if (!(d <= 0.0)) {
            Money.add(d);
            ChatFormatting chatFormatting = ChatFormatting.WHITE;
            MutableComponent mutableComponent1 =
                    Component.empty()
                            .append(Component.literal("$").withStyle(ChatFormatting.GREEN));
            String string = String.valueOf(Prices.text(d));
            MutableComponent mutableComponent =
                    mutableComponent1.append(
                            Component.literal(" " + string).withStyle(chatFormatting));
            localPlayer.sendSystemMessage(mutableComponent);
            localPlayer.sendOverlayMessage(mutableComponent);
            this.level.playLocalSound(
                    localPlayer.getX(),
                    localPlayer.getY(),
                    localPlayer.getZ(),
                    SoundEvents.PLAYER_LEVELUP,
                    SoundSource.PLAYERS,
                    1.0F,
                    2.0F,
                    false);
        }
    }

    private void arrive(LocalPlayer localPlayer, int i, ItemStack itemStack) {
        ItemStack itemStack1 = this.pack[i];
        this.pack[i] = itemStack.copy();
        Prices.learn(itemStack);
        if (!ItemStack.matches(itemStack1, itemStack)) {
            Inventory inventory = localPlayer.getInventory();
            if (ItemStack.matches(
                    Prices.clean(itemStack1.copy()), Prices.clean(inventory.getItem(i).copy()))) {
                inventory.setItem(i, Prices.clean(itemStack.copy()));
            }
        }
    }

    private void serverCarried(int i, ItemStack itemStack) {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        AbstractContainerMenu abstractContainerMenu =
                localPlayer == null ? null : this.serverMenu(localPlayer);
        if (abstractContainerMenu != null && abstractContainerMenu.containerId == i) {
            if (this.theirCursor || abstractContainerMenu.getCarried().isEmpty()) {
                abstractContainerMenu.setCarried(itemStack.copy());
                this.theirCursor = !itemStack.isEmpty();
            }
        }
    }

    public static boolean priced(ItemStack itemStack) {
        FakeSurroundings fakeSurroundings = INSTANCE;
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (fakeSurroundings != null && desync && localPlayer != null) {
            AbstractContainerMenu abstractContainerMenu = fakeSurroundings.server;
            if (abstractContainerMenu != null
                    && localPlayer.containerMenu == abstractContainerMenu) {
                for (Slot slot : abstractContainerMenu.slots) {
                    if (slot.getItem() == itemStack
                            && slot.container != localPlayer.getInventory()) {
                        ItemStack itemStack1 = (ItemStack) fakeSurroundings.theirs.get(slot.index);
                        return itemStack1 == null
                                || !ItemStack.isSameItemSameComponents(itemStack1, itemStack);
                    }
                }

                return true;
            } else {
                return true;
            }
        } else {
            return false;
        }
    }

    private Boolean menuPacket(Packet packet) {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (localPlayer == null || !Minecraft.getInstance().isSameThread()) {
            return null;
        } else if (packet instanceof ServerboundChatCommandPacket serverboundChatCommandPacket) {
            return this.command(localPlayer, serverboundChatCommandPacket.command());
        } else if (packet
                instanceof ServerboundChatCommandSignedPacket serverboundChatCommandSignedPacket) {
            return this.command(localPlayer, serverboundChatCommandSignedPacket.command());
        } else if (packet instanceof ServerboundSignUpdatePacket serverboundSignUpdatePacket) {
            return FAKE.containsKey(serverboundSignUpdatePacket.pos().asLong());
        } else {
            AbstractContainerMenu abstractContainerMenu = this.serverMenu(localPlayer);
            if (abstractContainerMenu == null) {
                return null;
            } else if (packet
                    instanceof ServerboundContainerClosePacket serverboundContainerClosePacket) {
                return serverboundContainerClosePacket.getContainerId()
                        != abstractContainerMenu.containerId;
            } else if (packet
                    instanceof
                    ServerboundContainerButtonClickPacket serverboundContainerButtonClickPacket) {
                return serverboundContainerButtonClickPacket.containerId()
                        != abstractContainerMenu.containerId;
            } else if (packet instanceof ServerboundRenameItemPacket
                    || packet instanceof ServerboundSelectTradePacket) {
                return false;
            } else {
                return !(packet
                                instanceof
                                ServerboundContainerClickPacket serverboundContainerClickPacket)
                        ? null
                        : serverboundContainerClickPacket.containerId()
                                        != abstractContainerMenu.containerId
                                || !this.click(
                                        localPlayer,
                                        abstractContainerMenu,
                                        serverboundContainerClickPacket);
            }
        }
    }

    private boolean click(
            LocalPlayer localPlayer,
            AbstractContainerMenu abstractContainerMenu,
            ServerboundContainerClickPacket serverboundContainerClickPacket) {
        short s = serverboundContainerClickPacket.slotNum();
        ContainerInput containerInput = serverboundContainerClickPacket.containerInput();
        Inventory inventory = localPlayer.getInventory();
        if (s >= 0 && s < abstractContainerMenu.slots.size()) {
            Slot slot = abstractContainerMenu.getSlot(s);
            if (slot.container == inventory) {
                int j = slot.getContainerSlot();
                boolean bl =
                        this.theirCursor
                                && containerInput == ContainerInput.PICKUP
                                && this.pack[j].isEmpty();
                if (bl) {
                    this.pack[j] = slot.getItem().copy();
                }

                this.theirCursor =
                        this.theirCursor && !abstractContainerMenu.getCarried().isEmpty();
                return bl;
            } else {
                ItemStack itemStack = (ItemStack) this.theirs.get(Integer.valueOf(s));
                if (itemStack != null
                        || !this.selling && (this.carriedBefore.isEmpty() || this.theirCursor)) {
                    if (containerInput == ContainerInput.SWAP
                            || containerInput == ContainerInput.QUICK_MOVE) {
                        for (int i = 0; i < 43; i++) {
                            if (!ItemStack.matches(inventory.getItem(i), this.before[i])) {
                                inventory.setItem(i, this.before[i].copy());
                            }
                        }
                    }

                    if (containerInput == ContainerInput.SWAP) {
                        slot.set(itemStack == null ? ItemStack.EMPTY : itemStack.copy());
                        return false;
                    }

                    if (itemStack != null
                            && slot.hasItem()
                            && !ItemStack.isSameItemSameComponents(itemStack, slot.getItem())) {
                        this.give(localPlayer, slot.getItem().copy());
                    }

                    this.theirCursor = true;
                    return true;
                } else {
                    this.theirCursor = false;
                    return false;
                }
            }
        } else {
            if (abstractContainerMenu.getCarried().isEmpty()) {
                this.theirCursor = false;
            }

            return false;
        }
    }

    private boolean command(LocalPlayer localPlayer, String string) {
        String string1 = string.trim();
        this.lastCommand = string1;
        this.commandAt = System.currentTimeMillis();
        Matcher matcher = SELL_NOW.matcher(string1);
        if (!matcher.matches()) {
            if (LIST_HELD.matcher(string1).matches()
                    && !ItemStack.matches(
                            Prices.clean(this.pack[this.heldSlot].copy()),
                            Prices.clean(localPlayer.getMainHandItem().copy()))) {
                localPlayer.sendOverlayMessage(Component.literal("Not sent, it would have listed the real item in your hand"));
                return true;
            } else {
                return false;
            }
        } else {
            Inventory inventory = localPlayer.getInventory();
            boolean bl = matcher.group(1).equalsIgnoreCase("all");
            double d = 0.0;

            for (int i = 0; i < 36; i++) {
                if (bl || i == inventory.getSelectedSlot()) {
                    double e = Prices.sale(inventory.getItem(i));
                    if (e > 0.0) {
                        d += e;
                        inventory.setItem(i, ItemStack.EMPTY);
                    }
                }
            }

            this.sold(localPlayer, d);
            return true;
        }
    }

    private void merge() {
        for (int i = 0; i < this.spawned.size(); i++) {
            if (this.spawned.get(i) instanceof ItemEntity itemEntity
                    && !itemEntity.isRemoved()
                    && itemEntity.getItem().getCount() < itemEntity.getItem().getMaxStackSize()) {
                for (int j = i + 1; j < this.spawned.size(); j++) {
                    if (this.spawned.get(j) instanceof ItemEntity itemEntity1
                            && !itemEntity1.isRemoved()
                            && !(itemEntity.distanceToSqr(itemEntity1) > 0.5)
                            && ItemStack.isSameItemSameComponents(
                                    itemEntity.getItem(), itemEntity1.getItem())
                            && itemEntity.getItem().getCount() + itemEntity1.getItem().getCount()
                                    <= itemEntity.getItem().getMaxStackSize()) {
                        itemEntity.setItem(
                                itemEntity
                                        .getItem()
                                        .copyWithCount(
                                                itemEntity.getItem().getCount()
                                                        + itemEntity1.getItem().getCount()));
                        this.level.removeEntity(itemEntity1.getId(), RemovalReason.DISCARDED);
                    }
                }
            }
        }
    }

    private void buildUp(ClientLevel clientLevel) {
        long l = System.nanoTime();
        this.clock = this.clock + Math.min(0.1F, (float) (l - this.last) / 1.0E9F);
        this.last = l;

        while (this.cursor < this.plan.pos.length && this.plan.at[this.cursor] <= this.clock) {
            this.put(
                    clientLevel,
                    this.plan.pos[this.cursor],
                    this.plan.state[this.cursor],
                    this.plan.tile[this.cursor]);
            this.cursor++;
            if ((this.cursor & 63) == 0 && System.nanoTime() - l > 7000000L) {
                this.clock =
                        Math.min(
                                this.clock,
                                this.plan.at[Math.min(this.cursor, this.plan.at.length - 1)]
                                        + 0.05F);
                break;
            }
        }

        if (this.cursor >= this.plan.pos.length) {
            while (this.entCursor < this.plan.ents.size()) {
                this.spawn(clientLevel, (Schematic.Placed) this.plan.ents.get(this.entCursor++));
            }
        }
    }

    private void takeDown(ClientLevel clientLevel) {
        long l = System.nanoTime();
        if (this.clock == 0.0F) {
            this.last = l;
            this.dropEntities(clientLevel, true);
        }

        this.clock += 0.05F;
        if (this.plan != null && this.plan.pos.length != 0) {
            int i =
                    Math.max(
                            0,
                            (int)
                                    (this.plan.pos.length
                                            * Math.max(0.0F, 1.0F - this.clock / 1.3F)));

            while (this.cursor > i) {
                long m = this.plan.pos[--this.cursor];
                if (REAL.containsKey(m)) {
                    giveBack(clientLevel, m);
                }

                if ((this.cursor & 63) == 0 && System.nanoTime() - l > 9000000L) {
                    break;
                }
            }

            if (this.cursor <= 0) {
                this.wipe();
            }
        } else {
            this.wipe();
        }
    }

    private void faces(LocalPlayer localPlayer) {
        for (Entity entity : (Iterable<Entity>) this.spawned) {
            if (entity instanceof LivingEntity livingEntity
                    && !(entity instanceof ArmorStand)
                    && !this.dying.containsKey(livingEntity.getId())) {
                double d = localPlayer.getX() - entity.getX();
                double e = localPlayer.getZ() - entity.getZ();
                double f = d * d + e * e;
                float g = livingEntity.yBodyRot;
                float i = 0.0F;
                float h;
                if (f < 64.0) {
                    h = (float) Math.toDegrees(Math.atan2(e, d)) - 90.0F;
                    i =
                            (float)
                                    (-Math.toDegrees(
                                            Math.atan2(
                                                    localPlayer.getEyeY() - entity.getEyeY(),
                                                    Math.max(0.5, Math.sqrt(f)))));
                } else {
                    h =
                            g
                                    + 28.0F
                                            * (float)
                                                    Math.sin(
                                                            (localPlayer.tickCount
                                                                            + entity.getId() * 37)
                                                                    * 0.013);
                }

                h = g + Nums.clamp(Mth.wrapDegrees(h - g), -70.0F, 70.0F);
                livingEntity.yHeadRotO = livingEntity.yHeadRot;
                livingEntity.yHeadRot =
                        livingEntity.yHeadRot + Mth.wrapDegrees(h - livingEntity.yHeadRot) * 0.18F;
                entity.xRotO = entity.getXRot();
                entity.setXRot(
                        entity.getXRot()
                                + (Nums.clamp(i, -35.0F, 35.0F) - entity.getXRot()) * 0.18F);
            }
        }
    }

    public void add(Entity entity) {
        entity.setId(-1500000 - this.ids++ % 40000);
        entity.setOldPosAndRot();
        this.level.addEntity(entity);
        this.spawned.add(entity);
    }

    private void spawn(ClientLevel clientLevel, Schematic.Placed placed) {
        try {
            Entity entity =
                    (Entity)
                            EntityType.create(
                                            TagValueInput.create(
                                                    ProblemReporter.DISCARDING,
                                                    clientLevel.registryAccess(),
                                                    placed.tag()),
                                            clientLevel,
                                            new EntitySpawnRequest(EntitySpawnReason.LOAD, false))
                                    .orElse(null);
            if (entity == null || entity instanceof Player) {
                return;
            }

            if (entity instanceof HangingEntity hangingEntity) {
                if (entity instanceof ItemFrame itemFrame) {
                    BlockPos blockPos =
                            BlockPos.containing(placed.x(), placed.y(), placed.z())
                                    .offset(-this.plan.sx, -this.plan.sy, -this.plan.sz)
                                    .rotate(this.plan.turn)
                                    .offset(this.plan.origin);
                    Direction direction = this.plan.turn.rotate(hangingEntity.getDirection());
                    ItemFrame object =
                            entity instanceof GlowItemFrame
                                    ? new GlowItemFrame(clientLevel, blockPos, direction)
                                    : new ItemFrame(clientLevel, blockPos, direction);
                    object.setItem(itemFrame.getItem().copy(), false);
                    object.setRotation(itemFrame.getRotation());
                    object.setInvisible(itemFrame.isInvisible());
                    this.add((Entity) object);
                    return;
                }

                return;
            }

            double d = placed.x() - this.plan.sx - 0.5;
            double e = placed.z() - this.plan.sz - 0.5;

            double[] f =
                    switch (this.plan.turn) {
                        case CLOCKWISE_90 -> new double[] {-e, d};
                        case CLOCKWISE_180 -> new double[] {-d, -e};
                        case COUNTERCLOCKWISE_90 -> new double[] {e, -d};
                        default -> new double[] {d, e};
                    };

            float g =
                    entity.getYRot()
                            + switch (this.plan.turn) {
                                case CLOCKWISE_90 -> 90.0F;
                                case CLOCKWISE_180 -> 180.0F;
                                case COUNTERCLOCKWISE_90 -> -90.0F;
                                default -> 0.0F;
                            };
            entity.snapTo(
                    this.plan.origin.getX() + 0.5 + f[0],
                    this.plan.origin.getY() + placed.y() - this.plan.sy,
                    this.plan.origin.getZ() + 0.5 + f[1],
                    g,
                    entity.getXRot());
            entity.setNoGravity(true);
            entity.setDeltaMovement(Vec3.ZERO);
            if (entity instanceof LivingEntity livingEntity) {
                livingEntity.yBodyRot =
                        livingEntity.yBodyRotO = livingEntity.yHeadRot = livingEntity.yHeadRotO = g;
            }

            this.add(entity);
        } catch (Throwable throwable) {
            Clarity.LOGGER.warn("[Clarity] schematic entity", throwable);
        }
    }

    private void onRender(PoseStack poseStack, float f) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.player != null) {
            Vec3 vec3 = ClarityRenderUtils.getCameraPos();
            if (desync && (Boolean) this.getSetting("Show Real Body", false)) {
                LocalPlayer localPlayer = minecraft.player;
                double d = this.body.x - Mth.lerp(f, localPlayer.xo, localPlayer.getX());
                double e = this.body.y - Mth.lerp(f, localPlayer.yo, localPlayer.getY());
                double h = this.body.z - Mth.lerp(f, localPlayer.zo, localPlayer.getZ());
                float i =
                        (float)
                                Nums.clamp(
                                        (Math.sqrt(d * d + e * e + h * h) - 1.0) * 1.2, 0.0, 1.0);
                if (i > 0.02F) {
                    GlowBoxes.begin();
                    GlowBoxes.body(
                            localPlayer,
                            d,
                            e,
                            h,
                            f,
                            ThemeColors.getAccentRgb() & 16777215,
                            i,
                            true);
                    GlowBoxes.draw(new GlowBoxes.Style(8.0F, 0.8F, 0.12F, true));
                }
            }

            if (this.fx != null) {
                if (this.plan != null && !this.removing && !BuildFx.over(this.fx, this.shown)) {
                    long l = System.nanoTime();
                    float g = Math.min(0.1F, (float) (l - this.shownAt) / 1.0E9F);
                    float j = this.clock + Math.min(0.1F, (float) (l - this.last) / 1.0E9F);
                    this.shownAt = l;
                    this.shown =
                            Math.max(
                                    this.shown,
                                    Math.min(
                                            this.shown
                                                    + g
                                                    + (j - this.shown - g)
                                                            * Math.min(1.0F, g * 5.0F),
                                            j + 0.05F));
                    BuildFx.draw(
                            this.fx,
                            this.shown,
                            vec3,
                            ThemeColors.getAccentRgb(),
                            ambient(minecraft),
                            atlas(minecraft));
                } else {
                    BuildFx.free(this.fx);
                    this.fx = null;
                }
            }
        }
    }

    private static float ambient(Minecraft minecraft) {
        BlockPos blockPos = BlockPos.containing(minecraft.player.getEyePosition());
        float f =
                minecraft.level.getBrightness(LightLayer.SKY, blockPos)
                        * (1.0F - minecraft.level.getSkyDarken() / 15.0F)
                        / 15.0F;
        float g = Math.max(f, minecraft.level.getBrightness(LightLayer.BLOCK, blockPos) / 15.0F);
        return 0.12F + 0.88F * g / (4.0F - 3.0F * g);
    }

    private static float[] sprite(BlockState blockState) {
        try {
            Minecraft minecraft = Minecraft.getInstance();
            TextureAtlasSprite textureAtlasSprite =
                    minecraft
                            .getModelManager()
                            .getBlockStateModelSet()
                            .getParticleMaterial(blockState)
                            .sprite();
            return new float[] {
                textureAtlasSprite.getU0(),
                textureAtlasSprite.getV0(),
                textureAtlasSprite.getU1(),
                textureAtlasSprite.getV1()
            };
        } catch (Throwable throwable) {
            return null;
        }
    }

    private static int atlas(Minecraft minecraft) {
        try {
            return RawFramebufferUtil.getGlId(
                    minecraft
                            .getTextureManager()
                            .getTexture(TextureAtlas.LOCATION_BLOCKS)
                            .textureView()
                            .texture());
        } catch (Throwable throwable) {
            return 0;
        }
    }

    private record Held(BlockEntity data, List<ItemStack> inside, boolean spills) {}

    private record Kept(BlockState state, BlockEntity data) {}

    private static final class Plan {
        long[] pos;
        BlockState[] state;
        CompoundTag[] tile;
        float[] at;
        List<Schematic.Placed> ents;
        float[] entAt;
        Rotation turn;
        BlockPos origin;
        int sx;
        int sy;
        int sz;
        String stock;
        BuildFx.Mesh fx;
    }
}
