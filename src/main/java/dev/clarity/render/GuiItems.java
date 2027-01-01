package dev.clarity.render;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import dev.clarity.Clarity;
import dev.clarity.clickgui.NvgCanvas;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.DefaultedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class GuiItems {
    private static MethodHandle itemMh;
    private static MethodHandle scissorOn;
    private static MethodHandle scissorOff;
    private static boolean searched;
    private static final Map<String, ItemStack> STACKS = new HashMap<>();

    private GuiItems() {}

    public static boolean available() {
        search();
        return itemMh != null;
    }

    private static void search() {
        if (!searched) {
            searched = true;
            Method method = null;
            Method method1 = null;
            Method method2 = null;

            for (Method method3 : GuiGraphicsExtractor.class.getMethods()) {
                if (!Modifier.isStatic(method3.getModifiers())
                        && method3.getReturnType() == void.class) {
                    Class[] class_ = method3.getParameterTypes();
                    if (class_.length == 5
                            && class_[0] == LivingEntity.class
                            && class_[1] == ItemStack.class
                            && class_[2] == int.class
                            && class_[3] == int.class
                            && class_[4] == int.class
                            && (method == null
                                    || method3.getName()
                                            .toLowerCase(Locale.ROOT)
                                            .contains("item"))) {
                        method = method3;
                    }

                    String string = method3.getName().toLowerCase(Locale.ROOT);
                    if (string.contains("scissor")) {
                        if (string.contains("enable")
                                && class_.length == 4
                                && class_[0] == int.class
                                && class_[1] == int.class
                                && class_[2] == int.class
                                && class_[3] == int.class) {
                            method1 = method3;
                        }

                        if (string.contains("disable") && class_.length == 0) {
                            method2 = method3;
                        }
                    }
                }
            }

            try {
                if (method != null) {
                    itemMh = MethodHandles.publicLookup().unreflect(method);
                }

                if (method1 != null && method2 != null) {
                    scissorOn = MethodHandles.publicLookup().unreflect(method1);
                    scissorOff = MethodHandles.publicLookup().unreflect(method2);
                }
            } catch (Throwable throwable) {
            }

            if (itemMh == null) {
                Clarity.LOGGER.warn("[Clarity] No GUI item renderer found; item icons fall back");
            }
        }
    }

    public static void draw(
            GuiGraphicsExtractor guiGraphicsExtractor,
            LivingEntity livingEntity,
            ItemStack itemStack,
            int i,
            int j,
            int k) {
        try {
            itemMh.invoke(
                    (GuiGraphicsExtractor) guiGraphicsExtractor,
                    (LivingEntity) livingEntity,
                    (ItemStack) itemStack,
                    (int) i,
                    (int) j,
                    (int) k);
        } catch (RuntimeException | Error runtimeException) {
            throw runtimeException;
        } catch (Throwable throwable) {
            throw new RuntimeException(throwable);
        }
    }

    public static ItemStack stack(String string) {
        ItemStack itemStack = (ItemStack) STACKS.get(string);
        if (itemStack != null) {
            return itemStack;
        }

        try {
            var defaultedRegistry = BuiltInRegistries.ITEM;
            String string2;
            if (string.indexOf(58) >= 0) {
                string2 = string;
            } else {
                String string1 = String.valueOf(string);
                string2 = "minecraft:" + string1;
            }

            Item item = (Item) defaultedRegistry.getValue(Identifier.parse(string2));
            itemStack = item != null && item != Items.AIR ? new ItemStack(item) : ItemStack.EMPTY;
        } catch (Throwable throwable) {
            itemStack = ItemStack.EMPTY;
        }

        STACKS.put(string, itemStack);
        return itemStack;
    }

    public static boolean has(String string) {
        return available() && !stack(string).isEmpty();
    }

    public static void drawIcons(GuiGraphicsExtractor guiGraphicsExtractor, List<NvgCanvas.Icon> list, float f) {
        float g = f;
        if (!list.isEmpty() && available()) {
            LocalPlayer localPlayer = Minecraft.getInstance().player;
            guiGraphicsExtractor.pose().pushMatrix();
            guiGraphicsExtractor.pose().scale(1.0F / g, 1.0F / g);

            try {
                for (NvgCanvas.Icon icon : (Iterable<NvgCanvas.Icon>) list) {
                    if (!(icon.alpha() < 0.9F)) {
                        float h = icon.x();
                        float i = icon.y();
                        float j = h + icon.size();
                        float k = i + icon.size();
                        if (!(j <= icon.cx0())
                                && !(k <= icon.cy0())
                                && !(h >= icon.cx1())
                                && !(i >= icon.cy1())) {
                            boolean bl =
                                    h < icon.cx0()
                                            || i < icon.cy0()
                                            || j > icon.cx1()
                                            || k > icon.cy1();
                            if (!bl || scissorOn != null) {
                                ItemStack itemStack =
                                        icon.stack() instanceof ItemStack itemStack1
                                                ? itemStack1
                                                : stack(icon.id());
                                if (!itemStack.isEmpty()) {
                                    if (bl) {
                                        scissorOn.invoke(
                                                (GuiGraphicsExtractor) guiGraphicsExtractor,
                                                (int) ((int) Math.floor(icon.cx0())),
                                                (int) ((int) Math.floor(icon.cy0())),
                                                (int) ((int) Math.ceil(icon.cx1())),
                                                (int) ((int) Math.ceil(icon.cy1())));
                                    }

                                    guiGraphicsExtractor.pose().pushMatrix();
                                    guiGraphicsExtractor.pose().translate(h, i);
                                    guiGraphicsExtractor
                                            .pose()
                                            .scale(icon.size() / 16.0F, icon.size() / 16.0F);
                                    draw(guiGraphicsExtractor, localPlayer, itemStack, 0, 0, 0);
                                    guiGraphicsExtractor.pose().popMatrix();
                                    if (bl) {
                                        scissorOff.invoke(
                                                (GuiGraphicsExtractor) guiGraphicsExtractor);
                                    }
                                }
                            }
                        }
                    }
                }
            } catch (Throwable throwable) {
                Clarity.LOGGER.warn("[Clarity] Item icons disabled after an error", throwable);
                itemMh = null;
            } finally {
                guiGraphicsExtractor.pose().popMatrix();
            }
        }
    }
}
