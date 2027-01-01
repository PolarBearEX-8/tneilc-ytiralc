package dev.clarity.modules.visual;

import java.util.ArrayList;
import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentLinkedQueue;
import dev.clarity.PerPacketEvents;
import dev.clarity.WorldRenderEvent;
import dev.clarity.event.EventPacketReceive;
import dev.clarity.modules.ModuleBase;
import dev.clarity.render.CrystalRenderer;
import dev.clarity.util.ClaritySounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.phys.Vec3;

public class CrystalView extends ModuleBase {
    public static CrystalView INSTANCE;
    public final Map<Integer, CrystalView.Track> tracks = new HashMap<>();
    public final List<CrystalView.Pop> pops = new ArrayList<>();
    private final ConcurrentLinkedQueue<CrystalView.Boom> explosions = new ConcurrentLinkedQueue<>();
    private final List<CrystalView.Recent> recent = new ArrayList<>();
    private static final long RECENT_NANOS = 1000000000L;
    private static final long UNPOP_NANOS = 450000000L;
    private final WorldRenderEvent.Listener listener = this::onRender;
    private boolean registered = false;
    private boolean firstFrame = true;

    public CrystalView() {
        super("Crystal View", "Visual");
        INSTANCE = this;
        PerPacketEvents.register(this::onPacket);
        if (this.isEnabled()) {
            this.onEnable();
        }
    }

    public boolean glass() {
        return !"Vanilla".equals(this.getSetting("Style", "Glass"));
    }

    public static boolean active() {
        CrystalView crystalView = INSTANCE;
        return crystalView != null && crystalView.isEnabled() && crystalView.glass();
    }

    public static boolean isCrystalExplosion(double d, double e, double f) {
        CrystalView crystalView = INSTANCE;
        Minecraft minecraft = Minecraft.getInstance();
        if (crystalView != null && minecraft.level != null) {
            double g = 6.25;

            for (CrystalView.Track track : crystalView.tracks.values()) {
                if (track.entity.distanceToSqr(d, e, f) < 6.25) {
                    return true;
                }
            }

            long m = System.nanoTime();
            int i = 0;

            for (int j = crystalView.recent.size(); i < j; i++) {
                CrystalView.Recent recentx = (CrystalView.Recent) crystalView.recent.get(i);
                double h = recentx.x - d;
                double k = recentx.y - e;
                double l = recentx.z - f;
                if (m - recentx.nanos < 800000000L && h * h + k * k + l * l < 6.25) {
                    return true;
                }
            }

            for (Entity entity : minecraft.level.entitiesForRendering()) {
                if (entity instanceof EndCrystal && entity.distanceToSqr(d, e, f) < 6.25) {
                    return true;
                }
            }

            return false;
        } else {
            return false;
        }
    }

    public static boolean hideParticlesAt(double d, double e, double f) {
        CrystalView crystalView = INSTANCE;
        return crystalView != null
                        && crystalView.isEnabled()
                        && crystalView.getSetting("Hide Vanilla Particles", true)
                ? isCrystalExplosion(d, e, f)
                : false;
    }

    @Override
    public void onEnable() {
        if (!this.registered) {
            WorldRenderEvent.register(this.listener);
            this.registered = true;
        }

        this.firstFrame = true;
    }

    @Override
    public void onDisable() {
        if (this.registered) {
            WorldRenderEvent.unregister(this.listener);
            this.registered = false;
        }

        this.tracks.clear();
        this.pops.clear();
        this.recent.clear();
        this.explosions.clear();
    }

    private void onPacket(EventPacketReceive eventPacketReceive) {
        if (this.isEnabled()) {
            if (eventPacketReceive.getPacket()
                    instanceof ClientboundExplodePacket clientboundExplodePacket) {
                Vec3 vec3 = clientboundExplodePacket.center();
                this.explosions.add(
                        new CrystalView.Boom(vec3.x, vec3.y, vec3.z, System.nanoTime()));
            }
        }
    }

    private void onRender(PoseStack poseStack, float f) {
        Minecraft minecraft = Minecraft.getInstance();
        if (this.isEnabled() && minecraft.level != null && minecraft.player != null) {
            long l = System.nanoTime();
            boolean bl = !this.firstFrame && (Boolean) this.getSetting("Spawn Animation", true);

            for (CrystalView.Track track : this.tracks.values()) {
                track.seen = false;
            }

            for (Entity entity : minecraft.level.entitiesForRendering()) {
                if (entity instanceof EndCrystal endCrystal) {
                    CrystalView.Track track1 =
                            (CrystalView.Track) this.tracks.get(endCrystal.getId());
                    if (track1 == null || track1.entity != endCrystal) {
                        track1 = new CrystalView.Track(endCrystal, l, bl);
                        this.tracks.put(endCrystal.getId(), track1);
                    }

                    track1.seen = true;
                    double d = Mth.lerp(f, endCrystal.xo, endCrystal.getX());
                    double e = Mth.lerp(f, endCrystal.yo, endCrystal.getY());
                    double g = Mth.lerp(f, endCrystal.zo, endCrystal.getZ());
                    track1.age = endCrystal.time + f;
                    track1.fx = d;
                    track1.fy = e;
                    track1.fz = g;
                    if (track1.popped
                            && !endCrystal.isRemoved()
                            && l - track1.popNanos > 450000000L) {
                        track1.popped = false;
                    }
                }
            }

            this.firstFrame = false;

            CrystalView.Boom boom;
            while ((boom = (CrystalView.Boom) this.explosions.poll()) != null) {
                if (!this.absorbByRecent(boom)) {
                    CrystalView.Track track3 = null;
                    double k = 1.0;

                    for (CrystalView.Track track2 : this.tracks.values()) {
                        if (!track2.popped && track2.bornNanos <= boom.nanos()) {
                            double n = track2.fx - boom.x();
                            double o = track2.fy - boom.y();
                            double h = track2.fz - boom.z();
                            double i = n * n + o * o + h * h;
                            if (i < k) {
                                k = i;
                                track3 = track2;
                            }
                        }
                    }

                    if (track3 != null) {
                        this.pop(track3, l, true);
                    }
                }
            }

            Iterator<CrystalView.Track> iterator = this.tracks.values().iterator();

            while (iterator.hasNext()) {
                CrystalView.Track track4 = (CrystalView.Track) iterator.next();
                if (!track4.seen || track4.entity.isRemoved()) {
                    RemovalReason removalReason = track4.entity.getRemovalReason();
                    boolean bl1 =
                            removalReason == RemovalReason.UNLOADED_TO_CHUNK
                                    || removalReason == RemovalReason.UNLOADED_WITH_PLAYER
                                    || removalReason == RemovalReason.CHANGED_DIMENSION;
                    if (!track4.popped
                            && !bl1
                            && minecraft.player.distanceToSqr(track4.fx, track4.fy, track4.fz)
                                    < 16384.0) {
                        this.pop(track4, l, false);
                    }

                    iterator.remove();
                }
            }

            float j = this.popDuration();
            long m = (long) (j * 1.0E9);
            this.pops.removeIf(pop -> l - pop.nanos > m);
            this.recent.removeIf(recent -> l - recent.nanos > 1000000000L);
            CrystalRenderer.draw(this, l);
        } else {
            this.tracks.clear();
            this.pops.clear();
            this.recent.clear();
        }
    }

    private boolean absorbByRecent(CrystalView.Boom boom) {
        CrystalView.Recent recentx = null;
        double d = 1.0;
        int i = 0;

        for (int j = this.recent.size(); i < j; i++) {
            CrystalView.Recent recent1 = (CrystalView.Recent) this.recent.get(i);
            if (!recent1.claimed && recent1.nanos <= boom.nanos() + 50000000L) {
                double e = recent1.x - boom.x();
                double f = recent1.y - boom.y();
                double g = recent1.z - boom.z();
                double h = e * e + f * f + g * g;
                if (h < d) {
                    d = h;
                    recentx = recent1;
                }
            }
        }

        if (recentx == null) {
            return false;
        }

        recentx.claimed = true;
        return true;
    }

    private void pop(CrystalView.Track track, long l, boolean bl) {
        track.popped = true;
        track.popNanos = l;
        this.recent.add(new CrystalView.Recent(track.fx, track.fy, track.fz, l, bl));
        if (this.afterimage()) {
            this.pops.add(new CrystalView.Pop(track, l));
        }

        this.playPopSound(track.fx, track.fy, track.fz);
    }

    private void playPopSound(double d, double e, double f) {
        String string = (String) this.getSetting("Pop Sound", "Shatter");

        SoundEvent soundEvent =
                switch (string) {
                    case "Shatter" ->
                            ClaritySounds.raw("kill.shatter");
                    case "Crystal" ->
                            ClaritySounds.raw("hit.crystal");
                    case "Glass" ->
                            ClaritySounds.raw("hit.glass2");
                    case "Kill Pop" ->
                            ClaritySounds.raw("kill.killpop");
                    case "Chime" ->
                            SoundEvents.AMETHYST_BLOCK_RESONATE;
                    case "Amethyst" ->
                            (SoundEvent)
                                    (SoundEvents.AMETHYST_CLUSTER.breakSound())
                                            .map(Holder::value)
                                            .orElse(null);
                    default -> null;
                };
        if (soundEvent != null) {
            Minecraft minecraft = Minecraft.getInstance();
            float h = (Float) this.getSetting("Volume", 1.0F);
            float g = 0.94F + (float) Math.random() * 0.12F;
            minecraft.level.playLocalSound(d, e, f, soundEvent, SoundSource.BLOCKS, h, g, false);
        }
    }

    public static boolean shouldMute(SoundInstance soundInstance) {
        CrystalView crystalView = INSTANCE;
        if (crystalView != null
                && crystalView.isEnabled()
                && (Boolean) crystalView.getSetting("Mute Vanilla Boom", false)) {
            try {
                return !"entity.generic.explode".equals(soundInstance.getIdentifier().getPath())
                        ? false
                        : isCrystalExplosion(
                                soundInstance.getX(), soundInstance.getY(), soundInstance.getZ());
            } catch (Throwable throwable) {
                return false;
            }
        } else {
            return false;
        }
    }

    public String colorMode() {
        return (String) this.getSetting("Color Mode", "Theme");
    }

    public String color() {
        return (String) this.getSetting("Color", "#7AA2F7");
    }

    public String color2() {
        return (String) this.getSetting("Second Colour", "#3D59A1");
    }

    public float size() {
        return (Float) this.getSetting("Size", 1.0F);
    }

    public float glow() {
        return (Float) this.getSetting("Glow", 1.0F);
    }

    public boolean walls() {
        return (Boolean) this.getSetting("Through Walls", false);
    }

    public boolean spawnAnimation() {
        return (Boolean) this.getSetting("Spawn Animation", true);
    }

    public boolean afterimage() {
        return (Boolean) this.getSetting("Afterimage", true);
    }

    public float popDuration() {
        return (Float) this.getSetting("Afterimage Time", 0.7F);
    }

    private record Boom(double x, double y, double z, long nanos) {}

    public static final class Pop {
        public final double fx;
        public final double fy;
        public final double fz;
        public final long nanos;
        public final float seed;
        public final float age;

        Pop(CrystalView.Track track, long l) {
            this.fx = track.fx;
            this.fy = track.fy;
            this.fz = track.fz;
            this.nanos = l;
            this.seed = track.seed;
            this.age = track.age;
        }
    }

    private static final class Recent {
        final double x;
        final double y;
        final double z;
        final long nanos;
        boolean claimed;

        Recent(double d, double e, double f, long l, boolean bl) {
            this.x = d;
            this.y = e;
            this.z = f;
            this.nanos = l;
            this.claimed = bl;
        }
    }

    public static final class Track {
        public EndCrystal entity;
        public long spawnNanos;
        public double fx;
        public double fy;
        public double fz;
        public float age;
        public boolean popped;
        public boolean seen;
        public long popNanos;
        public final long bornNanos;
        public final float seed;

        Track(EndCrystal endCrystal, long l, boolean bl) {
            this.entity = endCrystal;
            this.bornNanos = l;
            this.spawnNanos = bl ? l : l - 10000000000L;
            this.seed = (float) (endCrystal.getId() * 0.618034 % 1.0);
        }
    }
}
