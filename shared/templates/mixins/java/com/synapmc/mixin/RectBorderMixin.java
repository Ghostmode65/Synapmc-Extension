package com.synapmc.mixin;

import com.synapmc.BoxBorder;
import com.synapmc.RoundedRectAccess;
import java.util.ArrayList;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {"@CORE_PACKAGE@.client.api.classes.render.components.Rect", "@CORE_PACKAGE@.client.api.sharedclasses.RenderCommon$Rect"}, remap = false)
public abstract class RectBorderMixin implements RoundedRectAccess {
    @Unique private List<BoxBorder> synapmc$borders;
    @Unique private double synapmc$cornerRadius;
    @Unique private int synapmc$roundedCorners=15;
    public double synapmc$getCornerRadius() { return synapmc$cornerRadius; }
    public void synapmc$setCornerRadius(double radius) { synapmc$cornerRadius=radius; }
    public int synapmc$getRoundedCorners() { return synapmc$roundedCorners; }
    public void synapmc$setRoundedCorners(int corners) { synapmc$roundedCorners=corners; }
    public List<BoxBorder> synapmc$getBorders() { return synapmc$borders; }
    @Unique public BoxBorder addBorder(int color, int alpha, double thickness) {
        BoxBorder border = new BoxBorder(this, "@CORE_PACKAGE@", color, alpha, thickness);
        if (synapmc$borders == null) synapmc$borders = new ArrayList<>();
        synapmc$borders.add(border);
        return border;
    }
    @Inject(method = "@ELEMENT_RENDER_METHOD@(L@DRAW_CONTEXT_INTERNAL@;IIF)V", at = @At("TAIL"), require = @EDITOR_REQUIRE@, remap = false)
    private void synapmc$renderBorders(@DRAW_CONTEXT@ context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (synapmc$borders != null) for (BoxBorder border : synapmc$borders) border.render(context, mouseX, mouseY, delta);
    }
}
