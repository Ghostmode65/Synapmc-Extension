package com.synapmc;

/** Layout operations shared by native Alignables and widget helpers. */
public interface LayoutElement {
    default Object align(ScrollingFrame.Frame frame, String horizontal, int xOffset, String vertical, int yOffset) {
        java.util.Objects.requireNonNull(frame, "Frame is required");
        int x = UiLayout.position(this, frame, horizontal, xOffset, true);
        int y = UiLayout.position(this, frame, vertical, yOffset, false);
        UiLayout.move(this, x, y);
        return this;
    }
    default Object align(ScrollingFrame.Frame frame, String horizontal, String vertical) {
        return align(frame, horizontal, 0, vertical, 0);
    }
    default Object alignX(Object other, String alignment) { return alignX(other, alignment, 0); }
    default Object alignX(Object other, String alignment, int offset) { return UiLayout.align(this, other, alignment, offset, true); }
    default Object alignX(String alignment) { return alignX(alignment, 0); }
    default Object alignX(String alignment, int offset) { return UiLayout.align(this, null, alignment, offset, true); }
    default Object alignY(Object other, String alignment) { return alignY(other, alignment, 0); }
    default Object alignY(Object other, String alignment, int offset) { return UiLayout.align(this, other, alignment, offset, false); }
    default Object alignY(String alignment) { return alignY(alignment, 0); }
    default Object alignY(String alignment, int offset) { return UiLayout.align(this, null, alignment, offset, false); }
    default Object jointAlign(Object parentX, String xAlignment, int xOffset, Object parentY, String yAlignment, int yOffset) {
        // Resolve both positions before moving, including when a parent is this element.
        int x = UiLayout.position(this, parentX, xAlignment, xOffset, true);
        int y = UiLayout.position(this, parentY, yAlignment, yOffset, false);
        UiLayout.move(this, x, y);
        return this;
    }
    default Object jointAlign(Object parentX, String xAlignment, Object parentY, String yAlignment) {
        return jointAlign(parentX, xAlignment, 0, parentY, yAlignment, 0);
    }
    default Object stackVertical(Object[] elements, String alignment, int padding) {
        return UiLayout.stack(this, elements, alignment, padding, true);
    }
    default Object stackHorizontal(Object[] elements, String alignment, int padding) {
        return UiLayout.stack(this, elements, alignment, padding, false);
    }
    default Object stackY(Object[] elements, String alignment, int padding) {
        return stackVertical(elements, alignment, padding);
    }
    default Object stackX(Object[] elements, String alignment, int padding) {
        return stackHorizontal(elements, alignment, padding);
    }
}
