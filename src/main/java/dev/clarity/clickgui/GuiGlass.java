package dev.clarity.clickgui;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import dev.clarity.Clarity;
import dev.clarity.render.Shader;
import org.lwjgl.nanovg.NVGPaint;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.nanovg.NanoVGGL3;
import org.lwjgl.opengl.GL33C;

final class GuiGlass {
    private static final int MAX = 64;
    private static final int STRIDE = 20;
    private final float[] panes = new float[1280];
    private final float[] xf = new float[6];
    private int count;
    private int tex;
    private int fbo;
    private int w;
    private int h;
    private int img;
    private int stale;
    private int vao;
    private int vbo;
    private int sampler;
    private boolean failed;
    private boolean open;
    private boolean built;
    private Shader shader;
    float refraction = 1.0F;
    boolean light;
    private int surface;

    boolean begin(int i, int j) {
        this.count = 0;
        this.open = !this.failed && this.ready() && this.ensure(i, j);
        return this.open;
    }

    private boolean ready() {
        if (this.built) {
            return true;
        }

        try {
            if (this.shader == null) {
                this.shader = Shader.start("clickgui", "glass");
            }

            if (!this.shader.ready()) {
                return false;
            }

            this.shader.finish("in the background");
            return this.built = true;
        } catch (Throwable throwable) {
            this.failed = true;
            Clarity.LOGGER.warn("[Clarity] Glass menu turned off after an error", throwable);
            return false;
        }
    }

    void end() {
        this.open = false;
        this.count = 0;
    }

    boolean add(
            long l,
            float f,
            float g,
            float h,
            float i,
            float j,
            int k,
            int m,
            float n,
            int o,
            float p,
            float q,
            float r,
            float s,
            float t,
            float u,
            NVGPaint nVGPaint) {
        if (this.open && this.count < 64 && !(u <= 0.003F) && !(h < 1.0F) && !(i < 1.0F)) {
            NanoVG.nvgCurrentTransform(l, this.xf);
            float v = this.xf[0];
            float wx = this.xf[3];
            float x = this.xf[4];
            float y = this.xf[5];
            if (!(Math.abs(this.xf[1]) > 1.0E-4F)
                    && !(Math.abs(this.xf[2]) > 1.0E-4F)
                    && !(v < 0.001F)
                    && !(wx < 0.001F)) {
                if (this.stale != 0) {
                    NanoVG.nvgDeleteImage(l, this.stale);
                    this.stale = 0;
                }

                if (this.img == 0) {
                    this.img =
                            NanoVGGL3.nvglCreateImageFromHandle(l, this.tex, this.w, this.h, 65544);
                }

                if (this.img == 0) {
                    return false;
                }

                int z = this.count * 20;
                float ba = f * v + x;
                float bb = g * wx + y;
                float bc = ba + h * v;
                float bd = bb + i * wx;
                this.panes[z] = (ba + bc) / 2.0F;
                this.panes[z + 1] = this.h - (bb + bd) / 2.0F;
                this.panes[z + 2] = (bc - ba) / 2.0F;
                this.panes[z + 3] = (bd - bb) / 2.0F;
                this.panes[z + 4] = j * v;
                this.panes[z + 5] = 34.0F * this.refraction * v;
                this.panes[z + 6] = 22.0F * v;
                this.panes[z + 7] = Math.max(0.7F, v);
                this.rgb(z + 8, k);
                this.panes[z + 11] = n;
                this.rgb(z + 12, m);
                this.panes[z + 15] = p;
                this.panes[z + 16] = Math.max(0.0F, Math.max(ba - 1.0F, q * v + x));
                this.panes[z + 17] = Math.max(0.0F, Math.max(bb - 1.0F, r * wx + y));
                this.panes[z + 18] = Math.min(this.w, Math.min(bc + 1.0F, (q + s) * v + x));
                this.panes[z + 19] = Math.min(this.h, Math.min(bd + 1.0F, (r + t) * wx + y));
                this.surface = o;
                if (this.panes[z + 18] > this.panes[z + 16]
                        && this.panes[z + 19] > this.panes[z + 17]) {
                    this.count++;
                }

                NanoVG.nvgImagePattern(
                        l,
                        -x / v,
                        -y / wx,
                        this.w / v,
                        this.h / wx,
                        0.0F,
                        this.img,
                        Math.min(1.0F, u),
                        nVGPaint);
                NanoVG.nvgBeginPath(l);
                NanoVG.nvgRoundedRect(l, f, g, h, i, Math.min(j, Math.min(h, i) / 2.0F));
                NanoVG.nvgFillPaint(l, nVGPaint);
                NanoVG.nvgFill(l);
                return true;
            } else {
                return false;
            }
        } else {
            return false;
        }
    }

    private void rgb(int i, int j) {
        this.panes[i] = (j >> 16 & 0xFF) / 255.0F;
        this.panes[i + 1] = (j >> 8 & 0xFF) / 255.0F;
        this.panes[i + 2] = (j & 0xFF) / 255.0F;
    }

    void render(int i, int j, int k, int l) {
        if (this.open && this.count != 0) {
            try {
                if (this.vao == 0) {
                    this.vao = GL33C.glGenVertexArrays();
                    this.vbo = GL33C.glGenBuffers();
                    GL33C.glBindVertexArray(this.vao);
                    GL33C.glBindBuffer(34962, this.vbo);
                    GL33C.glBufferData(
                            34962,
                            new float[] {-1.0F, -1.0F, 0.0F, 3.0F, -1.0F, 0.0F, -1.0F, 3.0F, 0.0F},
                            35044);
                    GL33C.glEnableVertexAttribArray(0);
                    GL33C.glVertexAttribPointer(0, 3, 5126, false, 12, 0L);
                    this.sampler = GL33C.glGenSamplers();
                    GL33C.glSamplerParameteri(this.sampler, 10241, 9729);
                    GL33C.glSamplerParameteri(this.sampler, 10240, 9729);
                    GL33C.glSamplerParameteri(this.sampler, 10242, 33071);
                    GL33C.glSamplerParameteri(this.sampler, 10243, 33071);
                }

                GL33C.glBindFramebuffer(36160, this.fbo);
                GL33C.glViewport(0, 0, this.w, this.h);
                GL33C.glDisable(2929);
                GL33C.glDisable(2960);
                GL33C.glDisable(2884);
                GL33C.glColorMask(true, true, true, true);
                GL33C.glDisable(3089);
                GL33C.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
                GL33C.glClear(16384);
                GL33C.glEnable(3042);
                GL33C.glBlendEquation(32774);
                GL33C.glEnable(3089);
                GL33C.glActiveTexture(33984);
                GL33C.glBindTexture(3553, i);
                GL33C.glBindSampler(0, this.sampler);
                this.shader.bind();
                this.shader.setUniform1i("uScene", 0);
                this.shader.setUniform2f("uFb", this.w, this.h);
                this.shader.setUniform1f("uHasScene", i != 0 ? 1.0F : 0.0F);
                this.shader.setUniform1f("uLight", this.light ? 1.0F : 0.0F);
                GL33C.glBindVertexArray(this.vao);

                for (int m = 0; m < this.count; m++) {
                    int n = m * 20;
                    int o = (int) Math.floor(this.panes[n + 16]);
                    int p = (int) Math.ceil(this.panes[n + 18]);
                    int q = (int) Math.floor(this.panes[n + 17]);
                    int r = (int) Math.ceil(this.panes[n + 19]);
                    GL33C.glScissor(o, this.h - r, Math.max(0, p - o), Math.max(0, r - q));
                    this.shader.setUniform4f(
                            "uRect",
                            this.panes[n],
                            this.panes[n + 1],
                            this.panes[n + 2],
                            this.panes[n + 3]);
                    this.shader.setUniform4f(
                            "uShape",
                            this.panes[n + 4],
                            this.panes[n + 5],
                            this.panes[n + 6],
                            this.panes[n + 7]);
                    this.shader.setUniform4f(
                            "uTintA",
                            this.panes[n + 8],
                            this.panes[n + 9],
                            this.panes[n + 10],
                            this.panes[n + 11]);
                    this.shader.setUniform3f(
                            "uTintB", this.panes[n + 12], this.panes[n + 13], this.panes[n + 14]);
                    this.shader.setUniform4f(
                            "uSurface",
                            (this.surface >> 16 & 0xFF) / 255.0F,
                            (this.surface >> 8 & 0xFF) / 255.0F,
                            (this.surface & 0xFF) / 255.0F,
                            this.panes[n + 15]);
                    this.shader.setUniform1f("uSoft", 0.0F);
                    GL33C.glBlendFunc(773, 1);
                    GL33C.glDrawArrays(4, 0, 3);
                    this.shader.setUniform1f("uSoft", 1.0F);
                    GL33C.glBlendFuncSeparate(770, 771, 1, 771);
                    GL33C.glDrawArrays(4, 0, 3);
                }

                this.shader.unbind();
                GL33C.glBindVertexArray(0);
            } catch (Throwable throwable) {
                this.failed = true;
                Clarity.LOGGER.warn("[Clarity] Glass menu turned off after an error", throwable);
            } finally {
                GL33C.glDisable(3089);
                GL33C.glBindSampler(0, 0);
                GL33C.glBindTexture(3553, 0);
                GL33C.glBindFramebuffer(36160, j);
                GL33C.glViewport(0, 0, k, l);
                this.count = 0;
            }
        }
    }

    private boolean ensure(int i, int j) {
        if (this.tex != 0 && this.w == i && this.h == j) {
            return true;
        }

        if (this.tex == 0) {
            this.tex = GL33C.glGenTextures();
            this.fbo = GL33C.glGenFramebuffers();
        }

        int k = GL33C.glGetInteger(32873);
        int l = GL33C.glGetInteger(36006);
        int m = GL33C.glGetInteger(35055);
        GL33C.glBindBuffer(35052, 0);
        GL33C.glBindTexture(3553, this.tex);
        GL33C.glTexImage2D(3553, 0, 32856, i, j, 0, 6408, 5121, (ByteBuffer) null);
        GL33C.glTexParameteri(3553, 10241, 9729);
        GL33C.glTexParameteri(3553, 10240, 9729);
        GL33C.glTexParameteri(3553, 10242, 33071);
        GL33C.glTexParameteri(3553, 10243, 33071);
        GL33C.glTexParameteri(3553, 33085, 0);
        GL33C.glBindTexture(3553, k);
        GL33C.glBindBuffer(35052, m);
        GL33C.glBindFramebuffer(36160, this.fbo);
        GL33C.glFramebufferTexture2D(36160, 36064, 3553, this.tex, 0);
        boolean bl = GL33C.glCheckFramebufferStatus(36160) == 36053;
        GL33C.glBindFramebuffer(36160, l);
        if (!bl) {
            this.failed = true;
            return false;
        } else {
            this.w = i;
            this.h = j;
            this.stale = this.img;
            this.img = 0;
            return true;
        }
    }
}
