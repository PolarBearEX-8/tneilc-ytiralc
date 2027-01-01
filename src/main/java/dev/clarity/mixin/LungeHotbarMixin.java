package dev.clarity.mixin;

import dev.clarity.modules.combat.AutoLunge;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(Minecraft.class)
public class LungeHotbarMixin {
    @Redirect(
            method = "handleKeybinds",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/entity/player/Inventory;setSelectedSlot(I)V"),
            require = 0)
    private void clarity$lungeHotbarKey(Inventory inventory, int i) {
        if (!AutoLunge.wantsHotbarKey(i)) {
            inventory.setSelectedSlot(i);
        }
    }
}
