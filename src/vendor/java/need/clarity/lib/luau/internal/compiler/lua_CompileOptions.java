package need.clarity.lib.luau.internal.compiler;

import java.lang.foreign.AddressLayout;
import java.lang.foreign.Arena;
import java.lang.foreign.GroupLayout;
import java.lang.foreign.MemoryLayout;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SegmentAllocator;
import java.lang.foreign.MemoryLayout.PathElement;
import java.lang.foreign.ValueLayout.OfInt;
import java.util.function.Consumer;

public class lua_CompileOptions {
    private static final GroupLayout $LAYOUT =
            MemoryLayout.structLayout(
                            luacode_h.C_INT.withName("optimizationLevel"),
                            luacode_h.C_INT.withName("debugLevel"),
                            luacode_h.C_INT.withName("typeInfoLevel"),
                            luacode_h.C_INT.withName("coverageLevel"),
                            luacode_h.C_POINTER.withName("vectorLib"),
                            luacode_h.C_POINTER.withName("vectorCtor"),
                            luacode_h.C_POINTER.withName("vectorType"),
                            luacode_h.C_INT.withName("vectorPrecision"),
                            MemoryLayout.paddingLayout(4L),
                            luacode_h.C_POINTER.withName("mutableGlobals"),
                            luacode_h.C_POINTER.withName("userdataTypes"),
                            luacode_h.C_POINTER.withName("librariesWithKnownMembers"),
                            luacode_h.C_POINTER.withName("libraryMemberTypeCb"),
                            luacode_h.C_POINTER.withName("libraryMemberConstantCb"),
                            luacode_h.C_POINTER.withName("disabledBuiltins"))
                    .withName("lua_CompileOptions");
    private static final OfInt optimizationLevel$LAYOUT =
            (OfInt) $LAYOUT.select(PathElement.groupElement("optimizationLevel"));
    private static final long optimizationLevel$OFFSET = 0L;
    private static final OfInt debugLevel$LAYOUT =
            (OfInt) $LAYOUT.select(PathElement.groupElement("debugLevel"));
    private static final long debugLevel$OFFSET = 4L;
    private static final OfInt typeInfoLevel$LAYOUT =
            (OfInt) $LAYOUT.select(PathElement.groupElement("typeInfoLevel"));
    private static final long typeInfoLevel$OFFSET = 8L;
    private static final OfInt coverageLevel$LAYOUT =
            (OfInt) $LAYOUT.select(PathElement.groupElement("coverageLevel"));
    private static final long coverageLevel$OFFSET = 12L;
    private static final AddressLayout vectorLib$LAYOUT =
            (AddressLayout) $LAYOUT.select(PathElement.groupElement("vectorLib"));
    private static final long vectorLib$OFFSET = 16L;
    private static final AddressLayout vectorCtor$LAYOUT =
            (AddressLayout) $LAYOUT.select(PathElement.groupElement("vectorCtor"));
    private static final long vectorCtor$OFFSET = 24L;
    private static final AddressLayout vectorType$LAYOUT =
            (AddressLayout) $LAYOUT.select(PathElement.groupElement("vectorType"));
    private static final long vectorType$OFFSET = 32L;
    private static final OfInt vectorPrecision$LAYOUT =
            (OfInt) $LAYOUT.select(PathElement.groupElement("vectorPrecision"));
    private static final long vectorPrecision$OFFSET = 40L;
    private static final AddressLayout mutableGlobals$LAYOUT =
            (AddressLayout) $LAYOUT.select(PathElement.groupElement("mutableGlobals"));
    private static final long mutableGlobals$OFFSET = 48L;
    private static final AddressLayout userdataTypes$LAYOUT =
            (AddressLayout) $LAYOUT.select(PathElement.groupElement("userdataTypes"));
    private static final long userdataTypes$OFFSET = 56L;
    private static final AddressLayout librariesWithKnownMembers$LAYOUT =
            (AddressLayout) $LAYOUT.select(PathElement.groupElement("librariesWithKnownMembers"));
    private static final long librariesWithKnownMembers$OFFSET = 64L;
    private static final AddressLayout libraryMemberTypeCb$LAYOUT =
            (AddressLayout) $LAYOUT.select(PathElement.groupElement("libraryMemberTypeCb"));
    private static final long libraryMemberTypeCb$OFFSET = 72L;
    private static final AddressLayout libraryMemberConstantCb$LAYOUT =
            (AddressLayout) $LAYOUT.select(PathElement.groupElement("libraryMemberConstantCb"));
    private static final long libraryMemberConstantCb$OFFSET = 80L;
    private static final AddressLayout disabledBuiltins$LAYOUT =
            (AddressLayout) $LAYOUT.select(PathElement.groupElement("disabledBuiltins"));
    private static final long disabledBuiltins$OFFSET = 88L;

    lua_CompileOptions() {}

    public static final GroupLayout layout() {
        return $LAYOUT;
    }

    public static final OfInt optimizationLevel$layout() {
        return optimizationLevel$LAYOUT;
    }

    public static final long optimizationLevel$offset() {
        return 0L;
    }

    public static int optimizationLevel(MemorySegment memorySegment) {
        return memorySegment.get(optimizationLevel$LAYOUT, 0L);
    }

    public static void optimizationLevel(MemorySegment memorySegment, int i) {
        memorySegment.set(optimizationLevel$LAYOUT, 0L, i);
    }

    public static final OfInt debugLevel$layout() {
        return debugLevel$LAYOUT;
    }

    public static final long debugLevel$offset() {
        return 4L;
    }

    public static int debugLevel(MemorySegment memorySegment) {
        return memorySegment.get(debugLevel$LAYOUT, 4L);
    }

    public static void debugLevel(MemorySegment memorySegment, int i) {
        memorySegment.set(debugLevel$LAYOUT, 4L, i);
    }

    public static final OfInt typeInfoLevel$layout() {
        return typeInfoLevel$LAYOUT;
    }

    public static final long typeInfoLevel$offset() {
        return 8L;
    }

    public static int typeInfoLevel(MemorySegment memorySegment) {
        return memorySegment.get(typeInfoLevel$LAYOUT, 8L);
    }

    public static void typeInfoLevel(MemorySegment memorySegment, int i) {
        memorySegment.set(typeInfoLevel$LAYOUT, 8L, i);
    }

    public static final OfInt coverageLevel$layout() {
        return coverageLevel$LAYOUT;
    }

    public static final long coverageLevel$offset() {
        return 12L;
    }

    public static int coverageLevel(MemorySegment memorySegment) {
        return memorySegment.get(coverageLevel$LAYOUT, 12L);
    }

    public static void coverageLevel(MemorySegment memorySegment, int i) {
        memorySegment.set(coverageLevel$LAYOUT, 12L, i);
    }

    public static final AddressLayout vectorLib$layout() {
        return vectorLib$LAYOUT;
    }

    public static final long vectorLib$offset() {
        return 16L;
    }

    public static MemorySegment vectorLib(MemorySegment memorySegment) {
        return memorySegment.get(vectorLib$LAYOUT, 16L);
    }

    public static void vectorLib(MemorySegment memorySegment, MemorySegment memorySegment1) {
        memorySegment.set(vectorLib$LAYOUT, 16L, memorySegment1);
    }

    public static final AddressLayout vectorCtor$layout() {
        return vectorCtor$LAYOUT;
    }

    public static final long vectorCtor$offset() {
        return 24L;
    }

    public static MemorySegment vectorCtor(MemorySegment memorySegment) {
        return memorySegment.get(vectorCtor$LAYOUT, 24L);
    }

    public static void vectorCtor(MemorySegment memorySegment, MemorySegment memorySegment1) {
        memorySegment.set(vectorCtor$LAYOUT, 24L, memorySegment1);
    }

    public static final AddressLayout vectorType$layout() {
        return vectorType$LAYOUT;
    }

    public static final long vectorType$offset() {
        return 32L;
    }

    public static MemorySegment vectorType(MemorySegment memorySegment) {
        return memorySegment.get(vectorType$LAYOUT, 32L);
    }

    public static void vectorType(MemorySegment memorySegment, MemorySegment memorySegment1) {
        memorySegment.set(vectorType$LAYOUT, 32L, memorySegment1);
    }

    public static final OfInt vectorPrecision$layout() {
        return vectorPrecision$LAYOUT;
    }

    public static final long vectorPrecision$offset() {
        return 40L;
    }

    public static int vectorPrecision(MemorySegment memorySegment) {
        return memorySegment.get(vectorPrecision$LAYOUT, 40L);
    }

    public static void vectorPrecision(MemorySegment memorySegment, int i) {
        memorySegment.set(vectorPrecision$LAYOUT, 40L, i);
    }

    public static final AddressLayout mutableGlobals$layout() {
        return mutableGlobals$LAYOUT;
    }

    public static final long mutableGlobals$offset() {
        return 48L;
    }

    public static MemorySegment mutableGlobals(MemorySegment memorySegment) {
        return memorySegment.get(mutableGlobals$LAYOUT, 48L);
    }

    public static void mutableGlobals(MemorySegment memorySegment, MemorySegment memorySegment1) {
        memorySegment.set(mutableGlobals$LAYOUT, 48L, memorySegment1);
    }

    public static final AddressLayout userdataTypes$layout() {
        return userdataTypes$LAYOUT;
    }

    public static final long userdataTypes$offset() {
        return 56L;
    }

    public static MemorySegment userdataTypes(MemorySegment memorySegment) {
        return memorySegment.get(userdataTypes$LAYOUT, 56L);
    }

    public static void userdataTypes(MemorySegment memorySegment, MemorySegment memorySegment1) {
        memorySegment.set(userdataTypes$LAYOUT, 56L, memorySegment1);
    }

    public static final AddressLayout librariesWithKnownMembers$layout() {
        return librariesWithKnownMembers$LAYOUT;
    }

    public static final long librariesWithKnownMembers$offset() {
        return 64L;
    }

    public static MemorySegment librariesWithKnownMembers(MemorySegment memorySegment) {
        return memorySegment.get(librariesWithKnownMembers$LAYOUT, 64L);
    }

    public static void librariesWithKnownMembers(
            MemorySegment memorySegment, MemorySegment memorySegment1) {
        memorySegment.set(librariesWithKnownMembers$LAYOUT, 64L, memorySegment1);
    }

    public static final AddressLayout libraryMemberTypeCb$layout() {
        return libraryMemberTypeCb$LAYOUT;
    }

    public static final long libraryMemberTypeCb$offset() {
        return 72L;
    }

    public static MemorySegment libraryMemberTypeCb(MemorySegment memorySegment) {
        return memorySegment.get(libraryMemberTypeCb$LAYOUT, 72L);
    }

    public static void libraryMemberTypeCb(
            MemorySegment memorySegment, MemorySegment memorySegment1) {
        memorySegment.set(libraryMemberTypeCb$LAYOUT, 72L, memorySegment1);
    }

    public static final AddressLayout libraryMemberConstantCb$layout() {
        return libraryMemberConstantCb$LAYOUT;
    }

    public static final long libraryMemberConstantCb$offset() {
        return 80L;
    }

    public static MemorySegment libraryMemberConstantCb(MemorySegment memorySegment) {
        return memorySegment.get(libraryMemberConstantCb$LAYOUT, 80L);
    }

    public static void libraryMemberConstantCb(
            MemorySegment memorySegment, MemorySegment memorySegment1) {
        memorySegment.set(libraryMemberConstantCb$LAYOUT, 80L, memorySegment1);
    }

    public static final AddressLayout disabledBuiltins$layout() {
        return disabledBuiltins$LAYOUT;
    }

    public static final long disabledBuiltins$offset() {
        return 88L;
    }

    public static MemorySegment disabledBuiltins(MemorySegment memorySegment) {
        return memorySegment.get(disabledBuiltins$LAYOUT, 88L);
    }

    public static void disabledBuiltins(MemorySegment memorySegment, MemorySegment memorySegment1) {
        memorySegment.set(disabledBuiltins$LAYOUT, 88L, memorySegment1);
    }

    public static MemorySegment asSlice(MemorySegment memorySegment, long l) {
        return memorySegment.asSlice(layout().byteSize() * l);
    }

    public static long sizeof() {
        return layout().byteSize();
    }

    public static MemorySegment allocate(SegmentAllocator segmentAllocator) {
        return segmentAllocator.allocate(layout());
    }

    public static MemorySegment allocateArray(long l, SegmentAllocator segmentAllocator) {
        return segmentAllocator.allocate(MemoryLayout.sequenceLayout(l, layout()));
    }

    public static MemorySegment reinterpret(
            MemorySegment memorySegment, Arena arena, Consumer consumer) {
        return reinterpret(memorySegment, 1L, arena, consumer);
    }

    public static MemorySegment reinterpret(
            MemorySegment memorySegment, long l, Arena arena, Consumer consumer) {
        return memorySegment.reinterpret(layout().byteSize() * l, arena, consumer);
    }
}
