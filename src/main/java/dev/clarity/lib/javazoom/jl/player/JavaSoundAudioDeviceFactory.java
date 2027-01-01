package dev.clarity.lib.javazoom.jl.player;

import dev.clarity.lib.javazoom.jl.decoder.JavaLayerException;

public class JavaSoundAudioDeviceFactory extends AudioDeviceFactory {
    private boolean tested = false;
    private static final String DEVICE_CLASS_NAME =
            "dev.clarity.lib.javazoom.jl.player.JavaSoundAudioDevice";

    @Override
    public synchronized AudioDevice createAudioDevice() throws JavaLayerException {
        if (!this.tested) {
            this.testAudioDevice();
            this.tested = true;
        }

        try {
            return this.createAudioDeviceImpl();
        } catch (Exception exception) {
            throw new JavaLayerException("unable to create JavaSound device: " + exception);
        } catch (LinkageError linkageError) {
            throw new JavaLayerException("unable to create JavaSound device: " + linkageError);
        }
    }

    protected JavaSoundAudioDevice createAudioDeviceImpl() throws JavaLayerException {
        ClassLoader classLoader = this.getClass().getClassLoader();

        try {
            return (JavaSoundAudioDevice)
                    this.instantiate(
                            classLoader,
                            "dev.clarity.lib.javazoom.jl.player.JavaSoundAudioDevice");
        } catch (Exception exception) {
            throw new JavaLayerException("Cannot create JavaSound device", exception);
        } catch (LinkageError linkageError) {
            throw new JavaLayerException("Cannot create JavaSound device", linkageError);
        }
    }

    public void testAudioDevice() throws JavaLayerException {
        JavaSoundAudioDevice javaSoundAudioDevice = this.createAudioDeviceImpl();
        javaSoundAudioDevice.test();
    }
}
