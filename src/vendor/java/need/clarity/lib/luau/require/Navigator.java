package need.clarity.lib.luau.require;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import need.clarity.lib.luau.LuaState;
import org.jetbrains.annotations.Nullable;

final class Navigator {
    private final RequireResolver lrc;
    private final LuaState state;
    private final String requirerChunkName;

    public Navigator(RequireResolver requireResolver, LuaState luaState, String string) {
        this.lrc = requireResolver;
        this.state = luaState;
        this.requirerChunkName = string;
    }

    public Navigator.Status navigate(String string) {
        string = string.replaceAll("\\\\", "/");
        String string1 = this.resetToRequirer();
        if (string1 != null) {
            return new Navigator.Status.ErrorReported(string1);
        }

        string1 = this.navigateImpl(string);
        return string1 != null
                ? new Navigator.Status.ErrorReported(string1)
                : new Navigator.Status.Success();
    }

    @Nullable
    private String navigateImpl(String string) {
        PathType pathType = PathType.fromString(string);

        return switch (pathType) {
            case UNKNOWN -> "require path must start with a valid prefix: ./, ../, or @";
            case ALIASED -> {
                String string3 = extractAlias(string).toLowerCase(Locale.ROOT);
                HashMap<String, String> hashMap = new HashMap<>();
                String string2 = this.navigateToAndPopulateConfig(string3, hashMap);
                if (string2 != null) {
                    yield string2;
                } else if (!hashMap.containsKey(string3)) {
                    if (!string3.equals("self")) {
                        yield "@" + string3 + " is not a valid alias";
                    } else {
                        string2 = this.resetToRequirer();
                        if (string2 != null) {
                            yield string2;
                        } else {
                            string2 = this.navigateThroughPath(string);
                            yield string2;
                        }
                    }
                } else {
                    string2 = this.navigateToAlias(string3, hashMap, new AliasCycleTracker());
                    if (string2 != null) {
                        yield string2;
                    } else {
                        string2 = this.navigateThroughPath(string);
                        yield string2;
                    }
                }
            }
            case RELATIVE -> {
                String string1 = this.navigateToParent(null);
                if (string1 != null) {
                    yield string1;
                } else {
                    string1 = this.navigateThroughPath(string);
                    yield string1;
                }
            }
        };
    }

    @Nullable
    private String navigateThroughPath(String string) {
        Map.Entry<String, String> entry = PathType.split(string);
        if (string.startsWith("@")) {
            entry = PathType.split((String) entry.getValue());
        }

        String string1 = null;

        while (!((String) entry.getKey()).isEmpty() || !((String) entry.getValue()).isEmpty()) {
            if (!".".equals(entry.getKey()) && !((String) entry.getKey()).isEmpty()) {
                String string2 =
                        "..".equals(entry.getKey())
                                ? this.navigateToParent(string1)
                                : this.navigateToChild((String) entry.getKey());
                if (string2 != null) {
                    return string2;
                }

                string1 = (String) entry.getKey();
                entry = PathType.split((String) entry.getValue());
            } else {
                entry = PathType.split((String) entry.getValue());
            }
        }

        return null;
    }

    @Nullable
    private String navigateToAlias(
            String string, Map<String, String> /* @Nullable */ map, AliasCycleTracker aliasCycleTracker) {
        String string1 = ((String) map.get(string)).toLowerCase(Locale.ROOT);
        PathType pathType = PathType.fromString(string1);

        return switch (pathType) {
            case UNKNOWN -> this.jumpToAlias(string1);
            case ALIASED -> {
                String string2 = aliasCycleTracker.add(string);
                if (string2 != null) {
                    yield string2;
                } else {
                    String string3 = extractAlias(string1);
                    if (map.containsKey(string3)) {
                        string2 = this.navigateToAlias(string3, map, aliasCycleTracker);
                        yield string2 != null ? string2 : this.navigateThroughPath(string1);
                    } else {
                        HashMap<String, String> hashMap = new HashMap<>();
                        string2 = this.navigateToAndPopulateConfig(string3, hashMap);
                        yield string2 != null
                                ? string2
                                : (hashMap.containsKey(string3)
                                        ? this.navigateToAlias(string3, hashMap, aliasCycleTracker)
                                        : "@" + string3 + " is not a valid alias");
                    }
                }
            }
            case RELATIVE -> this.navigateThroughPath(string1);
        };
    }

    @Nullable
    private String navigateToAndPopulateConfig(String string, Map<String, String> /* @Nullable */ map) {
        while (!map.containsKey(string)) {
            RequireResolver.Result result = this.lrc.toParent(this.state);
            if (result == RequireResolver.Result.AMBIGUOUS) {
                return "could not navigate up the ancestry chain during search for alias \""
                        + string
                        + "\" (ambiguous)";
            }

            if (result != RequireResolver.Result.NOT_FOUND) {
                RequireResolver.Result result1 = this.lrc.getConfigStatus(this.state);
                if (result1 == RequireResolver.Result.NOT_FOUND) {
                    continue;
                }

                if (result1 == RequireResolver.Result.AMBIGUOUS) {
                    return "could not resolve alias \""
                            + string
                            + "\" (ambiguous configuration file)";
                }

                String string1 = this.lrc.resolveAlias(this.state, string);
                if (string1 != null) {
                    map.put(string, string1);
                }
            }
            break;
        }

        return null;
    }

    @Nullable
    private String resetToRequirer() {
        RequireResolver.Result result = this.lrc.reset(this.state, this.requirerChunkName);
        if (result == RequireResolver.Result.PRESENT) {
            return null;
        }

        String string = "could not reset to requiring context";
        if (result == RequireResolver.Result.AMBIGUOUS) {
            string = string + " (ambiguous)";
        }

        return string;
    }

    @Nullable
    private String jumpToAlias(String string) {
        RequireResolver.Result result = this.lrc.jumpToAlias(this.state, string);
        if (result == RequireResolver.Result.PRESENT) {
            return null;
        }

        String string1 = "could not jump to alias \"" + string + "\"";
        if (result == RequireResolver.Result.AMBIGUOUS) {
            string1 = string1 + " (ambiguous)";
        }

        return string1;
    }

    @Nullable
    private String navigateToParent(@Nullable String string) {
        RequireResolver.Result result = this.lrc.toParent(this.state);
        if (result == RequireResolver.Result.PRESENT) {
            return null;
        }

        String string1 =
                string != null
                        ? "could not get parent of component \"" + string + "\""
                        : "could not get parent of requiring context";
        if (result == RequireResolver.Result.AMBIGUOUS) {
            string1 = string1 + " (ambiguous)";
        }

        return string1;
    }

    @Nullable
    private String navigateToChild(String string) {
        RequireResolver.Result result = this.lrc.toChild(this.state, string);
        if (result == RequireResolver.Result.PRESENT) {
            return null;
        }

        String string1 = "could not resolve child component \"" + string + "\"";
        if (result == RequireResolver.Result.AMBIGUOUS) {
            string1 = string1 + " (ambiguous)";
        }

        return string1;
    }

    private static String extractAlias(String string) {
        byte b = 1;
        int i = string.indexOf(47);
        if (i != -1) {
            i -= b;
        }

        if (i == -1) {
            i = string.length() - b;
        }

        return string.substring(b, b + i);
    }

    public sealed interface Status
            permits Navigator.Status.Success, Navigator.Status.ErrorReported {
        record ErrorReported(String error) implements Navigator.Status {}

        record Success() implements Navigator.Status {}
    }
}
