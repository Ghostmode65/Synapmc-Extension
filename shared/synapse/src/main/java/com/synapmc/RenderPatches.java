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
        // Older Legacy renderers already consult renderBack; only repair missing implementations.
        boolean missingBack = type.methods.stream().noneMatch(method ->
                java.util.Arrays.stream(method.instructions.toArray()).anyMatch(instruction ->
                        instruction instanceof FieldInsnNode field && field.getOpcode() == GETFIELD && field.name.equals("renderBack")));
        for (MethodNode method : type.methods) {
            if (method.name.equals("resolveRenderPos") && method.desc.startsWith("(F)L")
                    && java.util.Arrays.stream(method.instructions.toArray()).noneMatch(instruction ->
                    instruction instanceof MethodInsnNode call && call.name.equals("entityPosition"))) {
                for (AbstractInsnNode instruction : method.instructions.toArray()) if (instruction.getOpcode() == ARETURN) {
                    InsnList following = new InsnList();
                    following.add(new VarInsnNode(ALOAD, 0));
                    following.add(new VarInsnNode(FLOAD, 1));
                    following.add(new MethodInsnNode(INVOKESTATIC, "com/synapmc/SurfaceTransforms", "entityPosition",
                            "(Ljava/lang/Object;Ljava/lang/Object;F)Ljava/lang/Object;", false));
                    following.add(new TypeInsnNode(CHECKCAST, Type.getReturnType(method.desc).getInternalName()));
                    method.instructions.insertBefore(instruction, following);
                }
                method.maxStack += 2;
            }
            if ((method.access & ACC_STATIC) == 0 && java.util.Arrays.stream(method.instructions.toArray()).noneMatch(instruction ->
                    instruction instanceof MethodInsnNode call && call.owner.equals("com/synapmc/SurfaceBorder"))) {
                boolean bordered = false;
                for (AbstractInsnNode instruction : method.instructions.toArray()) {
                    if (instruction instanceof MethodInsnNode call && call.owner.equals(type.name)
                            && call.name.equals("getElementsByZIndex") && call.desc.equals("()Ljava/util/Iterator;")) {
                        InsnList border = new InsnList();
                        border.add(new VarInsnNode(ALOAD, 0));
                        border.add(new MethodInsnNode(INVOKESTATIC, "com/synapmc/SurfaceBorder", "iterator",
                                "(Ljava/util/Iterator;Ljava/lang/Object;)Ljava/util/Iterator;", false));
                        method.instructions.insert(call, border);
                        bordered = true;
                    }
                }
                if (bordered) method.maxStack++;
            }
            if (missingBack && method.name.equals("render")) {
                Type[] args = Type.getArgumentTypes(method.desc);
                boolean deferred = args.length == 3 && args[1].getDescriptor().equals("Lnet/minecraft/client/renderer/SubmitNodeCollector;");
                if (args.length == 3 && (deferred || args[1].getDescriptor().equals("Lnet/minecraft/class_4597;"))
                        && java.util.Arrays.stream(method.instructions.toArray()).noneMatch(instruction ->
                        instruction instanceof MethodInsnNode call && Set.of("com/synapmc/SurfaceBackRendering", "com/synapmc/QueuedSurfaceBackRendering").contains(call.owner))) {
                    InsnList buffers = new InsnList();
                    buffers.add(new VarInsnNode(ALOAD, 0));
                    buffers.add(new VarInsnNode(ALOAD, 2));
                    buffers.add(new MethodInsnNode(INVOKESTATIC, deferred ? "com/synapmc/QueuedSurfaceBackRendering" : "com/synapmc/SurfaceBackRendering",
                            deferred ? "collector" : "provider",
                            "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", false));
                    buffers.add(new TypeInsnNode(CHECKCAST, args[1].getInternalName()));
                    buffers.add(new VarInsnNode(ASTORE, 2));
                    method.instructions.insert(buffers);
                    method.maxStack = Math.max(method.maxStack, 2);
                }
            }
            if (method.name.equals("render") || method.name.equals("buildSurfaceTransform")) {
                boolean clamped = false;
                for (AbstractInsnNode instruction : method.instructions.toArray()) {
                    if (instruction instanceof FieldInsnNode field && field.getOpcode() == GETFIELD
                            && field.name.equals("x") && field.desc.equals("D")
                            && previousCode(field) instanceof FieldInsnNode rotations && rotations.name.equals("rotations")) {
                        InsnList clamp = new InsnList();
                        clamp.add(new VarInsnNode(ALOAD, 0));
                        clamp.add(new MethodInsnNode(INVOKESTATIC, "com/synapmc/SurfaceTransforms", "clampPitch",
                                "(DLjava/lang/Object;)D", false));
                        method.instructions.insert(field, clamp);
                        clamped = true;
                    }
                }
                if (clamped) method.maxStack++;
            }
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

    public static void queuedPhase(ClassNode type) {
        for (MethodNode method : type.methods) {
            if (!method.name.equals("submit") || Type.getArgumentTypes(method.desc).length != 1) continue;
            InsnList tag = new InsnList();
            tag.add(new VarInsnNode(ALOAD, 1));
            tag.add(new MethodInsnNode(INVOKESTATIC, "com/synapmc/QueuedSurfaceBackRendering", "tagSubmit", "(Ljava/lang/Object;)V", false));
            method.instructions.insert(tag);
            method.maxStack = Math.max(method.maxStack, 1);
        }
    }

    public static void queuedFeature(ClassNode type) {
        for (MethodNode method : type.methods) {
            if (method.name.equals("prepareGroup"))
                for (AbstractInsnNode instruction : method.instructions.toArray())
                    if (instruction instanceof MethodInsnNode call && call.name.equals("buildGroup"))
                        method.instructions.set(call, new MethodInsnNode(INVOKESTATIC, "com/synapmc/QueuedSurfaceBackRendering", "buildGroups",
                                "(Ljava/lang/Object;Ljava/lang/Object;Ljava/util/List;)V", false));
            if (method.name.equals("getVertexBuilder")) {
                Type argument = Type.getArgumentTypes(method.desc)[0];
                InsnList layer = new InsnList();
                layer.add(new MethodInsnNode(INVOKESTATIC, "com/synapmc/SurfaceClip", "flush", "()V", false));
                layer.add(new VarInsnNode(ALOAD, 1));
                layer.add(new MethodInsnNode(INVOKESTATIC, "com/synapmc/QueuedSurfaceBackRendering", "layer", "(Ljava/lang/Object;)Ljava/lang/Object;", false));
                layer.add(new TypeInsnNode(CHECKCAST, argument.getInternalName()));
                layer.add(new VarInsnNode(ASTORE, 1));
                method.instructions.insert(layer);
                Type result=Type.getReturnType(method.desc);
                for (AbstractInsnNode instruction:method.instructions.toArray()) if (instruction.getOpcode()==ARETURN) {
                    InsnList clip=new InsnList();
                    clip.add(new VarInsnNode(ALOAD,1));
                    clip.add(new MethodInsnNode(INVOKESTATIC,"com/synapmc/SurfaceClip","consumer","(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;",false));
                    clip.add(new TypeInsnNode(CHECKCAST,result.getInternalName()));
                    method.instructions.insertBefore(instruction,clip);
                }
                method.maxStack = Math.max(method.maxStack, 2);
            }
        }
    }

    private static AbstractInsnNode previousCode(AbstractInsnNode instruction) {
        do { instruction = instruction.getPrevious(); } while (instruction != null && instruction.getOpcode() < 0);
        return instruction;
    }
}
