package need.clarity.agent.net;

import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.X509EncodedKeySpec;

public final class ServerKey {
    public static final String ROOT_HEX = "562307301ae1e84d8afa35bf92185dc202410affa81df324e85c9183b3da6a1d";
    public static final String HANDSHAKE_HEX = "6c48c877e8f5311f8915ec74b811662c662658f7a97dc48a057fac9706124f3c";
    public static final String RELEASE_HEX = "22110870e0363bc6ca1ee230431c868fba2608c549d1163d4d4f0007ae040660";
    private static final byte[] ED25519_SPKI_PREFIX = hexBytes("302a300506032b6570032100");

    public static boolean rootConfigured() {
        return "562307301ae1e84d8afa35bf92185dc202410affa81df324e85c9183b3da6a1d" != null && !"562307301ae1e84d8afa35bf92185dc202410affa81df324e85c9183b3da6a1d".startsWith("REPLACE") && "562307301ae1e84d8afa35bf92185dc202410affa81df324e85c9183b3da6a1d".length() == 64;
    }

    private ServerKey() {}

    public static PublicKey ed25519(String string) {
        byte[] b = hexBytes(string);
        if (b.length != 32) {
            String string1 = String.valueOf(b.length);
            throw new IllegalArgumentException("expected 32-byte Ed25519 key, got " + string1);
        }

        byte[] c = new byte[ED25519_SPKI_PREFIX.length + 32];
        System.arraycopy(ED25519_SPKI_PREFIX, 0, c, 0, ED25519_SPKI_PREFIX.length);
        System.arraycopy(b, 0, c, ED25519_SPKI_PREFIX.length, 32);

        try {
            return KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(c));
        } catch (Exception exception) {
            throw new RuntimeException("Failed to decode Ed25519 key", exception);
        }
    }

    public static byte[] hexBytes(String string) {
        int i = string.length();
        if ((i & 1) != 0) {
            throw new IllegalArgumentException("odd hex length");
        }

        byte[] b = new byte[i / 2];

        for (int j = 0; j < b.length; j++) {
            int k = Character.digit(string.charAt(j * 2), 16);
            int l = Character.digit(string.charAt(j * 2 + 1), 16);
            if (k < 0 || l < 0) {
                throw new IllegalArgumentException("non-hex char");
            }

            b[j] = (byte) (k << 4 | l);
        }

        return b;
    }

    public static String hexString(byte[] b) {
        StringBuilder stringBuilder = new StringBuilder(b.length * 2);

        for (byte c : b) {
            stringBuilder.append(String.format("%02x", c & 255));
        }

        return stringBuilder.toString();
    }
}
