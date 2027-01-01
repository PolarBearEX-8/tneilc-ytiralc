package dev.clarity.modules.visual.playermodel;

public interface RigModel {
    int TORSO = 0;
    int HEAD = 1;
    int ARM_R = 2;
    int ARM_L = 3;
    int LEG_R = 4;
    int LEG_L = 5;
    int PARTS = 6;
    RigModel KENNY =
            new RigModel() {
                @Override
                public Mesh mesh(int i) {
                    return Kenny.mesh(i);
                }

                @Override
                public Mesh face() {
                    return Kenny.face();
                }

                @Override
                public double[] anchor(int i) {
                    return Kenny.ANCHOR[i];
                }

                @Override
                public double faceMinZ() {
                    return 0.3;
                }

                @Override
                public void pose(
                        double d,
                        double e,
                        double f,
                        boolean bl,
                        double g,
                        double h,
                        double[][] i) {
                    Kenny.pose(d, e, f, bl, g, h, null, i);
                }

                @Override
                public double height() {
                    return 1.32;
                }
            };
    RigModel JENNY = Jenny.MODEL;

    Mesh mesh(int i);

    Mesh face();

    double[] anchor(int i);

    double faceMinZ();

    void pose(double d, double e, double f, boolean bl, double g, double h, double[][] i);

    double height();

    default double waveAngle() {
        return 1.95;
    }
}
