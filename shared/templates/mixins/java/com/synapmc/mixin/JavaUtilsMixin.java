package com.synapmc.mixin;

import java.util.UUID;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

@Pseudo
@Mixin(targets = {"@CORE_PACKAGE@.client.api.library.impl.FJavaUtils", "@CORE_PACKAGE@.api.library.FJavaUtils"}, remap = false)
public abstract class JavaUtilsMixin {
    @Unique public String generateUUID() { return UUID.randomUUID().toString(); }
}
