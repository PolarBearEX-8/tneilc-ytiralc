package need.clarity.lib.luau.internal.vm;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.invoke.MethodHandle;

public class lua_Coverage {
    private static final FunctionDescriptor $DESC =
            FunctionDescriptor.ofVoid(
                    lua_h.C_POINTER,
                    lua_h.C_POINTER,
                    lua_h.C_INT,
                    lua_h.C_INT,
                    lua_h.C_POINTER,
                    lua_h.C_LONG);
    private static final MethodHandle UP$MH =
            lua_h.upcallHandle(lua_Coverage.Function.class, "apply", $DESC);
    private static final MethodHandle DOWN$MH = Linker.nativeLinker().downcallHandle($DESC);

    lua_Coverage() {}

    public static FunctionDescriptor descriptor() {
        return $DESC;
    }

    public static MemorySegment allocate(lua_Coverage.Function function, Arena arena) {
        return Linker.nativeLinker().upcallStub(UP$MH.bindTo(function), $DESC, arena);
    }

    public static void invoke(
            MemorySegment memorySegment,
            MemorySegment memorySegment1,
            MemorySegment memorySegment2,
            int i,
            int j,
            MemorySegment memorySegment3,
            long l) {
        try {
            DOWN$MH.invokeExact(
                    (MemorySegment) memorySegment,
                    (MemorySegment) memorySegment1,
                    (MemorySegment) memorySegment2,
                    (int) i,
                    (int) j,
                    (MemorySegment) memorySegment3,
                    (long) l);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public interface Function {
        void apply(
                MemorySegment memorySegment,
                MemorySegment memorySegment1,
                int i,
                int j,
                MemorySegment memorySegment2,
                long l);
    }
}
