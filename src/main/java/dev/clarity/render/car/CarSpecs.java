package dev.clarity.render.car;

import java.nio.charset.StandardCharsets;

final class CarSpecs {
    static final String[] NAMES = new String[] {"V12", "GT", "Muscle"};
    static final int[][] COLORS =
            new int[][] {{15906565, 1776413}, {2768735, 13214810}, {9313051, 1118484}};

    private CarSpecs() {}

    static boolean isSide(int i) {
        return i <= 3 || i >= 11 && i <= 13;
    }

    static boolean isTop(int i) {
        return i == 5 || i == 30 || i == 15;
    }

    static CarSpecs.Spec spec(int i) {
        CarSpecs.Spec spec =
                switch (i) {
                    case 1 -> new CarSpecs.GT();
                    case 2 -> new CarSpecs.Muscle();
                    default -> CarSpecs.V12.make();
                };
        spec.style = i;
        return spec;
    }

    static double[] arch(double d, double e) {
        byte b = 17;
        double[] f = new double[b * 2];

        for (int i = 0; i < b; i++) {
            double g = 3.891592653589793 - 4.641592653589793 * i / (b - 1);
            double h = Math.cos(g);
            double j = Math.sin(g);
            f[i * 2] = d * Math.signum(h) * Math.pow(Math.abs(h), e);
            f[i * 2 + 1] = d * Math.signum(j) * Math.pow(Math.abs(j), e);
        }

        return f;
    }

    static double inRoundRect(double d, double e, double f, double g, double h, double i) {
        double j = Math.abs(d - f) - g;
        double k = Math.abs(e) - h;
        return -(Math.hypot(Math.max(j + i, 0.0), Math.max(k + i, 0.0))
                + Math.min(Math.max(j + i, k + i), 0.0)
                - i);
    }

    static double nearer(double d, double e) {
        return Math.abs(e) < Math.abs(d) ? e : d;
    }

    static double[] shift(double[] d, double e) {
        double[] f = (double[]) d.clone();

        for (int b = 1; b < f.length; b += 2) {
            f[b] += e;
        }

        return f;
    }

    static final class Cabin {
        double floorY;
        double rearZ;
        double footZ;
        double halfW;
        double bulkTop;
        double doorZ0;
        double doorZ1;
        double beltY;
        double dashZ;
        double dashY;
        double mirrorY;
        double mirrorZ;
    }

    static final class GT extends CarSpecs.Spec {
        final double[] doorAll =
                new double[] {
                    0.62, 0.36, 0.62, 0.95, 0.5, 0.955, -0.22, 1.405, -0.95, 1.385, -0.95, 0.36
                };
        final double[] sideWin =
                new double[] {0.5, 0.955, -0.22, 1.405, -0.95, 1.385, -1.5, 1.04, -1.05, 0.975};
        final double[] door = new double[] {0.62, 0.36, 0.62, 0.95, -0.95, 0.99, -0.95, 0.36};
        final double[] bonnet =
                new double[] {0.78, 0.6, 0.8, 2.3, 0.5, 2.5, -0.5, 2.5, -0.8, 2.3, -0.78, 0.6};
        final double[] boot = new double[] {0.6, -1.98, 0.62, -2.52, -0.62, -2.52, -0.6, -1.98};

        @Override
        int door(double d, double e, double f, int i) {
            if (i <= 4 || i >= 11 && i <= 14) {
                return CarModel.sdPoly(this.doorAll, d, f) < 0.0 ? (e < 0.0 ? -1 : 1) : 0;
            } else {
                return 0;
            }
        }

        GT() {
            this.hinge = new double[] {1.06, 0.6, 0.62};
            this.hingeAxis = new double[] {0.0, -1.0, 0.0};
            this.doorMax = 1.05;
            this.zRear = -2.65;
            this.zFront = 2.65;
            this.axleF = 1.68;
            this.axleR = -1.55;
            this.trackF = 0.96;
            this.trackR = 0.98;
            this.wheelR[0] = 0.4;
            this.wheelR[1] = 0.41;
            this.tireW[0] = 0.29;
            this.tireW[1] = 0.33;
            this.rimR[0] = 0.29;
            this.rimR[1] = 0.3;
            this.archF = CarSpecs.arch(0.46, 1.0);
            this.archR = CarSpecs.arch(0.47, 1.0);
            this.seatX = -0.4;
            this.seatZ = -0.12;
            this.seatH = 0.23;
            this.recline = 0.52;
            this.wheelX = -0.4;
            this.wheelY = 0.8;
            this.wheelZ = 0.06;
            this.wheelPitch = 0.4;
            this.ky[6] =
                    new double[] {
                        -2.65, 0.97, -2.5, 1.045, -2.25, 1.065, -1.6, 1.22, -0.95, 1.4, -0.55,
                        1.465, -0.25, 1.455, 0.52, 0.985, 1.2, 0.93, 1.7, 0.885, 2.25, 0.79, 2.5,
                        0.69, 2.6, 0.61, 2.65, 0.55
                    };
            this.kx[6] = new double[] {0.0, 0.0};
            this.dyTop =
                    new double[] {
                        -2.65, 0.02, -2.2, 0.04, -1.0, 0.07, -0.3, 0.07, 0.52, 0.03, 1.2, 0.035,
                        2.65, 0.02
                    };
            this.kx[5] =
                    new double[] {
                        -2.65, 0.52, -2.45, 0.64, -2.2, 0.7, -1.4, 0.64, -0.6, 0.62, -0.25, 0.63,
                        0.52, 0.8, 1.0, 0.7, 2.2, 0.6, 2.5, 0.5, 2.65, 0.36
                    };
            this.kx[4] =
                    new double[] {
                        -2.65, 0.84, -2.45, 0.98, -2.2, 1.04, -1.55, 1.06, -0.9, 0.96, 0.0, 0.93,
                        0.52, 0.93, 1.0, 0.95, 1.68, 0.98, 2.3, 0.9, 2.5, 0.8, 2.65, 0.62
                    };
            this.ky[4] =
                    new double[] {
                        -2.65, 0.93, -2.4, 1.02, -1.55, 1.04, -1.0, 1.0, -0.3, 0.97, 0.52, 0.95,
                        1.2, 0.92, 1.68, 0.91, 2.3, 0.79, 2.5, 0.69, 2.65, 0.56
                    };
            this.kx[3] =
                    new double[] {
                        -2.65, 0.9, -2.45, 1.05, -2.3, 1.1, -1.55, 1.135, -0.9, 1.08, 0.0, 1.05,
                        0.8, 1.06, 1.68, 1.1, 2.3, 1.03, 2.5, 0.94, 2.65, 0.78
                    };
            this.ky[3] =
                    new double[] {
                        -2.65, 0.84, -2.3, 0.95, -1.55, 0.98, -0.9, 0.92, 0.0, 0.88, 1.0, 0.86,
                        1.68, 0.88, 2.3, 0.75, 2.5, 0.66, 2.65, 0.53
                    };
            this.kx[2] =
                    new double[] {
                        -2.65, 0.94, -2.45, 1.08, -2.3, 1.12, -1.55, 1.155, -0.9, 1.1, 0.0, 1.075,
                        0.8, 1.08, 1.68, 1.12, 2.3, 1.05, 2.5, 0.97, 2.65, 0.82
                    };
            this.ky[2] =
                    new double[] {
                        -2.65, 0.55, -1.55, 0.6, 0.0, 0.58, 1.68, 0.58, 2.4, 0.52, 2.65, 0.42
                    };
            this.kx[1] = CarSpecs.shift(this.kx[2], -0.04);
            this.ky[1] = new double[] {-2.65, 0.33, -2.2, 0.28, 0.0, 0.29, 2.3, 0.27, 2.65, 0.26};
            this.kx[0] = CarSpecs.shift(this.kx[2], -0.09);
            this.ky[0] = new double[] {-2.65, 0.26, -2.25, 0.17, 2.3, 0.16, 2.65, 0.18};
            this.kr[0] = new double[] {0.0, 0.0};
            this.kr[1] = new double[] {0.0, 0.04};
            this.kr[2] = new double[] {-2.65, 0.12, 0.0, 0.1, 2.65, 0.12};
            this.kr[3] = new double[] {0.0, 0.07};
            this.kr[4] = new double[] {0.0, 0.07};
            this.kr[5] =
                    new double[] {
                        -2.65, 0.1, -1.0, 0.09, 0.0, 0.09, 0.52, 0.08, 1.2, 0.08, 2.65, 0.1
                    };
            this.kr[6] = new double[] {0.0, 0.0};
        }

        @Override
        double[] displace(double d, double e, double f, int i) {
            if (CarSpecs.isSide(i) && d < 1.2 && d > 0.88) {
                double g =
                        CarModel.sdPoly(
                                new double[] {1.16, 0.5, 0.92, 0.48, 0.92, 0.78, 1.1, 0.8}, d, f);
                double h = CarModel.smooth(0.006, -0.006, g);
                if (h > 0.0) {
                    return new double[] {-Math.signum(e) * 0.03 * h, 0.0};
                }
            }

            return null;
        }

        @Override
        double glassDist(double d, double e, double f, int i) {
            if (i == 4) {
                return !(d > 0.55) && !(d < -1.55) ? -CarModel.sdPoly(this.sideWin, d, f) : -1.0;
            }

            if (i == 5 || i == 30) {
                double g = CarModel.curve(this.kx[5], d);
                if (d > -0.3 && d < 0.56) {
                    return CarSpecs.inRoundRect(d, e, 0.13, 0.38, g - 0.08, 0.07);
                }

                if (d < -0.95 && d > -2.05) {
                    return CarSpecs.inRoundRect(d, e, -1.5, 0.5, g - 0.1, 0.08);
                }
            }

            return -1.0;
        }

        @Override
        double panelDist(double d, double e, double f, int i) {
            double g = 1.0;
            if (i <= 3 || i >= 11 && i <= 14) {
                g = CarSpecs.nearer(g, CarModel.sdPoly(this.door, d, f));
            }

            if ((i == 5 || i == 30 || i == 15 || i == 4) && d > 0.56) {
                g = CarSpecs.nearer(g, CarModel.sdPoly(this.bonnet, e, d));
            }

            if ((i == 5 || i == 30 || i == 15 || i == 4) && d < -1.95) {
                g = CarSpecs.nearer(g, CarModel.sdPoly(this.boot, e, d));
            }

            return g;
        }

        @Override
        void parts(CarModel carModel) {
            GTParts.build(carModel, this);
        }

        @Override
        CarSpecs.Cabin cabin() {
            CarSpecs.Cabin cabin = new CarSpecs.Cabin();
            cabin.floorY = 0.18;
            cabin.rearZ = -0.92;
            cabin.footZ = 0.85;
            cabin.halfW = 0.86;
            cabin.bulkTop = 1.02;
            cabin.doorZ0 = -0.92;
            cabin.doorZ1 = 0.6;
            cabin.beltY = 0.94;
            cabin.dashZ = 0.28;
            cabin.dashY = 0.9;
            cabin.mirrorY = 1.36;
            cabin.mirrorZ = -0.12;
            return cabin;
        }
    }

    static final class Muscle extends CarSpecs.Spec {
        final double[] doorAll =
                new double[] {
                    0.5, 0.38, 0.5, 1.02, 0.38, 1.035, -0.1, 1.475, -1.02, 1.465, -1.02, 0.38
                };
        final double[] sideWin =
                new double[] {0.38, 1.035, -0.1, 1.475, -1.02, 1.465, -1.4, 1.1, -1.38, 1.04};
        final double[] door = new double[] {0.5, 0.38, 0.5, 1.02, -1.02, 1.02, -1.02, 0.38};
        final double[] boot = new double[] {0.84, -1.86, 0.86, -2.7, -0.86, -2.7, -0.84, -1.86};
        final double[] bonnet = new double[] {0.84, 0.48, 0.86, 2.66, -0.86, 2.66, -0.84, 0.48};

        @Override
        int door(double d, double e, double f, int i) {
            if (i <= 4 || i >= 11 && i <= 14) {
                return CarModel.sdPoly(this.doorAll, d, f) < 0.0 ? (e < 0.0 ? -1 : 1) : 0;
            } else {
                return 0;
            }
        }

        Muscle() {
            this.hinge = new double[] {1.08, 0.7, 0.5};
            this.hingeAxis = new double[] {0.0, -1.0, 0.0};
            this.doorMax = 1.05;
            this.zRear = -2.8;
            this.zFront = 2.75;
            this.axleF = 1.65;
            this.axleR = -1.65;
            this.trackF = 0.96;
            this.trackR = 0.97;
            this.wheelR[0] = 0.42;
            this.wheelR[1] = 0.42;
            this.tireW[0] = 0.31;
            this.tireW[1] = 0.34;
            this.rimR[0] = 0.3;
            this.rimR[1] = 0.3;
            this.archF = CarSpecs.arch(0.48, 0.75);
            this.archR = CarSpecs.arch(0.48, 0.75);
            this.seatX = -0.4;
            this.seatZ = -0.12;
            this.seatH = 0.27;
            this.recline = 0.42;
            this.wheelX = -0.4;
            this.wheelY = 0.86;
            this.wheelZ = 0.12;
            this.wheelPitch = 0.38;
            this.ky[6] =
                    new double[] {
                        -2.8, 1.06, -2.7, 1.11, -1.9, 1.12, -1.75, 1.15, -1.3, 1.4, -1.02, 1.495,
                        -0.12, 1.505, 0.4, 1.06, 0.8, 1.07, 1.8, 1.08, 2.55, 1.02, 2.75, 0.96
                    };
            this.kx[6] = new double[] {0.0, 0.0};
            this.dyTop =
                    new double[] {
                        -2.8, 0.02, -1.9, 0.02, -1.0, 0.04, 0.4, 0.03, 0.8, 0.05, 2.0, 0.05, 2.75,
                        0.02
                    };
            this.kx[5] =
                    new double[] {
                        -2.8, 0.84, -1.9, 0.86, -1.6, 0.74, -1.0, 0.7, -0.1, 0.71, 0.4, 0.88, 0.8,
                        0.86, 2.4, 0.85, 2.75, 0.84
                    };
            this.kx[4] =
                    new double[] {
                        -2.8, 0.98, -1.9, 1.0, -1.0, 0.96, 0.4, 0.96, 1.6, 0.99, 2.75, 0.98
                    };
            this.ky[4] =
                    new double[] {
                        -2.8, 1.06, -1.9, 1.07, -1.0, 1.04, 0.4, 1.035, 1.6, 1.04, 2.75, 1.0
                    };
            this.kx[3] =
                    new double[] {
                        -2.8, 1.04, -1.65, 1.075, -1.0, 1.06, 0.4, 1.055, 1.65, 1.075, 2.75, 1.04
                    };
            this.ky[3] =
                    new double[] {
                        -2.8, 0.98, -1.65, 1.0, -1.0, 0.98, 0.4, 0.97, 1.65, 0.99, 2.75, 0.94
                    };
            this.kx[2] =
                    new double[] {
                        -2.8, 1.06, -1.65, 1.09, -1.0, 1.075, 0.4, 1.07, 1.65, 1.09, 2.75, 1.06
                    };
            this.ky[2] = new double[] {-2.8, 0.66, -1.65, 0.7, 0.0, 0.68, 1.65, 0.7, 2.75, 0.62};
            this.kx[1] = CarSpecs.shift(this.kx[2], -0.03);
            this.ky[1] = new double[] {-2.8, 0.36, -2.3, 0.3, 0.0, 0.3, 2.3, 0.3, 2.75, 0.34};
            this.kx[0] = CarSpecs.shift(this.kx[2], -0.08);
            this.ky[0] = new double[] {-2.8, 0.3, -2.35, 0.19, 2.35, 0.19, 2.75, 0.24};
            this.kr[0] = new double[] {0.0, 0.0};
            this.kr[1] = new double[] {0.0, 0.03};
            this.kr[2] = new double[] {0.0, 0.05};
            this.kr[3] = new double[] {0.0, 0.03};
            this.kr[4] = new double[] {0.0, 0.04};
            this.kr[5] =
                    new double[] {
                        -2.8, 0.04, -1.9, 0.04, -1.6, 0.07, 0.4, 0.07, 0.8, 0.04, 2.75, 0.04
                    };
            this.kr[6] = new double[] {0.0, 0.0};
        }

        @Override
        double[] displace(double d, double e, double h, int i) {
            if ((i == 5 || i == 30) && d > 0.75 && d < 2.45) {
                double f = Math.abs(e);
                double g =
                        CarModel.smooth(0.4, 0.34, f)
                                * CarModel.smooth(0.75, 0.95, d)
                                * CarModel.smooth(2.45, 2.25, d);
                if (g > 0.0) {
                    return new double[] {0.0, 0.045 * g};
                }
            }

            return null;
        }

        @Override
        double glassDist(double d, double e, double f, int i) {
            if (i == 4) {
                return !(d > 0.42) && !(d < -1.45) ? -CarModel.sdPoly(this.sideWin, d, f) : -1.0;
            }

            if (i == 5 || i == 30) {
                double g = CarModel.curve(this.kx[5], d);
                if (d > -0.16 && d < 0.42) {
                    return CarSpecs.inRoundRect(d, e, 0.13, 0.25, g - 0.07, 0.05);
                }

                if (d < -1.04 && d > -1.8) {
                    return CarSpecs.inRoundRect(d, e, -1.42, 0.33, g - 0.08, 0.05);
                }
            }

            return -1.0;
        }

        @Override
        double panelDist(double d, double e, double f, int i) {
            double g = 1.0;
            if (i <= 3 || i >= 11 && i <= 14) {
                g = CarSpecs.nearer(g, CarModel.sdPoly(this.door, d, f));
            }

            if ((i == 5 || i == 30 || i == 15 || i == 4) && d < -1.82) {
                g = CarSpecs.nearer(g, CarModel.sdPoly(this.boot, e, d));
            }

            if ((i == 5 || i == 30 || i == 15 || i == 4) && d > 0.44) {
                g = CarSpecs.nearer(g, CarModel.sdPoly(this.bonnet, e, d));
            }

            return g;
        }

        @Override
        void parts(CarModel carModel) {
            MuscleParts.build(carModel, this);
        }

        @Override
        CarSpecs.Cabin cabin() {
            CarSpecs.Cabin cabin = new CarSpecs.Cabin();
            cabin.floorY = 0.2;
            cabin.rearZ = -0.95;
            cabin.footZ = 0.9;
            cabin.halfW = 0.9;
            cabin.bulkTop = 1.06;
            cabin.doorZ0 = -1.0;
            cabin.doorZ1 = 0.48;
            cabin.beltY = 1.02;
            cabin.dashZ = 0.34;
            cabin.dashY = 0.98;
            cabin.mirrorY = 1.42;
            cabin.mirrorZ = 0.1;
            return cabin;
        }
    }

    abstract static class Spec {
        int style;
        double zRear;
        double zFront;
        int rows = 520;
        final double[][] kx = new double[7][];
        final double[][] ky = new double[7][];
        final double[][] kr = new double[7][];
        double lip = 0.08;
        double[] dyTop = new double[] {0.0, 0.03};
        double axleF;
        double axleR;
        double trackF;
        double trackR;
        final double[] wheelR = new double[2];
        final double[] tireW = new double[2];
        final double[] rimR = new double[2];
        double[] archF;
        double[] archR;
        double seatX;
        double seatZ;
        double seatH;
        double recline;
        double wheelX;
        double wheelY;
        double wheelZ;
        double wheelPitch;
        double[] hinge = new double[] {1.0, 0.6, 0.9};
        double[] hingeAxis = new double[] {0.0, 1.0, 0.0};
        double doorMax = 1.1;

        double archTop(double d) {
            double e = -1.0E9;
            e = Math.max(e, arch(this.archF, d - this.axleF, this.wheelR[0]));
            return Math.max(e, arch(this.archR, d - this.axleR, this.wheelR[1]));
        }

        private static double arch(double[] d, double e, double f) {
            int i = d.length / 2;
            if (!(e <= d[0]) && !(e >= d[(i - 1) * 2])) {
                for (int j = 0; j < i - 1; j++) {
                    double g = d[j * 2];
                    double h = d[j * 2 + 2];
                    if (e >= g && e <= h) {
                        double k = (e - g) / (h - g);
                        return f + CarModel.lerp(d[j * 2 + 1], d[j * 2 + 3], k);
                    }
                }

                return -1.0E9;
            } else {
                return -1.0E9;
            }
        }

        double[] displace(double d, double e, double f, int i) {
            return null;
        }

        abstract double glassDist(double d, double e, double f, int i);

        abstract double panelDist(double d, double e, double f, int i);

        int door(double d, double e, double f, int i) {
            return 0;
        }

        double[] hoodSeat() {
            double d = this.zFront - 0.15;
            return new double[] {0.18, CarModel.curve(this.ky[6], d) + 0.02, d};
        }

        CarSpecs.Cabin cabin() {
            return null;
        }

        abstract void parts(CarModel carModel);
    }

    static final class V12 extends CarSpecs.Spec {
        final double[] sideWin = new double[] {0.84, 0.905, 0.04, 1.282, -0.56, 1.262, -0.3, 0.928};
        final double[] door = new double[] {0.95, 0.34, 0.95, 0.9, -0.24, 0.93, -0.4, 0.34};
        final double[] frunk =
                new double[] {
                    0.62, 0.98, 0.66, 2.42, 0.38, 2.6, -0.38, 2.6, -0.66, 2.42, -0.62, 0.98
                };
        final double[] intake = new double[] {-0.3, 0.97, -0.66, 0.44, -1.03, 0.44, -1.03, 0.97};
        final double[] doorAll =
                new double[] {
                    0.95, 0.34, 0.95, 0.9, 0.84, 0.905, 0.04, 1.282, -0.56, 1.262, -0.3, 0.928,
                    -0.24, 0.93, -0.4, 0.34
                };
        final double[] crease = new double[] {1.02, 0.67, 0.25, 0.625, -0.32, 0.645};
        final double[] ridge = new double[] {0.34, 2.45, 0.24, 0.95};

        static CarSpecs.Spec make() {
            return new CarSpecs.V12();
        }

        @Override
        int door(double d, double e, double f, int i) {
            if (i <= 4 || i >= 11 && i <= 14) {
                return CarModel.sdPoly(this.doorAll, d, f) < 0.0 ? (e < 0.0 ? -1 : 1) : 0;
            } else {
                return 0;
            }
        }

        V12() {
            this.hinge = new double[] {1.02, 0.62, 0.93};
            this.hingeAxis = new double[] {1.0, 0.0, 0.0};
            this.doorMax = 1.15;
            this.zRear = -2.73;
            this.zFront = 2.77;
            this.axleF = 1.5;
            this.axleR = -1.6;
            this.trackF = 1.0;
            this.trackR = 1.03;
            this.wheelR[0] = 0.405;
            this.wheelR[1] = 0.425;
            this.tireW[0] = 0.3;
            this.tireW[1] = 0.38;
            this.rimR[0] = 0.3;
            this.rimR[1] = 0.31;
            this.archF =
                    new double[] {
                        -0.55, -0.3, -0.52, -0.02, -0.46, 0.25, -0.27, 0.46, 0.27, 0.47, 0.47, 0.27,
                        0.53, -0.02, 0.56, -0.3
                    };
            this.archR =
                    new double[] {
                        -0.56, -0.3, -0.53, -0.02, -0.47, 0.26, -0.28, 0.46, 0.26, 0.47, 0.46, 0.27,
                        0.52, -0.02, 0.55, -0.3
                    };
            this.seatX = -0.42;
            this.seatZ = 0.3;
            this.seatH = 0.19;
            this.recline = 0.58;
            this.wheelX = -0.42;
            this.wheelY = 0.76;
            this.wheelZ = 0.4;
            this.wheelPitch = 0.45;
            double[] d =
                    new double[] {
                        -2.73, 0.93, -2.55, 0.99, -2.2, 1.03, -1.6, 1.075, -1.05, 1.14, -0.66, 1.3,
                        -0.4, 1.375, 0.0, 1.365, 0.85, 0.895, 1.5, 0.775, 2.3, 0.6, 2.62, 0.47,
                        2.77, 0.4
                    };
            this.ky[6] = d;
            this.kx[6] = new double[] {0.0, 0.0};
            this.dyTop =
                    new double[] {
                        -2.73, 0.01, -1.0, 0.03, -0.3, 0.05, 0.0, 0.05, 0.85, 0.02, 1.2, 0.0, 2.77,
                        0.0
                    };
            this.kx[5] =
                    new double[] {
                        -2.73, 0.55, -1.6, 0.6, -0.62, 0.6, -0.3, 0.6, 0.0, 0.62, 0.85, 0.8, 1.2,
                        0.68, 2.0, 0.58, 2.77, 0.4
                    };
            this.kx[4] =
                    new double[] {
                        -2.73, 0.92, -1.6, 1.02, -0.9, 0.98, -0.3, 0.88, 0.5, 0.86, 0.85, 0.86, 1.5,
                        0.92, 2.2, 0.86, 2.77, 0.62
                    };
            this.ky[4] =
                    new double[] {
                        -2.73, 0.92, -2.4, 1.0, -1.6, 1.06, -1.0, 1.04, -0.55, 0.98, 0.0, 0.92,
                        0.85, 0.91, 1.5, 0.945, 2.2, 0.76, 2.6, 0.53, 2.77, 0.42
                    };
            this.kx[3] =
                    new double[] {
                        -2.73, 1.02, -2.4, 1.14, -1.6, 1.2, -1.0, 1.15, -0.3, 1.07, 0.5, 1.06, 1.0,
                        1.1, 1.5, 1.14, 2.2, 1.06, 2.6, 0.92, 2.77, 0.78
                    };
            this.ky[3] =
                    new double[] {
                        -2.73, 0.86, -2.4, 0.95, -1.6, 1.0, -1.0, 0.95, -0.4, 0.84, 0.3, 0.81, 1.0,
                        0.87, 1.5, 0.925, 2.2, 0.73, 2.6, 0.52, 2.77, 0.41
                    };
            this.kx[2] =
                    new double[] {
                        -2.73, 1.08, -2.4, 1.2, -1.6, 1.245, -1.0, 1.19, -0.3, 1.1, 0.5, 1.09, 1.0,
                        1.13, 1.5, 1.17, 2.2, 1.1, 2.6, 0.96, 2.77, 0.82
                    };
            this.ky[2] =
                    new double[] {
                        -2.73, 0.55, -1.6, 0.56, 0.0, 0.52, 1.5, 0.52, 2.4, 0.45, 2.77, 0.34
                    };
            this.kx[1] = CarSpecs.shift(this.kx[2], -0.05);
            this.ky[1] = new double[] {-2.73, 0.33, -2.3, 0.29, 0.0, 0.28, 2.4, 0.25, 2.77, 0.24};
            this.kx[0] = CarSpecs.shift(this.kx[2], -0.1);
            this.ky[0] = new double[] {-2.73, 0.27, -2.35, 0.16, 2.4, 0.14, 2.77, 0.16};
            this.kr[0] = new double[] {0.0, 0.0};
            this.kr[1] = new double[] {0.0, 0.02};
            this.kr[2] = new double[] {0.0, 0.035};
            this.kr[3] = new double[] {0.0, 0.025};
            this.kr[4] = new double[] {-2.73, 0.05, 0.0, 0.04, 2.77, 0.04};
            this.kr[5] =
                    new double[] {
                        -2.73, 0.05, -0.6, 0.06, 0.0, 0.07, 0.85, 0.06, 1.3, 0.04, 2.77, 0.04
                    };
            this.kr[6] = new double[] {0.0, 0.0};
        }

        @Override
        double[] displace(double d, double e, double f, int i) {
            double g = 0.0;
            double h = 0.0;
            if (CarSpecs.isSide(i)) {
                if (d < -0.25 && d > -1.1) {
                    double j = CarModel.smooth(0.012, -0.012, CarModel.sdPoly(this.intake, d, f));
                    g -=
                            Math.signum(e)
                                    * CarModel.lerp(0.035, 0.15, CarModel.smooth(-0.4, -1.0, d))
                                    * j;
                }

                if (d < 1.04 && d > -0.36 && f > 0.28) {
                    double l =
                            CarModel.curve(new double[] {-0.32, 0.645, 0.25, 0.625, 1.02, 0.67}, d);
                    double k =
                            CarModel.smooth(l + 0.004, l - 0.006, f)
                                    * CarModel.smooth(0.28, 0.36, f)
                                    * CarModel.smooth(-0.36, -0.3, d)
                                    * CarModel.smooth(1.04, 0.96, d);
                    g -= Math.signum(e) * 0.022 * k;
                }
            }

            if ((i == 5 || i == 30 || i == 15) && d > 0.9 && d < 2.6) {
                double m = CarModel.dPolyline(this.ridge, Math.abs(e), d);
                h +=
                        0.011
                                * Math.max(0.0, 1.0 - m / 0.07)
                                * CarModel.smooth(0.9, 1.1, d)
                                * CarModel.smooth(2.6, 2.4, d);
            }

            return g == 0.0 && h == 0.0 ? null : new double[] {g, h};
        }

        @Override
        double glassDist(double d, double e, double f, int i) {
            if (i == 4) {
                return !(d > 0.9) && !(d < -0.62) ? -CarModel.sdPoly(this.sideWin, d, f) : -1.0;
            }

            if (i == 5 || i == 30) {
                double g = Math.abs(e);
                double h = CarModel.curve(this.kx[5], d);
                if (d > -0.02 && d < 0.9) {
                    double n = Math.abs(d - 0.435) - 0.39;
                    double o = g - (h - 0.075);
                    double p = 0.05;
                    double q =
                            Math.hypot(Math.max(n + p, 0.0), Math.max(o + p, 0.0))
                                    + Math.min(Math.max(n + p, o + p), 0.0)
                                    - p;
                    return -q;
                }

                if (d < -0.42 && d > -0.72) {
                    double j = Math.abs(d + 0.57) - 0.12;
                    double k = g - (h - 0.1);
                    double l = 0.035;
                    double m =
                            Math.hypot(Math.max(j + l, 0.0), Math.max(k + l, 0.0))
                                    + Math.min(Math.max(j + l, k + l), 0.0)
                                    - l;
                    return -m;
                }
            }

            return -1.0;
        }

        @Override
        double panelDist(double d, double e, double f, int i) {
            double g = 1.0;
            if (i <= 3 || i >= 11 && i <= 14) {
                g = CarSpecs.nearer(g, CarModel.sdPoly(this.door, d, f));
            }

            if ((i == 5 || i == 30 || i == 15 || i == 4) && d > 0.9) {
                g = CarSpecs.nearer(g, CarModel.sdPoly(this.frunk, e, d));
            }

            return g;
        }

        @Override
        void parts(CarModel carModel) {
            V12Parts.build(carModel, this);
        }

        @Override
        CarSpecs.Cabin cabin() {
            CarSpecs.Cabin cabin = new CarSpecs.Cabin();
            cabin.floorY = 0.17;
            cabin.rearZ = -0.68;
            cabin.footZ = 1.15;
            cabin.halfW = 0.79;
            cabin.bulkTop = 1.12;
            cabin.doorZ0 = -0.4;
            cabin.doorZ1 = 0.92;
            cabin.beltY = 0.88;
            cabin.dashZ = 0.62;
            cabin.dashY = 0.87;
            cabin.mirrorY = 1.24;
            cabin.mirrorZ = 0.14;
            return cabin;
        }
    }
}
