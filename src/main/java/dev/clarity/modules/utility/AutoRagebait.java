package dev.clarity.modules.utility;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import dev.clarity.modules.ModuleBase;
import dev.clarity.render.worldfx.KillCredit;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class AutoRagebait extends ModuleBase {
    public static AutoRagebait INSTANCE;
    private static final String[] AUTO =
            new String[] {
                "how is it even possible to be that bad?",
                "{name} was that your best?",
                "do you even know what the attack button does?",
                "{name} you're the reason people turn off PvP",
                "that was embarrassing to watch ngl",
                "try turning your monitor on next time",
                "{name} unplug and go touch grass",
                "is your mouse plugged in?",
                "uninstall. seriously.",
                "{name} better luck next life",
                "I've seen bots with more skill than that",
                "that was free",
                "ez",
                "did you lag or are you just like that?",
                "{name} tutorial's in the main menu btw",
                "you fight like you're holding the keyboard upside down",
                "not even a challenge",
                "imagine losing that",
                "{name} I'd say good fight but it wasn't",
                "your ping is fine, the problem is you"
            };
    private final Random random = new Random();
    private final Map<Integer, Float> lastHealth = new HashMap<>();
    private Object lastLevel = null;
    private String pendingText = null;
    private int pendingTicks = 0;
    private long lastSentNanos = 0L;

    public AutoRagebait() {
        super("Auto Ragebait", "Utility");
        INSTANCE = this;
        KillCredit.init();
    }

    @Override
    public void onDisable() {
        this.lastHealth.clear();
        this.pendingText = null;
        this.pendingTicks = 0;
        this.lastLevel = null;
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null
                && minecraft.player != null
                && minecraft.level != null
                && minecraft.player.connection != null) {
            if (minecraft.level != this.lastLevel) {
                this.lastLevel = minecraft.level;
                this.lastHealth.clear();
                this.pendingText = null;
            }

            if (this.pendingText != null && --this.pendingTicks <= 0) {
                String string = this.pendingText;
                this.pendingText = null;
                minecraft.player.connection.sendChat(string);
                this.lastSentNanos = System.nanoTime();
            }

            this.lastHealth
                    .keySet()
                    .removeIf(integer -> minecraft.level.getEntity(integer) == null);
            boolean bl = (Boolean) this.getSetting("Only Players", true);

            for (Entity entity : minecraft.level.entitiesForRendering()) {
                if (entity instanceof LivingEntity livingEntity && entity != minecraft.player) {
                    float f = livingEntity.getHealth();
                    Float float1 = this.lastHealth.put(livingEntity.getId(), f);
                    if (float1 != null
                            && float1 > 0.0F
                            && f <= 0.0F
                            && (!bl || livingEntity instanceof Player)
                            && KillCredit.mine(livingEntity)) {
                        this.schedule(livingEntity);
                    }
                }
            }
        }
    }

    private void schedule(LivingEntity livingEntity) {
        if (this.pendingText == null) {
            double d = ((Float) this.getSetting("Cooldown", 3.0F)).floatValue();
            if (!(d > 0.0) || System.nanoTime() - this.lastSentNanos >= (long) (d * 1.0E9)) {
                String string = this.pick();
                if (string != null) {
                    String string1 = livingEntity.getName().getString();
                    string = string.replace("{name}", string1).trim();
                    if (!string.isEmpty() && !string.startsWith("/")) {
                        if (string.length() > 256) {
                            string = string.substring(0, 256);
                        }

                        this.pendingText = string;
                        this.pendingTicks =
                                Math.max(
                                        1,
                                        Math.round((Float) this.getSetting("Delay", 0.5F) * 20.0F));
                    }
                }
            }
        }
    }

    private String pick() {
        if ("Custom".equals(this.getSetting("Mode", "Auto"))) {
            ArrayList<String> arrayList = new ArrayList<>();

            for (int i = 1; i <= 5; i++) {
                String string1 = String.valueOf(i);
                String string = (String) this.getSetting("Message " + string1, "");
                if (string != null && !string.isBlank()) {
                    arrayList.add(string);
                }
            }

            return arrayList.isEmpty()
                    ? null
                    : (String) arrayList.get(this.random.nextInt(arrayList.size()));
        } else {
            return AUTO[this.random.nextInt(AUTO.length)];
        }
    }
}
