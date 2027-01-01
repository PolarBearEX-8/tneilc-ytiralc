package dev.clarity.clickgui;

import java.nio.charset.StandardCharsets;
import java.util.List;

final class Icons {
    private Icons() {}

    private static String alias(String string) {
        return switch (string) {
            case "Messages", "Chat" ->
                    "chat";
            default -> string;
        };
    }

    static void draw(Canvas canvas, String string, float f, float g, float h, int i) {
        List<IconPaths.Part> list = IconPaths.get(alias(string));
        if (list != null && !list.isEmpty()) {
            float j = h / 24.0F;
            float k = Math.max(1.2F, h * 0.11F) * 0.82F;

            for (IconPaths.Part part : list) {
                float[] l = part.pts();
                float[] m = new float[l.length];

                for (int b = 0; b + 1 < l.length; b += 2) {
                    m[b] = f + (l[b] - 12.0F) * j;
                    m[b + 1] = g + (l[b + 1] - 12.0F) * j;
                }

                if (part.fill()) {
                    canvas.fillPoly(m, i);
                } else {
                    canvas.strokeLines(m, part.closed(), k, i);
                }
            }
        } else {
            drawOld(canvas, string, f, g, h, i);
        }
    }

    private static void drawOld(Canvas canvas, String string, float f, float g, float h, int i) {
        float j = Math.max(1.2F, h * 0.11F);
        switch (string) {
            case "Combat":
                canvas.ring(f, g, h * 0.36F, j, i);
                canvas.line(f - h * 0.5F, g, f - h * 0.18F, g, j, i);
                canvas.line(f + h * 0.18F, g, f + h * 0.5F, g, j, i);
                canvas.line(f, g - h * 0.5F, f, g - h * 0.18F, j, i);
                canvas.line(f, g + h * 0.18F, f, g + h * 0.5F, j, i);
                canvas.circle(f, g, h * 0.07F, i);
                break;
            case "Utility":
                canvas.ring(f, g, h * 0.22F, j, i);

                for (int x = 0; x < 8; x++) {
                    double e = x * Math.PI / 4.0;
                    canvas.line(
                            f + (float) Math.cos(e) * h * 0.3F,
                            g + (float) Math.sin(e) * h * 0.3F,
                            f + (float) Math.cos(e) * h * 0.44F,
                            g + (float) Math.sin(e) * h * 0.44F,
                            j * 1.3F,
                            i);
                }
                break;
            case "Movement":
                for (int w = 0; w < 2; w++) {
                    float z = (w - 0.5F) * h * 0.28F;
                    canvas.line(f + z - h * 0.14F, g - h * 0.3F, f + z + h * 0.14F, g, j, i);
                    canvas.line(f + z + h * 0.14F, g, f + z - h * 0.14F, g + h * 0.3F, j, i);
                }
                break;
            case "Visual":
                canvas.arc(f, g + h * 0.32F, h * 0.48F, -2.576106F, -0.56548667F, j, i);
                canvas.arc(f, g - h * 0.32F, h * 0.48F, 0.56548667F, 2.576106F, j, i);
                canvas.circle(f, g, h * 0.14F, i);
                break;
            case "HUD":
                canvas.stroke(f - h * 0.4F, g - h * 0.3F, h * 0.8F, h * 0.6F, h * 0.1F, j, i);
                canvas.line(
                        f - h * 0.24F, g + h * 0.14F, f + h * 0.24F, g + h * 0.14F, j * 1.2F, i);
                canvas.rect(
                        f - h * 0.26F,
                        g - h * 0.18F,
                        h * 0.2F,
                        h * 0.1F,
                        h * 0.03F,
                        Theme.a(i, 0.75F));
                break;
            case "Themes":
                canvas.circle(f - h * 0.18F, g - h * 0.12F, h * 0.13F, i);
                canvas.circle(f + h * 0.18F, g - h * 0.12F, h * 0.13F, Theme.a(i, 0.7F));
                canvas.circle(f, g + h * 0.2F, h * 0.13F, Theme.a(i, 0.45F));
                break;
            case "Profiles":
                canvas.stroke(f - h * 0.32F, g - h * 0.28F, h * 0.64F, h * 0.22F, h * 0.06F, j, i);
                canvas.stroke(
                        f - h * 0.32F,
                        g - h * 0.02F,
                        h * 0.64F,
                        h * 0.22F,
                        h * 0.06F,
                        j,
                        Theme.a(i, 0.75F));
                canvas.stroke(
                        f - h * 0.32F,
                        g + h * 0.24F,
                        h * 0.64F,
                        h * 0.08F,
                        h * 0.04F,
                        j,
                        Theme.a(i, 0.5F));
                break;
            case "Binds":
                canvas.stroke(f - h * 0.36F, g - h * 0.3F, h * 0.72F, h * 0.6F, h * 0.12F, j, i);
                canvas.line(f - h * 0.16F, g + h * 0.1F, f + h * 0.16F, g + h * 0.1F, j, i);
                break;
            case "Friends":
                canvas.ring(f - h * 0.14F, g - h * 0.16F, h * 0.13F, j, i);
                canvas.arc(f - h * 0.14F, g + h * 0.34F, h * 0.24F, (float) -Math.PI, 0.0F, j, i);
                canvas.ring(f + h * 0.2F, g - h * 0.1F, h * 0.1F, j, Theme.a(i, 0.7F));
                canvas.arc(
                        f + h * 0.2F,
                        g + h * 0.34F,
                        h * 0.19F,
                        -1.9477874F,
                        0.0F,
                        j,
                        Theme.a(i, 0.7F));
                break;
            case "star":
                float v = h * 0.42F;
                float y = h * 0.18F;
                float m = 0.0F;
                float n = 0.0F;

                for (int o = 0; o <= 10; o++) {
                    double d = (-Math.PI / 2) + o * Math.PI / 5.0;
                    float p = o % 2 == 0 ? v : y;
                    float q = f + (float) Math.cos(d) * p;
                    float r = g + (float) Math.sin(d) * p;
                    if (o > 0) {
                        canvas.line(m, n, q, r, j, i);
                    }

                    m = q;
                    n = r;
                }
                break;
            case "GUI", "Client":
                for (int u = -1; u <= 1; u++) {
                    float l = g + u * h * 0.24F;
                    canvas.line(f - h * 0.36F, l, f + h * 0.36F, l, j, Theme.a(i, 0.55F));
                    canvas.circle(
                            f + (u == 0 ? h * 0.14F : -h * 0.16F + u * h * 0.05F), l, h * 0.1F, i);
                }
                break;
            case "search":
                canvas.ring(f - h * 0.08F, g - h * 0.08F, h * 0.26F, j, i);
                canvas.line(
                        f + h * 0.12F, g + h * 0.12F, f + h * 0.34F, g + h * 0.34F, j * 1.2F, i);
                break;
            case "chevron":
                canvas.line(f - h * 0.12F, g - h * 0.24F, f + h * 0.12F, g, j, i);
                canvas.line(f + h * 0.12F, g, f - h * 0.12F, g + h * 0.24F, j, i);
                break;
            case "down":
                canvas.line(f - h * 0.24F, g - h * 0.1F, f, g + h * 0.14F, j, i);
                canvas.line(f, g + h * 0.14F, f + h * 0.24F, g - h * 0.1F, j, i);
                break;
            case "close":
                canvas.line(f - h * 0.22F, g - h * 0.22F, f + h * 0.22F, g + h * 0.22F, j, i);
                canvas.line(f + h * 0.22F, g - h * 0.22F, f - h * 0.22F, g + h * 0.22F, j, i);
                break;
            case "check":
                canvas.line(f - h * 0.26F, g, f - h * 0.06F, g + h * 0.2F, j * 1.3F, i);
                canvas.line(f - h * 0.06F, g + h * 0.2F, f + h * 0.28F, g - h * 0.2F, j * 1.3F, i);
                break;
            case "reset":
                canvas.arc(
                        f,
                        g,
                        h * 0.3F,
                        (float) (-Math.PI * 3.0 / 5.0),
                        (float) (Math.PI * 11.0 / 10.0),
                        j,
                        i);
                canvas.line(f - h * 0.3F, g - h * 0.28F, f - h * 0.12F, g - h * 0.26F, j, i);
                break;
            case "heart":
                float t = h * 0.17F;
                canvas.circle(f - t, g - h * 0.08F, t * 1.05F, i);
                canvas.circle(f + t, g - h * 0.08F, t * 1.05F, i);
                canvas.fillPoly(
                        new float[] {
                            f - h * 0.36F,
                            g - h * 0.02F,
                            f + h * 0.36F,
                            g - h * 0.02F,
                            f,
                            g + h * 0.36F
                        },
                        i);
                break;
            case "heartOutline":
                float s = h * 0.17F;
                canvas.arc(
                        f - s,
                        g - h * 0.08F,
                        s,
                        (float) (Math.PI * 3.0 / 4.0),
                        (float) (Math.PI * 2),
                        j,
                        i);
                canvas.arc(
                        f + s,
                        g - h * 0.08F,
                        s,
                        (float) Math.PI,
                        (float) (Math.PI * 9.0 / 4.0),
                        j,
                        i);
                canvas.line(f - h * 0.33F, g + h * 0.02F, f, g + h * 0.34F, j, i);
                canvas.line(f + h * 0.33F, g + h * 0.02F, f, g + h * 0.34F, j, i);
                break;
            case "cloud":
                canvas.arc(
                        f - h * 0.16F,
                        g + h * 0.02F,
                        h * 0.17F,
                        (float) (Math.PI / 2),
                        (float) (Math.PI * 3.0 / 2.0),
                        j,
                        i);
                canvas.arc(
                        f + h * 0.02F,
                        g - h * 0.06F,
                        h * 0.22F,
                        (float) Math.PI,
                        (float) (Math.PI * 2),
                        j,
                        i);
                canvas.arc(
                        f + h * 0.22F,
                        g + h * 0.04F,
                        h * 0.15F,
                        (float) (Math.PI * 3.0 / 2.0),
                        (float) (Math.PI * 5.0 / 2.0),
                        j,
                        i);
                canvas.line(f - h * 0.16F, g + h * 0.19F, f + h * 0.22F, g + h * 0.19F, j, i);
                break;
            case "download":
                canvas.line(f, g - h * 0.32F, f, g + h * 0.12F, j, i);
                canvas.line(f - h * 0.18F, g - h * 0.04F, f, g + h * 0.14F, j, i);
                canvas.line(f + h * 0.18F, g - h * 0.04F, f, g + h * 0.14F, j, i);
                canvas.line(f - h * 0.3F, g + h * 0.32F, f + h * 0.3F, g + h * 0.32F, j, i);
                break;
            case "upload":
                canvas.line(f, g + h * 0.14F, f, g - h * 0.3F, j, i);
                canvas.line(f - h * 0.18F, g - h * 0.12F, f, g - h * 0.3F, j, i);
                canvas.line(f + h * 0.18F, g - h * 0.12F, f, g - h * 0.3F, j, i);
                canvas.line(f - h * 0.3F, g + h * 0.32F, f + h * 0.3F, g + h * 0.32F, j, i);
                break;
            case "Configs":
                canvas.stroke(f - h * 0.3F, g - h * 0.36F, h * 0.6F, h * 0.72F, h * 0.08F, j, i);
                canvas.line(f - h * 0.16F, g - h * 0.14F, f + h * 0.16F, g - h * 0.14F, j, i);
                canvas.line(f - h * 0.16F, g + h * 0.02F, f + h * 0.16F, g + h * 0.02F, j, i);
                canvas.line(f - h * 0.16F, g + h * 0.18F, f + h * 0.06F, g + h * 0.18F, j, i);
                break;
            case "send":
                float[] k =
                        new float[] {
                            f - h * 0.36F,
                            g - h * 0.32F,
                            f + h * 0.4F,
                            g,
                            f - h * 0.36F,
                            g + h * 0.32F,
                            f - h * 0.2F,
                            g
                        };
                canvas.fillPoly(k, i);
                break;
            case "plus":
                canvas.line(f - h * 0.3F, g, f + h * 0.3F, g, j * 1.25F, i);
                canvas.line(f, g - h * 0.3F, f, g + h * 0.3F, j * 1.25F, i);
                break;
            case "chat":
                canvas.stroke(f - h * 0.38F, g - h * 0.3F, h * 0.76F, h * 0.5F, h * 0.14F, j, i);
                canvas.line(f - h * 0.18F, g + h * 0.2F, f - h * 0.26F, g + h * 0.36F, j, i);
                canvas.line(f - h * 0.26F, g + h * 0.36F, f - h * 0.02F, g + h * 0.2F, j, i);
                break;
            default:
                if (!string.equals("custom")) {
                    draw(canvas, "custom", f, g, h, i);
                }
        }
    }
}
