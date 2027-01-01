package need.clarity.agent.loader;

import java.net.NetworkInterface;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

public final class Hwid {
    private static final Set<String> HW_JUNK =
            Set.of(
                    "",
                    lOlIIlI0(),
                    IOOIII(),
                    OIlII1(),
                    O0l1Il(),
                    O1l0OO0O(),
                    III10I1(),
                    lO100(),
                    IlI1Oll0(),
                    IlOO0IO(),
                    IOI1OO(),
                    I00O1OOO(),
                    OIl0ll(),
                    I00O1(),
                    IIl01(),
                    l0l1OIlO(),
                    I0011I0O());

    private Hwid() {}

    public static String compute() {
        TreeSet<String> treeSet = new TreeSet<>();

        try {
            for (NetworkInterface networkInterface :
                    Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!networkInterface.isLoopback()
                        && !networkInterface.isVirtual()
                        && networkInterface.isUp()) {
                    byte[] b = networkInterface.getHardwareAddress();
                    if (b != null && b.length == 6) {
                        StringBuilder stringBuilder = new StringBuilder();

                        for (byte c : b) {
                            stringBuilder.append(String.format(I1OOlOI(), c & 255));
                        }

                        String string5 = stringBuilder.toString();
                        if (!string5.equals(O1O00())) {
                            String string = String.valueOf(string5);
                            treeSet.add(lI0OI1II() + string);
                        }
                    }
                }
            }
        } catch (Exception exception2) {
        }

        String string1 = System.getProperty(O00OlOI1(), "").toLowerCase(Locale.ROOT);

        try {
            if (string1.contains(l1lO01l())) {
                addPart(treeSet, I00l01l(), regMachineGuid());
                addPart(treeSet, O1llOI(), winUuid());
                addPart(treeSet, I01l0(), wmicValue(II1ll(), lI1IlO00()));
                addPart(treeSet, O0II0I(), wmicValue(Il0Il(), lI1IlO00()));
                addPart(treeSet, O01l111O(), wmicValue(O01l111O(), Il101IO()));
            } else if (!string1.contains(IOll0()) && !string1.contains(Ol00101())) {
                String string3 = readFile(lIlII());
                if (string3 == null) {
                    string3 = readFile(OO10l11());
                }

                addPart(treeSet, I10l0(), string3);
                addPart(treeSet, O1llOI(), readFile(llOOlO()));
                addPart(treeSet, I01l0(), readFile(lO0Ol00l()));
                addPart(treeSet, OIl01(), readFile(Il0Ol01()));
                addPart(treeSet, O0II0I(), firstDiskSerialLinux());
            } else {
                String string2 = run(2500L, l100l(), I0IIO(), OO0Il(), lI101lO());
                addPart(treeSet, O1llOI(), extractQuoted(string2, III01OO0()));
                addPart(treeSet, lI0lO1l(), extractQuoted(string2, O0I1OlOI()));
            }
        } catch (Exception exception1) {
        }

        try {
            MessageDigest messageDigest = MessageDigest.getInstance(lO0I0());
            if (treeSet.isEmpty()) {
                messageDigest.update(I01OOII().getBytes(StandardCharsets.UTF_8));
            }

            for (String string4 : treeSet) {
                messageDigest.update(string4.getBytes(StandardCharsets.UTF_8));
            }

            StringBuilder stringBuilder1 = new StringBuilder();

            for (byte d : messageDigest.digest()) {
                stringBuilder1.append(String.format(I1OOlOI(), d & 255));
            }

            return stringBuilder1.toString();
        } catch (Exception exception) {
            return OIl0ll();
        }
    }

    private static void addPart(Set<String> set, String string, String string1) {
        if (string1 != null) {
            String string2 = string1.trim().toLowerCase(Locale.ROOT);
            if (string2.length() >= 4 && !HW_JUNK.contains(string2)) {
                String string4 = String.valueOf(string2);
                String string3 = String.valueOf(string);
                set.add(string3 + l0llll1I() + string4);
            }
        }
    }

    private static String readFile(String string) {
        try {
            Path path = Path.of(string);
            if (!Files.isReadable(path)) {
                return null;
            }

            String string1 = Files.readString(path).trim();
            return string1.isEmpty() ? null : string1;
        } catch (Exception exception) {
            return null;
        }
    }

    private static String firstDiskSerialLinux() {
        for (String string : new String[] {OO0l01(), IOl0OO(), IIIlI(), IIO0I()}) {
            String string2 = String.valueOf(string);
            String string1 = readFile(lOl1O11I() + string2 + IlOI0());
            if (string1 != null) {
                return string1;
            }
        }

        return null;
    }

    private static String regMachineGuid() {
        String string = run(3000L, lO0OI(), l00IOO(), l100Il(), llOl0l(), IO1I110l());
        if (string == null) {
            return null;
        }

        for (String string1 : string.split(O1l11llO())) {
            int i = string1.toLowerCase(Locale.ROOT).indexOf(I01101O());
            if (i >= 0) {
                return string1.substring(i + 6).trim();
            }
        }

        return null;
    }

    private static String winUuid() {
        String string = wmicValue(I00OO(), lO00Il());
        return string != null
                ? string
                : run(4000L, lI1lIl(), OO0II1I0(), llIII1I(), IOO1lIOO(), lO11O());
    }

    private static String wmicValue(String string, String string1) {
        String string2 = run(3000L, ll01111(), string, II1l1OI(), string1, O11lIlIO());
        if (string2 == null) {
            return null;
        }

        for (String string3 : string2.split(O1l11llO())) {
            int i = string3.indexOf(61);
            if (i > 0 && string3.substring(0, i).trim().equalsIgnoreCase(string1)) {
                String string4 = string3.substring(i + 1).trim();
                if (!string4.isEmpty()) {
                    return string4;
                }
            }
        }

        return null;
    }

    private static String extractQuoted(String string, String string1) {
        if (string == null) {
            return null;
        }

        int i = string.indexOf(string1);
        if (i < 0) {
            return null;
        }

        int j = string.indexOf(34, i + string1.length());
        if (j < 0) {
            return null;
        }

        int k = string.indexOf(34, j + 1);
        return k < 0 ? null : string.substring(j + 1, k);
    }

    private static String run(long l, String... strings) {
        Process process = null;

        try {
            process = new ProcessBuilder(strings).redirectErrorStream(true).start();
            process.getOutputStream().close();
            Process process1 = process;
            CompletableFuture<byte[]> completableFuture =
                    CompletableFuture.supplyAsync(
                            () -> {
                                try {
                                    return process1.getInputStream().readAllBytes();
                                } catch (Exception exception1) {
                                    return new byte[0];
                                }
                            });
            if (!process.waitFor(l, TimeUnit.MILLISECONDS)) {
                process.destroyForcibly();
                return null;
            } else {
                return new String(
                        (byte[]) completableFuture.get(500L, TimeUnit.MILLISECONDS),
                        StandardCharsets.UTF_8);
            }
        } catch (Exception exception) {
            if (process != null) {
                process.destroyForcibly();
            }

            return null;
        }
    }

    private static String I1OOlOI() {
        byte[] b = new byte[] {-20, -13, -20, -91};
        int i = -75791160;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String O1O00() {
        byte[] b = new byte[] {-14, -33, 89, 112, 14, -66, -123, 103, -10, -44, -75, -34};
        int i = -285746783;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String lI0OI1II() {
        byte[] b = new byte[] {-9, -90, 20, -47};
        int i = 2049313132;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String O00OlOI1() {
        byte[] b = new byte[] {-81, 30, -47, 69, -4, -7, -96};
        int i = -1595952595;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String l1lO01l() {
        byte[] b = new byte[] {-92, -122, 5};
        int i = 1402169798;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String I00l01l() {
        byte[] b = new byte[] {49, 92, 34, -104, -90};
        int i = 161230503;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String O1llOI() {
        byte[] b = new byte[] {-90, -94, -38, 48, 50, -101};
        int i = -731098538;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String I01l0() {
        byte[] b = new byte[] {-16, -1, 108, 61, 125};
        int i = -1433905625;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String II1ll() {
        byte[] b = new byte[] {-126, 93, 114, 86, 108, 93, 57, 36, -77};
        int i = 1331946339;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String lI1IlO00() {
        byte[] b = new byte[] {-8, -87, 97, -98, 83, -10, -12, -18, 87, 89, -84, 11};
        int i = -2091573112;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String O0II0I() {
        byte[] b = new byte[] {37, 47, 61, 91};
        int i = 727039869;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String Il0Il() {
        byte[] b = new byte[] {-73, -114, -51, 104, 5, -92, 22, 21, 91};
        int i = 1576435212;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String O01l111O() {
        byte[] b = new byte[] {28, 75, -87};
        int i = 1859028702;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String Il101IO() {
        byte[] b = new byte[] {-123, 85, 82, -85, -79, 123, 114, 49, -94, 2, 125};
        int i = -880204520;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String IOll0() {
        byte[] b = new byte[] {-21, 118, 59};
        int i = -1541485566;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String Ol00101() {
        byte[] b = new byte[] {-84, 76, 5, 22, 110, -75};
        int i = -1070793839;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String l100l() {
        byte[] b =
                new byte[] {
                    -122, -66, -103, 8, -115, -106, -31, -107, 93, -49, 22, 62, 104, 124, -34
                };
        int i = 187499822;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String I0IIO() {
        byte[] b = new byte[] {127, 49, -55, -45};
        int i = -588558756;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String OO0Il() {
        byte[] b = new byte[] {55, -70};
        int i = -1165006270;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String lI101lO() {
        byte[] b =
                new byte[] {
                    -33, 116, -92, -13, -44, 111, -105, -24, -60, 4, 100, -36, 98, -67, -93, -83,
                    42, 84, 89, 117, -127, -120
                };
        int i = 1824891546;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String III01OO0() {
        byte[] b = new byte[] {-43, 84, 88, -1, -7, -22, -29, 53, -16, -93, -111, 106, -5, 77};
        int i = -1342265008;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String lI0lO1l() {
        byte[] b = new byte[] {67, 114, 75, -105, 5, 32};
        int i = 1261633859;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String O0I1OlOI() {
        byte[] b =
                new byte[] {
                    -120, -45, -97, 10, 55, 23, -8, 24, 104, -108, -109, 105, 84, -77, 21, 51, -12,
                    -115, -81, 5, -124, 3
                };
        int i = 1559008552;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String lIlII() {
        byte[] b = new byte[] {29, -111, 7, 35, -93, 75, -95, -79, 4, -85, -95, -15, 113, 0, 99};
        int i = -2066520845;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String OO10l11() {
        byte[] b =
                new byte[] {
                    -78, 118, 76, 78, -25, -12, -39, -41, -55, 43, -121, 20, 74, -26, 29, -36, -19,
                    -63, -23, -35, -63, -93, -107, -75
                };
        int i = -567464556;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String I10l0() {
        byte[] b = new byte[] {0, 15, -18};
        int i = -1775546537;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String llOOlO() {
        byte[] b =
                new byte[] {
                    77, -64, -32, 111, 78, -46, -8, -46, 45, 97, 43, -118, -63, 38, -32, -56, -8,
                    42, -112, 122, -38, -77, -42, 15, 18, -125, -117, 60, 46, -31
                };
        int i = -1920005859;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String lO0Ol00l() {
        byte[] b =
                new byte[] {
                    -57, 45, -14, -39, -73, -77, 8, 94, 39, -12, 1, 32, -60, 47, 124, 122, -22, 122,
                    -77, 95, -71, 94, -111, -14, 68, -13, -3, 115, -54, 50
                };
        int i = -764484831;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String OIl01() {
        byte[] b = new byte[] {30, -112, 119, -1};
        int i = 746358652;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String Il0Ol01() {
        byte[] b =
                new byte[] {
                    19, 117, 76, -72, -4, 76, 7, -39, 12, -106, 123, 20, -17, 89, -115, 36, -3, -42,
                    -46, 37, -11, -93, -44, 34, -41, -86, -90, -72, -49, 5, -87, 122
                };
        int i = 1485339160;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String lO0I0() {
        byte[] b = new byte[] {15, 108, -78, 121, -111, -78, 74};
        int i = 879095263;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String I01OOII() {
        byte[] b = new byte[] {107, -48, 122, -99, -22};
        int i = 2073596709;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String OIl0ll() {
        byte[] b = new byte[] {27, -121, -69, 124, -44, 12, 48};
        int i = -1060651757;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String l0llll1I() {
        byte[] b = new byte[] {117};
        int i = -1963305462;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String OO0l01() {
        byte[] b = new byte[] {5, 28, 112, 1, -84, -76, -121};
        int i = 798363101;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String IOl0OO() {
        byte[] b = new byte[] {44, 5, -23};
        int i = 1442730445;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String IIIlI() {
        byte[] b = new byte[] {10, -56, 52};
        int i = -116980497;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String IIO0I() {
        byte[] b = new byte[] {30, -50, -16, -67, -15, 67, -24};
        int i = 800439855;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String lOl1O11I() {
        byte[] b =
                new byte[] {
                    -15, -45, 65, 19, -36, 59, -58, 37, -102, -93, 42, -5, -45, 42, -118, -76, -20
                };
        int i = 1575723097;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String IlOI0() {
        byte[] b = new byte[] {-42, 80, -67, -121, -4, -104, -91, -105, -73, -2, 107, -72, -43, 7};
        int i = 1146957586;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String lO0OI() {
        byte[] b = new byte[] {110, -125, -108};
        int i = -1127982961;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String l00IOO() {
        byte[] b = new byte[] {50, 19, -3, 113, 116};
        int i = 1060638141;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String l100Il() {
        byte[] b =
                new byte[] {
                    -17, 35, -13, 49, 88, 111, -89, -37, -58, -27, -62, -53, -9, -45, 0, -65, -12,
                    -24, -109, -8, -100, 62, -36, -26, 95, 49, -55, -47, -52, -17, 79, -55, -128,
                    105, -45, 73
                };
        int i = -1238959304;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String llOl0l() {
        byte[] b = new byte[] {-40, -2};
        int i = -1563208948;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String IO1I110l() {
        byte[] b = new byte[] {-81, -29, 41, 40, -128, 103, -4, -41, 78, 81, -31};
        int i = 432709279;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String O1l11llO() {
        byte[] b = new byte[] {49, 87};
        int i = 427175282;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String I01101O() {
        byte[] b = new byte[] {114, 91, -43, 110, -96, -121};
        int i = 1158426191;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String I00OO() {
        byte[] b = new byte[] {95, 47, -29, -48, -76, -30, 126, 11, -100};
        int i = -752940619;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String lO00Il() {
        byte[] b = new byte[] {-65, -28, -33, -97};
        int i = 506014573;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String lI1lIl() {
        byte[] b = new byte[] {-94, -42, 88, -67, -3, -122, -92, -75, -28, -52};
        int i = -1823050445;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String OO0II1I0() {
        byte[] b = new byte[] {28, -4, 109, -94, -124, 50, -38, 33, -61, -52};
        int i = 1885147288;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String llIII1I() {
        byte[] b = new byte[] {-46, 61, -38, 38, 51, 86, -51, -104, 82, -35, -61, 22, -24, -9, 34};
        int i = -82957362;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String IOO1lIOO() {
        byte[] b = new byte[] {-61, 54, -47, -56, -3, 108, 19, 40};
        int i = 1498226200;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String lO11O() {
        byte[] b =
                new byte[] {
                    96, 87, 55, 101, -68, -67, 122, -66, -102, 46, 97, -118, 10, 127, -83, -18, -11,
                    116, -5, 95, 83, 97, -119, 34, 34, -119, 95, -53, 8, 80, -63, 66, -22, -118,
                    -85, -96, -49, -65, 116, -77, 48, 105, 83, 30, -89, -82, -36, -34, -45, 21
                };
        int i = -1828079320;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String ll01111() {
        byte[] b = new byte[] {91, -82, -54, 108};
        int i = -1935313463;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String II1l1OI() {
        byte[] b = new byte[] {-76, 3, 118};
        int i = 1954984913;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String O11lIlIO() {
        byte[] b = new byte[] {29, 7, -27, -23, -77, -91};
        int i = 1803155108;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String lOlIIlI0() {
        byte[] b = new byte[] {70};
        int i = 1942594850;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String IOOIII() {
        byte[] b = new byte[] {-127, -43, -102, 77};
        int i = -1307116969;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String OIlII1() {
        byte[] b = new byte[] {42, -118, -98, 118};
        int i = 1878543794;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String O0l1Il() {
        byte[] b = new byte[] {125, 95, 117, 54, 23, 62, 55, 85, -95, -112, 89, 17, 38, 62};
        int i = -1963974207;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String O1l0OO0O() {
        byte[] b =
                new byte[] {
                    -19, -104, -16, 24, 91, -96, 29, 121, -5, -65, 25, -4, 103, -54, 31, 99, 69, 0,
                    -26, 127
                };
        int i = -2106587521;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String III10I1() {
        byte[] b =
                new byte[] {
                    -95, 58, -43, 24, -39, -30, -50, -50, 52, 76, 65, -95, -40, -49, -119, 2, -91,
                    -35, -40, 81, -91, 20
                };
        int i = 2016427292;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String lO100() {
        byte[] b =
                new byte[] {
                    -110, 69, 92, -105, -37, -127, 118, 56, 95, 117, 100, -17, -76, 18, 63, -95, 23,
                    92, -4, 60, 63
                };
        int i = -1470498917;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String IlI1Oll0() {
        byte[] b = new byte[] {-48, -19, 51, 79, -42, -28, -67, 100, 111, -36, -14, 56, 25};
        int i = -1851823041;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String IlOO0IO() {
        byte[] b = new byte[] {64, -103, -23, 40, -30, -80, 98, 11, 73, -105, -90, 83, 13};
        int i = -1430085844;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String IOI1OO() {
        byte[] b =
                new byte[] {
                    -88, 59, 74, 51, -44, 10, 109, -29, -17, 93, -51, -24, 6, 29, 52, -107, -120,
                    -71, 98, -33, 39, 93, -86, 103, -44, -119, -105, 108, 107, -99, -44, -87, -8,
                    -17, -91, 74
                };
        int i = 29621196;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String I00O1OOO() {
        byte[] b =
                new byte[] {
                    119, 15, -43, -65, -73, 29, 90, -6, -46, -4, 92, 56, -61, -50, 15, 1, 20, 41,
                    -43, 63, 9, 126, 26, 115, 90, -7, 10, -85, -93, -65, 113, 55, 31, 83, 122, -13
                };
        int i = 277206421;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String I00O1() {
        byte[] b = new byte[] {13, 83, 45, 65, 42, 85, 97, -25, -48, -44};
        int i = -739739684;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String IIl01() {
        byte[] b = new byte[] {100, 105, 38, -107, -26, -23, 1, -81};
        int i = -870011281;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String l0l1OIlO() {
        byte[] b = new byte[] {-13, -32, -128, -92, -95, 86, 122, -20, -31};
        int i = -2117850129;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }

    private static String I0011I0O() {
        byte[] b = new byte[] {35, 57, -33, 41, -22, 11};
        int i = -781279341;

        for (int j = 0; j < b.length; j++) {
            i = i * -246287077 + -1855528499;
            b[j] = (byte) (b[j] ^ i >>> 16 & 0xFF);
        }

        return new String(b, StandardCharsets.UTF_8).intern();
    }
}
