package dev.clarity.mixin;

import dev.clarity.modules.visual.CustomScoreboard;
import dev.clarity.render.ScoreboardCover;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.scores.Objective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public class CustomScoreboardMixin {
    @Inject(method = "displayScoreboardSidebar", at = @At("HEAD"), cancellable = true)
    private void cl$customScoreboard(
            GuiGraphicsExtractor guiGraphicsExtractor,
            Objective objective,
            CallbackInfo callbackInfo) {
        boolean bl = false;

        try {
            bl = CustomScoreboard.render(guiGraphicsExtractor, objective);
        } catch (Throwable throwable1) {
        }

        if (bl) {
            try {
                if (ScoreboardCover.letVanillaDraw() && ScoreboardCover.beforeVanilla(objective)) {
                    return;
                }
            } catch (Throwable throwable) {
            }

            callbackInfo.cancel();
        }
    }

    @Inject(method = "displayScoreboardSidebar", at = @At("TAIL"), require = 0)
    private void cl$scoreboardCover(
            GuiGraphicsExtractor guiGraphicsExtractor,
            Objective objective,
            CallbackInfo callbackInfo) {
        try {
            ScoreboardCover.afterVanilla(guiGraphicsExtractor);
        } catch (Throwable throwable) {
        }
    }
}
