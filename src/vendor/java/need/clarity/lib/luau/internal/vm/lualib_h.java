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

public class lualib_h {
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

    lualib_h() {}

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

    public static FunctionDescriptor luaL_optboolean$descriptor() {
        return lualib_h.luaL_optboolean.DESC;
    }

    public static MethodHandle luaL_optboolean$handle() {
        return lualib_h.luaL_optboolean.HANDLE;
    }

    public static MemorySegment luaL_optboolean$address() {
        return lualib_h.luaL_optboolean.ADDR;
    }

    public static int luaL_optboolean(MemorySegment memorySegment, int i, int j) {
        MethodHandle methodHandle = lualib_h.luaL_optboolean.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaL_optboolean", memorySegment, i, j);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i, (int) j);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaopen_base$descriptor() {
        return lualib_h.luaopen_base.DESC;
    }

    public static MethodHandle luaopen_base$handle() {
        return lualib_h.luaopen_base.HANDLE;
    }

    public static MemorySegment luaopen_base$address() {
        return lualib_h.luaopen_base.ADDR;
    }

    public static int luaopen_base(MemorySegment memorySegment) {
        MethodHandle methodHandle = lualib_h.luaopen_base.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaopen_base", memorySegment);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaopen_coroutine$descriptor() {
        return lualib_h.luaopen_coroutine.DESC;
    }

    public static MethodHandle luaopen_coroutine$handle() {
        return lualib_h.luaopen_coroutine.HANDLE;
    }

    public static MemorySegment luaopen_coroutine$address() {
        return lualib_h.luaopen_coroutine.ADDR;
    }

    public static int luaopen_coroutine(MemorySegment memorySegment) {
        MethodHandle methodHandle = lualib_h.luaopen_coroutine.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaopen_coroutine", memorySegment);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaopen_table$descriptor() {
        return lualib_h.luaopen_table.DESC;
    }

    public static MethodHandle luaopen_table$handle() {
        return lualib_h.luaopen_table.HANDLE;
    }

    public static MemorySegment luaopen_table$address() {
        return lualib_h.luaopen_table.ADDR;
    }

    public static int luaopen_table(MemorySegment memorySegment) {
        MethodHandle methodHandle = lualib_h.luaopen_table.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaopen_table", memorySegment);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaopen_os$descriptor() {
        return lualib_h.luaopen_os.DESC;
    }

    public static MethodHandle luaopen_os$handle() {
        return lualib_h.luaopen_os.HANDLE;
    }

    public static MemorySegment luaopen_os$address() {
        return lualib_h.luaopen_os.ADDR;
    }

    public static int luaopen_os(MemorySegment memorySegment) {
        MethodHandle methodHandle = lualib_h.luaopen_os.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaopen_os", memorySegment);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaopen_string$descriptor() {
        return lualib_h.luaopen_string.DESC;
    }

    public static MethodHandle luaopen_string$handle() {
        return lualib_h.luaopen_string.HANDLE;
    }

    public static MemorySegment luaopen_string$address() {
        return lualib_h.luaopen_string.ADDR;
    }

    public static int luaopen_string(MemorySegment memorySegment) {
        MethodHandle methodHandle = lualib_h.luaopen_string.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaopen_string", memorySegment);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaopen_bit32$descriptor() {
        return lualib_h.luaopen_bit32.DESC;
    }

    public static MethodHandle luaopen_bit32$handle() {
        return lualib_h.luaopen_bit32.HANDLE;
    }

    public static MemorySegment luaopen_bit32$address() {
        return lualib_h.luaopen_bit32.ADDR;
    }

    public static int luaopen_bit32(MemorySegment memorySegment) {
        MethodHandle methodHandle = lualib_h.luaopen_bit32.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaopen_bit32", memorySegment);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaopen_buffer$descriptor() {
        return lualib_h.luaopen_buffer.DESC;
    }

    public static MethodHandle luaopen_buffer$handle() {
        return lualib_h.luaopen_buffer.HANDLE;
    }

    public static MemorySegment luaopen_buffer$address() {
        return lualib_h.luaopen_buffer.ADDR;
    }

    public static int luaopen_buffer(MemorySegment memorySegment) {
        MethodHandle methodHandle = lualib_h.luaopen_buffer.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaopen_buffer", memorySegment);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaopen_utf8$descriptor() {
        return lualib_h.luaopen_utf8.DESC;
    }

    public static MethodHandle luaopen_utf8$handle() {
        return lualib_h.luaopen_utf8.HANDLE;
    }

    public static MemorySegment luaopen_utf8$address() {
        return lualib_h.luaopen_utf8.ADDR;
    }

    public static int luaopen_utf8(MemorySegment memorySegment) {
        MethodHandle methodHandle = lualib_h.luaopen_utf8.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaopen_utf8", memorySegment);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaopen_class$descriptor() {
        return lualib_h.luaopen_class.DESC;
    }

    public static MethodHandle luaopen_class$handle() {
        return lualib_h.luaopen_class.HANDLE;
    }

    public static MemorySegment luaopen_class$address() {
        return lualib_h.luaopen_class.ADDR;
    }

    public static int luaopen_class(MemorySegment memorySegment) {
        MethodHandle methodHandle = lualib_h.luaopen_class.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaopen_class", memorySegment);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaopen_math$descriptor() {
        return lualib_h.luaopen_math.DESC;
    }

    public static MethodHandle luaopen_math$handle() {
        return lualib_h.luaopen_math.HANDLE;
    }

    public static MemorySegment luaopen_math$address() {
        return lualib_h.luaopen_math.ADDR;
    }

    public static int luaopen_math(MemorySegment memorySegment) {
        MethodHandle methodHandle = lualib_h.luaopen_math.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaopen_math", memorySegment);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaopen_debug$descriptor() {
        return lualib_h.luaopen_debug.DESC;
    }

    public static MethodHandle luaopen_debug$handle() {
        return lualib_h.luaopen_debug.HANDLE;
    }

    public static MemorySegment luaopen_debug$address() {
        return lualib_h.luaopen_debug.ADDR;
    }

    public static int luaopen_debug(MemorySegment memorySegment) {
        MethodHandle methodHandle = lualib_h.luaopen_debug.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaopen_debug", memorySegment);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaopen_vector$descriptor() {
        return lualib_h.luaopen_vector.DESC;
    }

    public static MethodHandle luaopen_vector$handle() {
        return lualib_h.luaopen_vector.HANDLE;
    }

    public static MemorySegment luaopen_vector$address() {
        return lualib_h.luaopen_vector.ADDR;
    }

    public static int luaopen_vector(MemorySegment memorySegment) {
        MethodHandle methodHandle = lualib_h.luaopen_vector.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaopen_vector", memorySegment);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaopen_integer$descriptor() {
        return lualib_h.luaopen_integer.DESC;
    }

    public static MethodHandle luaopen_integer$handle() {
        return lualib_h.luaopen_integer.HANDLE;
    }

    public static MemorySegment luaopen_integer$address() {
        return lualib_h.luaopen_integer.ADDR;
    }

    public static int luaopen_integer(MemorySegment memorySegment) {
        MethodHandle methodHandle = lualib_h.luaopen_integer.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaopen_integer", memorySegment);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaL_openlibs$descriptor() {
        return lualib_h.luaL_openlibs.DESC;
    }

    public static MethodHandle luaL_openlibs$handle() {
        return lualib_h.luaL_openlibs.HANDLE;
    }

    public static MemorySegment luaL_openlibs$address() {
        return lualib_h.luaL_openlibs.ADDR;
    }

    public static void luaL_openlibs(MemorySegment memorySegment) {
        MethodHandle methodHandle = lualib_h.luaL_openlibs.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaL_openlibs", memorySegment);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaL_sandbox$descriptor() {
        return lualib_h.luaL_sandbox.DESC;
    }

    public static MethodHandle luaL_sandbox$handle() {
        return lualib_h.luaL_sandbox.HANDLE;
    }

    public static MemorySegment luaL_sandbox$address() {
        return lualib_h.luaL_sandbox.ADDR;
    }

    public static void luaL_sandbox(MemorySegment memorySegment) {
        MethodHandle methodHandle = lualib_h.luaL_sandbox.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaL_sandbox", memorySegment);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaL_sandboxthread$descriptor() {
        return lualib_h.luaL_sandboxthread.DESC;
    }

    public static MethodHandle luaL_sandboxthread$handle() {
        return lualib_h.luaL_sandboxthread.HANDLE;
    }

    public static MemorySegment luaL_sandboxthread$address() {
        return lualib_h.luaL_sandboxthread.ADDR;
    }

    public static void luaL_sandboxthread(MemorySegment memorySegment) {
        MethodHandle methodHandle = lualib_h.luaL_sandboxthread.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaL_sandboxthread", memorySegment);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    private static class luaL_openlibs {
        public static final FunctionDescriptor DESC = FunctionDescriptor.ofVoid(lualib_h.C_POINTER);
        public static final MemorySegment ADDR = lualib_h.findOrThrow("luaL_openlibs");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaL_optboolean {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(
                        lualib_h.C_INT, lualib_h.C_POINTER, lualib_h.C_INT, lualib_h.C_INT);
        public static final MemorySegment ADDR = lualib_h.findOrThrow("luaL_optboolean");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaL_sandbox {
        public static final FunctionDescriptor DESC = FunctionDescriptor.ofVoid(lualib_h.C_POINTER);
        public static final MemorySegment ADDR = lualib_h.findOrThrow("luaL_sandbox");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaL_sandboxthread {
        public static final FunctionDescriptor DESC = FunctionDescriptor.ofVoid(lualib_h.C_POINTER);
        public static final MemorySegment ADDR = lualib_h.findOrThrow("luaL_sandboxthread");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaopen_base {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lualib_h.C_INT, lualib_h.C_POINTER);
        public static final MemorySegment ADDR = lualib_h.findOrThrow("luaopen_base");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaopen_bit32 {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lualib_h.C_INT, lualib_h.C_POINTER);
        public static final MemorySegment ADDR = lualib_h.findOrThrow("luaopen_bit32");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaopen_buffer {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lualib_h.C_INT, lualib_h.C_POINTER);
        public static final MemorySegment ADDR = lualib_h.findOrThrow("luaopen_buffer");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaopen_class {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lualib_h.C_INT, lualib_h.C_POINTER);
        public static final MemorySegment ADDR = lualib_h.findOrThrow("luaopen_class");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaopen_coroutine {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lualib_h.C_INT, lualib_h.C_POINTER);
        public static final MemorySegment ADDR = lualib_h.findOrThrow("luaopen_coroutine");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaopen_debug {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lualib_h.C_INT, lualib_h.C_POINTER);
        public static final MemorySegment ADDR = lualib_h.findOrThrow("luaopen_debug");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaopen_integer {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lualib_h.C_INT, lualib_h.C_POINTER);
        public static final MemorySegment ADDR = lualib_h.findOrThrow("luaopen_integer");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaopen_math {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lualib_h.C_INT, lualib_h.C_POINTER);
        public static final MemorySegment ADDR = lualib_h.findOrThrow("luaopen_math");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaopen_os {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lualib_h.C_INT, lualib_h.C_POINTER);
        public static final MemorySegment ADDR = lualib_h.findOrThrow("luaopen_os");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaopen_string {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lualib_h.C_INT, lualib_h.C_POINTER);
        public static final MemorySegment ADDR = lualib_h.findOrThrow("luaopen_string");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaopen_table {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lualib_h.C_INT, lualib_h.C_POINTER);
        public static final MemorySegment ADDR = lualib_h.findOrThrow("luaopen_table");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaopen_utf8 {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lualib_h.C_INT, lualib_h.C_POINTER);
        public static final MemorySegment ADDR = lualib_h.findOrThrow("luaopen_utf8");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaopen_vector {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lualib_h.C_INT, lualib_h.C_POINTER);
        public static final MemorySegment ADDR = lualib_h.findOrThrow("luaopen_vector");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }
}
