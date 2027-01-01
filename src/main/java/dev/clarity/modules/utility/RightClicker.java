package dev.clarity.modules.utility;

import java.nio.charset.StandardCharsets;
import java.util.Random;
import dev.clarity.modules.ModuleBase;
import dev.clarity.util.AccessorCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class RightClicker extends ModuleBase {
    private final Random random = new Random();
    private long lastTickNanos = 0L;
    private long budgetNanos = 0L;
    private long intervalNanos = 0L;
    private boolean wasActive = false;

    public RightClicker() {
        super("Right Clicker", "utility");
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null) {
            boolean bl = minecraft.options.keyUse.isDown();
            if (!bl) {
                this.wasActive = false;
                this.budgetNanos = 0L;
                this.lastTickNanos = 0L;
            } else if (!this.itemAllowed(minecraft)) {
                this.wasActive = false;
                this.budgetNanos = 0L;
                this.lastTickNanos = 0L;
            } else {
                long l = System.nanoTime();
                if (!this.wasActive) {
                    this.wasActive = true;
                    this.lastTickNanos = l;
                    this.budgetNanos = 0L;
                    this.intervalNanos = this.randomIntervalNanos();
                } else {
                    long m = l - this.lastTickNanos;
                    this.lastTickNanos = l;
                    if (m > 200000000L) {
                        m = 50000000L;
                    }

                    for (this.budgetNanos += m;
                            this.budgetNanos >= this.intervalNanos;
                            this.intervalNanos = this.randomIntervalNanos()) {
                        this.injectClick(minecraft);
                        this.budgetNanos = this.budgetNanos - this.intervalNanos;
                    }
                }
            }
        }
    }

    private void injectClick(Minecraft minecraft) {
        AccessorCompat.addClick(minecraft.options.keyUse);
    }

    private boolean itemAllowed(Minecraft minecraft) {
        boolean bl = (Boolean) this.getSetting("All", false);
        boolean bl1 = (Boolean) this.getSetting("Blocks", true);
        boolean bl2 = (Boolean) this.getSetting("Experience Bottles", true);
        if (bl) {
            return true;
        } else {
            ItemStack itemStack = minecraft.player.getMainHandItem();
            if (itemStack.isEmpty()) {
                return false;
            } else {
                return bl1 && itemStack.getItem() instanceof BlockItem
                        ? true
                        : bl2 && itemStack.is(Items.EXPERIENCE_BOTTLE);
            }
        }
    }

    private long randomIntervalNanos() {
        int i = (Integer) this.getSetting("CPS Low", 15);
        int j = (Integer) this.getSetting("CPS High", 18);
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
}
