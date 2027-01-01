package need.clarity.lib.luau.internal.compiler;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.invoke.MethodHandle;

public class lua_LibraryMemberConstantCallback {
    private static final FunctionDescriptor $DESC =
            FunctionDescriptor.ofVoid(
                    luacode_h.C_POINTER, luacode_h.C_POINTER, luacode_h.C_POINTER);
    private static final MethodHandle UP$MH =
            luacode_h.upcallHandle(
                    lua_LibraryMemberConstantCallback.Function.class, "apply", $DESC);
    private static final MethodHandle DOWN$MH = Linker.nativeLinker().downcallHandle($DESC);

    lua_LibraryMemberConstantCallback() {}

    public static FunctionDescriptor descriptor() {
        return $DESC;
    }

    public static MemorySegment allocate(
            lua_LibraryMemberConstantCallback.Function function, Arena arena) {
        return Linker.nativeLinker().upcallStub(UP$MH.bindTo(function), $DESC, arena);
    }

    public static void invoke(
            MemorySegment memorySegment,
            MemorySegment memorySegment1,
            MemorySegment memorySegment2,
            MemorySegment memorySegment3) {
        try {
            DOWN$MH.invokeExact(
                    (MemorySegment) memorySegment,
                    (MemorySegment) memorySegment1,
                    (MemorySegment) memorySegment2,
                    (MemorySegment) memorySegment3);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public interface Function {
        void apply(
                MemorySegment memorySegment,
                MemorySegment memorySegment1,
                MemorySegment memorySegment2);
    }
}
