package dev.clarity.util;

import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import dev.clarity.clickgui.ConfigStore;
import dev.clarity.clickgui.GuiData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

public final class UiSounds {
    private static final Map<UiSounds.Sound, Long> LAST = new EnumMap<>(UiSounds.Sound.class);
    private static volatile long lastToggleAt;
    private static ConfigStore store;
    private static boolean inClick;
    private static boolean playedInClick;
    private static final Map<String, SoundEvent> EVENTS = new HashMap<>();

    private UiSounds() {}

    private static ConfigStore store() {
        if (store == null) {
            store = new ConfigStore(GuiData.get());
        }

        return store;
    }

    private static Object gui(String string) {
        try {
            return store().gui(string);
        } catch (Throwable throwable) {
            return null;
        }
    }

    private static boolean flag(String string, boolean bl) {
        Object object = gui(string);
        if (object instanceof Boolean boolean1) {
            return boolean1;
        } else {
            return object != null ? "true".equalsIgnoreCase(String.valueOf(object)) : bl;
        }
    }

    private static float num(String string, float f) {
        Object object = gui(string);
        if (object instanceof Number number) {
            return number.floatValue();
        } else {
            try {
                return object == null ? f : Float.parseFloat(String.valueOf(object));
            } catch (NumberFormatException numberFormatException) {
                return f;
            }
        }
    }

    public static boolean uiOn() {
        return flag("UI Sounds", true);
    }

    public static boolean socialOn() {
        return flag("Social Sounds", true);
    }

    public static boolean sliderTicks() {
        return flag("Slider Ticks", true);
    }

    public static boolean chatSounds() {
        return flag("Chat Message Sound", false);
    }

    private static String pack() {
        Object object = gui("Sound Pack");
        String string = object == null ? "Crisp" : String.valueOf(object);
        return !"Natural".equals(string) && !"Warm".equals(string) ? "Crisp" : string;
    }

    private static SoundEvent vanilla(UiSounds.Sound sound) {
        SoundEvent soundEvent = (SoundEvent) SoundEvents.UI_BUTTON_CLICK.value();

        return switch (sound) {
            case CLICK, TICK, TAB, TOGGLE_ON, TOGGLE_OFF, ERROR, CHAT -> soundEvent;
            case OPEN -> (SoundEvent) SoundEvents.UI_TOAST_IN.value();
            case CLOSE -> (SoundEvent) SoundEvents.UI_TOAST_OUT.value();
            case POP -> SoundEvents.ITEM_PICKUP;
            case SUCCESS, ACCEPTED, MENTION -> SoundEvents.EXPERIENCE_ORB_PICKUP;
            case CHIME_UP, CHIME_DOWN -> (SoundEvent) SoundEvents.NOTE_BLOCK_BELL.value();
            case REQUEST -> (SoundEvent) SoundEvents.NOTE_BLOCK_CHIME.value();
            case ONLINE, MESSAGE -> (SoundEvent) SoundEvents.NOTE_BLOCK_HARP.value();
        };
    }

    private static float vanillaPitch(UiSounds.Sound sound) {
        return switch (sound) {
            case TICK -> 1.25F;
            case TAB -> 1.08F;
            case TOGGLE_ON -> 1.12F;
            case TOGGLE_OFF -> 0.9F;
            default -> 1.0F;
            case POP -> 1.14F;
            case ERROR -> 0.86F;
            case CHIME_UP -> 1.1F;
            case CHIME_DOWN -> 0.9F;
            case ACCEPTED -> 1.04F;
            case ONLINE -> 1.08F;
            case MENTION -> 1.12F;
            case CHAT -> 1.2F;
        };
    }

    public static SoundEvent notification(String string) {
        if (string == null) {
            return null;
        }

        return switch (string) {
            case "Chime Up" ->
                    (SoundEvent) SoundEvents.NOTE_BLOCK_BELL.value();
            case "Chime Down" ->
                    (SoundEvent) SoundEvents.NOTE_BLOCK_HARP.value();
            case "Pop" ->
                    SoundEvents.ITEM_PICKUP;
            case "Toggle On", "Toggle Off" ->
                    (SoundEvent) SoundEvents.UI_BUTTON_CLICK.value();
            case "Success" ->
                    SoundEvents.EXPERIENCE_ORB_PICKUP;
            case "Error" ->
                    (SoundEvent) SoundEvents.NOTE_BLOCK_BASS.value();
            default -> null;
        };
    }

    private static SoundEvent event(UiSounds.Sound sound) {
        if ("Natural".equals(pack())) {
            return vanilla(sound);
        }

        String string = sound.id;
        if ("Crisp".equals(pack())) {
            String string4;
            if (string.startsWith("social.")) {
                String string2 = String.valueOf(string.substring("social.".length()));
                string4 = "socialc." + string2;
            } else {
                String string3 = String.valueOf(string.substring("ui.".length()));
                string4 = "uic." + string3;
            }

            string = string4;
        }

        String string1 = string;
        synchronized (EVENTS) {
            return EVENTS.computeIfAbsent(string1, ClaritySounds::raw);
        }
    }

    public static void play(UiSounds.Sound sound) {
        play(sound, 1.0F);
    }

    public static void play(UiSounds.Sound sound, float f) {
        if (sound != null) {
            if (sound.social ? socialOn() : uiOn()) {
                long l = System.currentTimeMillis();
                synchronized (LAST) {
                    Long long1 = (Long) LAST.get(sound);
                    if (long1 != null && l - long1 < sound.minGapMs) {
                        if (inClick) {
                            playedInClick = true;
                        }

                        return;
                    }

                    LAST.put(sound, l);
                }

                if (inClick) {
                    playedInClick = true;
                }

                if (sound == UiSounds.Sound.TOGGLE_ON || sound == UiSounds.Sound.TOGGLE_OFF) {
                    lastToggleAt = l;
                }

                float h =
                        Math.max(
                                0.0F,
                                Math.min(
                                        1.0F,
                                        sound.social
                                                ? num("Social Volume", 0.8F)
                                                : num("UI Volume", 0.55F)));
                if (!(h <= 0.001F)) {
                    float i = f;
                    if ("Natural".equals(pack())) {
                        i *= vanillaPitch(sound);
                    } else if (sound == UiSounds.Sound.CLICK
                            || sound == UiSounds.Sound.TICK
                            || sound == UiSounds.Sound.TAB) {
                        i *= 0.97F + ThreadLocalRandom.current().nextFloat() * 0.06F;
                    }

                    float g = Math.max(0.5F, Math.min(2.0F, i));
                    Minecraft minecraft = Minecraft.getInstance();
                    if (minecraft != null) {
                        Runnable runnable =
                                () -> {
                                    try {
                                        SoundEvent soundEvent = event(sound);
                                        if (soundEvent != null) {
                                            minecraft
                                                    .getSoundManager()
                                                    .play(
                                                            SimpleSoundInstance.forUI(
                                                                    Holder.direct(soundEvent),
                                                                    g,
                                                                    h));
                                        }
                                    } catch (Throwable throwable) {
                                    }
                                };
                        minecraft.execute(runnable);
                    }
                }
            }
        }
    }

    public static void tick(float f) {
        if (!sliderTicks()) {
            if (inClick) {
                playedInClick = true;
            }
        } else {
            play(UiSounds.Sound.TICK, 0.85F + 0.2F * Math.max(0.0F, Math.min(1.0F, f)));
        }
    }

    public static void toggle(boolean bl) {
        play(bl ? UiSounds.Sound.TOGGLE_ON : UiSounds.Sound.TOGGLE_OFF);
    }

    public static boolean toggledRecently() {
        return System.currentTimeMillis() - lastToggleAt < 180L;
    }

    public static void beginClick() {
        inClick = true;
        playedInClick = false;
    }

    public static void endClick(boolean bl) {
        boolean bl1 = playedInClick;
        inClick = false;
        playedInClick = false;
        if (!bl1 && !bl) {
            play(UiSounds.Sound.CLICK);
        }
    }

    public enum Sound {
        CLICK("ui.click", false, 25L),
        TICK("ui.tick", false, 32L),
        TAB("ui.tab", false, 40L),
        TOGGLE_ON("ui.toggle_on", false, 40L),
        TOGGLE_OFF("ui.toggle_off", false, 40L),
        OPEN("ui.open", false, 150L),
        CLOSE("ui.close", false, 150L),
        POP("ui.pop", false, 60L),
        ERROR("ui.error", false, 200L),
        SUCCESS("ui.success", false, 200L),
        CHIME_UP("ui.chime_up", false, 60L),
        CHIME_DOWN("ui.chime_down", false, 60L),
        REQUEST("social.request", true, 400L),
        ACCEPTED("social.accepted", true, 400L),
        ONLINE("social.online", true, 300L),
        MESSAGE("social.message", true, 250L),
        MENTION("social.mention", true, 300L),
        CHAT("social.chat", true, 120L);

        final String id;
        final boolean social;
        final long minGapMs;

        Sound(String string1, boolean bl, long l) {
            this.id = string1;
            this.social = bl;
            this.minGapMs = l;
        }

        private static UiSounds.Sound[] $values() {
            return new UiSounds.Sound[] {
                CLICK,
                TICK,
                TAB,
                TOGGLE_ON,
                TOGGLE_OFF,
                OPEN,
                CLOSE,
                POP,
                ERROR,
                SUCCESS,
                CHIME_UP,
                CHIME_DOWN,
                REQUEST,
                ACCEPTED,
                ONLINE,
                MESSAGE,
                MENTION,
                CHAT
            };
        }

    }
}
