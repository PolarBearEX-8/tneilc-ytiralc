package dev.clarity.render.worldfx;

import java.util.ArrayList;
import java.util.List;
import dev.clarity.render.armor.ArmourSnap;

public final class GoreSim {
    public static final int M_SKIN = 0;
    public static final int M_FLESH = 1;
    public static final int M_BLOOD = 2;
    public static final int M_DECAL = 3;
    public static final int M_STEEL = 4;
    public static final int M_WOOD = 5;
    public static final int M_GLOW = 6;
    public static final int M_SINEW = 7;
    public static final int M_GRIP = 8;
    public static final int M_SMOKE = 9;
    public static final int M_ARMOUR_GLINT = 16;
    public static final double GRAVITY = 24.0;
    public final List<GoreSim.Piece> pieces = new ArrayList<>();
    private float[] drops = new float[10800];
    private int nDrops = 0;
    private float[] stains = new float[2200];
    private int nStains = 0;
    private final List<GoreSim.Sinew> sinews = new ArrayList<>();
    public double time = 0.0;
    private double acc = 0.0;
    private long rng;
    public double bloodAmount = 1.0;
    public boolean decals = true;
    public double texSize = 64.0;
    private static int stampCounter;

    public GoreSim(long l) {
        this.rng = l * 6364136223846793005L + 1442695040888963407L;
    }

    double rnd() {
        this.rng = this.rng * 6364136223846793005L + 1442695040888963407L;
        return (this.rng >>> 11 & 9007199254740991L) / 9.007199E15F;
    }

    double rnd(double d, double e) {
        return d + (e - d) * this.rnd();
    }

    public GoreSim.Piece addBox(
            double[] d,
            double[] e,
            double[] f,
            double[] g,
            double[] h,
            int[] i,
            double j,
            int k,
            int l) {
        GoreSim.Piece piece = new GoreSim.Piece();
        piece.skin = k;
        piece.tag = l;
        piece.x[0] = d[0];
        piece.x[1] = d[1];
        piece.x[2] = d[2];
        piece.setAxes(e, f, g);
        piece.polys.add(
                boxPoly(
                        h[0],
                        h[1],
                        h[2],
                        i[0],
                        i[1],
                        i[4],
                        i[5],
                        i[6],
                        false,
                        this.texSize,
                        false,
                        0));
        if (j > 0.0) {
            piece.polys.add(
                    boxPoly(
                            h[0] + j,
                            h[1] + j,
                            h[2] + j,
                            i[2],
                            i[3],
                            i[4],
                            i[5],
                            i[6],
                            true,
                            this.texSize,
                            false,
                            0));
        }

        massProps(piece);
        this.pieces.add(piece);
        return piece;
    }

    public void armour(
            GoreSim.Piece piece,
            double d,
            double e,
            double f,
            int i,
            int j,
            int k,
            int l,
            int m,
            boolean bl,
            boolean bl1) {
        piece.polys.add(boxPoly(d, e, f, i, j, k, l, m, true, this.texSize, bl, bl1 ? 16 : 0));
    }

    static GoreSim.Poly boxPoly(
            double d, double e, double f, int i, int j, int k, int l, int m, boolean bl) {
        return boxPoly(d, e, f, i, j, k, l, m, bl, 64.0, false, 0);
    }

    static GoreSim.Poly boxPoly(
            double d,
            double e,
            double f,
            int i,
            int j,
            int k,
            int l,
            int m,
            boolean bl,
            double g,
            boolean bl1,
            int n) {
        GoreSim.Poly poly = new GoreSim.Poly(bl);
        float[] h = new float[3];
        float[] o = new float[2];
        double[][] p = new double[][] {{0.0, 0.0}, {1.0, 0.0}, {1.0, 1.0}, {0.0, 1.0}};

        for (int q = 0; q < 6; q++) {
            GoreSim.Vt[] vts = new GoreSim.Vt[4];

            for (int r = 0; r < 4; r++) {
                ArmourSnap.faceMap(q, (float) p[r][0], (float) p[r][1], i, j, k, l, m, bl1, h, o);
                vts[r] = new GoreSim.Vt(h[0] * d, h[1] * e, h[2] * f, o[0] / g, o[1] / g);
            }
            double[] s =
                    switch (q) {
                        case 0 -> new double[] {0.0, 0.0, -1.0};
                        case 1 -> new double[] {0.0, 0.0, 1.0};
                        case 2 -> new double[] {-1.0, 0.0, 0.0};
                        case 3 -> new double[] {1.0, 0.0, 0.0};
                        case 4 -> new double[] {0.0, -1.0, 0.0};
                        default -> new double[] {0.0, 1.0, 0.0};
                    };
            poly.faces.add(new GoreSim.Face(vts, n, s[0], s[1], s[2], 0.0));
        }

        return poly;
    }

    public static void facePoint(
            int i, float f, float g, int j, int k, int l, int m, int n, float[] h, float[] o) {
        switch (i) {
            case 0:
                h[0] = -1.0F + 2.0F * f;
                h[1] = -1.0F + 2.0F * g;
                h[2] = -1.0F;
                o[0] = j + n + f * l;
                o[1] = k + n + g * m;
                break;
            case 1:
                h[0] = 1.0F - 2.0F * f;
                h[1] = -1.0F + 2.0F * g;
                h[2] = 1.0F;
                o[0] = j + 2 * n + l + f * l;
                o[1] = k + n + g * m;
                break;
            case 2:
                h[0] = -1.0F;
                h[1] = -1.0F + 2.0F * g;
                h[2] = 1.0F - 2.0F * f;
                o[0] = j + f * n;
                o[1] = k + n + g * m;
                break;
            case 3:
                h[0] = 1.0F;
                h[1] = -1.0F + 2.0F * g;
                h[2] = -1.0F + 2.0F * f;
                o[0] = j + n + l + f * n;
                o[1] = k + n + g * m;
                break;
            case 4:
                h[0] = -1.0F + 2.0F * f;
                h[1] = -1.0F;
                h[2] = 1.0F - 2.0F * g;
                o[0] = j + n + f * l;
                o[1] = k + g * n;
                break;
            default:
                h[0] = -1.0F + 2.0F * f;
                h[1] = 1.0F;
                h[2] = -1.0F + 2.0F * g;
                o[0] = j + n + l + f * l;
                o[1] = k + g * n;
        }
    }

    static void massProps(GoreSim.Piece piece) {
        double d = 0.0;
        double e = 0.0;
        double f = 0.0;
        int i = 0;
        double[] g = new double[] {1.0E9, 1.0E9, 1.0E9};
        double[] h = new double[] {-1.0E9, -1.0E9, -1.0E9};

        for (GoreSim.Poly poly : piece.polys) {
            if (!poly.outer) {
                for (GoreSim.Face face : poly.faces) {
                    for (GoreSim.Vt vt : face.p) {
                        d += vt.x;
                        e += vt.y;
                        f += vt.z;
                        i++;
                        g[0] = Math.min(g[0], vt.x);
                        g[1] = Math.min(g[1], vt.y);
                        g[2] = Math.min(g[2], vt.z);
                        h[0] = Math.max(h[0], vt.x);
                        h[1] = Math.max(h[1], vt.y);
                        h[2] = Math.max(h[2], vt.z);
                    }
                }
            }
        }

        if (i != 0) {
            double j = d / i;
            double k = e / i;
            double l = f / i;

            for (GoreSim.Poly poly1 : piece.polys) {
                for (GoreSim.Face face1 : poly1.faces) {
                    for (GoreSim.Vt vt1 : face1.p) {
                        vt1.x -= j;
                        vt1.y -= k;
                        vt1.z -= l;
                    }
                }
            }

            for (double[] n : piece.wounds) {
                n[0] -= j;
                n[1] -= k;
                n[2] -= l;
            }

            double[] m = piece.dirToWorld(new double[] {j, k, l});
            piece.x[0] = piece.x[0] + m[0];
            piece.x[1] = piece.x[1] + m[1];
            piece.x[2] = piece.x[2] + m[2];
            double o = (h[0] - g[0]) * 0.5;
            double p = (h[1] - g[1]) * 0.5;
            double q = (h[2] - g[2]) * 0.5;
            piece.mass = Math.max(0.02, 8.0 * o * p * q * 1000.0);
            double r = piece.mass * (o * o + p * p + q * q) / 3.0;
            piece.iInv = 1.0 / Math.max(r, 1.0E-6);
            piece.radius = Math.sqrt(o * o + p * p + q * q);
        }
    }

    public GoreSim.Piece[] cut(GoreSim.Piece piece, double[] d, double[] e, double f) {
        double[] g = piece.dirToLocal(norm(e));
        double[] h = piece.toLocal(d);
        double i = -(g[0] * h[0] + g[1] * h[1] + g[2] * h[2]);
        double j = 1.0E9;
        double k = -1.0E9;

        for (GoreSim.Poly poly : piece.polys) {
            if (!poly.outer) {
                for (GoreSim.Face face : poly.faces) {
                    for (GoreSim.Vt vt : face.p) {
                        double l = g[0] * vt.x + g[1] * vt.y + g[2] * vt.z + i;
                        j = Math.min(j, l);
                        k = Math.max(k, l);
                    }
                }
            }
        }

        double t = k - j;
        if (j >= 0.0 || k <= 0.0 || t < 1.0E-6) {
            return null;
        }

        if (!(-j < t * f) && !(k < t * f)) {
            GoreSim.Piece piece1 = this.shell(piece);
            GoreSim.Piece piece2 = this.shell(piece);
            piece1.wounds.removeIf(bj -> g[0] * bj[0] + g[1] * bj[1] + g[2] * bj[2] + i < 0.0);
            piece2.wounds.removeIf(bj -> g[0] * bj[0] + g[1] * bj[1] + g[2] * bj[2] + i >= 0.0);
            double u = 0.0;

            for (GoreSim.Poly poly2 : piece.polys) {
                GoreSim.Poly poly3 = new GoreSim.Poly(poly2.outer);
                GoreSim.Poly poly1 = new GoreSim.Poly(poly2.outer);
                ArrayList<GoreSim.Vt> arrayList = new ArrayList<>();

                for (GoreSim.Face face1 : poly2.faces) {
                    ArrayList<GoreSim.Vt> arrayList1 = new ArrayList<>();
                    ArrayList<GoreSim.Vt> arrayList2 = new ArrayList<>();
                    int m = face1.p.length;

                    for (int n = 0; n < m; n++) {
                        GoreSim.Vt vt1 = face1.p[n];
                        GoreSim.Vt vt2 = face1.p[(n + 1) % m];
                        double o = g[0] * vt1.x + g[1] * vt1.y + g[2] * vt1.z + i;
                        double p = g[0] * vt2.x + g[1] * vt2.y + g[2] * vt2.z + i;
                        if (o >= 0.0) {
                            arrayList1.add(vt1);
                        } else {
                            arrayList2.add(vt1);
                        }

                        if (o >= 0.0 != p >= 0.0) {
                            GoreSim.Vt vt3 = vt1.lerp(vt2, o / (o - p));
                            arrayList1.add(vt3);
                            arrayList2.add(new GoreSim.Vt(vt3.x, vt3.y, vt3.z, vt3.u, vt3.v));
                            arrayList.add(vt3);
                        }
                    }

                    if (arrayList1.size() >= 3) {
                        poly3.faces.add(
                                new GoreSim.Face(
                                        arrayList1.toArray(new GoreSim.Vt[0]),
                                        face1.mat,
                                        face1.nx,
                                        face1.ny,
                                        face1.nz,
                                        face1.capR));
                    }

                    if (arrayList2.size() >= 3) {
                        poly1.faces.add(
                                new GoreSim.Face(
                                        arrayList2.toArray(new GoreSim.Vt[0]),
                                        face1.mat,
                                        face1.nx,
                                        face1.ny,
                                        face1.nz,
                                        face1.capR));
                    }
                }

                if (!poly2.outer && arrayList.size() >= 3) {
                    GoreSim.Vt[] vts = orderRing(arrayList, g);
                    double y = 0.0;
                    double bb = 0.0;
                    double bd = 0.0;

                    for (GoreSim.Vt vt5 : vts) {
                        y += vt5.x;
                        bb += vt5.y;
                        bd += vt5.z;
                    }

                    y /= vts.length;
                    bb /= vts.length;
                    bd /= vts.length;
                    double be = 0.0;

                    for (GoreSim.Vt vt6 : vts) {
                        be =
                                Math.max(
                                        be,
                                        Math.sqrt(sq(vt6.x - y) + sq(vt6.y - bb) + sq(vt6.z - bd)));
                    }

                    u = Math.max(u, be);
                    double[] bf = perp(g);
                    double[] bg = cross(g, bf);
                    GoreSim.Vt[] vts1 = new GoreSim.Vt[vts.length];
                    GoreSim.Vt[] vts2 = new GoreSim.Vt[vts.length];

                    for (int q = 0; q < vts.length; q++) {
                        GoreSim.Vt vt4 = vts[q];
                        double r =
                                (vt4.x - y) * bf[0] + (vt4.y - bb) * bf[1] + (vt4.z - bd) * bf[2];
                        double s =
                                (vt4.x - y) * bg[0] + (vt4.y - bb) * bg[1] + (vt4.z - bd) * bg[2];
                        vts1[vts.length - 1 - q] = new GoreSim.Vt(vt4.x, vt4.y, vt4.z, r, s);
                        vts2[q] = new GoreSim.Vt(vt4.x, vt4.y, vt4.z, r, s);
                    }

                    poly3.faces.add(new GoreSim.Face(vts1, 1, -g[0], -g[1], -g[2], be));
                    poly1.faces.add(new GoreSim.Face(vts2, 1, g[0], g[1], g[2], be));
                    piece1.wounds.add(new double[] {y, bb, bd, -g[0], -g[1], -g[2], this.time, be});
                    piece2.wounds.add(new double[] {y, bb, bd, g[0], g[1], g[2], this.time, be});
                }

                if (!poly3.faces.isEmpty()) {
                    piece1.polys.add(poly3);
                }

                if (!poly1.faces.isEmpty()) {
                    piece2.polys.add(poly1);
                }
            }

            if (hasInner(piece1) && hasInner(piece2)) {
                massProps(piece1);
                massProps(piece2);

                for (int v = 0; v < 3; v++) {
                    piece1.x[v] = piece1.x[v] + e[v] * 0.004;
                    piece2.x[v] = piece2.x[v] - e[v] * 0.004;
                }

                int w = this.pieces.indexOf(piece);
                if (w >= 0) {
                    this.pieces.set(w, piece1);
                    this.pieces.add(w + 1, piece2);
                } else {
                    this.pieces.add(piece1);
                    this.pieces.add(piece2);
                }

                if (this.bloodAmount > 0.0) {
                    double[] x = piece.v;

                    for (GoreSim.Piece piece3 : new GoreSim.Piece[] {piece1, piece2}) {
                        if (!piece3.wounds.isEmpty()) {
                            double[] z = (double[]) piece3.wounds.get(piece3.wounds.size() - 1);
                            double[] ba = piece3.toWorld(new double[] {z[0], z[1], z[2]});
                            double[] bc = piece3.dirToWorld(new double[] {z[3], z[4], z[5]});
                            this.spray(
                                    ba,
                                    bc,
                                    x,
                                    (int) (42.0 * this.bloodAmount * Math.min(1.5, 0.4 + u * 6.0)),
                                    1.2,
                                    4.5,
                                    u);
                        }
                    }
                }

                return new GoreSim.Piece[] {piece1, piece2};
            } else {
                return null;
            }
        } else {
            return null;
        }
    }

    public double[] localBounds(GoreSim.Piece piece) {
        double[] d = new double[] {1.0E9, 1.0E9, 1.0E9, -1.0E9, -1.0E9, -1.0E9};

        for (GoreSim.Poly poly : piece.polys) {
            if (!poly.outer) {
                for (GoreSim.Face face : poly.faces) {
                    for (GoreSim.Vt vt : face.p) {
                        d[0] = Math.min(d[0], vt.x);
                        d[1] = Math.min(d[1], vt.y);
                        d[2] = Math.min(d[2], vt.z);
                        d[3] = Math.max(d[3], vt.x);
                        d[4] = Math.max(d[4], vt.y);
                        d[5] = Math.max(d[5], vt.z);
                    }
                }
            }
        }

        return d;
    }

    public void gash(GoreSim.Piece piece, double[] d, double[] e, double[] f) {
        double[] g = piece.toLocal(d);
        double[] h = piece.dirToLocal(norm(e));
        piece.wounds.add(new double[] {g[0], g[1], g[2], h[0], h[1], h[2], this.time, 0.05});
        this.spray(d, norm(e), f, (int) (18.0 * this.bloodAmount), 0.8, 3.0, 0.04);
    }

    public List<GoreSim.Piece[]> cutAll(double[] d, double[] e, double f, double g) {
        ArrayList<GoreSim.Piece[]> arrayList = new ArrayList<>();

        for (GoreSim.Piece piece : new ArrayList<>(this.pieces)) {
            if ((!piece.held || piece.skin == 0) && !piece.glued) {
                if (f > 0.0) {
                    double h = piece.x[0] - d[0];
                    double i = piece.x[1] - d[1];
                    double j = piece.x[2] - d[2];
                    if (Math.sqrt(h * h + i * i + j * j) > f + piece.radius) {
                        continue;
                    }
                }

                GoreSim.Piece[] piecesx = this.cut(piece, d, e, g);
                if (piecesx != null) {
                    arrayList.add(piecesx);
                }
            }
        }

        return arrayList;
    }

    static boolean hasInner(GoreSim.Piece piece) {
        for (GoreSim.Poly poly : piece.polys) {
            if (!poly.outer && poly.faces.size() >= 4) {
                return true;
            }
        }

        return false;
    }

    GoreSim.Piece shell(GoreSim.Piece piece) {
        GoreSim.Piece piece1 = new GoreSim.Piece();
        System.arraycopy(piece.x, 0, piece1.x, 0, 3);
        System.arraycopy(piece.v, 0, piece1.v, 0, 3);
        System.arraycopy(piece.w, 0, piece1.w, 0, 3);
        System.arraycopy(piece.R, 0, piece1.R, 0, 9);
        piece1.skin = piece.skin;
        piece1.tag = piece.tag;
        piece1.alpha = piece.alpha;
        piece1.held = piece.held;
        piece1.charK = piece.charK;

        for (double[] d : piece.wounds) {
            piece1.wounds.add((double[]) d.clone());
        }

        return piece1;
    }

    static GoreSim.Vt[] orderRing(List<GoreSim.Vt> list, double[] d) {
        ArrayList<GoreSim.Vt> arrayList = new ArrayList<>();

        for (GoreSim.Vt vt : (Iterable<GoreSim.Vt>) list) {
            boolean bl = false;

            for (GoreSim.Vt vt1 : (Iterable<GoreSim.Vt>) arrayList) {
                if (sq(vt.x - vt1.x) + sq(vt.y - vt1.y) + sq(vt.z - vt1.z) < 1.0E-10) {
                    bl = true;
                    break;
                }
            }

            if (!bl) {
                arrayList.add(vt);
            }
        }

        double h = 0.0;
        double i = 0.0;
        double j = 0.0;

        for (GoreSim.Vt vt2 : (Iterable<GoreSim.Vt>) arrayList) {
            h += vt2.x;
            i += vt2.y;
            j += vt2.z;
        }

        h /= arrayList.size();
        i /= arrayList.size();
        j /= arrayList.size();
        double[] k = perp(d);
        double[] l = cross(d, k);
        double e = h;
        double f = i;
        double g = j;
        arrayList.sort(
                (vt3, vt4) ->
                        Double.compare(
                                Math.atan2(
                                        (vt3.x - e) * l[0]
                                                + (vt3.y - f) * l[1]
                                                + (vt3.z - g) * l[2],
                                        (vt3.x - e) * k[0]
                                                + (vt3.y - f) * k[1]
                                                + (vt3.z - g) * k[2]),
                                Math.atan2(
                                        (vt4.x - e) * l[0]
                                                + (vt4.y - f) * l[1]
                                                + (vt4.z - g) * l[2],
                                        (vt4.x - e) * k[0]
                                                + (vt4.y - f) * k[1]
                                                + (vt4.z - g) * k[2])));
        return arrayList.toArray(new GoreSim.Vt[0]);
    }

    public void sinew(GoreSim.Piece piece, double[] d, GoreSim.Piece piece1, double[] e, double f) {
        GoreSim.Sinew sinew = new GoreSim.Sinew();
        sinew.a = piece;
        sinew.b = piece1;
        sinew.la = piece.toLocal(d);
        sinew.lb = piece1.toLocal(e);
        sinew.rest = dist(d, e);
        sinew.snap = Math.max(sinew.rest + 0.05, f);
        sinew.strands = 3;
        this.sinews.add(sinew);
    }

    public void joint(GoreSim.Piece piece, double[] d, GoreSim.Piece piece1, double[] e, double f) {
        GoreSim.Sinew sinew = new GoreSim.Sinew();
        sinew.a = piece;
        sinew.b = piece1;
        sinew.la = piece.toLocal(d);
        sinew.lb = piece1.toLocal(e);
        sinew.rest = 0.0;
        sinew.snap = f;
        sinew.strands = 3;
        sinew.joint = true;
        this.sinews.add(sinew);
    }

    public void dropJoints(GoreSim.Piece piece) {
        this.sinews.removeIf(sinew -> sinew.a == piece || sinew.b == piece);
    }

    public void spray(double[] d, double[] e, double[] f, int i, double g, double h, double j) {
        if (!(this.bloodAmount <= 0.0)) {
            double[] k = perp(e);
            double[] l = cross(e, k);

            for (int m = 0; m < i && this.nDrops < this.drops.length / 9; m++) {
                double n = this.rnd(g, h);
                double o = this.rnd(0.0, Math.PI * 2);
                double p = Math.sqrt(this.rnd()) * 0.55;
                double[] q =
                        new double[] {
                            e[0] + (k[0] * Math.cos(o) + l[0] * Math.sin(o)) * p,
                            e[1] + (k[1] * Math.cos(o) + l[1] * Math.sin(o)) * p,
                            e[2] + (k[2] * Math.cos(o) + l[2] * Math.sin(o)) * p
                        };
                q = norm(q);
                int r = this.nDrops * 9;
                double s = (this.rnd() - 0.5) * j;
                double t = (this.rnd() - 0.5) * j;
                double u = (this.rnd() - 0.5) * j;
                this.drops[r] = (float) (d[0] + s);
                this.drops[r + 1] = (float) (d[1] + t);
                this.drops[r + 2] = (float) (d[2] + u);
                this.drops[r + 3] = (float) (f[0] * 0.6 + q[0] * n);
                this.drops[r + 4] = (float) (f[1] * 0.6 + q[1] * n + 0.6);
                this.drops[r + 5] = (float) (f[2] * 0.6 + q[2] * n);
                this.drops[r + 6] =
                        (float)
                                (this.rnd() < 0.8
                                        ? this.rnd(0.006, 0.014)
                                        : this.rnd(0.016, 0.028));
                this.drops[r + 7] = 0.0F;
                this.drops[r + 8] = (float) this.rnd(1.2, 2.4);
                this.nDrops++;
            }
        }
    }

    void stain(double d, double e, double f, double g, double h, double i, double j) {
        if (this.decals) {
            for (int k = 0; k < this.nStains; k++) {
                int l = k * 10;
                double m = Math.max(0.1, this.stains[l + 6] * 0.75);
                if (sq(this.stains[l] - d) + sq(this.stains[l + 1] - e) + sq(this.stains[l + 2] - f)
                                < sq(m)
                        && this.stains[l + 3] * g + this.stains[l + 4] * h + this.stains[l + 5] * i
                                > 0.9) {
                    double n = this.stains[l + 6];
                    this.stains[l + 6] = (float) Math.min(0.62, Math.sqrt(n * n + j * j * 0.55));
                    this.stains[l + 7] = Math.min(this.stains[l + 7], 1.0F);
                    return;
                }
            }

            if (this.nStains >= this.stains.length / 10) {
                System.arraycopy(this.stains, 10, this.stains, 0, (this.nStains - 1) * 10);
                this.nStains--;
            }

            int o = this.nStains * 10;
            this.stains[o] = (float) d;
            this.stains[o + 1] = (float) e;
            this.stains[o + 2] = (float) f;
            this.stains[o + 3] = (float) g;
            this.stains[o + 4] = (float) h;
            this.stains[o + 5] = (float) i;
            this.stains[o + 6] = (float) j;
            this.stains[o + 7] = 0.0F;
            this.stains[o + 8] = (float) this.rnd();
            this.stains[o + 9] = (float) this.rnd(0.0, Math.PI * 2);
            this.nStains++;
        }
    }

    public int drops() {
        return this.nDrops;
    }

    public int stains() {
        return this.nStains;
    }

    public void step(double d, GoreSim.World world) {
        this.acc = this.acc + Math.min(d, 0.1);
        double e = 0.008333333333333333;

        while (this.acc >= 0.008333333333333333) {
            this.acc -= 0.008333333333333333;
            this.time += 0.008333333333333333;

            for (GoreSim.Piece piece : (Iterable<GoreSim.Piece>) this.pieces) {
                if (!piece.held) {
                    this.integrate(piece, 0.008333333333333333, world);
                }
            }

            this.sinews(0.008333333333333333);
            this.bleed(0.008333333333333333);
            this.dropsStep(0.008333333333333333, world);
        }

        for (int i = 0; i < this.nStains; i++) {
            this.stains[i * 10 + 7] = this.stains[i * 10 + 7] + (float) d;
        }
    }

    private void integrate(GoreSim.Piece piece, double d, GoreSim.World world) {
        piece.v[1] = piece.v[1] - 24.0 * d;
        double e = Math.exp(-0.15 * d);

        for (int i = 0; i < 3; i++) {
            piece.v[i] = piece.v[i] * e;
            piece.w[i] = piece.w[i] * Math.exp(-0.6 * d);
        }

        for (int u = 0; u < 3; u++) {
            piece.x[u] = piece.x[u] + piece.v[u] * d;
        }

        rotate(piece.R, piece.w, d);
        if (world != null) {
            boolean bl = false;
            double f = 0.0;
            double[] g = new double[] {0.0, 1.0, 0.0};
            int j = ++stampCounter;

            for (GoreSim.Poly poly : piece.polys) {
                if (!poly.outer) {
                    for (GoreSim.Face face : poly.faces) {
                        for (GoreSim.Vt vt : face.p) {
                            if (vt.stamp != j) {
                                vt.stamp = j;
                                double[] h = piece.toWorld(new double[] {vt.x, vt.y, vt.z});
                                int k = (int) Math.floor(h[0]);
                                int l = (int) Math.floor(h[1]);
                                int m = (int) Math.floor(h[2]);
                                double n = world.top(k, l, m);
                                if (!(n <= 0.001) && !(h[1] - l >= n)) {
                                    double o = 1.0E9;
                                    double[] p = new double[] {0.0, 1.0, 0.0};
                                    double q = h[1] - l;
                                    double[][] r =
                                            new double[][] {
                                                {0.0, 1.0, 0.0, l + n - h[1]},
                                                {0.0, -1.0, 0.0, h[1] - l},
                                                {1.0, 0.0, 0.0, k + 1 - h[0]},
                                                {-1.0, 0.0, 0.0, h[0] - k},
                                                {0.0, 0.0, 1.0, m + 1 - h[2]},
                                                {0.0, 0.0, -1.0, h[2] - m}
                                            };

                                    for (double[] s : r) {
                                        if (s[1] > 0.0
                                                ? !(n >= 0.999) || !world.solid(k, l + 1, m)
                                                : !(world.top(
                                                                k + (int) s[0],
                                                                l + (int) s[1],
                                                                m + (int) s[2])
                                                        > (s[1] < 0.0 ? 0.999 : q))) {
                                            double t = s[3] + (s[1] > 0.0 ? 0.0 : 0.02);
                                            if (t < o) {
                                                o = t;
                                                p = new double[] {s[0], s[1], s[2]};
                                            }
                                        }
                                    }

                                    if (!(o > 0.6)) {
                                        bl = true;
                                        if (o > f) {
                                            f = o;
                                            g = p;
                                        }

                                        impulse(piece, h, p, 0.22, 0.65);
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (bl) {
                for (int v = 0; v < 3; v++) {
                    piece.x[v] = piece.x[v] + g[v] * f * 0.85;
                }

                for (int w = 0; w < 3; w++) {
                    piece.w[w] = piece.w[w] * Math.exp(-3.0 * d);
                }

                double x =
                        Math.abs(piece.v[0])
                                + Math.abs(piece.v[1])
                                + Math.abs(piece.v[2])
                                + (Math.abs(piece.w[0])
                                                + Math.abs(piece.w[1])
                                                + Math.abs(piece.w[2]))
                                        * piece.radius;
                piece.rest = x < 0.25 ? piece.rest + d : 0.0;
                if (piece.rest > 0.4) {
                    piece.v[0] = piece.v[0] * 0.8;
                    piece.v[2] = piece.v[2] * 0.8;

                    for (int y = 0; y < 3; y++) {
                        piece.w[y] = piece.w[y] * 0.8;
                    }
                }
            }
        }
    }

    private static void impulse(GoreSim.Piece piece, double[] d, double[] e, double f, double g) {
        double[] h = new double[] {d[0] - piece.x[0], d[1] - piece.x[1], d[2] - piece.x[2]};
        double[] i = piece.pointVel(d);
        double j = i[0] * e[0] + i[1] * e[1] + i[2] * e[2];
        if (!(j >= 0.0)) {
            double[] k = cross(h, e);
            double l = 1.0 / piece.mass + piece.iInv * dot(k, k);
            double m = -(1.0 + f) * j / l;
            apply(piece, h, new double[] {e[0] * m, e[1] * m, e[2] * m});
            i = piece.pointVel(d);
            j = dot(i, e);
            double[] n = new double[] {i[0] - e[0] * j, i[1] - e[1] * j, i[2] - e[2] * j};
            double o = Math.sqrt(dot(n, n));
            if (!(o < 1.0E-6)) {
                double[] p = new double[] {n[0] / o, n[1] / o, n[2] / o};
                double[] q = cross(h, p);
                double r = 1.0 / piece.mass + piece.iInv * dot(q, q);
                double s = Math.min(o / r, g * m);
                apply(piece, h, new double[] {-p[0] * s, -p[1] * s, -p[2] * s});
            }
        }
    }

    private static void apply(GoreSim.Piece piece, double[] d, double[] e) {
        for (int i = 0; i < 3; i++) {
            piece.v[i] = piece.v[i] + e[i] / piece.mass;
        }

        double[] f = cross(d, e);

        for (int j = 0; j < 3; j++) {
            piece.w[j] = piece.w[j] + f[j] * piece.iInv;
        }
    }

    static void rotate(double[] d, double[] e, double f) {
        double g = Math.sqrt(dot(e, e)) * f;
        if (!(g < 1.0E-9)) {
            double[] h = new double[] {e[0] / (g / f), e[1] / (g / f), e[2] / (g / f)};
            double i = Math.cos(g);
            double j = Math.sin(g);
            double k = 1.0 - i;
            double[] l =
                    new double[] {
                        k * h[0] * h[0] + i,
                        k * h[0] * h[1] - j * h[2],
                        k * h[0] * h[2] + j * h[1],
                        k * h[0] * h[1] + j * h[2],
                        k * h[1] * h[1] + i,
                        k * h[1] * h[2] - j * h[0],
                        k * h[0] * h[2] - j * h[1],
                        k * h[1] * h[2] + j * h[0],
                        k * h[2] * h[2] + i
                    };
            double[] m = new double[9];

            for (int n = 0; n < 3; n++) {
                for (int o = 0; o < 3; o++) {
                    m[n * 3 + o] =
                            l[n * 3] * d[o] + l[n * 3 + 1] * d[3 + o] + l[n * 3 + 2] * d[6 + o];
                }
            }

            double[] r = new double[] {m[0], m[3], m[6]};
            double[] s = new double[] {m[1], m[4], m[7]};
            r = norm(r);
            double p = dot(r, s);
            s = norm(new double[] {s[0] - r[0] * p, s[1] - r[1] * p, s[2] - r[2] * p});
            double[] q = cross(r, s);
            d[0] = r[0];
            d[3] = r[1];
            d[6] = r[2];
            d[1] = s[0];
            d[4] = s[1];
            d[7] = s[2];
            d[2] = q[0];
            d[5] = q[1];
            d[8] = q[2];
        }
    }

    private void sinews(double d) {
        for (GoreSim.Sinew sinew : (Iterable<GoreSim.Sinew>) this.sinews) {
            if (!sinew.broken) {
                double[] e = sinew.a.toWorld(sinew.la);
                double[] f = sinew.b.toWorld(sinew.lb);
                double g = dist(e, f);
                if (g > sinew.snap) {
                    sinew.broken = true;
                    sinew.brokeAt = this.time;
                    double[] y =
                            new double[] {
                                (e[0] + f[0]) / 2.0, (e[1] + f[1]) / 2.0, (e[2] + f[2]) / 2.0
                            };
                    double[] i = norm(new double[] {f[0] - e[0], f[1] - e[1], f[2] - e[2]});
                    this.spray(
                            y,
                            i,
                            new double[] {0.0, 0.0, 0.0},
                            (int) (18.0 * this.bloodAmount),
                            0.6,
                            2.2,
                            0.03);
                    this.spray(
                            y,
                            new double[] {-i[0], -i[1], -i[2]},
                            new double[] {0.0, 0.0, 0.0},
                            (int) (18.0 * this.bloodAmount),
                            0.6,
                            2.2,
                            0.03);
                } else if (sinew.joint) {
                    if (!sinew.a.held || !sinew.b.held) {
                        double x = sinew.a.held ? 0.0 : 1.0 / sinew.a.mass;
                        double z = sinew.b.held ? 0.0 : 1.0 / sinew.b.mass;
                        double[] l =
                                new double[] {
                                    e[0] - sinew.a.x[0], e[1] - sinew.a.x[1], e[2] - sinew.a.x[2]
                                };
                        double[] ba =
                                new double[] {
                                    f[0] - sinew.b.x[0], f[1] - sinew.b.x[1], f[2] - sinew.b.x[2]
                                };
                        double[] n = sinew.a.pointVel(e);
                        double[] bb = sinew.b.pointVel(f);

                        for (int p = 0; p < 3; p++) {
                            double bc = dot(l, l) - l[p] * l[p];
                            double bd = dot(ba, ba) - ba[p] * ba[p];
                            double be = x > 0.0 ? x + bc * sinew.a.iInv : 0.0;
                            double t = z > 0.0 ? z + bd * sinew.b.iInv : 0.0;
                            double u = 1.0 / Math.max(1.0E-9, be + t);
                            double v = ((f[p] - e[p]) * 1400.0 + (bb[p] - n[p]) * 55.0) * u * d;
                            double[] w = new double[3];
                            w[p] = v;
                            if (x > 0.0) {
                                apply(sinew.a, l, w);
                            }

                            if (z > 0.0) {
                                apply(sinew.b, ba, new double[] {-w[0], -w[1], -w[2]});
                            }
                        }
                    }
                } else {
                    double h = g - sinew.rest;
                    if (h > 0.0 && (!sinew.a.held || !sinew.b.held)) {
                        double[] j = norm(new double[] {f[0] - e[0], f[1] - e[1], f[2] - e[2]});
                        double k = sinew.a.held ? 0.0 : 1.0 / sinew.a.mass;
                        double m = sinew.b.held ? 0.0 : 1.0 / sinew.b.mass;
                        double o = 1.0 / (k + m);
                        double q =
                                (sinew.b.v[0] - sinew.a.v[0]) * j[0]
                                        + (sinew.b.v[1] - sinew.a.v[1]) * j[1]
                                        + (sinew.b.v[2] - sinew.a.v[2]) * j[2];
                        double r = (h * 50.0 + Math.max(0.0, q) * 4.0) * o * d;

                        for (int s = 0; s < 3; s++) {
                            sinew.a.v[s] = sinew.a.v[s] + j[s] * r * k;
                            sinew.b.v[s] = sinew.b.v[s] - j[s] * r * m;
                        }
                    }
                }
            }
        }
    }

    private void bleed(double d) {
        if (!(this.bloodAmount <= 0.0)) {
            for (GoreSim.Piece piece : (Iterable<GoreSim.Piece>) this.pieces) {
                for (double[] e : piece.wounds) {
                    double f = this.time - e[6];
                    if (!(f > 2.6)) {
                        double g =
                                Math.pow(Math.max(0.0, Math.sin(f * Math.PI * 2.0 * 1.6)), 6.0)
                                        * Math.exp(-f * 1.1);
                        double h =
                                (g * 90.0 + 8.0 * Math.exp(-f * 2.0))
                                        * Math.min(1.3, 0.3 + e[7] * 5.0)
                                        * this.bloodAmount;
                        double i = h * d;
                        int j = (int) i + (this.rnd() < i - (int) i ? 1 : 0);
                        if (j > 0) {
                            double[] k = piece.toWorld(new double[] {e[0], e[1], e[2]});
                            double[] l = piece.dirToWorld(new double[] {e[3], e[4], e[5]});
                            double[] m = piece.pointVel(k);
                            this.spray(k, l, m, j, 0.4 + g * 2.6, 1.2 + g * 3.4, e[7] * 0.8);
                        }
                    }
                }
            }
        }
    }

    private void dropsStep(double d, GoreSim.World world) {
        int i = 0;

        for (int j = 0; j < this.nDrops; j++) {
            int k = j * 9;
            this.drops[k + 7] = this.drops[k + 7] + (float) d;
            if (!(this.drops[k + 7] > this.drops[k + 8])) {
                this.drops[k + 4] = this.drops[k + 4] - (float) (21.6 * d);
                float f = (float) Math.exp(-0.8 * d);
                this.drops[k + 3] = this.drops[k + 3] * f;
                this.drops[k + 5] = this.drops[k + 5] * f;
                float g = this.drops[k] + this.drops[k + 3] * (float) d;
                float h = this.drops[k + 1] + this.drops[k + 4] * (float) d;
                float l = this.drops[k + 2] + this.drops[k + 5] * (float) d;
                if (world != null) {
                    int m = (int) Math.floor(g);
                    int n = (int) Math.floor(h);
                    int o = (int) Math.floor(l);
                    double e = world.top(m, n, o);
                    if (e > 0.001 && h - n < e) {
                        int p = (int) Math.floor(this.drops[k]);
                        int q = (int) Math.floor(this.drops[k + 1]);
                        int r = (int) Math.floor(this.drops[k + 2]);
                        double v = 0.0;
                        double w = 0.0;
                        double x = 0.0;
                        double s;
                        double t;
                        double u;
                        if (q <= n && (q != n || !(this.drops[k + 1] - n >= e))) {
                            if (p != m) {
                                v = p > m ? 1.0 : -1.0;
                                s = p > m ? m + 1 + 0.003 : m - 0.003;
                                t = h;
                                u = l;
                            } else if (r != o) {
                                x = r > o ? 1.0 : -1.0;
                                s = g;
                                t = h;
                                u = r > o ? o + 1 + 0.003 : o - 0.003;
                            } else if (q < n) {
                                w = -1.0;
                                s = g;
                                t = n - 0.003;
                                u = l;
                            } else {
                                w = 1.0;
                                s = g;
                                t = n + e + 0.003;
                                u = l;
                            }
                        } else {
                            w = 1.0;
                            s = g;
                            t = n + e + 0.003;
                            u = l;
                        }

                        if (!(w < 0.0)) {
                            double y =
                                    Math.max(
                                            0.06,
                                            this.drops[k + 6]
                                                    * (4.0 + 0.15 * Math.abs(this.drops[k + 4])));
                            this.stain(s, t, u, v, w, x, Math.min(0.16, y));
                        }
                        continue;
                    }
                }

                this.drops[k] = g;
                this.drops[k + 1] = h;
                this.drops[k + 2] = l;
                if (i != j) {
                    System.arraycopy(this.drops, k, this.drops, i * 9, 9);
                }

                i++;
            }
        }

        this.nDrops = i;
    }

    public void emitPieces(int i, double d, double e, double f, double g, GoreSim.Sink sink) {
        for (GoreSim.Piece piece : (Iterable<GoreSim.Piece>) this.pieces) {
            if (piece.skin == i && !(piece.alpha * g <= 0.003)) {
                float h = (float) (piece.alpha * g);

                for (GoreSim.Poly poly : piece.polys) {
                    float j = poly.outer ? -h : h;

                    for (GoreSim.Face face : poly.faces) {
                        double[] k = piece.dirToWorld(new double[] {face.nx, face.ny, face.nz});
                        float l = (float) (k[0] * 0.5 + 0.5);
                        float m = (float) (k[1] * 0.5 + 0.5);
                        float n = (float) (k[2] * 0.5 + 0.5);
                        int o = face.p.length;
                        double[][] p = new double[o][];

                        for (int q = 0; q < o; q++) {
                            GoreSim.Vt vt = face.p[q];
                            p[q] = piece.toWorld(new double[] {vt.x, vt.y, vt.z});
                        }

                        if (face.mat == 1) {
                            double y = 0.0;
                            double ba = 0.0;
                            double bb = 0.0;
                            double r = 0.0;
                            double s = 0.0;

                            for (int t = 0; t < o; t++) {
                                y += p[t][0];
                                ba += p[t][1];
                                bb += p[t][2];
                                r += face.p[t].u;
                                s += face.p[t].v;
                            }

                            y /= o;
                            ba /= o;
                            bb /= o;
                            r /= o;
                            s /= o;
                            int bc = piece.tag == 0 && Math.abs(face.ny) > 0.75 ? 2 : piece.tag;
                            float u = 1.0F + 0.05F * Math.max(0, Math.min(7, bc));

                            for (int v = 0; v < o; v++) {
                                int w = (v + 1) % o;
                                sink.v(
                                        (float) (y - d),
                                        (float) (ba - e),
                                        (float) (bb - f),
                                        (float) r,
                                        (float) s,
                                        l,
                                        m,
                                        n,
                                        u,
                                        0.0F,
                                        j);
                                sink.v(
                                        (float) (p[v][0] - d),
                                        (float) (p[v][1] - e),
                                        (float) (p[v][2] - f),
                                        (float) face.p[v].u,
                                        (float) face.p[v].v,
                                        l,
                                        m,
                                        n,
                                        u,
                                        1.0F,
                                        j);
                                sink.v(
                                        (float) (p[w][0] - d),
                                        (float) (p[w][1] - e),
                                        (float) (p[w][2] - f),
                                        (float) face.p[w].u,
                                        (float) face.p[w].v,
                                        l,
                                        m,
                                        n,
                                        u,
                                        1.0F,
                                        j);
                            }
                        } else {
                            float x =
                                    face.mat == 0 && piece.charK > 0.0
                                            ? (float) (2.0 + Math.min(1.0, piece.charK))
                                            : 0.0F;

                            for (int z = 1; z + 1 < o; z++) {
                                GoreSim.Vt vt1 = face.p[0];
                                GoreSim.Vt vt2 = face.p[z];
                                GoreSim.Vt vt3 = face.p[z + 1];
                                sink.v(
                                        (float) (p[0][0] - d),
                                        (float) (p[0][1] - e),
                                        (float) (p[0][2] - f),
                                        (float) vt1.u,
                                        (float) vt1.v,
                                        l,
                                        m,
                                        n,
                                        face.mat,
                                        x,
                                        j);
                                sink.v(
                                        (float) (p[z][0] - d),
                                        (float) (p[z][1] - e),
                                        (float) (p[z][2] - f),
                                        (float) vt2.u,
                                        (float) vt2.v,
                                        l,
                                        m,
                                        n,
                                        face.mat,
                                        x,
                                        j);
                                sink.v(
                                        (float) (p[z + 1][0] - d),
                                        (float) (p[z + 1][1] - e),
                                        (float) (p[z + 1][2] - f),
                                        (float) vt3.u,
                                        (float) vt3.v,
                                        l,
                                        m,
                                        n,
                                        face.mat,
                                        x,
                                        j);
                            }
                        }
                    }
                }
            }
        }
    }

    public void emitSinews(double d, double e, double f, GoreSim.Sink sink) {
        for (GoreSim.Sinew sinew : (Iterable<GoreSim.Sinew>) this.sinews) {
            double[] g = sinew.a.toWorld(sinew.la);
            double[] h = sinew.b.toWorld(sinew.lb);
            double i = sinew.broken ? this.time - sinew.brokeAt : -1.0;
            if ((!sinew.broken || !(i > 0.6))
                    && (!sinew.joint || sinew.broken || !(dist(g, h) < 0.06))) {
                for (int j = 0; j < sinew.strands; j++) {
                    double k = (j - 1) * 0.018;
                    double[] l =
                            norm(
                                    cross(
                                            new double[] {h[0] - g[0], h[1] - g[1], h[2] - g[2]},
                                            new double[] {0.0, 1.0, 0.0}));
                    double m = dist(g, h);
                    double n =
                            Math.min(
                                    1.0,
                                    Math.max(
                                            0.0,
                                            (m - sinew.rest)
                                                    / Math.max(0.01, sinew.snap - sinew.rest)));
                    double o = 0.012 * (1.0 - 0.6 * n) * (1.0 - 0.3 * Math.abs(j - 1));
                    byte b = 8;
                    double[][] p = new double[b + 1][];

                    for (int q = 0; q <= b; q++) {
                        double r = (double) q / b;
                        double[] s =
                                new double[] {
                                    g[0] + (h[0] - g[0]) * r + l[0] * k,
                                    g[1] + (h[1] - g[1]) * r + l[1] * k,
                                    g[2] + (h[2] - g[2]) * r + l[2] * k
                                };
                        double t = (1.0 - n) * 0.05 * Math.sin(Math.PI * r);
                        if (sinew.broken) {
                            double u = r < 0.5 ? r * 2.0 : (1.0 - r) * 2.0;
                            double[] v = r < 0.5 ? g : h;
                            double w = Math.min(1.0, i * 4.0);
                            s =
                                    new double[] {
                                        v[0] + (s[0] - v[0]) * (1.0 - w * 0.7),
                                        v[1] + (s[1] - v[1]) * (1.0 - w * 0.7) - u * 0.08 * w,
                                        v[2] + (s[2] - v[2]) * (1.0 - w * 0.7)
                                    };
                            if (Math.abs(r - 0.5) < 0.07) {
                                continue;
                            }
                        }

                        s[1] -= t;
                        p[q] = s;
                    }

                    ribbon(p, o, d, e, f, sink);
                }
            }
        }
    }

    private static void ribbon(
            double[][] d, double e, double f, double g, double h, GoreSim.Sink sink) {
        for (int i = 0; i + 1 < d.length; i++) {
            if (d[i] != null && d[i + 1] != null) {
                double[] j = d[i];
                double[] k = d[i + 1];
                double[] l = new double[] {j[0] - f, j[1] - g, j[2] - h};
                double[] m = norm(new double[] {k[0] - j[0], k[1] - j[1], k[2] - j[2]});
                double[] n = norm(cross(m, l));
                double[] o = norm(cross(n, m));
                float p = (float) (o[0] * 0.5 + 0.5);
                float q = (float) (o[1] * 0.5 + 0.5);
                float r = (float) (o[2] * 0.5 + 0.5);
                double[][] s =
                        new double[][] {
                            {j[0] - n[0] * e, j[1] - n[1] * e, j[2] - n[2] * e},
                            {j[0] + n[0] * e, j[1] + n[1] * e, j[2] + n[2] * e},
                            {k[0] + n[0] * e, k[1] + n[1] * e, k[2] + n[2] * e},
                            {k[0] - n[0] * e, k[1] - n[1] * e, k[2] - n[2] * e}
                        };
                double[][] t =
                        new double[][] {
                            {(double) i / (d.length - 1), -1.0},
                            {(double) i / (d.length - 1), 1.0},
                            {(double) (i + 1) / (d.length - 1), 1.0},
                            {(double) (i + 1) / (d.length - 1), -1.0}
                        };

                for (int u : new int[] {0, 1, 2, 0, 2, 3}) {
                    sink.v(
                            (float) (s[u][0] - f),
                            (float) (s[u][1] - g),
                            (float) (s[u][2] - h),
                            (float) t[u][0],
                            (float) t[u][1],
                            p,
                            q,
                            r,
                            7.0F,
                            0.0F,
                            1.0F);
                }
            }
        }
    }

    public void emitDrops(double d, double e, double f, GoreSim.Sink sink) {
        for (int i = 0; i < this.nDrops; i++) {
            int j = i * 9;
            double[] g =
                    new double[] {this.drops[j] - d, this.drops[j + 1] - e, this.drops[j + 2] - f};
            double[] h = new double[] {this.drops[j + 3], this.drops[j + 4], this.drops[j + 5]};
            double k = Math.sqrt(dot(h, h));
            double[] l =
                    k > 1.0E-4
                            ? new double[] {h[0] / k, h[1] / k, h[2] / k}
                            : new double[] {0.0, 1.0, 0.0};
            double[] m = norm(cross(l, g));
            int n = i * -1640531535;
            n ^= n >>> 15;
            n *= -2048144789;
            n ^= n >>> 13;
            double o = 0.4 + 1.4 * Math.pow((n & 1023) / 1023.0, 2.2);
            double p = this.drops[j + 6] * 0.62 * o;
            double q = p + k * 0.018;
            float r = this.drops[j + 7] / this.drops[j + 8];
            double[][] s =
                    new double[][] {
                        {
                            g[0] - m[0] * p - l[0] * q,
                            g[1] - m[1] * p - l[1] * q,
                            g[2] - m[2] * p - l[2] * q
                        },
                        {
                            g[0] + m[0] * p - l[0] * q,
                            g[1] + m[1] * p - l[1] * q,
                            g[2] + m[2] * p - l[2] * q
                        },
                        {
                            g[0] + m[0] * p + l[0] * q,
                            g[1] + m[1] * p + l[1] * q,
                            g[2] + m[2] * p + l[2] * q
                        },
                        {
                            g[0] - m[0] * p + l[0] * q,
                            g[1] - m[1] * p + l[1] * q,
                            g[2] - m[2] * p + l[2] * q
                        }
                    };
            double[][] t = new double[][] {{-1.0, -1.0}, {1.0, -1.0}, {1.0, 1.0}, {-1.0, 1.0}};

            for (int u : new int[] {0, 1, 2, 0, 2, 3}) {
                sink.v(
                        (float) s[u][0],
                        (float) s[u][1],
                        (float) s[u][2],
                        (float) t[u][0],
                        (float) t[u][1],
                        0.5F,
                        1.0F,
                        0.5F,
                        2.0F,
                        r,
                        (float) (q / p));
            }
        }
    }

    public void emitStains(double d, double e, double f, GoreSim.Sink sink) {
        for (int i = 0; i < this.nStains; i++) {
            int j = i * 10;
            double[] g =
                    new double[] {
                        this.stains[j] - d, this.stains[j + 1] - e, this.stains[j + 2] - f
                    };
            double[] h = new double[] {this.stains[j + 3], this.stains[j + 4], this.stains[j + 5]};
            double k = this.stains[j + 6];
            double[] l = perp(h);
            double[] m = cross(h, l);
            double n = this.stains[j + 9];
            double[] o =
                    new double[] {
                        l[0] * Math.cos(n) + m[0] * Math.sin(n),
                        l[1] * Math.cos(n) + m[1] * Math.sin(n),
                        l[2] * Math.cos(n) + m[2] * Math.sin(n)
                    };
            double[] p = cross(h, o);
            double[][] q = new double[4][];
            double[][] r = new double[][] {{-1.0, -1.0}, {1.0, -1.0}, {1.0, 1.0}, {-1.0, 1.0}};

            for (int s = 0; s < 4; s++) {
                q[s] =
                        new double[] {
                            g[0] + (o[0] * r[s][0] + p[0] * r[s][1]) * k,
                            g[1] + (o[1] * r[s][0] + p[1] * r[s][1]) * k,
                            g[2] + (o[2] * r[s][0] + p[2] * r[s][1]) * k
                        };
            }

            float w = (float) (h[0] * 0.5 + 0.5);
            float t = (float) (h[1] * 0.5 + 0.5);
            float u = (float) (h[2] * 0.5 + 0.5);

            for (int v : new int[] {0, 1, 2, 0, 2, 3}) {
                sink.v(
                        (float) q[v][0],
                        (float) q[v][1],
                        (float) q[v][2],
                        (float) r[v][0],
                        (float) r[v][1],
                        w,
                        t,
                        u,
                        3.0F,
                        this.stains[j + 8],
                        this.stains[j + 7]);
            }
        }
    }

    static double sq(double d) {
        return d * d;
    }

    static double dot(double[] d, double[] e) {
        return d[0] * e[0] + d[1] * e[1] + d[2] * e[2];
    }

    static double[] cross(double[] d, double[] e) {
        return new double[] {
            d[1] * e[2] - d[2] * e[1], d[2] * e[0] - d[0] * e[2], d[0] * e[1] - d[1] * e[0]
        };
    }

    static double[] norm(double[] d) {
        double e = Math.sqrt(dot(d, d));
        return e < 1.0E-12
                ? new double[] {0.0, 1.0, 0.0}
                : new double[] {d[0] / e, d[1] / e, d[2] / e};
    }

    static double dist(double[] d, double[] e) {
        return Math.sqrt(sq(d[0] - e[0]) + sq(d[1] - e[1]) + sq(d[2] - e[2]));
    }

    static double[] perp(double[] d) {
        double[] e =
                Math.abs(d[1]) < 0.9 ? new double[] {0.0, 1.0, 0.0} : new double[] {1.0, 0.0, 0.0};
        return norm(cross(d, e));
    }

    static final class Face {
        final GoreSim.Vt[] p;
        final int mat;
        final double nx;
        final double ny;
        final double nz;
        final double capR;

        Face(GoreSim.Vt[] vts, int i, double d, double e, double f, double g) {
            this.p = vts;
            this.mat = i;
            this.nx = d;
            this.ny = e;
            this.nz = f;
            this.capR = g;
        }
    }

    public static final class Piece {
        final List<GoreSim.Poly> polys = new ArrayList<>();
        public final double[] x = new double[3];
        public final double[] v = new double[3];
        public final double[] w = new double[3];
        public final double[] R = new double[] {1.0, 0.0, 0.0, 0.0, 1.0, 0.0, 0.0, 0.0, 1.0};
        double mass = 1.0;
        double iInv = 1.0;
        double radius = 0.2;
        public int skin;
        public int tag;
        public boolean held;
        public boolean glued;
        final List<double[]> wounds = new ArrayList<>();
        double rest;
        public double alpha = 1.0;
        public double charK = 0.0;

        public double[] toWorld(double[] d) {
            return new double[] {
                this.x[0] + this.R[0] * d[0] + this.R[1] * d[1] + this.R[2] * d[2],
                this.x[1] + this.R[3] * d[0] + this.R[4] * d[1] + this.R[5] * d[2],
                this.x[2] + this.R[6] * d[0] + this.R[7] * d[1] + this.R[8] * d[2]
            };
        }

        public double[] toLocal(double[] d) {
            double e = d[0] - this.x[0];
            double f = d[1] - this.x[1];
            double g = d[2] - this.x[2];
            return new double[] {
                this.R[0] * e + this.R[3] * f + this.R[6] * g,
                this.R[1] * e + this.R[4] * f + this.R[7] * g,
                this.R[2] * e + this.R[5] * f + this.R[8] * g
            };
        }

        double[] dirToWorld(double[] d) {
            return new double[] {
                this.R[0] * d[0] + this.R[1] * d[1] + this.R[2] * d[2],
                this.R[3] * d[0] + this.R[4] * d[1] + this.R[5] * d[2],
                this.R[6] * d[0] + this.R[7] * d[1] + this.R[8] * d[2]
            };
        }

        double[] dirToLocal(double[] d) {
            return new double[] {
                this.R[0] * d[0] + this.R[3] * d[1] + this.R[6] * d[2],
                this.R[1] * d[0] + this.R[4] * d[1] + this.R[7] * d[2],
                this.R[2] * d[0] + this.R[5] * d[1] + this.R[8] * d[2]
            };
        }

        public double[] pointVel(double[] d) {
            double e = d[0] - this.x[0];
            double f = d[1] - this.x[1];
            double g = d[2] - this.x[2];
            return new double[] {
                this.v[0] + this.w[1] * g - this.w[2] * f,
                this.v[1] + this.w[2] * e - this.w[0] * g,
                this.v[2] + this.w[0] * f - this.w[1] * e
            };
        }

        public void setAxes(double[] d, double[] e, double[] f) {
            this.R[0] = d[0];
            this.R[1] = e[0];
            this.R[2] = f[0];
            this.R[3] = d[1];
            this.R[4] = e[1];
            this.R[5] = f[1];
            this.R[6] = d[2];
            this.R[7] = e[2];
            this.R[8] = f[2];
        }

        public int polyCount() {
            return this.polys.size();
        }
    }

    static final class Poly {
        final List<GoreSim.Face> faces = new ArrayList<>();
        final boolean outer;

        Poly(boolean bl) {
            this.outer = bl;
        }
    }

    static final class Sinew {
        GoreSim.Piece a;
        GoreSim.Piece b;
        double[] la;
        double[] lb;
        double rest;
        double snap;
        boolean broken;
        double brokeAt;
        int strands;
        boolean joint;
    }

    public interface Sink {
        void v(
                float f,
                float g,
                float h,
                float i,
                float j,
                float k,
                float l,
                float m,
                float n,
                float o,
                float p);
    }

    static final class Vt {
        double x;
        double y;
        double z;
        double u;
        double v;
        int stamp;

        Vt(double d, double e, double f, double g, double h) {
            this.x = d;
            this.y = e;
            this.z = f;
            this.u = g;
            this.v = h;
        }

        GoreSim.Vt lerp(GoreSim.Vt vt1, double d) {
            return new GoreSim.Vt(
                    this.x + (vt1.x - this.x) * d,
                    this.y + (vt1.y - this.y) * d,
                    this.z + (vt1.z - this.z) * d,
                    this.u + (vt1.u - this.u) * d,
                    this.v + (vt1.v - this.v) * d);
        }
    }

    public interface World {
        double top(int i, int j, int k);

        default boolean solid(int i, int j, int k) {
            return this.top(i, j, k) > 0.001;
        }
    }
}
