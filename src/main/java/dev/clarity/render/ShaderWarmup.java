package dev.clarity.render;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.function.BooleanSupplier;
import dev.clarity.Clarity;
import dev.clarity.Unload;
import dev.clarity.config.ClarityConfig;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.ModuleRegistry;
import dev.clarity.render.compat.GlStateManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;

public final class ShaderWarmup {
    private static final int NONE = 0;
    private static final int FLUSH = 1;
    private static final int INSTANCED = 2;
    private static final int MAX_IN_FLIGHT = 6;
    private static final long PLAY_BUDGET = 1500000L;
    private static final long LOADING_BUDGET = 40000000L;
    private static final long REPLAN_GAP = 250000000L;
    private static final ArrayDeque<ShaderWarmup.Job> queue = new ArrayDeque<>();
    private static final Set<String> queued = new HashSet<>();
    private static final Map<String, Shader> pending = new LinkedHashMap<>();
    private static final Map<String, ShaderWarmup.Job> pendingJobs = new HashMap<>();
    private static final Map<String, Shader> built = new HashMap<>();
    private static final Set<String> claimed = new HashSet<>();
    private static final ArrayDeque<String> textures = new ArrayDeque<>();
    private static final Set<String> loadedTextures = new HashSet<>();
    private static final List<BooleanSupplier> tasks = new ArrayList<>();
    private static Object lastLevel;
    private static int seenRevision = Integer.MIN_VALUE;
    private static long lastPlan;
    private static boolean idle = true;
    private static long runStart;
    private static double runThreadMillis;
    private static int runCount;
    private static int fbo;
    private static int colorTex;
    private static int depthTex;
    private static int vao;
    private static int vbo;
    private static int emptyVao;
    private static boolean targetFailed;

    private ShaderWarmup() {}

    public static Shader take(String string, String string1) {
        String string4 = String.valueOf(string1);
        String string3 = String.valueOf(string);
        String string2 = string3 + "/" + string4;
        claimed.add(string2);
        Shader shader = (Shader) built.remove(string2);
        if (shader != null) {
            return shader;
        }

        shader = (Shader) pending.remove(string2);
        pendingJobs.remove(string2);
        return shader != null ? shader.finish("on demand before warm up finished") : null;
    }

    public static Shader claim(String string, String string1) {
        Shader shader = take(string, string1);
        return shader != null ? shader : Shader.start(string, string1).finish("on demand");
    }

    public static void frame() {
        if (!Unload.isUnloaded()) {
            try {
                Minecraft minecraft = Minecraft.getInstance();
                ClientLevel clientLevel = minecraft.level;
                if (clientLevel != lastLevel) {
                    lastLevel = clientLevel;
                    seenRevision = Integer.MIN_VALUE;
                }

                if (clientLevel == null) {
                    return;
                }

                int i = ClarityConfig.revision();
                if (i != seenRevision) {
                    long l = System.nanoTime();
                    if (seenRevision == Integer.MIN_VALUE || l - lastPlan >= 250000000L) {
                        seenRevision = i;
                        lastPlan = l;
                        plan();
                    }
                }

                if (!idle) {
                    step(minecraft.gui.screen() instanceof LevelLoadingScreen);
                }
            } catch (Throwable throwable) {
                idle = true;
                Clarity.LOGGER.warn("[Clarity] Warm Start stopped", throwable);
            }
        }
    }

    private static void plan() {
        ShaderWarmup.Plan plan = new ShaderWarmup.Plan();

        for (ModuleBase moduleBase : ModuleRegistry.all()) {
            if (moduleBase.isEnabled()) {
                try {
                    moduleBase.warmup(plan);
                } catch (Throwable throwable) {
                }
            }
        }

        for (ShaderWarmup.Job job : plan.jobs.values()) {
            String string = job.key();
            if (!claimed.contains(string)
                    && !built.containsKey(string)
                    && !pending.containsKey(string)
                    && queued.add(string)) {
                queue.add(job);
            }
        }

        for (String string1 : plan.textures) {
            if (loadedTextures.add(string1)) {
                textures.add(string1);
            }
        }

        tasks.addAll(plan.tasks);
        if (idle && (!queue.isEmpty() || !textures.isEmpty() || !tasks.isEmpty())) {
            idle = false;
            runStart = System.nanoTime();
            runThreadMillis = 0.0;
            runCount = 0;
        }
    }

    private static void step(boolean bl) {
        long l = System.nanoTime();
        long m = l + (bl ? 40000000L : 1500000L);
        boolean bl1 = Shader.parallel();
        Iterator<Map.Entry<String, Shader>> iterator = pending.entrySet().iterator();

        while (iterator.hasNext()) {
            Map.Entry<String, Shader> entry = iterator.next();
            Shader shader = (Shader) entry.getValue();
            if (shader.ready()) {
                iterator.remove();
                ShaderWarmup.Job job = (ShaderWarmup.Job) pendingJobs.remove(entry.getKey());
                complete((String) entry.getKey(), shader, job);
                if (System.nanoTime() >= m) {
                    break;
                }
            }
        }

        while (!queue.isEmpty()
                && System.nanoTime() < m
                && (bl1 ? pending.size() < 6 : pending.isEmpty())) {
            ShaderWarmup.Job job1 = (ShaderWarmup.Job) queue.poll();
            String string = job1.key();
            queued.remove(string);
            if (!claimed.contains(string) && !built.containsKey(string)) {
                Shader shader1;
                try {
                    shader1 = Shader.start(job1.folder(), job1.spec());
                } catch (Throwable throwable1) {
                    continue;
                }

                if (bl1) {
                    pending.put(string, shader1);
                    pendingJobs.put(string, job1);
                } else {
                    complete(string, shader1, job1);
                    if (!bl) {
                        break;
                    }
                }
            }
        }

        if (!textures.isEmpty() && (bl || System.nanoTime() < m)) {
            try {
                FxTextures.get((String) textures.poll());
            } catch (Throwable throwable) {
            }
        }

        if (!tasks.isEmpty()) {
            tasks.removeIf(ShaderWarmup::done);
        }

        if (queue.isEmpty() && pending.isEmpty() && textures.isEmpty() && tasks.isEmpty()) {
            idle = true;
            if (runCount > 0) {
                Clarity.LOGGER.info(
                        String.format(
                                "[Clarity] Warm Start built %d shaders, %.2f ms on the render thread over %.0f ms, parallel compile %s",
                                runCount,
                                runThreadMillis,
                                (System.nanoTime() - runStart) / 1000000.0,
                                bl1 ? "on" : "off"));
            }
        }
    }

    private static boolean done(BooleanSupplier booleanSupplier) {
        try {
            return booleanSupplier.getAsBoolean();
        } catch (Throwable throwable) {
            return true;
        }
    }

    private static void complete(String string, Shader shader, ShaderWarmup.Job job) {
        long l = System.nanoTime();

        try {
            shader.finish("by Warm Start");
        } catch (Throwable throwable1) {
            return;
        }

        try {
            if (job != null && job.kind() != 0) {
                prime(shader, job);
            }
        } catch (Throwable throwable) {
        }

        built.put(string, shader);
        runCount++;
        runThreadMillis =
                runThreadMillis
                        + (shader.renderThreadMillis() + (System.nanoTime() - l) / 1000000.0);
    }

    private static void prime(Shader shader, ShaderWarmup.Job job) {
        if (!targetFailed) {
            try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                if (fbo == 0 && !createTarget()) {
                    return;
                }

                GL30.glBindFramebuffer(36160, fbo);
                GL11.glViewport(0, 0, 1, 1);
                GlStateManager._disableScissorTest();
                GlStateManager._disableCull();
                GlStateManager._depthMask(job.depthWrite() && !job.throughWalls());
                if (job.throughWalls()) {
                    GlStateManager._disableDepthTest();
                } else {
                    GlStateManager._enableDepthTest();
                    GlStateManager._depthFunc(518);
                }

                GlStateManager._enableBlend();
                GlStateManager._blendFuncSeparate(1, 771, 1, 771);
                GL14.glBlendEquation(32774);
                shader.bind();
                if (job.kind() == 1) {
                    GL30.glBindVertexArray(vao);
                    GL11.glDrawArrays(4, 0, 3);
                } else {
                    GL30.glBindVertexArray(emptyVao);
                    GL31.glDrawArraysInstanced(5, 0, 4, 1);
                }

                shader.unbind();
                GL30.glBindVertexArray(0);
            }
        }
    }

    private static boolean createTarget() {
        colorTex = GL11.glGenTextures();
        GlStateManager._bindTexture(colorTex);
        GL11.glTexImage2D(3553, 0, 32856, 1, 1, 0, 6408, 5121, (ByteBuffer) null);
        depthTex = GL11.glGenTextures();
        GlStateManager._bindTexture(depthTex);
        GL11.glTexImage2D(3553, 0, 33191, 1, 1, 0, 6402, 5126, (ByteBuffer) null);
        fbo = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(36160, fbo);
        GL30.glFramebufferTexture2D(36160, 36064, 3553, colorTex, 0);
        GL30.glFramebufferTexture2D(36160, 36096, 3553, depthTex, 0);
        if (GL30.glCheckFramebufferStatus(36160) != 36053) {
            GL30.glDeleteFramebuffers(fbo);
            GL11.glDeleteTextures(colorTex);
            GL11.glDeleteTextures(depthTex);
            depthTex = 0;
            colorTex = 0;
            fbo = 0;
            targetFailed = true;
            return false;
        } else {
            vao = GL30.glGenVertexArrays();
            vbo = GL15.glGenBuffers();
            GL30.glBindVertexArray(vao);
            GL15.glBindBuffer(34962, vbo);
            GL15.glBufferData(34962, new float[33], 35044);
            byte b = 44;
            GL20.glEnableVertexAttribArray(0);
            GL20.glVertexAttribPointer(0, 3, 5126, false, b, 0L);
            GL20.glEnableVertexAttribArray(1);
            GL20.glVertexAttribPointer(1, 2, 5126, false, b, 12L);
            GL20.glEnableVertexAttribArray(2);
            GL20.glVertexAttribPointer(2, 4, 5126, false, b, 20L);
            GL20.glEnableVertexAttribArray(3);
            GL20.glVertexAttribPointer(3, 2, 5126, false, b, 36L);
            GL30.glBindVertexArray(0);
            emptyVao = GL30.glGenVertexArrays();
            return true;
        }
    }

    private record Job(
            String folder, String spec, int kind, boolean throughWalls, boolean depthWrite) {
        String key() {
            String string2 = this.folder;
            String string1 = String.valueOf(this.spec);
            String string = String.valueOf(string2);
            return string + "/" + string1;
        }

    }

    public static final class Plan {
        private final Map<String, ShaderWarmup.Job> jobs = new LinkedHashMap<>();
        private final Set<String> textures = new HashSet<>();
        private final List<BooleanSupplier> tasks = new ArrayList<>();

        private Plan() {}

        private void add(ShaderWarmup.Job job) {
            this.jobs.putIfAbsent(job.key(), job);
        }

        public void flush(String string, boolean bl, boolean bl1) {
            this.add(new ShaderWarmup.Job("worldfx", string, 1, bl, bl1));
        }

        public void instanced(String string, boolean bl) {
            this.add(new ShaderWarmup.Job("worldfx", string, 2, bl, false));
        }

        public void sdf(String string, int i, boolean bl) {
            String string3 = String.valueOf(i);
            String string2 = String.valueOf(string);
            String string1 = string2 + "#" + string3;
            this.flush(string1, bl, false);
            if (string.startsWith("vol") && !bl) {
                String string4 = String.valueOf(string1);
                this.flush(string4 + ",EARLY_Z", false, false);
            }
        }

        public void program(String string, String string1) {
            this.add(new ShaderWarmup.Job(string, string1, 0, false, false));
        }

        public void texture(String string) {
            if (string != null) {
                this.textures.add(string);
            }
        }

        public void task(BooleanSupplier booleanSupplier) {
            this.tasks.add(booleanSupplier);
        }

    }
}
