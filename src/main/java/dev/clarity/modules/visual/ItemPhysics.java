package dev.clarity.modules.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.visual.itemphysics.ItemBody;
import dev.clarity.util.AccessorCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public class ItemPhysics extends ModuleBase {
    public static ItemPhysics INSTANCE;
    private static final Map<ItemEntity, ItemBody> bodies = new WeakHashMap<>();
    private static final Map<ItemEntityRenderState, float[]> STATE = new WeakHashMap<>();
    private static final ItemBody TMP = new ItemBody();
    private static final Quaternionf QUAT = new Quaternionf();
    private static final Random RND = new Random();

    public ItemPhysics() {
        super("Item Physics", "Visual");
        INSTANCE = this;
    }

    public static boolean active() {
        return INSTANCE != null && INSTANCE.isEnabled();
    }

    @Override
    public void onDisable() {
        bodies.clear();
        STATE.clear();
    }

    private static float[] slot(ItemEntityRenderState itemEntityRenderState) {
        float[] f = (float[]) STATE.get(itemEntityRenderState);
        if (f == null) {
            f = new float[] {0.0F, 0.0F, 0.0F, 1.0F, 0.0F};
            STATE.put(itemEntityRenderState, f);
        }

        return f;
    }

    public static void extract(ItemEntity itemEntity, ItemEntityRenderState itemEntityRenderState) {
        float[] f = slot(itemEntityRenderState);
        if (!active()) {
            f[0] = 0.0F;
            f[1] = 0.0F;
            f[2] = 0.0F;
            f[3] = 1.0F;
            f[4] = 0.0F;
        } else {
            Minecraft minecraft = Minecraft.getInstance();
            boolean bl = !itemEntityRenderState.item.usesBlockLight();
            float g = clamp((Float) INSTANCE.getSetting("Rotation Speed", 1.0F), 0.1F, 3.0F);
            float h = clamp((Float) INSTANCE.getSetting("Settle Bounce", 0.5F), 0.0F, 1.0F);
            boolean bl1 = itemEntity.onGround();
            boolean bl2 = itemEntity.isInWater() || itemEntity.isInLava();
            ItemBody itemBody = bodies.computeIfAbsent(itemEntity, itemEntity1 -> new ItemBody());
            long l = System.nanoTime();
            if (!itemBody.init) {
                itemBody.start(
                        bl1,
                        bl,
                        (float) (itemEntityRenderState.seed % 100000L) * 0.013F
                                + itemEntity.getId() * 0.37F,
                        g);
                itemBody.last = l;
            }

            float i = Math.min(0.05F, (float) (l - itemBody.last) / 1.0E9F);
            itemBody.last = l;
            if (minecraft.isPaused()) {
                i = 0.0F;
            }

            Vec3 vec3 = itemEntity.getDeltaMovement();
            float j = (float) (vec3.length() * 20.0);
            if (bl2) {
                bl1 = true;
            }

            itemBody.step(i, bl, bl1, bl2, j, g, 0.95F - 0.7F * h);
            f[0] = itemBody.q[0];
            f[1] = itemBody.q[1];
            f[2] = itemBody.q[2];
            f[3] = itemBody.q[3];
            f[4] = 1.0F;
        }
    }

    public static boolean submit(
            ItemEntityRenderState itemEntityRenderState,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector) {
        if (active() && !itemEntityRenderState.item.isEmpty()) {
            float[] f = (float[]) STATE.get(itemEntityRenderState);
            if (f != null && f[4] != 0.0F) {
                ItemTransform itemTransform =
                        AccessorCompat.itemTransform(
                                AccessorCompat.firstLayer(itemEntityRenderState.item));
                if (itemTransform == null) {
                    return false;
                }

                float g = itemTransform.scale().x();
                float h = itemTransform.scale().y();
                float i = itemTransform.scale().z();
                float j = itemTransform.translation().x();
                float k = itemTransform.translation().y();
                float l = itemTransform.translation().z();
                boolean bl = !itemEntityRenderState.item.usesBlockLight();
                int m = copies(itemEntityRenderState.count);
                float n = 0.09375F * i;
                float o = 0.5F * g;
                float p = 0.5F * h;
                float q = bl ? 0.03125F * i + (m - 1) * n * 0.5F : 0.5F * i;
                ItemBody itemBody = TMP;
                itemBody.q[0] = f[0];
                itemBody.q[1] = f[1];
                itemBody.q[2] = f[2];
                itemBody.q[3] = f[3];
                float r = itemBody.support(o, p, q) + 0.004F;
                poseStack.pushPose();
                poseStack.translate(0.0F, r, 0.0F);
                poseStack.rotate(
                        QUAT.set(itemBody.q[0], itemBody.q[1], itemBody.q[2], itemBody.q[3]));
                poseStack.translate(-j, -k, -l);
                RND.setSeed(itemEntityRenderState.seed);
                Random random = RND;

                for (int s = 0; s < m; s++) {
                    poseStack.pushPose();
                    if (bl) {
                        poseStack.translate(0.0F, 0.0F, (s - (m - 1) * 0.5F) * n);
                    } else if (s > 0) {
                        poseStack.translate(
                                (random.nextFloat() * 2.0F - 1.0F) * 0.15F * g,
                                (random.nextFloat() * 2.0F - 1.0F) * 0.15F * h,
                                (random.nextFloat() * 2.0F - 1.0F) * 0.15F * i);
                    }

                    itemEntityRenderState.item.submit(
                            poseStack,
                            submitNodeCollector,
                            itemEntityRenderState.lightCoords,
                            OverlayTexture.NO_OVERLAY,
                            itemEntityRenderState.outlineColor);
                    poseStack.popPose();
                }

                poseStack.popPose();
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private static int copies(int i) {
        if (i > 48) {
            return 5;
        } else if (i > 32) {
            return 4;
        } else if (i > 16) {
            return 3;
        } else {
            return i > 1 ? 2 : 1;
        }
    }

    private static float clamp(float f, float g, float h) {
        return f < g ? g : (f > h ? h : f);
    }
}
