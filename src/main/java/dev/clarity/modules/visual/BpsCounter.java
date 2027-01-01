package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;
import dev.clarity.modules.ModuleBase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

public class BpsCounter extends ModuleBase {
    public static BpsCounter INSTANCE;
    public static final int HISTORY = 200;
    private final float[] history = new float[200];
    private int head = 0;
    private int filled = 0;
    private final float[] window = new float[20];
    private int wHead = 0;
    private int wFilled = 0;
    private float bps = 0.0F;
    private float peak = 0.0F;
    private double lx = Double.NaN;
    private double ly;
    private double lz;

    public BpsCounter() {
        super("BPS", "HUD");
        INSTANCE = this;
    }

    public static boolean active() {
        return INSTANCE != null && INSTANCE.isEnabled();
    }

    @Override
    public void onEnable() {
        this.head = this.filled = this.wHead = this.wFilled = 0;
        this.bps = this.peak = 0.0F;
        this.lx = Double.NaN;
    }

    @Override
    public void onTick() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer localPlayer = minecraft.player;
        if (localPlayer == null) {
            this.lx = Double.NaN;
        } else {
            double d = localPlayer.getX();
            double e = localPlayer.getY();
            double f = localPlayer.getZ();
            float g = 0.0F;
            if (!Double.isNaN(this.lx)) {
                double h = d - this.lx;
                double j = this.vertical() ? e - this.ly : 0.0;
                double l = f - this.lz;
                g = (float) Math.sqrt(h * h + j * j + l * l);
                if (g > 10.0F) {
                    g = 0.0F;
                }
            }

            this.lx = d;
            this.ly = e;
            this.lz = f;
            float n = g * 20.0F;
            int i = Math.max(1, Math.min(20, this.smoothing()));
            this.window[this.wHead] = n;
            this.wHead = (this.wHead + 1) % 20;
            this.wFilled = Math.min(20, this.wFilled + 1);
            float o = 0.0F;
            int k = Math.min(i, this.wFilled);

            for (int p = 0; p < k; p++) {
                o += this.window[(this.wHead - 1 - p + 20) % 20];
            }

            this.bps = k == 0 ? 0.0F : o / k;
            this.history[this.head] = this.bps;
            this.head = (this.head + 1) % 200;
            this.filled = Math.min(200, this.filled + 1);
            this.peak = 0.0F;
            int q = this.graphLength();

            for (int m = 0; m < Math.min(q, this.filled); m++) {
                this.peak = Math.max(this.peak, this.history[(this.head - 1 - m + 200) % 200]);
            }
        }
    }

    public float bps() {
        return this.bps;
    }

    public float peak() {
        return this.peak;
    }

    public float sample(int i) {
        return i < this.filled ? this.history[(this.head - 1 - i + 200) % 200] : 0.0F;
    }

    public int samples() {
        return this.filled;
    }

    public boolean graph() {
        return (Boolean) this.getSetting("Graph", true);
    }

    public boolean vertical() {
        return (Boolean) this.getSetting("Count Vertical", false);
    }

    public int decimals() {
        return (int) clamp((Float) this.getSetting("Decimals", 1.0F), 0.0F, 3.0F);
    }

    public boolean showPeak() {
        return (Boolean) this.getSetting("Show Peak", true);
    }

    public int smoothing() {
        return Math.round(clamp((Float) this.getSetting("Smoothing", 5.0F), 1.0F, 20.0F));
    }

    public int graphLength() {
        return Math.round(clamp((Float) this.getSetting("Graph Length", 100.0F), 20.0F, 200.0F));
    }

    public float graphWidth() {
        return clamp((Float) this.getSetting("Graph Width", 120.0F), 40.0F, 320.0F);
    }

    public float graphHeight() {
        return clamp((Float) this.getSetting("Graph Height", 34.0F), 10.0F, 120.0F);
    }

    public boolean showLabel() {
        return (Boolean) this.getSetting("Show Label", true);
    }

    public String labelText() {
        return (String) this.getSetting("Label Text", "BPS");
    }

    public String unit() {
        return (String) this.getSetting("Unit", "b/s");
    }

    public float valueSize() {
        return clamp((Float) this.getSetting("Value Size", 13.0F), 9.0F, 24.0F);
    }

    public boolean graphFill() {
        return (Boolean) this.getSetting("Graph Fill", true);
    }

    public float lineWidth() {
        return clamp((Float) this.getSetting("Line Width", 1.4F), 0.5F, 4.0F);
    }

    public boolean sprintGuide() {
        return (Boolean) this.getSetting("Sprint Guide", true);
    }

    public String graphColor() {
        return (String) this.getSetting("Graph Color", "Accent");
    }

    public String anchor() {
        return (String) this.getSetting("Anchor", "Top Left");
    }

    public int offsetX() {
        return (int) ((Float) this.getSetting("X Offset", 12.0F)).floatValue();
    }

    public int offsetY() {
        return (int) ((Float) this.getSetting("Y Offset", 120.0F)).floatValue();
    }

    private static float clamp(float f, float g, float h) {
        return f < g ? g : (f > h ? h : f);
    }
}
