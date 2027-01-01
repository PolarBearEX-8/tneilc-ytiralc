package need.clarity.lib.luau.util;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public final class GlobalRef {
    private static final ConcurrentHashMap<Long, Object> REFS = new ConcurrentHashMap<>();
    private static final AtomicLong NEXT = new AtomicLong(1L);

    private GlobalRef() {}

    public static long newref(Object object) {
        if (object == null) {
            return 0L;
        }

        long l = NEXT.getAndIncrement();
        REFS.put(l, object);
        return l;
    }

    public static void unref(long l) {
        if (l != 0L) {
            REFS.remove(l);
        }
    }

    public static Object get(long l) {
        return l == 0L ? null : REFS.get(l);
    }

    public static int live() {
        return REFS.size();
    }
}
