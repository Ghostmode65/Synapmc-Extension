package com.synapmc;

/** Retains native widget helpers while assigning their layout to a scrolling canvas. */
public interface ScrollWidgetAccess {
    ScrollingFrame synapmc$getWidgetFrame();
    void synapmc$setWidgetFrame(ScrollingFrame frame);
}
