package need.clarity.agent.loader;

import com.sun.tools.attach.VirtualMachine;
import com.sun.tools.attach.VirtualMachineDescriptor;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.Map.Entry;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class InstanceScanner {
    private static final String[] MC_KEYS =
            new String[] {
                "minecraft", "net.minecraft", "fabricmc", "fabriclauncher", "launchwrapper", "knotclassloader", "quilt"
            };
    private final Map<String, Instance> known = new HashMap<>();
    private final Set<String> notMinecraft = new HashSet<>();
    private final Map<String, Long> retryAt = new HashMap<>();

    List<Instance> scan() {
        Map<String, String> map = candidates();
        map.remove(String.valueOf(ProcessHandle.current().pid()));
        long l = System.currentTimeMillis();

        for (var entry : map.entrySet()) {
            String string = (String) entry.getKey();
            if (!this.known.containsKey(string) && !this.notMinecraft.contains(string)) {
                Long long1 = (Long) this.retryAt.get(string);
                if (long1 == null || l >= long1) {
                    InstanceScanner.Probe probe =
                            this.inspect(string, matches((String) entry.getValue()));
                    if (probe.instance != null) {
                        this.known.put(string, probe.instance);
                        this.retryAt.remove(string);
                    } else if (probe.positive) {
                        this.notMinecraft.add(string);
                        this.retryAt.remove(string);
                    } else {
                        this.retryAt.put(string, l + 8000L);
                    }
                }
            }
        }

        this.known.keySet().removeIf(string1 -> !isAlive(string1));
        this.notMinecraft.removeIf(string1 -> !isAlive(string1));
        this.retryAt.keySet().removeIf(string1 -> !isAlive(string1));

        for (Instance instance : this.known.values()) {
            if (!instance.ready) {
                instance.ready = windowReady(instance);
            }
        }

        ArrayList<Instance> arrayList = new ArrayList<>(this.known.values());
        arrayList.sort(
                (instance1, instance2) -> Long.compare(parse(instance1.pid), parse(instance2.pid)));
        return arrayList;
    }

    private static Map<String, String> candidates() {
        LinkedHashMap<String, String> linkedHashMap = new LinkedHashMap<>();

        try {
            for (VirtualMachineDescriptor virtualMachineDescriptor : VirtualMachine.list()) {
                linkedHashMap.put(
                        virtualMachineDescriptor.id(), virtualMachineDescriptor.displayName());
            }
        } catch (Throwable throwable1) {
        }

        try {
            ProcessHandle.allProcesses()
                    .forEach(
                            processHandle -> {
                                String string = String.valueOf(processHandle.pid());
                                if (!linkedHashMap.containsKey(string) && isJava(processHandle)) {
                                    String string1 = "";

                                    try {
                                        string1 = processHandle.info().commandLine().orElse("");
                                    } catch (Throwable throwable2) {
                                    }

                                    linkedHashMap.put(string, matches(string1) ? string1 : "");
                                }
                            });
        } catch (Throwable throwable) {
        }

        return linkedHashMap;
    }

    private static boolean isJava(ProcessHandle processHandle) {
        try {
            String string = processHandle.info().command().orElse("");
            if (!string.isEmpty()) {
                String string1 = string.replace('\\', '/');
                int i = string1.lastIndexOf(47);
                String string2 =
                        (i >= 0 ? string1.substring(i + 1) : string1).toLowerCase(Locale.ROOT);
                return string2.equals("java")
                        || string2.equals("javaw")
                        || string2.equals("java.exe")
                        || string2.equals("javaw.exe");
            }
        } catch (Throwable throwable1) {
        }

        try {
            if (matches(processHandle.info().commandLine().orElse(""))) {
                return true;
            }
        } catch (Throwable throwable) {
        }

        return false;
    }

    private static boolean isAlive(String string) {
        try {
            return ProcessHandle.of(Long.parseLong(string))
                    .map(ProcessHandle::isAlive)
                    .orElse(false);
        } catch (Throwable throwable) {
            return false;
        }
    }

    static boolean windowReady(Instance instance) {
        if (instance.injected) {
            return true;
        }

        long l = System.currentTimeMillis();
        long m = -1L;

        try {
            long n = Long.parseLong(instance.pid);
            m =
                    ProcessHandle.of(n)
                            .flatMap(processHandle -> processHandle.info().startInstant())
                            .map(Instant::toEpochMilli)
                            .orElse(-1L);
        } catch (Exception exception) {
        }

        long o = l - (m >= 0L ? m : instance.seenAt);
        Path path = findLog(instance);
        if (path != null) {
            try {
                boolean bl = m < 0L || Files.getLastModifiedTime(path).toMillis() >= m - 5000L;
                if (bl && hasMarker(path)) {
                    return true;
                }
            } catch (IOException iOException) {
            }
        }

        return o > 20000L;
    }

    private static Path findLog(Instance instance) {
        if (instance.gameDir == null) {
            return null;
        }

        Path[] paths =
                new Path[] {
                    instance.gameDir.resolve("logs").resolve("latest.log"),
                    instance.gameDir.resolve("logs").resolve("debug.log"),
                    instance.gameDir.resolve(".minecraft").resolve("logs").resolve("latest.log"),
                    instance.gameDir.resolve("latest.log")
                };

        for (Path path : paths) {
            try {
                if (Files.isRegularFile(path)) {
                    return path;
                }
            } catch (Exception exception) {
            }
        }

        return null;
    }

    private static boolean hasMarker(Path path) {
        try (InputStream inputStream = Files.newInputStream(path)) {
            String string = new String(inputStream.readNBytes(600000), StandardCharsets.UTF_8);
            return string.contains("Reloading ResourceManager")
                    || string.contains("OpenAL initialized")
                    || string.contains("Sound engine started")
                    || string.contains("Created: ")
                    || string.contains("Backend library: LWJGL")
                    || string.contains("Narrator library")
                    || string.contains("Initializing google breakpad")
                    || string.contains("Setting user: ")
                    || string.contains("[Render thread/INFO]");
        } catch (Exception exception) {
            return false;
        }
    }

    static boolean isInjected(String string) {
        try {
            VirtualMachine virtualMachine = VirtualMachine.attach(string);

            try {
                return "true".equals(virtualMachine.getSystemProperties().getProperty("clarity.agent.loaded"));
            } finally {
                virtualMachine.detach();
            }
        } catch (Throwable throwable) {
            return false;
        }
    }

    private InstanceScanner.Probe inspect(String string, boolean bl) {
        VirtualMachine virtualMachine;
        try {
            virtualMachine = VirtualMachine.attach(string);
        } catch (Throwable throwable2) {
            return bl ? InstanceScanner.Probe.found(stub(string)) : InstanceScanner.Probe.unknown();
        }

        try {
            try {
                Properties properties = virtualMachine.getSystemProperties();
                String string1 = properties.getProperty("sun.java.command", "");
                String string2 = properties.getProperty("java.class.path", "");
                String string3 = properties.getProperty("user.dir", "");
                if (!bl && !matches(string1) && !matches(string2)) {
                    return InstanceScanner.Probe.notMc();
                }

                String string4 = arg(string1, "--version");
                if (string4 == null) {
                    string4 = arg(string1, "--fml.mcVersion");
                }

                if (string4 == null) {
                    string4 = "";
                }

                Matcher matcher = Pattern.compile("(\\d+\\.\\d+(?:\\.\\d+)?)$").matcher(string4);
                if (matcher.find()) {
                    string4 = matcher.group(1);
                }

                String string11 = String.valueOf(string2);
                String string10 = String.valueOf(string1);
                String string5 = (string10 + " " + string11).toLowerCase(Locale.ROOT);
                String string6 =
                        string5.contains("quilt")
                                ? "Quilt"
                                : (string5.contains("neoforge")
                                        ? "NeoForge"
                                        : (string5.contains("fabric")
                                                ? "Fabric"
                                                : (string5.contains("forge") ? "Forge" : "")));
                String string7 = arg(string1, "--gameDir");
                Path path = null;

                try {
                    path =
                            Paths.get(string7 != null ? string7 : string3)
                                    .toAbsolutePath()
                                    .normalize();
                } catch (Exception exception) {
                }

                String string8 = readPlayerUuid(path);
                if (string8.isEmpty()) {
                    String string9 = arg(string1, "--uuid");
                    if (string9 != null && string9.replace("-", "").matches("[0-9a-fA-F]{32}")) {
                        string8 = string9.replace("-", "").toLowerCase(Locale.ROOT);
                    }
                }

                boolean bl1 = "true".equals(properties.getProperty("clarity.agent.loaded"));
                return InstanceScanner.Probe.found(
                        new Instance(
                                string, friendlyName(path), string4, string6, string8, path, bl1));
            } finally {
                virtualMachine.detach();
            }
        } catch (Throwable throwable1) {
            try {
                virtualMachine.detach();
            } catch (Throwable throwable) {
            }

            return bl ? InstanceScanner.Probe.found(stub(string)) : InstanceScanner.Probe.unknown();
        }
    }

    private static Instance stub(String string) {
        return new Instance(string, "Minecraft", "", "", "", null, false);
    }

    private static String readPlayerUuid(Path path) {
        if (path == null) {
            return "";
        }

        Path path1 = path.resolve("launcher_profiles.json");
        if (!Files.exists(path1)) {
            path1 =
                    path.getParent() != null
                            ? path.getParent().resolve(".minecraft").resolve("launcher_profiles.json")
                            : null;
            if (path1 == null || !Files.exists(path1)) {
                return "";
            }
        }

        try {
            String string = Files.readString(path1);
            Matcher matcher = Pattern.compile("\"selectedUser\"\\s*:\\s*\\{[^}]*\"profile\"\\s*:\\s*\"([0-9a-f\\-]{32,36})\"").matcher(string);
            if (matcher.find()) {
                return matcher.group(1).replace("-", "");
            }

            Matcher matcher1 = Pattern.compile("\"(?:clientToken|uuid)\"\\s*:\\s*\"([0-9a-f\\-]{32,36})\"").matcher(string);
            if (matcher1.find()) {
                return matcher1.group(1).replace("-", "");
            }
        } catch (IOException iOException) {
        }

        return "";
    }

    static String friendlyName(Path path) {
        if (path == null) {
            return "Minecraft";
        }

        ArrayList<String> arrayList = new ArrayList<>();

        for (Path path1 : path) {
            arrayList.add(path1.toString());
        }

        for (int i = arrayList.size() - 2; i >= 0; i--) {
            if (((String) arrayList.get(i)).equalsIgnoreCase("instances")) {
                return (String) arrayList.get(i + 1);
            }
        }

        String string = arrayList.isEmpty() ? "" : (String) arrayList.get(arrayList.size() - 1);
        if (!string.equalsIgnoreCase(".minecraft")
                && !string.equalsIgnoreCase("minecraft")
                && !string.isEmpty()) {
            return string;
        }

        String string1 = arrayList.size() >= 2 ? (String) arrayList.get(arrayList.size() - 2) : "";
        return !string1.isEmpty()
                        && !string.equalsIgnoreCase(".minecraft")
                        && !string1.equalsIgnoreCase("AppData")
                        && !string1.equalsIgnoreCase("Roaming")
                ? string1
                : "Minecraft";
    }

    private static String arg(String string, String string1) {
        String[] strings = string.split("\\s+");

        for (int i = 0; i < strings.length - 1; i++) {
            if (strings[i].equals(string1)) {
                String string2 = strings[i + 1];
                return string2.startsWith("\"") ? string2.replace("\"", "") : string2;
            }
        }

        return null;
    }

    static boolean matches(String string) {
        if (string == null) {
            return false;
        }

        String string1 = string.toLowerCase(Locale.ROOT);

        for (String string2 : MC_KEYS) {
            if (string1.contains(string2)) {
                return true;
            }
        }

        return false;
    }

    private static long parse(String string) {
        try {
            return Long.parseLong(string);
        } catch (Exception exception) {
            return 0L;
        }
    }

    private static final class Probe {
        final Instance instance;
        final boolean positive;

        private Probe(Instance instance, boolean bl) {
            this.instance = instance;
            this.positive = bl;
        }

        static InstanceScanner.Probe found(Instance instance) {
            return new InstanceScanner.Probe(instance, true);
        }

        static InstanceScanner.Probe notMc() {
            return new InstanceScanner.Probe(null, true);
        }

        static InstanceScanner.Probe unknown() {
            return new InstanceScanner.Probe(null, false);
        }
    }
}
