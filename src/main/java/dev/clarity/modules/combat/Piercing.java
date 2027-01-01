package dev.clarity.modules.combat;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.utility.Targets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class Piercing extends ModuleBase {
    private static Piercing instance;
    private static final double DEFAULT_ATTACK_RANGE = 3.0;

    public Piercing() {
        super("Piercing", "Combat");
        instance = this;
    }

    public static Piercing getInstance() {
        return instance;
    }

    public void onHandleInput(Minecraft minecraft) {
        if (minecraft.player != null && minecraft.level != null) {
            if (minecraft.hitResult != null) {
                Piercing.Trace trace = this.buildTrace(minecraft);
                boolean bl = minecraft.options.keyAttack.isDown();
                if (bl) {
                    Piercing.TargetHit targetHit = this.findTargetHit(minecraft, trace);
                    if (targetHit != null) {
                        this.setCrosshairTarget(minecraft, targetHit);
                    }
                } else {
                    boolean bl1 = (Boolean) this.getSetting("Interact", false);
                    if (bl1
                            && minecraft.options.keyUse.isDown()
                            && this.getHoldingBlockHand(minecraft) != null) {
                        BlockHitResult blockHitResult = this.raycastBlock(minecraft);
                        if (blockHitResult.getType() == Type.BLOCK) {
                            minecraft.hitResult = blockHitResult;
                            return;
                        }
                    }

                    this.restoreBlockHit(minecraft, trace);
                }
            }
        }
    }

    public LivingEntity findPiercingTarget(Minecraft minecraft) {
        if (minecraft.player != null && minecraft.level != null) {
            Piercing.TargetHit targetHit =
                    this.findTargetHit(minecraft, this.buildTrace(minecraft));
            return targetHit != null ? targetHit.target() : null;
        } else {
            return null;
        }
    }

    private Piercing.Trace buildTrace(Minecraft minecraft) {
        LocalPlayer localPlayer = minecraft.player;
        float f = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        Vec3 vec3 = localPlayer.getEyePosition(f);
        double d = this.getMaxRange(minecraft);
        Vec3 vec31 = vec3.add(localPlayer.getViewVector(f).scale(d));
        return new Piercing.Trace(localPlayer, vec3, vec31);
    }

    private double getMaxRange(Minecraft minecraft) {
        LocalPlayer localPlayer = minecraft.player;
        double d = this.getAttackRange(localPlayer);
        return Math.max(d, localPlayer.blockInteractionRange());
    }

    private double getAttackRange(Player player) {
        try {
            return player.entityInteractionRange();
        } catch (Throwable throwable) {
            return 3.0;
        }
    }

    private double getEntityRangeSq(Minecraft minecraft, Piercing.Trace trace) {
        double d = this.getAttackRange(minecraft.player);
        double e = d * d;
        boolean bl = (Boolean) this.getSetting("Blocks", true);
        if (bl) {
            return e;
        }

        BlockHitResult blockHitResult = this.clipBlocks(minecraft, trace);
        if (blockHitResult.getType() == Type.MISS) {
            return e;
        }

        double f = trace.start().distanceToSqr(blockHitResult.getLocation());
        return Math.min(f, e);
    }

    private Piercing.TargetHit findTargetHit(Minecraft minecraft, Piercing.Trace trace) {
        double d = this.getEntityRangeSq(minecraft, trace);
        List<Piercing.TargetHit> list = this.collectTargets(minecraft, trace, d);
        return list.isEmpty() ? null : this.selectBest(list);
    }

    private List<Piercing.TargetHit> collectTargets(Minecraft minecraft, Piercing.Trace trace, double d) {
        ArrayList<Piercing.TargetHit> arrayList = new ArrayList<>();
        int i = this.buildTypeMask();
        AABB aABB =
                minecraft
                        .player
                        .getBoundingBox()
                        .expandTowards(trace.end().subtract(trace.start()))
                        .inflate(1.0, 1.0, 1.0);

        for (Entity entity :
                minecraft.level.getEntities(minecraft.player, aABB, EntitySelector.CAN_BE_PICKED)) {
            if (entity instanceof LivingEntity livingEntity
                    && Targets.isTypeAllowed(livingEntity, i)
                    && Targets.isTargetAllowed(livingEntity, minecraft.player)) {
                AABB aABB1 = entity.getBoundingBox().inflate(entity.getPickRadius());
                Optional<Vec3> optional = aABB1.clip(trace.start(), trace.end());
                if (!optional.isEmpty()) {
                    Vec3 vec3 = (Vec3) optional.get();
                    double e = trace.start().distanceToSqr(vec3);
                    if (!(e > d)) {
                        arrayList.add(new Piercing.TargetHit(livingEntity, vec3));
                    }
                }
            }
        }

        return arrayList;
    }

    private Piercing.TargetHit selectBest(List<Piercing.TargetHit> list) {
        if (list.size() == 1) {
            return (Piercing.TargetHit) list.get(0);
        }

        String string = (String) this.getSetting("Sort Targets By", "Hurt Time");
        if ("Health".equals(string)) {
            list.sort(Comparator.comparingDouble(targetHit -> targetHit.target().getHealth()));
        } else {
            list.sort(Comparator.comparingInt(targetHit -> targetHit.target().hurtTime));
        }

        return (Piercing.TargetHit) list.get(0);
    }

    private int buildTypeMask() {
        int b = 0;
        if ((Boolean) this.getSetting("Players", true)) {
            b |= 1;
        }

        if ((Boolean) this.getSetting("Hostile Mobs", false)) {
            b |= 2;
        }

        if ((Boolean) this.getSetting("Passive Mobs", false)) {
            b |= 4;
        }

        if (b == 0) {
            b = 1;
        }

        return b;
    }

    private BlockHitResult clipBlocks(Minecraft minecraft, Piercing.Trace trace) {
        return minecraft.level.clip(
                new ClipContext(
                        trace.start(), trace.end(), Block.OUTLINE, Fluid.NONE, minecraft.player));
    }

    private BlockHitResult raycastBlock(Minecraft minecraft) {
        Vec3 vec3 = minecraft.player.getEyePosition();
        double d = Math.toRadians(minecraft.player.getYRot() * -1.0);
        double e = Math.toRadians(minecraft.player.getXRot() * -1.0);
        Vec3 vec31 = new Vec3(Math.sin(d) * Math.cos(e), Math.sin(e), Math.cos(d) * Math.cos(e));
        double f = minecraft.player.blockInteractionRange();
        Vec3 vec32 = vec3.add(vec31.scale(f));
        return this.clipBlocks(minecraft, new Piercing.Trace(minecraft.player, vec3, vec32));
    }

    private void setCrosshairTarget(Minecraft minecraft, Piercing.TargetHit targetHit) {
        minecraft.hitResult = new EntityHitResult(targetHit.target(), targetHit.location());
        minecraft.crosshairPickEntity = targetHit.target();
    }

    private void restoreBlockHit(Minecraft minecraft, Piercing.Trace trace) {
        if (minecraft.hitResult instanceof EntityHitResult entityHitResult) {
            if (!(entityHitResult.getEntity() instanceof LivingEntity livingEntity
                    && Targets.isTargetAllowed(livingEntity, minecraft.player))) {
                BlockHitResult blockHitResult = this.clipBlocks(minecraft, trace);
                double d =
                        minecraft.player.blockInteractionRange()
                                * minecraft.player.blockInteractionRange();
                if (blockHitResult.getType() != Type.MISS
                        && blockHitResult.getLocation().distanceToSqr(trace.start()) <= d) {
                    minecraft.hitResult = blockHitResult;
                }

                minecraft.crosshairPickEntity = null;
            }
        }
    }

    private InteractionHand getHoldingBlockHand(Minecraft minecraft) {
        ItemStack itemStack = minecraft.player.getMainHandItem();
        if (itemStack.getItem() instanceof BlockItem) {
            return InteractionHand.MAIN_HAND;
        }

        ItemStack itemStack1 = minecraft.player.getOffhandItem();
        return itemStack1.getItem() instanceof BlockItem ? InteractionHand.OFF_HAND : null;
    }

    private record TargetHit(LivingEntity target, Vec3 location) {}

    private record Trace(Player player, Vec3 start, Vec3 end) {}
}
