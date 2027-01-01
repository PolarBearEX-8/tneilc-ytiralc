package dev.clarity.modules.visual;

import java.util.ArrayList;
import java.nio.charset.StandardCharsets;
import java.util.List;
import dev.clarity.modules.ModuleBase;
import dev.clarity.util.UiSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;

public class Notifications extends ModuleBase {
    public static Notifications INSTANCE;
    private static final List<Notifications.Entry> ACTIVE = new ArrayList<>();
    public static final int ON_COLOR = 3921530;
    public static final int OFF_COLOR = 16733296;

    public Notifications() {
        super("Notifications", "HUD");
        INSTANCE = this;
    }

    public String style() {
        return (String) this.getSetting("Style", "Card");
    }

    public long durationMs() {
        return (long) (Math.max(0.5F, (Float) this.getSetting("Duration", 3.0F)) * 1000.0F);
    }

    public boolean showDisabled() {
        return (Boolean) this.getSetting("Show Disabled", true);
    }

    public boolean progressBar() {
        return (Boolean) this.getSetting("Progress Bar", false);
    }

    public String sound() {
        return (String) this.getSetting("Sound", "Chime");
    }

    public float soundVolume() {
        return Math.max(0.0F, Math.min(2.0F, (Float) this.getSetting("Volume", 1.0F)));
    }

    public boolean showSubtitle() {
        return (Boolean) this.getSetting("Show Subtitle", true);
    }

    public boolean cardWash() {
        return (Boolean) this.getSetting("Card Wash", true);
    }

    public int maxShown() {
        return Math.max(1, Math.min(10, Math.round((Float) this.getSetting("Max Shown", 6.0F))));
    }

    public String statusColors() {
        return (String) this.getSetting("Status Colors", "Green / Red");
    }

    public String onColor() {
        return (String) this.getSetting("On Color", "#3BD67A");
    }

    public String offColor() {
        return (String) this.getSetting("Off Color", "#FF5470");
    }

    public float minWidth() {
        return Math.max(0.0F, Math.min(400.0F, (Float) this.getSetting("Min Width", 0.0F)));
    }

    public float stackGap() {
        return Math.max(0.0F, Math.min(24.0F, (Float) this.getSetting("Stack Gap", 6.0F)));
    }

    public String animation() {
        return (String) this.getSetting("Animation", "Slide");
    }

    public float animSpeed() {
        return Math.max(0.3F, Math.min(3.0F, (Float) this.getSetting("Animation Speed", 1.0F)));
    }

    public int maxVisible() {
        return 5;
    }

    public boolean showEnabled() {
        return true;
    }

    public float soundPitch() {
        return 1.0F;
    }

    public String position() {
        return (String) this.getSetting("Position", "Bottom Right");
    }

    public int offsetX() {
        return (Integer) this.getSetting("X Offset", 12);
    }

    public int offsetY() {
        return (Integer) this.getSetting("Y Offset", 12);
    }

    @Override
    public void onDisable() {
        synchronized (ACTIVE) {
            ACTIVE.clear();
        }
    }

    public static void moduleToggled(String string, boolean bl) {
        Notifications notifications = INSTANCE;
        if (notifications != null && notifications.isEnabled()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft != null && minecraft.player != null) {
                if (!bl || notifications.showEnabled()) {
                    if (bl || notifications.showDisabled()) {
                        push(string, bl ? "Enabled" : "Disabled", bl);
                    }
                }
            }
        }
    }

    public static void push(String string, String string1, boolean bl) {
        push(string, string1, bl, false);
    }

    public static void push(String string, String string1, boolean bl, boolean bl1) {
        Notifications notifications = INSTANCE;
        if (notifications != null && notifications.isEnabled()) {
            Notifications.Entry entry =
                    new Notifications.Entry(string, string1, bl, notifications.durationMs());
            if (!bl1 && !UiSounds.toggledRecently()) {
                notifications.playSound(bl);
            }

            synchronized (ACTIVE) {
                ACTIVE.removeIf(entry1 -> entry1.title.equals(string));
                ACTIVE.add(entry);

                while (ACTIVE.size() > notifications.maxVisible()) {
                    ACTIVE.remove(0);
                }
            }
        }
    }

    private void playSound(boolean bl) {
        String string =
                switch (this.sound()) {
                    case "None" ->
                            null;
                    case "Pop" ->
                            "Pop";
                    case "Toggle" ->
                            bl ? "Toggle On" : "Toggle Off";
                    case "Success" ->
                            bl ? "Success" : "Error";
                    default -> bl ? "Chime Up" : "Chime Down";
                };
        if (string != null) {
            SoundEvent soundEvent = uiSound(string);
            if (soundEvent != null) {
                float g = this.soundVolume();
                float f = this.soundPitch();
                if (!(g <= 0.0F)) {
                    Minecraft minecraft = Minecraft.getInstance();
                    if (minecraft != null) {
                        minecraft.execute(
                                () ->
                                        minecraft
                                                .getSoundManager()
                                                .play(
                                                        SimpleSoundInstance.forUI(
                                                                Holder.direct(soundEvent), f, g)));
                    }
                }
            }
        }
    }

    private static SoundEvent uiSound(String string) {
        return UiSounds.notification(string);
    }

    public static List snapshot() {
        long l = System.currentTimeMillis();
        synchronized (ACTIVE) {
            ACTIVE.removeIf(entry -> l - entry.bornMs > entry.lifeMs);
            return new ArrayList<>(ACTIVE);
        }
    }

    public static List<Notifications.Entry> previewSnapshot() {
        Notifications notifications = INSTANCE;
        int i = Math.min(3, notifications != null ? notifications.maxVisible() : 3);
        long l = System.currentTimeMillis() - 1000L;
        String[] strings = new String[] {"Kill Aura", "Reach", "Sprint"};
        ArrayList<Notifications.Entry> arrayList = new ArrayList<>(i);

        for (int j = 0; j < i; j++) {
            boolean bl = j % 2 == 0;
            arrayList.add(
                    new Notifications.Entry(strings[j], bl ? "Enabled" : "Disabled", bl, l, 3600000L));
        }

        return arrayList;
    }

    public static boolean hasActive() {
        Notifications notifications = INSTANCE;
        return notifications != null && notifications.isEnabled() ? !snapshot().isEmpty() : false;
    }

    public static final class Entry {
        public final String title;
        public final String subtitle;
        public final boolean positive;
        public final long bornMs;
        public final long lifeMs;

        Entry(String string, String string1, boolean bl, long l) {
            this(string, string1, bl, System.currentTimeMillis(), l);
        }

        Entry(String string, String string1, boolean bl, long l, long m) {
            this.title = string;
            this.subtitle = string1;
            this.positive = bl;
            this.bornMs = l;
            this.lifeMs = m;
        }
    }
}
