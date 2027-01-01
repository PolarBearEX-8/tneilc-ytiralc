package dev.clarity.alts;

import java.util.Map;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map.Entry;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public final class AltImport {
    private static final Pattern ACCOUNT_LINE = Pattern.compile("^\\s*\\[([^\\]]+)\\].*?mctoken:\\s*([A-Za-z0-9._-]+)", 2);
    private static final Pattern REFRESH_LINE = Pattern.compile("^#\\s*RefreshToken:\\s*(\\S+)", 2);
    private static final Pattern JWT = Pattern.compile("eyJ[A-Za-z0-9._-]+\\.[A-Za-z0-9._-]+\\.[A-Za-z0-9._-]+");

    private AltImport() {}

    public static List<AltImport.Pending> parse(Path path) throws Exception {
        if (Files.isDirectory(path)) {
            return fromFolder(path);
        }

        String string = path.getFileName().toString().toLowerCase(Locale.ROOT);
        return string.endsWith(".zip")
                ? fromZip(path)
                : fromText(
                        stem(path.getFileName().toString()),
                        Files.readString(path, StandardCharsets.UTF_8));
    }

    private static List<AltImport.Pending> fromZip(Path path) throws Exception {
        try (FileSystem fileSystem = FileSystems.newFileSystem(path, (ClassLoader) null)) {
            LinkedHashMap<String, AltImport.Pending> linkedHashMap = new LinkedHashMap<>();
            HashMap<String, String> hashMap = new HashMap<>();

            for (Path path1 : fileSystem.getRootDirectories()) {
                try (Stream<Path> stream = Files.walk(path1)) {
                    for (Path path2 : (Iterable<Path>) stream::iterator) {
                        if (Files.isRegularFile(path2)) {
                            String string = path2.getFileName().toString().toLowerCase(Locale.ROOT);
                            if (string.endsWith(".txt")) {
                                String string1 = read(path2);
                                if (string.equals("accounts.txt") || string1.contains("mctoken:")) {
                                    for (AltImport.Pending pending : parseAccounts(string1)) {
                                        linkedHashMap.merge(
                                                key(pending.name),
                                                pending,
                                                AltImport::mergePending);
                                    }
                                }

                                String string2 = findRefresh(string1);
                                if (!string2.isEmpty()) {
                                    hashMap.put(key(stem(path2.getFileName().toString())), string2);
                                }
                            }
                        }
                    }
                }
            }

            for (var entry : hashMap.entrySet()) {
                AltImport.Pending pending1 = (AltImport.Pending) linkedHashMap.get(entry.getKey());
                if (pending1 == null) {
                    pending1 = new AltImport.Pending();
                    pending1.name = (String) entry.getKey();
                    linkedHashMap.put((String) entry.getKey(), pending1);
                }

                if (pending1.refreshToken.isEmpty()) {
                    pending1.refreshToken = (String) entry.getValue();
                }
            }

            return new ArrayList<>(linkedHashMap.values());
        }
    }

    private static List<AltImport.Pending> fromFolder(Path path) throws Exception {
        LinkedHashMap<String, AltImport.Pending> linkedHashMap = new LinkedHashMap<>();

        try (Stream<Path> stream = Files.walk(path)) {
            ArrayList<Path> arrayList = new ArrayList<>();

            for (Path path1 : (Iterable<Path>) stream::iterator) {
                if (Files.isRegularFile(path1)) {
                    arrayList.add(path1);
                }
            }

            for (Path path2 : arrayList) {
                if (path2.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".txt")) {
                    String string = Files.readString(path2, StandardCharsets.UTF_8);

                    for (AltImport.Pending pending : parseAccounts(string)) {
                        linkedHashMap.merge(key(pending.name), pending, AltImport::mergePending);
                    }

                    String string1 = findRefresh(string);
                    if (!string1.isEmpty()) {
                        AltImport.Pending pending1 =
                                linkedHashMap.computeIfAbsent(
                                        key(stem(path2.getFileName().toString())),
                                        string2 -> {
                                            AltImport.Pending pending2 = new AltImport.Pending();
                                            pending2.name = string2;
                                            return pending2;
                                        });
                        if (pending1.refreshToken.isEmpty()) {
                            pending1.refreshToken = string1;
                        }
                    }
                }
            }
        }

        return new ArrayList<>(linkedHashMap.values());
    }

    private static List<AltImport.Pending> fromText(String string, String string1) {
        List<AltImport.Pending> list = parseAccounts(string1);
        if (!list.isEmpty()) {
            return list;
        }

        AltImport.Pending pending = new AltImport.Pending();
        pending.name = string;
        pending.refreshToken = findRefresh(string1);
        if (pending.refreshToken.isEmpty()) {
            String string2 = string1.trim();
            if (string2.startsWith("M.")) {
                pending.refreshToken = string2.split("\\s")[0];
            } else {
                Matcher matcher = JWT.matcher(string1);
                if (matcher.find()) {
                    pending.mcToken = matcher.group();
                }
            }
        }

        return pending.mcToken.isEmpty() && pending.refreshToken.isEmpty()
                ? List.of()
                : List.of(pending);
    }

    private static List<AltImport.Pending> parseAccounts(String string) {
        ArrayList<AltImport.Pending> arrayList = new ArrayList<>();

        for (String string1 : string.split("\\r?\\n")) {
            Matcher matcher = ACCOUNT_LINE.matcher(string1);
            if (matcher.find()) {
                AltImport.Pending pending = new AltImport.Pending();
                pending.name = matcher.group(1).trim();
                pending.mcToken = matcher.group(2).trim();
                Matcher matcher1 = REFRESH_LINE.matcher(string1);
                if (matcher1.find()) {
                    pending.refreshToken = matcher1.group(1);
                }

                arrayList.add(pending);
            }
        }

        return arrayList;
    }

    private static String findRefresh(String string) {
        for (String string1 : string.split("\\r?\\n")) {
            Matcher matcher = REFRESH_LINE.matcher(string1);
            if (matcher.find()) {
                return matcher.group(1);
            }
        }

        return "";
    }

    private static AltImport.Pending mergePending(
            AltImport.Pending pending, AltImport.Pending pending1) {
        if (pending.mcToken.isEmpty()) {
            pending.mcToken = pending1.mcToken;
        }

        if (pending.refreshToken.isEmpty()) {
            pending.refreshToken = pending1.refreshToken;
        }

        return (AltImport.Pending) pending;
    }

    public static int run(Path path, AltImport.Progress progress, Consumer<String> consumer) {
        List<AltImport.Pending> list;
        try {
            list = parse(path);
        } catch (Throwable throwable) {
            consumer.accept("Couldn't read that file");
            return 0;
        }

        if (list.isEmpty()) {
            consumer.accept("No accounts found in that file");
            return 0;
        }

        int i = 0;
        int j = list.size();

        for (int k = 0; k < j; k++) {
            AltImport.Pending pending = (AltImport.Pending) list.get(k);
            int l = k + 1;
            String string4;
            if (pending.name.isEmpty()) {
                string4 = "";
            } else {
                String string = String.valueOf(pending.name);
                string4 = " · " + string;
            }

            String string3 = String.valueOf(string4);
            String string2 = String.valueOf(j);
            String string1 = String.valueOf(l);
            progress.step("Importing " + string1 + "/" + string2 + string3);
            AltStore.Alt alt = resolve(pending, string5 -> {});
            if (alt != null) {
                if (!pending.refreshToken.isEmpty() && alt.refreshToken.isEmpty()) {
                    alt.refreshToken = pending.refreshToken;
                    alt.clientId = "00000000402b5328";
                    alt.source = "microsoft";
                }

                AltStore.put(alt);
                i++;
            }
        }

        return i;
    }

    private static AltStore.Alt resolve(AltImport.Pending pending, Consumer<String> consumer) {
        if (!pending.refreshToken.isEmpty()) {
            try {
                return MicrosoftAuth.importRefresh(pending.refreshToken, "00000000402b5328", consumer);
            } catch (Throwable throwable1) {
            }
        }

        if (!pending.mcToken.isEmpty()) {
            try {
                return (AltStore.Alt) MicrosoftAuth.tokenLogin(pending.mcToken, consumer).join();
            } catch (Throwable throwable) {
            }
        }

        return null;
    }

    private static String read(Path path) {
        try (InputStream inputStream = Files.newInputStream(path)) {
            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (Throwable throwable) {
            return "";
        }
    }

    private static String stem(String string) {
        int i = string.lastIndexOf(46);
        return i > 0 ? string.substring(0, i) : string;
    }

    private static String key(String string) {
        return string.trim().toLowerCase(Locale.ROOT);
    }

    public static final class Pending {
        public String name = "";
        public String mcToken = "";
        public String refreshToken = "";
    }

    public interface Progress {
        void step(String string);
    }
}
