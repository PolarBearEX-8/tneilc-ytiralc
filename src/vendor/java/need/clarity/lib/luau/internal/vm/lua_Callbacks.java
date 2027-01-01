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

public class lua_Callbacks {
    private static final GroupLayout $LAYOUT =
            MemoryLayout.structLayout(
                            lua_h.C_POINTER.withName("userdata"),
                            lua_h.C_POINTER.withName("interrupt"),
                            lua_h.C_POINTER.withName("panic"),
                            lua_h.C_POINTER.withName("userthread"),
                            lua_h.C_POINTER.withName("useratom"),
                            lua_h.C_POINTER.withName("debugbreak"),
                            lua_h.C_POINTER.withName("debugstep"),
                            lua_h.C_POINTER.withName("debuginterrupt"),
                            lua_h.C_POINTER.withName("debugprotectederror"),
                            lua_h.C_POINTER.withName("onallocate"))
                    .withName("lua_Callbacks");
    private static final AddressLayout userdata$LAYOUT =
            (AddressLayout) $LAYOUT.select(PathElement.groupElement("userdata"));
    private static final long userdata$OFFSET = 0L;
    private static final AddressLayout interrupt$LAYOUT =
            (AddressLayout) $LAYOUT.select(PathElement.groupElement("interrupt"));
    private static final long interrupt$OFFSET = 8L;
    private static final AddressLayout panic$LAYOUT =
            (AddressLayout) $LAYOUT.select(PathElement.groupElement("panic"));
    private static final long panic$OFFSET = 16L;
    private static final AddressLayout userthread$LAYOUT =
            (AddressLayout) $LAYOUT.select(PathElement.groupElement("userthread"));
    private static final long userthread$OFFSET = 24L;
    private static final AddressLayout useratom$LAYOUT =
            (AddressLayout) $LAYOUT.select(PathElement.groupElement("useratom"));
    private static final long useratom$OFFSET = 32L;
    private static final AddressLayout debugbreak$LAYOUT =
            (AddressLayout) $LAYOUT.select(PathElement.groupElement("debugbreak"));
    private static final long debugbreak$OFFSET = 40L;
    private static final AddressLayout debugstep$LAYOUT =
            (AddressLayout) $LAYOUT.select(PathElement.groupElement("debugstep"));
    private static final long debugstep$OFFSET = 48L;
    private static final AddressLayout debuginterrupt$LAYOUT =
            (AddressLayout) $LAYOUT.select(PathElement.groupElement("debuginterrupt"));
    private static final long debuginterrupt$OFFSET = 56L;
    private static final AddressLayout debugprotectederror$LAYOUT =
            (AddressLayout) $LAYOUT.select(PathElement.groupElement("debugprotectederror"));
    private static final long debugprotectederror$OFFSET = 64L;
    private static final AddressLayout onallocate$LAYOUT =
            (AddressLayout) $LAYOUT.select(PathElement.groupElement("onallocate"));
    private static final long onallocate$OFFSET = 72L;

    lua_Callbacks() {}

    public static final GroupLayout layout() {
        return $LAYOUT;
    }

    public static final AddressLayout userdata$layout() {
        return userdata$LAYOUT;
    }

    public static final long userdata$offset() {
        return 0L;
    }

    public static MemorySegment userdata(MemorySegment memorySegment) {
        return memorySegment.get(userdata$LAYOUT, 0L);
    }

    public static void userdata(MemorySegment memorySegment, MemorySegment memorySegment1) {
        memorySegment.set(userdata$LAYOUT, 0L, memorySegment1);
    }

    public static final AddressLayout interrupt$layout() {
        return interrupt$LAYOUT;
    }

    public static final long interrupt$offset() {
        return 8L;
    }

    public static MemorySegment interrupt(MemorySegment memorySegment) {
        return memorySegment.get(interrupt$LAYOUT, 8L);
    }

    public static void interrupt(MemorySegment memorySegment, MemorySegment memorySegment1) {
        memorySegment.set(interrupt$LAYOUT, 8L, memorySegment1);
    }

    public static final AddressLayout panic$layout() {
        return panic$LAYOUT;
    }

    public static final long panic$offset() {
        return 16L;
    }

    public static MemorySegment panic(MemorySegment memorySegment) {
        return memorySegment.get(panic$LAYOUT, 16L);
    }

    public static void panic(MemorySegment memorySegment, MemorySegment memorySegment1) {
        memorySegment.set(panic$LAYOUT, 16L, memorySegment1);
    }

    public static final AddressLayout userthread$layout() {
        return userthread$LAYOUT;
    }

    public static final long userthread$offset() {
        return 24L;
    }

    public static MemorySegment userthread(MemorySegment memorySegment) {
        return memorySegment.get(userthread$LAYOUT, 24L);
    }

    public static void userthread(MemorySegment memorySegment, MemorySegment memorySegment1) {
        memorySegment.set(userthread$LAYOUT, 24L, memorySegment1);
    }

    public static final AddressLayout useratom$layout() {
        return useratom$LAYOUT;
    }

    public static final long useratom$offset() {
        return 32L;
    }

    public static MemorySegment useratom(MemorySegment memorySegment) {
        return memorySegment.get(useratom$LAYOUT, 32L);
    }

    public static void useratom(MemorySegment memorySegment, MemorySegment memorySegment1) {
        memorySegment.set(useratom$LAYOUT, 32L, memorySegment1);
    }

    public static final AddressLayout debugbreak$layout() {
        return debugbreak$LAYOUT;
    }

    public static final long debugbreak$offset() {
        return 40L;
    }

    public static MemorySegment debugbreak(MemorySegment memorySegment) {
        return memorySegment.get(debugbreak$LAYOUT, 40L);
    }

    public static void debugbreak(MemorySegment memorySegment, MemorySegment memorySegment1) {
        memorySegment.set(debugbreak$LAYOUT, 40L, memorySegment1);
    }

    public static final AddressLayout debugstep$layout() {
        return debugstep$LAYOUT;
    }

    public static final long debugstep$offset() {
        return 48L;
    }

    public static MemorySegment debugstep(MemorySegment memorySegment) {
        return memorySegment.get(debugstep$LAYOUT, 48L);
    }

    public static void debugstep(MemorySegment memorySegment, MemorySegment memorySegment1) {
        memorySegment.set(debugstep$LAYOUT, 48L, memorySegment1);
    }

    public static final AddressLayout debuginterrupt$layout() {
        return debuginterrupt$LAYOUT;
    }

    public static final long debuginterrupt$offset() {
        return 56L;
    }

    public static MemorySegment debuginterrupt(MemorySegment memorySegment) {
        return memorySegment.get(debuginterrupt$LAYOUT, 56L);
    }

    public static void debuginterrupt(MemorySegment memorySegment, MemorySegment memorySegment1) {
        memorySegment.set(debuginterrupt$LAYOUT, 56L, memorySegment1);
    }

    public static final AddressLayout debugprotectederror$layout() {
        return debugprotectederror$LAYOUT;
    }

    public static final long debugprotectederror$offset() {
        return 64L;
    }

    public static MemorySegment debugprotectederror(MemorySegment memorySegment) {
        return memorySegment.get(debugprotectederror$LAYOUT, 64L);
    }

    public static void debugprotectederror(
            MemorySegment memorySegment, MemorySegment memorySegment1) {
        memorySegment.set(debugprotectederror$LAYOUT, 64L, memorySegment1);
    }

    public static final AddressLayout onallocate$layout() {
        return onallocate$LAYOUT;
    }

    public static final long onallocate$offset() {
        return 72L;
    }

    public static MemorySegment onallocate(MemorySegment memorySegment) {
        return memorySegment.get(onallocate$LAYOUT, 72L);
    }

    public static void onallocate(MemorySegment memorySegment, MemorySegment memorySegment1) {
        memorySegment.set(onallocate$LAYOUT, 72L, memorySegment1);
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

    public static class debugbreak {
        private static final FunctionDescriptor $DESC =
                FunctionDescriptor.ofVoid(lua_h.C_POINTER, lua_h.C_POINTER);
        private static final MethodHandle UP$MH =
                lua_h.upcallHandle(lua_Callbacks.debugbreak.Function.class, "apply", $DESC);
        private static final MethodHandle DOWN$MH = Linker.nativeLinker().downcallHandle($DESC);

        debugbreak() {}

        public static FunctionDescriptor descriptor() {
            return $DESC;
        }

        public static MemorySegment allocate(
                lua_Callbacks.debugbreak.Function function, Arena arena) {
            return Linker.nativeLinker().upcallStub(UP$MH.bindTo(function), $DESC, arena);
        }

        public static void invoke(
                MemorySegment memorySegment,
                MemorySegment memorySegment1,
                MemorySegment memorySegment2) {
            try {
                DOWN$MH.invokeExact(
                        (MemorySegment) memorySegment,
                        (MemorySegment) memorySegment1,
                        (MemorySegment) memorySegment2);
            } catch (Throwable throwable) {
                throw new AssertionError("should not reach here", throwable);
            }
        }

        public interface Function {
            void apply(MemorySegment memorySegment, MemorySegment memorySegment1);
        }
    }

    public static class debuginterrupt {
        private static final FunctionDescriptor $DESC =
                FunctionDescriptor.ofVoid(lua_h.C_POINTER, lua_h.C_POINTER);
        private static final MethodHandle UP$MH =
                lua_h.upcallHandle(lua_Callbacks.debuginterrupt.Function.class, "apply", $DESC);
        private static final MethodHandle DOWN$MH = Linker.nativeLinker().downcallHandle($DESC);

        debuginterrupt() {}

        public static FunctionDescriptor descriptor() {
            return $DESC;
        }

        public static MemorySegment allocate(
                lua_Callbacks.debuginterrupt.Function function, Arena arena) {
            return Linker.nativeLinker().upcallStub(UP$MH.bindTo(function), $DESC, arena);
        }

        public static void invoke(
                MemorySegment memorySegment,
                MemorySegment memorySegment1,
                MemorySegment memorySegment2) {
            try {
                DOWN$MH.invokeExact(
                        (MemorySegment) memorySegment,
                        (MemorySegment) memorySegment1,
                        (MemorySegment) memorySegment2);
            } catch (Throwable throwable) {
                throw new AssertionError("should not reach here", throwable);
            }
        }

        public interface Function {
            void apply(MemorySegment memorySegment, MemorySegment memorySegment1);
        }
    }

    public static class debugprotectederror {
        private static final FunctionDescriptor $DESC = FunctionDescriptor.ofVoid(lua_h.C_POINTER);
        private static final MethodHandle UP$MH =
                lua_h.upcallHandle(
                        lua_Callbacks.debugprotectederror.Function.class, "apply", $DESC);
        private static final MethodHandle DOWN$MH = Linker.nativeLinker().downcallHandle($DESC);

        debugprotectederror() {}

        public static FunctionDescriptor descriptor() {
            return $DESC;
        }

        public static MemorySegment allocate(
                lua_Callbacks.debugprotectederror.Function function, Arena arena) {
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

    public static class debugstep {
        private static final FunctionDescriptor $DESC =
                FunctionDescriptor.ofVoid(lua_h.C_POINTER, lua_h.C_POINTER);
        private static final MethodHandle UP$MH =
                lua_h.upcallHandle(lua_Callbacks.debugstep.Function.class, "apply", $DESC);
        private static final MethodHandle DOWN$MH = Linker.nativeLinker().downcallHandle($DESC);

        debugstep() {}

        public static FunctionDescriptor descriptor() {
            return $DESC;
        }

        public static MemorySegment allocate(
                lua_Callbacks.debugstep.Function function, Arena arena) {
            return Linker.nativeLinker().upcallStub(UP$MH.bindTo(function), $DESC, arena);
        }

        public static void invoke(
                MemorySegment memorySegment,
                MemorySegment memorySegment1,
                MemorySegment memorySegment2) {
            try {
                DOWN$MH.invokeExact(
                        (MemorySegment) memorySegment,
                        (MemorySegment) memorySegment1,
                        (MemorySegment) memorySegment2);
            } catch (Throwable throwable) {
                throw new AssertionError("should not reach here", throwable);
            }
        }

        public interface Function {
            void apply(MemorySegment memorySegment, MemorySegment memorySegment1);
        }
    }

    public static class interrupt {
        private static final FunctionDescriptor $DESC =
                FunctionDescriptor.ofVoid(lua_h.C_POINTER, lua_h.C_INT);
        private static final MethodHandle UP$MH =
                lua_h.upcallHandle(lua_Callbacks.interrupt.Function.class, "apply", $DESC);
        private static final MethodHandle DOWN$MH = Linker.nativeLinker().downcallHandle($DESC);

        interrupt() {}

        public static FunctionDescriptor descriptor() {
            return $DESC;
        }

        public static MemorySegment allocate(
                lua_Callbacks.interrupt.Function function, Arena arena) {
            return Linker.nativeLinker().upcallStub(UP$MH.bindTo(function), $DESC, arena);
        }

        public static void invoke(
                MemorySegment memorySegment, MemorySegment memorySegment1, int i) {
            try {
                DOWN$MH.invokeExact(
                        (MemorySegment) memorySegment, (MemorySegment) memorySegment1, (int) i);
            } catch (Throwable throwable) {
                throw new AssertionError("should not reach here", throwable);
            }
        }

        public interface Function {
            void apply(MemorySegment memorySegment, int i);
        }
    }

    public static class onallocate {
        private static final FunctionDescriptor $DESC =
                FunctionDescriptor.ofVoid(lua_h.C_POINTER, lua_h.C_LONG, lua_h.C_LONG);
        private static final MethodHandle UP$MH =
                lua_h.upcallHandle(lua_Callbacks.onallocate.Function.class, "apply", $DESC);
        private static final MethodHandle DOWN$MH = Linker.nativeLinker().downcallHandle($DESC);

        onallocate() {}

        public static FunctionDescriptor descriptor() {
            return $DESC;
        }

        public static MemorySegment allocate(
                lua_Callbacks.onallocate.Function function, Arena arena) {
            return Linker.nativeLinker().upcallStub(UP$MH.bindTo(function), $DESC, arena);
        }

        public static void invoke(
                MemorySegment memorySegment, MemorySegment memorySegment1, long l, long m) {
            try {
                DOWN$MH.invokeExact(
                        (MemorySegment) memorySegment,
                        (MemorySegment) memorySegment1,
                        (long) l,
                        (long) m);
            } catch (Throwable throwable) {
                throw new AssertionError("should not reach here", throwable);
            }
        }

        public interface Function {
            void apply(MemorySegment memorySegment, long l, long m);
        }
    }

    public static class panic {
        private static final FunctionDescriptor $DESC =
                FunctionDescriptor.ofVoid(lua_h.C_POINTER, lua_h.C_INT);
        private static final MethodHandle UP$MH =
                lua_h.upcallHandle(lua_Callbacks.panic.Function.class, "apply", $DESC);
        private static final MethodHandle DOWN$MH = Linker.nativeLinker().downcallHandle($DESC);

        panic() {}

        public static FunctionDescriptor descriptor() {
            return $DESC;
        }

        public static MemorySegment allocate(lua_Callbacks.panic.Function function, Arena arena) {
            return Linker.nativeLinker().upcallStub(UP$MH.bindTo(function), $DESC, arena);
        }

        public static void invoke(
                MemorySegment memorySegment, MemorySegment memorySegment1, int i) {
            try {
                DOWN$MH.invokeExact(
                        (MemorySegment) memorySegment, (MemorySegment) memorySegment1, (int) i);
            } catch (Throwable throwable) {
                throw new AssertionError("should not reach here", throwable);
            }
        }

        public interface Function {
            void apply(MemorySegment memorySegment, int i);
        }
    }

    public static class useratom {
        private static final FunctionDescriptor $DESC =
                FunctionDescriptor.of(
                        lua_h.C_SHORT, lua_h.C_POINTER, lua_h.C_POINTER, lua_h.C_LONG);
        private static final MethodHandle UP$MH =
                lua_h.upcallHandle(lua_Callbacks.useratom.Function.class, "apply", $DESC);
        private static final MethodHandle DOWN$MH = Linker.nativeLinker().downcallHandle($DESC);

        useratom() {}

        public static FunctionDescriptor descriptor() {
            return $DESC;
        }

        public static MemorySegment allocate(
                lua_Callbacks.useratom.Function function, Arena arena) {
            return Linker.nativeLinker().upcallStub(UP$MH.bindTo(function), $DESC, arena);
        }

        public static short invoke(
                MemorySegment memorySegment,
                MemorySegment memorySegment1,
                MemorySegment memorySegment2,
                long l) {
            try {
                return (short)
                        DOWN$MH.invokeExact(
                                (MemorySegment) memorySegment,
                                (MemorySegment) memorySegment1,
                                (MemorySegment) memorySegment2,
                                (long) l);
            } catch (Throwable throwable) {
                throw new AssertionError("should not reach here", throwable);
            }
        }

        public interface Function {
            short apply(MemorySegment memorySegment, MemorySegment memorySegment1, long l);
        }
    }

    public static class userthread {
        private static final FunctionDescriptor $DESC =
                FunctionDescriptor.ofVoid(lua_h.C_POINTER, lua_h.C_POINTER);
        private static final MethodHandle UP$MH =
                lua_h.upcallHandle(lua_Callbacks.userthread.Function.class, "apply", $DESC);
        private static final MethodHandle DOWN$MH = Linker.nativeLinker().downcallHandle($DESC);

        userthread() {}

        public static FunctionDescriptor descriptor() {
            return $DESC;
        }

        public static MemorySegment allocate(
                lua_Callbacks.userthread.Function function, Arena arena) {
            return Linker.nativeLinker().upcallStub(UP$MH.bindTo(function), $DESC, arena);
        }

        public static void invoke(
                MemorySegment memorySegment,
                MemorySegment memorySegment1,
                MemorySegment memorySegment2) {
            try {
                DOWN$MH.invokeExact(
                        (MemorySegment) memorySegment,
                        (MemorySegment) memorySegment1,
                        (MemorySegment) memorySegment2);
            } catch (Throwable throwable) {
                throw new AssertionError("should not reach here", throwable);
            }
        }

        public interface Function {
            void apply(MemorySegment memorySegment, MemorySegment memorySegment1);
        }
    }
}
