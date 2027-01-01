package need.clarity.agent.net;

import java.io.BufferedOutputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URI;
import java.net.URL;
import java.net.URLConnection;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.net.http.HttpClient.Version;
import java.net.http.WebSocket.Listener;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.StandardOpenOption;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.jar.JarFile;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import javax.crypto.Cipher;
import javax.crypto.KeyAgreement;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import need.clarity.agent.AgentStatus;

public final class ClarityConnect {
    private static final String DOMAIN = "CLR1";
    private static final byte T_JSON = 1;
    private static final byte T_RAW = 2;
    private static final int GCM_TAG = 16;
    private static final int GCM_IV_LEN = 12;
    private static final byte[] SPKI_X25519 = ServerKey.hexBytes("302a300506032b656e032100");
    private static final Pattern GAME_VERSION_ID =
            Pattern.compile("\"id\"\\s*:\\s*\"([^\"]{1,32})\"");
    private static final long BEAT_INTERVAL_MS = 30000L;
    private static final long BEAT_TIMEOUT_MS = 90000L;
    private static final String RESOURCE_PREFIX = "clarity-resources";
    private static final long UNLOCKED_JAR_MAX_AGE_MS = 259200000L;
    private static final long LOCKED_JAR_MIN_AGE_MS = 120000L;
    private static final List<FileChannel> RESOURCE_LOCKS = new CopyOnWriteArrayList<>();
    private final String wsUrl;
    private final String licenceKey;
    private final String username;
    private final String uuid;
    private final String build;
    private final long pid;
    private final ClassLoader gameLoader;
    private final Instrumentation inst;
    private final ClarityConnect.Progress progress;
    private final String deviceKey;
    private final Function<String, String> signer;
    private SecretKey kC2S;
    private SecretKey kS2C;
    private SecretKey kAck;
    private final AtomicLong txCtr = new AtomicLong(1L);
    private final AtomicLong rxCtr = new AtomicLong(0L);
    private Map<String, List> manifest;
    private List<byte[]> stages;
    private int stageCount;
    private WebSocket ws;
    private final LinkedBlockingQueue inbox = new LinkedBlockingQueue<>();
    private final AtomicBoolean closed = new AtomicBoolean(false);
    private byte[] sidBytes;
    private ScheduledExecutorService beater;
    private static final byte[] EMPTY_CHUNK = new byte[0];
    private static final long MAX_STAGE_BYTES = 1073741824L;

    public static String bootstrap(
            String string,
            String string1,
            String string2,
            String string3,
            String string4,
            String string5,
            long l,
            ClassLoader classLoader,
            Instrumentation instrumentation,
            BiConsumer biConsumer,
            String string6,
            Function<String, String> function) {
        if (!"6c48c877e8f5311f8915ec74b811662c662658f7a97dc48a057fac9706124f3c"
                        .startsWith("REPLACE")
                && !"22110870e0363bc6ca1ee230431c868fba2608c549d1163d4d4f0007ae040660"
                        .startsWith("REPLACE")) {
            ClarityConnect.ConnectResult connectResult =
                    connect(
                            string,
                            string1,
                            string2,
                            string3,
                            string4,
                            string5,
                            l,
                            classLoader,
                            instrumentation,
                            biConsumer::accept,
                            string6,
                            function);
            switch (connectResult.result) {
                case OK:
                    return "OK";
                case DENIED:
                    return "unsupported_version".equals(connectResult.error)
                            ? "UNSUPPORTED"
                            : "DENIED:"
                                    + (connectResult.error != null && !connectResult.error.isEmpty()
                                            ? connectResult.error
                                            : "unknown");
                default:
                    return "ERR:"
                            + (connectResult.error != null ? connectResult.error : "Unknown error");
            }
        } else {
            return "ERR:Server public keys not configured — rebuild with real key values in"
                    + " ServerKey.java";
        }
    }

    public static ClarityConnect.ConnectResult connect(
            String string,
            String string1,
            String string2,
            String string3,
            String string4,
            String string5,
            long l,
            ClassLoader classLoader,
            Instrumentation instrumentation,
            ClarityConnect.Progress progress,
            String string6,
            Function<String, String> function) {
        ClarityConnect clarityConnect =
                new ClarityConnect(
                        string,
                        string1,
                        string2,
                        string3,
                        string4,
                        string5,
                        l,
                        classLoader,
                        instrumentation,
                        progress,
                        string6,
                        function);
        boolean bl = false;

        try {
            ClarityConnect.ConnectResult connectResult = clarityConnect.run();
            bl = connectResult.result == ClarityConnect.Result.OK;
            return connectResult;
        } catch (ClarityConnect.DenyException denyException) {
            return new ClarityConnect.ConnectResult(
                    ClarityConnect.Result.DENIED, denyException.code);
        } catch (InvocationTargetException invocationTargetException) {
            Throwable throwable =
                    invocationTargetException.getCause() != null
                            ? invocationTargetException.getCause()
                            : invocationTargetException;
            if (throwable instanceof IllegalStateException) {
                return new ClarityConnect.ConnectResult(
                        ClarityConnect.Result.ERROR, throwable.getMessage());
            }

            throwable.printStackTrace();
            return new ClarityConnect.ConnectResult(
                    ClarityConnect.Result.ERROR,
                    throwable.getClass().getSimpleName() + ": " + throwable.getMessage());
        } catch (Exception exception) {
            exception.printStackTrace();
            return new ClarityConnect.ConnectResult(
                    ClarityConnect.Result.ERROR,
                    exception.getClass().getSimpleName() + ": " + exception.getMessage());
        } finally {
            if (!bl) {
                clarityConnect.abandon();
            }
        }
    }

    private void abandon() {
        this.closed.set(true);
        if (this.beater != null) {
            this.beater.shutdownNow();
        }

        if (this.ws != null) {
            this.ws.abort();
        }

        this.stages = null;
    }

    private ClarityConnect(
            String string,
            String string1,
            String string2,
            String string3,
            String string4,
            String string5,
            long l,
            ClassLoader classLoader,
            Instrumentation instrumentation,
            ClarityConnect.Progress progress,
            String string6,
            Function<String, String> function) {
        this.wsUrl = string;
        this.licenceKey = string1;
        this.username = string2;
        this.uuid = string4;
        this.build = string5;
        this.pid = l;
        this.gameLoader = classLoader;
        this.inst = instrumentation;
        this.progress = progress;
        this.deviceKey = string6;
        this.signer = function;
    }

    private ClarityConnect.ConnectResult run() throws Exception {
        this.progress.report(2, "Connecting to the licence server");
        this.openWebSocket();
        this.progress.report(5, "Verifying server identity");
        Map<String, String> map = this.nextJson();
        if (!"hello".equals(map.get("t"))) {
            throw new ClarityConnect.ProtocolException("expected hello");
        }

        byte[] b = b64d((String) map.get("ns"));
        byte[] c = b64d((String) map.get("spk"));
        byte[] d = b64d((String) map.get("sig"));
        String[] strings = resolveServerKeys(map);
        PublicKey publicKey = ServerKey.ed25519(strings[0]);
        byte[] e = concat(utf8("CLR1hello"), b, c);
        if (!verify(publicKey, e, d)) {
            throw new SecurityException("Server identity verification failed");
        }

        this.progress.report(10, "Performing key exchange");
        KeyPair keyPair = genX25519();
        byte[] f = randomBytes(32);
        byte[] g = rawPub(keyPair.getPublic());
        byte[] h = x25519(keyPair.getPrivate(), c);
        byte[] i = NativeCore.deriveKey(h);
        byte[] j = sha256(concat(h, i));
        byte[] k = concat(b, f);
        this.kC2S = hkdf(j, k, "clr1 c2s");
        this.kS2C = hkdf(j, k, "clr1 s2c");
        this.kAck = hkdf(j, k, "clr1 ack");
        byte[] l = sha256(concat(utf8("CLR1"), b, c, f, g));
        String string =
                "{\"t\":\"auth\",\"cpk\":\""
                        + b64e(g)
                        + "\",\"nc\":\""
                        + b64e(f)
                        + "\",\"plat\":\""
                        + NativeCore.platform()
                        + "\"}";
        this.ws.sendText(string, true);
        String string1 =
                this.deviceKey.isEmpty()
                        ? ""
                        : (String) this.signer.apply(HexFormat.of().formatHex(l));
        this.progress.report(15, "Sending licence key");
        String string2 =
                "{\"t\":\"req\",\"key\":"
                        + jsonStr(this.licenceKey)
                        + ",\"username\":"
                        + jsonStr(this.username)
                        + ",\"uuid\":"
                        + jsonStr(this.uuid)
                        + ",\"build\":"
                        + jsonStr(this.build)
                        + ",\"mcver\":"
                        + jsonStr(gameVersion(this.gameLoader))
                        + (string1.isEmpty()
                                ? ""
                                : ",\"dkey\":"
                                        + jsonStr(this.deviceKey)
                                        + ",\"dsig\":"
                                        + jsonStr(string1))
                        + ",\"pid\":"
                        + this.pid
                        + "}";
        this.sendEncrypted(string2);
        this.progress.report(20, "Waiting for licence verification");
        Map<String, String> map1 = this.nextEncryptedJson();
        if (!"grant".equals(map1.get("t"))) {
            throw new ClarityConnect.DenyException((String) map1.get("code"));
        }

        byte[] m = b64d((String) map1.get("tsig"));
        if (!verify(publicKey, l, m)) {
            throw new SecurityException("Transcript signature invalid");
        }

        String string3 = (String) map1.get("sid");
        if (string3 != null && string3.length() == 32) {
            this.sidBytes = ServerKey.hexBytes(string3);
            String string4 = (String) map1.get("ptoken");
            if (string4 != null && !string4.isEmpty()) {
                System.setProperty("clarity.presence.token", string4);
            }

            byte[] n = b64d((String) map1.get("manifest"));
            byte[] o = b64d((String) map1.get("msig"));
            PublicKey publicKey1 = ServerKey.ed25519(strings[1]);
            if (!verify(publicKey1, n, o)) {
                throw new SecurityException("Payload manifest signature invalid");
            }

            this.manifest = parseManifest(n);
            List<Map<Object, String>> list = (List) this.manifest.get("stages");
            this.stageCount = list.size();
            this.stages = new ArrayList<>(this.stageCount);

            for (int p = 0; p < this.stageCount; p++) {
                int q = 25 + (int) ((double) p / this.stageCount * 55.0);
                int r = 25 + (int) ((double) (p + 1) / this.stageCount * 55.0);
                this.progress.report(q, "Downloading stage " + (p + 1) + " of " + this.stageCount);
                byte[] s = this.downloadStage(p, r, list.get(p));
                this.stages.add(s);
                this.sendAck(p, s, list.get(p));
            }

            this.progress.report(82, "Starting session heartbeat");
            this.startHeartbeat();
            this.progress.report(85, "Defining classes");
            this.bootstrapFromMemory();
            this.progress.report(100, "Done");
            return new ClarityConnect.ConnectResult(ClarityConnect.Result.OK, null);
        } else {
            throw new ClarityConnect.ProtocolException("missing or malformed session id");
        }
    }

    static String gameVersion(ClassLoader classLoader) {
        try {
            for (URL uRL : Collections.list(classLoader.getResources("version.json"))) {
                URLConnection uRLConnection = uRL.openConnection();
                uRLConnection.setUseCaches(false);

                try (InputStream inputStream = uRLConnection.getInputStream()) {
                    String string =
                            new String(inputStream.readNBytes(65536), StandardCharsets.UTF_8);
                    Matcher matcher = GAME_VERSION_ID.matcher(string);
                    if (string.contains("\"world_version\"") && matcher.find()) {
                        return matcher.group(1);
                    }
                } catch (IOException iOException) {
                }
            }
        } catch (Throwable throwable) {
        }

        return "";
    }

    private byte[] downloadStage(int i, int j, Map<Object, String> map) throws Exception {
        this.sendEncrypted("{\"t\":\"stage\",\"n\":" + i + "}");
        Map<String, String> map1 = this.nextEncryptedJson();
        if (!"stage_begin".equals(map1.get("t"))) {
            throw new ClarityConnect.ProtocolException(
                    "expected stage_begin, got " + (String) map1.get("t"));
        }

        long l = Long.parseLong((String) map1.get("size"));
        String string = (String) map1.get("sha256");
        if (l >= 0L && l <= 1073741824L) {
            byte[] b = new byte[(int) l];
            int k = 0;
            int m = 25 + (int) ((double) i / Math.max(1, this.stageCount) * 55.0);

            while (k < l) {
                byte[] c = this.nextEncryptedRaw();
                if (c == EMPTY_CHUNK) {
                    break;
                }

                if (c.length > b.length - k) {
                    throw new ClarityConnect.ProtocolException(
                            "unexpected extra data in stage " + i);
                }

                System.arraycopy(c, 0, b, k, c.length);
                k += c.length;
                int n = l > 0L ? (int) (m + (double) k / l * (j - m)) : j;
                this.progress.report(
                        n,
                        "Downloading stage "
                                + (i + 1)
                                + " ("
                                + k / 1024
                                + " / "
                                + l / 1024L
                                + " KB)");
            }

            Map<String, String> map2 = this.nextEncryptedJson();
            if (!"stage_end".equals(map2.get("t"))) {
                throw new ClarityConnect.ProtocolException(
                        "expected stage_end, got " + (String) map2.get("t"));
            }

            if (k == b.length && ServerKey.hexString(sha256(b)).equals(string)) {
                if (!StageSignature.matches(
                        b,
                        (String) map.get("sha256"),
                        (String) map.get("wm"),
                        (String) map.get("wmsha256"))) {
                    throw new SecurityException(
                            "Stage " + i + " signature does not match the signed manifest");
                } else {
                    return b;
                }
            } else {
                throw new SecurityException(
                        "Stage " + i + " hash mismatch (received " + k + " of " + l + " bytes)");
            }
        } else {
            throw new ClarityConnect.ProtocolException("unexpected stage size " + l);
        }
    }

    private void sendAck(int i, byte[] f, Map<Object, String> map) throws Exception {
        String string = (String) map.get("sha256");
        byte[] b = ByteBuffer.allocate(4).putInt(i).array();
        byte[] c = concat(this.sidBytes, b, ServerKey.hexBytes(string));
        byte[] d = this.kAck.getEncoded();
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(d, "HmacSHA256"));
        byte[] e = mac.doFinal(c);
        this.sendEncrypted("{\"t\":\"ack\",\"n\":" + i + ",\"mac\":\"" + b64e(e) + "\"}");
    }

    private void startHeartbeat() {
        this.beater =
                Executors.newSingleThreadScheduledExecutor(
                        runnable -> {
                            Thread thread = new Thread(runnable, "clarity-heartbeat");
                            thread.setDaemon(true);
                            return thread;
                        });
        AtomicLong atomicLong = new AtomicLong(System.currentTimeMillis());
        this.beater.scheduleWithFixedDelay(
                () -> {
                    if (this.killPending()) {
                        this.endSession();
                    } else if (this.closed.get()) {
                        this.beater.shutdownNow();
                    } else {
                        try {
                            if (NativeCore.status() != 0) {
                                this.shutdown();
                                return;
                            }
                        } catch (Throwable throwable) {
                        }

                        try {
                            this.sendEncrypted("{\"t\":\"beat\"}");
                            long l = System.currentTimeMillis() + 15000L;

                            while (System.currentTimeMillis() < l) {
                                Object object = this.inbox.poll(500L, TimeUnit.MILLISECONDS);
                                if (object != null && object instanceof String string) {
                                    Map<String, String> map = parseJson(string);
                                    if ("beat_ok".equals(map.get("t"))) {
                                        atomicLong.set(System.currentTimeMillis());
                                        return;
                                    }

                                    if ("kill".equals(map.get("t"))) {
                                        this.endSession();
                                        return;
                                    }
                                }
                            }
                        } catch (Exception exception) {
                        }

                        if (System.currentTimeMillis() - atomicLong.get() > 90000L) {
                            this.shutdown();
                        }
                    }
                },
                30000L,
                30000L,
                TimeUnit.MILLISECONDS);
    }

    private boolean killPending() {
        Object object;
        while ((object = this.inbox.poll()) != null) {
            if (object instanceof String string && "kill".equals(parseJson(string).get("t"))) {
                return true;
            }
        }

        return false;
    }

    private void endSession() {
        try {
            for (Method method :
                    Class.forName("dev.clarity.Unload", false, this.gameLoader).getMethods()) {
                if (method.getName().equals("request") && method.getParameterCount() == 1) {
                    method.invoke(null, null);
                }
            }
        } catch (Exception exception) {
        }

        this.shutdown();
        this.beater.shutdownNow();
    }

    private void shutdown() {
        if (this.closed.compareAndSet(false, true)) {
            try {
                this.ws.sendClose(1000, "bye");
            } catch (Exception exception1) {
            }

            if (this.beater != null) {
                this.beater.shutdownNow();
            }

            try {
                var class_ =
                        Class.forName("dev.clarity.ClarityBootstrap", false, this.gameLoader);
                Method method = class_.getMethod("disableAll");
                method.invoke(null);
            } catch (Exception exception) {
            }
        }
    }

    private void bootstrapFromMemory() throws Exception {
        if (this.username != null && !this.username.isEmpty()) {
            System.setProperty("clarity.username", this.username);
        }

        byte[] b = (byte[]) this.stages.get(0);
        byte[] c = sha256(this.kAck.getEncoded());
        extractNatives(b, this.gameLoader);
        extractResources(b, this.inst);
        ClarityConnect.InMemoryClassLoader inMemoryClassLoader =
                new ClarityConnect.InMemoryClassLoader(b, this.gameLoader, c);

        for (int i = 1; i < this.stages.size(); i++) {
            byte[] d = (byte[]) this.stages.get(i);
            new ClarityConnect.InMemoryClassLoader(d, inMemoryClassLoader, c);
        }

        injectBridgesFromBytes(b, this.gameLoader, this.inst, inMemoryClassLoader);
        if (this.inst != null) {
            var class_x = inMemoryClassLoader.loadClass("need.clarity.agent.ClarityTransformer");
            ClassFileTransformer classFileTransformer =
                    (ClassFileTransformer) class_x.getDeclaredConstructor().newInstance();

            this.inst.addTransformer(classFileTransformer, true);
            retransformTargets(this.inst, class_x);

            try {
                var unloadClass = Class.forName("dev.clarity.Unload", false, this.gameLoader);
                Runnable runnable =
                        () -> {
                            this.shutdown();
                            AgentStatus.clearLoaded();
                        };
                unloadClass.getMethod(
                                "bindAgent",
                                Instrumentation.class,
                                ClassFileTransformer.class,
                                Class.class,
                                Runnable.class)
                        .invoke(null, this.inst, classFileTransformer, class_x, runnable);
            } catch (Throwable throwable) {
            }
        }

        var class_ = inMemoryClassLoader.loadClass("need.clarity.agent.ClarityBootstrap");
        Method method = class_.getMethod("initialize", ClassLoader.class);
        method.invoke(null, this.gameLoader);

        for (byte[] e : (Iterable<byte[]>) this.stages) {
            if (e != null) {
                Arrays.fill(e, (byte) 0);
            }
        }

        this.stages.clear();
        AgentStatus.markLoaded();
    }

    private static void injectBridgesFromBytes(
            byte[] b,
            ClassLoader classLoader,
            Instrumentation instrumentation,
            ClassLoader classLoader1)
            throws Exception {
        HashMap<String, byte[]> hashMap = new HashMap<>();
        ZipInputStream zipInputStream = new ZipInputStream(new ByteArrayInputStream(b));

        ZipEntry zipEntry;
        try {
            while ((zipEntry = zipInputStream.getNextEntry()) != null) {
                if (zipEntry.getName().endsWith(".class")) {
                    hashMap.put(zipEntry.getName(), zipInputStream.readAllBytes());
                }
            }
        } catch (Throwable throwable2) {
            try {
                zipInputStream.close();
            } catch (Throwable throwable1) {
                throwable2.addSuppressed(throwable1);
            }

            throw throwable2;
        }

        zipInputStream.close();
        if (hashMap.containsKey("need/clarity/agent/NameMap.class")) {
            classLoader1
                    .loadClass("need.clarity.agent.NameMap")
                    .getMethod("adapt", Map.class, ClassLoader.class)
                    .invoke(null, hashMap, classLoader);
        }

        Module module = ClassLoader.class.getModule();
        Module module1 = ClarityConnect.class.getModule();
        if (!module.isOpen("java.lang", module1)) {
            if (instrumentation == null) {
                throw new IllegalStateException(
                        "Instrumentation unavailable: cannot open java.lang to define bridges");
            }

            instrumentation.redefineModule(
                    module,
                    Set.of(),
                    Map.of(),
                    Map.of("java.lang", Set.of(module1)),
                    Set.of(),
                    Map.of());
        }

        Method method =
                ClassLoader.class.getDeclaredMethod(
                        "defineClass", String.class, byte[].class, int.class, int.class);
        method.setAccessible(true);
        boolean bl = isMissing("net.fabricmc.loader.api.FabricLoader", classLoader);
        boolean bl1 =
                isMissing(
                        "net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents",
                        classLoader);
        ArrayList<String> arrayList = new ArrayList<>();

        for (String string : new TreeSet<String>(hashMap.keySet())) {
            if (string.endsWith(".class")
                    && (string.startsWith("dev/clarity/")
                                    && !string.startsWith("need/clarity/agent/")
                            || string.startsWith("org/lwjgl/")
                            || (string.startsWith("net/fabricmc/fabric/")
                                    ? bl1
                                    : string.startsWith("net/fabricmc/") && bl))) {
                arrayList.add(string.substring(0, string.length() - ".class".length()));
            }
        }

        LinkedHashMap<String, Throwable> linkedHashMap = new LinkedHashMap<>();

        for (int i = 0; i < 6 && !arrayList.isEmpty(); i++) {
            ArrayList<String> arrayList1 = new ArrayList<>();

            for (String string1 : (Iterable<String>) arrayList) {
                String string2 = string1.replace('/', '.');

                try {
                    Class.forName(string2, false, classLoader);
                } catch (ClassNotFoundException classNotFoundException) {
                    byte[] c = (byte[]) hashMap.get(string1 + ".class");

                    try {
                        method.invoke(classLoader, string2, c, 0, c.length);
                    } catch (InvocationTargetException invocationTargetException) {
                        Throwable throwable = invocationTargetException.getCause();
                        if (!(throwable instanceof LinkageError)
                                || throwable.getMessage() == null
                                || !throwable.getMessage().contains("duplicate")) {
                            linkedHashMap.put(string1, throwable);
                            arrayList1.add(string1);
                        }
                    }
                }
            }

            if (arrayList1.size() == arrayList.size() && i > 0) {
                arrayList = arrayList1;
                break;
            }

            arrayList = arrayList1;
        }

        if (!arrayList.isEmpty()) {
            StringBuilder stringBuilder =
                    new StringBuilder("Could not define bridge classes in the game loader: ");

            for (String string3 : (Iterable<String>) arrayList) {
                stringBuilder
                        .append(string3)
                        .append(" (")
                        .append(linkedHashMap.get(string3))
                        .append("); ");
            }

            throw new IOException(stringBuilder.toString());
        }
    }

    private static boolean isMissing(String string, ClassLoader classLoader) {
        try {
            Class.forName(string, false, classLoader);
            return false;
        } catch (ClassNotFoundException | LinkageError classNotFoundException) {
            return true;
        }
    }

    private static File resourceLockFile(File file) {
        return new File(file.getPath() + ".lock");
    }

    private static void lockResources(File file) {
        File file1 = resourceLockFile(file);
        FileChannel fileChannel = null;

        try {
            fileChannel =
                    FileChannel.open(
                            file1.toPath(),
                            StandardOpenOption.CREATE_NEW,
                            StandardOpenOption.WRITE);
            if (fileChannel.tryLock() != null) {
                file1.deleteOnExit();
                RESOURCE_LOCKS.add(fileChannel);
                return;
            }
        } catch (Exception exception) {
        }

        if (fileChannel != null) {
            try {
                fileChannel.close();
            } catch (IOException iOException) {
            }

            file1.delete();
        }
    }

    private static void deleteStaleResources(String string) {
        try {
            File[] files =
                    new File(System.getProperty("java.io.tmpdir"))
                            .listFiles(
                                    (file2, string2) ->
                                            string2.startsWith("clarity-resources")
                                                    && string2.endsWith(".jar")
                                                    && !string2.startsWith(string));
            if (files == null) {
                return;
            }

            for (File file : files) {
                if (Files.isRegularFile(file.toPath(), LinkOption.NOFOLLOW_LINKS)) {
                    long l = System.currentTimeMillis() - file.lastModified();
                    File file1 = resourceLockFile(file);
                    if (!file1.exists()) {
                        if (l > 259200000L) {
                            file.delete();
                        }
                    } else if (l > 120000L && isUnlocked(file1) && file.delete()) {
                        file1.delete();
                    }
                }
            }
        } catch (Exception exception) {
        }
    }

    private static boolean isUnlocked(File file) {
        try (FileChannel fileChannel =
                FileChannel.open(
                        file.toPath(), StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS)) {
            return fileChannel.tryLock() != null;
        } catch (Exception exception) {
            return false;
        }
    }

    private static void extractResources(byte[] b, Instrumentation instrumentation)
            throws IOException {
        String string = "clarity-resources" + ProcessHandle.current().pid() + "-";
        deleteStaleResources(string);
        File file = File.createTempFile(string, ".jar");
        file.deleteOnExit();
        lockResources(file);
        HashSet<String> hashSet = new HashSet<>();

        ZipEntry zipEntry;
        try (ZipInputStream zipInputStream = new ZipInputStream(new ByteArrayInputStream(b));
                ZipOutputStream zipOutputStream =
                        new ZipOutputStream(
                                new BufferedOutputStream(new FileOutputStream(file))); ) {
            while ((zipEntry = zipInputStream.getNextEntry()) != null) {
                String string1 = zipEntry.getName();
                if (!zipEntry.isDirectory()
                        && !string1.endsWith(".class")
                        && !string1.startsWith("META-INF/")
                        && hashSet.add(string1)) {
                    byte[] c = zipInputStream.readAllBytes();
                    ZipEntry zipEntry1 = new ZipEntry(string1);
                    zipEntry1.setSize(c.length);
                    zipOutputStream.putNextEntry(zipEntry1);
                    zipOutputStream.write(c);
                    zipOutputStream.closeEntry();
                }
            }
        }

        JarFile jarFile;
        try {
            jarFile = new JarFile(file);
        } catch (IOException iOException) {
            return;
        }

        if (instrumentation != null) {
            instrumentation.appendToSystemClassLoaderSearch(jarFile);
            instrumentation.appendToBootstrapClassLoaderSearch(jarFile);
        } else {
            try {
                ClassLoader classLoader = ClassLoader.getSystemClassLoader();
                Method method = classLoader.getClass().getDeclaredMethod("addURL", URL.class);
                method.setAccessible(true);
                method.invoke(classLoader, file.toURI().toURL());
            } catch (Exception exception) {
            }
        }

        System.setProperty("clarity.resources.jar", file.getAbsolutePath());
    }

    private static void extractNatives(byte[] b, ClassLoader classLoader) throws IOException {
        String string = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        String string1 =
                string.contains("win") ? "windows" : (string.contains("mac") ? "macos" : "linux");
        String string2 = System.getProperty("os.arch", "").toLowerCase(Locale.ROOT);
        String string3 =
                !string2.contains("aarch64") && !string2.contains("arm64") ? "x64" : "arm64";
        String string4 = string1 + "/" + string3 + "/";
        File file = File.createTempFile("clarity-natives", "");
        if (file.delete() && file.mkdirs()) {
            file.deleteOnExit();
            int i = 0;
            ZipInputStream zipInputStream = new ZipInputStream(new ByteArrayInputStream(b));

            ZipEntry zipEntry;
            try {
                while ((zipEntry = zipInputStream.getNextEntry()) != null) {
                    if (!zipEntry.isDirectory() && zipEntry.getName().startsWith(string4)) {
                        String string5 =
                                zipEntry.getName()
                                        .substring(zipEntry.getName().lastIndexOf(47) + 1);
                        File file1 = new File(file, string5);

                        try (FileOutputStream fileOutputStream = new FileOutputStream(file1)) {
                            zipInputStream.transferTo(fileOutputStream);
                        }

                        file1.deleteOnExit();
                        i++;
                    }
                }
            } catch (Throwable throwable2) {
                try {
                    zipInputStream.close();
                } catch (Throwable throwable) {
                    throwable2.addSuppressed(throwable);
                }

                throw throwable2;
            }

            zipInputStream.close();
            if (i != 0) {
                String string6 = System.getProperty("org.lwjgl.librarypath");
                System.setProperty(
                        "org.lwjgl.librarypath",
                        string6 != null && !string6.isEmpty()
                                ? string6 + File.pathSeparator + file.getAbsolutePath()
                                : file.getAbsolutePath());
                addLwjglLibraryPath(classLoader, file.getAbsolutePath());
            }
        } else {
            throw new IOException("Could not create natives dir: " + file);
        }
    }

    private static void addLwjglLibraryPath(ClassLoader classLoader, String string) {
        try {
            var class_ = Class.forName("org.lwjgl.system.Configuration", true, classLoader);
            Object object = class_.getField("LIBRARY_PATH").get(null);
            Object object1 = class_.getMethod("get").invoke(object);
            String string1 = object1 == null ? "" : object1.toString();
            if (Arrays.asList(string1.split(Pattern.quote(File.pathSeparator))).contains(string)) {
                return;
            }

            class_.getMethod("set", Object.class)
                    .invoke(
                            object,
                            string1.isEmpty() ? string : string1 + File.pathSeparator + string);
        } catch (Throwable throwable) {
            System.err.println("[Clarity] could not add the natives folder to LWJGL: " + throwable);
        }
    }

    private static void retransformTargets(Instrumentation instrumentation, Class class_) {
        try {
            Method method = class_.getMethod("isTargetClass", String.class);
            ArrayList<Class> arrayList = new ArrayList<>();

            for (Class class_x : instrumentation.getAllLoadedClasses()) {
                if (instrumentation.isModifiableClass(class_x)) {
                    String string = class_x.getName().replace('.', '/');

                    try {
                        if (Boolean.TRUE.equals(method.invoke(null, string))) {
                            arrayList.add(class_x);
                        }
                    } catch (Exception exception) {
                    }
                }
            }

            for (Class class_x : (Iterable<Class>) arrayList) {
                try {
                    instrumentation.retransformClasses(class_x);
                } catch (Throwable throwable) {
                }
            }
        } catch (Exception exception1) {
        }
    }

    private void openWebSocket() throws Exception {
        HttpClient httpClient = HttpClient.newBuilder().version(Version.HTTP_1_1).build();
        CompletableFuture<WebSocket> completableFuture =
                httpClient
                        .newWebSocketBuilder()
                        .buildAsync(
                                URI.create(this.wsUrl),
                                new Listener() {
                                    private final StringBuilder textBuf = new StringBuilder();
                                    private final ByteArrayOutputStream binBuf =
                                            new ByteArrayOutputStream();

                                    @Override
                                    public CompletionStage onText(
                                            WebSocket webSocket,
                                            CharSequence charSequence,
                                            boolean bl) {
                                        this.textBuf.append(charSequence);
                                        if (bl) {
                                            ClarityConnect.this.inbox.add(this.textBuf.toString());
                                            this.textBuf.setLength(0);
                                        }

                                        webSocket.request(1L);
                                        return null;
                                    }

                                    @Override
                                    public CompletionStage onBinary(
                                            WebSocket webSocket,
                                            ByteBuffer byteBuffer,
                                            boolean bl) {
                                        byte[] b = new byte[byteBuffer.remaining()];
                                        byteBuffer.get(b);
                                        this.binBuf.write(b, 0, b.length);
                                        if (bl) {
                                            byte[] c = this.binBuf.toByteArray();
                                            this.binBuf.reset();
                                            Object object = ClarityConnect.this.decryptFrame(c);
                                            if (object != null) {
                                                ClarityConnect.this.inbox.add(object);
                                            }
                                        }

                                        webSocket.request(1L);
                                        return null;
                                    }

                                    @Override
                                    public void onError(WebSocket webSocket, Throwable throwable) {
                                        ClarityConnect.this.closed.set(true);
                                        ClarityConnect.this.inbox.add(throwable);
                                    }

                                    @Override
                                    public CompletionStage onClose(
                                            WebSocket webSocket, int i, String string) {
                                        ClarityConnect.this.closed.set(true);
                                        ClarityConnect.this.inbox.add(
                                                new ClarityConnect.ClosedMarker(i));
                                        return null;
                                    }
                                });
        this.ws = (WebSocket) completableFuture.get(15L, TimeUnit.SECONDS);
        this.ws.request(2147483647L);
    }

    private Object decryptFrame(byte[] b) {
        if (this.kS2C == null) {
            return null;
        }

        if (b.length < 25) {
            return null;
        }

        long l = ByteBuffer.wrap(b, 0, 8).getLong();
        if (l <= this.rxCtr.get()) {
            return null;
        }

        byte[] c = new byte[12];
        ByteBuffer.wrap(b, 0, 8).getLong();
        System.arraycopy(b, 0, c, 4, 8);

        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(2, this.kS2C, new GCMParameterSpec(128, c));
            cipher.updateAAD("s2c".getBytes(StandardCharsets.UTF_8));
            byte[] d = Arrays.copyOfRange(b, 8, b.length);
            byte[] e = cipher.doFinal(d);
            this.rxCtr.set(l);
            byte f = e[0];
            byte[] g = Arrays.copyOfRange(e, 1, e.length);
            if (f == 1) {
                return new String(g, StandardCharsets.UTF_8);
            } else {
                return f == 2 ? g : null;
            }
        } catch (Exception exception) {
            return null;
        }
    }

    private void sendEncrypted(String string) throws Exception {
        long l = this.txCtr.getAndIncrement();
        byte[] b = new byte[12];
        ByteBuffer.wrap(b).putLong(4, l);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(1, this.kC2S, new GCMParameterSpec(128, b));
        cipher.updateAAD("c2s".getBytes(StandardCharsets.UTF_8));
        byte[] c = string.getBytes(StandardCharsets.UTF_8);
        byte[] d = new byte[1 + c.length];
        d[0] = 1;
        System.arraycopy(c, 0, d, 1, c.length);
        byte[] e = cipher.doFinal(d);
        byte[] f = new byte[8];
        ByteBuffer.wrap(f).putLong(l);
        this.ws.sendBinary(ByteBuffer.wrap(concat(f, e)), true).get(10L, TimeUnit.SECONDS);
    }

    private Map<String, String> nextJson() throws Exception {
        return parseJson(this.nextRawText());
    }

    private String nextRawText() throws Exception {
        Object object;
        do {
            object = this.inbox.poll(30L, TimeUnit.SECONDS);
            if (object == null) {
                throw new ClarityConnect.ProtocolException("Timeout waiting for server message");
            }

            if (object instanceof Throwable throwable) {
                throw new IOException("WebSocket error", throwable);
            }

            if (object instanceof ClarityConnect.ClosedMarker closedMarker) {
                if (closedMarker.code() == 4001) {
                    throw new ClarityConnect.DenyException();
                }

                throw new ClarityConnect.ProtocolException("Socket closed: " + closedMarker.code());
            }
        } while (!(object instanceof String));

        return (String) object;
    }

    private Map<String, String> nextEncryptedJson() throws Exception {
        Object object;
        do {
            object = this.inbox.poll(30L, TimeUnit.SECONDS);
            if (object == null) {
                throw new ClarityConnect.ProtocolException("Timeout");
            }

            if (object instanceof Throwable throwable) {
                throw new IOException("WebSocket error", throwable);
            }

            if (object instanceof ClarityConnect.ClosedMarker closedMarker) {
                if (closedMarker.code() == 4001) {
                    throw new ClarityConnect.DenyException();
                }

                throw new ClarityConnect.ProtocolException("Socket closed: " + closedMarker.code());
            }
        } while (!(object instanceof String));

        String string = (String) object;
        return parseJson(string);
    }

    private byte[] nextEncryptedRaw() throws Exception {
        while (true) {
            Object object = this.inbox.poll(60L, TimeUnit.SECONDS);
            if (object == null) {
                throw new ClarityConnect.ProtocolException("Timeout waiting for chunk");
            }

            if (object instanceof Throwable throwable) {
                throw new IOException("WebSocket error", throwable);
            }

            if (object instanceof ClarityConnect.ClosedMarker closedMarker) {
                throw new ClarityConnect.ProtocolException("Socket closed: " + closedMarker.code());
            }

            if (object instanceof byte[] b) {
                return b;
            }

            if (object instanceof String string) {
                Map<String, String> map = parseJson(string);
                String string1 = (String) map.get("t");
                if ("stage_end".equals(string1)) {
                    this.inbox.add(string);
                    return EMPTY_CHUNK;
                }

                if ("stage_begin".equals(string1)) {
                    throw new ClarityConnect.ProtocolException(
                            "unexpected stage_begin in chunk stream");
                }

                this.inbox.add(string);
            }
        }
    }

    private static KeyPair genX25519() throws Exception {
        return KeyPairGenerator.getInstance("XDH").generateKeyPair();
    }

    private static byte[] x25519(PrivateKey privateKey, byte[] b) throws Exception {
        byte[] c = new byte[SPKI_X25519.length + 32];
        System.arraycopy(SPKI_X25519, 0, c, 0, SPKI_X25519.length);
        System.arraycopy(b, 0, c, SPKI_X25519.length, 32);
        PublicKey publicKey =
                KeyFactory.getInstance("XDH").generatePublic(new X509EncodedKeySpec(c));
        KeyAgreement keyAgreement = KeyAgreement.getInstance("XDH");
        keyAgreement.init(privateKey);
        keyAgreement.doPhase(publicKey, true);
        return keyAgreement.generateSecret();
    }

    private static byte[] rawPub(PublicKey publicKey) throws Exception {
        byte[] b = publicKey.getEncoded();
        return Arrays.copyOfRange(b, b.length - 32, b.length);
    }

    private static SecretKey hkdf(byte[] b, byte[] c, String string) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(c.length == 0 ? new byte[32] : c, "HmacSHA256"));
        byte[] d = mac.doFinal(b);
        mac.init(new SecretKeySpec(d, "HmacSHA256"));
        mac.update(string.getBytes(StandardCharsets.UTF_8));
        mac.update((byte) 1);
        return new SecretKeySpec(mac.doFinal(), "AES");
    }

    private static boolean verify(PublicKey publicKey, byte[] b, byte[] c) throws Exception {
        Signature signature = Signature.getInstance("Ed25519");
        signature.initVerify(publicKey);
        signature.update(b);
        return signature.verify(c);
    }

    private static byte[] sha256(byte[] b) throws Exception {
        return MessageDigest.getInstance("SHA-256").digest(b);
    }

    private static byte[] randomBytes(int i) {
        byte[] b = new byte[i];
        new SecureRandom().nextBytes(b);
        return b;
    }

    private static byte[] b64d(String string) {
        return Base64.getDecoder().decode(string);
    }

    private static String b64e(byte[] b) {
        return Base64.getEncoder().encodeToString(b);
    }

    private static byte[] utf8(String string) {
        return string.getBytes(StandardCharsets.UTF_8);
    }

    private static byte[] concat(byte[]... b) {
        int i = 0;

        for (byte[] c : b) {
            i += c.length;
        }

        byte[] e = new byte[i];
        int j = 0;

        for (byte[] d : b) {
            System.arraycopy(d, 0, e, j, d.length);
            j += d.length;
        }

        return e;
    }

    private static String[] resolveServerKeys(Map<String, String> map) throws Exception {
        if (!ServerKey.rootConfigured()) {
            return new String[] {
                "6c48c877e8f5311f8915ec74b811662c662658f7a97dc48a057fac9706124f3c",
                "22110870e0363bc6ca1ee230431c868fba2608c549d1163d4d4f0007ae040660"
            };
        }

        String string = (String) map.get("keyset");
        String string1 = (String) map.get("ksig");
        if (string != null && string1 != null) {
            byte[] b = b64d(string);
            if (!verify(
                    ServerKey.ed25519(
                            "562307301ae1e84d8afa35bf92185dc202410affa81df324e85c9183b3da6a1d"),
                    b,
                    b64d(string1))) {
                throw new SecurityException("keyset root signature invalid");
            } else {
                Map<String, String> map1 = parseJson(new String(b, StandardCharsets.UTF_8));
                long l = Long.parseLong(map1.getOrDefault("exp", "0"));
                if (l > 0L && System.currentTimeMillis() > l) {
                    throw new SecurityException("keyset expired");
                } else {
                    String string2 = (String) map1.get("hs");
                    String string3 = (String) map1.get("rel");
                    if (string2 != null
                            && string3 != null
                            && string2.length() == 64
                            && string3.length() == 64) {
                        return new String[] {string2, string3};
                    } else {
                        throw new SecurityException("keyset missing handshake/release key");
                    }
                }
            }
        } else {
            throw new SecurityException("server did not provide a signed keyset");
        }
    }

    private static Map<String, String> parseJson(String string) {
        LinkedHashMap<String, String> linkedHashMap = new LinkedHashMap<>();
        string = string.trim();
        if (string.startsWith("{")) {
            string = string.substring(1, string.lastIndexOf(125));
        }

        String[] strings = string.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)");

        for (String string1 : strings) {
            int i = string1.indexOf(58);
            if (i >= 0) {
                String string2 = string1.substring(0, i).trim().replaceAll("^\"|\"+$", "");
                String string3 = string1.substring(i + 1).trim().replaceAll("^\"|\"+$", "");
                linkedHashMap.put(string2, string3);
            }
        }

        return linkedHashMap;
    }

    private static Map<String, List> parseManifest(byte[] b) {
        String string = new String(b, StandardCharsets.UTF_8);
        LinkedHashMap<String, List> linkedHashMap = new LinkedHashMap<>();
        ArrayList<LinkedHashMap<String, String>> arrayList = new ArrayList<>();
        int i = string.indexOf("\"stages\"");
        if (i >= 0) {
            int j = string.indexOf(91, i);
            int k = 0;
            int l = j;

            int m;
            for (m = j; m < string.length(); m++) {
                char c = string.charAt(m);
                if (c == '[' || c == '{') {
                    k++;
                } else if (c == ']' || c == '}') {
                    if (--k == 0) {
                        m++;
                        break;
                    }
                }
            }

            String string5 = string.substring(l + 1, m - 1).trim();

            for (String string1 : splitTopLevel(string5)) {
                LinkedHashMap<String, String> linkedHashMap1 = new LinkedHashMap<>();

                for (String string2 :
                        string1.replaceAll("^\\{|\\}$", "")
                                .split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)")) {
                    int n = string2.indexOf(58);
                    if (n >= 0) {
                        String string3 = string2.substring(0, n).trim().replaceAll("^\"|\"$", "");
                        String string4 = string2.substring(n + 1).trim().replaceAll("^\"|\"$", "");
                        linkedHashMap1.put(string3, string4);
                    }
                }

                arrayList.add(linkedHashMap1);
            }
        }

        linkedHashMap.put("stages", arrayList);
        return linkedHashMap;
    }

    private static List<String> splitTopLevel(String string) {
        ArrayList<String> arrayList = new ArrayList<>();
        int i = 0;
        int j = 0;

        for (int k = 0; k < string.length(); k++) {
            char c = string.charAt(k);
            if (c == '{' || c == '[') {
                i++;
            } else if (c == '}' || c == ']') {
                i--;
            } else if (c == ',' && i == 0) {
                arrayList.add(string.substring(j, k).trim());
                j = k + 1;
            }
        }

        if (j < string.length()) {
            arrayList.add(string.substring(j).trim());
        }

        return arrayList;
    }

    private static String jsonStr(String string) {
        return "\"" + string.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    private record ClosedMarker(int code) {}

    public static final class ConnectResult {
        public final ClarityConnect.Result result;
        public final String error;

        ConnectResult(ClarityConnect.Result result, String string) {
            this.result = result;
            this.error = string;
        }
    }

    private static final class DenyException extends RuntimeException {
        final String code;

        DenyException() {
            this(null);
        }

        DenyException(String string) {
            super(string == null ? "denied" : string);
            this.code = string;
        }

    }

    private static final class InMemoryClassLoader extends ClassLoader {
        private final Map<String, byte[]> encClasses = new HashMap<>();
        private final Map<String, byte[]> resources = new HashMap<>();
        private final byte[] salt;

        InMemoryClassLoader(byte[] b, ClassLoader classLoader, byte[] c) throws IOException {
            super(classLoader);
            this.salt = c;

            ZipEntry zipEntry;
            try (ZipInputStream zipInputStream = new ZipInputStream(new ByteArrayInputStream(b))) {
                while ((zipEntry = zipInputStream.getNextEntry()) != null) {
                    if (!zipEntry.isDirectory() && !zipEntry.getName().startsWith("assets/")) {
                        byte[] d = zipInputStream.readAllBytes();
                        String string = zipEntry.getName();
                        if (string.endsWith(".class")) {
                            this.encClasses.put(string, MemCrypt.transform(d, c, string));
                            Arrays.fill(d, (byte) 0);
                        } else {
                            this.resources.put(string, d);
                        }
                    }
                }
            }
        }

        @Override
        protected Class findClass(String string) throws ClassNotFoundException {
            String string2 = String.valueOf(string.replace('.', '/'));
            String string1 = string2 + ".class";
            byte[] b = (byte[]) this.encClasses.get(string1);
            if (b == null) {
                throw new ClassNotFoundException(string);
            }

            byte[] c = MemCrypt.transform(b, this.salt, string1);

            try {
                return this.defineClass(string, c, 0, c.length);
            } finally {
                Arrays.fill(c, (byte) 0);
            }
        }

        @Override
        public InputStream getResourceAsStream(String string) {
            String string1 = string.startsWith("/") ? string.substring(1) : string;
            if (string1.endsWith(".class")) {
                byte[] b = (byte[]) this.encClasses.get(string1);
                if (b != null) {
                    return new ByteArrayInputStream(MemCrypt.transform(b, this.salt, string1));
                }
            }

            byte[] c = (byte[]) this.resources.get(string1);
            return c != null ? new ByteArrayInputStream(c) : super.getResourceAsStream(string);
        }

    }

    public interface Progress {
        void report(int i, String string);
    }

    private static final class ProtocolException extends IOException {
        ProtocolException(String string) {
            super(string);
        }
    }

    public enum Result {
        OK,
        DENIED,
        ERROR;

        private static ClarityConnect.Result[] $values() {
            return new ClarityConnect.Result[] {OK, DENIED, ERROR};
        }

    }
}
