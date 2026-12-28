package com.synapmc.mixin;

import com.synapmc.MacroBindingFiles;
import java.io.File;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(targets = "@CORE_PACKAGE@.client.gui.screens.MacroScreen", remap = false)
public abstract class MacroFileChooserMixin {
    @ModifyArgs(method = "setFile", at = @At(value = "INVOKE",
            target = "L@CORE_INTERNAL@/client/gui/overlays/FileChooser;<init>(IIIIL@FONT_TYPE_INTERNAL@;Ljava/io/File;Ljava/io/File;L@GUI_INTERNAL@/overlays/IOverlayParent;Ljava/util/function/Consumer;Ljava/util/function/Consumer;)V"), remap = false)
    private void synapmc$validStartingFolder(Args args) {
        File selected = args.get(6);
        args.set(5, MacroBindingFiles.chooserDirectory(selected));
        args.set(6, MacroBindingFiles.chooserFile(selected));
    }
}
