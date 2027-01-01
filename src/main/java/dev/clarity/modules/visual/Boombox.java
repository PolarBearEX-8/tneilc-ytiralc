package dev.clarity.modules.visual;

import dev.clarity.render.Shader;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import java.nio.charset.StandardCharsets;
import dev.clarity.WorldRenderEvent;
import dev.clarity.audio.AudioDemand;
import dev.clarity.audio.BeatAnalyzer;
import dev.clarity.media.MediaBridge;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.visual.cosmetics.Attach;
import dev.clarity.render.EnvProbe;
import dev.clarity.render.PoseCapture;
import dev.clarity.render.ShaderWarmup;
import dev.clarity.render.light.LightBus;
import dev.clarity.render.worldfx.CosmeticRender;
import dev.clarity.render.worldfx.GoreFx;
import dev.clarity.render.worldfx.WeaponMesh;
import dev.clarity.render.worldfx.WorldFx;
import dev.clarity.util.ClarityRenderUtils;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

public class Boombox extends ModuleBase {
    private static Boombox instance;
    private static final int MAX = 40;
    private static final float LIFE = 2.3F;
    private final Boombox.Note[] notes = new Boombox.Note[40];
    private final WorldRenderEvent.Listener renderListener = this::onWorldRender;
    private final AudioDemand.Frame audio = new AudioDemand.Frame();
    private final float[] camR = new float[3];
    private final float[] camU = new float[3];
    private final float[] camF = new float[3];
    private boolean registered;
    private long lastNanos;
    private double clock;
    private float nextNote;
    private float bounce;
    private float lightWait;
    private int side;

    public Boombox() {
        super("Boombox", "Visual");
        instance = this;

        for (int i = 0; i < 40; i++) {
            this.notes[i] = new Boombox.Note();
        }

        if (this.isEnabled()) {
            this.listen(true);
        }
    }

    public static boolean wantsMedia() {
        return instance != null && instance.isEnabled();
    }

    @Override
    public void onEnable() {
        this.listen(true);
        MediaBridge.ensureStarted();
    }

    @Override
    public void onDisable() {
        this.listen(false);

        for (Boombox.Note note : this.notes) {
            note.live = false;
        }

        boolean bl =
                MusicPlayer.INSTANCE != null && MusicPlayer.INSTANCE.isEnabled()
                        || Lyrics.active()
                        || DynamicIsland.wantsMedia();
        if (!bl) {
            MediaBridge.stop();
        }
    }

    private void listen(boolean bl) {
        if (bl != this.registered) {
            this.registered = bl;
            if (bl) {
                WorldRenderEvent.register(this.renderListener);
            } else {
                WorldRenderEvent.unregister(this.renderListener);
            }
        }
    }

    @Override
    public void onTick() {
        MediaBridge.ensureStarted();
        if (this.playing() && (Boolean) this.getSetting("Bounce", true)) {
            AudioDemand.want(1.0F);
        }
    }

    private boolean playing() {
        if ("Always".equals(this.getSetting("Play Notes", "With Music"))) {
            return true;
        }

        MediaBridge.Snapshot snapshot = MediaBridge.get();
        return snapshot != null && snapshot.active && snapshot.playing;
    }

    private void onWorldRender(PoseStack poseStack, float f) {
        if (this.isEnabled()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.level != null
                    && minecraft.player != null
                    && !minecraft.player.isSpectator()
                    && !minecraft.player.isInvisible()) {
                if (!GoreFx.hidesLocalPlayer() && WeaponMesh.BOOMBOX.ready()) {
                    long l = System.nanoTime();
                    float g =
                            this.lastNanos == 0L
                                    ? 0.016F
                                    : Math.min(0.05F, (float) (l - this.lastNanos) / 1.0E9F);
                    this.lastNanos = l;
                    this.clock = (this.clock + g) % 3600.0;
                    LocalPlayer localPlayer = minecraft.player;
                    float h =
                            localPlayer.yBodyRotO
                                    + (localPlayer.yBodyRot - localPlayer.yBodyRotO) * f;
                    float i = localPlayer.xRotO + (localPlayer.getXRot() - localPlayer.xRotO) * f;
                    Attach.Subject subject =
                            new Attach.Subject(
                                    localPlayer.xOld + (localPlayer.getX() - localPlayer.xOld) * f,
                                    localPlayer.yOld + (localPlayer.getY() - localPlayer.yOld) * f,
                                    localPlayer.zOld + (localPlayer.getZ() - localPlayer.zOld) * f,
                                    h,
                                    h,
                                    i,
                                    localPlayer.getBbHeight(),
                                    localPlayer.isCrouching(),
                                    localPlayer.isSwimming(),
                                    localPlayer.isFallFlying(),
                                    1.0);
                    Attach.Frame frame = PoseCapture.frame(localPlayer, Attach.BACK, subject);
                    boolean bl = this.playing();
                    float j = 0.0F;
                    if (bl && (Boolean) this.getSetting("Bounce", true)) {
                        if (BeatAnalyzer.hasAudio()) {
                            this.audio.reactivity = 0.9F;
                            AudioDemand.sample(this.audio, this.clock, 0.0F);
                            j = this.audio.bass;
                        } else {
                            j =
                                    0.5F
                                            * (float)
                                                    Math.pow(
                                                            0.5
                                                                    + 0.5
                                                                            * Math.cos(
                                                                                    this.clock
                                                                                            * Math
                                                                                                    .PI
                                                                                            * 4.0),
                                                            6.0);
                        }
                    }

                    this.bounce =
                            this.bounce
                                    + (Math.min(1.0F, j) - this.bounce)
                                            * (1.0F - (float) Math.exp(-g * 22.0F));
                    float k = 0.62F * Math.max(0.4F, (Float) this.getSetting("Size", 1.0F));
                    float m = 1.0F + 0.055F * this.bounce;
                    double d = 0.135 * k;
                    Attach.Frame frame1 =
                            frame.shifted(
                                    0.0,
                                    -0.17 + ((Float) this.getSetting("Height", 0.0F)).floatValue(),
                                    -(d
                                            + 0.015
                                            + ((Float) this.getSetting("Distance", 0.0F))
                                                    .floatValue()));
                    Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                    double e =
                            Math.toRadians(((Float) this.getSetting("Tilt", 0.0F)).floatValue());
                    double n = Math.cos(e);
                    double o = Math.sin(e);
                    double[] p =
                            new double[] {
                                -frame1.rx * n + frame1.ux * o,
                                -frame1.ry * n + frame1.uy * o,
                                -frame1.rz * n + frame1.uz * o
                            };
                    double[] q =
                            new double[] {
                                frame1.rx * o + frame1.ux * n,
                                frame1.ry * o + frame1.uy * n,
                                frame1.rz * o + frame1.uz * n
                            };
                    double[] r = new double[] {frame1.fx, frame1.fy, frame1.fz};
                    float s = k * m;
                    float[] t =
                            new float[] {
                                (float) p[0] * s,
                                (float) p[1] * s,
                                (float) p[2] * s,
                                0.0F,
                                (float) q[0] * s,
                                (float) q[1] * s,
                                (float) q[2] * s,
                                0.0F,
                                (float) r[0] * s,
                                (float) r[1] * s,
                                (float) r[2] * s,
                                0.0F,
                                (float) (frame1.ox - vec3.x),
                                (float) (frame1.oy - vec3.y),
                                (float) (frame1.oz - vec3.z),
                                1.0F
                            };
                    boolean bl1 =
                            minecraft.options.getCameraType().isFirstPerson()
                                    && !Freecam.isActive();
                    if (!bl1) {
                        this.drawBox(minecraft, t);
                    }

                    if ((Boolean) this.getSetting("Music Notes", true)) {
                        this.stepNotes(g, bl, frame1, p, q, r, s, vec3);
                    } else {
                        for (Boombox.Note note : this.notes) {
                            note.live = false;
                        }
                    }
                }
            }
        }
    }

    private void drawBox(Minecraft minecraft, float[] f) {
        float g = 1.0F;

        try {
            g =
                    Math.max(
                            0.15F,
                            minecraft.level.getMaxLocalRawBrightness(
                                            minecraft.player.blockPosition().above())
                                    / 15.0F);
        } catch (Throwable throwable) {
        }

        float h = g;
        float i = CosmeticRender.day();
        float j = Math.max(0.0F, Math.min(2.0F, (Float) this.getSetting("Shine", 1.0F)));
        float[] k = CosmeticRender.sun();
        boolean bl = (Boolean) this.getSetting("Natural Colors", true);
        boolean bl1 = (Boolean) this.getSetting("Fullbright", false);
        float[] l = this.color("Color", "#E8B93C");
        EnvProbe.ensure();
        int m = EnvProbe.texture();
        WeaponMesh weaponMesh = WeaponMesh.BOOMBOX;
        WorldFx.drawMesh(
                "karambit",
                weaponMesh.vao(),
                weaponMesh.count(),
                weaponMesh.texture(),
                weaponMesh.sampler(),
                m,
                EnvProbe.sampler(),
                true,
                shader -> {
                    shader.setUniform1i("uTex", 0);
                    shader.setUniform3f("uSun", k[0], k[1], k[2]);
                    shader.setUniform1f("uDay", i);
                    shader.setUniform1f("uLight", h);
                    shader.setUniform1f("uStudio", 0.0F);
                    shader.setUniform1f("uShine", j);
                    shader.setUniform1f("uMetal", 0.15F);
                    shader.setUniform1f("uFull", bl1 ? 1.0F : 0.0F);
                    shader.setUniform1f("uOpacity", 1.0F);
                    shader.setUniform3f("uTint", l[0], l[1], l[2]);
                    shader.setUniform1f("uTintAmt", bl ? 0.0F : 1.0F);
                    EnvProbe.touch();
                    shader.setUniform1i("uEnv", 1);
                    shader.setUniform1f("uEnvOn", m != 0 ? 1.0F : 0.0F);
                    shader.setUniformMatrix4f("uModel", f);
                });
    }

    private float[] color(String string, String string1) {
        return CosmeticRender.rgb(
                ThemeColors.flashRgb(
                        this.getSetting(string, string1),
                        Integer.parseInt(string1.substring(1), 16)));
    }

    private float[] noteColor(Boombox.Note note, float[] f, float[] g, boolean bl) {
        if (bl) {
            return CosmeticRender.rgb(
                    Color.HSBtoRGB((note.hue + (float) this.clock * 0.12F) % 1.0F, 0.62F, 1.0F)
                            & 16777215);
        }

        float h = note.hue;
        return new float[] {
            f[0] + (g[0] - f[0]) * h, f[1] + (g[1] - f[1]) * h, f[2] + (g[2] - f[2]) * h
        };
    }

    private void stepNotes(
            float f,
            boolean bl,
            Attach.Frame frame,
            double[] d,
            double[] e,
            double[] g,
            float h,
            Vec3 vec3) {
        String string = (String) this.getSetting("Note Colors", "Theme");
        boolean bl1 = "Rainbow".equals(string);
        boolean bl2 = "Theme".equals(string);
        float[] i =
                bl2
                        ? CosmeticRender.rgb(ThemeColors.getAccentRgb())
                        : this.color("Note Color", "#7AA2F7");
        float[] j =
                bl2
                        ? CosmeticRender.rgb(ThemeColors.getAccent2Rgb())
                        : this.color("Second Note Color", "#C77DFF");
        float k = Math.max(0.2F, (Float) this.getSetting("Note Speed", 1.0F));
        float l = (Float) this.getSetting("Note Size", 1.0F);
        this.nextNote = this.nextNote - f * (1.0F + 0.8F * this.bounce);
        this.lightWait -= f;
        if (bl && this.nextNote <= 0.0F) {
            this.nextNote =
                    (0.24F + 0.16F * (float) Math.random())
                            / Math.max(0.2F, (Float) this.getSetting("Note Amount", 1.0F));

            for (Boombox.Note note : this.notes) {
                if (!note.live) {
                    this.side = -this.side == 0 ? 1 : -this.side;
                    double m = this.side * 0.255 * h;
                    double o = -0.06 * h;
                    double q = -0.15 * h;
                    note.x = frame.ox + d[0] * m + e[0] * o + g[0] * q;
                    note.y = frame.oy + d[1] * m + e[1] * o + g[1] * q;
                    note.z = frame.oz + d[2] * m + e[2] * o + g[2] * q;
                    float s = 0.34F + 0.22F * (float) Math.random();
                    float t = this.side * (0.1F + 0.2F * (float) Math.random());
                    note.vx = (float) (-g[0] * s + d[0] * t);
                    note.vy = 0.26F + 0.18F * (float) Math.random();
                    note.vz = (float) (-g[2] * s + d[2] * t);
                    note.age = 0.0F;
                    note.life = 2.3F * (0.8F + 0.4F * (float) Math.random());
                    note.seed = (float) Math.random() * 40.0F;
                    note.size = 0.085F + 0.035F * (float) Math.random();
                    note.type = (int) (Math.random() * 3.0);
                    note.hue = (float) Math.random();
                    note.live = true;
                    if (this.lightWait <= 0.0F && (Boolean) this.getSetting("Light Up Surroundings", true)) {
                        this.lightWait = 0.22F;
                        float[] u = this.noteColor(note, i, j, bl1);
                        float v = Math.max(0.0F, (Float) this.getSetting("Light Strength", 1.0F));
                        LightBus.emit(
                                7,
                                note.x + note.vx * 0.6,
                                note.y + 0.1,
                                note.z + note.vz * 0.6,
                                new float[] {u[0] * v, u[1] * v, u[2] * v});
                    }
                    break;
                }
            }
        }

        WorldFx.axes(this.camR, this.camU, this.camF);
        WorldFx.begin();

        for (Boombox.Note note1 : this.notes) {
            if (note1.live) {
                note1.age += f * k;
                if (note1.age >= note1.life) {
                    note1.live = false;
                } else {
                    float bg = (float) Math.exp(-f * k * 0.9F);
                    note1.x = note1.x + note1.vx * f * k;
                    note1.y = note1.y + note1.vy * f * k;
                    note1.z = note1.z + note1.vz * f * k;
                    note1.vx *= bg;
                    note1.vz *= bg;
                    float n = note1.age / note1.life;
                    float bh = Math.min(1.0F, note1.age / 0.22F);
                    float p = Math.min(1.0F, (1.0F - n) / 0.35F);
                    float bi = (float) Math.sin(note1.age * 2.6F + note1.seed);
                    float r = p * p * (3.0F - 2.0F * p);
                    float bj =
                            note1.size
                                    * l
                                    * (1.0F - (1.0F - bh) * (1.0F - bh) * (1.0F - bh))
                                    * 1.9F;
                    float bk = 0.26F * bi;
                    float bm = (float) (note1.x - vec3.x) + this.camR[0] * bi * 0.035F;
                    float bn = (float) (note1.y - vec3.y) + this.camR[1] * bi * 0.035F;
                    float w = (float) (note1.z - vec3.z) + this.camR[2] * bi * 0.035F;
                    float x = (float) Math.cos(bk) * bj;
                    float y = (float) Math.sin(bk) * bj;
                    float[] z = this.noteColor(note1, i, j, bl1);

                    for (int ba = 0; ba < 6; ba++) {
                        float bb = ba != 1 && ba != 2 && ba != 4 ? -1.0F : 1.0F;
                        float bc = ba != 2 && ba != 4 && ba != 5 ? -1.0F : 1.0F;
                        float bd = bb * x - bc * y;
                        float be = bb * y + bc * x;
                        WorldFx.vertex(
                                bm + this.camR[0] * bd + this.camU[0] * be,
                                bn + this.camR[1] * bd + this.camU[1] * be,
                                w + this.camR[2] * bd + this.camU[2] * be,
                                bb,
                                bc,
                                z[0],
                                z[1],
                                z[2],
                                r,
                                note1.type,
                                note1.seed);
                    }
                }
            }
        }

        if (!WorldFx.isEmpty()) {
            float bf =
                    this.getSetting("Glow", true)
                            ? Math.max(0.0F, (Float) this.getSetting("Glow Strength", 1.0F))
                            : 0.0F;
            WorldFx.flush("musicnote", false, shader -> shader.setUniform1f("uGlow", bf));
        }
    }

    @Override
    public void warmup(ShaderWarmup.Plan plan) {
        plan.task(WeaponMesh.BOOMBOX::ready);
        plan.program("worldfx", "karambit");
        plan.flush("musicnote", false, false);
    }

    private static final class Note {
        double x;
        double y;
        double z;
        float vx;
        float vy;
        float vz;
        float age;
        float life;
        float seed;
        float size;
        float hue;
        int type;
        boolean live;
    }
}
