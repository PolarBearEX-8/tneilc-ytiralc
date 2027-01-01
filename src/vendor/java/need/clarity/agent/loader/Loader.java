package need.clarity.agent.loader;

import java.awt.Color;
import java.awt.geom.RoundRectangle2D.Double;
import javax.imageio.ImageIO;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import need.clarity.agent.Attach;

public final class Loader {
    private static LoaderPanel panel0;

    private Loader() {}

    public static void main(String[] strings) throws Exception {
        if (strings.length >= 1) {
            Attach.main(strings);
        } else if (System.getProperty("os.name", "").toLowerCase().contains("mac")) {
            SwingUtilities.invokeLater(
                    () -> {
                        JOptionPane.showMessageDialog(
                                null, "No mac support for now :(", "Clarity", -1);
                        System.exit(0);
                    });
        } else {
            if (System.getProperty("os.name", "").toLowerCase().contains("linux")) {
                System.setProperty("sun.java2d.opengl", "true");
            }

            System.setProperty("awt.useSystemAAFontSettings", "on");
            System.setProperty("swing.aatext", "true");
            SwingUtilities.invokeLater(Loader::show);
        }
    }

    private static void show() {
        JFrame jFrame = new JFrame("Clarity");
        jFrame.setUndecorated(true);
        jFrame.setDefaultCloseOperation(0);
        jFrame.setResizable(false);
        LoaderPanel loaderPanel =
                new LoaderPanel(
                        () -> {
                            panel0.stop();
                            jFrame.dispose();
                            System.exit(0);
                        },
                        () -> jFrame.setState(1));
        panel0 = loaderPanel;
        jFrame.setContentPane(loaderPanel);
        jFrame.pack();
        jFrame.setBackground(new Color(724243));
        jFrame.getContentPane().setBackground(new Color(724243));

        try {
            jFrame.setShape(new Double(0.0, 0.0, 800.0, 496.0, 22.0, 22.0));
        } catch (Throwable throwable) {
        }

        try {
            jFrame.setIconImage(
                    ImageIO.read(Loader.class.getResourceAsStream("/assets/clarity/icon.png")));
        } catch (Exception exception) {
        }

        jFrame.setLocationRelativeTo(null);
        jFrame.setVisible(true);
        loaderPanel.start();
        loaderPanel.requestFocusInWindow();
    }
}
