package need.clarity.lib.luau;

public sealed interface LuaString permits LuaString.Str, LuaString.Atom {
    record Atom(short atom) implements LuaString {}

    record Str(String str) implements LuaString {}
}
