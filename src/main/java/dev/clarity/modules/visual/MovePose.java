package dev.clarity.modules.visual;

import java.nio.charset.StandardCharsets;

public final class MovePose {
    public static final int HEAD = 0;
    public static final int BODY = 1;
    public static final int RARM = 2;
    public static final int LARM = 3;
    public static final int RLEG = 4;
    public static final int LLEG = 5;
    public final float[] x = new float[6];
    public final float[] y = new float[6];
    public final float[] z = new float[6];
    public final float[] xr = new float[6];
    public final float[] yr = new float[6];
    public final float[] zr = new float[6];
    public static final String[] STYLES =
            new String[] {
                "Natural",
                "Athletic",
                "Relaxed",
                "Confident",
                "Ninja",
                "Levitate",
                "Zombie",
                "Robot",
                "Swagger"
            };

    public static String style(String string) {
        for (String string1 : STYLES) {
            if (string1.equals(string)) {
                return string1;
            }
        }

        return "Natural";
    }

    public void vanilla(MovePose.In in, float f, float g) {
        this.set(0, 0.0F, 0.0F, 0.0F);
        this.set(1, 0.0F, 0.0F, 0.0F);
        this.set(2, -5.0F, 2.0F, 0.0F);
        this.set(3, 5.0F, 2.0F, 0.0F);
        this.set(4, -1.9F, 12.0F, 0.0F);
        this.set(5, 1.9F, 12.0F, 0.0F);

        for (int i = 0; i < 6; i++) {
            this.xr[i] = this.yr[i] = this.zr[i] = 0.0F;
        }

        this.xr[0] = g;
        this.yr[0] = f;
        float h = (float) Math.cos(in.pos * 0.6662F);
        this.xr[2] = -h * in.spd;
        this.xr[3] = h * in.spd;
        this.xr[4] = h * 1.4F * in.spd;
        this.xr[5] = -h * 1.4F * in.spd;
        this.yr[4] = 0.005F;
        this.yr[5] = -0.005F;
        this.zr[4] = 0.005F;
        this.zr[5] = -0.005F;
        if (in.crouching) {
            this.xr[1] = 0.5F;
            this.xr[2] = this.xr[2] + 0.4F;
            this.xr[3] = this.xr[3] + 0.4F;
            this.z[4] = 4.0F;
            this.z[5] = 4.0F;
            this.y[4] = 12.2F;
            this.y[5] = 12.2F;
            this.y[0] = 4.2F;
            this.y[1] = 3.2F;
            this.y[2] = 5.2F;
            this.y[3] = 5.2F;
        }

        this.zr[2] = this.zr[2] + ((float) Math.cos(in.age * 0.09F) * 0.05F + 0.05F);
        this.zr[3] = this.zr[3] - ((float) Math.cos(in.age * 0.09F) * 0.05F + 0.05F);
        this.xr[2] = this.xr[2] + (float) Math.sin(in.age * 0.067F) * 0.05F;
        this.xr[3] = this.xr[3] - (float) Math.sin(in.age * 0.067F) * 0.05F;
    }

    private void set(int i, float f, float g, float h) {
        this.x[i] = f;
        this.y[i] = g;
        this.z[i] = h;
    }

    public MovePose copy() {
        MovePose movePose1 = new MovePose();
        System.arraycopy(this.x, 0, movePose1.x, 0, 6);
        System.arraycopy(this.y, 0, movePose1.y, 0, 6);
        System.arraycopy(this.z, 0, movePose1.z, 0, 6);
        System.arraycopy(this.xr, 0, movePose1.xr, 0, 6);
        System.arraycopy(this.yr, 0, movePose1.yr, 0, 6);
        System.arraycopy(this.zr, 0, movePose1.zr, 0, 6);
        return movePose1;
    }

    public void apply(String string, MovePose.In in, float f) {
        if (!(f <= 0.0F)) {
            MovePose movePose1 = this.copy();
            float g = (float) Math.cos(in.pos * 0.6662F);
            float h = Math.abs((float) Math.sin(in.pos * 0.6662F));
            float i = in.spd;
            switch (string) {
                case "Athletic":
                    this.athletic(in, g, h, i);
                    break;
                case "Relaxed":
                    this.relaxed(in, g, h, i);
                    break;
                case "Confident":
                    this.confident(in, g, h, i);
                    break;
                case "Ninja":
                    this.ninja(in, g, i);
                    break;
                case "Levitate":
                    this.levitate(in, i);
                    break;
                case "Zombie":
                    this.zombie(in, g, i);
                    break;
                case "Robot":
                    this.robot(in, i);
                    break;
                case "Swagger":
                    this.swagger(in, g, i);
                    break;
                default:
                    this.natural(in, g, h, i);
            }

            boolean bl =
                    string.equals("Natural")
                            || string.equals("Athletic")
                            || string.equals("Relaxed")
                            || string.equals("Confident");
            if (bl && in.crouching) {
                this.xr[2] = this.xr[2] + 0.4F;
                this.xr[3] = this.xr[3] + 0.4F;
            }

            this.climb(in);
            if (!in.armsFree) {
                for (int l = 2; l <= 3; l++) {
                    this.xr[l] = movePose1.xr[l];
                    this.yr[l] = movePose1.yr[l];
                    this.zr[l] = movePose1.zr[l];
                }
            }

            if (in.settle && in.dip > 0.001F && !in.crouching) {
                this.crouchShape(Math.min(0.4F, in.dip * 0.9F));
            }

            if (in.turnLean && !in.crouching) {
                float m = Math.min(1.0F, i * 1.4F);
                float j =
                        -clamp(in.yawRate * 0.0011F * m, -0.13F, 0.13F)
                                - clamp(in.lateral * 0.045F, -0.11F, 0.11F);
                j *= 1.0F - in.climb;
                if (Math.abs(j) > 1.0E-4F) {
                    this.roll(j);
                }

                float k =
                        clamp(in.accel * 0.012F, -0.06F, 0.09F)
                                * (1.0F - in.air)
                                * (1.0F - in.climb);
                if (Math.abs(k) > 1.0E-4F) {
                    this.pitch(k);
                }
            }

            if (f < 1.0F) {
                this.blend(movePose1, f);
            }
        }
    }

    private void natural(MovePose.In in, float f, float g, float h) {
        float i = (0.88F + 0.14F * in.sprint) * h;
        this.xr[4] = f * i;
        this.xr[5] = -f * i;
        float j = (float) Math.cos(in.pos * 0.6662F - 0.32F);
        float k = (0.62F + 0.24F * in.sprint) * h;
        this.xr[2] = -j * k + idleX(in, 1.0F) + 0.06F * in.sprint * h;
        this.xr[3] = j * k + idleX(in, -1.0F) + 0.06F * in.sprint * h;
        this.zr[2] = 0.05F + 0.035F * h + idleZ(in);
        this.zr[3] = -0.05F - 0.035F * h - idleZ(in);
        this.yr[1] = 0.05F * f * h;
        if (!in.crouching) {
            this.leanRigid(0.035F * h + 0.09F * in.sprint * h);
        }

        if (in.bounce) {
            this.bob(-0.45F * g * h);
        }

        this.airPose(in, -0.45F, -0.1F, -0.25F);
    }

    private void athletic(MovePose.In in, float f, float g, float h) {
        float i = (0.95F + 0.2F * in.sprint) * h;
        this.xr[4] = f * i;
        this.xr[5] = -f * i;
        float j = (float) Math.cos(in.pos * 0.6662F - 0.22F);
        float k = (0.7F + 0.3F * in.sprint) * h;
        this.xr[2] = -j * k + 0.12F * h + idleX(in, 1.0F);
        this.xr[3] = j * k + 0.12F * h + idleX(in, -1.0F);
        this.zr[2] = 0.025F + idleZ(in) * 0.5F;
        this.zr[3] = -0.025F - idleZ(in) * 0.5F;
        this.yr[1] = 0.09F * f * h;
        this.yr[0] = this.yr[0] - 0.04F * f * h;
        if (!in.crouching) {
            this.leanRigid((0.06F + 0.16F * in.sprint) * h);
        }

        if (in.bounce) {
            this.bob(-(0.4F + 0.45F * in.sprint) * g * h);
        }

        this.airPose(in, -0.75F, -0.15F, -0.55F);
    }

    private void relaxed(MovePose.In in, float f, float g, float h) {
        float i = 0.72F * h;
        this.xr[4] = f * i;
        this.xr[5] = -f * i;
        float j = (float) Math.cos(in.pos * 0.6662F - 0.45F);
        float k = 0.36F * h;
        this.xr[2] = -j * k + idleX(in, 1.0F) * 1.3F;
        this.xr[3] = j * k + idleX(in, -1.0F) * 1.3F;
        this.zr[2] = 0.09F + idleZ(in) * 1.3F;
        this.zr[3] = -0.09F - idleZ(in) * 1.3F;
        float l = (float) Math.sin(in.pos * 0.6662F) * h;
        this.roll(0.03F * l);
        this.zr[0] = this.zr[0] - 0.03F * l;
        this.yr[1] = 0.035F * f * h;
        if (in.bounce) {
            this.bob(-0.3F * g * h);
        }

        this.airPose(in, -0.35F, -0.05F, -0.15F);
    }

    private void confident(MovePose.In in, float f, float g, float h) {
        float i = (0.86F + 0.16F * in.sprint) * h;
        this.xr[4] = f * i;
        this.xr[5] = -f * i;
        float j = (float) Math.cos(in.pos * 0.6662F - 0.3F);
        float k = (0.72F + 0.22F * in.sprint) * h;
        this.xr[2] = -j * k + idleX(in, 1.0F);
        this.xr[3] = j * k + idleX(in, -1.0F);
        this.zr[2] = 0.13F + 0.04F * h + idleZ(in);
        this.zr[3] = -0.13F - 0.04F * h - idleZ(in);
        this.yr[1] = 0.11F * f * h;
        this.yr[0] = this.yr[0] - 0.06F * f * h;
        if (!in.crouching) {
            this.xr[1] = this.xr[1] - 0.05F * (1.0F - in.sprint);
            this.leanRigid(0.08F * in.sprint * h);
        }

        if (in.bounce) {
            this.bob(-0.4F * g * h);
        }

        this.airPose(in, -0.5F, -0.1F, -0.3F);
    }

    private void airPose(MovePose.In in, float f, float g, float h) {
        if (!(in.air <= 0.001F)) {
            float i = in.air;
            float j = in.fall;
            this.xr[4] = mix(this.xr[4], mix(f, g, j), i);
            this.xr[5] = mix(this.xr[5], mix(f * 0.35F, g * 0.5F + 0.1F, j), i);
            this.xr[2] = mix(this.xr[2], mix(h, 0.15F, j), i);
            this.xr[3] = mix(this.xr[3], mix(h * 0.6F, 0.15F, j), i);
            this.zr[2] = mix(this.zr[2], 0.16F + 0.2F * j, i);
            this.zr[3] = mix(this.zr[3], -0.16F - 0.2F * j, i);
        }
    }

    private void ninja(MovePose.In in, float f, float g) {
        float h = in.crouching ? 0.0F : (0.1F + 0.32F * in.sprint) * g * (1.0F - in.climb);
        float i = 0.25F + 1.05F * in.sprint * g;
        this.xr[2] = i + f * 0.15F * g;
        this.xr[3] = i - f * 0.15F * g;
        this.zr[2] = 0.1F + 0.12F * in.sprint;
        this.zr[3] = -0.1F - 0.12F * in.sprint;
        this.xr[4] = f * (1.2F + 0.5F * in.sprint) * g;
        this.xr[5] = -f * (1.2F + 0.5F * in.sprint) * g;
        this.xr[4] = mix(this.xr[4], mix(-1.15F, -0.35F, in.fall), in.air);
        this.xr[5] = mix(this.xr[5], mix(-0.35F, 0.25F, in.fall), in.air);
        this.xr[2] = mix(this.xr[2], 1.35F, in.air);
        this.xr[3] = mix(this.xr[3], 1.35F, in.air);
        this.zr[2] = mix(this.zr[2], 0.3F, in.air);
        this.zr[3] = mix(this.zr[3], -0.3F, in.air);
        this.crouchShape(h);
    }

    private void levitate(MovePose.In in, float f) {
        float g = (float) Math.sin(in.age * 0.08F);
        if (!in.crouching) {
            this.crouchShape(0.12F * f);
        }

        this.xr[4] = 0.14F + 0.28F * f + 0.05F * g;
        this.xr[5] = 0.2F + 0.28F * f - 0.05F * g;
        this.zr[4] = 0.035F;
        this.zr[5] = -0.035F;
        float h = 0.22F + 0.06F * (float) Math.sin(in.age * 0.1F) + 0.35F * in.air;
        this.zr[2] = h;
        this.zr[3] = -h;
        this.xr[2] = 0.08F * f + 0.05F * g;
        this.xr[3] = 0.08F * f - 0.05F * g;
        this.bob(-1.3F - g * 1.1F);
    }

    private void zombie(MovePose.In in, float f, float g) {
        float h = (float) Math.sin(in.age * 0.067F) * 0.05F;
        this.xr[2] = mix(-1.45F + h + f * 0.05F * g, -2.0F, in.air);
        this.xr[3] = mix(-1.45F - h - f * 0.05F * g, -2.0F, in.air);
        this.zr[2] = -0.06F;
        this.zr[3] = 0.06F;
        this.xr[4] = f * 0.7F * g;
        this.xr[5] = -f * 0.7F * g;
        this.zr[0] = (float) Math.sin(in.age * 0.05F) * 0.12F;
    }

    private void robot(MovePose.In in, float f) {
        float g = Math.signum((float) Math.sin(in.pos * 0.6662F)) * Math.min(1.0F, f * 3.0F);
        this.xr[2] = mix(-0.55F * g, -3.05F, in.air);
        this.xr[3] = mix(0.55F * g, -3.05F, in.air);
        this.xr[4] = mix(0.5F * g, 0.0F, in.air);
        this.xr[5] = mix(-0.5F * g, 0.0F, in.air);
        this.zr[2] = 0.0F;
        this.zr[3] = 0.0F;
        this.yr[0] = Math.round(this.yr[0] / 0.3927F) * 0.3927F;
    }

    private void swagger(MovePose.In in, float f, float g) {
        float h = (1.0F + 0.3F * in.sprint) * g;
        this.xr[2] = mix(f * h, -0.6F, in.air);
        this.xr[3] = mix(-f * h, 0.6F, in.air);
        this.zr[2] = 0.15F + 0.12F * Math.abs(f) * g;
        this.zr[3] = -0.15F - 0.12F * Math.abs(f) * g;
        this.xr[4] = -f * 1.1F * g;
        this.xr[5] = f * 1.1F * g;
        this.zr[1] = 0.07F * f * g;
        this.yr[1] = 0.14F * f * g;
        this.zr[0] = -0.05F * f * g;
    }

    private void climb(MovePose.In in) {
        if (!(in.climb <= 0.001F)) {
            float f = (float) Math.sin(in.age * 0.45F);
            float g = in.climb;
            this.xr[2] = mix(this.xr[2], -2.55F + 0.45F * f, g);
            this.xr[3] = mix(this.xr[3], -2.55F - 0.45F * f, g);
            this.zr[2] = mix(this.zr[2], 0.12F, g);
            this.zr[3] = mix(this.zr[3], -0.12F, g);
            this.xr[4] = mix(this.xr[4], -0.55F - 0.45F * f, g);
            this.xr[5] = mix(this.xr[5], -0.55F + 0.45F * f, g);
        }
    }

    private static float idleX(MovePose.In in, float f) {
        return f * (float) Math.sin(in.age * 0.067F) * 0.035F;
    }

    private static float idleZ(MovePose.In in) {
        return (float) Math.cos(in.age * 0.09F) * 0.03F + 0.02F;
    }

    private void bob(float f) {
        for (int i = 0; i < 6; i++) {
            this.y[i] = this.y[i] + f;
        }
    }

    public void roll(float f) {
        float g = (float) Math.cos(f);
        float h = (float) Math.sin(f);
        float i = 24.0F;

        for (int j = 0; j < 6; j++) {
            float k = this.x[j];
            float l = this.y[j] - i;
            this.x[j] = k * g - l * h;
            this.y[j] = i + k * h + l * g;
            if (j != 0) {
                this.zr[j] = this.zr[j] + f;
            }
        }
    }

    public void pitch(float f) {
        float g = (float) Math.cos(f);
        float h = (float) Math.sin(f);
        float i = 24.0F;

        for (int j = 0; j < 6; j++) {
            float k = this.y[j] - i;
            float l = this.z[j];
            this.y[j] = i + k * g - l * h;
            this.z[j] = k * h + l * g;
            if (j != 0) {
                this.xr[j] = this.xr[j] + f;
            }
        }
    }

    private void leanRigid(float f) {
        if (!(f <= 1.0E-4F)) {
            float g = (float) Math.cos(f);
            float h = (float) Math.sin(f);
            float i = 12.0F;

            for (int j : new int[] {0, 1, 2, 3}) {
                float k = this.y[j] - i;
                float l = this.z[j];
                this.y[j] = i + k * g - l * h;
                this.z[j] = k * h + l * g;
                if (j != 0) {
                    this.xr[j] = this.xr[j] + f;
                }
            }
        }
    }

    private void crouchShape(float f) {
        if (!(f <= 0.001F)) {
            this.xr[1] = this.xr[1] + f;
            this.xr[0] = this.xr[0] - f * 0.6F;
            this.y[1] = this.y[1] + 6.4F * f;
            this.y[0] = this.y[0] + 8.4F * f;
            this.y[2] = this.y[2] + 6.4F * f;
            this.y[3] = this.y[3] + 6.4F * f;
            this.z[4] = this.z[4] + 8.0F * f;
            this.z[5] = this.z[5] + 8.0F * f;
            this.y[4] = this.y[4] + 0.4F * f;
            this.y[5] = this.y[5] + 0.4F * f;
        }
    }

    private void blend(MovePose movePose1, float f) {
        for (int i = 0; i < 6; i++) {
            this.x[i] = mix(movePose1.x[i], this.x[i], f);
            this.y[i] = mix(movePose1.y[i], this.y[i], f);
            this.z[i] = mix(movePose1.z[i], this.z[i], f);
            this.xr[i] = mix(movePose1.xr[i], this.xr[i], f);
            this.yr[i] = mix(movePose1.yr[i], this.yr[i], f);
            this.zr[i] = mix(movePose1.zr[i], this.zr[i], f);
        }
    }

    static float mix(float f, float g, float h) {
        return f + (g - f) * h;
    }

    static float clamp(float f, float g, float h) {
        return f < g ? g : (f > h ? h : f);
    }

    public static final class In {
        public float pos;
        public float spd;
        public float age;
        public boolean crouching;
        public boolean armsFree = true;
        public float air;
        public float climb;
        public float sprint;
        public float fall;
        public float yawRate;
        public float lateral;
        public float accel;
        public float dip;
        public boolean turnLean = true;
        public boolean settle = true;
        public boolean bounce = true;
    }
}
