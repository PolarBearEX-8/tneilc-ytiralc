package dev.clarity.script;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record Header(
        String name,
        String author,
        String description,
        String version,
        Set<Perm> permissions,
        Set<String> sites,
        List<String> problems) {
    private static final Pattern LINE = Pattern.compile("^--\\s*@(\\w+)\\s*(.*)$");
    private static final Pattern SITE = Pattern.compile("^(?=.{4,100}$)([a-z0-9]([a-z0-9-]{0,61}[a-z0-9])?\\.)+[a-z]{2,24}$");

    public static Header parse(String string, String string1) {
        String string2 = string1;
        String string3 = "";
        String string4 = "";
        String string5 = "1";
        var enumSet = EnumSet.noneOf(Perm.class);
        LinkedHashSet<String> linkedHashSet = new LinkedHashSet<>();
        ArrayList<String> arrayList = new ArrayList<>();
        int i = 0;

        for (String string6 : string.split("\n", 80)) {
            if (++i >= 80) {
                break;
            }

            String string7 = string6.trim();
            if (!string7.isEmpty()) {
                if (!string7.startsWith("--")) {
                    break;
                }

                Matcher matcher = LINE.matcher(string7);
                if (matcher.matches()) {
                    String string8 = matcher.group(2).trim();
                    switch (matcher.group(1).toLowerCase(Locale.ROOT)) {
                        case "name":
                            if (!string8.isEmpty()) {
                                string2 = cut(string8, 40);
                            }
                            break;
                        case "author":
                            string3 = cut(string8, 32);
                            break;
                        case "description":
                            string4 = cut(string8, 300);
                            break;
                        case "version":
                            string5 = cut(string8, 16);
                            break;
                        case "permission", "permissions":
                            for (String string12 :
                                    string8.toLowerCase(Locale.ROOT).split("[,\\s]+")) {
                                if (!string12.isEmpty()) {
                                    Perm perm = Perm.of(string12);
                                    if (perm == null) {
                                        String string10 = String.valueOf(string12);
                                        arrayList.add("There is no permission called " + string10);
                                    } else {
                                        enumSet.add(perm);
                                    }
                                }
                            }
                            break;
                        case "site", "sites":
                            for (String string9 :
                                    string8.toLowerCase(Locale.ROOT).split("[,\\s]+")) {
                                if (!string9.isEmpty()) {
                                    if (SITE.matcher(string9).matches()
                                            && linkedHashSet.size() < 10) {
                                        linkedHashSet.add(string9);
                                    } else {
                                        String string11 = String.valueOf(string9);
                                        arrayList.add(string11 + " is not a valid site");
                                    }
                                }
                            }

                        default:
                            break;
                    }
                }
            }
        }

        if (enumSet.contains(Perm.WEB) && linkedHashSet.isEmpty()) {
            arrayList.add("The web permission needs a line like: --@site api.example.com");
        }

        if (!linkedHashSet.isEmpty()) {
            enumSet.add(Perm.WEB);
        }

        return new Header(string2, string3, string4, string5, enumSet, linkedHashSet, arrayList);
    }

    private static String cut(String string, int i) {
        string = string.replaceAll("\\p{Cntrl}|§.", "");
        return string.length() > i ? string.substring(0, i) : string;
    }
}
