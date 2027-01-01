package dev.clarity.bridge;

import dev.clarity.Unload;
import dev.clarity.audio.spatial.SpatialAudioEngine;
import dev.clarity.render.world.WorldWave;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.world.phys.Vec3;

public final class WorldBridge {
    private WorldBridge() {}

    public static String shaderSource(String string) {
        try {
            return Unload.isUnloaded() ? string : WorldWave.patchSource(string);
        } catch (Throwable throwable) {
            return string;
        }
    }

    public static void useProgram(int i) {
        try {
            WorldWave.onUseProgram(i);
        } catch (Throwable throwable) {
        }
    }

    public static void deleteProgram(int i) {
        try {
            WorldWave.onDeleteProgram(i);
        } catch (Throwable throwable) {
        }
    }

    public static void sprite(Object object) {
        try {
            WorldWave.onSprite(object);
        } catch (Throwable throwable) {
        }
    }

    public static void soundPosition(Object object, Object object1) {
        try {
            SpatialAudioEngine.onPosition(object, (Vec3) object1);
        } catch (Throwable throwable) {
        }
    }

    public static void soundRelative(Object object, boolean bl) {
        try {
            SpatialAudioEngine.onRelative(object, bl);
        } catch (Throwable throwable) {
        }
    }

    public static void soundAttenuation(Object object, boolean bl) {
        try {
            SpatialAudioEngine.onAttenuation(object, bl);
        } catch (Throwable throwable) {
        }
    }

    public static void soundStart(Object object) {
        try {
            SpatialAudioEngine.onStart(object);
        } catch (Throwable throwable) {
        }
    }

    public static void soundTick(Object object) {
        try {
            SpatialAudioEngine.onChannelTick(object);
        } catch (Throwable throwable) {
        }
    }

    public static void soundDestroy(Object object) {
        try {
            SpatialAudioEngine.onDestroy(object);
        } catch (Throwable throwable) {
        }
    }

    public static void soundLibraryOpened() {
        try {
            SpatialAudioEngine.onLibraryInit();
        } catch (Throwable throwable) {
        }
    }

    public static void soundLibraryClosing() {
        try {
            SpatialAudioEngine.onLibraryCleanup();
        } catch (Throwable throwable) {
        }
    }

    public static void soundPlay(Object object) {
        try {
            SpatialAudioEngine.onPlay((SoundInstance) object);
        } catch (Throwable throwable) {
        }
    }

    public static void soundPlayed(Object object) {
        try {
            SpatialAudioEngine.onPlayReturn((SoundInstance) object);
        } catch (Throwable throwable) {
        }
    }
}
