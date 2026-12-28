package com.synapmc;

/** Factories shared by screens, HUD draws, and surface canvases. */
public interface ScrollDrawMethods {
    default ScrollingFrameBuilder scrollFrameBuilder() { return new ScrollingFrameBuilder(this); }
    default Object addScrollingFrame(int x, int y, int width, int height, int color) {
        return addScrollingFrame(x,y,width,height,color,255);
    }
    default Object addScrollingFrame(int x,int y,int width,int height,int color,int alpha) {
        return scrollFrameBuilder().pos(x,y).size(width,height).color(color,alpha).buildAndAdd();
    }
}
