package dev.clarity.media;

import java.util.Arrays;

public final class LyricClock {
    public static final int Q_NONE = 0;
    public static final int Q_API = 1;
    public static final int Q_SESSION = 2;
    public static final int Q_EVENT = 3;
    private String track = "";
    private boolean playing;
    private double pausedPos;
    private double anchor = Double.NaN;
    private int quality = 0;
    private final double[] ra = new double[10];
    private final double[] re = new double[10];
    private int rn;
    private int rh;
    private int seekVotes;
    public static final double DEFAULT_API_LAG = 0.8;
    private double apiLag = 0.8;
    private int lagSamples = 0;
    private double sessPos = -1.0;
    private long sessNanos;
    private int frozenStrikes;
    private boolean sessFrozen;

    public double apiLag() {
        return this.apiLag;
    }

    public boolean apiLagMeasured() {
        return this.lagSamples > 0;
    }

    public int quality() {
        return this.quality;
    }

    public double anchor() {
        return this.anchor;
    }

    public boolean playing() {
        return this.playing;
    }

    public boolean track(String string) {
        if (string.equals(this.track)) {
            return false;
        }

        this.track = string;
        this.anchor = Double.NaN;
        this.quality = 0;
        this.rn = this.rh = 0;
        this.seekVotes = 0;
        this.sessPos = -1.0;
        this.frozenStrikes = 0;
        this.sessFrozen = false;
        this.pausedPos = 0.0;
        return true;
    }

    public void started(long l) {
        this.anchor = -l / 1.0E9;
        this.quality = 3;
        this.playing = true;
        this.rn = this.rh = 0;
        this.seekVotes = 0;
    }

    public void paused(long l) {
        if (this.playing) {
            if (!Double.isNaN(this.anchor)) {
                this.pausedPos = this.anchor + l / 1.0E9;
            }

            this.playing = false;
        }
    }

    public void resumed(long l) {
        if (!this.playing) {
            if (!Double.isNaN(this.anchor)) {
                this.anchor = this.pausedPos - l / 1.0E9;
            }

            this.playing = true;
            this.rn = this.rh = 0;
            this.seekVotes = 0;
        }
    }

    public void report(int i, double d, long l, double e, boolean bl) {
        double f = l / 1.0E9;
        if (!bl) {
            if (this.playing) {
                this.pausedPos =
                        !Double.isNaN(this.anchor) && this.quality > i
                                ? this.anchor + f
                                : d + (i == 1 ? this.apiLag : 0.0);
                this.playing = false;
            } else if (Double.isNaN(this.anchor) || i >= this.quality) {
                this.pausedPos = d;
                if (Double.isNaN(this.anchor)) {
                    this.anchor = d - f;
                    this.quality = i;
                }
            }

            this.sessPos = -1.0;
        } else {
            if (!this.playing) {
                if (!Double.isNaN(this.anchor) && this.quality > i) {
                    this.anchor = this.pausedPos - f;
                } else {
                    this.anchor = d + (i == 1 ? this.apiLag : 0.0) - f;
                    this.quality = Math.max(i, Math.min(this.quality, i));
                }

                this.playing = true;
                this.rn = this.rh = 0;
            }

            double g = d - f;
            if (i == 2) {
                boolean bl1 = false;
                if (this.sessPos >= 0.0) {
                    double h = f - this.sessNanos / 1.0E9;
                    double j = d - this.sessPos;
                    if (this.sessFrozen && Math.abs(j) > 1.0) {
                        bl1 = true;
                    } else if (h > 0.7 && Math.abs(j) < 0.12) {
                        if (++this.frozenStrikes >= 2) {
                            this.sessFrozen = true;
                        }
                    } else if (Math.abs(j - h) < 0.5) {
                        this.frozenStrikes = 0;
                        this.sessFrozen = false;
                    }
                }

                this.sessPos = d;
                this.sessNanos = l;
                if (bl1) {
                    this.adopt(g, -1.0, 2);
                    return;
                }

                if (this.sessFrozen) {
                    return;
                }
            }

            if (i == 1) {
                if (this.quality > 1 && !Double.isNaN(this.anchor)) {
                    this.learnLag(this.anchor - g);
                }

                g += this.apiLag;
            }

            if (!Double.isNaN(this.anchor) && i <= this.quality) {
                double k = g - this.anchor;
                if (i != this.quality) {
                    if (Math.abs(k) > 2.5) {
                        if (++this.seekVotes >= (Math.abs(k) > 6.0 ? 1 : 2)) {
                            this.adopt(g, e, i);
                        }
                    } else {
                        this.seekVotes = 0;
                    }
                } else {
                    boolean bl2 = i == 1 ? Math.abs(k) > 2.0 : k > 0.9 || k < -1.5;
                    if (bl2) {
                        if (++this.seekVotes >= (Math.abs(k) > 6.0 ? 1 : 2)) {
                            this.adopt(g, e, i);
                        }
                    } else {
                        this.seekVotes = 0;
                        this.push(g, e);
                        this.anchor = i == 1 ? this.median() : this.maxAnchor();
                    }
                }
            } else {
                this.adopt(g, e, i);
            }
        }
    }

    public double position(long l) {
        if (Double.isNaN(this.anchor)) {
            return Double.NaN;
        } else {
            return this.playing ? this.anchor + l / 1.0E9 : this.pausedPos;
        }
    }

    private void adopt(double d, double e, int i) {
        this.anchor = d;
        this.quality = i;
        this.rn = this.rh = 0;
        this.seekVotes = 0;
        this.push(d, e);
    }

    private void push(double d, double e) {
        this.ra[this.rh] = d;
        this.re[this.rh] = e;
        this.rh = (this.rh + 1) % this.ra.length;
        this.rn = Math.min(this.ra.length, this.rn + 1);
    }

    private double median() {
        if (this.rn == 0) {
            return this.anchor;
        }

        double[] d = Arrays.copyOf(this.ra, this.rn);
        Arrays.sort(d);
        return this.rn % 2 == 1 ? d[this.rn / 2] : (d[this.rn / 2 - 1] + d[this.rn / 2]) * 0.5;
    }

    private double bestByErr() {
        int i = -1;

        for (int j = 0; j < this.rn; j++) {
            if (i < 0 || this.re[j] < this.re[i] - 0.002) {
                i = j;
            }
        }

        return i < 0 ? this.anchor : this.ra[i];
    }

    private double maxAnchor() {
        double d = -1.0E18;

        for (int i = 0; i < this.rn; i++) {
            d = Math.max(d, this.ra[i]);
        }

        return this.rn == 0 ? this.anchor : d;
    }

    private void learnLag(double d) {
        if (!(d < -0.5) && !(d > 3.0)) {
            this.lagSamples++;
            double e = this.lagSamples < 4 ? 1.0 / this.lagSamples : 0.25;
            this.apiLag = this.apiLag + (d - this.apiLag) * e;
        }
    }
}
