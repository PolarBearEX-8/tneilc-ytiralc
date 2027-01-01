package dev.clarity.modules.combat;

import java.nio.charset.StandardCharsets;
import dev.clarity.EventStartAttack;
import dev.clarity.PerAttackEvents;
import dev.clarity.PerMovementEvents;
import dev.clarity.compat.Swings;
import dev.clarity.friends.Friends;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.movement.MoveFix;
import dev.clarity.modules.utility.SilentTotem;
import dev.clarity.util.AccessorCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

public class KeepSprint extends ModuleBase {
    private static final int PATIENCE = 4;
    private static final int RESUME = 20;
    private static volatile KeepSprint instance;
    private boolean dropping;
    private boolean struck;
    private int waited;
    private int resume;
    private LivingEntity pending;

    public KeepSprint() {
        super("Keep Sprint", "Combat");
        PerAttackEvents.register(this::onAttack);
        PerMovementEvents.register(this::onMovement);
        instance = this;
    }

    static boolean delaysHit(Entity entity) {
        KeepSprint keepSprint = instance;
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        return keepSprint != null
                && keepSprint.isEnabled()
                && localPlayer != null
                && keepSprint.waits(localPlayer, entity, 0.5F);
    }

    static void prepare(Entity entity) {
        KeepSprint keepSprint = instance;
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (keepSprint != null && keepSprint.isEnabled() && localPlayer != null) {
            keepSprint.waits(localPlayer, entity, 1.5F);
        }
    }

    public static boolean isDropping() {
        KeepSprint keepSprint = instance;
        return keepSprint != null && keepSprint.dropping && keepSprint.isEnabled();
    }

    @Override
    public void onEnable() {
        this.reset();
    }

    @Override
    public void onDisable() {
        this.reset();
    }

    @Override
    public void onTick() {
        this.struck = false;
    }

    public static void onInput(Minecraft minecraft) {
        KeepSprint keepSprint = instance;
        if (keepSprint != null && keepSprint.isEnabled() && keepSprint.pending != null) {
            keepSprint.strike(minecraft, keepSprint.pending);
        }
    }

    private void strike(Minecraft minecraft, LivingEntity livingEntity) {
        LocalPlayer localPlayer = minecraft.player;
        if (localPlayer == null
                || minecraft.level == null
                || minecraft.gameMode == null
                || minecraft.gui.screen() != null
                || localPlayer.isUsingItem()
                || !livingEntity.isAlive()
                || livingEntity.isRemoved()
                || !(minecraft.hitResult instanceof EntityHitResult entityHitResult
                        && entityHitResult.getEntity() == livingEntity)) {
            this.finish();
        } else if (!this.waits(localPlayer, livingEntity, 0.5F)) {
            if (!this.dropping || !SilentTotem.holdsClicks() && !CrystalAura.suppressAttack()) {
                this.finish();
                minecraft.gameMode.attack(localPlayer, livingEntity);
                Swings.use(localPlayer, InteractionHand.MAIN_HAND);
                this.struck = true;
            }
        }
    }

    private void onAttack(EventStartAttack eventStartAttack) {
        if (this.isEnabled() && !eventStartAttack.isCancelled() && !Criticals.dropsSprint()) {
            LocalPlayer localPlayer = Minecraft.getInstance().player;
            if (localPlayer != null
                    && eventStartAttack.getTarget() instanceof LivingEntity livingEntity
                    && livingEntity.isAlive()) {
                if (!Friends.isProtected(livingEntity)) {
                    if (this.struck) {
                        eventStartAttack.cancel();
                    } else if (this.waits(localPlayer, livingEntity, 0.5F)) {
                        eventStartAttack.cancel();
                        this.pending = livingEntity;
                    } else {
                        if (!(livingEntity instanceof Player) && localPlayer.isSprinting()) {
                            this.resume = 20;
                        }

                        this.finish();
                    }
                }
            }
        }
    }

    private void onMovement(MoveFix.EventMovementInput eventMovementInput) {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (localPlayer != null && this.isEnabled()) {
            if (Criticals.dropsSprint()) {
                this.finish();
                this.resume = 0;
            } else {
                if (this.dropping) {
                    if (++this.waited <= 4) {
                        eventMovementInput.sprint = false;
                        localPlayer.setSprinting(false);
                        return;
                    }

                    this.finish();
                }

                if (this.resume != 0) {
                    this.resume =
                            eventMovementInput.forward && !eventMovementInput.sneak
                                    ? this.resume - 1
                                    : 0;
                    if (this.resume > 0) {
                        eventMovementInput.sprint = true;
                    }
                }
            }
        }
    }

    private boolean waits(LocalPlayer localPlayer, Entity entity, float f) {
        if (!this.dropping) {
            if (!slows(localPlayer, entity, f)) {
                return false;
            }

            this.dropping = true;
            this.waited = 0;
        }

        return this.waited < 4 && sprinting(localPlayer);
    }

    private static boolean slows(LocalPlayer localPlayer, Entity entity, float f) {
        if (!(entity instanceof Player) || !sprinting(localPlayer) || Criticals.dropsSprint()) {
            return false;
        } else {
            return !localPlayer.isInWater()
                            && !localPlayer.isInLava()
                            && !localPlayer.isFallFlying()
                            && !localPlayer.isPassenger()
                    ? !localPlayer.getAbilities().flying
                            && localPlayer.getAttackStrengthScale(f) > 0.9F
                    : false;
        }
    }

    private static boolean sprinting(LocalPlayer localPlayer) {
        return localPlayer.isSprinting() || AccessorCompat.wasSprinting(localPlayer);
    }

    private void finish() {
        if (this.dropping) {
            this.resume = 20;
        }

        this.dropping = false;
        this.pending = null;
    }

    private void reset() {
        this.dropping = this.struck = false;
        this.waited = this.resume = 0;
        this.pending = null;
    }
}
