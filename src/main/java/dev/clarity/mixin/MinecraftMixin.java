package dev.clarity.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.clarity.script.ScriptGuard;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(value = Minecraft.class, priority = 2000)
public abstract class MinecraftMixin {
    @WrapMethod(method = "tick")
    private void clarity$guardTick(Operation operation) {
        try {
            operation.call(new Object[0]);
        } catch (Throwable throwable) {
            if (!ScriptGuard.caught((Minecraft) (Object) this, throwable, true)) {
                throw throwable;
            }
        }
    }

    @WrapMethod(method = "runTick")
    private void clarity$guardFrame(boolean bl, Operation operation) {
        try {
            operation.call(new Object[] {bl});
        } catch (Throwable throwable) {
            if (!ScriptGuard.caught((Minecraft) (Object) this, throwable, false)) {
                throw throwable;
            }
        }

        ScriptGuard.after((Minecraft) (Object) this);
    }
}
