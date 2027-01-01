package need.clarity.agent.loader;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

public final class NativeInjector {
    private NativeInjector() {}

    static String platform() {
        String string = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String string1 = System.getProperty("os.arch", "").toLowerCase(Locale.ROOT);
        String string2 =
                string.contains("win")
                        ? "windows"
                        : (!string.contains("mac") && !string.contains("darwin")
                                ? "linux"
                                : "macos");
        String string3 =
                !string1.contains("aarch64") && !string1.contains("arm64") ? "x64" : "arm64";
        String string5 = String.valueOf(string3);
        String string4 = String.valueOf(string2);
        return string4 + "-" + string5;
    }

    static boolean windows() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    }

    public static NativeInjector.Tools extract() {
        String string = platform();
        if (string.startsWith("macos")) {
            return null;
        }

        String string1 = windows() ? "clarity-inject.exe" : "clarity-inject";
        String string2 = windows() ? "clarityinject.dll" : "libclarityinject.so";

        try {
            Path path = Files.createTempDirectory("clr-ni-");
            path.toFile().deleteOnExit();
            String string4 = String.valueOf(string1);
            String string3 = String.valueOf(string);
            Path path1 = copyRes("/dev/clarity/inject/" + string3 + "/" + string4, path.resolve(string1));
            String string6 = String.valueOf(string2);
            String string5 = String.valueOf(string);
            Path path2 = copyRes("/dev/clarity/inject/" + string5 + "/" + string6, path.resolve(string2));
            if (path1 != null && path2 != null) {
                if (!windows()) {
                    path1.toFile().setExecutable(true, true);
                }

                return new NativeInjector.Tools(path1, path2);
            } else {
                return null;
            }
        } catch (Exception exception) {
            return null;
        }
    }

    private static Path copyRes(String string, Path path) {
        try (InputStream inputStream = NativeInjector.class.getResourceAsStream(string)) {
            if (inputStream == null) {
                return null;
            }

            Files.copy(inputStream, path);
            path.toFile().deleteOnExit();
            return path;
        } catch (Exception exception) {
            return null;
        }
    }

    public static int inject(NativeInjector.Tools tools, String string, String string1)
            throws Exception {
        Process process =
                new ProcessBuilder(
                                tools.injector.toString(), string, tools.stub.toString(), string1)
                        .redirectErrorStream(true)
                        .start();
        process.getOutputStream().close();
        if (!process.waitFor(30L, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            throw new IllegalStateException("injector timed out");
        }

        int i = process.exitValue();
        byte[] b = process.getInputStream().readAllBytes();
        if (i != 0) {
            String string2 = new String(b).trim();
            String string4;
            if (string2.isEmpty()) {
                String string3 = String.valueOf(i);
                string4 = "exit " + string3;
            } else {
                string4 = string2;
            }

            IllegalStateException illegalStateException = new IllegalStateException(string4);
            throw illegalStateException;
        } else {
            return i;
        }
    }

    public static final class Tools {
        final Path injector;
        final Path stub;

        Tools(Path path, Path path1) {
            this.injector = path;
            this.stub = path1;
        }
    }
}
