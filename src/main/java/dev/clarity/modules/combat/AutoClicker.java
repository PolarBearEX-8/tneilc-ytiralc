package dev.clarity.modules.combat;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.Random;
import dev.clarity.modules.ModuleBase;
import dev.clarity.util.AccessorCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.phys.HitResult.Type;

public class AutoClicker extends ModuleBase {
    private static final Field MISS_TIME_FIELD;
    private final Random random = new Random();
    private long lastTickNanos = 0L;
    private long budgetNanos = 0L;
    private long intervalNanos = 0L;
    private boolean wasActive = false;

    public AutoClicker() {
        super("Auto Clicker", "Combat");
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null) {
            if ((Boolean) this.getSetting("Not in GUI", true) && minecraft.gui.screen() != null) {
                this.reset();
            } else {
                boolean bl = minecraft.options.keyAttack.isDown();
                if (!bl) {
                    this.reset();
                } else if ((Boolean) this.getSetting("Not While Using", true)
                        && minecraft.player.isUsingItem()) {
                    this.reset();
                } else if ((Boolean) this.getSetting("Stop On Break", true)
                        && minecraft.hitResult != null
                        && minecraft.hitResult.getType() == Type.BLOCK
                        && minecraft.gameMode != null
                        && minecraft.gameMode.isDestroying()) {
                    this.reset();
                } else {
                    if ((Boolean) this.getSetting("Only Weapon", false)) {
                        ItemStack itemStack = minecraft.player.getMainHandItem();
                        if (!this.isWeapon(itemStack)) {
                            this.reset();
                            return;
                        }
                    }

                    setMissTime(minecraft, 0);
                    long m = System.nanoTime();
                    if (!this.wasActive) {
                        this.wasActive = true;
                        this.lastTickNanos = m;
                        this.budgetNanos = 0L;
                        this.intervalNanos = this.randomIntervalNanos();
                    } else {
                        long l = m - this.lastTickNanos;
                        this.lastTickNanos = m;
                        if (l > 200000000L) {
                            l = 50000000L;
                        }

                        for (this.budgetNanos += l;
                                this.budgetNanos >= this.intervalNanos;
                                this.intervalNanos = this.randomIntervalNanos()) {
                            this.injectClick(minecraft);
                            this.budgetNanos = this.budgetNanos - this.intervalNanos;
                        }
                    }
                }
            }
        }
    }

    private void injectClick(Minecraft minecraft) {
        AccessorCompat.addClick(minecraft.options.keyAttack);
    }

    private boolean isWeapon(ItemStack itemStack) {
        if (itemStack.isEmpty()) {
            return false;
        } else if (itemStack.is(ItemTags.SWORDS)) {
            return true;
        } else {
            return itemStack.is(ItemTags.AXES) ? true : itemStack.getItem() instanceof TridentItem;
        }
    }

    private long randomIntervalNanos() {
        int i = (Integer) this.getSetting("CPS Low", 9);
        int j = (Integer) this.getSetting("CPS High", 12);
        if (i <= 0) {
            i = 1;
        }

        if (j <= 0) {
            j = 1;
        }

        if (j < i) {
            j = i;
        }

        int k = i + (j > i ? this.random.nextInt(j - i + 1) : 0);
        return 1000000000L / k;
    }

    private void reset() {
        this.wasActive = false;
        this.budgetNanos = 0L;
        this.lastTickNanos = 0L;
    }

    private static void setMissTime(Minecraft minecraft, int i) {
        if (MISS_TIME_FIELD != null) {
            try {
                MISS_TIME_FIELD.setInt(minecraft, i);
            } catch (IllegalAccessException illegalAccessException) {
            }
        }
    }

    static {
        Field field = null;

        try {
            field = Minecraft.class.getDeclaredField("missTime");
            field.setAccessible(true);
        } catch (NoSuchFieldException noSuchFieldException) {
        }

        MISS_TIME_FIELD = field;
    }
}
