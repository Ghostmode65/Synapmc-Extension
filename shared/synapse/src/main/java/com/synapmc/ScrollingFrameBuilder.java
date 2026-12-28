package com.synapmc;

public final class ScrollingFrameBuilder {
    private final Object parent;
    private int x,y,width=100,height=100,canvas=-1,color=0x202020,alpha=255,zIndex;
    private int scrollColor=0xaaaaaa,scrollAlpha=255,scrollWidth=4;
    private int fillColor,fillAlpha,offsetX,offsetY,separatorColor,separatorAlpha=255,separatorThickness=1,cornerMask=15;
    private boolean border,left,visible=true;
    private boolean separator,autoRoundThumb;
    private int borderColor=0xffffff,borderWidth=1;
    private double radius,thumbRadius;
    private final Frame frame=new Frame();
    private final ScrollBar scrollBar=new ScrollBar();
    public ScrollingFrameBuilder(Object parent) { this.parent=parent; }
    public Frame getFrame() { return frame; }
    public ScrollBar getScrollBar() { return scrollBar; }
    public ScrollingFrameBuilder pos(int x,int y) { this.x=x; this.y=y; return this; }
    public ScrollingFrameBuilder size(int width,int height) { ScrollingFrame.size(width,height); this.width=width; this.height=height; return this; }
    public ScrollingFrameBuilder color(int color,int alpha) { ScrollingFrame.alpha(alpha); this.color=color; this.alpha=alpha; return this; }
    public ScrollingFrameBuilder canvasSize(int height) { ScrollingFrame.canvas(height); canvas=height; return this; }
    public ScrollingFrameBuilder scrollColor(int color,int alpha) { ScrollingFrame.alpha(alpha); scrollColor=color; scrollAlpha=alpha; return this; }
    public ScrollingFrameBuilder scrollThickness(int width) { ScrollingFrame.size(width,1); scrollWidth=width; return this; }
    public ScrollingFrameBuilder zIndex(int value) { zIndex=value; return this; }
    public ScrollingFrameBuilder setBorder(boolean enabled,int color,int thickness) { SurfaceBorder.validateThickness(thickness); border=enabled; borderColor=color; borderWidth=thickness; return this; }
    public ScrollingFrameBuilder roundCorners(double amount) { return roundCorners(amount,null); }
    public ScrollingFrameBuilder roundCorners(double amount,int[] corners) {
        RoundedRects.validate(amount); int mask=RoundedRects.cornerMask(corners);
        radius=amount; cornerMask=mask; return this;
    }
    public Object build() {
        ScrollingFrame frame=new ScrollingFrame(parent,x,y,width,height,color,alpha,zIndex);
        frame.setCanvasSize(canvas<0 ? height:canvas);
        frame.getFrame().setBorder(border,borderColor,borderWidth).roundCorners(radius,RoundedRects.cornerIds(cornerMask)).setVisible(visible);
        frame.getScrollBar().setColor(scrollColor,scrollAlpha).setWidth(scrollWidth)
            .offset(offsetX,offsetY).setFillColor(fillColor,fillAlpha);
        if (separator) frame.getScrollBar().addSeparator(separatorColor,separatorAlpha,separatorThickness);
        if (autoRoundThumb) frame.getScrollBar().roundCorners();
        else frame.getScrollBar().roundCorners(thumbRadius);
        if (left) frame.getScrollBar().flipPosition();
        return frame.getCanvas();
    }
    public Object buildAndAdd() { Object draw=build(); ((ScrollCanvasAccess)draw).add(); return draw; }

    /** Configures future builds without creating or attaching a native canvas. */
    public final class Frame {
        public Frame setPos(int x,int y) { ScrollingFrameBuilder.this.pos(x,y); return this; }
        public Frame setSize(int width,int height) { ScrollingFrameBuilder.this.size(width,height); return this; }
        public Frame setColor(int color,int alpha) { ScrollingFrameBuilder.this.color(color,alpha); return this; }
        public Frame setBorder(boolean enabled,int color,int thickness) { ScrollingFrameBuilder.this.setBorder(enabled,color,thickness); return this; }
        public Frame roundCorners(double amount) { ScrollingFrameBuilder.this.roundCorners(amount); return this; }
        public Frame roundCorners(double amount,int[] corners) { ScrollingFrameBuilder.this.roundCorners(amount,corners); return this; }
        public Frame setVisible(boolean enabled) { visible=enabled; return this; }
        public int getX() { return x; }
        public int getY() { return y; }
        public int getWidth() { return width; }
        public int getHeight() { return height; }
    }

    /** Uses the same scrollbar controls as a built scrolling frame. */
    public final class ScrollBar {
        public ScrollBar setColor(int color,int alpha) { scrollColor(color,alpha); return this; }
        public ScrollBar setWidth(int width) { scrollThickness(width); return this; }
        public ScrollBar offset(int x,int y) { offsetX=x; offsetY=y; return this; }
        public ScrollBar setFillColor(int color,int alpha) { ScrollingFrame.alpha(alpha); fillColor=color; fillAlpha=alpha; return this; }
        public ScrollBar addSeparator(int color,int alpha,int thickness) {
            ScrollingFrame.alpha(alpha); SurfaceBorder.validateThickness(thickness);
            separator=true; separatorColor=color; separatorAlpha=alpha; separatorThickness=thickness; return this;
        }
        public ScrollBar roundCorners() { autoRoundThumb=true; return this; }
        public ScrollBar roundCorners(double amount) { RoundedRects.validate(amount); thumbRadius=amount; autoRoundThumb=false; return this; }
        public ScrollBar roundConcer() { return roundCorners(); }
        public ScrollBar roundConcer(double amount) { return roundCorners(amount); }
        public ScrollBar flipPosition() { left=!left; return this; }
        public String getPosition() { return left ? "left":"right"; }
        public int getWidth() { return scrollWidth; }
    }
}
