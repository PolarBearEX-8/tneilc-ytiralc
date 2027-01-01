package need.clarity.lib.luau;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import org.jetbrains.annotations.Nullable;

public sealed interface LuaCallbacks permits LuaCallbacksImpl {
    void interrupt(@Nullable LuaCallbacks.Interrupt interrupt);

    void interrupt(MemorySegment memorySegment);

    void preempt(@Nullable LuaCallbacks.Preempt preempt);

    void preempt(MemorySegment memorySegment);

    void userAtom(@Nullable LuaCallbacks.UserAtom userAtom);

    void userAtom(MemorySegment memorySegment);

    void onAllocate(@Nullable LuaCallbacks.OnAllocate onAllocate);

    void onAllocate(MemorySegment memorySegment);

    void userThread(@Nullable LuaCallbacks.UserThread userThread);

    sealed interface Interrupt permits LuaCallbacksImpl.InterruptImpl {
        static LuaCallbacks.Interrupt allocate(
                LuaCallbacks.Interrupt.Handler handler, Arena arena) {
            return new LuaCallbacksImpl.InterruptImpl(handler, arena);
        }

        @FunctionalInterface
        interface Handler {
            void interrupt(LuaState luaState, int i);
        }
    }

    sealed interface OnAllocate permits LuaCallbacksImpl.OnAllocateImpl {
        static LuaCallbacks.OnAllocate allocate(
                LuaCallbacks.OnAllocate.Handler handler, Arena arena) {
            return new LuaCallbacksImpl.OnAllocateImpl(handler, arena);
        }

        @FunctionalInterface
        interface Handler {
            void onAllocate(LuaState luaState, long l, long m);
        }
    }

    sealed interface Preempt permits LuaCallbacksImpl.PreemptImpl {
        static LuaCallbacks.Preempt allocate(LuaCallbacks.Preempt.Handler handler, Arena arena) {
            return new LuaCallbacksImpl.PreemptImpl(handler, arena);
        }

        @FunctionalInterface
        interface Handler {
            boolean preempt(LuaState luaState, int i) throws LuaError;
        }
    }

    sealed interface UserAtom permits LuaCallbacksImpl.UserAtomImpl {
        static LuaCallbacks.UserAtom allocate(LuaCallbacks.UserAtom.Handler handler, Arena arena) {
            return new LuaCallbacksImpl.UserAtomImpl(handler, arena);
        }

        @FunctionalInterface
        interface Handler {
            short userAtom(LuaState luaState, String string);
        }
    }

    @FunctionalInterface
    interface UserThread {
        void userThread(@Nullable LuaState luaState, LuaState luaState1);
    }
}
