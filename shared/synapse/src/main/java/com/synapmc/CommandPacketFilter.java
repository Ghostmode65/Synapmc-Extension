package com.synapmc;

import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.RootCommandNode;
import java.lang.reflect.Field;
import java.util.Map;

/** Removes server-supplied roots which belong to registered JsMacros commands. */
public final class CommandPacketFilter {
    private CommandPacketFilter() { }

    public static <S> RootCommandNode<S> filter(RootCommandNode<S> root, String corePackage) {
        try {
            Class<?> builder = Class.forName(corePackage.substring(0, corePackage.lastIndexOf(".jsmacros"))
                    + ".jsmacros.fabric.client.api.classes.CommandBuilderFabric");
            Field commands = builder.getDeclaredField("commands");
            commands.setAccessible(true);
            Object value = commands.get(null);
            if (!(value instanceof Map<?, ?>)) return root;
            for (Object name : ((Map<?, ?>) value).keySet()) {
                if (!(name instanceof String)) continue;
                for (String fieldName : new String[]{"children", "literals", "arguments"}) {
                    Field field = CommandNode.class.getDeclaredField(fieldName);
                    field.setAccessible(true);
                    ((Map<?, ?>) field.get(root)).remove(name);
                }
            }
            return root;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Could not filter server command tree", e);
        }
    }
}
