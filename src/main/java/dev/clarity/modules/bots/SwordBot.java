package dev.clarity.modules.bots;

import java.nio.charset.StandardCharsets;
import dev.clarity.bots.Body;
import dev.clarity.bots.SwordBrain;

public class SwordBot extends BotModule {
    private SwordBrain brain = new SwordBrain();

    public SwordBot() {
        super("Sword Bot");
    }

    @Override
    protected void reset() {
        this.brain = new SwordBrain();
    }

    @Override
    protected void fight(Body body) {
        this.brain.tick(body);
    }
}
