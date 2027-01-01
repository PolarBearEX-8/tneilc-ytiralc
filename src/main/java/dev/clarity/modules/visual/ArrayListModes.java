package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import dev.clarity.config.ClarityConfig;

public final class ArrayListModes {
    private static final Map<String, Supplier<String>> RESOLVERS = new HashMap<>();

    private ArrayListModes() {}

    public static String modeOf(String string) {
        Supplier<String> supplier = RESOLVERS.get(string);
        if (supplier == null) {
            return null;
        }

        try {
            String string1 = (String) supplier.get();
            return string1 != null && !string1.isEmpty() ? string1 : null;
        } catch (Throwable throwable) {
            return null;
        }
    }

    private static void select(String string, String string1, String string2) {
        RESOLVERS.put(string, () -> str(string, string1, string2));
    }

    private static void flag(
            String string, String string1, boolean bl, String string2, String string3) {
        RESOLVERS.put(string, () -> bool(string, string1, bl) ? string2 : string3);
    }

    private static String str(String string, String string1, String string2) {
        return ClarityConfig.getSetting(string, string1) instanceof String string3
                        && !string3.isEmpty()
                ? string3
                : string2;
    }

    private static boolean bool(String string, String string1, boolean bl) {
        return ClarityConfig.getSetting(string, string1) instanceof Boolean boolean1
                ? boolean1
                : bl;
    }

    static {
        select("Kill Aura", "Aim At", "Dynamic");
        select("Auto Anchor", "Anchor Mode", "Normal");
        select("Anchor Aura", "Anchor Mode", "Normal");
        select("Chest Stealer", "Collection Mode", "Normal");
        select("Overtick", "Release Mode", "Flow");
        select("Client Spoofer", "Client", "Vanilla");
        select("No Web", "Mode", "Water");
        select("WindCharge", "Mode", "Immediate");
        select("MoveFix", "Mode", "Silent");
        select("Auto Mace", "Mode", "Kill Aura");
        select("Fly", "Mode", "Creative");
        select("NoFall", "Mode", "Normal");
        select("Fast Break", "Mode", "Normal");
        select("Animations", "Mode", "Simple");
        select("Tracers", "Style", "Lines");
        select("Hats", "Hat", "Halo");
        select("Hand Shaders", "Shader", "Radiance");
        select("Hit Particles", "Particle", "Crit");
        select("Hit Sounds", "Sound", "Attack Crit");
        select("Kill Sounds", "Sound", "Headshot");
        select("Chams", "Visible Style", "Normal");
        select("Jump Effect", "Particle", "Rings");
        select("Backbling", "Style", "Twin Katanas");
        select("Target ESP", "Mode", "Ring");
        select("Particles", "Particle", "Snowflake");
        select("Kill Effect", "Effect", "Soul");
        select("Player Model", "Model", "Outfit");
        select("Auto Ragebait", "Mode", "Auto");
        select("Criticals", "Mode", "Normal");
        select("NoSlow", "Mode", "Grim Semi");
        select("Speed", "Mode", "Normal");
        select("Scaffold", "Mode", "Andromeda");
        select("High Jump", "Mode", "Normal");
        select("Anti Knockback", "Mode", "Normal");
        select("Sprint", "Mode", "Normal");
        select("VClip", "Mode", "Distance");
        select("Spin Bot", "Mode", "Server");
        select("Auto Lunge", "Mode", "Normal");
        select("Stun Web", "Mode", "Manual");
        select("Shield Breaker", "Mode", "Normal");
        select("Sprint Reset", "Mode", "W-Tap");
        select("Hit Swap", "Mode", "Breach");
        select("Auto Trap", "Mode", "Instant");
        select("Auto Xbow", "Mode", "Rail");
        select("Anti Bot", "Mode", "Balanced");
        select("Crystal Aura", "Break Timing", "Smart");
        select("Knockback Displacement", "Direction", "Right");
        select("Sword Bot", "Skill", "Best");
        select("Cart Refill", "Mode", "Silent");
        select("Fake Player", "Movement", "Still");
        select("Fullbright", "Mode", "Gamma");
        select("Nametags", "Style", "Modern");
        select("Player ESP", "Shader", "Radiance");
        select("Storage ESP", "Style", "Shader Glow");
        select("Item ESP", "Style", "Box");
        select("Trajectories", "Style", "Glow");
        select("Armor Shaders", "Material", "Glass");
        select("Sky Shaders", "Preset", "Night");
        select("World Shaders", "Preset", "Realistic");
        select("Fog", "Style", "Classic");
        select("Low Fire", "Style", "Shader");
        select("Totem Pop", "Style", "Reform");
        select("Crystal View", "Style", "Glass");
        select("Hand View", "Style", "Grip");
        select("Move Animations", "Style", "Natural");
        select("Inspect", "Animation", "Auto");
        select("Freelook", "Perspective", "Third Person");
        select("Drugs", "Drug", "Shrooms");
        select("Fake Surroundings", "Base", "Bastion Stash");
        select("China Hat", "Style", "Gradient");
        select("Player Trails", "Style", "Shade");
        select("Weapon Models", "Model", "Karambit");
        select("Totem Dolls", "Skin", "Last Kill");
        select("Boat Skins", "Skin", "Sleigh");
        select("Cars", "Style", "V12");
        select("Stream Proof", "Mode", "Overlay");
        select("Custom Rotations", "Preset", "Human");
        flag("Aim Assist", "Silent Rotations", false, "Silent", "Normal");
        flag("Auto Armour", "Silent", false, "Silent", "Normal");
        flag("Inventory Cleaner", "Silent", false, "Silent", "Normal");
        flag("Silent Totem", "Bypass", true, "Bypass", "Normal");
        flag("Inventory Walk", "Grim", false, "Grim", "Normal");
    }
}
