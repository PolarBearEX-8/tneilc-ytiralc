package dev.clarity.modules.combat;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import dev.clarity.EventStartAttack;
import dev.clarity.PerAttackEvents;
import dev.clarity.PerMovementEvents;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.combat.combohelpers.ComboHelper;
import dev.clarity.modules.combat.combohelpers.ComboMode;
import dev.clarity.modules.combat.combohelpers.STap;
import dev.clarity.modules.combat.combohelpers.WTap;
import dev.clarity.modules.movement.MoveFix;

public class SprintReset extends ModuleBase {
    private static final String W_TAP = "W-Tap";
    private static final String S_TAP = "S-Tap";
    private final Map<String, ComboMode> modes = new LinkedHashMap<>();

    public SprintReset() {
        super("Sprint Reset", "Combat");
        ComboHelper.instance = this;
        this.modes.put("W-Tap", new WTap());
        this.modes.put("S-Tap", new STap());
        PerAttackEvents.register(this::onAttack);
        PerMovementEvents.register(this::onMovement);
    }

    @Override
    public void onEnable() {
        this.modes.values().forEach(ComboMode::onEnable);
    }

    @Override
    public void onDisable() {
        this.modes.values().forEach(ComboMode::onDisable);
    }

    private void onAttack(EventStartAttack eventStartAttack) {
        if (this.isEnabled()) {
            ComboMode comboMode = this.getCurrentMode();
            if (comboMode != null) {
                comboMode.onAttack(eventStartAttack);
            }
        }
    }

    private void onMovement(MoveFix.EventMovementInput eventMovementInput) {
        if (this.isEnabled()) {
            ComboMode comboMode = this.getCurrentMode();
            if (comboMode != null) {
                comboMode.onMovement(eventMovementInput);
            }
        }
    }

    private ComboMode getCurrentMode() {
        String string = (String) this.getSetting("Mode", "W-Tap");
        return (ComboMode) this.modes.get(string);
    }

    @Override
    public Object getSetting(String string, Object object) {
        return super.getSetting(string, object);
    }
}
