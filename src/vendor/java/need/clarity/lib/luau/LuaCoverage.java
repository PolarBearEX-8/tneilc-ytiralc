package need.clarity.lib.luau;

import org.jetbrains.annotations.Nullable;

public record LuaCoverage(@Nullable String function, int lineDefined, int depth, int[] hits) {
    public static final int NOT_INSTRUMENTED = -1;

    public int hits(int i) {
        return i >= 0 && i < this.hits.length ? this.hits[i] : -1;
    }

    public int lineCount() {
        return this.hits.length;
    }
}
