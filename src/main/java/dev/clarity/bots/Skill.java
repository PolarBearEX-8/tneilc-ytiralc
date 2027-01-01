package dev.clarity.bots;

import java.nio.charset.StandardCharsets;

public record Skill(int reaction, double turn, double error, int late, double mistakes) {
    public static final Skill BEST = new Skill(0, 90.0, 0.5, 0, 0.0);

    public static Skill of(String string) {
        return switch (string) {
            case "Easy" ->
                    new Skill(2, 14.0, 8.0, 4, 0.45);
            case "Medium" ->
                    new Skill(1, 18.0, 6.0, 4, 0.3);
            case "Hard" ->
                    new Skill(1, 35.0, 3.0, 1, 0.1);
            case "Expert" ->
                    new Skill(0, 45.0, 2.0, 1, 0.05);
            default -> BEST;
        };
    }
}
