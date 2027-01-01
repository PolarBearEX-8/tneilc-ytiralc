package need.clarity.lib.luau.compiler;

import java.nio.charset.StandardCharsets;
import java.util.List;

public sealed interface LuauCompiler permits LuauCompilerImpl {
    LuauCompiler DEFAULT = builder().build();

    static LuauCompiler.Builder builder() {
        return new LuauCompilerImpl.BuilderImpl();
    }

    default byte[] compile(String string) throws LuauCompileException {
        return this.compile(string.getBytes(StandardCharsets.UTF_8));
    }

    byte[] compile(byte[] b) throws LuauCompileException;

    sealed interface Builder permits LuauCompilerImpl.BuilderImpl {
        LuauCompiler.Builder optimizationLevel(OptimizationLevel optimizationLevel);

        LuauCompiler.Builder debugLevel(DebugLevel debugLevel);

        LuauCompiler.Builder typeInfoLevel(TypeInfoLevel typeInfoLevel);

        LuauCompiler.Builder coverageLevel(CoverageLevel coverageLevel);

        LuauCompiler.Builder vectorLib(String string);

        LuauCompiler.Builder vectorCtor(String string);

        LuauCompiler.Builder vectorType(String string);

        default LuauCompiler.Builder mutableGlobals(String... strings) {
            return this.mutableGlobals(List.of(strings));
        }

        LuauCompiler.Builder mutableGlobals(List<String> list);

        default LuauCompiler.Builder userdataTypes(String... strings) {
            return this.userdataTypes(List.of(strings));
        }

        LuauCompiler.Builder userdataTypes(List<String> list);

        LuauCompiler build();
    }
}
