package need.clarity.lib.luau.require;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.jetbrains.annotations.Nullable;

final class AliasCycleTracker {
    private final Set<String> seen = new HashSet<>();
    private final List<String> ordered = new ArrayList<>();

    @Nullable
    public String add(String string) {
        if (!this.seen.add(string)) {
            return "detected alias cycle (%s)".formatted(this.getStringifiedCycle(string));
        }

        this.ordered.add(string);
        return null;
    }

    private String getStringifiedCycle(String string) {
        StringBuilder stringBuilder = new StringBuilder();
        boolean bl = false;

        for (String string1 : this.ordered) {
            if (bl) {
                stringBuilder.append(" -> ");
                stringBuilder.append("@").append(string1);
            }

            if (string1.equals(string)) {
                bl = true;
                stringBuilder.append("@").append(string1);
            }
        }

        stringBuilder.append(" -> ").append("@").append(string);
        return stringBuilder.toString();
    }
}
