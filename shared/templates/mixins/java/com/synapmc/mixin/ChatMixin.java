package com.synapmc.mixin;

import com.synapmc.ChatMethods;
import com.synapmc.ScriptApiAccess;
import @CORE_PACKAGE@.client.api.@HELPER_PACKAGE@.TextHelper;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;


@Mixin(targets = "@CORE_PACKAGE@.client.api.library.impl.FChat", remap = false)
public abstract class ChatMixin {
    @Unique public TextHelper toText(String text) {
        return (TextHelper) ScriptApiAccess.call(this, new String[]{"createTextHelperFromString"}, text);
    }
    @Unique public TextHelper getActionbar() {
        Object text = ScriptApiAccess.actionbar();
        return text == null ? null : (TextHelper) ScriptApiAccess.wrapText(text, TextHelper.class);
    }
    @Inject(method = "say(Ljava/lang/String;Z)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void synapmc$canSay(String message, boolean await, CallbackInfo ci) {
        if (!ChatMethods.canSay(message)) ci.cancel();
    }

    @Inject(method = "sayInternal", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void synapmc$queuedSay(String message, CallbackInfo ci) {
        if (!ChatMethods.canSay(message)) ci.cancel();
    }
}
