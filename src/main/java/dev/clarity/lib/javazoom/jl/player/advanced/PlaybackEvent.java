package dev.clarity.lib.javazoom.jl.player.advanced;

public class PlaybackEvent {
    public static int STOPPED = 1;
    public static int STARTED = 2;
    private AdvancedPlayer source;
    private int frame;
    private int id;

    public PlaybackEvent(AdvancedPlayer advancedPlayer, int i, int j) {
        this.id = i;
        this.source = advancedPlayer;
        this.frame = j;
    }

    public int getId() {
        return this.id;
    }

    public void setId(int i) {
        this.id = i;
    }

    public int getFrame() {
        return this.frame;
    }

    public void setFrame(int i) {
        this.frame = i;
    }

    public AdvancedPlayer getSource() {
        return this.source;
    }

    public void setSource(AdvancedPlayer advancedPlayer) {
        this.source = advancedPlayer;
    }
}
