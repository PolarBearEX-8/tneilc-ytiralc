package need.clarity.lib.luau.internal.vm;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.invoke.MethodHandle;

public class lua_Continuation {
    private static final FunctionDescriptor $DESC =
            FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER, lua_h.C_INT);
    private static final MethodHandle UP$MH =
            lua_h.upcallHandle(lua_Continuation.Function.class, "apply", $DESC);
    private static final MethodHandle DOWN$MH = Linker.nativeLinker().downcallHandle($DESC);

    lua_Continuation() {}

    public static FunctionDescriptor descriptor() {
        return $DESC;
    }

    public static MemorySegment allocate(lua_Continuation.Function function, Arena arena) {
        return Linker.nativeLinker().upcallStub(UP$MH.bindTo(function), $DESC, arena);
    }

    public static int invoke(MemorySegment memorySegment, MemorySegment memorySegment1, int i) {
        try {
            return (int)
                    DOWN$MH.invokeExact(
                            (MemorySegment) memorySegment, (MemorySegment) memorySegment1, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public interface Function {
        int apply(MemorySegment memorySegment, int i);
    }
}
