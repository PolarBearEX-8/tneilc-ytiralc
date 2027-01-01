package dev.clarity.modules.visual;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import java.util.regex.Pattern;
import dev.clarity.PerFrameEvents;
import dev.clarity.compat.DynamicTexture;
import dev.clarity.compat.Textures;
import dev.clarity.modules.ModuleBase;
import dev.clarity.render.PoseCapture;
import dev.clarity.render.SkinFetch;
import dev.clarity.render.worldfx.DollHop;
import dev.clarity.render.worldfx.DollModel;
import dev.clarity.render.worldfx.DollRig;
import dev.clarity.render.worldfx.KillCredit;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class TotemDolls extends ModuleBase {
    public static TotemDolls INSTANCE;
    private static final float DPX_FP = 0.016F;
    private static final float DPX_TP = 0.0175F;
    private static final float DPX_POP = 0.054320987F;
    private static final float THROW_TIME = 1.1F;
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");
    private final DollRig[] fp = new DollRig[] {new DollRig(), new DollRig()};
    private final Matrix4f[] fpLast = new Matrix4f[] {new Matrix4f(), new Matrix4f()};
    private final long[] fpSeen = new long[2];
    private final int[] fpLight = new int[2];
    private final float[] fpScale = new float[2];
    private final Map<AbstractClientPlayer, TotemDolls.Pair> tp = new WeakHashMap<>();
    private final DollRig popRig = new DollRig();
    private final List<TotemDolls.Ghost> ghosts = new ArrayList<>();
    private final Map<Integer, Float> health = new HashMap<>();
    private final Map<TotemDolls.Skin, DollModel.Mesh> meshes =
            new LinkedHashMap(16, 0.75F, true) {
                @Override
                protected boolean removeEldestEntry(Entry entry) {
                    return this.size() > 24;
                }
            };
    private final Matrix4f[] parts = new Matrix4f[6];
    private TotemDolls.Skin killSkin;
    private TotemDolls.Skin nextSkin;
    private TotemDolls.Skin queuedSkin;
    private final DollHop hop = new DollHop();
    private final DollRig guiRig = new DollRig();
    private long frame;
    private long shown;
    private boolean queued;
    private String nameKey;
    private SkinFetch.Entry nameEntry;
    private Identifier nameTex;
    private Identifier white;
    private boolean nameSlim;

    public TotemDolls() {
        super("Totem Dolls", "Visual");
        INSTANCE = this;

        for (int i = 0; i < this.parts.length; i++) {
            this.parts[i] = new Matrix4f();
        }

        KillCredit.init();
        PerFrameEvents.register(() -> this.frame = System.nanoTime());
    }

    @Override
    public void onDisable() {
        this.ghosts.clear();
        this.tp.clear();

        for (DollRig dollRig : this.fp) {
            dollRig.reset();
        }

        this.popRig.reset();
        this.hop.stop();
        this.queued = false;
        if (this.nextSkin != null) {
            this.killSkin = this.nextSkin;
            this.nextSkin = null;
        }
    }

    public static boolean active() {
        return INSTANCE != null && INSTANCE.isEnabled();
    }

    public static boolean handles(ItemStack itemStack) {
        return active()
                && itemStack != null
                && !itemStack.isEmpty()
                && itemStack.is(Items.TOTEM_OF_UNDYING);
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.player != null) {
            this.health.keySet().removeIf(integer -> minecraft.level.getEntity(integer) == null);

            for (Player player : minecraft.level.players()) {
                if (player != minecraft.player
                        && player instanceof AbstractClientPlayer abstractClientPlayer) {
                    float f = player.getHealth();
                    Float float1 = this.health.put(player.getId(), f);
                    if (float1 != null && float1 > 0.0F && f <= 0.0F && KillCredit.mine(player)) {
                        this.kill(skinOf(abstractClientPlayer));
                    }
                }
            }
        } else {
            this.health.clear();
        }
    }

    private void kill(TotemDolls.Skin skin) {
        if (this.hop.active()) {
            this.queued = true;
            this.queuedSkin = skin;
        } else if (System.nanoTime() - this.shown > 150000000L) {
            this.killSkin = skin;
        } else {
            this.nextSkin = skin;
            this.hop.start(now());
        }
    }

    private static long now() {
        TotemDolls totemDolls = INSTANCE;
        return totemDolls != null && totemDolls.frame != 0L ? totemDolls.frame : System.nanoTime();
    }

    private void hopTick() {
        if (this.hop.active()) {
            boolean bl = this.hop.tick(now());
            if (this.nextSkin != null && (bl || this.hop.wipe() >= 1.0)) {
                this.killSkin = this.nextSkin;
                this.nextSkin = null;
            }

            if (bl && this.queued) {
                this.queued = false;
                this.kill(this.queuedSkin);
            }
        }
    }

    private float wipe() {
        return this.hop.active() && this.nextSkin != null
                ? (float) (-5.5 + 21.25 * this.hop.wipe())
                : Float.NaN;
    }

    private void hop(Matrix4f matrix4f) {
        this.hop.apply(matrix4f);
    }

    public static void onPop(Entity entity) {
        TotemDolls totemDolls = INSTANCE;
        if (totemDolls != null && totemDolls.isEnabled() && entity != null) {
            Minecraft minecraft = Minecraft.getInstance();
            long l = now();
            if (entity instanceof Player player) {
                TotemDolls.Pair pair = (TotemDolls.Pair) totemDolls.tp.get(entity);
                if (pair != null) {
                    int i = player.getMainArm() == HumanoidArm.RIGHT ? 0 : 1;
                    int j =
                            l - pair.seen[i] < 150000000L
                                    ? i
                                    : (l - pair.seen[1 - i] < 150000000L ? 1 - i : -1);
                    if (j >= 0) {
                        pair.rig[j].reset();
                        pair.rig[j].arrive(1.0);
                    }
                }
            }

            if (entity == minecraft.player) {
                totemDolls.popRig.reset();
                int k =
                        l - totemDolls.fpSeen[0] < 150000000L
                                ? 0
                                : (l - totemDolls.fpSeen[1] < 150000000L ? 1 : -1);
                if (k >= 0) {
                    boolean bl = k == 0 == (minecraft.player.getMainArm() == HumanoidArm.RIGHT);
                    if (totemDolls.ghosts.size() > 4) {
                        totemDolls.ghosts.remove(0);
                    }

                    DollRig dollRig = totemDolls.fp[k].copy();
                    dollRig.limits(false);
                    dollRig.limp();
                    dollRig.fling(-6.0, 12.0, 8.0);
                    totemDolls.ghosts.add(
                            new TotemDolls.Ghost(
                                    new Matrix4f(totemDolls.fpLast[k]),
                                    dollRig,
                                    totemDolls.mySkin(),
                                    l,
                                    bl ? 1.0F : -1.0F,
                                    totemDolls.fpScale[k],
                                    totemDolls.fpLight[k]));
                    totemDolls.fp[k].reset();
                    totemDolls.fp[k].arrive(1.0);
                    totemDolls.fpSeen[k] = 0L;
                }
            }
        }
    }

    private static TotemDolls.Skin skinOf(AbstractClientPlayer abstractClientPlayer) {
        PlayerSkin playerSkin = abstractClientPlayer.getSkin();
        return new TotemDolls.Skin(
                playerSkin.body().texturePath(), playerSkin.model() == PlayerModelType.SLIM);
    }

    private TotemDolls.Skin mySkin() {
        Minecraft minecraft = Minecraft.getInstance();
        String string = (String) this.getSetting("Skin", "Last Kill");
        if ("Name".equals(string)) {
            TotemDolls.Skin skin = this.nameSkin();
            if (skin != null) {
                return skin;
            }
        } else if ("Last Kill".equals(string) && this.killSkin != null) {
            return this.killSkin;
        }

        return skinOf(minecraft.player);
    }

    private boolean killMode() {
        return "Last Kill".equals(this.getSetting("Skin", "Last Kill"));
    }

    private TotemDolls.Skin nameSkin() {
        String string = String.valueOf(this.getSetting("Name", "")).trim();
        if (!string.equalsIgnoreCase(this.nameKey)) {
            if (!NAME.matcher(string).matches()) {
                return null;
            }

            if (this.nameTex != null) {
                Textures.release(this.nameTex);
            }

            this.nameKey = string;
            this.nameTex = null;
            this.nameEntry = SkinFetch.request(string, null);
        }

        if (this.nameTex == null && this.nameEntry != null && this.nameEntry.rgba != null) {
            ByteBuffer byteBuffer = this.nameEntry.rgba;
            NativeImage nativeImage = new NativeImage(64, 64, false);

            for (int i = 0; i < 64; i++) {
                for (int j = 0; j < 64; j++) {
                    int k = (i * 64 + j) * 4;
                    int l = byteBuffer.get(k + 3) & 255;
                    if (opaqueRegion(j, i)) {
                        l = 255;
                    }

                    nativeImage.setPixel(
                            j,
                            i,
                            l << 24
                                    | (byteBuffer.get(k) & 255) << 16
                                    | (byteBuffer.get(k + 1) & 255) << 8
                                    | byteBuffer.get(k + 2) & 255);
                }
            }

            String string2 = "clarity";
            String string1 =
                    String.valueOf(Integer.toHexString(string.toLowerCase(Locale.ROOT).hashCode()));
            Identifier identifier = Identifier.fromNamespaceAndPath(string2, "totem_doll/n" + string1);
            Textures.register(identifier, new DynamicTexture(identifier::toString, nativeImage));
            this.nameTex = identifier;
            this.nameSlim = this.nameEntry.slim;
        }

        return this.nameTex == null ? null : new TotemDolls.Skin(this.nameTex, this.nameSlim);
    }

    private static boolean opaqueRegion(int i, int j) {
        return j < 16 && i < 32 || j >= 16 && j < 32 || j >= 48 && i >= 16 && i < 48;
    }

    private DollModel.Mesh mesh(TotemDolls.Skin skin) {
        DollModel.Mesh mesh = (DollModel.Mesh) this.meshes.get(skin);
        if (mesh == null) {
            mesh = DollModel.build(skin.slim, pixelsOf(skin.tex));
            this.meshes.put(skin, mesh);
        }

        return mesh;
    }

    private static DollModel.Pixels pixelsOf(Identifier identifier) {
        Minecraft minecraft = Minecraft.getInstance();

        try {
            if (minecraft.getTextureManager().getTexture(identifier)
                            instanceof DynamicTexture dynamicTexture
                    && dynamicTexture.getPixels() != null) {
                NativeImage nativeImage = dynamicTexture.getPixels();
                if (nativeImage.getWidth() == 64 && nativeImage.getHeight() == 64) {
                    return grab(nativeImage);
                }
            }
        } catch (Throwable throwable1) {
        }

        try (InputStream inputStream = minecraft.getResourceManager().open(identifier)) {
            NativeImage nativeImage1 = NativeImage.read(inputStream);

            label109:
            {
                DollModel.Pixels pixels;
                try {
                    if (nativeImage1.getWidth() != 64 || nativeImage1.getHeight() != 64) {
                        break label109;
                    }

                    pixels = grab(nativeImage1);
                } catch (Throwable throwable2) {
                    if (nativeImage1 != null) {
                        try {
                            nativeImage1.close();
                        } catch (Throwable throwable) {
                            throwable2.addSuppressed(throwable);
                        }
                    }

                    throw throwable2;
                }

                if (nativeImage1 != null) {
                    nativeImage1.close();
                }

                return pixels;
            }

            if (nativeImage1 != null) {
                nativeImage1.close();
            }

            return null;
        } catch (Throwable throwable3) {
            return null;
        }
    }

    private static DollModel.Pixels grab(NativeImage nativeImage) {
        int[] i = new int[4096];

        for (int j = 0; j < 64; j++) {
            for (int k = 0; k < 64; k++) {
                i[j * 64 + k] = nativeImage.getPixel(k, j);
            }
        }

        return (m, n) -> i[n * 64 + m];
    }

    private Identifier white() {
        if (this.white == null) {
            NativeImage nativeImage = new NativeImage(4, 4, false);

            for (int i = 0; i < 4; i++) {
                for (int j = 0; j < 4; j++) {
                    nativeImage.setPixel(j, i, -1);
                }
            }

            Identifier identifier = Identifier.fromNamespaceAndPath("clarity", "totem_doll/white");
            Textures.register(identifier, new DynamicTexture(identifier::toString, nativeImage));
            this.white = identifier;
        }

        return this.white;
    }

    private float size() {
        return Math.max(0.6F, Math.min(1.4F, (Float) this.getSetting("Size", 1.0F)));
    }

    private static void arrive(Matrix4f matrix4f, double d, float f, float g) {
        if (!(d <= 0.0)) {
            float h = (float) (1.0 - (f > 6.0F ? 0.4 : 0.95) * d);
            matrix4f.translate((float) (g * 6.0F * d), (float) (-f * d) + -5.0F, 0.0F)
                    .rotateZ((float) (-g * 0.3 * d))
                    .scale(h)
                    .translate(0.0F, 5.0F, 0.0F);
        }
    }

    private static Matrix4f firstPersonPlace(boolean bl, float f) {
        float g = bl ? 1.0F : -1.0F;
        float h = 0.016F * f;
        return new Matrix4f()
                .translate(-g * 0.08F, 0.32F - 5.125F * h, 0.07F)
                .rotateY(-g * 0.85F)
                .rotateX(-0.14F)
                .scale(h);
    }

    private static Matrix4f handPlace(boolean bl, float f) {
        float g = 0.0175F * f;
        float h = bl ? 1.0F : -1.0F;
        float i = Math.max(0.0F, 10.6F * g - 0.105F);
        Matrix4f matrix4f = new Matrix4f().translate(h * i, 3.4F * g + 0.019F, 1.0F * g);
        Matrix4f matrix4f1 =
                new Matrix4f(
                        -1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F,
                        0.0F, 0.0F, 0.0F, 1.0F);
        return matrix4f.mul(matrix4f1).rotateX(0.26F).scale(g);
    }

    public static boolean firstPerson(
            AbstractClientPlayer abstractClientPlayer,
            InteractionHand interactionHand,
            ItemStack itemStack,
            ItemDisplayContext itemDisplayContext,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int i) {
        TotemDolls totemDolls = INSTANCE;
        if (handles(itemStack) && abstractClientPlayer != null) {
            totemDolls.hopTick();
            boolean bl =
                    itemDisplayContext == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
                            || itemDisplayContext == ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
            boolean bl1 =
                    itemDisplayContext == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
                            || itemDisplayContext == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
            int j = interactionHand == InteractionHand.MAIN_HAND ? 0 : 1;
            TotemDolls.Skin skin = totemDolls.mySkin();
            DollRig dollRig = totemDolls.fp[j];
            dollRig.limits(!bl);
            dollRig.slim(skin.slim);
            float f = bl ? 24.0F : 2.0F;
            Matrix4f matrix4f =
                    bl
                            ? firstPersonPlace(bl1, totemDolls.size())
                            : handPlace(bl1, totemDolls.size());
            totemDolls.hop(matrix4f);
            Matrix4f matrix4f1 = new Matrix4f(matrix4f);
            float g = bl ? (bl1 ? 1.0F : -1.0F) : 0.0F;
            arrive(matrix4f1, dollRig.arrive(), f, g);
            Minecraft minecraft = Minecraft.getInstance();
            Camera camera = minecraft.gameRenderer.mainCamera();
            Quaternionf quaternionf = new Quaternionf(camera.rotation());
            Vec3 vec3 = camera.position();
            Matrix4f matrix4f2 =
                    new Matrix4f().rotate(quaternionf).mul(poseStack.last().pose()).mul(matrix4f1);
            dollRig.drive(
                    matrix4f2,
                    vec3.x,
                    vec3.y,
                    vec3.z,
                    0.0,
                    -totemDolls.hop.gravity(),
                    0.0,
                    0.6,
                    0.6,
                    now());
            arrive(matrix4f, dollRig.arrive(), f, g);
            totemDolls.fpLast[j].set(poseStack.last().pose()).mul(matrix4f);
            totemDolls.fpSeen[j] = now();
            totemDolls.fpLight[j] = i;
            totemDolls.fpScale[j] = (bl ? 0.016F : 0.0175F) * totemDolls.size();
            totemDolls.drawKill(poseStack, submitNodeCollector, matrix4f, dollRig, skin, i);
            return true;
        } else {
            return false;
        }
    }

    public static boolean thirdPerson(
            Object object,
            ItemStack itemStack,
            HumanoidArm humanoidArm,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int i) {
        TotemDolls totemDolls = INSTANCE;
        if (!handles(itemStack)) {
            return false;
        }

        if (PoseCapture.entityOf(object) instanceof AbstractClientPlayer abstractClientPlayer) {
            Minecraft minecraft = Minecraft.getInstance();
            boolean bl = abstractClientPlayer == minecraft.player;
            if (!bl && !(Boolean) totemDolls.getSetting("Others", false)) {
                return false;
            }

            totemDolls.hopTick();
            TotemDolls.Skin skin = bl ? totemDolls.mySkin() : skinOf(abstractClientPlayer);
            int j = humanoidArm == HumanoidArm.RIGHT ? 0 : 1;
            Matrix4f matrix4f = poseStack.last().pose();
            if (matrix4f.getScale(new Vector3f()).y > 4.0F) {
                totemDolls.guiRig.limits(true);
                totemDolls.draw(
                        poseStack,
                        submitNodeCollector,
                        handPlace(j == 0, totemDolls.size()),
                        totemDolls.guiRig,
                        skin,
                        i,
                        null,
                        0.0F);
                return true;
            }

            TotemDolls.Pair pair =
                    totemDolls.tp.computeIfAbsent(
                            abstractClientPlayer, entity -> new TotemDolls.Pair());
            DollRig dollRig = pair.rig[j];
            pair.seen[j] = now();
            dollRig.limits(true);
            dollRig.slim(skin.slim);
            Matrix4f matrix4f1 = handPlace(j == 0, totemDolls.size());
            if (bl) {
                totemDolls.hop(matrix4f1);
            }

            Matrix4f matrix4f2 = new Matrix4f(matrix4f1);
            arrive(matrix4f2, dollRig.arrive(), 2.0F, 0.0F);
            Vec3 vec3 = ClarityRenderUtils.getCameraPos();
            Matrix4f matrix4f3 = new Matrix4f(poseStack.last().pose()).mul(matrix4f2);
            dollRig.drive(
                    matrix4f3,
                    vec3.x,
                    vec3.y,
                    vec3.z,
                    0.0,
                    bl ? -totemDolls.hop.gravity() : -1.0,
                    0.0,
                    1.0,
                    1.0,
                    now());
            arrive(matrix4f1, dollRig.arrive(), 2.0F, 0.0F);
            if (bl) {
                totemDolls.drawKill(poseStack, submitNodeCollector, matrix4f1, dollRig, skin, i);
            } else {
                totemDolls.draw(
                        poseStack, submitNodeCollector, matrix4f1, dollRig, skin, i, null, 0.0F);
            }

            return true;
        } else {
            return false;
        }
    }

    public static boolean pop(
            ItemStack itemStack,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int i) {
        TotemDolls totemDolls = INSTANCE;
        if (handles(itemStack) && Minecraft.getInstance().player != null) {
            totemDolls.hopTick();
            TotemDolls.Skin skin = totemDolls.mySkin();
            DollRig dollRig = totemDolls.popRig;
            dollRig.limits(false);
            dollRig.slim(skin.slim);
            Matrix4f matrix4f =
                    new Matrix4f()
                            .rotateY((float) Math.PI)
                            .translate(0.0F, -0.27839506F, 0.0F)
                            .scale(0.054320987F);
            Matrix4f matrix4f1 = new Matrix4f(poseStack.last().pose()).mul(matrix4f);
            dollRig.drive(matrix4f1, 0.0, 0.0, 0.0, 0.0, -1.0, 0.0, 0.35, 0.35, now());
            totemDolls.draw(poseStack, submitNodeCollector, matrix4f, dollRig, skin, i, null, 0.0F);
            return true;
        } else {
            return false;
        }
    }

    public static void ghosts(SubmitNodeCollector submitNodeCollector) {
        TotemDolls totemDolls = INSTANCE;
        if (totemDolls != null && totemDolls.isEnabled() && !totemDolls.ghosts.isEmpty()) {
            long l = now();
            totemDolls.ghosts.removeIf(ghost1 -> (float) (l - ghost1.born) / 1.0E9F > 1.1F);
            PoseStack poseStack = new PoseStack();

            for (TotemDolls.Ghost ghost : totemDolls.ghosts) {
                float f = (float) (l - ghost.born) / 1.0E9F;
                float g = (float) (9.81 * ghost.scale / 0.015308641975308642);
                float h = ghost.start.m30() + ghost.start.m10() * 5.125F;
                float i = ghost.start.m31() + ghost.start.m11() * 5.125F;
                float j = ghost.start.m32() + ghost.start.m12() * 5.125F;
                float k = (float) (f - 0.04 * (1.0 - Math.exp(-f / 0.04)));
                float m = h + ghost.side * 1.3F * k;
                float n = i + 1.6F * k - 0.5F * g * f * f;
                float o = j - 0.3F * k;
                Matrix4f matrix4f =
                        new Matrix4f()
                                .translate(m, n, o)
                                .rotate(
                                        5.0F * k,
                                        new Vector3f(-0.35F, 0.15F, -ghost.side).normalize())
                                .translate(-h, -i, -j)
                                .mul(ghost.start);
                ghost.rig.drive(matrix4f, 0.0, 0.0, 0.0, 0.0, -1.0, 0.0, 1.0, 1.0, l);
                totemDolls.draw(
                        poseStack,
                        submitNodeCollector,
                        matrix4f,
                        ghost.rig,
                        ghost.skin,
                        ghost.light,
                        null,
                        0.0F);
            }
        }
    }

    private void drawKill(
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            Matrix4f matrix4f,
            DollRig dollRig,
            TotemDolls.Skin skin,
            int i) {
        float f = this.wipe();
        this.shown = System.nanoTime();
        if (!Float.isNaN(f)
                && this.killMode()
                && this.nextSkin != null
                && !this.nextSkin.equals(skin)) {
            this.draw(poseStack, submitNodeCollector, matrix4f, dollRig, skin, i, this.nextSkin, f);
        } else {
            this.draw(poseStack, submitNodeCollector, matrix4f, dollRig, skin, i, null, 0.0F);
        }
    }

    private void draw(
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            Matrix4f matrix4f,
            DollRig dollRig,
            TotemDolls.Skin skin,
            int i,
            TotemDolls.Skin skin1,
            float f) {
        if ((Boolean) this.getSetting("Fullbright", false)) {
            i = 15728880;
        }

        DollModel.Mesh mesh = this.mesh(skin);
        DollModel.Mesh mesh1 = skin1 == null ? null : this.mesh(skin1);
        dollRig.parts(matrix4f, this.parts, skin.slim);
        float[] g = new float[96];

        for (int j = 0; j < 6; j++) {
            this.parts[j].get(g, j * 16);
        }

        int k = OverlayTexture.NO_OVERLAY;
        layer(
                poseStack,
                submitNodeCollector,
                RenderTypes.entityCutout(skin.tex),
                g,
                mesh,
                false,
                mesh1 == null ? Float.NaN : f,
                false,
                k,
                i);
        if (mesh1 != null) {
            layer(
                    poseStack,
                    submitNodeCollector,
                    RenderTypes.entityCutout(skin1.tex),
                    g,
                    mesh1,
                    false,
                    f,
                    true,
                    k,
                    i);
        }

        RenderType renderType = RenderTypes.entityCutoutCull(this.white());
        layer(
                poseStack,
                submitNodeCollector,
                renderType,
                g,
                mesh,
                true,
                mesh1 == null ? Float.NaN : f,
                false,
                k,
                i);
        if (mesh1 != null) {
            layer(poseStack, submitNodeCollector, renderType, g, mesh1, true, f, true, k, i);
        }
    }

    private static void layer(
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            RenderType renderType,
            float[] f,
            DollModel.Mesh mesh,
            boolean bl,
            float g,
            boolean bl1,
            int i,
            int j) {
        boolean bl2 = !Float.isNaN(g);
        submitNodeCollector.submitCustomGeometry(
                poseStack,
                renderType,
                (pose, vertexConsumer) -> {
                    Matrix4f matrix4f = new Matrix4f();
                    Matrix3f matrix3f = new Matrix3f();

                    for (int n = 0; n < 6; n++) {
                        float[] o = bl ? mesh.sv[n] : mesh.v[n];
                        int[] p = bl ? mesh.sc[n] : mesh.c[n];
                        int q = bl ? mesh.sn[n] : mesh.n[n];
                        boolean bl6 = bl && n == 1 && !bl1;
                        if (q != 0 || bl6) {
                            matrix4f.set(f, n * 16).mulLocal(pose.pose());
                            matrix4f.normal(matrix3f);
                            if (q > 0) {
                                if (bl2) {
                                    DollModel.emitSplit(
                                            vertexConsumer,
                                            o,
                                            p,
                                            q,
                                            bl ? mesh.qs[n] : mesh.qv[n],
                                            g,
                                            bl1,
                                            matrix4f,
                                            matrix3f,
                                            i,
                                            j);
                                } else {
                                    DollModel.emit(
                                            vertexConsumer, o, p, q, matrix4f, matrix3f, i, j);
                                }
                            }

                            if (bl6) {
                                DollModel.emit(
                                        vertexConsumer,
                                        mesh.tv,
                                        mesh.tc,
                                        mesh.tn,
                                        matrix4f,
                                        matrix3f,
                                        i,
                                        j);
                            }
                        }
                    }
                });
    }

    private record Ghost(
            Matrix4f start,
            DollRig rig,
            TotemDolls.Skin skin,
            long born,
            float side,
            float scale,
            int light) {}

    private static final class Pair {
        final DollRig[] rig = new DollRig[] {new DollRig(), new DollRig()};
        final long[] seen = new long[2];
    }

    private record Skin(Identifier tex, boolean slim) {}
}
