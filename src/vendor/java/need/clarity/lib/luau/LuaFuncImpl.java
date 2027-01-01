package need.clarity.lib.luau;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.util.Objects;
import java.util.function.ToIntFunction;
import need.clarity.lib.luau.internal.vm.lua_CFunction;
import need.clarity.lib.luau.internal.vm.lua_Continuation;
import org.jetbrains.annotations.Nullable;

record LuaFuncImpl(
        MemorySegment funcRef,
        MemorySegment contRef,
        MemorySegment debugNameRef,
        @Nullable Arena closeableArena)
        implements LuaFunc {
    static LuaFuncImpl create(
            ToIntFunction<LuaState> toIntFunction,
            LuaFunc.@Nullable Continuation continuation,
            String string,
            @Nullable Arena arena) {
        Arena arena1 = arena != null ? arena : Arena.ofShared();
        return new LuaFuncImpl(
                lua_CFunction.allocate(new LuaFuncImpl.CFunctionWrapper(toIntFunction), arena1),
                continuation == null
                        ? MemorySegment.NULL
                        : lua_Continuation.allocate(
                                new LuaFuncImpl.ContinuationWrapper(continuation), arena1),
                arena1.allocateFrom(string),
                arena == null ? arena1 : null);
    }

    @Override
    public void close() {
        Objects.requireNonNull(
                        this.closeableArena,
                        "LuaFuncs allocated in provided arena may not be closed.")
                .close();
    }

    record CFunctionWrapper(ToIntFunction<LuaState> impl) implements lua_CFunction.Function {
        @Override
        public int apply(MemorySegment memorySegment) {
            LuaStateImpl luaStateImpl = new LuaStateImpl(memorySegment);

            try {
                return this.impl.applyAsInt(luaStateImpl);
            } catch (Throwable throwable) {
                return ErrorHelper.handleError(luaStateImpl, throwable);
            }
        }
    }

    record ContinuationWrapper(LuaFunc.Continuation impl) implements lua_Continuation.Function {
        @Override
        public int apply(MemorySegment memorySegment, int i) {
            LuaStateImpl luaStateImpl = new LuaStateImpl(memorySegment);

            try {
                return this.impl.resume(luaStateImpl, LuaStatus.byId(i));
            } catch (Throwable throwable) {
                return ErrorHelper.handleError(luaStateImpl, throwable);
            }
        }
    }
}
