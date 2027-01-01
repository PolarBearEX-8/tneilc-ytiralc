package dev.clarity.util;

import net.minecraft.client.multiplayer.chat.GuiMessage;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.vertex.PoseStack;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFutureListener;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import dev.clarity.mixin.AbstractContainerScreenInvoker;
import dev.clarity.mixin.ChatComponentAccessor;
import dev.clarity.mixin.ItemLayerRenderStateAccessor;
import dev.clarity.mixin.ItemStackRenderStateInvoker;
import dev.clarity.mixin.KeyMappingAccessor;
import dev.clarity.mixin.LevelRendererOutlineAccessor;
import dev.clarity.mixin.LivingEntityRendererScaleInvoker;
import dev.clarity.mixin.LocalPlayerRotationAccessor;
import dev.clarity.mixin.LocalPlayerSprintAccessor;
import dev.clarity.mixin.MultiPlayerGameModeAccessor;
import dev.clarity.mixin.PoseStackAccessor;
import dev.clarity.mixin.world.CreativeSlotWrapperAccessor;
import dev.clarity.modules.combat.FakeLag;
import dev.clarity.modules.visual.FlagTrace;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState.LayerRenderState;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.core.BlockPos;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class AccessorCompat {
    private static final ConcurrentHashMap<String, Field> FIELDS = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<String, Method> METHODS = new ConcurrentHashMap<>();
    private static final Field MISSING_F = missingField();
    private static final Method MISSING_M = missingMethod();
    private static final ConcurrentHashMap<Class<?>, Field> WAYPOINT_DATA = new ConcurrentHashMap<>();
    private static volatile Field waypointMap;

    private AccessorCompat() {}

    private static Field missingField() {
        try {
            return AccessorCompat.class.getDeclaredField("FIELDS");
        } catch (Throwable throwable) {
            return null;
        }
    }

    private static Method missingMethod() {
        try {
            return Object.class.getDeclaredMethod("hashCode");
        } catch (Throwable throwable) {
            return null;
        }
    }

    private static Field field(Class class_, String string) {
        ConcurrentHashMap<String, Field> concurrentHashMap = FIELDS;
        String string3 = class_.getName();
        String string2 = String.valueOf(string);
        String string1 = String.valueOf(string3);
        Field field =
                concurrentHashMap.computeIfAbsent(
                        string1 + "#" + string2,
                        string5 -> {
                            for (Class class_x = class_;
                                    class_x != null;
                                    class_x = class_x.getSuperclass()) {
                                try {
                                    Field field1 = class_x.getDeclaredField(string);
                                    field1.setAccessible(true);
                                    return field1;
                                } catch (Throwable throwable) {
                                }
                            }

                            return MISSING_F;
                        });
        return field == MISSING_F ? null : field;
    }

    private static Method method(Class class_, String string) {
        ConcurrentHashMap<String, Method> concurrentHashMap = METHODS;
        String string3 = class_.getName();
        String string2 = String.valueOf(string);
        String string1 = String.valueOf(string3);
        Method method =
                concurrentHashMap.computeIfAbsent(
                        string1 + "#" + string2,
                        string5 -> {
                            for (Class class_x = class_;
                                    class_x != null;
                                    class_x = class_x.getSuperclass()) {
                                try {
                                    for (Method method1 : class_x.getDeclaredMethods()) {
                                        if (method1.getName().equals(string)
                                                && method1.getParameterCount() == 0) {
                                            method1.setAccessible(true);
                                            return method1;
                                        }
                                    }
                                } catch (Throwable throwable) {
                                }
                            }

                            return MISSING_M;
                        });
        return method == MISSING_M ? null : method;
    }

    private static int getInt(Object object, String string, int i) {
        try {
            Field field = field(object.getClass(), string);
            return field == null ? i : field.getInt(object);
        } catch (Throwable throwable) {
            return i;
        }
    }

    private static void setInt(Object object, String string, int i) {
        try {
            Field field = field(object.getClass(), string);
            if (field != null) {
                field.setInt(object, i);
            }
        } catch (Throwable throwable) {
        }
    }

    public static RenderTarget entityOutlineTarget(LevelRenderer levelRenderer) {
        if (levelRenderer instanceof LevelRendererOutlineAccessor levelRendererOutlineAccessor) {
            return levelRendererOutlineAccessor.clarity$entityOutlineTarget();
        } else {
            try {
                Field field = field(LevelRenderer.class, "entityOutlineTarget");
                return field == null ? null : (RenderTarget) field.get(levelRenderer);
            } catch (Throwable throwable) {
                return null;
            }
        }
    }

    public static int getClickCount(KeyMapping keyMapping) {
        return keyMapping instanceof KeyMappingAccessor keyMappingAccessor
                ? keyMappingAccessor.getClickCount()
                : getInt(keyMapping, "clickCount", 0);
    }

    public static void setClickCount(KeyMapping keyMapping, int i) {
        if (keyMapping instanceof KeyMappingAccessor keyMappingAccessor) {
            keyMappingAccessor.setClickCount(i);
        } else {
            setInt(keyMapping, "clickCount", i);
        }
    }

    public static void addClick(KeyMapping keyMapping) {
        if (FlagTrace.on) {
            FlagTrace.clicked(keyMapping, FlagTrace.CALLER.getCallerClass());
        }

        setClickCount(keyMapping, getClickCount(keyMapping) + 1);
    }

    public static Key getBoundKey(KeyMapping keyMapping) {
        if (keyMapping instanceof KeyMappingAccessor keyMappingAccessor) {
            return keyMappingAccessor.getBoundKey();
        } else {
            try {
                Field field = field(keyMapping.getClass(), "key");
                return field == null ? null : (Key) field.get(keyMapping);
            } catch (Throwable throwable) {
                return null;
            }
        }
    }

    public static void setDestroyDelay(MultiPlayerGameMode multiPlayerGameMode, int i) {
        if (multiPlayerGameMode
                instanceof MultiPlayerGameModeAccessor multiPlayerGameModeAccessor) {
            multiPlayerGameModeAccessor.setDestroyDelay(i);
        } else {
            setInt(multiPlayerGameMode, "destroyDelay", i);
        }
    }

    public static float getDestroyProgress(MultiPlayerGameMode multiPlayerGameMode) {
        if (multiPlayerGameMode
                instanceof MultiPlayerGameModeAccessor multiPlayerGameModeAccessor) {
            return multiPlayerGameModeAccessor.getDestroyProgress();
        } else {
            try {
                Field field = field(multiPlayerGameMode.getClass(), "destroyProgress");
                return field == null ? 0.0F : field.getFloat(multiPlayerGameMode);
            } catch (Throwable throwable) {
                return 0.0F;
            }
        }
    }

    public static void setDestroyProgress(MultiPlayerGameMode multiPlayerGameMode, float f) {
        if (multiPlayerGameMode
                instanceof MultiPlayerGameModeAccessor multiPlayerGameModeAccessor) {
            multiPlayerGameModeAccessor.setDestroyProgress(f);
        } else {
            try {
                Field field = field(multiPlayerGameMode.getClass(), "destroyProgress");
                if (field != null) {
                    field.setFloat(multiPlayerGameMode, f);
                }
            } catch (Throwable throwable) {
            }
        }
    }

    public static ItemStack getDestroyingItem(MultiPlayerGameMode multiPlayerGameMode) {
        if (multiPlayerGameMode
                instanceof MultiPlayerGameModeAccessor multiPlayerGameModeAccessor) {
            return multiPlayerGameModeAccessor.getDestroyingItem();
        } else {
            try {
                Field field = field(multiPlayerGameMode.getClass(), "destroyingItem");
                return field == null ? ItemStack.EMPTY : (ItemStack) field.get(multiPlayerGameMode);
            } catch (Throwable throwable) {
                return ItemStack.EMPTY;
            }
        }
    }

    public static void setDestroyingItem(
            MultiPlayerGameMode multiPlayerGameMode, ItemStack itemStack) {
        if (multiPlayerGameMode
                instanceof MultiPlayerGameModeAccessor multiPlayerGameModeAccessor) {
            multiPlayerGameModeAccessor.setDestroyingItem(itemStack);
        } else {
            try {
                Field field = field(multiPlayerGameMode.getClass(), "destroyingItem");
                if (field != null) {
                    field.set(multiPlayerGameMode, itemStack);
                }
            } catch (Throwable throwable) {
            }
        }
    }

    public static BlockPos getDestroyBlockPos(MultiPlayerGameMode multiPlayerGameMode) {
        if (multiPlayerGameMode
                instanceof MultiPlayerGameModeAccessor multiPlayerGameModeAccessor) {
            return multiPlayerGameModeAccessor.getDestroyBlockPos();
        } else {
            try {
                Field field = field(multiPlayerGameMode.getClass(), "destroyBlockPos");
                return field == null ? null : (BlockPos) field.get(multiPlayerGameMode);
            } catch (Throwable throwable) {
                return null;
            }
        }
    }

    public static void ensureHasSentCarriedItem(MultiPlayerGameMode multiPlayerGameMode) {
        if (multiPlayerGameMode
                instanceof MultiPlayerGameModeAccessor multiPlayerGameModeAccessor) {
            multiPlayerGameModeAccessor.clarity$ensureHasSentCarriedItem();
        } else {
            try {
                Method method = method(multiPlayerGameMode.getClass(), "ensureHasSentCarriedItem");
                if (method != null) {
                    method.invoke(multiPlayerGameMode);
                }
            } catch (Throwable throwable) {
            }
        }
    }

    public static int carriedIndex(MultiPlayerGameMode multiPlayerGameMode) {
        return multiPlayerGameMode
                        instanceof MultiPlayerGameModeAccessor multiPlayerGameModeAccessor
                ? multiPlayerGameModeAccessor.clarity$carriedIndex()
                : getInt(multiPlayerGameMode, "carriedIndex", 0);
    }

    public static void setCarriedIndex(MultiPlayerGameMode multiPlayerGameMode, int i) {
        if (multiPlayerGameMode
                instanceof MultiPlayerGameModeAccessor multiPlayerGameModeAccessor) {
            multiPlayerGameModeAccessor.clarity$carriedIndex(i);
        } else {
            setInt(multiPlayerGameMode, "carriedIndex", i);
        }
    }

    private static Method declared(Class<?> owner, String string, Class<?>... parameters) {
        ConcurrentHashMap<String, Method> concurrentHashMap = METHODS;
        String string4 = owner.getName();
        String string3 = String.valueOf(Arrays.toString(parameters));
        String string2 = String.valueOf(string);
        String string1 = String.valueOf(string4);
        Method method =
                concurrentHashMap.computeIfAbsent(
                        string1 + "#" + string2 + string3,
                        string6 -> {
                            for (Class<?> class_x = owner;
                                    class_x != null;
                                    class_x = class_x.getSuperclass()) {
                                try {
                                    Method method1 = class_x.getDeclaredMethod(string, parameters);
                                    method1.setAccessible(true);
                                    return method1;
                                } catch (Throwable throwable) {
                                }
                            }

                            return MISSING_M;
                        });
        return method == MISSING_M ? null : method;
    }

    private static List<SlotGroup> slotGroups(AbstractContainerScreen abstractContainerScreen) {
        if (abstractContainerScreen
                instanceof AbstractContainerScreenInvoker abstractContainerScreenInvoker) {
            return abstractContainerScreenInvoker.clarity$slotGroups();
        } else {
            try {
                Field field = field(AbstractContainerScreen.class, "slotGroups");
                return field == null ? List.of() : (List) field.get(abstractContainerScreen);
            } catch (Throwable throwable) {
                return List.of();
            }
        }
    }

    private static SlotWidget slotWidget(
            AbstractContainerScreen abstractContainerScreen, Predicate<SlotWidget> predicate) {
        for (SlotGroup slotGroup : slotGroups(abstractContainerScreen)) {
            for (SlotWidget slotWidget : slotGroup.children()) {
                if (predicate.test(slotWidget)) {
                    return slotWidget;
                }
            }
        }

        return null;
    }

    public static Slot slotAt(AbstractContainerScreen abstractContainerScreen, double d, double e) {
        SlotWidget slotWidget =
                slotWidget(abstractContainerScreen, slotWidget1 -> slotWidget1.isMouseOver(d, e));
        return slotWidget == null ? null : slotWidget.slot();
    }

    public static void slotClicked(
            AbstractContainerScreen abstractContainerScreen,
            Slot slot,
            int i,
            int j,
            ContainerInput containerInput) {
        SlotWidget slotWidget =
                slotWidget(abstractContainerScreen, slotWidget1 -> slotWidget1.slot() == slot);
        if (abstractContainerScreen
                instanceof AbstractContainerScreenInvoker abstractContainerScreenInvoker) {
            abstractContainerScreenInvoker.clarity$slotClicked(slotWidget, i, j, containerInput);
        } else {
            try {
                Method method =
                        declared(
                                AbstractContainerScreen.class,
                                "slotClicked",
                                SlotWidget.class,
                                int.class,
                                int.class,
                                ContainerInput.class);
                if (method != null) {
                    method.invoke(abstractContainerScreen, slotWidget, i, j, containerInput);
                }
            } catch (Throwable throwable) {
            }
        }
    }

    public static float yRotLast(LocalPlayer localPlayer) {
        if (localPlayer instanceof LocalPlayerRotationAccessor localPlayerRotationAccessor) {
            return localPlayerRotationAccessor.cl$getYRotLast();
        } else {
            try {
                Field field = field(localPlayer.getClass(), "yRotLast");
                return field == null ? localPlayer.getYRot() : field.getFloat(localPlayer);
            } catch (Throwable throwable) {
                return localPlayer.getYRot();
            }
        }
    }

    public static void rotLast(LocalPlayer localPlayer, float f, float g) {
        if (localPlayer instanceof LocalPlayerRotationAccessor localPlayerRotationAccessor) {
            localPlayerRotationAccessor.cl$setYRotLast(f);
            localPlayerRotationAccessor.cl$setXRotLast(g);
        } else {
            try {
                field(localPlayer.getClass(), "yRotLast").setFloat(localPlayer, f);
                field(localPlayer.getClass(), "xRotLast").setFloat(localPlayer, g);
            } catch (Throwable throwable) {
            }
        }
    }

    public static float xRotLast(LocalPlayer localPlayer) {
        if (localPlayer instanceof LocalPlayerRotationAccessor localPlayerRotationAccessor) {
            return localPlayerRotationAccessor.cl$getXRotLast();
        } else {
            try {
                Field field = field(localPlayer.getClass(), "xRotLast");
                return field == null ? localPlayer.getXRot() : field.getFloat(localPlayer);
            } catch (Throwable throwable) {
                return localPlayer.getXRot();
            }
        }
    }

    public static Channel channel(Connection connection) {
        if (connection instanceof FakeLag.Line line) {
            return line.cl$channel();
        } else {
            try {
                Field field = field(Connection.class, "channel");
                return field == null ? null : (Channel) field.get(connection);
            } catch (Throwable throwable) {
                return null;
            }
        }
    }

    public static void doSendPacket(
            Connection connection,
            Packet packet,
            ChannelFutureListener channelFutureListener,
            boolean bl)
            throws Exception {
        if (connection instanceof FakeLag.Line line) {
            line.cl$write(packet, channelFutureListener, bl);
        } else {
            Method method =
                    declared(
                            Connection.class,
                            "doSendPacket",
                            Packet.class,
                            ChannelFutureListener.class,
                            boolean.class);
            if (method == null) {
                throw new NoSuchMethodException("doSendPacket");
            }

            method.invoke(connection, packet, channelFutureListener, bl);
        }
    }

    public static Slot hoveredSlot(AbstractContainerScreen abstractContainerScreen) {
        Minecraft minecraft = Minecraft.getInstance();
        return slotAt(
                abstractContainerScreen,
                minecraft.mouseHandler.getScaledXPos(minecraft.getWindow()),
                minecraft.mouseHandler.getScaledYPos(minecraft.getWindow()));
    }

    public static Slot focusedSlot(AbstractContainerScreen abstractContainerScreen) {
        if (!Minecraft.getInstance().getLastInputType().isKeyboard()) {
            return null;
        }

        ComponentPath componentPath = abstractContainerScreen.getCurrentFocusPath();
        return componentPath != null
                        && componentPath.leafComponent() instanceof SlotWidget slotWidget
                ? slotWidget.slot()
                : null;
    }

    public static int leftPos(AbstractContainerScreen abstractContainerScreen) {
        return abstractContainerScreen
                        instanceof AbstractContainerScreenInvoker abstractContainerScreenInvoker
                ? abstractContainerScreenInvoker.clarity$leftPos()
                : getInt(AbstractContainerScreen.class, abstractContainerScreen, "leftPos");
    }

    public static int topPos(AbstractContainerScreen abstractContainerScreen) {
        return abstractContainerScreen
                        instanceof AbstractContainerScreenInvoker abstractContainerScreenInvoker
                ? abstractContainerScreenInvoker.clarity$topPos()
                : getInt(AbstractContainerScreen.class, abstractContainerScreen, "topPos");
    }

    private static int getInt(Class class_, Object object, String string) {
        try {
            Field field = field(class_, string);
            return field == null ? 0 : field.getInt(object);
        } catch (Throwable throwable) {
            return 0;
        }
    }

    public static Slot wrappedSlot(Slot slot) {
        if (slot instanceof CreativeSlotWrapperAccessor creativeSlotWrapperAccessor) {
            return creativeSlotWrapperAccessor.clarity$target();
        } else {
            if (slot.getClass() == Slot.class) {
                return slot;
            }

            try {
                Field field = field(slot.getClass(), "target");
                return field != null && field.get(slot) instanceof Slot slot1 ? slot1 : slot;
            } catch (Throwable throwable) {
                return slot;
            }
        }
    }

    public static void scale(
            LivingEntityRenderer livingEntityRenderer,
            LivingEntityRenderState livingEntityRenderState,
            PoseStack poseStack) {
        if (livingEntityRenderer
                instanceof LivingEntityRendererScaleInvoker livingEntityRendererScaleInvoker) {
            livingEntityRendererScaleInvoker.clarity$scale(livingEntityRenderState, poseStack);
        } else {
            try {
                Method method =
                        declared(
                                LivingEntityRenderer.class,
                                "scale",
                                LivingEntityRenderState.class,
                                PoseStack.class);
                if (method != null) {
                    method.invoke(livingEntityRenderer, livingEntityRenderState, poseStack);
                }
            } catch (Throwable throwable) {
            }
        }
    }

    public static boolean wasSprinting(LocalPlayer localPlayer) {
        if (localPlayer instanceof LocalPlayerSprintAccessor localPlayerSprintAccessor) {
            return localPlayerSprintAccessor.getWasSprinting();
        } else {
            try {
                Field field = field(localPlayer.getClass(), "wasSprinting");
                return field == null ? localPlayer.isSprinting() : field.getBoolean(localPlayer);
            } catch (Throwable throwable) {
                return localPlayer.isSprinting();
            }
        }
    }

    public static void setWasSprinting(LocalPlayer localPlayer, boolean bl) {
        if (localPlayer instanceof LocalPlayerSprintAccessor localPlayerSprintAccessor) {
            localPlayerSprintAccessor.setWasSprinting(bl);
        } else {
            try {
                Field field = field(localPlayer.getClass(), "wasSprinting");
                if (field != null) {
                    field.setBoolean(localPlayer, bl);
                }
            } catch (Throwable throwable) {
            }
        }
    }

    public static void setLastSentInput(LocalPlayer localPlayer, Input input) {
        if (localPlayer instanceof LocalPlayerSprintAccessor localPlayerSprintAccessor) {
            localPlayerSprintAccessor.cl$setLastSentInput(input);
        } else {
            try {
                Field field = field(localPlayer.getClass(), "lastSentInput");
                if (field != null) {
                    field.set(localPlayer, input);
                }
            } catch (Throwable throwable) {
            }
        }
    }

    public static List<PoseStack.Pose> poses(PoseStack poseStack) {
        if (poseStack instanceof PoseStackAccessor poseStackAccessor) {
            return poseStackAccessor.clarity$poses();
        } else {
            try {
                Field field = field(PoseStack.class, "poses");
                return field == null ? List.of() : (List) field.get(poseStack);
            } catch (Throwable throwable) {
                return List.of();
            }
        }
    }

    public static int lastIndex(PoseStack poseStack) {
        return poseStack instanceof PoseStackAccessor poseStackAccessor
                ? poseStackAccessor.clarity$lastIndex()
                : getInt(poseStack, "lastIndex", 0);
    }

    public static List<GuiMessage> chatMessages(ChatComponent chatComponent) {
        if (chatComponent instanceof ChatComponentAccessor chatComponentAccessor) {
            return chatComponentAccessor.clarity$allMessages();
        } else {
            try {
                Field field = field(ChatComponent.class, "allMessages");
                return field == null ? List.of() : (List) field.get(chatComponent);
            } catch (Throwable throwable) {
                return List.of();
            }
        }
    }

    public static int chatScroll(ChatComponent chatComponent) {
        return chatComponent instanceof ChatComponentAccessor chatComponentAccessor
                ? chatComponentAccessor.clarity$scroll()
                : getInt(chatComponent, "chatScrollbarPos", 0);
    }

    public static Object creativeSelectedTab() {
        try {
            var class_ = Class.forName("net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen");
            Field field = field(class_, "selectedTab");
            return field == null ? null : field.get(null);
        } catch (Throwable throwable) {
            return null;
        }
    }

    public static Map waypoints(Object object) {
        try {
            Field field = waypointMap;
            if (field == null) {
                field = field(object.getClass(), "waypoints");
                waypointMap = field;
            }

            return (field == null ? null : field.get(object)) instanceof Map map ? map : null;
        } catch (Throwable throwable) {
            return null;
        }
    }

    public static Object waypointData(Object object) {
        try {
            Field field =
                    WAYPOINT_DATA.computeIfAbsent(
                            object.getClass(),
                            class_ -> {
                                for (String string : new String[] {"angle", "chunkPos", "vector"}) {
                                    try {
                                        Field field1 = class_.getDeclaredField(string);
                                        field1.setAccessible(true);
                                        return field1;
                                    } catch (Throwable throwable1) {
                                    }
                                }

                                return MISSING_F;
                            });
            return field == MISSING_F ? null : field.get(object);
        } catch (Throwable throwable) {
            return null;
        }
    }

    public static LayerRenderState firstLayer(ItemStackRenderState itemStackRenderState) {
        if (itemStackRenderState
                instanceof ItemStackRenderStateInvoker itemStackRenderStateInvoker) {
            return itemStackRenderStateInvoker.clarity$firstLayer();
        } else {
            try {
                Method method = method(itemStackRenderState.getClass(), "firstLayer");
                return method == null
                        ? null
                        : (LayerRenderState) method.invoke(itemStackRenderState);
            } catch (Throwable throwable) {
                return null;
            }
        }
    }

    public static ItemTransform itemTransform(Object object) {
        if (object == null) {
            return null;
        } else if (object instanceof ItemLayerRenderStateAccessor itemLayerRenderStateAccessor) {
            return itemLayerRenderStateAccessor.clarity$itemTransform();
        } else {
            try {
                Field field = field(object.getClass(), "itemTransform");
                return field == null ? null : (ItemTransform) field.get(object);
            } catch (Throwable throwable) {
                return null;
            }
        }
    }
}
