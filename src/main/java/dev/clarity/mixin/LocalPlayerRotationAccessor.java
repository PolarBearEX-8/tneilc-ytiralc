package dev.clarity.mixin;

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LocalPlayer.class)
public interface LocalPlayerRotationAccessor {
    @Accessor("yRotLast")
    float cl$getYRotLast();

    @Accessor("xRotLast")
    float cl$getXRotLast();

    @Accessor("yRotLast")
    void cl$setYRotLast(float f);

    @Accessor("xRotLast")
    void cl$setXRotLast(float f);
}
