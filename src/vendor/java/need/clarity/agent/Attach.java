package need.clarity.agent;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import com.sun.tools.attach.VirtualMachine;
import com.sun.tools.attach.VirtualMachineDescriptor;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D.Double;
import java.io.File;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.plaf.basic.BasicProgressBarUI;

public class Attach {
    private static final Color C_ACCENT = new Color(94, 168, 255);
    private static final Color C_BG = new Color(10, 10, 10);
    private static final Color C_BORDER = new Color(32, 48, 58);
    private static final Color C_TEXT_MUT = new Color(72, 88, 106);
    private static final String[] MC_KEYS =
            new String[] {
                "minecraft",
                "net.minecraft",
                "fabricmc",
                "fabriclauncher",
                "launchwrapper",
                "knotclassloader"
            };
    private JFrame frame;
    private JProgressBar bar;
    private Timer barTimer;
    private Timer pollTimer;
    private volatile boolean injecting = false;
    private volatile int barTarget = 0;

    public static void main(String[] strings) throws Exception {
        if (strings.length >= 1) {
            headlessAttach(strings[0]);
        } else {
            SwingUtilities.invokeLater(new Attach()::launch);
        }
    }

    private void launch() {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception exception1) {
        }

        this.frame = new JFrame("Clarity");
        this.frame.setUndecorated(true);
        this.frame.setDefaultCloseOperation(3);
        this.frame.setSize(360, 200);
        this.frame.setResizable(false);
        this.frame.setLocationRelativeTo(null);
        this.frame.getContentPane().setBackground(C_BG);
        JPanel jPanel = new JPanel(new GridBagLayout());
        jPanel.setBackground(C_BG);
        JPanel jPanel1 = new JPanel();
        jPanel1.setBackground(C_BG);
        jPanel1.setLayout(new BoxLayout(jPanel1, 1));
        JLabel jLabel = new JLabel("Clarity");
        jLabel.setFont(new Font("Inter", 1, 32));
        jLabel.setForeground(C_ACCENT);
        jLabel.setAlignmentX(0.5F);
        this.bar = new JProgressBar(0, 100);
        this.bar.setValue(0);
        this.bar.setStringPainted(false);
        this.bar.setOpaque(false);
        this.bar.setBorderPainted(false);
        this.bar.setMaximumSize(new Dimension(260, 10));
        this.bar.setPreferredSize(new Dimension(260, 10));
        this.bar.setMinimumSize(new Dimension(260, 10));
        this.bar.setAlignmentX(0.5F);
        this.bar.setUI(
                new BasicProgressBarUI() {
                    @Override
                    protected void paintDeterminate(Graphics graphics, JComponent jComponent) {
                        Graphics2D graphics2D = (Graphics2D) graphics.create();
                        graphics2D.setRenderingHint(
                                RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        int i = jComponent.getWidth();
                        int j = jComponent.getHeight();
                        byte b = 4;
                        int k = (j - b) / 2;
                        double d =
                                (double) Attach.this.bar.getValue() / Attach.this.bar.getMaximum();
                        int l = (int) (i * d);
                        graphics2D.setColor(Attach.C_BORDER);
                        graphics2D.fillRoundRect(0, k, i, b, b, b);
                        if (l > 0) {
                            graphics2D.setColor(new Color(94, 168, 255, 28));
                            graphics2D.fillRoundRect(0, k - 3, l, b + 6, b + 6, b + 6);
                            graphics2D.setColor(new Color(94, 168, 255, 50));
                            graphics2D.fillRoundRect(0, k - 1, l, b + 2, b + 2, b + 2);
                            graphics2D.setColor(Attach.C_ACCENT);
                            graphics2D.fillRoundRect(0, k, l, b, b, b);
                        }

                        graphics2D.dispose();
                    }

                    @Override
                    protected void paintIndeterminate(Graphics graphics, JComponent jComponent) {
                        this.paintDeterminate(graphics, jComponent);
                    }
                });
        jPanel1.add(jLabel);
        jPanel1.add(Box.createVerticalStrut(22));
        jPanel1.add(this.bar);
        jPanel.add(jPanel1);
        this.frame.setContentPane(jPanel);
        this.frame.setVisible(true);

        try {
            this.frame.setShape(new Double(0.0, 0.0, 360.0, 200.0, 18.0, 18.0));
        } catch (Exception exception) {
        }

        this.barTimer =
                new Timer(
                        16,
                        actionEvent -> {
                            int i = this.bar.getValue();
                            int j = this.barTarget;
                            if (i < j) {
                                int k = Math.max(1, (j - i) / 5);
                                int l = Math.min(i + k, j);
                                this.bar.setValue(l);
                                if (l >= 100) {
                                    this.barTimer.stop();
                                    new Timer(600, disposeEvent -> this.frame.dispose()) {
                                        {
                                            this.setRepeats(false);
                                            this.start();
                                        }
                                    };
                                }
                            }
                        });
        this.pollTimer = new Timer(1000, actionEvent -> this.pollAndInject());
        this.pollTimer.setInitialDelay(0);
        this.pollTimer.start();
    }

    private void pollAndInject() {
        if (!this.injecting) {
            new Thread(
                            () -> {
                                List<Map<String, String>> list = scanJvms();
                                if (!list.isEmpty()) {
                                    this.injecting = true;
                                    String string = (String) (list.get(0)).get("pid");
                                    String string1 = selfJar();
                                    SwingUtilities.invokeLater(
                                            () -> {
                                                this.pollTimer.stop();
                                                this.barTarget = 60;
                                                this.bar.setValue(0);
                                                this.barTimer.start();
                                            });
                                    boolean bl = false;

                                    try {
                                        Thread.sleep(400L);
                                        VirtualMachine virtualMachine =
                                                VirtualMachine.attach(string);
                                        virtualMachine.loadAgent(string1);
                                        virtualMachine.detach();
                                        bl = true;
                                    } catch (Exception exception) {
                                    }

                                    boolean bl1 = bl;
                                    SwingUtilities.invokeLater(
                                            () -> {
                                                if (bl1) {
                                                    this.barTarget = 100;
                                                } else {
                                                    this.barTimer.stop();
                                                    this.bar.setValue(0);
                                                    this.barTarget = 0;
                                                    this.injecting = false;
                                                    this.pollTimer.start();
                                                }
                                            });
                                }
                            },
                            "clarity-inject")
                    .start();
        }
    }

    private static List<Map<String, String>> scanJvms() {
        ArrayList<Map<String, String>> arrayList = new ArrayList<>();
        String string = String.valueOf(ProcessHandle.current().pid());

        List<VirtualMachineDescriptor> list;
        try {
            list = VirtualMachine.list();
        } catch (Exception exception) {
            return arrayList;
        }

        for (VirtualMachineDescriptor virtualMachineDescriptor : list) {
            if (!virtualMachineDescriptor.id().equals(string)
                    && mcMatch(virtualMachineDescriptor.displayName())) {
                arrayList.add(
                        row(virtualMachineDescriptor.id(), virtualMachineDescriptor.displayName()));
            }
        }

        if (!arrayList.isEmpty()) {
            return arrayList;
        }

        for (VirtualMachineDescriptor virtualMachineDescriptor1 : list) {
            if (!virtualMachineDescriptor1.id().equals(string)) {
                try {
                    VirtualMachine virtualMachine =
                            VirtualMachine.attach(virtualMachineDescriptor1.id());

                    try {
                        Properties properties = virtualMachine.getSystemProperties();
                        String string1 = properties.getProperty("java.class.path", "");
                        String string2 = properties.getProperty("user.dir", "");
                        if (mcMatch(string1)
                                || mcMatch(string2)
                                || mcMatch(virtualMachineDescriptor1.displayName())) {
                            arrayList.add(
                                    row(
                                            virtualMachineDescriptor1.id(),
                                            virtualMachineDescriptor1.displayName().isEmpty()
                                                    ? string1
                                                    : virtualMachineDescriptor1.displayName()));
                        }
                    } finally {
                        virtualMachine.detach();
                    }
                } catch (Exception exception1) {
                }
            }
        }

        return arrayList;
    }

    private static boolean mcMatch(String string) {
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

    private static Map<String, String> row(String string, String string1) {
        LinkedHashMap<String, String> linkedHashMap = new LinkedHashMap<>();
        linkedHashMap.put("pid", string);
        linkedHashMap.put("display", string1);
        return linkedHashMap;
    }

    private static String selfJar() {
        try {
            File file =
                    new File(
                            Attach.class
                                    .getProtectionDomain()
                                    .getCodeSource()
                                    .getLocation()
                                    .toURI());
            if (file.isFile() && file.getName().endsWith(".jar")) {
                return file.getAbsolutePath();
            }
        } catch (URISyntaxException | NullPointerException uRISyntaxException) {
        }

        return "";
    }

    private static void headlessAttach(String string) throws Exception {
        String string1 = selfJar();
        if (string1.isEmpty()) {
            System.err.println("[Clarity] Could not locate agent JAR.");
            System.exit(1);
        }

        VirtualMachine virtualMachine = VirtualMachine.attach(string);

        try {
            virtualMachine.loadAgent(string1);
        } finally {
            virtualMachine.detach();
        }
    }
}
