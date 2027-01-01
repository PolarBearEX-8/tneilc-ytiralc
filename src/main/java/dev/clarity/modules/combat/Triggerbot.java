package dev.clarity.modules.combat;

import java.nio.charset.StandardCharsets;
import java.util.Random;
import dev.clarity.EventStartAttack;
import dev.clarity.PerAttackEvents;
import dev.clarity.compat.GLFW;
import dev.clarity.compat.Swings;
import dev.clarity.friends.Friends;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.utility.SilentTotem;
import dev.clarity.modules.utility.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.HitResult.Type;

public class Triggerbot extends ModuleBase {
    private final Minecraft mc = Minecraft.getInstance();
    private final Random rng = new Random();
    private boolean waiting = false;
    private long fireAtMs = -1L;
    private static volatile int keptId = -1;
    private static volatile Triggerbot INSTANCE;

    public Triggerbot() {
        super("Triggerbot", "Combat");
        INSTANCE = this;
    }

    public static void onManualAttack(Entity entity) {
        if (entity instanceof LivingEntity && INSTANCE != null) {
            keptId = entity.getId();
        }
    }

    @Override
    public void onDisable() {
        keptId = -1;
        this.waiting = false;
        this.fireAtMs = -1L;
        if (!AimAssist.isActive()) {
            AimAssist.clearCurrentTarget();
        }
    }

    @Override
    public void onTick() {
        if (this.mc.player != null && this.mc.level != null) {
            if (!(Boolean) this.getSetting("Not in GUI", true) || this.mc.gui.screen() == null) {
                if (!(Boolean) this.getSetting("Not While Using", true) || !this.mc.player.isUsingItem()) {
                    if ((Boolean) this.getSetting("Require Mousedown", false)) {
                        boolean bl = GLFW.glfwGetMouseButton(this.mc.getWindow().handle(), 0) == 1;
                        if (!bl) {
                            this.resetWait();
                            return;
                        }
                    }

                    HitResult hitResult = this.mc.hitResult;
                    if (hitResult != null && hitResult.getType() == Type.ENTITY) {
                        Entity entity = ((EntityHitResult) hitResult).getEntity();
                        if (!(entity instanceof LivingEntity livingEntity)) {
                            this.resetWait();
                            if (!AimAssist.isActive()) {
                                AimAssist.clearCurrentTarget();
                            }
                        } else if (livingEntity == this.mc.player
                                || !livingEntity.isAlive()
                                || Friends.isProtected(livingEntity)
                                || !Targets.isTypeAllowed(livingEntity)) {
                            this.resetWait();
                            if (!AimAssist.isActive()) {
                                AimAssist.clearCurrentTarget();
                            }
                        } else if ((Boolean) this.getSetting("Keep Target", false)
                                && livingEntity.getId() != keptId) {
                            this.resetWait();
                        } else {
                            if (!AimAssist.isActive()) {
                                AimAssist.setCurrentTarget(livingEntity);
                            }

                            if ((Boolean) this.getSetting("Only Weapon", false)
                                    && !this.isWeapon(this.mc.player.getMainHandItem())) {
                                this.resetWait();
                            } else if ((Boolean) this.getSetting("Check Shielding", true)
                                    && livingEntity.isBlocking()) {
                                this.resetWait();
                            } else {
                                float f = (Float) this.getSetting("Cooldown Threshold_lo", 0.9F);
                                float g = (Float) this.getSetting("Cooldown Threshold_hi", 1.0F);
                                float h = f + this.rng.nextFloat() * Math.max(0.0F, g - f);
                                if (Criticals.isArmed()
                                        && this.mc.player.getAttackStrengthScale(0.5F) > 0.9F) {
                                    h = Math.min(h, f);
                                }

                                if (this.mc.player.getAttackStrengthScale(0.0F) < h) {
                                    Criticals.prepare();
                                    if (this.mc.player.getAttackStrengthScale(1.0F) >= g
                                            && (!(Boolean) this.getSetting("Prioritize Criticals", true)
                                                    || this.canCrit())) {
                                        KeepSprint.prepare(entity);
                                    }

                                    this.resetWait();
                                } else if ((Boolean) this.getSetting("Prioritize Criticals", true)
                                        && !this.canCrit()) {
                                    this.resetWait();
                                } else {
                                    int i = (Integer) this.getSetting("Extra Delay_lo", 0);
                                    int j = (Integer) this.getSetting("Extra Delay_hi", 0);
                                    long l = System.currentTimeMillis();
                                    if (!this.waiting) {
                                        long m =
                                                j > i
                                                        ? (long) (this.rng.nextFloat() * (j - i))
                                                                + i
                                                        : i;
                                        this.fireAtMs = l + m;
                                        this.waiting = true;
                                    }

                                    if (l >= this.fireAtMs
                                            && !SilentTotem.holdsClicks()
                                            && !Criticals.delaysHit()
                                            && !KeepSprint.delaysHit(entity)) {
                                        HitResult hitResult1 = this.mc.hitResult;
                                        if (hitResult1 != null
                                                && hitResult1.getType() == Type.ENTITY) {
                                            Entity entity1 =
                                                    ((EntityHitResult) hitResult1).getEntity();
                                            if (entity1 instanceof LivingEntity
                                                    && entity1.isAlive()
                                                    && entity1 != this.mc.player
                                                    && !Friends.isProtected(entity1)) {
                                                this.attack(entity1);
                                            }
                                        }

                                        this.waiting = false;
                                        this.fireAtMs = -1L;
                                    }
                                }
                            }
                        }
                    } else {
                        this.resetWait();
                        if (!AimAssist.isActive()) {
                            AimAssist.clearCurrentTarget();
                        }
                    }
                }
            }
        }
    }

    private boolean canCrit() {
        if (this.mc.player == null) {
            return false;
        } else if (this.mc.player.onGround() || Criticals.isArmed()) {
            return true;
        } else if (this.mc.player.isInWater() || this.mc.player.isInLava()) {
            return false;
        } else {
            return this.mc.player.isPassenger()
                    ? false
                    : this.mc.player.getDeltaMovement().y <= -0.1;
        }
    }

    private boolean isWeapon(ItemStack itemStack) {
        if (itemStack.isEmpty()) {
            return false;
        } else {
            Item item = itemStack.getItem();
            if (item instanceof TridentItem) {
                return true;
            } else {
                String string = BuiltInRegistries.ITEM.getKey(item).toString();
                if (itemStack.is(ItemTags.SWORDS)) {
                    return true;
                } else {
                    return itemStack.is(ItemTags.AXES)
                            ? true
                            : itemStack.is(ItemTags.MACE_ENCHANTABLE);
                }
            }
        }
    }

    private void attack(Entity entity) {
        if (this.mc.gameMode != null && this.mc.player != null) {
            PerAttackEvents.fire(new EventStartAttack(this.mc.player, entity));
            this.mc.gameMode.attack(this.mc.player, entity);
            Swings.attack(this.mc.player);
        }
    }

    private void resetWait() {
        this.waiting = false;
        this.fireAtMs = -1L;
    }
}
