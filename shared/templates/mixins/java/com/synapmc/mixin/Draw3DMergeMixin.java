package com.synapmc.mixin;

import com.synapmc.CuboidMerge;
import com.synapmc.SphereBuilder;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = {"@CORE_PACKAGE@.client.api.classes.Draw3D", "@CORE_PACKAGE@.client.api.classes.render.Draw3D"}, remap = false)
public abstract class Draw3DMergeMixin {
    @Unique public SphereBuilder sphereBuilder() { return new SphereBuilder(this,"@CORE_PACKAGE@"); }
    @Unique private volatile CuboidMerge synapmc$mergedCuboids;
    @Unique public void synapmc$invalidateCuboids() { synapmc$mergedCuboids=null; }

    @Unique public Object mergeCuboids() {
        List<?> source = CuboidMerge.source(this);
        synchronized (source) {
            synapmc$mergedCuboids = CuboidMerge.build(source, CuboidMerge.boxType(this, "@CORE_PACKAGE@"));
        }
        return this;
    }

    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Ljava/util/List;iterator()Ljava/util/Iterator;"), require = 0, remap = false)
    private Iterator<?> synapmc$mergedListIterator(List<?> elements) {
        return synapmc$renderList(elements).iterator();
    }

    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Ljava/util/ArrayList;iterator()Ljava/util/Iterator;"), require = 0, remap = false)
    private Iterator<?> synapmc$mergedArrayIterator(java.util.ArrayList<?> elements) {
        return synapmc$renderList(elements).iterator();
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Ljava/util/Collections;sort(Ljava/util/List;)V"), require = 0, remap = false)
    private void synapmc$sortMergedCuboids(List elements) {
        Collections.sort((List) synapmc$renderList(elements));
    }

    @Unique private List<?> synapmc$renderList(List<?> elements) {
        CuboidMerge merged = synapmc$mergedCuboids;
        return merged == null ? elements : merged.renderList(elements);
    }

    @Inject(method = {
        "addBox(DDDDDDIIZ)L@CORE_INTERNAL@/client/api/classes/Draw3D$Box;",
        "addBox(DDDDDDIIZZ)L@CORE_INTERNAL@/client/api/classes/Draw3D$Box;",
        "addBox(DDDDDDIIIIZ)L@CORE_INTERNAL@/client/api/classes/Draw3D$Box;",
        "addBox(DDDDDDIIIIZZ)L@CORE_INTERNAL@/client/api/classes/Draw3D$Box;",
        "addBox(DDDDDDIIZ)L@CORE_INTERNAL@/client/api/classes/render/components3d/Box;",
        "addBox(DDDDDDIIZZ)L@CORE_INTERNAL@/client/api/classes/render/components3d/Box;",
        "addBox(DDDDDDIIIIZ)L@CORE_INTERNAL@/client/api/classes/render/components3d/Box;",
        "addBox(DDDDDDIIIIZZ)L@CORE_INTERNAL@/client/api/classes/render/components3d/Box;",
        "removeBox", "removeLine", "removeTraceLine", "addEntityTraceLine*", "addPoint*", "addDraw2D*",
        "addTraceLine(DDDI)L@CORE_INTERNAL@/client/api/classes/render/components3d/TraceLine;",
        "addTraceLine(DDDII)L@CORE_INTERNAL@/client/api/classes/render/components3d/TraceLine;",
        "addTraceLine(L@CORE_INTERNAL@/api/math/Pos3D;I)L@CORE_INTERNAL@/client/api/classes/render/components3d/TraceLine;",
        "addTraceLine(L@CORE_INTERNAL@/api/math/Pos3D;II)L@CORE_INTERNAL@/client/api/classes/render/components3d/TraceLine;",
        "addTraceLine(L@CORE_INTERNAL@/client/api/classes/math/Pos3D;I)L@CORE_INTERNAL@/client/api/classes/render/components3d/TraceLine;",
        "addTraceLine(L@CORE_INTERNAL@/client/api/classes/math/Pos3D;II)L@CORE_INTERNAL@/client/api/classes/render/components3d/TraceLine;",
        "addLine(DDDDDDI)L@CORE_INTERNAL@/client/api/classes/Draw3D$Line;",
        "addLine(DDDDDDIZ)L@CORE_INTERNAL@/client/api/classes/Draw3D$Line;",
        "addLine(DDDDDDII)L@CORE_INTERNAL@/client/api/classes/Draw3D$Line;",
        "addLine(DDDDDDIIZ)L@CORE_INTERNAL@/client/api/classes/Draw3D$Line;",
        "addLine(DDDDDDI)L@CORE_INTERNAL@/client/api/classes/render/components3d/Line3D;",
        "addLine(DDDDDDIZ)L@CORE_INTERNAL@/client/api/classes/render/components3d/Line3D;",
        "addLine(DDDDDDII)L@CORE_INTERNAL@/client/api/classes/render/components3d/Line3D;",
        "addLine(DDDDDDIIZ)L@CORE_INTERNAL@/client/api/classes/render/components3d/Line3D;"
    }, at = @At("RETURN"), require = 0, remap = false)
    private void synapmc$invalidateReturnedElement(CallbackInfoReturnable<?> cir) {
        synapmc$mergedCuboids = null;
    }

    @Inject(method = {
        "clear", "reAddElement", "addSurface", "removeDraw2D",
        "addBox(L@CORE_INTERNAL@/client/api/classes/render/components3d/Box;)V",
        "addLine(L@CORE_INTERNAL@/client/api/classes/render/components3d/Line3D;)V",
        "addTraceLine(L@CORE_INTERNAL@/client/api/classes/render/components3d/TraceLine;)V"
    }, at = @At("RETURN"), require = 0, remap = false)
    private void synapmc$invalidateVoidElement(CallbackInfo ci) {
        synapmc$mergedCuboids = null;
    }
}
