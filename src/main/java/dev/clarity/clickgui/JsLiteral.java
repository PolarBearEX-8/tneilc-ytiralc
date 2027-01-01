package dev.clarity.clickgui;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class JsLiteral {
    private final String s;
    private int i;

    private JsLiteral(String string, int i) {
        this.s = string;
        this.i = i;
    }

    public static Object after(String string, String string1) {
        int ix = string.indexOf(string1);
        if (ix < 0) {
            return null;
        }

        JsLiteral jsLiteral = new JsLiteral(string, ix + string1.length());
        return jsLiteral.value();
    }

    private Object value() {
        this.ws();
        if (this.i >= this.s.length()) {
            return null;
        }

        char c = this.s.charAt(this.i);
        if (c == '{') {
            return this.object();
        }

        if (c == '[') {
            return this.array();
        }

        if (c == '"' || c == '\'' || c == '`') {
            return this.string();
        }

        if (c != '-' && c != '.' && !Character.isDigit(c)) {
            if (this.s.startsWith("true", this.i)) {
                this.i += 4;
                return Boolean.TRUE;
            } else if (this.s.startsWith("false", this.i)) {
                this.i += 5;
                return Boolean.FALSE;
            } else if (this.s.startsWith("null", this.i)) {
                this.i += 4;
                return null;
            } else if (this.s.startsWith("undefined", this.i)) {
                this.i += 9;
                return null;
            } else {
                this.skipExpression();
                return null;
            }
        } else {
            return this.number();
        }
    }

    private Map<String, Object> object() {
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
        this.i++;

        while (true) {
            this.ws();
            if (this.i >= this.s.length()) {
                return linkedHashMap;
            }

            char c = this.s.charAt(this.i);
            if (c == '}') {
                this.i++;
                return linkedHashMap;
            }

            if (c == ',') {
                this.i++;
            } else {
                String string;
                if (c != '"' && c != '\'' && c != '`') {
                    int ix = this.i;

                    while (this.i < this.s.length()
                            && (Character.isLetterOrDigit(this.s.charAt(this.i))
                                    || this.s.charAt(this.i) == '_'
                                    || this.s.charAt(this.i) == '$')) {
                        this.i++;
                    }

                    string = this.s.substring(ix, this.i);
                    if (string.isEmpty()) {
                        this.i++;
                        continue;
                    }
                } else {
                    string = this.string();
                }

                this.ws();
                if (this.i < this.s.length() && this.s.charAt(this.i) == ':') {
                    this.i++;
                }

                linkedHashMap.put(string, this.value());
            }
        }
    }

    private List array() {
        ArrayList arrayList = new ArrayList<>();
        this.i++;

        while (true) {
            this.ws();
            if (this.i >= this.s.length()) {
                return arrayList;
            }

            char c = this.s.charAt(this.i);
            if (c == ']') {
                this.i++;
                return arrayList;
            }

            if (c == ',') {
                this.i++;
            } else {
                arrayList.add(this.value());
            }
        }
    }

    private String string() {
        char c = this.s.charAt(this.i++);
        StringBuilder stringBuilder = new StringBuilder();

        while (this.i < this.s.length()) {
            char d = this.s.charAt(this.i++);
            if (d == c) {
                break;
            }

            if (d == '\\' && this.i < this.s.length()) {
                char e = this.s.charAt(this.i++);
                switch (e) {
                    case 'n':
                        stringBuilder.append('\n');
                        break;
                    case 'o':
                    case 'p':
                    case 'q':
                    case 's':
                    default:
                        stringBuilder.append(e);
                        break;
                    case 'r':
                        stringBuilder.append('\r');
                        break;
                    case 't':
                        stringBuilder.append('\t');
                        break;
                    case 'u':
                        if (this.i + 4 <= this.s.length()) {
                            try {
                                stringBuilder.append(
                                        (char)
                                                Integer.parseInt(
                                                        this.s.substring(this.i, this.i + 4), 16));
                            } catch (NumberFormatException numberFormatException) {
                            }

                            this.i += 4;
                        }
                }
            } else {
                stringBuilder.append(d);
            }
        }

        return stringBuilder.toString();
    }

    private Double number() {
        int ix = this.i;

        while (this.i < this.s.length() && "+-.0123456789eExX".indexOf(this.s.charAt(this.i)) >= 0) {
            this.i++;
        }

        try {
            return Double.parseDouble(this.s.substring(ix, this.i));
        } catch (NumberFormatException numberFormatException) {
            return 0.0;
        }
    }

    private void ws() {
        while (this.i < this.s.length()) {
            char c = this.s.charAt(this.i);
            if (Character.isWhitespace(c)) {
                this.i++;
            } else if (c == '/'
                    && this.i + 1 < this.s.length()
                    && this.s.charAt(this.i + 1) == '/') {
                while (this.i < this.s.length() && this.s.charAt(this.i) != '\n') {
                    this.i++;
                }
            } else {
                if (c == '/' && this.i + 1 < this.s.length() && this.s.charAt(this.i + 1) == '*') {
                    int ix = this.s.indexOf("*/", this.i + 2);
                    this.i = ix < 0 ? this.s.length() : ix + 2;
                    continue;
                }
                break;
            }
        }
    }

    private void skipExpression() {
        int ix = 0;

        while (this.i < this.s.length()) {
            char c = this.s.charAt(this.i);
            if (c != '"' && c != '\'' && c != '`') {
                if (c == '(' || c == '[' || c == '{') {
                    ix++;
                } else if (c != ')' && c != ']' && c != '}') {
                    if (c == ',' && ix == 0) {
                        return;
                    }
                } else {
                    if (ix == 0) {
                        return;
                    }

                    ix--;
                }

                this.i++;
            } else {
                this.string();
            }
        }
    }
}
