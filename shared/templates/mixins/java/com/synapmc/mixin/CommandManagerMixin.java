package com.synapmc.mixin;

import com.synapmc.ScriptApiAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

@Pseudo
@Mixin(targets = {"@CORE_PACKAGE@.client.api.classes.CommandManager", "@CORE_PACKAGE@.client.api.classes.inventory.CommandManager"}, remap = false)
public abstract class CommandManagerMixin {
    @Unique public boolean isValidCommand(String command) { return ScriptApiAccess.isValidCommand(this, command); }
}
