package dev.clarity.render.worldfx;

import com.mojang.blaze3d.pipeline.RenderTarget;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.function.Function;
import dev.clarity.Clarity;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.render.RawGlStateCapture;
import dev.clarity.render.Shader;
import dev.clarity.render.ShaderWarmup;
import dev.clarity.render.StreamProofOverlay;
import dev.clarity.render.light.LightBus;
import dev.clarity.render.sky.SkyShaderRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryUtil;

public final class BuildFx {
    public static final float LEAD = 0.55F;
    private static final float TAIL = 0.95F;
    private static final float SPEED = 26.0F;
    private static final int FLOATS = 12;
    private static final int MOST = 220000;
    private static final int LEVELS = 5;
    private static final int SECTORS = 14;
    private static final int[][] NORMAL =
            new int[][] {{-1, 0, 0}, {1, 0, 0}, {0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}};
    private static final int[][] ACROSS = new int[][] {{0, 0, 1}, {1, 0, 0}, {1, 0, 0}};
    private static final int[][] UP = new int[][] {{0, 1, 0}, {0, 0, 1}, {0, 1, 0}};
    private static Shader fill;
    private static Shader edge;
    private static Shader down;
    private static Shader up;
    private static Shader comp;
    private static boolean ready;
    private static boolean failed;
    private static int sampler;
    private static int pixel;
    private static int empty;
    private static int sceneTex;
    private static int sceneFbo;
    private static int w;
    private static int h;
    private static final int[] tex = new int[5];
    private static final int[] fbo = new int[5];
    private static final int[] tw = new int[5];
    private static final int[] th = new int[5];
    private static final Matrix4f vp = new Matrix4f();
    private static final float[] mat = new float[16];
    private static final float[] LX = new float[14];
    private static final float[] LY = new float[14];
    private static final float[] LZ = new float[14];
    private static final float[] LW = new float[14];

    private BuildFx() {}

    public static BuildFx.Mesh bake(
            long[] l, BlockState[] blockStates, float[] f, BlockPos blockPos, Function<BlockState, float[]> function) {
        Long2ObjectOpenHashMap long2ObjectOpenHashMap = new Long2ObjectOpenHashMap<>(l.length * 2);
        IdentityHashMap<BlockState, Boolean> identityHashMap = new IdentityHashMap<>();
        IdentityHashMap<BlockState, List<AABB>> identityHashMap1 = new IdentityHashMap<>();
        IdentityHashMap<BlockState, float[]> identityHashMap2 = new IdentityHashMap<>();

        for (int i = 0; i < l.length; i++) {
            BlockState blockState = blockStates[i];
            if (identityHashMap.computeIfAbsent(
                    blockState,
                    blockState2 ->
                            !blockState2.isAir()
                                    && blockState2.isCollisionShapeFullBlock(
                                            EmptyBlockGetter.INSTANCE, BlockPos.ZERO))) {
                long2ObjectOpenHashMap.put(l[i], blockState);
            }
        }

        float[] hx = new float[49152];
        int z = 0;
        BuildFx.Mesh mesh = new BuildFx.Mesh();
        mesh.origin = blockPos;

        for (int j = 0; j < l.length && z < 220000; j++) {
            BlockState blockState1 = blockStates[j];
            if (!blockState1.isAir()
                    && (blockState1.getRenderShape() != RenderShape.INVISIBLE
                            || blockState1.hasBlockEntity())) {
                boolean bl = (Boolean) identityHashMap.get(blockState1);
                List<AABB> list =
                        identityHashMap1.computeIfAbsent(
                                blockState1,
                                blockState2 ->
                                        blockState2
                                                        .getCollisionShape(
                                                                EmptyBlockGetter.INSTANCE,
                                                                BlockPos.ZERO)
                                                        .isEmpty()
                                                ? List.of()
                                                : blockState2
                                                        .getShape(
                                                                EmptyBlockGetter.INSTANCE,
                                                                BlockPos.ZERO)
                                                        .toAabbs());
                if (!list.isEmpty()) {
                    if (list.size() > 4) {
                        list =
                                List.of(
                                        blockState1
                                                .getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO)
                                                .bounds());
                    }

                    int k = BlockPos.getX(l[j]);
                    int m = BlockPos.getY(l[j]);
                    int n = BlockPos.getZ(l[j]);
                    float[] g = (float[]) identityHashMap2.computeIfAbsent(blockState1, function);
                    boolean bl1 = g != null && blockState1.canOcclude();
                    if (blockState1.getBlock() instanceof ChestBlock
                            && blockState1.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
                        if (blockState1.getValue(ChestBlock.TYPE) == ChestType.RIGHT) {
                            continue;
                        }

                        Direction direction = ChestBlock.getConnectedDirection(blockState1);
                        list =
                                List.of(
                                        ((AABB) list.getFirst())
                                                .expandTowards(
                                                        direction.getStepX() * 0.9375,
                                                        0.0,
                                                        direction.getStepZ() * 0.9375));
                    }

                    for (AABB aABB : (Iterable<AABB>) list) {
                        for (int o = 0; o < 6; o++) {
                            int[] p = NORMAL[o];

                            boolean bl2 =
                                    switch (o) {
                                        case 0 -> aABB.minX <= 0.0;
                                        case 1 -> aABB.maxX >= 1.0;
                                        case 2 -> aABB.minY <= 0.0;
                                        case 3 -> aABB.maxY >= 1.0;
                                        case 4 -> aABB.minZ <= 0.0;
                                        default -> aABB.maxZ >= 1.0;
                                    };
                            if (!bl2
                                    || !joins(
                                            blockState1,
                                            long2ObjectOpenHashMap,
                                            k + p[0],
                                            m + p[1],
                                            n + p[2])) {
                                int q = 15;
                                if (bl) {
                                    q = 0;
                                    int[] r = ACROSS[o >> 1];
                                    int[] s = UP[o >> 1];

                                    for (int t = 0; t < 4; t++) {
                                        int[] u = t < 2 ? r : s;
                                        int v = (t & 1) == 0 ? -1 : 1;
                                        int wx = k + u[0] * v;
                                        int x = m + u[1] * v;
                                        int y = n + u[2] * v;
                                        if (!joins(blockState1, long2ObjectOpenHashMap, wx, x, y)
                                                || joins(
                                                        blockState1,
                                                        long2ObjectOpenHashMap,
                                                        wx + p[0],
                                                        x + p[1],
                                                        y + p[2])) {
                                            q |= 1 << t;
                                        }
                                    }
                                }

                                int bg = z * 12;
                                if (bg + 12 > hx.length) {
                                    hx = Arrays.copyOf(hx, hx.length * 2);
                                }

                                hx[bg] = (float) (k - blockPos.getX() + aABB.minX);
                                hx[bg + 1] = (float) (m - blockPos.getY() + aABB.minY);
                                hx[bg + 2] = (float) (n - blockPos.getZ() + aABB.minZ);
                                hx[bg + 3] = f[j];
                                hx[bg + 4] = (float) (aABB.maxX - aABB.minX);
                                hx[bg + 5] = (float) (aABB.maxY - aABB.minY);
                                hx[bg + 6] = (float) (aABB.maxZ - aABB.minZ);
                                hx[bg + 7] =
                                        o
                                                | (bl1 ? 8 : 0)
                                                | q << 4
                                                | (bl1 && blockState1.hasBlockEntity() ? 256 : 0);
                                if (g != null) {
                                    System.arraycopy(g, 0, hx, bg + 8, 4);
                                }

                                mesh.far =
                                        Math.max(
                                                mesh.far,
                                                (float)
                                                        Math.sqrt(
                                                                hx[bg] * hx[bg]
                                                                        + hx[bg + 1] * hx[bg + 1]
                                                                        + hx[bg + 2] * hx[bg + 2]));
                                z++;
                            }
                        }
                    }
                }
            }
        }

        mesh.faces = z;
        mesh.data = hx;
        mesh.at = new float[z];

        for (int ba = 0; ba < z; ba++) {
            mesh.at[ba] = hx[ba * 12 + 3];
        }

        mesh.end = z == 0 ? 0.0F : mesh.at[z - 1];
        mesh.speed = Math.clamp(mesh.far / 1.2F, 26.0F, 40.0F);
        float[] bb = new float[z];

        for (int bc = 0; bc < z; bc++) {
            float bd = hx[bc * 12];
            float be = hx[bc * 12 + 1];
            float bf = hx[bc * 12 + 2];
            bb[bc] = mesh.at[bc] - (float) Math.sqrt(bd * bd + be * be + bf * bf) / mesh.speed;
        }

        Arrays.sort(bb);
        mesh.start = z == 0 ? 0.0F : bb[(int) ((z - 1) * 0.995F)] + 0.15F;
        return mesh;
    }

    private static boolean joins(
            BlockState blockState,
            Long2ObjectOpenHashMap long2ObjectOpenHashMap,
            int i,
            int j,
            int k) {
        BlockState blockState1 = (BlockState) long2ObjectOpenHashMap.get(BlockPos.asLong(i, j, k));
        return blockState1 != null
                && (blockState1.canOcclude() || blockState1.getBlock() == blockState.getBlock());
    }

    public static boolean over(BuildFx.Mesh mesh, float f) {
        return mesh == null
                || mesh.faces == 0
                || f > Math.max(mesh.end + 0.95F, mesh.start + (mesh.far + 12.0F) / mesh.speed);
    }

    public static void free(BuildFx.Mesh mesh) {
        if (mesh != null) {
            if (mesh.vbo != 0) {
                GL15.glDeleteBuffers(mesh.vbo);
                GL30.glDeleteVertexArrays(mesh.vao);
            }

            mesh.vbo = mesh.vao = mesh.faces = 0;
            mesh.data = null;
        }
    }

    private static int first(float[] f, int i, float g) {
        int j = 0;
        int k = i;

        while (j < k) {
            int l = j + k >>> 1;
            if (f[l] < g) {
                j = l + 1;
            } else {
                k = l;
            }
        }

        return j;
    }

    public static void draw(BuildFx.Mesh mesh, float f, Vec3 vec3, int i, float g, int j) {
        if (!failed && j != 0 && !over(mesh, f)) {
            RenderTarget renderTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();
            if (renderTarget != null
                    && renderTarget.width > 0
                    && renderTarget.height > 0
                    && SkyShaderRenderer.levelViewProjection(vp)) {
                float hx = (i >> 16 & 0xFF) / 255.0F;
                float k = (i >> 8 & 0xFF) / 255.0F;
                float l = (i & 0xFF) / 255.0F;
                float m = Math.max(0.05F, Math.max(hx, Math.max(k, l)));
                hx = rich(hx / m);
                k = rich(k / m);
                l = rich(l / m);
                lights(mesh, f, hx, k, l);
                float n = f - mesh.start;
                float o = n > 0.0F ? n * mesh.speed : 0.0F;
                float p = o / (mesh.far + 14.0F);
                float q = Math.min(1.0F, n * 9.0F) * Math.max(0.0F, 1.0F - p * p);
                int r = o > 0.0F ? 0 : first(mesh.at, mesh.faces, f - 0.95F);
                int s = first(mesh.at, mesh.faces, f + 0.55F) - r;
                if (s > 0) {
                    try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                        if (init() && targets(renderTarget.width, renderTarget.height)) {
                            upload(mesh);
                            float t = (float) (mesh.origin.getX() - vec3.x);
                            float u = (float) (mesh.origin.getY() - vec3.y);
                            float v = (float) (mesh.origin.getZ() - vec3.z);
                            vp.get(mat);
                            GL11.glDisable(3089);
                            GL11.glDisable(2960);
                            GL11.glDisable(2884);
                            GL11.glColorMask(true, true, true, true);
                            GL14.glBlendEquation(32774);
                            GL11.glEnable(3042);
                            GL11.glEnable(2929);
                            GL11.glDepthFunc(518);
                            GL30.glBindVertexArray(mesh.vao);
                            GL15.glBindBuffer(34962, mesh.vbo);

                            for (int wx = 0; wx < 3; wx++) {
                                GL20.glVertexAttribPointer(
                                        wx, 4, 5126, false, 48, r * 12L * 4L + wx * 16L);
                            }

                            int y = first(mesh.at, mesh.faces, f + 0.55F) - r;
                            if (y > 0 && RawFramebufferUtil.bindDirect(renderTarget)) {
                                GL11.glViewport(0, 0, renderTarget.width, renderTarget.height);
                                GL11.glDepthMask(true);
                                GL14.glBlendFuncSeparate(1, 771, 1, 771);
                                bind(0, j, pixel);
                                fill.bind();
                                common(fill, t, u, v, f, 0.0F);
                                fill.setUniform1i("uTex", 0);
                                fill.setUniform1f("uAmbient", g);
                                GL31.glDrawArraysInstanced(5, 0, 4, y);
                            }

                            GL30.glBindFramebuffer(36160, sceneFbo);
                            GL30.glFramebufferTexture2D(
                                    36160,
                                    36096,
                                    3553,
                                    RawFramebufferUtil.getDepthTextureId(renderTarget),
                                    0);
                            if (GL30.glCheckFramebufferStatus(36160) != 36053) {
                                failed = true;
                            } else {
                                GL11.glDrawBuffer(36064);
                                GL11.glViewport(0, 0, w, h);
                                GL11.glDepthMask(false);
                                GL11.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
                                GL11.glClear(16384);
                                GL11.glBlendFunc(1, 1);
                                edge.bind();
                                common(edge, t, u, v, f, o);
                                edge.setUniform1f("uWaveGain", Math.max(0.0F, q));
                                edge.setUniform3f("uHue", hx, k, l);
                                GL31.glDrawArraysInstanced(5, 0, 4, s);
                                GL30.glFramebufferTexture2D(36160, 36096, 3553, 0, 0);
                                GL11.glDisable(2929);
                                GL11.glDisable(3042);
                                GL30.glBindVertexArray(empty);
                                down.bind();
                                down.setUniform1i("uTex", 0);

                                for (int x = 0; x < 5; x++) {
                                    pass(x, x == 0 ? sceneTex : tex[x - 1]);
                                    down.setUniform2f(
                                            "uTexel",
                                            1.0F / (x == 0 ? w : tw[x - 1]),
                                            1.0F / (x == 0 ? h : th[x - 1]));
                                    GL11.glDrawArrays(4, 0, 3);
                                }

                                GL11.glEnable(3042);
                                GL11.glBlendFunc(1, 1);
                                up.bind();
                                up.setUniform1i("uTex", 0);
                                up.setUniform1f("uGain", 0.8F);

                                for (int z = 4; z > 0; z--) {
                                    pass(z - 1, tex[z]);
                                    up.setUniform2f("uTexel", 1.0F / tw[z], 1.0F / th[z]);
                                    GL11.glDrawArrays(4, 0, 3);
                                }

                                if (StreamProofOverlay.bindWorldLayer(renderTarget)
                                        || RawFramebufferUtil.bindDirect(renderTarget)) {
                                    GL11.glViewport(0, 0, renderTarget.width, renderTarget.height);
                                    GL14.glBlendFuncSeparate(1, 771, 1, 771);
                                    bind(0, sceneTex, sampler);
                                    bind(2, tex[0], sampler);
                                    comp.bind();
                                    comp.setUniform1i("uTex", 0);
                                    comp.setUniform1i("uGlow", 2);
                                    comp.setUniform2f("uTexel", 1.0F / w, 1.0F / h);
                                    comp.setUniform1f("uGain", 0.62F);
                                    GL11.glDrawArrays(4, 0, 3);
                                    comp.unbind();
                                    GL30.glBindVertexArray(0);
                                    GL33.glBindSampler(0, 0);
                                    GL33.glBindSampler(2, 0);
                                }
                            }
                        }
                    } catch (Throwable throwable) {
                        failed = true;
                        Clarity.LOGGER.warn("[Clarity] build effect failed", throwable);
                    }
                }
            }
        }
    }

    private static float rich(float f) {
        return Math.max(0.03F, (float) Math.pow(f, 1.5));
    }

    private static void common(Shader shader, float f, float g, float h, float i, float j) {
        shader.setUniformMatrix4f("uViewProj", mat);
        shader.setUniform3f("uOrigin", f, g, h);
        shader.setUniform3f("uStand", 0.5F, 0.0F, 0.5F);
        shader.setUniform1f("uTime", i);
        shader.setUniform1f("uWave", j);
    }

    private static void lights(BuildFx.Mesh mesh, float f, float g, float h, float i) {
        int j = first(mesh.at, mesh.faces, f - 0.35F);
        int k = first(mesh.at, mesh.faces, f + 0.3F);
        if (k > j) {
            Arrays.fill(LX, 0.0F);
            Arrays.fill(LY, 0.0F);
            Arrays.fill(LZ, 0.0F);
            Arrays.fill(LW, 0.0F);
            int l = Math.max(1, (k - j) / 700);

            for (int m = j; m < k; m += l) {
                int n = m * 12;
                float o = mesh.data[n] + 0.5F;
                float p = mesh.data[n + 1] + 0.7F;
                float q = mesh.data[n + 2] + 0.5F;
                float r = f - mesh.at[m];
                float s = (float) Math.exp(-Math.abs(r) * (r < 0.0F ? 9.0F : 7.0F)) * l;
                int t =
                        Math.floorMod(
                                (int) Math.floor((Math.atan2(q, o) / (Math.PI * 2) + 0.5) * 14.0),
                                14);
                LX[t] = LX[t] + o * s;
                LY[t] = LY[t] + p * s;
                LZ[t] = LZ[t] + q * s;
                LW[t] = LW[t] + s;
            }

            for (int u = 0; u < 14; u++) {
                if (!(LW[u] < 0.05F)) {
                    float v = 0.95F * (1.0F - (float) Math.exp(-LW[u] * 0.12F));
                    LightBus.hold(
                            18268011829504L + u,
                            mesh.origin.getX() + LX[u] / LW[u],
                            mesh.origin.getY() + LY[u] / LW[u],
                            mesh.origin.getZ() + LZ[u] / LW[u],
                            g,
                            h,
                            i,
                            v);
                }
            }
        }
    }

    private static void upload(BuildFx.Mesh mesh) {
        if (mesh.vbo == 0) {
            mesh.vao = GL30.glGenVertexArrays();
            mesh.vbo = GL15.glGenBuffers();
            GL30.glBindVertexArray(mesh.vao);
            GL15.glBindBuffer(34962, mesh.vbo);
            FloatBuffer floatBuffer = MemoryUtil.memAllocFloat(mesh.faces * 12);
            floatBuffer.put(mesh.data, 0, mesh.faces * 12).flip();
            GL15.glBufferData(34962, floatBuffer, 35044);
            MemoryUtil.memFree(floatBuffer);

            for (int i = 0; i < 3; i++) {
                GL20.glEnableVertexAttribArray(i);
                GL33.glVertexAttribDivisor(i, 1);
            }
        }
    }

    private static void pass(int i, int j) {
        GL30.glBindFramebuffer(36160, fbo[i]);
        GL11.glDrawBuffer(36064);
        GL11.glViewport(0, 0, tw[i], th[i]);
        bind(0, j, sampler);
    }

    private static void bind(int i, int j, int k) {
        GL13.glActiveTexture(33984 + i);
        GL11.glBindTexture(3553, j);
        GL33.glBindSampler(i, k);
        GL13.glActiveTexture(33984);
    }

    private static boolean init() {
        if (ready) {
            return true;
        }

        fill = shader("buildfx#0");
        edge = shader("buildfx#1");
        down = shader("buildglow#0");
        up = shader("buildglow#1");
        comp = shader("buildglow#2");
        sampler = make(9729);
        pixel = make(9728);
        empty = GL30.glGenVertexArrays();
        ready = true;
        return true;
    }

    private static Shader shader(String string) {
        Shader shader = ShaderWarmup.take("worldfx", string);
        return shader != null ? shader : Shader.start("worldfx", string).finish("on demand");
    }

    public static void warmup(ShaderWarmup.Plan plan) {
        for (String string : new String[] {"buildfx#0", "buildfx#1", "buildglow#0", "buildglow#1", "buildglow#2"}) {
            plan.program("worldfx", string);
        }
    }

    private static int make(int i) {
        int j = GL33.glGenSamplers();
        GL33.glSamplerParameteri(j, 10241, i);
        GL33.glSamplerParameteri(j, 10240, i);
        GL33.glSamplerParameteri(j, 10242, 33071);
        GL33.glSamplerParameteri(j, 10243, 33071);
        return j;
    }

    private static boolean targets(int i, int j) {
        if (sceneFbo != 0 && i == w && j == h) {
            return true;
        }

        w = i;
        h = j;
        int[] k = new int[] {sceneTex};
        int[] l = new int[] {sceneFbo};
        boolean bl = target(k, l, 0, w, h);
        sceneTex = k[0];
        sceneFbo = l[0];

        for (int m = 0; m < 5; m++) {
            tw[m] = Math.max(1, w >> m + 1);
            th[m] = Math.max(1, h >> m + 1);
            bl &= target(tex, fbo, m, tw[m], th[m]);
        }

        if (!bl) {
            failed = true;
        }

        return bl;
    }

    private static boolean target(int[] i, int[] j, int k, int l, int m) {
        if (i[k] == 0) {
            i[k] = GL11.glGenTextures();
        }

        GL13.glActiveTexture(33984);
        GL11.glBindTexture(3553, i[k]);
        GL11.glTexParameteri(3553, 33085, 0);
        int n = GL11.glGetInteger(35055);
        GL15.glBindBuffer(35052, 0);
        GL11.glTexImage2D(3553, 0, 35898, l, m, 0, 6407, 5126, (FloatBuffer) null);
        GL15.glBindBuffer(35052, n);
        if (j[k] == 0) {
            j[k] = GL30.glGenFramebuffers();
        }

        GL30.glBindFramebuffer(36160, j[k]);
        GL30.glFramebufferTexture2D(36160, 36064, 3553, i[k], 0);
        return GL30.glCheckFramebufferStatus(36160) == 36053;
    }

    public static final class Mesh {
        private float[] data;
        private float[] at;
        private int faces;
        private int vbo;
        private int vao;
        private float end;
        private float far;
        private float start;
        private float speed;
        private BlockPos origin;
    }
}
