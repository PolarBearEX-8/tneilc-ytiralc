package dev.clarity.render.sky;

public interface CustomSky {
    String key();

    float[][] colors();

    float[] horizon();

    void begin(int i);

    void end();
}
