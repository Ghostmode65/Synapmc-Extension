package com.synapmc;

import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Bootstrap transformations for scripting return types and version-specific render repairs. */
public class ApiMixinPlugin implements IMixinConfigPlugin {
    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public boolean shouldApplyMixin(String targetClassName, String mixinClassName) { return true; }
    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
    @Override public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (mixinClassName.endsWith(".RectBorderMixin")) RoundedRectPatches.apply(targetClass);
        if (mixinClassName.endsWith(".AlignableMixin")) LayoutPatches.apply(targetClass);
        if (mixinClassName.endsWith(".LegacyCustomClickEventMixin")) CustomClickEvents.repairEquality(targetClass);
        if (mixinClassName.endsWith(".RecipeHelperMixin")) VanillaRecipePatches.apply(targetClass);
        if (mixinClassName.endsWith(".SliderRenderMixin")) RenderPatches.slider(targetClass);
        if (mixinClassName.endsWith(".SurfaceTransformMixin")) RenderPatches.surface(targetClass);
        if (mixinClassName.endsWith(".ReloadedSurfacePhaseMixin")) RenderPatches.queuedPhase(targetClass);
        if (mixinClassName.endsWith(".ReloadedSurfaceFeatureMixin")) RenderPatches.queuedFeature(targetClass);
        if (mixinClassName.endsWith(".InventoryMixin"))
            replaceStringReturn(targetClass, "getContainerTitle", "synapmc$rawContainerTitle",
                "synapmc$containerTitle");
        if (mixinClassName.endsWith(".WorldMixin"))
            replaceStringReturn(targetClass, "getCurrentServerAddress", "synapmc$rawServerAddress",
                "synapmc$serverAddress");
    }

    private static void replaceStringReturn(ClassNode targetClass, String name, String rawName,
                                           String helperName) {
        boolean original = false, helper = false;
        for (var method : targetClass.methods) {
            if (method.name.equals(name) && method.desc.equals("()Ljava/lang/String;")) {
                method.name = rawName;
                original = true;
            } else if (method.name.equals(helperName) && method.desc.startsWith("()L")) {
                // Keep the injected helper's descriptor. Legacy moved Inventory without
                // moving TextHelper, so its package cannot be inferred from the target.
                method.name = name;
                helper = true;
            }
            for (var instruction : method.instructions) {
                if (instruction instanceof MethodInsnNode call && call.owner.equals(targetClass.name)
                        && call.name.equals(name) && call.desc.equals("()Ljava/lang/String;"))
                    call.name = rawName;
            }
        }
        if (!original || !helper) throw new IllegalStateException(targetClass.name + "." + name + " methods changed upstream");
    }
}
