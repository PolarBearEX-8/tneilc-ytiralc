package dev.clarity.nvg;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import dev.clarity.modules.utility.NameProtect;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

public final class McText {
    private static final String OBF = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

    private McText() {}

    public static List runs(Component component, int i) {
        ArrayList arrayList = new ArrayList<>();
        if (component == null) {
            return arrayList;
        }

        component = NameProtect.replaceInTree(component);
        component.visitWithoutResult(
                (style, string) -> {
                    legacy(string, style, i, arrayList);
                    return Optional.empty();
                },
                Style.EMPTY);
        return arrayList;
    }

    private static void legacy(String string, Style style, int i, List list) {
        Style style1 = style;
        StringBuilder stringBuilder = new StringBuilder();

        for (int j = 0; j < string.length(); j++) {
            char c = string.charAt(j);
            if (c == 167 && j + 1 < string.length()) {
                if (stringBuilder.length() > 0) {
                    list.add(run(stringBuilder.toString(), style1, i));
                    stringBuilder.setLength(0);
                }

                ChatFormatting chatFormatting =
                        ChatFormatting.getByCode(Character.toLowerCase(string.charAt(j + 1)));
                if (chatFormatting != null) {
                    style1 =
                            chatFormatting == ChatFormatting.RESET
                                    ? style
                                    : style1.applyLegacyFormat(chatFormatting);
                }

                j++;
            } else {
                stringBuilder.append(c);
            }
        }

        if (stringBuilder.length() > 0) {
            list.add(run(stringBuilder.toString(), style1, i));
        }
    }

    private static McText.Run run(String string, Style style, int i) {
        TextColor textColor = style.getColor();
        int j = textColor != null ? textColor.getValue() & 16777215 : i;
        return new McText.Run(
                string,
                j,
                style.isBold(),
                style.isItalic(),
                style.isUnderlined(),
                style.isStrikethrough(),
                style.isObfuscated(),
                style);
    }

    public static String plain(List<McText.Run> list) {
        StringBuilder stringBuilder = new StringBuilder();

        for (McText.Run run : (Iterable<McText.Run>) list) {
            stringBuilder.append(run.text());
        }

        return stringBuilder.toString();
    }

    public static String[] faces(String string) {
        String string1 = ClarityFonts.key(string);
        if ("inter".equals(string1)) {
            return new String[] {"inter", "inter-med", "inter-sb"};
        }

        String[] strings = new String[] {string1, null, null};
        String string2 = String.valueOf(string1);
        strings[1] = string2 + "-med";
        String string3 = String.valueOf(string1);
        strings[2] = string3 + "-sb";
        return strings;
    }

    private static String shown(McText.Run run) {
        if (!run.obfuscated()) {
            return run.text();
        }

        StringBuilder stringBuilder = new StringBuilder();
        long l = System.nanoTime() / 60000000L;

        for (int i = 0; i < run.text().length(); i++) {
            char c = run.text().charAt(i);
            stringBuilder.append(
                    c == ' '
                            ? ' '
                            : "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
                                    .charAt(
                                            Math.floorMod(
                                                    l * 31L + i * 7919L, "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789".length())));
        }

        return stringBuilder.toString();
    }

    public static float width(long l, String[] strings, float f, List list) {
        float g = 0.0F;

        for (McText.Run run : (Iterable<McText.Run>) list) {
            g +=
                    ClarityDraw.textWidth(
                            l, run.bold() ? strings[2] : strings[0], f, 0.0F, run.text());
        }

        return g;
    }

    public static float draw(
            long l,
            String[] strings,
            float f,
            List list,
            float g,
            float h,
            float i,
            boolean bl,
            List<McText.Hit> list1) {
        int j = Math.round(Math.max(0.0F, Math.min(1.0F, i)) * 255.0F);
        if (j <= 0) {
            return g + width(l, strings, f, list);
        }

        for (McText.Run run : (Iterable<McText.Run>) list) {
            String string = run.bold() ? strings[2] : strings[0];
            String string1 = shown(run);
            float k = ClarityDraw.textWidth(l, string, f, 0.0F, run.text());
            if (bl) {
                ClarityDraw.text(
                        l,
                        string,
                        f,
                        0.0F,
                        j * 3 / 5 << 24,
                        17,
                        g + f * 0.07F,
                        h + f * 0.07F,
                        string1,
                        0.0F);
            }

            ClarityDraw.text(l, string, f, 0.0F, j << 24 | run.rgb(), 17, g, h, string1);
            if (run.underline()) {
                ClarityDraw.fillRRect(
                        l,
                        g,
                        h + f * 0.45F,
                        k,
                        Math.max(0.8F, f * 0.07F),
                        0.0F,
                        j << 24 | run.rgb());
            }

            if (run.strike()) {
                ClarityDraw.fillRRect(
                        l,
                        g,
                        h - f * 0.02F,
                        k,
                        Math.max(0.8F, f * 0.07F),
                        0.0F,
                        j << 24 | run.rgb());
            }

            if (list1 != null) {
                list1.add(new McText.Hit(g, h - f * 0.6F, k, f * 1.2F, run.style()));
            }

            g += k;
        }

        return g;
    }

    public static List<List<McText.Run>> wrap(long l, String[] strings, float f, List list, float g) {
        ArrayList<List<McText.Run>> arrayList = new ArrayList<>();
        ArrayList<McText.Run> arrayList1 = new ArrayList<>();
        float h = 0.0F;

        for (McText.Run run : (Iterable<McText.Run>) list) {
            String string = run.bold() ? strings[2] : strings[0];
            String[] strings1 = run.text().split("(?<=\\n)|(?<= )");

            for (String string1 : strings1) {
                boolean bl = string1.endsWith("\n");
                String string2 = bl ? string1.substring(0, string1.length() - 1) : string1;
                float i = ClarityDraw.textWidth(l, string, f, 0.0F, string2);
                if (h + i > g && h > 0.0F) {
                    arrayList.add(arrayList1);
                    arrayList1 = new ArrayList<>();
                    h = 0.0F;
                    string2 = string2.stripLeading();
                    i = ClarityDraw.textWidth(l, string, f, 0.0F, string2);
                }

                while (i > g && string2.length() > 1) {
                    int j = string2.length();

                    while (j > 1
                            && ClarityDraw.textWidth(l, string, f, 0.0F, string2.substring(0, j))
                                    > g - h) {
                        j--;
                    }

                    arrayList1.add(with(run, string2.substring(0, j)));
                    arrayList.add(arrayList1);
                    arrayList1 = new ArrayList<>();
                    h = 0.0F;
                    string2 = string2.substring(j);
                    i = ClarityDraw.textWidth(l, string, f, 0.0F, string2);
                }

                if (!string2.isEmpty()) {
                    arrayList1.add(with(run, string2));
                    h += i;
                }

                if (bl) {
                    arrayList.add(arrayList1);
                    arrayList1 = new ArrayList<>();
                    h = 0.0F;
                }
            }
        }

        if (!arrayList1.isEmpty() || arrayList.isEmpty()) {
            arrayList.add(arrayList1);
        }

        return arrayList;
    }

    private static McText.Run with(McText.Run run, String string) {
        return new McText.Run(
                string,
                run.rgb(),
                run.bold(),
                run.italic(),
                run.underline(),
                run.strike(),
                run.obfuscated(),
                run.style());
    }

    public record Hit(float x, float y, float w, float h, Style style) {}

    public record Run(
            String text,
            int rgb,
            boolean bold,
            boolean italic,
            boolean underline,
            boolean strike,
            boolean obfuscated,
            Style style) {}
}
