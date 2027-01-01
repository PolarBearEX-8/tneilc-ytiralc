package dev.clarity.alts;

import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.authlib.services.MinecraftServicesDiscoveryService;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import sun.misc.Unsafe;

public final class SessionSwapper {
    private static User originalUser;
    private static UserApiService originalApi;
    private static boolean swapped;
    private static String launcherName;
    private static String launcherUuid;
    private static MinecraftServicesDiscoveryService discovery;
    private static final Unsafe UNSAFE = loadUnsafe();

    private SessionSwapper() {}

    public static void rememberLauncher() {
        if (launcherName == null && !swapped) {
            try {
                User user = Minecraft.getInstance().getUser();
                if (user != null && user.getName() != null && !user.getName().isEmpty()) {
                    launcherName = user.getName();

                    try {
                        launcherUuid = user.getProfileId().toString();
                    } catch (Throwable throwable) {
                        launcherUuid = "";
                    }
                }
            } catch (Throwable throwable1) {
            }
        }
    }

    public static String launcherName() {
        return launcherName;
    }

    public static String launcherUuid() {
        return launcherUuid == null ? "" : launcherUuid;
    }

    public static String originalName() {
        try {
            return swapped && originalUser != null ? originalUser.getName() : null;
        } catch (Throwable throwable) {
            return null;
        }
    }

    public static void restoreOriginal() throws Exception {
        if (swapped && originalUser != null) {
            Minecraft minecraft = Minecraft.getInstance();
            setFieldOfType(minecraft, User.class, originalUser);
            if (originalApi != null) {
                setFieldOfType(minecraft, UserApiService.class, originalApi);

                try {
                    rebuildProfileKeys(minecraft, originalApi, originalUser);
                } catch (Throwable throwable) {
                }
            }

            swapped = false;
        }
    }

    public static void apply(AltStore.Alt alt) throws Exception {
        Minecraft minecraft = Minecraft.getInstance();
        rememberLauncher();
        if (!swapped) {
            originalUser = (User) getFieldOfType(minecraft, User.class);

            try {
                originalApi = (UserApiService) getFieldOfType(minecraft, UserApiService.class);
            } catch (Throwable throwable1) {
            }

            swapped = true;
        }

        User user = newUser(alt.name, parseUuid(alt.uuid), alt.mcToken);
        if (!setFieldOfType(minecraft, User.class, user)) {
            throw new IllegalStateException("couldn't find the session field");
        }

        setFieldOfType(
                minecraft, ProfileKeyPairManager.class, ProfileKeyPairManager.EMPTY_KEY_MANAGER);

        try {
            if (discovery == null) {
                discovery =
                        MinecraftServicesDiscoveryService.create(
                                minecraft.getProxy(),
                                true,
                                SharedConstants.getCurrentVersion().id());
            }

            UserApiService userApiService = discovery.createUserApiService(alt.mcToken);
            setFieldOfType(minecraft, UserApiService.class, userApiService);
            rebuildProfileKeys(minecraft, userApiService, user);
        } catch (Throwable throwable) {
        }
    }

    private static User newUser(String string, UUID uUID, String string1) throws Exception {
        Constructor[] constructors = User.class.getDeclaredConstructors();
        Arrays.sort(
                constructors,
                Comparator.<Constructor>comparingInt(
                                constructor1 -> constructor1.getParameterCount())
                        .reversed());
        Exception exception = null;

        for (Constructor constructor : constructors) {
            try {
                Class[] class_x = constructor.getParameterTypes();
                Object[] objects = new Object[class_x.length];
                int i = 0;
                boolean bl = true;

                for (int j = 0; j < class_x.length; j++) {
                    Class<?> parameterType = class_x[j];
                    if (parameterType == String.class) {
                        objects[j] = i++ == 0 ? string : string1;
                    } else if (parameterType == UUID.class) {
                        objects[j] = uUID;
                    } else if (parameterType == Optional.class) {
                        objects[j] = Optional.empty();
                    } else {
                        if (!parameterType.isEnum()) {
                            bl = false;
                            break;
                        }

                        objects[j] = msaConstant(parameterType);
                    }
                }

                if (bl && i >= 2) {
                    constructor.setAccessible(true);
                    return (User) constructor.newInstance(objects);
                }
            } catch (Exception exception1) {
                exception = exception1;
            }
        }

        throw exception != null ? exception : new IllegalStateException("no usable User constructor");
    }

    private static Object msaConstant(Class class_) {
        Object[] objects = class_.getEnumConstants();

        for (Object object : objects) {
            if (((Enum) object).name().equalsIgnoreCase("MSA")) {
                return object;
            }
        }

        for (Object object1 : objects) {
            for (Field field : class_.getDeclaredFields()) {
                if (field.getType() == String.class && !Modifier.isStatic(field.getModifiers())) {
                    try {
                        field.setAccessible(true);
                        if ("msa".equalsIgnoreCase((String) field.get(object1))) {
                            return object1;
                        }
                    } catch (Throwable throwable) {
                    }
                }
            }
        }

        return objects[objects.length - 1];
    }

    private static void rebuildProfileKeys(
            Minecraft minecraft, UserApiService userApiService, User user) throws Exception {
        setFieldOfType(
                minecraft,
                ProfileKeyPairManager.class,
                ProfileKeyPairManager.create(
                        userApiService, user, minecraft.gameDirectory.toPath()));
    }

    private static Object getFieldOfType(Object object, Class class_) throws Exception {
        for (Class class_x = object.getClass();
                class_x != null && class_x != Object.class;
                class_x = class_x.getSuperclass()) {
            for (Field field : class_x.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers())
                        && class_x.isAssignableFrom(field.getType())) {
                    field.setAccessible(true);
                    return field.get(object);
                }
            }
        }

        return null;
    }

    private static boolean setFieldOfType(Object object, Class class_, Object object1)
            throws Exception {
        for (Class class_x = object.getClass();
                class_x != null && class_x != Object.class;
                class_x = class_x.getSuperclass()) {
            for (Field field : class_x.getDeclaredFields()) {
                if (!Modifier.isStatic(field.getModifiers()) && field.getType() == class_x) {
                    setField(field, object, object1);
                    return true;
                }
            }
        }

        return false;
    }

    private static void setField(Field field, Object object, Object object1) throws Exception {
        try {
            field.setAccessible(true);
            field.set(object, object1);
        } catch (IllegalAccessException illegalAccessException) {
            if (UNSAFE == null) {
                throw illegalAccessException;
            }

            long l = UNSAFE.objectFieldOffset(field);
            UNSAFE.putObjectVolatile(object, l, object1);
        }
    }

    private static Unsafe loadUnsafe() {
        try {
            Field field = Unsafe.class.getDeclaredField("theUnsafe");
            field.setAccessible(true);
            return (Unsafe) field.get(null);
        } catch (Throwable throwable) {
            return null;
        }
    }

    public static UUID offlineUuid(String string) {
        String string1 = String.valueOf(string);
        return UUID.nameUUIDFromBytes(("OfflinePlayer:" + string1).getBytes(StandardCharsets.UTF_8));
    }

    static UUID parseUuid(String string) {
        String string1 = string.replace("-", "");
        if (string1.length() != 32) {
            String string2 = String.valueOf(string);
            return UUID.nameUUIDFromBytes(("OfflinePlayer:" + string2).getBytes());
        } else {
            String string8 = string1.substring(0, 8);
            String string9 = string1.substring(8, 12);
            String string10 = string1.substring(12, 16);
            String string11 = string1.substring(16, 20);
            String string7 = String.valueOf(string1.substring(20));
            String string6 = String.valueOf(string11);
            String string5 = String.valueOf(string10);
            String string4 = String.valueOf(string9);
            String string3 = String.valueOf(string8);
            return UUID.fromString(
                    string3 + "-" + string4 + "-" + string5 + "-" + string6
                            + "-" + string7);
        }
    }
}
