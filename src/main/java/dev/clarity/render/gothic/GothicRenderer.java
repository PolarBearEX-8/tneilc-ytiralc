package dev.clarity.render.gothic;

import com.mojang.renderpearl.api.buffers.GpuBuffer;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import dev.clarity.render.sky.SkyShaderRenderer;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryUtil;

public final class GothicRenderer {
    static final String[] MATERIAL_SAMPLERS =
            new String[] {
                "Albedo", "Orm", "NormalMap", "Emissive", "EnvMap", "ChargeMask", "FlashMap"
            };
    private static final String[] BRIGHT_SAMPLERS = new String[] {"WeaponLayer", "FxLayer"};
    private static final String[] BLUR_SAMPLERS = new String[] {"Source"};
    private static final String[] FINAL_SAMPLERS =
            new String[] {
                "World", "WeaponLayer", "FxLayer", "Bloom0", "Bloom1", "Bloom2", "Bloom3", "Bloom4"
            };
    private static final String[] LENS_SAMPLERS = new String[] {"World", "WorldDepth"};
    private static final String[] GLASS_SAMPLERS = new String[] {"WorldFx", "WeaponLayer"};
    private static final String[] MAPS = new String[] {"_albedo", "_orm", "_normal", "_emissive"};
    private static final int RING = 3;
    private static final int SLOTS = 16;
    private static final int LEVELS = 5;
    private final GothicFrame frame = new GothicFrame();
    private final Map<GothicFrame.Batch, GothicRenderer.Mesh> meshes = new IdentityHashMap<>();
    private final GpuBuffer[] fx = new GpuBuffer[3];
    private final GpuBuffer[] uniforms = new GpuBuffer[3];
    private GpuBuffer quad;
    private GpuBuffer quadIndices;
    private GpuBuffer blur;
    private int fxQuads;
    private int ring;
    private int stride;
    private int material;
    private int lens;
    private int width;
    private int height;
    private int screenW;
    private int screenH;
    private float scale;
    private GothicGpu.Tex weapon;
    private GothicGpu.Tex effects;
    private GothicGpu.Tex depth;
    private GothicGpu.Tex bright;
    private GothicGpu.Tex world;
    private GothicGpu.Tex worldLens;
    private GothicGpu.Tex worldFx;
    private GothicGpu.Tex worldDepth;
    private boolean seen;
    private final GothicGpu.Tex[] blurA = new GothicGpu.Tex[5];
    private final GothicGpu.Tex[] blurB = new GothicGpu.Tex[5];
    private int[] sizes;
    private int compiled;
    private static final Map<GothicStage.Weapon, String[]> MATERIALS =
            Map.of(
                    GothicStage.Weapon.BOW,
                    new String[] {"bow", "arrow", "gauntlet"},
                    GothicStage.Weapon.SNIPER,
                    new String[] {"sniper", "scope", "gauntlet"});
    private final Matrix4f proj = new Matrix4f();

    static String[] screenSamplers(int i) {
        return i == 5
                ? BRIGHT_SAMPLERS
                : (i == 6
                        ? BLUR_SAMPLERS
                        : (i == 12 ? LENS_SAMPLERS : (i == 13 ? GLASS_SAMPLERS : FINAL_SAMPLERS)));
    }

    public GothicRenderer(GothicAssets.Kit kit) {
        for (GothicStage.Weapon weaponx : GothicStage.Weapon.values()) {
            this.frame.weapon(weaponx, kit.meshes.get(weaponx));
        }

        this.frame.hands(kit.right, kit.left);
    }

    private static int align(int i, int j) {
        return (i + j - 1) / j * j;
    }

    public boolean pipelines(boolean bl, boolean bl1) {
        int i = bl1 ? 14 : 8;

        while (this.compiled < i) {
            if (!GothicGpu.pipeline(this.compiled)) {
                return false;
            }

            this.compiled++;
            if (!bl && this.compiled < i) {
                return false;
            }
        }

        for (int j = 0; j < i; j++) {
            if (!GothicGpu.pipeline(j)) {
                return false;
            }
        }

        return true;
    }

    public static boolean textures(GothicStage.Weapon weapon) {
        boolean bl = effects(weapon == GothicStage.Weapon.SNIPER);

        for (String string :
                MATERIALS.getOrDefault(weapon, new String[] {weapon.id, "gauntlet"})) {
            for (String string1 : MAPS) {
                String string3 = String.valueOf(string1);
                String string2 = String.valueOf(string);
                bl &= GothicAssets.texture(string2 + string3) != null;
            }
        }

        return bl;
    }

    public static boolean effects(boolean bl) {
        boolean bl1 = GothicAssets.texture("env_rgbm") != null;

        for (int i = 0; i < (bl ? GothicFrame.FX_TEXTURES.length : 6); i++) {
            bl1 &= GothicAssets.texture(GothicFrame.FX_TEXTURES[i]) != null;
        }

        return bl1;
    }

    public void world(GothicStage gothicStage, Matrix4f matrix4f, double d, double e, double f) {
        int i = GothicGpu.mainWidth();
        int j = GothicGpu.mainHeight();
        if (i >= 8 && j >= 8 && SkyShaderRenderer.projection(this.proj)) {
            double g =
                    Math.sqrt(
                            this.proj.m00() * this.proj.m00()
                                    + this.proj.m10() * this.proj.m10()
                                    + this.proj.m20() * this.proj.m20());
            double h =
                    Math.sqrt(
                            this.proj.m01() * this.proj.m01()
                                    + this.proj.m11() * this.proj.m11()
                                    + this.proj.m21() * this.proj.m21());
            if (g > 1.0E-6 && h > 1.0E-6) {
                double[] k =
                        new double[] {
                            this.proj.m00() / g,
                            this.proj.m10() / g,
                            this.proj.m20() / g,
                            this.proj.m30() / g,
                            this.proj.m01() / h,
                            this.proj.m11() / h,
                            this.proj.m21() / h,
                            this.proj.m31() / h,
                            -this.proj.m03(),
                            -this.proj.m13(),
                            -this.proj.m23(),
                            -this.proj.m33()
                        };
                double l =
                        this.proj.m02() * k[8] + this.proj.m12() * k[9] + this.proj.m22() * k[10];
                double m = this.proj.m32() - l * k[11];
                double[] n = new double[16];

                for (int o = 0; o < 3; o++) {
                    double p = k[o * 4];
                    double q = k[o * 4 + 1];
                    double r = k[o * 4 + 2];
                    double s = p * matrix4f.m00() + q * matrix4f.m01() + r * matrix4f.m02();
                    double t = p * matrix4f.m10() + q * matrix4f.m11() + r * matrix4f.m12();
                    double u = p * matrix4f.m20() + q * matrix4f.m21() + r * matrix4f.m22();
                    double v = Math.sqrt(s * s + t * t + u * u);
                    n[o * 4] = s / v;
                    n[o * 4 + 1] = t / v;
                    n[o * 4 + 2] = u / v;
                }

                for (int w = 0; w < 3; w++) {
                    n[12 + w] =
                            (w == 0 ? d : (w == 1 ? e : f))
                                    - n[w] * k[3]
                                    - n[4 + w] * k[7]
                                    - n[8 + w] * k[11];
                }

                n[15] = 1.0;
                gothicStage.view(n, 1.0 / h, g * i / j / h);
                this.frame.worldDepth(l, m, GothicGpu.zeroToOne());
                if (this.worldDepth != null
                        && (this.worldDepth.width != i || this.worldDepth.height != j)) {
                    this.worldDepth.close();
                    this.worldDepth = null;
                }

                if (this.worldDepth == null) {
                    this.worldDepth = GothicGpu.depthCopy(i, j);
                }

                GothicGpu.copyDepth(this.worldDepth);
                this.seen = true;
            }
        }
    }

    private void buffers() {
        if (this.quad == null) {
            int i = Math.max(16, GothicGpu.uniformAlignment());
            this.lens = align(528, i);
            this.material = this.lens + align(144, i);
            this.stride = align(16, i);

            for (int j = 0; j < 3; j++) {
                this.uniforms[j] =
                        GothicGpu.buffer("Gothic uniforms", 136, this.material + this.stride * 16);
            }

            this.quad = GothicGpu.buffer("Gothic screen", 40, 80);
            ByteBuffer byteBuffer = MemoryUtil.memAlloc(80);

            for (float f :
                    new float[] {
                        -1.0F, -1.0F, 0.0F, 0.0F, 0.0F, 1.0F, -1.0F, 0.0F, 1.0F, 0.0F, 1.0F, 1.0F,
                        0.0F, 1.0F, 1.0F, -1.0F, 1.0F, 0.0F, 0.0F, 1.0F
                    }) {
                byteBuffer.putFloat(f);
            }

            GothicGpu.write(this.quad, 0, byteBuffer.flip());
            MemoryUtil.memFree(byteBuffer);
        }

        int l = Math.max(256, this.frame.fxVertices.remaining() / 96);
        if (l > this.fxQuads) {
            this.fxQuads = Math.max(l, this.fxQuads * 2);

            for (int m = 0; m < 3; m++) {
                if (this.fx[m] != null) {
                    this.fx[m].close();
                }

                this.fx[m] = GothicGpu.buffer("Gothic effects", 40, this.fxQuads * 4 * 24);
            }

            if (this.quadIndices != null) {
                this.quadIndices.close();
            }

            this.quadIndices = GothicGpu.buffer("Gothic quads", 72, this.fxQuads * 24);
            ByteBuffer byteBuffer1 = MemoryUtil.memAlloc(this.fxQuads * 24);

            for (int n = 0; n < this.fxQuads; n++) {
                for (int k : new int[] {0, 1, 2, 0, 2, 3}) {
                    byteBuffer1.putInt(n * 4 + k);
                }
            }

            GothicGpu.write(this.quadIndices, 0, byteBuffer1.flip());
            MemoryUtil.memFree(byteBuffer1);
        }
    }

    private void targets(int i, int j, float f) {
        if (this.weapon == null || i != this.screenW || j != this.screenH || f != this.scale) {
            this.closeTargets();
            this.screenW = i;
            this.screenH = j;
            this.scale = f;
            this.width = Math.max(1, Math.round(i * f));
            this.height = Math.max(1, Math.round(j * f));
            this.weapon = GothicGpu.layer("Gothic weapon", this.width, this.height);
            this.effects = GothicGpu.layer("Gothic effects", this.width, this.height);
            this.depth = GothicGpu.depth("Gothic depth", this.width, this.height);
            this.sizes = GothicFrame.bloomSizes(this.width, this.height);
            this.bright = GothicGpu.layer("Gothic bright", this.sizes[0], this.sizes[1]);

            for (int k = 0; k < 5; k++) {
                GothicGpu.Tex[] texs = this.blurA;
                String string = String.valueOf(k);
                texs[k] =
                        GothicGpu.layer("Gothic blur A" + string, this.sizes[k * 2], this.sizes[k * 2 + 1]);
                texs = this.blurB;
                String string1 = String.valueOf(k);
                texs[k] =
                        GothicGpu.layer(
                                "Gothic blur B" + string1, this.sizes[k * 2], this.sizes[k * 2 + 1]);
            }

            this.world = GothicGpu.worldCopy(i, j);
            if (this.blur == null) {
                this.blur = GothicGpu.buffer("Gothic blur", 136, this.stride * 5 * 2);
            }

            ByteBuffer byteBuffer = MemoryUtil.memCalloc(this.stride * 5 * 2);

            for (int l = 0; l < 5; l++) {
                int m = l * 2 * this.stride;
                byteBuffer
                        .putFloat(m, 1.0F / this.sizes[l * 2])
                        .putFloat(m + 4, 0.0F)
                        .putFloat(m + 8, GothicFrame.BLUR_RADIUS[l]);
                m += this.stride;
                byteBuffer
                        .putFloat(m, 0.0F)
                        .putFloat(m + 4, 1.0F / this.sizes[l * 2 + 1])
                        .putFloat(m + 8, GothicFrame.BLUR_RADIUS[l]);
            }

            GothicGpu.write(this.blur, 0, byteBuffer);
            MemoryUtil.memFree(byteBuffer);
        }
    }

    public void draw(GothicStage gothicStage, float f, boolean bl) {
        int i = GothicGpu.mainWidth();
        int j = GothicGpu.mainHeight();
        if (i >= 8 && j >= 8) {
            this.frame.build(
                    gothicStage, (double) i / j, GothicGpu.zeroToOne(), GothicGpu.reversed(), bl);
            boolean bl1 = this.seen;
            boolean bl2 = bl1 && this.frame.worldFx;
            boolean bl3 = bl1 && this.frame.lensPass;
            this.seen = false;
            if (!bl || bl2 || bl3) {
                this.buffers();
                this.targets(i, j, f);
                this.ring = (this.ring + 1) % 3;
                List<GothicFrame.Batch> list = this.frame.draws;
                ByteBuffer byteBuffer =
                        MemoryUtil.memCalloc(this.material + this.stride * list.size());

                try {
                    MemoryUtil.memCopy(
                            MemoryUtil.memAddress(this.frame.frameUbo),
                            MemoryUtil.memAddress(byteBuffer),
                            this.frame.frameUbo.remaining());
                    MemoryUtil.memCopy(
                            MemoryUtil.memAddress(this.frame.lensUbo),
                            MemoryUtil.memAddress(byteBuffer, this.lens),
                            this.frame.lensUbo.remaining());

                    for (int k = 0; k < list.size(); k++) {
                        for (int l = 0; l < 4; l++) {
                            byteBuffer.putFloat(
                                    this.material + k * this.stride + l * 4,
                                    ((GothicFrame.Batch) list.get(k)).mat[l]);
                        }
                    }

                    GothicGpu.write(this.uniforms[this.ring], 0, byteBuffer);
                } finally {
                    MemoryUtil.memFree(byteBuffer);
                }

                for (GothicFrame.Batch batch1 : (Iterable<GothicFrame.Batch>) list) {
                    GothicRenderer.Mesh mesh = (GothicRenderer.Mesh) this.meshes.get(batch1);
                    if (mesh == null) {
                        this.meshes.put(batch1, mesh = new GothicRenderer.Mesh(batch1));
                    }

                    GothicGpu.write(
                            mesh.vertices[this.ring],
                            0,
                            batch1.vertices.duplicate().order(ByteOrder.LITTLE_ENDIAN));
                }

                if (this.frame.fxVertices.hasRemaining()) {
                    GothicGpu.write(
                            this.fx[this.ring],
                            0,
                            this.frame.fxVertices.duplicate().order(ByteOrder.LITTLE_ENDIAN));
                }

                try (GothicGpu.Pass pass =
                        GothicGpu.layerPass("Gothic weapon", this.weapon, this.depth, true, true)) {
                    pass.pipeline(0);
                    pass.uniform("GothicFrame", this.uniforms[this.ring], 0, 528);
                    GothicGpu.Tex tex = GothicAssets.texture("env_rgbm");

                    for (int p = 0; p < list.size(); p++) {
                        GothicFrame.Batch batch = (GothicFrame.Batch) list.get(p);
                        GothicRenderer.Mesh mesh1 = (GothicRenderer.Mesh) this.meshes.get(batch);

                        for (int m = 0; m < MAPS.length; m++) {
                            String string2 = MATERIAL_SAMPLERS[m];
                            String string3 = batch.material;
                            String string1 = String.valueOf(MAPS[m]);
                            String string = String.valueOf(string3);
                            pass.texture(string2, GothicAssets.texture(string + string1), 0);
                        }

                        pass.texture("EnvMap", tex, 2);
                        pass.texture("ChargeMask", tex, 2);
                        pass.texture("FlashMap", tex, 2);
                        pass.uniform(
                                "GothicMaterial",
                                this.uniforms[this.ring],
                                this.material + p * this.stride,
                                16);
                        pass.vertices(mesh1.vertices[this.ring]);
                        pass.indices(mesh1.indices);
                        pass.draw(0, batch.indexCount);
                    }
                }

                if (bl2) {
                    if (this.worldFx == null) {
                        this.worldFx = GothicGpu.layer("Gothic trail", this.width, this.height);
                    }

                    try (GothicGpu.Pass pass1 = GothicGpu.clearPass("Gothic trail", this.worldFx)) {
                        for (GothicFrame.FxBatch fxBatch : this.frame.fx) {
                            if (fxBatch.world && fxBatch.vertexCount >= 4) {
                                pass1.pipeline(
                                        fxBatch.shader.equals("tracer")
                                                ? 11
                                                : (fxBatch.shader.equals("spark")
                                                        ? 10
                                                        : (fxBatch.additive ? 8 : 9)));
                                pass1.uniform("GothicFrame", this.uniforms[this.ring], 0, 528);
                                pass1.uniform("GothicLens", this.uniforms[this.ring], this.lens, 144);
                                pass1.texture("WorldDepth", this.worldDepth, 4);
                                if (fxBatch.texture != null) {
                                    pass1.texture(
                                            "Sprite", GothicAssets.texture(fxBatch.texture), 1);
                                }

                                pass1.vertices(this.fx[this.ring]);
                                pass1.indices(this.quadIndices);
                                pass1.draw(
                                        fxBatch.firstVertex / 4 * 6, fxBatch.vertexCount / 4 * 6);
                            }
                        }
                    }

                    try (GothicGpu.Pass pass2 = GothicGpu.screenPass("Gothic glass", this.effects)) {
                        pass2.pipeline(13);
                        pass2.uniform("GothicLens", this.uniforms[this.ring], this.lens, 144);
                        pass2.texture("WorldFx", this.worldFx, 3);
                        pass2.texture("WeaponLayer", this.weapon, 3);
                        this.screen(pass2);
                    }
                }

                try (GothicGpu.Pass pass3 =
                        GothicGpu.layerPass("Gothic effects", this.effects, this.depth, !bl2, false)) {
                    for (GothicFrame.FxBatch fxBatch1 : this.frame.fx) {
                        if (!fxBatch1.world && fxBatch1.vertexCount >= 4) {
                            pass3.pipeline(
                                    fxBatch1.shader.equals("ribbon")
                                            ? 4
                                            : (fxBatch1.shader.equals("spark")
                                                    ? 3
                                                    : (fxBatch1.additive ? 1 : 2)));
                            pass3.uniform("GothicFrame", this.uniforms[this.ring], 0, 528);
                            if (fxBatch1.texture != null) {
                                pass3.texture("Sprite", GothicAssets.texture(fxBatch1.texture), 1);
                            }

                            pass3.vertices(this.fx[this.ring]);
                            pass3.indices(this.quadIndices);
                            pass3.draw(fxBatch1.firstVertex / 4 * 6, fxBatch1.vertexCount / 4 * 6);
                        }
                    }
                }

                try (GothicGpu.Pass pass4 = GothicGpu.screenPass("Gothic bright", this.bright)) {
                    pass4.pipeline(5);
                    pass4.texture("WeaponLayer", this.weapon, 3);
                    pass4.texture("FxLayer", this.effects, 3);
                    this.screen(pass4);
                }

                for (int n = 0; n < 5; n++) {
                    this.blur(
                            "Gothic blur A",
                            this.blurA[n],
                            n == 0 ? this.bright : this.blurB[n - 1],
                            n * 2);
                    this.blur("Gothic blur B", this.blurB[n], this.blurA[n], n * 2 + 1);
                }

                GothicGpu.copyMain(this.world);
                if (bl3) {
                    if (this.worldLens == null) {
                        this.worldLens = GothicGpu.worldTarget(i, j);
                    }

                    try (GothicGpu.Pass pass5 = GothicGpu.lensPass("Gothic lens", this.worldLens)) {
                        pass5.pipeline(12);
                        pass5.uniform("GothicFrame", this.uniforms[this.ring], 0, 528);
                        pass5.uniform("GothicLens", this.uniforms[this.ring], this.lens, 144);
                        pass5.texture("World", this.world, 3);
                        pass5.texture("WorldDepth", this.worldDepth, 4);
                        this.screen(pass5);
                    }
                }

                try (GothicGpu.Pass pass6 = GothicGpu.mainPass("Gothic final")) {
                    pass6.pipeline(7);
                    pass6.texture("World", bl3 ? this.worldLens : this.world, 3);
                    pass6.texture("WeaponLayer", this.weapon, 3);
                    pass6.texture("FxLayer", this.effects, 3);

                    for (int o = 0; o < 5; o++) {
                        pass6.texture(FINAL_SAMPLERS[3 + o], this.blurB[o], 3);
                    }

                    this.screen(pass6);
                }
            }
        }
    }

    private void blur(String string, GothicGpu.Tex tex, GothicGpu.Tex tex1, int i) {
        try (GothicGpu.Pass pass = GothicGpu.screenPass(string, tex)) {
            pass.pipeline(6);
            pass.texture("Source", tex1, 3);
            pass.uniform("GothicBlur", this.blur, i * this.stride, 16);
            this.screen(pass);
        }
    }

    private void screen(GothicGpu.Pass pass) {
        pass.vertices(this.quad);
        pass.indices(this.quadIndices);
        pass.draw(0, 6);
    }

    private void closeTargets() {
        if (this.weapon != null) {
            ArrayList<GothicGpu.Tex> arrayList =
                    new ArrayList<>(
                            List.of(
                                    this.weapon,
                                    this.effects,
                                    this.depth,
                                    this.bright,
                                    this.world));
            arrayList.addAll(List.of(this.blurA));
            arrayList.addAll(List.of(this.blurB));
            if (this.worldLens != null) {
                arrayList.add(this.worldLens);
            }

            if (this.worldFx != null) {
                arrayList.add(this.worldFx);
            }

            for (GothicGpu.Tex tex : (Iterable<GothicGpu.Tex>) arrayList) {
                tex.close();
            }

            this.weapon = this.worldLens = this.worldFx = null;
        }
    }

    public void close() {
        this.closeTargets();
        if (this.worldDepth != null) {
            this.worldDepth.close();
        }

        this.worldDepth = null;
        this.seen = false;

        for (GothicRenderer.Mesh mesh : this.meshes.values()) {
            mesh.close();
        }

        this.meshes.clear();

        for (int i = 0; i < 3; i++) {
            if (this.fx[i] != null) {
                this.fx[i].close();
            }

            if (this.uniforms[i] != null) {
                this.uniforms[i].close();
            }

            this.fx[i] = this.uniforms[i] = null;
        }

        if (this.quad != null) {
            this.quad.close();
        }

        if (this.quadIndices != null) {
            this.quadIndices.close();
        }

        if (this.blur != null) {
            this.blur.close();
        }

        this.quad = this.quadIndices = this.blur = null;
        this.fxQuads = 0;
        GothicGpu.release();
    }

    private static final class Mesh {
        final GpuBuffer indices;
        final GpuBuffer[] vertices = new GpuBuffer[3];

        Mesh(GothicFrame.Batch batch) {
            this.indices = GothicGpu.buffer("Gothic indices", 72, batch.indexCount * 4);
            ByteBuffer byteBuffer = MemoryUtil.memAlloc(batch.indexCount * 4);

            try {
                byteBuffer.asIntBuffer().put(batch.indices.duplicate());
                GothicGpu.write(this.indices, 0, byteBuffer);
            } finally {
                MemoryUtil.memFree(byteBuffer);
            }

            for (int i = 0; i < 3; i++) {
                this.vertices[i] = GothicGpu.buffer("Gothic vertices", 40, batch.vertices.capacity());
            }
        }

        void close() {
            this.indices.close();

            for (GpuBuffer gpuBuffer : this.vertices) {
                gpuBuffer.close();
            }
        }

    }
}
