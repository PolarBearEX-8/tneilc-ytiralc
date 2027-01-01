package dev.clarity.modules.visual;

import java.util.ArrayList;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import dev.clarity.EventStartAttack;
import dev.clarity.PerAttackEvents;
import dev.clarity.PerPacketEvents;
import dev.clarity.event.EventPacketReceive;
import dev.clarity.modules.ModuleBase;
import dev.clarity.util.ClaritySounds;
import dev.clarity.util.CustomSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class KillSounds extends ModuleBase {
    public static KillSounds INSTANCE;
    private static final long KILL_CREDIT_NANOS = 6000000000L;
    private final Random random = new Random();
    private final Map<Integer, Float> lastHealth = new HashMap<>();
    private final Map<Integer, Long> lastHit = new ConcurrentHashMap<>();

    public KillSounds() {
        super("Kill Sounds", "Visual");
        INSTANCE = this;
        PerAttackEvents.register(this::onAttack);
        PerPacketEvents.register(this::onPacket);
    }

    @Override
    public void onDisable() {
        this.lastHealth.clear();
        this.lastHit.clear();
    }

    private void onAttack(EventStartAttack eventStartAttack) {
        if (this.isEnabled()) {
            Entity entity = eventStartAttack.getTarget();
            if (entity != null) {
                this.lastHit.put(entity.getId(), System.nanoTime());
            }
        }
    }

    private boolean recentlyHit() {
        long l = System.nanoTime();

        for (long m : this.lastHit.values()) {
            if (l - m <= 6000000000L) {
                return true;
            }
        }

        return false;
    }

    private void onPacket(EventPacketReceive eventPacketReceive) {
        if (this.isEnabled() && (Boolean) this.getSetting("Mute Vanilla Sound", true)) {
            String string = ClaritySounds.soundPath(eventPacketReceive.getPacket());
            if (string != null && string.endsWith(".death")) {
                if (!(Boolean) this.getSetting("Only My Kills", true) || this.recentlyHit()) {
                    eventPacketReceive.cancel();
                }
            }
        }
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null && minecraft.player != null && minecraft.level != null) {
            long l = System.nanoTime();
            this.lastHit.values().removeIf(long2 -> l - long2 > 12000000000L);
            this.lastHealth
                    .keySet()
                    .removeIf(integer -> minecraft.level.getEntity(integer) == null);
            boolean bl = (Boolean) this.getSetting("Only My Kills", true);
            boolean bl1 = (Boolean) this.getSetting("Only Players", false);
            double d = ((Float) this.getSetting("Max Distance", 0.0F)).floatValue();

            for (Entity entity : minecraft.level.entitiesForRendering()) {
                if (entity instanceof LivingEntity livingEntity && entity != minecraft.player) {
                    float f = livingEntity.getHealth();
                    Float float1 = this.lastHealth.put(livingEntity.getId(), f);
                    if (float1 != null
                            && float1 > 0.0F
                            && f <= 0.0F
                            && (!bl1 || livingEntity instanceof Player)) {
                        if (bl) {
                            Long long1 = (Long) this.lastHit.get(livingEntity.getId());
                            if (long1 == null || l - long1 > 6000000000L) {
                                continue;
                            }
                        }

                        if (!(d > 0.5) || !(minecraft.player.distanceTo(livingEntity) > d)) {
                            this.play(minecraft);
                        }
                    }
                }
            }
        }
    }

    private void play(Minecraft minecraft) {
        String string = (String) this.getSetting("Sound", "Headshot");
        if ((Boolean) this.getSetting("Random Sound", false)
                || !CustomSounds.play(
                        string,
                        (Float) this.getSetting("Volume", 1.0F),
                        (Float) this.getSetting("Pitch", 1.0F))) {
            SoundEvent soundEvent;
            if ((Boolean) this.getSetting("Random Sound", false)) {
                ArrayList<SoundEvent> arrayList = new ArrayList<>();

                for (String string1 : ClaritySounds.KILL.keySet()) {
                    arrayList.add(ClaritySounds.kill(string1));
                }

                soundEvent = (SoundEvent) arrayList.get(this.random.nextInt(arrayList.size()));
            } else {
                soundEvent = ClaritySounds.kill((String) this.getSetting("Sound", "Headshot"));
            }

            if (soundEvent != null) {
                float f = (Float) this.getSetting("Volume", 1.0F);
                float g = (Float) this.getSetting("Pitch", 1.0F);
                minecraft.player.playSound(soundEvent, f, g);
            }
        }
    }
}
