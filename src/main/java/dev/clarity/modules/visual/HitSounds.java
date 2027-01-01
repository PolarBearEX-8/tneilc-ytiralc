package dev.clarity.modules.visual;

import java.util.ArrayList;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Random;
import dev.clarity.EventStartAttack;
import dev.clarity.PerAttackEvents;
import dev.clarity.PerPacketEvents;
import dev.clarity.event.EventPacketReceive;
import dev.clarity.modules.ModuleBase;
import dev.clarity.util.ClaritySounds;
import dev.clarity.util.CustomSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class HitSounds extends ModuleBase {
    private static final long MUTE_WINDOW_NANOS = 800000000L;
    private final Random random = new Random();
    private volatile long muteUntil = 0L;

    public HitSounds() {
        super("Hit Sounds", "Visual");
        PerAttackEvents.register(this::onAttack);
        PerPacketEvents.register(this::onPacket);
    }

    private void onPacket(EventPacketReceive eventPacketReceive) {
        if (this.isEnabled() && (Boolean) this.getSetting("Mute Vanilla Sound", true)) {
            if (System.nanoTime() <= this.muteUntil) {
                String string = ClaritySounds.soundPath(eventPacketReceive.getPacket());
                if (string != null && string.startsWith("entity.player.attack")) {
                    eventPacketReceive.cancel();
                }
            }
        }
    }

    private void onAttack(EventStartAttack eventStartAttack) {
        if (this.isEnabled()) {
            Entity entity = eventStartAttack.getTarget();
            if (entity != null) {
                if (!(Boolean) this.getSetting("Only Players", false) || entity instanceof Player) {
                    if (!(Boolean) this.getSetting("Only Crit", false) || this.isCrit(entity)) {
                        Minecraft minecraft = Minecraft.getInstance();
                        if (minecraft.player != null) {
                            String string = (String) this.getSetting("Sound", "Attack Crit");
                            if (!(Boolean) this.getSetting("Random Sound", false)
                                    && CustomSounds.isCustom(string)) {
                                float f = (Float) this.getSetting("Volume", 1.0F);
                                float h = (Float) this.getSetting("Pitch", 1.0F);
                                float j = (Float) this.getSetting("Pitch Random", 0.0F);
                                if (j > 0.0F) {
                                    h =
                                            Math.max(
                                                    0.5F,
                                                    Math.min(
                                                            2.0F,
                                                            h
                                                                    + (this.random.nextFloat()
                                                                                    - 0.5F)
                                                                            * 2.0F
                                                                            * j));
                                }

                                this.muteUntil = System.nanoTime() + 800000000L;
                                CustomSounds.play(string, f, h);
                                this.playSecond(minecraft, f, h);
                            } else {
                                SoundEvent soundEvent;
                                if ((Boolean) this.getSetting("Random Sound", false)) {
                                    ArrayList<SoundEvent> arrayList =
                                            new ArrayList<>(
                                                    List.of(
                                                            SoundEvents.PLAYER_ATTACK_CRIT,
                                                            SoundEvents.PLAYER_ATTACK_STRONG,
                                                            SoundEvents.PLAYER_ATTACK_WEAK,
                                                            SoundEvents.PLAYER_ATTACK_SWEEP));

                                    for (String string1 : ClaritySounds.HIT.keySet()) {
                                        arrayList.add(ClaritySounds.hit(string1));
                                    }

                                    soundEvent =
                                            (SoundEvent)
                                                    arrayList.get(
                                                            this.random.nextInt(arrayList.size()));
                                } else {
                                    soundEvent =
                                            resolveSound(
                                                    (String)
                                                            this.getSetting("Sound", "Attack Crit"));
                                }

                                if (soundEvent != null) {
                                    float g = (Float) this.getSetting("Volume", 1.0F);
                                    float i = (Float) this.getSetting("Pitch", 1.0F);
                                    float k = (Float) this.getSetting("Pitch Random", 0.0F);
                                    if (k > 0.0F) {
                                        i += (this.random.nextFloat() - 0.5F) * 2.0F * k;
                                        if (i < 0.5F) {
                                            i = 0.5F;
                                        }

                                        if (i > 2.0F) {
                                            i = 2.0F;
                                        }
                                    }

                                    this.muteUntil = System.nanoTime() + 800000000L;
                                    minecraft.player.playSound(soundEvent, g, i);
                                    this.playSecond(minecraft, g, i);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private void playSecond(Minecraft minecraft, float f, float g) {
        String string = (String) this.getSetting("Second Sound", "None");
        if (string != null && !"None".equals(string)) {
            if (!CustomSounds.play(string, f * 0.6F, g)) {
                SoundEvent soundEvent = resolveSound(string);
                if (soundEvent != null) {
                    minecraft.player.playSound(soundEvent, f * 0.6F, g);
                }
            }
        }
    }

    private boolean isCrit(Entity entity) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return false;
        } else {
            return !(entity instanceof LivingEntity)
                    ? false
                    : minecraft.player.fallDistance > 0.0
                            && !minecraft.player.onGround()
                            && !minecraft.player.isInWater()
                            && !minecraft.player.isPassenger();
        }
    }

    public static SoundEvent resolveSound(String string) {
        if (string == null) {
            return SoundEvents.PLAYER_ATTACK_CRIT;
        }

        SoundEvent soundEvent = ClaritySounds.hit(string);
        if (soundEvent != null) {
            return soundEvent;
        }

        switch (string) {
            case "Attack Strong":
                return SoundEvents.PLAYER_ATTACK_STRONG;
            case "Attack Weak":
                return SoundEvents.PLAYER_ATTACK_WEAK;
            case "Attack Sweep":
                return SoundEvents.PLAYER_ATTACK_SWEEP;
            case "Attack Knockback":
                return SoundEvents.PLAYER_ATTACK_KNOCKBACK;
            case "Orb Pickup":
                return SoundEvents.EXPERIENCE_ORB_PICKUP;
            case "Level Up":
                return SoundEvents.PLAYER_LEVELUP;
            case "Totem Use":
                return SoundEvents.TOTEM_USE;
            case "Anvil Land":
                return SoundEvents.ANVIL_LAND;
            case "Bell":
                return SoundEvents.BELL_BLOCK;
            case "Attack Crit":
            default:
                return SoundEvents.PLAYER_ATTACK_CRIT;
        }
    }
}
