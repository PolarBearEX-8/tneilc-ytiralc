package need.clarity.lib.luau.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.function.Function;

public final class NativeLibraryLoader {
    private static volatile Function<String, InputStream> source =
            string -> NativeLibraryLoader.class.getResourceAsStream(string);
    private static boolean loaded;

    private NativeLibraryLoader() {}

    public static void source(Function<String, InputStream> function) {
        source = function;
    }

    public static String path() {
        String string = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String string1 = System.getProperty("os.arch", "").toLowerCase(Locale.ROOT);
        String string2 =
                string.contains("win") ? "windows" : (string.contains("mac") ? "macos" : "linux");
        String string3 =
                !string1.contains("aarch64") && !string1.contains("arm64") ? "x64" : "arm64";
        return "/need/clarity/lib/luau/native/"
                + string2
                + "/"
                + string3
                + "/"
                + System.mapLibraryName("luaujava");
    }

    public static synchronized void loadLibrary(String... string1) {
        if (!loaded) {
            String string = path();

            try (InputStream inputStream = (InputStream) source.apply(string)) {
                if (inputStream == null) {
                    throw new UnsatisfiedLinkError(
                            "Scripts are not supported on this system (" + string + ")");
                }

                Path path = Files.createTempDirectory("clarity-luau");
                Path path1 = path.resolve(System.mapLibraryName("luaujava"));
                Files.copy(inputStream, path1);
                path1.toFile().deleteOnExit();
                path.toFile().deleteOnExit();
                System.load(path1.toAbsolutePath().toString());
                loaded = true;
            } catch (IOException iOException) {
                throw new UnsatisfiedLinkError(
                        "Could not unpack the script engine: " + iOException.getMessage());
            }
        }
    }
}
