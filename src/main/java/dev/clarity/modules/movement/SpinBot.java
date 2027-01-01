package dev.clarity.modules.movement;

import java.nio.charset.StandardCharsets;
import dev.clarity.PerFrameEvents;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.combat.AimAssist;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public class SpinBot extends ModuleBase {
    public static SpinBot INSTANCE;
    private boolean started;
    private int startTick;
    private float baseYaw;

    public SpinBot() {
        super("Spin Bot", "Movement");
        INSTANCE = this;
        PerFrameEvents.register(this::onFrame);
    }

    @Override
    public void onEnable() {
        this.started = false;
    }

    @Override
    public void onDisable() {
        this.started = false;
    }

    public static boolean isClientMode() {
        SpinBot spinBot = INSTANCE;
        return spinBot != null
                && spinBot.isEnabled()
                && "Client".equals(spinBot.getSetting("Mode", "Server"));
    }

    public static float yaw(float f) {
        SpinBot spinBot = INSTANCE;
        Minecraft minecraft = Minecraft.getInstance();
        return spinBot != null && minecraft.player != null
                ? spinBot.compute(minecraft.player, f)
                : 0.0F;
    }

    private float compute(LocalPlayer localPlayer, float f) {
        if (!this.started) {
            this.started = true;
            this.startTick = localPlayer.tickCount;
            this.baseYaw = localPlayer.getYRot();
        }

        float g = Math.max(1.0F, Math.min(180.0F, (Float) this.getSetting("Speed", 30.0F)));
        float h = "Left".equals(this.getSetting("Direction", "Right")) ? -1.0F : 1.0F;
        double d = localPlayer.tickCount - this.startTick + f;
        double e = d * g;
        if (e > 360000.0) {
            int i = (int) (360000.0 / g);
            this.startTick += i;
            d = localPlayer.tickCount - this.startTick + f;
            e = d * g;
        }

        return this.baseYaw + h * (float) e;
    }

    private void onFrame() {
        if (this.isEnabled()) {
            Minecraft minecraft = Minecraft.getInstance();
            LocalPlayer localPlayer = minecraft.player;
            if (localPlayer != null && minecraft.level != null) {
                float f = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
                float g = this.compute(localPlayer, f);
                if ("Client".equals(this.getSetting("Mode", "Server"))) {
                    localPlayer.yBodyRotO = g;
                    localPlayer.yBodyRot = g;
                    localPlayer.yHeadRotO = g;
                    localPlayer.yHeadRot = g;
                } else if (!(Boolean) this.getSetting("Yield To Combat", true)
                        || !AimAssist.hasSilentRotation()) {
                    String string = (String) this.getSetting("Pitch", "Real");

                    float h =
                            switch (string) {
                                case "Down" ->
                                        90.0F;
                                case "Up" ->
                                        -90.0F;
                                case "Zero" ->
                                        0.0F;
                                default -> localPlayer.getXRot();
                            };
                    AimAssist.setSilentRotation(g, h);
                }
            } else {
                this.started = false;
            }
        }
    }
}
