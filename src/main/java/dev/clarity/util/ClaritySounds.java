package dev.clarity.util;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public final class ClaritySounds {
    public static final Map<String, String> HIT = new LinkedHashMap<>();
    public static final Map<String, String> KILL = new LinkedHashMap<>();
    private static final Map<String, SoundEvent> CACHE = new HashMap<>();

    private ClaritySounds() {}

    private static SoundEvent event(String string) {
        return CACHE.computeIfAbsent(
                string,
                string1 ->
                        SoundEvent.createVariableRangeEvent(
                                Identifier.fromNamespaceAndPath("clarity", string1)));
    }

    public static SoundEvent raw(String string) {
        return string == null ? null : event(string);
    }

    public static SoundEvent hit(String string) {
        String string1 = string == null ? null : (String) HIT.get(string);
        SoundEvent soundEvent;
        if (string1 == null) {
            soundEvent = null;
        } else {
            String string2 = String.valueOf(string1);
            soundEvent = event("hit." + string2);
        }

        return soundEvent;
    }

    public static SoundEvent kill(String string) {
        String string1 = string == null ? null : (String) KILL.get(string);
        SoundEvent soundEvent;
        if (string1 == null) {
            soundEvent = null;
        } else {
            String string2 = String.valueOf(string1);
            soundEvent = event("kill." + string2);
        }

        return soundEvent;
    }

    public static String soundPath(Packet packet) {
        try {
            SoundEvent soundEvent = null;
            if (packet instanceof ClientboundSoundPacket clientboundSoundPacket) {
                soundEvent = (SoundEvent) clientboundSoundPacket.getSound().value();
            } else if (packet
                    instanceof ClientboundSoundEntityPacket clientboundSoundEntityPacket) {
                soundEvent = (SoundEvent) clientboundSoundEntityPacket.getSound().value();
            }

            if (soundEvent == null) {
                return null;
            }

            Identifier identifier = BuiltInRegistries.SOUND_EVENT.getKey(soundEvent);
            return identifier == null ? null : identifier.getPath();
        } catch (Throwable throwable) {
            return null;
        }
    }

    static {
        HIT.put("Anime", "anime");
        HIT.put("Blade Ball", "bladeball");
        HIT.put("Chink", "chink");
        HIT.put("Click", "click");
        HIT.put("Copper Bell", "copperbell");
        HIT.put("Crystal", "crystal");
        HIT.put("Glass 1", "glass1");
        HIT.put("Glass 2", "glass2");
        HIT.put("Metal Bat", "metalbat");
        HIT.put("Neverlose", "neverlose");
        HIT.put("Punch", "punch");
        HIT.put("Slice", "slice");
        HIT.put("Tap", "tap");
        HIT.put("Water", "water");
        KILL.put("Critical Hit", "criticalhit");
        KILL.put("Dead", "dead");
        KILL.put("Gong", "gong");
        KILL.put("Headshot", "headshot");
        KILL.put("Kill Pop", "killpop");
        KILL.put("Phase Out", "phaseout");
        KILL.put("Re:Zero", "rezero");
        KILL.put("Roblox", "roblox");
        KILL.put("Shatter", "shatter");
        KILL.put("Super Smash Bros", "supersmashbros");
        KILL.put("TF2 Killstreak", "tf2killstreak");
        KILL.put("Undertale", "undertale");
        KILL.put("Valorant", "valorant");
    }
}
