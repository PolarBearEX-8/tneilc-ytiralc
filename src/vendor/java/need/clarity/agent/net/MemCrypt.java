package need.clarity.agent.net;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public final class MemCrypt {
    private MemCrypt() {}

    public static byte[] transform(byte[] b, byte[] c, String string) {
        try {
            byte[] d = NativeCore.deriveKey(c);
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
            byte[] e =
                    Arrays.copyOf(
                            messageDigest.digest(string.getBytes(StandardCharsets.UTF_8)), 16);
            Cipher cipher = Cipher.getInstance("AES/CTR/NoPadding");
            cipher.init(
                    1, new SecretKeySpec(Arrays.copyOf(d, 16), "AES"), new IvParameterSpec(e));
            byte[] f = cipher.doFinal(b);
            Arrays.fill(d, (byte) 0);
            return f;
        } catch (Exception exception) {
            throw new IllegalStateException(exception);
        }
    }
}
