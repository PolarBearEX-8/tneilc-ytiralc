package need.clarity.lib.luau;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;
import need.clarity.lib.luau.internal.vm.luaW_userdata;
import need.clarity.lib.luau.internal.vm.lua_Callbacks;
import need.clarity.lib.luau.internal.vm.luaujava_h;
import need.clarity.lib.luau.util.GlobalRef;
import org.jetbrains.annotations.Nullable;

record LuaCallbacksImpl(MemorySegment callbacks) implements LuaCallbacks {
    @Override
    public void interrupt(@Nullable LuaCallbacks.Interrupt interrupt) {
        MemorySegment memorySegment =
                interrupt != null
                        ? ((LuaCallbacksImpl.InterruptImpl) interrupt).handle
                        : MemorySegment.NULL;
        lua_Callbacks.interrupt(this.callbacks, memorySegment);
    }

    @Override
    public void interrupt(MemorySegment memorySegment) {
        lua_Callbacks.interrupt(this.callbacks, memorySegment);
    }

    @Override
    public void preempt(MemorySegment memorySegment) {
        lua_Callbacks.interrupt(
                this.callbacks, luaujava_h.luaW_interrupt_preempt_handler$address());
        luaW_userdata.preempt(lua_Callbacks.userdata(this.callbacks), memorySegment);
    }

    @Override
    public void preempt(@Nullable LuaCallbacks.Preempt preempt) {
        MemorySegment memorySegment =
                preempt != null
                        ? ((LuaCallbacksImpl.PreemptImpl) preempt).handle
                        : MemorySegment.NULL;
        this.preempt(memorySegment);
    }

    @Override
    public void userAtom(@Nullable LuaCallbacks.UserAtom userAtom) {
        MemorySegment memorySegment =
                userAtom != null
                        ? ((LuaCallbacksImpl.UserAtomImpl) userAtom).handle
                        : MemorySegment.NULL;
        lua_Callbacks.useratom(this.callbacks, memorySegment);
    }

    @Override
    public void userAtom(MemorySegment memorySegment) {
        lua_Callbacks.useratom(this.callbacks, memorySegment);
    }

    @Override
    public void onAllocate(@Nullable LuaCallbacks.OnAllocate onAllocate) {
        MemorySegment memorySegment =
                onAllocate != null
                        ? ((LuaCallbacksImpl.OnAllocateImpl) onAllocate).handle
                        : MemorySegment.NULL;
        lua_Callbacks.onallocate(this.callbacks, memorySegment);
    }

    @Override
    public void onAllocate(MemorySegment memorySegment) {
        lua_Callbacks.onallocate(this.callbacks, memorySegment);
    }

    @Override
    public void userThread(@Nullable LuaCallbacks.UserThread userThread) {
        LuaCallbacksImpl.JavaCallbacks.fromCallbacks(this.callbacks).userThread = userThread;
    }

    record InterruptImpl(MemorySegment handle) implements LuaCallbacks.Interrupt {
        public InterruptImpl(LuaCallbacks.Interrupt.Handler handler, Arena arena) {
            this(
                    lua_Callbacks.interrupt.allocate(
                            (memorySegment, i) ->
                                    handler.interrupt(new LuaStateImpl(memorySegment), i),
                            arena));
        }
    }

    static final class JavaCallbacks {
        final Arena arena;
        @Nullable LuaCallbacks.UserThread userThread = null;

        JavaCallbacks(Arena arena) {
            this.arena = arena;
        }

        static LuaCallbacksImpl.JavaCallbacks fromCallbacks(MemorySegment memorySegment) {
            MemorySegment memorySegment1 = lua_Callbacks.userdata(memorySegment);
            return (LuaCallbacksImpl.JavaCallbacks)
                    GlobalRef.get(luaW_userdata.javadata(memorySegment1).address());
        }
    }

    record OnAllocateImpl(MemorySegment handle) implements LuaCallbacks.OnAllocate {
        public OnAllocateImpl(LuaCallbacks.OnAllocate.Handler handler, Arena arena) {
            this(
                    lua_Callbacks.onallocate.allocate(
                            (memorySegment, l, m) ->
                                    handler.onAllocate(new LuaStateImpl(memorySegment), l, m),
                            arena));
        }
    }

    record PreemptImpl(MemorySegment handle) implements LuaCallbacks.Preempt {
        public PreemptImpl(LuaCallbacks.Preempt.Handler handler, Arena arena) {
            this(
                    luaW_userdata.preempt.allocate(
                            (memorySegment, i) -> {
                                LuaStateImpl luaStateImpl = new LuaStateImpl(memorySegment);

                                try {
                                    boolean bl = handler.preempt(luaStateImpl, i);
                                    return bl ? -1 : 0;
                                } catch (Throwable throwable) {
                                    return ErrorHelper.handleError(luaStateImpl, throwable);
                                }
                            },
                            arena));
        }
    }

    record UserAtomImpl(MemorySegment handle) implements LuaCallbacks.UserAtom {
        public UserAtomImpl(LuaCallbacks.UserAtom.Handler handler, Arena arena) {
            this(
                    lua_Callbacks.useratom.allocate(
                            (memorySegment, memorySegment1, l) -> {
                                byte[] b =
                                        memorySegment1
                                                .reinterpret(l)
                                                .toArray(ValueLayout.JAVA_BYTE);
                                return handler.userAtom(
                                        new LuaStateImpl(memorySegment),
                                        new String(b, StandardCharsets.UTF_8));
                            },
                            arena));
        }
    }
}
