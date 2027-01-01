package dev.clarity.clickgui;

import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import dev.clarity.script.Api;

final class CodeEditor {
    static final String MONO = "jetbrainsmono";
    private static final Set<String> WORDS =
            Set.of(
                    "and",
                    "break",
                    "continue",
                    "do",
                    "else",
                    "elseif",
                    "end",
                    "false",
                    "for",
                    "function",
                    "if",
                    "in",
                    "local",
                    "nil",
                    "not",
                    "or",
                    "repeat",
                    "return",
                    "then",
                    "true",
                    "until",
                    "while",
                    "export",
                    "type");
    private static final int TEXT = 0;
    private static final int WORD = 1;
    private static final int STRING = 2;
    private static final int NUMBER = 3;
    private static final int COMMENT = 4;
    private static final int CALL = 5;
    private static final int LIB = 6;
    private final ArrayList lines = new ArrayList<>(List.of(""));
    private final ArrayList<int[]> tokens = new ArrayList<>();
    private int[] states = new int[1];
    private int cl;
    private int cc;
    private int al;
    private int ac;
    private int want = -1;
    private float sx;
    private float sy;
    private float sxT;
    private float syT;
    private float maxX;
    private float maxY;
    private final ArrayDeque<CodeEditor.Snap> undo = new ArrayDeque<>();
    private final ArrayDeque<CodeEditor.Snap> redo = new ArrayDeque<>();
    private String base = "";
    private String kind = "";
    private long editAt;
    private long moveAt;
    private long clickAt;
    private int clickN;
    private boolean dirty;
    private boolean follow;
    boolean focused;
    boolean readOnly;
    int errorLine;
    String error;
    private List<Api.Hint> hints = List.of();
    private int pick;
    private float fs = 12.5F;
    private float lh = 19.0F;
    private float cw = 7.5F;
    private float vx;
    private float vy;
    private float vw;
    private float vh;
    private float gutter;
    private String foldFrom;
    private float foldW;
    private List<String> foldTo = List.of();

    void load(String string) {
        string = string.replace("\r\n", "\n").replace("\t", "    ");
        this.lines.clear();
        this.lines.addAll(List.of(string.split("\n", -1)));
        this.base = string;
        this.dirty = false;
        this.cl = Math.min(this.cl, this.lines.size() - 1);
        this.cc = Math.min(this.cc, ((String) this.lines.get(this.cl)).length());
        this.al = this.cl;
        this.ac = this.cc;
        this.undo.clear();
        this.redo.clear();
        this.hints = List.of();
        this.scan();
    }

    void top() {
        this.cl = this.cc = this.al = this.ac = 0;
        this.sx = this.sy = this.sxT = this.syT = 0.0F;
    }

    String text() {
        return String.join("\n", this.lines);
    }

    boolean dirty() {
        return this.dirty;
    }

    void saved() {
        this.base = this.text();
        this.dirty = false;
    }

    int line() {
        return this.cl + 1;
    }

    int column() {
        return this.cc + 1;
    }

    void jump(int i) {
        this.cl = this.al = Math.max(0, Math.min(this.lines.size() - 1, i - 1));
        this.cc = this.ac = 0;
        this.follow = true;
        this.focused = true;
        this.moveAt = System.nanoTime();
        this.syT = Math.max(0.0F, this.cl * this.lh - this.vh / 2.0F);
    }

    private void scan() {
        this.tokens.clear();
        this.states = new int[this.lines.size() + 1];

        for (int i = 0; i < this.lines.size(); i++) {
            this.tokens.add(null);
            this.states[i + 1] = walk((String) this.lines.get(i), this.states[i], null);
        }
    }

    private static int level(String string, int i) {
        if (i < string.length() && string.charAt(i) == '[') {
            int j = i + 1;

            while (j < string.length() && string.charAt(j) == '=') {
                j++;
            }

            return j < string.length() && string.charAt(j) == 91 ? j - i - 1 : -1;
        } else {
            return -1;
        }
    }

    private static int close(String string, int i, int j) {
        String string2 = String.valueOf("=".repeat(j));
        String string1 = "]" + string2 + "]";
        int k = string.indexOf(string1, i);
        return k < 0 ? -1 : k + string1.length();
    }

    private static int walk(String string, int i, List<int[]> list) {
        int j = 0;
        int k = string.length();
        if (i != 0) {
            int l = close(string, 0, Math.abs(i) - 1);
            int m = i > 0 ? 4 : 2;
            if (l < 0) {
                if (list != null) {
                    list.add(new int[] {0, k, m});
                }

                return i;
            }

            if (list != null) {
                list.add(new int[] {0, l, m});
            }

            j = l;
        }

        while (j < k) {
            char c = string.charAt(j);
            int n = j;
            byte b = 0;
            if (c == '-' && j + 1 < k && string.charAt(j + 1) == '-') {
                int q = level(string, j + 2);
                if (q < 0) {
                    if (list != null) {
                        list.add(new int[] {j, k, 4});
                    }

                    return 0;
                }

                int s = close(string, j + 4 + q, q);
                if (list != null) {
                    list.add(new int[] {j, s < 0 ? k : s, 4});
                }

                if (s < 0) {
                    return q + 1;
                }

                j = s;
            } else if (c == '[' && level(string, j) >= 0) {
                int p = level(string, j);
                int r = close(string, j + 2 + p, p);
                if (list != null) {
                    list.add(new int[] {j, r < 0 ? k : r, 2});
                }

                if (r < 0) {
                    return -p - 1;
                }

                j = r;
            } else {
                if (c == '"' || c == '\'' || c == '`') {
                    j++;

                    while (j < k && string.charAt(j) != c) {
                        j += string.charAt(j) == '\\' ? 2 : 1;
                    }

                    j = Math.min(k, j + 1);
                    b = 2;
                } else if (!Character.isDigit(c)) {
                    if (!Character.isLetter(c) && c != '_') {
                        j++;
                    } else {
                        while (j < k
                                && (Character.isLetterOrDigit(string.charAt(j))
                                        || string.charAt(j) == '_')) {
                            j++;
                        }

                        if (list != null) {
                            String string1 = string.substring(n, j);
                            boolean bl =
                                    n > 0
                                            && (string.charAt(n - 1) == '.'
                                                    || string.charAt(n - 1) == ':');
                            b =
                                    (byte)
                                            (WORDS.contains(string1)
                                                    ? 1
                                                    : (j < k && string.charAt(j) == '('
                                                            ? 5
                                                            : (!bl && Api.words().contains(string1)
                                                                    ? 6
                                                                    : 0)));
                        }
                    }
                } else {
                    while (j < k
                            && (Character.isLetterOrDigit(string.charAt(j))
                                    || string.charAt(j) == '.'
                                    || string.charAt(j) == '_')) {
                        j++;
                    }

                    b = 3;
                }

                if (list != null) {
                    int[] o = list.isEmpty() ? null : (int[]) list.get(list.size() - 1);
                    if (o != null && o[2] == b && o[1] == n) {
                        o[1] = j;
                    } else {
                        list.add(new int[] {n, j, b});
                    }
                }
            }
        }

        return 0;
    }

    private int[] tokens(int i) {
        int[] j = (int[]) this.tokens.get(i);
        if (j != null) {
            return j;
        }

        ArrayList<int[]> arrayList = new ArrayList<>();
        walk((String) this.lines.get(i), this.states[i], arrayList);
        j = new int[arrayList.size() * 3];

        for (int k = 0; k < arrayList.size(); k++) {
            System.arraycopy(arrayList.get(k), 0, j, k * 3, 3);
        }

        this.tokens.set(i, j);
        return j;
    }

    private void mark(String string) {
        long l = System.nanoTime();
        if (!string.equals(this.kind) || string.isEmpty() || l - this.editAt > 900000000L) {
            this.undo.push(new CodeEditor.Snap(List.copyOf(this.lines), this.cl, this.cc));

            while (this.undo.size() > 300) {
                this.undo.removeLast();
            }
        }

        this.redo.clear();
        this.kind = string;
        this.editAt = l;
    }

    private void restore(ArrayDeque<CodeEditor.Snap> arrayDeque, ArrayDeque<CodeEditor.Snap> arrayDeque1) {
        CodeEditor.Snap snap = (CodeEditor.Snap) arrayDeque.poll();
        if (snap != null) {
            arrayDeque1.push(new CodeEditor.Snap(List.copyOf(this.lines), this.cl, this.cc));
            this.lines.clear();
            this.lines.addAll(snap.lines);
            this.cl = this.al = Math.min(snap.cl, this.lines.size() - 1);
            this.cc = this.ac = Math.min(snap.cc, ((String) this.lines.get(this.cl)).length());
            this.kind = "";
            this.changed();
        }
    }

    private void changed() {
        this.scan();
        this.dirty = !this.text().equals(this.base);
        this.error = null;
        this.errorLine = 0;
        this.moved();
    }

    private void moved() {
        this.follow = true;
        this.moveAt = System.nanoTime();
    }

    private boolean sel() {
        return this.cl != this.al || this.cc != this.ac;
    }

    private int[] range() {
        return this.cl >= this.al && (this.cl != this.al || this.cc > this.ac)
                ? new int[] {this.al, this.ac, this.cl, this.cc}
                : new int[] {this.cl, this.cc, this.al, this.ac};
    }

    private String selected() {
        int[] i = this.range();
        if (i[0] == i[2]) {
            return ((String) this.lines.get(i[0])).substring(i[1], i[3]);
        }

        StringBuilder stringBuilder =
                new StringBuilder(((String) this.lines.get(i[0])).substring(i[1]));

        for (int j = i[0] + 1; j < i[2]; j++) {
            stringBuilder.append('\n').append((String) this.lines.get(j));
        }

        return stringBuilder
                .append('\n')
                .append((CharSequence) this.lines.get(i[2]), 0, i[3])
                .toString();
    }

    private void cut() {
        if (this.sel()) {
            int[] i = this.range();
            String string3 = ((String) this.lines.get(i[0])).substring(0, i[1]);
            String string2 = String.valueOf(((String) this.lines.get(i[2])).substring(i[3]));
            String string1 = String.valueOf(string3);
            String string = string1 + string2;
            this.lines.subList(i[0] + 1, i[2] + 1).clear();
            this.lines.set(i[0], string);
            this.cl = this.al = i[0];
            this.cc = this.ac = i[1];
        }
    }

    private void insert(String string) {
        this.cut();
        String[] strings =
                string.replace("\r\n", "\n")
                        .replace('\r', '\n')
                        .replace("\t", "    ")
                        .replaceAll("[\\x00-\\x09\\x0b-\\x1f\\x7f]", "")
                        .split("\n", -1);
        String string1 = (String) this.lines.get(this.cl);
        String string2 = string1.substring(0, this.cc);
        String string3 = string1.substring(this.cc);
        if (strings.length == 1) {
            ArrayList arrayList2 = this.lines;
            int k = this.cl;
            String string13 = strings[0];
            String string6 = String.valueOf(string3);
            String string5 = String.valueOf(string13);
            String string4 = String.valueOf(string2);
            arrayList2.set(k, string4 + string5 + string6);
            this.cc = this.cc + strings[0].length();
        } else {
            ArrayList arrayList1 = this.lines;
            int j = this.cl;
            String string8 = String.valueOf(strings[0]);
            String string7 = String.valueOf(string2);
            arrayList1.set(j, string7 + string8);
            ArrayList arrayList = new ArrayList<>();

            for (int i = 1; i < strings.length; i++) {
                String string12;
                if (i == strings.length - 1) {
                    String string11 = strings[i];
                    String string10 = String.valueOf(string3);
                    String string9 = String.valueOf(string11);
                    string12 = string9 + string10;
                } else {
                    string12 = strings[i];
                }

                arrayList.add(string12);
            }

            this.lines.addAll(this.cl + 1, arrayList);
            this.cl += strings.length - 1;
            this.cc = strings[strings.length - 1].length();
        }

        this.al = this.cl;
        this.ac = this.cc;
    }

    void type(String string) {
        if (!this.readOnly && !string.isEmpty() && string.charAt(0) >= ' ') {
            this.mark(string.equals(" ") ? "space" : "type");
            this.insert(string);
            String string1 = (String) this.lines.get(this.cl);
            if (this.cc == string1.length()
                    && string1.strip().matches("end|else|elseif|until|}|\\)")
                    && this.cl > 0
                    && indent(string1) >= 4
                    && indent(string1)
                            >= indent(this.before(this.cl))
                                    + (opens(this.before(this.cl)) ? 4 : 0)) {
                this.lines.set(this.cl, string1.substring(4));
                this.cc -= 4;
                this.ac = this.cc;
            }

            this.changed();
            this.suggest();
        }
    }

    private String before(int i) {
        for (int j = i - 1; j >= 0; j--) {
            if (!((String) this.lines.get(j)).isBlank()) {
                return (String) this.lines.get(j);
            }
        }

        return "";
    }

    private static boolean opens(String string) {
        return string.replaceAll("--.*", "").strip().matches(".*(\\b(then|do|else|repeat)|\\bfunction\\b[^()]*\\([^()]*\\)|[{(])$");
    }

    private static int indent(String string) {
        int i = 0;

        while (i < string.length() && string.charAt(i) == ' ') {
            i++;
        }

        return i;
    }

    private void suggest() {
        this.hints =
                !this.readOnly && this.states[this.cl] == 0
                        ? Api.hints(((String) this.lines.get(this.cl)).substring(0, this.cc))
                        : List.of();
        this.pick = 0;
    }

    private void accept() {
        Api.Hint hint = (Api.Hint) this.hints.get(this.pick);
        this.mark("");
        this.ac = this.cc - hint.typed();
        this.al = this.cl;
        this.insert(hint.insert());
        this.hints = List.of();
        this.changed();
    }

    private void move(int i, int j, boolean bl) {
        this.cl = Math.max(0, Math.min(this.lines.size() - 1, i));
        this.cc = Math.max(0, Math.min(((String) this.lines.get(this.cl)).length(), j));
        if (!bl) {
            this.al = this.cl;
            this.ac = this.cc;
        }

        this.hints = List.of();
        this.kind = "";
        this.moved();
    }

    private static boolean part(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    private int word(int i) {
        String string = (String) this.lines.get(this.cl);
        int j = this.cc;
        if (i < 0) {
            while (j > 0 && !part(string.charAt(j - 1))) {
                j--;
            }

            while (j > 0 && part(string.charAt(j - 1))) {
                j--;
            }

            return j;
        } else {
            while (j < string.length() && !part(string.charAt(j))) {
                j++;
            }

            while (j < string.length() && part(string.charAt(j))) {
                j++;
            }

            return j;
        }
    }

    void key(int i, int j, GuiStore guiStore) {
        boolean bl = (j & 10) != 0;
        boolean bl1 = (j & 1) != 0;
        if (!this.hints.isEmpty()) {
            if (i == 265 || i == 264) {
                this.pick = Math.floorMod(this.pick + (i == 264 ? 1 : -1), this.hints.size());
                return;
            }

            if (i == 258 || i == 257 || i == 335) {
                this.accept();
                return;
            }

            if (i == 256) {
                this.hints = List.of();
                return;
            }
        }

        int k = Math.max(1, (int) (this.vh / this.lh) - 2);
        if (i != 265 && i != 264 && i != 266 && i != 267) {
            this.want = -1;
            switch (i) {
                case 47:
                    if (bl && !this.readOnly) {
                        this.comment();
                    }
                    break;
                case 65:
                    if (bl) {
                        this.al = 0;
                        this.ac = 0;
                        this.cl = this.lines.size() - 1;
                        this.cc = ((String) this.lines.get(this.cl)).length();
                    }
                    break;
                case 67:
                    if (bl) {
                        String string8;
                        if (this.sel()) {
                            string8 = this.selected();
                        } else {
                            String string = String.valueOf((String) this.lines.get(this.cl));
                            string8 = string + "\n";
                        }

                        guiStore.setClipboard(string8);
                    }
                    break;
                case 68:
                    if (bl && !this.readOnly) {
                        this.mark("");
                        this.lines.add(this.cl + 1, (String) this.lines.get(this.cl));
                        this.cl++;
                        this.al = this.cl;
                        this.ac = this.cc;
                        this.changed();
                    }
                    break;
                case 86:
                    String string7 = bl && !this.readOnly ? guiStore.clipboard() : null;
                    if (string7 != null && !string7.isEmpty()) {
                        this.mark("");
                        this.insert(
                                string7.length() > 262144 ? string7.substring(0, 262144) : string7);
                        this.changed();
                    }
                    break;
                case 88:
                    if (bl && !this.readOnly) {
                        this.mark("");
                        if (this.sel()) {
                            guiStore.setClipboard(this.selected());
                            this.cut();
                        } else {
                            String string1 = String.valueOf((String) this.lines.get(this.cl));
                            guiStore.setClipboard(string1 + "\n");
                            if (this.lines.size() > 1) {
                                this.lines.remove(this.cl);
                            } else {
                                this.lines.set(0, "");
                            }

                            this.cl = Math.min(this.cl, this.lines.size() - 1);
                            this.cc =
                                    Math.min(this.cc, ((String) this.lines.get(this.cl)).length());
                            this.al = this.cl;
                            this.ac = this.cc;
                        }

                        this.changed();
                    }
                    break;
                case 89:
                    if (bl && !this.readOnly) {
                        this.restore(this.redo, this.undo);
                    }
                    break;
                case 90:
                    if (bl && !this.readOnly) {
                        if (bl1) {
                            this.restore(this.redo, this.undo);
                        } else {
                            this.restore(this.undo, this.redo);
                        }
                    }
                    break;
                case 257:
                case 335:
                    if (!this.readOnly) {
                        this.enter();
                    }
                    break;
                case 258:
                    if (!this.readOnly) {
                        this.tab(bl1);
                    }
                    break;
                case 259:
                    if (!this.readOnly) {
                        this.back(bl);
                    }
                    break;
                case 261:
                    if (this.readOnly) {
                        return;
                    }

                    this.mark("delete");
                    if (this.sel()) {
                        this.cut();
                    } else if (this.cc < ((String) this.lines.get(this.cl)).length()) {
                        String string6 = (String) this.lines.get(this.cl);
                        ArrayList arrayList1 = this.lines;
                        int q = this.cl;
                        String string9 = string6.substring(0, this.cc);
                        String string3 =
                                String.valueOf(string6.substring(bl ? this.word(1) : this.cc + 1));
                        String string2 = String.valueOf(string9);
                        arrayList1.set(q, string2 + string3);
                    } else if (this.cl < this.lines.size() - 1) {
                        ArrayList arrayList = this.lines;
                        int p = this.cl;
                        String string10 = (String) this.lines.get(this.cl);
                        String string5 = String.valueOf((String) this.lines.remove(this.cl + 1));
                        String string4 = String.valueOf(string10);
                        arrayList.set(p, string4 + string5);
                    }

                    this.changed();
                    break;
                case 262:
                    if (this.sel() && !bl1) {
                        int[] o = this.range();
                        this.move(o[2], o[3], false);
                    } else if (this.cc == ((String) this.lines.get(this.cl)).length()
                            && this.cl < this.lines.size() - 1) {
                        this.move(this.cl + 1, 0, bl1);
                    } else {
                        this.move(this.cl, bl ? this.word(1) : this.cc + 1, bl1);
                    }
                    break;
                case 263:
                    if (this.sel() && !bl1) {
                        int[] n = this.range();
                        this.move(n[0], n[1], false);
                    } else if (this.cc == 0 && this.cl > 0) {
                        this.move(
                                this.cl - 1, ((String) this.lines.get(this.cl - 1)).length(), bl1);
                    } else {
                        this.move(this.cl, bl ? this.word(-1) : this.cc - 1, bl1);
                    }
                    break;
                case 268:
                    int m = indent((String) this.lines.get(this.cl));
                    if (bl) {
                        this.move(0, 0, bl1);
                    } else {
                        this.move(this.cl, this.cc == m ? 0 : m, bl1);
                    }
                    break;
                case 269:
                    if (bl) {
                        this.move(this.lines.size() - 1, 1073741824, bl1);
                    } else {
                        this.move(this.cl, 1073741824, bl1);
                    }
            }
        } else {
            int l = this.want < 0 ? this.cc : this.want;

            this.move(
                    this.cl
                            + switch (i) {
                                case 264 -> 1;
                                case 265 -> -1;
                                case 266 -> -k;
                                default -> k;
                            },
                    l,
                    bl1);
            this.want = l;
        }
    }

    private void back(boolean bl) {
        this.mark("back");
        String string = (String) this.lines.get(this.cl);
        if (this.sel()) {
            this.cut();
        } else if (this.cc > 0) {
            int i =
                    bl
                            ? this.word(-1)
                            : (string.substring(0, this.cc).isBlank()
                                    ? (this.cc - 1) / 4 * 4
                                    : this.cc - 1);
            ArrayList arrayList1 = this.lines;
            int k = this.cl;
            String string6 = string.substring(0, i);
            String string2 = String.valueOf(string.substring(this.cc));
            String string1 = String.valueOf(string6);
            arrayList1.set(k, string1 + string2);
            this.cc = i;
        } else if (this.cl > 0) {
            this.cc = ((String) this.lines.get(this.cl - 1)).length();
            ArrayList arrayList = this.lines;
            int j = this.cl - 1;
            String string5 = (String) this.lines.get(this.cl - 1);
            String string4 = String.valueOf(string);
            String string3 = String.valueOf(string5);
            arrayList.set(j, string3 + string4);
            this.lines.remove(this.cl);
            this.cl--;
        }

        this.al = this.cl;
        this.ac = this.cc;
        boolean bl1 = !this.hints.isEmpty();
        this.changed();
        if (bl1) {
            this.suggest();
        }
    }

    private void enter() {
        this.mark("");
        this.cut();
        String string = ((String) this.lines.get(this.cl)).substring(0, this.cc);
        String string1 = ((String) this.lines.get(this.cl)).substring(this.cc);
        int i = indent(string);
        boolean bl = opens(string);
        boolean bl1 =
                bl
                        && !string1.isEmpty()
                        && "})"
                                        .indexOf(
                                                string1.strip().isEmpty()
                                                        ? 'x'
                                                        : string1.strip().charAt(0))
                                >= 0;
        String string2 = String.valueOf(" ".repeat(i + (bl ? 4 : 0)));
        this.insert("\n" + string2);
        if (bl1) {
            int j = this.cl;
            int k = this.cc;
            String string3 = String.valueOf(" ".repeat(i));
            this.insert("\n" + string3);
            this.cl = this.al = j;
            this.cc = this.ac = k;
        } else if (bl
                && string1.isBlank()
                && !string.strip().endsWith("{")
                && !string.strip().endsWith("(")
                && !string.strip().endsWith("else")
                && !string.strip().endsWith("repeat")
                && this.missing()) {
            int m = this.cl;
            int n = this.cc;
            long l =
                    string.chars().filter(o -> o == 40).count()
                            - string.chars().filter(o -> o == 41).count();
            String string6 = " ".repeat(i);
            String string5 = String.valueOf(l > 0L ? ")".repeat((int) l) : "");
            String string4 = String.valueOf(string6);
            this.insert("\n" + string4 + "end" + string5);
            this.cl = this.al = m;
            this.cc = this.ac = n;
        }

        this.changed();
    }

    private boolean missing() {
        int i = 0;

        for (int j = 0; j < this.lines.size(); j++) {
            ArrayList<int[]> arrayList = new ArrayList<>();
            walk((String) this.lines.get(j), 0, arrayList);

            for (int[] k : (Iterable<int[]>) arrayList) {
                if (k[2] == 1) {
                    for (String string :
                            ((String) this.lines.get(j)).substring(k[0], k[1]).split("\\W+")) {
                        switch (string) {
                            case "function", "if", "do":
                                i++;
                                break;
                            case "end":
                                i--;

                            default:
                                break;
                        }
                    }
                }
            }
        }

        return i > 0;
    }

    private void tab(boolean bl) {
        int[] i = this.range();
        if (i[0] == i[2] && !bl) {
            this.mark("");
            this.insert(" ".repeat(4 - (this.sel() ? i[1] : this.cc) % 4));
            this.changed();
        } else {
            this.mark("");

            for (int j = i[0]; j <= i[2]; j++) {
                String string = (String) this.lines.get(j);
                int k = bl ? -Math.min(4, indent(string)) : (string.isEmpty() ? 0 : 4);
                ArrayList arrayList = this.lines;
                String string3;
                if (k < 0) {
                    string3 = string.substring(-k);
                } else {
                    string3 = " ".repeat(k);
                    String string2 = String.valueOf(string);
                    String string1 = String.valueOf(string3);
                    string3 = string1 + string2;
                }

                arrayList.set(j, string3);
                if (j == this.cl) {
                    this.cc = Math.max(0, this.cc + k);
                }

                if (j == this.al) {
                    this.ac = Math.max(0, this.ac + k);
                }
            }

            this.changed();
        }
    }

    private void comment() {
        this.mark("");
        int[] i = this.range();
        boolean bl = true;

        for (int j = i[0]; j <= i[2]; j++) {
            if (!((String) this.lines.get(j)).isBlank()
                    && !((String) this.lines.get(j)).strip().startsWith("--")) {
                bl = false;
            }
        }

        for (int l = i[0]; l <= i[2]; l++) {
            String string = (String) this.lines.get(l);
            if (!string.isBlank()) {
                int k = indent(string);
                ArrayList arrayList = this.lines;
                String string5;
                if (bl) {
                    string5 = string.substring(0, k);
                    String string2 = String.valueOf(string.substring(k).replaceFirst("^-- ?", ""));
                    String string1 = String.valueOf(string5);
                    string5 = string1 + string2;
                } else {
                    string5 = string.substring(0, k);
                    String string4 = String.valueOf(string.substring(k));
                    String string3 = String.valueOf(string5);
                    string5 = string3 + "-- " + string4;
                }

                arrayList.set(l, string5);
            }
        }

        this.cc = Math.min(this.cc, ((String) this.lines.get(this.cl)).length());
        this.ac = Math.min(this.ac, ((String) this.lines.get(this.al)).length());
        this.changed();
    }

    void press(float f, float g) {
        this.focused = true;
        int i =
                Math.max(
                        0,
                        Math.min(
                                this.lines.size() - 1,
                                (int) ((g - this.vy + this.sy - 8.0F) / this.lh)));
        int j = Math.round((f - this.vx - this.gutter + this.sx) / this.cw);
        long l = System.nanoTime();
        boolean bl = l - this.clickAt < 350000000L && i == this.cl;
        this.clickAt = l;
        this.clickN = bl ? this.clickN + 1 : 1;
        this.move(i, j, false);
        if (this.clickN == 2) {
            String string = (String) this.lines.get(this.cl);
            int k = this.cc;
            int m = this.cc;

            while (k > 0 && part(string.charAt(k - 1))) {
                k--;
            }

            while (m < string.length() && part(string.charAt(m))) {
                m++;
            }

            this.ac = k;
            this.cc = m;
        } else if (this.clickN == 3) {
            this.ac = 0;
            this.cc = ((String) this.lines.get(this.cl)).length();
        }

        this.want = -1;
    }

    void drag(float f, float g) {
        if (this.clickN <= 1) {
            int i = (int) Math.floor((g - this.vy + this.sy - 8.0F) / this.lh);
            int j = Math.round((f - this.vx - this.gutter + this.sx) / this.cw);
            this.move(i, j, true);
        }
    }

    void wheel(float f) {
        this.syT = Math.max(0.0F, Math.min(this.maxY, this.syT - f * this.lh * 3.0F));
        this.follow = false;
    }

    boolean slides() {
        return this.maxY > 1.0F;
    }

    float barH() {
        return Math.max(30.0F, this.vh * this.vh / (this.vh + this.maxY));
    }

    float maxY() {
        return this.maxY;
    }

    float scroll() {
        return this.sy;
    }

    boolean hinting() {
        return !this.hints.isEmpty();
    }

    void scrollTo(float f) {
        this.sy = this.syT = f;
        this.follow = false;
    }

    private int color(int i, Theme theme) {
        int j =
                switch (i) {
                    case 1 -> -3692041;
                    case 2 -> -5645409;
                    case 3 -> -803700;
                    case 4 -> Theme.mix(theme.muted, theme.bg, theme.light ? 0.0F : 0.18F);
                    case 5 -> -7355912;
                    case 6 -> -7939886;
                    default -> theme.text;
                };
        return theme.light && i != 0 && i != 4 ? Theme.mix(j, -16777216, 0.52F) : j;
    }

    void draw(Canvas canvas, Theme theme, float f, float g, float h, float i, float j, boolean bl) {
        this.vx = f;
        this.vy = g;
        this.vw = h;
        this.vh = i;
        this.cw = canvas.textWidth("jetbrainsmono", this.fs, "MMMMMMMMMM") / 10.0F;
        this.gutter = Math.max(3, String.valueOf(this.lines.size()).length()) * this.cw + 22.0F;
        int k = 0;
        this.maxY =
                Math.max(
                        0.0F,
                        this.lines.size() * this.lh
                                + 16.0F
                                - i
                                + (this.lines.size() * this.lh + 16.0F > i
                                        ? this.lh * 2.0F
                                        : 0.0F));
        int l = Math.max(0, (int) ((this.sy - 8.0F) / this.lh));
        int m = Math.min(this.lines.size() - 1, (int) ((this.sy + i) / this.lh));

        for (String string : (Iterable<String>) this.lines) {
            k = Math.max(k, string.length());
        }

        this.maxX = Math.max(0.0F, k * this.cw + 40.0F - (h - this.gutter));
        if (this.follow) {
            float v = this.cl * this.lh + 8.0F;
            float x = this.cc * this.cw;
            if (v < this.syT + 4.0F) {
                this.syT = v - 4.0F;
            }

            if (v + this.lh > this.syT + i - 8.0F) {
                this.syT = v + this.lh - i + 8.0F;
            }

            if (x < this.sxT) {
                this.sxT = Math.max(0.0F, x - 40.0F);
            }

            if (x > this.sxT + h - this.gutter - 30.0F) {
                this.sxT = x - (h - this.gutter) + 60.0F;
            }
        }

        this.syT = Math.max(0.0F, Math.min(this.maxY, this.syT));
        this.sxT = Math.max(0.0F, Math.min(Math.max(this.maxX, 0.0F), this.sxT));
        float w = 1.0F - (float) Math.exp(-j * 24.0F);
        this.sy = this.sy + (this.syT - this.sy) * w;
        this.sx = this.sx + (this.sxT - this.sx) * w;
        if (Math.abs(this.syT - this.sy) < 0.3F) {
            this.sy = this.syT;
        }

        if (Math.abs(this.sxT - this.sx) < 0.3F) {
            this.sx = this.sxT;
        }

        canvas.save();
        canvas.scissor(f, g, h, i);
        float y = f + this.gutter - this.sx;
        int[] n = this.range();
        if (bl && !this.sel()) {
            canvas.rect(
                    f,
                    g + 8.0F + this.cl * this.lh - this.sy,
                    h,
                    this.lh,
                    0.0F,
                    Theme.a(theme.text, 0.045F));
        }

        if (this.errorLine > 0 && this.errorLine <= this.lines.size()) {
            canvas.rect(
                    f,
                    g + 8.0F + (this.errorLine - 1) * this.lh - this.sy,
                    h,
                    this.lh,
                    0.0F,
                    Theme.a(-43920, 0.13F));
        }

        canvas.save();
        canvas.scissor(f + this.gutter - 6.0F, g, h - this.gutter + 6.0F, i);
        if (this.sel()) {
            for (int o = Math.max(l, n[0]); o <= Math.min(m, n[2]); o++) {
                int p = o == n[0] ? n[1] : 0;
                int q = o == n[2] ? n[3] : ((String) this.lines.get(o)).length() + 1;
                canvas.rect(
                        y + p * this.cw,
                        g + 8.0F + o * this.lh - this.sy,
                        Math.max(2.0F, (q - p) * this.cw),
                        this.lh,
                        2.0F,
                        Theme.a(theme.accent, bl ? 0.34F : 0.2F));
            }
        }

        int z = Math.max(0, (int) (this.sx / this.cw) - 1);
        int ba = z + (int) ((h - this.gutter) / this.cw) + 3;

        for (int bb = l; bb <= m; bb++) {
            String string1 = (String) this.lines.get(bb);
            int[] r = this.tokens(bb);
            float s = g + 8.0F + bb * this.lh - this.sy + this.lh / 2.0F;

            for (int b = 0; b < r.length; b += 3) {
                int t = Math.max(r[b], z);
                int u = Math.min(r[b + 1], ba);
                if (t < u) {
                    String string2 = string1.substring(t, u);
                    if (!string2.isBlank()) {
                        canvas.text(
                                "jetbrainsmono",
                                this.fs,
                                y + t * this.cw,
                                s,
                                17,
                                this.color(r[b + 2], theme),
                                string2);
                    }
                }
            }

            if (bb == this.errorLine - 1 && this.error != null) {
                float bd = y + (string1.length() + 3) * this.cw;
                float be = f + h - 16.0F - bd;
                String string4 = this.error.replace('\n', ' ');
                int bf = (int) (be / this.cw);
                if (bf > 6) {
                    String string5 = "jetbrainsmono";
                    float bg = this.fs - 1.0F;
                    int bh = theme.light ? -4185021 : -31594;
                    String string6;
                    if (string4.length() > bf) {
                        String string3 = String.valueOf(string4.substring(0, bf - 1));
                        string6 = string3 + "…";
                    } else {
                        string6 = string4;
                    }

                    canvas.text(string5, bg, bd, s, 17, bh, string6);
                }
            }
        }

        if (bl && (System.nanoTime() - this.moveAt) % 1060000000L < 560000000L) {
            canvas.rect(
                    y + this.cc * this.cw - 0.7F,
                    g + 8.0F + this.cl * this.lh - this.sy + 2.0F,
                    1.6F,
                    this.lh - 4.0F,
                    0.8F,
                    theme.accent);
        }

        canvas.restore();

        for (int bc = l; bc <= m; bc++) {
            canvas.text(
                    "jetbrainsmono",
                    this.fs - 1.5F,
                    f + this.gutter - 14.0F,
                    g + 8.0F + bc * this.lh - this.sy + this.lh / 2.0F,
                    20,
                    bc == this.errorLine - 1
                            ? -43920
                            : (bc == this.cl && bl ? theme.text : Theme.a(theme.muted, 0.6F)),
                    String.valueOf(bc + 1));
        }

        canvas.restore();
    }

    void drawHints(Canvas canvas, Theme theme, float f) {
        if (!this.hints.isEmpty() && this.focused) {
            int i = Math.min(7, this.hints.size());
            int j = Math.max(0, Math.min(this.pick - 3, this.hints.size() - i));
            float g = 24.0F;
            float h = 260.0F;

            for (int k = j; k < j + i; k++) {
                h =
                        Math.max(
                                h,
                                canvas.textWidth(
                                                "jetbrainsmono",
                                                11.5F,
                                                cut(((Api.Hint) this.hints.get(k)).sig()))
                                        + 28.0F);
            }

            String string2 = ((Api.Hint) this.hints.get(this.pick)).doc();
            h =
                    Math.min(
                            Math.max(
                                    h,
                                    Math.min(
                                            460.0F,
                                            canvas.textWidth("inter", 11.5F, string2) + 28.0F)),
                            this.vw - 20.0F);
            List<String> list = this.fold(canvas, string2, h - 28.0F);
            float l = i * g + 10.0F + 12.0F + list.size() * 16;
            float m =
                    Math.max(
                            this.vx + 6.0F,
                            Math.min(
                                    this.vx
                                            + this.gutter
                                            - this.sx
                                            + (this.cc
                                                            - ((Api.Hint) this.hints.get(this.pick))
                                                                    .typed())
                                                    * this.cw
                                            - 12.0F,
                                    this.vx + this.vw - h - 8.0F));
            float n = this.vy + 8.0F + (this.cl + 1) * this.lh - this.sy + 4.0F;
            if (n + l > this.vy + this.vh) {
                n = this.vy + 8.0F + this.cl * this.lh - this.sy - l - 4.0F;
            }

            canvas.shadow(m, n + 4.0F, h, l, f, 18.0F, Theme.a(-16777216, 0.4F));
            canvas.rect(m, n, h, l, f, Theme.a(Theme.mix(theme.surface, theme.bg, 0.4F), 0.98F));
            canvas.stroke(m, n, h, l, f, 1.0F, Theme.a(theme.border, 0.9F));
            canvas.save();
            canvas.scissor(m + 4.0F, n, h - 8.0F, l);

            for (int o = j; o < j + i; o++) {
                float p = n + 5.0F + (o - j) * g;
                if (o == this.pick) {
                    canvas.rect(
                            m + 5.0F,
                            p,
                            h - 10.0F,
                            g,
                            Math.max(3.0F, f - 5.0F),
                            Theme.a(theme.text, 0.09F));
                }

                String string = cut(((Api.Hint) this.hints.get(o)).sig());
                int q = string.indexOf(40);
                String string1 = q < 0 ? string : string.substring(0, q);
                canvas.text(
                        "jetbrainsmono",
                        11.5F,
                        m + 14.0F,
                        p + g / 2.0F,
                        17,
                        o == this.pick ? theme.text : Theme.mix(theme.muted, theme.text, 0.55F),
                        string1);
                if (q >= 0) {
                    canvas.text(
                            "jetbrainsmono",
                            11.5F,
                            m + 14.0F + canvas.textWidth("jetbrainsmono", 11.5F, string1),
                            p + g / 2.0F,
                            17,
                            theme.muted,
                            string.substring(q));
                }
            }

            canvas.line(
                    m + 1.0F,
                    n + 6.0F + i * g,
                    m + h - 1.0F,
                    n + 6.0F + i * g,
                    1.0F,
                    Theme.a(theme.border, 0.7F));

            for (int r = 0; r < list.size(); r++) {
                canvas.text(
                        "inter",
                        11.5F,
                        m + 14.0F,
                        n + l - 14.0F - (list.size() - 1 - r) * 16,
                        17,
                        theme.muted,
                        (String) list.get(r));
            }

            canvas.restore();
        }
    }

    private List<String> fold(Canvas canvas, String string, float f) {
        if (string.equals(this.foldFrom) && f == this.foldW) {
            return this.foldTo;
        }

        ArrayList<String> arrayList = new ArrayList<>();
        String string1 = "";

        for (String string2 : string.split(" ")) {
            String string6;
            if (string1.isEmpty()) {
                string6 = string2;
            } else {
                String string5 = String.valueOf(string2);
                String string4 = String.valueOf(string1);
                string6 = string4 + " " + string5;
            }

            String string3 = string6;
            if (!string1.isEmpty() && canvas.textWidth("inter", 11.5F, string3) > f) {
                arrayList.add(string1);
                string1 = string2;
            } else {
                string1 = string3;
            }
        }

        arrayList.add(string1);
        this.foldFrom = string;
        this.foldW = f;
        return this.foldTo = arrayList;
    }

    private static String cut(String string) {
        String string2;
        if (string.length() > 68) {
            String string1 = String.valueOf(string.substring(0, 67));
            string2 = string1 + "…";
        } else {
            string2 = string;
        }

        return string2;
    }

    private record Snap(List<String> lines, int cl, int cc) {}
}
