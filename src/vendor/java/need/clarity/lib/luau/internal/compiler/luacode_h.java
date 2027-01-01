package need.clarity.lib.luau.internal.compiler;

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

public class luacode_h {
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

    luacode_h() {}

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

    public static FunctionDescriptor luau_compile$descriptor() {
        return luacode_h.luau_compile.DESC;
    }

    public static MethodHandle luau_compile$handle() {
        return luacode_h.luau_compile.HANDLE;
    }

    public static MemorySegment luau_compile$address() {
        return luacode_h.luau_compile.ADDR;
    }

    public static MemorySegment luau_compile(
            MemorySegment memorySegment,
            long l,
            MemorySegment memorySegment1,
            MemorySegment memorySegment2) {
        MethodHandle methodHandle = luacode_h.luau_compile.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luau_compile", memorySegment, l, memorySegment1, memorySegment2);
            }

            return (MemorySegment)
                    methodHandle.invokeExact(
                            (MemorySegment) memorySegment,
                            (long) l,
                            (MemorySegment) memorySegment1,
                            (MemorySegment) memorySegment2);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luau_set_compile_constant_nil$descriptor() {
        return luacode_h.luau_set_compile_constant_nil.DESC;
    }

    public static MethodHandle luau_set_compile_constant_nil$handle() {
        return luacode_h.luau_set_compile_constant_nil.HANDLE;
    }

    public static MemorySegment luau_set_compile_constant_nil$address() {
        return luacode_h.luau_set_compile_constant_nil.ADDR;
    }

    public static void luau_set_compile_constant_nil(MemorySegment memorySegment) {
        MethodHandle methodHandle = luacode_h.luau_set_compile_constant_nil.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luau_set_compile_constant_nil", memorySegment);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luau_set_compile_constant_boolean$descriptor() {
        return luacode_h.luau_set_compile_constant_boolean.DESC;
    }

    public static MethodHandle luau_set_compile_constant_boolean$handle() {
        return luacode_h.luau_set_compile_constant_boolean.HANDLE;
    }

    public static MemorySegment luau_set_compile_constant_boolean$address() {
        return luacode_h.luau_set_compile_constant_boolean.ADDR;
    }

    public static void luau_set_compile_constant_boolean(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = luacode_h.luau_set_compile_constant_boolean.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luau_set_compile_constant_boolean", memorySegment, i);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luau_set_compile_constant_number$descriptor() {
        return luacode_h.luau_set_compile_constant_number.DESC;
    }

    public static MethodHandle luau_set_compile_constant_number$handle() {
        return luacode_h.luau_set_compile_constant_number.HANDLE;
    }

    public static MemorySegment luau_set_compile_constant_number$address() {
        return luacode_h.luau_set_compile_constant_number.ADDR;
    }

    public static void luau_set_compile_constant_number(MemorySegment memorySegment, double d) {
        MethodHandle methodHandle = luacode_h.luau_set_compile_constant_number.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luau_set_compile_constant_number", memorySegment, d);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment, (double) d);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luau_set_compile_constant_integer64$descriptor() {
        return luacode_h.luau_set_compile_constant_integer64.DESC;
    }

    public static MethodHandle luau_set_compile_constant_integer64$handle() {
        return luacode_h.luau_set_compile_constant_integer64.HANDLE;
    }

    public static MemorySegment luau_set_compile_constant_integer64$address() {
        return luacode_h.luau_set_compile_constant_integer64.ADDR;
    }

    public static void luau_set_compile_constant_integer64(MemorySegment memorySegment, long l) {
        MethodHandle methodHandle = luacode_h.luau_set_compile_constant_integer64.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luau_set_compile_constant_integer64", memorySegment, l);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment, (long) l);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luau_set_compile_constant_vector$descriptor() {
        return luacode_h.luau_set_compile_constant_vector.DESC;
    }

    public static MethodHandle luau_set_compile_constant_vector$handle() {
        return luacode_h.luau_set_compile_constant_vector.HANDLE;
    }

    public static MemorySegment luau_set_compile_constant_vector$address() {
        return luacode_h.luau_set_compile_constant_vector.ADDR;
    }

    public static void luau_set_compile_constant_vector(
            MemorySegment memorySegment, float f, float g, float h, float i) {
        MethodHandle methodHandle = luacode_h.luau_set_compile_constant_vector.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luau_set_compile_constant_vector", memorySegment, f, g, h, i);
            }

            methodHandle.invokeExact(
                    (MemorySegment) memorySegment, (float) f, (float) g, (float) h, (float) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luau_set_compile_constant_string$descriptor() {
        return luacode_h.luau_set_compile_constant_string.DESC;
    }

    public static MethodHandle luau_set_compile_constant_string$handle() {
        return luacode_h.luau_set_compile_constant_string.HANDLE;
    }

    public static MemorySegment luau_set_compile_constant_string$address() {
        return luacode_h.luau_set_compile_constant_string.ADDR;
    }

    public static void luau_set_compile_constant_string(
            MemorySegment memorySegment, MemorySegment memorySegment1, long l) {
        MethodHandle methodHandle = luacode_h.luau_set_compile_constant_string.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luau_set_compile_constant_string", memorySegment, memorySegment1, l);
            }

            methodHandle.invokeExact(
                    (MemorySegment) memorySegment, (MemorySegment) memorySegment1, (long) l);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    private static class luau_compile {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(
                        luacode_h.C_POINTER,
                        luacode_h.C_POINTER,
                        luacode_h.C_LONG,
                        luacode_h.C_POINTER,
                        luacode_h.C_POINTER);
        public static final MemorySegment ADDR = luacode_h.findOrThrow("luau_compile");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luau_set_compile_constant_boolean {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(luacode_h.C_POINTER, luacode_h.C_INT);
        public static final MemorySegment ADDR =
                luacode_h.findOrThrow("luau_set_compile_constant_boolean");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luau_set_compile_constant_integer64 {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(luacode_h.C_POINTER, luacode_h.C_LONG);
        public static final MemorySegment ADDR =
                luacode_h.findOrThrow("luau_set_compile_constant_integer64");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luau_set_compile_constant_nil {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(luacode_h.C_POINTER);
        public static final MemorySegment ADDR =
                luacode_h.findOrThrow("luau_set_compile_constant_nil");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luau_set_compile_constant_number {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(luacode_h.C_POINTER, luacode_h.C_DOUBLE);
        public static final MemorySegment ADDR =
                luacode_h.findOrThrow("luau_set_compile_constant_number");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luau_set_compile_constant_string {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(
                        luacode_h.C_POINTER, luacode_h.C_POINTER, luacode_h.C_LONG);
        public static final MemorySegment ADDR =
                luacode_h.findOrThrow("luau_set_compile_constant_string");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luau_set_compile_constant_vector {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(
                        luacode_h.C_POINTER,
                        luacode_h.C_FLOAT,
                        luacode_h.C_FLOAT,
                        luacode_h.C_FLOAT,
                        luacode_h.C_FLOAT);
        public static final MemorySegment ADDR =
                luacode_h.findOrThrow("luau_set_compile_constant_vector");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }
}
