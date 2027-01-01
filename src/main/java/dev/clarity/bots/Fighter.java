package dev.clarity.bots;

public final class Fighter {
    public double x;
    public double y;
    public double z;
    public double vx;
    public double vy;
    public double vz;
    public double fall;
    public double yaw;
    public double gx;
    public double gy;
    public double gz;
    public double qx;
    public double qy;
    public double qz;
    public double walk = 0.1;
    public double gravity = 0.08;
    public double resist;
    public double floor;
    public boolean ground;
    public boolean sprint;
    public boolean jumped;
    public boolean ghost = true;
    public int charge;
    public int safe;
    public int jumpWait;
    public int pend;
    public float delay = 12.5F;
    public float hit = 7.0F;
    public float crit = 10.5F;
    public float lastHurt;
    public double dealt;
    public int landed;
    public int crits;

    public Fighter set(Fighter fighter1) {
        this.x = fighter1.x;
        this.y = fighter1.y;
        this.z = fighter1.z;
        this.vx = fighter1.vx;
        this.vy = fighter1.vy;
        this.vz = fighter1.vz;
        this.fall = fighter1.fall;
        this.yaw = fighter1.yaw;
        this.walk = fighter1.walk;
        this.gravity = fighter1.gravity;
        this.resist = fighter1.resist;
        this.floor = fighter1.floor;
        this.ground = fighter1.ground;
        this.sprint = fighter1.sprint;
        this.jumped = fighter1.jumped;
        this.ghost = fighter1.ghost;
        this.gx = fighter1.gx;
        this.gy = fighter1.gy;
        this.gz = fighter1.gz;
        this.qx = fighter1.qx;
        this.qy = fighter1.qy;
        this.qz = fighter1.qz;
        this.pend = fighter1.pend;
        this.charge = fighter1.charge;
        this.safe = fighter1.safe;
        this.jumpWait = fighter1.jumpWait;
        this.delay = fighter1.delay;
        this.hit = fighter1.hit;
        this.crit = fighter1.crit;
        this.lastHurt = fighter1.lastHurt;
        this.dealt = fighter1.dealt;
        this.landed = fighter1.landed;
        this.crits = fighter1.crits;
        return this;
    }

    public float scale() {
        return Math.min(1.0F, (this.charge + 0.5F) / this.delay);
    }

    public void receive() {
        if (this.pend > 0 && --this.pend == 0) {
            this.vx = this.qx;
            this.vy = this.qy;
            this.vz = this.qz;
        }
    }

    public void drift(boolean bl, double d) {
        double e = bl ? 0.546 : 0.91;
        this.gx *= e;
        this.gz *= e;
        if (bl && !this.ground && d > 0.0) {
            this.gy = Math.max(0.42, this.gy);
            if (this.sprint) {
                this.gx = this.gx - Math.sin(this.yaw) * 0.2;
                this.gz = this.gz + Math.cos(this.yaw) * 0.2;
            }
        } else {
            this.gy = this.ground ? -0.0784 : (this.gy - this.gravity) * 0.98;
        }
    }

    public void step(int i, int j, boolean bl, boolean bl1) {
        if (this.sprint && i <= 0) {
            this.sprint = false;
        } else if (!this.sprint && bl1 && i > 0) {
            this.sprint = true;
        }

        double d = Math.sin(this.yaw);
        double e = Math.cos(this.yaw);
        if (this.jumpWait > 0) {
            this.jumpWait--;
        }

        if (!bl) {
            this.jumpWait = 0;
        }

        if (Math.abs(this.vx) < 0.003 && Math.abs(this.vz) < 0.003) {
            this.vx = 0.0;
            this.vz = 0.0;
        }

        if (Math.abs(this.vy) < 0.003) {
            this.vy = 0.0;
        }

        if (bl && this.ground && this.jumpWait == 0) {
            this.vy = Math.max(0.42, this.vy);
            if (this.sprint) {
                this.vx -= d * 0.2;
                this.vz += e * 0.2;
            }

            this.jumpWait = 10;
        }

        double f = i * 0.98;
        double g = j * 0.98;
        double h = f * f + g * g;
        if (h > 0.0) {
            double k =
                    (h > 1.0 ? 1.0 / Math.sqrt(h) : 1.0)
                            * (this.ground
                                    ? (this.sprint ? this.walk * 1.3 : this.walk)
                                    : (this.sprint ? 0.025999999 : 0.02));
            f *= k;
            g *= k;
            this.vx += g * e - f * d;
            this.vz += f * e + g * d;
        }

        double n = this.ground ? 0.546 : 0.91;
        this.x = this.x + this.vx;
        this.z = this.z + this.vz;
        double l = this.y + this.vy;
        boolean bl2 = l <= this.floor && this.vy <= 0.0;
        if (bl2) {
            l = this.floor;
            this.vy = 0.0;
            this.fall = 0.0;
        } else if (this.vy < 0.0) {
            this.fall = this.fall - this.vy;
        }

        boolean bl3 = this.ground;
        double m = l - this.y;
        this.ground = bl2;
        this.y = l;
        this.drift(bl3, m);
        this.vx *= n;
        this.vz *= n;
        this.vy = (this.vy - this.gravity) * 0.98;
        this.charge++;
        if (this.safe > 0) {
            this.safe--;
        }
    }

    public double reachTo(Fighter fighter1) {
        double d = this.y + 1.62;
        double e = gap(this.x, fighter1.x - 0.3, fighter1.x + 0.3);
        double f = gap(d, fighter1.y, fighter1.y + 1.8);
        double g = gap(this.z, fighter1.z - 0.3, fighter1.z + 0.3);
        return Math.sqrt(e * e + f * f + g * g);
    }

    private static double gap(double d, double e, double f) {
        return d < e ? e - d : (d > f ? d - f : 0.0);
    }

    public void face(Fighter fighter1) {
        this.yaw = Math.atan2(-(fighter1.x - this.x), fighter1.z - this.z);
    }

    public void strike(Fighter fighter1, int i) {
        float f = this.scale();
        boolean bl = f > 0.9F;
        boolean bl1 = bl && this.fall > 0.0 && !this.ground && !this.sprint;
        boolean bl2 = bl && this.sprint;
        float g = (bl1 ? this.crit : this.hit) * (0.2F + f * f * 0.8F);
        this.charge = 0;
        if (fighter1.safe > 10) {
            if (!(g <= fighter1.lastHurt)) {
                this.dealt = this.dealt + (g - fighter1.lastHurt);
                fighter1.lastHurt = g;
                if (bl2) {
                    this.slow();
                }
            }
        } else {
            this.dealt += g;
            this.landed++;
            if (bl1) {
                this.crits++;
            }

            fighter1.lastHurt = g;
            fighter1.safe = 20;
            fighter1.knock(this.x, this.z, this.yaw, bl2, i);
            if (bl2) {
                this.slow();
            }
        }
    }

    public void knock(double d, double e, double f, boolean bl, int i) {
        this.knock(d, e, f, bl ? 1 : 0, i);
    }

    public void knock(double d, double e, double f, int i, int j) {
        double g = this.x - d;
        double h = this.z - e;
        double k = Math.sqrt(g * g + h * h);
        double l = 0.4 * (1.0 - this.resist);
        if (k < 1.0E-4) {
            g = 1.0;
            h = 0.0;
            k = 1.0;
        }

        double m = this.ghost ? this.gx : this.vx;
        double n = this.ghost ? this.gy : this.vy;
        double o = this.ghost ? this.gz : this.vz;
        this.qx = m / 2.0 + g / k * l;
        this.qz = o / 2.0 + h / k * l;
        this.qy = this.ground ? Math.min(0.4, n / 2.0 + l) : n;
        if (i > 0) {
            l = 0.5 * i * (1.0 - this.resist);
            this.qx = this.qx / 2.0 - Math.sin(f) * l;
            this.qz = this.qz / 2.0 + Math.cos(f) * l;
            if (this.ground) {
                this.qy = Math.min(0.4, this.qy / 2.0 + l);
            }
        }

        this.pend = j;
        if (j == 0) {
            this.vx = this.qx;
            this.vy = this.qy;
            this.vz = this.qz;
        }
    }

    public void slow() {
        this.vx *= 0.6;
        this.vz *= 0.6;
        this.sprint = false;
    }
}
