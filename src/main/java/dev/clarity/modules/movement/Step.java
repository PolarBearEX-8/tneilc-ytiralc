package dev.clarity.modules.movement;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;

public class Step extends ModuleBase {
    public static Step INSTANCE;
    private static final Identifier MODIFIER_ID =
            Identifier.fromNamespaceAndPath("clarity", "step_height");
    private static final float VANILLA_BASE = 0.6F;

    public Step() {
        super("Step", "Movement");
        INSTANCE = this;
    }

    @Override
    public void onEnable() {
        this.apply();
    }

    @Override
    public void onTick() {
        this.apply();
    }

    @Override
    public void onDisable() {
        this.remove();
    }

    private void apply() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            AttributeInstance attributeInstance =
                    minecraft.player.getAttribute(Attributes.STEP_HEIGHT);
            if (attributeInstance != null) {
                float f = (Float) this.getSetting("Step Height", 1.0F);
                f = Math.max(0.6F, Math.min(3.0F, f));
                attributeInstance.removeModifier(MODIFIER_ID);
                attributeInstance.addPermanentModifier(
                        new AttributeModifier(MODIFIER_ID, f - 0.6F, Operation.ADD_VALUE));
            }
        }
    }

    private void remove() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            AttributeInstance attributeInstance =
                    minecraft.player.getAttribute(Attributes.STEP_HEIGHT);
            if (attributeInstance != null) {
                attributeInstance.removeModifier(MODIFIER_ID);
            }
        }
    }
}
