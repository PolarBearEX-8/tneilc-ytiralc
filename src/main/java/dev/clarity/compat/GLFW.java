package dev.clarity.compat;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.sdl.SDLEvents;
import org.lwjgl.sdl.SDLHints;
import org.lwjgl.sdl.SDLKeyboard;
import org.lwjgl.sdl.SDLMouse;
import org.lwjgl.sdl.SDLProperties;
import org.lwjgl.sdl.SDLVideo;
import org.lwjgl.sdl.SDL_EventFilter;
import org.lwjgl.sdl.SDLVideo.Functions;
import org.lwjgl.system.JNI;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

public final class GLFW {
    public static final int GLFW_FALSE = 0;
    public static final int GLFW_TRUE = 1;
    public static final int GLFW_RELEASE = 0;
    public static final int GLFW_PRESS = 1;
    public static final int GLFW_REPEAT = -1;
    public static final int GLFW_FOCUSED = 131073;
    public static final int GLFW_ICONIFIED = 131074;
    public static final int GLFW_KEY_UNKNOWN = -1;
    public static final int GLFW_KEY_SPACE = 32;
    public static final int GLFW_KEY_APOSTROPHE = 39;
    public static final int GLFW_KEY_COMMA = 44;
    public static final int GLFW_KEY_MINUS = 45;
    public static final int GLFW_KEY_PERIOD = 46;
    public static final int GLFW_KEY_SLASH = 47;
    public static final int GLFW_KEY_0 = 48;
    public static final int GLFW_KEY_1 = 49;
    public static final int GLFW_KEY_2 = 50;
    public static final int GLFW_KEY_3 = 51;
    public static final int GLFW_KEY_4 = 52;
    public static final int GLFW_KEY_5 = 53;
    public static final int GLFW_KEY_6 = 54;
    public static final int GLFW_KEY_7 = 55;
    public static final int GLFW_KEY_8 = 56;
    public static final int GLFW_KEY_9 = 57;
    public static final int GLFW_KEY_SEMICOLON = 59;
    public static final int GLFW_KEY_EQUAL = 61;
    public static final int GLFW_KEY_A = 65;
    public static final int GLFW_KEY_B = 66;
    public static final int GLFW_KEY_C = 67;
    public static final int GLFW_KEY_D = 68;
    public static final int GLFW_KEY_E = 69;
    public static final int GLFW_KEY_F = 70;
    public static final int GLFW_KEY_G = 71;
    public static final int GLFW_KEY_H = 72;
    public static final int GLFW_KEY_I = 73;
    public static final int GLFW_KEY_J = 74;
    public static final int GLFW_KEY_K = 75;
    public static final int GLFW_KEY_L = 76;
    public static final int GLFW_KEY_M = 77;
    public static final int GLFW_KEY_N = 78;
    public static final int GLFW_KEY_O = 79;
    public static final int GLFW_KEY_P = 80;
    public static final int GLFW_KEY_Q = 81;
    public static final int GLFW_KEY_R = 82;
    public static final int GLFW_KEY_S = 83;
    public static final int GLFW_KEY_T = 84;
    public static final int GLFW_KEY_U = 85;
    public static final int GLFW_KEY_V = 86;
    public static final int GLFW_KEY_W = 87;
    public static final int GLFW_KEY_X = 88;
    public static final int GLFW_KEY_Y = 89;
    public static final int GLFW_KEY_Z = 90;
    public static final int GLFW_KEY_LEFT_BRACKET = 91;
    public static final int GLFW_KEY_BACKSLASH = 92;
    public static final int GLFW_KEY_RIGHT_BRACKET = 93;
    public static final int GLFW_KEY_GRAVE_ACCENT = 96;
    public static final int GLFW_KEY_ESCAPE = 256;
    public static final int GLFW_KEY_ENTER = 257;
    public static final int GLFW_KEY_TAB = 258;
    public static final int GLFW_KEY_BACKSPACE = 259;
    public static final int GLFW_KEY_INSERT = 260;
    public static final int GLFW_KEY_DELETE = 261;
    public static final int GLFW_KEY_RIGHT = 262;
    public static final int GLFW_KEY_LEFT = 263;
    public static final int GLFW_KEY_DOWN = 264;
    public static final int GLFW_KEY_UP = 265;
    public static final int GLFW_KEY_PAGE_UP = 266;
    public static final int GLFW_KEY_PAGE_DOWN = 267;
    public static final int GLFW_KEY_HOME = 268;
    public static final int GLFW_KEY_END = 269;
    public static final int GLFW_KEY_CAPS_LOCK = 280;
    public static final int GLFW_KEY_SCROLL_LOCK = 281;
    public static final int GLFW_KEY_NUM_LOCK = 282;
    public static final int GLFW_KEY_PRINT_SCREEN = 283;
    public static final int GLFW_KEY_PAUSE = 284;
    public static final int GLFW_KEY_F1 = 290;
    public static final int GLFW_KEY_F2 = 291;
    public static final int GLFW_KEY_F3 = 292;
    public static final int GLFW_KEY_F4 = 293;
    public static final int GLFW_KEY_F5 = 294;
    public static final int GLFW_KEY_F6 = 295;
    public static final int GLFW_KEY_F7 = 296;
    public static final int GLFW_KEY_F8 = 297;
    public static final int GLFW_KEY_F9 = 298;
    public static final int GLFW_KEY_F10 = 299;
    public static final int GLFW_KEY_F11 = 300;
    public static final int GLFW_KEY_F12 = 301;
    public static final int GLFW_KEY_F13 = 302;
    public static final int GLFW_KEY_F14 = 303;
    public static final int GLFW_KEY_F15 = 304;
    public static final int GLFW_KEY_F16 = 305;
    public static final int GLFW_KEY_F17 = 306;
    public static final int GLFW_KEY_F18 = 307;
    public static final int GLFW_KEY_F19 = 308;
    public static final int GLFW_KEY_F20 = 309;
    public static final int GLFW_KEY_F21 = 310;
    public static final int GLFW_KEY_F22 = 311;
    public static final int GLFW_KEY_F23 = 312;
    public static final int GLFW_KEY_F24 = 313;
    public static final int GLFW_KEY_KP_0 = 320;
    public static final int GLFW_KEY_KP_1 = 321;
    public static final int GLFW_KEY_KP_2 = 322;
    public static final int GLFW_KEY_KP_3 = 323;
    public static final int GLFW_KEY_KP_4 = 324;
    public static final int GLFW_KEY_KP_5 = 325;
    public static final int GLFW_KEY_KP_6 = 326;
    public static final int GLFW_KEY_KP_7 = 327;
    public static final int GLFW_KEY_KP_8 = 328;
    public static final int GLFW_KEY_KP_9 = 329;
    public static final int GLFW_KEY_KP_DECIMAL = 330;
    public static final int GLFW_KEY_KP_DIVIDE = 331;
    public static final int GLFW_KEY_KP_MULTIPLY = 332;
    public static final int GLFW_KEY_KP_SUBTRACT = 333;
    public static final int GLFW_KEY_KP_ADD = 334;
    public static final int GLFW_KEY_KP_ENTER = 335;
    public static final int GLFW_KEY_KP_EQUAL = 336;
    public static final int GLFW_KEY_LEFT_SHIFT = 340;
    public static final int GLFW_KEY_LEFT_CONTROL = 341;
    public static final int GLFW_KEY_LEFT_ALT = 342;
    public static final int GLFW_KEY_LEFT_SUPER = 343;
    public static final int GLFW_KEY_RIGHT_SHIFT = 344;
    public static final int GLFW_KEY_RIGHT_CONTROL = 345;
    public static final int GLFW_KEY_RIGHT_ALT = 346;
    public static final int GLFW_KEY_RIGHT_SUPER = 347;
    public static final int GLFW_KEY_MENU = 348;
    public static final int GLFW_MOD_SHIFT = 1;
    public static final int GLFW_MOD_CONTROL = 2;
    public static final int GLFW_MOD_ALT = 4;
    public static final int GLFW_MOD_SUPER = 8;
    public static final int GLFW_MOD_CAPS_LOCK = 16;
    public static final int GLFW_MOD_NUM_LOCK = 32;
    public static final int GLFW_MOUSE_BUTTON_1 = 0;
    public static final int GLFW_MOUSE_BUTTON_2 = 1;
    public static final int GLFW_MOUSE_BUTTON_3 = 2;
    public static final int GLFW_MOUSE_BUTTON_4 = 3;
    public static final int GLFW_MOUSE_BUTTON_5 = 4;
    public static final int GLFW_MOUSE_BUTTON_6 = 5;
    public static final int GLFW_MOUSE_BUTTON_7 = 6;
    public static final int GLFW_MOUSE_BUTTON_8 = 7;
    public static final int GLFW_MOUSE_BUTTON_LEFT = 0;
    public static final int GLFW_MOUSE_BUTTON_RIGHT = 1;
    public static final int GLFW_MOUSE_BUTTON_MIDDLE = 2;
    private static final int[] PAIRS =
            new int[] {
                32, 44, 39, 52, 44, 54, 45, 45, 46, 55, 47, 56, 48, 39, 49, 30, 50, 31, 51, 32, 52,
                33, 53, 34, 54, 35, 55, 36, 56, 37, 57, 38, 59, 51, 61, 46, 65, 4, 66, 5, 67, 6, 68,
                7, 69, 8, 70, 9, 71, 10, 72, 11, 73, 12, 74, 13, 75, 14, 76, 15, 77, 16, 78, 17, 79,
                18, 80, 19, 81, 20, 82, 21, 83, 22, 84, 23, 85, 24, 86, 25, 87, 26, 88, 27, 89, 28,
                90, 29, 91, 47, 92, 49, 93, 48, 96, 53, 256, 41, 257, 40, 258, 43, 259, 42, 260, 73,
                261, 76, 262, 79, 263, 80, 264, 81, 265, 82, 266, 75, 267, 78, 268, 74, 269, 77,
                280, 57, 281, 71, 282, 83, 283, 70, 284, 72, 290, 58, 291, 59, 292, 60, 293, 61,
                294, 62, 295, 63, 296, 64, 297, 65, 298, 66, 299, 67, 300, 68, 301, 69, 302, 104,
                303, 105, 304, 106, 305, 107, 306, 108, 307, 109, 308, 110, 309, 111, 310, 112, 311,
                113, 312, 114, 313, 115, 320, 98, 321, 89, 322, 90, 323, 91, 324, 92, 325, 93, 326,
                94, 327, 95, 328, 96, 329, 97, 330, 99, 331, 84, 332, 85, 333, 86, 334, 87, 335, 88,
                336, 103, 340, 225, 341, 224, 342, 226, 343, 227, 344, 229, 345, 228, 346, 230, 347,
                231, 348, 101
            };
    private static final int[] TO_SCAN = new int[352];
    private static final int[] TO_KEY = new int[512];
    private static final Map<Long, Long> contexts;
    private static final Set<Integer> closing;
    private static final Set<Integer> ours;
    private static long gameWindow;
    private static long gameContext;
    private static SDL_EventFilter filter;

    private GLFW() {}

    public static int key(int i) {
        return i >= 0 && i < TO_KEY.length ? TO_KEY[i] : -1;
    }

    public static int scancode(int i) {
        return i >= 0 && i < TO_SCAN.length ? TO_SCAN[i] : 0;
    }

    public static int button(int i) {
        return i == 2 ? 2 : (i == 3 ? 1 : i - 1);
    }

    public static int sdlButton(int i) {
        return i == 2 ? 2 : (i == 1 ? 3 : i + 1);
    }

    public static int mods(int i) {
        int b = 0;
        if ((i & 3) != 0) {
            b |= 1;
        }

        if ((i & 192) != 0) {
            b |= 2;
        }

        if ((i & 768) != 0) {
            b |= 4;
        }

        if ((i & 3072) != 0) {
            b |= 8;
        }

        if ((i & 8192) != 0) {
            b |= 16;
        }

        if ((i & 4096) != 0) {
            b |= 32;
        }

        return b;
    }

    public static int glfwGetKey(long l, int i) {
        int j = scancode(i);
        if (j == 0) {
            return 0;
        }

        ByteBuffer byteBuffer = SDLKeyboard.SDL_GetKeyboardState();
        return byteBuffer != null && j < byteBuffer.capacity() && byteBuffer.get(j) != 0 ? 1 : 0;
    }

    public static int glfwGetMouseButton(long l, int i) {
        if (i >= 0 && i <= 7) {
            int j = SDLMouse.SDL_GetMouseState((FloatBuffer) null, null);
            return (j & 1 << sdlButton(i) - 1) != 0 ? 1 : 0;
        } else {
            return 0;
        }
    }

    public static void glfwGetCursorPos(long l, double[] d, double[] e) {
        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            FloatBuffer floatBuffer = memoryStack.callocFloat(1);
            FloatBuffer floatBuffer1 = memoryStack.callocFloat(1);
            SDLMouse.SDL_GetMouseState(floatBuffer, floatBuffer1);
            d[0] = floatBuffer.get(0);
            e[0] = floatBuffer1.get(0);
        }
    }

    public static void glfwGetWindowSize(long l, int[] i, int[] j) {
        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            IntBuffer intBuffer = memoryStack.callocInt(1);
            IntBuffer intBuffer1 = memoryStack.callocInt(1);
            SDLVideo.SDL_GetWindowSize(l, intBuffer, intBuffer1);
            i[0] = intBuffer.get(0);
            j[0] = intBuffer1.get(0);
        }
    }

    public static void glfwGetWindowSize(long l, IntBuffer intBuffer, IntBuffer intBuffer1) {
        SDLVideo.SDL_GetWindowSize(l, intBuffer, intBuffer1);
    }

    public static void glfwGetWindowPos(long l, IntBuffer intBuffer, IntBuffer intBuffer1) {
        SDLVideo.SDL_GetWindowPosition(l, intBuffer, intBuffer1);
    }

    public static void glfwSetWindowPos(long l, int i, int j) {
        SDLVideo.SDL_SetWindowPosition(l, i, j);
    }

    public static void glfwSetWindowSize(long l, int i, int j) {
        SDLVideo.SDL_SetWindowSize(l, i, j);
    }

    public static void glfwGetFramebufferSize(long l, int[] i, int[] j) {
        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            IntBuffer intBuffer = memoryStack.callocInt(1);
            IntBuffer intBuffer1 = memoryStack.callocInt(1);
            SDLVideo.SDL_GetWindowSizeInPixels(l, intBuffer, intBuffer1);
            i[0] = intBuffer.get(0);
            j[0] = intBuffer1.get(0);
        }
    }

    public static float contentScale(long l) {
        return SDLVideo.SDL_GetWindowDisplayScale(l);
    }

    public static int glfwGetWindowAttrib(long l, int i) {
        long m = SDLVideo.SDL_GetWindowFlags(l);
        long n = i == 131073 ? 512L : (i == 131074 ? 64L : 0L);
        return (m & n) != 0L ? 1 : 0;
    }

    public static boolean fullscreen(long l) {
        return (SDLVideo.SDL_GetWindowFlags(l) & 1L) != 0L;
    }

    public static boolean wayland() {
        return "wayland".equals(SDLVideo.SDL_GetCurrentVideoDriver());
    }

    public static long pointerProperty(long l, String string) {
        return SDLProperties.SDL_GetPointerProperty(
                SDLVideo.SDL_GetWindowProperties(l), string, 0L);
    }

    public static long numberProperty(long l, String string) {
        return SDLProperties.SDL_GetNumberProperty(SDLVideo.SDL_GetWindowProperties(l), string, 0L);
    }

    public static long createSharedWindow(
            long p, boolean bl, boolean bl1, int i, int j, String string) {
        gameWindow = SDLVideo.SDL_GL_GetCurrentWindow();
        gameContext = SDLVideo.SDL_GL_GetCurrentContext();
        if (gameContext == 0L) {
            return 0L;
        }

        int k = GL33C.glGetInteger(33307);
        int l = GL33C.glGetInteger(33308);
        boolean bl2 = (GL33C.glGetInteger(37158) & 2) != 0;
        boolean bl3 = (GL33C.glGetInteger(33310) & 8) != 0;
        watchEvents();
        long m = 8202L;
        if (bl) {
            m |= 3221225488L;
            if (bl1) {
                m |= 65536L;
            }
        } else {
            m |= 32L;
        }

        long n = 0L;
        long o = 0L;

        try {
            SDLVideo.SDL_GL_ResetAttributes();
            SDLVideo.SDL_GL_SetAttribute(17, Math.max(3, k));
            SDLVideo.SDL_GL_SetAttribute(18, k > 3 ? l : Math.max(3, l));
            SDLVideo.SDL_GL_SetAttribute(20, bl2 ? 2 : 1);
            if (!bl2) {
                SDLVideo.SDL_GL_SetAttribute(19, 2);
            }

            if (bl3) {
                SDLVideo.SDL_GL_SetAttribute(25, 1);
            }

            SDLVideo.SDL_GL_SetAttribute(3, 8);
            SDLVideo.SDL_GL_SetAttribute(6, 0);
            SDLVideo.SDL_GL_SetAttribute(7, 0);
            SDLVideo.SDL_GL_SetAttribute(21, 1);
            n = SDLVideo.SDL_CreateWindow(string, i, j, m);
            if (n != 0L) {
                ours.add(SDLVideo.SDL_GetWindowID(n));
                o = JNI.invokePP(n, Functions.GL_CreateContext);
            }
        } finally {
            SDLVideo.SDL_GL_ResetAttributes();
            SDLVideo.SDL_GL_MakeCurrent(gameWindow, gameContext);
        }

        if (o != 0L && !shares(n, o)) {
            SDLVideo.SDL_GL_DestroyContext(o);
            o = 0L;
        }

        if (n != 0L && o != 0L) {
            contexts.put(n, o);
            return n;
        }

        if (n != 0L) {
            ours.remove(SDLVideo.SDL_GetWindowID(n));
            SDLVideo.SDL_DestroyWindow(n);
        }

        return 0L;
    }

    private static boolean shares(long l, long m) {
        int i = GL33C.glGetInteger(32873);
        int j = GL33C.glGenTextures();
        GL33C.glBindTexture(3553, j);
        GL33C.glBindTexture(3553, i);
        GL33C.glFlush();
        boolean bl = false;

        try {
            bl = SDLVideo.SDL_GL_MakeCurrent(l, m) && GL33C.glIsTexture(j);
        } finally {
            SDLVideo.SDL_GL_MakeCurrent(gameWindow, gameContext);
        }

        GL33C.glDeleteTextures(j);
        return bl;
    }

    private static void watchEvents() {
        if (filter == null) {
            filter =
                    SDL_EventFilter.create(
                            (m, l) -> {
                                int i = MemoryUtil.memGetInt(l);
                                if (i >= 514 && i <= 538) {
                                    int j = MemoryUtil.memGetInt(l + 16L);
                                    if (!ours.contains(j)) {
                                        return true;
                                    }

                                    if (i == 528) {
                                        closing.add(j);
                                    }

                                    return false;
                                } else {
                                    return true;
                                }
                            });
            SDLEvents.SDL_SetEventFilter(filter, 0L);
        }
    }

    public static void glfwMakeContextCurrent(long l) {
        Long long1 = (Long) contexts.get(l);
        if (long1 != null) {
            gameWindow = SDLVideo.SDL_GL_GetCurrentWindow();
            gameContext = SDLVideo.SDL_GL_GetCurrentContext();
            if (!SDLVideo.SDL_GL_MakeCurrent(l, long1)) {
                throw new IllegalStateException("SDL_GL_MakeCurrent");
            }
        } else if (gameContext != 0L) {
            SDLVideo.SDL_GL_MakeCurrent(gameWindow, gameContext);
        }
    }

    public static void glfwSwapInterval(int i) {
        SDLVideo.SDL_GL_SetSwapInterval(i);
    }

    public static void glfwSwapBuffers(long l) {
        SDLVideo.SDL_GL_SwapWindow(l);
    }

    public static void glfwShowWindow(long l) {
        String string = SDLHints.SDL_GetHint("SDL_WINDOW_ACTIVATE_WHEN_SHOWN");
        SDLHints.SDL_SetHint("SDL_WINDOW_ACTIVATE_WHEN_SHOWN", "0");

        try {
            SDLVideo.SDL_ShowWindow(l);
        } finally {
            SDLHints.SDL_SetHint("SDL_WINDOW_ACTIVATE_WHEN_SHOWN", string == null ? "1" : string);
        }
    }

    public static void glfwHideWindow(long l) {
        SDLVideo.SDL_HideWindow(l);
    }

    public static boolean glfwWindowShouldClose(long l) {
        return closing.contains(SDLVideo.SDL_GetWindowID(l));
    }

    public static void glfwSetWindowShouldClose(long l, boolean bl) {
        int i = SDLVideo.SDL_GetWindowID(l);
        if (bl) {
            closing.add(i);
        } else {
            closing.remove(i);
        }
    }

    public static void glfwDestroyWindow(long l) {
        Long long1 = (Long) contexts.remove(l);
        int i = SDLVideo.SDL_GetWindowID(l);
        if (long1 != null) {
            SDLVideo.SDL_GL_DestroyContext(long1);
        }

        SDLVideo.SDL_DestroyWindow(l);
        closing.remove(i);
        if (contexts.isEmpty()) {
            SDLEvents.SDL_SetEventFilter(null, 0L);
            filter = null;
        }
    }

    static {
        Arrays.fill(TO_KEY, -1);

        for (int pairIndex = 0; pairIndex < PAIRS.length; pairIndex += 2) {
            TO_SCAN[PAIRS[pairIndex]] = PAIRS[pairIndex + 1];
            TO_KEY[PAIRS[pairIndex + 1]] = PAIRS[pairIndex];
        }

        contexts = new HashMap<>();
        closing = ConcurrentHashMap.newKeySet();
        ours = ConcurrentHashMap.newKeySet();
    }
}
