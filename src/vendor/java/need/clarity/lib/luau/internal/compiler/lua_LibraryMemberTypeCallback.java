package need.clarity.lib.luau.internal.compiler;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.invoke.MethodHandle;

public class lua_LibraryMemberTypeCallback {
    private static final FunctionDescriptor $DESC =
            FunctionDescriptor.of(luacode_h.C_INT, luacode_h.C_POINTER, luacode_h.C_POINTER);
    private static final MethodHandle UP$MH =
            luacode_h.upcallHandle(lua_LibraryMemberTypeCallback.Function.class, "apply", $DESC);
    private static final MethodHandle DOWN$MH = Linker.nativeLinker().downcallHandle($DESC);

    lua_LibraryMemberTypeCallback() {}

    public static FunctionDescriptor descriptor() {
        return $DESC;
    }

    public static MemorySegment allocate(
            lua_LibraryMemberTypeCallback.Function function, Arena arena) {
        return Linker.nativeLinker().upcallStub(UP$MH.bindTo(function), $DESC, arena);
    }

    public static int invoke(
            MemorySegment memorySegment,
            MemorySegment memorySegment1,
            MemorySegment memorySegment2) {
        try {
            return (int)
                    DOWN$MH.invokeExact(
                            (MemorySegment) memorySegment,
                            (MemorySegment) memorySegment1,
                            (MemorySegment) memorySegment2);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public interface Function {
        int apply(MemorySegment memorySegment, MemorySegment memorySegment1);
    }
}
