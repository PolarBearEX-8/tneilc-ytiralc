package dev.clarity.render;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import dev.clarity.Clarity;
import dev.clarity.compat.Depth;
import dev.clarity.util.ClResource;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.lwjgl.opengl.ARBParallelShaderCompile;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GLCapabilities;
import org.lwjgl.opengl.KHRParallelShaderCompile;

public class Shader {
    private static final int COMPLETION_STATUS = 37297;
    private static Boolean parallel;
    private final int programId;
    private final String vertexPath;
    private final String fragmentPath;
    private final String label;
    private final String defines;
    private final Map<String, Integer> uniformLocations = new HashMap<>();
    private int vertexId;
    private int fragmentId;
    private final long startedAt;
    private long threadNanos;
    private boolean linked;

    public Shader(String string, String string1) {
        this(string, string1, null);
    }

    public Shader(String string, String string1, String string2) {
        String string7;
        if (string2 == null) {
            string7 = "";
        } else {
            String string3 = String.valueOf(string2.replace('\n', ' '));
            string7 = " " + string3;
        }

        String string6 = String.valueOf(string7);
        String string5 = String.valueOf(string1);
        String string4 = String.valueOf(string);
        this(string, string1, string2, string4 + "/" + string5 + string6);
        this.finish("on demand");
    }

    private Shader(String string, String string1, String string2, String string3) {
        long l = System.nanoTime();
        this.startedAt = l;
        this.label = string3;
        this.defines = string2;
        String string5 = String.valueOf(string1);
        String string4 = String.valueOf(string);
        this.vertexPath = "/assets/clarity/shaders/" + string4 + "/" + string5 + ".vsh";
        String string7 = String.valueOf(string1);
        String string6 = String.valueOf(string);
        this.fragmentPath = "/assets/clarity/shaders/" + string6 + "/" + string7 + ".fsh";
        parallel();
        this.vertexId = this.createShader(this.vertexPath, 35633);

        try {
            this.fragmentId = this.createShader(this.fragmentPath, 35632);
        } catch (RuntimeException runtimeException) {
            GL20.glDeleteShader(this.vertexId);
            throw runtimeException;
        }

        this.programId = GL20.glCreateProgram();
        GL20.glAttachShader(this.programId, this.vertexId);
        GL20.glAttachShader(this.programId, this.fragmentId);
        GL20.glLinkProgram(this.programId);
        this.threadNanos = System.nanoTime() - l;
    }

    public static Shader start(String string, String string1) {
        int i = string1.indexOf(35);
        if (i < 0) {
            String string3 = String.valueOf(string1);
            String string2 = String.valueOf(string);
            return new Shader(string, string1, null, string2 + "/" + string3);
        }

        String[] strings = string1.substring(i + 1).split(",");
        StringBuilder stringBuilder = new StringBuilder("#define VARIANT ").append(strings[0]);

        for (int j = 1; j < strings.length; j++) {
            stringBuilder.append('\n').append("#define ").append(strings[j]);
        }

        String string6 = string1.substring(0, i);
        String string7 = stringBuilder.toString();
        String string5 = String.valueOf(string1);
        String string4 = String.valueOf(string);
        return new Shader(string, string6, string7, string4 + "/" + string5);
    }

    public static boolean parallel() {
        if (parallel == null) {
            boolean bl = false;

            try {
                GLCapabilities gLCapabilities = GL.getCapabilities();
                if (gLCapabilities.GL_KHR_parallel_shader_compile) {
                    KHRParallelShaderCompile.glMaxShaderCompilerThreadsKHR(-1);
                    bl = true;
                } else if (gLCapabilities.GL_ARB_parallel_shader_compile) {
                    ARBParallelShaderCompile.glMaxShaderCompilerThreadsARB(-1);
                    bl = true;
                }
            } catch (Throwable throwable) {
            }

            parallel = bl;
        }

        return parallel;
    }

    public boolean ready() {
        return this.linked || !parallel() || GL20.glGetProgrami(this.programId, 37297) != 0;
    }

    public Shader finish(String string) {
        if (this.linked) {
            return this;
        }

        long l = System.nanoTime();
        if (GL20.glGetProgrami(this.programId, 35714) == 0) {
            String string2 = compileError(this.vertexId, this.vertexPath);
            if (string2 == null) {
                string2 = compileError(this.fragmentId, this.fragmentPath);
            }

            if (string2 == null) {
                String string1 = String.valueOf(GL20.glGetProgramInfoLog(this.programId));
                string2 = "Failed to link shader program: " + string1;
            }

            GL20.glDeleteShader(this.vertexId);
            GL20.glDeleteShader(this.fragmentId);
            GL20.glDeleteProgram(this.programId);
            throw new RuntimeException(string2);
        } else {
            GL20.glDeleteShader(this.vertexId);
            GL20.glDeleteShader(this.fragmentId);
            this.linked = true;
            long m = System.nanoTime();
            this.threadNanos += m - l;
            Clarity.LOGGER.info(
                    String.format(
                            "[Clarity] shader %s built %s, %.2f ms on the render thread, %.2f ms total",
                            this.label,
                            string,
                            this.threadNanos / 1000000.0,
                            (m - this.startedAt) / 1000000.0));
            return this;
        }
    }

    public double renderThreadMillis() {
        return this.threadNanos / 1000000.0;
    }

    private static String compileError(int i, String string) {
        if (GL20.glGetShaderi(i, 35713) != 0) {
            return null;
        }

        String string2 = String.valueOf(GL20.glGetShaderInfoLog(i));
        String string1 = String.valueOf(string);
        return "Failed to compile shader: " + string1 + "\n" + string2;
    }

    private int createShader(String string, int i) {
        try {
            String string1 = this.injectDefines(this.readShaderFile(string), i);
            int j = GL20.glCreateShader(i);
            GLCompat.shaderSource(j, string1);
            GL20.glCompileShader(j);
            return j;
        } catch (IOException iOException) {
            String string2 = String.valueOf(string);
            throw new RuntimeException("Failed to load shader: " + string2, iOException);
        }
    }

    private String injectDefines(String string, int i) {
        String string1 = this.defines == null ? "" : this.defines;
        if (i == 35633 && Depth.zeroToOne()) {
            String string9;
            if (string1.isEmpty()) {
                string9 = "#define CL_ZO";
            } else {
                String string2 = String.valueOf(string1);
                string9 = string2 + "\n#define CL_ZO";
            }

            string1 = string9;
        }

        if (string1.isEmpty()) {
            return string;
        } else {
            int j = string.startsWith("#version") ? string.indexOf(10) : -1;
            if (j < 0) {
                String string4 = String.valueOf(string);
                String string3 = String.valueOf(string1);
                return string3 + "\n" + string4;
            } else {
                String string8 = string.substring(0, j + 1);
                String string7 = String.valueOf(string.substring(j + 1));
                String string6 = String.valueOf(string1);
                String string5 = String.valueOf(string8);
                return string5 + string6 + "\n" + string7;
            }
        }
    }

    private String readShaderFile(String string) throws IOException {
        InputStream inputStream = ClResource.stream(Shader.class, string);
        if (inputStream == null) {
            String string2 = String.valueOf(string);
            throw new IOException("Shader file not found: " + string2);
        }

        StringBuilder stringBuilder = new StringBuilder();

        String string1;
        try (BufferedReader bufferedReader =
                new BufferedReader(new InputStreamReader(inputStream))) {
            while ((string1 = bufferedReader.readLine()) != null) {
                stringBuilder.append(string1).append("\n");
            }
        }

        return stringBuilder.toString();
    }

    public void bind() {
        GL20.glUseProgram(this.programId);
    }

    public void unbind() {
        GL20.glUseProgram(0);
    }

    private int location(String string) {
        Integer integer = (Integer) this.uniformLocations.get(string);
        if (integer != null) {
            return integer;
        }

        int i = GL20.glGetUniformLocation(this.programId, string);
        this.uniformLocations.put(string, i);
        return i;
    }

    public void setUniform1i(String string, int i) {
        int j = this.location(string);
        if (j != -1) {
            GL20.glUniform1i(j, i);
        }
    }

    public void setUniform1f(String string, float f) {
        int i = this.location(string);
        if (i != -1) {
            GL20.glUniform1f(i, f);
        }
    }

    public void setUniform2f(String string, float f, float g) {
        int i = this.location(string);
        if (i != -1) {
            GL20.glUniform2f(i, f, g);
        }
    }

    public void setUniform2f(String string, Vector2f vector2f) {
        this.setUniform2f(string, vector2f.x, vector2f.y);
    }

    public void setUniform3f(String string, float f, float g, float h) {
        int i = this.location(string);
        if (i != -1) {
            GL20.glUniform3f(i, f, g, h);
        }
    }

    public void setUniform3f(String string, Vector3f vector3f) {
        this.setUniform3f(string, vector3f.x, vector3f.y, vector3f.z);
    }

    public void setUniform4f(String string, float f, float g, float h, float i) {
        int j = this.location(string);
        if (j != -1) {
            GL20.glUniform4f(j, f, g, h, i);
        }
    }

    public void setUniform1fv(String string, float[] f) {
        int i = this.location(string);
        if (i != -1) {
            GL20.glUniform1fv(i, f);
        }
    }

    public void setUniform4fv(String string, float[] f) {
        int i = this.location(string);
        if (i != -1) {
            GL20.glUniform4fv(i, f);
        }
    }

    public void setUniformMatrix4f(String string, float[] f) {
        int i = this.location(string);
        if (i != -1) {
            GL20.glUniformMatrix4fv(i, false, f);
        }
    }

    public void setUniformBool(String string, boolean bl) {
        this.setUniform1i(string, bl ? 1 : 0);
    }

    public void delete() {
        if (!this.linked) {
            GL20.glDeleteShader(this.vertexId);
            GL20.glDeleteShader(this.fragmentId);
        }

        GL20.glDeleteProgram(this.programId);
    }
}
