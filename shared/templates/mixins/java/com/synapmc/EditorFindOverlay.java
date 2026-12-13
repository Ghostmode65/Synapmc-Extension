package com.synapmc;

import @GUI_PACKAGE@.overlays.IOverlayParent;
import @GUI_PACKAGE@.overlays.OverlayContainer;

/** Uses stable native overlay lifecycle methods across all supported cores. */
public final class EditorFindOverlay extends OverlayContainer implements EditorFind.Panel {
    private final EditorFindUi ui;
    public EditorFindOverlay(int x, int y, int width, int height, @FONT_TYPE@ font, IOverlayParent parent) {
        super(x, y, width, height, font, parent);
        ui = new EditorFindUi(this, parent, this::close);
    }
    @Override public void init() { super.init(); ui.init(); }
    @Override public boolean keyPressed(int key, int scan, int modifiers) { ui.key(key, scan, modifiers, null); return true; }
    @Override public EditorFindUi findUi() { return ui; }
}
