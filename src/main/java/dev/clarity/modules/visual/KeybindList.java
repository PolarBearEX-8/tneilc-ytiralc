package dev.clarity.modules.visual;

import java.util.ArrayList;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import dev.clarity.config.ClarityConfig;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.ModuleRegistry;

public class KeybindList extends ModuleBase {
    public static KeybindList INSTANCE;

    public KeybindList() {
        super("Keybind List", "HUD");
        INSTANCE = this;
    }

    private static float clamp(float f, float g, float h) {
        return f < g ? g : (f > h ? h : f);
    }

    public boolean showTitle() {
        return (Boolean) this.getSetting("Title", true);
    }

    public String titleText() {
        return (String) this.getSetting("Title Text", "Keybinds");
    }

    public String titleAlign() {
        return (String) this.getSetting("Title Align", "Left");
    }

    public String titleColor() {
        return (String) this.getSetting("Title Color", "Accent");
    }

    public boolean titleSeparator() {
        return (Boolean) this.getSetting("Title Separator", true);
    }

    public boolean onlyEnabled() {
        return (Boolean) this.getSetting("Only Enabled", false);
    }

    public boolean showHoldBinds() {
        return (Boolean) this.getSetting("Show Hold Binds", true);
    }

    public String sort() {
        return (String) this.getSetting("Sort", "Name");
    }

    public boolean reverseSort() {
        return (Boolean) this.getSetting("Reverse Sort", false);
    }

    public int maxRows() {
        return Math.round(clamp((Float) this.getSetting("Max Rows", 20.0F), 1.0F, 30.0F));
    }

    public boolean showBindMode() {
        return (Boolean) this.getSetting("Show Bind Mode", false);
    }

    public String indicator() {
        return (String) this.getSetting("Indicator", "Bar");
    }

    public boolean indicatorRight() {
        return "Right".equals(this.getSetting("Indicator Side", "Left"));
    }

    public boolean showWhenOff() {
        return (Boolean) this.getSetting("Show When Off", false);
    }

    public String statusColors() {
        return (String) this.getSetting("Status Colors", "Accent");
    }

    public String onColor() {
        return (String) this.getSetting("On Color", "#3BD67A");
    }

    public String offColor() {
        return (String) this.getSetting("Off Color", "#FF5470");
    }

    public String enabledStyle() {
        return (String) this.getSetting("Enabled Style", "Brighten");
    }

    public float disabledOpacity() {
        return clamp((Float) this.getSetting("Disabled Opacity", 0.6F), 0.1F, 1.0F);
    }

    public String keyStyle() {
        return (String) this.getSetting("Key Style", "Pill");
    }

    public String keyColor() {
        return (String) this.getSetting("Key Color", "Accent");
    }

    public String keyCustomColor() {
        return (String) this.getSetting("Key Custom Color", "#7AA2F7");
    }

    public String keyCase() {
        return (String) this.getSetting("Key Case", "Upper");
    }

    public boolean keyLeft() {
        return "Left".equals(this.getSetting("Key Position", "Right"));
    }

    public boolean keyUniform() {
        return "Uniform".equals(this.getSetting("Key Width", "Fit"));
    }

    public boolean dimDisabledKeys() {
        return (Boolean) this.getSetting("Dim Disabled Keys", true);
    }

    public float nameSize() {
        return clamp((Float) this.getSetting("Name Size", 12.0F), 8.0F, 20.0F);
    }

    public float keySize() {
        return clamp((Float) this.getSetting("Key Size", 11.0F), 8.0F, 20.0F);
    }

    public float titleSize() {
        return clamp((Float) this.getSetting("Title Size", 13.0F), 8.0F, 24.0F);
    }

    public String nameWeight() {
        return (String) this.getSetting("Name Weight", "Medium");
    }

    public float rowHeight() {
        return clamp((Float) this.getSetting("Row Height", 20.0F), 12.0F, 40.0F);
    }

    public float rowGap() {
        return clamp((Float) this.getSetting("Row Gap", 0.0F), 0.0F, 10.0F);
    }

    public float padding() {
        return clamp((Float) this.getSetting("Padding", 10.0F), 2.0F, 24.0F);
    }

    public float columnGap() {
        return clamp((Float) this.getSetting("Column Gap", 16.0F), 4.0F, 48.0F);
    }

    public float minWidth() {
        return clamp((Float) this.getSetting("Min Width", 0.0F), 0.0F, 400.0F);
    }

    public String rowBackground() {
        return (String) this.getSetting("Row Background", "None");
    }

    public float rowRadius() {
        return clamp((Float) this.getSetting("Row Radius", 5.0F), 0.0F, 12.0F);
    }

    public float rowOpacity() {
        return clamp((Float) this.getSetting("Row Opacity", 0.12F), 0.02F, 1.0F);
    }

    public boolean animate() {
        return (Boolean) this.getSetting("Animate", true);
    }

    public float animSpeed() {
        return clamp((Float) this.getSetting("Animation Speed", 1.0F), 0.2F, 3.0F);
    }

    public String anchor() {
        return (String) this.getSetting("Anchor", "Top Left");
    }

    public int offsetX() {
        return (Integer) this.getSetting("X Offset", 12);
    }

    public int offsetY() {
        return (Integer) this.getSetting("Y Offset", 48);
    }

    public List<KeybindList.Row> previewRows() {
        ArrayList<KeybindList.Row> arrayList = new ArrayList<>();
        arrayList.add(new KeybindList.Row("Kill Aura", "R", "toggle", true));
        arrayList.add(new KeybindList.Row("Sprint", "G", "toggle", true));
        arrayList.add(new KeybindList.Row("Zoom", "C", "hold", false));
        arrayList.add(new KeybindList.Row("Freelook", "Left Alt", "hold", false));
        return arrayList;
    }

    public List<KeybindList.Row> rows() {
        Map<String, String> map = ClarityConfig.getKeybinds();
        boolean bl = this.onlyEnabled();
        boolean bl1 = this.showHoldBinds();
        ArrayList<KeybindList.Row> arrayList = new ArrayList<>();

        for (var entry : map.entrySet()) {
            String string = (String) entry.getKey();
            ModuleBase moduleBase = ModuleRegistry.get(string);
            boolean bl2 =
                    moduleBase != null ? moduleBase.isEnabled() : ClarityConfig.isEnabled(string);
            if (!bl || bl2) {
                String string1 = bindMode(string);
                if (bl1 || !"hold".equals(string1)) {
                    arrayList.add(
                            new KeybindList.Row(string, (String) entry.getValue(), string1, bl2));
                }
            }
        }

        String string2 = this.sort();
        Comparator<KeybindList.Row> comparator = (row, row1) -> row.name.compareToIgnoreCase(row1.name);
        switch (string2) {
            case "Key":
                arrayList.sort(
                        (row, row1) -> {
                            int j = row.key.compareToIgnoreCase(row1.key);
                            return j != 0 ? j : comparator.compare(row, row1);
                        });
                break;
            case "Length":
                arrayList.sort(
                        (row, row1) -> {
                            int j = Integer.compare(row1.name.length(), row.name.length());
                            return j != 0 ? j : comparator.compare(row, row1);
                        });
                break;
            case "Enabled First":
                arrayList.sort(
                        (row, row1) -> {
                            int j = Boolean.compare(row1.on, row.on);
                            return j != 0 ? j : comparator.compare(row, row1);
                        });
                break;
            default:
                arrayList.sort(comparator);
        }

        if (this.reverseSort()) {
            Collections.reverse(arrayList);
        }

        int i = this.maxRows();
        return arrayList.size() > i ? new ArrayList<>(arrayList.subList(0, i)) : arrayList;
    }

    private static String bindMode(String string) {
        try {
            JsonObject jsonObject = ClarityConfig.getCurrent().getAsJsonObject(string);
            if (jsonObject == null) {
                return "toggle";
            }

            JsonElement jsonElement = jsonObject.get("bindMode");
            if (jsonElement != null && jsonElement.isJsonPrimitive()) {
                return jsonElement.getAsString().toLowerCase(Locale.ROOT);
            }
        } catch (Exception exception) {
        }

        return "toggle";
    }

    public static final class Row {
        public final String name;
        public final String key;
        public final String mode;
        public final boolean on;

        Row(String string, String string1, String string2, boolean bl) {
            this.name = string;
            this.key = string1;
            this.mode = string2;
            this.on = bl;
        }
    }
}
