package dev.clarity.mixin;

import net.minecraft.client.gui.components.inventory.SlotGroup;
import java.util.List;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenInvoker {
    @Accessor("slotGroups")
    List<SlotGroup> clarity$slotGroups();

    @Accessor("leftPos")
    int clarity$leftPos();

    @Accessor("topPos")
    int clarity$topPos();

    @Invoker("slotClicked")
    void clarity$slotClicked(SlotWidget slotWidget, int i, int j, ContainerInput containerInput);
}
