package need.clarity.agent.net;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

final class StageSignature {
    private static final byte[] ZEROS = new byte[32];

    private StageSignature() {}

    static boolean matches(byte[] b, String string, String string1, String string2)
            throws Exception {
        if (string == null) {
            return false;
        } else if (ServerKey.hexString(MessageDigest.getInstance("SHA-256").digest(b))
                .equals(string)) {
            return true;
        } else if (string1 != null && !string1.isEmpty() && string2 != null) {
            String string3 = masked(b, string1);
            return string3 != null && string3.equals(string2);
        } else {
            return false;
        }
    }

    private static String masked(byte[] b, String string) throws Exception {
        MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
        int i = 0;

        for (String string1 : string.split(";")) {
            int j = string1.indexOf(43);
            if (j < 1) {
                return null;
            }

            int k;
            int l;
            try {
                k = Integer.parseInt(string1.substring(0, j));
                l = Integer.parseInt(string1.substring(j + 1));
            } catch (NumberFormatException numberFormatException) {
                return null;
            }

            if (l != 4 && l != 32 || k < i || k > b.length - l) {
                return null;
            }

            messageDigest.update(b, i, k - i);
            messageDigest.update(ZEROS, 0, l);
            i = k + l;
        }

        messageDigest.update(b, i, b.length - i);
        return ServerKey.hexString(messageDigest.digest());
    }
}
