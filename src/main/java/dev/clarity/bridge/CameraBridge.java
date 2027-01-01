package dev.clarity.bridge;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import dev.clarity.modules.combat.CritGlide;
import dev.clarity.modules.visual.Aspect;
import dev.clarity.modules.visual.CameraTweaks;
import dev.clarity.modules.visual.Cars;
import dev.clarity.modules.visual.Emotes;
import dev.clarity.modules.visual.Freecam;
import dev.clarity.modules.visual.Freelook;
import dev.clarity.modules.visual.GothicArms;
import dev.clarity.modules.visual.SmoothCamera;
import dev.clarity.modules.visual.Zoom;
import dev.clarity.render.worldfx.GoreFx;
import dev.clarity.script.Looks;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

public final class CameraBridge {
    private static Method SET_POS;
    private static Method SET_ROT;
    private static Field DETACHED;
    private static Method MOVE;
    private static Method MAX_ZOOM;
    private static Method SET_ROTATION;

    private CameraBridge() {}

    public static boolean isFreecamActive() {
        try {
            return Freecam.isActive();
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static void onExtractRenderStateTail(Object object) {
        try {
            if (!Aspect.isActive()) {
                return;
            }

            CameraRenderState cameraRenderState = (CameraRenderState) object;
            if (cameraRenderState.projectionMatrix == null) {
                return;
            }

            cameraRenderState.projectionMatrix.scale(Aspect.factor(), 1.0F, 1.0F);
        } catch (Throwable throwable) {
        }
    }

    static void camSetDetached(Camera camera) {
        camSetDetached(camera, true);
    }

    static void camSetDetached(Camera camera, boolean bl) {
        try {
            if (DETACHED == null) {
                DETACHED = Camera.class.getDeclaredField("detached");
                DETACHED.setAccessible(true);
            }

            DETACHED.setBoolean(camera, bl);
        } catch (Throwable throwable) {
        }
    }

    static void camSetPos(Camera camera, Vec3 vec3) {
        try {
            if (SET_POS == null) {
                SET_POS = Camera.class.getDeclaredMethod("setPosition", Vec3.class);
                SET_POS.setAccessible(true);
            }

            SET_POS.invoke(camera, vec3);
        } catch (Throwable throwable) {
        }
    }

    static void camSetRot(Camera camera, float f, float g) {
        try {
            if (SET_ROT == null) {
                SET_ROT = Camera.class.getDeclaredMethod("setRotation", float.class, float.class);
                SET_ROT.setAccessible(true);
            }

            SET_ROT.invoke(camera, f, g);
        } catch (Throwable throwable) {
        }
    }

    public static void onAfterAlignWithEntity(Object object) {
        Camera camera = (Camera) object;

        try {
            if (Freecam.isActive()) {
                Field field = Camera.class.getDeclaredField("detached");
                field.setAccessible(true);
                field.setBoolean(camera, true);
                camSetPos(camera, Freecam.getCameraPos());
                camSetRot(camera, Freecam.cameraYaw, Freecam.cameraPitch);
                return;
            }
        } catch (Throwable throwable5) {
        }

        try {
            if (GoreFx.cameraActive()) {
                camSetDetached(camera);
                camSetPos(camera, GoreFx.cameraPos());
                camSetRot(camera, GoreFx.cameraYaw(), GoreFx.cameraPitch());
                return;
            }
        } catch (Throwable throwable4) {
        }

        try {
            double[] d =
                    Looks.camera(
                            Minecraft.getInstance()
                                    .getDeltaTracker()
                                    .getGameTimeDeltaPartialTick(false));
            if (d != null) {
                camSetDetached(camera);
                camSetPos(camera, new Vec3(d[0], d[1], d[2]));
                camSetRot(camera, (float) d[3], (float) d[4]);
                return;
            }
        } catch (Throwable throwable3) {
        }

        try {
            Vec3 vec3 = Cars.firstPersonOffset();
            if (vec3 != null) {
                camSetPos(camera, camera.position().add(vec3));
            }
        } catch (Throwable throwable2) {
        }

        try {
            Vec3 vec31 = Emotes.cameraOffset();
            if (vec31 != null) {
                camSetPos(camera, camera.position().add(vec31));
            }
        } catch (Throwable throwable1) {
        }

        try {
            Vec3 vec32 = CritGlide.offset(camera.entity());
            if (vec32 != null) {
                camSetPos(camera, camera.position().add(vec32));
            }
        } catch (Throwable throwable) {
        }
    }

    public static void onUpdateReturn(Object object, Object object1) {
        try {
            Camera camera = (Camera) object;
            DeltaTracker deltaTracker = (DeltaTracker) object1;
            Minecraft minecraft = Minecraft.getInstance();
            Entity entity = camera.entity();
            if (minecraft != null
                    && minecraft.level != null
                    && minecraft.player != null
                    && entity != null
                    && camera.isDetached()
                    && Looks.cameraPos() == null) {
                Vec3 vec3 =
                        SmoothCamera.smoothPosition(
                                camera.position(),
                                entity,
                                camera.getCameraEntityPartialTicks(deltaTracker));
                if (vec3 != null) {
                    camSetPos(camera, vec3);
                }
            } else {
                SmoothCamera.smoothPosition(null, null, 0.0F);
            }
        } catch (Throwable throwable) {
        }
    }

    public static Vec3 getFreecamPosition() {
        try {
            if (Freecam.isActive()) {
                return Freecam.getCameraPos();
            }
        } catch (Throwable throwable1) {
        }

        try {
            if (GoreFx.cameraActive()) {
                return GoreFx.cameraPos();
            }
        } catch (Throwable throwable) {
        }

        return null;
    }

    public static void onBeforeGetMaxZoom(Object object) {
        try {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft == null || minecraft.level == null || minecraft.player == null) {
                return;
            }

            Camera camera = (Camera) object;
            float[] f = SmoothCamera.smooth(camera.yRot(), camera.xRot());
            if (f != null) {
                Method method = Camera.class.getDeclaredMethod("setRotation", float.class, float.class);
                method.setAccessible(true);
                method.invoke(camera, f[0], f[1]);
            }
        } catch (Throwable throwable) {
        }
    }

    public static boolean cameraTweaks(Object object) {
        try {
            if (!CameraTweaks.isActive()) {
                return false;
            }

            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft != null && !minecraft.options.getCameraType().isFirstPerson()) {
                Camera camera = (Camera) object;
                Entity entity = camera.entity();
                float f = 1.0F;
                if (entity instanceof LivingEntity livingEntity) {
                    f =
                            livingEntity.getScale()
                                    * (float)
                                            livingEntity.getAttributeValue(
                                                    Attributes.CAMERA_DISTANCE)
                                    / 4.0F;
                }

                if (entity != null
                        && entity.isPassenger()
                        && entity.getVehicle() instanceof LivingEntity livingEntity1) {
                    float j =
                            livingEntity1.getScale()
                                    * (float)
                                            livingEntity1.getAttributeValue(
                                                    Attributes.CAMERA_DISTANCE);
                    if (j / 4.0F > f) {
                        f = j / 4.0F;
                    }
                }

                float i =
                        CameraTweaks.customDistanceEnabled() ? CameraTweaks.customDistance() : 4.0F;
                float k = i * f;
                if (MOVE == null) {
                    MOVE =
                            Camera.class.getDeclaredMethod(
                                    "move", float.class, float.class, float.class);
                    MOVE.setAccessible(true);
                    MAX_ZOOM = Camera.class.getDeclaredMethod("getMaxZoom", float.class);
                    MAX_ZOOM.setAccessible(true);
                }

                float g = CameraTweaks.noCameraClip() ? k : (Float) MAX_ZOOM.invoke(camera, k);
                MOVE.invoke(camera, -g, 0.0F, 0.0F);

                try {
                    if (SmoothCamera.isActive()) {
                        float[] h = SmoothCamera.smooth(camera.yRot(), camera.xRot());
                        if (h != null) {
                            camSetRot(camera, h[0], h[1]);
                        }
                    }
                } catch (Throwable throwable) {
                }

                return true;
            } else {
                return false;
            }
        } catch (Throwable throwable1) {
            return false;
        }
    }

    public static void freelookSetRotation(Camera camera, float f, float g) {
        try {
            if (Freelook.isActive()) {
                f = Freelook.yaw;
                g = Freelook.pitch;
            } else {
                f = GothicArms.yaw(f);
                g = GothicArms.pitch(g);
            }
        } catch (Throwable throwable1) {
        }

        try {
            if (SET_ROTATION == null) {
                SET_ROTATION = Camera.class.getDeclaredMethod("setRotation", float.class, float.class);
                SET_ROTATION.setAccessible(true);
            }

            SET_ROTATION.invoke(camera, f, g);
        } catch (Throwable throwable) {
        }
    }

    public static float zoomFov(float f) {
        try {
            return GothicArms.fov(Zoom.applyFov(CritGlide.fov(f)));
        } catch (Throwable throwable) {
            return f;
        }
    }
}
