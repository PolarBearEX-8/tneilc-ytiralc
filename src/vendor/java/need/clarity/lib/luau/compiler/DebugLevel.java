package need.clarity.lib.luau.compiler;

public enum DebugLevel {
    NONE,
    BACKTRACE,
    DEBUGGER;

    private static DebugLevel[] $values() {
        return new DebugLevel[] {NONE, BACKTRACE, DEBUGGER};
    }
}
