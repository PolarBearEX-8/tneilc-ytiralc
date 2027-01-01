package need.clarity.lib.luau.compiler;

public enum TypeInfoLevel {
    NATIVE_MODULES,
    ALL_MODULES;

    private static TypeInfoLevel[] $values() {
        return new TypeInfoLevel[] {NATIVE_MODULES, ALL_MODULES};
    }
}
