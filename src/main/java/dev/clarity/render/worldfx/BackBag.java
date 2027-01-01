package dev.clarity.render.worldfx;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.WeakHashMap;
import dev.clarity.modules.visual.cosmetics.Attach;
import dev.clarity.render.PoseCapture;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class BackBag {
    private static final long FORGET = 1000000000L;
    private static final long START = System.nanoTime();
    private static final double H = 0.008333333333333333;
    private static final double ARMOUR = 0.044;
    private static final double BACK = 0.023;
    private static final double SKIN = 0.0165;
    private static final BackBag.Kind SLING =
            new BackBag.Kind(ClothStrips.SLING_TAIL, 0.0565, -0.13, 0.3, 0.34, 1.0);
    private static final BackBag.Kind BACKPACK =
            new BackBag.Kind(ClothStrips.PACK_TAILS, 0.0, -0.07, 0.075, 0.2, 0.34);
    private static final Map<Player, BackBag.Worn> WORN = new WeakHashMap<>();

    private BackBag() {}

    public static void draw(
            int i,
            Player player,
            Attach.Frame frame,
            float f,
            float g,
            float[] h,
            float[] j,
            float k,
            boolean bl,
            boolean bl1) {
        int l = HeadWrap.logo();
        if (l != 0) {
            BackBag.Worn worn = (BackBag.Worn) WORN.get(player);
            if (worn == null || worn.style != i) {
                WORN.put(player, worn = new BackBag.Worn(i));
            }

            long m = System.nanoTime();
            if (m - worn.last > 1000000000L) {
                worn.at = null;
                worn.tail.reset();
            }

            double d =
                    Minecraft.getInstance().isPaused()
                            ? 0.0
                            : Math.min((m - worn.last) / 1.0E9, 0.1);
            worn.last = m;
            ItemStack itemStack = player.getItemBySlot(EquipmentSlot.CHEST);
            double e = itemStack.isEmpty() ? 0.0 : 0.044;
            if (bl) {
                swing(
                        worn,
                        frame,
                        d,
                        player.walkAnimation.position(f),
                        Math.min(1.0, player.walkAnimation.speed(f)));
            } else {
                worn.roll =
                        worn.lift =
                                worn.bob =
                                        worn.pull =
                                                worn.rollV =
                                                        worn.liftV = worn.bobV = worn.pullV = 0.0;
            }

            worn.body.posed = PoseCapture.body(player, worn.body.boxes);
            worn.body.backPad = e + 0.022;
            worn.body.ground = player.onGround() ? player.getY() : Double.NEGATIVE_INFINITY;
            worn.tail.step(
                    bag(worn, frame, e, g),
                    g,
                    worn.body,
                    null,
                    bl ? d : 0.0,
                    (m - START) / 1.0E9 + worn.phase);
            Vec3 vec3 = ClarityRenderUtils.getCameraPos();
            boolean bl2 =
                    (vec3.x - frame.ox) * frame.fx
                                    + (vec3.y - frame.oy) * frame.fy
                                    + (vec3.z - frame.oz) * frame.fz
                            > 0.0;
            boolean bl3 = bl2 || !bl1;
            if (bl3) {
                HeadWrap.cloth(vec3, h, h, k, bl1, false, worn.tail);
            }

            float[] n = (float[]) SdfCosmetic.backBox(i).clone();

            for (int o = 3; o < 6; o++) {
                n[o] += (float) e;
            }

            CosmeticRender.sdf(
                    "sdfcos",
                    SdfCosmetic.backVariant(i),
                    n,
                    frame,
                    g,
                    h,
                    j,
                    new float[] {(float) e, 0.0F, 0.0F, 0.0F},
                    new float[] {
                        (float) worn.roll,
                        (float) worn.lift,
                        (float) worn.bob,
                        (float) (worn.pull - worn.roll)
                    },
                    l,
                    k,
                    bl1);
            if (!bl3) {
                HeadWrap.cloth(vec3, h, h, k, true, false, worn.tail);
            }
        }
    }

    private static Attach.Frame bag(BackBag.Worn worn, Attach.Frame frame, double d, double e) {
        double f = Math.cos(worn.roll);
        double g = Math.sin(worn.roll);
        double h = Math.cos(worn.lift);
        double i = Math.sin(worn.lift);
        Attach.Frame frame1 =
                frame.shifted(
                        worn.kind.pivotX * e,
                        (worn.kind.pivotY + worn.bob) * e,
                        (0.006499999999999999 - d) * e);
        double[] j = turn(frame, f, g * h, g * i);
        double[] k = turn(frame, -g, f * h, f * i);
        double[] l = turn(frame, 0.0, -i, h);
        return new Attach.Frame(
                frame1.ox, frame1.oy, frame1.oz, j[0], j[1], j[2], k[0], k[1], k[2], l[0], l[1],
                l[2]);
    }

    private static double[] turn(Attach.Frame frame, double d, double e, double f) {
        return new double[] {
            frame.rx * d + frame.ux * e + frame.fx * f,
            frame.ry * d + frame.uy * e + frame.fy * f,
            frame.rz * d + frame.uz * e + frame.fz * f
        };
    }

    private static void swing(BackBag.Worn worn, Attach.Frame frame, double d, double e, double f) {
        Attach.Frame frame1 = worn.at;
        worn.at = frame;
        if (!(d <= 0.0)) {
            double g = frame1 == null ? 99.0 : frame.ox - frame1.ox;
            double h = frame1 == null ? 0.0 : frame.oy - frame1.oy;
            double i = frame1 == null ? 0.0 : frame.oz - frame1.oz;
            if (g * g + h * h + i * i > 9.0) {
                worn.vx = worn.vy = worn.vz = 0.0;
            } else {
                double j = 1.0 - Math.exp(-d * 14.0);
                double k = (g / d - worn.vx) * j;
                double l = (h / d - worn.vy) * j;
                double m = (i / d - worn.vz) * j;
                worn.vx += k;
                worn.vy += l;
                worn.vz += m;
                k = clamp(k / d, 40.0);
                l = clamp(l / d, 40.0);
                m = clamp(m / d, 40.0);
                double n = k * frame.rx + l * frame.ry + m * frame.rz;
                double o = k * frame.ux + l * frame.uy + m * frame.uz;
                double p = k * frame.fx + l * frame.fy + m * frame.fz;
                double q =
                        clamp(
                                (frame.fx * frame1.rx + frame.fy * frame1.ry + frame.fz * frame1.rz)
                                        / d,
                                10.0);
                double r =
                        Math.max(0.0, worn.vx * frame.fx + worn.vy * frame.fy + worn.vz * frame.fz);
                double s =
                        Math.min(
                                20.0,
                                Math.max(
                                        0.0,
                                        -(worn.vx * frame.ux
                                                + worn.vy * frame.uy
                                                + worn.vz * frame.uz)));
                double t = worn.kind.loose;
                double u = e * 0.6662;
                double v = 0.06 * t * f * Math.sin(u);
                double w = 0.007 * f * Math.abs(Math.cos(u));
                int x = Math.max(1, (int) Math.ceil(d / 0.008333333333333333));
                double y = d / x;

                for (int z = 0; z < x; z++) {
                    worn.rollV =
                            worn.rollV
                                    + (-85.0 * (worn.roll - v)
                                                    - 7.0 * worn.rollV
                                                    - (n * 1.0 + q * 2.2) * t)
                                            * y;
                    worn.roll = clamp(worn.roll + worn.rollV * y, worn.kind.rollMax);
                    worn.liftV =
                            worn.liftV
                                    + (-120.0 * worn.lift
                                                    - 8.0 * worn.liftV
                                                    + p * 1.2
                                                    + r * 0.9
                                                    + s * 1.6
                                                    + Math.abs(worn.rollV) * 2.0)
                                            * y;
                    worn.lift = clamp(worn.lift + worn.liftV * y, worn.kind.liftMax);
                    if (worn.lift < 0.0) {
                        worn.lift = 0.0;
                        worn.liftV *= -0.25;
                    }

                    worn.bobV =
                            worn.bobV + (-260.0 * (worn.bob - w) - 11.0 * worn.bobV - o * 0.4) * y;
                    worn.bob = clamp(worn.bob + worn.bobV * y, 0.026);
                    worn.pullV =
                            worn.pullV
                                    + (-150.0 * worn.pull
                                                    - 4.5 * worn.pullV
                                                    - n * 5.0
                                                    - q * 6.0
                                                    - worn.rollV * 3.0)
                                            * y;
                    worn.pull = clamp(worn.pull + worn.pullV * y, 0.95);
                }
            }
        }
    }

    private static double clamp(double d, double e) {
        return d < -e ? -e : Math.min(d, e);
    }

    private record Kind(
            ClothStrips.Cut cut,
            double pivotX,
            double pivotY,
            double rollMax,
            double liftMax,
            double loose) {}

    private static final class Worn {
        final int style;
        final BackBag.Kind kind;
        final ClothStrips tail;
        final ClothStrips.Body body = new ClothStrips.Body();
        final double phase = Math.random() * 100.0;
        Attach.Frame at;
        double vx;
        double vy;
        double vz;
        double roll;
        double rollV;
        double lift;
        double liftV;
        double bob;
        double bobV;
        double pull;
        double pullV;
        long last;

        Worn(int i) {
            this.style = i;
            this.kind = i == 2 ? BackBag.BACKPACK : BackBag.SLING;
            this.tail = new ClothStrips(this.kind.cut);
        }
    }
}
