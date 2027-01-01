package need.clarity.lib.luau;

public enum BuilinLibrary {
    BASE,
    COROUTINE,
    TABLE,
    OS,
    STRING,
    BIT32,
    BUFFER,
    UTF8,
    CLASS,
    MATH,
    DEBUG,
    VECTOR,
    INTEGER;

    private static BuilinLibrary[] $values() {
        return new BuilinLibrary[] {
            BASE, COROUTINE, TABLE, OS, STRING, BIT32, BUFFER, UTF8, CLASS, MATH, DEBUG, VECTOR,
            INTEGER
        };
    }
}
