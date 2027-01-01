package need.clarity.agent.loader;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

public final class Instance {
    public final String pid;
    public final String name;
    public final String version;
    public final String loader;
    public final String uuid;
    public final Path gameDir;
    public volatile boolean injected;
    public volatile boolean ready;
    public final long seenAt = System.currentTimeMillis();

    public Instance(
            String string,
            String string1,
            String string2,
            String string3,
            String string4,
            Path path,
            boolean bl) {
        this.pid = string;
        this.name = string1;
        this.version = string2;
        this.loader = string3;
        this.uuid = string4;
        this.gameDir = path;
        this.injected = bl;
        this.ready = bl;
    }

    public String subtitle() {
        StringBuilder stringBuilder = new StringBuilder();
        if (!this.version.isEmpty()) {
            stringBuilder.append(this.version);
        }

        if (!this.loader.isEmpty()) {
            stringBuilder.append(stringBuilder.length() > 0 ? " · " : "").append(this.loader);
        }

        stringBuilder
                .append(stringBuilder.length() > 0 ? " · " : "")
                .append("PID ")
                .append(this.pid);
        return stringBuilder.toString();
    }
}
