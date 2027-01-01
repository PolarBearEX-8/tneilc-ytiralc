package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.compat.Nums;
import dev.clarity.modules.ModuleBase;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

public class Freelook extends ModuleBase {
    public static Freelook INSTANCE;
    public static float yaw;
    public static float pitch;
    private static CameraType previous;
    private static boolean on;

    public Freelook() {
        super("Freelook", "Visual");
        INSTANCE = this;
    }

    public static boolean isActive() {
        return on && INSTANCE != null && INSTANCE.isEnabled();
    }

    @Override
    public void onEnable() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            on = false;
        } else {
            yaw = minecraft.player.getYRot();
            pitch = minecraft.player.getXRot();
            previous = minecraft.options.getCameraType();
            String string = (String) this.getSetting("Perspective", "Third Person");

            CameraType cameraType =
                    switch (string) {
                        case "First Person" ->
                                CameraType.FIRST_PERSON;
                        case "Front" ->
                                CameraType.THIRD_PERSON_FRONT;
                        default -> CameraType.THIRD_PERSON_BACK;
                    };
            minecraft.options.setCameraType(cameraType);
            on = true;
        }
    }

    @Override
    public void onDisable() {
        Minecraft minecraft = Minecraft.getInstance();
        if (on && previous != null && minecraft.options != null) {
            minecraft.options.setCameraType(previous);
        }

        on = false;
        previous = null;
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (this.isEnabled() && minecraft.player == null) {
            this.setEnabled(false);
        }
    }

    public static void turn(double d, double e) {
        float f = (Float) INSTANCE.getSetting("Sensitivity", 1.0F);
        yaw = Mth.wrapDegrees(yaw + (float) (d * 0.15) * f);
        float g = (Float) INSTANCE.getSetting("Pitch Limit", 90.0F);
        pitch =
                Nums.clamp(
                        pitch
                                + (float) (e * 0.15)
                                        * f
                                        * (INSTANCE.getSetting("Invert Pitch", false) ? -1.0F : 1.0F),
                        -g,
                        g);
    }
}
