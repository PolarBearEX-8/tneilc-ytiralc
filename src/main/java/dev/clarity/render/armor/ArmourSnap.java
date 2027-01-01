package dev.clarity.render.armor;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import dev.clarity.modules.visual.KillEffect;
import dev.clarity.render.ChamsCollector;
import dev.clarity.render.GLCompat;
import dev.clarity.render.PipelineCopy;
import dev.clarity.render.RawFramebufferUtil;
import dev.clarity.render.RawGlStateCapture;
import dev.clarity.render.compat.GlStateManager;
import dev.clarity.render.worldfx.GoreSim;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL33;

public final class ArmourSnap implements InvocationHandler {
    public static final int SIZE = 128;
    public static final int[][] SLOT_ORIGIN = new int[][] {{64, 0}, {64, 32}, {0, 64}, {64, 64}};
    private static final ArmourSnap.Piece[] PIECES =
            new ArmourSnap.Piece[] {
                new ArmourSnap.Piece(0, 0, 1.0F, 0, 0, 8, 8, 8, false),
                new ArmourSnap.Piece(1, 2, 0.5F, 16, 16, 8, 12, 4, false),
                new ArmourSnap.Piece(4, 2, 0.5F, 0, 16, 4, 12, 4, false),
                new ArmourSnap.Piece(5, 2, 0.5F, 0, 16, 4, 12, 4, true),
                new ArmourSnap.Piece(4, 3, 1.0F, 0, 16, 4, 12, 4, false),
                new ArmourSnap.Piece(5, 3, 1.0F, 0, 16, 4, 12, 4, true),
                new ArmourSnap.Piece(1, 1, 1.0F, 16, 16, 8, 12, 4, false),
                new ArmourSnap.Piece(2, 1, 1.0F, 40, 16, 4, 12, 4, false),
                new ArmourSnap.Piece(3, 1, 1.0F, 40, 16, 4, 12, 4, true)
            };
    private static final Map<Integer, ArmourSnap.Snap> SNAPS = new ConcurrentHashMap<>();
    private static final Map<Object, Integer> IDS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<RenderType, Identifier> TEX = new ConcurrentHashMap<>();
    private static final Map<RenderType, Integer> KIND = new ConcurrentHashMap<>();
    private final Object delegate;
    private final ArmourSnap.Snap into;
    private static Method empty;
    private static boolean looked;
    private static int prog = 0;
    private static int vao;
    private static int vbo;
    private static int sampler;
    private static int uTint;
    private static boolean failed;
    private static final FloatBuffer QUAD = BufferUtils.createFloatBuffer(24);

    private ArmourSnap(Object object, ArmourSnap.Snap snap) {
        this.delegate = object;
        this.into = snap;
    }

    public static ArmourSnap.Piece[] pieces() {
        return PIECES;
    }

    public static void note(Entity entity, Object object) {
        if (entity instanceof Player && object != null && wanted()) {
            IDS.put(object, entity.getId());
        }
    }

    private static boolean wanted() {
        KillEffect killEffect = KillEffect.INSTANCE;
        return killEffect != null && killEffect.isEnabled();
    }

    public static SubmitNodeCollector wrap(Object object, SubmitNodeCollector submitNodeCollector) {
        if (submitNodeCollector != null
                && object instanceof HumanoidRenderState humanoidRenderState
                && wanted()) {
            Integer integer = (Integer) IDS.get(object);
            if (integer != null && !(humanoidRenderState.deathTime > 0.0F)) {
                ItemStack[] itemStacks =
                        new ItemStack[] {
                            humanoidRenderState.headEquipment,
                            humanoidRenderState.chestEquipment,
                            humanoidRenderState.legsEquipment,
                            humanoidRenderState.feetEquipment
                        };
                long l = System.nanoTime();
                ArmourSnap.Snap snap = (ArmourSnap.Snap) SNAPS.get(integer);
                if (snap != null && l - snap.at < 1500000000L && same(snap.worn, itemStacks)) {
                    return submitNodeCollector;
                }

                ItemStack[] itemStacks1 = new ItemStack[4];
                boolean bl = false;

                for (int i = 0; i < 4; i++) {
                    itemStacks1[i] = itemStacks[i] == null ? ItemStack.EMPTY : itemStacks[i].copy();
                    bl |= !itemStacks1[i].isEmpty();
                }

                ArmourSnap.Snap snap1 = new ArmourSnap.Snap(itemStacks1, l);
                SNAPS.put(integer, snap1);
                if (SNAPS.size() > 128) {
                    SNAPS.entrySet()
                            .removeIf(
                                    entry ->
                                            l - ((ArmourSnap.Snap) entry.getValue()).at
                                                    > 60000000000L);
                }

                if (!bl) {
                    return submitNodeCollector;
                }

                try {
                    return (SubmitNodeCollector)
                            Proxy.newProxyInstance(
                                    SubmitNodeCollector.class.getClassLoader(),
                                    new Class[] {SubmitNodeCollector.class},
                                    new ArmourSnap(submitNodeCollector, snap1));
                } catch (Throwable throwable) {
                    return submitNodeCollector;
                }
            } else {
                return submitNodeCollector;
            }
        } else {
            return submitNodeCollector;
        }
    }

    private static boolean same(ItemStack[] itemStacks, ItemStack[] itemStacks1) {
        for (int i = 0; i < 4; i++) {
            ItemStack itemStack = itemStacks[i];
            ItemStack itemStack1 = itemStacks1[i] == null ? ItemStack.EMPTY : itemStacks1[i];
            if (!ItemStack.matches(itemStack, itemStack1)) {
                return false;
            }
        }

        return true;
    }

    @Override
    public Object invoke(Object object1, Method method, Object[] objects) throws Throwable {
        if (objects != null && method.getReturnType() == void.class) {
            try {
                this.record(objects);
            } catch (Throwable throwable) {
            }
        }

        Object object;
        try {
            object = method.invoke(this.delegate, objects);
        } catch (InvocationTargetException invocationTargetException) {
            throw invocationTargetException.getCause() != null
                    ? invocationTargetException.getCause()
                    : invocationTargetException;
        }

        var class_ = method.getReturnType();
        if (object != null
                && class_.isInterface()
                && "order".equals(method.getName())
                && !Proxy.isProxyClass(object.getClass())) {
            try {
                return Proxy.newProxyInstance(
                        class_.getClassLoader(),
                        new Class[] {class_},
                        new ArmourSnap(object, this.into));
            } catch (Throwable throwable1) {
            }
        }

        return object;
    }

    private void record(Object[] objects) {
        HumanoidModel humanoidModel = null;
        int i = -1;

        for (int j = 0; j < objects.length; j++) {
            if (objects[j] instanceof HumanoidModel humanoidModel1) {
                humanoidModel = humanoidModel1;
            } else if (objects[j] instanceof RenderType renderType
                    && i < 0
                    && kind(renderType) > 0) {
                i = j;
            }
        }

        if (humanoidModel != null && i >= 0) {
            int k = slot(humanoidModel);
            if (k >= 0) {
                RenderType renderType1 = (RenderType) objects[i];
                if (kind(renderType1) == 2) {
                    this.into.glint[k] = true;
                } else {
                    int l =
                            i + 3 < objects.length && objects[i + 3] instanceof Integer integer
                                    ? integer
                                    : -1;
                    if (l >>> 24 == 0) {
                        l |= -16777216;
                    }

                    TextureAtlasSprite textureAtlasSprite1 = null;

                    for (Object object : objects) {
                        if (object instanceof TextureAtlasSprite textureAtlasSprite) {
                            textureAtlasSprite1 = textureAtlasSprite;
                        }
                    }

                    if (this.into.layers.size() < 16) {
                        if (textureAtlasSprite1 != null) {
                            this.into.layers.add(
                                    new ArmourSnap.Layer(
                                            k,
                                            textureAtlasSprite1.atlasLocation(),
                                            l,
                                            textureAtlasSprite1.getU0(),
                                            textureAtlasSprite1.getV0(),
                                            textureAtlasSprite1.getU1(),
                                            textureAtlasSprite1.getV1()));
                        } else {
                            Identifier identifier = textureOf(renderType1);
                            if (identifier != null) {
                                this.into.layers.add(
                                        new ArmourSnap.Layer(
                                                k, identifier, l, 0.0F, 0.0F, 1.0F, 1.0F));
                            }
                        }
                    }
                }
            }
        }
    }

    private static int kind(RenderType renderType) {
        Integer integer = (Integer) KIND.get(renderType);
        if (integer != null) {
            return integer;
        }

        String string = ChamsCollector.renderTypeNameOf(renderType).toLowerCase(Locale.ROOT);
        int i =
                string.contains("glint")
                        ? 2
                        : (!string.contains("armor")
                                        && !string.contains("armour")
                                        && !string.contains("trim")
                                ? 0
                                : 1);
        KIND.put(renderType, i);
        return i;
    }

    private static Identifier textureOf(RenderType renderType) {
        Identifier identifier = (Identifier) TEX.get(renderType);
        if (identifier != null) {
            return identifier;
        }

        Identifier identifier1 = null;

        try {
            Field field = PipelineCopy.fieldOfType(renderType.getClass(), RenderSetup.class);
            Object object = field.get(renderType);

            for (Class class_ = object.getClass();
                    class_ != null && class_ != Object.class && identifier1 == null;
                    class_ = class_.getSuperclass()) {
                for (Field field1 : class_.getDeclaredFields()) {
                    if (!Modifier.isStatic(field1.getModifiers())
                            && Map.class.isAssignableFrom(field1.getType())) {
                        field1.setAccessible(true);
                        Map map = (Map) field1.get(object);
                        if (map != null) {
                            identifier1 = idIn(map.get("Sampler0"));
                            if (identifier1 == null) {
                                for (Object object1 : map.values()) {
                                    if ((identifier1 = idIn(object1)) != null) {
                                        break;
                                    }
                                }
                            }

                            if (identifier1 != null) {
                                break;
                            }
                        }
                    }
                }
            }
        } catch (Throwable throwable) {
        }

        if (identifier1 != null) {
            TEX.put(renderType, identifier1);
        }

        return identifier1;
    }

    private static Identifier idIn(Object object) throws IllegalAccessException {
        if (object == null) {
            return null;
        } else if (object instanceof Identifier identifier1) {
            return identifier1;
        } else if (object instanceof Optional optional) {
            return idIn(optional.orElse(null));
        } else {
            for (Class class_ = object.getClass();
                    class_ != null && class_ != Object.class;
                    class_ = class_.getSuperclass()) {
                for (Field field : class_.getDeclaredFields()) {
                    if (!Modifier.isStatic(field.getModifiers())
                            && field.getType() == Identifier.class) {
                        field.setAccessible(true);
                        if (field.get(object) instanceof Identifier identifier) {
                            return identifier;
                        }
                    }
                }
            }

            return null;
        }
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

    public static ArmourSnap.Atlas atlas(int i, int j) {
        ArmourSnap.Snap snap = (ArmourSnap.Snap) SNAPS.get(i);
        if (snap != null && !snap.layers.isEmpty() && j > 0) {
            try {
                return build(snap, j);
            } catch (Throwable throwable) {
                return null;
            }
        } else {
            return null;
        }
    }

    private static ArmourSnap.Atlas build(ArmourSnap.Snap snap, int i) {
        if (!failed && (prog != 0 || program())) {
            int j = GL11.glGenTextures();
            ArmourSnap.Atlas atlas = new ArmourSnap.Atlas(j);

            try (RawGlStateCapture rawGlStateCapture = RawGlStateCapture.capture()) {
                GlStateManager._activeTexture(33984);
                GL11.glBindTexture(3553, j);
                GL11.glTexImage2D(3553, 0, 32856, 128, 128, 0, 6408, 5121, (ByteBuffer) null);
                GL11.glTexParameteri(3553, 10241, 9728);
                GL11.glTexParameteri(3553, 10240, 9728);
                GL11.glTexParameteri(3553, 10242, 33071);
                GL11.glTexParameteri(3553, 10243, 33071);
                GL11.glTexParameteri(3553, 33085, 0);
                int k = GL30.glGenFramebuffers();
                GL30.glBindFramebuffer(36160, k);
                GL30.glFramebufferTexture2D(36160, 36064, 3553, j, 0);
                GL11.glDrawBuffer(36064);
                GL11.glViewport(0, 0, 128, 128);
                GL11.glDisable(3089);
                GL11.glDisable(2929);
                GL11.glDisable(2884);
                GL11.glColorMask(true, true, true, true);
                GL11.glClearColor(0.0F, 0.0F, 0.0F, 0.0F);
                GL11.glClear(16384);
                GL20.glUseProgram(prog);
                GL30.glBindVertexArray(vao);
                GL15.glBindBuffer(34962, vbo);
                int l = GL11.glGetInteger(35097);
                GL33.glBindSampler(0, sampler);
                GL11.glDisable(3042);
                quad(i, 0.0F, 0.0F, 64.0F, 64.0F, 0.0F, 0.0F, 1.0F, 1.0F, -1);
                GL11.glEnable(3042);
                GL14.glBlendFuncSeparate(770, 771, 1, 771);

                for (ArmourSnap.Layer layer : snap.layers) {
                    int m = glId(layer.texture());
                    if (m > 0) {
                        int[] n = SLOT_ORIGIN[layer.slot()];
                        quad(
                                m,
                                n[0],
                                n[1],
                                64.0F,
                                32.0F,
                                layer.u0(),
                                layer.v0(),
                                layer.u1(),
                                layer.v1(),
                                layer.tint());
                        atlas.has[layer.slot()] = true;
                    }
                }

                for (int o = 0; o < 4; o++) {
                    atlas.glint[o] = snap.glint[o] && atlas.has[o];
                }

                GL33.glBindSampler(0, l);
                GL30.glDeleteFramebuffers(k);
            }

            if (!atlas.any()) {
                atlas.close();
                return null;
            } else {
                return atlas;
            }
        } else {
            return null;
        }
    }

    private static void quad(
            int i, float f, float g, float h, float j, float k, float l, float m, float n, int o) {
        float p = f / 64.0F - 1.0F;
        float q = g / 64.0F - 1.0F;
        float r = (f + h) / 64.0F - 1.0F;
        float s = (g + j) / 64.0F - 1.0F;
        QUAD.clear();
        QUAD.put(p).put(q).put(k).put(l);
        QUAD.put(r).put(q).put(m).put(l);
        QUAD.put(r).put(s).put(m).put(n);
        QUAD.put(p).put(q).put(k).put(l);
        QUAD.put(r).put(s).put(m).put(n);
        QUAD.put(p).put(s).put(k).put(n);
        QUAD.flip();
        GL15.glBufferData(34962, QUAD, 35040);
        GL11.glBindTexture(3553, i);
        GL20.glUniform4f(
                uTint,
                (o >> 16 & 0xFF) / 255.0F,
                (o >> 8 & 0xFF) / 255.0F,
                (o & 0xFF) / 255.0F,
                (o >>> 24 & 0xFF) / 255.0F);
        GL11.glDrawArrays(4, 0, 6);
    }

    private static int glId(Identifier identifier) {
        try {
            TextureHandle textureHandle =
                    Minecraft.getInstance().getTextureManager().getTexture(identifier);
            return textureHandle == null
                    ? 0
                    : RawFramebufferUtil.getGlId(textureHandle.textureView().texture());
        } catch (Throwable throwable) {
            return 0;
        }
    }

    private static boolean program() {
        int i = shader(35633, "#version 330 core\nlayout(location = 0) in vec2 Position;\nlayout(location = 1) in vec2 UV;\nout vec2 vUv;\nvoid main() { vUv = UV; gl_Position = vec4(Position, 0.0, 1.0); }\n");
        int j = shader(35632, "#version 330 core\nin vec2 vUv;\nuniform sampler2D uTex;\nuniform vec4 uTint;\nout vec4 outColor;\nvoid main() {\n    vec4 c = texture(uTex, vUv);\n    outColor = vec4(c.rgb * uTint.rgb, c.a * uTint.a);\n}\n");
        if (i != 0 && j != 0) {
            int k = GL20.glCreateProgram();
            GL20.glAttachShader(k, i);
            GL20.glAttachShader(k, j);
            GL20.glLinkProgram(k);
            GL20.glDeleteShader(i);
            GL20.glDeleteShader(j);
            if (GL20.glGetProgrami(k, 35714) == 0) {
                GL20.glDeleteProgram(k);
                failed = true;
                return false;
            } else {
                uTint = GL20.glGetUniformLocation(k, "uTint");
                int l = GL11.glGetInteger(35725);
                GL20.glUseProgram(k);
                GL20.glUniform1i(GL20.glGetUniformLocation(k, "uTex"), 0);
                GL20.glUseProgram(l);
                int m = GL11.glGetInteger(34229);
                int n = GL11.glGetInteger(34964);
                vao = GL30.glGenVertexArrays();
                vbo = GL15.glGenBuffers();
                GL30.glBindVertexArray(vao);
                GL15.glBindBuffer(34962, vbo);
                GL20.glEnableVertexAttribArray(0);
                GL20.glVertexAttribPointer(0, 2, 5126, false, 16, 0L);
                GL20.glEnableVertexAttribArray(1);
                GL20.glVertexAttribPointer(1, 2, 5126, false, 16, 8L);
                GL30.glBindVertexArray(m);
                GL15.glBindBuffer(34962, n);
                sampler = GL33.glGenSamplers();
                GL33.glSamplerParameteri(sampler, 10241, 9728);
                GL33.glSamplerParameteri(sampler, 10240, 9728);
                GL33.glSamplerParameteri(sampler, 10242, 33071);
                GL33.glSamplerParameteri(sampler, 10243, 33071);
                prog = k;
                return true;
            }
        } else {
            failed = true;
            return false;
        }
    }

    private static int shader(int i, String string) {
        int j = GL20.glCreateShader(i);
        GLCompat.shaderSource(j, string);
        GL20.glCompileShader(j);
        if (GL20.glGetShaderi(j, 35713) == 0) {
            GL20.glDeleteShader(j);
            return 0;
        } else {
            return j;
        }
    }

    public static void faceMap(
            int i,
            float f,
            float g,
            int j,
            int k,
            int l,
            int m,
            int n,
            boolean bl,
            float[] h,
            float[] o) {
        GoreSim.facePoint(i, f, g, j, k, l, m, n, h, o);
        if (bl) {
            int p = i == 2 ? 3 : (i == 3 ? 2 : i);
            GoreSim.facePoint(p, 1.0F - f, g, j, k, l, m, n, new float[3], o);
        }
    }

    public static final class Atlas {
        public final int texture;
        public final boolean[] has = new boolean[4];
        public final boolean[] glint = new boolean[4];
        private boolean closed;

        Atlas(int i) {
            this.texture = i;
        }

        public boolean any() {
            return this.has[0] || this.has[1] || this.has[2] || this.has[3];
        }

        public void close() {
            if (!this.closed) {
                this.closed = true;

                try {
                    GL11.glDeleteTextures(this.texture);
                } catch (Throwable throwable) {
                }
            }
        }
    }

    public record Layer(
            int slot, Identifier texture, int tint, float u0, float v0, float u1, float v1) {}

    public record Piece(
            int part,
            int slot,
            float inflate,
            int u,
            int v,
            int dx,
            int dy,
            int dz,
            boolean mirror) {}

    public static final class Snap {
        final List<ArmourSnap.Layer> layers = new ArrayList<>();
        final boolean[] glint = new boolean[4];
        final ItemStack[] worn;
        final long at;

        Snap(ItemStack[] itemStacks, long l) {
            this.worn = itemStacks;
            this.at = l;
        }
    }
}
