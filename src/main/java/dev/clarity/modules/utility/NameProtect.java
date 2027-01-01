package dev.clarity.modules.utility;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import dev.clarity.modules.ModuleBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.StringSplitter;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.chat.contents.PlainTextContents.LiteralContents;

public class NameProtect extends ModuleBase {
    private static NameProtect instance;
    private static String cachedReal;
    private static final Map<String, Integer> numbers = new HashMap<>();
    private static final Map<String, String> aliases = new ConcurrentHashMap<>();
    private static final long[] filter = new long[64];
    private static String aliasBase = "";
    private static String aliasOwn = "";
    private static String aliasSpoof = "";
    private static volatile boolean hiding;

    public NameProtect() {
        super("Name Protect", "Utility");
        instance = this;
    }

    public static NameProtect getInstance() {
        return instance;
    }

    public String getSpoofName() {
        String string = (String) this.getSetting("Spoof Name", "Player");
        return string != null && !string.isBlank() ? string : "Player";
    }

    private static String getRealName() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null) {
            return cachedReal;
        }

        try {
            if (minecraft.player != null) {
                return cachedReal = minecraft.player.getGameProfile().name();
            }

            if (minecraft.getUser() != null) {
                return cachedReal = minecraft.getUser().getName();
            }
        } catch (Throwable throwable) {
        }

        return cachedReal;
    }

    public static boolean isLocalPlayerName(String string) {
        if (string == null) {
            return false;
        }

        String string1 = getRealName();
        return string1 != null && string.equals(string1);
    }

    @Override
    public void onEnable() {
        this.refresh();
    }

    @Override
    public void onTick() {
        this.refresh();
    }

    @Override
    public void onDisable() {
        hiding = false;
        numbers.clear();
        aliases.clear();
        Arrays.fill(filter, 0L);
    }

    private void refresh() {
        if (!(Boolean) this.getSetting("Hide Others", false)) {
            hiding = false;
        } else {
            String string = (String) this.getSetting("Others Name", "Player");
            if (string == null || string.isBlank()) {
                string = "Player";
            }

            String string1 = this.getSpoofName();
            String string2 = getRealName();
            if (string2 == null) {
                string2 = "";
            }

            if (!string.equals(aliasBase)
                    || !string2.equals(aliasOwn)
                    || !string1.equals(aliasSpoof)) {
                aliasBase = string;
                aliasOwn = string2;
                aliasSpoof = string1;
                aliases.clear();
                Arrays.fill(filter, 0L);

                for (var entry : numbers.entrySet()) {
                    register((String) entry.getKey(), (Integer) entry.getValue());
                }
            }

            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.getConnection() != null) {
                for (PlayerInfo playerInfo : minecraft.getConnection().getOnlinePlayers()) {
                    String string3 = bare(playerInfo.getProfile().name());
                    if (string3 != null
                            && !numbers.containsKey(string3)
                            && !string3.equals(string2)) {
                        int i = numbers.size() + 1;
                        numbers.put(string3, i);
                        register(string3, i);
                    }
                }
            }

            hiding = true;
        }
    }

    private static void register(String string, int i) {
        if (!string.equals(aliasOwn)
                && !hasWord(aliasBase, string)
                && !hasWord(aliasSpoof, string)) {
            Map<String, String> map = aliases;
            String string3 = aliasBase;
            String string2 = String.valueOf(i);
            String string1 = String.valueOf(string3);
            map.put(string, string1 + " " + string2);
            int j = string.hashCode();
            filter[j >>> 6 & 63] = filter[j >>> 6 & 63] | 1L << j;
        }
    }

    private static boolean hasWord(String string, String string1) {
        for (long l = nextWord(string, 0); l >= 0L; l = nextWord(string, (int) l)) {
            if (string.substring((int) (l >>> 32), (int) l).equals(string1)) {
                return true;
            }
        }

        return false;
    }

    private static String bare(String string) {
        if (string == null) {
            return null;
        }

        int i = 0;
        int j = string.length();

        while (i < j && !wordChar(string.charAt(i))) {
            i++;
        }

        if (j - i < 3) {
            return null;
        }

        for (int k = i; k < j; k++) {
            if (!wordChar(string.charAt(k))) {
                return null;
            }
        }

        return i == 0 ? string : string.substring(i);
    }

    private static boolean wordChar(char c) {
        return c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z' || c >= '0' && c <= '9' || c == '_';
    }

    private static long nextWord(String string, int i) {
        int j = string.length();
        int k = i;

        while (k < j) {
            char c = string.charAt(k);
            if (c == 167) {
                k += 2;
            } else {
                if (wordChar(c)) {
                    int l = k;

                    while (k < j && wordChar(string.charAt(k))) {
                        k++;
                    }

                    return (long) l << 32 | k;
                }

                k++;
            }
        }

        return -1L;
    }

    private static long nextName(String string, int i) {
        for (long l = nextWord(string, i); l >= 0L; l = nextWord(string, (int) l)) {
            int j = (int) (l >>> 32);
            int k = (int) l;
            if (k - j >= 3) {
                int m = 0;

                for (int n = j; n < k; n++) {
                    m = 31 * m + string.charAt(n);
                }

                if ((filter[m >>> 6 & 63] & 1L << m) != 0L
                        && aliases.containsKey(string.substring(j, k))) {
                    return l;
                }
            }
        }

        return -1L;
    }

    private static String alias(String string, long l) {
        String string1 = (String) aliases.get(string.substring((int) (l >>> 32), (int) l));
        return string1 == null ? aliasBase : string1;
    }

    private static String hideOthers(String string) {
        long l = nextName(string, 0);
        if (l < 0L) {
            return string;
        }

        StringBuilder stringBuilder = new StringBuilder(string.length() + 16);
        int i = 0;

        while (l >= 0L) {
            stringBuilder.append(string, i, (int) (l >>> 32)).append(alias(string, l));
            i = (int) l;
            l = nextName(string, (int) l);
        }

        return stringBuilder.append(string, i, string.length()).toString();
    }

    private static Component hideOthers(Component component) {
        String string = component.getString();
        long l = nextName(string, 0);
        if (l < 0L) {
            return component;
        }

        MutableComponent mutableComponent = Component.empty();
        int[] i = new int[] {0};
        long[] m = new long[] {l};
        component.visitWithoutResult(
                (style, string2) -> {
                    int k = i[0];
                    int o = Math.min(string.length(), k + string2.length());
                    int p = k;

                    while (m[0] >= 0L && (int) (m[0] >>> 32) < o) {
                        int q = (int) (m[0] >>> 32);
                        int r = (int) m[0];
                        if (q > p) {
                            mutableComponent.append(
                                    Component.literal(string.substring(p, q)).setStyle(style));
                        }

                        if (q >= k) {
                            mutableComponent.append(
                                    Component.literal(alias(string, m[0])).setStyle(style));
                        }

                        p = Math.min(r, o);
                        if (r > o) {
                            break;
                        }

                        m[0] = nextName(string, r);
                    }

                    if (p < o) {
                        mutableComponent.append(
                                Component.literal(string.substring(p, o)).setStyle(style));
                    }

                    i[0] = o;
                    return Optional.empty();
                },
                Style.EMPTY);
        return mutableComponent;
    }

    public static boolean hidesNametag(Object object) {
        return active() && (hiding || object == Minecraft.getInstance().player);
    }

    public static Component tabName(String string, Component component) {
        if (!active() || string == null) {
            return component;
        }

        if (isLocalPlayerName(string)) {
            String string3 = instance.getSpoofName();
            if (component == null) {
                return Component.literal(string3);
            }

            String string2 = component.getString();
            return (Component)
                    (!string2.contains(string)
                            ? component
                            : Component.literal(string2.replace(string, string3))
                                    .withStyle(component.getStyle()));
        } else {
            if (!hiding) {
                return component;
            }

            if (component != null) {
                return hideOthers(component);
            }

            String string1 = hideOthers(string);
            return string1.equals(string) ? null : Component.literal(string1);
        }
    }

    public static String maybeReplace(String string, Object object) {
        String string1 = maybeReplace(string);
        if (string1 != string && object != null) {
            return object.getClass().getEnclosingClass() == StringSplitter.class ? string : string1;
        } else {
            return string1;
        }
    }

    public static String maybeReplace(String string) {
        if (string != null && !string.isEmpty()) {
            NameProtect nameProtect = instance;
            if (nameProtect != null && nameProtect.isEnabled()) {
                if (hiding) {
                    string = hideOthers(string);
                }

                String string1 = getRealName();
                return string1 != null && !string1.isEmpty() && string.contains(string1)
                        ? string.replace(string1, nameProtect.getSpoofName())
                        : string;
            } else {
                return string;
            }
        } else {
            return string;
        }
    }

    public static boolean active() {
        NameProtect nameProtect = instance;
        return nameProtect != null && nameProtect.isEnabled();
    }

    public static Component replaceInTree(Component component) {
        if (component == null) {
            return null;
        }

        NameProtect nameProtect = instance;
        if (nameProtect != null && nameProtect.isEnabled()) {
            if (hiding) {
                component = hideOthers(component);
            }

            String string = getRealName();
            if (string == null) {
                return component;
            }

            String string1 = nameProtect.getSpoofName();
            return replaceNode(component, string, string1);
        } else {
            return component;
        }
    }

    private static Component replaceNode(Component component, String string, String string1) {
        ComponentContents componentContents = component.getContents();
        List<Component> list = component.getSiblings();
        boolean bl = false;
        Object object = componentContents;
        if (componentContents instanceof LiteralContents literalContents) {
            String string2 = literalContents.text();
            if (string2.contains(string)) {
                object = new LiteralContents(string2.replace(string, string1));
                bl = true;
            }
        } else if (componentContents instanceof TranslatableContents translatableContents) {
            Object[] objects1 = translatableContents.getArgs();
            Object[] objects = null;

            for (int i = 0; i < objects1.length; i++) {
                Object object1 = objects1[i];
                if (object1 instanceof Component component1) {
                    Component component2 = replaceNode(component1, string, string1);
                    if (component2 != component1) {
                        if (objects == null) {
                            objects = (Object[]) objects1.clone();
                        }

                        objects[i] = component2;
                        bl = true;
                    }
                } else if (object1 instanceof String string3 && string3.contains(string)) {
                    if (objects == null) {
                        objects = (Object[]) objects1.clone();
                    }

                    objects[i] = string3.replace(string, string1);
                    bl = true;
                }
            }

            if (objects != null) {
                object =
                        new TranslatableContents(
                                translatableContents.getKey(),
                                translatableContents.getFallback(),
                                objects);
            }
        } else {
            String string4 = component.getString();
            if (string4 != null && string4.contains(string)) {
                object = new LiteralContents(string4.replace(string, string1));
                bl = true;
                list = List.of();
            }
        }

        List<Component> list1 = list;
        if (!list.isEmpty()) {
            ArrayList<Component> arrayList = null;

            for (int j = 0; j < list.size(); j++) {
                Component component3 = (Component) list.get(j);
                Component component5 = replaceNode(component3, string, string1);
                if (component5 != component3) {
                    if (arrayList == null) {
                        arrayList = new ArrayList<>(list);
                    }

                    arrayList.set(j, component5);
                    bl = true;
                }
            }

            if (arrayList != null) {
                list1 = arrayList;
            }
        }

        if (!bl) {
            return component;
        }

        MutableComponent mutableComponent =
                MutableComponent.create((ComponentContents) object).withStyle(component.getStyle());

        for (Component component4 : (Iterable<Component>) list1) {
            mutableComponent.append(component4);
        }

        return mutableComponent;
    }
}
