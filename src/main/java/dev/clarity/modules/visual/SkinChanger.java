package dev.clarity.modules.visual;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.services.ProfileResult;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import dev.clarity.Clarity;
import dev.clarity.compat.DynamicTexture;
import dev.clarity.compat.Textures;
import dev.clarity.config.ClarityConfig;
import dev.clarity.config.ConfigFiles;
import dev.clarity.modules.ModuleBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.ClientAsset.ResourceTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;

public class SkinChanger extends ModuleBase {
    public static volatile SkinChanger INSTANCE;
    private static final Map<String, Identifier> TEXTURE_CACHE = new ConcurrentHashMap<>();
    private static final Map<String, PlayerSkin> REMOTE = new ConcurrentHashMap<>();
    private static final Set<String> PENDING = ConcurrentHashMap.newKeySet();
    private static final Map<String, Long> FAILED_AT = new ConcurrentHashMap<>();
    private volatile Identifier activeTexture;
    private volatile String loadedSkinId = "";
    private int ticks = 0;
    private int retryAt = 0;
    private static volatile String lastError = "";

    public SkinChanger() {
        super("Skin Changer", "Visual");
        INSTANCE = this;
    }

    @Override
    public void onEnable() {
        this.loadedSkinId = "";
        this.retryAt = 0;
    }

    @Override
    public void onDisable() {
        this.activeTexture = null;
        this.loadedSkinId = "";
    }

    @Override
    public void onTick() {
        this.ticks++;
        String string = getSkinId();
        boolean bl = string.startsWith("custom_") || string.startsWith("file:");
        boolean bl1 = bl && this.activeTexture == null && string.equals(this.loadedSkinId);
        if (!string.equals(this.loadedSkinId) || bl1 && this.ticks >= this.retryAt) {
            this.loadedSkinId = string;
            this.activeTexture = null;
            if (bl) {
                try {
                    this.loadCustomSkin(string);
                } catch (Throwable throwable) {
                }

                if (this.activeTexture == null) {
                    this.retryAt = this.ticks + 40;
                }
            }
        }

        String string1 = copyPlayerName();
        if (!string1.isEmpty()) {
            requestRemote(string1);
        }
    }

    public static PlayerSkin override(PlayerSkin playerSkin) {
        SkinChanger skinChanger = INSTANCE;
        if (skinChanger != null && skinChanger.isEnabled() && playerSkin != null) {
            String string = copyPlayerName();
            if (!string.isEmpty()) {
                PlayerSkin playerSkin1 = skinChanger.copiedSkin(string);
                if (playerSkin1 != null) {
                    return playerSkin1;
                }
            }

            String string1 = getSkinId();
            if ("default".equals(string1)) {
                return DefaultPlayerSkin.getDefaultSkin();
            }

            Identifier identifier = skinChanger.activeTexture;
            if (identifier == null) {
                return null;
            }

            ResourceTexture resourceTexture = new ResourceTexture(identifier, identifier);
            return new PlayerSkin(
                    resourceTexture,
                    playerSkin.cape(),
                    playerSkin.elytra(),
                    skinChanger.modelFor(playerSkin.model()),
                    playerSkin.secure());
        } else {
            return null;
        }
    }

    private PlayerSkin copiedSkin(String string) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null && minecraft.getConnection() != null) {
            PlayerInfo playerInfo = minecraft.getConnection().getPlayerInfo(string);
            if (playerInfo != null
                    && minecraft.player != null
                    && !playerInfo.getProfile().id().equals(minecraft.player.getUUID())) {
                PlayerSkin playerSkin = playerInfo.getSkin();
                if (playerSkin != null) {
                    return playerSkin;
                }
            }
        }

        return (PlayerSkin) REMOTE.get(string.toLowerCase(Locale.ROOT));
    }

    public static PlayerSkin byName(String string) {
        PlayerSkin playerSkin = (PlayerSkin) REMOTE.get(string.toLowerCase(Locale.ROOT));
        if (playerSkin == null) {
            requestRemote(string);
        }

        return playerSkin;
    }

    private static void requestRemote(String string) {
        String string1 = string.toLowerCase(Locale.ROOT);
        if (!REMOTE.containsKey(string1) && PENDING.add(string1)) {
            Long long_ = (Long) FAILED_AT.get(string1);
            if (long_ != null && System.currentTimeMillis() - long_ < 30000L) {
                PENDING.remove(string1);
            } else {
                Thread thread =
                        new Thread(
                                () -> {
                                    try {
                                        Minecraft minecraft = Minecraft.getInstance();
                                        Optional<GameProfile> optional =
                                                minecraft
                                                        .services()
                                                        .profileResolver()
                                                        .fetchByName(string);
                                        if (!(optional.orElse(null)
                                                instanceof GameProfile gameProfile)) {
                                            throw new IllegalStateException("no such player");
                                        }

                                        UUID uUID = gameProfile.id();
                                        GameProfile gameProfile1 = gameProfile;

                                        try {
                                            ProfileResult profileResult =
                                                    minecraft
                                                            .services()
                                                            .sessionService()
                                                            .fetchProfile(uUID, true);
                                            if (profileResult != null
                                                    && profileResult.profile() != null) {
                                                gameProfile1 = profileResult.profile();
                                            }
                                        } catch (Throwable throwable) {
                                        }

                                        Object object =
                                                minecraft.getSkinManager().get(gameProfile1).get();
                                        PlayerSkin playerSkin = null;
                                        if (object instanceof Optional optional1
                                                && optional1.orElse(null)
                                                        instanceof PlayerSkin playerSkin1) {
                                            playerSkin = playerSkin1;
                                        } else if (object instanceof PlayerSkin playerSkin2) {
                                            playerSkin = playerSkin2;
                                        }

                                        if (playerSkin == null) {
                                            throw new IllegalStateException("no skin");
                                        }

                                        REMOTE.put(string1, playerSkin);
                                    } catch (Throwable throwable1) {
                                        FAILED_AT.put(string1, System.currentTimeMillis());
                                    } finally {
                                        PENDING.remove(string1);
                                    }
                                },
                                "clarity-skin-fetch");
                thread.setDaemon(true);
                thread.start();
            }
        }
    }

    public static int[] pngSize(byte[] b) {
        if (b == null || b.length < 24) {
            return null;
        } else if ((b[0] & 255) == 137 && b[1] == 80 && b[2] == 78 && b[3] == 71) {
            int i = (b[16] & 255) << 24 | (b[17] & 255) << 16 | (b[18] & 255) << 8 | b[19] & 255;
            int j = (b[20] & 255) << 24 | (b[21] & 255) << 16 | (b[22] & 255) << 8 | b[23] & 255;
            return new int[] {i, j};
        } else {
            return null;
        }
    }

    public static String lastError() {
        return lastError;
    }

    private void fail(String string) {
        if (!string.equals(lastError)) {
            lastError = string;

            try {
                Minecraft minecraft = Minecraft.getInstance();
                if (minecraft.player != null) {
                    LocalPlayer localPlayer = minecraft.player;
                    String string1 = String.valueOf(string);
                    localPlayer.sendSystemMessage(Component.literal("§c[Clarity] Skin Changer: " + string1));
                }
            } catch (Throwable throwable) {
            }
        }
    }

    private void loadCustomSkin(String string) {
        Identifier identifier = (Identifier) TEXTURE_CACHE.get(string);
        if (identifier != null) {
            this.activeTexture = identifier;
        } else {
            byte[] b;
            if (string.startsWith("file:")) {
                Path path = ConfigFiles.skinsDir().resolve(string.substring(5)).normalize();
                if (!path.startsWith(ConfigFiles.skinsDir()) || !Files.isRegularFile(path)) {
                    String string3 = String.valueOf(string.substring(5));
                    this.fail("skin file " + string3 + " is gone");
                    return;
                }

                try {
                    b = Files.readAllBytes(path);
                } catch (IOException iOException) {
                    String string4 = String.valueOf(string.substring(5));
                    this.fail("couldn't read " + string4);
                    return;
                }
            } else {
                String string6 = ClarityConfig.getCustomSkinUrl(string);
                if (string6 == null || string6.isEmpty()) {
                    this.fail("that skin isn't saved any more, pick it again");
                    return;
                }

                String string1 =
                        string6.contains(",")
                                ? string6.substring(string6.indexOf(44) + 1)
                                : string6;

                try {
                    b = Base64.getDecoder().decode(string1.trim());
                } catch (IllegalArgumentException illegalArgumentException) {
                    this.fail("that skin's data is damaged");
                    return;
                }
            }

            int[] i = pngSize(b);
            if (i == null) {
                this.fail("that file isn't a PNG");
            } else if (i[0] == 64 && (i[1] == 64 || i[1] == 32)) {
                try (ByteArrayInputStream byteArrayInputStream = new ByteArrayInputStream(b)) {
                    NativeImage nativeImage = NativeImage.read(byteArrayInputStream);
                    if (nativeImage.getHeight() == 32 && nativeImage.getWidth() == 64) {
                        nativeImage = upgradeLegacy(nativeImage);
                    }

                    String string2 =
                            string.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_./-]", "_");
                    String string5 = String.valueOf(string2);
                    Identifier identifier1 = Clarity.id("skins/" + string5);
                    DynamicTexture dynamicTexture =
                            new DynamicTexture(
                                    () -> {
                                        String string8 = String.valueOf(string);
                                        return string8 + "_custom_skin";
                                    },
                                    nativeImage);
                    Textures.register(identifier1, dynamicTexture);
                    TEXTURE_CACHE.put(string, identifier1);
                    this.activeTexture = identifier1;
                    lastError = "";
                } catch (Throwable throwable) {
                    this.fail("couldn't load that skin");
                }
            } else {
                this.fail("skins must be 64x64 or 64x32");
            }
        }
    }

    private static NativeImage upgradeLegacy(NativeImage nativeImage) {
        NativeImage nativeImage1 = new NativeImage(64, 64, true);

        for (int i = 0; i < 32; i++) {
            for (int j = 0; j < 64; j++) {
                nativeImage1.setPixel(j, i, nativeImage.getPixel(j, i));
            }
        }

        copyMirrored(nativeImage1, 4, 16, 20, 48, 4, 4);
        copyMirrored(nativeImage1, 8, 16, 24, 48, 4, 4);
        copyMirrored(nativeImage1, 0, 20, 24, 52, 4, 12);
        copyMirrored(nativeImage1, 4, 20, 20, 52, 4, 12);
        copyMirrored(nativeImage1, 8, 20, 16, 52, 4, 12);
        copyMirrored(nativeImage1, 12, 20, 28, 52, 4, 12);
        copyMirrored(nativeImage1, 44, 16, 36, 48, 4, 4);
        copyMirrored(nativeImage1, 48, 16, 40, 48, 4, 4);
        copyMirrored(nativeImage1, 40, 20, 40, 52, 4, 12);
        copyMirrored(nativeImage1, 44, 20, 36, 52, 4, 12);
        copyMirrored(nativeImage1, 48, 20, 32, 52, 4, 12);
        copyMirrored(nativeImage1, 52, 20, 44, 52, 4, 12);
        nativeImage.close();
        return nativeImage1;
    }

    private static void copyMirrored(
            NativeImage nativeImage, int i, int j, int k, int l, int m, int n) {
        for (int o = 0; o < n; o++) {
            for (int p = 0; p < m; p++) {
                nativeImage.setPixel(k + m - 1 - p, l + o, nativeImage.getPixel(i + p, j + o));
            }
        }
    }

    private PlayerModelType modelFor(PlayerModelType playerModelType) {
        String string = (String) this.getSetting("Model", "Auto");
        if ("Slim".equals(string)) {
            return PlayerModelType.SLIM;
        } else {
            return "Wide".equals(string) ? PlayerModelType.WIDE : playerModelType;
        }
    }

    public static boolean isActive() {
        return INSTANCE != null && INSTANCE.isEnabled();
    }

    public Identifier getActiveTexture() {
        return this.activeTexture;
    }

    public static String getSkinId() {
        if (INSTANCE == null) {
            return "none";
        }

        Object object = INSTANCE.getSetting("Skin", "none");
        return object != null ? object.toString() : "none";
    }

    public static String copyPlayerName() {
        if (INSTANCE == null) {
            return "";
        }

        String string = (String) INSTANCE.getSetting("Copy Player", "");
        return string == null ? "" : string.trim();
    }

    public static void invalidateCache(String string) {
        TEXTURE_CACHE.remove(string);
    }
}
