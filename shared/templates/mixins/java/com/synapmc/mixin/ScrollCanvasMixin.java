package com.synapmc.mixin;

import com.synapmc.ScrollCanvasAccess;
import com.synapmc.ScrollingFrame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets={"@CORE_PACKAGE@.client.api.classes.Draw2D", "@CORE_PACKAGE@.client.api.classes.render.Draw2D"},remap=false)
public abstract class ScrollCanvasMixin implements ScrollCanvasAccess {
    @Unique private ScrollingFrame synapmc$scrollingFrame;
    public ScrollingFrame synapmc$getScrollingFrame() { return synapmc$scrollingFrame; }
    public void synapmc$setScrollingFrame(ScrollingFrame frame) { synapmc$scrollingFrame=frame; }
    @Inject(method="setZIndex(I)V",at=@At("HEAD"),require=0,remap=false)
    private void synapmc$frameZIndex(int value, CallbackInfo ci) {
        if (synapmc$scrollingFrame!=null) synapmc$scrollingFrame.setZIndex(value);
    }
    @Inject(method="getWidth",at=@At("HEAD"),cancellable=true,remap=false)
    private void synapmc$canvasWidth(CallbackInfoReturnable<Integer> cir) {
        if (synapmc$scrollingFrame!=null) cir.setReturnValue(synapmc$scrollingFrame.contentWidth());
    }
    @Inject(method="getHeight",at=@At("HEAD"),cancellable=true,remap=false)
    private void synapmc$canvasHeight(CallbackInfoReturnable<Integer> cir) {
        if (synapmc$scrollingFrame!=null) cir.setReturnValue(synapmc$scrollingFrame.getCanvasSize());
    }
}
