package com.synapmc.mixin;

import com.synapmc.SurfaceAlignment;
import com.synapmc.SurfaceAlignmentAccess;
import com.synapmc.SurfaceBorder;
import com.synapmc.SurfacePitchClamp;
import com.synapmc.SurfaceTransforms;
import com.synapmc.SurfaceEntityRotation;
import com.synapmc.ScriptApiAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "@CORE_PACKAGE@.client.api.classes.render.components3d.Surface$Builder", remap = false)
public abstract class SurfaceBuilderMixin implements SurfacePitchClamp, SurfaceAlignmentAccess {
    @Unique private boolean synapmc$rotateWithEntity;
    @Unique private SurfaceAlignment.Anchor synapmc$hitboxAnchor;
    @Override public SurfaceAlignment.Anchor synapmc$getHitboxAnchor() { return synapmc$hitboxAnchor; }
    @Override public void synapmc$setHitboxAnchor(SurfaceAlignment.Anchor anchor) { synapmc$hitboxAnchor = anchor; }
    @Unique public Object rotateWithEntity(boolean enabled) {
        if (enabled) ScriptApiAccess.call(this, new String[]{"rotateToPlayer"}, false);
        synapmc$rotateWithEntity = enabled;
        return this;
    }
    @Unique private boolean synapmc$borderEnabled;
    @Unique private int synapmc$borderColor;
    @Unique private int synapmc$borderThickness = 1;
    @Unique public Object setBorder(boolean enabled, int color) {
        return setBorder(enabled,color,1);
    }
    @Unique public Object setBorder(boolean enabled, int color, int thickness) {
        SurfaceBorder.validateThickness(thickness);
        synapmc$borderEnabled = enabled;
        synapmc$borderColor = color;
        synapmc$borderThickness = thickness;
        return this;
    }
    @Unique private SurfaceAlignment.Centered synapmc$centeredAlignment;
    @Override public SurfaceAlignment.Centered synapmc$getCenteredAlignment() { return synapmc$centeredAlignment; }
    @Override public void synapmc$setCenteredAlignment(SurfaceAlignment.Centered alignment) { synapmc$centeredAlignment = alignment; }
    @Unique private double synapmc$pitchClamp = 90;
    @Override public double synapmc$getPitchClamp() { return synapmc$pitchClamp; }
    @Override public void synapmc$setPitchClamp(double degrees) { synapmc$pitchClamp = degrees; }

    @Unique public Object rotateToPlayer(boolean rotateToPlayer, double clampPitch) {
        return SurfaceTransforms.configureFacing(this, rotateToPlayer, clampPitch);
    }

    @Inject(method = "rotateToPlayer(Z)L@CORE_INTERNAL@/client/api/classes/render/components3d/Surface$Builder;",
            at = @At("RETURN"), remap = false)
    private void synapmc$resetPitchClamp(boolean enabled, CallbackInfoReturnable<?> cir) {
        synapmc$pitchClamp = 90;
        if (enabled) synapmc$rotateWithEntity = false;
    }

    @Inject(method = "build", at = @At("RETURN"), remap = false)
    private void synapmc$copyPitchClamp(CallbackInfoReturnable<?> cir) {
        ((SurfacePitchClamp) cir.getReturnValue()).synapmc$setPitchClamp(synapmc$pitchClamp);
        SurfaceBorder.install(cir.getReturnValue(), synapmc$borderEnabled, synapmc$borderColor, synapmc$borderThickness, "@CORE_PACKAGE@");
        SurfaceAlignment.install(cir.getReturnValue(), this);
        SurfaceEntityRotation.install(cir.getReturnValue(), synapmc$rotateWithEntity, synapmc$hitboxAnchor);
    }

    @Inject(method = "build", at = @At("HEAD"), remap = false)
    private void synapmc$prepareAlignment(CallbackInfoReturnable<?> cir) {
        SurfaceAlignment.prepare(this);
    }

    @Unique public Object alignToEntityHitbox(String side, boolean rotateToSide) {
        return SurfaceAlignment.align(this, side, rotateToSide);
    }
}
