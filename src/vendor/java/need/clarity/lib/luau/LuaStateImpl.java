package need.clarity.lib.luau;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.Map.Entry;
import java.util.regex.Pattern;
import need.clarity.lib.luau.internal.vm.luaW_newuserdatadtor$dtor;
import need.clarity.lib.luau.internal.vm.luaW_userdata;
import need.clarity.lib.luau.internal.vm.lua_Alloc;
import need.clarity.lib.luau.internal.vm.lua_CFunction;
import need.clarity.lib.luau.internal.vm.lua_Callbacks;
import need.clarity.lib.luau.internal.vm.lua_Coverage;
import need.clarity.lib.luau.internal.vm.lua_Debug;
import need.clarity.lib.luau.internal.vm.lua_Destructor;
import need.clarity.lib.luau.internal.vm.lua_h;
import need.clarity.lib.luau.internal.vm.luacodegen_h;
import need.clarity.lib.luau.internal.vm.luajitinliner_h;
import need.clarity.lib.luau.internal.vm.lualib_h;
import need.clarity.lib.luau.internal.vm.luaujava_h;
import need.clarity.lib.luau.require.RequireImpl;
import need.clarity.lib.luau.require.RequireResolver;
import need.clarity.lib.luau.util.GlobalRef;
import need.clarity.lib.luau.util.NativeLibraryLoader;
import org.intellij.lang.annotations.PrintFormat;
import org.jetbrains.annotations.CheckReturnValue;
import org.jetbrains.annotations.Nullable;

record LuaStateImpl(MemorySegment L) implements LuaState {
    private static final String ASSERT_HANDLER = System.getProperty("luau.assert-handler");
    private static final boolean SHOW_COMPLETE_BACKTRACE =
            Boolean.getBoolean("luau.show-complete-backtrace");
    private static final boolean NO_BACKTRACE_MERGE = Boolean.getBoolean("luau.no-backtrace-merge");
    private static final boolean MASK_POINTERS =
            !"false".equalsIgnoreCase(System.getProperty("luau.mask-pointers"));
    private static final SecureRandom RANDOM = new SecureRandom();
    static final int LIGHT_USERDATA_TAG_LIMIT;
    static final int USERDATA_TAG_LIMIT;
    static final int MEMORY_CATEGORIES;
    static final int REGISTRY_INDEX;
    static final int GLOBALS_INDEX;
    private static final int PCALLYIELDABLE_NOCONT = -2;
    static final int DISPATCH_UPVALUES = 2;
    private static final Pattern DEFAULT_ERROR_TRACE_REGEX;
    private static final MemorySegment UNTAGGED_UDATA_DTOR;
    private static final MemorySegment TAGGED_UDATA_DTOR;
    private static final MemorySegment PCALL_ERRFUNC_REF;
    private static final MemorySegment USERTHREAD_CALLBACK;
    private static final MemorySegment LUA_DEBUG_WHAT;

    static LuaState newState(@Nullable MemorySegment memorySegment) {
        MemorySegment memorySegment1 =
                luaujava_h.luaW_newstate(
                        Objects.requireNonNullElse(memorySegment, MemorySegment.NULL));
        if (memorySegment1.equals(MemorySegment.NULL)) {
            throw new IllegalStateException("Failed to create new Lua state");
        }

        MemorySegment memorySegment2 = lua_h.lua_callbacks(memorySegment1);
        lua_Callbacks.userthread(memorySegment2, USERTHREAD_CALLBACK);
        Arena arena = Arena.ofShared();
        MemorySegment memorySegment3 = arena.allocate(luaW_userdata.layout());
        long l = GlobalRef.newref(new LuaCallbacksImpl.JavaCallbacks(arena));
        luaW_userdata.javadata(memorySegment3, MemorySegment.ofAddress(l));
        lua_Callbacks.userdata(memorySegment2, memorySegment3);

        for (int i = 0; i < USERDATA_TAG_LIMIT; i++) {
            lua_h.lua_setuserdatadtor(memorySegment1, i, TAGGED_UDATA_DTOR);
        }

        if (MASK_POINTERS) {
            lua_h.lua_setpointerencodekey(
                    memorySegment1,
                    RANDOM.nextLong(),
                    RANDOM.nextLong(),
                    RANDOM.nextLong(),
                    RANDOM.nextLong());
        }

        return new LuaStateImpl(memorySegment1);
    }

    @Override
    public void close() {
        this.setThreadData(null);
        MemorySegment memorySegment = lua_h.lua_callbacks(this.L);
        MemorySegment memorySegment1 = lua_Callbacks.userdata(memorySegment);
        long l = luaW_userdata.javadata(memorySegment1).address();
        Arena arena = ((LuaCallbacksImpl.JavaCallbacks) GlobalRef.get(l)).arena;
        lua_h.lua_close(this.L);
        GlobalRef.unref(l);
        arena.close();
    }

    @Override
    public LuaState newThread() {
        MemorySegment memorySegment = luaujava_h.luaW_newthread(this.L);
        this.propagateException();
        return new LuaStateImpl(memorySegment);
    }

    @Override
    public LuaState mainThread() {
        return new LuaStateImpl(lua_h.lua_mainthread(this.L));
    }

    @Override
    public void resetThread() {
        luaujava_h.luaW_resetthread(this.L);
        this.propagateException();
    }

    @Override
    public boolean isThreadReset() {
        return lua_h.lua_isthreadreset(this.L) != 0;
    }

    @Override
    public int absIndex(int i) {
        return lua_h.lua_absindex(this.L, i);
    }

    @Override
    public int top() {
        return lua_h.lua_gettop(this.L);
    }

    @Override
    public void top(int i) {
        lua_h.lua_settop(this.L, i);
    }

    @Override
    public void pop(int i) {
        lua_h.lua_settop(this.L, -i - 1);
    }

    @Override
    public void pushValue(int i) {
        lua_h.lua_pushvalue(this.L, i);
    }

    @Override
    public void remove(int i) {
        lua_h.lua_remove(this.L, i);
    }

    @Override
    public void insert(int i) {
        lua_h.lua_insert(this.L, i);
    }

    @Override
    public void replace(int i) {
        lua_h.lua_replace(this.L, i);
    }

    @Override
    public void xmove(LuaState luaState, int i) {
        luaujava_h.lua_xmove(this.L, ((LuaStateImpl) luaState).L, i);
    }

    @Override
    public void xpush(LuaState luaState, int i) {
        luaujava_h.lua_xpush(this.L, ((LuaStateImpl) luaState).L, i);
    }

    @Override
    public LuaType type(int i) {
        return LuaType.byId(lua_h.lua_type(this.L, i));
    }

    @Override
    public String typeName(int i) {
        return luaujava_h.luaLW_typename(this.L, i).getString(0L, StandardCharsets.UTF_8);
    }

    @Override
    public boolean isNone(int i) {
        return this.type(i) == LuaType.NONE;
    }

    @Override
    public boolean isNil(int i) {
        return this.type(i) == LuaType.NIL;
    }

    @Override
    public boolean isNoneOrNil(int i) {
        LuaType luaType = this.type(i);
        return luaType == LuaType.NONE || luaType == LuaType.NIL;
    }

    @Override
    public boolean isBoolean(int i) {
        return this.type(i) == LuaType.BOOLEAN;
    }

    @Override
    public boolean isNumber(int i) {
        return this.type(i) == LuaType.NUMBER;
    }

    @Override
    public boolean isVector(int i) {
        return this.type(i) == LuaType.VECTOR;
    }

    @Override
    public boolean isString(int i) {
        return this.type(i) == LuaType.STRING;
    }

    @Override
    public boolean isBuffer(int i) {
        return this.type(i) == LuaType.BUFFER;
    }

    @Override
    public boolean isTable(int i) {
        return this.type(i) == LuaType.TABLE;
    }

    @Override
    public boolean isFunction(int i) {
        return this.type(i) == LuaType.FUNCTION;
    }

    @Override
    public boolean isNativeFunction(int i) {
        return lua_h.lua_iscfunction(this.L, i) != 0;
    }

    @Override
    public boolean isLuaFunction(int i) {
        return lua_h.lua_isLfunction(this.L, i) != 0;
    }

    @Override
    public boolean isUserData(int i) {
        return this.type(i) == LuaType.USERDATA;
    }

    @Override
    public boolean isLightUserData(int i) {
        return this.type(i) == LuaType.LIGHTUSERDATA;
    }

    @Override
    public boolean isThread(int i) {
        return this.type(i) == LuaType.THREAD;
    }

    @Override
    public boolean isInteger64(int i) {
        return this.type(i) == LuaType.INTEGER;
    }

    @Override
    public boolean equal(int i, int j) {
        boolean bl = luaujava_h.luaW_equal(this.L, i, j) != 0;
        this.propagateException();
        return bl;
    }

    @Override
    public boolean rawEqual(int i, int j) {
        return lua_h.lua_rawequal(this.L, i, j) != 0;
    }

    @Override
    public boolean lessThan(int i, int j) {
        int k = luaujava_h.luaW_lessthan(this.L, i, j);
        this.propagateException();
        return k != 0;
    }

    @Override
    public void concat(int i) {
        luaujava_h.luaW_concat(this.L, i);
        this.propagateException();
    }

    @Override
    public int len(int i) {
        int j = luaujava_h.luaW_objlen(this.L, i);
        this.propagateException();
        return j;
    }

    @Override
    public boolean toBoolean(int i) {
        return lua_h.lua_toboolean(this.L, i) != 0;
    }

    @Override
    public double toNumber(int i) {
        return lua_h.lua_tonumberx(this.L, i, MemorySegment.NULL);
    }

    @Nullable
    @Override
    public Double toNumberOrNull(int i) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment memorySegment = arena.allocate(ValueLayout.JAVA_INT);
            double d = lua_h.lua_tonumberx(this.L, i, memorySegment);
            return memorySegment.get(ValueLayout.JAVA_INT, 0L) != 0 ? d : null;
        }
    }

    @Override
    public int toInteger(int i) {
        return lua_h.lua_tointegerx(this.L, i, MemorySegment.NULL);
    }

    @Nullable
    @Override
    public Integer toIntegerOrNull(int i) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment memorySegment = arena.allocate(ValueLayout.JAVA_INT);
            int j = lua_h.lua_tointegerx(this.L, i, memorySegment);
            return memorySegment.get(ValueLayout.JAVA_INT, 0L) != 0 ? j : null;
        }
    }

    @Override
    public long toUnsigned(int i) {
        return Integer.toUnsignedLong(lua_h.lua_tounsignedx(this.L, i, MemorySegment.NULL));
    }

    @Nullable
    @Override
    public Long toUnsignedOrNull(int i) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment memorySegment = arena.allocate(ValueLayout.JAVA_INT);
            int j = lua_h.lua_tounsignedx(this.L, i, memorySegment);
            return memorySegment.get(ValueLayout.JAVA_INT, 0L) != 0
                    ? Integer.toUnsignedLong(j)
                    : null;
        }
    }

    @Override
    public long toInteger64(int i) {
        return lua_h.lua_tointeger64(this.L, i, MemorySegment.NULL);
    }

    @Nullable
    @Override
    public Long toInteger64OrNull(int i) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment memorySegment = arena.allocate(ValueLayout.JAVA_INT);
            long l = lua_h.lua_tointeger64(this.L, i, memorySegment);
            return memorySegment.get(ValueLayout.JAVA_INT, 0L) != 0 ? l : null;
        }
    }

    @Override
    public float @Nullable [] toVector(int i) {
        MemorySegment memorySegment = lua_h.lua_tovector(this.L, i);
        return memorySegment.equals(MemorySegment.NULL)
                ? null
                : new float[] {
                    memorySegment.getAtIndex(ValueLayout.JAVA_FLOAT, 0L),
                    memorySegment.getAtIndex(ValueLayout.JAVA_FLOAT, 1L),
                    memorySegment.getAtIndex(ValueLayout.JAVA_FLOAT, 2L)
                };
    }

    @Nullable
    @Override
    public String toString(int i) {
        return !this.isString(i) ? null : this.unsafeToString(i);
    }

    @Nullable
    @Override
    public String unsafeToString(int i) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment memorySegment = arena.allocate(ValueLayout.JAVA_LONG);
            MemorySegment memorySegment1 = luaujava_h.luaW_tolstring(this.L, i, memorySegment);
            this.propagateException();
            if (memorySegment1.equals(MemorySegment.NULL)) {
                return null;
            }

            long l = memorySegment.get(ValueLayout.JAVA_LONG, 0L);
            byte[] b = memorySegment1.asSlice(0L, l).toArray(ValueLayout.JAVA_BYTE);
            return new String(b, StandardCharsets.UTF_8);
        }
    }

    @Override
    public String toStringRepr(int i) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment memorySegment = arena.allocate(ValueLayout.JAVA_LONG);
            MemorySegment memorySegment1 = luaujava_h.luaLW_tolstring(this.L, i, memorySegment);
            this.propagateException();
            long l = memorySegment.get(ValueLayout.JAVA_LONG, 0L);
            byte[] b = memorySegment1.asSlice(0L, l).toArray(ValueLayout.JAVA_BYTE);
            this.pop(1);
            return new String(b, StandardCharsets.UTF_8);
        }
    }

    @Override
    public short toStringAtomRaw(int i) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment memorySegment = arena.allocate(ValueLayout.JAVA_SHORT);
            MemorySegment memorySegment1 =
                    lua_h.lua_tolstringatom(this.L, i, MemorySegment.NULL, memorySegment);
            return memorySegment1.equals(MemorySegment.NULL)
                    ? -1
                    : memorySegment.get(ValueLayout.JAVA_SHORT, 0L);
        }
    }

    @Nullable
    @Override
    public LuaString toStringAtom(int i) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment memorySegment = arena.allocate(ValueLayout.JAVA_INT);
            MemorySegment memorySegment1 = arena.allocate(ValueLayout.JAVA_SHORT);
            MemorySegment memorySegment2 =
                    lua_h.lua_tolstringatom(this.L, i, memorySegment, memorySegment1);
            if (memorySegment2.equals(MemorySegment.NULL)) {
                return null;
            }

            short s = memorySegment1.get(ValueLayout.JAVA_SHORT, 0L);
            if (s >= 0) {
                return new LuaString.Atom(s);
            }

            byte[] b =
                    memorySegment2
                            .reinterpret(memorySegment.get(ValueLayout.JAVA_INT, 0L))
                            .toArray(ValueLayout.JAVA_BYTE);
            return new LuaString.Str(new String(b, StandardCharsets.UTF_8));
        }
    }

    @Override
    public short nameCallAtomRaw() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment memorySegment = arena.allocate(ValueLayout.JAVA_SHORT);
            MemorySegment memorySegment1 = lua_h.lua_namecallatom(this.L, memorySegment);
            return memorySegment1.equals(MemorySegment.NULL)
                    ? -1
                    : memorySegment.get(ValueLayout.JAVA_SHORT, 0L);
        }
    }

    @Override
    public LuaString nameCallAtom() {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment memorySegment = arena.allocate(ValueLayout.JAVA_SHORT);
            MemorySegment memorySegment1 = lua_h.lua_namecallatom(this.L, memorySegment);
            if (memorySegment1.equals(MemorySegment.NULL)) {
                throw new IllegalStateException(
                        "namecallatom may only be called within a __namecall metamethod");
            }

            short s = memorySegment.get(ValueLayout.JAVA_SHORT, 0L);
            return s >= 0
                    ? new LuaString.Atom(s)
                    : new LuaString.Str(memorySegment1.getString(0L, StandardCharsets.UTF_8));
        }
    }

    @Override
    public long toLightUserData(int i) {
        return lua_h.lua_tolightuserdata(this.L, i).address();
    }

    @Override
    public long toLightUserDataTagged(int i, int j) {
        return lua_h.lua_tolightuserdatatagged(this.L, i, j).address();
    }

    @Override
    public int lightUserDataTag(int i) {
        return lua_h.lua_lightuserdatatag(this.L, i);
    }

    @Nullable
    @Override
    public Object toUserData(int i) {
        return this.type(i) != LuaType.USERDATA
                ? null
                : GlobalRef.get(lua_h.lua_touserdata(this.L, i).get(ValueLayout.JAVA_LONG, 0L));
    }

    @Nullable
    @Override
    public Object toUserDataTagged(int i, int j) {
        MemorySegment memorySegment = lua_h.lua_touserdatatagged(this.L, i, j);
        return memorySegment.equals(MemorySegment.NULL)
                ? null
                : GlobalRef.get(memorySegment.get(ValueLayout.JAVA_LONG, 0L));
    }

    @Override
    public int userDataTag(int i) {
        int j = lua_h.lua_userdatatag(this.L, i);
        return j == USERDATA_TAG_LIMIT ? 0 : j;
    }

    @Nullable
    @Override
    public LuaState toThread(int i) {
        MemorySegment memorySegment = lua_h.lua_tothread(this.L, i);
        return memorySegment.equals(MemorySegment.NULL) ? null : new LuaStateImpl(memorySegment);
    }

    @Nullable
    @Override
    public ByteBuffer toBuffer(int i) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment memorySegment = arena.allocate(ValueLayout.JAVA_LONG);
            MemorySegment memorySegment1 = lua_h.lua_tobuffer(this.L, i, memorySegment);
            if (memorySegment1.equals(MemorySegment.NULL)) {
                return null;
            }

            MemorySegment memorySegment2 =
                    memorySegment1.asSlice(0L, memorySegment.get(ValueLayout.JAVA_LONG, 0L));
            return memorySegment2.asByteBuffer().order(ByteOrder.LITTLE_ENDIAN);
        }
    }

    @Override
    public void pushNil() {
        lua_h.lua_pushnil(this.L);
    }

    @Override
    public void pushBoolean(boolean bl) {
        lua_h.lua_pushboolean(this.L, bl ? 1 : 0);
    }

    @Override
    public void pushNumber(double d) {
        lua_h.lua_pushnumber(this.L, d);
    }

    @Override
    public void pushInteger(int i) {
        lua_h.lua_pushinteger(this.L, i);
    }

    @Override
    public void pushInteger64(long l) {
        lua_h.lua_pushinteger64(this.L, l);
    }

    @Override
    public void pushUnsigned(long l) {
        lua_h.lua_pushunsigned(this.L, (int) l);
    }

    @Override
    public void pushVector(float f, float g, float h) {
        lua_h.lua_pushvector(this.L, f, g, h);
    }

    @Override
    public void pushVector(float[] f) {
        if (f.length != 3) {
            throw new LuaError("vector must have 3 components");
        }

        lua_h.lua_pushvector(this.L, f[0], f[1], f[2]);
    }

    @Override
    public void pushString(String string) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment memorySegment = arena.allocateFrom(string);
            luaujava_h.luaW_pushlstring(this.L, memorySegment, memorySegment.byteSize() - 1L);
            this.propagateException();
        }
    }

    @Override
    public void pushLightUserData(long l) {
        lua_h.lua_pushlightuserdatatagged(this.L, MemorySegment.ofAddress(l), 0);
    }

    @Override
    public void pushLightUserDataTagged(long l, int i) {
        if (i >= 0 && i <= LIGHT_USERDATA_TAG_LIMIT) {
            lua_h.lua_pushlightuserdatatagged(this.L, MemorySegment.ofAddress(l), i);
        } else {
            throw new LuaError(
                    "light userdata tag must be between 0 and " + LIGHT_USERDATA_TAG_LIMIT);
        }
    }

    @Override
    public void newUserData(Object object) {
        MemorySegment memorySegment =
                luaujava_h.luaW_newuserdatadtor(
                        this.L, ValueLayout.JAVA_LONG.byteSize(), UNTAGGED_UDATA_DTOR);
        this.propagateException();
        memorySegment.set(ValueLayout.JAVA_LONG, 0L, GlobalRef.newref(object));
    }

    @Override
    public void newUserDataTagged(Object object, int i) {
        MemorySegment memorySegment =
                luaujava_h.luaW_newuserdatatagged(this.L, ValueLayout.JAVA_LONG.byteSize(), i);
        this.propagateException();
        memorySegment.set(ValueLayout.JAVA_LONG, 0L, GlobalRef.newref(object));
    }

    @Override
    public void newUserDataTaggedWithMetatable(Object object, int i) {
        MemorySegment memorySegment =
                luaujava_h.luaW_newuserdatataggedwithmetatable(
                        this.L, ValueLayout.JAVA_LONG.byteSize(), i);
        this.propagateException();
        memorySegment.set(ValueLayout.JAVA_LONG, 0L, GlobalRef.newref(object));
    }

    @Override
    public boolean pushThread(LuaState luaState) {
        MemorySegment memorySegment = ((LuaStateImpl) luaState).L;
        boolean bl = lua_h.lua_pushthread(memorySegment) != 0;
        if (!memorySegment.equals(this.L)) {
            luaujava_h.lua_xmove(memorySegment, this.L, 1);
        }

        return bl;
    }

    @Override
    public ByteBuffer newBuffer(long l) {
        MemorySegment memorySegment = luaujava_h.luaW_newbuffer(this.L, l);
        this.propagateException();
        return memorySegment.reinterpret(l).asByteBuffer().order(ByteOrder.LITTLE_ENDIAN);
    }

    @Override
    public void pushFunction(LuaFunc luaFunc) {
        switch (luaFunc) {
            case LuaFuncImpl luaFuncImpl:
                MemorySegment memorySegment4;
                MemorySegment memorySegment5;
                MemorySegment memorySegment6;
                LuaFuncImpl luaFuncImpl1 = luaFuncImpl;

                try {
                    memorySegment4 = luaFuncImpl1.funcRef();
                } catch (Throwable throwable3) {
                    throw new MatchException(throwable3.toString(), throwable3);
                }

                MemorySegment memorySegment3 = memorySegment4;
                MemorySegment memorySegment = memorySegment3;
                luaFuncImpl1 = luaFuncImpl;

                try {
                    memorySegment5 = luaFuncImpl1.contRef();
                } catch (Throwable throwable2) {
                    throw new MatchException(throwable2.toString(), throwable2);
                }

                memorySegment3 = memorySegment5;
                MemorySegment memorySegment1 = memorySegment3;
                luaFuncImpl1 = luaFuncImpl;

                try {
                    memorySegment6 = luaFuncImpl1.debugNameRef();
                } catch (Throwable throwable1) {
                    throw new MatchException(throwable1.toString(), throwable1);
                }

                memorySegment3 = memorySegment6;
                MemorySegment memorySegment2 = memorySegment3;
                luaFuncImpl1 = luaFuncImpl;

                try {
                    luaFuncImpl1.closeableArena();
                } catch (Throwable throwable) {
                    throw new MatchException(throwable.toString(), throwable);
                }

                luaujava_h.luaW_pushcclosurek(
                        this.L, memorySegment, memorySegment2, 0, memorySegment1);
                return;
            default:
                throw new MatchException(null, null);
        }
    }

    @Override
    public LuaType getTable(int i) {
        int j = luaujava_h.luaW_gettable(this.L, i);
        this.propagateException();
        return LuaType.byId(j);
    }

    @Override
    public LuaType getField(int i, String string) {
        try (Arena arena = Arena.ofConfined()) {
            int j = luaujava_h.luaW_getfield(this.L, i, arena.allocateFrom(string));
            this.propagateException();
            return LuaType.byId(j);
        }
    }

    @Override
    public LuaType rawGetField(int i, String string) {
        try (Arena arena = Arena.ofConfined()) {
            int j = lua_h.lua_rawgetfield(this.L, i, arena.allocateFrom(string));
            return LuaType.byId(j);
        }
    }

    @Override
    public LuaType rawGet(int i) {
        int j = lua_h.lua_rawget(this.L, i);
        return LuaType.byId(j);
    }

    @Override
    public LuaType rawGetI(int i, int j) {
        int k = lua_h.lua_rawgeti(this.L, i, j);
        return LuaType.byId(k);
    }

    @Override
    public LuaType rawGetP(int i, long l, int j) {
        return LuaType.byId(lua_h.lua_rawgetptagged(this.L, i, MemorySegment.ofAddress(l), j));
    }

    @Override
    public void createTable(int i, int j) {
        luaujava_h.luaW_createtable(this.L, i, j);
        this.propagateException();
    }

    @Override
    public void newTable() {
        this.createTable(0, 0);
    }

    @Override
    public void setReadOnly(int i, boolean bl) {
        lua_h.lua_setreadonly(this.L, i, bl ? 1 : 0);
    }

    @Override
    public boolean getReadOnly(int i) {
        return lua_h.lua_getreadonly(this.L, i) != 0;
    }

    @Override
    public void setTable(int i) {
        luaujava_h.luaW_settable(this.L, i);
        this.propagateException();
    }

    @Override
    public void setField(int i, String string) {
        try (Arena arena = Arena.ofConfined()) {
            luaujava_h.luaW_setfield(this.L, i, arena.allocateFrom(string));
            this.propagateException();
        }
    }

    @Override
    public void rawSetField(int i, String string) {
        try (Arena arena = Arena.ofConfined()) {
            luaujava_h.luaW_rawsetfield(this.L, i, arena.allocateFrom(string));
            this.propagateException();
        }
    }

    @Override
    public void rawSet(int i) {
        luaujava_h.luaW_rawset(this.L, i);
        this.propagateException();
    }

    @Override
    public void rawSetI(int i, int j) {
        luaujava_h.luaW_rawseti(this.L, i, j);
        this.propagateException();
    }

    @Override
    public void rawSetP(int i, long l, int j) {
        luaujava_h.luaW_rawsetptagged(this.L, i, MemorySegment.ofAddress(l), j);
        this.propagateException();
    }

    @Override
    public boolean getMetaTable(int i) {
        return lua_h.lua_getmetatable(this.L, i) != 0;
    }

    @Override
    public void setMetaTable(int i) {
        luaujava_h.luaW_setmetatable(this.L, i);
        this.propagateException();
    }

    @Override
    public void load(String string, byte[] b) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment memorySegment = arena.allocateFrom(string);
            MemorySegment memorySegment1 = arena.allocateFrom(ValueLayout.JAVA_BYTE, b);
            LuaStatus luaStatus =
                    LuaStatus.byId(
                            lua_h.luau_load(this.L, memorySegment, memorySegment1, b.length, 0));
            if (luaStatus != LuaStatus.OK) {
                String string1 = this.toString(-1);
                throw new LuaError(luaStatus, string1);
            }
        }
    }

    @Override
    public void call(int i, int j) {
        luaujava_h.luaW_pushcclosurek(
                this.L, PCALL_ERRFUNC_REF, MemorySegment.NULL, 0, MemorySegment.NULL);
        lua_h.lua_insert(this.L, -(i + 2));
        int k = lua_h.lua_absindex(this.L, -(i + 2));
        LuaStatus luaStatus = LuaStatus.byId(lua_h.lua_pcall(this.L, i, j, -(i + 2)));
        lua_h.lua_remove(this.L, k);
        if (luaStatus != LuaStatus.OK) {
            this.propagateExceptionInner(luaStatus);
        }
    }

    @Override
    public int yield(int i) {
        int j = luaujava_h.luaW_yield(this.L, i);
        this.propagateException();
        return j;
    }

    @Override
    public LuaStatus resume(@Nullable LuaState luaState, int i) {
        MemorySegment memorySegment =
                luaState != null ? ((LuaStateImpl) luaState).L : MemorySegment.NULL;
        LuaStatus luaStatus = LuaStatus.byId(lua_h.lua_resume(this.L, memorySegment, i));
        if (luaStatus != LuaStatus.OK && luaStatus != LuaStatus.YIELD) {
            this.propagateExceptionInner(luaStatus);
        }

        return luaStatus;
    }

    @Override
    public LuaStatus status() {
        return LuaStatus.byId(lua_h.lua_status(this.L));
    }

    @Override
    public boolean isYieldable() {
        return lua_h.lua_isyieldable(this.L) != 0;
    }

    @Override
    public LuaCoStatus costatus(LuaState luaState) {
        return LuaCoStatus.byId(lua_h.lua_costatus(this.L, ((LuaStateImpl) luaState).L));
    }

    @Nullable
    @Override
    public Object getThreadData() {
        MemorySegment memorySegment = lua_h.lua_getthreaddata(this.L);
        return memorySegment.equals(MemorySegment.NULL)
                ? null
                : GlobalRef.get(memorySegment.address());
    }

    @Override
    public void setThreadData(@Nullable Object object) {
        MemorySegment memorySegment = lua_h.lua_getthreaddata(this.L);
        if (!memorySegment.equals(MemorySegment.NULL)) {
            GlobalRef.unref(memorySegment.address());
        }

        lua_h.lua_setthreaddata(
                this.L,
                object != null
                        ? MemorySegment.ofAddress(GlobalRef.newref(object))
                        : MemorySegment.NULL);
    }

    @Override
    public int gc(LuaGcOp luaGcOp, int i) {
        return lua_h.lua_gc(this.L, luaGcOp.ordinal(), i);
    }

    @Override
    public void setMemCat(int i) {
        lua_h.lua_setmemcat(this.L, i);
    }

    @Override
    public long totalBytes(int i) {
        return lua_h.lua_totalbytes(this.L, i);
    }

    @Override
    public LuaError error() {
        throw new LuaError(null);
    }

    @Override
    public LuaError error(String string) {
        return new LuaError(string);
    }

    @Override
    public LuaError error(@PrintFormat String string, @Nullable Object... objects) {
        return new LuaError(string.formatted(objects));
    }

    @Override
    public void typeError(int i, String string) {
        try (Arena arena = Arena.ofConfined()) {
            luaujava_h.luaLW_typeerror(this.L, i, arena.allocateFrom(string));
            this.propagateException();
        }
    }

    @Override
    public void argError(int i, String string) {
        try (Arena arena = Arena.ofConfined()) {
            luaujava_h.luaLW_argerror(this.L, i, arena.allocateFrom(string));
            this.propagateException();
        }
    }

    @Override
    public boolean checkStack(int i) {
        return lua_h.lua_checkstack(this.L, i) != 0;
    }

    @Override
    public void checkStack(int i, @Nullable String string) {
        if (!this.checkStack(i)) {
            String string1 =
                    string != null ? "stack overflow (%s)".formatted(string) : "stack overflow";
            throw new LuaError(string1);
        }
    }

    @Override
    public boolean next(int i) {
        int j = luaujava_h.luaW_next(this.L, i);
        this.propagateException();
        return j != 0;
    }

    @Override
    public int rawIter(int i, int j) {
        return lua_h.lua_rawiter(this.L, i, j);
    }

    @Override
    public void setUserDataTag(int i, int j) {
        lua_h.lua_setuserdatatag(this.L, i, j);
    }

    @Override
    public void setUserDataMetaTable(int i) {
        lua_h.lua_setuserdatametatable(this.L, i);
    }

    @Override
    public void getUserDataMetaTable(int i) {
        lua_h.lua_getuserdatametatable(this.L, i);
    }

    @Override
    public String getUserDataName(int i) {
        return lua_h.lua_getuserdataname(this.L, i).getString(0L, StandardCharsets.UTF_8);
    }

    @Override
    public void setLightUserDataName(int i, String string) {
        try (Arena arena = Arena.ofConfined()) {
            luaujava_h.luaW_setlightuserdataname(this.L, i, arena.allocateFrom(string));
            this.propagateException();
        }
    }

    @Nullable
    @Override
    public String getLightUserDataName(int i) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment memorySegment = lua_h.lua_getlightuserdataname(this.L, i);
            return memorySegment.equals(MemorySegment.NULL)
                    ? null
                    : memorySegment.getString(0L, StandardCharsets.UTF_8);
        }
    }

    @Override
    public void cloneFunction(int i) {
        luaujava_h.luaW_clonefunction(this.L, i);
        this.propagateException();
    }

    @Override
    public boolean usesExport(int i) {
        return lua_h.lua_usesexport(this.L, i) != 0;
    }

    @Override
    public void clearTable(int i) {
        luaujava_h.luaW_cleartable(this.L, i);
        this.propagateException();
    }

    @Override
    public void cloneTable(int i) {
        luaujava_h.luaW_clonetable(this.L, i);
        this.propagateException();
    }

    @CheckReturnValue
    @Override
    public int ref(int i) {
        return lua_h.lua_ref(this.L, i);
    }

    @Override
    public void unref(int i) {
        lua_h.lua_unref(this.L, i);
    }

    @Override
    public LuaType getRef(int i) {
        return this.rawGetI(lua_h.LUA_REGISTRYINDEX(), i);
    }

    @CheckReturnValue
    @Override
    public int weakRef(int i) {
        return lua_h.lua_weakref(this.L, i);
    }

    @Override
    public void weakUnref(int i) {
        lua_h.lua_weakunref(this.L, i);
    }

    @Override
    public LuaType getWeakRef(int i) {
        return LuaType.byId(lua_h.lua_getweakref(this.L, i));
    }

    @Override
    public void setGlobal(String string) {
        this.setField(lua_h.LUA_GLOBALSINDEX(), string);
    }

    @Override
    public void getGlobal(String string) {
        this.getField(lua_h.LUA_GLOBALSINDEX(), string);
    }

    @Override
    public LuaCallbacks callbacks() {
        return new LuaCallbacksImpl(lua_h.lua_callbacks(this.L));
    }

    @Override
    public void checkAny(int i) {
        if (lua_h.lua_type(this.L, i) == LuaType.NONE.id()) {
            throw this.error("missing argument #%d", i);
        }
    }

    @Override
    public void checkType(int i, LuaType luaType) {
        if (lua_h.lua_type(this.L, i) != luaType.id()) {
            this.typeError(i, luaType.typeName());
        }
    }

    @Override
    public boolean checkBoolean(int i) {
        boolean bl = luaujava_h.luaLW_checkboolean(this.L, i) != 0;
        this.propagateException();
        return bl;
    }

    @Override
    public boolean optBoolean(int i, boolean bl) {
        return this.isNoneOrNil(i) ? bl : this.checkBoolean(i);
    }

    @Override
    public double checkNumber(int i) {
        Double double_ = this.toNumberOrNull(i);
        if (double_ != null) {
            return double_;
        }

        this.typeError(i, LuaType.NUMBER.typeName());
        return 0.0;
    }

    @Override
    public double optNumber(int i, double d) {
        Double double1 = this.toNumberOrNull(i);
        return double1 != null ? double1 : d;
    }

    @Override
    public int checkInteger(int i) {
        Integer integer = this.toIntegerOrNull(i);
        if (integer != null) {
            return integer;
        }

        this.typeError(i, LuaType.NUMBER.typeName());
        return 0;
    }

    @Override
    public int optInteger(int i, int j) {
        Integer integer = this.toIntegerOrNull(i);
        return integer != null ? integer : j;
    }

    @Override
    public long checkInteger64(int i) {
        Long long_ = this.toInteger64OrNull(i);
        if (long_ != null) {
            return long_;
        }

        this.typeError(i, LuaType.INTEGER.typeName());
        return 0L;
    }

    @Override
    public long optInteger64(int i, long l) {
        Long long1 = this.toInteger64OrNull(i);
        return long1 != null ? long1 : l;
    }

    @Override
    public long checkUnsigned(int i) {
        Long long_ = this.toUnsignedOrNull(i);
        if (long_ != null) {
            return long_;
        }

        this.typeError(i, LuaType.NUMBER.typeName());
        return 0L;
    }

    @Override
    public long optUnsigned(int i, long l) {
        Long long1 = this.toUnsignedOrNull(i);
        return long1 != null ? long1 : l;
    }

    @Override
    public float[] checkVector(int i) {
        float[] f = this.toVector(i);
        if (f != null) {
            return f;
        }

        this.typeError(i, LuaType.VECTOR.typeName());
        return null;
    }

    @Override
    public float[] optVector(int i, float[] f) {
        float[] g = this.toVector(i);
        return g != null ? g : f;
    }

    @Override
    public String checkString(int i) {
        String string = this.toString(i);
        if (string != null) {
            return string;
        }

        this.typeError(i, LuaType.STRING.typeName());
        return null;
    }

    @Override
    public String optString(int i, String string) {
        String string1 = this.toString(i);
        return string1 != null ? string1 : string;
    }

    @Override
    public int checkOption(int i, @Nullable String string, List<String> list) {
        String string1 = string != null ? this.optString(i, string) : this.checkString(i);

        for (int j = 0; j < list.size(); j++) {
            if (((String) list.get(j)).equals(string1)) {
                return j;
            }
        }

        this.argError(i, "invalid option '%s'".formatted(string1));
        return 0;
    }

    @Override
    public Object checkUserData(int i, String string) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment memorySegment =
                    luaujava_h.luaLW_checkudata(this.L, i, arena.allocateFrom(string));
            this.propagateException();
            return GlobalRef.get(memorySegment.get(ValueLayout.JAVA_LONG, 0L));
        }
    }

    @Override
    public Object checkUserDataTagged(int i, int j) {
        MemorySegment memorySegment = luaujava_h.luaLW_checkudatatagged(this.L, i, j);
        this.propagateException();
        return GlobalRef.get(memorySegment.get(ValueLayout.JAVA_LONG, 0L));
    }

    @Override
    public ByteBuffer checkBuffer(int i) {
        ByteBuffer byteBuffer = this.toBuffer(i);
        if (byteBuffer != null) {
            return byteBuffer;
        }

        this.typeError(i, LuaType.BUFFER.typeName());
        return null;
    }

    @Override
    public boolean newMetaTable(String string) {
        try (Arena arena = Arena.ofConfined()) {
            int i = luaujava_h.luaLW_newmetatable(this.L, arena.allocateFrom(string));
            this.propagateException();
            return i != 0;
        }
    }

    @Override
    public LuaType getMetaTable(String string) {
        return this.getField(REGISTRY_INDEX, string);
    }

    @Nullable
    @Override
    public String findTable(int i, String string, int j) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment memorySegment = arena.allocateFrom(string);
            MemorySegment memorySegment1 = luaujava_h.luaLW_findtable(this.L, i, memorySegment, j);
            this.propagateException();
            return memorySegment1.equals(MemorySegment.NULL)
                    ? null
                    : memorySegment1.getString(0L, StandardCharsets.UTF_8);
        }
    }

    @Override
    public void sandbox() {
        lualib_h.luaL_sandbox(this.L);
    }

    @Override
    public void sandboxThread() {
        lualib_h.luaL_sandboxthread(this.L);
    }

    @Override
    public void setPointerEncodeKey(long l, long m, long n, long o) {
        lua_h.lua_setpointerencodekey(this.L, l, m, n, o);
    }

    @Override
    public int pcallYieldable(int i, int j) {
        int k = luaujava_h.luaW_pcallyieldable(this.L, i, j, 0);
        if (k == -2) {
            throw new IllegalStateException(
                    "pcallYieldable is only valid inside a LuaFunc.yieldable function");
        }

        this.propagateException();
        return k;
    }

    @Override
    public int stackDepth() {
        return lua_h.lua_stackdepth(this.L);
    }

    @Nullable
    @Override
    public String getLocal(int i, int j) {
        return readName(lua_h.lua_getlocal(this.L, i, j));
    }

    @Nullable
    @Override
    public String setLocal(int i, int j) {
        return readName(lua_h.lua_setlocal(this.L, i, j));
    }

    @Override
    public boolean getArgument(int i, int j) {
        return lua_h.lua_getargument(this.L, i, j) != 0;
    }

    @Nullable
    @Override
    public String getUpvalue(int i, int j) {
        return readName(lua_h.lua_getupvalue(this.L, i, j));
    }

    @Nullable
    @Override
    public String setUpvalue(int i, int j) {
        return readName(lua_h.lua_setupvalue(this.L, i, j));
    }

    @Nullable
    private static String readName(MemorySegment memorySegment) {
        return memorySegment.equals(MemorySegment.NULL)
                ? null
                : memorySegment.getString(0L, StandardCharsets.UTF_8);
    }

    @Override
    public List<LuaCoverage> getCoverage(int i) {
        if (!this.isLuaFunction(i)) {
            throw new IllegalArgumentException(
                    "value at index " + i + " is not a Lua function: " + this.typeName(i));
        }

        ArrayList<LuaCoverage> arrayList = new ArrayList<>();

        try (Arena arena = Arena.ofConfined()) {
            MemorySegment memorySegment =
                    lua_Coverage.allocate(
                            (memorySegment3, memorySegment1, j, k, memorySegment2, l) ->
                                    arrayList.add(
                                            new LuaCoverage(
                                                    memorySegment1.equals(MemorySegment.NULL)
                                                            ? null
                                                            : memorySegment1.getString(
                                                                    0L, StandardCharsets.UTF_8),
                                                    j,
                                                    k,
                                                    memorySegment2
                                                            .reinterpret(
                                                                    l
                                                                            * ValueLayout.JAVA_INT
                                                                                    .byteSize())
                                                            .toArray(ValueLayout.JAVA_INT))),
                            arena);
            lua_h.lua_getcoverage(this.L, i, MemorySegment.NULL, memorySegment);
        }

        return arrayList;
    }

    static boolean codegenSupported() {
        return luacodegen_h.luau_codegen_supported() != 0;
    }

    @Override
    public void codegenCreate() {
        luacodegen_h.luau_codegen_create(this.L);
    }

    @Override
    public LuaCodegenResult codegenCompile(int i) {
        if (!this.isLuaFunction(i)) {
            throw new IllegalArgumentException(
                    "value at index " + i + " is not a Lua function: " + this.typeName(i));
        } else {
            return LuaCodegenResult.byId(luaujava_h.luaW_codegen_compile(this.L, i));
        }
    }

    @Override
    public void jitInlinerCreate() {
        luajitinliner_h.luau_enable_jit_inliner(this.L);
    }

    @Override
    public void jitInlinerDisable() {
        luajitinliner_h.luau_disable_jit_inliner(this.L);
    }

    @Override
    public void openLibs(BuilinLibrary... builinLibrarys) {
        if (builinLibrarys.length == 0) {
            lualib_h.luaL_openlibs(this.L);
        } else {
            for (BuilinLibrary builinLibrary : builinLibrarys) {
                switch (builinLibrary) {
                    case BASE:
                        lualib_h.luaopen_base(this.L);
                        break;
                    case COROUTINE:
                        lualib_h.luaopen_coroutine(this.L);
                        break;
                    case TABLE:
                        lualib_h.luaopen_table(this.L);
                        break;
                    case OS:
                        lualib_h.luaopen_os(this.L);
                        break;
                    case STRING:
                        lualib_h.luaopen_string(this.L);
                        break;
                    case BIT32:
                        lualib_h.luaopen_bit32(this.L);
                        break;
                    case BUFFER:
                        lualib_h.luaopen_buffer(this.L);
                        break;
                    case UTF8:
                        lualib_h.luaopen_utf8(this.L);
                        break;
                    case CLASS:
                        lualib_h.luaopen_class(this.L);
                        break;
                    case MATH:
                        lualib_h.luaopen_math(this.L);
                        break;
                    case DEBUG:
                        lualib_h.luaopen_debug(this.L);
                        break;
                    case VECTOR:
                        lualib_h.luaopen_vector(this.L);
                        break;
                    case INTEGER:
                        lualib_h.luaopen_integer(this.L);
                }
            }
        }
    }

    @Override
    public void register(Map map) {
        for (Map.Entry<String, LuaFunc> entry : (Set<Map.Entry>) map.entrySet()) {
            this.pushFunction((LuaFunc) entry.getValue());
            this.setField(-2, (String) entry.getKey());
        }
    }

    @Override
    public void register(String string, Map map) {}

    @Override
    public void pushRequire(RequireResolver requireResolver) {
        RequireImpl.pushRequireClosure(this, requireResolver);
    }

    @Override
    public void openRequire(RequireResolver requireResolver) {
        RequireImpl.pushRequireClosure(this, requireResolver);
        this.setGlobal("require");
    }

    @Override
    public void requireRegisterModule(String string) {
        RequireImpl.registerModule(this, string);
    }

    @Override
    public void requireRegisterModule() {
        String string = this.checkString(-1);
        this.remove(-1);
        this.requireRegisterModule(string);
    }

    @Override
    public void requireClearCacheEntry(String string) {
        RequireImpl.clearCacheEntry(this, string);
    }

    @Override
    public void requireClearCacheEntry() {
        this.requireClearCacheEntry(this.checkString(1));
    }

    @Override
    public void requireClearCache() {
        RequireImpl.clearCache(this);
    }

    private static void userThreadCallback(@Nullable LuaStateImpl luaStateImpl, LuaState luaState) {
        boolean bl = luaStateImpl == null;
        if (bl) {
            luaState.setThreadData(null);
        }

        MemorySegment memorySegment = ((LuaStateImpl) luaState).L;
        LuaCallbacks.UserThread userThread =
                LuaCallbacksImpl.JavaCallbacks.fromCallbacks(lua_h.lua_callbacks(memorySegment))
                        .userThread;
        if (userThread != null) {
            userThread.userThread(luaStateImpl, luaState);
        }
    }

    private void propagateException() {
        LuaStatus luaStatus = LuaStatus.byId(luaujava_h.luaW_getstatus(this.L));
        if (luaStatus != LuaStatus.OK) {
            this.propagateExceptionInner(luaStatus);
        }
    }

    private void propagateExceptionInner(LuaStatus luaStatus) {
        if (this.toUserData(-1) instanceof LuaError luaError) {
            throw luaError;
        } else {
            String string = this.toString(-1);
            this.pop(1);
            LuaError luaError1 = new LuaError(luaStatus, stripDefaultErrorPrefix(string));
            luaError1.setStackTrace(mergeBacktrace(this, luaError1.getStackTrace(), false));
            throw luaError1;
        }
    }

    private static int pcallErrFunc(LuaState luaState) {
        try {
            return pcallErr(luaState);
        } catch (Throwable throwable) {
            return 1;
        }
    }

    private static int pcallErr(LuaState luaState) {
        if (luaState.toUserData(-1) instanceof LuaError) {
            return 1;
        }

        String string = luaState.toString(-1);
        LuaError luaError = new LuaError(stripDefaultErrorPrefix(string));
        luaError.setStackTrace(mergeBacktrace(luaState, luaError.getStackTrace(), true));
        luaState.newUserData(luaError);
        luaState.remove(-2);
        return 1;
    }

    static String where(LuaState luaState) {
        MemorySegment memorySegment = ((LuaStateImpl) luaState).L;

        try (Arena arena = Arena.ofConfined()) {
            MemorySegment memorySegment1 = lua_Debug.allocate(arena);
            if (lua_h.lua_getinfo(memorySegment, 1, LUA_DEBUG_WHAT, memorySegment1) == 0) {
                return "";
            }

            int i = lua_Debug.currentline(memorySegment1);
            MemorySegment memorySegment2 = lua_Debug.short_src(memorySegment1);
            return i > 0 && !memorySegment2.equals(MemorySegment.NULL)
                    ? memorySegment2.reinterpret(256L).getString(0L) + ":" + i + ": "
                    : "";
        }
    }

    static StackTraceElement[] mergeBacktrace(
            LuaState luaState, StackTraceElement[] stackTraceElements, boolean bl) {
        if (NO_BACKTRACE_MERGE) {
            return stackTraceElements;
        }

        MemorySegment memorySegment = ((LuaStateImpl) luaState).L;
        ArrayList<StackTraceElement> arrayList = new ArrayList<>(stackTraceElements.length);

        try (Arena arena = Arena.ofConfined()) {
            MemorySegment memorySegment1 = lua_Debug.allocate(arena);
            int i = 1;
            if (bl) {
                i = readLuaTracePart(memorySegment, memorySegment1, arrayList, i) - 1;
            }

            for (StackTraceElement stackTraceElement : stackTraceElements) {
                if (isDowncall(stackTraceElement)) {
                    i = readLuaTracePart(memorySegment, memorySegment1, arrayList, i);
                }

                if (!shouldExcludeElement(stackTraceElement)) {
                    arrayList.add(stackTraceElement);
                }
            }
        }

        return arrayList.toArray(new StackTraceElement[0]);
    }

    private static boolean isDowncall(StackTraceElement stackTraceElement) {
        return lua_h.class.getName().equals(stackTraceElement.getClassName())
                        && "lua_pcall".equals(stackTraceElement.getMethodName())
                ? true
                : LuaStateImpl.class.getName().equals(stackTraceElement.getClassName())
                        && "resume".equals(stackTraceElement.getMethodName());
    }

    private static int readLuaTracePart(
            MemorySegment memorySegment, MemorySegment memorySegment1, List<StackTraceElement> list, int i) {
        while (lua_h.lua_getinfo(memorySegment, i++, LUA_DEBUG_WHAT, memorySegment1) != 0) {
            char c = (char) lua_Debug.what(memorySegment1).get(ValueLayout.JAVA_BYTE, 0L);
            if (c == 'C' && luaujava_h.luaW_isjavaframe(memorySegment, i - 1) != 0) {
                return i;
            }

            boolean bl = c == 'L';
            String string = null;
            String string1 = "<anonymous>";
            if (bl) {
                MemorySegment memorySegment2 = lua_Debug.source(memorySegment1);
                if (!memorySegment2.equals(MemorySegment.NULL)) {
                    string = memorySegment2.getString(0L);
                }
            }

            MemorySegment memorySegment3 = lua_Debug.name(memorySegment1);
            if (!memorySegment3.equals(MemorySegment.NULL)) {
                string1 = memorySegment3.getString(0L);
            }

            int j = !bl ? -1 : lua_Debug.currentline(memorySegment1);
            list.add(
                    new StackTraceElement(
                            "lua", string1, Objects.requireNonNullElse(string, "<native>"), j));
        }

        return i;
    }

    private static boolean shouldExcludeElement(StackTraceElement stackTraceElement) {
        class Exclusions {
            static final Set<String> SET =
                    Set.of(
                            lua_h.class.getName() + "-lua_pcall",
                            LuaFuncImpl.CFunctionWrapper.class.getName() + "-apply",
                            LuaStateImpl.class.getName() + "-propagateException",
                            LuaStateImpl.class.getName() + "-propagateExceptionInner",
                            LuaStateImpl.class.getName() + "-pcallErrFunc",
                            LuaStateImpl.class.getName() + "-lambda$static$2");
        }

        return SHOW_COMPLETE_BACKTRACE
                ? false
                : Exclusions.SET.contains(
                        "%s-%s"
                                .formatted(
                                        stackTraceElement.getClassName(),
                                        stackTraceElement.getMethodName()));
    }

    @Nullable
    static String stripDefaultErrorPrefix(@Nullable String string) {
        if (string == null) {
            return "error";
        } else {
            return string == null
                    ? null
                    : DEFAULT_ERROR_TRACE_REGEX.matcher(string).replaceFirst("");
        }
    }

    static {
        NativeLibraryLoader.loadLibrary("luaujava");
        luaujava_h.luaW_setflagsdefault();
        if ("dump".equals(ASSERT_HANDLER)) {
            luaujava_h.luaW_assertconf_dump();
        } else if ("log".equals(ASSERT_HANDLER)) {
            luaujava_h.luaW_assertconf_log();
        }

        LIGHT_USERDATA_TAG_LIMIT = lua_h.LUA_LUTAG_LIMIT();
        USERDATA_TAG_LIMIT = lua_h.LUA_UTAG_LIMIT();
        MEMORY_CATEGORIES = lua_h.LUA_MEMORY_CATEGORIES();
        REGISTRY_INDEX = lua_h.LUA_REGISTRYINDEX();
        GLOBALS_INDEX = lua_h.LUA_GLOBALSINDEX();
        DEFAULT_ERROR_TRACE_REGEX = Pattern.compile("^\\[string \".*?\"]:\\d+:\\s");
        UNTAGGED_UDATA_DTOR =
                luaW_newuserdatadtor$dtor.allocate(
                        memorySegment ->
                                GlobalRef.unref(memorySegment.get(ValueLayout.JAVA_LONG, 0L)),
                        Arena.global());
        TAGGED_UDATA_DTOR =
                lua_Destructor.allocate(
                        (memorySegment1, memorySegment) ->
                                GlobalRef.unref(memorySegment.get(ValueLayout.JAVA_LONG, 0L)),
                        Arena.global());
        PCALL_ERRFUNC_REF =
                lua_CFunction.allocate(
                        memorySegment -> pcallErrFunc(new LuaStateImpl(memorySegment)),
                        Arena.global());
        USERTHREAD_CALLBACK =
                lua_Callbacks.userthread.allocate(
                        (memorySegment, memorySegment1) ->
                                userThreadCallback(
                                        memorySegment.equals(MemorySegment.NULL)
                                                ? null
                                                : new LuaStateImpl(memorySegment),
                                        new LuaStateImpl(memorySegment1)),
                        Arena.global());
        LUA_DEBUG_WHAT = Arena.global().allocateFrom("sln");
    }

    record AllocImpl(MemorySegment handle) implements LuaAlloc {
        public AllocImpl(LuaAlloc.Function function, Arena arena) {
            this(lua_Alloc.allocate(function, arena));
        }
    }
}
