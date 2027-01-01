package need.clarity.agent;

import java.util.Map;
import java.lang.instrument.Instrumentation;
import java.lang.reflect.Method;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.Function;
import need.clarity.agent.net.SessionCore;

public class ClarityAgent {
    private static volatile ClarityIsolatedLoader liveLoader;
    private static final String[] MC_ENTRY_CLASSES =
            new String[] {
                "net.minecraft.client.Minecraft",
                "net.minecraft.class_310",
                "net.minecraft.client.MinecraftClient"
            };

    public static void premain(String string, Instrumentation instrumentation) throws Exception {
        agentmain(string, instrumentation);
    }

    public static void nativeStart(String string) {
        agentmain(string, new JvmtiInstrumentation());
    }

    public static void agentmain(String string, Instrumentation instrumentation) {
        if (Boolean.getBoolean("clarity.session.v3")) {
            SessionCore.open(
                    "ws://localhost:8080/load",
                    string,
                    "");
        }

        String[] strings = string == null ? new String[0] : string.split("\t", -1);
        String string1 = strings.length > 0 ? strings[0].trim() : "";
        String string2 = strings.length > 1 ? strings[1].trim() : "";
        String string3 = strings.length > 2 ? strings[2].trim() : "";
        String string4 = strings.length > 3 ? strings[3].trim() : "";
        String string5 = strings.length > 4 ? strings[4].trim() : "";
        String string6 = strings.length > 5 ? strings[5].trim() : "unknown";
        String string7 = strings.length > 6 ? strings[6].trim() : "";
        String string8 = strings.length > 7 ? strings[7].trim() : "";
        String string9 = strings.length > 8 ? strings[8].trim() : "";
        AgentStatus.init(string7);
        if (!string8.isEmpty()) {
            System.setProperty("clarity.loader.path", string8);
        }

        try {
            if (AgentStatus.alreadyLoaded()) {
                AgentStatus.report(100, "Clarity is already injected into this instance");
                AgentStatus.done();
                return;
            }

            if (string1.isEmpty() || string2.isEmpty()) {
                AgentStatus.fail("Missing server URL or licence key");
                return;
            }

            AgentStatus.report(1, "Locating the game class loader");
            ClassLoader classLoader = findGameClassLoader(instrumentation);

            for (int j = 0; classLoader == null && j < 120; j++) {
                Thread.sleep(500L);
                classLoader = findGameClassLoader(instrumentation);
            }

            if (classLoader == null) {
                dumpClassLoaders(instrumentation);
                AgentStatus.fail("Could not find Minecraft's class loader");
                return;
            }

            if (switchedOff(classLoader)) {
                AgentStatus.fail(
                        "Clarity was switched off in this game. Restart Minecraft, then inject"
                                + " again");
                return;
            }

            if (rendersWithoutOpenGl(classLoader)) {
                AgentStatus.fail(
                        "Minecraft is using Vulkan. Set Video Settings > Graphics API to Prefer"
                                + " OpenGL, restart the game and inject again");
                return;
            }

            long l = ProcessHandle.current().pid();
            URL uRL = ClarityAgent.class.getProtectionDomain().getCodeSource().getLocation();
            ClarityIsolatedLoader clarityIsolatedLoader =
                    new ClarityIsolatedLoader(new URL[] {uRL}, ClarityAgent.class.getClassLoader());
            BiConsumer<Integer, String> biConsumer =
                    (integer, string12) -> AgentStatus.report(integer, string12);
            Function<String, String> function = AgentStatus::deviceSignature;
            var class_ =
                    Class.forName(
                            "need.clarity.agent.net.ClarityConnect", true, clarityIsolatedLoader);
            Method method =
                    class_.getMethod(
                            "bootstrap",
                            String.class,
                            String.class,
                            String.class,
                            String.class,
                            String.class,
                            String.class,
                            long.class,
                            ClassLoader.class,
                            Instrumentation.class,
                            BiConsumer.class,
                            String.class,
                            Function.class);
            String string10 =
                    (String)
                            method.invoke(
                                    null,
                                    string1,
                                    string2,
                                    string3,
                                    string4,
                                    string5,
                                    string6,
                                    l,
                                    classLoader,
                                    instrumentation,
                                    biConsumer,
                                    string9,
                                    function);
            if ("OK".equals(string10)) {
                liveLoader = clarityIsolatedLoader;
                AgentStatus.done();
            } else if ("UNSUPPORTED".equals(string10)) {
                closeQuietly(clarityIsolatedLoader);
                AgentStatus.fail("Clarity does not support this Minecraft version yet");
            } else if (string10 != null && string10.startsWith("DENIED")) {
                closeQuietly(clarityIsolatedLoader);
                int i = string10.indexOf(58);
                String string11 = i >= 0 ? string10.substring(i + 1).trim() : "";
                AgentStatus.fail(
                        !string11.isEmpty() && !"unknown".equals(string11)
                                ? "Licence denied: " + string11
                                : "Licence denied — check your key, device limit, or contact"
                                        + " support");
            } else {
                closeQuietly(clarityIsolatedLoader);
                AgentStatus.fail(
                        string10 != null && string10.startsWith("ERR:")
                                ? string10.substring(4)
                                : "Unknown error");
            }
        } catch (Throwable throwable1) {
            Throwable throwable =
                    throwable1.getCause() != null ? throwable1.getCause() : throwable1;
            AgentStatus.fail(throwable.getClass().getSimpleName() + ": " + throwable.getMessage());
            throwable.printStackTrace();
        }
    }

    private static boolean switchedOff(ClassLoader classLoader) {
        try {
            return (Boolean)
                    Class.forName("dev.clarity.Unload", false, classLoader)
                            .getMethod("isUnloaded")
                            .invoke(null);
        } catch (Throwable throwable) {
            return false;
        }
    }

    private static boolean rendersWithoutOpenGl(ClassLoader classLoader) {
        try {
            Object object =
                    Class.forName("com.mojang.blaze3d.systems.RenderSystem", true, classLoader)
                            .getMethod("getDevice")
                            .invoke(null);

            for (String string :
                    new String[] {
                        "com.mojang.renderpearl.api.device.", "com.mojang.blaze3d.systems."
                    }) {
                try {
                    Object object1 =
                            Class.forName(string + "GpuDevice", true, classLoader)
                                    .getMethod("getDeviceInfo")
                                    .invoke(object);
                    Object object2 =
                            Class.forName(string + "DeviceInfo", true, classLoader)
                                    .getMethod("backendName")
                                    .invoke(object1);
                    return String.valueOf(object2).toLowerCase(Locale.ROOT).contains("vulkan");
                } catch (ClassNotFoundException | NoSuchMethodException classNotFoundException) {
                }
            }
        } catch (Throwable throwable) {
        }

        return false;
    }

    private static void closeQuietly(ClarityIsolatedLoader clarityIsolatedLoader) {
        try {
            clarityIsolatedLoader.close();
        } catch (Throwable throwable) {
        }
    }

    private static ClassLoader findGameClassLoader(Instrumentation instrumentation) {
        ThreadGroup threadGroup = Thread.currentThread().getThreadGroup();

        while (threadGroup.getParent() != null) {
            threadGroup = threadGroup.getParent();
        }

        Thread[] threads = new Thread[threadGroup.activeCount() + 128];
        int i = threadGroup.enumerate(threads, true);

        for (int j = 0; j < i; j++) {
            if (threads[j] != null) {
                ClassLoader classLoader = threads[j].getContextClassLoader();
                if (classLoader != null && canLoadMinecraft(classLoader)) {
                    return classLoader;
                }
            }
        }

        ClassLoader classLoader2 = ClassLoader.getSystemClassLoader();
        if (canLoadMinecraft(classLoader2)) {
            return classLoader2;
        }

        for (ClassLoader classLoader3 = ClarityAgent.class.getClassLoader();
                classLoader3 != null;
                classLoader3 = classLoader3.getParent()) {
            if (canLoadMinecraft(classLoader3)) {
                return classLoader3;
            }
        }

        if (instrumentation != null) {
            try {
                for (Class class_ : instrumentation.getAllLoadedClasses()) {
                    if (isMinecraftClass(class_.getName())) {
                        ClassLoader classLoader1 = class_.getClassLoader();
                        if (classLoader1 != null) {
                            return classLoader1;
                        }
                    }
                }

                for (Class class_x : instrumentation.getAllLoadedClasses()) {
                    if (class_x.getName().equals("net.minecraft.client.main.Main")
                            && class_x.getClassLoader() != null) {
                        return class_x.getClassLoader();
                    }
                }
            } catch (Throwable throwable) {
            }
        }

        return null;
    }

    private static boolean isMinecraftClass(String string) {
        for (String string1 : MC_ENTRY_CLASSES) {
            if (string.equals(string1)) {
                return true;
            }
        }

        return false;
    }

    private static boolean canLoadMinecraft(ClassLoader classLoader) {
        for (String string : MC_ENTRY_CLASSES) {
            try {
                Class.forName(string, false, classLoader);
                return true;
            } catch (Throwable throwable) {
            }
        }

        return false;
    }

    private static void dumpClassLoaders(Instrumentation instrumentation) {
        if (instrumentation != null) {
            try {
                HashMap<String, int[]> hashMap = new HashMap<>();
                HashMap<String, List<String>> hashMap1 = new HashMap<>();

                for (Class class_ : instrumentation.getAllLoadedClasses()) {
                    ClassLoader classLoader = class_.getClassLoader();
                    String string =
                            classLoader == null
                                    ? "bootstrap"
                                    : classLoader.getClass().getName()
                                            + "@"
                                            + Integer.toHexString(
                                                    System.identityHashCode(classLoader));
                    hashMap.computeIfAbsent(string, string3 -> new int[1])[0]++;
                    String string1 = class_.getName();
                    String string2 = string1.toLowerCase(Locale.ROOT);
                    if (string2.contains("inecraft")
                            || string2.contains("lunar")
                            || string2.contains("genesis")
                            || string2.contains("render")
                            || string2.contains("player")
                            || string2.contains("entity")
                            || string2.contains("level")
                            || string2.contains("client")) {
                        List<String> list = hashMap1.computeIfAbsent(string, string3 -> new ArrayList<>());
                        if (list.size() < 30) {
                            list.add(string1);
                        }
                    }
                }

                StringBuilder stringBuilder = new StringBuilder();
                hashMap.entrySet().stream()
                        .sorted(
                                (entry, entry1) ->
                                        ((int[]) entry1.getValue())[0]
                                                - ((int[]) entry.getValue())[0])
                        .forEach(
                                entry -> {
                                    stringBuilder
                                            .append((String) entry.getKey())
                                            .append("  classes=")
                                            .append(((int[]) entry.getValue())[0])
                                            .append('\n');

                                    for (String string3 :
                                            hashMap1.getOrDefault(entry.getKey(), List.of())) {
                                        stringBuilder.append("    ").append(string3).append('\n');
                                    }
                                });
                Files.writeString(
                        Path.of(System.getProperty("java.io.tmpdir", "/tmp"), "clarity-probe.log"),
                        stringBuilder.toString());
            } catch (Throwable throwable) {
            }
        }
    }
}
