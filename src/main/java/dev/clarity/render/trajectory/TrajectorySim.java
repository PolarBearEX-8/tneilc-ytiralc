package dev.clarity.render.trajectory;

import java.util.Arrays;

public final class TrajectorySim {
    private TrajectorySim() {}

    public static void simulate(
            TrajectorySim.Path path,
            double d,
            double e,
            double f,
            double g,
            double h,
            double i,
            TrajectorySim.Phys phys,
            int j,
            TrajectorySim.World world) {
        path.n = 0;
        path.hit = null;
        path.hitTick = -1;
        path.put(0, d, e, f, g, h, i);
        path.n = 1;
        extend(path, phys, j, world);
    }

    public static void extend(
            TrajectorySim.Path path, TrajectorySim.Phys phys, int i, TrajectorySim.World world) {
        if (path.hit == null) {
            int j = path.n - 1;
            double d = path.x[j];
            double e = path.y[j];
            double f = path.z[j];
            double g = path.vx[j];
            double h = path.vy[j];
            double k = path.vz[j];

            while (path.n <= i) {
                int l = path.n;
                if (!phys.moveFirst()) {
                    h -= phys.gravity();
                    double m = world.inWater(d, e, f) ? phys.waterDrag() : phys.drag();
                    g *= m;
                    h *= m;
                    k *= m;
                }

                double q = d + g;
                double n = e + h;
                double o = f + k;
                TrajectorySim.Hit hit = world.clip(d, e, f, q, n, o, l);
                if (hit != null) {
                    path.put(path.n, hit.x, hit.y, hit.z, g, h, k);
                    path.n++;
                    path.hit = hit;
                    path.hitTick = l;
                    return;
                }

                d = q;
                e = n;
                f = o;
                if (phys.moveFirst()) {
                    double p = world.inWater(d, e, f) ? phys.waterDrag() : phys.drag();
                    g *= p;
                    h *= p;
                    k *= p;
                    h -= phys.gravity();
                }

                path.put(path.n, d, e, f, g, h, k);
                path.n++;
                if (e < -128.0) {
                    return;
                }
            }
        }
    }

    public static boolean shift(
            TrajectorySim.Path path,
            double d,
            double e,
            double f,
            double g,
            double h,
            double i,
            double j,
            TrajectorySim.Phys phys,
            int k,
            TrajectorySim.World world) {
        if (path.n < 2) {
            return false;
        }

        double l = path.x[1] - d;
        double m = path.y[1] - e;
        double n = path.z[1] - f;
        double o = path.vx[1] - g;
        double p = path.vy[1] - h;
        double q = path.vz[1] - i;
        if (!(l * l + m * m + n * n > j * j) && !(o * o + p * p + q * q > j * j * 0.25)) {
            int r = path.n - 1;
            System.arraycopy(path.x, 1, path.x, 0, r);
            System.arraycopy(path.y, 1, path.y, 0, r);
            System.arraycopy(path.z, 1, path.z, 0, r);
            System.arraycopy(path.vx, 1, path.vx, 0, r);
            System.arraycopy(path.vy, 1, path.vy, 0, r);
            System.arraycopy(path.vz, 1, path.vz, 0, r);
            path.n = r;
            path.x[0] = d;
            path.y[0] = e;
            path.z[0] = f;
            path.vx[0] = g;
            path.vy[0] = h;
            path.vz[0] = i;
            if (path.hit != null) {
                path.hitTick--;
            } else {
                extend(path, phys, k, world);
            }

            return true;
        } else {
            return false;
        }
    }

    public static final class Hit {
        public final boolean entity;
        public final double x;
        public final double y;
        public final double z;
        public final double nx;
        public final double ny;
        public final double nz;
        public final Object target;

        public Hit(
                boolean bl,
                double d,
                double e,
                double f,
                double g,
                double h,
                double i,
                Object object) {
            this.entity = bl;
            this.x = d;
            this.y = e;
            this.z = f;
            this.nx = g;
            this.ny = h;
            this.nz = i;
            this.target = object;
        }
    }

    public static final class Path {
        public double[] x = new double[64];
        public double[] y = new double[64];
        public double[] z = new double[64];
        public double[] vx = new double[64];
        public double[] vy = new double[64];
        public double[] vz = new double[64];
        public int n;
        public TrajectorySim.Hit hit;
        public int hitTick = -1;

        void ensure(int i) {
            if (i >= this.x.length) {
                int j = Math.max(i + 1, this.x.length * 2);
                this.x = Arrays.copyOf(this.x, j);
                this.y = Arrays.copyOf(this.y, j);
                this.z = Arrays.copyOf(this.z, j);
                this.vx = Arrays.copyOf(this.vx, j);
                this.vy = Arrays.copyOf(this.vy, j);
                this.vz = Arrays.copyOf(this.vz, j);
            }
        }

        void put(int i, double d, double e, double f, double g, double h, double j) {
            this.ensure(i);
            this.x[i] = d;
            this.y[i] = e;
            this.z[i] = f;
            this.vx[i] = g;
            this.vy[i] = h;
            this.vz[i] = j;
        }
    }

    public record Phys(double gravity, double drag, double waterDrag, boolean moveFirst) {
        public static final TrajectorySim.Phys ARROW =
                new TrajectorySim.Phys(0.05, 0.99, 0.6, true);
        public static final TrajectorySim.Phys TRIDENT =
                new TrajectorySim.Phys(0.05, 0.99, 0.99, true);
        public static final TrajectorySim.Phys THROWN =
                new TrajectorySim.Phys(0.03, 0.99, 0.8, false);
        public static final TrajectorySim.Phys POTION =
                new TrajectorySim.Phys(0.05, 0.99, 0.8, false);
        public static final TrajectorySim.Phys BOTTLE =
                new TrajectorySim.Phys(0.07, 0.99, 0.8, false);
        public static final TrajectorySim.Phys SPIT =
                new TrajectorySim.Phys(0.06, 0.99, 0.99, false);
        public static final TrajectorySim.Phys STRAIGHT =
                new TrajectorySim.Phys(0.0, 1.0, 1.0, false);
    }

    public interface World {
        TrajectorySim.Hit clip(double d, double e, double f, double g, double h, double i, int j);

        boolean inWater(double d, double e, double f);
    }
}
