package dev.clarity.script;

import com.mojang.blaze3d.vertex.PoseStack;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import dev.clarity.Clarity;
import need.clarity.lib.luau.LuaError;
import dev.clarity.nvg.ClarityDraw;
import dev.clarity.nvg.ClarityFonts;
import dev.clarity.nvg.ClarityNvg;
import dev.clarity.util.ClarityRenderUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.nanovg.NVGColor;
import org.lwjgl.nanovg.NVGPaint;
import org.lwjgl.nanovg.NanoVG;
import org.lwjgl.system.MemoryStack;

final class LibDraw {
    static long vg;
    static long lastVg;
    static float width;
    static float height;
    static PoseStack pose;
    static int saves;

    private LibDraw() {}

    private static long vg() {
        if (vg == 0L) {
            throw new LuaError("draw.* only works in the \"hud\" event or in module:hud");
        } else {
            return vg;
        }
    }

    static void need() {
        vg();
    }

    static void need3d() {
        pose();
    }

    static void picture(int i, float f, float g, float h, float j, float k, float l) {
        LibGfx.picture(vg, i, f, g, h, j, k, l);
    }

    private static PoseStack pose() {
        if (pose == null) {
            throw new LuaError("draw3d.* only works in the \"world\" event");
        } else {
            return pose;
        }
    }

    private static String face(String string) {
        if (string != null && !string.equals("regular")) {
            if (string.equals("medium")) {
                return "inter-med";
            }

            if (string.equals("bold")) {
                return "inter-sb";
            }

            for (String string1 : ClarityFonts.FAMILIES.keySet()) {
                if (string1.equalsIgnoreCase(string)) {
                    return ClarityFonts.key(string1);
                }

                String string2 = String.valueOf(string1);
                if ((string2 + " bold").equalsIgnoreCase(string)) {
                    String string3 = String.valueOf(ClarityFonts.key(string1));
                    return string3 + "-sb";
                }
            }

            String string5 = String.valueOf(String.join(", ", ClarityFonts.FAMILIES.keySet()));
            String string4 = String.valueOf(string);
            throw new LuaError("There is no font called " + string4 + ". Fonts: regular, medium, bold, " + string5);
        } else {
            return "inter";
        }
    }

    private static int align(String string) {
        int i = string.contains("center") ? 2 : (string.contains("right") ? 4 : 1);
        int j = string.contains("middle") ? 16 : (string.contains("bottom") ? 32 : 8);
        return i | j;
    }

    private static void stroke(int i, float f) {
        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            NanoVG.nvgStrokeColor(vg, ClarityNvg.argb(i, NVGColor.malloc(memoryStack)));
            NanoVG.nvgStrokeWidth(vg, Math.max(0.1F, Math.min(200.0F, f)));
            NanoVG.nvgLineCap(vg, 1);
            NanoVG.nvgLineJoin(vg, 1);
            NanoVG.nvgStroke(vg);
        }
    }

    private static void fill(int i) {
        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            NanoVG.nvgFillColor(vg, ClarityNvg.argb(i, NVGColor.malloc(memoryStack)));
            NanoVG.nvgFill(vg);
        }
    }

    private static void soft(float f, float g, float h, float i, float j, float k, int l) {
        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            NVGPaint nVGPaint = NVGPaint.malloc(memoryStack);
            NanoVG.nvgBoxGradient(
                    vg,
                    f,
                    g,
                    h,
                    i,
                    j,
                    Math.max(1.0F, k),
                    ClarityNvg.argb(l, NVGColor.malloc(memoryStack)),
                    ClarityNvg.argb(l & 16777215, NVGColor.malloc(memoryStack)),
                    nVGPaint);
            NanoVG.nvgBeginPath(vg);
            NanoVG.nvgRect(vg, f - k, g - k, h + k * 2.0F, i + k * 2.0F);
            NanoVG.nvgFillPaint(vg, nVGPaint);
            NanoVG.nvgFill(vg);
        }
    }

    private static void path(Args args) {
        if (args.any() instanceof List list && list.size() >= 4 && list.size() <= 4000) {
            NanoVG.nvgBeginPath(vg());

            for (int b = 0; b + 1 < list.size(); b += 2) {
                if (!(list.get(b) instanceof Double double_x)
                        || !(list.get(b + 1) instanceof Double vertical)) {
                    throw new LuaError("The points should be numbers");
                }

                if (b == 0) {
                    NanoVG.nvgMoveTo(vg, double_x.floatValue(), vertical.floatValue());
                } else {
                    NanoVG.nvgLineTo(vg, double_x.floatValue(), vertical.floatValue());
                }
            }
        } else {
            throw new LuaError("The points should be a list like {x1, y1, x2, y2, ...}");
        }
    }

    private static AABB box(Args args) {
        Entity entity = args.entityOrNull();
        if (entity != null) {
            args.at++;
            Vec3 vec32 = Types.smooth(entity).subtract(entity.position());
            return entity.getBoundingBox().move(vec32.x, vec32.y, vec32.z);
        } else {
            Vec3 vec3 = args.vec();
            Vec3 vec31 = args.L.isVector(args.at) ? args.vec() : vec3.add(1.0, 1.0, 1.0);
            return new AABB(vec3, vec31);
        }
    }

    static double[] screen(Vec3 vec3) {
        Vec3 vec31 = Minecraft.getInstance().gameRenderer.projectPointToScreen(vec3);
        return vec31 != null
                        && !(vec31.z <= 0.0)
                        && !(vec31.z >= 1.0)
                        && Double.isFinite(vec31.x)
                        && Double.isFinite(vec31.y)
                ? new double[] {
                    (vec31.x * 0.5 + 0.5) * width, (1.0 - (vec31.y * 0.5 + 0.5)) * height
                }
                : null;
    }

    static void hud(long l, float f, float g, Runnable runnable) {
        long m = vg;
        float h = width;
        float i = height;
        lastVg = l;
        vg = l;
        width = f;
        height = g;
        saves = 0;
        NanoVG.nvgSave(l);

        try {
            runnable.run();
        } finally {
            while (saves-- > 0) {
                NanoVG.nvgRestore(l);
            }

            saves = 0;
            NanoVG.nvgRestore(l);
            vg = m;
            width = h;
            height = i;
        }
    }

    static void world(PoseStack poseStack, Runnable runnable) {
        pose = poseStack;

        try {
            runnable.run();
        } finally {
            pose = null;

            try {
                Gfx.flush();
            } catch (Throwable throwable) {
                Gfx.drop();
                Clarity.LOGGER.debug("[Clarity] Script models failed", throwable);
            }
        }
    }

    private static void saved(Consumer<Long> consumer) {
        vg();
        if (saves >= 24) {
            throw new LuaError("Too many draw.push calls without draw.pop");
        }

        saves++;
        NanoVG.nvgSave(vg);
        consumer.accept(vg);
    }

    static void register() {
        Api.lib("draw", "Draws on the screen in the \"hud\" event or in module:hud. The size is the same on every screen, about 1600 by 900.");
        Api.fn(
                "draw",
                "rect(x: number, y: number, width: number, height: number, color: Color, radius: number?)",
                "A filled box.",
                args -> {
                    vg();
                    float f = args.f();
                    float g = args.f();
                    float h = args.f();
                    float i = args.f();
                    int j = args.color();
                    ClarityDraw.fillRRect(vg, f, g, h, i, Math.max(0.0F, args.f(0.0)), j);
                    return 0;
                });
        Api.fn(
                "draw",
                "gradient(x: number, y: number, width: number, height: number, from: Color, to: Color, radius: number?, vertical: boolean?)",
                "A box that fades between two colors.",
                args -> {
                    vg();
                    float f = args.f();
                    float g = args.f();
                    float h = args.f();
                    float i = args.f();
                    int j = args.color();
                    int k = args.color();
                    float l = Math.max(0.0F, args.f(0.0));
                    boolean bl = args.bool(false);
                    ClarityDraw.fillRRectLinear(
                            vg, f, g, h, i, l, f, g, bl ? f : f + h, bl ? g + i : g, j, k);
                    return 0;
                });
        Api.fn(
                "draw",
                "outline(x: number, y: number, width: number, height: number, color: Color, radius: number?, thickness: number?)",
                "The edge of a box.",
                args -> {
                    vg();
                    float f = args.f();
                    float g = args.f();
                    float h = args.f();
                    float i = args.f();
                    int j = args.color();
                    float k = Math.max(0.0F, args.f(0.0));
                    ClarityDraw.strokeRRect(vg, f, g, h, i, k, Math.max(0.1F, args.f(1.0)), j);
                    return 0;
                });
        Api.fn(
                "draw",
                "shadow(x: number, y: number, width: number, height: number, color: Color, radius: number?, blur: number?)",
                "A soft shadow or glow behind a box.",
                args -> {
                    vg();
                    float f = args.f();
                    float g = args.f();
                    float h = args.f();
                    float i = args.f();
                    int j = args.color();
                    float k = Math.max(0.0F, args.f(0.0));
                    soft(f, g, h, i, k, Math.max(1.0F, Math.min(200.0F, args.f(16.0))), j);
                    return 0;
                });
        Api.fn(
                "draw",
                "circle(x: number, y: number, radius: number, color: Color)",
                "A filled circle.",
                args -> {
                    vg();
                    float f = args.f();
                    float g = args.f();
                    float h = args.f();
                    NanoVG.nvgBeginPath(vg);
                    NanoVG.nvgCircle(vg, f, g, h);
                    fill(args.color());
                    return 0;
                });
        Api.fn(
                "draw",
                "arc(x: number, y: number, radius: number, from: number, to: number, color: Color, thickness: number?)",
                "Part of a ring. Angles are in degrees and 0 is at the top.",
                args -> {
                    vg();
                    float f = args.f();
                    float g = args.f();
                    float h = args.f();
                    double d = Math.toRadians(args.num() - 90.0);
                    double e = Math.toRadians(args.num() - 90.0);
                    int i = args.color();
                    NanoVG.nvgBeginPath(vg);
                    NanoVG.nvgArc(
                            vg, f, g, Math.max(0.1F, h), (float) d, (float) e, e >= d ? 2 : 1);
                    stroke(i, args.f(2.0));
                    return 0;
                });
        Api.fn(
                "draw",
                "line(x1: number, y1: number, x2: number, y2: number, color: Color, thickness: number?)",
                "A line.",
                args -> {
                    vg();
                    float f = args.f();
                    float g = args.f();
                    float h = args.f();
                    float i = args.f();
                    int j = args.color();
                    NanoVG.nvgBeginPath(vg);
                    NanoVG.nvgMoveTo(vg, f, g);
                    NanoVG.nvgLineTo(vg, h, i);
                    stroke(j, args.f(1.0));
                    return 0;
                });
        Api.fn(
                "draw",
                "shape(points: {number}, color: Color)",
                "A filled shape from a list of points.",
                args -> {
                    path(args);
                    NanoVG.nvgClosePath(vg);
                    fill(args.color());
                    return 0;
                });
        Api.fn(
                "draw",
                "path(points: {number}, color: Color, thickness: number?, closed: boolean?)",
                "Lines through a list of points.",
                args -> {
                    path(args);
                    int i = args.color();
                    float f = args.f(1.0);
                    if (args.bool(false)) {
                        NanoVG.nvgClosePath(vg);
                    }

                    stroke(i, f);
                    return 0;
                });
        Api.fn(
                "draw",
                "text(text: string, x: number, y: number, size: number, color: Color, align: string?, font: string?)",
                "Text. Align is like \"left top\", \"center middle\" or \"right bottom\". Fonts are regular, medium, bold or a name from the menu.",
                args -> {
                    vg();
                    String string = args.show();
                    float f = args.f();
                    float g = args.f();
                    float h = Math.max(1.0F, Math.min(300.0F, args.f()));
                    int i = args.color();
                    int j = align(args.str("left top"));
                    ClarityDraw.text(
                            vg,
                            face(args.str(null)),
                            h,
                            0.0F,
                            i,
                            j,
                            f,
                            g,
                            string.length() > 1000 ? string.substring(0, 1000) : string);
                    return 0;
                });
        Api.fn(
                "draw",
                "textWidth(text: string, size: number, font: string?): number",
                "How wide text is.",
                args -> {
                    vg();
                    String string = args.show();
                    float f = Math.max(1.0F, Math.min(300.0F, args.f()));
                    return args.out(
                            ClarityDraw.textWidth(
                                    vg,
                                    face(args.str(null)),
                                    f,
                                    0.0F,
                                    string.length() > 1000 ? string.substring(0, 1000) : string));
                });
        Api.fn(
                "draw",
                "toScreen(pos: vector): (number?, number?)",
                "Where a world position is on the screen. Nothing if it is behind you. Use it in the \"hud\" event.",
                args -> {
                    vg();
                    double[] d = screen(args.vec());
                    if (d == null) {
                        return 0;
                    }

                    args.out(d[0]);
                    args.out(d[1]);
                    return 2;
                });
        Api.fn(
                "draw",
                "size(): (number, number)",
                "The width and height you can draw in.",
                args -> {
                    vg();
                    args.out(width);
                    args.out(height);
                    return 2;
                });
        Api.fn(
                "draw",
                "push()",
                "Remembers the position, scale, turn and alpha. Undo them with draw.pop.",
                args -> {
                    saved(long_ -> {});
                    return 0;
                });
        Api.fn(
                "draw",
                "pop()",
                "Goes back to the last draw.push.",
                args -> {
                    vg();
                    if (saves <= 0) {
                        throw new LuaError("draw.pop without draw.push");
                    }

                    saves--;
                    NanoVG.nvgRestore(vg);
                    return 0;
                });
        Api.fn(
                "draw",
                "move(x: number, y: number)",
                "Moves everything you draw next.",
                args -> {
                    NanoVG.nvgTranslate(vg(), args.f(), args.f());
                    return 0;
                });
        Api.fn(
                "draw",
                "scale(x: number, y: number?)",
                "Scales everything you draw next.",
                args -> {
                    float f = args.f();
                    NanoVG.nvgScale(vg(), f, args.f(f));
                    return 0;
                });
        Api.fn(
                "draw",
                "rotate(degrees: number)",
                "Turns everything you draw next.",
                args -> {
                    NanoVG.nvgRotate(vg(), (float) Math.toRadians(args.num()));
                    return 0;
                });
        Api.fn(
                "draw",
                "fade(alpha: number)",
                "Makes everything you draw next see through, from 0 to 1.",
                args -> {
                    NanoVG.nvgGlobalAlpha(vg(), Math.max(0.0F, Math.min(1.0F, args.f())));
                    return 0;
                });
        Api.fn(
                "draw",
                "clip(x: number, y: number, width: number, height: number)",
                "Only shows what you draw next inside this box.",
                args -> {
                    NanoVG.nvgIntersectScissor(vg(), args.f(), args.f(), args.f(), args.f());
                    return 0;
                });
        Api.lib("draw3d", "Draws in the world in the \"world\" event.");
        Api.fn(
                "draw3d",
                "box(target: Entity | vector, to: vector?, color: Color, thickness: number?, throughWalls: boolean?)",
                "The edges of a box around an entity, a block or between two positions.",
                args -> {
                    pose();
                    AABB aABB = box(args);
                    if (!args.more()) {
                        args.at++;
                    }

                    int i = args.color();
                    float f = args.f(2.0);
                    double[] d = edges(aABB);
                    int[] j = new int[12];
                    Arrays.fill(j, i);
                    ClarityRenderUtils.drawLineList(
                            pose, d, j, 12, Math.max(0.5F, Math.min(20.0F, f)), args.bool(true));
                    return 0;
                });
        Api.fn(
                "draw3d",
                "fill(target: Entity | vector, to: vector?, color: Color, throughWalls: boolean?)",
                "A filled box around an entity, a block or between two positions.",
                args -> {
                    pose();
                    AABB aABB = box(args);
                    if (!args.more()) {
                        args.at++;
                    }

                    int i = args.color();
                    ClarityRenderUtils.drawFilledBoxes(pose, List.of(aABB), i, args.bool(true));
                    return 0;
                });
        Api.fn(
                "draw3d",
                "line(from: vector, to: vector, color: Color, thickness: number?, throughWalls: boolean?)",
                "A line between two positions.",
                args -> {
                    pose();
                    Vec3 vec3 = args.vec();
                    Vec3 vec31 = args.vec();
                    int i = args.color();
                    float f = Math.max(0.5F, Math.min(20.0F, args.f(2.0)));
                    ClarityRenderUtils.drawWorldLine(pose, vec3, vec31, i, f, args.bool(true));
                    return 0;
                });
        Api.fn(
                "draw3d",
                "path(points: {vector}, color: Color, thickness: number?, throughWalls: boolean?)",
                "Lines through a list of positions. Faster than many lines.",
                args -> {
                    pose();
                    if (args.any() instanceof List list
                            && list.size() >= 2
                            && list.size() <= 5000) {
                        int l = args.color();
                        int i = list.size() - 1;
                        float f = Math.max(0.5F, Math.min(20.0F, args.f(2.0)));
                        double[] d = new double[i * 6];
                        int[] j = new int[i];

                        for (int k = 0; k < i; k++) {
                            if (!(list.get(k) instanceof Vec3 vec3)
                                    || !(list.get(k + 1) instanceof Vec3 vec31)) {
                                throw new LuaError("The points should be positions");
                            }

                            put(d, k, vec3.x, vec3.y, vec3.z, vec31.x, vec31.y, vec31.z);
                            j[k] = l;
                        }

                        ClarityRenderUtils.drawLineList(pose, d, j, i, f, args.bool(true));
                        return 0;
                    } else {
                        throw new LuaError("The points should be a list of 2 to 5000 positions");
                    }
                });
        Api.fn(
                "draw3d",
                "tracer(target: Entity | vector, color: Color, thickness: number?)",
                "A line from your crosshair to a target.",
                args -> {
                    pose();
                    Entity entity = args.entityOrNull();
                    Vec3 vec3;
                    if (entity != null) {
                        args.at++;
                        vec3 = Types.smooth(entity).add(0.0, entity.getBbHeight() / 2.0F, 0.0);
                    } else {
                        vec3 = args.vec();
                    }

                    int i = args.color();
                    ClarityRenderUtils.drawTracer(
                            pose, 0.0F, vec3, i, Math.max(0.5F, Math.min(20.0F, args.f(2.0))));
                    return 0;
                });
        Api.fn(
                "draw3d",
                "ring(center: vector, radius: number, color: Color, thickness: number?, throughWalls: boolean?)",
                "A flat circle.",
                args -> {
                    pose();
                    Vec3 vec3 = args.vec();
                    double d = Math.max(0.01, Math.min(500.0, args.num()));
                    int i = args.color();
                    byte b = 64;
                    float f = Math.max(0.5F, Math.min(20.0F, args.f(2.0)));
                    double[] e = new double[b * 6];
                    int[] j = new int[b];

                    for (int k = 0; k < b; k++) {
                        double g = (Math.PI * 2) * k / b;
                        double h = (Math.PI * 2) * (k + 1) / b;
                        put(
                                e,
                                k,
                                vec3.x + Math.cos(g) * d,
                                vec3.y,
                                vec3.z + Math.sin(g) * d,
                                vec3.x + Math.cos(h) * d,
                                vec3.y,
                                vec3.z + Math.sin(h) * d);
                        j[k] = i;
                    }

                    ClarityRenderUtils.drawLineList(pose, e, j, b, f, args.bool(true));
                    return 0;
                });
    }

    private static void put(double[] d, int i, double... e) {
        System.arraycopy(e, 0, d, i * 6, 6);
    }

    private static double[] edges(AABB aABB) {
        double[] d = new double[72];
        double[] e = new double[] {aABB.minX, aABB.maxX};
        double[] f = new double[] {aABB.minY, aABB.maxY};
        double[] g = new double[] {aABB.minZ, aABB.maxZ};
        int i = 0;

        for (int j = 0; j < 2; j++) {
            for (int k = 0; k < 2; k++) {
                put(d, i++, e[0], f[j], g[k], e[1], f[j], g[k]);
                put(d, i++, e[j], f[0], g[k], e[j], f[1], g[k]);
                put(d, i++, e[j], f[k], g[0], e[j], f[k], g[1]);
            }
        }

        return d;
    }
}
