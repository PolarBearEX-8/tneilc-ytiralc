package dev.clarity.modules.combat;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.ModuleRegistry;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

public class Reach extends ModuleBase {
    public Reach() {
        super("Reach", "Combat");
    }

    public static float getBlockReach() {
        Reach reach = (Reach) ModuleRegistry.get("Reach");
        return reach != null && reach.isEnabled() ? (Float) reach.getSetting("Block Reach", 4.5F) : -1.0F;
    }

    public static float getEntityReach() {
        Reach reach = (Reach) ModuleRegistry.get("Reach");
        return reach != null && reach.isEnabled()
                ? (Float) reach.getSetting("Entity Reach", 3.0F)
                : -1.0F;
    }

    public static double vanillaBlockReach(Player player) {
        try {
            return player.getAttributeValue(Attributes.BLOCK_INTERACTION_RANGE);
        } catch (Throwable throwable) {
            return 4.5;
        }
    }

    public static double vanillaEntityReach(Player player) {
        try {
            return player.getAttributeValue(Attributes.ENTITY_INTERACTION_RANGE);
        } catch (Throwable throwable) {
            return 3.0;
        }
    }
}
