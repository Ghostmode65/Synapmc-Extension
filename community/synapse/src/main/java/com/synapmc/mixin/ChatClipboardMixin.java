package com.synapmc.mixin;

import com.synapmc.MinecraftAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Compatibility with scripts using the clipboard method removed by Community. */
@Mixin(targets = "com.jsmacrosce.jsmacros.client.api.library.impl.FChat", remap = false)
public abstract class ChatClipboardMixin {
    @Unique public void copyToClipboard(String text) {
        MinecraftAccess.copyToClipboard(text);
    }
}
