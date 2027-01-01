package dev.clarity;

import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import dev.clarity.alts.SessionSwapper;
import dev.clarity.audio.BeatAnalyzer;
import dev.clarity.clickgui.Gui3DRenderer;
import dev.clarity.compat.Textures;
import dev.clarity.config.ClarityConfig;
import dev.clarity.friends.FriendManager;
import dev.clarity.friends.Friends;
import dev.clarity.media.MediaBridge;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.ModuleRegistry;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.modules.combat.AntiBot;
import dev.clarity.modules.utility.crystalhelpers.OptimizerPackets;
import dev.clarity.modules.visual.Search;
import dev.clarity.nvg.ClarityImages;
import dev.clarity.nvg.HudEditorPanel;
import dev.clarity.nvg.HudLayout;
import dev.clarity.render.ImageParticles;
import dev.clarity.render.PlayerESPMaskCapture;
import dev.clarity.render.SwingEngine;
import dev.clarity.render.worldfx.KillFx;
import dev.clarity.render.worldfx.ScanFx;
import dev.clarity.script.ScriptManager;
import dev.clarity.server.ClarityServer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;

public final class Unload {
    private static volatile boolean unloaded = false;
    private static final AtomicBoolean started = new AtomicBoolean(false);
    private static volatile Instrumentation agentInst;
    private static volatile ClassFileTransformer agentTf;
    private static volatile Class agentTfClass;
    private static volatile Runnable agentTeardown;
    private static final String[] RESOURCE_OWNERS =
            new String[] {
                "dev.clarity.nvg.ArrayListRenderer",
                "dev.clarity.nvg.HudFx",
                "dev.clarity.nvg.LiquidGlass",
                "dev.clarity.nvg.BackdropBlur",
                "dev.clarity.nvg.ClarityFonts",
                "dev.clarity.nvg.HudElements",
                "dev.clarity.nvg.MiscHud",
                "dev.clarity.nvg.NametagRenderer",
                "dev.clarity.nvg.ChatHud",
                "dev.clarity.nvg.ScoreboardHud",
                "dev.clarity.nvg.Emoji",
                "dev.clarity.hotbar.HotbarRenderer",
                "dev.clarity.render.RawFramebufferUtil",
                "dev.clarity.render.PlayerESPMaskCapture",
                "dev.clarity.render.ChamsRenderer",
                "dev.clarity.render.ShaderCapes",
                "dev.clarity.render.MotionBlurRenderer",
                "dev.clarity.render.DrugsRenderer",
                "dev.clarity.render.CrosshairRenderer",
                "dev.clarity.render.ShaderHelper",
                "dev.clarity.render.StreamTotemRenderer",
                "dev.clarity.render.esp.ShaderEspRenderer",
                "dev.clarity.render.esp.SkeletonGlowRenderer",
                "dev.clarity.render.sky.SkyShaderRenderer",
                "dev.clarity.render.handshader.HandShaderRenderer",
                "dev.clarity.clickgui.Gui3DRenderer",
                "dev.clarity.clickgui.ClickGuiRenderer",
                "dev.clarity.menu.MenuRenderer"
            };
    private static final String[] CLEANUP_NAMES =
            new String[] {
                "dispose",
                "freeTextures",
                "free",
                "destroy",
                "cleanup",
                "release",
                "shutdown",
                "close"
            };

    private Unload() {}

    public static boolean isUnloaded() {
        return unloaded;
    }

    public static void bindAgent(
            Instrumentation instrumentation,
            ClassFileTransformer classFileTransformer,
            Class class_,
            Runnable runnable) {
        agentInst = instrumentation;
        agentTf = classFileTransformer;
        agentTfClass = class_;
        agentTeardown = runnable;
    }

    private static void uninject() {
        Runnable runnable = agentTeardown;
        if (runnable != null) {
            step(runnable::run);
        }

        Instrumentation instrumentation = agentInst;
        ClassFileTransformer classFileTransformer = agentTf;
        Class class_ = agentTfClass;
        if (instrumentation != null && classFileTransformer != null) {
            step(() -> instrumentation.removeTransformer(classFileTransformer));
            if (class_ != null) {
                ArrayList<Class> arrayList = new ArrayList<>();
                step(
                        () -> {
                            Method method = class_.getMethod("isTargetClass", String.class);

                            for (Class class_x : instrumentation.getAllLoadedClasses()) {
                                if (class_x != null
                                        && Boolean.TRUE.equals(
                                                method.invoke(
                                                        null, class_x.getName().replace('.', '/')))
                                        && instrumentation.isModifiableClass(class_x)) {
                                    arrayList.add(class_x);
                                }
                            }
                        });
                restore(instrumentation, arrayList);
            }
        }

        agentInst = null;
        agentTf = null;
        agentTfClass = null;
        agentTeardown = null;
    }

    private static void restore(Instrumentation instrumentation, List<Class> list) {
        if (!list.isEmpty()) {
            try {
                instrumentation.retransformClasses(list.toArray(new Class[0]));
            } catch (Throwable throwable) {
                for (Class class_ : (Iterable<Class>) list) {
                    step(() -> instrumentation.retransformClasses(class_));
                }
            }
        }
    }

    public static void request(ModuleBase moduleBase) {
        if (started.compareAndSet(false, true)) {
            unloaded = true;
            step(
                    () -> {
                        if (moduleBase != null) {
                            moduleBase.setEnabled(false);
                        }
                    });
            step(ClarityConfig::flushSync);
            step(FriendManager::flushSync);
            step(ClarityConfig::freeze);
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft == null) {
                stageOne();
                stageTwo();
            } else {
                if (minecraft.isSameThread()) {
                    stageOne();
                } else {
                    minecraft.execute(Unload::stageOne);
                }
            }
        }
    }

    private static void stageOne() {
        for (int i = 0; i < 2; i++) {
            for (ModuleBase moduleBase : ModuleRegistry.all()) {
                if (moduleBase.isEnabled()) {
                    step(() -> moduleBase.setEnabled(false));
                }
            }
        }

        step(ScriptManager::shutdown);
        step(PerFrameEvents::clear);
        step(PerPacketEvents::clear);
        step(PerPacketSendEvents::clear);
        step(PerAttackEvents::clear);
        step(PerMovementEvents::clear);
        step(PostPlayerTickEvents::clear);
        step(() -> PerMovementEvents.lastEvent = null);
        step(WorldRenderEvent::clear);
        step(AimAssist::releaseSharedTarget);
        step(AimAssist::clearCurrentTarget);
        step(AimAssist::clearSilentRotation);
        step(AntiBot::clearManualFlags);
        step(() -> LocalPlayerRotationState.silentActive = false);
        step(() -> LocalPlayerRotationState.tickServerYaw = LocalPlayerRotationState.realYaw);
        step(KillFx::clear);
        step(ScanFx::clear);
        step(ImageParticles::clear);
        step(SwingEngine::reset);
        step(HudEditorPanel::reset);
        step(ClarityImages::clear);
        step(PlayerESPMaskCapture::clearMask);
        step(
                () -> {
                    if (HudLayout.isEditing()) {
                        HudLayout.exitNoGrab();
                    }
                });
        step(Gui3DRenderer::close);
        step(Unload::closeClarityScreens);
        step(ClarityServer::shutdown);
        step(Friends::shutdown);
        step(FriendManager::shutdownWriter);
        step(Unload::unregisterNetworking);
        step(MediaBridge::stop);
        step(BeatAnalyzer::stop);
        step(Search::shutdownPool);
        step(SessionSwapper::restoreOriginal);
        step(Clarity::removeShutdownHook);
        Thread thread =
                new Thread(
                        () -> {
                            try {
                                Thread.sleep(400L);
                            } catch (InterruptedException interruptedException) {
                            }

                            Minecraft minecraft = Minecraft.getInstance();
                            if (minecraft != null) {
                                minecraft.execute(Unload::stageTwo);
                            } else {
                                stageTwo();
                            }
                        },
                        "clarity-unload");
        thread.setDaemon(true);
        thread.start();
    }

    private static void stageTwo() {
        for (String string : RESOURCE_OWNERS) {
            step(() -> runCleanups(string));
        }

        step(Unload::releaseClarityTextures);
        step(Clarity::removeShutdownHook);
        step(
                () -> {
                    Minecraft minecraft = Minecraft.getInstance();
                    if (minecraft != null) {
                        minecraft.resizeGui();
                    }
                });
        Thread thread = new Thread(Unload::uninject, "clarity-unload");
        thread.setDaemon(true);
        thread.start();
    }

    private static void runCleanups(String string) throws Exception {
        Class class_;
        try {
            class_ = Class.forName(string, false, Unload.class.getClassLoader());
        } catch (ClassNotFoundException classNotFoundException) {
            return;
        }

        for (String string1 : CLEANUP_NAMES) {
            Method method;
            try {
                method = class_.getDeclaredMethod(string1);
            } catch (NoSuchMethodException noSuchMethodException) {
                continue;
            }

            if (Modifier.isStatic(method.getModifiers())) {
                method.setAccessible(true);
                Method method1 = method;
                step(() -> method1.invoke(null));
            }
        }
    }

    private static boolean isOurs(Object object) {
        return object != null && object.getClass().getName().startsWith("dev.clarity.");
    }

    private static void closeClarityScreens() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null) {
            Screen screen = minecraft.gui.screen();
            if (isOurs(screen)) {
                minecraft.gui.setScreen(minecraft.level == null ? new TitleScreen() : null);
            }
        }
    }

    private static void releaseClarityTextures() throws Exception {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null) {
            TextureManager textureManager = minecraft.getTextureManager();
            ArrayList<Identifier> arrayList = new ArrayList<>();

            for (Class class_ = textureManager.getClass();
                    class_ != null && class_ != Object.class;
                    class_ = class_.getSuperclass()) {
                for (Field field : class_.getDeclaredFields()) {
                    if (!Modifier.isStatic(field.getModifiers())
                            && Map.class.isAssignableFrom(field.getType())) {
                        field.setAccessible(true);
                        Map map = (Map) field.get(textureManager);
                        if (map != null) {
                            for (Object object : new ArrayList<>(map.keySet())) {
                                if (object instanceof Identifier identifier
                                        && "clarity".equals(identifier.getNamespace())) {
                                    arrayList.add(identifier);
                                }
                            }
                        }
                    }
                }
            }

            for (Object object1 : arrayList) {
                step(() -> Textures.release((Identifier) object1));
            }
        }
    }

    private static void unregisterNetworking() {
        try {
            ClientPlayNetworking.unregisterGlobalReceiver(OptimizerPackets.OptOut.TYPE.id());
        } catch (Throwable throwable1) {
        }

        try {
            ClientPlayNetworking.unregisterGlobalReceiver(OptimizerPackets.Challenge.TYPE.id());
        } catch (Throwable throwable) {
        }
    }

    private static void step(Unload.Step step) {
        try {
            step.run();
        } catch (Throwable throwable) {
        }
    }

    @FunctionalInterface
    private interface Step {
        void run() throws Throwable;
    }
}
