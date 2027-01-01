package dev.clarity.modules.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;
import dev.clarity.Clarity;
import dev.clarity.Unload;
import dev.clarity.WorldRenderEvent;
import dev.clarity.compat.GLFW;
import dev.clarity.compat.Swings;
import dev.clarity.keybind.KeybindHandler;
import dev.clarity.modules.ModuleBase;
import dev.clarity.render.PoseCapture;
import dev.clarity.render.StreamProofCameraState;
import dev.clarity.render.gothic.GothicAssets;
import dev.clarity.render.gothic.GothicAudio;
import dev.clarity.render.gothic.GothicCosmetics;
import dev.clarity.render.gothic.GothicGpu;
import dev.clarity.render.gothic.GothicRenderer;
import dev.clarity.render.gothic.GothicStage;
import dev.clarity.render.gothic.GothicTheme;
import dev.clarity.render.gothic.GothicWorld;
import dev.clarity.render.worldfx.GoreFx;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.ArrowRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class GothicArms extends ModuleBase {
    public static GothicArms INSTANCE;
    private static final float FAR_SHOT = 48.0F;
    private static final float NEAR = 24.0F;
    private static final float SNIPER_SHOT = 128.0F;
    private static final double REACH = 256.0;
    private GothicStage stage;
    private GothicRenderer renderer;
    private final GothicAudio audio = new GothicAudio();
    private final Map<Item, GothicStage.Weapon> items = new IdentityHashMap<>();
    private final Map<Item, Boolean> misses = new IdentityHashMap<>();
    private String mapping = "";
    private long last;
    private long pressedAt;
    private long releasedAt;
    private long warned;
    private int slot = -1;
    private int usedTicks;
    private Item held;
    private GothicStage.Weapon selected;
    private boolean pressed;
    private boolean tapped;
    private boolean using;
    private boolean charged;
    private boolean visible;
    private boolean shown;
    private boolean ready;
    private boolean broken;
    private double pull;
    private float lastYaw;
    private float lastPitch;
    private boolean haveLook;
    private boolean stepped;
    private boolean paint;
    private double origX;
    private double origY;
    private double origZ;
    private Object level;
    private final Map<String, Boolean> keys = new HashMap<>();
    private final Map<Player, GothicArms.Other> others = new WeakHashMap<>();
    private final Map<AbstractArrow, Boolean> arrows = new WeakHashMap<>();
    private final Map<AbstractArrow, GothicArms.Shot> shots = new IdentityHashMap<>();
    private final Map<Object, AbstractArrow> arrowStates = new WeakHashMap<>();
    private static final float STANCE = 0.75F;

    public GothicArms() {
        super("Gothic Arms", "Visual");
        INSTANCE = this;
        WorldRenderEvent.register(GothicArms::world);
    }

    @Override
    public void onEnable() {
        this.broken = false;
        this.last = 0L;
    }

    @Override
    public void onDisable() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null) {
            Runnable runnable = this::release;
            if (minecraft.isSameThread()) {
                runnable.run();
            } else {
                minecraft.execute(runnable);
            }
        }
    }

    private void release() {
        if (!this.isEnabled()) {
            this.drop();
            this.audio.close();
            if (this.renderer != null) {
                this.renderer.close();
            }

            this.renderer = null;
            this.stage = null;
            GothicAssets.releaseTextures();
            GothicWorld.release();
            this.others.clear();
            this.arrows.clear();
            this.shots.clear();
            synchronized (this.arrowStates) {
                this.arrowStates.clear();
            }
        }
    }

    private void drop() {
        this.audio.stopOwn();
        if (this.stage != null) {
            if (this.stage.orbiting) {
                this.stage.orbit(false);
            }

            this.stage.leave();
        }

        this.selected = null;
        this.held = null;
        this.slot = -1;
        this.pressed =
                this.tapped =
                        this.using =
                                this.charged =
                                        this.visible =
                                                this.shown = this.ready = this.haveLook = false;
        this.pull = 0.0;
    }

    public static boolean active() {
        return INSTANCE != null && INSTANCE.isEnabled() && !Unload.isUnloaded();
    }

    private static boolean matches(String string, String string1) {
        boolean bl = string1.endsWith("_sword");
        boolean bl1 = string1.endsWith("_axe");

        return switch (string) {
            case "Swords" -> bl;
            case "Axes" -> bl1;
            case "Swords & Axes" ->
                    bl || bl1;
            case "Crossbow" ->
                    string1.equals("crossbow");
            case "Mace" ->
                    string1.equals("mace");
            case "Trident" ->
                    string1.equals("trident");
            case "Spears" ->
                    string1.endsWith("_spear");
            case "Hoes" ->
                    string1.endsWith("_hoe");
            case "Spyglass" ->
                    string1.equals("spyglass");
            default -> false;
        };
    }

    public static GothicStage.Weapon weapon(ItemStack itemStack) {
        GothicArms gothicArms = INSTANCE;
        return gothicArms != null && itemStack != null && !itemStack.isEmpty() && active()
                ? gothicArms.map(itemStack.getItem())
                : null;
    }

    private GothicStage.Weapon map(Item item) {
        String string = (String) this.getSetting("Dagger", "Swords");
        String string1 = (String) this.getSetting("AK-47", "Crossbow");
        String string2 = (String) this.getSetting("Pistol", "Mace");
        String string3 = (String) this.getSetting("Sniper", "Spyglass");
        boolean bl = (Boolean) this.getSetting("Bow", true);
        String string10 = String.valueOf(bl);
        String string9 = String.valueOf(string3);
        String string8 = String.valueOf(string2);
        String string7 = String.valueOf(string1);
        String string6 = String.valueOf(string);
        String string4 =
                string6 + "|" + string7 + "|" + string8 + "|" + string9 + "|"
                        + string10;
        if (!string4.equals(this.mapping)) {
            this.mapping = string4;
            this.items.clear();
            this.misses.clear();
        }

        GothicStage.Weapon weapon = (GothicStage.Weapon) this.items.get(item);
        if (weapon == null && !this.misses.containsKey(item)) {
            String string5 = BuiltInRegistries.ITEM.getKey(item).getPath();
            if (string5.equals("bow")) {
                weapon = bl ? GothicStage.Weapon.BOW : null;
            } else if (matches(string1, string5)) {
                weapon = GothicStage.Weapon.AK47;
            } else if (matches(string2, string5)) {
                weapon = GothicStage.Weapon.PISTOL;
            } else if (matches(string3, string5)) {
                weapon = GothicStage.Weapon.SNIPER;
            } else if (matches(string, string5)) {
                weapon = GothicStage.Weapon.DAGGER;
            }

            if (weapon == null) {
                this.misses.put(item, true);
            } else {
                this.items.put(item, weapon);
            }

            return weapon;
        } else {
            return weapon;
        }
    }

    public static boolean handles(ItemStack itemStack) {
        return weapon(itemStack) != null;
    }

    private static boolean gun(GothicStage.Weapon weapon) {
        return weapon == GothicStage.Weapon.AK47
                || weapon == GothicStage.Weapon.PISTOL
                || weapon == GothicStage.Weapon.SNIPER;
    }

    private boolean firstPerson() {
        return (Boolean) this.getSetting("First Person", true);
    }

    public static boolean hidesHand() {
        GothicArms gothicArms = INSTANCE;
        return active()
                && gothicArms.ready
                && gothicArms.visible
                && !StreamProofCameraState.insideStreamPass
                && weapon(Minecraft.getInstance().player.getMainHandItem()) != null;
    }

    private static boolean view(Minecraft minecraft, LocalPlayer localPlayer) {
        if (minecraft.options.getCameraType().isFirstPerson()
                && minecraft.getCameraEntity() == localPlayer
                && !localPlayer.isSpectator()
                && !localPlayer.isSleeping()
                && !Freecam.isActive()
                && !Emotes.hidesHand()) {
            try {
                return !GoreFx.cameraActive();
            } catch (Throwable throwable) {
                return true;
            }
        } else {
            return false;
        }
    }

    private boolean key(Minecraft minecraft, String string, String string1) {
        if (minecraft.gui.screen() != null) {
            return this.keys.getOrDefault(string, false);
        }

        int i = KeybindHandler.glfwKeyCode((String) this.getSetting(string, string1));
        return i != -1 && GLFW.glfwGetKey(minecraft.getWindow().handle(), i) == 1;
    }

    private boolean hit(Minecraft minecraft, String string, String string1) {
        boolean bl = this.key(minecraft, string, string1);
        boolean bl1 = Boolean.TRUE.equals(this.keys.put(string, bl));
        return bl && !bl1;
    }

    public static void frame() {
        GothicArms gothicArms = INSTANCE;
        if (active() && !StreamProofCameraState.insideStreamPass) {
            try {
                gothicArms.begin();
                if (gothicArms.paint && gothicArms.renderer != null && !gothicArms.broken) {
                    gothicArms.renderer.draw(
                            gothicArms.stage, gothicArms.resolution(), !gothicArms.visible);
                }
            } catch (Throwable throwable) {
                gothicArms.fail(throwable);
            }

            gothicArms.stepped = gothicArms.paint = false;
        }
    }

    private void fail(Throwable throwable) {
        this.visible = this.ready = this.paint = false;
        this.broken = true;
        long l = System.nanoTime();
        if (l - this.warned > 10000000000L) {
            this.warned = l;
            Clarity.LOGGER.warn("[Clarity] Gothic Arms failed to render", throwable);
        }
    }

    private void begin() {
        if (!this.stepped) {
            this.stepped = true;

            try {
                this.run();
            } catch (Throwable throwable) {
                this.fail(throwable);
            }
        }
    }

    private static boolean scoped() {
        GothicArms gothicArms = INSTANCE;
        if (active() && !StreamProofCameraState.insideStreamPass) {
            gothicArms.begin();
            return gothicArms.ready
                    && gothicArms.visible
                    && gothicArms.selected == GothicStage.Weapon.SNIPER;
        } else {
            return false;
        }
    }

    public static float fov(float f) {
        return scoped() ? (float) INSTANCE.stage.worldFov(f) : f;
    }

    public static float yaw(float f) {
        return scoped() ? f - (float) Math.toDegrees(INSTANCE.stage.swayYaw()) : f;
    }

    public static float pitch(float f) {
        return scoped()
                ? Math.max(
                        -90.0F,
                        f
                                - (float)
                                        Math.toDegrees(
                                                INSTANCE.stage.recoilPitch()
                                                        + INSTANCE.stage.swayPitch()))
                : f;
    }

    private static boolean aimed() {
        GothicArms gothicArms = INSTANCE;
        return active()
                && gothicArms.ready
                && gothicArms.visible
                && gothicArms.selected == GothicStage.Weapon.SNIPER;
    }

    public static double sensitivity() {
        return aimed() ? INSTANCE.stage.aimSensitivity() : 1.0;
    }

    public static boolean hidesCrosshair() {
        return aimed() && INSTANCE.stage.aimS > 0.1;
    }

    public static boolean blocksUse() {
        GothicArms gothicArms = INSTANCE;
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (localPlayer != null
                && active()
                && gothicArms.firstPerson()
                && weapon(localPlayer.getMainHandItem()) == GothicStage.Weapon.SNIPER) {
            return switch ((String) gothicArms.getSetting("Sniper", "Spyglass")) {
                case "Crossbow", "Trident", "Spears" ->
                        false;
                default -> true;
            };
        } else {
            return false;
        }
    }

    private static void world(PoseStack poseStack, float f) {
        GothicArms gothicArms = INSTANCE;
        if (active()
                && gothicArms.renderer != null
                && gothicArms.stage != null
                && !gothicArms.broken
                && !StreamProofCameraState.insideStreamPass) {
            if (gothicArms.ready
                            && gothicArms.visible
                            && gothicArms.selected == GothicStage.Weapon.SNIPER
                    || gothicArms.stage.worldBusy()) {
                try {
                    Vec3 vec3 = Minecraft.getInstance().gameRenderer.mainCamera().position();
                    gothicArms.renderer.world(
                            gothicArms.stage,
                            poseStack.last().pose(),
                            vec3.x - gothicArms.origX,
                            vec3.y - gothicArms.origY,
                            vec3.z - gothicArms.origZ);
                } catch (Throwable throwable) {
                    gothicArms.fail(throwable);
                }
            }
        }
    }

    private void anchor(LocalPlayer localPlayer) {
        if (!this.stage.worldBusy()) {
            this.origX = Math.floor(localPlayer.getX());
            this.origY = Math.floor(localPlayer.getY());
            this.origZ = Math.floor(localPlayer.getZ());
        }
    }

    private double[] local(Vec3 vec3) {
        return new double[] {vec3.x - this.origX, vec3.y - this.origY, vec3.z - this.origZ};
    }

    private void eye(LocalPlayer localPlayer, float f) {
        double d = Math.toRadians(localPlayer.getViewYRot(f)) - this.stage.swayYaw();
        double e = Math.toRadians(localPlayer.getViewXRot(f)) - this.stage.swayPitch();
        double g = Math.cos(d);
        double h = Math.sin(d);
        double i = Math.cos(e);
        double j = Math.sin(e);
        double[] k = this.local(localPlayer.getEyePosition(f));
        this.stage.worldCam =
                new double[] {
                    -g, 0.0, -h, 0.0, -h * j, i, g * j, 0.0, h * i, j, -g * i, 0.0, k[0], k[1],
                    k[2], 1.0
                };
    }

    private GothicStage.Hit trace(LivingEntity livingEntity, Vec3 vec3, Vec3 vec31) {
        Minecraft minecraft = Minecraft.getInstance();
        Vec3 vec32 = vec3.add(vec31.scale(256.0));
        BlockHitResult blockHitResult =
                minecraft.level.clip(
                        new ClipContext(vec3, vec32, Block.COLLIDER, Fluid.NONE, livingEntity));
        boolean bl = blockHitResult.getType() != Type.MISS;
        Vec3 vec33 = bl ? blockHitResult.getLocation() : null;
        double d = bl ? vec33.distanceToSqr(vec3) : 65536.0;
        Entity entity = null;

        for (Entity entity1 : minecraft.level.entitiesForRendering()) {
            if (entity1 != livingEntity
                    && !entity1.isSpectator()
                    && entity1.isPickable()
                    && entity1 != livingEntity.getVehicle()) {
                Vec3 vec34 =
                        (Vec3)
                                entity1.getBoundingBox()
                                        .inflate(entity1.getPickRadius())
                                        .clip(vec3, vec32)
                                        .orElse(null);
                if (vec34 != null && !(vec34.distanceToSqr(vec3) >= d)) {
                    d = vec34.distanceToSqr(vec3);
                    vec33 = vec34;
                    entity = entity1;
                }
            }
        }

        if (vec33 == null) {
            return null;
        } else if (entity == null) {
            Direction direction = blockHitResult.getDirection();
            return new GothicStage.Hit(
                    this.local(vec33),
                    new double[] {direction.getStepX(), direction.getStepY(), direction.getStepZ()},
                    false);
        } else {
            return new GothicStage.Hit(
                    this.local(vec33),
                    new double[] {-vec31.x, -vec31.y, -vec31.z},
                    entity instanceof LivingEntity || entity instanceof EndCrystal);
        }
    }

    private GothicStage.Hit shot() {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        double[] d = this.stage.worldCam;
        this.stage.sparkFloor = localPlayer.getY() - this.origY;
        return this.trace(
                localPlayer,
                new Vec3(d[12] + this.origX, d[13] + this.origY, d[14] + this.origZ),
                new Vec3(-d[8], -d[9], -d[10]));
    }

    private void remote(Player player, LocalPlayer localPlayer) {
        Vec3 vec3 = player.getEyePosition();
        Vec3 vec31 = player.getViewVector(1.0F);
        this.audio.at("sniper_far", 0.75F, 1.0F, vec3.x, vec3.y, vec3.z, 128.0F);
        GothicStage.Hit hit = this.stage == null ? null : this.trace(player, vec3, vec31);
        Vec3 vec32 =
                hit == null
                        ? vec3.add(vec31.scale(60.0))
                        : new Vec3(
                                hit.pos()[0] + this.origX,
                                hit.pos()[1] + this.origY,
                                hit.pos()[2] + this.origZ);
        if (hit != null) {
            this.audio.at(
                    hit.target() ? "lantern_break_3d" : "stone_hit_3d",
                    hit.target() ? 0.7F : 0.45F,
                    1.0F,
                    vec32.x,
                    vec32.y,
                    vec32.z,
                    48.0F);
        }

        double d =
                Math.max(
                        0.0,
                        Math.min(
                                vec32.distanceTo(vec3),
                                localPlayer.getEyePosition().subtract(vec3).dot(vec31)));
        Vec3 vec33 = vec3.add(vec31.scale(d));
        if (d > 3.0 && vec33.distanceToSqr(localPlayer.getEyePosition()) < 16.0) {
            this.audio.at("tracer_whiz_3d", 0.55F, 1.0F, vec33.x, vec33.y, vec33.z, 24.0F);
        }

        if (this.stage != null && this.prepareTrail()) {
            if (this.selected == null) {
                if (!this.stage.worldBusy()) {
                    this.stage.ghost = true;
                    this.stage.select(GothicStage.Weapon.SNIPER);
                    this.stage.leave();
                }

                this.anchor(localPlayer);
            }

            this.stage.sparkFloor = player.getY() - this.origY;
            double e = Math.toRadians(player.getYRot());
            Vec3 vec34 =
                    vec3.add(vec31.scale(1.1)).add(-Math.cos(e) * 0.25, -0.25, -Math.sin(e) * 0.25);
            GothicStage.Hit hit1 =
                    hit == null
                            ? null
                            : new GothicStage.Hit(this.local(vec32), hit.normal(), hit.target());
            this.stage.remoteShot(this.local(vec34), this.local(vec32), hit1);
        }
    }

    private boolean prepareTrail() {
        GothicAudio.preload(true);
        GothicAssets.Kit kit = GothicAssets.kit();
        boolean bl = GothicRenderer.effects(true);
        if (kit == null) {
            return false;
        }

        this.create(kit);
        return this.renderer.pipelines(false, true) && bl;
    }

    private void create(GothicAssets.Kit kit) {
        if (this.renderer == null) {
            this.renderer = new GothicRenderer(kit);
        }

        if (this.stage == null) {
            this.stage = new GothicStage(kit.animations, this.audio, Math::random);
            this.stage.onShot = this::shot;
        }
    }

    private void run() {
        Minecraft minecraft = Minecraft.getInstance();
        long l = System.nanoTime();
        double d = this.last == 0L ? 0.0 : (l - this.last) / 1.0E9;
        this.last = l;
        LocalPlayer localPlayer = minecraft.player;
        if (minecraft.level != this.level) {
            this.level = minecraft.level;
            if (this.selected != null) {
                this.drop();
            }

            if (this.stage != null) {
                this.stage.clearWorld();
            }
        }

        if (minecraft.level != null && localPlayer != null) {
            boolean bl = minecraft.isPaused();
            this.audio.volume =
                    Math.max(0.0F, Math.min(1.0F, (Float) this.getSetting("Volume", 1.0F)));
            this.audio.frame(bl);
            GothicTheme.update("Theme".equals(this.getSetting("Colors", "Theme")), d);
            GothicWorld.pump();
            if (!this.broken && GothicGpu.supported()) {
                GothicAssets.quality("Low".equals(this.getSetting("Texture Quality", "High")));
                if (GothicAssets.pending()) {
                    GothicAssets.pump();
                }

                ItemStack itemStack = localPlayer.getMainHandItem();
                GothicStage.Weapon weapon = localPlayer.isAlive() ? weapon(itemStack) : null;
                if (weapon != null && this.firstPerson()) {
                    if (!this.prepare(weapon)) {
                        this.visible = false;
                    } else {
                        int j = localPlayer.getInventory().getSelectedSlot();
                        if (this.selected != weapon
                                || this.slot != j
                                || this.held != itemStack.getItem()) {
                            if (this.stage.orbiting) {
                                this.stage.orbit(false);
                            }

                            this.audio.stopOwn();
                            this.anchor(localPlayer);
                            this.stage.ghost = false;
                            this.stage.select(weapon);
                            this.stage.move("idle");
                            this.selected = weapon;
                            this.slot = j;
                            this.held = itemStack.getItem();
                            this.pressed = this.tapped = this.using = false;
                            this.charged = CrossbowItem.isCharged(itemStack);
                            this.haveLook = false;
                        }

                        this.ready = true;
                        this.shown = view(minecraft, localPlayer);
                        this.visible = this.shown && !minecraft.gui.hud.isHidden();
                        this.paint = this.visible || this.stage.worldBusy();
                        if (!bl) {
                            float f =
                                    minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
                            this.input(minecraft, localPlayer, itemStack, weapon, l, f);
                            this.look(localPlayer, f, d);
                            this.others(minecraft, localPlayer);
                            if (weapon == GothicStage.Weapon.SNIPER) {
                                this.eye(localPlayer, f);
                            }

                            this.stage.update(d, minecraft.getWindow().getHeight());
                            this.paint = this.visible || this.stage.worldBusy();
                        }
                    }
                } else {
                    if (this.selected != null) {
                        this.drop();
                    }

                    if (this.firstPerson()) {
                        for (int i = 0; i < 9; i++) {
                            GothicStage.Weapon weapon1 =
                                    weapon(localPlayer.getInventory().getItem(i));
                            if (weapon1 != null) {
                                this.prepare(weapon1);
                                break;
                            }
                        }
                    }

                    if (!bl) {
                        this.others(minecraft, localPlayer);
                        if (this.stage != null && this.stage.worldBusy()) {
                            this.stage.update(d, minecraft.getWindow().getHeight());
                            this.paint = true;
                        }
                    } else {
                        this.paint = this.stage != null && this.stage.worldBusy();
                    }
                }
            }
        } else {
            if (this.selected != null) {
                this.drop();
            }

            this.audio.stopAll();
        }
    }

    private float resolution() {
        return switch ((String) this.getSetting("Weapon Resolution", "1.5x")) {
            case "1x" -> 1.0F;
            case "2x" -> 2.0F;
            default -> 1.5F;
        };
    }

    private boolean prepare(GothicStage.Weapon weapon) {
        GothicAudio.preload(false);
        if (weapon == GothicStage.Weapon.SNIPER) {
            GothicAudio.preload(true);
        }

        GothicAssets.Kit kit = GothicAssets.kit();
        boolean bl = GothicRenderer.textures(weapon);
        if (kit == null) {
            return false;
        }

        this.create(kit);
        boolean bl1 = this.renderer.pipelines(false, weapon == GothicStage.Weapon.SNIPER);
        return bl1 && bl;
    }

    private void input(
            Minecraft minecraft,
            LocalPlayer localPlayer,
            ItemStack itemStack,
            GothicStage.Weapon weapon,
            long l,
            float f) {
        boolean bl = minecraft.gui.screen() == null;
        boolean bl1 =
                bl
                        && minecraft.options.keyAttack.isDown()
                        && !localPlayer.isSpectator()
                        && !this.stage.orbiting;
        if (weapon != GothicStage.Weapon.BOW) {
            if (bl1 && !this.pressed) {
                this.stage.press();
                this.pressed = true;
                this.tapped = false;
                this.pressedAt = l;
            } else if (!bl1 && this.pressed) {
                this.stage.release();
                this.pressed = false;
            } else if (this.tapped) {
                this.stage.press();
                this.stage.release();
                this.pressedAt = l;
            }

            this.tapped = false;
            boolean bl2 = CrossbowItem.isCharged(itemStack);
            if (this.charged && !bl2) {
                this.stage.press();
                if (!this.pressed) {
                    this.stage.release();
                }
            }

            this.charged = bl2;
        } else {
            boolean bl4 = localPlayer.isUsingItem() && localPlayer.getUseItem() == itemStack;
            if (bl4) {
                this.usedTicks = localPlayer.getTicksUsingItem();
                this.pull = power((this.usedTicks + f) / 20.0F);
                this.stage.bowPull(this.pull);
            } else if (this.using) {
                this.stage.bowRelease(
                        power(this.usedTicks / 20.0F) < 0.1F
                                        && power((this.usedTicks + 1) / 20.0F) < 0.1F
                                ? 0.0
                                : this.pull);
                this.releasedAt = l;
            }

            this.using = bl4;
        }

        if (weapon == GothicStage.Weapon.SNIPER) {
            if (this.shown && bl && minecraft.options.keyUse.isDown() && !this.stage.orbiting) {
                this.stage.aimStart();
            } else {
                this.stage.aimEnd();
            }
        }

        if (this.hit(minecraft, "Inspect Key", "R") && bl) {
            if (weapon != GothicStage.Weapon.SNIPER) {
                this.stage.inspect();
            } else if (!this.stage.aiming()) {
                this.stage.inspectAnimation();
            }
        }

        if (this.hit(minecraft, "Melee Key", "V") && bl) {
            this.stage.melee();
        }

        if (this.hit(minecraft, "Orbit Key", "NONE") && bl) {
            this.stage.orbit(!this.stage.orbiting);
        }

        this.stage.slowMotion(this.key(minecraft, "Slow Motion Key", "NONE"));
        if (this.hit(minecraft, "Hide Hands Key", "NONE") && bl) {
            this.stage.handsVisible = !this.stage.handsVisible;
        }

        Vec3 vec3 = localPlayer.getDeltaMovement();
        double d =
                Math.hypot(
                        localPlayer.getX() - localPlayer.xo, localPlayer.getZ() - localPlayer.zo);
        boolean bl3 = d > 0.03 && Math.hypot(vec3.x, vec3.z) > 0.001 && !localPlayer.isPassenger();
        this.stage.move(!bl3 ? "idle" : (localPlayer.isSprinting() ? "sprint" : "walk"));
    }

    private static float power(float f) {
        return Math.min(1.0F, (f * f + 2.0F * f) / 3.0F);
    }

    private void look(LocalPlayer localPlayer, float f, double d) {
        float g = localPlayer.getViewYRot(f);
        float h = localPlayer.getViewXRot(f);
        double e = 0.0;
        double i = 0.0;
        if (this.haveLook && d > 1.0E-4) {
            double j = Math.max(d, 0.001);
            e = Math.clamp(-Mth.wrapDegrees(g - this.lastYaw) / j / 240.0, -1.0, 1.0) * 0.04;
            i = Math.clamp(-(h - this.lastPitch) / j / 180.0, -1.0, 1.0) * 0.025;
        }

        this.lastYaw = g;
        this.lastPitch = h;
        this.haveLook = true;
        double k = 1.0 - Math.exp(-d * 9.0);
        this.stage.lookYaw = this.stage.lookYaw + (e - this.stage.lookYaw) * k;
        this.stage.lookPitch = this.stage.lookPitch + (i - this.stage.lookPitch) * k;
    }

    public static boolean onSwing(LivingEntity livingEntity) {
        GothicArms gothicArms = INSTANCE;
        if (active() && gothicArms.firstPerson()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (livingEntity != minecraft.player) {
                return false;
            }

            GothicStage.Weapon weapon = weapon(livingEntity.getMainHandItem());
            if (weapon != null && weapon != GothicStage.Weapon.BOW) {
                if (gothicArms.ready
                        && !gothicArms.pressed
                        && !minecraft.options.keyUse.isDown()
                        && System.nanoTime() - gothicArms.pressedAt > 120000000L) {
                    gothicArms.tapped = true;
                }

                return gun(weapon);
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    public static boolean blocksDigging() {
        if (!active()) {
            return false;
        }

        LocalPlayer localPlayer = Minecraft.getInstance().player;
        return localPlayer != null
                && INSTANCE.firstPerson()
                && gun(weapon(localPlayer.getMainHandItem()));
    }

    public static boolean turn(double d, double e) {
        GothicArms gothicArms = INSTANCE;
        if (active()
                && gothicArms.visible
                && gothicArms.stage != null
                && gothicArms.stage.orbiting) {
            gothicArms.stage.orbitDrag(d, e, Minecraft.getInstance().getWindow().getHeight());
            return true;
        } else {
            return false;
        }
    }

    public static boolean scroll(double d) {
        GothicArms gothicArms = INSTANCE;
        if (!active() || !gothicArms.visible || gothicArms.stage == null) {
            return false;
        }

        if (gothicArms.selected == GothicStage.Weapon.SNIPER && gothicArms.stage.aiming()) {
            gothicArms.stage.scopeZoom(d);
            return true;
        }

        if (!gothicArms.stage.orbiting) {
            return false;
        }

        gothicArms.stage.orbitZoom(d);
        return true;
    }

    private boolean shownOn(LivingEntity livingEntity) {
        return livingEntity instanceof Player && this.getSetting("Third Person", true)
                ? livingEntity == Minecraft.getInstance().player
                        || (Boolean) this.getSetting("Others", true)
                : false;
    }

    public static void item(Object object, Object object1, Object object2, Object object3) {
        GothicArms gothicArms = INSTANCE;
        if (active() && !StreamProofCameraState.insideStreamPass) {
            ItemStack itemStack = (ItemStack) object1;
            GothicStage.Weapon weapon = weapon(itemStack);
            GothicWorld.Place place = GothicWorld.place((ItemDisplayContext) object2);
            if (place != null) {
                LivingEntity livingEntity =
                        object3 instanceof LivingEntity livingEntity1 ? livingEntity1 : null;
                if (livingEntity != null && gothicArms.shownOn(livingEntity)) {
                    boolean bl = place == GothicWorld.Place.HAND_RIGHT == rightHanded(livingEntity);
                    if (livingEntity == Minecraft.getInstance().player
                            && !bl
                            && gun(weapon(livingEntity.getMainHandItem()))) {
                        ((ItemStackRenderState) object).clear();
                    } else if (bl && GothicCosmetics.carries(livingEntity)) {
                        if (weapon == GothicStage.Weapon.BOW) {
                            GothicWorld.warmBow();
                        }

                        ((ItemStackRenderState) object).clear();
                    } else if (weapon != null) {
                        float f =
                                weapon == GothicStage.Weapon.BOW
                                                && bl
                                                        == (livingEntity.getUsedItemHand()
                                                                == InteractionHand.MAIN_HAND)
                                        ? pull(livingEntity)
                                        : 0.0F;
                        GothicWorld.item((ItemStackRenderState) object, weapon, place, f);
                    }
                }
            }
        }
    }

    private static boolean rightHanded(LivingEntity livingEntity) {
        return !(livingEntity instanceof Player player && player.getMainArm() != HumanoidArm.RIGHT);
    }

    private static float pull(LivingEntity livingEntity) {
        if (!livingEntity.isUsingItem()) {
            return 0.0F;
        }

        float f =
                Math.min(
                        1.0F,
                        (livingEntity.getTicksUsingItem()
                                        + Minecraft.getInstance()
                                                .getDeltaTracker()
                                                .getGameTimeDeltaPartialTick(false))
                                / 20.0F);
        return (f * f + f * 2.0F) / 3.0F;
    }

    public static boolean pose(HumanoidModel humanoidModel, Object object) {
        if (!active()) {
            return false;
        }

        if (PoseCapture.entityOf(object) instanceof LivingEntity livingEntity) {
            float[] i =
                    new float[] {
                        humanoidModel.rightArm.xRot,
                        humanoidModel.rightArm.yRot,
                        humanoidModel.rightArm.zRot,
                        humanoidModel.leftArm.xRot,
                        humanoidModel.leftArm.yRot,
                        humanoidModel.leftArm.zRot
                    };
            float f = twist(livingEntity, humanoidModel.head.yRot);
            if (!arms(livingEntity, humanoidModel.head.xRot, humanoidModel.head.yRot, f, i)) {
                return false;
            }

            humanoidModel.rightArm.xRot = i[0];
            humanoidModel.rightArm.yRot = i[1];
            humanoidModel.rightArm.zRot = i[2];
            humanoidModel.leftArm.xRot = i[3];
            humanoidModel.leftArm.yRot = i[4];
            humanoidModel.leftArm.zRot = i[5];
            if (f != 0.0F) {
                float g = Mth.sin(f) * 5.0F;
                float h = Mth.cos(f) * 5.0F;
                humanoidModel.body.yRot = f;
                humanoidModel.rightArm.z = g;
                humanoidModel.rightArm.x = -h;
                humanoidModel.leftArm.z = -g;
                humanoidModel.leftArm.x = h;
            }

            return true;
        } else {
            return false;
        }
    }

    public static boolean carrying() {
        return active()
                && !INSTANCE.broken
                && (Boolean) INSTANCE.getSetting("Third Person", true)
                && "Carry".equals(INSTANCE.getSetting("Third Person Pose", "Carry"));
    }

    public static String carried(Player player) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!carrying()
                || !INSTANCE.shownOn(player)
                || !rightHanded(player)
                || player.isSwimming()
                || player.isSleeping()
                || !player.isAlive()) {
            return null;
        }

        if (player == minecraft.player
                && minecraft.options.getCameraType().isFirstPerson()
                && !Freecam.isActive()) {
            return null;
        }

        GothicStage.Weapon weapon = weapon(player.getMainHandItem());
        return weapon != null && (weapon != GothicStage.Weapon.BOW || !player.isUsingItem())
                ? weapon.id
                : null;
    }

    private static float twist(LivingEntity livingEntity, float f) {
        if (GothicCosmetics.carries(livingEntity)) {
            return 0.0F;
        }

        GothicStage.Weapon weapon = weapon(livingEntity.getMainHandItem());
        return !gun(weapon)
                ? 0.0F
                : Math.clamp(
                        f
                                + (weapon != GothicStage.Weapon.PISTOL
                                        ? (rightHanded(livingEntity) ? 0.75F : -0.75F)
                                        : 0.0F),
                        -1.25F,
                        1.25F);
    }

    private static void support(
            float[] f, int i, float g, float h, float j, float k, float l, float m, float n) {
        int o = 3 - i;
        float p = Mth.sin(f[i]);
        float q = 10.0F * p * Mth.sin(f[i + 1]);
        float r = 10.0F * Mth.cos(f[i]);
        float s = 10.0F * p * Mth.cos(f[i + 1]);
        float t = m * Mth.cos(j) - n * Mth.sin(j);
        float u = m * Mth.sin(j) + n * Mth.cos(j);
        float v = l * g;
        q += v * Mth.cos(k) + u * Mth.sin(k) - 10.0F * g * Mth.cos(h);
        s += u * Mth.cos(k) - v * Mth.sin(k) + 10.0F * g * Mth.sin(h);
        r += t;
        f[o] = -((float) Math.atan2(Math.sqrt(q * q + s * s), r));
        f[o + 1] = (float) Math.atan2(-q, -s);
        f[o + 2] = 0.0F;
    }

    public static boolean arms(LivingEntity livingEntity, float f, float g, float[] h) {
        return arms(livingEntity, f, g, 0.0F, h);
    }

    private static boolean arms(LivingEntity livingEntity, float f, float g, float h, float[] i) {
        GothicArms gothicArms = INSTANCE;
        if (active() && !GothicCosmetics.carries(livingEntity)) {
            GothicStage.Weapon weapon = weapon(livingEntity.getMainHandItem());
            boolean bl =
                    weapon == GothicStage.Weapon.BOW
                            && livingEntity.isUsingItem()
                            && livingEntity.getUsedItemHand() == InteractionHand.MAIN_HAND;
            if ((gun(weapon) || bl)
                    && gothicArms.shownOn(livingEntity)
                    && !livingEntity.isSwimming()
                    && !livingEntity.isFallFlying()
                    && !livingEntity.isSleeping()) {
                boolean bl1 = rightHanded(livingEntity);
                int j = bl1 ? 0 : 3;
                int k = 3 - j;
                float l = bl1 ? 1.0F : -1.0F;
                float m = -1.5708F;
                if (bl) {
                    float n = pull(livingEntity);
                    i[j] = m + f;
                    i[j + 1] = g;
                    i[j + 2] = 0.0F;
                    i[k] = m + f + 0.04F;
                    i[k + 1] = g + (0.55F + 0.62F * n) * l;
                    i[k + 2] = 0.0F;
                } else if (weapon == GothicStage.Weapon.AK47) {
                    i[j] = m + f + 0.3F;
                    i[j + 1] = g - 0.25F * l;
                    i[j + 2] = 0.0F;
                    support(i, j, l, h, f, g, 0.0F, -1.4F, -5.9F);
                } else if (weapon == GothicStage.Weapon.SNIPER) {
                    i[j] = m + f + 0.3F;
                    i[j + 1] = g - 0.25F * l;
                    i[j + 2] = 0.0F;
                    support(i, j, l, h, f, g, 0.0F, -1.4F, -5.9F);
                } else {
                    i[j] = m + f + 0.05F;
                    i[j + 1] = g - 0.51F * l;
                    i[j + 2] = 0.0F;
                    support(i, j, l, h, f, g, 0.97F, 0.2F, -0.35F);
                }

                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private void others(Minecraft minecraft, LocalPlayer localPlayer) {
        if ((Boolean) this.getSetting("Others", true)) {
            for (Player player : minecraft.level.players()) {
                if (player != localPlayer) {
                    GothicArms.Other other =
                            this.others.computeIfAbsent(player, entity -> new GothicArms.Other());
                    boolean bl = player.isSwinging();
                    int i = Swings.time(player);
                    int j = player.isUsingItem() ? player.getTicksUsingItem() : 0;
                    boolean bl1 = bl && (!other.swinging || i < other.swingTime);
                    int k = other.using;
                    other.swinging = bl;
                    other.swingTime = i;
                    other.using = j;
                    GothicStage.Weapon weapon = weapon(player.getMainHandItem());
                    if (weapon != null) {
                        GothicAudio.preload(false);
                        if (weapon == GothicStage.Weapon.SNIPER) {
                            if (!(player.distanceToSqr(localPlayer) > 16384.0)) {
                                this.prepareTrail();
                                long l = System.nanoTime();
                                if (bl1 && l - other.shot > 1100000000L) {
                                    other.shot = l;
                                    this.remote(player, localPlayer);
                                }
                            }
                        } else if (!(player.distanceToSqr(localPlayer) > 2304.0)) {
                            double d = player.getY() + 1.4;
                            if (bl1 && weapon != GothicStage.Weapon.BOW) {
                                switch (weapon) {
                                    case AK47:
                                        this.audio.at(
                                                "ak_fire",
                                                0.75F,
                                                1.0F,
                                                player.getX(),
                                                d,
                                                player.getZ(),
                                                48.0F);
                                        break;
                                    case PISTOL:
                                        this.audio.at(
                                                "pistol_fire",
                                                0.75F,
                                                1.0F,
                                                player.getX(),
                                                d,
                                                player.getZ(),
                                                48.0F);
                                        break;
                                    default:
                                        this.audio.at(
                                                "slash",
                                                0.6F,
                                                1.0F,
                                                player.getX(),
                                                d,
                                                player.getZ(),
                                                24.0F);
                                }
                            }

                            if (weapon == GothicStage.Weapon.BOW && k < 20 && j >= 20) {
                                this.audio.at(
                                        "charge_bling",
                                        0.6F,
                                        1.0F,
                                        player.getX(),
                                        d,
                                        player.getZ(),
                                        24.0F);
                            }
                        }
                    }
                }
            }
        }
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.player != null && active()) {
            long l = System.nanoTime();

            for (Entity entity : minecraft.level.entitiesForRendering()) {
                if (entity instanceof AbstractArrow abstractArrow) {
                    Boolean boolean_ = (Boolean) this.arrows.get(abstractArrow);
                    if (boolean_ == null) {
                        this.arrows.put(abstractArrow, boolean_ = this.fromBow(abstractArrow));
                    }

                    if (boolean_) {
                        GothicArms.Shot shot =
                                this.shots.computeIfAbsent(
                                        abstractArrow, abstractArrow1 -> new GothicArms.Shot());
                        double d =
                                shot.seen == 0L
                                        ? 1.0
                                        : Math.abs(abstractArrow.getX() - shot.x)
                                                + Math.abs(abstractArrow.getY() - shot.y)
                                                + Math.abs(abstractArrow.getZ() - shot.z);
                        shot.moving = d > 1.0E-4;
                        shot.x = abstractArrow.getX();
                        shot.y = abstractArrow.getY();
                        shot.z = abstractArrow.getZ();
                        shot.seen = l;
                    }
                }
            }

            Iterator<GothicArms.Shot> iterator = this.shots.values().iterator();

            while (iterator.hasNext()) {
                if (l - ((GothicArms.Shot) iterator.next()).seen > 1000000000L) {
                    iterator.remove();
                }
            }
        } else {
            this.shots.clear();
        }
    }

    private boolean fromBow(AbstractArrow abstractArrow) {
        if (abstractArrow.getOwner() instanceof Player player) {
            Minecraft minecraft = Minecraft.getInstance();
            return player != minecraft.player && !this.getSetting("Others", true)
                    ? false
                    : weapon(player.getMainHandItem()) == GothicStage.Weapon.BOW
                            || weapon(player.getOffhandItem()) == GothicStage.Weapon.BOW
                            || player == minecraft.player
                                    && System.nanoTime() - this.releasedAt < 1000000000L;
        } else {
            return false;
        }
    }

    public static void note(Object object, Object object1) {
        if (object instanceof AbstractArrow abstractArrow && active()) {
            synchronized (INSTANCE.arrowStates) {
                INSTANCE.arrowStates.put(object1, abstractArrow);
            }
        }
    }

    public static boolean arrow(Object object, Object object1, Object object2) {
        GothicArms gothicArms = INSTANCE;
        if (active() && !StreamProofCameraState.insideStreamPass) {
            AbstractArrow abstractArrow;
            synchronized (gothicArms.arrowStates) {
                abstractArrow = (AbstractArrow) gothicArms.arrowStates.get(object);
            }

            if (abstractArrow == null) {
                return false;
            }

            Boolean boolean_ = (Boolean) gothicArms.arrows.get(abstractArrow);
            if (boolean_ == null) {
                gothicArms.arrows.put(abstractArrow, boolean_ = gothicArms.fromBow(abstractArrow));
            }

            if (!boolean_) {
                return false;
            }

            ArrowRenderState arrowRenderState = (ArrowRenderState) object;
            double d = abstractArrow.getX() - abstractArrow.xo;
            double e = abstractArrow.getY() - abstractArrow.yo;
            double f = abstractArrow.getZ() - abstractArrow.zo;
            float g = (float) Math.sqrt(d * d + e * e + f * f);
            return GothicWorld.arrow(
                    (PoseStack) object1,
                    (SubmitNodeCollector) object2,
                    arrowRenderState.yRot,
                    arrowRenderState.xRot,
                    arrowRenderState.shake,
                    arrowRenderState.lightCoords,
                    arrowRenderState.distanceToCameraSq,
                    g);
        } else {
            return false;
        }
    }

    public static boolean mutes(SoundInstance soundInstance) {
        if (GothicCosmetics.mutes(soundInstance)) {
            return true;
        }

        GothicArms gothicArms = INSTANCE;
        if (active() && soundInstance != null) {
            try {
                Identifier identifier = soundInstance.getIdentifier();
                if (!"minecraft".equals(identifier.getNamespace())) {
                    return false;
                }

                String string = identifier.getPath();
                if (string.equals("entity.arrow.shoot")) {
                    return gothicArms.shoot(soundInstance);
                }

                if (string.equals("entity.arrow.hit") || string.equals("entity.arrow.hit_player")) {
                    return string.endsWith("hit") && gothicArms.land(soundInstance);
                }
            } catch (Throwable throwable) {
            }

            return false;
        } else {
            return false;
        }
    }

    private boolean shoot(SoundInstance soundInstance) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return false;
        }

        for (Player player : minecraft.level.players()) {
            if (!(player.distanceToSqr(soundInstance.getX(), player.getY(), soundInstance.getZ())
                            > 4.0)
                    && !(Math.abs(player.getY() - soundInstance.getY()) > 3.0)) {
                if (player == minecraft.player) {
                    if (this.ready
                            && this.firstPerson()
                            && (weapon(player.getMainHandItem()) == GothicStage.Weapon.BOW
                                    || System.nanoTime() - this.releasedAt < 1500000000L)) {
                        return true;
                    }
                } else if ((Boolean) this.getSetting("Others", true)
                        && weapon(player.getMainHandItem()) == GothicStage.Weapon.BOW) {
                    this.audio.at(
                            "bow_release",
                            0.75F,
                            1.0F,
                            soundInstance.getX(),
                            soundInstance.getY() + 1.4,
                            soundInstance.getZ(),
                            24.0F);
                    return true;
                }
            }
        }

        return false;
    }

    private boolean land(SoundInstance soundInstance) {
        for (GothicArms.Shot shot : this.shots.values()) {
            double d = shot.x - soundInstance.getX();
            double e = shot.y - soundInstance.getY();
            double f = shot.z - soundInstance.getZ();
            if (!(d * d + e * e + f * f > (shot.moving ? 25 : 4))) {
                this.audio.at(
                        "arrow_hit",
                        0.75F,
                        1.0F,
                        soundInstance.getX(),
                        soundInstance.getY(),
                        soundInstance.getZ(),
                        24.0F);
                return true;
            }
        }

        return false;
    }

    private static final class Other {
        boolean swinging;
        int swingTime;
        int using;
        long shot;
    }

    private static final class Shot {
        double x;
        double y;
        double z;
        boolean moving;
        long seen;
    }
}
