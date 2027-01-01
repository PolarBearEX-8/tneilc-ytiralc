package dev.clarity.stub;

import net.minecraft.client.gui.components.Button;
import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.client.gui.components.Button.Plain;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ClarityStub implements ClientModInitializer {
    private static final Logger LOG = LoggerFactory.getLogger("Clarity");
    private static final String DEFAULT_WS_URL = "ws://localhost:8080/load";
    private static final AtomicBoolean STARTED = new AtomicBoolean(false);
    private static final AtomicBoolean AUTO_OPENED = new AtomicBoolean(false);
    private static volatile boolean active = false;
    private static volatile String lastDenial = null;

    public static String lastDenial() {
        return lastDenial;
    }

    public static boolean isActive() {
        return active;
    }

    @Override
    public void onInitializeClient() {
        if ("true".equals(System.getProperty("clarity.agent.loaded"))) {
            active = true;
        } else {
            LicenceStore.Creds creds = LicenceStore.load(FabricLoader.getInstance().getConfigDir());
            if (creds != null && creds.validated()) {
                boolean bl = true;
            } else {
                boolean bl1 = false;
            }

            if (creds != null && !creds.key().isEmpty()) {
                String string =
                        creds.server() != null && !creds.server().isEmpty()
                                ? creds.server()
                                : "ws://localhost:8080/load";
                startStreaming(
                        creds.username(),
                        creds.key(),
                        string,
                        string1 -> LOG.info("[Clarity] {}", string1),
                        true);
            }

            ScreenEvents.AFTER_INIT.register(
                    (ScreenEvents.AfterInit)
                            (minecraft, screen, i, j) -> {
                                if (screen instanceof TitleScreen) {
                                    String string1 =
                                            creds != null
                                                            && creds.server() != null
                                                            && !creds.server().isEmpty()
                                                    ? creds.server()
                                                    : "ws://localhost:8080/load";
                                    Screens.getWidgets(screen)
                                            .add(
                                                    new ClarityStub.PlainButton(
                                                            i - 110,
                                                            6,
                                                            100,
                                                            20,
                                                            Component.literal("Clarity"),
                                                            button ->
                                                                    minecraft.gui.setScreen(
                                                                            new ClarityLicenceScreen(
                                                                                    screen,
                                                                                    string1))));
                                    boolean bl2 = creds != null && !creds.key().isEmpty();
                                    if (!active && !bl2 && AUTO_OPENED.compareAndSet(false, true)) {
                                        Screen screen1 = screen;
                                        minecraft.execute(
                                                () ->
                                                        minecraft.gui.setScreen(
                                                                new ClarityLicenceScreen(
                                                                        screen1, string1)));
                                    }
                                }
                            });
        }
    }

    public static void startStreaming(
            String string, String string1, String string2, Consumer<String> consumer) {
        startStreaming(string, string1, string2, consumer, false);
    }

    public static void startStreaming(
            String string, String string1, String string2, Consumer<String> consumer, boolean bl) {
        if (!active && STARTED.compareAndSet(false, true)) {
            Thread thread =
                    new Thread(
                            () -> {
                                try {
                                    stream(string, string1, string2, consumer, bl);
                                } catch (Throwable throwable) {
                                    LOG.warn("[Clarity] Stub could not start", throwable);
                                    STARTED.set(false);
                                    lastDenial = String.valueOf(throwable);
                                    if (consumer != null) {
                                        String string6 = String.valueOf(String.valueOf(throwable));
                                        consumer.accept("Failed: " + string6);
                                    }
                                }
                            },
                            "clarity-stream");
            thread.setDaemon(true);
            thread.start();
        }
    }

    private static void stream(
            String string, String string1, String string2, Consumer<String> consumer, boolean bl)
            throws Exception {
        String string3 = selfJar();
        if (string3 == null) {
            fail(consumer, "mod jar not found on disk", string2, bl);
        } else {
            String string4 = javaBin();
            String string5 = String.valueOf(ProcessHandle.current().pid());
            String string10 = String.valueOf(mcVersion());
            String string6 = "mod-1|" + string10;
            String string7 = "00000000000000000000000000000000";
            Path path = FabricLoader.getInstance().getGameDir();
            Path path1 =
                    Files.createTempFile(Files.isWritable(path) ? path : null, ".clarity-", ".status");
            path1.toFile().deleteOnExit();
            ArrayList<String> arrayList =
                    new ArrayList<>(
                            List.of(
                                    string4,
                                    "-cp",
                                    string3,
                                    "need.clarity.agent.loader.ModAttachHelper",
                                    string5,
                                    string3,
                                    path1.toString(),
                                    string2,
                                    string1,
                                    string,
                                    string7,
                                    string6));
            LOG.info("[Clarity] Delivering client (MC {})", mcVersion());
            Process process = new ProcessBuilder(arrayList).redirectErrorStream(true).start();
            process.getOutputStream().close();
            String[] strings = new String[] {null};
            Thread thread =
                    new Thread(() -> tailStatus(path1, process, consumer, strings), "clarity-status");
            thread.setDaemon(true);
            thread.start();

            String string8;
            try (InputStream inputStream = process.getInputStream()) {
                string8 = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8).trim();
            }

            int i = process.waitFor();
            thread.interrupt();

            try {
                Files.deleteIfExists(path1);
            } catch (Exception exception) {
            }

            if (i == 0 && strings[0] == null) {
                active = true;
                lastDenial = null;
                LicenceStore.markValidated(FabricLoader.getInstance().getConfigDir(), true);
                LOG.info("[Clarity] Active");
                if (consumer != null) {
                    consumer.accept("Clarity active");
                }
            } else {
                STARTED.set(false);
                String string12;
                if (strings[0] != null) {
                    string12 = strings[0];
                } else if (string8.isEmpty()) {
                    String string11 = String.valueOf(i);
                    string12 = "exit " + string11;
                } else {
                    string12 = string8;
                }

                String string9 = string12;
                fail(consumer, string9, string2, bl);
            }
        }
    }

    private static void fail(Consumer<String> consumer, String string, String string1, boolean bl) {
        lastDenial = string;
        LOG.warn("[Clarity] Not activated: {}", string);
        if (string != null && string.startsWith("Licence denied")) {
            LicenceStore.markValidated(FabricLoader.getInstance().getConfigDir(), false);
        }

        if (consumer != null) {
            String string2 = String.valueOf(string);
            consumer.accept("Failed: " + string2);
        }

        if (bl && !active) {
            Minecraft minecraft = Minecraft.getInstance();
            minecraft.execute(
                    () -> {
                        if (!active && minecraft.gui.screen() instanceof TitleScreen) {
                            minecraft.gui.setScreen(
                                    new ClarityLicenceScreen(minecraft.gui.screen(), string1));
                        }
                    });
        }
    }

    private static void tailStatus(
            Path path, Process process, Consumer<String> consumer, String[] strings) {
        int i = 0;

        try {
            while (process.isAlive()) {
                for (List<String> list = readLines(path); i < list.size(); i++) {
                    String string = (String) list.get(i);
                    int j = string.indexOf(124);
                    if (j >= 0) {
                        String string1 = string.substring(0, j).trim();
                        String string2 = string.substring(j + 1);
                        if (!string2.equals("DONE")) {
                            if (string1.startsWith("-")) {
                                strings[0] = string2;
                                LOG.warn("[Clarity] {}", string2);
                            } else {
                                if (consumer != null) {
                                    consumer.accept(string2);
                                }

                                LOG.info("[Clarity] {}% {}", string1, string2);
                            }
                        }
                    }
                }

                Thread.sleep(120L);
            }
        } catch (InterruptedException interruptedException) {
        } catch (Throwable throwable) {
        }
    }

    private static List<String> readLines(Path path) {
        try {
            return Files.readAllLines(path, StandardCharsets.UTF_8);
        } catch (Exception exception) {
            return List.of();
        }
    }

    private static String javaBin() {
        String string = System.getProperty("java.home", "");
        String string1 =
                System.getProperty("os.name", "").toLowerCase().contains("win")
                        ? "java.exe"
                        : "java";
        Path path = Path.of(string, "bin", string1);
        return Files.isExecutable(path) ? path.toString() : string1;
    }

    private static String mcVersion() {
        try {
            return FabricLoader.getInstance()
                    .getModContainer("minecraft")
                    .map(
                            modContainer ->
                                    modContainer.getMetadata().getVersion().getFriendlyString())
                    .orElse("unknown");
        } catch (Throwable throwable) {
            return "unknown";
        }
    }

    private static String selfJar() {
        try {
            Optional<ModContainer> optional = FabricLoader.getInstance().getModContainer("clarity");
            if (optional.isPresent()) {
                List<Path> list = ((ModContainer) optional.get()).getOrigin().getPaths();

                for (Path path : (Iterable<Path>) list) {
                    if (path.toString().endsWith(".jar") && Files.isRegularFile(path)) {
                        return path.toAbsolutePath().toString();
                    }
                }

                if (!list.isEmpty()) {
                    return ((Path) list.get(0)).toAbsolutePath().toString();
                }
            }
        } catch (Throwable throwable1) {
        }

        try {
            File file =
                    new File(
                            ClarityStub.class
                                    .getProtectionDomain()
                                    .getCodeSource()
                                    .getLocation()
                                    .toURI());
            if (file.isFile() && file.getName().endsWith(".jar")) {
                return file.getAbsolutePath();
            }
        } catch (Throwable throwable) {
        }

        return null;
    }

    private static final class PlainButton extends Plain {
        PlainButton(int i, int j, int k, int l, Component component, OnPress onPress) {
            super(i, j, k, l, component, onPress, DEFAULT_NARRATION);
        }
    }
}
