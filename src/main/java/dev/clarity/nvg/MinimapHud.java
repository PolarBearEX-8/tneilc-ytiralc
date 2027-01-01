package dev.clarity.nvg;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import dev.clarity.hud.minimap.MinimapData;
import dev.clarity.modules.visual.Minimap;
import dev.clarity.render.RawFramebufferUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.core.ClientAsset.Texture;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.nanovg.NVGColor;
import org.lwjgl.nanovg.NVGPaint;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.nanovg.NanoVGGL3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.system.MemoryStack;

public final class MinimapHud {
    public static final String ID = "Minimap";
    private static long lastNs;
    private static float zoomCur = -1.0F;
    private static float caveMix = 0.0F;
    private static boolean caveWanted;
    private static long caveFlipAt;
    private static final Map<Integer, Integer> HEADS = new HashMap<>();
    private static long headsVg;
    private static String biomeText = "";
    private static long biomeAt;
    private static final NVGColor C1 = NVGColor.create();
    private static final NVGColor C2 = NVGColor.create();
    private static final int K_HOSTILE = 0;
    private static final int K_NEUTRAL = 1;
    private static final int K_PASSIVE = 2;
    private static final int K_ITEM = 3;
    private static final int K_OTHER = 4;
    private static final int K_PLAYER = 5;

    private MinimapHud() {}

    public static void onContextDestroyed() {
        MinimapData.SURFACE.image = 0;
        MinimapData.CAVES.image = 0;
        HEADS.clear();
        headsVg = 0L;
    }

    public static void draw(long l, Minecraft minecraft, float f, float g) {
        Minimap minimap = Minimap.INSTANCE;
        if (minimap != null && minimap.isEnabled()) {
            LocalPlayer localPlayer = minecraft.player;
            if (localPlayer != null && minecraft.level != null) {
                long m = System.nanoTime();
                float h = lastNs == 0L ? 0.016F : Math.min(0.1F, (float) (m - lastNs) / 1.0E9F);
                lastNs = m;
                float i = 1.0F;

                try {
                    i = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
                } catch (Throwable throwable1) {
                }

                float j = Math.round(minimap.size());
                boolean bl = "Round".equals(minimap.shape());
                boolean bl1 = minimap.coordinates() || minimap.biomeName();
                float k = bl1 ? (HudStyle.islands() ? 22.0F : 17.0F) : 0.0F;
                float[] n =
                        HudStyle.place(
                                l,
                                "Minimap",
                                minimap.anchor(),
                                minimap.offsetX(),
                                minimap.offsetY(),
                                j,
                                j + k,
                                f,
                                g);
                float o = n[0];
                float p = n[1];
                boolean bl2 = HudStyle.islands();
                float q = bl2 ? Math.max(5.0F, minimap.frameWidth()) : minimap.frameWidth();
                float r = j - q * 2.0F;
                float s = r * 0.5F;
                float t = o + j * 0.5F;
                float u = p + j * 0.5F;
                float v = bl ? j * 0.5F : Math.min(j * 0.5F, bl2 ? 22.0F : HudStyle.radius());
                float w = bl ? s : Math.max(0.0F, v - q);
                Vec3 vec3 = localPlayer.getPosition(i);
                float x = localPlayer.getViewYRot(i);
                boolean bl3 = "Rotate".equals(minimap.rotation());
                float y = bl3 ? (float) (Math.PI - Math.toRadians(x)) : 0.0F;
                float z = (float) Math.cos(y);
                float ba = (float) Math.sin(y);
                float bb = minimap.zoom();
                if (minimap.speedZoom()) {
                    Vec3 vec31 = localPlayer.getDeltaMovement();
                    float bc = (float) Math.sqrt(vec31.x * vec31.x + vec31.z * vec31.z) * 20.0F;
                    bb /= 1.0F + Math.max(0.0F, bc - 7.0F) / 24.0F;
                }

                float bi = s * 1.42F / MinimapData.maxRadius(1024);
                bb = Math.max(bi, bb);
                if (!(zoomCur <= 0.0F) && minimap.smoothZoom()) {
                    float bj = (float) Math.log(zoomCur);
                    zoomCur =
                            (float)
                                    Math.exp(
                                            bj
                                                    + ((float) Math.log(bb) - bj)
                                                            * (1.0F - (float) Math.exp(-h * 7.0F)));
                } else {
                    zoomCur = bb;
                }

                float bk = zoomCur;
                float bd = Math.min(s * 1.42F / bk, MinimapData.maxRadius(1024)) + 8.0F;

                boolean bl4 =
                        switch (minimap.caveMode()) {
                            case "Always" ->
                                    true;
                            case "Off" ->
                                    false;
                            default -> MinimapData.underground(minecraft);
                        };
                if (bl4 != caveWanted) {
                    if (caveFlipAt == 0L) {
                        caveFlipAt = m;
                    }

                    if (m - caveFlipAt > 600000000L || MinimapData.inNether()) {
                        caveWanted = bl4;
                        caveFlipAt = 0L;
                    }
                } else {
                    caveFlipAt = 0L;
                }

                caveMix =
                        caveMix
                                + ((caveWanted ? 1.0F : 0.0F) - caveMix)
                                        * (1.0F - (float) Math.exp(-h * 9.0F));
                if (Math.abs(caveMix - (caveWanted ? 1.0F : 0.0F)) < 0.004F) {
                    caveMix = caveWanted ? 1.0F : 0.0F;
                }

                int bm = (int) Math.floor(vec3.y);
                MinimapData.Layer layer = caveWanted ? MinimapData.CAVES : MinimapData.SURFACE;

                try {
                    MinimapData.update(minecraft, minimap, layer, bd, bm);
                } catch (Throwable throwable) {
                }

                boolean bl5 = !"Smooth".equals(minimap.pixelFilter());
                if (caveMix > 0.001F) {
                    upload(l, MinimapData.CAVES, bl5);
                }

                if (caveMix < 0.999F) {
                    upload(l, MinimapData.SURFACE, bl5);
                }

                HudStyle.panel(l, o, p, j, j, v, 1.0F);
                float be = minimap.mapOpacity();
                int bf = HudStyle.surface();
                shape(l, t, u, o + q, p + q, r, bl, w);
                fill(l, HudStyle.argb(HudStyle.mix(bf, 0, 0.45F), 0.55F * be));

                try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                    NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
                    drawLayer(
                            l,
                            nVGPaint,
                            MinimapData.SURFACE,
                            vec3,
                            bk,
                            y,
                            z,
                            ba,
                            t,
                            u,
                            o + q,
                            p + q,
                            r,
                            bl,
                            w,
                            be * (1.0F - caveMix));
                    drawLayer(
                            l,
                            nVGPaint,
                            MinimapData.CAVES,
                            vec3,
                            bk,
                            y,
                            z,
                            ba,
                            t,
                            u,
                            o + q,
                            p + q,
                            r,
                            bl,
                            w,
                            be * caveMix);
                    if (bl) {
                        NanoVG.nvgRadialGradient(
                                l,
                                t,
                                u,
                                s * 0.78F,
                                s,
                                ClarityNvg.argb(0, C1),
                                ClarityNvg.argb(1342177280, C2),
                                nVGPaint);
                    } else {
                        float bg = Math.max(6.0F, r * 0.09F);
                        NanoVG.nvgBoxGradient(
                                l,
                                o + q + bg * 0.5F,
                                p + q + bg * 0.5F,
                                r - bg,
                                r - bg,
                                w,
                                bg,
                                ClarityNvg.argb(0, C1),
                                ClarityNvg.argb(1207959552, C2),
                                nVGPaint);
                    }

                    shape(l, t, u, o + q, p + q, r, bl, w);
                    NanoVG.nvgFillPaint(l, nVGPaint);
                    NanoVG.nvgFill(l);
                    float bo = s - 5.0F;
                    List<MinimapHud.Marker> list =
                            collect(minecraft, minimap, localPlayer, vec3, i, bk, z, ba, bl, bo);
                    float bh = minimap.markerSize();

                    for (MinimapHud.Marker marker : (Iterable<MinimapHud.Marker>) list) {
                        if (marker.kind != 5) {
                            dot(l, t + marker.sx, u + marker.sy, marker, bh);
                        }
                    }

                    if (minimap.deathWaypoint()) {
                        double[] d = Minimap.deathPoint();
                        if (d != null) {
                            float[] bt = toScreen(d[0] - vec3.x, d[2] - vec3.z, bk, z, ba);
                            boolean bl6 = outside(bt, bl, bo);
                            if (bl6) {
                                clampEdge(bt, bl, bo);
                            }

                            deathMark(l, t + bt[0], u + bt[1], bh, bl6);
                        }
                    }

                    float br = bl3 ? 0.0F : (float) Math.toRadians(x) + (float) Math.PI;
                    int bu = HudStyle.accent();
                    cone(l, nVGPaint, t, u, br, Math.min(s * 0.62F, 46.0F), bu, 1.0F);

                    for (MinimapHud.Marker marker1 : (Iterable<MinimapHud.Marker>) list) {
                        if (marker1.kind == 5) {
                            player(
                                    l,
                                    minecraft,
                                    t + marker1.sx,
                                    u + marker1.sy,
                                    marker1,
                                    bh,
                                    minimap);
                        }
                    }

                    self(l, minecraft, localPlayer, t, u, br, bh, minimap.selfMarker(), bu);
                    if (minimap.compass()) {
                        compass(l, t, u, s, bl, z, ba, bu);
                    }
                }

                if (q > 0.01F && !bl2) {
                    shape(l, t, u, o + q, p + q, r, bl, w);
                    NanoVG.nvgStrokeWidth(l, 1.0F);
                    NanoVG.nvgStrokeColor(
                            l, ClarityNvg.argb(HudStyle.argb(HudStyle.line(), 0.55F), C1));
                    NanoVG.nvgStroke(l);
                }

                if (bl1) {
                    StringBuilder stringBuilder = new StringBuilder();
                    if (minimap.coordinates()) {
                        stringBuilder
                                .append((int) Math.floor(vec3.x))
                                .append("  ")
                                .append((int) Math.floor(vec3.y))
                                .append("  ")
                                .append((int) Math.floor(vec3.z));
                    }

                    if (minimap.biomeName()) {
                        String string = biome(minecraft, localPlayer, m);
                        if (!string.isEmpty()) {
                            if (stringBuilder.length() > 0) {
                                stringBuilder.append("  ·  ");
                            }

                            stringBuilder.append(string);
                        }
                    }

                    float bn = bl2 ? 10.0F : 8.5F;
                    String string1 =
                            HudStyle.ellipsize(
                                    l,
                                    HudStyle.fontMedium(),
                                    bn,
                                    stringBuilder.toString(),
                                    j - 8.0F);
                    float bp =
                            HudStyle.numberWidth(
                                    l, HudStyle.fontMedium(), bn, 0.0F, "minimap.info", false, string1);
                    float bq = Math.min(j, bp + (bl2 ? 18.0F : 14.0F));
                    float bs = bl2 ? 18.0F : 13.0F;
                    float bv = o + (j - bq) * 0.5F;
                    float bw = p + j + 3.5F;
                    HudStyle.panel(l, bv, bw, bq, bs, bs * 0.5F, 1.0F);
                    HudStyle.drawNumber(
                            l,
                            HudStyle.fontMedium(),
                            bn,
                            0.0F,
                            HudStyle.argb(HudStyle.text(), 0.92F),
                            18,
                            o + j * 0.5F,
                            bw + bs * 0.5F + 0.5F,
                            "minimap.info",
                            false,
                            string1);
                }
            }
        } else {
            freeImages(l);
        }
    }

    private static void drawLayer(
            long l,
            NVGPaint nVGPaint,
            MinimapData.Layer layer,
            Vec3 vec3,
            float f,
            float g,
            float h,
            float i,
            float j,
            float k,
            float m,
            float n,
            float o,
            boolean bl,
            float p,
            float q) {
        if (!(q <= 0.003F) && layer.image > 0 && layer.size() > 0) {
            int r = layer.size();
            float s = (float) (vec3.x - Math.floor(vec3.x / r) * r);
            float t = (float) (vec3.z - Math.floor(vec3.z / r) * r);
            float u = j - (h * s - i * t) * f;
            float v = k - (i * s + h * t) * f;
            float w = MinimapData.maxRadius(r) * f;
            float x = o * 0.5F;
            float y = w / (x * 1.4143F);
            if (y < 1.0F) {
                q *= Math.max(0.0F, Math.min(1.0F, (y - 0.08F) / 0.4F));
            }

            if (!(q <= 0.003F)) {
                NanoVG.nvgImagePattern(
                        l, u, v, r * f, r * f, g, layer.image, Math.min(1.0F, q), nVGPaint);
                if (y < 1.0F) {
                    dataShape(l, j, k, w, x, bl, p);
                } else {
                    shape(l, j, k, m, n, o, bl, p);
                }

                NanoVG.nvgFillPaint(l, nVGPaint);
                NanoVG.nvgFill(l);
            }
        }
    }

    private static void shape(
            long l, float f, float g, float h, float i, float j, boolean bl, float k) {
        NanoVG.nvgBeginPath(l);
        if (bl) {
            NanoVG.nvgCircle(l, f, g, j * 0.5F);
        } else {
            NanoVG.nvgRoundedRect(l, h, i, j, j, k);
        }
    }

    private static void fill(long l, int i) {
        NanoVG.nvgFillColor(l, ClarityNvg.argb(i, C1));
        NanoVG.nvgFill(l);
    }

    private static void upload(long l, MinimapData.Layer layer, boolean bl) {
        if (layer.size() > 0 && layer.pixels() != null) {
            int i = 6 | (bl ? 32 : 0);
            if (layer.image != 0
                    && (layer.imageVg != l
                            || layer.imageFlags != i
                            || layer.imageSize != layer.size())) {
                if (layer.imageVg == l) {
                    NanoVG.nvgDeleteImage(l, layer.image);
                }

                layer.image = 0;
            }

            if (layer.image == 0) {
                layer.pixels().position(0);
                layer.image =
                        NanoVG.nvgCreateImageRGBA(l, layer.size(), layer.size(), i, layer.pixels());
                layer.imageVg = l;
                layer.imageFlags = i;
                layer.imageSize = layer.size();
                layer.uploaded();
            } else {
                if (layer.wantsFullUpload() || layer.dirtyCount() > 96) {
                    layer.pixels().position(0);
                    NanoVG.nvgUpdateImage(l, layer.image, layer.pixels());
                    layer.uploaded();
                } else if (layer.dirtyCount() > 0) {
                    subUpload(l, layer);
                }
            }
        }
    }

    private static void subUpload(long l, MinimapData.Layer layer) {
        int i;
        try {
            i = NanoVGGL3.nvglImageHandle(l, layer.image);
        } catch (Throwable throwable) {
            i = 0;
        }

        if (i <= 0) {
            layer.pixels().position(0);
            NanoVG.nvgUpdateImage(l, layer.image, layer.pixels());
            layer.uploaded();
        } else {
            int j = GL11.glGetInteger(32873);
            int k = GL11.glGetInteger(35055);

            try {
                if (k != 0) {
                    GL15.glBindBuffer(35052, 0);
                }

                GL11.glBindTexture(3553, i);
                GL11.glPixelStorei(3317, 1);
                GL11.glPixelStorei(3314, layer.size());
                ByteBuffer byteBuffer = layer.pixels();
                byteBuffer.position(0);
                layer.forEachDirty(
                        (integer, integer1) -> {
                            GL11.glPixelStorei(3316, integer);
                            GL11.glPixelStorei(3315, integer1);
                            GL11.glTexSubImage2D(
                                    3553, 0, integer, integer1, 16, 16, 6408, 5121, byteBuffer);
                        });
                layer.uploaded();
            } finally {
                GL11.glPixelStorei(3314, 0);
                GL11.glPixelStorei(3316, 0);
                GL11.glPixelStorei(3315, 0);
                GL11.glBindTexture(3553, j);
                if (k != 0) {
                    GL15.glBindBuffer(35052, k);
                }
            }
        }
    }

    private static void freeImages(long l) {
        for (MinimapData.Layer layer :
                new MinimapData.Layer[] {MinimapData.SURFACE, MinimapData.CAVES}) {
            if (layer.image != 0 && layer.imageVg == l) {
                try {
                    NanoVG.nvgDeleteImage(l, layer.image);
                } catch (Throwable throwable) {
                }
            }

            layer.image = 0;
        }

        zoomCur = -1.0F;
        lastNs = 0L;
    }

    private static float[] toScreen(double d, double e, float f, float g, float h) {
        float i = (float) d * f;
        float j = (float) e * f;
        return new float[] {g * i - h * j, h * i + g * j};
    }

    private static boolean outside(float[] f, boolean bl, float g) {
        return bl
                ? f[0] * f[0] + f[1] * f[1] > g * g
                : Math.max(Math.abs(f[0]), Math.abs(f[1])) > g;
    }

    private static void clampEdge(float[] f, boolean bl, float g) {
        float h =
                bl
                        ? g / (float) Math.max(0.001, Math.hypot(f[0], f[1]))
                        : g / Math.max(0.001F, Math.max(Math.abs(f[0]), Math.abs(f[1])));
        f[0] *= h;
        f[1] *= h;
    }

    private static List<MinimapHud.Marker> collect(
            Minecraft minecraft,
            Minimap minimap,
            LocalPlayer localPlayer,
            Vec3 vec3,
            float f,
            float g,
            float h,
            float i,
            boolean bl,
            float j) {
        ArrayList<MinimapHud.Marker> arrayList = new ArrayList<>();
        String string = minimap.entities();
        if ("None".equals(string)) {
            return arrayList;
        }

        boolean bl1 = "Players".equals(string);

        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity != localPlayer && entity != null && !entity.isRemoved()) {
                byte b;
                if (entity instanceof Player player) {
                    if (player.isSpectator()) {
                        continue;
                    }

                    b = 5;
                } else {
                    if (bl1) {
                        continue;
                    }

                    if (entity instanceof Enemy) {
                        if (!minimap.hostileMobs()) {
                            continue;
                        }

                        b = 0;
                    } else if (entity instanceof NeutralMob) {
                        if (!minimap.passiveMobs()) {
                            continue;
                        }

                        b = 1;
                    } else if (entity instanceof Mob) {
                        if (!minimap.passiveMobs()) {
                            continue;
                        }

                        b = 2;
                    } else {
                        if (!(entity instanceof ItemEntity) || !minimap.items()) {
                            continue;
                        }

                        b = 3;
                    }
                }

                if (!entity.isInvisible()) {
                    Vec3 vec31 = entity.getPosition(f);
                    double d = vec31.x - vec3.x;
                    double e = vec31.z - vec3.z;
                    float k = (float) (vec31.y - vec3.y);
                    if (!(Math.abs(k) > 80.0F)) {
                        float[] l = toScreen(d, e, g, h, i);
                        boolean bl2 = false;
                        if (outside(l, bl, j)) {
                            if (b != 5 || !minimap.edgePlayers()) {
                                continue;
                            }

                            clampEdge(l, bl, j);
                            bl2 = true;
                        }

                        arrayList.add(
                                new MinimapHud.Marker(
                                        l[0],
                                        l[1],
                                        b,
                                        entity,
                                        k,
                                        bl2,
                                        (float) Math.sqrt(d * d + e * e)));
                    }
                }
            }
        }

        arrayList.sort((marker, marker1) -> Float.compare(marker1.dist, marker.dist));
        return arrayList;
    }

    private static void dot(long l, float f, float g, MinimapHud.Marker marker, float h) {
        int i =
                switch (marker.kind) {
                    case 0 -> HudStyle.bad();
                    case 1 -> HudStyle.warn();
                    case 2 -> HudStyle.good();
                    case 3 -> 15921906;
                    default -> 12105920;
                };
        float j = (marker.kind == 3 ? 1.4F : 2.2F) * h;

        try {
            j *= Math.max(0.8F, Math.min(1.5F, marker.e.getBbWidth() / 0.6F));
        } catch (Throwable throwable) {
        }

        float k = Math.abs(marker.dy) > 10.0F ? 0.5F : 1.0F;
        NanoVG.nvgBeginPath(l);
        NanoVG.nvgCircle(l, f, g + 0.5F, j + 1.2F);
        fill(l, HudStyle.argb(0, 0.45F * k));
        NanoVG.nvgBeginPath(l);
        NanoVG.nvgCircle(l, f, g, j);
        fill(l, HudStyle.argb(i, k));
        NanoVG.nvgBeginPath(l);
        NanoVG.nvgCircle(l, f - j * 0.3F, g - j * 0.3F, j * 0.42F);
        fill(l, HudStyle.argb(16777215, 0.35F * k));
    }

    private static void player(
            long l,
            Minecraft minecraft,
            float f,
            float g,
            MinimapHud.Marker marker,
            float h,
            Minimap minimap) {
        float i = (marker.edge ? 7.0F : 9.0F) * h;
        float j = marker.edge ? 0.8F : (Math.abs(marker.dy) > 12.0F ? 0.65F : 1.0F);
        int k = 16777215;

        try {
            int m = marker.e.getTeamColor() & 16777215;
            if (m != 16777215) {
                k = m;
            }
        } catch (Throwable throwable1) {
        }

        float o = f - i * 0.5F;
        float n = g - i * 0.5F;
        ClarityDraw.fillRRect(
                l, o - 1.5F, n - 0.5F, i + 3.0F, i + 3.0F, i * 0.3F, HudStyle.argb(0, 0.4F * j));
        ClarityDraw.fillRRect(
                l, o - 1.0F, n - 1.0F, i + 2.0F, i + 2.0F, i * 0.28F, HudStyle.argb(k, 0.95F * j));
        if (minimap.playerHeads()
                && marker.e instanceof AbstractClientPlayer abstractClientPlayer) {
            head(l, minecraft, abstractClientPlayer.getSkin(), o, n, i, i * 0.22F, j);
        } else {
            ClarityDraw.fillRRect(l, o, n, i, i, i * 0.22F, HudStyle.argb(HudStyle.accent(), j));
        }

        if (Math.abs(marker.dy) > 4.0F) {
            climb(l, o, n, i, marker.dy, h, j);
        }

        if (minimap.playerNames() && !marker.edge) {
            String string;
            try {
                string = marker.e.getName().getString();
            } catch (Throwable throwable) {
                string = "";
            }

            label(l, f, n + i + 2.5F, string, h, j);
        }
    }

    private static void climb(long l, float f, float g, float h, float i, float j, float k) {
        float m = f + h + 1.5F;
        float n = g + 1.0F;
        float o = 2.6F * j;
        NanoVG.nvgBeginPath(l);
        if (i > 0.0F) {
            NanoVG.nvgMoveTo(l, m, n + o);
            NanoVG.nvgLineTo(l, m + o, n + o);
            NanoVG.nvgLineTo(l, m + o * 0.5F, n);
        } else {
            NanoVG.nvgMoveTo(l, m, n);
            NanoVG.nvgLineTo(l, m + o, n);
            NanoVG.nvgLineTo(l, m + o * 0.5F, n + o);
        }

        NanoVG.nvgClosePath(l);
        fill(l, HudStyle.argb(16777215, 0.9F * k));
    }

    private static void label(long l, float f, float g, String string, float h, float i) {
        if (string != null && !string.isEmpty()) {
            float j = 6.5F * Math.max(0.85F, h);
            float k = HudStyle.textWidth(l, HudStyle.fontMedium(), j, 0.0F, string);
            float m = k + 6.0F;
            float n = j + 3.5F;
            float o = f - m * 0.5F;
            ClarityDraw.fillRRect(l, o, g, m, n, n * 0.5F, HudStyle.argb(724242, 0.62F * i));
            HudStyle.drawText(
                    l,
                    HudStyle.fontMedium(),
                    j,
                    0.0F,
                    HudStyle.argb(16777215, 0.95F * i),
                    18,
                    f,
                    g + n * 0.5F + 0.3F,
                    string);
        }
    }

    private static void deathMark(long l, float f, float g, float h, boolean bl) {
        float i = (bl ? 3.0F : 3.6F) * h;
        int j = HudStyle.bad();
        NanoVG.nvgBeginPath(l);
        NanoVG.nvgCircle(l, f, g, i + 2.4F);
        fill(l, HudStyle.argb(0, 0.5F));
        NanoVG.nvgBeginPath(l);
        NanoVG.nvgMoveTo(l, f - i, g - i);
        NanoVG.nvgLineTo(l, f + i, g + i);
        NanoVG.nvgMoveTo(l, f + i, g - i);
        NanoVG.nvgLineTo(l, f - i, g + i);
        NanoVG.nvgStrokeWidth(l, 1.6F * h);
        NanoVG.nvgLineCap(l, 1);
        NanoVG.nvgStrokeColor(l, ClarityNvg.argb(HudStyle.argb(j, 1.0F), C1));
        NanoVG.nvgStroke(l);
    }

    private static void cone(
            long l, NVGPaint nVGPaint, float f, float g, float h, float i, int j, float k) {
        float m = (float) Math.toRadians(34.0);
        float n = h - (float) (Math.PI / 2) - m;
        float o = h - (float) (Math.PI / 2) + m;
        NanoVG.nvgRadialGradient(
                l,
                f,
                g,
                2.0F,
                i,
                ClarityNvg.argb(HudStyle.argb(j, 0.3F * k), C1),
                ClarityNvg.argb(HudStyle.argb(j, 0.0F), C2),
                nVGPaint);
        NanoVG.nvgBeginPath(l);
        NanoVG.nvgMoveTo(l, f, g);
        NanoVG.nvgArc(l, f, g, i, n, o, 2);
        NanoVG.nvgClosePath(l);
        NanoVG.nvgFillPaint(l, nVGPaint);
        NanoVG.nvgFill(l);
    }

    private static void self(
            long l,
            Minecraft minecraft,
            LocalPlayer localPlayer,
            float f,
            float g,
            float h,
            float i,
            String string,
            int j) {
        if ("Head".equals(string)) {
            float m = 10.0F * i;
            ClarityDraw.fillRRect(
                    l,
                    f - m / 2.0F - 1.5F,
                    g - m / 2.0F - 0.5F,
                    m + 3.0F,
                    m + 3.0F,
                    m * 0.3F,
                    HudStyle.argb(0, 0.45F));
            ClarityDraw.fillRRect(
                    l,
                    f - m / 2.0F - 1.0F,
                    g - m / 2.0F - 1.0F,
                    m + 2.0F,
                    m + 2.0F,
                    m * 0.28F,
                    HudStyle.argb(j, 1.0F));
            head(
                    l,
                    minecraft,
                    localPlayer.getSkin(),
                    f - m / 2.0F,
                    g - m / 2.0F,
                    m,
                    m * 0.22F,
                    1.0F);
            NanoVG.nvgSave(l);
            NanoVG.nvgTranslate(l, f, g);
            NanoVG.nvgRotate(l, h);
            NanoVG.nvgBeginPath(l);
            NanoVG.nvgMoveTo(l, 0.0F, -m / 2.0F - 5.5F * i);
            NanoVG.nvgLineTo(l, 3.0F * i, -m / 2.0F - 1.5F);
            NanoVG.nvgLineTo(l, -3.0F * i, -m / 2.0F - 1.5F);
            NanoVG.nvgClosePath(l);
            fill(l, HudStyle.argb(j, 1.0F));
            NanoVG.nvgRestore(l);
        } else if ("Dot".equals(string)) {
            NanoVG.nvgBeginPath(l);
            NanoVG.nvgCircle(l, f, g, 4.2F * i);
            fill(l, HudStyle.argb(0, 0.4F));
            NanoVG.nvgBeginPath(l);
            NanoVG.nvgCircle(l, f, g, 3.4F * i);
            fill(l, HudStyle.argb(16777215, 1.0F));
            NanoVG.nvgBeginPath(l);
            NanoVG.nvgCircle(l, f, g, 2.3F * i);
            fill(l, HudStyle.argb(j, 1.0F));
        } else {
            float k = 1.15F * i;
            NanoVG.nvgSave(l);
            NanoVG.nvgTranslate(l, f, g);
            NanoVG.nvgRotate(l, h);
            arrowPath(l, k, 0.6F);
            fill(l, HudStyle.argb(0, 0.45F));
            arrowPath(l, k, 0.0F);
            fill(l, HudStyle.argb(j, 1.0F));
            NanoVG.nvgStrokeWidth(l, 1.2F);
            NanoVG.nvgLineJoin(l, 1);
            NanoVG.nvgStrokeColor(l, ClarityNvg.argb(-1, C1));
            NanoVG.nvgStroke(l);
            NanoVG.nvgRestore(l);
        }
    }

    private static void arrowPath(long l, float f, float g) {
        NanoVG.nvgBeginPath(l);
        NanoVG.nvgMoveTo(l, 0.0F, -6.5F * f + g);
        NanoVG.nvgLineTo(l, 4.8F * f, 5.2F * f + g);
        NanoVG.nvgLineTo(l, 0.0F, 2.6F * f + g);
        NanoVG.nvgLineTo(l, -4.8F * f, 5.2F * f + g);
        NanoVG.nvgClosePath(l);
    }

    private static void compass(
            long l, float f, float g, float h, boolean bl, float i, float j, int k) {
        String[] strings = new String[] {"N", "E", "S", "W"};
        double[][] d = new double[][] {{0.0, -1.0}, {1.0, 0.0}, {0.0, 1.0}, {-1.0, 0.0}};
        float m = 8.0F;

        for (int n = 0; n < 4; n++) {
            float o = (float) (i * d[n][0] - j * d[n][1]);
            float p = (float) (j * d[n][0] + i * d[n][1]);
            float q = bl ? h - m : (h - m) / Math.max(Math.abs(o), Math.abs(p));
            float r = f + o * q;
            float s = g + p * q;
            boolean bl1 = n == 0;
            float t = bl1 ? 6.0F : 5.2F;
            NanoVG.nvgBeginPath(l);
            NanoVG.nvgCircle(l, r, s, t);
            fill(l, bl1 ? HudStyle.argb(k, 0.95F) : HudStyle.argb(724242, 0.55F));
            HudStyle.drawText(
                    l,
                    HudStyle.fontBold(),
                    bl1 ? 7.5F : 6.5F,
                    0.0F,
                    bl1 ? HudStyle.argb(onColor(k), 1.0F) : HudStyle.argb(16777215, 0.85F),
                    18,
                    r,
                    s + 0.4F,
                    strings[n]);
        }
    }

    private static int onColor(int i) {
        float f =
                (0.299F * (i >> 16 & 0xFF) + 0.587F * (i >> 8 & 0xFF) + 0.114F * (i & 0xFF))
                        / 255.0F;
        return f > 0.62F ? 1119000 : 16777215;
    }

    static void head(
            long l,
            Minecraft minecraft,
            PlayerSkin playerSkin,
            float f,
            float g,
            float h,
            float i,
            float j) {
        if (headsVg != l) {
            HEADS.clear();
            headsVg = l;
        }

        int k = 0;

        try {
            Texture texture = playerSkin == null ? null : playerSkin.body();
            if (texture != null) {
                TextureHandle textureHandle =
                        minecraft.getTextureManager().getTexture(texture.texturePath());
                if (textureHandle != null && textureHandle.textureView() != null) {
                    int m = RawFramebufferUtil.getGlId(textureHandle.textureView().texture());
                    if (m > 0) {
                        Integer integer = (Integer) HEADS.get(m);
                        if (integer != null) {
                            k = integer;
                        } else {
                            int n = GL11.glGetInteger(32873);
                            GL11.glBindTexture(3553, m);
                            GL11.glTexParameteri(3553, 10241, 9728);
                            GL11.glTexParameteri(3553, 10240, 9728);
                            GL11.glBindTexture(3553, n);
                            k = NanoVGGL3.nvglCreateImageFromHandle(l, m, 64, 64, 65568);
                            HEADS.put(m, k);
                        }
                    }
                }
            }
        } catch (Throwable throwable) {
        }

        if (k <= 0) {
            ClarityDraw.fillRRect(l, f, g, h, h, i, HudStyle.argb(HudStyle.accent(), j));
        } else {
            try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
                NanoVG.nvgImagePattern(l, f - h, g - h, h * 8.0F, h * 8.0F, 0.0F, k, j, nVGPaint);
                NanoVG.nvgBeginPath(l);
                NanoVG.nvgRoundedRect(l, f, g, h, h, i);
                NanoVG.nvgFillPaint(l, nVGPaint);
                NanoVG.nvgFill(l);
                NanoVG.nvgImagePattern(
                        l, f - h * 5.0F, g - h, h * 8.0F, h * 8.0F, 0.0F, k, j, nVGPaint);
                NanoVG.nvgBeginPath(l);
                NanoVG.nvgRoundedRect(l, f, g, h, h, i);
                NanoVG.nvgFillPaint(l, nVGPaint);
                NanoVG.nvgFill(l);
            }
        }
    }

    private static void dataShape(long l, float f, float g, float h, float i, boolean bl, float j) {
        NanoVG.nvgBeginPath(l);
        if (!bl && !(h <= i)) {
            float k = i - j;

            for (int m = 0; m < 64; m++) {
                double d = m * Math.PI * 2.0 / 64.0;
                float n = (float) Math.cos(d) * h;
                float o = (float) Math.sin(d) * h;
                float p = Math.abs(n);
                float q = Math.abs(o);
                if (j > 0.0F && p > k && q > k) {
                    float r = p - k;
                    float s = q - k;
                    float t = (float) Math.sqrt(r * r + s * s);
                    if (t > j) {
                        p = k + r * j / t;
                        q = k + s * j / t;
                    }
                } else {
                    p = Math.min(p, i);
                    q = Math.min(q, i);
                }

                n = Math.copySign(p, n);
                o = Math.copySign(q, o);
                if (m == 0) {
                    NanoVG.nvgMoveTo(l, f + n, g + o);
                } else {
                    NanoVG.nvgLineTo(l, f + n, g + o);
                }
            }

            NanoVG.nvgClosePath(l);
        } else {
            NanoVG.nvgCircle(l, f, g, Math.min(h, i));
        }
    }

    private static String biome(Minecraft minecraft, LocalPlayer localPlayer, long l) {
        if (l - biomeAt < 500000000L) {
            return biomeText;
        }

        biomeAt = l;

        try {
            String string =
                    minecraft.level.getBiome(localPlayer.blockPosition()).getRegisteredName();
            int i = string.indexOf(58);
            String string1 = i >= 0 ? string.substring(i + 1) : string;
            StringBuilder stringBuilder = new StringBuilder();

            for (String string2 : string1.split("_")) {
                if (!string2.isEmpty()) {
                    if (stringBuilder.length() > 0) {
                        stringBuilder.append(' ');
                    }

                    stringBuilder
                            .append(Character.toUpperCase(string2.charAt(0)))
                            .append(string2.substring(1));
                }
            }

            biomeText = stringBuilder.toString();
        } catch (Throwable throwable) {
            biomeText = "";
        }

        return biomeText;
    }

    public static boolean wantsFrame() {
        return Minimap.active();
    }

    private record Marker(
            float sx, float sy, int kind, Entity e, float dy, boolean edge, float dist) {}
}
