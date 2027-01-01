package dev.clarity.menu;

import java.nio.charset.StandardCharsets;
import dev.clarity.Clarity;
import dev.clarity.modules.visual.MainMenu;
import dev.clarity.modules.visual.SkinChanger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.model.Model.Simple;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

final class MenuPlayer {
    private static final float MODEL_HEIGHT = 2.125F;
    private static PlayerModel wide;
    private static PlayerModel slim;
    private static Simple wideBody;
    private static Simple slimBody;
    private static Object bakedFrom;
    private static float lookX;
    private static float lookY;
    private static boolean failed;

    private MenuPlayer() {}

    static void draw(
            GuiGraphicsExtractor guiGraphicsExtractor,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k) {
        if (!failed && !(h < 8.0F)) {
            try {
                Minecraft minecraft = Minecraft.getInstance();
                EntityModelSet entityModelSet = minecraft.getEntityModels();
                if (bakedFrom != entityModelSet) {
                    wide = new PlayerModel(entityModelSet.bakeLayer(ModelLayers.PLAYER), false);
                    slim = new PlayerModel(entityModelSet.bakeLayer(ModelLayers.PLAYER_SLIM), true);
                    wideBody = new Simple(wide.root(), RenderTypes::entityTranslucent);
                    slimBody = new Simple(slim.root(), RenderTypes::entityTranslucent);
                    bakedFrom = entityModelSet;
                }

                PlayerSkin playerSkin = skin(minecraft);
                PlayerModel playerModel = playerSkin.model() == PlayerModelType.SLIM ? slim : wide;
                float l = MenuRenderer.time();
                float m = 24.0F + 14.0F * (float) Math.sin(l * 0.45F);
                boolean bl = i >= 0.0F && j >= 0.0F;
                float n = bl ? Math.clamp((i - f) / (h * 1.4F), -1.0F, 1.0F) : 0.0F;
                float o = bl ? Math.clamp((j - g - h * 0.14F) / (h * 1.4F), -1.0F, 1.0F) : 0.0F;
                float p = 1.0F - (float) Math.exp(-k * 7.0F);
                lookX = lookX + (n - lookX) * p;
                lookY = lookY + (o - lookY) * p;
                playerModel.head.yRot = -lookX * 0.75F - (float) Math.toRadians(m) * 0.45F;
                playerModel.head.xRot = lookY * 0.4F;
                float q = (float) Math.sin(l * 1.4F);
                playerModel.rightArm.zRot = 0.06F + 0.03F * q;
                playerModel.leftArm.zRot = -playerModel.rightArm.zRot;
                playerModel.rightArm.xRot = 0.04F * (float) Math.sin(l * 1.1F);
                playerModel.leftArm.xRot = -playerModel.rightArm.xRot;
                float r = MenuRenderer.designScale() / minecraft.getWindow().getGuiScale();
                float s = h * 0.42F;
                guiGraphicsExtractor.skin(
                        playerModel == slim ? slimBody : wideBody,
                        playerSkin.body().texturePath(),
                        0.97F * h * r / 2.125F,
                        -4.0F,
                        m,
                        -1.0625F,
                        Math.round((f - s) * r),
                        Math.round(g * r),
                        Math.round((f + s) * r),
                        Math.round((g + h) * r));
            } catch (Throwable throwable) {
                failed = true;
                Clarity.LOGGER.warn("[Clarity] menu player failed", throwable);
            }
        }
    }

    private static PlayerSkin skin(Minecraft minecraft) {
        String string = minecraft.getUser().getName();
        String string1 = MainMenu.skinOverride();
        PlayerSkin playerSkin = SkinChanger.byName(string1.isEmpty() ? string : string1);
        if (playerSkin == null) {
            playerSkin = DefaultPlayerSkin.get(minecraft.getUser().getProfileId());
        }

        PlayerSkin playerSkin1 = string1.isEmpty() ? SkinChanger.override(playerSkin) : null;
        return playerSkin1 != null ? playerSkin1 : playerSkin;
    }
}
