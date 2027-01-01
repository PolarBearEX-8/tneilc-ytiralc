package need.clarity.lib.luau.internal.vm;

import java.lang.foreign.AddressLayout;
import java.lang.foreign.Arena;
import java.lang.foreign.GroupLayout;
import java.lang.foreign.MemoryLayout;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SegmentAllocator;
import java.lang.foreign.SequenceLayout;
import java.lang.foreign.MemoryLayout.PathElement;
import java.lang.foreign.ValueLayout.OfByte;
import java.lang.foreign.ValueLayout.OfInt;
import java.lang.invoke.VarHandle;
import java.util.function.Consumer;

public class lua_Debug {
    private static final GroupLayout $LAYOUT =
            MemoryLayout.structLayout(
                            lua_h.C_POINTER.withName("name"),
                            lua_h.C_POINTER.withName("what"),
                            lua_h.C_POINTER.withName("source"),
                            lua_h.C_POINTER.withName("short_src"),
                            lua_h.C_INT.withName("linedefined"),
                            lua_h.C_INT.withName("currentline"),
                            lua_h.C_CHAR.withName("nupvals"),
                            lua_h.C_CHAR.withName("nparams"),
                            lua_h.C_CHAR.withName("isvararg"),
                            MemoryLayout.paddingLayout(5L),
                            lua_h.C_POINTER.withName("userdata"),
                            MemoryLayout.sequenceLayout(256L, lua_h.C_CHAR).withName("ssbuf"))
                    .withName("lua_Debug");
    private static final AddressLayout name$LAYOUT =
            (AddressLayout) $LAYOUT.select(PathElement.groupElement("name"));
    private static final long name$OFFSET = 0L;
    private static final AddressLayout what$LAYOUT =
            (AddressLayout) $LAYOUT.select(PathElement.groupElement("what"));
    private static final long what$OFFSET = 8L;
    private static final AddressLayout source$LAYOUT =
            (AddressLayout) $LAYOUT.select(PathElement.groupElement("source"));
    private static final long source$OFFSET = 16L;
    private static final AddressLayout short_src$LAYOUT =
            (AddressLayout) $LAYOUT.select(PathElement.groupElement("short_src"));
    private static final long short_src$OFFSET = 24L;
    private static final OfInt linedefined$LAYOUT =
            (OfInt) $LAYOUT.select(PathElement.groupElement("linedefined"));
    private static final long linedefined$OFFSET = 32L;
    private static final OfInt currentline$LAYOUT =
            (OfInt) $LAYOUT.select(PathElement.groupElement("currentline"));
    private static final long currentline$OFFSET = 36L;
    private static final OfByte nupvals$LAYOUT =
            (OfByte) $LAYOUT.select(PathElement.groupElement("nupvals"));
    private static final long nupvals$OFFSET = 40L;
    private static final OfByte nparams$LAYOUT =
            (OfByte) $LAYOUT.select(PathElement.groupElement("nparams"));
    private static final long nparams$OFFSET = 41L;
    private static final OfByte isvararg$LAYOUT =
            (OfByte) $LAYOUT.select(PathElement.groupElement("isvararg"));
    private static final long isvararg$OFFSET = 42L;
    private static final AddressLayout userdata$LAYOUT =
            (AddressLayout) $LAYOUT.select(PathElement.groupElement("userdata"));
    private static final long userdata$OFFSET = 48L;
    private static final SequenceLayout ssbuf$LAYOUT =
            (SequenceLayout) $LAYOUT.select(PathElement.groupElement("ssbuf"));
    private static final long ssbuf$OFFSET = 56L;
    private static long[] ssbuf$DIMS = new long[] {256L};
    private static final VarHandle ssbuf$ELEM_HANDLE =
            ssbuf$LAYOUT.varHandle(PathElement.sequenceElement());

    lua_Debug() {}

    public static final GroupLayout layout() {
        return $LAYOUT;
    }

    public static final AddressLayout name$layout() {
        return name$LAYOUT;
    }

    public static final long name$offset() {
        return 0L;
    }

    public static MemorySegment name(MemorySegment memorySegment) {
        return memorySegment.get(name$LAYOUT, 0L);
    }

    public static void name(MemorySegment memorySegment, MemorySegment memorySegment1) {
        memorySegment.set(name$LAYOUT, 0L, memorySegment1);
    }

    public static final AddressLayout what$layout() {
        return what$LAYOUT;
    }

    public static final long what$offset() {
        return 8L;
    }

    public static MemorySegment what(MemorySegment memorySegment) {
        return memorySegment.get(what$LAYOUT, 8L);
    }

    public static void what(MemorySegment memorySegment, MemorySegment memorySegment1) {
        memorySegment.set(what$LAYOUT, 8L, memorySegment1);
    }

    public static final AddressLayout source$layout() {
        return source$LAYOUT;
    }

    public static final long source$offset() {
        return 16L;
    }

    public static MemorySegment source(MemorySegment memorySegment) {
        return memorySegment.get(source$LAYOUT, 16L);
    }

    public static void source(MemorySegment memorySegment, MemorySegment memorySegment1) {
        memorySegment.set(source$LAYOUT, 16L, memorySegment1);
    }

    public static final AddressLayout short_src$layout() {
        return short_src$LAYOUT;
    }

    public static final long short_src$offset() {
        return 24L;
    }

    public static MemorySegment short_src(MemorySegment memorySegment) {
        return memorySegment.get(short_src$LAYOUT, 24L);
    }

    public static void short_src(MemorySegment memorySegment, MemorySegment memorySegment1) {
        memorySegment.set(short_src$LAYOUT, 24L, memorySegment1);
    }

    public static final OfInt linedefined$layout() {
        return linedefined$LAYOUT;
    }

    public static final long linedefined$offset() {
        return 32L;
    }

    public static int linedefined(MemorySegment memorySegment) {
        return memorySegment.get(linedefined$LAYOUT, 32L);
    }

    public static void linedefined(MemorySegment memorySegment, int i) {
        memorySegment.set(linedefined$LAYOUT, 32L, i);
    }

    public static final OfInt currentline$layout() {
        return currentline$LAYOUT;
    }

    public static final long currentline$offset() {
        return 36L;
    }

    public static int currentline(MemorySegment memorySegment) {
        return memorySegment.get(currentline$LAYOUT, 36L);
    }

    public static void currentline(MemorySegment memorySegment, int i) {
        memorySegment.set(currentline$LAYOUT, 36L, i);
    }

    public static final OfByte nupvals$layout() {
        return nupvals$LAYOUT;
    }

    public static final long nupvals$offset() {
        return 40L;
    }

    public static byte nupvals(MemorySegment memorySegment) {
        return memorySegment.get(nupvals$LAYOUT, 40L);
    }

    public static void nupvals(MemorySegment memorySegment, byte b) {
        memorySegment.set(nupvals$LAYOUT, 40L, b);
    }

    public static final OfByte nparams$layout() {
        return nparams$LAYOUT;
    }

    public static final long nparams$offset() {
        return 41L;
    }

    public static byte nparams(MemorySegment memorySegment) {
        return memorySegment.get(nparams$LAYOUT, 41L);
    }

    public static void nparams(MemorySegment memorySegment, byte b) {
        memorySegment.set(nparams$LAYOUT, 41L, b);
    }

    public static final OfByte isvararg$layout() {
        return isvararg$LAYOUT;
    }

    public static final long isvararg$offset() {
        return 42L;
    }

    public static byte isvararg(MemorySegment memorySegment) {
        return memorySegment.get(isvararg$LAYOUT, 42L);
    }

    public static void isvararg(MemorySegment memorySegment, byte b) {
        memorySegment.set(isvararg$LAYOUT, 42L, b);
    }

    public static final AddressLayout userdata$layout() {
        return userdata$LAYOUT;
    }

    public static final long userdata$offset() {
        return 48L;
    }

    public static MemorySegment userdata(MemorySegment memorySegment) {
        return memorySegment.get(userdata$LAYOUT, 48L);
    }

    public static void userdata(MemorySegment memorySegment, MemorySegment memorySegment1) {
        memorySegment.set(userdata$LAYOUT, 48L, memorySegment1);
    }

    public static final SequenceLayout ssbuf$layout() {
        return ssbuf$LAYOUT;
    }

    public static final long ssbuf$offset() {
        return 56L;
    }

    public static MemorySegment ssbuf(MemorySegment memorySegment) {
        return memorySegment.asSlice(56L, ssbuf$LAYOUT.byteSize());
    }

    public static void ssbuf(MemorySegment memorySegment, MemorySegment memorySegment1) {
        MemorySegment.copy(memorySegment1, 0L, memorySegment, 56L, ssbuf$LAYOUT.byteSize());
    }

    public static long[] ssbuf$dimensions() {
        return ssbuf$DIMS;
    }

    public static byte ssbuf(MemorySegment memorySegment, long l) {
        return (byte) ssbuf$ELEM_HANDLE.get((MemorySegment) memorySegment, (long) 0L, (long) l);
    }

    public static void ssbuf(MemorySegment memorySegment, long l, byte b) {
        ssbuf$ELEM_HANDLE.set((MemorySegment) memorySegment, (long) 0L, (long) l, (byte) b);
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
