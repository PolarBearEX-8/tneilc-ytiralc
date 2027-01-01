package dev.clarity.render.world;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import dev.clarity.audio.spatial.PuddleField;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class Ripples {
    public static final int MAX = 48;
    private static final ArrayDeque<Ripples.Ring> rings = new ArrayDeque<>();
    private static final Map<Integer, double[]> steps = new HashMap<>();
    private static long lastPuddleScan;

    private Ripples() {}

    public static double now() {
        return System.nanoTime() / 1.0E9 % 100000.0;
    }

    public static synchronized void add(double d, double e, double f, float g) {
        rings.addLast(new Ripples.Ring(d, e, f, now(), g));

        while (rings.size() > 48) {
            rings.removeFirst();
        }
    }

    public static synchronized void clear() {
        rings.clear();
        steps.clear();
    }

    public static synchronized int data(float[] f, float[] g) {
        double d = now();
        Iterator<Ripples.Ring> iterator = rings.iterator();

        while (iterator.hasNext()) {
            if (d - ((Ripples.Ring) iterator.next()).t > 3.4) {
                iterator.remove();
            }
        }

        Vec3 vec3 = ClarityRenderUtils.getCameraPos();
        int i = 0;

        for (Ripples.Ring ring : (Iterable<Ripples.Ring>) rings) {
            if (i >= 48) {
                break;
            }

            f[i * 4] = (float) (ring.x - vec3.x);
            f[i * 4 + 1] = (float) (ring.z - vec3.z);
            f[i * 4 + 2] = (float) (d - ring.t);
            f[i * 4 + 3] = ring.str;
            g[i] = (float) (ring.y - vec3.y);
            i++;
        }

        return i;
    }

    public static void puddleSteps(float f, float g) {
        if (!(f <= 0.01F) && !(g <= 0.05F)) {
            long l = System.nanoTime();
            if (l - lastPuddleScan >= 25000000L) {
                lastPuddleScan = l;
                Minecraft minecraft = Minecraft.getInstance();
                ClientLevel clientLevel = minecraft.level;
                if (clientLevel != null) {
                    Vec3 vec3 = ClarityRenderUtils.getCameraPos();

                    for (Entity entity : clientLevel.entitiesForRendering()) {
                        double d = entity.getX() - vec3.x;
                        double e = entity.getZ() - vec3.z;
                        if (!(d * d + e * e > 2304.0)
                                && !entity.isInWater()
                                && !entity.isPassenger()) {
                            boolean bl = entity.onGround();
                            double[] h;
                            synchronized (Ripples.class) {
                                h = (double[]) steps.get(entity.getId());
                            }

                            double m = entity.getDeltaMovement().y;
                            if (h == null) {
                                synchronized (Ripples.class) {
                                    steps.put(
                                            entity.getId(),
                                            new double[] {
                                                entity.getX(), entity.getZ(), bl ? 1.0 : 0.0, m
                                            });
                                }
                            } else {
                                boolean bl1 = bl && h[2] == 0.0;
                                double i = Math.hypot(entity.getX() - h[0], entity.getZ() - h[1]);
                                double j = 0.55 + entity.getBbWidth() * 0.5;
                                if (bl1 || bl && i > j) {
                                    float n = 0.0F;

                                    try {
                                        if (clientLevel.canSeeSky(entity.blockPosition())) {
                                            n =
                                                    PuddleField.puddleAt(
                                                            entity.getX(),
                                                            entity.getZ(),
                                                            vec3.x,
                                                            vec3.z,
                                                            f,
                                                            g,
                                                            0.0F);
                                        }
                                    } catch (Throwable throwable) {
                                    }

                                    if (n > 0.35) {
                                        float k =
                                                bl1
                                                        ? (float)
                                                                Math.max(
                                                                        0.35,
                                                                        Math.min(
                                                                                1.4,
                                                                                -h[3] * 2.4 + 0.3))
                                                        : (float) Math.min(0.55, 0.22 + i * 0.25);
                                        k *= Math.min(1.4F, 0.6F + entity.getBbWidth());
                                        add(entity.getX(), entity.getY() + 0.002, entity.getZ(), k);
                                    }

                                    synchronized (Ripples.class) {
                                        steps.put(
                                                entity.getId(),
                                                new double[] {
                                                    entity.getX(), entity.getZ(), bl ? 1.0 : 0.0, m
                                                });
                                    }
                                } else {
                                    synchronized (Ripples.class) {
                                        h[2] = bl ? 1.0 : 0.0;
                                        h[3] = m;
                                    }
                                }
                            }
                        }
                    }

                    synchronized (Ripples.class) {
                        if (steps.size() > 512) {
                            steps.clear();
                        }
                    }
                }
            }
        } else {
            synchronized (Ripples.class) {
                steps.clear();
            }
        }
    }

    private record Ring(double x, double y, double z, double t, float str) {}
}
