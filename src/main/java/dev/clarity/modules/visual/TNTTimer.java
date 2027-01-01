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
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class TNTTimer extends ModuleBase {
    public static TNTTimer INSTANCE;
    private final WorldRenderEvent.Listener renderListener = this::onWorldRender;
    private boolean listenerRegistered = false;

    public TNTTimer() {
        super("TNT Timer", "Visual");
        INSTANCE = this;
        if (this.isEnabled()) {
            this.registerListener();
        }
    }

    public static boolean active() {
        return INSTANCE != null && INSTANCE.isEnabled();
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

    private void onWorldRender(PoseStack poseStack, float f) {
        if (this.isEnabled()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft != null && minecraft.level != null) {
                double d = getMaxDistance();
                boolean bl = isThroughWalls();
                int i = getSafeColor();
                int j = getDangerColor();
                Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                ArrayList<ClarityRenderUtils.ESPEntry> arrayList = new ArrayList<>();

                for (Entity entity : minecraft.level.entitiesForRendering()) {
                    if (entity instanceof PrimedTnt primedTnt
                            && (!(d > 0.5) || !(vec3.distanceTo(primedTnt.position()) > d))) {
                        int k = primedTnt.getFuse();
                        float g = clamp01((k - f) / 80.0F);
                        int l = lerp(j, i, g);
                        int m = 0xFF000000 | l & 16777215;
                        AABB aABB =
                                primedTnt
                                        .getBoundingBox()
                                        .inflate(0.1)
                                        .move(
                                                (primedTnt.xOld - primedTnt.getX()) * (1.0 - f),
                                                (primedTnt.yOld - primedTnt.getY()) * (1.0 - f),
                                                (primedTnt.zOld - primedTnt.getZ()) * (1.0 - f));
                        arrayList.add(new ClarityRenderUtils.ESPEntry(aABB, m));
                    }
                }

                if (!arrayList.isEmpty()) {
                    ClarityRenderUtils.drawEspBoxes(
                            poseStack, arrayList, false, 0, true, bl, false, getOutlineThickness());
                }
            }
        }
    }

    public static double getMaxDistance() {
        return ((Float) INSTANCE.getSetting("Max Distance", 0.0F)).floatValue();
    }

    public static boolean isThroughWalls() {
        return (Boolean) INSTANCE.getSetting("Through Walls", true);
    }

    public static float getOutlineThickness() {
        return (Float) INSTANCE.getSetting("Outline Thickness", 2.0F);
    }

    public static int getSafeColor() {
        return ThemeColors.resolveArgb(INSTANCE.getSetting("Safe Color", ""), -12845218, false);
    }

    public static int getDangerColor() {
        return ThemeColors.resolveArgb(INSTANCE.getSetting("Danger Color", ""), -50373, true);
    }

    private static float clamp01(float f) {
        return f < 0.0F ? 0.0F : (f > 1.0F ? 1.0F : f);
    }

    private static int lerp(int i, int j, float f) {
        int k = i >> 16 & 0xFF;
        int l = i >> 8 & 0xFF;
        int m = i & 0xFF;
        int n = j >> 16 & 0xFF;
        int o = j >> 8 & 0xFF;
        int p = j & 0xFF;
        return Math.round(k + (n - k) * f) << 16
                | Math.round(l + (o - l) * f) << 8
                | Math.round(m + (p - m) * f);
    }
}
