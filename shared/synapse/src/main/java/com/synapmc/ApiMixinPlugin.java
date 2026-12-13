package com.synapmc;

import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Bootstrap transformations for the World return type and version-specific render repairs. */
public class ApiMixinPlugin implements IMixinConfigPlugin {
    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public boolean shouldApplyMixin(String targetClassName, String mixinClassName) { return true; }
    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
    @Override public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (mixinClassName.endsWith(".AlignableMixin")) LayoutPatches.apply(targetClass);
        if (mixinClassName.endsWith(".LegacyCustomClickEventMixin")) CustomClickEvents.repairEquality(targetClass);
        if (mixinClassName.endsWith(".RecipeHelperMixin")) VanillaRecipePatches.apply(targetClass);
        if (mixinClassName.endsWith(".SliderRenderMixin")) RenderPatches.slider(targetClass);
        if (mixinClassName.endsWith(".SurfaceTransformMixin")) RenderPatches.surface(targetClass);
        if (!mixinClassName.endsWith(".WorldMixin")) return;
        boolean original = false, helper = false;
        for (var method : targetClass.methods) {
            if (method.name.equals("getCurrentServerAddress") && method.desc.equals("()Ljava/lang/String;")) {
                method.name = "synapmc$rawServerAddress";
                original = true;
            } else if (method.name.equals("synapmc$serverAddress") && method.desc.equals("()Lcom/synapmc/ServerAddress;")) {
                method.name = "getCurrentServerAddress";
                helper = true;
            }
            for (var instruction : method.instructions) {
                if (instruction instanceof MethodInsnNode call && call.owner.equals(targetClass.name)
                        && call.name.equals("getCurrentServerAddress") && call.desc.equals("()Ljava/lang/String;"))
                    call.name = "synapmc$rawServerAddress";
            }
        }
        if (!original || !helper) throw new IllegalStateException("World server address methods changed upstream");
    }
}
