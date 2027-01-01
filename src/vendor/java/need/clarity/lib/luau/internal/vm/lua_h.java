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

public class lua_h {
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
    private static final int LUA_UTAG_LIMIT = 128;
    private static final int LUA_LUTAG_LIMIT = 128;
    private static final int LUA_MEMORY_CATEGORIES = 256;
    private static final int LUA_REGISTRYINDEX = -10000;
    private static final int LUA_ENVIRONINDEX = -10001;
    private static final int LUA_GLOBALSINDEX = -10002;

    lua_h() {}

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

    public static int LUA_UTAG_LIMIT() {
        return 128;
    }

    public static int LUA_LUTAG_LIMIT() {
        return 128;
    }

    public static int LUA_MEMORY_CATEGORIES() {
        return 256;
    }

    public static FunctionDescriptor lua_close$descriptor() {
        return lua_h.lua_close.DESC;
    }

    public static MethodHandle lua_close$handle() {
        return lua_h.lua_close.HANDLE;
    }

    public static MemorySegment lua_close$address() {
        return lua_h.lua_close.ADDR;
    }

    public static void lua_close(MemorySegment memorySegment) {
        MethodHandle methodHandle = lua_h.lua_close.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_close", memorySegment);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_mainthread$descriptor() {
        return lua_h.lua_mainthread.DESC;
    }

    public static MethodHandle lua_mainthread$handle() {
        return lua_h.lua_mainthread.HANDLE;
    }

    public static MemorySegment lua_mainthread$address() {
        return lua_h.lua_mainthread.ADDR;
    }

    public static MemorySegment lua_mainthread(MemorySegment memorySegment) {
        MethodHandle methodHandle = lua_h.lua_mainthread.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_mainthread", memorySegment);
            }

            return (MemorySegment) methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_isthreadreset$descriptor() {
        return lua_h.lua_isthreadreset.DESC;
    }

    public static MethodHandle lua_isthreadreset$handle() {
        return lua_h.lua_isthreadreset.HANDLE;
    }

    public static MemorySegment lua_isthreadreset$address() {
        return lua_h.lua_isthreadreset.ADDR;
    }

    public static int lua_isthreadreset(MemorySegment memorySegment) {
        MethodHandle methodHandle = lua_h.lua_isthreadreset.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_isthreadreset", memorySegment);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_absindex$descriptor() {
        return lua_h.lua_absindex.DESC;
    }

    public static MethodHandle lua_absindex$handle() {
        return lua_h.lua_absindex.HANDLE;
    }

    public static MemorySegment lua_absindex$address() {
        return lua_h.lua_absindex.ADDR;
    }

    public static int lua_absindex(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_absindex.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_absindex", memorySegment, i);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_gettop$descriptor() {
        return lua_h.lua_gettop.DESC;
    }

    public static MethodHandle lua_gettop$handle() {
        return lua_h.lua_gettop.HANDLE;
    }

    public static MemorySegment lua_gettop$address() {
        return lua_h.lua_gettop.ADDR;
    }

    public static int lua_gettop(MemorySegment memorySegment) {
        MethodHandle methodHandle = lua_h.lua_gettop.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_gettop", memorySegment);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_settop$descriptor() {
        return lua_h.lua_settop.DESC;
    }

    public static MethodHandle lua_settop$handle() {
        return lua_h.lua_settop.HANDLE;
    }

    public static MemorySegment lua_settop$address() {
        return lua_h.lua_settop.ADDR;
    }

    public static void lua_settop(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_settop.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_settop", memorySegment, i);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_pushvalue$descriptor() {
        return lua_h.lua_pushvalue.DESC;
    }

    public static MethodHandle lua_pushvalue$handle() {
        return lua_h.lua_pushvalue.HANDLE;
    }

    public static MemorySegment lua_pushvalue$address() {
        return lua_h.lua_pushvalue.ADDR;
    }

    public static void lua_pushvalue(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_pushvalue.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_pushvalue", memorySegment, i);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_remove$descriptor() {
        return lua_h.lua_remove.DESC;
    }

    public static MethodHandle lua_remove$handle() {
        return lua_h.lua_remove.HANDLE;
    }

    public static MemorySegment lua_remove$address() {
        return lua_h.lua_remove.ADDR;
    }

    public static void lua_remove(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_remove.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_remove", memorySegment, i);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_insert$descriptor() {
        return lua_h.lua_insert.DESC;
    }

    public static MethodHandle lua_insert$handle() {
        return lua_h.lua_insert.HANDLE;
    }

    public static MemorySegment lua_insert$address() {
        return lua_h.lua_insert.ADDR;
    }

    public static void lua_insert(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_insert.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_insert", memorySegment, i);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_replace$descriptor() {
        return lua_h.lua_replace.DESC;
    }

    public static MethodHandle lua_replace$handle() {
        return lua_h.lua_replace.HANDLE;
    }

    public static MemorySegment lua_replace$address() {
        return lua_h.lua_replace.ADDR;
    }

    public static void lua_replace(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_replace.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_replace", memorySegment, i);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_checkstack$descriptor() {
        return lua_h.lua_checkstack.DESC;
    }

    public static MethodHandle lua_checkstack$handle() {
        return lua_h.lua_checkstack.HANDLE;
    }

    public static MemorySegment lua_checkstack$address() {
        return lua_h.lua_checkstack.ADDR;
    }

    public static int lua_checkstack(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_checkstack.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_checkstack", memorySegment, i);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_rawcheckstack$descriptor() {
        return lua_h.lua_rawcheckstack.DESC;
    }

    public static MethodHandle lua_rawcheckstack$handle() {
        return lua_h.lua_rawcheckstack.HANDLE;
    }

    public static MemorySegment lua_rawcheckstack$address() {
        return lua_h.lua_rawcheckstack.ADDR;
    }

    public static void lua_rawcheckstack(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_rawcheckstack.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_rawcheckstack", memorySegment, i);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_isnumber$descriptor() {
        return lua_h.lua_isnumber.DESC;
    }

    public static MethodHandle lua_isnumber$handle() {
        return lua_h.lua_isnumber.HANDLE;
    }

    public static MemorySegment lua_isnumber$address() {
        return lua_h.lua_isnumber.ADDR;
    }

    public static int lua_isnumber(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_isnumber.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_isnumber", memorySegment, i);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_isstring$descriptor() {
        return lua_h.lua_isstring.DESC;
    }

    public static MethodHandle lua_isstring$handle() {
        return lua_h.lua_isstring.HANDLE;
    }

    public static MemorySegment lua_isstring$address() {
        return lua_h.lua_isstring.ADDR;
    }

    public static int lua_isstring(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_isstring.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_isstring", memorySegment, i);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_iscfunction$descriptor() {
        return lua_h.lua_iscfunction.DESC;
    }

    public static MethodHandle lua_iscfunction$handle() {
        return lua_h.lua_iscfunction.HANDLE;
    }

    public static MemorySegment lua_iscfunction$address() {
        return lua_h.lua_iscfunction.ADDR;
    }

    public static int lua_iscfunction(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_iscfunction.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_iscfunction", memorySegment, i);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_isLfunction$descriptor() {
        return lua_h.lua_isLfunction.DESC;
    }

    public static MethodHandle lua_isLfunction$handle() {
        return lua_h.lua_isLfunction.HANDLE;
    }

    public static MemorySegment lua_isLfunction$address() {
        return lua_h.lua_isLfunction.ADDR;
    }

    public static int lua_isLfunction(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_isLfunction.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_isLfunction", memorySegment, i);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_isuserdata$descriptor() {
        return lua_h.lua_isuserdata.DESC;
    }

    public static MethodHandle lua_isuserdata$handle() {
        return lua_h.lua_isuserdata.HANDLE;
    }

    public static MemorySegment lua_isuserdata$address() {
        return lua_h.lua_isuserdata.ADDR;
    }

    public static int lua_isuserdata(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_isuserdata.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_isuserdata", memorySegment, i);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_type$descriptor() {
        return lua_h.lua_type.DESC;
    }

    public static MethodHandle lua_type$handle() {
        return lua_h.lua_type.HANDLE;
    }

    public static MemorySegment lua_type$address() {
        return lua_h.lua_type.ADDR;
    }

    public static int lua_type(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_type.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_type", memorySegment, i);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_rawequal$descriptor() {
        return lua_h.lua_rawequal.DESC;
    }

    public static MethodHandle lua_rawequal$handle() {
        return lua_h.lua_rawequal.HANDLE;
    }

    public static MemorySegment lua_rawequal$address() {
        return lua_h.lua_rawequal.ADDR;
    }

    public static int lua_rawequal(MemorySegment memorySegment, int i, int j) {
        MethodHandle methodHandle = lua_h.lua_rawequal.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_rawequal", memorySegment, i, j);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i, (int) j);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_tonumberx$descriptor() {
        return lua_h.lua_tonumberx.DESC;
    }

    public static MethodHandle lua_tonumberx$handle() {
        return lua_h.lua_tonumberx.HANDLE;
    }

    public static MemorySegment lua_tonumberx$address() {
        return lua_h.lua_tonumberx.ADDR;
    }

    public static double lua_tonumberx(
            MemorySegment memorySegment, int i, MemorySegment memorySegment1) {
        MethodHandle methodHandle = lua_h.lua_tonumberx.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_tonumberx", memorySegment, i, memorySegment1);
            }

            return (double)
                    methodHandle.invokeExact(
                            (MemorySegment) memorySegment, (int) i, (MemorySegment) memorySegment1);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_tointegerx$descriptor() {
        return lua_h.lua_tointegerx.DESC;
    }

    public static MethodHandle lua_tointegerx$handle() {
        return lua_h.lua_tointegerx.HANDLE;
    }

    public static MemorySegment lua_tointegerx$address() {
        return lua_h.lua_tointegerx.ADDR;
    }

    public static int lua_tointegerx(
            MemorySegment memorySegment, int i, MemorySegment memorySegment1) {
        MethodHandle methodHandle = lua_h.lua_tointegerx.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_tointegerx", memorySegment, i, memorySegment1);
            }

            return (int)
                    methodHandle.invokeExact(
                            (MemorySegment) memorySegment, (int) i, (MemorySegment) memorySegment1);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_tounsignedx$descriptor() {
        return lua_h.lua_tounsignedx.DESC;
    }

    public static MethodHandle lua_tounsignedx$handle() {
        return lua_h.lua_tounsignedx.HANDLE;
    }

    public static MemorySegment lua_tounsignedx$address() {
        return lua_h.lua_tounsignedx.ADDR;
    }

    public static int lua_tounsignedx(
            MemorySegment memorySegment, int i, MemorySegment memorySegment1) {
        MethodHandle methodHandle = lua_h.lua_tounsignedx.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_tounsignedx", memorySegment, i, memorySegment1);
            }

            return (int)
                    methodHandle.invokeExact(
                            (MemorySegment) memorySegment, (int) i, (MemorySegment) memorySegment1);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_tovector$descriptor() {
        return lua_h.lua_tovector.DESC;
    }

    public static MethodHandle lua_tovector$handle() {
        return lua_h.lua_tovector.HANDLE;
    }

    public static MemorySegment lua_tovector$address() {
        return lua_h.lua_tovector.ADDR;
    }

    public static MemorySegment lua_tovector(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_tovector.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_tovector", memorySegment, i);
            }

            return (MemorySegment) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_toboolean$descriptor() {
        return lua_h.lua_toboolean.DESC;
    }

    public static MethodHandle lua_toboolean$handle() {
        return lua_h.lua_toboolean.HANDLE;
    }

    public static MemorySegment lua_toboolean$address() {
        return lua_h.lua_toboolean.ADDR;
    }

    public static int lua_toboolean(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_toboolean.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_toboolean", memorySegment, i);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_tointeger64$descriptor() {
        return lua_h.lua_tointeger64.DESC;
    }

    public static MethodHandle lua_tointeger64$handle() {
        return lua_h.lua_tointeger64.HANDLE;
    }

    public static MemorySegment lua_tointeger64$address() {
        return lua_h.lua_tointeger64.ADDR;
    }

    public static long lua_tointeger64(
            MemorySegment memorySegment, int i, MemorySegment memorySegment1) {
        MethodHandle methodHandle = lua_h.lua_tointeger64.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_tointeger64", memorySegment, i, memorySegment1);
            }

            return (long)
                    methodHandle.invokeExact(
                            (MemorySegment) memorySegment, (int) i, (MemorySegment) memorySegment1);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_tolstringatom$descriptor() {
        return lua_h.lua_tolstringatom.DESC;
    }

    public static MethodHandle lua_tolstringatom$handle() {
        return lua_h.lua_tolstringatom.HANDLE;
    }

    public static MemorySegment lua_tolstringatom$address() {
        return lua_h.lua_tolstringatom.ADDR;
    }

    public static MemorySegment lua_tolstringatom(
            MemorySegment memorySegment,
            int i,
            MemorySegment memorySegment1,
            MemorySegment memorySegment2) {
        MethodHandle methodHandle = lua_h.lua_tolstringatom.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall(
                        "lua_tolstringatom", memorySegment, i, memorySegment1, memorySegment2);
            }

            return (MemorySegment)
                    methodHandle.invokeExact(
                            (MemorySegment) memorySegment,
                            (int) i,
                            (MemorySegment) memorySegment1,
                            (MemorySegment) memorySegment2);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_namecallatom$descriptor() {
        return lua_h.lua_namecallatom.DESC;
    }

    public static MethodHandle lua_namecallatom$handle() {
        return lua_h.lua_namecallatom.HANDLE;
    }

    public static MemorySegment lua_namecallatom$address() {
        return lua_h.lua_namecallatom.ADDR;
    }

    public static MemorySegment lua_namecallatom(
            MemorySegment memorySegment, MemorySegment memorySegment1) {
        MethodHandle methodHandle = lua_h.lua_namecallatom.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_namecallatom", memorySegment, memorySegment1);
            }

            return (MemorySegment)
                    methodHandle.invokeExact(
                            (MemorySegment) memorySegment, (MemorySegment) memorySegment1);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_tocfunction$descriptor() {
        return lua_h.lua_tocfunction.DESC;
    }

    public static MethodHandle lua_tocfunction$handle() {
        return lua_h.lua_tocfunction.HANDLE;
    }

    public static MemorySegment lua_tocfunction$address() {
        return lua_h.lua_tocfunction.ADDR;
    }

    public static MemorySegment lua_tocfunction(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_tocfunction.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_tocfunction", memorySegment, i);
            }

            return (MemorySegment) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_tolightuserdata$descriptor() {
        return lua_h.lua_tolightuserdata.DESC;
    }

    public static MethodHandle lua_tolightuserdata$handle() {
        return lua_h.lua_tolightuserdata.HANDLE;
    }

    public static MemorySegment lua_tolightuserdata$address() {
        return lua_h.lua_tolightuserdata.ADDR;
    }

    public static MemorySegment lua_tolightuserdata(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_tolightuserdata.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_tolightuserdata", memorySegment, i);
            }

            return (MemorySegment) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_tolightuserdatatagged$descriptor() {
        return lua_h.lua_tolightuserdatatagged.DESC;
    }

    public static MethodHandle lua_tolightuserdatatagged$handle() {
        return lua_h.lua_tolightuserdatatagged.HANDLE;
    }

    public static MemorySegment lua_tolightuserdatatagged$address() {
        return lua_h.lua_tolightuserdatatagged.ADDR;
    }

    public static MemorySegment lua_tolightuserdatatagged(
            MemorySegment memorySegment, int i, int j) {
        MethodHandle methodHandle = lua_h.lua_tolightuserdatatagged.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_tolightuserdatatagged", memorySegment, i, j);
            }

            return (MemorySegment)
                    methodHandle.invokeExact((MemorySegment) memorySegment, (int) i, (int) j);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_touserdata$descriptor() {
        return lua_h.lua_touserdata.DESC;
    }

    public static MethodHandle lua_touserdata$handle() {
        return lua_h.lua_touserdata.HANDLE;
    }

    public static MemorySegment lua_touserdata$address() {
        return lua_h.lua_touserdata.ADDR;
    }

    public static MemorySegment lua_touserdata(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_touserdata.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_touserdata", memorySegment, i);
            }

            return (MemorySegment) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_touserdatatagged$descriptor() {
        return lua_h.lua_touserdatatagged.DESC;
    }

    public static MethodHandle lua_touserdatatagged$handle() {
        return lua_h.lua_touserdatatagged.HANDLE;
    }

    public static MemorySegment lua_touserdatatagged$address() {
        return lua_h.lua_touserdatatagged.ADDR;
    }

    public static MemorySegment lua_touserdatatagged(MemorySegment memorySegment, int i, int j) {
        MethodHandle methodHandle = lua_h.lua_touserdatatagged.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_touserdatatagged", memorySegment, i, j);
            }

            return (MemorySegment)
                    methodHandle.invokeExact((MemorySegment) memorySegment, (int) i, (int) j);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_userdatatag$descriptor() {
        return lua_h.lua_userdatatag.DESC;
    }

    public static MethodHandle lua_userdatatag$handle() {
        return lua_h.lua_userdatatag.HANDLE;
    }

    public static MemorySegment lua_userdatatag$address() {
        return lua_h.lua_userdatatag.ADDR;
    }

    public static int lua_userdatatag(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_userdatatag.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_userdatatag", memorySegment, i);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_lightuserdatatag$descriptor() {
        return lua_h.lua_lightuserdatatag.DESC;
    }

    public static MethodHandle lua_lightuserdatatag$handle() {
        return lua_h.lua_lightuserdatatag.HANDLE;
    }

    public static MemorySegment lua_lightuserdatatag$address() {
        return lua_h.lua_lightuserdatatag.ADDR;
    }

    public static int lua_lightuserdatatag(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_lightuserdatatag.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_lightuserdatatag", memorySegment, i);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_tothread$descriptor() {
        return lua_h.lua_tothread.DESC;
    }

    public static MethodHandle lua_tothread$handle() {
        return lua_h.lua_tothread.HANDLE;
    }

    public static MemorySegment lua_tothread$address() {
        return lua_h.lua_tothread.ADDR;
    }

    public static MemorySegment lua_tothread(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_tothread.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_tothread", memorySegment, i);
            }

            return (MemorySegment) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_tobuffer$descriptor() {
        return lua_h.lua_tobuffer.DESC;
    }

    public static MethodHandle lua_tobuffer$handle() {
        return lua_h.lua_tobuffer.HANDLE;
    }

    public static MemorySegment lua_tobuffer$address() {
        return lua_h.lua_tobuffer.ADDR;
    }

    public static MemorySegment lua_tobuffer(
            MemorySegment memorySegment, int i, MemorySegment memorySegment1) {
        MethodHandle methodHandle = lua_h.lua_tobuffer.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_tobuffer", memorySegment, i, memorySegment1);
            }

            return (MemorySegment)
                    methodHandle.invokeExact(
                            (MemorySegment) memorySegment, (int) i, (MemorySegment) memorySegment1);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_topointer$descriptor() {
        return lua_h.lua_topointer.DESC;
    }

    public static MethodHandle lua_topointer$handle() {
        return lua_h.lua_topointer.HANDLE;
    }

    public static MemorySegment lua_topointer$address() {
        return lua_h.lua_topointer.ADDR;
    }

    public static MemorySegment lua_topointer(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_topointer.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_topointer", memorySegment, i);
            }

            return (MemorySegment) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_pushnil$descriptor() {
        return lua_h.lua_pushnil.DESC;
    }

    public static MethodHandle lua_pushnil$handle() {
        return lua_h.lua_pushnil.HANDLE;
    }

    public static MemorySegment lua_pushnil$address() {
        return lua_h.lua_pushnil.ADDR;
    }

    public static void lua_pushnil(MemorySegment memorySegment) {
        MethodHandle methodHandle = lua_h.lua_pushnil.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_pushnil", memorySegment);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_pushnumber$descriptor() {
        return lua_h.lua_pushnumber.DESC;
    }

    public static MethodHandle lua_pushnumber$handle() {
        return lua_h.lua_pushnumber.HANDLE;
    }

    public static MemorySegment lua_pushnumber$address() {
        return lua_h.lua_pushnumber.ADDR;
    }

    public static void lua_pushnumber(MemorySegment memorySegment, double d) {
        MethodHandle methodHandle = lua_h.lua_pushnumber.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_pushnumber", memorySegment, d);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment, (double) d);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_pushinteger$descriptor() {
        return lua_h.lua_pushinteger.DESC;
    }

    public static MethodHandle lua_pushinteger$handle() {
        return lua_h.lua_pushinteger.HANDLE;
    }

    public static MemorySegment lua_pushinteger$address() {
        return lua_h.lua_pushinteger.ADDR;
    }

    public static void lua_pushinteger(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_pushinteger.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_pushinteger", memorySegment, i);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_pushinteger64$descriptor() {
        return lua_h.lua_pushinteger64.DESC;
    }

    public static MethodHandle lua_pushinteger64$handle() {
        return lua_h.lua_pushinteger64.HANDLE;
    }

    public static MemorySegment lua_pushinteger64$address() {
        return lua_h.lua_pushinteger64.ADDR;
    }

    public static void lua_pushinteger64(MemorySegment memorySegment, long l) {
        MethodHandle methodHandle = lua_h.lua_pushinteger64.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_pushinteger64", memorySegment, l);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment, (long) l);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_pushunsigned$descriptor() {
        return lua_h.lua_pushunsigned.DESC;
    }

    public static MethodHandle lua_pushunsigned$handle() {
        return lua_h.lua_pushunsigned.HANDLE;
    }

    public static MemorySegment lua_pushunsigned$address() {
        return lua_h.lua_pushunsigned.ADDR;
    }

    public static void lua_pushunsigned(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_pushunsigned.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_pushunsigned", memorySegment, i);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_pushvector$descriptor() {
        return lua_h.lua_pushvector.DESC;
    }

    public static MethodHandle lua_pushvector$handle() {
        return lua_h.lua_pushvector.HANDLE;
    }

    public static MemorySegment lua_pushvector$address() {
        return lua_h.lua_pushvector.ADDR;
    }

    public static void lua_pushvector(MemorySegment memorySegment, float f, float g, float h) {
        MethodHandle methodHandle = lua_h.lua_pushvector.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_pushvector", memorySegment, f, g, h);
            }

            methodHandle.invokeExact(
                    (MemorySegment) memorySegment, (float) f, (float) g, (float) h);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_pushboolean$descriptor() {
        return lua_h.lua_pushboolean.DESC;
    }

    public static MethodHandle lua_pushboolean$handle() {
        return lua_h.lua_pushboolean.HANDLE;
    }

    public static MemorySegment lua_pushboolean$address() {
        return lua_h.lua_pushboolean.ADDR;
    }

    public static void lua_pushboolean(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_pushboolean.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_pushboolean", memorySegment, i);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_pushthread$descriptor() {
        return lua_h.lua_pushthread.DESC;
    }

    public static MethodHandle lua_pushthread$handle() {
        return lua_h.lua_pushthread.HANDLE;
    }

    public static MemorySegment lua_pushthread$address() {
        return lua_h.lua_pushthread.ADDR;
    }

    public static int lua_pushthread(MemorySegment memorySegment) {
        MethodHandle methodHandle = lua_h.lua_pushthread.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_pushthread", memorySegment);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_pushlightuserdatatagged$descriptor() {
        return lua_h.lua_pushlightuserdatatagged.DESC;
    }

    public static MethodHandle lua_pushlightuserdatatagged$handle() {
        return lua_h.lua_pushlightuserdatatagged.HANDLE;
    }

    public static MemorySegment lua_pushlightuserdatatagged$address() {
        return lua_h.lua_pushlightuserdatatagged.ADDR;
    }

    public static void lua_pushlightuserdatatagged(
            MemorySegment memorySegment, MemorySegment memorySegment1, int i) {
        MethodHandle methodHandle = lua_h.lua_pushlightuserdatatagged.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_pushlightuserdatatagged", memorySegment, memorySegment1, i);
            }

            methodHandle.invokeExact(
                    (MemorySegment) memorySegment, (MemorySegment) memorySegment1, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_rawgetfield$descriptor() {
        return lua_h.lua_rawgetfield.DESC;
    }

    public static MethodHandle lua_rawgetfield$handle() {
        return lua_h.lua_rawgetfield.HANDLE;
    }

    public static MemorySegment lua_rawgetfield$address() {
        return lua_h.lua_rawgetfield.ADDR;
    }

    public static int lua_rawgetfield(
            MemorySegment memorySegment, int i, MemorySegment memorySegment1) {
        MethodHandle methodHandle = lua_h.lua_rawgetfield.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_rawgetfield", memorySegment, i, memorySegment1);
            }

            return (int)
                    methodHandle.invokeExact(
                            (MemorySegment) memorySegment, (int) i, (MemorySegment) memorySegment1);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_rawget$descriptor() {
        return lua_h.lua_rawget.DESC;
    }

    public static MethodHandle lua_rawget$handle() {
        return lua_h.lua_rawget.HANDLE;
    }

    public static MemorySegment lua_rawget$address() {
        return lua_h.lua_rawget.ADDR;
    }

    public static int lua_rawget(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_rawget.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_rawget", memorySegment, i);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_rawgeti$descriptor() {
        return lua_h.lua_rawgeti.DESC;
    }

    public static MethodHandle lua_rawgeti$handle() {
        return lua_h.lua_rawgeti.HANDLE;
    }

    public static MemorySegment lua_rawgeti$address() {
        return lua_h.lua_rawgeti.ADDR;
    }

    public static int lua_rawgeti(MemorySegment memorySegment, int i, int j) {
        MethodHandle methodHandle = lua_h.lua_rawgeti.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_rawgeti", memorySegment, i, j);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i, (int) j);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_rawgetptagged$descriptor() {
        return lua_h.lua_rawgetptagged.DESC;
    }

    public static MethodHandle lua_rawgetptagged$handle() {
        return lua_h.lua_rawgetptagged.HANDLE;
    }

    public static MemorySegment lua_rawgetptagged$address() {
        return lua_h.lua_rawgetptagged.ADDR;
    }

    public static int lua_rawgetptagged(
            MemorySegment memorySegment, int i, MemorySegment memorySegment1, int j) {
        MethodHandle methodHandle = lua_h.lua_rawgetptagged.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_rawgetptagged", memorySegment, i, memorySegment1, j);
            }

            return (int)
                    methodHandle.invokeExact(
                            (MemorySegment) memorySegment,
                            (int) i,
                            (MemorySegment) memorySegment1,
                            (int) j);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_setreadonly$descriptor() {
        return lua_h.lua_setreadonly.DESC;
    }

    public static MethodHandle lua_setreadonly$handle() {
        return lua_h.lua_setreadonly.HANDLE;
    }

    public static MemorySegment lua_setreadonly$address() {
        return lua_h.lua_setreadonly.ADDR;
    }

    public static void lua_setreadonly(MemorySegment memorySegment, int i, int j) {
        MethodHandle methodHandle = lua_h.lua_setreadonly.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_setreadonly", memorySegment, i, j);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment, (int) i, (int) j);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_getreadonly$descriptor() {
        return lua_h.lua_getreadonly.DESC;
    }

    public static MethodHandle lua_getreadonly$handle() {
        return lua_h.lua_getreadonly.HANDLE;
    }

    public static MemorySegment lua_getreadonly$address() {
        return lua_h.lua_getreadonly.ADDR;
    }

    public static int lua_getreadonly(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_getreadonly.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_getreadonly", memorySegment, i);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_getmetatable$descriptor() {
        return lua_h.lua_getmetatable.DESC;
    }

    public static MethodHandle lua_getmetatable$handle() {
        return lua_h.lua_getmetatable.HANDLE;
    }

    public static MemorySegment lua_getmetatable$address() {
        return lua_h.lua_getmetatable.ADDR;
    }

    public static int lua_getmetatable(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_getmetatable.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_getmetatable", memorySegment, i);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor luau_load$descriptor() {
        return lua_h.luau_load.DESC;
    }

    public static MethodHandle luau_load$handle() {
        return lua_h.luau_load.HANDLE;
    }

    public static MemorySegment luau_load$address() {
        return lua_h.luau_load.ADDR;
    }

    public static int luau_load(
            MemorySegment memorySegment,
            MemorySegment memorySegment1,
            MemorySegment memorySegment2,
            long l,
            int i) {
        MethodHandle methodHandle = lua_h.luau_load.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("luau_load", memorySegment, memorySegment1, memorySegment2, l, i);
            }

            return (int)
                    methodHandle.invokeExact(
                            (MemorySegment) memorySegment,
                            (MemorySegment) memorySegment1,
                            (MemorySegment) memorySegment2,
                            (long) l,
                            (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_call$descriptor() {
        return lua_h.lua_call.DESC;
    }

    public static MethodHandle lua_call$handle() {
        return lua_h.lua_call.HANDLE;
    }

    public static MemorySegment lua_call$address() {
        return lua_h.lua_call.ADDR;
    }

    public static void lua_call(MemorySegment memorySegment, int i, int j) {
        MethodHandle methodHandle = lua_h.lua_call.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_call", memorySegment, i, j);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment, (int) i, (int) j);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_pcall$descriptor() {
        return lua_h.lua_pcall.DESC;
    }

    public static MethodHandle lua_pcall$handle() {
        return lua_h.lua_pcall.HANDLE;
    }

    public static MemorySegment lua_pcall$address() {
        return lua_h.lua_pcall.ADDR;
    }

    public static int lua_pcall(MemorySegment memorySegment, int i, int j, int k) {
        MethodHandle methodHandle = lua_h.lua_pcall.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_pcall", memorySegment, i, j, k);
            }

            return (int)
                    methodHandle.invokeExact(
                            (MemorySegment) memorySegment, (int) i, (int) j, (int) k);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_resume$descriptor() {
        return lua_h.lua_resume.DESC;
    }

    public static MethodHandle lua_resume$handle() {
        return lua_h.lua_resume.HANDLE;
    }

    public static MemorySegment lua_resume$address() {
        return lua_h.lua_resume.ADDR;
    }

    public static int lua_resume(MemorySegment memorySegment, MemorySegment memorySegment1, int i) {
        MethodHandle methodHandle = lua_h.lua_resume.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_resume", memorySegment, memorySegment1, i);
            }

            return (int)
                    methodHandle.invokeExact(
                            (MemorySegment) memorySegment, (MemorySegment) memorySegment1, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_resumeerror$descriptor() {
        return lua_h.lua_resumeerror.DESC;
    }

    public static MethodHandle lua_resumeerror$handle() {
        return lua_h.lua_resumeerror.HANDLE;
    }

    public static MemorySegment lua_resumeerror$address() {
        return lua_h.lua_resumeerror.ADDR;
    }

    public static int lua_resumeerror(MemorySegment memorySegment, MemorySegment memorySegment1) {
        MethodHandle methodHandle = lua_h.lua_resumeerror.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_resumeerror", memorySegment, memorySegment1);
            }

            return (int)
                    methodHandle.invokeExact(
                            (MemorySegment) memorySegment, (MemorySegment) memorySegment1);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_status$descriptor() {
        return lua_h.lua_status.DESC;
    }

    public static MethodHandle lua_status$handle() {
        return lua_h.lua_status.HANDLE;
    }

    public static MemorySegment lua_status$address() {
        return lua_h.lua_status.ADDR;
    }

    public static int lua_status(MemorySegment memorySegment) {
        MethodHandle methodHandle = lua_h.lua_status.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_status", memorySegment);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_isyieldable$descriptor() {
        return lua_h.lua_isyieldable.DESC;
    }

    public static MethodHandle lua_isyieldable$handle() {
        return lua_h.lua_isyieldable.HANDLE;
    }

    public static MemorySegment lua_isyieldable$address() {
        return lua_h.lua_isyieldable.ADDR;
    }

    public static int lua_isyieldable(MemorySegment memorySegment) {
        MethodHandle methodHandle = lua_h.lua_isyieldable.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_isyieldable", memorySegment);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_getthreaddata$descriptor() {
        return lua_h.lua_getthreaddata.DESC;
    }

    public static MethodHandle lua_getthreaddata$handle() {
        return lua_h.lua_getthreaddata.HANDLE;
    }

    public static MemorySegment lua_getthreaddata$address() {
        return lua_h.lua_getthreaddata.ADDR;
    }

    public static MemorySegment lua_getthreaddata(MemorySegment memorySegment) {
        MethodHandle methodHandle = lua_h.lua_getthreaddata.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_getthreaddata", memorySegment);
            }

            return (MemorySegment) methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_setthreaddata$descriptor() {
        return lua_h.lua_setthreaddata.DESC;
    }

    public static MethodHandle lua_setthreaddata$handle() {
        return lua_h.lua_setthreaddata.HANDLE;
    }

    public static MemorySegment lua_setthreaddata$address() {
        return lua_h.lua_setthreaddata.ADDR;
    }

    public static void lua_setthreaddata(
            MemorySegment memorySegment, MemorySegment memorySegment1) {
        MethodHandle methodHandle = lua_h.lua_setthreaddata.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_setthreaddata", memorySegment, memorySegment1);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment, (MemorySegment) memorySegment1);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_costatus$descriptor() {
        return lua_h.lua_costatus.DESC;
    }

    public static MethodHandle lua_costatus$handle() {
        return lua_h.lua_costatus.HANDLE;
    }

    public static MemorySegment lua_costatus$address() {
        return lua_h.lua_costatus.ADDR;
    }

    public static int lua_costatus(MemorySegment memorySegment, MemorySegment memorySegment1) {
        MethodHandle methodHandle = lua_h.lua_costatus.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_costatus", memorySegment, memorySegment1);
            }

            return (int)
                    methodHandle.invokeExact(
                            (MemorySegment) memorySegment, (MemorySegment) memorySegment1);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_gc$descriptor() {
        return lua_h.lua_gc.DESC;
    }

    public static MethodHandle lua_gc$handle() {
        return lua_h.lua_gc.HANDLE;
    }

    public static MemorySegment lua_gc$address() {
        return lua_h.lua_gc.ADDR;
    }

    public static int lua_gc(MemorySegment memorySegment, int i, int j) {
        MethodHandle methodHandle = lua_h.lua_gc.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_gc", memorySegment, i, j);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i, (int) j);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_setmemcat$descriptor() {
        return lua_h.lua_setmemcat.DESC;
    }

    public static MethodHandle lua_setmemcat$handle() {
        return lua_h.lua_setmemcat.HANDLE;
    }

    public static MemorySegment lua_setmemcat$address() {
        return lua_h.lua_setmemcat.ADDR;
    }

    public static void lua_setmemcat(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_setmemcat.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_setmemcat", memorySegment, i);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_totalbytes$descriptor() {
        return lua_h.lua_totalbytes.DESC;
    }

    public static MethodHandle lua_totalbytes$handle() {
        return lua_h.lua_totalbytes.HANDLE;
    }

    public static MemorySegment lua_totalbytes$address() {
        return lua_h.lua_totalbytes.ADDR;
    }

    public static long lua_totalbytes(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_totalbytes.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_totalbytes", memorySegment, i);
            }

            return (long) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_rawiter$descriptor() {
        return lua_h.lua_rawiter.DESC;
    }

    public static MethodHandle lua_rawiter$handle() {
        return lua_h.lua_rawiter.HANDLE;
    }

    public static MemorySegment lua_rawiter$address() {
        return lua_h.lua_rawiter.ADDR;
    }

    public static int lua_rawiter(MemorySegment memorySegment, int i, int j) {
        MethodHandle methodHandle = lua_h.lua_rawiter.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_rawiter", memorySegment, i, j);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i, (int) j);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_setpointerencodekey$descriptor() {
        return lua_h.lua_setpointerencodekey.DESC;
    }

    public static MethodHandle lua_setpointerencodekey$handle() {
        return lua_h.lua_setpointerencodekey.HANDLE;
    }

    public static MemorySegment lua_setpointerencodekey$address() {
        return lua_h.lua_setpointerencodekey.ADDR;
    }

    public static void lua_setpointerencodekey(
            MemorySegment memorySegment, long l, long m, long n, long o) {
        MethodHandle methodHandle = lua_h.lua_setpointerencodekey.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_setpointerencodekey", memorySegment, l, m, n, o);
            }

            methodHandle.invokeExact(
                    (MemorySegment) memorySegment, (long) l, (long) m, (long) n, (long) o);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_setuserdatatag$descriptor() {
        return lua_h.lua_setuserdatatag.DESC;
    }

    public static MethodHandle lua_setuserdatatag$handle() {
        return lua_h.lua_setuserdatatag.HANDLE;
    }

    public static MemorySegment lua_setuserdatatag$address() {
        return lua_h.lua_setuserdatatag.ADDR;
    }

    public static void lua_setuserdatatag(MemorySegment memorySegment, int i, int j) {
        MethodHandle methodHandle = lua_h.lua_setuserdatatag.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_setuserdatatag", memorySegment, i, j);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment, (int) i, (int) j);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_setuserdatadtor$descriptor() {
        return lua_h.lua_setuserdatadtor.DESC;
    }

    public static MethodHandle lua_setuserdatadtor$handle() {
        return lua_h.lua_setuserdatadtor.HANDLE;
    }

    public static MemorySegment lua_setuserdatadtor$address() {
        return lua_h.lua_setuserdatadtor.ADDR;
    }

    public static void lua_setuserdatadtor(
            MemorySegment memorySegment, int i, MemorySegment memorySegment1) {
        MethodHandle methodHandle = lua_h.lua_setuserdatadtor.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_setuserdatadtor", memorySegment, i, memorySegment1);
            }

            methodHandle.invokeExact(
                    (MemorySegment) memorySegment, (int) i, (MemorySegment) memorySegment1);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_weakref$descriptor() {
        return lua_h.lua_weakref.DESC;
    }

    public static MethodHandle lua_weakref$handle() {
        return lua_h.lua_weakref.HANDLE;
    }

    public static MemorySegment lua_weakref$address() {
        return lua_h.lua_weakref.ADDR;
    }

    public static int lua_weakref(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_weakref.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_weakref", memorySegment, i);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_weakunref$descriptor() {
        return lua_h.lua_weakunref.DESC;
    }

    public static MethodHandle lua_weakunref$handle() {
        return lua_h.lua_weakunref.HANDLE;
    }

    public static MemorySegment lua_weakunref$address() {
        return lua_h.lua_weakunref.ADDR;
    }

    public static int lua_weakunref(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_weakunref.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_weakunref", memorySegment, i);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_getweakref$descriptor() {
        return lua_h.lua_getweakref.DESC;
    }

    public static MethodHandle lua_getweakref$handle() {
        return lua_h.lua_getweakref.HANDLE;
    }

    public static MemorySegment lua_getweakref$address() {
        return lua_h.lua_getweakref.ADDR;
    }

    public static int lua_getweakref(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_getweakref.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_getweakref", memorySegment, i);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_setuserdatametatable$descriptor() {
        return lua_h.lua_setuserdatametatable.DESC;
    }

    public static MethodHandle lua_setuserdatametatable$handle() {
        return lua_h.lua_setuserdatametatable.HANDLE;
    }

    public static MemorySegment lua_setuserdatametatable$address() {
        return lua_h.lua_setuserdatametatable.ADDR;
    }

    public static void lua_setuserdatametatable(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_setuserdatametatable.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_setuserdatametatable", memorySegment, i);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_getuserdatametatable$descriptor() {
        return lua_h.lua_getuserdatametatable.DESC;
    }

    public static MethodHandle lua_getuserdatametatable$handle() {
        return lua_h.lua_getuserdatametatable.HANDLE;
    }

    public static MemorySegment lua_getuserdatametatable$address() {
        return lua_h.lua_getuserdatametatable.ADDR;
    }

    public static void lua_getuserdatametatable(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_getuserdatametatable.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_getuserdatametatable", memorySegment, i);
            }

            methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_getuserdataname$descriptor() {
        return lua_h.lua_getuserdataname.DESC;
    }

    public static MethodHandle lua_getuserdataname$handle() {
        return lua_h.lua_getuserdataname.HANDLE;
    }

    public static MemorySegment lua_getuserdataname$address() {
        return lua_h.lua_getuserdataname.ADDR;
    }

    public static MemorySegment lua_getuserdataname(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_getuserdataname.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_getuserdataname", memorySegment, i);
            }

            return (MemorySegment) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_getlightuserdataname$descriptor() {
        return lua_h.lua_getlightuserdataname.DESC;
    }

    public static MethodHandle lua_getlightuserdataname$handle() {
        return lua_h.lua_getlightuserdataname.HANDLE;
    }

    public static MemorySegment lua_getlightuserdataname$address() {
        return lua_h.lua_getlightuserdataname.ADDR;
    }

    public static MemorySegment lua_getlightuserdataname(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_getlightuserdataname.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_getlightuserdataname", memorySegment, i);
            }

            return (MemorySegment) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_usesexport$descriptor() {
        return lua_h.lua_usesexport.DESC;
    }

    public static MethodHandle lua_usesexport$handle() {
        return lua_h.lua_usesexport.HANDLE;
    }

    public static MemorySegment lua_usesexport$address() {
        return lua_h.lua_usesexport.ADDR;
    }

    public static int lua_usesexport(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_usesexport.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_usesexport", memorySegment, i);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_ref$descriptor() {
        return lua_h.lua_ref.DESC;
    }

    public static MethodHandle lua_ref$handle() {
        return lua_h.lua_ref.HANDLE;
    }

    public static MemorySegment lua_ref$address() {
        return lua_h.lua_ref.ADDR;
    }

    public static int lua_ref(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_ref.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_ref", memorySegment, i);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_unref$descriptor() {
        return lua_h.lua_unref.DESC;
    }

    public static MethodHandle lua_unref$handle() {
        return lua_h.lua_unref.HANDLE;
    }

    public static MemorySegment lua_unref$address() {
        return lua_h.lua_unref.ADDR;
    }

    public static int lua_unref(MemorySegment memorySegment, int i) {
        MethodHandle methodHandle = lua_h.lua_unref.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_unref", memorySegment, i);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_stackdepth$descriptor() {
        return lua_h.lua_stackdepth.DESC;
    }

    public static MethodHandle lua_stackdepth$handle() {
        return lua_h.lua_stackdepth.HANDLE;
    }

    public static MemorySegment lua_stackdepth$address() {
        return lua_h.lua_stackdepth.ADDR;
    }

    public static int lua_stackdepth(MemorySegment memorySegment) {
        MethodHandle methodHandle = lua_h.lua_stackdepth.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_stackdepth", memorySegment);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_getinfo$descriptor() {
        return lua_h.lua_getinfo.DESC;
    }

    public static MethodHandle lua_getinfo$handle() {
        return lua_h.lua_getinfo.HANDLE;
    }

    public static MemorySegment lua_getinfo$address() {
        return lua_h.lua_getinfo.ADDR;
    }

    public static int lua_getinfo(
            MemorySegment memorySegment,
            int i,
            MemorySegment memorySegment1,
            MemorySegment memorySegment2) {
        MethodHandle methodHandle = lua_h.lua_getinfo.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_getinfo", memorySegment, i, memorySegment1, memorySegment2);
            }

            return (int)
                    methodHandle.invokeExact(
                            (MemorySegment) memorySegment,
                            (int) i,
                            (MemorySegment) memorySegment1,
                            (MemorySegment) memorySegment2);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_getargument$descriptor() {
        return lua_h.lua_getargument.DESC;
    }

    public static MethodHandle lua_getargument$handle() {
        return lua_h.lua_getargument.HANDLE;
    }

    public static MemorySegment lua_getargument$address() {
        return lua_h.lua_getargument.ADDR;
    }

    public static int lua_getargument(MemorySegment memorySegment, int i, int j) {
        MethodHandle methodHandle = lua_h.lua_getargument.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_getargument", memorySegment, i, j);
            }

            return (int) methodHandle.invokeExact((MemorySegment) memorySegment, (int) i, (int) j);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_getlocal$descriptor() {
        return lua_h.lua_getlocal.DESC;
    }

    public static MethodHandle lua_getlocal$handle() {
        return lua_h.lua_getlocal.HANDLE;
    }

    public static MemorySegment lua_getlocal$address() {
        return lua_h.lua_getlocal.ADDR;
    }

    public static MemorySegment lua_getlocal(MemorySegment memorySegment, int i, int j) {
        MethodHandle methodHandle = lua_h.lua_getlocal.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_getlocal", memorySegment, i, j);
            }

            return (MemorySegment)
                    methodHandle.invokeExact((MemorySegment) memorySegment, (int) i, (int) j);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_setlocal$descriptor() {
        return lua_h.lua_setlocal.DESC;
    }

    public static MethodHandle lua_setlocal$handle() {
        return lua_h.lua_setlocal.HANDLE;
    }

    public static MemorySegment lua_setlocal$address() {
        return lua_h.lua_setlocal.ADDR;
    }

    public static MemorySegment lua_setlocal(MemorySegment memorySegment, int i, int j) {
        MethodHandle methodHandle = lua_h.lua_setlocal.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_setlocal", memorySegment, i, j);
            }

            return (MemorySegment)
                    methodHandle.invokeExact((MemorySegment) memorySegment, (int) i, (int) j);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_getupvalue$descriptor() {
        return lua_h.lua_getupvalue.DESC;
    }

    public static MethodHandle lua_getupvalue$handle() {
        return lua_h.lua_getupvalue.HANDLE;
    }

    public static MemorySegment lua_getupvalue$address() {
        return lua_h.lua_getupvalue.ADDR;
    }

    public static MemorySegment lua_getupvalue(MemorySegment memorySegment, int i, int j) {
        MethodHandle methodHandle = lua_h.lua_getupvalue.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_getupvalue", memorySegment, i, j);
            }

            return (MemorySegment)
                    methodHandle.invokeExact((MemorySegment) memorySegment, (int) i, (int) j);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_setupvalue$descriptor() {
        return lua_h.lua_setupvalue.DESC;
    }

    public static MethodHandle lua_setupvalue$handle() {
        return lua_h.lua_setupvalue.HANDLE;
    }

    public static MemorySegment lua_setupvalue$address() {
        return lua_h.lua_setupvalue.ADDR;
    }

    public static MemorySegment lua_setupvalue(MemorySegment memorySegment, int i, int j) {
        MethodHandle methodHandle = lua_h.lua_setupvalue.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_setupvalue", memorySegment, i, j);
            }

            return (MemorySegment)
                    methodHandle.invokeExact((MemorySegment) memorySegment, (int) i, (int) j);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_debugtrace$descriptor() {
        return lua_h.lua_debugtrace.DESC;
    }

    public static MethodHandle lua_debugtrace$handle() {
        return lua_h.lua_debugtrace.HANDLE;
    }

    public static MemorySegment lua_debugtrace$address() {
        return lua_h.lua_debugtrace.ADDR;
    }

    public static MemorySegment lua_debugtrace(MemorySegment memorySegment) {
        MethodHandle methodHandle = lua_h.lua_debugtrace.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_debugtrace", memorySegment);
            }

            return (MemorySegment) methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_getcoverage$descriptor() {
        return lua_h.lua_getcoverage.DESC;
    }

    public static MethodHandle lua_getcoverage$handle() {
        return lua_h.lua_getcoverage.HANDLE;
    }

    public static MemorySegment lua_getcoverage$address() {
        return lua_h.lua_getcoverage.ADDR;
    }

    public static void lua_getcoverage(
            MemorySegment memorySegment,
            int i,
            MemorySegment memorySegment1,
            MemorySegment memorySegment2) {
        MethodHandle methodHandle = lua_h.lua_getcoverage.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_getcoverage", memorySegment, i, memorySegment1, memorySegment2);
            }

            methodHandle.invokeExact(
                    (MemorySegment) memorySegment,
                    (int) i,
                    (MemorySegment) memorySegment1,
                    (MemorySegment) memorySegment2);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static FunctionDescriptor lua_callbacks$descriptor() {
        return lua_h.lua_callbacks.DESC;
    }

    public static MethodHandle lua_callbacks$handle() {
        return lua_h.lua_callbacks.HANDLE;
    }

    public static MemorySegment lua_callbacks$address() {
        return lua_h.lua_callbacks.ADDR;
    }

    public static MemorySegment lua_callbacks(MemorySegment memorySegment) {
        MethodHandle methodHandle = lua_h.lua_callbacks.HANDLE;

        try {
            if (TRACE_DOWNCALLS) {
                traceDowncall("lua_callbacks", memorySegment);
            }

            return (MemorySegment) methodHandle.invokeExact((MemorySegment) memorySegment);
        } catch (Throwable throwable) {
            throw new AssertionError("should not reach here", throwable);
        }
    }

    public static int LUA_REGISTRYINDEX() {
        return -10000;
    }

    public static int LUA_ENVIRONINDEX() {
        return -10001;
    }

    public static int LUA_GLOBALSINDEX() {
        return -10002;
    }

    private static class lua_absindex {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_absindex");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_call {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(lua_h.C_POINTER, lua_h.C_INT, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_call");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_callbacks {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_POINTER, lua_h.C_POINTER);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_callbacks");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_checkstack {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_checkstack");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_close {
        public static final FunctionDescriptor DESC = FunctionDescriptor.ofVoid(lua_h.C_POINTER);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_close");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_costatus {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER, lua_h.C_POINTER);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_costatus");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_debugtrace {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_POINTER, lua_h.C_POINTER);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_debugtrace");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_gc {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER, lua_h.C_INT, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_gc");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_getargument {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER, lua_h.C_INT, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_getargument");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_getcoverage {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(
                        lua_h.C_POINTER, lua_h.C_INT, lua_h.C_POINTER, lua_h.C_POINTER);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_getcoverage");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_getinfo {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(
                        lua_h.C_INT,
                        lua_h.C_POINTER,
                        lua_h.C_INT,
                        lua_h.C_POINTER,
                        lua_h.C_POINTER);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_getinfo");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_getlightuserdataname {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_POINTER, lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_getlightuserdataname");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_getlocal {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_POINTER, lua_h.C_POINTER, lua_h.C_INT, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_getlocal");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_getmetatable {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_getmetatable");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_getreadonly {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_getreadonly");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_getthreaddata {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_POINTER, lua_h.C_POINTER);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_getthreaddata");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_gettop {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_gettop");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_getupvalue {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_POINTER, lua_h.C_POINTER, lua_h.C_INT, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_getupvalue");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_getuserdatametatable {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_getuserdatametatable");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_getuserdataname {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_POINTER, lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_getuserdataname");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_getweakref {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_getweakref");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_insert {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_insert");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_isLfunction {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_isLfunction");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_iscfunction {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_iscfunction");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_isnumber {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_isnumber");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_isstring {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_isstring");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_isthreadreset {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_isthreadreset");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_isuserdata {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_isuserdata");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_isyieldable {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_isyieldable");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_lightuserdatatag {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_lightuserdatatag");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_mainthread {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_POINTER, lua_h.C_POINTER);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_mainthread");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_namecallatom {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_POINTER, lua_h.C_POINTER, lua_h.C_POINTER);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_namecallatom");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_pcall {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(
                        lua_h.C_INT, lua_h.C_POINTER, lua_h.C_INT, lua_h.C_INT, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_pcall");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_pushboolean {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_pushboolean");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_pushinteger {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_pushinteger");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_pushinteger64 {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(lua_h.C_POINTER, lua_h.C_LONG);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_pushinteger64");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_pushlightuserdatatagged {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(lua_h.C_POINTER, lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_pushlightuserdatatagged");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_pushnil {
        public static final FunctionDescriptor DESC = FunctionDescriptor.ofVoid(lua_h.C_POINTER);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_pushnil");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_pushnumber {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(lua_h.C_POINTER, lua_h.C_DOUBLE);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_pushnumber");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_pushthread {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_pushthread");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_pushunsigned {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_pushunsigned");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_pushvalue {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_pushvalue");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_pushvector {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(
                        lua_h.C_POINTER, lua_h.C_FLOAT, lua_h.C_FLOAT, lua_h.C_FLOAT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_pushvector");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_rawcheckstack {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_rawcheckstack");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_rawequal {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER, lua_h.C_INT, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_rawequal");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_rawget {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_rawget");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_rawgetfield {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER, lua_h.C_INT, lua_h.C_POINTER);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_rawgetfield");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_rawgeti {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER, lua_h.C_INT, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_rawgeti");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_rawgetptagged {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(
                        lua_h.C_INT, lua_h.C_POINTER, lua_h.C_INT, lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_rawgetptagged");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_rawiter {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER, lua_h.C_INT, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_rawiter");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_ref {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_ref");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_remove {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_remove");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_replace {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_replace");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_resume {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER, lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_resume");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_resumeerror {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER, lua_h.C_POINTER);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_resumeerror");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_setlocal {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_POINTER, lua_h.C_POINTER, lua_h.C_INT, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_setlocal");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_setmemcat {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_setmemcat");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_setpointerencodekey {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(
                        lua_h.C_POINTER, lua_h.C_LONG, lua_h.C_LONG, lua_h.C_LONG, lua_h.C_LONG);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_setpointerencodekey");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_setreadonly {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(lua_h.C_POINTER, lua_h.C_INT, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_setreadonly");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_setthreaddata {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(lua_h.C_POINTER, lua_h.C_POINTER);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_setthreaddata");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_settop {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_settop");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_setupvalue {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_POINTER, lua_h.C_POINTER, lua_h.C_INT, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_setupvalue");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_setuserdatadtor {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(lua_h.C_POINTER, lua_h.C_INT, lua_h.C_POINTER);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_setuserdatadtor");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_setuserdatametatable {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_setuserdatametatable");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_setuserdatatag {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.ofVoid(lua_h.C_POINTER, lua_h.C_INT, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_setuserdatatag");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_stackdepth {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_stackdepth");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_status {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_status");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_toboolean {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_toboolean");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_tobuffer {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(
                        lua_h.C_POINTER, lua_h.C_POINTER, lua_h.C_INT, lua_h.C_POINTER);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_tobuffer");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_tocfunction {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_POINTER, lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_tocfunction");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_tointeger64 {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_LONG, lua_h.C_POINTER, lua_h.C_INT, lua_h.C_POINTER);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_tointeger64");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_tointegerx {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER, lua_h.C_INT, lua_h.C_POINTER);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_tointegerx");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_tolightuserdata {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_POINTER, lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_tolightuserdata");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_tolightuserdatatagged {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_POINTER, lua_h.C_POINTER, lua_h.C_INT, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_tolightuserdatatagged");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_tolstringatom {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(
                        lua_h.C_POINTER,
                        lua_h.C_POINTER,
                        lua_h.C_INT,
                        lua_h.C_POINTER,
                        lua_h.C_POINTER);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_tolstringatom");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_tonumberx {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(
                        lua_h.C_DOUBLE, lua_h.C_POINTER, lua_h.C_INT, lua_h.C_POINTER);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_tonumberx");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_topointer {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_POINTER, lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_topointer");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_totalbytes {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_LONG, lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_totalbytes");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_tothread {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_POINTER, lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_tothread");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_tounsignedx {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER, lua_h.C_INT, lua_h.C_POINTER);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_tounsignedx");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_touserdata {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_POINTER, lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_touserdata");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_touserdatatagged {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_POINTER, lua_h.C_POINTER, lua_h.C_INT, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_touserdatatagged");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_tovector {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_POINTER, lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_tovector");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_type {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_type");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_unref {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_unref");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_userdatatag {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_userdatatag");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_usesexport {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_usesexport");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_weakref {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_weakref");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class lua_weakunref {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(lua_h.C_INT, lua_h.C_POINTER, lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("lua_weakunref");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }

    private static class luau_load {
        public static final FunctionDescriptor DESC =
                FunctionDescriptor.of(
                        lua_h.C_INT,
                        lua_h.C_POINTER,
                        lua_h.C_POINTER,
                        lua_h.C_POINTER,
                        lua_h.C_LONG,
                        lua_h.C_INT);
        public static final MemorySegment ADDR = lua_h.findOrThrow("luau_load");
        public static final MethodHandle HANDLE = Linker.nativeLinker().downcallHandle(ADDR, DESC);
    }
}
