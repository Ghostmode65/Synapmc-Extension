package com.synapmc;

/** Per-surface entity-facing state; each build owns an independent instance. */
public interface SurfaceEntityRotationAccess {
    SurfaceEntityRotation synapmc$getEntityRotation();
    void synapmc$setEntityRotation(SurfaceEntityRotation rotation);
}
