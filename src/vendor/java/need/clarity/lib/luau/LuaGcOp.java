package need.clarity.lib.luau;

public enum LuaGcOp {
    STOP,
    RESTART,
    COLLECT,
    COUNT,
    COUNTB,
    IS_RUNNING,
    STEP,
    SET_GOAL,
    SET_STEP_MUL,
    SET_STEP_SIZE,
    IS_PAUSED;

    private static LuaGcOp[] $values() {
        return new LuaGcOp[] {
            STOP,
            RESTART,
            COLLECT,
            COUNT,
            COUNTB,
            IS_RUNNING,
            STEP,
            SET_GOAL,
            SET_STEP_MUL,
            SET_STEP_SIZE,
            IS_PAUSED
        };
    }
}
