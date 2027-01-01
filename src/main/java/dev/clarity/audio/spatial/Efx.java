package dev.clarity.audio.spatial;

import java.nio.charset.StandardCharsets;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.AL11;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.EXTEfx;

public final class Efx {
    private static final Object LOCK = new Object();
    private static long ctx = 0L;
    private static boolean ok = false;
    private static int direct;
    private static int send;
    private static int effect;
    private static int slot;
    private static boolean eax;
    private static int sends;
    private static volatile String status = "Waiting for the sound engine";

    private Efx() {}

    public static String status() {
        return status;
    }

    public static boolean reverbReady() {
        return ok && slot != 0;
    }

    public static boolean eaxReverb() {
        return eax;
    }

    public static boolean ensure() {
        long l;
        try {
            l = ALC10.alcGetCurrentContext();
        } catch (Throwable throwable1) {
            return false;
        }

        if (l == 0L) {
            return false;
        }

        if (l == ctx) {
            return ok;
        }

        synchronized (LOCK) {
            if (l == ctx) {
                return ok;
            }

            ctx = l;
            ok = false;
            slot = 0;
            effect = 0;
            send = 0;
            direct = 0;
            eax = false;
            sends = 0;

            try {
                long m = ALC10.alcGetContextsDevice(l);
                if (m == 0L || !ALC10.alcIsExtensionPresent(m, "ALC_EXT_EFX")) {
                    status = "No EFX on this audio device: spatial audio off";
                    return false;
                }

                sends = ALC10.alcGetInteger(m, 131075);
                AL10.alGetError();
                direct = EXTEfx.alGenFilters();
                EXTEfx.alFilteri(direct, 32769, 1);
                send = EXTEfx.alGenFilters();
                EXTEfx.alFilteri(send, 32769, 1);
                if (AL10.alGetError() != 0) {
                    freeAll();
                    status = "OpenAL refused the low-pass filters";
                    return false;
                }

                if (sends >= 1) {
                    effect = EXTEfx.alGenEffects();
                    EXTEfx.alEffecti(effect, 32769, 32768);
                    eax = AL10.alGetError() == 0;
                    if (!eax) {
                        EXTEfx.alEffecti(effect, 32769, 1);
                        if (AL10.alGetError() != 0) {
                            EXTEfx.alDeleteEffects(effect);
                            effect = 0;
                        }
                    }

                    if (effect != 0) {
                        slot = EXTEfx.alGenAuxiliaryEffectSlots();
                        if (AL10.alGetError() == 0 && slot != 0) {
                            EXTEfx.alAuxiliaryEffectSloti(slot, 3, 1);
                            EXTEfx.alAuxiliaryEffectSlotf(slot, 2, 0.0F);
                            upload(ReverbParams.dry(), 0.0F);
                        } else {
                            slot = 0;
                            EXTEfx.alDeleteEffects(effect);
                            effect = 0;
                        }
                    }
                }

                AL10.alGetError();
                ok = true;
                String string2;
                if (slot != 0) {
                    if (eax) {
                        String string = String.valueOf(sends);
                        string2 = "EFX ready (EAX reverb, " + string + " sends)";
                    } else {
                        string2 = "EFX ready (standard reverb)";
                    }
                } else {
                    string2 = "EFX ready (filters only, no reverb send)";
                }

                status = string2;
            } catch (Throwable throwable2) {
                try {
                    freeAll();
                } catch (Throwable throwable) {
                }

                ok = false;
                String string1 = String.valueOf(throwable2.getClass().getSimpleName());
                status = "EFX unavailable: " + string1;
            }

            return ok;
        }
    }

    public static void shutdown(Iterable<SourceState> iterable) {
        synchronized (LOCK) {
            long l;
            try {
                l = ALC10.alcGetCurrentContext();
            } catch (Throwable throwable) {
                return;
            }

            if (l != 0L && l == ctx && ok) {
                try {
                    for (SourceState sourceState : (Iterable<SourceState>) iterable) {
                        detachLocked(sourceState);
                    }

                    freeAll();
                    AL10.alGetError();
                } catch (Throwable throwable1) {
                }

                ok = false;
                status = "Sound engine closed";
            } else {
                ok = false;
            }
        }
    }

    private static void freeAll() {
        if (slot != 0) {
            EXTEfx.alAuxiliaryEffectSloti(slot, 1, 0);
            EXTEfx.alDeleteAuxiliaryEffectSlots(slot);
        }

        if (effect != 0) {
            EXTEfx.alDeleteEffects(effect);
        }

        if (direct != 0) {
            EXTEfx.alDeleteFilters(direct);
        }

        if (send != 0) {
            EXTEfx.alDeleteFilters(send);
        }

        send = 0;
        direct = 0;
        effect = 0;
        slot = 0;
        AL10.alGetError();
    }

    public static void apply(
            SourceState sourceState, float f, float g, float h, float i, float j, boolean bl) {
        if (sourceState.source > 0) {
            synchronized (LOCK) {
                if (ok) {
                    try {
                        EXTEfx.alFilterf(direct, 1, clamp01(f));
                        EXTEfx.alFilterf(direct, 2, clamp01(g));
                        AL10.alSourcei(sourceState.source, 131077, direct);
                        if (slot != 0) {
                            EXTEfx.alFilterf(send, 1, clamp01(h));
                            EXTEfx.alFilterf(send, 2, clamp01(i));
                            AL11.alSource3i(sourceState.source, 131078, slot, 0, send);
                        }

                        if (bl) {
                            AL10.alSourcef(
                                    sourceState.source, 131079, Math.max(0.0F, Math.min(10.0F, j)));
                            AL10.alSourcef(sourceState.source, 131080, 1.0F);
                        }

                        sourceState.attached = true;
                        AL10.alGetError();
                    } catch (Throwable throwable) {
                    }
                }
            }
        }
    }

    public static void detach(SourceState sourceState) {
        synchronized (LOCK) {
            detachLocked(sourceState);
        }
    }

    private static void detachLocked(SourceState sourceState) {
        if (sourceState.attached && sourceState.source > 0 && ok) {
            try {
                AL10.alSourcei(sourceState.source, 131077, 0);
                if (sends >= 1) {
                    AL11.alSource3i(sourceState.source, 131078, 0, 0, 0);
                }

                AL10.alSourcef(sourceState.source, 131079, 0.0F);
                AL10.alSourcef(sourceState.source, 131080, 0.0F);
                AL10.alGetError();
            } catch (Throwable throwable) {
            }

            sourceState.attached = false;
        } else {
            sourceState.attached = false;
        }
    }

    public static void scale(SourceState sourceState, float f, float g) {
        if (sourceState.source > 0) {
            try {
                if (f != 1.0F) {
                    AL10.alSourcef(
                            sourceState.source,
                            4106,
                            AL10.alGetSourcef(sourceState.source, 4106) * Math.min(1.0F, f));
                }

                if (g != 1.0F) {
                    AL10.alSourcef(
                            sourceState.source,
                            4099,
                            Math.max(
                                    0.5F,
                                    Math.min(
                                            2.0F,
                                            AL10.alGetSourcef(sourceState.source, 4099) * g)));
                }

                AL10.alGetError();
            } catch (Throwable throwable) {
            }
        }
    }

    public static void upload(ReverbParams reverbParams, float f) {
        synchronized (LOCK) {
            if (effect != 0 && slot != 0) {
                try {
                    if (eax) {
                        EXTEfx.alEffectf(effect, 1, reverbParams.density);
                        EXTEfx.alEffectf(effect, 2, reverbParams.diffusion);
                        EXTEfx.alEffectf(effect, 3, reverbParams.gain);
                        EXTEfx.alEffectf(effect, 4, reverbParams.gainHF);
                        EXTEfx.alEffectf(effect, 5, reverbParams.gainLF);
                        EXTEfx.alEffectf(effect, 6, reverbParams.decayTime);
                        EXTEfx.alEffectf(effect, 7, reverbParams.decayHFRatio);
                        EXTEfx.alEffectf(effect, 8, reverbParams.decayLFRatio);
                        EXTEfx.alEffectf(effect, 9, reverbParams.reflectionsGain);
                        EXTEfx.alEffectf(effect, 10, reverbParams.reflectionsDelay);
                        EXTEfx.alEffectf(effect, 12, reverbParams.lateGain);
                        EXTEfx.alEffectf(effect, 13, reverbParams.lateDelay);
                        EXTEfx.alEffectf(effect, 15, reverbParams.echoTime);
                        EXTEfx.alEffectf(effect, 16, reverbParams.echoDepth);
                        EXTEfx.alEffectf(effect, 17, reverbParams.modTime);
                        EXTEfx.alEffectf(effect, 18, reverbParams.modDepth);
                        EXTEfx.alEffectf(effect, 19, reverbParams.airAbsorptionGainHF);
                        EXTEfx.alEffecti(effect, 23, 1);
                    } else {
                        EXTEfx.alEffectf(effect, 1, reverbParams.density);
                        EXTEfx.alEffectf(effect, 2, reverbParams.diffusion);
                        EXTEfx.alEffectf(effect, 3, reverbParams.gain);
                        EXTEfx.alEffectf(effect, 4, reverbParams.gainHF);
                        EXTEfx.alEffectf(effect, 5, reverbParams.decayTime);
                        EXTEfx.alEffectf(effect, 6, reverbParams.decayHFRatio);
                        EXTEfx.alEffectf(effect, 7, reverbParams.reflectionsGain);
                        EXTEfx.alEffectf(effect, 8, reverbParams.reflectionsDelay);
                        EXTEfx.alEffectf(effect, 9, reverbParams.lateGain);
                        EXTEfx.alEffectf(effect, 10, reverbParams.lateDelay);
                        EXTEfx.alEffectf(effect, 11, reverbParams.airAbsorptionGainHF);
                        EXTEfx.alEffecti(effect, 13, 1);
                    }

                    EXTEfx.alAuxiliaryEffectSloti(slot, 1, effect);
                    EXTEfx.alAuxiliaryEffectSlotf(slot, 2, clamp01(f));
                    AL10.alGetError();
                } catch (Throwable throwable) {
                }
            }
        }
    }

    public static void slotGain(float f) {
        synchronized (LOCK) {
            if (slot != 0) {
                try {
                    EXTEfx.alAuxiliaryEffectSlotf(slot, 2, clamp01(f));
                    AL10.alGetError();
                } catch (Throwable throwable) {
                }
            }
        }
    }

    private static float clamp01(float f) {
        return Float.isNaN(f) ? 0.0F : (f < 0.0F ? 0.0F : (f > 1.0F ? 1.0F : f));
    }
}
