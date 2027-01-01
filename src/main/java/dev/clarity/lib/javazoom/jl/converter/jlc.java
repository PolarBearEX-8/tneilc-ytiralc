package dev.clarity.lib.javazoom.jl.converter;

import java.io.PrintWriter;
import dev.clarity.lib.javazoom.jl.decoder.Crc16;
import dev.clarity.lib.javazoom.jl.decoder.JavaLayerException;

public class jlc {
    public static void main(String[] strings) {
        long l = System.currentTimeMillis();
        int i = strings.length + 1;
        String[] strings1 = new String[i];
        strings1[0] = "jlc";

        for (int j = 0; j < strings.length; j++) {
            strings1[j + 1] = strings[j];
        }

        jlc.jlcArgs jlcArgs1 = new jlc.jlcArgs();
        if (!jlcArgs1.processArgs(strings1)) {
            System.exit(1);
        }

        Converter converter = new Converter();
        int k = jlcArgs1.verbose_mode ? jlcArgs1.verbose_level : 0;
        Converter.PrintWriterProgressListener printWriterProgressListener =
                new Converter.PrintWriterProgressListener(new PrintWriter(System.out, true), k);

        try {
            converter.convert(
                    jlcArgs1.filename, jlcArgs1.output_filename, printWriterProgressListener);
        } catch (JavaLayerException javaLayerException) {
            System.err.println("Convertion failure: " + javaLayerException);
        }

        System.exit(0);
    }

    static class jlcArgs {
        public int which_c;
        public int output_mode;
        public boolean use_own_scalefactor;
        public float scalefactor;
        public String output_filename;
        public String filename;
        public boolean verbose_mode;
        public int verbose_level = 3;

        public jlcArgs() {
            this.which_c = 0;
            this.use_own_scalefactor = false;
            this.scalefactor = 32768.0F;
            this.verbose_mode = false;
        }

        public boolean processArgs(String[] strings) {
            this.filename = null;
            Crc16[] crc16s = new Crc16[1];
            int j = strings.length;
            this.verbose_mode = false;
            this.output_mode = 0;
            this.output_filename = "";
            if (j >= 2 && !strings[1].equals("-h")) {
                for (int i = 1; i < j; i++) {
                    if (strings[i].charAt(0) == '-') {
                        if (strings[i].startsWith("-v")) {
                            this.verbose_mode = true;
                            if (strings[i].length() > 2) {
                                try {
                                    String string = strings[i].substring(2);
                                    this.verbose_level = Integer.parseInt(string);
                                } catch (NumberFormatException numberFormatException) {
                                    System.err.println("Invalid verbose level. Using default.");
                                }
                            }

                            System.out.println(
                                    "Verbose Activated (level " + this.verbose_level + ")");
                        } else {
                            if (!strings[i].equals("-p")) {
                                return this.Usage();
                            }

                            if (++i == j) {
                                System.out.println(
                                        "Please specify an output filename after the -p option!");
                                System.exit(1);
                            }

                            this.output_filename = strings[i];
                        }
                    } else {
                        this.filename = strings[i];
                        System.out.println("FileName = " + strings[i]);
                        if (this.filename == null) {
                            return this.Usage();
                        }
                    }
                }

                return this.filename == null ? this.Usage() : true;
            } else {
                return this.Usage();
            }
        }

        public boolean Usage() {
            System.out.println("JavaLayer Converter :");
            System.out.println("  -v[x]         verbose mode. ");
            System.out.println("                default = 2");
            System.out.println("  -p name    output as a PCM wave file");
            System.out.println("");
            System.out.println("  More info on http://www.javazoom.net");
            return false;
        }
    }
}
