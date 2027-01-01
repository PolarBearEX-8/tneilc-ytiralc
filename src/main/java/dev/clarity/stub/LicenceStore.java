package dev.clarity.stub;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Base64;

public final class LicenceStore {
    private static final String FILE = "clarity/licence.dat";
    private static final byte[] MASK = mask();

    private LicenceStore() {}

    private static Path file(Path path) {
        return path.resolve("clarity/licence.dat");
    }

    public static LicenceStore.Creds load(Path path) {
        try {
            Path path1 = file(path);
            if (!Files.isRegularFile(path1)) {
                return null;
            }

            byte[] b = Base64.getDecoder().decode(Files.readString(path1).trim());
            String string = new String(xor(b), StandardCharsets.UTF_8);
            String string1 = field(string, "u");
            String string2 = field(string, "k");
            String string3 = field(string, "s");
            String string4 = field(string, "v");
            return string2 != null && !string2.isEmpty()
                    ? new LicenceStore.Creds(
                            string1 == null ? "" : string1,
                            string2,
                            string3 == null ? "" : string3,
                            "1".equals(string4))
                    : null;
        } catch (Throwable throwable) {
            return null;
        }
    }

    public static void save(Path path, String string, String string1, String string2, boolean bl) {
        try {
            Path path1 = file(path);
            Files.createDirectories(path1.getParent());
            String string8 = esc(string);
            String string9 = esc(string1);
            String string10 = esc(string2);
            String string7 = String.valueOf(bl ? "1" : "0");
            String string6 = String.valueOf(string10);
            String string5 = String.valueOf(string9);
            String string4 = String.valueOf(string8);
            String string3 =
                    "{\"u\":\"" + string4 + "\",\"k\":\"" + string5 + "\",\"s\":\"" + string6 + "\",\"v\":\""
                            + string7 + "\"}";
            byte[] b = xor(string3.getBytes(StandardCharsets.UTF_8));
            Files.writeString(path1, Base64.getEncoder().encodeToString(b));
        } catch (Throwable throwable) {
        }
    }

    public static void markValidated(Path path, boolean bl) {
        LicenceStore.Creds creds = load(path);
        if (creds != null) {
            save(path, creds.username(), creds.key(), creds.server(), bl);
        }
    }

    public static void clear(Path path) {
        try {
            Files.deleteIfExists(file(path));
        } catch (Throwable throwable) {
        }
    }

    private static byte[] mask() {
        try {
            return MessageDigest.getInstance("SHA-256")
                    .digest("clarity-licence-store-v1".getBytes(StandardCharsets.UTF_8));
        } catch (Exception exception) {
            return new byte[] {92, 26, 51, 126, 17, 66, 107, 9};
        }
    }

    private static byte[] xor(byte[] b) {
        byte[] c = new byte[b.length];

        for (int i = 0; i < b.length; i++) {
            c[i] = (byte) (b[i] ^ MASK[i % MASK.length]);
        }

        return c;
    }

    private static String esc(String string) {
        return string == null
                ? ""
                : string.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static String field(String string, String string1) {
        String string3 = String.valueOf(string1);
        String string2 = "\"" + string3 + "\":\"";
        int i = string.indexOf(string2);
        if (i < 0) {
            return null;
        }

        int j = i + string2.length();
        StringBuilder stringBuilder = new StringBuilder();

        for (int k = j; k < string.length(); k++) {
            char c = string.charAt(k);
            if (c == '\\' && k + 1 < string.length()) {
                stringBuilder.append(string.charAt(++k));
            } else {
                if (c == '"') {
                    break;
                }

                stringBuilder.append(c);
            }
        }

        return stringBuilder.toString();
    }

    public record Creds(String username, String key, String server, boolean validated) {}
}
