package need.clarity.agent;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;

public final class AgentStatus {
    private static volatile boolean loadedFlag = false;
    private static Path file;

    private AgentStatus() {}

    public static void init(String string) {
        file = null;
        if (string != null && !string.isBlank()) {
            try {
                file = Paths.get(string.trim());
            } catch (Exception exception) {
            }
        }
    }

    public static boolean alreadyLoaded() {
        return loadedFlag;
    }

    public static void markLoaded() {
        loadedFlag = true;
    }

    public static void clearLoaded() {
        loadedFlag = false;
    }

    public static void report(int i, String string) {
        write(i + "|" + string);
    }

    public static void done() {
        write("100|DONE");
    }

    public static void fail(String string) {
        write("-1|" + string);
    }

    public static String deviceSignature(String string) {
        Path path = file;
        if (path == null) {
            return "";
        }

        write("15|DEVICE:" + string);
        Path path1 = Paths.get(path + ".sig");
        long l = System.nanoTime() + 5000000000L;

        while (System.nanoTime() < l) {
            try {
                String string1 = Files.exists(path1) ? Files.readString(path1).trim() : "";
                if (string1.length() == 128) {
                    return string1;
                }

                Thread.sleep(20L);
            } catch (IOException iOException) {
            } catch (InterruptedException interruptedException) {
                Thread.currentThread().interrupt();
                break;
            }
        }

        return "";
    }

    private static void write(String string) {
        Path path = file;
        if (path != null) {
            try {
                Files.writeString(
                        path,
                        string.replace('\n', ' ') + "\n",
                        StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE,
                        StandardOpenOption.APPEND);
            } catch (IOException iOException) {
            }
        }
    }
}
