package dev.clarity.modules.visual.outfit;

import java.nio.charset.StandardCharsets;

public final class Outfits {
    public static final String[] NAMES = new String[] {"Tactical", "Hazmat", "Winter"};
    private static final Outfit[] CACHE = new Outfit[NAMES.length];
    private static final int COYOTE = -6124958;
    private static final int COYOTE_D = -7571889;
    private static final int TAN_L = -4479364;
    private static final int BROWN = -9545156;
    private static final int GREEN = -9801392;
    private static final int WEB = -13948117;
    private static final int BLACK = -14803167;
    private static final int RUBBER = -14277598;
    private static final int LENS = -14998743;
    private static final int GLOVE = -13355729;
    private static final int OD = -10657210;
    private static final int RED = -5230550;
    private static final int GREY = -8552582;
    private static final int YELLOW = -1917396;
    private static final int YELLOW_D = -4022498;
    private static final int TAPE = -7434094;
    private static final int RUB = -14737374;
    private static final int PARKA = -4046548;
    private static final int PARKA_D = -6541022;
    private static final int FUR = -1779518;
    private static final int FUR_D = -4215152;
    private static final int FUR_T = -7439005;
    private static final int NAVY = -14011578;
    private static final int PACK = -12760518;
    private static final int PACK_D = -13747924;
    private static final int MAT = -12816753;
    private static final int LEATHER = -10797270;

    private Outfits() {}

    public static Outfit get(String string) {
        for (int i = 0; i < NAMES.length; i++) {
            if (NAMES[i].equals(string)) {
                if (CACHE[i] == null) {
                    CACHE[i] =
                            switch (i) {
                                case 0 -> tactical();
                                case 1 -> hazmat();
                                default -> winter();
                            };
                }

                return CACHE[i];
            }
        }

        return get(NAMES[0]);
    }

    private static Outfit.Paint camo(int i) {
        return (box, p, d, e, f, k, l, m, n) -> {
            double g = Px.noise(d, e * 1.3, f, 2.6, i);
            double h = Px.noise(d + 7.0, e * 1.3, f - 3.0, 2.2, i + 5);
            int o = -6124958;
            if (g > 0.62) {
                o = -9545156;
            } else if (h > 0.64) {
                o = -9801392;
            } else if (g < 0.26) {
                o = -4479364;
            }

            if (Px.hash(d, e, f, i + 9) < 0.18) {
                o = Px.mul(o, 0.92);
            }

            if (Px.border(k, l, m, n)) {
                o = Px.mul(o, 0.82);
            }

            return o;
        };
    }

    private static Outfit.Paint molle(int i, int j) {
        Outfit.Paint paint = Px.plain(i, 0.05, true);
        return (box, m, d, e, f, n, o, p, q) -> {
            int r = paint.at(box, m, d, e, f, n, o, p, q);
            boolean bl = m == j || j < 0 && m != 4 && m != 5;
            if (bl && !Px.border(n, o, p, q)) {
                int s = (int) Math.floor(e);
                if ((s & 1) == 0) {
                    r = Px.mul(i, 0.86);
                    if (Math.floorMod(n, 3) == 1) {
                        r = Px.mul(i, 0.72);
                    }
                }

                return r;
            } else {
                return r;
            }
        };
    }

    private static Outfit.Paint pouch(int i, int j) {
        return (box, m, d, e, f, n, o, p, q) -> {
            int r = Px.plain(i, 0.05, false).at(box, m, d, e, f, n, o, p, q);
            if (m == 4) {
                return Px.mul(i, 1.08);
            }

            if (o == 0) {
                r = Px.mul(i, 1.1);
            } else if (o == 1) {
                r = Px.mul(i, 0.74);
            }

            if (m == 0 && o == 1 && n == p / 2) {
                r = j;
            }

            if (n == 0 || n == p - 1 || o == q - 1) {
                r = Px.mul(r, 0.8);
            }

            return r;
        };
    }

    static Outfit tactical() {
        Outfit outfit = new Outfit("Tactical");
        Outfit.Paint paint = camo(3);
        outfit.span(
                0,
                0,
                -4.75,
                -9.0,
                -4.75,
                4.75,
                -5.25,
                4.75,
                (box3, k, e, f, g, l, m, n, o) -> {
                    if (k == 4 && Math.abs(e) < 2.0 && g > -2.0 && g < 2.0
                            || k == 1 && Math.abs(e) < 2.0 && f < -6.5 && f > -8.5) {
                        return Px.hash(e, f, g, 4) < 0.5 ? -9477560 : -10069697;
                    } else {
                        return paint.at(box3, k, e, f, g, l, m, n, o);
                    }
                });
        outfit.span(0, 0, -4.75, -5.25, -0.75, 4.75, -3.5, 4.75, paint);

        for (int b = -1; b <= 1; b += 2) {
            outfit.span(
                    0,
                    0,
                    b < 0 ? -5.25 : 4.75,
                    -7.0,
                    -3.5,
                    b < 0 ? -4.75 : 5.25,
                    -6.25,
                    2.75,
                    Px.plain(-13948117, 0.04, false));
            outfit.span(
                    0,
                    0,
                    b < 0 ? -5.75 : 4.75,
                    -4.75,
                    -2.0,
                    b < 0 ? -4.75 : 5.75,
                    -1.25,
                    1.0,
                    (box3, k, e, f, g, l, m, n, o) -> {
                        int p = Px.plain(-10657210, 0.05, true).at(box3, k, e, f, g, l, m, n, o);
                        if ((k == 2 || k == 3) && l > 0 && l < n - 1 && m > 0 && m < o - 1) {
                            p = (l + m) % 2 == 0 ? -13750230 : -12170692;
                        }

                        return p;
                    });
        }

        outfit.span(0, 0, -1.25, -8.25, -5.25, 1.25, -6.0, -4.75, Px.plain(-14803167, 0.06, true));
        Outfit.Paint paint4 = molle(-6124958, -1);
        outfit.span(1, 1, -4.5, 5.5, -2.6, 4.5, 9.0, 2.6, molle(-7571889, -1));
        outfit.span(1, 1, -3.75, 0.75, -3.1, 3.75, 9.0, -2.6, molle(-6124958, 0));
        outfit.span(1, 1, -3.75, 0.75, 2.6, 3.75, 9.0, 3.1, molle(-6124958, 1));
        Outfit.Box box =
                outfit.span(
                        1, 1, -3.5, -0.5, -2.9, -1.75, 0.75, 2.9, Px.plain(-6124958, 0.05, true));
        outfit.mirror(box, Px.plain(-6124958, 0.05, true));

        for (int i = 0; i < 3; i++) {
            double d = -3.5 + i * 2.5;
            outfit.span(1, 1, d, 5.0, -4.2, d + 2.0, 8.75, -3.1, pouch(-7571889, -6124958));
        }

        outfit.span(
                1,
                1,
                -2.5,
                1.5,
                -3.75,
                2.5,
                4.5,
                -3.1,
                (box3, k, e, f, g, l, m, n, o) -> {
                    int p = pouch(-7571889, -7571889).at(box3, k, e, f, g, l, m, n, o);
                    if (k == 0 && m == 2 && l >= 1 && l <= n - 2) {
                        p = l == 1 ? -11775686 : -10657210;
                    }

                    return p;
                });
        outfit.span(1, 1, -3.25, 1.75, 3.1, 3.25, 7.75, 3.75, molle(-7571889, 1));
        outfit.span(1, 1, -1.0, 0.0, 3.0, 1.0, 0.75, 3.6, Px.plain(-13948117, 0.0, false));
        outfit.span(
                1,
                1,
                -4.6,
                9.5,
                -2.6,
                4.6,
                11.0,
                2.6,
                (box3, k, e, f, g, l, m, n, o) -> {
                    int p = Px.plain(-13948117, 0.08, false).at(box3, k, e, f, g, l, m, n, o);
                    if (k == 0 && Math.abs(e) < 1.0) {
                        p = m == 0 ? -11184294 : -12631740;
                    }

                    return p;
                });
        outfit.span(
                1,
                1,
                -3.5,
                9.25,
                2.6,
                -1.0,
                11.75,
                3.6,
                (box3, k, e, f, g, l, m, n, o) -> {
                    int p = pouch(-7571889, -5230550).at(box3, k, e, f, g, l, m, n, o);
                    if (k == 1 && m == 1 && l == 1) {
                        p = -5230550;
                    }

                    return p;
                });
        Outfit.Paint paint5 =
                (box3, k, e, f, g, l, m, n, o) -> {
                    int p = Px.plain(-13355729, 0.06, false).at(box3, k, e, f, g, l, m, n, o);
                    if (k != 4 && k != 5 && m == 0) {
                        p = -7571889;
                    }

                    boolean bl = box3.part == 2 ? k == 2 : k == 3;
                    if (bl && m == 1 && l > 0 && l < n - 1) {
                        p = -14540001;
                    }

                    if (k == 5) {
                        p = Px.mul(p, 0.85);
                    }

                    return p;
                };
        Outfit.Box box2 = outfit.span(2, -1, -3.4, 7.25, -2.4, 1.4, 10.4, 2.4, paint5);
        outfit.mirror(box2, paint5);
        Outfit.Paint paint1 =
                (box3, k, e, f, g, l, m, n, o) -> {
                    boolean bl = box3.part == 2 ? k == 2 : k == 3;
                    if (!bl) {
                        return -10657210;
                    } else if (Px.border(l, m, n, o)) {
                        return -11973321;
                    } else {
                        return Px.hash(e, f, g, 2) < 0.5 ? -9538733 : -10657210;
                    }
                };
        Outfit.Box box1 = outfit.span(2, 1, -3.55, -0.5, -1.5, -3.25, 1.5, 1.5, paint1);
        outfit.mirror(box1, paint1);
        Outfit.Paint paint2 =
                (box3, k, e, f, g, l, m, n, o) -> {
                    int p = Px.plain(-14803167, 0.08, false).at(box3, k, e, f, g, l, m, n, o);
                    if (k == 0 && m == 1 && l > 0 && l < n - 1) {
                        p = -13355462;
                    }

                    if (k == 0 && (l == 0 || l == n - 1 || m == o - 1)) {
                        p = -15461355;
                    }

                    return p;
                };

        for (int j = 4; j <= 5; j++) {
            outfit.span(
                    j, 2, -2.45, 6.0, -2.45, 2.45, 6.75, 2.45, Px.plain(-13948117, 0.05, false));
            outfit.span(j, 2, -2.25, 4.75, -2.95, 2.25, 8.0, -2.35, paint2);
            Outfit.Paint paint3 =
                    (box3, k, e, f, g, l, m, n, o) -> {
                        if (f > 11.25) {
                            return k == 5
                                    ? -15066856
                                    : (Math.floorMod(l, 2) == 0 ? -14277598 : -13619926);
                        }

                        int p = Px.plain(-7571889, 0.07, false).at(box3, k, e, f, g, l, m, n, o);
                        if (k == 0 && f < 10.5 && l > 0 && l < n - 1) {
                            p = m % 2 == 0 ? -10530502 : -8754612;
                        }

                        if (k == 4) {
                            p = Px.mul(p, 0.9);
                        }

                        if (m == 0 && k != 4 && k != 5) {
                            p = Px.mul(p, 0.82);
                        }

                        return p;
                    };
            outfit.span(j, 3, -2.45, 8.5, -2.7, 2.45, 12.0, 2.45, paint3);
        }

        outfit.span(4, 2, -2.45, 2.5, -2.45, 2.45, 3.25, 2.45, Px.plain(-13948117, 0.05, false));
        outfit.span(
                4,
                2,
                -3.25,
                1.25,
                -1.25,
                -2.45,
                6.0,
                1.75,
                (box3, k, e, f, g, l, m, n, o) -> {
                    int p = Px.plain(-14803167, 0.07, false).at(box3, k, e, f, g, l, m, n, o);
                    if (k == 2 && m == 1) {
                        p = -13750477;
                    }

                    return p;
                });
        outfit.span(4, 2, -3.15, -0.25, 0.25, -2.55, 1.25, 1.5, Px.plain(-14013650, 0.05, false));
        return outfit.bake();
    }

    private static Outfit.Paint suit() {
        return (box, n, d, e, f, i, j, k, l) -> {
            double g = Px.noise(d, e * 0.6, f, 2.0, 11);
            int m =
                    g > 0.66
                            ? Px.mul(-1917396, 0.93)
                            : (g < 0.25 ? Px.mul(-1917396, 1.04) : -1917396);
            if (Px.hash(d, e, f, 12) < 0.1) {
                m = Px.mul(m, 0.95);
            }

            if (Px.border(i, j, k, l)) {
                m = -4022498;
            }

            return m;
        };
    }

    private static Outfit.Paint tape() {
        return (box, i, d, e, f, l, j, m, n) -> {
            int k = Px.hash(d, e, f, 14) < 0.3 ? Px.mul(-7434094, 0.92) : -7434094;
            if (i != 4 && i != 5 && j == 0) {
                k = Px.mul(-7434094, 1.12);
            }

            return k;
        };
    }

    static Outfit hazmat() {
        Outfit outfit = new Outfit("Hazmat");
        Outfit.Paint paint = suit();
        outfit.span(
                0,
                0,
                -4.75,
                -8.75,
                -4.75,
                4.75,
                0.25,
                4.75,
                (box, k, e, f, g, l, m, n, o) -> {
                    if (k == 0) {
                        if (Math.abs(e) < 3.5 && f > -7.25 && f < -2.75) {
                            return 0;
                        }

                        if (Math.abs(e) < 4.5 && f > -8.0 && f < -2.0) {
                            return -14013651;
                        }
                    }

                    return paint.at(box, k, e, f, g, l, m, n, o);
                });
        outfit.span(
                0,
                0,
                -3.5,
                -7.25,
                -4.6,
                3.5,
                -2.75,
                -4.55,
                (box, k, e, f, g, l, m, n, o) -> {
                    if (k != 0 && k != 1) {
                        return 0;
                    } else {
                        return k != 0 || (l != 5 || m != 1) && (l != 6 || m != 0) ? 0 : -1058606604;
                    }
                });
        outfit.span(
                0,
                0,
                -2.25,
                -2.75,
                -5.5,
                2.25,
                -0.25,
                -4.75,
                (box, k, e, f, g, l, m, n, o) -> {
                    int p = Px.plain(-14737374, 0.08, false).at(box, k, e, f, g, l, m, n, o);
                    if (k == 0 && m == 0) {
                        p = -13355462;
                    }

                    return p;
                });
        outfit.span(
                0,
                0,
                -1.25,
                -2.25,
                -6.75,
                1.25,
                0.0,
                -5.5,
                (box, k, e, f, g, l, m, n, o) -> {
                    if (k == 0) {
                        return l != 0 && l != n - 1 && m != 0 && m != o - 1
                                ? ((l + m) % 2 == 0 ? -13881807 : -12894654)
                                : -11184036;
                    } else {
                        return m == 0 && k != 4
                                ? -7697007
                                : (Px.hash(e, f, g, 15) < 0.3 ? -9539210 : -8683901);
                    }
                });
        outfit.span(
                1,
                1,
                -4.6,
                -0.4,
                -2.6,
                4.6,
                12.4,
                2.6,
                (box, k, e, f, g, l, m, n, o) -> {
                    if (k == 0 && (l == n / 2 || l == n / 2 - 1) && m > 0) {
                        return l == n / 2 ? -4022498 : Px.mul(-4022498, 0.9);
                    }

                    if (k == 1 && Math.abs(e) < 2.5 && f > 1.5 && f < 4.5) {
                        int p = (int) Math.floor(e + 2.5);
                        int q = (int) Math.floor(f - 1.5);
                        if (q == 1 && p >= 1 && p <= 3) {
                            return -12961222;
                        } else {
                            return q == 0 && p == 1 ? -4179669 : -1184280;
                        }
                    } else {
                        return k == 0 && e > 1.5 && e < 3.5 && f > 2.0 && f < 3.0
                                ? -1184280
                                : paint.at(box, k, e, f, g, l, m, n, o);
                    }
                });

        for (int i = 2; i <= 3; i++) {
            double d = i == 2 ? -3.5 : -1.5;
            outfit.span(i, 1, d, -2.5, -2.5, d + 5.0, 8.0, 2.5, paint);
            outfit.span(
                    i,
                    -1,
                    d + 0.05,
                    7.5,
                    -2.45,
                    d + 4.95,
                    10.45,
                    2.45,
                    (box, k, e, f, g, l, m, n, o) -> {
                        int p = Px.plain(-14737374, 0.07, false).at(box, k, e, f, g, l, m, n, o);
                        if (k != 4 && k != 5 && m == o - 1) {
                            p = -13947857;
                        }

                        return p;
                    });
            outfit.span(i, -1, d - 0.1, 7.0, -2.6, d + 5.1, 8.0, 2.6, tape());
        }

        for (int j = 4; j <= 5; j++) {
            outfit.span(j, 2, -2.5, 0.0, -2.5, 2.5, 9.0, 2.5, paint);
            outfit.span(
                    j,
                    3,
                    -2.45,
                    8.25,
                    -2.75,
                    2.45,
                    12.0,
                    2.45,
                    (box, k, e, f, g, l, m, n, o) -> {
                        if (f > 11.3) {
                            return k == 5 ? -15461356 : -13882840;
                        }

                        int p = Px.plain(-14737374, 0.07, false).at(box, k, e, f, g, l, m, n, o);
                        if (k == 0 && m == 1) {
                            p = -13750221;
                        }

                        return p;
                    });
            outfit.span(j, 3, -2.6, 7.75, -2.9, 2.6, 8.75, 2.6, tape());
        }

        return outfit.bake();
    }

    private static Outfit.Paint quilted(int i) {
        return (box, k, d, e, f, n, o, p, q) -> {
            if (k != 4 && k != 5) {
                int l = Math.floorMod((int) Math.floor(e + 0.5), 3);
                int m = l == 2 ? Px.mul(i, 0.78) : (l == 0 ? Px.mul(i, 1.06) : i);
                if (Px.hash(d, e, f, 21) < 0.12) {
                    m = Px.mul(m, 0.94);
                }

                return m;
            } else {
                return Px.mul(i, k == 4 ? 1.0 : 0.85);
            }
        };
    }

    private static Outfit.Paint fur(int i) {
        return (box, p, d, e, f, k, l, m, n) -> {
            double g = Px.hash(d, e, f, i);
            boolean bl = k == 0 || l == 0 || k == m - 1 || l == n - 1;
            if (bl && g < 0.28 && m > 2 && n > 2) {
                return 0;
            }

            double h = Px.noise(d, e, f, 1.6, i + 1);
            int o = h > 0.6 ? -4215152 : -1779518;
            if (g > 0.9) {
                o = -7439005;
            } else if (g < 0.12) {
                o = Px.mul(o, 1.05);
            }

            return o;
        };
    }

    static Outfit winter() {
        Outfit outfit = new Outfit("Winter");
        Outfit.Paint paint = quilted(-4046548);
        outfit.span(
                0,
                0,
                -4.85,
                -9.0,
                -4.6,
                4.85,
                0.25,
                4.85,
                (box, k, f, g, h, l, m, n, o) ->
                        k == 0 && Math.abs(f) < 3.6 && g > -7.5
                                ? 0
                                : paint.at(box, k, f, g, h, l, m, n, o));
        Outfit.Paint paint1 = fur(31);
        outfit.span(0, 0, -5.5, -9.5, -5.75, 5.5, -7.25, -4.6, paint1);
        outfit.span(0, 0, -5.5, -7.25, -5.6, -3.6, 0.75, -4.6, paint1);
        outfit.span(0, 0, 3.6, -7.25, -5.6, 5.5, 0.75, -4.6, paint1);
        outfit.span(0, 0, -3.6, -0.75, -5.4, 3.6, 0.75, -4.6, paint1);
        outfit.span(
                0,
                0,
                -4.0,
                -10.75,
                -6.5,
                4.0,
                -8.0,
                -5.5,
                (box, k, f, g, h, l, m, n, o) -> {
                    if (k != 0) {
                        return Px.plain(-14013650, 0.06, false).at(box, k, f, g, h, l, m, n, o);
                    }

                    if (l != 0
                            && l != n - 1
                            && m != 0
                            && (l != n / 2 && l != n / 2 - 1 || m != o - 1)) {
                        if (m != 1 || l != 1 && l != n / 2 + 1) {
                            return m == 1 ? -1140170 : -3647446;
                        } else {
                            return -7512;
                        }
                    } else {
                        return -14013650;
                    }
                });
        Outfit.Paint paint2 = Px.plain(-14013650, 0.05, false);
        outfit.span(0, 0, -5.05, -8.75, -4.6, -4.85, -8.0, 4.85, paint2);
        outfit.span(0, 0, 4.85, -8.75, -4.6, 5.05, -8.0, 4.85, paint2);
        outfit.span(0, 0, -5.05, -8.75, 4.85, 5.05, -8.0, 5.05, paint2);
        outfit.span(
                1,
                1,
                -4.75,
                -0.4,
                -2.75,
                4.75,
                12.5,
                2.75,
                (box, k, f, g, h, l, m, n, o) -> {
                    if (k != 0 || l != n / 2 && l != n / 2 - 1) {
                        if (k == 0
                                && g > 8.5
                                && g < 9.5
                                && Math.abs(f) > 1.0
                                && Math.abs(f) < 4.0) {
                            return Px.mul(-4046548, 0.7);
                        } else {
                            return g > 11.5 && k != 4
                                    ? -14011578
                                    : paint.at(box, k, f, g, h, l, m, n, o);
                        }
                    } else {
                        return l == n / 2 ? -6541022 : Px.mul(-6541022, 0.88);
                    }
                });

        for (int b = -1; b <= 1; b += 2) {
            double d = b < 0 ? -3.25 : 1.75;
            outfit.span(1, 1, d, -0.6, -3.0, d + 1.5, 6.5, -2.75, Px.plain(-13747924, 0.06, false));
            outfit.span(1, 1, d, -0.75, -2.9, d + 1.5, -0.4, 2.9, Px.plain(-13747924, 0.06, false));
        }

        outfit.span(
                1,
                1,
                -3.75,
                2.75,
                2.75,
                3.75,
                10.75,
                5.0,
                (box, k, f, g, h, l, m, n, o) -> {
                    int p = Px.plain(-12760518, 0.06, true).at(box, k, f, g, h, l, m, n, o);
                    if (k == 1 && m == 2) {
                        p = -13747924;
                    }

                    if (k == 1 && m > 2 && (l == 1 || l == n - 2)) {
                        p = -14736354;
                    }

                    if (k == 1 && m == 2 && (l == 1 || l == n - 2)) {
                        p = -7697007;
                    }

                    return p;
                });
        outfit.span(
                1,
                1,
                -4.25,
                0.75,
                3.0,
                4.25,
                2.75,
                5.0,
                (box, k, f, g, h, l, m, p, n) -> {
                    if (k != 2 && k != 3) {
                        int o =
                                m == 0
                                        ? Px.mul(-12816753, 1.12)
                                        : (m == n - 1 ? Px.mul(-12816753, 0.8) : -12816753);
                        if (Math.abs(f) > 2.0 && Math.abs(f) < 3.0) {
                            o = -14736354;
                        }

                        return o;
                    } else {
                        return (l + m) % 3 == 0 ? Px.mul(-12816753, 0.75) : -12816753;
                    }
                });

        for (int i = 2; i <= 3; i++) {
            double e = i == 2 ? -3.6 : -1.4;
            outfit.span(i, 1, e, -2.6, -2.6, e + 5.2, 8.0, 2.6, paint);
            outfit.span(
                    i,
                    -1,
                    e + 0.1,
                    7.5,
                    -2.5,
                    e + 5.1,
                    8.5,
                    2.5,
                    (box, l, f, g, h, k, m, n, o) ->
                            k % 2 == 0 ? -14011578 : Px.mul(-14011578, 0.82));
            outfit.span(
                    i,
                    -1,
                    e + 0.2,
                    8.5,
                    -2.4,
                    e + 5.0,
                    10.4,
                    2.4,
                    (box, k, f, g, h, l, m, o, p) -> {
                        int n = Math.floorMod(l + m, 2) == 0 ? -10786950 : -11642517;
                        if (m == 0 && k != 4 && k != 5) {
                            n = -1779518;
                        }

                        return n;
                    });
        }

        for (int j = 4; j <= 5; j++) {
            outfit.span(
                    j,
                    3,
                    -2.45,
                    8.75,
                    -2.85,
                    2.45,
                    12.0,
                    2.45,
                    (box, k, f, g, h, l, m, n, o) -> {
                        if (g > 11.25) {
                            return k == 5 ? -15395563 : (l % 2 == 0 ? -14014683 : -13422547);
                        }

                        int p = Px.plain(-10797270, 0.08, false).at(box, k, f, g, h, l, m, n, o);
                        if (k == 0 && m > 0 && l == n / 2) {
                            p = -12965863;
                        }

                        return p;
                    });
            outfit.span(j, 3, -2.7, 7.75, -2.95, 2.7, 9.0, 2.7, fur(40 + j));
        }

        return outfit.bake();
    }
}
