package com.synapmc;

/** Pitch limit carried from a surface builder to each surface it builds. */
public interface SurfacePitchClamp {
    double synapmc$getPitchClamp();
    void synapmc$setPitchClamp(double degrees);
}
