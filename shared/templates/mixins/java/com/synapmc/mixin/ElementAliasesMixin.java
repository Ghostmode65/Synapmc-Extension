package com.synapmc.mixin;

import com.synapmc.ElementAliases;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

@Pseudo
@Mixin(targets = {
    "@CORE_PACKAGE@.client.api.classes.render.components.Draw2DElement",
    "@CORE_PACKAGE@.client.api.classes.render.components.Text",
    "@CORE_PACKAGE@.client.api.classes.render.components.Image",
    "@CORE_PACKAGE@.client.api.classes.render.components.Item",
    "@CORE_PACKAGE@.client.api.classes.render.components.Rect",
    "@CORE_PACKAGE@.client.api.classes.render.components.Line"
}, remap = false)
public abstract class ElementAliasesMixin {
    @Unique public Object rotate(double rotation) { return ElementAliases.rotate(this, rotation, true); }
    @Unique public Object rotate(double rotation, Boolean center) { return ElementAliases.rotate(this, rotation, center); }
    @Unique public Object remove() { return ElementAliases.remove(this); }
}
