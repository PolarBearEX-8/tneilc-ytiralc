package dev.clarity.render;

import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import dev.clarity.WorldRenderEvent;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

public final class ImageParticles {
    public static final String GLOW = "particle_glow";
    public static final String SNOWFLAKE = "particle_snowflake";
    private static final int MAX = 3000;
    private static final List<ImageParticles.P> LIST = new ArrayList<>();
    private static final WorldRenderEvent.Listener LISTENER = ImageParticles::onRender;
    private static boolean registered = false;
    private static long lastNanos = 0L;
    private static final Map<String, List> BY_TEX = new HashMap<>();
    private static final Comparator<P> BY_KEY = (p, p1) -> Double.compare(p.sortKey, p1.sortKey);

    private ImageParticles() {}

    public static String textureFor(String string) {
        if (string == null) {
            return null;
        }

        return switch (string) {
            case "Image Glow" ->
                    "particle_glow";
            case "Image Snowflake" ->
                    "particle_snowflake";
            default -> null;
        };
    }

    public static void spawn(
            String string,
            double d,
            double e,
            double f,
            double g,
            double h,
            double i,
            float j,
            float k,
            float l,
            int m,
            boolean bl) {
        if (LIST.size() < 3000) {
            if (!registered) {
                registered = true;
                WorldRenderEvent.register(LISTENER);
            }

            ImageParticles.P p = new ImageParticles.P();
            p.x = d;
            p.y = e;
            p.z = f;
            p.vx = g;
            p.vy = h;
            p.vz = i;
            p.life = Math.max(0.05F, j);
            p.size = k;
            p.gravity = l;
            p.rgb = m & 16777215;
            p.tex = string;
            p.collide = bl;
            LIST.add(p);
        }
    }

    public static void clear() {
        LIST.clear();
        BY_TEX.clear();
    }

    private static void onRender(PoseStack poseStack, float m) {
        if (LIST.isEmpty()) {
            lastNanos = 0L;
        } else {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft != null && minecraft.level != null && minecraft.player != null) {
                long l = System.nanoTime();
                float f = lastNanos == 0L ? 0.0F : (float) (l - lastNanos) / 1.0E9F;
                lastNanos = l;
                if (f > 0.1F) {
                    f = 0.1F;
                }

                for (int i = LIST.size() - 1; i >= 0; i--) {
                    ImageParticles.P p = (ImageParticles.P) LIST.get(i);
                    p.age += f;
                    if (p.age >= p.life) {
                        LIST.remove(i);
                    } else {
                        p.vy = p.vy - p.gravity * f;
                        p.x = p.x + p.vx * f;
                        p.y = p.y + p.vy * f;
                        p.z = p.z + p.vz * f;
                        if (p.collide
                                && !minecraft
                                        .level
                                        .getBlockState(BlockPos.containing(p.x, p.y, p.z))
                                        .isAir()) {
                            LIST.remove(i);
                        }
                    }
                }

                if (!LIST.isEmpty()) {
                    Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                    Map<String, List> map = BY_TEX;

                    for (List<ImageParticles.P> list : map.values()) {
                        list.clear();
                    }

                    for (ImageParticles.P p2 : (Iterable<ImageParticles.P>) LIST) {
                        p2.sortKey = -distSq(p2, vec3);
                        map.computeIfAbsent(p2.tex, string -> new ArrayList<>()).add(p2);
                    }

                    for (var entry : map.entrySet()) {
                        List<ImageParticles.P> list1 = entry.getValue();
                        if (!list1.isEmpty()) {
                            Identifier identifier = FxTextures.get((String) entry.getKey());
                            if (identifier != null) {
                                list1.sort(BY_KEY);
                                ClarityRenderUtils.TexBatch texBatch =
                                        ClarityRenderUtils.beginTextured(poseStack, identifier);

                                for (ImageParticles.P p1 :
                                        (Iterable<ImageParticles.P>) list1) {
                                    float g = Math.min(1.0F, p1.age / 0.15F);
                                    float h =
                                            Math.min(1.0F, (p1.life - p1.age) / (p1.life * 0.35F));
                                    float j = Math.max(0.0F, Math.min(g, h));
                                    int k = Math.round(j * 255.0F) << 24 | p1.rgb;
                                    double d = p1.size * 0.5;
                                    texBatch.billboard(new Vec3(p1.x, p1.y, p1.z), d, d, 0.0, k);
                                }

                                texBatch.end();
                            }
                        }
                    }
                }
            } else {
                LIST.clear();
            }
        }
    }

    private static double distSq(ImageParticles.P p, Vec3 vec3) {
        double d = p.x - vec3.x;
        double e = p.y - vec3.y;
        double f = p.z - vec3.z;
        return d * d + e * e + f * f;
    }

    private static final class P {
        double x;
        double y;
        double z;
        double vx;
        double vy;
        double vz;
        float age;
        float life;
        float size;
        float gravity;
        int rgb;
        String tex;
        boolean collide;
        double sortKey;
    }
}
