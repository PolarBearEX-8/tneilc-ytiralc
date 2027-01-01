package need.clarity.lib.luau;

public enum LuaType {
    NONE,
    NIL,
    BOOLEAN,
    LIGHTUSERDATA,
    NUMBER,
    INTEGER,
    VECTOR,
    STRING,
    TABLE,
    FUNCTION,
    USERDATA,
    THREAD,
    BUFFER,
    CLASS,
    OBJECT;

    private static final LuaType[] VALUES = values();

    public static LuaType byId(int i) {
        return i >= 0 && i + 1 < VALUES.length ? VALUES[i + 1] : NONE;
    }

    public int id() {
        return this.ordinal() - 1;
    }

    public String typeName() {
        return this.name().toLowerCase();
    }

    private static LuaType[] $values() {
        return new LuaType[] {
            NONE,
            NIL,
            BOOLEAN,
            LIGHTUSERDATA,
            NUMBER,
            INTEGER,
            VECTOR,
            STRING,
            TABLE,
            FUNCTION,
            USERDATA,
            THREAD,
            BUFFER,
            CLASS,
            OBJECT
        };
    }
}
