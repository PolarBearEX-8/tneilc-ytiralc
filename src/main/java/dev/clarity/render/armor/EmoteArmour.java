package dev.clarity.render.armor;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import dev.clarity.modules.visual.Emotes;
import dev.clarity.render.ChamsCollector;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public final class EmoteArmour implements InvocationHandler {
    private static final int MAX = 24;
    private static final RenderType[] TYPE = new RenderType[24];
    private static final TextureAtlasSprite[] SPRITE = new TextureAtlasSprite[24];
    private static final int[] SLOT = new int[24];
    private static final int[] TINT = new int[24];
    private static final ItemStack[] WORN = new ItemStack[4];
    private static final EquipmentSlot[] SLOTS =
            new EquipmentSlot[] {
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
            };
    private static int count;
    private final Object delegate;
    private static Method empty;
    private static boolean looked;
    private static final Map<RenderType, Boolean> ARMOUR = new ConcurrentHashMap<>();

    private EmoteArmour(Object object) {
        this.delegate = object;
    }

    public static SubmitNodeCollector wrap(Object object, SubmitNodeCollector submitNodeCollector) {
        if (submitNodeCollector != null
                && object instanceof HumanoidRenderState humanoidRenderState
                && Emotes.isBodyState(object)) {
            count = 0;
            WORN[0] = humanoidRenderState.headEquipment.copy();
            WORN[1] = humanoidRenderState.chestEquipment.copy();
            WORN[2] = humanoidRenderState.legsEquipment.copy();
            WORN[3] = humanoidRenderState.feetEquipment.copy();

            try {
                return (SubmitNodeCollector)
                        Proxy.newProxyInstance(
                                SubmitNodeCollector.class.getClassLoader(),
                                new Class[] {SubmitNodeCollector.class},
                                new EmoteArmour(submitNodeCollector));
            } catch (Throwable throwable) {
                return submitNodeCollector;
            }
        } else {
            return submitNodeCollector;
        }
    }

    public static int count() {
        if (count == 0) {
            return 0;
        }

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return 0;
        }

        for (int i = 0; i < 4; i++) {
            if (!ItemStack.matches(WORN[i], minecraft.player.getItemBySlot(SLOTS[i]))) {
                count = 0;
                return 0;
            }
        }

        return count;
    }

    public static RenderType type(int i) {
        return TYPE[i];
    }

    public static TextureAtlasSprite sprite(int i) {
        return SPRITE[i];
    }

    public static int slot(int i) {
        return SLOT[i];
    }

    public static int tint(int i) {
        return TINT[i];
    }

    @Override
    public Object invoke(Object object2, Method method, Object[] objects) throws Throwable {
        if (objects != null && method.getReturnType() == void.class) {
            HumanoidModel humanoidModel = null;
            int i = -1;

            for (int j = 0; j < objects.length; j++) {
                if (objects[j] instanceof HumanoidModel humanoidModel1) {
                    humanoidModel = humanoidModel1;
                } else if (objects[j] instanceof RenderType renderType
                        && i < 0
                        && armour(renderType)) {
                    i = j;
                }
            }

            if (humanoidModel != null && i >= 0) {
                int k = slot(humanoidModel);
                if (k >= 0) {
                    if (count < 24) {
                        TYPE[count] = (RenderType) objects[i];
                        SLOT[count] = k;
                        TINT[count] =
                                i + 3 < objects.length && objects[i + 3] instanceof Integer integer
                                        ? integer
                                        : -1;
                        TextureAtlasSprite textureAtlasSprite1 = null;

                        for (Object object : objects) {
                            if (object instanceof TextureAtlasSprite textureAtlasSprite) {
                                textureAtlasSprite1 = textureAtlasSprite;
                            }
                        }

                        SPRITE[count] = textureAtlasSprite1;
                        count++;
                    }

                    return null;
                }
            }
        }

        Object object1;
        try {
            object1 = method.invoke(this.delegate, objects);
        } catch (InvocationTargetException invocationTargetException) {
            throw invocationTargetException.getCause() != null
                    ? invocationTargetException.getCause()
                    : invocationTargetException;
        }

        var class_ = method.getReturnType();
        if (object1 != null
                && class_.isInterface()
                && "order".equals(method.getName())
                && !Proxy.isProxyClass(object1.getClass())) {
            try {
                return Proxy.newProxyInstance(
                        class_.getClassLoader(), new Class[] {class_}, new EmoteArmour(object1));
            } catch (Throwable throwable) {
            }
        }

        return object1;
    }

    private static int slot(HumanoidModel humanoidModel) {
        boolean bl = shown(humanoidModel.head);
        boolean bl1 = shown(humanoidModel.body);
        boolean bl2 = shown(humanoidModel.rightArm) || shown(humanoidModel.leftArm);
        boolean bl3 = shown(humanoidModel.rightLeg) || shown(humanoidModel.leftLeg);
        if (bl && !bl1) {
            return 0;
        } else if (bl2) {
            return 1;
        } else if (bl1 && bl3) {
            return 2;
        } else {
            return bl3 ? 3 : -1;
        }
    }

    private static boolean shown(ModelPart modelPart) {
        if (modelPart != null && modelPart.visible) {
            if (!looked) {
                looked = true;

                try {
                    empty = ModelPart.class.getMethod("isEmpty");
                } catch (Throwable throwable1) {
                }
            }

            if (empty == null) {
                return true;
            }

            try {
                return !(Boolean) empty.invoke(modelPart);
            } catch (Throwable throwable) {
                return true;
            }
        } else {
            return false;
        }
    }

    private static boolean armour(RenderType renderType) {
        Boolean boolean_ = (Boolean) ARMOUR.get(renderType);
        if (boolean_ != null) {
            return boolean_;
        }

        String string = ChamsCollector.renderTypeNameOf(renderType).toLowerCase(Locale.ROOT);
        boolean bl =
                string.contains("armor")
                        || string.contains("armour")
                        || string.contains("trim")
                        || string.contains("glint")
                        || ArmorFx.isOwn(renderType)
                        || ArmorFx.isTranslucentCopy(renderType);
        ARMOUR.put(renderType, bl);
        return bl;
    }
}
