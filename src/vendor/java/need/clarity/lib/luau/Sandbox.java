package need.clarity.lib.luau;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.util.function.ToIntFunction;

public final class Sandbox implements AutoCloseable {
    private static final MethodHandle REALLOC;
    private static final MethodHandle FREE;
    private static final long HUGE = 4194304L;
    private static final long GRACE = 250000000L;
    private final Arena arena = Arena.ofShared();
    private final LuaState state;
    private final long limit;
    private long used;
    private long deadline;
    private String killed;
    private boolean closed;
    private boolean late;

    public Sandbox(long l) {
        this.limit = l;
        this.state = LuaState.newState(LuaAlloc.allocate(this::allocate, this.arena));
        this.state
                .callbacks()
                .preempt(
                        LuaCallbacks.Preempt.allocate(
                                (luaState, i) -> {
                                    if (i >= 0) {
                                        return false;
                                    }

                                    if (this.killed == null
                                            && this.deadline != 0L
                                            && System.nanoTime() - this.deadline > 0L) {
                                        if (this.late) {
                                            this.killed = "It took too long and was stopped";
                                        } else {
                                            this.late = true;
                                            this.deadline = System.nanoTime() + 250000000L;
                                        }
                                    }

                                    if (this.killed != null) {
                                        throw new LuaError(this.killed);
                                    } else {
                                        return false;
                                    }
                                },
                                this.arena));
    }

    private MemorySegment allocate(
            MemorySegment memorySegment2, MemorySegment memorySegment, long l, long m) {
        try {
            if (m == 0L) {
                this.used -= l;
                FREE.invokeExact((MemorySegment) memorySegment);
                return MemorySegment.NULL;
            }

            if (m > l && this.used + m - l > this.limit) {
                this.kill("It used too much memory and was stopped");
                if (m - l > 4194304L) {
                    return MemorySegment.NULL;
                }
            }

            MemorySegment memorySegment1 =
                    (MemorySegment) REALLOC.invokeExact((MemorySegment) memorySegment, (long) m);
            if (memorySegment1.address() != 0L) {
                this.used += m - l;
            }

            return memorySegment1;
        } catch (Throwable throwable) {
            return MemorySegment.NULL;
        }
    }

    public LuaState state() {
        return this.state;
    }

    public long used() {
        return this.used;
    }

    public String killed() {
        return this.killed;
    }

    public void kill(String string) {
        if (this.killed == null) {
            this.killed = string;
        }
    }

    public long deadline() {
        return this.deadline;
    }

    public void deadline(long l) {
        this.deadline = l;
        this.late = false;
    }

    @Override
    public void close() {
        if (!this.closed) {
            this.closed = true;
            this.state.close();
            this.arena.close();
        }
    }

    public static boolean same(LuaState luaState, LuaState luaState1) {
        return luaState.L().equals(luaState1.L());
    }

    public static LuaFunc function(ToIntFunction<LuaState> toIntFunction, String string) {
        return LuaFunc.wrap(toIntFunction, string, Arena.global());
    }

    static {
        Linker linker = Linker.nativeLinker();
        SymbolLookup symbolLookup = linker.defaultLookup();
        REALLOC =
                linker.downcallHandle(
                        symbolLookup.find("realloc").orElseThrow(),
                        FunctionDescriptor.of(
                                ValueLayout.ADDRESS, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG));
        FREE =
                linker.downcallHandle(
                        symbolLookup.find("free").orElseThrow(),
                        FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
    }
}
