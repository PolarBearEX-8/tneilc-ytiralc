package dev.clarity.dev;

import net.minecraft.client.Minecraft;
import dev.clarity.Clarity;
import dev.clarity.clickgui.ClickGuiRenderer;
import dev.clarity.clickgui.ClickGuiScreen;
import dev.clarity.compat.GLFW;
import dev.clarity.menu.MainMenuScreen;
import dev.clarity.menu.MenuRenderer;
import dev.clarity.modules.ModuleRegistry;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import need.clarity.lib.luau.LuaState;
import need.clarity.lib.luau.compiler.LuauCompileException;
import need.clarity.lib.luau.compiler.LuauCompiler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ClientSmokeTest implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("ClaritySmokeTest");
    private int menuTicks;
    private int guiTicks;
    private long initialFrames;
    private boolean onboardingClosed;
    private String menuScreen;

    @Override
    public void onInitializeClient() {
        if (!Boolean.getBoolean("clarity.smokeTest")) {
            return;
        }

        long startedAt = System.nanoTime();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (System.nanoTime() - startedAt > 180_000_000_000L) {
                throw new IllegalStateException("Clarity did not reach the main menu within 180 seconds");
            }
            var screen = client.gui.screen();
            if (screen instanceof AccessibilityOnboardingScreen && !onboardingClosed) {
                onboardingClosed = true;
                screen.onClose();
                LOGGER.info("Smoke test completed the first-launch accessibility screen");
            }
            if (menuTicks < 50) {
                if (screen instanceof TitleScreen || screen instanceof MainMenuScreen) {
                    menuTicks++;
                    menuScreen = screen.getClass().getName();
                }
                if (menuTicks == 50) {
                    if (MenuRenderer.hasFailed()) {
                        throw new IllegalStateException("Clarity main menu renderer failed");
                    }
                    verifyNativeLibraries();
                    initialFrames = ClickGuiRenderer.renderedFrames();
                    client.gui.setScreen(new ClickGuiScreen(screen));
                    LOGGER.info("Smoke test reached {} and opened ClickGUI", menuScreen);
                }
                return;
            }
            if (!(screen instanceof ClickGuiScreen) || ClickGuiRenderer.hasFailed()) {
                throw new IllegalStateException("Clarity ClickGUI closed or failed to render");
            }
            guiTicks++;
            if (guiTicks == 100) {
                long frames = ClickGuiRenderer.renderedFrames() - initialFrames;
                if (frames < 20) {
                    throw new IllegalStateException("ClickGUI rendered fewer than 20 successful frames");
                }
                int moduleCount = ModuleRegistry.all().size();
                if (moduleCount == 0) {
                    throw new IllegalStateException("Clarity started without registering modules");
                }
                String origin = Clarity.class.getProtectionDomain().getCodeSource().getLocation().toString();
                String report = "{\n  \"status\": \"passed\",\n  \"modules\": " + moduleCount
                        + ",\n  \"mainMenu\": \"" + menuScreen + "\""
                        + ",\n  \"clickGuiFrames\": " + frames
                        + ",\n  \"luauNative\": \"passed\""
                        + ",\n  \"keyboardMapping\": \"passed\""
                        + ",\n  \"origin\": \"" + origin.replace("\\", "/") + "\"\n}\n";
                try {
                    Files.writeString(Path.of("smoke-test.json"), report);
                } catch (IOException exception) {
                    throw new IllegalStateException("Could not write the smoke test report", exception);
                }
                LOGGER.info("CLARITY_SMOKE_TEST_PASSED modules={} clickGuiFrames={} origin={}", moduleCount, frames, origin);
                client.stop();
            }
        });
    }

    private static void verifyNativeLibraries() {
        if (GLFW.key(229) != 344) {
            throw new IllegalStateException("SDL right shift did not map to the ClickGUI key");
        }
        try (LuaState state = LuaState.newState()) {
            state.load("clarity-smoke-test", LuauCompiler.DEFAULT.compile("return 6 * 7"));
            state.call(0, 1);
            if (state.toInteger(-1) != 42) {
                throw new IllegalStateException("Luau native execution returned an unexpected result");
            }
        } catch (LuauCompileException exception) {
            throw new IllegalStateException("Luau native compilation failed", exception);
        }
    }
}
