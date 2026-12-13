package com.synapmc;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;

/** Keeps the existing native method descriptors while accepting alignment aliases. */
public final class LayoutPatches implements Opcodes {
    private LayoutPatches() {}
    public static void apply(ClassNode type) {
        for (MethodNode method : type.methods) {
            if (!method.name.equals("alignHorizontally") && !method.name.equals("alignVertically")) continue;
            Type[] args = Type.getArgumentTypes(method.desc);
            if (args.length < 2 || args[args.length - 1].getSort() != Type.INT) continue;
            method.instructions.clear();
            method.tryCatchBlocks.clear();
            if (method.localVariables != null) method.localVariables.clear();
            method.instructions.add(new VarInsnNode(ALOAD, 0));
            method.instructions.add(args.length == 3 ? new VarInsnNode(ALOAD, 1) : new InsnNode(ACONST_NULL));
            method.instructions.add(new VarInsnNode(ALOAD, args.length == 3 ? 2 : 1));
            method.instructions.add(new VarInsnNode(ILOAD, args.length == 3 ? 3 : 2));
            method.instructions.add(new InsnNode(method.name.equals("alignHorizontally") ? ICONST_1 : ICONST_0));
            method.instructions.add(new MethodInsnNode(INVOKESTATIC, "com/synapmc/UiLayout", "align",
                "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/String;IZ)Ljava/lang/Object;", false));
            method.instructions.add(new TypeInsnNode(CHECKCAST, Type.getReturnType(method.desc).getInternalName()));
            method.instructions.add(new InsnNode(ARETURN));
            method.maxStack = 5;
        }
    }
}
