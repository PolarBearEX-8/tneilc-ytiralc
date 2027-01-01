package dev.clarity.modules.visual;

import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import dev.clarity.modules.ModuleBase;
import dev.clarity.render.EnvProbe;
import dev.clarity.render.armor.ArmorCollector;
import dev.clarity.render.armor.ArmorFx;
import dev.clarity.render.armor.ArmourViewCollector;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public class ArmorShaders extends ModuleBase {
    public static ArmorShaders INSTANCE;
    private static final Map<Object, WeakReference<Entity>> STATES = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile Object selfState;

    public ArmorShaders() {
        super("Armor Shaders", "Visual");
        INSTANCE = this;
    }

    public static void noteState(Entity entity, Object object) {
        if (INSTANCE != null
                && INSTANCE.isEnabled()
                && object != null
                && entity instanceof Player) {
            if (entity == Minecraft.getInstance().player) {
                selfState = object;
            }

            STATES.put(object, new WeakReference<>(entity));
        }
    }

    public static float armourOpacity() {
        ArmorShaders armorShaders = INSTANCE;
        return armorShaders != null && armorShaders.isEnabled()
                ? Math.max(0.0F, Math.min(1.0F, (Float) armorShaders.getSetting("Armour Opacity", 1.0F)))
                : 1.0F;
    }

    public static boolean hidesArmour() {
        return armourOpacity() <= 0.005F;
    }

    public static SubmitNodeCollector wrap(Object object, SubmitNodeCollector submitNodeCollector) {
        ArmorShaders armorShaders = INSTANCE;
        if (armorShaders != null && armorShaders.isEnabled() && object != null) {
            float f = armourOpacity();
            if (object == selfState && f > 0.005F && f < 0.995F) {
                submitNodeCollector = ArmourViewCollector.wrap(submitNodeCollector, f);
            }

            WeakReference weakReference = STATES.get(object);
            Entity entity = weakReference == null ? null : (Entity) weakReference.get();
            if (!(entity instanceof Player)) {
                return submitNodeCollector;
            }

            boolean bl = entity == Minecraft.getInstance().player;
            if (bl
                    ? (Boolean) armorShaders.getSetting("Self", true)
                    : (Boolean) armorShaders.getSetting("Others", false)) {
                int i = ArmorFx.material((String) armorShaders.getSetting("Material", "Glass"));
                if (i < 0) {
                    return submitNodeCollector;
                }

                if (i == 5) {
                    EnvProbe.touch();
                }

                int j =
                        armorShaders.getSetting("Natural Colors", true)
                                ? ArmorFx.NATURAL[i]
                                : ThemeColors.resolveRgb(
                                                armorShaders.getSetting("Color", "#BFE6FF"),
                                                12576511,
                                                false)
                                        & 16777215;
                int k =
                        Math.round(
                                Math.max(
                                                0.1F,
                                                Math.min(
                                                        1.0F,
                                                        (Float)
                                                                armorShaders.getSetting(
                                                                        "Opacity", 1.0F)))
                                        * 255.0F);
                return ArmorCollector.wrap(submitNodeCollector, i, Math.max(1, k) << 24 | j);
            } else {
                return submitNodeCollector;
            }
        } else {
            return submitNodeCollector;
        }
    }
}
