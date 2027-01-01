package need.clarity.lib.luau.internal.vm;

import java.lang.foreign.AddressLayout;
import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.GroupLayout;
import java.lang.foreign.Linker;
import java.lang.foreign.MemoryLayout;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.PaddingLayout;
import java.lang.foreign.SequenceLayout;
import java.lang.foreign.StructLayout;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.foreign.ValueLayout.OfBoolean;
import java.lang.foreign.ValueLayout.OfByte;
import java.lang.foreign.ValueLayout.OfDouble;
import java.lang.foreign.ValueLayout.OfFloat;
import java.lang.foreign.ValueLayout.OfInt;
import java.lang.foreign.ValueLayout.OfLong;
import java.lang.foreign.ValueLayout.OfShort;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.util.Arrays;
import java.util.stream.Collectors;

public class luajitinliner_h {
    static final Arena LIBRARY_ARENA = Arena.ofAuto();
    static final boolean TRACE_DOWNCALLS = Boolean.getBoolean("jextract.trace.downcalls");
    static final SymbolLookup SYMBOL_LOOKUP =
            SymbolLookup.loaderLookup().or(Linker.nativeLinker().defaultLookup());
    public static final OfBoolean C_BOOL = ValueLayout.JAVA_BOOLEAN;
    public static final OfByte C_CHAR = ValueLayout.JAVA_BYTE;
    public static final OfShort C_SHORT = ValueLayout.JAVA_SHORT;
    public static final OfInt C_INT = ValueLayout.JAVA_INT;
    public static final OfLong C_LONG_LONG = ValueLayout.JAVA_LONG;
    public static final OfFloat C_FLOAT = ValueLayout.JAVA_FLOAT;
    public static final OfDouble C_DOUBLE = ValueLayout.JAVA_DOUBLE;
    public static final AddressLayout C_POINTER =
            ValueLayout.ADDRESS.withTargetLayout(
                    MemoryLayout.sequenceLayout(Long.MAX_VALUE, ValueLayout.JAVA_BYTE));
    public static final OfLong C_LONG = ValueLayout.JAVA_LONG;

    luajitinliner_h() {}

    static void traceDowncall(String string, Object... objects) {
        String string1 =
                Arrays.stream(objects).map(Object::toString).collect(Collectors.joining(", "));
        System.out.printf("%s(%s)\n", string, string1);
    }

    static MemorySegment findOrThrow(String string) {
        return SYMBOL_LOOKUP
                .find(string)
                .orElseThrow(() -> new UnsatisfiedLinkError("unresolved symbol: " + string));
    }

    static MethodHandle upcallHandle(
            Class class_, String string, FunctionDescriptor functionDescriptor) {
        try {
            return MethodHandles.lookup()
                    .findVirtual(class_, string, functionDescriptor.toMethodType());
        } catch (ReflectiveOperationException reflectiveOperationException) {
            throw new AssertionError(reflectiveOperationException);
        }
    }

    static MemoryLayout align(MemoryLayout memoryLayout, long l) {
        return switch (memoryLayout) {
            case PaddingLayout paddingLayout -> paddingLayout;
            case ValueLayout valueLayout -> valueLayout.withByteAlignment(l);
            case GroupLayout groupLayout -> {
                MemoryLayout[] memoryLayouts =
                        groupLayout.memberLayouts().stream()
                                .map(memoryLayout1 -> align(memoryLayout1, l))
                                .toArray(MemoryLayout[]::new);
                yield groupLayout instanceof StructLayout
                        ? MemoryLayout.structLayout(memoryLayouts)
                        : MemoryLayout.unionLayout(memoryLayouts);
            }
            case SequenceLayout sequenceLayout ->
                    MemoryLayout.sequenceLayout(
                            sequenceLayout.elementCount(),
                            align(sequenceLayout.elementLayout(), l));
            default -> throw new MatchException(null, null);
        };
    }

    public static FunctionDescriptor luau_enable_jit_inliner$descriptor() {
        return luajitinliner_h.luau_enable_jit_inliner.DESC;
    }

    public static MethodHandle luau_enable_jit_inliner$handle() {
        return luajitinliner_h.luau_enable_jit_inliner.HANDLE;
    }

    public static MemorySegment luau_enable_jit_inliner$address() {
        return luajitinliner_h.luau_enable_jit_inliner.ADDR;
    }

    public static void luau_enable_jit_inliner(MemorySegment memorySegment) {
        MethodHandle methodHandle = luajitinliner_h.luau_enable_jit_inliner.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luau_enable_jit_inliner", memorySegment);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luau_disable_jit_inliner$descriptor() {
        return luajitinliner_h.luau_disable_jit_inliner.DESC;
    }

    public static MethodHandle luau_disable_jit_inliner$handle() {
        return luajitinliner_h.luau_disable_jit_inliner.HANDLE;
    }

    public static MemorySegment luau_disable_jit_inliner$address() {
        return luajitinliner_h.luau_disable_jit_inliner.ADDR;
    }

    public static void luau_disable_jit_inliner(MemorySegment memorySegment) {
        MethodHandle methodHandle = luajitinliner_h.luau_disable_jit_inliner.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luau_disable_jit_inliner", memorySegment);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    private static class luau_disable_jit_inliner {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(luajitinliner_h.C_POINTER);
        public static final MemorySegment ADDR =
                luajitinliner_h.findOrThrow("luau_disable_jit_inliner");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luau_enable_jit_inliner {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(luajitinliner_h.C_POINTER);
        public static final MemorySegment ADDR =
                luajitinliner_h.findOrThrow("luau_enable_jit_inliner");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }
}
