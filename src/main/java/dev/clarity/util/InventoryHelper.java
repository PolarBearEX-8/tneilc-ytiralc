package dev.clarity.util;

import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import dev.clarity.mixin.InventoryAccessor;
import net.minecraft.world.entity.player.Inventory;

public final class InventoryHelper {
    private static Field selectedField = null;
    private static boolean reflectionFailed = false;

    private InventoryHelper() {}

    public static int getSelected(Inventory inventory) {
        return inventory instanceof InventoryAccessor inventoryAccessor
                ? inventoryAccessor.getSelected()
                : getSelectedReflection(inventory);
    }

    public static void setSelected(Inventory inventory, int i) {
        if (inventory instanceof InventoryAccessor inventoryAccessor) {
            inventoryAccessor.setSelected(i);
        } else {
            setSelectedReflection(inventory, i);
        }
    }

    private static Field resolveField(Inventory inventory) {
        if (selectedField != null) {
            return selectedField;
        }

        if (reflectionFailed) {
            return null;
        }

        String[] strings = new String[] {"selected", "f_35978_", "field_7545"};

        for (String string : strings) {
            try {
                Field field = Inventory.class.getDeclaredField(string);
                field.setAccessible(true);
                selectedField = field;
                return field;
            } catch (NoSuchFieldException noSuchFieldException) {
            }
        }

        for (Field field1 : Inventory.class.getDeclaredFields()) {
            if (field1.getType() == int.class) {
                field1.setAccessible(true);

                try {
                    int i = (Integer) field1.get(inventory);
                    if (i >= 0 && i <= 8) {
                        selectedField = field1;
                        return field1;
                    }
                } catch (IllegalAccessException illegalAccessException) {
                }
            }
        }

        reflectionFailed = true;
        return null;
    }

    private static int getSelectedReflection(Inventory inventory) {
        Field field = resolveField(inventory);
        if (field == null) {
            return 0;
        }

        try {
            return (Integer) field.get(inventory);
        } catch (IllegalAccessException illegalAccessException) {
            return 0;
        }
    }

    private static void setSelectedReflection(Inventory inventory, int i) {
        Field field = resolveField(inventory);
        if (field != null) {
            try {
                field.set(inventory, i);
            } catch (IllegalAccessException illegalAccessException) {
            }
        }
    }
}
