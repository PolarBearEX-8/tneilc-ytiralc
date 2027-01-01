package dev.clarity.bridge;

import dev.clarity.LocalPlayerRotationState;
import dev.clarity.modules.combat.AutoJumpReset;
import dev.clarity.modules.movement.NoSlow;
import dev.clarity.modules.visual.FakeSurroundings;
import dev.clarity.modules.visual.GothicArms;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.prediction.PredictiveAction;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundAddEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundDamageEventPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;
import net.minecraft.network.protocol.game.ClientboundSetCursorItemPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSetExperiencePacket;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.network.protocol.game.ClientboundSetHeldSlotPacket;
import net.minecraft.network.protocol.game.ClientboundSetPlayerInventoryPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.BlockHitResult;

public final class FakeBaseBridge {
    private static ItemStack dropping = ItemStack.EMPTY;
    private static BlockState breaking;

    private FakeBaseBridge() {}

    public static Object walkBlock(Object object, Object object1) {
        BlockState blockState = ((BlockGetter) object).getBlockState((BlockPos) object1);

        try {
            return !(object instanceof ClientLevel)
                            && !(object instanceof LevelChunk levelChunk
                                    && levelChunk.getLevel() instanceof ClientLevel)
                    ? blockState
                    : FakeSurroundings.walkState(blockState, (BlockPos) object1);
        } catch (Throwable throwable) {
            return blockState;
        }
    }

    public static Object walkState(Object object, Object object1, Object object2) {
        try {
            return object1 instanceof ClientLevel
                    ? FakeSurroundings.walkState((BlockState) object, (BlockPos) object2)
                    : object;
        } catch (Throwable throwable) {
            return object;
        }
    }

    public static boolean serverChanged(Object object, Object object1) {
        try {
            return FakeSurroundings.serverChanged((BlockPos) object, (BlockState) object1);
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static void localChange(Object object, Object object1) {
        try {
            FakeSurroundings.localChange((ClientLevel) object, (BlockPos) object1);
        } catch (Throwable throwable) {
        }
    }

    public static void localChanged(Object object, Object object1) {
        try {
            FakeSurroundings.localChanged((ClientLevel) object, (BlockPos) object1);
        } catch (Throwable throwable) {
        }
    }

    public static void chunkLoaded(Object object) {
        try {
            ClientboundLevelChunkWithLightPacket clientboundLevelChunkWithLightPacket =
                    (ClientboundLevelChunkWithLightPacket) object;
            FakeSurroundings.chunkLoaded(
                    clientboundLevelChunkWithLightPacket.x(),
                    clientboundLevelChunkWithLightPacket.z());
        } catch (Throwable throwable) {
        }
    }

    public static boolean onServerPacket(Object object) {
        if (object instanceof ClientboundPlayerPositionPacket) {
            LocalPlayerRotationState.teleported = true;
        }

        try {
            if (object
                    instanceof
                    ClientboundContainerSetSlotPacket clientboundContainerSetSlotPacket) {
                return FakeSurroundings.serverSlot(
                        clientboundContainerSetSlotPacket.getContainerId(),
                        clientboundContainerSetSlotPacket.getSlot(),
                        clientboundContainerSetSlotPacket.getStateId(),
                        clientboundContainerSetSlotPacket.getItem());
            }

            if (object
                    instanceof
                    ClientboundContainerSetContentPacket clientboundContainerSetContentPacket) {
                return FakeSurroundings.serverContents(
                        clientboundContainerSetContentPacket.containerId(),
                        clientboundContainerSetContentPacket.stateId(),
                        clientboundContainerSetContentPacket.items(),
                        clientboundContainerSetContentPacket.carriedItem());
            }

            if (object
                    instanceof
                    ClientboundSetPlayerInventoryPacket clientboundSetPlayerInventoryPacket) {
                return FakeSurroundings.serverInventory(
                        clientboundSetPlayerInventoryPacket.slot(),
                        clientboundSetPlayerInventoryPacket.contents());
            }

            if (object instanceof ClientboundSetCursorItemPacket clientboundSetCursorItemPacket) {
                return FakeSurroundings.serverCursor(clientboundSetCursorItemPacket.contents());
            }

            if (object instanceof ClientboundSetHeldSlotPacket clientboundSetHeldSlotPacket) {
                return FakeSurroundings.serverHeldSlot(clientboundSetHeldSlotPacket.slot());
            }

            if (object instanceof ClientboundSetHealthPacket clientboundSetHealthPacket) {
                return FakeSurroundings.serverHealth(
                        clientboundSetHealthPacket.getHealth(),
                        clientboundSetHealthPacket.getFood(),
                        clientboundSetHealthPacket.getSaturation());
            }

            if (object instanceof ClientboundSetExperiencePacket clientboundSetExperiencePacket) {
                return FakeSurroundings.serverExperience(
                        clientboundSetExperiencePacket.getExperienceProgress(),
                        clientboundSetExperiencePacket.getTotalExperience(),
                        clientboundSetExperiencePacket.getExperienceLevel());
            }

            if (!FakeSurroundings.frozen()) {
                return false;
            }

            LocalPlayer localPlayer = Minecraft.getInstance().player;
            int i = localPlayer == null ? Integer.MIN_VALUE : localPlayer.getId();
            if (object instanceof ClientboundPlayerPositionPacket
                    || object
                                    instanceof
                                    ClientboundSetEntityMotionPacket
                                                    clientboundSetEntityMotionPacket
                            && clientboundSetEntityMotionPacket.id() == i
                    || object instanceof ClientboundDamageEventPacket clientboundDamageEventPacket
                            && clientboundDamageEventPacket.entityId() == i
                    || object
                                    instanceof
                                    ClientboundAddEntityMotionPacket
                                                    clientboundAddEntityMotionPacket
                            && clientboundAddEntityMotionPacket.id() == i) {
                FakeSurroundings.struck();
            }
        } catch (Throwable throwable) {
        }

        return false;
    }

    public static void onKnockbackApplied(Object object) {
        try {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player == null || !minecraft.isSameThread()) {
                return;
            }

            if (object instanceof ClientboundSetEntityMotionPacket clientboundSetEntityMotionPacket
                            && clientboundSetEntityMotionPacket.id() == minecraft.player.getId()
                    || object
                                    instanceof
                                    ClientboundAddEntityMotionPacket
                                                    clientboundAddEntityMotionPacket
                            && clientboundAddEntityMotionPacket.id() == minecraft.player.getId()
                            && !NoSlow.holdsHit()) {
                AutoJumpReset.onKnockback();
            }
        } catch (Throwable throwable) {
        }
    }

    public static boolean standStill() {
        try {
            return FakeSurroundings.sendStill();
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static void beforeDrop(Object object, boolean bl) {
        dropping = ItemStack.EMPTY;

        try {
            if (!FakeSurroundings.frozen()) {
                return;
            }

            ItemStack itemStack = ((LocalPlayer) object).getInventory().getSelectedItem();
            dropping =
                    itemStack.copyWithCount(
                            bl ? itemStack.getCount() : Math.min(1, itemStack.getCount()));
        } catch (Throwable throwable) {
        }
    }

    public static void afterDrop(Object object) {
        try {
            FakeSurroundings.dropped((LocalPlayer) object, dropping);
        } catch (Throwable throwable) {
        }

        dropping = ItemStack.EMPTY;
    }

    public static void throwLocally(Object object, Object object1) {
        try {
            if (object instanceof LocalPlayer localPlayer) {
                FakeSurroundings.dropped(localPlayer, (ItemStack) object1);
            }
        } catch (Throwable throwable) {
        }
    }

    public static boolean localAction(Object object) {
        if (!FakeSurroundings.frozen()) {
            return false;
        }

        FakeSurroundings.act((PredictiveAction) object);
        return true;
    }

    public static Object use(Object object, Object object1, Object object2) {
        try {
            return FakeSurroundings.use(
                    (LocalPlayer) object,
                    (InteractionHand) object1,
                    ((BlockHitResult) object2).getBlockPos());
        } catch (Throwable throwable) {
            return null;
        }
    }

    public static Object interact(Object object, Object object1, Object object2) {
        try {
            if (object instanceof LocalPlayer localPlayer
                    && FakeSurroundings.touch(
                            localPlayer, (InteractionHand) object2, (Entity) object1)) {
                return FakeSurroundings.frozen()
                        ? InteractionResult.SUCCESS
                        : InteractionResult.FAIL;
            }
        } catch (Throwable throwable) {
        }

        return null;
    }

    public static void beforeBreak(Object object) {
        breaking = null;

        try {
            breaking = FakeSurroundings.breaking((BlockPos) object);
        } catch (Throwable throwable) {
        }
    }

    public static void afterBreak(boolean bl, Object object) {
        try {
            if (breaking != null && bl) {
                FakeSurroundings.broke(((BlockPos) object).immutable(), breaking);
            }
        } catch (Throwable throwable) {
        }

        breaking = null;
    }

    public static boolean blocksDigging(Object object) {
        try {
            return FakeSurroundings.blocksDigging((BlockPos) object) || GothicArms.blocksDigging();
        } catch (Throwable throwable) {
            return false;
        }
    }
}
