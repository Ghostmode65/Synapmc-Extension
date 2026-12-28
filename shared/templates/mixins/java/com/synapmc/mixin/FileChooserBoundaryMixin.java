package com.synapmc.mixin;

import com.synapmc.MacroBindingFiles;
import java.io.File;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(targets = "@CORE_PACKAGE@.client.gui.overlays.FileChooser", remap = false)
public abstract class FileChooserBoundaryMixin {
    @Shadow public File root;

    @ModifyVariable(method = "setDir", at = @At("HEAD"), argsOnly = true, remap = false)
    private File synapmc$boundMacroDirectory(File directory) {
        if (MacroBindingFiles.isMacroChooserRoot(root)) root = root.toPath().toAbsolutePath().normalize().toFile();
        return MacroBindingFiles.safeChooserDirectory(directory, root);
    }
}
