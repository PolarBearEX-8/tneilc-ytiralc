package dev.clarity.render;

import java.nio.charset.StandardCharsets;
import java.util.List;
import dev.clarity.modules.visual.ShulkerBoxView;
import dev.clarity.util.ShulkerBoxTooltip;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public final class ClientShulkerBoxTooltip implements ClientTooltipComponent {
    private static final int COLS = 9;
    private static final int SLOT = 20;
    private static final int PAD = 2;
    private static final Identifier SLOT_BG = Identifier.withDefaultNamespace("container/bundle/slot_background");
    private final List<ItemStack> items;
    private final boolean showEmpty;

    public ClientShulkerBoxTooltip(ShulkerBoxTooltip shulkerBoxTooltip) {
        this.items = shulkerBoxTooltip.items();
        this.showEmpty = ShulkerBoxView.showEmptySlots();
    }

    private int rows() {
        if (this.showEmpty) {
            return 3;
        }

        int i = -1;

        for (int j = 0; j < this.items.size(); j++) {
            if (!((ItemStack) this.items.get(j)).isEmpty()) {
                i = j;
            }
        }

        return i < 0 ? 1 : Math.min(3, i / 9 + 1);
    }

    public int getWidth(Font font) {
        return 180;
    }

    public int getHeight(Font font) {
        return this.rows() * 20;
    }

    public void extractImage(
            Font font, int i, int j, int q, int r, GuiGraphicsExtractor guiGraphicsExtractor) {
        int k = this.rows();

        for (int l = 0; l < k; l++) {
            for (int m = 0; m < 9; m++) {
                int n = i + m * 20;
                int o = j + l * 20;
                guiGraphicsExtractor.blitSprite(GuiPipeline.TEXTURED, SLOT_BG, n, o, 20, 20);
                int p = l * 9 + m;
                if (p < this.items.size()) {
                    ItemStack itemStack = (ItemStack) this.items.get(p);
                    if (!itemStack.isEmpty()) {
                        guiGraphicsExtractor.item(itemStack, n + 2, o + 2, p);
                        guiGraphicsExtractor.itemDecorations(font, itemStack, n + 2, o + 2);
                    }
                }
            }
        }
    }
}
