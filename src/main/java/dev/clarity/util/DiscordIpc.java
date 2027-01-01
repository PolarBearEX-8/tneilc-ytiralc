package dev.clarity.util;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.Closeable;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class DiscordIpc {
    private static final int OP_HANDSHAKE = 0;
    private static final int OP_FRAME = 1;
    private static final int OP_CLOSE = 2;
    private static final int OP_PING = 3;
    private static final int OP_PONG = 4;
    private static final long MIN_UPDATE_GAP_MS = 4500L;
    private volatile String clientId;
    private volatile JsonObject pending;
    private volatile boolean pendingSet;
    private volatile boolean running;
    private volatile DiscordIpc.State state = DiscordIpc.State.OFF;
    private volatile String lastError = "";
    private volatile String user = "";
    private Thread thread;
    private final Object lock = new Object();

    public DiscordIpc.State state() {
        return this.state;
    }

    public String lastError() {
        return this.lastError;
    }

    public String user() {
        return this.user;
    }

    public synchronized void start(String string) {
        this.clientId = string;
        if (!this.running) {
            this.running = true;
            this.thread = new Thread(this::loop, "Clarity Discord RPC");
            this.thread.setDaemon(true);
            this.thread.start();
        }
    }

    public synchronized void stop() {
        this.running = false;
        synchronized (this.lock) {
            this.lock.notifyAll();
        }

        Thread threadx = this.thread;
        this.thread = null;
        if (threadx != null) {
            threadx.interrupt();
        }

        this.state = DiscordIpc.State.OFF;
    }

    public void setActivity(JsonObject jsonObject) {
        this.pending = jsonObject;
        this.pendingSet = true;
        synchronized (this.lock) {
            this.lock.notifyAll();
        }
    }

    private void loop() {
        for (long l = 2000L; this.running; l = Math.min(60000L, l * 2L)) {
            this.state = DiscordIpc.State.CONNECTING;

            try (DiscordIpc.Pipe pipe = DiscordIpc.Pipe.open()) {
                if (pipe == null) {
                    this.state = DiscordIpc.State.NO_DISCORD;
                    this.lastError = "Discord isn't running (or can't be reached)";
                } else {
                    this.handshake(pipe);
                    this.state = DiscordIpc.State.CONNECTED;
                    this.lastError = "";
                    l = 2000L;
                    if (this.pending != null) {
                        this.pendingSet = true;
                    }

                    long m = 0L;

                    while (this.running) {
                        if (this.pendingSet) {
                            long n = 4500L - (System.currentTimeMillis() - m);
                            if (n > 0L) {
                                sleep(n);
                                continue;
                            }

                            this.pendingSet = false;
                            this.send(pipe, this.pending);
                            m = System.currentTimeMillis();
                        }

                        synchronized (this.lock) {
                            if (this.running && !this.pendingSet) {
                                this.lock.wait(15000L);
                            }
                        }
                    }

                    try {
                        this.send(pipe, null);
                    } catch (Throwable throwable) {
                    }
                }
            } catch (InterruptedException interruptedException) {
                break;
            } catch (Throwable throwable1) {
                this.state = DiscordIpc.State.ERROR;
                this.lastError =
                        throwable1.getMessage() == null
                                ? throwable1.getClass().getSimpleName()
                                : throwable1.getMessage();
            }

            if (!this.running) {
                break;
            }

            sleep(l);
        }

        this.state = DiscordIpc.State.OFF;
    }

    private void handshake(DiscordIpc.Pipe pipe) throws IOException {
        JsonObject jsonObject = new JsonObject();
        jsonObject.addProperty("v", 1);
        jsonObject.addProperty("client_id", this.clientId);
        pipe.write(0, jsonObject.toString());
        JsonObject jsonObject1 = this.readReply(pipe, null);
        if (jsonObject1 == null) {
            throw new IOException("Discord closed the connection");
        }

        if (jsonObject1.has("code") && jsonObject1.has("message") && !jsonObject1.has("cmd")) {
            String string = String.valueOf(jsonObject1.get("message").getAsString());
            throw new IOException("Discord: " + string);
        }

        try {
            JsonObject jsonObject2 =
                    jsonObject1.getAsJsonObject("data").getAsJsonObject("user");
            this.user =
                    jsonObject2.has("global_name") && !jsonObject2.get("global_name").isJsonNull()
                            ? jsonObject2.get("global_name").getAsString()
                            : jsonObject2.get("username").getAsString();
        } catch (Throwable throwable) {
        }
    }

    private void send(DiscordIpc.Pipe pipe, JsonObject jsonObject) throws IOException {
        String string = UUID.randomUUID().toString();
        JsonObject jsonObject1 = new JsonObject();
        jsonObject1.addProperty("pid", ProcessHandle.current().pid());
        if (jsonObject != null) {
            jsonObject1.add("activity", jsonObject);
        }

        JsonObject jsonObject2 = new JsonObject();
        jsonObject2.addProperty("cmd", "SET_ACTIVITY");
        jsonObject2.add("args", jsonObject1);
        jsonObject2.addProperty("nonce", string);
        pipe.write(1, jsonObject2.toString());
        JsonObject jsonObject3 = this.readReply(pipe, string);
        if (jsonObject3 != null && "ERROR".equals(str(jsonObject3, "evt"))) {
            try {
                this.lastError =
                        jsonObject3.getAsJsonObject("data").get("message").getAsString();
            } catch (Throwable throwable) {
            }
        }
    }

    private JsonObject readReply(DiscordIpc.Pipe pipe, String string) throws IOException {
        for (int i = 0; i < 32; i++) {
            int[] j = new int[1];
            String string1 = pipe.read(j);
            if (j[0] == 3) {
                pipe.write(4, string1);
            } else {
                if (j[0] == 2) {
                    JsonObject jsonObject1 = parse(string1);
                    String string4;
                    if (jsonObject1 != null && jsonObject1.has("message")) {
                        String string2 = String.valueOf(jsonObject1.get("message").getAsString());
                        string4 = ": " + string2;
                    } else {
                        string4 = "";
                    }

                    String string3 = String.valueOf(string4);
                    IOException iOException = new IOException("Discord closed the connection" + string3);
                    throw iOException;
                }

                JsonObject jsonObject = parse(string1);
                if (jsonObject != null
                        && (string == null || string.equals(str(jsonObject, "nonce")))) {
                    return jsonObject;
                }
            }
        }

        return null;
    }

    private static JsonObject parse(String string) {
        try {
            return JsonParser.parseString(string).getAsJsonObject();
        } catch (Throwable throwable) {
            return null;
        }
    }

    private static String str(JsonObject jsonObject, String string) {
        return jsonObject.has(string) && !jsonObject.get(string).isJsonNull()
                ? jsonObject.get(string).getAsString()
                : null;
    }

    private static void sleep(long l) {
        try {
            Thread.sleep(l);
        } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
        }
    }

    private abstract static class Pipe implements Closeable {
        abstract void writeBytes(byte[] b) throws IOException;

        abstract void readFully(byte[] b) throws IOException;

        void write(int i, String string) throws IOException {
            byte[] b = string.getBytes(StandardCharsets.UTF_8);
            ByteBuffer byteBuffer =
                    ByteBuffer.allocate(8 + b.length).order(ByteOrder.LITTLE_ENDIAN);
            byteBuffer.putInt(i).putInt(b.length).put(b);
            this.writeBytes(byteBuffer.array());
        }

        String read(int[] i) throws IOException {
            byte[] b = new byte[8];
            this.readFully(b);
            ByteBuffer byteBuffer = ByteBuffer.wrap(b).order(ByteOrder.LITTLE_ENDIAN);
            i[0] = byteBuffer.getInt();
            int j = byteBuffer.getInt();
            if (j >= 0 && j <= 1048576) {
                byte[] c = new byte[j];
                this.readFully(c);
                return new String(c, StandardCharsets.UTF_8);
            } else {
                throw new IOException("Bad frame from Discord");
            }
        }

        static DiscordIpc.Pipe open() {
            boolean bl =
                    System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");

            for (int i = 0; i < 10; i++) {
                try {
                    if (bl) {
                        String string = String.valueOf(i);
                        RandomAccessFile randomAccessFile =
                                new RandomAccessFile("\\\\.\\pipe\\discord-ipc-" + string, "rw");
                        return new DiscordIpc.WinPipe(randomAccessFile);
                    }

                    for (Path path : unixDirs()) {
                        String string1 = String.valueOf(i);
                        Path path1 = path.resolve("discord-ipc-" + string1);
                        if (Files.exists(path1)) {
                            try {
                                SocketChannel socketChannel =
                                        SocketChannel.open(StandardProtocolFamily.UNIX);
                                socketChannel.connect(UnixDomainSocketAddress.of(path1));
                                return new DiscordIpc.UnixPipe(socketChannel);
                            } catch (IOException iOException) {
                            }
                        }
                    }
                } catch (IOException iOException1) {
                }
            }

            return null;
        }

        private static List<Path> unixDirs() {
            ArrayList<Path> arrayList = new ArrayList<>();

            for (String string : new String[] {"XDG_RUNTIME_DIR", "TMPDIR", "TMP", "TEMP"}) {
                String string1 = System.getenv(string);
                if (string1 != null && !string1.isEmpty()) {
                    arrayList.add(Path.of(string1));
                }
            }

            arrayList.add(Path.of("/tmp"));
            ArrayList<Path> arrayList1 = new ArrayList<>();

            for (Path path : (Iterable<Path>) arrayList) {
                arrayList1.add(path);
                arrayList1.add(path.resolve("app/com.discordapp.Discord"));
                arrayList1.add(path.resolve("app/com.discordapp.DiscordCanary"));
                arrayList1.add(path.resolve("app/dev.vencord.Vesktop"));
                arrayList1.add(path.resolve(".flatpak/dev.vencord.Vesktop/xdg-run"));
                arrayList1.add(path.resolve("snap.discord"));
                arrayList1.add(path.resolve("snap.discord-canary"));
            }

            return arrayList1;
        }

    }

    public enum State {
        OFF,
        CONNECTING,
        CONNECTED,
        NO_DISCORD,
        ERROR;

        private static DiscordIpc.State[] $values() {
            return new DiscordIpc.State[] {OFF, CONNECTING, CONNECTED, NO_DISCORD, ERROR};
        }

    }

    private static final class UnixPipe extends DiscordIpc.Pipe {
        private final SocketChannel ch;

        UnixPipe(SocketChannel socketChannel) {
            this.ch = socketChannel;
        }

        @Override
        void writeBytes(byte[] b) throws IOException {
            ByteBuffer byteBuffer = ByteBuffer.wrap(b);

            while (byteBuffer.hasRemaining()) {
                this.ch.write(byteBuffer);
            }
        }

        @Override
        void readFully(byte[] b) throws IOException {
            ByteBuffer byteBuffer = ByteBuffer.wrap(b);

            while (byteBuffer.hasRemaining()) {
                if (this.ch.read(byteBuffer) < 0) {
                    throw new IOException("Discord closed the connection");
                }
            }
        }

        @Override
        public void close() throws IOException {
            this.ch.close();
        }

    }

    private static final class WinPipe extends DiscordIpc.Pipe {
        private final RandomAccessFile f;

        WinPipe(RandomAccessFile randomAccessFile) {
            this.f = randomAccessFile;
        }

        @Override
        void writeBytes(byte[] b) throws IOException {
            this.f.write(b);
        }

        @Override
        void readFully(byte[] b) throws IOException {
            this.f.readFully(b);
        }

        @Override
        public void close() throws IOException {
            this.f.close();
        }
    }
}
