package dev.clarity.modules.visual;

import dev.clarity.render.Shader;
import java.util.ArrayList;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.Window;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;
import dev.clarity.config.ClarityConfig;
import dev.clarity.modules.ModuleBase;
import dev.clarity.nvg.ArrowFx;
import dev.clarity.render.worldfx.WorldFx;
import dev.clarity.util.ClarityRenderUtils;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class Tracers extends ModuleBase {
    private static Tracers instance;
    public static final String STYLE_ARROWS = "Arrows";
    private static final String STYLE_ARROWS_LEGACY = "Crosshair Arrows";
    private static final int BATCH = 64;
    private final float[] posBuf = new float[256];
    private final float[] colBuf = new float[256];

    public Tracers() {
        super("Tracers", "Visual");
        instance = this;
    }

    public float thickness() {
        return (Float) this.getSetting("Thickness", 2.0F);
    }

    public static boolean crosshairArrowsActive() {
        Tracers tracers = instance;
        if (tracers != null && tracers.isEnabled()) {
            String string = (String) tracers.getSetting("Style", "Lines");
            return "Arrows".equals(string) || "Crosshair Arrows".equals(string);
        } else {
            return false;
        }
    }

    public String arrowImageName() {
        return switch ((String) this.getSetting("Arrow Image", "Smooth")) {
            case "Triangle 1" ->
                    "arrow_triangle1";
            case "Triangle 2" ->
                    "arrow_triangle2";
            default -> "arrow_smooth";
        };
    }

    public int shaderArrowStyle() {
        return ArrowFx.style((String) this.getSetting("Arrow Image", "Smooth"));
    }

    public float arrowCentreBias() {
        int i = this.shaderArrowStyle();
        if (i >= 0) {
            return ArrowFx.bias(i);
        }

        return switch ((String) this.getSetting("Arrow Image", "Smooth")) {
            case "Triangle 1" ->
                    0.052F;
            case "Triangle 2" ->
                    0.071F;
            default -> 0.098F;
        };
    }

    public float arrowDistance() {
        return (Float) this.getSetting("Arrow Distance", 60.0F);
    }

    public float arrowSize() {
        return (Float) this.getSetting("Arrow Scale", 22.0F);
    }

    private Tracers.Buckets collect(float f) {
        Minecraft minecraft = Minecraft.getInstance();
        int i = (Integer) this.getSetting("Alpha", 200);
        int j = parseColor((String) this.getSetting("Player Colour", "#ff4444"), i, false);
        int k = parseColor((String) this.getSetting("Mob Colour", "#44ff44"), i, true);
        int l = parseColor((String) this.getSetting("Tracer Colour", "#ffb52e"), i, false);
        boolean bl = this.isTracking("Players");
        boolean bl1 = this.isTracking("Mobs");
        boolean bl2 = this.isTracking("Entities");
        ArrayList<Vec3> arrayList = new ArrayList<>();
        ArrayList<Vec3> arrayList1 = new ArrayList<>();
        ArrayList<Vec3> arrayList2 = new ArrayList<>();

        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity != minecraft.player && entity.isAlive()) {
                Vec3 vec3 =
                        new Vec3(
                                entity.xOld + (entity.getX() - entity.xOld) * f,
                                entity.yOld
                                        + (entity.getY() - entity.yOld) * f
                                        + entity.getBbHeight() * 0.5,
                                entity.zOld + (entity.getZ() - entity.zOld) * f);
                if (bl && entity instanceof Player) {
                    arrayList.add(vec3);
                } else if (bl1 && entity instanceof Mob) {
                    arrayList1.add(vec3);
                } else if (bl2 && !(entity instanceof LivingEntity)) {
                    arrayList2.add(vec3);
                }
            }
        }

        return new Tracers.Buckets(arrayList, arrayList1, arrayList2, j, k, withAlpha(l, i / 2));
    }

    public List<Tracers.ArrowTarget> collectCrosshairTargets(float f) {
        Minecraft minecraft = Minecraft.getInstance();
        ArrayList<Tracers.ArrowTarget> arrayList = new ArrayList<>();
        if (minecraft.level != null && minecraft.player != null) {
            Tracers.Buckets buckets = this.collect(f);

            for (Vec3 vec3 : buckets.players()) {
                arrayList.add(new Tracers.ArrowTarget(vec3, buckets.playerArgb()));
            }

            for (Vec3 vec32 : buckets.mobs()) {
                arrayList.add(new Tracers.ArrowTarget(vec32, buckets.mobArgb()));
            }

            for (Vec3 vec33 : buckets.entities()) {
                arrayList.add(new Tracers.ArrowTarget(vec33, buckets.entityArgb()));
            }

            Vec3 vec31 = ClarityRenderUtils.getCameraPos();
            arrayList.sort(
                    Comparator.<Tracers.ArrowTarget>comparingDouble(
                                    arrowTarget -> arrowTarget.pos().distanceToSqr(vec31))
                            .reversed());
            return arrayList;
        } else {
            return arrayList;
        }
    }

    public static void drawOnTop(float f) {
        Tracers tracers = instance;
        if (tracers != null && tracers.isEnabled()) {
            try {
                tracers.draw(f);
            } catch (Throwable throwable) {
            }
        }
    }

    private void draw(float f) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.player != null) {
            if (!crosshairArrowsActive()) {
                List<Tracers.ArrowTarget> list = this.collectCrosshairTargets(f);
                if (!list.isEmpty()) {
                    Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                    RenderTarget renderTarget = minecraft.gameRenderer.mainRenderTarget();
                    Window window = minecraft.getWindow();
                    if (renderTarget != null && window != null) {
                        float g = renderTarget.width;
                        float h = renderTarget.height;
                        double d = window.getGuiScale();
                        int i = Math.max(1, window.getGuiScaledWidth());
                        int j = Math.max(1, window.getGuiScaledHeight());
                        float k = (float) (((i - 15) / 2 + 7.5) * d);
                        float l = (float) (((j - 15) / 2 + 7.5) * d);
                        float m = k / Math.max(1, window.getWidth()) * 2.0F - 1.0F;
                        float n = 1.0F - l / Math.max(1, window.getHeight()) * 2.0F;
                        float o = Math.max(0.25F, this.thickness());

                        for (int b = 0; b < list.size(); b += 64) {
                            int p = Math.min(64, list.size() - b);

                            for (int q = 0; q < p; q++) {
                                Tracers.ArrowTarget arrowTarget =
                                        (Tracers.ArrowTarget) list.get(b + q);
                                int r = q * 4;
                                int s = arrowTarget.argb();
                                this.posBuf[r] = (float) (arrowTarget.pos().x - vec3.x);
                                this.posBuf[r + 1] = (float) (arrowTarget.pos().y - vec3.y);
                                this.posBuf[r + 2] = (float) (arrowTarget.pos().z - vec3.z);
                                this.posBuf[r + 3] = 0.0F;
                                this.colBuf[r] = (s >> 16 & 0xFF) / 255.0F;
                                this.colBuf[r + 1] = (s >> 8 & 0xFF) / 255.0F;
                                this.colBuf[r + 2] = (s & 0xFF) / 255.0F;
                                this.colBuf[r + 3] = (s >>> 24 & 0xFF) / 255.0F;
                            }

                            WorldFx.drawInstanced(
                                    "tracer",
                                    p,
                                    true,
                                    0,
                                    shader -> {
                                        shader.setUniform2f("uStart", m, n);
                                        shader.setUniform2f("uScreen", g, h);
                                        shader.setUniform1f("uWidth", o);
                                        shader.setUniform4fv("uPos", this.posBuf);
                                        shader.setUniform4fv("uCol", this.colBuf);
                                    });
                        }
                    }
                }
            }
        }
    }

    private boolean isTracking(String string) {
        try {
            JsonObject jsonObject = ClarityConfig.getCurrent().getAsJsonObject("Tracers");
            if (jsonObject == null) {
                return true;
            }

            JsonObject jsonObject1 = jsonObject.getAsJsonObject("values");
            if (jsonObject1 == null) {
                return true;
            }

            JsonElement jsonElement = jsonObject1.get("Tracer Mode");
            if (jsonElement != null && jsonElement.isJsonArray()) {
                for (JsonElement jsonElement1 : jsonElement.getAsJsonArray()) {
                    if (jsonElement1.isJsonPrimitive()
                            && jsonElement1.getAsString().equals(string)) {
                        return true;
                    }
                }

                return false;
            } else {
                return true;
            }
        } catch (Exception exception) {
            return true;
        }
    }

    private static int parseColor(String string, int i, boolean bl) {
        int j = ThemeColors.resolveRgb(string, 16758062, bl);
        return (i & 0xFF) << 24 | j & 16777215;
    }

    private static int withAlpha(int i, int j) {
        return i & 16777215 | (j & 0xFF) << 24;
    }

    public static Tracers getInstance() {
        return instance;
    }

    public record ArrowTarget(Vec3 pos, int argb) {}

    private record Buckets(
            List<Vec3> players,
            List<Vec3> mobs,
            List<Vec3> entities,
            int playerArgb,
            int mobArgb,
            int entityArgb) {}
}
