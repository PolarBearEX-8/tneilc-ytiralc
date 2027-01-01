package dev.clarity.modules.movement;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.StatusOnly;

public class NoFall extends ModuleBase {
    public NoFall() {
        super("NoFall", "Movement");
        new GrimFall(this);
    }

    boolean isGrim() {
        return "Grim".equals(this.getSetting("Mode", "Normal"));
    }

    boolean isOnlyLethal() {
        return (Boolean) this.getSetting("Only Lethal", true);
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null && !this.isGrim()) {
            if (!minecraft.player.getAbilities().invulnerable) {
                float f = (float) minecraft.player.fallDistance;
                if (!(f <= 0.0F)) {
                    if (this.isOnlyLethal()) {
                        float g = f - 3.0F;
                        if (g < minecraft.player.getHealth()) {
                            return;
                        }
                    }

                    minecraft.player.connection.send(
                            new StatusOnly(true, minecraft.player.horizontalCollision));
                }
            }
        }
    }
}
