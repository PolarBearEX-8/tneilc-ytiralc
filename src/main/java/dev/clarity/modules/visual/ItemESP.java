package dev.clarity.modules.visual;

import java.util.ArrayList;
import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import dev.clarity.WorldRenderEvent;
import dev.clarity.modules.ModuleBase;
import dev.clarity.util.ClarityRenderUtils;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class ItemESP extends ModuleBase {
    public static ItemESP INSTANCE;
    private static final double MAX_ENTRIES = 4096.0;
    private final WorldRenderEvent.Listener renderListener = this::onWorldRender;
    private boolean listenerRegistered = false;

    public ItemESP() {
        super("Item ESP", "Visual");
        INSTANCE = this;
        if (this.isEnabled()) {
            this.registerListener();
        }
    }

    @Override
    public void onEnable() {
        this.registerListener();
    }

    @Override
    public void onDisable() {
        this.unregisterListener();
    }

    private void registerListener() {
        if (!this.listenerRegistered) {
            this.listenerRegistered = true;
            WorldRenderEvent.register(this.renderListener);
        }
    }

    private void unregisterListener() {
        if (this.listenerRegistered) {
            this.listenerRegistered = false;
            WorldRenderEvent.unregister(this.renderListener);
        }
    }

    public static boolean shaderActive() {
        ItemESP itemESP = INSTANCE;
        return itemESP != null
                && itemESP.isEnabled()
                && "Shader Glow".equals(itemESP.getSetting("Style", "Box"));
    }

    public static int shaderColor() {
        ItemESP itemESP = INSTANCE;
        return itemESP == null
                ? 16765503
                : ThemeColors.resolveRgb(itemESP.getSetting("Glow Color", "#FFD23F"), 16765503, false);
    }

    public static float shaderRadius() {
        ItemESP itemESP = INSTANCE;
        return itemESP == null
                ? 10.0F
                : Math.max(2.0F, Math.min(40.0F, (Float) itemESP.getSetting("Glow Radius", 10.0F)));
    }

    public static boolean shaderInclude(Entity entity) {
        ItemESP itemESP = INSTANCE;
        if (itemESP == null) {
            return false;
        }

        double d = getMaxDistance();
        return d <= 0.5 || ClarityRenderUtils.getCameraPos().distanceTo(entity.position()) <= d;
    }

    private void onWorldRender(PoseStack poseStack, float f) {
        if (this.isEnabled()) {
            if (!shaderActive()) {
                Minecraft minecraft = Minecraft.getInstance();
                if (minecraft != null && minecraft.level != null && minecraft.player != null) {
                    boolean bl = isThroughWalls();
                    boolean bl1 = getFillEnabled();
                    boolean bl2 = getOutlineEnabled();
                    double d = getMaxDistance();
                    float g = getOutlineThickness();
                    int i = argb(getFillColor(), getFillOpacity());
                    int j = argb(getOutlineColor(), getOutlineOpacity());
                    Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                    ArrayList<ClarityRenderUtils.ESPEntry> arrayList = new ArrayList<>();
                    int k = 0;

                    for (Entity entity : minecraft.level.entitiesForRendering()) {
                        if (entity instanceof ItemEntity) {
                            if (k >= 4096.0) {
                                break;
                            }

                            Vec3 vec31 =
                                    new Vec3(
                                            entity.xOld + (entity.getX() - entity.xOld) * f,
                                            entity.yOld + (entity.getY() - entity.yOld) * f,
                                            entity.zOld + (entity.getZ() - entity.zOld) * f);
                            double e = vec3.distanceTo(vec31);
                            if (!(d > 0.5) || !(e > d)) {
                                float h = 1.0F;
                                if (isDistanceFade() && d > 0.5) {
                                    h = (float) (1.0 - e / d);
                                    if (h < 0.0F) {
                                        h = 0.0F;
                                    }

                                    if (h > 1.0F) {
                                        h = 1.0F;
                                    }
                                }

                                AABB aABB =
                                        entity.getBoundingBox()
                                                .move(
                                                        vec31.x - entity.getX(),
                                                        vec31.y - entity.getY(),
                                                        vec31.z - entity.getZ())
                                                .inflate(0.05);
                                arrayList.add(
                                        new ClarityRenderUtils.ESPEntry(aABB, scaleAlpha(j, h)));
                                k++;
                            }
                        }
                    }

                    if (!arrayList.isEmpty()) {
                        ClarityRenderUtils.drawEspBoxes(
                                poseStack, arrayList, bl1, i, bl2, bl, false, g);
                    }
                }
            }
        }
    }

    public static boolean isThroughWalls() {
        return (Boolean) INSTANCE.getSetting("Through Walls", true);
    }

    public static boolean getFillEnabled() {
        return (Boolean) INSTANCE.getSetting("Fill", false);
    }

    public static int getFillColor() {
        return resolveColor("Fill Color", -16733441, true);
    }

    public static float getFillOpacity() {
        return (Float) INSTANCE.getSetting("Fill Opacity", 0.25F);
    }

    public static boolean getOutlineEnabled() {
        return (Boolean) INSTANCE.getSetting("Outline", true);
    }

    public static int getOutlineColor() {
        return resolveColor("Outline Color", -10934, false);
    }

    public static float getOutlineOpacity() {
        return (Float) INSTANCE.getSetting("Outline Opacity", 0.85F);
    }

    public static float getOutlineThickness() {
        return (Float) INSTANCE.getSetting("Outline Thickness", 2.0F);
    }

    public static float getMaxDistance() {
        return (Float) INSTANCE.getSetting("Max Distance", 0.0F);
    }

    public static boolean isDistanceFade() {
        return (Boolean) INSTANCE.getSetting("Distance Fade", false);
    }

    private static int scaleAlpha(int i, float f) {
        int j = Math.round((i >>> 24 & 0xFF) * f);
        if (j < 0) {
            j = 0;
        } else if (j > 255) {
            j = 255;
        }

        return j << 24 | i & 16777215;
    }

    private static int resolveColor(String string, int i, boolean bl) {
        return ThemeColors.resolveArgb(INSTANCE.getSetting(string, ""), i, bl);
    }

    private static int argb(int i, float f) {
        int j = Math.round(clamp01(f) * 255.0F);
        return j << 24 | i & 16777215;
    }

    private static float clamp01(float f) {
        return f < 0.0F ? 0.0F : (f > 1.0F ? 1.0F : f);
    }
}
