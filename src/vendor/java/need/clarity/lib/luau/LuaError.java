package need.clarity.lib.luau;

import org.jetbrains.annotations.CheckReturnValue;
import org.jetbrains.annotations.Nullable;

public class LuaError extends RuntimeException {
    private final LuaStatus status;

    public LuaError(@Nullable String string) {
        this(LuaStatus.ERRRUN, string);
    }

    public LuaError(LuaStatus luaStatus, @Nullable String string) {
        super(string);
        this.status = luaStatus;
    }

    public LuaStatus status() {
        return this.status;
    }

    @CheckReturnValue
    int pushAndMark(LuaState luaState) {
        String string = this.getMessage();
        luaState.pushString(LuaStateImpl.where(luaState) + (string == null ? "error" : string));
        return -100 - this.status().id();
    }
}
