package dev.clarity.bridge;

import net.minecraft.client.multiplayer.chat.GuiMessage;
import java.nio.charset.StandardCharsets;
import java.util.List;
import dev.clarity.friends.Friend;
import dev.clarity.friends.FriendManager;
import dev.clarity.friends.Friends;
import dev.clarity.friends.online.DirectMessages;
import dev.clarity.friends.online.GlobalChat;
import dev.clarity.modules.utility.NameProtect;
import dev.clarity.modules.visual.CustomChat;
import dev.clarity.modules.visual.CustomScoreboard;
import dev.clarity.nvg.ChatHud;
import dev.clarity.nvg.DynamicIslandHud;
import dev.clarity.render.ScoreboardCover;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent.ChatGraphicsAccess;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.multiplayer.chat.GuiMessage.Line;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.scores.Objective;

public final class ChatBridge {
    private ChatBridge() {}

    public static Component onAdd(Component component, List<GuiMessage> list, List list1) {
        try {
            return CustomChat.onAdd(component, list, list1);
        } catch (Throwable throwable) {
            return component;
        }
    }

    public static void afterAdd(List<GuiMessage> list) {
        try {
            CustomChat.afterAdd(list);
        } catch (Throwable throwable) {
        }
    }

    public static int historyLimit(int i) {
        try {
            return CustomChat.historyLimit(i);
        } catch (Throwable throwable) {
            return i;
        }
    }

    public static ChatGraphicsAccess decorate(ChatGraphicsAccess chatGraphicsAccess) {
        try {
            return CustomChat.decorate(chatGraphicsAccess);
        } catch (Throwable throwable) {
            return chatGraphicsAccess;
        }
    }

    public static boolean hideVanillaChat() {
        try {
            return ChatHud.active();
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static void lineStart(Object object, float f) {
        try {
            CustomChat.currentLine = (Line) object;
            CustomChat.currentAlpha = f;
        } catch (Throwable throwable) {
        }
    }

    public static void lineEnd() {
        try {
            CustomChat.currentLine = null;
        } catch (Throwable throwable) {
        }
    }

    public static boolean islandClicked(MouseButtonEvent mouseButtonEvent) {
        try {
            return mouseButtonEvent.button() == 1 && DynamicIslandHud.mouseClicked();
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static Style clickedStyle(MouseButtonEvent mouseButtonEvent) {
        try {
            return mouseButtonEvent.button() == 1 && ChatHud.active() ? ChatHud.hovered() : null;
        } catch (Throwable throwable) {
            return null;
        }
    }

    public static boolean interceptInput(String string, boolean bl) {
        try {
            return DirectMessages.intercept(string, bl) || GlobalChat.intercept(string, bl);
        } catch (Throwable throwable) {
            return false;
        }
    }

    public static boolean customScoreboard(Object object, Object object1) {
        boolean bl = false;

        try {
            bl = CustomScoreboard.render(object, (Objective) object1);
        } catch (Throwable throwable1) {
        }

        if (!bl) {
            return false;
        }

        try {
            if (ScoreboardCover.letVanillaDraw()
                    && ScoreboardCover.beforeVanilla((Objective) object1)) {
                return false;
            }
        } catch (Throwable throwable) {
        }

        return true;
    }

    public static void scoreboardAfterVanilla(Object object) {
        try {
            ScoreboardCover.afterVanilla((GuiGraphicsExtractor) object);
        } catch (Throwable throwable) {
        }
    }

    public static Component friendTabList(Component component, PlayerInfo playerInfo) {
        try {
            if (FriendManager.enabled() && FriendManager.bool("Tab List")) {
                String string = playerInfo.getProfile().name();
                Friend friend = FriendManager.get(playerInfo.getProfile().id().toString(), string);
                if (friend == null) {
                    return component;
                }

                Object object = component == null ? Component.literal(string) : component;
                return Friends.decorate((Component) object, friend, string);
            } else {
                return component;
            }
        } catch (Throwable throwable) {
            return component;
        }
    }

    public static String nameProtectText(String string, Object object) {
        try {
            return NameProtect.maybeReplace(string, object);
        } catch (Throwable throwable) {
            return string;
        }
    }
}
