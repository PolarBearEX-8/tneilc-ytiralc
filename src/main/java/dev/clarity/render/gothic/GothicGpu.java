package dev.clarity.render.gothic;

import com.mojang.blaze3d.pipeline.PipelineBuilder;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.ShaderSource;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.pipeline.ShaderSource.CachedIncludeSource;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFactor;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.IndexType;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import com.mojang.renderpearl.api.pipeline.ShaderType;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout.Builder;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline.Pending;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import dev.clarity.compat.AbstractTexture;
import dev.clarity.util.ClResource;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

public final class GothicGpu {
    public static final int VERTEX = 40;
    public static final int INDEX = 72;
    public static final int UNIFORM = 136;
    public static final int WEAPON = 0;
    public static final int SPRITE_ADD = 1;
    public static final int SPRITE_SMOKE = 2;
    public static final int SPARK = 3;
    public static final int RIBBON = 4;
    public static final int BRIGHT = 5;
    public static final int BLUR = 6;
    public static final int FINAL = 7;
    public static final int WORLD_ADD = 8;
    public static final int WORLD_SMOKE = 9;
    public static final int WORLD_SPARK = 10;
    public static final int WORLD_TRACER = 11;
    public static final int LENS = 12;
    public static final int LENS_FX = 13;
    public static final int SHARED = 8;
    public static final int WEAPONS = 14;
    public static final int BODY = 14;
    public static final int FX = 15;
    public static final int BODY_GLOW = 21;
    public static final int FX_GLOW = 22;
    public static final int GLOW_BRIGHT = 28;
    public static final int GLOW = 29;
    public static final int PIPELINES = 30;
    private static final String[] KINDS =
            new String[] {"print", "smoke", "ribbon", "flame", "ember", "halo"};
    static final String[] BODY_SAMPLERS =
            new String[] {"Albedo", "Orm", "NormalMap", "Emissive", "EnvMap"};
    public static final int WRAP = 0;
    public static final int CLAMP = 1;
    public static final int ENV = 2;
    public static final int SCREEN = 3;
    public static final int POINT = 4;
    private static final RenderPipeline[] PIPES = new RenderPipeline[30];
    private static final GpuSampler[] SAMPLERS = new GpuSampler[5];
    private static final Map<String, String> SOURCES = new ConcurrentHashMap<>();
    private static final ShaderSource SOURCE =
            new ShaderSource() {
                public String getShader(Identifier identifier, ShaderType shaderType) {
                    Map<String, String> map = GothicGpu.SOURCES;
                    String string2 = identifier.getPath();
                    String string1 =
                            String.valueOf(shaderType == ShaderType.VERTEX ? ".vsh" : ".fsh");
                    String string = String.valueOf(string2);
                    return map.computeIfAbsent(string + string1, GothicGpu::shader);
                }

                public CachedIncludeSource getInclude(Identifier identifier) {
                    return null;
                }

                public void close() {}

            };
    private static final CompiledRenderPipeline[] COMPILED = new CompiledRenderPipeline[30];
    private static final CompletableFuture[] COMPILING = new CompletableFuture[30];
    private static PipelineBuilder builder;
    private static RenderPassLayout layerLayout;
    private static RenderPassLayout screenLayout;
    private static RenderPassLayout mainLayout;
    private static RenderPassLayout worldLayout;
    private static RenderPassLayout glowLayout;

    private GothicGpu() {}

    private static RenderPassLayout layout(int i) {
        if (i >= 14 && i < 21) {
            return worldLayout == null
                    ? (worldLayout =
                            RenderPassLayout.simple(
                                    "Gothic world",
                                    main().getFormat(),
                                    new GpuFormat[] {mainDepth().getFormat()}))
                    : worldLayout;
        } else if (i >= 21 && i < 28) {
            return glowLayout == null
                    ? (glowLayout =
                            RenderPassLayout.simple(
                                    "Gothic glow",
                                    GpuFormat.RGBA16_FLOAT,
                                    new GpuFormat[] {mainDepth().getFormat()}))
                    : glowLayout;
        } else if (i <= 4) {
            return layerLayout == null
                    ? (layerLayout =
                            RenderPassLayout.simple(
                                    "Gothic layer",
                                    GpuFormat.RGBA16_FLOAT,
                                    new GpuFormat[] {GpuFormat.D32_FLOAT}))
                    : layerLayout;
        } else if (i != 7 && i != 12 && i != 29) {
            return screenLayout == null
                    ? (screenLayout =
                            RenderPassLayout.simple(
                                    "Gothic screen", GpuFormat.RGBA16_FLOAT, new GpuFormat[0]))
                    : screenLayout;
        } else {
            return mainLayout == null
                    ? (mainLayout =
                            RenderPassLayout.simple(
                                    "Gothic final", main().getFormat(), new GpuFormat[0]))
                    : mainLayout;
        }
    }

    private static String shader(String string) {
        String string1 = string.substring(string.lastIndexOf(47) + 1);
        String string2 = "";
        if (string1.contains(".world.")) {
            string2 = "#define GOTHIC_WORLD\n#define GOTHIC_WORLD_DEPTH\n";
        } else if (string1.contains(".depth.")) {
            string2 = "#define GOTHIC_WORLD_DEPTH\n";
        } else if (string1.contains(".glass.")) {
            string2 = "#define GOTHIC_LENS_FX\n";
        }

        if (string1.contains(".glow.")) {
            String string4 = String.valueOf(string2);
            string2 = string4 + "#define GOTHIC_GLOW\n";
        }

        for (String string3 : KINDS) {
            String string5 = String.valueOf(string3);
            if (string1.contains("." + string5 + ".")) {
                String string7 = String.valueOf(string3.toUpperCase(Locale.ROOT));
                String string6 = String.valueOf(string2);
                string2 = string6 + "#define GOTHIC_" + string7 + "\n";
            }
        }

        String string13 = string1.substring(0, string1.indexOf(46));
        String string9 = String.valueOf(string1.substring(string1.lastIndexOf(46)));
        String string8 = String.valueOf(string13);
        byte[] b = ClResource.bytes(GothicGpu.class, "/assets/clarity/gothic/shaders/core_26_3/" + string8 + string9);
        if (b == null) {
            return null;
        }

        String string11 = new String(b, StandardCharsets.UTF_8);
        String string12;
        if (string2.isEmpty()) {
            string12 = string11;
        } else {
            string13 = "\n";
            String string10 = String.valueOf(string2);
            string12 = string11.replaceFirst(string13, "\n" + string10);
        }

        return string12;
    }

    public static boolean supported() {
        return true;
    }

    public static boolean zeroToOne() {
        return RenderSystem.getDevice().getDeviceInfo().isZZeroToOne();
    }

    public static boolean reversed() {
        return true;
    }

    public static int uniformAlignment() {
        return RenderSystem.getDevice().getDeviceInfo().limits().minUniformOffsetAlignment();
    }

    private static CommandEncoder encoder() {
        return RenderSystem.getDevice().createCommandEncoder();
    }

    private static RenderPipeline cosmetic(int i) {
        boolean bl = i == 14 || i == 21;
        boolean bl1 = i >= 21;
        boolean bl2 = i >= 28;
        int j = !bl && !bl2 ? i - (bl1 ? 22 : 15) : -1;
        String string8;
        if (bl) {
            string8 = "cbody";
        } else {
            String string2 = String.valueOf(bl2 ? "" : KINDS[j]);
            string8 = "cfx." + string2;
        }

        String string = string8;
        Builder builderx = BindGroupLayout.builder();
        VertexFormat.Builder builder1 =
                VertexFormat.builder(0)
                        .addAttribute("Position", GpuFormat.RGB32_FLOAT)
                        .addAttribute("UV0", GpuFormat.RG32_FLOAT);
        if (!bl2) {
            builderx.withUniform("GothicScene", UniformType.UNIFORM_BUFFER);
            builder1.addAttribute("Normal", GpuFormat.RGB32_FLOAT);
        }

        if (bl) {
            builderx.withUniform("GothicPart", UniformType.UNIFORM_BUFFER);
        }

        for (String string1 :
                bl
                        ? BODY_SAMPLERS
                        : (bl2
                                ? CosmeticRenderer.screenSamplers(i)
                                : (j != 2 && j != 3 ? new String[] {"Sprite"} : new String[0]))) {
            builderx.withUniform(string1, UniformType.COMBINED_IMAGE_SAMPLER);
        }

        Optional optional = !bl && !bl2 ? Optional.of(blend(j, bl1)) : Optional.empty();
        RenderPipeline.Builder builder3 =
                RenderPipeline.builder(new Snippet[0]);
        String string9 = "clarity";
        String string3 = String.valueOf(i);
        RenderPipeline.Builder builder4 =
                builder3.withLocation(Identifier.fromNamespaceAndPath(string9, "pipeline/gothic_" + string3));
        string9 = "clarity";
        String string4 = String.valueOf(bl2 ? "screen" : string);
        RenderPipeline.Builder builder5 =
                builder4.withVertexShader(
                        Identifier.fromNamespaceAndPath(string9, "gothic_" + string4));
        string9 = "clarity";
        String string10;
        if (i == 29) {
            string10 = "cglow";
        } else if (bl2) {
            string10 = "cbright";
        } else {
            String string6 = String.valueOf(bl1 ? ".glow" : "");
            String string5 = String.valueOf(string);
            string10 = string5 + string6;
        }

        String string7 = String.valueOf(string10);
        RenderPipeline.Builder builder2 =
                builder5.withFragmentShader(
                                Identifier.fromNamespaceAndPath(string9, "gothic_" + string7))
                        .withBindGroupLayout(builderx.build())
                        .withVertexBinding(0, builder1.build())
                        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                        .withColorTargetState(new ColorTargetState(optional, 15))
                        .withCull(bl);
        if (!bl2) {
            builder2.withDepthStencilState(
                    new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, i == 14));
        }

        return builder2.build();
    }

    private static BlendFunction blend(int i, boolean bl) {
        if (bl) {
            return new BlendFunction(
                    BlendFactor.ONE, BlendFactor.ONE, BlendFactor.ONE, BlendFactor.ONE);
        } else {
            return i == 1
                    ? new BlendFunction(
                            BlendFactor.SRC_ALPHA,
                            BlendFactor.ONE_MINUS_SRC_ALPHA,
                            BlendFactor.ONE,
                            BlendFactor.ONE_MINUS_SRC_ALPHA)
                    : new BlendFunction(
                            BlendFactor.ONE,
                            BlendFactor.ONE_MINUS_SRC_ALPHA,
                            BlendFactor.ONE,
                            BlendFactor.ONE_MINUS_SRC_ALPHA);
        }
    }

    private static RenderPipeline build(int i) {
        if (i >= 14) {
            return cosmetic(i);
        }

        String[] strings =
                new String[] {
                    "weapon",
                    "sprite",
                    "sprite",
                    "spark",
                    "ribbon",
                    "bright",
                    "blur",
                    "final",
                    "sprite.world",
                    "sprite.world",
                    "spark.world",
                    "tracer.world",
                    "lens.depth",
                    "lens.glass"
                };
        boolean bl = i >= 8 && i <= 11;
        boolean bl1 = bl || i >= 1 && i <= 4;
        Builder builderx = BindGroupLayout.builder();
        VertexFormat.Builder builder1 =
                VertexFormat.builder(0)
                        .addAttribute("Position", GpuFormat.RGB32_FLOAT)
                        .addAttribute("UV0", GpuFormat.RG32_FLOAT);
        String[] strings1 =
                i == 0
                        ? GothicRenderer.MATERIAL_SAMPLERS
                        : (i == 4
                                ? new String[0]
                                : (i < 4
                                        ? new String[] {"Sprite"}
                                        : (i == 11
                                                ? new String[] {"WorldDepth"}
                                                : (bl
                                                        ? new String[] {"Sprite", "WorldDepth"}
                                                        : GothicRenderer.screenSamplers(i)))));
        if (i <= 4 || bl || i == 12) {
            builderx.withUniform("GothicFrame", UniformType.UNIFORM_BUFFER);
        }

        if (bl || i >= 12) {
            builderx.withUniform("GothicLens", UniformType.UNIFORM_BUFFER);
        }

        if (i == 0) {
            builderx.withUniform("GothicMaterial", UniformType.UNIFORM_BUFFER);
            builder1.addAttribute("Normal", GpuFormat.RGB32_FLOAT);
        } else if (bl1) {
            builder1.addAttribute("Color", GpuFormat.RGBA8_UNORM);
        }

        if (i == 6) {
            builderx.withUniform("GothicBlur", UniformType.UNIFORM_BUFFER);
        }

        for (String string : strings1) {
            builderx.withUniform(string, UniformType.COMBINED_IMAGE_SAMPLER);
        }

        Optional optional =
                !bl1
                        ? Optional.empty()
                        : Optional.of(
                                i != 2 && i != 9
                                        ? new BlendFunction(
                                                BlendFactor.SRC_ALPHA,
                                                BlendFactor.ONE,
                                                BlendFactor.ZERO,
                                                BlendFactor.ONE)
                                        : new BlendFunction(
                                                BlendFactor.SRC_ALPHA,
                                                BlendFactor.ONE_MINUS_SRC_ALPHA,
                                                BlendFactor.ONE,
                                                BlendFactor.ONE_MINUS_SRC_ALPHA));
        RenderPipeline.Builder builder3 =
                RenderPipeline.builder(new Snippet[0]);
        String string4 = "clarity";
        String string1 = String.valueOf(i);
        builder3 =
                builder3.withLocation(Identifier.fromNamespaceAndPath(string4, "pipeline/gothic_" + string1));
        string4 = "clarity";
        String string2 = String.valueOf(i == 0 ? "weapon" : (bl1 ? "fx" : "screen"));
        builder3 =
                builder3.withVertexShader(
                        Identifier.fromNamespaceAndPath(string4, "gothic_" + string2));
        string4 = "clarity";
        String string3 = String.valueOf(strings[i]);
        RenderPipeline.Builder builder2 =
                builder3.withFragmentShader(
                                Identifier.fromNamespaceAndPath(string4, "gothic_" + string3))
                        .withBindGroupLayout(builderx.build())
                        .withVertexBinding(0, builder1.build())
                        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                        .withColorTargetState(new ColorTargetState(optional, 15))
                        .withCull(i == 0);
        if (i <= 4) {
            builder2.withDepthStencilState(
                    new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, i == 0));
        }

        return builder2.build();
    }

    public static boolean pipeline(int i) {
        if (COMPILED[i] != null) {
            return true;
        }

        if (PIPES[i] == null) {
            PIPES[i] = build(i);
        }

        if (COMPILING[i] == null) {
            if (builder == null) {
                builder = new PipelineBuilder(RenderSystem.getDevice());
            }

            COMPILING[i] =
                    builder.compilePipeline(
                            PIPES[i], layout(i).subpass(0), SOURCE, GothicAssets::async);
        }

        if (!COMPILING[i].isDone()) {
            return false;
        } else {
            COMPILED[i] = ((Pending) COMPILING[i].join()).finishCompile();
            if (COMPILED[i] == null) {
                String string = String.valueOf(i);
                throw new IllegalStateException("shader " + string);
            } else {
                return true;
            }
        }
    }

    private static GpuSampler sampler(int i) {
        if (SAMPLERS[i] == null) {
            GpuDevice gpuDevice = RenderSystem.getDevice();
            int j =
                    i != 0 && i != 1
                            ? 1
                            : Math.max(
                                    1,
                                    Math.min(
                                            8, gpuDevice.getDeviceInfo().limits().maxAnisotropy()));
            SAMPLERS[i] =
                    gpuDevice.createSampler(
                            i != 0 && i != 2 ? AddressMode.CLAMP_TO_EDGE : AddressMode.REPEAT,
                            i == 0 ? AddressMode.REPEAT : AddressMode.CLAMP_TO_EDGE,
                            i == 4 ? FilterMode.NEAREST : FilterMode.LINEAR,
                            i == 4 ? FilterMode.NEAREST : FilterMode.LINEAR,
                            j,
                            i >= 2 ? OptionalDouble.of(0.0) : OptionalDouble.empty());
        }

        return SAMPLERS[i];
    }

    public static GothicGpu.Tex image(String string, int i, int j, int k) {
        return new GothicGpu.Tex(
                RenderSystem.getDevice()
                        .createTexture(string, 5, GpuFormat.RGBA8_UNORM, i, j, 1, k),
                i,
                j);
    }

    public static GothicGpu.Tex layer(String string, int i, int j) {
        return new GothicGpu.Tex(
                RenderSystem.getDevice()
                        .createTexture(string, 12, GpuFormat.RGBA16_FLOAT, i, j, 1, 1),
                i,
                j);
    }

    public static GothicGpu.Tex depth(String string, int i, int j) {
        return new GothicGpu.Tex(
                RenderSystem.getDevice().createTexture(string, 12, GpuFormat.D32_FLOAT, i, j, 1, 1),
                i,
                j);
    }

    private static GpuTexture main() {
        return Minecraft.getInstance().gameRenderer.mainRenderTarget().getColorTexture();
    }

    public static int mainWidth() {
        RenderTarget renderTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        return renderTarget.width;
    }

    public static int mainHeight() {
        RenderTarget renderTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        return renderTarget.height;
    }

    public static GothicGpu.Tex worldCopy(int i, int j) {
        return new GothicGpu.Tex(
                RenderSystem.getDevice()
                        .createTexture("Gothic world", 5, main().getFormat(), i, j, 1, 1),
                i,
                j);
    }

    public static GothicGpu.Tex worldTarget(int i, int j) {
        return new GothicGpu.Tex(
                RenderSystem.getDevice()
                        .createTexture("Gothic lens", 12, main().getFormat(), i, j, 1, 1),
                i,
                j);
    }

    private static GpuTexture mainDepth() {
        return Minecraft.getInstance().gameRenderer.mainRenderTarget().getDepthTexture();
    }

    public static GothicGpu.Tex depthCopy(int i, int j) {
        return new GothicGpu.Tex(
                RenderSystem.getDevice()
                        .createTexture("Gothic world depth", 5, mainDepth().getFormat(), i, j, 1, 1),
                i,
                j);
    }

    public static void copyDepth(GothicGpu.Tex tex) {
        encoder()
                .copyTextureToTexture(
                        mainDepth(), tex.texture, 0, 0, 0, 0, 0, tex.width, tex.height);
    }

    public static void copyMain(GothicGpu.Tex tex) {
        encoder().copyTextureToTexture(main(), tex.texture, 0, 0, 0, 0, 0, tex.width, tex.height);
    }

    public static void upload(
            GothicGpu.Tex tex, ByteBuffer byteBuffer, int i, int j, int k, int l) {
        encoder().writeToTexture(tex.texture, byteBuffer, i, 0, 0, j, k, l);
    }

    public static GpuBuffer buffer(String string, int i, int j) {
        return RenderSystem.getDevice().createBuffer(() -> string, i, j);
    }

    public static void write(GpuBuffer gpuBuffer, int i, ByteBuffer byteBuffer) {
        encoder().writeToBuffer(gpuBuffer.slice(i, byteBuffer.remaining()), byteBuffer);
    }

    public static GothicGpu.Pass layerPass(
            String string, GothicGpu.Tex tex, GothicGpu.Tex tex1, boolean bl, boolean bl1) {
        return new GothicGpu.Pass(
                encoder()
                        .createRenderPass(
                                () -> string,
                                layout(0),
                                tex.view,
                                bl
                                        ? Optional.of(new Vector4f(0.0F, 0.0F, 0.0F, 0.0F))
                                        : Optional.empty(),
                                tex1.view,
                                bl1 ? OptionalDouble.of(0.0) : OptionalDouble.empty()));
    }

    public static GothicGpu.Pass clearPass(String string, GothicGpu.Tex tex) {
        return new GothicGpu.Pass(
                encoder()
                        .createRenderPass(
                                () -> string,
                                layout(5),
                                tex.view,
                                Optional.of(new Vector4f(0.0F, 0.0F, 0.0F, 0.0F))));
    }

    public static GothicGpu.Pass lensPass(String string, GothicGpu.Tex tex) {
        return new GothicGpu.Pass(
                encoder().createRenderPass(() -> string, layout(12), tex.view, Optional.empty()));
    }

    public static GothicGpu.Pass screenPass(String string, GothicGpu.Tex tex) {
        return new GothicGpu.Pass(
                encoder().createRenderPass(() -> string, layout(5), tex.view, Optional.empty()));
    }

    public static GothicGpu.Pass mainPass(String string) {
        return new GothicGpu.Pass(
                encoder()
                        .createRenderPass(
                                () -> string,
                                layout(7),
                                Minecraft.getInstance()
                                        .gameRenderer
                                        .mainRenderTarget()
                                        .getColorTextureView(),
                                Optional.empty()));
    }

    public static GothicGpu.Pass worldPass(String string) {
        RenderTarget renderTarget = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        return new GothicGpu.Pass(
                encoder()
                        .createRenderPass(
                                () -> string,
                                layout(14),
                                renderTarget.getColorTextureView(),
                                Optional.empty(),
                                renderTarget.getDepthTextureView(),
                                OptionalDouble.empty()));
    }

    public static GothicGpu.Pass glowPass(String string, GothicGpu.Tex tex) {
        return new GothicGpu.Pass(
                encoder()
                        .createRenderPass(
                                () -> string,
                                layout(21),
                                tex.view,
                                Optional.of(new Vector4f(0.0F, 0.0F, 0.0F, 0.0F)),
                                Minecraft.getInstance()
                                        .gameRenderer
                                        .mainRenderTarget()
                                        .getDepthTextureView(),
                                OptionalDouble.empty()));
    }

    public static void release() {
        for (int i = 0; i < 30; i++) {
            if (COMPILED[i] != null) {
                COMPILED[i].close();
            } else if (COMPILING[i] != null) {
                COMPILING[i].thenAccept(
                        pending ->
                                Minecraft.getInstance()
                                        .execute(
                                                () -> {
                                                    CompiledRenderPipeline compiledRenderPipeline =
                                                            ((Pending) pending).finishCompile();
                                                    if (compiledRenderPipeline != null) {
                                                        compiledRenderPipeline.close();
                                                    }
                                                }));
            }

            COMPILED[i] = null;
            COMPILING[i] = null;
        }

        builder = null;

        for (int j = 0; j < SAMPLERS.length; j++) {
            if (SAMPLERS[j] != null) {
                SAMPLERS[j].close();
                SAMPLERS[j] = null;
            }
        }
    }

    public static final class Pass implements AutoCloseable {
        private final RenderPass pass;

        Pass(RenderPass renderPass) {
            this.pass = renderPass;
        }

        public void pipeline(int i) {
            this.pass.setPipeline(GothicGpu.COMPILED[i]);
        }

        public void texture(String string, GothicGpu.Tex tex, int i) {
            this.pass.setUniform(string, tex.view, GothicGpu.sampler(i));
        }

        public void uniform(String string, GpuBuffer gpuBuffer, int i, int j) {
            this.pass.setUniform(string, gpuBuffer.slice(i, j));
        }

        public void vertices(GpuBuffer gpuBuffer) {
            this.pass.setVertexBuffer(0, gpuBuffer.slice());
        }

        public void indices(GpuBuffer gpuBuffer) {
            this.pass.setIndexBuffer(gpuBuffer, IndexType.INT);
        }

        public void draw(int i, int j) {
            this.pass.drawIndexed(j, 1, i, 0, 0);
        }

        @Override
        public void close() {
            this.pass.close();
        }
    }

    public static final class Tex {
        final GpuTexture texture;
        final GpuTextureView view;
        public final int width;
        public final int height;

        Tex(GpuTexture gpuTexture, int i, int j) {
            this.texture = gpuTexture;
            this.view = RenderSystem.getDevice().createTextureView(gpuTexture);
            this.width = i;
            this.height = j;
        }

        public void close() {
            this.view.close();
            this.texture.close();
        }
    }

    public static final class WorldTexture extends AbstractTexture {
        public WorldTexture(String string, int i, int j, byte[][] b) {
            int k = Math.min(b.length, 32 - Integer.numberOfLeadingZeros(Math.min(i, j)));
            this.texture =
                    RenderSystem.getDevice()
                            .createTexture(string, 5, GpuFormat.RGBA8_UNORM, i, j, 1, k);
            this.textureView = RenderSystem.getDevice().createTextureView(this.texture);
            this.sampler =
                    RenderSystem.getSamplerCache()
                            .getSampler(
                                    AddressMode.REPEAT,
                                    AddressMode.REPEAT,
                                    FilterMode.LINEAR,
                                    FilterMode.LINEAR,
                                    true);

            for (int l = 0; l < k; l++) {
                ByteBuffer byteBuffer = MemoryUtil.memAlloc(b[l].length);

                try {
                    GothicGpu.encoder()
                            .writeToTexture(
                                    this.texture,
                                    byteBuffer.put(b[l]).flip(),
                                    l,
                                    0,
                                    0,
                                    0,
                                    Math.max(1, i >> l),
                                    Math.max(1, j >> l));
                } finally {
                    MemoryUtil.memFree(byteBuffer);
                }
            }
        }
    }
}
