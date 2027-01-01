package dev.clarity.render.worldfx;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.clarity.render.Shader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import dev.clarity.WorldRenderEvent;
import dev.clarity.compat.HudVisibility;
import dev.clarity.render.PoseCapture;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.render.armor.ArmourSnap;
import dev.clarity.render.esp.ShaderEspRenderer;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.ClientAsset.Texture;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class GoreFx {
    private static final List<GoreFx.Active> active = new ArrayList<>();
    private static GoreFx.Active cutscene = null;
    private static boolean savedHideGui = false;
    private static final WorldRenderEvent.Listener LISTENER = (poseStack, f) -> renderAll();
    private static boolean listening = false;
    private static final Map<Long, Double> solidCache = new HashMap<>();
    private static long cacheAt = 0L;
    private static final MutableBlockPos CELL = new MutableBlockPos();
    private static final GoreSim.World WORLD =
            (i, j, k) -> {
                long l = (long) (i & 67108863) << 38 | (long) (k & 67108863) << 12 | j & 4095;
                Double double_ = (Double) solidCache.get(l);
                if (double_ != null) {
                    return double_;
                }

                double d = 0.0;

                try {
                    ClientLevel clientLevel = Minecraft.getInstance().level;
                    if (clientLevel != null) {
                        CELL.set(i, j, k);
                        BlockState blockState = clientLevel.getBlockState(CELL);
                        if (!blockState.isAir()) {
                            VoxelShape voxelShape = blockState.getCollisionShape(clientLevel, CELL);
                            if (!voxelShape.isEmpty()) {
                                d = Math.max(0.0625, Math.min(1.0, voxelShape.max(Axis.Y)));
                            }
                        }
                    }
                } catch (Throwable throwable) {
                }

                solidCache.put(l, d);
                return d;
            };
    private static final float[] axR = new float[3];
    private static final float[] axU = new float[3];
    private static final float[] axF = new float[3];

    private GoreFx() {}

    private static void listen(boolean bl) {
        if (bl != listening) {
            listening = bl;
            if (bl) {
                WorldRenderEvent.register(LISTENER);
            } else {
                WorldRenderEvent.unregister(LISTENER);
            }
        }
    }

    public static int kind(String string) {
        for (int i = 0; i < GoreShow.KILLS.length; i++) {
            if (GoreShow.KILLS[i].equalsIgnoreCase(string)) {
                return i;
            }
        }

        return -1;
    }

    public static boolean start(LivingEntity livingEntity, int i, GoreFx.Look look, boolean bl) {
        if (i < 0 || i >= GoreShow.KILLS.length) {
            return false;
        } else if (!(livingEntity instanceof AbstractClientPlayer abstractClientPlayer)) {
            return false;
        } else {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null && minecraft.level != null) {
                float[] f = new float[90];
                if (!PoseCapture.body(livingEntity, f)) {
                    return false;
                }

                int j = skinTexture(abstractClientPlayer);
                if (j <= 0) {
                    return false;
                }

                boolean bl1 = bl && cutscene == null && look.cutsceneCamera();
                GoreShow.Kind kind = GoreShow.Kind.values()[i];
                byte b = 15;
                boolean bl2 = f[2 * b + 12] < f[4 * b + 12] * 0.87F;
                int[][] k = PuppetRig.tex(bl2);
                Vec3 vec3 = livingEntity.position();
                double[] d = new double[] {vec3.x, vec3.y, vec3.z};
                double[] e = null;
                double g = 0.0;
                boolean bl3 = false;
                int l = 0;
                if (bl1) {
                    Vec3 vec31 = minecraft.player.position();
                    e = new double[] {vec31.x, vec31.y, vec31.z};
                    g = Math.toRadians(minecraft.player.getYRot());
                    l = skinTexture(minecraft.player);
                    bl3 = slimSkin(minecraft.player);
                    if (l <= 0) {
                        e = null;
                    }
                }

                long m = livingEntity.getId() * 2654435761L ^ System.nanoTime();
                ArmourSnap.Atlas atlas = ArmourSnap.atlas(livingEntity.getId(), j);
                ArmourSnap.Atlas atlas1 =
                        e != null ? ArmourSnap.atlas(minecraft.player.getId(), l) : null;
                GoreShow goreShow =
                        new GoreShow(
                                kind, m, f, k, d, livingEntity.getBbHeight(), e, g, bl3, atlas);
                goreShow.killerAtlas = atlas1;
                goreShow.sim.bloodAmount = look.blood();
                goreShow.sim.decals = look.stains();
                GoreFx.Active activex = new GoreFx.Active();
                activex.show = goreShow;
                activex.victimTex = atlas != null ? atlas.texture : j;
                activex.killerTex = atlas1 != null ? atlas1.texture : l;
                activex.victimAtlas = atlas;
                activex.killerAtlas = atlas1;
                activex.look = look;
                activex.last = System.nanoTime();
                activex.killerLayout = PuppetRig.tex(bl3);
                activex.light = 1.0F;

                try {
                    activex.light =
                            Math.max(
                                    0.15F,
                                    livingEntity
                                                    .level()
                                                    .getMaxLocalRawBrightness(
                                                            BlockPos.containing(
                                                                    vec3.x,
                                                                    vec3.y
                                                                            + livingEntity
                                                                                            .getBbHeight()
                                                                                    * 0.6,
                                                                    vec3.z))
                                            / 15.0F);
                } catch (Throwable throwable) {
                }

                activex.cutscene = goreShow.cutscene;
                synchronized (active) {
                    active.add(activex);

                    while (active.size() > 4) {
                        GoreFx.Active active1 = (GoreFx.Active) active.remove(0);
                        active1.close();
                        if (active1 == cutscene) {
                            endCutscene();
                        }
                    }
                }

                if (activex.cutscene && look.cutsceneCamera()) {
                    cutscene = activex;
                    activex.hadCamera = true;
                    savedHideGui = minecraft.gui.hud.isHidden();
                    HudVisibility.setHidden(true);
                }

                ShaderEspRenderer.hide(livingEntity.getId());
                BodyFx.markDying(livingEntity.getId());
                listen(true);
                return true;
            } else {
                return false;
            }
        }
    }

    public static void clear() {
        synchronized (active) {
            for (GoreFx.Active activex : (Iterable<GoreFx.Active>) active) {
                activex.close();
            }

            active.clear();
        }

        endCutscene();
        listen(false);
    }

    private static void endCutscene() {
        if (cutscene != null) {
            cutscene = null;

            try {
                HudVisibility.setHidden(savedHideGui);
            } catch (Throwable throwable) {
            }
        }
    }

    public static boolean cameraActive() {
        GoreFx.Active activex = cutscene;
        return activex != null
                && activex.show.cameraActive()
                && activex.show.camPos != null
                && System.nanoTime() - activex.last < 750000000L;
    }

    public static void tick() {
        GoreFx.Active activex = cutscene;
        if (activex != null) {
            Minecraft minecraft = Minecraft.getInstance();
            boolean bl = System.nanoTime() - activex.last > 750000000L;
            if (minecraft.level == null
                    || minecraft.player == null
                    || bl
                    || !activex.show.cameraActive()) {
                if (activex.show.cameraActive()) {
                    activex.hadCamera = false;
                }

                endCutscene();
                if (minecraft.level == null) {
                    synchronized (active) {
                        for (GoreFx.Active active1 : (Iterable<GoreFx.Active>) active) {
                            active1.close();
                        }

                        active.clear();
                    }
                }
            }
        }
    }

    public static Vec3 cameraPos() {
        double[] d = cutscene.show.camPos;
        return new Vec3(d[0], d[1], d[2]);
    }

    public static float cameraYaw() {
        return (float) cutscene.show.camYaw;
    }

    public static float cameraPitch() {
        return (float) cutscene.show.camPitch;
    }

    public static boolean hidesLocalPlayer() {
        return cameraActive();
    }

    public static boolean hides(Entity entity) {
        return entity != null && cameraActive() ? entity == Minecraft.getInstance().player : false;
    }

    public static GoreSim.World world() {
        long l = System.nanoTime();
        if (l - cacheAt > 500000000L) {
            solidCache.clear();
            cacheAt = l;
        }

        return WORLD;
    }

    public static int skinOf(AbstractClientPlayer abstractClientPlayer) {
        return skinTexture(abstractClientPlayer);
    }

    public static boolean slimOf(AbstractClientPlayer abstractClientPlayer) {
        return slimSkin(abstractClientPlayer);
    }

    static void renderAll() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            clear();
        } else {
            long l = System.nanoTime();
            if (l - cacheAt > 500000000L) {
                solidCache.clear();
                cacheAt = l;
            }

            ArrayList<GoreFx.Active> arrayList;
            synchronized (active) {
                active.removeIf(
                        active2 -> {
                            boolean bl1 = active2.show.finished();
                            if (bl1 && active2 == cutscene) {
                                endCutscene();
                            }

                            if (bl1) {
                                active2.close();
                            }

                            return bl1;
                        });
                if (active.isEmpty()) {
                    listen(false);
                    return;
                }

                arrayList = new ArrayList<>(active);
            }

            GoreFx.Active active1 = cutscene;
            if (active1 != null) {
                boolean bl =
                        active1.look.skipWhenHit()
                                && minecraft.player != null
                                && minecraft.player.hurtTime > 0;
                if (!active1.show.cameraActive() || bl || !active.contains(active1)) {
                    if (active1.show.cameraActive()) {
                        active1.hadCamera = false;
                    }

                    endCutscene();
                }
            }

            Vec3 vec3 = ClarityRenderUtils.getCameraPos();
            float[] f = CosmeticRender.sun();
            float g = CosmeticRender.day();
            float h = (float) (l / 1.0E9 % 3600.0);

            for (GoreFx.Active activex : (Iterable<GoreFx.Active>) arrayList) {
                double d = Math.min(0.05, (l - activex.last) / 1.0E9);
                activex.last = l;
                activex.show.update(d, WORLD);
                float i = activex.light;
                GoreFx.Look look = activex.look;
                Consumer<Shader> consumer =
                        shader -> {
                            shader.setUniform1i("uTex", 0);
                            shader.setUniform3f("uSun", f[0], f[1], f[2]);
                            shader.setUniform1f("uDay", g);
                            shader.setUniform1f("uLight", i);
                            shader.setUniform1f("uTime", h);
                            shader.setUniform3f(
                                    "uBlood",
                                    look.bloodCol()[0],
                                    look.bloodCol()[1],
                                    look.bloodCol()[2]);
                            shader.setUniform3f(
                                    "uGlow",
                                    look.glowCol()[0],
                                    look.glowCol()[1],
                                    look.glowCol()[2]);
                            shader.setUniform1f("uOpacity", 1.0F);
                            shader.setUniform1f("uStainFade", 0.0F);
                            shader.setUniform1f("uGlowAmt", 1.0F);
                        };
                double e = vec3.x;
                double j = vec3.y;
                double k = vec3.z;
                GoreShow goreShow = activex.show;
                WorldFx.begin();
                goreShow.emitVictim(e, j, k, WorldFx::vertex);
                WorldFx.flushTextured("gore", false, true, activex.victimTex, true, consumer);
                int m = activex.killerTex > 0 ? activex.killerTex : activex.victimTex;
                WorldFx.begin();
                if (activex.killerTex > 0) {
                    goreShow.emitKiller(activex.killerLayout, e, j, k, WorldFx::vertex);
                }

                goreShow.emitWeapon(e, j, k, WorldFx::vertex);
                WorldFx.flushTextured("gore", false, true, m, true, consumer);
                WorldFx.begin();
                goreShow.sim.emitStains(e, j, k, WorldFx::vertex);
                goreShow.sim.emitSinews(e, j, k, WorldFx::vertex);
                goreShow.sim.emitDrops(e, j, k, WorldFx::vertex);
                WorldFx.flushTextured("gore", false, false, activex.victimTex, true, consumer);
                if (activex.killerTex > 0) {
                    WorldFx.begin();
                    goreShow.emitAfterimages(activex.killerLayout, e, j, k, WorldFx::vertex);
                    WorldFx.flushTextured(
                            "gore", false, false, activex.killerTex, true, consumer);
                }

                WorldFx.begin();
                WorldFx.axes(axR, axU, axF);
                goreShow.emitSmoke(e, j, k, axR, axU, WorldFx::vertex);
                WorldFx.flushTextured("gore", false, false, m, true, consumer);
                WorldFx.begin();
                goreShow.emitGlow(e, j, k, WorldFx::vertex);
                WorldFx.flushTextured("gore", false, false, m, true, consumer);
                if (activex.hadCamera
                        && goreShow.fade > 0.003
                        && goreShow.real < goreShow.cutLength() + 0.5) {
                    WorldFx.begin();
                    blackout(Math.min(1.0, goreShow.fade));
                    WorldFx.flushTextured("gore", true, false, m, true, consumer);
                }
            }
        }
    }

    private static void blackout(double d) {
        float[] f = new float[3];
        float[] g = new float[3];
        float[] h = new float[3];
        WorldFx.axes(f, g, h);
        float i = 0.12F;
        float j = 4.0F;
        float[][] k = new float[4][];
        int[][] l = new int[][] {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};

        for (int m = 0; m < 4; m++) {
            k[m] =
                    new float[] {
                        h[0] * i + (f[0] * l[m][0] + g[0] * l[m][1]) * j,
                        h[1] * i + (f[1] * l[m][0] + g[1] * l[m][1]) * j,
                        h[2] * i + (f[2] * l[m][0] + g[2] * l[m][1]) * j
                    };
        }

        for (int n : new int[] {0, 1, 2, 0, 2, 3}) {
            WorldFx.vertex(
                    k[n][0], k[n][1], k[n][2], 0.0F, 0.0F, 0.5F, 1.0F, 0.5F, 9.0F, 0.0F, (float) d);
        }
    }

    static int skinTexture(AbstractClientPlayer abstractClientPlayer) {
        try {
            Texture texture = abstractClientPlayer.getSkin().body();
            if (texture == null) {
                return 0;
            }

            TextureHandle textureHandle =
                    Minecraft.getInstance().getTextureManager().getTexture(texture.texturePath());
            return textureHandle != null && textureHandle.textureView() != null
                    ? RawFramebufferUtil.getGlId(textureHandle.textureView().texture())
                    : 0;
        } catch (Throwable throwable) {
            return 0;
        }
    }

    static boolean slimSkin(AbstractClientPlayer abstractClientPlayer) {
        try {
            PlayerSkin playerSkin = abstractClientPlayer.getSkin();

            for (String string : new String[] {"model", "modelType"}) {
                try {
                    Object object = playerSkin.getClass().getMethod(string).invoke(playerSkin);
                    if (object != null) {
                        return String.valueOf(object).toLowerCase(Locale.ROOT).contains("slim");
                    }
                } catch (NoSuchMethodException noSuchMethodException) {
                }
            }
        } catch (Throwable throwable) {
        }

        return false;
    }

    private static final class Active {
        GoreShow show;
        int victimTex;
        int killerTex;
        int[][] killerLayout;
        ArmourSnap.Atlas victimAtlas;
        ArmourSnap.Atlas killerAtlas;
        float light;
        GoreFx.Look look;
        long last;
        boolean cutscene;
        boolean hadCamera;

        void close() {
            if (this.victimAtlas != null) {
                this.victimAtlas.close();
            }

            if (this.killerAtlas != null) {
                this.killerAtlas.close();
            }
        }
    }

    public record Look(
            float blood,
            float[] bloodCol,
            boolean stains,
            float[] glowCol,
            boolean cutsceneCamera,
            boolean skipWhenHit) {}
}
