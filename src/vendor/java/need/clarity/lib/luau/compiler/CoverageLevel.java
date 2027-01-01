package need.clarity.lib.luau.compiler;

public enum CoverageLevel {
    NONE,
    STATEMENT,
    STATEMENT_AND_EXPRESSION;

    private static CoverageLevel[] $values() {
        return new CoverageLevel[] {NONE, STATEMENT, STATEMENT_AND_EXPRESSION};
    }
}
