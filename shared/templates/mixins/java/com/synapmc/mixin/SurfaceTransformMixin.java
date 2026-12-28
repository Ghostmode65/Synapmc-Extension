package com.synapmc.mixin;

import com.synapmc.SurfacePitchClamp;
import com.synapmc.SurfaceBorder;
import com.synapmc.SurfaceBorderAccess;
import com.synapmc.SurfaceTransforms;
import com.synapmc.SurfaceEntityRotation;
import com.synapmc.SurfaceEntityRotationAccess;
import com.synapmc.SurfaceAlignment;
import com.synapmc.SurfaceAlignmentAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Older cores have a nested surface; surfaceBuilder uses the standalone class. */
@Pseudo
@Mixin(targets = "@CORE_PACKAGE@.client.api.classes.render.components3d.Surface", remap = false)
public abstract class SurfaceTransformMixin implements SurfacePitchClamp, SurfaceBorderAccess, SurfaceEntityRotationAccess, SurfaceAlignmentAccess {
    @Unique private SurfaceAlignment.Anchor synapmc$hitboxAnchor;
    @Override public SurfaceAlignment.Anchor synapmc$getHitboxAnchor() { return synapmc$hitboxAnchor; }
    @Override public void synapmc$setHitboxAnchor(SurfaceAlignment.Anchor anchor) { synapmc$hitboxAnchor = anchor; }
    @Unique private SurfaceAlignment.Centered synapmc$centeredAlignment;
    @Override public SurfaceAlignment.Centered synapmc$getCenteredAlignment() { return synapmc$centeredAlignment; }
    @Override public void synapmc$setCenteredAlignment(SurfaceAlignment.Centered alignment) { synapmc$centeredAlignment = alignment; }
    @Unique private SurfaceEntityRotation synapmc$entityRotation;
    @Override public SurfaceEntityRotation synapmc$getEntityRotation() { return synapmc$entityRotation; }
    @Override public void synapmc$setEntityRotation(SurfaceEntityRotation rotation) { synapmc$entityRotation = rotation; }
    @Unique private SurfaceBorder synapmc$border;
    @Override public SurfaceBorder synapmc$getBorder() { return synapmc$border; }
    @Override public void synapmc$setBorder(SurfaceBorder border) { synapmc$border = border; }
    @Unique private double synapmc$pitchClamp = 90;
    @Override public double synapmc$getPitchClamp() { return synapmc$pitchClamp; }
    @Override public void synapmc$setPitchClamp(double degrees) { synapmc$pitchClamp = degrees; }

    @Unique public Object setRotateToPlayer(boolean rotateToPlayer, double clampPitch) {
        return SurfaceTransforms.configureFacing(this, rotateToPlayer, clampPitch);
    }

    @Inject(method = "setRotateToPlayer(Z)L@CORE_INTERNAL@/client/api/classes/render/components3d/Surface;",
            at = @At("RETURN"), remap = false)
    private void synapmc$resetPitchClamp(boolean enabled, CallbackInfoReturnable<?> cir) {
        synapmc$pitchClamp = 90;
        if (enabled) synapmc$entityRotation = null;
    }
}
