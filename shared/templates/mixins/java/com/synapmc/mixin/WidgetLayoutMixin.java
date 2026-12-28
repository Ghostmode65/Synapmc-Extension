package com.synapmc.mixin;

import com.synapmc.KeybindButtonAccess;
import com.synapmc.KeybindButtons;
import com.synapmc.LayoutElement;
import com.synapmc.UiLayout;
import com.synapmc.ScrollWidgetAccess;
import com.synapmc.ScrollingFrame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

@Pseudo
@Mixin(targets = {"@CORE_PACKAGE@.client.api.@HELPER_PACKAGE@.screen.ClickableWidgetHelper",
    "@CORE_PACKAGE@.client.api.helpers.ButtonWidgetHelper"}, remap = false)
public abstract class WidgetLayoutMixin implements LayoutElement, KeybindButtonAccess, ScrollWidgetAccess {
    @Unique private ScrollingFrame synapmc$widgetFrame;
    @Override public ScrollingFrame synapmc$getWidgetFrame() { return synapmc$widgetFrame; }
    @Override public void synapmc$setWidgetFrame(ScrollingFrame frame) { synapmc$widgetFrame=frame; }
    @Unique private KeybindButtons.State synapmc$keybind;
    @Override public KeybindButtons.State synapmc$keybindState() { return synapmc$keybind; }
    @Override public void synapmc$keybindState(KeybindButtons.State state) { synapmc$keybind = state; }
    @Unique public Object scaleToText(int padding) { return UiLayout.scaleToText(this, padding); }
    @Unique public Object scaleToText() { return scaleToText(4); }
}
