package dev.clarity.render.sky;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import dev.clarity.render.GLCompat;
import dev.clarity.util.ClResource;
import org.lwjgl.opengl.GL20;

final class SkyProgram {
    private static final String DIR = "/assets/clarity/shaders/sky/";
    final int id;
    private final Map<String, Integer> locations = new HashMap<>();

    private SkyProgram(int i) {
        this.id = i;
    }

    static SkyProgram preset(String string) throws IOException {
        String string5 = read("common.glsl");
        String string2 = String.valueOf(string);
        String string4 = String.valueOf(read(string2 + ".fsh"));
        String string3 = String.valueOf(string5);
        String string1 = "#version 330 core\n" + string3 + "\n" + string4;
        return link(read("sky.vsh"), string1, string);
    }

    static SkyProgram custom(String string) throws IOException {
        String string3 = read("sky.vsh");
        String string4 = read("common.glsl");
        String string2 = String.valueOf(string);
        String string1 = String.valueOf(string4);
        return link(string3, "#version 330 core\n" + string1 + "\n" + string2, "script");
    }

    static SkyProgram upscale() throws IOException {
        return link(read("upscale.vsh"), read("upscale.fsh"), "upscale");
    }

    private static SkyProgram link(String string, String string1, String string2) {
        String string4 = String.valueOf(string2);
        int i = compile(35633, string, string4 + ".vsh");

        int j;
        try {
            String string5 = String.valueOf(string2);
            j = compile(35632, string1, string5 + ".fsh");
        } catch (RuntimeException runtimeException) {
            GL20.glDeleteShader(i);
            throw runtimeException;
        }

        int k = GL20.glCreateProgram();
        GL20.glAttachShader(k, i);
        GL20.glAttachShader(k, j);
        GL20.glBindAttribLocation(k, 0, "Position");
        GL20.glLinkProgram(k);
        GL20.glDetachShader(k, i);
        GL20.glDetachShader(k, j);
        GL20.glDeleteShader(i);
        GL20.glDeleteShader(j);
        if (GL20.glGetProgrami(k, 35714) == 0) {
            String string3 = GL20.glGetProgramInfoLog(k);
            GL20.glDeleteProgram(k);
            String string7 = String.valueOf(string3);
            String string6 = String.valueOf(string2);
            throw new RuntimeException("link failed (" + string6 + "): " + string7);
        } else {
            return new SkyProgram(k);
        }
    }

    private static int compile(int i, String string, String string1) {
        int j = GL20.glCreateShader(i);
        GLCompat.shaderSource(j, string);
        GL20.glCompileShader(j);
        if (GL20.glGetShaderi(j, 35713) == 0) {
            String string2 = GL20.glGetShaderInfoLog(j);
            GL20.glDeleteShader(j);
            String string4 = String.valueOf(string2);
            String string3 = String.valueOf(string1);
            throw new RuntimeException("compile failed (" + string3 + "): " + string4);
        } else {
            return j;
        }
    }

    private static String read(String string) throws IOException {
        String string1 = String.valueOf(string);

        try (InputStream inputStream = ClResource.stream(SkyProgram.class, "/assets/clarity/shaders/sky/" + string1)) {
            if (inputStream == null) {
                String string2 = String.valueOf(string);
                throw new IOException("missing shader /assets/clarity/shaders/sky/" + string2);
            } else {
                return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
            }
        }
    }

    int loc(String string) {
        Integer integer = (Integer) this.locations.get(string);
        if (integer == null) {
            integer = GL20.glGetUniformLocation(this.id, string);
            this.locations.put(string, integer);
        }

        return integer;
    }

    void set1i(String string, int i) {
        int j = this.loc(string);
        if (j >= 0) {
            GL20.glUniform1i(j, i);
        }
    }

    void set1f(String string, float f) {
        int i = this.loc(string);
        if (i >= 0) {
            GL20.glUniform1f(i, f);
        }
    }

    void set3f(String string, float f, float g, float h) {
        int i = this.loc(string);
        if (i >= 0) {
            GL20.glUniform3f(i, f, g, h);
        }
    }

    void set1fv(String string, float[] f) {
        int i = this.loc(string);
        if (i >= 0) {
            GL20.glUniform1fv(i, f);
        }
    }

    void setMat3(String string, float[] f) {
        int i = this.loc(string);
        if (i >= 0) {
            GL20.glUniformMatrix3fv(i, false, f);
        }
    }

    void setMat4(String string, float[] f) {
        int i = this.loc(string);
        if (i >= 0) {
            GL20.glUniformMatrix4fv(i, false, f);
        }
    }

    void delete() {
        GL20.glDeleteProgram(this.id);
    }
}
