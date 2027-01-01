package dev.clarity.audio.spatial;

public final class ReverbParams {
    public float density = 1.0F;
    public float diffusion = 1.0F;
    public float gain = 0.32F;
    public float gainHF = 0.89F;
    public float gainLF = 1.0F;
    public float decayTime = 1.49F;
    public float decayHFRatio = 0.83F;
    public float decayLFRatio = 1.0F;
    public float reflectionsGain = 0.05F;
    public float reflectionsDelay = 0.007F;
    public float lateGain = 1.26F;
    public float lateDelay = 0.011F;
    public float echoTime = 0.25F;
    public float echoDepth = 0.0F;
    public float modTime = 0.25F;
    public float modDepth = 0.0F;
    public float airAbsorptionGainHF = 0.994F;
    public float wet = 0.0F;

    public ReverbParams copy() {
        ReverbParams reverbParams1 = new ReverbParams();
        reverbParams1.set(this);
        return reverbParams1;
    }

    public void set(ReverbParams reverbParams1) {
        this.lerp(reverbParams1, 1.0F);
    }

    public void lerp(ReverbParams reverbParams1, float f) {
        this.density = this.density + (reverbParams1.density - this.density) * f;
        this.diffusion = this.diffusion + (reverbParams1.diffusion - this.diffusion) * f;
        this.gain = this.gain + (reverbParams1.gain - this.gain) * f;
        this.gainHF = this.gainHF + (reverbParams1.gainHF - this.gainHF) * f;
        this.gainLF = this.gainLF + (reverbParams1.gainLF - this.gainLF) * f;
        this.decayTime =
                (float)
                        Math.exp(
                                Math.log(this.decayTime)
                                        + (Math.log(reverbParams1.decayTime)
                                                        - Math.log(this.decayTime))
                                                * f);
        this.decayHFRatio =
                this.decayHFRatio + (reverbParams1.decayHFRatio - this.decayHFRatio) * f;
        this.decayLFRatio =
                this.decayLFRatio + (reverbParams1.decayLFRatio - this.decayLFRatio) * f;
        this.reflectionsGain =
                this.reflectionsGain + (reverbParams1.reflectionsGain - this.reflectionsGain) * f;
        this.reflectionsDelay =
                this.reflectionsDelay
                        + (reverbParams1.reflectionsDelay - this.reflectionsDelay) * f;
        this.lateGain = this.lateGain + (reverbParams1.lateGain - this.lateGain) * f;
        this.lateDelay = this.lateDelay + (reverbParams1.lateDelay - this.lateDelay) * f;
        this.echoTime = this.echoTime + (reverbParams1.echoTime - this.echoTime) * f;
        this.echoDepth = this.echoDepth + (reverbParams1.echoDepth - this.echoDepth) * f;
        this.modTime = this.modTime + (reverbParams1.modTime - this.modTime) * f;
        this.modDepth = this.modDepth + (reverbParams1.modDepth - this.modDepth) * f;
        this.airAbsorptionGainHF =
                this.airAbsorptionGainHF
                        + (reverbParams1.airAbsorptionGainHF - this.airAbsorptionGainHF) * f;
        this.wet = this.wet + (reverbParams1.wet - this.wet) * f;
    }

    public float diff(ReverbParams reverbParams1) {
        float f = 0.0F;
        f =
                Math.max(
                        f,
                        Math.abs(this.decayTime - reverbParams1.decayTime)
                                / Math.max(0.1F, reverbParams1.decayTime));
        f = Math.max(f, Math.abs(this.wet - reverbParams1.wet));
        f =
                Math.max(
                        f,
                        Math.abs(this.lateGain - reverbParams1.lateGain)
                                / Math.max(0.1F, reverbParams1.lateGain));
        f =
                Math.max(
                        f,
                        Math.abs(this.reflectionsGain - reverbParams1.reflectionsGain)
                                / Math.max(0.05F, reverbParams1.reflectionsGain));
        f = Math.max(f, Math.abs(this.gainHF - reverbParams1.gainHF));
        f = Math.max(f, Math.abs(this.decayHFRatio - reverbParams1.decayHFRatio));
        f = Math.max(f, Math.abs(this.echoDepth - reverbParams1.echoDepth));
        f = Math.max(f, Math.abs(this.reflectionsDelay - reverbParams1.reflectionsDelay) * 20.0F);
        f = Math.max(f, Math.abs(this.lateDelay - reverbParams1.lateDelay) * 40.0F);
        f = Math.max(f, Math.abs(this.density - reverbParams1.density));
        f = Math.max(f, Math.abs(this.diffusion - reverbParams1.diffusion));
        return Math.max(f, Math.abs(this.modDepth - reverbParams1.modDepth));
    }

    public ReverbParams clampAll() {
        this.density = c(this.density, 0.0F, 1.0F);
        this.diffusion = c(this.diffusion, 0.0F, 1.0F);
        this.gain = c(this.gain, 0.0F, 1.0F);
        this.gainHF = c(this.gainHF, 0.0F, 1.0F);
        this.gainLF = c(this.gainLF, 0.0F, 1.0F);
        this.decayTime = c(this.decayTime, 0.1F, 20.0F);
        this.decayHFRatio = c(this.decayHFRatio, 0.1F, 2.0F);
        this.decayLFRatio = c(this.decayLFRatio, 0.1F, 2.0F);
        this.reflectionsGain = c(this.reflectionsGain, 0.0F, 3.16F);
        this.reflectionsDelay = c(this.reflectionsDelay, 0.0F, 0.3F);
        this.lateGain = c(this.lateGain, 0.0F, 10.0F);
        this.lateDelay = c(this.lateDelay, 0.0F, 0.1F);
        this.echoTime = c(this.echoTime, 0.075F, 0.25F);
        this.echoDepth = c(this.echoDepth, 0.0F, 1.0F);
        this.modTime = c(this.modTime, 0.04F, 4.0F);
        this.modDepth = c(this.modDepth, 0.0F, 1.0F);
        this.airAbsorptionGainHF = c(this.airAbsorptionGainHF, 0.892F, 1.0F);
        this.wet = c(this.wet, 0.0F, 1.0F);
        return this;
    }

    private static float c(float f, float g, float h) {
        return Float.isNaN(f) ? g : (f < g ? g : (f > h ? h : f));
    }

    private static double sstep(double d, double e, double f) {
        double g = Math.max(0.0, Math.min(1.0, (f - d) / (e - d)));
        return g * g * (3.0 - 2.0 * g);
    }

    public static ReverbParams underwater() {
        ReverbParams reverbParams = new ReverbParams();
        reverbParams.density = 0.3645F;
        reverbParams.diffusion = 1.0F;
        reverbParams.gain = 0.3162F;
        reverbParams.gainHF = 0.01F;
        reverbParams.gainLF = 1.0F;
        reverbParams.decayTime = 1.49F;
        reverbParams.decayHFRatio = 0.1F;
        reverbParams.decayLFRatio = 1.0F;
        reverbParams.reflectionsGain = 0.5963F;
        reverbParams.reflectionsDelay = 0.007F;
        reverbParams.lateGain = 2.2F;
        reverbParams.lateDelay = 0.011F;
        reverbParams.echoTime = 0.25F;
        reverbParams.echoDepth = 0.0F;
        reverbParams.modTime = 1.18F;
        reverbParams.modDepth = 0.348F;
        reverbParams.airAbsorptionGainHF = 0.9943F;
        reverbParams.wet = 0.75F;
        return reverbParams;
    }

    public static ReverbParams dry() {
        ReverbParams reverbParams = new ReverbParams();
        reverbParams.decayTime = 0.3F;
        reverbParams.lateGain = 0.1F;
        reverbParams.reflectionsGain = 0.02F;
        reverbParams.wet = 0.0F;
        return reverbParams;
    }

    public static ReverbParams design(AcousticProbe.Stats stats, boolean bl) {
        ReverbParams reverbParams = new ReverbParams();
        double d = stats.enclosure;
        reverbParams.decayTime = (float) Math.min(6.0, Math.max(0.1, stats.t60));
        reverbParams.decayHFRatio =
                (float) Math.max(0.1, Math.min(1.3, stats.t60Hf / Math.max(0.05, stats.t60)));
        reverbParams.decayLFRatio = (float) (stats.share[5] > 0.5 ? 0.9 : 1.0);
        reverbParams.density = (float) Math.min(1.0, 0.12 + stats.volume / 800.0);
        reverbParams.diffusion = (float) (0.35 + 0.65 * d);
        reverbParams.gain = 0.316F;
        double e = Math.max(0.0, stats.alphaHf - stats.alphaMid);
        reverbParams.gainHF =
                (float)
                        Math.max(
                                0.05,
                                Math.min(
                                        1.0,
                                        Math.pow(1.0 - e, 4.0)
                                                * (1.0
                                                        - 0.6
                                                                * Math.min(
                                                                        1.0,
                                                                        stats.foliage
                                                                                + stats.share[
                                                                                        14]))));
        reverbParams.reflectionsDelay =
                (float) Math.max(0.001, Math.min(0.3, 2.0 * stats.nearDist / 343.0 - 0.002));
        reverbParams.reflectionsGain = (float) Math.max(0.02, Math.min(1.2, stats.early * 1.1));
        reverbParams.lateDelay = (float) Math.max(0.004, Math.min(0.1, stats.meanFreePath / 343.0));
        reverbParams.lateGain =
                (float)
                        Math.max(
                                0.05,
                                Math.min(
                                        2.5,
                                        0.75
                                                * Math.sqrt(
                                                        (Math.PI * 16)
                                                                / Math.max(1.0, stats.absorbMid))));
        reverbParams.airAbsorptionGainHF = 0.994F;
        double f = sstep(0.45, 0.95, d) * 0.9 + 0.1 * d;
        double g = Math.min(1.0, stats.foliage + stats.share[14]);
        f *= 1.0 - 0.45 * g;
        reverbParams.lateGain *= (float) (1.0 - 0.3 * g);
        double h = sstep(0.15, 0.5, stats.escaped);
        double i = bl ? Math.min(1.0, stats.farFrac * 6.0) * h : 0.0;
        if (i > 0.02) {
            double j = 2.0 * stats.farDist / 343.0;
            reverbParams.echoTime = (float) Math.max(0.075, Math.min(0.25, j));
            reverbParams.echoDepth = (float) Math.min(0.7, i * 0.9);
            float k = (float) Math.min(0.3, j);
            reverbParams.reflectionsDelay =
                    reverbParams.reflectionsDelay
                            + (k - reverbParams.reflectionsDelay) * (float) Math.min(1.0, i * 1.5);
            reverbParams.reflectionsGain =
                    Math.max(reverbParams.reflectionsGain, (float) (0.25 * i));
            reverbParams.lateDelay =
                    Math.max(reverbParams.lateDelay, (float) Math.min(0.1, j * 0.4 * i));
            reverbParams.decayTime = Math.max(reverbParams.decayTime, (float) (0.8 + 1.0 * i));
            reverbParams.lateGain = Math.max(reverbParams.lateGain, (float) (0.3 * i));
            reverbParams.diffusion = Math.min(reverbParams.diffusion, (float) (1.0 - 0.6 * i));
            f = Math.max(f, 0.45 * i);
        }

        reverbParams.wet = (float) f;
        return reverbParams.clampAll();
    }
}
