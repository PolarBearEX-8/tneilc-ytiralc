package dev.clarity;

import net.minecraft.client.Minecraft;
import dev.clarity.clickgui.Gui3DRenderer;
import dev.clarity.config.ClarityConfig;
import dev.clarity.friends.FriendManager;
import dev.clarity.friends.Friends;
import dev.clarity.hotbar.HotbarRenderer;
import dev.clarity.menu.MultiplayerAccounts;
import dev.clarity.modules.ModuleRegistry;
import dev.clarity.modules.bots.SwordBot;
import dev.clarity.modules.client.CustomRotations;
import dev.clarity.modules.client.Debug;
import dev.clarity.modules.client.DiscordRPC;
import dev.clarity.modules.client.Panic;
import dev.clarity.modules.client.SelfDestruct;
import dev.clarity.modules.client.StreamProof;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.modules.combat.AnchorAura;
import dev.clarity.modules.combat.AntiBot;
import dev.clarity.modules.combat.AntiKnockback;
import dev.clarity.modules.combat.AutoAnchor;
import dev.clarity.modules.combat.AutoClicker;
import dev.clarity.modules.combat.AutoCrystal;
import dev.clarity.modules.combat.AutoElytraMace;
import dev.clarity.modules.combat.AutoHitCrystal;
import dev.clarity.modules.combat.AutoJumpReset;
import dev.clarity.modules.combat.AutoLunge;
import dev.clarity.modules.combat.AutoMace;
import dev.clarity.modules.combat.AutoTrap;
import dev.clarity.modules.combat.AutoXbow;
import dev.clarity.modules.combat.Backtrack;
import dev.clarity.modules.combat.CartAssist;
import dev.clarity.modules.combat.Criticals;
import dev.clarity.modules.combat.CrystalAura;
import dev.clarity.modules.combat.FakeLag;
import dev.clarity.modules.combat.HitSelect;
import dev.clarity.modules.combat.HitSwap;
import dev.clarity.modules.combat.KeepSprint;
import dev.clarity.modules.combat.KillAura;
import dev.clarity.modules.combat.KnockbackDisplacement;
import dev.clarity.modules.combat.MaceKill;
import dev.clarity.modules.combat.Piercing;
import dev.clarity.modules.combat.ProjectileFlinger;
import dev.clarity.modules.combat.Reach;
import dev.clarity.modules.combat.ShieldBreaker;
import dev.clarity.modules.combat.SpearKill;
import dev.clarity.modules.combat.SprintReset;
import dev.clarity.modules.combat.StunWeb;
import dev.clarity.modules.combat.TPAura;
import dev.clarity.modules.combat.TargetStrafe;
import dev.clarity.modules.combat.Triggerbot;
import dev.clarity.modules.movement.AntiHunger;
import dev.clarity.modules.movement.AntiLevitation;
import dev.clarity.modules.movement.AntiPowderSnow;
import dev.clarity.modules.movement.AntiPush;
import dev.clarity.modules.movement.BoatSpeedModule;
import dev.clarity.modules.movement.ElytraJump;
import dev.clarity.modules.movement.FireworkExtender;
import dev.clarity.modules.movement.Fly;
import dev.clarity.modules.movement.GhostBlindModule;
import dev.clarity.modules.movement.HighJump;
import dev.clarity.modules.movement.InventoryWalk;
import dev.clarity.modules.movement.MoveFix;
import dev.clarity.modules.movement.NoFall;
import dev.clarity.modules.movement.NoJumpDelay;
import dev.clarity.modules.movement.NoSlow;
import dev.clarity.modules.movement.Parkour;
import dev.clarity.modules.movement.ReverseStep;
import dev.clarity.modules.movement.Scaffold;
import dev.clarity.modules.movement.SnapTap;
import dev.clarity.modules.movement.Speed;
import dev.clarity.modules.movement.SpinBot;
import dev.clarity.modules.movement.Sprint;
import dev.clarity.modules.movement.Step;
import dev.clarity.modules.movement.Timer;
import dev.clarity.modules.movement.VClip;
import dev.clarity.modules.movement.WindCharge;
import dev.clarity.modules.utility.AntiCheatDetector;
import dev.clarity.modules.utility.AntiGuiClose;
import dev.clarity.modules.utility.AutoArmour;
import dev.clarity.modules.utility.AutoMend;
import dev.clarity.modules.utility.AutoRagebait;
import dev.clarity.modules.utility.AutoTool;
import dev.clarity.modules.utility.AutoWeb;
import dev.clarity.modules.utility.CartRefill;
import dev.clarity.modules.utility.ChestStealer;
import dev.clarity.modules.utility.ClientSpoofer;
import dev.clarity.modules.utility.Clutch;
import dev.clarity.modules.utility.CrystalOptimizer;
import dev.clarity.modules.utility.FakePlayer;
import dev.clarity.modules.utility.FastBreak;
import dev.clarity.modules.utility.FastPlace;
import dev.clarity.modules.utility.GhostHand;
import dev.clarity.modules.utility.HoverTotem;
import dev.clarity.modules.utility.InventoryCleaner;
import dev.clarity.modules.utility.KeyPearl;
import dev.clarity.modules.utility.MLG;
import dev.clarity.modules.utility.MiddleClickFriend;
import dev.clarity.modules.utility.MouseTweaks;
import dev.clarity.modules.utility.NameProtect;
import dev.clarity.modules.utility.NoBreakDelay;
import dev.clarity.modules.utility.NoWeb;
import dev.clarity.modules.utility.Overtick;
import dev.clarity.modules.utility.Plugins;
import dev.clarity.modules.utility.RightClicker;
import dev.clarity.modules.utility.SilentTotem;
import dev.clarity.modules.utility.Targets;
import dev.clarity.modules.utility.XCarry;
import dev.clarity.modules.visual.Ambience;
import dev.clarity.modules.visual.Animations;
import dev.clarity.modules.visual.ArmorHud;
import dev.clarity.modules.visual.ArmorShaders;
import dev.clarity.modules.visual.ArrayList;
import dev.clarity.modules.visual.Aspect;
import dev.clarity.modules.visual.Backbling;
import dev.clarity.modules.visual.BlockOutline;
import dev.clarity.modules.visual.BoatSkins;
import dev.clarity.modules.visual.Boombox;
import dev.clarity.modules.visual.BpsCounter;
import dev.clarity.modules.visual.CameraTweaks;
import dev.clarity.modules.visual.Capes;
import dev.clarity.modules.visual.Cars;
import dev.clarity.modules.visual.Chams;
import dev.clarity.modules.visual.ChinaHat;
import dev.clarity.modules.visual.ClarityIcon;
import dev.clarity.modules.visual.CrystalView;
import dev.clarity.modules.visual.CustomChat;
import dev.clarity.modules.visual.CustomCrosshair;
import dev.clarity.modules.visual.CustomHotbar;
import dev.clarity.modules.visual.CustomInventory;
import dev.clarity.modules.visual.CustomScoreboard;
import dev.clarity.modules.visual.Drugs;
import dev.clarity.modules.visual.DynamicIsland;
import dev.clarity.modules.visual.Emotes;
import dev.clarity.modules.visual.FakeFps;
import dev.clarity.modules.visual.FakeSurroundings;
import dev.clarity.modules.visual.FlagTrace;
import dev.clarity.modules.visual.Fog;
import dev.clarity.modules.visual.Freecam;
import dev.clarity.modules.visual.Freelook;
import dev.clarity.modules.visual.Fullbright;
import dev.clarity.modules.visual.Gloss;
import dev.clarity.modules.visual.GothicArms;
import dev.clarity.modules.visual.HUD;
import dev.clarity.modules.visual.HandShaders;
import dev.clarity.modules.visual.HandView;
import dev.clarity.modules.visual.Hats;
import dev.clarity.modules.visual.HeadlessKorblox;
import dev.clarity.modules.visual.HitParticles;
import dev.clarity.modules.visual.HitRing;
import dev.clarity.modules.visual.HitSounds;
import dev.clarity.modules.visual.Inspect;
import dev.clarity.modules.visual.ItemESP;
import dev.clarity.modules.visual.ItemPhysics;
import dev.clarity.modules.visual.ItemTags;
import dev.clarity.modules.visual.JumpEffect;
import dev.clarity.modules.visual.KeybindList;
import dev.clarity.modules.visual.KillEffect;
import dev.clarity.modules.visual.KillSounds;
import dev.clarity.modules.visual.LowFire;
import dev.clarity.modules.visual.Lyrics;
import dev.clarity.modules.visual.MainMenu;
import dev.clarity.modules.visual.Minimap;
import dev.clarity.modules.visual.MotionBlur;
import dev.clarity.modules.visual.MoveAnimations;
import dev.clarity.modules.visual.MusicPlayer;
import dev.clarity.modules.visual.Nametags;
import dev.clarity.modules.visual.NoCameraEffects;
import dev.clarity.modules.visual.NoRender;
import dev.clarity.modules.visual.Notifications;
import dev.clarity.modules.visual.Particles;
import dev.clarity.modules.visual.PlayerESP;
import dev.clarity.modules.visual.PlayerModel;
import dev.clarity.modules.visual.PlayerTrails;
import dev.clarity.modules.visual.PotionHud;
import dev.clarity.modules.visual.ProjectileTrails;
import dev.clarity.modules.visual.Search;
import dev.clarity.modules.visual.ServerRotations;
import dev.clarity.modules.visual.ShulkerBoxView;
import dev.clarity.modules.visual.SkeletonESP;
import dev.clarity.modules.visual.SkinChanger;
import dev.clarity.modules.visual.SkyShaders;
import dev.clarity.modules.visual.SmoothCamera;
import dev.clarity.modules.visual.SpatialAudio;
import dev.clarity.modules.visual.Spill;
import dev.clarity.modules.visual.StorageESP;
import dev.clarity.modules.visual.StreetLights;
import dev.clarity.modules.visual.TNTTimer;
import dev.clarity.modules.visual.TargetESP;
import dev.clarity.modules.visual.TargetHud;
import dev.clarity.modules.visual.TextDisplay;
import dev.clarity.modules.visual.TotemDolls;
import dev.clarity.modules.visual.TotemPop;
import dev.clarity.modules.visual.Tracers;
import dev.clarity.modules.visual.Trajectories;
import dev.clarity.modules.visual.ViewModel;
import dev.clarity.modules.visual.WeaponModels;
import dev.clarity.modules.visual.Weather;
import dev.clarity.modules.visual.World;
import dev.clarity.modules.visual.WorldShaders;
import dev.clarity.modules.visual.Zoom;
import dev.clarity.nvg.ArrayListRenderer;
import dev.clarity.render.EnvProbe;
import dev.clarity.render.fog.ShaderFogRenderer;
import dev.clarity.render.light.SpillRenderer;
import dev.clarity.render.sky.SkyLink;
import dev.clarity.render.sky.SkyShaderRenderer;
import dev.clarity.render.worldshader.WorldShaderRenderer;
import dev.clarity.script.ScriptManager;
import dev.clarity.server.ClarityServer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Clarity implements ModInitializer {
    public static final String MOD_ID = "clarity";
    public static final String VERSION = "2.1";
    public static final Logger LOGGER = LoggerFactory.getLogger("clarity");
    private static boolean listenersRegistered = false;
    private static Thread shutdownHook;

    public static void removeShutdownHook() {
        Thread thread = shutdownHook;
        if (thread != null) {
            try {
                Runtime.getRuntime().removeShutdownHook(thread);
            } catch (Throwable throwable) {
            }

            shutdownHook = null;
        }
    }

    @Override
    public void onInitialize() {
        System.out.println("[Clarity] ONINIT build=world-particles-1 " + System.nanoTime());
        ClarityConfig.load();
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            ClarityServer.init();
        }

        new Overtick();
        new Triggerbot();
        new AimAssist();
        new KillAura();
        new ShieldBreaker();
        new StunWeb();
        new SprintReset();
        new Criticals();
        new KeepSprint();
        new Piercing();
        new HitSelect();
        new KnockbackDisplacement();
        new Reach();
        new Backtrack();
        new FakeLag();
        new AntiBot();
        new HitSwap();
        new AutoCrystal();
        new AnchorAura();
        new CrystalAura();
        new AutoHitCrystal();
        new AutoAnchor();
        new AutoLunge();
        new AutoTrap();
        new TargetStrafe();
        new AutoMace();
        new AutoElytraMace();
        new MaceKill();
        new CartAssist();
        new AutoXbow();
        new ProjectileFlinger();
        new SpearKill();
        new TPAura();
        new AutoJumpReset();
        new AntiKnockback();
        new AutoClicker();
        new SwordBot();
        new Panic();
        new CustomRotations();
        new Debug();
        new SelfDestruct();
        new DiscordRPC();
        new StreamProof();
        new ServerRotations();
        new Fullbright();
        new Animations();
        new Search();
        new Tracers();
        new Freecam();
        new Nametags();
        new Capes();
        new NoRender();
        new CameraTweaks();
        new ViewModel();
        new HandShaders();
        new SkeletonESP();
        new MainMenu();
        new StorageESP();
        new ItemESP();
        new Chams();
        new Trajectories();
        new HitParticles();
        new HitSounds();
        new HitRing();
        new KillSounds();
        new PlayerTrails();
        new WeaponModels();
        new GothicArms();
        new TotemDolls();
        new SpatialAudio();
        new Minimap();
        new CustomInventory();
        new ArrayList();
        new Ambience();
        new SkyShaders();
        new WorldShaders();
        new ArmorShaders();
        new Cars();
        new Weather();
        new World();
        new StreetLights();
        new Gloss();
        new LowFire();
        new PlayerESP();
        new SmoothCamera();
        new MoveFix();
        new WindCharge();
        new AutoWeb();
        new CartRefill();
        new NoWeb();
        new HUD();
        new TargetHud();
        new Notifications();
        new KeybindList();
        new PotionHud();
        new ArmorHud();
        new MusicPlayer();
        new Lyrics();
        new DynamicIsland();
        new TNTTimer();
        new JumpEffect();
        new NoCameraEffects();
        new Backbling();
        new Hats();
        new TargetESP();
        new Particles();
        new KillEffect();
        new ItemTags();
        new Zoom();
        new Aspect();
        new SkinChanger();
        new PlayerModel();
        new HeadlessKorblox();
        new Emotes();
        new BlockOutline();
        new ProjectileTrails();
        new MotionBlur();
        new Fog();
        new Drugs();
        new CustomCrosshair();
        new CrystalView();
        new CustomHotbar();
        new MoveAnimations();
        new TotemPop();
        new Spill();
        new ChinaHat();
        new Boombox();
        new BoatSkins();
        new FakeSurroundings();
        new ItemPhysics();
        new HandView();
        new Inspect();
        new BpsCounter();
        new ClarityIcon();
        new TextDisplay();
        new FakeFps();
        new Freelook();
        new CustomChat();
        new CustomScoreboard();
        new Sprint();
        new Scaffold();
        new SpinBot();
        new Fly();
        new ElytraJump();
        new FireworkExtender();
        new Speed();
        new HighJump();
        new BoatSpeedModule();
        new GhostBlindModule();
        new InventoryWalk();
        new AntiPowderSnow();
        new AntiHunger();
        new AntiLevitation();
        new NoFall();
        new NoSlow();
        new AntiPush();
        new Step();
        new ReverseStep();
        new Parkour();
        new VClip();
        new Timer();
        new Targets();
        new RightClicker();
        new MLG();
        new Clutch();
        new AutoTool();
        new NoBreakDelay();
        new FastBreak();
        new FastPlace();
        new XCarry();
        new GhostHand();
        new NameProtect();
        new AutoArmour();
        new ChestStealer();
        new FakePlayer();
        new InventoryCleaner();
        new HoverTotem();
        new SilentTotem();
        new SnapTap();
        new NoJumpDelay();
        new ClientSpoofer();
        new CrystalOptimizer();
        new KeyPearl();
        new AutoMend();
        new MiddleClickFriend();
        new AntiGuiClose();
        new AntiCheatDetector();
        new ShulkerBoxView();
        new MouseTweaks();
        new AutoRagebait();
        new Plugins();
        new FlagTrace();
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            try {
                ScriptManager.init();
            } catch (Throwable throwable) {
                LOGGER.error("[Clarity] Scripts could not start", throwable);
            }

            ClarityConfig.pruneStaleBinds();
            ModuleRegistry.syncFromConfig();
        }

        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            ModuleRegistry.registerTickEvent();
            HotbarRenderer.register();
            MultiplayerAccounts.register();
            Friends.init();
        }

        if (!listenersRegistered) {
            listenersRegistered = true;
            if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
                ClientLifecycleEvents.CLIENT_STOPPING.register(
                        (ClientLifecycleEvents.ClientStopping)
                                minecraft -> {
                                    if (!Unload.isUnloaded()) {
                                        ScriptManager.shutdown();
                                        ClarityConfig.flushSync();
                                        Friends.shutdown();
                                        ClarityServer.stop();
                                        ArrayListRenderer.dispose();
                                        HotbarRenderer.dispose();
                                        Gui3DRenderer.dispose();
                                        SkyShaderRenderer.dispose();
                                        SkyLink.dispose();
                                        WorldShaderRenderer.dispose();
                                        SpillRenderer.dispose();
                                        ShaderFogRenderer.dispose();
                                        EnvProbe.dispose();
                                    }
                                });
            }

            shutdownHook =
                    new Thread(
                            () -> {
                                if (!Unload.isUnloaded()) {
                                    ClarityConfig.flushSync();

                                    try {
                                        FriendManager.flushSync();
                                    } catch (Throwable throwable1) {
                                    }

                                    ClarityServer.stop();
                                }
                            },
                            "clarity-shutdown");
            Runtime.getRuntime().addShutdownHook(shutdownHook);
        }
    }

    public static Identifier id(String string) {
        return Identifier.fromNamespaceAndPath("clarity", string);
    }
}
