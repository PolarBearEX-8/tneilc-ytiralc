package dev.clarity.modules.bots;

import dev.clarity.modules.movement.MoveFix;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import dev.clarity.PerFrameEvents;
import dev.clarity.PerMovementEvents;
import dev.clarity.bots.Body;
import dev.clarity.bots.ClientBody;
import dev.clarity.bots.Echo;
import dev.clarity.bots.HumanBody;
import dev.clarity.bots.Skill;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.ModuleRegistry;
import dev.clarity.modules.combat.AntiBot;
import dev.clarity.modules.utility.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public abstract class BotModule extends ModuleBase {
    private static final List<BotModule> ALL = new ArrayList<>();
    private static final Set<String> KEEP = Set.of("Anti Bot", "Reach", "Piercing");
    private static final Set<String> REST =
            Set.of(
                    "Silent Totem",
                    "Hover Totem",
                    "MLG",
                    "Clutch",
                    "Right Clicker",
                    "Auto Armour",
                    "Inventory Cleaner",
                    "Overtick",
                    "Cart Refill",
                    "Chest Stealer",
                    "Auto Tool",
                    "Auto Web",
                    "No Web",
                    "Auto Mend",
                    "Fast Place",
                    "Snap Tap",
                    "Crystal Optimizer",
                    "Sprint",
                    "Parkour",
                    "Spin Bot");
    private static boolean alone;
    protected final ClientBody body = new ClientBody();
    private final HumanBody human = new HumanBody(this.body);

    protected BotModule(String string) {
        super(string, "Bots");
        if (ALL.isEmpty()) {
            Echo.start();
        }

        ALL.add(this);
        PerFrameEvents.register(this.body::frame);
        PerMovementEvents.register(
                eventMovementInput -> {
                    if (this.isEnabled()) {
                        this.body.input(eventMovementInput);
                    }
                });
    }

    public static boolean fighting() {
        for (BotModule botModule : (Iterable<BotModule>) ALL) {
            if (botModule.isEnabled() && botModule.body.target != null) {
                return true;
            }
        }

        return false;
    }

    private static void share() {
        boolean bl = fighting();
        if (bl != alone) {
            alone = bl;

            for (ModuleBase moduleBase : ModuleRegistry.all()) {
                boolean bl1 =
                        "Combat".equalsIgnoreCase(moduleBase.getCategory())
                                && !KEEP.contains(moduleBase.getName());
                if (bl1 || REST.contains(moduleBase.getName())) {
                    moduleBase.setPaused(bl);
                }
            }
        }
    }

    protected abstract void reset();

    protected abstract void fight(Body body);

    private Skill skill() {
        String string = (String) this.getSetting("Skill", "Best");
        return !"Custom".equals(string)
                ? Skill.of(string)
                : new Skill(
                        Math.round(((Integer) this.getSetting("Reaction Time", 0)).intValue() / 50.0F),
                        ((Integer) this.getSetting("Aim Speed", 90)).intValue(),
                        (Double) this.getSetting("Aim Error", 0.5),
                        Math.round(((Integer) this.getSetting("Late Hits", 0)).intValue() / 50.0F),
                        ((Integer) this.getSetting("Mistakes", 0)).intValue() / 100.0);
    }

    @Override
    public void onEnable() {
        for (ModuleBase moduleBase : ModuleRegistry.all()) {
            if (moduleBase != this && moduleBase instanceof BotModule && moduleBase.isEnabled()) {
                moduleBase.setEnabled(false);
            }
        }

        this.body.target = null;
        this.reset();
    }

    @Override
    public void onDisable() {
        this.body.stop();
        this.body.target = null;
        share();
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        this.body.begin();
        if (minecraft.player == null
                || minecraft.level == null
                || minecraft.gameMode == null
                || minecraft.player.isDeadOrDying()) {
            this.body.stop();
            this.body.target = null;
            share();
        } else if (minecraft.gui.screen() != null) {
            this.body.stop();
        } else {
            LivingEntity livingEntity = this.find(minecraft);
            if (livingEntity != this.body.target) {
                this.body.target = livingEntity;
                this.reset();
            }

            share();
            if (livingEntity == null) {
                this.body.stop();
            } else {
                this.human.skill(this.skill()).begin();
                this.fight(this.human);
            }
        }
    }

    private LivingEntity find(Minecraft minecraft) {
        double d = ((Integer) this.getSetting("Range", 32)).intValue();
        double e = d * d;
        LivingEntity livingEntity = this.body.target;
        if (livingEntity != null
                && livingEntity.isAlive()
                && !livingEntity.isRemoved()
                && livingEntity.distanceToSqr(minecraft.player) < e
                && Targets.isTargetAllowed(livingEntity, minecraft.player)) {
            return livingEntity;
        }

        LivingEntity livingEntity1 = null;

        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof LivingEntity livingEntity2
                    && entity != minecraft.player
                    && livingEntity2.isAlive()
                    && !AntiBot.isBot(livingEntity2)
                    && Targets.isTargetAllowed(livingEntity2, minecraft.player)) {
                double f = livingEntity2.distanceToSqr(minecraft.player);
                if (f < e) {
                    e = f;
                    livingEntity1 = livingEntity2;
                }
            }
        }

        return livingEntity1;
    }
}
