package dev.clarity.script;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import need.clarity.lib.luau.LuaError;
import dev.clarity.modules.combat.AimAssist;
import dev.clarity.modules.visual.Emotes;
import dev.clarity.modules.visual.Freecam;
import dev.clarity.modules.visual.ServerRotations;
import dev.clarity.modules.visual.cosmetics.Attach;
import dev.clarity.render.PoseCapture;
import dev.clarity.render.light.LightBus;
import dev.clarity.render.sky.SkyShaderRenderer;
import dev.clarity.render.worldfx.GoreFx;
import dev.clarity.render.worldfx.PropMesh;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.nanovg.NVGPaint;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.system.MemoryStack;

final class LibGfx {
    private static final String PARTS = "head, body, back, rightArm, leftArm, rightHand, leftHand, rightLeg, leftLeg or feet";
    private static final String LOOK = "{scale: number?, offset: vector?, pitch: number?, yaw: number?, roll: number?, opacity: number?, color: Color?, glow: number?, fullbright: boolean?, throughWalls: boolean?, shader: Shader?}";
    private static final float[] BODY = new float[90];
    private static final double[] HAND = new double[12];
    private static final float[] R = new float[3];
    private static final float[] U = new float[3];
    private static final float[] F = new float[3];

    private LibGfx() {}

    private static Picture pic(Object object) {
        Picture picture = (Picture) object;
        if (picture.closed) {
            throw new LuaError("That image is from a script that stopped");
        } else {
            return picture;
        }
    }

    private static Model mod(Object object) {
        Model model = (Model) object;
        if (model.closed) {
            throw new LuaError("That model is from a script that stopped");
        } else {
            return model;
        }
    }

    private static Picture picture(Args args) {
        if (args.L.toUserData(args.at) instanceof Picture picture) {
            args.at++;
            return pic(picture);
        } else {
            throw args.bad("an image");
        }
    }

    private static Picture pictureOrNull(Args args) {
        if (!args.more()) {
            args.at++;
            return null;
        } else {
            return picture(args);
        }
    }

    private static Effect effect(Args args, Effect.Kind kind) {
        if (args.L.toUserData(args.at) instanceof Effect effect) {
            if (effect.kind != kind) {
                String string = String.valueOf(kind.name().toLowerCase(Locale.ROOT));
                throw new LuaError("This needs a shader made with shader." + string);
            } else {
                args.at++;
                return effect;
            }
        } else {
            throw args.bad("a shader");
        }
    }

    private static double num(Map<String, Object> map, String string, double d) {
        return map.get(string) instanceof Double double1 && Double.isFinite(double1) ? double1 : d;
    }

    private static boolean flag(Map<String, Object> map, String string, boolean bl) {
        return map.get(string) instanceof Boolean boolean1 ? boolean1 : bl;
    }

    static Integer color(Object object) {
        if (object instanceof Double double_) {
            return (int) ((long) double_.doubleValue());
        } else if (object instanceof String string) {
            Integer integer = Colors.parse(string);
            if (integer == null) {
                String string1 = String.valueOf(string);
                throw new LuaError(string1 + " is not a color");
            } else {
                return integer;
            }
        } else {
            return null;
        }
    }

    static float[] rgb(int i) {
        return new float[] {
            (i >> 16 & 0xFF) / 255.0F, (i >> 8 & 0xFF) / 255.0F, (i & 0xFF) / 255.0F
        };
    }

    private static void ops(long l) {
        if (l > 60000000L) {
            throw new LuaError("That shape is too big or has too many points");
        }
    }

    static float partial() {
        return Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
    }

    static Attach.Subject subject(LivingEntity livingEntity, float f, boolean bl) {
        Pose pose = livingEntity.getPose();
        Vec3 vec3 = Types.smooth(livingEntity);
        float g =
                bl && ServerRotations.shouldApply() && AimAssist.hasSilentRotation()
                        ? ServerRotations.serverPitchLerp(f)
                        : Mth.lerp(f, livingEntity.xRotO, livingEntity.getXRot());
        return new Attach.Subject(
                vec3.x,
                vec3.y,
                vec3.z,
                Mth.rotLerp(f, livingEntity.yBodyRotO, livingEntity.yBodyRot),
                Mth.rotLerp(f, livingEntity.yHeadRotO, livingEntity.yHeadRot),
                g,
                livingEntity.getBbHeight(),
                pose == Pose.CROUCHING,
                pose == Pose.SWIMMING,
                pose == Pose.FALL_FLYING,
                1.0);
    }

    static boolean mount(Entity entity, String string, Matrix4f matrix4f) {
        Minecraft minecraft = Minecraft.getInstance();
        Vec3 vec3 = ClarityRenderUtils.getCameraPos();
        float f = partial();
        boolean bl = entity == minecraft.player;
        if (!string.equals("feet") && entity instanceof LivingEntity livingEntity) {
            switch (string) {
                case "head", "back":
                    boolean bl1 = string.equals("head");
                    float j =
                            PoseCapture.body(entity, BODY)
                                            && BODY[12] > 0.02F
                                            && !Emotes.overrides(entity)
                                    ? BODY[bl1 ? 12 : 27] * 4.0F
                                    : 0.9375F;
                    Attach.Frame frame =
                            PoseCapture.frame(
                                    entity,
                                    bl1 ? Attach.HEAD : Attach.BACK,
                                    subject(livingEntity, f, bl));
                    if (bl1) {
                        frame = frame.shifted(0.0, j / 4.0F, 0.0);
                    }

                    float g = bl1 ? PoseCapture.headScale(entity) * j : j;
                    frame(
                            matrix4f,
                            frame.rx,
                            frame.ry,
                            frame.rz,
                            frame.ux,
                            frame.uy,
                            frame.uz,
                            frame.fx,
                            frame.fy,
                            frame.fz,
                            frame.ox - vec3.x,
                            frame.oy - vec3.y,
                            frame.oz - vec3.z,
                            g);
                    break;
                case "rightHand", "leftHand":
                    if (!PoseCapture.hand(entity, string.equals("rightHand"), HAND)) {
                        return false;
                    }

                    frame(
                            matrix4f,
                            HAND[3],
                            HAND[4],
                            HAND[5],
                            HAND[6],
                            HAND[7],
                            HAND[8],
                            HAND[9],
                            HAND[10],
                            HAND[11],
                            HAND[0] - vec3.x,
                            HAND[1] - vec3.y,
                            HAND[2] - vec3.z,
                            0.9375F);
                    break;
                case "body", "rightArm", "leftArm", "rightLeg", "leftLeg":
                    if (!PoseCapture.body(entity, BODY)) {
                        return false;
                    }
                    int i =
                            15
                                    * switch (string) {
                                        case "body" ->
                                                1;
                                        case "rightArm" ->
                                                2;
                                        case "leftArm" ->
                                                3;
                                        case "rightLeg" ->
                                                4;
                                        default -> 5;
                                    };
                    frame(
                            matrix4f,
                            -BODY[i + 3],
                            -BODY[i + 4],
                            -BODY[i + 5],
                            -BODY[i + 6],
                            -BODY[i + 7],
                            -BODY[i + 8],
                            -BODY[i + 9],
                            -BODY[i + 10],
                            -BODY[i + 11],
                            BODY[i] - vec3.x,
                            BODY[i + 1] - vec3.y,
                            BODY[i + 2] - vec3.z,
                            0.9375F);
                    break;
                default:
                    throw new LuaError("The body part should be head, body, back, rightArm, leftArm, rightHand, leftHand, rightLeg, leftLeg or feet");
            }

            return true;
        } else {
            Vec3 vec31 = Types.smooth(entity);
            double d =
                    Math.toRadians(
                            entity instanceof LivingEntity livingEntity1
                                    ? Mth.rotLerp(
                                            f, livingEntity1.yBodyRotO, livingEntity1.yBodyRot)
                                    : entity.getYRot(f));
            float h =
                    string.equals("head")
                            ? entity.getBbHeight()
                            : (string.equals("body") ? entity.getBbHeight() / 2.0F : 0.0F);
            matrix4f.set(
                    (float) (-Math.cos(d)),
                    0.0F,
                    (float) (-Math.sin(d)),
                    0.0F,
                    0.0F,
                    1.0F,
                    0.0F,
                    0.0F,
                    (float) (-Math.sin(d)),
                    0.0F,
                    (float) Math.cos(d),
                    0.0F,
                    (float) (vec31.x - vec3.x),
                    (float) (vec31.y + h - vec3.y),
                    (float) (vec31.z - vec3.z),
                    1.0F);
            return true;
        }
    }

    private static void frame(
            Matrix4f matrix4f,
            double d,
            double e,
            double f,
            double g,
            double h,
            double i,
            double j,
            double k,
            double l,
            double m,
            double n,
            double o,
            float p) {
        matrix4f.set(
                (float) d * p,
                (float) e * p,
                (float) f * p,
                0.0F,
                (float) g * p,
                (float) h * p,
                (float) i * p,
                0.0F,
                (float) j * p,
                (float) k * p,
                (float) l * p,
                0.0F,
                (float) m,
                (float) n,
                (float) o,
                1.0F);
    }

    private static void look(Gfx.Item item, Map<String, Object> map, double d) {
        if (map.get("offset") instanceof Vec3 vec3) {
            item.at.translate((float) (vec3.x * d), (float) (vec3.y * d), (float) (vec3.z * d));
        }

        double g = num(map, "yaw", 0.0);
        double e = num(map, "pitch", 0.0);
        double f = num(map, "roll", 0.0);
        if (g != 0.0) {
            item.at.rotateY((float) Math.toRadians(g));
        }

        if (e != 0.0) {
            item.at.rotateX((float) Math.toRadians(e));
        }

        if (f != 0.0) {
            item.at.rotateZ((float) Math.toRadians(f));
        }

        if (map.get("scale") instanceof Vec3 vec31) {
            item.at.scale((float) vec31.x, (float) vec31.y, (float) vec31.z);
        } else {
            item.at.scale((float) Math.max(1.0E-4, Math.min(1000.0, num(map, "scale", 1.0))));
        }

        item.at.scale(0.0625F);
        item.opacity = (float) Math.max(0.0, Math.min(1.0, num(map, "opacity", 1.0)));
        item.glow = (float) Math.max(0.0, Math.min(8.0, num(map, "glow", 1.0)));
        item.full = flag(map, "fullbright", false);
        item.through = flag(map, "throughWalls", false);
        Integer integer = color(map.get("color"));
        if (integer != null) {
            item.tint = rgb(integer);
        }

        if (map.get("shader") instanceof Effect effect) {
            if (effect.kind != Effect.Kind.SURFACE) {
                throw new LuaError("Models need a shader made with shader.surface");
            }

            item.effect = effect;
        }
    }

    private static int queue(Gfx.Item item, Vec3 vec3) {
        if (item.at.isFinite() && !(item.opacity < 0.004F) && item.model.count != 0) {
            Vec3 vec31 = ClarityRenderUtils.getCameraPos();
            if (vec3 == null) {
                vec3 = vec31.add(item.at.m30(), item.at.m31(), item.at.m32());
            }

            double d = vec3.distanceToSqr(vec31);
            if (d > 65536.0) {
                return 0;
            }

            item.light = PropMesh.light(vec3.x, vec3.y + 0.1, vec3.z);
            Gfx.add(item);
            return 0;
        } else {
            return 0;
        }
    }

    private static Vec3 smoothAt(Args args) {
        Entity entity = args.entityOrNull();
        if (entity == null) {
            return args.vec();
        }

        args.at++;
        return Types.smooth(entity);
    }

    private static void sprite(Gfx.Batch batch, Vec3 vec3, double d, double e, double f, int i) {
        Vec3 vec31 = ClarityRenderUtils.getCameraPos();
        float g = (float) (vec3.x - vec31.x);
        float h = (float) (vec3.y - vec31.y);
        float j = (float) (vec3.z - vec31.z);
        SkyShaderRenderer.cameraAxes(R, U, F);
        if (!(g * F[0] + h * F[1] + j * F[2] < -Math.max(d, e))) {
            double k = Math.toRadians(f);
            double l = Math.cos(k);
            double m = Math.sin(k);
            float n = (i >> 16 & 0xFF) / 255.0F;
            float o = (i >> 8 & 0xFF) / 255.0F;
            float p = (i & 0xFF) / 255.0F;
            float q = (i >>> 24) / 255.0F;

            for (int r : new int[] {0, 1, 2, 0, 2, 3}) {
                double s = r != 1 && r != 2 ? -0.5 : 0.5;
                double t = r >= 2 ? 0.5 : -0.5;
                double u = s * d * l - t * e * m;
                double v = s * d * m + t * e * l;
                batch.put(
                        (float) (g + R[0] * u + U[0] * v),
                        (float) (h + R[1] * u + U[1] * v),
                        (float) (j + R[2] * u + U[2] * v),
                        (float) s + 0.5F,
                        0.5F - (float) t,
                        n,
                        o,
                        p,
                        q);
            }
        }
    }

    private static double[][] points(Object object, int i, int j) {
        if (object instanceof List list && !list.isEmpty()) {
            ArrayList<double[]> arrayList = new ArrayList<>();
            if (list.get(0) instanceof Double) {
                for (int b = 0; b + 1 < list.size(); b += 2) {
                    arrayList.add(new double[] {dbl(list.get(b)), dbl(list.get(b + 1))});
                }
            } else {
                for (Object object1 : list) {
                    arrayList.add(
                            object1 instanceof Vec3 vec3
                                    ? new double[] {vec3.x, vec3.y}
                                    : (object1 instanceof List list1 && list1.size() >= 2
                                            ? new double[] {dbl(list1.get(0)), dbl(list1.get(1))}
                                            : new double[] {dbl(object1), 0.0}));
                }
            }

            if (arrayList.size() >= i && arrayList.size() <= j) {
                return arrayList.toArray(new double[0][]);
            }

            String string1 = String.valueOf(j);
            String string = String.valueOf(i);
            throw new LuaError("There should be " + string + " to " + string1 + " points");
        } else {
            throw new LuaError("The points should be a list like {{0, 0}, {4, 0}, {4, 6}}");
        }
    }

    private static double dbl(Object object) {
        if (object instanceof Double double_ && Double.isFinite(double_)) {
            return double_;
        } else {
            throw new LuaError("The points should be numbers");
        }
    }

    private static int sides(Args args, int i) {
        return Math.max(3, Math.min(128, args.i(i)));
    }

    private static void images() {
        Api.lib("image", "Pictures for models, sprites, shaders and the HUD. Make them once at the start of the script, not every frame.");
        Api.fn(
                "image",
                "new(width: number, height: number, color: Color?): Image",
                "An empty image. Without a color it is see through.",
                args -> {
                    Picture picture = Script.current().keep(new Picture(args.i(), args.i()));
                    if (args.more()) {
                        picture.fill(args.color());
                    }

                    return args.out(picture);
                });
        Api.fn(
                "image",
                "art(rows: {string}, palette: {[string]: Color}): Image",
                "Pixel art from text. Every letter is a pixel with its color from the palette. A dot or space is see through.",
                args -> {
                    if (args.any() instanceof List list && !list.isEmpty()) {
                        Map<String, Object> map = args.opts();
                        int i = 0;

                        for (Object object : list) {
                            i = Math.max(i, String.valueOf(object).length());
                        }

                        Picture picture =
                                Script.current().keep(new Picture(Math.max(1, i), list.size()));
                        picture.smooth = false;

                        for (int k = 0; k < list.size(); k++) {
                            String string = String.valueOf(list.get(k));

                            for (int j = 0; j < string.length(); j++) {
                                Integer integer = color(map.get(string.substring(j, j + 1)));
                                if (integer != null) {
                                    picture.set(j, k, integer);
                                }
                            }
                        }

                        return args.out(picture);
                    } else {
                        throw new LuaError("The rows should be a list of text");
                    }
                });
        Api.fn(
                "image",
                "load(file: string): Image",
                "A PNG or JPG from the clarity/scripts/assets folder.",
                args -> args.out(Script.current().keep(Picture.decode(Assets.read(args.str())))));
        Api.fn(
                "image",
                "textWidth(text: string, size: number, font: string?): number",
                "How wide text will be in an image.",
                args -> {
                    String string = args.str();
                    double d = args.num();
                    return args.out(
                            new Picture(1, 1)
                                    .text(0.0, 0.0, string, d, 0, args.str("bold"), false));
                });
        Types.add("Image", Picture.class, "A picture. X and Y start at the top left with 0.")
                .prop("width", "number", "Its width in pixels.", object -> ((Picture) object).w)
                .prop("height", "number", "Its height in pixels.", object -> ((Picture) object).h)
                .prop(
                        "smooth",
                        "boolean",
                        "If it is blurred when it is bigger than its size. Turn it off for pixel art.",
                        object -> ((Picture) object).smooth,
                        (object, args) -> {
                            pic(object).smooth = args.bool();
                            pic(object).dirty = true;
                        })
                .fn(
                        "get(x: number, y: number): number",
                        "The color of a pixel.",
                        (object, args) -> args.out(Colors.lua(pic(object).get(args.i(), args.i()))))
                .fn(
                        "set(x: number, y: number, color: Color)",
                        "Changes one pixel.",
                        (object, args) -> {
                            pic(object).set(args.i(), args.i(), args.color());
                            return 0;
                        })
                .fn(
                        "fill(color: Color)",
                        "Fills the whole image.",
                        (object, args) -> {
                            pic(object).fill(args.color());
                            return 0;
                        })
                .fn(
                        "rect(x: number, y: number, width: number, height: number, color: Color, radius: number?)",
                        "A filled box.",
                        (object, args) -> {
                            Picture picture = pic(object);
                            picture.rect(
                                    args.num(),
                                    args.num(),
                                    args.num(),
                                    args.num(),
                                    args.color(),
                                    args.num(0.0));
                            return 0;
                        })
                .fn(
                        "circle(x: number, y: number, radius: number, color: Color)",
                        "A filled circle.",
                        (object, args) -> {
                            pic(object).circle(args.num(), args.num(), args.num(), args.color());
                            return 0;
                        })
                .fn(
                        "line(x1: number, y1: number, x2: number, y2: number, color: Color, thickness: number?)",
                        "A line.",
                        (object, args) -> {
                            double d = args.num();
                            double e = args.num();
                            double f = args.num();
                            double g = args.num();
                            int i = args.color();
                            pic(object).line(d, e, f, g, args.num(1.0), i);
                            return 0;
                        })
                .fn(
                        "polygon(points: {{number}}, color: Color)",
                        "A filled shape from a list of points like {{0, 0}, {10, 0}, {5, 8}}.",
                        (object, args) -> {
                            double[][] d = points(args.any(), 3, 500);
                            ops((long) pic(object).px.length * d.length);
                            double[] e = new double[d.length * 2];

                            for (int i = 0; i < d.length; i++) {
                                e[i * 2] = d[i][0];
                                e[i * 2 + 1] = d[i][1];
                            }

                            pic(object).polygon(e, args.color());
                            return 0;
                        })
                .fn(
                        "text(x: number, y: number, text: string, size: number, color: Color, font: string?)",
                        "Text with its top left at X and Y. Fonts are regular, medium, bold and mono.",
                        (object, args) -> {
                            double d = args.num();
                            double e = args.num();
                            String string = args.str();
                            double f = args.num();
                            int i = args.color();
                            pic(object).text(d, e, string, f, i, args.str("bold"), true);
                            return 0;
                        })
                .fn(
                        "paint(fn: (x: number, y: number) -> Color?)",
                        "Asks your function for the color of every pixel. Return nothing to keep a pixel.",
                        (object, args) -> {
                            Picture picture = pic(object);
                            int i = args.fn();

                            for (int j = 0; j < picture.h; j++) {
                                for (int k = 0; k < picture.w; k++) {
                                    args.L.pushValue(i);
                                    args.L.pushNumber(k);
                                    args.L.pushNumber(j);
                                    args.L.call(2, 1);
                                    Integer integer =
                                            color(args.L.isNil(-1) ? null : Lua.read(args.L, -1));
                                    args.L.pop(1);
                                    if (integer != null) {
                                        picture.set(k, j, integer);
                                    }
                                }
                            }

                            return 0;
                        });
    }

    private static void models() {
        Api.lib("model", "Real 3D models. One unit is one pixel of a player skin, so 16 units are one block. X is right, Y is up and Z is forward. Build a model once at the start of the script and draw it often.");
        Api.fn(
                "model",
                "new(): Model",
                "An empty model. Add shapes to it.",
                args -> {
                    Script script = Script.current();
                    if (script.models.size() >= 500) {
                        throw new LuaError("A script can have at most 500 models");
                    }

                    Model model = new Model(script);
                    script.models.add(model);
                    return args.out(model);
                });
        Api.fn(
                "model",
                "load(file: string, size: number?, smooth: boolean?): Model",
                "An OBJ or GLB model from the clarity/scripts/assets folder with its textures. With a size, the longest side gets that many pixels and it stands on Y 0.",
                args -> {
                    if (Script.current().models.size() >= 500) {
                        throw new LuaError("A script can have at most 500 models");
                    }

                    String string = args.str();
                    double d = args.num(0.0);
                    return args.out(Assets.model(Script.current(), string, d, args.bool(true)));
                });
        Api.fn("model", "files(): {string}", "The files in the clarity/scripts/assets folder.", args -> args.out(Assets.list()));
        Types.add("Model", Model.class, "A 3D model. Shapes use the last material and texture. Every shape gives the model back, so calls can follow each other.")
                .prop("triangles", "number", "How many triangles it has.", object -> ((Model) object).count / 3)
                .prop(
                        "size",
                        "vector",
                        "How big it is.",
                        object -> {
                            Model model = (Model) object;
                            return model.count == 0
                                    ? Vec3.ZERO
                                    : new Vec3(
                                            model.hi[0] - model.lo[0],
                                            model.hi[1] - model.lo[1],
                                            model.hi[2] - model.lo[2]);
                        })
                .fn(
                        "material(color: Color, options: {glow: number?, metal: number?, rough: number?}?): Model",
                        "The look of the next shapes. Everything goes from 0 to 1. Cloth is rough 0.9, plastic 0.4, polished metal is metal 1 and rough 0.2.",
                        (object, args) -> {
                            int i = args.color();
                            Map<String, Object> map = args.opts();
                            mod(object)
                                    .material(
                                            i,
                                            (float) num(map, "glow", 0.0),
                                            (float) num(map, "metal", 0.0),
                                            (float) num(map, "rough", 0.75));
                            return args.out(object);
                        })
                .fn(
                        "texture(image: Image?): Model",
                        "The picture on the next shapes. It is multiplied with the material color. Call it without an image to stop.",
                        (object, args) -> {
                            mod(object).image(pictureOrNull(args));
                            return args.out(object);
                        })
                .fn(
                        "push(): Model",
                        "Remembers where shapes go. Call pop to go back.",
                        (object, args) -> {
                            mod(object).push();
                            return args.out(object);
                        })
                .fn(
                        "pop(): Model",
                        "Goes back to the last push.",
                        (object, args) -> {
                            mod(object).pop();
                            return args.out(object);
                        })
                .fn(
                        "move(x: number, y: number, z: number): Model",
                        "Moves the next shapes.",
                        (object, args) -> {
                            mod(object).matrix().translate(args.f(), args.f(), args.f());
                            return args.out(object);
                        })
                .fn(
                        "turn(pitch: number, yaw: number, roll: number): Model",
                        "Turns the next shapes in degrees. Pitch tilts around X, yaw around Y and roll around Z.",
                        (object, args) -> {
                            double d = Math.toRadians(args.num());
                            double e = Math.toRadians(args.num());
                            double f = Math.toRadians(args.num());
                            mod(object)
                                    .matrix()
                                    .rotateY((float) e)
                                    .rotateX((float) d)
                                    .rotateZ((float) f);
                            return args.out(object);
                        })
                .fn(
                        "scale(x: number, y: number?, z: number?): Model",
                        "Makes the next shapes bigger or smaller.",
                        (object, args) -> {
                            float f = args.f();
                            float g = args.f(f);
                            float h = args.f(f);
                            if (f != 0.0F && g != 0.0F && h != 0.0F) {
                                mod(object).matrix().scale(f, g, h);
                                return args.out(object);
                            } else {
                                throw new LuaError("The scale cannot be 0");
                            }
                        })
                .fn(
                        "box(x: number, y: number, z: number, width: number, height: number, depth: number, bevel: number?): Model",
                        "A box around its center. Bevel rounds the edges.",
                        (object, args) -> {
                            mod(object)
                                    .box(
                                            args.f(),
                                            args.f(),
                                            args.f(),
                                            args.f(),
                                            args.f(),
                                            args.f(),
                                            args.f(0.0));
                            return args.out(object);
                        })
                .fn(
                        "sphere(x: number, y: number, z: number, radius: number, ry: number?, rz: number?, sides: number?): Model",
                        "A ball, or an egg with other radii.",
                        (object, args) -> {
                            float f = args.f();
                            float g = args.f();
                            float h = args.f();
                            float i = args.f();
                            float j = args.f(i);
                            float k = args.f(i);
                            mod(object).sphere(f, g, h, i, j, k, sides(args, 32));
                            return args.out(object);
                        })
                .fn(
                        "cylinder(x: number, y: number, z: number, radius: number, height: number, top: number?, sides: number?): Model",
                        "A standing cylinder around its center. A top radius of 0 makes a cone.",
                        (object, args) -> {
                            float f = args.f();
                            float g = args.f();
                            float h = args.f();
                            float i = args.f();
                            float j = args.f() / 2.0F;
                            float k = args.f(i);
                            Model model = mod(object);
                            model.push();
                            model.matrix().translate(f, g, h);
                            ArrayList<double[]> arrayList =
                                    new ArrayList<>(
                                            List.of(
                                                    new double[] {0.0, -j},
                                                    new double[] {i, -j},
                                                    new double[] {k, j}));
                            if (k > 0.0F) {
                                arrayList.add(new double[] {0.0, j});
                            }

                            model.lathe(
                                    arrayList.toArray(new double[0][]),
                                    sides(args, 32),
                                    0.0,
                                    360.0);
                            model.pop();
                            return args.out(object);
                        })
                .fn(
                        "torus(x: number, y: number, z: number, radius: number, thickness: number, sides: number?): Model",
                        "A lying ring.",
                        (object, args) -> {
                            float f = args.f();
                            float g = args.f();
                            float h = args.f();
                            float i = args.f();
                            float j = args.f() / 2.0F;
                            int k = sides(args, 48);
                            mod(object)
                                    .surface(
                                            k,
                                            Math.max(6, k / 3),
                                            true,
                                            true,
                                            (d, e) -> {
                                                double q = d * Math.PI * 2.0;
                                                double r = e * Math.PI * 2.0;
                                                double s = i + Math.cos(r) * j;
                                                return new float[] {
                                                    (float) (f + Math.sin(q) * s),
                                                    (float) (g + Math.sin(r) * j),
                                                    (float) (h + Math.cos(q) * s)
                                                };
                                            });
                            return args.out(object);
                        })
                .fn(
                        "lathe(points: {{number}}, sides: number?, from: number?, to: number?): Model",
                        "Spins an outline around the Y axis, like a vase. Points are {{radius, y}, ...}. Sharp corners stay sharp.",
                        (object, args) -> {
                            double[][] d = points(args.any(), 2, 500);
                            int i = sides(args, 48);
                            mod(object).lathe(d, i, args.num(0.0), args.num(360.0));
                            return args.out(object);
                        })
                .fn(
                        "tube(path: {vector}, radius: number | {number}, sides: number?, loop: boolean?): Model",
                        "A round tube along a path with round ends. Give a list of radii to change its thickness.",
                        (object, args) -> {
                            if (args.any() instanceof List list
                                    && list.size() >= 2
                                    && list.size() <= 2000) {
                                Vec3[] vec3s = new Vec3[list.size()];

                                for (int i = 0; i < vec3s.length; i++) {
                                    if (!(list.get(i) instanceof Vec3 vec3)) {
                                        throw new LuaError("The path should be a list of positions made with vector.create");
                                    }

                                    vec3s[i] = vec3;
                                }

                                Object object1 = args.any();
                                double[] d = new double[vec3s.length];
                                if (object1 instanceof List list1) {
                                    if (list1.size() != vec3s.length) {
                                        throw new LuaError("There should be one radius for every position");
                                    }

                                    for (int j = 0; j < d.length; j++) {
                                        d[j] = dbl(list1.get(j));
                                    }
                                } else {
                                    Arrays.fill(d, dbl(object1));
                                }

                                int k = sides(args, 12);
                                mod(object).tube(vec3s, d, k, args.bool(false));
                                return args.out(object);
                            } else {
                                throw new LuaError("The path should be 2 to 2000 positions");
                            }
                        })
                .fn(
                        "extrude(points: {{number}}, depth: number, bevel: number?): Model",
                        "Makes a flat outline thick, like a badge. Points are {{x, y}, ...} and the depth goes along Z.",
                        (object, args) -> {
                            double[][] d = points(args.any(), 3, 500);
                            double e = args.num();
                            mod(object).extrude(d, e, args.num(0.0));
                            return args.out(object);
                        })
                .fn(
                        "surface(columns: number, rows: number, fn: (u: number, v: number) -> (number, number, number), options: {closeU: boolean?, closeV: boolean?}?): Model",
                        "A smooth surface. Your function gets U and V from 0 to 1 and returns X, Y and Z. This makes any curved shape. The top left of the texture is at U 0 and V 0.",
                        (object, args) -> {
                            int i = Math.max(1, Math.min(256, args.i()));
                            int j = Math.max(1, Math.min(256, args.i()));
                            int k = args.fn();
                            Map<String, Object> map = args.opts();
                            boolean bl = flag(map, "closeU", false);
                            boolean bl1 = flag(map, "closeV", false);
                            mod(object)
                                    .surface(
                                            i,
                                            j,
                                            bl,
                                            bl1,
                                            (d, e) -> {
                                                args.L.pushValue(k);
                                                args.L.pushNumber(d);
                                                args.L.pushNumber(e);
                                                args.L.call(2, 3);
                                                int m = args.L.top();
                                                float[] f = new float[3];
                                                if (args.L.isVector(m - 2)) {
                                                    float[] g = args.L.toVector(m - 2);
                                                    System.arraycopy(g, 0, f, 0, 3);
                                                } else {
                                                    for (int n = 0; n < 3; n++) {
                                                        if (!args.L.isNumber(m - 2 + n)) {
                                                            throw new LuaError("The function should return X, Y and Z");
                                                        }

                                                        f[n] = (float) args.L.toNumber(m - 2 + n);
                                                    }
                                                }

                                                args.L.pop(3);

                                                for (float h : f) {
                                                    if (!Float.isFinite(h)) {
                                                        String string1 = String.valueOf(e);
                                                        String string = String.valueOf(d);
                                                        throw new LuaError(
                                                                "The function returned something that is not a number at U " + string + " and V "
                                                                        + string1);
                                                    }
                                                }

                                                return f;
                                            });
                            return args.out(object);
                        })
                .fn(
                        "triangle(a: vector, b: vector, c: vector): Model",
                        "One flat triangle.",
                        (object, args) -> {
                            mod(object)
                                    .flat(
                                            args.vec(),
                                            args.vec(),
                                            args.vec(),
                                            new float[] {0.0F, 1.0F, 1.0F, 1.0F, 0.5F, 0.0F});
                            return args.out(object);
                        })
                .fn(
                        "quad(a: vector, b: vector, c: vector, d: vector): Model",
                        "A flat shape with four corners, bottom left first and then around. The texture fills it.",
                        (object, args) -> {
                            Vec3 vec3 = args.vec();
                            Vec3 vec31 = args.vec();
                            Vec3 vec32 = args.vec();
                            Vec3 vec33 = args.vec();
                            mod(object)
                                    .flat(
                                            vec3,
                                            vec31,
                                            vec32,
                                            new float[] {0.0F, 1.0F, 1.0F, 1.0F, 1.0F, 0.0F});
                            mod(object)
                                    .flat(
                                            vec3,
                                            vec32,
                                            vec33,
                                            new float[] {0.0F, 1.0F, 1.0F, 0.0F, 0.0F, 0.0F});
                            return args.out(object);
                        })
                .fn(
                        "add(other: Model): Model",
                        "Puts another model into this one at the current place.",
                        (object, args) -> {
                            if (args.L.toUserData(args.at) instanceof Model model) {
                                mod(object).append(mod(model));
                                return args.out(object);
                            } else {
                                throw args.bad("a model");
                            }
                        })
                .fn(
                        "clear(): Model",
                        "Removes all shapes, so you can build it again.",
                        (object, args) -> {
                            mod(object).clear();
                            return args.out(object);
                        });
    }

    private static void shaders() {
        Api.lib("shader", "Your own GLSL shaders. Give a function with the name below. There is no main and no #version. Every shader has uTime, uSize, hash11 to hash33, vnoise2, vnoise3, fbm2_5, fbm3_5, hsv, rot and luma. Add your own values with uniform float, vec2, vec3, vec4, int or sampler2D and change them with shader:set. Shaders that are too slow are refused.");
        Api.fn("shader", "sky(code: string): Shader", "A sky. Needs vec3 sky(vec3 dir) and returns linear light. dir is where you look and dir.y is up. It also has uColor1, uColor2, starField(dir, density, twinkle), uCelestial, and the settings of Sky Shaders as uIntensity, uScale and uStars.", args -> make(args, Effect.Kind.SKY));
        Api.fn("shader", "screen(code: string): Shader", "Changes the finished picture of the world. Needs vec3 screen(vec2 uv). Read the picture with scene(uv), the distance in blocks with distanceAt(uv), the place from the camera with worldAt(uv) and use skyAt(uv) for the sky. uCamera is the camera position.", args -> make(args, Effect.Kind.SCREEN));
        Api.fn("shader", "surface(code: string, move: string?): Shader", "The look of a model. Needs void surface(inout Surface s). Change s.color, s.alpha, s.glow, s.metal, s.rough and s.normal. Read s.pos in model pixels, s.world, s.view and s.uv. scene(gl_FragCoord.xy / uSize) is the world behind it. The second code can bend the model with vec3 move(vec3 pos, vec3 normal, vec2 uv).", args -> make(args, Effect.Kind.SURFACE));
        Api.fn("shader", "panel(code: string): Shader", "A picture on the HUD. Needs vec4 panel(vec2 uv) with red, green, blue and alpha. uv starts at the top left and uSize is the size in HUD units. Show it with draw.shader.", args -> make(args, Effect.Kind.PANEL));
        Types.add("Shader", Effect.class, "A shader made by your script.")
                .prop("ms", "number", "How long the graphics card needs for it in milliseconds.", object -> ((Effect) object).ms)
                .fn(
                        "set(name: string, ...: number | Color | vector | Image): Shader",
                        "Changes a uniform. A color works for vec3 and vec4.",
                        (object, args) -> {
                            ((Effect) object).set(args.str(), args);
                            return args.out(object);
                        });
    }

    private static int make(Args args, Effect.Kind kind) {
        Script script = Script.current();
        if (script.effects.size() >= 60) {
            throw new LuaError("A script can have at most 60 shaders. Make them once at the start");
        }

        Effect effect =
                new Effect(
                        script,
                        kind,
                        args.str(),
                        kind == Effect.Kind.SURFACE ? args.str(null) : null);
        if (Gfx.ready()) {
            Gfx.build(effect);
        }

        script.effects.add(effect);
        return args.out(effect);
    }

    static void wear(Types.Type type) {
        type.fn(
                "setSky(shader: Shader?, options: {color: Color?, color2: Color?, fog: Color?}?)",
                "Shows a sky shader while this is on. The colors are uColor1 and uColor2, and fog is the color of far away things. Call it without a shader to remove it.",
                (object, args) -> {
                    Effect effect = args.more() ? effect(args, Effect.Kind.SKY) : null;
                    if (effect == null) {
                        args.at++;
                    }

                    Map<String, Object> map = args.opts();
                    Integer integer = color(map.get("color"));
                    Integer integer1 = color(map.get("color2"));
                    Integer integer2 = color(map.get("fog"));
                    Looks.set(
                            Script.current(),
                            (Script.Owner) object,
                            Effect.Kind.SKY,
                            effect,
                            integer == null
                                    ? null
                                    : new float[][] {
                                        rgb(integer), rgb(integer1 == null ? integer : integer1)
                                    },
                            integer2 == null ? null : rgb(integer2),
                            1.0F);
                    return 0;
                });
        type.fn(
                "setScreen(shader: Shader?, amount: number?)",
                "Shows a screen shader while this is on. The amount goes from 0 to 1. Call it without a shader to remove it.",
                (object, args) -> {
                    Effect effect = args.more() ? effect(args, Effect.Kind.SCREEN) : null;
                    if (effect == null) {
                        args.at++;
                    }

                    Looks.set(
                            Script.current(),
                            (Script.Owner) object,
                            Effect.Kind.SCREEN,
                            effect,
                            null,
                            null,
                            (float) Math.max(0.0, Math.min(1.0, args.num(1.0))));
                    return 0;
                });
    }

    static void register() {
        images();
        models();
        shaders();
        Api.fn(
                "draw",
                "image(image: Image, x: number, y: number, width: number?, height: number?, alpha: number?, radius: number?)",
                "A picture on the HUD.",
                args -> {
                    LibDraw.need();
                    Picture picture = picture(args);
                    float f = args.f();
                    float g = args.f();
                    float h = args.f(picture.w);
                    float i = args.f(h * picture.h / picture.w);
                    float j = args.f(1.0);
                    float k = args.f(0.0);
                    LibDraw.picture(Gfx.hud(LibDraw.vg, picture), f, g, h, i, j, k);
                    return 0;
                });
        Api.fn(
                "draw",
                "shader(shader: Shader, x: number, y: number, width: number, height: number, radius: number?)",
                "A panel shader on the HUD.",
                args -> {
                    LibDraw.need();
                    Effect effect = effect(args, Effect.Kind.PANEL);
                    float f = args.f();
                    float g = args.f();
                    float h = Math.max(1.0F, args.f());
                    float i = Math.max(1.0F, args.f());
                    float j = args.f(0.0);
                    Script script = Script.current();
                    Gfx.Pane pane = null;

                    for (Gfx.Pane pane1 : script.panes) {
                        if (pane1.frame != PoseCapture.frameId()
                                && Math.abs(pane1.w - pane1.h * h / i)
                                        <= Math.max(2.0F, pane1.w * 0.02F)) {
                            pane = pane1;
                            break;
                        }
                    }

                    if (pane == null) {
                        for (Gfx.Pane pane2 : script.panes) {
                            if (pane2.frame != PoseCapture.frameId()) {
                                pane = pane2;
                                break;
                            }
                        }
                    }

                    if (pane == null) {
                        if (script.panes.size() >= 40) {
                            throw new LuaError("A script can draw at most 40 shader panels at once");
                        }

                        pane = new Gfx.Pane();
                        script.panes.add(pane);
                    }

                    pane.frame = PoseCapture.frameId();
                    LibDraw.picture(
                            Gfx.panel(
                                    LibDraw.vg,
                                    effect,
                                    pane,
                                    h,
                                    i,
                                    Minecraft.getInstance().getWindow().getWidth()
                                            / Math.max(1.0F, LibDraw.width)),
                            f,
                            g,
                            h,
                            i,
                            1.0F,
                            j);
                    return 0;
                });
        Api.fn(
                "draw3d",
                "model(model: Model, pos: vector | Entity, options: {scale: number?, offset: vector?, pitch: number?, yaw: number?, roll: number?, opacity: number?, color: Color?, glow: number?, fullbright: boolean?, throughWalls: boolean?, shader: Shader?}?)",
                "A model in the world. The offset is in blocks and the turns are in degrees.",
                args -> {
                    LibDraw.need3d();
                    if (args.L.toUserData(args.at) instanceof Model model) {
                        args.at++;
                        Vec3 vec31 = smoothAt(args);
                        Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                        Gfx.Item item = new Gfx.Item();
                        item.model = mod(model);
                        item.at.translate(
                                (float) (vec31.x - vec3.x),
                                (float) (vec31.y - vec3.y),
                                (float) (vec31.z - vec3.z));
                        look(item, args.opts(), 1.0);
                        return queue(item, vec31);
                    } else {
                        throw args.bad("a model");
                    }
                });
        String string1 = "draw3d";
        String string = String.valueOf("{scale: number?, offset: vector?, pitch: number?, yaw: number?, roll: number?, opacity: number?, color: Color?, glow: number?, fullbright: boolean?, throughWalls: boolean?, shader: Shader?}".replace("shader: Shader?}", "shader: Shader?, firstPerson: boolean?}"));
        Api.fn(
                string1,
                "attach(entity: Entity, part: string, model: Model, options: " + string + "?)",
                "A model that follows a body part. Parts are head, body, back, rightArm, leftArm, rightHand, leftHand, rightLeg, leftLeg or feet. For head, 0, 0, 0 is the middle of the top of the head, the head is 8 wide and goes down to Y -8. The other parts start in their center, hands in the palm and back between the shoulders. The offset is in pixels. It hides on you in first person unless firstPerson is true.",
                args -> {
                    LibDraw.need3d();
                    Entity entity = args.entity();
                    String string2 = args.str();
                    if (args.L.toUserData(args.at) instanceof Model model) {
                        args.at++;
                        Map<String, Object> map = args.opts();
                        Minecraft minecraft = Minecraft.getInstance();
                        if (entity.isRemoved()) {
                            return 0;
                        }

                        if (entity != minecraft.player
                                || flag(map, "firstPerson", false)
                                || (!minecraft.options.getCameraType().isFirstPerson()
                                                || Freecam.isActive())
                                        && !GoreFx.hidesLocalPlayer()) {
                            if (entity != minecraft.player
                                    && minecraft.player != null
                                    && entity.isInvisibleTo(minecraft.player)) {
                                return 0;
                            }

                            Gfx.Item item = new Gfx.Item();
                            item.model = mod(model);
                            if (!mount(entity, string2, item.at)) {
                                return 0;
                            }

                            look(item, map, 0.0625);
                            return queue(item, null);
                        } else {
                            return 0;
                        }
                    } else {
                        throw args.bad("a model");
                    }
                });
        Api.fn(
                "draw3d",
                "sprite(pos: vector | Entity, size: number, color: Color, options: {image: Image?, shape: string?, height: number?, turn: number?, add: boolean?, throughWalls: boolean?}?)",
                "A flat picture that always looks at you. Good for particles. Without an image the shape is glow, dot or square. Add makes it bright like light. The size is in blocks.",
                args -> {
                    LibDraw.need3d();
                    Vec3 vec3 = smoothAt(args);
                    double d = Math.max(0.0, Math.min(200.0, args.num()));
                    int i = args.color();
                    Map<String, Object> map = args.opts();
                    Picture picture =
                            map.get("image") instanceof Picture picture1 ? pic(picture1) : null;
                    String string2 =
                            map.get("shape") instanceof String string3 ? string3 : "glow";
                    byte c;
                    if (picture != null) {
                        c = 3;
                    } else {
                        switch (string2) {
                            case "glow":
                                c = 1;
                                break;
                            case "dot":
                                c = 2;
                                break;
                            case "square":
                                c = 0;
                                break;
                            default:
                                throw new LuaError("The shape should be glow, dot or square");
                        }
                    }

                    byte b = c;
                    Gfx.Batch batch =
                            Gfx.batch(
                                    picture,
                                    b,
                                    flag(map, "add", b == 1),
                                    flag(map, "throughWalls", false));
                    if (batch.n > 1080000) {
                        throw new LuaError("Too many sprites in one frame");
                    }

                    sprite(batch, vec3, d, num(map, "height", d), num(map, "turn", 0.0), i);
                    return 0;
                });
        Api.fn(
                "draw3d",
                "triangles(points: {vector}, color: Color | {Color}, options: {add: boolean?, throughWalls: boolean?}?)",
                "Filled triangles in the world, three positions for each. Give one color or one for every position. Good for beams, trails and waves.",
                args -> {
                    LibDraw.need3d();
                    if (args.any() instanceof List list
                            && list.size() >= 3
                            && list.size() <= 30000) {
                        Object object = args.any();
                        Map<String, Object> map = args.opts();
                        Gfx.Batch batch =
                                Gfx.batch(
                                        null,
                                        0,
                                        flag(map, "add", false),
                                        flag(map, "throughWalls", false));
                        if (batch.n > 1800000) {
                            throw new LuaError("Too many triangles in one frame");
                        }

                        Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                        Integer integer = object instanceof List ? null : color(object);
                        if (integer != null
                                || object instanceof List list1
                                        && list1.size() >= list.size() / 3 * 3) {
                            for (int i = 0; i < list.size() / 3 * 3; i++) {
                                if (!(list.get(i) instanceof Vec3 vec31)) {
                                    throw new LuaError("The points should be positions");
                                }

                                Integer integer1 =
                                        integer != null ? integer : color(((List) object).get(i));
                                if (integer1 == null) {
                                    throw new LuaError("The colors should be colors");
                                }

                                batch.put(
                                        (float) (vec31.x - vec3.x),
                                        (float) (vec31.y - vec3.y),
                                        (float) (vec31.z - vec3.z),
                                        0.0F,
                                        0.0F,
                                        (integer1 >> 16 & 0xFF) / 255.0F,
                                        (integer1 >> 8 & 0xFF) / 255.0F,
                                        (integer1 & 0xFF) / 255.0F,
                                        (integer1 >>> 24) / 255.0F);
                            }

                            return 0;
                        } else {
                            throw new LuaError("Give one color or one for every position");
                        }
                    } else {
                        throw new LuaError("The points should be a list of 3 to 30000 positions");
                    }
                });
        Api.fn(
                "draw3d",
                "light(pos: vector | Entity, color: Color, power: number?, id: number?)",
                "Real light that shines on the blocks around it. Call it every frame. Use another id for every light that is on at the same time. The strongest 8 or so show.",
                args -> {
                    LibDraw.need3d();
                    Vec3 vec3 = smoothAt(args);
                    int i = args.color();
                    double d = Math.max(0.0, Math.min(4.0, args.num(1.0)));
                    long l = args.i(0);
                    float[] f = rgb(i);
                    LightBus.hold(
                            6629298651489370112L ^ (long) Script.current().id.hashCode() << 24 ^ l,
                            vec3.x,
                            vec3.y,
                            vec3.z,
                            f[0],
                            f[1],
                            f[2],
                            (float) d);
                    return 0;
                });
        Api.fn(
                "draw3d",
                "part(entity: Entity, part: string): (vector?, vector?, vector?)",
                "Where a body part is, and its forward and up directions. Parts are the same as in attach.",
                args -> {
                    LibDraw.need3d();
                    Entity entity = args.entity();
                    Matrix4f matrix4f = new Matrix4f();
                    if (!mount(entity, args.str(), matrix4f)) {
                        return args.out(null);
                    }

                    Vec3 vec3 = ClarityRenderUtils.getCameraPos();
                    args.out(
                            new Vec3(
                                    matrix4f.m30() + vec3.x,
                                    matrix4f.m31() + vec3.y,
                                    matrix4f.m32() + vec3.z));
                    args.out(new Vec3(matrix4f.m20(), matrix4f.m21(), matrix4f.m22()).normalize());
                    args.out(new Vec3(matrix4f.m10(), matrix4f.m11(), matrix4f.m12()).normalize());
                    return 3;
                });
        Api.fn(
                "draw3d",
                "setCamera(from: vector, lookAt: vector | Entity)",
                "Shows the world from another place, for cutscenes, replays and cameras. Call it every frame in the \"frame\" event. It stops on its own when you stop calling it. Your aim does not change.",
                args -> {
                    Vec3 vec3 = args.vec();
                    Looks.lookFrom(vec3, args.vec());
                    return 0;
                });
        Api.fn(
                "draw3d",
                "camera(): (vector, vector)",
                "Where the camera is and where it looks.",
                args -> {
                    SkyShaderRenderer.cameraAxes(R, U, F);
                    args.out(ClarityRenderUtils.getCameraPos());
                    args.out(new Vec3(F[0], F[1], F[2]));
                    return 2;
                });
    }

    static void picture(long l, int i, float f, float g, float h, float j, float k, float m) {
        if (i != 0) {
            try (MemoryStack memoryStack = MemoryStack.stackPush()) {
                NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
                NanoVG.nvgImagePattern(
                        l, f, g, h, j, 0.0F, i, Math.max(0.0F, Math.min(1.0F, k)), nVGPaint);
                NanoVG.nvgBeginPath(l);
                NanoVG.nvgRoundedRect(l, f, g, h, j, Math.max(0.0F, m));
                NanoVG.nvgFillPaint(l, nVGPaint);
                NanoVG.nvgFill(l);
            }
        }
    }
}
