package com.synapmc;

import java.util.List;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;

/** Preserves upstream RecipeHelper behavior for server helpers and delegates vanilla inspection. */
public final class VanillaRecipePatches implements Opcodes {
    private VanillaRecipePatches() {}
    private static final String ACCESS = "com/synapmc/VanillaRecipeAccess";
    private static final String ENTRY = "com/synapmc/VanillaRecipes$Entry";

    public static void apply(ClassNode helper) {
        String stack = helper.name.substring(0, helper.name.lastIndexOf('/') + 1) + "ItemStackHelper";
        for (String[] api : new String[][] {
            {"getId", "()Ljava/lang/String;"}, {"getGroup", "()Ljava/lang/String;"}, {"getType", "()Ljava/lang/String;"},
            {"getIngredients", "()Ljava/util/List;"}, {"getOutput", "()L" + stack + ";"}, {"toString", "()Ljava/lang/String;"}
        }) {
            MethodNode method = helper.methods.stream().filter(m -> m.name.equals(api[0]) && m.desc.equals(api[1])).findFirst().orElse(null);
            if (method == null) {
                method = new MethodNode(ACC_PUBLIC, api[0], api[1], null, null);
                // Methods absent from old cores remain unavailable on ordinary helpers.
                method.instructions.add(new TypeInsnNode(NEW, "java/lang/UnsupportedOperationException"));
                method.instructions.add(new InsnNode(DUP));
                method.instructions.add(new LdcInsnNode("This method requires a vanilla recipe helper on this JsMacros version"));
                method.instructions.add(new MethodInsnNode(INVOKESPECIAL, "java/lang/UnsupportedOperationException", "<init>", "(Ljava/lang/String;)V", false));
                method.instructions.add(new InsnNode(ATHROW));
                helper.methods.add(method);
            }
            InsnList head = new InsnList();
            LabelNode original = new LabelNode();
            loadEntry(head);
            head.add(new JumpInsnNode(IFNULL, original));
            loadEntry(head);
            String desc = api[0].equals("getOutput") ? "()Ljava/lang/Object;" : api[1];
            head.add(new MethodInsnNode(INVOKEVIRTUAL, ENTRY, api[0], desc, false));
            if (api[0].equals("getOutput")) head.add(new TypeInsnNode(CHECKCAST, stack));
            head.add(new InsnNode(ARETURN));
            head.add(original);
            method.instructions.insert(head);
            method.maxStack = Math.max(method.maxStack, 3);
            method.maxLocals = Math.max(method.maxLocals, 1);
        }
        for (String[] api : new String[][]{{"canCraft", "()Z"}, {"canCraft", "(I)Z"}, {"getCraftableAmount", "()I"}}) {
            if (helper.methods.stream().noneMatch(m -> m.name.equals(api[0]) && m.desc.equals(api[1]))) {
                MethodNode method = new MethodNode(ACC_PUBLIC, api[0], api[1], null, null);
                method.instructions.add(new TypeInsnNode(NEW, "java/lang/UnsupportedOperationException"));
                method.instructions.add(new InsnNode(DUP));
                method.instructions.add(new MethodInsnNode(INVOKESPECIAL, "java/lang/UnsupportedOperationException", "<init>", "()V", false));
                method.instructions.add(new InsnNode(ATHROW));
                method.maxStack = 2;
                method.maxLocals = api[1].equals("(I)Z") ? 2 : 1;
                helper.methods.add(method);
            }
        }
        for (MethodNode method : helper.methods) {
            if (method.name.equals("craft")) {
                InsnList guard = new InsnList();
                guard.add(new VarInsnNode(ALOAD, 0));
                guard.add(new MethodInsnNode(INVOKESTATIC, "com/synapmc/VanillaRecipes", "checkCraft", "(Ljava/lang/Object;)V", false));
                method.instructions.insert(guard);
                method.maxStack = Math.max(method.maxStack, 1);
            } else if (List.of("canCraft", "getCraftableAmount").contains(method.name) && Type.getReturnType(method.desc).getSort() <= Type.INT) {
                InsnList guard = new InsnList();
                LabelNode original = new LabelNode();
                loadEntry(guard);
                guard.add(new JumpInsnNode(IFNULL, original));
                guard.add(new InsnNode(ICONST_0));
                guard.add(new InsnNode(IRETURN));
                guard.add(original);
                method.instructions.insert(guard);
                method.maxStack = Math.max(method.maxStack, 1);
            }
        }
    }

    private static void loadEntry(InsnList instructions) {
        instructions.add(new VarInsnNode(ALOAD, 0));
        instructions.add(new MethodInsnNode(INVOKEINTERFACE, ACCESS, "synapmc$getVanillaRecipe", "()L" + ENTRY + ";", true));
    }
}
