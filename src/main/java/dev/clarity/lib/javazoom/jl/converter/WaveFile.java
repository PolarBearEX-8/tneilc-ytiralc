package dev.clarity.lib.javazoom.jl.converter;

public class WaveFile extends RiffFile {
    public static final int MAX_WAVE_CHANNELS = 2;
    private WaveFile.WaveFormat_Chunk wave_format;
    private RiffFile.RiffChunkHeader pcm_data;
    private long pcm_data_offset = 0L;
    private int num_samples = 0;

    public WaveFile() {
        this.pcm_data = new RiffFile.RiffChunkHeader();
        this.wave_format = new WaveFile.WaveFormat_Chunk();
        this.pcm_data.ckID = FourCC("data");
        this.pcm_data.ckSize = 0;
        this.num_samples = 0;
    }

    public int OpenForWrite(String string, int i, short s, short t) {
        if (string != null && (s == 8 || s == 16) && t >= 1 && t <= 2) {
            this.wave_format.data.Config(i, s, t);
            int j = this.Open(string, 1);
            if (j == 0) {
                byte[] b = new byte[] {87, 65, 86, 69};
                j = this.Write(b, 4);
                if (j == 0) {
                    j = this.Write(this.wave_format.header, 8);
                    j = this.Write(this.wave_format.data.wFormatTag, 2);
                    j = this.Write(this.wave_format.data.nChannels, 2);
                    j = this.Write((int) this.wave_format.data.nSamplesPerSec, 4);
                    j = this.Write((int) this.wave_format.data.nAvgBytesPerSec, 4);
                    j = this.Write(this.wave_format.data.nBlockAlign, 2);
                    j = this.Write(this.wave_format.data.nBitsPerSample, 2);
                    if (j == 0) {
                        this.pcm_data_offset = this.CurrentFilePosition();
                        j = this.Write(this.pcm_data, 8);
                    }
                }
            }

            return j;
        } else {
            return 4;
        }
    }

    public int WriteData(short[] s, int i) {
        int j = i * 2;
        this.pcm_data.ckSize += j;
        return super.Write(s, j);
    }

    @Override
    public int Close() {
        int i = 0;
        if (this.fmode == 1) {
            i = this.Backpatch(this.pcm_data_offset, this.pcm_data, 8);
        }

        if (i == 0) {
            i = super.Close();
        }

        return i;
    }

    public int SamplingRate() {
        return this.wave_format.data.nSamplesPerSec;
    }

    public short BitsPerSample() {
        return this.wave_format.data.nBitsPerSample;
    }

    public short NumChannels() {
        return this.wave_format.data.nChannels;
    }

    public int NumSamples() {
        return this.num_samples;
    }

    public int OpenForWrite(String string, WaveFile waveFile1) {
        return this.OpenForWrite(
                string,
                waveFile1.SamplingRate(),
                waveFile1.BitsPerSample(),
                waveFile1.NumChannels());
    }

    @Override
    public long CurrentFilePosition() {
        return super.CurrentFilePosition();
    }

    public class WaveFileSample {
        public short[] chan = new short[2];
    }

    class WaveFormat_Chunk {
        public RiffFile.RiffChunkHeader header = WaveFile.this.new RiffChunkHeader();
        public WaveFile.WaveFormat_ChunkData data = WaveFile.this.new WaveFormat_ChunkData();

        public WaveFormat_Chunk() {
            this.header.ckID = RiffFile.FourCC("fmt ");
            this.header.ckSize = 16;
        }

        public int VerifyValidity() {
            boolean bl =
                    this.header.ckID == RiffFile.FourCC("fmt ")
                            && (this.data.nChannels == 1 || this.data.nChannels == 2)
                            && this.data.nAvgBytesPerSec
                                    == this.data.nChannels
                                            * this.data.nSamplesPerSec
                                            * this.data.nBitsPerSample
                                            / 8
                            && this.data.nBlockAlign
                                    == this.data.nChannels * this.data.nBitsPerSample / 8;
            return bl ? 1 : 0;
        }
    }

    class WaveFormat_ChunkData {
        public short wFormatTag = 0;
        public short nChannels = 0;
        public int nSamplesPerSec = 0;
        public int nAvgBytesPerSec = 0;
        public short nBlockAlign = 0;
        public short nBitsPerSample = 0;

        public WaveFormat_ChunkData() {
            this.wFormatTag = 1;
            this.Config(44100, (short) 16, (short) 1);
        }

        public void Config(int i, short s, short t) {
            this.nSamplesPerSec = i;
            this.nChannels = t;
            this.nBitsPerSample = s;
            this.nAvgBytesPerSec = this.nChannels * this.nSamplesPerSec * this.nBitsPerSample / 8;
            this.nBlockAlign = (short) (this.nChannels * this.nBitsPerSample / 8);
        }
    }
}
