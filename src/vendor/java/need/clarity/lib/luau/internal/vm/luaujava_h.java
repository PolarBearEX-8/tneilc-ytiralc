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

public class luaujava_h {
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

    luaujava_h() {}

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

    public static FunctionDescriptor lua_xmove$descriptor() {
        return luaujava_h.lua_xmove.DESC;
    }

    public static MethodHandle lua_xmove$handle() {
        return luaujava_h.lua_xmove.HANDLE;
    }

    public static MemorySegment lua_xmove$address() {
        return luaujava_h.lua_xmove.ADDR;
    }

    public static void lua_xmove(MemorySegment memorySegment, MemorySegment memorySegment1, int i) {
        MethodHandle methodHandle = luaujava_h.lua_xmove.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_xmove", memorySegment, memorySegment1, i);
            }

            methodHandle.invokeExact(
                    (MemorySegment) memorySegment, (MemorySegment) memorySegment1, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_xpush$descriptor() {
        return luaujava_h.lua_xpush.DESC;
    }

    public static MethodHandle lua_xpush$handle() {
        return luaujava_h.lua_xpush.HANDLE;
    }

    public static MemorySegment lua_xpush$address() {
        return luaujava_h.lua_xpush.ADDR;
    }

    public static void lua_xpush(MemorySegment memorySegment, MemorySegment memorySegment1, int i) {
        MethodHandle methodHandle = luaujava_h.lua_xpush.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_xpush", memorySegment, memorySegment1, i);
            }

            methodHandle.invokeExact(
                    (MemorySegment) memorySegment, (MemorySegment) memorySegment1, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_setflagsdefault$descriptor() {
        return luaujava_h.luaW_setflagsdefault.DESC;
    }

    public static MethodHandle luaW_setflagsdefault$handle() {
        return luaujava_h.luaW_setflagsdefault.HANDLE;
    }

    public static MemorySegment luaW_setflagsdefault$address() {
        return luaujava_h.luaW_setflagsdefault.ADDR;
    }

    public static void luaW_setflagsdefault() {
        MethodHandle methodHandle = luaujava_h.luaW_setflagsdefault.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_setflagsdefault");
            }

            methodHandle.invokeExact();
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_getstatus$descriptor() {
        return luaujava_h.luaW_getstatus.DESC;
    }

    public static MethodHandle luaW_getstatus$handle() {
        return luaujava_h.luaW_getstatus.HANDLE;
    }

    public static MemorySegment luaW_getstatus$address() {
        return luaujava_h.luaW_getstatus.ADDR;
    }

    public static int luaW_getstatus(MemorySegment memorySegment) {
        MethodHandle methodHandle = luaujava_h.luaW_getstatus.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_getstatus", memorySegment);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_assertconf_log$descriptor() {
        return luaujava_h.luaW_assertconf_log.DESC;
    }

    public static MethodHandle luaW_assertconf_log$handle() {
        return luaujava_h.luaW_assertconf_log.HANDLE;
    }

    public static MemorySegment luaW_assertconf_log$address() {
        return luaujava_h.luaW_assertconf_log.ADDR;
    }

    public static void luaW_assertconf_log() {
        MethodHandle methodHandle = luaujava_h.luaW_assertconf_log.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_assertconf_log");
            }

            methodHandle.invokeExact();
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_assertconf_dump$descriptor() {
        return luaujava_h.luaW_assertconf_dump.DESC;
    }

    public static MethodHandle luaW_assertconf_dump$handle() {
        return luaujava_h.luaW_assertconf_dump.HANDLE;
    }

    public static MemorySegment luaW_assertconf_dump$address() {
        return luaujava_h.luaW_assertconf_dump.ADDR;
    }

    public static void luaW_assertconf_dump() {
        MethodHandle methodHandle = luaujava_h.luaW_assertconf_dump.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_assertconf_dump");
            }

            methodHandle.invokeExact();
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_codegen_compile$descriptor() {
        return luaujava_h.luaW_codegen_compile.DESC;
    }

    public static MethodHandle luaW_codegen_compile$handle() {
        return luaujava_h.luaW_codegen_compile.HANDLE;
    }

    public static MemorySegment luaW_codegen_compile$address() {
        return luaujava_h.luaW_codegen_compile.ADDR;
    }

    public static int luaW_codegen_compile(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = luaujava_h.luaW_codegen_compile.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_codegen_compile", memorySegment, i);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_isinlined$descriptor() {
        return luaujava_h.luaW_isinlined.DESC;
    }

    public static MethodHandle luaW_isinlined$handle() {
        return luaujava_h.luaW_isinlined.HANDLE;
    }

    public static MemorySegment luaW_isinlined$address() {
        return luaujava_h.luaW_isinlined.ADDR;
    }

    public static int luaW_isinlined(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = luaujava_h.luaW_isinlined.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_isinlined", memorySegment, i);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_newstate$descriptor() {
        return luaujava_h.luaW_newstate.DESC;
    }

    public static MethodHandle luaW_newstate$handle() {
        return luaujava_h.luaW_newstate.HANDLE;
    }

    public static MemorySegment luaW_newstate$address() {
        return luaujava_h.luaW_newstate.ADDR;
    }

    public static MemorySegment luaW_newstate(MemorySegment memorySegment) {
        MethodHandle methodHandle = luaujava_h.luaW_newstate.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_newstate", memorySegment);
            }

            return (MemorySegment) methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_newthread$descriptor() {
        return luaujava_h.luaW_newthread.DESC;
    }

    public static MethodHandle luaW_newthread$handle() {
        return luaujava_h.luaW_newthread.HANDLE;
    }

    public static MemorySegment luaW_newthread$address() {
        return luaujava_h.luaW_newthread.ADDR;
    }

    public static MemorySegment luaW_newthread(MemorySegment memorySegment) {
        MethodHandle methodHandle = luaujava_h.luaW_newthread.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_newthread", memorySegment);
            }

            return (MemorySegment) methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_resetthread$descriptor() {
        return luaujava_h.luaW_resetthread.DESC;
    }

    public static MethodHandle luaW_resetthread$handle() {
        return luaujava_h.luaW_resetthread.HANDLE;
    }

    public static MemorySegment luaW_resetthread$address() {
        return luaujava_h.luaW_resetthread.ADDR;
    }

    public static void luaW_resetthread(MemorySegment memorySegment) {
        MethodHandle methodHandle = luaujava_h.luaW_resetthread.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_resetthread", memorySegment);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_equal$descriptor() {
        return luaujava_h.luaW_equal.DESC;
    }

    public static MethodHandle luaW_equal$handle() {
        return luaujava_h.luaW_equal.HANDLE;
    }

    public static MemorySegment luaW_equal$address() {
        return luaujava_h.luaW_equal.ADDR;
    }

    public static int luaW_equal(MemorySegment memorySegment, int i, int j) {
        MethodHandle methodHandle = luaujava_h.luaW_equal.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_equal", memorySegment, i, j);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i, (int) j);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_lessthan$descriptor() {
        return luaujava_h.luaW_lessthan.DESC;
    }

    public static MethodHandle luaW_lessthan$handle() {
        return luaujava_h.luaW_lessthan.HANDLE;
    }

    public static MemorySegment luaW_lessthan$address() {
        return luaujava_h.luaW_lessthan.ADDR;
    }

    public static int luaW_lessthan(MemorySegment memorySegment, int i, int j) {
        MethodHandle methodHandle = luaujava_h.luaW_lessthan.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_lessthan", memorySegment, i, j);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i, (int) j);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_tolstring$descriptor() {
        return luaujava_h.luaW_tolstring.DESC;
    }

    public static MethodHandle luaW_tolstring$handle() {
        return luaujava_h.luaW_tolstring.HANDLE;
    }

    public static MemorySegment luaW_tolstring$address() {
        return luaujava_h.luaW_tolstring.ADDR;
    }

    public static MemorySegment luaW_tolstring(
            MemorySegment memorySegment, int i, MemorySegment memorySegment1) {
        MethodHandle methodHandle = luaujava_h.luaW_tolstring.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_tolstring", memorySegment, i, memorySegment1);
            }

            return (MemorySegment)
                    methodHandle.invokeExact(
                            (MemorySegment) memorySegment, (int) i, (MemorySegment) memorySegment1);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_objlen$descriptor() {
        return luaujava_h.luaW_objlen.DESC;
    }

    public static MethodHandle luaW_objlen$handle() {
        return luaujava_h.luaW_objlen.HANDLE;
    }

    public static MemorySegment luaW_objlen$address() {
        return luaujava_h.luaW_objlen.ADDR;
    }

    public static int luaW_objlen(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = luaujava_h.luaW_objlen.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_objlen", memorySegment, i);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_pushlstring$descriptor() {
        return luaujava_h.luaW_pushlstring.DESC;
    }

    public static MethodHandle luaW_pushlstring$handle() {
        return luaujava_h.luaW_pushlstring.HANDLE;
    }

    public static MemorySegment luaW_pushlstring$address() {
        return luaujava_h.luaW_pushlstring.ADDR;
    }

    public static void luaW_pushlstring(
            MemorySegment memorySegment, MemorySegment memorySegment1, long l) {
        MethodHandle methodHandle = luaujava_h.luaW_pushlstring.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_pushlstring", memorySegment, memorySegment1, l);
            }

            methodHandle.invokeExact(
                    (MemorySegment) memorySegment, (MemorySegment) memorySegment1, (long) l);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_pushcclosurek$descriptor() {
        return luaujava_h.luaW_pushcclosurek.DESC;
    }

    public static MethodHandle luaW_pushcclosurek$handle() {
        return luaujava_h.luaW_pushcclosurek.HANDLE;
    }

    public static MemorySegment luaW_pushcclosurek$address() {
        return luaujava_h.luaW_pushcclosurek.ADDR;
    }

    public static void luaW_pushcclosurek(
            MemorySegment memorySegment,
            MemorySegment memorySegment1,
            MemorySegment memorySegment2,
            int i,
            MemorySegment memorySegment3) {
        MethodHandle methodHandle = luaujava_h.luaW_pushcclosurek.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall(
                        "luaW_pushcclosurek",
                        memorySegment,
                        memorySegment1,
                        memorySegment2,
                        i,
                        memorySegment3);
            }

            methodHandle.invokeExact(
                    (MemorySegment) memorySegment,
                    (MemorySegment) memorySegment1,
                    (MemorySegment) memorySegment2,
                    (int) i,
                    (MemorySegment) memorySegment3);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_newuserdatatagged$descriptor() {
        return luaujava_h.luaW_newuserdatatagged.DESC;
    }

    public static MethodHandle luaW_newuserdatatagged$handle() {
        return luaujava_h.luaW_newuserdatatagged.HANDLE;
    }

    public static MemorySegment luaW_newuserdatatagged$address() {
        return luaujava_h.luaW_newuserdatatagged.ADDR;
    }

    public static MemorySegment luaW_newuserdatatagged(MemorySegment memorySegment, long l, int i) {
        MethodHandle methodHandle = luaujava_h.luaW_newuserdatatagged.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_newuserdatatagged", memorySegment, l, i);
            }

            return (MemorySegment)
                    methodHandle.invokeExact((MemorySegment) memorySegment, (long) l, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_newuserdatataggedwithmetatable$descriptor() {
        return luaujava_h.luaW_newuserdatataggedwithmetatable.DESC;
    }

    public static MethodHandle luaW_newuserdatataggedwithmetatable$handle() {
        return luaujava_h.luaW_newuserdatataggedwithmetatable.HANDLE;
    }

    public static MemorySegment luaW_newuserdatataggedwithmetatable$address() {
        return luaujava_h.luaW_newuserdatataggedwithmetatable.ADDR;
    }

    public static MemorySegment luaW_newuserdatataggedwithmetatable(
            MemorySegment memorySegment, long l, int i) {
        MethodHandle methodHandle = luaujava_h.luaW_newuserdatataggedwithmetatable.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_newuserdatataggedwithmetatable", memorySegment, l, i);
            }

            return (MemorySegment)
                    methodHandle.invokeExact((MemorySegment) memorySegment, (long) l, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_newuserdatadtor$descriptor() {
        return luaujava_h.luaW_newuserdatadtor.DESC;
    }

    public static MethodHandle luaW_newuserdatadtor$handle() {
        return luaujava_h.luaW_newuserdatadtor.HANDLE;
    }

    public static MemorySegment luaW_newuserdatadtor$address() {
        return luaujava_h.luaW_newuserdatadtor.ADDR;
    }

    public static MemorySegment luaW_newuserdatadtor(
            MemorySegment memorySegment, long l, MemorySegment memorySegment1) {
        MethodHandle methodHandle = luaujava_h.luaW_newuserdatadtor.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_newuserdatadtor", memorySegment, l, memorySegment1);
            }

            return (MemorySegment)
                    methodHandle.invokeExact(
                            (MemorySegment) memorySegment,
                            (long) l,
                            (MemorySegment) memorySegment1);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_newbuffer$descriptor() {
        return luaujava_h.luaW_newbuffer.DESC;
    }

    public static MethodHandle luaW_newbuffer$handle() {
        return luaujava_h.luaW_newbuffer.HANDLE;
    }

    public static MemorySegment luaW_newbuffer$address() {
        return luaujava_h.luaW_newbuffer.ADDR;
    }

    public static MemorySegment luaW_newbuffer(MemorySegment memorySegment, long l) {
        MethodHandle methodHandle = luaujava_h.luaW_newbuffer.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_newbuffer", memorySegment, l);
            }

            return (MemorySegment)
                    methodHandle.invokeExact((MemorySegment) memorySegment, (long) l);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_gettable$descriptor() {
        return luaujava_h.luaW_gettable.DESC;
    }

    public static MethodHandle luaW_gettable$handle() {
        return luaujava_h.luaW_gettable.HANDLE;
    }

    public static MemorySegment luaW_gettable$address() {
        return luaujava_h.luaW_gettable.ADDR;
    }

    public static int luaW_gettable(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = luaujava_h.luaW_gettable.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_gettable", memorySegment, i);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_getfield$descriptor() {
        return luaujava_h.luaW_getfield.DESC;
    }

    public static MethodHandle luaW_getfield$handle() {
        return luaujava_h.luaW_getfield.HANDLE;
    }

    public static MemorySegment luaW_getfield$address() {
        return luaujava_h.luaW_getfield.ADDR;
    }

    public static int luaW_getfield(
            MemorySegment memorySegment, int i, MemorySegment memorySegment1) {
        MethodHandle methodHandle = luaujava_h.luaW_getfield.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_getfield", memorySegment, i, memorySegment1);
            }

            return (int)
                    methodHandle.invokeExact(
                            (MemorySegment) memorySegment, (int) i, (MemorySegment) memorySegment1);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_createtable$descriptor() {
        return luaujava_h.luaW_createtable.DESC;
    }

    public static MethodHandle luaW_createtable$handle() {
        return luaujava_h.luaW_createtable.HANDLE;
    }

    public static MemorySegment luaW_createtable$address() {
        return luaujava_h.luaW_createtable.ADDR;
    }

    public static void luaW_createtable(MemorySegment memorySegment, int i, int j) {
        MethodHandle methodHandle = luaujava_h.luaW_createtable.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_createtable", memorySegment, i, j);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment, (int) i, (int) j);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_settable$descriptor() {
        return luaujava_h.luaW_settable.DESC;
    }

    public static MethodHandle luaW_settable$handle() {
        return luaujava_h.luaW_settable.HANDLE;
    }

    public static MemorySegment luaW_settable$address() {
        return luaujava_h.luaW_settable.ADDR;
    }

    public static void luaW_settable(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = luaujava_h.luaW_settable.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_settable", memorySegment, i);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_setfield$descriptor() {
        return luaujava_h.luaW_setfield.DESC;
    }

    public static MethodHandle luaW_setfield$handle() {
        return luaujava_h.luaW_setfield.HANDLE;
    }

    public static MemorySegment luaW_setfield$address() {
        return luaujava_h.luaW_setfield.ADDR;
    }

    public static void luaW_setfield(
            MemorySegment memorySegment, int i, MemorySegment memorySegment1) {
        MethodHandle methodHandle = luaujava_h.luaW_setfield.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_setfield", memorySegment, i, memorySegment1);
            }

            methodHandle.invokeExact(
                    (MemorySegment) memorySegment, (int) i, (MemorySegment) memorySegment1);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_rawsetfield$descriptor() {
        return luaujava_h.luaW_rawsetfield.DESC;
    }

    public static MethodHandle luaW_rawsetfield$handle() {
        return luaujava_h.luaW_rawsetfield.HANDLE;
    }

    public static MemorySegment luaW_rawsetfield$address() {
        return luaujava_h.luaW_rawsetfield.ADDR;
    }

    public static void luaW_rawsetfield(
            MemorySegment memorySegment, int i, MemorySegment memorySegment1) {
        MethodHandle methodHandle = luaujava_h.luaW_rawsetfield.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_rawsetfield", memorySegment, i, memorySegment1);
            }

            methodHandle.invokeExact(
                    (MemorySegment) memorySegment, (int) i, (MemorySegment) memorySegment1);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_rawset$descriptor() {
        return luaujava_h.luaW_rawset.DESC;
    }

    public static MethodHandle luaW_rawset$handle() {
        return luaujava_h.luaW_rawset.HANDLE;
    }

    public static MemorySegment luaW_rawset$address() {
        return luaujava_h.luaW_rawset.ADDR;
    }

    public static void luaW_rawset(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = luaujava_h.luaW_rawset.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_rawset", memorySegment, i);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_rawseti$descriptor() {
        return luaujava_h.luaW_rawseti.DESC;
    }

    public static MethodHandle luaW_rawseti$handle() {
        return luaujava_h.luaW_rawseti.HANDLE;
    }

    public static MemorySegment luaW_rawseti$address() {
        return luaujava_h.luaW_rawseti.ADDR;
    }

    public static void luaW_rawseti(MemorySegment memorySegment, int i, int j) {
        MethodHandle methodHandle = luaujava_h.luaW_rawseti.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_rawseti", memorySegment, i, j);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment, (int) i, (int) j);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_rawsetptagged$descriptor() {
        return luaujava_h.luaW_rawsetptagged.DESC;
    }

    public static MethodHandle luaW_rawsetptagged$handle() {
        return luaujava_h.luaW_rawsetptagged.HANDLE;
    }

    public static MemorySegment luaW_rawsetptagged$address() {
        return luaujava_h.luaW_rawsetptagged.ADDR;
    }

    public static void luaW_rawsetptagged(
            MemorySegment memorySegment, int i, MemorySegment memorySegment1, int j) {
        MethodHandle methodHandle = luaujava_h.luaW_rawsetptagged.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_rawsetptagged", memorySegment, i, memorySegment1, j);
            }

            methodHandle.invokeExact(
                    (MemorySegment) memorySegment,
                    (int) i,
                    (MemorySegment) memorySegment1,
                    (int) j);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_setmetatable$descriptor() {
        return luaujava_h.luaW_setmetatable.DESC;
    }

    public static MethodHandle luaW_setmetatable$handle() {
        return luaujava_h.luaW_setmetatable.HANDLE;
    }

    public static MemorySegment luaW_setmetatable$address() {
        return luaujava_h.luaW_setmetatable.ADDR;
    }

    public static int luaW_setmetatable(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = luaujava_h.luaW_setmetatable.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_setmetatable", memorySegment, i);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_yield$descriptor() {
        return luaujava_h.luaW_yield.DESC;
    }

    public static MethodHandle luaW_yield$handle() {
        return luaujava_h.luaW_yield.HANDLE;
    }

    public static MemorySegment luaW_yield$address() {
        return luaujava_h.luaW_yield.ADDR;
    }

    public static int luaW_yield(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = luaujava_h.luaW_yield.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_yield", memorySegment, i);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_break$descriptor() {
        return luaujava_h.luaW_break.DESC;
    }

    public static MethodHandle luaW_break$handle() {
        return luaujava_h.luaW_break.HANDLE;
    }

    public static MemorySegment luaW_break$address() {
        return luaujava_h.luaW_break.ADDR;
    }

    public static int luaW_break(MemorySegment memorySegment) {
        MethodHandle methodHandle = luaujava_h.luaW_break.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_break", memorySegment);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_next$descriptor() {
        return luaujava_h.luaW_next.DESC;
    }

    public static MethodHandle luaW_next$handle() {
        return luaujava_h.luaW_next.HANDLE;
    }

    public static MemorySegment luaW_next$address() {
        return luaujava_h.luaW_next.ADDR;
    }

    public static int luaW_next(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = luaujava_h.luaW_next.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_next", memorySegment, i);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_concat$descriptor() {
        return luaujava_h.luaW_concat.DESC;
    }

    public static MethodHandle luaW_concat$handle() {
        return luaujava_h.luaW_concat.HANDLE;
    }

    public static MemorySegment luaW_concat$address() {
        return luaujava_h.luaW_concat.ADDR;
    }

    public static void luaW_concat(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = luaujava_h.luaW_concat.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_concat", memorySegment, i);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_setlightuserdataname$descriptor() {
        return luaujava_h.luaW_setlightuserdataname.DESC;
    }

    public static MethodHandle luaW_setlightuserdataname$handle() {
        return luaujava_h.luaW_setlightuserdataname.HANDLE;
    }

    public static MemorySegment luaW_setlightuserdataname$address() {
        return luaujava_h.luaW_setlightuserdataname.ADDR;
    }

    public static void luaW_setlightuserdataname(
            MemorySegment memorySegment, int i, MemorySegment memorySegment1) {
        MethodHandle methodHandle = luaujava_h.luaW_setlightuserdataname.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_setlightuserdataname", memorySegment, i, memorySegment1);
            }

            methodHandle.invokeExact(
                    (MemorySegment) memorySegment, (int) i, (MemorySegment) memorySegment1);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_clonefunction$descriptor() {
        return luaujava_h.luaW_clonefunction.DESC;
    }

    public static MethodHandle luaW_clonefunction$handle() {
        return luaujava_h.luaW_clonefunction.HANDLE;
    }

    public static MemorySegment luaW_clonefunction$address() {
        return luaujava_h.luaW_clonefunction.ADDR;
    }

    public static void luaW_clonefunction(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = luaujava_h.luaW_clonefunction.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_clonefunction", memorySegment, i);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_cleartable$descriptor() {
        return luaujava_h.luaW_cleartable.DESC;
    }

    public static MethodHandle luaW_cleartable$handle() {
        return luaujava_h.luaW_cleartable.HANDLE;
    }

    public static MemorySegment luaW_cleartable$address() {
        return luaujava_h.luaW_cleartable.ADDR;
    }

    public static void luaW_cleartable(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = luaujava_h.luaW_cleartable.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_cleartable", memorySegment, i);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_clonetable$descriptor() {
        return luaujava_h.luaW_clonetable.DESC;
    }

    public static MethodHandle luaW_clonetable$handle() {
        return luaujava_h.luaW_clonetable.HANDLE;
    }

    public static MemorySegment luaW_clonetable$address() {
        return luaujava_h.luaW_clonetable.ADDR;
    }

    public static void luaW_clonetable(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = luaujava_h.luaW_clonetable.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_clonetable", memorySegment, i);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaLW_newmetatable$descriptor() {
        return luaujava_h.luaLW_newmetatable.DESC;
    }

    public static MethodHandle luaLW_newmetatable$handle() {
        return luaujava_h.luaLW_newmetatable.HANDLE;
    }

    public static MemorySegment luaLW_newmetatable$address() {
        return luaujava_h.luaLW_newmetatable.ADDR;
    }

    public static int luaLW_newmetatable(
            MemorySegment memorySegment, MemorySegment memorySegment1) {
        MethodHandle methodHandle = luaujava_h.luaLW_newmetatable.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaLW_newmetatable", memorySegment, memorySegment1);
            }

            return (int)
                    methodHandle.invokeExact(
                            (MemorySegment) memorySegment, (MemorySegment) memorySegment1);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaLW_tolstring$descriptor() {
        return luaujava_h.luaLW_tolstring.DESC;
    }

    public static MethodHandle luaLW_tolstring$handle() {
        return luaujava_h.luaLW_tolstring.HANDLE;
    }

    public static MemorySegment luaLW_tolstring$address() {
        return luaujava_h.luaLW_tolstring.ADDR;
    }

    public static MemorySegment luaLW_tolstring(
            MemorySegment memorySegment, int i, MemorySegment memorySegment1) {
        MethodHandle methodHandle = luaujava_h.luaLW_tolstring.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaLW_tolstring", memorySegment, i, memorySegment1);
            }

            return (MemorySegment)
                    methodHandle.invokeExact(
                            (MemorySegment) memorySegment, (int) i, (MemorySegment) memorySegment1);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaLW_findtable$descriptor() {
        return luaujava_h.luaLW_findtable.DESC;
    }

    public static MethodHandle luaLW_findtable$handle() {
        return luaujava_h.luaLW_findtable.HANDLE;
    }

    public static MemorySegment luaLW_findtable$address() {
        return luaujava_h.luaLW_findtable.ADDR;
    }

    public static MemorySegment luaLW_findtable(
            MemorySegment memorySegment, int i, MemorySegment memorySegment1, int j) {
        MethodHandle methodHandle = luaujava_h.luaLW_findtable.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaLW_findtable", memorySegment, i, memorySegment1, j);
            }

            return (MemorySegment)
                    methodHandle.invokeExact(
                            (MemorySegment) memorySegment,
                            (int) i,
                            (MemorySegment) memorySegment1,
                            (int) j);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaLW_typename$descriptor() {
        return luaujava_h.luaLW_typename.DESC;
    }

    public static MethodHandle luaLW_typename$handle() {
        return luaujava_h.luaLW_typename.HANDLE;
    }

    public static MemorySegment luaLW_typename$address() {
        return luaujava_h.luaLW_typename.ADDR;
    }

    public static MemorySegment luaLW_typename(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = luaujava_h.luaLW_typename.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaLW_typename", memorySegment, i);
            }

            return (MemorySegment) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaLW_typeerror$descriptor() {
        return luaujava_h.luaLW_typeerror.DESC;
    }

    public static MethodHandle luaLW_typeerror$handle() {
        return luaujava_h.luaLW_typeerror.HANDLE;
    }

    public static MemorySegment luaLW_typeerror$address() {
        return luaujava_h.luaLW_typeerror.ADDR;
    }

    public static void luaLW_typeerror(
            MemorySegment memorySegment, int i, MemorySegment memorySegment1) {
        MethodHandle methodHandle = luaujava_h.luaLW_typeerror.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaLW_typeerror", memorySegment, i, memorySegment1);
            }

            methodHandle.invokeExact(
                    (MemorySegment) memorySegment, (int) i, (MemorySegment) memorySegment1);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaLW_argerror$descriptor() {
        return luaujava_h.luaLW_argerror.DESC;
    }

    public static MethodHandle luaLW_argerror$handle() {
        return luaujava_h.luaLW_argerror.HANDLE;
    }

    public static MemorySegment luaLW_argerror$address() {
        return luaujava_h.luaLW_argerror.ADDR;
    }

    public static void luaLW_argerror(
            MemorySegment memorySegment, int i, MemorySegment memorySegment1) {
        MethodHandle methodHandle = luaujava_h.luaLW_argerror.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaLW_argerror", memorySegment, i, memorySegment1);
            }

            methodHandle.invokeExact(
                    (MemorySegment) memorySegment, (int) i, (MemorySegment) memorySegment1);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaLW_checkboolean$descriptor() {
        return luaujava_h.luaLW_checkboolean.DESC;
    }

    public static MethodHandle luaLW_checkboolean$handle() {
        return luaujava_h.luaLW_checkboolean.HANDLE;
    }

    public static MemorySegment luaLW_checkboolean$address() {
        return luaujava_h.luaLW_checkboolean.ADDR;
    }

    public static int luaLW_checkboolean(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = luaujava_h.luaLW_checkboolean.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaLW_checkboolean", memorySegment, i);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaLW_checkudata$descriptor() {
        return luaujava_h.luaLW_checkudata.DESC;
    }

    public static MethodHandle luaLW_checkudata$handle() {
        return luaujava_h.luaLW_checkudata.HANDLE;
    }

    public static MemorySegment luaLW_checkudata$address() {
        return luaujava_h.luaLW_checkudata.ADDR;
    }

    public static MemorySegment luaLW_checkudata(
            MemorySegment memorySegment, int i, MemorySegment memorySegment1) {
        MethodHandle methodHandle = luaujava_h.luaLW_checkudata.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaLW_checkudata", memorySegment, i, memorySegment1);
            }

            return (MemorySegment)
                    methodHandle.invokeExact(
                            (MemorySegment) memorySegment, (int) i, (MemorySegment) memorySegment1);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaLW_checkudatatagged$descriptor() {
        return luaujava_h.luaLW_checkudatatagged.DESC;
    }

    public static MethodHandle luaLW_checkudatatagged$handle() {
        return luaujava_h.luaLW_checkudatatagged.HANDLE;
    }

    public static MemorySegment luaLW_checkudatatagged$address() {
        return luaujava_h.luaLW_checkudatatagged.ADDR;
    }

    public static MemorySegment luaLW_checkudatatagged(MemorySegment memorySegment, int i, int j) {
        MethodHandle methodHandle = luaujava_h.luaLW_checkudatatagged.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaLW_checkudatatagged", memorySegment, i, j);
            }

            return (MemorySegment)
                    methodHandle.invokeExact((MemorySegment) memorySegment, (int) i, (int) j);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_pcallyieldable$descriptor() {
        return luaujava_h.luaW_pcallyieldable.DESC;
    }

    public static MethodHandle luaW_pcallyieldable$handle() {
        return luaujava_h.luaW_pcallyieldable.HANDLE;
    }

    public static MemorySegment luaW_pcallyieldable$address() {
        return luaujava_h.luaW_pcallyieldable.ADDR;
    }

    public static int luaW_pcallyieldable(MemorySegment memorySegment, int i, int j, int k) {
        MethodHandle methodHandle = luaujava_h.luaW_pcallyieldable.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_pcallyieldable", memorySegment, i, j, k);
            }

            return (int)
                    methodHandle.invokeExact(
                            (MemorySegment) memorySegment, (int) i, (int) j, (int) k);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_isjavaframe$descriptor() {
        return luaujava_h.luaW_isjavaframe.DESC;
    }

    public static MethodHandle luaW_isjavaframe$handle() {
        return luaujava_h.luaW_isjavaframe.HANDLE;
    }

    public static MemorySegment luaW_isjavaframe$address() {
        return luaujava_h.luaW_isjavaframe.ADDR;
    }

    public static int luaW_isjavaframe(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = luaujava_h.luaW_isjavaframe.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_isjavaframe", memorySegment, i);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luaW_interrupt_preempt_handler$descriptor() {
        return luaujava_h.luaW_interrupt_preempt_handler.DESC;
    }

    public static MethodHandle luaW_interrupt_preempt_handler$handle() {
        return luaujava_h.luaW_interrupt_preempt_handler.HANDLE;
    }

    public static MemorySegment luaW_interrupt_preempt_handler$address() {
        return luaujava_h.luaW_interrupt_preempt_handler.ADDR;
    }

    public static void luaW_interrupt_preempt_handler(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = luaujava_h.luaW_interrupt_preempt_handler.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luaW_interrupt_preempt_handler", memorySegment, i);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    private static class luaLW_argerror {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(
                        luaujava_h.C_POINTER, luaujava_h.C_INT, luaujava_h.C_POINTER);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaLW_argerror");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaLW_checkboolean {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(luaujava_h.C_INT, luaujava_h.C_POINTER, luaujava_h.C_INT);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaLW_checkboolean");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaLW_checkudata {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(
                        luaujava_h.C_POINTER,
                        luaujava_h.C_POINTER,
                        luaujava_h.C_INT,
                        luaujava_h.C_POINTER);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaLW_checkudata");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaLW_checkudatatagged {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(
                        luaujava_h.C_POINTER,
                        luaujava_h.C_POINTER,
                        luaujava_h.C_INT,
                        luaujava_h.C_INT);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaLW_checkudatatagged");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaLW_findtable {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(
                        luaujava_h.C_POINTER,
                        luaujava_h.C_POINTER,
                        luaujava_h.C_INT,
                        luaujava_h.C_POINTER,
                        luaujava_h.C_INT);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaLW_findtable");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaLW_newmetatable {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(luaujava_h.C_INT, luaujava_h.C_POINTER, luaujava_h.C_POINTER);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaLW_newmetatable");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaLW_tolstring {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(
                        luaujava_h.C_POINTER,
                        luaujava_h.C_POINTER,
                        luaujava_h.C_INT,
                        luaujava_h.C_POINTER);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaLW_tolstring");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaLW_typeerror {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(
                        luaujava_h.C_POINTER, luaujava_h.C_INT, luaujava_h.C_POINTER);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaLW_typeerror");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaLW_typename {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(luaujava_h.C_POINTER, luaujava_h.C_POINTER, luaujava_h.C_INT);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaLW_typename");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_assertconf_dump {
        public static final FunctionDescriptor DESC = FunctionDescriptor.ofVoid();
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_assertconf_dump");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_assertconf_log {
        public static final FunctionDescriptor DESC = FunctionDescriptor.ofVoid();
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_assertconf_log");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_break {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(luaujava_h.C_INT, luaujava_h.C_POINTER);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_break");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_cleartable {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(luaujava_h.C_POINTER, luaujava_h.C_INT);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_cleartable");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_clonefunction {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(luaujava_h.C_POINTER, luaujava_h.C_INT);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_clonefunction");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_clonetable {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(luaujava_h.C_POINTER, luaujava_h.C_INT);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_clonetable");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_codegen_compile {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(luaujava_h.C_INT, luaujava_h.C_POINTER, luaujava_h.C_INT);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_codegen_compile");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_concat {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(luaujava_h.C_POINTER, luaujava_h.C_INT);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_concat");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_createtable {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(luaujava_h.C_POINTER, luaujava_h.C_INT, luaujava_h.C_INT);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_createtable");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_equal {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(
                        luaujava_h.C_INT, luaujava_h.C_POINTER, luaujava_h.C_INT, luaujava_h.C_INT);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_equal");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_getfield {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(
                        luaujava_h.C_INT,
                        luaujava_h.C_POINTER,
                        luaujava_h.C_INT,
                        luaujava_h.C_POINTER);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_getfield");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_getstatus {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(luaujava_h.C_INT, luaujava_h.C_POINTER);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_getstatus");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_gettable {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(luaujava_h.C_INT, luaujava_h.C_POINTER, luaujava_h.C_INT);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_gettable");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_interrupt_preempt_handler {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(luaujava_h.C_POINTER, luaujava_h.C_INT);
        public static final MemorySegment ADDR =
                luaujava_h.findOrThrow("luaW_interrupt_preempt_handler");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_isinlined {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(luaujava_h.C_INT, luaujava_h.C_POINTER, luaujava_h.C_INT);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_isinlined");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_isjavaframe {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(luaujava_h.C_INT, luaujava_h.C_POINTER, luaujava_h.C_INT);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_isjavaframe");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_lessthan {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(
                        luaujava_h.C_INT, luaujava_h.C_POINTER, luaujava_h.C_INT, luaujava_h.C_INT);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_lessthan");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_newbuffer {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(
                        luaujava_h.C_POINTER, luaujava_h.C_POINTER, luaujava_h.C_LONG);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_newbuffer");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_newstate {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(luaujava_h.C_POINTER, luaujava_h.C_POINTER);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_newstate");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_newthread {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(luaujava_h.C_POINTER, luaujava_h.C_POINTER);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_newthread");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_newuserdatadtor {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(
                        luaujava_h.C_POINTER,
                        luaujava_h.C_POINTER,
                        luaujava_h.C_LONG,
                        luaujava_h.C_POINTER);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_newuserdatadtor");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_newuserdatatagged {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(
                        luaujava_h.C_POINTER,
                        luaujava_h.C_POINTER,
                        luaujava_h.C_LONG,
                        luaujava_h.C_INT);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_newuserdatatagged");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_newuserdatataggedwithmetatable {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(
                        luaujava_h.C_POINTER,
                        luaujava_h.C_POINTER,
                        luaujava_h.C_LONG,
                        luaujava_h.C_INT);
        public static final MemorySegment ADDR =
                luaujava_h.findOrThrow("luaW_newuserdatataggedwithmetatable");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_next {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(luaujava_h.C_INT, luaujava_h.C_POINTER, luaujava_h.C_INT);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_next");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_objlen {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(luaujava_h.C_INT, luaujava_h.C_POINTER, luaujava_h.C_INT);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_objlen");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_pcallyieldable {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(
                        luaujava_h.C_INT,
                        luaujava_h.C_POINTER,
                        luaujava_h.C_INT,
                        luaujava_h.C_INT,
                        luaujava_h.C_INT);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_pcallyieldable");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_pushcclosurek {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(
                        luaujava_h.C_POINTER,
                        luaujava_h.C_POINTER,
                        luaujava_h.C_POINTER,
                        luaujava_h.C_INT,
                        luaujava_h.C_POINTER);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_pushcclosurek");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_pushlstring {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(
                        luaujava_h.C_POINTER, luaujava_h.C_POINTER, luaujava_h.C_LONG);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_pushlstring");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_rawset {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(luaujava_h.C_POINTER, luaujava_h.C_INT);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_rawset");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_rawsetfield {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(
                        luaujava_h.C_POINTER, luaujava_h.C_INT, luaujava_h.C_POINTER);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_rawsetfield");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_rawseti {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(luaujava_h.C_POINTER, luaujava_h.C_INT, luaujava_h.C_INT);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_rawseti");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_rawsetptagged {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(
                        luaujava_h.C_POINTER,
                        luaujava_h.C_INT,
                        luaujava_h.C_POINTER,
                        luaujava_h.C_INT);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_rawsetptagged");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_resetthread {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(luaujava_h.C_POINTER);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_resetthread");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_setfield {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(
                        luaujava_h.C_POINTER, luaujava_h.C_INT, luaujava_h.C_POINTER);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_setfield");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_setflagsdefault {
        public static final FunctionDescriptor DESC = FunctionDescriptor.ofVoid();
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_setflagsdefault");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_setlightuserdataname {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(
                        luaujava_h.C_POINTER, luaujava_h.C_INT, luaujava_h.C_POINTER);
        public static final MemorySegment ADDR =
                luaujava_h.findOrThrow("luaW_setlightuserdataname");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_setmetatable {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(luaujava_h.C_INT, luaujava_h.C_POINTER, luaujava_h.C_INT);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_setmetatable");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_settable {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(luaujava_h.C_POINTER, luaujava_h.C_INT);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_settable");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_tolstring {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(
                        luaujava_h.C_POINTER,
                        luaujava_h.C_POINTER,
                        luaujava_h.C_INT,
                        luaujava_h.C_POINTER);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_tolstring");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luaW_yield {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(luaujava_h.C_INT, luaujava_h.C_POINTER, luaujava_h.C_INT);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("luaW_yield");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_xmove {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(
                        luaujava_h.C_POINTER, luaujava_h.C_POINTER, luaujava_h.C_INT);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("lua_xmove");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_xpush {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(
                        luaujava_h.C_POINTER, luaujava_h.C_POINTER, luaujava_h.C_INT);
        public static final MemorySegment ADDR = luaujava_h.findOrThrow("lua_xpush");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }
}
