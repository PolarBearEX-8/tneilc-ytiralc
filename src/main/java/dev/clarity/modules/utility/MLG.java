package dev.clarity.modules.utility;

import java.nio.charset.StandardCharsets;
import dev.clarity.PerFrameEvents;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.client.CustomRotations;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.util.AccessorCompat;
import dev.clarity.util.InventoryHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class MLG extends ModuleBase {
    private MLG.State state = MLG.State.IDLE;
    private int savedSlot = -1;
    private int swapBackTimer = 0;
    private boolean swapBackPending = false;
    private long swapBackStartedAt = 0L;
    private boolean placedWater = false;
    private int waterBucketSlot = -1;
    private int pickupWaitTicks = 0;
    private boolean frameShouldAim = false;
    private float holdYaw = 0.0F;
    private float silentYaw = 0.0F;
    private float silentPitch = 0.0F;
    private boolean silentInitialised = false;
    private float cachedDistToGround = 512.0F;

    public MLG() {
        super("MLG", "utility");
        PerFrameEvents.register(this::onFrame);
    }

    @Override
    public void onEnable() {
        this.resetState();
    }

    @Override
    public void onDisable() {
        Minecraft minecraft = Minecraft.getInstance();
        if (this.savedSlot >= 0 && minecraft.player != null) {
            InventoryHelper.setSelected(minecraft.player.getInventory(), this.savedSlot);
        }

        this.clearAim();
        this.fullReset();
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null) {
            if (this.swapBackTimer > 0) {
                this.swapBackTimer--;
                if (this.swapBackTimer == 0 && this.savedSlot >= 0) {
                    boolean bl = (Boolean) this.getSetting("Swap Back", false);
                    if (bl) {
                        this.swapBackPending = true;
                        this.swapBackStartedAt = System.currentTimeMillis();
                    } else {
                        InventoryHelper.setSelected(
                                minecraft.player.getInventory(), this.savedSlot);
                        this.savedSlot = -1;
                    }
                }
            }

            if (this.swapBackPending && this.savedSlot >= 0) {
                int n = (Integer) this.getSetting("Swap Back Delay", 0);
                if (System.currentTimeMillis() - this.swapBackStartedAt >= n) {
                    InventoryHelper.setSelected(minecraft.player.getInventory(), this.savedSlot);
                    this.savedSlot = -1;
                    this.swapBackPending = false;
                }
            }

            if (this.state == MLG.State.PICKUP) {
                this.tickPickup(minecraft);
            } else if (!minecraft.player.onGround()
                    && !minecraft.player.isInWater()
                    && !minecraft.player.isInLava()) {
                double d = minecraft.player.getDeltaMovement().y;
                if (d >= 0.0) {
                    if (this.state == MLG.State.DONE) {
                        this.frameShouldAim = false;
                    }

                    if (this.state == MLG.State.IDLE) {
                        return;
                    }
                }

                this.cachedDistToGround = this.raycastDistToGround(minecraft);
                float o = (Float) this.getSetting("Fall Threshold", 5.0F);
                float f = (float) minecraft.player.fallDistance;
                float g = f + this.cachedDistToGround;
                if (g < o) {
                    if (this.state == MLG.State.DONE) {
                        this.frameShouldAim = false;
                    }

                    if (this.state == MLG.State.IDLE) {
                        return;
                    }
                }

                boolean bl2 = (Boolean) this.getSetting("Only Lethal Fall", false);
                if (bl2 && !this.wouldBeLethal(minecraft, f)) {
                    if (this.state == MLG.State.IDLE) {
                        return;
                    }

                    if (this.state == MLG.State.AIMING) {
                        this.resetState();
                        return;
                    }
                }

                int j = this.findItemSlot(minecraft);
                if (j < 0) {
                    this.frameShouldAim = false;
                } else {
                    float h = this.estimateTicksToImpact(d, this.cachedDistToGround);
                    float k = 5.0F;
                    switch (this.state) {
                        case IDLE:
                            this.state = MLG.State.AIMING;
                            this.silentInitialised = false;
                            this.frameShouldAim = true;
                            this.placedWater = false;
                            this.waterBucketSlot = -1;
                            break;
                        case AIMING:
                            this.frameShouldAim = true;
                            float l = Math.abs(90.0F - this.silentPitch);
                            float m = h <= 1.0F ? 90.0F : (h <= 3.0F ? 30.0F : 5.0F);
                            boolean bl3 = l <= m;
                            boolean bl4 = h <= k;
                            if (bl3 && bl4 || h <= 2.0F) {
                                this.state = MLG.State.PLACING;
                            }
                            break;
                        case PLACING:
                            this.frameShouldAim = true;
                            this.doPlace(minecraft, j);
                            this.state = MLG.State.WAITING;
                            break;
                        case WAITING:
                            this.frameShouldAim = true;
                            if (this.swapBackTimer <= 0) {
                                this.state = MLG.State.DONE;
                            }
                            break;
                        case DONE:
                            this.frameShouldAim = true;
                    }
                }
            } else {
                if (this.state == MLG.State.DONE
                        || this.state == MLG.State.WAITING
                        || this.state == MLG.State.AIMING) {
                    boolean bl5 = (Boolean) this.getSetting("Pick Up Water", false);
                    boolean bl1 = (Boolean) this.getSetting("Water Bucket", true);
                    if (bl5 && bl1 && this.placedWater && minecraft.player.isInWater()) {
                        this.clearAim();
                        this.frameShouldAim = false;
                        this.state = MLG.State.PICKUP;
                        int i = (Integer) this.getSetting("Pick Up Delay", 0);
                        this.pickupWaitTicks = i / 50;
                        return;
                    }
                }

                if (this.state != MLG.State.IDLE) {
                    this.clearAim();
                    this.resetState();
                }
            }
        }
    }

    private void tickPickup(Minecraft minecraft) {
        if (this.pickupWaitTicks > 0) {
            this.pickupWaitTicks--;
        } else if (!minecraft.player.isInWater()) {
            this.state = MLG.State.IDLE;
            this.placedWater = false;
        } else {
            int i = -1;
            if (this.waterBucketSlot >= 0
                    && this.waterBucketSlot < 9
                    && minecraft
                            .player
                            .getInventory()
                            .getItem(this.waterBucketSlot)
                            .is(Items.BUCKET)) {
                i = this.waterBucketSlot;
            }

            if (i < 0) {
                for (int j = 0; j < 9; j++) {
                    if (minecraft.player.getInventory().getItem(j).is(Items.BUCKET)) {
                        i = j;
                        break;
                    }
                }
            }

            if (i < 0) {
                this.state = MLG.State.IDLE;
                this.placedWater = false;
            } else {
                int k = InventoryHelper.getSelected(minecraft.player.getInventory());
                if (this.savedSlot < 0) {
                    this.savedSlot = k;
                }

                InventoryHelper.setSelected(minecraft.player.getInventory(), i);
                boolean bl = (Boolean) this.getSetting("Silent Rotations", true);
                if (bl) {
                    AimAssist.setSilentRotation(minecraft.player.getYRot(), 89.0F);
                }

                AccessorCompat.addClick(minecraft.options.keyUse);
                this.swapBackTimer = 2;
                this.state = MLG.State.IDLE;
                this.placedWater = false;
                this.waterBucketSlot = -1;
            }
        }
    }

    private void onFrame() {
        if (this.isEnabled() && this.frameShouldAim) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null) {
                boolean bl = (Boolean) this.getSetting("Silent Rotations", true);
                float f = ((Integer) this.getSetting("Aim Speed", 10)).intValue();
                if (!this.silentInitialised) {
                    this.silentInitialised = true;
                    if (bl && AimAssist.hasSilentRotation()) {
                        this.silentYaw = AimAssist.getSilentServerYaw();
                        this.silentPitch = AimAssist.getSilentServerPitch();
                    } else {
                        this.silentYaw = minecraft.player.getYRot();
                        this.silentPitch = minecraft.player.getXRot();
                    }

                    this.holdYaw = this.silentYaw;
                }

                float g = 90.0F;
                float h = CustomRotations.active() ? this.holdYaw : this.silentYaw;
                float i = f / 3.0F;
                float j = g - this.silentPitch;
                float k = Math.min(Math.abs(j), i) * Math.signum(j);
                float l = Math.max(-90.0F, Math.min(90.0F, this.silentPitch + k));
                float[] m =
                        CustomRotations.shape(this, this.silentYaw, this.silentPitch, h, g, h, l);
                this.silentPitch = Math.max(-90.0F, Math.min(90.0F, m[1]));
                this.silentYaw = m[0];
                if (bl) {
                    AimAssist.setSilentRotation(this.silentYaw, this.silentPitch);
                } else {
                    minecraft.player.setYRot(this.silentYaw);
                    minecraft.player.setXRot(this.silentPitch);
                }
            }
        }
    }

    private void doPlace(Minecraft minecraft, int i) {
        int j = InventoryHelper.getSelected(minecraft.player.getInventory());
        if (j != i) {
            this.savedSlot = j;
            InventoryHelper.setSelected(minecraft.player.getInventory(), i);
        } else {
            this.savedSlot = -1;
        }

        this.placedWater = minecraft.player.getInventory().getItem(i).is(Items.WATER_BUCKET);
        this.waterBucketSlot = i;
        if (this.cachedDistToGround <= 4.5F) {
            BlockHitResult blockHitResult = this.raycastDirectlyBelow(minecraft);
            if (blockHitResult != null) {
                minecraft.hitResult = blockHitResult;
            }
        }

        AccessorCompat.addClick(minecraft.options.keyUse);
        this.swapBackTimer = 2;
    }

    private float estimateTicksToImpact(double d, float f) {
        if (f <= 0.0F) {
            return 0.0F;
        }

        double e = 0.0;
        double g = d;
        int i = 0;

        while (i < 2000) {
            g = (g - 0.08) * 0.98;
            e += g;
            i++;
            if (e <= f * -1.0) {
                return i;
            }
        }

        return 2000.0F;
    }

    private float raycastDistToGround(Minecraft minecraft) {
        Vec3 vec3 = minecraft.player.position();
        Vec3 vec31 = vec3.add(0.0, -512.0, 0.0);
        BlockHitResult blockHitResult =
                minecraft.level.clip(
                        new ClipContext(vec3, vec31, Block.COLLIDER, Fluid.NONE, minecraft.player));
        return blockHitResult.getType() == Type.MISS
                ? 512.0F
                : (float) (vec3.y - blockHitResult.getLocation().y);
    }

    private BlockHitResult raycastDirectlyBelow(Minecraft minecraft) {
        Vec3 vec3 = minecraft.player.position();
        Vec3 vec31 = vec3.add(0.0, -512.0, 0.0);
        BlockHitResult blockHitResult =
                minecraft.level.clip(
                        new ClipContext(vec3, vec31, Block.COLLIDER, Fluid.NONE, minecraft.player));
        return blockHitResult.getType() == Type.MISS
                ? null
                : new BlockHitResult(
                        blockHitResult.getLocation(),
                        Direction.UP,
                        blockHitResult.getBlockPos(),
                        false);
    }

    private boolean wouldBeLethal(Minecraft minecraft, float f) {
        float g = f + this.cachedDistToGround;
        float h = Math.max(0.0F, g - 3.0F);
        return h >= minecraft.player.getHealth();
    }

    private int findItemSlot(Minecraft minecraft) {
        if (!(Boolean) this.getSetting("Water Bucket", true)) {
            return -1;
        }

        for (int i = 0; i < 9; i++) {
            if (minecraft.player.getInventory().getItem(i).is(Items.WATER_BUCKET)) {
                return i;
            }
        }

        return -1;
    }

    private void clearAim() {
        boolean bl = (Boolean) this.getSetting("Silent Rotations", true);
        if (bl) {
            AimAssist.clearSilentRotation();
        }
    }

    private void resetState() {
        this.state = MLG.State.IDLE;
        this.frameShouldAim = false;
        this.silentInitialised = false;
        this.placedWater = false;
        this.waterBucketSlot = -1;
        this.pickupWaitTicks = 0;
        this.cachedDistToGround = 512.0F;
    }

    private void fullReset() {
        this.resetState();
        this.savedSlot = -1;
        this.swapBackTimer = 0;
        this.swapBackPending = false;
        this.swapBackStartedAt = 0L;
    }

    private enum State {
        IDLE,
        AIMING,
        PLACING,
        WAITING,
        DONE,
        PICKUP;

        private static MLG.State[] $values() {
            return new MLG.State[] {IDLE, AIMING, PLACING, WAITING, DONE, PICKUP};
        }

    }
}
