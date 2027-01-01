package dev.clarity.modules.utility;

import dev.clarity.event.EventPacketSend;
import dev.clarity.util.AccessorCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;

final class GrimBreak {
    private static final double ALLOWANCE = 850.0;
    private static final double SLACK = 40.0;
    private static final double EXTRA = 20.0;
    private static final double DECAY = 0.9;
    private static final double PAUSE = 300.0;
    private static final double CLOSE = 10.0;
    private static final double SERVER_SHARE = 0.7;
    private static final double TICK = 50.0;
    private Object level;
    private BlockPos target;
    private long started;
    private long finished;
    private long ticks;
    private long serverStart;
    private boolean paused;
    private double best;
    private double early;
    private double rushed;

    private static long now() {
        return System.nanoTime() / 1000000L;
    }

    void onSend(EventPacketSend eventPacketSend) {
        if (!eventPacketSend.isCancelled()) {
            Packet packet = eventPacketSend.getPacket();
            if (packet instanceof ServerboundPunchPacket) {
                if (this.paused) {
                    this.paused = false;
                    this.started = now();
                }
            } else if (packet
                    instanceof ServerboundPlayerActionPacket serverboundPlayerActionPacket) {
                Minecraft minecraft = Minecraft.getInstance();
                if (minecraft.level != null && minecraft.player != null) {
                    switch (serverboundPlayerActionPacket.getAction()) {
                        case START_DESTROY_BLOCK:
                            this.start(minecraft, serverboundPlayerActionPacket.getPos());
                            break;
                        case STOP_DESTROY_BLOCK:
                            this.finish(serverboundPlayerActionPacket.getPos());
                            break;
                        case ABORT_DESTROY_BLOCK:
                            if (!serverboundPlayerActionPacket.getPos().equals(this.target)) {
                                return;
                            }

                            this.paused = true;
                            this.best = 0.0;
                    }
                }
            }
        }
    }

    private void start(Minecraft minecraft, BlockPos blockPos) {
        long l = now();
        double d = 300.0 - (l - this.finished);
        this.rushed = d <= 10.0 ? this.rushed * 0.9 : this.rushed + d + 20.0;
        BlockState blockState = minecraft.level.getBlockState(blockPos);
        if (!blockState.isAir()) {
            this.target = blockPos.immutable();
            this.started = l;
            this.serverStart = this.ticks;
            this.paused = false;
            this.best = blockState.getDestroyProgress(minecraft.player, minecraft.level, blockPos);
        }
    }

    private void finish(BlockPos blockPos) {
        if (blockPos.equals(this.target)) {
            long l = now();
            double d =
                    this.best <= 0.0 ? 0.0 : Math.ceil(1.0 / this.best) * 50.0 - (l - this.started);
            this.early = d <= 10.0 ? this.early * 0.9 : this.early + d + 20.0;
            this.finished = l;
            this.started = l;
            this.best = 0.0;
        }
    }

    void tick(Minecraft minecraft) {
        this.ticks++;
        if (this.level != minecraft.level) {
            this.level = minecraft.level;
            this.target = null;
            this.paused = false;
        }

        if (minecraft.level != null
                && !minecraft.player.getAbilities().instabuild
                && minecraft.hitResult instanceof BlockHitResult blockHitResult
                && blockHitResult.getType() == Type.BLOCK) {
            BlockPos blockPos = blockHitResult.getBlockPos();
            BlockState blockState = minecraft.level.getBlockState(blockPos);
            if (!blockState.isAir()) {
                if (blockPos.equals(this.target)
                        && blockPos.equals(AccessorCompat.getDestroyBlockPos(minecraft.gameMode))
                        && sameTool(minecraft)) {
                    this.advance(minecraft, blockPos, blockState);
                } else if (this.rushed + Math.max(0.0, 300.0 - (now() - this.finished)) + 40.0
                        <= 850.0) {
                    AccessorCompat.setDestroyDelay(minecraft.gameMode, 0);
                }
            }
        }
    }

    private static boolean sameTool(Minecraft minecraft) {
        ItemStack itemStack = minecraft.player.getMainHandItem();
        ItemStack itemStack1 = AccessorCompat.getDestroyingItem(minecraft.gameMode);
        if (!ItemStack.isSameItem(itemStack, itemStack1)) {
            return false;
        }

        if (!ItemStack.isSameItemSameComponents(itemStack, itemStack1)) {
            AccessorCompat.setDestroyingItem(minecraft.gameMode, itemStack);
        }

        return true;
    }

    private void advance(Minecraft minecraft, BlockPos blockPos, BlockState blockState) {
        AccessorCompat.setDestroyDelay(minecraft.gameMode, 0);
        double d = blockState.getDestroyProgress(minecraft.player, minecraft.level, blockPos);
        if (!(d <= 0.0) && !this.paused && minecraft.options.keyAttack.isDown()) {
            this.best = Math.max(this.best, d);
            double e = Math.ceil(1.0 / this.best) * 50.0 - (now() - this.started);
            boolean bl = e <= 10.0 || this.early + e + 40.0 <= 850.0;
            boolean bl1 = bl && d * (this.ticks - this.serverStart) >= 0.7;
            if (bl1) {
                AccessorCompat.setDestroyProgress(minecraft.gameMode, 1.0F);
            } else if (AccessorCompat.getDestroyProgress(minecraft.gameMode) + d >= 1.0 && !bl) {
                AccessorCompat.setDestroyProgress(minecraft.gameMode, 0.99F - (float) d);
            }
        }
    }
}
