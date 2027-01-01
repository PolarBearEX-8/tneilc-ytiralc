package dev.clarity.lib.javazoom.jl.decoder;

final class BitReserve {
    private static final int BUFSIZE = 32768;
    private static final int BUFSIZE_MASK = 32767;
    private int offset;
    private int totbit;
    private int buf_byte_idx;
    private final int[] buf = new int[32768];
    private int buf_bit_idx;

    BitReserve() {
        this.offset = 0;
        this.totbit = 0;
        this.buf_byte_idx = 0;
    }

    public int hsstell() {
        return this.totbit;
    }

    public int hgetbits(int i) {
        this.totbit += i;
        int j = 0;
        int k = this.buf_byte_idx;
        if (k + i < 32768) {
            while (i-- > 0) {
                j <<= 1;
                j |= this.buf[k++] != 0 ? 1 : 0;
            }
        } else {
            while (i-- > 0) {
                j <<= 1;
                j |= this.buf[k] != 0 ? 1 : 0;
                k = k + 1 & 32767;
            }
        }

        this.buf_byte_idx = k;
        return j;
    }

    public int hget1bit() {
        this.totbit++;
        int i = this.buf[this.buf_byte_idx];
        this.buf_byte_idx = this.buf_byte_idx + 1 & 32767;
        return i;
    }

    public void hputbuf(int i) {
        int j = this.offset;
        this.buf[j++] = i & 128;
        this.buf[j++] = i & 64;
        this.buf[j++] = i & 32;
        this.buf[j++] = i & 16;
        this.buf[j++] = i & 8;
        this.buf[j++] = i & 4;
        this.buf[j++] = i & 2;
        this.buf[j++] = i & 1;
        if (j == 32768) {
            this.offset = 0;
        } else {
            this.offset = j;
        }
    }

    public void rewindNbits(int i) {
        this.totbit -= i;
        this.buf_byte_idx -= i;
        if (this.buf_byte_idx < 0) {
            this.buf_byte_idx += 32768;
        }
    }

    public void rewindNbytes(int i) {
        int j = i << 3;
        this.totbit -= j;
        this.buf_byte_idx -= j;
        if (this.buf_byte_idx < 0) {
            this.buf_byte_idx += 32768;
        }
    }
}
