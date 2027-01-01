package need.clarity.lib.luau;

public enum LuaCoStatus {
    RUNNING,
    SUSPENDED,
    NORMAL,
    FINISHED,
    ERROR;

    private static final LuaCoStatus[] VALUES = values();

    public static LuaCoStatus byId(int i) {
        return i >= 0 && i < VALUES.length ? VALUES[i] : SUSPENDED;
    }

    public int id() {
        return this.ordinal();
    }

    private static LuaCoStatus[] $values() {
        return new LuaCoStatus[] {RUNNING, SUSPENDED, NORMAL, FINISHED, ERROR};
    }
}
