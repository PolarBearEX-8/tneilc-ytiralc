package dev.clarity.alts;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermission;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;

public final class AltStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final List<AltStore.Alt> ALTS = new ArrayList<>();
    private static boolean loaded = false;
    private static volatile int version = 0;
    private static List<AltStore.Alt> snapshot = List.of();

    public static AltStore.Alt launcher(String string, String string1) {
        AltStore.Alt alt = new AltStore.Alt();
        alt.name = string;
        alt.uuid = string1 == null ? "" : string1;
        alt.launcher = true;
        alt.source = "launcher";
        return alt;
    }

    public static AltStore.Alt offline(String string) {
        AltStore.Alt alt = new AltStore.Alt();
        alt.name = string;
        alt.offline = true;
        alt.source = "offline";
        alt.uuid = SessionSwapper.offlineUuid(string).toString();
        return alt;
    }

    private AltStore() {}

    private static Path file() {
        return FabricLoader.getInstance().getGameDir().resolve("clarity").resolve("alts.json");
    }

    public static synchronized List<AltStore.Alt> all() {
        load();
        return snapshot;
    }

    public static int version() {
        return version;
    }

    private static void changed() {
        snapshot = List.copyOf(ALTS);
        version++;
    }

    public static synchronized void put(AltStore.Alt alt) {
        load();
        ALTS.removeIf(alt2 -> alt2.uuid.equalsIgnoreCase(alt.uuid));
        ALTS.add(0, alt);
        save();
    }

    public static synchronized void remove(String string) {
        load();
        ALTS.removeIf(alt -> alt.uuid.equalsIgnoreCase(string));
        save();
    }

    public static synchronized void touch(AltStore.Alt alt) {
        alt.lastUsed = System.currentTimeMillis();
        save();
    }

    private static void load() {
        if (!loaded) {
            loaded = true;

            try {
                Path path = file();
                if (!Files.exists(path)) {
                    return;
                }

                List<AltStore.Alt> list =
                        (List)
                                GSON.fromJson(
                                        Files.readString(path, StandardCharsets.UTF_8),
                                        (new TypeToken() {}).getType());
                if (list != null) {
                    for (AltStore.Alt alt : (Iterable<AltStore.Alt>) list) {
                        if (alt != null && alt.uuid != null && !alt.uuid.isEmpty()) {
                            ALTS.add(alt);
                        }
                    }
                }
            } catch (Throwable throwable) {
            }

            changed();
        }
    }

    public static synchronized void save() {
        changed();

        try {
            Path path = file();
            Files.createDirectories(path.getParent());
            Path path1 = path.resolveSibling("alts.json.tmp");
            Files.writeString(path1, GSON.toJson(ALTS), StandardCharsets.UTF_8);
            restrict(path1);
            Files.move(
                    path1,
                    path,
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (Throwable throwable) {
        }
    }

    private static void restrict(Path path) {
        try {
            Files.setPosixFilePermissions(
                    path,
                    EnumSet.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE));
        } catch (Throwable throwable) {
        }
    }

    public static final class Alt {
        public String name = "";
        public String uuid = "";
        public String refreshToken = "";
        public String clientId = "";
        public String mcToken = "";
        public long mcTokenExpiry = 0L;
        public long lastUsed = 0L;
        public String source = "";
        public boolean offline = false;
        public transient boolean launcher = false;

        public boolean hasFreshToken() {
            return !this.offline && !this.launcher
                    ? !this.mcToken.isEmpty()
                            && System.currentTimeMillis() < this.mcTokenExpiry - 300000L
                    : true;
        }

        public String sourceLabel() {
            if (this.launcher || "launcher".equals(this.source)) {
                return "Launcher";
            } else if (this.offline || "offline".equals(this.source)) {
                return "Offline";
            } else if ("token".equals(this.source)) {
                return "Token";
            } else if ("microsoft".equals(this.source)) {
                return "Microsoft";
            } else if (!this.refreshToken.isEmpty() && !this.clientId.isEmpty()) {
                return "Microsoft";
            } else {
                return !this.mcToken.isEmpty() ? "Token" : "Microsoft";
            }
        }

    }
}
