package dev.clarity.render.gothic;

import com.mojang.renderpearl.api.buffers.GpuBuffer;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import dev.clarity.Clarity;
import dev.clarity.render.gothic.kit.GMath;
import dev.clarity.render.gothic.kit.GothicDraw;
import dev.clarity.render.gothic.kit.GothicFx;
import dev.clarity.render.gothic.kit.GothicMesh;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;

final class CosmeticRenderer {
    private static final int RING = 3;
    private static final int LEVELS = 5;
    private static final int SCENE = 512;
    private static final int PART = 240;
    private static final int FLOATS = 8;
    private static final long KEEP = 60000000000L;
    private static final String[] MAPS = new String[] {"_albedo", "_orm", "_normal", "_emissive"};
    private static final String[] SPRITES =
            new String[] {"c/footprint", "c/fx_smoke", null, null, "c/fx_ember", "c/fx_halo"};
    private static final String[] BRIGHT = new String[] {"GlowLayer"};
    private static final String[] GLOW =
            new String[] {"World", "Bloom0", "Bloom1", "Bloom2", "Bloom3", "Bloom4"};
    private static final int[] PIPES =
            new int[] {14, 15, 16, 17, 18, 19, 20, 21, 22, 24, 25, 26, 27, 28, 6, 29};
    private static final Set<String> ARMS =
            Set.of("ak47", "pistol", "dagger", "bow", "sniper", "scope");
    private final Map<String, CosmeticRenderer.Mesh> meshes = new HashMap<>();
    private final GpuBuffer[] uniforms = new GpuBuffer[3];
    private final GpuBuffer[] fx = new GpuBuffer[3];
    private int ring;
    private int uniformSize;
    private int fxQuads;
    private int partStride;
    private int sceneStride;
    private int compiled;
    private GpuBuffer quad;
    private GpuBuffer quadIndices;
    private GpuBuffer blur;
    private GothicGpu.Tex glow;
    private GothicGpu.Tex bright;
    private GothicGpu.Tex world;
    private final GothicGpu.Tex[] blurA = new GothicGpu.Tex[5];
    private final GothicGpu.Tex[] blurB = new GothicGpu.Tex[5];
    private int[] sizes;
    private int blurStride;
    private static final float[] MOON = new float[] {0.6751587F, 0.6137806F, -0.40918708F, 0.0F};
    private static final float[] RIM = new float[] {-0.78811F, 0.394055F, -0.472866F, 0.0F};
    private static final float[] MOON_LIGHT = new float[] {2.0807202F, 1.910771F, 1.8924077F, 0.0F};
    private static final float[] RIM_LIGHT = new float[] {0.6F, 0.15249121F, 0.0613452F, 0.0F};

    static String[] screenSamplers(int i) {
        return i == 29 ? GLOW : BRIGHT;
    }

    boolean pipelines() {
        if (this.compiled < PIPES.length) {
            if (!GothicGpu.pipeline(PIPES[this.compiled])) {
                return false;
            }

            this.compiled++;
            return false;
        } else {
            for (int i : PIPES) {
                if (!GothicGpu.pipeline(i)) {
                    return false;
                }
            }

            return true;
        }
    }

    private static String texture(String string, int i) {
        String string4 = ARMS.contains(string) ? "" : "c/";
        String string3 = String.valueOf(MAPS[i]);
        String string2 = String.valueOf(string);
        String string1 = String.valueOf(string4);
        return string1 + string2 + string3;
    }

    boolean ready(String... strings) {
        boolean bl = true;

        for (String string : strings) {
            bl &= this.mesh(string) != null & textures(string);
        }

        return bl;
    }

    boolean sprites() {
        boolean bl = GothicAssets.texture("c/env_rgbm") != null;

        for (String string : SPRITES) {
            if (string != null) {
                bl &= GothicAssets.texture(string) != null;
            }
        }

        return bl;
    }

    private static boolean textures(String string) {
        boolean bl = true;

        for (int i = 0; i < MAPS.length; i++) {
            bl &= GothicAssets.texture(texture(string, i)) != null;
        }

        return bl;
    }

    private CosmeticRenderer.Mesh mesh(String string) {
        CosmeticRenderer.Mesh mesh = (CosmeticRenderer.Mesh) this.meshes.get(string);
        if (mesh == null) {
            CosmeticRenderer.Mesh mesh1 = new CosmeticRenderer.Mesh();
            this.meshes.put(string, mesh1);
            GothicAssets.async(
                    () -> {
                        try {
                            read(mesh1, GothicMesh.read(GothicAssets.mesh(string)));
                        } catch (Throwable throwable) {
                            Logger logger = Clarity.LOGGER;
                            String string2 = String.valueOf(string);
                            logger.warn("[Clarity] Could not read gothic model " + string2, throwable);
                        }
                    });
            mesh = mesh1;
        }

        mesh.used = System.nanoTime();
        if (mesh.vertices == null) {
            if (!mesh.read) {
                return null;
            }

            mesh.vertices = upload("Gothic cosmetic vertices", 40, mesh.v, null);
            mesh.indices = upload("Gothic cosmetic indices", 72, null, mesh.i);
            mesh.v = null;
            mesh.i = null;
        }

        return mesh;
    }

    private static GpuBuffer upload(String string, int i, float[] f, int[] j) {
        ByteBuffer byteBuffer = MemoryUtil.memAlloc((f == null ? j.length : f.length) * 4);

        try {
            if (f != null) {
                byteBuffer.asFloatBuffer().put(f);
            } else {
                byteBuffer.asIntBuffer().put(j);
            }

            GpuBuffer gpuBuffer = GothicGpu.buffer(string, i, byteBuffer.capacity());
            GothicGpu.write(gpuBuffer, 0, byteBuffer);
            return gpuBuffer;
        } finally {
            MemoryUtil.memFree(byteBuffer);
        }
    }

    private static void read(CosmeticRenderer.Mesh mesh, GothicMesh gothicMesh) {
        int i = 0;
        int j = 0;

        for (GothicMesh.Part part : gothicMesh.parts.values()) {
            i += part.vertices.length;
            j += part.indices.length;
        }

        float[] n = new float[i];
        int[] o = new int[j];
        int k = 0;
        int l = 0;

        for (var entry : gothicMesh.parts.entrySet()) {
            GothicMesh.Part part1 = (GothicMesh.Part) entry.getValue();
            float[] f = new float[] {1.0E9F, 1.0E9F, 1.0E9F};
            float[] g = new float[] {-1.0E9F, -1.0E9F, -1.0E9F};

            for (int b = 0; b < part1.vertices.length; b += 8) {
                for (int m = 0; m < 3; m++) {
                    f[m] = Math.min(f[m], part1.vertices[b + m]);
                    g[m] = Math.max(g[m], part1.vertices[b + m]);
                }
            }

            System.arraycopy(part1.vertices, 0, n, k, part1.vertices.length);

            for (int p = 0; p < part1.indices.length; p++) {
                o[l + p] = part1.indices[p] + k / 8;
            }

            float q = g[0] - f[0];
            float r = g[1] - f[1];
            float h = g[2] - f[2];
            mesh.parts.put(
                    (String) entry.getKey(),
                    new CosmeticRenderer.Part(
                            l,
                            part1.indices.length,
                            (f[0] + g[0]) / 2.0F,
                            (f[1] + g[1]) / 2.0F,
                            (f[2] + g[2]) / 2.0F,
                            (float) Math.sqrt(q * q + r * r + h * h) / 2.0F));
            k += part1.vertices.length;
            l += part1.indices.length;
        }

        mesh.v = n;
        mesh.i = o;
        mesh.read = true;
    }

    void trim() {
        long l = System.nanoTime();
        this.meshes
                .entrySet()
                .removeIf(
                        entry -> {
                            CosmeticRenderer.Mesh mesh = (CosmeticRenderer.Mesh) entry.getValue();
                            if (l - mesh.used >= 60000000000L && mesh.vertices != null) {
                                mesh.close();
                                if (!ARMS.contains(entry.getKey())) {
                                    String string = String.valueOf((String) entry.getKey());
                                    GothicAssets.release("c/" + string + "_");
                                }

                                return true;
                            } else {
                                return false;
                            }
                        });
    }

    private static int align(int i, int j) {
        return (i + j - 1) / j * j;
    }

    private void buffers(int i, int j, int k) {
        if (this.quad == null) {
            int l = Math.max(16, GothicGpu.uniformAlignment());
            this.sceneStride = align(512, l);
            this.partStride = align(240, l);
            this.blurStride = align(16, l);
            this.quad = GothicGpu.buffer("Gothic cosmetic screen", 40, 80);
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

        int m = this.sceneStride * i + this.partStride * j;
        if (m > this.uniformSize) {
            this.uniformSize = Math.max(m, Math.max(65536, this.uniformSize * 2));

            for (int n = 0; n < 3; n++) {
                if (this.uniforms[n] != null) {
                    this.uniforms[n].close();
                }

                this.uniforms[n] = GothicGpu.buffer("Gothic cosmetic uniforms", 136, this.uniformSize);
            }
        }

        if (Math.max(1, k) > this.fxQuads) {
            this.fxQuads = Math.max(k, Math.max(1024, this.fxQuads * 2));

            for (int o = 0; o < 3; o++) {
                if (this.fx[o] != null) {
                    this.fx[o].close();
                }

                this.fx[o] = GothicGpu.buffer("Gothic cosmetic effects", 40, this.fxQuads * 4 * 8 * 4);
            }

            if (this.quadIndices != null) {
                this.quadIndices.close();
            }

            int[] p = new int[this.fxQuads * 6];

            for (int q = 0; q < this.fxQuads; q++) {
                int r = q * 6;
                int s = q * 4;
                p[r] = p[r + 3] = s;
                p[r + 1] = s + 1;
                p[r + 2] = p[r + 4] = s + 2;
                p[r + 5] = s + 3;
            }

            this.quadIndices = upload("Gothic cosmetic quads", 72, null, p);
        }
    }

    private void targets(int i, int j) {
        if (this.glow == null || this.glow.width != i || this.glow.height != j) {
            this.closeTargets();
            this.glow = GothicGpu.layer("Gothic glow", i, j);
            this.world = GothicGpu.worldCopy(i, j);
            this.sizes = GothicFrame.bloomSizes(i, j);
            this.bright = GothicGpu.layer("Gothic glow bright", this.sizes[0], this.sizes[1]);

            for (int k = 0; k < 5; k++) {
                GothicGpu.Tex[] texs = this.blurA;
                String string = String.valueOf(k);
                texs[k] =
                        GothicGpu.layer("Gothic glow A" + string, this.sizes[k * 2], this.sizes[k * 2 + 1]);
                texs = this.blurB;
                String string1 = String.valueOf(k);
                texs[k] =
                        GothicGpu.layer(
                                "Gothic glow B" + string1, this.sizes[k * 2], this.sizes[k * 2 + 1]);
            }

            if (this.blur == null) {
                this.blur = GothicGpu.buffer("Gothic glow blur", 136, this.blurStride * 5 * 2);
            }

            ByteBuffer byteBuffer = MemoryUtil.memCalloc(this.blurStride * 5 * 2);

            for (int l = 0; l < 5; l++) {
                int m = l * 2 * this.blurStride;
                byteBuffer
                        .putFloat(m, 1.0F / this.sizes[l * 2])
                        .putFloat(m + 8, GothicFrame.BLUR_RADIUS[l]);
                m += this.blurStride;
                byteBuffer
                        .putFloat(m + 4, 1.0F / this.sizes[l * 2 + 1])
                        .putFloat(m + 8, GothicFrame.BLUR_RADIUS[l]);
            }

            GothicGpu.write(this.blur, 0, byteBuffer);
            MemoryUtil.memFree(byteBuffer);
        }
    }

    private static void put(ByteBuffer byteBuffer, float... f) {
        for (float g : f) {
            byteBuffer.putFloat(g);
        }
    }

    private static void scene(
            ByteBuffer byteBuffer,
            int i,
            CosmeticRenderer.Scene scene,
            Matrix4f matrix4f,
            Matrix4f matrix4f1,
            GMath.V v,
            float[] f,
            float[] g) {
        matrix4f.get(i, byteBuffer);
        matrix4f1.get(i + 64, byteBuffer);
        byteBuffer.position(i + 128);
        float[] h = (float[]) RIM_LIGHT.clone();
        if (scene.themed) {
            GothicTheme.heat(g, h);
        }

        put(byteBuffer, MOON);
        put(byteBuffer, RIM);
        put(byteBuffer, MOON_LIGHT);
        put(byteBuffer, h);

        for (GothicFx.Light light : scene.fx.lights) {
            if (light.power > 0.0) {
                put(
                        byteBuffer,
                        (float) (light.p.x - v.x),
                        (float) (light.p.y - v.y),
                        (float) (light.p.z - v.z),
                        (float) light.radius);
            } else {
                put(byteBuffer, 0.0F, -999.0F, 0.0F, 1.0F);
            }
        }

        for (GothicFx.Light light1 : scene.fx.lights) {
            float j = (float) light1.power;
            float[] k = new float[] {j, j * 0.144128F, j * 0.025187F, 1.6F};
            if (scene.themed) {
                GothicTheme.heat(g, k);
            }

            put(byteBuffer, k);
        }

        put(byteBuffer, (float) (scene.fx.t % 1000.0), 1.0F, f[3], f[4], f[0], f[1], f[2], 1.0F);
        if (scene.themed) {
            put(byteBuffer, g);
        }
    }

    void draw(
            List<CosmeticRenderer.Scene> list,
            Matrix4f matrix4f,
            Matrix4f matrix4f1,
            GMath.V v,
            float[] f,
            float[] g,
            float[] h,
            boolean[] bl) {
        int i = GothicGpu.mainWidth();
        int j = GothicGpu.mainHeight();
        if (i >= 8 && j >= 8) {
            ArrayList<CosmeticRenderer.Item> arrayList = new ArrayList<>();
            int k = 0;

            for (int l = 0; l < list.size(); l++) {
                CosmeticRenderer.Scene scene = (CosmeticRenderer.Scene) list.get(l);
                scene.slot = l;
                scene.quads = k;
                k += scene.fx.floats / 32;

                for (GothicDraw gothicDraw : scene.draws) {
                    if (!(gothicDraw.dissolve >= 0.999)) {
                        CosmeticRenderer.Mesh mesh = this.mesh(gothicDraw.mesh);
                        CosmeticRenderer.Part part =
                                mesh == null
                                        ? null
                                        : (CosmeticRenderer.Part) mesh.parts.get(gothicDraw.part);
                        if (part != null && textures(gothicDraw.set)) {
                            double[] d = gothicDraw.model.e;
                            double e = d[0] * part.x + d[4] * part.y + d[8] * part.z + d[12] - v.x;
                            double m = d[1] * part.x + d[5] * part.y + d[9] * part.z + d[13] - v.y;
                            double n = d[2] * part.x + d[6] * part.y + d[10] * part.z + d[14] - v.z;
                            double o =
                                    Math.max(
                                            Math.max(
                                                    d[0] * d[0] + d[1] * d[1] + d[2] * d[2],
                                                    d[4] * d[4] + d[5] * d[5] + d[6] * d[6]),
                                            d[8] * d[8] + d[9] * d[9] + d[10] * d[10]);
                            if (!(matrix4f1.m02() * e + matrix4f1.m12() * m + matrix4f1.m22() * n
                                    > part.r * Math.sqrt(o))) {
                                arrayList.add(new CosmeticRenderer.Item(gothicDraw, mesh, part, l));
                            }
                        }
                    }
                }
            }

            if (!arrayList.isEmpty() || k != 0) {
                arrayList.sort(
                        Comparator.<CosmeticRenderer.Item, String>comparing(item1 -> item1.draw.set)
                                .thenComparing(item1 -> item1.draw.mesh)
                                .thenComparingInt(item1 -> item1.scene));
                this.buffers(list.size(), arrayList.size(), k);
                this.targets(i, j);
                this.ring = (this.ring + 1) % 3;
                int p = this.sceneStride * list.size();
                ByteBuffer byteBuffer =
                        MemoryUtil.memCalloc(p + this.partStride * arrayList.size());

                try {
                    for (CosmeticRenderer.Scene scene1 :
                            (Iterable<CosmeticRenderer.Scene>) list) {
                        scene(
                                byteBuffer,
                                scene1.slot * this.sceneStride,
                                scene1,
                                matrix4f,
                                matrix4f1,
                                v,
                                f,
                                g);
                    }

                    for (int q = 0; q < arrayList.size(); q++) {
                        CosmeticRenderer.Item item = (CosmeticRenderer.Item) arrayList.get(q);
                        GothicDraw gothicDraw1 = item.draw;
                        byteBuffer.position(p + q * this.partStride);
                        put(byteBuffer, gothicDraw1.matrix(v));
                        put(
                                byteBuffer,
                                (float) gothicDraw1.glow,
                                (float) gothicDraw1.dissolve,
                                gothicDraw1.item != GothicDraw.Item.CAR
                                                && gothicDraw1.item != GothicDraw.Item.EMOTE
                                        ? ((CosmeticRenderer.Scene) list.get(item.scene)).hurt
                                        : 0.0F,
                                0.0F);
                        if (bl[gothicDraw1.item.ordinal()]) {
                            put(byteBuffer, gothicDraw1.item == GothicDraw.Item.WEAPON ? h : g);
                            if (gothicDraw1.set.equals("body")) {
                                byteBuffer.putFloat(p + q * this.partStride + 240 - 16, 2.0F);
                            }
                        }
                    }

                    byteBuffer.clear();
                    GothicGpu.write(this.uniforms[this.ring], 0, byteBuffer);
                } finally {
                    MemoryUtil.memFree(byteBuffer);
                }

                if (k > 0) {
                    ByteBuffer byteBuffer1 = MemoryUtil.memAlloc(k * 8 * 16);

                    try {
                        for (CosmeticRenderer.Scene scene2 :
                                (Iterable<CosmeticRenderer.Scene>) list) {
                            byteBuffer1
                                    .asFloatBuffer()
                                    .put(scene2.fx.vertices, 0, scene2.fx.floats);
                            byteBuffer1.position(byteBuffer1.position() + scene2.fx.floats * 4);
                        }

                        GothicGpu.write(this.fx[this.ring], 0, byteBuffer1.flip());
                    } finally {
                        MemoryUtil.memFree(byteBuffer1);
                    }
                }

                try (GothicGpu.Pass pass = GothicGpu.worldPass("Gothic cosmetics")) {
                    this.bodies(pass, 14, arrayList, p);
                    this.effects(pass, 15, list, false);
                }

                try (GothicGpu.Pass pass1 = GothicGpu.glowPass("Gothic glow", this.glow)) {
                    this.bodies(pass1, 21, arrayList, p);
                    this.effects(pass1, 22, list, true);
                }

                try (GothicGpu.Pass pass2 = GothicGpu.screenPass("Gothic glow bright", this.bright)) {
                    pass2.pipeline(28);
                    pass2.texture("GlowLayer", this.glow, 3);
                    this.screen(pass2);
                }

                for (int r = 0; r < 5; r++) {
                    this.blur(this.blurA[r], r == 0 ? this.bright : this.blurB[r - 1], r * 2);
                    this.blur(this.blurB[r], this.blurA[r], r * 2 + 1);
                }

                GothicGpu.copyMain(this.world);

                try (GothicGpu.Pass pass3 = GothicGpu.mainPass("Gothic glow final")) {
                    pass3.pipeline(29);
                    pass3.texture("World", this.world, 3);

                    for (int s = 0; s < 5; s++) {
                        pass3.texture(GLOW[1 + s], this.blurB[s], 3);
                    }

                    this.screen(pass3);
                }
            }
        }
    }

    private void bodies(GothicGpu.Pass pass, int i, List<CosmeticRenderer.Item> list, int j) {
        if (!list.isEmpty()) {
            pass.pipeline(i);
            pass.texture("EnvMap", GothicAssets.texture("c/env_rgbm"), 2);
            String string = null;
            CosmeticRenderer.Mesh mesh = null;
            int k = -1;

            for (int l = 0; l < list.size(); l++) {
                CosmeticRenderer.Item item = (CosmeticRenderer.Item) list.get(l);
                if (!item.draw.set.equals(string)) {
                    string = item.draw.set;
                    int m = string.equals("body") ? 4 : 1;

                    for (int n = 0; n < MAPS.length; n++) {
                        pass.texture(
                                GothicGpu.BODY_SAMPLERS[n],
                                GothicAssets.texture(texture(string, n)),
                                m);
                    }
                }

                if (item.mesh != mesh) {
                    mesh = item.mesh;
                    pass.vertices(mesh.vertices);
                    pass.indices(mesh.indices);
                }

                if (item.scene != k) {
                    k = item.scene;
                    pass.uniform("GothicScene", this.uniforms[this.ring], k * this.sceneStride, 512);
                }

                pass.uniform("GothicPart", this.uniforms[this.ring], j + l * this.partStride, 240);
                pass.draw(item.part.first, item.part.count);
            }
        }
    }

    private void effects(GothicGpu.Pass pass, int i, List<CosmeticRenderer.Scene> list, boolean bl) {
        for (CosmeticRenderer.Scene scene : (Iterable<CosmeticRenderer.Scene>) list) {
            for (GothicFx.Batch batch : scene.fx.batches) {
                int j = batch.kind.ordinal();
                if (!bl || batch.kind != GothicFx.Kind.SMOKE) {
                    pass.pipeline(i + j);
                    pass.uniform(
                            "GothicScene", this.uniforms[this.ring], scene.slot * this.sceneStride, 512);
                    if (SPRITES[j] != null) {
                        pass.texture("Sprite", GothicAssets.texture(SPRITES[j]), 1);
                    }

                    pass.vertices(this.fx[this.ring]);
                    pass.indices(this.quadIndices);
                    pass.draw((scene.quads + batch.first) * 6, batch.quads * 6);
                }
            }
        }
    }

    private void blur(GothicGpu.Tex tex, GothicGpu.Tex tex1, int i) {
        try (GothicGpu.Pass pass = GothicGpu.screenPass("Gothic glow blur", tex)) {
            pass.pipeline(6);
            pass.texture("Source", tex1, 3);
            pass.uniform("GothicBlur", this.blur, i * this.blurStride, 16);
            this.screen(pass);
        }
    }

    private void screen(GothicGpu.Pass pass) {
        pass.vertices(this.quad);
        pass.indices(this.quadIndices);
        pass.draw(0, 6);
    }

    private void closeTargets() {
        if (this.glow != null) {
            ArrayList<GothicGpu.Tex> arrayList = new ArrayList<>(List.of(this.glow, this.bright, this.world));
            arrayList.addAll(List.of(this.blurA));
            arrayList.addAll(List.of(this.blurB));

            for (GothicGpu.Tex tex : (Iterable<GothicGpu.Tex>) arrayList) {
                tex.close();
            }

            this.glow = null;
        }
    }

    void close() {
        this.closeTargets();

        for (CosmeticRenderer.Mesh mesh : this.meshes.values()) {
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
        this.fxQuads = this.uniformSize = 0;
        GothicAssets.release("c/");
    }

    private record Item(
            GothicDraw draw, CosmeticRenderer.Mesh mesh, CosmeticRenderer.Part part, int scene) {}

    private static final class Mesh {
        GpuBuffer vertices;
        GpuBuffer indices;
        final Map<String, CosmeticRenderer.Part> parts = new HashMap<>();
        volatile float[] v;
        volatile int[] i;
        volatile boolean read;
        long used;

        void close() {
            if (this.vertices != null) {
                this.vertices.close();
                this.indices.close();
            }

            this.vertices = null;
        }
    }

    private record Part(int first, int count, float x, float y, float z, float r) {}

    static final class Scene {
        final List<GothicDraw> draws = new ArrayList<>();
        GothicFx fx;
        float hurt;
        boolean themed;
        int slot;
        int quads;
    }
}
