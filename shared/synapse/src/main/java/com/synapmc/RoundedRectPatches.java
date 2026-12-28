package com.synapmc;

import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** The hook retains each edition's native GUI and 3D renderer descriptors. */
public final class RoundedRectPatches implements Opcodes {
    private RoundedRectPatches() {}
    public static void apply(ClassNode type) {
        for (MethodNode method:type.methods) {
            if (!(method.name.equals("method_25394") || method.name.equals("extractRenderState") || method.name.equals("render3D"))) continue;
            Type[] args=Type.getArgumentTypes(method.desc);
            if (args.length<1 || args[0].getSort()!=Type.OBJECT || Type.getReturnType(method.desc)!=Type.VOID_TYPE) continue;
            InsnList hook=new InsnList();
            LabelNode original=new LabelNode();
            hook.add(new VarInsnNode(ALOAD,0));
            hook.add(new MethodInsnNode(INVOKEINTERFACE,"com/synapmc/RoundedRectAccess","synapmc$getCornerRadius","()D",true));
            hook.add(new InsnNode(DCONST_0)); hook.add(new InsnNode(DCMPL)); hook.add(new JumpInsnNode(IFLE,original));
            hook.add(new VarInsnNode(ALOAD,0)); hook.add(new LdcInsnNode(method.name));
            hook.add(new LdcInsnNode(args.length)); hook.add(new TypeInsnNode(ANEWARRAY,"java/lang/Object"));
            int slot=1;
            for (int i=0;i<args.length;i++) {
                hook.add(new InsnNode(DUP)); hook.add(new LdcInsnNode(i));
                hook.add(new VarInsnNode(args[i].getOpcode(ILOAD),slot));
                if (args[i].getSort()!=Type.OBJECT && args[i].getSort()!=Type.ARRAY) {
                    String boxed=switch(args[i].getSort()) { case Type.INT -> "Integer"; case Type.BOOLEAN -> "Boolean"; case Type.FLOAT -> "Float"; case Type.DOUBLE -> "Double"; default -> throw new IllegalStateException("Unexpected rectangle argument"); };
                    hook.add(new MethodInsnNode(INVOKESTATIC,"java/lang/"+boxed,"valueOf","("+args[i].getDescriptor()+")Ljava/lang/"+boxed+";",false));
                }
                hook.add(new InsnNode(AASTORE)); slot+=args[i].getSize();
            }
            hook.add(new MethodInsnNode(INVOKESTATIC,"com/synapmc/RoundedRects","render","(Ljava/lang/Object;Ljava/lang/String;[Ljava/lang/Object;)Z",false));
            hook.add(new InsnNode(POP)); hook.add(new InsnNode(RETURN)); hook.add(original);
            hook.add(new FrameNode(F_SAME,0,null,0,null));
            method.instructions.insert(hook); method.maxStack=Math.max(method.maxStack,9);
        }
    }
}
