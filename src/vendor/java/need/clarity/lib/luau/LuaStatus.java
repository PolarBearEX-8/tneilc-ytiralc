package need.clarity.lib.luau;

public enum LuaStatus {
    OK,
    YIELD,
    ERRRUN,
    UNUSED0,
    ERRMEM,
    ERRERR,
    BREAK;

    private static final LuaStatus[] VALUES = values();

    public static LuaStatus byId(int i) {
        return i >= 0 && i < VALUES.length ? VALUES[i] : ERRERR;
    }

    public int id() {
        return this.ordinal();
    }

    private static LuaStatus[] $values() {
        return new LuaStatus[] {OK, YIELD, ERRRUN, UNUSED0, ERRMEM, ERRERR, BREAK};
    }
}
