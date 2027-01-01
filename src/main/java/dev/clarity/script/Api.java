package dev.clarity.script;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.ToIntFunction;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import dev.clarity.Clarity;
import need.clarity.lib.luau.LuaError;
import need.clarity.lib.luau.LuaFunc;
import need.clarity.lib.luau.LuaState;
import need.clarity.lib.luau.Sandbox;

public final class Api {
    static final Map<String, String> LIBS = new LinkedHashMap<>();
    static final Map<String, List<Api.Entry>> FNS = new LinkedHashMap<>();
    static final Map<String, Api.Event> EVENTS = new LinkedHashMap<>();
    private static final Map<Api.Entry, LuaFunc> STUBS = new HashMap<>();
    private static final Map<Types.Fn, LuaFunc> METHODS = new IdentityHashMap<>();
    private static LuaFunc index;
    private static LuaFunc newIndex;
    private static LuaFunc text;
    private static LuaFunc equal;
    private static LuaFunc print;
    private static LuaFunc warn;
    private static boolean ready;
    private static final Pattern EVENT = Pattern.compile("\\bon\\(\\s*[\"'](\\w*)$");
    private static final Pattern MEMBER = Pattern.compile("([A-Za-z_]\\w*|[)\\]])([.:])(\\w*)$");
    private static final Pattern NAME = Pattern.compile("(?:^|[^\\w.:\"'])([A-Za-z_]\\w+)$");

    private Api() {}

    static void lib(String string, String string1) {
        LIBS.put(string, string1);
        FNS.put(string, new ArrayList<>());
    }

    static void fn(String string, String string1, String string2, Api.Fn fn) {
        fn(string, string1, string2, null, fn);
    }

    static void fn(String string, String string1, String string2, Perm perm, Api.Fn fn) {
        ((List) FNS.get(string)).add(new Api.Entry(string, string1, string2, perm, fn, false));
    }

    static void event(String string, String string1, String string2, Perm perm) {
        EVENTS.put(string, new Api.Event(string, string1, string2, perm));
    }

    static synchronized void prepare() {
        if (!ready) {
            LibCore.register();
            LibGame.register();
            LibDraw.register();
            LibGfx.register();
            LibAct.register();
            LibNet.register();

            for (var list : FNS.values()) {
                for (var entry : (Iterable<Api.Entry>) list) {
                    Map<Api.Entry, LuaFunc> map1 = STUBS;
                    String string5 = entry.lib;
                    String string1 = String.valueOf(entry.name());
                    String string = String.valueOf(string5);
                    map1.put(
                            entry,
                            wrap(
                                    string + "." + string1,
                                    luaState -> {
                                        if (entry.perm != null) {
                                            Script.current().need(entry.perm);
                                        }

                                        return entry.run.call(new Args(luaState, 1));
                                    }));
                }
            }

            for (Types.Type type : Types.ALL.values()) {
                for (Types.Fn fn : type.fns.values()) {
                    Map<Types.Fn, LuaFunc> map = METHODS;
                    String string4 = type.name;
                    String string3 = String.valueOf(fn.name());
                    String string2 = String.valueOf(string4);
                    map.put(
                            fn,
                            wrap(
                                    string2 + ":" + string3,
                                    luaState -> {
                                        Object object = luaState.toUserData(1);
                                        if (object != null && object.getClass() == type.java) {
                                            if (fn.perm() != null) {
                                                Script.current().need(fn.perm());
                                            }

                                            return fn.run().call(object, new Args(luaState, 2));
                                        } else {
                                            String string6 = String.valueOf(fn.name());
                                            throw new LuaError("Call this with a colon, like thing:" + string6 + "()");
                                        }
                                    }));
                }
            }

            index =
                    wrap(
                            "index",
                            luaState -> {
                                Object object = luaState.toUserData(1);
                                Types.Type type1 =
                                        object == null
                                                ? null
                                                : (Types.Type) Types.ALL.get(object.getClass());
                                if (type1 == null) {
                                    throw new LuaError("This cannot be indexed");
                                } else {
                                    String string6 =
                                            luaState.isString(2) ? luaState.toString(2) : null;
                                    Types.Prop prop =
                                            string6 == null
                                                    ? null
                                                    : (Types.Prop) type1.props.get(string6);
                                    if (prop != null) {
                                        Lua.push(luaState, prop.get().apply(object));
                                        return 1;
                                    } else if (string6 != null && type1.fns.containsKey(string6)) {
                                        String string7 = String.valueOf(type1.name);
                                        luaState.getMetaTable("clarity." + string7);
                                        luaState.rawGetField(-1, "methods");
                                        luaState.rawGetField(-1, string6);
                                        return 1;
                                    } else {
                                        String string11 = type1.name;
                                        String string10 = String.valueOf(near(string6, type1));
                                        String string9 = String.valueOf(string6);
                                        String string8 = String.valueOf(string11);
                                        throw new LuaError(
                                                string8 + " has no " + string9 + string10);
                                    }
                                }
                            });
            newIndex =
                    wrap(
                            "newindex",
                            luaState -> {
                                Object object = luaState.toUserData(1);
                                Types.Type type1 =
                                        object == null
                                                ? null
                                                : (Types.Type) Types.ALL.get(object.getClass());
                                String string6 = luaState.isString(2) ? luaState.toString(2) : null;
                                Types.Prop prop =
                                        type1 != null && string6 != null
                                                ? (Types.Prop) type1.props.get(string6)
                                                : null;
                                if (prop != null && prop.set() != null) {
                                    prop.set().set(object, new Args(luaState, 3));
                                    return 0;
                                } else {
                                    String string9 = type1 == null ? "This" : type1.name;
                                    String string8 = String.valueOf(string6);
                                    String string7 = String.valueOf(string9);
                                    throw new LuaError(string7 + "." + string8 + " cannot be changed");
                                }
                            });
            text =
                    wrap(
                            "tostring",
                            luaState -> {
                                luaState.pushString(String.valueOf(luaState.toUserData(1)));
                                return 1;
                            });
            equal =
                    wrap(
                            "eq",
                            luaState -> {
                                Object object = luaState.toUserData(1);
                                luaState.pushBoolean(
                                        object != null && object.equals(luaState.toUserData(2)));
                                return 1;
                            });
            print =
                    wrap(
                            "print",
                            luaState -> {
                                Script.current().log(Script.Level.INFO, join(luaState));
                                return 0;
                            });
            warn =
                    wrap(
                            "warn",
                            luaState -> {
                                Script.current().log(Script.Level.WARN, join(luaState));
                                return 0;
                            });
            ready = true;
        }
    }

    private static String near(String string, Types.Type type) {
        if (string == null) {
            return "";
        }

        for (String string1 : type.props.keySet()) {
            if (string1.equalsIgnoreCase(string)) {
                String string2 = String.valueOf(string1);
                return ". Did you mean " + string2 + "?";
            }
        }

        for (String string4 : type.fns.keySet()) {
            if (string4.equalsIgnoreCase(string)) {
                String string3 = String.valueOf(string4);
                return ". Did you mean " + string3 + "?";
            }
        }

        return "";
    }

    private static String join(LuaState luaState) {
        StringBuilder stringBuilder = new StringBuilder();
        int i = luaState.top();

        for (int j = 1; j <= i && stringBuilder.length() < 4000; j++) {
            if (j > 1) {
                stringBuilder.append(' ');
            }

            stringBuilder.append(
                    luaState.isTable(j)
                            ? Lua.json(Lua.read(luaState, j)).toString()
                            : luaState.toStringRepr(j));
        }

        return stringBuilder.toString();
    }

    private static LuaFunc wrap(String string, ToIntFunction<LuaState> toIntFunction) {
        return Sandbox.function(
                luaState -> {
                    try {
                        return toIntFunction.applyAsInt(luaState);
                    } catch (LuaError luaError) {
                        throw luaError;
                    } catch (Throwable throwable) {
                        Clarity.LOGGER.debug("[Clarity] {} failed in a script", string, throwable);
                        String string3 =
                                String.valueOf(
                                        throwable.getMessage() == null
                                                ? throwable.getClass().getSimpleName()
                                                : throwable.getMessage());
                        String string2 = String.valueOf(string);
                        throw new LuaError(string2 + " failed: " + string3);
                    }
                },
                string);
    }

    static void install(Script script, LuaState luaState) {
        prepare();
        luaState.openLibs();

        for (String string :
                new String[] {"newproxy", "getfenv", "setfenv", "loadstring", "collectgarbage", "require"}) {
            luaState.pushNil();
            luaState.setGlobal(string);
        }

        luaState.pushFunction(print);
        luaState.setGlobal("print");
        luaState.pushFunction(warn);
        luaState.setGlobal("warn");

        for (Types.Type type : Types.ALL.values()) {
            String string1 = String.valueOf(type.name);
            luaState.newMetaTable("clarity." + string1);
            luaState.pushFunction(index);
            luaState.rawSetField(-2, "__index");
            luaState.pushFunction(newIndex);
            luaState.rawSetField(-2, "__newindex");
            luaState.pushFunction(text);
            luaState.rawSetField(-2, "__tostring");
            luaState.pushFunction(equal);
            luaState.rawSetField(-2, "__eq");
            luaState.pushString(type.name);
            luaState.rawSetField(-2, "__type");
            luaState.pushString("locked");
            luaState.rawSetField(-2, "__metatable");
            luaState.newTable();

            for (Types.Fn fn : type.fns.values()) {
                luaState.pushFunction((LuaFunc) METHODS.get(fn));
                luaState.rawSetField(-2, fn.name());
            }

            luaState.setReadOnly(-1, true);
            luaState.rawSetField(-2, "methods");
            luaState.setReadOnly(-1, true);
            luaState.pop(1);
        }

        for (var entry : FNS.entrySet()) {
            luaState.newTable();

            for (Api.Entry entry1 : entry.getValue()) {
                luaState.pushFunction((LuaFunc) STUBS.get(entry1));
                luaState.rawSetField(-2, entry1.name());
            }

            luaState.setGlobal((String) entry.getKey());
        }

        luaState.sandbox();
    }

    private static String ret(String string) {
        String string2;
        if (!string.contains("):") && !string.contains("->")) {
            String string1 = String.valueOf(string);
            string2 = string1 + ": ()";
        } else {
            string2 = string;
        }

        return string2;
    }

    public static String reference(String string) {
        prepare();
        String string1 = string == null ? "" : string.trim().toLowerCase(Locale.ROOT);
        StringBuilder stringBuilder = new StringBuilder();

        for (var entry : FNS.entrySet()) {
            StringBuilder stringBuilder1 = new StringBuilder();

            for (Api.Entry entry1 : entry.getValue()) {
                if (hit(string1, (String) entry.getKey(), entry1.sig, entry1.doc)) {
                    String string14 = (String) entry.getKey();
                    String string3 = String.valueOf(entry1.sig);
                    String string2 = String.valueOf(string14);
                    line(stringBuilder1, string2 + "." + string3, entry1.doc, entry1.perm);
                }
            }

            if (!stringBuilder1.isEmpty()) {
                stringBuilder
                        .append("## ")
                        .append((String) entry.getKey())
                        .append("\n")
                        .append((String) LIBS.get(entry.getKey()))
                        .append("\n")
                        .append(stringBuilder1)
                        .append("\n");
            }
        }

        for (Types.Type type : Types.ALL.values()) {
            StringBuilder stringBuilder4 = new StringBuilder();

            for (Types.Prop prop : type.props.values()) {
                if (hit(string1, type.name, prop.name(), prop.doc())) {
                    String string11 = prop.name();
                    String string6 = String.valueOf(prop.set() == null ? "" : " (can be changed)");
                    String string5 = String.valueOf(prop.type());
                    String string4 = String.valueOf(string11);
                    line(
                            stringBuilder4,
                            "." + string4 + ": " + string5 + string6,
                            prop.doc(),
                            null);
                }
            }

            for (Types.Fn fn : type.fns.values()) {
                if (hit(string1, type.name, fn.sig(), fn.doc())) {
                    String string7 = String.valueOf(fn.sig());
                    line(stringBuilder4, ":" + string7, fn.doc(), fn.perm());
                }
            }

            if (!stringBuilder4.isEmpty()) {
                stringBuilder
                        .append("## ")
                        .append(type.name)
                        .append("\n")
                        .append(type.doc)
                        .append("\n")
                        .append(stringBuilder4)
                        .append("\n");
            }
        }

        StringBuilder stringBuilder2 = new StringBuilder();

        for (Api.Event event : EVENTS.values()) {
            if (hit(string1, "events", event.name, event.doc)) {
                String string12 = event.name;
                String string9 = String.valueOf(event.args);
                String string8 = String.valueOf(string12);
                line(
                        stringBuilder2,
                        "\"" + string8 + "\" function(" + string9 + ")",
                        event.doc,
                        event.perm);
            }
        }

        if (!stringBuilder2.isEmpty()) {
            stringBuilder.append("## events\nUse these with module:on(event, fn) or clarity.on(event, fn). A module's handlers only run while the module is on.\n").append(stringBuilder2).append("\n");
        }

        StringBuilder stringBuilder3 = new StringBuilder();

        for (Perm perm : Perm.values()) {
            if (hit(string1, "permissions", perm.id, perm.title)) {
                stringBuilder3
                        .append("- `--@permission ")
                        .append(perm.id)
                        .append("` ")
                        .append(perm.title)
                        .append(". ")
                        .append(perm.detail)
                        .append("\n");
            }
        }

        if (!stringBuilder3.isEmpty()) {
            stringBuilder.append("## permissions\nPut these at the top of the script. The user has to allow them in the game.\n").append(stringBuilder3);
        }

        String string13;
        if (stringBuilder.isEmpty()) {
            String string10 = String.valueOf(string);
            string13 = "Nothing in the API matches \"" + string10 + "\".";
        } else {
            string13 = stringBuilder.toString();
        }

        return string13;
    }

    private static boolean hit(String string, String... strings) {
        if (string.isEmpty()) {
            return true;
        }

        for (String string1 : strings) {
            if (string1.toLowerCase(Locale.ROOT).contains(string)) {
                return true;
            }
        }

        return false;
    }

    private static void line(
            StringBuilder stringBuilder, String string, String string1, Perm perm) {
        stringBuilder.append("- `").append(string).append("` ").append(string1);
        if (perm != null) {
            stringBuilder.append(" Needs the ").append(perm.id).append(" permission.");
        }

        stringBuilder.append("\n");
    }

    public static Set<String> words() {
        prepare();
        return LIBS.keySet();
    }

    public static List<Api.Hint> hints(String string) {
        prepare();
        ArrayList<Api.Hint> arrayList = new ArrayList<>();
        if (string.contains("--")) {
            return arrayList;
        }

        Matcher matcher = EVENT.matcher(string);
        if (matcher.find()) {
            for (Api.Event event : EVENTS.values()) {
                String string11 = matcher.group(1);
                String string9 = event.name;
                String string10 = event.name;
                String string2 = String.valueOf(event.args);
                String string1 = String.valueOf(string10);
                hint(
                        arrayList,
                        string11,
                        string9,
                        string1 + "(" + string2 + ")",
                        event.doc);
            }

            return arrayList;
        } else {
            matcher = MEMBER.matcher(string);
            if (matcher.find()) {
                String string7 = matcher.group(1);
                String string8 = matcher.group(3);
                List<Api.Entry> list = matcher.group(2).equals(".") ? (List) FNS.get(string7) : null;
                if (list != null) {
                    for (var entry1 : (Iterable<Api.Entry>) list) {
                        hint(arrayList, string8, entry1.name(), entry1.sig, entry1.doc);
                    }

                    return arrayList;
                } else if (!LIBS.containsKey(string7) && !string7.matches("math|string|table|os|bit32|buffer|utf8|coroutine|vector|debug")) {
                    if (matcher.group(2).equals(":")) {
                        for (Types.Type type : Types.ALL.values()) {
                            for (Types.Fn fn : type.fns.values()) {
                                hint(arrayList, string8, fn.name(), fn.sig(), fn.doc());
                            }
                        }
                    } else if (!string8.isEmpty()) {
                        for (Types.Type type1 : Types.ALL.values()) {
                            for (Types.Prop prop : type1.props.values()) {
                                String string12 = prop.name();
                                String string4 = String.valueOf(prop.type());
                                String string3 = String.valueOf(prop.name());
                                String string13 = string3 + ": " + string4;
                                String string14 = type1.name;
                                String string6 = String.valueOf(prop.doc());
                                String string5 = String.valueOf(string14);
                                hint(
                                        arrayList,
                                        string8,
                                        string12,
                                        string13,
                                        string5 + ". " + string6);
                            }
                        }
                    }

                    return arrayList;
                } else {
                    return arrayList;
                }
            } else {
                matcher = NAME.matcher(string);
                if (matcher.find()) {
                    for (var entry : LIBS.entrySet()) {
                        hint(
                                arrayList,
                                matcher.group(1),
                                (String) entry.getKey(),
                                (String) entry.getKey(),
                                (String) entry.getValue());
                    }
                }

                return arrayList;
            }
        }
    }

    private static void hint(
            List<Api.Hint> list, String string, String string1, String string2, String string3) {
        if (string1.toLowerCase(Locale.ROOT).startsWith(string.toLowerCase(Locale.ROOT))
                && !string1.equals(string)) {
            for (Api.Hint hint : (Iterable<Api.Hint>) list) {
                if (hint.insert.equals(string1)) {
                    return;
                }
            }

            list.add(new Api.Hint(string1, string2, string3, string.length()));
        }
    }

    public static Map<String, String> groups() {
        prepare();
        LinkedHashMap<String, String> linkedHashMap = new LinkedHashMap<>(LIBS);

        for (Types.Type type : Types.ALL.values()) {
            linkedHashMap.put(type.name, type.doc);
        }

        linkedHashMap.put("events", "Use these with module:on(event, fn) or clarity.on(event, fn). A module's handlers only run while the module is on.");
        linkedHashMap.put("permissions", "Put these at the top of your script. People have to allow them before it runs.");
        return linkedHashMap;
    }

    public static List<Api.Doc> docs() {
        prepare();
        ArrayList<Api.Doc> arrayList = new ArrayList<>();

        for (var list : FNS.values()) {
            for (var entry : (Iterable<Api.Entry>) list) {
                String string19 = entry.lib;
                String string20 = entry.lib;
                String string1 = String.valueOf(entry.sig);
                String string = String.valueOf(string20);
                arrayList.add(
                        new Api.Doc(string19, string + "." + string1, entry.doc, entry.perm));
            }
        }

        for (Types.Type type : Types.ALL.values()) {
            for (Types.Prop prop : type.props.values()) {
                String string12 = type.name;
                String string3 = String.valueOf(prop.type());
                String string2 = String.valueOf(prop.name());
                String string16 = "." + string2 + ": " + string3;
                String string5 = String.valueOf(prop.set() == null ? "" : " You can change it.");
                String string4 = String.valueOf(prop.doc());
                arrayList.add(new Api.Doc(string12, string16, string4 + string5, null));
            }

            for (Types.Fn fn : type.fns.values()) {
                String string13 = type.name;
                String string6 = String.valueOf(fn.sig());
                arrayList.add(new Api.Doc(string13, ":" + string6, fn.doc(), fn.perm()));
            }
        }

        for (Api.Event event : EVENTS.values()) {
            String string14 = "events";
            String string17 = event.name;
            String string8 = String.valueOf(event.args);
            String string7 = String.valueOf(string17);
            arrayList.add(
                    new Api.Doc(
                            string14,
                            "\"" + string7 + "\" (" + string8 + ")",
                            event.doc,
                            event.perm));
        }

        for (Perm perm : Perm.values()) {
            String string15 = "permissions";
            String string9 = String.valueOf(perm.id);
            String string18 = "--@permission " + string9;
            String string21 = perm.title;
            String string11 = String.valueOf(perm.detail);
            String string10 = String.valueOf(string21);
            arrayList.add(new Api.Doc(string15, string18, string10 + ". " + string11, null));
        }

        return arrayList;
    }

    public record Doc(String group, String sig, String doc, Perm perm) {}

    record Entry(String lib, String sig, String doc, Perm perm, Api.Fn run, boolean yields) {
        String name() {
            return this.sig.substring(0, this.sig.indexOf(40));
        }
    }

    record Event(String name, String args, String doc, Perm perm) {}

    interface Fn {
        int call(Args args);
    }

    public record Hint(String insert, String sig, String doc, int typed) {}
}
