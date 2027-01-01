package dev.clarity.lib.javazoom.jl.converter;

import java.io.IOException;
import java.io.RandomAccessFile;

public class RiffFile {
    public static final int DDC_SUCCESS = 0;
    public static final int DDC_FAILURE = 1;
    public static final int DDC_OUT_OF_MEMORY = 2;
    public static final int DDC_FILE_ERROR = 3;
    public static final int DDC_INVALID_CALL = 4;
    public static final int DDC_USER_ABORT = 5;
    public static final int DDC_INVALID_FILE = 6;
    public static final int RFM_UNKNOWN = 0;
    public static final int RFM_WRITE = 1;
    public static final int RFM_READ = 2;
    private RiffFile.RiffChunkHeader riff_header;
    protected int fmode;
    protected RandomAccessFile file = null;

    public RiffFile() {
        this.fmode = 0;
        this.riff_header = new RiffFile.RiffChunkHeader();
        this.riff_header.ckID = FourCC("RIFF");
        this.riff_header.ckSize = 0;
    }

    public int CurrentFileMode() {
        return this.fmode;
    }

    public int Open(String string, int i) {
        int j = 0;
        if (this.fmode != 0) {
            j = this.Close();
        }

        if (j == 0) {
            switch (i) {
                case 1:
                    try {
                        this.file = new RandomAccessFile(string, "rw");

                        try {
                            byte[] g = new byte[8];
                            g[0] = (byte) (this.riff_header.ckID >>> 24 & 0xFF);
                            g[1] = (byte) (this.riff_header.ckID >>> 16 & 0xFF);
                            g[2] = (byte) (this.riff_header.ckID >>> 8 & 0xFF);
                            g[3] = (byte) (this.riff_header.ckID & 0xFF);
                            byte c = (byte) (this.riff_header.ckSize >>> 24 & 0xFF);
                            byte d = (byte) (this.riff_header.ckSize >>> 16 & 0xFF);
                            byte e = (byte) (this.riff_header.ckSize >>> 8 & 0xFF);
                            byte f = (byte) (this.riff_header.ckSize & 0xFF);
                            g[4] = f;
                            g[5] = e;
                            g[6] = d;
                            g[7] = c;
                            this.file.write(g, 0, 8);
                            this.fmode = 1;
                        } catch (IOException iOException2) {
                            this.file.close();
                            this.fmode = 0;
                        }
                    } catch (IOException iOException3) {
                        this.fmode = 0;
                        j = 3;
                    }
                    break;
                case 2:
                    try {
                        this.file = new RandomAccessFile(string, "r");

                        try {
                            byte[] b = new byte[8];
                            this.file.read(b, 0, 8);
                            this.fmode = 2;
                            this.riff_header.ckID =
                                    b[0] << 24 & 0xFF000000
                                            | b[1] << 16 & 0xFF0000
                                            | b[2] << 8 & 0xFF00
                                            | b[3] & 255;
                            this.riff_header.ckSize =
                                    b[4] << 24 & 0xFF000000
                                            | b[5] << 16 & 0xFF0000
                                            | b[6] << 8 & 0xFF00
                                            | b[7] & 255;
                        } catch (IOException iOException) {
                            this.file.close();
                            this.fmode = 0;
                        }
                    } catch (IOException iOException1) {
                        this.fmode = 0;
                        j = 3;
                    }
                    break;
                default:
                    j = 4;
            }
        }

        return j;
    }

    public int Write(byte[] b, int i) {
        if (this.fmode != 1) {
            return 4;
        }

        try {
            this.file.write(b, 0, i);
            this.fmode = 1;
        } catch (IOException iOException) {
            return 3;
        }

        this.riff_header.ckSize += i;
        return 0;
    }

    public int Write(short[] s, int i) {
        byte[] b = new byte[i];
        int j = 0;

        for (int c = 0; c < i; c += 2) {
            b[c] = (byte) (s[j] & 0xFF);
            b[c + 1] = (byte) (s[j++] >>> 8 & 0xFF);
        }

        if (this.fmode != 1) {
            return 4;
        }

        try {
            this.file.write(b, 0, i);
            this.fmode = 1;
        } catch (IOException iOException) {
            return 3;
        }

        this.riff_header.ckSize += i;
        return 0;
    }

    public int Write(RiffFile.RiffChunkHeader riffChunkHeader, int i) {
        byte[] b = new byte[8];
        b[0] = (byte) (riffChunkHeader.ckID >>> 24 & 0xFF);
        b[1] = (byte) (riffChunkHeader.ckID >>> 16 & 0xFF);
        b[2] = (byte) (riffChunkHeader.ckID >>> 8 & 0xFF);
        b[3] = (byte) (riffChunkHeader.ckID & 0xFF);
        byte c = (byte) (riffChunkHeader.ckSize >>> 24 & 0xFF);
        byte d = (byte) (riffChunkHeader.ckSize >>> 16 & 0xFF);
        byte e = (byte) (riffChunkHeader.ckSize >>> 8 & 0xFF);
        byte f = (byte) (riffChunkHeader.ckSize & 0xFF);
        b[4] = f;
        b[5] = e;
        b[6] = d;
        b[7] = c;
        if (this.fmode != 1) {
            return 4;
        }

        try {
            this.file.write(b, 0, i);
            this.fmode = 1;
        } catch (IOException iOException) {
            return 3;
        }

        this.riff_header.ckSize += i;
        return 0;
    }

    public int Write(short s, int i) {
        short t = (short) (s >>> 8 & 0xFF | s << 8 & 0xFF00);
        if (this.fmode != 1) {
            return 4;
        }

        try {
            this.file.writeShort(t);
            this.fmode = 1;
        } catch (IOException iOException) {
            return 3;
        }

        this.riff_header.ckSize += i;
        return 0;
    }

    public int Write(int i, int j) {
        short s = (short) (i >>> 16 & 65535);
        short t = (short) (i & 65535);
        short u = (short) (s >>> 8 & 0xFF | s << 8 & 0xFF00);
        short v = (short) (t >>> 8 & 0xFF | t << 8 & 0xFF00);
        int k = v << 16 & -65536 | u & '\uffff';
        if (this.fmode != 1) {
            return 4;
        }

        try {
            this.file.writeInt(k);
            this.fmode = 1;
        } catch (IOException iOException) {
            return 3;
        }

        this.riff_header.ckSize += j;
        return 0;
    }

    public int Read(byte[] b, int i) {
        byte c = 0;

        try {
            this.file.read(b, 0, i);
        } catch (IOException iOException) {
            c = 3;
        }

        return c;
    }

    public int Expect(String string, int i) {
        byte b = 0;
        int j = 0;

        try {
            while (i-- != 0) {
                b = this.file.readByte();
                if (b != string.charAt(j++)) {
                    return 3;
                }
            }

            return 0;
        } catch (IOException iOException) {
            return 3;
        }
    }

    public int Close() {
        byte b = 0;
        switch (this.fmode) {
            case 1:
                try {
                    this.file.seek(0L);

                    try {
                        byte[] c = new byte[8];
                        c[0] = (byte) (this.riff_header.ckID >>> 24 & 0xFF);
                        c[1] = (byte) (this.riff_header.ckID >>> 16 & 0xFF);
                        c[2] = (byte) (this.riff_header.ckID >>> 8 & 0xFF);
                        c[3] = (byte) (this.riff_header.ckID & 0xFF);
                        c[7] = (byte) (this.riff_header.ckSize >>> 24 & 0xFF);
                        c[6] = (byte) (this.riff_header.ckSize >>> 16 & 0xFF);
                        c[5] = (byte) (this.riff_header.ckSize >>> 8 & 0xFF);
                        c[4] = (byte) (this.riff_header.ckSize & 0xFF);
                        this.file.write(c, 0, 8);
                        this.file.close();
                    } catch (IOException iOException1) {
                        b = 3;
                    }
                } catch (IOException iOException2) {
                    b = 3;
                }
                break;
            case 2:
                try {
                    this.file.close();
                } catch (IOException iOException) {
                    b = 3;
                }
        }

        this.file = null;
        this.fmode = 0;
        return b;
    }

    public long CurrentFilePosition() {
        long l;
        try {
            l = this.file.getFilePointer();
        } catch (IOException iOException) {
            l = -1L;
        }

        return l;
    }

    public int Backpatch(long l, RiffFile.RiffChunkHeader riffChunkHeader, int i) {
        if (this.file == null) {
            return 4;
        }

        try {
            this.file.seek(l);
        } catch (IOException iOException) {
            return 3;
        }

        return this.Write(riffChunkHeader, i);
    }

    public int Backpatch(long l, byte[] b, int i) {
        if (this.file == null) {
            return 4;
        }

        try {
            this.file.seek(l);
        } catch (IOException iOException) {
            return 3;
        }

        return this.Write(b, i);
    }

    protected int Seek(long l) {
        byte b;
        try {
            this.file.seek(l);
            b = 0;
        } catch (IOException iOException) {
            b = 3;
        }

        return b;
    }

    private String DDCRET_String(int i) {
        switch (i) {
            case 0:
                return "DDC_SUCCESS";
            case 1:
                return "DDC_FAILURE";
            case 2:
                return "DDC_OUT_OF_MEMORY";
            case 3:
                return "DDC_FILE_ERROR";
            case 4:
                return "DDC_INVALID_CALL";
            case 5:
                return "DDC_USER_ABORT";
            case 6:
                return "DDC_INVALID_FILE";
            default:
                return "Unknown Error";
        }
    }

    public static int FourCC(String string) {
        byte[] b = new byte[] {32, 32, 32, 32};
        string.getBytes(0, 4, b, 0);
        return b[0] << 24 & 0xFF000000 | b[1] << 16 & 0xFF0000 | b[2] << 8 & 0xFF00 | b[3] & 0xFF;
    }

    class RiffChunkHeader {
        public int ckID = 0;
        public int ckSize = 0;

        public RiffChunkHeader() {}
    }
}
