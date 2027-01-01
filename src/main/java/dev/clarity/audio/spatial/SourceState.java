package dev.clarity.audio.spatial;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;

public final class SourceState {
    final int source;
    volatile double x;
    volatile double y;
    volatile double z;
    volatile boolean relative = false;
    volatile boolean attenuated = true;
    volatile boolean playing = false;
    volatile int kind = 0;
    volatile float sendBoost = 1.0F;
    volatile float hfMul = 1.0F;
    volatile float tGain = 1.0F;
    volatile float tHf = 1.0F;
    volatile float tSend = 0.5F;
    volatile float tSendHf = 1.0F;
    volatile boolean muffled;
    float cGain = 1.0F;
    float cHf = 1.0F;
    float cSend = 0.5F;
    float cSendHf = 1.0F;
    float aGain = -1.0F;
    float aHf = -1.0F;
    float aSend = -1.0F;
    float aSendHf = -1.0F;
    boolean attached;
    int lastEval = -1000;
    private static Field sourceField;
    private static boolean looked;

    SourceState(Object object) {
        this.source = readSource(object);
    }

    private static int readSource(Object object) {
        try {
            if (!looked) {
                looked = true;
                Field field = null;

                for (Field field1 : object.getClass().getDeclaredFields()) {
                    if (field1.getType() == int.class
                            && !Modifier.isStatic(field1.getModifiers())) {
                        if (field1.getName().equals("source")) {
                            sourceField = field1;
                            break;
                        }

                        if (field == null && Modifier.isFinal(field1.getModifiers())) {
                            field = field1;
                        }
                    }
                }

                if (sourceField == null) {
                    sourceField = field;
                }

                if (sourceField != null) {
                    sourceField.setAccessible(true);
                }
            }

            return sourceField == null ? -1 : sourceField.getInt(object);
        } catch (Throwable throwable) {
            return -1;
        }
    }
}
