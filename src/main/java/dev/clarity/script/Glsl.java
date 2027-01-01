package dev.clarity.script;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import need.clarity.lib.luau.LuaError;

final class Glsl {
    static final int MAX_SOURCE = 65536;
    static final int MAX_TOKENS = 60000;
    static final int STEPS = 1500;
    static final long MAX_COST = 300000L;
    private static final int ASSUMED = 64;
    private static final Set<String> TYPES =
            Set.of("float", "vec2", "vec3", "vec4", "int", "sampler2D");
    private static final Set<String> BANNED =
            Set.of(
                    "layout",
                    "buffer",
                    "shared",
                    "coherent",
                    "main",
                    "attribute",
                    "varying",
                    "asm",
                    "subroutine",
                    "precision");
    private static final Set<String> GL = Set.of("gl_FragCoord", "gl_FrontFacing", "gl_VertexID");
    private static final Set<String> WORDS =
            Set.of(
                    "if",
                    "while",
                    "for",
                    "switch",
                    "return",
                    "else",
                    "do",
                    "float",
                    "int",
                    "uint",
                    "bool",
                    "vec2",
                    "vec3",
                    "vec4",
                    "mat2",
                    "mat3",
                    "mat4",
                    "ivec2",
                    "ivec3",
                    "ivec4",
                    "bvec2",
                    "bvec3",
                    "bvec4",
                    "uvec2",
                    "uvec3",
                    "uvec4");
    private static final Map<String, Integer> KNOWN =
            Map.ofEntries(
                    Map.entry("vnoise2", 40),
                    Map.entry("vnoise2hq", 60),
                    Map.entry("vnoise3", 50),
                    Map.entry("fbm2_4", 200),
                    Map.entry("fbm2_5", 250),
                    Map.entry("fbm3_3", 180),
                    Map.entry("fbm3_5", 300),
                    Map.entry("starField", 600),
                    Map.entry("starLayer", 200),
                    Map.entry("starLayerBloom", 260),
                    Map.entry("texture", 10),
                    Map.entry("textureLod", 10),
                    Map.entry("scene", 12),
                    Map.entry("worldAt", 40),
                    Map.entry("distanceAt", 40),
                    Map.entry("glow", 60));
    private final Map<String, Glsl.Macro> macros = new HashMap<>();
    private final Map<String, Integer> consts = new HashMap<>();
    private final Map<String, Glsl.Fun> funs = new LinkedHashMap<>();
    private final Map<String, Glsl.Uniform> uniforms = new LinkedHashMap<>();
    private final StringBuilder out = new StringBuilder();
    private List<String> t;
    private int line = 1;
    private int made;
    private boolean outInts;
    private Glsl.Fun fun;
    private static final Pattern TOKEN = Pattern.compile("[A-Za-z_]\\w*|(?:0[xX][0-9a-fA-F]+[uU]?|(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE][+-]?\\d+)?(?:lf|LF|[uUfF])?)|<<=|>>=|\\+\\+|--|\\+=|-=|\\*=|/=|%=|&=|\\|=|\\^=|==|!=|<=|>=|&&|\\|\\||\\^\\^|<<|>>|[-+*/%<>=!&|^~?:;,.(){}\\[\\]]");
    private static final Pattern AT = Pattern.compile("(?m)\\b\\d+[:(](\\d+)(?:\\(\\d+\\))?\\)?\\s*:?\\s*(.*)$");

    private Glsl() {}

    static Glsl.Out clean(String string, String... strings) {
        if (string.length() > 65536) {
            throw new LuaError("A shader can be at most 64 KB");
        }

        Glsl glsl = new Glsl();
        glsl.t = glsl.preprocess(comments(string));
        glsl.scan();
        glsl.top();

        for (String string1 : strings) {
            if (!glsl.funs.containsKey(
                    string1.substring(0, string1.indexOf(40)).replaceAll(".*\\s", ""))) {
                String string2 = String.valueOf(string1);
                throw new LuaError("The shader needs a function like this: " + string2);
            }
        }

        double d = 0.0;

        for (Glsl.Fun funx : glsl.funs.values()) {
            d = Math.max(d, glsl.cost(funx));
        }

        if (d > 300000.0) {
            throw new LuaError("The shader does too much work for every pixel. Use fewer loop steps or less noise");
        } else {
            return new Glsl.Out(
                    glsl.out.toString(), glsl.uniforms, new HashSet<>(glsl.funs.keySet()), (long) d);
        }
    }

    private LuaError bad(String string) {
        int i = this.line;
        String string2 = String.valueOf(string);
        String string1 = String.valueOf(i);
        return new LuaError("Shader line " + string1 + ": " + string2);
    }

    private static String comments(String string) {
        StringBuilder stringBuilder = new StringBuilder(string.length());

        for (int i = 0; i < string.length(); i++) {
            char c = string.charAt(i);
            if (c == '/' && i + 1 < string.length() && string.charAt(i + 1) == '/') {
                while (i < string.length() && string.charAt(i) != '\n') {
                    i++;
                }

                stringBuilder.append('\n');
            } else if (c == '/' && i + 1 < string.length() && string.charAt(i + 1) == '*') {
                stringBuilder.append(' ');

                for (i += 2;
                        i < string.length()
                                && (string.charAt(i) != '*'
                                        || i + 1 >= string.length()
                                        || string.charAt(i + 1) != '/');
                        i++) {
                    if (string.charAt(i) == '\n') {
                        stringBuilder.append('\n');
                    }
                }

                i++;
            } else if (c != '\r') {
                stringBuilder.append(c);
            }
        }

        return stringBuilder.toString();
    }

    private List<String> tokens(String string) {
        ArrayList<String> arrayList = new ArrayList<>();
        Matcher matcher = TOKEN.matcher(string);
        int i = 0;

        while (i < string.length()) {
            char c = string.charAt(i);
            if (c != ' ' && c != '\t') {
                if (!matcher.find(i) || matcher.start() != i) {
                    String string3;
                    if (c != '\\' && c != '#') {
                        String string2 = String.valueOf(c);
                        string3 = "GLSL does not know the sign " + string2;
                    } else {
                        String string1 = String.valueOf(c);
                        string3 = "This is not allowed here: " + string1;
                    }

                    throw this.bad(string3);
                }

                arrayList.add(matcher.group());
                i = matcher.end();
            } else {
                i++;
            }
        }

        return arrayList;
    }

    private List<String> preprocess(String string) {
        ArrayList<String> arrayList = new ArrayList<>();
        ArrayList<String> arrayList1 = new ArrayList<>();
        ArrayList<boolean[]> arrayList2 = new ArrayList<>();
        String[] strings = string.split("\n", -1);

        for (int i = 0; i < strings.length; i++) {
            this.line = i + 1;
            String string1 = strings[i].strip();
            boolean bl = arrayList2.isEmpty() || ((boolean[]) arrayList2.getLast())[0];
            if (!string1.startsWith("#")) {
                if (bl) {
                    arrayList1.addAll(this.tokens(strings[i]));
                }

                arrayList1.add("\n");
            } else {
                arrayList.addAll(this.expand(arrayList1, Set.of(), 0));
                arrayList1.clear();
                arrayList1.add("\n");
                String string2 = string1.substring(1).strip();
                String string3 = string2.split("[^a-z]", 2)[0];
                String string4 = string2.substring(string3.length()).strip();
                boolean bl1 =
                        arrayList2.size() < 2
                                || ((boolean[]) arrayList2.get(arrayList2.size() - 2))[0];
                switch (string3) {
                    case "define":
                        if (bl) {
                            this.define(string4);
                        }
                        break;
                    case "undef":
                        if (bl) {
                            this.macros.remove(string4);
                        }
                        break;
                    case "ifdef", "ifndef":
                        boolean bl5 =
                                bl && this.macros.containsKey(string4) == string3.equals("ifdef");
                        arrayList2.add(new boolean[] {bl5, bl5 || !bl});
                        break;
                    case "if":
                        boolean bl4 = bl && this.test(string4);
                        arrayList2.add(new boolean[] {bl4, bl4 || !bl});
                        break;
                    case "elif":
                        this.need(arrayList2);
                        boolean[] bl3 = (boolean[]) arrayList2.getLast();
                        bl3[0] = bl1 && !bl3[1] && this.test(string4);
                        bl3[1] |= bl3[0];
                        break;
                    case "else":
                        this.need(arrayList2);
                        boolean[] bl2 = (boolean[]) arrayList2.getLast();
                        bl2[0] = bl1 && !bl2[1];
                        bl2[1] = true;
                        break;
                    case "endif":
                        this.need(arrayList2);
                        arrayList2.removeLast();
                        break;
                    case "version", "extension", "pragma":
                        String string5 = String.valueOf(string3);
                        throw this.bad("Leave out #" + string5 + ". Clarity adds what is needed");
                    default:
                        String string6 = String.valueOf(string3);
                        throw this.bad("#" + string6 + " does not work here");
                }

                if (arrayList2.size() > 32) {
                    throw this.bad("Too many #if");
                }
            }
        }

        if (!arrayList2.isEmpty()) {
            throw this.bad("An #endif is missing");
        }

        arrayList.addAll(this.expand(arrayList1, Set.of(), 0));
        this.line = 1;
        return arrayList;
    }

    private void need(List<boolean[]> list) {
        if (list.isEmpty()) {
            throw this.bad("There is no #if before this");
        }
    }

    private void define(String string) {
        Matcher matcher = Pattern.compile("([A-Za-z_]\\w*)(\\(([^)]*)\\))?(.*)").matcher(string);
        if (!matcher.matches()) {
            throw this.bad("This #define is not valid");
        }

        ArrayList<String> arrayList = null;
        if (matcher.group(2) != null) {
            arrayList = new ArrayList<>();

            for (String string1 : matcher.group(3).split(",")) {
                if (!string1.isBlank()) {
                    arrayList.add(string1.strip());
                }
            }
        }

        if (this.macros.size() > 500) {
            throw this.bad("Too many #define");
        }

        List<String> list = this.tokens(matcher.group(4));
        if (list.size() > 4000) {
            throw this.bad("This #define is too long");
        }

        this.macros.put(matcher.group(1), new Glsl.Macro(arrayList, list));
    }

    private boolean test(String string) {
        ArrayList<String> arrayList = new ArrayList<>();
        List<String> list = this.tokens(string);

        for (int i = 0; i < list.size(); i++) {
            if (!((String) list.get(i)).equals("defined")) {
                arrayList.add((String) list.get(i));
            } else {
                boolean bl = i + 1 < list.size() && ((String) list.get(i + 1)).equals("(");
                int j = i + (bl ? 2 : 1);
                if (j >= list.size()) {
                    throw this.bad("This #if is not valid");
                }

                arrayList.add(this.macros.containsKey(list.get(j)) ? "1" : "0");
                i = j + (bl ? 1 : 0);
            }
        }

        List<String> list1 = this.expand(arrayList, Set.of(), 0);
        int[] k = new int[] {0};
        long l = this.or(list1, k);
        if (k[0] != list1.size()) {
            throw this.bad("This #if is not valid");
        } else {
            return l != 0L;
        }
    }

    private long or(List<String> list, int[] i) {
        long l = this.and(list, i);

        while (is(list, i, "||")) {
            l = this.and(list, i) != 0L | l != 0L ? 1L : 0L;
        }

        return l;
    }

    private long and(List<String> list, int[] i) {
        long l = this.rel(list, i);

        while (is(list, i, "&&")) {
            l = this.rel(list, i) != 0L & l != 0L ? 1L : 0L;
        }

        return l;
    }

    private long rel(List<String> list, int[] i) {
        long l = this.sum(list, i);

        while (true) {
            while (!is(list, i, "==")) {
                if (is(list, i, "!=")) {
                    l = l != this.sum(list, i) ? 1L : 0L;
                } else if (is(list, i, "<")) {
                    l = l < this.sum(list, i) ? 1L : 0L;
                } else if (is(list, i, ">")) {
                    l = l > this.sum(list, i) ? 1L : 0L;
                } else if (is(list, i, "<=")) {
                    l = l <= this.sum(list, i) ? 1L : 0L;
                } else {
                    if (!is(list, i, ">=")) {
                        return l;
                    }

                    l = l >= this.sum(list, i) ? 1L : 0L;
                }
            }

            l = l == this.sum(list, i) ? 1L : 0L;
        }
    }

    private long sum(List<String> list, int[] i) {
        long l = this.unit(list, i);

        while (true) {
            while (!is(list, i, "+")) {
                if (is(list, i, "-")) {
                    l -= this.unit(list, i);
                } else {
                    if (!is(list, i, "*")) {
                        return l;
                    }

                    l *= this.unit(list, i);
                }
            }

            l += this.unit(list, i);
        }
    }

    private long unit(List<String> list, int[] i) {
        if (is(list, i, "!")) {
            return this.unit(list, i) == 0L ? 1L : 0L;
        }

        if (is(list, i, "-")) {
            return -this.unit(list, i);
        }

        if (is(list, i, "(")) {
            long l = this.or(list, i);
            if (!is(list, i, ")")) {
                throw this.bad("This #if is not valid");
            } else {
                return l;
            }
        } else {
            if (i[0] >= list.size()) {
                throw this.bad("This #if is not valid");
            }

            String string = (String) list.get((int) (i[0]++));
            if (!Character.isLetter(string.charAt(0)) && string.charAt(0) != '_') {
                try {
                    return Long.decode(string.replaceAll("[uU]$", ""));
                } catch (NumberFormatException numberFormatException) {
                    throw this.bad("This #if is not valid");
                }
            } else {
                return 0L;
            }
        }
    }

    private static boolean is(List<String> list, int[] i, String string) {
        if (i[0] < list.size() && ((String) list.get(i[0])).equals(string)) {
            i[0]++;
            return true;
        } else {
            return false;
        }
    }

    private List<String> expand(List<String> list, Set<String> set, int i) {
        if (i > 40) {
            throw this.bad("The #define lines are nested too deeply");
        }

        ArrayList<String> arrayList = new ArrayList<>(list.size());

        for (int j = 0; j < list.size(); j++) {
            String string = (String) list.get(j);
            Glsl.Macro macro = set.contains(string) ? null : (Glsl.Macro) this.macros.get(string);
            if (macro == null) {
                this.add(arrayList, string);
            } else {
                List<String> list1 = macro.body;
                if (macro.params != null) {
                    int k = j + 1;

                    while (k < list.size() && ((String) list.get(k)).equals("\n")) {
                        k++;
                    }

                    if (k >= list.size() || !((String) list.get(k)).equals("(")) {
                        this.add(arrayList, string);
                        continue;
                    }

                    ArrayList<List> arrayList1 = new ArrayList<>();
                    ArrayList<String> arrayList2 = new ArrayList<>();
                    int l = 1;
                    int m = 0;
                    k++;

                    for (; k < list.size(); k++) {
                        String string1 = (String) list.get(k);
                        if (string1.equals("\n")) {
                            m++;
                        } else {
                            if (string1.equals("(")
                                    || string1.equals("[")
                                    || string1.equals("{")) {
                                l++;
                            }

                            if (string1.equals(")")
                                    || string1.equals("]")
                                    || string1.equals("}")) {
                                if (--l == 0) {
                                    break;
                                }
                            }

                            if (l == 1 && string1.equals(",")) {
                                arrayList1.add(arrayList2);
                                arrayList2 = new ArrayList<>();
                            } else {
                                arrayList2.add(string1);
                            }
                        }
                    }

                    if (l != 0) {
                        String string3 = String.valueOf(string);
                        throw this.bad("A ) is missing after " + string3);
                    }

                    if (!arrayList2.isEmpty() || !arrayList1.isEmpty() || !macro.params.isEmpty()) {
                        arrayList1.add(arrayList2);
                    }

                    if (arrayList1.size() != macro.params.size()) {
                        String string5 = String.valueOf(macro.params.size());
                        String string4 = String.valueOf(string);
                        throw this.bad(string4 + " needs " + string5 + " values");
                    }

                    ArrayList<List<String>> arrayList3 = new ArrayList<>();

                    for (List<String> list2 : (Iterable<List>) arrayList1) {
                        arrayList3.add(this.expand(list2, set, i + 1));
                    }

                    list1 = new ArrayList<>();

                    for (String string6 : macro.body) {
                        int n = macro.params.indexOf(string6);
                        if (n < 0) {
                            list1.add(string6);
                        } else {
                            for (String string2 : arrayList3.get(n)) {
                                this.add(list1, string2);
                            }
                        }
                    }

                    for (int o = 0; o < m; o++) {
                        list1.add("\n");
                    }

                    j = k;
                }

                HashSet<String> hashSet = new HashSet<>(set);
                hashSet.add(string);
                arrayList.addAll(this.expand(list1, hashSet, i + 1));
            }
        }

        return arrayList;
    }

    private void add(List<String> list, String string) {
        if (!string.equals("\n") && ++this.made > 240000) {
            throw new LuaError("The shader is too long after its #define lines are filled in");
        }

        list.add(string);
    }

    private void scan() {
        if (this.t.size() > 60000) {
            throw new LuaError("The shader is too long");
        }

        int i = 1;

        for (int j = 0; j < this.t.size(); j++) {
            String string = (String) this.t.get(j);
            if (string.equals("\n")) {
                i++;
            } else {
                this.line = i;
                if (BANNED.contains(string)) {
                    String string3;
                    if (string.equals("main")) {
                        string3 = "Leave out main(). Clarity calls your function for you";
                    } else {
                        String string1 = String.valueOf(string);
                        string3 = string1 + " does not work here";
                    }

                    throw this.bad(string3);
                }

                if (string.startsWith("gl_") && !GL.contains(string)) {
                    String string2 = String.valueOf(string);
                    throw this.bad(string2 + " does not work here");
                }

                if (string.startsWith("cl_")) {
                    throw this.bad("Names cannot start with cl_");
                }

                if ((string.equals("inout") || string.equals("out"))
                        && this.skip(j + 1) < this.t.size()
                        && ((String) this.t.get(this.skip(j + 1))).equals("int")) {
                    this.outInts = true;
                }

                if (string.equals("const")) {
                    int k = this.skip(j + 1);
                    int l = this.skip(k + 1);
                    int m = this.skip(l + 1);
                    int n = this.skip(m + 1);
                    int o = this.skip(n + 1);
                    if (o < this.t.size()
                            && ((String) this.t.get(k)).equals("int")
                            && ((String) this.t.get(m)).equals("=")
                            && ((String) this.t.get(n)).matches("\\d{1,6}")
                            && ((String) this.t.get(o)).equals(";")) {
                        this.consts.put(
                                (String) this.t.get(l), Integer.parseInt((String) this.t.get(n)));
                    }
                }
            }
        }

        this.line = 1;
    }

    private int skip(int i) {
        while (i < this.t.size() && ((String) this.t.get(i)).equals("\n")) {
            i++;
        }

        return i;
    }

    private void emit(String string) {
        if (string.equals("\n")) {
            this.out.append('\n');
            this.line++;
        } else {
            this.out.append(string).append(' ');
        }
    }

    private int put(int i, double d) {
        String string = (String) this.t.get(i);
        this.emit(string);
        if (this.fun != null && !string.equals("\n")) {
            this.fun.cost += d;
            int j = this.skip(i + 1);
            if (j < this.t.size()
                    && ((String) this.t.get(j)).equals("(")
                    && !WORDS.contains(string)
                    && (Character.isLetter(string.charAt(0)) || string.charAt(0) == '_')) {
                this.fun.calls.merge(string, d, Double::sum);
            }
        }

        return i + 1;
    }

    private int blank(int i) {
        while (i < this.t.size() && ((String) this.t.get(i)).equals("\n")) {
            i = this.put(i, 0.0);
        }

        return i;
    }

    private String at(int i) {
        if (i >= this.t.size()) {
            throw this.bad("The shader ends too early. A } or ; may be missing");
        } else {
            return (String) this.t.get(i);
        }
    }

    private void top() {
        int i = 0;

        while ((i = this.blank(i)) < this.t.size()) {
            String string = (String) this.t.get(i);
            if (string.equals("in")
                    || string.equals("out")
                    || string.equals("inout")
                    || string.equals("flat")
                    || string.equals("smooth")) {
                String string3 = String.valueOf(string);
                throw this.bad(string3 + " only works for the values of a function");
            }

            if (string.equals("uniform")) {
                i = this.uniform(i);
            } else {
                int j = i;
                int k = 0;
                String string1 = null;

                label131:
                while (true) {
                    String string2 = this.at(j);
                    if (string2.equals("(")) {
                        if (k++ == 0 && string1 == null && j > i) {
                            int l = j - 1;

                            while (((String) this.t.get(l)).equals("\n")) {
                                l--;
                            }

                            string1 = (String) this.t.get(l);
                        }
                    } else if (string2.equals(")")) {
                        k--;
                    } else {
                        if (k == 0 && (string2.equals(";") || string2.equals("{"))) {
                            break;
                        }

                        if (k == 0 && string2.equals("=")) {
                            string1 = null;

                            while (true) {
                                if (this.at(j).equals(";")) {
                                    break label131;
                                }

                                j++;
                            }
                        }

                        if (k == 0 && string2.equals("}")) {
                            throw this.bad("There is a } too many");
                        }
                    }

                    j++;
                }

                if (((String) this.t.get(j)).equals("{")
                        && string1 != null
                        && !string.equals("struct")
                        && !string.equals("const")) {
                    if (KNOWN.containsKey(string1)) {
                        String string4 = String.valueOf(string1);
                        throw this.bad("Clarity already has a function called " + string4 + ". Use another name");
                    }

                    this.fun = this.funs.computeIfAbsent(string1, Glsl.Fun::new);
                    this.fun.bodies++;

                    while (i < j) {
                        String string5 = (String) this.t.get(i);
                        this.emit(string5);
                        i++;
                    }

                    i = this.block(i, 1.0);
                    this.fun = null;
                } else {
                    if (((String) this.t.get(j)).equals("{")) {
                        while (!this.at(j).equals("}")) {
                            j++;
                        }

                        while (!this.at(j).equals(";")) {
                            j++;
                        }
                    }

                    while (i <= j) {
                        i = this.put(i, 0.0);
                    }
                }
            }
        }

        if (this.uniforms.size() > 64) {
            throw new LuaError("A shader can have at most 64 uniforms");
        }
    }

    private int uniform(int i) {
        this.emit((String) this.t.get(i));
        i = this.blank(i + 1);
        String string = this.at(i);
        if (!TYPES.contains(string)) {
            String string2 = String.valueOf(String.join(", ", new TreeSet<>(TYPES)));
            throw this.bad("A uniform can be " + string2);
        }

        i = this.put(i, 0.0);

        boolean bl;
        do {
            i = this.blank(i);
            String string1 = this.at(i);
            if (!string1.matches("[A-Za-z]\\w*") || string1.length() > 40) {
                throw this.bad("The uniform needs a name");
            }

            if (this.uniforms.putIfAbsent(string1, new Glsl.Uniform(string, string1)) != null) {
                String string3 = String.valueOf(string1);
                throw this.bad("There are two uniforms called " + string3);
            }

            i = this.blank(this.put(i, 0.0));
            if (this.at(i).equals("[")) {
                throw this.bad("Uniforms cannot be lists");
            }

            for (int j = 0;
                    j != 0 || !this.at(i).equals(",") && !this.at(i).equals(";");
                    i = this.put(i, 0.0)) {
                if (this.at(i).equals("(")) {
                    j++;
                }

                if (this.at(i).equals(")")) {
                    j--;
                }
            }

            bl = this.at(i).equals(";");
            i = this.put(i, 0.0);
        } while (!bl);

        return i;
    }

    private int block(int i, double d) {
        i = this.put(i, 0.0);

        while (!this.at(i = this.blank(i)).equals("}")) {
            i = this.statement(i, d);
        }

        return this.put(i, 0.0);
    }

    private int close(int i) {
        int j = 0;
        int k = i;

        while (true) {
            String string = this.at(k);
            if (string.equals("(")) {
                j++;
            } else if (string.equals(")")) {
                if (--j == 0) {
                    return k;
                }
            }

            k++;
        }
    }

    private int statement(int i, double d) {
        if (d > 1.0E12) {
            throw this.bad("The loops are nested too deeply");
        }

        i = this.blank(i);
        switch (this.at(i)) {
            case "{":
                return this.block(i, d);
            case "if", "switch":
                i = this.blank(this.put(i, d));
                if (!this.at(i).equals("(")) {
                    throw this.bad("A ( is missing");
                }

                int k = this.close(i);

                while (i <= k) {
                    i = this.put(i, d);
                }

                i = this.statement(i, d);
                k = this.skip(i);
                if (k < this.t.size() && ((String) this.t.get(k)).equals("else")) {
                    i = this.blank(i);
                    i = this.put(i, 0.0);
                    i = this.statement(i, d);
                }

                return i;
            case "while":
                i = this.blank(this.put(i, d));
                if (!this.at(i).equals("(")) {
                    throw this.bad("A ( is missing");
                }

                return this.statement(this.guard(i, this.close(i), d * 64.0), d * 64.0);
            case "do":
                i = this.put(i, 0.0);
                i = this.blank(this.statement(i, d * 64.0));
                if (!this.at(i).equals("while")) {
                    throw this.bad("while is missing after do");
                } else {
                    i = this.blank(this.put(i, 0.0));
                    if (!this.at(i).equals("(")) {
                        throw this.bad("A ( is missing");
                    } else {
                        i = this.blank(this.guard(i, this.close(i), d * 64.0));
                        if (!this.at(i).equals(";")) {
                            throw this.bad("A ; is missing");
                        }

                        return this.put(i, 0.0);
                    }
                }
            case "for":
                return this.loop(i, d);
            default:
                int j = 0;

                String string;
                do {
                    string = this.at(i);
                    if (string.equals("(")
                            || string.equals("[")
                            || string.equals("{")) {
                        j++;
                    }

                    if (string.equals(")")
                            || string.equals("]")
                            || string.equals("}")) {
                        if (--j < 0) {
                            String string1 = String.valueOf(string);
                            throw this.bad("There may be a ; missing before " + string1);
                        }
                    }

                    i = this.put(i, d);
                } while (j != 0 || !string.equals(";") && !string.equals(":"));

                return i;
        }
    }

    private int guard(int i, int j, double d) {
        this.emit("(");
        this.emit("(");
        int k = i + 1;
        if (this.skip(k) >= j) {
            throw this.bad("The condition is missing");
        }

        while (k < j) {
            k = this.put(k, d);
        }

        this.out.append(") && cl_step() ) ");
        return j + 1;
    }

    private int loop(int i, double d) {
        i = this.blank(this.put(i, 0.0));
        if (!this.at(i).equals("(")) {
            throw this.bad("A ( is missing");
        }

        int j = this.close(i);
        int k = i + 1;

        while (!this.at(k).equals(";")) {
            k++;
        }

        int l = k + 1;

        for (int m = 0; m > 0 || !this.at(l).equals(";"); l++) {
            if (this.at(l).equals("(")) {
                m++;
            }

            if (this.at(l).equals(")")) {
                m--;
            }
        }

        if (l >= j) {
            throw this.bad("A for loop needs two ; signs");
        }

        int n = this.trips(i + 1, k, l, j);
        double e = d * (n > 0 ? n : 64);

        while (i <= k) {
            i = this.put(i, d);
        }

        if (n > 0) {
            while (i < l) {
                i = this.put(i, e);
            }
        } else {
            boolean bl = this.skip(i) >= l;
            if (!bl) {
                this.emit("(");
            }

            while (i < l) {
                i = this.put(i, e);
            }

            this.out.append(bl ? "cl_step() " : ") && cl_step() ");
        }

        while (i <= j) {
            i = this.put(i, e);
        }

        return this.statement(i, e);
    }

    private Integer number(String string) {
        return string.matches("\\d{1,6}")
                ? Integer.parseInt(string)
                : (Integer) this.consts.get(string);
    }

    private int trips(int i, int j, int k, int l) {
        List<String> list = this.solid(i, j);
        List<String> list1 = this.solid(j + 1, k);
        List<String> list2 = this.solid(k + 1, l);
        if (list.size() == 4
                && ((String) list.get(0)).equals("int")
                && ((String) list.get(2)).equals("=")
                && list1.size() == 3) {
            String string = (String) list.get(1);
            Integer integer = this.number((String) list.get(3));
            Integer integer1 = this.number((String) list1.get(2));
            int m = 1;
            if (list2.size() == 3
                    && ((String) list2.get(0)).equals(string)
                    && ((String) list2.get(1)).equals("+=")
                    && this.number((String) list2.get(2)) != null) {
                m = this.number((String) list2.get(2));
            } else if (list2.size() != 2 || !list2.contains(string) || !list2.contains("++")) {
                return -1;
            }

            if (integer != null
                    && integer1 != null
                    && m >= 1
                    && ((String) list1.get(0)).equals(string)
                    && (((String) list1.get(1)).equals("<")
                            || ((String) list1.get(1)).equals("<="))) {
                int n =
                        (integer1 - integer + m - 1) / m
                                + (((String) list1.get(1)).equals("<=") ? 1 : 0);
                if (n >= 0 && n <= 512) {
                    int o = this.skip(l + 1);
                    int p = o;
                    int q = 0;

                    while (p < this.t.size()) {
                        String string1 = (String) this.t.get(p);
                        if (string1.equals("{") || string1.equals("(")) {
                            q++;
                        }

                        if (string1.equals("}") || string1.equals(")")) {
                            if (--q == 0 && string1.equals("}")) {
                                break;
                            }
                        }

                        if (q == 0 && string1.equals(";")) {
                            break;
                        }

                        p++;
                    }

                    for (int s = o; s < p; s++) {
                        if (((String) this.t.get(s)).equals(string)) {
                            String string2 = this.at(this.skip(s + 1));
                            int r = s - 1;

                            while (((String) this.t.get(r)).equals("\n")) {
                                r--;
                            }

                            String string3 = (String) this.t.get(r);
                            if (string2.matches("[-+*/%&|^]?=|<<=|>>=|\\+\\+|--")
                                    || string3.equals("++")
                                    || string3.equals("--")) {
                                return -1;
                            }

                            if (this.outInts
                                    && (string3.equals("(") || string3.equals(","))
                                    && (string2.equals(")") || string2.equals(","))) {
                                return -1;
                            }
                        }
                    }

                    return Math.max(1, n);
                } else {
                    return -1;
                }
            } else {
                return -1;
            }
        } else {
            return -1;
        }
    }

    private List<String> solid(int i, int j) {
        ArrayList<String> arrayList = new ArrayList<>();

        for (int k = i; k < j; k++) {
            if (!((String) this.t.get(k)).equals("\n")) {
                arrayList.add((String) this.t.get(k));
            }
        }

        return arrayList;
    }

    private double cost(Glsl.Fun fun) {
        if (fun.done) {
            return fun.cost;
        }

        if (fun.busy) {
            return fun.cost;
        }

        fun.busy = true;
        double d = fun.cost;
        double e = fun.calls.getOrDefault(fun.name, 0.0);
        if (e > 0.0 && fun.bodies < 2) {
            String string = String.valueOf(fun.name);
            throw new LuaError("The shader function " + string + " calls itself. Shaders cannot do that");
        }

        for (var entry : fun.calls.entrySet()) {
            if (!((String) entry.getKey()).equals(fun.name)) {
                Glsl.Fun fun1 = (Glsl.Fun) this.funs.get(entry.getKey());
                d +=
                        entry.getValue()
                                * (fun1 != null
                                        ? this.cost(fun1)
                                        : KNOWN.getOrDefault(entry.getKey(), 3).intValue());
            }
        }

        fun.cost = e > 0.0 ? d * Math.pow(1.0 + e, fun.bodies - 1) : d;
        fun.done = true;
        return d;
    }

    static LuaError explain(String string, String string1) {
        String[] strings = string1.split("\n", -1);
        Matcher matcher = AT.matcher(string == null ? "" : string);

        while (matcher.find()) {
            int i = Integer.parseInt(matcher.group(1));
            String string2 = matcher.group(2).replaceFirst("(?i)^(error)\\s*(C\\d+)?\\s*:\\s*", "").strip();
            if (!string2.toLowerCase(Locale.ROOT).startsWith("warning")
                    && i <= strings.length
                    && i >= 1) {
                String string5 = String.valueOf(strings[i - 1].strip());
                String string4 = String.valueOf(string2);
                String string3 = String.valueOf(i);
                return new LuaError("Shader line " + string3 + ": " + string4 + "\n" + string5);
            }
        }

        String string7 = string != null && !string.isBlank() ? string.strip() : "no reason given";
        String string6 =
                String.valueOf(string7.length() > 400 ? string7.substring(0, 400) : string7);
        return new LuaError("The graphics card did not take this shader: " + string6);
    }

    private static final class Fun {
        final String name;
        double cost;
        final Map<String, Double> calls = new HashMap<>();
        boolean busy;
        boolean done;
        int bodies;

        Fun(String string) {
            this.name = string;
        }
    }

    private record Macro(List<String> params, List<String> body) {}

    record Out(String code, Map<String, Glsl.Uniform> uniforms, Set<String> functions, long cost) {}

    record Uniform(String type, String name) {}
}
