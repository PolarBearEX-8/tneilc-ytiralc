package need.clarity.lib.luau.require;

import java.util.Map;
import java.util.Map.Entry;

enum PathType {
    RELATIVE,
    ALIASED,
    UNKNOWN;

    public static PathType fromString(String string) {
        if (string.startsWith("./") || string.startsWith("../")) {
            return RELATIVE;
        } else {
            return string.startsWith("@") ? ALIASED : UNKNOWN;
        }
    }

    public static Map.Entry<String, String> split(String string) {
        int i = string.indexOf(47);
        return i == -1
                ? Map.entry(string, "")
                : Map.entry(string.substring(0, i), string.substring(i + 1));
    }

    private static PathType[] $values() {
        return new PathType[] {RELATIVE, ALIASED, UNKNOWN};
    }
}
