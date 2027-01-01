package dev.clarity.modules.combat;

import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.world.item.enchantment.Enchantment;
import it.unimi.dsi.fastutil.objects.Object2IntMap.Entry;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ThreadLocalRandom;
import dev.clarity.EventStartAttack;
import dev.clarity.PerAttackEvents;
import dev.clarity.PerFrameEvents;
import dev.clarity.compat.Nums;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.movement.MoveFix;
import dev.clarity.modules.utility.Targets;
import dev.clarity.util.RotationGcd;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.Rot;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

public class KnockbackDisplacement extends ModuleBase {
    private static Field yRotLastField;
    private static Field xRotLastField;
    private static Field missTimeField;
    private static boolean fieldsResolved;
    private boolean flicking;
    private long startMs;
    private float offset;
    private float appliedOffset;

    public KnockbackDisplacement() {
        super("Knockback Displacement", "Combat");
        PerAttackEvents.register(this::onAttack);
        PerFrameEvents.register(this::onFrame);
    }

    @Override
    public void onDisable() {
        this.flicking = false;
        this.endNormal(Minecraft.getInstance().player);
    }

    private void onAttack(EventStartAttack eventStartAttack) {
        if (this.isEnabled() && !eventStartAttack.isCancelled()) {
            Minecraft minecraft = Minecraft.getInstance();
            LocalPlayer localPlayer = minecraft.player;
            Entity entity = eventStartAttack.getTarget();
            if (localPlayer != null && entity != null && minecraft.getConnection() != null) {
                if (entity instanceof LivingEntity livingEntity
                        && Targets.isTargetAllowed(livingEntity, localPlayer)) {
                    resolveFields();
                    if (missTime(minecraft) <= 0) {
                        if (!(Boolean) this.getSetting("Only KB Weapons", false)
                                || hasKnockback(localPlayer.getMainHandItem())) {
                            if (!(Boolean) this.getSetting("Only Sprint Hit", false)
                                    || isSprintHit(localPlayer)) {
                                int i = (Integer) this.getSetting("Chance", 100);
                                if (i > 0) {
                                    if (i >= 100 || ThreadLocalRandom.current().nextInt(100) < i) {
                                        float f = this.pickOffset(minecraft);
                                        if (f != 0.0F) {
                                            float g = localPlayer.getYRot();
                                            float h =
                                                    Nums.clamp(
                                                            localPlayer.getXRot(), -90.0F, 90.0F);
                                            float j =
                                                    RotationGcd.snapYaw(
                                                            readFloat(
                                                                    yRotLastField, localPlayer, g),
                                                            g + f);
                                            float k =
                                                    RotationGcd.snapPitch(
                                                            readFloat(
                                                                    xRotLastField, localPlayer, h),
                                                            h);

                                            try {
                                                minecraft
                                                        .getConnection()
                                                        .send(
                                                                new Rot(
                                                                        j,
                                                                        k,
                                                                        localPlayer.onGround(),
                                                                        localPlayer
                                                                                .horizontalCollision));
                                            } catch (Throwable throwable) {
                                                return;
                                            }

                                            writeFloat(yRotLastField, localPlayer, j);
                                            writeFloat(xRotLastField, localPlayer, k);
                                            this.offset = f;
                                            this.startMs = System.currentTimeMillis();
                                            this.flicking = true;
                                            this.apply(localPlayer);
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private void onFrame() {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (localPlayer == null) {
            this.flicking = false;
            this.appliedOffset = 0.0F;
        } else if (!this.isEnabled()) {
            this.flicking = false;
            this.endNormal(localPlayer);
        } else {
            this.apply(localPlayer);
        }
    }

    private void apply(LocalPlayer localPlayer) {
        if (this.flicking || this.appliedOffset != 0.0F) {
            float f = this.flicking ? this.currentOffset() : 0.0F;
            if ("Normal".equals(this.getSetting("Rotate", "Silent"))) {
                float g = f - this.appliedOffset;
                if (g != 0.0F) {
                    localPlayer.setYRot(localPlayer.getYRot() + g);
                    localPlayer.yRotO += g;
                    this.appliedOffset = f;
                }
            } else {
                if (this.appliedOffset != 0.0F) {
                    this.endNormal(localPlayer);
                }

                if (f != 0.0F) {
                    AimAssist.setSilentRotation(
                            localPlayer.getYRot() + f,
                            Nums.clamp(localPlayer.getXRot(), -90.0F, 90.0F));
                }
            }
        }
    }

    private void endNormal(LocalPlayer localPlayer) {
        if (this.appliedOffset != 0.0F && localPlayer != null) {
            localPlayer.setYRot(localPlayer.getYRot() - this.appliedOffset);
            localPlayer.yRotO = localPlayer.yRotO - this.appliedOffset;
        }

        this.appliedOffset = 0.0F;
    }

    private float currentOffset() {
        long l = System.currentTimeMillis() - this.startMs;
        long m = Math.max(0, (Integer) this.getSetting("Hold", 120));
        long n = Math.max(0, (Integer) this.getSetting("Return", 90));
        if (l < m) {
            return this.offset;
        } else if (l < m + n) {
            float f = (float) (l - m) / (float) n;
            return this.offset * (1.0F - ease(f));
        } else {
            this.flicking = false;
            return 0.0F;
        }
    }

    private static float ease(float f) {
        f = Nums.clamp(f, 0.0F, 1.0F);
        return f * f * (3.0F - 2.0F * f);
    }

    private float pickOffset(Minecraft minecraft) {
        float f = ((Integer) this.getSetting("Angle", 90)).intValue();

        return switch ((String) this.getSetting("Direction", "Right")) {
            case "Left" -> -f;
            case "Behind" ->
                    180.0F;
            case "Random" -> {
                switch (ThreadLocalRandom.current().nextInt(3)) {
                    case 0:
                        yield f;
                    case 1:
                        yield -f;
                    default:
                        yield 180.0F;
                }
            }
            case "Movement" ->
                    movementOffset(minecraft);
            default -> f;
        };
    }

    private static float movementOffset(Minecraft minecraft) {
        boolean bl = minecraft.options.keyUp.isDown();
        boolean bl1 = minecraft.options.keyDown.isDown();
        boolean bl2 = minecraft.options.keyLeft.isDown();
        boolean bl3 = minecraft.options.keyRight.isDown();
        float f = bl == bl1 ? 0.0F : (bl ? 1.0F : -1.0F);
        float g = bl2 == bl3 ? 0.0F : (bl2 ? 1.0F : -1.0F);
        if (f == 0.0F && g == 0.0F) {
            return 180.0F;
        }

        float h = Mth.wrapDegrees((float) Math.toDegrees(MoveFix.getDirection(0.0F, f, g)));
        return h == 0.0F ? 180.0F : h;
    }

    private static boolean hasKnockback(ItemStack itemStack) {
        if (itemStack != null && !itemStack.isEmpty()) {
            ItemEnchantments itemEnchantments =
                    (ItemEnchantments)
                            itemStack.getOrDefault(
                                    DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);

            for (var entry : itemEnchantments.entrySet()) {
                if (((Holder) entry.getKey()).is(Enchantments.KNOCKBACK)
                        && entry.getIntValue() > 0) {
                    return true;
                }
            }

            return false;
        } else {
            return false;
        }
    }

    private static boolean isSprintHit(LocalPlayer localPlayer) {
        return localPlayer.isSprinting() && localPlayer.getAttackStrengthScale(0.5F) > 0.9F;
    }

    private static void resolveFields() {
        if (!fieldsResolved) {
            fieldsResolved = true;
            yRotLastField = field(LocalPlayer.class, "yRotLast");
            xRotLastField = field(LocalPlayer.class, "xRotLast");
            missTimeField = field(Minecraft.class, "missTime");
        }
    }

    private static Field field(Class class_, String string) {
        try {
            Field field = class_.getDeclaredField(string);
            field.setAccessible(true);
            return field;
        } catch (Throwable throwable) {
            return null;
        }
    }

    private static int missTime(Minecraft minecraft) {
        try {
            return missTimeField == null ? 0 : missTimeField.getInt(minecraft);
        } catch (Throwable throwable) {
            return 0;
        }
    }

    private static float readFloat(Field field, Object object, float f) {
        try {
            return field == null ? f : field.getFloat(object);
        } catch (Throwable throwable) {
            return f;
        }
    }

    private static void writeFloat(Field field, Object object, float f) {
        try {
            if (field != null) {
                field.setFloat(object, f);
            }
        } catch (Throwable throwable) {
        }
    }
}
