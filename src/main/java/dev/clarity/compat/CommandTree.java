package dev.clarity.compat;

import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.CommandDispatcher;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.commands.CommandBox;

public final class CommandTree {
    private CommandTree() {}

    public static Collection<CommandNode> children(ClientPacketListener clientPacketListener) {
        try {
            Field field = CommandBox.class.getDeclaredField("dispatcher");
            field.setAccessible(true);
            return ((CommandDispatcher) field.get(clientPacketListener.commandSuggestions()))
                    .getRoot()
                    .getChildren();
        } catch (Throwable throwable) {
            return List.of();
        }
    }
}
