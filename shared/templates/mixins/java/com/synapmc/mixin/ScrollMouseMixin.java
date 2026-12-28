package com.synapmc.mixin;

import com.synapmc.ScrollInput;
import com.synapmc.ScrollWidgetInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets="@MOUSE_CLASS@",priority=950,remap=false)
public abstract class ScrollMouseMixin {
    @Inject(method="@MOUSE_BUTTON_METHOD@",at=@At("HEAD"),cancellable=true,remap=false)
    private void synapmc$scrollButton(@MOUSE_BUTTON_PARAMETERS@,CallbackInfo ci) {
        if (ScrollInput.button(this,window,@MOUSE_BUTTON_VALUE@,action,"@CORE_PACKAGE@")) {
            if (action==1) ScrollWidgetInput.clearFocus();
            ci.cancel();
        } else if (ScrollWidgetInput.button(this,window,@MOUSE_BUTTON_VALUE@,action,@MOUSE_MODIFIERS_VALUE@)) ci.cancel();
    }
    @Inject(method="@SCROLL_METHOD@(JDD)V",at=@At("HEAD"),cancellable=true,remap=false)
    private void synapmc$scrollWheel(long window,double horizontal,double vertical,CallbackInfo ci) {
        if (ScrollInput.wheel(this,window,vertical,"@CORE_PACKAGE@")) ci.cancel();
    }
    @Inject(method="@CURSOR_METHOD@(JDD)V",at=@At("TAIL"),remap=false)
    private void synapmc$scrollDrag(long window,double x,double y,CallbackInfo ci) {
        ScrollInput.move(this,window);
        ScrollWidgetInput.move(this,window);
    }
}
