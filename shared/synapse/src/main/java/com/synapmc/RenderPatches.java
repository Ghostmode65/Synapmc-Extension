package com.synapmc;

import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;

/** Bootstrap edits selected by bytecode shape, rather than Minecraft version alone. */
public final class RenderPatches implements Opcodes {
    private RenderPatches() {}

    public static void slider(ClassNode type) {
        for (MethodNode method : type.methods) {
            if (!Set.of("method_48579", "extractWidgetRenderState", "renderWidget").contains(method.name)
                    || !method.desc.endsWith(";IIF)V")) continue;
            boolean label = false, track = false;
            int oldBlits = 0;
            MethodInsnNode shaderColor = null;
            for (AbstractInsnNode instruction : method.instructions) {
                if (instruction instanceof MethodInsnNode call) {
                    if (Set.of("method_49604", "renderScrollingString", "extractScrollingStringOverContents",
                            "method_27534", "centeredText", "drawCenteredString", "drawString", "text").contains(call.name)) label = true;
                    if (call.owner.equals("com/synapmc/SliderRendering") && call.name.equals("label")) label = true;
                    if (call.name.equals("method_25302") && call.desc.equals("(Lnet/minecraft/class_2960;IIIIII)V")) oldBlits++;
                    if (Set.of("method_49697", "method_52706", "drawGuiTexture", "blitSprite", "legacyTrack").contains(call.name)) track = true;
                    if (call.owner.equals("com/mojang/blaze3d/systems/RenderSystem") && call.name.equals("setShaderColor")) shaderColor = call;
                }
            }
            // 1.20.1's custom slider only blits the handle. Later cores draw GUI sprites.
            if (oldBlits == 2 && !track && shaderColor != null) method.instructions.insert(shaderColor, sliderCall("legacyTrack"));
            if (!label) for (AbstractInsnNode instruction : method.instructions.toArray())
                if (instruction.getOpcode() == RETURN) method.instructions.insertBefore(instruction, sliderCall("label"));
        }
    }

    private static InsnList sliderCall(String name) {
        InsnList result = new InsnList();
        result.add(new VarInsnNode(ALOAD, 0));
        result.add(new VarInsnNode(ALOAD, 1));
        result.add(new MethodInsnNode(INVOKESTATIC, "com/synapmc/SliderRendering", name,
                "(Ljava/lang/Object;Ljava/lang/Object;)V", false));
        return result;
    }

    public static void surface(ClassNode type) {
        for (MethodNode method : type.methods) {
            if (method.name.equals("buildSurfaceTransform") && method.desc.endsWith("Lorg/joml/Matrix4f;")) {
                long translations = java.util.Arrays.stream(method.instructions.toArray())
                        .filter(instruction -> instruction instanceof MethodInsnNode call && call.name.equals("translate")).count();
                if (translations > 3) {
                    method.instructions.clear();
                    method.tryCatchBlocks.clear();
                    if (method.localVariables != null) method.localVariables.clear();
                    method.instructions.add(new VarInsnNode(ALOAD, 0));
                    method.instructions.add(new VarInsnNode(ALOAD, 1));
                    method.instructions.add(new MethodInsnNode(INVOKESTATIC, "com/synapmc/SurfaceTransforms", "matrix",
                            "(Ljava/lang/Object;Ljava/lang/Object;)Lorg/joml/Matrix4f;", false));
                    method.instructions.add(new InsnNode(ARETURN));
                }
                continue;
            }
            if (!method.name.equals("render") || !method.desc.endsWith("F)V")) continue;
            long localRotations = java.util.Arrays.stream(method.instructions.toArray())
                    .filter(instruction -> instruction instanceof MethodInsnNode call
                            && Set.of("rotateLocalX", "rotateLocalY", "rotateLocalZ").contains(call.name)).count();
            if (localRotations < 3) continue; // Leave upstream replacements using a shared quaternion/pivot alone.
            MethodInsnNode push = null, flip = null;
            for (AbstractInsnNode instruction : method.instructions) {
                if (!(instruction instanceof MethodInsnNode call)) continue;
                if (Set.of("pushPose", "method_22903").contains(call.name)) push = call;
                if (push != null && Set.of("scale", "method_22905").contains(call.name) && call.desc.equals("(FFF)V")) {
                    flip = call;
                    break;
                }
            }
            if (push == null || flip == null) continue; // Newer cores use buildSurfaceTransform.
            // Preserve the matrix stack setup and all native element/light/depth rendering.
            int matrix = ((VarInsnNode) previousCode(push)).var;
            int delta = 1;
            for (Type argument : Type.getArgumentTypes(method.desc)) delta += argument.getSize();
            delta--;
            FieldNode position = type.fields.stream().filter(field -> field.name.equals("pos")).findFirst().orElseThrow();
            Integer renderPosition = null;
            for (AbstractInsnNode instruction = push.getNext(); instruction != flip; instruction = instruction.getNext()) {
                if (instruction instanceof MethodInsnNode call && call.name.equals("toRawBlockPos")) break;
                // Modern cores keep a Pos3D local for world lighting; Legacy only uses this.pos.
                if (instruction instanceof MethodInsnNode call && call.name.equals("getPos") && call.desc.startsWith("(F)")) {
                    for (AbstractInsnNode next = instruction.getNext(); next != flip; next = next.getNext()) {
                        if (next instanceof VarInsnNode variable && variable.getOpcode() == ASTORE) {
                            renderPosition = variable.var;
                            break;
                        }
                    }
                }
            }
            InsnList replacement = new InsnList();
            replacement.add(new VarInsnNode(ALOAD, 0));
            replacement.add(new VarInsnNode(ALOAD, matrix));
            replacement.add(new VarInsnNode(FLOAD, delta));
            replacement.add(new MethodInsnNode(INVOKESTATIC, "com/synapmc/SurfaceTransforms", "apply",
                    "(Ljava/lang/Object;Ljava/lang/Object;F)Ljava/lang/Object;", false));
            if (renderPosition == null) replacement.add(new InsnNode(POP));
            else {
                replacement.add(new TypeInsnNode(CHECKCAST, Type.getType(position.desc).getInternalName()));
                replacement.add(new VarInsnNode(ASTORE, renderPosition));
            }
            AbstractInsnNode after = flip.getNext();
            AbstractInsnNode current = push.getNext();
            while (current != after) {
                AbstractInsnNode next = current.getNext();
                method.instructions.remove(current);
                current = next;
            }
            method.instructions.insert(push, replacement);
            // The removed labels belong only to the replaced prefix, never to the native draw loop.
            Set<AbstractInsnNode> retained = new java.util.HashSet<>();
            for (AbstractInsnNode instruction : method.instructions) retained.add(instruction);
            if (method.localVariables != null) method.localVariables.removeIf(local -> !retained.contains(local.start) || !retained.contains(local.end));
            for (AbstractInsnNode instruction : method.instructions.toArray())
                if (instruction instanceof FrameNode) method.instructions.remove(instruction);
        }
    }

    private static AbstractInsnNode previousCode(AbstractInsnNode instruction) {
        do { instruction = instruction.getPrevious(); } while (instruction != null && instruction.getOpcode() < 0);
        return instruction;
    }
}
