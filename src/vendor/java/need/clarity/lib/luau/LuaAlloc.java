package need.clarity.lib.luau;

import java.lang.foreign.Arena;
import need.clarity.lib.luau.internal.vm.lua_Alloc;

public sealed interface LuaAlloc permits LuaStateImpl.AllocImpl {
    static LuaAlloc allocate(LuaAlloc.Function function, Arena arena) {
        return new LuaStateImpl.AllocImpl(function, arena);
    }

    @FunctionalInterface
    interface Function extends lua_Alloc.Function {}
}
