package com.synapmc.mixin;

import com.synapmc.SynapMcShared;
import com.synapmc.library.FEditor;
import net.fabricmc.loader.api.FabricLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import java.io.File;

@Mixin(targets = "@CORE_PACKAGE@.core.library.impl.FJsMacros", remap = false)
public abstract class JsMacrosMixin {
    @Unique public final String edition = SynapMcShared.core.getJsVersion();
    @Unique public final String version = FabricLoader.getInstance()
        .getModContainer(edition.equals("community") ? "jsmacrosce" : "jsmacros")
        .map(mod -> mod.getMetadata().getVersion().getFriendlyString()).orElse("unknown");
    @Unique public void openEditor(String file) { new FEditor().open(file); }
    @Unique public void openEditor(String file, int line) { new FEditor().open(file, line); }
    @Unique public void openEditor(File file) { new FEditor().open(file); }
    @Unique public void openEditor(File file, int line) { new FEditor().open(file, line); }
}
