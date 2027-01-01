package need.clarity.agent.loader;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class JsonLite {
    private final String s;
    private int i;

    private JsonLite(String string) {
        this.s = string;
    }

    static Object parse(String string) {
        try {
            JsonLite jsonLite = new JsonLite(string);
            jsonLite.ws();
            return jsonLite.value();
        } catch (RuntimeException runtimeException) {
            return null;
        }
    }

    static Map obj(Object object, String string) {
        return object instanceof Map map && map.get(string) instanceof Map map1 ? map1 : null;
    }

    static String str(Map map, String string) {
        return map != null && map.get(string) instanceof String string1 ? string1 : null;
    }

    static Boolean bool(Map map, String string) {
        return map != null && map.get(string) instanceof Boolean boolean_ ? boolean_ : null;
    }

    private void ws() {
        while (this.i < this.s.length() && Character.isWhitespace(this.s.charAt(this.i))) {
            this.i++;
        }
    }

    private Object value() {
        char c = this.s.charAt(this.i);
        switch (c) {
            case '"':
                return this.string();
            case '[':
                return this.array();
            case 'f':
                this.i += 5;
                return Boolean.FALSE;
            case 'n':
                this.i += 4;
                return null;
            case 't':
                this.i += 4;
                return Boolean.TRUE;
            case '{':
                return this.object();
            default:
                return this.number();
        }
    }

    private Map<String, Object> object() {
        LinkedHashMap<String, Object> linkedHashMap = new LinkedHashMap<>();
        this.i++;
        this.ws();
        if (this.s.charAt(this.i) == '}') {
            this.i++;
            return linkedHashMap;
        }

        char c;
        do {
            this.ws();
            String string = this.string();
            this.ws();
            this.expect(':');
            this.ws();
            linkedHashMap.put(string, this.value());
            this.ws();
            c = this.s.charAt(this.i++);
            if (c == '}') {
                return linkedHashMap;
            }
        } while (c == ',');

        throw new IllegalStateException();
    }

    private List array() {
        ArrayList arrayList = new ArrayList<>();
        this.i++;
        this.ws();
        if (this.s.charAt(this.i) == ']') {
            this.i++;
            return arrayList;
        }

        char c;
        do {
            this.ws();
            arrayList.add(this.value());
            this.ws();
            c = this.s.charAt(this.i++);
            if (c == ']') {
                return arrayList;
            }
        } while (c == ',');

        throw new IllegalStateException();
    }

    private String string() {
        this.expect('"');
        StringBuilder stringBuilder = new StringBuilder();

        while (true) {
            char c = this.s.charAt(this.i++);
            if (c == '"') {
                return stringBuilder.toString();
            }

            if (c != '\\') {
                stringBuilder.append(c);
            } else {
                char d = this.s.charAt(this.i++);
                switch (d) {
                    case 'b':
                        stringBuilder.append('\b');
                        break;
                    case 'c':
                    case 'd':
                    case 'e':
                    case 'g':
                    case 'h':
                    case 'i':
                    case 'j':
                    case 'k':
                    case 'l':
                    case 'm':
                    case 'o':
                    case 'p':
                    case 'q':
                    case 's':
                    default:
                        stringBuilder.append(d);
                        break;
                    case 'f':
                        stringBuilder.append('\f');
                        break;
                    case 'n':
                        stringBuilder.append('\n');
                        break;
                    case 'r':
                        stringBuilder.append('\r');
                        break;
                    case 't':
                        stringBuilder.append('\t');
                        break;
                    case 'u':
                        stringBuilder.append(
                                (char) Integer.parseInt(this.s.substring(this.i, this.i + 4), 16));
                        this.i += 4;
                }
            }
        }
    }

    private Double number() {
        int ix = this.i;

        while (this.i < this.s.length() && "+-0123456789.eE".indexOf(this.s.charAt(this.i)) >= 0) {
            this.i++;
        }

        if (ix == this.i) {
            throw new IllegalStateException();
        } else {
            return Double.valueOf(this.s.substring(ix, this.i));
        }
    }

    private void expect(char c) {
        if (this.s.charAt(this.i++) != c) {
            throw new IllegalStateException();
        }
    }
}
