package dev.clarity.menu;

import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.ref.WeakReference;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import dev.clarity.WorldRenderEvent;
import dev.clarity.clickgui.Canvas;
import dev.clarity.compat.GLFW;
import dev.clarity.compat.TextInput;
import dev.clarity.menu.world.MenuWorld;
import dev.clarity.modules.visual.MainMenu;
import dev.clarity.util.UiSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DirectJoinServerScreen;
import net.minecraft.client.gui.screens.ManageServerScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.multiplayer.ServerStatusPinger;
import net.minecraft.client.multiplayer.ServerData.State;
import net.minecraft.client.multiplayer.ServerData.Type;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.EventLoopGroupHolder;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.LevelSummary;

public final class MainMenuScreen extends MenuScreen {
    private static final String[] LABELS =
            new String[] {"Singleplayer", "Multiplayer", "Alt Manager", "Options"};
    private static final float BTN_W = 300.0F;
    private static final float BTN_H = 50.0F;
    private static final float BTN_GAP = 10.0F;
    private static final float LOGO = 116.0F;
    private static final float ROW_H = 62.0F;
    private static final float ROW_GAP = 6.0F;
    private static final int HOME = 0;
    private static final int WORLDS = 1;
    private static final int SERVERS = 2;
    private final float[] hover = new float[LABELS.length];
    private float quitHover = 0.0F;
    private int page = 0;
    private int shownPage = 0;
    private float pageA = 0.0F;
    private String query = "";
    private float scroll = 0.0F;
    private float scrollTarget = 0.0F;
    private final Map<String, Float> rowHover = new HashMap<>();
    private final float[] footHover = new float[4];
    private final float[] footW = new float[4];
    private float closeHover = 0.0F;
    private String selected = null;
    private String confirmRemove = null;
    private long lastClickAt = 0L;
    private String lastClickKey = null;
    private volatile List<LevelSummary> worlds = null;
    private volatile String worldsError = null;
    private final Map<String, byte[]> worldIcons = new ConcurrentHashMap<>();
    private boolean worldsLoading = false;
    private ServerList servers;
    private final ServerStatusPinger pinger = new ServerStatusPinger();
    private static final ExecutorService PING_POOL =
            Executors.newFixedThreadPool(
                    4,
                    runnable -> {
                        Thread thread = new Thread(runnable, "clarity-menu-ping");
                        thread.setDaemon(true);
                        return thread;
                    });
    private static WeakReference vanillaMulti = new WeakReference<>(null);
    private volatile String status = "";
    private volatile boolean statusError = false;
    private volatile long statusAt = 0L;
    static final LetterSandbox LETTERS = new LetterSandbox();
    private boolean launched = LaunchIntro.waiting() || LaunchIntro.running();
    private long since = 0L;
    private float held;
    private static final float HERO_H = 150.0F;
    private static final float CARD_GAP = 14.0F;
    private static final float CARD_H = 112.0F;
    private static final WorldRenderEvent.Listener RELEASE_WORLD =
            new WorldRenderEvent.Listener() {
                @Override
                public void onWorldRender(PoseStack poseStack, float f) {
                    WorldRenderEvent.unregister(this);
                    MenuWorld.release();
                }
            };
    private static final String VERSION_LABEL = "Clarity 2.1";

    public MainMenuScreen() {
        super("Clarity");
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || !(minecraft.gui.screen() instanceof MenuScreen)) {
            MenuRenderer.startIntro();
            LaunchIntro.replay();
        }
    }

    public static MainMenuScreen servers() {
        MainMenuScreen mainMenuScreen = new MainMenuScreen();
        mainMenuScreen.openPage(2);
        return mainMenuScreen;
    }

    public static boolean isOurVanillaMultiplayer(Screen screen) {
        return screen != null && vanillaMulti.get() == screen;
    }

    private static JoinMultiplayerScreen vanillaMultiplayer(MainMenuScreen mainMenuScreen) {
        JoinMultiplayerScreen joinMultiplayerScreen = new JoinMultiplayerScreen(mainMenuScreen);
        vanillaMulti = new WeakReference<>(joinMultiplayerScreen);
        return joinMultiplayerScreen;
    }

    private static int layout() {
        return switch (MainMenu.layout()) {
            case "Left" -> 1;
            case "Minimal" -> 2;
            default -> 0;
        };
    }

    private float stackTop() {
        float f = 172.0F + LABELS.length * 50.0F + (LABELS.length - 1) * 10.0F;
        return (this.h - f) / 2.0F - 10.0F;
    }

    private float buttonY(int i) {
        return layout() == 2 ? this.h - 118.0F : this.stackTop() + 116.0F + 56.0F + i * 60.0F;
    }

    private float buttonX(int i) {
        return switch (layout()) {
            case 1 -> this.leftX();
            case 2 -> this.w / 2.0F - (LABELS.length * 190.0F - 10.0F) / 2.0F + i * 190.0F;
            default -> (this.w - 300.0F) / 2.0F;
        };
    }

    private float buttonW() {
        return layout() == 2 ? 180.0F : (layout() == 1 ? 300.0F : 300.0F);
    }

    private static void menuIcon(Canvas canvas, int i, float f, float g, int j) {
        switch (i) {
            case 0:
                canvas.strokeLines(
                        new float[] {f - 5.0F, g - 7.0F, f + 7.0F, g, f - 5.0F, g + 7.0F},
                        true,
                        1.7F,
                        j);
                break;
            case 1:
                canvas.ring(f, g, 7.5F, 1.5F, j);
                canvas.line(f - 7.5F, g, f + 7.5F, g, 1.2F, j);
                canvas.line(f, g - 7.5F, f, g + 7.5F, 1.2F, j);
                canvas.arc(
                        f, g, 7.5F, (float) (Math.PI / 2), (float) (Math.PI * 3.0 / 2.0), 1.2F, j);
                break;
            case 2:
                canvas.ring(f, g - 3.5F, 3.6F, 1.6F, j);
                canvas.arc(f, g + 9.0F, 7.2F, (float) Math.PI, (float) (Math.PI * 2), 1.6F, j);
                break;
            default:
                canvas.ring(f, g, 4.8F, 1.7F, j);

                for (int k = 0; k < 6; k++) {
                    double d = k * Math.PI / 3.0;
                    float h = (float) Math.cos(d);
                    float l = (float) Math.sin(d);
                    canvas.line(f + h * 6.0F, g + l * 6.0F, f + h * 8.4F, g + l * 8.4F, 1.7F, j);
                }
        }
    }

    private boolean playerShown() {
        return layout() <= 1
                && this.pageA < 0.5F
                && !LaunchIntro.running()
                && (MainMenu.scene() == 0 || !MainMenu.showPlayer());
    }

    private float playerH() {
        return Math.min(this.h * 0.66F, 760.0F);
    }

    private float playerX() {
        return this.w * 0.72F
                + easeOut(this.pageA * 2.0F) * this.w * 0.45F
                + (1.0F - easeOut((this.age() - 0.1F) / 0.6F)) * 60.0F;
    }

    private float playerY() {
        return (this.h - this.playerH()) / 2.0F;
    }

    private void drawStage(Canvas canvas, float f) {
        float g = this.playerH();
        float h = this.playerX();
        float i = this.playerY() + g * 0.955F;
        canvas.save();
        canvas.alpha(f);
        canvas.glow(h, this.playerY() + g * 0.48F, g * 0.62F, white(0.07F));
        canvas.translate(h, i);
        canvas.scale2(1.0F, 0.17F);
        canvas.glow(0.0F, 0.0F, g * 0.34F, black(0.75F));
        canvas.restore();
    }

    @Override
    protected void drawOver(GuiGraphicsExtractor guiGraphicsExtractor) {
        if (this.playerShown()) {
            MenuPlayer.draw(
                    guiGraphicsExtractor,
                    this.playerX(),
                    this.playerY(),
                    this.playerH(),
                    this.mx,
                    this.my,
                    this.dt);
        }
    }

    private float leftX() {
        return Math.max(56.0F, this.w * 0.07F);
    }

    private float panelW() {
        return layout() == 1
                ? Math.min(1180.0F, this.w - 2.0F * this.panelMargin())
                : Math.min(700.0F, this.w - 120.0F);
    }

    private float panelMargin() {
        return Math.max(60.0F, this.w * 0.08F);
    }

    private float panelX() {
        return layout() == 1 ? (this.w - this.panelW()) / 2.0F : (this.w - this.panelW()) / 2.0F;
    }

    private float panelY() {
        return layout() == 2
                ? Math.max(48.0F, this.h * 0.08F)
                : (layout() == 1
                        ? Math.max(44.0F, this.h * 0.06F)
                        : Math.max(56.0F, this.h * 0.1F));
    }

    private float panelH() {
        return (layout() == 2
                        ? this.h - 150.0F
                        : (layout() == 1 ? this.h - this.panelY() * 2.0F : this.h - 70.0F))
                - (layout() == 1 ? 0.0F : this.panelY());
    }

    private float listTop() {
        return this.panelY() + 92.0F;
    }

    private float listBot() {
        return this.panelY() + this.panelH() - 70.0F;
    }

    private void setStatus(String string, boolean bl) {
        this.status = string;
        this.statusError = bl;
        this.statusAt = System.currentTimeMillis();
    }

    private boolean overAnyButton() {
        float f = this.buttonW();

        for (int i = 0; i < LABELS.length; i++) {
            if (this.over(this.buttonX(i), this.buttonY(i), f, 50.0F)) {
                return true;
            }
        }

        return this.over(this.w - 58.0F, 22.0F, 36.0F, 36.0F);
    }

    @Override
    protected float age() {
        if (!this.launched) {
            return super.age();
        } else if (LaunchIntro.running()) {
            this.since = System.nanoTime();
            this.held = LaunchIntro.menuAge();
            return this.held;
        } else {
            return this.since == 0L
                    ? super.age()
                    : this.held + (float) (System.nanoTime() - this.since) / 1.0E9F;
        }
    }

    private boolean lettersOn() {
        return NightScene.ready() && this.page == 0;
    }

    private void drawLetters(float f, float g) {
        if (NightScene.ready()) {
            LETTERS.mouse(
                    this.mx,
                    this.my,
                    this.dt,
                    this.page == 0
                            && !LaunchIntro.running()
                            && (LETTERS.holding() || !this.overAnyButton()));
            LETTERS.step(f, g, NightScene.floor(g), Math.min(this.dt, 0.05F));
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent mouseButtonEvent, boolean bl) {
        if (LaunchIntro.running()) {
            LaunchIntro.skip();
            return true;
        }

        float f = MenuRenderer.toDesign(mouseButtonEvent.x());
        float g = MenuRenderer.toDesign(mouseButtonEvent.y());
        this.mx = f;
        this.my = g;
        if (this.lettersOn() && this.pageA < 0.05F && !this.overAnyButton()) {
            if (mouseButtonEvent.button() == 1 && LETTERS.press(f, g)) {
                return true;
            }

            if (mouseButtonEvent.button() == 3) {
                LETTERS.drop(f, g);
                return true;
            }

            if (mouseButtonEvent.button() == 2) {
                LETTERS.blast(f, g);
                return true;
            }
        }

        return super.mouseClicked(mouseButtonEvent, bl);
    }

    public boolean mouseReleased(MouseButtonEvent mouseButtonEvent) {
        LETTERS.release();
        return super.mouseReleased(mouseButtonEvent);
    }

    @Override
    protected void draw(Canvas canvas, float f, float g) {
        MenuWorld.view = MenuWorld.View.MAIN;
        MenuWorld.mouse(
                this.mx / f,
                this.my / g,
                this.page == 0 && this.pageA < 0.05F && this.mx >= 0.0F && !this.overAnyButton());
        MenuWorld.drawNameTags(canvas, f, g);
        if (this.page != 0) {
            this.shownPage = this.page;
        }

        this.pageA = this.approach(this.pageA, this.page != 0 ? 1.0F : 0.0F, 11.0F);
        if (this.page == 0 && this.pageA < 0.01F) {
            this.shownPage = 0;
        }

        if (this.servers != null) {
            try {
                this.pinger.tick();
            } catch (Throwable throwable) {
            }
        }

        float h = 1.0F - this.pageA;
        this.drawLetters(f, g);
        if (this.playerShown()) {
            this.drawStage(
                    canvas,
                    easeOut((this.age() - 0.1F) / 0.6F) * (1.0F - easeOut(this.pageA * 2.0F)));
        }

        if (h > 0.01F) {
            this.drawHome(canvas, f, g, h);
        }

        if (this.shownPage != 0 && this.pageA > 0.01F) {
            this.drawPanel(canvas, easeOut(this.pageA));
        }

        this.drawFooter(canvas, f, g);
        this.drawStatus(canvas, f, g);
    }

    private void drawStatus(Canvas canvas, float f, float g) {
        String string = this.status;
        if (!string.isEmpty()) {
            boolean bl = AltSwitcher.busy();
            float h = 1.0F;
            long l = System.currentTimeMillis() - this.statusAt;
            if (!bl && l > 4000L) {
                h = Math.max(0.0F, 1.0F - (float) (l - 4000L) / 700.0F);
            }

            if (h <= 0.0F) {
                this.status = "";
            } else {
                float i = canvas.textWidth("inter-med", 13.0F, string);
                float j = i + (bl ? 46.0F : 32.0F);
                float k = (f - j) / 2.0F;
                float m = g - 92.0F;
                canvas.save();
                canvas.alpha(h);
                canvas.rect(k, m, j, 32.0F, 16.0F, black(0.55F));
                canvas.stroke(
                        k + 0.5F,
                        m + 0.5F,
                        j - 1.0F,
                        31.0F,
                        16.0F,
                        1.0F,
                        this.statusError ? -1998239667 : white(0.14F));
                if (bl) {
                    float n = MenuRenderer.time() * 5.0F;
                    canvas.arc(k + 20.0F, m + 16.0F, 6.0F, n, n + 4.2F, 1.6F, white(0.8F));
                }

                canvas.text(
                        "inter-med",
                        13.0F,
                        k + (bl ? 32.0F : 16.0F),
                        m + 16.5F,
                        17,
                        this.statusError ? -30066 : white(0.9F),
                        string);
                canvas.restore();
            }
        }
    }

    private void drawHome(Canvas canvas, float f, float g, float h) {
        float i = MenuRenderer.time();
        float j = this.age();
        int k = layout();
        float l = k == 0 ? -50.0F * this.pageA : 0.0F;
        boolean bl = LaunchIntro.running();
        float m = this.launched ? 1.0F : easeOut(j / 0.6F);
        float n = k == 2 ? 132.0F : 116.0F;
        float o;
        float p;
        if (k == 1) {
            o = this.leftX();
            p = this.stackTop();
        } else if (k == 2) {
            o = f / 2.0F - n / 2.0F;
            p = g * 0.36F - n / 2.0F;
        } else {
            o = f / 2.0F - 58.0F;
            p = this.stackTop();
        }

        o += MenuRenderer.parallaxX(-6.0F) + l;
        p += MenuRenderer.parallaxY(-6.0F);
        float q = MainMenu.glow();
        float r = 0.82F + 0.18F * (float) Math.sin(i * 1.6F);
        float s = k == 2 ? h * (1.0F - this.pageA) : h;
        LaunchIntro.place(o, p, n);
        q *= bl ? LaunchIntro.reveal() : 1.0F;
        canvas.save();
        canvas.alpha(m * s);
        canvas.glow(o + n / 2.0F, p + n / 2.0F, n * 1.55F, white(0.1F * q * r));
        canvas.glow(o + n / 2.0F, p + n / 2.0F, n * 0.85F, white(0.16F * q * r));
        float t = 0.92F + 0.08F * m;
        float u = n * t;
        if (!bl) {
            canvas.image("clarity_logo", o + (n - u) / 2.0F, p + (n - u) / 2.0F, u, u, 1.0F);
        }

        if (k == 1) {
            if (bl) {
                canvas.alpha(LaunchIntro.reveal());
            }

            canvas.text(
                    "inter-sb",
                    34.0F,
                    o + n + 22.0F,
                    p + n / 2.0F - 8.0F,
                    17,
                    white(0.95F),
                    "Clarity");
            canvas.text(
                    "inter",
                    13.0F,
                    o + n + 23.0F,
                    p + n / 2.0F + 20.0F,
                    17,
                    white(0.4F),
                    "Clarity 2.1");
        }

        canvas.restore();
        float v = this.buttonW();
        float w = NightScene.ready() ? 0.9F : 0.62F;

        for (int x = 0; x < LABELS.length; x++) {
            float y = this.buttonX(x) + l;
            float z = this.buttonY(x);
            float ba = easeOut((j - 0.16F - x * 0.05F) / 0.4F);
            if (!(ba <= 0.0F)) {
                boolean bl1 = x == 0 && this.page == 1 || x == 1 && this.page == 2;
                boolean bl2 = ba > 0.95F && h > 0.9F && this.over(y, z, v, 50.0F);
                this.hover[x] = this.approach(this.hover[x], !bl2 && !bl1 ? 0.0F : 1.0F, 14.0F);
                float bb = this.hover[x];
                canvas.save();
                canvas.alpha(ba * h);
                canvas.translate(0.0F, (1.0F - ba) * 14.0F);
                if (k == 1) {
                    float bc = 0.03F + 0.055F * bb + (bl1 ? 0.05F : 0.0F);
                    canvas.rect(y, z, v, 50.0F, 14.0F, white(bc));
                    canvas.stroke(
                            y + 0.5F,
                            z + 0.5F,
                            v - 1.0F,
                            49.0F,
                            14.0F,
                            1.0F,
                            white(bl1 ? 0.24F : 0.06F + 0.13F * bb));
                    float bd = z + 25.0F;
                    menuIcon(
                            canvas,
                            x,
                            y + 30.0F,
                            bd,
                            white(0.5F + 0.42F * bb + (bl1 ? 0.1F : 0.0F)));
                    canvas.text(
                            "inter-med",
                            16.0F,
                            y + 54.0F,
                            bd + 0.5F,
                            17,
                            white(w + (1.0F - w) * Math.max(bb, bl1 ? 1.0F : 0.0F)),
                            LABELS[x]);
                    float be = y + v - 22.0F;
                    float bf = 0.22F + 0.5F * bb;
                    canvas.line(be - 3.0F, bd - 5.0F, be + 2.0F, bd, 1.7F, white(bf));
                    canvas.line(be + 2.0F, bd, be - 3.0F, bd + 5.0F, 1.7F, white(bf));
                } else {
                    if (bb > 0.01F) {
                        canvas.glow(y + v / 2.0F, z + 25.0F, v * 0.42F, white(0.05F * bb));
                        canvas.rect(y, z, v, 50.0F, 12.0F, white(0.07F * bb));
                        canvas.stroke(
                                y + 0.5F,
                                z + 0.5F,
                                v - 1.0F,
                                49.0F,
                                12.0F,
                                1.0F,
                                white(0.18F * bb));
                    }

                    float bg = (k == 2 ? 16.5F : 19.0F) + bb * 0.6F;
                    float bh = y + v / 2.0F;
                    canvas.text(
                            "inter-med", bg, bh, z + 25.0F, 18, white(w + (1.0F - w) * bb), LABELS[x]);
                    float bi = 26.0F * bb;
                    if (bi > 0.5F) {
                        canvas.line(
                                bh - bi,
                                z + 50.0F - 11.0F,
                                bh + bi,
                                z + 50.0F - 11.0F,
                                1.5F,
                                white(0.85F * bb));
                    }
                }

                canvas.restore();
            }
        }
    }

    private void drawFooter(Canvas canvas, float f, float g) {
        float h = easeOut((this.age() - 0.4F) / 0.5F);
        canvas.save();
        canvas.alpha(h);
        if (layout() != 1) {
            canvas.text(
                    "inter",
                    12.0F,
                    f - 32.0F,
                    g - 38.0F,
                    20,
                    white(NightScene.ready() ? 0.7F : 0.28F),
                    "Clarity 2.1");
        }

        float i = f - 52.0F;
        float j = 28.0F;
        float k = 24.0F;
        this.quitHover =
                this.approach(
                        this.quitHover,
                        this.over(i - 6.0F, j - 6.0F, k + 12.0F, k + 12.0F) ? 1.0F : 0.0F,
                        14.0F);
        float l = 0.35F + 0.55F * this.quitHover;
        float m = i + k / 2.0F;
        float n = j + k / 2.0F;
        canvas.arc(
                m,
                n,
                8.0F,
                (float) Math.toRadians(-60.0),
                (float) Math.toRadians(240.0),
                1.6F,
                white(l));
        canvas.line(m, n - 10.0F, m, n - 2.0F, 1.6F, white(l));
        canvas.restore();
    }

    private void drawPanel(Canvas canvas, float f) {
        float g = this.panelX();
        float h = this.panelY();
        float i = this.panelW();
        float j = this.panelH();
        canvas.save();
        canvas.alpha(f);
        canvas.translate(
                layout() == 1 ? (1.0F - f) * 30.0F : 0.0F,
                layout() == 1 ? 0.0F : (1.0F - f) * 18.0F);
        canvas.shadow(g, h, i, j, 20.0F, 40.0F, black(0.45F));
        canvas.rect(g, h, i, j, 20.0F, black(0.42F));
        canvas.glass(g, h, i, j, 20.0F, 0.6F);
        canvas.stroke(g + 0.5F, h + 0.5F, i - 1.0F, j - 1.0F, 20.0F, 1.0F, white(0.1F));
        boolean bl = this.shownPage == 1;
        List<MainMenuScreen.Row> list = this.rows();
        canvas.text(
                "inter-sb",
                26.0F,
                g + 28.0F,
                h + 40.0F,
                17,
                white(0.97F),
                bl ? "Singleplayer" : "Multiplayer");
        String string =
                bl
                        ? (this.worlds == null
                                ? (this.worldsError != null ? this.worldsError : "Loading worlds…")
                                : count(list.size(), "world"))
                        : count(list.size(), "server");
        canvas.text("inter", 13.0F, g + 28.0F, h + 66.0F, 17, white(0.42F), string);
        float k = Math.min(220.0F, i * 0.36F);
        float l = g + i - 28.0F - 34.0F - 10.0F - k;
        float m = h + 26.0F;
        canvas.rect(l, m, k, 30.0F, 15.0F, white(this.query.isEmpty() ? 0.05F : 0.09F));
        canvas.stroke(
                l + 0.5F,
                m + 0.5F,
                k - 1.0F,
                29.0F,
                15.0F,
                1.0F,
                white(this.query.isEmpty() ? 0.1F : 0.22F));
        canvas.ring(l + 16.0F, m + 14.0F, 5.0F, 1.4F, white(0.5F));
        canvas.line(l + 19.5F, m + 17.5F, l + 23.0F, m + 21.0F, 1.4F, white(0.5F));
        boolean bl1 = (System.currentTimeMillis() / 530L & 1L) == 0L;
        String string7 = "inter";
        float bp = l + 30.0F;
        float bq = m + 15.5F;
        int br = white(this.query.isEmpty() ? 0.35F : 0.9F);
        String string8;
        if (this.query.isEmpty()) {
            string8 = "Type to search";
        } else {
            string8 = ellipsize(canvas, "inter", 13.0F, this.query, k - 44.0F);
            String string4 = String.valueOf(bl1 ? "|" : "");
            String string3 = String.valueOf(string8);
            string8 = string3 + string4;
        }

        canvas.text(string7, 13.0F, bp, bq, 17, br, string8);
        float n = g + i - 28.0F - 17.0F;
        float o = h + 41.0F;
        this.closeHover =
                this.approach(
                        this.closeHover,
                        this.over(n - 17.0F, o - 17.0F, 34.0F, 34.0F) ? 1.0F : 0.0F,
                        14.0F);
        canvas.circle(n, o, 17.0F, white(0.04F + 0.08F * this.closeHover));
        float p = 0.5F + 0.45F * this.closeHover;
        canvas.line(n - 5.0F, o - 5.0F, n + 5.0F, o + 5.0F, 1.6F, white(p));
        canvas.line(n + 5.0F, o - 5.0F, n - 5.0F, o + 5.0F, 1.6F, white(p));
        float q = this.listTop();
        float r = this.listBot();
        float s = g + 16.0F;
        float t = i - 32.0F;
        boolean bl2 = this.shownPage == 2 && !list.isEmpty();
        float u = q;
        if (bl2) {
            MainMenuScreen.Row row = this.featured(list);
            this.drawServerHero(canvas, row, s, q, t, 150.0F);
            u = q + 150.0F + 30.0F;
            canvas.text("inter-med", 12.5F, s + 2.0F, q + 150.0F + 15.0F, 17, white(0.4F), "All servers");
        }

        int bg = bl2 ? 1 : 0;
        boolean bl3 = this.shownPage == 2;
        int v = this.serverCols(t);
        float w = 14.0F;
        float x = (t - (v - 1) * w) / v;
        float y = 112.0F;
        int z = list.size() - bg;
        float ba = bl3 ? (float) Math.ceil((double) z / v) * (y + w) : z * 68.0F;
        float bb = Math.max(0.0F, ba - (r - u));
        this.scrollTarget = Math.max(0.0F, Math.min(bb, this.scrollTarget));
        this.scroll = this.approach(this.scroll, this.scrollTarget, 18.0F);
        canvas.save();
        canvas.scissor(g, u - 2.0F, i, r - u + 4.0F);
        if (list.isEmpty()) {
            float bc = (q + r) / 2.0F;
            String string6;
            if (!this.query.isEmpty()) {
                String string5 = String.valueOf(this.query);
                string6 = "Nothing matches \"" + string5 + "\"";
            } else {
                string6 = bl ? (this.worlds == null ? "" : "No worlds yet") : "No servers yet";
            }

            String string1 = string6;
            String string2 =
                    !this.query.isEmpty()
                            ? "Backspace to clear the search"
                            : (bl ? (this.worlds == null ? "" : "Create one below to start playing.") : "Add one below, or use Direct Connect.");
            if (bl && this.worlds == null && this.worldsError == null) {
                spinner(canvas, g + i / 2.0F, bc, white(0.6F));
            }

            canvas.text("inter-med", 15.0F, g + i / 2.0F, bc - 8.0F, 18, white(0.7F), string1);
            canvas.text("inter", 12.5F, g + i / 2.0F, bc + 14.0F, 18, white(0.35F), string2);
        }

        for (int bh = bg; bh < list.size(); bh++) {
            int bi = bh - bg;
            if (bl3) {
                float bk = s + bi % v * (x + w);
                float bd = u + bi / v * (y + w) - this.scroll;
                if (!(bd + y < u - 4.0F) && !(bd > r + 4.0F)) {
                    this.drawServerCard(
                            canvas, (MainMenuScreen.Row) list.get(bh), bk, bd, x, y, u, r);
                }
            } else {
                float bm = u + bi * 68.0F - this.scroll;
                if (!(bm + 62.0F < u - 4.0F) && !(bm > r + 4.0F)) {
                    this.drawRow(canvas, (MainMenuScreen.Row) list.get(bh), s, bm, t, u, r);
                }
            }
        }

        canvas.restore();
        q = u;
        if (this.scroll > 1.0F) {
            canvas.gradient(
                    g + 1.0F, q - 2.0F, i - 2.0F, 18.0F, 0.0F, black(0.35F), black(0.0F), false);
        }

        if (this.scroll < bb - 1.0F) {
            canvas.gradient(
                    g + 1.0F, r - 16.0F, i - 2.0F, 18.0F, 0.0F, black(0.0F), black(0.35F), false);
        }

        String[] strings = this.footerLabels();
        float bj = h + j - 52.0F;
        float bn = g + 28.0F;

        for (int bo = 0; bo < strings.length; bo++) {
            float be = this.footerW(canvas, strings[bo], bo);
            this.footW[bo] = be;
            boolean bl4 = this.over(bn, bj, be, 34.0F);
            this.footHover[bo] = this.approach(this.footHover[bo], bl4 ? 1.0F : 0.0F, 14.0F);
            float bf = this.footHover[bo];
            if (bo == 0) {
                canvas.rect(bn, bj, be, 34.0F, 11.0F, white(0.9F + 0.08F * bf));
                canvas.text(
                        "inter-sb", 13.5F, bn + be / 2.0F, bj + 17.5F, 18, black(0.9F), strings[bo]);
            } else {
                canvas.rect(bn, bj, be, 34.0F, 11.0F, white(0.05F + 0.07F * bf));
                canvas.stroke(
                        bn + 0.5F,
                        bj + 0.5F,
                        be - 1.0F,
                        33.0F,
                        11.0F,
                        1.0F,
                        white(0.12F + 0.12F * bf));
                canvas.text(
                        "inter-med",
                        13.5F,
                        bn + be / 2.0F,
                        bj + 17.5F,
                        18,
                        white(0.65F + 0.3F * bf),
                        strings[bo]);
            }

            bn += be + 10.0F;
        }

        canvas.restore();
    }

    private float footerW(Canvas canvas, String string, int i) {
        return Math.max(
                i == 0 ? 130.0F : 96.0F,
                canvas.textWidth(i == 0 ? "inter-sb" : "inter-med", 13.5F, string) + 36.0F);
    }

    private String[] footerLabels() {
        return this.shownPage == 1
                ? new String[] {"Create World", "All Worlds"}
                : new String[] {"Add Server", "Direct Connect", "Refresh", "All Servers"};
    }

    private int serverCols(float f) {
        return f > 620.0F ? 2 : 1;
    }

    private void drawServerCard(
            Canvas canvas,
            MainMenuScreen.Row row,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k) {
        boolean bl = this.over(f, g, h, i) && this.my >= j && this.my <= k;
        boolean bl1 = row.key.equals(this.selected);
        float l =
                this.approach(
                        this.rowHover.getOrDefault(row.key, 0.0F),
                        bl ? 1.0F : (bl1 ? 0.5F : 0.0F),
                        14.0F);
        this.rowHover.put(row.key, l);
        float m = -3.0F * l;
        float n = g + m;
        canvas.rect(f, n, h, i, 16.0F, white(0.035F + 0.05F * l + (bl1 ? 0.03F : 0.0F)));
        if (bl1) {
            canvas.stroke(f + 0.5F, n + 0.5F, h - 1.0F, i - 1.0F, 16.0F, 1.4F, -1724219444);
        } else {
            canvas.stroke(
                    f + 0.5F, n + 0.5F, h - 1.0F, i - 1.0F, 16.0F, 1.0F, white(0.07F + 0.12F * l));
        }

        float o = 48.0F;
        float p = f + 18.0F;
        float q = n + 18.0F;
        canvas.shadow(p, q, o, o, 11.0F, 14.0F, black(0.3F));
        String string = String.valueOf(row.key);
        if (!canvas.imageBytes("menu:" + string, row.icon, p, q, o, o, 11.0F, 1.0F)) {
            canvas.rect(p, q, o, o, 11.0F, 775585740);
            canvas.text(
                    "inter-sb",
                    20.0F,
                    p + o / 2.0F,
                    q + o / 2.0F + 0.5F,
                    18,
                    white(0.9F),
                    row.title.isEmpty() ? "?" : row.title.substring(0, 1).toUpperCase());
        }

        float r = p + o + 14.0F;
        float s = f + h - 18.0F;
        canvas.text(
                "inter-sb",
                16.0F,
                r,
                n + 32.0F,
                17,
                white(0.96F),
                ellipsize(canvas, "inter-sb", 16.0F, row.title, s - r - 6.0F));
        canvas.text(
                "inter",
                12.5F,
                r,
                n + 52.0F,
                17,
                white(0.44F),
                ellipsize(canvas, "inter", 12.5F, row.sub, s - r - 6.0F));
        float t = n + i - 24.0F;
        float u = f + 18.0F;
        if (!row.right.isEmpty()) {
            String string1 = String.valueOf(row.right);
            u = this.heroChip(canvas, u, t, "◉ " + string1, white(0.7F));
        }

        if (!row.rightSub.isEmpty()) {
            int v =
                    row.status >= 5
                            ? -7347280
                            : (row.status >= 3
                                    ? -1523366
                                    : (row.status == 0 ? -7629913 : -1601649));
            u = this.heroChip(canvas, u, t, row.rightSub, v);
        } else if (row.right.isEmpty()) {
            this.heroChip(canvas, u, t, row.status < 0 ? "Offline" : "Pinging…", white(0.4F));
        }

        float bc = 74.0F;
        float w = 32.0F;
        float x = f + h - bc - 14.0F;
        float y = n + i - w - 14.0F;
        boolean bl2 = this.over(x, y, bc, w);
        canvas.rect(x, y, bc, w, 10.0F, white(bl2 ? 1.0F : 0.88F));
        canvas.text("inter-sb", 13.0F, x + bc / 2.0F, y + w / 2.0F + 0.5F, 18, black(0.9F), "Join");
        if (l > 0.04F) {
            float z = f + h - 14.0F;
            float ba = n + 14.0F;
            boolean bl3 = this.over(z - 12.0F, ba - 12.0F, 24.0F, 24.0F);
            canvas.circle(z, ba, 10.0F, black(0.35F * l));
            float bb = (bl3 ? 0.95F : 0.5F) * l;
            canvas.line(z - 4.0F, ba - 4.0F, z + 4.0F, ba + 4.0F, 1.5F, white(bb));
            canvas.line(z + 4.0F, ba - 4.0F, z - 4.0F, ba + 4.0F, 1.5F, white(bb));
        }
    }

    private MainMenuScreen.Row featured(List<MainMenuScreen.Row> list) {
        if (this.selected != null) {
            for (MainMenuScreen.Row row : (Iterable<MainMenuScreen.Row>) list) {
                if (row.key.equals(this.selected)) {
                    return row;
                }
            }
        }

        return (MainMenuScreen.Row) list.get(0);
    }

    private void drawServerHero(
            Canvas canvas, MainMenuScreen.Row row, float f, float g, float h, float i) {
        if (this.over(f, g, h, i) && this.my >= this.listTop()) {
            boolean bl1 = true;
        } else {
            boolean bl2 = false;
        }

        canvas.rect(f, g, h, i, 16.0F, white(0.05F));
        canvas.gradient(f, g, h, i, 16.0F, 775585740, 171605964, true);
        canvas.stroke(f + 0.5F, g + 0.5F, h - 1.0F, i - 1.0F, 16.0F, 1.0F, white(0.14F));
        float j = 56.0F;
        float k = f + 22.0F;
        float l = g + 22.0F;
        canvas.shadow(k, l, j, j, 12.0F, 16.0F, black(0.4F));
        String string = String.valueOf(row.key);
        if (!canvas.imageBytes("menu:" + string, row.icon, k, l, j, j, 12.0F, 1.0F)) {
            canvas.rect(k, l, j, j, 12.0F, 859471820);
            canvas.text(
                    "inter-sb",
                    24.0F,
                    k + j / 2.0F,
                    l + j / 2.0F + 1.0F,
                    18,
                    white(0.9F),
                    row.title.isEmpty() ? "?" : row.title.substring(0, 1).toUpperCase());
        }

        canvas.text(
                "inter-sb",
                24.0F,
                k + j + 18.0F,
                g + 36.0F,
                17,
                white(0.98F),
                ellipsize(canvas, "inter-sb", 24.0F, row.title, h - j - 200.0F));
        canvas.text(
                "inter",
                13.0F,
                k + j + 18.0F,
                g + 60.0F,
                17,
                white(0.5F),
                ellipsize(canvas, "inter", 13.0F, row.sub, h - j - 60.0F));
        float m = g + i - 30.0F;
        float n = f + 22.0F;
        if (!row.right.isEmpty()) {
            String string1 = String.valueOf(row.right);
            n = this.heroChip(canvas, n, m, "◉ " + string1, white(0.72F));
        }

        if (!row.rightSub.isEmpty()) {
            int o = row.status >= 5 ? -7347280 : (row.status >= 3 ? -1523366 : -1601649);
            n = this.heroChip(canvas, n, m, row.rightSub, o);
        }

        float u = 118.0F;
        float p = 40.0F;
        float q = f + h - u - 20.0F;
        float r = g + i - p - 18.0F;
        boolean bl = this.over(q, r, u, p);
        canvas.rect(q, r, u, p, 12.0F, white(bl ? 1.0F : 0.92F));
        float s = q + 34.0F;
        float t = r + p / 2.0F;
        canvas.strokeLines(
                new float[] {s - 5.0F, t - 7.0F, s + 7.0F, t, s - 5.0F, t + 7.0F},
                true,
                2.0F,
                black(0.9F));
        canvas.text("inter-sb", 15.0F, q + u / 2.0F + 10.0F, t + 0.5F, 18, black(0.9F), "Join");
    }

    private float heroChip(Canvas canvas, float f, float g, String string, int i) {
        float h = canvas.textWidth("inter-med", 12.0F, string);
        float j = h + 22.0F;
        canvas.rect(f, g - 12.0F, j, 24.0F, 12.0F, white(0.06F));
        canvas.text("inter-med", 12.0F, f + 11.0F, g + 0.5F, 17, i, string);
        return f + j + 8.0F;
    }

    private void drawRow(
            Canvas canvas, MainMenuScreen.Row row, float f, float g, float h, float i, float j) {
        boolean bl = this.my >= i && this.my <= j && this.over(f, g, h, 62.0F);
        boolean bl1 = row.key.equals(this.selected);
        float k =
                this.approach(
                        this.rowHover.getOrDefault(row.key, 0.0F),
                        bl ? 1.0F : (bl1 ? 0.55F : 0.0F),
                        14.0F);
        this.rowHover.put(row.key, k);
        if (k > 0.01F) {
            canvas.rect(f, g, h, 62.0F, 14.0F, white(0.055F * k));
            canvas.stroke(f + 0.5F, g + 0.5F, h - 1.0F, 61.0F, 14.0F, 1.0F, white(0.11F * k));
        }

        float l = 40.0F;
        float m = f + 12.0F;
        float n = g + (62.0F - l) / 2.0F;
        String string1 = String.valueOf(row.key);
        if (!canvas.imageBytes("menu:" + string1, row.icon, m, n, l, l, 9.0F, 1.0F)) {
            canvas.rect(m, n, l, l, 9.0F, white(0.08F));
            String string =
                    row.title.isEmpty() ? "?" : row.title.substring(0, 1).toUpperCase();
            canvas.text(
                    "inter-sb", 17.0F, m + l / 2.0F, n + l / 2.0F + 0.5F, 18, white(0.75F), string);
        }

        float v = f + h - 12.0F;
        float o = 0.0F;
        if (k > 0.02F && row.playable) {
            float p = 64.0F;
            float q = v - p;
            boolean bl2 = this.over(q, g + 15.0F, p, 32.0F);
            canvas.rect(q, g + 15.0F, p, 32.0F, 10.0F, white((bl2 ? 0.98F : 0.88F) * k));
            canvas.text(
                    "inter-sb",
                    13.0F,
                    q + p / 2.0F,
                    g + 31.5F,
                    18,
                    black(0.9F * k),
                    this.shownPage == 1 ? "Play" : "Join");
            o = p + 8.0F;
            if (this.shownPage == 2) {
                boolean bl3 = row.key.equals(this.confirmRemove);
                float r = q - 8.0F - (bl3 ? 74.0F : 30.0F);
                boolean bl4 = this.over(r, g + 16.0F, bl3 ? 74.0F : 30.0F, 30.0F);
                if (bl3) {
                    canvas.rect(
                            r,
                            g + 16.0F,
                            74.0F,
                            30.0F,
                            10.0F,
                            Math.round(k * 255.0F) << 24 | 15026253);
                    canvas.text("inter-sb", 12.5F, r + 37.0F, g + 31.5F, 18, white(k), "Remove?");
                } else {
                    canvas.rect(
                            r, g + 16.0F, 30.0F, 30.0F, 10.0F, white((bl4 ? 0.12F : 0.05F) * k));
                    float s = r + 15.0F;
                    float t = g + 31.0F;
                    canvas.line(
                            s - 5.0F,
                            t - 5.0F,
                            s + 5.0F,
                            t + 5.0F,
                            1.5F,
                            white((bl4 ? 0.95F : 0.55F) * k));
                    canvas.line(
                            s + 5.0F,
                            t - 5.0F,
                            s - 5.0F,
                            t + 5.0F,
                            1.5F,
                            white((bl4 ? 0.95F : 0.55F) * k));
                }

                float bb = r - 8.0F - 30.0F;
                boolean bl5 = this.over(bb, g + 16.0F, 30.0F, 30.0F);
                canvas.rect(bb, g + 16.0F, 30.0F, 30.0F, 10.0F, white((bl5 ? 0.12F : 0.05F) * k));
                float u = (bl5 ? 0.95F : 0.55F) * k;
                canvas.line(bb + 10.0F, g + 36.0F, bb + 20.0F, g + 26.0F, 1.6F, white(u));
                canvas.line(bb + 9.0F, g + 37.0F, bb + 10.5F, g + 35.5F, 2.2F, white(u));
                o += (bl3 ? 74.0F : 30.0F) + 8.0F + 30.0F + 8.0F;
            }
        }

        float w = 1.0F - k * (row.playable ? 1.0F : 0.0F);
        float x = v - Math.max(o * k, 0.0F);
        if (w > 0.02F) {
            if (this.shownPage == 2) {
                this.drawPing(canvas, v - 18.0F, g + 22.0F, row.status, w);
                if (!row.right.isEmpty()) {
                    canvas.text(
                            "inter-med", 12.5F, v - 30.0F, g + 22.5F, 20, white(0.62F * w), row.right);
                }

                if (!row.rightSub.isEmpty()) {
                    canvas.text("inter", 11.5F, v, g + 41.0F, 20, white(0.36F * w), row.rightSub);
                }
            } else {
                if (!row.right.isEmpty()) {
                    canvas.text("inter-med", 12.0F, v, g + 22.5F, 20, white(0.55F * w), row.right);
                }

                if (!row.rightSub.isEmpty()) {
                    canvas.text("inter", 11.5F, v, g + 41.0F, 20, white(0.34F * w), row.rightSub);
                }
            }
        }

        float y = 0.0F;
        if (w > 0.02F) {
            y =
                    Math.max(
                            canvas.textWidth("inter-med", 12.5F, row.right)
                                    + (this.shownPage == 2 ? 30.0F : 0.0F),
                            canvas.textWidth("inter", 11.5F, row.rightSub));
        }

        float z = m + l + 14.0F;
        float ba = Math.min(x, v - y * w) - z - 14.0F;
        canvas.text(
                "inter-med",
                15.0F,
                z,
                g + 22.5F,
                17,
                white(row.playable ? 0.95F : 0.55F),
                ellipsize(canvas, "inter-med", 15.0F, row.title, ba));
        canvas.text(
                "inter",
                12.5F,
                z,
                g + 41.0F,
                17,
                white(0.42F),
                ellipsize(canvas, "inter", 12.5F, row.sub, ba));
    }

    private void drawPing(Canvas canvas, float f, float g, int i, float h) {
        if (i != 0) {
            if (i < 0) {
                int n = i == -1 ? 15026253 : 16098596;
                canvas.circle(f + 5.0F, g, 3.5F, Math.round(h * 220.0F) << 24 | n);
            } else {
                for (int m = 0; m < 5; m++) {
                    float o = 3.0F + m * 2.0F;
                    boolean bl = m < i;
                    canvas.rect(
                            f - 4.0F + m * 3.4F,
                            g + 5.0F - o,
                            2.2F,
                            o,
                            1.0F,
                            white((bl ? 0.85F : 0.18F) * h));
                }
            }
        } else {
            float j = MenuRenderer.time() * 3.0F;

            for (int k = 0; k < 3; k++) {
                float l = 0.5F + 0.5F * (float) Math.sin(j - k * 0.7F);
                canvas.circle(f + k * 5.0F, g, 1.6F, white((0.25F + 0.5F * l) * h));
            }
        }
    }

    private List<MainMenuScreen.Row> rows() {
        ArrayList<MainMenuScreen.Row> arrayList = new ArrayList<>();
        String string = this.query.toLowerCase(Locale.ROOT);
        if (this.shownPage == 1) {
            List<LevelSummary> list = this.worlds;
            if (list == null) {
                return arrayList;
            }

            for (LevelSummary levelSummary : (Iterable<LevelSummary>) list) {
                String string1 = levelSummary.getLevelName();
                if (string.isEmpty()
                        || string1.toLowerCase(Locale.ROOT).contains(string)
                        || levelSummary.getLevelId().toLowerCase(Locale.ROOT).contains(string)) {
                    String string2;
                    try {
                        string2 =
                                levelSummary.isHardcore()
                                        ? "Hardcore"
                                        : levelSummary
                                                .getGameMode()
                                                .getShortDisplayName()
                                                .getString();
                    } catch (Throwable throwable2) {
                        string2 = "";
                    }

                    String string6 = String.valueOf(levelSummary.hasCommands() ? "  ·  Cheats" : "");
                    String string5 = String.valueOf(string2);
                    String string3 = string5 + string6;

                    String string4;
                    try {
                        string4 = levelSummary.getWorldVersionName().getString();
                    } catch (Throwable throwable1) {
                        string4 = "";
                    }

                    boolean bl =
                            !levelSummary.isLocked()
                                    && !levelSummary.isDisabled()
                                    && levelSummary.primaryActionActive();
                    if (!bl) {
                        try {
                            string3 = levelSummary.getInfo().getString();
                        } catch (Throwable throwable) {
                        }
                    }

                    String string7 = String.valueOf(levelSummary.getLevelId());
                    arrayList.add(
                            new MainMenuScreen.Row(
                                    "w:" + string7,
                                    string1,
                                    string3,
                                    levelSummary.getLastPlayed() > 0L
                                            ? ago(levelSummary.getLastPlayed())
                                            : "",
                                    string4,
                                    0,
                                    (byte[]) this.worldIcons.get(levelSummary.getLevelId()),
                                    bl,
                                    levelSummary));
                }
            }
        } else if (this.servers != null) {
            for (int i = 0; i < this.servers.size(); i++) {
                ServerData serverData = this.servers.get(i);
                if (string.isEmpty()
                        || serverData.name.toLowerCase(Locale.ROOT).contains(string)
                        || serverData.ip.toLowerCase(Locale.ROOT).contains(string)) {
                    this.ensurePinged(serverData);
                    String string11 = "";
                    String string12 = "";
                    int j;
                    switch (serverData.state()) {
                        case SUCCESSFUL:
                            long l = serverData.ping;
                            j =
                                    l < 0L
                                            ? 1
                                            : (l < 150L
                                                    ? 5
                                                    : (l < 300L
                                                            ? 4
                                                            : (l < 600L
                                                                    ? 3
                                                                    : (l < 1000L ? 2 : 1))));
                            if (serverData.players != null) {
                                string11 =
                                        String.format(
                                                Locale.ROOT,
                                                "%,d/%,d",
                                                serverData.players.online(),
                                                serverData.players.max());
                            }

                            if (l >= 0L) {
                                String string8 = String.valueOf(l);
                                string12 = string8 + " ms";
                            }
                            break;
                        case UNREACHABLE:
                            j = -1;
                            string12 = "Offline";
                            break;
                        case INCOMPATIBLE:
                            j = -2;
                            string12 =
                                    serverData.version != null
                                            ? serverData.version.getString()
                                            : "Incompatible";
                            break;
                        default:
                            j = 0;
                    }

                    String string13 =
                            serverData.motd != null
                                    ? serverData
                                            .motd
                                            .getString()
                                            .replaceAll("§.", "")
                                            .replace('\n', ' ')
                                            .replaceAll("\\s{2,}", " ")
                                            .trim()
                                    : "";
                    if (string13.isEmpty()) {
                        string13 = serverData.ip;
                    }

                    String string10 = String.valueOf(serverData.ip);
                    String string9 = String.valueOf(i);
                    arrayList.add(
                            new MainMenuScreen.Row(
                                    "s:" + string9 + ":" + string10,
                                    serverData.name,
                                    string13,
                                    string11,
                                    string12,
                                    j,
                                    serverData.getIconBytes(),
                                    true,
                                    serverData));
                }
            }
        }

        return arrayList;
    }

    public void openPage(int i) {
        if (this.page == i) {
            this.page = 0;
        } else {
            this.page = i;
            this.query = "";
            this.scroll = this.scrollTarget = 0.0F;
            this.selected = null;
            this.confirmRemove = null;
            if (i == 1) {
                this.loadWorlds();
            }

            if (i == 2) {
                this.loadServers();
            }
        }
    }

    private void loadWorlds() {
        if (!this.worldsLoading) {
            this.worldsLoading = true;
            this.worldsError = null;
            Minecraft minecraft = Minecraft.getInstance();

            try {
                LevelStorageSource levelStorageSource = minecraft.getLevelSource();
                levelStorageSource
                        .loadLevelSummaries(levelStorageSource.findLevelCandidates())
                        .whenComplete(
                                (list, throwable1) -> {
                                    if (throwable1 == null && list != null) {
                                        ArrayList<LevelSummary> arrayList = new ArrayList<>(list);
                                        Collections.sort(arrayList);

                                        for (LevelSummary levelSummary :
                                                (Iterable<LevelSummary>) arrayList) {
                                            try {
                                                Path path = levelSummary.getIcon();
                                                if (path != null
                                                        && Files.isRegularFile(path)
                                                        && Files.size(path) < 524288L) {
                                                    this.worldIcons.put(
                                                            levelSummary.getLevelId(),
                                                            Files.readAllBytes(path));
                                                }
                                            } catch (Throwable throwable2) {
                                            }
                                        }

                                        this.worlds = arrayList;
                                    } else {
                                        this.worldsError = "Couldn't read your saves folder";
                                        this.worlds = List.of();
                                    }

                                    this.worldsLoading = false;
                                });
            } catch (Throwable throwable) {
                this.worldsError = "Couldn't read your saves folder";
                this.worlds = List.of();
                this.worldsLoading = false;
            }
        }
    }

    private void loadServers() {
        try {
            this.pinger.removeAll();
        } catch (Throwable throwable) {
        }

        this.servers = new ServerList(Minecraft.getInstance());
        this.servers.load();
    }

    private void ensurePinged(ServerData serverData) {
        if (serverData.state() == State.INITIAL) {
            serverData.setState(State.PINGING);
            serverData.motd = Component.empty();
            serverData.status = Component.empty();
            Minecraft minecraft = Minecraft.getInstance();
            ServerList serverList = this.servers;
            PING_POOL.submit(
                    () -> {
                        try {
                            this.pinger.pingServer(
                                    serverData,
                                    () ->
                                            minecraft.execute(
                                                    () -> {
                                                        if (serverList == this.servers) {
                                                            serverList.save();
                                                        }
                                                    }),
                                    () -> {},
                                    EventLoopGroupHolder.remote(
                                            minecraft.options.useNativeTransport()));
                        } catch (UnknownHostException unknownHostException) {
                            serverData.setState(State.UNREACHABLE);
                            serverData.motd = Component.literal("Can't resolve hostname");
                        } catch (Throwable throwable) {
                            serverData.setState(State.UNREACHABLE);
                            serverData.motd = Component.literal("Can't connect to server");
                        }
                    });
        }
    }

    private void play(MainMenuScreen.Row row) {
        Minecraft minecraft = Minecraft.getInstance();
        playClick(minecraft);
        if (row.ref instanceof LevelSummary levelSummary) {
            if (!row.playable) {
                return;
            }

            if (levelSummary.shouldBackup()
                    || levelSummary.requiresManualConversion()
                    || levelSummary.isDowngrade()
                    || !levelSummary.isCompatible()
                    || levelSummary.requiresFileFixing()) {
                minecraft.gui.setScreen(new SelectWorldScreen(this));
                return;
            }

            minecraft
                    .createWorldOpenFlows()
                    .openWorld(levelSummary.getLevelId(), () -> minecraft.gui.setScreen(this));
        } else if (row.ref instanceof ServerData serverData) {
            try {
                this.pinger.removeAll();
            } catch (Throwable throwable) {
            }

            ConnectScreen.startConnecting(
                    this,
                    minecraft,
                    ServerAddress.parseString(serverData.ip),
                    serverData,
                    false,
                    null);
        }
    }

    private void footer(int i) {
        Minecraft minecraft = Minecraft.getInstance();
        playClick(minecraft);
        if (this.shownPage == 1) {
            if (i == 0) {
                CreateWorldScreen.openFresh(minecraft, () -> minecraft.gui.setScreen(this));
            } else {
                minecraft.gui.setScreen(new SelectWorldScreen(this));
            }

            this.worlds = null;
        } else {
            switch (i) {
                case 0:
                    ServerData serverData1 =
                            new ServerData(I18n.get("selectServer.defaultName", new Object[0]), "", Type.OTHER);
                    minecraft.gui.setScreen(
                            new ManageServerScreen(
                                    this,
                                    Component.translatable("manageServer.add.title"),
                                    bl -> {
                                        if (bl && this.servers != null) {
                                            ServerData serverData3 =
                                                    this.servers.unhide(serverData1.ip);
                                            if (serverData3 != null) {
                                                serverData3.copyNameIconFrom(serverData1);
                                            } else {
                                                this.servers.add(serverData1, false);
                                            }

                                            this.servers.save();
                                        }

                                        minecraft.gui.setScreen(this);
                                    },
                                    serverData1));
                    break;
                case 1:
                    ServerData serverData =
                            new ServerData(I18n.get("selectServer.defaultName", new Object[0]), "", Type.OTHER);
                    minecraft.gui.setScreen(
                            new DirectJoinServerScreen(
                                    this,
                                    bl -> {
                                        if (bl) {
                                            ConnectScreen.startConnecting(
                                                    this,
                                                    minecraft,
                                                    ServerAddress.parseString(serverData.ip),
                                                    serverData,
                                                    false,
                                                    null);
                                        } else {
                                            minecraft.gui.setScreen(this);
                                        }
                                    },
                                    serverData));
                    break;
                case 2:
                    this.loadServers();
                    break;
                default:
                    minecraft.gui.setScreen(vanillaMultiplayer(this));
            }
        }
    }

    private void editServer(ServerData serverData) {
        Minecraft minecraft = Minecraft.getInstance();
        ServerData serverData1 = new ServerData(serverData.name, serverData.ip, Type.OTHER);
        serverData1.copyFrom(serverData);
        minecraft.gui.setScreen(
                new ManageServerScreen(
                        this,
                        Component.translatable("manageServer.edit.title"),
                        bl -> {
                            if (bl && this.servers != null) {
                                serverData.name = serverData1.name;
                                serverData.ip = serverData1.ip;
                                serverData.copyFrom(serverData1);
                                serverData.setState(State.INITIAL);
                                this.servers.save();
                            }

                            minecraft.gui.setScreen(this);
                        },
                        serverData1));
    }

    @Override
    protected void click(float f, float g) {
        Minecraft minecraft = Minecraft.getInstance();
        if (layout() == 1 || this.pageA < 0.5F) {
            float h = this.buttonW();

            for (int i = 0; i < LABELS.length; i++) {
                if (this.over(this.buttonX(i), this.buttonY(i), h, 50.0F)) {
                    playClick(minecraft);
                    boolean bl = MainMenu.inlineLists();
                    switch (i) {
                        case 0:
                            if (bl) {
                                this.openPage(1);
                            } else {
                                minecraft.gui.setScreen(new SelectWorldScreen(this));
                            }
                            break;
                        case 1:
                            if (bl) {
                                this.openPage(2);
                            } else {
                                minecraft.gui.setScreen(vanillaMultiplayer(this));
                            }
                            break;
                        case 2:
                            minecraft.gui.setScreen(new AltManagerScreen(this));
                            break;
                        case 3:
                            minecraft.gui.setScreen(new OptionsScreen(this, minecraft.options));
                    }

                    return;
                }
            }
        }

        if (this.over(this.w - 58.0F, 22.0F, 36.0F, 36.0F)) {
            playClick(minecraft);
            minecraft.stop();
        } else if (this.page == 0
                && this.pageA < 0.05F
                && MenuWorld.click(f / this.w, g / this.h, this::setStatus)) {
            playClick(minecraft);
        } else if (this.page != 0 && !(this.pageA < 0.6F)) {
            float bh = this.panelX();
            float bi = this.panelY();
            float bj = this.panelW();
            float j = this.panelH();
            if (!this.over(bh, bi, bj, j)) {
                this.page = 0;
            } else {
                float k = bh + bj - 28.0F - 17.0F;
                float l = bi + 41.0F;
                if (this.over(k - 17.0F, l - 17.0F, 34.0F, 34.0F)) {
                    playClick(minecraft);
                    this.page = 0;
                } else {
                    String[] strings = this.footerLabels();
                    float m = bi + j - 52.0F;
                    float n = bh + 28.0F;

                    for (int o = 0; o < strings.length; o++) {
                        float p = this.footW[o] > 0.0F ? this.footW[o] : 110.0F;
                        if (this.over(n, m, p, 34.0F)) {
                            this.footer(o);
                            return;
                        }

                        n += p + 10.0F;
                    }

                    float bk = this.listTop();
                    float bm = this.listBot();
                    if (!(g < bk) && !(g > bm)) {
                        List<MainMenuScreen.Row> list = this.rows();
                        float q = bh + 16.0F;
                        float r = bj - 32.0F;
                        float s = q + r - 12.0F;
                        boolean bl1 = this.shownPage == 2 && !list.isEmpty();
                        byte b = 0;
                        if (bl1) {
                            float t = 118.0F;
                            float u = 40.0F;
                            float v = q + r - t - 20.0F;
                            float w = bk + 150.0F - u - 18.0F;
                            if (this.over(v, w, t, u)) {
                                this.play(this.featured(list));
                                return;
                            }

                            bk += 180.0F;
                            if (g < bk) {
                                return;
                            }

                            b = 1;
                        }

                        if (this.shownPage == 2) {
                            int bo = this.serverCols(r);
                            float bp = 14.0F;
                            float br = (r - (bo - 1) * bp) / bo;
                            float bt = 112.0F;

                            for (int bu = b; bu < list.size(); bu++) {
                                MainMenuScreen.Row row = (MainMenuScreen.Row) list.get(bu);
                                int y = bu - b;
                                float z = q + y % bo * (br + bp);
                                float ba = bk + y / bo * (bt + bp) - this.scroll;
                                if (this.over(z, ba, br, bt)) {
                                    float bb = 74.0F;
                                    float bc = 32.0F;
                                    float bd = z + br - bb - 14.0F;
                                    float be = ba + bt - bc - 14.0F;
                                    if (this.over(bd, be, bb, bc)) {
                                        this.play(row);
                                        return;
                                    }

                                    float bf = z + br - 14.0F;
                                    float bg = ba + 14.0F;
                                    if (this.over(bf - 12.0F, bg - 12.0F, 24.0F, 24.0F)
                                            && row.ref instanceof ServerData serverData) {
                                        playClick(minecraft);
                                        if (row.key.equals(this.confirmRemove)) {
                                            this.servers.remove(serverData);
                                            this.servers.save();
                                            this.confirmRemove = null;
                                        } else {
                                            this.confirmRemove = row.key;
                                        }

                                        return;
                                    }

                                    this.confirmRemove = null;
                                    this.selected = row.key.equals(this.selected) ? null : row.key;
                                    return;
                                }
                            }

                            this.confirmRemove = null;
                        } else {
                            for (int bn = b; bn < list.size(); bn++) {
                                MainMenuScreen.Row row1 = (MainMenuScreen.Row) list.get(bn);
                                float bq = bk + (bn - b) * 68.0F - this.scroll;
                                if (this.over(q, bq, r, 62.0F)) {
                                    float bs = s - 64.0F;
                                    if (row1.playable && this.over(bs, bq + 15.0F, 64.0F, 32.0F)) {
                                        this.play(row1);
                                        return;
                                    }

                                    this.confirmRemove = null;
                                    long x = System.currentTimeMillis();
                                    if (row1.key.equals(this.lastClickKey)
                                            && x - this.lastClickAt < 350L) {
                                        this.play(row1);
                                        this.lastClickKey = null;
                                        return;
                                    }

                                    this.lastClickKey = row1.key;
                                    this.lastClickAt = x;
                                    this.selected = row1.key;
                                    return;
                                }
                            }

                            this.confirmRemove = null;
                        }
                    }
                }
            }
        }
    }

    public boolean mouseScrolled(double e, double f, double g, double d) {
        if (this.page != 0) {
            this.scrollTarget -= (float) d * 52.0F;
        }

        return true;
    }

    public boolean keyPressed(KeyEvent keyEvent) {
        int i = GLFW.key(keyEvent.key());
        if (LaunchIntro.running()) {
            LaunchIntro.skip();
            return true;
        }

        if (this.page == 0) {
            return super.keyPressed(keyEvent);
        }

        if (i == 256) {
            if (!this.query.isEmpty()) {
                this.query = "";
            } else {
                this.page = 0;
            }

            return true;
        } else if (i == 259) {
            if (!this.query.isEmpty()) {
                this.query = this.query.substring(0, this.query.length() - 1);
            }

            this.scrollTarget = 0.0F;
            return true;
        } else if (i != 257 && i != 335) {
            if (i != 264 && i != 265) {
                return true;
            }

            List<MainMenuScreen.Row> list1 = this.rows();
            if (list1.isEmpty()) {
                return true;
            }

            int j = -1;

            for (int k = 0; k < list1.size(); k++) {
                if (((MainMenuScreen.Row) list1.get(k)).key.equals(this.selected)) {
                    j = k;
                }
            }

            j = Math.max(0, Math.min(list1.size() - 1, j + (i == 264 ? 1 : -1)));
            this.selected = ((MainMenuScreen.Row) list1.get(j)).key;
            float f = j * 68.0F;
            float g = this.listBot() - this.listTop();
            if (f < this.scrollTarget) {
                this.scrollTarget = f;
            }

            if (f + 62.0F > this.scrollTarget + g) {
                this.scrollTarget = f + 62.0F - g;
            }

            return true;
        } else {
            List<MainMenuScreen.Row> list = this.rows();
            MainMenuScreen.Row row = null;

            for (MainMenuScreen.Row row1 : (Iterable<MainMenuScreen.Row>) list) {
                if (row1.key.equals(this.selected)) {
                    row = row1;
                }
            }

            if (row == null && !list.isEmpty()) {
                row = (MainMenuScreen.Row) list.get(0);
            }

            if (row != null && row.playable) {
                this.play(row);
            }

            return true;
        }
    }

    public boolean charTyped(CharacterEvent characterEvent) {
        if (this.page == 0) {
            return false;
        } else {
            String string = characterEvent.codepointAsString();
            if (!string.isEmpty()
                    && !Character.isISOControl(string.charAt(0))
                    && this.query.length() < 40) {
                String string3 = this.query;
                String string2 = String.valueOf(string);
                String string1 = String.valueOf(string3);
                this.query = string1 + string2;
                this.scrollTarget = 0.0F;
                return true;
            } else {
                return true;
            }
        }
    }

    protected void init() {
        super.init();
        TextInput.start(this);
    }

    public void removed() {
        try {
            this.pinger.removeAll();
        } catch (Throwable throwable1) {
        }

        try {
            WorldRenderEvent.register(RELEASE_WORLD);
        } catch (Throwable throwable) {
        }
    }

    private static String count(int i, String string) {
        String string3 = String.valueOf(i == 1 ? "" : "s");
        String string2 = String.valueOf(string);
        String string1 = String.valueOf(i);
        return string1 + " " + string2 + string3;
    }

    private static String ellipsize(
            Canvas canvas, String string, float f, String string1, float g) {
        if (string1 == null) {
            return "";
        }

        if (g <= 12.0F) {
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

    private static String ago(long l) {
        long m = Math.max(0L, (System.currentTimeMillis() - l) / 1000L);
        if (m < 60L) {
            return "Just now";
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
            return new SimpleDateFormat("d MMM yyyy").format(new Date(l));
        }
    }

    private static void spinner(Canvas canvas, float f, float g, int i) {
        float h = MenuRenderer.time() * 5.0F;
        canvas.arc(f, g - 34.0F, 9.0F, h, h + 4.2F, 1.8F, i);
    }

    private static void playClick(Minecraft minecraft) {
        if (UiSounds.uiOn()) {
            UiSounds.play(UiSounds.Sound.CLICK);
        } else {
            try {
                minecraft
                        .getSoundManager()
                        .play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK));
            } catch (Throwable throwable) {
            }
        }
    }

    public boolean shouldCloseOnEsc() {
        return false;
    }

    private record Row(
            String key,
            String title,
            String sub,
            String right,
            String rightSub,
            int status,
            byte[] icon,
            boolean playable,
            Object ref) {}
}
