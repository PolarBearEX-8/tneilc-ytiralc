package dev.clarity.clickgui;

import com.google.gson.JsonObject;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.Map.Entry;
import java.util.function.Consumer;
import java.util.function.Supplier;
import dev.clarity.config.ConfigFiles;
import dev.clarity.config.ConfigSchema;
import dev.clarity.fakebase.Schematic;
import dev.clarity.friends.Friend;
import dev.clarity.friends.FriendManager;
import dev.clarity.friends.FriendSettings;
import dev.clarity.friends.Friends;
import dev.clarity.friends.online.CloudConfigs;
import dev.clarity.friends.online.DirectMessages;
import dev.clarity.friends.online.DiscordAvatars;
import dev.clarity.friends.online.GlobalChat;
import dev.clarity.friends.online.PresenceClient;
import dev.clarity.modules.client.CustomRotations;
import dev.clarity.modules.visual.playermodel.ImportedModelRenderer;
import dev.clarity.nvg.Emoji;
import dev.clarity.nvg.HudEditorPanel;
import dev.clarity.nvg.HudLayout;
import dev.clarity.preview.Previews;
import dev.clarity.script.Modes;
import dev.clarity.util.Chroma;
import dev.clarity.util.CustomSounds;
import dev.clarity.util.UiSounds;
import net.minecraft.client.Minecraft;

public final class ClickGui {
    public static final String GUI_MODULE = "Click GUI";
    static final String[] SPECIAL =
            new String[] {"Friends", "Themes", "Configs", "Clarity API", "GUI"};
    static final LinkedHashMap<String, List<GuiData.Setting>> GUI_SECTIONS = new LinkedHashMap<>();
    static final List<GuiData.Setting> GUI_SETTINGS = new ArrayList<>();
    static final Map<String, Object> GUI_DEFAULTS = new HashMap<>();
    static final String[] BG_ON = new String[] {"Aurora", "Nebula", "Waves", "Shadows", "Solid"};
    static final String[] FONTS =
            new String[] {
                "Inter", "Roboto", "Poppins", "Montserrat", "Outfit", "JetBrains Mono", "Pixelify Sans"
            };
    private static String lastPage;
    private static String pendingExpand;
    final GuiData data;
    final GuiStore store;
    final Anim an = new Anim();
    Theme th = Theme.from(Map.of());
    float sw;
    float sh;
    float mx = -9999.0F;
    float my = -9999.0F;
    float wx;
    float wy;
    float ww;
    float wh;
    float winScale = 1.0F;
    float winCx;
    float winCy;
    float wmx;
    float wmy;
    long lastNanos = 0L;
    float time = 0.0F;
    float open = 0.0F;
    boolean closing = false;
    boolean closed = false;
    String page;
    float pageSwitchAt = 0.0F;
    final TextField search = new TextField(48);
    TextField focused;
    Runnable focusCommit;
    String listenModule;
    String listenSetting;
    final Set<String> expanded = new HashSet<>();
    final Map<String, Float> measured = new HashMap<>();
    final Map<String, float[]> scroll = new HashMap<>();
    Consumer<Float> drag;
    Consumer<float[]> drag2;
    ClickGui.Pop pop;
    final List<ClickGui.Hit> hits = new ArrayList<>();
    final List<ClickGui.Toast> toasts = new ArrayList<>();
    final List<ClickGui.Ripple> ripples = new ArrayList<>();
    String hoverModule;
    float hoverSince;
    String confirmId;
    float confirmAt;
    final TextField nameField = new TextField(32);
    final TextField addField = new TextField(64);
    float clipX = -1000000.0F;
    float clipY = -1000000.0F;
    float clipW = 2000000.0F;
    float clipH = 2000000.0F;
    int layer = 0;
    static final int SNAP_NONE = 0;
    static final int SNAP_CLOSE = 1;
    static final int SNAP_THEME = 2;
    int snapRequest = 0;
    boolean haveSnapshot = false;
    boolean snapPass = false;
    float closeStart = -1.0F;
    String closeStyle = "Fade";
    float[][] shards;
    String pendingThemeName;
    List<String> pendingThemeCols;
    float themeAt = -99.0F;
    float themeOx;
    float themeOy;
    String themeStyle = "Ripple";
    Theme oldTheme;
    float sideW = 210.0F;
    final float[] sidebarNavScroll = new float[3];
    float[] sidebarNavRect = null;
    boolean pageSlide = true;
    String sideModule = null;
    String sideShown = null;
    float sideSwitchAt = -1.0F;
    float sideOpenK = 0.0F;
    final float[] sideScroll = new float[3];
    float[] sideRect = null;
    private float winFx = Float.NaN;
    private float winFy = Float.NaN;
    private float grabX;
    private float grabY;
    private static final int MAIN = 1;
    private static final int SIDE = 2;
    private static final int SETTINGS = 3;
    private int dragging;
    private boolean sideFloat;
    private boolean setFloat;
    private boolean editing;
    private boolean editPreview;
    private float sideFx;
    private float sideFy;
    private float setFx;
    private float setFy;
    private float baseW;
    private float contX;
    private float contW;
    private float barX;
    private float barY;
    private float panX;
    private float panY;
    private boolean world;
    private static final float GAP = 14.0F;
    private static final int LEGACY = 0;
    private static final int CLARITY = 1;
    private static final int DROPDOWN = 2;
    private int lay = -1;
    private float contY;
    private float contH;
    private float panH;
    private final float[] findBox = new float[4];
    private final float[] barBox = new float[4];
    private float sheetShift;
    private static final float COL_GAP = 10.0F;
    private static final float COL_HEAD = 44.0F;
    private static final float COL_ROW = 32.0F;
    private final Map<String, float[]> colPos = new HashMap<>();
    private final Set<String> colFold = new HashSet<>();
    private final List<String> colOrder = new ArrayList<>();
    private final Map<String, float[]> colBox = new HashMap<>();
    private Runnable dropped;
    private String colBack = "";
    private float colW;
    private float colMax;
    private float colShift;
    private float stackRoom;
    private boolean colMoved;
    private boolean stack;
    private boolean stackCheck;
    private final float[][] grabbed = new float[4][];
    final ApiPage api = new ApiPage(this);
    private final Map<String, Float> pendingScroll = new HashMap<>();
    private int restoreFrames = 0;
    String dragId;
    String focusId;
    final TextField chatField = new TextField(256);
    final Map<String, float[]> chatScroll = new HashMap<>();
    private final Map<String, List<String>> chatWrapCache = new HashMap<>();
    private Consumer<Float> chatWheel;
    String friendsTab = "Friends";
    private static final String[] PAGE_TABS = new String[] {"Friends", "Chat", "Messages"};
    final TextField dmField = new TextField(256);
    String dmTarget;
    private List<Emoji.Entry> emojiSug = List.of();
    private TextField emojiSugField;
    private String emojiSugQ;
    private String emojiSugDismissed;
    private int emojiSugSel;
    final TextField cfgName = new TextField(40);
    final TextField cfgDesc = new TextField(300);
    final TextField cfgServer = new TextField(60);
    final TextField cfgSearch = new TextField(60);
    final TextField cfgCode = new TextField(12);
    String profilesTab = "Local";
    String uploadSource = "Current setup";
    String uploadVisibility = "Private";
    private String searchSeen = "";
    private float searchEditAt = 0.0F;
    private static final String[] PROFILE_TABS = new String[] {"Local", "My Cloud", "Browse"};
    private static final String[] PROFILE_TAB_ICONS = new String[] {"Profiles", "cloud", "search"};
    static final String CLIENT = "Client";
    Runnable nameEnter;
    private Map<String, String> idNames;
    private String tipText;
    private String tipKey;
    final Map<String, ClickGui.AiSpot> aiAnchors = new HashMap<>();
    private float sliderFrac = 0.5F;
    static final String ADD_SKIN = "__add_skin__";
    static GuiStore displayStore;
    private float peekUntil = -1.0F;
    private static final String MODEL_OPEN = "Open models folder…";
    private static final String MODEL_RELOAD = "Reload model";
    private static final String MODEL_NONE = "No file selected";
    private List<String> modelFilesCache = List.of();
    private long modelFilesAt;
    private static final String SCHEM_OPEN = "Open schematics folder…";

    private static void section(String string, GuiData.Setting... settings) {
        GUI_SECTIONS.put(string, List.of(settings));
        GUI_SETTINGS.addAll(List.of(settings));

        for (GuiData.Setting setting : settings) {
            GUI_DEFAULTS.putIfAbsent(setting.name, setting.defaultValue());
        }
    }

    private static GuiData.Setting def(
            String string, String string1, Object object, Object object1) {
        return def(string, string1, object, object1, null);
    }

    private static GuiData.Setting def(
            String string, String string1, Object object, Object object1, Map<String, List<Object>> map) {
        ArrayList<Object> arrayList = new ArrayList<>(List.of(string, string1));
        arrayList.add(object);
        if (object1 != null) {
            arrayList.add(object1);
        }

        if (map != null) {
            arrayList.add(new LinkedHashMap<>(map));
        }

        return GuiData.Setting.of(arrayList);
    }

    public ClickGui(GuiData guiData, GuiStore guiStore) {
        this.data = guiData;
        this.store = guiStore;
        displayStore = guiStore;
        String string = lastPage;
        if (string == null && guiStore.gui("Last Page") instanceof String string1) {
            string = string1;
        }

        if ("Profiles".equals(string)) {
            string = "Configs";
        }

        if (string == null
                || !guiData.categories.containsKey(string)
                        && !Arrays.asList(SPECIAL).contains(string)) {
            this.page =
                    guiData.categories.isEmpty()
                            ? "GUI"
                            : (String) guiData.categories.keySet().iterator().next();
        } else {
            this.page = string;
        }

        this.pageSwitchAt = -1.0F;
        this.upgradeDefaults();
        UiSounds.play(UiSounds.Sound.OPEN);

        try {
            if (this.gbool("Save State", false)) {
                this.restoreState();
            }
        } catch (Throwable throwable) {
        }

        if (pendingExpand != null) {
            this.expanded.add(pendingExpand);
            pendingExpand = null;
        }

        this.an.set("open", 0.0F);
    }

    private void upgradeDefaults() {
        double d = num(this.store.gui("Layout Version"), 0.0);
        if (!(d >= 3.0)) {
            this.store.setGui("Settings Panel", "Side Panel");
            this.store.setGui("Layout Version", 3);
            if (!(d >= 2.0)) {
                for (String string : new String[] {"Open Animation", "Close Animation"}) {
                    if ("Zoom".equals(this.store.gui(string))) {
                        this.store.setGui(string, "Fade");
                    }
                }

                this.store.setGui("Sound Pack", "Crisp");
            }
        }
    }

    public float openProgress() {
        return this.closing && this.closeStart >= 0.0F
                ? 1.0F - Anim.ease(this.closeT() * 1.15F)
                : this.open;
    }

    public boolean isClosed() {
        return this.closed;
    }

    public void close() {
        if (!this.closing) {
            UiSounds.play(UiSounds.Sound.CLOSE);
            this.closing = true;
            this.pop = null;
            this.focused = null;
            this.listenModule = null;
            this.listenSetting = null;
            this.drag = null;
            this.drag2 = null;
            this.closeStyle = this.gstr("Close Animation", "Fade");
            this.closeStart = -1.0F;
            if (!"Fade".equals(this.closeStyle)) {
                this.snapRequest = 1;
            } else {
                this.closeStart = this.time;
            }

            lastPage = this.page;

            try {
                this.store.setGui("Last Page", this.page);
            } catch (Throwable throwable1) {
            }

            try {
                this.saveState();
            } catch (Throwable throwable) {
            }
        }
    }

    public float scale() {
        return (float) num(this.store.gui("Scale"), 1.0);
    }

    public String background() {
        Object object = this.store.gui("Background");
        return object == null ? "Aurora" : String.valueOf(object);
    }

    public boolean backgroundOn() {
        return !this.peeking() && !this.clearGlass() && !"None".equals(this.background());
    }

    public boolean liquidGlass() {
        return this.layoutOf() > 0;
    }

    public float glassRefraction() {
        return this.gnum("Glass Refraction", 1.0);
    }

    private boolean clearGlass() {
        return this.liquidGlass() && !"Background".equals(this.gstr("Glass Backdrop", "Clear"));
    }

    public float backgroundDim() {
        return (float) num(this.get("Click GUI", "Background Dim"), 0.42);
    }

    public boolean blurWindowOnly() {
        return "Window Only".equals(this.gstr("Blur Area", "Everywhere"));
    }

    public boolean frosted() {
        return bool(this.get("Click GUI", "Frosted Panels"), true);
    }

    public boolean crispText() {
        return bool(this.get("Click GUI", "Smooth Text"), true);
    }

    public boolean wantsScene() {
        return !this.peeking() && (this.backgroundOn() || this.frosted() || this.liquidGlass());
    }

    public int blur() {
        return (int) Math.round(num(this.store.gui("Blur"), 3.0));
    }

    public Theme theme() {
        return this.th;
    }

    public int bgAccent() {
        return this.oldTheme != null && !"Fade".equals(this.themeStyle)
                ? Theme.mix(this.oldTheme.accent, this.th.accent, this.themeP())
                : this.th.accent;
    }

    public int bgAccent2() {
        return this.oldTheme != null && !"Fade".equals(this.themeStyle)
                ? Theme.mix(this.oldTheme.accent2, this.th.accent2, this.themeP())
                : this.th.accent2;
    }

    public int snapshotRequest() {
        return this.snapRequest;
    }

    public void renderSnapshot(Canvas canvas, float f, float g) {
        this.sw = f;
        this.sh = g;
        this.an.frame(0.0F, this.an_speed());
        canvas.setFontFamily(this.gstr("Font", "Inter"));
        this.readLayout();
        this.layoutWindow(1.0F);
        this.hits.clear();
        this.layer = 0;
        this.noClip();
        this.snapPass = true;

        try {
            canvas.save();
            this.drawMain(canvas);
            canvas.restore();
        } finally {
            this.snapPass = false;
        }
    }

    public void snapshotTaken(boolean bl) {
        int i = this.snapRequest;
        this.snapRequest = 0;
        this.haveSnapshot = bl;
        if (i == 1) {
            if (!bl) {
                this.closeStyle = "Fade";
            }

            this.closeStart = this.time;
            this.buildShards();
        } else if (i == 2) {
            this.oldTheme = this.th;
            if (this.pendingThemeName != null) {
                this.store.applyTheme(this.pendingThemeName, this.pendingThemeCols);
            }

            if (this.pendingThemeName != null) {
                String string = String.valueOf(this.pendingThemeName);
                this.toast(string + " applied");
            }

            this.pendingThemeName = null;
            this.pendingThemeCols = null;
            this.themeAt = bl ? this.time : -99.0F;
            if (!bl) {
                this.oldTheme = null;
            }
        }
    }

    public boolean animating() {
        return this.an.busy() || this.closing || !this.toasts.isEmpty() || this.drag != null;
    }

    public void mouseMove(float f, float g) {
        this.mx = f;
        this.my = g;
        this.toWindow();
        if (this.dragging != 0) {
            if (this.editing) {
                this.movePanel(this.dragging, this.mx - this.grabX, this.my - this.grabY);
            } else {
                this.moveAll(this.mx - this.grabX, this.my - this.grabY);
            }
        }

        if (this.drag != null) {
            this.drag.accept(this.wmx);
        }

        if (this.drag2 != null) {
            this.drag2.accept(new float[] {this.wmx, this.wmy});
        }
    }

    public void mouseDown(float f, float g, int i) {
        this.mouseMove(f, g);
        if (!this.closing) {
            if (this.peeking()) {
                this.peekUntil = -1.0F;
            } else if (this.listenModule == null && this.listenSetting == null) {
                if (this.editing) {
                    this.editDown(i);
                } else {
                    ClickGui.Hit hit = this.hitAt(this.wmx, this.wmy);
                    if (this.pop == null || hit != null && hit.layer != 0) {
                        this.api.blur();
                        if (this.focused != null) {
                            Runnable runnable = this.focusCommit;
                            this.focused = null;
                            this.focusCommit = null;
                            if (runnable != null) {
                                runnable.run();
                            }
                        }

                        if (hit == null) {
                            if (i == 0) {
                                this.startDrag(this.panelAt(this.wmx, this.wmy));
                            }
                        } else {
                            Runnable runnable1 = i == 1 ? hit.right : (i == 0 ? hit.click : null);
                            if (runnable1 != null) {
                                UiSounds.beginClick();

                                try {
                                    runnable1.run();
                                } finally {
                                    UiSounds.endClick(this.drag != null || this.drag2 != null);
                                }
                            }
                        }
                    } else {
                        this.pop = null;
                        this.focused = null;
                    }
                }
            } else if (i == 0) {
                this.listenModule = null;
                this.listenSetting = null;
            } else {
                this.applyListen(
                        switch (i) {
                            case 1 -> "Right Click";
                            case 2 -> "Middle Click";
                            default -> {
                                String string = String.valueOf(i + 1);
                                yield "Mouse " + string;
                            }
                        });
            }
        }
    }

    public void mouseUp(float f, float g, int i) {
        this.mouseMove(f, g);
        this.drag = null;
        this.drag2 = null;
        if (this.dragging != 0) {
            this.dragging = 0;
            this.savePanels();
        }

        if (this.dropped != null) {
            Runnable runnable = this.dropped;
            this.dropped = null;
            runnable.run();
        }
    }

    public void scroll(float f, float g, float h) {
        this.mouseMove(f, g);
        if (!this.editing) {
            if (this.pop != null && !this.pop.color && this.inPop(this.wmx, this.wmy)) {
                this.pop.scrollT -= h * 26.0F;
            } else {
                ClickGui.Hit hit = this.hitAt(this.wmx, this.wmy);
                if (hit != null && hit.wheel != null) {
                    hit.wheel.accept(h);
                } else {
                    if (this.lay == 2) {
                        String string = this.colUnder(this.wmx, this.wmy);
                        if (string == null) {
                            return;
                        }

                        if (!string.isEmpty()) {
                            var map = this.scroll;
                            String string1 = String.valueOf(string);
                            float[] i =
                                    map.computeIfAbsent("col:" + string1, string2 -> new float[3]);
                            i[0] = Math.max(0.0F, Math.min(i[2], i[0] - h * 52.0F));
                            return;
                        }
                    }

                    if (this.sideRect != null
                            && this.wmx >= this.sideRect[0]
                            && this.wmx <= this.sideRect[0] + this.sideRect[2]
                            && this.wmy >= this.sideRect[1]
                            && this.wmy <= this.sideRect[1] + this.sideRect[3]) {
                        this.sideScroll[0] =
                                Math.max(
                                        0.0F,
                                        Math.min(
                                                this.sideScroll[2],
                                                this.sideScroll[0] - h * 58.0F));
                    } else if (this.sidebarNavRect != null
                            && this.wmx >= this.sidebarNavRect[0]
                            && this.wmx <= this.sidebarNavRect[0] + this.sidebarNavRect[2]
                            && this.wmy >= this.sidebarNavRect[1]
                            && this.wmy <= this.sidebarNavRect[1] + this.sidebarNavRect[3]) {
                        this.sidebarNavScroll[0] =
                                Math.max(
                                        0.0F,
                                        Math.min(
                                                this.sidebarNavScroll[2],
                                                this.sidebarNavScroll[0] - h * 58.0F));
                    } else {
                        float[] j =
                                this.scroll.computeIfAbsent(
                                        this.pageKey(), string2 -> new float[3]);
                        j[0] = Math.max(0.0F, Math.min(j[2], j[0] - h * 52.0F));
                    }
                }
            }
        }
    }

    public boolean key(int i, int j) {
        if (this.closing) {
            return true;
        }

        if (this.editing) {
            if (i == 256 || i == 345 || i == 257) {
                this.editLayout(false);
            } else if (i == 344) {
                this.editLayout(false);
                this.close();
            }

            return true;
        } else {
            boolean bl = (j & 2) != 0;
            if (this.listenModule == null && this.listenSetting == null) {
                if (this.pop != null
                        && this.pop.ids
                        && i == 256
                        && !this.pop.filter.text.isEmpty()) {
                    this.pop.filter.set("");
                    return true;
                }

                if (this.pop != null
                        && this.pop.ids
                        && (i == 257 || i == 335)
                        && this.focused == this.pop.filter
                        && !this.pop.filter.text.isEmpty()) {
                    List<GuiData.Entry> list =
                            this.idView(this.pop, this.idSelection(this.pop.module, this.pop.key));
                    if (!list.isEmpty()) {
                        this.idToggle(this.pop, ((GuiData.Entry) list.get(0)).id());
                    }

                    return true;
                } else {
                    if (this.search.text.isEmpty()
                            && this.page.equals("Clarity API")
                            && this.api.key(i, j)) {
                        return true;
                    }

                    if (this.focused == null
                            || !this.api.field(this.focused)
                            || i != 256 && i != 257 && i != 335) {
                        if (this.focused != null && (i == 257 || i == 335)) {
                            if (this.focused == this.cfgCode) {
                                this.focused = null;
                                this.loadCode();
                                return true;
                            }

                            if (this.focused == this.cfgSearch) {
                                this.focused = null;
                                CloudConfigs.query = this.cfgSearch.text.trim();
                                this.searchSeen = CloudConfigs.query;
                                CloudConfigs.refreshBrowse(false);
                                return true;
                            }

                            if (this.focused == this.cfgName
                                    || this.focused == this.cfgDesc
                                    || this.focused == this.cfgServer) {
                                this.focused = null;
                                return true;
                            }
                        }

                        if (this.focused != null
                                && (this.focused == this.chatField || this.focused == this.dmField)
                                && this.emojiKey(i)) {
                            return true;
                        }

                        if (this.focused != null && this.focused == this.dmField) {
                            if (i == 257 || i == 335) {
                                this.sendDmField();
                                return true;
                            }

                            if (i == 256) {
                                this.focused = null;
                                return true;
                            }
                        }

                        if (this.focused != null && this.focused == this.chatField) {
                            if (i == 257 || i == 335) {
                                this.sendChatField();
                                return true;
                            }

                            if (i == 256) {
                                this.focused = null;
                                return true;
                            }
                        }

                        if (this.focused != null
                                && this.focused == this.nameField
                                && this.nameEnter != null) {
                            if (i == 257 || i == 335) {
                                this.nameEnter.run();
                                return true;
                            }

                            if (i == 256) {
                                this.nameField.set("");
                                this.focused = null;
                                this.nameEnter = null;
                                return true;
                            }
                        }

                        if (this.focused == null) {
                            if (i == 256) {
                                if (this.pop != null) {
                                    this.pop = null;
                                    return true;
                                } else if (!this.search.text.isEmpty()) {
                                    this.search.set("");
                                    return true;
                                } else {
                                    this.close();
                                    return true;
                                }
                            } else if (i == 344) {
                                this.close();
                                return true;
                            } else if (i == 345) {
                                this.editLayout(true);
                                return true;
                            } else if (bl && i == 70) {
                                this.focus(this.search, null);
                                return true;
                            } else {
                                return false;
                            }
                        } else if (i != 256 && i != 257 && i != 335) {
                            if (this.focused.key(i, bl, this.store.clipboard())) {
                                if (this.focused == this.search) {
                                    this.resetScroll();
                                }

                                if (this.focusCommit != null
                                        && this.focused != this.search
                                        && !this.typingField(this.focused)
                                        && (this.pop == null || this.focused != this.pop.filter)) {
                                    this.focusCommit.run();
                                }

                                return true;
                            } else {
                                return true;
                            }
                        } else {
                            if (this.focusCommit != null) {
                                this.focusCommit.run();
                            }

                            if (this.focused == this.search && i == 256) {
                                this.search.set("");
                            }

                            this.focused = null;
                            return true;
                        }
                    } else {
                        boolean bl1 = this.focused == this.api.code && i != 256;
                        this.focused = null;
                        if (bl1) {
                            this.api.openCode();
                        }

                        return true;
                    }
                }
            } else {
                this.applyListen(i == 256 ? "NONE" : KeyNames.name(i));
                return true;
            }
        }
    }

    public void chars(String string) {
        if (!this.closing && !this.editing) {
            if (!this.search.text.isEmpty()
                    || !this.page.equals("Clarity API")
                    || !this.api.chars(string)) {
                if (this.focused == null && this.pop != null && !this.pop.color) {
                    this.focus(this.pop.filter, null);
                }

                if (this.focused != null) {
                    this.focused.type(string);
                    if (this.focused == this.search) {
                        this.resetScroll();
                    }

                    if (this.focusCommit != null
                            && !this.typingField(this.focused)
                            && (this.pop == null || this.focused != this.pop.filter)) {
                        this.focusCommit.run();
                    }
                }
            }
        }
    }

    public void render(Canvas canvas, float f, float g, long l) {
        this.aiAnchors.clear();
        float h = this.lastNanos == 0L ? 0.0F : (float) (l - this.lastNanos) / 1.0E9F;
        this.lastNanos = l;
        this.time += h;
        this.sw = f;
        this.sh = g;
        this.an.frame(h, this.an_speed());
        if (!this.data.categories.containsKey(this.page)
                && !Arrays.asList(SPECIAL).contains(this.page)) {
            this.page =
                    this.data.categories.isEmpty()
                            ? "GUI"
                            : (String) this.data.categories.keySet().iterator().next();
            lastPage = this.page;
        }

        canvas.setFontFamily(this.gstr("Font", "Inter"));
        this.th = Theme.from(this.store.theme());
        if (Chroma.active()) {
            this.th.accent = 0xFF000000 | Chroma.accent();
            this.th.accent2 = 0xFF000000 | Chroma.accent2();
        }

        if (this.oldTheme != null && this.themeP() >= 1.0F) {
            this.oldTheme = null;
            this.themeAt = -99.0F;
        }

        if (this.oldTheme != null && "Fade".equals(this.themeStyle)) {
            this.th = Theme.lerp(this.oldTheme, this.th, Anim.ease(this.themeP()));
        }

        this.ripples.removeIf(ripple -> this.time - ripple.at() > 1.0F);
        this.readLayout();
        if (this.lay > 0) {
            this.th.muted = Theme.mix(this.th.muted, this.th.text, 0.42F);
            this.th.border = Theme.mix(this.th.border, this.th.text, 0.22F);
        }

        if (this.peeking() && !this.closing) {
            this.hits.clear();
            this.layer = 0;
            this.noClip();
            float n = Math.max(0.0F, this.peekUntil - this.time);
            String string = String.valueOf((int) Math.ceil(n));
            String string2 = "Testing in world · click anywhere to come back (" + string + "s)";
            float o = canvas.textWidth("inter-med", 12.0F, string2) + 32.0F;
            canvas.shadow(
                    f / 2.0F - o / 2.0F,
                    18.0F,
                    o,
                    32.0F,
                    this.soft(16.0F),
                    14.0F,
                    Theme.a(-16777216, 0.45F));
            canvas.rect(
                    f / 2.0F - o / 2.0F,
                    18.0F,
                    o,
                    32.0F,
                    this.soft(16.0F),
                    Theme.a(this.th.bg, 0.82F));
            canvas.stroke(
                    f / 2.0F - o / 2.0F,
                    18.0F,
                    o,
                    32.0F,
                    this.soft(16.0F),
                    1.0F,
                    Theme.a(this.th.accent, 0.7F));
            canvas.text("inter-med", 12.0F, f / 2.0F, 34.0F, 18, this.th.text, string2);
        } else if (this.closing) {
            if (this.closeStart < 0.0F) {
                this.closeStart = this.time;
                this.closeStyle = "Fade";
                this.haveSnapshot = false;
            }

            float m = this.closeT();
            if (m >= 1.0F) {
                this.closed = true;
            } else {
                this.hits.clear();
                this.layer = 0;
                this.noClip();
                this.drawClose(canvas, m);
                this.drawToasts(canvas);
            }
        } else {
            this.open = this.an.spring("open", 1.0F, 620.0F, 50.0F);
            this.layoutWindow(this.open);
            this.toWindow();
            this.hits.clear();
            this.layer = 0;
            this.noClip();
            if (this.clearGlass() && !this.world) {
                float i = this.backgroundDim() * 0.55F * Math.min(1.0F, this.open);
                canvas.rect(0.0F, 0.0F, f, g, 0.0F, Theme.a(-16777216, i));
            }

            String string1 = this.gstr("Open Animation", "Fade");
            boolean bl = "CRT".equals(string1);
            float j = 1.0F;
            canvas.save();
            if (bl) {
                float k = Anim.easeOutQuart(Math.min(1.0F, this.open / 0.4F));
                j = Anim.easeOutQuart(Math.max(0.0F, (this.open - 0.35F) / 0.65F));
                canvas.alpha(Math.min(1.0F, this.open * 4.0F));
                canvas.translate(this.winCx, this.winCy);
                canvas.scale2(Math.max(0.003F, k), 0.01F + 0.99F * j);
                canvas.translate(-this.winCx, -this.winCy);
            } else {
                canvas.alpha(
                        "Slide".equals(string1)
                                ? Math.min(1.0F, this.open * 2.0F)
                                : Math.min(1.0F, this.open * 1.15F));
                canvas.translate(this.winCx, this.winCy);
                canvas.scale(this.winScale);
                canvas.translate(-this.winCx, -this.winCy);
            }

            this.drawWindow(canvas);
            if (bl && j < 0.999F) {
                canvas.rect(
                        this.wx,
                        this.wy,
                        this.ww,
                        this.wh,
                        this.winR(),
                        Theme.a(-1, (1.0F - j) * 0.85F));
            }

            canvas.restore();
            this.drawThemeTransition(canvas);
            this.drawToasts(canvas);
            if (!this.editing) {
                this.drawTooltip(canvas);
            }
        }
    }

    private int layoutOf() {
        return switch (this.gstr("Layout", "Clarity")) {
            case "Legacy" -> 0;
            case "Dropdown" -> 2;
            default -> 1;
        };
    }

    private void readLayout() {
        int i = this.layoutOf();
        if (i != this.lay) {
            if (this.lay >= 0) {
                this.winFx = this.winFy = Float.NaN;
                this.an.set("open", 0.0F);
                this.pop = null;
                this.dragging = 0;
                this.sidebarNavRect = null;
                this.sideRect = null;
                if (this.editing) {
                    this.editing = false;
                    this.editPreview = false;
                }
            }

            this.lay = i;
            if (this.lay == 2) {
                this.loadColumns();
            }
        }
    }

    private boolean sideOut() {
        return this.sideFloat && this.lay == 0;
    }

    private boolean setOut() {
        return this.setFloat && this.lay == 0;
    }

    private String posKey() {
        return this.lay == 1 ? "Window Position Clarity" : "Window Position";
    }

    private static void box(float[] f, float g, float h, float i, float j) {
        f[0] = g;
        f[1] = h;
        f[2] = i;
        f[3] = j;
    }

    private float[] freeSize() {
        return new float[] {this.gnum("Window Width", 960.0) * 1.2F, this.gnum("Window Height", 640.0) * 1.25F};
    }

    private void layoutFree(float f) {
        if (this.lay == 2) {
            this.layoutColumns(f);
        } else {
            float[] g = this.freeSize();
            this.ww = Math.min(g[0], this.sw - 48.0F - this.sideWidth() - 14.0F);
            this.wh = Math.min(g[1], this.sh - 48.0F);
            this.baseW = this.ww;
            this.loadWinPos();
            float h =
                    Anim.ease(
                            this.sideOpenK =
                                    this.an.to(
                                            "§sideOpen",
                                            this.sideModule != null ? 1.0F : 0.0F,
                                            15.0F));
            float i = this.sideWidth();
            this.wx =
                    Math.max(
                            0.0F,
                            Math.min(this.sw - this.ww, this.winFx * this.sw - this.ww / 2.0F));
            this.wy =
                    Math.max(
                            0.0F,
                            Math.min(this.sh - this.wh, this.winFy * this.sh - this.wh / 2.0F));
            if (this.world) {
                this.wx = (this.sw - this.ww) / 2.0F;
                this.wy = (this.sh - this.wh) / 2.0F;
            }

            float j =
                    Math.max(
                            12.0F,
                            Math.min(
                                    this.sw - 24.0F - this.ww - 14.0F - i,
                                    this.wx - (i + 14.0F) / 2.0F));
            this.sheetShift = (this.wx - j) * h;
            this.wx = this.wx - this.sheetShift;
            this.winScale = 1.0F;
            if (!this.snapPass) {
                switch (this.gstr("Open Animation", "Fade")) {
                    case "Pop":
                        this.wy = this.wy + (1.0F - Anim.easeOutQuart(f)) * 26.0F;
                        this.winScale = 0.9F + 0.1F * Anim.easeOutBack(Math.min(1.0F, f * 1.02F));
                        break;
                    case "Slide":
                        this.wy = this.wy + (1.0F - Anim.easeOutQuart(f)) * this.sh * 0.4F;
                        break;
                    case "Zoom":
                        this.winScale =
                                1.0F - this.zoomAmt() + this.zoomAmt() * Anim.easeOutBack(f);
                        break;
                    case "Fade":
                        this.winScale = 0.975F + 0.025F * Math.min(1.0F, f);

                    default:
                        break;
                }
            }

            this.barX = this.wx;
            this.barY = this.wy;
            this.winCx = this.wx + this.ww / 2.0F;
            this.winCy = this.wy + this.wh / 2.0F;
            float k = 186.0F;
            this.contX = this.wx + k;
            this.contW = this.ww - k;
            this.contY = this.wy;
            this.contH = this.wh;
            float l = Math.min(260.0F, this.contW * 0.42F);
            box(this.findBox, this.contX + this.contW - l - 26.0F, this.wy + 24.0F, l, 38.0F);
            this.panX = this.wx + this.ww + 14.0F + (1.0F - h) * 26.0F;
            this.panY = this.wy;
            this.panH = this.wh;
            this.winCx += (i + 14.0F) / 2.0F * h;
        }
    }

    private float[] clipNow() {
        return new float[] {this.clipX, this.clipY, this.clipW, this.clipH};
    }

    private void pane(Canvas canvas, float f, float g, float h, float i, float j, float k) {
        canvas.shadow(
                f,
                g + 10.0F,
                h,
                i,
                j,
                34.0F,
                Theme.a(-16777216, 0.34F * Math.min(1.5F, this.gnum("Shadow", 1.0))));
        canvas.liquid(
                f,
                g,
                h,
                i,
                j,
                this.th.accent,
                this.th.accent2,
                0.0F,
                this.th.bg,
                Math.min(0.96F, k * (0.35F + 1.6F * this.gnum("Glass Tint", 0.4))),
                this.clipNow());
    }

    private void drawFree(Canvas canvas) {
        float f = this.winR();
        float g = this.wmx;
        float h = this.wmy;
        boolean bl = this.editing && !this.snapPass;
        if (bl) {
            this.wmx = -100000.0F;
            this.wmy = -100000.0F;
        }

        if (this.lay == 2) {
            this.drawColumns(canvas);
        } else {
            this.pane(canvas, this.wx, this.wy, this.ww, this.wh, f + 14.0F, 0.62F);
            this.drawSheetNav(canvas);
            this.drawContent(canvas);
            canvas.rect(
                    this.findBox[0],
                    this.findBox[1],
                    this.findBox[2],
                    this.findBox[3],
                    this.findR(this.findBox[3]),
                    Theme.a(-16777216, this.th.light ? 0.06F : 0.22F));
            this.drawFind(canvas, this.findBox, 40.0F);
            this.drawSettingsPanel(canvas, f);
        }

        if (bl) {
            this.wmx = g;
            this.wmy = h;
            this.tipKey = null;
            if (this.lay == 1) {
                this.hits.clear();
            }

            this.drawEditor(canvas);
        }

        if (this.pop != null && !this.snapPass) {
            this.drawPop(canvas);
        }
    }

    private void drawFind(Canvas canvas, float[] f, float g) {
        float h = f[0];
        float i = f[1];
        float j = f[2];
        float k = f[3];
        float l = this.findR(k);
        boolean bl = this.focused == this.search;
        float m = this.an.to("searchFocus", bl ? 1.0F : 0.0F, 14.0F);
        float n = 13.5F;
        if (m > 0.01F) {
            canvas.stroke(
                    h + 0.75F,
                    i + 0.75F,
                    j - 1.5F,
                    k - 1.5F,
                    l,
                    1.5F,
                    Theme.a(this.th.accent, 0.9F * m));
        }

        Icons.draw(
                canvas,
                "search",
                h + g - 19.0F,
                i + k / 2.0F,
                16.0F,
                Theme.mix(this.th.muted, this.th.accent, m));
        canvas.save();
        canvas.scissor(h + g - 2.0F, i, j - g - 12.0F, k);
        if (this.search.text.isEmpty() && !bl) {
            canvas.text("inter", n, h + g, i + k / 2.0F, 17, this.th.muted, "Search modules…");
        } else {
            canvas.text("inter", n, h + g, i + k / 2.0F, 17, this.th.text, this.search.text);
            if (bl) {
                this.caret(canvas, "inter", n, h + g, i + k / 2.0F, this.search);
            }
        }

        canvas.restore();
        this.hit(h, i, j, k, () -> this.focus(this.search, null), null);
    }

    private List<String> navItems() {
        ArrayList<String> arrayList = new ArrayList<>(this.data.categories.keySet());
        if (arrayList.remove("Client")) {
            arrayList.add("Client");
        }

        return arrayList;
    }

    private int logoTint() {
        return switch (this.gstr("Logo Tint", "Accent")) {
            case "Accent 2" ->
                    this.th.accent2;
            case "Text" ->
                    this.th.text;
            case "Original" -> -1;
            default -> this.th.accent;
        };
    }

    private static boolean ownPfp(
            Canvas canvas, PresenceClient.License license, float f, float g, float h) {
        if (license != null && license.avatar() != null && !license.avatar().isEmpty()) {
            byte[] b = DiscordAvatars.bytes(license.avatar());
            if (b != null) {
                String string = String.valueOf(license.avatar());
                if (canvas.imageBytes(
                        "pfp:" + string, b, f - h, g - h, h * 2.0F, h * 2.0F, h, 1.0F)) {
                    return true;
                }
            }

            return false;
        } else {
            return false;
        }
    }

    private void drawAccountMini(Canvas canvas, float f, float g, float h, float i) {
        String string = accountName();
        String string1 = System.getProperty("clarity.username", "");
        if (string1.isEmpty()) {
            string1 = string;
        }

        PresenceClient.License license = PresenceClient.license();
        float j = 15.0F;
        float k = f + j;
        float l = g + i / 2.0F;
        canvas.circle(k, l, j, Theme.a(this.th.text, 0.1F));
        if (!ownPfp(canvas, license, k, l, j)) {
            canvas.circle(k, l - 3.9F, 4.5F, Theme.a(this.th.muted, 0.85F));
            float[] m = new float[26];

            for (int n = 0; n < 13; n++) {
                double d = Math.PI + Math.PI * n / 12.0;
                m[n * 2] = k + (float) Math.cos(d) * 8.6F;
                m[n * 2 + 1] = l + 10.2F + (float) Math.sin(d) * 7.1F;
            }

            canvas.fillPoly(m, Theme.a(this.th.muted, 0.85F));
        }

        float o = k + j + 10.0F;
        float p = f + h - o;
        canvas.text(
                "inter-sb",
                13.0F,
                o,
                l - 8.0F,
                17,
                this.th.text,
                this.ellipsize(canvas, "inter-sb", 13.0F, string1, p));
        String string6 = "inter-med";
        float q = l + 9.0F;
        int r = license == null ? this.th.muted : this.th.accent;
        String string8;
        if (license == null) {
            string8 = "UID not available";
        } else {
            String string2 = String.valueOf(license.uid());
            string8 = "UID " + string2;
        }

        canvas.text(string6, 10.5F, o, q, 17, r, string8);
        if (this.in(f, g, h, i) && this.pop == null) {
            string6 = "account";
            String string7;
            if (string1.equals(string)) {
                string7 = "";
            } else {
                String string3 = String.valueOf(string);
                string7 = "Account " + string3 + ". ";
            }

            String string5 = String.valueOf(license == null ? "Your license number shows here once you are connected to Clarity." : license.summary());
            String string4 = String.valueOf(string7);
            this.hoverTip(string6, string4 + string5);
        } else {
            this.hoverSinceReset("account");
        }
    }

    private void drawGlassBar(Canvas canvas) {
        float f = this.barBox[0];
        float g = this.barBox[1];
        float h = this.barBox[2];
        float i = this.barBox[3];
        float j = Math.min(i / 2.0F - 10.0F, nest(this.barR(), 10.0F));
        float k = 168.0F;
        float l = f + 10.0F;
        float m = h - k - 46.0F - 6.0F * (SPECIAL.length - 1);
        float n = 0.0F;

        for (String string : SPECIAL) {
            n += canvas.textWidth("inter-med", 13.0F, string) + 46.0F;
        }

        boolean bl1 = n <= m;
        float u = bl1 ? Math.min(26.0F, (m - n) / SPECIAL.length) : 0.0F;

        for (String string1 : SPECIAL) {
            float o =
                    bl1
                            ? canvas.textWidth("inter-med", 13.0F, string1) + 46.0F + u
                            : Math.min(150.0F, m / SPECIAL.length);
            boolean bl = this.search.text.isEmpty() && string1.equals(this.page);
            Anim anim = this.an;
            String string2 = String.valueOf(string1);
            float p = anim.to("specA:" + string2, bl ? 1.0F : 0.0F, 24.0F);
            anim = this.an;
            String string3 = String.valueOf(string1);
            float q =
                    anim.to(
                            "specH:" + string3,
                            !bl && this.in(l, g + 10.0F, o, i - 20.0F) && this.pop == null
                                    ? 1.0F
                                    : 0.0F,
                            24.0F);
            if (p > 0.01F) {
                canvas.liquid(
                        l,
                        g + 10.0F,
                        o,
                        i - 20.0F,
                        j,
                        this.glassTint(this.th.accent),
                        this.glassTint(this.th.accent2),
                        0.86F * p,
                        this.th.bg,
                        0.2F,
                        this.clipNow());
            }

            if (q > 0.01F) {
                canvas.rect(l, g + 10.0F, o, i - 20.0F, j, Theme.a(this.th.text, 0.08F * q));
            }

            int r = Theme.mix(Theme.mix(this.th.muted, this.th.text, q), this.glassOn(), p);
            float s = canvas.textWidth("inter-med", 13.0F, string1);
            float t = bl1 ? l + o / 2.0F - (s + 26.0F) / 2.0F + 8.0F : l + o / 2.0F;
            Icons.draw(canvas, string1, t, g + i / 2.0F, 17.0F, r);
            if (bl1) {
                canvas.text("inter-med", 13.0F, t + 18.0F, g + i / 2.0F, 17, r, string1);
            }

            this.hit(
                    l,
                    g + 10.0F,
                    o,
                    i - 20.0F,
                    () -> this.switchPage(bl ? this.colBack : string1),
                    null);
            String string4 = String.valueOf(string1);
            this.aiAnchor("page:" + string4, l, g + 10.0F, o, i - 20.0F);
            l += o + 6.0F;
        }

        float v = f + h - k - 14.0F;
        canvas.line(
                v - 14.0F, g + 18.0F, v - 14.0F, g + i - 18.0F, 1.0F, Theme.a(this.th.text, 0.16F));
        this.drawAccountMini(canvas, v, g, k, i);
    }

    private void drawSheetNav(Canvas canvas) {
        this.sidebarNavRect = null;
        float f = this.wx + 20.0F;
        float g = 154.0F;
        float h = 36.0F;
        float i = this.wy + 54.0F;
        float j = f + 4.0F - 0.25F * h;
        float k = i - 0.762F * h;
        int l = this.logoTint();
        if (this.gbool("Logo Glow", true)) {
            canvas.glow(
                    j + h / 2.0F,
                    k + h / 2.0F,
                    22.0F + 4.0F * (float) Math.sin(this.time * 1.8F),
                    Theme.a(l, 0.24F));
        }

        if (!canvas.logo(j, k, h, l, 1.0F)) {
            canvas.text("inter-sb", 21.0F, f + 4.0F, i, 65, l, "C");
        }

        canvas.text("inter-sb", 21.0F, j + 0.746F * h + 3.5F, i, 65, this.th.text, "larity");
        List<String> list = this.navItems();
        int m = list.size();
        list.addAll(Arrays.asList(SPECIAL));
        float n = this.wy + 86.0F;
        float o = 66.0F;
        float p = 25.0F;
        float q = Math.max(24.0F, Math.min(38.0F, (this.wh - 86.0F - o - p) / list.size()));
        int r = this.search.text.isEmpty() ? list.indexOf(this.page) : -1;
        float s = this.an.to("sheetDotA", r >= 0 ? 1.0F : 0.0F, 20.0F);
        float t =
                r >= 0
                        ? this.an.spring(
                                "sheetDot", r * q + (r >= m ? p : 0.0F) + q / 2.0F, 700.0F, 50.0F)
                        : 0.0F;
        if (r >= 0 && s > 0.01F) {
            canvas.glow(f + 5.0F, n + t, 13.0F, Theme.a(this.th.accent, 0.5F * s));
            canvas.circle(f + 5.0F, n + t, 3.6F, Theme.a(this.th.accent, s));
        }

        for (int u = 0; u < list.size(); u++) {
            String string = (String) list.get(u);
            float v = n + u * q + (u >= m ? p : 0.0F);
            Anim anim = this.an;
            String string1 = String.valueOf(string);
            float w = anim.to("sheetNav:" + string1, u == r ? 1.0F : 0.0F, 18.0F);
            anim = this.an;
            String string2 = String.valueOf(string);
            float x =
                    anim.to(
                            "navHover:" + string2,
                            u != r && this.in(f, v, g, q) && this.pop == null ? 1.0F : 0.0F,
                            24.0F);
            canvas.text(
                    u == r ? "inter-sb" : "inter-med",
                    14.5F,
                    f + 6.0F + 12.0F * w,
                    v + q / 2.0F,
                    17,
                    Theme.mix(this.th.muted, this.th.text, Math.max(w, x * 0.8F)),
                    string);
            this.hit(f, v, g, q, () -> this.switchPage(string), null);
            String string3 = String.valueOf(string);
            this.aiAnchor("page:" + string3, f, v, g, q);
        }

        float y = n + m * q + p / 2.0F;
        canvas.line(f + 4.0F, y, f + g - 8.0F, y, 1.0F, Theme.a(this.th.text, 0.14F));
        this.drawAccountMini(canvas, f + 2.0F, this.wy + this.wh - o, g + 2.0F, o - 8.0F);
    }

    private float drawSheetRows(
            Canvas canvas, List<GuiData.Module> list, float f, float g, float h, float i, boolean bl, boolean bl1) {
        int j = h >= 520.0F ? 2 : 1;
        int k = 0;
        float l = 22.0F;
        float m = (h - l * (j - 1)) / j;
        float n = g;

        for (GuiData.Module module : (Iterable<GuiData.Module>) list) {
            float o = Anim.easeOutQuart((i - 0.007F * Math.min(k, 12)) / 0.2F);
            float p =
                    this.drawModuleCard(canvas, module, f + k % j * (m + l), g, m, o, bl1, bl)
                            + 3.0F;
            n = Math.max(n, p);
            if (++k % j == 0) {
                g = p;
            }
        }

        return n;
    }

    private void loadColumns() {
        this.colPos.clear();
        this.colFold.clear();
        this.colOrder.clear();
        this.colBox.clear();

        for (String string : String.valueOf(this.store.gui("Column Positions")).split("\\|")) {
            String[] strings = string.split(":");
            if (strings.length == 4 && this.data.categories.containsKey(strings[0])) {
                this.colOrder.add(strings[0]);
                if ("1".equals(strings[3])) {
                    this.colFold.add(strings[0]);
                }

                try {
                    float f = Float.parseFloat(strings[1]);
                    float g = Float.parseFloat(strings[2]);
                    if (f >= 0.0F && f <= 1.0F && g >= 0.0F && g <= 1.0F) {
                        this.colPos.put(strings[0], new float[] {f, g});
                    }
                } catch (NumberFormatException numberFormatException) {
                }
            }
        }
    }

    private void saveColumns() {
        StringBuilder stringBuilder = new StringBuilder();

        for (String string : this.columns()) {
            float[] f = (float[]) this.colPos.get(string);
            if (f != null || this.colFold.contains(string)) {
                if (stringBuilder.length() > 0) {
                    stringBuilder.append('|');
                }

                stringBuilder
                        .append(string)
                        .append(
                                f == null
                                        ? ":-1:-1:"
                                        : String.format(Locale.ROOT, ":%.4f:%.4f:", f[0], f[1]))
                        .append(this.colFold.contains(string) ? 1 : 0);
            }
        }

        this.store.setGui("Column Positions", stringBuilder.toString());
    }

    private List<String> columns() {
        List<String> list = this.navItems();
        list.sort(Comparator.comparingInt(this.colOrder::indexOf));
        return list;
    }

    private void layoutColumns(float f) {
        int i = Math.max(1, this.data.categories.size());
        this.colW =
                Math.max(
                        108.0F,
                        Math.min(
                                this.gnum("Window Width", 960.0) * 0.19F,
                                (this.sw - 48.0F - 10.0F * (i - 1)) / i));
        this.colMax = Math.min(this.gnum("Window Height", 640.0) * 1.22F, this.sh - 112.0F);
        this.wx = 0.0F;
        this.wy = 0.0F;
        this.ww = this.sw;
        this.wh = this.sh;
        this.baseW = this.sw;
        this.sideOpenK = 0.0F;
        this.sideRect = null;
        this.sidebarNavRect = null;
        this.colShift = 0.0F;
        this.winScale = 1.0F;
        if (!this.snapPass) {
            switch (this.gstr("Open Animation", "Fade")) {
                case "Pop":
                    this.colShift = (1.0F - Anim.easeOutQuart(f)) * 26.0F;
                    this.winScale = 0.9F + 0.1F * Anim.easeOutBack(Math.min(1.0F, f * 1.02F));
                    break;
                case "Slide":
                    this.colShift = (1.0F - Anim.easeOutQuart(f)) * this.sh * 0.4F;
                    break;
                case "Zoom":
                    this.winScale = 1.0F - this.zoomAmt() + this.zoomAmt() * Anim.easeOutBack(f);
                    break;
                case "Fade":
                    this.winScale = 0.975F + 0.025F * Math.min(1.0F, f);

                default:
                    break;
            }
        }

        this.winCx = this.sw / 2.0F;
        this.winCy = this.sh / 2.0F;
        float g = Math.min(this.sw - 48.0F, 1110.0F);
        box(this.barBox, (this.sw - g) / 2.0F, this.sh - 74.0F + this.colShift, g, 58.0F);
        this.contW = Math.min(960.0F, this.sw - 48.0F);
        this.contX = (this.sw - this.contW) / 2.0F;
        this.contY = 24.0F + this.colShift;
        this.contH = this.colMax;
        if (this.data.categories.containsKey(this.page)) {
            this.colBack = this.page;
        } else if (this.colBack.isEmpty()) {
            this.colBack =
                    this.data.categories.isEmpty()
                            ? this.page
                            : (String) this.data.categories.keySet().iterator().next();
        }
    }

    private float colX(String string) {
        float[] f = this.world ? null : (float[]) this.colPos.get(string);
        if (f != null) {
            return f[0] * Math.max(1.0F, this.sw - this.colW);
        }

        int i = this.data.categories.size();
        return (this.sw - i * this.colW - (i - 1) * 10.0F) / 2.0F
                + this.navItems().indexOf(string) * (this.colW + 10.0F);
    }

    private float colY(String string) {
        float[] f = this.world ? null : (float[]) this.colPos.get(string);
        return f == null ? 24.0F : f[1] * Math.max(1.0F, this.sh - 44.0F);
    }

    private boolean colPage() {
        return this.search.text.isEmpty() && !this.data.categories.containsKey(this.page);
    }

    private static boolean inside(float[] f, float g, float h) {
        return f != null && g >= f[0] && g <= f[0] + f[2] && h >= f[1] && h <= f[1] + f[3];
    }

    private String colUnder(float f, float g) {
        if (inside(this.barBox, f, g)) {
            return null;
        }

        if (this.colPage()
                && inside(new float[] {this.contX, this.contY, this.contW, this.contH}, f, g)) {
            return "";
        }

        List<String> list = this.columns();

        for (int i = list.size() - 1; i >= 0; i--) {
            if (inside((float[]) this.colBox.get(list.get(i)), f, g)) {
                return (String) list.get(i);
            }
        }

        return null;
    }

    private boolean colHeadAt(float f, float g) {
        String string = this.colUnder(f, g);
        return string != null
                && !string.isEmpty()
                && g <= ((float[]) this.colBox.get(string))[1] + 44.0F;
    }

    private void grabColumn(String string) {
        List<String> list = this.columns();
        list.remove(string);
        list.add(string);
        this.colOrder.clear();
        this.colOrder.addAll(list);
        this.colMoved = false;
        float f = this.wmx - this.colX(string);
        float g = this.wmy - this.colY(string);
        float h = this.wmx;
        float i = this.wmy;
        this.drag2 =
                n -> {
                    if (!this.world
                            && (this.colMoved
                                    || !(Math.abs(n[0] - h) + Math.abs(n[1] - i) < 5.0F))) {
                        this.colMoved = true;
                        float o = n[0] - f;
                        float p = n[1] - g;
                        float q = 9.0F;
                        float r = 9.0F;
                        float s = 0.0F;
                        float t = 0.0F;

                        for (String string2 : (Iterable<String>) list) {
                            if (!string2.equals(string)) {
                                float u = this.colX(string2);
                                float v = this.colY(string2);

                                for (float w :
                                        new float[] {
                                            u, u - this.colW - 10.0F, u + this.colW + 10.0F
                                        }) {
                                    if (Math.abs(w - o) < q) {
                                        q = Math.abs(w - o);
                                        s = w - o;
                                    }
                                }

                                if (Math.abs(v - p) < r) {
                                    r = Math.abs(v - p);
                                    t = v - p;
                                }
                            }
                        }

                        this.colPos.put(
                                string,
                                new float[] {
                                    frac(o + s, this.sw - this.colW), frac(p + t, this.sh - 44.0F)
                                });
                    }
                };
        this.dropped =
                () -> {
                    if (!this.colMoved && !this.colFold.remove(string)) {
                        this.colFold.add(string);
                    }

                    if (!this.colMoved) {
                        UiSounds.play(UiSounds.Sound.POP);
                    }

                    this.saveColumns();
                };
    }

    private void drawColumns(Canvas canvas) {
        float f = this.wmx;
        float g = this.wmy;
        String string = this.colUnder(this.wmx, this.wmy);
        String string1 = this.search.text.toLowerCase(Locale.ROOT);

        for (String string2 : this.columns()) {
            if (!string2.equals(string)) {
                this.wmx = -100000.0F;
                this.wmy = -100000.0F;
            }

            this.drawColumn(canvas, string2, string1);
            this.wmx = f;
            this.wmy = g;
        }

        float n = this.winR() + 8.0F;
        if (this.colPage()) {
            float o = Anim.easeOutQuart((this.time - this.pageSwitchAt) * this.an_speed() / 0.2F);
            canvas.save();
            canvas.alpha(Math.max(0.0F, Math.min(1.0F, o)));
            this.hit(this.contX, this.contY, this.contW, this.contH, null, null);
            this.pane(canvas, this.contX, this.contY, this.contW, this.contH, n, 1.25F);
            this.drawContent(canvas);
            float h = this.contX + this.contW - 46.0F;
            float i = this.contY + 20.0F;
            float j = this.an.to("colClose", this.in(h, i, 28.0F, 28.0F) ? 1.0F : 0.0F, 20.0F);
            canvas.rect(h, i, 28.0F, 28.0F, this.ctlR(), Theme.a(this.th.text, 0.06F + 0.08F * j));
            Icons.draw(
                    canvas,
                    "close",
                    h + 14.0F,
                    i + 14.0F,
                    14.0F,
                    Theme.mix(this.th.muted, this.th.text, j));
            this.hit(h, i, 28.0F, 28.0F, () -> this.switchPage(this.colBack), null);
            canvas.restore();
        }

        float p = this.barBox[0];
        float q = this.barBox[1];
        float r = this.barBox[2];
        float s = this.barBox[3];
        float k = Math.min(240.0F, r * 0.26F);
        this.pane(canvas, p, q, r, s, this.barR(), 0.62F);
        this.hit(p, q, r, s, null, null);
        int l = this.logoTint();
        if (this.gbool("Logo Glow", true)) {
            canvas.glow(
                    p + 36.0F,
                    q + s / 2.0F,
                    20.0F + 3.0F * (float) Math.sin(this.time * 1.8F),
                    Theme.a(l, 0.24F));
        }

        if (!canvas.logo(p + 19.0F, q + s / 2.0F - 17.0F, 34.0F, l, 1.0F)) {
            canvas.text("inter-sb", 22.0F, p + 36.0F, q + s / 2.0F, 18, l, "C");
        }

        box(this.findBox, p + 62.0F, q + 10.0F, k, s - 20.0F);
        this.drawFind(canvas, this.findBox, 38.0F);
        float m = 62.0F + k + 12.0F;
        canvas.line(p + m, q + 17.0F, p + m, q + s - 17.0F, 1.0F, Theme.a(this.th.text, 0.16F));
        this.barBox[0] = p + m + 2.0F;
        this.barBox[2] = r - m - 2.0F;
        this.drawGlassBar(canvas);
        this.barBox[0] = p;
        this.barBox[2] = r;
    }

    private float colR() {
        return Math.min(22.0F, this.winR() + 4.0F);
    }

    private void drawColumn(Canvas canvas, String string, String string1) {
        List<GuiData.Module> list = this.data.categories.get(string);
        if (!string1.isEmpty()) {
            ArrayList<GuiData.Module> arrayList = new ArrayList<>();

            for (GuiData.Module module : (Iterable<GuiData.Module>) list) {
                if (matches(module, string1)) {
                    arrayList.add(module);
                }
            }

            list = arrayList;
        }

        float t = this.colX(string);
        float u = this.colY(string) + this.colShift;
        float v = this.colR();
        boolean bl = this.colFold.contains(string) && string1.isEmpty();
        var map = this.measured;
        String string2 = String.valueOf(string);
        float f = map.getOrDefault("§colH:" + string2, list.size() * 33.0F) + 6.0F;
        float g =
                Math.max(
                        120.0F,
                        Math.min(
                                this.colMax - 44.0F,
                                this.sh - 88.0F - 44.0F - (u - this.colShift)));
        float h = !bl && !list.isEmpty() ? Math.min(f, g) : 0.0F;
        if (!this.colBox.containsKey(string)) {
            Anim anim = this.an;
            String string3 = String.valueOf(string);
            anim.set("colH:" + string3, h);
        }

        Anim anim1 = this.an;
        String string4 = String.valueOf(string);
        float i = anim1.to("colH:" + string4, h, 18.0F);
        float j = 44.0F + i;
        this.colBox.put(string, new float[] {t, u, this.colW, j});
        this.hit(t, u, this.colW, j, null, null);
        this.pane(canvas, t, u, this.colW, j, v, 0.62F);
        Anim anim2 = this.an;
        String string5 = String.valueOf(string);
        float k =
                anim2.to(
                        "colHead:" + string5,
                        this.in(t, u, this.colW, 44.0F) && this.pop == null ? 1.0F : 0.0F,
                        18.0F);
        Anim anim3 = this.an;
        String string6 = String.valueOf(string);
        float l = anim3.to("colFold:" + string6, bl ? 1.0F : 0.0F, 16.0F);
        if (k > 0.01F) {
            canvas.rect(
                    t + 4.0F,
                    u + 4.0F,
                    this.colW - 8.0F,
                    36.0F,
                    nest(v, 4.0F),
                    Theme.a(this.th.text, 0.05F * k));
        }

        Icons.draw(canvas, string, t + 23.0F, u + 22.0F, 17.0F, this.th.accent);
        canvas.text(
                "inter-sb",
                14.5F,
                t + 40.0F,
                u + 22.0F,
                17,
                list.isEmpty() ? this.th.muted : this.th.text,
                this.ellipsize(canvas, "inter-sb", 14.5F, string, this.colW - 66.0F));
        if (k > 0.01F || l > 0.01F) {
            Icons.draw(
                    canvas,
                    l > 0.5F ? "chevron" : "down",
                    t + this.colW - 19.0F,
                    u + 22.0F,
                    12.0F,
                    Theme.a(this.th.muted, Math.max(k, l)));
        }

        this.hit(t, u, this.colW, 44.0F, () -> this.grabColumn(string), null);
        String string7 = String.valueOf(string);
        this.aiAnchor("page:" + string7, t, u, this.colW, 44.0F);
        if (!(i < 1.0F)) {
            float m = u + 44.0F;
            float n = i - 6.0F;
            var columnScroll = this.scroll;
            String string8 = String.valueOf(string);
            float[] o = columnScroll.computeIfAbsent("col:" + string8, string13 -> new float[3]);
            o[2] = Math.max(0.0F, f - Math.max(h, 1.0F));
            if (o[0] > o[2]) {
                o[0] = o[2];
            }

            map = this.pendingScroll;
            String string9 = String.valueOf(string);
            Float float1 = (Float) map.remove("col:" + string9);
            if (float1 != null) {
                o[0] = Math.min(float1, o[2]);
                Anim anim4 = this.an;
                String string10 = String.valueOf(string);
                anim4.set("scroll:col:" + string10, o[0]);
            }

            Anim anim5 = this.an;
            String string11 = String.valueOf(string);
            float p = anim5.to("scroll:col:" + string11, o[0], 16.0F);
            float[] q = this.clipNow();
            canvas.save();
            canvas.scissor(t, m, this.colW, n);
            this.clip(t, m, this.colW, n);
            float r = m + 1.0F - p;
            float s = r;

            for (GuiData.Module module1 : (Iterable<GuiData.Module>) list) {
                r = this.drawColumnRow(canvas, module1, t + 6.0F, r, this.colW - 12.0F) + 1.0F;
            }

            map = this.measured;
            String string12 = String.valueOf(string);
            map.put("§colH:" + string12, r - s);
            this.clipX = q[0];
            this.clipY = q[1];
            this.clipW = q[2];
            this.clipH = q[3];
            canvas.restore();
            if (o[2] > 1.0F && n > 40.0F) {
                float w = Math.max(26.0F, n * n / (n + o[2]));
                float x = m + (n - w) * Math.min(1.0F, p / o[2]);
                canvas.rect(t + this.colW - 4.5F, x, 2.5F, w, 1.25F, Theme.a(this.th.text, 0.24F));
            }
        }
    }

    private float drawColumnRow(Canvas canvas, GuiData.Module module, float f, float g, float h) {
        String string = module.name;
        boolean bl = this.store.isEnabled(string);
        Anim anim = this.an;
        String string3 = String.valueOf(string);
        float i =
                Anim.ease(
                        anim.to(
                                "cexp:" + string3,
                                this.expanded.contains(string) ? 1.0F : 0.0F,
                                12.0F));
        var map = this.measured;
        String string4 = String.valueOf(string);
        float j = map.getOrDefault("§col:" + string4, 0.0F);
        float k = 32.0F + j * i;
        anim = this.an;
        String string5 = String.valueOf(string);
        float l = anim.to("en:" + string5, bl ? 1.0F : 0.0F, 14.0F);
        String string6 = String.valueOf(string);
        this.aiAnchor("mod:" + string6, f, g, h, 32.0F);
        String string7 = String.valueOf(string);
        this.aiAnchor("sw:" + string7, f + 8.0F, g + 4.0F, h - 40.0F, 24.0F);
        String string8 = String.valueOf(string);
        this.aiAnchor("exp:" + string8, f + h - 22.0F, g + 5.0F, 20.0F, 22.0F);
        if (!(g + k < this.clipY) && !(g > this.clipY + this.clipH)) {
            boolean bl1 = this.in(f, g, h, 32.0F) && this.pop == null;
            anim = this.an;
            String string9 = String.valueOf(string);
            float m = anim.to("cardHover:" + string9, bl1 ? 1.0F : 0.0F, 18.0F);
            float n = Math.min(16.0F, nest(this.colR(), 6.0F));
            if (m > 0.01F && l < 0.99F) {
                canvas.rect(f, g, h, 32.0F, n, Theme.a(this.th.text, 0.07F * m));
            }

            if (l > 0.01F) {
                canvas.gradient(
                        f,
                        g,
                        h,
                        32.0F,
                        n,
                        Theme.a(
                                Theme.mix(this.glassTint(this.th.accent), -1, 0.08F * m),
                                0.92F * l),
                        Theme.a(
                                Theme.mix(
                                        this.glassTint(this.th.accent),
                                        this.glassTint(this.th.accent2),
                                        0.55F),
                                0.92F * l),
                        false);
                canvas.stroke(f + 0.5F, g + 0.5F, h - 1.0F, 31.0F, n, 1.0F, Theme.a(-1, 0.2F * l));
            }

            if (this.gbool("Ripple", true)) {
                for (ClickGui.Ripple ripple : (Iterable<ClickGui.Ripple>) this.ripples) {
                    float o = (this.time - ripple.at) / 0.55F;
                    if (ripple.key.equals(string) && o < 1.0F) {
                        canvas.radial(
                                f,
                                g,
                                h,
                                32.0F,
                                n,
                                ripple.x,
                                ripple.y,
                                14.0F + Anim.easeOutQuart(o) * h,
                                Theme.a(-1, 0.16F * (1.0F - o)),
                                Theme.a(-1, 0.0F));
                    }
                }
            }

            int z =
                    Theme.mix(
                            Theme.mix(this.th.text, this.th.muted, 0.35F * (1.0F - m)),
                            this.glassOn(),
                            l);
            int ba = Theme.mix(this.th.muted, this.glassOn(), l);
            float bb = f + h - 8.0F;
            boolean bl2 = !module.settings.isEmpty();
            if (bl2) {
                Icons.draw(
                        canvas,
                        i > 0.5F ? "down" : "chevron",
                        bb - 5.0F,
                        g + 16.0F,
                        11.0F,
                        Theme.a(ba, 0.55F + 0.45F * Math.max(m, i)));
                bb -= 17.0F;
            }

            String string1 = this.store.bind(string);
            boolean bl3 = string1 == null || string1.isEmpty() || "null".equals(string1);
            if (!bl3) {
                String string2 = this.ellipsize(canvas, "inter-med", 10.5F, string1, 44.0F);
                canvas.text(
                        "inter-med",
                        10.5F,
                        bb,
                        g + 16.0F + 0.5F,
                        20,
                        Theme.mix(this.th.accent, this.glassOn(), l),
                        string2);
                bb -= canvas.textWidth("inter-med", 10.5F, string2) + 7.0F;
            }

            String string13 = bl ? "inter-sb" : "inter-med";
            float p = Math.max(20.0F, bb - f - 10.0F);
            float q = canvas.textWidth(string13, 13.0F, string);
            float r = q > p ? Math.max(10.0F, 12.7F * p / q) : 13.0F;
            canvas.text(
                    string13,
                    r,
                    f + 10.0F,
                    g + 16.0F,
                    17,
                    z,
                    this.ellipsize(canvas, string13, r, string, p));
            if (bl1 && !module.description.isEmpty()) {
                this.hoverTip(string, module.description);
            } else {
                this.hoverSinceReset(string);
            }

            this.hit(
                    f,
                    g,
                    h,
                    32.0F,
                    () -> {
                        this.ripples.add(
                                new ClickGui.Ripple(string, this.wmx, this.wmy, this.time));
                        this.toggleModule(module);
                    },
                    () -> this.toggleExpand(string));
            if (bl2) {
                this.hit(
                        f + h - 26.0F,
                        g,
                        26.0F,
                        32.0F,
                        () -> this.toggleExpand(string),
                        () -> this.toggleExpand(string));
            }

            if (i > 0.002F) {
                float s = g + 32.0F;
                float t = j * i;
                float[] u = this.clipNow();
                canvas.save();
                canvas.scissor(f, s, h, Math.max(0.0F, t));
                this.intersectClip(f, s, h, t);
                canvas.alpha(Math.min(1.0F, i * 1.3F));
                canvas.rect(
                        f,
                        s + 3.0F,
                        h,
                        Math.max(0.0F, j - 7.0F),
                        n,
                        Theme.a(-16777216, this.th.light ? 0.05F : 0.2F));
                float v = f + 9.0F;
                float w = h - 18.0F;
                float x = s + 9.0F;
                x = this.columnBind(canvas, string, string1, bl3, v, x, w);
                this.stack = true;

                try {
                    x = this.drawSettings(canvas, string, module.settings, v, x, w);
                } finally {
                    this.stack = false;
                    this.stackCheck = false;
                    this.stackRoom = 0.0F;
                }

                if (bl2) {
                    String string10 = String.valueOf(string);
                    boolean bl4 =
                            ("reset:" + string10).equals(this.confirmId)
                                    && this.time - this.confirmAt < 2.5F;
                    anim = this.an;
                    String string11 = String.valueOf(string);
                    float y =
                            anim.to(
                                    "resetHover:" + string11,
                                    this.in(v, x + 4.0F, w, 26.0F) ? 1.0F : 0.0F,
                                    14.0F);
                    canvas.rect(
                            v,
                            x + 4.0F,
                            w,
                            26.0F,
                            this.ctl(-1.0F),
                            Theme.a(
                                    bl4 ? this.th.accent : this.th.text,
                                    (bl4 ? 0.3F : 0.06F) + 0.05F * y));
                    canvas.text(
                            "inter-med",
                            11.5F,
                            v + w / 2.0F,
                            x + 17.0F,
                            18,
                            bl4 ? this.th.text : Theme.mix(this.th.muted, this.th.text, y),
                            bl4 ? "Click again to reset" : "Reset");
                    this.hit(
                            v,
                            x + 4.0F,
                            w,
                            26.0F,
                            () -> {
                                String string15 = String.valueOf(string);
                                this.confirm(
                                        "reset:" + string15,
                                        () -> {
                                            this.store.resetModule(string);
                                            String string17 = String.valueOf(string);
                                            this.toast(string17 + " reset to defaults");
                                        });
                            },
                            null);
                    x += 34.0F;
                }

                var map1 = this.measured;
                String string12 = String.valueOf(string);
                map1.put("§col:" + string12, x + 9.0F - s);
                this.clipX = u[0];
                this.clipY = u[1];
                this.clipW = u[2];
                this.clipH = u[3];
                canvas.restore();
            }

            return g + k;
        } else {
            this.hoverSinceReset(string);
            return g + k;
        }
    }

    private float columnBind(
            Canvas canvas, String string, String string1, boolean bl, float f, float g, float h) {
        boolean bl1 = string.equals(this.listenModule) && this.listenSetting == null;
        boolean bl2 = "hold".equals(this.store.bindMode(string));
        String string5;
        if (bl1) {
            string5 = "Press a key…";
        } else if (bl) {
            string5 = "None";
        } else if (bl2) {
            String string3 = String.valueOf(string1);
            string5 = string3 + " (hold)";
        } else {
            string5 = string1;
        }

        String string2 = string5;
        string2 = this.ellipsize(canvas, "inter-med", 11.5F, string2, h - 58.0F);
        float i = Math.max(50.0F, canvas.textWidth("inter-med", 11.5F, string2) + 18.0F);
        float j = f + h - i;
        float k = bl1 ? 0.5F + 0.5F * (float) Math.sin(this.time * 8.0F) : 0.0F;
        canvas.text("inter-med", 12.5F, f, g + 14.0F, 17, Theme.a(this.th.text, 0.88F), "Bind");
        canvas.rect(
                j,
                g + 2.0F,
                i,
                24.0F,
                this.ctl(-1.0F),
                Theme.a(Theme.mix(this.th.bg, this.th.accent, bl1 ? 0.25F : 0.06F), 0.85F));
        canvas.stroke(
                j,
                g + 2.0F,
                i,
                24.0F,
                this.ctl(-1.0F),
                1.0F,
                bl1 ? Theme.a(this.th.accent, 0.5F + 0.5F * k) : Theme.a(this.th.border, 0.9F));
        canvas.text(
                "inter-med",
                11.5F,
                j + i / 2.0F,
                g + 14.0F,
                18,
                bl1 ? this.th.accent : (bl ? this.th.muted : this.th.text),
                string2);
        String string4 = String.valueOf(string);
        this.aiAnchor("bind:" + string4, j, g + 2.0F, i, 24.0F);
        this.hit(
                j,
                g + 2.0F,
                i,
                24.0F,
                () -> {
                    this.listenModule = string;
                    this.listenSetting = null;
                },
                () -> {
                    this.store.setBind(
                            string, this.store.bind(string), bl2 ? "toggle" : "hold");
                    String string8 = String.valueOf(bl2 ? "toggle" : "hold");
                    String string7 = String.valueOf(string);
                    this.toast(string7 + ": " + string8 + " mode");
                });
        return g + 32.0F;
    }

    private float stackRow(
            Canvas canvas,
            String string,
            String string1,
            float f,
            float g,
            float h,
            ClickGui.Ctl ctl) {
        List<String> list =
                this.wrap(
                        canvas,
                        "inter-med",
                        12.5F,
                        string1,
                        this.stackCheck ? h - 40.0F : h - this.stackRoom);
        float i = list.size() * 15.0F;
        float j = this.stackCheck ? Math.max(30.0F, i + 14.0F) : 0.0F;
        float k = this.stackCheck ? g + j / 2.0F - i / 2.0F + 7.5F : g + 11.0F;

        for (int l = 0; l < list.size(); l++) {
            canvas.text(
                    "inter-med",
                    12.5F,
                    f,
                    k + l * 15.0F,
                    17,
                    Theme.a(this.th.text, 0.88F),
                    (String) list.get(l));
        }

        float n = this.stackCheck ? g + j / 2.0F : g + i + 20.0F;
        float m = ctl.draw(f, n, h);
        if (!this.stackCheck) {
            j = i + 6.0F + Math.max(28.0F, m) + 6.0F;
        }

        String string3 = String.valueOf(string1);
        String string2 = String.valueOf(string);
        this.aiAnchor("set:" + string2 + "/" + string3, f, g, h, j);
        String string5 = String.valueOf(string1);
        String string4 = String.valueOf(string);
        this.aiAnchor("ctl:" + string4 + "/" + string5, f, n - 14.0F, h, 28.0F);
        return g + j;
    }

    private int glassFill() {
        return Theme.mix(this.th.accent, this.th.accent2, 0.35F);
    }

    private int glassOn() {
        return Theme.onColor(this.glassFill());
    }

    private int glassTint(int i) {
        return this.glassOn() == -1
                ? Theme.mix(
                        i,
                        -16777216,
                        Math.max(0.0F, Math.min(0.5F, (Theme.luma(i) - 0.36F) * 1.25F)))
                : i;
    }

    private void placeInWorld(boolean bl) {
        float f = this.sideFloat ? this.sideW + 14.0F : 0.0F;
        float g = bl ? (this.sideWidth() + (this.setFloat ? 14.0F : 0.0F)) * this.sideOpenK : 0.0F;
        boolean bl1 =
                this.sideFloat
                        && this.sideFx * (this.sw - this.sideW) + this.sideW / 2.0F
                                > this.winFx * this.sw;
        boolean bl2 =
                this.setFloat
                        && this.setFx * (this.sw - this.sideWidth()) + this.sideWidth() / 2.0F
                                < this.winFx * this.sw;
        float h = (this.sw - f - this.baseW - g) / 2.0F;
        this.wx = h + (bl1 ? 0.0F : f) + (bl2 ? g : 0.0F);
        this.contX = this.wx + (this.sideFloat ? 0.0F : this.sideW);
        this.barX =
                !this.sideFloat
                        ? this.wx
                        : (bl1 ? this.contX + this.contW + (bl2 ? 0.0F : g) + 14.0F : h);
        this.panX =
                bl2
                        ? this.wx - 14.0F - this.sideWidth()
                        : this.contX + this.contW + (this.setFloat ? 14.0F : 0.0F);
    }

    private void loadWinPos() {
        if (Float.isNaN(this.winFx)) {
            this.winFx = this.winFy = 0.5F;

            for (String string : String.valueOf(this.store.gui("Panel Positions")).split("\\|")) {
                String[] strings = string.split(":");
                if (strings.length == 3) {
                    try {
                        float f = Math.max(0.0F, Math.min(1.0F, Float.parseFloat(strings[1])));
                        float g = Math.max(0.0F, Math.min(1.0F, Float.parseFloat(strings[2])));
                        if ("side".equals(strings[0])) {
                            this.sideFloat = true;
                            this.sideFx = f;
                            this.sideFy = g;
                        }

                        if ("settings".equals(strings[0])) {
                            this.setFloat = true;
                            this.setFx = f;
                            this.setFy = g;
                        }
                    } catch (NumberFormatException numberFormatException1) {
                    }
                }
            }

            String[] strings1 = String.valueOf(this.store.gui(this.posKey())).split("\\|");
            if (strings1.length == 2) {
                try {
                    float h = Float.parseFloat(strings1[0]);
                    float i = Float.parseFloat(strings1[1]);
                    if (Float.isFinite(h) && Float.isFinite(i)) {
                        this.winFx = Math.max(0.0F, Math.min(1.0F, h));
                        this.winFy = Math.max(0.0F, Math.min(1.0F, i));
                    }
                } catch (NumberFormatException numberFormatException) {
                }
            }
        }
    }

    private void moveWindow(float f, float g) {
        if (!(this.sw <= 0.0F) && !(this.sh <= 0.0F)) {
            if (this.lay == 1) {
                f += this.sheetShift;
            }

            this.winFx =
                    (Math.max(0.0F, Math.min(this.sw - this.baseW, f)) + this.baseW / 2.0F)
                            / this.sw;
            this.winFy =
                    (Math.max(0.0F, Math.min(this.sh - this.wh, g)) + this.wh / 2.0F) / this.sh;
        }
    }

    private static float frac(float f, float g) {
        return g <= 1.0F ? 0.0F : Math.max(0.0F, Math.min(1.0F, f / g));
    }

    private void movePanel(int i, float f, float g) {
        float[] h = this.editing ? this.snapTo(i, f, g) : new float[] {f, g};
        if (i == 1) {
            this.moveWindow(h[0], h[1]);
        } else if (i == 2) {
            this.sideFx = frac(h[0], this.sw - this.sideW);
            this.sideFy = frac(h[1], this.sh - this.wh);
        } else if (i == 3) {
            this.setFx = frac(h[0], this.sw - this.sideWidth());
            this.setFy = frac(h[1], this.sh - this.wh);
        }
    }

    private void moveAll(float f, float g) {
        float h = Float.MAX_VALUE;
        float i = Float.MAX_VALUE;
        float j = -Float.MAX_VALUE;
        float k = -Float.MAX_VALUE;

        for (float[] l : this.grabbed) {
            if (l != null) {
                h = Math.min(h, l[0]);
                i = Math.min(i, l[1]);
                j = Math.max(j, l[0] + l[2]);
                k = Math.max(k, l[1] + this.wh);
            }
        }

        f = Math.max(-h, Math.min(Math.max(-h, this.sw - j), f));
        g = Math.max(-i, Math.min(Math.max(-i, this.sh - k), g));
        this.moveWindow(this.grabbed[1][0] + f, this.grabbed[1][1] + g);
        if (this.grabbed[2] != null) {
            this.sideFx = frac(this.grabbed[2][0] + f, this.sw - this.sideW);
            this.sideFy = frac(this.grabbed[2][1] + g, this.sh - this.wh);
        }

        if (this.grabbed[3] != null) {
            this.setFx = frac(this.grabbed[3][0] + f, this.sw - this.sideWidth());
            this.setFy = frac(this.grabbed[3][1] + g, this.sh - this.wh);
        }
    }

    private float[] rectOf(int i) {
        return switch (i) {
            case 2 -> new float[] {this.barX, this.barY, this.sideW, this.wh};
            case 3 -> new float[] {this.panX, this.panY, this.sideWidth(), this.wh};
            default -> new float[] {this.wx, this.wy, this.ww, this.wh};
        };
    }

    private boolean floats(int i) {
        return i == 1 && this.lay != 2
                || i == 2 && this.sideOut()
                || i == 3 && this.setOut() && this.settingsPanelOn() && this.sideOpenK > 0.5F;
    }

    private int panelAt(float f, float g) {
        for (int i = 3; i >= 1; i--) {
            if (this.floats(i)) {
                float[] h = this.rectOf(i);
                if (f >= h[0] && f <= h[0] + h[2] && g >= h[1] && g <= h[1] + h[3]) {
                    return i;
                }
            }
        }

        return 0;
    }

    private float[] snapTo(int i, float f, float g) {
        float h = this.rectOf(i)[2];
        float j = 10.0F;
        float k = 10.0F;
        float l = 0.0F;
        float m = 0.0F;

        for (int n = 1; n <= 3; n++) {
            if (n != i && this.floats(n)) {
                float[] o = this.rectOf(n);

                for (float p :
                        new float[] {o[0], o[0] + o[2] - h, o[0] - h - 8.0F, o[0] + o[2] + 8.0F}) {
                    if (Math.abs(p - f) < j) {
                        j = Math.abs(p - f);
                        l = p - f;
                    }
                }

                if (Math.abs(o[1] - g) < k) {
                    k = Math.abs(o[1] - g);
                    m = o[1] - g;
                }
            }
        }

        if (Math.abs((this.sw - h) / 2.0F - f) < j) {
            l = (this.sw - h) / 2.0F - f;
        }

        if (Math.abs((this.sh - this.wh) / 2.0F - g) < k) {
            m = (this.sh - this.wh) / 2.0F - g;
        }

        return new float[] {f + l, g + m};
    }

    private void savePanels() {
        this.store.setGui(
                this.posKey(), String.format(Locale.ROOT, "%.4f|%.4f", this.winFx, this.winFy));
        String string4 =
                this.sideFloat ? String.format(Locale.ROOT, "side:%.4f:%.4f", this.sideFx, this.sideFy) : "";
        String string5 = this.sideFloat && this.setFloat ? "|" : "";
        String string3 =
                String.valueOf(
                        this.setFloat
                                ? String.format(Locale.ROOT, "settings:%.4f:%.4f", this.setFx, this.setFy)
                                : "");
        String string2 = String.valueOf(string5);
        String string1 = String.valueOf(string4);
        String string = string1 + string2 + string3;
        this.store.setGui("Panel Positions", string);
    }

    private void setFloating(int i, boolean bl) {
        float f = this.contX;
        if (i == 2) {
            this.sideFx = frac(this.wx - 14.0F, this.sw - this.sideW);
            this.sideFy = frac(this.wy, this.sh - this.wh);
            this.sideFloat = bl;
            this.baseW = this.contW + (bl ? 0.0F : this.sideW);
            this.moveWindow(bl ? f : f - this.sideW, this.wy);
        } else {
            this.setFx = frac(this.panX + 14.0F, this.sw - this.sideWidth());
            this.setFy = frac(this.wy, this.sh - this.wh);
            this.setFloat = bl;
        }

        UiSounds.play(UiSounds.Sound.POP);
        this.savePanels();
    }

    private void editLayout(boolean bl) {
        if (this.world && bl) {
            this.toast("The layout can only be edited in the flat menu");
        } else if (this.editing != bl) {
            this.editing = bl;
            this.pop = null;
            this.focused = null;
            this.dragging = 0;
            if (bl) {
                if (this.settingsPanelOn() && this.sideModule == null) {
                    for (GuiData.Module module :
                            this.data.categories.getOrDefault(
                                    this.page,
                                    this.data.categories.isEmpty()
                                            ? List.of()
                                            : this.data
                                                            .categories
                                                            .values()
                                                            .iterator()
                                                            .next())) {
                        if (!module.settings.isEmpty()) {
                            this.sideModule = module.name;
                            this.editPreview = true;
                            break;
                        }
                    }
                }
            } else {
                if (this.editPreview) {
                    this.sideModule = null;
                }

                this.editPreview = false;
                if (this.lay != 2) {
                    this.savePanels();
                }
            }

            UiSounds.play(bl ? UiSounds.Sound.OPEN : UiSounds.Sound.CLOSE);
        }
    }

    private int separatorAt(float f, float g) {
        if (this.lay <= 0 && !(g < this.wy) && !(g > this.wy + this.wh)) {
            if (!this.sideFloat && Math.abs(f - this.contX) <= 9.0F) {
                return 2;
            } else {
                return this.settingsPanelOn()
                                && !this.setFloat
                                && this.sideOpenK > 0.5F
                                && Math.abs(f - (this.contX + this.contW)) <= 9.0F
                        ? 3
                        : 0;
            }
        } else {
            return 0;
        }
    }

    private void editDown(int i) {
        ClickGui.Hit hit = this.hitAt(this.wmx, this.wmy);
        if (hit != null && hit.layer == 3) {
            if (i == 0 && hit.click != null) {
                hit.click.run();
            }
        } else if (i == 1) {
            int j = this.separatorAt(this.wmx, this.wmy);
            if (j != 0) {
                this.setFloating(j, true);
            } else {
                int k = this.panelAt(this.wmx, this.wmy);
                if (k > 1) {
                    this.setFloating(k, false);
                }
            }
        } else if (this.lay == 2) {
            if (i == 0 && hit != null && hit.click != null && this.colHeadAt(this.wmx, this.wmy)) {
                hit.click.run();
            }
        } else {
            if (i == 0) {
                this.startDrag(this.panelAt(this.wmx, this.wmy));
            }
        }
    }

    private void startDrag(int i) {
        this.dragging = this.world ? 0 : i;
        if (this.dragging != 0) {
            float[] f = this.rectOf(i);
            this.grabX = this.mx - f[0];
            this.grabY = this.my - f[1];
            if (!this.editing) {
                this.grabX = this.mx;
                this.grabY = this.my;

                for (int j = 1; j <= 3; j++) {
                    boolean bl =
                            j == 1
                                    || (j == 2
                                            ? this.sideOut()
                                            : this.setOut() && this.settingsPanelOn());
                    this.grabbed[j] =
                            bl
                                    ? new float[] {
                                        j == 1 ? this.wx : this.rectOf(j)[0],
                                        this.rectOf(j)[1],
                                        this.rectOf(j)[2]
                                    }
                                    : null;
                }
            }
        }
    }

    private void drawEditor(Canvas canvas) {
        this.layer = 3;
        this.noClip();
        int i = this.dragging != 0 ? this.dragging : this.panelAt(this.wmx, this.wmy);
        int j = this.dragging != 0 ? 0 : this.separatorAt(this.wmx, this.wmy);

        for (int k = 1; k <= 3; k++) {
            if (this.floats(k)) {
                float[] f = this.rectOf(k);
                Anim anim1 = this.an;
                String string = String.valueOf(k);
                float g = anim1.to("edit:" + string, i == k && j == 0 ? 1.0F : 0.0F, 18.0F);
                canvas.rect(
                        f[0], f[1], f[2], f[3], this.winR(), Theme.a(this.th.bg, 0.3F - 0.1F * g));
                canvas.stroke(
                        f[0],
                        f[1],
                        f[2],
                        f[3],
                        this.winR(),
                        1.5F,
                        Theme.a(this.th.accent, 0.45F + 0.55F * g));
            }
        }

        for (int q = 2; q <= 3; q++) {
            boolean bl =
                    this.lay == 0 && q == 2
                            ? !this.sideFloat
                            : this.lay == 0
                                    && this.settingsPanelOn()
                                    && !this.setFloat
                                    && this.sideOpenK > 0.5F;
            if (bl) {
                float r = q == 2 ? this.contX : this.contX + this.contW;
                Anim anim = this.an;
                String string1 = String.valueOf(q);
                float h = anim.to("editSep:" + string1, j == q ? 1.0F : 0.0F, 20.0F);
                float l = 44.0F + (this.wh - 72.0F) * h;
                canvas.line(
                        r,
                        this.wy + 14.0F,
                        r,
                        this.wy + this.wh - 14.0F,
                        1.5F,
                        Theme.a(this.th.accent, 0.5F));
                canvas.rect(
                        r - 2.5F, this.wy + (this.wh - l) / 2.0F, 5.0F, l, 2.5F, this.th.accent);
            }
        }

        String string2 =
                this.lay == 2
                        ? "Drag a column by its title to move it. Click a title to fold it"
                        : (this.lay > 0
                                ? "Drag the menu to move it. Each layout keeps its own place"
                                : (j != 0 ? "Right click to split this panel off" : (i > 1 ? "Drag to move. Right click to attach it again" : "Drag panels to move them. Right click a divider to split a panel off")));
        String[] strings = new String[] {"Reset layout", "Done"};
        float s = canvas.textWidth("inter-med", 12.5F, "Drag panels to move them. Right click a divider to split a panel off");
        float t = canvas.textWidth("inter-med", 12.0F, strings[0]) + 24.0F;
        float u = canvas.textWidth("inter-med", 12.0F, strings[1]) + 24.0F;
        float m = s + t + u + 48.0F;
        float n = (this.sw - m) / 2.0F;
        float o = this.lay == 2 ? this.sh - 126.0F : 14.0F;
        float p = this.lay > 0 ? Math.min(20.0F, this.ctlR() + 7.0F) : this.soft(10.0F);
        canvas.shadow(n, o + 4.0F, m, 40.0F, p, 20.0F, Theme.a(-16777216, 0.5F));
        canvas.rect(
                n, o, m, 40.0F, p, Theme.a(Theme.mix(this.th.surface, this.th.bg, 0.3F), 0.97F));
        canvas.stroke(n, o, m, 40.0F, p, 1.0F, Theme.a(this.th.border, 0.9F));
        canvas.text("inter-med", 12.5F, n + 16.0F, o + 20.0F, 17, this.th.text, string2);
        this.editButton(
                canvas,
                strings[0],
                n + m - 14.0F - u - t,
                o + 7.0F,
                t - 6.0F,
                false,
                () -> {
                    if (this.lay == 2) {
                        this.colPos.clear();
                        this.colFold.clear();
                        this.colOrder.clear();
                        this.saveColumns();
                    } else {
                        if (this.lay == 0) {
                            this.sideFloat = this.setFloat = false;
                        }

                        this.winFx = this.winFy = 0.5F;
                        this.savePanels();
                    }
                });
        this.editButton(
                canvas,
                strings[1],
                n + m - 8.0F - u,
                o + 7.0F,
                u,
                true,
                () -> this.editLayout(false));
        this.layer = 0;
    }

    private void editButton(
            Canvas canvas,
            String string,
            float f,
            float g,
            float h,
            boolean bl,
            Runnable runnable) {
        Anim anim = this.an;
        String string1 = String.valueOf(string);
        float i = anim.to("editBtn:" + string1, this.in(f, g, h, 26.0F) ? 1.0F : 0.0F, 20.0F);
        canvas.rect(
                f,
                g,
                h,
                26.0F,
                this.ctlR(),
                bl
                        ? Theme.a(this.th.accent, 0.85F + 0.15F * i)
                        : Theme.a(this.th.text, 0.07F + 0.06F * i));
        canvas.text(
                "inter-med",
                12.0F,
                f + h / 2.0F,
                g + 13.0F,
                18,
                bl ? Theme.onColor(this.th.accent) : this.th.text,
                string);
        this.hit(f, g, h, 26.0F, runnable, null);
    }

    private void layoutWindow(float f) {
        if (this.lay > 0) {
            this.layoutFree(f);
        } else {
            float g = (float) num(this.get("Click GUI", "Window Width"), 960.0);
            float h = (float) num(this.get("Click GUI", "Window Height"), 640.0);
            this.wh = Math.min(h, this.sh - 48.0F);
            g = Math.min(g, this.sw - 48.0F);
            this.sideW =
                    Math.max(
                            160.0F,
                            Math.min((float) num(this.get("Click GUI", "Sidebar Width"), 190.0), g * 0.4F));
            this.loadWinPos();
            this.contW = g - this.sideW;
            this.baseW = this.contW + (this.sideFloat ? 0.0F : this.sideW);
            boolean bl = this.settingsPanelOn();
            this.sideOpenK =
                    this.an.to("§sideOpen", bl && this.sideModule != null ? 1.0F : 0.0F, 15.0F);
            this.ww =
                    this.baseW + (bl && !this.setFloat ? this.sideWidth() * this.sideOpenK : 0.0F);
            this.wx =
                    Math.max(
                            0.0F,
                            Math.min(
                                    this.sw - this.baseW,
                                    this.winFx * this.sw - this.baseW / 2.0F));
            if (this.ww > this.baseW) {
                this.wx = Math.max(0.0F, Math.min(this.wx, this.sw - 6.0F - this.ww));
            }

            this.wy =
                    Math.max(
                            0.0F,
                            Math.min(this.sh - this.wh, this.winFy * this.sh - this.wh / 2.0F));
            float i = 0.0F;
            this.winScale = 1.0F;
            if (!this.snapPass) {
                switch (this.gstr("Open Animation", "Fade")) {
                    case "Pop":
                        i = (1.0F - Anim.easeOutQuart(f)) * 26.0F;
                        this.winScale = 0.9F + 0.1F * Anim.easeOutBack(Math.min(1.0F, f * 1.02F));
                        break;
                    case "Slide":
                        i = (1.0F - Anim.easeOutQuart(f)) * this.sh * 0.4F;
                        break;
                    case "Zoom":
                        this.winScale =
                                1.0F - this.zoomAmt() + this.zoomAmt() * Anim.easeOutBack(f);
                        break;
                    case "Fade":
                        this.winScale = 0.975F + 0.025F * Math.min(1.0F, f);

                    default:
                        break;
                }
            }

            this.wy += i;
            this.contX = this.wx + (this.sideFloat ? 0.0F : this.sideW);
            this.barX = this.sideFloat ? this.sideFx * (this.sw - this.sideW) : this.wx;
            this.barY = this.sideFloat ? this.sideFy * (this.sh - this.wh) + i : this.wy;
            this.panX =
                    this.setFloat
                            ? this.setFx * (this.sw - this.sideWidth())
                            : this.contX + this.contW;
            this.panY = this.setFloat ? this.setFy * (this.sh - this.wh) + i : this.wy;
            if (this.world) {
                this.wy = (this.sh - this.wh) / 2.0F + i;
                this.placeInWorld(bl);
                this.barY = this.panY = this.wy;
            }

            this.winCx = this.world ? this.sw / 2.0F : this.wx + this.ww / 2.0F;
            this.winCy = this.wy + this.wh / 2.0F;
            this.contY = this.wy;
            this.contH = this.panH = this.wh;
        }
    }

    private float winR() {
        return (float) num(this.get("Click GUI", "Rounding"), 14.0);
    }

    private void drawMain(Canvas canvas) {
        this.drawWindow(canvas);
    }

    private void panelBg(Canvas canvas, float f, float g, float h, float i) {
        float j = this.winR();
        float k = (float) num(this.get("Click GUI", "Panel Opacity"), 0.82);
        boolean bl = bool(this.get("Click GUI", "Accent Glow"), true);
        float l = (float) num(this.get("Click GUI", "Border Width"), 1.2);
        float m = (float) num(this.get("Click GUI", "Border Opacity"), 0.55);
        float n = (float) num(this.get("Click GUI", "Shadow"), 1.0);
        if (n > 0.01F) {
            canvas.shadow(
                    f,
                    g + 18.0F * n,
                    h,
                    i,
                    j,
                    30.0F + 40.0F * n,
                    Theme.a(-16777216, Math.min(0.9F, 0.6F * n)));
        }

        if (bl) {
            float o = 0.18F + 0.06F * (float) Math.sin(this.time * 1.6F);
            canvas.shadow(f, g, h, i, j, 46.0F, Theme.a(this.th.accent, o));
        }

        if (this.frosted()) {
            canvas.glass(f, g, h, i, j, 1.0F);
        }

        canvas.rect(f, g, h, i, j, Theme.a(this.th.surface, k * 0.88F));
        canvas.gradient(
                f,
                g,
                h,
                i * 0.5F,
                j,
                Theme.a(this.th.accent, 0.07F),
                Theme.a(this.th.accent, 0.0F),
                false);
        if (l > 0.01F && m > 0.01F) {
            canvas.strokeGradient(
                    f + l / 2.0F,
                    g + l / 2.0F,
                    h - l,
                    i - l,
                    j,
                    l,
                    Theme.a(this.th.accent, m),
                    Theme.a(this.th.border, m * 0.9F));
        }
    }

    private void drawWindow(Canvas canvas) {
        if (this.lay > 0) {
            this.drawFree(canvas);
        } else {
            float f = this.winR();
            float g = this.wmx;
            float h = this.wmy;
            boolean bl = this.editing && !this.snapPass;
            if (bl) {
                this.wmx = -100000.0F;
                this.wmy = -100000.0F;
            }

            this.panelBg(canvas, this.wx, this.wy, this.ww, this.wh);
            if (this.sideFloat) {
                this.panelBg(canvas, this.barX, this.barY, this.sideW, this.wh);
            }

            this.drawSidebar(canvas, f);
            this.drawContent(canvas);
            if (this.settingsPanelOn()) {
                this.drawSettingsPanel(canvas, f);
            }

            if (bl) {
                this.wmx = g;
                this.wmy = h;
                this.hits.clear();
                this.tipKey = null;
                this.drawEditor(canvas);
            }

            if (this.pop != null && !this.snapPass) {
                this.drawPop(canvas);
            }
        }
    }

    private void toWindow() {
        this.wmx = this.winCx + (this.mx - this.winCx) / this.winScale;
        this.wmy = this.winCy + (this.my - this.winCy) / this.winScale;
    }

    private void drawSidebar(Canvas canvas, float f) {
        float g = this.barX;
        float h = this.barY;
        float i = this.sideW;
        canvas.rect(g, h, i, this.wh, f, Theme.a(this.th.bg, 0.35F));
        if (!this.sideFloat) {
            canvas.line(
                    g + i,
                    h + 18.0F,
                    g + i,
                    h + this.wh - 18.0F,
                    1.0F,
                    Theme.a(this.th.border, 0.6F));
        }

        String string = this.gstr("Logo Tint", "Accent");

        int j =
                switch (string) {
                    case "Accent 2" ->
                            this.th.accent2;
                    case "Text" ->
                            this.th.text;
                    default -> this.th.accent;
                };
        boolean bl3 = "Original".equals(string);
        float bq = 38.0F;
        float k = h + 47.0F;
        float l = g + 20.0F - 0.25F * bq;
        float m = k - 0.762F * bq;
        if (bool(this.get("Click GUI", "Logo Glow"), true)) {
            float n = 0.5F + 0.5F * (float) Math.sin(this.time * 1.8F);
            canvas.glow(
                    l + 0.5F * bq,
                    m + 0.5F * bq,
                    22.0F + 4.0F * n,
                    Theme.a(bl3 ? -1 : j, 0.2F + 0.1F * n));
        }

        if (!canvas.logo(l, m, bq, bl3 ? -1 : j, 1.0F)) {
            canvas.text("inter-sb", 22.0F, g + 20.0F, k, 65, j, "C");
        }

        canvas.text("inter-sb", 22.0F, l + 0.746F * bq + 3.5F, k, 65, this.th.text, "larity");
        float br = g + 16.0F;
        float o = h + 70.0F;
        float p = i - 32.0F;
        float q = 32.0F;
        float r = this.ctl(1.0F);
        boolean bl = this.focused == this.search;
        float s = this.an.to("searchFocus", bl ? 1.0F : 0.0F, 14.0F);
        canvas.rect(br, o, p, q, r, Theme.a(Theme.mix(this.th.bg, this.th.text, 0.04F), 0.7F));
        canvas.stroke(
                br, o, p, q, r, 1.0F, Theme.mix(Theme.a(this.th.border, 0.8F), this.th.accent, s));
        if (s > 0.01F) {
            canvas.shadow(br, o, p, q, r, 12.0F, Theme.a(this.th.accent, 0.25F * s));
        }

        Icons.draw(
                canvas,
                "search",
                br + 16.0F,
                o + q / 2.0F,
                14.0F,
                Theme.mix(this.th.muted, this.th.accent, s));
        String string1 = this.search.text;
        canvas.save();
        canvas.scissor(br + 28.0F, o, p - 36.0F, q);
        if (string1.isEmpty() && !bl) {
            canvas.text("inter", 12.5F, br + 30.0F, o + q / 2.0F, 17, this.th.muted, "Search modules…");
        } else {
            canvas.text("inter", 12.5F, br + 30.0F, o + q / 2.0F, 17, this.th.text, string1);
            if (bl) {
                this.caret(canvas, "inter", 12.5F, br + 30.0F, o + q / 2.0F, this.search);
            }
        }

        canvas.restore();
        this.hit(br, o, p, q, () -> this.focus(this.search, null), null);
        float t = 34.0F;
        float u = 3.0F;
        float v = 64.0F;
        float w = 32.0F;
        float x = h + this.wh - 12.0F - v;
        float y = x - 10.0F - w;
        ArrayList<String> arrayList = new ArrayList<>(this.data.categories.keySet());
        if (arrayList.remove("Client")) {
            arrayList.add("Client");
        }

        float z = o + q + 12.0F;
        float ba = z - 4.0F;
        float bb = arrayList.size() * (t + u);
        float bc = Math.max(0.0F, y - 8.0F - ba);
        this.sidebarNavScroll[2] = Math.max(0.0F, bb + 4.0F - bc);
        if (this.sidebarNavScroll[0] > this.sidebarNavScroll[2]) {
            this.sidebarNavScroll[0] = this.sidebarNavScroll[2];
        }

        float bd = this.an.to("sidebarNav", this.sidebarNavScroll[0], 24.0F);
        boolean bl1 = this.sidebarNavScroll[2] > 0.5F;
        this.sidebarNavRect = new float[] {g, ba, i, bc};
        canvas.save();
        canvas.scissor(g, ba, i, bc);
        float be = this.clipX;
        float bf = this.clipY;
        float bg = this.clipW;
        float bh = this.clipH;
        this.intersectClip(g, ba, i, bc);
        float bi = z - bd;
        float bj = -1.0F;
        LinkedHashMap<String, Float> linkedHashMap = new LinkedHashMap<>();

        for (String string2 : (Iterable<String>) arrayList) {
            linkedHashMap.put(string2, bi);
            bi += t + u;
        }

        String string6 = this.search.text.isEmpty() ? this.page : null;
        if (string6 != null && linkedHashMap.containsKey(string6)) {
            bj = (Float) linkedHashMap.get(string6);
        }

        float bs = this.soft(10.0F);
        if (bj >= 0.0F) {
            float bk = this.an.spring("pillY", bj - z, 700.0F, 50.0F) + z;
            float bm = t;
            float bn = this.an.to("pillA", 1.0F, 20.0F);
            canvas.shadow(
                    g + 12.0F, bk, i - 24.0F, bm, bs, 18.0F, Theme.a(this.th.accent, 0.22F * bn));
            canvas.gradient(
                    g + 12.0F,
                    bk,
                    i - 24.0F,
                    bm,
                    bs,
                    Theme.a(this.th.accent, 0.26F * bn),
                    Theme.a(this.th.accent2, 0.08F * bn),
                    true);
            canvas.stroke(
                    g + 12.0F, bk, i - 24.0F, bm, bs, 1.0F, Theme.a(this.th.accent, 0.35F * bn));
        } else {
            this.an.to("pillA", 0.0F, 10.0F);
        }

        for (String string7 : (Iterable<String>) arrayList) {
            float bv = (Float) linkedHashMap.get(string7);
            boolean bl2 = string7.equals(string6);
            Anim anim = this.an;
            String string4 = String.valueOf(string7);
            float bo =
                    anim.to(
                            "navHover:" + string4,
                            !bl2 && this.in(g + 12.0F, bv, i - 24.0F, t) ? 1.0F : 0.0F,
                            24.0F);
            if (bo > 0.01F) {
                canvas.rect(g + 12.0F, bv, i - 24.0F, t, bs, Theme.a(this.th.text, 0.05F * bo));
            }

            int bp = bl2 ? this.th.text : Theme.mix(this.th.muted, this.th.text, bo * 0.7F);
            Icons.draw(canvas, string7, g + 31.0F, bv + t / 2.0F, 16.0F, bl2 ? this.th.accent : bp);
            canvas.text("inter-med", 13.5F, g + 50.0F, bv + t / 2.0F, 17, bp, string7);
            String string3 = string7;
            this.hit(g + 12.0F, bv, i - 24.0F, t, () -> this.switchPage(string3), null);
            String string5 = String.valueOf(string7);
            this.aiAnchor("page:" + string5, g + 12.0F, bv, i - 24.0F, t);
        }

        this.clipX = be;
        this.clipY = bf;
        this.clipW = bg;
        this.clipH = bh;
        canvas.restore();
        if (bl1) {
            float bt = Math.max(28.0F, bc * bc / (bb + 12.0F));
            float bu = ba + (bc - bt) * (bd / this.sidebarNavScroll[2]);
            canvas.rect(g + i - 10.0F, bu, 3.0F, bt, 1.5F, Theme.a(this.th.text, 0.22F));
            this.scrollBarHit(
                    g + i - 10.0F,
                    ba,
                    3.0F,
                    bc,
                    bt,
                    this.sidebarNavScroll[2],
                    float1 -> this.sidebarNavScroll[0] = float1);
        }

        this.drawSpecials(canvas, g + 12.0F, y, i - 24.0F, w);
        this.drawAccount(canvas, g + 12.0F, x, i - 24.0F, v);
    }

    private void drawSpecials(Canvas canvas, float f, float g, float h, float i) {
        float j = 4.0F;
        float k = (h - j * (SPECIAL.length - 1)) / SPECIAL.length;

        for (int l = 0; l < SPECIAL.length; l++) {
            String string = SPECIAL[l];
            float m = f + l * (k + j);
            boolean bl = this.search.text.isEmpty() && string.equals(this.page);
            boolean bl1 = this.in(m, g, k, i) && this.pop == null;
            Anim anim = this.an;
            String string1 = String.valueOf(string);
            float n = anim.to("specA:" + string1, bl ? 1.0F : 0.0F, 24.0F);
            anim = this.an;
            String string2 = String.valueOf(string);
            float o = anim.to("specH:" + string2, bl1 ? 1.0F : 0.0F, 24.0F);
            canvas.rect(
                    m,
                    g,
                    k,
                    i,
                    this.soft(8.0F),
                    Theme.mix(
                            Theme.a(this.th.text, 0.035F + 0.04F * o),
                            Theme.a(this.th.accent, 0.2F),
                            n));
            Icons.draw(
                    canvas,
                    string,
                    m + k / 2.0F,
                    g + i / 2.0F,
                    16.0F,
                    Theme.mix(Theme.mix(this.th.muted, this.th.text, o), this.th.accent, n));
            if (bl1) {
                String string3 = String.valueOf(string);
                this.hoverTip("spec:" + string3, string);
            } else {
                String string4 = String.valueOf(string);
                this.hoverSinceReset("spec:" + string4);
            }

            this.hit(m, g, k, i, () -> this.switchPage(string), null);
            String string5 = String.valueOf(string);
            this.aiAnchor("page:" + string5, m, g, k, i);
        }
    }

    private static String accountName() {
        try {
            return Minecraft.getInstance().getUser().getName();
        } catch (Throwable throwable) {
            return "";
        }
    }

    private void drawAccount(Canvas canvas, float f, float g, float h, float i) {
        String string = accountName();
        String string1 = System.getProperty("clarity.username", "");
        if (string1.isEmpty()) {
            string1 = string;
        }

        PresenceClient.License license = PresenceClient.license();
        canvas.rect(f, g, h, i, this.soft(8.0F), Theme.a(this.th.text, 0.035F));
        float j = 16.0F;
        float k = f + 10.0F + j;
        float l = g + i / 2.0F;
        canvas.circle(k, l, j, Theme.a(this.th.text, 0.08F));
        if (!ownPfp(canvas, license, k, l, j)) {
            canvas.circle(k, l - 4.2F, 4.8F, Theme.a(this.th.muted, 0.75F));
            float[] m = new float[26];

            for (int n = 0; n < 13; n++) {
                double d = Math.PI + Math.PI * n / 12.0;
                m[n * 2] = k + (float) Math.cos(d) * 9.2F;
                m[n * 2 + 1] = l + 10.8F + (float) Math.sin(d) * 7.6F;
            }

            canvas.fillPoly(m, Theme.a(this.th.muted, 0.75F));
        }

        float o = k + j + 9.0F;
        float p = f + h - 10.0F - o;
        canvas.text(
                "inter-sb",
                13.0F,
                o,
                g + 16.0F,
                17,
                this.th.text,
                this.ellipsize(canvas, "inter-sb", 13.0F, string1, p));
        String string4 = "inter";
        float q = g + 32.0F;
        int r = this.th.muted;
        String string6 = "inter";
        String string2 = String.valueOf(string);
        canvas.text(
                string4,
                10.5F,
                o,
                q,
                17,
                r,
                this.ellipsize(canvas, string6, 10.5F, "Account " + string2, p));
        string4 = "inter-med";
        q = g + 48.0F;
        r = license == null ? this.th.muted : this.th.accent;
        String string5;
        if (license == null) {
            string5 = "UID not available";
        } else {
            String string3 = String.valueOf(license.uid());
            string5 = "UID " + string3;
        }

        canvas.text(string4, 10.5F, o, q, 17, r, string5);
        if (this.in(f, g, h, i) && this.pop == null) {
            this.hoverTip("account", license == null ? "Your license number shows here once you are connected to Clarity." : license.summary());
        } else {
            this.hoverSinceReset("account");
        }
    }

    ClickGui.Theming look() {
        return new ClickGui.Theming(this.gbool("Hover Lift", true), this.gnum("Card Opacity", 0.62));
    }

    private String gstr(String string, String string1) {
        return str(this.get("Click GUI", string), string1);
    }

    float gnum(String string, double d) {
        return (float) num(this.get("Click GUI", string), d);
    }

    private boolean gbool(String string, boolean bl) {
        return bool(this.get("Click GUI", string), bl);
    }

    float ctlR() {
        return this.gnum("Control Rounding", 8.0);
    }

    float cardR() {
        return this.gnum("Card Rounding", 11.0);
    }

    private static float nest(float f, float g) {
        return Math.max(3.0F, f - g);
    }

    float ctl(float f) {
        return Math.max(0.0F, this.lay > 0 ? this.ctlR() : this.ctlR() + f);
    }

    float popR() {
        return this.lay > 0 ? this.ctlR() + 3.0F : this.cardR();
    }

    private float popIn(float f, float g) {
        return this.lay > 0 ? nest(this.popR(), f) : this.soft(g);
    }

    private float barR() {
        return Math.min(this.barBox[3] / 2.0F, this.winR() + 15.0F);
    }

    private float findR(float f) {
        return this.lay == 2
                ? Math.min(f / 2.0F, nest(this.barR(), 10.0F))
                : Math.min(f / 2.0F, this.winR() + 8.0F);
    }

    private float soft(float f) {
        return Math.min(f, this.ctlR() + 2.0F);
    }

    private float zoomAmt() {
        return Math.max(0.2F, Math.min(1.0F, this.gnum("Zoom Amount", 0.72)));
    }

    private float an_speed() {
        return (float) num(this.store.gui("Animation Speed"), 1.0);
    }

    private void saveState() {
        if (!this.gbool("Save State", false)) {
            this.store.setGui("Saved State", new ArrayList<>());
        } else {
            ArrayList<String> arrayList = new ArrayList<>();
            String string1 = String.valueOf(this.page);
            arrayList.add("page|" + string1);
            if (!this.search.text.isEmpty()) {
                String string2 = String.valueOf(this.search.text);
                arrayList.add("search|" + string2);
            }

            String string3 = String.valueOf(this.friendsTab);
            arrayList.add("tab|friends|" + string3);
            if (this.dmTarget != null) {
                String string4 = String.valueOf(this.dmTarget);
                arrayList.add("dm|" + string4);
            }

            for (String string : (Iterable<String>) this.expanded) {
                String string5 = String.valueOf(string);
                arrayList.add("exp|" + string5);
            }

            for (var entry1 : this.scroll.entrySet()) {
                if (((float[]) entry1.getValue())[0] > 0.5F) {
                    String string11 = (String) entry1.getKey();
                    String string7 = String.valueOf(Math.round(((float[]) entry1.getValue())[0]));
                    String string6 = String.valueOf(string11);
                    arrayList.add("scroll|" + string6 + "|" + string7);
                }
            }

            int i = 0;

            for (var entry : this.measured.entrySet()) {
                if (i++ > 400) {
                    break;
                }

                String string10 = (String) entry.getKey();
                String string9 = String.valueOf(Math.round((Float) entry.getValue()));
                String string8 = String.valueOf(string10);
                arrayList.add("meas|" + string8 + "|" + string9);
            }

            this.store.setGui("Saved State", arrayList);
        }
    }

    private void restoreState() {
        List<String> list = list(this.store.gui("Saved State"), List.of());
        if (!list.isEmpty()) {
            for (String string : (Iterable<String>) list) {
                int i = string.indexOf(124);
                if (i >= 0) {
                    String string1 = string.substring(0, i);
                    String string2 = string.substring(i + 1);
                    int j = string2.lastIndexOf(124);
                    String string3 = j < 0 ? string2 : string2.substring(0, j);
                    String string4 = j < 0 ? "" : string2.substring(j + 1);
                    switch (string1) {
                        case "page":
                            if ("Profiles".equals(string2)) {
                                string2 = "Configs";
                            }

                            if (this.data.categories.containsKey(string2)
                                    || Arrays.asList(SPECIAL).contains(string2)) {
                                this.page = string2;
                                lastPage = string2;
                            }
                            break;
                        case "search":
                            this.search.set(string2);
                            break;
                        case "tab":
                            switch (string3) {
                                case "friends":
                                    if (Arrays.asList(PAGE_TABS).contains(string4)) {
                                        this.friendsTab = string4;
                                    }
                                default:
                                    continue;
                            }
                        case "dm":
                            this.dmTarget = string2;
                            break;
                        case "exp":
                            this.expanded.add(string2);
                            break;
                        case "scroll":
                            try {
                                this.pendingScroll.put(string3, Float.parseFloat(string4));
                            } catch (NumberFormatException numberFormatException1) {
                            }
                            break;
                        case "meas":
                            try {
                                this.measured.put(string3, Float.parseFloat(string4));
                            } catch (NumberFormatException numberFormatException) {
                            }

                        default:
                            break;
                    }
                }
            }

            this.pageSwitchAt = -99.0F;

            for (var entry : this.pendingScroll.entrySet()) {
                this.scroll.put(
                        (String) entry.getKey(),
                        new float[] {
                            (Float) entry.getValue(),
                            (Float) entry.getValue(),
                            (Float) entry.getValue()
                        });
                Anim anim = this.an;
                String string5 = String.valueOf((String) entry.getKey());
                anim.set("scroll:" + string5, (Float) entry.getValue());
            }
        }
    }

    private void switchPage(String string) {
        if (!this.search.text.isEmpty()) {
            this.search.set("");
        }

        if (!string.equals(this.page)) {
            UiSounds.play(UiSounds.Sound.TAB);
            this.page = string;
            lastPage = string;
            this.pageSwitchAt = this.time;
            this.pop = null;
            if (this.focused != this.search) {
                this.focused = null;
            }
        }
    }

    void resetScroll() {
        float[] f = this.scroll.computeIfAbsent(this.pageKey(), string -> new float[3]);
        f[0] = 0.0F;
        this.pageSwitchAt = this.time - 1.0F;
    }

    private String pageKey() {
        return this.search.text.isEmpty() ? this.page : "§search";
    }

    private void drawSettingsPanel(Canvas canvas, float f) {
        if (this.sideModule != null && !this.sideModule.equals(this.sideShown)) {
            if (this.sideShown != null && this.sideOpenK > 0.5F) {
                this.sideSwitchAt = this.time;
            } else {
                this.sideSwitchAt = -1.0F;
            }

            this.sideShown = this.sideModule;
            this.sideScroll[0] = 0.0F;
        }

        String string = this.sideModule != null ? this.sideModule : this.sideShown;
        float g = this.sideOpenK;
        if (string != null && !(g < 0.002F)) {
            GuiData.Module module = (GuiData.Module) this.data.modules.get(string);
            if (module == null) {
                this.sideModule = null;
                this.sideShown = null;
                this.sideRect = null;
            } else {
                float h = Anim.easeOutQuart(Math.min(1.0F, g));
                float i = this.panX;
                float j = this.panY;
                float k = this.sideWidth();
                float l = this.panH;
                this.sideRect = this.sideModule != null ? new float[] {i, j, k, l} : null;
                canvas.save();
                canvas.alpha(h);
                float m = this.clipX;
                float n = this.clipY;
                float o = this.clipW;
                float p = this.clipH;
                if (this.lay > 0) {
                    this.pane(canvas, i, j, k, l, f + 14.0F, 0.72F);
                } else if (this.setOut()) {
                    this.panelBg(canvas, i, j, k, l);
                } else {
                    canvas.scissor(i, j, Math.max(0.0F, this.wx + this.ww - i), l);
                    this.intersectClip(i, j, Math.max(0.0F, this.wx + this.ww - i), l);
                    canvas.rect(i, j, k, l, f, Theme.a(this.th.bg, 0.22F));
                    canvas.line(
                            i + 0.5F,
                            j + 18.0F,
                            i + 0.5F,
                            j + l - 18.0F,
                            1.0F,
                            Theme.a(this.th.border, 0.6F));
                }

                float q = 16.0F;
                float r = 58.0F;
                float s =
                        this.sideSwitchAt < 0.0F
                                ? 1.0F
                                : Anim.easeOutQuart(
                                        Math.min(
                                                1.0F,
                                                (this.time - this.sideSwitchAt)
                                                        * this.an_speed()
                                                        / 0.16F));
                canvas.save();
                canvas.alpha(s);
                canvas.translate(0.0F, (1.0F - s) * 10.0F);
                canvas.text("inter-sb", 16.0F, i + q, j + 24.0F, 17, this.th.text, string);
                canvas.text(
                        "inter",
                        11.5F,
                        i + q,
                        j + 44.0F,
                        17,
                        this.th.muted,
                        this.ellipsize(canvas, "inter", 11.5F, module.description, k - q * 2.0F));
                float t = j + r;
                float u = Math.max(0.0F, l - r - 10.0F);
                float v = this.an.to("§sideScroll", this.sideScroll[0], 16.0F);
                float[] bf = this.sideScroll;
                var map1 = this.measured;
                String string1 = String.valueOf(string);
                bf[2] = Math.max(0.0F, map1.getOrDefault("§side:" + string1, 0.0F) - u);
                if (this.sideScroll[0] > this.sideScroll[2]) {
                    this.sideScroll[0] = this.sideScroll[2];
                }

                canvas.save();
                canvas.scissor(i, t, k, u);
                float w = this.clipX;
                float x = this.clipY;
                float y = this.clipW;
                float z = this.clipH;
                this.intersectClip(i, t, k, u);
                float ba = t + 6.0F - v;
                float bb =
                        this.drawSettings(canvas, string, module.settings, i + q, ba, k - q * 2.0F);
                var map = this.measured;
                String string2 = String.valueOf(string);
                map.put("§side:" + string2, bb - ba);
                this.clipX = w;
                this.clipY = x;
                this.clipW = y;
                this.clipH = z;
                canvas.restore();
                if (this.sideScroll[2] > 0.5F) {
                    float bc = Math.max(28.0F, u * u / (u + this.sideScroll[2]));
                    float bd = t + (u - bc) * (v / this.sideScroll[2]);
                    float be = i + k - 6.0F;
                    canvas.rect(be, bd, 3.0F, bc, 1.5F, Theme.a(this.th.text, 0.22F));
                    this.scrollBarHit(
                            be,
                            t,
                            3.0F,
                            u,
                            bc,
                            this.sideScroll[2],
                            float1 -> this.sideScroll[0] = float1);
                }

                canvas.restore();
                canvas.restore();
                this.clipX = m;
                this.clipY = n;
                this.clipW = o;
                this.clipH = p;
            }
        } else {
            this.sideRect = null;
            if (this.sideModule == null) {
                this.sideShown = null;
            }
        }
    }

    private void drawContent(Canvas canvas) {
        float f = this.contX;
        float g = this.contY;
        float h = this.contW;
        float i = this.contH;
        String string = this.gstr("Page Transition", "Slide");
        float j =
                "None".equals(string) ? 99.0F : (this.time - this.pageSwitchAt) * this.an_speed();
        float k = Anim.easeOutQuart(j / 0.18F);
        boolean bl = "Slide".equals(string);
        this.pageSlide = bl;
        boolean bl1 = !this.search.text.isEmpty();
        List<GuiData.Module> list = null;
        String string1;
        String string2;
        if (bl1) {
            String string3 = this.search.text.toLowerCase(Locale.ROOT);
            list = new ArrayList<>();

            for (GuiData.Module module : this.data.modules.values()) {
                if (matches(module, string3)) {
                    list.add(module);
                }
            }

            string1 = "Search";
            int y = list.size();
            String string9 = list.size() == 1 ? "" : "s";
            String string6 = String.valueOf(this.search.text);
            String string5 = String.valueOf(string9);
            String string4 = String.valueOf(y);
            string2 = string4 + " result" + string5 + " for “" + string6 + "”";
        } else if (this.data.categories.containsKey(this.page)) {
            list = this.data.categories.get(this.page);
            string1 = this.page;
            string2 = null;
        } else {
            string1 = this.page;

            string2 =
                    switch (this.page) {
                        case "Themes" ->
                                "Pick a look. Applies to the menu and the HUD.";
                        case "Configs" ->
                                "Save, sync and share whole setups, and browse everyone else's.";
                        case "Clarity API" ->
                                this.api.sub();
                        case "Friends" ->
                                "Protect friends from combat modules, style their names and see who's online.";
                        default -> "Customise this menu.";
                    };
        }

        if (!bl1 && this.page.equals("Clarity API")) {
            string1 = this.api.title();
        }

        boolean bl2 = this.gbool("Page Title", true);
        float v;
        if (bl2) {
            canvas.save();
            canvas.alpha(k);
            if (bl) {
                canvas.translate((1.0F - k) * 8.0F, 0.0F);
            }

            if (string2 == null) {
                canvas.text("inter-sb", 24.0F, f + 28.0F, g + 44.0F, 17, this.th.text, string1);
                v = g + 72.0F;
            } else {
                canvas.text("inter-sb", 24.0F, f + 28.0F, g + 38.0F, 17, this.th.text, string1);
                canvas.text("inter", 12.0F, f + 28.0F, g + 62.0F, 17, this.th.muted, string2);
                v = g + 84.0F;
            }

            canvas.restore();
        } else {
            v = g + (this.lay == 1 ? 74 : 14);
        }

        float w = f + 14.0F;
        float l = v;
        float m = h - 28.0F;
        float n = i - (v - g) - 12.0F;
        float[] o = this.scroll.computeIfAbsent(this.pageKey(), string10 -> new float[3]);
        Anim anim1 = this.an;
        String string7 = String.valueOf(this.pageKey());
        o[1] = anim1.to("scroll:" + string7, o[0], 16.0F);
        float p = o[1];
        canvas.save();
        canvas.scissor(w, l, m, n);
        this.clip(w, l, m, n);
        float r = l + 6.0F - p;
        float q;
        if (list != null) {
            q = this.drawModuleList(canvas, list, w + 8.0F, r, m - 22.0F, j, bl1) - r;
        } else {
            q =
                    switch (this.page) {
                                case "Themes" ->
                                        this.drawThemes(canvas, w + 8.0F, r, m - 22.0F, j);
                                case "Configs" ->
                                        this.drawProfilesPage(canvas, w + 8.0F, r, m - 22.0F, j);
                                case "Clarity API" ->
                                        this.api.draw(canvas, w + 8.0F, r, m - 22.0F, j);
                                case "Friends" ->
                                        this.drawFriends(canvas, w + 8.0F, r, m - 22.0F, j);
                                default -> this.drawGuiPage(canvas, w + 8.0F, r, m - 22.0F, j);
                            }
                            - r;
        }

        this.noClip();
        canvas.restore();
        float x = Math.max(0.0F, q - n + 16.0F);
        o[2] = x;
        if (o[0] > x) {
            o[0] = x;
        }

        Float float1 = (Float) this.pendingScroll.get(this.pageKey());
        if (float1 != null) {
            if (!(x + 0.5F >= float1) && ++this.restoreFrames <= 40) {
                o[0] = Math.min(float1, x);
            } else {
                o[0] = Math.min(float1, x);
                this.pendingScroll.remove(this.pageKey());
            }

            Anim anim = this.an;
            String string8 = String.valueOf(this.pageKey());
            anim.set("scroll:" + string8, o[0]);
        }

        if (x > 1.0F) {
            float s = Math.max(36.0F, n * n / (n + x));
            float t = l + (n - s) * (p / x);
            float u =
                    this.an.to(
                            "sbHover", this.in(w + m - 10.0F, l, 10.0F, n) ? 1.0F : 0.0F, 12.0F);
            canvas.rect(
                    w + m - 6.0F - u * 1.5F,
                    t,
                    3.0F + u * 3.0F,
                    s,
                    3.0F,
                    Theme.a(this.th.text, 0.18F + 0.2F * u));
            this.scrollBarHit(
                    w + m - 6.0F,
                    l,
                    6.0F,
                    n,
                    s,
                    x,
                    float2 -> {
                        o[0] = float2;
                        Anim anim2 = this.an;
                        String string10 = String.valueOf(this.pageKey());
                        anim2.set("scroll:" + string10, float2);
                    });
        }
    }

    private static boolean matches(GuiData.Module module, String string) {
        if (!module.name.toLowerCase(Locale.ROOT).contains(string)
                && !module.description.toLowerCase(Locale.ROOT).contains(string)) {
            for (GuiData.Setting setting : module.settings) {
                if (setting.name.toLowerCase(Locale.ROOT).contains(string)) {
                    return true;
                }
            }

            return false;
        } else {
            return true;
        }
    }

    private float drawModuleList(
            Canvas canvas, List<GuiData.Module> list, float f, float g, float h, float i, boolean bl) {
        boolean bl1 = this.gbool("Show Descriptions", true);
        float j = this.gnum("Card Spacing", 8.0);
        int k = 0;
        int l = Math.max(1, Math.min(2, Math.round(this.gnum("Cards Per Row", 1.0))));
        if (this.lay == 1) {
            g = this.drawSheetRows(canvas, list, f, g, h, i, bl, bl1);
        } else if (l == 1) {
            for (GuiData.Module module : (Iterable<GuiData.Module>) list) {
                float m = Anim.easeOutQuart((i - 0.007F * Math.min(k, 12)) / 0.2F);
                g = this.drawModuleCard(canvas, module, f, g, h, m, bl1, bl) + j;
                k++;
            }
        } else {
            float p = (h - j) / 2.0F;
            float[] q = new float[] {g, g};

            for (GuiData.Module module1 : (Iterable<GuiData.Module>) list) {
                int n = k % 2;
                float o = Anim.easeOutQuart((i - 0.007F * Math.min(k, 12)) / 0.2F);
                q[n] =
                        this.drawModuleCard(canvas, module1, f + n * (p + j), q[n], p, o, bl1, bl)
                                + j;
                k++;
            }

            g = Math.max(q[0], q[1]);
        }

        if (list.isEmpty()) {
            canvas.text("inter-med", 13.0F, f + h / 2.0F, g + 60.0F, 18, this.th.muted, "Nothing matches.");
            g += 120.0F;
        }

        return g + 10.0F;
    }

    private float drawModuleCard(
            Canvas canvas,
            GuiData.Module module,
            float f,
            float g,
            float h,
            float i,
            boolean bl,
            boolean bl1) {
        String string = module.name;
        boolean bl2 = this.store.isEnabled(string);
        float j = bl ? 58.0F : 44.0F;
        boolean bl3 = this.settingsPanelOn();
        float ce;
        if (bl3) {
            ce = 0.0F;
        } else {
            Anim anim = this.an;
            String string7 = String.valueOf(string);
            ce = anim.to("exp:" + string7, this.expanded.contains(string) ? 1.0F : 0.0F, 11.0F);
        }

        float k = ce;
        float l = bl3 ? 0.0F : this.measured.getOrDefault(string, 0.0F);
        float m = j + l * Anim.ease(k);
        Anim anim1 = this.an;
        String string8 = String.valueOf(string);
        float n = anim1.to("en:" + string8, bl2 ? 1.0F : 0.0F, 12.0F);
        boolean bl4 = g + m > this.clipY - 4.0F && g < this.clipY + this.clipH + 4.0F;
        float o = g + (this.pageSlide ? (1.0F - i) * 7.0F : 0.0F);
        String string9 = String.valueOf(string);
        this.aiAnchor("mod:" + string9, f, o, h, j);
        String string10 = String.valueOf(string);
        this.aiAnchor("sw:" + string10, f + h - 53.0F, o + j / 2.0F - 10.5F, 37.0F, 21.0F);
        if (!module.settings.isEmpty()) {
            String string11 = String.valueOf(string);
            this.aiAnchor(
                    "exp:" + string11,
                    f + h - 20.0F - 42.0F - 12.0F - 60.0F,
                    o + j / 2.0F - 12.0F,
                    24.0F,
                    24.0F);
        }

        if (bl4) {
            Anim anim2 = this.an;
            String string12 = String.valueOf(string);
            float p =
                    anim2.to(
                            "cardHover:" + string12,
                            this.in(f, o, h, j) && this.pop == null ? 1.0F : 0.0F,
                            14.0F);
            float q = this.cardR();
            float r = this.gnum("Card Opacity", 0.62);
            String string1 = this.gstr("Card Style", "Filled");
            String string2 = this.gstr("Enabled Style", "Glow");
            boolean bl5 = this.gbool("Hover Lift", true);
            float s = bl5 ? -1.5F * p : 0.0F;
            o += s;
            canvas.save();
            canvas.alpha(i);
            if (this.lay == 1) {
                float t =
                        Math.min(o + m - this.clipY, this.clipY + this.clipH - o)
                                / Math.min(m, 58.0F);
                Anim anim3 = this.an;
                String string13 = String.valueOf(string);
                float u =
                        anim3.to(
                                "rowPick:" + string13,
                                string.equals(this.sideModule) ? 1.0F : 0.0F,
                                18.0F);
                canvas.alpha(Anim.ease(Math.min(1.0F, Math.max(0.0F, t))));
                o -= s;
                canvas.line(
                        f + 14.0F,
                        o + m + 0.5F,
                        f + h - 14.0F,
                        o + m + 0.5F,
                        1.0F,
                        Theme.a(this.th.text, 0.1F));
                if (p > 0.01F || u > 0.01F) {
                    canvas.rect(
                            f,
                            o + 2.0F,
                            h,
                            m - 3.0F,
                            q,
                            Theme.a(this.th.text, 0.055F * p + 0.075F * u));
                }

                string1 = "Flat";
            } else if (bl5 && p > 0.01F && !"Flat".equals(string1)) {
                canvas.shadow(f, o + 3.0F, h, m, q, 16.0F, Theme.a(-16777216, 0.22F * p));
            }

            if (this.lay == 0 && "Glow".equals(string2) && n > 0.01F) {
                canvas.shadow(f, o, h, m, q, 18.0F, Theme.a(this.th.accent, 0.14F * n));
            }

            int bv = Theme.mix(this.th.bg, this.th.text, 0.035F + 0.025F * p);
            if (this.lay == 0) {
                switch (string1) {
                    case "Outline":
                        if (p > 0.01F) {
                            canvas.rect(f, o, h, m, q, Theme.a(this.th.text, 0.035F * p));
                        }
                        break;
                    case "Flat":
                        canvas.rect(f, o, h, m, q, Theme.a(bv, r * 0.75F));
                        break;
                    default:
                        canvas.rect(f, o, h, m, q, Theme.a(bv, r));
                }
            }

            if (this.lay == 0
                    && n > 0.01F
                    && ("Glow".equals(string2) || "Tint".equals(string2))) {
                canvas.gradient(
                        f,
                        o,
                        h * 0.7F,
                        m,
                        q,
                        Theme.a(this.th.accent, ("Tint".equals(string2) ? 0.22F : 0.15F) * n),
                        Theme.a(this.th.accent, 0.0F),
                        true);
            }

            if (!"Flat".equals(string1)) {
                float bw =
                        !"None".equals(string2) && !"Text".equals(string2) ? n * 0.8F : 0.0F;
                if (bl3 && string.equals(this.sideModule)) {
                    bw = 1.0F;
                }

                canvas.stroke(
                        f,
                        o,
                        h,
                        m,
                        q,
                        1.0F,
                        Theme.mix(
                                Theme.a(
                                        this.th.border,
                                        ("Outline".equals(string1) ? 0.85F : 0.55F) + 0.25F * p),
                                Theme.a(this.th.accent, 0.55F),
                                bw));
            }

            if (this.gbool("Ripple", true)) {
                for (ClickGui.Ripple ripple : (Iterable<ClickGui.Ripple>) this.ripples) {
                    if (ripple.key.equals(string)) {
                        float v = (this.time - ripple.at) / 0.65F;
                        if (!(v > 1.0F)) {
                            canvas.radial(
                                    f,
                                    o,
                                    h,
                                    m,
                                    q,
                                    ripple.x,
                                    ripple.y + (o - g),
                                    20.0F + Anim.easeOutQuart(v) * h * 0.9F,
                                    Theme.a(this.th.accent, 0.22F * (1.0F - v)),
                                    Theme.a(this.th.accent, 0.0F));
                        }
                    }
                }
            }

            float bx = f + 16.0F;
            float by = o;
            this.hit(
                    f,
                    o,
                    h,
                    j,
                    () -> {
                        this.ripples.add(
                                new ClickGui.Ripple(
                                        string, this.wmx, this.wmy - (by - g), this.time));
                        this.toggleModule(module);
                    },
                    () -> this.toggleExpand(string));
            float bz = f + h - 16.0F - 37.0F;
            float w = o + j / 2.0F - 10.5F;
            String string14 = String.valueOf(string);
            this.drawSwitch(canvas, "msw:" + string14, bz, w, 37.0F, 21.0F, bl2);
            this.hit(
                    bz - 4.0F,
                    w - 4.0F,
                    45.0F,
                    29.0F,
                    () -> this.toggleModule(module),
                    () -> this.toggleExpand(string));
            String string3 = this.store.bind(string);
            boolean bl6 = string.equals(this.listenModule) && this.listenSetting == null;
            String string4 =
                    bl6
                            ? "Press a key…"
                            : (string3 != null && !string3.isEmpty() && !"null".equals(string3)
                                    ? string3
                                    : "Bind");
            boolean bl7 = "hold".equals(this.store.bindMode(string));
            boolean bl8 = string3 == null || string3.isEmpty() || "null".equals(string3);
            boolean bl9 = h < 400.0F || this.lay == 1;
            Anim anim4 = this.an;
            String string15 = String.valueOf(string);
            float x =
                    anim4.to(
                            "chipK:" + string15,
                            bl9 && bl8 && !bl6 && (!this.in(f, o, h, j) || this.pop != null)
                                    ? 0.0F
                                    : 1.0F,
                            18.0F);
            float y = canvas.textWidth("inter-med", 10.5F, string4) + 16.0F + (bl7 && !bl6 ? 34 : 0);
            float z = y;
            float ba = bz - 12.0F - z;
            float bb = o + j / 2.0F - 11.0F;
            float bc = bl6 ? 0.5F + 0.5F * (float) Math.sin(this.time * 8.0F) : 0.0F;
            Anim anim5 = this.an;
            String string16 = String.valueOf(string);
            float bd =
                    anim5.to("chipHover:" + string16, this.in(ba, bb, z, 22.0F) ? 1.0F : 0.0F, 16.0F);
            canvas.save();
            canvas.alpha(x);
            canvas.rect(
                    ba,
                    bb,
                    z,
                    22.0F,
                    this.ctl(-1.0F),
                    Theme.a(
                            Theme.mix(this.th.bg, this.th.accent, bl6 ? 0.25F : 0.05F + 0.07F * bd),
                            0.8F));
            canvas.stroke(
                    ba,
                    bb,
                    z,
                    22.0F,
                    this.ctl(-1.0F),
                    1.0F,
                    bl6
                            ? Theme.a(this.th.accent, 0.5F + 0.5F * bc)
                            : Theme.a(this.th.border, 0.8F));
            canvas.text(
                    "inter-med",
                    10.5F,
                    ba + 8.0F,
                    bb + 11.0F,
                    17,
                    bl6 ? this.th.accent : (bl8 ? this.th.muted : this.th.text),
                    string4);
            if (bl7 && !bl6) {
                float be = ba + z - 38.0F;
                canvas.rect(
                        be,
                        bb + 4.0F,
                        30.0F,
                        14.0F,
                        this.soft(7.0F),
                        Theme.a(this.th.accent, 0.2F));
                canvas.text("inter-sb", 8.0F, be + 15.0F, bb + 11.0F, 18, this.th.accent, "HOLD");
            }

            canvas.restore();
            String string17 = String.valueOf(string);
            this.aiAnchor("bind:" + string17, ba, bb, z, 22.0F);
            if (x > 0.5F) {
                this.hit(
                        ba,
                        bb,
                        z,
                        22.0F,
                        () -> {
                            this.listenModule = string;
                            this.listenSetting = null;
                        },
                        () -> {
                            this.store.setBind(
                                    string, this.store.bind(string), bl7 ? "toggle" : "hold");
                            String string22 = String.valueOf(bl7 ? "toggle" : "hold");
                            String string21 = String.valueOf(string);
                            this.toast(string21 + ": " + string22 + " mode");
                        });
            }

            float ca = bz - 12.0F - z * x;
            float bf = ca - (bl9 ? 8 : 16);
            if (!module.settings.isEmpty()) {
                float bg = ca - (bl9 ? 12 : 22);
                float bh = Anim.ease(k);
                canvas.save();
                canvas.translate(bg, o + j / 2.0F);
                Icons.draw(
                        canvas,
                        bh > 0.5F ? "down" : "chevron",
                        0.0F,
                        0.0F,
                        15.0F,
                        Theme.mix(this.th.muted, this.th.accent, bh));
                canvas.restore();
                this.hit(
                        bg - 13.0F,
                        o + j / 2.0F - 16.0F,
                        26.0F,
                        32.0F,
                        () -> this.toggleExpand(string),
                        () -> this.toggleExpand(string));
                String string18 = String.valueOf(string);
                this.aiAnchor("exp:" + string18, bg - 12.0F, o + j / 2.0F - 12.0F, 24.0F, 24.0F);
                bf = bg - (bl9 ? 12 : 18);
            }

            int cb =
                    this.lay == 1
                            ? Theme.mix(this.th.text, this.th.accent, 0.62F * n)
                            : ("Text".equals(string2)
                                    ? Theme.mix(this.th.text, this.th.accent, n)
                                    : this.th.text);
            float cc = Math.max(20.0F, bf - bx);
            float bi = canvas.textWidth("inter-sb", 14.5F, string);
            float bj = bi > cc ? Math.max(10.5F, 14.5F * cc / bi) : 14.5F;
            canvas.text(
                    "inter-sb",
                    bj,
                    bx,
                    o + (bl ? 21.0F : j / 2.0F),
                    17,
                    cb,
                    this.ellipsize(canvas, "inter-sb", bj, string, cc));
            String string5 = module.category;
            float bk = canvas.textWidth("inter-med", 9.5F, string5) + 12.0F;
            if (bl1 && bx + bi + 8.0F + bk + 130.0F < f + h) {
                canvas.rect(
                        bx + bi + 8.0F,
                        o + (bl ? 21.0F : j / 2.0F) - 8.0F,
                        bk,
                        16.0F,
                        this.soft(8.0F),
                        Theme.a(this.th.accent, 0.14F));
                canvas.text(
                        "inter-med",
                        9.5F,
                        bx + bi + 8.0F + bk / 2.0F,
                        o + (bl ? 21.0F : j / 2.0F),
                        18,
                        this.lay > 0 ? this.th.text : this.th.accent,
                        string5);
            }

            if (bl) {
                String string6 =
                        this.ellipsize(canvas, "inter", 11.8F, module.description, bf - bx);
                canvas.text("inter", 11.8F, bx, o + 40.0F, 17, this.th.muted, string6);
                if (!string6.equals(module.description) && this.in(bx, o + 31.0F, bf - bx, 18.0F)) {
                    this.hoverTip(string, module.description);
                }
            }

            if (k > 0.002F || l == 0.0F) {
                float cd = o + j;
                canvas.save();
                float bm = l * Anim.ease(k);
                canvas.scissor(f, cd, h, Math.max(0.0F, bm));
                float bn = this.clipY;
                float bo = this.clipH;
                float bp = this.clipX;
                float bq = this.clipW;
                this.intersectClip(f, cd, h, bm);
                canvas.alpha(Anim.ease(Math.min(1.0F, k * 1.4F)));
                canvas.line(f + 16.0F, cd, f + h - 16.0F, cd, 1.0F, Theme.a(this.th.border, 0.5F));
                float br =
                        this.drawSettings(
                                canvas, string, module.settings, f + 20.0F, cd + 8.0F, h - 40.0F);
                float bs = br + 2.0F;
                float bt = 76.0F;
                Anim anim6 = this.an;
                String string19 = String.valueOf(string);
                float bu =
                        anim6.to(
                                "resetHover:" + string19,
                                this.in(f + h - 20.0F - bt, bs, bt, 24.0F) ? 1.0F : 0.0F,
                                14.0F);
                canvas.rect(
                        f + h - 20.0F - bt,
                        bs,
                        bt,
                        24.0F,
                        this.ctl(-1.0F),
                        Theme.a(this.th.text, 0.04F + 0.05F * bu));
                Icons.draw(
                        canvas,
                        "reset",
                        f + h - 20.0F - bt + 16.0F,
                        bs + 12.0F,
                        12.0F,
                        Theme.mix(this.th.muted, this.th.text, bu));
                canvas.text(
                        "inter-med",
                        11.0F,
                        f + h - 20.0F - bt + 28.0F,
                        bs + 12.0F,
                        17,
                        Theme.mix(this.th.muted, this.th.text, bu),
                        "Reset");
                this.hit(
                        f + h - 20.0F - bt,
                        bs,
                        bt,
                        24.0F,
                        () -> {
                            String string21 = String.valueOf(string);
                            this.confirm(
                                    "reset:" + string21,
                                    () -> {
                                        this.store.resetModule(string);
                                        String string23 = String.valueOf(string);
                                        this.toast(string23 + " reset to defaults");
                                    });
                        },
                        null);
                if ("reset:".concat(string).equals(this.confirmId)
                        && this.time - this.confirmAt < 2.5F) {
                    canvas.text(
                            "inter-med",
                            11.0F,
                            f + h - 28.0F - bt,
                            bs + 12.0F,
                            20,
                            this.th.accent,
                            "Click again to reset");
                }

                this.clipX = bp;
                this.clipY = bn;
                this.clipW = bq;
                this.clipH = bo;
                this.measured.put(string, br - cd + 36.0F);
                canvas.restore();
            }

            canvas.restore();
        } else {
            this.hoverSinceReset(string);
        }

        return g + m;
    }

    private void openHudEditor(String string) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            this.toast("Join a world to use the HUD editor");
        } else {
            HudLayout.openAfterGui(string);
            this.close();
        }
    }

    private void toggleModule(GuiData.Module module) {
        boolean bl = !this.store.isEnabled(module.name);
        UiSounds.toggle(bl);
        this.store.setEnabled(module.name, bl);
    }

    private void toggleExpand(String string) {
        if (this.settingsPanelOn()) {
            this.sideModule = string.equals(this.sideModule) ? null : string;
        } else {
            if (!this.expanded.remove(string)) {
                this.expanded.add(string);
            }
        }
    }

    private boolean settingsPanelOn() {
        return this.lay == 1 || this.lay == 0 && "Side Panel".equals(this.gstr("Settings Panel", "Side Panel"));
    }

    private float sideWidth() {
        return this.gnum("Panel Side Width", 290.0);
    }

    float drawSettings(Canvas canvas, String string, List<GuiData.Setting> list, float f, float g, float h) {
        if (HudEditorPanel.isHudModule(string)) {
            if (!this.stack) {
                canvas.text("inter", 11.5F, f, g + 14.0F, 17, this.th.muted, "HUD elements are set up in the HUD editor (Right Ctrl in game).");
                String string4 = String.valueOf(string);
                this.button(
                        canvas,
                        "hudedit:" + string4,
                        f,
                        g + 28.0F,
                        190.0F,
                        30.0F,
                        "Open in HUD editor",
                        true,
                        () -> this.openHudEditor(string));
                return g + 68.0F;
            }

            for (String string6 : this.wrap(canvas, "inter", 11.5F, "HUD elements are set up in the HUD editor (Right Ctrl in game).", h)) {
                canvas.text("inter", 11.5F, f, g + 9.0F, 17, this.th.muted, string6);
                g += 16.0F;
            }

            String string3 = String.valueOf(string);
            this.button(
                    canvas,
                    "hudedit:" + string3,
                    f,
                    g + 6.0F,
                    h,
                    28.0F,
                    "Open HUD editor",
                    true,
                    () -> this.openHudEditor(string));
            return g + 42.0F;
        } else {
            int i = 0;
            Set<GuiData.Setting> set = this.emptySections(string, list);

            for (GuiData.Setting setting : (Iterable<GuiData.Setting>) list) {
                if (this.visible(string, setting)) {
                    if (!"section".equals(setting.type)) {
                        var map = "select".equals(setting.type) ? setting.groups() : null;
                        if (map == null) {
                            switch (setting.type) {
                                case "multiselect":
                                    g = this.drawMulti(canvas, string, setting, f, g, h, i++);
                                    break;
                                case "blockpicker", "itempicker":
                                    g = this.drawIdList(canvas, string, setting, f, g, h, i++);
                                    break;
                                default:
                                    this.stackCheck = "check".equals(setting.type);
                                    this.stackRoom =
                                            "range".equals(setting.type)
                                                    ? 52.0F
                                                    : ("minmax".equals(setting.type) ? 80.0F : 0.0F);
                                    g =
                                            this.row(
                                                    canvas,
                                                    string,
                                                    setting.name,
                                                    f,
                                                    g,
                                                    h,
                                                    i++,
                                                    (j, k, l) ->
                                                            this.control(
                                                                    canvas, string, setting, j, k,
                                                                    l));
                                    this.stackCheck = false;
                                    this.stackRoom = 0.0F;
                            }
                        } else {
                            String string1 =
                                    str(
                                            this.get(string, setting.name),
                                            String.valueOf(setting.defaultValue()));
                            String string2 = null;
                            Iterator<Map.Entry<String, List<String>>> iterator = map.entrySet().iterator();

                            while (true) {
                                if (iterator.hasNext()) {
                                    Map.Entry<String, List<String>> entry = iterator.next();
                                    if (!(entry.getValue()).contains(string1)) {
                                        continue;
                                    }

                                    string2 = (String) entry.getKey();
                                }

                                if (string2 == null) {
                                    string2 = (String) map.keySet().iterator().next();
                                }

                                String string7 = string2;
                                String string5 = String.valueOf(setting.name);
                                g =
                                        this.row(
                                                canvas,
                                                string,
                                                string5 + " Type",
                                                f,
                                                g,
                                                h,
                                                i++,
                                                (j, k, l) -> {
                                                    String string11 = String.valueOf(setting.name);
                                                    String string10 = String.valueOf(string);
                                                    this.dropdown(
                                                            canvas,
                                                            string10
                                                                    + "/"
                                                                    + string11
                                                                    + "/type",
                                                            j,
                                                            k,
                                                            l,
                                                            new ArrayList<>(map.keySet()),
                                                            string7,
                                                            string13 -> {
                                                                List<String> list2 =
                                                                        map.get(string13);
                                                                if (list2 != null
                                                                        && !list2.contains(
                                                                                str(
                                                                                        this.get(
                                                                                                string,
                                                                                                setting.name),
                                                                                        ""))
                                                                        && !list2.isEmpty()) {
                                                                    this.set(
                                                                            string,
                                                                            setting.name,
                                                                            list2.get(0));
                                                                }
                                                            });
                                                    return 28.0F;
                                                });
                                List<String> list1 = map.getOrDefault(string2, List.of());
                                g =
                                        this.row(
                                                canvas,
                                                string,
                                                setting.name,
                                                f,
                                                g,
                                                h,
                                                i++,
                                                (j, k, l) -> {
                                                    String string11 = String.valueOf(setting.name);
                                                    String string10 = String.valueOf(string);
                                                    this.dropdown(
                                                            canvas,
                                                            string10 + "/" + string11,
                                                            j,
                                                            k,
                                                            l,
                                                            list1,
                                                            list1.contains(string1)
                                                                    ? string1
                                                                    : (list1.isEmpty()
                                                                            ? string1
                                                                            : (String)
                                                                                    list1.get(0)),
                                                            string13 ->
                                                                    this.set(
                                                                            string,
                                                                            setting.name,
                                                                            string13));
                                                    return 28.0F;
                                                });
                                break;
                            }
                        }
                    } else if (!set.contains(setting)) {
                        g = this.sectionRow(canvas, setting.name, f, g, h, 13.0F);
                    }
                }
            }

            return g;
        }
    }

    private Set<GuiData.Setting> emptySections(String string, List<GuiData.Setting> list) {
        HashSet<GuiData.Setting> hashSet = new HashSet<>();
        GuiData.Setting setting = null;
        boolean bl = false;

        for (GuiData.Setting setting1 : (Iterable<GuiData.Setting>) list) {
            if ("section".equals(setting1.type)) {
                if (setting != null && !bl) {
                    hashSet.add(setting);
                }

                setting = setting1;
                bl = false;
            } else if (this.visible(string, setting1)) {
                bl = true;
            }
        }

        if (setting != null && !bl) {
            hashSet.add(setting);
        }

        return hashSet;
    }

    private float sectionRow(Canvas canvas, String string, float f, float g, float h, float i) {
        float j = i * 2.3F;
        String string1 = string.toUpperCase(Locale.ROOT);
        float k = g + j - i * 0.75F;
        canvas.text(
                "inter-sb",
                i * 0.8F,
                f,
                k,
                17,
                Theme.a(Theme.mix(this.th.muted, this.th.accent, 0.35F), 1.0F),
                string1);
        float l = canvas.textWidth("inter-sb", i * 0.8F, string1);
        if (l + 10.0F < h) {
            canvas.line(f + l + 10.0F, k, f + h, k, 1.0F, Theme.a(this.th.border, 0.6F));
        }

        return g + j;
    }

    private float row(
            Canvas canvas,
            String string,
            String string1,
            float f,
            float g,
            float h,
            int m,
            ClickGui.Ctl ctl) {
        if (this.stack) {
            return this.stackRow(canvas, string, string1, f, g, h, ctl);
        }

        float i = 37.0F;
        float j = Math.min(270.0F, h * 0.5F);
        Anim anim = this.an;
        String string4 = String.valueOf(string1);
        String string3 = String.valueOf(string);
        float k =
                anim.to(
                        "rowHover:" + string3 + "/" + string4,
                        this.in(f - 8.0F, g, h + 16.0F, i) && this.pop == null ? 1.0F : 0.0F,
                        16.0F);
        if (k > 0.01F) {
            canvas.rect(
                    f - 8.0F,
                    g + 2.0F,
                    h + 16.0F,
                    i - 4.0F,
                    this.soft(9.0F),
                    Theme.a(this.th.text, 0.035F * k));
        }

        String string2 = this.ellipsize(canvas, "inter-med", 13.0F, string1, h - j - 16.0F);
        canvas.text("inter-med", 13.0F, f, g + i / 2.0F, 17, Theme.a(this.th.text, 0.88F), string2);
        String string6 = String.valueOf(string1);
        String string5 = String.valueOf(string);
        this.aiAnchor("set:" + string5 + "/" + string6, f - 8.0F, g, h + 16.0F, i);
        String string8 = String.valueOf(string1);
        String string7 = String.valueOf(string);
        this.aiAnchor("ctl:" + string7 + "/" + string8, f + h - j, g + 4.0F, j, i - 8.0F);
        float l = ctl.draw(f + h - j, g + i / 2.0F, j);
        return g + Math.max(i, l + 10.0F);
    }

    private float control(
            Canvas canvas, String string, GuiData.Setting setting, float f, float g, float h) {
        String string5 = String.valueOf(setting.name);
        String string4 = String.valueOf(string);
        String string1 = string4 + "/" + string5;
        if (isModelFile(string, setting)) {
            this.dropdown(
                    canvas,
                    string1,
                    f,
                    g,
                    h,
                    this.modelFileOptions(string),
                    this.modelFileValue(string, setting),
                    string11 -> this.pickModelFile(string, setting.name, string11));
            return 28.0F;
        }

        if (isSoundSelect(string, setting)) {
            this.dropdown(
                    canvas,
                    string1,
                    f,
                    g,
                    h - 36.0F,
                    this.soundOptions(setting),
                    str(this.get(string, setting.name), String.valueOf(setting.defaultValue())),
                    string11 -> this.pickSound(string, setting.name, string11));
            String string6 = String.valueOf(string1);
            this.playButton(
                    canvas,
                    "play:" + string6,
                    f + h - 30.0F,
                    g - 14.0F,
                    30.0F,
                    28.0F,
                    string,
                    setting.name);
            return 28.0F;
        }

        switch (setting.type) {
            case "check":
                boolean bl1 =
                        bool(this.get(string, setting.name), (Boolean) setting.defaultValue());
                float l = f + h - 32.0F;
                String string7 = String.valueOf(string1);
                this.drawSwitch(canvas, "sw:" + string7, l, g - 9.0F, 32.0F, 18.0F, bl1);
                this.hit(
                        l - 4.0F,
                        g - 15.0F,
                        46.0F,
                        30.0F,
                        () -> this.set(string, setting.name, !bl1),
                        null);
                return 22.0F;
            case "range":
                this.slider(canvas, string1, string, setting, f, g, h);
                return 22.0F;
            case "minmax":
                this.minmax(canvas, string1, string, setting, f, g, h);
                return 22.0F;
            case "curve":
                this.curveBox(canvas, string, setting, f, g - 14.0F, h, 92.0F);
                return 92.0F;
            case "select":
                String string8 =
                        str(this.get(string, setting.name), String.valueOf(setting.defaultValue()));
                this.dropdown(
                        canvas,
                        string1,
                        f,
                        g,
                        h,
                        setting.options(),
                        string8,
                        string11 -> this.set(string, setting.name, string11));
                return 28.0F;
            case "skinselect", "capeselect":
                ArrayList<String> arrayList = new ArrayList<>(List.of("none"));
                if ("skinselect".equals(setting.type)) {
                    arrayList.add("default");
                    arrayList.addAll(this.store.customSkins());
                    arrayList.add("__add_skin__");
                } else {
                    arrayList.addAll(this.data.capes);
                    arrayList.addAll(this.store.customCapes());
                }

                String string9 =
                        str(this.get(string, setting.name), String.valueOf(setting.defaultValue()));
                this.dropdown(
                        canvas,
                        string1,
                        f,
                        g,
                        h,
                        arrayList,
                        string9,
                        string11 -> this.pickAsset(string, setting.name, string11));
                return 28.0F;
            case "color":
                this.colorSwatch(canvas, string1, string, setting, f, g, h);
                return 24.0F;
            case "text":
                this.textInput(
                        canvas,
                        string1,
                        f,
                        g,
                        h,
                        str(this.get(string, setting.name), String.valueOf(setting.defaultValue())),
                        setting.placeholder(),
                        string11 -> this.set(string, setting.name, string11),
                        ConfigSchema.isSecret(string, setting.name));
                return 28.0F;
            case "keybind":
                String string2 =
                        str(this.get(string, setting.name), String.valueOf(setting.defaultValue()));
                boolean bl =
                        string.equals(this.listenModule) && setting.name.equals(this.listenSetting);
                String string3 =
                        bl
                                ? "Press a key…"
                                : (!"NONE".equals(string2) && !string2.isEmpty()
                                        ? string2
                                        : "None");
                float i = Math.max(90.0F, canvas.textWidth("inter-med", 11.5F, string3) + 24.0F);
                float j = f + h - i;
                float k = bl ? 0.5F + 0.5F * (float) Math.sin(this.time * 8.0F) : 0.0F;
                canvas.rect(
                        j,
                        g - 13.0F,
                        i,
                        26.0F,
                        this.ctl(-1.0F),
                        Theme.a(Theme.mix(this.th.bg, this.th.accent, bl ? 0.25F : 0.06F), 0.85F));
                canvas.stroke(
                        j,
                        g - 13.0F,
                        i,
                        26.0F,
                        this.ctl(-1.0F),
                        1.0F,
                        bl
                                ? Theme.a(this.th.accent, 0.5F + 0.5F * k)
                                : Theme.a(this.th.border, 0.9F));
                canvas.text(
                        "inter-med",
                        11.5F,
                        j + i / 2.0F,
                        g,
                        18,
                        bl ? this.th.accent : this.th.text,
                        string3);
                this.hit(
                        j,
                        g - 13.0F,
                        i,
                        26.0F,
                        () -> {
                            this.listenModule = string;
                            this.listenSetting = setting.name;
                        },
                        () -> this.set(string, setting.name, "NONE"));
                return 26.0F;
            default:
                canvas.text("inter", 11.0F, f + h, g, 20, this.th.muted, "Edit in the web GUI");
                return 20.0F;
        }
    }

    private List<double[]> curvePoints(String string, GuiData.Setting setting) {
        String string1 = String.valueOf(this.curOrDefault(string, "Preset"));
        String string2 =
                "Custom".equals(string1)
                        ? str(
                                this.get(string, setting.name),
                                String.valueOf(setting.defaultValue()))
                        : CustomRotations.presetPoints(string1);
        return CurveEditor.parse(string2);
    }

    private void commitCurve(String string, GuiData.Setting setting, List<double[]> list) {
        if (!"Custom".equals(String.valueOf(this.curOrDefault(string, "Preset")))) {
            this.set(string, "Preset", "Custom");
        }

        list.sort((d, e) -> Double.compare(d[0], e[0]));
        this.set(string, setting.name, CurveEditor.format(list));
    }

    private float curveBox(
            Canvas canvas,
            String string,
            GuiData.Setting setting,
            float f,
            float g,
            float h,
            float i) {
        String string3 = String.valueOf(setting.name);
        String string2 = String.valueOf(string);
        String string1 = string2 + "/" + string3;
        List<double[]> list = this.curvePoints(string, setting);
        boolean bl = this.drag2 != null && string1.equals(this.dragId);
        int j =
                !this.in(f, g, h, i) && !bl
                        ? -1
                        : CurveEditor.pick(list, f, g, h, i, this.wmx, this.wmy);
        CurveEditor.draw(canvas, this.th, f, g, h, i, list, j, this.in(f, g, h, i) || bl);
        this.hit(
                f,
                g,
                h,
                i,
                () -> {
                    List<double[]> list1 = this.curvePoints(string, setting);
                    int o = CurveEditor.pick(list1, f, g, h, i, this.wmx, this.wmy);
                    double[] d =
                            o >= 0
                                    ? (double[]) list1.get(o)
                                    : CurveEditor.at(f, g, h, i, this.wmx, this.wmy);
                    if (o < 0) {
                        list1.add(d);
                    }

                    this.dragId = string1;
                    this.drag2 =
                            t -> {
                                double[] u = CurveEditor.at(f, g, h, i, t[0], t[1]);
                                d[0] = u[0];
                                d[1] = u[1];
                                this.commitCurve(string, setting, list1);
                            };
                    this.drag2.accept(new float[] {this.wmx, this.wmy});
                },
                () -> {
                    List<double[]> list1 = this.curvePoints(string, setting);
                    int o = CurveEditor.pick(list1, f, g, h, i, this.wmx, this.wmy);
                    if (o >= 0) {
                        list1.remove(o);
                        this.commitCurve(string, setting, list1);
                    }
                });
        if (!list.isEmpty()) {
            this.hit(
                    f,
                    g + i - 16.0F,
                    40.0F,
                    16.0F,
                    () -> this.commitCurve(string, setting, new ArrayList<>()),
                    null);
        }

        return g + i;
    }

    void drawSwitch(Canvas canvas, String string, float f, float g, float h, float i, boolean bl) {
        float j = this.an.spring(string, bl ? 1.0F : 0.0F, 620.0F, 46.0F);
        float k = Math.max(0.0F, Math.min(1.0F, j));
        float l = this.in(f, g, h, i) ? 1.0F : 0.0F;
        String string1 = this.gstr("Switch Style", "Pill");
        int m = Theme.a(Theme.mix(this.th.bg, this.th.text, 0.24F), 0.95F);
        switch (string1) {
            case "Square":
                float s = 4.0F;
                if (k > 0.01F) {
                    canvas.shadow(f, g, h, i, s, 8.0F, Theme.a(this.th.accent, 0.3F * k));
                }

                canvas.rect(f, g, h, i, s, Theme.mix(m, this.th.accent, k));
                float u = i - 6.0F;
                float w = f + 3.0F + (h - 6.0F - u) * j;
                canvas.shadow(w, g + 3.0F, u, u, 3.0F, 5.0F, Theme.a(-16777216, 0.3F));
                canvas.rect(w, g + 3.0F, u, u, 3.0F, -1);
                break;
            case "Minimal":
                float r = Math.max(4.0F, i * 0.38F);
                canvas.rect(
                        f + 2.0F,
                        g + (i - r) / 2.0F,
                        h - 4.0F,
                        r,
                        r / 2.0F,
                        Theme.mix(m, Theme.a(this.th.accent, 0.55F), k));
                float t = i / 2.0F - 1.0F;
                float v = f + t + (h - 2.0F * t) * j;
                canvas.shadow(
                        v - t, g + 1.0F, 2.0F * t, 2.0F * t, t, 6.0F, Theme.a(-16777216, 0.3F));
                canvas.circle(v, g + i / 2.0F, t, Theme.mix(-1, this.th.accent, k));
                canvas.circle(
                        v,
                        g + i / 2.0F,
                        t * 0.42F * (1.0F + 0.15F * l),
                        Theme.mix(Theme.a(this.th.bg, 0.6F), -1, k));
                break;
            default:
                int n = Theme.mix(m, this.th.accent, k);
                if (k > 0.01F) {
                    canvas.shadow(f, g, h, i, i / 2.0F, 10.0F, Theme.a(this.th.accent, 0.35F * k));
                }

                canvas.rect(f, g, h, i, i / 2.0F, n);
                if (k > 0.01F) {
                    canvas.gradient(
                            f,
                            g,
                            h,
                            i,
                            i / 2.0F,
                            Theme.a(this.th.accent2, 0.0F),
                            Theme.a(this.th.accent2, 0.55F * k),
                            true);
                }

                float o = i / 2.0F - 3.0F;
                float p = f + 3.0F + o + (h - 6.0F - 2.0F * o) * j;
                float q = 1.0F + 0.18F * l;
                canvas.shadow(
                        p - o, g + 3.0F, 2.0F * o, 2.0F * o, o, 6.0F, Theme.a(-16777216, 0.35F));
                canvas.circle(
                        p,
                        g + i / 2.0F,
                        o * (0.96F + 0.04F * q),
                        Theme.mix(Theme.mix(this.th.muted, -1, 0.45F), -1, Math.max(k, l)));
                if (k > 0.5F) {
                    Icons.draw(
                            canvas,
                            "check",
                            p,
                            g + i / 2.0F,
                            o * 1.1F,
                            Theme.a(this.th.accent, (k - 0.5F) * 2.0F));
                }
        }
    }

    private void slider(
            Canvas canvas,
            String string,
            String string1,
            GuiData.Setting setting,
            float f,
            float g,
            float h) {
        double d = setting.num(0, 0.0);
        double e = setting.num(1, 1.0);
        double i = setting.num(2, d);
        double j = setting.num(3, 0.0);
        double k = num(this.get(string1, setting.name), i);
        String string2 = this.gstr("Slider Style", "Pill");
        float l = "Classic".equals(string2) ? 50.0F : 46.0F;
        float m = f;
        float n = this.stack ? h : h - l - 12.0F;
        float o = this.stack ? g - 24.0F : g;
        float p = (float) ((k - d) / Math.max(1.0E-9, e - d));
        Anim anim = this.an;
        String string4 = String.valueOf(string);
        float q = anim.to("sl:" + string4, p, 22.0F);
        boolean bl = this.drag != null && string.equals(this.dragId);
        anim = this.an;
        String string5 = String.valueOf(string);
        float r =
                anim.to(
                        "slh:" + string5,
                        !this.in(m - 6.0F, g - 12.0F, n + 12.0F, 24.0F) && !bl ? 0.0F : 1.0F,
                        16.0F);
        String string3 = fmt(k, j);
        int s = j > 0.0 ? (int) Math.round((e - d) / j) : 0;
        switch (string2) {
            case "Minimal":
                float bd = 3.0F + r;
                canvas.rect(
                        m,
                        g - bd / 2.0F,
                        n,
                        bd,
                        bd / 2.0F,
                        Theme.a(Theme.mix(this.th.bg, this.th.text, 0.16F), 0.9F));
                canvas.rect(m, g - bd / 2.0F, Math.max(bd, n * q), bd, bd / 2.0F, this.th.accent);
                float bg = m + n * q;
                float bh = 5.0F + 1.5F * r;
                canvas.circle(bg, g, bh, this.th.bg | 0xFF000000);
                canvas.ring(bg, g, bh, 2.0F, this.th.accent);
                break;
            case "Classic":
                canvas.rect(
                        m,
                        g - 3.0F,
                        n,
                        6.0F,
                        3.0F,
                        Theme.a(Theme.mix(this.th.bg, this.th.text, 0.14F), 0.9F));
                canvas.gradient(
                        m,
                        g - 3.0F,
                        Math.max(6.0F, n * q),
                        6.0F,
                        3.0F,
                        this.th.accent2,
                        this.th.accent,
                        true);
                if (r > 0.01F || bl) {
                    canvas.shadow(
                            m,
                            g - 3.0F,
                            n * q,
                            6.0F,
                            3.0F,
                            10.0F,
                            Theme.a(this.th.accent, 0.4F * r));
                }

                float bc = m + n * q;
                float bf = 7.0F + 2.0F * r;
                canvas.glow(bc, g, bf * 2.4F, Theme.a(this.th.accent, 0.35F * r));
                canvas.circle(bc, g, bf, -1);
                canvas.ring(bc, g, bf - 1.0F, 2.0F, this.th.accent);
                break;
            default:
                float t = 10.0F + 2.0F * r;
                float u = t / 2.0F;
                float v = g - t / 2.0F;
                canvas.rect(
                        m, v, n, t, u, Theme.a(Theme.mix(this.th.bg, this.th.text, 0.1F), 0.92F));
                canvas.stroke(m, v, n, t, u, 1.0F, Theme.a(this.th.border, 0.5F));
                float w = Math.max(t, n * q);
                if (r > 0.01F) {
                    canvas.shadow(m, v, w, t, u, 10.0F, Theme.a(this.th.accent, 0.35F * r));
                }

                canvas.gradient(m, v, w, t, u, this.th.accent2, this.th.accent, true);
                canvas.gradient(m, v, w, t, u, Theme.a(-1, 0.2F), Theme.a(-1, 0.0F), false);
                if (s > 1 && s <= 12) {
                    for (int x = 1; x < s; x++) {
                        float y = m + n * x / s;
                        boolean bl1 = y < m + w - u;
                        canvas.circle(
                                y,
                                g,
                                1.2F,
                                bl1 ? Theme.a(-1, 0.45F) : Theme.a(this.th.text, 0.22F));
                    }
                }

                float bi = m + w - u;
                canvas.circle(bi, g, u - 2.5F, -1);
                if (r > 0.02F) {
                    float bj = canvas.textWidth("inter-sb", 10.5F, string3) + 14.0F;
                    float bk = 18.0F;
                    float z = v - 6.0F - bk - 3.0F * r;
                    float ba = Math.max(m - 4.0F, Math.min(m + n - bj + 4.0F, bi - bj / 2.0F));
                    canvas.save();
                    canvas.alpha(r);
                    canvas.shadow(
                            ba, z + 2.0F, bj, bk, this.soft(9.0F), 8.0F, Theme.a(-16777216, 0.35F));
                    canvas.rect(ba, z, bj, bk, this.soft(9.0F), this.th.accent);
                    canvas.text(
                            "inter-sb",
                            10.5F,
                            ba + bj / 2.0F,
                            z + bk / 2.0F,
                            18,
                            Theme.onColor(this.th.accent),
                            string3);
                    canvas.restore();
                }
        }

        float bb = f + h - l;
        boolean bl2 = this.focused != null && string.equals(this.focusId);
        if (!"Classic".equals(string2) && !bl2) {
            anim = this.an;
            String string6 = String.valueOf(string);
            float be =
                    anim.to(
                            "slv:" + string6,
                            this.in(bb, o - 11.0F, l, 22.0F) ? 1.0F : 0.0F,
                            16.0F);
            canvas.text(
                    "inter-sb",
                    11.5F,
                    bb + l,
                    o,
                    20,
                    Theme.mix(Theme.a(this.th.text, 0.85F), this.th.accent, Math.max(be, r * 0.6F)),
                    string3);
        } else {
            canvas.rect(
                    bb,
                    o - 11.0F,
                    l,
                    22.0F,
                    this.ctl(-2.0F),
                    Theme.a(Theme.mix(this.th.bg, this.th.text, 0.06F), 0.85F));
            canvas.stroke(
                    bb,
                    o - 11.0F,
                    l,
                    22.0F,
                    this.ctl(-2.0F),
                    1.0F,
                    bl2 ? this.th.accent : Theme.a(this.th.border, 0.8F));
            canvas.text(
                    "inter-med",
                    11.0F,
                    bb + l / 2.0F,
                    o,
                    18,
                    this.th.text,
                    bl2 ? this.focused.text : string3);
        }

        this.hit(
                bb,
                o - 11.0F,
                l,
                22.0F,
                () -> {
                    TextField textField = new TextField(12);
                    textField.set(string3);
                    textField.allSelected = true;
                    this.focusId = string;
                    this.focus(
                            textField,
                            () -> {
                                try {
                                    double bs = Double.parseDouble(textField.text.trim());
                                    this.set(
                                            string1,
                                            setting.name,
                                            snap(Math.max(d, Math.min(e, bs)), j, d));
                                } catch (NumberFormatException numberFormatException) {
                                }
                            });
                },
                null);
        Consumer<Float> consumer =
                float1 -> {
                    double br = Math.max(0.0F, Math.min(1.0F, (float1 - m) / n));
                    this.sliderFrac = (float) br;
                    this.set(string1, setting.name, snap(d + br * (e - d), j, d));
                };
        this.hit(
                m - 8.0F,
                g - 12.0F,
                n + 16.0F,
                24.0F,
                () -> {
                    this.dragId = string;
                    this.drag = consumer;
                    consumer.accept(this.wmx);
                },
                null);
    }

    private void minmax(
            Canvas canvas,
            String string,
            String string1,
            GuiData.Setting setting,
            float f,
            float g,
            float h) {
        double d = setting.num(0, 0.0);
        double e = setting.num(1, 1.0);
        double i = setting.num(4, 0.0);
        String string2 = String.valueOf(setting.name);
        double j = num(this.get(string1, string2 + "_lo"), setting.num(2, d));
        String string3 = String.valueOf(setting.name);
        double k = num(this.get(string1, string3 + "_hi"), setting.num(3, e));
        float l = 74.0F;
        float m = f;
        float n = this.stack ? h : h - l - 10.0F;
        float o = this.stack ? g - 24.0F : g;
        float p = (float) ((j - d) / Math.max(1.0E-9, e - d));
        float q = (float) ((k - d) / Math.max(1.0E-9, e - d));
        Anim anim = this.an;
        String string4 = String.valueOf(string);
        float r = anim.to("mmA:" + string4, p, 22.0F);
        anim = this.an;
        String string5 = String.valueOf(string);
        float s = anim.to("mmB:" + string5, q, 22.0F);
        if ("Classic".equals(this.gstr("Slider Style", "Pill"))) {
            canvas.rect(
                    m,
                    g - 3.0F,
                    n,
                    6.0F,
                    3.0F,
                    Theme.a(Theme.mix(this.th.bg, this.th.text, 0.14F), 0.9F));
            canvas.gradient(
                    m + n * r,
                    g - 3.0F,
                    Math.max(4.0F, n * (s - r)),
                    6.0F,
                    3.0F,
                    this.th.accent2,
                    this.th.accent,
                    true);

            for (float t : new float[] {r, s}) {
                float u = m + n * t;
                canvas.circle(u, g, 7.0F, -1);
                canvas.ring(u, g, 6.0F, 2.0F, this.th.accent);
            }
        } else {
            boolean bl = "Minimal".equals(this.gstr("Slider Style", "Pill"));
            float w = bl ? 3.0F : 10.0F;
            float x = w / 2.0F;
            canvas.rect(
                    m,
                    g - x,
                    n,
                    w,
                    x,
                    Theme.a(Theme.mix(this.th.bg, this.th.text, bl ? 0.16F : 0.1F), 0.92F));
            float y = m + n * r;
            float z = m + n * s;
            if (bl) {
                canvas.rect(y, g - x, Math.max(w, z - y), w, x, this.th.accent);
            } else {
                canvas.gradient(
                        y - x,
                        g - x,
                        Math.max(w, z - y + w),
                        w,
                        x,
                        this.th.accent2,
                        this.th.accent,
                        true);
                canvas.gradient(
                        y - x,
                        g - x,
                        Math.max(w, z - y + w),
                        x,
                        x,
                        Theme.a(-1, 0.22F),
                        Theme.a(-1, 0.0F),
                        false);
            }

            for (float v : new float[] {y, z}) {
                if (bl) {
                    canvas.circle(v, g, 5.0F, this.th.bg | 0xFF000000);
                    canvas.ring(v, g, 5.0F, 2.0F, this.th.accent);
                } else {
                    canvas.circle(v, g, x - 2.5F, -1);
                }
            }
        }

        String string8 = "inter-med";
        float ba = f + h;
        int bb = this.th.text;
        String string9 = fmt(j, i);
        String string7 = String.valueOf(fmt(k, i));
        String string6 = String.valueOf(string9);
        canvas.text(string8, 11.0F, ba, o, 20, bb, string6 + " – " + string7);
        this.hit(
                m - 8.0F,
                g - 12.0F,
                n + 16.0F,
                24.0F,
                () -> {
                    double bj = Math.max(0.0F, Math.min(1.0F, (this.wmx - m) / n));
                    int[] bk = new int[] {minmaxGrab(bj, p, q)};
                    this.dragId = string;
                    this.drag =
                            float1 -> {
                                double bs = Math.max(0.0F, Math.min(1.0F, (float1 - m) / n));
                                this.sliderFrac = (float) bs;
                                double bt = snap(d + bs * (e - d), i, d);
                                String string13 = String.valueOf(setting.name);
                                double bu =
                                        num(
                                                this.get(string1, string13 + "_lo"),
                                                setting.num(2, d));
                                String string14 = String.valueOf(setting.name);
                                double bv =
                                        num(
                                                this.get(string1, string14 + "_hi"),
                                                setting.num(3, e));
                                bk[0] = this.minmaxApply(string1, setting.name, bt, bu, bv, bk[0]);
                            };
                    this.drag.accept(this.wmx);
                },
                null);
    }

    private static int minmaxGrab(double d, double e, double f) {
        if (Math.abs(e - f) < 1.0E-6) {
            if (d > f + 1.0E-6) {
                return 1;
            } else {
                return d < e - 1.0E-6 ? -1 : 0;
            }
        } else {
            return Math.abs(d - e) <= Math.abs(d - f) ? -1 : 1;
        }
    }

    private int minmaxApply(String string, String string1, double d, double e, double f, int i) {
        if (i == 0) {
            if (d > f) {
                i = 1;
            } else {
                if (!(d < e)) {
                    return 0;
                }

                i = -1;
            }
        }

        if (i < 0) {
            if (d > f) {
                String string2 = String.valueOf(string1);
                this.set(string, string2 + "_lo", f);
                String string3 = String.valueOf(string1);
                this.set(string, string3 + "_hi", d);
                return 1;
            }

            String string4 = String.valueOf(string1);
            this.set(string, string4 + "_lo", d);
        } else {
            if (d < e) {
                String string5 = String.valueOf(string1);
                this.set(string, string5 + "_hi", e);
                String string6 = String.valueOf(string1);
                this.set(string, string6 + "_lo", d);
                return -1;
            }

            String string7 = String.valueOf(string1);
            this.set(string, string7 + "_hi", d);
        }

        return i;
    }

    void dropdown(
            Canvas canvas,
            String string,
            float f,
            float g,
            float h,
            List<String> list,
            String string1,
            Consumer<String> consumer) {
        this.dropdown(canvas, string, f, g, h, 28.0F, list, string1, consumer);
    }

    void dropdown(
            Canvas canvas,
            String string,
            float f,
            float g,
            float h,
            float i,
            List<String> list,
            String string1,
            Consumer<String> consumer) {
        float j = f;
        float k = g - i / 2.0F;
        boolean bl = this.pop != null && !this.pop.color && string.equals(this.pop.id);
        Anim anim = this.an;
        String string2 = String.valueOf(string);
        float l = anim.to("ddh:" + string2, !this.in(j, k, h, i) && !bl ? 0.0F : 1.0F, 16.0F);
        canvas.rect(
                j,
                k,
                h,
                i,
                this.ctlR(),
                Theme.a(Theme.mix(this.th.bg, this.th.text, 0.05F + 0.04F * l), 0.85F));
        canvas.stroke(
                j,
                k,
                h,
                i,
                this.ctlR(),
                1.0F,
                bl
                        ? this.th.accent
                        : Theme.mix(
                                Theme.a(this.th.border, 0.9F), Theme.a(this.th.accent, 0.6F), l));
        canvas.text(
                "inter-med",
                12.0F,
                j + 12.0F,
                g,
                17,
                this.th.text,
                this.ellipsize(canvas, "inter-med", 12.0F, display(string1), h - 36.0F));
        anim = this.an;
        String string3 = String.valueOf(string);
        float m = anim.to("ddr:" + string3, bl ? 1.0F : 0.0F, 14.0F);
        canvas.save();
        canvas.translate(j + h - 16.0F, g);
        Icons.draw(
                canvas,
                m > 0.5F ? "down" : "down",
                0.0F,
                (m - 0.5F) * -2.0F,
                12.0F,
                Theme.mix(this.th.muted, this.th.accent, m));
        canvas.restore();
        this.hit(
                j,
                k,
                h,
                i,
                () -> {
                    if (bl) {
                        this.pop = null;
                    } else {
                        this.openList(string, j, k, h, i, 170.0F, list, string1, consumer);
                    }
                },
                null);
    }

    void openList(
            String string,
            float f,
            float g,
            float h,
            float i,
            float j,
            List<String> list,
            String string1,
            Consumer<String> consumer) {
        ClickGui.Pop popx = new ClickGui.Pop(string, false);
        popx.options = list;
        popx.current = string1;
        popx.pick = consumer;
        popx.w = Math.max(h, j);
        popx.x = Math.max(6.0F, Math.min(f + h - popx.w, this.sw - popx.w - 6.0F));
        float k = Math.min(list.size(), 9) * 28 + 10 + (list.size() > 9 ? 36 : 0);
        popx.h = k;
        float l = this.sh - (g + i + 6.0F);
        popx.y = !(l > k) && !(g < k) ? g - 6.0F - k : g + i + 6.0F;
        int m = list.indexOf(string1);
        if (m > 4 && list.size() > 9) {
            popx.scrollT = (m - 4) * 28;
            popx.scrollY = popx.scrollT;
        }

        this.pop = popx;
        if (list.size() > 9) {
            this.focus(popx.filter, null);
        }
    }

    private void colorSwatch(
            Canvas canvas,
            String string,
            String string1,
            GuiData.Setting setting,
            float f,
            float g,
            float h) {
        String string2 =
                str(this.get(string1, setting.name), String.valueOf(setting.defaultValue()));
        int i = this.resolveColor(string2);
        float j = 44.0F;
        float k = f + h - j;
        boolean bl = this.pop != null && this.pop.color && string.equals(this.pop.id);
        canvas.shadow(
                k, g - 11.0F, j, 22.0F, this.soft(7.0F), 8.0F, Theme.a(i | 0xFF000000, 0.45F));
        canvas.rect(k, g - 11.0F, j, 22.0F, this.soft(7.0F), 0xFF000000 | i);
        canvas.stroke(k, g - 11.0F, j, 22.0F, this.soft(7.0F), 1.2F, bl ? -1 : Theme.a(-1, 0.25F));
        String string3 =
                "theme".equals(string2)
                        ? "Theme accent"
                        : ("theme2".equals(string2) ? "Theme accent 2" : string2.toUpperCase(Locale.ROOT));
        canvas.text("inter-med", 11.0F, k - 10.0F, g, 20, this.th.muted, string3);
        this.hit(
                k,
                g - 11.0F,
                j,
                22.0F,
                () -> {
                    if (bl) {
                        this.pop = null;
                    } else {
                        this.openColor(string, string1, setting.name, k + j, g, 16.0F, i);
                    }
                },
                null);
    }

    private void openColor(
            String string, String string1, String string2, float f, float g, float h, int i) {
        ClickGui.Pop popx = new ClickGui.Pop(string, true);
        popx.module = string1;
        popx.key = string2;
        popx.w = 236.0F;
        popx.h = 282.0F;
        popx.x = Math.max(6.0F, Math.min(f - popx.w, this.sw - popx.w - 6.0F));
        popx.y = g + h + popx.h < this.sh - 8.0F ? g + h : Math.max(6.0F, g - h - popx.h);
        popx.hsv = Theme.rgbToHsv(i);
        popx.filter.set(Theme.toHex(i));
        this.pop = popx;
    }

    private void textInput(
            Canvas canvas,
            String string,
            float f,
            float g,
            float h,
            String string1,
            String string2,
            Consumer<String> consumer) {
        this.textInput(canvas, string, f, g, h, string1, string2, consumer, false);
    }

    private void textInput(
            Canvas canvas,
            String string,
            float f,
            float g,
            float h,
            String string1,
            String string2,
            Consumer<String> consumer,
            boolean bl) {
        float i = 28.0F;
        float j = f;
        float k = g - i / 2.0F;
        boolean bl1 = this.focused != null && string.equals(this.focusId);
        Anim anim = this.an;
        String string4 = String.valueOf(string);
        float l = anim.to("tf:" + string4, bl1 ? 1.0F : 0.0F, 14.0F);
        canvas.rect(
                j,
                k,
                h,
                i,
                this.ctlR(),
                Theme.a(Theme.mix(this.th.bg, this.th.text, 0.05F), 0.85F));
        canvas.stroke(
                j,
                k,
                h,
                i,
                this.ctlR(),
                1.0F,
                Theme.mix(Theme.a(this.th.border, 0.9F), this.th.accent, l));
        if (l > 0.01F) {
            canvas.shadow(j, k, h, i, this.ctlR(), 10.0F, Theme.a(this.th.accent, 0.25F * l));
        }

        canvas.save();
        canvas.scissor(j + 8.0F, k, h - 16.0F, i);
        String string3 =
                bl1 ? this.focused.shown() : (bl ? TextField.maskPreview(string1) : string1);
        if (string3.isEmpty() && !bl1) {
            canvas.text(
                    "inter",
                    12.0F,
                    j + 11.0F,
                    g,
                    17,
                    this.th.muted,
                    string2.isEmpty() ? "Type…" : string2);
        } else {
            float m = canvas.textWidth("inter", 12.0F, string3);
            float n = h - 22.0F;
            float o = j + 11.0F - (bl1 ? Math.max(0.0F, m - n) : 0.0F);
            canvas.text("inter", 12.0F, o, g, 17, this.th.text, string3);
            if (bl1) {
                this.caret(canvas, "inter", 12.0F, o, g, this.focused);
            }
        }

        if (bl1 && string3.isEmpty()) {
            this.caret(canvas, "inter", 12.0F, j + 11.0F, g, this.focused);
        }

        canvas.restore();
        this.hit(
                j,
                k,
                h,
                i,
                () -> {
                    TextField textField = new TextField(bl ? 512 : 64);
                    textField.masked = bl;
                    textField.set(string1);
                    this.focusId = string;
                    this.focus(textField, () -> consumer.accept(textField.text));
                },
                null);
    }

    private float drawMulti(
            Canvas canvas,
            String string,
            GuiData.Setting setting,
            float f,
            float g,
            float h,
            int n) {
        List<String> list = setting.options();
        List<String> list1 = list(this.get(string, setting.name), setting.defaultValue());
        canvas.text("inter-med", 12.5F, f, g + 18.0F, 17, Theme.a(this.th.text, 0.88F), setting.name);
        float i = f;
        float j = g + 34.0F;

        for (String string1 : (Iterable<String>) list) {
            float k = canvas.textWidth("inter-med", 11.5F, string1) + 26.0F;
            if (i + k > f + h) {
                i = f;
                j += 32.0F;
            }

            boolean bl = list1.contains(string1);
            Anim anim = this.an;
            String string5 = setting.name;
            String string4 = String.valueOf(string1);
            String string3 = String.valueOf(string5);
            String string2 = String.valueOf(string);
            float l =
                    anim.to(
                            "ms:" + string2 + "/" + string3 + "/" + string4,
                            bl ? 1.0F : 0.0F,
                            14.0F);
            float m = this.in(i, j, k, 26.0F) ? 1.0F : 0.0F;
            canvas.rect(
                    i,
                    j,
                    k,
                    26.0F,
                    this.soft(13.0F),
                    Theme.mix(
                            Theme.a(Theme.mix(this.th.bg, this.th.text, 0.06F + 0.04F * m), 0.85F),
                            Theme.a(this.th.accent, 0.25F),
                            l));
            canvas.stroke(
                    i,
                    j,
                    k,
                    26.0F,
                    this.soft(13.0F),
                    1.0F,
                    Theme.mix(Theme.a(this.th.border, 0.9F), this.th.accent, l));
            canvas.text(
                    "inter-med",
                    11.5F,
                    i + k / 2.0F,
                    j + 13.0F,
                    18,
                    Theme.mix(this.th.muted, this.th.text, l),
                    string1);
            this.hit(
                    i,
                    j,
                    k,
                    26.0F,
                    () -> {
                        ArrayList<String> arrayList =
                                new ArrayList<>(
                                        list(
                                                this.get(string, setting.name),
                                                setting.defaultValue()));
                        if (!arrayList.remove(string1)) {
                            arrayList.add(string1);
                        }

                        this.set(string, setting.name, arrayList);
                    },
                    null);
            i += k + 8.0F;
        }

        return j + 36.0F;
    }

    private float drawIdList(
            Canvas canvas,
            String string,
            GuiData.Setting setting,
            float f,
            float g,
            float h,
            int i) {
        return this.row(
                canvas,
                string,
                setting.name,
                f,
                g,
                h,
                i,
                (j, k, l) -> {
                    this.idDropdown(canvas, string, setting, j, k, l);
                    return 28.0F;
                });
    }

    private void idDropdown(
            Canvas canvas, String string, GuiData.Setting setting, float f, float g, float h) {
        String string4 = String.valueOf(setting.name);
        String string3 = String.valueOf(string);
        String string1 = "ids:" + string3 + "/" + string4;
        float i = 28.0F;
        float j = f;
        float k = g - i / 2.0F;
        boolean bl = this.pop != null && this.pop.ids && string1.equals(this.pop.id);
        Anim anim = this.an;
        String string5 = String.valueOf(string1);
        float l = anim.to("ddh:" + string5, !this.in(j, k, h, i) && !bl ? 0.0F : 1.0F, 16.0F);
        canvas.rect(
                j,
                k,
                h,
                i,
                this.ctlR(),
                Theme.a(Theme.mix(this.th.bg, this.th.text, 0.05F + 0.04F * l), 0.85F));
        canvas.stroke(
                j,
                k,
                h,
                i,
                this.ctlR(),
                1.0F,
                bl
                        ? this.th.accent
                        : Theme.mix(
                                Theme.a(this.th.border, 0.9F), Theme.a(this.th.accent, 0.6F), l));
        List<String> list = list(this.get(string, setting.name), List.of());
        float m = j + 10.0F;
        int n = 0;

        for (String string2 : (Iterable<String>) list) {
            if (n == 4) {
                break;
            }

            this.itemIcon(canvas, bare(string2), m, g - 8.0F, 16.0F);
            m += 19.0F;
            n++;
        }

        if (n > 0) {
            m += 3.0F;
        }

        String string9;
        if (list.isEmpty()) {
            string9 = "None";
        } else if (n < list.size()) {
            String string6 = String.valueOf(list.size() - n);
            string9 = "+" + string6;
        } else {
            string9 = list.size() == 1 ? this.displayId((String) list.get(0)) : "";
        }

        String string8 = string9;
        if (!string8.isEmpty()) {
            canvas.text(
                    "inter-med",
                    12.0F,
                    m,
                    g,
                    17,
                    list.isEmpty() ? this.th.muted : this.th.text,
                    this.ellipsize(canvas, "inter-med", 12.0F, string8, j + h - 30.0F - m));
        }

        anim = this.an;
        String string7 = String.valueOf(string1);
        float o = anim.to("ddr:" + string7, bl ? 1.0F : 0.0F, 14.0F);
        canvas.save();
        canvas.translate(j + h - 16.0F, g);
        Icons.draw(
                canvas,
                "down",
                0.0F,
                (o - 0.5F) * -2.0F,
                12.0F,
                Theme.mix(this.th.muted, this.th.accent, o));
        canvas.restore();
        this.hit(
                j,
                k,
                h,
                i,
                () -> {
                    if (bl) {
                        this.pop = null;
                        this.focused = null;
                    } else {
                        this.openIds(string1, string, setting, j, k, h, i);
                    }
                },
                null);
    }

    private void drawPop(Canvas canvas) {
        ClickGui.Pop popx = this.pop;
        float f =
                Anim.easeOutQuart(
                        Math.min(1.0F, (this.time - popx.openedAt) * this.an_speed() / 0.14F));
        this.layer = 1;
        this.noClip();
        canvas.save();
        float g = popx.x + popx.w / 2.0F;
        float h = popx.y;
        canvas.alpha(Math.min(1.0F, f * 1.4F));
        canvas.translate(g, h);
        canvas.scale(0.92F + 0.08F * f);
        canvas.translate(-g, -h + (1.0F - f) * -6.0F);
        canvas.shadow(
                popx.x,
                popx.y + 8.0F,
                popx.w,
                popx.h,
                this.popR(),
                30.0F,
                Theme.a(-16777216, 0.55F));
        canvas.glass(popx.x, popx.y, popx.w, popx.h, this.popR(), 1.0F);
        canvas.rect(
                popx.x,
                popx.y,
                popx.w,
                popx.h,
                this.popR(),
                Theme.a(Theme.mix(this.th.surface, this.th.bg, 0.3F), 0.94F));
        canvas.stroke(
                popx.x, popx.y, popx.w, popx.h, this.popR(), 1.0F, Theme.a(this.th.accent, 0.45F));
        this.hit(popx.x, popx.y, popx.w, popx.h, () -> {}, () -> {});
        if (popx.color) {
            this.drawColorPop(canvas, popx);
        } else if (popx.ids) {
            this.drawIdsPop(canvas, popx);
        } else {
            this.drawListPop(canvas, popx);
        }

        canvas.restore();
        this.layer = 0;
    }

    private void drawListPop(Canvas canvas, ClickGui.Pop pop) {
        List<String> list = pop.options;
        float f = pop.y + 5.0F;
        if (list.size() > 9) {
            float g = pop.x + 8.0F;
            float h = pop.y + 8.0F;
            float i = pop.w - 16.0F;
            canvas.rect(g, h, i, 26.0F, this.popIn(8.0F, 8.0F), Theme.a(this.th.bg, 0.6F));
            Icons.draw(canvas, "search", g + 13.0F, h + 13.0F, 11.0F, this.th.muted);
            String string = pop.filter.text;
            canvas.text(
                    "inter",
                    11.5F,
                    g + 24.0F,
                    h + 13.0F,
                    17,
                    string.isEmpty() ? this.th.muted : this.th.text,
                    string.isEmpty() ? "Filter…" : string);
            if (this.focused == pop.filter) {
                this.caret(canvas, "inter", 11.5F, g + 24.0F, h + 13.0F, pop.filter);
            }

            this.hit(g, h, i, 26.0F, () -> this.focus(pop.filter, null), null);
            f = pop.y + 40.0F;
            String string1 = string.toLowerCase(Locale.ROOT);
            if (!string1.isEmpty()) {
                ArrayList<String> arrayList = new ArrayList<>();

                for (String string2 : (Iterable<String>) list) {
                    if (display(string2).toLowerCase(Locale.ROOT).contains(string1)) {
                        arrayList.add(string2);
                    }
                }

                list = arrayList;
            }
        }

        float l = pop.y + pop.h - 5.0F - f;
        float m = Math.max(0.0F, list.size() * 28 - l);
        pop.scrollT = Math.max(0.0F, Math.min(m, pop.scrollT));
        pop.scrollY = pop.scrollY + (pop.scrollT - pop.scrollY) * 0.35F;
        canvas.save();
        canvas.scissor(pop.x, f, pop.w, l);
        float n = this.clipX;
        float o = this.clipY;
        float p = this.clipW;
        float q = this.clipH;
        this.clip(pop.x, f, pop.w, l);
        float r = f - pop.scrollY;
        int s = 0;

        for (String string3 : (Iterable<String>) list) {
            if (r + 28.0F >= f && r <= f + l) {
                boolean bl = string3.equals(pop.current);
                float j =
                        Anim.easeOutQuart(
                                ((this.time - pop.openedAt) * this.an_speed() - s * 0.005F)
                                        / 0.14F);
                Anim anim = this.an;
                String string7 = pop.id;
                String string6 = String.valueOf(string3);
                String string5 = String.valueOf(string7);
                float k =
                        anim.to(
                                "po:" + string5 + "/" + string6,
                                this.in(pop.x + 5.0F, r, pop.w - 10.0F, 28.0F) ? 1.0F : 0.0F,
                                20.0F);
                canvas.save();
                canvas.alpha(j);
                canvas.translate(0.0F, (1.0F - j) * 4.0F);
                if (bl) {
                    canvas.rect(
                            pop.x + 5.0F,
                            r + 2.0F,
                            pop.w - 10.0F,
                            24.0F,
                            this.popIn(5.0F, 7.0F),
                            Theme.a(this.th.accent, 0.2F));
                }

                if (k > 0.01F) {
                    canvas.rect(
                            pop.x + 5.0F,
                            r + 2.0F,
                            pop.w - 10.0F,
                            24.0F,
                            this.popIn(5.0F, 7.0F),
                            Theme.a(this.th.text, 0.07F * k));
                }

                canvas.text(
                        bl ? "inter-sb" : "inter-med",
                        12.0F,
                        pop.x + 16.0F + k * 3.0F,
                        r + 14.0F,
                        17,
                        bl ? this.th.text : Theme.mix(this.th.muted, this.th.text, 0.4F + 0.6F * k),
                        this.ellipsize(canvas, "inter-med", 12.0F, display(string3), pop.w - 48.0F));
                if (bl) {
                    Icons.draw(
                            canvas,
                            "check",
                            pop.x + pop.w - 20.0F,
                            r + 14.0F,
                            12.0F,
                            this.th.accent);
                }

                canvas.restore();
                String string4 = string3;
                this.hit(
                        pop.x + 5.0F,
                        r,
                        pop.w - 10.0F,
                        28.0F,
                        () -> {
                            pop.pick.accept(string4);
                            this.pop = null;
                            this.focused = null;
                        },
                        null);
            }

            r += 28.0F;
            s++;
        }

        this.clipX = n;
        this.clipY = o;
        this.clipW = p;
        this.clipH = q;
        canvas.restore();
        if (m > 0.0F) {
            float t = Math.max(20.0F, l * l / (l + m));
            canvas.rect(
                    pop.x + pop.w - 5.0F,
                    f + (l - t) * (pop.scrollY / m),
                    3.0F,
                    t,
                    1.5F,
                    Theme.a(this.th.text, 0.25F));
            this.scrollBarHit(
                    pop.x + pop.w - 5.0F,
                    f,
                    3.0F,
                    l,
                    t,
                    m,
                    float1 -> {
                        pop.scrollT = float1;
                        pop.scrollY = float1;
                    });
        }

        if (list.isEmpty()) {
            canvas.text(
                    "inter",
                    11.5F,
                    pop.x + pop.w / 2.0F,
                    f + 20.0F,
                    18,
                    this.th.muted,
                    "No matches");
        }
    }

    private void drawColorPop(Canvas canvas, ClickGui.Pop pop) {
        float f = pop.x + 14.0F;
        float g = pop.y + 14.0F;
        float h = pop.w - 28.0F;
        float[] i = pop.hsv;
        int j = 0xFF000000 | Theme.hsvToRgb(i[0], 1.0F, 1.0F);
        float k = 130.0F;
        canvas.gradient(f, g, h, k, this.soft(8.0F), -1, j, true);
        canvas.gradient(f, g, h, k, this.soft(8.0F), 0, -16777216, false);
        float l = f + i[1] * h;
        float m = g + (1.0F - i[2]) * k;
        canvas.ring(l, m, 7.0F, 2.5F, -1);
        canvas.ring(l, m, 8.5F, 1.0F, 1711276032);
        this.hit(
                f,
                g,
                h,
                k,
                () -> {
                    this.drag2 =
                            bk -> {
                                i[1] = Math.max(0.0F, Math.min(1.0F, (bk[0] - f) / h));
                                i[2] = Math.max(0.0F, Math.min(1.0F, 1.0F - (bk[1] - g) / k));
                                this.commitColor(pop);
                            };
                    this.drag2.accept(new float[] {this.wmx, this.wmy});
                },
                null);
        float n = g + k + 12.0F;
        float o = 12.0F;

        for (int p = 0; p < 6; p++) {
            int q = 0xFF000000 | Theme.hsvToRgb(p / 6.0F, 1.0F, 1.0F);
            int r = 0xFF000000 | Theme.hsvToRgb((p + 1) / 6.0F, 1.0F, 1.0F);
            float s = f + h * p / 6.0F;
            canvas.gradient(
                    s - (p > 0 ? 0.5F : 0.0F),
                    n,
                    h / 6.0F + (p > 0 ? 0.5F : 0.0F),
                    o,
                    p != 0 && p != 5 ? 0.0F : 6.0F,
                    q,
                    r,
                    true);
        }

        float x = f + i[0] * h;
        canvas.rect(x - 3.0F, n - 3.0F, 6.0F, o + 6.0F, 3.0F, -1);
        canvas.stroke(x - 3.0F, n - 3.0F, 6.0F, o + 6.0F, 3.0F, 1.0F, 1711276032);
        this.hit(
                f,
                n - 4.0F,
                h,
                o + 8.0F,
                () -> {
                    this.drag =
                            float1 -> {
                                i[0] = Math.max(0.0F, Math.min(0.9999F, (float1 - f) / h));
                                this.commitColor(pop);
                            };
                    this.drag.accept(this.wmx);
                },
                null);
        float y = n + o + 14.0F;
        int z = Theme.hsvToRgb(i[0], i[1], i[2]);
        canvas.rect(f, y, 30.0F, 26.0F, this.soft(7.0F), 0xFF000000 | z);
        boolean bl1 = this.focused == pop.filter;
        canvas.rect(f + 38.0F, y, 92.0F, 26.0F, this.soft(7.0F), Theme.a(this.th.bg, 0.6F));
        canvas.stroke(
                f + 38.0F,
                y,
                92.0F,
                26.0F,
                this.soft(7.0F),
                1.0F,
                bl1 ? this.th.accent : Theme.a(this.th.border, 0.9F));
        canvas.text(
                "inter-med",
                11.5F,
                f + 48.0F,
                y + 13.0F,
                17,
                this.th.text,
                bl1 ? pop.filter.text : Theme.toHex(z));
        if (bl1) {
            this.caret(canvas, "inter-med", 11.5F, f + 48.0F, y + 13.0F, pop.filter);
        }

        this.hit(
                f + 38.0F,
                y,
                92.0F,
                26.0F,
                () -> {
                    pop.filter.set(Theme.toHex(z));
                    pop.filter.allSelected = true;
                    this.focus(
                            pop.filter,
                            () -> {
                                int bd = Theme.hex(pop.filter.text, -1);
                                if (bd >= 0
                                        && pop.filter.text.replace("#", "").length() == 6) {
                                    float[] be = Theme.rgbToHsv(bd);
                                    i[0] = be[0];
                                    i[1] = be[1];
                                    i[2] = be[2];
                                    this.set(pop.module, pop.key, Theme.toHex(bd));
                                }
                            });
                },
                null);
        String[][] strings = new String[][] {{"theme", "Follow theme accent"}, {"theme2", "Follow theme accent 2"}};

        for (int t = 0; t < 2; t++) {
            String string = strings[t][0];
            float u = y + 34.0F + t * 32;
            boolean bl = string.equals(str(this.get(pop.module, pop.key), ""));
            int v = t == 0 ? this.th.accent : this.th.accent2;
            Anim anim = this.an;
            String string1 = String.valueOf(t);
            float w = anim.to("cpb:" + string1, this.in(f, u, h, 26.0F) ? 1.0F : 0.0F, 16.0F);
            canvas.rect(
                    f, u, h, 26.0F, this.soft(7.0F), Theme.a(v, (bl ? 0.32F : 0.12F) + 0.08F * w));
            canvas.stroke(
                    f,
                    u,
                    h,
                    26.0F,
                    this.soft(7.0F),
                    1.0F,
                    Theme.a(v, bl ? 0.9F : 0.35F + 0.3F * w));
            canvas.circle(f + 14.0F, u + 13.0F, 5.0F, v);
            canvas.text("inter-med", 11.0F, f + 26.0F, u + 13.0F, 17, this.th.text, strings[t][1]);
            if (bl) {
                Icons.draw(canvas, "check", f + h - 14.0F, u + 13.0F, 11.0F, v);
            }

            this.hit(
                    f,
                    u,
                    h,
                    26.0F,
                    () -> {
                        this.set(pop.module, pop.key, string);
                        this.toast("Colour follows the theme");
                    },
                    null);
        }
    }

    private void commitColor(ClickGui.Pop pop) {
        this.set(
                pop.module,
                pop.key,
                Theme.toHex(Theme.hsvToRgb(pop.hsv[0], pop.hsv[1], pop.hsv[2])));
    }

    private boolean inPop(float f, float g) {
        return this.pop != null
                && f >= this.pop.x
                && g >= this.pop.y
                && f <= this.pop.x + this.pop.w
                && g <= this.pop.y + this.pop.h;
    }

    private float drawThemes(Canvas canvas, float f, float g, float h, float i) {
        g =
                this.row(
                                canvas,
                                "§theme",
                                "Theme colours for visuals",
                                f + 10.0F,
                                g,
                                h - 20.0F,
                                0,
                                (be, bf, bg) -> {
                                    boolean bl1 = this.store.themeColorsEnabled();
                                    float bh = be + bg - 32.0F;
                                    this.drawSwitch(
                                            canvas, "sw:themecolors", bh, bf - 9.0F, 32.0F, 18.0F, bl1);
                                    this.hit(
                                            bh - 4.0F,
                                            bf - 15.0F,
                                            46.0F,
                                            30.0F,
                                            () -> this.store.setThemeColorsEnabled(!bl1),
                                            null);
                                    return 22.0F;
                                })
                        + 8.0F;
        float j = 172.0F;
        float k = 96.0F;
        float l = 12.0F;
        int m = Math.max(1, (int) ((h + l) / (j + l)));
        j = (h - l * (m - 1)) / m;
        String string = this.store.themeName();
        int n = 0;

        for (var entry : this.data.themes.entrySet()) {
            String string1 = (String) entry.getKey();
            List<String> list = entry.getValue();
            int o = n % m;
            int p = n / m;
            float q = f + o * (j + l);
            float r = g + p * (k + l);
            float s = Anim.easeOutQuart((i - 0.004F * Math.min(n, 20)) / 0.2F);
            boolean bl = string1.equals(string);
            Anim anim = this.an;
            String string2 = String.valueOf(string1);
            float t = anim.to("th:" + string2, this.in(q, r, j, k) ? 1.0F : 0.0F, 14.0F);
            int u = 0xFF000000 | Theme.hex((String) list.get(0), 8947848);
            int v = 0xFF000000 | Theme.hex((String) list.get(1), 6710886);
            int w = 0xFF000000 | Theme.hex((String) list.get(2), 1118481);
            int x = 0xFF000000 | Theme.hex((String) list.get(3), 2236962);
            int y = 0xFF000000 | Theme.hex((String) list.get(4), 3355443);
            float z = -3.0F * t;
            canvas.save();
            canvas.alpha(s);
            canvas.translate(0.0F, (1.0F - s) * 14.0F + z);
            canvas.shadow(
                    q,
                    r + 4.0F,
                    j,
                    k,
                    this.cardR(),
                    16.0F + 8.0F * t,
                    Theme.a(bl ? u : -16777216, bl ? 0.45F : 0.3F + 0.1F * t));
            canvas.gradient(q, r, j, k, this.cardR(), x, w, false);
            canvas.glow(q + j - 26.0F, r + 24.0F, 42.0F, Theme.a(u, 0.35F + 0.25F * t));
            canvas.stroke(q, r, j, k, this.cardR(), bl ? 2.0F : 1.0F, bl ? u : Theme.a(y, 0.9F));
            int ba = Theme.luma(x) > 0.55F ? -15329251 : -1184272;
            canvas.text("inter-sb", 13.0F, q + 14.0F, r + 22.0F, 17, ba, string1);

            for (int bb = 0; bb < 5; bb++) {
                int bc = 0xFF000000 | Theme.hex((String) list.get(bb), 8947848);
                canvas.circle(q + 22.0F + bb * 22, r + k - 24.0F, 8.0F, bc);
                canvas.ring(q + 22.0F + bb * 22, r + k - 24.0F, 8.0F, 1.0F, Theme.a(-1, 0.18F));
            }

            canvas.gradient(q + 14.0F, r + 38.0F, j - 28.0F, 5.0F, 2.5F, u, v, true);
            if (bl) {
                canvas.circle(q + j - 18.0F, r + 20.0F, 9.0F, u);
                Icons.draw(canvas, "check", q + j - 18.0F, r + 20.0F, 10.0F, Theme.onColor(u));
            }

            canvas.restore();
            this.hit(q, r, j, k, () -> this.changeTheme(string1, list), null);
            n++;
        }

        int bd = (this.data.themes.size() + m - 1) / m;
        return g + bd * (k + l) + 10.0F;
    }

    private float drawProfiles(Canvas canvas, float f, float g, float h, float i) {
        g =
                this.nameBar(
                        canvas,
                        f,
                        g,
                        h,
                        "New config name…",
                        "Save current",
                        string7 -> {
                            this.store.saveProfile(string7);
                            String string8 = String.valueOf(string7);
                            this.toast("Saved config " + string8);
                        });
        String string = this.store.activeProfile();
        List<String> list = this.store.profiles();
        float j = f;
        String[][] strings = new String[][] {{"fimport", "Load from file…"}, {"ffolder", "Open configs folder"}};

        for (String[] strings1 : strings) {
            float k = canvas.textWidth("inter-med", 12.0F, strings1[1]) + 30.0F;
            Runnable runnable =
                    "fimport".equals(strings1[0])
                            ? this::pickAndImport
                            : () -> this.openFolder(null);
            this.button(canvas, strings1[0], j, g, k, 30.0F, strings1[1], false, runnable);
            j += k + 10.0F;
        }

        g += 46.0F;
        int l = 0;

        for (String string3 : (Iterable<String>) list) {
            boolean bl = string3.equals(string);
            String string4 = CloudConfigs.linkOf(string3) != null ? "SYNCED" : null;
            String string5 = bl ? (string4 != null ? "ACTIVE · SYNCED" : "ACTIVE") : string4;
            String string1 = String.valueOf(string3);
            g =
                    this.listRow(
                            canvas,
                            "prof:" + string1,
                            f,
                            g,
                            h,
                            l++,
                            i,
                            string3,
                            string5,
                            new String[] {"Load", "Overwrite", "Export", "Upload", "Delete"},
                            n -> {
                                switch (n) {
                                    case 0:
                                        this.store.loadProfile(string3);
                                        String string8 = String.valueOf(string3);
                                        this.toast("Loaded " + string8);
                                        break;
                                    case 1:
                                        String string9 = String.valueOf(string3);
                                        this.confirm(
                                                "ow:" + string9,
                                                () -> {
                                                    this.store.saveProfile(string3);
                                                    String string14 = String.valueOf(string3);
                                                    this.toast("Overwrote " + string14);
                                                });
                                        break;
                                    case 2:
                                        try {
                                            String string10 =
                                                    String.valueOf(
                                                            this.store.exportProfile(string3));
                                            this.toast("Saved configs/" + string10);
                                        } catch (Exception exception) {
                                            String string11 =
                                                    String.valueOf(exception.getMessage());
                                            this.toast("Export failed: " + string11);
                                        }
                                        break;
                                    case 3:
                                        this.startUpload(string3);
                                        break;
                                    default:
                                        String string12 = String.valueOf(string3);
                                        this.confirm(
                                                "del:" + string12,
                                                () -> {
                                                    this.store.deleteProfile(string3);
                                                    String string14 = String.valueOf(string3);
                                                    this.toast("Deleted " + string14);
                                                });
                                }
                            },
                            bl);
        }

        if (list.isEmpty()) {
            g = this.empty(canvas, f, g, h, "No configs yet. Save your current setup above.");
        }

        g += 8.0F;
        canvas.text(
                "inter-sb", 10.0F, f + 6.0F, g + 10.0F, 17, Theme.a(this.th.accent, 0.9F), "FILES IN CLARITY/CONFIGS");
        g += 26.0F;
        List<Path> list1 = this.store.configFiles();
        int m = 0;

        for (Path path : (Iterable<Path>) list1) {
            String string6 = path.getFileName().toString();
            String string2 = String.valueOf(string6);
            g =
                    this.listRow(
                            canvas,
                            "file:" + string2,
                            f,
                            g,
                            h,
                            l + m++,
                            i,
                            string6,
                            null,
                            new String[] {"Load", "Import"},
                            n -> this.importFile(path, n == 0),
                            false);
        }

        if (list1.isEmpty()) {
            g = this.empty(canvas, f, g, h, "Exported configs and .json files you put in this folder show up here.");
        }

        return g + 10.0F;
    }

    private void importFile(Path path, boolean bl) {
        try {
            String string = this.store.importProfile(path, bl);
            String string5 = bl ? "Loaded " : "Imported ";
            String string2 = String.valueOf(string);
            String string1 = String.valueOf(string5);
            this.toast(string1 + string2);
        } catch (Exception exception) {
            String string6 = String.valueOf(path.getFileName());
            String string4 = String.valueOf(exception.getMessage());
            String string3 = String.valueOf(string6);
            this.toast("Can't load " + string3 + ": " + string4);
        }
    }

    private void pickAndImport() {
        boolean bl =
                this.store.pickConfigFile(
                        path -> {
                            if (path != null) {
                                if (path == ConfigFiles.NO_DIALOG) {
                                    this.openFolder("No file picker here: drop the .json in this folder, then press Load below");
                                } else {
                                    this.importFile(path, true);
                                }
                            }
                        });
        if (!bl) {
            this.openFolder("No file picker here: drop the .json in this folder, then press Load below");
        }
    }

    private void openFolder(String string) {
        this.store.openConfigFolder(
                boolean_ -> {
                    if (boolean_) {
                        this.toast(string != null ? string : "Opened the configs folder");
                    } else {
                        this.store.setClipboard(this.store.configFolderPath());
                        this.toast("Couldn't open a file manager. Folder path copied to clipboard");
                    }
                });
    }

    private float drawGuiPage(Canvas canvas, float f, float g, float h, float i) {
        float j = this.cardR();
        int k = 0;

        for (var entry : GUI_SECTIONS.entrySet()) {
            String string = (String) entry.getKey();
            float l = Anim.easeOutQuart((i - 0.012F * Math.min(k, 8)) / 0.2F);
            canvas.save();
            canvas.alpha(l);
            canvas.translate(0.0F, this.pageSlide ? (1.0F - l) * 6.0F : 0.0F);
            canvas.text(
                    "inter-sb",
                    10.0F,
                    f + 6.0F,
                    g + 10.0F,
                    17,
                    Theme.a(this.th.accent, 0.9F),
                    string.toUpperCase(Locale.ROOT));
            g += 22.0F;
            float m = g;
            var map = this.measured;
            String string2 = String.valueOf(string);
            float n = map.getOrDefault("§gui:" + string2, 120.0F);
            canvas.rect(
                    f,
                    g,
                    h,
                    n,
                    j,
                    Theme.a(Theme.mix(this.th.bg, this.th.text, 0.035F), this.gnum("Card Opacity", 0.62)));
            canvas.stroke(f, g, h, n, j, 1.0F, Theme.a(this.th.border, 0.6F));
            float o =
                    this.drawSettings(
                            canvas,
                            "Click GUI",
                            entry.getValue(),
                            f + 20.0F,
                            g + 6.0F,
                            h - 40.0F);
            if ("Window".equals(string)) {
                String string1 = "Edit layout";
                float p = canvas.textWidth("inter-med", 12.0F, string1) + 34.0F;
                this.button(
                        canvas,
                        "editlayout",
                        f + h - 20.0F - p,
                        o + 4.0F,
                        p,
                        28.0F,
                        string1,
                        false,
                        () -> this.editLayout(true));
                canvas.text("inter", 11.5F, f + 20.0F, o + 18.0F, 17, this.th.muted, "You can also press Right Control.");
                o += 38.0F;
            }

            o += 6.0F;
            map = this.measured;
            String string3 = String.valueOf(string);
            map.put("§gui:" + string3, o - m);
            canvas.restore();
            g = o + 18.0F;
            k++;
        }

        return g;
    }

    private Object friendGet(String string, String string1) {
        if (FriendSettings.isGlobalModule(string)) {
            return FriendManager.setting(string1);
        }

        Friend friend = FriendManager.byKey(string.substring("§friend:".length()));
        return friend == null ? FriendSettings.perFriendDefault(string1) : friend.option(string1);
    }

    private void friendSet(String string, String string1, Object object) {
        if (FriendSettings.isGlobalModule(string)) {
            FriendManager.setSetting(string1, object);
            if ("Online Features".equals(string1) && Boolean.FALSE.equals(object)) {
                this.toast("Online features off: nobody can see you");
            }

            if ("Status".equals(string1) && "Invisible".equals(object)) {
                this.toast("Invisible: not shown, not counted, no requests");
            }
        } else {
            FriendManager.setFriendOption(string.substring("§friend:".length()), string1, object);
        }
    }

    private static boolean friendOnline(Friend friend) {
        return !PresenceClient.confirmed(friend)
                ? false
                : PresenceClient.onlineOnClarity(friend) || Friends.inCurrentServer(friend);
    }

    private String friendStatus(Friend friend) {
        if (!PresenceClient.confirmed(friend)) {
            return PresenceClient.outgoingRequests().stream()
                            .anyMatch(string5 -> string5.equalsIgnoreCase(friend.name()))
                    ? "Request sent · waiting for them to accept"
                    : "Waiting for them to add you back";
        }

        if (Friends.nearby(friend)) {
            return "Nearby";
        }

        if (Friends.inCurrentServer(friend)) {
            return "In your server";
        }

        PresenceClient.Presence presence = PresenceClient.presenceOf(friend);
        if (presence != null && presence.online()) {
            String string =
                    switch (presence.status()) {
                        case "away" ->
                                "Away";
                        case "busy" ->
                                "Busy";
                        default -> "Online";
                    };
            String string4;
            if (presence.server() != null && !presence.server().isEmpty()) {
                String string2 = String.valueOf(presence.server());
                String string1 = String.valueOf(string);
                string4 = string1 + " on " + string2;
            } else {
                String string3 = String.valueOf(string);
                string4 = string3 + " on Clarity";
            }

            return string4;
        } else {
            return friend.hasUuid() ? "Offline" : "Not seen yet";
        }
    }

    private int friendStatusColour(Friend friend) {
        if (!PresenceClient.confirmed(friend)) {
            return Theme.a(this.th.muted, 0.4F);
        }

        if (!Friends.nearby(friend) && !Friends.inCurrentServer(friend)) {
            PresenceClient.Presence presence = PresenceClient.presenceOf(friend);
            if (presence != null && presence.online()) {
                return switch (presence.status()) {
                    case "away" ->
                            -673731;
                    case "busy" ->
                            -43920;
                    default -> -12855686;
                };
            } else {
                return Theme.a(this.th.muted, 0.55F);
            }
        } else {
            return -12855686;
        }
    }

    private float friendLabel(Canvas canvas, float f, float g, String string, String string1) {
        canvas.text(
                "inter-sb", 10.0F, f + 6.0F, g + 10.0F, 17, Theme.a(this.th.accent, 0.9F), string);
        if (string1 != null) {
            float h = canvas.textWidth("inter-sb", 10.0F, string);
            canvas.text("inter-med", 10.0F, f + 14.0F + h, g + 10.0F, 17, this.th.muted, string1);
        }

        return g + 26.0F;
    }

    private void friendAdd(boolean bl) {
        String string = this.nameField.text.trim();
        if (string.isEmpty()) {
            this.toast("Type a name first");
        } else {
            if (bl) {
                String string1 = PresenceClient.sendRequest(string);
                if (string1 != null) {
                    this.toast(string1);
                    return;
                }

                String string2 = String.valueOf(string);
                this.toast("Request sent to " + string2);
            } else {
                switch (FriendManager.add(null, string)) {
                    case ADDED:
                        String string3 = String.valueOf(string);
                        this.toast("Added " + string3 + " to friends");
                        break;
                    case ALREADY:
                        String string4 = String.valueOf(string);
                        this.toast(string4 + " is already a friend");
                        break;
                    default:
                        this.toast("That isn't a valid Minecraft name");
                        return;
                }
            }

            this.nameField.set("");
            this.focused = null;
            this.nameEnter = null;
        }
    }

    private float drawFriends(Canvas canvas, float f, float g, float h, float i) {
        boolean bl = FriendManager.bool("Online Features");
        PresenceClient.State state = PresenceClient.state();
        boolean bl1 = state == PresenceClient.State.CONNECTED;
        float j = 56.0F;
        canvas.rect(
                f,
                g,
                h,
                j,
                this.cardR(),
                Theme.a(Theme.mix(this.th.bg, this.th.accent, 0.08F), 0.7F));
        canvas.stroke(f, g, h, j, this.cardR(), 1.0F, Theme.a(this.th.accent, 0.35F));
        float k = 150.0F;
        canvas.text("inter-med", 11.0F, f + 18.0F, g + 19.0F, 17, this.th.muted, "Clarity network");
        canvas.text(
                "inter-sb",
                13.0F,
                f + 18.0F,
                g + 38.0F,
                17,
                this.th.text,
                this.ellipsize(
                        canvas, "inter-sb", 13.0F, PresenceClient.statusLine(), h - k - 50.0F));
        if (bl) {
            String string = str(this.friendGet("§friends", "Status"), "Online");
            this.dropdown(
                    canvas,
                    "friends/status",
                    f + h - 16.0F - k,
                    g + j / 2.0F,
                    k,
                    FriendSettings.STATUSES,
                    string,
                    string16 -> this.friendSet("§friends", "Status", string16));
        } else {
            this.button(
                    canvas,
                    "friends/on",
                    f + h - 16.0F - k,
                    g + j / 2.0F - 15.0F,
                    k,
                    30.0F,
                    "Turn on",
                    true,
                    () -> this.friendSet("§friends", "Online Features", true));
        }

        g += j + 14.0F;
        g = this.drawFriendsPageTabs(canvas, f, g, h) + 14.0F;
        if ("Messages".equals(this.friendsTab)) {
            float x = this.clipH < 100000.0F ? this.clipY + this.clipH - g - 16.0F : 460.0F;
            float z = Math.max(300.0F, x);
            this.drawMessagesPage(canvas, f, g, h, z);
            return g + z;
        }

        if ("Chat".equals(this.friendsTab)) {
            float w = this.clipH < 100000.0F ? this.clipY + this.clipH - g - 16.0F : 460.0F;
            float y = Math.max(280.0F, w);
            this.drawChatBox(canvas, "page", f, g, h, y, 13.0F);
            return g + y;
        }

        String string13 = "Add friend";
        String string1 = "Send request";
        float l = canvas.textWidth("inter-sb", 12.0F, string13) + 32.0F;
        float m = bl1 ? canvas.textWidth("inter-med", 12.0F, string1) + 30.0F : 0.0F;
        float n = Math.max(140.0F, Math.min(340.0F, h - l - m - 24.0F));
        boolean bl2 = this.focused == this.nameField;
        float o = this.an.to("friendField", bl2 ? 1.0F : 0.0F, 14.0F);
        canvas.rect(
                f,
                g,
                n,
                34.0F,
                this.ctl(1.0F),
                Theme.a(Theme.mix(this.th.bg, this.th.text, 0.05F), 0.85F));
        canvas.stroke(
                f,
                g,
                n,
                34.0F,
                this.ctl(1.0F),
                1.0F,
                Theme.mix(Theme.a(this.th.border, 0.9F), this.th.accent, o));
        String string2 = this.nameField.text;
        canvas.save();
        canvas.scissor(f + 8.0F, g, n - 16.0F, 34.0F);
        canvas.text(
                "inter",
                12.5F,
                f + 13.0F,
                g + 17.0F,
                17,
                string2.isEmpty() && !bl2 ? this.th.muted : this.th.text,
                string2.isEmpty() && !bl2 ? "Minecraft name…" : string2);
        if (bl2) {
            this.caret(canvas, "inter", 12.5F, f + 13.0F, g + 17.0F, this.nameField);
        }

        canvas.restore();
        this.hit(
                f,
                g,
                n,
                34.0F,
                () -> {
                    this.focus(this.nameField, null);
                    this.nameEnter = () -> this.friendAdd(false);
                },
                null);
        this.button(
                canvas,
                "friends/add",
                f + n + 10.0F,
                g + 2.0F,
                l,
                30.0F,
                string13,
                true,
                () -> this.friendAdd(false));
        if (bl1) {
            this.button(
                    canvas,
                    "friends/req",
                    f + n + 20.0F + l,
                    g + 2.0F,
                    m,
                    30.0F,
                    string1,
                    false,
                    () -> this.friendAdd(true));
        }

        g += 50.0F;
        int p = 0;
        List<PresenceClient.Request> list = PresenceClient.incomingRequests();
        if (!list.isEmpty()) {
            g = this.friendLabel(canvas, f, g, "FRIEND REQUESTS", String.valueOf(list.size()));

            for (PresenceClient.Request request :
                    (Iterable<PresenceClient.Request>) list) {
                String string6 = String.valueOf(request.uuid());
                g =
                        this.listRow(
                                canvas,
                                "freq:" + string6,
                                f,
                                g,
                                h,
                                p++,
                                i,
                                request.name(),
                                "WANTS TO BE FRIENDS",
                                new String[] {"Accept", "Decline"},
                                bg -> {
                                    PresenceClient.respond(request, bg == 0);
                                    String string18;
                                    if (bg == 0) {
                                        String string16 = String.valueOf(request.name());
                                        string18 = string16 + " is now your friend";
                                    } else {
                                        String string17 = String.valueOf(request.name());
                                        string18 = "Declined " + string17;
                                    }

                                    this.toast(string18);
                                },
                                true);
            }
        }

        Set<String> set = PresenceClient.outgoingRequests();
        if (!set.isEmpty()) {
            g = this.friendLabel(canvas, f, g, "SENT REQUESTS", String.valueOf(set.size()));

            for (String string3 : (Iterable<String>) set) {
                String string7 = String.valueOf(string3);
                g =
                        this.listRow(
                                canvas,
                                "fout:" + string7,
                                f,
                                g,
                                h,
                                p++,
                                i,
                                string3,
                                "PENDING",
                                new String[] {"Cancel"},
                                bg -> {
                                    PresenceClient.cancelRequest(string3);
                                    String string17 = String.valueOf(string3);
                                    this.toast("Cancelled request to " + string17);
                                },
                                false);
            }
        }

        List<Friend> list1 = FriendManager.sorted(ClickGui::friendOnline);
        int ba = 0;

        for (Friend friend : (Iterable<Friend>) list1) {
            if (friendOnline(friend)) {
                ba++;
            }
        }

        String string8 = String.valueOf(list1.size());
        String string14 = "FRIENDS · " + string8;
        String string15;
        if (list1.isEmpty()) {
            string15 = null;
        } else {
            String string9 = String.valueOf(ba);
            string15 = string9 + " online";
        }

        g = this.friendLabel(canvas, f, g, string14, string15);
        float bb = this.gnum("Card Spacing", 8.0);
        int bc = 0;

        for (Friend friend1 : (Iterable<Friend>) list1) {
            float q = Anim.easeOutQuart((i - 0.007F * Math.min(bc++, 12)) / 0.2F);
            g = this.drawFriendCard(canvas, friend1, f, g, h, q) + bb;
        }

        if (list1.isEmpty()) {
            g = this.empty(canvas, f, g, h, "No friends yet. Type a name above, or middle click a player in game.");
        }

        float bd = this.cardR();
        int be = 0;

        for (var entry : FriendSettings.GLOBAL_SECTIONS.entrySet()) {
            String string4 = (String) entry.getKey();
            float r = Anim.easeOutQuart((i - 0.012F * Math.min(be++, 8)) / 0.2F);
            canvas.save();
            canvas.alpha(r);
            canvas.translate(0.0F, this.pageSlide ? (1.0F - r) * 6.0F : 0.0F);
            float bf = g + 4.0F;
            String string10 = String.valueOf(string4.toUpperCase(Locale.ROOT));
            g = this.friendLabel(canvas, f, bf, string10 + " SETTINGS", null) - 4.0F;
            float s = g;
            var map = this.measured;
            String string11 = String.valueOf(string4);
            float t = map.getOrDefault("§friends:" + string11, 120.0F);
            canvas.rect(
                    f,
                    g,
                    h,
                    t,
                    bd,
                    Theme.a(Theme.mix(this.th.bg, this.th.text, 0.035F), this.gnum("Card Opacity", 0.62)));
            canvas.stroke(f, g, h, t, bd, 1.0F, Theme.a(this.th.border, 0.6F));
            float u =
                    this.drawSettings(
                            canvas,
                            "§friends",
                            entry.getValue(),
                            f + 20.0F,
                            g + 6.0F,
                            h - 40.0F);
            if ("General".equals(string4) && !list1.isEmpty()) {
                String string5 =
                        "frclear".equals(this.confirmId) && this.time - this.confirmAt < 2.5F
                                ? "Click again to remove everyone"
                                : "Remove all friends";
                float v = canvas.textWidth("inter-med", 12.0F, string5) + 34.0F;
                this.button(
                        canvas,
                        "friends/clear",
                        f + h - 20.0F - v,
                        u + 4.0F,
                        v,
                        30.0F,
                        string5,
                        false,
                        () ->
                                this.confirm(
                                        "frclear",
                                        () -> {
                                            FriendManager.clear();
                                            this.toast("Friends list cleared");
                                        }));
                u += 42.0F;
            }

            u += 6.0F;
            map = this.measured;
            String string12 = String.valueOf(string4);
            map.put("§friends:" + string12, u - s);
            canvas.restore();
            g = u + 18.0F;
        }

        return g;
    }

    private float drawFriendCard(Canvas canvas, Friend friend, float f, float g, float h, float i) {
        String string = friend.key();
        String string12 = String.valueOf(string);
        String string1 = "fr:" + string12;
        String string2 = FriendSettings.friendModule(friend);
        float j = 58.0F;
        Anim anim = this.an;
        String string13 = String.valueOf(string1);
        float k =
                anim.to("exp:" + string13, this.expanded.contains(string1) ? 1.0F : 0.0F, 11.0F);
        float l = this.measured.getOrDefault(string1, 0.0F);
        float m = j + l * Anim.ease(k);
        boolean bl = g + m > this.clipY - 4.0F && g < this.clipY + this.clipH + 4.0F;
        if (!bl) {
            return g + m;
        }

        float n = g + (this.pageSlide ? (1.0F - i) * 7.0F : 0.0F);
        anim = this.an;
        String string14 = String.valueOf(string1);
        float o =
                anim.to(
                        "frHover:" + string14,
                        this.in(f, n, h, j) && this.pop == null ? 1.0F : 0.0F,
                        14.0F);
        float p = this.cardR();
        boolean bl1 = friendOnline(friend);
        canvas.save();
        canvas.alpha(i);
        if (this.gbool("Hover Lift", true) && o > 0.01F) {
            canvas.shadow(f, n + 3.0F, h, m, p, 16.0F, Theme.a(-16777216, 0.22F * o));
        }

        int q = Theme.mix(this.th.bg, this.th.text, 0.035F + 0.025F * o);
        canvas.rect(f, n, h, m, p, Theme.a(q, this.gnum("Card Opacity", 0.62)));
        if (friend.favourite()) {
            canvas.gradient(
                    f, n, h * 0.6F, m, p, Theme.a(-670398, 0.08F), Theme.a(-670398, 0.0F), true);
        }

        int s;
        float t;
        float u;
        String string3;
        String string4;
        boolean avatarDrawn;
        label144:
        {
            canvas.stroke(f, n, h, m, p, 1.0F, Theme.a(this.th.border, 0.55F + 0.25F * o));
            int r = FriendManager.nameColour(friend);
            s = r >= 0 ? 0xFF000000 | r : this.th.text;
            t = f + 30.0F;
            u = n + j / 2.0F;
            string3 = friend.displayName();
            string4 =
                    string3.isEmpty()
                            ? "?"
                            : string3.substring(0, 1).toUpperCase(Locale.ROOT);
            canvas.circle(t, u, 15.0F, Theme.a(s, 0.16F));
            String string5 = PresenceClient.avatarFor(friend);
            byte[] b = string5.isEmpty() ? null : DiscordAvatars.bytes(string5);
            if (b != null) {
                String string15 = String.valueOf(string5);
                if (canvas.imageBytes(
                        "pfp:" + string15, b, t - 15.0F, u - 15.0F, 30.0F, 30.0F, 15.0F, i)) {
                    avatarDrawn = true;
                    break label144;
                }
            }

            avatarDrawn = false;
        }

        boolean bl2 = avatarDrawn;
        if (!bl2) {
            canvas.text("inter-sb", 13.0F, t, u, 18, s, string4);
        }

        canvas.ring(t, u, 15.0F, 1.2F, Theme.a(s, 0.55F));
        int v = this.friendStatusColour(friend);
        canvas.circle(t + 11.0F, u + 11.0F, 5.0F, 0xFF000000 | this.th.bg);
        if (bl1) {
            canvas.glow(t + 11.0F, u + 11.0F, 7.0F, Theme.a(v, 0.5F));
        }

        canvas.circle(t + 11.0F, u + 11.0F, 3.4F, v);
        float w = f + 58.0F;
        float x = f + h - 20.0F;
        float y = x - 40.0F;
        float z = x - 8.0F;
        float ba = y - 20.0F - w;
        String string6 = this.ellipsize(canvas, "inter-sb", 14.5F, string3, ba * 0.6F);
        canvas.text("inter-sb", 14.5F, w, n + 22.0F, 17, s, string6);
        float bb = w + canvas.textWidth("inter-sb", 14.5F, string6) + 8.0F;
        if (!string3.equals(friend.name()) && !friend.name().isEmpty()) {
            canvas.text("inter", 11.5F, bb, n + 22.0F, 17, this.th.muted, friend.name());
            bb += canvas.textWidth("inter", 11.5F, friend.name()) + 8.0F;
        }

        if (friend.bool("Protect") && FriendManager.bool("Protect Friends")) {
            String string7 = "PROTECTED";
            float bc = canvas.textWidth("inter-sb", 9.0F, string7) + 12.0F;
            if (bb + bc < y - 8.0F) {
                canvas.rect(
                        bb,
                        n + 22.0F - 8.0F,
                        bc,
                        16.0F,
                        this.soft(8.0F),
                        Theme.a(this.th.accent, 0.14F));
                canvas.text("inter-sb", 9.0F, bb + bc / 2.0F, n + 22.0F, 18, this.th.accent, string7);
            }
        }

        String string26 = this.friendStatus(friend);
        String string27 = friend.str("Notes").trim();
        if (!string27.isEmpty()) {
            String string17 = String.valueOf(string27);
            String string16 = String.valueOf(string26);
            string26 = string16 + "  ·  " + string17;
        }

        canvas.text(
                "inter",
                11.5F,
                w,
                n + 40.0F,
                17,
                bl1 ? Theme.mix(this.th.muted, v, 0.55F) : this.th.muted,
                this.ellipsize(canvas, "inter", 11.5F, string26, y - 16.0F - w));
        this.hit(f, n, h, j, () -> this.toggleExpand(string1), () -> this.toggleExpand(string1));
        boolean bl3 = friend.favourite();
        anim = this.an;
        String string18 = String.valueOf(string1);
        float bd =
                anim.to(
                        "frStar:" + string18,
                        this.in(y - 12.0F, u - 12.0F, 24.0F, 24.0F) ? 1.0F : 0.0F,
                        16.0F);
        Icons.draw(
                canvas,
                "star",
                y,
                u,
                16.0F + 2.0F * bd,
                bl3 ? -670398 : Theme.a(this.th.muted, 0.5F + 0.5F * bd));
        if (bl3) {
            canvas.glow(y, u, 10.0F, Theme.a(-670398, 0.25F));
        }

        this.hit(
                y - 13.0F,
                u - 13.0F,
                26.0F,
                26.0F,
                () -> this.friendSet(string2, "Favourite", !bl3),
                null);
        float be = Anim.ease(k);
        canvas.save();
        canvas.translate(z, u);
        Icons.draw(
                canvas,
                be > 0.5F ? "down" : "chevron",
                0.0F,
                0.0F,
                16.0F,
                Theme.mix(this.th.muted, this.th.accent, be));
        canvas.restore();
        if (k > 0.002F || l == 0.0F) {
            float bf = n + j;
            canvas.save();
            float bg = l * Anim.ease(k);
            canvas.scissor(f, bf, h, Math.max(0.0F, bg));
            float bh = this.clipY;
            float bi = this.clipH;
            float bj = this.clipX;
            float bk = this.clipW;
            this.intersectClip(f, bf, h, bg);
            canvas.alpha(Anim.ease(Math.min(1.0F, k * 1.4F)));
            canvas.line(f + 16.0F, bf, f + h - 16.0F, bf, 1.0F, Theme.a(this.th.border, 0.5F));
            float bm =
                    this.drawSettings(
                            canvas,
                            string2,
                            FriendSettings.PER_FRIEND,
                            f + 20.0F,
                            bf + 8.0F,
                            h - 40.0F);
            float bn = bm + 4.0F;
            float bo = f + 20.0F;
            String string19 = String.valueOf(string);
            boolean bl4 =
                    ("frdel:" + string19).equals(this.confirmId)
                            && this.time - this.confirmAt < 2.5F;
            String string8 = bl4 ? "Click again to remove" : "Remove friend";
            float bp = canvas.textWidth("inter-med", 12.0F, string8) + 30.0F;
            anim = this.an;
            String string20 = String.valueOf(string1);
            float bq =
                    anim.to("frDel:" + string20, this.in(bo, bn, bp, 30.0F) ? 1.0F : 0.0F, 16.0F);
            canvas.rect(
                    bo,
                    bn,
                    bp,
                    30.0F,
                    this.ctl(1.0F),
                    Theme.a(-43920, (bl4 ? 0.3F : 0.1F) + 0.12F * bq));
            canvas.stroke(
                    bo, bn, bp, 30.0F, this.ctl(1.0F), 1.0F, Theme.a(-43920, 0.3F + 0.4F * bq));
            canvas.text(
                    "inter-med",
                    12.0F,
                    bo + bp / 2.0F,
                    bn + 15.0F,
                    18,
                    Theme.mix(-43920, this.th.text, 0.25F),
                    string8);
            this.hit(
                    bo,
                    bn,
                    bp,
                    30.0F,
                    () -> {
                        String string33 = String.valueOf(string);
                        this.confirm(
                                "frdel:" + string33,
                                () -> {
                                    FriendManager.removeByKey(string);
                                    this.expanded.remove(string1);
                                    String string36 = String.valueOf(friend.name());
                                    this.toast("Removed " + string36);
                                });
                    },
                    null);
            bo += bp + 10.0F;
            String string9 = "Reset options";
            float br = canvas.textWidth("inter-med", 12.0F, string9) + 30.0F;
            String string21 = String.valueOf(string);
            this.button(
                    canvas,
                    "frreset:" + string21,
                    bo,
                    bn,
                    br,
                    30.0F,
                    string9,
                    false,
                    () -> {
                        FriendManager.resetFriend(string);
                        String string32 = String.valueOf(friend.name());
                        this.toast(string32 + " reset");
                    });
            bo += br + 10.0F;
            if (PresenceClient.confirmed(friend)) {
                String string10 = "Message";
                float bs = canvas.textWidth("inter-med", 12.0F, string10) + 30.0F;
                String string22 = String.valueOf(string);
                this.button(
                        canvas,
                        "frmsg:" + string22,
                        bo,
                        bn,
                        bs,
                        30.0F,
                        string10,
                        true,
                        () -> this.openDm(friend));
                bo += bs + 10.0F;
            } else if (PresenceClient.state() == PresenceClient.State.CONNECTED) {
                String string28 = "Send request";
                float bt = canvas.textWidth("inter-med", 12.0F, string28) + 30.0F;
                String string23 = String.valueOf(string);
                this.button(
                        canvas,
                        "frreq2:" + string23,
                        bo,
                        bn,
                        bt,
                        30.0F,
                        string28,
                        false,
                        () -> {
                            String string31 =
                                    PresenceClient.sendRequest(
                                            friend.name(),
                                            friend.hasUuid() ? friend.uuid() : null,
                                            false);
                            String string33;
                            if (string31 == null) {
                                String string32 = String.valueOf(friend.name());
                                string33 = "Request sent to " + string32;
                            } else {
                                string33 = string31;
                            }

                            this.toast(string33);
                        });
                bo += bt + 10.0F;
            }

            String string29 = "Copy name";
            float bu = canvas.textWidth("inter-med", 12.0F, string29) + 30.0F;
            String string24 = String.valueOf(string);
            this.button(
                    canvas,
                    "frcopy:" + string24,
                    bo,
                    bn,
                    bu,
                    30.0F,
                    string29,
                    false,
                    () -> {
                        this.store.setClipboard(friend.name());
                        String string31 = String.valueOf(friend.name());
                        this.toast("Copied " + string31);
                    });
            if (friend.hasUuid()) {
                String string11 =
                        new SimpleDateFormat("d MMM yyyy", Locale.ROOT)
                                .format(new Date(friend.addedAt()));
                String string30 = "inter";
                float bv = f + h - 20.0F;
                float bw = bn + 15.0F;
                int bx = Theme.a(this.th.muted, 0.8F);
                String string25 = String.valueOf(string11);
                canvas.text(string30, 10.5F, bv, bw, 20, bx, "Added " + string25);
            }

            bm = bn + 30.0F;
            this.clipX = bj;
            this.clipY = bh;
            this.clipW = bk;
            this.clipH = bi;
            this.measured.put(string1, bm - bf + 14.0F);
            canvas.restore();
        }

        canvas.restore();
        return g + m;
    }

    private void sendDmField() {
        if (this.dmTarget != null) {
            String string = DirectMessages.send(this.dmTarget, this.dmField.text);
            if (string != null) {
                this.toast(string);
            } else {
                this.dmField.set("");

                for (var entry : this.chatScroll.entrySet()) {
                    if (((String) entry.getKey()).startsWith("dm")) {
                        ((float[]) entry.getValue())[1] = 0.0F;
                    }
                }
            }
        }
    }

    private void openDm(Friend friend) {
        if (friend != null && friend.hasUuid()) {
            this.dmTarget = friend.uuid().toLowerCase(Locale.ROOT);
            this.friendsTab = "Messages";
            this.resetScroll();
            this.focus(this.dmField, null);
        }
    }

    private void drawEmojiSuggestions(
            Canvas canvas, TextField textField, float f, float g, float h, float i) {
        String string = Emoji.partialAtEnd(textField.text);
        if (string != null && !textField.text.equals(this.emojiSugDismissed)) {
            if (!string.equals(this.emojiSugQ) || this.emojiSugField != textField) {
                this.emojiSugSel = 0;
                this.emojiSugQ = string;
            }

            this.emojiSugField = textField;
            this.emojiSug = Emoji.search(string, 6);
            if (!this.emojiSug.isEmpty()) {
                this.emojiSugSel = Math.min(this.emojiSugSel, this.emojiSug.size() - 1);
                float j = i - 0.5F;
                float k = j + 13.0F;
                float l = 3.0F;
                float[] m = new float[this.emojiSug.size()];
                float n = 6.0F;
                int o = 0;

                for (int p = 0; p < this.emojiSug.size(); p++) {
                    String string1 = Emoji.bestName((Emoji.Entry) this.emojiSug.get(p), string);
                    String string6 = "inter";
                    String string3 = String.valueOf(string1);
                    m[p] =
                            canvas.textWidth(string6, j, ":" + string3 + ":")
                                    + canvas.textWidth("inter-med", j, string1)
                                    + 18.0F;
                    if (n + m[p] + l > h && o > 0) {
                        break;
                    }

                    n += m[p] + l;
                    o++;
                }

                float w = f;
                float x = g - k - 8.0F;
                float q = n + 3.0F;
                float r = this.an.to("emojiSug", 1.0F, 20.0F);
                canvas.save();
                canvas.alpha(r);
                canvas.shadow(
                        w,
                        x + 2.0F,
                        q,
                        k + 6.0F,
                        this.soft(9.0F),
                        14.0F,
                        Theme.a(-16777216, 0.45F));
                canvas.rect(
                        w,
                        x,
                        q,
                        k + 6.0F,
                        this.soft(9.0F),
                        Theme.a(Theme.mix(this.th.bg, this.th.text, 0.06F), 0.97F));
                canvas.stroke(
                        w,
                        x,
                        q,
                        k + 6.0F,
                        this.soft(9.0F),
                        1.0F,
                        Theme.a(Theme.mix(this.th.border, this.th.accent, 0.3F), 0.9F));
                float s = w + 6.0F;

                for (int t = 0; t < o; t++) {
                    Emoji.Entry entry = (Emoji.Entry) this.emojiSug.get(t);
                    String string2 = Emoji.bestName(entry, string);
                    float u = m[t];
                    boolean bl = t == this.emojiSugSel;
                    boolean bl1 = this.in(s, x + 3.0F, u, k);
                    if (bl || bl1) {
                        canvas.rect(
                                s,
                                x + 3.0F,
                                u,
                                k,
                                this.lay > 0 ? nest(this.soft(9.0F), 3.0F) : this.soft(7.0F),
                                Theme.a(bl ? this.th.accent : this.th.text, bl ? 0.2F : 0.07F));
                    }

                    String string5 = "inter";
                    float y = s + 6.0F;
                    float z = x + 3.0F + k / 2.0F;
                    int ba = this.th.text;
                    String string4 = String.valueOf(string2);
                    float v =
                            canvas.text(string5, j, y, z, 17, ba, ":" + string4 + ":");
                    canvas.text(
                            "inter-med",
                            j,
                            s + 10.0F + v,
                            x + 3.0F + k / 2.0F,
                            17,
                            bl ? this.th.text : Theme.a(this.th.text, 0.75F),
                            string2);
                    Emoji.Entry entry1 = entry;
                    this.hit(s, x + 3.0F, u, k, () -> this.completeEmoji(textField, entry1), null);
                    s += u + l;
                }

                canvas.restore();
            }
        } else {
            if (this.emojiSugField == textField) {
                this.emojiSug = List.of();
            }
        }
    }

    private void completeEmoji(TextField textField, Emoji.Entry entry) {
        String string = Emoji.partialAtEnd(textField.text);
        if (string != null && entry != null) {
            String string1 =
                    textField.text.substring(0, textField.text.length() - string.length() - 1);
            String string3 = String.valueOf(Emoji.bestName(entry, string));
            String string2 = String.valueOf(string1);
            textField.set(string2 + ":" + string3 + ": ");
            this.emojiSug = List.of();
            this.focus(textField, null);
        }
    }

    private boolean emojiKey(int i) {
        if (this.emojiSug.isEmpty() || this.focused == null || this.emojiSugField != this.focused) {
            return false;
        }

        if (Emoji.partialAtEnd(this.focused.text) == null) {
            this.emojiSug = List.of();
            return false;
        }

        switch (i) {
            case 256:
                this.emojiSugDismissed = this.focused.text;
                this.emojiSug = List.of();
                return true;
            case 257:
            case 258:
            case 335:
                this.completeEmoji(
                        this.focused,
                        (Emoji.Entry)
                                this.emojiSug.get(
                                        Math.min(this.emojiSugSel, this.emojiSug.size() - 1)));
                return true;
            case 264:
                this.emojiSugSel = (this.emojiSugSel + 1) % this.emojiSug.size();
                return true;
            case 265:
                this.emojiSugSel =
                        (this.emojiSugSel + this.emojiSug.size() - 1) % this.emojiSug.size();
                return true;
            default:
                return false;
        }
    }

    private void sendChatField() {
        String string = GlobalChat.send(this.chatField.text);
        if (string != null) {
            this.toast(string);
        } else {
            this.chatField.set("");

            for (float[] f : this.chatScroll.values()) {
                f[1] = 0.0F;
            }
        }
    }

    private void mentionInChat(String string) {
        String string1 = this.chatField.text;
        String string3 = String.valueOf(string);
        String string2 = "@" + string3 + " ";
        if (!string1.contains(string2)) {
            TextField textField = this.chatField;
            String string8;
            if (!string1.isEmpty() && !string1.endsWith(" ")) {
                String string7 = String.valueOf(string2);
                String string6 = String.valueOf(string1);
                string8 = string6 + " " + string7;
            } else {
                String string5 = String.valueOf(string2);
                String string4 = String.valueOf(string1);
                string8 = string4 + string5;
            }

            textField.set(string8);
        }

        this.focus(this.chatField, null);
    }

    private static String chatTime(long l) {
        return new SimpleDateFormat("HH:mm", Locale.ROOT).format(new Date(l));
    }

    private void chatHit(
            float f, float g, float h, float i, Runnable runnable, Runnable runnable1) {
        this.hit(f, g, h, i, runnable, runnable1, this.chatWheel);
    }

    private List<String> chatWrap(Canvas canvas, String string, float f, String string1, float g) {
        ArrayList<String> arrayList = new ArrayList<>();
        StringBuilder stringBuilder = new StringBuilder();

        for (String string2 : string1.split(" ")) {
            while (string2.length() > 1 && canvas.textWidth(string, f, string2) > g) {
                if (stringBuilder.length() > 0) {
                    arrayList.add(stringBuilder.toString());
                    stringBuilder.setLength(0);
                }

                int i = 1;
                int j = string2.length() - 1;

                while (i < j) {
                    int k = (i + j + 1) / 2;
                    if (canvas.textWidth(string, f, string2.substring(0, k)) <= g) {
                        i = k;
                    } else {
                        j = k - 1;
                    }
                }

                arrayList.add(string2.substring(0, i));
                string2 = string2.substring(i);
            }

            String string6;
            if (stringBuilder.length() == 0) {
                string6 = string2;
            } else {
                string6 = String.valueOf(stringBuilder);
                String string4 = String.valueOf(string2);
                String string3 = String.valueOf(string6);
                string6 = string3 + " " + string4;
            }

            String string5 = string6;
            if (stringBuilder.length() > 0 && canvas.textWidth(string, f, string5) > g) {
                arrayList.add(stringBuilder.toString());
                stringBuilder.setLength(0);
                stringBuilder.append(string2);
            } else {
                stringBuilder.setLength(0);
                stringBuilder.append(string5);
            }
        }

        if (stringBuilder.length() > 0 || arrayList.isEmpty()) {
            arrayList.add(stringBuilder.toString());
        }

        return arrayList;
    }

    private List<String> chatLines(
            Canvas canvas, GlobalChat.Message message, String string, float f, float g) {
        long l = message.id();
        long m = message.at();
        int i = Math.round(g);
        String string7 = String.valueOf(this.gstr("Font", "Inter"));
        String string6 = String.valueOf(string);
        String string5 = String.valueOf(f);
        String string4 = String.valueOf(i);
        String string3 = String.valueOf(m);
        String string2 = String.valueOf(l);
        String string1 =
                string2
                        + "|"
                        + string3
                        + "|"
                        + string4
                        + "|"
                        + string5
                        + "|"
                        + string6
                        + "|"
                        + string7;
        List<String> list = this.chatWrapCache.get(string1);
        if (list == null) {
            if (this.chatWrapCache.size() > 900) {
                this.chatWrapCache.clear();
            }

            list = this.chatWrap(canvas, string, f, message.text(), g);
            this.chatWrapCache.put(string1, list);
        }

        return list;
    }

    private void drawChatBox(
            Canvas canvas, String string, float f, float g, float h, float i, float j) {
        this.drawChatBox(canvas, string, null, f, g, h, i, j);
    }

    private void drawChatBox(
            Canvas canvas,
            String string,
            String string1,
            float f,
            float g,
            float h,
            float i,
            float j) {
        TextField textField = string1 == null ? this.chatField : this.dmField;
        if (string1 == null) {
            GlobalChat.markRead();
        } else {
            DirectMessages.markRead(string1);
        }

        float k = 12.0F;
        float l = 12.0F;
        float m = 38.0F;
        float n = j * 1.4F;
        canvas.rect(f, g, h, i, k, Theme.a(Theme.mix(this.th.bg, this.th.text, 0.03F), 0.62F));
        canvas.stroke(f, g, h, i, k, 1.0F, Theme.a(this.th.border, 0.55F));
        float o = g + l * 0.6F;
        float p = g + i - m - l * 1.6F;
        float q = Math.max(10.0F, p - o);
        float[] r = this.chatScroll.computeIfAbsent(string, string25 -> new float[3]);
        r[1] = Math.max(0.0F, Math.min(r[2], r[1]));
        Anim anim1 = this.an;
        String string4 = String.valueOf(string);
        r[0] = anim1.to("chatSc:" + string4, r[1], 18.0F);
        this.chatWheel = float1 -> r[1] = Math.max(0.0F, Math.min(r[2], r[1] + float1 * n * 3.0F));
        List<GlobalChat.Message> list = string1 == null ? GlobalChat.messages() : DirectMessages.messages(string1);
        String string2 =
                string1 == null
                        ? GlobalChat.blockedReason()
                        : DirectMessages.blockedReason(string1);
        boolean bl = FriendManager.bool("Show Times");
        float s = f + l + 3.0F;
        float t = h - l * 2.0F - 8.0F;
        canvas.save();
        canvas.scissor(f, o, h, q);
        float u = this.clipX;
        float v = this.clipY;
        float w = this.clipW;
        float x = this.clipH;
        this.intersectClip(f, o, h, q);
        this.chatHit(f, o, h, q, null, null);
        float y = p + r[0];
        float z = 0.0F;

        for (int ba = list.size() - 1; ba >= 0; ba--) {
            GlobalChat.Message message = (GlobalChat.Message) list.get(ba);
            GlobalChat.Message message1 = ba > 0 ? (GlobalChat.Message) list.get(ba - 1) : null;
            boolean bl1 = message.kind() == GlobalChat.Kind.SYSTEM;
            boolean bl2 =
                    !bl1
                            && (message1 == null
                                    || message1.kind() == GlobalChat.Kind.SYSTEM
                                    || !Objects.equals(message1.uuid(), message.uuid())
                                    || message.at() - message1.at() > 180000L);
            float bb = bl1 ? j - 1.0F : j;
            List<String> list1 =
                    this.chatLines(
                            canvas, message, bl1 ? "inter-med" : "inter", bb, bl1 ? t - 6.0F : t);
            float bc = list1.size() * n + (bl2 ? n + 4.0F : 1.0F) + (bl1 ? 4 : 0);
            float bd = y - bc;
            z += bc;
            if (bd < p + 1.0F && y > o - 1.0F) {
                this.drawChatMessage(
                        canvas,
                        string,
                        message,
                        list1,
                        bl2,
                        f + 3.0F,
                        s,
                        bd,
                        h - 6.0F,
                        bc,
                        n,
                        j,
                        bb,
                        bl,
                        string1 != null);
            }

            y = bd;
        }

        r[2] = Math.max(0.0F, z - q + 6.0F);
        if (list.isEmpty()) {
            String string20;
            if (string2 != null) {
                string20 = string2;
            } else if (string1 != null) {
                String string5 = String.valueOf(DirectMessages.displayName(string1));
                string20 = "No messages with " + string5 + " yet.";
            } else {
                string20 = "No messages yet. Say hi!";
            }

            String string13 = string20;
            canvas.text(
                    "inter-med",
                    j,
                    f + h / 2.0F,
                    o + q / 2.0F - 8.0F,
                    18,
                    this.th.muted,
                    this.ellipsize(canvas, "inter-med", j, string13, h - 16.0F));
            if (string2 == null) {
                String string15 = FriendManager.str(string1 == null ? "Chat Prefix" : "DM Prefix").trim();
                if (!string15.isEmpty()) {
                    String string21 = "inter";
                    float bx = j - 1.5F;
                    float cb = f + h / 2.0F;
                    float cc = o + q / 2.0F + 12.0F;
                    int cd = Theme.a(this.th.muted, 0.8F);
                    String string22;
                    if (string1 == null) {
                        String string6 = String.valueOf(string15);
                        string22 = "You can also type " + string6 + "message in Minecraft chat";
                    } else {
                        String string8 =
                                String.valueOf(
                                        DirectMessages.displayName(string1).replace(' ', '_'));
                        String string7 = String.valueOf(string15);
                        string22 = "You can also type " + string7 + string8 + " message in Minecraft chat";
                    }

                    canvas.text(string21, bx, cb, cc, 18, cd, string22);
                }
            }
        }

        this.clipX = u;
        this.clipY = v;
        this.clipW = w;
        this.clipH = x;
        canvas.restore();
        if (r[1] > n) {
            String string14 = "Jump to latest";
            float bm = j - 1.0F;
            float bo = canvas.textWidth("inter-med", bm, string14) + 22.0F;
            float bq = bm + 9.0F;
            float bs = f + h / 2.0F - bo / 2.0F;
            float bu = p - bq - 4.0F;
            boolean bl7 = this.in(bs, bu, bo, bq);
            canvas.shadow(bs, bu + 2.0F, bo, bq, bq / 2.0F, 10.0F, Theme.a(-16777216, 0.4F));
            canvas.rect(bs, bu, bo, bq, bq / 2.0F, Theme.a(this.th.accent, bl7 ? 1.0F : 0.88F));
            Icons.draw(
                    canvas,
                    "down",
                    bs + 10.0F,
                    bu + bq / 2.0F,
                    bm,
                    Theme.onColor(this.th.accent));
            canvas.text(
                    "inter-med",
                    bm,
                    bs + bo / 2.0F + 5.0F,
                    bu + bq / 2.0F,
                    18,
                    Theme.onColor(this.th.accent),
                    string14);
            this.hit(bs, bu, bo, bq, () -> r[1] = 0.0F, null);
        }

        float bk = f + l;
        float bn = g + i - m - l;
        float bp = h - l * 2.0F;
        float br = this.ctl(1.0F);
        if (string2 != null) {
            boolean bl5 =
                    !FriendManager.bool("Online Features")
                            || string1 == null && !FriendManager.bool("Global Chat");
            boolean bl6 = this.in(bk, bn, bp, m);
            canvas.rect(
                    bk,
                    bn,
                    bp,
                    m,
                    br,
                    Theme.a(Theme.mix(this.th.bg, this.th.text, bl5 && bl6 ? 0.09F : 0.05F), 0.8F));
            canvas.stroke(
                    bk,
                    bn,
                    bp,
                    m,
                    br,
                    1.0F,
                    Theme.a(
                            bl5 ? this.th.accent : this.th.border,
                            bl5 ? 0.4F + 0.3F * (bl6 ? 1 : 0) : 0.6F));
            String string18;
            if (bl5) {
                String string9 = String.valueOf(string2);
                string18 = string9 + " · click to turn on";
            } else {
                string18 =
                        PresenceClient.state() == PresenceClient.State.CONNECTED
                                ? string2
                                : PresenceClient.statusLine();
            }

            String string16 = string18;
            canvas.text(
                    "inter-med",
                    j - 0.5F,
                    bk + bp / 2.0F,
                    bn + m / 2.0F,
                    18,
                    bl5 ? this.th.accent : this.th.muted,
                    this.ellipsize(canvas, "inter-med", j - 0.5F, string16, bp - 12.0F));
            if (bl5) {
                this.hit(
                        bk,
                        bn,
                        bp,
                        m,
                        () -> {
                            FriendManager.setSetting("Online Features", true);
                            FriendManager.setSetting("Global Chat", true);
                            this.toast("Global Chat on");
                        },
                        null);
            }
        } else {
            float bt = m;
            float bv = bp - bt - 4.0F;
            boolean bl8 = this.focused == textField;
            Anim anim = this.an;
            String string10 = String.valueOf(string);
            float bw = anim.to("chatF:" + string10, bl8 ? 1.0F : 0.0F, 14.0F);
            canvas.rect(
                    bk, bn, bv, m, br, Theme.a(Theme.mix(this.th.bg, this.th.text, 0.05F), 0.88F));
            canvas.stroke(
                    bk,
                    bn,
                    bv,
                    m,
                    br,
                    1.0F,
                    Theme.mix(Theme.a(this.th.border, 0.9F), this.th.accent, bw));
            if (bw > 0.01F) {
                canvas.shadow(bk, bn, bv, m, br, 12.0F, Theme.a(this.th.accent, 0.2F * bw));
            }

            String string17 = textField.text;
            int be = 256 - string17.length();
            String string3 = be <= 40 ? String.valueOf(be) : null;
            float bf =
                    bv
                            - 16.0F
                            - (string3 != null
                                    ? canvas.textWidth("inter-med", j - 1.5F, string3) + 6.0F
                                    : 0.0F);
            float bg = canvas.textWidth("inter", j, string17);
            float bh = bk + 8.0F - (bl8 ? Math.max(0.0F, bg - bf) : 0.0F);
            canvas.save();
            canvas.scissor(bk + 4.0F, bn, bf + 6.0F, m);
            if (string17.isEmpty() && !bl8) {
                String string19 = "inter";
                float by = bk + 8.0F;
                float bz = bn + m / 2.0F;
                int ca = this.th.muted;
                String string23 = "inter";
                String string24;
                if (string1 != null) {
                    String string11 = String.valueOf(DirectMessages.displayName(string1));
                    string24 = "Message " + string11 + "…";
                } else {
                    string24 = "Message everyone on Clarity…";
                }

                canvas.text(
                        string19,
                        j,
                        by,
                        bz,
                        17,
                        ca,
                        this.ellipsize(canvas, string23, j, string24, bf));
            } else {
                canvas.text("inter", j, bh, bn + m / 2.0F, 17, this.th.text, string17);
                if (bl8) {
                    this.caret(canvas, "inter", j, bh, bn + m / 2.0F, textField);
                }
            }

            canvas.restore();
            if (string3 != null) {
                canvas.text(
                        "inter-med",
                        j - 1.5F,
                        bk + bv - 6.0F,
                        bn + m / 2.0F,
                        20,
                        be < 10 ? -43920 : this.th.muted,
                        string3);
            }

            this.hit(
                    bk,
                    bn,
                    bv,
                    m,
                    () -> {
                        if (string1 != null) {
                            this.dmTarget = string1;
                        }

                        this.focus(textField, null);
                    },
                    null);
            if (bl8) {
                this.drawEmojiSuggestions(canvas, textField, bk, bn, bv, j);
            } else if (this.emojiSugField == textField) {
                this.emojiSug = List.of();
            }

            float bi = bk + bv + 4.0F;
            boolean bl3 = !string17.isBlank();
            boolean bl4 = this.in(bi, bn, bt, m);
            anim = this.an;
            String string12 = String.valueOf(string);
            float bj = anim.to("chatSend:" + string12, bl3 ? 1.0F : 0.0F, 14.0F);
            canvas.rect(
                    bi,
                    bn,
                    bt,
                    m,
                    br,
                    Theme.mix(
                            Theme.a(Theme.mix(this.th.bg, this.th.text, 0.07F), 0.88F),
                            Theme.a(this.th.accent, bl4 ? 1.0F : 0.88F),
                            bj));
            Icons.draw(
                    canvas,
                    "send",
                    bi + bt / 2.0F + 1.0F,
                    bn + m / 2.0F,
                    Math.min(bt * 0.52F, 15.0F),
                    Theme.mix(this.th.muted, Theme.onColor(this.th.accent), bj));
            this.hit(
                    bi,
                    bn,
                    bt,
                    m,
                    () -> {
                        if (string1 != null) {
                            this.dmTarget = string1;
                            this.sendDmField();
                        } else {
                            this.sendChatField();
                        }
                    },
                    null);
        }
    }

    private void drawChatMessage(
            Canvas canvas,
            String string,
            GlobalChat.Message message,
            List<String> list,
            boolean bl,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float l,
            float m,
            boolean bl1,
            boolean bl2) {
        if (message.kind() == GlobalChat.Kind.SYSTEM) {
            float u = h + 2.0F + k / 2.0F;

            for (String string6 : (Iterable<String>) list) {
                canvas.text(
                        "inter-med", m, f + i / 2.0F, u, 18, Theme.a(this.th.muted, 0.9F), string6);
                u += k;
            }
        } else {
            String string5 = String.valueOf(message.id());
            String string4 = String.valueOf(string);
            String string1 = "chatmsg:" + string4 + ":" + string5;
            boolean bl3 = this.pop != null && string1.equals(this.pop.id);
            boolean bl4 = this.in(f, h, i, j);
            if (message.mention()) {
                canvas.rect(f, h, i, j, 3.0F, Theme.a(-670398, bl4 ? 0.14F : 0.09F));
                canvas.rect(f, h + 1.0F, 2.0F, j - 2.0F, 1.0F, Theme.a(-670398, 0.85F));
            } else if (bl4 || bl3) {
                canvas.rect(f, h, i, j, 3.0F, Theme.a(this.th.text, bl3 ? 0.07F : 0.04F));
            }

            this.chatHit(
                    f,
                    h,
                    i,
                    j,
                    null,
                    () -> {
                        if (bl2) {
                            this.dmMenu(string1, message, f, h, i, j);
                        } else {
                            this.openChatMenu(string1, message, f, h, i, j);
                        }
                    });
            float n = h + (bl ? 4 : 0);
            if (bl) {
                int o = 0xFF000000 | GlobalChat.nameColour(message);
                String string2 = message.name();
                float p = canvas.textWidth("inter-sb", l, string2);
                boolean bl5 = this.in(g - 2.0F, n, p + 4.0F, k);
                canvas.text("inter-sb", l, g, n + k / 2.0F, 17, o, string2);
                if (GlobalChat.isAdmin(message)) {
                    canvas.text("inter-sb", l, g + 0.6F, n + k / 2.0F, 17, o, string2);
                }

                if (bl5) {
                    canvas.line(
                            g,
                            n + k / 2.0F + l * 0.62F,
                            g + p,
                            n + k / 2.0F + l * 0.62F,
                            1.0F,
                            Theme.a(o, 0.6F));
                }

                float q = g + p + 5.0F;
                boolean bl6 =
                        !bl2
                                && message.kind() == GlobalChat.Kind.USER
                                && FriendManager.get(message.uuid(), message.name()) != null;
                if (message.kind() == GlobalChat.Kind.SELF || bl6) {
                    String string3 = message.kind() == GlobalChat.Kind.SELF ? "you" : "friend";
                    float r = Math.max(7.0F, l - 3.0F);
                    float s = canvas.textWidth("inter-sb", r, string3) + 8.0F;
                    float t = r + 4.0F;
                    canvas.rect(q, n + k / 2.0F - t / 2.0F, s, t, t / 2.0F, Theme.a(o, 0.16F));
                    canvas.text("inter-sb", r, q + s / 2.0F, n + k / 2.0F, 18, o, string3);
                    q += s + 5.0F;
                }

                if (bl1) {
                    canvas.text(
                            "inter",
                            l - 2.0F,
                            q,
                            n + k / 2.0F + 0.5F,
                            17,
                            Theme.a(this.th.muted, 0.75F),
                            chatTime(message.at()));
                }

                if (message.kind() != GlobalChat.Kind.SELF && !bl2) {
                    this.chatHit(
                            g - 2.0F,
                            n,
                            p + 4.0F,
                            k,
                            () -> this.openChatMenu(string1, message, f, h, i, j),
                            () -> this.openChatMenu(string1, message, f, h, i, j));
                }

                n += k;
            } else if (bl4 && bl1) {
                canvas.text(
                        "inter",
                        l - 2.0F,
                        f + i - 4.0F,
                        n + k / 2.0F,
                        20,
                        Theme.a(this.th.muted, 0.7F),
                        chatTime(message.at()));
            }

            int v =
                    message.kind() == GlobalChat.Kind.SELF
                            ? Theme.a(this.th.text, 0.9F)
                            : this.th.text;

            for (String string7 : (Iterable<String>) list) {
                canvas.text("inter", m, g, n + k / 2.0F, 17, v, string7);
                n += k;
            }
        }
    }

    private void dmMenu(
            String string, GlobalChat.Message message, float f, float g, float h, float i) {
        if (this.pop != null && string.equals(this.pop.id)) {
            this.pop = null;
        } else {
            float j = 180.0F;
            this.openList(
                    string,
                    f + h - j,
                    g,
                    j,
                    i,
                    j,
                    List.of("Copy message"),
                    "",
                    string1 -> {
                        this.store.setClipboard(message.text());
                        this.toast("Copied");
                    });
        }
    }

    private void openChatMenu(
            String string, GlobalChat.Message message, float f, float g, float h, float i) {
        if (this.pop != null && string.equals(this.pop.id)) {
            this.pop = null;
        } else {
            boolean bl = message.kind() == GlobalChat.Kind.SELF;
            Friend friend = bl ? null : FriendManager.get(message.uuid(), message.name());
            boolean bl1 = friend != null && PresenceClient.confirmed(friend);
            boolean bl2 = PresenceClient.state() == PresenceClient.State.CONNECTED;
            ArrayList<String> arrayList = new ArrayList<>();
            if (!bl) {
                if (bl1) {
                    arrayList.add("Open in DM");
                } else if (friend != null) {
                    arrayList.add("DM (once they add you back)");
                }

                if (friend == null) {
                    arrayList.add("Add friend");
                } else if (!bl1 && bl2) {
                    arrayList.add("Resend friend request");
                }

                arrayList.add("Mention");
                arrayList.add("Hide their messages");
            }

            arrayList.add("Copy message");
            if (!bl) {
                arrayList.add("Copy name");
            }

            if (GlobalChat.isAdmin()) {
                arrayList.add("Delete (mod)");
                if (!bl) {
                    arrayList.add("Mute 10 min (mod)");
                    arrayList.add("Mute 1 day (mod)");
                }
            }

            float j = 220.0F;
            this.openList(
                    string,
                    f + h - j,
                    g,
                    j,
                    i,
                    j,
                    arrayList,
                    "",
                    string1 -> {
                        switch ((String) string1) {
                            case "Open in DM":
                                this.openDm(FriendManager.get(message.uuid(), message.name()));
                                break;
                            case "DM (once they add you back)":
                                String string3 = String.valueOf(message.name());
                                this.toast(string3 + " has to add you back before you can DM them");
                                break;
                            case "Add friend":
                                FriendManager.add(message.uuid(), message.name());
                                String string11 =
                                        bl2
                                                ? PresenceClient.sendRequest(
                                                        message.name(), message.uuid(), true)
                                                : null;
                                String string12;
                                if (string11 == null) {
                                    string12 = message.name();
                                    String string5 = String.valueOf(bl2 ? ", request sent" : "");
                                    String string4 = String.valueOf(string12);
                                    string12 = "Added " + string4 + string5;
                                } else {
                                    string12 = message.name();
                                    String string7 = String.valueOf(string11);
                                    String string6 = String.valueOf(string12);
                                    string12 = "Added " + string6 + " (" + string7 + ")";
                                }

                                this.toast(string12);
                                break;
                            case "Resend friend request":
                                String string2 =
                                        PresenceClient.sendRequest(
                                                message.name(), message.uuid(), false);
                                String string13;
                                if (string2 == null) {
                                    String string8 = String.valueOf(message.name());
                                    string13 = "Request sent to " + string8;
                                } else {
                                    string13 = string2;
                                }

                                this.toast(string13);
                                break;
                            case "Mention":
                                this.mentionInChat(message.name());
                                break;
                            case "Hide their messages":
                                GlobalChat.setHidden(message.uuid(), message.name(), true);
                                String string9 = String.valueOf(message.name());
                                this.toast("Hid " + string9 + " (undo in chat settings)");
                                break;
                            case "Copy message":
                                this.store.setClipboard(message.text());
                                this.toast("Copied");
                                break;
                            case "Copy name":
                                this.store.setClipboard(message.name());
                                String string10 = String.valueOf(message.name());
                                this.toast("Copied " + string10);
                                break;
                            case "Delete (mod)":
                                GlobalChat.delete(message);
                                break;
                            case "Mute 10 min (mod)":
                                GlobalChat.mute(message, 10);
                                break;
                            case "Mute 1 day (mod)":
                                GlobalChat.mute(message, 1440);

                            default:
                                break;
                        }
                    });
        }
    }

    private float drawFriendsPageTabs(Canvas canvas, float f, float g, float h) {
        float i = 34.0F;
        float j = 128.0F;
        float k = j * PAGE_TABS.length;
        canvas.rect(
                f, g, k, i, i / 2.0F, Theme.a(Theme.mix(this.th.bg, this.th.text, 0.05F), 0.8F));
        canvas.stroke(f, g, k, i, i / 2.0F, 1.0F, Theme.a(this.th.border, 0.6F));
        int l = Math.max(0, Arrays.asList(PAGE_TABS).indexOf(this.friendsTab));
        float m = this.an.to("frPageTab", f + l * j, 16.0F);
        canvas.shadow(
                m + 3.0F,
                g + 3.0F,
                j - 6.0F,
                i - 6.0F,
                this.lay > 0 ? nest(i / 2.0F, 3.0F) : this.soft((i - 6.0F) / 2.0F),
                10.0F,
                Theme.a(this.th.accent, 0.3F));
        canvas.gradient(
                m + 3.0F,
                g + 3.0F,
                j - 6.0F,
                i - 6.0F,
                this.lay > 0 ? nest(i / 2.0F, 3.0F) : this.soft((i - 6.0F) / 2.0F),
                this.th.accent,
                this.th.accent2,
                true);

        for (int n = 0; n < PAGE_TABS.length; n++) {
            String string = PAGE_TABS[n];
            float o = f + n * j;
            boolean bl = n == l;
            Anim anim = this.an;
            String string1 = String.valueOf(string);
            float p = anim.to("frPageTabH:" + string1, !bl && this.in(o, g, j, i) ? 1.0F : 0.0F, 16.0F);
            int q = bl ? Theme.onColor(this.th.accent) : Theme.mix(this.th.muted, this.th.text, p);
            Icons.draw(
                    canvas,
                    "Chat".equals(string)
                            ? "chat"
                            : ("Messages".equals(string) ? "send" : "Friends"),
                    o + 26.0F,
                    g + i / 2.0F,
                    14.0F,
                    q);
            canvas.text("inter-sb", 12.5F, o + 40.0F, g + i / 2.0F, 17, q, string);
            int r =
                    "Chat".equals(string)
                            ? (bl ? 0 : GlobalChat.unread())
                            : ("Messages".equals(string)
                                    ? DirectMessages.totalUnread()
                                    : PresenceClient.incomingRequests().size());
            if (r > 0) {
                this.badge(
                        canvas,
                        o + 44.0F + canvas.textWidth("inter-sb", 12.5F, string),
                        g + i / 2.0F,
                        10.0F,
                        r);
            }

            this.hit(
                    o,
                    g,
                    j,
                    i,
                    () -> {
                        if (!string.equals(this.friendsTab)) {
                            this.friendsTab = string;
                            this.resetScroll();
                        }
                    },
                    null);
        }

        if ("Chat".equals(this.friendsTab)) {
            String string3 = FriendManager.str("Chat Prefix").trim();
            String string5;
            if (string3.isEmpty()) {
                string5 = "Everyone on Clarity, in one room";
            } else {
                String string2 = String.valueOf(string3);
                string5 = "In game: start a chat message with " + string2;
            }

            String string4 = string5;
            canvas.text(
                    "inter",
                    11.5F,
                    f + h,
                    g + i / 2.0F,
                    20,
                    this.th.muted,
                    this.ellipsize(canvas, "inter", 11.5F, string4, h - k - 20.0F));
        }

        return g + i;
    }

    private boolean dmValid(String string) {
        if (string == null) {
            return false;
        }

        for (DirectMessages.Conversation conversation : DirectMessages.conversations()) {
            if (conversation.uuid().equals(string)) {
                return true;
            }
        }

        return false;
    }

    private int nameColourOf(String string) {
        Friend friend = FriendManager.get(string, null);
        int i = friend == null ? -1 : FriendManager.nameColour(friend);
        return i >= 0 ? 0xFF000000 | i : this.th.text;
    }

    private void drawMessagesPage(Canvas canvas, float f, float g, float h, float i) {
        List<DirectMessages.Conversation> list = DirectMessages.conversations();
        if (!this.dmValid(this.dmTarget)) {
            this.dmTarget =
                    list.isEmpty() ? null : ((DirectMessages.Conversation) list.get(0)).uuid();
        }

        float j = Math.min(250.0F, h * 0.32F);
        canvas.rect(
                f,
                g,
                j,
                i,
                this.cardR(),
                Theme.a(Theme.mix(this.th.bg, this.th.text, 0.03F), 0.62F));
        canvas.stroke(f, g, j, i, this.cardR(), 1.0F, Theme.a(this.th.border, 0.55F));
        canvas.save();
        canvas.scissor(f, g, j, i);
        float k = this.clipX;
        float l = this.clipY;
        float m = this.clipW;
        float n = this.clipH;
        this.intersectClip(f, g, j, i);
        float o = g + 6.0F;
        float p = 52.0F;
        if (list.isEmpty()) {
            for (String string : this.wrap(canvas, "inter-med", 12.0F, "No one to message yet. You can DM friends once they've added you back.", j - 30.0F)) {
                canvas.text("inter-med", 12.0F, f + j / 2.0F, o + 30.0F, 18, this.th.muted, string);
                o += 18.0F;
            }
        }

        for (DirectMessages.Conversation conversation :
                (Iterable<DirectMessages.Conversation>) list) {
            boolean bl = conversation.uuid().equals(this.dmTarget);
            Anim anim = this.an;
            String string3 = String.valueOf(conversation.uuid());
            float q =
                    anim.to(
                            "dmc:" + string3,
                            this.in(f + 6.0F, o, j - 12.0F, p) && !bl ? 1.0F : 0.0F,
                            16.0F);
            if (bl) {
                canvas.gradient(
                        f + 6.0F,
                        o,
                        j - 12.0F,
                        p,
                        this.lay > 0 ? nest(this.cardR(), 6.0F) : this.soft(10.0F),
                        Theme.a(this.th.accent, 0.22F),
                        Theme.a(this.th.accent2, 0.08F),
                        true);
            } else if (q > 0.01F) {
                canvas.rect(
                        f + 6.0F,
                        o,
                        j - 12.0F,
                        p,
                        this.lay > 0 ? nest(this.cardR(), 6.0F) : this.soft(10.0F),
                        Theme.a(this.th.text, 0.05F * q));
            }

            int r = this.nameColourOf(conversation.uuid());
            float s = f + 30.0F;
            float t = o + p / 2.0F;
            canvas.circle(s, t, 15.0F, Theme.a(r, 0.16F));
            canvas.ring(s, t, 15.0F, 1.2F, Theme.a(r, 0.55F));
            canvas.text(
                    "inter-sb",
                    13.0F,
                    s,
                    t,
                    18,
                    r,
                    conversation.name().isEmpty()
                            ? "?"
                            : conversation.name().substring(0, 1).toUpperCase(Locale.ROOT));
            Friend friend = FriendManager.get(conversation.uuid(), null);
            if (friend != null) {
                int u = this.friendStatusColour(friend);
                canvas.circle(s + 11.0F, t + 11.0F, 5.0F, 0xFF000000 | this.th.bg);
                canvas.circle(s + 11.0F, t + 11.0F, 3.4F, u);
            }

            float ba = f + 54.0F;
            float v = j - 54.0F - 14.0F - (conversation.unread() > 0 ? 26 : 0);
            canvas.text(
                    "inter-sb",
                    13.0F,
                    ba,
                    o + 19.0F,
                    17,
                    bl ? this.th.text : r,
                    this.ellipsize(canvas, "inter-sb", 13.0F, conversation.name(), v));
            String string1 =
                    conversation.lastText().isEmpty()
                            ? (friend != null ? this.friendStatus(friend) : "")
                            : conversation.lastText();
            canvas.text(
                    "inter",
                    11.5F,
                    ba,
                    o + 36.0F,
                    17,
                    conversation.unread() > 0 ? this.th.text : this.th.muted,
                    this.ellipsize(canvas, "inter", 11.5F, string1, v));
            if (conversation.unread() > 0) {
                this.badge(canvas, f + j - 38.0F, o + p / 2.0F, 10.0F, conversation.unread());
            }

            String string2 = conversation.uuid();
            this.hit(
                    f + 6.0F,
                    o,
                    j - 12.0F,
                    p,
                    () -> {
                        this.dmTarget = string2;
                        this.focus(this.dmField, null);
                    },
                    null);
            o += p + 4.0F;
        }

        this.clipX = k;
        this.clipY = l;
        this.clipW = m;
        this.clipH = n;
        canvas.restore();
        float w = f + j + 14.0F;
        float x = h - j - 14.0F;
        if (this.dmTarget == null) {
            canvas.rect(
                    w,
                    g,
                    x,
                    i,
                    this.cardR(),
                    Theme.a(Theme.mix(this.th.bg, this.th.text, 0.03F), 0.62F));
            canvas.stroke(w, g, x, i, this.cardR(), 1.0F, Theme.a(this.th.border, 0.55F));
            canvas.text("inter-med", 13.0F, w + x / 2.0F, g + i / 2.0F, 18, this.th.muted, "Pick a friend to message");
        } else {
            Friend friend1 = FriendManager.get(this.dmTarget, null);
            int y = this.nameColourOf(this.dmTarget);
            canvas.text(
                    "inter-sb",
                    15.0F,
                    w + 4.0F,
                    g + 13.0F,
                    17,
                    y,
                    DirectMessages.displayName(this.dmTarget));
            if (friend1 != null) {
                float z =
                        canvas.textWidth(
                                "inter-sb", 15.0F, DirectMessages.displayName(this.dmTarget));
                canvas.circle(w + 14.0F + z, g + 13.0F, 3.4F, this.friendStatusColour(friend1));
                canvas.text(
                        "inter",
                        11.5F,
                        w + 22.0F + z,
                        g + 13.0F,
                        17,
                        this.th.muted,
                        this.ellipsize(
                                canvas, "inter", 11.5F, this.friendStatus(friend1), x - z - 40.0F));
            }

            this.drawChatBox(canvas, "dm:page", this.dmTarget, w, g + 30.0F, x, i - 30.0F, 13.0F);
        }
    }

    private void badge(Canvas canvas, float f, float g, float h, int i) {
        String string = i > 99 ? "99+" : String.valueOf(i);
        float j = h + 4.0F;
        float k = Math.max(j, canvas.textWidth("inter-sb", h, string) + 8.0F);
        canvas.rect(f, g - j / 2.0F, k, j, j / 2.0F, -43920);
        canvas.text("inter-sb", h, f + k / 2.0F, g, 18, -1, string);
    }

    private boolean typingField(TextField textField) {
        return this.api.field(textField)
                || textField == this.nameField
                || textField == this.addField
                || textField == this.chatField
                || textField == this.dmField
                || textField == this.cfgName
                || textField == this.cfgDesc
                || textField == this.cfgServer
                || textField == this.cfgCode
                || textField == this.cfgSearch;
    }

    static String ago(long l) {
        long m = Math.max(0L, (System.currentTimeMillis() - l) / 1000L);
        if (m < 60L) {
            return "just now";
        } else if (m < 3600L) {
            String string = String.valueOf(m / 60L);
            return string + "m ago";
        } else if (m < 86400L) {
            String string1 = String.valueOf(m / 3600L);
            return string1 + "h ago";
        } else if (m < 2592000L) {
            String string2 = String.valueOf(m / 86400L);
            return string2 + "d ago";
        } else {
            return new SimpleDateFormat("d MMM yyyy", Locale.ROOT).format(new Date(l));
        }
    }

    static String compact(int i) {
        if (i < 1000) {
            return String.valueOf(i);
        }

        if (i < 10000) {
            return String.format(Locale.ROOT, "%.1fk", i / 1000.0F);
        }

        String string = String.valueOf(i / 1000);
        return string + "k";
    }

    private void cloudToast(CloudConfigs.Result result) {
        this.toast(result.error() != null ? result.error() : result.message());
    }

    private void cloudTick(boolean bl, boolean bl1) {
        if (CloudConfigs.available()) {
            long l = System.currentTimeMillis();
            if (bl
                    && !CloudConfigs.MINE.loading
                    && (CloudConfigs.MINE.loadedAt == 0L
                            || l - CloudConfigs.MINE.loadedAt > 60000L)) {
                CloudConfigs.refreshMine();
            }

            if (bl1) {
                String string = this.cfgSearch.text.trim();
                if (!string.equals(this.searchSeen)) {
                    this.searchSeen = string;
                    this.searchEditAt = this.time;
                }

                if (!string.equals(CloudConfigs.query) && this.time - this.searchEditAt > 0.35F) {
                    CloudConfigs.query = string;
                    CloudConfigs.refreshBrowse(false);
                } else if (!CloudConfigs.BROWSE.loading
                        && (CloudConfigs.BROWSE.loadedAt == 0L
                                || l - CloudConfigs.BROWSE.loadedAt > 60000L)) {
                    CloudConfigs.refreshBrowse(false);
                }
            }
        }
    }

    private List<String> uploadSources() {
        ArrayList<String> arrayList = new ArrayList<>();
        arrayList.add("Current setup");
        arrayList.addAll(this.store.profiles());
        return arrayList;
    }

    private void doUpload() {
        String string =
                this.uploadSources().contains(this.uploadSource) ? this.uploadSource : "Current setup";
        boolean bl = "Current setup".equals(string);
        String string1 = this.cfgName.text.trim();
        if (string1.isEmpty()) {
            string1 =
                    bl
                            ? (this.store.activeProfile().isEmpty()
                                    ? ""
                                    : this.store.activeProfile())
                            : string;
        }

        if (string1.isEmpty()) {
            this.toast("Give the config a name");
            this.focus(this.cfgName, null);
        } else {
            JsonObject jsonObject =
                    bl ? CloudConfigs.currentSnapshot() : CloudConfigs.profileSnapshot(string);
            String string2 =
                    bl
                            ? (this.store.activeProfile().isEmpty()
                                    ? null
                                    : this.store.activeProfile())
                            : string;
            String string3 = string1;
            CloudConfigs.upload(
                    string3,
                    this.cfgDesc.text.trim(),
                    this.uploadVisibility,
                    this.cfgServer.text.trim(),
                    jsonObject,
                    string2,
                    null,
                    result -> {
                        this.cloudToast(result);
                        if (result.error() == null) {
                            this.cfgName.set("");
                            this.cfgDesc.set("");
                            this.cfgServer.set("");
                        }
                    });
            String string4 = String.valueOf(string3);
            this.toast("Uploading " + string4 + "…");
        }
    }

    private void updateCloud(CloudConfigs.Meta meta) {
        String string = CloudConfigs.profileFor(meta.id());
        JsonObject jsonObject = string != null ? CloudConfigs.profileSnapshot(string) : null;
        if (jsonObject == null) {
            jsonObject = CloudConfigs.currentSnapshot();
            string = this.store.activeProfile().isEmpty() ? null : this.store.activeProfile();
        }

        CloudConfigs.upload(
                null, null, null, null, jsonObject, string, meta.id(), this::cloudToast);
    }

    private void loadCode() {
        String string = this.cfgCode.text.trim();
        if (string.isEmpty()) {
            this.toast("Type a config code");
            this.focus(this.cfgCode, null);
        } else {
            CloudConfigs.load(
                    string,
                    true,
                    result -> {
                        this.cloudToast(result);
                        if (result.error() == null) {
                            this.cfgCode.set("");
                        }
                    });
        }
    }

    private void startUpload(String string) {
        this.uploadSource = string;
        this.cfgName.set(string);
        this.profilesTab = "My Cloud";
        this.resetScroll();
        this.toast("Pick a visibility, then Upload");
    }

    private void copyCode(CloudConfigs.Meta meta) {
        this.store.setClipboard(meta.id());
        String string = String.valueOf(meta.id());
        this.toast("Copied code " + string);
    }

    float pillTabs(
            Canvas canvas,
            String string,
            float f,
            float g,
            String[] strings,
            String[] strings1,
            String string1,
            int[] i,
            Consumer<String> consumer) {
        float h = 34.0F;
        float[] j = new float[strings.length];
        float k = 0.0F;

        for (int l = 0; l < strings.length; l++) {
            j[l] = canvas.textWidth("inter-sb", 12.5F, strings[l]) + 62.0F;
            k += j[l];
        }

        canvas.rect(
                f, g, k, h, h / 2.0F, Theme.a(Theme.mix(this.th.bg, this.th.text, 0.05F), 0.8F));
        canvas.stroke(f, g, k, h, h / 2.0F, 1.0F, Theme.a(this.th.border, 0.6F));
        int t = Math.max(0, Arrays.asList(strings).indexOf(string1));
        float m = f;

        for (int n = 0; n < t; n++) {
            m += j[n];
        }

        Anim anim = this.an;
        String string4 = String.valueOf(string);
        float u = anim.to(string4 + ":x", m, 16.0F);
        anim = this.an;
        String string5 = String.valueOf(string);
        float o = anim.to(string5 + ":w", j[t], 16.0F);
        canvas.shadow(
                u + 3.0F,
                g + 3.0F,
                o - 6.0F,
                h - 6.0F,
                this.lay > 0 ? nest(h / 2.0F, 3.0F) : this.soft((h - 6.0F) / 2.0F),
                10.0F,
                Theme.a(this.th.accent, 0.3F));
        canvas.gradient(
                u + 3.0F,
                g + 3.0F,
                o - 6.0F,
                h - 6.0F,
                this.lay > 0 ? nest(h / 2.0F, 3.0F) : this.soft((h - 6.0F) / 2.0F),
                this.th.accent,
                this.th.accent2,
                true);
        float p = f;

        for (int q = 0; q < strings.length; q++) {
            String string2 = strings[q];
            boolean bl = q == t;
            anim = this.an;
            String string7 = String.valueOf(string2);
            String string6 = String.valueOf(string);
            float r =
                    anim.to(
                            string6 + ":h:" + string7,
                            !bl && this.in(p, g, j[q], h) ? 1.0F : 0.0F,
                            16.0F);
            int s = bl ? Theme.onColor(this.th.accent) : Theme.mix(this.th.muted, this.th.text, r);
            Icons.draw(canvas, strings1[q], p + 24.0F, g + h / 2.0F, 14.0F, s);
            canvas.text("inter-sb", 12.5F, p + 38.0F, g + h / 2.0F, 17, s, string2);
            if (i != null && i[q] > 0) {
                this.badge(
                        canvas,
                        p + 42.0F + canvas.textWidth("inter-sb", 12.5F, string2),
                        g + h / 2.0F,
                        10.0F,
                        i[q]);
            }

            String string3 = string2;
            this.hit(p, g, j[q], h, () -> consumer.accept(string3), null);
            p += j[q];
        }

        return g + h;
    }

    void inputBox(
            Canvas canvas,
            String string,
            TextField textField,
            float f,
            float g,
            float h,
            float i,
            String string1) {
        boolean bl = this.focused == textField;
        Anim anim = this.an;
        String string3 = String.valueOf(string);
        float j = anim.to("ib:" + string3, bl ? 1.0F : 0.0F, 14.0F);
        canvas.rect(
                f,
                g,
                h,
                i,
                this.ctl(1.0F),
                Theme.a(Theme.mix(this.th.bg, this.th.text, 0.05F), 0.85F));
        canvas.stroke(
                f,
                g,
                h,
                i,
                this.ctl(1.0F),
                1.0F,
                Theme.mix(Theme.a(this.th.border, 0.9F), this.th.accent, j));
        String string2 = textField.text;
        float k = h - 22.0F;
        float l = canvas.textWidth("inter", 12.5F, string2);
        float m = f + 12.0F - (bl ? Math.max(0.0F, l - k) : 0.0F);
        canvas.save();
        canvas.scissor(f + 6.0F, g, h - 12.0F, i);
        if (string2.isEmpty() && !bl) {
            canvas.text(
                    "inter",
                    12.5F,
                    f + 12.0F,
                    g + i / 2.0F,
                    17,
                    this.th.muted,
                    this.ellipsize(canvas, "inter", 12.5F, string1, k));
        } else {
            canvas.text("inter", 12.5F, m, g + i / 2.0F, 17, this.th.text, string2);
            if (bl) {
                this.caret(canvas, "inter", 12.5F, m, g + i / 2.0F, textField);
            }
        }

        canvas.restore();
        this.hit(f, g, h, i, () -> this.focus(textField, null), null);
    }

    private float cloudUnavailable(Canvas canvas, float f, float g, float h) {
        String string = CloudConfigs.unavailableReason();
        float i = 64.0F;
        canvas.rect(
                f,
                g,
                h,
                i,
                this.cardR(),
                Theme.a(Theme.mix(this.th.bg, this.th.accent, 0.06F), 0.7F));
        canvas.stroke(f, g, h, i, this.cardR(), 1.0F, Theme.a(this.th.border, 0.6F));
        Icons.draw(canvas, "cloud", f + 30.0F, g + i / 2.0F, 20.0F, this.th.muted);
        canvas.text(
                "inter-sb",
                13.5F,
                f + 54.0F,
                g + 24.0F,
                17,
                this.th.text,
                this.ellipsize(canvas, "inter-sb", 13.5F, string == null ? "" : string, h - 200.0F));
        String string2 = "inter";
        float j = f + 54.0F;
        float k = g + 43.0F;
        int l = this.th.muted;
        String string3 = "inter";
        String string1 = String.valueOf(PresenceClient.statusLine());
        canvas.text(
                string2,
                11.5F,
                j,
                k,
                17,
                l,
                this.ellipsize(canvas, string3, 11.5F, "Online configs use your Clarity connection. " + string1, h - 200.0F));
        if (!FriendManager.bool("Online Features")) {
            this.button(
                    canvas,
                    "cloud/on",
                    f + h - 136.0F,
                    g + i / 2.0F - 15.0F,
                    120.0F,
                    30.0F,
                    "Turn on",
                    true,
                    () -> FriendManager.setSetting("Online Features", true));
        }

        return g + i + 14.0F;
    }

    private float sectionLabel(Canvas canvas, float f, float g, String string, String string1) {
        return this.friendLabel(canvas, f, g, string, string1);
    }

    private float drawProfilesPage(Canvas canvas, float f, float g, float h, float i) {
        int[] j = new int[] {0, 0, 0};
        g =
                this.pillTabs(
                        canvas,
                        "profTabs",
                        f,
                        g,
                        PROFILE_TABS,
                        PROFILE_TAB_ICONS,
                        this.profilesTab,
                        j,
                        string9 -> {
                            if (!string9.equals(this.profilesTab)) {
                                this.profilesTab = string9;
                                this.resetScroll();
                            }
                        });
        if ("Browse".equals(this.profilesTab)) {
            String string = this.cfgSearch.text.trim();
            String string6;
            if (CloudConfigs.BROWSE.loading) {
                string6 = "Searching…";
            } else {
                int k = CloudConfigs.BROWSE.total;
                String string3 = String.valueOf(CloudConfigs.BROWSE.total == 1 ? "" : "s");
                String string2 = String.valueOf(k);
                string6 = string2 + " config" + string3;
            }

            String string1 = string6;
            String string7 = "inter";
            float l = f + h;
            float m = g - 17.0F;
            int n = this.th.muted;
            String string8;
            if (string.isEmpty()) {
                string8 = string1;
            } else {
                String string5 = String.valueOf(string);
                String string4 = String.valueOf(string1);
                string8 = string4 + " for “" + string5 + "”";
            }

            canvas.text(string7, 11.5F, l, m, 20, n, string8);
        }

        g += 16.0F;

        return switch (this.profilesTab) {
            case "My Cloud" ->
                    this.drawMyCloud(canvas, f, g, h, i);
            case "Browse" ->
                    this.drawBrowse(canvas, f, g, h, i);
            default -> this.drawProfiles(canvas, f, g, h, i);
        };
    }

    private float drawMyCloud(Canvas canvas, float f, float g, float h, float i) {
        if (!CloudConfigs.available()) {
            return this.cloudUnavailable(canvas, f, g, h);
        }

        this.cloudTick(true, false);
        float j = this.cardR();
        float k = g;
        float l = this.measured.getOrDefault("§cloud:upload", 170.0F);
        canvas.rect(
                f,
                g,
                h,
                l,
                j,
                Theme.a(Theme.mix(this.th.bg, this.th.text, 0.035F), this.gnum("Card Opacity", 0.62)));
        canvas.stroke(f, g, h, l, j, 1.0F, Theme.a(this.th.border, 0.6F));
        float m = f + 18.0F;
        float n = h - 36.0F;
        g += 14.0F;
        canvas.text("inter-sb", 13.5F, m, g + 8.0F, 17, this.th.text, "Upload a config");
        canvas.text(
                "inter",
                11.5F,
                m + canvas.textWidth("inter-sb", 13.5F, "Upload a config") + 10.0F,
                g + 8.0F,
                17,
                this.th.muted,
                "Saves modules, settings, binds and theme");
        g += 24.0F;
        float o = 170.0F;
        float p = 10.0F;
        float q = n - o * 2.0F - p * 2.0F;
        String string = this.store.activeProfile();
        boolean bl =
                "Current setup".equals(this.uploadSource)
                        || !this.uploadSources().contains(this.uploadSource);
        String string1 = bl ? (string.isEmpty() ? "Config name" : string) : this.uploadSource;
        this.inputBox(canvas, "cfgName", this.cfgName, m, g, q, 32.0F, string1);
        this.dropdown(
                canvas,
                "cloud/src",
                m + q + p,
                g + 16.0F,
                o,
                this.uploadSources(),
                bl ? "Current setup" : this.uploadSource,
                string4 -> this.uploadSource = string4);
        this.dropdown(
                canvas,
                "cloud/vis",
                m + q + p * 2.0F + o,
                g + 16.0F,
                o,
                CloudConfigs.VISIBILITIES,
                this.uploadVisibility,
                string4 -> this.uploadVisibility = string4);
        g += 42.0F;
        float r = Math.min(240.0F, n * 0.3F);
        this.inputBox(canvas, "cfgDesc", this.cfgDesc, m, g, n - r - p, 32.0F, "Description (optional): what's it for, what's special");
        this.inputBox(canvas, "cfgServer", this.cfgServer, m + n - r, g, r, 32.0F, "Made for server (optional)");
        g += 44.0F;

        String string2 =
                switch (this.uploadVisibility) {
                    case "Public" ->
                            "Public: listed in Browse, anyone can find, like and load it.";
                    case "Unlisted" ->
                            "Unlisted: only people you give the code to can load it.";
                    default -> "Private: only you, on any PC you sign in on.";
                };
        canvas.text(
                "inter",
                11.5F,
                m,
                g + 15.0F,
                17,
                this.th.muted,
                this.ellipsize(canvas, "inter", 11.5F, string2, n - 160.0F));
        this.button(
                canvas,
                "cloud/upload",
                m + n - 140.0F,
                g,
                140.0F,
                30.0F,
                "Upload",
                true,
                this::doUpload);
        g += 44.0F;
        this.measured.put("§cloud:upload", g - k);
        g += 10.0F;
        float v = g;
        float w = this.measured.getOrDefault("§cloud:opts", 90.0F);
        canvas.rect(
                f,
                g,
                h,
                w,
                j,
                Theme.a(Theme.mix(this.th.bg, this.th.text, 0.035F), this.gnum("Card Opacity", 0.62)));
        canvas.stroke(f, g, h, w, j, 1.0F, Theme.a(this.th.border, 0.6F));
        float s =
                this.drawSettings(
                                canvas,
                                "§friends",
                                FriendSettings.CLOUD,
                                f + 20.0F,
                                g + 6.0F,
                                h - 40.0F)
                        + 6.0F;
        this.measured.put("§cloud:opts", s - v);
        g = s + 18.0F;
        CloudConfigs.View view = CloudConfigs.MINE;
        String string3 = String.valueOf(view.items.size());
        g =
                this.sectionLabel(
                        canvas, f, g, "YOUR CLOUD CONFIGS · " + string3 + "/25", view.loading ? "loading…" : null);
        if (view.error != null) {
            g = this.empty(canvas, f, g, h, view.error);
        } else if (view.items.isEmpty() && !view.loading) {
            g = this.empty(canvas, f, g, h, "Nothing uploaded yet. Upload your setup above to back it up or share it.");
        }

        int t = 0;

        for (CloudConfigs.Meta meta : view.items) {
            float u = Anim.easeOutQuart((i - 0.007F * Math.min(t++, 12)) / 0.2F);
            g = this.configCard(canvas, meta, f, g, h, u, true) + this.gnum("Card Spacing", 8.0);
        }

        return g + 10.0F;
    }

    private float drawBrowse(Canvas canvas, float f, float g, float h, float i) {
        if (!CloudConfigs.available()) {
            return this.cloudUnavailable(canvas, f, g, h);
        }

        this.cloudTick(false, true);
        float j = 10.0F;
        float k = 170.0F;
        float l = h - k * 2.0F - j * 2.0F;
        this.inputBox(canvas, "cfgSearch", this.cfgSearch, f, g, l, 34.0F, "Search configs, authors, servers…");
        Icons.draw(canvas, "search", f + l - 18.0F, g + 17.0F, 13.0F, this.th.muted);
        this.dropdown(
                canvas,
                "cloud/sort",
                f + l + j,
                g + 17.0F,
                k,
                CloudConfigs.SORTS,
                CloudConfigs.sort,
                string3 -> {
                    CloudConfigs.sort = string3;
                    CloudConfigs.refreshBrowse(false);
                });
        this.dropdown(
                canvas,
                "cloud/scope",
                f + l + j * 2.0F + k,
                g + 17.0F,
                k,
                CloudConfigs.SCOPES,
                CloudConfigs.scope,
                string3 -> {
                    CloudConfigs.scope = string3;
                    CloudConfigs.refreshBrowse(false);
                });
        g += 44.0F;
        float m = 200.0F;
        this.inputBox(canvas, "cfgCode", this.cfgCode, f, g, m, 32.0F, "Have a code? e.g. JXXHJCYJ");
        this.button(
                canvas,
                "cloud/code",
                f + m + 8.0F,
                g + 1.0F,
                90.0F,
                30.0F,
                "Load",
                false,
                this::loadCode);
        if (!CloudConfigs.author.isEmpty()) {
            String string1 = String.valueOf(CloudConfigs.author);
            String string = "by " + string1 + "  ✕";
            float n = canvas.textWidth("inter-med", 12.0F, string) + 26.0F;
            float o = f + m + 110.0F;
            boolean bl = this.in(o, g + 3.0F, n, 26.0F);
            canvas.rect(
                    o,
                    g + 3.0F,
                    n,
                    26.0F,
                    this.soft(13.0F),
                    Theme.a(this.th.accent, bl ? 0.3F : 0.18F));
            canvas.text("inter-med", 12.0F, o + n / 2.0F, g + 16.0F, 18, this.th.text, string);
            this.hit(
                    o,
                    g + 3.0F,
                    n,
                    26.0F,
                    () -> {
                        CloudConfigs.author = "";
                        CloudConfigs.refreshBrowse(false);
                    },
                    null);
        }

        g += 46.0F;
        CloudConfigs.View view = CloudConfigs.BROWSE;
        if (view.error != null) {
            return this.empty(canvas, f, g, h, view.error);
        }

        if (view.items.isEmpty()) {
            String string2 =
                    view.loading
                            ? "Loading…"
                            : ("Liked By Me".equals(CloudConfigs.scope)
                                    ? "You haven't liked any configs yet."
                                    : (CloudConfigs.query.isEmpty() ? "No public configs yet. Be the first: My Cloud → Upload → Public." : "Nothing matches that search."));
            return this.empty(canvas, f, g, h, string2);
        }

        int q = 0;

        for (CloudConfigs.Meta meta : view.items) {
            float p = Anim.easeOutQuart((i - 0.007F * Math.min(q++, 12)) / 0.2F);
            g = this.configCard(canvas, meta, f, g, h, p, false) + this.gnum("Card Spacing", 8.0);
        }

        if (view.hasMore()) {
            float r = 160.0F;
            this.button(
                    canvas,
                    "cloud/more",
                    f + h / 2.0F - r / 2.0F,
                    g + 4.0F,
                    r,
                    32.0F,
                    view.loading ? "Loading…" : "Load more",
                    false,
                    () -> CloudConfigs.refreshBrowse(true));
            g += 46.0F;
        }

        return g + 10.0F;
    }

    private float configCard(
            Canvas canvas, CloudConfigs.Meta meta, float f, float g, float h, float i, boolean bl) {
        float j = this.cardR();
        boolean bl1 = !meta.description().isEmpty();
        List<String> list =
                bl1 ? this.wrap(canvas, "inter", 12.0F, meta.description(), h - 260.0F) : List.of();
        if (list.size() > 2) {
            list = new ArrayList<>(list.subList(0, 2));
            String string39 = "inter";
            String string9 = String.valueOf((String) list.get(1));
            list.set(1, this.ellipsize(canvas, string39, 12.0F, string9 + "…", h - 260.0F));
        }

        float k = 64 + list.size() * 16;
        if (!(g + k < this.clipY - 4.0F) && !(g > this.clipY + this.clipH + 4.0F)) {
            float l = g + (this.pageSlide ? (1.0F - i) * 14.0F : 0.0F);
            String string10 = String.valueOf(meta.id());
            String string = "cfg:" + string10;
            Anim anim = this.an;
            String string11 = String.valueOf(string);
            float m =
                    anim.to(
                            string11 + ":h",
                            this.in(f, l, h, k) && this.pop == null ? 1.0F : 0.0F,
                            14.0F);
            canvas.save();
            canvas.alpha(i);
            if (this.gbool("Hover Lift", true) && m > 0.01F) {
                canvas.shadow(f, l + 3.0F, h, k, j, 16.0F, Theme.a(-16777216, 0.22F * m));
            }

            canvas.rect(
                    f,
                    l,
                    h,
                    k,
                    j,
                    Theme.a(
                            Theme.mix(this.th.bg, this.th.text, 0.035F + 0.025F * m),
                            this.gnum("Card Opacity", 0.62)));
            canvas.stroke(f, l, h, k, j, 1.0F, Theme.a(this.th.border, 0.55F + 0.25F * m));
            float n = f + 20.0F;
            float o = l + 22.0F;
            String string1 = this.ellipsize(canvas, "inter-sb", 14.5F, meta.name(), h * 0.45F);
            canvas.text("inter-sb", 14.5F, n, o, 17, this.th.text, string1);
            float p = n + canvas.textWidth("inter-sb", 14.5F, string1) + 10.0F;
            ArrayList<String> arrayList = new ArrayList<>();
            if (bl || meta.mine()) {
                arrayList.add(meta.visibilityLabel().toUpperCase(Locale.ROOT));
            }

            if (!meta.server().isEmpty()) {
                arrayList.add(meta.server());
            }

            String string2 = bl ? CloudConfigs.profileFor(meta.id()) : null;
            if (string2 != null) {
                String string12 = String.valueOf(string2);
                arrayList.add("SYNCED · " + string12);
            }

            for (String string3 : (Iterable<String>) arrayList) {
                float q = 9.5F;
                float r = canvas.textWidth("inter-sb", q, string3) + 14.0F;
                if (p + r > f + h - 250.0F) {
                    break;
                }

                boolean bl2 = string3.equals("PUBLIC");
                canvas.rect(
                        p,
                        o - 9.0F,
                        r,
                        18.0F,
                        this.soft(9.0F),
                        Theme.a(bl2 ? -12855686 : this.th.accent, 0.16F));
                canvas.text(
                        "inter-sb",
                        q,
                        p + r / 2.0F,
                        o,
                        18,
                        bl2 ? -12855686 : this.th.accent,
                        string3);
                p += r + 6.0F;
            }

            float y = l + 42.0F;
            String string34;
            if (bl) {
                String string13 = String.valueOf(meta.id());
                string34 = "Code " + string13;
            } else {
                String string14 = String.valueOf(meta.ownerName());
                string34 = "by " + string14;
            }

            String string30 = string34;
            int z = bl ? this.th.muted : Theme.mix(this.th.muted, this.th.accent, 0.6F);
            canvas.text("inter-med", 11.5F, n, y, 17, z, string30);
            float ba = canvas.textWidth("inter-med", 11.5F, string30);
            if (!bl) {
                boolean bl5 = this.in(n - 2.0F, y - 8.0F, ba + 4.0F, 16.0F);
                if (bl5) {
                    canvas.line(n, y + 7.0F, n + ba, y + 7.0F, 1.0F, Theme.a(this.th.accent, 0.6F));
                }

                this.hit(
                        n - 2.0F,
                        y - 8.0F,
                        ba + 4.0F,
                        16.0F,
                        () -> {
                            CloudConfigs.author = meta.ownerName();
                            CloudConfigs.refreshBrowse(false);
                            this.resetScroll();
                        },
                        null);
                if (bl5) {
                    String string15 = String.valueOf(meta.id());
                    String string37 = "cfgby:" + string15;
                    String string16 = String.valueOf(meta.ownerName());
                    this.hoverTip(string37, "Show all configs by " + string16);
                } else {
                    String string17 = String.valueOf(meta.id());
                    this.hoverSinceReset("cfgby:" + string17);
                }
            } else {
                this.hit(n - 2.0F, y - 8.0F, ba + 4.0F, 16.0F, () -> this.copyCode(meta), null);
            }

            float bb = n + ba + 14.0F;
            String string35 = compact(meta.downloads());
            String string20 = String.valueOf(ago(meta.updated()));
            String string19 = String.valueOf(meta.enabled());
            String string18 = String.valueOf(string35);
            String string4 = "·  " + string18 + " downloads  ·  " + string19 + " modules on  ·  updated " + string20;
            canvas.text(
                    "inter",
                    11.5F,
                    bb,
                    y,
                    17,
                    this.th.muted,
                    this.ellipsize(canvas, "inter", 11.5F, string4, f + h - 250.0F - bb));
            float s = l + 62.0F;

            for (String string5 : (Iterable<String>) list) {
                canvas.text("inter", 12.0F, n, s, 17, Theme.a(this.th.text, 0.8F), string5);
                s += 16.0F;
            }

            float bc = f + h - 16.0F;
            float bd = l + k / 2.0F;
            if (!bl && !meta.mine()) {
                String string31 = compact(meta.likes());
                float t = canvas.textWidth("inter-sb", 12.0F, string31) + 40.0F;
                bc -= t;
                boolean bl3 = this.in(bc, bd - 15.0F, t, 30.0F);
                anim = this.an;
                String string21 = String.valueOf(string);
                float u = anim.to(string21 + ":lk", meta.liked() ? 1.0F : 0.0F, 14.0F);
                canvas.rect(
                        bc,
                        bd - 15.0F,
                        t,
                        30.0F,
                        this.soft(15.0F),
                        Theme.a(-43920, 0.08F + 0.14F * u + (bl3 ? 0.08F : 0.0F)));
                canvas.stroke(
                        bc,
                        bd - 15.0F,
                        t,
                        30.0F,
                        this.soft(15.0F),
                        1.0F,
                        Theme.a(-43920, 0.25F + 0.4F * u));
                Icons.draw(
                        canvas,
                        meta.liked() ? "heart" : "heartOutline",
                        bc + 15.0F,
                        bd,
                        14.0F,
                        Theme.mix(this.th.muted, -43920, Math.max(u, bl3 ? 0.6F : 0.0F)));
                canvas.text(
                        "inter-sb",
                        12.0F,
                        bc + 27.0F,
                        bd,
                        17,
                        meta.liked() ? Theme.mix(-43920, this.th.text, 0.3F) : this.th.text,
                        string31);
                this.hit(
                        bc,
                        bd - 15.0F,
                        t,
                        30.0F,
                        () ->
                                CloudConfigs.like(
                                        meta,
                                        !meta.liked(),
                                        result -> {
                                            if (result.error() != null) {
                                                this.toast(result.error());
                                            }
                                        }),
                        null);
                bc -= 8.0F;
            } else {
                String string22 = String.valueOf(compact(meta.likes()));
                String string6 = "♥ " + string22;
                canvas.text(
                        "inter-sb",
                        12.0F,
                        bc,
                        bd,
                        20,
                        Theme.a(-43920, meta.likes() > 0 ? 0.9F : 0.45F),
                        string6);
                bc -= canvas.textWidth("inter-sb", 12.0F, string6) + 14.0F;
            }

            String[] strings =
                    bl
                            ? new String[] {"Load", "Update", "Delete"}
                            : new String[] {"Load", "Save"};

            for (int be = strings.length - 1; be >= 0; be--) {
                String string33 = strings[be];
                boolean bl6 = string33.equals("Delete");
                String string23 = String.valueOf(meta.id());
                String string7 = "cfgdel:" + string23;
                boolean bl4 =
                        bl6 && string7.equals(this.confirmId) && this.time - this.confirmAt < 2.5F;
                String string8 = bl4 ? "Sure?" : string33;
                float v = canvas.textWidth("inter-med", 11.5F, string8) + 24.0F;
                bc -= v;
                anim = this.an;
                String string25 = String.valueOf(string33);
                String string24 = String.valueOf(string);
                float w =
                        anim.to(
                                string24 + ":b:" + string25,
                                this.in(bc, bd - 14.0F, v, 28.0F) ? 1.0F : 0.0F,
                                16.0F);
                int x = bl6 ? -43920 : (be == 0 ? this.th.accent : this.th.text);
                canvas.rect(
                        bc,
                        bd - 14.0F,
                        v,
                        28.0F,
                        this.ctlR(),
                        Theme.a(x, (bl4 ? 0.3F : 0.08F) + 0.12F * w));
                canvas.stroke(
                        bc, bd - 14.0F, v, 28.0F, this.ctlR(), 1.0F, Theme.a(x, 0.25F + 0.4F * w));
                canvas.text(
                        "inter-med",
                        11.5F,
                        bc + v / 2.0F,
                        bd,
                        18,
                        !bl6 && be != 0 ? this.th.text : Theme.mix(x, this.th.text, 0.25F),
                        string8);

                Runnable runnable =
                        switch (string33) {
                            case "Load" ->
                                    () -> {
                                        String string40 = String.valueOf(meta.name());
                                        this.toast("Loading " + string40 + "…");
                                        CloudConfigs.load(meta.id(), true, this::cloudToast);
                                    };
                            case "Save" ->
                                    () -> CloudConfigs.load(meta.id(), false, this::cloudToast);
                            case "Update" ->
                                    () -> this.updateCloud(meta);
                            default ->
                                    () ->
                                            this.confirm(
                                                    string7,
                                                    () ->
                                                            CloudConfigs.delete(
                                                                    meta, this::cloudToast));
                        };
                this.hit(bc, bd - 14.0F, v, 28.0F, runnable, null);
                bc -= 8.0F;
            }

            if (bl) {
                String string26 = String.valueOf(meta.id());
                String string32 = "cfgmenu:" + string26;
                this.hit(f, l, h, k, null, () -> this.cloudMenu(string32, meta, f, l, h, k));
            } else {
                this.hit(
                        f,
                        l,
                        h,
                        k,
                        null,
                        () -> {
                            String string40 = String.valueOf(meta.id());
                            this.cloudMenu("cfgmenu:" + string40, meta, f, l, h, k);
                        });
            }

            if (this.in(f, l, h, k) && this.pop == null) {
                String string27 = String.valueOf(meta.id());
                String string36 = "cfgcard:" + string27;
                String string38;
                if (bl) {
                    string38 = "Right click: visibility, copy code, rename";
                } else {
                    String string28 = String.valueOf(meta.ownerName());
                    string38 = "Right click: copy code, more by " + string28;
                }

                this.hoverTip(string36, string38);
            } else {
                String string29 = String.valueOf(meta.id());
                this.hoverSinceReset("cfgcard:" + string29);
            }

            canvas.restore();
            return g + k;
        } else {
            return g + k;
        }
    }

    private void cloudMenu(
            String string, CloudConfigs.Meta meta, float f, float g, float h, float i) {
        if (this.pop != null && string.equals(this.pop.id)) {
            this.pop = null;
        } else {
            ArrayList<String> arrayList = new ArrayList<>();
            arrayList.add("Copy code");
            if (meta.mine()) {
                for (String string1 : CloudConfigs.VISIBILITIES) {
                    if (!string1.equalsIgnoreCase(meta.visibility())) {
                        String string2 = String.valueOf(string1.toLowerCase(Locale.ROOT));
                        arrayList.add("Make " + string2);
                    }
                }

                arrayList.add("Update from current setup");
                if (CloudConfigs.profileFor(meta.id()) != null) {
                    arrayList.add("Stop syncing");
                }

                arrayList.add("Delete");
            } else {
                arrayList.add(meta.liked() ? "Unlike" : "Like");
                String string3 = String.valueOf(meta.ownerName());
                arrayList.add("More by " + string3);
                arrayList.add("Save as config");
                if (GlobalChat.isAdmin()) {
                    arrayList.add("Remove (mod)");
                }
            }

            float j = 220.0F;
            this.openList(
                    string,
                    f + h - j,
                    g,
                    j,
                    i,
                    j,
                    arrayList,
                    "",
                    string4 -> {
                        if (string4.equals("Copy code")) {
                            this.copyCode(meta);
                        } else if (string4.startsWith("Make ")) {
                            CloudConfigs.setVisibility(
                                    meta, string4.substring(5), this::cloudToast);
                        } else if (string4.equals("Update from current setup")) {
                            CloudConfigs.upload(
                                    null,
                                    null,
                                    null,
                                    null,
                                    CloudConfigs.currentSnapshot(),
                                    this.store.activeProfile().isEmpty()
                                            ? null
                                            : this.store.activeProfile(),
                                    meta.id(),
                                    this::cloudToast);
                        } else if (string4.equals("Stop syncing")) {
                            String string5 = CloudConfigs.profileFor(meta.id());
                            if (string5 != null) {
                                CloudConfigs.unlinkProfile(string5);
                            }

                            String string6 = String.valueOf(string5);
                            this.toast("No longer synced with " + string6);
                        } else if (string4.equals("Delete") || string4.equals("Remove (mod)")) {
                            String string7 = String.valueOf(meta.id());
                            String string9 = "cfgdel:" + string7;
                            boolean bl =
                                    string9.equals(this.confirmId)
                                            && this.time - this.confirmAt < 2.5F;
                            this.confirm(
                                    string9, () -> CloudConfigs.delete(meta, this::cloudToast));
                            if (!bl) {
                                String string8 = String.valueOf(string4);
                                this.toast("Pick " + string8 + " again to confirm");
                            }
                        } else if (string4.equals("Like") || string4.equals("Unlike")) {
                            CloudConfigs.like(meta, string4.equals("Like"), this::cloudToast);
                        } else if (string4.startsWith("More by ")) {
                            CloudConfigs.author = meta.ownerName();
                            CloudConfigs.refreshBrowse(false);
                            this.profilesTab = "Browse";
                        } else if (string4.equals("Save as config")) {
                            CloudConfigs.load(meta.id(), false, this::cloudToast);
                        }
                    });
        }
    }

    public float setting3D(String string, double d) {
        return this.gnum(string, d);
    }

    public boolean flag3D(String string, boolean bl) {
        return this.gbool(string, bl);
    }

    public float[] canvas3D(float j, float k) {
        this.world = true;
        float f = this.gnum("Window Width", 960.0);
        float g = this.gnum("Window Height", 640.0);
        this.readLayout();
        this.loadWinPos();
        if (this.lay == 2) {
            int i = Math.max(1, this.data.categories.size());
            return new float[] {i * f * 0.19F + (i - 1) * 10.0F + 48.0F, g * 1.22F + 112.0F};
        } else if (this.lay == 1) {
            float[] h = this.freeSize();
            return new float[] {h[0] + this.sideWidth() + 14.0F + 90.0F, h[1] + 90.0F};
        } else {
            return new float[] {
                f
                        + (this.sideFloat ? 14.0F : 0.0F)
                        + (this.settingsPanelOn()
                                ? this.sideWidth() + (this.setFloat ? 14.0F : 0.0F)
                                : 0.0F)
                        + 90.0F,
                g + 90.0F
            };
        }
    }

    float idRowH() {
        return 30.0F;
    }

    void openIds(
            String string,
            String string1,
            GuiData.Setting setting,
            float f,
            float g,
            float h,
            float i) {
        ClickGui.Pop popx = new ClickGui.Pop(string, false);
        popx.ids = true;
        popx.module = string1;
        popx.key = setting.name;
        popx.blocks = "blockpicker".equals(setting.type);
        float j = this.idRowH();
        popx.w = Math.max(h, 290.0F);
        popx.x = Math.max(6.0F, Math.min(f + h - popx.w, this.sw - popx.w - 6.0F));
        popx.h = 42.0F + 8.0F * j + 6.0F;
        float k = this.sh - (g + i + 6.0F);
        popx.y = !(k > popx.h) && !(g < popx.h) ? g - 6.0F - popx.h : g + i + 6.0F;
        this.pop = popx;
        this.focus(popx.filter, null);
    }

    private List<GuiData.Entry> catalog(boolean bl) {
        return bl ? this.data.blocks : this.data.allItems;
    }

    static String bare(String string) {
        return string.startsWith("minecraft:") ? string.substring(10) : string;
    }

    private String displayId(String string) {
        if (this.idNames == null) {
            this.idNames = new HashMap<>();

            for (var entry : this.data.allItems) {
                this.idNames.putIfAbsent(entry.id(), entry.name());
            }
        }

        String string2 = bare(string);
        String string3 = (String) this.idNames.get(string2);
        if (string3 != null) {
            return string3;
        }

        StringBuilder stringBuilder = new StringBuilder();

        for (String string1 : string2.substring(string2.indexOf(58) + 1).split("_")) {
            if (!string1.isEmpty()) {
                if (stringBuilder.length() > 0) {
                    stringBuilder.append(' ');
                }

                stringBuilder
                        .append(Character.toUpperCase(string1.charAt(0)))
                        .append(string1.substring(1));
            }
        }

        return stringBuilder.toString();
    }

    Set<String> idSelection(String string, String string1) {
        LinkedHashSet<String> linkedHashSet = new LinkedHashSet<>();

        for (String string2 : list(this.get(string, string1), List.of())) {
            linkedHashSet.add(bare(string2));
        }

        return linkedHashSet;
    }

    private void idSet(ClickGui.Pop pop, Set<String> set) {
        ArrayList<String> arrayList = new ArrayList<>();
        HashSet<String> hashSet = new HashSet<>();

        for (var entry : this.catalog(pop.blocks)) {
            if (set.contains(entry.id()) && hashSet.add(entry.id())) {
                arrayList.add(entry.id());
            }
        }

        for (String string : (Iterable<String>) set) {
            if (hashSet.add(string)) {
                arrayList.add(string);
            }
        }

        this.set(pop.module, pop.key, arrayList);
    }

    private void idToggle(ClickGui.Pop pop, String string) {
        Set<String> set = this.idSelection(pop.module, pop.key);
        if (!set.remove(string)) {
            set.add(string);
        }

        this.idSet(pop, set);
    }

    List<GuiData.Entry> idView(ClickGui.Pop pop, Set<String> set) {
        String string = pop.filter.text.trim().toLowerCase(Locale.ROOT);
        if (string.equals(pop.vQuery) && pop.onlySel == pop.vOnly) {
            return pop.view;
        }

        String string1 = string.replace(' ', '_');
        ArrayList<GuiData.Entry> arrayList = new ArrayList<>();
        ArrayList<GuiData.Entry> arrayList1 = new ArrayList<>();
        HashSet<String> hashSet = new HashSet<>();

        for (var entry : this.catalog(pop.blocks)) {
            if (hashSet.add(entry.id())
                    && (string.isEmpty()
                            || entry.name().toLowerCase(Locale.ROOT).contains(string)
                            || entry.id().contains(string1))) {
                if (set.contains(entry.id())) {
                    arrayList.add(entry);
                } else if (!pop.onlySel) {
                    arrayList1.add(entry);
                }
            }
        }

        for (String string3 : (Iterable<String>) set) {
            if (!hashSet.contains(string3)) {
                String string2 = this.displayId(string3);
                if (string.isEmpty()
                        || string2.toLowerCase(Locale.ROOT).contains(string)
                        || string3.contains(string1)) {
                    arrayList.add(new GuiData.Entry(string3, string2, "Other"));
                }
            }
        }

        arrayList.addAll(arrayList1);
        pop.vQuery = string;
        pop.vOnly = pop.onlySel;
        pop.view = arrayList;
        return arrayList;
    }

    private void itemIcon(Canvas canvas, String string, float f, float g, float h) {
        if (!canvas.itemIcon(string, f, g, h, this.clipX, this.clipY, this.clipW, this.clipH)) {
            int i = Math.floorMod(string.hashCode(), 360);
            int j = Theme.hsvToRgb(i / 360.0F, 0.42F, 0.72F);
            canvas.rect(
                    f + h * 0.08F,
                    g + h * 0.08F,
                    h * 0.84F,
                    h * 0.84F,
                    h * 0.22F,
                    Theme.a(0xFF000000 | j, 0.85F));
            String string1 = this.displayId(string);
            canvas.text(
                    "inter-sb",
                    h * 0.52F,
                    f + h / 2.0F,
                    g + h / 2.0F,
                    18,
                    -1,
                    string1.isEmpty() ? "?" : string1.substring(0, 1));
        }
    }

    private void drawIdsPop(Canvas canvas, ClickGui.Pop pop) {
        float f = 12.0F;
        float g = 8.0F;
        float h = 28.0F;
        float i = this.idRowH();
        float j = 8.0F;
        Set<String> set = this.idSelection(pop.module, pop.key);
        String string = String.valueOf(set.size());
        float k = canvas.textWidth("inter-sb", f - 0.5F, string) + 26.0F;
        float l = pop.x + g;
        float m = pop.y + g;
        float n = pop.w - g * 2.0F - k - 6.0F;
        boolean bl = this.focused == pop.filter;
        canvas.rect(l, m, n, h, j, Theme.a(this.th.bg, 0.6F));
        if (bl) {
            canvas.stroke(l, m, n, h, j, 1.0F, Theme.a(this.th.accent, 0.7F));
        }

        Icons.draw(
                canvas,
                "search",
                l + 13.0F,
                m + h / 2.0F,
                11.0F,
                bl ? this.th.accent : this.th.muted);
        float o = l + 25.0F;
        String string1 = pop.filter.text;
        canvas.text(
                "inter",
                f,
                o,
                m + h / 2.0F,
                17,
                string1.isEmpty() ? this.th.muted : this.th.text,
                string1.isEmpty()
                        ? (pop.blocks ? "Search blocks…" : "Search items…")
                        : this.ellipsize(canvas, "inter", f, string1, n - (o - l) - 6.0F));
        if (bl) {
            this.caret(canvas, "inter", f, o, m + h / 2.0F, pop.filter);
        }

        this.hit(l, m, n, h, () -> this.focus(pop.filter, null), () -> pop.filter.set(""));
        float p = l + n + 6.0F;
        boolean bl1 = this.in(p, m, k, h);
        canvas.rect(
                p,
                m,
                k,
                h,
                j,
                pop.onlySel ? this.th.accent : Theme.a(this.th.accent, bl1 ? 0.24F : 0.14F));
        int q = pop.onlySel ? Theme.onColor(this.th.accent) : this.th.accent;
        float r = 10.0F;
        Icons.draw(canvas, "check", p + 10.0F, m + h / 2.0F, r, q);
        canvas.text("inter-sb", f - 0.5F, p + k - 7.0F, m + h / 2.0F, 20, q, string);
        this.hit(
                p,
                m,
                k,
                h,
                () -> {
                    pop.onlySel = !pop.onlySel;
                    pop.scrollT = 0.0F;
                    pop.scrollY = 0.0F;
                },
                null);
        List<GuiData.Entry> list = this.idView(pop, set);
        float s = m + h + 6.0F;
        float t = pop.y + pop.h - 6.0F - s;
        float u = Math.max(0.0F, list.size() * i - t);
        pop.scrollT = Math.max(0.0F, Math.min(u, pop.scrollT));
        pop.scrollY = pop.scrollY + (pop.scrollT - pop.scrollY) * 0.35F;
        boolean bl2 = (this.time - pop.openedAt) * Math.max(0.05F, this.an_speed()) > 0.2F;
        canvas.save();
        canvas.scissor(pop.x, s, pop.w, t);
        float v = this.clipX;
        float w = this.clipY;
        float x = this.clipW;
        float y = this.clipH;
        this.clip(pop.x, s, pop.w, t);
        int z = Math.max(0, (int) (pop.scrollY / i));
        int ba = Math.min(list.size(), (int) ((pop.scrollY + t) / i) + 1);
        float bb = 18.0F;
        float bc = 14.0F;

        for (int bd = z; bd < ba; bd++) {
            GuiData.Entry entry = (GuiData.Entry) list.get(bd);
            float be = s + bd * i - pop.scrollY;
            boolean bl3 = set.contains(entry.id());
            boolean bl4 = this.in(pop.x + 1.0F, be, pop.w - 2.0F, i);
            float bf = pop.x + 5.0F;
            float bg = pop.w - 10.0F;
            if (bl3) {
                canvas.rect(
                        bf,
                        be + 1.0F,
                        bg,
                        i - 2.0F,
                        this.popIn(5.0F, 7.0F),
                        Theme.a(this.th.accent, bl4 ? 0.2F : 0.12F));
            } else if (bl4) {
                canvas.rect(
                        bf,
                        be + 1.0F,
                        bg,
                        i - 2.0F,
                        this.popIn(5.0F, 7.0F),
                        Theme.a(this.th.text, 0.06F));
            }

            float bh = pop.x + 13.0F;
            if (bl2) {
                this.itemIcon(canvas, entry.id(), bh, be + (i - bb) / 2.0F, bb);
            }

            float bi = bh + bb + 9.0F;
            float bj = pop.x + pop.w - 14.0F - bc;
            canvas.text(
                    bl3 ? "inter-sb" : "inter-med",
                    f,
                    bi,
                    be + i / 2.0F,
                    17,
                    bl3 ? this.th.text : Theme.a(this.th.text, bl4 ? 1.0F : 0.8F),
                    this.ellipsize(canvas, "inter-med", f, entry.name(), bj - bi - 6.0F));
            float bk = be + (i - bc) / 2.0F;
            canvas.rect(
                    bj,
                    bk,
                    bc,
                    bc,
                    4.0F,
                    bl3
                            ? this.th.accent
                            : Theme.a(Theme.mix(this.th.bg, this.th.text, 0.14F), 0.95F));
            if (bl3) {
                Icons.draw(
                        canvas,
                        "check",
                        bj + bc / 2.0F,
                        bk + bc / 2.0F,
                        bc * 0.9F,
                        Theme.onColor(this.th.accent));
            }

            String string2 = entry.id();
            this.hit(pop.x, be, pop.w, i, () -> this.idToggle(pop, string2), null);
        }

        this.clipX = v;
        this.clipY = w;
        this.clipW = x;
        this.clipH = y;
        canvas.restore();
        if (u > 0.0F) {
            float bm = Math.max(20.0F, t * t / (t + u));
            canvas.rect(
                    pop.x + pop.w - 5.0F,
                    s + (t - bm) * (pop.scrollY / u),
                    3.0F,
                    bm,
                    1.5F,
                    Theme.a(this.th.text, 0.25F));
            this.scrollBarHit(
                    pop.x + pop.w - 5.0F,
                    s,
                    3.0F,
                    t,
                    bm,
                    u,
                    float1 -> {
                        pop.scrollT = float1;
                        pop.scrollY = float1;
                    });
        }

        if (list.isEmpty()) {
            canvas.text(
                    "inter",
                    f,
                    pop.x + pop.w / 2.0F,
                    s + i,
                    18,
                    this.th.muted,
                    pop.onlySel && string1.isEmpty() ? "Nothing picked yet" : "No matches");
        }
    }

    private void changeTheme(String string, List<String> list) {
        if (!string.equals(this.store.themeName())) {
            this.themeStyle = this.gstr("Theme Transition", "Fade");
            if ("None".equals(this.themeStyle)) {
                this.store.applyTheme(string, list);
                String string1 = String.valueOf(string);
                this.toast(string1 + " applied");
            } else if ("Fade".equals(this.themeStyle)) {
                this.oldTheme = this.th;
                this.store.applyTheme(string, list);
                this.themeAt = this.time;
                String string2 = String.valueOf(string);
                this.toast(string2 + " applied");
            } else {
                this.pendingThemeName = string;
                this.pendingThemeCols = list;
                this.themeOx = this.mx;
                this.themeOy = this.my;
                this.snapRequest = 2;
            }
        }
    }

    float themeP() {
        return this.themeAt < -50.0F
                ? 1.0F
                : Math.max(
                        0.0F, Math.min(1.0F, (this.time - this.themeAt) * this.an_speed() / 0.95F));
    }

    private void drawThemeTransition(Canvas canvas) {
        if (this.oldTheme != null
                && !(this.themeAt < -50.0F)
                && this.haveSnapshot
                && !"Fade".equals(this.themeStyle)) {
            float f = this.themeP();
            if (!(f >= 1.0F)) {
                float g =
                        f < 0.5F
                                ? 4.0F * f * f * f
                                : 1.0F - (float) Math.pow(-2.0F * f + 2.0F, 3.0) / 2.0F;
                switch (this.themeStyle) {
                    case "Wipe":
                        float n = 0.35F;
                        float o = -this.sh * n - 40.0F + g * (this.sw + this.sh * n + 80.0F);
                        canvas.snapPiece(
                                new float[] {
                                    o,
                                    0.0F,
                                    this.sw,
                                    0.0F,
                                    this.sw,
                                    this.sh,
                                    o + this.sh * n,
                                    this.sh
                                },
                                this.sw,
                                this.sh,
                                1.0F);
                        float p = (float) Math.sin(Math.PI * f);
                        canvas.line(
                                o,
                                0.0F,
                                o + this.sh * n,
                                this.sh,
                                22.0F,
                                Theme.a(this.th.accent, 0.18F * p));
                        canvas.line(
                                o,
                                0.0F,
                                o + this.sh * n,
                                this.sh,
                                3.0F,
                                Theme.a(Theme.mix(this.th.accent, -1, 0.4F), 0.9F * p));
                        break;
                    case "Fade":
                        canvas.snapPiece(
                                new float[] {
                                    0.0F, 0.0F, this.sw, 0.0F, this.sw, this.sh, 0.0F, this.sh
                                },
                                this.sw,
                                this.sh,
                                1.0F - Anim.ease(f));
                        break;
                    default:
                        float h = this.themeOx;
                        float i = this.themeOy;
                        float j = 0.0F;

                        for (float[] k :
                                new float[][] {
                                    {0.0F, 0.0F},
                                    {this.sw, 0.0F},
                                    {0.0F, this.sh},
                                    {this.sw, this.sh}
                                }) {
                            j = Math.max(j, (float) Math.hypot(k[0] - h, k[1] - i));
                        }

                        float q = Math.max(0.5F, g * j);
                        canvas.snapHole(h, i, q, this.sw, this.sh, 1.0F);
                        float r = 1.0F - Anim.ease(f);
                        canvas.ring(h, i, q, 26.0F, Theme.a(this.th.accent, 0.1F * r));
                        canvas.ring(
                                h,
                                i,
                                q,
                                2.5F,
                                Theme.a(Theme.mix(this.th.accent, -1, 0.35F), 0.95F * r));
                        canvas.ring(
                                h,
                                i,
                                Math.max(0.5F, q * 0.9F),
                                1.2F,
                                Theme.a(this.th.accent2, 0.5F * r));

                        for (int s = 0; s < 36; s++) {
                            double d = s * (Math.PI / 18) + hashf(s) * 0.3;
                            float l = q + (hashf(s + 50) - 0.5F) * 18.0F;
                            float m = 1.2F + 2.0F * hashf(s + 99);
                            canvas.circle(
                                    h + (float) Math.cos(d) * l,
                                    i + (float) Math.sin(d) * l,
                                    m,
                                    Theme.a(
                                            s % 2 == 0 ? this.th.accent : this.th.accent2,
                                            r * (0.5F + 0.5F * hashf(s + 7))));
                        }

                        if (f < 0.25F) {
                            canvas.glow(
                                    h,
                                    i,
                                    30.0F + 120.0F * f,
                                    Theme.a(this.th.accent, 0.6F * (1.0F - f / 0.25F)));
                        }
                }
            }
        }
    }

    private static float hashf(int i) {
        double d = Math.sin(i * 127.1 + 311.7) * 43758.5453;
        return (float) (d - Math.floor(d));
    }

    private float closeDur() {
        return switch (this.closeStyle) {
            case "Slice" -> 0.55F;
            case "Zoom" -> 0.36F;
            case "CRT" -> 0.62F;
            default -> 0.14F;
        };
    }

    float closeT() {
        return this.closeStart < 0.0F
                ? 0.0F
                : Math.max(0.0F, (this.time - this.closeStart) * this.an_speed() / this.closeDur());
    }

    private void buildShards() {
        this.layoutWindow(1.0F);
        float f = this.wx;
        float g = this.wy;
        float h = f + this.ww;
        float i = g + this.wh;

        for (int j = 2; j <= 3; j++) {
            if (this.floats(j)) {
                float[] k = this.rectOf(j);
                f = Math.min(f, k[0]);
                g = Math.min(g, k[1]);
                h = Math.max(h, k[0] + k[2]);
                i = Math.max(i, k[1] + k[3]);
            }
        }

        float r = f;
        float s = g;
        float l = h - f;
        float m = i - g;
        Random random = new Random((long) (this.time * 1000.0F) ^ 24301L);
        ArrayList<float[]> arrayList = new ArrayList<>();
        switch (this.closeStyle) {
            case "Slice":
                byte b = 14;

                for (int o = 0; o < b; o++) {
                    float p = s + m * o / b;
                    float q = s + m * (o + 1) / b;
                    arrayList.add(
                            piece(
                                    random,
                                    o,
                                    b,
                                    new float[] {r - 60.0F, p},
                                    new float[] {r + l + 60.0F, p},
                                    new float[] {r + l + 60.0F, q},
                                    new float[] {r - 60.0F, q}));
                }
                break;
            default:
                float n = 70.0F;
                arrayList.add(
                        piece(
                                random,
                                0,
                                1,
                                new float[] {r - n, s - n},
                                new float[] {r + l + n, s - n},
                                new float[] {r + l + n, s + m + n},
                                new float[] {r - n, s + m + n}));
        }

        this.shards = arrayList.toArray(new float[0][]);
    }

    private static float[] piece(Random random, int i, int j, float[]... f) {
        int k = f.length;
        float[] g = new float[1 + 2 * k + 6];
        g[0] = k;
        float h = 0.0F;
        float l = 0.0F;

        for (int m = 0; m < k; m++) {
            g[1 + 2 * m] = f[m][0];
            g[2 + 2 * m] = f[m][1];
            h += f[m][0];
            l += f[m][1];
        }

        int n = 1 + 2 * k;
        g[n] = h / k;
        g[n + 1] = l / k;
        g[n + 2] = random.nextFloat();
        g[n + 3] = random.nextFloat();
        g[n + 4] = random.nextFloat();
        g[n + 5] = j <= 1 ? 0.0F : (float) i / (j - 1);
        return g;
    }

    private static float[] poly(float[] f) {
        int i = (int) f[0];
        float[] g = new float[2 * i];
        System.arraycopy(f, 1, g, 0, 2 * i);
        return g;
    }

    private void drawClose(Canvas canvas, float f) {
        float g = this.closeDur();
        float h = f * g;
        this.layoutWindow(1.0F);
        if (this.shards != null && this.haveSnapshot && canvas.hasSnapshot()) {
            switch (this.closeStyle) {
                case "Zoom":
                    float s = Anim.ease(f);
                    canvas.save();
                    canvas.alpha(1.0F - Anim.ease(Math.max(0.0F, (f - 0.55F) / 0.45F)));
                    canvas.translate(this.winCx, this.winCy);
                    canvas.scale(Math.max(0.04F, 1.0F - (this.zoomAmt() + 0.2F) * s));
                    canvas.translate(-this.winCx, -this.winCy);
                    canvas.snapPiece(poly(this.shards[0]), this.sw, this.sh, 1.0F);
                    canvas.restore();
                    break;
                case "Slice":
                    int r = 0;

                    for (float[] v : this.shards) {
                        int w = 1 + 2 * (int) v[0];
                        float o = r++ % 2 == 0 ? -1.0F : 1.0F;
                        float p = Math.max(0.0F, h - v[w + 5] * 0.16F);
                        float q = o * (2600.0F * p * p + 40.0F * p);
                        canvas.save();
                        canvas.alpha(1.0F - Anim.ease(f * 1.1F - 0.1F));
                        canvas.translate(q, 0.0F);
                        canvas.snapPiece(poly(v), this.sw, this.sh, 1.0F);
                        canvas.restore();
                    }

                    if (f < 0.3F) {
                        for (int t = 1; t < 14; t++) {
                            float u = this.wy + this.wh * t / 14.0F;
                            canvas.line(
                                    this.wx,
                                    u,
                                    this.wx + this.ww,
                                    u,
                                    1.2F,
                                    Theme.a(this.th.accent, 0.7F * (1.0F - f / 0.3F)));
                        }
                    }
                    break;
                case "CRT":
                    float[] i = this.shards[0];
                    float j = Anim.ease(Math.min(1.0F, f / 0.5F));
                    float k = Anim.ease(Math.max(0.0F, (f - 0.5F) / 0.32F));
                    float l = Math.max(0.006F, 1.0F - j);
                    float m = Math.max(0.004F, (1.0F + 0.06F * j) * (1.0F - k));
                    canvas.save();
                    canvas.translate(this.winCx, this.winCy);
                    canvas.scale2(m, l);
                    canvas.translate(-this.winCx, -this.winCy);
                    if (f < 0.82F) {
                        canvas.snapPiece(poly(i), this.sw, this.sh, 1.0F);
                        canvas.rect(
                                this.wx,
                                this.wy,
                                this.ww,
                                this.wh,
                                this.winR(),
                                Theme.a(-1, 0.9F * j));
                    }

                    canvas.restore();
                    if (f > 0.4F && f < 0.85F) {
                        canvas.line(
                                this.winCx - this.ww / 2.0F * m,
                                this.winCy,
                                this.winCx + this.ww / 2.0F * m,
                                this.winCy,
                                3.0F,
                                Theme.a(-1, 0.9F));
                    }

                    float n = Math.max(0.0F, (f - 0.7F) / 0.3F);
                    if (f > 0.6F) {
                        canvas.glow(
                                this.winCx,
                                this.winCy,
                                26.0F * (1.0F - n) + 6.0F,
                                Theme.a(-1, 0.9F * (1.0F - n)));
                    }
                    break;
                default:
                    canvas.save();
                    canvas.alpha(1.0F - Anim.ease(f));
                    canvas.translate(this.winCx, this.winCy);
                    canvas.scale(1.0F - 0.06F * Anim.ease(f));
                    canvas.translate(-this.winCx, -this.winCy);
                    canvas.snapPiece(poly(this.shards[0]), this.sw, this.sh, 1.0F);
                    canvas.restore();
            }
        } else {
            canvas.save();
            canvas.alpha(1.0F - Anim.ease(f));
            canvas.translate(this.winCx, this.winCy);
            canvas.scale(1.0F - 0.06F * Anim.ease(f));
            canvas.translate(-this.winCx, -this.winCy);
            this.drawMain(canvas);
            canvas.restore();
        }
    }

    private float nameBar(
            Canvas canvas,
            float f,
            float g,
            float h,
            String string,
            String string1,
            Consumer<String> consumer) {
        float i = Math.min(320.0F, h - 200.0F);
        boolean bl = this.focused == this.nameField;
        float j = this.an.to("nameField", bl ? 1.0F : 0.0F, 14.0F);
        canvas.rect(
                f,
                g,
                i,
                34.0F,
                this.ctl(1.0F),
                Theme.a(Theme.mix(this.th.bg, this.th.text, 0.05F), 0.85F));
        canvas.stroke(
                f,
                g,
                i,
                34.0F,
                this.ctl(1.0F),
                1.0F,
                Theme.mix(Theme.a(this.th.border, 0.9F), this.th.accent, j));
        String string2 = this.nameField.text;
        canvas.text(
                "inter",
                12.5F,
                f + 13.0F,
                g + 17.0F,
                17,
                string2.isEmpty() && !bl ? this.th.muted : this.th.text,
                string2.isEmpty() && !bl ? string : string2);
        if (bl) {
            this.caret(canvas, "inter", 12.5F, f + 13.0F, g + 17.0F, this.nameField);
        }

        Runnable runnable =
                () -> {
                    String string4 = this.nameField.text.trim();
                    if (string4.isEmpty()) {
                        this.toast("Type a name first");
                    } else {
                        consumer.accept(string4);
                        this.nameField.set("");
                        this.focused = null;
                    }
                };
        this.hit(f, g, i, 34.0F, () -> this.focus(this.nameField, null), null);
        float k = canvas.textWidth("inter-sb", 12.0F, string1) + 32.0F;
        String string3 = String.valueOf(string1);
        this.button(
                canvas,
                "namebar:" + string3,
                f + i + 10.0F,
                g + 2.0F,
                k,
                30.0F,
                string1,
                true,
                runnable);
        if (bl) {
            this.focusCommit = null;
        }

        return g + 50.0F;
    }

    void button(
            Canvas canvas,
            String string,
            float f,
            float g,
            float h,
            float i,
            String string1,
            boolean bl,
            Runnable runnable) {
        Anim anim = this.an;
        String string2 = String.valueOf(string);
        float j = anim.to("btn:" + string2, this.in(f, g, h, i) ? 1.0F : 0.0F, 16.0F);
        if (bl) {
            canvas.shadow(
                    f,
                    g + 2.0F,
                    h,
                    i,
                    this.ctl(1.0F),
                    12.0F + 6.0F * j,
                    Theme.a(this.th.accent, 0.35F + 0.2F * j));
            canvas.gradient(
                    f,
                    g,
                    h,
                    i,
                    this.ctl(1.0F),
                    Theme.mix(this.th.accent, -1, 0.08F * j),
                    this.th.accent2,
                    true);
            canvas.text(
                    "inter-sb",
                    12.0F,
                    f + h / 2.0F,
                    g + i / 2.0F,
                    18,
                    Theme.onColor(this.th.accent),
                    string1);
        } else {
            canvas.rect(
                    f,
                    g,
                    h,
                    i,
                    this.ctl(1.0F),
                    Theme.a(Theme.mix(this.th.bg, this.th.text, 0.06F + 0.05F * j), 0.85F));
            canvas.stroke(
                    f,
                    g,
                    h,
                    i,
                    this.ctl(1.0F),
                    1.0F,
                    Theme.mix(Theme.a(this.th.border, 0.9F), this.th.accent, j));
            canvas.text("inter-med", 12.0F, f + h / 2.0F, g + i / 2.0F, 18, this.th.text, string1);
        }

        this.hit(f, g, h, i, runnable, null);
    }

    private float listRow(
            Canvas canvas,
            String string,
            float f,
            float g,
            float h,
            int i,
            float j,
            String string1,
            String string2,
            String[] strings,
            ClickGui.IntAction intAction,
            boolean bl) {
        float k = 52.0F;
        float l = Anim.easeOutQuart((j - 0.007F * Math.min(i, 12)) / 0.2F);
        Anim anim = this.an;
        String string6 = String.valueOf(string);
        float m = anim.to("lr:" + string6, this.in(f, g, h, k) ? 1.0F : 0.0F, 14.0F);
        canvas.save();
        canvas.alpha(l);
        canvas.translate((1.0F - l) * 7.0F, 0.0F);
        if (bl) {
            canvas.shadow(f, g, h, k, this.cardR(), 16.0F, Theme.a(this.th.accent, 0.2F));
        }

        canvas.rect(
                f,
                g,
                h,
                k,
                this.cardR(),
                Theme.a(Theme.mix(this.th.bg, this.th.text, 0.035F + 0.025F * m), 0.62F));
        if (bl) {
            canvas.gradient(
                    f,
                    g,
                    h * 0.5F,
                    k,
                    this.cardR(),
                    Theme.a(this.th.accent, 0.16F),
                    Theme.a(this.th.accent, 0.0F),
                    true);
        }

        canvas.stroke(
                f,
                g,
                h,
                k,
                this.cardR(),
                1.0F,
                bl ? Theme.a(this.th.accent, 0.55F) : Theme.a(this.th.border, 0.55F + 0.2F * m));
        canvas.text("inter-sb", 13.5F, f + 18.0F, g + k / 2.0F, 17, this.th.text, string1);
        if (string2 != null) {
            float n = canvas.textWidth("inter-sb", 9.5F, string2) + 14.0F;
            float o = f + 26.0F + canvas.textWidth("inter-sb", 13.5F, string1);
            canvas.rect(
                    o,
                    g + k / 2.0F - 9.0F,
                    n,
                    18.0F,
                    this.soft(9.0F),
                    Theme.a(this.th.accent, 0.2F));
            canvas.text("inter-sb", 9.5F, o + n / 2.0F, g + k / 2.0F, 18, this.th.accent, string2);
        }

        float t = f + h - 14.0F;

        for (int u = strings.length - 1; u >= 0; u--) {
            String string3 = strings[u];
            boolean bl1 = string3.equals("Delete") || string3.equals("Remove");
            String string14;
            if (bl1) {
                if (string.startsWith("srv:")) {
                    String string7 = String.valueOf(string.substring(4));
                    string14 = "srvdel:" + string7;
                } else if (string.startsWith("bind:")) {
                    String string8 = String.valueOf(string.substring(5));
                    string14 = "bdel:" + string8;
                } else {
                    String string9 = String.valueOf(string.substring(5));
                    string14 = "del:" + string9;
                }
            } else if (string3.equals("Overwrite")) {
                if (string.startsWith("bind:")) {
                    String string10 = String.valueOf(string.substring(5));
                    string14 = "bow:" + string10;
                } else {
                    String string11 = String.valueOf(string.substring(5));
                    string14 = "ow:" + string11;
                }
            } else {
                string14 = "";
            }

            String string4 = string14;
            boolean bl2 = string4.equals(this.confirmId) && this.time - this.confirmAt < 2.5F;
            String string5 = bl2 ? "Sure?" : string3;
            float p = canvas.textWidth("inter-med", 11.5F, string5) + 24.0F;
            t -= p;
            anim = this.an;
            String string13 = String.valueOf(string3);
            String string12 = String.valueOf(string);
            float q =
                    anim.to(
                            "lrb:" + string12 + string13,
                            this.in(t, g + k / 2.0F - 14.0F, p, 28.0F) ? 1.0F : 0.0F,
                            16.0F);
            int r = bl1 ? -43920 : (u == 0 ? this.th.accent : this.th.text);
            canvas.rect(
                    t,
                    g + k / 2.0F - 14.0F,
                    p,
                    28.0F,
                    this.ctlR(),
                    Theme.a(r, (bl2 ? 0.3F : 0.08F) + 0.12F * q));
            canvas.stroke(
                    t,
                    g + k / 2.0F - 14.0F,
                    p,
                    28.0F,
                    this.ctlR(),
                    1.0F,
                    Theme.a(r, 0.25F + 0.4F * q));
            canvas.text(
                    "inter-med",
                    11.5F,
                    t + p / 2.0F,
                    g + k / 2.0F,
                    18,
                    !bl1 && u != 0 ? this.th.text : Theme.mix(r, this.th.text, 0.25F),
                    string5);
            int s = u;
            this.hit(t, g + k / 2.0F - 14.0F, p, 28.0F, () -> intAction.run(s), null);
            t -= 8.0F;
        }

        canvas.restore();
        return g + k + 10.0F;
    }

    float empty(Canvas canvas, float f, float g, float h, String string) {
        canvas.text("inter-med", 12.5F, f + h / 2.0F, g + 40.0F, 18, this.th.muted, string);
        return g + 90.0F;
    }

    void confirm(String string, Runnable runnable) {
        if (string.equals(this.confirmId) && this.time - this.confirmAt < 2.5F) {
            this.confirmId = null;
            runnable.run();
        } else {
            this.confirmId = string;
            this.confirmAt = this.time;
        }
    }

    void toast(String string) {
        this.toasts.add(new ClickGui.Toast(string, this.time));
        if (this.toasts.size() > 4) {
            this.toasts.remove(0);
        }
    }

    private void drawToasts(Canvas canvas) {
        this.toasts.removeIf(toast1 -> this.time - toast1.at > 2.6F);
        float f = this.sh - (this.lay == 2 ? 122 : 40);

        for (int i = this.toasts.size() - 1; i >= 0; i--) {
            ClickGui.Toast toast = (ClickGui.Toast) this.toasts.get(i);
            float g = this.time - toast.at;
            float h = Anim.easeOutQuart(Math.min(1.0F, g / 0.2F));
            float j = 1.0F - Anim.ease((g - 2.2F) / 0.4F);
            float k = Math.min(h, j);
            float l = canvas.textWidth("inter-med", 12.5F, toast.text) + 46.0F;
            float m = this.sw / 2.0F - l / 2.0F;
            float n = f + (1.0F - h) * 20.0F;
            canvas.save();
            canvas.alpha(Math.max(0.0F, k));
            canvas.shadow(m, n, l, 32.0F, this.soft(16.0F), 18.0F, Theme.a(-16777216, 0.5F));
            canvas.glass(m, n, l, 32.0F, this.soft(16.0F), 1.0F);
            canvas.rect(m, n, l, 32.0F, this.soft(16.0F), Theme.a(this.th.surface, 0.9F));
            canvas.stroke(m, n, l, 32.0F, this.soft(16.0F), 1.0F, Theme.a(this.th.accent, 0.5F));
            canvas.glow(m + 18.0F, n + 16.0F, 12.0F, Theme.a(this.th.accent, 0.6F));
            canvas.circle(m + 18.0F, n + 16.0F, 4.0F, this.th.accent);
            canvas.text("inter-med", 12.5F, m + 30.0F, n + 16.0F, 17, this.th.text, toast.text);
            canvas.restore();
            f -= 40.0F * k;
        }
    }

    private void hoverTip(String string, String string1) {
        if (!string.equals(this.tipKey)) {
            this.tipKey = string;
            this.hoverSince = this.time;
        }

        this.tipText = string1;
    }

    private void hoverSinceReset(String string) {
        if (string.equals(this.tipKey)) {
            this.tipKey = null;
        }
    }

    private void drawTooltip(Canvas canvas) {
        if (this.tipKey != null && this.tipText != null && this.pop == null) {
            float f = this.time - this.hoverSince;
            String string = this.tipText;
            this.tipText = null;
            if (!(f < 0.35F)) {
                float g = Anim.ease((f - 0.35F) / 0.12F);
                float h = 300.0F;
                List<String> list = this.wrap(canvas, "inter", 11.5F, string, h);
                float i = 0.0F;

                for (String string1 : (Iterable<String>) list) {
                    i = Math.max(i, canvas.textWidth("inter", 11.5F, string1));
                }

                i += 22.0F;
                float l = list.size() * 16 + 14;
                float m = Math.min(this.mx + 14.0F, this.sw - i - 8.0F);
                float j = Math.min(this.my + 18.0F, this.sh - l - 8.0F);
                canvas.save();
                canvas.alpha(g);
                canvas.shadow(m, j, i, l, this.soft(9.0F), 14.0F, Theme.a(-16777216, 0.5F));
                canvas.rect(
                        m,
                        j,
                        i,
                        l,
                        this.soft(9.0F),
                        Theme.a(Theme.mix(this.th.surface, this.th.bg, 0.4F), 0.97F));
                canvas.stroke(m, j, i, l, this.soft(9.0F), 1.0F, Theme.a(this.th.border, 0.9F));

                for (int k = 0; k < list.size(); k++) {
                    canvas.text(
                            "inter",
                            11.5F,
                            m + 11.0F,
                            j + 15.0F + k * 16,
                            17,
                            this.th.text,
                            (String) list.get(k));
                }

                canvas.restore();
            }
        } else {
            this.tipKey = null;
        }
    }

    private void focus(TextField textField, Runnable runnable) {
        this.nameEnter = null;
        this.focused = textField;
        this.focusCommit = runnable;
        if (textField == this.search
                || this.typingField(textField)
                || this.pop != null && textField == this.pop.filter && !this.pop.color) {
            this.focusId = null;
        }
    }

    private void applyListen(String string) {
        if (this.listenSetting != null) {
            this.set(this.listenModule, this.listenSetting, string);
        } else if (this.listenModule != null) {
            String string1 = this.store.bindMode(this.listenModule);
            this.store.setBind(
                    this.listenModule,
                    "NONE".equals(string) ? null : string,
                    string1 == null ? "toggle" : string1);
            String string5;
            if ("NONE".equals(string)) {
                String string2 = String.valueOf(this.listenModule);
                string5 = string2 + " unbound";
            } else {
                string5 = this.listenModule;
                String string4 = String.valueOf(string);
                String string3 = String.valueOf(string5);
                string5 = string3 + " → " + string4;
            }

            this.toast(string5);
        }

        this.listenModule = null;
        this.listenSetting = null;
    }

    private void caret(
            Canvas canvas, String string, float f, float g, float h, TextField textField) {
        if ((int) (this.time * 2.2F) % 2 != 1) {
            String string1 = textField.shown();
            float i =
                    g
                            + canvas.textWidth(
                                    string,
                                    f,
                                    string1.substring(
                                            0, Math.min(textField.caret, string1.length())));
            if (textField.allSelected && !textField.text.isEmpty()) {
                float j = canvas.textWidth(string, f, string1);
                canvas.rect(
                        g - 1.0F,
                        h - f * 0.7F,
                        j + 2.0F,
                        f * 1.4F,
                        3.0F,
                        Theme.a(this.th.accent, 0.3F));
            } else {
                canvas.rect(i, h - f * 0.62F, 1.4F, f * 1.24F, 0.7F, this.th.accent);
            }
        }
    }

    private void aiAnchor(String string, float f, float g, float h, float i) {
        if (!this.snapPass) {
            boolean bl =
                    f + h > this.clipX
                            && g + i > this.clipY
                            && f < this.clipX + this.clipW
                            && g < this.clipY + this.clipH;
            float j = this.winScale;
            float k = this.winCx + (f - this.winCx) * j;
            float l = this.winCy + (g - this.winCy) * j;
            this.aiAnchors.put(
                    string, new ClickGui.AiSpot(k, l, h * j, i * j, bl && !this.closing));
        }
    }

    public ClickGui.AiSpot aiSpot(String string) {
        return (ClickGui.AiSpot) this.aiAnchors.get(string);
    }

    public float mouseX() {
        return this.mx;
    }

    public float mouseY() {
        return this.my;
    }

    public float aiW() {
        return this.sw;
    }

    public float aiH() {
        return this.sh;
    }

    public String aiPage() {
        return this.page;
    }

    public boolean aiExpanded(String string) {
        return this.settingsPanelOn()
                ? string.equals(this.sideModule)
                : this.expanded.contains(string);
    }

    public void aiShowPage(String string) {
        if (string != null) {
            if (this.data.categories.containsKey(string)
                    || Arrays.asList(SPECIAL).contains(string)) {
                if (!this.search.text.isEmpty()) {
                    this.search.set("");
                }

                this.switchPage(string);
            }
        }
    }

    public void aiExpand(String string, boolean bl) {
        GuiData.Module module = (GuiData.Module) this.data.modules.get(string);
        if (module != null) {
            if (!this.page.equals(module.category)) {
                this.aiShowPage(module.category);
            }

            if (this.settingsPanelOn()) {
                this.sideModule =
                        bl ? string : (string.equals(this.sideModule) ? null : this.sideModule);
            } else {
                if (bl) {
                    this.expanded.add(string);
                } else {
                    this.expanded.remove(string);
                }
            }
        }
    }

    public boolean aiScrollTo(String string) {
        ClickGui.AiSpot aiSpot = (ClickGui.AiSpot) this.aiAnchors.get(string);
        if (aiSpot != null && !aiSpot.visible()) {
            String string1 = this.pageKey();
            float f = this.contY + 90.0F;
            if (this.lay == 2) {
                int i = string.indexOf(58) + 1;
                int j = string.indexOf(47);
                GuiData.Module module =
                        (GuiData.Module)
                                this.data.modules.get(
                                        j > i ? string.substring(i, j) : string.substring(i));
                if (module != null) {
                    String string2 = String.valueOf(module.category);
                    string1 = "col:" + string2;
                    f = this.colY(module.category) + 44.0F + 60.0F;
                }
            }

            float[] g = this.scroll.computeIfAbsent(string1, string3 -> new float[3]);
            float h = g[0] + (aiSpot.y() - f) / Math.max(0.01F, this.winScale);
            g[0] = Math.max(0.0F, g[2] > 0.0F ? Math.min(g[2], h) : h);
            return true;
        } else {
            return false;
        }
    }

    public void aiClick(float f, float g, int i) {
        float h = this.mx;
        float j = this.my;
        this.mouseDown(f, g, i);
        this.mouseUp(f, g, i);
        this.mouseMove(h, j);
    }

    public boolean aiHittable(float f, float g) {
        float h = this.winCx + (f - this.winCx) / this.winScale;
        float i = this.winCy + (g - this.winCy) / this.winScale;
        return this.hitAt(h, i) != null;
    }

    public void aiToast(String string) {
        this.toast(string);
    }

    void hit(float f, float g, float h, float i, Runnable runnable, Runnable runnable1) {
        this.hit(f, g, h, i, runnable, runnable1, null);
    }

    void hit(
            float f,
            float g,
            float h,
            float i,
            Runnable runnable,
            Runnable runnable1,
            Consumer<Float> consumer) {
        this.hits.add(
                new ClickGui.Hit(
                        f,
                        g,
                        h,
                        i,
                        this.clipX,
                        this.clipY,
                        this.clipW,
                        this.clipH,
                        this.layer,
                        runnable,
                        runnable1,
                        consumer));
    }

    void scrollBarHit(float f, float g, float h, float i, float j, float k, Consumer<Float> consumer) {
        if (!(k <= 0.5F) && !(i <= 1.0F)) {
            float l = Math.max(1.0F, Math.min(j, i));
            this.hit(
                    f - 6.0F,
                    g,
                    h + 12.0F,
                    i,
                    () -> {
                        consumer.accept(scrollValue(g, i, l, k, this.wmy));
                        this.drag2 = u -> consumer.accept(scrollValue(g, i, l, k, u[1]));
                    },
                    null);
        }
    }

    private static float scrollValue(float f, float g, float h, float i, float j) {
        float k = Math.max(1.0F, Math.min(h, g));
        float l = Math.max(1.0F, g - k);
        return i * Math.max(0.0F, Math.min(1.0F, (j - f - k * 0.5F) / l));
    }

    private ClickGui.Hit hitAt(float f, float g) {
        ClickGui.Hit hit = null;

        for (ClickGui.Hit hit1 : (Iterable<ClickGui.Hit>) this.hits) {
            if (hit1.contains(f, g) && (hit == null || hit1.layer >= hit.layer)) {
                hit = hit1;
            }
        }

        return hit;
    }

    private void clip(float f, float g, float h, float i) {
        this.clipX = f;
        this.clipY = g;
        this.clipW = h;
        this.clipH = i;
    }

    private void intersectClip(float f, float g, float h, float i) {
        float j = Math.max(this.clipX, f);
        float k = Math.max(this.clipY, g);
        float l = Math.min(this.clipX + this.clipW, f + h);
        float m = Math.min(this.clipY + this.clipH, g + i);
        this.clip(j, k, Math.max(0.0F, l - j), Math.max(0.0F, m - k));
    }

    private void noClip() {
        this.clip(-1000000.0F, -1000000.0F, 2000000.0F, 2000000.0F);
    }

    boolean in(float f, float g, float h, float i) {
        return this.layer == 0 && this.inPop(this.wmx, this.wmy)
                ? false
                : this.wmx >= f
                        && this.wmy >= g
                        && this.wmx <= f + h
                        && this.wmy <= g + i
                        && this.wmx >= this.clipX
                        && this.wmy >= this.clipY
                        && this.wmx <= this.clipX + this.clipW
                        && this.wmy <= this.clipY + this.clipH;
    }

    private Object get(String string, String string1) {
        if (FriendSettings.isFriendsModule(string)) {
            return this.friendGet(string, string1);
        }

        Object object =
                "Click GUI".equals(string)
                        ? this.store.gui(string1)
                        : this.store.value(string, string1);
        return object == null && "Click GUI".equals(string) ? GUI_DEFAULTS.get(string1) : object;
    }

    private void setSound(String string, String string1, Object object) {
        try {
            if (object instanceof Boolean boolean_) {
                UiSounds.toggle(boolean_);
            } else if (object instanceof Number number
                    && this.drag != null
                    && !(this.get(string, string1) instanceof Number number1
                            && !(Math.abs(number1.doubleValue() - number.doubleValue())
                                    > 1.0E-9))) {
                UiSounds.tick(this.sliderFrac);
            }
        } catch (Throwable throwable) {
        }
    }

    private void set(String string, String string1, Object object) {
        this.setSound(string, string1, object);
        if (FriendSettings.isFriendsModule(string)) {
            this.friendSet(string, string1, object);
        } else {
            if ("Click GUI".equals(string)) {
                this.store.setGui(string1, object);
            } else {
                this.store.setValue(string, string1, object);
            }
        }
    }

    private boolean visible(String string, GuiData.Setting setting) {
        if (Modes.hides(string, setting.name)) {
            return false;
        }

        Map map = setting.meta;
        if (map == null) {
            return true;
        }

        if (map.get("showall") instanceof List list4) {
            for (Object object2 : list4) {
                if (object2 instanceof List list6 && list6.size() >= 2) {
                    Object object3 = this.curOrDefault(string, String.valueOf(list6.get(0)));
                    if (list6.get(1) instanceof List list1) {
                        boolean bl = false;

                        for (Object object1 : list1) {
                            if (match(object3, object1)) {
                                bl = true;
                                break;
                            }
                        }

                        if (!bl) {
                            return false;
                        }
                    } else if (!match(object3, list6.get(1))) {
                        return false;
                    }
                }
            }

            return true;
        } else if (map.get("showifOr") instanceof List list
                && list.size() >= 2
                && list.get(1) instanceof List list5) {
            String string1 = String.valueOf(this.curOrDefault(string, String.valueOf(list.get(0))));

            for (Object object : list5) {
                if (string1.equals(jsStr(object))) {
                    return true;
                }
            }

            return false;
        } else if (map.get("showif2") instanceof List list2 && list2.size() >= 4) {
            return match(this.curOrDefault(string, String.valueOf(list2.get(0))), list2.get(1))
                    && match(this.curOrDefault(string, String.valueOf(list2.get(2))), list2.get(3));
        } else {
            return map.get("showif") instanceof List list3 && list3.size() >= 2
                    ? match(this.curOrDefault(string, String.valueOf(list3.get(0))), list3.get(1))
                    : true;
        }
    }

    private Object curOrDefault(String string, String string1) {
        Object object = this.get(string, string1);
        if (object != null) {
            return object;
        }

        GuiData.Module module = (GuiData.Module) this.data.modules.get(string);

        for (GuiData.Setting setting :
                module != null
                        ? module.settings
                        : ("Click GUI".equals(string) ? GUI_SETTINGS : List.<GuiData.Setting>of())) {
            if (setting.name.equals(string1)) {
                return setting.defaultValue();
            }
        }

        return null;
    }

    private static boolean match(Object object, Object object1) {
        if (object1 instanceof Boolean boolean_x) {
            return object instanceof Boolean actualBoolean
                    ? actualBoolean.booleanValue() == boolean_x.booleanValue()
                    : String.valueOf(boolean_x).equals(String.valueOf(object));
        } else {
            return jsStr(object1).equals(jsStr(object));
        }
    }

    private static String jsStr(Object object) {
        return object instanceof Double double_
                        && double_ == Math.rint(double_)
                        && !Double.isInfinite(double_)
                ? String.valueOf(double_.longValue())
                : String.valueOf(object);
    }

    private int resolveColor(String string) {
        if ("theme".equals(string)) {
            return this.th.accent & 16777215;
        } else {
            return "theme2".equals(string)
                    ? this.th.accent2 & 16777215
                    : Theme.hex(string, 16777215);
        }
    }

    boolean peeking() {
        return this.time < this.peekUntil;
    }

    private void playButton(
            Canvas canvas,
            String string,
            float f,
            float g,
            float h,
            float i,
            String string1,
            String string2) {
        Anim anim = this.an;
        String string3 = String.valueOf(string);
        float j = anim.to("btn:" + string3, this.in(f, g, h, i) ? 1.0F : 0.0F, 16.0F);
        canvas.rect(
                f,
                g,
                h,
                i,
                this.ctl(-1.0F),
                Theme.a(Theme.mix(this.th.bg, this.th.accent, 0.06F + 0.2F * j), 0.9F));
        canvas.stroke(
                f,
                g,
                h,
                i,
                this.ctl(-1.0F),
                1.0F,
                Theme.mix(Theme.a(this.th.border, 0.9F), this.th.accent, j));
        canvas.text(
                "inter-sb",
                11.0F,
                f + h / 2.0F,
                g + i / 2.0F,
                18,
                j > 0.5F ? this.th.accent : this.th.text,
                "▶");
        this.hit(f, g, h, i, () -> this.playSound(string1, string2), null);
    }

    private void playSound(String string, String string1) {
        String string2;
        try {
            string2 = Previews.playSound(string, string1, str(this.get(string, string1), null));
        } catch (Throwable throwable) {
            string2 = "Couldn't play that";
        }

        if (string2 != null) {
            this.toast(string2);
        }
    }

    private static boolean isSoundSelect(String string, GuiData.Setting setting) {
        return !"select".equals(setting.type)
                ? false
                : "Hit Sounds".equals(string)
                                && ("Sound".equals(setting.name) || "Second Sound".equals(setting.name))
                        || "Kill Sounds".equals(string) && "Sound".equals(setting.name)
                        || "Notifications".equals(string)
                                && ("Enabled Sound".equals(setting.name) || "Disabled Sound".equals(setting.name));
    }

    private List<String> soundOptions(GuiData.Setting setting) {
        ArrayList<String> arrayList = new ArrayList<>(setting.options());

        try {
            arrayList.addAll(CustomSounds.options());
        } catch (Throwable throwable) {
        }

        arrayList.add("Open sounds folder…");
        return arrayList;
    }

    private void pickSound(String string, String string1, String string2) {
        if ("Open sounds folder…".equals(string2)) {
            CustomSounds.openFolder();
        } else {
            this.set(string, string1, string2);
            if (CustomSounds.isCustom(string2)) {
                CustomSounds.play(string2, 0.8F, 1.0F);
            }
        }
    }

    private static boolean isModelFile(String string, GuiData.Setting setting) {
        return "Player Model".equals(string) && "Custom Model".equals(setting.name)
                || "Fake Surroundings".equals(string) && "Schematic File".equals(setting.name);
    }

    private List<String> modelFileOptions(String string) {
        if ("Fake Surroundings".equals(string)) {
            ArrayList<String> arrayList1 = new ArrayList<>(Schematic.files());
            arrayList1.add("Open schematics folder…");
            return arrayList1;
        }

        long l = System.currentTimeMillis();
        if (l - this.modelFilesAt > 2000L) {
            this.modelFilesAt = l;

            try {
                this.modelFilesCache = ImportedModelRenderer.files();
            } catch (Throwable throwable) {
                this.modelFilesCache = List.of();
            }
        }

        ArrayList<String> arrayList = new ArrayList<>(this.modelFilesCache);
        arrayList.add("Reload model");
        arrayList.add("Open models folder…");
        return arrayList;
    }

    private String modelFileValue(String string, GuiData.Setting setting) {
        String string1 = str(this.get(string, setting.name), "");
        return string1.isEmpty() ? "No file selected" : string1;
    }

    private void pickModelFile(String string, String string1, String string2) {
        if ("Fake Surroundings".equals(string)) {
            if (!"Open schematics folder…".equals(string2)) {
                this.set(string, string1, string2);
            } else {
                try {
                    ConfigFiles.openFolder(Schematic.folder(), boolean_ -> {});
                } catch (Throwable throwable) {
                }
            }
        } else if ("Open models folder…".equals(string2)) {
            try {
                ConfigFiles.openFolder(ImportedModelRenderer.folder(), boolean_ -> {});
            } catch (Throwable throwable1) {
            }
        } else if ("Reload model".equals(string2)) {
            ImportedModelRenderer.reload();
            this.modelFilesAt = 0L;
        } else {
            this.set(string, string1, string2);
            if (!"Custom".equals(str(this.get(string, "Model"), "Kenny"))) {
                this.set(string, "Model", "Custom");
            }
        }
    }

    private void pickAsset(String string, String string1, String string2) {
        if (!"__add_skin__".equals(string2)) {
            this.set(string, string1, string2);
        } else {
            boolean bl =
                    ConfigFiles.pickPng(
                            "Pick a skin (64x64 PNG)",
                            path -> {
                                if (path != null) {
                                    if (path == ConfigFiles.NO_DIALOG) {
                                        this.toast("No file picker here: drop PNGs into .minecraft/clarity/skins");
                                        ConfigFiles.reveal(ConfigFiles.skinsDir());
                                    } else {
                                        try {
                                            String string5 = this.store.addCustomSkin(path);
                                            this.set(string, string1, string5);
                                            this.toast("Skin added");
                                        } catch (Exception exception) {
                                            this.toast(
                                                    exception.getMessage() == null
                                                            ? "Couldn't add that skin"
                                                            : exception.getMessage());
                                        }
                                    }
                                }
                            });
            if (!bl) {
                this.toast("Drop PNG skins into .minecraft/clarity/skins");
                ConfigFiles.reveal(ConfigFiles.skinsDir());
            }
        }
    }

    static String display(String string) {
        if (string == null) {
            return "";
        }

        if (CustomSounds.isCustom(string)) {
            return CustomSounds.label(string);
        }

        if ("none".equals(string)) {
            return "None";
        }

        if ("default".equals(string)) {
            return "Default";
        }

        if ("__add_skin__".equals(string)) {
            return "+ Add skin from file…";
        }

        if (displayStore != null
                && (string.startsWith("custom_") || string.startsWith("file:"))) {
            try {
                String string1 = displayStore.assetName(string);
                if (string1 != null && !string1.isBlank()) {
                    return string1;
                }
            } catch (Throwable throwable) {
            }
        }

        if (string.startsWith("file:")) {
            return string.substring(5);
        } else if (string.startsWith("custom_")) {
            String string2 = String.valueOf(string.substring(7, Math.min(string.length(), 13)));
            return "Custom " + string2;
        } else {
            return string;
        }
    }

    static double snap(double d, double e, double f) {
        if (e <= 0.0) {
            return d;
        }

        double g = Math.round((d - f) / e) * e + f;
        return Math.round(g * 1000000.0) / 1000000.0;
    }

    static String fmt(double d, double e) {
        if (!(e >= 1.0) && (!(e <= 0.0) || d != Math.rint(d))) {
            int i =
                    e <= 0.0
                            ? 2
                            : Math.max(0, Math.min(4, (int) Math.ceil(-Math.log10(e) - 1.0E-9)));
            Locale locale = Locale.ROOT;
            String string = String.valueOf(i);
            return String.format(locale, "%." + string + "f", d);
        } else {
            return String.valueOf(Math.round(d));
        }
    }

    static double num(Object object, double d) {
        if (object instanceof Number number) {
            return number.doubleValue();
        } else {
            if (object instanceof String string) {
                try {
                    return Double.parseDouble(string);
                } catch (NumberFormatException numberFormatException) {
                }
            }

            return d;
        }
    }

    static boolean bool(Object object, boolean bl) {
        if (object instanceof Boolean boolean1) {
            return boolean1;
        } else {
            return object instanceof String string ? "true".equalsIgnoreCase(string) : bl;
        }
    }

    static String str(Object object, String string) {
        return object == null ? string : jsStr(object);
    }

    static List<String> list(Object object, Object object1) {
        Object object2 = object != null ? object : object1;
        ArrayList<String> arrayList = new ArrayList<>();
        if (object2 instanceof List) {
            for (Object object3 : (List) object2) {
                if (object3 != null) {
                    arrayList.add(String.valueOf(object3));
                }
            }
        }

        return arrayList;
    }

    String ellipsize(Canvas canvas, String string, float f, String string1, float g) {
        if (string1 == null) {
            return "";
        }

        if (g <= 10.0F) {
            return "";
        }

        if (canvas.textWidth(string, f, string1) <= g) {
            return string1;
        }

        int i = 0;
        int j = string1.length();

        while (i < j) {
            int k = (i + j + 1) / 2;
            String string2 = String.valueOf(string1.substring(0, k));
            if (canvas.textWidth(string, f, string2 + "…") <= g) {
                i = k;
            } else {
                j = k - 1;
            }
        }

        String string3 = String.valueOf(string1.substring(0, i).trim());
        return string3 + "…";
    }

    List<String> wrap(Canvas canvas, String string, float f, String string1, float g) {
        ArrayList<String> arrayList = new ArrayList<>();
        StringBuilder stringBuilder = new StringBuilder();

        for (String string2 : string1.split(" ")) {
            String string6;
            if (stringBuilder.length() == 0) {
                string6 = string2;
            } else {
                string6 = String.valueOf(stringBuilder);
                String string5 = String.valueOf(string2);
                String string4 = String.valueOf(string6);
                string6 = string4 + " " + string5;
            }

            String string3 = string6;
            if (canvas.textWidth(string, f, string3) > g && stringBuilder.length() > 0) {
                arrayList.add(stringBuilder.toString());
                stringBuilder = new StringBuilder(string2);
            } else {
                stringBuilder = new StringBuilder(string3);
            }

            if (arrayList.size() >= 8) {
                break;
            }
        }

        if (stringBuilder.length() > 0 && arrayList.size() < 9) {
            arrayList.add(stringBuilder.toString());
        }

        return arrayList;
    }

    static {
        section(
                "General",
                def("Save State", "check", false, null),
                def("Scale", "range", List.of(0.7, 1.4, 1.0, 0.05), null),
                def("Font", "select", List.of(FONTS), "Inter"),
                def("Animation Speed", "range", List.of(0.5, 2.0, 1.0, 0.05), null),
                def("Show Descriptions", "check", true, null),
                def("Page Title", "check", true, null),
                def("Smooth Text", "check", true, null));
        section(
                "Window",
                def("Layout", "select", List.of("Clarity", "Dropdown", "Legacy"), "Clarity"),
                def(
                        "Glass Backdrop",
                        "select",
                        List.of("Clear", "Background"),
                        "Clear",
                        Map.of(
                                "showifOr",
                                List.of("Layout", List.<String>of("Clarity", "Dropdown")))),
                def(
                        "Glass Refraction",
                        "range",
                        List.of(0.0, 2.0, 1.0, 0.05),
                        null,
                        Map.of(
                                "showifOr",
                                List.of("Layout", List.<String>of("Clarity", "Dropdown")))),
                def(
                        "Glass Tint",
                        "range",
                        List.of(0.0, 1.0, 0.4, 0.05),
                        null,
                        Map.of(
                                "showifOr",
                                List.of("Layout", List.<String>of("Clarity", "Dropdown")))),
                def("Window Width", "range", List.of(700.0, 1400.0, 960.0, 10.0), null),
                def("Window Height", "range", List.of(460.0, 900.0, 640.0, 10.0), null),
                def("Rounding", "range", List.of(0.0, 28.0, 14.0, 1.0), null),
                def(
                        "Sidebar Width",
                        "range",
                        List.of(160.0, 300.0, 190.0, 2.0),
                        null,
                        Map.of("showif", List.of("Layout", "Legacy"))),
                def(
                        "Panel Opacity",
                        "range",
                        List.of(0.3, 1.0, 0.82, 0.01),
                        null,
                        Map.of("showif", List.of("Layout", "Legacy"))),
                def(
                        "Border Width",
                        "range",
                        List.of(0.0, 3.0, 1.2, 0.1),
                        null,
                        Map.of("showif", List.of("Layout", "Legacy"))),
                def(
                        "Border Opacity",
                        "range",
                        List.of(0.0, 1.0, 0.55, 0.05),
                        null,
                        Map.of("showif", List.of("Layout", "Legacy"))),
                def("Shadow", "range", List.of(0.0, 1.5, 1.0, 0.05), null),
                def(
                        "Accent Glow",
                        "check",
                        true,
                        null,
                        Map.of("showif", List.of("Layout", "Legacy"))),
                def(
                        "Frosted Panels",
                        "check",
                        true,
                        null,
                        Map.of("showif", List.of("Layout", "Legacy"))),
                def(
                        "Settings Panel",
                        "select",
                        List.of("Side Panel", "Inline"),
                        "Side Panel",
                        Map.of("showif", List.of("Layout", "Legacy"))),
                def(
                        "Panel Side Width",
                        "range",
                        List.of(220.0, 420.0, 290.0, 10.0),
                        null,
                        Map.of(
                                "showall",
                                List.of(
                                        List.of("Settings Panel", "Side Panel"),
                                        List.of(
                                                "Layout",
                                                List.<String>of("Legacy", "Clarity"))))));
        section(
                "Logo",
                def(
                        "Logo Tint",
                        "select",
                        List.of("Accent", "Accent 2", "Text", "Original"),
                        "Accent"),
                def("Logo Glow", "check", true, null));
        section(
                "Modules",
                def(
                        "Card Style",
                        "select",
                        List.of("Filled", "Outline", "Flat"),
                        "Filled",
                        Map.of("showif", List.of("Layout", "Legacy"))),
                def("Card Rounding", "range", List.of(0.0, 24.0, 11.0, 1.0), null),
                def(
                        "Card Spacing",
                        "range",
                        List.of(0.0, 24.0, 8.0, 1.0),
                        null,
                        Map.of("showif", List.of("Layout", "Legacy"))),
                def(
                        "Cards Per Row",
                        "range",
                        List.of(1.0, 2.0, 1.0, 1.0),
                        null,
                        Map.of("showif", List.of("Layout", "Legacy"))),
                def(
                        "Card Opacity",
                        "range",
                        List.of(0.0, 1.0, 0.62, 0.01),
                        null,
                        Map.of("showif", List.of("Layout", "Legacy"))),
                def(
                        "Enabled Style",
                        "select",
                        List.of("Glow", "Tint", "Text", "None"),
                        "Glow",
                        Map.of("showif", List.of("Layout", "Legacy"))),
                def("Ripple", "check", true, null),
                def("Hover Lift", "check", true, null));
        section(
                "Controls",
                def("Control Rounding", "range", List.of(0.0, 14.0, 8.0, 1.0), null),
                def("Switch Style", "select", List.of("Pill", "Square", "Minimal"), "Pill"),
                def("Slider Style", "select", List.of("Pill", "Minimal", "Classic"), "Pill"));
        section(
                "Background",
                def(
                        "Background",
                        "select",
                        List.of("Aurora", "Nebula", "Waves", "Shadows", "Solid", "None"),
                        "Aurora"),
                def("Blur", "range", List.of(0.0, 4.0, 3.0, 1.0), null),
                def("Blur Area", "select", List.of("Everywhere", "Window Only"), "Everywhere"),
                def(
                        "Background Dim",
                        "range",
                        List.of(0.0, 0.9, 0.42, 0.01),
                        null,
                        Map.of("showifOr", List.of("Background", List.<String>of(BG_ON)))));
        section(
                "Animations",
                def(
                        "Open Animation",
                        "select",
                        List.of("Fade", "Pop", "Slide", "Zoom", "CRT"),
                        "Fade"),
                def("Close Animation", "select", List.of("Fade", "Zoom", "Slice", "CRT"), "Fade"),
                def("Zoom Amount", "range", List.of(0.3, 1.0, 0.72, 0.03), null),
                def("Theme Transition", "select", List.of("Fade", "Ripple", "Wipe", "None"), "Fade"),
                def("Chroma Speed", "range", List.of(0.1, 4.0, 1.0, 0.05), null),
                def("Page Transition", "select", List.of("Slide", "Fade", "None"), "Slide"));
        section(
                "Sounds",
                def("UI Sounds", "check", true, null),
                def("Sound Pack", "select", List.of("Crisp", "Warm", "Natural"), "Crisp"),
                def(
                        "UI Volume",
                        "range",
                        List.of(0.0, 1.0, 0.35, 0.05),
                        null,
                        Map.of("showif", List.of("UI Sounds", true))),
                def("Slider Ticks", "check", true, null, Map.of("showif", List.of("UI Sounds", true))),
                def("Social Sounds", "check", true, null),
                def(
                        "Social Volume",
                        "range",
                        List.of(0.0, 1.0, 0.6, 0.05),
                        null,
                        Map.of("showif", List.of("Social Sounds", true))),
                def("Chat Message Sound", "check", false, null, Map.of("showif", List.of("Social Sounds", true))));
        section(
                "3D",
                def("Open In 3D", "check", false, null),
                def("3D Distance", "range", List.of(1.2, 4.0, 2.2, 0.05), null),
                def("3D Size", "range", List.of(1.0, 4.0, 1.9, 0.05), null),
                def("3D Tilt", "range", List.of(0.0, 30.0, 6.0, 1.0), null),
                def("3D Follow", "check", false, null),
                def("3D Float", "check", true, null),
                def("3D Shadow", "check", true, null),
                def("3D Always On Top", "check", true, null));
    }

    public record AiSpot(float x, float y, float w, float h, boolean visible) {
        public float cx() {
            return this.x + this.w / 2.0F;
        }

        public float cy() {
            return this.y + this.h / 2.0F;
        }
    }

    interface Ctl {
        float draw(float f, float g, float h);
    }

    record Hit(
            float x,
            float y,
            float w,
            float h,
            float cx,
            float cy,
            float cw,
            float ch,
            int layer,
            Runnable click,
            Runnable right,
            Consumer<Float> wheel) {
        boolean contains(float f, float g) {
            return f >= this.x
                    && g >= this.y
                    && f <= this.x + this.w
                    && g <= this.y + this.h
                    && f >= this.cx
                    && g >= this.cy
                    && f <= this.cx + this.cw
                    && g <= this.cy + this.ch;
        }
    }

    interface IntAction {
        void run(int i);
    }

    final class Pop {
        final String id;
        final boolean color;
        float x;
        float y;
        float w;
        float h;
        List<String> options;
        String current;
        Consumer<String> pick;
        String module;
        String key;
        float scrollY = 0.0F;
        float scrollT = 0.0F;
        final float openedAt = ClickGui.this.time;
        final TextField filter = new TextField(24);
        float[] hsv;
        boolean ids;
        boolean blocks;
        boolean onlySel;
        String vQuery;
        boolean vOnly;
        List<GuiData.Entry> view = List.of();
        boolean multi;
        Supplier liveSel;

        Pop(String string, boolean bl) {
            this.id = string;
            this.color = bl;
        }
    }

    record Ripple(String key, float x, float y, float at) {}

    record Theming(boolean lift, float card) {}

    record Toast(String text, float at) {}
}
