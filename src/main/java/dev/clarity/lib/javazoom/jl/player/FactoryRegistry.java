package dev.clarity.lib.javazoom.jl.player;

import java.util.Enumeration;
import java.util.Hashtable;
import dev.clarity.lib.javazoom.jl.decoder.JavaLayerException;

public class FactoryRegistry extends AudioDeviceFactory {
    private static FactoryRegistry instance = null;
    protected Hashtable factories = new Hashtable<>();

    public static synchronized FactoryRegistry systemRegistry() {
        if (instance == null) {
            instance = new FactoryRegistry();
            instance.registerDefaultFactories();
        }

        return instance;
    }

    public void addFactory(AudioDeviceFactory audioDeviceFactory) {
        this.factories.put(audioDeviceFactory.getClass(), audioDeviceFactory);
    }

    public void removeFactoryType(Class class_) {
        this.factories.remove(class_);
    }

    public void removeFactory(AudioDeviceFactory audioDeviceFactory) {
        this.factories.remove(audioDeviceFactory.getClass());
    }

    @Override
    public AudioDevice createAudioDevice() throws JavaLayerException {
        AudioDevice audioDevice = null;
        AudioDeviceFactory[] audioDeviceFactorys = this.getFactoriesPriority();
        if (audioDeviceFactorys == null) {
            throw new JavaLayerException(this + ": no factories registered");
        }

        JavaLayerException javaLayerException = null;

        for (int i = 0; audioDevice == null && i < audioDeviceFactorys.length; i++) {
            try {
                audioDevice = audioDeviceFactorys[i].createAudioDevice();
            } catch (JavaLayerException javaLayerException1) {
                javaLayerException = javaLayerException1;
            }
        }

        if (audioDevice == null && javaLayerException != null) {
            throw new JavaLayerException("Cannot create AudioDevice", javaLayerException);
        } else {
            return audioDevice;
        }
    }

    protected AudioDeviceFactory[] getFactoriesPriority() {
        AudioDeviceFactory[] audioDeviceFactorys = null;
        synchronized (this.factories) {
            int i = this.factories.size();
            if (i != 0) {
                audioDeviceFactorys = new AudioDeviceFactory[i];
                int j = 0;
                Enumeration enumeration = this.factories.elements();

                while (enumeration.hasMoreElements()) {
                    AudioDeviceFactory audioDeviceFactory =
                            (AudioDeviceFactory) enumeration.nextElement();
                    audioDeviceFactorys[j++] = audioDeviceFactory;
                }
            }

            return audioDeviceFactorys;
        }
    }

    protected void registerDefaultFactories() {
        this.addFactory(new JavaSoundAudioDeviceFactory());
    }
}
