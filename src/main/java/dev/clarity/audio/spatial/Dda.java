package dev.clarity.audio.spatial;

final class Dda {
    int x;
    int y;
    int z;
    int axis;
    double t0;
    double t1;
    private int sx;
    private int sy;
    private int sz;
    private double tmx;
    private double tmy;
    private double tmz;
    private double tdx;
    private double tdy;
    private double tdz;
    private double maxT;
    private boolean first;

    void init(double d, double e, double f, double g, double h, double i, double j) {
        this.x = floor(d);
        this.y = floor(e);
        this.z = floor(f);
        this.sx = g > 0.0 ? 1 : (g < 0.0 ? -1 : 0);
        this.sy = h > 0.0 ? 1 : (h < 0.0 ? -1 : 0);
        this.sz = i > 0.0 ? 1 : (i < 0.0 ? -1 : 0);
        this.tdx = this.sx != 0 ? Math.abs(1.0 / g) : Double.POSITIVE_INFINITY;
        this.tdy = this.sy != 0 ? Math.abs(1.0 / h) : Double.POSITIVE_INFINITY;
        this.tdz = this.sz != 0 ? Math.abs(1.0 / i) : Double.POSITIVE_INFINITY;
        this.tmx =
                this.sx > 0
                        ? (this.x + 1 - d) * this.tdx
                        : (this.sx < 0 ? (d - this.x) * this.tdx : Double.POSITIVE_INFINITY);
        this.tmy =
                this.sy > 0
                        ? (this.y + 1 - e) * this.tdy
                        : (this.sy < 0 ? (e - this.y) * this.tdy : Double.POSITIVE_INFINITY);
        this.tmz =
                this.sz > 0
                        ? (this.z + 1 - f) * this.tdz
                        : (this.sz < 0 ? (f - this.z) * this.tdz : Double.POSITIVE_INFINITY);
        this.maxT = j;
        this.t0 = 0.0;
        this.t1 = 0.0;
        this.axis = -1;
        this.first = true;
    }

    boolean next() {
        if (this.first) {
            this.first = false;
            this.t0 = 0.0;
            this.t1 = Math.min(this.maxT, Math.min(this.tmx, Math.min(this.tmy, this.tmz)));
            return true;
        }

        if (this.t1 >= this.maxT) {
            return false;
        }

        if (this.tmx <= this.tmy && this.tmx <= this.tmz) {
            this.x = this.x + this.sx;
            this.t0 = this.tmx;
            this.tmx = this.tmx + this.tdx;
            this.axis = 0;
        } else if (this.tmy <= this.tmz) {
            this.y = this.y + this.sy;
            this.t0 = this.tmy;
            this.tmy = this.tmy + this.tdy;
            this.axis = 1;
        } else {
            this.z = this.z + this.sz;
            this.t0 = this.tmz;
            this.tmz = this.tmz + this.tdz;
            this.axis = 2;
        }

        this.t1 = Math.min(this.maxT, Math.min(this.tmx, Math.min(this.tmy, this.tmz)));
        return true;
    }

    static int floor(double d) {
        int i = (int) d;
        return d < i ? i - 1 : i;
    }
}
