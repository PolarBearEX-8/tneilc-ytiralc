package dev.clarity.script;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import need.clarity.lib.luau.LuaError;
import dev.clarity.render.sky.CustomSky;
import dev.clarity.render.sky.SkyShaderRenderer;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL33;

final class Effect {
    private static final double SLOW = 45.0;
    private static int next;
    final Script script;
    final Effect.Kind kind;
    final String source;
    final String moveSource;
    final String key;
    final Glsl.Out code;
    final Glsl.Out move;
    final Map<String, Object> values;
    final Map<String, Integer> where;
    final float[] horizon;
    int program;
    boolean closed;
    String broken;
    double ms;
    private int slow;
    private final int[] query;
    private boolean timing;
    private boolean waiting;

    Effect(Script script, Effect.Kind kind, String string, String string1) {
        String string2 = String.valueOf(++next);
        this.key = "script/" + string2;
        this.values = new LinkedHashMap<>();
        this.where = new HashMap<>();
        this.horizon = new float[] {0.05F, 0.07F, 0.1F};
        this.query = new int[2];
        this.script = script;
        this.kind = kind;
        this.source = string;
        this.moveSource = string1;
        this.code = Glsl.clean(string, kind.entry);
        this.move = string1 == null ? null : Glsl.clean(string1, "vec3 move(vec3 pos, vec3 normal, vec2 uv)");
    }

    boolean usesScene() {
        return this.code.code().contains("scene (");
    }

    Glsl.Uniform uniform(String string) {
        Glsl.Uniform uniform = (Glsl.Uniform) this.code.uniforms().get(string);
        return uniform == null && this.move != null
                ? (Glsl.Uniform) this.move.uniforms().get(string)
                : uniform;
    }

    void set(String string, Args args) {
        Glsl.Uniform uniform = this.uniform(string);
        if (uniform == null) {
            String string3 = String.valueOf(string);
            String string2 = String.valueOf(string);
            throw new LuaError("The shader has no uniform called " + string2 + ". Add a line like: uniform float " + string3 + ";");
        }

        String string1 = uniform.type();
        byte b = -1;
        switch (string1.hashCode()) {
            case 104431:
                if (string1.equals("int")) {
                    b = 1;
                }
                break;
            case 97526364:
                if (string1.equals("float")) {
                    b = 0;
                }
                break;
            case 1113023578:
                if (string1.equals("sampler2D")) {
                    b = 2;
                }
        }

        Object object1;
        label100:
        {
            switch (b) {
                case 0:
                    object1 = args.L.isBoolean(args.at) ? args.bool() ? 1.0F : 0.0F : args.f();
                    break label100;
                case 1:
                    object1 = args.i();
                    break label100;
                case 2:
                    if (!(args.L.toUserData(args.at) instanceof Picture picture)) {
                        throw args.bad("an image");
                    }

                    args.at++;
                    object1 = picture;
                    break label100;
            }

            int i = uniform.type().charAt(3) - '0';
            if (!args.L.isVector(args.at) && !(args.L.toUserData(args.at) instanceof Types.Ent)) {
                if (!args.L.isString(args.at) && (args.L.top() != args.at || i < 3)) {
                    float[] f = new float[4];
                    if (args.L.isTable(args.at)) {
                        if (!(args.any() instanceof List list) || list.size() < i) {
                            String string5 = String.valueOf(i);
                            String string4 = String.valueOf(string);
                            throw new LuaError(string4 + " needs " + string5 + " numbers");
                        }

                        for (int j = 0; j < i; j++) {
                            f[j] =
                                    list.get(j) instanceof Double double_
                                            ? double_.floatValue()
                                            : 0.0F;
                        }
                    } else {
                        for (int l = 0; l < i; l++) {
                            f[l] = args.f();
                        }
                    }

                    object1 = f;
                } else {
                    int k = args.color();
                    object1 =
                            new float[] {
                                (k >> 16 & 0xFF) / 255.0F,
                                (k >> 8 & 0xFF) / 255.0F,
                                (k & 0xFF) / 255.0F,
                                (k >>> 24) / 255.0F
                            };
                }
            } else {
                Vec3 vec3 = args.vec();
                object1 = new float[] {(float) vec3.x, (float) vec3.y, (float) vec3.z, 1.0F};
            }
        }

        Object object = object1;
        this.values.put(string, object);
    }

    int at(String string) {
        return this.where.computeIfAbsent(
                string, string1 -> GL20.glGetUniformLocation(this.program, string1));
    }

    void send(int i) {
        int j = 4;

        for (var entry : this.values.entrySet()) {
            int k =
                    i == this.program
                            ? this.at((String) entry.getKey())
                            : GL20.glGetUniformLocation(i, (CharSequence) entry.getKey());
            Object object = entry.getValue();
            if (object instanceof Picture picture) {
                if (j > 11) {
                    continue;
                }

                Gfx.bind(j, picture);
                if (k >= 0) {
                    GL20.glUniform1i(k, j);
                }

                j++;
            }

            if (k >= 0) {
                if (object instanceof Float float1) {
                    GL20.glUniform1f(k, float1);
                } else if (object instanceof Integer integer) {
                    GL20.glUniform1i(k, integer);
                } else if (object instanceof float[] f) {
                    switch (this.uniform((String) entry.getKey()).type()) {
                        case "vec2":
                            GL20.glUniform2f(k, f[0], f[1]);
                            break;
                        case "vec3":
                            GL20.glUniform3f(k, f[0], f[1], f[2]);
                            break;
                        default:
                            GL20.glUniform4f(k, f[0], f[1], f[2], f[3]);
                    }
                }
            }
        }
    }

    boolean ready() {
        if (this.closed || this.broken != null) {
            return false;
        }

        if (this.program != 0) {
            return true;
        }

        if (!Gfx.ready()) {
            return false;
        }

        try {
            Gfx.build(this);
            return true;
        } catch (LuaError luaError) {
            this.broken = luaError.getMessage();
            this.script.log(Script.Level.ERROR, this.broken);
            return false;
        }
    }

    void begin() {
        if (this.waiting && GL33.glGetQueryObjecti(this.query[1], 34919) != 0) {
            this.waiting = false;
            double d =
                    (GL33.glGetQueryObjecti64(this.query[1], 34918)
                                    - GL33.glGetQueryObjecti64(this.query[0], 34918))
                            / 1000000.0;
            if (d >= 0.0 && d < 60000.0) {
                this.ms = this.ms == 0.0 ? d : this.ms * 0.9 + d * 0.1;
                this.slow = d > 600.0 ? this.slow + 7 : (d > 45.0 ? this.slow + 1 : 0);
            }

            if (this.slow >= 20) {
                String string = String.valueOf(Math.round(d));
                this.broken = "The shader was stopped because it takes " + string + " ms per frame on this computer";
                this.script.log(Script.Level.ERROR, this.broken);
            }
        }

        if (!this.waiting) {
            if (this.query[0] == 0) {
                GL33.glGenQueries(this.query);
            }

            GL33.glQueryCounter(this.query[0], 36392);
            this.timing = true;
        }
    }

    void end() {
        if (this.timing) {
            GL33.glQueryCounter(this.query[1], 36392);
            this.timing = false;
            this.waiting = true;
        }
    }

    void close() {
        if (!this.closed) {
            this.closed = true;
            if (Gfx.ready()) {
                if (this.kind == Effect.Kind.SKY) {
                    SkyShaderRenderer.drop(this.key);
                } else if (this.program != 0) {
                    GL20.glDeleteProgram(this.program);
                }

                Gfx.forget(this.program);
                if (this.query[0] != 0) {
                    GL33.glDeleteQueries(this.query);
                }
            }

            this.program = 0;
        }
    }

    CustomSky sky(final float[][] f, final float[] g) {
        final Effect effect1 = this;
        return new CustomSky() {
            @Override
            public String key() {
                return Effect.this.key;
            }

            @Override
            public float[][] colors() {
                return f;
            }

            @Override
            public float[] horizon() {
                return g != null ? g : Effect.this.horizon;
            }

            @Override
            public void begin(int i) {
                effect1.begin();
                effect1.send(i);
            }

            @Override
            public void end() {
                effect1.end();
                Gfx.unbind();
            }
        };
    }

    @Override
    public String toString() {
        String string = String.valueOf(this.kind.name().toLowerCase(Locale.ROOT));
        return "Shader(" + string + ")";
    }

    enum Kind {
        SKY("vec3 sky(vec3 dir)"),
        SCREEN("vec3 screen(vec2 uv)"),
        SURFACE("void surface(inout Surface s)"),
        PANEL("vec4 panel(vec2 uv)");

        final String entry;

        Kind(String string1) {
            this.entry = string1;
        }

        private static Effect.Kind[] $values() {
            return new Effect.Kind[] {SKY, SCREEN, SURFACE, PANEL};
        }

    }
}
