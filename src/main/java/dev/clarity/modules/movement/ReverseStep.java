package dev.clarity.modules.movement;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

public class ReverseStep extends ModuleBase {
    public static ReverseStep INSTANCE;

    public ReverseStep() {
        super("Reverse Step", "Movement");
        INSTANCE = this;
    }

    public static boolean isActive() {
        return INSTANCE != null && INSTANCE.isEnabled();
    }

    public static float getStepDownHeight() {
        return INSTANCE == null ? 1.0F : (Float) INSTANCE.getSetting("Step Down Height", 1.0F);
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null) {
            LocalPlayer localPlayer = minecraft.player;
            if (localPlayer.onGround()) {
                double d =
                        localPlayer.getDeltaMovement().x * localPlayer.getDeltaMovement().x
                                + localPlayer.getDeltaMovement().z
                                        * localPlayer.getDeltaMovement().z;
                if (!(d < 1.0E-6)) {
                    float f = Math.max(1.0F, Math.min(3.0F, getStepDownHeight()));
                    ClientLevel clientLevel = minecraft.level;
                    AABB aABB = localPlayer.getBoundingBox();

                    for (int i = 1; i <= (int) f; i++) {
                        AABB aABB1 = aABB.move(0.0, -i, 0.0);
                        boolean bl = clientLevel.noBlockCollision(localPlayer, aABB1);
                        if (!bl) {
                            if (i == 1) {
                                return;
                            }

                            applyStepDown(localPlayer, i - 1);
                            return;
                        }

                        BlockPos blockPos =
                                BlockPos.containing(
                                        localPlayer.getX(),
                                        localPlayer.getY() - i - 0.1,
                                        localPlayer.getZ());
                        if (!clientLevel.getBlockState(blockPos).isAir()) {
                            applyStepDown(localPlayer, i);
                            return;
                        }
                    }
                }
            }
        }
    }

    private static void applyStepDown(LocalPlayer localPlayer, int i) {
        double d = Math.floor(localPlayer.getY()) - i;
        localPlayer.setPos(localPlayer.getX(), d, localPlayer.getZ());
        localPlayer.setDeltaMovement(
                localPlayer.getDeltaMovement().x, 0.0, localPlayer.getDeltaMovement().z);
        localPlayer.resetFallDistance();
    }
}
