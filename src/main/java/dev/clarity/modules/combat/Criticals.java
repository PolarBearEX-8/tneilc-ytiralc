package dev.clarity.modules.combat;

import java.nio.charset.StandardCharsets;
import dev.clarity.EventStartAttack;
import dev.clarity.PerAttackEvents;
import dev.clarity.PerMovementEvents;
import dev.clarity.compat.Swings;
import dev.clarity.friends.Friends;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.movement.MoveFix;
import dev.clarity.util.AccessorCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Pos;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket.Action;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;

public class Criticals extends ModuleBase {
    private static final String NORMAL = "Normal";
    private static final String STOP_SPRINT = "Stop Sprint";
    private static final String GRIM = "Grim";
    private static volatile Criticals instance;
    private final GrimCrit grim;
    private boolean suppressSprint = false;
    private LivingEntity pendingTarget = null;
    private boolean justAttacked = false;

    public Criticals() {
        super("Criticals", "Combat");
        PerAttackEvents.register(this::onAttack);
        PerMovementEvents.register(this::onMovement);
        this.grim = new GrimCrit(this);
        instance = this;
    }

    boolean isGrim() {
        return "Grim".equals(this.getSetting("Mode", "Normal"));
    }

    static boolean isArmed() {
        Criticals criticals = instance;
        return criticals != null && criticals.isEnabled() && criticals.grim.isArmed();
    }

    static boolean dropsSprint() {
        Criticals criticals = instance;
        return criticals != null
                && criticals.isEnabled()
                && criticals.isGrim()
                && !criticals.grim.yields();
    }

    static void prepare() {
        Criticals criticals = instance;
        if (criticals != null && criticals.isEnabled() && criticals.isGrim()) {
            criticals.grim.prepare();
        }
    }

    static boolean delaysHit() {
        Criticals criticals = instance;
        return criticals != null && criticals.isEnabled() && criticals.grim.delays();
    }

    @Override
    public void onEnable() {
        this.suppressSprint = false;
        this.pendingTarget = null;
        this.justAttacked = false;
    }

    @Override
    public void onDisable() {
        this.suppressSprint = false;
        this.pendingTarget = null;
        this.justAttacked = false;
        this.grim.release();
    }

    @Override
    public void onTick() {
        this.justAttacked = false;
        if (this.pendingTarget != null) {
            Minecraft minecraft = Minecraft.getInstance();
            LivingEntity livingEntity = this.pendingTarget;
            if (!this.isGrim()
                    || minecraft.player == null
                    || !livingEntity.isAlive()
                    || !charged(minecraft.player)
                    || !this.grim.delays()) {
                this.pendingTarget = null;
                LocalPlayer localPlayer = minecraft.player;
                if (localPlayer != null
                        && minecraft.level != null
                        && minecraft.gameMode != null
                        && minecraft.gui.screen() == null) {
                    if (livingEntity.isAlive() && !livingEntity.isRemoved()) {
                        if (minecraft.hitResult instanceof EntityHitResult entityHitResult
                                && entityHitResult.getEntity() == livingEntity) {
                            if (!this.isGrim() || charged(localPlayer)) {
                                minecraft.gameMode.attack(localPlayer, livingEntity);
                                Swings.attack(localPlayer);
                                this.justAttacked = true;
                            }
                        }
                    }
                }
            }
        }
    }

    private void onMovement(MoveFix.EventMovementInput eventMovementInput) {
        if (this.suppressSprint) {
            this.suppressSprint = false;
            if (this.isEnabled()) {
                eventMovementInput.sprint = false;
            }
        }
    }

    private void onAttack(EventStartAttack eventStartAttack) {
        if (this.isEnabled()) {
            Minecraft minecraft = Minecraft.getInstance();
            LocalPlayer localPlayer = minecraft.player;
            if (localPlayer != null && minecraft.level != null && minecraft.gui.screen() == null) {
                if (this.justAttacked) {
                    eventStartAttack.cancel();
                } else if (this.pendingTarget != null) {
                    eventStartAttack.cancel();
                } else if (eventStartAttack.getTarget() instanceof LivingEntity livingEntity
                        && livingEntity.isAlive()) {
                    if (!Friends.isProtected(livingEntity)) {
                        if (canCritHere(localPlayer)) {
                            String string = (String) this.getSetting("Mode", "Normal");
                            if ("Grim".equals(string)) {
                                if (charged(localPlayer) && this.grim.delays()) {
                                    eventStartAttack.cancel();
                                    this.pendingTarget = livingEntity;
                                }
                            } else {
                                if ("Stop Sprint".equals(string)) {
                                    this.stopSprintMode(
                                            localPlayer, eventStartAttack, livingEntity);
                                } else {
                                    this.normalMode(localPlayer);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private void stopSprintMode(
            LocalPlayer localPlayer, EventStartAttack eventStartAttack, LivingEntity livingEntity) {
        if (!localPlayer.onGround() && !(localPlayer.fallDistance <= 0.0)) {
            if (localPlayer.isSprinting()) {
                eventStartAttack.cancel();
                this.pendingTarget = livingEntity;
                localPlayer.setSprinting(false);
                this.suppressSprint = true;
            }
        }
    }

    private void normalMode(LocalPlayer localPlayer) {
        this.dropSprint(localPlayer);
        if (localPlayer.onGround()) {
            double d = localPlayer.getX();
            double e = localPlayer.getY();
            double f = localPlayer.getZ();
            boolean bl = localPlayer.horizontalCollision;
            localPlayer.connection.send(new Pos(d, e + 0.0625, f, false, bl));
            localPlayer.connection.send(new Pos(d, e, f, false, bl));
        }
    }

    private void dropSprint(LocalPlayer localPlayer) {
        if (localPlayer.isSprinting()) {
            localPlayer.setSprinting(false);
            this.suppressSprint = true;
            localPlayer.connection.send(
                    new ServerboundPlayerCommandPacket(localPlayer, Action.STOP_SPRINTING));
            AccessorCompat.setWasSprinting(localPlayer, false);
        }
    }

    private static boolean charged(LocalPlayer localPlayer) {
        return localPlayer.getAttackStrengthScale(0.5F) > 0.9F;
    }

    static boolean canCritHere(LocalPlayer localPlayer) {
        if (localPlayer.getAbilities().flying
                || localPlayer.isFallFlying()
                || localPlayer.isPassenger()) {
            return false;
        } else {
            return localPlayer.isInWater() || localPlayer.isInLava() || localPlayer.onClimbable()
                    ? false
                    : !localPlayer.hasEffect(MobEffects.BLINDNESS);
        }
    }
}
