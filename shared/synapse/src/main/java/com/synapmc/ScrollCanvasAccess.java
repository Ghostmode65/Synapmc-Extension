package com.synapmc;

/** Implemented by native Draw2D, retaining its complete drawing API. */
public interface ScrollCanvasAccess {
    ScrollingFrame synapmc$getScrollingFrame();
    void synapmc$setScrollingFrame(ScrollingFrame frame);
    default ScrollingFrame scrollingFrame() {
        ScrollingFrame frame = synapmc$getScrollingFrame();
        if (frame == null) throw new IllegalStateException("This Draw2D is not a scrolling frame");
        return frame;
    }
    default ScrollingFrame.Frame getFrame() { return scrollingFrame().getFrame(); }
    default ScrollingFrame.ScrollBar getScrollBar() { return scrollingFrame().getScrollBar(); }
    default Object addButton(int x,int y,int width,int height,String text,Object callback) {
        return scrollingFrame().getWidgets().create("addButton",x,y,width,height,text,callback);
    }
    default Object addButton(int x,int y,int width,int height,int zIndex,String text,Object callback) {
        return scrollingFrame().getWidgets().create("addButton",x,y,width,height,zIndex,text,callback);
    }
    default Object addTextInput(int x,int y,int width,int height,String text,Object callback) {
        return scrollingFrame().getWidgets().create("addTextInput",x,y,width,height,text,callback);
    }
    default Object addTextInput(int x,int y,int width,int height,int zIndex,String text,Object callback) {
        return scrollingFrame().getWidgets().create("addTextInput",x,y,width,height,zIndex,text,callback);
    }
    default Object addCheckbox(int x,int y,int width,int height,String text,boolean checked,Object callback) {
        return scrollingFrame().getWidgets().create("addCheckbox",x,y,width,height,text,checked,callback);
    }
    default Object addCheckbox(int x,int y,int width,int height,String text,boolean checked,boolean showText,Object callback) {
        return scrollingFrame().getWidgets().create("addCheckbox",x,y,width,height,text,checked,showText,callback);
    }
    default Object addCheckbox(int x,int y,int width,int height,int zIndex,String text,boolean checked,Object callback) {
        return scrollingFrame().getWidgets().create("addCheckbox",x,y,width,height,zIndex,text,checked,callback);
    }
    default Object addCheckbox(int x,int y,int width,int height,int zIndex,String text,boolean checked,boolean showText,Object callback) {
        return scrollingFrame().getWidgets().create("addCheckbox",x,y,width,height,zIndex,text,checked,showText,callback);
    }
    default Object addSlider(int x,int y,int width,int height,String text,double value,Object callback) {
        return scrollingFrame().getWidgets().create("addSlider",x,y,width,height,text,value,callback);
    }
    default Object addSlider(int x,int y,int width,int height,String text,double value,int steps,Object callback) {
        return scrollingFrame().getWidgets().create("addSlider",x,y,width,height,text,value,steps,callback);
    }
    default Object addSlider(int x,int y,int width,int height,int zIndex,String text,double value,Object callback) {
        return scrollingFrame().getWidgets().create("addSlider",x,y,width,height,zIndex,text,value,callback);
    }
    default Object addSlider(int x,int y,int width,int height,int zIndex,String text,double value,int steps,Object callback) {
        return scrollingFrame().getWidgets().create("addSlider",x,y,width,height,zIndex,text,value,steps,callback);
    }
    default Object addLockButton(int x,int y,Object callback) {
        return scrollingFrame().getWidgets().create("addLockButton",x,y,callback);
    }
    default Object addLockButton(int x,int y,int zIndex,Object callback) {
        return scrollingFrame().getWidgets().create("addLockButton",x,y,zIndex,callback);
    }
    default Object addCyclingButton(int x,int y,int width,int height,String[] values,String text,Object callback) {
        return scrollingFrame().getWidgets().create("addCyclingButton",x,y,width,height,values,text,callback);
    }
    default Object addCyclingButton(int x,int y,int width,int height,int zIndex,String[] values,String text,Object callback) {
        return scrollingFrame().getWidgets().create("addCyclingButton",x,y,width,height,zIndex,values,text,callback);
    }
    default Object addCyclingButton(int x,int y,int width,int height,int zIndex,String[] values,String[] alternateValues,String text,String alternateText,Object callback) {
        return scrollingFrame().getWidgets().create("addCyclingButton",x,y,width,height,zIndex,values,alternateValues,text,alternateText,callback);
    }
    default Object addCyclingButton(int x,int y,int width,int height,int zIndex,String[] values,String[] alternateValues,String text,String alternateText,Object alternateToggle,Object callback) {
        return scrollingFrame().getWidgets().create("addCyclingButton",x,y,width,height,zIndex,values,alternateValues,text,alternateText,alternateToggle,callback);
    }
    default java.util.List<Object> getButtonWidgets() { return scrollingFrame().getWidgets().list(false); }
    default java.util.List<Object> getTextFields() { return scrollingFrame().getWidgets().list(true); }
    default Object removeButton(Object helper) { scrollingFrame().getWidgets().remove(helper); return this; }
    default Object removeTextInput(Object helper) { scrollingFrame().getWidgets().remove(helper); return this; }
    default Object clearWidgets() { scrollingFrame().getWidgets().clear(); return this; }
    /** Align the visible viewport, independently of content height and scrollbar width. */
    default Object align(Object other, String horizontal, int xOffset, String vertical, int yOffset) {
        getFrame().jointAlign(other, horizontal, xOffset, other, vertical, yOffset);
        return this;
    }
    default Object align(Object other, String horizontal, String vertical) {
        return align(other, horizontal, 0, vertical, 0);
    }
    default Object align(String horizontal, int xOffset, String vertical, int yOffset) {
        return align(null, horizontal, xOffset, vertical, yOffset);
    }
    default Object align(String horizontal, String vertical) {
        return align(null, horizontal, 0, vertical, 0);
    }
    default void setZIndex(int value) { scrollingFrame().setZIndex(value); }
    default Object setCanvasSize(int height) { scrollingFrame().setCanvasSize(height); return this; }
    default int getCanvasSize() { return scrollingFrame().getCanvasSize(); }
    default Object setScroll(double offset) { scrollingFrame().setScroll(offset); return this; }
    default double getScroll() { return scrollingFrame().getScroll(); }
    default Object add() { scrollingFrame().add(); return this; }
    default Object remove() { scrollingFrame().remove(); return this; }
}
