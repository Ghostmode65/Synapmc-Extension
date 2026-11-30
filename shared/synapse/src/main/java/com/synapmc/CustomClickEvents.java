package com.synapmc;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Legacy custom events have null vanilla payloads, so vanilla ClickEvent.equals cannot compare them. */
public final class CustomClickEvents {
    private CustomClickEvents() {}

    public static boolean same(Object left, Object right) { return left == right; }

    public static void repairEquality(ClassNode type) {
        // Keep an upstream override when a newer core already fixes comparison.
        if (type.methods.stream().anyMatch(method -> method.name.equals("equals") && method.desc.equals("(Ljava/lang/Object;)Z"))) return;
        MethodNode equals = new MethodNode(Opcodes.ACC_PUBLIC, "equals", "(Ljava/lang/Object;)Z", null, null);
        equals.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        equals.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        equals.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "com/synapmc/CustomClickEvents", "same", "(Ljava/lang/Object;Ljava/lang/Object;)Z", false));
        equals.instructions.add(new InsnNode(Opcodes.IRETURN));
        equals.maxStack = 2;
        equals.maxLocals = 2;
        type.methods.add(equals);
    }
}
