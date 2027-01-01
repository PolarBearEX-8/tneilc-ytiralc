package dev.clarity.render.gothic;

import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import dev.clarity.Clarity;
import dev.clarity.compat.Nums;
import dev.clarity.compat.Swings;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.modules.visual.Cars;
import dev.clarity.modules.visual.Emotes;
import dev.clarity.modules.visual.Freecam;
import dev.clarity.modules.visual.GothicArms;
import dev.clarity.modules.visual.PlayerModel;
import dev.clarity.modules.visual.PlayerTrails;
import dev.clarity.modules.visual.ServerRotations;
import dev.clarity.render.PoseCapture;
import dev.clarity.render.gothic.kit.GMath;
import dev.clarity.render.gothic.kit.GothicDraw;
import dev.clarity.render.gothic.kit.GothicFx;
import dev.clarity.render.gothic.kit.GothicPlayer;
import dev.clarity.render.sky.SkyShaderRenderer;
import dev.clarity.render.worldfx.GoreFx;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

public final class GothicCosmetics {
    private static final double FAR = 64.0;
    private static final int CROWD = 8;
    static final GothicAudio AUDIO = new GothicAudio();
    private static final CosmeticRenderer RENDERER = new CosmeticRenderer();
    private static final Map<Player, GothicCosmetics.Worn> WORN = new IdentityHashMap<>();
    private static final Vector4f FOG = new Vector4f(0.6F, 0.7F, 0.9F, 1.0F);
    private static final String[] SOUNDS =
            new String[] {
                "step_1",
                "step_2",
                "step_3",
                "step_4",
                "jump",
                "land",
                "wings_open",
                "wings_fold",
                "wind_loop",
                "aura_lit",
                "aura_loop",
                "sprout"
            };
    private static final String[] RIDE_SOUNDS =
            new String[] {
                "hearse_rise", "dissolve", "engine_loop", "hover_loop", "wheels_fold", "wheels_down", "land", "wind_loop"
            };
    private static Object level;
    private static long last;
    private static long warned;
    private static long trimmed;
    private static int fails;
    private static boolean broken;
    static final GothicFx.World BLOCKS =
            new GothicFx.World() {
                private final MutableBlockPos at = new MutableBlockPos();

                private VoxelShape shape(ClientLevel clientLevel, int i, int j, int k) {
                    BlockState blockState = clientLevel.getBlockState(this.at.set(i, j, k));
                    return blockState.isAir()
                            ? Shapes.empty()
                            : blockState.getCollisionShape(clientLevel, this.at);
                }

                @Override
                public boolean solid(double d, double e, double f) {
                    ClientLevel clientLevel = Minecraft.getInstance().level;
                    if (clientLevel == null) {
                        return false;
                    }

                    int i = Mth.floor(d);
                    int j = Mth.floor(e);
                    int k = Mth.floor(f);

                    for (int l = 0; l < 2; l++) {
                        VoxelShape voxelShape = this.shape(clientLevel, i, j - l, k);
                        if (!voxelShape.isEmpty()) {
                            if (voxelShape == Shapes.block()) {
                                if (l == 0) {
                                    return true;
                                }
                            } else {
                                for (AABB aABB : voxelShape.toAabbs()) {
                                    if (aABB.contains(d - i, e - j + l, f - k)) {
                                        return true;
                                    }
                                }
                            }
                        }
                    }

                    return false;
                }

                private double top(ClientLevel clientLevel, double d, double e, double f) {
                    int i = Mth.floor(d);
                    int j = Mth.floor(e);
                    int k = Mth.floor(f);

                    for (int l = k; l > k - 41; l--) {
                        VoxelShape voxelShape = this.shape(clientLevel, i, l, j);
                        if (!voxelShape.isEmpty()) {
                            if (voxelShape == Shapes.block()) {
                                if (l + 1 <= f) {
                                    return l + 1;
                                }
                            } else {
                                double g = -10000.0;

                                for (AABB aABB : voxelShape.toAabbs()) {
                                    if (d - i >= aABB.minX
                                            && d - i <= aABB.maxX
                                            && e - j >= aABB.minZ
                                            && e - j <= aABB.maxZ
                                            && l + aABB.maxY <= f) {
                                        g = Math.max(g, l + aABB.maxY);
                                    }
                                }

                                if (g > -10000.0) {
                                    return g;
                                }
                            }
                        }
                    }

                    return -10000.0;
                }

                @Override
                public double ground(double d, double e, double f, double g) {
                    ClientLevel clientLevel = Minecraft.getInstance().level;
                    if (clientLevel == null) {
                        return -10000.0;
                    }

                    double h = f + 0.62;
                    double i = this.top(clientLevel, d, e, h);

                    for (int j = 0; j < 4 && g > 0.05; j++) {
                        i =
                                Math.max(
                                        i,
                                        this.top(
                                                clientLevel,
                                                d + (j % 2 == 0 ? g : -g),
                                                e + (j < 2 ? g : -g),
                                                h));
                    }

                    return i;
                }
            };
    private static boolean pipes;
    private static boolean organWanted;
    private static boolean organView;
    private static long organAsked;
    private static CameraType viewBefore;
    private static int hurtBefore;
    private static double reach = 4.0;
    private static long reachAt;

    private GothicCosmetics() {}

    static double kitYaw(double d) {
        return Math.PI - Math.toRadians(d);
    }

    static float gameYaw(double d) {
        return (float) Math.toDegrees(Math.PI - d);
    }

    public static void fog(Vector4f vector4f) {
        if (vector4f != null) {
            FOG.set(vector4f);
        }
    }

    public static boolean ready(String... strings) {
        if (broken) {
            return false;
        }

        pipes = pipes || RENDERER.pipelines();
        return RENDERER.ready(strings) & RENDERER.sprites() & pipes;
    }

    public static boolean modelReady() {
        return ready("keeper", "body");
    }

    public static boolean carries(Entity entity) {
        GothicCosmetics.Worn worn = WORN.isEmpty() ? null : (GothicCosmetics.Worn) WORN.get(entity);
        return worn != null && worn.carry;
    }

    static GothicCosmetics.Worn worn(Player player) {
        return WORN.computeIfAbsent(
                player,
                entity -> {
                    GothicAudio.want(SOUNDS);
                    return new GothicCosmetics.Worn(
                            player, player == Minecraft.getInstance().player);
                });
    }

    private static boolean firstPerson(Minecraft minecraft) {
        return minecraft.options.getCameraType().isFirstPerson() && !Freecam.isActive();
    }

    private static void fail(Throwable throwable) {
        if (++fails > 20) {
            broken = true;
        }

        long l = System.nanoTime();
        if (l - warned > 10000000000L) {
            warned = l;
            Clarity.LOGGER.warn("[Clarity] Gothic cosmetics failed", throwable);
        }
    }

    public static void frame(PoseStack poseStack, float f) {
        if (!broken) {
            try {
                run(poseStack, f);
            } catch (Throwable throwable) {
                fail(throwable);
            }
        }
    }

    private static void run(PoseStack poseStack, float f) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer localPlayer = minecraft.player;
        long l = System.nanoTime();
        double d = last != 0L && !minecraft.isPaused() ? Math.min(0.05, (l - last) / 1.0E9) : 0.0;
        last = l;
        if (minecraft.level != level) {
            level = minecraft.level;
            forget();
        }

        if (minecraft.level != null && localPlayer != null) {
            boolean bl = PlayerTrails.gothic();
            boolean bl1 = PlayerModel.gothic();
            boolean bl2 = GothicArms.carrying();
            boolean bl3 = Cars.gothic();
            if (!bl
                    && !bl1
                    && !bl2
                    && !bl3
                    && WORN.isEmpty()
                    && !GothicRide.exists()
                    && !organWanted) {
                if (l - trimmed > 5000000000L) {
                    trimmed = l;
                    RENDERER.trim();
                    AUDIO.frame(minecraft.isPaused());
                }
            } else {
                if (GothicAssets.pending()) {
                    GothicAssets.pump();
                }

                AUDIO.frame(minecraft.isPaused());
                if (l - trimmed > 5000000000L) {
                    trimmed = l;
                    RENDERER.trim();
                }

                bl = bl && ready("relics");
                bl1 = bl1 && modelReady();

                for (GothicCosmetics.Worn worn : WORN.values()) {
                    worn.seen = false;
                }

                ArrayList<Player> arrayList1 = new ArrayList<>();

                for (Player player : minecraft.level.players()) {
                    if (player != localPlayer && player.distanceToSqr(localPlayer) < 4096.0) {
                        arrayList1.add(player);
                    }
                }

                arrayList1.sort(
                        Comparator.comparingDouble(player2 -> player2.distanceToSqr(localPlayer)));
                dress(
                        localPlayer,
                        bl && PlayerTrails.on(true),
                        bl1,
                        bl2 ? GothicArms.carried(localPlayer) : null);
                int i = 0;

                for (Player player1 : (Iterable<Player>) arrayList1) {
                    if (i >= 8) {
                        break;
                    }

                    if (dress(
                            player1,
                            bl && PlayerTrails.on(false),
                            false,
                            bl2 ? GothicArms.carried(player1) : null)) {
                        i++;
                    }
                }

                Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                GMath.V v = GMath.v(vec3.x, vec3.y, vec3.z);
                GothicCosmetics.Worn worn1 = (GothicCosmetics.Worn) WORN.get(localPlayer);
                organ(minecraft, localPlayer);
                GothicRide.update(minecraft, localPlayer, d, f, v, bl && PlayerTrails.on(true));
                worn1 = (GothicCosmetics.Worn) WORN.get(localPlayer);
                boolean bl4 = firstPerson(minecraft);
                Iterator<GothicCosmetics.Worn> iterator = WORN.values().iterator();

                while (iterator.hasNext()) {
                    GothicCosmetics.Worn worn2 = (GothicCosmetics.Worn) iterator.next();
                    GothicPlayer.On on = worn2.p.on;
                    if (!worn2.seen) {
                        on.player = on.trail = false;
                    }

                    if (worn2.who.isRemoved()
                            || !worn2.seen && worn2.p.idle() && worn2.p.car == null) {
                        worn2.leads = worn2.carry = false;
                        AUDIO.fade(
                                worn2.p.fx.audio instanceof GothicCosmetics.Sounds sounds
                                        ? sounds.owner
                                        : worn2,
                                null);
                        iterator.remove();
                    } else if (d > 0.0) {
                        step(worn2, minecraft, d, f, v);
                    }
                }

                Matrix4f matrix4f = new Matrix4f(poseStack.last().pose());
                Matrix4f matrix4f1 = new Matrix4f();
                if (SkyShaderRenderer.projection(matrix4f1)) {
                    GMath.V v1 = GMath.v(matrix4f.m00(), matrix4f.m10(), matrix4f.m20());
                    GMath.V v2 = GMath.v(matrix4f.m01(), matrix4f.m11(), matrix4f.m21());
                    double e =
                            GothicGpu.mainHeight()
                                    / 2.0
                                    * Math.sqrt(
                                            matrix4f1.m01() * matrix4f1.m01()
                                                    + matrix4f1.m11() * matrix4f1.m11()
                                                    + matrix4f1.m21() * matrix4f1.m21());
                    boolean[] bl5 = new boolean[GothicDraw.Item.values().length];
                    bl5[GothicDraw.Item.PLAYER.ordinal()] =
                            PlayerModel.INSTANCE != null && theme(PlayerModel.INSTANCE);
                    bl5[GothicDraw.Item.TRAIL.ordinal()] =
                            PlayerTrails.INSTANCE != null && theme(PlayerTrails.INSTANCE);
                    bl5[GothicDraw.Item.CAR.ordinal()] =
                            Cars.INSTANCE != null && theme(Cars.INSTANCE);
                    bl5[GothicDraw.Item.EMOTE.ordinal()] =
                            Emotes.INSTANCE != null && theme(Emotes.INSTANCE);
                    bl5[GothicDraw.Item.WEAPON.ordinal()] =
                            GothicArms.INSTANCE != null
                                    && "Theme"
                                            .equals(
                                                    GothicArms.INSTANCE.setting(
                                                            "Colors", "Theme"));
                    ArrayList<CosmeticRenderer.Scene> arrayList = new ArrayList<>();
                    boolean bl6 = (Boolean) minecraft.options.entityShadows().get();
                    boolean bl7 = GoreFx.hidesLocalPlayer();

                    for (GothicCosmetics.Worn worn3 : WORN.values()) {
                        if ((!worn3.self || !bl7)
                                && (!worn3.who.isInvisible() || worn3.self)
                                && !worn3.who.isSpectator()) {
                            CosmeticRenderer.Scene scene = new CosmeticRenderer.Scene();
                            worn3.p.draws(scene.draws);
                            if (worn3.self && bl4) {
                                scene.draws.removeIf(
                                        gothicDraw -> {
                                            return switch (gothicDraw.item) {
                                                case PLAYER, WEAPON -> true;
                                                default -> false;
                                            };
                                        });
                            }

                            scene.fx = worn3.p.fx;
                            if (bl6) {
                                worn3.p.shade(!worn3.self || !bl4);
                            }

                            scene.fx.build(v, v1, v2, e);
                            scene.hurt =
                                    worn3.who.hurtTime <= 0 && worn3.who.deathTime <= 0
                                            ? 0.0F
                                            : 1.0F;
                            GothicPlayer.On on1 = worn3.p.on;
                            GothicDraw.Item item =
                                    worn3.p.organ().visible()
                                            ? GothicDraw.Item.EMOTE
                                            : (on1.trail
                                                    ? GothicDraw.Item.TRAIL
                                                    : (on1.player
                                                            ? GothicDraw.Item.PLAYER
                                                            : GothicDraw.Item.WEAPON));
                            scene.themed = bl5[item.ordinal()];
                            if (!scene.draws.isEmpty() || scene.fx.floats > 0) {
                                arrayList.add(scene);
                            }
                        }
                    }

                    GothicRide.scene(arrayList, v, v1, v2, e, bl5[GothicDraw.Item.CAR.ordinal()]);
                    float[] g = GothicTheme.cosmetics(d);
                    if (!arrayList.isEmpty() && pipes && RENDERER.sprites()) {
                        RENDERER.draw(
                                arrayList,
                                matrix4f1,
                                matrix4f,
                                v,
                                haze(minecraft, localPlayer),
                                g,
                                GothicTheme.paint(),
                                bl5);
                    }
                }
            }
        }
    }

    private static boolean theme(ModuleBase moduleBase) {
        return "Theme".equals(moduleBase.setting("Colors", "Original"));
    }

    private static float[] haze(Minecraft minecraft, LocalPlayer localPlayer) {
        float f = minecraft.options.getEffectiveRenderDistance() * 16.0F;
        float g = f - Nums.clamp(f / 10.0F, 4.0F, 64.0F);
        FogType fogType = minecraft.gameRenderer.mainCamera().getFogType();
        if (fogType == FogType.WATER) {
            g = -8.0F;
            f = 96.0F;
        } else if (fogType == FogType.LAVA) {
            g = 0.25F;
            f = 1.0F;
        } else if (fogType == FogType.POWDER_SNOW) {
            g = 0.0F;
            f = 2.0F;
        }

        if (localPlayer.hasEffect(MobEffects.BLINDNESS)) {
            g = Math.min(g, 1.25F);
            f = Math.min(f, 5.0F);
        }

        return new float[] {FOG.x, FOG.y, FOG.z, g, f};
    }

    private static boolean dress(Player player, boolean bl, boolean bl1, String string) {
        if (!player.isSpectator()
                && (!player.isInvisible() || player == Minecraft.getInstance().player)) {
            if (string != null
                    && !ready(
                            string.equals("sniper")
                                    ? new String[] {"sniper"}
                                    : new String[] {string})) {
                string = null;
            }

            boolean bl2 = bl || bl1 || string != null;
            GothicCosmetics.Worn worn =
                    bl2 ? worn(player) : (GothicCosmetics.Worn) WORN.get(player);
            if (worn == null) {
                return false;
            }

            GothicPlayer.On on = worn.p.on;
            on.trail = bl;
            on.player = bl1;
            worn.p.rig.weapon = string;
            worn.carry = string != null;
            worn.seen = bl2;
            return bl2;
        } else {
            return false;
        }
    }

    private static boolean vanillaPose(Player player) {
        Pose pose = player.getPose();
        return player.isPassenger()
                || pose == Pose.CROUCHING
                || pose == Pose.SWIMMING
                || pose == Pose.SLEEPING
                || pose == Pose.SPIN_ATTACK
                || pose == Pose.DYING
                || player.isAutoSpinAttack()
                || player.deathTime > 0;
    }

    private static void step(
            GothicCosmetics.Worn worn, Minecraft minecraft, double d, float f, GMath.V v) {
        Player player = worn.who;
        GothicPlayer.In in = worn.in;
        GothicPlayer gothicPlayer = worn.p;
        Vec3 vec3 = player.getPosition(f);
        GMath.V v1 = GMath.v(vec3.x, vec3.y, vec3.z);
        if (!worn.placed || worn.at.distance(v1) > 8.0) {
            if (worn.placed && gothicPlayer.car == null) {
                gothicPlayer.teleport(v1);
            }

            worn.placed = true;
            worn.at.set(v1);
            in.vel.set(0.0, 0.0, 0.0);
        }

        double e = 1.0 - Math.exp(-12.0 * d);
        in.vel.x = in.vel.x + ((v1.x - worn.at.x) / d - in.vel.x) * e;
        in.vel.y = in.vel.y + ((v1.y - worn.at.y) / d - in.vel.y) * e;
        in.vel.z = in.vel.z + ((v1.z - worn.at.z) / d - in.vel.z) * e;
        worn.at.set(v1);
        float g = Mth.rotLerp(f, player.yBodyRotO, player.yBodyRot);
        float h = Mth.rotLerp(f, player.yHeadRotO, player.yHeadRot);
        float i =
                worn.self && ServerRotations.shouldApply() && AimAssist.hasSilentRotation()
                        ? ServerRotations.serverPitchLerp(f)
                        : Mth.lerp(f, player.xRotO, player.getXRot());
        in.pos.set(v1);
        in.yaw = kitYaw(g);
        in.onGround = player.onGround();
        in.flying =
                gothicPlayer.on.player
                        && !player.isPassenger()
                        && (player.isFallFlying() || worn.self && player.getAbilities().flying);
        in.lookPitch = -Math.toRadians(i);
        in.lookYaw = -Math.toRadians(Mth.wrapDegrees(h - g));
        in.lookWeight = 1.0;
        in.vanilla = null;
        in.clip = null;
        in.body = null;
        boolean bl = worn.capFrame >= PoseCapture.frameId();
        if (worn.self && Emotes.playing()) {
            in.clip = Emotes.pose();
            in.yaw = kitYaw(Emotes.yawDegrees());
            in.flying = false;
        } else if ((!gothicPlayer.on.player || vanillaPose(player)) && !in.flying && bl) {
            in.vanilla = worn.cap;
            in.body = worn.capBody;
            in.pos.set(worn.capPos);
        }

        boolean bl1 = Swings.anim(player, f) > 0.0F;
        boolean bl2 = player.isUsingItem();
        boolean bl3 = player.getUsedItemHand() == InteractionHand.MAIN_HAND;
        boolean bl4 = player.getMainArm() == HumanoidArm.RIGHT;
        String string = gothicPlayer.rig.weapon;

        for (int j = 0; j < 2; j++) {
            boolean bl5 = j == 0 == bl4;
            boolean bl6 =
                    bl
                            && !gothicPlayer.emoting
                            && gothicPlayer.car == null
                            && (string == null
                                    ? gothicPlayer.on.player
                                            && in.vanilla == null
                                            && (bl1 && bl5 || bl2 && bl5 == bl3)
                                    : string.equals("dagger") && j == 0 && bl1);
            worn.weight[j] = Nums.clamp(worn.weight[j] + (bl6 ? d : -d) / 0.1, 0.0, 1.0);
            gothicPlayer.rig.overrideArm(
                    j, worn.arm[j][0], worn.arm[j][1], worn.arm[j][2], worn.weight[j]);
        }

        gothicPlayer.fx.cam.set(v);
        gothicPlayer.update(d, in);
        gothicPlayer.shake = gothicPlayer.shake * Math.exp(-d * 4.0);
        worn.leads =
                (gothicPlayer.emoting || gothicPlayer.car != null || gothicPlayer.flying())
                        && !gothicPlayer.on.player;
        worn.leadYaw =
                gothicPlayer.car != null
                        ? gothicPlayer.car.yaw
                        : (gothicPlayer.emoting ? gothicPlayer.emoteYaw : in.yaw);
        if (worn.leads || worn.carry) {
            GMath.M m =
                    worn.leads
                            ? GMath.M.of(v1, GMath.Q.axis(GMath.v(0.0, 1.0, 0.0), worn.leadYaw))
                                    .inv()
                            : gothicPlayer.rig.root.world.inv();

            for (int k = 0; k < 6; k++) {
                worn.lead[k] = gothicPlayer.rig.toVanilla(k, m);
            }
        }
    }

    public static void capture(
            Entity entity, Matrix4f matrix4f, HumanoidModel humanoidModel, Vec3 vec3) {
        GothicCosmetics.Worn worn = WORN.isEmpty() ? null : (GothicCosmetics.Worn) WORN.get(entity);
        if (worn != null) {
            ModelPart[] modelParts =
                    new ModelPart[] {
                        humanoidModel.head,
                        humanoidModel.body,
                        humanoidModel.rightArm,
                        humanoidModel.leftArm,
                        humanoidModel.rightLeg,
                        humanoidModel.leftLeg
                    };

            for (int i = 0; i < 6; i++) {
                copy(modelParts[i], worn.cap[i]);
            }

            Vector3f vector3f = matrix4f.transformPosition(new Vector3f(0.0F, 1.501F, 0.0F));
            worn.capPos.set(vector3f.x + vec3.x, vector3f.y + vec3.y, vector3f.z + vec3.z);
            worn.capBody =
                    GMath.Q.basis(
                            GMath.v(-matrix4f.m00(), -matrix4f.m01(), -matrix4f.m02()).norm(),
                            GMath.v(-matrix4f.m10(), -matrix4f.m11(), -matrix4f.m12()).norm(),
                            GMath.v(matrix4f.m20(), matrix4f.m21(), matrix4f.m22()).norm());
            worn.capFrame = PoseCapture.frameId();
        }
    }

    private static void copy(ModelPart modelPart, double[] d) {
        d[0] = modelPart.x;
        d[1] = modelPart.y;
        d[2] = modelPart.z;
        d[3] = modelPart.xRot;
        d[4] = modelPart.yRot;
        d[5] = modelPart.zRot;
    }

    private static void place(double[] d, ModelPart modelPart) {
        modelPart.x = (float) d[0];
        modelPart.y = (float) d[1];
        modelPart.z = (float) d[2];
        modelPart.xRot = (float) d[3];
        modelPart.yRot = (float) d[4];
        modelPart.zRot = (float) d[5];
    }

    public static void pose(HumanoidModel humanoidModel, Object object) {
        if (!WORN.isEmpty()) {
            GothicCosmetics.Worn worn =
                    (GothicCosmetics.Worn) WORN.get(PoseCapture.entityOf(object));
            if (worn != null) {
                for (int i = 0; i < 2; i++) {
                    ModelPart modelPart = i == 0 ? humanoidModel.rightArm : humanoidModel.leftArm;
                    worn.arm[i][0] = modelPart.xRot;
                    worn.arm[i][1] = modelPart.yRot;
                    worn.arm[i][2] = modelPart.zRot;
                }

                if (!worn.p.on.player) {
                    if (worn.leads && worn.lead[0] != null) {
                        ModelPart[] modelParts =
                                new ModelPart[] {
                                    humanoidModel.head,
                                    humanoidModel.body,
                                    humanoidModel.rightArm,
                                    humanoidModel.leftArm,
                                    humanoidModel.rightLeg,
                                    humanoidModel.leftLeg
                                };

                        for (int k = 0; k < 6; k++) {
                            place(worn.lead[k], modelParts[k]);
                        }
                    } else {
                        if (worn.carry && worn.lead[2] != null) {
                            for (int j = 0; j < 2; j++) {
                                if (worn.p.rig.carried(j)) {
                                    place(
                                            worn.lead[2 + j],
                                            j == 0
                                                    ? humanoidModel.rightArm
                                                    : humanoidModel.leftArm);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    public static void onExtract(Object object, AvatarRenderState avatarRenderState) {
        if (!WORN.isEmpty()) {
            GothicCosmetics.Worn worn = (GothicCosmetics.Worn) WORN.get(object);
            if (worn != null) {
                GothicPlayer.On on = worn.p.on;
                if (worn.leads) {
                    avatarRenderState.isFallFlying = false;
                    avatarRenderState.pose = Pose.STANDING;
                    avatarRenderState.isCrouching = false;
                    avatarRenderState.swimAmount = 0.0F;
                    avatarRenderState.shouldApplyFlyingYRot = false;
                    avatarRenderState.flyingYRot = 0.0F;
                    float f = avatarRenderState.bodyRot + avatarRenderState.yRot;
                    avatarRenderState.bodyRot = gameYaw(worn.leadYaw);
                    avatarRenderState.yRot = Mth.wrapDegrees(f - avatarRenderState.bodyRot);
                }

                if (worn.p.dissolve > 0.5) {
                    avatarRenderState.isInvisible = true;
                    avatarRenderState.isInvisibleToPlayer = true;
                }
            }
        }
    }

    public static boolean modelFrame(
            Player player,
            float f,
            double[] d,
            double[] e,
            double[] g,
            double[] h,
            double[] i,
            double[] j) {
        GothicCosmetics.Worn worn = (GothicCosmetics.Worn) WORN.get(player);
        if (worn != null && worn.p.on.player) {
            Vec3 vec3 = player.getPosition(f);
            double k = Math.toRadians(Mth.rotLerp(f, player.yBodyRotO, player.yBodyRot));
            j[0] = vec3.x;
            j[1] = vec3.y;
            j[2] = vec3.z;
            j[3] = k;
            double l = 0.05859375;
            point(worn.p.rig.head.world, GMath.v(0.0, 8.0 * l, 0.0), worn.at, k, d);
            point(worn.p.rig.torso.world, GMath.v(0.0, 11.5 * l, 2.4 * l), worn.at, k, e);
            point(worn.p.rig.torso.world, GMath.v(0.0, 12.0 * l, 2.0 * l), worn.at, k, g);
            point(worn.p.rig.arm[0].world, GMath.v(l, -10.0 * l, -2.0 * l), worn.at, k, h);
            point(worn.p.rig.arm[1].world, GMath.v(-l, -10.0 * l, -2.0 * l), worn.at, k, i);
            return true;
        } else {
            return false;
        }
    }

    private static void point(GMath.M m, GMath.V v, GMath.V v1, double d, double[] e) {
        GMath.V v2 = v.at(m).sub(v1);
        double f = -Math.sin(d);
        double g = Math.cos(d);
        double[] h = m.e;
        axis(v2.x, v2.y, v2.z, 1.0, f, g, e, 0);
        axis(h[0], h[1], h[2], 1.0, f, g, e, 3);
        axis(h[4], h[5], h[6], 1.0, f, g, e, 6);
        axis(h[8], h[9], h[10], -1.0, f, g, e, 9);
    }

    private static void axis(
            double d, double e, double f, double g, double h, double i, double[] j, int k) {
        j[k] = (-i * d + h * f) * g;
        j[k + 1] = e * g;
        j[k + 2] = (h * d + i * f) * g;
    }

    public static void prepareOrgan() {
        GothicAudio.want("organ_rite");
        ready("organ");
    }

    public static void playOrgan() {
        organWanted = true;
        organAsked = System.nanoTime();
        prepareOrgan();
    }

    public static boolean performing() {
        if (organWanted) {
            return true;
        }

        LocalPlayer localPlayer = Minecraft.getInstance().player;
        GothicCosmetics.Worn worn =
                !WORN.isEmpty() && localPlayer != null
                        ? (GothicCosmetics.Worn) WORN.get(localPlayer)
                        : null;
        return worn != null && worn.p.emoting;
    }

    private static void organ(Minecraft minecraft, LocalPlayer localPlayer) {
        GothicCosmetics.Worn worn = (GothicCosmetics.Worn) WORN.get(localPlayer);
        if (organWanted) {
            if (System.nanoTime() - organAsked > 10000000000L) {
                organWanted = false;
                return;
            }

            if (!(ready("organ") & GothicAudio.loaded("organ_rite"))) {
                return;
            }

            organWanted = false;
            GothicRide.leave();
            worn = worn(localPlayer);
            worn.seen = true;
            Vec3 vec3 = localPlayer.position();
            if (!worn.p.startEmote(GMath.v(vec3.x, vec3.y, vec3.z), kitYaw(localPlayer.yBodyRot))) {
                localPlayer.sendOverlayMessage(Component.literal("Not enough room for the organ here"));
                return;
            }

            hurtBefore = localPlayer.hurtTime;
            viewBefore = minecraft.options.getCameraType();
            organView = viewBefore.isFirstPerson();
            if (organView) {
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
        }

        if (worn != null) {
            if (worn.p.emoting || worn.p.organ().visible()) {
                worn.seen = true;
            }

            if (!worn.p.emoting && organView) {
                organView = false;
                if (minecraft.options.getCameraType() == CameraType.THIRD_PERSON_BACK) {
                    minecraft.options.setCameraType(viewBefore);
                }
            }
        }
    }

    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer localPlayer = minecraft.player;
        GothicCosmetics.Worn worn =
                localPlayer != null && !WORN.isEmpty()
                        ? (GothicCosmetics.Worn) WORN.get(localPlayer)
                        : null;
        if (worn != null && worn.p.emoting) {
            Options options = minecraft.options;
            boolean bl = localPlayer.hurtTime > hurtBefore;
            hurtBefore = localPlayer.hurtTime;
            if (bl
                    || !localPlayer.isAlive()
                    || !localPlayer.onGround()
                    || localPlayer.isPassenger()
                    || options.keyUp.isDown()
                    || options.keyDown.isDown()
                    || options.keyLeft.isDown()
                    || options.keyRight.isDown()
                    || options.keyJump.isDown()
                    || options.keyShift.isDown()
                    || minecraft.gui.screen() == null && options.keyAttack.isDown()) {
                stopOrgan();
            }
        }
    }

    public static void stopOrgan() {
        organWanted = false;
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        GothicCosmetics.Worn worn =
                localPlayer == null ? null : (GothicCosmetics.Worn) WORN.get(localPlayer);
        if (worn != null) {
            worn.p.stopEmote();
        }
    }

    public static Vec3 cameraOffset() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer localPlayer = minecraft.player;
        GothicCosmetics.Worn worn =
                localPlayer != null && !WORN.isEmpty()
                        ? (GothicCosmetics.Worn) WORN.get(localPlayer)
                        : null;
        double d = worn == null ? 4.0 : (worn.p.emoting ? 5.5 : (GothicRide.driving() ? 7.5 : 4.0));
        long l = System.nanoTime();
        double e = Math.min(0.1, (l - reachAt) / 1.0E9);
        reachAt = l;
        reach = reach + (d - reach) * (1.0 - Math.exp(-e * 4.0));
        if (d == 4.0 && reach < 4.01) {
            reach = 4.0;
        }

        Vec3 vec3 = null;
        if (reach > 4.0
                && !minecraft.options.getCameraType().isFirstPerson()
                && minecraft.level != null) {
            Vec3 vec31 =
                    localPlayer.getEyePosition(
                            minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false));
            Vec3 vec32 = minecraft.gameRenderer.mainCamera().position();
            Vec3 vec33 = vec32.subtract(vec31);
            double f = vec33.length();
            if (f > 0.5) {
                vec33 = vec33.scale(1.0 / f);
                BlockHitResult blockHitResult =
                        minecraft.level.clip(
                                new ClipContext(
                                        vec31,
                                        vec31.add(vec33.scale(reach + 0.3)),
                                        Block.VISUAL,
                                        Fluid.NONE,
                                        localPlayer));
                double g =
                        blockHitResult.getType() == Type.MISS
                                ? reach
                                : Math.min(
                                        reach,
                                        blockHitResult.getLocation().distanceTo(vec31) - 0.3);
                if (g > f) {
                    vec3 = vec33.scale(g - f);
                }
            }
        }

        if (worn != null && worn.p.shake > 0.02) {
            double h = worn.p.shake * 0.03;
            double i = l / 1.0E9;
            Vec3 vec34 =
                    new Vec3(
                            Math.sin(i * 71.0) * h,
                            Math.sin(i * 83.0 + 1.0) * h,
                            Math.sin(i * 67.0 + 2.0) * h);
            vec3 = vec3 == null ? vec34 : vec3.add(vec34);
        }

        return vec3;
    }

    public static boolean hidesHand() {
        return firstPerson(Minecraft.getInstance())
                && (GothicRide.driving() || performing() && !organWanted);
    }

    public static boolean mutes(SoundInstance soundInstance) {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (soundInstance != null && localPlayer != null && !WORN.isEmpty()) {
            GothicCosmetics.Worn worn = (GothicCosmetics.Worn) WORN.get(localPlayer);
            if (worn != null && (worn.p.on.player || GothicRide.driving())) {
                String string = soundInstance.getIdentifier().getPath();
                if (!string.endsWith(".step")
                        && !string.equals("entity.player.small_fall")
                        && !string.equals("entity.player.big_fall")) {
                    return false;
                }

                double d = soundInstance.getX() - localPlayer.getX();
                double e = soundInstance.getY() - localPlayer.getY();
                double f = soundInstance.getZ() - localPlayer.getZ();
                return d * d + f * f < 0.7 && Math.abs(e) < 1.5;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private static void forget() {
        for (GothicCosmetics.Worn worn : WORN.values()) {
            AUDIO.fade(worn, null);
        }

        WORN.clear();
        GothicRide.reset();
        AUDIO.stopAll();
        organView = false;
        organWanted = false;
    }

    public static void release() {
        Minecraft minecraft = Minecraft.getInstance();
        Runnable runnable =
                () -> {
                    forget();
                    AUDIO.close();
                    RENDERER.close();
                    pipes = false;
                };
        if (minecraft.isSameThread()) {
            runnable.run();
        } else {
            minecraft.execute(runnable);
        }
    }

    static final class Sounds implements GothicFx.Audio {
        final Object owner;
        boolean own;

        Sounds(Object object, boolean bl) {
            this.owner = object;
            this.own = bl;
        }

        private static float range(String string) {
            return string.equals("organ_rite")
                    ? 48.0F
                    : (!string.equals("engine_loop")
                                    && !string.equals("hover_loop")
                                    && !string.equals("hearse_rise")
                            ? 18.0F
                            : 32.0F);
        }

        private static double[] at(GMath.V v) {
            return new double[] {v.x, v.y + 1.0, v.z};
        }

        @Override
        public void play(String string, GMath.V v, double d, double e) {
            if (this.own) {
                GothicCosmetics.AUDIO.play(this.owner, string, (float) d, (float) e, null, 0.0F);
            } else {
                GothicAudio gothicAudio = GothicCosmetics.AUDIO;
                Object object = this.owner;
                String string1 = String.valueOf(string);
                gothicAudio.play(
                        object, string1 + "_3d", (float) d, (float) e, at(v), range(string));
            }
        }

        @Override
        public void loop(String string, GMath.V v, double d, double e) {
            String string3;
            if (this.own) {
                string3 = string;
            } else {
                String string1 = String.valueOf(string);
                string3 = string1 + "_3d";
            }

            GothicCosmetics.AUDIO.follow(
                    this.owner,
                    string3,
                    (float) d,
                    (float) e,
                    this.own ? null : at(v),
                    range(string));
            if (this.own) {
                String string2 = String.valueOf(string);
                string3 = string2 + "_3d";
            } else {
                string3 = string;
            }

            GothicCosmetics.AUDIO.fade(this.owner, string3);
        }

        @Override
        public void stop(String string) {
            GothicCosmetics.AUDIO.fade(this.owner, string);
            GothicAudio gothicAudio = GothicCosmetics.AUDIO;
            Object object = this.owner;
            String string1 = String.valueOf(string);
            gothicAudio.fade(object, string1 + "_3d");
        }

    }

    static final class Worn {
        final Player who;
        final boolean self;
        final GothicPlayer p;
        final GothicPlayer.In in = new GothicPlayer.In();
        final double[][] cap = new double[6][6];
        final double[][] lead = new double[6][];
        final double[][] arm = new double[2][3];
        final double[] weight = new double[2];
        final GMath.V capPos = new GMath.V();
        final GMath.V at = new GMath.V();
        GMath.Q capBody;
        int capFrame = -10;
        double leadYaw;
        boolean leads;
        boolean placed;
        boolean seen;
        boolean carry;
        boolean draws;

        Worn(Player player, boolean bl) {
            this.who = player;
            this.self = bl;
            this.p = new GothicPlayer(GothicCosmetics.BLOCKS, new GothicCosmetics.Sounds(this, bl));
        }
    }
}
