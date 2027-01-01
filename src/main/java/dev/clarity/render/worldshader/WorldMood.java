package dev.clarity.render.worldshader;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import dev.clarity.modules.visual.Weather;
import dev.clarity.modules.visual.WorldShaders;
import dev.clarity.render.PoseCapture;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;

final class WorldMood {
    static final int NONE = 0;
    static final int DROWNED = 1;
    static final int NOIR = 2;
    static final int CAUSTIC_UNIT = 9;
    private static final int SIZE = 256;
    private static final int MAX_FIGURES = 24;
    private static int tex = 0;
    private static int fbo = 0;
    private static final float[] pose = new float[90];
    private static final float[] boxes = new float[96];
    private static final float[] SLATE = new float[] {1.0F, 1.0F, 1.0F};

    private WorldMood() {}

    static int current() {
        if (!WorldShaders.active()) {
            return 0;
        }

        return switch (WorldShaders.preset()) {
            case "Drowned" -> 1;
            case "Noir" -> 2;
            default -> 0;
        };
    }

    static int causticTexture() {
        return tex;
    }

    static boolean ensureCaustic() {
        if (tex != 0) {
            return true;
        } else {
            int i = GL11.glGetInteger(35055);
            GL15.glBindBuffer(35052, 0);
            int j = GL11.glGenTextures();
            int k = GL30.glGenFramebuffers();
            GL13.glActiveTexture(33993);
            GL11.glBindTexture(3553, j);
            GL11.glTexParameteri(3553, 10241, 9987);
            GL11.glTexParameteri(3553, 10240, 9729);
            GL11.glTexParameteri(3553, 10242, 10497);
            GL11.glTexParameteri(3553, 10243, 10497);
            GL11.glTexParameteri(3553, 33085, 8);
            GL11.glTexImage2D(3553, 0, 33325, 256, 256, 0, 6403, 5126, (ByteBuffer) null);
            GL30.glGenerateMipmap(3553);
            GL30.glBindFramebuffer(36160, k);
            GL30.glFramebufferTexture2D(36160, 36064, 3553, j, 0);
            boolean bl = GL30.glCheckFramebufferStatus(36160) == 36053;
            GL15.glBindBuffer(35052, i);
            if (!bl) {
                GL11.glDeleteTextures(j);
                GL30.glDeleteFramebuffers(k);
                return false;
            } else {
                tex = j;
                fbo = k;
                return true;
            }
        }
    }

    static void targetCaustic() {
        GL30.glBindFramebuffer(36160, fbo);
        GL20.glDrawBuffers(new int[] {36064});
        GL11.glViewport(0, 0, 256, 256);
    }

    static void finishCaustic() {
        GL13.glActiveTexture(33993);
        GL11.glBindTexture(3553, tex);
        GL33.glBindSampler(9, 0);
        GL30.glGenerateMipmap(3553);
    }

    static void figures(int i) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && i >= 0) {
            Vec3 vec3 = ClarityRenderUtils.getCameraPos();
            int j = 0;

            for (Player player : minecraft.level.players()) {
                if (j >= 24) {
                    break;
                }

                if (!(player.distanceToSqr(vec3) > 16384.0) && PoseCapture.body(player, pose)) {
                    for (int k = 0; k < 6; k++) {
                        int l = k * 15;
                        int m = k * 16;
                        boxes[m] = (float) (pose[l] - vec3.x);
                        boxes[m + 1] = (float) (pose[l + 1] - vec3.y);
                        boxes[m + 2] = (float) (pose[l + 2] - vec3.z);
                        boxes[m + 3] = 0.0F;

                        for (int n = 0; n < 3; n++) {
                            for (int o = 0; o < 3; o++) {
                                boxes[m + 4 + n * 4 + o] = pose[l + 3 + n * 3 + o];
                            }

                            boxes[m + 7 + n * 4] = pose[l + 12 + n];
                        }
                    }

                    GL20.glUniform4fv(i, boxes);
                    GL11.glDrawArrays(4, 0, 216);
                    j++;
                }
            }
        }
    }

    static Weather.Ground ground(Weather.Ground ground, float f) {
        if (current() == 2 && !(ground.wet() > 0.6F)) {
            float g = WorldShaders.moodRain();

            byte b =
                    switch (WorldShaders.quality()) {
                        case "Low" ->
                                14;
                        case "Medium" ->
                                22;
                        case "Ultra" ->
                                40;
                        default -> 30;
                    };
            return new Weather.Ground(
                    0.95F,
                    0.66F,
                    0.9F * Math.min(1.0F, g),
                    1.15F,
                    b,
                    16777215,
                    0.0F,
                    SLATE,
                    1,
                    0.0F,
                    0.0F,
                    0.0F,
                    0.8F,
                    0.6F,
                    0.0F,
                    ground.haze(),
                    ground.hazeCol(),
                    ground.mist(),
                    ground.mistHeight(),
                    ground.mistDrift(),
                    ground.mistCol(),
                    ground.flash(),
                    ground.flashCol(),
                    f,
                    12.0F,
                    0.75F * g,
                    0.5F,
                    0.35F);
        } else {
            return ground;
        }
    }

    static void close() {
        if (tex != 0) {
            GL11.glDeleteTextures(tex);
        }

        if (fbo != 0) {
            GL30.glDeleteFramebuffers(fbo);
        }

        fbo = 0;
        tex = 0;
    }
}
