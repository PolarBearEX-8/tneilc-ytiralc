package need.clarity.lib.luau.internal.vm;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.invoke.MethodHandle;

public class luaW_newuserdatadtor$dtor {
    private static final FunctionDescriptor $DESC = FunctionDescriptor.ofVoid(luaujava_h.C_POINTER);
    private static final MethodHandle UP$MH =
            luaujava_h.upcallHandle(luaW_newuserdatadtor$dtor.Function.class, "apply", $DESC);
    private static final MethodHandle DOWN$MH = Linker.nativeLinker().downcallHandle($DESC);

    luaW_newuserdatadtor$dtor() {}

    public static FunctionDescriptor descriptor() {
        return $DESC;
    }

    public static MemorySegment allocate(luaW_newuserdatadtor$dtor.Function function, Arena arena) {
        return Linker.nativeLinker().upcallStub(UP$MH.bindTo(function), $DESC, arena);
    }

    public static void invoke(MemorySegment memorySegment, MemorySegment memorySegment1) {
        try {
            DOWN$MH.invokeExact((MemorySegment) memorySegment, (MemorySegment) memorySegment1);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public interface Function {
        void apply(MemorySegment memorySegment);
    }
}
