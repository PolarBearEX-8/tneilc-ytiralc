package dev.clarity.bridge;

import com.mojang.blaze3d.vertex.PoseStack;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.InputStream;
import java.io.PrintStream;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import dev.clarity.LocalPlayerRotationState;
import dev.clarity.Unload;
import dev.clarity.fakebase.Prices;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.ModuleRegistry;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.modules.combat.AutoLunge;
import dev.clarity.modules.movement.AntiPowderSnow;
import dev.clarity.modules.movement.MoveFix;
import dev.clarity.modules.movement.Timer;
import dev.clarity.modules.utility.ClientSpoofer;
import dev.clarity.modules.utility.NameProtect;
import dev.clarity.modules.utility.Overtick;
import dev.clarity.modules.visual.BoatSkins;
import dev.clarity.modules.visual.Capes;
import dev.clarity.modules.visual.Cars;
import dev.clarity.modules.visual.CrystalView;
import dev.clarity.modules.visual.Emotes;
import dev.clarity.modules.visual.Freecam;
import dev.clarity.modules.visual.GothicArms;
import dev.clarity.modules.visual.HeadlessKorblox;
import dev.clarity.modules.visual.HitParticles;
import dev.clarity.modules.visual.ItemPhysics;
import dev.clarity.modules.visual.MoveAnimations;
import dev.clarity.modules.visual.NoRender;
import dev.clarity.modules.visual.PlayerModel;
import dev.clarity.modules.visual.ShulkerBoxView;
import dev.clarity.modules.visual.SkinChanger;
import dev.clarity.modules.visual.TotemDolls;
import dev.clarity.modules.visual.TotemPop;
import dev.clarity.modules.visual.WeaponModels;
import dev.clarity.render.ChamsCollector;
import dev.clarity.render.ClientShulkerBoxTooltip;
import dev.clarity.render.ModelHands;
import dev.clarity.render.OutfitRenderer;
import dev.clarity.render.PoseCapture;
import dev.clarity.render.StreamProofOverlay;
import dev.clarity.render.cape.CapePhysics;
import dev.clarity.render.esp.ShaderEspRenderer;
import dev.clarity.render.gothic.GothicCosmetics;
import dev.clarity.render.sky.SkyShaderRenderer;
import dev.clarity.util.ShulkerBoxTooltip;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EndCrystalRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.ClientAsset.ResourceTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.PreparableReloadListener.PreparationBarrier;
import net.minecraft.server.packs.resources.PreparableReloadListener.SharedState;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.TooltipContext;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class MiscBridge {
    private static boolean capeEmotePushed;
    private static final ModelPart CAPE_STILL = new ModelPart(List.of(), Map.of());
    private static Object tdState;
    private static Object tdStack;
    private static Object tdArm;
    private static Field levelProjection;
    private static Field handProjection;
    private static final Matrix4f PROJECTION = new Matrix4f();
    private static volatile int resLogCount = 0;
    private static volatile boolean loggedNs = false;
    private static volatile Object wrappedRm = null;
    private static volatile Object lastRealRm = null;
    private static volatile boolean loggedBuildFail = false;
    private static boolean emoteWingsPushed;

    private MiscBridge() {}

    public static String getClientBrand(String string) {
        try {
            ClientSpoofer clientSpoofer = ClientSpoofer.getInstance();
            if (clientSpoofer != null && clientSpoofer.isEnabled()) {
                return clientSpoofer.getBrand();
            }
        } catch (Throwable throwable) {
        }

        return string;
    }

    public static boolean canWalkOnPowderSnow(Object object, boolean bl) {
        try {
            AntiPowderSnow antiPowderSnow = AntiPowderSnow.INSTANCE;
            if (antiPowderSnow == null || !antiPowderSnow.isEnabled()) {
                return bl;
            } else {
                return object != Minecraft.getInstance().player ? bl : true;
            }
        } catch (Throwable throwable) {
            return bl;
        }
    }

    public static boolean shouldBypassOcclusionCulling() {
        try {
            return Freecam.isActive();
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static Object nameProtectChat(Object object) {
        try {
            NameProtect nameProtect = NameProtect.getInstance();
            return nameProtect != null && nameProtect.isEnabled()
                    ? NameProtect.replaceInTree((Component) object)
                    : object;
        } catch (Throwable throwable) {
            return object;
        }
    }

    public static String nameProtectChatInput(String string) {
        return string;
    }

    public static Object nameProtectTabList(Object object, Object object1) {
        try {
            return NameProtect.tabName(
                    ((PlayerInfo) object).getProfile().name(), (Component) object1);
        } catch (Throwable throwable) {
            return object1;
        }
    }

    public static void gothicItem(Object object, Object object1, Object object2, Object object3) {
        try {
            GothicArms.item(object, object1, object2, object3);
        } catch (Throwable throwable) {
        }
    }

    public static boolean gothicArrow(Object object, Object object1, Object object2) {
        try {
            return GothicArms.arrow(object, object1, object2);
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static boolean shouldMuteCrystalSound(Object object) {
        try {
            if (GothicArms.mutes((SoundInstance) object)) {
                return true;
            }
        } catch (Throwable throwable1) {
        }

        try {
            return CrystalView.shouldMute((SoundInstance) object);
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static boolean shouldCancelExplosionParticles(Object object) {
        try {
            Vec3 vec3 = (Vec3) object;
            return NoRender.hideExplosionParticlesAt(vec3.x, vec3.y, vec3.z);
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static boolean shouldCancelAllExplosionParticles() {
        try {
            NoRender noRender = NoRender.INSTANCE;
            return noRender != null && noRender.shouldCancelExplosionParticles();
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static void explosionAddParticle(
            ClientLevel clientLevel,
            ParticleOptions particleOptions,
            double d,
            double e,
            double f,
            double g,
            double h,
            double i) {
        boolean bl = false;

        try {
            bl = NoRender.hideExplosionParticlesAt(d, e, f);
        } catch (Throwable throwable) {
        }

        if (!bl) {
            clientLevel.addParticle(particleOptions, d, e, f, g, h, i);
        }
    }

    public static boolean shouldCancelCrystalRender(Object object) {
        try {
            EndCrystalRenderState endCrystalRenderState = (EndCrystalRenderState) object;
            return endCrystalRenderState.beamOffset == null && CrystalView.active();
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static boolean capePhysics(
            Object object, Object object1, Object object2, int i, Object object3) {
        capeEmotePushed = false;
        boolean bl = false;
        PoseStack poseStack = (PoseStack) object1;
        SubmitNodeCollector submitNodeCollector = (SubmitNodeCollector) object2;
        AvatarRenderState avatarRenderState = (AvatarRenderState) object3;
        poseCaptureArmor(object, object1, object3);

        try {
            if (Emotes.isBodyState(avatarRenderState)) {
                poseStack.pushPose();
                Emotes.torsoTransform(poseStack);
                capeEmotePushed = true;
            } else if (PlayerModel.isModelState(avatarRenderState)) {
                poseStack.pushPose();
                capeEmotePushed = true;
                bl = PlayerModel.capeTransform(poseStack, avatarRenderState.isCrouching);
                if (!bl) {
                    poseStack.popPose();
                    capeEmotePushed = false;
                }
            }
        } catch (Throwable throwable5) {
        }

        ModelPart modelPart = null;

        try {
            if (((RenderLayer) object).getParentModel() instanceof HumanoidModel humanoidModel
                    && !Emotes.isBodyState(avatarRenderState)) {
                try {
                    OutfitRenderer.submit(
                            poseStack, submitNodeCollector, i, avatarRenderState, humanoidModel);
                } catch (Throwable throwable3) {
                }

                try {
                    HeadlessKorblox.submit(
                            poseStack, submitNodeCollector, i, avatarRenderState, humanoidModel);
                } catch (Throwable throwable2) {
                }

                try {
                    PoseCapture.setup(humanoidModel, avatarRenderState);
                } catch (Throwable throwable1) {
                }

                modelPart = bl ? CAPE_STILL : humanoidModel.body;
            }
        } catch (Throwable throwable4) {
        }

        try {
            if (CapePhysics.submit(
                    poseStack, submitNodeCollector, i, avatarRenderState, modelPart)) {
                if (capeEmotePushed) {
                    poseStack.popPose();
                    capeEmotePushed = false;
                }

                return true;
            }
        } catch (Throwable throwable) {
        }

        return false;
    }

    public static void capeEmotePop(Object object) {
        try {
            if (capeEmotePushed) {
                ((PoseStack) object).popPose();
                capeEmotePushed = false;
            }
        } catch (Throwable throwable) {
        }
    }

    public static boolean capeLayerIsInvisible(boolean bl, Object object) {
        try {
            if (!bl
                    || Emotes.isBodyState(object)
                    || PlayerModel.isModelState((AvatarRenderState) object)) {
                return false;
            }

            Overtick overtick = (Overtick) ModuleRegistry.get("Overtick");
            if (overtick != null && overtick.isGhostState((AvatarRenderState) object)) {
                return false;
            }
        } catch (Throwable throwable) {
        }

        return bl;
    }

    public static void modelHandsBegin(Object object, Object object1) {
        try {
            ChamsCollector.inHeldItem = true;
        } catch (Throwable throwable1) {
        }

        try {
            ModelHands.active = false;
            if (!PlayerModel.isModelState((ArmedEntityRenderState) object1)) {
                return;
            }

            EntityModel entityModel = ((RenderLayer) object).getParentModel();
            ModelPart modelPart = entityModel.root();
            ModelHands.right = modelPart.getChild("right_arm");
            ModelHands.left = modelPart.getChild("left_arm");
            ModelHands.active = true;
        } catch (Throwable throwable) {
        }
    }

    public static void modelHandsEnd() {
        try {
            ChamsCollector.inHeldItem = false;
        } catch (Throwable throwable1) {
        }

        try {
            ModelHands.active = false;
        } catch (Throwable throwable) {
        }
    }

    public static boolean heldItemHead(
            Object object, Object object2, Object object3, int i, Object object1) {
        ModelHands.active = false;
        ChamsCollector.inHeldItem = true;

        ArmedEntityRenderState armedEntityRenderState;
        try {
            armedEntityRenderState = (ArmedEntityRenderState) object1;
        } catch (Throwable throwable1) {
            return false;
        }

        try {
            if (PlayerModel.isModelState(armedEntityRenderState)
                    || Emotes.isEmoteState(armedEntityRenderState)) {
                EntityModel entityModel = ((RenderLayer) object).getParentModel();
                ModelPart modelPart = entityModel.root();
                ModelHands.right = modelPart.getChild("right_arm");
                ModelHands.left = modelPart.getChild("left_arm");
                ModelHands.active = true;
            }
        } catch (Throwable throwable2) {
        }

        try {
            if (WeaponModels.hidesThirdPerson(armedEntityRenderState)) {
                ModelHands.active = false;
                ChamsCollector.inHeldItem = false;
                return true;
            }

            if (Emotes.hidesItems(armedEntityRenderState)) {
                ModelHands.active = false;
                ChamsCollector.inHeldItem = false;
                return true;
            }
        } catch (Throwable throwable) {
        }

        return false;
    }

    public static void armItemBegin(Object object, Object object1, Object object2) {
        tdState = object;
        tdStack = object1;
        tdArm = object2;
    }

    public static void totemDollThirdPerson(
            Object object, Object object1, Object object2, int i, int j, int k) {
        try {
            if (TotemDolls.thirdPerson(
                    tdState,
                    (ItemStack) tdStack,
                    (HumanoidArm) tdArm,
                    (PoseStack) object1,
                    (SubmitNodeCollector) object2,
                    i)) {
                return;
            }
        } catch (Throwable throwable) {
        }

        ((ItemStackRenderState) object)
                .submit((PoseStack) object1, (SubmitNodeCollector) object2, i, j, k);
    }

    public static boolean modelPartTranslateAndRotate(Object object, Object object1) {
        try {
            return !ModelHands.active
                    ? false
                    : ModelHands.apply((ModelPart) object, (PoseStack) object1);
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static String safeFileName(String string) {
        return string == null ? "" : string;
    }

    public static void onPostChainLoaded(Object object, Object object1) {
        try {
            Identifier identifier = (Identifier) object1;
            if (identifier == null || !"entity_outline".equals(identifier.getPath())) {
                return;
            }

            PostChain postChain = (PostChain) object;
            List list = null;

            for (Field field : postChain.getClass().getDeclaredFields()) {
                if (List.class.isAssignableFrom(field.getType())) {
                    field.setAccessible(true);
                    list = (List) field.get(postChain);
                    break;
                }
            }

            if (list != null) {
                ShaderEspRenderer.registerOutlinePasses(list);
            }
        } catch (Throwable throwable) {
        }
    }

    public static boolean onPostPassLambda(Object object) {
        try {
            return ShaderEspRenderer.onOutlinePass(object);
        } catch (Throwable throwable) {
            return false;
        }
    }

    private static Field projectionField(String string) throws NoSuchFieldException {
        Field field = GameRenderer.class.getDeclaredField(string);
        field.setAccessible(true);
        return field;
    }

    public static void onProjectionGetBuffer(Object object, Object object1) {
        try {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft == null || minecraft.gameRenderer == null || object1 == null) {
                return;
            }

            if (levelProjection == null) {
                levelProjection = projectionField("levelProjectionMatrixBuffer");

                try {
                    handProjection = projectionField("hud3dProjectionMatrixBuffer");
                } catch (Throwable throwable) {
                }
            }

            if (levelProjection.get(minecraft.gameRenderer) == object) {
                if (object1 instanceof Matrix4f matrix4f) {
                    SkyShaderRenderer.captureProjection(matrix4f);
                } else if (object1 instanceof Projection projection1) {
                    SkyShaderRenderer.captureProjection(projection1.getMatrix(PROJECTION));
                }
            } else if (handProjection != null
                    && handProjection.get(minecraft.gameRenderer) == object
                    && object1 instanceof Projection projection) {
                SkyShaderRenderer.captureHandProjection(projection.getMatrix(PROJECTION));
            }
        } catch (Throwable throwable1) {
        }
    }

    public static boolean xcarryShouldCancel(Object object) {
        try {
            LocalPlayer localPlayer = (LocalPlayer) object;
            ModuleBase moduleBase = ModuleRegistry.get("XCarry");
            return moduleBase != null
                    && moduleBase.isEnabled()
                    && localPlayer.containerMenu.containerId == 0;
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static Object overrideSkin(Object object, Object object1) {
        PlayerSkin playerSkin = (PlayerSkin) object1;

        try {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft == null || minecraft.player == null) {
                return object1;
            }

            PlayerInfo playerInfo = (PlayerInfo) object;
            if (!playerInfo.getProfile().id().equals(minecraft.player.getUUID())) {
                return object1;
            }

            PlayerSkin playerSkin1 = SkinChanger.override(playerSkin);
            if (playerSkin1 != null) {
                playerSkin = playerSkin1;
            }

            Capes capes = Capes.INSTANCE;
            Identifier identifier =
                    capes != null && capes.isEnabled() ? capes.getActiveTexture() : null;
            if (identifier != null) {
                ResourceTexture resourceTexture = new ResourceTexture(identifier, identifier);
                playerSkin =
                        new PlayerSkin(
                                playerSkin.body(),
                                resourceTexture,
                                resourceTexture,
                                playerSkin.model(),
                                playerSkin.secure());
            }
        } catch (Throwable throwable) {
        }

        return playerSkin;
    }

    public static Vec3 jumpVec(Object object, Object object1) {
        Vec3 vec3 = (Vec3) object;

        try {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player != null && object1 == minecraft.player) {
                Vec3 vec31 = vec3;
                if (Timer.isActive() && Timer.shouldNormalizeMovement()) {
                    float f = Timer.getMultiplier();
                    if (f > 0.0F && f != 1.0F) {
                        double d = 1.0 / f;
                        vec31 = new Vec3(vec31.x * d, vec31.y, vec31.z * d);
                    }
                }

                if (LocalPlayerRotationState.silentActive && MoveFix.shouldApplyRotationFix()) {
                    double i = Math.sqrt(vec31.x * vec31.x + vec31.z * vec31.z);
                    if (i < 1.0E-6) {
                        return vec31;
                    }

                    float g = LocalPlayerRotationState.tickServerYaw * (float) (Math.PI / 180.0);
                    double e = Mth.sin(g) * -1.0 * i;
                    double h = Mth.cos(g) * i;
                    return new Vec3(e, vec31.y, h);
                } else {
                    return vec31;
                }
            } else {
                return vec3;
            }
        } catch (Throwable throwable) {
            return vec3;
        }
    }

    public static void lungeSetSlot(Object object, int i) {
        try {
            if (AutoLunge.wantsHotbarKey(i)) {
                return;
            }
        } catch (Throwable throwable) {
        }

        ((Inventory) object).setSelectedSlot(i);
    }

    public static void moveAnimations(Object object, Object object1) {
        try {
            MoveAnimations.apply((HumanoidModel) object, (HumanoidRenderState) object1);
        } catch (Throwable throwable5) {
        }

        try {
            Cars.pose((HumanoidModel) object, (HumanoidRenderState) object1);
        } catch (Throwable throwable4) {
        }

        try {
            BoatSkins.pose((HumanoidModel) object, (HumanoidRenderState) object1);
        } catch (Throwable throwable3) {
        }

        try {
            WeaponModels.pose((HumanoidModel) object, object1);
        } catch (Throwable throwable2) {
        }

        try {
            GothicCosmetics.pose((HumanoidModel) object, object1);
        } catch (Throwable throwable1) {
        }

        try {
            HeadlessKorblox.apply((HumanoidModel) object, object1);
        } catch (Throwable throwable) {
        }
    }

    private static InputStream openClarity(ClassLoader classLoader, String string) {
        try {
            InputStream inputStream = classLoader.getResourceAsStream(string);
            if (inputStream == null && MiscBridge.class.getClassLoader() != null) {
                inputStream = MiscBridge.class.getClassLoader().getResourceAsStream(string);
            }

            if (inputStream != null) {
                return inputStream;
            }
        } catch (Throwable throwable) {
        }

        try {
            String string1 = System.getProperty("clarity.resources.jar");
            if (string1 == null) {
                return null;
            }

            try (JarFile jarFile = new JarFile(new File(string1))) {
                JarEntry jarEntry = jarFile.getJarEntry(string);
                if (jarEntry == null) {
                    return null;
                }

                try (InputStream inputStream1 = jarFile.getInputStream(jarEntry)) {
                    return new ByteArrayInputStream(inputStream1.readAllBytes());
                }
            }
        } catch (Throwable throwable3) {
            return null;
        }
    }

    private static boolean openClarityExists(ClassLoader classLoader, String string) {
        try (InputStream inputStream = openClarity(classLoader, string)) {
            return inputStream != null;
        } catch (Throwable throwable) {
            return false;
        }
    }

    private static void logRes(String string) {
        if (resLogCount++ < 12) {
            PrintStream printStream = System.out;
            String string1 = String.valueOf(string);
            printStream.println("[Clarity] " + string1);
        }
    }

    public static boolean gameLoading() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft != null && minecraft.gui.overlay() != null;
    }

    public static void reloadShaders(Object object) {
        Minecraft minecraft = Minecraft.getInstance();
        SharedState sharedState = new SharedState((ResourceManager) object);
        PreparationBarrier preparationBarrier =
                new PreparationBarrier() {
                    public CompletableFuture wait(Object object1) {
                        return CompletableFuture.completedFuture(object1);
                    }
                };
        minecraft
                .getShaderManager()
                .reload(sharedState, Util.backgroundExecutor(), preparationBarrier, minecraft)
                .whenComplete(
                        (void_, throwable) -> {
                            PrintStream printStream = System.out;
                            String string2;
                            if (throwable == null) {
                                string2 = "reloaded";
                            } else {
                                String string = String.valueOf(String.valueOf(throwable));
                                string2 = "failed: " + string;
                            }

                            String string1 = String.valueOf(string2);
                            printStream.println("[Clarity] reload: ShaderManager " + string1);
                        });
    }

    public static Object wrapResourceManager(Object object) {
        if (object == null) {
            return null;
        }

        if (Proxy.isProxyClass(object.getClass())) {
            return object;
        }

        if (object == lastRealRm && wrappedRm != null) {
            return wrappedRm;
        }

        try {
            Class<?> resourceManagerType = findResourceManagerInterface(object.getClass());
            if (resourceManagerType == null) {
                return object;
            }

            ClassLoader classLoader = object.getClass().getClassLoader();
            if (classLoader == null) {
                classLoader = ClassLoader.getSystemClassLoader();
            }

            ClassLoader classLoader1 = classLoader;
            Class class_x = null;

            for (String string : new String[] {"net.minecraft.resources.ResourceLocation", "net.minecraft.resources.Identifier"}) {
                try {
                    class_x = Class.forName(string, false, classLoader1);
                    break;
                } catch (ClassNotFoundException classNotFoundException) {
                }
            }

            if (class_x == null) {
                return object;
            }

            Class<?> resourceLocationType = class_x;
            ClassLoader classLoader2 = ClassLoader.getSystemClassLoader();
            Object object1 =
                    Proxy.newProxyInstance(
                            classLoader1,
                            new Class[] {resourceManagerType},
                            (object11, method, objects) -> {
                                String string1 = method.getName();
                                if ((string1.equals("open")
                                                || string1.equals("getResource")
                                                || string1.equals("getResourceOrThrow"))
                                        && objects != null
                                        && objects.length >= 1
                                        && resourceLocationType.isInstance(objects[objects.length - 1])) {
                                    Object object3 = objects[objects.length - 1];
                                    String string2 =
                                            (String) resourceLocationType.getMethod("getNamespace").invoke(object3);
                                    String string3 =
                                            (String) resourceLocationType.getMethod("getPath").invoke(object3);
                                    if ("clarity".equals(string2)) {
                                        String string5 = String.valueOf(string3);
                                        String string4 = "assets/clarity/" + string5;
                                        InputStream inputStream =
                                                openClarity(classLoader2, string4);
                                        String string8 = String.valueOf(inputStream != null);
                                        String string7 = String.valueOf(string3);
                                        String string6 = String.valueOf(string1);
                                        logRes(string6 + " clarity:" + string7 + " -> stream=" + string8);
                                        if (inputStream == null) {
                                            inputStream =
                                                    MiscBridge.class.getClassLoader() != null
                                                            ? MiscBridge.class
                                                                    .getClassLoader()
                                                                    .getResourceAsStream(string4)
                                                            : null;
                                        }

                                        if (inputStream != null) {
                                            if (string1.equals("open")) {
                                                return inputStream;
                                            }

                                            return wrapAsResource(
                                                    inputStream,
                                                    object3,
                                                    object,
                                                    method,
                                                    objects,
                                                    classLoader1);
                                        }
                                    }
                                }

                                if (string1.equals("getNamespaces")
                                        && (objects == null || objects.length == 0)) {
                                    LinkedHashSet<String> linkedHashSet = new LinkedHashSet<>();

                                    try {
                                        Object object6 = method.invoke(object);
                                        if (object6 instanceof Collection) {
                                            for (Object object10 : (Collection) object6) {
                                                linkedHashSet.add(String.valueOf(object10));
                                            }
                                        }
                                    } catch (InvocationTargetException invocationTargetException3) {
                                    }

                                    boolean bl = openClarityExists(classLoader2, "assets/clarity/sounds.json");
                                    if (bl) {
                                        linkedHashSet.add("clarity");
                                    }

                                    if (!loggedNs) {
                                        loggedNs = true;
                                        PrintStream printStream = System.out;
                                        String string9 = String.valueOf(bl);
                                        printStream.println("[Clarity] getNamespaces: clarity sounds.json on classpath=" + string9);
                                    }

                                    return linkedHashSet;
                                } else if (string1.equals("getResourceStack")
                                        && objects != null
                                        && objects.length == 1
                                        && resourceLocationType.isInstance(objects[0])) {
                                    Object object4 = objects[0];
                                    ArrayList arrayList = new ArrayList<>();

                                    try {
                                        if (method.invoke(object, objects)
                                                instanceof Collection collection) {
                                            arrayList.addAll(collection);
                                        }
                                    } catch (InvocationTargetException invocationTargetException) {
                                    }

                                    if (arrayList.isEmpty()
                                            && "clarity"
                                                    .equals(
                                                            resourceLocationType.getMethod("getNamespace")
                                                                    .invoke(object4))) {
                                        String string14 =
                                                (String)
                                                        resourceLocationType.getMethod("getPath").invoke(object4);
                                        String string10 = String.valueOf(string14);
                                        InputStream inputStream1 =
                                                openClarity(classLoader2, "assets/clarity/" + string10);
                                        if (inputStream1 != null) {
                                            Object object9 =
                                                    buildInMemoryResource(
                                                            inputStream1, object4, classLoader1);
                                            if (object9 != null) {
                                                arrayList.add(object9);
                                            }
                                        }
                                    }

                                    return arrayList;
                                } else {
                                    if (string1.equals("listResources") && objects != null) {
                                        if (objects.length == 2
                                                && objects[0] instanceof String string12) {
                                            Object object5 = objects[1];

                                            LinkedHashMap linkedHashMap;
                                            try {
                                                Object object8 = method.invoke(object, objects);
                                                linkedHashMap =
                                                        object8 != null
                                                                ? new LinkedHashMap<>((Map) object8)
                                                                : new LinkedHashMap<>();
                                            } catch (
                                                    InvocationTargetException
                                                            invocationTargetException1) {
                                                linkedHashMap = new LinkedHashMap<>();
                                            }

                                            injectClarityResourcesIntoMap(
                                                    string12,
                                                    object5,
                                                    linkedHashMap,
                                                    resourceLocationType,
                                                    classLoader2,
                                                    classLoader1);
                                            return linkedHashMap;
                                        }

                                        if (objects.length >= 4) {
                                            String string11 = (String) objects[1];
                                            String string13 = (String) objects[2];
                                            Object object7 = objects[3];
                                            if ("clarity".equals(string11)) {
                                                injectClarityResources(
                                                        string13, object7, resourceLocationType, classLoader2);
                                            }

                                            try {
                                                method.invoke(object, objects);
                                            } catch (Throwable throwable1) {
                                            }

                                            return null;
                                        }
                                    }

                                    try {
                                        return method.invoke(object, objects);
                                    } catch (InvocationTargetException invocationTargetException2) {
                                        throw invocationTargetException2.getCause();
                                    }
                                }
                            });
            lastRealRm = object;
            wrappedRm = object1;
            return object1;
        } catch (Throwable throwable) {
            return object;
        }
    }

    private static Class findResourceManagerInterface(Class class_) {
        for (String string : new String[] {"net.minecraft.server.packs.resources.ResourceManager", "net.minecraft.resource.ResourceManager"}) {
            try {
                var class_x =
                        Class.forName(
                                string,
                                false,
                                class_.getClassLoader() != null
                                        ? class_.getClassLoader()
                                        : ClassLoader.getSystemClassLoader());
                if (class_x.isAssignableFrom(class_)) {
                    return class_x;
                }
            } catch (ClassNotFoundException classNotFoundException) {
            }
        }

        Class[] class_x = class_.getInterfaces();
        return class_x.length > 0 ? class_x[0] : null;
    }

    private static void injectClarityResources(
            String string, Object object, Class class_, ClassLoader classLoader) {
        try {
            String string8;
            if (string.isEmpty()) {
                string8 = "";
            } else {
                String string5 = String.valueOf(string);
                string8 = string5 + "/";
            }

            String string6 = String.valueOf(string8);
            String string1 = "assets/clarity/" + string6;
            String string2 = System.getProperty("clarity.resources.jar");
            if (string2 != null) {
                try (JarFile jarFile = new JarFile(new File(string2))) {
                    Method method = null;

                    for (Method method1 : object.getClass().getMethods()) {
                        if (method1.getName().equals("accept") && method1.getParameterCount() == 2) {
                            method = method1;
                            break;
                        }
                    }

                    if (method == null) {
                        return;
                    }

                    Method method2 = null;

                    for (String string3 : new String[] {"fromNamespaceAndPath", "of"}) {
                        try {
                            method2 = class_.getDeclaredMethod(string3, String.class, String.class);
                            break;
                        } catch (NoSuchMethodException noSuchMethodException) {
                        }
                    }

                    if (method2 != null) {
                        Method method3 = method2;
                        var enumeration = jarFile.entries();

                        while (enumeration.hasMoreElements()) {
                            JarEntry jarEntry = (JarEntry) enumeration.nextElement();
                            if (!jarEntry.isDirectory() && jarEntry.getName().startsWith(string1)) {
                                String string7 = jarEntry.getName().substring("assets/clarity/".length());
                                Object object1 = method3.invoke(null, "clarity", string7);
                                String string4 = jarEntry.getName();
                                Callable callable =
                                        () -> {
                                            InputStream inputStream =
                                                    openClarity(classLoader, string4);
                                            if (inputStream == null) {
                                                inputStream =
                                                        MiscBridge.class.getClassLoader() != null
                                                                ? MiscBridge.class
                                                                        .getClassLoader()
                                                                        .getResourceAsStream(
                                                                                string4)
                                                                : null;
                                            }

                                            return inputStream;
                                        };

                                try {
                                    method.invoke(object, object1, callable);
                                } catch (Throwable throwable) {
                                }
                            }
                        }

                        return;
                    }
                }
            }
        } catch (Throwable throwable2) {
        }
    }

    private static Object wrapAsResource(
            InputStream inputStream,
            Object object,
            Object object1,
            Method method,
            Object[] objects,
            ClassLoader classLoader) {
        try {
            var class_ = method.getReturnType();
            if (class_ == InputStream.class) {
                return inputStream;
            }

            if (class_ == Optional.class) {
                Object object3 = buildInMemoryResource(inputStream, object, classLoader);
                if (object3 == null) {
                    String string = String.valueOf(String.valueOf(object));
                    logRes("wrapAsResource: buildInMemoryResource returned null for " + string);
                }

                return object3 != null ? Optional.of(object3) : Optional.empty();
            }

            Object object2 = buildInMemoryResource(inputStream, object, classLoader);
            if (object2 != null) {
                return object2;
            }
        } catch (Throwable throwable1) {
        }

        try {
            return method.invoke(object1, objects);
        } catch (Throwable throwable) {
            return null;
        }
    }

    private static Object buildInMemoryResource(
            InputStream inputStream, Object object, ClassLoader classLoader) {
        try {
            String string = null;

            try {
                string = (String) object.getClass().getMethod("getPath").invoke(object);
            } catch (Throwable throwable1) {
            }

            String string6;
            if (string != null) {
                String string2 = String.valueOf(string);
                string6 = "assets/clarity/" + string2;
            } else {
                string6 = null;
            }

            String string5 = string6;
            ClassLoader classLoader1 = ClassLoader.getSystemClassLoader();
            Class class_xxx = null;

            for (String string1 : new String[] {"net.minecraft.server.packs.resources.Resource", "net.minecraft.resource.Resource"}) {
                try {
                    class_xxx = Class.forName(string1, false, classLoader);
                    break;
                } catch (ClassNotFoundException classNotFoundException) {
                }
            }

            if (class_xxx == null) {
                return null;
            }

            if (class_xxx.isInterface()) {
                InputStream inputStream1 = inputStream;
                Class class_x = class_xxx;
                return Proxy.newProxyInstance(
                        classLoader,
                        new Class[] {class_x},
                        (object5, method, objects1) -> {
                            switch (method.getName()) {
                                case "open", "getInputStream", "openBuffered":
                                    if (string5 != null) {
                                        InputStream inputStream3 =
                                                openClarity(classLoader1, string5);
                                        if (inputStream3 != null) {
                                            return inputStream3;
                                        }
                                    }

                                    return inputStream1;
                                case "sourcePackId", "packId", "getSourcePackId":
                                    return "clarity-runtime";
                                case "metadata", "getMetadata":
                                    return null;
                                case "isBuiltin":
                                    return true;
                                case "location":
                                    return object;
                                default:
                                    return null;
                            }
                        });
            }

            ClassLoader classLoader2 = classLoader;
            Constructor constructor1 = null;

            for (Constructor constructor : class_xxx.getDeclaredConstructors()) {
                Class[] class_x = constructor.getParameterTypes();
                if (class_x.length >= 2
                        && class_x.length <= 3
                        && class_x[0].isInterface()
                        && class_x[1].isInterface()
                        && (constructor1 == null
                                || class_x.length < constructor1.getParameterCount())) {
                    constructor1 = constructor;
                }
            }

            if (constructor1 != null) {
                constructor1.setAccessible(true);
                Class[] class_x = constructor1.getParameterTypes();
                Object object1 = newStandInPack(class_x[0], classLoader2);
                Object object2 =
                        Proxy.newProxyInstance(
                                classLoader2,
                                new Class[] {class_x[1]},
                                (object4, method, objects1) -> {
                                    if (method.getDeclaringClass() == Object.class) {
                                        return objectMethod(object4, method, objects1);
                                    }

                                    if (string5 != null) {
                                        InputStream inputStream3 =
                                                openClarity(classLoader1, string5);
                                        if (inputStream3 != null) {
                                            return inputStream3;
                                        }
                                    }

                                    return inputStream;
                                });
                Object[] objects = new Object[class_x.length];
                objects[0] = object1;
                objects[1] = object2;
                if (class_x.length == 3) {
                    Object object3 = findEmptyMetadata(classLoader2);
                    objects[2] =
                            Proxy.newProxyInstance(
                                    classLoader2,
                                    new Class[] {class_x[2]},
                                    (object5, method, objects1) ->
                                            method.getDeclaringClass() == Object.class
                                                    ? objectMethod(object5, method, objects1)
                                                    : object3);
                }

                return constructor1.newInstance(objects);
            }

            PrintStream printStream = System.out;
            String string3 = String.valueOf(Arrays.toString(class_xxx.getDeclaredConstructors()));
            printStream.println("[Clarity] buildInMemoryResource: no usable Resource constructor in " + string3);
        } catch (Throwable throwable2) {
            Throwable throwable =
                    throwable2 instanceof InvocationTargetException && throwable2.getCause() != null
                            ? throwable2.getCause()
                            : throwable2;
            if (!loggedBuildFail) {
                loggedBuildFail = true;
                PrintStream printStream1 = System.out;
                String string4 = String.valueOf(String.valueOf(throwable));
                printStream1.println("[Clarity] buildInMemoryResource failed: " + string4);
                throwable.printStackTrace(System.out);
            }
        }

        return null;
    }

    private static Object objectMethod(Object object, Method method, Object[] objects) {
        switch (method.getName()) {
            case "hashCode":
                return System.identityHashCode(object);
            case "equals":
                return object == objects[0];
            default:
                return "ClarityProxy";
        }
    }

    private static Object findEmptyMetadata(ClassLoader classLoader) {
        for (String string : new String[] {"net.minecraft.server.packs.resources.ResourceMetadata", "net.minecraft.server.packs.metadata.MetadataSectionType"}) {
            try {
                return Class.forName(string, false, classLoader).getField("EMPTY").get(null);
            } catch (Throwable throwable) {
            }
        }

        return null;
    }

    private static Object newStandInPack(Class class_, ClassLoader classLoader) {
        Object object = buildPackLocationInfo(classLoader);
        return Proxy.newProxyInstance(
                classLoader,
                new Class[] {class_},
                (object2, method, objects) -> {
                    if (method.getDeclaringClass() == Object.class) {
                        return objectMethod(object2, method, objects);
                    } else {
                        String string = method.getName();
                        var class_x = method.getReturnType();
                        if (string.equals("packId") || string.equals("getName")) {
                            return "clarity-runtime";
                        } else if (string.equals("location") && object != null) {
                            return object;
                        } else if (class_x == boolean.class) {
                            return string.equals("isBuiltin");
                        } else if (class_x == int.class
                                || class_x == long.class
                                || class_x == short.class
                                || class_x == byte.class) {
                            return 0;
                        } else if (class_x == Optional.class) {
                            return Optional.empty();
                        } else if (Set.class.isAssignableFrom(class_x)) {
                            return Collections.emptySet();
                        } else {
                            return class_x == String.class ? "clarity-runtime" : null;
                        }
                    }
                });
    }

    private static Object buildPackLocationInfo(ClassLoader classLoader) {
        try {
            Class<?> packLocationType = Class.forName("net.minecraft.server.packs.PackLocationInfo", false, classLoader);
            var class_x = Class.forName("net.minecraft.network.chat.Component", false, classLoader);
            Class<?> packSourceType = Class.forName("net.minecraft.server.packs.repository.PackSource", false, classLoader);
            Object object = class_x.getMethod("literal", String.class).invoke(null, "Clarity");
            Object object1 = packSourceType.getField("BUILT_IN").get(null);

            for (Constructor constructor : packLocationType.getDeclaredConstructors()) {
                if (constructor.getParameterCount() == 4) {
                    constructor.setAccessible(true);
                    return constructor.newInstance("clarity-runtime", object, object1, Optional.empty());
                }
            }
        } catch (Throwable throwable) {
        }

        return null;
    }

    private static void injectClarityResourcesIntoMap(
            String string,
            Object object,
            Map map,
            Class class_,
            ClassLoader classLoader,
            ClassLoader classLoader1) {
        try {
            String string1 = System.getProperty("clarity.resources.jar");
            if (string1 != null) {
                Method method = null;

                for (String string2 : new String[] {"fromNamespaceAndPath", "of"}) {
                    try {
                        method = class_.getDeclaredMethod(string2, String.class, String.class);
                        break;
                    } catch (NoSuchMethodException noSuchMethodException) {
                    }
                }

                if (method != null) {
                    Method method2 = null;
                    if (object != null) {
                        for (Method method1 : object.getClass().getMethods()) {
                            if (method1.getName().equals("test")
                                    && method1.getParameterCount() == 1) {
                                method2 = method1;
                                break;
                            }
                        }
                    }

                    Method method3 = method;
                    Method method4 = method2;
                    String string5 = String.valueOf(string.isEmpty() ? "" : string);
                    String string6 = "assets/clarity/" + string5;

                    try (JarFile jarFile = new JarFile(new File(string1))) {
                        var enumeration = jarFile.entries();

                        while (true) {
                            String string3;
                            Object object1;
                            while (true) {
                                while (true) {
                                    if (!enumeration.hasMoreElements()) {
                                        return;
                                    }

                                    JarEntry jarEntry = (JarEntry) enumeration.nextElement();
                                    if (!jarEntry.isDirectory()) {
                                        string3 = jarEntry.getName();
                                        if (string3.startsWith("assets/clarity/")) {
                                            String string4 = string3.substring("assets/clarity/".length());
                                            if (string.isEmpty() || string4.startsWith(string)) {
                                                try {
                                                    object1 =
                                                            method3.invoke(
                                                                    null, "clarity", string4);
                                                    break;
                                                } catch (Throwable throwable) {
                                                }
                                            }
                                        }
                                    }
                                }

                                if (method4 == null) {
                                    break;
                                }

                                try {
                                    boolean bl =
                                            object instanceof Predicate
                                                    ? ((Predicate) object).test(object1)
                                                    : Boolean.TRUE.equals(
                                                            method4.invoke(object, object1));
                                    if (bl) {
                                        break;
                                    }
                                } catch (Throwable throwable1) {
                                }
                            }

                            if (!map.containsKey(object1)) {
                                InputStream inputStream = openClarity(classLoader, string3);
                                if (inputStream == null) {
                                    inputStream =
                                            MiscBridge.class.getClassLoader() != null
                                                    ? MiscBridge.class
                                                            .getClassLoader()
                                                            .getResourceAsStream(string3)
                                                    : null;
                                }

                                if (inputStream != null) {
                                    Object object2 =
                                            buildInMemoryResource(
                                                    inputStream, object1, classLoader1);
                                    if (object2 != null) {
                                        map.put(object1, object2);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } catch (Throwable throwable3) {
        }
    }

    public static void poseCaptureArmor(Object object, Object object1, Object object2) {
        try {
            if (((RenderLayer) object).getParentModel() instanceof HumanoidModel humanoidModel) {
                PoseCapture.capture(object2, (PoseStack) object1, humanoidModel);
            }
        } catch (Throwable throwable) {
        }
    }

    public static boolean particleEmitterHidden(Object object) {
        try {
            ParticleOptions particleOptions = (ParticleOptions) object;
            if (particleOptions == null) {
                return false;
            }

            var particleType = particleOptions.getType();
            boolean bl =
                    particleType == ParticleTypes.CRIT
                            || particleType == ParticleTypes.ENCHANTED_HIT
                            || particleType == ParticleTypes.SWEEP_ATTACK
                            || particleType == ParticleTypes.DAMAGE_INDICATOR;
            return bl && HitParticles.hideVanilla()
                    ? true
                    : particleOptions == ParticleTypes.TOTEM_OF_UNDYING
                            && TotemPop.hideVanillaParticles();
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static boolean particleCreateHidden(Object object) {
        try {
            ParticleOptions particleOptions = (ParticleOptions) object;
            if (particleOptions == null) {
                return false;
            }

            var particleType = particleOptions.getType();
            return (particleType == ParticleTypes.SWEEP_ATTACK
                            || particleType == ParticleTypes.DAMAGE_INDICATOR)
                    && HitParticles.hideVanilla();
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static void emoteWingsBegin(Object object, Object object1) {
        emoteWingsPushed = false;

        try {
            PoseStack poseStack = (PoseStack) object;
            if (PlayerModel.isModelState((LivingEntityRenderState) object1)) {
                poseStack.pushPose();
                emoteWingsPushed =
                        PlayerModel.capeTransform(
                                poseStack, ((HumanoidRenderState) object1).isCrouching);
                if (!emoteWingsPushed) {
                    poseStack.popPose();
                }

                return;
            }

            if (!Emotes.isBodyState(object1)) {
                return;
            }

            poseStack.pushPose();
            emoteWingsPushed = true;
            Emotes.torsoTransform(poseStack);
        } catch (Throwable throwable) {
        }
    }

    public static void emoteWingsEnd(Object object) {
        try {
            if (emoteWingsPushed) {
                ((PoseStack) object).popPose();
                emoteWingsPushed = false;
            }
        } catch (Throwable throwable) {
        }
    }

    public static long timerScaleMs(long l, long m) {
        try {
            if (Unload.isUnloaded()) {
                return m;
            }

            if (!Timer.isActive()) {
                return m;
            }

            float f = Timer.getMultiplier();
            return !(f <= 0.0F) && f != 1.0F ? l - (long) ((float) (l - m) * f) : m;
        } catch (Throwable throwable) {
            return m;
        }
    }

    public static Vec3 fireworkBoost(Object object) {
        LivingEntity livingEntity = (LivingEntity) object;

        try {
            if (livingEntity == Minecraft.getInstance().player
                    && MoveFix.shouldApplyRotationFix()) {
                return AimAssist.getRotationVector(
                        LocalPlayerRotationState.tickServerPitch,
                        LocalPlayerRotationState.tickServerYaw);
            }
        } catch (Throwable throwable) {
        }

        return livingEntity.getLookAngle();
    }

    public static Object shulkerTooltipComponent(Object object) {
        try {
            if (object instanceof ShulkerBoxTooltip shulkerBoxTooltip) {
                return new ClientShulkerBoxTooltip(shulkerBoxTooltip);
            }
        } catch (Throwable throwable) {
        }

        return null;
    }

    public static Object shulkerTooltipImage(Object object) {
        try {
            TooltipComponent tooltipComponent = ShulkerBoxView.tooltipFor((ItemStack) object);
            if (tooltipComponent != null) {
                return Optional.of(tooltipComponent);
            }
        } catch (Throwable throwable) {
        }

        return null;
    }

    public static Object priceLines(Object object, Object object1, Object object2, Object object3) {
        try {
            return Prices.lines(
                    (ItemStack) object,
                    (TooltipContext) object1,
                    (Player) object2,
                    (TooltipFlag) object3);
        } catch (Throwable throwable) {
            return null;
        }
    }

    public static boolean hideContainerNames(Object object, Object object1) {
        try {
            return object == DataComponents.CONTAINER
                    && ShulkerBoxView.namesHidden((ItemStack) object1);
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static void itemPhysicsExtract(Object object, Object object1) {
        try {
            ItemPhysics.extract((ItemEntity) object, (ItemEntityRenderState) object1);
        } catch (Throwable throwable) {
        }
    }

    public static boolean itemPhysicsSubmit(Object object, Object object1, Object object2) {
        try {
            return ItemPhysics.submit(
                    (ItemEntityRenderState) object,
                    (PoseStack) object1,
                    (SubmitNodeCollector) object2);
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static boolean guiSplit(Object object) {
        try {
            if (!StreamProofOverlay.wantsGuiSplit()) {
                return false;
            }

            GuiRenderer guiRenderer = (GuiRenderer) object;
            return StreamProofOverlay.guiSplit(() -> guiRenderer.render());
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static void guiStateReset(Object object) {
        try {
            if (StreamProofOverlay.keepGuiState()) {
                return;
            }

            ((GuiRenderState) object).reset();
        } catch (Throwable throwable) {
        }
    }
}
