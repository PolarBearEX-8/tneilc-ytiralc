package dev.clarity.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;
import dev.clarity.compat.BridgeTexture;
import dev.clarity.compat.GlTextures;
import dev.clarity.compat.Textures;
import dev.clarity.modules.visual.CustomScoreboard;
import dev.clarity.render.compat.GlStateManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.network.chat.numbers.NumberFormat;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.resources.Identifier;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL30;

public final class ScoreboardCover {
    private static final Identifier TEX_ID = Identifier.fromNamespaceAndPath("clarity", "scoreboard_cover");
    private static final Comparator<PlayerScoreEntry> ORDER =
            Comparator.comparing(PlayerScoreEntry::value)
                    .reversed()
                    .thenComparing(PlayerScoreEntry::owner, String.CASE_INSENSITIVE_ORDER);
    private static final int MARGIN = 6;
    private static int tex = 0;
    private static int fbo = 0;
    private static int texW = 0;
    private static int texH = 0;
    private static boolean failed;
    private static Runnable pending;
    private static boolean armed;
    private static int gx;
    private static int gy;
    private static int gw;
    private static int gh;
    private static int sx0;
    private static int sy0;
    private static int sx1;
    private static int sy1;

    private ScoreboardCover() {}

    public static boolean letVanillaDraw() {
        return !failed && CustomScoreboard.active() && StreamProofOverlay.scoreboardSplitActive();
    }

    public static boolean beforeVanilla(Objective objective) {
        armed = false;

        try {
            armed = measure(objective);
        } catch (Throwable throwable) {
            failed = true;
        }

        return armed;
    }

    public static void afterVanilla(GuiGraphicsExtractor guiGraphicsExtractor) {
        if (armed) {
            armed = false;

            try {
                int i = sx1 - sx0;
                int j = sy1 - sy0;
                if (!ensure(i, j)) {
                    return;
                }

                int k = sx0;
                int l = sy0;
                int m = sx1;
                int n = sy1;
                pending = () -> paint(i, j, k, l, m, n);
                guiGraphicsExtractor.blit(
                        GuiPipeline.TEXTURED_PREMULTIPLIED_ALPHA,
                        TEX_ID,
                        gx,
                        gy,
                        0.0F,
                        j,
                        gw,
                        gh,
                        i,
                        -j,
                        texW,
                        texH);
            } catch (Throwable throwable) {
                failed = true;
                pending = null;
            }
        }
    }

    public static boolean hasDeferred() {
        return pending != null;
    }

    public static void dropDeferred() {
        pending = null;
        armed = false;
    }

    public static void renderDeferred() {
        Runnable runnable = pending;
        pending = null;
        if (runnable != null) {
            try {
                runnable.run();
            } catch (Throwable throwable) {
                failed = true;
                throw throwable;
            }
        }
    }

    public static void blankForCapture() {
        if (fbo != 0 && texW != 0) {
            try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                GL30.glBindFramebuffer(36160, fbo);
                GL11.glDrawBuffer(36064);
                GlStateManager._viewport(0, 0, texW, texH);
                GL11.glDisable(3089);
                GL11.glColorMask(true, true, true, true);
                GL11.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
                GL11.glClear(16384);
            }
        }
    }

    private static void paint(int i, int j, int k, int l, int m, int n) {
        try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
            GL30.glBindFramebuffer(36160, fbo);
            GL11.glDrawBuffer(36064);
            GlStateManager._viewport(0, 0, texW, texH);
            GL11.glDisable(3089);
            GL11.glColorMask(true, true, true, true);
            GL11.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
            GL11.glClear(16384);
            StreamProofOverlay.copyWorldPatch(fbo, 0, 0, i, j, k, l, m, n);
        }
    }

    private static boolean measure(Objective objective) {
        Minecraft minecraft = Minecraft.getInstance();
        Font font = minecraft.font;
        if (objective != null && font != null) {
            Scoreboard scoreboard = objective.getScoreboard();
            NumberFormat numberFormat =
                    objective.numberFormatOrDefault(StyledFormat.SIDEBAR_DEFAULT);
            List<PlayerScoreEntry> list =
                    scoreboard.listPlayerScores(objective).stream()
                            .filter(playerScoreEntry1 -> !playerScoreEntry1.isHidden())
                            .sorted(ORDER)
                            .limit(15L)
                            .toList();
            int i = font.width(objective.getDisplayName());
            int j = font.width(": ");

            for (var playerScoreEntry : (Iterable<PlayerScoreEntry>) list) {
                PlayerTeam playerTeam = scoreboard.getPlayersTeam(playerScoreEntry.owner());
                int k =
                        font.width(
                                PlayerTeam.formatNameForTeam(
                                        playerTeam, playerScoreEntry.ownerName()));
                int l = font.width(playerScoreEntry.formatValue(numberFormat));
                i = Math.max(i, k + (l > 0 ? j + l : 0));
            }

            int s = minecraft.getWindow().getGuiScaledWidth();
            int t = minecraft.getWindow().getGuiScaledHeight();
            int u = minecraft.getWindow().getWidth();
            int v = minecraft.getWindow().getHeight();
            if (s > 0 && t > 0 && u > 0 && v > 0) {
                int w = list.size() * 9;
                int m = t / 2 + w / 3;
                int n = s - i - 3 - 2;
                int o = Math.max(0, n - 6);
                int p = s;
                int q = Math.max(0, m - w - 10 - 6);
                int r = Math.min(t, m + 6);
                if (p > o && r > q) {
                    gx = o;
                    gy = q;
                    gw = p - o;
                    gh = r - q;
                    sx0 = Math.max(0, Math.round((float) o * u / s));
                    sx1 = Math.min(u, Math.round((float) p * u / s));
                    sy1 = Math.min(v, v - Math.round((float) q * v / t));
                    sy0 = Math.max(0, v - Math.round((float) r * v / t));
                    return sx1 > sx0 && sy1 > sy0;
                } else {
                    return false;
                }
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private static boolean ensure(int i, int j) {
        if (i <= 0 || j <= 0) {
            return false;
        }

        if (tex != 0 && i <= texW && j <= texH) {
            return true;
        }

        int k = Math.max(i, texW);
        int l = Math.max(j, texH);
        if (tex == 0) {
            tex = GL11.glGenTextures();
        }

        GlStateManager._activeTexture(33984);
        int m = GL11.glGetInteger(32873);
        GlStateManager._bindTexture(tex);
        GL11.glTexParameteri(3553, 10241, 9728);
        GL11.glTexParameteri(3553, 10240, 9728);
        GL11.glTexParameteri(3553, 33085, 0);
        int n = GL11.glGetInteger(35055);
        GL15.glBindBuffer(35052, 0);
        GL11.glTexImage2D(3553, 0, 32856, k, l, 0, 6408, 5121, (ByteBuffer) null);
        GL15.glBindBuffer(35052, n);
        GlStateManager._bindTexture(m);
        if (fbo == 0) {
            fbo = GL30.glGenFramebuffers();
        }

        int o = GL11.glGetInteger(36006);
        GL30.glBindFramebuffer(36160, fbo);
        GL30.glFramebufferTexture2D(36160, 36064, 3553, tex, 0);
        boolean bl = GL30.glCheckFramebufferStatus(36160) == 36053;
        GL30.glBindFramebuffer(36160, o);
        if (!bl) {
            return false;
        }

        texW = k;
        texH = l;
        GpuTexture gpuTexture = GlTextures.wrap("clarity-scoreboard-cover", tex, k, l);
        GpuTextureView gpuTextureView = RenderSystem.getDevice().createTextureView(gpuTexture);
        GpuSampler gpuSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
        Textures.register(TEX_ID, new BridgeTexture(gpuTexture, gpuTextureView, gpuSampler));
        return true;
    }
}
