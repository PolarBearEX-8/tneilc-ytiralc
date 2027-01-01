package dev.clarity.modules.utility;

import java.nio.charset.StandardCharsets;
import dev.clarity.PerPacketSendEvents;
import dev.clarity.modules.ModuleBase;
import dev.clarity.util.AccessorCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;

public class FastBreak extends ModuleBase {
    public static FastBreak INSTANCE;
    private final Minecraft mc = Minecraft.getInstance();
    private float beforePrev = 0.0F;
    private float bonusPrev = 0.0F;
    private BlockPos lastPos = null;
    private final GrimBreak grim = new GrimBreak();

    public FastBreak() {
        super("Fast Break", "Utility");
        INSTANCE = this;
        PerPacketSendEvents.register(this.grim::onSend);
    }

    public static boolean isGrimActive() {
        return INSTANCE != null && INSTANCE.isEnabled() && INSTANCE.isGrim();
    }

    private boolean isGrim() {
        return "Grim".equals(this.getSetting("Mode", "Normal"));
    }

    private float multiplier() {
        return Math.max(1.0F, (Float) this.getSetting("Speed", 2.0F));
    }

    @Override
    public void onEnable() {
        this.beforePrev = 0.0F;
        this.bonusPrev = 0.0F;
        this.lastPos = null;
    }

    @Override
    public void onDisable() {
        this.beforePrev = 0.0F;
        this.bonusPrev = 0.0F;
        this.lastPos = null;
    }

    @Override
    public void onTick() {
        if (this.mc.gameMode != null && this.mc.player != null) {
            if (this.isGrim()) {
                this.grim.tick(this.mc);
            } else {
                float f = this.multiplier();
                if (f <= 1.0F) {
                    this.beforePrev = 0.0F;
                    this.bonusPrev = 0.0F;
                } else {
                    BlockPos blockPos =
                            this.mc.hitResult instanceof BlockHitResult blockHitResult
                                    ? blockHitResult.getBlockPos()
                                    : null;
                    boolean bl = blockPos == null || !blockPos.equals(this.lastPos);
                    this.lastPos = blockPos;
                    if (bl) {
                        this.beforePrev = 0.0F;
                        this.bonusPrev = 0.0F;
                    }

                    float j = AccessorCompat.getDestroyProgress(this.mc.gameMode);
                    if (!(j <= 0.0F) && !(j >= 1.0F)) {
                        float g = j - this.beforePrev - this.bonusPrev;
                        if (g < 0.0F || bl) {
                            g = j;
                        }

                        float h = g * (f - 1.0F);
                        float i = Math.min(1.0F, j + h);
                        AccessorCompat.setDestroyProgress(this.mc.gameMode, i);
                        this.beforePrev = j;
                        this.bonusPrev = h;
                    } else {
                        this.beforePrev = j;
                        this.bonusPrev = 0.0F;
                    }
                }
            }
        }
    }
}
