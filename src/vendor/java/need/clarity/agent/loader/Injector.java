package need.clarity.agent.loader;

import com.sun.tools.attach.VirtualMachine;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

public final class Injector {
    String error = "";

    public Injector.Result run(
            Instance instance,
            String string,
            String string1,
            String string2,
            BiConsumer<Integer, String> biConsumer) {
        Path path = null;

        try {
            biConsumer.accept(3, "Preparing licence credentials");
            String string3 = selfJar();
            if (string3.isEmpty()) {
                return this.fail("Run the loader from the built jar (clarity-agent-*.jar)");
            }

            String string4 = "";
            String string5 = instance.uuid != null ? instance.uuid.replace("-", "") : "";
            if (string5.isEmpty()) {
                string5 = "00000000000000000000000000000000";
            }

            Path path1 =
                    instance.gameDir != null
                                    && Files.isDirectory(instance.gameDir)
                                    && Files.isWritable(instance.gameDir)
                            ? instance.gameDir
                            : null;
            path =
                    path1 != null
                            ? Files.createTempFile(path1, ".clr-", ".tmp")
                            : Files.createTempFile("clarity-inject-", ".status");
            Path path2 = path;
            String string6 = instance.version == null ? "" : instance.version.trim();
            String string9 = String.valueOf(string6);
            String string7 = "loader-1|" + string9;
            String string16 = String.valueOf(String.valueOf(path2));
            String string15 = String.valueOf(string7);
            String string14 = String.valueOf(string5);
            String string13 = String.valueOf(string4);
            String string12 = String.valueOf(string1);
            String string11 = String.valueOf(string2);
            String string10 = String.valueOf(string);
            String string8 =
                    string10 + "\t" + string11 + "\t" + string12 + "\t" + string13
                            + "\t" + string14 + "\t" + string15 + "\t" + string16;
            NativeInjector.Tools tools = NativeInjector.extract();
            if (tools != null) {
                Injector.Result result =
                        this.injectNative(tools, instance, string3, string8, path2, biConsumer);
                if (result != null) {
                    return result;
                }

                biConsumer.accept(8, "Native injection unavailable, falling back");
            }

            return this.injectAttach(instance, string3, string8, path2, biConsumer);
        } catch (Throwable throwable) {
            return this.fail(String.valueOf(throwable));
        } finally {
            if (path != null) {
                try {
                    Files.deleteIfExists(path);
                } catch (Exception exception) {
                }
            }
        }
    }

    private Injector.Result injectNative(
            NativeInjector.Tools tools,
            Instance instance,
            String string,
            String string1,
            Path path,
            BiConsumer<Integer, String> biConsumer) {
        try {
            Integer integer = 12;
            String string8 = instance.name;
            String string3 = String.valueOf(instance.pid);
            String string2 = String.valueOf(string8);
            biConsumer.accept(integer, "Injecting into " + string2 + " (PID " + string3 + ")");
            String string7 = instance.pid;
            String string5 = String.valueOf(string1);
            String string4 = String.valueOf(string);
            NativeInjector.inject(tools, string7, string4 + "=" + string5);
            biConsumer.accept(30, "Delivering Clarity");
            long l = System.currentTimeMillis();

            while (System.currentTimeMillis() - l < 6000L) {
                if (!readLines(path).isEmpty()) {
                    return this.pollStatus(path, biConsumer, null, null);
                }

                sleep(80L);
            }

            this.error = "native inject did not start the agent";
            return null;
        } catch (Throwable throwable) {
            String string6 = String.valueOf(throwable.getMessage());
            this.error = "native inject: " + string6;
            return null;
        }
    }

    private Injector.Result injectAttach(
            Instance instance, String string, String string1, Path path, BiConsumer<Integer, String> biConsumer)
            throws Exception {
        Integer integer = 10;
        String string7 = instance.name;
        String string5 = String.valueOf(instance.pid);
        String string4 = String.valueOf(string7);
        biConsumer.accept(integer, "Attaching to " + string4 + " (PID " + string5 + ")");

        VirtualMachine virtualMachine;
        try {
            virtualMachine = VirtualMachine.attach(instance.pid);
        } catch (Throwable throwable1) {
            String string6 = String.valueOf(throwable1.getMessage());
            return this.fail("Could not attach: " + string6 + " (is Minecraft still running, under the same user?)");
        }

        try {
            biConsumer.accept(22, "Checking for an existing injection");
            if ("true".equals(virtualMachine.getSystemProperties().getProperty("clarity.agent.loaded"))) {
                biConsumer.accept(100, "Already injected");
                return Injector.Result.ALREADY;
            } else {
                biConsumer.accept(30, "Loading the agent");
                Throwable[] throwables = new Throwable[] {null};
                boolean[] bl = new boolean[] {false};
                VirtualMachine virtualMachine1 = virtualMachine;
                String string2 = string;
                String string3 = string1;
                Thread thread =
                        new Thread(
                                () -> {
                                    try {
                                        virtualMachine1.loadAgent(string2, string3);
                                    } catch (Throwable throwable2) {
                                        throwables[0] = throwable2;
                                    }

                                    bl[0] = true;
                                },
                                "clarity-load-agent");
                thread.setDaemon(true);
                thread.start();
                return this.pollStatus(path, biConsumer, () -> bl[0], () -> throwables[0]);
            }
        } finally {
            try {
                virtualMachine.detach();
            } catch (Throwable throwable) {
            }
        }
    }

    private Injector.Result pollStatus(
            Path path, BiConsumer<Integer, String> biConsumer, BooleanSupplier booleanSupplier, Supplier<Throwable> supplier) {
        int i = 30;
        int j = 0;
        long l = System.currentTimeMillis();
        boolean bl = false;
        String string = null;

        while (true) {
            List<String> list = readLines(path);
            boolean bl1 = list.size() > j;

            while (j < list.size()) {
                String string1 = (String) list.get(j);
                int k = string1.indexOf(124);
                label71:
                if (k >= 0) {
                    int m;
                    try {
                        m = Integer.parseInt(string1.substring(0, k).trim());
                    } catch (Exception exception) {
                        break label71;
                    }

                    String string2 = string1.substring(k + 1);
                    if (m < 0) {
                        string = string2;
                    } else if (string2.equals("DONE")) {
                        bl = true;
                    } else {
                        i = Math.max(i, 30 + (int) (m * 0.69));
                        biConsumer.accept(i, string2);
                    }
                }

                j++;
            }

            if (bl1) {
                l = System.currentTimeMillis();
            }

            if (string != null) {
                return this.fail(string);
            }

            if (bl) {
                biConsumer.accept(100, "Injected");
                return Injector.Result.OK;
            }

            Throwable throwable = supplier != null ? (Throwable) supplier.get() : null;
            if (throwable != null) {
                String string3 = String.valueOf(String.valueOf(throwable));
                return this.fail("Agent failed to load: " + string3);
            }

            if (booleanSupplier != null
                    && booleanSupplier.getAsBoolean()
                    && j >= countLines(path)) {
                return this.fail(j == 0 ? "The agent loaded but never reported back (sandboxed launcher?). Check the admin panel's Events for the real result." : "The agent stopped before finishing. Check the admin panel's Events for the reason.");
            }

            long n = System.currentTimeMillis();
            if (n - l > 90000L) {
                return this.fail("The download stalled (no progress for 90s). Check your connection and press Retry.");
            }

            sleep(60L);
        }
    }

    private Injector.Result fail(String string) {
        this.error = string;
        return Injector.Result.FAILED;
    }

    private static int countLines(Path path) {
        return readLines(path).size();
    }

    private static List<String> readLines(Path path) {
        try {
            return Files.readAllLines(path, StandardCharsets.UTF_8);
        } catch (Exception exception) {
            return List.of();
        }
    }

    private static void sleep(long l) {
        try {
            Thread.sleep(l);
        } catch (InterruptedException interruptedException) {
        }
    }

    static String selfJar() {
        try {
            File file =
                    new File(
                            Injector.class
                                    .getProtectionDomain()
                                    .getCodeSource()
                                    .getLocation()
                                    .toURI());
            if (file.isFile() && file.getName().endsWith(".jar")) {
                return file.getAbsolutePath();
            }
        } catch (Exception exception) {
        }

        return "";
    }

    public enum Result {
        OK,
        ALREADY,
        FAILED;

        private static Injector.Result[] $values() {
            return new Injector.Result[] {OK, ALREADY, FAILED};
        }

    }
}
