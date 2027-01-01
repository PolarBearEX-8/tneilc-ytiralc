package need.clarity.lib.luau.require;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.util.Locale;
import need.clarity.lib.luau.LuaFunc;
import need.clarity.lib.luau.LuaState;
import need.clarity.lib.luau.LuaStatus;
import need.clarity.lib.luau.internal.vm.lua_Continuation;
import need.clarity.lib.luau.internal.vm.lua_Debug;
import need.clarity.lib.luau.internal.vm.lua_h;
import need.clarity.lib.luau.internal.vm.luaujava_h;
import org.jetbrains.annotations.ApiStatus.Internal;

@Internal
public final class RequireImpl {
    private static final String REGISTERED_CACHE_TABLE_KEY = "_REGISTEREDMODULES";
    private static final String REQUIRED_CACHE_TABLE_KEY = "_MODULES";
    private static final LuaFunc REQUIRE_IMPL = LuaFunc.wrap(RequireImpl::requireImpl, "require");
    private static final MemorySegment REQUIRE_CONTINUATION_IMPL =
            lua_Continuation.allocate(
                    (memorySegment, i) ->
                            requireContinuationImpl(
                                    LuaState.wrap(memorySegment), LuaStatus.byId(i)),
                    Arena.global());
    private static final MemorySegment DEBUG_WHAT = Arena.global().allocateFrom("s");
    private static final int REQUIRE_STACK_VALUES = 4;
    public static void pushRequireClosure(LuaState luaState, RequireResolver requireResolver) {
        luaState.newUserData(requireResolver);
        MemorySegment memorySegment = REQUIRE_IMPL.funcRef();
        MemorySegment memorySegment1 = REQUIRE_IMPL.debugNameRef();
        luaujava_h.luaW_pushcclosurek(
                luaState.L(), memorySegment, memorySegment1, 1, REQUIRE_CONTINUATION_IMPL);
    }

    public static void registerModule(LuaState luaState, String string) {
        if (!string.isEmpty() && string.charAt(0) == '@') {
            luaState.findTable(LuaState.REGISTRY_INDEX, "_REGISTEREDMODULES", 1);
            luaState.pushString(string.toLowerCase(Locale.ROOT));
            luaState.pushValue(-3);
            luaState.setTable(-3);
            luaState.pop(1);
        } else {
            throw luaState.error("path must begin with '@'");
        }
    }

    public static void clearCacheEntry(LuaState luaState, String string) {
        luaState.findTable(LuaState.REGISTRY_INDEX, "_MODULES", 1);
        luaState.pushNil();
        luaState.setField(-2, string);
        luaState.pop(1);
    }

    public static void clearCache(LuaState luaState) {
        luaState.newTable();
        luaState.setField(LuaState.REGISTRY_INDEX, "_MODULES");
    }

    private static int requireImpl(LuaState luaState) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment memorySegment = lua_Debug.allocate(arena);
            int i = 0;

            do {
                if (lua_h.lua_getinfo(luaState.L(), i++, DEBUG_WHAT, memorySegment) == 0) {
                    throw luaState.error("require is not supported in this context");
                }
            } while (lua_Debug.what(memorySegment).get(ValueLayout.JAVA_BYTE, 0L) != 76);

            String string = lua_Debug.source(memorySegment).getString(0L);
            return requireInternal(luaState, string);
        }
    }

    private static int requireContinuationImpl(LuaState luaState, LuaStatus luaStatus) {
        assert luaState.top() >= 4;
        int i = luaState.top() - 4;
        String string = luaState.checkString(2);
        if (i < 1) {
            throw luaState.error("module must return a single value");
        }

        if (i == 1) {
            luaState.getField(LuaState.REGISTRY_INDEX, "_MODULES");
            luaState.pushValue(-2);
            luaState.setField(-2, string);
            luaState.pop(1);
        }

        return i;
    }

    private static int requireInternal(LuaState luaState, String string) {
        luaState.top(1);
        RequireResolver requireResolver =
                (RequireResolver) luaState.toUserData(LuaState.upvalueIndex(1));
        if (requireResolver == null) {
            throw luaState.error("unable to find require configuration");
        }

        String string1 = luaState.checkString(1);
        if (checkRegisteredModules(luaState, string1)) {
            return 1;
        }

        RequireImpl.ResolvedRequire resolvedRequire =
                resolveRequire(requireResolver, luaState, string, string1);
        switch (resolvedRequire) {
            case RequireImpl.ResolvedRequire.Cached cached:
                return 1;
            case RequireImpl.ResolvedRequire.ErrorReported(String string7):
                throw luaState.error(string7);
            case RequireImpl.ResolvedRequire.ModuleRead(
                    String string3,
                    String string4,
                    String string5):
                luaState.pushString(string5);
                luaState.pushString(string3);
                luaState.pushString(string4);
                int j = luaState.top();
                assert j == 4;
                String string6 = luaState.toString(-2);
                String string2 = luaState.toString(-1);
                int i = requireResolver.load(luaState, string1, string6, string2);
                if (i == -1) {
                    if (luaState.top() != j) {
                        throw luaState.error("stack cannot be modified when require yields");
                    }

                    return luaState.yield(0);
                }

                return requireContinuationImpl(luaState, LuaStatus.OK);
            default:
                throw new MatchException(null, null);
        }
    }

    private static RequireImpl.ResolvedRequire resolveRequire(
            RequireResolver requireResolver, LuaState luaState, String string, String string1) {
        if (!requireResolver.isRequireAllowed(luaState, string)) {
            throw luaState.error("require is not supported in this context");
        } else {
            Navigator navigator = new Navigator(requireResolver, luaState, string);
            if (navigator.navigate(string1)
                    instanceof Navigator.Status.ErrorReported(String string2)) {
                return new RequireImpl.ResolvedRequire.ErrorReported(string2);
            } else {
                RequireResolver.Module module = requireResolver.getModule(luaState);
                if (module == null) {
                    return new RequireImpl.ResolvedRequire.ErrorReported(
                            "no module present at resolved path");
                } else {
                    luaState.findTable(LuaState.REGISTRY_INDEX, "_MODULES", 1);
                    luaState.getField(-1, module.cacheKey());
                    if (!luaState.isNil(-1)) {
                        luaState.remove(-2);
                        return new RequireImpl.ResolvedRequire.Cached();
                    } else {
                        luaState.pop(2);
                        return new RequireImpl.ResolvedRequire.ModuleRead(
                                module.chunkName(), module.loadName(), module.cacheKey());
                    }
                }
            }
        }
    }

    private static boolean checkRegisteredModules(LuaState luaState, String string) {
        luaState.findTable(LuaState.REGISTRY_INDEX, "_REGISTEREDMODULES", 1);
        luaState.getField(-1, string.toLowerCase(Locale.ROOT));
        if (luaState.isNil(-1)) {
            luaState.pop(2);
            return false;
        } else {
            luaState.remove(-2);
            return true;
        }
    }

    private sealed interface ResolvedRequire
            permits RequireImpl.ResolvedRequire.Cached,
                    RequireImpl.ResolvedRequire.ModuleRead,
                    RequireImpl.ResolvedRequire.ErrorReported {
        record Cached() implements RequireImpl.ResolvedRequire {}

        record ErrorReported(String error) implements RequireImpl.ResolvedRequire {}

        record ModuleRead(String chunkName, String loadName, String cacheKey)
                implements RequireImpl.ResolvedRequire {}
    }
}
