package dev.clarity.menu;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import dev.clarity.alts.AltImport;
import dev.clarity.alts.AltStore;
import dev.clarity.alts.MicrosoftAuth;
import dev.clarity.alts.SessionSwapper;
import dev.clarity.clickgui.Canvas;
import dev.clarity.menu.world.MenuWorld;
import dev.clarity.modules.visual.MainMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

public final class AltManagerScreen extends MenuScreen {
    private static final float PANEL_W = 480.0F;
    private static final float ROW_H = 64.0F;
    private static final float ROW_GAP = 8.0F;
    private final Screen parent;
    private volatile String status = "";
    private volatile boolean statusError = false;
    private volatile boolean busy = false;
    private volatile String busyUuid = null;
    private long statusAt = 0L;
    private float scroll = 0.0F;
    private float scrollTarget = 0.0F;
    private String confirmRemove = null;
    private final Map<String, float[]> rowHover = new HashMap<>();
    private int subVersion = -1;
    private String subCurrent = null;
    private String subtitle = "";
    private float addHover = 0.0F;
    private float backHover = 0.0F;
    private float pasteHover = 0.0F;
    private float offlineHover = 0.0F;
    private String offlineInput = null;
    private static final float GAP = 16.0F;
    private static final float TILE_MAX = 170.0F;

    public AltManagerScreen(Screen screen) {
        super("Alt Manager");
        this.parent = screen;
        SessionSwapper.rememberLauncher();
    }

    private List<AltStore.Alt> displayAlts() {
        String string = SessionSwapper.launcherName();
        List<AltStore.Alt> list = AltStore.all();
        if (string != null && !string.isEmpty()) {
            String string1 = SessionSwapper.launcherUuid();
            ArrayList<AltStore.Alt> arrayList = new ArrayList<>(list.size() + 1);
            arrayList.add(AltStore.launcher(string, string1));

            for (AltStore.Alt alt : (Iterable<AltStore.Alt>) list) {
                boolean bl = !string1.isEmpty() && string1.equalsIgnoreCase(alt.uuid);
                if (!bl && !alt.name.equalsIgnoreCase(string)) {
                    arrayList.add(alt);
                }
            }

            return arrayList;
        } else {
            return list;
        }
    }

    private boolean side() {
        return MainMenu.scene() > 0 && !MenuWorld.failed();
    }

    private float px() {
        return this.side() ? Math.max(48.0F, this.w * 0.06F) : (this.w - 480.0F) / 2.0F;
    }

    private float headerY() {
        return Math.max(70.0F, this.h * 0.14F);
    }

    private float listTop() {
        return this.headerY() + 120.0F;
    }

    private float listBot() {
        return this.h - 170.0F;
    }

    private float addY() {
        return this.listBot() + 30.0F;
    }

    @Override
    protected void draw(Canvas canvas, float f, float g) {
        MenuWorld.view = MenuWorld.View.ALTS;
        boolean bl =
                this.mx >= this.gridX() - 24.0F && this.mx <= this.gridX() + this.gridW() + 24.0F;
        MenuWorld.mouse(this.mx / f, this.my / g, this.mx >= 0.0F && !bl);
        MenuWorld.drawNameTags(canvas, f, g);
        if (this.side()) {
            canvas.gradient(
                    0.0F,
                    0.0F,
                    this.gridX() + this.gridW() + 160.0F,
                    g,
                    0.0F,
                    black(0.5F),
                    black(0.0F),
                    true);
        }

        float h = easeOut(this.age() / 0.45F);
        canvas.save();
        canvas.alpha(h);
        canvas.translate(0.0F, (1.0F - h) * 10.0F);
        float i = this.gridX();
        float j = this.headerY();
        String string =
                Minecraft.getInstance().getUser() != null
                        ? Minecraft.getInstance().getUser().getName()
                        : "";
        this.backHover =
                this.approach(
                        this.backHover,
                        this.over(i - 6.0F, j - 4.0F, 90.0F, 32.0F) ? 1.0F : 0.0F,
                        14.0F);
        float k = 0.45F + 0.5F * this.backHover;
        canvas.line(i + 2.0F, j + 12.0F, i + 9.0F, j + 5.0F, 1.6F, white(k));
        canvas.line(i + 2.0F, j + 12.0F, i + 9.0F, j + 19.0F, 1.6F, white(k));
        canvas.text("inter-med", 14.0F, i + 18.0F, j + 12.5F, 17, white(k), "Back");
        canvas.text("inter-sb", 30.0F, i, j + 62.0F, 17, white(1.0F), "Accounts");
        List<AltStore.Alt> list = this.displayAlts();
        if (this.subVersion != AltStore.version() || !string.equals(this.subCurrent)) {
            this.subVersion = AltStore.version();
            this.subCurrent = string;
            int bm = list.size();
            String string9 = list.size() == 1 ? " account" : " accounts";
            String string4 = String.valueOf(string);
            String string3 = String.valueOf(string9);
            String string2 = String.valueOf(bm);
            this.subtitle = string2 + string3 + "  ·  playing as " + string4;
        }

        canvas.text("inter", 13.5F, i, j + 92.0F, 17, white(0.42F), this.subtitle);
        float l = this.listTop();
        float m = this.listBot();
        int n = this.cols();
        float o = this.tile();
        float p = 16.0F;
        int q = list.size() + 1;
        int r = (q + n - 1) / n;
        float s = r * (o + p);
        float t = Math.max(0.0F, s - (m - l));
        this.scrollTarget = Math.max(0.0F, Math.min(t, this.scrollTarget));
        this.scroll = this.approach(this.scroll, this.scrollTarget, 18.0F);
        canvas.save();
        canvas.scissor(i - 10.0F, l - 4.0F, this.gridW() + 20.0F, m - l + 8.0F);

        for (int u = 0; u < list.size(); u++) {
            float v = i + u % n * (o + p);
            float w = l + u / n * (o + p) - this.scroll;
            if (!(w + o < l - 4.0F) && !(w > m + 4.0F)) {
                this.drawTile(
                        canvas,
                        (AltStore.Alt) list.get(u),
                        v,
                        w,
                        o,
                        ((AltStore.Alt) list.get(u)).name.equalsIgnoreCase(string),
                        l,
                        m);
            }
        }

        int bd = list.size();
        float be = i + bd % n * (o + p);
        float bf = l + bd / n * (o + p) - this.scroll;
        boolean bl1 = this.busy && this.busyUuid == null;
        boolean bl2 = this.over(be, bf, o, o) && this.my >= l && this.my <= m;
        this.addHover = this.approach(this.addHover, bl2 ? 1.0F : 0.0F, 14.0F);
        canvas.rect(be, bf, o, o, 16.0F, white(0.02F + 0.04F * this.addHover));
        canvas.strokeGradient(
                be + 0.5F, bf + 0.5F, o - 1.0F, o - 1.0F, 16.0F, 1.3F, 1429897164, 574259148);
        float x = be + o / 2.0F;
        float y = bf + o / 2.0F - 10.0F;
        if (bl1) {
            spinner(canvas, x, y, white(0.8F));
            canvas.text("inter-med", 13.0F, x, bf + o - 22.0F, 18, white(0.8F), "Cancel");
        } else {
            canvas.rect(x - 17.0F, y - 17.0F, 34.0F, 34.0F, 11.0F, 641368012);
            canvas.line(x - 7.0F, y, x + 7.0F, y, 2.0F, -6438657);
            canvas.line(x, y - 7.0F, x, y + 7.0F, 2.0F, -6438657);
            canvas.text("inter-med", 13.0F, x, bf + o - 34.0F, 18, white(0.7F), "Add account");
            canvas.text("inter", 10.5F, x, bf + o - 18.0F, 18, white(0.32F), "or drop a .zip / .txt");
        }

        canvas.restore();
        if (this.scroll > 1.0F) {
            canvas.gradient(
                    i - 10.0F,
                    l - 4.0F,
                    this.gridW() + 20.0F,
                    20.0F,
                    0.0F,
                    black(0.6F),
                    black(0.0F),
                    false);
        }

        if (this.scroll < t - 1.0F) {
            canvas.gradient(
                    i - 10.0F,
                    m - 16.0F,
                    this.gridW() + 20.0F,
                    20.0F,
                    0.0F,
                    black(0.0F),
                    black(0.6F),
                    false);
        }

        float z = i + this.gridW() / 2.0F;
        if (this.offlineInput != null) {
            float ba = 240.0F;
            float bb = z - ba / 2.0F;
            float bc = m + 24.0F;
            canvas.rect(bb, bc, ba, 26.0F, 8.0F, white(0.06F));
            canvas.stroke(
                    bb + 0.5F, bc + 0.5F, ba - 1.0F, ba * 0.0F + 25.0F, 8.0F, 1.3F, 1715109836);
            String string1 = this.offlineInput.isEmpty() ? "Username" : this.offlineInput;
            boolean bl3 = System.currentTimeMillis() / 500L % 2L == 0L;
            String string8 = "inter-med";
            float bn = bb + 12.0F;
            float bo = bc + 13.5F;
            int bp = white(this.offlineInput.isEmpty() ? 0.3F : 0.9F);
            String string6 = String.valueOf(bl3 && !this.offlineInput.isEmpty() ? "│" : "");
            String string5 = String.valueOf(string1);
            canvas.text(string8, 13.0F, bn, bo, 17, bp, string5 + string6);
            canvas.text("inter", 11.0F, z, bc + 40.0F, 18, white(0.35F), "Enter to add · Esc to cancel");
        } else {
            float bg = z - 70.0F;
            float bh = z + 70.0F;
            boolean bl4 = this.over(bg - 60.0F, m + 24.0F, 120.0F, 24.0F);
            boolean bl5 = this.over(bh - 60.0F, m + 24.0F, 120.0F, 24.0F);
            this.pasteHover =
                    this.approach(this.pasteHover, !this.busy && bl4 ? 1.0F : 0.0F, 14.0F);
            this.offlineHover =
                    this.approach(this.offlineHover, !this.busy && bl5 ? 1.0F : 0.0F, 14.0F);
            canvas.text(
                    "inter-med",
                    13.0F,
                    bg,
                    m + 36.0F,
                    18,
                    white(this.busy ? 0.18F : 0.4F + 0.4F * this.pasteHover),
                    "Paste token");
            canvas.text(
                    "inter-med",
                    13.0F,
                    bh,
                    m + 36.0F,
                    18,
                    white(this.busy ? 0.18F : 0.4F + 0.4F * this.offlineHover),
                    "Add offline");
        }

        String string7 = this.status;
        if (!string7.isEmpty()) {
            float bi = m + 64.0F;
            float bj = this.statusError ? 1.0F : 0.55F;
            if (!this.busy
                    && !AltSwitcher.busy()
                    && System.currentTimeMillis() - this.statusAt > 6000L) {
                bj *=
                        Math.max(
                                0.0F,
                                1.0F
                                        - (float)
                                                        (System.currentTimeMillis()
                                                                - this.statusAt
                                                                - 6000L)
                                                / 1000.0F);
            }

            float bk = canvas.textWidth("inter", 13.0F, string7);
            if (this.busy || AltSwitcher.busy()) {
                spinner(canvas, z - bk / 2.0F - 14.0F, bi, white(0.7F));
            }

            canvas.text(
                    "inter",
                    13.0F,
                    z + (!this.busy && !AltSwitcher.busy() ? 0.0F : 6.0F),
                    bi,
                    18,
                    white(bj),
                    string7);
        }

        canvas.restore();
    }

    private float gridW() {
        return this.side() ? Math.min(760.0F, this.w * 0.52F) : Math.min(760.0F, this.w - 120.0F);
    }

    private float gridX() {
        return this.side() ? Math.max(48.0F, this.w * 0.06F) : (this.w - this.gridW()) / 2.0F;
    }

    private int cols() {
        return Math.max(2, Math.min(5, (int) ((this.gridW() + 16.0F) / 186.0F + 0.5F)));
    }

    private float tile() {
        return (this.gridW() - (this.cols() - 1) * 16.0F) / this.cols();
    }

    private void drawTile(
            Canvas canvas,
            AltStore.Alt alt,
            float f,
            float g,
            float h,
            boolean bl,
            float i,
            float j) {
        boolean bl1 = this.over(f, g, h, h) && this.my >= i && this.my <= j;
        float[] k = this.rowHover.computeIfAbsent(alt.uuid, string4 -> new float[1]);
        float l = k[0] = this.approach(k[0], bl1 ? 1.0F : 0.0F, 14.0F);
        float m = -3.0F * l;
        canvas.rect(f, g + m, h, h, 16.0F, white(0.035F + 0.045F * l + (bl ? 0.03F : 0.0F)));
        if (bl) {
            canvas.stroke(f + 0.5F, g + m + 0.5F, h - 1.0F, h - 1.0F, 16.0F, 1.6F, -864378121);
            canvas.glow(f + h / 2.0F, g + m + h / 2.0F, h * 0.62F, 406486988);
        } else {
            canvas.stroke(
                    f + 0.5F,
                    g + m + 0.5F,
                    h - 1.0F,
                    h - 1.0F,
                    16.0F,
                    1.0F,
                    white(0.07F + 0.12F * l));
        }

        float n = h * 0.42F;
        float o = f + (h - n) / 2.0F;
        float p = g + m + h * 0.14F;
        canvas.shadow(o, p, n, n, 10.0F, 14.0F, black(0.3F));
        if (!MenuHead.draw(canvas, alt.name, null, o, p, n, 10.0F, 1.0F)) {
            canvas.rect(o, p, n, n, 10.0F, white(bl ? 0.9F : 0.12F));
            canvas.text(
                    "inter-sb",
                    n * 0.5F,
                    o + n / 2.0F,
                    p + n / 2.0F + 0.5F,
                    18,
                    bl ? black(0.85F) : white(0.8F),
                    alt.name.isEmpty() ? "?" : alt.name.substring(0, 1).toUpperCase());
        }

        canvas.text(
                "inter-med",
                15.0F,
                f + h / 2.0F,
                g + m + h * 0.72F,
                18,
                white(0.95F),
                this.ellipsize(canvas, alt.name, h - 20.0F));
        if (bl) {
            float q = canvas.textWidth("inter", 11.5F, "Active");
            canvas.glow(f + h / 2.0F - q / 2.0F - 7.0F, g + m + h * 0.86F, 6.0F, -1437216630);
            canvas.text(
                    "inter", 11.5F, f + h / 2.0F + 4.0F, g + m + h * 0.86F, 18, -7347280, "Active");
        } else {
            String string2 = "inter";
            float u = f + h / 2.0F;
            float v = g + m + h * 0.86F;
            int w = white(0.34F);
            String string3;
            if (alt.lastUsed > 0L) {
                String string1 = String.valueOf(ago(alt.lastUsed));
                String string = String.valueOf(alt.sourceLabel());
                string3 = string + " · " + string1;
            } else {
                string3 = alt.sourceLabel();
            }

            canvas.text(string2, 11.5F, u, v, 18, w, string3);
        }

        if (alt.uuid.equals(AltSwitcher.busyUuid())) {
            spinner(canvas, f + h / 2.0F, g + m + h * 0.42F, white(0.85F));
        } else if (alt.uuid.equals(this.confirmRemove)) {
            canvas.rect(
                    f + h / 2.0F - 36.0F, g + m + h / 2.0F - 15.0F, 72.0F, 30.0F, 9.0F, -220180402);
            canvas.text(
                    "inter-sb",
                    12.5F,
                    f + h / 2.0F,
                    g + m + h / 2.0F + 0.5F,
                    18,
                    white(0.95F),
                    "Remove");
        } else if (l > 0.02F && !alt.launcher) {
            float t = f + h - 15.0F;
            float r = g + m + 15.0F;
            boolean bl2 = this.over(t - 13.0F, r - 13.0F, 26.0F, 26.0F);
            canvas.circle(t, r, 11.0F, black(0.35F * l));
            float s = (bl2 ? 0.95F : 0.55F) * l;
            canvas.line(t - 4.0F, r - 4.0F, t + 4.0F, r + 4.0F, 1.6F, white(s));
            canvas.line(t + 4.0F, r - 4.0F, t - 4.0F, r + 4.0F, 1.6F, white(s));
        }
    }

    private String ellipsize(Canvas canvas, String string, float f) {
        if (canvas.textWidth("inter-med", 15.0F, string) <= f) {
            return string;
        }

        while (string.length() > 1) {
            String string3 = "inter-med";
            String string1 = String.valueOf(string);
            if (!(canvas.textWidth(string3, 15.0F, string1 + "…") > f)) {
                break;
            }

            string = string.substring(0, string.length() - 1);
        }

        String string2 = String.valueOf(string);
        return string2 + "…";
    }

    private static void spinner(Canvas canvas, float f, float g, int i) {
        float h = MenuRenderer.time() * 5.0F;
        canvas.arc(f, g, 7.0F, h, h + 4.2F, 1.6F, i);
    }

    private static String ago(long l) {
        long m = Math.max(0L, (System.currentTimeMillis() - l) / 1000L);
        if (m < 60L) {
            return "just now";
        } else if (m < 3600L) {
            String string = String.valueOf(m / 60L);
            return string + "m ago";
        } else if (m < 86400L) {
            String string1 = String.valueOf(m / 3600L);
            return string1 + "h ago";
        } else {
            String string2 = String.valueOf(m / 86400L);
            return string2 + "d ago";
        }
    }

    private void setStatus(String string, boolean bl) {
        this.status = string;
        this.statusError = bl;
        this.statusAt = System.currentTimeMillis();
    }

    private void addAccount() {
        this.busy = true;
        this.busyUuid = null;
        this.setStatus("Opening browser…", false);
        MicrosoftAuth.browserLogin(MainMenu.clientId(), string -> this.setStatus(string, false))
                .whenComplete(
                        (alt, throwable) -> {
                            if (throwable != null) {
                                Throwable throwable1 =
                                        throwable.getCause() != null
                                                ? throwable.getCause()
                                                : throwable;
                                if (!"Cancelled".equals(throwable1.getMessage())) {
                                    this.busy = false;
                                    this.setStatus(
                                            throwable1.getMessage() == null
                                                    ? "Sign-in failed"
                                                    : throwable1.getMessage(),
                                            true);
                                }
                            } else {
                                AltStore.put(alt);
                                this.switchTo(alt, true);
                            }
                        });
    }

    private void pasteToken() {
        String string;
        try {
            string = Minecraft.getInstance().keyboardHandler.getClipboard();
        } catch (Throwable throwable) {
            string = "";
        }

        if (string != null && !string.trim().isEmpty()) {
            this.busy = true;
            this.busyUuid = null;
            this.setStatus("Checking token…", false);
            MicrosoftAuth.tokenLogin(
                            string,
                            string1 -> {
                                if (this.busy) {
                                    this.setStatus(string1, false);
                                }
                            })
                    .whenComplete(
                            (alt, throwable1) -> {
                                if (this.busy) {
                                    if (throwable1 != null) {
                                        Throwable throwable2 =
                                                throwable1.getCause() != null
                                                        ? throwable1.getCause()
                                                        : throwable1;
                                        this.busy = false;
                                        this.setStatus(
                                                throwable2.getMessage() == null
                                                        ? "Token login failed"
                                                        : throwable2.getMessage(),
                                                true);
                                    } else {
                                        AltStore.put(alt);
                                        this.switchTo(alt, true);
                                    }
                                }
                            });
        } else {
            this.setStatus("Copy your session token first, then click this", true);
        }
    }

    public void onFilesDrop(List<Path> list) {
        if (!this.busy && list != null && !list.isEmpty()) {
            this.offlineInput = null;
            this.busy = true;
            this.busyUuid = null;
            this.setStatus("Reading file…", false);
            Thread thread =
                    new Thread(
                            () -> {
                                int i = 0;

                                for (Path path : (Iterable<Path>) list) {
                                    i +=
                                            AltImport.run(
                                                    path,
                                                    string3 -> {
                                                        if (this.busy) {
                                                            this.setStatus(string3, false);
                                                        }
                                                    },
                                                    string3 -> this.setStatus(string3, true));
                                }

                                int j = i;
                                this.busy = false;
                                this.busyUuid = null;
                                String string2;
                                if (j == 0) {
                                    string2 = "No accounts imported";
                                } else {
                                    String string1 = String.valueOf(j == 1 ? " account" : " accounts");
                                    String string = String.valueOf(j);
                                    string2 = "Imported " + string + string1;
                                }

                                this.setStatus(string2, j == 0);
                            },
                            "clarity-alt-import");
            thread.setDaemon(true);
            thread.start();
        }
    }

    private void addOffline() {
        String string = this.offlineInput == null ? "" : this.offlineInput.trim();
        this.offlineInput = null;
        if (string.isEmpty()) {
            this.setStatus("Enter a username", true);
        } else if (!string.matches("[A-Za-z0-9_]{1,16}")) {
            this.setStatus("Usernames are 1 to 16 letters, numbers or _", true);
        } else {
            AltStore.Alt alt = AltStore.offline(string);
            AltStore.put(alt);
            this.switchTo(alt, true);
        }
    }

    private void switchTo(AltStore.Alt alt, boolean bl) {
        this.busy = false;
        this.busyUuid = null;
        AltSwitcher.switchTo(alt, bl, this::setStatus);
    }

    @Override
    protected void click(float f, float g) {
        float h = this.gridX();
        float i = this.headerY();
        if (this.over(h - 6.0F, i - 4.0F, 90.0F, 32.0F)) {
            this.onClose();
        } else {
            List<AltStore.Alt> list = this.displayAlts();
            int j = this.cols();
            float k = this.tile();
            float l = 16.0F;
            float m = this.listTop();
            float n = this.listBot();
            float o = h + this.gridW() / 2.0F;
            if (this.offlineInput == null && !this.busy) {
                if (this.over(o - 70.0F - 60.0F, n + 24.0F, 120.0F, 24.0F)) {
                    this.pasteToken();
                    return;
                }

                if (this.over(o + 70.0F - 60.0F, n + 24.0F, 120.0F, 24.0F)) {
                    this.offlineInput = "";
                    this.setStatus("", false);
                    return;
                }
            }

            int p = list.size();
            float q = h + p % j * (k + l);
            float r = m + p / j * (k + l) - this.scroll;
            if (this.over(q, r, k, k) && this.my >= m && this.my <= n) {
                if (this.busy && this.busyUuid == null) {
                    MicrosoftAuth.cancel();
                    this.busy = false;
                    this.setStatus("Cancelled", false);
                } else if (!this.busy) {
                    this.addAccount();
                }
            } else {
                boolean bl = f >= h - 24.0F && f <= h + this.gridW() + 24.0F;
                if (bl && !(g < m) && !(g > n)) {
                    String string =
                            Minecraft.getInstance().getUser() != null
                                    ? Minecraft.getInstance().getUser().getName()
                                    : "";

                    for (int s = 0; s < list.size(); s++) {
                        AltStore.Alt alt = (AltStore.Alt) list.get(s);
                        float t = h + s % j * (k + l);
                        float u = m + s / j * (k + l) - this.scroll;
                        if (this.over(t, u, k, k)) {
                            float v = t + k - 15.0F;
                            float w = u + 15.0F;
                            if (!alt.launcher) {
                                if (alt.uuid.equals(this.confirmRemove)) {
                                    if (this.over(
                                            t + k / 2.0F - 36.0F,
                                            u + k / 2.0F - 15.0F,
                                            72.0F,
                                            30.0F)) {
                                        AltStore.remove(alt.uuid);
                                        String string1 = String.valueOf(alt.name);
                                        this.setStatus("Removed " + string1, false);
                                    }

                                    this.confirmRemove = null;
                                    return;
                                }

                                if (this.over(v - 13.0F, w - 13.0F, 26.0F, 26.0F)) {
                                    this.confirmRemove = alt.uuid;
                                    return;
                                }
                            }

                            this.confirmRemove = null;
                            if (!this.busy
                                    && !AltSwitcher.busy()
                                    && !alt.name.equalsIgnoreCase(string)) {
                                if (alt.launcher) {
                                    this.busy = false;
                                    AltSwitcher.restoreOriginal(this::setStatus);
                                    return;
                                }

                                this.switchTo(alt, false);
                                return;
                            }

                            return;
                        }
                    }

                    this.confirmRemove = null;
                } else {
                    this.confirmRemove = null;
                    if (!bl && !this.busy) {
                        MenuWorld.click(f / this.w, g / this.h, this::setStatus);
                    }
                }
            }
        }
    }

    public boolean mouseScrolled(double e, double f, double g, double d) {
        this.scrollTarget -= (float) d * 48.0F;
        return true;
    }

    public boolean keyPressed(KeyEvent keyEvent) {
        int i = keyEvent.key();
        if (this.offlineInput != null) {
            if (i == 256) {
                this.offlineInput = null;
                return true;
            }

            if (i == 259) {
                if (!this.offlineInput.isEmpty()) {
                    this.offlineInput =
                            this.offlineInput.substring(0, this.offlineInput.length() - 1);
                }

                return true;
            } else {
                if (i == 257 || i == 335) {
                    this.addOffline();
                    return true;
                }

                if (i == 258) {
                    String string = pasteClip();
                    if (string != null) {
                        String string3 = this.offlineInput;
                        String string2 = String.valueOf(string);
                        String string1 = String.valueOf(string3);
                        this.offlineInput = clampName(string1 + string2);
                    }

                    return true;
                } else {
                    return true;
                }
            }
        } else if (i == 256) {
            this.onClose();
            return true;
        } else {
            return super.keyPressed(keyEvent);
        }
    }

    public boolean charTyped(CharacterEvent characterEvent) {
        if (this.offlineInput == null) {
            return false;
        } else {
            String string = characterEvent.codepointAsString();
            if (!string.isEmpty() && !Character.isISOControl(string.charAt(0))) {
                String string3 = this.offlineInput;
                String string2 = String.valueOf(string);
                String string1 = String.valueOf(string3);
                this.offlineInput = clampName(string1 + string2);
                return true;
            } else {
                return true;
            }
        }
    }

    private static String clampName(String string) {
        StringBuilder stringBuilder = new StringBuilder();

        for (int i = 0; i < string.length() && stringBuilder.length() < 16; i++) {
            char c = string.charAt(i);
            if (c == '_' || c >= 'A' && c <= 'Z' || c >= 'a' && c <= 'z' || c >= '0' && c <= '9') {
                stringBuilder.append(c);
            }
        }

        return stringBuilder.toString();
    }

    private static String pasteClip() {
        try {
            return Minecraft.getInstance().keyboardHandler.getClipboard();
        } catch (Throwable throwable) {
            return null;
        }
    }

    public void onClose() {
        if (this.busy && this.busyUuid == null) {
            MicrosoftAuth.cancel();
            this.busy = false;
        }

        Minecraft.getInstance().gui.setScreen(this.parent);
    }
}
