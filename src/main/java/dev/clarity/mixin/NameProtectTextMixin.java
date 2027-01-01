package dev.clarity.mixin;

import dev.clarity.modules.utility.NameProtect;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSink;
import net.minecraft.util.StringDecomposer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(StringDecomposer.class)
public abstract class NameProtectTextMixin {
    @ModifyVariable(
            method =
                    "iterateFormatted(Ljava/lang/String;ILnet/minecraft/network/chat/Style;Lnet/minecraft/network/chat/Style;Lnet/minecraft/util/FormattedCharSink;)Z",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0,
            require = 0)
    private static String cl$nameProtectText(
            String string,
            String string1,
            int i,
            Style style,
            Style style1,
            FormattedCharSink formattedCharSink) {
        try {
            return NameProtect.maybeReplace(string, formattedCharSink);
        } catch (Throwable throwable) {
            return string;
        }
    }
}
