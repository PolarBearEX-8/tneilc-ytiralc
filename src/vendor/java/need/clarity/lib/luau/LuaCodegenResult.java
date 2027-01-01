package need.clarity.lib.luau;

public enum LuaCodegenResult {
    SUCCESS,
    NOTHING_TO_COMPILE,
    NOT_NATIVE_MODULE,
    NOT_INITIALIZED,
    OVERFLOW_INSTRUCTION_LIMIT,
    OVERFLOW_BLOCK_LIMIT,
    OVERFLOW_BLOCK_INSTRUCTION_LIMIT,
    ASSEMBLER_FINALIZATION_FAILURE,
    LOWERING_FAILURE,
    ALLOCATION_FAILED,
    UNKNOWN;

    private static final LuaCodegenResult[] VALUES = values();

    public static LuaCodegenResult byId(int i) {
        return i >= 0 && i < VALUES.length ? VALUES[i] : UNKNOWN;
    }

    public int id() {
        return this.ordinal();
    }

    public boolean isSuccess() {
        return this == SUCCESS;
    }

    private static LuaCodegenResult[] $values() {
        return new LuaCodegenResult[] {
            SUCCESS,
            NOTHING_TO_COMPILE,
            NOT_NATIVE_MODULE,
            NOT_INITIALIZED,
            OVERFLOW_INSTRUCTION_LIMIT,
            OVERFLOW_BLOCK_LIMIT,
            OVERFLOW_BLOCK_INSTRUCTION_LIMIT,
            ASSEMBLER_FINALIZATION_FAILURE,
            LOWERING_FAILURE,
            ALLOCATION_FAILED,
            UNKNOWN
        };
    }
}
