package need.clarity.agent;

import java.io.InputStream;
import java.lang.instrument.ClassFileTransformer;
import java.nio.charset.StandardCharsets;
import java.security.ProtectionDomain;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.LineNumberNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TryCatchBlockNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

public class ClarityTransformer implements ClassFileTransformer {
    private static final Set<String> TARGETS =
            Set.of(
                    "net/minecraft/network/Connection",
                    "net/minecraft/client/player/LocalPlayer",
                    "net/minecraft/client/player/KeyboardInput",
                    "net/minecraft/client/Minecraft",
                    "net/minecraft/world/entity/Entity",
                    "net/minecraft/world/entity/player/Player",
                    "net/minecraft/world/entity/LivingEntity",
                    "net/minecraft/client/multiplayer/MultiPlayerGameMode",
                    "net/minecraft/client/renderer/GameRenderer",
                    "net/minecraft/world/level/Level",
                    "net/minecraft/client/multiplayer/ClientLevel",
                    "net/minecraft/client/renderer/fog/FogRenderer",
                    "net/minecraft/client/renderer/LightmapRenderStateExtractor",
                    "net/minecraft/client/renderer/entity/player/AvatarRenderer",
                    "net/minecraft/client/renderer/SkyRenderer",
                    "net/minecraft/client/gui/Gui",
                    "net/minecraft/client/gui/Hud",
                    "net/minecraft/client/Camera",
                    "net/minecraft/client/renderer/LevelRenderer",
                    "net/minecraft/client/renderer/extract/LevelExtractor",
                    "net/minecraft/client/renderer/ScreenEffectRenderer",
                    "net/minecraft/client/renderer/entity/EntityRenderer",
                    "net/minecraft/client/renderer/entity/EntityRenderDispatcher",
                    "net/minecraft/client/renderer/entity/LivingEntityRenderer",
                    "net/minecraft/client/multiplayer/ClientCommonPacketListenerImpl",
                    "net/minecraft/client/ClientBrandRetriever",
                    "net/minecraft/client/renderer/chunk/CompiledSectionMesh",
                    "net/minecraft/world/level/block/PowderSnowBlock",
                    "net/minecraft/client/KeyboardHandler",
                    "net/minecraft/client/MouseHandler",
                    "net/minecraft/client/multiplayer/PlayerInfo",
                    "net/minecraft/client/gui/components/ChatComponent",
                    "net/minecraft/client/gui/screens/ChatScreen",
                    "net/minecraft/client/gui/components/PlayerTabOverlay",
                    "net/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer",
                    "net/minecraft/client/renderer/entity/EndCrystalRenderer",
                    "net/minecraft/client/resources/sounds/SoundManager",
                    "net/minecraft/client/sounds/SoundManager",
                    "net/minecraft/client/renderer/ShaderManager",
                    "net/minecraft/client/renderer/entity/layers/CapeLayer",
                    "net/minecraft/client/renderer/entity/layers/ItemInHandLayer",
                    "net/minecraft/client/model/geom/ModelPart",
                    "net/minecraft/CrashReportCategory",
                    "net/minecraft/client/renderer/PostChain",
                    "net/minecraft/client/renderer/PostPass",
                    "net/minecraft/client/renderer/ProjectionMatrixBuffer",
                    "net/minecraft/client/multiplayer/ClientPacketListener",
                    "net/minecraft/client/gui/components/ChatComponent$1",
                    "net/minecraft/util/StringDecomposer",
                    "net/minecraft/client/model/HumanoidModel",
                    "net/minecraft/client/renderer/WeatherEffectRenderer",
                    "net/minecraft/client/renderer/entity/layers/HumanoidArmorLayer",
                    "net/minecraft/client/particle/ParticleEngine",
                    "net/minecraft/client/renderer/entity/layers/WingsLayer",
                    "net/minecraft/client/DeltaTracker$Timer",
                    "net/minecraft/world/entity/projectile/FireworkRocketEntity",
                    "net/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipComponent",
                    "net/minecraft/world/item/ItemStack",
                    "net/minecraft/client/renderer/entity/ItemEntityRenderer",
                    "net/minecraft/client/renderer/item/ItemModelResolver",
                    "net/minecraft/client/renderer/entity/ArrowRenderer",
                    "net/minecraft/client/gui/render/GuiRenderer",
                    "net/minecraft/world/level/BlockCollisions",
                    "net/minecraft/client/gui/screens/LoadingOverlay",
                    "net/minecraft/client/gui/screens/Screen",
                    "net/minecraft/client/gui/screens/inventory/AbstractContainerScreen",
                    "net/minecraft/client/renderer/entity/AbstractBoatRenderer",
                    "net/minecraft/client/renderer/texture/TextureAtlasSprite",
                    "net/minecraft/client/sounds/SoundEngine",
                    "com/mojang/blaze3d/audio/Channel",
                    "com/mojang/blaze3d/audio/Library",
                    "com/mojang/renderpearl/backend/opengl/GlStateManager",
                    "com/mojang/renderpearl/backend/opengl/GlRenderPipeline",
                    "com/mojang/renderpearl/backend/opengl/GlProgram",
                    "net/minecraft/client/gui/components/inventory/SlotWidget",
                    "net/minecraft/client/ClientClockManager",
                    "net/minecraft/client/ClientClockManager$ClientClockInstance");
    private static final String FAKE_BASE = "dev/clarity/bridge/FakeBaseBridge";
    private static final String INVENTORY = "dev/clarity/bridge/InventoryBridge";
    private static final String WORLD = "dev/clarity/bridge/WorldBridge";
    private static final String HAND_PASS =
            "(Lnet/minecraft/client/renderer/state/level/CameraRenderState;Lnet/minecraft/client/renderer/state/level/PlayerRenderState;Lcom/mojang/renderpearl/api/textures/GpuTextureView;)V";

    public ClarityTransformer() {
        ClassLoader classLoader = ClarityTransformer.class.getClassLoader().getParent();
        GameReady.await(classLoader);
        if (GameReady.rendersWithoutOpenGl(classLoader)) {
            throw new IllegalStateException(
                    "Minecraft is using Vulkan. Set Video Settings > Graphics API to Prefer OpenGL,"
                            + " restart the game and inject again");
        }

        preloadTargets(classLoader);
    }

    public static void preloadTargets(ClassLoader classLoader) {
        LinkedHashSet<String> linkedHashSet = new LinkedHashSet<>(TARGETS);
        linkedHashSet.addAll(StandInHooks.CLASSES);

        for (String string : linkedHashSet) {
            try {
                Class.forName(string.replace('/', '.'), false, classLoader);
            } catch (Throwable throwable) {
            }
        }
    }

    public static boolean isTargetClass(String string) {
        return TARGETS.contains(string) || StandInHooks.handles(string);
    }

    @Override
    public byte[] transform(
            ClassLoader classLoader,
            String string,
            Class class_,
            ProtectionDomain protectionDomain,
            byte[] b) {
        if (string != null && !string.startsWith("need/") && isTargetClass(string)) {
            try {
                byte[] c =
                        switch (string) {
                            case "net/minecraft/network/Connection" ->
                                    this.transformConnection(b, classLoader);
                            case "net/minecraft/client/player/LocalPlayer" ->
                                    this.transformLocalPlayer(b, classLoader);
                            case "net/minecraft/client/player/KeyboardInput" ->
                                    this.transformKeyboardInput(b, classLoader);
                            case "net/minecraft/client/Minecraft" ->
                                    this.transformMinecraft(b, classLoader);
                            case "net/minecraft/world/entity/Entity" ->
                                    this.transformEntity(b, classLoader);
                            case "net/minecraft/world/entity/player/Player" ->
                                    this.transformPlayer(b, classLoader);
                            case "net/minecraft/world/entity/LivingEntity" ->
                                    this.transformLivingEntity(b, classLoader);
                            case "net/minecraft/client/multiplayer/MultiPlayerGameMode" ->
                                    this.transformMultiPlayerGameMode(b, classLoader);
                            case "net/minecraft/client/renderer/GameRenderer" ->
                                    this.transformGameRenderer(b, classLoader);
                            case "net/minecraft/world/level/Level" ->
                                    this.transformLevel(b, classLoader);
                            case "net/minecraft/client/multiplayer/ClientLevel" ->
                                    this.transformClientLevel(b, classLoader);
                            case "net/minecraft/client/renderer/fog/FogRenderer" ->
                                    this.transformFogRenderer(b, classLoader);
                            case "net/minecraft/client/renderer/LightmapRenderStateExtractor" ->
                                    this.transformLightmapExtractor(b, classLoader);
                            case "net/minecraft/client/renderer/entity/player/AvatarRenderer" ->
                                    this.transformAvatarRenderer(b, classLoader);
                            case "net/minecraft/client/renderer/SkyRenderer" ->
                                    this.transformSkyRenderer(b, classLoader);
                            case "net/minecraft/client/gui/Gui" ->
                                    this.transformGui(b, classLoader);
                            case "net/minecraft/client/gui/Hud" ->
                                    this.transformHud(b, classLoader);
                            case "net/minecraft/client/Camera" ->
                                    this.transformCamera(b, classLoader);
                            case "net/minecraft/client/renderer/LevelRenderer" ->
                                    this.transformLevelRenderer(b, classLoader);
                            case "net/minecraft/client/renderer/extract/LevelExtractor" ->
                                    this.transformLevelExtractor(b, classLoader);
                            case "net/minecraft/client/renderer/ScreenEffectRenderer" ->
                                    this.transformScreenEffectRenderer(b, classLoader);
                            case "net/minecraft/client/renderer/entity/EntityRenderer" ->
                                    this.transformEntityRenderer(b, classLoader);
                            case "net/minecraft/client/renderer/entity/EntityRenderDispatcher" ->
                                    this.transformEntityRenderDispatcher(b, classLoader);
                            case "net/minecraft/client/renderer/entity/LivingEntityRenderer" ->
                                    this.transformLivingEntityRenderer(b, classLoader);
                            case "net/minecraft/client/multiplayer/ClientCommonPacketListenerImpl" ->
                                    this.transformClientCommonPacketListener(b, classLoader);
                            case "net/minecraft/client/ClientBrandRetriever" ->
                                    this.transformClientBrandRetriever(b, classLoader);
                            case "net/minecraft/client/renderer/chunk/CompiledSectionMesh" ->
                                    this.transformCompiledSectionMesh(b, classLoader);
                            case "net/minecraft/world/level/block/PowderSnowBlock" ->
                                    this.transformPowderSnowBlock(b, classLoader);
                            case "net/minecraft/client/KeyboardHandler" ->
                                    this.transformKeyboardHandler(b, classLoader);
                            case "net/minecraft/client/MouseHandler" ->
                                    this.transformMouseHandler(b, classLoader);
                            case "net/minecraft/client/multiplayer/PlayerInfo" ->
                                    this.transformPlayerInfo(b, classLoader);
                            case "net/minecraft/client/gui/components/ChatComponent" ->
                                    this.transformChatComponent(b, classLoader);
                            case "net/minecraft/client/gui/screens/ChatScreen" ->
                                    this.transformChatScreen(b, classLoader);
                            case "net/minecraft/client/gui/components/PlayerTabOverlay" ->
                                    this.transformPlayerTabOverlay(b, classLoader);
                            case "net/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer" ->
                                    this.transformFirstPersonHandsAndItemsRenderer(b, classLoader);
                            case "net/minecraft/client/renderer/entity/EndCrystalRenderer" ->
                                    this.transformEndCrystalRenderer(b, classLoader);
                            case "net/minecraft/client/resources/sounds/SoundManager",
                                            "net/minecraft/client/sounds/SoundManager" ->
                                    this.wrapReloadResourceManager(
                                            this.transformSoundManager(b, classLoader),
                                            classLoader);
                            case "net/minecraft/client/renderer/ShaderManager" ->
                                    this.wrapReloadResourceManager(b, classLoader);
                            case "net/minecraft/client/renderer/entity/layers/CapeLayer" ->
                                    this.transformCapeLayer(b, classLoader);
                            case "net/minecraft/client/renderer/entity/layers/ItemInHandLayer" ->
                                    this.transformItemInHandLayer(b, classLoader);
                            case "net/minecraft/client/model/geom/ModelPart" ->
                                    this.transformModelPart(b, classLoader);
                            case "net/minecraft/CrashReportCategory" ->
                                    this.transformCrashReportCategory(b, classLoader);
                            case "net/minecraft/client/renderer/PostChain" ->
                                    this.transformPostChain(b, classLoader);
                            case "net/minecraft/client/renderer/PostPass" ->
                                    this.transformPostPass(b, classLoader);
                            case "net/minecraft/client/renderer/ProjectionMatrixBuffer" ->
                                    this.transformProjectionMatrixBuffer(b, classLoader);
                            case "net/minecraft/client/multiplayer/ClientPacketListener" ->
                                    this.transformClientPacketListener(b, classLoader);
                            case "net/minecraft/client/gui/components/ChatComponent$1" ->
                                    this.transformChatLineVisitor(b, classLoader);
                            case "net/minecraft/util/StringDecomposer" ->
                                    this.transformStringDecomposer(b, classLoader);
                            case "net/minecraft/client/model/HumanoidModel" ->
                                    this.transformHumanoidModel(b, classLoader);
                            case "net/minecraft/client/renderer/WeatherEffectRenderer" ->
                                    this.transformWeatherEffectRenderer(b, classLoader);
                            case "net/minecraft/client/renderer/entity/layers/HumanoidArmorLayer" ->
                                    this.transformHumanoidArmorLayer(b, classLoader);
                            case "net/minecraft/client/particle/ParticleEngine" ->
                                    this.transformParticleEngine(b, classLoader);
                            case "net/minecraft/client/renderer/entity/layers/WingsLayer" ->
                                    this.transformWingsLayer(b, classLoader);
                            case "net/minecraft/client/DeltaTracker$Timer" ->
                                    this.transformTimer(b, classLoader);
                            case "net/minecraft/world/entity/projectile/FireworkRocketEntity" ->
                                    this.transformFireworkRocket(b, classLoader);
                            case "net/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipComponent" ->
                                    this.transformClientTooltipComponent(b, classLoader);
                            case "net/minecraft/world/item/ItemStack" ->
                                    this.transformItemStack(b, classLoader);
                            case "net/minecraft/client/renderer/entity/ItemEntityRenderer" ->
                                    this.transformItemEntityRenderer(b, classLoader);
                            case "net/minecraft/client/renderer/item/ItemModelResolver" ->
                                    this.transformItemModelResolver(b, classLoader);
                            case "net/minecraft/client/renderer/entity/ArrowRenderer" ->
                                    this.transformArrowRenderer(b, classLoader);
                            case "net/minecraft/client/gui/render/GuiRenderer" ->
                                    this.transformGuiRenderer(b, classLoader);
                            case "net/minecraft/world/level/BlockCollisions" ->
                                    this.transformBlockCollisions(b, classLoader);
                            case "net/minecraft/client/gui/screens/LoadingOverlay" ->
                                    this.transformLoadingOverlay(b, classLoader);
                            case "net/minecraft/client/gui/screens/Screen" ->
                                    this.transformScreen(b, classLoader);
                            case "net/minecraft/client/gui/screens/inventory/AbstractContainerScreen" ->
                                    this.transformContainerScreen(b, classLoader);
                            case "net/minecraft/client/renderer/entity/AbstractBoatRenderer" ->
                                    this.transformBoatRenderer(b, classLoader);
                            case "net/minecraft/client/renderer/texture/TextureAtlasSprite" ->
                                    this.transformAtlasSprite(b, classLoader);
                            case "net/minecraft/client/sounds/SoundEngine" ->
                                    this.transformSoundEngine(b, classLoader);
                            case "com/mojang/blaze3d/audio/Channel" ->
                                    this.transformSoundChannel(b, classLoader);
                            case "com/mojang/blaze3d/audio/Library" ->
                                    this.transformSoundLibrary(b, classLoader);
                            case "com/mojang/renderpearl/backend/opengl/GlStateManager" ->
                                    this.transformGlState(b, classLoader);
                            case "com/mojang/renderpearl/backend/opengl/GlRenderPipeline" ->
                                    this.transformGlPipeline(b, classLoader);
                            case "com/mojang/renderpearl/backend/opengl/GlProgram" ->
                                    this.transformGlProgram(b, classLoader);
                            case "net/minecraft/client/gui/components/inventory/SlotWidget" ->
                                    this.transformSlotWidget(b, classLoader);
                            case "net/minecraft/client/ClientClockManager" ->
                                    this.transformClientClock(b, classLoader);
                            case "net/minecraft/client/ClientClockManager$ClientClockInstance" ->
                                    this.transformClockInstance(b, classLoader);
                            default -> null;
                        };
                if (StandInHooks.handles(string) && StandInHooks.active(classLoader)) {
                    ClassNode classNode = read(c != null ? c : b);
                    StandInHooks.apply(classNode);
                    c = write(classNode, classLoader);
                }

                return c;
            } catch (Throwable throwable) {
                System.err.println(
                        "[Clarity Agent] FAILED to transform: " + string + " -> " + throwable);
                throwable.printStackTrace();
                return null;
            }
        } else {
            return null;
        }
    }

    private static boolean containsCall(MethodNode methodNode, String string, String string1) {
        return methodNode.name.equals(string)
                || methodNode.name.startsWith("mixinextras$bridge$" + string1 + "$");
    }

    private static InsnList call(
            String string, String string1, String string2, AbstractInsnNode... abstractInsnNodes) {
        InsnList insnList = new InsnList();

        for (AbstractInsnNode abstractInsnNode : abstractInsnNodes) {
            insnList.add(abstractInsnNode);
        }

        insnList.add(new MethodInsnNode(184, string, string1, string2, false));
        return insnList;
    }

    private static VarInsnNode load(int i) {
        return new VarInsnNode(25, i);
    }

    private static InsnList cancelIf(InsnList insnList, int... i) {
        LabelNode labelNode = new LabelNode();
        insnList.add(new JumpInsnNode(153, labelNode));

        for (int j : i) {
            insnList.add(new InsnNode(j));
        }

        insnList.add(labelNode);
        return insnList;
    }

    private static InsnList replaceIf(InsnList insnList, String string) {
        LabelNode labelNode = new LabelNode();
        insnList.add(new InsnNode(89));
        insnList.add(new JumpInsnNode(198, labelNode));
        insnList.add(new TypeInsnNode(192, string));
        insnList.add(new InsnNode(176));
        insnList.add(labelNode);
        insnList.add(new InsnNode(87));
        return insnList;
    }

    private static void atHead(MethodNode methodNode, InsnList insnList) {
        if (methodNode != null) {
            methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);
        }
    }

    private static void atReturns(MethodNode methodNode, Supplier<InsnList> supplier) {
        if (methodNode != null) {
            for (AbstractInsnNode abstractInsnNode : findReturns(methodNode)) {
                methodNode.instructions.insertBefore(abstractInsnNode, (InsnList) supplier.get());
            }
        }
    }

    private static void atTail(MethodNode methodNode, InsnList insnList) {
        if (methodNode != null) {
            List<AbstractInsnNode> list = findReturns(methodNode);
            if (!list.isEmpty()) {
                methodNode.instructions.insertBefore(
                        (AbstractInsnNode) list.get(list.size() - 1), insnList);
            }
        }
    }

    private static void redirectCall(
            ClassNode classNode,
            String string,
            String string1,
            String string2,
            String string3,
            String string4,
            String string5) {
        if (!redirectIn(
                findMethod(classNode, string), string1, string2, string3, string4, string5)) {
            MethodNode methodNode = null;

            for (MethodNode methodNode1 : (List<MethodNode>) classNode.methods) {
                if (!methodNode1.name.equals(string)
                        && containsCall(methodNode1, string, string1)) {
                    if (methodNode != null) {
                        return;
                    }

                    methodNode = methodNode1;
                }
            }

            redirectIn(methodNode, string1, string2, string3, string4, string5);
        }
    }

    private static boolean redirectIn(
            MethodNode methodNode,
            String string,
            String string1,
            String string2,
            String string3,
            String string4) {
        boolean bl = false;
        if (methodNode != null) {
            for (AbstractInsnNode abstractInsnNode : methodNode.instructions.toArray()) {
                if (abstractInsnNode instanceof MethodInsnNode methodInsnNode
                        && methodInsnNode.getOpcode() == 182
                        && methodInsnNode.name.equals(string)
                        && methodInsnNode.desc.equals(string1)) {
                    methodNode.instructions.set(
                            abstractInsnNode,
                            new MethodInsnNode(184, string2, string3, string4, false));
                    bl = true;
                }
            }
        }

        return bl;
    }

    private static InsnList replaceArg(int i, String string, InsnList insnList) {
        insnList.add(new TypeInsnNode(192, string));
        insnList.add(new VarInsnNode(58, i));
        return insnList;
    }

    private static boolean isAvatarSubmit(MethodNode methodNode) {
        return methodNode.name.equals("submit")
                && methodNode.desc.startsWith(
                        "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;");
    }

    private static ClassNode read(byte[] b) {
        ClassReader classReader = new ClassReader(b);
        ClassNode classNode = new ClassNode();
        classReader.accept(classNode, 8);
        classNode.methods.sort(
                Comparator.comparingInt(ClarityTransformer::sourceOrder)
                        .thenComparing(methodNode -> methodNode.name)
                        .thenComparing(methodNode -> methodNode.desc));
        return classNode;
    }

    private static int sourceOrder(MethodNode methodNode) {
        if ((methodNode.access & 64) != 0) {
            return Integer.MAX_VALUE;
        }

        for (AbstractInsnNode abstractInsnNode = methodNode.instructions.getFirst();
                abstractInsnNode != null;
                abstractInsnNode = abstractInsnNode.getNext()) {
            if (abstractInsnNode instanceof LineNumberNode lineNumberNode) {
                return lineNumberNode.line + ((methodNode.access & 4096) != 0 ? 1048576 : 0);
            }
        }

        return 2147483646;
    }

    private static boolean extendsClass(String string, String string1, ClassLoader classLoader) {
        ClassLoader classLoader1 =
                classLoader != null ? classLoader : ClassLoader.getSystemClassLoader();
        String string2 = string;

        while (string2 != null && !string2.startsWith("[") && !string2.startsWith("java/")) {
            if (string2.equals(string1)) {
                return true;
            }

            try (InputStream inputStream = classLoader1.getResourceAsStream(string2 + ".class")) {
                if (inputStream == null) {
                    return false;
                }

                string2 = new ClassReader(inputStream.readAllBytes()).getSuperName();
            } catch (Throwable throwable) {
                return false;
            }
        }

        return false;
    }

    private static byte[] write(final ClassNode classNode, final ClassLoader classLoader) {
        ClassWriter classWriter =
                new ClassWriter(2) {
                    @Override
                    protected String getCommonSuperClass(String string, String string1) {
                        if (string.equals(string1)) {
                            return string;
                        }

                        if (string.equals(classNode.name)
                                && ClarityTransformer.extendsClass(string1, string, classLoader)) {
                            return string;
                        }

                        if (string1.equals(classNode.name)
                                && ClarityTransformer.extendsClass(string, string1, classLoader)) {
                            return string1;
                        }

                        if (string.equals(classNode.name)) {
                            return classNode.superName == null
                                    ? "java/lang/Object"
                                    : this.getCommonSuperClass(classNode.superName, string1);
                        }

                        if (string1.equals(classNode.name)) {
                            return classNode.superName == null
                                    ? "java/lang/Object"
                                    : this.getCommonSuperClass(string, classNode.superName);
                        }

                        ClassLoader classLoader1 =
                                classLoader != null
                                        ? classLoader
                                        : ClassLoader.getSystemClassLoader();

                        try {
                            var firstClass =
                                    Class.forName(string.replace('/', '.'), false, classLoader1);
                            var secondClass =
                                    Class.forName(string1.replace('/', '.'), false, classLoader1);
                            if (firstClass.isAssignableFrom(secondClass)) {
                                return string;
                            }

                            if (secondClass.isAssignableFrom(firstClass)) {
                                return string1;
                            }

                            if (!firstClass.isInterface() && !secondClass.isInterface()) {
                                do {
                                    firstClass = firstClass.getSuperclass();
                                } while (!firstClass.isAssignableFrom(secondClass));

                                return firstClass.getName().replace('.', '/');
                            } else {
                                return "java/lang/Object";
                            }
                        } catch (Throwable throwable) {
                            return "java/lang/Object";
                        }
                    }

                };
        classNode.accept(classWriter);
        return classWriter.toByteArray();
    }

    private static byte[] writeMaxs(final ClassNode classNode, final ClassLoader classLoader) {
        ClassWriter classWriter =
                new ClassWriter(1) {
                    @Override
                    protected String getCommonSuperClass(String string, String string1) {
                        if (string.equals(string1)) {
                            return string;
                        }

                        if (string.equals(classNode.name)
                                && ClarityTransformer.extendsClass(string1, string, classLoader)) {
                            return string;
                        }

                        if (string1.equals(classNode.name)
                                && ClarityTransformer.extendsClass(string, string1, classLoader)) {
                            return string1;
                        }

                        if (string.equals(classNode.name)) {
                            return classNode.superName == null
                                    ? "java/lang/Object"
                                    : this.getCommonSuperClass(classNode.superName, string1);
                        }

                        if (string1.equals(classNode.name)) {
                            return classNode.superName == null
                                    ? "java/lang/Object"
                                    : this.getCommonSuperClass(string, classNode.superName);
                        }

                        ClassLoader classLoader1 =
                                classLoader != null
                                        ? classLoader
                                        : ClassLoader.getSystemClassLoader();

                        try {
                            var firstClass =
                                    Class.forName(string.replace('/', '.'), false, classLoader1);
                            var secondClass =
                                    Class.forName(string1.replace('/', '.'), false, classLoader1);
                            if (firstClass.isAssignableFrom(secondClass)) {
                                return string;
                            }

                            if (secondClass.isAssignableFrom(firstClass)) {
                                return string1;
                            }

                            if (!firstClass.isInterface() && !secondClass.isInterface()) {
                                do {
                                    firstClass = firstClass.getSuperclass();
                                } while (!firstClass.isAssignableFrom(secondClass));

                                return firstClass.getName().replace('.', '/');
                            } else {
                                return "java/lang/Object";
                            }
                        } catch (Throwable throwable) {
                            return "java/lang/Object";
                        }
                    }

                };
        classNode.accept(classWriter);
        return classWriter.toByteArray();
    }

    private static MethodNode findMethod(ClassNode classNode, String string) {
        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals(string)) {
                return methodNode;
            }
        }

        return null;
    }

    private static MethodNode findMethod(ClassNode classNode, String string, String string1) {
        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals(string) && methodNode.desc.equals(string1)) {
                return methodNode;
            }
        }

        return null;
    }

    private static void insertHeadCall(
            MethodNode methodNode, String string, String string1, String string2) {
        InsnList insnList = new InsnList();
        insnList.add(new MethodInsnNode(184, string, string1, string2, false));
        methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);
    }

    private static void insertCancellableHead(
            MethodNode methodNode, String string, String string1, String string2) {
        InsnList insnList = new InsnList();
        LabelNode labelNode = new LabelNode();
        insnList.add(new MethodInsnNode(184, string, string1, string2, false));
        insnList.add(new JumpInsnNode(153, labelNode));
        insnList.add(new InsnNode(177));
        insnList.add(labelNode);
        methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);
    }

    private static List<AbstractInsnNode> findReturns(MethodNode methodNode) {
        ArrayList<AbstractInsnNode> arrayList = new ArrayList<>();

        for (AbstractInsnNode abstractInsnNode :
                (Iterable<AbstractInsnNode>) methodNode.instructions) {
            int i = abstractInsnNode.getOpcode();
            if (i >= 172 && i <= 177) {
                arrayList.add(abstractInsnNode);
            }
        }

        return arrayList;
    }

    private static int argSlot(MethodNode methodNode, int i) {
        int j = (methodNode.access & 8) != 0 ? 0 : 1;
        Type[] types = Type.getArgumentTypes(methodNode.desc);

        for (int k = 0; k < i; k++) {
            j += types[k].getSize();
        }

        return j;
    }

    private static void wrapFloatReturn(MethodNode methodNode, String string, String string1) {
        for (AbstractInsnNode abstractInsnNode : findReturns(methodNode)) {
            if (abstractInsnNode.getOpcode() == 174) {
                methodNode.instructions.insertBefore(
                        abstractInsnNode, new MethodInsnNode(184, string, string1, "(F)F", false));
            }
        }
    }

    private byte[] transformConnection(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("genericsFtw")) {
                InsnList insnList = new InsnList();
                LabelNode labelNode = new LabelNode();
                insnList.add(new VarInsnNode(25, 0));
                insnList.add(new VarInsnNode(25, 1));
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/ConnectionBridge",
                                "onPacketReceive",
                                "(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;)Z",
                                false));
                insnList.add(new JumpInsnNode(153, labelNode));
                insnList.add(new InsnNode(177));
                insnList.add(labelNode);
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);
                break;
            }
        }

        for (MethodNode methodNode1 : (List<MethodNode>) classNode.methods) {
            if (methodNode1.name.equals("send")
                    && methodNode1.desc.startsWith("(Lnet/minecraft/network/protocol/Packet;")) {
                InsnList insnList1 = new InsnList();
                insnList1.add(new VarInsnNode(25, 1));
                insnList1.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/ConnectionBridge",
                                "onConnectionSend",
                                "(Lnet/minecraft/network/protocol/Packet;)V",
                                false));
                methodNode1.instructions.insertBefore(
                        methodNode1.instructions.getFirst(), insnList1);
                break;
            }
        }

        atHead(
                findMethod(
                        classNode,
                        "sendPacket",
                        "(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;Z)V"),
                cancelIf(
                        call(
                                "dev/clarity/bridge/ConnectionBridge",
                                "holdPacket",
                                "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Z",
                                load(0),
                                load(1),
                                load(2)),
                        177));
        return write(classNode, classLoader);
    }

    private byte[] transformBlockCollisions(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (containsCall(methodNode, "computeNext", "getBlockState")) {
                boolean bl = (methodNode.access & 8) != 0;

                for (AbstractInsnNode abstractInsnNode : methodNode.instructions.toArray()) {
                    if (abstractInsnNode instanceof MethodInsnNode methodInsnNode
                            && methodInsnNode.owner.equals("net/minecraft/world/level/BlockGetter")
                            && methodInsnNode.name.equals("getBlockState")) {
                        InsnList insnList =
                                bl
                                        ? call(
                                                "dev/clarity/bridge/FakeBaseBridge",
                                                "walkBlock",
                                                "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;")
                                        : call(
                                                "dev/clarity/bridge/FakeBaseBridge",
                                                "walkState",
                                                "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;",
                                                load(0),
                                                new FieldInsnNode(
                                                        180,
                                                        classNode.name,
                                                        "collisionGetter",
                                                        "Lnet/minecraft/world/level/CollisionGetter;"),
                                                load(0),
                                                new FieldInsnNode(
                                                        180,
                                                        classNode.name,
                                                        "pos",
                                                        "Lnet/minecraft/core/BlockPos$MutableBlockPos;"));
                        insnList.add(
                                new TypeInsnNode(
                                        192, "net/minecraft/world/level/block/state/BlockState"));
                        methodNode.instructions.insert(abstractInsnNode, insnList);
                        if (bl) {
                            methodNode.instructions.remove(abstractInsnNode);
                        }
                    }
                }
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformLoadingOverlay(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);
        atHead(
                findMethod(classNode, "update", "(Lnet/minecraft/client/DeltaTracker;)V"),
                cancelIf(call("dev/clarity/bridge/ScreenBridge", "launchWaiting", "()Z"), 177));
        atHead(
                findMethod(
                        classNode,
                        "extractRenderState",
                        "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"),
                cancelIf(
                        call(
                                "dev/clarity/bridge/ScreenBridge",
                                "launchIntro",
                                "(Ljava/lang/Object;Ljava/lang/Object;JZ)Z",
                                load(1),
                                load(0),
                                new FieldInsnNode(
                                        180,
                                        classNode.name,
                                        "reload",
                                        "Lnet/minecraft/server/packs/resources/ReloadInstance;"),
                                load(0),
                                new FieldInsnNode(180, classNode.name, "fadeOutStart", "J"),
                                load(0),
                                new FieldInsnNode(180, classNode.name, "fadeIn", "Z")),
                        177));
        return write(classNode, classLoader);
    }

    private byte[] transformScreen(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);
        MethodNode methodNode =
                findMethod(
                        classNode,
                        "extractRenderStateWithTooltipAndSubtitles",
                        "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V");
        atReturns(
                methodNode,
                () ->
                        call(
                                "dev/clarity/bridge/InventoryBridge",
                                "endScreen",
                                "(Ljava/lang/Object;Ljava/lang/Object;)V",
                                load(0),
                                load(1)));
        atHead(
                methodNode,
                call(
                        "dev/clarity/bridge/InventoryBridge",
                        "beginScreen",
                        "(Ljava/lang/Object;Ljava/lang/Object;)V",
                        load(0),
                        load(1)));
        atHead(
                findMethod(
                        classNode,
                        "extractBackground",
                        "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"),
                cancelIf(
                        call(
                                "dev/clarity/bridge/InventoryBridge",
                                "hidesBackground",
                                "(Ljava/lang/Object;)Z",
                                load(0)),
                        177));
        return write(classNode, classLoader);
    }

    private byte[] transformContainerScreen(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);
        String string = "dev/clarity/bridge/ScreenBridge";
        atHead(
                findMethod(
                        classNode,
                        "mouseClicked",
                        "(Lnet/minecraft/client/input/MouseButtonEvent;Z)Z"),
                call(
                        string,
                        "mousePress",
                        "(Ljava/lang/Object;Ljava/lang/Object;)V",
                        load(0),
                        load(1)));
        atHead(
                findMethod(
                        classNode,
                        "mouseDragged",
                        "(Lnet/minecraft/client/input/MouseButtonEvent;DD)Z"),
                call(
                        string,
                        "mouseDrag",
                        "(Ljava/lang/Object;Ljava/lang/Object;)V",
                        load(0),
                        load(1)));
        atHead(
                findMethod(
                        classNode,
                        "mouseReleased",
                        "(Lnet/minecraft/client/input/MouseButtonEvent;)Z"),
                call(string, "mouseRelease", "(Ljava/lang/Object;)V", load(1)));
        MethodNode methodNode =
                findMethod(
                        classNode,
                        "extractCarriedItem",
                        "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V");
        if (methodNode != null) {
            AbstractInsnNode abstractInsnNode;
            for (abstractInsnNode = methodNode.instructions.getFirst();
                    abstractInsnNode != null;
                    abstractInsnNode = abstractInsnNode.getNext()) {
                if (abstractInsnNode instanceof MethodInsnNode methodInsnNode
                        && (methodInsnNode.name.equals("getCarried")
                                || methodInsnNode.name.startsWith(
                                        "mixinextras$bridge$getCarried$"))) {
                    break;
                }
            }

            while (abstractInsnNode != null && abstractInsnNode.getOpcode() != 58) {
                abstractInsnNode = abstractInsnNode.getNext();
            }

            if (abstractInsnNode != null) {
                InsnList insnList =
                        call(
                                "dev/clarity/bridge/InventoryBridge",
                                "shownCarried",
                                "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;",
                                load(0));
                insnList.add(new TypeInsnNode(192, "net/minecraft/world/item/ItemStack"));
                methodNode.instructions.insertBefore(abstractInsnNode, insnList);
            }

            atHead(
                    methodNode,
                    call(
                            "dev/clarity/bridge/InventoryBridge",
                            "drawScreen",
                            "(Ljava/lang/Object;Ljava/lang/Object;)V",
                            load(0),
                            load(1)));
        }

        return write(classNode, classLoader);
    }

    private static boolean glideSlot(MethodNode methodNode) {
        if (methodNode == null) {
            return false;
        }

        for (AbstractInsnNode abstractInsnNode : methodNode.instructions.toArray()) {
            if (abstractInsnNode instanceof MethodInsnNode methodInsnNode
                    && methodInsnNode.owner.equals("net/minecraft/world/inventory/Slot")
                    && methodInsnNode.name.equals("getItem")) {
                InsnList insnList =
                        call(
                                "dev/clarity/bridge/InventoryBridge",
                                "shownSlot",
                                "(Ljava/lang/Object;)Ljava/lang/Object;");
                insnList.add(new TypeInsnNode(192, "net/minecraft/world/item/ItemStack"));
                methodNode.instructions.insert(abstractInsnNode, insnList);
                methodNode.instructions.remove(abstractInsnNode);
                return true;
            }
        }

        return false;
    }

    private byte[] transformBoatRenderer(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);
        atTail(
                findMethod(
                        classNode,
                        "extractRenderState",
                        "(Lnet/minecraft/world/entity/vehicle/boat/AbstractBoat;Lnet/minecraft/client/renderer/entity/state/BoatRenderState;F)V"),
                call(
                        "dev/clarity/bridge/BoatBridge",
                        "link",
                        "(Ljava/lang/Object;Ljava/lang/Object;)V",
                        load(1),
                        load(2)));
        atHead(
                findMethod(
                        classNode,
                        "submit",
                        "(Lnet/minecraft/client/renderer/entity/state/BoatRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V"),
                cancelIf(
                        call(
                                "dev/clarity/bridge/BoatBridge",
                                "hides",
                                "(Ljava/lang/Object;)Z",
                                load(1)),
                        177));
        return write(classNode, classLoader);
    }

    private byte[] transformGlPipeline(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);
        atTail(
                findMethod(classNode, "bind", "()V"),
                call(
                        "dev/clarity/bridge/WorldBridge",
                        "useProgram",
                        "(I)V",
                        load(0),
                        new FieldInsnNode(
                                180,
                                classNode.name,
                                "program",
                                "Lcom/mojang/renderpearl/backend/opengl/GlProgram;"),
                        new MethodInsnNode(
                                182,
                                "com/mojang/renderpearl/backend/opengl/GlProgram",
                                "getProgramId",
                                "()I",
                                false)));
        return write(classNode, classLoader);
    }

    private byte[] transformGlProgram(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);
        atHead(
                findMethod(classNode, "close", "()V"),
                call(
                        "dev/clarity/bridge/WorldBridge",
                        "deleteProgram",
                        "(I)V",
                        load(0),
                        new FieldInsnNode(180, classNode.name, "programId", "I")));
        return write(classNode, classLoader);
    }

    private byte[] transformSlotWidget(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);
        String string = "Lnet/minecraft/world/inventory/Slot;";
        MethodNode methodNode =
                findMethod(
                        classNode,
                        "extractWidgetRenderState",
                        "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V");
        if (!glideSlot(methodNode)) {
            for (MethodNode methodNode1 : (List<MethodNode>) classNode.methods) {
                if (methodNode1 != methodNode
                        && containsCall(methodNode1, "", "getItem")
                        && glideSlot(methodNode1)) {
                    break;
                }
            }
        }

        atReturns(
                methodNode,
                () ->
                        call(
                                "dev/clarity/bridge/InventoryBridge",
                                "afterSlot",
                                "(Ljava/lang/Object;)V",
                                load(1)));
        atHead(
                methodNode,
                call(
                        "dev/clarity/bridge/InventoryBridge",
                        "beforeSlot",
                        "(Ljava/lang/Object;Ljava/lang/Object;)V",
                        load(1),
                        load(0),
                        new FieldInsnNode(180, classNode.name, "slot", string)));
        MethodNode methodNode2 =
                findMethod(
                        classNode,
                        "extractSlotHighlight",
                        "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/resources/Identifier;)V");
        atReturns(
                methodNode2,
                () ->
                        call(
                                "dev/clarity/bridge/InventoryBridge",
                                "afterHighlight",
                                "(Ljava/lang/Object;)V",
                                load(1)));
        atHead(
                methodNode2,
                cancelIf(
                        call(
                                "dev/clarity/bridge/InventoryBridge",
                                "beforeHighlight",
                                "(Ljava/lang/Object;)Z",
                                load(1)),
                        177));
        return write(classNode, classLoader);
    }

    private byte[] transformAtlasSprite(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("<init>")) {
                atReturns(
                        methodNode,
                        () ->
                                call(
                                        "dev/clarity/bridge/WorldBridge",
                                        "sprite",
                                        "(Ljava/lang/Object;)V",
                                        load(0)));
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformSoundEngine(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);
        MethodNode methodNode =
                findMethod(
                        classNode,
                        "play",
                        "(Lnet/minecraft/client/resources/sounds/SoundInstance;)Lnet/minecraft/client/sounds/SoundEngine$PlayResult;");
        atReturns(
                methodNode,
                () ->
                        call(
                                "dev/clarity/bridge/WorldBridge",
                                "soundPlayed",
                                "(Ljava/lang/Object;)V",
                                load(1)));
        atHead(
                methodNode,
                call(
                        "dev/clarity/bridge/WorldBridge",
                        "soundPlay",
                        "(Ljava/lang/Object;)V",
                        load(1)));
        return write(classNode, classLoader);
    }

    private byte[] transformSoundChannel(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);
        atHead(
                findMethod(classNode, "setSelfPosition", "(Lnet/minecraft/world/phys/Vec3;)V"),
                call(
                        "dev/clarity/bridge/WorldBridge",
                        "soundPosition",
                        "(Ljava/lang/Object;Ljava/lang/Object;)V",
                        load(0),
                        load(1)));
        atHead(
                findMethod(classNode, "setRelative", "(Z)V"),
                call(
                        "dev/clarity/bridge/WorldBridge",
                        "soundRelative",
                        "(Ljava/lang/Object;Z)V",
                        load(0),
                        new VarInsnNode(21, 1)));
        atHead(
                findMethod(classNode, "linearAttenuation", "(F)V"),
                call(
                        "dev/clarity/bridge/WorldBridge",
                        "soundAttenuation",
                        "(Ljava/lang/Object;Z)V",
                        load(0),
                        new InsnNode(4)));
        atHead(
                findMethod(classNode, "disableAttenuation", "()V"),
                call(
                        "dev/clarity/bridge/WorldBridge",
                        "soundAttenuation",
                        "(Ljava/lang/Object;Z)V",
                        load(0),
                        new InsnNode(3)));
        atHead(
                findMethod(classNode, "play", "()V"),
                call(
                        "dev/clarity/bridge/WorldBridge",
                        "soundStart",
                        "(Ljava/lang/Object;)V",
                        load(0)));
        atHead(
                findMethod(classNode, "updateStream", "()V"),
                call(
                        "dev/clarity/bridge/WorldBridge",
                        "soundTick",
                        "(Ljava/lang/Object;)V",
                        load(0)));
        atHead(
                findMethod(classNode, "destroy", "()V"),
                call(
                        "dev/clarity/bridge/WorldBridge",
                        "soundDestroy",
                        "(Ljava/lang/Object;)V",
                        load(0)));
        return write(classNode, classLoader);
    }

    private byte[] transformSoundLibrary(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);
        atReturns(
                findMethod(classNode, "init"),
                () -> call("dev/clarity/bridge/WorldBridge", "soundLibraryOpened", "()V"));
        atHead(
                findMethod(classNode, "cleanup", "()V"),
                call("dev/clarity/bridge/WorldBridge", "soundLibraryClosing", "()V"));
        return write(classNode, classLoader);
    }

    private byte[] transformGlState(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);
        atHead(
                findMethod(classNode, "glShaderSource", "(ILjava/lang/String;)V"),
                replaceArg(
                        2,
                        "java/lang/String",
                        call(
                                "dev/clarity/bridge/WorldBridge",
                                "shaderSource",
                                "(Ljava/lang/String;)Ljava/lang/String;",
                                load(2))));
        return write(classNode, classLoader);
    }

    private byte[] transformLocalPlayer(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);
        MethodNode methodNode = findMethod(classNode, "tick", "()V");
        if (methodNode != null) {
            insertHeadCall(
                    methodNode, "dev/clarity/bridge/LocalPlayerBridge", "onTickHead", "()V");
        }

        MethodNode methodNode1 = findMethod(classNode, "sendChanges", "()V");
        if (methodNode1 != null) {
            for (AbstractInsnNode abstractInsnNode : findReturns(methodNode1)) {
                methodNode1.instructions.insertBefore(
                        abstractInsnNode,
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/LocalPlayerBridge",
                                "onTickReturn",
                                "()V",
                                false));
            }
        }

        MethodNode methodNode2 = findMethod(classNode, "sendPosition", "()V");
        if (methodNode2 != null) {
            insertHeadCall(
                    methodNode2,
                    "dev/clarity/bridge/LocalPlayerBridge",
                    "onSendPositionHead",
                    "()V");

            for (AbstractInsnNode abstractInsnNode1 : findReturns(methodNode2)) {
                methodNode2.instructions.insertBefore(
                        abstractInsnNode1,
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/LocalPlayerBridge",
                                "onSendPositionReturn",
                                "()V",
                                false));
            }
        }

        label42:
        for (MethodNode methodNode3 : (List<MethodNode>) classNode.methods) {
            if (methodNode3.name.equals("closeContainer")) {
                for (AbstractInsnNode abstractInsnNode2 = methodNode3.instructions.getFirst();
                        abstractInsnNode2 != null;
                        abstractInsnNode2 = abstractInsnNode2.getNext()) {
                    if (abstractInsnNode2 instanceof MethodInsnNode methodInsnNode
                            && methodInsnNode.name.equals("send")
                            && methodInsnNode.owner.contains("ClientPacketListener")) {
                        InsnList insnList = new InsnList();
                        LabelNode labelNode = new LabelNode();
                        LabelNode labelNode1 = new LabelNode();
                        insnList.add(new VarInsnNode(25, 0));
                        insnList.add(
                                new MethodInsnNode(
                                        184,
                                        "dev/clarity/bridge/MiscBridge",
                                        "xcarryShouldCancel",
                                        "(Ljava/lang/Object;)Z",
                                        false));
                        insnList.add(new JumpInsnNode(153, labelNode));
                        insnList.add(new InsnNode(88));
                        insnList.add(new JumpInsnNode(167, labelNode1));
                        insnList.add(labelNode);
                        methodNode3.instructions.insertBefore(abstractInsnNode2, insnList);
                        InsnList insnList1 = new InsnList();
                        insnList1.add(labelNode1);
                        methodNode3.instructions.insert(abstractInsnNode2, insnList1);
                        break label42;
                    }
                }
                break;
            }
        }

        atHead(
                findMethod(classNode, "isSlowDueToUsingItem", "()Z"),
                cancelIf(
                        call("dev/clarity/bridge/LocalPlayerBridge", "noSlowFullSpeed", "()Z"),
                        3,
                        172));
        atHead(
                findMethod(classNode, "itemUseSpeedMultiplier", "()F"),
                cancelIf(
                        call("dev/clarity/bridge/LocalPlayerBridge", "noSlowFullSpeed", "()Z"),
                        12,
                        174));
        atHead(
                methodNode2,
                cancelIf(call("dev/clarity/bridge/FakeBaseBridge", "standStill", "()Z"), 177));
        return write(classNode, classLoader);
    }

    private byte[] transformKeyboardInput(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);
        MethodNode methodNode = findMethod(classNode, "tick");
        if (methodNode != null) {
            insertHeadCall(
                    methodNode, "dev/clarity/bridge/KeyboardInputBridge", "onTickHead", "()V");

            for (AbstractInsnNode abstractInsnNode : findReturns(methodNode)) {
                InsnList insnList = new InsnList();
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/KeyboardInputBridge",
                                "onTickReturn",
                                "()V",
                                false));
                methodNode.instructions.insertBefore(abstractInsnNode, insnList);
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformMinecraft(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("startAttack")) {
                InsnList insnList = new InsnList();
                LabelNode labelNode = new LabelNode();
                insnList.add(new VarInsnNode(25, 0));
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/MinecraftBridge",
                                "onStartAttack",
                                "(Lnet/minecraft/client/Minecraft;)Z",
                                false));
                insnList.add(new JumpInsnNode(153, labelNode));
                insnList.add(new InsnNode(3));
                insnList.add(new InsnNode(172));
                insnList.add(labelNode);
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);
                break;
            }
        }

        for (MethodNode methodNode2 : (List<MethodNode>) classNode.methods) {
            boolean bl = methodNode2.name.equals("tick") && methodNode2.desc.equals("()V");
            if (bl || methodNode2.name.equals("runTick") && methodNode2.desc.equals("(Z)V")) {
                LabelNode labelNode4 = new LabelNode();
                LabelNode labelNode1 = new LabelNode();
                LabelNode labelNode2 = new LabelNode();
                LabelNode labelNode3 = new LabelNode();

                for (AbstractInsnNode abstractInsnNode : findReturns(methodNode2)) {
                    methodNode2.instructions.set(
                            abstractInsnNode, new JumpInsnNode(167, labelNode3));
                }

                methodNode2.instructions.insert(labelNode4);
                methodNode2.instructions.add(labelNode1);
                methodNode2.instructions.add(labelNode2);
                methodNode2.instructions.add(new VarInsnNode(25, 0));
                methodNode2.instructions.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/MinecraftBridge",
                                bl ? "guardTick" : "guardFrame",
                                "(Ljava/lang/Throwable;Lnet/minecraft/client/Minecraft;)V",
                                false));
                methodNode2.instructions.add(labelNode3);
                if (!bl) {
                    methodNode2.instructions.add(new VarInsnNode(25, 0));
                    methodNode2.instructions.add(
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/MinecraftBridge",
                                    "afterFrame",
                                    "(Lnet/minecraft/client/Minecraft;)V",
                                    false));
                }

                methodNode2.instructions.add(new InsnNode(177));
                methodNode2.tryCatchBlocks.add(
                        new TryCatchBlockNode(
                                labelNode4, labelNode1, labelNode2, "java/lang/Throwable"));
            }
        }

        MethodNode methodNode1 = findMethod(classNode, "getFps");
        if (methodNode1 != null) {
            for (AbstractInsnNode abstractInsnNode1 : findReturns(methodNode1)) {
                methodNode1.instructions.insertBefore(
                        abstractInsnNode1,
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/MinecraftBridge",
                                "fakeFps",
                                "(I)I",
                                false));
            }
        }

        for (MethodNode methodNode3 : (List<MethodNode>) classNode.methods) {
            if (methodNode3.name.equals("handleKeybinds")) {
                InsnList insnList1 = new InsnList();
                insnList1.add(new VarInsnNode(25, 0));
                insnList1.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/MinecraftBridge",
                                "onHandleKeybinds",
                                "(Lnet/minecraft/client/Minecraft;)V",
                                false));
                methodNode3.instructions.insertBefore(
                        methodNode3.instructions.getFirst(), insnList1);

                for (AbstractInsnNode abstractInsnNode3 : methodNode3.instructions.toArray()) {
                    if (abstractInsnNode3 instanceof MethodInsnNode methodInsnNode
                            && methodInsnNode.getOpcode() == 182
                            && methodInsnNode.owner.equals(
                                    "net/minecraft/world/entity/player/Inventory")
                            && methodInsnNode.name.equals("setSelectedSlot")
                            && methodInsnNode.desc.equals("(I)V")) {
                        methodNode3.instructions.set(
                                abstractInsnNode3,
                                new MethodInsnNode(
                                        184,
                                        "dev/clarity/bridge/MiscBridge",
                                        "lungeSetSlot",
                                        "(Ljava/lang/Object;I)V",
                                        false));
                    }
                }
                break;
            }
        }

        for (MethodNode methodNode4 : (List<MethodNode>) classNode.methods) {
            if (methodNode4.name.equals("getResourceManager")) {
                for (AbstractInsnNode abstractInsnNode2 : findReturns(methodNode4)) {
                    if (abstractInsnNode2.getOpcode() == 176) {
                        InsnList insnList2 = new InsnList();
                        insnList2.add(
                                new MethodInsnNode(
                                        184,
                                        "dev/clarity/bridge/MiscBridge",
                                        "wrapResourceManager",
                                        "(Ljava/lang/Object;)Ljava/lang/Object;",
                                        false));
                        insnList2.add(
                                new TypeInsnNode(
                                        192,
                                        "net/minecraft/server/packs/resources/ResourceManager"));
                        methodNode4.instructions.insertBefore(abstractInsnNode2, insnList2);
                    }
                }
                break;
            }
        }

        atHead(
                findMethod(classNode, "startUseItem", "()V"),
                cancelIf(call("dev/clarity/bridge/MinecraftBridge", "suppressUse", "()Z"), 177));
        return write(classNode, classLoader);
    }

    private byte[] transformEntity(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("spawnSprintParticle") && methodNode.desc.equals("()V")) {
                InsnList insnList = new InsnList();
                LabelNode labelNode = new LabelNode();
                insnList.add(new VarInsnNode(25, 0));
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/EntityBridge",
                                "hideSprintParticle",
                                "(Ljava/lang/Object;)Z",
                                false));
                insnList.add(new JumpInsnNode(153, labelNode));
                insnList.add(new InsnNode(177));
                insnList.add(labelNode);
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);
                break;
            }
        }

        for (MethodNode methodNode1 : (List<MethodNode>) classNode.methods) {
            if (methodNode1.name.equals("push") && methodNode1.desc.equals("(DDD)V")) {
                InsnList insnList1 = new InsnList();
                LabelNode labelNode1 = new LabelNode();
                insnList1.add(new VarInsnNode(25, 0));
                insnList1.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/EntityBridge",
                                "onPush",
                                "(Lnet/minecraft/world/entity/Entity;)Z",
                                false));
                insnList1.add(new JumpInsnNode(153, labelNode1));
                insnList1.add(new InsnNode(177));
                insnList1.add(labelNode1);
                methodNode1.instructions.insertBefore(
                        methodNode1.instructions.getFirst(), insnList1);
                break;
            }
        }

        for (MethodNode methodNode2 : (List<MethodNode>) classNode.methods) {
            if (methodNode2.name.equals("getViewVector")) {
                InsnList insnList2 = new InsnList();
                LabelNode labelNode2 = new LabelNode();
                insnList2.add(new VarInsnNode(25, 0));
                insnList2.add(new VarInsnNode(23, 1));
                insnList2.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/EntityBridge",
                                "getViewVectorOverride",
                                "(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/world/phys/Vec3;",
                                false));
                insnList2.add(new InsnNode(89));
                insnList2.add(new JumpInsnNode(198, labelNode2));
                insnList2.add(new InsnNode(176));
                insnList2.add(labelNode2);
                insnList2.add(new InsnNode(87));
                methodNode2.instructions.insertBefore(
                        methodNode2.instructions.getFirst(), insnList2);
                break;
            }
        }

        for (MethodNode methodNode3 : (List<MethodNode>) classNode.methods) {
            if (methodNode3.name.equals("getHeadLookAngle")) {
                InsnList insnList3 = new InsnList();
                LabelNode labelNode3 = new LabelNode();
                insnList3.add(new VarInsnNode(25, 0));
                insnList3.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/EntityBridge",
                                "getHeadLookAngleOverride",
                                "(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/world/phys/Vec3;",
                                false));
                insnList3.add(new InsnNode(89));
                insnList3.add(new JumpInsnNode(198, labelNode3));
                insnList3.add(new InsnNode(176));
                insnList3.add(labelNode3);
                insnList3.add(new InsnNode(87));
                methodNode3.instructions.insertBefore(
                        methodNode3.instructions.getFirst(), insnList3);
                break;
            }
        }

        for (MethodNode methodNode4 : (List<MethodNode>) classNode.methods) {
            if (methodNode4.name.equals("getEyeHeight") && methodNode4.desc.equals("()F")) {
                InsnList insnList4 = new InsnList();
                LabelNode labelNode4 = new LabelNode();
                insnList4.add(new VarInsnNode(25, 0));
                insnList4.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/EntityBridge",
                                "getEyeHeightOverride",
                                "(Lnet/minecraft/world/entity/Entity;)F",
                                false));
                insnList4.add(new InsnNode(89));
                insnList4.add(new LdcInsnNode(0.0F));
                insnList4.add(new InsnNode(150));
                insnList4.add(new JumpInsnNode(155, labelNode4));
                insnList4.add(new InsnNode(174));
                insnList4.add(labelNode4);
                insnList4.add(new InsnNode(87));
                methodNode4.instructions.insertBefore(
                        methodNode4.instructions.getFirst(), insnList4);
                break;
            }
        }

        redirectCall(
                classNode,
                "moveRelative",
                "getYRot",
                "()F",
                "dev/clarity/bridge/EntityBridge",
                "redirectMovementYaw",
                "(Lnet/minecraft/world/entity/Entity;)F");
        return write(classNode, classLoader);
    }

    private byte[] transformPlayer(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            boolean bl =
                    methodNode.name.equals("blockInteractionRange")
                            && methodNode.desc.equals("()D");
            boolean bl1 =
                    methodNode.name.equals("entityInteractionRange")
                            && methodNode.desc.equals("()D");
            if (bl || bl1) {
                InsnList insnList = new InsnList();
                LabelNode labelNode = new LabelNode();
                insnList.add(new VarInsnNode(25, 0));
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/PlayerBridge",
                                bl ? "blockReach" : "entityReach",
                                "(Lnet/minecraft/world/entity/player/Player;)D",
                                false));
                insnList.add(new InsnNode(92));
                insnList.add(new InsnNode(14));
                insnList.add(new InsnNode(152));
                insnList.add(new JumpInsnNode(158, labelNode));
                insnList.add(new InsnNode(175));
                insnList.add(labelNode);
                insnList.add(new InsnNode(88));
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);
            }
        }

        redirectCall(
                classNode,
                "travel",
                "getLookAngle",
                "()Lnet/minecraft/world/phys/Vec3;",
                "dev/clarity/bridge/PlayerBridge",
                "redirectSwimmingLookVector",
                "(Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/world/phys/Vec3;");
        return write(classNode, classLoader);
    }

    private byte[] transformLivingEntity(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);
        atHead(
                findMethod(
                        classNode,
                        "drop",
                        "(Lnet/minecraft/world/item/ItemStack;ZLnet/minecraft/util/Prediction;)Lnet/minecraft/world/entity/item/ItemEntity;"),
                call(
                        "dev/clarity/bridge/FakeBaseBridge",
                        "throwLocally",
                        "(Ljava/lang/Object;Ljava/lang/Object;)V",
                        load(0),
                        load(1)));

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("makePoofParticles") && methodNode.desc.equals("()V")) {
                InsnList insnList = new InsnList();
                LabelNode labelNode = new LabelNode();
                insnList.add(new VarInsnNode(25, 0));
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/EntityBridge",
                                "noPoof",
                                "(Ljava/lang/Object;)Z",
                                false));
                insnList.add(new JumpInsnNode(153, labelNode));
                insnList.add(new InsnNode(177));
                insnList.add(labelNode);
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);
                break;
            }
        }

        for (MethodNode methodNode1 : (List<MethodNode>) classNode.methods) {
            if (methodNode1.name.equals("jumpFromGround")) {
                for (AbstractInsnNode abstractInsnNode : methodNode1.instructions.toArray()) {
                    if (abstractInsnNode instanceof MethodInsnNode methodInsnNode
                            && methodInsnNode.getOpcode() == 182
                            && methodInsnNode.name.equals("addDeltaMovement")
                            && methodInsnNode.desc.equals("(Lnet/minecraft/world/phys/Vec3;)V")) {
                        InsnList insnList1 = new InsnList();
                        insnList1.add(new VarInsnNode(25, 0));
                        insnList1.add(
                                new MethodInsnNode(
                                        184,
                                        "dev/clarity/bridge/MiscBridge",
                                        "jumpVec",
                                        "(Ljava/lang/Object;Ljava/lang/Object;)Lnet/minecraft/world/phys/Vec3;",
                                        false));
                        methodNode1.instructions.insertBefore(abstractInsnNode, insnList1);
                    }
                }
                break;
            }
        }

        for (MethodNode methodNode2 : (List<MethodNode>) classNode.methods) {
            if (methodNode2.name.equals("swing") && methodNode2.desc.contains("InteractionHand")) {
                InsnList insnList2 = new InsnList();
                LabelNode labelNode1 = new LabelNode();
                insnList2.add(new VarInsnNode(25, 0));
                insnList2.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/LivingEntityBridge",
                                "shouldCancelSwing",
                                "(Lnet/minecraft/world/entity/LivingEntity;)Z",
                                false));
                insnList2.add(new JumpInsnNode(153, labelNode1));
                insnList2.add(new InsnNode(3));
                insnList2.add(new InsnNode(172));
                insnList2.add(labelNode1);
                methodNode2.instructions.insertBefore(
                        methodNode2.instructions.getFirst(), insnList2);
                break;
            }
        }

        for (MethodNode methodNode3 : (List<MethodNode>) classNode.methods) {
            if (methodNode3.name.equals("travel")) {
                InsnList insnList3 = new InsnList();
                insnList3.add(new VarInsnNode(25, 0));
                insnList3.add(new VarInsnNode(25, 1));
                insnList3.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/LivingEntityBridge",
                                "noSlowTravel",
                                "(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;",
                                false));
                insnList3.add(new VarInsnNode(58, 1));
                methodNode3.instructions.insertBefore(
                        methodNode3.instructions.getFirst(), insnList3);
                InsnList insnList6 = new InsnList();
                insnList6.add(new VarInsnNode(25, 0));
                insnList6.add(new VarInsnNode(25, 1));
                insnList6.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/LivingEntityBridge",
                                "onTravelHead",
                                "(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/phys/Vec3;)Z",
                                false));
                LabelNode labelNode4 = new LabelNode();
                insnList6.add(new JumpInsnNode(153, labelNode4));
                insnList6.add(new InsnNode(177));
                insnList6.add(labelNode4);
                methodNode3.instructions.insertBefore(
                        methodNode3.instructions.getFirst(), insnList6);

                for (AbstractInsnNode abstractInsnNode1 : findReturns(methodNode3)) {
                    InsnList insnList7 = new InsnList();
                    insnList7.add(new VarInsnNode(25, 0));
                    insnList7.add(
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/LivingEntityBridge",
                                    "onTravelReturn",
                                    "(Lnet/minecraft/world/entity/LivingEntity;)V",
                                    false));
                    methodNode3.instructions.insertBefore(abstractInsnNode1, insnList7);
                }
                break;
            }
        }

        for (MethodNode methodNode4 : (List<MethodNode>) classNode.methods) {
            if (methodNode4.name.equals("causeFallDamage")) {
                InsnList insnList4 = new InsnList();
                LabelNode labelNode2 = new LabelNode();
                insnList4.add(new VarInsnNode(25, 0));
                insnList4.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/LivingEntityBridge",
                                "shouldCancelFallDamage",
                                "(Lnet/minecraft/world/entity/LivingEntity;)Z",
                                false));
                insnList4.add(new JumpInsnNode(153, labelNode2));
                insnList4.add(new InsnNode(3));
                insnList4.add(new InsnNode(172));
                insnList4.add(labelNode2);
                methodNode4.instructions.insertBefore(
                        methodNode4.instructions.getFirst(), insnList4);
                break;
            }
        }

        for (MethodNode methodNode5 : (List<MethodNode>) classNode.methods) {
            if (methodNode5.name.equals("getModifiedSwingDuration")) {
                InsnList insnList5 = new InsnList();
                LabelNode labelNode3 = new LabelNode();
                insnList5.add(new VarInsnNode(25, 0));
                insnList5.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/LivingEntityBridge",
                                "getSwingDurationOverride",
                                "(Lnet/minecraft/world/entity/LivingEntity;)I",
                                false));
                insnList5.add(new InsnNode(89));
                insnList5.add(new JumpInsnNode(155, labelNode3));
                insnList5.add(new InsnNode(172));
                insnList5.add(labelNode3);
                insnList5.add(new InsnNode(87));
                methodNode5.instructions.insertBefore(
                        methodNode5.instructions.getFirst(), insnList5);
                break;
            }
        }

        redirectCall(
                classNode,
                "updateFallFlyingMovement",
                "getXRot",
                "()F",
                "dev/clarity/bridge/LivingEntityBridge",
                "redirectElytraPitch",
                "(Lnet/minecraft/world/entity/LivingEntity;)F");
        redirectCall(
                classNode,
                "updateFallFlyingMovement",
                "getLookAngle",
                "()Lnet/minecraft/world/phys/Vec3;",
                "dev/clarity/bridge/LivingEntityBridge",
                "redirectElytraLookVector",
                "(Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/phys/Vec3;");
        return write(classNode, classLoader);
    }

    private byte[] transformMultiPlayerGameMode(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("attack")
                    && methodNode.desc.equals(
                            "(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;)V")) {
                InsnList insnList = new InsnList();
                LabelNode labelNode = new LabelNode();
                insnList.add(new VarInsnNode(25, 1));
                insnList.add(new VarInsnNode(25, 2));
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/MultiPlayerGameModeBridge",
                                "attackHead",
                                "(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;)Z",
                                false));
                insnList.add(new JumpInsnNode(153, labelNode));
                insnList.add(new InsnNode(177));
                insnList.add(labelNode);
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);
                break;
            }
        }

        for (MethodNode methodNode1 : (List<MethodNode>) classNode.methods) {
            if (methodNode1.name.equals("useItem")) {
                int i = methodNode1.maxLocals++;
                InsnList insnList2 = new InsnList();
                insnList2.add(new VarInsnNode(25, 1));
                insnList2.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/MultiPlayerGameModeBridge",
                                "useItemHead",
                                "(Lnet/minecraft/world/entity/player/Player;)[F",
                                false));
                insnList2.add(new VarInsnNode(58, i));
                methodNode1.instructions.insertBefore(
                        methodNode1.instructions.getFirst(), insnList2);

                for (AbstractInsnNode abstractInsnNode : findReturns(methodNode1)) {
                    InsnList insnList1 = new InsnList();
                    insnList1.add(new VarInsnNode(25, 1));
                    insnList1.add(new VarInsnNode(25, i));
                    insnList1.add(
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/MultiPlayerGameModeBridge",
                                    "useItemReturn",
                                    "(Lnet/minecraft/world/entity/player/Player;[F)V",
                                    false));
                    methodNode1.instructions.insertBefore(abstractInsnNode, insnList1);
                }
                break;
            }
        }

        String string1 = "net/minecraft/world/InteractionResult";
        String string2 =
                "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;";
        MethodNode methodNode2 =
                findMethod(
                        classNode,
                        "useItem",
                        "(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;");
        atReturns(
                methodNode2,
                () ->
                        call(
                                "dev/clarity/bridge/MultiPlayerGameModeBridge",
                                "noSlowAfterUse",
                                "(Ljava/lang/Object;)V",
                                load(2)));
        atHead(
                methodNode2,
                replaceIf(
                        call(
                                "dev/clarity/bridge/MultiPlayerGameModeBridge",
                                "noSlowBlocksUse",
                                "()Ljava/lang/Object;"),
                        string1));
        atHead(
                findMethod(
                        classNode,
                        "startPrediction",
                        "(Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/client/multiplayer/prediction/PredictiveAction;)V"),
                cancelIf(
                        call(
                                "dev/clarity/bridge/FakeBaseBridge",
                                "localAction",
                                "(Ljava/lang/Object;)Z",
                                load(2)),
                        177));
        atHead(
                findMethod(
                        classNode,
                        "useItemOn",
                        "(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;"),
                replaceIf(
                        call(
                                "dev/clarity/bridge/FakeBaseBridge",
                                "use",
                                string2,
                                load(1),
                                load(2),
                                load(3)),
                        string1));
        atHead(
                findMethod(
                        classNode,
                        "interact",
                        "(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/EntityHitResult;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;"),
                replaceIf(
                        call(
                                "dev/clarity/bridge/FakeBaseBridge",
                                "interact",
                                string2,
                                load(1),
                                load(2),
                                load(4)),
                        string1));
        MethodNode methodNode3 =
                findMethod(classNode, "dropItem", "(Lnet/minecraft/client/player/LocalPlayer;Z)V");
        atReturns(
                methodNode3,
                () ->
                        call(
                                "dev/clarity/bridge/FakeBaseBridge",
                                "afterDrop",
                                "(Ljava/lang/Object;)V",
                                load(1)));
        atHead(
                methodNode3,
                call(
                        "dev/clarity/bridge/FakeBaseBridge",
                        "beforeDrop",
                        "(Ljava/lang/Object;Z)V",
                        load(1),
                        new VarInsnNode(21, 2)));
        MethodNode methodNode4 =
                findMethod(classNode, "destroyBlock", "(Lnet/minecraft/core/BlockPos;)Z");
        atReturns(
                methodNode4,
                () ->
                        call(
                                "dev/clarity/bridge/FakeBaseBridge",
                                "afterBreak",
                                "(ZLjava/lang/Object;)V",
                                new InsnNode(89),
                                load(1)));
        atHead(
                methodNode4,
                call(
                        "dev/clarity/bridge/FakeBaseBridge",
                        "beforeBreak",
                        "(Ljava/lang/Object;)V",
                        load(1)));

        for (String string : new String[] {"startDestroyBlock", "continueDestroyBlock"}) {
            atHead(
                    findMethod(
                            classNode,
                            string,
                            "(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z"),
                    cancelIf(
                            call(
                                    "dev/clarity/bridge/FakeBaseBridge",
                                    "blocksDigging",
                                    "(Ljava/lang/Object;)Z",
                                    load(1)),
                            3,
                            172));
        }

        return write(classNode, classLoader);
    }

    private byte[] transformGameRenderer(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);
        boolean bl = false;

        label159:
        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("render3dHud")) {
                for (AbstractInsnNode abstractInsnNode = methodNode.instructions.getFirst();
                        abstractInsnNode != null;
                        abstractInsnNode = abstractInsnNode.getNext()) {
                    if (abstractInsnNode instanceof MethodInsnNode methodInsnNode
                            && methodInsnNode.name.equals("renderItemInHand")
                            && methodInsnNode.owner.equals(classNode.name)
                            && methodInsnNode.desc.equals(
                                    "(Lnet/minecraft/client/renderer/state/level/CameraRenderState;Lnet/minecraft/client/renderer/state/level/PlayerRenderState;Lcom/mojang/renderpearl/api/textures/GpuTextureView;)V")) {
                        bl = true;
                        methodNode.instructions.insertBefore(
                                abstractInsnNode,
                                new MethodInsnNode(
                                        184,
                                        "dev/clarity/bridge/GameRendererBridge",
                                        "beforeRenderHand",
                                        "()V",
                                        false));
                        methodNode.instructions.insert(
                                abstractInsnNode,
                                new MethodInsnNode(
                                        184,
                                        "dev/clarity/bridge/GameRendererBridge",
                                        "afterRenderHand",
                                        "()V",
                                        false));
                        break label159;
                    }
                }
                break;
            }
        }

        for (MethodNode methodNode1 : (List<MethodNode>) classNode.methods) {
            if (methodNode1.name.equals("renderLevel") && methodNode1.desc.equals("()V")) {
                insertHeadCall(
                        methodNode1,
                        "dev/clarity/bridge/GameRendererBridge",
                        "onRenderLevelHead",
                        "()V");

                for (AbstractInsnNode abstractInsnNode2 : findReturns(methodNode1)) {
                    InsnList insnList = new InsnList();
                    insnList.add(
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/GameRendererBridge",
                                    "captureClickGuiScene",
                                    "()V",
                                    false));
                    methodNode1.instructions.insertBefore(abstractInsnNode2, insnList);
                }
                break;
            }
        }

        for (MethodNode methodNode2 : (List<MethodNode>) classNode.methods) {
            if (methodNode2.name.equals("render") && methodNode2.desc.equals("()V")) {
                insertHeadCall(
                        methodNode2,
                        "dev/clarity/bridge/GameRendererBridge",
                        "onRenderHead",
                        "()V");

                for (AbstractInsnNode abstractInsnNode1 : methodNode2.instructions.toArray()) {
                    if (abstractInsnNode1 instanceof MethodInsnNode methodInsnNode1
                            && methodInsnNode1.owner.equals(
                                    "net/minecraft/client/renderer/fog/FogRenderer")
                            && methodInsnNode1.name.equals("endFrame")) {
                        methodNode2.instructions.insertBefore(
                                abstractInsnNode1,
                                call(
                                        "dev/clarity/bridge/GameRendererBridge",
                                        "gothicArms",
                                        "()V"));
                        break;
                    }
                }

                for (AbstractInsnNode abstractInsnNode3 : findReturns(methodNode2)) {
                    InsnList insnList2 = new InsnList();
                    insnList2.add(
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/GameRendererBridge",
                                    "onRenderTail",
                                    "()V",
                                    false));
                    methodNode2.instructions.insertBefore(abstractInsnNode3, insnList2);
                }
                break;
            }
        }

        for (MethodNode methodNode3 : (List<MethodNode>) classNode.methods) {
            if (methodNode3.name.equals("bobHurt")) {
                insertCancellableHead(
                        methodNode3,
                        "dev/clarity/bridge/GameRendererBridge",
                        "shouldCancelBobHurt",
                        "()Z");
                break;
            }
        }

        for (MethodNode methodNode4 : (List<MethodNode>) classNode.methods) {
            if (methodNode4.name.equals("bobView")) {
                insertCancellableHead(
                        methodNode4,
                        "dev/clarity/bridge/GameRendererBridge",
                        "shouldCancelBobView",
                        "()Z");
                break;
            }
        }

        for (MethodNode methodNode5 : (List<MethodNode>) classNode.methods) {
            if (methodNode5.name.equals("renderItemInHand")
                    && methodNode5.desc.equals(
                            "(Lnet/minecraft/client/renderer/state/level/CameraRenderState;Lnet/minecraft/client/renderer/state/level/PlayerRenderState;Lcom/mojang/renderpearl/api/textures/GpuTextureView;)V")) {
                InsnList insnList1 = new InsnList();
                LabelNode labelNode = new LabelNode();
                if (!bl) {
                    insnList1.add(
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/GameRendererBridge",
                                    "beforeRenderHand",
                                    "()V",
                                    false));
                }

                insnList1.add(new VarInsnNode(25, 1));
                insnList1.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/GameRendererBridge",
                                "renderItemInHandHead",
                                "(Ljava/lang/Object;)Z",
                                false));
                insnList1.add(new JumpInsnNode(153, labelNode));
                if (!bl) {
                    insnList1.add(
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/GameRendererBridge",
                                    "afterRenderHand",
                                    "()V",
                                    false));
                }

                insnList1.add(new InsnNode(177));
                insnList1.add(labelNode);
                ArrayList<AbstractInsnNode> arrayList = new ArrayList<>(findReturns(methodNode5));
                methodNode5.instructions.insertBefore(
                        methodNode5.instructions.getFirst(), insnList1);

                for (AbstractInsnNode abstractInsnNode4 : arrayList) {
                    if (!bl) {
                        methodNode5.instructions.insertBefore(
                                abstractInsnNode4,
                                new MethodInsnNode(
                                        184,
                                        "dev/clarity/bridge/GameRendererBridge",
                                        "afterRenderHand",
                                        "()V",
                                        false));
                    }
                }
                break;
            }
        }

        atHead(
                findMethod(classNode, "extract", "(Lnet/minecraft/client/DeltaTracker;Z)V"),
                call("dev/clarity/bridge/InventoryBridge", "nextFrame", "()V"));
        return write(classNode, classLoader);
    }

    private byte[] transformLevel(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (String string : new String[] {"getOverworldClockTime", "getDefaultClockTime"}) {
            for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
                if (methodNode.name.equals(string) && methodNode.desc.endsWith("J")) {
                    for (AbstractInsnNode abstractInsnNode : findReturns(methodNode)) {
                        InsnList insnList = new InsnList();
                        insnList.add(new VarInsnNode(25, 0));
                        insnList.add(
                                new TypeInsnNode(
                                        193, "net/minecraft/client/multiplayer/ClientLevel"));
                        insnList.add(
                                new MethodInsnNode(
                                        184,
                                        "dev/clarity/bridge/ClientLevelAmbienceBridge",
                                        "overrideClockTime",
                                        "(JZ)J",
                                        false));
                        methodNode.instructions.insertBefore(abstractInsnNode, insnList);
                    }
                    break;
                }
            }
        }

        for (String string1 : new String[] {"getRainLevel", "getThunderLevel"}) {
            String string2 =
                    string1.equals("getRainLevel") ? "overrideRainLevel" : "overrideThunderLevel";

            for (MethodNode methodNode1 : (List<MethodNode>) classNode.methods) {
                if (methodNode1.name.equals(string1) && methodNode1.desc.contains("F")) {
                    for (AbstractInsnNode abstractInsnNode1 : findReturns(methodNode1)) {
                        if (abstractInsnNode1.getOpcode() == 174) {
                            InsnList insnList1 = new InsnList();
                            insnList1.add(new VarInsnNode(25, 0));
                            insnList1.add(
                                    new TypeInsnNode(
                                            193, "net/minecraft/client/multiplayer/ClientLevel"));
                            insnList1.add(
                                    new MethodInsnNode(
                                            184,
                                            "dev/clarity/bridge/ClientLevelAmbienceBridge",
                                            string2,
                                            "(FZ)F",
                                            false));
                            methodNode1.instructions.insertBefore(abstractInsnNode1, insnList1);
                        }
                    }
                    break;
                }
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformClientLevel(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("tickWeatherEffects")) {
                insertCancellableHead(
                        methodNode,
                        "dev/clarity/bridge/WeatherBridge",
                        "shouldHideVanillaRain",
                        "()Z");
                break;
            }
        }

        for (MethodNode methodNode2 : (List<MethodNode>) classNode.methods) {
            if (methodNode2.name.equals("trackExplosionEffects")) {
                InsnList insnList = new InsnList();
                LabelNode labelNode = new LabelNode();
                insnList.add(new VarInsnNode(25, 1));
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/MiscBridge",
                                "shouldCancelExplosionParticles",
                                "(Ljava/lang/Object;)Z",
                                false));
                insnList.add(new JumpInsnNode(153, labelNode));
                insnList.add(new InsnNode(177));
                insnList.add(labelNode);
                methodNode2.instructions.insertBefore(
                        methodNode2.instructions.getFirst(), insnList);
                break;
            }
        }

        for (MethodNode methodNode3 : (List<MethodNode>) classNode.methods) {
            if (methodNode3.name.equals("explode")
                    && methodNode3.desc.contains("ExplosionInteraction")) {
                InsnList insnList1 = new InsnList();
                LabelNode labelNode1 = new LabelNode();
                insnList1.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/MiscBridge",
                                "shouldCancelAllExplosionParticles",
                                "()Z",
                                false));
                insnList1.add(new JumpInsnNode(153, labelNode1));
                insnList1.add(new InsnNode(177));
                insnList1.add(labelNode1);
                methodNode3.instructions.insertBefore(
                        methodNode3.instructions.getFirst(), insnList1);
                break;
            }
        }

        atHead(
                findMethod(
                        classNode,
                        "setServerVerifiedBlockState",
                        "(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)V"),
                cancelIf(
                        call(
                                "dev/clarity/bridge/FakeBaseBridge",
                                "serverChanged",
                                "(Ljava/lang/Object;Ljava/lang/Object;)Z",
                                load(1),
                                load(2)),
                        177));
        MethodNode methodNode1 =
                findMethod(
                        classNode,
                        "setBlock",
                        "(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z");
        atReturns(
                methodNode1,
                () ->
                        call(
                                "dev/clarity/bridge/FakeBaseBridge",
                                "localChanged",
                                "(Ljava/lang/Object;Ljava/lang/Object;)V",
                                load(0),
                                load(1)));
        atHead(
                methodNode1,
                call(
                        "dev/clarity/bridge/FakeBaseBridge",
                        "localChange",
                        "(Ljava/lang/Object;Ljava/lang/Object;)V",
                        load(0),
                        load(1)));
        return write(classNode, classLoader);
    }

    private byte[] transformFogRenderer(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("setupFog")) {
                for (AbstractInsnNode abstractInsnNode : findReturns(methodNode)) {
                    if (abstractInsnNode.getOpcode() == 176) {
                        InsnList insnList = new InsnList();
                        insnList.add(new InsnNode(89));
                        insnList.add(
                                new MethodInsnNode(
                                        184,
                                        "dev/clarity/bridge/FogAmbienceBridge",
                                        "onSetupFogReturn",
                                        "(Ljava/lang/Object;)V",
                                        false));
                        methodNode.instructions.insertBefore(abstractInsnNode, insnList);
                    }
                }
                break;
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformLightmapExtractor(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("extract")) {
                for (AbstractInsnNode abstractInsnNode : findReturns(methodNode)) {
                    InsnList insnList = new InsnList();
                    insnList.add(new VarInsnNode(25, 1));
                    insnList.add(
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/LightmapAmbienceBridge",
                                    "onExtractTail",
                                    "(Ljava/lang/Object;)V",
                                    false));
                    methodNode.instructions.insertBefore(abstractInsnNode, insnList);
                }
                break;
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformAvatarRenderer(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("extractRenderState")) {
                for (AbstractInsnNode abstractInsnNode : findReturns(methodNode)) {
                    InsnList insnList = new InsnList();
                    insnList.add(new VarInsnNode(25, 1));
                    insnList.add(new VarInsnNode(25, 2));
                    insnList.add(new VarInsnNode(23, 3));
                    insnList.add(
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/AvatarRendererBridge",
                                    "onExtractRenderStateTail",
                                    "(Ljava/lang/Object;Ljava/lang/Object;F)V",
                                    false));
                    methodNode.instructions.insertBefore(abstractInsnNode, insnList);
                }
                break;
            }
        }

        atHead(
                findMethod(
                        classNode,
                        "setupRotations",
                        "(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V"),
                call(
                        "dev/clarity/bridge/BoatBridge",
                        "tilt",
                        "(Ljava/lang/Object;Ljava/lang/Object;)V",
                        load(1),
                        load(2)));
        return write(classNode, classLoader);
    }

    private byte[] transformSkyRenderer(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);
        String[][] strings =
                new String[][] {
                    {
                        "renderSkyDisc",
                        "dev/clarity/render/sky/SkyShaderRenderer",
                        "tryRender",
                        "(Z)Z",
                        "0"
                    },
                    {
                        "renderEndSky",
                        "dev/clarity/render/sky/SkyShaderRenderer",
                        "tryRender",
                        "(Z)Z",
                        "1"
                    },
                    {
                        "renderSkyOccluder",
                        "dev/clarity/render/sky/SkyShaderRenderer",
                        "isActiveThisFrame",
                        "()Z",
                        null
                    },
                    {
                        "renderSunriseAndSunset",
                        "dev/clarity/render/sky/SkyShaderRenderer",
                        "isActiveThisFrame",
                        "()Z",
                        null
                    },
                    {
                        "renderStars",
                        "dev/clarity/render/sky/SkyShaderRenderer",
                        "isActiveThisFrame",
                        "()Z",
                        null
                    },
                    {
                        "renderEndFlash",
                        "dev/clarity/render/sky/SkyShaderRenderer",
                        "isActiveThisFrame",
                        "()Z",
                        null
                    }
                };

        for (String[] strings1 : strings) {
            for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
                if (methodNode.name.equals(strings1[0])) {
                    InsnList insnList = new InsnList();
                    LabelNode labelNode = new LabelNode();
                    if (strings1[4] != null) {
                        insnList.add(new InsnNode(strings1[4].equals("1") ? 4 : 3));
                    }

                    insnList.add(
                            new MethodInsnNode(184, strings1[1], strings1[2], strings1[3], false));
                    insnList.add(new JumpInsnNode(153, labelNode));
                    insnList.add(new InsnNode(177));
                    insnList.add(labelNode);
                    methodNode.instructions.insertBefore(
                            methodNode.instructions.getFirst(), insnList);
                    break;
                }
            }
        }

        for (MethodNode methodNode1 : (List<MethodNode>) classNode.methods) {
            if (methodNode1.name.equals("renderSunMoonAndStars")) {
                InsnList insnList1 = new InsnList();
                LabelNode labelNode1 = new LabelNode();
                insnList1.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/render/sky/SkyShaderRenderer",
                                "isActiveThisFrame",
                                "()Z",
                                false));
                insnList1.add(new JumpInsnNode(153, labelNode1));
                insnList1.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/modules/visual/SkyShaders",
                                "keepSunMoon",
                                "()Z",
                                false));
                insnList1.add(new JumpInsnNode(154, labelNode1));
                insnList1.add(new InsnNode(177));
                insnList1.add(labelNode1);
                methodNode1.instructions.insertBefore(
                        methodNode1.instructions.getFirst(), insnList1);
                break;
            }
        }

        for (MethodNode methodNode2 : (List<MethodNode>) classNode.methods) {
            if (methodNode2.name.equals("extractRenderState")) {
                for (AbstractInsnNode abstractInsnNode : findReturns(methodNode2)) {
                    InsnList insnList2 = new InsnList();
                    insnList2.add(new VarInsnNode(25, 1));
                    insnList2.add(new VarInsnNode(23, 2));
                    insnList2.add(new VarInsnNode(25, 3));
                    insnList2.add(new VarInsnNode(25, 4));
                    insnList2.add(
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/SkyAmbienceBridge",
                                    "onExtractSkyTail",
                                    "(Ljava/lang/Object;FLjava/lang/Object;Ljava/lang/Object;)V",
                                    false));
                    methodNode2.instructions.insertBefore(abstractInsnNode, insnList2);
                }
                break;
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformGui(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("setScreen")) {
                InsnList insnList = new InsnList();
                LabelNode labelNode = new LabelNode();
                insnList.add(new VarInsnNode(25, 0));
                insnList.add(
                        new FieldInsnNode(
                                180,
                                classNode.name,
                                "minecraft",
                                "Lnet/minecraft/client/Minecraft;"));
                insnList.add(new VarInsnNode(25, 1));
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/GameplayBridge",
                                "antiGuiCloseSetScreen",
                                "(Lnet/minecraft/client/Minecraft;Lnet/minecraft/client/gui/screens/Screen;)Z",
                                false));
                insnList.add(new JumpInsnNode(153, labelNode));
                insnList.add(new InsnNode(177));
                insnList.add(labelNode);
                InsnList insnList1 = new InsnList();
                insnList1.add(new VarInsnNode(25, 1));
                insnList1.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/MinecraftBridge",
                                "redirectScreen",
                                "(Lnet/minecraft/client/gui/screens/Screen;)Lnet/minecraft/client/gui/screens/Screen;",
                                false));
                insnList1.add(new VarInsnNode(58, 1));
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList1);
                atHead(
                        methodNode,
                        call(
                                "dev/clarity/bridge/InventoryBridge",
                                "closing",
                                "(Ljava/lang/Object;)V",
                                load(1)));
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);

                for (AbstractInsnNode abstractInsnNode : findReturns(methodNode)) {
                    InsnList insnList2 = new InsnList();
                    insnList2.add(new VarInsnNode(25, 0));
                    insnList2.add(
                            new FieldInsnNode(
                                    180,
                                    classNode.name,
                                    "minecraft",
                                    "Lnet/minecraft/client/Minecraft;"));
                    insnList2.add(new VarInsnNode(25, 1));
                    insnList2.add(
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/MinecraftBridge",
                                    "onSetScreenReturn",
                                    "(Lnet/minecraft/client/Minecraft;Lnet/minecraft/client/gui/screens/Screen;)V",
                                    false));
                    methodNode.instructions.insertBefore(abstractInsnNode, insnList2);
                }
                break;
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformHud(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("displayScoreboardSidebar")) {
                AbstractInsnNode[] abstractInsnNodes =
                        findReturns(methodNode).toArray(new AbstractInsnNode[0]);
                if (abstractInsnNodes.length > 0) {
                    InsnList insnList = new InsnList();
                    insnList.add(new VarInsnNode(25, 1));
                    insnList.add(
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/ChatBridge",
                                    "scoreboardAfterVanilla",
                                    "(Ljava/lang/Object;)V",
                                    false));
                    methodNode.instructions.insertBefore(
                            abstractInsnNodes[abstractInsnNodes.length - 1], insnList);
                }

                InsnList insnList1 = new InsnList();
                LabelNode labelNode = new LabelNode();
                insnList1.add(new VarInsnNode(25, 1));
                insnList1.add(new VarInsnNode(25, 2));
                insnList1.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/ChatBridge",
                                "customScoreboard",
                                "(Ljava/lang/Object;Ljava/lang/Object;)Z",
                                false));
                insnList1.add(new JumpInsnNode(153, labelNode));
                insnList1.add(new InsnNode(177));
                insnList1.add(labelNode);
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList1);
                break;
            }
        }

        for (MethodNode methodNode2 : (List<MethodNode>) classNode.methods) {
            if (methodNode2.name.equals("extractCrosshair")) {
                AbstractInsnNode[] abstractInsnNodes1 =
                        findReturns(methodNode2).toArray(new AbstractInsnNode[0]);
                if (abstractInsnNodes1.length > 0) {
                    InsnList insnList2 = new InsnList();
                    insnList2.add(new VarInsnNode(25, 1));
                    insnList2.add(
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/GuiBridge",
                                    "crosshairOverVanilla",
                                    "(Ljava/lang/Object;)V",
                                    false));
                    methodNode2.instructions.insertBefore(
                            abstractInsnNodes1[abstractInsnNodes1.length - 1], insnList2);
                }

                InsnList insnList3 = new InsnList();
                LabelNode labelNode1 = new LabelNode();
                insnList3.add(new VarInsnNode(25, 1));
                insnList3.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/GuiBridge",
                                "onExtractCrosshair",
                                "(Ljava/lang/Object;)Z",
                                false));
                insnList3.add(new JumpInsnNode(153, labelNode1));
                insnList3.add(new InsnNode(177));
                insnList3.add(labelNode1);
                methodNode2.instructions.insertBefore(
                        methodNode2.instructions.getFirst(), insnList3);
                break;
            }
        }

        String[][] strings =
                new String[][] {
                    {"extractConfusionOverlay", "shouldCancelNausea"},
                    {"extractPortalOverlay", "shouldCancelPortal"},
                    {"extractSpyglassOverlay", "shouldCancelSpyglass"},
                    {"extractScoreboardSidebar", "shouldCancelScoreboard"},
                    {"extractVignette", "shouldCancelVignette"}
                };

        for (String[] strings1 : strings) {
            for (MethodNode methodNode1 : (List<MethodNode>) classNode.methods) {
                if (methodNode1.name.equals(strings1[0])) {
                    insertCancellableHead(
                            methodNode1, "dev/clarity/bridge/GuiBridge", strings1[1], "()Z");
                    break;
                }
            }
        }

        for (MethodNode methodNode3 : (List<MethodNode>) classNode.methods) {
            if (methodNode3.name.equals("extractRenderState")) {
                for (AbstractInsnNode abstractInsnNode : findReturns(methodNode3)) {
                    InsnList insnList4 = new InsnList();
                    insnList4.add(new VarInsnNode(25, 1));
                    insnList4.add(
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/GuiBridge",
                                    "onArrayListOverlay",
                                    "(Ljava/lang/Object;)V",
                                    false));
                    methodNode3.instructions.insertBefore(abstractInsnNode, insnList4);
                }
                break;
            }
        }

        atHead(
                findMethod(
                        classNode,
                        "extractSlot",
                        "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IILnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;I)V"),
                replaceArg(
                        5,
                        "net/minecraft/world/item/ItemStack",
                        call(
                                "dev/clarity/bridge/InventoryBridge",
                                "shownHud",
                                "(Ljava/lang/Object;I)Ljava/lang/Object;",
                                load(5),
                                new VarInsnNode(21, 6))));
        atTail(
                findMethod(
                        classNode,
                        "extractItemHotbar",
                        "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"),
                call(
                        "dev/clarity/bridge/InventoryBridge",
                        "drawHud",
                        "(Ljava/lang/Object;)V",
                        load(1)));
        return write(classNode, classLoader);
    }

    private byte[] transformCamera(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("calculateFov") && methodNode.desc.equals("(F)F")) {
                wrapFloatReturn(methodNode, "dev/clarity/bridge/CameraBridge", "zoomFov");
            }
        }

        for (MethodNode methodNode1 : (List<MethodNode>) classNode.methods) {
            if (containsCall(methodNode1, "alignWithEntity", "setRotation")) {
                for (AbstractInsnNode abstractInsnNode : methodNode1.instructions.toArray()) {
                    if (abstractInsnNode instanceof MethodInsnNode methodInsnNode
                            && methodInsnNode.name.equals("setRotation")
                            && methodInsnNode.desc.equals("(FF)V")) {
                        methodNode1.instructions.set(
                                abstractInsnNode,
                                new MethodInsnNode(
                                        184,
                                        "dev/clarity/bridge/CameraBridge",
                                        "freelookSetRotation",
                                        "(Lnet/minecraft/client/Camera;FF)V",
                                        false));
                    }
                }
            }
        }

        for (MethodNode methodNode2 : (List<MethodNode>) classNode.methods) {
            if (methodNode2.name.equals("extractRenderState")) {
                for (AbstractInsnNode abstractInsnNode3 : findReturns(methodNode2)) {
                    InsnList insnList1 = new InsnList();
                    insnList1.add(new VarInsnNode(25, 1));
                    insnList1.add(
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/CameraBridge",
                                    "onExtractRenderStateTail",
                                    "(Ljava/lang/Object;)V",
                                    false));
                    methodNode2.instructions.insertBefore(abstractInsnNode3, insnList1);
                }
                break;
            }
        }

        for (MethodNode methodNode3 : (List<MethodNode>) classNode.methods) {
            if (methodNode3.name.equals("update") && methodNode3.desc.contains("DeltaTracker")) {
                for (AbstractInsnNode abstractInsnNode1 = methodNode3.instructions.getFirst();
                        abstractInsnNode1 != null;
                        abstractInsnNode1 = abstractInsnNode1.getNext()) {
                    if (abstractInsnNode1 instanceof MethodInsnNode methodInsnNode1
                            && methodInsnNode1.name.equals("alignWithEntity")) {
                        InsnList insnList2 = new InsnList();
                        insnList2.add(new VarInsnNode(25, 0));
                        insnList2.add(
                                new MethodInsnNode(
                                        184,
                                        "dev/clarity/bridge/CameraBridge",
                                        "onAfterAlignWithEntity",
                                        "(Ljava/lang/Object;)V",
                                        false));
                        methodNode3.instructions.insert(abstractInsnNode1, insnList2);
                        break;
                    }
                }

                for (AbstractInsnNode abstractInsnNode4 : findReturns(methodNode3)) {
                    InsnList insnList3 = new InsnList();
                    insnList3.add(new VarInsnNode(25, 0));
                    insnList3.add(new VarInsnNode(25, 1));
                    insnList3.add(
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/CameraBridge",
                                    "onUpdateReturn",
                                    "(Ljava/lang/Object;Ljava/lang/Object;)V",
                                    false));
                    methodNode3.instructions.insertBefore(abstractInsnNode4, insnList3);
                }
                break;
            }
        }

        label92:
        for (MethodNode methodNode4 : (List<MethodNode>) classNode.methods) {
            if (methodNode4.name.equals("alignWithEntity")) {
                for (AbstractInsnNode abstractInsnNode2 = methodNode4.instructions.getFirst();
                        abstractInsnNode2 != null;
                        abstractInsnNode2 = abstractInsnNode2.getNext()) {
                    if (abstractInsnNode2 instanceof MethodInsnNode methodInsnNode2
                            && methodInsnNode2.name.equals("getMaxZoom")) {
                        InsnList insnList4 = new InsnList();
                        insnList4.add(new VarInsnNode(25, 0));
                        insnList4.add(
                                new MethodInsnNode(
                                        184,
                                        "dev/clarity/bridge/CameraBridge",
                                        "onBeforeGetMaxZoom",
                                        "(Ljava/lang/Object;)V",
                                        false));
                        methodNode4.instructions.insertBefore(abstractInsnNode2, insnList4);
                        InsnList insnList5 = new InsnList();
                        LabelNode labelNode1 = new LabelNode();
                        insnList5.add(new VarInsnNode(25, 0));
                        insnList5.add(
                                new MethodInsnNode(
                                        184,
                                        "dev/clarity/bridge/CameraBridge",
                                        "cameraTweaks",
                                        "(Ljava/lang/Object;)Z",
                                        false));
                        insnList5.add(new JumpInsnNode(153, labelNode1));
                        insnList5.add(new InsnNode(177));
                        insnList5.add(labelNode1);
                        methodNode4.instructions.insertBefore(abstractInsnNode2, insnList5);
                        break label92;
                    }
                }
                break;
            }
        }

        for (MethodNode methodNode5 : (List<MethodNode>) classNode.methods) {
            if (methodNode5.name.equals("position") && methodNode5.desc.endsWith("Vec3;")) {
                InsnList insnList = new InsnList();
                LabelNode labelNode = new LabelNode();
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/CameraBridge",
                                "getFreecamPosition",
                                "()Lnet/minecraft/world/phys/Vec3;",
                                false));
                insnList.add(new InsnNode(89));
                insnList.add(new JumpInsnNode(198, labelNode));
                insnList.add(new InsnNode(176));
                insnList.add(labelNode);
                insnList.add(new InsnNode(87));
                methodNode5.instructions.insertBefore(
                        methodNode5.instructions.getFirst(), insnList);
                break;
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformLevelRenderer(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("render")
                    && methodNode.desc.contains("GraphicsResourceAllocator")) {
                InsnList insnList = new InsnList();
                insnList.add(new VarInsnNode(25, 3));
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/LevelRendererBridge",
                                "onSkyBeginFrame",
                                "(Ljava/lang/Object;)V",
                                false));
                insnList.add(new VarInsnNode(21, 2));
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/LevelRendererBridge",
                                "blockOutlineRender",
                                "(Z)Z",
                                false));
                insnList.add(new VarInsnNode(54, 2));
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);
                break;
            }
        }

        for (MethodNode methodNode1 : (List<MethodNode>) classNode.methods) {
            if (methodNode1.name.equals("blitEntityOutline")) {
                InsnList insnList2 = new InsnList();
                LabelNode labelNode = new LabelNode();
                insnList2.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/render/esp/ShaderEspRenderer",
                                "onDoEntityOutline",
                                "()Z",
                                false));
                insnList2.add(new JumpInsnNode(153, labelNode));
                insnList2.add(new InsnNode(177));
                insnList2.add(labelNode);
                methodNode1.instructions.insertBefore(
                        methodNode1.instructions.getFirst(), insnList2);
                break;
            }
        }

        for (MethodNode methodNode2 : (List<MethodNode>) classNode.methods) {
            if (methodNode2.name.equals("render")
                    && methodNode2.desc.contains("GraphicsResourceAllocator")) {
                for (AbstractInsnNode abstractInsnNode : findReturns(methodNode2)) {
                    InsnList insnList1 = new InsnList();
                    insnList1.add(new VarInsnNode(25, 3));
                    insnList1.add(
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/LevelRendererBridge",
                                    "onRenderLevelReturn",
                                    "(Ljava/lang/Object;)V",
                                    false));
                    methodNode2.instructions.insertBefore(abstractInsnNode, insnList1);
                }
                break;
            }
        }

        for (MethodNode methodNode3 : (List<MethodNode>) classNode.methods) {
            if (methodNode3.name.equals("executeOutline")) {
                for (AbstractInsnNode abstractInsnNode1 : findReturns(methodNode3)) {
                    InsnList insnList3 = new InsnList();
                    insnList3.add(
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/LevelRendererBridge",
                                    "onMainPassTail",
                                    "()V",
                                    false));
                    methodNode3.instructions.insertBefore(abstractInsnNode1, insnList3);
                }
                break;
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformLevelExtractor(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("extractVisibleEntities")) {
                for (AbstractInsnNode abstractInsnNode : findReturns(methodNode)) {
                    InsnList insnList = new InsnList();
                    insnList.add(new VarInsnNode(25, 4));
                    insnList.add(new VarInsnNode(25, 3));
                    insnList.add(new InsnNode(3));
                    insnList.add(
                            new MethodInsnNode(
                                    185,
                                    "net/minecraft/client/DeltaTracker",
                                    "getGameTimeDeltaPartialTick",
                                    "(Z)F",
                                    true));
                    insnList.add(
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/LevelRendererBridge",
                                    "onExtractVisibleEntitiesTail",
                                    "(Ljava/lang/Object;F)V",
                                    false));
                    methodNode.instructions.insertBefore(abstractInsnNode, insnList);
                }
                break;
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformScreenEffectRenderer(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("submitFire")) {
                InsnList insnList = new InsnList();
                LabelNode labelNode = new LabelNode();
                insnList.add(new VarInsnNode(25, 0));
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/ScreenEffectRendererBridge",
                                "fireHead",
                                "(Ljava/lang/Object;)Z",
                                false));
                insnList.add(new JumpInsnNode(153, labelNode));
                insnList.add(new InsnNode(177));
                insnList.add(labelNode);
                ArrayList<AbstractInsnNode> arrayList = new ArrayList<>(findReturns(methodNode));
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);

                for (AbstractInsnNode abstractInsnNode : arrayList) {
                    InsnList insnList1 = new InsnList();
                    insnList1.add(new VarInsnNode(25, 0));
                    insnList1.add(
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/ScreenEffectRendererBridge",
                                    "fireReturn",
                                    "(Ljava/lang/Object;)V",
                                    false));
                    methodNode.instructions.insertBefore(abstractInsnNode, insnList1);
                }
                break;
            }
        }

        for (MethodNode methodNode1 : (List<MethodNode>) classNode.methods) {
            if (methodNode1.name.equals("renderItemActivationAnimation")) {
                insertCancellableHead(
                        methodNode1,
                        "dev/clarity/bridge/ScreenEffectRendererBridge",
                        "shouldCancelTotemAnimation",
                        "()Z");
                break;
            }
        }

        for (MethodNode methodNode2 : (List<MethodNode>) classNode.methods) {
            for (AbstractInsnNode abstractInsnNode1 : methodNode2.instructions.toArray()) {
                if (abstractInsnNode1 instanceof MethodInsnNode methodInsnNode
                        && methodInsnNode.getOpcode() == 182
                        && methodInsnNode.owner.equals(
                                "net/minecraft/client/renderer/item/ItemStackRenderState")
                        && methodInsnNode.name.equals("submit")
                        && methodInsnNode.desc.equals(
                                "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V")) {
                    methodNode2.instructions.set(
                            abstractInsnNode1,
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/ScreenEffectRendererBridge",
                                    "totemDollPop",
                                    "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;III)V",
                                    false));
                }
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformEntityRenderer(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("extractRenderState")) {
                for (AbstractInsnNode abstractInsnNode : findReturns(methodNode)) {
                    InsnList insnList = new InsnList();
                    insnList.add(new VarInsnNode(25, 1));
                    insnList.add(new VarInsnNode(25, 2));
                    insnList.add(new VarInsnNode(23, 3));
                    insnList.add(
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/EntityRendererBridge",
                                    "onExtractRenderStateTail",
                                    "(Ljava/lang/Object;Ljava/lang/Object;F)V",
                                    false));
                    methodNode.instructions.insertBefore(abstractInsnNode, insnList);
                }
                break;
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformEntityRenderDispatcher(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("shouldRender")) {
                InsnList insnList = new InsnList();
                LabelNode labelNode = new LabelNode();
                insnList.add(new VarInsnNode(25, 1));
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/EntityRendererBridge",
                                "shouldHideCorpse",
                                "(Ljava/lang/Object;)Z",
                                false));
                insnList.add(new JumpInsnNode(153, labelNode));
                insnList.add(new InsnNode(3));
                insnList.add(new InsnNode(172));
                insnList.add(labelNode);
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);
                break;
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformLivingEntityRenderer(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("extractRenderState") && methodNode.desc.contains("F)V")) {
                for (AbstractInsnNode abstractInsnNode : findReturns(methodNode)) {
                    InsnList insnList = new InsnList();
                    insnList.add(new VarInsnNode(25, 1));
                    insnList.add(new VarInsnNode(25, 2));
                    insnList.add(new VarInsnNode(23, 3));
                    insnList.add(
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/LivingEntityRendererBridge",
                                    "onExtractRenderStateTail",
                                    "(Ljava/lang/Object;Ljava/lang/Object;F)V",
                                    false));
                    methodNode.instructions.insertBefore(abstractInsnNode, insnList);
                }
            }
        }

        for (MethodNode methodNode1 : (List<MethodNode>) classNode.methods) {
            if (methodNode1.name.equals("getRenderType")) {
                InsnList insnList1 = new InsnList();
                LabelNode labelNode = new LabelNode();
                insnList1.add(new VarInsnNode(25, 0));
                insnList1.add(new VarInsnNode(25, 1));
                insnList1.add(new VarInsnNode(21, 2));
                insnList1.add(new VarInsnNode(21, 3));
                insnList1.add(new VarInsnNode(21, 4));
                insnList1.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/LivingEntityRendererBridge",
                                "overrideRenderType",
                                "(Ljava/lang/Object;Ljava/lang/Object;ZZZ)Ljava/lang/Object;",
                                false));
                LabelNode labelNode2 = new LabelNode();
                insnList1.add(new InsnNode(89));
                insnList1.add(
                        new FieldInsnNode(
                                178,
                                "dev/clarity/bridge/LivingEntityRendererBridge",
                                "RENDERTYPE_HIDE",
                                "Ljava/lang/Object;"));
                insnList1.add(new JumpInsnNode(165, labelNode2));
                insnList1.add(new InsnNode(89));
                insnList1.add(new JumpInsnNode(198, labelNode));
                insnList1.add(
                        new TypeInsnNode(
                                192, "net/minecraft/client/renderer/rendertype/RenderType"));
                insnList1.add(new InsnNode(176));
                insnList1.add(labelNode2);
                insnList1.add(new InsnNode(87));
                insnList1.add(new InsnNode(1));
                insnList1.add(new InsnNode(176));
                insnList1.add(labelNode);
                insnList1.add(new InsnNode(87));
                methodNode1.instructions.insertBefore(
                        methodNode1.instructions.getFirst(), insnList1);
                break;
            }
        }

        for (MethodNode methodNode2 : (List<MethodNode>) classNode.methods) {
            if (methodNode2.name.equals("getModelTint")) {
                InsnList insnList2 = new InsnList();
                LabelNode labelNode1 = new LabelNode();
                insnList2.add(new VarInsnNode(25, 1));
                insnList2.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/LivingEntityRendererBridge",
                                "overrideModelTint",
                                "(Ljava/lang/Object;)I",
                                false));
                insnList2.add(new InsnNode(89));
                insnList2.add(new LdcInsnNode(Integer.MIN_VALUE));
                insnList2.add(new JumpInsnNode(159, labelNode1));
                insnList2.add(new InsnNode(172));
                insnList2.add(labelNode1);
                insnList2.add(new InsnNode(87));
                methodNode2.instructions.insertBefore(
                        methodNode2.instructions.getFirst(), insnList2);
                break;
            }
        }

        for (MethodNode methodNode3 : (List<MethodNode>) classNode.methods) {
            if (methodNode3.name.equals("submit")) {
                InsnList insnList3 = new InsnList();
                insnList3.add(new VarInsnNode(25, 0));
                insnList3.add(new VarInsnNode(25, 3));
                insnList3.add(new VarInsnNode(25, 1));
                insnList3.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/LivingEntityRendererBridge",
                                "wrapCollector",
                                "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;",
                                false));
                insnList3.add(
                        new TypeInsnNode(192, "net/minecraft/client/renderer/SubmitNodeCollector"));
                insnList3.add(new VarInsnNode(58, 3));
                methodNode3.instructions.insertBefore(
                        methodNode3.instructions.getFirst(), insnList3);
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformClientCommonPacketListener(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("send")
                    && methodNode.desc.startsWith("(Lnet/minecraft/network/protocol/Packet;")) {
                InsnList insnList = new InsnList();
                LabelNode labelNode = new LabelNode();
                insnList.add(new VarInsnNode(25, 1));
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/PacketListenerBridge",
                                "onPacketSend",
                                "(Lnet/minecraft/network/protocol/Packet;)Z",
                                false));
                insnList.add(new JumpInsnNode(153, labelNode));
                insnList.add(new InsnNode(177));
                insnList.add(labelNode);
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);

                for (AbstractInsnNode abstractInsnNode = methodNode.instructions.getFirst();
                        abstractInsnNode != null;
                        abstractInsnNode = abstractInsnNode.getNext()) {
                    if (abstractInsnNode instanceof MethodInsnNode methodInsnNode
                            && methodInsnNode.owner.equals("net/minecraft/network/Connection")
                            && methodInsnNode.name.equals("send")) {
                        InsnList insnList1 = new InsnList();
                        insnList1.add(
                                new MethodInsnNode(
                                        184,
                                        "dev/clarity/bridge/PacketListenerBridge",
                                        "antiHungerModify",
                                        "(Lnet/minecraft/network/protocol/Packet;)Lnet/minecraft/network/protocol/Packet;",
                                        false));
                        methodNode.instructions.insertBefore(abstractInsnNode, insnList1);
                        return write(classNode, classLoader);
                    }
                }
                break;
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformClientBrandRetriever(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("getClientModName")) {
                for (AbstractInsnNode abstractInsnNode : findReturns(methodNode)) {
                    if (abstractInsnNode.getOpcode() == 176) {
                        InsnList insnList = new InsnList();
                        insnList.add(
                                new MethodInsnNode(
                                        184,
                                        "dev/clarity/bridge/MiscBridge",
                                        "getClientBrand",
                                        "(Ljava/lang/String;)Ljava/lang/String;",
                                        false));
                        methodNode.instructions.insertBefore(abstractInsnNode, insnList);
                    }
                }
                break;
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformCompiledSectionMesh(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("facesCanSeeEachother")) {
                InsnList insnList = new InsnList();
                LabelNode labelNode = new LabelNode();
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/MiscBridge",
                                "shouldBypassOcclusionCulling",
                                "()Z",
                                false));
                insnList.add(new JumpInsnNode(153, labelNode));
                insnList.add(new InsnNode(4));
                insnList.add(new InsnNode(172));
                insnList.add(labelNode);
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);
                break;
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformChatLineVisitor(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("accept")
                    && methodNode.desc.equals(
                            "(Lnet/minecraft/client/multiplayer/chat/GuiMessage$Line;IF)V")) {
                InsnList insnList = new InsnList();
                insnList.add(new VarInsnNode(25, 1));
                insnList.add(new VarInsnNode(23, 3));
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/ChatBridge",
                                "lineStart",
                                "(Ljava/lang/Object;F)V",
                                false));
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);

                for (AbstractInsnNode abstractInsnNode : findReturns(methodNode)) {
                    methodNode.instructions.insertBefore(
                            abstractInsnNode,
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/ChatBridge",
                                    "lineEnd",
                                    "()V",
                                    false));
                }
                break;
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformStringDecomposer(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("iterateFormatted")
                    && (methodNode.access & 8) != 0
                    && methodNode.desc.equals(
                            "(Ljava/lang/String;ILnet/minecraft/network/chat/Style;Lnet/minecraft/network/chat/Style;Lnet/minecraft/util/FormattedCharSink;)Z")) {
                InsnList insnList = new InsnList();
                insnList.add(new VarInsnNode(25, 0));
                insnList.add(new VarInsnNode(25, 4));
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/ChatBridge",
                                "nameProtectText",
                                "(Ljava/lang/String;Ljava/lang/Object;)Ljava/lang/String;",
                                false));
                insnList.add(new VarInsnNode(58, 0));
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);
                break;
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformHumanoidModel(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("setupAnim")
                    && methodNode.desc.equals(
                            "(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V")) {
                for (AbstractInsnNode abstractInsnNode : findReturns(methodNode)) {
                    InsnList insnList = new InsnList();
                    insnList.add(new VarInsnNode(25, 0));
                    insnList.add(new VarInsnNode(25, 1));
                    insnList.add(
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/MiscBridge",
                                    "moveAnimations",
                                    "(Ljava/lang/Object;Ljava/lang/Object;)V",
                                    false));
                    methodNode.instructions.insertBefore(abstractInsnNode, insnList);
                }
                break;
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformPowderSnowBlock(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("canEntityWalkOnPowderSnow")) {
                InsnList insnList = new InsnList();
                LabelNode labelNode = new LabelNode();
                insnList.add(new VarInsnNode(25, 0));
                insnList.add(new InsnNode(3));
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/MiscBridge",
                                "canWalkOnPowderSnow",
                                "(Ljava/lang/Object;Z)Z",
                                false));
                insnList.add(new JumpInsnNode(153, labelNode));
                insnList.add(new InsnNode(4));
                insnList.add(new InsnNode(172));
                insnList.add(labelNode);
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);
                break;
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformKeyboardHandler(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("charTyped")
                    && methodNode.desc.equals("(JLnet/minecraft/client/input/CharacterEvent;)V")) {
                InsnList insnList = new InsnList();
                LabelNode labelNode = new LabelNode();
                insnList.add(new VarInsnNode(25, 3));
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/KeyboardHandlerBridge",
                                "onCharTyped",
                                "(Lnet/minecraft/client/input/CharacterEvent;)Z",
                                false));
                insnList.add(new JumpInsnNode(153, labelNode));
                insnList.add(new InsnNode(177));
                insnList.add(labelNode);
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);
                break;
            }
        }

        for (MethodNode methodNode1 : (List<MethodNode>) classNode.methods) {
            if (methodNode1.name.equals("keyPress")) {
                InsnList insnList1 = new InsnList();
                LabelNode labelNode1 = new LabelNode();
                insnList1.add(new VarInsnNode(22, 1));
                insnList1.add(new VarInsnNode(21, 3));
                insnList1.add(new VarInsnNode(25, 4));
                insnList1.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/KeyboardHandlerBridge",
                                "onKeyPress",
                                "(JILnet/minecraft/client/input/KeyEvent;)Z",
                                false));
                insnList1.add(new JumpInsnNode(153, labelNode1));
                insnList1.add(new InsnNode(177));
                insnList1.add(labelNode1);
                methodNode1.instructions.insertBefore(
                        methodNode1.instructions.getFirst(), insnList1);
                break;
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformMouseHandler(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (containsCall(methodNode, "turnPlayer", "turn")) {
                for (AbstractInsnNode abstractInsnNode : methodNode.instructions.toArray()) {
                    if (abstractInsnNode instanceof MethodInsnNode methodInsnNode
                            && methodInsnNode.name.equals("turn")
                            && methodInsnNode.desc.equals("(DD)V")
                            && methodInsnNode.owner.equals(
                                    "net/minecraft/client/player/LocalPlayer")) {
                        methodNode.instructions.set(
                                abstractInsnNode,
                                new MethodInsnNode(
                                        184,
                                        "dev/clarity/bridge/MouseHandlerBridge",
                                        "turnPlayer",
                                        "(Lnet/minecraft/client/player/LocalPlayer;DD)V",
                                        false));
                    }
                }
            }
        }

        for (MethodNode methodNode1 : (List<MethodNode>) classNode.methods) {
            if (methodNode1.name.equals("onButton")) {
                InsnList insnList = new InsnList();
                LabelNode labelNode = new LabelNode();
                insnList.add(new VarInsnNode(22, 1));
                insnList.add(new VarInsnNode(25, 3));
                insnList.add(new VarInsnNode(21, 4));
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/MouseHandlerBridge",
                                "onMouseButton",
                                "(JLnet/minecraft/client/input/MouseButtonInfo;I)Z",
                                false));
                insnList.add(new JumpInsnNode(153, labelNode));
                insnList.add(new InsnNode(177));
                insnList.add(labelNode);
                methodNode1.instructions.insertBefore(
                        methodNode1.instructions.getFirst(), insnList);
                break;
            }
        }

        for (MethodNode methodNode2 : (List<MethodNode>) classNode.methods) {
            if (methodNode2.name.equals("onScroll")) {
                InsnList insnList1 = new InsnList();
                LabelNode labelNode1 = new LabelNode();
                insnList1.add(new VarInsnNode(22, 1));
                insnList1.add(new VarInsnNode(24, 3));
                insnList1.add(new VarInsnNode(24, 5));
                insnList1.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/MouseHandlerBridge",
                                "onScroll",
                                "(JDD)Z",
                                false));
                insnList1.add(new JumpInsnNode(153, labelNode1));
                insnList1.add(new InsnNode(177));
                insnList1.add(labelNode1);
                methodNode2.instructions.insertBefore(
                        methodNode2.instructions.getFirst(), insnList1);
                break;
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformPlayerInfo(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("getSkin")) {
                for (AbstractInsnNode abstractInsnNode : findReturns(methodNode)) {
                    if (abstractInsnNode.getOpcode() == 176) {
                        InsnList insnList = new InsnList();
                        insnList.add(new VarInsnNode(25, 0));
                        insnList.add(new InsnNode(95));
                        insnList.add(
                                new MethodInsnNode(
                                        184,
                                        "dev/clarity/bridge/MiscBridge",
                                        "overrideSkin",
                                        "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;",
                                        false));
                        insnList.add(
                                new TypeInsnNode(
                                        192, "net/minecraft/world/entity/player/PlayerSkin"));
                        methodNode.instructions.insertBefore(abstractInsnNode, insnList);
                    }
                }
                break;
            }
        }

        for (MethodNode methodNode1 : (List<MethodNode>) classNode.methods) {
            if (methodNode1.name.equals("getTabListDisplayName")) {
                for (AbstractInsnNode abstractInsnNode1 : findReturns(methodNode1)) {
                    if (abstractInsnNode1.getOpcode() == 176) {
                        InsnList insnList1 = new InsnList();
                        insnList1.add(new VarInsnNode(25, 0));
                        insnList1.add(new InsnNode(95));
                        insnList1.add(
                                new MethodInsnNode(
                                        184,
                                        "dev/clarity/bridge/MiscBridge",
                                        "nameProtectTabList",
                                        "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;",
                                        false));
                        insnList1.add(
                                new TypeInsnNode(192, "net/minecraft/network/chat/Component"));
                        insnList1.add(new VarInsnNode(25, 0));
                        insnList1.add(
                                new MethodInsnNode(
                                        184,
                                        "dev/clarity/bridge/ChatBridge",
                                        "friendTabList",
                                        "(Lnet/minecraft/network/chat/Component;Lnet/minecraft/client/multiplayer/PlayerInfo;)Lnet/minecraft/network/chat/Component;",
                                        false));
                        methodNode1.instructions.insertBefore(abstractInsnNode1, insnList1);
                    }
                }
                break;
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformChatComponent(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);
        String string = "net/minecraft/client/gui/components/ChatComponent";
        String string1 = "Ljava/util/List;";

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("addMessage")) {
                Type[] types = Type.getArgumentTypes(methodNode.desc);
                int i = -1;

                for (int j = 0; j < types.length; j++) {
                    if (types[j].getInternalName().equals("net/minecraft/network/chat/Component")) {
                        i = j;
                        break;
                    }
                }

                if (i >= 0) {
                    int l = argSlot(methodNode, i);
                    InsnList insnList = new InsnList();
                    insnList.add(new VarInsnNode(25, l));
                    insnList.add(new VarInsnNode(25, 0));
                    insnList.add(
                            new FieldInsnNode(
                                    180, classNode.name, "allMessages", "Ljava/util/List;"));
                    insnList.add(new VarInsnNode(25, 0));
                    insnList.add(
                            new FieldInsnNode(
                                    180, classNode.name, "trimmedMessages", "Ljava/util/List;"));
                    insnList.add(
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/ChatBridge",
                                    "onAdd",
                                    "(Lnet/minecraft/network/chat/Component;Ljava/util/List;Ljava/util/List;)Lnet/minecraft/network/chat/Component;",
                                    false));
                    insnList.add(new VarInsnNode(58, l));
                    methodNode.instructions.insertBefore(
                            methodNode.instructions.getFirst(), insnList);

                    for (AbstractInsnNode abstractInsnNode : findReturns(methodNode)) {
                        InsnList insnList1 = new InsnList();
                        insnList1.add(new VarInsnNode(25, 0));
                        insnList1.add(
                                new FieldInsnNode(
                                        180, classNode.name, "allMessages", "Ljava/util/List;"));
                        insnList1.add(
                                new MethodInsnNode(
                                        184,
                                        "dev/clarity/bridge/ChatBridge",
                                        "afterAdd",
                                        "(Ljava/util/List;)V",
                                        false));
                        methodNode.instructions.insertBefore(abstractInsnNode, insnList1);
                    }
                }
            }
        }

        for (MethodNode methodNode1 : (List<MethodNode>) classNode.methods) {
            if (methodNode1.name.equals("addMessageToQueue")
                    || methodNode1.name.equals("addMessageToDisplayQueue")) {
                for (AbstractInsnNode abstractInsnNode1 : methodNode1.instructions.toArray()) {
                    if (abstractInsnNode1.getOpcode() == 16
                            && ((IntInsnNode) abstractInsnNode1).operand == 100) {
                        methodNode1.instructions.insert(
                                abstractInsnNode1,
                                new MethodInsnNode(
                                        184,
                                        "dev/clarity/bridge/ChatBridge",
                                        "historyLimit",
                                        "(I)I",
                                        false));
                    }
                }
            }

            if (methodNode1.name.equals("extractRenderState")
                    && methodNode1.desc.startsWith(
                            "(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;")) {
                InsnList insnList2 = new InsnList();
                insnList2.add(new VarInsnNode(25, 1));
                insnList2.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/ChatBridge",
                                "decorate",
                                "(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;)Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;",
                                false));
                insnList2.add(new VarInsnNode(58, 1));
                methodNode1.instructions.insertBefore(
                        methodNode1.instructions.getFirst(), insnList2);
            }

            if (methodNode1.name.equals("extractRenderState")
                            && methodNode1.desc.startsWith(
                                    "(Lnet/minecraft/client/gui/GuiGraphicsExtractor;")
                    || methodNode1.name.equals("captureClickableText")) {
                insertCancellableHead(
                        methodNode1, "dev/clarity/bridge/ChatBridge", "hideVanillaChat", "()Z");
            }

            if (methodNode1.name.equals("lambda$extractRenderState$1")
                    && (methodNode1.access & 8) != 0) {
                Type[] types1 = Type.getArgumentTypes(methodNode1.desc);
                int k = -1;
                int m = -1;

                for (int n = 0; n < types1.length; n++) {
                    if (types1[n].getSort() == 10
                            && types1[n]
                                    .getInternalName()
                                    .equals(
                                            "net/minecraft/client/multiplayer/chat/GuiMessage$Line")) {
                        k = n;
                    }

                    if (types1[n].getSort() == 6) {
                        m = n;
                    }
                }

                if (k >= 0 && m >= 0) {
                    InsnList insnList4 = new InsnList();
                    insnList4.add(new VarInsnNode(25, argSlot(methodNode1, k)));
                    insnList4.add(new VarInsnNode(23, argSlot(methodNode1, m)));
                    insnList4.add(
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/ChatBridge",
                                    "lineStart",
                                    "(Ljava/lang/Object;F)V",
                                    false));
                    methodNode1.instructions.insertBefore(
                            methodNode1.instructions.getFirst(), insnList4);

                    for (AbstractInsnNode abstractInsnNode2 : findReturns(methodNode1)) {
                        methodNode1.instructions.insertBefore(
                                abstractInsnNode2,
                                new MethodInsnNode(
                                        184,
                                        "dev/clarity/bridge/ChatBridge",
                                        "lineEnd",
                                        "()V",
                                        false));
                    }
                }
            }
        }

        for (MethodNode methodNode2 : (List<MethodNode>) classNode.methods) {
            if (methodNode2.name.equals("addMessage")) {
                InsnList insnList3 = new InsnList();
                insnList3.add(new VarInsnNode(25, 1));
                insnList3.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/MiscBridge",
                                "nameProtectChat",
                                "(Ljava/lang/Object;)Ljava/lang/Object;",
                                false));
                insnList3.add(new TypeInsnNode(192, "net/minecraft/network/chat/Component"));
                insnList3.add(new VarInsnNode(58, 1));
                methodNode2.instructions.insertBefore(
                        methodNode2.instructions.getFirst(), insnList3);
                break;
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformChatScreen(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);
        MethodNode methodNode = null;
        MethodNode methodNode1 = null;

        for (MethodNode methodNode2 : (List<MethodNode>) classNode.methods) {
            if (methodNode2.name.equals("insertionClickMode") && methodNode2.desc.equals("()Z")) {
                methodNode = methodNode2;
            }

            if (methodNode2.name.equals("handleComponentClicked")
                    && methodNode2.desc.equals("(Lnet/minecraft/network/chat/Style;Z)Z")) {
                methodNode1 = methodNode2;
            }
        }

        if (methodNode != null && methodNode1 != null) {
            for (MethodNode methodNode3 : (List<MethodNode>) classNode.methods) {
                if (methodNode3.name.equals("mouseClicked")
                        && methodNode3.desc.equals(
                                "(Lnet/minecraft/client/input/MouseButtonEvent;Z)Z")) {
                    int i = methodNode3.maxLocals++;
                    InsnList insnList = new InsnList();
                    LabelNode labelNode = new LabelNode();
                    insnList.add(new VarInsnNode(25, 1));
                    insnList.add(
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/ChatBridge",
                                    "clickedStyle",
                                    "(Lnet/minecraft/client/input/MouseButtonEvent;)Lnet/minecraft/network/chat/Style;",
                                    false));
                    insnList.add(new VarInsnNode(58, i));
                    insnList.add(new VarInsnNode(25, i));
                    insnList.add(new JumpInsnNode(198, labelNode));
                    insnList.add(new VarInsnNode(25, 0));
                    insnList.add(new VarInsnNode(25, i));
                    insnList.add(new VarInsnNode(25, 0));
                    insnList.add(
                            new MethodInsnNode(
                                    182, classNode.name, "insertionClickMode", "()Z", false));
                    insnList.add(
                            new MethodInsnNode(
                                    182,
                                    classNode.name,
                                    "handleComponentClicked",
                                    "(Lnet/minecraft/network/chat/Style;Z)Z",
                                    false));
                    insnList.add(new JumpInsnNode(153, labelNode));
                    insnList.add(new InsnNode(4));
                    insnList.add(new InsnNode(172));
                    insnList.add(labelNode);
                    methodNode3.instructions.insertBefore(
                            methodNode3.instructions.getFirst(), insnList);
                    break;
                }
            }
        }

        for (MethodNode methodNode4 : (List<MethodNode>) classNode.methods) {
            if (methodNode4.name.equals("mouseClicked")
                    && methodNode4.desc.equals(
                            "(Lnet/minecraft/client/input/MouseButtonEvent;Z)Z")) {
                InsnList insnList1 = new InsnList();
                LabelNode labelNode1 = new LabelNode();
                insnList1.add(new VarInsnNode(25, 1));
                insnList1.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/ChatBridge",
                                "islandClicked",
                                "(Lnet/minecraft/client/input/MouseButtonEvent;)Z",
                                false));
                insnList1.add(new JumpInsnNode(153, labelNode1));
                insnList1.add(new InsnNode(4));
                insnList1.add(new InsnNode(172));
                insnList1.add(labelNode1);
                methodNode4.instructions.insertBefore(
                        methodNode4.instructions.getFirst(), insnList1);
                break;
            }
        }

        for (MethodNode methodNode5 : (List<MethodNode>) classNode.methods) {
            if (methodNode5.name.equals("handleChatInput")
                    && methodNode5.desc.equals("(Ljava/lang/String;Z)V")) {
                InsnList insnList2 = new InsnList();
                LabelNode labelNode2 = new LabelNode();
                insnList2.add(new VarInsnNode(25, 1));
                insnList2.add(new VarInsnNode(21, 2));
                insnList2.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/ChatBridge",
                                "interceptInput",
                                "(Ljava/lang/String;Z)Z",
                                false));
                insnList2.add(new JumpInsnNode(153, labelNode2));
                insnList2.add(new InsnNode(177));
                insnList2.add(labelNode2);
                methodNode5.instructions.insertBefore(
                        methodNode5.instructions.getFirst(), insnList2);
                break;
            }
        }

        for (MethodNode methodNode6 : (List<MethodNode>) classNode.methods) {
            if (methodNode6.name.equals("handleChatInput")) {
                InsnList insnList3 = new InsnList();
                insnList3.add(new VarInsnNode(25, 1));
                insnList3.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/MiscBridge",
                                "nameProtectChatInput",
                                "(Ljava/lang/String;)Ljava/lang/String;",
                                false));
                insnList3.add(new VarInsnNode(58, 1));
                methodNode6.instructions.insertBefore(
                        methodNode6.instructions.getFirst(), insnList3);
                break;
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformPlayerTabOverlay(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (String string : new String[] {"render", "renderTablistScore"}) {
            for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
                if (methodNode.name.equals(string)) {
                    break;
                }
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformFirstPersonHandsAndItemsRenderer(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("submitHandsWithItems")) {
                InsnList insnList = new InsnList();
                insnList.add(new VarInsnNode(25, 3));
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/ViewModelBridge",
                                "thrownDolls",
                                "(Ljava/lang/Object;)V",
                                false));
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);
                break;
            }
        }

        for (MethodNode methodNode1 : (List<MethodNode>) classNode.methods) {
            if (methodNode1.name.equals("submitArmWithItem")) {
                InsnList insnList3 = new InsnList();
                insnList3.add(new VarInsnNode(25, 5));
                insnList3.add(new VarInsnNode(23, 8));
                insnList3.add(new VarInsnNode(25, 9));
                insnList3.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/ViewModelBridge",
                                "onRenderArmWithItemHead",
                                "(Lnet/minecraft/world/InteractionHand;FLcom/mojang/blaze3d/vertex/PoseStack;)Z",
                                false));
                LabelNode labelNode = new LabelNode();
                insnList3.add(new JumpInsnNode(153, labelNode));
                insnList3.add(new InsnNode(177));
                insnList3.add(labelNode);
                methodNode1.instructions.insertBefore(
                        methodNode1.instructions.getFirst(), insnList3);

                for (AbstractInsnNode abstractInsnNode : findReturns(methodNode1)) {
                    InsnList insnList1 = new InsnList();
                    insnList1.add(new VarInsnNode(25, 9));
                    insnList1.add(
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/ViewModelBridge",
                                    "onRenderArmWithItemReturn",
                                    "(Lcom/mojang/blaze3d/vertex/PoseStack;)V",
                                    false));
                    methodNode1.instructions.insertBefore(abstractInsnNode, insnList1);
                }

                for (AbstractInsnNode abstractInsnNode1 : methodNode1.instructions.toArray()) {
                    if (abstractInsnNode1 instanceof MethodInsnNode methodInsnNode
                            && methodInsnNode.name.equals("submit")
                            && methodInsnNode.owner.equals(
                                    "net/minecraft/client/renderer/item/ItemStackRenderState")
                            && methodInsnNode.desc.equals(
                                    "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V")) {
                        InsnList insnList2 = new InsnList();
                        insnList2.add(new VarInsnNode(25, 5));
                        insnList2.add(new VarInsnNode(25, 7));
                        insnList2.add(new VarInsnNode(23, 6));
                        insnList2.add(new VarInsnNode(23, 8));
                        insnList2.add(
                                new MethodInsnNode(
                                        184,
                                        "dev/clarity/bridge/ViewModelBridge",
                                        "handViewRenderItem",
                                        "(Lnet/minecraft/client/renderer/item/ItemStackRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;IIILnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/ItemStack;FF)V",
                                        false));
                        methodNode1.instructions.insertBefore(abstractInsnNode1, insnList2);
                        methodNode1.instructions.remove(abstractInsnNode1);
                    }
                }

                int i = 0;
                int j = 0;

                for (AbstractInsnNode abstractInsnNode2 : methodNode1.instructions.toArray()) {
                    if (abstractInsnNode2 instanceof MethodInsnNode methodInsnNode1
                            && methodInsnNode1.owner.equals(
                                    "net/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer")) {
                        if (methodInsnNode1.name.equals("applyItemArmTransform")
                                && methodInsnNode1.desc.equals(
                                        "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/entity/HumanoidArm;F)V")) {
                            if (i++ == 4) {
                                methodNode1.instructions.set(
                                        abstractInsnNode2,
                                        new MethodInsnNode(
                                                184,
                                                "dev/clarity/bridge/AnimationsHeldItemRendererBridge",
                                                "applyItemArmTransform",
                                                "(Lnet/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/entity/HumanoidArm;F)V",
                                                false));
                            }
                        } else if (methodInsnNode1.name.equals("applyItemSwingAnimation")
                                && methodInsnNode1.desc.equals(
                                        "(Lnet/minecraft/world/InteractionHand;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/entity/LivingEntity$SwingDescription;ILnet/minecraft/world/entity/HumanoidArm;)V")
                                && j++ == 1) {
                            methodNode1.instructions.set(
                                    abstractInsnNode2,
                                    new MethodInsnNode(
                                            184,
                                            "dev/clarity/bridge/AnimationsHeldItemRendererBridge",
                                            "applySwing",
                                            "(Lnet/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer;Lnet/minecraft/world/InteractionHand;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/entity/LivingEntity$SwingDescription;ILnet/minecraft/world/entity/HumanoidArm;)V",
                                            false));
                        }
                    }
                }
                break;
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformClientClock(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);
        atReturns(
                findMethod(
                        classNode,
                        "getInstance",
                        "(Lnet/minecraft/core/Holder;)Lnet/minecraft/client/ClientClockManager$ClientClockInstance;"),
                () ->
                        call(
                                "dev/clarity/bridge/ClientLevelAmbienceBridge",
                                "noteClock",
                                "(Ljava/lang/Object;Ljava/lang/Object;)V",
                                new InsnNode(89),
                                load(1)));
        return write(classNode, classLoader);
    }

    private byte[] transformClockInstance(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);
        atReturns(
                findMethod(classNode, "totalTicks"),
                () ->
                        call(
                                "dev/clarity/bridge/ClientLevelAmbienceBridge",
                                "overrideClock",
                                "(JLjava/lang/Object;)J",
                                load(0)));
        return write(classNode, classLoader);
    }

    private byte[] transformEndCrystalRenderer(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("submit")) {
                InsnList insnList = new InsnList();
                LabelNode labelNode = new LabelNode();
                insnList.add(new VarInsnNode(25, 1));
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/MiscBridge",
                                "shouldCancelCrystalRender",
                                "(Ljava/lang/Object;)Z",
                                false));
                insnList.add(new JumpInsnNode(153, labelNode));
                insnList.add(new InsnNode(177));
                insnList.add(labelNode);
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);
                break;
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] wrapReloadResourceManager(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);
        String string = "Lnet/minecraft/server/packs/resources/ResourceManager;";

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if ((methodNode.name.equals("prepare")
                            || methodNode.name.equals("apply")
                            || methodNode.name.equals("loadConfigs"))
                    && (methodNode.access & 5440) == 0) {
                Type[] types = Type.getArgumentTypes(methodNode.desc);
                int i = (methodNode.access & 8) != 0 ? 0 : 1;

                for (Type type : types) {
                    if (type.getDescriptor()
                            .equals("Lnet/minecraft/server/packs/resources/ResourceManager;")) {
                        InsnList insnList = new InsnList();
                        insnList.add(new VarInsnNode(25, i));
                        insnList.add(
                                new MethodInsnNode(
                                        184,
                                        "dev/clarity/bridge/MiscBridge",
                                        "wrapResourceManager",
                                        "(Ljava/lang/Object;)Ljava/lang/Object;",
                                        false));
                        insnList.add(
                                new TypeInsnNode(
                                        192,
                                        "net/minecraft/server/packs/resources/ResourceManager"));
                        insnList.add(new VarInsnNode(58, i));
                        methodNode.instructions.insertBefore(
                                methodNode.instructions.getFirst(), insnList);
                        break;
                    }

                    i += type.getSize();
                }
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformSoundManager(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("play")) {
                InsnList insnList = new InsnList();
                LabelNode labelNode = new LabelNode();
                insnList.add(new VarInsnNode(25, 1));
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/MiscBridge",
                                "shouldMuteCrystalSound",
                                "(Ljava/lang/Object;)Z",
                                false));
                insnList.add(new JumpInsnNode(153, labelNode));
                insnList.add(
                        new FieldInsnNode(
                                178,
                                "net/minecraft/client/sounds/SoundEngine$PlayResult",
                                "NOT_STARTED",
                                "Lnet/minecraft/client/sounds/SoundEngine$PlayResult;"));
                insnList.add(new InsnNode(176));
                insnList.add(labelNode);
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);
                break;
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformCapeLayer(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (isAvatarSubmit(methodNode)) {
                for (AbstractInsnNode abstractInsnNode : findReturns(methodNode)) {
                    InsnList insnList = new InsnList();
                    insnList.add(new VarInsnNode(25, 1));
                    insnList.add(
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/MiscBridge",
                                    "capeEmotePop",
                                    "(Ljava/lang/Object;)V",
                                    false));
                    methodNode.instructions.insertBefore(abstractInsnNode, insnList);
                }

                InsnList insnList3 = new InsnList();
                LabelNode labelNode = new LabelNode();
                insnList3.add(new VarInsnNode(25, 0));
                insnList3.add(new VarInsnNode(25, 1));
                insnList3.add(new VarInsnNode(25, 2));
                insnList3.add(new VarInsnNode(21, 3));
                insnList3.add(new VarInsnNode(25, 4));
                insnList3.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/MiscBridge",
                                "capePhysics",
                                "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;ILjava/lang/Object;)Z",
                                false));
                insnList3.add(new JumpInsnNode(153, labelNode));
                insnList3.add(new InsnNode(177));
                insnList3.add(labelNode);
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList3);
                break;
            }
        }

        for (MethodNode methodNode1 : (List<MethodNode>) classNode.methods) {
            if (isAvatarSubmit(methodNode1)) {
                for (AbstractInsnNode abstractInsnNode1 = methodNode1.instructions.getFirst();
                        abstractInsnNode1 != null;
                        abstractInsnNode1 = abstractInsnNode1.getNext()) {
                    if (abstractInsnNode1 instanceof FieldInsnNode fieldInsnNode
                            && fieldInsnNode.getOpcode() == 180
                            && fieldInsnNode.name.equals("isInvisible")) {
                        new InsnList();
                        InsnList insnList1 = new InsnList();
                        insnList1.add(new InsnNode(89));
                        methodNode1.instructions.insertBefore(abstractInsnNode1, insnList1);
                        InsnList insnList2 = new InsnList();
                        insnList2.add(new InsnNode(95));
                        insnList2.add(
                                new MethodInsnNode(
                                        184,
                                        "dev/clarity/bridge/MiscBridge",
                                        "capeLayerIsInvisible",
                                        "(ZLjava/lang/Object;)Z",
                                        false));
                        methodNode1.instructions.insert(abstractInsnNode1, insnList2);
                        return write(classNode, classLoader);
                    }
                }
                break;
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformItemInHandLayer(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("submit")) {
                ArrayList<AbstractInsnNode> arrayList = new ArrayList<>(findReturns(methodNode));
                InsnList insnList1 = new InsnList();
                LabelNode labelNode = new LabelNode();
                insnList1.add(new VarInsnNode(25, 0));
                insnList1.add(new VarInsnNode(25, 1));
                insnList1.add(new VarInsnNode(25, 2));
                insnList1.add(new VarInsnNode(21, 3));
                insnList1.add(new VarInsnNode(25, 4));
                insnList1.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/MiscBridge",
                                "heldItemHead",
                                "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;ILjava/lang/Object;)Z",
                                false));
                insnList1.add(new JumpInsnNode(153, labelNode));
                insnList1.add(new InsnNode(177));
                insnList1.add(labelNode);
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList1);

                for (AbstractInsnNode abstractInsnNode1 : arrayList) {
                    InsnList insnList2 = new InsnList();
                    insnList2.add(
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/MiscBridge",
                                    "modelHandsEnd",
                                    "()V",
                                    false));
                    methodNode.instructions.insertBefore(abstractInsnNode1, insnList2);
                }
            } else if (methodNode.name.equals("submitArmWithItem")) {
                InsnList insnList = new InsnList();
                insnList.add(new VarInsnNode(25, 1));
                insnList.add(new VarInsnNode(25, 3));
                insnList.add(new VarInsnNode(25, 4));
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/MiscBridge",
                                "armItemBegin",
                                "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)V",
                                false));
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);

                for (AbstractInsnNode abstractInsnNode : methodNode.instructions.toArray()) {
                    if (abstractInsnNode instanceof MethodInsnNode methodInsnNode
                            && methodInsnNode.getOpcode() == 182
                            && methodInsnNode.owner.equals(
                                    "net/minecraft/client/renderer/item/ItemStackRenderState")
                            && methodInsnNode.name.equals("submit")
                            && methodInsnNode.desc.equals(
                                    "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V")) {
                        methodNode.instructions.set(
                                abstractInsnNode,
                                new MethodInsnNode(
                                        184,
                                        "dev/clarity/bridge/MiscBridge",
                                        "totemDollThirdPerson",
                                        "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;III)V",
                                        false));
                    }
                }
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformHumanoidArmorLayer(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("submit")
                    && methodNode.desc.equals(
                            "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V")) {
                InsnList insnList = new InsnList();
                insnList.add(new VarInsnNode(25, 0));
                insnList.add(new VarInsnNode(25, 1));
                insnList.add(new VarInsnNode(25, 4));
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/MiscBridge",
                                "poseCaptureArmor",
                                "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)V",
                                false));
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);
                break;
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformParticleEngine(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            boolean bl =
                    methodNode.name.equals("createTrackingEmitter")
                            && (methodNode.desc.equals(
                                            "(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/particles/ParticleOptions;)V")
                                    || methodNode.desc.equals(
                                            "(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/particles/ParticleOptions;I)V"));
            if (bl) {
                InsnList insnList = new InsnList();
                LabelNode labelNode = new LabelNode();
                insnList.add(new VarInsnNode(25, 2));
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/MiscBridge",
                                "particleEmitterHidden",
                                "(Ljava/lang/Object;)Z",
                                false));
                insnList.add(new JumpInsnNode(153, labelNode));
                insnList.add(new InsnNode(177));
                insnList.add(labelNode);
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);
            } else if (methodNode.name.equals("createParticle")
                    && methodNode.desc.equals(
                            "(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)Lnet/minecraft/client/particle/Particle;")) {
                InsnList insnList1 = new InsnList();
                LabelNode labelNode1 = new LabelNode();
                insnList1.add(new VarInsnNode(25, 1));
                insnList1.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/MiscBridge",
                                "particleCreateHidden",
                                "(Ljava/lang/Object;)Z",
                                false));
                insnList1.add(new JumpInsnNode(153, labelNode1));
                insnList1.add(new InsnNode(1));
                insnList1.add(new InsnNode(176));
                insnList1.add(labelNode1);
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList1);
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformWingsLayer(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("submit")
                    && methodNode.desc.equals(
                            "(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/HumanoidRenderState;FF)V")) {
                InsnList insnList = new InsnList();
                insnList.add(new VarInsnNode(25, 1));
                insnList.add(new VarInsnNode(25, 4));
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/MiscBridge",
                                "emoteWingsBegin",
                                "(Ljava/lang/Object;Ljava/lang/Object;)V",
                                false));
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);

                for (AbstractInsnNode abstractInsnNode : findReturns(methodNode)) {
                    InsnList insnList1 = new InsnList();
                    insnList1.add(new VarInsnNode(25, 1));
                    insnList1.add(
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/MiscBridge",
                                    "emoteWingsEnd",
                                    "(Ljava/lang/Object;)V",
                                    false));
                    methodNode.instructions.insertBefore(abstractInsnNode, insnList1);
                }
                break;
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformTimer(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            String string =
                    methodNode.name.equals("advanceGameTime")
                            ? "lastMs"
                            : (methodNode.name.equals("advanceRealTime") ? "lastUiMs" : null);
            if (string != null) {
                InsnList insnList = new InsnList();
                insnList.add(new VarInsnNode(25, 0));
                insnList.add(new VarInsnNode(22, 1));
                insnList.add(new VarInsnNode(25, 0));
                insnList.add(
                        new FieldInsnNode(
                                180, "net/minecraft/client/DeltaTracker$Timer", string, "J"));
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/MiscBridge",
                                "timerScaleMs",
                                "(JJ)J",
                                false));
                insnList.add(
                        new FieldInsnNode(
                                181, "net/minecraft/client/DeltaTracker$Timer", string, "J"));
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformFireworkRocket(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);
        MethodNode methodNode = findMethod(classNode, "tick", "()V");
        if (methodNode != null) {
            for (AbstractInsnNode abstractInsnNode : methodNode.instructions.toArray()) {
                if (abstractInsnNode instanceof MethodInsnNode methodInsnNode
                        && methodInsnNode.name.equals("getLookAngle")
                        && methodInsnNode.desc.equals("()Lnet/minecraft/world/phys/Vec3;")) {
                    methodNode.instructions.set(
                            abstractInsnNode,
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/MiscBridge",
                                    "fireworkBoost",
                                    "(Ljava/lang/Object;)Lnet/minecraft/world/phys/Vec3;",
                                    false));
                }
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformClientTooltipComponent(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);
        MethodNode methodNode =
                findMethod(
                        classNode,
                        "create",
                        "(Lnet/minecraft/world/inventory/tooltip/TooltipComponent;)Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipComponent;");
        if (methodNode != null) {
            InsnList insnList = new InsnList();
            LabelNode labelNode = new LabelNode();
            insnList.add(new VarInsnNode(25, 0));
            insnList.add(
                    new MethodInsnNode(
                            184,
                            "dev/clarity/bridge/MiscBridge",
                            "shulkerTooltipComponent",
                            "(Ljava/lang/Object;)Ljava/lang/Object;",
                            false));
            insnList.add(new InsnNode(89));
            insnList.add(new JumpInsnNode(198, labelNode));
            insnList.add(
                    new TypeInsnNode(
                            192,
                            "net/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipComponent"));
            insnList.add(new InsnNode(176));
            insnList.add(labelNode);
            insnList.add(new InsnNode(87));
            methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);
        }

        return write(classNode, classLoader);
    }

    private byte[] transformItemStack(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("getTooltipImage")
                    && methodNode.desc.equals("()Ljava/util/Optional;")) {
                InsnList insnList2 = new InsnList();
                LabelNode labelNode2 = new LabelNode();
                insnList2.add(new VarInsnNode(25, 0));
                insnList2.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/MiscBridge",
                                "shulkerTooltipImage",
                                "(Ljava/lang/Object;)Ljava/lang/Object;",
                                false));
                insnList2.add(new InsnNode(89));
                insnList2.add(new JumpInsnNode(198, labelNode2));
                insnList2.add(new TypeInsnNode(192, "java/util/Optional"));
                insnList2.add(new InsnNode(176));
                insnList2.add(labelNode2);
                insnList2.add(new InsnNode(87));
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList2);
            } else if (methodNode.name.equals("getTooltipLines")
                    && methodNode.desc.equals(
                            "(Lnet/minecraft/world/item/Item$TooltipContext;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/TooltipFlag;)Ljava/util/List;")) {
                InsnList insnList1 = new InsnList();
                LabelNode labelNode1 = new LabelNode();

                for (int i = 0; i < 4; i++) {
                    insnList1.add(new VarInsnNode(25, i));
                }

                insnList1.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/MiscBridge",
                                "priceLines",
                                "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;",
                                false));
                insnList1.add(new InsnNode(89));
                insnList1.add(new JumpInsnNode(198, labelNode1));
                insnList1.add(new TypeInsnNode(192, "java/util/List"));
                insnList1.add(new InsnNode(176));
                insnList1.add(labelNode1);
                insnList1.add(new InsnNode(87));
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList1);
            } else if (methodNode.name.equals("addToTooltip")
                    && methodNode.desc.equals(
                            "(Lnet/minecraft/core/component/DataComponentType;Lnet/minecraft/world/item/Item$TooltipContext;Lnet/minecraft/world/item/component/TooltipDisplay;Ljava/util/function/Consumer;Lnet/minecraft/world/item/TooltipFlag;)V")) {
                InsnList insnList = new InsnList();
                LabelNode labelNode = new LabelNode();
                insnList.add(new VarInsnNode(25, 1));
                insnList.add(new VarInsnNode(25, 0));
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/MiscBridge",
                                "hideContainerNames",
                                "(Ljava/lang/Object;Ljava/lang/Object;)Z",
                                false));
                insnList.add(new JumpInsnNode(153, labelNode));
                insnList.add(new InsnNode(177));
                insnList.add(labelNode);
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformItemModelResolver(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("updateForTopItem")) {
                atReturns(
                        methodNode,
                        () ->
                                call(
                                        "dev/clarity/bridge/MiscBridge",
                                        "gothicItem",
                                        "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)V",
                                        load(1),
                                        load(2),
                                        load(3),
                                        load(5)));
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformArrowRenderer(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);
        MethodNode methodNode =
                findMethod(
                        classNode,
                        "submit",
                        "(Lnet/minecraft/client/renderer/entity/state/ArrowRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V");
        if (methodNode != null) {
            InsnList insnList =
                    call(
                            "dev/clarity/bridge/MiscBridge",
                            "gothicArrow",
                            "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Z",
                            load(1),
                            load(2),
                            load(3));
            LabelNode labelNode = new LabelNode();
            insnList.add(new JumpInsnNode(153, labelNode));

            for (int i = 0; i < 5; i++) {
                insnList.add(load(i));
            }

            insnList.add(
                    new MethodInsnNode(
                            183,
                            "net/minecraft/client/renderer/entity/EntityRenderer",
                            "submit",
                            "(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
                            false));
            insnList.add(new InsnNode(177));
            insnList.add(labelNode);
            atHead(methodNode, insnList);
        }

        return write(classNode, classLoader);
    }

    private byte[] transformItemEntityRenderer(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);
        MethodNode methodNode =
                findMethod(
                        classNode,
                        "extractRenderState",
                        "(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V");
        if (methodNode != null) {
            for (AbstractInsnNode abstractInsnNode : findReturns(methodNode)) {
                InsnList insnList = new InsnList();
                insnList.add(new VarInsnNode(25, 1));
                insnList.add(new VarInsnNode(25, 2));
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/MiscBridge",
                                "itemPhysicsExtract",
                                "(Ljava/lang/Object;Ljava/lang/Object;)V",
                                false));
                methodNode.instructions.insertBefore(abstractInsnNode, insnList);
            }
        }

        MethodNode methodNode1 =
                findMethod(
                        classNode,
                        "submit",
                        "(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V");
        if (methodNode1 != null) {
            InsnList insnList1 = new InsnList();
            LabelNode labelNode = new LabelNode();
            insnList1.add(new VarInsnNode(25, 1));
            insnList1.add(new VarInsnNode(25, 2));
            insnList1.add(new VarInsnNode(25, 3));
            insnList1.add(
                    new MethodInsnNode(
                            184,
                            "dev/clarity/bridge/MiscBridge",
                            "itemPhysicsSubmit",
                            "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Z",
                            false));
            insnList1.add(new JumpInsnNode(153, labelNode));
            insnList1.add(new VarInsnNode(25, 0));
            insnList1.add(new VarInsnNode(25, 1));
            insnList1.add(new VarInsnNode(25, 2));
            insnList1.add(new VarInsnNode(25, 3));
            insnList1.add(new VarInsnNode(25, 4));
            insnList1.add(
                    new MethodInsnNode(
                            183,
                            "net/minecraft/client/renderer/entity/EntityRenderer",
                            "submit",
                            "(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
                            false));
            insnList1.add(new InsnNode(177));
            insnList1.add(labelNode);
            methodNode1.instructions.insertBefore(methodNode1.instructions.getFirst(), insnList1);
        }

        return write(classNode, classLoader);
    }

    private byte[] transformGuiRenderer(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);
        MethodNode methodNode = findMethod(classNode, "render", "()V");
        if (methodNode != null) {
            InsnList insnList = new InsnList();
            LabelNode labelNode = new LabelNode();
            insnList.add(new VarInsnNode(25, 0));
            insnList.add(
                    new MethodInsnNode(
                            184,
                            "dev/clarity/bridge/MiscBridge",
                            "guiSplit",
                            "(Ljava/lang/Object;)Z",
                            false));
            insnList.add(new JumpInsnNode(153, labelNode));
            insnList.add(new InsnNode(177));
            insnList.add(labelNode);
            methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);
        }

        for (MethodNode methodNode1 : (List<MethodNode>) classNode.methods) {
            for (AbstractInsnNode abstractInsnNode : methodNode1.instructions.toArray()) {
                if (abstractInsnNode instanceof MethodInsnNode methodInsnNode
                        && methodInsnNode.getOpcode() == 182
                        && methodInsnNode.owner.equals(
                                "net/minecraft/client/renderer/state/gui/GuiRenderState")
                        && methodInsnNode.name.equals("reset")
                        && methodInsnNode.desc.equals("()V")) {
                    methodNode1.instructions.set(
                            abstractInsnNode,
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/MiscBridge",
                                    "guiStateReset",
                                    "(Ljava/lang/Object;)V",
                                    false));
                }
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformModelPart(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("translateAndRotate")) {
                InsnList insnList = new InsnList();
                LabelNode labelNode = new LabelNode();
                insnList.add(new VarInsnNode(25, 0));
                insnList.add(new VarInsnNode(25, 1));
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/MiscBridge",
                                "modelPartTranslateAndRotate",
                                "(Ljava/lang/Object;Ljava/lang/Object;)Z",
                                false));
                insnList.add(new JumpInsnNode(153, labelNode));
                insnList.add(new InsnNode(177));
                insnList.add(labelNode);
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);
                break;
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformCrashReportCategory(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("validateStackTrace")) {
                for (AbstractInsnNode abstractInsnNode = methodNode.instructions.getFirst();
                        abstractInsnNode != null;
                        abstractInsnNode = abstractInsnNode.getNext()) {
                    if (abstractInsnNode instanceof MethodInsnNode methodInsnNode
                            && methodInsnNode.name.equals("getFileName")) {
                        InsnList insnList = new InsnList();
                        insnList.add(
                                new MethodInsnNode(
                                        184,
                                        "dev/clarity/bridge/MiscBridge",
                                        "safeFileName",
                                        "(Ljava/lang/String;)Ljava/lang/String;",
                                        false));
                        methodNode.instructions.insert(abstractInsnNode, insnList);
                        return write(classNode, classLoader);
                    }
                }
                break;
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformPostChain(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("load") && (methodNode.access & 8) != 0) {
                for (AbstractInsnNode abstractInsnNode : findReturns(methodNode)) {
                    if (abstractInsnNode.getOpcode() == 176) {
                        InsnList insnList = new InsnList();
                        insnList.add(new InsnNode(89));
                        insnList.add(new VarInsnNode(25, 3));
                        insnList.add(
                                new MethodInsnNode(
                                        184,
                                        "dev/clarity/bridge/MiscBridge",
                                        "onPostChainLoaded",
                                        "(Ljava/lang/Object;Ljava/lang/Object;)V",
                                        false));
                        methodNode.instructions.insertBefore(abstractInsnNode, insnList);
                    }
                }
                break;
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformPostPass(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);
        boolean bl = false;

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("lambda$addToFrame$1")
                    && methodNode.desc.equals(
                            "(Lcom/mojang/blaze3d/resource/ResourceHandle;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;Ljava/util/Map;)V")
                    && (methodNode.access & 8) == 0) {
                InsnList insnList = new InsnList();
                LabelNode labelNode = new LabelNode();
                insnList.add(new VarInsnNode(25, 0));
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/MiscBridge",
                                "onPostPassLambda",
                                "(Ljava/lang/Object;)Z",
                                false));
                insnList.add(new JumpInsnNode(153, labelNode));
                insnList.add(new InsnNode(177));
                insnList.add(labelNode);
                insnList.add(
                        new FrameNode(
                                -1,
                                4,
                                new Object[] {
                                    classNode.name,
                                    "com/mojang/blaze3d/resource/ResourceHandle",
                                    "com/mojang/renderpearl/api/buffers/GpuBufferSlice",
                                    "java/util/Map"
                                },
                                0,
                                new Object[0]));
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);
                bl = true;
                break;
            }
        }

        if (!bl) {
            return null;
        }

        ClassWriter classWriter = new ClassWriter(1);
        classNode.accept(classWriter);
        return classWriter.toByteArray();
    }

    private byte[] transformProjectionMatrixBuffer(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("getBuffer")) {
                InsnList insnList = new InsnList();
                insnList.add(new VarInsnNode(25, 0));
                insnList.add(new VarInsnNode(25, 1));
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/MiscBridge",
                                "onProjectionGetBuffer",
                                "(Ljava/lang/Object;Ljava/lang/Object;)V",
                                false));
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);
            }
        }

        return write(classNode, classLoader);
    }

    private byte[] transformClientPacketListener(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("handleEntityEvent")) {
                InsnList insnList = new InsnList();
                insnList.add(new VarInsnNode(25, 1));
                insnList.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/GameplayBridge",
                                "onEntityEvent",
                                "(Ljava/lang/Object;)V",
                                false));
                methodNode.instructions.insertBefore(methodNode.instructions.getFirst(), insnList);
                break;
            }
        }

        for (MethodNode methodNode1 : (List<MethodNode>) classNode.methods) {
            if (methodNode1.name.equals("handleExplosion")) {
                InsnList insnList1 = new InsnList();
                insnList1.add(new VarInsnNode(25, 1));
                insnList1.add(
                        new MethodInsnNode(
                                184,
                                "dev/clarity/bridge/GameplayBridge",
                                "onExplosion",
                                "(Ljava/lang/Object;)V",
                                false));
                methodNode1.instructions.insertBefore(
                        methodNode1.instructions.getFirst(), insnList1);
                break;
            }
        }

        for (MethodNode methodNode2 : (List<MethodNode>) classNode.methods) {
            if (methodNode2.name.equals("handleContainerClose")) {
                for (AbstractInsnNode abstractInsnNode : methodNode2.instructions.toArray()) {
                    if (abstractInsnNode instanceof MethodInsnNode methodInsnNode
                            && methodInsnNode.name.equals("clientSideCloseContainer")
                            && methodInsnNode.desc.equals("()V")) {
                        methodNode2.instructions.set(
                                abstractInsnNode,
                                new MethodInsnNode(
                                        184,
                                        "dev/clarity/bridge/GameplayBridge",
                                        "serverClose",
                                        "(Lnet/minecraft/client/player/LocalPlayer;)V",
                                        false));
                    }
                }
            }
        }

        for (MethodNode methodNode3 : (List<MethodNode>) classNode.methods) {
            if (methodNode3.name.equals("handleOpenScreen")) {
                insertHeadCall(
                        methodNode3,
                        "dev/clarity/bridge/GameplayBridge",
                        "openScreenStart",
                        "()V");

                for (AbstractInsnNode abstractInsnNode2 : findReturns(methodNode3)) {
                    methodNode3.instructions.insertBefore(
                            abstractInsnNode2,
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/GameplayBridge",
                                    "openScreenEnd",
                                    "()V",
                                    false));
                }
            }
        }

        for (MethodNode methodNode4 : (List<MethodNode>) classNode.methods) {
            if (methodNode4.name.equals("handleAddEntity")) {
                for (AbstractInsnNode abstractInsnNode3 : findReturns(methodNode4)) {
                    InsnList insnList2 = new InsnList();
                    insnList2.add(new VarInsnNode(25, 1));
                    insnList2.add(
                            new MethodInsnNode(
                                    184,
                                    "dev/clarity/bridge/GameplayBridge",
                                    "onEntityAdded",
                                    "(Lnet/minecraft/network/protocol/game/ClientboundAddEntityPacket;)V",
                                    false));
                    methodNode4.instructions.insertBefore(abstractInsnNode3, insnList2);
                }
            }
        }

        for (MethodNode methodNode5 : (List<MethodNode>) classNode.methods) {
            if (methodNode5.name.startsWith("lambda$handleExplosion$")) {
                for (AbstractInsnNode abstractInsnNode4 : methodNode5.instructions.toArray()) {
                    if (abstractInsnNode4 instanceof MethodInsnNode methodInsnNode2
                            && methodInsnNode2.name.equals("addParticle")
                            && methodInsnNode2.owner.equals(
                                    "net/minecraft/client/multiplayer/ClientLevel")
                            && methodInsnNode2.desc.equals(
                                    "(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V")) {
                        methodNode5.instructions.set(
                                abstractInsnNode4,
                                new MethodInsnNode(
                                        184,
                                        "dev/clarity/bridge/MiscBridge",
                                        "explosionAddParticle",
                                        "(Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V",
                                        false));
                    }
                }
            }
        }

        for (String string :
                new String[] {
                    "handleSetEntityMotion",
                    "handleDamageEvent",
                    "handleMovePlayer",
                    "handleAddEntityMotion",
                    "handleSetHealth",
                    "handleSetExperience",
                    "handleContainerSetSlot",
                    "handleContainerContent",
                    "handleSetPlayerInventory",
                    "handleSetCursorItem",
                    "handleSetHeldSlot"
                }) {
            MethodNode methodNode6 = findMethod(classNode, string);
            if (methodNode6 != null) {
                for (AbstractInsnNode abstractInsnNode1 : methodNode6.instructions.toArray()) {
                    if (abstractInsnNode1 instanceof MethodInsnNode methodInsnNode1
                            && methodInsnNode1.name.equals("ensureRunningOnSameThread")) {
                        methodNode6.instructions.insert(
                                abstractInsnNode1,
                                cancelIf(
                                        call(
                                                "dev/clarity/bridge/FakeBaseBridge",
                                                "onServerPacket",
                                                "(Ljava/lang/Object;)Z",
                                                load(1)),
                                        177));
                        break;
                    }
                }
            }
        }

        for (String string1 :
                new String[] {
                    "handleSetEntityMotion",
                    "handleAddEntityMotion",
                    "handleMovePlayer",
                    "handleSetEntityData",
                    "handleEntityEvent"
                }) {
            MethodNode methodNode7 = findMethod(classNode, string1);
            if (methodNode7 != null) {
                for (AbstractInsnNode abstractInsnNode5 : methodNode7.instructions.toArray()) {
                    if (abstractInsnNode5 instanceof MethodInsnNode methodInsnNode3
                            && methodInsnNode3.name.equals("ensureRunningOnSameThread")) {
                        methodNode7.instructions.insert(
                                abstractInsnNode5,
                                cancelIf(
                                        call(
                                                "dev/clarity/bridge/NoSlowBridge",
                                                "onServerPacket",
                                                "(Ljava/lang/Object;Ljava/lang/Object;)Z",
                                                load(1),
                                                load(0)),
                                        177));
                        break;
                    }
                }
            }
        }

        for (String string2 : new String[] {"handleSetEntityMotion", "handleAddEntityMotion"}) {
            atTail(
                    findMethod(classNode, string2),
                    call(
                            "dev/clarity/bridge/FakeBaseBridge",
                            "onKnockbackApplied",
                            "(Ljava/lang/Object;)V",
                            load(1)));
        }

        atTail(
                findMethod(classNode, "handleLevelChunkWithLight"),
                call(
                        "dev/clarity/bridge/FakeBaseBridge",
                        "chunkLoaded",
                        "(Ljava/lang/Object;)V",
                        load(1)));
        return write(classNode, classLoader);
    }

    private byte[] transformWeatherEffectRenderer(byte[] b, ClassLoader classLoader) {
        ClassNode classNode = read(b);

        for (MethodNode methodNode : (List<MethodNode>) classNode.methods) {
            if (methodNode.name.equals("render")
                    && methodNode.desc.endsWith("Lnet/minecraft/client/renderer/oit/OitStage;)V")) {
                insertCancellableHead(
                        methodNode,
                        "dev/clarity/bridge/WeatherBridge",
                        "shouldHideVanillaRain",
                        "()Z");
                break;
            }
        }

        return write(classNode, classLoader);
    }
}
