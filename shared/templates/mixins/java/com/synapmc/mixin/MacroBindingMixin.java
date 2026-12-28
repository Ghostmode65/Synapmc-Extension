package com.synapmc.mixin;

import com.synapmc.MacroBindingFiles;
import java.io.File;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "@CORE_PACKAGE@.client.gui.containers.MacroContainer", remap = false)
public abstract class MacroBindingMixin {
    @Shadow @Final private @CORE_PACKAGE@.core.config.ScriptTrigger macro;
    @Shadow private @GUI_PACKAGE@.elements.Button fileBtn;
    @Unique private MacroBindingFiles.Row synapmc$fileState;

    @Unique private void synapmc$refreshFile(boolean reset) {
        // The native constructor calls init before mixin field initializers run.
        if (synapmc$fileState == null) synapmc$fileState = new MacroBindingFiles.Row();
        MacroBindingFiles.update(synapmc$fileState, fileBtn, macro.scriptFile, reset);
    }

    @Inject(method = {"init", "setFile"}, at = @At("TAIL"), remap = false)
    private void synapmc$fileChanged(CallbackInfo ci) { synapmc$refreshFile(true); }

    @Inject(method = "render", at = @At("HEAD"), remap = false)
    private void synapmc$checkFile(CallbackInfo ci) { synapmc$refreshFile(false); }

    @Redirect(method = {"lambda$init$4", "lambda$init$6"}, at = @At(value = "INVOKE",
            target = "L@CORE_INTERNAL@/client/gui/screens/MacroScreen;editFile(Ljava/io/File;)V"), remap = false)
    private void synapmc$editOrReplace(@CORE_PACKAGE@.client.gui.screens.MacroScreen screen, File file) {
        if (file.isFile()) screen.editFile(file.toPath().toAbsolutePath().normalize().toFile());
        else screen.setFile((@GUI_PACKAGE@.containers.MultiElementContainer) (Object) this);
    }
}
