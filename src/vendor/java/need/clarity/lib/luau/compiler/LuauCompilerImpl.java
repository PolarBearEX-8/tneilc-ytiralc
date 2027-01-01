package need.clarity.lib.luau.compiler;

import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;
import java.nio.charset.StandardCharsets;
import java.util.List;
import need.clarity.lib.luau.internal.compiler.lua_CompileOptions;
import need.clarity.lib.luau.internal.compiler.luacode_h;
import need.clarity.lib.luau.internal.compiler.luaujavac_h;
import need.clarity.lib.luau.internal.vm.luaujava_h;
import need.clarity.lib.luau.util.NativeLibraryLoader;
import org.jetbrains.annotations.Nullable;

record LuauCompilerImpl(
        OptimizationLevel optimizationLevel,
        DebugLevel debugLevel,
        TypeInfoLevel typeInfoLevel,
        CoverageLevel coverageLevel,
        @Nullable String vectorLib,
        @Nullable String vectorCtor,
        @Nullable String vectorType,
        List<String> mutableGlobals,
        List<String> userdataTypes)
        implements LuauCompiler {
    @Override
    public byte[] compile(byte[] b) throws LuauCompileException {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment memorySegment = arena.allocateFrom(ValueLayout.JAVA_BYTE, b);
            MemorySegment memorySegment1 = arena.allocate(ValueLayout.JAVA_LONG);
            MemorySegment memorySegment2 = this.createCompileOptions(arena);
            MemorySegment memorySegment3 =
                    luacode_h.luau_compile(memorySegment, b.length, memorySegment2, memorySegment1);
            long l = memorySegment1.get(ValueLayout.JAVA_LONG, 0L);
            byte[] c = memorySegment3.asSlice(0L, l).toArray(ValueLayout.JAVA_BYTE);
            luaujavac_h.luau_ext_free(memorySegment3);
            assert c.length > 0;
            if (c[0] == 0) {
                String string = new String(c, 1, c.length - 1, StandardCharsets.UTF_8);
                throw new LuauCompileException(string);
            } else {
                return c;
            }
        }
    }

    private MemorySegment createCompileOptions(Arena arena) {
        MemorySegment memorySegment = lua_CompileOptions.allocate(arena);
        lua_CompileOptions.optimizationLevel(memorySegment, this.optimizationLevel.ordinal());
        lua_CompileOptions.debugLevel(memorySegment, this.debugLevel.ordinal());
        lua_CompileOptions.typeInfoLevel(memorySegment, this.typeInfoLevel.ordinal());
        lua_CompileOptions.coverageLevel(memorySegment, this.coverageLevel.ordinal());
        if (this.vectorLib != null) {
            lua_CompileOptions.vectorLib(memorySegment, arena.allocateFrom(this.vectorLib));
        }

        if (this.vectorCtor != null) {
            lua_CompileOptions.vectorCtor(memorySegment, arena.allocateFrom(this.vectorCtor));
        }

        if (this.vectorType != null) {
            lua_CompileOptions.vectorType(memorySegment, arena.allocateFrom(this.vectorType));
        }

        lua_CompileOptions.vectorPrecision(memorySegment, 0);
        if (!this.mutableGlobals.isEmpty()) {
            MemorySegment memorySegment1 =
                    arena.allocate(ValueLayout.ADDRESS, this.mutableGlobals.size() + 1);

            for (int i = 0; i < this.mutableGlobals.size(); i++) {
                MemorySegment memorySegment2 =
                        arena.allocateFrom((String) this.mutableGlobals.get(i));
                memorySegment1.setAtIndex(ValueLayout.ADDRESS, i, memorySegment2);
            }

            lua_CompileOptions.mutableGlobals(memorySegment, memorySegment1);
        }

        if (!this.userdataTypes.isEmpty()) {
            MemorySegment memorySegment3 =
                    arena.allocate(ValueLayout.ADDRESS, this.userdataTypes.size() + 1);

            for (int j = 0; j < this.userdataTypes.size(); j++) {
                MemorySegment memorySegment4 =
                        arena.allocateFrom((String) this.userdataTypes.get(j));
                memorySegment3.setAtIndex(ValueLayout.ADDRESS, j, memorySegment4);
            }

            lua_CompileOptions.userdataTypes(memorySegment, memorySegment3);
        }

        return memorySegment;
    }

    static {
        NativeLibraryLoader.loadLibrary("luaujava");
        luaujava_h.luaW_setflagsdefault();
    }

    static final class BuilderImpl implements LuauCompiler.Builder {
        private OptimizationLevel optimizationLevel = OptimizationLevel.BASELINE;
        private DebugLevel debugLevel = DebugLevel.BACKTRACE;
        private TypeInfoLevel typeInfoLevel = TypeInfoLevel.NATIVE_MODULES;
        private CoverageLevel coverageLevel = CoverageLevel.NONE;
        private String vectorLib = null;
        private String vectorCtor = null;
        private String vectorType = null;
        private List<String> mutableGlobals = List.of();
        private List<String> userdataTypes = List.of();

        @Override
        public LuauCompiler.Builder optimizationLevel(OptimizationLevel optimizationLevel) {
            this.optimizationLevel = optimizationLevel;
            return this;
        }

        @Override
        public LuauCompiler.Builder debugLevel(DebugLevel debugLevel) {
            this.debugLevel = debugLevel;
            return this;
        }

        @Override
        public LuauCompiler.Builder typeInfoLevel(TypeInfoLevel typeInfoLevel) {
            this.typeInfoLevel = typeInfoLevel;
            return this;
        }

        @Override
        public LuauCompiler.Builder coverageLevel(CoverageLevel coverageLevel) {
            this.coverageLevel = coverageLevel;
            return this;
        }

        @Override
        public LuauCompiler.Builder vectorLib(String string) {
            this.vectorLib = string;
            return this;
        }

        @Override
        public LuauCompiler.Builder vectorCtor(String string) {
            this.vectorCtor = string;
            return this;
        }

        @Override
        public LuauCompiler.Builder vectorType(String string) {
            this.vectorType = string;
            return this;
        }

        @Override
        public LuauCompiler.Builder mutableGlobals(List<String> list) {
            this.mutableGlobals = list;
            return this;
        }

        @Override
        public LuauCompiler.Builder userdataTypes(List<String> list) {
            this.userdataTypes = list;
            return this;
        }

        @Override
        public LuauCompiler build() {
            return new LuauCompilerImpl(
                    this.optimizationLevel,
                    this.debugLevel,
                    this.typeInfoLevel,
                    this.coverageLevel,
                    this.vectorLib,
                    this.vectorCtor,
                    this.vectorType,
                    this.mutableGlobals,
                    this.userdataTypes);
        }
    }
}
