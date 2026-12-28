package com.synapmc.mixin;

import com.mojang.brigadier.tree.RootCommandNode;
import com.synapmc.CommandPacketFilter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(targets = "@COMMAND_PACKET_LISTENER@", remap = false)
public abstract class CommandPacketMixin {
    @ModifyArg(method = "@COMMAND_PACKET_METHOD@", at = @At(value = "INVOKE", target = "Lcom/mojang/brigadier/CommandDispatcher;<init>(Lcom/mojang/brigadier/tree/RootCommandNode;)V"), index = 0, require = 0, remap = false)
    private RootCommandNode<?> synapmc$filterServerCommands(RootCommandNode<?> root) {
        return CommandPacketFilter.filter(root, "@CORE_PACKAGE@");
    }
}
