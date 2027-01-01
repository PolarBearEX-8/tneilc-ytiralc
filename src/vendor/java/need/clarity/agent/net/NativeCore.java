package need.clarity.agent.net;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.Locale;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public final class NativeCore {
    private static volatile boolean loaded = false;
    private static volatile String lastError = "not attempted";
    private static final int[] NSCR =
            new int[] {
                146, 114, 87, 217, 98, 164, 70, 231, 84, 68, 103, 24, 179, 132, 104, 68, 236, 114,
                170, 58, 164, 71, 64, 234, 111, 229, 133, 97, 243, 61, 79, 158
            };

    private NativeCore() {}

    public static String lastError() {
        return lastError;
    }

    public static synchronized boolean load() {
        return loaded ? true : loadImpl();
    }

    private static boolean loadImpl() {
        String string = "?";

        try {
            String string1 = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
            String string2 = System.getProperty("os.arch", "").toLowerCase(Locale.ROOT);
            String string3 =
                    string1.contains("win")
                            ? "windows"
                            : (string1.contains("mac") ? "macos" : "linux");
            String string4 =
                    !string2.contains("aarch64") && !string2.contains("arm64") ? "x64" : "arm64";
            String string5 =
                    string3.equals("windows") ? "dll" : (string3.equals("macos") ? "dylib" : "so");
            string = "/dev/clarity/native/" + string3 + "/" + string4 + "/clarity_core." + string5;
            InputStream inputStream = NativeCore.class.getResourceAsStream(string);
            if (inputStream == null) {
                lastError = "resource missing: " + string;
                return false;
            }

            byte[] b;
            try (inputStream) {
                b = inputStream.readAllBytes();
            }

            for (File file :
                    new File[] {
                        new File(System.getProperty("java.io.tmpdir", "/tmp")),
                        new File(System.getProperty("user.home", "."), ".clarity"),
                        new File(".")
                    }) {
                try {
                    file.mkdirs();
                    File file1 = File.createTempFile("claritycore", "." + string5, file);
                    file1.deleteOnExit();

                    try (FileOutputStream fileOutputStream = new FileOutputStream(file1)) {
                        fileOutputStream.write(b);
                    }

                    System.load(file1.getAbsolutePath());
                    loaded = true;
                    return true;
                } catch (Throwable throwable2) {
                    lastError =
                            "load from "
                                    + file
                                    + " failed: "
                                    + throwable2.getClass().getSimpleName()
                                    + ": "
                                    + throwable2.getMessage();
                }
            }

            return false;
        } catch (Throwable throwable3) {
            lastError =
                    "extract "
                            + string
                            + " failed: "
                            + throwable3.getClass().getSimpleName()
                            + ": "
                            + throwable3.getMessage();
            return false;
        }
    }

    public static String platform() {
        String string = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String string1 = System.getProperty("os.arch", "").toLowerCase(Locale.ROOT);
        String string2 =
                string.contains("win") ? "windows" : (string.contains("mac") ? "macos" : "linux");
        String string3 =
                !string1.contains("aarch64") && !string1.contains("arm64") ? "x64" : "arm64";
        return string2 + "-" + string3;
    }

    public static native byte[] derive(byte[] b);

    public static native int status();

    public static native byte[] handshake(byte[] b);

    public static native int sessionReady();

    public static byte[] deriveKey(byte[] b) {
        return load() ? derive(b) : deriveFallback(b);
    }

    public static byte[] deriveFallback(byte[] b) {
        try {
            byte[] c = MessageDigest.getInstance("SHA-256").digest(readSoBytes());
            int i = tamperBits();
            byte[] d = new byte[32];

            for (int j = 0; j < 32; j++) {
                d[j] =
                        (byte)
                                ((NSCR[j]
                                                ^ j * 59 + 29 & 0xFF
                                                ^ c[j] & 0xFF
                                                ^ i * 158 + j * 107 & 0xFF)
                                        & 0xFF);
            }

            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(d, "HmacSHA256"));
            return mac.doFinal(b);
        } catch (Exception exception) {
            throw new IllegalStateException("fold fallback failed", exception);
        }
    }

    private static int tamperBits() {
        int b = 0;

        try {
            for (String string : ManagementFactory.getRuntimeMXBean().getInputArguments()) {
                String string1 = string.toLowerCase(Locale.ROOT);
                if (string1.contains("jdwp")) {
                    b |= 1;
                }

                if (string1.contains("-agentlib") || string1.contains("-agentpath")) {
                    b |= 2;
                }

                if (string1.startsWith("-javaagent")) {
                    b |= 4;
                }

                if (string1.contains("-xdebug")) {
                    b |= 8;
                }
            }
        } catch (Throwable throwable2) {
        }

        try {
            if (System.getenv("LD_PRELOAD") != null) {
                b |= 16;
            }

            for (String string2 :
                    new String[] {"JAVA_TOOL_OPTIONS", "_JAVA_OPTIONS", "JDK_JAVA_OPTIONS"}) {
                String string3 = System.getenv(string2);
                if (string3 != null) {
                    String string4 = string3.toLowerCase(Locale.ROOT);
                    if (string4.contains("jdwp")
                            || string4.contains("javaagent")
                            || string4.contains("agentlib")) {
                        b |= 32;
                    }
                }
            }
        } catch (Throwable throwable1) {
        }

        try {
            File file = new File("/proc/self/status");
            if (file.canRead()) {
                for (String string5 : Files.readAllLines(file.toPath())) {
                    if (string5.startsWith("TracerPid:")) {
                        if (!string5.substring(10).trim().equals("0")) {
                            b |= 1;
                        }
                        break;
                    }
                }
            }
        } catch (Throwable throwable) {
        }

        return b;
    }

    private static byte[] readSoBytes() throws Exception {
        String string = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String string1 = System.getProperty("os.arch", "").toLowerCase(Locale.ROOT);
        String string2 =
                string.contains("win") ? "windows" : (string.contains("mac") ? "macos" : "linux");
        String string3 =
                !string1.contains("aarch64") && !string1.contains("arm64") ? "x64" : "arm64";
        String string4 =
                string2.equals("windows") ? "dll" : (string2.equals("macos") ? "dylib" : "so");

        try (InputStream inputStream =
                NativeCore.class.getResourceAsStream(
                        "/dev/clarity/native/"
                                + string2
                                + "/"
                                + string3
                                + "/clarity_core."
                                + string4)) {
            if (inputStream == null) {
                throw new IllegalStateException("native resource missing");
            } else {
                return inputStream.readAllBytes();
            }
        }
    }
}
