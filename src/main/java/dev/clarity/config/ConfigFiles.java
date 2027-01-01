package dev.clarity.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.File;
import java.lang.ProcessBuilder.Redirect;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.lwjgl.sdl.SDLDialog;
import org.lwjgl.sdl.SDL_DialogFileCallback;
import org.lwjgl.sdl.SDL_DialogFileFilter;
import org.lwjgl.sdl.SDL_DialogFileFilter.Buffer;
import org.lwjgl.system.MemoryUtil;

public final class ConfigFiles {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static final Path NO_DIALOG = Paths.get("__clarity_no_dialog__");
    private static final Set<SDL_DialogFileCallback> openDialogs = ConcurrentHashMap.newKeySet();

    private ConfigFiles() {}

    public static Path dir() {
        Path path = FabricLoader.getInstance().getGameDir().resolve("clarity").resolve("configs");

        try {
            Files.createDirectories(path);
        } catch (Exception exception) {
        }

        return path;
    }

    public static String fileName(String string) {
        String string1 = string == null ? "" : string.replaceAll("[^A-Za-z0-9_\\- ]", "_").trim();
        String string2 = String.valueOf(string1.isEmpty() ? "profile" : string1);
        return string2 + ".json";
    }

    public static Path export(String string, JsonObject jsonObject) throws Exception {
        JsonObject jsonObject1 = new JsonObject();
        jsonObject1.addProperty("name", string);
        JsonObject jsonObject2 = jsonObject.deepCopy();
        ConfigSchema.stripSecrets(jsonObject2);
        jsonObject1.add("data", jsonObject2);
        Path path = dir().resolve(fileName(string));
        Files.writeString(path, GSON.toJson(jsonObject1), StandardCharsets.UTF_8);
        return path;
    }

    public static List<Path> list() {
        ArrayList<Path> arrayList = new ArrayList<>();

        try (Stream<Path> stream = Files.list(dir())) {
            stream.filter(
                            path ->
                                    Files.isRegularFile(path)
                                            && path.getFileName()
                                                    .toString()
                                                    .toLowerCase(Locale.ROOT)
                                                    .endsWith(".json"))
                    .forEach(arrayList::add);
        } catch (Exception exception) {
        }

        arrayList.sort(
                (path, path1) -> {
                    try {
                        return Files.getLastModifiedTime(path1)
                                .compareTo(Files.getLastModifiedTime(path));
                    } catch (Exception exception1) {
                        return 0;
                    }
                });
        return arrayList;
    }

    public static ConfigFiles.Imported read(Path path) {
        JsonElement jsonElement;
        try {
            jsonElement = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8));
        } catch (Exception exception) {
            throw new IllegalArgumentException("Not a valid JSON file");
        }

        if (!jsonElement.isJsonObject()) {
            throw new IllegalArgumentException("Not a Clarity config");
        }

        JsonObject jsonObject = jsonElement.getAsJsonObject();
        String string = path.getFileName().toString().replaceAll("(?i)\\.json$", "");
        String string1 =
                jsonObject.has("name") && jsonObject.get("name").isJsonPrimitive()
                        ? jsonObject.get("name").getAsString().trim()
                        : string;
        if (string1.isEmpty()) {
            string1 = string;
        }

        if (jsonObject.has("binds") && !jsonObject.has("data")) {
            throw new IllegalArgumentException("That's a bind set file, not a profile");
        }

        JsonObject jsonObject1 =
                jsonObject.has("data") && jsonObject.get("data").isJsonObject()
                        ? jsonObject.getAsJsonObject("data").deepCopy()
                        : jsonObject.deepCopy();
        boolean bl = false;

        for (String string2 : jsonObject1.keySet()) {
            if (!string2.startsWith("__") && jsonObject1.get(string2).isJsonObject()) {
                bl = true;
                break;
            }
        }

        if (!bl) {
            throw new IllegalArgumentException("No module settings in that file");
        }

        LegacyConfigMigration.migrateChinaHat(jsonObject1, false);
        ConfigSchema.normalizeSnapshot(jsonObject1);
        return new ConfigFiles.Imported(string1, jsonObject1);
    }

    public static String uniqueName(Collection collection, String string) {
        if (!collection.contains(string)) {
            return string;
        }

        int i = 2;

        while (true) {
            String string3 = String.valueOf(i);
            String string2 = String.valueOf(string);
            String string1 = string2 + " (" + string3 + ")";
            if (!collection.contains(string1)) {
                return string1;
            }

            i++;
        }
    }

    public static void openFolder(Consumer<Boolean> consumer) {
        openFolder(dir(), consumer);
    }

    public static void reveal(Path path) {
        openFolder(path, boolean_ -> {});
    }

    public static void openFolder(Path path, Consumer<Boolean> consumer) {
        Path path1 = path.toAbsolutePath().normalize();
        String string = path1.toString();
        Thread thread =
                new Thread(
                        () -> {
                            boolean bl = false;

                            for (List<String> list : openers(string)) {
                                if (tryRun(list)) {
                                    bl = true;
                                    break;
                                }
                            }

                            boolean bl1 = bl;
                            Minecraft.getInstance().execute(() -> consumer.accept(bl1));
                        },
                        "clarity-open-folder");
        thread.setDaemon(true);
        thread.start();
    }

    public static void openUrl(String string) {
        Thread thread =
                new Thread(
                        () -> {
                            String string2 =
                                    System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
                            ArrayList<List<String>> arrayList = new ArrayList<>();
                            if (string2.contains("win")) {
                                arrayList.add(List.of("rundll32", "url.dll,FileProtocolHandler", string));
                            } else if (string2.contains("mac")) {
                                arrayList.add(List.of("open", string));
                            } else {
                                if (Files.exists(Paths.get("/.flatpak-info"))) {
                                    arrayList.add(List.of("flatpak-spawn", "--host", "xdg-open", string));
                                }

                                arrayList.add(List.of("xdg-open", string));
                                arrayList.add(List.of("gio", "open", string));
                                arrayList.add(List.of("kde-open", string));
                                arrayList.add(List.of("sensible-browser", string));
                                arrayList.add(List.of("x-www-browser", string));
                                arrayList.add(List.of("firefox", string));
                                arrayList.add(List.of("chromium", string));
                                arrayList.add(List.of("google-chrome", string));
                            }

                            for (List<String> list : arrayList) {
                                if (tryRun(list)) {
                                    return;
                                }
                            }
                        },
                        "clarity-open-url");
        thread.setDaemon(true);
        thread.start();
    }

    private static List<List<String>> openers(String string) {
        String string1 = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        ArrayList<List<String>> arrayList = new ArrayList<>();
        if (string1.contains("win")) {
            arrayList.add(List.of("explorer.exe", string));
            arrayList.add(List.of("cmd", "/c", "start", "", string));
        } else if (string1.contains("mac")) {
            arrayList.add(List.of("open", string));
        } else {
            String string2 = Paths.get(string).toUri().toString();
            if (Files.exists(Paths.get("/.flatpak-info"))) {
                arrayList.add(List.of("flatpak-spawn", "--host", "xdg-open", string));
            }

            arrayList.add(List.of("xdg-open", string));
            arrayList.add(List.of("gio", "open", string));
            arrayList.add(List.of("kde-open", string));
            arrayList.add(List.of("kde-open5", string));
            arrayList.add(List.of("exo-open", "--launch", "FileManager", string));
            arrayList.add(List.of("nautilus", string));
            arrayList.add(List.of("dolphin", string));
            arrayList.add(List.of("thunar", string));
            arrayList.add(List.of("nemo", string));
            arrayList.add(List.of("pcmanfm", string));
            String string4 = "dbus-send";
            String string5 = "--session";
            String string6 = "--print-reply";
            String string7 = "--dest=org.freedesktop.FileManager1";
            String string8 = "/org/freedesktop/FileManager1";
            String string9 = "org.freedesktop.FileManager1.ShowFolders";
            String string3 = String.valueOf(string2);
            arrayList.add(
                    List.of(
                            string4,
                            string5,
                            string6,
                            string7,
                            string8,
                            string9,
                            "array:string:" + string3,
                            "string:"));
        }

        return arrayList;
    }

    private static boolean tryRun(List<String> list) {
        try {
            Process process =
                    new ProcessBuilder(list)
                            .redirectOutput(Redirect.DISCARD)
                            .redirectError(Redirect.DISCARD)
                            .redirectInput(Redirect.PIPE)
                            .start();

            try {
                process.getOutputStream().close();
            } catch (Exception exception) {
            }

            return !process.waitFor(4L, TimeUnit.SECONDS)
                    ? true
                    : process.exitValue() == 0 || ((String) list.get(0)).equals("explorer.exe");
        } catch (Exception exception1) {
            return false;
        }
    }

    public static Path skinsDir() {
        Path path = FabricLoader.getInstance().getGameDir().resolve("clarity").resolve("skins");

        try {
            Files.createDirectories(path);
        } catch (Exception exception) {
        }

        return path;
    }

    public static boolean pickPng(String string, Consumer<Path> consumer) {
        return pick("PNG image (*.png)", "png", skinsDir(), consumer);
    }

    public static boolean pickFile(Consumer<Path> consumer) {
        return pick("Clarity config (*.json)", "json", dir(), consumer);
    }

    private static boolean pick(String string, String string1, Path path, Consumer<Path> consumer) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.execute(
                () -> {
                    ByteBuffer byteBuffer = MemoryUtil.memUTF8(string);
                    ByteBuffer byteBuffer1 = MemoryUtil.memUTF8(string1);
                    Buffer buffer = SDL_DialogFileFilter.calloc(1);
                    buffer.name(byteBuffer).pattern(byteBuffer1);
                    SDL_DialogFileCallback[] sDL_DialogFileCallbacks =
                            new SDL_DialogFileCallback[1];
                    sDL_DialogFileCallbacks[0] =
                            SDL_DialogFileCallback.create(
                                    (o, m, i) -> {
                                        Path path2 = null;
                                        boolean bl = m == 0L;

                                        try {
                                            long n = bl ? 0L : MemoryUtil.memGetAddress(m);
                                            String string7 = n == 0L ? null : MemoryUtil.memUTF8(n);
                                            if (string7 != null && !string7.isBlank()) {
                                                path2 = Paths.get(string7);
                                            }
                                        } catch (Throwable throwable) {
                                        }

                                        Path path3 = bl ? NO_DIALOG : path2;
                                        minecraft.schedule(
                                                () -> {
                                                    if (openDialogs.remove(
                                                            sDL_DialogFileCallbacks[0])) {
                                                        sDL_DialogFileCallbacks[0].free();
                                                        buffer.free();
                                                        MemoryUtil.memFree(byteBuffer);
                                                        MemoryUtil.memFree(byteBuffer1);
                                                    }

                                                    consumer.accept(path3);
                                                });
                                    });
                    openDialogs.add(sDL_DialogFileCallbacks[0]);
                    SDL_DialogFileCallback sDL_DialogFileCallback = sDL_DialogFileCallbacks[0];
                    long l = minecraft.getWindow().handle();
                    String string6 = String.valueOf(path.toAbsolutePath());
                    String string5 = String.valueOf(File.separator);
                    String string4 = String.valueOf(string6);
                    SDLDialog.SDL_ShowOpenFileDialog(
                            sDL_DialogFileCallback, 0L, l, buffer, string4 + string5, false);
                });
        return true;
    }

    public record Imported(String name, JsonObject snapshot) {}
}
