package dev.clarity.friends.online;

import com.mojang.authlib.minecraft.SessionService;
import java.io.Serializable;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;

final class MojangAuth {
    private MojangAuth() {}

    static String profileId(Minecraft minecraft) {
        try {
            User user = minecraft.getUser();
            if (call(user, "getProfileId") instanceof UUID uUID) {
                return uUID.toString();
            }

            Object object = call(user, "getUuid");
            if (object != null) {
                return parse(String.valueOf(object));
            }
        } catch (Throwable throwable1) {
        }

        try {
            if (minecraft.player != null) {
                return minecraft.player.getUUID().toString();
            }
        } catch (Throwable throwable) {
        }

        return null;
    }

    static String profileName(Minecraft minecraft) {
        try {
            Object object = call(minecraft.getUser(), "getName");
            if (object != null) {
                return String.valueOf(object);
            }
        } catch (Throwable throwable) {
        }

        return null;
    }

    static String accessToken(Minecraft minecraft) {
        try {
            Object object = call(minecraft.getUser(), "getAccessToken");
            return object == null ? null : String.valueOf(object);
        } catch (Throwable throwable) {
            return null;
        }
    }

    static String offlineUuid(String string) {
        if (string != null && !string.isEmpty()) {
            try {
                MessageDigest messageDigest = MessageDigest.getInstance("MD5");
                String string1 = String.valueOf(string);
                byte[] b =
                        messageDigest.digest(
                                ("OfflinePlayer:" + string1).getBytes(StandardCharsets.UTF_8));
                b[6] = (byte) (b[6] & 15 | 48);
                b[8] = (byte) (b[8] & 63 | 128);
                StringBuilder stringBuilder = new StringBuilder(36);

                for (int i = 0; i < 16; i++) {
                    if (i == 4 || i == 6 || i == 8 || i == 10) {
                        stringBuilder.append('-');
                    }

                    stringBuilder
                            .append(Character.forDigit(b[i] >> 4 & 15, 16))
                            .append(Character.forDigit(b[i] & 15, 16));
                }

                return stringBuilder.toString();
            } catch (Throwable throwable) {
                return null;
            }
        } else {
            return null;
        }
    }

    static boolean isOffline(Minecraft minecraft) {
        String string = profileName(minecraft);
        if (string != null && !string.isEmpty()) {
            String string1 = profileId(minecraft);
            String string2 = offlineUuid(string);
            if (string1 != null && string2 != null && string1.equalsIgnoreCase(string2)) {
                return true;
            }

            String string3 = accessToken(minecraft);
            return string3 == null
                    || string3.isBlank()
                    || string3.equals("-")
                    || string3.equals("0")
                    || string3.equalsIgnoreCase("null")
                    || string3.equalsIgnoreCase("none");
        } else {
            return true;
        }
    }

    static String join(Minecraft minecraft, String string) {
        if (string != null && !string.isEmpty()) {
            try {
                User user = minecraft.getUser();
                Object object1 = call(user, "getAccessToken");
                String string5 = profileId(minecraft);
                if (object1 != null && string5 != null) {
                    Object object = sessionService(minecraft);
                    if (object == null) {
                        return "session service not found";
                    }

                    Method method = null;

                    for (Method method1 : object.getClass().getMethods()) {
                        if (method1.getName().equals("joinServer") && method1.getParameterCount() == 3) {
                            method = method1;
                            break;
                        }
                    }

                    if (method == null) {
                        return "joinServer not found";
                    }

                    Class[] class_ = method.getParameterTypes();
                    Serializable serializable =
                            class_[0] == UUID.class ? UUID.fromString(string5) : string5;
                    method.invoke(object, serializable, String.valueOf(object1), string);
                    return null;
                } else {
                    return "no session";
                }
            } catch (InvocationTargetException invocationTargetException) {
                Throwable throwable = invocationTargetException.getCause();
                String string1 = throwable == null ? null : throwable.getMessage();
                String string6;
                if (string1 == null) {
                    string6 = "";
                } else {
                    String string2 = String.valueOf(string1);
                    string6 = ": " + string2;
                }

                String string3 = String.valueOf(string6);
                return "Mojang rejected the login" + string3;
            } catch (Throwable throwable1) {
                String string4 = String.valueOf(throwable1.getClass().getSimpleName());
                return "auth failed: " + string4;
            }
        } else {
            return "bad challenge";
        }
    }

    private static Object sessionService(Minecraft minecraft) {
        try {
            SessionService sessionService = minecraft.services().sessionService();
            if (sessionService != null) {
                return sessionService;
            }
        } catch (Throwable throwable1) {
        }

        Class class_;
        try {
            class_ = Class.forName("com.mojang.authlib.minecraft.SessionService");
        } catch (ClassNotFoundException classNotFoundException) {
            return null;
        }

        Object object = findByType(minecraft, class_);
        if (object != null) {
            return object;
        }

        for (Method method : minecraft.getClass().getMethods()) {
            if (method.getParameterCount() == 0 && !method.getReturnType().isPrimitive()) {
                String string = method.getReturnType().getName();
                if (string.contains("Services") || string.contains("services")) {
                    try {
                        Object object1 = method.invoke(minecraft);
                        Object object2 = findByType(object1, class_);
                        if (object2 != null) {
                            return object2;
                        }
                    } catch (Throwable throwable) {
                    }
                }
            }
        }

        return null;
    }

    private static Object findByType(Object object, Class class_) {
        if (object == null) {
            return null;
        }

        for (Method method : object.getClass().getMethods()) {
            if (method.getParameterCount() == 0
                    && class_.isAssignableFrom(method.getReturnType())) {
                try {
                    Object object1 = method.invoke(object);
                    if (object1 != null) {
                        return object1;
                    }
                } catch (Throwable throwable) {
                }
            }
        }

        return null;
    }

    private static Object call(Object object, String string) {
        if (object == null) {
            return null;
        }

        try {
            return object.getClass().getMethod(string).invoke(object);
        } catch (Throwable throwable) {
            return null;
        }
    }

    private static String parse(String string) {
        String string1 = string.replace("-", "");
        if (string1.length() != 32) {
            return string;
        }

        String string7 = string1.substring(0, 8);
        String string8 = string1.substring(8, 12);
        String string9 = string1.substring(12, 16);
        String string10 = string1.substring(16, 20);
        String string6 = String.valueOf(string1.substring(20));
        String string5 = String.valueOf(string10);
        String string4 = String.valueOf(string9);
        String string3 = String.valueOf(string8);
        String string2 = String.valueOf(string7);
        return string2 + "-" + string3 + "-" + string4 + "-" + string5 + "-"
                + string6;
    }
}
