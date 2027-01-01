package need.clarity.lib.luau;

import java.io.Closeable;
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.util.function.ToIntFunction;
import org.jetbrains.annotations.ApiStatus.Experimental;
import org.jetbrains.annotations.ApiStatus.Internal;

public sealed interface LuaFunc extends Closeable permits LuaFuncImpl {
    static LuaFunc wrap(ToIntFunction<LuaState> toIntFunction, String string) {
        return LuaFuncImpl.create(toIntFunction, null, string, null);
    }

    static LuaFunc wrap(ToIntFunction<LuaState> toIntFunction, String string, Arena arena) {
        return LuaFuncImpl.create(toIntFunction, null, string, arena);
    }

    @Experimental
    static LuaFunc yieldable(
            ToIntFunction<LuaState> toIntFunction,
            LuaFunc.Continuation continuation,
            String string,
            Arena arena) {
        return LuaFuncImpl.create(toIntFunction, continuation, string, arena);
    }

    @Override
    void close();

    @Deprecated
    @Internal
    MemorySegment funcRef();

    @Deprecated
    @Internal
    MemorySegment contRef();

    @Deprecated
    @Internal
    MemorySegment debugNameRef();

    @Experimental
    interface Continuation {
        int resume(LuaState luaState, LuaStatus luaStatus);
    }
}
