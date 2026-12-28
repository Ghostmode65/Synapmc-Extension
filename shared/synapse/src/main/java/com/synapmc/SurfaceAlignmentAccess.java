package com.synapmc;

/** Keeps hitbox alignment and its centering dimensions separate from the script's bound offset. */
public interface SurfaceAlignmentAccess {
    SurfaceAlignment.Centered synapmc$getCenteredAlignment();
    void synapmc$setCenteredAlignment(SurfaceAlignment.Centered alignment);
    SurfaceAlignment.Anchor synapmc$getHitboxAnchor();
    void synapmc$setHitboxAnchor(SurfaceAlignment.Anchor anchor);
}
