package dev.clarity.modules.visual;

import net.minecraft.network.chat.Style;
import org.joml.Matrix3x2f;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import dev.clarity.modules.ModuleBase;
import dev.clarity.util.ThemeColors;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent.ChatGraphicsAccess;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import net.minecraft.client.multiplayer.chat.GuiMessage.Line;
import net.minecraft.client.multiplayer.chat.GuiMessageTag.Icon;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;

public class CustomChat extends ModuleBase {
    public static CustomChat INSTANCE;
    private static final Map<GuiMessage, String> BASE = new WeakHashMap<>();
    private static final Map<GuiMessage, Integer> COUNT = new WeakHashMap<>();
    private static String pendingBase;
    private static int pendingCount = 1;
    private static Component pendingContent;
    public static Line currentLine;
    public static float currentAlpha = 1.0F;
    private static final Map<GuiMessage, Long> TIME = new WeakHashMap<>();

    public CustomChat() {
        super("Custom Chat", "HUD");
        INSTANCE = this;
    }

    public static boolean active() {
        return INSTANCE != null && INSTANCE.isEnabled();
    }

    public static boolean customRenderer() {
        return active() && !"Vanilla".equals(INSTANCE.getSetting("Renderer", "Clarity"));
    }

    public static boolean bool(String string, boolean bl) {
        return INSTANCE == null ? bl : (Boolean) INSTANCE.getSetting(string, bl);
    }

    public static float num(String string, float f) {
        return INSTANCE == null ? f : (Float) INSTANCE.getSetting(string, f);
    }

    public static String str(String string, String string1) {
        return INSTANCE == null ? string1 : (String) INSTANCE.getSetting(string, string1);
    }

    public static int countOf(GuiMessage guiMessage) {
        return COUNT.getOrDefault(guiMessage, 1);
    }

    public static long timeOf(GuiMessage guiMessage) {
        return TIME.getOrDefault(guiMessage, 0L);
    }

    public static String formatTime(long l) {
        String string =
                switch (str("Time Format", "HH:mm")) {
                    case "HH:mm:ss" ->
                            "HH:mm:ss";
                    case "h:mm a" ->
                            "h:mm a";
                    default -> "HH:mm";
                };
        return new SimpleDateFormat(string).format(new Date(l == 0L ? 1700000000000L : l));
    }

    public static float entryProgress(float f) {
        if ("None".equals(str("Animation", "Slide"))) {
            return 1.0F;
        }

        float g = Math.max(1.0F, 8.0F / Math.max(0.2F, num("Animation Speed", 1.0F)));
        return ease(f / g);
    }

    public static float slideOffset(float f) {
        return str("Animation", "Slide").startsWith("Slide") ? -(1.0F - f) * 40.0F : 0.0F;
    }

    public static float fadeFactor(float f) {
        String string = str("Animation", "Slide");
        return !string.contains("Fade") && !"Slide".equals(string) ? 1.0F : f;
    }

    public static Component onAdd(Component component, List<GuiMessage> list, List<GuiMessage.Line> list1) {
        pendingContent = null;
        if (active() && component != null) {
            String string = component.getString();
            int i = 1;
            if ((Boolean) INSTANCE.getSetting("Anti Spam", true) && !string.isBlank()) {
                int j = Math.max(1, Math.min(50, (Integer) INSTANCE.getSetting("Spam Range", 5)));

                for (int k = 0; k < Math.min(j, list.size()); k++) {
                    GuiMessage guiMessage = (GuiMessage) list.get(k);
                    String string1 =
                            BASE.getOrDefault(guiMessage, guiMessage.content().getString());
                    if (string1.equals(string)) {
                        i = COUNT.getOrDefault(guiMessage, 1) + 1;
                        list.remove(k);
                        list1.removeIf(line -> line.parent() == guiMessage);
                        break;
                    }
                }
            }

            pendingBase = string;
            pendingCount = i;
            if (customRenderer()) {
                pendingContent = component;
                return component;
            }

            MutableComponent mutableComponent = Component.empty();
            if ((Boolean) INSTANCE.getSetting("Timestamps", false)) {
                String string4 =
                        switch ((String) INSTANCE.getSetting("Time Format", "HH:mm")) {
                            case "HH:mm:ss" ->
                                    "HH:mm:ss";
                            case "h:mm a" ->
                                    "h:mm a";
                            default -> "HH:mm";
                        };
                String string5 = new SimpleDateFormat(string4).format(new Date());
                String string2 = String.valueOf(string5);
                mutableComponent.append(
                        Component.literal("[" + string2 + "] ")
                                .withStyle(ChatFormatting.DARK_GRAY));
            }

            mutableComponent.append(component);
            if (i > 1) {
                String string3 = String.valueOf(i);
                mutableComponent.append(
                        Component.literal(" [x" + string3 + "]")
                                .withStyle(
                                        style ->
                                                style.withColor(
                                                        0xFF000000 | ThemeColors.getAccentRgb())));
            }

            pendingBase = string;
            pendingCount = i;
            pendingContent =
                    (Component)
                            (mutableComponent.getSiblings().size() == 1
                                    ? component
                                    : mutableComponent);
            return pendingContent;
        } else {
            return component;
        }
    }

    public static void afterAdd(List<GuiMessage> list) {
        if (pendingContent != null && !list.isEmpty()) {
            GuiMessage guiMessage = (GuiMessage) list.getFirst();
            if (guiMessage.content() == pendingContent
                    || !BASE.containsKey(guiMessage)
                            && guiMessage.addedTime()
                                    == Minecraft.getInstance().gui.hud.getGuiTicks()) {
                BASE.put(guiMessage, pendingBase);
                COUNT.put(guiMessage, pendingCount);
                TIME.put(guiMessage, System.currentTimeMillis());
            }

            pendingContent = null;
        }
    }

    public static int historyLimit(int i) {
        return active() && INSTANCE.getSetting("Longer History", true) ? 1000 : i;
    }

    public static ChatGraphicsAccess decorate(ChatGraphicsAccess chatGraphicsAccess) {
        return active()
                        && !customRenderer()
                        && chatGraphicsAccess != null
                        && !(chatGraphicsAccess instanceof CustomChat.Decorated)
                ? new CustomChat.Decorated(chatGraphicsAccess)
                : chatGraphicsAccess;
    }

    private static float ease(float f) {
        f = Math.max(0.0F, Math.min(1.0F, f));
        return 1.0F - (1.0F - f) * (1.0F - f) * (1.0F - f);
    }

    private static float entry() {
        Line line = currentLine;
        if (line == null) {
            return 1.0F;
        }

        String string = (String) INSTANCE.getSetting("Animation", "Slide");
        if ("None".equals(string)) {
            return 1.0F;
        }

        Minecraft minecraft = Minecraft.getInstance();
        float f =
                minecraft.gui.hud.getGuiTicks()
                        - line.addedTime()
                        + minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float g =
                Math.max(1.0F, 8.0F / Math.max(0.2F, (Float) INSTANCE.getSetting("Animation Speed", 1.0F)));
        return ease(f / g);
    }

    private static final class Decorated implements ChatGraphicsAccess {
        private final ChatGraphicsAccess d;

        Decorated(ChatGraphicsAccess chatGraphicsAccess) {
            this.d = chatGraphicsAccess;
        }

        private float slide(float f) {
            String string = (String) CustomChat.INSTANCE.getSetting("Animation", "Slide");
            return !string.startsWith("Slide") ? 0.0F : -(1.0F - f) * 40.0F;
        }

        private float fade(float f) {
            String string = (String) CustomChat.INSTANCE.getSetting("Animation", "Slide");
            return !string.contains("Fade") && !"Slide".equals(string) ? 1.0F : f;
        }

        public void updatePose(Consumer consumer) {
            this.d.updatePose(consumer);
        }

        public void fill(int i, int j, int k, int l, int m) {
            if (i != -4) {
                this.d.fill(i, j, k, l, m);
            } else {
                float f = CustomChat.entry();
                int n = Math.round(this.slide(f));
                String string = (String) CustomChat.INSTANCE.getSetting("Background", "Panel");
                int o = m >>> 24;
                if ("None".equals(string)) {
                    o = 0;
                } else {
                    float g =
                            Math.max(
                                    0.0F,
                                    Math.min(
                                            1.0F,
                                            (Float)
                                                    CustomChat.INSTANCE.getSetting(
                                                            "Background Opacity", 0.45F)));
                    o =
                            Math.round(
                                    255.0F
                                            * g
                                            * Math.max(
                                                    0.0F, Math.min(1.0F, CustomChat.currentAlpha)));
                    m = ThemeColors.getSurfaceRgb() & 16777215;
                }

                o = Math.round(o * this.fade(f));
                if (o > 0) {
                    this.d.fill(i + n, j, k + n, l, o << 24 | m & 16777215);
                }

                if ((Boolean) CustomChat.INSTANCE.getSetting("Accent Bar", false)) {
                    int p =
                            Math.round(
                                    220.0F
                                            * Math.max(
                                                    0.0F, Math.min(1.0F, CustomChat.currentAlpha))
                                            * this.fade(f));
                    if (p > 0) {
                        this.d.fill(
                                i + n,
                                j,
                                i + n + 1,
                                l,
                                p << 24 | ThemeColors.getAccentRgb() & 16777215);
                    }
                }
            }
        }

        public boolean handleMessage(int i, float f, FormattedCharSequence formattedCharSequence) {
            float g = CustomChat.entry();
            float h = this.slide(g);
            if (h == 0.0F) {
                return this.d.handleMessage(i, f * this.fade(g), formattedCharSequence);
            }

            this.d.updatePose(matrix3x2f -> matrix3x2f.translate(h, 0.0F));

            try {
                return this.d.handleMessage(i, f * this.fade(g), formattedCharSequence);
            } finally {
                this.d.updatePose(matrix3x2f -> matrix3x2f.translate(-h, 0.0F));
            }
        }

        public void handleTag(int i, int j, int k, int l, float f, GuiMessageTag guiMessageTag) {
            this.d.handleTag(i, j, k, l, f, guiMessageTag);
        }

        public void handleTagIcon(
                int i, int j, boolean bl, GuiMessageTag guiMessageTag, Icon icon) {
            this.d.handleTagIcon(i, j, bl, guiMessageTag, icon);
        }

    }
}
