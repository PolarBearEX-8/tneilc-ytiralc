package need.clarity.lib.luau.internal.vm;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.invoke.MethodHandle;

public class lua_Alloc {
    private static final FunctionDescriptor $DESC =
            FunctionDescriptor.of(
                    lua_h.C_POINTER, lua_h.C_POINTER, lua_h.C_POINTER, lua_h.C_LONG, lua_h.C_LONG);
    private static final MethodHandle UP$MH =
            lua_h.upcallHandle(lua_Alloc.Function.class, "apply", $DESC);
    private static final MethodHandle DOWN$MH = Linker.nativeLinker().downcallHandle($DESC);

    lua_Alloc() {}

    public static FunctionDescriptor descriptor() {
        return $DESC;
    }

    public static MemorySegment allocate(lua_Alloc.Function function, Arena arena) {
        return Linker.nativeLinker().upcallStub(UP$MH.bindTo(function), $DESC, arena);
    }

    public static MemorySegment invoke(
            MemorySegment memorySegment,
            MemorySegment memorySegment1,
            MemorySegment memorySegment2,
            long l,
            long m) {
        try {
            return (MemorySegment)
                    DOWN$MH.invokeExact(
                            (MemorySegment) memorySegment,
                            (MemorySegment) memorySegment1,
                            (MemorySegment) memorySegment2,
                            (long) l,
                            (long) m);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public interface Function {
        MemorySegment apply(
                MemorySegment memorySegment, MemorySegment memorySegment1, long l, long m);
    }
}
