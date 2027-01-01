package dev.clarity.script;

import net.minecraft.client.renderer.feature.phase.FeatureRenderPhase;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.device.GpuSurface;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import dev.clarity.Clarity;
import dev.clarity.Unload;
import dev.clarity.compat.MultiBufferSource;
import dev.clarity.modules.visual.Notifications;
import net.minecraft.CrashReport;
import net.minecraft.ReportType;
import net.minecraft.ReportedException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.StagedVertexBuffer;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.util.Util;
import net.minecraft.util.thread.BlockableEventLoop;

public final class ScriptGuard {
    private static final long WINDOW = 5000000000L;
    private static final long WATCH = 60000000000L;
    private static final int ALL = 4;
    private static final int LEAVE = 12;
    private static final int GIVE_UP = 24;
    private static final int REPORTS = 5;
    private static final Map<String, Long> WATCHED = new HashMap<>();
    private static final List<String[]> NEWS = new ArrayList<>();
    private static int many;
    private static int reports;
    private static long first;
    private static long off;
    private static long rebuilt;
    private static long lastAt;
    private static boolean leave;
    private static boolean busy;
    private static String last;

    private ScriptGuard() {}

    public static String last() {
        String string2;
        if (last == null) {
            string2 = null;
        } else {
            string2 = last;
            String string1 = String.valueOf((System.nanoTime() - lastAt) / 1000000000L);
            String string = String.valueOf(string2);
            string2 = string + ", " + string1 + " seconds ago";
        }

        return string2;
    }

    public static boolean caught(Minecraft minecraft, Throwable throwable, boolean bl) {
        if (busy) {
            return false;
        }

        busy = true;

        try {
            return !Unload.isUnloaded() && minecraft.isRunning() && minecraft.isGameLoadFinished()
                    ? handle(minecraft, throwable, bl)
                    : false;
        } catch (Throwable throwable1) {
            Clarity.LOGGER.error("[Clarity] Could not recover from a script crash", throwable1);
            return false;
        } finally {
            busy = false;
        }
    }

    private static boolean handle(Minecraft minecraft, Throwable throwable, boolean bl)
            throws Exception {
        List<Script> list = ScriptManager.running();
        long l = System.nanoTime();
        boolean bl1 = off != 0L && l - off < 5000000000L;
        if (list.isEmpty() && !bl1) {
            return false;
        }

        Throwable throwable1 =
                throwable instanceof ReportedException reportedException
                                && reportedException.getReport().getException() != null
                        ? reportedException.getReport().getException()
                        : throwable;
        String string7 = throwable1.getClass().getSimpleName();
        String string8;
        if (throwable1.getMessage() == null) {
            string8 = "";
        } else {
            String string = String.valueOf(throwable1.getMessage());
            string8 = " " + string;
        }

        String string2 = String.valueOf(string8);
        String string1 = String.valueOf(string7);
        String string6 = string1 + string2;
        boolean bl2 = false;

        for (Throwable throwable2 = throwable;
                throwable2 != null;
                throwable2 = throwable2.getCause() == throwable2 ? null : throwable2.getCause()) {
            bl2 |= throwable2 instanceof OutOfMemoryError;
        }

        if (l - first > 5000000000L) {
            first = l;
            many = 0;
        }

        if (++many > 24) {
            return false;
        }

        if (many == 1) {
            Clarity.LOGGER.error("[Clarity] Stopped a crash in the {} while scripts were running", bl ? "game tick" : "frame", throwable);
        }

        list.sort(
                Comparator.<Script, Boolean>comparing(script1 -> bl || !script1.draws())
                        .thenComparing(script1 -> -script1.startedAt()));
        StringBuilder stringBuilder = new StringBuilder();

        for (Script script : !bl2 && many < 4 ? list.subList(0, Math.min(1, list.size())) : list) {
            String string3 = String.valueOf(string6);
            script.crash("Turned off because it may have crashed the game\n" + string3);
            WATCHED.remove(script.id);
            stringBuilder.append(stringBuilder.isEmpty() ? "" : ", ").append(script.id);
            NEWS.add(new String[] {script.header.name(), "Turned off because it may have crashed the game"});
        }

        if (!stringBuilder.isEmpty()) {
            off = l;
            String string5 = String.valueOf(String.valueOf(stringBuilder));
            String string4 = String.valueOf(string6);
            last = string4 + " (turned off " + string5 + ")";
            lastAt = l;
            Clarity.LOGGER.error("[Clarity] Turned off {}", stringBuilder);
            remember();
            ScriptManager.changed();
        }

        if (bl2) {
            return false;
        }

        if (many == 1) {
            report(minecraft, throwable);
        }

        boolean bl3 = dropDelayed();
        if (!bl) {
            clean(minecraft);
        }

        if (!bl3 && many != 12) {
            if (!bl && minecraft.level != null && l - rebuilt > 5000000000L) {
                rebuilt = l;
                minecraft.levelExtractor.allChanged();
            }

            return true;
        } else {
            if (minecraft.level == null) {
                return !bl3;
            }

            leave = true;
            return true;
        }
    }

    public static void after(Minecraft minecraft) {
        if (!minecraft.isRunning()) {
            if (!WATCHED.isEmpty()) {
                WATCHED.clear();
                remember();
            }
        } else {
            if (!NEWS.isEmpty() && minecraft.level != null && minecraft.player != null) {
                for (String[] strings : (Iterable<String[]>) NEWS) {
                    try {
                        Notifications.push(strings[0], strings[1], false);
                    } catch (Throwable throwable1) {
                    }
                }

                NEWS.clear();
            }

            if (!WATCHED.isEmpty()) {
                long l = System.nanoTime();
                if (WATCHED.values().removeIf(long1 -> l - long1 > 60000000000L)) {
                    remember();
                }
            }

            if (leave) {
                leave = false;

                try {
                    Clarity.LOGGER.error("[Clarity] Left the world because it could not keep running");
                    minecraft.disconnectWithSavingScreen();
                    minecraft.gui.setScreen(new TitleScreen());
                } catch (Throwable throwable) {
                    Clarity.LOGGER.error("[Clarity] Could not leave the world", throwable);
                }
            }
        }
    }

    static void starting(Script script) {
        if (!script.scratch) {
            if (WATCHED.put(script.id, System.nanoTime()) == null) {
                remember();
            }
        }
    }

    static void clear() {
        WATCHED.clear();
        NEWS.clear();
        leave = false;
        remember();
    }

    private static Path file() {
        return ScriptManager.dir().resolve(".data").resolve(".starting.json");
    }

    private static void remember() {
        try {
            if (WATCHED.isEmpty()) {
                Files.deleteIfExists(file());
                return;
            }

            JsonArray jsonArray = new JsonArray();
            WATCHED.keySet().forEach(jsonArray::add);
            Files.createDirectories(file().getParent());
            Files.writeString(file(), jsonArray.toString());
        } catch (IOException iOException) {
        }
    }

    static Set<String> crashedLastTime() {
        HashSet<String> hashSet = new HashSet<>();

        try {
            if (Files.isRegularFile(file())) {
                for (JsonElement jsonElement :
                        JsonParser.parseString(Files.readString(file())).getAsJsonArray()) {
                    hashSet.add(jsonElement.getAsString());
                }
            }

            Files.deleteIfExists(file());
        } catch (Exception exception) {
        }

        return hashSet;
    }

    static void held(Script script) {
        script.crash("Left off because the game closed unexpectedly soon after it started. Turn it on to try again");
        NEWS.add(new String[] {script.header.name(), "Left off because the game crashed last time"});
    }

    private static void report(Minecraft minecraft, Throwable throwable) {
        if (reports < 5) {
            reports++;

            try {
                CrashReport crashReport =
                        throwable instanceof ReportedException reportedException
                                ? reportedException.getReport()
                                : new CrashReport("Stopped while Clarity scripts were running", throwable);
                Path path = minecraft.gameDirectory.toPath().resolve("crash-reports");
                String string = String.valueOf(Util.getFilenameFormattedDateTime());
                crashReport.saveToFile(
                        path.resolve("script-" + string + "-client.txt"), ReportType.CRASH);
            } catch (Throwable throwable1) {
            }
        }
    }

    private static boolean dropDelayed() throws Exception {
        Field field = BlockableEventLoop.class.getDeclaredField("delayedCrash");
        field.setAccessible(true);
        boolean bl = field.get(null) != null;
        if (bl) {
            field.set(null, null);
        }

        return bl;
    }

    private static void clean(Minecraft minecraft) {
        safe(() -> RenderSystem.getModelViewStack().clear());
        safe(
                () ->
                        ((AutoCloseable)
                                        field(
                                                minecraft.gameRenderer.featureRenderDispatcher(),
                                                "preparedFrame"))
                                .close());

        for (Object object :
                new Object[] {
                    field(minecraft.gameRenderer, "handAndScreenSubmitNodeStorage"),
                    field(minecraft.levelRenderer, "submitNodeStorage")
                }) {
            safe(
                    () -> {
                        SubmitNodeStorage submitNodeStorage = (SubmitNodeStorage) object;
                        submitNodeStorage.getSubmitsPerOrder().clear();
                        submitNodeStorage.drainPhases(featureRenderPhase -> {});
                    });
        }

        safe(
                () -> {
                    StagedVertexBuffer stagedVertexBuffer =
                            minecraft.gameRenderer.renderBuffers().stagedVertexBuffer();

                    for (String string : new String[] {"lastVertexBuilder", "lastBuildingDraw"}) {
                        Field field = StagedVertexBuffer.class.getDeclaredField(string);
                        field.setAccessible(true);
                        field.set(stagedVertexBuffer, null);
                    }

                    stagedVertexBuffer.endDraw();
                    ((ByteBufferBuilder) field(stagedVertexBuffer, "stagingBuffer")).discard();
                });
        safe(() -> MultiBufferSource.shared().drop());
        safe(
                () -> {
                    GpuDevice gpuDevice = RenderSystem.getDevice();
                    CommandEncoder commandEncoder = RenderSystem.getDevice().createCommandEncoder();

                    for (Object object1 :
                            new Object[] {
                                commandEncoder,
                                field(commandEncoder, "backend"),
                                field(gpuDevice, "backend")
                            }) {
                        if (object1 != null) {
                            for (Class class_ = object1.getClass();
                                    class_ != null;
                                    class_ = class_.getSuperclass()) {
                                for (Field field : class_.getDeclaredFields()) {
                                    if (field.getName().equals("isInRenderPass")) {
                                        field.setAccessible(true);
                                        field.setBoolean(object1, false);
                                    }
                                }
                            }
                        }
                    }
                });
        safe(
                () -> {
                    GpuSurface gpuSurface = (GpuSurface) field(minecraft, "windowSurface");
                    if (gpuSurface.isAcquired()) {
                        safe(
                                () ->
                                        gpuSurface.blitFromTexture(
                                                RenderSystem.getDevice().createCommandEncoder(),
                                                minecraft
                                                        .gameRenderer
                                                        .mainRenderTarget()
                                                        .getColorTextureView()));
                        safe(() -> RenderSystem.getDevice().createCommandEncoder().submit());
                        gpuSurface.present();
                    }
                });
    }

    private static Object field(Object object, String string) {
        try {
            Field field = object.getClass().getDeclaredField(string);
            field.setAccessible(true);
            return field.get(object);
        } catch (Throwable throwable) {
            return null;
        }
    }

    private static void safe(ScriptGuard.Step step) {
        try {
            step.run();
        } catch (Throwable throwable) {
        }
    }

    private interface Step {
        void run() throws Exception;
    }
}
