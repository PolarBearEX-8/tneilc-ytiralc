package dev.clarity.lib.javazoom.jl.decoder;

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PushbackInputStream;

public final class Bitstream implements BitstreamErrors {
    static byte INITIAL_SYNC = 0;
    static byte STRICT_SYNC = 1;
    private static final int BUFFER_INT_SIZE = 433;
    private final int[] framebuffer = new int[433];
    private int framesize;
    private byte[] frame_bytes = new byte[1732];
    private int wordpointer;
    private int bitindex;
    private int syncword;
    private int header_pos = 0;
    private boolean single_ch_mode;
    private final int[] bitmask =
            new int[] {
                0, 1, 3, 7, 15, 31, 63, 127, 255, 511, 1023, 2047, 4095, 8191, 16383, 32767, 65535,
                131071
            };
    private final PushbackInputStream source;
    private final Header header = new Header();
    private final byte[] syncbuf = new byte[4];
    private Crc16[] crc = new Crc16[1];
    private byte[] rawid3v2 = null;
    private boolean firstframe = true;

    public Bitstream(InputStream inputStream) {
        if (inputStream == null) {
            throw new NullPointerException("in");
        }

        inputStream = new BufferedInputStream(inputStream);
        this.loadID3v2(inputStream);
        this.firstframe = true;
        this.source = new PushbackInputStream(inputStream, 1732);
        this.closeFrame();
    }

    public int header_pos() {
        return this.header_pos;
    }

    private void loadID3v2(InputStream inputStream) {
        int i = -1;

        try {
            inputStream.mark(10);
            i = this.readID3v2Header(inputStream);
            this.header_pos = i;
        } catch (IOException iOException2) {
        } finally {
            try {
                inputStream.reset();
            } catch (IOException iOException) {
            }
        }

        try {
            if (i > 0) {
                this.rawid3v2 = new byte[i];
                inputStream.read(this.rawid3v2, 0, this.rawid3v2.length);
            }
        } catch (IOException iOException1) {
        }
    }

    private int readID3v2Header(InputStream inputStream) throws IOException {
        byte[] b = new byte[4];
        int i = -10;
        inputStream.read(b, 0, 3);
        if (b[0] == 73 && b[1] == 68 && b[2] == 51) {
            inputStream.read(b, 0, 3);
            byte c = b[0];
            byte d = b[1];
            inputStream.read(b, 0, 4);
            i = (b[0] << 21) + (b[1] << 14) + (b[2] << 7) + b[3];
        }

        return i + 10;
    }

    public InputStream getRawID3v2() {
        return this.rawid3v2 == null ? null : new ByteArrayInputStream(this.rawid3v2);
    }

    public void close() throws BitstreamException {
        try {
            this.source.close();
        } catch (IOException iOException) {
            throw this.newBitstreamException(258, iOException);
        }
    }

    public Header readFrame() throws BitstreamException {
        Header headerx = null;

        try {
            headerx = this.readNextFrame();
            if (this.firstframe) {
                headerx.parseVBR(this.frame_bytes);
                this.firstframe = false;
            }
        } catch (BitstreamException bitstreamException1) {
            if (bitstreamException1.getErrorCode() == 261) {
                try {
                    this.closeFrame();
                    headerx = this.readNextFrame();
                } catch (BitstreamException bitstreamException) {
                    if (bitstreamException.getErrorCode() != 260) {
                        throw this.newBitstreamException(
                                bitstreamException.getErrorCode(), bitstreamException);
                    }
                }
            } else if (bitstreamException1.getErrorCode() != 260) {
                throw this.newBitstreamException(
                        bitstreamException1.getErrorCode(), bitstreamException1);
            }
        }

        return headerx;
    }

    private Header readNextFrame() throws BitstreamException {
        if (this.framesize == -1) {
            this.nextFrame();
        }

        return this.header;
    }

    private void nextFrame() throws BitstreamException {
        this.header.read_header(this, this.crc);
    }

    public void unreadFrame() throws BitstreamException {
        if (this.wordpointer == -1 && this.bitindex == -1 && this.framesize > 0) {
            try {
                this.source.unread(this.frame_bytes, 0, this.framesize);
            } catch (IOException iOException) {
                throw this.newBitstreamException(258);
            }
        }
    }

    public void closeFrame() {
        this.framesize = -1;
        this.wordpointer = -1;
        this.bitindex = -1;
    }

    public boolean isSyncCurrentPosition(int i) throws BitstreamException {
        int j = this.readBytes(this.syncbuf, 0, 4);
        int k =
                this.syncbuf[0] << 24 & 0xFF000000
                        | this.syncbuf[1] << 16 & 0xFF0000
                        | this.syncbuf[2] << 8 & 0xFF00
                        | this.syncbuf[3] << 0 & 0xFF;

        try {
            this.source.unread(this.syncbuf, 0, j);
        } catch (IOException iOException) {
        }

        boolean bl = false;
        switch (j) {
            case 0:
                bl = true;
                break;
            case 4:
                bl = this.isSyncMark(k, i, this.syncword);
        }

        return bl;
    }

    public int readBits(int i) {
        return this.get_bits(i);
    }

    public int readCheckedBits(int i) {
        return this.get_bits(i);
    }

    protected BitstreamException newBitstreamException(int i) {
        return new BitstreamException(i, null);
    }

    protected BitstreamException newBitstreamException(int i, Throwable throwable) {
        return new BitstreamException(i, throwable);
    }

    int syncHeader(byte b) throws BitstreamException {
        int j = this.readBytes(this.syncbuf, 0, 3);
        if (j != 3) {
            throw this.newBitstreamException(260, null);
        }

        int i =
                this.syncbuf[0] << 16 & 0xFF0000
                        | this.syncbuf[1] << 8 & 0xFF00
                        | this.syncbuf[2] << 0 & 0xFF;

        boolean bl;
        do {
            i <<= 8;
            if (this.readBytes(this.syncbuf, 3, 1) != 1) {
                throw this.newBitstreamException(260, null);
            }

            i |= this.syncbuf[3] & 255;
            bl = this.isSyncMark(i, b, this.syncword);
        } while (!bl);

        return i;
    }

    public boolean isSyncMark(int i, int j, int k) {
        boolean bl = false;
        if (j == INITIAL_SYNC) {
            bl = (i & -2097152) == -2097152;
        } else {
            bl = (i & -521216) == k && (i & 192) == 192 == this.single_ch_mode;
        }

        if (bl) {
            bl = (i >>> 10 & 3) != 3;
        }

        if (bl) {
            bl = (i >>> 17 & 3) != 0;
        }

        if (bl) {
            bl = (i >>> 19 & 3) != 1;
        }

        return bl;
    }

    int read_frame_data(int i) throws BitstreamException {
        int j = 0;
        j = this.readFully(this.frame_bytes, 0, i);
        this.framesize = i;
        this.wordpointer = -1;
        this.bitindex = -1;
        return j;
    }

    void parse_frame() throws BitstreamException {
        int i = 0;
        byte[] b = this.frame_bytes;
        int j = this.framesize;

        for (int c = 0; c < j; c += 4) {
            boolean bl = false;
            byte d = 0;
            byte e = 0;
            byte f = 0;
            byte g = 0;
            d = b[c];
            if (c + 1 < j) {
                e = b[c + 1];
            }

            if (c + 2 < j) {
                f = b[c + 2];
            }

            if (c + 3 < j) {
                g = b[c + 3];
            }

            this.framebuffer[i++] =
                    d << 24 & 0xFF000000 | e << 16 & 0xFF0000 | f << 8 & 0xFF00 | g & 255;
        }

        this.wordpointer = 0;
        this.bitindex = 0;
    }

    public int get_bits(int i) {
        int j = 0;
        int k = this.bitindex + i;
        if (this.wordpointer < 0) {
            this.wordpointer = 0;
        }

        if (k <= 32) {
            j = this.framebuffer[this.wordpointer] >>> 32 - k & this.bitmask[i];
            if ((this.bitindex += i) == 32) {
                this.bitindex = 0;
                this.wordpointer++;
            }

            return j;
        } else {
            int l = this.framebuffer[this.wordpointer] & 65535;
            this.wordpointer++;
            int m = this.framebuffer[this.wordpointer] & -65536;
            j = l << 16 & -65536 | m >>> 16 & 65535;
            j >>>= 48 - k;
            j &= this.bitmask[i];
            this.bitindex = k - 32;
            return j;
        }
    }

    void set_syncword(int i) {
        this.syncword = i & -193;
        this.single_ch_mode = (i & 192) == 192;
    }

    private int readFully(byte[] b, int i, int j) throws BitstreamException {
        int k = 0;

        try {
            while (j > 0) {
                int l = this.source.read(b, i, j);
                if (l == -1) {
                    while (j-- > 0) {
                        b[i++] = 0;
                    }
                    break;
                }

                k += l;
                i += l;
                j -= l;
            }

            return k;
        } catch (IOException iOException) {
            throw this.newBitstreamException(258, iOException);
        }
    }

    private int readBytes(byte[] b, int i, int j) throws BitstreamException {
        int k = 0;

        try {
            while (j > 0) {
                int l = this.source.read(b, i, j);
                if (l == -1) {
                    break;
                }

                k += l;
                i += l;
                j -= l;
            }

            return k;
        } catch (IOException iOException) {
            throw this.newBitstreamException(258, iOException);
        }
    }
}
