package dev.clarity.clickgui;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import dev.clarity.config.ConfigFiles;
import dev.clarity.friends.FriendManager;
import dev.clarity.friends.online.GlobalChat;
import dev.clarity.friends.online.PresenceClient;
import dev.clarity.script.Api;
import dev.clarity.script.Header;
import dev.clarity.script.Mcp;
import dev.clarity.script.Perm;
import dev.clarity.script.Samples;
import dev.clarity.script.Script;
import dev.clarity.script.ScriptCloud;
import dev.clarity.script.ScriptManager;
import dev.clarity.script.ScriptModule;

final class ApiPage {
    static final String NAME = "Clarity API";
    private static final String[] TABS =
            new String[] {"My Scripts", "Browse", "Docs", "Connect AI"};
    private static final String[] TAB_ICONS =
            new String[] {"Clarity API", "search", "Configs", "AI"};
    private static final int RED = -43920;
    private static final int GREEN = -12855686;
    private static final int AMBER = -15253;
    private static String tab = "My Scripts";
    private static String openId;
    private static String shareId;
    private static String app = "Claude Code";
    private static ScriptCloud.Meta viewMeta;
    private static String viewSource;
    private static String seenSource;
    private static final CodeEditor CODE = new CodeEditor();
    private static final CodeEditor VIEW = new CodeEditor();
    private static boolean console = true;
    private static float editorScroll;
    private final ClickGui g;
    final TextField search = new TextField(60);
    final TextField code = new TextField(16);
    final TextField docs = new TextField(40);
    final TextField name = new TextField(40);
    final TextField about = new TextField(300);
    private String visibility = "Public";
    private String seen = "";
    private float seenAt;
    private float drawnAt;
    private boolean loading;
    private List<Api.Doc> docList = List.of();
    private String docQuery;
    private String docGroup = "All";
    private static final Pattern LINE = Pattern.compile(":(\\d+):");

    ApiPage(ClickGui clickGui) {
        this.g = clickGui;
        CODE.focused = false;
        VIEW.focused = false;
        VIEW.readOnly = true;
    }

    boolean field(TextField textField) {
        return textField == this.search
                || textField == this.code
                || textField == this.docs
                || textField == this.name
                || textField == this.about;
    }

    String title() {
        Script script = this.open();
        if (shareId != null) {
            String string = String.valueOf(shareId);
            return "Share " + string;
        } else if (script != null) {
            return script.id;
        } else {
            return viewMeta != null ? viewMeta.name() : "Clarity API";
        }
    }

    String sub() {
        if (shareId != null) {
            return "Pick a name and who can see it.";
        }

        Script script = this.open();
        if (script != null) {
            String string7;
            if (CODE.dirty()) {
                string7 = "Not saved yet.";
            } else {
                switch (script.state) {
                    case RUNNING:
                        if (script.modules().isEmpty()) {
                            string7 = "Running.";
                        } else {
                            string7 = count(script.modules().size(), "module");
                            String string1 =
                                    String.valueOf(
                                            String.format(
                                                    Locale.ROOT, "%.2f ms a frame.", script.msPerFrame()));
                            String string = String.valueOf(string7);
                            string7 = "Running with " + string + ". " + string1;
                        }
                        break;
                    case ERROR:
                        string7 = "Stopped because of an error.";
                        break;
                    case ASKING:
                        string7 = "Waiting for you to allow it.";
                        break;
                    case BLOCKED:
                        string7 = script.error;
                        break;
                    default:
                        string7 = "Off.";
                }
            }

            return string7;
        } else if (viewMeta != null) {
            String string8 = viewMeta.ownerName();
            String string9 = viewMeta.version();
            String string10;
            if (viewMeta.minecraft().isEmpty()) {
                string10 = "";
            } else {
                String string2 = String.valueOf(viewMeta.minecraft());
                string10 = ", made on " + string2;
            }

            String string6 = String.valueOf(ClickGui.ago(viewMeta.updated()));
            String string5 = String.valueOf(string10);
            String string4 = String.valueOf(string9);
            String string3 = String.valueOf(string8);
            return "By "
                    + string3
                    + ". Version "
                    + string4
                    + string5
                    + ", updated "
                    + string6
                    + ".";
        } else {
            return "Write your own modules, share them, and let an AI build them with you.";
        }
    }

    private static String count(int i, String string) {
        String string3 = String.valueOf(i == 1 ? "" : "s");
        String string2 = String.valueOf(string);
        String string1 = String.valueOf(i);
        return string1 + " " + string2 + string3;
    }

    private Script open() {
        Script script = openId == null ? null : ScriptManager.get(openId);
        if (openId != null && script == null) {
            openId = null;
        }

        return script;
    }

    private CodeEditor editor() {
        return shareId != null ? null : (openId != null ? CODE : (viewMeta != null ? VIEW : null));
    }

    boolean typing() {
        CodeEditor codeEditor = this.editor();
        return codeEditor != null
                && codeEditor.focused
                && this.g.focused == null
                && this.g.pop == null;
    }

    void blur() {
        CODE.focused = false;
        VIEW.focused = false;
    }

    boolean key(int i, int j) {
        CodeEditor codeEditor = this.editor();
        if (codeEditor == null) {
            if (i == 256 && shareId != null && this.g.focused == null && this.g.pop == null) {
                shareId = null;
                this.g.resetScroll();
                return true;
            } else {
                return false;
            }
        } else if (this.g.focused == null && this.g.pop == null) {
            boolean bl = (j & 10) != 0;
            if (codeEditor != CODE || !bl || i != 83 && i != 257) {
                if (i != 256 || codeEditor.focused && codeEditor.hinting()) {
                    if (!codeEditor.focused) {
                        return false;
                    }

                    codeEditor.key(i, j, this.g.store);
                    return true;
                } else if (codeEditor.focused) {
                    codeEditor.focused = false;
                    return true;
                } else {
                    this.back();
                    return true;
                }
            } else {
                this.save(true);
                return true;
            }
        } else {
            return false;
        }
    }

    boolean chars(String string) {
        if (!this.typing()) {
            return false;
        }

        this.editor().type(string);
        return true;
    }

    private boolean user() {
        if (!Mcp.acting()) {
            return true;
        }

        this.g.toast("Only you can do this, not the AI");
        return false;
    }

    private void edit(Script script) {
        openId = script.id;
        shareId = null;
        viewMeta = null;
        seenSource = script.source;
        CODE.load(script.source);
        CODE.top();
        CODE.focused = true;
        this.g.focused = null;
        this.g.resetScroll();
    }

    private void back() {
        if (openId != null && CODE.dirty()) {
            Script script = this.open();
            if (script != null) {
                try {
                    script = ScriptManager.save(script.id, CODE.text());
                    seenSource = script.source;
                    CODE.saved();
                    ClickGui clickGui = this.g;
                    String string = String.valueOf(script.id);
                    clickGui.toast("Saved " + string);
                } catch (IOException iOException) {
                    this.g.toast(iOException.getMessage());
                    return;
                }
            }
        }

        openId = null;
        viewMeta = null;
        viewSource = null;
        shareId = null;
        this.blur();
        this.g.resetScroll();
    }

    private void save(boolean bl) {
        Script script = this.open();
        if (script != null) {
            try {
                boolean bl1 = ScriptManager.info(script.id).enabled;
                if (bl) {
                    ScriptManager.info(script.id).enabled = false;
                }

                script = ScriptManager.save(script.id, CODE.text());
                ScriptManager.info(script.id).enabled = bl1;
                seenSource = script.source;
                CODE.saved();
                if (bl) {
                    script.clearLines();
                    ScriptManager.reload(script);
                }
            } catch (IOException iOException) {
                this.g.toast(iOException.getMessage());
            }
        }
    }

    private void create(String string) {
        String string1 =
                switch (string) {
                    case "Empty Module" ->
                            "My Module";
                    case "HUD Element" ->
                            "My HUD";
                    case "World Visual" ->
                            "My Visual";
                    case "Combat Module" ->
                            "Low Health";
                    case "Hats Mode" ->
                            "Cap";
                    case "Sky Mode" ->
                            "Ringed Planet";
                    case "Kill Aura Mode" ->
                            "Circle";
                    default -> "My Trail";
                };
        String string4 = string1;

        for (int i = 2;
                ScriptManager.get(string4) != null || this.g.data.modules.containsKey(string4);
                i++) {
            String string3 = String.valueOf(i);
            String string2 = String.valueOf(string1);
            string4 = string2 + " " + string3;
        }

        try {
            Script script = ScriptManager.save(string4, Samples.make(string, string4));
            ScriptManager.reload(script);
            if (!string.equals("Combat Module")) {
                for (ScriptModule scriptModule : script.modules()) {
                    scriptModule.setEnabled(true);
                }
            }

            if (string.equals("Hats Mode") || string.equals("Sky Mode")) {
                script.wear();
            }

            this.edit(script);
        } catch (IOException iOException) {
            this.g.toast(iOException.getMessage());
        }
    }

    private void view(String string) {
        if (!this.loading) {
            this.loading = true;
            ScriptCloud.open(
                    string,
                    (meta, string1) -> {
                        this.loading = false;
                        openId = null;
                        shareId = null;
                        viewMeta = meta;
                        viewSource = string1;
                        VIEW.load(string1);
                        VIEW.top();
                        VIEW.error = null;
                        VIEW.errorLine = 0;
                        this.g.resetScroll();
                    },
                    string1 -> {
                        this.loading = false;
                        this.g.toast(string1);
                    });
        }
    }

    private void share(Script script) {
        if (theirs(script)) {
            ClickGui clickGui = this.g;
            String string = String.valueOf(ScriptManager.info(script.id).author);
            clickGui.toast("This is " + string + "'s script. Change it before you share your own version");
        } else {
            shareId = script.id;
            this.name.set(script.header.name());
            this.about.set(script.header.description());
            ScriptCloud.Meta meta =
                    ScriptManager.info(script.id).mine
                            ? ScriptCloud.latest(ScriptManager.info(script.id).cloud)
                            : null;
            if (meta != null) {
                this.name.set(meta.name());
                this.about.set(meta.description());
                char c = Character.toUpperCase(meta.visibility().charAt(0));
                String string2 = String.valueOf(meta.visibility().substring(1));
                String string1 = String.valueOf(c);
                this.visibility = string1 + string2;
            }

            this.g.resetScroll();
        }
    }

    float draw(Canvas canvas, float f, float g, float h, float i) {
        float j = Math.min(0.1F, Math.max(0.0F, this.g.time - this.drawnAt));
        this.drawnAt = this.g.time;
        ScriptCloud.check();
        String string = ScriptManager.unavailable();
        if (string != null) {
            return this.g.empty(canvas, f, g, h, string);
        }

        float k = this.g.clipY + this.g.clipH - 10.0F;
        if (shareId != null && ScriptManager.get(shareId) == null) {
            shareId = null;
        }

        if (shareId != null) {
            return this.drawShare(canvas, f, g, h, ScriptManager.get(shareId));
        }

        Script script = this.open();
        if (script != null) {
            return this.drawEditor(canvas, script, f, g, h, k, j);
        }

        if (viewMeta != null) {
            return this.drawView(canvas, f, g, h, k, j);
        }

        g =
                this.g.pillTabs(
                                canvas,
                                "apiTabs",
                                f,
                                g,
                                TABS,
                                TAB_ICONS,
                                tab,
                                null,
                                string1 -> {
                                    if (!string1.equals(tab)) {
                                        tab = string1;
                                        this.g.resetScroll();
                                    }
                                })
                        + 16.0F;

        return switch (tab) {
            case "Browse" ->
                    this.drawBrowse(canvas, f, g, h, i);
            case "Docs" ->
                    this.drawDocs(canvas, f, g, h);
            case "Connect AI" ->
                    this.drawConnect(canvas, f, g, h);
            default -> this.drawMine(canvas, f, g, h, i);
        };
    }

    private void card(Canvas canvas, float f, float g, float h, float i, float j) {
        ClickGui.Theming theming = this.g.look();
        if (j > 0.01F && theming.lift()) {
            canvas.shadow(f, g + 3.0F, h, i, this.g.cardR(), 16.0F, Theme.a(-16777216, 0.22F * j));
        }

        canvas.rect(
                f,
                g,
                h,
                i,
                this.g.cardR(),
                Theme.a(
                        Theme.mix(this.g.th.bg, this.g.th.text, 0.035F + 0.025F * j),
                        theming.card()));
        canvas.stroke(
                f, g, h, i, this.g.cardR(), 1.0F, Theme.a(this.g.th.border, 0.55F + 0.25F * j));
    }

    private float action(
            Canvas canvas,
            String string,
            float f,
            float g,
            String string1,
            int i,
            Runnable runnable) {
        float h = canvas.textWidth("inter-med", 11.5F, string1) + 24.0F;
        float j = f - h;
        Anim anim = this.g.an;
        String string2 = String.valueOf(string);
        float k =
                anim.to(
                        "api:" + string2,
                        this.g.in(j, g - 14.0F, h, 28.0F) && this.g.pop == null ? 1.0F : 0.0F,
                        16.0F);
        canvas.rect(j, g - 14.0F, h, 28.0F, this.g.ctlR(), Theme.a(i, 0.08F + 0.12F * k));
        canvas.stroke(j, g - 14.0F, h, 28.0F, this.g.ctlR(), 1.0F, Theme.a(i, 0.25F + 0.4F * k));
        canvas.text(
                "inter-med",
                11.5F,
                j + h / 2.0F,
                g,
                18,
                i == this.g.th.text ? i : Theme.mix(i, this.g.th.text, 0.25F),
                string1);
        this.g.hit(j, g - 14.0F, h, 28.0F, runnable, null);
        return j - 8.0F;
    }

    private float chip(Canvas canvas, float f, float g, String string, int i) {
        float h = canvas.textWidth("inter-med", 10.5F, string) + 16.0F;
        canvas.rect(f, g - 9.5F, h, 19.0F, Math.min(9.5F, this.g.ctlR()), Theme.a(i, 0.13F));
        canvas.text(
                "inter-med", 10.5F, f + h / 2.0F, g, 18, Theme.mix(i, this.g.th.text, 0.2F), string);
        return f + h + 6.0F;
    }

    private float drawMine(Canvas canvas, float f, float g, float h, float i) {
        List<Script> list = ScriptManager.all();
        float j = 118.0F;
        float k = g;
        this.g.button(
                canvas,
                "api/new",
                f,
                g,
                j,
                32.0F,
                "New Script",
                true,
                () ->
                        this.g.openList(
                                "api/new",
                                f,
                                k,
                                180.0F,
                                32.0F,
                                180.0F,
                                new ArrayList<>(Samples.ALL.keySet()),
                                "",
                                this::create));
        this.g.button(
                canvas,
                "api/folder",
                f + j + 10.0F,
                g,
                108.0F,
                32.0F,
                "Open Folder",
                false,
                () -> ConfigFiles.reveal(ScriptManager.dir()));
        int l = 0;
        int m = 0;

        for (Script script : (Iterable<Script>) list) {
            if (script.running()) {
                l++;
            } else if (script.state == Script.State.ERROR) {
                m++;
            }
        }

        if (!list.isEmpty()) {
            String string4 = "inter";
            float o = f + h - 4.0F;
            float p = g + 16.0F;
            int q = this.g.th.muted;
            String string5 = count(list.size(), "script");
            String string6;
            if (m == 0) {
                string6 = "";
            } else {
                String string = String.valueOf(m);
                string6 = ", " + string + " stopped";
            }

            String string3 = String.valueOf(string6);
            String string2 = String.valueOf(l);
            String string1 = String.valueOf(string5);
            canvas.text(
                    string4,
                    11.5F,
                    o,
                    p,
                    20,
                    q,
                    string1 + ", " + string2 + " on" + string3);
        }

        g += 48.0F;
        if (list.isEmpty()) {
            return this.empty(canvas, f, g, h, "No scripts yet", "Start with New Script, get one from Browse, or let an AI write one for you.");
        }

        int n = 0;

        for (Script script1 : (Iterable<Script>) list) {
            g =
                    this.scriptCard(
                                    canvas,
                                    script1,
                                    f,
                                    g,
                                    h,
                                    Anim.easeOutQuart((i - 0.007F * Math.min(n++, 12)) / 0.2F))
                            + this.g.gnum("Card Spacing", 8.0);
        }

        return g + 8.0F;
    }

    private float empty(Canvas canvas, float f, float g, float h, String string, String string1) {
        Icons.draw(
                canvas, "Clarity API", f + h / 2.0F, g + 52.0F, 30.0F, Theme.a(this.g.th.muted, 0.7F));
        canvas.text("inter-sb", 14.5F, f + h / 2.0F, g + 90.0F, 18, this.g.th.text, string);
        canvas.text("inter", 12.0F, f + h / 2.0F, g + 112.0F, 18, this.g.th.muted, string1);
        return g + 150.0F;
    }

    private float scriptCard(Canvas canvas, Script script, float f, float g, float h, float i) {
        boolean bl = script.state == Script.State.ASKING;
        List<String[]> list = bl ? wants(script.header, ScriptManager.missing(script)) : List.of();
        float j = 62 + (bl ? 14 + list.size() * 38 + 44 : 0);
        if (!(g + j < this.g.clipY - 4.0F) && !(g > this.g.clipY + this.g.clipH + 4.0F)) {
            ScriptManager.Info info;
            float k;
            float m;
            float q;
            String string14;
            boolean bl3;
            label107:
            {
                info = ScriptManager.info(script.id);
                k = g + (this.g.pageSlide ? (1.0F - i) * 14.0F : 0.0F);
                Anim anim = this.g.an;
                String string2 = String.valueOf(script.id);
                float l =
                        anim.to(
                                "scr:" + string2,
                                this.g.in(f, k, h, j) && this.g.pop == null ? 1.0F : 0.0F,
                                14.0F);
                m = k + 31.0F;
                canvas.save();
                canvas.alpha(i);
                this.card(canvas, f, k, h, j, l);
                this.g.hit(
                        f,
                        k,
                        h,
                        62.0F,
                        () -> this.edit(script),
                        () -> this.menu(script, f + h - 69.0F, m));
                q = f + h - 18.0F;
                boolean bl1 =
                        info.enabled
                                && !bl
                                && script.state != Script.State.BLOCKED
                                && script.state != Script.State.ERROR;
                ClickGui clickGui = this.g;
                String string3 = String.valueOf(script.id);
                clickGui.drawSwitch(
                        canvas, "scrsw:" + string3, q - 37.0F, m - 10.5F, 37.0F, 21.0F, bl1);
                this.g.hit(
                        q - 41.0F,
                        m - 14.0F,
                        45.0F,
                        28.0F,
                        () -> {
                            if (script.state == Script.State.BLOCKED) {
                                this.g.toast(script.error);
                            } else if (bl) {
                                this.g.toast("Press Allow and Run first");
                            } else if (bl1 || this.user()) {
                                ScriptManager.enable(script, !bl1);
                            }
                        },
                        null);
                q -= 51.0F;
                String string4 = String.valueOf(script.id);
                string14 = "dots:" + string4;
                if (this.g.pop != null) {
                    String string5 = String.valueOf(script.id);
                    if (("scrmenu:" + string5).equals(this.g.pop.id)) {
                        bl3 = true;
                        break label107;
                    }
                }

                bl3 = false;
            }

            q = this.dots(canvas, string14, q, m, bl3, () -> this.menu(script, f + h - 69.0F, m));
            if (ScriptCloud.updatable(script)) {
                String string6 = String.valueOf(script.id);
                q =
                        this.action(
                                canvas,
                                "up:" + string6,
                                q,
                                m,
                                "Update",
                                this.g.th.text,
                                () -> this.view(info.cloud));
            }

            String string7 = String.valueOf(script.id);
            q =
                    this.action(
                            canvas,
                            "ed:" + string7,
                            q,
                            m,
                            "Edit",
                            this.g.th.text,
                            () -> this.edit(script));
            String string = this.g.ellipsize(canvas, "inter-sb", 14.0F, script.id, (q - f) * 0.5F);
            canvas.text("inter-sb", 14.0F, f + 18.0F, k + 22.0F, 17, this.g.th.text, string);
            float n = f + 18.0F + canvas.textWidth("inter-sb", 14.0F, string) + 10.0F;
            if (info.mine) {
                n = this.chip(canvas, n, k + 22.0F, "Shared", -12855686);
            } else if (!info.cloud.isEmpty()) {
                float r = k + 22.0F;
                String string8 = String.valueOf(info.author);
                n = this.chip(canvas, n, r, "By " + string8, this.g.th.muted);
            }

            if (openId == null
                    && script.running()
                    && script.settled()
                    && script.msPerFrame() > 1.5) {
                this.chip(
                        canvas,
                        n,
                        k + 22.0F,
                        String.format(Locale.ROOT, "Slow, %.1f ms", script.msPerFrame()),
                        -15253);
            }

            boolean bl2 = script.error != null && script.state != Script.State.OFF;
            String string13;
            if (bl2) {
                string13 = script.running() ? "Running with an error. " : "Stopped. ";
                String string10 = String.valueOf(plain(script, script.error));
                String string9 = String.valueOf(string13);
                string13 = string9 + string10;
            } else {
                string13 =
                        bl
                                ? "Needs your permission before it runs"
                                : (!script.header.description().isEmpty()
                                        ? script.header.description()
                                        : (!about(info).isEmpty()
                                                ? about(info)
                                                : (script.modules().isEmpty()
                                                        ? "No description"
                                                        : modules(script))));
            }

            String string1 = string13;
            canvas.text(
                    "inter",
                    12.0F,
                    f + 18.0F,
                    k + 42.0F,
                    17,
                    bl2 ? this.soften(-43920) : (bl ? this.soften(-15253) : this.g.th.muted),
                    this.g.ellipsize(canvas, "inter", 12.0F, string1, q - f - 24.0F));
            if (bl) {
                float o = k + 62.0F;
                canvas.line(f + 18.0F, o, f + h - 18.0F, o, 1.0F, Theme.a(this.g.th.border, 0.6F));
                o = this.perms(canvas, list, f + 18.0F, o + 10.0F, h - 36.0F) + 6.0F;
                String string11 = String.valueOf(script.id);
                float p =
                        this.action(
                                canvas,
                                "no:" + string11,
                                f + h - 18.0F,
                                o + 14.0F,
                                "Keep Off",
                                this.g.th.muted,
                                () -> ScriptManager.enable(script, false));
                String string12 = String.valueOf(script.id);
                this.action(
                        canvas,
                        "yes:" + string12,
                        p,
                        o + 14.0F,
                        "Allow and Run",
                        this.g.th.text,
                        () -> {
                            if (this.user()) {
                                ScriptManager.allow(script);
                            }
                        });
                canvas.text("inter", 11.5F, f + 18.0F, o + 14.0F, 17, this.g.th.muted, "Only allow this if you trust the script.");
            }

            canvas.restore();
            return g + j;
        } else {
            return g + j;
        }
    }

    private int soften(int i) {
        return this.g.th.light
                ? Theme.mix(i, -16777216, 0.35F)
                : Theme.mix(i, this.g.th.text, 0.25F);
    }

    private float dots(
            Canvas canvas, String string, float f, float g, boolean bl, Runnable runnable) {
        float h =
                this.g.an.to(
                        string,
                        !bl
                                        && (!this.g.in(f - 28.0F, g - 14.0F, 28.0F, 28.0F)
                                                || this.g.pop != null)
                                ? 0.0F
                                : 1.0F,
                        16.0F);
        if (h > 0.01F) {
            canvas.rect(
                    f - 28.0F,
                    g - 14.0F,
                    28.0F,
                    28.0F,
                    this.g.ctlR(),
                    Theme.a(this.g.th.text, 0.08F * h));
        }

        for (int i = -1; i < 2; i++) {
            canvas.circle(
                    f - 14.0F + i * 5, g, 1.5F, Theme.mix(this.g.th.muted, this.g.th.text, h));
        }

        this.g.hit(f - 28.0F, g - 14.0F, 28.0F, 28.0F, runnable, null);
        return f - 34.0F;
    }

    private static String plain(Script script, String string) {
        string = string.replace('\n', ' ');
        String string1 = String.valueOf(script.id);
        int i = string.indexOf(string1 + ":");
        int j = i + script.id.length() + 1;
        int k = j;
        if (i < 0) {
            return string;
        }

        while (k < string.length() && Character.isDigit(string.charAt(k))) {
            k++;
        }

        String string5;
        if (k != j && k < string.length() && string.charAt(k) == ':') {
            string5 = string.substring(0, i);
            String string6 = string.substring(j, k);
            String string4 = String.valueOf(string.substring(k + 1));
            String string3 = String.valueOf(string6);
            String string2 = String.valueOf(string5);
            string5 = string2 + "Line " + string3 + "." + string4;
        } else {
            string5 = string;
        }

        return string5;
    }

    private static String modules(Script script) {
        StringBuilder stringBuilder = new StringBuilder();

        for (ScriptModule scriptModule : script.modules()) {
            stringBuilder
                    .append(stringBuilder.isEmpty() ? "" : ", ")
                    .append(scriptModule.getName())
                    .append(" in ")
                    .append(scriptModule.getCategory());
        }

        return stringBuilder.toString();
    }

    private static List<String[]> wants(Header header, List<Perm> list) {
        ArrayList<String[]> arrayList = new ArrayList<>();

        for (Perm perm : (Iterable<Perm>) list) {
            String[] strings = new String[] {perm.title, null};
            String string1;
            if (perm == Perm.WEB) {
                String string = String.valueOf(String.join(", ", header.sites()));
                string1 = "It can send data to " + string + " and get answers back.";
            } else {
                string1 = perm.detail;
            }

            strings[1] = string1;
            arrayList.add(strings);
        }

        return arrayList;
    }

    private float perms(Canvas canvas, List<String[]> list, float f, float g, float h) {
        for (String[] strings : (Iterable<String[]>) list) {
            Icons.draw(canvas, "shield", f + 8.0F, g + 17.0F, 15.0F, this.soften(-15253));
            canvas.text("inter-med", 12.5F, f + 26.0F, g + 10.0F, 17, this.g.th.text, strings[0]);
            canvas.text(
                    "inter",
                    11.5F,
                    f + 26.0F,
                    g + 26.0F,
                    17,
                    this.g.th.muted,
                    this.g.ellipsize(canvas, "inter", 11.5F, strings[1], h - 26.0F));
            g += 38.0F;
        }

        return g;
    }

    private static String about(ScriptManager.Info info) {
        if (info.about.isEmpty() && !info.cloud.isEmpty()) {
            ScriptCloud.Meta meta = ScriptCloud.latest(info.cloud);
            return meta == null ? "" : meta.description();
        } else {
            return info.about;
        }
    }

    private static boolean theirs(Script script) {
        ScriptManager.Info info = ScriptManager.info(script.id);
        return !info.mine
                && !info.cloud.isEmpty()
                && ScriptManager.hash(script.source).equals(info.hash);
    }

    private void menu(Script script, float f, float g) {
        ScriptManager.Info info = ScriptManager.info(script.id);
        ArrayList<String> arrayList =
                new ArrayList<>(
                        List.of(info.mine ? "Share Update" : (theirs(script) ? "Copy Share Code" : "Share")));
        if (info.mine) {
            arrayList.add("Copy Share Code");
            arrayList.add("Stop Sharing");
        }

        if (!info.granted.isEmpty()) {
            arrayList.add("Take Back Permissions");
        }

        arrayList.add("Delete");
        ClickGui clickGui = this.g;
        String string = String.valueOf(script.id);
        clickGui.openList(
                "scrmenu:" + string,
                f - 190.0F,
                g - 14.0F,
                190.0F,
                28.0F,
                190.0F,
                arrayList,
                "",
                string1 -> this.pick(script, string1));
    }

    private void pick(Script script, String string) {
        ScriptManager.Info info = ScriptManager.info(script.id);
        switch (string) {
            case "Share", "Share Update":
                this.share(script);
                break;
            case "Copy Share Code":
                this.g.store.setClipboard(info.cloud);
                ClickGui clickGui1 = this.g;
                String string1 = String.valueOf(info.cloud);
                clickGui1.toast("Copied code " + string1);
                break;
            case "Stop Sharing":
                ScriptCloud.Meta meta = ScriptCloud.latest(info.cloud);
                if (meta == null) {
                    this.g.toast("Not connected to Clarity");
                } else if (this.user()) {
                    ScriptCloud.remove(meta, false, this.g::toast);
                }
                break;
            case "Take Back Permissions":
                ScriptManager.revoke(script);
                ClickGui clickGui = this.g;
                String string2 = String.valueOf(script.id);
                clickGui.toast(string2 + " has no permissions now");
                break;
            case "Delete":
                String string3 = String.valueOf(script.id);
                if (!this.sure("scrdel:" + string3)) {
                    return;
                }

                ScriptManager.delete(script);
                ClickGui clickGui2 = this.g;
                String string4 = String.valueOf(script.id);
                clickGui2.toast("Deleted " + string4);

            default:
                break;
        }
    }

    private boolean sure(String string) {
        boolean[] bl = new boolean[1];
        this.g.confirm(string, () -> bl[0] = true);
        if (!bl[0]) {
            this.g.toast("Do that again to confirm");
        }

        return bl[0];
    }

    private float backButton(Canvas canvas, float f, float g) {
        float h = this.g.an.to("api:back", this.g.in(f, g, 32.0F, 32.0F) ? 1.0F : 0.0F, 18.0F);
        canvas.rect(
                f, g, 32.0F, 32.0F, this.g.ctl(1.0F), Theme.a(this.g.th.text, 0.06F + 0.07F * h));
        canvas.save();
        canvas.translate(f + 16.0F, g + 16.0F);
        canvas.rotate((float) (Math.PI / 2));
        Icons.draw(
                canvas, "down", 0.0F, 0.0F, 15.0F, Theme.mix(this.g.th.muted, this.g.th.text, h));
        canvas.restore();
        this.g.hit(f, g, 32.0F, 32.0F, this::back, null);
        return f + 42.0F;
    }

    private void codeBox(
            Canvas canvas, CodeEditor codeEditor, float f, float g, float h, float i, float j) {
        float k = this.g.cardR();
        canvas.rect(
                f,
                g,
                h,
                i,
                k,
                Theme.a(
                        Theme.mix(this.g.th.bg, -16777216, this.g.th.light ? 0.0F : 0.25F),
                        this.g.th.light ? 0.9F : 0.72F));
        canvas.stroke(
                f, g, h, i, k, 1.0F, Theme.a(this.g.th.border, codeEditor.focused ? 0.95F : 0.6F));
        float l = codeEditor.slides() ? 14.0F : 0.0F;
        codeEditor.draw(
                canvas,
                this.g.th,
                f + 2.0F,
                g + 2.0F,
                h - 4.0F - l,
                i - 4.0F,
                j,
                codeEditor.focused && this.g.focused == null);
        this.g.hit(
                f,
                g,
                h,
                i,
                () -> {
                    this.g.focused = null;
                    codeEditor.press(this.g.wmx, this.g.wmy);
                    this.g.drag2 = o -> codeEditor.drag(o[0], o[1]);
                },
                null,
                codeEditor::wheel);
        if (codeEditor.slides()) {
            float m = codeEditor.barH() * (i - 16.0F) / i;
            float n = g + 8.0F + (i - 16.0F - m) * (codeEditor.scroll() / codeEditor.maxY());
            canvas.rect(f + h - 11.0F, n, 4.0F, m, 2.0F, Theme.a(this.g.th.text, 0.2F));
            this.g.scrollBarHit(
                    f + h - 11.0F,
                    g + 8.0F,
                    4.0F,
                    i - 16.0F,
                    m,
                    codeEditor.maxY(),
                    codeEditor::scrollTo);
        }

        codeEditor.drawHints(canvas, this.g.th, this.g.popR());
    }

    private float drawEditor(
            Canvas canvas, Script script, float f, float g, float h, float i, float j) {
        if (!script.source.equals(seenSource)) {
            if (!CODE.dirty()) {
                CODE.load(script.source);
            } else {
                this.g.toast("The file changed outside the game");
            }

            seenSource = script.source;
        }

        if (!CODE.dirty()) {
            CODE.error =
                    script.error == null
                            ? null
                            : plain(script, script.error).replaceFirst("^Line \\d+\\. ", "");
            CODE.errorLine =
                    script.error != null && script.state != Script.State.OFF ? script.errorLine : 0;
        }

        this.backButton(canvas, f, g);
        ScriptManager.Info info = ScriptManager.info(script.id);
        float k = f + h;
        float l = 126.0F;
        this.g.button(
                canvas,
                "api/run",
                k - l,
                g,
                l,
                32.0F,
                !script.running() && !CODE.dirty() ? "Run" : "Save and Run",
                true,
                () -> {
                    if (CODE.dirty() || this.user()) {
                        this.save(true);
                    }
                });
        k -= l + 10.0F;
        boolean bl = script.running() || script.state == Script.State.ASKING;
        if (bl) {
            this.g.button(
                    canvas,
                    "api/stop",
                    k - 64.0F,
                    g,
                    64.0F,
                    32.0F,
                    "Stop",
                    false,
                    () -> ScriptManager.enable(script, false));
            k -= 74.0F;
        }

        float m = info.mine ? 108.0F : 74.0F;
        this.g.button(
                canvas,
                "api/share",
                k - m,
                g,
                m,
                32.0F,
                info.mine ? "Share Update" : "Share",
                false,
                () -> {
                    if (CODE.dirty()) {
                        this.save(false);
                    }

                    this.share(script);
                });
        k -= m + 10.0F;
        this.g.button(
                canvas,
                "api/out",
                k - 84.0F,
                g,
                84.0F,
                32.0F,
                console ? "Hide Log" : "Show Log",
                false,
                () -> console = !console);
        String string2 = "inter";
        float p = f + 44.0F;
        float q = g + 16.0F;
        int r = this.g.th.muted;
        String string1 = String.valueOf(CODE.column());
        String string = String.valueOf(CODE.line());
        canvas.text(string2, 11.5F, p, q, 17, r, "Line " + string + ", column " + string1);
        g += 42.0F;
        if (script.state == Script.State.ASKING && !CODE.dirty()) {
            List<String[]> list = wants(script.header, ScriptManager.missing(script));
            float n = 18 + list.size() * 38;
            this.card(canvas, f, g, h, n, 0.0F);
            this.perms(canvas, list, f + 16.0F, g + 9.0F, h - 190.0F);
            this.action(
                    canvas,
                    "edyes",
                    f + h - 16.0F,
                    g + n / 2.0F,
                    "Allow and Run",
                    this.g.th.text,
                    () -> {
                        if (this.user()) {
                            ScriptManager.allow(script);
                        }
                    });
            g += n + 10.0F;
        }

        float o = console ? Math.min(132.0F, (i - g) * 0.32F) : 0.0F;
        this.codeBox(canvas, CODE, f, g, h, i - g - (console ? o + 8.0F : 0.0F), j);
        if (console) {
            this.drawLog(canvas, script, f, i - o, h, o);
        }

        return i;
    }

    private void drawLog(Canvas canvas, Script script, float f, float g, float h, float i) {
        this.card(canvas, f, g, h, i, 0.0F);
        List<Script.Line> list = script.lines();
        float j = 17.0F;
        float k = Math.max(0.0F, list.size() * j - (i - 20.0F));
        editorScroll = Math.max(0.0F, Math.min(k, editorScroll));
        this.g.hit(
                f,
                g,
                h,
                i,
                () -> {},
                null,
                float1 ->
                        editorScroll =
                                Math.max(0.0F, Math.min(k, editorScroll + float1 * j * 2.0F)));
        if (list.isEmpty()) {
            canvas.text("inter", 11.5F, f + 14.0F, g + 20.0F, 17, this.g.th.muted, "What your script prints shows up here.");
        }

        canvas.save();
        canvas.scissor(f + 2.0F, g + 5.0F, h - 4.0F, i - 10.0F);

        for (int l = list.size() - 1; l >= 0; l--) {
            float m =
                    Math.min(g + i - 17.0F, g + 11.5F + list.size() * j - j / 2.0F)
                            - (list.size() - 1 - l) * j
                            + editorScroll;
            if (!(m > g + i + j)) {
                if (m < g - j) {
                    break;
                }

                Script.Line line = (Script.Line) list.get(l);
                int n =
                        line.level() == Script.Level.ERROR
                                ? this.soften(-43920)
                                : (line.level() == Script.Level.WARN
                                        ? this.soften(-15253)
                                        : this.g.th.text);
                canvas.text(
                        "jetbrainsmono",
                        11.5F,
                        f + 14.0F,
                        m,
                        17,
                        n,
                        this.g.ellipsize(
                                canvas, "jetbrainsmono", 11.5F, plain(script, line.text()), h - 80.0F));
                Matcher matcher =
                        line.level() == Script.Level.ERROR ? LINE.matcher(line.text()) : null;
                if (matcher != null && matcher.find()) {
                    int o = Integer.parseInt(matcher.group(1));
                    this.g.hit(
                            f + 8.0F,
                            m - j / 2.0F,
                            h - 80.0F,
                            j,
                            () -> CODE.jump(o),
                            null,
                            float1 ->
                                    editorScroll =
                                            Math.max(
                                                    0.0F,
                                                    Math.min(k, editorScroll + float1 * j * 2.0F)));
                }
            }
        }

        canvas.restore();
        if (!list.isEmpty()) {
            float p =
                    this.g.an.to(
                            "api:clear",
                            this.g.in(f + h - 58.0F, g + 9.0F, 50.0F, 22.0F) ? 1.0F : 0.0F,
                            16.0F);
            canvas.text(
                    "inter-med",
                    11.0F,
                    f + h - 14.0F,
                    g + 20.0F,
                    20,
                    Theme.mix(this.g.th.muted, this.g.th.text, p),
                    "Clear");
            this.g.hit(f + h - 58.0F, g + 9.0F, 50.0F, 22.0F, script::clearLines, null);
        }
    }

    private float drawView(Canvas canvas, float f, float g, float h, float i, float j) {
        ScriptCloud.Meta meta = viewMeta;
        this.backButton(canvas, f, g);
        Script script = ScriptCloud.installed(meta.id());
        boolean bl = script != null && ScriptManager.info(script.id).revision >= meta.revision();
        boolean bl1 =
                script != null
                        && !ScriptManager.hash(script.source)
                                .equals(ScriptManager.info(script.id).hash);
        float k = f + h;
        float l = bl ? 128.0F : 104.0F;
        if (bl) {
            this.g.button(
                    canvas, "api/get", k - l, g, l, 32.0F, "Open in Editor", true, () -> this.edit(script));
        } else {
            this.g.button(
                    canvas,
                    "api/get",
                    k - l,
                    g,
                    l,
                    32.0F,
                    script != null ? "Update" : "Install",
                    true,
                    () -> {
                        if (this.user()) {
                            if (bl1 && !ScriptManager.info(script.id).mine) {
                                String string2 = String.valueOf(meta.id());
                                if (!this.sure("scrup:" + string2)) {
                                    this.g.toast("You edited this script. Updating replaces your changes");
                                    return;
                                }
                            }

                            ScriptCloud.install(
                                    meta,
                                    viewSource,
                                    string3 -> {
                                        if (string3 != null) {
                                            this.g.toast(string3);
                                        } else {
                                            ClickGui clickGui = this.g;
                                            String string6 =
                                                    script != null ? "Updated " : "Installed ";
                                            String string5 = String.valueOf(meta.name());
                                            String string4 = String.valueOf(string6);
                                            clickGui.toast(string4 + string5);
                                            tab = "My Scripts";
                                            this.back();
                                        }
                                    });
                        }
                    });
        }

        k -= l + 10.0F;
        if (!meta.mine()) {
            this.g.button(
                    canvas,
                    "api/report",
                    k - 74.0F,
                    g,
                    74.0F,
                    32.0F,
                    "Report",
                    false,
                    () -> {
                        if (this.user()) {
                            this.g.openList(
                                    "api/report",
                                    f + h - 250.0F,
                                    this.g.clipY + 8.0F,
                                    210.0F,
                                    32.0F,
                                    210.0F,
                                    List.of("Harmful", "Spam", "Copied Without Permission", "Does Not Work"),
                                    "",
                                    string2 -> ScriptCloud.report(meta, string2, this.g::toast));
                        }
                    });
            k -= 84.0F;
        }

        this.g.button(
                canvas,
                "api/code",
                k - 128.0F,
                g,
                128.0F,
                32.0F,
                "Copy Share Code",
                false,
                () -> {
                    this.g.store.setClipboard(meta.id());
                    ClickGui clickGui = this.g;
                    String string2 = String.valueOf(meta.id());
                    clickGui.toast("Copied code " + string2);
                });
        g += 42.0F;
        Header header = Header.parse(viewSource, meta.name());
        List<String[]> list = wants(header, new ArrayList<>(header.permissions()));

        for (String string : meta.notes()) {
            list.add(new String[] {"Look closely", string});
        }

        List<String> list1 =
                meta.description().isEmpty()
                        ? List.of()
                        : this.g.wrap(canvas, "inter", 12.5F, meta.description(), h - 32.0F);
        float n =
                16
                        + list1.size() * 18
                        + (list1.isEmpty() ? 0 : 6)
                        + (list.isEmpty() ? 26 : list.size() * 38)
                        + 4;
        this.card(canvas, f, g, h, n, 0.0F);
        float m = g + 12.0F;

        for (String string1 : (Iterable<String>) list1) {
            canvas.text("inter", 12.5F, f + 16.0F, m + 9.0F, 17, this.g.th.text, string1);
            m += 18.0F;
        }

        if (!list1.isEmpty()) {
            m += 6.0F;
        }

        if (list.isEmpty()) {
            Icons.draw(canvas, "shield", f + 24.0F, m + 11.0F, 15.0F, this.soften(-12855686));
            canvas.text("inter", 12.0F, f + 42.0F, m + 11.0F, 17, this.g.th.muted, "Asks for no permissions. Scripts can never open your files or your account.");
        } else {
            this.perms(canvas, list, f + 16.0F, m, h - 32.0F);
        }

        g += n + 10.0F;
        this.codeBox(canvas, VIEW, f, g, h, Math.max(140.0F, i - g), j);
        return Math.max(i, g + 140.0F);
    }

    private float drawShare(Canvas canvas, float f, float g, float h, Script script) {
        this.backButton2(canvas, f, g);
        g += 42.0F;
        if (!ScriptCloud.available()) {
            return this.offline(canvas, f, g, h);
        }

        ScriptManager.Info info = ScriptManager.info(script.id);
        float i = f + 18.0F;
        float j = h - 36.0F;
        float k = g;
        float l = this.g.measured.getOrDefault("§api:share", 230.0F);
        this.card(canvas, f, g, h, l, 0.0F);
        g += 20.0F;
        this.label(canvas, "Name", i, g);
        this.label(canvas, "Who can see it", i + j - 170.0F, g);
        g += 14.0F;
        this.g.inputBox(canvas, "apiName", this.name, i, g, j - 180.0F, 34.0F, "Name your script");
        this.g.dropdown(
                canvas,
                "api/vis",
                i + j - 170.0F,
                g + 17.0F,
                170.0F,
                34.0F,
                ScriptCloud.VISIBILITIES,
                this.visibility,
                string2 -> this.visibility = string2);
        g += 52.0F;
        this.label(canvas, "Description", i, g);
        g += 14.0F;
        this.g.inputBox(canvas, "apiAbout", this.about, i, g, j, 34.0F, "What does it do?");
        g += 50.0F;
        String string1 = "inter";
        int o = this.g.th.muted;

        canvas.text(
                string1,
                12.0F,
                i,
                g,
                17,
                o,
                switch (this.visibility) {
                    case "Public" ->
                            "Everyone finds it in Browse and can read, install and change their own copy.";
                    case "Unlisted" ->
                            "Only people with the code can open it.";
                    default -> "Only you can open it, on any PC you sign in on.";
                });
        g += 20.0F;
        List<String[]> list = wants(script.header, new ArrayList<>(script.header.permissions()));
        if (!list.isEmpty()) {
            g += 12.0F;

            for (String[] strings : (Iterable<String[]>) list) {
                strings[1] = strings[1].replace(" as you", " as them");
            }

            canvas.text("inter-med", 12.0F, i, g, 17, this.g.th.text, "People have to allow this before it runs");
            g = this.perms(canvas, list, i, g + 12.0F, j);
        }

        g += 8.0F;
        this.g.button(
                canvas,
                "api/put",
                i,
                g,
                130.0F,
                32.0F,
                info.mine ? "Share Update" : "Share",
                true,
                () -> {
                    if (this.user() && !this.loading) {
                        if (this.name.text.isBlank()) {
                            this.g.toast("Give it a name");
                        } else {
                            this.loading = true;
                            ScriptCloud.publish(
                                    script,
                                    this.name.text.trim(),
                                    this.about.text.trim(),
                                    this.visibility,
                                    (meta, string2) -> {
                                        this.loading = false;
                                        if (string2 != null) {
                                            this.g.toast(string2);
                                        } else {
                                            shareId = null;
                                            this.g.store.setClipboard(meta.id());
                                            ClickGui clickGui = this.g;
                                            String string3 = String.valueOf(meta.id());
                                            clickGui.toast("Shared. Copied code " + string3);
                                            this.g.resetScroll();
                                        }
                                    });
                        }
                    }
                });
        if (info.mine) {
            string1 = "inter";
            float m = i + 146.0F;
            float n = g + 16.0F;
            o = this.g.th.muted;
            String string = String.valueOf(info.cloud);
            canvas.text(string1, 12.0F, m, n, 17, o, "Code " + string);
        }

        g += 50.0F;
        this.g.measured.put("§api:share", g - k);
        return g + 8.0F;
    }

    private void label(Canvas canvas, String string, float f, float g) {
        canvas.text("inter-med", 11.5F, f, g, 17, this.g.th.muted, string);
    }

    private void backButton2(Canvas canvas, float f, float g) {
        this.backButton(canvas, f, g);
        this.g.hit(
                f,
                g,
                32.0F,
                32.0F,
                () -> {
                    shareId = null;
                    this.g.resetScroll();
                },
                null);
    }

    private float offline(Canvas canvas, float f, float g, float h) {
        this.card(canvas, f, g, h, 64.0F, 0.0F);
        Icons.draw(canvas, "cloud", f + 30.0F, g + 32.0F, 20.0F, this.g.th.muted);
        canvas.text(
                "inter-sb",
                13.5F,
                f + 54.0F,
                g + 24.0F,
                17,
                this.g.th.text,
                String.valueOf(ScriptCloud.why()));
        String string1 = "inter";
        float i = f + 54.0F;
        float j = g + 43.0F;
        int k = this.g.th.muted;
        ClickGui clickGui = this.g;
        String string2 = "inter";
        String string =
                String.valueOf(
                        PresenceClient.state() == PresenceClient.State.CONNECTED
                                ? ""
                                : PresenceClient.statusLine());
        canvas.text(
                string1,
                11.5F,
                i,
                j,
                17,
                k,
                clickGui.ellipsize(canvas, string2, 11.5F, "Shared scripts use your Clarity connection. " + string, h - 210.0F));
        if (!FriendManager.bool("Online Features")) {
            this.g.button(
                    canvas,
                    "api/online",
                    f + h - 136.0F,
                    g + 17.0F,
                    120.0F,
                    30.0F,
                    "Turn On",
                    true,
                    () -> FriendManager.setSetting("Online Features", true));
        }

        return g + 78.0F;
    }

    private float drawBrowse(Canvas canvas, float f, float g, float h, float i) {
        if (!ScriptCloud.available()) {
            return this.offline(canvas, f, g, h);
        }

        ScriptCloud.View view = ScriptCloud.BROWSE;
        String string = this.search.text.trim();
        if (!string.equals(this.seen)) {
            this.seen = string;
            this.seenAt = this.g.time;
        }

        if (!string.equals(ScriptCloud.query) && this.g.time - this.seenAt > 0.35F) {
            ScriptCloud.query = string;
            ScriptCloud.browse(false);
        } else if (!view.loading && System.currentTimeMillis() - view.loadedAt > 60000L) {
            ScriptCloud.browse(false);
        }

        float j = 150.0F;
        float k = h - j * 2.0F - 20.0F;
        this.g.inputBox(canvas, "apiSearch", this.search, f, g, k, 34.0F, "Search scripts and authors");
        Icons.draw(canvas, "search", f + k - 18.0F, g + 17.0F, 13.0F, this.g.th.muted);
        this.g.dropdown(
                canvas,
                "api/sort",
                f + k + 10.0F,
                g + 17.0F,
                j,
                34.0F,
                ScriptCloud.SORTS,
                ScriptCloud.sort,
                string4 -> {
                    ScriptCloud.sort = string4;
                    ScriptCloud.browse(false);
                });
        ArrayList<String> arrayList = new ArrayList<>(List.of("Everyone", "Liked By Me", "Shared By Me"));
        if (GlobalChat.isAdmin()) {
            arrayList.add("Reported");
        }

        this.g.dropdown(
                canvas,
                "api/scope",
                f + k + 20.0F + j,
                g + 17.0F,
                j,
                34.0F,
                arrayList,
                ScriptCloud.scope,
                string4 -> {
                    ScriptCloud.scope = string4;
                    ScriptCloud.browse(false);
                });
        g += 44.0F;
        this.g.inputBox(canvas, "apiCode", this.code, f, g, 190.0F, 32.0F, "Paste a share code");
        canvas.save();
        canvas.alpha(this.g.an.to("api:open", this.code.text.isBlank() ? 0.45F : 1.0F, 18.0F));
        this.g.button(
                canvas, "api/open", f + 198.0F, g, 74.0F, 32.0F, "Open", false, this::openCode);
        canvas.restore();
        float l = f + 288.0F;
        if (!ScriptCloud.author.isEmpty()) {
            String string3 = "inter-med";
            String string1 = String.valueOf(ScriptCloud.author);
            float m = canvas.textWidth(string3, 12.0F, "By " + string1) + 40.0F;
            canvas.rect(l, g + 3.0F, m, 26.0F, this.g.ctlR(), Theme.a(this.g.th.text, 0.08F));
            string3 = "inter-med";
            float o = l + 12.0F;
            float p = g + 16.0F;
            int q = this.g.th.text;
            String string2 = String.valueOf(ScriptCloud.author);
            canvas.text(string3, 12.0F, o, p, 17, q, "By " + string2);
            Icons.draw(canvas, "close", l + m - 15.0F, g + 16.0F, 10.0F, this.g.th.muted);
            this.g.hit(
                    l,
                    g + 3.0F,
                    m,
                    26.0F,
                    () -> {
                        ScriptCloud.author = "";
                        ScriptCloud.browse(false);
                    },
                    null);
        }

        canvas.text(
                "inter",
                11.5F,
                f + h - 4.0F,
                g + 16.0F,
                20,
                this.g.th.muted,
                view.loading ? "Loading" : count(view.total, "script"));
        g += 46.0F;
        if (view.error != null) {
            return this.g.empty(canvas, f, g, h, view.error);
        }

        if (view.items.isEmpty()) {
            return view.loading
                    ? g + 90.0F
                    : this.empty(
                            canvas,
                            f,
                            g,
                            h,
                            string.isEmpty() ? "Nothing here yet" : "Nothing found",
                            string.isEmpty() ? "Share one of your scripts to be the first." : "Try another word.");
        }

        int n = 0;

        for (ScriptCloud.Meta meta : view.items) {
            g =
                    this.metaCard(
                                    canvas,
                                    meta,
                                    f,
                                    g,
                                    h,
                                    Anim.easeOutQuart((i - 0.007F * Math.min(n++, 12)) / 0.2F))
                            + this.g.gnum("Card Spacing", 8.0);
        }

        if (view.more()) {
            this.g.button(
                    canvas,
                    "api/more",
                    f + h / 2.0F - 70.0F,
                    g + 4.0F,
                    140.0F,
                    32.0F,
                    view.loading ? "Loading" : "Load More",
                    false,
                    () -> ScriptCloud.browse(true));
            g += 46.0F;
        }

        return g + 8.0F;
    }

    void openCode() {
        String string = ScriptCloud.code(this.code.text);
        if (string.isEmpty()) {
            this.g.toast("Type a script code");
        } else {
            this.view(string);
        }
    }

    private float metaCard(
            Canvas canvas, ScriptCloud.Meta meta, float f, float g, float h, float i) {
        List<String> list =
                meta.description().isEmpty()
                        ? List.of()
                        : this.g.wrap(canvas, "inter", 12.0F, meta.description(), h - 250.0F);
        if (list.size() > 2) {
            String string19 = (String) list.get(0);
            ClickGui clickGui = this.g;
            String string20 = "inter";
            String string4 = String.valueOf((String) list.get(1));
            list =
                    List.of(
                            string19,
                            clickGui.ellipsize(
                                    canvas, string20, 12.0F, string4 + " …", h - 250.0F));
        }

        boolean bl = GlobalChat.isAdmin() && ScriptCloud.scope.equals("Reported");
        float j = 62 + list.size() * 17 + (bl ? 40 : 0);
        if (!(g + j < this.g.clipY - 4.0F) && !(g > this.g.clipY + this.g.clipH + 4.0F)) {
            float k = g + (this.g.pageSlide ? (1.0F - i) * 14.0F : 0.0F);
            Anim anim = this.g.an;
            String string5 = String.valueOf(meta.id());
            float l =
                    anim.to(
                            "scm:" + string5,
                            this.g.in(f, k, h, j) && this.g.pop == null ? 1.0F : 0.0F,
                            14.0F);
            float m = f + 18.0F;
            float n = k + (j - (bl ? 40 : 0)) / 2.0F;
            canvas.save();
            canvas.alpha(i);
            this.card(canvas, f, k, h, j, l);
            this.g.hit(f, k, h, j, () -> this.view(meta.id()), null);
            Script script = ScriptCloud.installed(meta.id());
            String string6 = String.valueOf(meta.id());
            float o =
                    this.action(
                            canvas,
                            "view:" + string6,
                            f + h - 18.0F,
                            n,
                            script != null && ScriptCloud.updatable(script) ? "Update" : "View",
                            this.g.th.text,
                            () -> this.view(meta.id()));
            String string = ClickGui.compact(meta.likes());
            float p = Math.max(52.0F, canvas.textWidth("inter-sb", 12.0F, string) + 38.0F);
            boolean bl1 = this.g.in(o - p, n - 14.0F, p, 28.0F);
            canvas.rect(
                    o - p,
                    n - 14.0F,
                    p,
                    28.0F,
                    this.g.ctlR(),
                    Theme.a(
                            meta.liked() ? -43920 : this.g.th.text,
                            (meta.liked() ? 0.16F : 0.05F) + (bl1 ? 0.06F : 0.0F)));
            Icons.draw(
                    canvas,
                    meta.liked() ? "heart" : "heartOutline",
                    o - p + 15.0F,
                    n,
                    14.0F,
                    meta.liked() ? -43920 : this.g.th.muted);
            canvas.text("inter-sb", 12.0F, o - p + 27.0F, n, 17, this.g.th.text, string);
            this.g.hit(
                    o - p,
                    n - 14.0F,
                    p,
                    28.0F,
                    () -> {
                        if (meta.mine()) {
                            this.g.toast("This one is yours");
                        } else {
                            ScriptCloud.like(meta, this.g::toast);
                        }
                    },
                    null);
            o -= p + 12.0F;
            String string1 = this.g.ellipsize(canvas, "inter-sb", 14.0F, meta.name(), (o - m) * 0.5F);
            canvas.text("inter-sb", 14.0F, m, k + 22.0F, 17, this.g.th.text, string1);
            float q = m + canvas.textWidth("inter-sb", 14.0F, string1) + 10.0F;
            if (script != null) {
                q = this.chip(canvas, q, k + 22.0F, meta.mine() ? "Yours" : "Installed", -12855686);
            }

            if (meta.mine() && !meta.visibility().equals("public")) {
                q =
                        this.chip(
                                canvas,
                                q,
                                k + 22.0F,
                                meta.visibility().equals("private") ? "Private" : "Unlisted",
                                this.g.th.muted);
            }

            if (meta.hidden()) {
                q = this.chip(canvas, q, k + 22.0F, "Being checked", -15253);
            }

            for (String string2 : meta.permissions()) {
                Perm perm = Perm.of(string2);
                if (perm == null || q + 130.0F > o) {
                    break;
                }
                q =
                        this.chip(
                                canvas,
                                q,
                                k + 22.0F,
                                switch (perm) {
                                    case CHAT -> "Sends chat";
                                    case ITEMS -> "Moves items";
                                    case MODULES -> "Changes modules";
                                    case PACKETS -> "Reads packets";
                                    case WEB -> "Uses the internet";
                                },
                                -15253);
            }

            String string7 = String.valueOf(meta.ownerName());
            String string17 = "By " + string7;
            float s = canvas.textWidth("inter-med", 11.5F, string17);
            boolean bl2 = this.g.in(m - 2.0F, k + 34.0F, s + 4.0F, 16.0F);
            canvas.text(
                    "inter-med",
                    11.5F,
                    m,
                    k + 42.0F,
                    17,
                    bl2 ? this.g.th.text : Theme.mix(this.g.th.muted, this.g.th.text, 0.4F),
                    string17);
            this.g.hit(
                    m - 2.0F,
                    k + 34.0F,
                    s + 4.0F,
                    16.0F,
                    () -> {
                        ScriptCloud.author = meta.ownerName();
                        ScriptCloud.browse(false);
                        this.g.resetScroll();
                    },
                    null);
            String string18 = "inter";
            float v = m + s + 14.0F;
            float w = k + 42.0F;
            int x = this.g.th.muted;
            ClickGui clickGui1 = this.g;
            String string21 = "inter";
            String string22;
            if (meta.minecraft().isEmpty()) {
                string22 = "";
            } else {
                String string8 = String.valueOf(meta.minecraft());
                string22 = "Made on " + string8 + ", ";
            }

            String string23 = ClickGui.compact(meta.downloads());
            String string24 = meta.downloads() == 1 ? " download" : " downloads";
            String string12 = String.valueOf(ClickGui.ago(meta.updated()));
            String string11 = String.valueOf(string24);
            String string10 = String.valueOf(string23);
            String string9 = String.valueOf(string22);
            canvas.text(
                    string18,
                    11.5F,
                    v,
                    w,
                    17,
                    x,
                    clickGui1.ellipsize(
                            canvas,
                            string21,
                            11.5F,
                            string9 + string10 + string11 + ", updated " + string12,
                            o - m - s - 22.0F));
            float r = k + 62.0F;

            for (String string3 : (Iterable<String>) list) {
                canvas.text("inter", 12.0F, m, r, 17, Theme.a(this.g.th.text, 0.8F), string3);
                r += 17.0F;
            }

            if (bl) {
                float t = k + j - 24.0F;
                string18 = "inter";
                x = this.soften(-43920);
                clickGui1 = this.g;
                string21 = "inter";
                String string14 = String.valueOf(String.join(", ", meta.reasons()));
                String string13 = String.valueOf(count(meta.reports(), "report"));
                canvas.text(
                        string18,
                        11.5F,
                        m,
                        t,
                        17,
                        x,
                        clickGui1.ellipsize(
                                canvas,
                                string21,
                                11.5F,
                                string13 + ". " + string14,
                                h - 340.0F));
                String string15 = String.valueOf(meta.id());
                float u =
                        this.action(
                                canvas,
                                "blk:" + string15,
                                f + h - 18.0F,
                                t,
                                "Remove and Block",
                                -43920,
                                () -> {
                                    if (this.user()) {
                                        String string25 = String.valueOf(meta.id());
                                        if (this.sure("blk:" + string25)) {
                                            ScriptCloud.remove(meta, true, this.g::toast);
                                        }
                                    }
                                });
                String string16 = String.valueOf(meta.id());
                this.action(
                        canvas,
                        "clr:" + string16,
                        u,
                        t,
                        "It Is Fine",
                        this.g.th.text,
                        () -> {
                            if (this.user()) {
                                ScriptCloud.clear(meta, this.g::toast);
                            }
                        });
            }

            canvas.restore();
            return g + j;
        } else {
            return g + j;
        }
    }

    private float drawDocs(Canvas canvas, float f, float g, float h) {
        this.g.inputBox(
                canvas, "apiDocs", this.docs, f, g, Math.min(340.0F, h - 170.0F), 34.0F, "Search functions");
        this.g.button(
                canvas,
                "api/copydocs",
                f + h - 150.0F,
                g + 1.0F,
                150.0F,
                32.0F,
                "Copy All for an AI",
                false,
                () -> {
                    GuiStore guiStore = this.g.store;
                    String string7 = Mcp.guide();
                    String string6 = String.valueOf(Api.reference(""));
                    String string5 = String.valueOf(string7);
                    guiStore.setClipboard(string5 + "\n" + string6);
                    this.g.toast("Copied. Paste it into any AI chat");
                });
        Icons.draw(
                canvas,
                "search",
                f + Math.min(340.0F, h - 170.0F) - 18.0F,
                g + 17.0F,
                13.0F,
                this.g.th.muted);
        g += 46.0F;
        String string = this.docs.text.trim().toLowerCase(Locale.ROOT);
        Map<String, String> map = Api.groups();
        float i = f;
        ArrayList<String> arrayList = new ArrayList<>(List.of("All"));

        for (String string1 : map.keySet()) {
            if (Character.isLowerCase(string1.charAt(0))) {
                arrayList.add(string1);
            }
        }

        arrayList.add("Types");

        for (String string3 : (Iterable<String>) arrayList) {
            float j = canvas.textWidth("inter-med", 11.5F, string3) + 20.0F;
            if (i + j > f + h) {
                i = f;
                g += 32.0F;
            }

            String string2 = String.valueOf(string3);
            this.pill(
                    canvas,
                    "docg:" + string2,
                    i,
                    g,
                    j,
                    26.0F,
                    string3,
                    string3.equals(this.docGroup));
            this.g.hit(
                    i,
                    g,
                    j,
                    26.0F,
                    () -> {
                        this.docGroup = string3;
                        this.docQuery = null;
                    },
                    null);
            i += j + 6.0F;
        }

        g += 40.0F;
        if (!string.equals(this.docQuery)) {
            this.docQuery = string;
            this.docList =
                    Api.docs().stream()
                            .filter(
                                    doc ->
                                            (this.docGroup.equals("All")
                                                            || doc.group().equals(this.docGroup)
                                                            || this.docGroup.equals("Types")
                                                                    && Character.isUpperCase(
                                                                            doc.group().charAt(0)))
                                                    && (string.isEmpty()
                                                            || doc.sig()
                                                                    .toLowerCase(Locale.ROOT)
                                                                    .contains(string)
                                                            || doc.doc()
                                                                    .toLowerCase(Locale.ROOT)
                                                                    .contains(string)))
                            .toList();
        }

        if (this.docList.isEmpty()) {
            return this.empty(canvas, f, g, h, "Nothing found", "Try another word.");
        }

        int m = 0;

        while (m < this.docList.size()) {
            String string4 = ((Api.Doc) this.docList.get(m)).group();
            int n = m;

            while (n < this.docList.size()
                    && ((Api.Doc) this.docList.get(n)).group().equals(string4)) {
                n++;
            }

            float k = 58 + (n - m) * 42 + 6;
            if (this.seen(g, k)) {
                this.card(canvas, f, g, h, k, 0.0F);
                canvas.text("inter-sb", 14.5F, f + 18.0F, g + 22.0F, 17, this.g.th.text, string4);
                canvas.text(
                        "inter",
                        11.5F,
                        f + 18.0F,
                        g + 41.0F,
                        17,
                        this.g.th.muted,
                        this.g.ellipsize(
                                canvas, "inter", 11.5F, map.getOrDefault(string4, ""), h - 36.0F));

                for (int l = m; l < n; l++) {
                    this.docRow(
                            canvas,
                            (Api.Doc) this.docList.get(l),
                            f + 6.0F,
                            g + 58.0F + (l - m) * 42,
                            h - 12.0F);
                }
            }

            g += k + 10.0F;
            m = n;
        }

        return g;
    }

    private void docRow(Canvas canvas, Api.Doc doc, float f, float g, float h) {
        if (this.seen(g, 40.0F)) {
            Anim anim = this.g.an;
            String string2 = String.valueOf(doc.sig());
            float i =
                    anim.to(
                            "doc:" + string2,
                            this.g.in(f, g, h, 40.0F) && this.g.pop == null ? 1.0F : 0.0F,
                            18.0F);
            if (i > 0.01F) {
                canvas.rect(f, g, h, 40.0F, this.g.ctlR(), Theme.a(this.g.th.text, 0.05F * i));
            }

            String string =
                    this.g.ellipsize(
                            canvas, "jetbrainsmono", 11.5F, doc.sig(), h - (doc.perm() == null ? 24 : 130));
            int j = string.indexOf(40);
            String string1 = j < 0 ? string : string.substring(0, j);
            canvas.text("jetbrainsmono", 11.5F, f + 12.0F, g + 13.0F, 17, this.g.th.text, string1);
            if (j >= 0) {
                canvas.text(
                        "jetbrainsmono",
                        11.5F,
                        f + 12.0F + canvas.textWidth("jetbrainsmono", 11.5F, string1),
                        g + 13.0F,
                        17,
                        this.g.th.muted,
                        string.substring(j));
            }

            canvas.text(
                    "inter",
                    11.5F,
                    f + 12.0F,
                    g + 29.0F,
                    17,
                    this.g.th.muted,
                    this.g.ellipsize(canvas, "inter", 11.5F, doc.doc(), h - 24.0F));
            if (doc.perm() != null) {
                String string4 = "inter-med";
                float k = f + h - 12.0F;
                float l = g + 13.0F;
                int m = this.soften(-15253);
                String string3 = String.valueOf(doc.perm().id);
                canvas.text(string4, 10.5F, k, l, 20, m, "needs " + string3);
            }

            this.g.hit(
                    f,
                    g,
                    h,
                    40.0F,
                    () -> {
                        String string8;
                        if (j < 0) {
                            string8 = doc.sig();
                        } else {
                            String string6 =
                                    String.valueOf(
                                            doc.sig().substring(0, doc.sig().indexOf(40) + 1));
                            string8 = string6 + ")";
                        }

                        String string5 = string8;
                        this.g.store.setClipboard(string5);
                        ClickGui clickGui = this.g;
                        String string7 = String.valueOf(string5);
                        clickGui.toast("Copied " + string7);
                    },
                    null);
        }
    }

    private void pill(
            Canvas canvas,
            String string,
            float f,
            float g,
            float h,
            float i,
            String string1,
            boolean bl) {
        float j = this.g.an.to(string, bl ? 1.0F : 0.0F, 18.0F);
        Anim anim = this.g.an;
        String string2 = String.valueOf(string);
        float k =
                anim.to(
                        string2 + "/h",
                        this.g.in(f, g, h, i) && this.g.pop == null ? 1.0F : 0.0F,
                        18.0F);
        canvas.rect(
                f,
                g,
                h,
                i,
                this.g.ctlR(),
                Theme.mix(
                        Theme.a(this.g.th.text, 0.05F + 0.04F * k),
                        Theme.a(this.g.th.accent, 0.3F),
                        j));
        canvas.text(
                "inter-med",
                i > 28.0F ? 12.0F : 11.5F,
                f + h / 2.0F,
                g + i / 2.0F,
                18,
                Theme.mix(this.g.th.muted, this.g.th.text, Math.max(j, k)),
                string1);
    }

    private boolean seen(float f, float g) {
        return f + g > this.g.clipY && f < this.g.clipY + this.g.clipH;
    }

    private static Map<String, String[]> apps(String string) {
        LinkedHashMap<String, String[]> linkedHashMap = new LinkedHashMap<>();
        String string7 = "Claude Code";
        String[] strings = new String[] {"Paste this into a terminal.", null};
        String string1 = String.valueOf(string);
        strings[1] = "claude mcp add --transport http clarity " + string1;
        linkedHashMap.put(string7, strings);
        string7 = "Claude Desktop";
        strings = new String[] {"Open Settings, Developer, Edit Config. Paste this in and restart Claude. It needs Node.js.", null};
        String string2 = String.valueOf(string);
        strings[1] = "{\n  \"mcpServers\": {\n    \"clarity\": {\n      \"command\": \"npx\",\n      \"args\": [\"-y\", \"mcp-remote\", \"" + string2 + "\"]\n    }\n  }\n}";
        linkedHashMap.put(string7, strings);
        string7 = "Codex";
        strings = new String[] {"Paste this into a terminal.", null};
        String string3 = String.valueOf(string);
        strings[1] = "codex mcp add clarity --url " + string3;
        linkedHashMap.put(string7, strings);
        string7 = "Cursor";
        strings = new String[] {"Paste this into the file .cursor/mcp.json in your home folder.", null};
        String string4 = String.valueOf(string);
        strings[1] = "{\n  \"mcpServers\": {\n    \"clarity\": { \"url\": \"" + string4 + "\" }\n  }\n}";
        linkedHashMap.put(string7, strings);
        string7 = "VS Code";
        strings = new String[] {"Paste this into the file .vscode/mcp.json in your project.", null};
        String string5 = String.valueOf(string);
        strings[1] = "{\n  \"servers\": {\n    \"clarity\": { \"type\": \"http\", \"url\": \"" + string5 + "\" }\n  }\n}";
        linkedHashMap.put(string7, strings);
        string7 = "Gemini";
        strings = new String[] {"Paste this into a terminal.", null};
        String string6 = String.valueOf(string);
        strings[1] = "gemini mcp add --transport http clarity " + string6;
        linkedHashMap.put(string7, strings);
        linkedHashMap.put("Other App", new String[] {"Use this link in any app that supports MCP over HTTP.", string});
        return linkedHashMap;
    }

    private float drawConnect(Canvas canvas, float f, float g, float h) {
        boolean bl = Mcp.on();
        String string = Mcp.problem();
        this.card(canvas, f, g, h, 66.0F, 0.0F);
        canvas.text("inter-sb", 14.0F, f + 18.0F, g + 23.0F, 17, this.g.th.text, "Let AI apps connect");
        String string7;
        if (!bl) {
            string7 = "Off. Turn it on, then add Clarity to your AI app.";
        } else if (string != null) {
            String string3 = String.valueOf(string);
            string7 = string3 + ".";
        } else if (Mcp.lastCall() == 0L) {
            string7 = "On. Waiting for an app to connect.";
        } else {
            string7 = Mcp.client().isEmpty() ? "An app" : Mcp.client();
            String string5 = String.valueOf(ClickGui.ago(Mcp.lastCall()));
            String string4 = String.valueOf(string7);
            string7 = "On. " + string4 + " used it " + string5 + ".";
        }

        String string1 = string7;
        canvas.text(
                "inter",
                12.0F,
                f + 18.0F,
                g + 44.0F,
                17,
                string != null && bl ? this.soften(-43920) : this.g.th.muted,
                string1);
        this.g.drawSwitch(canvas, "api:mcp", f + h - 57.0F, g + 22.0F, 39.0F, 22.0F, bl);
        this.g.hit(
                f,
                g,
                h,
                66.0F,
                () -> {
                    if (this.user()) {
                        Mcp.set(!bl);
                    }
                },
                null);
        g += 80.0F;
        float i = (h - 10.0F) / 2.0F;
        String[][] strings =
                new String[][] {
                    {"It can", "Write and run scripts", "Look at your screen", "Use the menu and change modules"},
                    {"It can never", "Give a script permissions", "Share or install scripts", "Open your files or your account"}
                };

        for (int j = 0; j < 2; j++) {
            float k = f + j * (i + 10.0F);
            this.card(canvas, k, g, i, 104.0F, 0.0F);
            canvas.text("inter-sb", 12.5F, k + 18.0F, g + 21.0F, 17, this.g.th.text, strings[j][0]);

            for (int l = 1; l < 4; l++) {
                Icons.draw(
                        canvas,
                        j == 0 ? "check" : "close",
                        k + 24.0F,
                        g + 22.0F + l * 21,
                        j == 0 ? 12.0F : 10.0F,
                        this.soften(j == 0 ? -12855686 : -43920));
                canvas.text(
                        "inter",
                        12.0F,
                        k + 38.0F,
                        g + 22.0F + l * 21,
                        17,
                        this.g.th.muted,
                        strings[j][l]);
            }
        }

        g += 118.0F;
        if (!bl) {
            return g;
        }

        Map<String, String[]> map = apps(Mcp.url());
        float o = f;

        for (String string2 : map.keySet()) {
            float m = canvas.textWidth("inter-med", 12.0F, string2) + 26.0F;
            if (o + m > f + h) {
                o = f;
                g += 36.0F;
            }

            String string6 = String.valueOf(string2);
            this.pill(canvas, "app:" + string6, o, g, m, 30.0F, string2, string2.equals(app));
            this.g.hit(o, g, m, 30.0F, () -> app = string2, null);
            o += m + 6.0F;
        }

        g += 44.0F;
        String[] strings1 = (String[]) map.getOrDefault(app, (String[]) map.get("Claude Code"));
        String[] strings2 = strings1[1].replace(Mcp.key(), "•".repeat(10)).split("\n");
        float p = 58 + strings2.length * 18;
        this.card(canvas, f, g, h, p, 0.0F);
        canvas.text("inter", 12.5F, f + 18.0F, g + 24.0F, 17, this.g.th.text, strings1[0]);

        for (int n = 0; n < strings2.length; n++) {
            canvas.text(
                    "jetbrainsmono",
                    11.5F,
                    f + 18.0F,
                    g + 50.0F + n * 18,
                    17,
                    this.g.th.muted,
                    this.g.ellipsize(canvas, "jetbrainsmono", 11.5F, strings2[n], h - 36.0F));
        }

        this.action(
                canvas,
                "copyapp",
                f + h - 18.0F,
                g + 24.0F,
                "Copy",
                this.g.th.text,
                () -> {
                    if (this.user()) {
                        this.g.store.setClipboard(strings1[1]);
                        this.g.toast("Copied");
                    }
                });
        g += p + 12.0F;
        canvas.text("inter", 11.5F, f + 4.0F, g + 15.0F, 17, this.g.th.muted, "The hidden part is your key. Do not show it to anyone. A new key disconnects your apps.");
        this.g.button(
                canvas,
                "api/key",
                f + h - 90.0F,
                g,
                90.0F,
                30.0F,
                "New Key",
                false,
                () -> {
                    if (this.user() && this.sure("mcpkey")) {
                        Mcp.newLink();
                        this.g.toast("New key made. Add Clarity to your app again");
                    }
                });
        return g + 44.0F;
    }
}
