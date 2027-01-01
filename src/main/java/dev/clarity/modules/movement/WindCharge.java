package dev.clarity.modules.movement;

import java.nio.charset.StandardCharsets;
import dev.clarity.PerFrameEvents;
import dev.clarity.PerMovementEvents;
import dev.clarity.PerPacketEvents;
import dev.clarity.PostPlayerTickEvents;
import dev.clarity.event.EventPacketReceive;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.ModuleRegistry;
import dev.clarity.modules.client.CustomRotations;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.modules.utility.Overtick;
import dev.clarity.util.InventoryHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public class WindCharge extends ModuleBase {
    public static WindCharge INSTANCE;
    private String state = "IDLE";
    private int ticks = 0;
    private int shotsDone = 0;
    private boolean upPhase = false;
    private float savedYaw;
    private float savedPitch;
    private float targetPitch;
    private float appliedYaw;
    private float appliedPitch;
    private boolean aimActive = false;
    private int windSlot = -1;
    private int prevSlot = -1;
    private int lastSentSlot = -1;
    private boolean shouldJump = false;
    private boolean startedOvertick = false;
    private int pendingFires = 0;
    private volatile boolean knockbackSeen = false;
    private boolean jumpQueued = false;
    private static final int EXPLODE_TIMEOUT = 20;

    public WindCharge() {
        super("WindCharge", "Utility");
        INSTANCE = this;
        PerFrameEvents.register(this::onFrame);
        PerMovementEvents.register(this::onMovementInput);
        PerPacketEvents.register(this::onPacketReceive);
        PostPlayerTickEvents.register(this::onPostTick);
    }

    private void onPacketReceive(EventPacketReceive eventPacketReceive) {
        if (this.isEnabled()) {
            try {
                Packet packet = eventPacketReceive.getPacket();
                boolean bl = packet instanceof ClientboundExplodePacket;
                if (!bl
                        && packet
                                instanceof
                                ClientboundSetEntityMotionPacket clientboundSetEntityMotionPacket) {
                    Minecraft minecraft = Minecraft.getInstance();
                    bl =
                            minecraft.player != null
                                    && clientboundSetEntityMotionPacket.id()
                                            == minecraft.player.getId();
                }

                if (!bl
                        && packet
                                instanceof
                                ClientboundAddEntityMotionPacket clientboundAddEntityMotionPacket) {
                    Minecraft minecraft1 = Minecraft.getInstance();
                    bl =
                            minecraft1.player != null
                                    && clientboundAddEntityMotionPacket.id()
                                            == minecraft1.player.getId();
                }

                if (bl) {
                    this.knockbackSeen = true;
                }
            } catch (Throwable throwable) {
            }
        }
    }

    private void onMovementInput(MoveFix.EventMovementInput eventMovementInput) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            if (this.shouldJump && this.jump()) {
                if (minecraft.player.onGround()) {
                    eventMovementInput.jump = true;
                    this.shouldJump = false;
                }
            }
        }
    }

    private void onPostTick() {
        if (this.isEnabled() && this.pendingFires > 0) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null) {
                this.pendingFires--;
                this.fire(minecraft);
            }
        }
    }

    private void onFrame() {
        if (this.isEnabled() && this.silent() && this.aimActive) {
            if (!"IDLE".equals(this.state) && !"DONE".equals(this.state)) {
                Minecraft minecraft = Minecraft.getInstance();
                if (minecraft.player != null) {
                    AimAssist.setSilentRotation(this.appliedYaw, this.appliedPitch);
                }
            } else {
                this.aimActive = false;
            }
        }
    }

    private boolean silent() {
        return (Boolean) this.getSetting("Silent Aim", true);
    }

    private float target() {
        return (Float) this.getSetting("Target Pitch", 90.0F);
    }

    private int aimTicks() {
        return Math.max(1, (Integer) this.getSetting("Aim Ticks", 1));
    }

    private int restoreTicks() {
        return Math.max(1, (Integer) this.getSetting("Restore Ticks", 1));
    }

    private int shotDelay() {
        return Math.max(0, (Integer) this.getSetting("Shot Delay", 10));
    }

    private boolean combo() {
        return (Boolean) this.getSetting("Combo", true);
    }

    private int comboCount() {
        return Math.min(10, Math.max(2, (Integer) this.getSetting("Combo Count", 3)));
    }

    private boolean jump() {
        return (Boolean) this.getSetting("Jump", true);
    }

    private int upRange() {
        return Math.max(1, (Integer) this.getSetting("Up Range", 3));
    }

    private String mode() {
        return (String) this.getSetting("Mode", "Immediate");
    }

    private int delay() {
        return Math.max(1, (Integer) this.getSetting("Delay", 10));
    }

    @Override
    public void onEnable() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            this.setEnabled(false);
        } else {
            this.windSlot = this.findWindSlot();
            if (this.windSlot < 0) {
                this.setEnabled(false);
            } else {
                this.prevSlot = -1;
                this.savedYaw = minecraft.player.getYRot();
                this.savedPitch = minecraft.player.getXRot();
                this.upPhase = this.hasBlockOverhead();
                this.targetPitch =
                        this.upPhase ? -90.0F : Math.max(-90.0F, Math.min(90.0F, this.target()));
                this.state = "AIM";
                this.ticks = 0;
                this.shotsDone = 0;
                this.knockbackSeen = false;
                this.jumpQueued = false;
                this.pendingFires = 0;
                this.enableOvertick();
            }
        }
    }

    @Override
    public void onDisable() {
        Minecraft minecraft = Minecraft.getInstance();
        this.aimActive = false;
        this.shouldJump = false;
        this.pendingFires = 0;
        this.disableOvertick();
        if (minecraft.player != null) {
            this.selectSlot(this.prevSlot);
            if (this.silent()) {
                AimAssist.clearSilentRotation();
            }
        }

        this.state = "IDLE";
    }

    private static Overtick overtick() {
        return ModuleRegistry.get("Overtick") instanceof Overtick overtick ? overtick : null;
    }

    private void enableOvertick() {
        Overtick overtick = overtick();
        if (overtick != null) {
            overtick.setOverrideMask(17);
            this.startedOvertick = !overtick.isEnabled();
            if (this.startedOvertick) {
                try {
                    overtick.setEnabled(true);
                } catch (Throwable throwable) {
                }
            }
        }
    }

    private void disableOvertick() {
        if (this.startedOvertick) {
            Overtick overtick = overtick();
            if (overtick != null) {
                try {
                    overtick.releaseAll();
                } catch (Throwable throwable2) {
                }

                try {
                    overtick.clearOverrideMask();
                } catch (Throwable throwable1) {
                }

                if (overtick.isEnabled()) {
                    try {
                        overtick.setEnabled(false);
                    } catch (Throwable throwable) {
                    }
                }
            }

            this.startedOvertick = false;
        }
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null) {
            switch (this.state) {
                case "AIM":
                    this.ticks++;
                    float h = this.ease(Math.min(1.0F, (float) this.ticks / this.aimTicks()));
                    float i = this.savedPitch + (this.targetPitch - this.savedPitch) * h;
                    this.applyShaped(this.savedYaw, this.targetPitch, this.snapGcd(i));
                    if (this.ticks >= this.aimTicks()) {
                        this.ticks = 0;
                        this.state = "FIRE";
                    }
                    break;
                case "FIRE":
                    if (this.ticks == 0) {
                        if (this.shotsDone == 0) {
                            this.selectSlot(this.windSlot);
                        }

                        this.applyRotation(this.savedYaw, this.snapGcd(this.targetPitch));
                        this.pendingFires++;
                        this.shotsDone++;
                    }

                    if (this.combo() && this.shotsDone < this.comboCount()) {
                        this.ticks++;
                        if (this.ticks > this.shotDelay()) {
                            this.ticks = 0;
                        }
                    } else {
                        this.ticks = 0;
                        if (!"Hold".equalsIgnoreCase(this.mode())) {
                            this.disableOvertick();
                        }

                        this.state = "WAIT";
                    }
                    break;
                case "WAIT":
                    this.ticks++;
                    boolean bl = "Hold".equalsIgnoreCase(this.mode());
                    Overtick overtick = overtick();
                    if (this.knockbackSeen && !this.jumpQueued) {
                        this.shouldJump = true;
                        this.jumpQueued = true;
                        this.ticks = 0;
                    } else if (bl) {
                        if (overtick == null || !overtick.hasQueued()) {
                            this.knockbackSeen = false;
                            this.jumpQueued = false;
                            this.disableOvertick();
                            this.ticks = 0;
                            this.state = "RESTORE";
                        }
                    } else if (this.jumpQueued) {
                        this.knockbackSeen = false;
                        this.jumpQueued = false;
                        this.ticks = 0;
                        this.state = "RESTORE";
                    }

                    if (this.ticks > Math.max(20, this.delay())
                            && !this.knockbackSeen
                            && !this.jumpQueued) {
                        this.disableOvertick();
                        this.ticks = 0;
                        this.state = this.jump() ? "JUMP" : "RESTORE";
                    }
                    break;
                case "JUMP":
                    this.shouldJump = true;
                    this.state = "RESTORE";
                    break;
                case "RESTORE":
                    if (this.ticks == 0) {
                        this.selectSlot(this.prevSlot);
                    }

                    this.ticks++;
                    float f = this.ease(Math.min(1.0F, (float) this.ticks / this.restoreTicks()));
                    float g = this.targetPitch + (this.savedPitch - this.targetPitch) * f;
                    this.applyShaped(this.savedYaw, this.savedPitch, this.snapGcd(g));
                    if (this.ticks >= this.restoreTicks()) {
                        this.applyRotation(this.savedYaw, this.savedPitch);
                        if (this.silent()) {
                            AimAssist.clearSilentRotation();
                        }

                        this.state = "DONE";
                    }
                    break;
                case "DONE":
                    this.setEnabled(false);

                default:
                    break;
            }
        } else {
            this.aimActive = false;
            if (this.isEnabled()) {
                this.setEnabled(false);
            }
        }
    }

    private void applyRotation(float f, float g) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            this.appliedYaw = f;
            this.appliedPitch = g;
            this.aimActive = true;
            if (this.silent()) {
                AimAssist.setSilentRotation(f, g);
            } else {
                minecraft.player.setYRot(f);
                minecraft.player.setXRot(g);
            }
        }
    }

    private void applyShaped(float f, float g, float h) {
        if (!CustomRotations.active()) {
            this.applyRotation(f, h);
        } else {
            float i = this.aimActive ? this.appliedYaw : this.savedYaw;
            float j = this.aimActive ? this.appliedPitch : this.savedPitch;
            float[] k = CustomRotations.shape(this, i, j, f, g, f, h);
            this.applyRotation(k[0], this.snapGcd(k[1]));
        }
    }

    private float ease(float f) {
        float g = Math.max(0.0F, Math.min(1.0F, (Float) this.getSetting("Smoothing", 0.7F)));
        return f * (1.0F - g) + f * f * (3.0F - 2.0F * f) * g;
    }

    private float snapGcd(float f) {
        Minecraft minecraft = Minecraft.getInstance();

        float g;
        try {
            double d = (Double) minecraft.options.sensitivity().get();
            float h = (float) d * 0.6F + 0.2F;
            g = h * h * h * 8.0F * 0.15F;
        } catch (Throwable throwable) {
            g = 0.15F;
        }

        return g < 1.0E-4F ? f : Math.round(f / g) * g;
    }

    private void fire(Minecraft minecraft) {
        try {
            LocalPlayer localPlayer = minecraft.player;
            if (localPlayer == null || minecraft.gameMode == null) {
                return;
            }

            float f = this.silent() ? AimAssist.getSilentServerYaw() : localPlayer.getYRot();
            float g = this.silent() ? AimAssist.getSilentServerPitch() : localPlayer.getXRot();
            float h = localPlayer.getYRot();
            float i = localPlayer.getXRot();
            localPlayer.setYRot(f);
            localPlayer.setXRot(g);
            if (localPlayer.isUsingItem()) {
                localPlayer.stopUsingItem();
            }

            minecraft.gameMode.useItem(localPlayer, InteractionHand.MAIN_HAND);
            localPlayer.setYRot(h);
            localPlayer.setXRot(i);
        } catch (Throwable throwable) {
        }
    }

    private boolean hasBlockOverhead() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null) {
            BlockPos blockPos = minecraft.player.blockPosition();

            for (int i = 1; i <= this.upRange(); i++) {
                BlockState blockState = minecraft.level.getBlockState(blockPos.above(i));
                if (blockState != null && !blockState.isAir()) {
                    return true;
                }
            }

            return false;
        } else {
            return false;
        }
    }

    private int findWindSlot() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return -1;
        }

        Inventory inventory = minecraft.player.getInventory();

        for (int i = 0; i < 9; i++) {
            ItemStack itemStack = inventory.getItem(i);
            if (!itemStack.isEmpty()
                    && String.valueOf(itemStack.getItem().getDescriptionId()).contains("wind_charge")) {
                return i;
            }
        }

        return -1;
    }

    private void selectSlot(int i) {
        if (i >= 0 && i <= 8) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null) {
                if (this.prevSlot == -1) {
                    this.prevSlot = minecraft.player.getInventory().getSelectedSlot();
                }

                if (i != this.lastSentSlot) {
                    this.lastSentSlot = i;

                    try {
                        InventoryHelper.setSelected(minecraft.player.getInventory(), i);
                        minecraft.player.connection.send(new ServerboundSetCarriedItemPacket(i));
                    } catch (Throwable throwable) {
                    }
                }
            }
        }
    }
}
