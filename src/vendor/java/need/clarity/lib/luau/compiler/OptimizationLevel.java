package need.clarity.lib.luau.compiler;

public enum OptimizationLevel {
    NONE,
    BASELINE,
    MAXIMUM;

    private static OptimizationLevel[] $values() {
        return new OptimizationLevel[] {NONE, BASELINE, MAXIMUM};
    }
}
