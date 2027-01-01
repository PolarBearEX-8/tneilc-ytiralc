package dev.clarity.modules.combat.combohelpers;

import java.nio.charset.StandardCharsets;
import dev.clarity.EventStartAttack;
import dev.clarity.friends.Friends;
import dev.clarity.modules.movement.MoveFix;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.phys.EntityHitResult;

public abstract class ComboMode {
    protected static final Minecraft mc = Minecraft.getInstance();
    protected int attackTick = -1;

    public void onEnable() {
        this.attackTick = -1;
    }

    public void onDisable() {
        this.attackTick = -1;
    }

    public void onAttack(EventStartAttack eventStartAttack) {
        if (mc.player != null && mc.level != null) {
            if (mc.gui.screen() == null) {
                if (this.validateAttack(eventStartAttack)) {
                    if (ComboHelper.instance == null
                            || !(Boolean) ComboHelper.instance.getSetting("Only Sword", false)
                            || this.isSword()) {
                        if (mc.hitResult != null) {
                            if (mc.hitResult instanceof EntityHitResult entityHitResult) {
                                if (entityHitResult.getEntity()
                                        instanceof LivingEntity livingEntity) {
                                    if (this.isEntityAllowed(livingEntity)) {
                                        this.attackTick = mc.player.tickCount;
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    public void onMovement(MoveFix.EventMovementInput eventMovementInput) {
        if (mc.player != null && mc.level != null) {
            if (mc.gui.screen() == null) {
                if (!mc.player.isDeadOrDying()) {
                    if (this.attackTick != -1) {
                        this.applyMovement(eventMovementInput);
                    }
                }
            }
        }
    }

    protected boolean validateAttack(EventStartAttack eventStartAttack) {
        return true;
    }

    protected abstract void applyMovement(MoveFix.EventMovementInput eventMovementInput);

    protected boolean isEntityAllowed(LivingEntity livingEntity) {
        if (livingEntity == null) {
            return false;
        } else {
            return Friends.isProtected(livingEntity)
                    ? false
                    : livingEntity.isAlive()
                            && !livingEntity.isRemoved()
                            && !livingEntity.isDeadOrDying();
        }
    }

    private boolean isSword() {
        if (mc.player == null) {
            return false;
        } else {
            ItemStack itemStack = mc.player.getMainHandItem();
            if (itemStack.isEmpty()) {
                return false;
            } else {
                return itemStack.getItem() instanceof TridentItem
                        ? true
                        : itemStack.is(ItemTags.SWORDS);
            }
        }
    }
}
