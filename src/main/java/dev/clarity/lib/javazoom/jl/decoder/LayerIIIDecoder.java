package dev.clarity.lib.javazoom.jl.decoder;

final class LayerIIIDecoder implements FrameDecoder {
    final double d43 = 1.3333333333333333;
    public int[] scalefac_buffer;
    private int CheckSumHuff = 0;
    private int[] is_1d;
    private float[][][] ro;
    private float[][][] lr;
    private float[] out_1d;
    private float[][] prevblck;
    private float[][] k;
    private int[] nonzero;
    private Bitstream stream;
    private Header header;
    private SynthesisFilter filter1;
    private SynthesisFilter filter2;
    private Obuffer buffer;
    private int which_channels;
    private BitReserve br;
    private LayerIIIDecoder.III_side_info_t si;
    private LayerIIIDecoder.temporaire2[] III_scalefac_t;
    private LayerIIIDecoder.temporaire2[] scalefac;
    private int max_gr;
    private int frame_start;
    private int part2_start;
    private int channels;
    private int first_channel;
    private int last_channel;
    private int sfreq;
    private float[] samples1 = new float[32];
    private float[] samples2 = new float[32];
    private final int[] new_slen = new int[4];
    int[] x = new int[] {0};
    int[] y = new int[] {0};
    int[] v = new int[] {0};
    int[] w = new int[] {0};
    int[] is_pos = new int[576];
    float[] is_ratio = new float[576];
    float[] tsOutCopy = new float[18];
    float[] rawout = new float[36];
    private int counter = 0;
    private static final int SSLIMIT = 18;
    private static final int SBLIMIT = 32;
    private static final int[][] slen =
            new int[][] {
                {0, 0, 0, 0, 3, 1, 1, 1, 2, 2, 2, 3, 3, 3, 4, 4},
                {0, 1, 2, 3, 0, 1, 2, 3, 1, 2, 3, 1, 2, 3, 2, 3}
            };
    public static final int[] pretab =
            new int[] {0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 2, 2, 3, 3, 3, 2, 0};
    private LayerIIIDecoder.SBI[] sfBandIndex;
    public static final float[] two_to_negative_half_pow =
            new float[] {
                1.0F,
                0.70710677F,
                0.5F,
                0.35355338F,
                0.25F,
                0.17677669F,
                0.125F,
                0.088388346F,
                0.0625F,
                0.044194173F,
                0.03125F,
                0.022097087F,
                0.015625F,
                0.011048543F,
                0.0078125F,
                0.0055242716F,
                0.00390625F,
                0.0027621358F,
                0.001953125F,
                0.0013810679F,
                9.765625E-4F,
                6.9053395E-4F,
                4.8828125E-4F,
                3.4526698E-4F,
                2.4414062E-4F,
                1.7263349E-4F,
                1.2207031E-4F,
                8.6316744E-5F,
                6.1035156E-5F,
                4.3158372E-5F,
                3.0517578E-5F,
                2.1579186E-5F,
                1.5258789E-5F,
                1.0789593E-5F,
                7.6293945E-6F,
                5.3947965E-6F,
                3.8146973E-6F,
                2.6973983E-6F,
                1.9073486E-6F,
                1.3486991E-6F,
                9.536743E-7F,
                6.7434956E-7F,
                4.7683716E-7F,
                3.3717478E-7F,
                2.3841858E-7F,
                1.6858739E-7F,
                1.1920929E-7F,
                8.4293696E-8F,
                5.9604645E-8F,
                4.2146848E-8F,
                2.9802322E-8F,
                2.1073424E-8F,
                1.4901161E-8F,
                1.0536712E-8F,
                7.450581E-9F,
                5.268356E-9F,
                3.7252903E-9F,
                2.634178E-9F,
                1.8626451E-9F,
                1.317089E-9F,
                9.313226E-10F,
                6.585445E-10F,
                4.656613E-10F,
                3.2927225E-10F
            };
    public static final float[] t_43 = create_t_43();
    public static final float[][] io =
            new float[][] {
                {
                    1.0F,
                    0.8408964F,
                    0.70710677F,
                    0.59460354F,
                    0.5F,
                    0.4204482F,
                    0.35355338F,
                    0.29730177F,
                    0.25F,
                    0.2102241F,
                    0.17677669F,
                    0.14865088F,
                    0.125F,
                    0.10511205F,
                    0.088388346F,
                    0.07432544F,
                    0.0625F,
                    0.052556027F,
                    0.044194173F,
                    0.03716272F,
                    0.03125F,
                    0.026278013F,
                    0.022097087F,
                    0.01858136F,
                    0.015625F,
                    0.013139007F,
                    0.011048543F,
                    0.00929068F,
                    0.0078125F,
                    0.0065695033F,
                    0.0055242716F,
                    0.00464534F
                },
                {
                    1.0F,
                    0.70710677F,
                    0.5F,
                    0.35355338F,
                    0.25F,
                    0.17677669F,
                    0.125F,
                    0.088388346F,
                    0.0625F,
                    0.044194173F,
                    0.03125F,
                    0.022097087F,
                    0.015625F,
                    0.011048543F,
                    0.0078125F,
                    0.0055242716F,
                    0.00390625F,
                    0.0027621358F,
                    0.001953125F,
                    0.0013810679F,
                    9.765625E-4F,
                    6.9053395E-4F,
                    4.8828125E-4F,
                    3.4526698E-4F,
                    2.4414062E-4F,
                    1.7263349E-4F,
                    1.2207031E-4F,
                    8.6316744E-5F,
                    6.1035156E-5F,
                    4.3158372E-5F,
                    3.0517578E-5F,
                    2.1579186E-5F
                }
            };
    public static final float[] TAN12 =
            new float[] {
                0.0F,
                0.2679492F,
                0.57735026F,
                1.0F,
                1.7320508F,
                3.732051F,
                1.0E11F,
                -3.732051F,
                -1.7320508F,
                -1.0F,
                -0.57735026F,
                -0.2679492F,
                0.0F,
                0.2679492F,
                0.57735026F,
                1.0F
            };
    private static int[][] reorder_table;
    private static final float[] cs =
            new float[] {
                0.8574929F,
                0.881742F,
                0.94962865F,
                0.9833146F,
                0.9955178F,
                0.9991606F,
                0.9998992F,
                0.99999315F
            };
    private static final float[] ca =
            new float[] {
                -0.51449573F,
                -0.47173196F,
                -0.31337744F,
                -0.1819132F,
                -0.09457419F,
                -0.040965583F,
                -0.014198569F,
                -0.0036999746F
            };
    public static final float[][] win =
            new float[][] {
                {
                    -0.016141215F,
                    -0.05360318F,
                    -0.100707136F,
                    -0.16280818F,
                    -0.5F,
                    -0.38388735F,
                    -0.6206114F,
                    -1.1659756F,
                    -3.8720753F,
                    -4.225629F,
                    -1.519529F,
                    -0.97416484F,
                    -0.73744076F,
                    -1.2071068F,
                    -0.5163616F,
                    -0.45426053F,
                    -0.40715656F,
                    -0.3696946F,
                    -0.3387627F,
                    -0.31242222F,
                    -0.28939587F,
                    -0.26880082F,
                    -0.5F,
                    -0.23251417F,
                    -0.21596715F,
                    -0.20004979F,
                    -0.18449493F,
                    -0.16905846F,
                    -0.15350361F,
                    -0.13758625F,
                    -0.12103922F,
                    -0.20710678F,
                    -0.084752575F,
                    -0.06415752F,
                    -0.041131172F,
                    -0.014790705F
                },
                {
                    -0.016141215F,
                    -0.05360318F,
                    -0.100707136F,
                    -0.16280818F,
                    -0.5F,
                    -0.38388735F,
                    -0.6206114F,
                    -1.1659756F,
                    -3.8720753F,
                    -4.225629F,
                    -1.519529F,
                    -0.97416484F,
                    -0.73744076F,
                    -1.2071068F,
                    -0.5163616F,
                    -0.45426053F,
                    -0.40715656F,
                    -0.3696946F,
                    -0.33908543F,
                    -0.3151181F,
                    -0.29642227F,
                    -0.28184548F,
                    -0.5411961F,
                    -0.2621323F,
                    -0.25387916F,
                    -0.2329629F,
                    -0.19852729F,
                    -0.15233535F,
                    -0.0964964F,
                    -0.03342383F,
                    0.0F,
                    0.0F,
                    0.0F,
                    0.0F,
                    0.0F,
                    0.0F
                },
                {
                    -0.0483008F,
                    -0.15715657F,
                    -0.28325045F,
                    -0.42953748F,
                    -1.2071068F,
                    -0.8242648F,
                    -1.1451749F,
                    -1.769529F,
                    -4.5470223F,
                    -3.489053F,
                    -0.7329629F,
                    -0.15076515F,
                    0.0F,
                    0.0F,
                    0.0F,
                    0.0F,
                    0.0F,
                    0.0F,
                    0.0F,
                    0.0F,
                    0.0F,
                    0.0F,
                    0.0F,
                    0.0F,
                    0.0F,
                    0.0F,
                    0.0F,
                    0.0F,
                    0.0F,
                    0.0F,
                    0.0F,
                    0.0F,
                    0.0F,
                    0.0F,
                    0.0F,
                    0.0F
                },
                {
                    0.0F,
                    0.0F,
                    0.0F,
                    0.0F,
                    0.0F,
                    0.0F,
                    -0.15076514F,
                    -0.7329629F,
                    -3.489053F,
                    -4.5470223F,
                    -1.769529F,
                    -1.1451749F,
                    -0.8313774F,
                    -1.306563F,
                    -0.54142016F,
                    -0.46528974F,
                    -0.4106699F,
                    -0.3700468F,
                    -0.3387627F,
                    -0.31242222F,
                    -0.28939587F,
                    -0.26880082F,
                    -0.5F,
                    -0.23251417F,
                    -0.21596715F,
                    -0.20004979F,
                    -0.18449493F,
                    -0.16905846F,
                    -0.15350361F,
                    -0.13758625F,
                    -0.12103922F,
                    -0.20710678F,
                    -0.084752575F,
                    -0.06415752F,
                    -0.041131172F,
                    -0.014790705F
                }
            };
    public LayerIIIDecoder.Sftable sftable;
    public static final int[][][] nr_of_sfb_block =
            new int[][][] {
                {{6, 5, 5, 5}, {9, 9, 9, 9}, {6, 9, 9, 9}},
                {{6, 5, 7, 3}, {9, 9, 12, 6}, {6, 9, 12, 6}},
                {{11, 10, 0, 0}, {18, 18, 0, 0}, {15, 18, 0, 0}},
                {{7, 7, 7, 0}, {12, 12, 12, 0}, {6, 15, 12, 0}},
                {{6, 6, 6, 3}, {12, 9, 9, 6}, {6, 12, 9, 6}},
                {{8, 8, 5, 0}, {15, 12, 9, 0}, {6, 18, 9, 0}}
            };

    public LayerIIIDecoder(
            Bitstream bitstream,
            Header header,
            SynthesisFilter synthesisFilter,
            SynthesisFilter synthesisFilter1,
            Obuffer obuffer,
            int i) {
        huffcodetab.inithuff();
        this.is_1d = new int[580];
        this.ro = new float[2][32][18];
        this.lr = new float[2][32][18];
        this.out_1d = new float[576];
        this.prevblck = new float[2][576];
        this.k = new float[2][576];
        this.nonzero = new int[2];
        this.III_scalefac_t = new LayerIIIDecoder.temporaire2[2];
        this.III_scalefac_t[0] = new LayerIIIDecoder.temporaire2();
        this.III_scalefac_t[1] = new LayerIIIDecoder.temporaire2();
        this.scalefac = this.III_scalefac_t;
        this.sfBandIndex = new LayerIIIDecoder.SBI[9];
        int[] j =
                new int[] {
                    0, 6, 12, 18, 24, 30, 36, 44, 54, 66, 80, 96, 116, 140, 168, 200, 238, 284, 336,
                    396, 464, 522, 576
                };
        int[] kx = new int[] {0, 4, 8, 12, 18, 24, 32, 42, 56, 74, 100, 132, 174, 192};
        int[] l =
                new int[] {
                    0, 6, 12, 18, 24, 30, 36, 44, 54, 66, 80, 96, 114, 136, 162, 194, 232, 278, 330,
                    394, 464, 540, 576
                };
        int[] m = new int[] {0, 4, 8, 12, 18, 26, 36, 48, 62, 80, 104, 136, 180, 192};
        int[] n =
                new int[] {
                    0, 6, 12, 18, 24, 30, 36, 44, 54, 66, 80, 96, 116, 140, 168, 200, 238, 284, 336,
                    396, 464, 522, 576
                };
        int[] o = new int[] {0, 4, 8, 12, 18, 26, 36, 48, 62, 80, 104, 134, 174, 192};
        int[] p =
                new int[] {
                    0, 4, 8, 12, 16, 20, 24, 30, 36, 44, 52, 62, 74, 90, 110, 134, 162, 196, 238,
                    288, 342, 418, 576
                };
        int[] q = new int[] {0, 4, 8, 12, 16, 22, 30, 40, 52, 66, 84, 106, 136, 192};
        int[] r =
                new int[] {
                    0, 4, 8, 12, 16, 20, 24, 30, 36, 42, 50, 60, 72, 88, 106, 128, 156, 190, 230,
                    276, 330, 384, 576
                };
        int[] s = new int[] {0, 4, 8, 12, 16, 22, 28, 38, 50, 64, 80, 100, 126, 192};
        int[] t =
                new int[] {
                    0, 4, 8, 12, 16, 20, 24, 30, 36, 44, 54, 66, 82, 102, 126, 156, 194, 240, 296,
                    364, 448, 550, 576
                };
        int[] u = new int[] {0, 4, 8, 12, 16, 22, 30, 42, 58, 78, 104, 138, 180, 192};
        int[] vx =
                new int[] {
                    0, 6, 12, 18, 24, 30, 36, 44, 54, 66, 80, 96, 116, 140, 168, 200, 238, 284, 336,
                    396, 464, 522, 576
                };
        int[] wx = new int[] {0, 4, 8, 12, 18, 26, 36, 48, 62, 80, 104, 134, 174, 192};
        int[] xx =
                new int[] {
                    0, 6, 12, 18, 24, 30, 36, 44, 54, 66, 80, 96, 116, 140, 168, 200, 238, 284, 336,
                    396, 464, 522, 576
                };
        int[] yx = new int[] {0, 4, 8, 12, 18, 26, 36, 48, 62, 80, 104, 134, 174, 192};
        int[] z =
                new int[] {
                    0, 12, 24, 36, 48, 60, 72, 88, 108, 132, 160, 192, 232, 280, 336, 400, 476, 566,
                    568, 570, 572, 574, 576
                };
        int[] ba = new int[] {0, 8, 16, 24, 36, 52, 72, 96, 124, 160, 162, 164, 166, 192};
        this.sfBandIndex[0] = new LayerIIIDecoder.SBI(j, kx);
        this.sfBandIndex[1] = new LayerIIIDecoder.SBI(l, m);
        this.sfBandIndex[2] = new LayerIIIDecoder.SBI(n, o);
        this.sfBandIndex[3] = new LayerIIIDecoder.SBI(p, q);
        this.sfBandIndex[4] = new LayerIIIDecoder.SBI(r, s);
        this.sfBandIndex[5] = new LayerIIIDecoder.SBI(t, u);
        this.sfBandIndex[6] = new LayerIIIDecoder.SBI(vx, wx);
        this.sfBandIndex[7] = new LayerIIIDecoder.SBI(xx, yx);
        this.sfBandIndex[8] = new LayerIIIDecoder.SBI(z, ba);
        if (reorder_table == null) {
            reorder_table = new int[9][];

            for (int bb = 0; bb < 9; bb++) {
                reorder_table[bb] = reorder(this.sfBandIndex[bb].s);
            }
        }

        int[] bf = new int[] {0, 6, 11, 16, 21};
        int[] bc = new int[] {0, 6, 12};
        this.sftable = new LayerIIIDecoder.Sftable(bf, bc);
        this.scalefac_buffer = new int[54];
        this.stream = bitstream;
        this.header = header;
        this.filter1 = synthesisFilter;
        this.filter2 = synthesisFilter1;
        this.buffer = obuffer;
        this.which_channels = i;
        this.frame_start = 0;
        this.channels = this.header.mode() == 3 ? 1 : 2;
        this.max_gr = this.header.version() == 1 ? 2 : 1;
        this.sfreq =
                this.header.sample_frequency()
                        + (this.header.version() == 1 ? 3 : (this.header.version() == 2 ? 6 : 0));
        if (this.channels == 2) {
            switch (this.which_channels) {
                case 0:
                default:
                    this.first_channel = 0;
                    this.last_channel = 1;
                    break;
                case 1:
                case 3:
                    this.first_channel = this.last_channel = 0;
                    break;
                case 2:
                    this.first_channel = this.last_channel = 1;
            }
        } else {
            this.first_channel = this.last_channel = 0;
        }

        for (int bd = 0; bd < 2; bd++) {
            for (int be = 0; be < 576; be++) {
                this.prevblck[bd][be] = 0.0F;
            }
        }

        this.nonzero[0] = this.nonzero[1] = 576;
        this.br = new BitReserve();
        this.si = new LayerIIIDecoder.III_side_info_t();
    }

    public void seek_notify() {
        this.frame_start = 0;

        for (int i = 0; i < 2; i++) {
            for (int j = 0; j < 576; j++) {
                this.prevblck[i][j] = 0.0F;
            }
        }

        this.br = new BitReserve();
    }

    @Override
    public void decodeFrame() {
        this.decode();
    }

    public void decode() {
        int i = this.header.slots();
        this.get_side_info();

        for (int p = 0; p < i; p++) {
            this.br.hputbuf(this.stream.get_bits(8));
        }

        int n = this.br.hsstell() >>> 3;
        int j;
        if ((j = this.br.hsstell() & 7) != 0) {
            this.br.hgetbits(8 - j);
            n++;
        }

        int o = this.frame_start - n - this.si.main_data_begin;
        this.frame_start += i;
        if (o >= 0) {
            if (n > 4096) {
                this.frame_start -= 4096;
                this.br.rewindNbytes(4096);
            }

            while (o > 0) {
                this.br.hgetbits(8);
                o--;
            }

            for (int kx = 0; kx < this.max_gr; kx++) {
                for (int l = 0; l < this.channels; l++) {
                    this.part2_start = this.br.hsstell();
                    if (this.header.version() == 1) {
                        this.get_scale_factors(l, kx);
                    } else {
                        this.get_LSF_scale_factors(l, kx);
                    }

                    this.huffman_decode(l, kx);
                    this.dequantize_sample(this.ro[l], l, kx);
                }

                this.stereo(kx);
                if (this.which_channels == 3 && this.channels > 1) {
                    this.do_downmix();
                }

                for (int q = this.first_channel; q <= this.last_channel; q++) {
                    this.reorder(this.lr[q], q, kx);
                    this.antialias(q, kx);
                    this.hybrid(q, kx);

                    for (int c = 18; c < 576; c += 36) {
                        for (int b = 1; b < 18; b += 2) {
                            this.out_1d[c + b] = -this.out_1d[c + b];
                        }
                    }

                    if (q != 0 && this.which_channels != 2) {
                        for (int s = 0; s < 18; s++) {
                            int t = 0;

                            for (int e = 0; e < 576; e += 18) {
                                this.samples2[t] = this.out_1d[e + s];
                                t++;
                            }

                            this.filter2.input_samples(this.samples2);
                            this.filter2.calculate_pcm_samples(this.buffer);
                        }
                    } else {
                        for (int r = 0; r < 18; r++) {
                            int m = 0;

                            for (int d = 0; d < 576; d += 18) {
                                this.samples1[m] = this.out_1d[d + r];
                                m++;
                            }

                            this.filter1.input_samples(this.samples1);
                            this.filter1.calculate_pcm_samples(this.buffer);
                        }
                    }
                }
            }

            this.counter++;
            this.buffer.write_buffer(1);
        }
    }

    private boolean get_side_info() {
        if (this.header.version() == 1) {
            this.si.main_data_begin = this.stream.get_bits(9);
            if (this.channels == 1) {
                this.si.private_bits = this.stream.get_bits(5);
            } else {
                this.si.private_bits = this.stream.get_bits(3);
            }

            for (int i = 0; i < this.channels; i++) {
                this.si.ch[i].scfsi[0] = this.stream.get_bits(1);
                this.si.ch[i].scfsi[1] = this.stream.get_bits(1);
                this.si.ch[i].scfsi[2] = this.stream.get_bits(1);
                this.si.ch[i].scfsi[3] = this.stream.get_bits(1);
            }

            for (int j = 0; j < 2; j++) {
                for (int kx = 0; kx < this.channels; kx++) {
                    this.si.ch[kx].gr[j].part2_3_length = this.stream.get_bits(12);
                    this.si.ch[kx].gr[j].big_values = this.stream.get_bits(9);
                    this.si.ch[kx].gr[j].global_gain = this.stream.get_bits(8);
                    this.si.ch[kx].gr[j].scalefac_compress = this.stream.get_bits(4);
                    this.si.ch[kx].gr[j].window_switching_flag = this.stream.get_bits(1);
                    if (this.si.ch[kx].gr[j].window_switching_flag != 0) {
                        this.si.ch[kx].gr[j].block_type = this.stream.get_bits(2);
                        this.si.ch[kx].gr[j].mixed_block_flag = this.stream.get_bits(1);
                        this.si.ch[kx].gr[j].table_select[0] = this.stream.get_bits(5);
                        this.si.ch[kx].gr[j].table_select[1] = this.stream.get_bits(5);
                        this.si.ch[kx].gr[j].subblock_gain[0] = this.stream.get_bits(3);
                        this.si.ch[kx].gr[j].subblock_gain[1] = this.stream.get_bits(3);
                        this.si.ch[kx].gr[j].subblock_gain[2] = this.stream.get_bits(3);
                        if (this.si.ch[kx].gr[j].block_type == 0) {
                            return false;
                        }

                        if (this.si.ch[kx].gr[j].block_type == 2
                                && this.si.ch[kx].gr[j].mixed_block_flag == 0) {
                            this.si.ch[kx].gr[j].region0_count = 8;
                        } else {
                            this.si.ch[kx].gr[j].region0_count = 7;
                        }

                        this.si.ch[kx].gr[j].region1_count =
                                20 - this.si.ch[kx].gr[j].region0_count;
                    } else {
                        this.si.ch[kx].gr[j].table_select[0] = this.stream.get_bits(5);
                        this.si.ch[kx].gr[j].table_select[1] = this.stream.get_bits(5);
                        this.si.ch[kx].gr[j].table_select[2] = this.stream.get_bits(5);
                        this.si.ch[kx].gr[j].region0_count = this.stream.get_bits(4);
                        this.si.ch[kx].gr[j].region1_count = this.stream.get_bits(3);
                        this.si.ch[kx].gr[j].block_type = 0;
                    }

                    this.si.ch[kx].gr[j].preflag = this.stream.get_bits(1);
                    this.si.ch[kx].gr[j].scalefac_scale = this.stream.get_bits(1);
                    this.si.ch[kx].gr[j].count1table_select = this.stream.get_bits(1);
                }
            }
        } else {
            this.si.main_data_begin = this.stream.get_bits(8);
            if (this.channels == 1) {
                this.si.private_bits = this.stream.get_bits(1);
            } else {
                this.si.private_bits = this.stream.get_bits(2);
            }

            for (int l = 0; l < this.channels; l++) {
                this.si.ch[l].gr[0].part2_3_length = this.stream.get_bits(12);
                this.si.ch[l].gr[0].big_values = this.stream.get_bits(9);
                this.si.ch[l].gr[0].global_gain = this.stream.get_bits(8);
                this.si.ch[l].gr[0].scalefac_compress = this.stream.get_bits(9);
                this.si.ch[l].gr[0].window_switching_flag = this.stream.get_bits(1);
                if (this.si.ch[l].gr[0].window_switching_flag != 0) {
                    this.si.ch[l].gr[0].block_type = this.stream.get_bits(2);
                    this.si.ch[l].gr[0].mixed_block_flag = this.stream.get_bits(1);
                    this.si.ch[l].gr[0].table_select[0] = this.stream.get_bits(5);
                    this.si.ch[l].gr[0].table_select[1] = this.stream.get_bits(5);
                    this.si.ch[l].gr[0].subblock_gain[0] = this.stream.get_bits(3);
                    this.si.ch[l].gr[0].subblock_gain[1] = this.stream.get_bits(3);
                    this.si.ch[l].gr[0].subblock_gain[2] = this.stream.get_bits(3);
                    if (this.si.ch[l].gr[0].block_type == 0) {
                        return false;
                    }

                    if (this.si.ch[l].gr[0].block_type == 2
                            && this.si.ch[l].gr[0].mixed_block_flag == 0) {
                        this.si.ch[l].gr[0].region0_count = 8;
                    } else {
                        this.si.ch[l].gr[0].region0_count = 7;
                        this.si.ch[l].gr[0].region1_count = 20 - this.si.ch[l].gr[0].region0_count;
                    }
                } else {
                    this.si.ch[l].gr[0].table_select[0] = this.stream.get_bits(5);
                    this.si.ch[l].gr[0].table_select[1] = this.stream.get_bits(5);
                    this.si.ch[l].gr[0].table_select[2] = this.stream.get_bits(5);
                    this.si.ch[l].gr[0].region0_count = this.stream.get_bits(4);
                    this.si.ch[l].gr[0].region1_count = this.stream.get_bits(3);
                    this.si.ch[l].gr[0].block_type = 0;
                }

                this.si.ch[l].gr[0].scalefac_scale = this.stream.get_bits(1);
                this.si.ch[l].gr[0].count1table_select = this.stream.get_bits(1);
            }
        }

        return true;
    }

    private void get_scale_factors(int i, int j) {
        LayerIIIDecoder.gr_info_s gr_info_s1 = this.si.ch[i].gr[j];
        int m = gr_info_s1.scalefac_compress;
        int n = slen[0][m];
        int o = slen[1][m];
        if (gr_info_s1.window_switching_flag != 0 && gr_info_s1.block_type == 2) {
            if (gr_info_s1.mixed_block_flag != 0) {
                for (int kx = 0; kx < 8; kx++) {
                    this.scalefac[i].l[kx] =
                            this.br.hgetbits(slen[0][gr_info_s1.scalefac_compress]);
                }

                for (int p = 3; p < 6; p++) {
                    for (int l = 0; l < 3; l++) {
                        this.scalefac[i].s[l][p] =
                                this.br.hgetbits(slen[0][gr_info_s1.scalefac_compress]);
                    }
                }

                for (int q = 6; q < 12; q++) {
                    for (int r = 0; r < 3; r++) {
                        this.scalefac[i].s[r][q] =
                                this.br.hgetbits(slen[1][gr_info_s1.scalefac_compress]);
                    }
                }

                byte b = 12;

                for (int s = 0; s < 3; s++) {
                    this.scalefac[i].s[s][b] = 0;
                }
            } else {
                this.scalefac[i].s[0][0] = this.br.hgetbits(n);
                this.scalefac[i].s[1][0] = this.br.hgetbits(n);
                this.scalefac[i].s[2][0] = this.br.hgetbits(n);
                this.scalefac[i].s[0][1] = this.br.hgetbits(n);
                this.scalefac[i].s[1][1] = this.br.hgetbits(n);
                this.scalefac[i].s[2][1] = this.br.hgetbits(n);
                this.scalefac[i].s[0][2] = this.br.hgetbits(n);
                this.scalefac[i].s[1][2] = this.br.hgetbits(n);
                this.scalefac[i].s[2][2] = this.br.hgetbits(n);
                this.scalefac[i].s[0][3] = this.br.hgetbits(n);
                this.scalefac[i].s[1][3] = this.br.hgetbits(n);
                this.scalefac[i].s[2][3] = this.br.hgetbits(n);
                this.scalefac[i].s[0][4] = this.br.hgetbits(n);
                this.scalefac[i].s[1][4] = this.br.hgetbits(n);
                this.scalefac[i].s[2][4] = this.br.hgetbits(n);
                this.scalefac[i].s[0][5] = this.br.hgetbits(n);
                this.scalefac[i].s[1][5] = this.br.hgetbits(n);
                this.scalefac[i].s[2][5] = this.br.hgetbits(n);
                this.scalefac[i].s[0][6] = this.br.hgetbits(o);
                this.scalefac[i].s[1][6] = this.br.hgetbits(o);
                this.scalefac[i].s[2][6] = this.br.hgetbits(o);
                this.scalefac[i].s[0][7] = this.br.hgetbits(o);
                this.scalefac[i].s[1][7] = this.br.hgetbits(o);
                this.scalefac[i].s[2][7] = this.br.hgetbits(o);
                this.scalefac[i].s[0][8] = this.br.hgetbits(o);
                this.scalefac[i].s[1][8] = this.br.hgetbits(o);
                this.scalefac[i].s[2][8] = this.br.hgetbits(o);
                this.scalefac[i].s[0][9] = this.br.hgetbits(o);
                this.scalefac[i].s[1][9] = this.br.hgetbits(o);
                this.scalefac[i].s[2][9] = this.br.hgetbits(o);
                this.scalefac[i].s[0][10] = this.br.hgetbits(o);
                this.scalefac[i].s[1][10] = this.br.hgetbits(o);
                this.scalefac[i].s[2][10] = this.br.hgetbits(o);
                this.scalefac[i].s[0][11] = this.br.hgetbits(o);
                this.scalefac[i].s[1][11] = this.br.hgetbits(o);
                this.scalefac[i].s[2][11] = this.br.hgetbits(o);
                this.scalefac[i].s[0][12] = 0;
                this.scalefac[i].s[1][12] = 0;
                this.scalefac[i].s[2][12] = 0;
            }
        } else {
            if (this.si.ch[i].scfsi[0] == 0 || j == 0) {
                this.scalefac[i].l[0] = this.br.hgetbits(n);
                this.scalefac[i].l[1] = this.br.hgetbits(n);
                this.scalefac[i].l[2] = this.br.hgetbits(n);
                this.scalefac[i].l[3] = this.br.hgetbits(n);
                this.scalefac[i].l[4] = this.br.hgetbits(n);
                this.scalefac[i].l[5] = this.br.hgetbits(n);
            }

            if (this.si.ch[i].scfsi[1] == 0 || j == 0) {
                this.scalefac[i].l[6] = this.br.hgetbits(n);
                this.scalefac[i].l[7] = this.br.hgetbits(n);
                this.scalefac[i].l[8] = this.br.hgetbits(n);
                this.scalefac[i].l[9] = this.br.hgetbits(n);
                this.scalefac[i].l[10] = this.br.hgetbits(n);
            }

            if (this.si.ch[i].scfsi[2] == 0 || j == 0) {
                this.scalefac[i].l[11] = this.br.hgetbits(o);
                this.scalefac[i].l[12] = this.br.hgetbits(o);
                this.scalefac[i].l[13] = this.br.hgetbits(o);
                this.scalefac[i].l[14] = this.br.hgetbits(o);
                this.scalefac[i].l[15] = this.br.hgetbits(o);
            }

            if (this.si.ch[i].scfsi[3] == 0 || j == 0) {
                this.scalefac[i].l[16] = this.br.hgetbits(o);
                this.scalefac[i].l[17] = this.br.hgetbits(o);
                this.scalefac[i].l[18] = this.br.hgetbits(o);
                this.scalefac[i].l[19] = this.br.hgetbits(o);
                this.scalefac[i].l[20] = this.br.hgetbits(o);
            }

            this.scalefac[i].l[21] = 0;
            this.scalefac[i].l[22] = 0;
        }
    }

    private void get_LSF_scale_data(int i, int j) {
        int m = this.header.mode_extension();
        byte c = 0;
        LayerIIIDecoder.gr_info_s gr_info_s1 = this.si.ch[i].gr[j];
        int kx = gr_info_s1.scalefac_compress;
        byte b;
        if (gr_info_s1.block_type == 2) {
            if (gr_info_s1.mixed_block_flag == 0) {
                b = 1;
            } else if (gr_info_s1.mixed_block_flag == 1) {
                b = 2;
            } else {
                b = 0;
            }
        } else {
            b = 0;
        }

        if (m != 1 && m != 3 || i != 1) {
            if (kx < 400) {
                this.new_slen[0] = (kx >>> 4) / 5;
                this.new_slen[1] = (kx >>> 4) % 5;
                this.new_slen[2] = (kx & 15) >>> 2;
                this.new_slen[3] = kx & 3;
                this.si.ch[i].gr[j].preflag = 0;
                c = 0;
            } else if (kx < 500) {
                this.new_slen[0] = (kx - 400 >>> 2) / 5;
                this.new_slen[1] = (kx - 400 >>> 2) % 5;
                this.new_slen[2] = kx - 400 & 3;
                this.new_slen[3] = 0;
                this.si.ch[i].gr[j].preflag = 0;
                c = 1;
            } else if (kx < 512) {
                this.new_slen[0] = (kx - 500) / 3;
                this.new_slen[1] = (kx - 500) % 3;
                this.new_slen[2] = 0;
                this.new_slen[3] = 0;
                this.si.ch[i].gr[j].preflag = 1;
                c = 2;
            }
        }

        if ((m == 1 || m == 3) && i == 1) {
            int l = kx >>> 1;
            if (l < 180) {
                this.new_slen[0] = l / 36;
                this.new_slen[1] = l % 36 / 6;
                this.new_slen[2] = l % 36 % 6;
                this.new_slen[3] = 0;
                this.si.ch[i].gr[j].preflag = 0;
                c = 3;
            } else if (l < 244) {
                this.new_slen[0] = (l - 180 & 63) >>> 4;
                this.new_slen[1] = (l - 180 & 15) >>> 2;
                this.new_slen[2] = l - 180 & 3;
                this.new_slen[3] = 0;
                this.si.ch[i].gr[j].preflag = 0;
                c = 4;
            } else if (l < 255) {
                this.new_slen[0] = (l - 244) / 3;
                this.new_slen[1] = (l - 244) % 3;
                this.new_slen[2] = 0;
                this.new_slen[3] = 0;
                this.si.ch[i].gr[j].preflag = 0;
                c = 5;
            }
        }

        for (int o = 0; o < 45; o++) {
            this.scalefac_buffer[o] = 0;
        }

        int n = 0;

        for (int q = 0; q < 4; q++) {
            for (int p = 0; p < nr_of_sfb_block[c][b][q]; p++) {
                this.scalefac_buffer[n] =
                        this.new_slen[q] == 0 ? 0 : this.br.hgetbits(this.new_slen[q]);
                n++;
            }
        }
    }

    private void get_LSF_scale_factors(int i, int j) {
        int kx = 0;
        LayerIIIDecoder.gr_info_s gr_info_s1 = this.si.ch[i].gr[j];
        this.get_LSF_scale_data(i, j);
        if (gr_info_s1.window_switching_flag == 0 || gr_info_s1.block_type != 2) {
            for (int p = 0; p < 21; p++) {
                this.scalefac[i].l[p] = this.scalefac_buffer[kx];
                kx++;
            }

            this.scalefac[i].l[21] = 0;
            this.scalefac[i].l[22] = 0;
        } else if (gr_info_s1.mixed_block_flag != 0) {
            for (int l = 0; l < 8; l++) {
                this.scalefac[i].l[l] = this.scalefac_buffer[kx];
                kx++;
            }

            for (int n = 3; n < 12; n++) {
                for (int m = 0; m < 3; m++) {
                    this.scalefac[i].s[m][n] = this.scalefac_buffer[kx];
                    kx++;
                }
            }

            for (int q = 0; q < 3; q++) {
                this.scalefac[i].s[q][12] = 0;
            }
        } else {
            for (int o = 0; o < 12; o++) {
                for (int r = 0; r < 3; r++) {
                    this.scalefac[i].s[r][o] = this.scalefac_buffer[kx];
                    kx++;
                }
            }

            for (int s = 0; s < 3; s++) {
                this.scalefac[i].s[s][12] = 0;
            }
        }
    }

    private void huffman_decode(int i, int j) {
        this.x[0] = 0;
        this.y[0] = 0;
        this.v[0] = 0;
        this.w[0] = 0;
        int kx = this.part2_start + this.si.ch[i].gr[j].part2_3_length;
        int m;
        int n;
        if (this.si.ch[i].gr[j].window_switching_flag != 0 && this.si.ch[i].gr[j].block_type == 2) {
            m = this.sfreq == 8 ? 72 : 36;
            n = 576;
        } else {
            int p = this.si.ch[i].gr[j].region0_count + 1;
            int q = p + this.si.ch[i].gr[j].region1_count + 1;
            if (q > this.sfBandIndex[this.sfreq].l.length - 1) {
                q = this.sfBandIndex[this.sfreq].l.length - 1;
            }

            m = this.sfBandIndex[this.sfreq].l[p];
            n = this.sfBandIndex[this.sfreq].l[q];
        }

        int o = 0;

        for (int b = 0; b < this.si.ch[i].gr[j].big_values << 1; b += 2) {
            huffcodetab huffcodetab1;
            if (b < m) {
                huffcodetab1 = huffcodetab.ht[this.si.ch[i].gr[j].table_select[0]];
            } else if (b < n) {
                huffcodetab1 = huffcodetab.ht[this.si.ch[i].gr[j].table_select[1]];
            } else {
                huffcodetab1 = huffcodetab.ht[this.si.ch[i].gr[j].table_select[2]];
            }

            huffcodetab.huffman_decoder(huffcodetab1, this.x, this.y, this.v, this.w, this.br);
            this.is_1d[o++] = this.x[0];
            this.is_1d[o++] = this.y[0];
            this.CheckSumHuff = this.CheckSumHuff + this.x[0] + this.y[0];
        }

        huffcodetab huffcodetab2 = huffcodetab.ht[this.si.ch[i].gr[j].count1table_select + 32];

        int l;
        for (l = this.br.hsstell(); l < kx && o < 576; l = this.br.hsstell()) {
            huffcodetab.huffman_decoder(huffcodetab2, this.x, this.y, this.v, this.w, this.br);
            this.is_1d[o++] = this.v[0];
            this.is_1d[o++] = this.w[0];
            this.is_1d[o++] = this.x[0];
            this.is_1d[o++] = this.y[0];
            this.CheckSumHuff = this.CheckSumHuff + this.v[0] + this.w[0] + this.x[0] + this.y[0];
        }

        if (l > kx) {
            this.br.rewindNbits(l - kx);
            o -= 4;
        }

        l = this.br.hsstell();
        if (l < kx) {
            this.br.hgetbits(kx - l);
        }

        if (o < 576) {
            this.nonzero[i] = o;
        } else {
            this.nonzero[i] = 576;
        }

        if (o < 0) {
            o = 0;
        }

        while (o < 576) {
            this.is_1d[o] = 0;
            o++;
        }
    }

    private void i_stereo_k_values(int i, int j, int k) {
        if (i == 0) {
            this.k[0][k] = 1.0F;
            this.k[1][k] = 1.0F;
        } else if ((i & 1) != 0) {
            this.k[0][k] = io[j][i + 1 >>> 1];
            this.k[1][k] = 1.0F;
        } else {
            this.k[0][k] = 1.0F;
            this.k[1][k] = io[j][i >>> 1];
        }
    }

    private void dequantize_sample(float[][] f, int i, int j) {
        LayerIIIDecoder.gr_info_s gr_info_s1 = this.si.ch[i].gr[j];
        int kx = 0;
        int m = 0;
        int n = 0;
        int o = 0;
        float[][] h = f;
        int l;
        if (gr_info_s1.window_switching_flag == 0 || gr_info_s1.block_type != 2) {
            l = this.sfBandIndex[this.sfreq].l[1];
        } else if (gr_info_s1.mixed_block_flag != 0) {
            l = this.sfBandIndex[this.sfreq].l[1];
        } else {
            n = this.sfBandIndex[this.sfreq].s[1];
            l = (n << 2) - n;
            m = 0;
        }

        float g = (float) Math.pow(2.0, 0.25 * (gr_info_s1.global_gain - 210.0));

        for (int q = 0; q < this.nonzero[i]; q++) {
            int r = q % 18;
            int s = (q - r) / 18;
            if (this.is_1d[q] == 0) {
                h[s][r] = 0.0F;
            } else {
                int t = this.is_1d[q];
                if (t < t_43.length) {
                    if (this.is_1d[q] > 0) {
                        h[s][r] = g * t_43[t];
                    } else if (-t < t_43.length) {
                        h[s][r] = -g * t_43[-t];
                    } else {
                        h[s][r] = -g * (float) Math.pow(-t, 1.3333333333333333);
                    }
                } else if (this.is_1d[q] > 0) {
                    h[s][r] = g * (float) Math.pow(t, 1.3333333333333333);
                } else {
                    h[s][r] = -g * (float) Math.pow(-t, 1.3333333333333333);
                }
            }
        }

        for (int u = 0; u < this.nonzero[i]; u++) {
            int wx = u % 18;
            int yx = (u - wx) / 18;
            if (o == l) {
                if (gr_info_s1.window_switching_flag == 0 || gr_info_s1.block_type != 2) {
                    l = this.sfBandIndex[this.sfreq].l[++kx + 1];
                } else if (gr_info_s1.mixed_block_flag != 0) {
                    if (o == this.sfBandIndex[this.sfreq].l[8]) {
                        l = this.sfBandIndex[this.sfreq].s[4];
                        l = (l << 2) - l;
                        kx = 3;
                        n = this.sfBandIndex[this.sfreq].s[4] - this.sfBandIndex[this.sfreq].s[3];
                        m = this.sfBandIndex[this.sfreq].s[3];
                        m = (m << 2) - m;
                    } else if (o < this.sfBandIndex[this.sfreq].l[8]) {
                        l = this.sfBandIndex[this.sfreq].l[++kx + 1];
                    } else {
                        l = this.sfBandIndex[this.sfreq].s[++kx + 1];
                        l = (l << 2) - l;
                        m = this.sfBandIndex[this.sfreq].s[kx];
                        n = this.sfBandIndex[this.sfreq].s[kx + 1] - m;
                        m = (m << 2) - m;
                    }
                } else {
                    l = this.sfBandIndex[this.sfreq].s[++kx + 1];
                    l = (l << 2) - l;
                    m = this.sfBandIndex[this.sfreq].s[kx];
                    n = this.sfBandIndex[this.sfreq].s[kx + 1] - m;
                    m = (m << 2) - m;
                }
            }

            if (gr_info_s1.window_switching_flag == 0
                    || (gr_info_s1.block_type != 2 || gr_info_s1.mixed_block_flag != 0)
                            && (gr_info_s1.block_type != 2
                                    || gr_info_s1.mixed_block_flag == 0
                                    || u < 36)) {
                int bb = this.scalefac[i].l[kx];
                if (gr_info_s1.preflag != 0) {
                    bb += pretab[kx];
                }

                bb <<= gr_info_s1.scalefac_scale;
                h[yx][wx] = h[yx][wx] * two_to_negative_half_pow[bb];
            } else {
                int p = (o - m) / n;
                int ba = this.scalefac[i].s[p][kx] << gr_info_s1.scalefac_scale;
                ba += gr_info_s1.subblock_gain[p] << 2;
                h[yx][wx] = h[yx][wx] * two_to_negative_half_pow[ba];
            }

            o++;
        }

        for (int vx = this.nonzero[i]; vx < 576; vx++) {
            int xx = vx % 18;
            int z = (vx - xx) / 18;
            if (xx < 0) {
                xx = 0;
            }

            if (z < 0) {
                z = 0;
            }

            h[z][xx] = 0.0F;
        }
    }

    private void reorder(float[][] f, int i, int j) {
        LayerIIIDecoder.gr_info_s gr_info_s1 = this.si.ch[i].gr[j];
        float[][] g = f;
        if (gr_info_s1.window_switching_flag != 0 && gr_info_s1.block_type == 2) {
            for (int u = 0; u < 576; u++) {
                this.out_1d[u] = 0.0F;
            }

            if (gr_info_s1.mixed_block_flag != 0) {
                for (int vx = 0; vx < 36; vx++) {
                    int xx = vx % 18;
                    int ba = (vx - xx) / 18;
                    this.out_1d[vx] = g[ba][xx];
                }

                for (int m = 3; m < 13; m++) {
                    int n = this.sfBandIndex[this.sfreq].s[m];
                    int o = this.sfBandIndex[this.sfreq].s[m + 1] - n;
                    int yx = (n << 2) - n;
                    int kx = 0;

                    for (int b = 0; kx < o; b += 3) {
                        int p = yx + kx;
                        int q = yx + b;
                        int bb = p % 18;
                        int t = (p - bb) / 18;
                        this.out_1d[q] = g[t][bb];
                        p += o;
                        q++;
                        bb = p % 18;
                        t = (p - bb) / 18;
                        this.out_1d[q] = g[t][bb];
                        p += o;
                        q++;
                        bb = p % 18;
                        t = (p - bb) / 18;
                        this.out_1d[q] = g[t][bb];
                        kx++;
                    }
                }
            } else {
                for (int wx = 0; wx < 576; wx++) {
                    int z = reorder_table[this.sfreq][wx];
                    int bc = z % 18;
                    int bd = (z - bc) / 18;
                    this.out_1d[wx] = g[bd][bc];
                }
            }
        } else {
            for (int l = 0; l < 576; l++) {
                int r = l % 18;
                int s = (l - r) / 18;
                this.out_1d[l] = g[s][r];
            }
        }
    }

    private void stereo(int i) {
        if (this.channels == 1) {
            for (int j = 0; j < 32; j++) {
                for (int b = 0; b < 18; b += 3) {
                    this.lr[0][j][b] = this.ro[0][j][b];
                    this.lr[0][j][b + 1] = this.ro[0][j][b + 1];
                    this.lr[0][j][b + 2] = this.ro[0][j][b + 2];
                }
            }
        } else {
            LayerIIIDecoder.gr_info_s gr_info_s1 = this.si.ch[0].gr[i];
            int kx = this.header.mode_extension();
            boolean bl = this.header.mode() == 1 && (kx & 2) != 0;
            boolean bl1 = this.header.mode() == 1 && (kx & 1) != 0;
            boolean bl2 = this.header.version() == 0 || this.header.version() == 2;
            int q = gr_info_s1.scalefac_compress & 1;

            for (int m = 0; m < 576; m++) {
                this.is_pos[m] = 7;
                this.is_ratio[m] = 0.0F;
            }

            if (bl1) {
                if (gr_info_s1.window_switching_flag != 0 && gr_info_s1.block_type == 2) {
                    if (gr_info_s1.mixed_block_flag != 0) {
                        int cd = 0;

                        for (int ce = 0; ce < 3; ce++) {
                            int t = 2;

                            for (int bk = 12; bk >= 3; bk--) {
                                int bs = this.sfBandIndex[this.sfreq].s[bk];
                                int by = this.sfBandIndex[this.sfreq].s[bk + 1] - bs;

                                for (int bt = (bs << 2) - bs + (ce + 1) * by - 1; by > 0; bt--) {
                                    if (this.ro[1][bt / 18][bt % 18] != 0.0F) {
                                        t = bk;
                                        bk = -10;
                                        by = -10;
                                    }

                                    by--;
                                }
                            }

                            int bm = t + 1;
                            if (bm > cd) {
                                cd = bm;
                            }

                            while (bm < 12) {
                                int cb = this.sfBandIndex[this.sfreq].s[bm];
                                int z = this.sfBandIndex[this.sfreq].s[bm + 1] - cb;
                                int bu = (cb << 2) - cb + ce * z;

                                while (z > 0) {
                                    this.is_pos[bu] = this.scalefac[1].s[ce][bm];
                                    if (this.is_pos[bu] != 7) {
                                        if (bl2) {
                                            this.i_stereo_k_values(this.is_pos[bu], q, bu);
                                        } else {
                                            this.is_ratio[bu] = TAN12[this.is_pos[bu]];
                                        }
                                    }

                                    bu++;
                                    z--;
                                }

                                bm++;
                            }

                            bm = this.sfBandIndex[this.sfreq].s[10];
                            int ba = this.sfBandIndex[this.sfreq].s[11] - bm;
                            bm = (bm << 2) - bm + ce * ba;
                            int cc = this.sfBandIndex[this.sfreq].s[11];
                            ba = this.sfBandIndex[this.sfreq].s[12] - cc;
                            int bv = (cc << 2) - cc + ce * ba;

                            while (ba > 0) {
                                this.is_pos[bv] = this.is_pos[bm];
                                if (bl2) {
                                    this.k[0][bv] = this.k[0][bm];
                                    this.k[1][bv] = this.k[1][bm];
                                } else {
                                    this.is_ratio[bv] = this.is_ratio[bm];
                                }

                                bv++;
                                ba--;
                            }
                        }

                        if (cd <= 3) {
                            int bw = 2;
                            int bf = 17;
                            int bb = -1;

                            while (bw >= 0) {
                                if (this.ro[1][bw][bf] != 0.0F) {
                                    bb = (bw << 4) + (bw << 1) + bf;
                                    bw = -1;
                                } else if (--bf < 0) {
                                    bw--;
                                    bf = 17;
                                }
                            }

                            bw = 0;

                            while (this.sfBandIndex[this.sfreq].l[bw] <= bb) {
                                bw++;
                            }

                            int bn = bw;
                            bw = this.sfBandIndex[this.sfreq].l[bw];

                            while (bn < 8) {
                                for (int bc =
                                                this.sfBandIndex[this.sfreq].l[bn + 1]
                                                        - this.sfBandIndex[this.sfreq].l[bn];
                                        bc > 0;
                                        bc--) {
                                    this.is_pos[bw] = this.scalefac[1].l[bn];
                                    if (this.is_pos[bw] != 7) {
                                        if (bl2) {
                                            this.i_stereo_k_values(this.is_pos[bw], q, bw);
                                        } else {
                                            this.is_ratio[bw] = TAN12[this.is_pos[bw]];
                                        }
                                    }

                                    bw++;
                                }

                                bn++;
                            }
                        }
                    } else {
                        for (int r = 0; r < 3; r++) {
                            int s = -1;

                            for (int bh = 12; bh >= 0; bh--) {
                                int o = this.sfBandIndex[this.sfreq].s[bh];
                                int n = this.sfBandIndex[this.sfreq].s[bh + 1] - o;

                                for (int bp = (o << 2) - o + (r + 1) * n - 1; n > 0; bp--) {
                                    if (this.ro[1][bp / 18][bp % 18] != 0.0F) {
                                        s = bh;
                                        bh = -10;
                                        n = -10;
                                    }

                                    n--;
                                }
                            }

                            for (int bi = s + 1; bi < 12; bi++) {
                                int bz = this.sfBandIndex[this.sfreq].s[bi];
                                int xx = this.sfBandIndex[this.sfreq].s[bi + 1] - bz;
                                int bq = (bz << 2) - bz + r * xx;

                                while (xx > 0) {
                                    this.is_pos[bq] = this.scalefac[1].s[r][bi];
                                    if (this.is_pos[bq] != 7) {
                                        if (bl2) {
                                            this.i_stereo_k_values(this.is_pos[bq], q, bq);
                                        } else {
                                            this.is_ratio[bq] = TAN12[this.is_pos[bq]];
                                        }
                                    }

                                    bq++;
                                    xx--;
                                }
                            }

                            int cax = this.sfBandIndex[this.sfreq].s[10];
                            int p = this.sfBandIndex[this.sfreq].s[11];
                            int yx = p - cax;
                            int bj = (cax << 2) - cax + r * yx;
                            yx = this.sfBandIndex[this.sfreq].s[12] - p;
                            int brx = (p << 2) - p + r * yx;

                            while (yx > 0) {
                                this.is_pos[brx] = this.is_pos[bj];
                                if (bl2) {
                                    this.k[0][brx] = this.k[0][bj];
                                    this.k[1][brx] = this.k[1][bj];
                                } else {
                                    this.is_ratio[brx] = this.is_ratio[bj];
                                }

                                brx++;
                                yx--;
                            }
                        }
                    }
                } else {
                    int bo = 31;
                    int be = 17;
                    int u = 0;

                    while (bo >= 0) {
                        if (this.ro[1][bo][be] != 0.0F) {
                            u = (bo << 4) + (bo << 1) + be;
                            bo = -1;
                        } else if (--be < 0) {
                            bo--;
                            be = 17;
                        }
                    }

                    bo = 0;

                    while (this.sfBandIndex[this.sfreq].l[bo] <= u) {
                        bo++;
                    }

                    int l = bo;
                    bo = this.sfBandIndex[this.sfreq].l[bo];

                    while (l < 21) {
                        for (int vx =
                                        this.sfBandIndex[this.sfreq].l[l + 1]
                                                - this.sfBandIndex[this.sfreq].l[l];
                                vx > 0;
                                vx--) {
                            this.is_pos[bo] = this.scalefac[1].l[l];
                            if (this.is_pos[bo] != 7) {
                                if (bl2) {
                                    this.i_stereo_k_values(this.is_pos[bo], q, bo);
                                } else {
                                    this.is_ratio[bo] = TAN12[this.is_pos[bo]];
                                }
                            }

                            bo++;
                        }

                        l++;
                    }

                    l = this.sfBandIndex[this.sfreq].l[20];

                    for (int wx = 576 - this.sfBandIndex[this.sfreq].l[21];
                            wx > 0 && bo < 576;
                            wx--) {
                        this.is_pos[bo] = this.is_pos[l];
                        if (bl2) {
                            this.k[0][bo] = this.k[0][l];
                            this.k[1][bo] = this.k[1][l];
                        } else {
                            this.is_ratio[bo] = this.is_ratio[l];
                        }

                        bo++;
                    }
                }
            }

            int bx = 0;

            for (int bd = 0; bd < 32; bd++) {
                for (int bg = 0; bg < 18; bg++) {
                    if (this.is_pos[bx] == 7) {
                        if (bl) {
                            this.lr[0][bd][bg] =
                                    (this.ro[0][bd][bg] + this.ro[1][bd][bg]) * 0.70710677F;
                            this.lr[1][bd][bg] =
                                    (this.ro[0][bd][bg] - this.ro[1][bd][bg]) * 0.70710677F;
                        } else {
                            this.lr[0][bd][bg] = this.ro[0][bd][bg];
                            this.lr[1][bd][bg] = this.ro[1][bd][bg];
                        }
                    } else if (bl1) {
                        if (bl2) {
                            this.lr[0][bd][bg] = this.ro[0][bd][bg] * this.k[0][bx];
                            this.lr[1][bd][bg] = this.ro[0][bd][bg] * this.k[1][bx];
                        } else {
                            this.lr[1][bd][bg] = this.ro[0][bd][bg] / (1.0F + this.is_ratio[bx]);
                            this.lr[0][bd][bg] = this.lr[1][bd][bg] * this.is_ratio[bx];
                        }
                    }

                    bx++;
                }
            }
        }
    }

    private void antialias(int i, int j) {
        LayerIIIDecoder.gr_info_s gr_info_s1 = this.si.ch[i].gr[j];
        if (gr_info_s1.window_switching_flag == 0
                || gr_info_s1.block_type != 2
                || gr_info_s1.mixed_block_flag != 0) {
            short s;
            if (gr_info_s1.window_switching_flag != 0
                    && gr_info_s1.mixed_block_flag != 0
                    && gr_info_s1.block_type == 2) {
                s = 18;
            } else {
                s = 558;
            }

            for (int b = 0; b < s; b += 18) {
                for (int kx = 0; kx < 8; kx++) {
                    int l = b + 17 - kx;
                    int m = b + 18 + kx;
                    float f = this.out_1d[l];
                    float g = this.out_1d[m];
                    this.out_1d[l] = f * cs[kx] - g * ca[kx];
                    this.out_1d[m] = g * cs[kx] + f * ca[kx];
                }
            }
        }
    }

    private void hybrid(int i, int j) {
        LayerIIIDecoder.gr_info_s gr_info_s1 = this.si.ch[i].gr[j];

        for (int b = 0; b < 576; b += 18) {
            int kx =
                    gr_info_s1.window_switching_flag != 0
                                    && gr_info_s1.mixed_block_flag != 0
                                    && b < 36
                            ? 0
                            : gr_info_s1.block_type;
            float[] f = this.out_1d;

            for (int l = 0; l < 18; l++) {
                this.tsOutCopy[l] = f[l + b];
            }

            this.inv_mdct(this.tsOutCopy, this.rawout, kx);

            for (int m = 0; m < 18; m++) {
                f[m + b] = this.tsOutCopy[m];
            }

            float[][] g = this.prevblck;
            f[0 + b] = this.rawout[0] + g[i][b + 0];
            g[i][b + 0] = this.rawout[18];
            f[1 + b] = this.rawout[1] + g[i][b + 1];
            g[i][b + 1] = this.rawout[19];
            f[2 + b] = this.rawout[2] + g[i][b + 2];
            g[i][b + 2] = this.rawout[20];
            f[3 + b] = this.rawout[3] + g[i][b + 3];
            g[i][b + 3] = this.rawout[21];
            f[4 + b] = this.rawout[4] + g[i][b + 4];
            g[i][b + 4] = this.rawout[22];
            f[5 + b] = this.rawout[5] + g[i][b + 5];
            g[i][b + 5] = this.rawout[23];
            f[6 + b] = this.rawout[6] + g[i][b + 6];
            g[i][b + 6] = this.rawout[24];
            f[7 + b] = this.rawout[7] + g[i][b + 7];
            g[i][b + 7] = this.rawout[25];
            f[8 + b] = this.rawout[8] + g[i][b + 8];
            g[i][b + 8] = this.rawout[26];
            f[9 + b] = this.rawout[9] + g[i][b + 9];
            g[i][b + 9] = this.rawout[27];
            f[10 + b] = this.rawout[10] + g[i][b + 10];
            g[i][b + 10] = this.rawout[28];
            f[11 + b] = this.rawout[11] + g[i][b + 11];
            g[i][b + 11] = this.rawout[29];
            f[12 + b] = this.rawout[12] + g[i][b + 12];
            g[i][b + 12] = this.rawout[30];
            f[13 + b] = this.rawout[13] + g[i][b + 13];
            g[i][b + 13] = this.rawout[31];
            f[14 + b] = this.rawout[14] + g[i][b + 14];
            g[i][b + 14] = this.rawout[32];
            f[15 + b] = this.rawout[15] + g[i][b + 15];
            g[i][b + 15] = this.rawout[33];
            f[16 + b] = this.rawout[16] + g[i][b + 16];
            g[i][b + 16] = this.rawout[34];
            f[17 + b] = this.rawout[17] + g[i][b + 17];
            g[i][b + 17] = this.rawout[35];
        }
    }

    private void do_downmix() {
        for (int i = 0; i < 18; i++) {
            for (int b = 0; b < 18; b += 3) {
                this.lr[0][i][b] = (this.lr[0][i][b] + this.lr[1][i][b]) * 0.5F;
                this.lr[0][i][b + 1] = (this.lr[0][i][b + 1] + this.lr[1][i][b + 1]) * 0.5F;
                this.lr[0][i][b + 2] = (this.lr[0][i][b + 2] + this.lr[1][i][b + 2]) * 0.5F;
            }
        }
    }

    public void inv_mdct(float[] f, float[] g, int i) {
        float bb = 0.0F;
        float ba = 0.0F;
        float z = 0.0F;
        float yx = 0.0F;
        float xx = 0.0F;
        float wx = 0.0F;
        float vx = 0.0F;
        float u = 0.0F;
        float t = 0.0F;
        float s = 0.0F;
        float r = 0.0F;
        float q = 0.0F;
        float p = 0.0F;
        float o = 0.0F;
        float n = 0.0F;
        float m = 0.0F;
        float l = 0.0F;
        float kx = 0.0F;
        if (i == 2) {
            g[0] = 0.0F;
            g[1] = 0.0F;
            g[2] = 0.0F;
            g[3] = 0.0F;
            g[4] = 0.0F;
            g[5] = 0.0F;
            g[6] = 0.0F;
            g[7] = 0.0F;
            g[8] = 0.0F;
            g[9] = 0.0F;
            g[10] = 0.0F;
            g[11] = 0.0F;
            g[12] = 0.0F;
            g[13] = 0.0F;
            g[14] = 0.0F;
            g[15] = 0.0F;
            g[16] = 0.0F;
            g[17] = 0.0F;
            g[18] = 0.0F;
            g[19] = 0.0F;
            g[20] = 0.0F;
            g[21] = 0.0F;
            g[22] = 0.0F;
            g[23] = 0.0F;
            g[24] = 0.0F;
            g[25] = 0.0F;
            g[26] = 0.0F;
            g[27] = 0.0F;
            g[28] = 0.0F;
            g[29] = 0.0F;
            g[30] = 0.0F;
            g[31] = 0.0F;
            g[32] = 0.0F;
            g[33] = 0.0F;
            g[34] = 0.0F;
            g[35] = 0.0F;
            int b = 0;

            for (int j = 0; j < 3; j++) {
                f[15 + j] = f[15 + j] + f[12 + j];
                f[12 + j] = f[12 + j] + f[9 + j];
                f[9 + j] = f[9 + j] + f[6 + j];
                f[6 + j] = f[6 + j] + f[3 + j];
                f[3 + j] = f[3 + j] + f[0 + j];
                f[15 + j] = f[15 + j] + f[9 + j];
                f[9 + j] = f[9 + j] + f[3 + j];
                float bd = f[12 + j] * 0.5F;
                float bc = f[6 + j] * 0.8660254F;
                float be = f[0 + j] + bd;
                l = f[0 + j] - f[12 + j];
                kx = be + bc;
                m = be - bc;
                bd = f[15 + j] * 0.5F;
                bc = f[9 + j] * 0.8660254F;
                be = f[3 + j] + bd;
                o = f[3 + j] - f[15 + j];
                p = be + bc;
                n = be - bc;
                n *= 1.9318516F;
                o *= 0.70710677F;
                p *= 0.5176381F;
                float bf = kx;
                kx += p;
                p = bf - p;
                bf = l;
                l += o;
                o = bf - o;
                bf = m;
                m += n;
                n = bf - n;
                kx *= 0.5043145F;
                l *= 0.5411961F;
                m *= 0.6302362F;
                n *= 0.8213398F;
                o *= 1.306563F;
                p *= 3.830649F;
                s = -kx * 0.7933533F;
                t = -kx * 0.6087614F;
                r = -l * 0.9238795F;
                u = -l * 0.38268343F;
                q = -m * 0.9914449F;
                vx = -m * 0.13052619F;
                kx = n;
                l = o * 0.38268343F;
                m = p * 0.6087614F;
                n = -p * 0.7933533F;
                o = -o * 0.9238795F;
                p = -kx * 0.9914449F;
                kx *= 0.13052619F;
                g[b + 6] = g[b + 6] + kx;
                g[b + 7] = g[b + 7] + l;
                g[b + 8] = g[b + 8] + m;
                g[b + 9] = g[b + 9] + n;
                g[b + 10] = g[b + 10] + o;
                g[b + 11] = g[b + 11] + p;
                g[b + 12] = g[b + 12] + q;
                g[b + 13] = g[b + 13] + r;
                g[b + 14] = g[b + 14] + s;
                g[b + 15] = g[b + 15] + t;
                g[b + 16] = g[b + 16] + u;
                g[b + 17] = g[b + 17] + vx;
                b += 6;
            }
        } else {
            f[17] += f[16];
            f[16] += f[15];
            f[15] += f[14];
            f[14] += f[13];
            f[13] += f[12];
            f[12] += f[11];
            f[11] += f[10];
            f[10] += f[9];
            f[9] += f[8];
            f[8] += f[7];
            f[7] += f[6];
            f[6] += f[5];
            f[5] += f[4];
            f[4] += f[3];
            f[3] += f[2];
            f[2] += f[1];
            f[1] += f[0];
            f[17] += f[15];
            f[15] += f[13];
            f[13] += f[11];
            f[11] += f[9];
            f[9] += f[7];
            f[7] += f[5];
            f[5] += f[3];
            f[3] += f[1];
            float bt = f[0] + f[0];
            float bu = bt + f[12];
            float cb = bu + f[4] * 1.8793852F + f[8] * 1.5320889F + f[16] * 0.34729636F;
            float cc = bt + f[4] - f[8] - f[12] - f[12] - f[16];
            float cd = bu - f[4] * 0.34729636F - f[8] * 1.8793852F + f[16] * 1.5320889F;
            float ce = bu - f[4] * 1.5320889F + f[8] * 0.34729636F - f[16] * 1.8793852F;
            float cf = f[0] - f[4] + f[8] - f[12] + f[16];
            float bv = f[6] * 1.7320508F;
            float bg = f[2] * 1.9696155F + bv + f[10] * 1.2855753F + f[14] * 0.6840403F;
            float bh = (f[2] - f[10] - f[14]) * 1.7320508F;
            float bi = f[2] * 1.2855753F - bv - f[10] * 0.6840403F + f[14] * 1.9696155F;
            float bj = f[2] * 0.6840403F - bv + f[10] * 1.9696155F - f[14] * 1.2855753F;
            float bw = f[1] + f[1];
            float bx = bw + f[13];
            float bk = bx + f[5] * 1.8793852F + f[9] * 1.5320889F + f[17] * 0.34729636F;
            float bl = bw + f[5] - f[9] - f[13] - f[13] - f[17];
            float bm = bx - f[5] * 0.34729636F - f[9] * 1.8793852F + f[17] * 1.5320889F;
            float bn = bx - f[5] * 1.5320889F + f[9] * 0.34729636F - f[17] * 1.8793852F;
            float bo = (f[1] - f[5] + f[9] - f[13] + f[17]) * 0.70710677F;
            float by = f[7] * 1.7320508F;
            float bp = f[3] * 1.9696155F + by + f[11] * 1.2855753F + f[15] * 0.6840403F;
            float bq = (f[3] - f[11] - f[15]) * 1.7320508F;
            float brx = f[3] * 1.2855753F - by - f[11] * 0.6840403F + f[15] * 1.9696155F;
            float bs = f[3] * 0.6840403F - by + f[11] * 1.9696155F - f[15] * 1.2855753F;
            float bz = cb + bg;
            float cax = (bk + bp) * 0.5019099F;
            kx = bz + cax;
            bb = bz - cax;
            bz = cc + bh;
            cax = (bl + bq) * 0.5176381F;
            l = bz + cax;
            ba = bz - cax;
            bz = cd + bi;
            cax = (bm + brx) * 0.55168897F;
            m = bz + cax;
            z = bz - cax;
            bz = ce + bj;
            cax = (bn + bs) * 0.61038727F;
            n = bz + cax;
            yx = bz - cax;
            o = cf + bo;
            xx = cf - bo;
            bz = ce - bj;
            cax = (bn - bs) * 0.8717234F;
            p = bz + cax;
            wx = bz - cax;
            bz = cd - bi;
            cax = (bm - brx) * 1.1831008F;
            q = bz + cax;
            vx = bz - cax;
            bz = cc - bh;
            cax = (bl - bq) * 1.9318516F;
            r = bz + cax;
            u = bz - cax;
            bz = cb - bg;
            cax = (bk - bp) * 5.7368565F;
            s = bz + cax;
            t = bz - cax;
            float[] h = win[i];
            g[0] = -t * h[0];
            g[1] = -u * h[1];
            g[2] = -vx * h[2];
            g[3] = -wx * h[3];
            g[4] = -xx * h[4];
            g[5] = -yx * h[5];
            g[6] = -z * h[6];
            g[7] = -ba * h[7];
            g[8] = -bb * h[8];
            g[9] = bb * h[9];
            g[10] = ba * h[10];
            g[11] = z * h[11];
            g[12] = yx * h[12];
            g[13] = xx * h[13];
            g[14] = wx * h[14];
            g[15] = vx * h[15];
            g[16] = u * h[16];
            g[17] = t * h[17];
            g[18] = s * h[18];
            g[19] = r * h[19];
            g[20] = q * h[20];
            g[21] = p * h[21];
            g[22] = o * h[22];
            g[23] = n * h[23];
            g[24] = m * h[24];
            g[25] = l * h[25];
            g[26] = kx * h[26];
            g[27] = kx * h[27];
            g[28] = l * h[28];
            g[29] = m * h[29];
            g[30] = n * h[30];
            g[31] = o * h[31];
            g[32] = p * h[32];
            g[33] = q * h[33];
            g[34] = r * h[34];
            g[35] = s * h[35];
        }
    }

    private static float[] create_t_43() {
        float[] f = new float[8192];
        double d = 1.3333333333333333;

        for (int i = 0; i < 8192; i++) {
            f[i] = (float) Math.pow(i, 1.3333333333333333);
        }

        return f;
    }

    static int[] reorder(int[] i) {
        int j = 0;
        int[] kx = new int[576];

        for (int l = 0; l < 13; l++) {
            int m = i[l];
            int n = i[l + 1];

            for (int o = 0; o < 3; o++) {
                for (int p = m; p < n; p++) {
                    kx[3 * p + o] = j++;
                }
            }
        }

        return kx;
    }

    static class III_side_info_t {
        public int main_data_begin = 0;
        public int private_bits = 0;
        public LayerIIIDecoder.temporaire[] ch = new LayerIIIDecoder.temporaire[2];

        public III_side_info_t() {
            this.ch[0] = new LayerIIIDecoder.temporaire();
            this.ch[1] = new LayerIIIDecoder.temporaire();
        }
    }

    static class SBI {
        public int[] l;
        public int[] s;

        public SBI() {
            this.l = new int[23];
            this.s = new int[14];
        }

        public SBI(int[] i, int[] j) {
            this.l = i;
            this.s = j;
        }
    }

    class Sftable {
        public int[] l;
        public int[] s;

        public Sftable() {
            this.l = new int[5];
            this.s = new int[3];
        }

        public Sftable(int[] i, int[] j) {
            this.l = i;
            this.s = j;
        }
    }

    static class gr_info_s {
        public int part2_3_length = 0;
        public int big_values = 0;
        public int global_gain = 0;
        public int scalefac_compress = 0;
        public int window_switching_flag = 0;
        public int block_type = 0;
        public int mixed_block_flag = 0;
        public int[] table_select;
        public int[] subblock_gain;
        public int region0_count = 0;
        public int region1_count = 0;
        public int preflag = 0;
        public int scalefac_scale = 0;
        public int count1table_select = 0;

        public gr_info_s() {
            this.table_select = new int[3];
            this.subblock_gain = new int[3];
        }
    }

    static class temporaire {
        public int[] scfsi = new int[4];
        public LayerIIIDecoder.gr_info_s[] gr = new LayerIIIDecoder.gr_info_s[2];

        public temporaire() {
            this.gr[0] = new LayerIIIDecoder.gr_info_s();
            this.gr[1] = new LayerIIIDecoder.gr_info_s();
        }
    }

    static class temporaire2 {
        public int[] l = new int[23];
        public int[][] s = new int[3][13];

        public temporaire2() {}
    }
}
