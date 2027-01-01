package dev.clarity.modules.movement;

import java.nio.charset.StandardCharsets;
import java.util.List;
import dev.clarity.modules.ModuleBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.phys.Vec3;

public class BoatSpeedModule extends ModuleBase {
    private int cycleTimer = 0;
    private boolean inProx = false;

    public BoatSpeedModule() {
        super("BoatSpeed", "Movement");
    }

    @Override
    public void onEnable() {
        this.cycleTimer = 0;
        this.inProx = false;
    }

    @Override
    public void onDisable() {
        this.cycleTimer = 0;
        this.inProx = false;
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.level != null) {
            LocalPlayer localPlayer = minecraft.player;
            if (!(localPlayer.getVehicle() instanceof AbstractBoat)) {
                float f = (Float) this.getSetting("Scan Range", 8.0F);
                int i = Math.max(1, (Integer) this.getSetting("Cycle Length", 3));
                int j = Math.max(1, Math.min(i - 1, (Integer) this.getSetting("Approach Ticks", 2)));
                double d = (Double) this.getSetting("Delta Budget", 1.09);
                AbstractBoat abstractBoat = findNearest(minecraft, localPlayer, f);
                this.inProx = abstractBoat != null;
                if (!this.inProx) {
                    this.cycleTimer = 0;
                } else {
                    if (this.cycleTimer < j) {
                        float g = localPlayer.getYRot();
                        double e = Math.toRadians(g);
                        double h = -Math.sin(e) * d;
                        double k = Math.cos(e) * d;
                        Vec3 vec3 = localPlayer.getDeltaMovement();
                        localPlayer.setDeltaMovement(vec3.x + h, vec3.y, vec3.z + k);
                    }

                    this.cycleTimer = (this.cycleTimer + 1) % i;
                }
            }
        }
    }

    private static AbstractBoat findNearest(Minecraft minecraft, LocalPlayer localPlayer, float f) {
        List<AbstractBoat> list =
                minecraft.level.getEntitiesOfClass(
                        AbstractBoat.class, localPlayer.getBoundingBox().inflate(f));
        if (list.isEmpty()) {
            return null;
        }

        Vec3 vec3 = localPlayer.position();
        AbstractBoat abstractBoat = null;
        double d = Double.MAX_VALUE;

        for (AbstractBoat abstractBoat1 : (Iterable<AbstractBoat>) list) {
            double e = abstractBoat1.distanceToSqr(vec3.x, vec3.y, vec3.z);
            if (e < d) {
                d = e;
                abstractBoat = abstractBoat1;
            }
        }

        return abstractBoat;
    }
}
