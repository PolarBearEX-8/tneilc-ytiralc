package need.clarity.lib.luau.internal.vm;

import java.lang.foreign.AddressLayout;
import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.GroupLayout;
import java.lang.foreign.Linker;
import java.lang.foreign.MemoryLayout;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SegmentAllocator;
import java.lang.foreign.MemoryLayout.PathElement;
import java.lang.invoke.MethodHandle;
import java.util.function.Consumer;

public class luaW_userdata {
    private static final GroupLayout $LAYOUT =
            MemoryLayout.structLayout(
                            luaujava_h.C_POINTER.withName("javadata"),
                            luaujava_h.C_POINTER.withName("preempt"))
                    .withName("luaW_userdata");
    private static final AddressLayout javadata$LAYOUT =
            (AddressLayout) $LAYOUT.select(PathElement.groupElement("javadata"));
    private static final long javadata$OFFSET = 0L;
    private static final AddressLayout preempt$LAYOUT =
            (AddressLayout) $LAYOUT.select(PathElement.groupElement("preempt"));
    private static final long preempt$OFFSET = 8L;

    luaW_userdata() {}

    public static final GroupLayout layout() {
        return $LAYOUT;
    }

    public static final AddressLayout javadata$layout() {
        return javadata$LAYOUT;
    }

    public static final long javadata$offset() {
        return 0L;
    }

    public static MemorySegment javadata(MemorySegment memorySegment) {
        return memorySegment.get(javadata$LAYOUT, 0L);
    }

    public static void javadata(MemorySegment memorySegment, MemorySegment memorySegment1) {
        memorySegment.set(javadata$LAYOUT, 0L, memorySegment1);
    }

    public static final AddressLayout preempt$layout() {
        return preempt$LAYOUT;
    }

    public static final long preempt$offset() {
        return 8L;
    }

    public static MemorySegment preempt(MemorySegment memorySegment) {
        return memorySegment.get(preempt$LAYOUT, 8L);
    }

    public static void preempt(MemorySegment memorySegment, MemorySegment memorySegment1) {
        memorySegment.set(preempt$LAYOUT, 8L, memorySegment1);
    }

    public static MemorySegment asSlice(MemorySegment memorySegment, long l) {
        return memorySegment.asSlice(layout().byteSize() * l);
    }

    public static long sizeof() {
        return layout().byteSize();
    }

    public static MemorySegment allocate(SegmentAllocator segmentAllocator) {
        return segmentAllocator.allocate(layout());
    }

    public static MemorySegment allocateArray(long l, SegmentAllocator segmentAllocator) {
        return segmentAllocator.allocate(MemoryLayout.sequenceLayout(l, layout()));
    }

    public static MemorySegment reinterpret(
            MemorySegment memorySegment, Arena arena, Consumer consumer) {
        return reinterpret(memorySegment, 1L, arena, consumer);
    }

    public static MemorySegment reinterpret(
            MemorySegment memorySegment, long l, Arena arena, Consumer consumer) {
        return memorySegment.reinterpret(layout().byteSize() * l, arena, consumer);
    }

    public static class preempt {
        private static final FunctionDescriptor $DESC =
                FunctionDescriptor.of(luaujava_h.C_INT, luaujava_h.C_POINTER, luaujava_h.C_INT);
        private static final MethodHandle UP$MH =
                luaujava_h.upcallHandle(luaW_userdata.preempt.Function.class, "apply", $DESC);
        private static final MethodHandle DOWN$MH = Linker.nativeLinker().downcallHandle($DESC);

        preempt() {}

        public static FunctionDescriptor descriptor() {
            return $DESC;
        }

        public static MemorySegment allocate(luaW_userdata.preempt.Function function, Arena arena) {
            return Linker.nativeLinker().upcallStub(UP$MH.bindTo(function), $DESC, arena);
        }

        public static int invoke(MemorySegment memorySegment, MemorySegment memorySegment1, int i) {
            try {
                return (int)
                        DOWN$MH.invokeExact(
                                (MemorySegment) memorySegment,
                                (MemorySegment) memorySegment1,
                                (int) i);
            } catch (Throwable throwable) {
                throw new AssertionError("should not reach here", throwable);
            }
        }

        public interface Function {
            int apply(MemorySegment memorySegment, int i);
        }
    }
}
