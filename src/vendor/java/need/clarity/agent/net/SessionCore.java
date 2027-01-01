package need.clarity.agent.net;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;

public final class SessionCore {
    private static final String PROTO = "CLR1hello";
    private static final String DEVICE = "CLR1device";
    private static final String SUITE = "x25519-hkdf-sha256";
    private static final String SEAL_HDR = "X-Device-Seal";
    private static final String PATH = "/v3/handshake";

    private SessionCore() {}

    public static boolean open(String string, String string1, String ignoredHardwareId) {
        try {
            String string6 = String.valueOf(string1 == null ? "" : string1);
            byte[] b = ("CLR1hello:x25519-hkdf-sha256:" + string6).getBytes(StandardCharsets.UTF_8);

            byte[] c;
            try {
                c = NativeCore.handshake(b);
                if (NativeCore.sessionReady() == 0) {
                    c = fold(b);
                }
            } catch (Throwable throwable) {
                c = fold(b);
            }

            String string3 = hex(c);
            String string12 = esc(string1);
            String string9 = String.valueOf(string3);
            String string7 = String.valueOf(string12);
            String string4 =
                    "{\"t\":\"req\",\"proto\":\"CLR1hello\",\"suite\":\"x25519-hkdf-sha256\",\"key\":\"" + string7 + "\",\"seal\":\"" + string9 + "\",\"build\":\"CLR1device\"}";
            String string5 =
                    string.replaceFirst("^wss://", "https://").replaceFirst("^ws://", "http://");
            if (string5.endsWith("/load")) {
                string5 = string5.substring(0, string5.length() - 5);
            }

            String string10 = String.valueOf(string5);
            HttpURLConnection httpURLConnection =
                    (HttpURLConnection) URI.create(string10 + "/v3/handshake").toURL().openConnection();
            httpURLConnection.setConnectTimeout(6000);
            httpURLConnection.setReadTimeout(6000);
            httpURLConnection.setRequestMethod("POST");
            httpURLConnection.setDoOutput(true);
            httpURLConnection.setRequestProperty("Content-Type", "application/json");
            httpURLConnection.setRequestProperty("X-Device-Seal", string3);
            String string13 = "Authorization";
            String string11 = String.valueOf(string3);
            httpURLConnection.setRequestProperty(string13, "Bearer " + string11);

            try (OutputStream outputStream = httpURLConnection.getOutputStream()) {
                outputStream.write(string4.getBytes(StandardCharsets.UTF_8));
            }

            int i = httpURLConnection.getResponseCode();
            httpURLConnection.disconnect();
            return i == 200;
        } catch (Throwable throwable2) {
            return false;
        }
    }

    private static byte[] fold(byte[] b) {
        try {
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
            messageDigest.update("CLR1hello".getBytes(StandardCharsets.UTF_8));
            messageDigest.update("CLR1device".getBytes(StandardCharsets.UTF_8));
            return messageDigest.digest(b);
        } catch (Throwable throwable) {
            return new byte[32];
        }
    }

    private static String hex(byte[] b) {
        StringBuilder stringBuilder = new StringBuilder(b.length * 2);

        for (byte c : b) {
            stringBuilder.append(String.format(Locale.ROOT, "%02x", c & 255));
        }

        return stringBuilder.toString();
    }

    private static String esc(String string) {
        return string == null
                ? ""
                : string.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
