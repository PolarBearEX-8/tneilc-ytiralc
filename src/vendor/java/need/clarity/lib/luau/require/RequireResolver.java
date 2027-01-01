package need.clarity.lib.luau.require;

import need.clarity.lib.luau.LuaState;
import org.jetbrains.annotations.Nullable;

public interface RequireResolver {
    default boolean isRequireAllowed(LuaState luaState, String string) {
        return true;
    }

    RequireResolver.Result reset(LuaState luaState, String string);

    RequireResolver.Result toParent(LuaState luaState);

    RequireResolver.Result toChild(LuaState luaState, String string);

    RequireResolver.Result jumpToAlias(LuaState luaState, String string);

    RequireResolver.Result getConfigStatus(LuaState luaState);

    @Nullable
    String resolveAlias(LuaState luaState, String string);

    @Nullable
    RequireResolver.Module getModule(LuaState luaState);

    int load(LuaState luaState, String string, String string1, String string2);

    record Module(String chunkName, String loadName, String cacheKey) {}

    enum Result {
        PRESENT,
        NOT_FOUND,
        AMBIGUOUS;

        private static RequireResolver.Result[] $values() {
            return new RequireResolver.Result[] {PRESENT, NOT_FOUND, AMBIGUOUS};
        }
    }
}
