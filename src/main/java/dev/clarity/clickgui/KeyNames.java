package dev.clarity.clickgui;

import java.nio.charset.StandardCharsets;

public final class KeyNames {
    private KeyNames() {}

    public static String name(int i) {
        if (i >= 65 && i <= 90) {
            return String.valueOf((char) i);
        }

        if (i >= 48 && i <= 57) {
            return String.valueOf((char) i);
        }

        if (i >= 290 && i <= 301) {
            String string = String.valueOf(i - 289);
            return "F" + string;
        }

        return switch (i) {
            case 32 -> "Space";
            case 39 -> "'";
            case 44 -> ",";
            case 45 -> "-";
            case 46 -> ".";
            case 47 -> "/";
            case 59 -> ";";
            case 61 -> "=";
            case 91 -> "[";
            case 92 -> "\\";
            case 93 -> "]";
            case 96 -> "`";
            case 257, 335 -> "Enter";
            case 258 -> "Tab";
            case 259 -> "Backspace";
            case 260 -> "Insert";
            case 261 -> "Delete";
            case 262 -> "ArrowRight";
            case 263 -> "ArrowLeft";
            case 264 -> "ArrowDown";
            case 265 -> "ArrowUp";
            case 266 -> "PageUp";
            case 267 -> "PageDown";
            case 268 -> "Home";
            case 269 -> "End";
            case 280 -> "CapsLock";
            case 281 -> "ScrollLock";
            case 282 -> "NumLock";
            case 283 -> "PrintScreen";
            case 284 -> "Pause";
            case 340, 344 -> "Shift";
            case 341, 345 -> "Control";
            case 342, 346 -> "Alt";
            default -> {
                String string1 = String.valueOf(i);
                yield "Key " + string1;
            }
        };
    }
}
