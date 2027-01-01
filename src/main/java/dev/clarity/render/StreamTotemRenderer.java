package dev.clarity.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.textures.GpuTexture;
import java.lang.reflect.AccessibleObject;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import dev.clarity.Clarity;
import dev.clarity.modules.visual.Notifications;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.core.NonNullList;
import net.minecraft.world.inventory.Slot;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;

public final class StreamTotemRenderer {
    private static TextureTarget backup;
    private static TextureTarget composed;
    private static boolean broken;
    private static boolean resolved;
    private static boolean resolveOk;
    private static boolean loggedFailure;
    private static Field fGuiRenderer;
    private static Field fLeftPos;
    private static Field fTopPos;
    private static final String[] ARROW =
            new String[] {
                "B           ",
                "BB          ",
                "BWB         ",
                "BWWB        ",
                "BWWWB       ",
                "BWWWWB      ",
                "BWWWWWB     ",
                "BWWWWWWB    ",
                "BWWWWWWWB   ",
                "BWWWWWWWWB  ",
                "BWWWWWWWWWB ",
                "BWWWWWWBBBBB",
                "BWWWBWWB    ",
                "BWWB BWWB   ",
                "BWB  BWWB   ",
                "BB    BWWB  ",
                "B     BWWB  ",
                "       BWWB ",
                "       BWWB ",
                "        BB  "
            };
    private static final int CW = 12;
    private static final int CH = ARROW.length;
    private static int cursorTex = 0;

    private StreamTotemRenderer() {}

    public static boolean broken() {
        return broken;
    }

    static int backupTextureId() {
        return backup == null ? 0 : RawFramebufferUtil.getColorTextureId(backup);
    }

    static InventoryScreen buildScreen(Minecraft minecraft, int i, int j) {
        if (!broken && minecraft.player != null) {
            try {
                if (!resolve(minecraft)) {
                    return null;
                } else {
                    Screen screen = minecraft.gui.screen();
                    InventoryScreen inventoryScreen = new InventoryScreen(minecraft.player);
                    if (!initScreen(minecraft, inventoryScreen, i, j)) {
                        return null;
                    } else if (minecraft.gui.screen() != screen) {
                        fail("InventoryScreen.init changed mc.gui.screen()", null);
                        return null;
                    } else {
                        return inventoryScreen;
                    }
                }
            } catch (Throwable throwable) {
                fail("couldn't build the inventory screen", throwable);
                return null;
            }
        } else {
            return null;
        }
    }

    static boolean initScreen(Minecraft minecraft, Screen screen, int i, int j) {
        if (screen == null) {
            return false;
        }

        try {
            screen.init(i, j);
            return true;
        } catch (Throwable throwable) {
            fail("Screen.init failed", throwable);
            return false;
        }
    }

    static float[] slotCenter(
            Minecraft minecraft, AbstractContainerScreen abstractContainerScreen, int i) {
        if (abstractContainerScreen != null
                && minecraft.player != null
                && fLeftPos != null
                && fTopPos != null) {
            try {
                var nonNullList = minecraft.player.inventoryMenu.slots;
                if (i >= 0 && i < nonNullList.size()) {
                    Slot slot = (Slot) nonNullList.get(i);
                    int j = fLeftPos.getInt(abstractContainerScreen);
                    int k = fTopPos.getInt(abstractContainerScreen);
                    return new float[] {j + slot.x + 8.0F, k + slot.y + 8.0F};
                } else {
                    return null;
                }
            } catch (Throwable throwable) {
                fail("couldn't read the slot position", throwable);
                return null;
            }
        } else {
            return null;
        }
    }

    static RenderTarget compose(Minecraft minecraft, RenderTarget renderTarget) {
        if (!broken
                && renderTarget != null
                && minecraft.player != null
                && minecraft.gui.screen() == null) {
            InventoryScreen inventoryScreen = StreamTotemVisual.screen();
            if (inventoryScreen != null && resolve(minecraft)) {
                int i = renderTarget.width;
                int j = renderTarget.height;
                if (i > 0 && j > 0) {
                    GpuTexture gpuTexture = renderTarget.getColorTexture();
                    if (gpuTexture != null && !gpuTexture.isClosed()) {
                        try {
                            ensureTargets(i, j);
                        } catch (Throwable throwable3) {
                            fail("couldn't create the stream targets", throwable3);
                            return null;
                        }

                        CommandEncoder commandEncoder =
                                RenderSystem.getDevice().createCommandEncoder();
                        commandEncoder.copyTextureToTexture(
                                gpuTexture, backup.getColorTexture(), 0, 0, 0, 0, 0, i, j);
                        GuiRenderState guiRenderState = null;

                        try {
                            guiRenderState =
                                    minecraft.gameRenderer.gameRenderState().guiRenderState;
                            GuiRenderer guiRenderer =
                                    (GuiRenderer) fGuiRenderer.get(minecraft.gameRenderer);
                            if (guiRenderState != null && guiRenderer != null) {
                                guiRenderState.reset();
                                float f = StreamTotemVisual.mouseX();
                                float g = StreamTotemVisual.mouseY();
                                int k = (int) Math.floor(f);
                                int l = (int) Math.floor(g);
                                GuiGraphicsExtractor guiGraphicsExtractor =
                                        new GuiGraphicsExtractor(minecraft, guiRenderState, k, l);
                                inventoryScreen.extractRenderStateWithTooltipAndSubtitles(
                                        guiGraphicsExtractor);
                                guiRenderer.render();
                                guiRenderState.reset();
                                guiRenderState = null;
                                commandEncoder.copyTextureToTexture(
                                        gpuTexture,
                                        composed.getColorTexture(),
                                        0,
                                        0,
                                        0,
                                        0,
                                        0,
                                        i,
                                        j);
                                return composed;
                            } else {
                                return null;
                            }
                        } catch (Throwable throwable2) {
                            fail("the stream inventory pass failed", throwable2);
                            return null;
                        } finally {
                            if (guiRenderState != null) {
                                try {
                                    guiRenderState.reset();
                                } catch (Throwable throwable1) {
                                }
                            }

                            try {
                                if (!gpuTexture.isClosed()) {
                                    RenderSystem.getDevice()
                                            .createCommandEncoder()
                                            .copyTextureToTexture(
                                                    backup.getColorTexture(),
                                                    gpuTexture,
                                                    0,
                                                    0,
                                                    0,
                                                    0,
                                                    0,
                                                    i,
                                                    j);
                                }
                            } catch (Throwable throwable) {
                                fail("couldn't restore the main frame", throwable);
                            }
                        }
                    } else {
                        return null;
                    }
                } else {
                    return null;
                }
            } else {
                return null;
            }
        } else {
            return null;
        }
    }

    private static void ensureTargets(int i, int j) {
        if (backup == null || backup.width != i || backup.height != j) {
            if (backup != null) {
                RawFramebufferUtil.invalidate();
                backup.destroyBuffers();
            }

            backup = new TextureTarget("clarity_stream_totem_backup", i, j, GpuFormat.RGBA8_UNORM, null);
        }

        if (composed == null || composed.width != i || composed.height != j) {
            if (composed != null) {
                RawFramebufferUtil.invalidate();
                composed.destroyBuffers();
            }

            composed = new TextureTarget("clarity_stream_totem", i, j, GpuFormat.RGBA8_UNORM, null);
        }
    }

    private static boolean resolve(Minecraft minecraft) {
        if (resolved) {
            return resolveOk;
        }

        resolved = true;
        ArrayList<String> arrayList = new ArrayList<>();

        try {
            for (Field field : allFields(GameRenderer.class)) {
                if (!Modifier.isStatic(field.getModifiers())
                        && field.getType() == GuiRenderer.class) {
                    fGuiRenderer = (Field) open(field);
                    break;
                }
            }

            if (fGuiRenderer == null) {
                arrayList.add("GameRenderer.guiRenderer");
            }

            for (Field field1 : allFields(AbstractContainerScreen.class)) {
                if (!Modifier.isStatic(field1.getModifiers()) && field1.getType() == int.class) {
                    if (field1.getName().equals("leftPos")) {
                        fLeftPos = (Field) open(field1);
                    }

                    if (field1.getName().equals("topPos")) {
                        fTopPos = (Field) open(field1);
                    }
                }
            }

            if (fLeftPos == null || fTopPos == null) {
                arrayList.add("AbstractContainerScreen.leftPos/topPos");
            }
        } catch (Throwable throwable) {
            fail("engine lookup failed", throwable);
            resolveOk = false;
            return false;
        }

        if (!arrayList.isEmpty()) {
            String string = String.valueOf(String.join(", ", arrayList));
            fail("this game version doesn't expose " + string, null);
            resolveOk = false;
            return false;
        } else {
            resolveOk = true;
            return true;
        }
    }

    private static List<Field> allFields(Class class_) {
        ArrayList<Field> arrayList = new ArrayList<>();

        for (Class class_x = class_;
                class_x != null && class_x != Object.class;
                class_x = class_x.getSuperclass()) {
            arrayList.addAll(List.of(class_x.getDeclaredFields()));
        }

        return arrayList;
    }

    private static AccessibleObject open(AccessibleObject accessibleObject) {
        if (accessibleObject != null) {
            accessibleObject.setAccessible(true);
        }

        return accessibleObject;
    }

    private static void fail(String string, Throwable throwable) {
        broken = true;
        StreamTotemVisual.cancel();
        if (!loggedFailure) {
            loggedFailure = true;
            if (throwable != null) {
                Logger logger1 = Clarity.LOGGER;
                String string1 = String.valueOf(string);
                logger1.warn("[Clarity] Stream Proof Silent Totem visual off: " + string1, throwable);
            } else {
                Logger logger = Clarity.LOGGER;
                String string2 = String.valueOf(string);
                logger.warn("[Clarity] Stream Proof Silent Totem visual off: " + string2);
            }

            try {
                Notifications.push("Stream Proof", "Silent Totem visual is unavailable here; Silent Totem still works", false);
            } catch (Throwable throwable1) {
            }
        }
    }

    static void drawCursor(
            int i, int j, int k, Minecraft minecraft, int l, int m, int n, int o, int p) {
        if (StreamTotemVisual.screen() != null && o >= 0) {
            ensureCursorTexture();
            double d = minecraft.getWindow().getGuiScale();
            double e = (double) j / Math.max(1, minecraft.getWindow().getGuiScaledWidth());
            double f = (double) k / Math.max(1, minecraft.getWindow().getGuiScaledHeight());
            if (!(e > 0.0)) {
                e = d;
            }

            if (!(f > 0.0)) {
                f = d;
            }

            int q = (int) Math.round(StreamTotemVisual.mouseX() * e);
            int r = (int) Math.round(StreamTotemVisual.mouseY() * f);
            int s = Math.max(1, p);
            float g = (float) q / j * 2.0F - 1.0F;
            float h = (float) (q + 12 * s) / j * 2.0F - 1.0F;
            float t = 1.0F - (float) r / k * 2.0F;
            float u = 1.0F - (float) (r + CH * s) / k * 2.0F;
            GL33C.glBindFramebuffer(36160, i);
            GL33C.glViewport(0, 0, j, k);
            GL33C.glDisable(3089);
            GL33C.glDisable(2929);
            GL33C.glDisable(2884);
            GL33C.glColorMask(true, true, true, true);
            GL33C.glEnable(3042);
            GL33C.glBlendFuncSeparate(1, 771, 0, 1);
            GL33C.glUseProgram(l);
            GL33C.glBindVertexArray(m);
            GL33C.glActiveTexture(33984);
            GL33C.glBindSampler(0, 0);
            GL33C.glBindTexture(3553, cursorTex);
            GL33C.glUniform1i(n, 0);
            GL33C.glUniform4f(o, g, u, h, t);
            GL33C.glDrawArrays(4, 0, 3);
            GL33C.glUniform4f(o, 0.0F, 0.0F, 0.0F, 0.0F);
        }
    }

    private static void ensureCursorTexture() {
        if (cursorTex == 0) {
            ByteBuffer byteBuffer = MemoryUtil.memAlloc(12 * CH * 4);

            try {
                for (int i = CH - 1; i >= 0; i--) {
                    String string = ARROW[i];

                    for (int j = 0; j < 12; j++) {
                        char c = j < string.length() ? string.charAt(j) : ' ';
                        int k = c == 'W' ? 255 : 0;
                        int l = c == ' ' ? 0 : 255;
                        byteBuffer.put((byte) k).put((byte) k).put((byte) k).put((byte) l);
                    }
                }

                byteBuffer.flip();
                cursorTex = GL33C.glGenTextures();
                GL33C.glActiveTexture(33984);
                GL33C.glBindTexture(3553, cursorTex);
                int m = GL33C.glGetInteger(35055);
                int n = GL33C.glGetInteger(3314);
                int o = GL33C.glGetInteger(3315);
                int p = GL33C.glGetInteger(3316);
                int q = GL33C.glGetInteger(3317);
                GL33C.glBindBuffer(35052, 0);
                GL33C.glPixelStorei(3314, 0);
                GL33C.glPixelStorei(3315, 0);
                GL33C.glPixelStorei(3316, 0);
                GL33C.glPixelStorei(3317, 4);
                GL33C.glTexImage2D(3553, 0, 32856, 12, CH, 0, 6408, 5121, byteBuffer);
                GL33C.glPixelStorei(3314, n);
                GL33C.glPixelStorei(3315, o);
                GL33C.glPixelStorei(3316, p);
                GL33C.glPixelStorei(3317, q);
                GL33C.glBindBuffer(35052, m);
                GL33C.glTexParameteri(3553, 10241, 9728);
                GL33C.glTexParameteri(3553, 10240, 9728);
                GL33C.glTexParameteri(3553, 10242, 33071);
                GL33C.glTexParameteri(3553, 10243, 33071);
                GL33C.glTexParameteri(3553, 33085, 0);
            } finally {
                MemoryUtil.memFree(byteBuffer);
            }
        }
    }

    public static void dispose() {
        StreamTotemVisual.cancel();

        try {
            if (backup != null) {
                RawFramebufferUtil.invalidate();
                backup.destroyBuffers();
            }

            if (composed != null) {
                RawFramebufferUtil.invalidate();
                composed.destroyBuffers();
            }
        } catch (Throwable throwable1) {
        }

        backup = null;
        composed = null;
        if (cursorTex != 0) {
            try {
                GL33C.glDeleteTextures(cursorTex);
            } catch (Throwable throwable) {
            }

            cursorTex = 0;
        }
    }
}
