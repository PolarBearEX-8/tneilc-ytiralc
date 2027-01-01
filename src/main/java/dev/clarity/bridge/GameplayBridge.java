package dev.clarity.bridge;

import dev.clarity.modules.combat.AutoCrystal;
import dev.clarity.modules.combat.CrystalAura;
import dev.clarity.modules.utility.AntiGuiClose;
import dev.clarity.modules.visual.Spill;
import dev.clarity.modules.visual.TotemDolls;
import dev.clarity.modules.visual.TotemPop;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.world.entity.Entity;

public final class GameplayBridge {
    private GameplayBridge() {}

    public static boolean antiGuiCloseSetScreen(Minecraft minecraft, Screen screen) {
        Screen screen1 = minecraft.gui.screen();

        Screen screen2;
        try {
            screen2 = AntiGuiClose.redirect(screen1, screen);
        } catch (Throwable throwable) {
            return false;
        }

        if (screen2 == screen) {
            return false;
        }

        if (screen2 == screen1) {
            return true;
        }

        AntiGuiClose.beginRestore();

        try {
            minecraft.gui.setScreen(screen2);
        } finally {
            AntiGuiClose.endRestore();
        }

        return true;
    }

    public static void serverClose(LocalPlayer localPlayer) {
        boolean bl = false;

        try {
            bl = AntiGuiClose.onServerClose();
        } catch (Throwable throwable) {
        }

        if (!bl) {
            localPlayer.clientSideCloseContainer();
        }
    }

    public static void openScreenStart() {
        try {
            if (Minecraft.getInstance().isSameThread()) {
                AntiGuiClose.serverOpening = true;
            }
        } catch (Throwable throwable) {
        }
    }

    public static void openScreenEnd() {
        try {
            AntiGuiClose.serverOpening = false;
        } catch (Throwable throwable) {
        }
    }

    public static void onEntityAdded(ClientboundAddEntityPacket clientboundAddEntityPacket) {
        try {
            CrystalAura.onEntitySpawn(clientboundAddEntityPacket.getId());
        } catch (Throwable throwable) {
        }
    }

    public static void onExplosion(Object object) {
        try {
            Spill.onExplosion((ClientboundExplodePacket) object);
        } catch (Throwable throwable) {
        }
    }

    public static void onEntityEvent(Object object) {
        try {
            ClientboundEntityEventPacket clientboundEntityEventPacket =
                    (ClientboundEntityEventPacket) object;
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft == null || !minecraft.isSameThread() || minecraft.level == null) {
                return;
            }

            byte b = clientboundEntityEventPacket.getEventId();
            if (b == 3) {
                try {
                    AutoCrystal.onEntityDeath(
                            clientboundEntityEventPacket.getEntity(minecraft.level));
                } catch (Throwable throwable3) {
                }
            } else if (b == 35) {
                Entity entity = clientboundEntityEventPacket.getEntity(minecraft.level);

                try {
                    TotemPop.onPop(entity);
                } catch (Throwable throwable2) {
                }

                try {
                    Spill.onTotem(entity);
                } catch (Throwable throwable1) {
                }

                try {
                    TotemDolls.onPop(entity);
                } catch (Throwable throwable) {
                }
            }
        } catch (Throwable throwable4) {
        }
    }
}
