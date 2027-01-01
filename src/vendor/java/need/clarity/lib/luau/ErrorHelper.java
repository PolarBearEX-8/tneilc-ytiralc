package need.clarity.lib.luau;

class ErrorHelper {
    static int handleError(LuaState luaState, Throwable throwable) {
        try {
            return handle(luaState, throwable);
        } catch (Throwable throwable1) {
            return -100 - LuaStatus.ERRMEM.id();
        }
    }

    private static int handle(LuaState luaState, Throwable throwable) {
        return switch (throwable) {
            case LuaError luaError ->
                    luaError.status() == LuaStatus.ERRMEM
                            ? -100 - LuaStatus.ERRMEM.id()
                            : (!luaState.checkStack(1)
                                    ? -100 - luaError.status().id()
                                    : luaError.pushAndMark(luaState));
            default -> {
                String string = throwable.getClass().getName();
                if (throwable.getMessage() != null) {
                    string = string + ": " + throwable.getMessage();
                }

                LuaError luaError1 = new LuaError(string);
                luaError1.setStackTrace(
                        LuaStateImpl.mergeBacktrace(luaState, throwable.getStackTrace(), false));
                yield luaError1.pushAndMark(luaState);
            }
        };
    }
}
