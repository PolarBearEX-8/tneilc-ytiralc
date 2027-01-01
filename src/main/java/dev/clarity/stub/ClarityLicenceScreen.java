package dev.clarity.stub;

import java.nio.charset.StandardCharsets;
import dev.clarity.compat.GLFW;
import dev.clarity.compat.TextInput;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class ClarityLicenceScreen extends Screen {
    private static final int PANEL = -267053025;
    private static final int BORDER = -14012094;
    private static final int FIELD_BG = -15855594;
    private static final int FIELD_BD = -14143938;
    private static final int ACCENT = -10573569;
    private static final int TXT = -2039066;
    private static final int HINT = -10457478;
    private static final int TITLE = -986379;
    private static final int SUB = -9735038;
    private static final int BTN_OFF = -13024945;
    private static final int BTN_TXT = -15986664;
    private static final int OK = -7352177;
    private static final int ERR = -2068368;
    private final Screen parent;
    private final String server;
    private final StringBuilder user = new StringBuilder();
    private final StringBuilder key = new StringBuilder();
    private int focus = 0;
    private volatile boolean activating = false;
    private volatile boolean done = false;
    private volatile String result = null;
    private volatile boolean resultOk = false;
    private int px;
    private int py;
    private int pw;
    private int ph;
    private int fx;
    private int fw;
    private int userY;
    private int keyY;
    private int btnY;
    private int resultY;
    private int fieldH = 20;
    private int btnH = 22;

    public ClarityLicenceScreen(Screen screen, String string) {
        super(Component.literal("Clarity"));
        this.parent = screen;
        this.server = string;
        LicenceStore.Creds creds = LicenceStore.load(FabricLoader.getInstance().getConfigDir());
        if (creds != null) {
            this.user.append(creds.username());
            this.key.append(creds.key());
        }

        String string1 = ClarityStub.lastDenial();
        if (string1 != null && !string1.isEmpty()) {
            this.result = string1;
            this.resultOk = false;
        }
    }

    protected void init() {
        TextInput.start(this);
        this.fw = 240;
        this.fx = this.width / 2 - this.fw / 2;
        int i = this.height / 2 - 78;
        this.userY = i + 44;
        this.keyY = this.userY + 34;
        this.btnY = this.keyY + 40;
        this.resultY = this.btnY + this.btnH + 10;
        this.px = this.fx - 18;
        this.py = i - 18;
        this.pw = this.fw + 36;
        this.ph = this.resultY + 16 - this.py;
    }

    public void extractBackground(GuiGraphicsExtractor guiGraphicsExtractor) {
        guiGraphicsExtractor.fill(0, 0, this.width, this.height, -1073083374);
    }

    public void extractRenderState(GuiGraphicsExtractor guiGraphicsExtractor) {
        if (ClarityStub.isActive() && !this.activating && !this.done) {
            this.onClose();
        } else {
            Font font = this.font;
            guiGraphicsExtractor.fill(
                    this.px, this.py, this.px + this.pw, this.py + this.ph, -14012094);
            guiGraphicsExtractor.fill(
                    this.px + 1,
                    this.py + 1,
                    this.px + this.pw - 1,
                    this.py + this.ph - 1,
                    -267053025);
            guiGraphicsExtractor.text(font, "CLARITY", this.fx, this.py + 14, -986379);
            guiGraphicsExtractor.text(font, "Enter your licence", this.fx, this.py + 14 + 9 + 3, -9735038);
            this.field(
                    guiGraphicsExtractor,
                    font,
                    this.userY,
                    "Username",
                    this.user.toString(),
                    this.focus == 0,
                    false);
            this.field(
                    guiGraphicsExtractor,
                    font,
                    this.keyY,
                    "Licence key",
                    this.key.toString(),
                    this.focus == 1,
                    true);
            boolean bl = this.done && this.resultOk;
            int i = this.activating ? -13024945 : -10573569;
            guiGraphicsExtractor.fill(
                    this.fx, this.btnY, this.fx + this.fw, this.btnY + this.btnH, i);
            String string = bl ? "Close" : (this.activating ? "Working..." : "Activate");
            int j = font.width(string);
            guiGraphicsExtractor.text(
                    font,
                    string,
                    this.fx + this.fw / 2 - j / 2,
                    this.btnY + (this.btnH - 9) / 2 + 1,
                    this.activating ? -4734772 : -15986664);
            if (this.result != null) {
                guiGraphicsExtractor.text(
                        font,
                        this.result,
                        this.fx,
                        this.resultY,
                        this.resultOk ? -7352177 : -2068368);
            }
        }
    }

    private void field(
            GuiGraphicsExtractor guiGraphicsExtractor,
            Font font,
            int i,
            String string,
            String string1,
            boolean bl,
            boolean bl1) {
        guiGraphicsExtractor.fill(
                this.fx, i, this.fx + this.fw, i + this.fieldH, bl ? -10573569 : -14143938);
        guiGraphicsExtractor.fill(
                this.fx + 1, i + 1, this.fx + this.fw - 1, i + this.fieldH - 1, -15855594);
        int j = i + (this.fieldH - 9) / 2 + 1;
        String string2 = bl1 ? "•".repeat(string1.length()) : string1;
        if (string2.isEmpty() && !bl) {
            guiGraphicsExtractor.text(font, string, this.fx + 7, j, -10457478);
        } else {
            guiGraphicsExtractor.text(font, string2, this.fx + 7, j, -2039066);
            if (bl && System.currentTimeMillis() / 500L % 2L == 0L) {
                int k = this.fx + 7 + font.width(string2);
                guiGraphicsExtractor.fill(k, i + 4, k + 1, i + this.fieldH - 4, -10573569);
            }
        }
    }

    public boolean mouseClicked(MouseButtonEvent mouseButtonEvent, boolean bl) {
        if (mouseButtonEvent.button() != 1) {
            return super.mouseClicked(mouseButtonEvent, bl);
        } else {
            int i = (int) mouseButtonEvent.x();
            int j = (int) mouseButtonEvent.y();
            if (inRect(i, j, this.fx, this.userY, this.fw, this.fieldH)) {
                this.focus = 0;
                return true;
            } else if (inRect(i, j, this.fx, this.keyY, this.fw, this.fieldH)) {
                this.focus = 1;
                return true;
            } else if (inRect(i, j, this.fx, this.btnY, this.fw, this.btnH)) {
                this.onButton();
                return true;
            } else {
                this.focus = -1;
                return true;
            }
        }
    }

    public boolean charTyped(CharacterEvent characterEvent) {
        if (this.focus >= 0 && !this.activating && !this.done) {
            int i = characterEvent.codepoint();
            if (i >= 32 && i != 127) {
                StringBuilder stringBuilder = this.focus == 0 ? this.user : this.key;
                int j = this.focus == 0 ? 64 : 160;
                if (stringBuilder.length() < j) {
                    stringBuilder.append(characterEvent.codepointAsString());
                }

                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    public boolean keyPressed(KeyEvent keyEvent) {
        int i = GLFW.key(keyEvent.key());
        if (i == 256) {
            this.onClose();
            return true;
        }

        if (this.done) {
            return super.keyPressed(keyEvent);
        }

        if (i == 257 || i == 335) {
            this.onButton();
            return true;
        }

        if (i == 258) {
            this.focus = this.focus == 0 ? 1 : 0;
            return true;
        }

        if (this.activating) {
            return true;
        }

        if (this.focus < 0) {
            return super.keyPressed(keyEvent);
        }

        StringBuilder stringBuilder = this.focus == 0 ? this.user : this.key;
        if (i == 259) {
            if (stringBuilder.length() > 0) {
                stringBuilder.deleteCharAt(stringBuilder.length() - 1);
            }

            return true;
        } else if (i == 86 && (GLFW.mods(keyEvent.modifiers()) & 2) != 0) {
            String string = Minecraft.getInstance().keyboardHandler.getClipboard();
            if (string != null) {
                int j = this.focus == 0 ? 64 : 160;

                for (int k = 0; k < string.length() && stringBuilder.length() < j; k++) {
                    char c = string.charAt(k);
                    if (c >= ' ' && c != 127) {
                        stringBuilder.append(c);
                    }
                }
            }

            return true;
        } else {
            return super.keyPressed(keyEvent);
        }
    }

    private void onButton() {
        if (this.done && this.resultOk) {
            this.onClose();
        } else if (!this.activating) {
            this.onActivate();
        }
    }

    private void onActivate() {
        String string = this.user.toString().trim();
        String string1 = this.key.toString().trim();
        if (string1.isEmpty()) {
            this.result = "Enter your licence key";
            this.resultOk = false;
        } else {
            this.activating = true;
            this.result = null;
            LicenceStore.save(
                    FabricLoader.getInstance().getConfigDir(), string, string1, this.server, false);
            ClarityStub.startStreaming(
                    string,
                    string1,
                    this.server,
                    string2 ->
                            Minecraft.getInstance()
                                    .execute(
                                            () -> {
                                                if (string2.startsWith("Clarity active")) {
                                                    this.activating = false;
                                                    this.done = true;
                                                    this.resultOk = true;
                                                    this.result = "Activated";
                                                } else if (string2.startsWith("Failed")) {
                                                    this.activating = false;
                                                    this.resultOk = false;
                                                    int i = string2.indexOf(58);
                                                    this.result =
                                                            i >= 0
                                                                    ? string2.substring(i + 1)
                                                                            .trim()
                                                                    : string2;
                                                }
                                            }));
        }
    }

    private static boolean inRect(int i, int j, int k, int l, int m, int n) {
        return i >= k && i <= k + m && j >= l && j <= l + n;
    }

    public void onClose() {
        Minecraft.getInstance().gui.setScreen(this.parent);
    }

    public boolean isPauseScreen() {
        return false;
    }
}
