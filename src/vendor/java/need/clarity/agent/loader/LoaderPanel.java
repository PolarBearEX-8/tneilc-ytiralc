package need.clarity.agent.loader;

import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsConfiguration;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.font.TextAttribute;
import java.awt.geom.Arc2D.Double;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpClient.Version;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.prefs.Preferences;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.text.DocumentFilter.FilterBypass;

final class LoaderPanel extends JComponent {
    static final String SERVER_WS_URL = "ws://localhost:8080/load";
    static final int W = 800;
    static final int H = 496;
    static final int M = 0;
    static final int LEFTW = 322;
    private static final Rectangle CARD = new Rectangle(0, 0, 800, 496);
    private static final Rectangle BTN_MIN = new Rectangle(738, 24, 16, 16);
    private static final Rectangle BTN_CLOSE = new Rectangle(762, 24, 16, 16);
    private static final int RX = 356;
    private static final int RW = 410;
    private static final Rectangle AUTO = new Rectangle(662, 114, 104, 20);
    private static final Rectangle SEL = new Rectangle(356, 144, 354, 60);
    private static final Rectangle REFRESH = new Rectangle(718, 144, 48, 60);
    private static final Rectangle USER_BOX = new Rectangle(356, 238, 410, 40);
    private static final Rectangle KEY_BOX = new Rectangle(356, 302, 410, 40);
    private static final Rectangle INJECT = new Rectangle(356, 360, 410, 52);
    private static final Rectangle BAR = new Rectangle(356, 436, 410, 6);
    private static final int ROW_H = 54;
    private static final Color OK = new Color(10407530);
    private static final Color BAD = new Color(16217742);
    final LoaderTheme theme = new LoaderTheme();
    private final Font fSemi;
    private final Font fReg;
    private final Font fMono;
    private List<Instance> instances = new ArrayList<>();
    private Instance selected;
    private LoaderPanel.Phase phase = LoaderPanel.Phase.IDLE;
    private float shownPct;
    private float targetPct;
    private String statusText = "Ready";
    private Color statusColor = null;
    private final Deque<String[]> log = new ArrayDeque<>();
    private boolean dropdownOpen;
    private float dropdownAnim;
    private boolean autoInject = false;
    private String themeLabel = "Default";
    private boolean hasRemembered;
    private boolean themeFromConfig;
    private final Set<String> autoTried = new HashSet<>();
    private final Map<String, Float> hover = new HashMap<>();
    private String hovered = "";
    private int hoverRow = -1;
    private Point dragFrom;
    private String licenceKey = "";
    private String username = "";
    private JPasswordField keyField;
    private JTextField userField;
    private boolean keyHover;
    private boolean dirty = true;
    private BufferedImage logoMask;
    private BufferedImage logoTinted;
    private final long t0 = System.nanoTime();
    private final InstanceScanner scanner = new InstanceScanner();
    private final ScheduledExecutorService bg =
            Executors.newScheduledThreadPool(
                    2,
                    runnable2 -> {
                        Thread thread = new Thread(runnable2, "clarity-loader-bg");
                        thread.setDaemon(true);
                        return thread;
                    });
    private Timer frameTimer;
    private final Runnable onClose;
    private final Runnable onMinimize;
    private final Preferences prefs = Preferences.userRoot().node("dev/clarity/loader");
    private volatile Set<String> supportedVersions = null;
    private int keyThemeKey;
    private BufferedImage sceneCache;
    private int sceneKey = Integer.MIN_VALUE;
    private final Map<Font, HashMap<Float, Font>> sizeCache = new HashMap<>();
    private final Map<Font, Font> trackCache = new HashMap<>();
    private int logoTintKey = -1;

    LoaderPanel(Runnable runnable, Runnable runnable1) {
        this.onClose = runnable;
        this.onMinimize = runnable1;
        this.fSemi = font("/assets/clarity/fonts/Inter-SemiBold.ttf", "SansSerif", 1);
        this.fReg = font("/assets/clarity/fonts/Inter-Regular.ttf", "SansSerif", 0);
        this.fMono = font("/assets/clarity/fonts/JetBrainsMono-Regular.ttf", "Monospaced", 0);
        this.logoMask = this.loadLogo();

        try {
            this.autoInject = this.prefs.getBoolean("autoInject", false);
        } catch (Exception exception) {
        }

        this.licenceKey = this.prefs.get("licenceKey", "");
        this.username = this.prefs.get("username", "");
        LoaderTheme.Palette palette = LoaderTheme.fromPref(this.prefs.get("lastTheme", ""));
        if (palette != null) {
            this.theme.setTarget(palette);
            this.theme.snap();
            this.themeLabel = palette.name();
            this.themeFromConfig = true;
            this.hasRemembered = true;
        }

        this.setPreferredSize(new Dimension(800, 496));
        this.setOpaque(true);
        this.setDoubleBuffered(true);
        this.setFocusable(true);
        this.setLayout(null);
        this.buildUserField();
        this.buildKeyField();
        MouseAdapter mouseAdapter =
                new MouseAdapter() {
                    @Override
                    public void mouseMoved(MouseEvent mouseEvent) {
                        LoaderPanel.this.onMove(mouseEvent.getPoint());
                    }

                    @Override
                    public void mouseExited(MouseEvent mouseEvent) {
                        LoaderPanel.this.hovered = "";
                        LoaderPanel.this.hoverRow = -1;
                        LoaderPanel.this.dirty = true;
                    }

                    @Override
                    public void mousePressed(MouseEvent mouseEvent) {
                        LoaderPanel.this.onPress(mouseEvent);
                    }

                    @Override
                    public void mouseDragged(MouseEvent mouseEvent) {
                        LoaderPanel.this.onDrag(mouseEvent);
                    }

                    @Override
                    public void mouseReleased(MouseEvent mouseEvent) {
                        LoaderPanel.this.dragFrom = null;
                    }
                };
        this.addMouseListener(mouseAdapter);
        this.addMouseMotionListener(mouseAdapter);
    }

    private void buildKeyField() {
        this.keyField = new JPasswordField(this.licenceKey);
        this.styleTextField(this.keyField, true);
        this.keyField.setHorizontalAlignment(0);
        this.keyField.setEchoChar('•');
        this.keyField.setBounds(
                KEY_BOX.x + 2, KEY_BOX.y + 1, KEY_BOX.width - 4, KEY_BOX.height - 2);
        this.keyField.setToolTipText("CLR-XXXXX-XXXXX-XXXXX-XXXXX");
        this.keyField
                .getDocument()
                .addDocumentListener(
                        new DocumentListener() {
                            @Override
                            public void insertUpdate(DocumentEvent documentEvent) {
                                LoaderPanel.this.syncKey();
                            }

                            @Override
                            public void removeUpdate(DocumentEvent documentEvent) {
                                LoaderPanel.this.syncKey();
                            }

                            @Override
                            public void changedUpdate(DocumentEvent documentEvent) {
                                LoaderPanel.this.syncKey();
                            }
                        });
        this.keyField.addActionListener(actionEvent -> this.requestFocusInWindow());
        this.keyField.getInputMap().put(KeyStroke.getKeyStroke("ESCAPE"), "leave");
        this.keyField
                .getActionMap()
                .put(
                        "leave",
                        new AbstractAction() {
                            @Override
                            public void actionPerformed(ActionEvent actionEvent) {
                                LoaderPanel.this.requestFocusInWindow();
                            }
                        });
        this.keyField.addMouseListener(
                new MouseAdapter() {
                    @Override
                    public void mouseEntered(MouseEvent mouseEvent) {
                        LoaderPanel.this.keyHover = true;
                        LoaderPanel.this.refreshKeyMask();
                    }

                    @Override
                    public void mouseExited(MouseEvent mouseEvent) {
                        LoaderPanel.this.keyHover = false;
                        LoaderPanel.this.refreshKeyMask();
                    }
                });
        this.add(this.keyField);
    }

    private void buildUserField() {
        this.userField = new JTextField(this.username);
        this.styleTextField(this.userField, true);
        this.userField.setHorizontalAlignment(0);
        this.userField.setBounds(
                USER_BOX.x + 2, USER_BOX.y + 1, USER_BOX.width - 4, USER_BOX.height - 2);
        this.userField.setToolTipText("3-15 characters: letters, numbers, _ or .");
        ((AbstractDocument) this.userField.getDocument())
                .setDocumentFilter(
                        new DocumentFilter() {
                            private String clean(String string) {
                                if (string == null) {
                                    return "";
                                }

                                StringBuilder stringBuilder = new StringBuilder();

                                for (int i = 0; i < string.length(); i++) {
                                    char c = string.charAt(i);
                                    if (Character.isLetterOrDigit(c) || c == '_' || c == '.') {
                                        stringBuilder.append(c);
                                    }
                                }

                                return stringBuilder.toString();
                            }

                            @Override
                            public void insertString(
                                    FilterBypass filterBypass,
                                    int i,
                                    String string,
                                    AttributeSet attributeSet)
                                    throws BadLocationException {
                                String string1 = this.clean(string);
                                int j = 15 - filterBypass.getDocument().getLength();
                                if (j > 0) {
                                    if (string1.length() > j) {
                                        string1 = string1.substring(0, j);
                                    }

                                    filterBypass.insertString(i, string1, attributeSet);
                                }
                            }

                            @Override
                            public void replace(
                                    FilterBypass filterBypass,
                                    int i,
                                    int j,
                                    String string,
                                    AttributeSet attributeSet)
                                    throws BadLocationException {
                                String string1 = this.clean(string);
                                int k = 15 - (filterBypass.getDocument().getLength() - j);
                                if (k < 0) {
                                    k = 0;
                                }

                                if (string1.length() > k) {
                                    string1 = string1.substring(0, k);
                                }

                                filterBypass.replace(i, j, string1, attributeSet);
                            }
                        });
        this.userField
                .getDocument()
                .addDocumentListener(
                        new DocumentListener() {
                            @Override
                            public void insertUpdate(DocumentEvent documentEvent) {
                                LoaderPanel.this.syncUser();
                            }

                            @Override
                            public void removeUpdate(DocumentEvent documentEvent) {
                                LoaderPanel.this.syncUser();
                            }

                            @Override
                            public void changedUpdate(DocumentEvent documentEvent) {
                                LoaderPanel.this.syncUser();
                            }
                        });
        this.userField.addActionListener(actionEvent -> this.keyField.requestFocusInWindow());
        this.userField.getInputMap().put(KeyStroke.getKeyStroke("ESCAPE"), "leave");
        this.userField
                .getActionMap()
                .put(
                        "leave",
                        new AbstractAction() {
                            @Override
                            public void actionPerformed(ActionEvent actionEvent) {
                                LoaderPanel.this.requestFocusInWindow();
                            }
                        });
        this.add(this.userField);
    }

    private void syncUser() {
        this.username = this.userField.getText().trim();
        this.dirty = true;

        try {
            this.prefs.put("username", this.username);
        } catch (Exception exception) {
        }
    }

    private void applyKeyTheme() {
        Color color = this.theme.accent();
        Color color1 = this.licenceKey.isEmpty() ? this.theme.muted() : this.theme.text();
        Color color2 = this.username.isEmpty() ? this.theme.muted() : this.theme.text();
        int i = (color1.getRGB() * 31 + color2.getRGB()) * 31 + color.getRGB();
        if (i != this.keyThemeKey) {
            this.keyThemeKey = i;
            this.keyField.setForeground(color1);
            this.keyField.setCaretColor(color);
            this.keyField.setSelectionColor(this.theme.accent(90));
            this.keyField.setSelectedTextColor(color1);
            this.userField.setForeground(color2);
            this.userField.setCaretColor(color);
            this.userField.setSelectionColor(this.theme.accent(90));
            this.userField.setSelectedTextColor(color2);
        }
    }

    private void refreshKeyMask() {
        boolean bl = this.keyHover || this.keyField.isFocusOwner();
        this.keyField.setEchoChar((char) (bl ? '\u0000' : '•'));
        this.dirty = true;
    }

    private void styleTextField(final JTextField jTextField, boolean bl) {
        jTextField.setOpaque(false);
        jTextField.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
        jTextField.setForeground(new Color(12634869));
        jTextField.setCaretColor(new Color(8037111));
        jTextField.setFont(this.sz(this.fMono, bl ? 13.5F : 12.0F));
        jTextField.setBackground(new Color(0, 0, 0, 0));
        if (jTextField.getDocument().getLength() == 0) {
            jTextField.setForeground(new Color(5660553));
        }

        jTextField.addFocusListener(
                new FocusAdapter() {
                    @Override
                    public void focusGained(FocusEvent focusEvent) {
                        if (jTextField == LoaderPanel.this.keyField) {
                            LoaderPanel.this.refreshKeyMask();
                        }

                        LoaderPanel.this.dirty = true;
                    }

                    @Override
                    public void focusLost(FocusEvent focusEvent) {
                        if (jTextField == LoaderPanel.this.keyField) {
                            LoaderPanel.this.refreshKeyMask();
                        }

                        LoaderPanel.this.dirty = true;
                    }
                });
    }

    private void syncKey() {
        this.licenceKey = new String(this.keyField.getPassword()).trim();
        this.dirty = true;

        try {
            this.prefs.put("licenceKey", this.licenceKey);
        } catch (Exception exception) {
        }
    }

    void start() {
        this.addLog("Loader ready", "info");
        this.bg.execute(
                () -> {
                    LoaderTheme.Palette palette = discoverDefaultTheme();
                    SwingUtilities.invokeLater(() -> this.applyDiscovered(palette));
                });
        this.bg.scheduleWithFixedDelay(
                () -> {
                    List<Instance> list = this.scanner.scan();
                    SwingUtilities.invokeLater(() -> this.setInstances(list));
                },
                0L,
                2L,
                TimeUnit.SECONDS);
        this.bg.scheduleWithFixedDelay(this::fetchSupportedVersions, 0L, 30L, TimeUnit.SECONDS);
        this.frameTimer = new Timer(33, actionEvent -> this.tick());
        this.frameTimer.start();
    }

    private void fetchSupportedVersions() {
        try {
            String string =
                    "ws://localhost:8080/load".replaceFirst("^wss://", "https://")
                            .replaceFirst("^ws://", "http://")
                            .replaceFirst("/load$", "/versions");
            HttpClient httpClient =
                    HttpClient.newBuilder()
                            .version(Version.HTTP_1_1)
                            .connectTimeout(Duration.ofSeconds(5L))
                            .build();
            var httpResponse =
                    httpClient.send(
                            HttpRequest.newBuilder(URI.create(string))
                                    .timeout(Duration.ofSeconds(5L))
                                    .GET()
                                    .build(),
                            BodyHandlers.ofString());
            String string1 = (String) httpResponse.body();
            HashSet<String> hashSet = new HashSet<>();
            Matcher matcher =
                    Pattern.compile("\"([^\"]+)\"")
                            .matcher(
                                    string1.substring(
                                            string1.indexOf(91) + 1,
                                            string1.lastIndexOf(93) >= 0
                                                    ? string1.lastIndexOf(93)
                                                    : string1.length()));

            while (matcher.find()) {
                hashSet.add(matcher.group(1));
            }

            this.supportedVersions = hashSet;
        } catch (Exception exception) {
        }
    }

    private boolean versionSupported(Instance instance) {
        Set<String> set = this.supportedVersions;
        if (set == null) {
            return true;
        } else if (set.contains("*")) {
            return true;
        } else {
            return instance != null && instance.version != null && !instance.version.isEmpty()
                    ? set.contains(instance.version.trim())
                    : true;
        }
    }

    void stop() {
        if (this.frameTimer != null) {
            this.frameTimer.stop();
        }

        this.bg.shutdownNow();
    }

    private void tick() {
        double d = (System.nanoTime() - this.t0) / 1.0E9;
        boolean bl = false;
        if (!this.theme.settled()) {
            this.theme.update(0.14F, d);
            bl = true;
        }

        if (this.shownPct != this.targetPct) {
            this.shownPct = this.shownPct + (this.targetPct - this.shownPct) * 0.12F;
            if (Math.abs(this.targetPct - this.shownPct) < 0.05F) {
                this.shownPct = this.targetPct;
            }

            bl = true;
        }

        float f = this.dropdownOpen ? 1.0F : 0.0F;
        if (this.dropdownAnim != f) {
            this.dropdownAnim = this.dropdownAnim + (f - this.dropdownAnim) * 0.3F;
            if (Math.abs(f - this.dropdownAnim) < 0.01F) {
                this.dropdownAnim = f;
            }

            bl = true;
        }

        for (var entry : this.hover.entrySet()) {
            float g = ((String) entry.getKey()).equals(this.hovered) ? 1.0F : 0.0F;
            float h = (Float) entry.getValue();
            if (h != g) {
                h += (g - h) * 0.25F;
                if (Math.abs(g - h) < 0.01F) {
                    h = g;
                }

                entry.setValue(h);
                bl = true;
            }
        }

        if (this.phase == LoaderPanel.Phase.INJECTING) {
            bl = true;
        }

        if (bl || this.dirty) {
            this.dirty = false;
            this.repaint();
        }
    }

    void setInstances(List<Instance> list) {
        this.dirty = true;
        HashSet<String> hashSet = new HashSet<>();

        for (Instance instance : (Iterable<Instance>) this.instances) {
            hashSet.add(instance.pid);
        }

        for (Instance instance3 : (Iterable<Instance>) list) {
            if (!hashSet.contains(instance3.pid)) {
                String string6 = instance3.name;
                String string7;
                if (instance3.version.isEmpty()) {
                    string7 = "";
                } else {
                    String string = String.valueOf(instance3.version);
                    string7 = " " + string;
                }

                String string3 = String.valueOf(instance3.pid);
                String string2 = String.valueOf(string7);
                String string1 = String.valueOf(string6);
                this.addLog(
                        "Found " + string1 + string2 + " (PID " + string3 + ")", "info");
            }
        }

        HashSet<String> hashSet1 = new HashSet<>();

        for (Instance instance1 : (Iterable<Instance>) list) {
            hashSet1.add(instance1.pid);
        }

        for (String string5 : (Iterable<String>) hashSet) {
            if (!hashSet1.contains(string5)) {
                String string4 = String.valueOf(string5);
                this.addLog("Instance PID " + string4 + " closed", "info");
            }
        }

        this.instances = list;
        Instance instance4 = null;
        if (this.selected != null) {
            for (Instance instance2 : (Iterable<Instance>) list) {
                if (instance2.pid.equals(this.selected.pid)) {
                    instance4 = instance2;
                }
            }
        }

        if (instance4 == null) {
            instance4 = list.isEmpty() ? null : (Instance) list.get(0);
            if (this.phase != LoaderPanel.Phase.INJECTING) {
                this.phase = LoaderPanel.Phase.IDLE;
                this.setStatus("Ready", null, 0.0F);
            }
        }

        this.select(instance4);
        if (this.autoInject
                && this.phase == LoaderPanel.Phase.IDLE
                && this.selected != null
                && this.selected.ready
                && !this.selected.injected
                && this.autoTried.add(this.selected.pid)) {
            this.addLog("Auto-inject enabled", "info");
            this.startInject();
        }
    }

    void select(Instance instance) {
        boolean bl =
                instance == null != (this.selected == null)
                        || instance != null && !instance.pid.equals(this.selected.pid);
        this.selected = instance;
        if (bl) {
            if (instance == null) {
                this.bg.execute(
                        () -> {
                            LoaderTheme.Palette palette = discoverDefaultTheme();
                            SwingUtilities.invokeLater(() -> this.applyDiscovered(palette));
                        });
            } else {
                Path path = instance.gameDir;
                this.bg.execute(
                        () -> {
                            LoaderTheme.Palette palette = LoaderTheme.read(path);
                            SwingUtilities.invokeLater(() -> this.applyPalette(palette, instance));
                        });
            }
        }
    }

    private void applyDiscovered(LoaderTheme.Palette palette) {
        if (palette.fromConfig() || !this.hasRemembered) {
            this.applyPalette(palette, null);
        }
    }

    void applyPalette(LoaderTheme.Palette palette, Instance instance) {
        if (palette.fromConfig()) {
            this.hasRemembered = true;

            try {
                this.prefs.put("lastTheme", LoaderTheme.toPref(palette));
            } catch (Exception exception) {
            }
        }

        this.dirty = true;
        this.theme.setTarget(palette);
        this.themeLabel = palette.name();
        this.themeFromConfig = palette.fromConfig();
        if (instance != null) {
            String string3;
            if (palette.fromConfig()) {
                string3 = palette.name();
                String string1 = String.valueOf(instance.name);
                String string = String.valueOf(string3);
                string3 = "Theme \"" + string + "\" read from " + string1 + "'s config";
            } else {
                String string2 = String.valueOf(instance.name);
                string3 = "No Clarity theme in " + string2 + " yet, using default";
            }

            this.addLog(string3, "info");
        }
    }

    private static LoaderTheme.Palette discoverDefaultTheme() {
        String string = System.getProperty("user.home", "");
        String string1 = System.getenv("APPDATA");
        ArrayList<Path> arrayList = new ArrayList<>();
        if (string1 != null) {
            arrayList.add(Paths.get(string1, ".minecraft"));
        }

        arrayList.add(Paths.get(string, ".minecraft"));
        arrayList.add(Paths.get(string, "Library", "Application Support", "minecraft"));
        ArrayList<Path> arrayList1 = new ArrayList<>();

        for (String string2 : new String[] {"PrismLauncher", "MultiMC", "PolyMC", "ATLauncher"}) {
            if (string1 != null) {
                arrayList1.add(Paths.get(string1, string2, "instances"));
            }

            arrayList1.add(Paths.get(string, ".local", "share", string2, "instances"));
            arrayList1.add(Paths.get(string, "Library", "Application Support", string2, "instances"));
        }

        for (Path path3 : (Iterable<Path>) arrayList1) {
            try (DirectoryStream<Path> directoryStream = Files.newDirectoryStream(path3)) {
                for (Path path : directoryStream) {
                    arrayList.add(path.resolve(".minecraft"));
                    arrayList.add(path.resolve("minecraft"));
                    arrayList.add(path);
                }
            } catch (Exception exception1) {
            }
        }

        Path path2 = null;
        long m = -1L;

        for (Path path4 : (Iterable<Path>) arrayList) {
            try {
                Path path1 = path4.resolve("clarity_config.json");
                if (Files.isRegularFile(path1)) {
                    long l = Files.getLastModifiedTime(path1).toMillis();
                    if (l > m) {
                        m = l;
                        path2 = path4;
                    }
                }
            } catch (Exception exception) {
            }
        }

        if (path2 != null) {
            LoaderTheme.Palette palette = LoaderTheme.read(path2);
            if (palette.fromConfig()) {
                return palette;
            }
        }

        return LoaderTheme.Palette.DEFAULT;
    }

    void setStatus(String string, Color color, float f) {
        this.statusText = string;
        this.statusColor = color;
        this.targetPct = f;
        this.dirty = true;
    }

    void setPhase(LoaderPanel.Phase phase) {
        this.phase = phase;
        this.dirty = true;
    }

    void addLog(String string, String string1) {
        this.log.addLast(
                new String[] {
                    LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")), string, string1
                });

        while (this.log.size() > 40) {
            this.log.removeFirst();
        }

        this.dirty = true;
    }

    private void startInject() {
        Instance instance = this.selected;
        if (instance != null
                && this.phase != LoaderPanel.Phase.INJECTING
                && !instance.injected
                && instance.ready) {
            String string = this.username.trim();
            String string1 = this.licenceKey.trim();
            if (!validUsername(string)) {
                this.setStatus(string.isEmpty() ? "Enter your username first" : "Username: 3-15 chars, letters/numbers/_/.", BAD, 0.0F);
                this.addLog("Invalid username", "err");
                this.phase = LoaderPanel.Phase.FAILED;
            } else if (string1.isEmpty()) {
                this.setStatus("Enter your licence key first", BAD, 0.0F);
                this.addLog("No licence key entered", "err");
                this.phase = LoaderPanel.Phase.FAILED;
            } else {
                this.phase = LoaderPanel.Phase.INJECTING;
                this.shownPct = 0.0F;
                this.targetPct = 2.0F;
                this.statusColor = null;
                this.addLog("Injecting", "info");
                this.bg.execute(
                        () -> {
                            Injector injector = new Injector();
                            String[] strings = new String[] {""};
                            Injector.Result result =
                                    injector.run(
                                            instance,
                                            "ws://localhost:8080/load",
                                            string,
                                            string1,
                                            (integer, string4) ->
                                                    SwingUtilities.invokeLater(
                                                            () -> {
                                                                String string6 =
                                                                        generalize(string4);
                                                                this.setStatus(
                                                                        string6,
                                                                        null,
                                                                        integer.intValue());
                                                                if (!string6.equals(strings[0])) {
                                                                    strings[0] = string6;
                                                                    this.addLog(
                                                                            string6, "step");
                                                                }
                                                            }));
                            SwingUtilities.invokeLater(
                                    () -> {
                                        switch (result) {
                                            case OK:
                                                instance.injected = true;
                                                this.phase = LoaderPanel.Phase.DONE;
                                                this.setStatus("Injected", null, 100.0F);
                                                this.addLog("Done. Press the Clarity key in-game to open the menu", "ok");
                                                break;
                                            case ALREADY:
                                                instance.injected = true;
                                                this.phase = LoaderPanel.Phase.DONE;
                                                this.setStatus("Already injected", null, 100.0F);
                                                this.addLog("Already injected, nothing to do", "ok");
                                                break;
                                            default:
                                                this.phase = LoaderPanel.Phase.FAILED;
                                                this.setStatus(injector.error, BAD, 0.0F);
                                                this.addLog(injector.error, "err");
                                        }
                                    });
                        });
            }
        }
    }

    static String generalize(String string) {
        String string1 = string == null ? "" : string.toLowerCase(Locale.ROOT);
        if (string1.contains("already")) {
            return "Already injected";
        } else if (string1.startsWith("injected") || string1.equals("done")) {
            return "Injected";
        } else if (string1.startsWith("download")) {
            return "Downloading";
        } else if (string1.startsWith("connect")
                || string1.startsWith("verif")
                || string1.contains("key exchange")
                || string1.startsWith("sending")
                || string1.startsWith("waiting")
                || string1.startsWith("prepar")) {
            return "Connecting";
        } else {
            return !string1.startsWith("attach")
                            && !string1.startsWith("check")
                            && !string1.startsWith("locat")
                            && !string1.startsWith("loading")
                    ? "Injecting"
                    : "Attaching";
        }
    }

    static boolean validUsername(String string) {
        if (string != null && string.length() >= 3 && string.length() <= 15) {
            boolean bl = false;

            for (int i = 0; i < string.length(); i++) {
                char c = string.charAt(i);
                if (Character.isLetterOrDigit(c)) {
                    bl = true;
                } else if (c != '_' && c != '.') {
                    return false;
                }
            }

            return bl;
        } else {
            return false;
        }
    }

    private int rowAt(Point point) {
        if (!this.dropdownOpen) {
            return -1;
        } else {
            int i = SEL.y + SEL.height + 6;
            if (point.x >= SEL.x && point.x <= SEL.x + SEL.width) {
                int j = (point.y - i) / 54;
                return point.y >= i && j >= 0 && j < Math.min(this.instances.size(), 4) ? j : -1;
            } else {
                return -1;
            }
        }
    }

    private void onMove(Point point) {
        int i = this.hoverRow;
        this.hoverRow = this.rowAt(point);
        String string = "";
        if (this.hoverRow >= 0) {
            string = "row";
        } else if (this.dropdownOpen && point.y > SEL.y + SEL.height) {
            string = "";
        } else if (BTN_CLOSE.contains(point)) {
            string = "close";
        } else if (BTN_MIN.contains(point)) {
            string = "min";
        } else if (SEL.contains(point)) {
            string = "sel";
        } else if (REFRESH.contains(point)) {
            string = "refresh";
        } else if (AUTO.contains(point)) {
            string = "auto";
        } else if (INJECT.contains(point) && this.canInject()) {
            string = "inject";
        }

        if (!string.equals(this.hovered) || this.hoverRow != i) {
            this.dirty = true;
        }

        this.hovered = string;
        this.hover.putIfAbsent(string, 0.0F);
        this.setCursor(Cursor.getPredefinedCursor(string.isEmpty() ? 0 : 12));
    }

    private void onPress(MouseEvent mouseEvent) {
        if (this.keyField.isFocusOwner() || this.userField.isFocusOwner()) {
            this.requestFocusInWindow();
        }

        if (SwingUtilities.isLeftMouseButton(mouseEvent)) {
            this.dirty = true;
            Point point = mouseEvent.getPoint();
            int i = this.rowAt(point);
            if (i >= 0) {
                this.select((Instance) this.instances.get(i));
                if (this.phase != LoaderPanel.Phase.INJECTING) {
                    this.phase = LoaderPanel.Phase.IDLE;
                    this.setStatus("Ready", null, 0.0F);
                }

                this.dropdownOpen = false;
            } else {
                if (this.dropdownOpen) {
                    this.dropdownOpen = false;
                    if (SEL.contains(point)) {
                        return;
                    }
                }

                if (BTN_CLOSE.contains(point)) {
                    this.onClose.run();
                } else if (BTN_MIN.contains(point)) {
                    this.onMinimize.run();
                } else if (SEL.contains(point)) {
                    if (this.instances.size() > 1) {
                        this.dropdownOpen = true;
                    }
                } else if (REFRESH.contains(point)) {
                    this.addLog("Rescanning…", "info");
                    this.bg.execute(
                            () -> {
                                List<Instance> list = this.scanner.scan();
                                SwingUtilities.invokeLater(() -> this.setInstances(list));
                            });
                } else if (AUTO.contains(point)) {
                    this.autoInject = !this.autoInject;

                    try {
                        this.prefs.putBoolean("autoInject", this.autoInject);
                    } catch (Exception exception) {
                    }
                } else if (INJECT.contains(point) && this.canInject()) {
                    this.startInject();
                } else {
                    if (point.y < 120) {
                        Window window = SwingUtilities.getWindowAncestor(this);
                        if (window != null) {
                            this.dragFrom =
                                    new Point(
                                            mouseEvent.getXOnScreen() - window.getX(),
                                            mouseEvent.getYOnScreen() - window.getY());
                        }
                    }
                }
            }
        }
    }

    private void onDrag(MouseEvent mouseEvent) {
        if (this.dragFrom != null) {
            Window window = SwingUtilities.getWindowAncestor(this);
            if (window != null) {
                window.setLocation(
                        mouseEvent.getXOnScreen() - this.dragFrom.x,
                        mouseEvent.getYOnScreen() - this.dragFrom.y);
            }
        }
    }

    private boolean canInject() {
        return this.selected != null
                && this.selected.ready
                && !this.selected.injected
                && this.phase != LoaderPanel.Phase.INJECTING
                && this.phase != LoaderPanel.Phase.DONE
                && this.versionSupported(this.selected);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D graphics2D = (Graphics2D) graphics.create();
        graphics2D.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics2D.setRenderingHint(
                RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        double d = (System.nanoTime() - this.t0) / 1.0E9;
        graphics2D.setComposite(AlphaComposite.Src);
        graphics2D.setColor(new Color(0, 0, 0, 0));
        graphics2D.fillRect(0, 0, this.getWidth(), this.getHeight());
        graphics2D.setComposite(AlphaComposite.SrcOver);
        if (this.sceneCache == null || this.sceneKey != this.themeKey()) {
            this.buildScene();
        }

        graphics2D.drawImage(this.sceneCache, 0, 0, null);
        RoundRectangle2D.Float float_ =
                new RoundRectangle2D.Float(
                        CARD.x, CARD.y, CARD.width - 1, CARD.height - 1, 26.0F, 26.0F);
        Shape shape = graphics2D.getClip();
        graphics2D.clip(float_);
        this.drawWindowButtons(graphics2D);
        this.drawInstanceSection(graphics2D, d);
        this.drawUserSection(graphics2D);
        this.drawKeySection(graphics2D);
        this.drawInjectButton(graphics2D, d);
        this.drawProgress(graphics2D, d);
        this.drawDropdown(graphics2D);
        graphics2D.setColor(this.theme.border(150));
        graphics2D.setStroke(new BasicStroke(1.0F));
        graphics2D.draw(float_);
        this.applyKeyTheme();
        graphics2D.dispose();
    }

    private int themeKey() {
        return ((this.theme.bg().getRGB() * 31 + this.theme.accent().getRGB()) * 31
                                + this.theme.surface().getRGB())
                        * 31
                + this.theme.accent2().getRGB();
    }

    private void buildScene() {
        GraphicsConfiguration graphicsConfiguration = this.getGraphicsConfiguration();
        BufferedImage bufferedImage =
                graphicsConfiguration != null
                        ? graphicsConfiguration.createCompatibleImage(800, 496, 3)
                        : new BufferedImage(800, 496, 2);
        Graphics2D graphics2D = bufferedImage.createGraphics();
        graphics2D.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics2D.setRenderingHint(
                RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        graphics2D.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        graphics2D.setRenderingHint(
                RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        RoundRectangle2D.Float float_ =
                new RoundRectangle2D.Float(
                        CARD.x, CARD.y, CARD.width - 1, CARD.height - 1, 26.0F, 26.0F);
        graphics2D.setComposite(AlphaComposite.Clear);
        graphics2D.fillRect(0, 0, 800, 496);
        graphics2D.setComposite(AlphaComposite.SrcOver);
        graphics2D.clip(float_);
        this.drawBackdrop(graphics2D);
        this.drawBrand(graphics2D, 0.0);
        graphics2D.dispose();
        this.sceneCache = bufferedImage;
        this.sceneKey = this.themeKey();
    }

    private void drawBackdrop(Graphics2D graphics2D) {
        byte b = 80;
        int i = Math.max(1, Math.round(49.6F));
        BufferedImage bufferedImage = new BufferedImage(b, i, 1);
        Graphics2D graphics2D1 = bufferedImage.createGraphics();
        Color color = this.theme.accent();
        Color color1 = this.theme.accent2();
        graphics2D1.setColor(mixC(this.theme.bg(), Color.BLACK, 0.3F));
        graphics2D1.fillRect(0, 0, b, i);
        this.blob(graphics2D1, b, i, 0.24F, 0.32F, 0.62F, color, 60);
        this.blob(graphics2D1, b, i, 0.72F, 0.74F, 0.66F, mixC(color, color1, 0.5F), 48);
        this.blob(graphics2D1, b, i, 0.9F, 0.14F, 0.5F, color1, 42);
        this.blob(graphics2D1, b, i, 0.06F, 0.92F, 0.46F, color, 40);
        graphics2D1.dispose();
        graphics2D.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        graphics2D.drawImage(bufferedImage, 0, 0, 800, 496, null);
        graphics2D.setColor(new Color(10, 13, 20, 92));
        graphics2D.fillRect(0, 0, 800, 496);
        graphics2D.setPaint(
                new GradientPaint(
                        232.0F,
                        0.0F,
                        new Color(8, 10, 16, 0),
                        800.0F,
                        0.0F,
                        new Color(8, 10, 16, 140)));
        graphics2D.fillRect(0, 0, 800, 496);
        graphics2D.setPaint(
                new RadialGradientPaint(
                        new Point2D.Float(400.0F, 248.0F),
                        624.0F,
                        new float[] {0.3F, 1.0F},
                        new Color[] {new Color(0, 0, 0, 0), new Color(0, 0, 0, 120)}));
        graphics2D.fillRect(0, 0, 800, 496);
        graphics2D.setPaint(
                new GradientPaint(
                        0.0F,
                        0.0F,
                        new Color(255, 255, 255, 12),
                        0.0F,
                        165.33333F,
                        new Color(255, 255, 255, 0)));
        graphics2D.fillRect(0, 0, 800, 165);
    }

    private void blob(
            Graphics2D graphics2D, int i, int j, float f, float g, float h, Color color, int k) {
        graphics2D.setPaint(
                new RadialGradientPaint(
                        new Point2D.Float(f * i, g * j),
                        Math.max(2.0F, h * i),
                        new float[] {0.0F, 1.0F},
                        new Color[] {withA(color, k), withA(color, 0)}));
        graphics2D.fillRect(0, 0, i, j);
    }

    private void drawBrand(Graphics2D graphics2D, double d) {
        short s = 161;
        byte b = 116;
        int i =
                this.logoMask == null
                        ? b
                        : Math.round(
                                (float) b * this.logoMask.getHeight() / this.logoMask.getWidth());
        short t = 184;
        int j = s - b / 2;
        int k = t - i / 2;
        float f = 0.5F;
        Color color = this.theme.accent();
        graphics2D.setPaint(
                new RadialGradientPaint(
                        new Point2D.Float(s, t),
                        158.0F,
                        new float[] {0.0F, 0.4F, 1.0F},
                        new Color[] {
                            new Color(255, 255, 255, (int) (32.0F + 16.0F * f)),
                            new Color(color.getRed(), color.getGreen(), color.getBlue(), 24),
                            new Color(255, 255, 255, 0)
                        }));
        graphics2D.fillRect(0, 20, 322, 340);
        BufferedImage bufferedImage =
                this.tintedLogo(b * 2, i * 2, mixC(this.theme.text(), Color.WHITE, 0.72F));
        if (bufferedImage != null) {
            graphics2D.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics2D.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            graphics2D.drawImage(bufferedImage, j, k, b, i, null);
        } else {
            this.text(
                    graphics2D,
                    "C",
                    this.sz(this.fSemi, 90.0F),
                    this.theme.text(),
                    s,
                    t + 32,
                    true,
                    true);
        }

        int l = k + i + 42;
        this.text(
                graphics2D,
                "CLARITY",
                this.sz(this.fSemi, 24.0F),
                Color.WHITE,
                s,
                l,
                true,
                false,
                true);
        this.text(
                graphics2D,
                "I N J E C T O R",
                this.sz(this.fReg, 10.5F),
                withA(Color.WHITE, 150),
                s,
                l + 23,
                true,
                false,
                true);
    }

    private void drawWindowButtons(Graphics2D graphics2D) {
        float f = this.hv("close");
        float g = this.hv("min");
        graphics2D.setStroke(new BasicStroke(1.6F, 1, 1));
        Point point = center(BTN_CLOSE);
        Point point1 = center(BTN_MIN);
        if (f > 0.02F) {
            graphics2D.setColor(withA(BAD, (int) (60.0F * f)));
            graphics2D.fillOval(BTN_CLOSE.x - 2, BTN_CLOSE.y - 2, 20, 20);
        }

        graphics2D.setColor(mixC(this.theme.muted(), BAD, f));
        graphics2D.drawLine(point.x - 4, point.y - 4, point.x + 4, point.y + 4);
        graphics2D.drawLine(point.x - 4, point.y + 4, point.x + 4, point.y - 4);
        if (g > 0.02F) {
            graphics2D.setColor(this.theme.text((int) (28.0F * g)));
            graphics2D.fillOval(BTN_MIN.x - 2, BTN_MIN.y - 2, 20, 20);
        }

        graphics2D.setColor(mixC(this.theme.muted(), this.theme.text(), g));
        graphics2D.drawLine(point1.x - 4, point1.y, point1.x + 4, point1.y);
    }

    private void drawInstanceSection(Graphics2D graphics2D, double m) {
        this.text(
                graphics2D,
                "INSTANCE",
                this.sz(this.fSemi, 10.5F),
                this.theme.muted(),
                356,
                134,
                true);
        float f = this.hv("auto");
        Font font = this.sz(this.fReg, 12.0F);
        this.text(
                graphics2D,
                "Auto-inject",
                font,
                mixC(this.theme.muted(), this.theme.text(), f),
                AUTO.x,
                AUTO.y + 15,
                false);
        int i = AUTO.x + AUTO.width - 34;
        int j = AUTO.y + 1;
        byte b = 34;
        byte c = 18;
        graphics2D.setColor(this.autoInject ? this.theme.accent(255) : this.theme.border(255));
        graphics2D.fill(new RoundRectangle2D.Float(i, j, b, c, c, c));
        graphics2D.setColor(this.autoInject ? this.theme.onAccent() : this.theme.muted());
        graphics2D.fillOval(i + (this.autoInject ? b - c + 3 : 3), j + 3, c - 6, c - 6);
        float g = this.hv("sel");
        RoundRectangle2D.Float float1 =
                new RoundRectangle2D.Float(
                        SEL.x, SEL.y, SEL.width, SEL.height, 16.0F, 16.0F);
        graphics2D.setColor(mixC(this.theme.surface(), this.theme.border(), 0.25F * g));
        graphics2D.fill(float1);
        graphics2D.setColor(
                mixC(
                        this.theme.border(),
                        this.theme.accent(),
                        0.55F * g + (this.dropdownOpen ? 0.45F : 0.0F)));
        graphics2D.draw(float1);
        if (this.selected == null) {
            this.text(
                    graphics2D,
                    "Waiting for Minecraft…",
                    this.sz(this.fSemi, 15.0F),
                    this.theme.text(),
                    SEL.x + 24,
                    SEL.y + 30,
                    false);
            this.text(
                    graphics2D,
                    "Launch the game and it shows up here",
                    this.sz(this.fReg, 12.0F),
                    this.theme.muted(),
                    SEL.x + 24,
                    SEL.y + 49,
                    false);
        } else {
            this.drawInstanceRow(
                    graphics2D, this.selected, SEL.x, SEL.y, SEL.width, SEL.height, true);
            if (this.instances.size() > 1) {
                this.drawChevron(
                        graphics2D,
                        SEL.x + SEL.width - 28,
                        SEL.y + SEL.height / 2,
                        this.dropdownAnim);
            }
        }

        float h = this.hv("refresh");
        RoundRectangle2D.Float float2 =
                new RoundRectangle2D.Float(
                        REFRESH.x, REFRESH.y, REFRESH.width, REFRESH.height, 16.0F, 16.0F);
        graphics2D.setColor(mixC(this.theme.surface(), this.theme.border(), 0.25F * h));
        graphics2D.fill(float2);
        graphics2D.setColor(mixC(this.theme.border(), this.theme.accent(), 0.55F * h));
        graphics2D.draw(float2);
        Point point = center(REFRESH);
        graphics2D.setColor(mixC(this.theme.muted(), this.theme.accent(), h));
        graphics2D.setStroke(new BasicStroke(1.8F, 1, 1));
        double d = h * 90.0F;
        graphics2D.draw(new Double(point.x - 7, point.y - 7, 14.0, 14.0, 40.0 + d, 270.0, 0));
        double e = Math.toRadians(40.0 + d);
        double k = point.x + 7.0 * Math.cos(e);
        double l = point.y - 7.0 * Math.sin(e);
        Path2D.Double double1 = new Path2D.Double();
        double1.moveTo(k + 4.0, l - 1.0);
        double1.lineTo(k, l + 4.0);
        double1.lineTo(k - 3.0, l - 2.0);
        double1.closePath();
        graphics2D.fill(double1);
    }

    private void drawField(
            Graphics2D graphics2D,
            String string,
            Rectangle rectangle,
            boolean bl,
            boolean bl1,
            String string1) {
        this.text(
                graphics2D,
                string,
                this.sz(this.fSemi, 10.5F),
                this.theme.muted(),
                356,
                rectangle.y - 10,
                true);
        RoundRectangle2D.Float float_ =
                new RoundRectangle2D.Float(
                        rectangle.x, rectangle.y, rectangle.width, rectangle.height, 12.0F, 12.0F);
        if (bl) {
            graphics2D.setColor(this.theme.accent(40));
            graphics2D.fill(
                    new RoundRectangle2D.Float(
                            rectangle.x - 2,
                            rectangle.y - 2,
                            rectangle.width + 4,
                            rectangle.height + 4,
                            14.0F,
                            14.0F));
        }

        graphics2D.setColor(this.theme.surface(200));
        graphics2D.fill(float_);
        graphics2D.setColor(bl ? this.theme.accent() : this.theme.border(200));
        graphics2D.setStroke(new BasicStroke(bl ? 1.5F : 1.0F));
        graphics2D.draw(float_);
        if (bl1) {
            this.text(
                    graphics2D,
                    string1,
                    this.sz(this.fMono, 13.0F),
                    this.theme.muted(),
                    rectangle.x + rectangle.width / 2,
                    rectangle.y + 26,
                    true,
                    true);
        }
    }

    private void drawUserSection(Graphics2D graphics2D) {
        this.drawField(
                graphics2D,
                "USERNAME",
                USER_BOX,
                this.userField.isFocusOwner(),
                this.username.isEmpty(),
                "your clarity username");
    }

    private void drawKeySection(Graphics2D graphics2D) {
        this.drawField(
                graphics2D,
                "LICENCE KEY",
                KEY_BOX,
                this.keyField.isFocusOwner(),
                this.licenceKey.isEmpty(),
                "CLR-XXXXX-XXXXX-XXXXX-XXXXX");
    }

    private void drawInstanceRow(
            Graphics2D graphics2D, Instance instance, int i, int j, int k, int l, boolean bl) {
        int m = i + 22;
        int n = k - (m - i) - 52;
        String string =
                this.ellipsize(
                        graphics2D, instance.name, this.sz(this.fSemi, bl ? 15.0F : 14.0F), n);
        this.text(
                graphics2D,
                string,
                this.sz(this.fSemi, bl ? 15.0F : 14.0F),
                this.theme.text(),
                m,
                j + l / 2 - 2,
                false);
        String string3 =
                String.valueOf(instance.injected ? " · injected" : (!instance.ready ? " · starting" : ""));
        String string2 = String.valueOf(instance.subtitle());
        String string1 = string2 + string3;
        this.text(
                graphics2D,
                this.ellipsize(graphics2D, string1, this.sz(this.fMono, 11.0F), n),
                this.sz(this.fMono, 11.0F),
                instance.injected ? OK : this.theme.muted(),
                m,
                j + l / 2 + 15,
                false);
    }

    private void drawChevron(Graphics2D graphics2D, int i, int j, float f) {
        graphics2D.setColor(this.theme.muted());
        graphics2D.setStroke(new BasicStroke(1.8F, 1, 1));
        Path2D.Double double_ = new Path2D.Double();
        if (f > 0.5F) {
            double_.moveTo(i - 5, j + 2);
            double_.lineTo(i, j - 3);
            double_.lineTo(i + 5, j + 2);
        } else {
            double_.moveTo(i - 5, j - 2);
            double_.lineTo(i, j + 3);
            double_.lineTo(i + 5, j - 2);
        }

        graphics2D.draw(double_);
    }

    private void drawInjectButton(Graphics2D graphics2D, double d) {
        boolean bl = this.canInject();
        float f = this.hv("inject");
        Rectangle rectangle = INJECT;
        RoundRectangle2D.Float float1 =
                new RoundRectangle2D.Float(
                        rectangle.x, rectangle.y, rectangle.width, rectangle.height, 16.0F, 16.0F);
        boolean bl1 = this.phase == LoaderPanel.Phase.INJECTING;
        boolean bl2 =
                this.phase == LoaderPanel.Phase.DONE
                        || this.selected != null && this.selected.injected;
        String string =
                this.selected == null
                        ? "Waiting for Minecraft"
                        : (bl1
                                ? "Injecting"
                                : (bl2
                                        ? "Injected"
                                        : (!this.selected.ready
                                                ? "Waiting for game window"
                                                : (!this.versionSupported(this.selected)
                                                        ? "Unsupported version"
                                                        : (this.phase == LoaderPanel.Phase.FAILED
                                                                ? "Retry"
                                                                : "Inject")))));
        if (bl) {
            for (int i = 9; i >= 1; i--) {
                graphics2D.setColor(
                        this.theme.accent((int) ((7.0F + 12.0F * f) * (10 - i) / 9.0F)));
                graphics2D.fill(
                        new RoundRectangle2D.Float(
                                rectangle.x - i,
                                rectangle.y - i + 4,
                                rectangle.width + 2 * i,
                                rectangle.height + 2 * i,
                                16 + i,
                                16 + i));
            }

            graphics2D.setColor(lighten(this.theme.accent(), 0.06F * f));
            graphics2D.fill(float1);
            graphics2D.setColor(new Color(255, 255, 255, 30));
            graphics2D.setStroke(new BasicStroke(1.0F));
            graphics2D.draw(float1);
            this.text(
                    graphics2D,
                    string,
                    this.sz(this.fSemi, 16.5F),
                    this.theme.onAccent(),
                    rectangle.x + rectangle.width / 2,
                    rectangle.y + rectangle.height / 2 + 6,
                    true,
                    true);
        } else if (bl1) {
            graphics2D.setPaint(
                    new GradientPaint(
                            rectangle.x,
                            rectangle.y,
                            this.theme.accent(150),
                            rectangle.x + rectangle.width,
                            rectangle.y,
                            this.theme.accent2(150)));
            graphics2D.fill(float1);
            Shape shape = graphics2D.getClip();
            graphics2D.clip(float1);
            float g = (float) (d * 220.0 % (rectangle.width + 160)) - 80.0F;
            graphics2D.setPaint(
                    new GradientPaint(
                            rectangle.x + g,
                            rectangle.y,
                            new Color(255, 255, 255, 0),
                            rectangle.x + g + 60.0F,
                            rectangle.y,
                            new Color(255, 255, 255, 60)));
            graphics2D.fillRect(rectangle.x, rectangle.y, rectangle.width, rectangle.height);
            graphics2D.setClip(shape);
            String string2 = String.valueOf(dots(d));
            String string1 = String.valueOf(string);
            this.text(
                    graphics2D,
                    string1 + string2,
                    this.sz(this.fSemi, 16.0F),
                    this.theme.onAccent(),
                    rectangle.x + rectangle.width / 2 - 8,
                    rectangle.y + rectangle.height / 2 + 6,
                    true,
                    true);
        } else {
            graphics2D.setColor(this.theme.surface());
            graphics2D.fill(float1);
            graphics2D.setColor(this.theme.border());
            graphics2D.draw(float1);
            Color color = bl2 ? this.theme.text() : this.theme.muted();
            this.text(
                    graphics2D,
                    string,
                    this.sz(this.fSemi, bl2 ? 16.0F : 15.0F),
                    color,
                    rectangle.x + rectangle.width / 2,
                    rectangle.y + rectangle.height / 2 + 5,
                    true,
                    true);
        }
    }

    private void drawProgress(Graphics2D graphics2D, double d) {
        if (this.phase != LoaderPanel.Phase.IDLE) {
            Rectangle rectangle = BAR;
            boolean bl =
                    this.phase == LoaderPanel.Phase.INJECTING
                            || this.phase == LoaderPanel.Phase.DONE;
            if (bl) {
                graphics2D.setColor(this.theme.border(255));
                graphics2D.fill(
                        new RoundRectangle2D.Float(
                                rectangle.x,
                                rectangle.y,
                                rectangle.width,
                                rectangle.height,
                                rectangle.height,
                                rectangle.height));
            }

            float f = Math.max(0.0F, Math.min(100.0F, this.shownPct));
            int i = (int) (rectangle.width * f / 100.0F);
            if (bl && i > 0) {
                Color color = this.phase == LoaderPanel.Phase.FAILED ? BAD : this.theme.accent();
                Color color1 = this.phase == LoaderPanel.Phase.FAILED ? BAD : this.theme.accent2();

                for (int j = 3; j >= 1; j--) {
                    graphics2D.setColor(withA(color, 14));
                    graphics2D.fill(
                            new RoundRectangle2D.Float(
                                    rectangle.x,
                                    rectangle.y - j * 1.5F,
                                    i,
                                    rectangle.height + j * 3,
                                    rectangle.height + j * 3,
                                    rectangle.height + j * 3));
                }

                graphics2D.setPaint(
                        new GradientPaint(
                                rectangle.x,
                                0.0F,
                                color1,
                                rectangle.x + Math.max(i, 1),
                                0.0F,
                                color));
                graphics2D.fill(
                        new RoundRectangle2D.Float(
                                rectangle.x,
                                rectangle.y,
                                i,
                                rectangle.height,
                                rectangle.height,
                                rectangle.height));
            }

            boolean bl1 = this.phase == LoaderPanel.Phase.INJECTING;
            int k = rectangle.x;
            if (bl1) {
                graphics2D.setColor(this.theme.accent());
                graphics2D.setStroke(new BasicStroke(2.0F, 1, 1));
                double e = d * 300.0;
                graphics2D.draw(
                        new Double(rectangle.x, rectangle.y + 12, 12.0, 12.0, -e, 260.0, 0));
                k += 20;
            }

            Color color2 = this.statusColor != null ? this.statusColor : this.theme.text();
            this.text(
                    graphics2D,
                    this.ellipsize(
                            graphics2D,
                            this.statusText,
                            this.sz(this.fSemi, 13.0F),
                            rectangle.width - 70),
                    this.sz(this.fSemi, 13.0F),
                    color2,
                    k,
                    rectangle.y + 29,
                    false);
            if (bl1 || this.phase == LoaderPanel.Phase.DONE) {
                String string = String.valueOf(Math.round(f));
                String string2 = string + "%";
                Font font = this.sz(this.fMono, 12.0F);
                Color color3 = this.theme.muted();
                int l = rectangle.x + rectangle.width;
                FontMetrics fontMetrics = graphics2D.getFontMetrics(this.sz(this.fMono, 12.0F));
                String string1 = String.valueOf(Math.round(f));
                this.text(
                        graphics2D,
                        string2,
                        font,
                        color3,
                        l - fontMetrics.stringWidth(string1 + "%"),
                        rectangle.y + 29,
                        false);
            }
        }
    }

    private void drawDropdown(Graphics2D graphics2D) {
        if (!(this.dropdownAnim < 0.03F) && this.instances.size() >= 2) {
            int i = Math.min(this.instances.size(), 4);
            int j = SEL.y + SEL.height + 6;
            float f = Math.min(1.0F, this.dropdownAnim);
            int k = i * 54 + 8;

            for (int l = 8; l >= 1; l--) {
                graphics2D.setColor(new Color(0, 0, 0, (int) (f * (4 + (8 - l) * 2))));
                graphics2D.fill(
                        new RoundRectangle2D.Float(
                                SEL.x - l,
                                j - l + 4,
                                SEL.width + 2 * l,
                                k + 2 * l,
                                16 + l,
                                16 + l));
            }

            RoundRectangle2D.Float float1 =
                    new RoundRectangle2D.Float(SEL.x, j, SEL.width, k, 16.0F, 16.0F);
            graphics2D.setColor(mixC(this.theme.surface(), this.theme.bg(), 0.15F));
            graphics2D.fill(float1);
            graphics2D.setColor(this.theme.border());
            graphics2D.draw(float1);

            for (int m = 0; m < i; m++) {
                int n = j + 4 + m * 54;
                Instance instance = (Instance) this.instances.get(m);
                boolean bl = m == this.hoverRow;
                boolean bl1 = this.selected != null && instance.pid.equals(this.selected.pid);
                if (bl || bl1) {
                    graphics2D.setColor(bl ? this.theme.accent(34) : this.theme.accent(18));
                    graphics2D.fill(
                            new RoundRectangle2D.Float(
                                    SEL.x + 4, n, SEL.width - 8, 54.0F, 12.0F, 12.0F));
                }

                this.drawInstanceRow(graphics2D, instance, SEL.x, n, SEL.width, 54, false);
            }
        }
    }

    private Font sz(Font font, float f) {
        return this.sizeCache
                .computeIfAbsent(font, font1 -> new HashMap<>())
                .computeIfAbsent(f, font::deriveFont);
    }

    private float hv(String string) {
        return this.hover.getOrDefault(string, 0.0F);
    }

    private static Point center(Rectangle rectangle) {
        return new Point(rectangle.x + rectangle.width / 2, rectangle.y + rectangle.height / 2);
    }

    private void text(
            Graphics2D graphics2D,
            String string,
            Font font,
            Color color,
            int i,
            int j,
            boolean bl) {
        this.text(graphics2D, string, font, color, i, j, false, false, bl);
    }

    private void text(
            Graphics2D graphics2D,
            String string,
            Font font,
            Color color,
            int i,
            int j,
            boolean bl,
            boolean bl1) {
        this.text(graphics2D, string, font, color, i, j, bl, false, false);
    }

    private void text(
            Graphics2D graphics2D,
            String string,
            Font font,
            Color color,
            int i,
            int j,
            boolean bl,
            boolean bl2,
            boolean bl1) {
        if (bl1) {
            Font font1 = font;
            font =
                    this.trackCache.computeIfAbsent(
                            font1,
                            font2 ->
                                    font2.deriveFont(
                                            Collections.singletonMap(
                                                    TextAttribute.TRACKING, 0.12F)));
        }

        graphics2D.setFont(font);
        graphics2D.setColor(color);
        int k = graphics2D.getFontMetrics().stringWidth(string);
        graphics2D.drawString(string, bl ? i - k / 2 : i, j);
    }

    private String ellipsize(Graphics2D graphics2D, String string, Font font, int i) {
        FontMetrics fontMetrics = graphics2D.getFontMetrics(font);
        if (fontMetrics.stringWidth(string) <= i) {
            return string;
        }

        while (string.length() > 1) {
            String string1 = String.valueOf(string);
            if (fontMetrics.stringWidth(string1 + "…") <= i) {
                break;
            }

            string = string.substring(0, string.length() - 1);
        }

        String string2 = String.valueOf(string);
        return string2 + "…";
    }

    private static String dots(double d) {
        return ".".repeat(1 + (int) (d * 2.5) % 3);
    }

    private static Color withA(Color color, int i) {
        return new Color(
                color.getRed(), color.getGreen(), color.getBlue(), Math.max(0, Math.min(255, i)));
    }

    private static Color mixC(Color color, Color color1, float f) {
        f = Math.max(0.0F, Math.min(1.0F, f));
        return new Color(
                Math.round(color.getRed() + (color1.getRed() - color.getRed()) * f),
                Math.round(color.getGreen() + (color1.getGreen() - color.getGreen()) * f),
                Math.round(color.getBlue() + (color1.getBlue() - color.getBlue()) * f),
                Math.round(color.getAlpha() + (color1.getAlpha() - color.getAlpha()) * f));
    }

    private static Color lighten(Color color, float f) {
        return mixC(color, Color.WHITE, f);
    }

    private BufferedImage tintedLogo(int i, int j, Color color) {
        if (this.logoMask != null && i >= 1 && j >= 1) {
            int k = (color.getRGB() * 31 + i) * 31 + j;
            if (this.logoTinted != null && k == this.logoTintKey) {
                return this.logoTinted;
            }

            this.logoTintKey = k;
            BufferedImage bufferedImage = scaleSmooth(this.logoMask, i, j);
            Graphics2D graphics2D = bufferedImage.createGraphics();
            graphics2D.setComposite(AlphaComposite.SrcIn);
            graphics2D.setColor(color);
            graphics2D.fillRect(0, 0, bufferedImage.getWidth(), bufferedImage.getHeight());
            graphics2D.dispose();
            this.logoTinted = bufferedImage;
            return bufferedImage;
        } else {
            return null;
        }
    }

    private static BufferedImage scaleSmooth(BufferedImage bufferedImage, int i, int j) {
        BufferedImage bufferedImage1 = bufferedImage;

        while (bufferedImage1.getWidth() / 2 >= i && bufferedImage1.getHeight() / 2 >= j) {
            bufferedImage1 =
                    scaleOnce(
                            bufferedImage1,
                            bufferedImage1.getWidth() / 2,
                            bufferedImage1.getHeight() / 2);
        }

        return scaleOnce(bufferedImage1, i, j);
    }

    private static BufferedImage scaleOnce(BufferedImage bufferedImage, int i, int j) {
        BufferedImage bufferedImage1 = new BufferedImage(i, j, 2);
        Graphics2D graphics2D = bufferedImage1.createGraphics();
        graphics2D.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        graphics2D.setRenderingHint(
                RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        graphics2D.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics2D.drawImage(bufferedImage, 0, 0, i, j, null);
        graphics2D.dispose();
        return bufferedImage1;
    }

    private BufferedImage loadLogo() {
        for (String string : new String[] {"/assets/clarity/textures/fx/clarity_logo_clean.png", "/assets/clarity/textures/fx/clarity_logo.png", "/assets/clarity/icon.png"}) {
            try (InputStream inputStream = LoaderPanel.class.getResourceAsStream(string)) {
                if (inputStream != null) {
                    BufferedImage bufferedImage = ImageIO.read(inputStream);
                    if (bufferedImage != null) {
                        int i = bufferedImage.getWidth();
                        int j = bufferedImage.getHeight();
                        int k = i;
                        int l = j;
                        int m = -1;
                        int n = -1;

                        for (int o = 0; o < j; o++) {
                            for (int p = 0; p < i; p++) {
                                if (bufferedImage.getRGB(p, o) >>> 24 > 24) {
                                    if (p < k) {
                                        k = p;
                                    }

                                    if (p > m) {
                                        m = p;
                                    }

                                    if (o < l) {
                                        l = o;
                                    }

                                    if (o > n) {
                                        n = o;
                                    }
                                }
                            }
                        }

                        if (m >= 0) {
                            BufferedImage bufferedImage1 =
                                    new BufferedImage(m - k + 1, n - l + 1, 2);
                            Graphics2D graphics2D = bufferedImage1.createGraphics();
                            graphics2D.drawImage(bufferedImage, -k, -l, null);
                            graphics2D.dispose();
                            return bufferedImage1;
                        }
                    }
                }
            } catch (Exception exception) {
            }
        }

        return null;
    }

    private static Font font(String string, String string1, int i) {
        try (InputStream inputStream = LoaderPanel.class.getResourceAsStream(string)) {
            if (inputStream != null) {
                return Font.createFont(0, inputStream).deriveFont(13.0F);
            }
        } catch (Exception exception) {
        }

        return new Font(string1, i, 13);
    }

    void debugSnap() {
        this.theme.snap();
        this.shownPct = this.targetPct;
        this.dropdownAnim = this.dropdownOpen ? 1.0F : 0.0F;
        this.dirty = true;
    }

    void debugOpenDropdown(boolean bl) {
        this.dropdownOpen = bl;
    }

    enum Phase {
        IDLE,
        INJECTING,
        DONE,
        FAILED;

        private static LoaderPanel.Phase[] $values() {
            return new LoaderPanel.Phase[] {IDLE, INJECTING, DONE, FAILED};
        }

    }
}
