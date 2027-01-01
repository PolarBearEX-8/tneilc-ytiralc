package dev.clarity.modules.utility;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import java.nio.charset.StandardCharsets;
import dev.clarity.LocalPlayerRotationState;
import dev.clarity.PerFrameEvents;
import dev.clarity.PerPacketEvents;
import dev.clarity.PostPlayerTickEvents;
import dev.clarity.Unload;
import dev.clarity.compat.Nums;
import dev.clarity.compat.Swings;
import dev.clarity.event.EventPacketReceive;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.util.AccessorCompat;
import dev.clarity.util.InventoryHelper;
import dev.clarity.util.PlaceArbiter;
import dev.clarity.util.RotationGcd;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResult.Success;
import net.minecraft.world.InteractionResult.SwingSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownExperienceBottle;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

public class AutoMend extends ModuleBase {
    private static final EquipmentSlot[] MENDED =
            new EquipmentSlot[] {
                EquipmentSlot.HEAD,
                EquipmentSlot.CHEST,
                EquipmentSlot.LEGS,
                EquipmentSlot.FEET,
                EquipmentSlot.OFFHAND
            };
    private static final float DOWN = 90.0F;
    private static final float AIMED = 85.0F;
    private static final int BOTTLE_XP = 7;
    private static final int BOTTLE_MAX = 11;
    private static final int THROW_INTERVAL = 4;
    private static final int SETTLE_TICKS = 2;
    private static final int STALL_TICKS = 40;
    private static final double ORB_RANGE = 8.0;
    private final Minecraft mc = Minecraft.getInstance();
    private AutoMend.Phase phase = AutoMend.Phase.IDLE;
    private InteractionHand hand = InteractionHand.MAIN_HAND;
    private int originalSlot = -1;
    private int bottleSlot = -1;
    private boolean wantThrow;
    private boolean rotating;
    private boolean turningDown;
    private float aimYaw;
    private float aimPitch;
    private float idealPitch;
    private float pitchVel;
    private float turnFrom;
    private float turnVel;
    private int turnTick;
    private int turnLen;
    private boolean sentValid;
    private float sentYaw;
    private float sentPitch;
    private int thrown;
    private int sinceThrow;
    private int quietTicks;
    private int stallTicks;
    private int baseNeed;
    private int baseXp;
    private int lastNeed;
    private int lastXp;
    private int orbXp;
    private int orbCount;
    private int inFlight;
    private final IntArrayList seenOrbs = new IntArrayList();
    private final IntOpenHashSet ignoredOrbs = new IntOpenHashSet();
    private volatile int hitBy = -1;

    public AutoMend() {
        super("Auto Mend", "Utility");
        Identifier identifier = Identifier.fromNamespaceAndPath("clarity", "auto_mend_early");
        Identifier identifier1 = Identifier.fromNamespaceAndPath("clarity", "auto_mend_late");
        ClientTickEvents.START_CLIENT_TICK.addPhaseOrdering(identifier, Event.DEFAULT_PHASE);
        ClientTickEvents.START_CLIENT_TICK.addPhaseOrdering(Event.DEFAULT_PHASE, identifier1);
        ClientTickEvents.START_CLIENT_TICK.register(
                identifier, (ClientTickEvents.StartTick) minecraft -> this.early());
        ClientTickEvents.START_CLIENT_TICK.register(
                identifier1, (ClientTickEvents.StartTick) minecraft -> this.late());
        PostPlayerTickEvents.register(this::postTick);
        PerFrameEvents.register(this::onFrame);
        PerPacketEvents.register(this::onPacket);
    }

    @Override
    public void onEnable() {
        this.phase = AutoMend.Phase.START;
    }

    @Override
    public void onDisable() {
        if (this.phase == AutoMend.Phase.START || this.phase == AutoMend.Phase.MEND) {
            this.phase = AutoMend.Phase.RESTORE;
        }
    }

    private void early() {
        if (!Unload.isUnloaded()) {
            this.wantThrow = false;
            LocalPlayer localPlayer = this.mc.player;
            if (this.phase == AutoMend.Phase.IDLE) {
                if (localPlayer != null && this.isEnabled()) {
                    this.setEnabled(false);
                }
            } else if (localPlayer != null && this.mc.level != null && this.mc.gameMode != null) {
                switch (this.phase) {
                    case START:
                        this.start(localPlayer);
                        break;
                    case MEND:
                        this.mend(localPlayer);
                        break;
                    case RESTORE:
                        this.restoreSlot(localPlayer);
                }
            } else {
                this.phase = AutoMend.Phase.IDLE;
                this.rotating = false;
                this.originalSlot = -1;
                this.setEnabled(false);
            }
        }
    }

    private void late() {
        if (!Unload.isUnloaded() && this.phase != AutoMend.Phase.IDLE) {
            LocalPlayer localPlayer = this.mc.player;
            if (localPlayer != null && this.mc.level != null && this.mc.gameMode != null) {
                if (this.phase == AutoMend.Phase.RESTORE) {
                    if (!this.rotating) {
                        this.phase = AutoMend.Phase.IDLE;
                    } else {
                        this.turn(localPlayer, false);
                        if (!this.turningDown
                                && this.turnTick >= this.turnLen
                                && Math.abs(localPlayer.getXRot() - this.aimPitch) <= 1.0F) {
                            this.rotating = false;
                            AimAssist.clearSilentRotation();
                            this.phase = AutoMend.Phase.IDLE;
                        }
                    }
                } else if (this.phase == AutoMend.Phase.MEND && !PlaceArbiter.used()) {
                    if (this.rotating) {
                        this.turn(localPlayer, true);
                    }

                    boolean bl =
                            !this.rotating
                                    || this.turningDown
                                            && this.turnTick >= this.turnLen
                                            && this.sentValid
                                            && this.sentPitch >= 85.0F;
                    if (this.wantThrow
                            && bl
                            && this.holdingBottles(localPlayer)
                            && PlaceArbiter.tryPlace()) {
                        this.throwBottle(localPlayer);
                    }
                }
            }
        }
    }

    private void start(LocalPlayer localPlayer) {
        this.hand =
                localPlayer.getOffhandItem().is(Items.EXPERIENCE_BOTTLE)
                        ? InteractionHand.OFF_HAND
                        : InteractionHand.MAIN_HAND;
        int i = this.need(localPlayer);
        if (i == 0) {
            this.stop();
        } else {
            if (this.hand == InteractionHand.MAIN_HAND) {
                Inventory inventory = localPlayer.getInventory();
                this.bottleSlot = findBottles(inventory);
                if (this.bottleSlot < 0) {
                    this.stop();
                    return;
                }

                if (this.originalSlot < 0) {
                    this.originalSlot = InventoryHelper.getSelected(inventory);
                }

                if (InventoryHelper.getSelected(inventory) != this.bottleSlot) {
                    InventoryHelper.setSelected(inventory, this.bottleSlot);
                }
            }

            this.thrown = 0;
            this.sinceThrow = 1000;
            this.quietTicks = 1;
            this.stallTicks = 0;
            this.baseNeed = this.lastNeed = i;
            this.baseXp = this.lastXp = localPlayer.totalExperience;
            this.hitBy = -1;
            this.ignoredOrbs.clear();
            if (!this.rotating && (Boolean) this.getSetting("Look Down", true)) {
                this.aimYaw = localPlayer.getYRot();
                this.aimPitch = this.idealPitch = localPlayer.getXRot();
                this.pitchVel = 0.0F;
                this.sentValid = false;
                this.turnLen = 0;
                this.rotating = true;
            }

            this.phase = AutoMend.Phase.MEND;
            this.mend(localPlayer);
        }
    }

    private void mend(LocalPlayer localPlayer) {
        if ((Boolean) this.getSetting("Stop When Hit", true) && this.hitByPlayer(localPlayer)) {
            this.stop();
        } else if (this.interrupted(localPlayer)) {
            if (this.rotating) {
                this.rotating = false;
                AimAssist.releaseSilentNow();
            }

            this.stop();
        } else {
            if (this.hand == InteractionHand.MAIN_HAND) {
                Inventory inventory = localPlayer.getInventory();
                if (InventoryHelper.getSelected(inventory) != this.bottleSlot) {
                    this.originalSlot = -1;
                    this.stop();
                    return;
                }

                if (!inventory.getItem(this.bottleSlot).is(Items.EXPERIENCE_BOTTLE)) {
                    this.bottleSlot = findBottles(inventory);
                    if (this.bottleSlot < 0) {
                        this.stop();
                        return;
                    }

                    InventoryHelper.setSelected(inventory, this.bottleSlot);
                }
            } else if (!localPlayer.getOffhandItem().is(Items.EXPERIENCE_BOTTLE)) {
                this.stop();
                return;
            }

            int m = this.need(localPlayer);
            if (m == 0) {
                this.stop();
            } else {
                int i = localPlayer.totalExperience;
                this.scan(localPlayer);
                this.sinceThrow++;
                boolean bl = this.sinceThrow > lagTicks(localPlayer) + 2;
                this.stallTicks =
                        bl && this.inFlight == 0 && m == this.lastNeed && i == this.lastXp
                                ? this.stallTicks + 1
                                : 0;
                this.lastNeed = m;
                this.lastXp = i;
                if (this.stallTicks >= 40) {
                    this.ignoredOrbs.addAll(this.seenOrbs);
                    this.orbXp = this.orbCount = this.stallTicks = 0;
                }

                this.quietTicks =
                        bl && this.inFlight == 0 && this.orbCount == 0 ? this.quietTicks + 1 : 0;
                if (this.quietTicks >= 2 && this.thrown > 0) {
                    this.thrown = 0;
                    this.baseNeed = m;
                    this.baseXp = i;
                }

                int j = Math.max(0, this.baseNeed - m) + Math.max(0, i - this.baseXp);
                int k = Math.max(this.orbXp + this.inFlight * 7, this.thrown * 7 - j);
                int l = m - k;
                this.wantThrow =
                        l > 0
                                && this.mc.gui.screen() == null
                                && !localPlayer.isPassenger()
                                && (l <= 11 ? this.quietTicks >= 2 : this.sinceThrow >= 4);
            }
        }
    }

    private void restoreSlot(LocalPlayer localPlayer) {
        if (this.originalSlot >= 0) {
            Inventory inventory = localPlayer.getInventory();
            if (InventoryHelper.getSelected(inventory) != this.originalSlot) {
                InventoryHelper.setSelected(inventory, this.originalSlot);
            }

            this.originalSlot = -1;
        }
    }

    private void stop() {
        this.phase = AutoMend.Phase.RESTORE;
        this.setEnabled(false);
    }

    private boolean interrupted(LocalPlayer localPlayer) {
        return localPlayer.isUsingItem()
                || this.mc.gameMode.isDestroying()
                || pressed(this.mc.options.keyAttack)
                || pressed(this.mc.options.keyUse);
    }

    private static boolean pressed(KeyMapping keyMapping) {
        return keyMapping.isDown() || AccessorCompat.getClickCount(keyMapping) > 0;
    }

    private boolean holdingBottles(LocalPlayer localPlayer) {
        if (this.hand == InteractionHand.OFF_HAND) {
            return localPlayer.getOffhandItem().is(Items.EXPERIENCE_BOTTLE);
        }

        Inventory inventory = localPlayer.getInventory();
        return InventoryHelper.getSelected(inventory) == this.bottleSlot
                && inventory.getItem(this.bottleSlot).is(Items.EXPERIENCE_BOTTLE);
    }

    private void throwBottle(LocalPlayer localPlayer) {
        float f = localPlayer.getYRot();
        float g = localPlayer.getXRot();
        if (this.rotating) {
            localPlayer.setYRot(this.aimYaw);
            localPlayer.setXRot(this.aimPitch);
        }

        InteractionResult interactionResult = this.mc.gameMode.useItem(localPlayer, this.hand);
        if (this.rotating) {
            localPlayer.setYRot(f);
            localPlayer.setXRot(g);
        }

        if (interactionResult instanceof Success success) {
            if (success.swingSource() == SwingSource.PREDICTED) {
                Swings.use(localPlayer, this.hand);
            }

            localPlayer.itemUsed(this.hand);
            this.thrown++;
            this.sinceThrow = 0;
            this.quietTicks = 0;
        }
    }

    private void turn(LocalPlayer localPlayer, boolean bl) {
        if (bl != this.turningDown || this.turnLen == 0) {
            int i =
                    Nums.clamp(
                            Math.round(
                                    Math.abs(target(localPlayer, bl) - this.idealPitch) / 12.0F
                                            + Math.abs(this.pitchVel) / 2.0F),
                            3,
                            12);
            float f = this.idealPitch + this.pitchVel * i * 0.2F;
            if (this.turnLen == 0 || this.turnTick >= this.turnLen || Math.abs(f) <= 90.0F) {
                this.turningDown = bl;
                this.turnFrom = this.idealPitch;
                this.turnVel = this.pitchVel;
                this.turnTick = 0;
                this.turnLen = i;
            }
        }

        float l = target(localPlayer, this.turningDown);
        if (this.turnTick < this.turnLen) {
            this.turnTick++;
        }

        float m = (float) this.turnTick / this.turnLen;
        float g = m * m * m;
        float h = g * (m * (m * 6.0F - 15.0F) + 10.0F);
        float j = m - 6.0F * g + 8.0F * g * m - 3.0F * g * m * m;
        float k =
                Nums.clamp(
                        this.turnFrom + (l - this.turnFrom) * h + this.turnVel * this.turnLen * j,
                        -90.0F,
                        90.0F);
        this.pitchVel = k - this.idealPitch;
        this.idealPitch = k;
        this.aimYaw =
                snapYaw(
                        this.sentValid ? this.sentYaw : localPlayer.getYRot(),
                        localPlayer.getYRot());
        this.aimPitch =
                snapPitch(this.sentValid ? this.sentPitch : localPlayer.getXRot(), this.idealPitch);
        this.push();
    }

    private static float target(LocalPlayer localPlayer, boolean bl) {
        return bl ? 90.0F : localPlayer.getXRot();
    }

    private static float snapYaw(float f, float g) {
        float h = RotationGcd.step();
        if (h < 1.0E-4F) {
            return g;
        }

        int i = Math.round(Mth.wrapDegrees(g - f) / h);
        float j = f + i * h;
        if (Math.abs(j - f) >= 180.0F) {
            j = f + (i - Integer.signum(i)) * h;
        }

        return j;
    }

    private static float snapPitch(float f, float g) {
        float h = RotationGcd.step();
        if (h < 1.0E-4F) {
            return Nums.clamp(g, -90.0F, 90.0F);
        }

        int i = Math.round((g - f) / h);
        float j = f + i * h;
        if (j > 90.0F) {
            j = f + (i - 1) * h;
        } else if (j < -90.0F) {
            j = f + (i + 1) * h;
        }

        return j;
    }

    private void push() {
        AimAssist.setSilentRotation(this.aimYaw, this.aimPitch);
        AimAssist.commitSnappedRotation(this.aimYaw, this.aimPitch);
    }

    private void onFrame() {
        if (this.rotating && this.mc.player != null && !Unload.isUnloaded()) {
            this.push();
        }
    }

    private void postTick() {
        if (this.rotating) {
            this.sentValid = LocalPlayerRotationState.silentActive;
            if (this.sentValid) {
                this.sentYaw = LocalPlayerRotationState.tickServerYaw;
                this.sentPitch = LocalPlayerRotationState.tickServerPitch;
            }
        }
    }

    private void onPacket(EventPacketReceive eventPacketReceive) {
        if (this.phase == AutoMend.Phase.MEND
                && eventPacketReceive.getPacket()
                        instanceof ClientboundDamageEventPacket clientboundDamageEventPacket) {
            LocalPlayer localPlayer = this.mc.player;
            if (localPlayer != null
                    && clientboundDamageEventPacket.entityId() == localPlayer.getId()
                    && clientboundDamageEventPacket.sourceCauseId() >= 0) {
                this.hitBy = clientboundDamageEventPacket.sourceCauseId();
            }
        }
    }

    private boolean hitByPlayer(LocalPlayer localPlayer) {
        int i = this.hitBy;
        if (i < 0) {
            return false;
        }

        this.hitBy = -1;
        Entity entity = this.mc.level.getEntity(i);
        return entity instanceof Player && entity != localPlayer;
    }

    private void scan(LocalPlayer localPlayer) {
        this.orbXp = 0;
        this.orbCount = 0;
        this.inFlight = 0;
        this.seenOrbs.clear();
        double d = 64.0;

        for (Entity entity :
                this.mc.level.getEntities(
                        localPlayer,
                        localPlayer.getBoundingBox().inflate(8.0),
                        entity1 ->
                                entity1 instanceof ExperienceOrb
                                        || entity1 instanceof ThrownExperienceBottle)) {
            if (entity instanceof ExperienceOrb experienceOrb) {
                if (!(experienceOrb.distanceToSqr(localPlayer) > d)
                        && !this.ignoredOrbs.contains(experienceOrb.getId())) {
                    this.seenOrbs.add(experienceOrb.getId());
                    this.orbXp = this.orbXp + experienceOrb.getValue();
                    this.orbCount++;
                }
            } else if (((ThrownExperienceBottle) entity).getOwner() == localPlayer) {
                this.inFlight++;
            }
        }
    }

    private int need(LocalPlayer localPlayer) {
        int i = 0;

        for (EquipmentSlot equipmentSlot : MENDED) {
            i += repairXp(localPlayer.getItemBySlot(equipmentSlot));
        }

        if (this.hand == InteractionHand.OFF_HAND) {
            i += repairXp(localPlayer.getMainHandItem());
        }

        return i;
    }

    private static int repairXp(ItemStack itemStack) {
        return itemStack.isDamaged()
                        && EnchantmentHelper.has(
                                itemStack, EnchantmentEffectComponents.REPAIR_WITH_XP)
                ? (itemStack.getDamageValue() + 1) / 2
                : 0;
    }

    private static int findBottles(Inventory inventory) {
        int i = InventoryHelper.getSelected(inventory);
        if (inventory.getItem(i).is(Items.EXPERIENCE_BOTTLE)) {
            return i;
        }

        for (int j = 0; j < 9; j++) {
            if (inventory.getItem(j).is(Items.EXPERIENCE_BOTTLE)) {
                return j;
            }
        }

        return -1;
    }

    private static int lagTicks(LocalPlayer localPlayer) {
        PlayerInfo playerInfo = localPlayer.connection.getPlayerInfo(localPlayer.getUUID());
        int i = playerInfo == null ? 100 : playerInfo.getLatency();
        return Math.min(20, i / 50 + 1);
    }

    private enum Phase {
        IDLE,
        START,
        MEND,
        RESTORE;

        private static AutoMend.Phase[] $values() {
            return new AutoMend.Phase[] {IDLE, START, MEND, RESTORE};
        }

    }
}
