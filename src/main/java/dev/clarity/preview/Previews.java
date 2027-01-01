package dev.clarity.preview;

import java.nio.charset.StandardCharsets;
import dev.clarity.config.ClarityConfig;
import dev.clarity.modules.visual.HitSounds;
import dev.clarity.util.ClaritySounds;
import dev.clarity.util.CustomSounds;
import dev.clarity.util.UiSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;

public final class Previews {
    private Previews() {}

    public static String playSound(String string, String string1, String string2) {
        if (string == null) {
            return "No module";
        }

        if (string2 == null) {
            Object object = ClarityConfig.getSetting(string, string1 == null ? "Sound" : string1);
            string2 = object == null ? defaultFor(string, string1) : String.valueOf(object);
        }

        if (string2 != null && !string2.isEmpty() && !"None".equals(string2)) {
            float h = num(string, "Volume", "Notifications".equals(string) ? 0.8F : 1.0F);
            float f = num(string, "Pitch", 1.0F);
            if ("Second Sound".equals(string1)) {
                h *= 0.6F;
            }

            if (CustomSounds.isCustom(string2)) {
                return CustomSounds.play(string2, Math.max(0.05F, h), f) ? null : "Couldn't read that file";
            }

            SoundEvent soundEvent =
                    switch (string) {
                        case "Kill Sounds" ->
                                ClaritySounds.kill(string2);
                        case "Notifications" -> {
                            SoundEvent soundEvent1 = uiSound(string2);
                            yield soundEvent1 != null
                                    ? soundEvent1
                                    : HitSounds.resolveSound(string2);
                        }
                        default -> HitSounds.resolveSound(string2);
                    };
            if (soundEvent == null) {
                return "Unknown sound";
            }

            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft == null) {
                return "Minecraft isn't ready yet";
            }

            SoundEvent soundEvent2 = soundEvent;
            float i = Math.max(0.05F, Math.min(2.0F, h));
            float g = Math.max(0.5F, Math.min(2.0F, f));
            minecraft.execute(
                    () -> {
                        try {
                            minecraft
                                    .getSoundManager()
                                    .play(
                                            SimpleSoundInstance.forUI(
                                                    Holder.direct(soundEvent2), g, i));
                        } catch (Throwable throwable) {
                        }
                    });
            return null;
        } else {
            return "No sound selected";
        }
    }

    private static String defaultFor(String string, String string1) {
        return switch (string) {
            case "Kill Sounds" ->
                    "Headshot";
            case "Hit Sounds" ->
                    "Second Sound".equals(string1) ? "None" : "Attack Crit";
            case "Notifications" ->
                    "Disabled Sound".equals(string1) ? "Chime Down" : "Chime Up";
            default -> null;
        };
    }

    private static float num(String string, String string1, float f) {
        return ClarityConfig.getSetting(string, string1) instanceof Number number
                ? number.floatValue()
                : f;
    }

    private static SoundEvent uiSound(String string) {
        return UiSounds.notification(string);
    }
}
