package need.clarity.lib.luau;

import java.lang.foreign.MemorySegment;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.Map;
import need.clarity.lib.luau.require.RequireResolver;
import org.intellij.lang.annotations.PrintFormat;
import org.jetbrains.annotations.CheckReturnValue;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.Nullable;
import org.jetbrains.annotations.ApiStatus.Experimental;
import org.jetbrains.annotations.ApiStatus.Internal;

public sealed interface LuaState extends AutoCloseable permits LuaStateImpl {
    int LIGHT_USERDATA_TAG_LIMIT = LuaStateImpl.LIGHT_USERDATA_TAG_LIMIT;
    int USERDATA_TAG_LIMIT = LuaStateImpl.USERDATA_TAG_LIMIT;
    int MEMORY_CATEGORIES = LuaStateImpl.MEMORY_CATEGORIES;
    short NO_ATOM = -1;
    int REGISTRY_INDEX = LuaStateImpl.REGISTRY_INDEX;

    static int upvalueIndex(int i) {
        return LuaStateImpl.GLOBALS_INDEX - (i + 2);
    }

    static LuaState newState() {
        return LuaStateImpl.newState(null);
    }

    static LuaState newState(LuaAlloc luaAlloc) {
        return LuaStateImpl.newState(((LuaStateImpl.AllocImpl) luaAlloc).handle());
    }

    static LuaState newState(MemorySegment memorySegment) {
        return LuaStateImpl.newState(memorySegment);
    }

    @Internal
    MemorySegment L();

    @Internal
    static LuaState wrap(MemorySegment memorySegment) {
        return new LuaStateImpl(memorySegment);
    }

    @Override
    void close();

    LuaState newThread();

    LuaState mainThread();

    void resetThread();

    boolean isThreadReset();

    int absIndex(int i);

    int top();

    void top(int i);

    void pop(int i);

    void pushValue(int i);

    void remove(int i);

    void insert(int i);

    void replace(int i);

    void xmove(LuaState luaState, int i);

    void xpush(LuaState luaState, int i);

    LuaType type(int i);

    String typeName(int i);

    boolean isNone(int i);

    boolean isNil(int i);

    boolean isNoneOrNil(int i);

    boolean isBoolean(int i);

    boolean isNumber(int i);

    boolean isVector(int i);

    boolean isString(int i);

    boolean isBuffer(int i);

    boolean isTable(int i);

    boolean isFunction(int i);

    boolean isNativeFunction(int i);

    boolean isLuaFunction(int i);

    boolean isUserData(int i);

    boolean isLightUserData(int i);

    boolean isThread(int i);

    boolean isInteger64(int i);

    boolean equal(int i, int j);

    boolean rawEqual(int i, int j);

    boolean lessThan(int i, int j);

    void concat(int i);

    int len(int i);

    boolean toBoolean(int i);

    double toNumber(int i);

    @Nullable
    Double toNumberOrNull(int i);

    int toInteger(int i);

    @Nullable
    Integer toIntegerOrNull(int i);

    long toUnsigned(int i);

    @Nullable
    Long toUnsignedOrNull(int i);

    long toInteger64(int i);

    @Nullable
    Long toInteger64OrNull(int i);

    float @Nullable [] toVector(int i);

    @Nullable
    String toString(int i);

    @Nullable
    String unsafeToString(int i);

    String toStringRepr(int i);

    short toStringAtomRaw(int i);

    @Nullable
    LuaString toStringAtom(int i);

    short nameCallAtomRaw();

    LuaString nameCallAtom();

    long toLightUserData(int i);

    long toLightUserDataTagged(int i, int j);

    int lightUserDataTag(int i);

    @Nullable
    Object toUserData(int i);

    @Nullable
    Object toUserDataTagged(int i, int j);

    int userDataTag(int i);

    @Nullable
    LuaState toThread(int i);

    @Nullable
    ByteBuffer toBuffer(int i);

    void pushNil();

    void pushBoolean(boolean bl);

    void pushNumber(double d);

    void pushInteger(int i);

    void pushInteger64(long l);

    void pushUnsigned(long l);

    void pushVector(float f, float g, float h);

    void pushVector(float[] f);

    void pushString(String string);

    void pushLightUserData(long l);

    void pushLightUserDataTagged(long l, int i);

    void newUserData(Object object);

    void newUserDataTagged(Object object, int i);

    void newUserDataTaggedWithMetatable(Object object, int i);

    boolean pushThread(LuaState luaState);

    ByteBuffer newBuffer(long l);

    void pushFunction(LuaFunc luaFunc);

    LuaType getTable(int i);

    LuaType getField(int i, String string);

    LuaType rawGetField(int i, String string);

    LuaType rawGet(int i);

    LuaType rawGetI(int i, int j);

    LuaType rawGetP(int i, long l, int j);

    boolean getReadOnly(int i);

    void createTable(int i, int j);

    void newTable();

    void setTable(int i);

    void setField(int i, String string);

    void rawSetField(int i, String string);

    void rawSet(int i);

    void rawSetI(int i, int j);

    void rawSetP(int i, long l, int j);

    void setReadOnly(int i, boolean bl);

    boolean getMetaTable(int i);

    void setMetaTable(int i);

    void load(String string, byte[] b);

    void call(int i, int j);

    @CheckReturnValue
    int yield(int i);

    LuaStatus resume(@Nullable LuaState luaState, int i);

    LuaStatus status();

    boolean isYieldable();

    LuaCoStatus costatus(LuaState luaState);

    @Nullable
    Object getThreadData();

    void setThreadData(@Nullable Object object);

    int gc(LuaGcOp luaGcOp, int i);

    void setMemCat(int i);

    long totalBytes(int i);

    @Contract("-> fail")
    LuaError error();

    LuaError error(String string);

    @Contract("_, _ -> fail")
    LuaError error(@PrintFormat String string, @Nullable Object... object);

    @Contract("_, _ -> fail")
    void typeError(int i, String string);

    @Contract("_, _ -> fail")
    void argError(int i, String string);

    boolean checkStack(int i);

    void checkStack(int i, @Nullable String string);

    boolean next(int i);

    int rawIter(int i, int j);

    void setUserDataTag(int i, int j);

    void setUserDataMetaTable(int i);

    void getUserDataMetaTable(int i);

    String getUserDataName(int i);

    void setLightUserDataName(int i, String string);

    @Nullable
    String getLightUserDataName(int i);

    void cloneFunction(int i);

    boolean usesExport(int i);

    void clearTable(int i);

    void cloneTable(int i);

    int ref(int i);

    void unref(int i);

    LuaType getRef(int i);

    int weakRef(int i);

    void weakUnref(int i);

    LuaType getWeakRef(int i);

    void setGlobal(String string);

    void getGlobal(String string);

    LuaCallbacks callbacks();

    void checkAny(int i);

    void checkType(int i, LuaType luaType);

    boolean checkBoolean(int i);

    boolean optBoolean(int i, boolean bl);

    double checkNumber(int i);

    double optNumber(int i, double d);

    int checkInteger(int i);

    int optInteger(int i, int j);

    long checkInteger64(int i);

    long optInteger64(int i, long l);

    long checkUnsigned(int i);

    long optUnsigned(int i, long l);

    float[] checkVector(int i);

    float[] optVector(int i, float[] f);

    String checkString(int i);

    String optString(int i, String string);

    int checkOption(int i, @Nullable String string, List<String> list);

    Object checkUserData(int i, String string);

    Object checkUserDataTagged(int i, int j);

    ByteBuffer checkBuffer(int i);

    boolean newMetaTable(String string);

    LuaType getMetaTable(String string);

    @Nullable
    String findTable(int i, String string, int j);

    void sandbox();

    void sandboxThread();

    void setPointerEncodeKey(long l, long m, long n, long o);

    @Experimental
    int pcallYieldable(int i, int j);

    int stackDepth();

    @Nullable
    String getLocal(int i, int j);

    @Nullable
    String setLocal(int i, int j);

    boolean getArgument(int i, int j);

    @Nullable
    String getUpvalue(int i, int j);

    @Nullable
    String setUpvalue(int i, int j);

    List getCoverage(int i);

    static boolean codegenSupported() {
        return LuaStateImpl.codegenSupported();
    }

    void codegenCreate();

    LuaCodegenResult codegenCompile(int i);

    void jitInlinerCreate();

    void jitInlinerDisable();

    void openLibs(BuilinLibrary... builinLibrary);

    void register(Map map);

    void register(String string, Map map);

    void pushRequire(RequireResolver requireResolver);

    void openRequire(RequireResolver requireResolver);

    void requireRegisterModule(String string);

    void requireRegisterModule();

    void requireClearCacheEntry(String string);

    void requireClearCacheEntry();

    void requireClearCache();
}
