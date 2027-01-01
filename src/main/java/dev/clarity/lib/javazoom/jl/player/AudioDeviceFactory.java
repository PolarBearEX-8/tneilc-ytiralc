package dev.clarity.lib.javazoom.jl.player;

import dev.clarity.lib.javazoom.jl.decoder.JavaLayerException;

public abstract class AudioDeviceFactory {
    public abstract AudioDevice createAudioDevice() throws JavaLayerException;

    protected AudioDevice instantiate(ClassLoader classLoader, String string)
            throws ClassNotFoundException, IllegalAccessException, InstantiationException {
        Object object = null;
        Class class_ = null;
        if (classLoader == null) {
            class_ = Class.forName(string);
        } else {
            class_ = classLoader.loadClass(string);
        }

        Object object1 = class_.newInstance();
        return (AudioDevice) object1;
    }
}
