package dev.clarity.lib.javazoom.jl.decoder;

public final class Crc16 {
    private static short polynomial = -32763;
    private short crc = -1;

    public void add_bits(int i, int j) {
        int k = 1 << j - 1;

        do {
            if ((this.crc & '耀') == 0 ^ (i & k) == 0) {
                this.crc = (short) (this.crc << 1);
                this.crc = (short) (this.crc ^ polynomial);
            } else {
                this.crc = (short) (this.crc << 1);
            }
        } while ((k >>>= 1) != 0);
    }

    public short checksum() {
        short s = this.crc;
        this.crc = -1;
        return s;
    }
}
