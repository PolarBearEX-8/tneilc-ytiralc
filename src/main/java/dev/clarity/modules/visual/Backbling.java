package dev.clarity.modules.visual;

import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import dev.clarity.WorldRenderEvent;
import dev.clarity.config.ConfigMigrate;
import dev.clarity.modules.ModuleBase;
import dev.clarity.modules.visual.cosmetics.Attach;
import dev.clarity.render.PoseCapture;
import dev.clarity.render.ShaderWarmup;
import dev.clarity.render.worldfx.BackBag;
import dev.clarity.render.worldfx.CosmeticRender;
import dev.clarity.render.worldfx.GoreFx;
import dev.clarity.render.worldfx.SdfCosmetic;
import dev.clarity.util.ThemeColors;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

public class Backbling extends ModuleBase {
    public static Backbling INSTANCE;
    private final WorldRenderEvent.Listener renderListener = this::onWorldRender;
    private boolean listenerRegistered = false;
    private final long startNanos = System.nanoTime();

    public Backbling() {
        super("Backbling", "Visual");
        ConfigMigrate.value("Backbling", "Style", Backbling::current);
        INSTANCE = this;
        if (this.isEnabled()) {
            this.registerListener();
        }
    }

    @Override
    public void onEnable() {
        this.registerListener();
    }

    @Override
    public void onDisable() {
        this.unregisterListener();
    }

    private void registerListener() {
        if (!this.listenerRegistered) {
            this.listenerRegistered = true;
            WorldRenderEvent.register(this.renderListener);
        }
    }

    private void unregisterListener() {
        if (this.listenerRegistered) {
            this.listenerRegistered = false;
            WorldRenderEvent.unregister(this.renderListener);
        }
    }

    static String current(String string) {
        return SdfCosmetic.back(string) >= 0 ? string : SdfCosmetic.BACKS[0];
    }

    private int selected() {
        return SdfCosmetic.back(current((String) this.getSetting("Style", "Twin Katanas")));
    }

    private void onWorldRender(PoseStack poseStack, float f) {
        if (this.isEnabled()) {
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft != null && minecraft.level != null && minecraft.player != null) {
                int i = this.selected();
                boolean bl =
                        SdfCosmetic.bag(i)
                                && minecraft.options.getCameraType().isFirstPerson()
                                && !Freecam.isActive();
                if (!GoreFx.hidesLocalPlayer() && !bl) {
                    this.draw(minecraft.player, i, f);
                }
            }
        }
    }

    private void draw(Player player, int i, float f) {
        boolean bl = (Boolean) this.getSetting("Through Walls", false);
        boolean bl1 = (Boolean) this.getSetting("Animate", true);
        float g = Math.max(0.2F, (Float) this.getSetting("Scale", 1.0F));
        float h = clamp01((Float) this.getSetting("Opacity", 1.0F));
        int j;
        int k;
        if ((Boolean) this.getSetting("Natural Colors", true)) {
            j = SdfCosmetic.BACK_COLORS[i][0];
            k = SdfCosmetic.BACK_COLORS[i][1];
        } else {
            j = ThemeColors.resolveRgb(this.getSetting("Color", ""), -16720641, false) & 16777215;
            k = ThemeColors.resolveRgb(this.getSetting("Second Color", ""), -8769793, true) & 16777215;
        }

        float[] l = CosmeticRender.rgb(j);
        float[] m = CosmeticRender.rgb(k);
        Vec3 vec3 = player.getPosition(f);
        float n = Mth.rotLerp(f, player.yBodyRotO, player.yBodyRot);
        float o = player.xRotO + (player.getXRot() - player.xRotO) * f;
        Attach.Subject subject =
                new Attach.Subject(
                        vec3.x,
                        vec3.y,
                        vec3.z,
                        n,
                        n,
                        o,
                        player.getBbHeight(),
                        player.isCrouching(),
                        player.isSwimming(),
                        player.isFallFlying(),
                        1.0);
        Attach.Frame frame =
                PoseCapture.frame(player, Attach.BACK, subject)
                        .shifted(
                                0.0, ((Float) this.getSetting("Y Offset", 0.0F)).floatValue(), 0.0);
        CosmeticRender.fullbright = (Boolean) this.getSetting("Fullbright", false);
        if (SdfCosmetic.bag(i)) {
            BackBag.draw(i, player, frame, f, g, l, m, h, bl1, bl);
        } else {
            CosmeticRender.sdf(
                    SdfCosmetic.backVariant(i),
                    SdfCosmetic.backBox(i),
                    frame,
                    g,
                    l,
                    m,
                    new float[] {bl1 ? 1.0F : 0.0F, bl1 ? 1.0F : 0.0F, 0.0F, 0.0F},
                    h,
                    bl,
                    (float) (bl1 ? (System.nanoTime() - this.startNanos) / 1.0E9 % 3600.0 : 0.0));
        }

        CosmeticRender.fullbright = false;
    }

    public static boolean wearsBackpack(Player player) {
        Backbling backbling = INSTANCE;
        return backbling != null
                && backbling.isEnabled()
                && backbling.selected() == 2
                && player == Minecraft.getInstance().player;
    }

    public static boolean shouldReplaceElytra() {
        Backbling backbling = INSTANCE;
        return backbling != null
                && backbling.isEnabled()
                && (Boolean) backbling.getSetting("Replace Elytra", false);
    }

    private static float clamp01(float f) {
        return f < 0.0F ? 0.0F : (f > 1.0F ? 1.0F : f);
    }

    @Override
    public void warmup(ShaderWarmup.Plan plan) {
        boolean bl = (Boolean) this.getSetting("Through Walls", false);
        int i = this.selected();
        if (SdfCosmetic.bag(i)) {
            String string = String.valueOf(SdfCosmetic.backVariant(i));
            plan.flush("sdfcos#" + string, bl, true);
            plan.flush("bandana", bl, true);
        } else {
            plan.sdf("sdfcos", SdfCosmetic.backVariant(i), bl);
        }
    }
}
