package dev.clarity.modules.visual;

import java.util.ArrayList;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.List;
import dev.clarity.WorldRenderEvent;
import dev.clarity.modules.ModuleBase;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.render.StreamProofOverlay;
import dev.clarity.render.glow.GlowBoxes;
import dev.clarity.util.ClarityRenderUtils;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrewingStandBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.DropperBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

public class StorageESP extends ModuleBase {
    public static StorageESP INSTANCE;
    private static final int RESCAN_INTERVAL = 20;
    private final WorldRenderEvent.Listener renderListener = this::onWorldRender;
    private boolean listenerRegistered = false;
    private int tickCounter = 0;
    private List<ClarityRenderUtils.ESPEntry> cached = List.of();
    private final List<Vec3> tracerTargets = new ArrayList<>();
    private int cachedTracerArgb = -1;

    public StorageESP() {
        super("Storage ESP", "Visual");
        INSTANCE = this;
        if (this.isEnabled()) {
            this.registerListener();
        }
    }

    @Override
    public void onEnable() {
        this.registerListener();
        this.tickCounter = 0;
        this.cached = List.of();
        this.tracerTargets.clear();
    }

    @Override
    public void onDisable() {
        this.unregisterListener();
        this.cached = List.of();
        this.tracerTargets.clear();
    }

    private void registerListener() {
        if (!this.listenerRegistered) {
            this.listenerRegistered = true;
            WorldRenderEvent.register(this.renderListener);
        }
    }

    private void unregisterListener() {
        if (this.listenerRegistered) {
            this.listenerRegistered = false;
            WorldRenderEvent.unregister(this.renderListener);
        }
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null && minecraft.level != null && minecraft.player != null) {
            if (++this.tickCounter >= 20) {
                this.tickCounter = 0;
                this.rescan(minecraft);
            }
        }
    }

    private void rescan(Minecraft minecraft) {
        double d = getMaxDistance();
        float f = getFillOpacity();
        float g = getOutlineOpacity();
        int i = resolveColor("Chest Color", -19712, false);
        int j = resolveColor("Shulker Color", -5157889, true);
        int k = resolveColor("Furnace Color", -36797, true);
        int l = resolveColor("Other Color", -11549705, true);
        boolean bl = (Boolean) this.getSetting("Chests", true);
        boolean bl1 = (Boolean) this.getSetting("Shulkers", true);
        boolean bl2 = (Boolean) this.getSetting("Furnaces", true);
        boolean bl3 = (Boolean) this.getSetting("Other", true);
        Vec3 vec3 = ClarityRenderUtils.getCameraPos();
        int m = Math.min((Integer) minecraft.options.renderDistance().get(), 24);
        ChunkPos chunkPos = minecraft.player.chunkPosition();
        ArrayList<ClarityRenderUtils.ESPEntry> arrayList = new ArrayList<>();
        ArrayList<Vec3> arrayList1 = new ArrayList<>();
        int n = 0;
        int o = 0;

        for (int p = -m; p <= m; p++) {
            label109:
            for (int q = -m; q <= m; q++) {
                int r = chunkPos.x() + p;
                int s = chunkPos.z() + q;
                if (minecraft.level.hasChunk(r, s)) {
                    LevelChunk levelChunk = minecraft.level.getChunk(r, s);
                    Iterator<BlockEntity> iterator = levelChunk.getBlockEntities().values().iterator();

                    while (true) {
                        BlockEntity blockEntity;
                        int t;
                        while (true) {
                            if (!iterator.hasNext()) {
                                continue label109;
                            }

                            blockEntity = (BlockEntity) iterator.next();
                            if (!(blockEntity instanceof ChestBlockEntity)
                                    && !(blockEntity instanceof BarrelBlockEntity)
                                    && !(blockEntity instanceof EnderChestBlockEntity)) {
                                if (blockEntity instanceof ShulkerBoxBlockEntity) {
                                    if (bl1) {
                                        t = j;
                                        break;
                                    }
                                } else if (blockEntity instanceof AbstractFurnaceBlockEntity) {
                                    if (bl2) {
                                        t = k;
                                        break;
                                    }
                                } else if ((blockEntity instanceof HopperBlockEntity
                                                || blockEntity instanceof DispenserBlockEntity
                                                || blockEntity instanceof DropperBlockEntity
                                                || blockEntity instanceof BrewingStandBlockEntity)
                                        && bl3) {
                                    t = l;
                                    break;
                                }
                            } else if (bl) {
                                t = i;
                                break;
                            }
                        }

                        BlockPos blockPos = blockEntity.getBlockPos();
                        Vec3 vec31 =
                                new Vec3(
                                        blockPos.getX() + 0.5,
                                        blockPos.getY() + 0.5,
                                        blockPos.getZ() + 0.5);
                        if (!(d > 0.5) || !(vec3.distanceTo(vec31) > d)) {
                            int u = argb(t, g);
                            boolean bl4 = false;

                            try {
                                VoxelShape voxelShape =
                                        minecraft
                                                .level
                                                .getBlockState(blockPos)
                                                .getShape(minecraft.level, blockPos);
                                if (!voxelShape.isEmpty()) {
                                    for (AABB aABB : voxelShape.toAabbs()) {
                                        arrayList.add(
                                                new ClarityRenderUtils.ESPEntry(
                                                        aABB.move(
                                                                blockPos.getX(),
                                                                blockPos.getY(),
                                                                blockPos.getZ()),
                                                        u));
                                        bl4 = true;
                                    }
                                }
                            } catch (Throwable throwable) {
                            }

                            if (!bl4) {
                                arrayList.add(
                                        new ClarityRenderUtils.ESPEntry(
                                                new AABB(
                                                        blockPos.getX() + 0.0625,
                                                        blockPos.getY(),
                                                        blockPos.getZ() + 0.0625,
                                                        blockPos.getX() + 0.9375,
                                                        blockPos.getY() + 0.875,
                                                        blockPos.getZ() + 0.9375),
                                                u));
                            }

                            if (showTracers()) {
                                n = argb(t, 1.0F);
                                arrayList1.add(vec31);
                                o++;
                            }
                        }
                    }
                }
            }
        }

        this.cached = arrayList;
        this.tracerTargets.clear();
        this.tracerTargets.addAll(arrayList1);
        this.cachedTracerArgb = n;
    }

    private void onWorldRender(PoseStack poseStack, float f) {
        if (this.isEnabled()) {
            if (!this.cached.isEmpty() || !this.tracerTargets.isEmpty()) {
                boolean bl = isThroughWalls();
                boolean bl1 = getFillEnabled();
                boolean bl2 = getOutlineEnabled();
                float g = getOutlineThickness();
                int i = argb(resolveColor("Fill Color", -1, false), getFillOpacity());
                Minecraft minecraft = Minecraft.getInstance();
                RenderTarget renderTarget =
                        minecraft != null ? minecraft.gameRenderer.mainRenderTarget() : null;
                boolean bl3 =
                        isStreamProof()
                                && renderTarget != null
                                && StreamProofOverlay.bindWorldLayer(renderTarget);
                String string = (String) INSTANCE.getSetting("Style", "Shader Glow");
                if (!this.cached.isEmpty() && !"Box".equals(string)) {
                    boolean bl4 = "Shader Outline".equals(string);
                    GlowBoxes.begin();

                    for (var eSPEntry :
                            (Iterable<ClarityRenderUtils.ESPEntry>) this.cached) {
                        AABB aABB = eSPEntry.box();
                        double d = 0.003;
                        GlowBoxes.box(
                                aABB.minX - d,
                                aABB.minY - d,
                                aABB.minZ - d,
                                aABB.maxX + d,
                                aABB.maxY + d,
                                aABB.maxZ + d,
                                eSPEntry.argb() & 16777215,
                                1.0F,
                                bl);
                    }

                    GlowBoxes.draw(
                            bl4
                                    ? new GlowBoxes.Style(
                                            3.0F, 0.35F, bl1 ? getFillOpacity() : 0.08F, true)
                                    : new GlowBoxes.Style(
                                            Math.max(
                                                    2.0F,
                                                    Math.min(
                                                            30.0F,
                                                            (Float)
                                                                    INSTANCE.getSetting(
                                                                            "Glow Radius", 10.0F))),
                                            1.1F,
                                            bl1 ? getFillOpacity() : 0.12F,
                                            bl2));
                } else if (!this.cached.isEmpty()) {
                    ClarityRenderUtils.drawEspBoxes(
                            poseStack, this.cached, bl1, i, bl2, bl, false, g);
                }

                if (showTracers() && !this.tracerTargets.isEmpty()) {
                    ClarityRenderUtils.drawTracers(
                            poseStack, f, this.tracerTargets, this.cachedTracerArgb, 2.0F);
                }

                if (bl3 && renderTarget != null) {
                    RawFramebufferUtil.bindDirect(renderTarget);
                }
            }
        }
    }

    public static double getMaxDistance() {
        return ((Float) INSTANCE.getSetting("Max Distance", 0.0F)).floatValue();
    }

    public static boolean isThroughWalls() {
        return (Boolean) INSTANCE.getSetting("Through Walls", true);
    }

    public static boolean getFillEnabled() {
        return (Boolean) INSTANCE.getSetting("Fill", false);
    }

    public static float getFillOpacity() {
        return (Float) INSTANCE.getSetting("Fill Opacity", 0.15F);
    }

    public static boolean getOutlineEnabled() {
        return (Boolean) INSTANCE.getSetting("Outline", true);
    }

    public static float getOutlineOpacity() {
        return (Float) INSTANCE.getSetting("Outline Opacity", 0.85F);
    }

    public static float getOutlineThickness() {
        return (Float) INSTANCE.getSetting("Outline Thickness", 2.0F);
    }

    public static boolean showTracers() {
        return (Boolean) INSTANCE.getSetting("Tracers", false);
    }

    public static boolean isStreamProof() {
        return (Boolean) INSTANCE.getSetting("Stream Proof", false);
    }

    private static int resolveColor(String string, int i, boolean bl) {
        return ThemeColors.resolveArgb(INSTANCE.getSetting(string, ""), i, bl);
    }

    private static int argb(int i, float f) {
        int j = Math.round(clamp01(f) * 255.0F);
        return j << 24 | i & 16777215;
    }

    private static float clamp01(float f) {
        return f < 0.0F ? 0.0F : (f > 1.0F ? 1.0F : f);
    }
}
