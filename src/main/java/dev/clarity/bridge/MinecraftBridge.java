package dev.clarity.bridge;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import dev.clarity.EventStartAttack;
import dev.clarity.PerAttackEvents;
import dev.clarity.Unload;
import dev.clarity.friends.Friends;
import dev.clarity.menu.MainMenuScreen;
import dev.clarity.menu.MenuRenderer;
import dev.clarity.modules.ModuleRegistry;
import dev.clarity.modules.combat.CrystalAura;
import dev.clarity.modules.combat.HitSelect;
import dev.clarity.modules.combat.HitSwap;
import dev.clarity.modules.combat.KeepSprint;
import dev.clarity.modules.combat.Piercing;
import dev.clarity.modules.combat.StunWeb;
import dev.clarity.modules.combat.Triggerbot;
import dev.clarity.modules.utility.ChestStealer;
import dev.clarity.modules.utility.GhostHand;
import dev.clarity.modules.utility.SilentTotem;
import dev.clarity.modules.visual.FakeFps;
import dev.clarity.modules.visual.GothicArms;
import dev.clarity.modules.visual.MainMenu;
import dev.clarity.script.ScriptGuard;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.HitResult.Type;

public final class MinecraftBridge {
    private static Field screenField;

    private MinecraftBridge() {}

    public static boolean onStartAttack(Minecraft minecraft) {
        try {
            if (minecraft.player != null && !Unload.isUnloaded()) {
                HitResult hitResult = HitSwap.spearReachHit(minecraft.player, minecraft.hitResult);
                if (hitResult != null) {
                    minecraft.hitResult = hitResult;
                }

                Entity entity = null;
                if (minecraft.hitResult != null && minecraft.hitResult.getType() == Type.ENTITY) {
                    entity = ((EntityHitResult) minecraft.hitResult).getEntity();
                }

                if (CrystalAura.suppressAttack() || SilentTotem.holdsClicks()) {
                    return true;
                }

                if (entity != null && Friends.blockHits(entity)) {
                    return true;
                }

                try {
                    if (HitSelect.blocks(minecraft.player, minecraft.hitResult)) {
                        return true;
                    }
                } catch (Throwable throwable) {
                }

                if (entity != null) {
                    Triggerbot.onManualAttack(entity);
                }

                if (entity != null && StunWeb.onManualAttack(entity)) {
                    return true;
                }

                EventStartAttack eventStartAttack = new EventStartAttack(minecraft.player, entity);
                PerAttackEvents.fire(eventStartAttack);
                return eventStartAttack.isCancelled();
            } else {
                return false;
            }
        } catch (Throwable throwable1) {
            return false;
        }
    }

    public static boolean suppressUse() {
        try {
            return !Unload.isUnloaded()
                    && (CrystalAura.suppressUse()
                            || GothicArms.blocksUse()
                            || SilentTotem.holdsClicks());
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static void onHandleKeybinds(Minecraft minecraft) {
        try {
            if (minecraft.player != null && minecraft.level != null && !Unload.isUnloaded()) {
                KeepSprint.onInput(minecraft);
            }
        } catch (Throwable throwable) {
        }

        try {
            if (minecraft.player == null || minecraft.level == null) {
                return;
            }

            GhostHand ghostHand = GhostHand.getInstance();
            if (ghostHand != null && ghostHand.isEnabled()) {
                ghostHand.onPick(minecraft);
            }
        } catch (Throwable throwable2) {
        }

        try {
            if (minecraft.player == null || minecraft.level == null) {
                return;
            }

            Piercing piercing = (Piercing) ModuleRegistry.get("Piercing");
            if (piercing != null && piercing.isEnabled()) {
                piercing.onHandleInput(minecraft);
            }
        } catch (Throwable throwable1) {
        }
    }

    public static void guardTick(Throwable throwable, Minecraft minecraft) {
        guard(throwable, minecraft, true);
    }

    public static void guardFrame(Throwable throwable, Minecraft minecraft) {
        guard(throwable, minecraft, false);
    }

    private static void guard(Throwable throwable, Minecraft minecraft, boolean bl) {
        boolean bl1 = false;

        try {
            bl1 = ScriptGuard.caught(minecraft, throwable, bl);
        } catch (Throwable throwable1) {
        }

        if (!bl1) {
            raise(throwable);
        }
    }

    private static <Failure extends Throwable> void raise(Throwable throwable) throws Failure {
        throw (Failure) throwable;
    }

    public static void afterFrame(Minecraft minecraft) {
        try {
            ScriptGuard.after(minecraft);
        } catch (Throwable throwable) {
        }
    }

    public static int fakeFps(int i) {
        try {
            return FakeFps.show(i);
        } catch (Throwable throwable) {
            return i;
        }
    }

    public static Screen redirectScreen(Screen screen) {
        try {
            if (screen instanceof TitleScreen && MainMenu.active() && !MenuRenderer.hasFailed()) {
                return new MainMenuScreen();
            }

            if (screen instanceof JoinMultiplayerScreen
                    && MainMenu.active()
                    && MainMenu.inlineLists()
                    && !MenuRenderer.hasFailed()
                    && !MainMenuScreen.isOurVanillaMultiplayer(screen)) {
                return MainMenuScreen.servers();
            }
        } catch (Throwable throwable) {
        }

        return screen;
    }

    public static void onSetScreenReturn(Minecraft minecraft, Screen screen) {
        try {
            if (!(screen instanceof AbstractContainerScreen abstractContainerScreen)) {
                return;
            }

            if (!(abstractContainerScreen.getMenu() instanceof ChestMenu)) {
                return;
            }

            if (!ChestStealer.tryCaptureSilent()) {
                return;
            }

            clearScreen(minecraft.gui);
            minecraft.mouseHandler.grabMouse();
        } catch (Throwable throwable) {
        }
    }

    private static void clearScreen(Gui gui) throws ReflectiveOperationException {
        Field field = screenField;
        if (field == null) {
            field = Gui.class.getDeclaredField("screen");
            field.setAccessible(true);
            screenField = field;
        }

        field.set(gui, null);
    }
}
