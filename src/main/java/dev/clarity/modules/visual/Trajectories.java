package dev.clarity.modules.visual;

import java.util.ArrayList;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import dev.clarity.WorldRenderEvent;
import dev.clarity.config.ClarityConfig;
import dev.clarity.modules.ModuleBase;
import dev.clarity.render.Shader;
import dev.clarity.render.trajectory.TrajectorySim;
import dev.clarity.render.worldfx.WorldFx;
import dev.clarity.util.ClarityRenderUtils;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TraceableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class Trajectories extends ModuleBase {
    public static Trajectories INSTANCE;
    private final WorldRenderEvent.Listener renderListener = this::onWorldRender;
    private boolean listenerRegistered = false;
    private static final Map<String, Trajectories.Kind> KINDS =
            Map.ofEntries(
                    Map.entry(
                            "arrow",
                            new Trajectories.Kind("Arrows", TrajectorySim.Phys.ARROW, 16049077, 0)),
                    Map.entry(
                            "spectral_arrow",
                            new Trajectories.Kind("Arrows", TrajectorySim.Phys.ARROW, 16769357, 0)),
                    Map.entry(
                            "trident",
                            new Trajectories.Kind("Tridents", TrajectorySim.Phys.TRIDENT, 5105919, 0)),
                    Map.entry(
                            "ender_pearl",
                            new Trajectories.Kind(
                                    "Ender Pearls", TrajectorySim.Phys.THROWN, 3135910, 0)),
                    Map.entry(
                            "snowball",
                            new Trajectories.Kind(
                                    "Snowballs & Eggs", TrajectorySim.Phys.THROWN, 15267071, 0)),
                    Map.entry(
                            "egg",
                            new Trajectories.Kind(
                                    "Snowballs & Eggs", TrajectorySim.Phys.THROWN, 16771512, 0)),
                    Map.entry(
                            "blue_egg",
                            new Trajectories.Kind(
                                    "Snowballs & Eggs", TrajectorySim.Phys.THROWN, 12114175, 0)),
                    Map.entry(
                            "brown_egg",
                            new Trajectories.Kind(
                                    "Snowballs & Eggs", TrajectorySim.Phys.THROWN, 14727306, 0)),
                    Map.entry(
                            "llama_spit",
                            new Trajectories.Kind("Snowballs & Eggs", TrajectorySim.Phys.SPIT, 15592928, 0)),
                    Map.entry(
                            "splash_potion",
                            new Trajectories.Kind("Potions", TrajectorySim.Phys.POTION, 16735432, 1)),
                    Map.entry(
                            "lingering_potion",
                            new Trajectories.Kind("Potions", TrajectorySim.Phys.POTION, 16735432, 2)),
                    Map.entry(
                            "potion",
                            new Trajectories.Kind("Potions", TrajectorySim.Phys.POTION, 16735432, 1)),
                    Map.entry(
                            "experience_bottle",
                            new Trajectories.Kind(
                                    "Experience Bottles", TrajectorySim.Phys.BOTTLE, 10288988, 0)),
                    Map.entry(
                            "wind_charge",
                            new Trajectories.Kind(
                                    "Wind Charges", TrajectorySim.Phys.STRAIGHT, 12448511, 0)),
                    Map.entry(
                            "breeze_wind_charge",
                            new Trajectories.Kind(
                                    "Wind Charges", TrajectorySim.Phys.STRAIGHT, 12448511, 0)),
                    Map.entry(
                            "fireball",
                            new Trajectories.Kind(
                                    "Fireballs", TrajectorySim.Phys.STRAIGHT, 16742938, 0)),
                    Map.entry(
                            "small_fireball",
                            new Trajectories.Kind(
                                    "Fireballs", TrajectorySim.Phys.STRAIGHT, 16751162, 0)),
                    Map.entry(
                            "dragon_fireball",
                            new Trajectories.Kind(
                                    "Fireballs", TrajectorySim.Phys.STRAIGHT, 13651455, 0)),
                    Map.entry(
                            "wither_skull",
                            new Trajectories.Kind(
                                    "Fireballs", TrajectorySim.Phys.STRAIGHT, 10132138, 0)));
    private static final Map<EntityType, Trajectories.Kind> KIND_CACHE = new HashMap<>();
    private final Map<Integer, Trajectories.Track> tracks = new HashMap<>();
    private final Trajectories.McWorld world = new Trajectories.McWorld();
    private final TrajectorySim.Path aimPath = new TrajectorySim.Path();
    private final Trajectories.McWorld aimWorld = new Trajectories.McWorld();
    private static final long START = System.nanoTime();
    private static final int SUB = 3;
    private float[] sx = new float[256];
    private float[] sy = new float[256];
    private float[] sz = new float[256];
    private float[] sd = new float[256];
    private double[] qx = new double[128];
    private double[] qy = new double[128];
    private double[] qz = new double[128];
    private final List<Trajectories.Draw> draws = new ArrayList<>();
    private final float[] axR = new float[3];
    private final float[] axU = new float[3];
    private final float[] axF = new float[3];
    private volatile Trajectories.S settings;

    public Trajectories() {
        super(migrate(), "Visual");
        INSTANCE = this;
        if (this.isEnabled()) {
            this.registerListener();
        }
    }

    @Override
    public void onEnable() {
        this.registerListener();
    }

    @Override
    public void onDisable() {
        this.unregisterListener();
        this.tracks.clear();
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

    private static Trajectories.Kind kindOf(Entity entity) {
        var entityType = entity.getType();
        if (KIND_CACHE.containsKey(entityType)) {
            return (Trajectories.Kind) KIND_CACHE.get(entityType);
        }

        Trajectories.Kind kind = null;

        try {
            kind =
                    (Trajectories.Kind)
                            KINDS.get(BuiltInRegistries.ENTITY_TYPE.getKey(entityType).getPath());
        } catch (Throwable throwable) {
        }

        KIND_CACHE.put(entityType, kind);
        return kind;
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.player != null) {
            Trajectories.S s = this.settings();
            int i = Math.round(s.lookAhead * 20.0F);
            double d = s.range * s.range;
            HashSet<Integer> hashSet = new HashSet<>();
            List<Trajectories.Track> list = new ArrayList<>();

            for (Entity entity : minecraft.level.entitiesForRendering()) {
                Trajectories.Kind kind = kindOf(entity);
                if (kind != null && s.groups.contains(kind.group) && !entity.noPhysics) {
                    Vec3 vec3 = entity.getDeltaMovement();
                    if (!(vec3.lengthSqr() < 4.0E-4)
                            && !(entity.distanceToSqr(minecraft.player) > d)) {
                        Entity entity1 =
                                entity instanceof TraceableEntity traceableEntity
                                        ? traceableEntity.getOwner()
                                        : null;
                        boolean bl = entity1 == minecraft.player;
                        if ((s.show != 1 || bl) && (s.show != 2 || !bl)) {
                            hashSet.add(entity.getId());
                            Trajectories.Track track =
                                    (Trajectories.Track) this.tracks.get(entity.getId());
                            if (track == null || track.e != entity) {
                                track = new Trajectories.Track(entity, kind);
                                this.tracks.put(entity.getId(), track);
                                track.age = 1048576;
                            }

                            track.mine = bl;
                            track.color = colorFor(entity, kind, entity1, s);
                            list.add(track);
                        }
                    }
                }
            }

            this.tracks.keySet().retainAll(hashSet);
            if (list.size() > 32) {
                list.sort(
                        (track2, track3) ->
                                Double.compare(
                                        track2.e.distanceToSqr(minecraft.player),
                                        track3.e.distanceToSqr(minecraft.player)));

                for (int j = 32; j < list.size(); j++) {
                    this.tracks.remove(((Trajectories.Track) list.get(j)).e.getId());
                }

                list = list.subList(0, 32);
            }

            for (Trajectories.Track track1 : (Iterable<Trajectories.Track>) list) {
                this.update(minecraft, track1, i);
            }
        } else {
            this.tracks.clear();
        }
    }

    private void update(Minecraft minecraft, Trajectories.Track track, int i) {
        Entity entity = track.e;
        Vec3 vec3 = entity.position();
        Vec3 vec31 = entity.getDeltaMovement();
        this.world.begin(minecraft, entity, track.path, i);
        if (track.age < 6
                && TrajectorySim.shift(
                        track.path,
                        vec3.x,
                        vec3.y,
                        vec3.z,
                        vec31.x,
                        vec31.y,
                        vec31.z,
                        0.08,
                        track.kind.phys,
                        i,
                        this.world)) {
            track.age++;
        } else {
            this.world.gather(minecraft, entity, vec3, vec31, track.kind.phys, i);
            TrajectorySim.simulate(
                    track.path,
                    vec3.x,
                    vec3.y,
                    vec3.z,
                    vec31.x,
                    vec31.y,
                    vec31.z,
                    track.kind.phys,
                    i,
                    this.world);
            track.age = 0;
        }
    }

    private static int colorFor(
            Entity entity, Trajectories.Kind kind, Entity entity1, Trajectories.S s) {
        return switch (s.colorMode) {
            case 1, 3 -> s.color;
            case 2 -> {
                int i = entity1 != null ? entity1.getTeamColor() & 16777215 : 16777215;
                yield i == 16777215 ? s.color : i;
            }
            default -> kind.area > 0 ? potionColor(entity, kind.color) : kind.color;
        };
    }

    private static int potionColor(Entity entity, int i) {
        try {
            Object object = entity.getClass().getMethod("getItem").invoke(entity);
            Object object1 = Class.forName("net.minecraft.core.component.DataComponents").getField("POTION_CONTENTS").get(null);
            Method method = null;

            for (Method method1 : object.getClass().getMethods()) {
                if (method1.getName().equals("get")
                        && method1.getParameterCount() == 1
                        && method1.getParameterTypes()[0].isInstance(object1)) {
                    method = method1;
                    break;
                }
            }

            if (method == null) {
                return i;
            }

            Object object2 = method.invoke(object, object1);
            if (object2 == null) {
                return i;
            }

            int j = (Integer) object2.getClass().getMethod("getColor").invoke(object2);
            return j & 16777215;
        } catch (Throwable throwable) {
            return i;
        }
    }

    private TrajectorySim.Path aimPreview(Minecraft minecraft, float f, Trajectories.S s, int[] i) {
        LocalPlayer localPlayer = minecraft.player;
        ItemStack itemStack = localPlayer.getMainHandItem();
        ItemStack itemStack1 = localPlayer.getOffhandItem();
        ItemStack itemStack2 = null;
        InteractionHand interactionHand = InteractionHand.MAIN_HAND;
        if (aimable(localPlayer, itemStack)) {
            itemStack2 = itemStack;
        } else if (aimable(localPlayer, itemStack1)) {
            itemStack2 = itemStack1;
            interactionHand = InteractionHand.OFF_HAND;
        }

        if (itemStack2 == null) {
            return null;
        }

        float g = 0.0F;
        double d;
        TrajectorySim.Phys phys;
        String string;
        if (itemStack2.is(Items.BOW)) {
            float h =
                    localPlayer.isUsingItem() && localPlayer.getUsedItemHand() == interactionHand
                            ? localPlayer.getTicksUsingItem() / 20.0F
                            : 0.0F;
            h = Math.min((h * h + h * 2.0F) / 3.0F, 1.0F);
            if (h < 0.1F) {
                return null;
            }

            d = h * 3.0;
            phys = TrajectorySim.Phys.ARROW;
            string = "arrow";
        } else if (itemStack2.is(Items.CROSSBOW)) {
            d = 3.15;
            phys = TrajectorySim.Phys.ARROW;
            string = "arrow";
        } else if (itemStack2.is(Items.TRIDENT)) {
            if (!localPlayer.isUsingItem()) {
                return null;
            }

            d = 2.5;
            phys = TrajectorySim.Phys.TRIDENT;
            string = "trident";
        } else if (itemStack2.is(Items.ENDER_PEARL)) {
            d = 1.5;
            phys = TrajectorySim.Phys.THROWN;
            string = "ender_pearl";
        } else if (itemStack2.is(Items.SNOWBALL)) {
            d = 1.5;
            phys = TrajectorySim.Phys.THROWN;
            string = "snowball";
        } else if (itemStack2.is(Items.EGG)) {
            d = 1.5;
            phys = TrajectorySim.Phys.THROWN;
            string = "egg";
        } else if (itemStack2.is(Items.WIND_CHARGE)) {
            d = 1.5;
            phys = TrajectorySim.Phys.STRAIGHT;
            string = "wind_charge";
        } else if (itemStack2.is(Items.EXPERIENCE_BOTTLE)) {
            d = 0.7;
            phys = TrajectorySim.Phys.BOTTLE;
            g = -20.0F;
            string = "experience_bottle";
        } else if (itemStack2.is(Items.SPLASH_POTION)) {
            d = 0.5;
            phys = TrajectorySim.Phys.POTION;
            g = -20.0F;
            string = "splash_potion";
        } else {
            if (!itemStack2.is(Items.LINGERING_POTION)) {
                return null;
            }

            d = 0.5;
            phys = TrajectorySim.Phys.POTION;
            g = -20.0F;
            string = "lingering_potion";
        }

        double v = Math.toRadians(localPlayer.getViewYRot(f));
        double e = Math.toRadians(localPlayer.getViewXRot(f));
        double j = -Math.sin(v) * Math.cos(e);
        double k = -Math.sin(e + Math.toRadians(g));
        double l = Math.cos(v) * Math.cos(e);
        double m = Math.sqrt(j * j + k * k + l * l);
        j /= m;
        k /= m;
        l /= m;
        double n = localPlayer.xo + (localPlayer.getX() - localPlayer.xo) * f;
        double o = localPlayer.zo + (localPlayer.getZ() - localPlayer.zo) * f;
        double p =
                localPlayer.yo
                        + (localPlayer.getY() - localPlayer.yo) * f
                        + localPlayer.getEyeHeight()
                        - 0.1;
        Vec3 vec3 = localPlayer.getDeltaMovement();
        double q = j * d + vec3.x;
        double r = k * d + (localPlayer.onGround() ? 0.0 : vec3.y);
        double t = l * d + vec3.z;
        int u = Math.round(s.lookAhead * 20.0F);
        this.aimWorld.begin(minecraft, localPlayer, this.aimPath, u);
        this.aimWorld.owner = localPlayer;
        this.aimWorld.leftOwner = false;
        this.aimWorld.gather(minecraft, localPlayer, new Vec3(n, p, o), new Vec3(q, r, t), phys, u);
        this.aimWorld.targets.remove(localPlayer);
        TrajectorySim.simulate(this.aimPath, n, p, o, q, r, t, phys, u, this.aimWorld);
        Trajectories.Kind kind = (Trajectories.Kind) KINDS.get(string);
        i[0] = s.colorMode == 0 ? kind.color : s.color;
        i[1] = kind.area;
        return this.aimPath;
    }

    private static boolean aimable(Player player, ItemStack itemStack) {
        if (itemStack.isEmpty()) {
            return false;
        } else {
            return !itemStack.is(Items.BOW) && !itemStack.is(Items.TRIDENT)
                    ? itemStack.is(Items.CROSSBOW)
                            || itemStack.is(Items.ENDER_PEARL)
                            || itemStack.is(Items.SNOWBALL)
                            || itemStack.is(Items.EGG)
                            || itemStack.is(Items.WIND_CHARGE)
                            || itemStack.is(Items.EXPERIENCE_BOTTLE)
                            || itemStack.is(Items.SPLASH_POTION)
                            || itemStack.is(Items.LINGERING_POTION)
                    : player.isUsingItem();
        }
    }

    private void onWorldRender(PoseStack poseStack, float f) {
        if (this.isEnabled()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.level != null && minecraft.player != null) {
                Trajectories.S s = this.settings();
                Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                float g = (float) ((System.nanoTime() - START) / 1.0E9 % 3600.0);
                this.draws.clear();
                ArrayList<ClarityRenderUtils.ESPEntry> arrayList = new ArrayList<>();
                boolean bl = false;

                for (Trajectories.Track track : this.tracks.values()) {
                    TrajectorySim.Path path = track.path;
                    if (path.n >= 2) {
                        Entity entity = track.e;
                        double d = entity.xo + (entity.getX() - entity.xo) * f;
                        double e = entity.yo + (entity.getY() - entity.yo) * f;
                        double i = entity.zo + (entity.getZ() - entity.zo) * f;
                        boolean bl1 =
                                path.hit != null
                                        && path.hit.entity
                                        && path.hit.target == minecraft.player;
                        int k = bl1 && s.warn ? s.warnColor : track.color;
                        bl |= bl1 && s.warn;
                        this.draws.add(
                                new Trajectories.Draw(
                                        path, d, e, i, k, track.kind.area, entity.getId()));
                        if (path.hit != null
                                && path.hit.entity
                                && s.highlight
                                && path.hit.target instanceof Entity entity1
                                && entity1 != minecraft.player) {
                            arrayList.add(
                                    new ClarityRenderUtils.ESPEntry(
                                            entity1.getBoundingBox().inflate(0.05),
                                            -1073741824 | k & 16777215));
                        }
                    }
                }

                if (s.aimPreview) {
                    int[] l = new int[2];
                    TrajectorySim.Path path1 = this.aimPreview(minecraft, f, s, l);
                    if (path1 != null && path1.n >= 2) {
                        this.draws.add(
                                new Trajectories.Draw(
                                        path1, path1.x[0], path1.y[0], path1.z[0], l[0], l[1], -1));
                        if (path1.hit != null
                                && path1.hit.entity
                                && s.highlight
                                && path1.hit.target instanceof Entity entity2) {
                            arrayList.add(
                                    new ClarityRenderUtils.ESPEntry(
                                            entity2.getBoundingBox().inflate(0.05),
                                            -1073741824 | l[0] & 16777215));
                        }
                    }
                }

                double m = 0.0;
                double n = 0.0;
                double o = 0.0;
                if (bl) {
                    LocalPlayer localPlayer = minecraft.player;
                    m = localPlayer.xo + (localPlayer.getX() - localPlayer.xo) * f - vec3.x;
                    n = localPlayer.yo + (localPlayer.getY() - localPlayer.yo) * f - vec3.y + 0.02;
                    o = localPlayer.zo + (localPlayer.getZ() - localPlayer.zo) * f - vec3.z;
                }

                if (!this.draws.isEmpty() || bl) {
                    int p = s.style;
                    float h = s.fade;
                    float q = s.flow;
                    float j = s.opacity;
                    float r = g;
                    if (s.behind == 1) {
                        this.emit(s, vec3, g, bl, m, n, o);
                        WorldFx.flush(
                                "trajectory", true, shader -> uniforms(shader, r, p, j * 0.3F, h, q));
                    }

                    this.emit(s, vec3, g, bl, m, n, o);
                    WorldFx.flush(
                            "trajectory", s.behind == 2, shader -> uniforms(shader, r, p, j, h, q));
                }

                if (!arrayList.isEmpty()) {
                    ClarityRenderUtils.drawEspBoxes(
                            poseStack,
                            arrayList,
                            false,
                            ((ClarityRenderUtils.ESPEntry) arrayList.get(0)).argb(),
                            true,
                            true,
                            false,
                            1.5F);
                }
            }
        }
    }

    private void emit(
            Trajectories.S s, Vec3 vec3, float f, boolean bl, double d, double e, double g) {
        WorldFx.begin();
        WorldFx.axes(this.axR, this.axU, this.axF);

        for (Trajectories.Draw draw : (Iterable<Trajectories.Draw>) this.draws) {
            this.drawPath(
                    draw.path,
                    draw.rx,
                    draw.ry,
                    draw.rz,
                    vec3,
                    draw.color,
                    s,
                    draw.area,
                    f,
                    draw.seed);
        }

        if (bl) {
            flat(
                    d,
                    e,
                    g,
                    0.0,
                    1.0,
                    0.0,
                    0.75 + 0.08 * Math.sin(f * 9.0),
                    s.warnColor,
                    1.0F,
                    2,
                    0.0F);
        }
    }

    private static void uniforms(Shader shader, float f, int i, float g, float h, float j) {
        shader.setUniform1f("uTime", f);
        shader.setUniform1i("uStyle", i);
        shader.setUniform1f("uOpacity", g);
        shader.setUniform1f("uFade", h);
        shader.setUniform1f("uFlow", j);
    }

    private void drawPath(
            TrajectorySim.Path path,
            double d,
            double e,
            double f,
            Vec3 vec3,
            int i,
            Trajectories.S s,
            int j,
            float bc,
            int k) {
        int l = 0;
        this.ensureQ(path.n + 1);
        this.qx[l] = d - vec3.x;
        this.qy[l] = e - vec3.y;
        this.qz[l] = f - vec3.z;
        l++;

        for (int m = 1; m < path.n; m++) {
            this.qx[l] = path.x[m] - vec3.x;
            this.qy[l] = path.y[m] - vec3.y;
            this.qz[l] = path.z[m] - vec3.z;
            l++;
        }

        if (l >= 2) {
            int x = this.smooth(l);
            float g = this.sd[x - 1];
            if (!(g < 0.05F)) {
                float h = (i >> 16 & 0xFF) / 255.0F;
                float n = (i >> 8 & 0xFF) / 255.0F;
                float o = (i & 0xFF) / 255.0F;
                float p = h;
                float q = n;
                float r = o;
                if (s.colorMode == 3) {
                    p = (s.color2 >> 16 & 0xFF) / 255.0F;
                    q = (s.color2 >> 8 & 0xFF) / 255.0F;
                    r = (s.color2 & 0xFF) / 255.0F;
                }

                this.ribbon(x, g, s.width, h, n, o, p, q, r);
                if (s.timeMarks) {
                    for (int b = 5; b < path.n; b += 5) {
                        this.flatToCamera(
                                path.x[b] - vec3.x,
                                path.y[b] - vec3.y,
                                path.z[b] - vec3.z,
                                0.07
                                        * s.width
                                        * scaleAt(
                                                path.x[b] - vec3.x,
                                                path.y[b] - vec3.y,
                                                path.z[b] - vec3.z),
                                i,
                                3);
                    }
                }

                TrajectorySim.Hit hit = path.hit;
                if (hit != null && s.marker) {
                    double t = hit.x - vec3.x;
                    double u = hit.y - vec3.y;
                    double v = hit.z - vec3.z;
                    double w = 0.34 * s.markerSize * Math.max(1.0, scaleAt(t, u, v) * 0.6);
                    if (hit.entity) {
                        this.flatToCamera(t, u, v, w * 0.8, i, 1);
                    } else {
                        flat(
                                t + hit.nx * 0.015,
                                u + hit.ny * 0.015,
                                v + hit.nz * 0.015,
                                hit.nx,
                                hit.ny,
                                hit.nz,
                                w,
                                i,
                                1.0F,
                                1,
                                (k & 0xFF) / 255.0F);
                    }
                }

                if (hit != null && j > 0 && s.splash) {
                    double y = j == 1 ? 4.0 : 3.0;
                    double z = hit.x - vec3.x;
                    double ba = hit.y - vec3.y + (hit.ny > 0.5 ? 0.02 : 0.0);
                    double bb = hit.z - vec3.z;
                    flat(z, ba, bb, 0.0, 1.0, 0.0, y, i, 0.8F, 2, 0.0F);
                }
            }
        }
    }

    private static double scaleAt(double d, double e, double f) {
        return Math.max(1.0, Math.sqrt(d * d + e * e + f * f) / 9.0);
    }

    private void ensureQ(int i) {
        if (this.qx.length < i) {
            this.qx = new double[i * 2];
            this.qy = new double[i * 2];
            this.qz = new double[i * 2];
        }
    }

    private int smooth(int i) {
        int j = (i - 1) * 3 + 1;
        if (this.sx.length < j) {
            this.sx = new float[j * 2];
            this.sy = new float[j * 2];
            this.sz = new float[j * 2];
            this.sd = new float[j * 2];
        }

        int k = 0;

        for (int l = 0; l < i - 1; l++) {
            int m = Math.max(l - 1, 0);
            int n = l + 1;
            int o = Math.min(l + 2, i - 1);

            for (int p = 0; p < 3; p++) {
                double d = p / 3.0;
                double e = d * d;
                double f = e * d;
                this.sx[k] = (float) cr(this.qx[m], this.qx[l], this.qx[n], this.qx[o], d, e, f);
                this.sy[k] = (float) cr(this.qy[m], this.qy[l], this.qy[n], this.qy[o], d, e, f);
                this.sz[k] = (float) cr(this.qz[m], this.qz[l], this.qz[n], this.qz[o], d, e, f);
                k++;
            }
        }

        this.sx[k] = (float) this.qx[i - 1];
        this.sy[k] = (float) this.qy[i - 1];
        this.sz[k] = (float) this.qz[i - 1];
        k++;
        this.sd[0] = 0.0F;

        for (int q = 1; q < k; q++) {
            this.sd[q] =
                    this.sd[q - 1]
                            + (float)
                                    Math.sqrt(
                                            sq(this.sx[q] - this.sx[q - 1])
                                                    + sq(this.sy[q] - this.sy[q - 1])
                                                    + sq(this.sz[q] - this.sz[q - 1]));
        }

        return k;
    }

    private static double cr(double d, double e, double f, double g, double h, double i, double j) {
        return 0.5
                * (2.0 * e
                        + (-d + f) * h
                        + (2.0 * d - 5.0 * e + 4.0 * f - g) * i
                        + (-d + 3.0 * e - 3.0 * f + g) * j);
    }

    private static float sq(float f) {
        return f * f;
    }

    private void ribbon(
            int i, float f, float g, float h, float j, float k, float l, float m, float n) {
        float o = 0.0F;
        float p = 0.0F;
        float q = 0.0F;
        float r = 0.0F;
        float s = 0.0F;
        float t = 0.0F;
        float u = 0.0F;
        float v = 0.0F;
        float w = h;
        float x = j;
        float y = k;
        float z = 0.0F;
        float ba = 1.0F;
        float bb = 0.0F;

        for (int bc = 0; bc < i; bc++) {
            int bd = Math.max(bc - 1, 0);
            int be = Math.min(bc + 1, i - 1);
            float bf = this.sx[be] - this.sx[bd];
            float bg = this.sy[be] - this.sy[bd];
            float bh = this.sz[be] - this.sz[bd];
            float bi = -this.sx[bc];
            float bj = -this.sy[bc];
            float bk = -this.sz[bc];
            float bl = bg * bk - bh * bj;
            float bm = bh * bi - bf * bk;
            float bn = bf * bj - bg * bi;
            float bo = (float) Math.sqrt(bl * bl + bm * bm + bn * bn);
            if (bo > 1.0E-6F) {
                bl /= bo;
                bm /= bo;
                bn /= bo;
                z = bl;
                ba = bm;
                bb = bn;
            } else {
                bl = z;
                bm = ba;
                bn = bb;
            }

            float bp = (float) (g * 0.07 * scaleAt(this.sx[bc], this.sy[bc], this.sz[bc]));
            float bq = this.sx[bc] + bl * bp;
            float br = this.sy[bc] + bm * bp;
            float bs = this.sz[bc] + bn * bp;
            float bt = this.sx[bc] - bl * bp;
            float bu = this.sy[bc] - bm * bp;
            float bv = this.sz[bc] - bn * bp;
            float bw = this.sd[bc] / f;
            float bx = h + (l - h) * bw;
            float by = j + (m - j) * bw;
            float bz = k + (n - k) * bw;
            if (bc > 0) {
                WorldFx.vertex(o, p, q, u, 1.0F, w, x, y, 1.0F, 0.0F, v);
                WorldFx.vertex(r, s, t, u, -1.0F, w, x, y, 1.0F, 0.0F, v);
                WorldFx.vertex(bq, br, bs, bw, 1.0F, bx, by, bz, 1.0F, 0.0F, this.sd[bc]);
                WorldFx.vertex(r, s, t, u, -1.0F, w, x, y, 1.0F, 0.0F, v);
                WorldFx.vertex(bt, bu, bv, bw, -1.0F, bx, by, bz, 1.0F, 0.0F, this.sd[bc]);
                WorldFx.vertex(bq, br, bs, bw, 1.0F, bx, by, bz, 1.0F, 0.0F, this.sd[bc]);
            }

            o = bq;
            p = br;
            q = bs;
            r = bt;
            s = bu;
            t = bv;
            u = bw;
            v = this.sd[bc];
            w = bx;
            x = by;
            y = bz;
        }
    }

    private static void flat(
            double d,
            double e,
            double f,
            double g,
            double h,
            double i,
            double j,
            int k,
            float l,
            int m,
            float n) {
        double o;
        double p;
        double q;
        if (Math.abs(h) > 0.9) {
            o = 1.0;
            p = 0.0;
            q = 0.0;
        } else {
            o = -i;
            p = 0.0;
            q = g;
            double r = Math.sqrt(o * o + q * q);
            o /= r;
            q /= r;
        }

        double u = h * q - i * p;
        double s = i * o - g * q;
        double t = g * p - h * o;
        quad(d, e, f, o * j, p * j, q * j, u * j, s * j, t * j, k, l, m, n);
    }

    private void flatToCamera(double d, double e, double f, double g, int i, int j) {
        quad(
                d,
                e,
                f,
                this.axR[0] * g,
                this.axR[1] * g,
                this.axR[2] * g,
                this.axU[0] * g,
                this.axU[1] * g,
                this.axU[2] * g,
                i,
                1.0F,
                j,
                0.0F);
    }

    private static void quad(
            double d,
            double e,
            double f,
            double g,
            double h,
            double i,
            double j,
            double k,
            double l,
            int m,
            float n,
            int o,
            float p) {
        float q = (m >> 16 & 0xFF) / 255.0F;
        float r = (m >> 8 & 0xFF) / 255.0F;
        float s = (m & 0xFF) / 255.0F;
        float t = o;
        WorldFx.vertex(
                (float) (d - g - j),
                (float) (e - h - k),
                (float) (f - i - l),
                -1.0F,
                -1.0F,
                q,
                r,
                s,
                n,
                t,
                p);
        WorldFx.vertex(
                (float) (d + g - j),
                (float) (e + h - k),
                (float) (f + i - l),
                1.0F,
                -1.0F,
                q,
                r,
                s,
                n,
                t,
                p);
        WorldFx.vertex(
                (float) (d + g + j),
                (float) (e + h + k),
                (float) (f + i + l),
                1.0F,
                1.0F,
                q,
                r,
                s,
                n,
                t,
                p);
        WorldFx.vertex(
                (float) (d - g - j),
                (float) (e - h - k),
                (float) (f - i - l),
                -1.0F,
                -1.0F,
                q,
                r,
                s,
                n,
                t,
                p);
        WorldFx.vertex(
                (float) (d + g + j),
                (float) (e + h + k),
                (float) (f + i + l),
                1.0F,
                1.0F,
                q,
                r,
                s,
                n,
                t,
                p);
        WorldFx.vertex(
                (float) (d - g + j),
                (float) (e - h + k),
                (float) (f - i + l),
                -1.0F,
                1.0F,
                q,
                r,
                s,
                n,
                t,
                p);
    }

    private Trajectories.S settings() {
        int i = ClarityConfig.revision();
        Trajectories.S s = this.settings;
        if (s != null && s.rev == i) {
            return s;
        }

        s = new Trajectories.S();
        s.rev = i;

        for (String string :
                new String[] {
                    "Arrows",
                    "Tridents",
                    "Ender Pearls",
                    "Potions",
                    "Snowballs & Eggs",
                    "Experience Bottles",
                    "Wind Charges",
                    "Fireballs"
                }) {
            if ((Boolean) this.getSetting(string, true)) {
                s.groups.add(string);
            }
        }
        s.show =
                switch (this.str("Show", "Everyone")) {
                    case "Mine" ->
                            1;
                    case "Others" ->
                            2;
                    default -> 0;
                };
        s.range = this.num("Range", 96.0F, 16.0F, 256.0F);
        s.lookAhead = this.num("Look Ahead", 5.0F, 1.0F, 12.0F);
        s.aimPreview = (Boolean) this.getSetting("Aim Preview", false);

        s.style =
                switch (this.str("Style", "Glow")) {
                    case "Line" ->
                            1;
                    case "Dashes" ->
                            2;
                    case "Dots" ->
                            3;
                    case "Pulse" ->
                            4;
                    default -> 0;
                };

        s.colorMode =
                switch (this.str("Color Mode", "By Type")) {
                    case "Custom" ->
                            1;
                    case "Owner" ->
                            2;
                    case "Gradient" ->
                            3;
                    default -> 0;
                };
        s.color =
                ThemeColors.resolveArgb(this.getSetting("Color", ""), -16733441, false)
                        & 16777215;
        s.color2 = ThemeColors.resolveArgb(this.getSetting("Second Color", ""), -45096, true) & 16777215;
        s.width = this.num("Width", 1.0F, 0.3F, 3.0F);
        s.opacity = this.num("Opacity", 0.9F, 0.05F, 1.0F);
        s.fade = this.num("Fade Out", 0.6F, 0.0F, 1.0F);
        s.flow = this.num("Flow Speed", 1.0F, 0.0F, 3.0F);

        s.behind =
                switch (this.str("Behind Walls", "Dim")) {
                    case "Hidden" ->
                            0;
                    case "Full" ->
                            2;
                    default -> 1;
                };
        s.timeMarks = (Boolean) this.getSetting("Time Marks", false);
        s.marker = (Boolean) this.getSetting("Landing Marker", true);
        s.markerSize = this.num("Marker Size", 1.0F, 0.3F, 3.0F);
        s.splash = (Boolean) this.getSetting("Splash Area", true);
        s.highlight = (Boolean) this.getSetting("Highlight Target", true);
        s.warn = (Boolean) this.getSetting("Warn Me", true);
        s.warnColor =
                ThemeColors.resolveArgb(this.getSetting("Warning Color", ""), -52395, false) & 16777215;
        this.settings = s;
        return s;
    }

    private String str(String string, String string1) {
        String string2 = (String) this.getSetting(string, string1);
        return string2 == null ? string1 : string2;
    }

    private float num(String string, float f, float g, float h) {
        float i = (Float) this.getSetting(string, f);
        return Float.isNaN(i) ? f : Math.max(g, Math.min(h, i));
    }

    private static String migrate() {
        try {
            JsonObject jsonObject = ClarityConfig.getCurrent();
            if (jsonObject == null
                    || !jsonObject.has("Trajectories")
                    || !jsonObject.get("Trajectories").isJsonObject()) {
                return "Trajectories";
            }

            JsonObject jsonObject1 = jsonObject.getAsJsonObject("Trajectories");
            if (!jsonObject1.has("values") || !jsonObject1.get("values").isJsonObject()) {
                return "Trajectories";
            }

            JsonObject jsonObject2 = jsonObject1.getAsJsonObject("values");
            if (!jsonObject2.has("Render") || jsonObject2.has("Style")) {
                return "Trajectories";
            }

            ClarityConfig.mutate(
                    jsonObject3 -> {
                        JsonObject jsonObject4 =
                                jsonObject3.getAsJsonObject("Trajectories").getAsJsonObject("values");
                        jsonObject4.addProperty(
                                "Style",
                                "Boxes".equals(jsonObject4.get("Render").getAsString())
                                        ? "Dots"
                                        : "Glow");
                        if (jsonObject4.has("Line Color")) {
                            jsonObject4.add("Color", jsonObject4.get("Line Color"));
                            jsonObject4.addProperty("Color Mode", "Custom");
                        }

                        if (jsonObject4.has("Line Opacity")) {
                            jsonObject4.add("Opacity", jsonObject4.get("Line Opacity"));
                        }

                        if (jsonObject4.has("Line Width")) {
                            jsonObject4.addProperty(
                                    "Width",
                                    Math.max(
                                            0.3,
                                            Math.min(
                                                    3.0,
                                                    jsonObject4.get("Line Width").getAsDouble() / 2.0)));
                        }

                        for (String string :
                                new String[] {
                                    "Render", "Line Color", "Line Opacity", "Line Width", "Box Color", "Box Opacity"
                                }) {
                            jsonObject4.remove(string);
                        }
                    });
        } catch (Throwable throwable) {
        }

        return "Trajectories";
    }

    private record Draw(
            TrajectorySim.Path path,
            double rx,
            double ry,
            double rz,
            int color,
            int area,
            int seed) {}

    private record Kind(String group, TrajectorySim.Phys phys, int color, int area) {}

    private static final class McWorld implements TrajectorySim.World {
        Minecraft mc;
        Entity self;
        Entity owner;
        boolean leftOwner;
        int baseAge;
        final List<Entity> targets = new ArrayList<>();
        final MutableBlockPos probe = new MutableBlockPos();

        void begin(Minecraft minecraft, Entity entity, TrajectorySim.Path path, int i) {
            this.mc = minecraft;
            this.self = entity;
            this.owner =
                    entity instanceof TraceableEntity traceableEntity
                            ? traceableEntity.getOwner()
                            : null;
            this.baseAge = entity.tickCount;
        }

        void gather(
                Minecraft minecraft,
                Entity entity,
                Vec3 vec3,
                Vec3 vec31,
                TrajectorySim.Phys phys,
                int i) {
            this.targets.clear();
            this.leftOwner =
                    this.owner == null || !this.owner.getBoundingBox().inflate(0.5).contains(vec3);
            double d = Math.min(160.0, vec31.length() * i + 4.0);
            double e = phys.gravity() * i * i * 0.5;
            AABB aABB =
                    new AABB(
                            vec3.x - d,
                            vec3.y - Math.min(160.0, d + e),
                            vec3.z - d,
                            vec3.x + d,
                            vec3.y + d,
                            vec3.z + d);

            for (Entity entity1 :
                    minecraft.level.getEntities(
                            entity,
                            aABB,
                            entity2 ->
                                    entity2 instanceof LivingEntity
                                            && entity2.isAlive()
                                            && !entity2.isSpectator())) {
                this.targets.add(entity1);
            }
        }

        @Override
        public TrajectorySim.Hit clip(
                double d, double e, double f, double g, double h, double i, int p) {
            Vec3 vec3 = new Vec3(d, e, f);
            Vec3 vec31 = new Vec3(g, h, i);
            BlockHitResult blockHitResult =
                    this.mc.level.clip(
                            new ClipContext(vec3, vec31, Block.COLLIDER, Fluid.NONE, this.self));
            Vec3 vec32 =
                    blockHitResult.getType() == Type.BLOCK ? blockHitResult.getLocation() : vec31;
            if (this.owner != null
                    && !this.leftOwner
                    && !this.owner
                            .getBoundingBox()
                            .inflate(0.3)
                            .intersects(new AABB(vec3, vec32))) {
                this.leftOwner = true;
            }

            Entity entity = null;
            Vec3 vec33 = null;
            double j = Double.MAX_VALUE;

            for (Entity entity1 : (Iterable<Entity>) this.targets) {
                if (entity1 != this.owner || this.leftOwner) {
                    Optional<Vec3> optional = entity1.getBoundingBox().inflate(0.3).clip(vec3, vec32);
                    if (!optional.isEmpty()) {
                        double k = vec3.distanceToSqr((Vec3) optional.get());
                        if (k < j) {
                            j = k;
                            entity = entity1;
                            vec33 = (Vec3) optional.get();
                        }
                    }
                }
            }

            if (entity != null) {
                double n = d - vec33.x;
                double o = e - vec33.y;
                double l = f - vec33.z;
                double m = Math.sqrt(n * n + o * o + l * l);
                if (m < 1.0E-6) {
                    m = 1.0;
                }

                return new TrajectorySim.Hit(
                        true, vec33.x, vec33.y, vec33.z, n / m, o / m, l / m, entity);
            } else if (blockHitResult.getType() == Type.BLOCK) {
                Direction direction = blockHitResult.getDirection();
                Vec3 vec34 = blockHitResult.getLocation();
                return new TrajectorySim.Hit(
                        false,
                        vec34.x,
                        vec34.y,
                        vec34.z,
                        direction.getStepX(),
                        direction.getStepY(),
                        direction.getStepZ(),
                        null);
            } else {
                return null;
            }
        }

        @Override
        public boolean inWater(double d, double e, double f) {
            this.probe.set(Math.floor(d), Math.floor(e), Math.floor(f));
            return !this.mc.level.getFluidState(this.probe).isEmpty();
        }
    }

    private static final class S {
        int rev = -1;
        int show;
        int style;
        int colorMode;
        int behind;
        int color;
        int color2;
        int warnColor;
        float range;
        float lookAhead;
        float width;
        float opacity;
        float fade;
        float flow;
        float markerSize;
        boolean aimPreview;
        boolean timeMarks;
        boolean marker;
        boolean splash;
        boolean highlight;
        boolean warn;
        final Set<String> groups = new HashSet<>();
    }

    private static final class Track {
        final Entity e;
        final Trajectories.Kind kind;
        final TrajectorySim.Path path = new TrajectorySim.Path();
        int age = 0;
        int color;
        boolean mine;

        Track(Entity entity, Trajectories.Kind kind) {
            this.e = entity;
            this.kind = kind;
        }
    }
}
