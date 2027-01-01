package dev.clarity.render.worldfx;

import dev.clarity.render.Shader;
import java.awt.image.BufferedImage;
import java.awt.image.WritableRaster;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.WeakHashMap;
import javax.imageio.ImageIO;
import dev.clarity.Clarity;
import dev.clarity.modules.visual.Backbling;
import dev.clarity.modules.visual.Capes;
import dev.clarity.modules.visual.cosmetics.Attach;
import dev.clarity.render.PoseCapture;
import dev.clarity.render.RawGlStateCapture;
import dev.clarity.render.compat.GlStateManager;
import dev.clarity.util.ClResource;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.system.MemoryUtil;

public final class HeadWrap {
    public static final String CLOTH = "bandana";
    private static final long FORGET = 1000000000L;
    private static final long START = System.nanoTime();
    private static final double HELMET = 0.032;
    private static final Map<Player, HeadWrap.Worn> WORN = new WeakHashMap<>();
    private static int logo = -1;

    private HeadWrap() {}

    public static void draw(
            int i,
            Player player,
            Attach.Frame frame,
            float f,
            float[] g,
            float[] h,
            float j,
            boolean bl) {
        int k = logo();
        if (k != 0) {
            HeadWrap.Worn worn = (HeadWrap.Worn) WORN.get(player);
            if (worn == null || worn.hat != i) {
                WORN.put(player, worn = new HeadWrap.Worn(i));
            }

            long l = System.nanoTime();
            if (l - worn.last > 1000000000L) {
                worn.ties.reset();
                if (worn.tail != null) {
                    worn.tail.reset();
                }
            }

            double d = Minecraft.getInstance().isPaused() ? 0.0 : (l - worn.last) / 1.0E9;
            worn.last = l;
            body(player, worn.body);
            double e = (l - START) / 1.0E9 + worn.phase;
            if (worn.tail != null) {
                worn.tail.step(frame, f, worn.body, null, d, e);
            }

            worn.ties.step(frame, f, worn.body, worn.tail, d, e);
            Vec3 vec3 = ClarityRenderUtils.getCameraPos();
            boolean bl1 =
                    (vec3.x - frame.ox) * frame.fx
                                    + (vec3.y - frame.oy) * frame.fy
                                    + (vec3.z - frame.oz) * frame.fz
                            > 0.0;
            boolean bl2 = bl1 || !bl;
            if (bl2) {
                cloth(worn, vec3, g, h, j, bl);
            }

            CosmeticRender.sdf(
                    "sdfhat",
                    SdfCosmetic.hatVariant(i),
                    box(i, (float) worn.body.helmet),
                    frame,
                    f,
                    g,
                    h,
                    new float[] {(float) worn.body.helmet, bl ? 1.0F : 0.0F, 0.0F, 0.0F},
                    k,
                    j,
                    bl);
            if (!bl2) {
                cloth(worn, vec3, g, h, j, bl);
            }
        }
    }

    private static float[] box(int i, float f) {
        float[] g = (float[]) SdfCosmetic.hatBox(i).clone();
        g[3] += f;
        g[4] += f;
        g[5] += f;
        return g;
    }

    private static void cloth(
            HeadWrap.Worn worn, Vec3 vec3, float[] f, float[] g, float h, boolean bl) {
        cloth(vec3, f, g, h, bl, worn.tail != null, worn.tail, worn.ties);
    }

    static void cloth(
            Vec3 vec3,
            float[] f,
            float[] g,
            float h,
            boolean bl,
            boolean bl1,
            ClothStrips... clothStrips) {
        float[] i = CosmeticRender.sun();
        float j = CosmeticRender.fullbright ? 1.0F : CosmeticRender.day();
        WorldFx.begin();

        for (ClothStrips clothStrips1 : clothStrips) {
            if (clothStrips1 != null) {
                clothStrips1.build(WorldFx::vertex, vec3.x, vec3.y, vec3.z);
            }
        }

        WorldFx.flush(
                "bandana",
                bl,
                true,
                shader -> {
                    shader.setUniform3f("uC1", f[0], f[1], f[2]);
                    shader.setUniform3f("uC2", g[0], g[1], g[2]);
                    shader.setUniform3f("uSun", i[0], i[1], i[2]);
                    shader.setUniform1f("uDay", j);
                    shader.setUniform1f("uOpacity", h);
                    shader.setUniform1f("uSatin", bl1 ? 1.0F : 0.0F);
                });
    }

    private static void body(Player player, ClothStrips.Body body) {
        body.posed = PoseCapture.body(player, body.boxes);
        ItemStack itemStack = player.getItemBySlot(EquipmentSlot.CHEST);
        double d = itemStack.isEmpty() ? 0.014 : (itemStack.is(Items.ELYTRA) ? 0.13 : 0.075);
        if (player == Minecraft.getInstance().player
                && Capes.INSTANCE != null
                && Capes.INSTANCE.isEnabled()) {
            d = Math.max(d, 0.075);
        }

        if (Backbling.wearsBackpack(player)) {
            d = Math.max(d, itemStack.isEmpty() ? 0.2 : 0.245);
        }

        body.backPad = d;
        body.helmet = player.getItemBySlot(EquipmentSlot.HEAD).isEmpty() ? 0.0 : 0.032;
        body.ground = player.onGround() ? player.getY() : Double.NEGATIVE_INFINITY;
    }

    static int logo() {
        if (logo >= 0) {
            return logo;
        }

        logo = 0;
        ByteBuffer byteBuffer = null;

        try (InputStream inputStream = ClResource.stream(HeadWrap.class, "/assets/clarity/textures/fx/bandana_logo.png")) {
            BufferedImage bufferedImage = ImageIO.read(inputStream);
            int i = bufferedImage.getWidth();
            int j = bufferedImage.getHeight();
            byteBuffer = MemoryUtil.memAlloc(i * j);
            WritableRaster writableRaster = bufferedImage.getRaster();

            for (int k = 0; k < j; k++) {
                for (int l = 0; l < i; l++) {
                    byteBuffer.put((byte) writableRaster.getSample(l, k, 0));
                }
            }

            byteBuffer.flip();

            try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                int m = GL11.glGenTextures();
                GlStateManager._activeTexture(33984);
                GlStateManager._bindTexture(m);
                GL15.glBindBuffer(35052, 0);
                GL11.glPixelStorei(3317, 1);
                GL11.glPixelStorei(3314, 0);
                GL11.glPixelStorei(3315, 0);
                GL11.glPixelStorei(3316, 0);
                GL11.glTexParameteri(3553, 33085, 0);
                GL11.glTexImage2D(3553, 0, 33321, i, j, 0, 6403, 5121, byteBuffer);
                logo = m;
            }
        } catch (Throwable throwable1) {
            Clarity.LOGGER.warn("[Clarity] bandana logo failed to load", throwable1);
        } finally {
            if (byteBuffer != null) {
                MemoryUtil.memFree(byteBuffer);
            }
        }

        return logo;
    }

    private static final class Worn {
        final int hat;
        final ClothStrips ties;
        final ClothStrips tail;
        final ClothStrips.Body body = new ClothStrips.Body();
        final double phase = Math.random() * 100.0;
        long last;

        Worn(int i) {
            this.hat = i;
            boolean bl = i == 3;
            this.ties = new ClothStrips(bl ? ClothStrips.DURAG_TIES : ClothStrips.BANDANA_TIES);
            this.tail = bl ? new ClothStrips(ClothStrips.DURAG_TAIL) : null;
        }
    }
}
