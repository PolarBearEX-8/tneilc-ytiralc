package need.clarity.agent.loader;

import com.sun.tools.attach.VirtualMachine;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

public final class ModAttachHelper {
    private ModAttachHelper() {}

    public static void main(String[] strings) {
        if (strings.length < 8) {
            PrintStream printStream2 = System.err;
            String string11 = String.valueOf(strings.length);
            printStream2.println("ModAttachHelper: expected 8 arguments, got " + string11);
            System.exit(2);
        }

        String string = strings[0];
        String string1 = strings[1];
        String string2 = strings[2];
        String string3 = strings[3];
        String string4 = strings[4];
        String string5 = strings[5];
        String string6 = strings[6];
        String string7 = strings[7];

        String string8 = "";

        String string18 = String.valueOf(string2);
        String string17 = String.valueOf(string7);
        String string16 = String.valueOf(string6);
        String string15 = String.valueOf(string8);
        String string14 = String.valueOf(string5);
        String string13 = String.valueOf(string4);
        String string12 = String.valueOf(string3);
        String string9 =
                string12
                        + "\t"
                        + string13
                        + "\t"
                        + string14
                        + "\t"
                        + string15
                        + "\t"
                        + string16
                        + "\t"
                        + string17
                        + "\t"
                        + string18;

        VirtualMachine virtualMachine;
        try {
            virtualMachine = VirtualMachine.attach(string);
        } catch (NoClassDefFoundError | UnsatisfiedLinkError noClassDefFoundError) {
            System.err.println("Your Minecraft is running on a Java without the attach tools. Install the full Java 25 (JDK) and select it for this profile, then relaunch. In the Clarity Discord, type .java25 for the download.");
            System.exit(5);
            return;
        } catch (Throwable throwable2) {
            String string10 = throwable2.getMessage();
            if (string10 != null && string10.contains("com/sun/tools/attach")) {
                System.err.println("Your Minecraft is running on a Java without the attach tools. Install the full Java 25 (JDK) and select it for this profile, then relaunch. In the Clarity Discord, type .java25 for the download.");
            } else {
                PrintStream printStream = System.err;
                String string19 = String.valueOf(string10);
                printStream.println("attach failed: " + string19);
            }

            System.exit(3);
            return;
        }

        try {
            if (!"true".equals(virtualMachine.getSystemProperties().getProperty("clarity.agent.loaded"))) {
                virtualMachine.loadAgent(string1, string9);
                System.out.println("loaded");
                return;
            }

            System.out.println("already-loaded");
            System.exit(0);
        } catch (Throwable throwable3) {
            PrintStream printStream1 = System.err;
            String string20 = String.valueOf(throwable3.getMessage());
            printStream1.println("loadAgent failed: " + string20);
            System.exit(4);
            return;
        } finally {
            try {
                virtualMachine.detach();
            } catch (Throwable throwable) {
            }
        }
    }
}
