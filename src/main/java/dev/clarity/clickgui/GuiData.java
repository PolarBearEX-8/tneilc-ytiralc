package dev.clarity.clickgui;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import dev.clarity.util.ClResource;

public final class GuiData {
    public final List<GuiData.Entry> blocks = new ArrayList<>();
    public final List<GuiData.Entry> allItems = new ArrayList<>();
    public final LinkedHashMap<String, List<GuiData.Module>> categories = new LinkedHashMap<>();
    public final Map<String, GuiData.Module> modules = new LinkedHashMap<>();
    public final LinkedHashMap<String, List> themes = new LinkedHashMap<>();
    public final List<String> capes = new ArrayList<>();
    public final Set<String> defaultOn = new HashSet<>();
    private final Set<String> addedCategories = new HashSet<>();
    private static GuiData cached;

    public GuiData.Module add(String string, String string1, String string2) {
        GuiData.Module module = new GuiData.Module(string, string1, string2);
        if (!this.categories.containsKey(string2)) {
            this.categories.put(string2, new ArrayList<>());
            this.addedCategories.add(string2);
        }

        (this.categories.get(string2)).add(module);
        this.modules.put(string, module);
        return module;
    }

    public void remove(GuiData.Module module) {
        this.modules.remove(module.name, module);
        List list = this.categories.get(module.category);
        if (list != null) {
            list.remove(module);
            if (list.isEmpty() && this.addedCategories.remove(module.category)) {
                this.categories.remove(module.category);
            }
        }
    }

    public static synchronized GuiData get() {
        if (cached == null) {
            cached = load(readHtml());
        }

        return cached;
    }

    public static String readHtml() {
        try (InputStream inputStream = ClResource.stream(GuiData.class, "/assets/clarity/Clarity.html")) {
            return inputStream == null
                    ? ""
                    : new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (Exception exception) {
            return "";
        }
    }

    public static GuiData load(String string) {
        GuiData guiData = new GuiData();
        Object object = JsLiteral.after(string, "const categories=");
        Object object1 = JsLiteral.after(string, "const moduleSettings=");
        Object object2 = JsLiteral.after(string, "const themes=");
        Object object3 = JsLiteral.after(string, "const CAPES=");
        Map map = object1 instanceof Map map1 ? map1 : Map.of();
        if (object instanceof Map map2) {
            for (Map.Entry entry : (Set<Map.Entry>) map2.entrySet()) {
                String string1 = String.valueOf(entry.getKey());
                ArrayList<GuiData.Module> arrayList = new ArrayList<>();
                if (entry.getValue() instanceof List list) {
                    for (Object object4 : list) {
                        if (object4 instanceof List list1 && !list1.isEmpty()) {
                            String string2 = String.valueOf(list1.get(0));
                            String string3 = list1.size() > 1 ? String.valueOf(list1.get(1)) : "";
                            GuiData.Module module = new GuiData.Module(string2, string3, string1);
                            Object object5 = map.get(string2);
                            if (object5 instanceof List) {
                                for (Object object6 : (List) object5) {
                                    if (object6 instanceof List list2 && list2.size() >= 2) {
                                        module.settings.add(new GuiData.Setting(list2));
                                    }
                                }
                            }

                            arrayList.add(module);
                            guiData.modules.put(string2, module);
                        }
                    }
                }

                guiData.categories.put(string1, arrayList);
            }
        }

        if (object2 instanceof Map map3) {
            for (Map.Entry entry1 : (Set<Map.Entry>) map3.entrySet()) {
                ArrayList<String> arrayList1 = new ArrayList<>();
                Object object9 = entry1.getValue();
                if (object9 instanceof List) {
                    for (Object object11 : (List) object9) {
                        arrayList1.add(String.valueOf(object11));
                    }
                }

                if (arrayList1.size() >= 5) {
                    guiData.themes.put(String.valueOf(entry1.getKey()), arrayList1);
                }
            }
        }

        Matcher matcher = Pattern.compile("state\\[\"([^\"]+)\"\\]\\.enabled\\s*=\\s*true").matcher(string);

        while (matcher.find()) {
            guiData.defaultOn.add(matcher.group(1));
        }

        Object object7 = JsLiteral.after(string, "const BLOCKS = ");
        Object object8 = JsLiteral.after(string, "const ITEMS = ");
        if (object8 instanceof List) {
            for (Object object12 : (List) object8) {
                if (object12 instanceof Map map4 && map4.get("id") != null) {
                    guiData.allItems.add(
                            new GuiData.Entry(
                                    String.valueOf(map4.get("id")),
                                    String.valueOf(map4.get("name")),
                                    String.valueOf(map4.get("group"))));
                }
            }
        }

        if (object7 instanceof List) {
            for (Object object13 : (List) object7) {
                if (object13 instanceof Map map5 && map5.get("id") != null) {
                    GuiData.Entry entry2 =
                            new GuiData.Entry(
                                    String.valueOf(map5.get("id")),
                                    String.valueOf(map5.get("name")),
                                    String.valueOf(map5.get("group")));
                    guiData.blocks.add(entry2);
                    List<GuiData.Entry> list3 = guiData.allItems;
                    String string4 = String.valueOf(entry2.group());
                    list3.add(new GuiData.Entry(entry2.id(), entry2.name(), "Blocks / " + string4));
                }
            }
        }

        if (object3 instanceof List) {
            for (Object object10 : (List) object3) {
                if (object10 instanceof Map map6 && map6.get("id") != null) {
                    guiData.capes.add(String.valueOf(map6.get("id")));
                }
            }
        }

        return guiData;
    }

    static String str(List list, int i) {
        return list.size() > i && list.get(i) != null ? String.valueOf(list.get(i)) : "";
    }

    static Map cast(Map map) {
        return map;
    }

    public record Entry(String id, String name, String group) {}

    public static final class Module {
        public final String name;
        public final String description;
        public final String category;
        public final List<GuiData.Setting> settings = new ArrayList<>();

        Module(String string, String string1, String string2) {
            this.name = string;
            this.description = string1;
            this.category = string2;
        }
    }

    public static final class Setting {
        public final String name;
        public final String type;
        public final List raw;
        public final Map meta;

        public static GuiData.Setting of(List list) {
            return new GuiData.Setting(list);
        }

        Setting(List list) {
            this.raw = list;
            this.name = GuiData.str(list, 0);
            this.type = GuiData.str(list, 1);
            this.meta =
                    (list.isEmpty() ? null : list.get(list.size() - 1)) instanceof Map map
                                    && list.size() > 2
                            ? GuiData.cast(map)
                            : null;
        }

        public Object arg(int i) {
            return this.raw.size() > i ? this.raw.get(i) : null;
        }

        public double num(int i, double d) {
            return this.arg(2) instanceof List list
                            && list.size() > i
                            && list.get(i) instanceof Number number
                    ? number.doubleValue()
                    : d;
        }

        public List<String> options() {
            Object object = this.arg(2);
            ArrayList<String> arrayList = new ArrayList<>();
            if (object instanceof List) {
                for (Object object1 : (List) object) {
                    if (object1 != null) {
                        arrayList.add(String.valueOf(object1));
                    }
                }
            }

            return arrayList;
        }

        public Map<String, List<String>> groups() {
            if (this.meta != null && this.meta.get("groups") instanceof Map map) {
                LinkedHashMap<String, List<String>> linkedHashMap = new LinkedHashMap<>();

                for (Map.Entry entry : (Set<Map.Entry>) map.entrySet()) {
                    ArrayList<String> arrayList = new ArrayList<>();
                    Object object = entry.getValue();
                    if (object instanceof List) {
                        for (Object object1 : (List) object) {
                            arrayList.add(String.valueOf(object1));
                        }
                    }

                    linkedHashMap.put(String.valueOf(entry.getKey()), arrayList);
                }

                return linkedHashMap;
            } else {
                return null;
            }
        }

        public Object defaultValue() {
            return switch (this.type) {
                case "range" ->
                        this.num(2, 0.0);
                case "check" ->
                        this.arg(2) instanceof Boolean boolean_ ? boolean_ : Boolean.FALSE;
                case "select" ->
                        this.arg(3) != null
                                ? String.valueOf(this.arg(3))
                                : (this.options().isEmpty() ? "" : this.options().get(0));
                case "multiselect" ->
                        this.arg(3) instanceof List list ? new ArrayList<>(list) : new ArrayList<>();
                case "blockpicker", "itempicker" ->
                        new ArrayList<>();
                default ->
                        this.arg(2) != null && !(this.arg(2) instanceof Map)
                                ? (this.arg(2) instanceof List ? "" : String.valueOf(this.arg(2)))
                                : "";
            };
        }

        public String placeholder() {
            return this.arg(3) instanceof String string ? string : "";
        }

    }
}
