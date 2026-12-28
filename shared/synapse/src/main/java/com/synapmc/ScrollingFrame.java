package com.synapmc;

import java.lang.reflect.*;
import java.util.*;
import org.joml.Matrix3x2d;

/** Owns a native Draw2D canvas and one parent render element. Coordinates are canvas pixels. */
public final class ScrollingFrame {
    private final Object parent,canvas,element,background;
    private final Frame frame=new Frame();
    private final ScrollBar bar=new ScrollBar();
    private final ScrollWidgets widgets=new ScrollWidgets(this);
    private int x,y,width,height,canvasHeight,zIndex;
    private double scroll;
    private long widgetLayoutVersion;
    private boolean visible=true,border;
    private int borderColor=0xffffffff,borderWidth=1;

    ScrollingFrame(Object parent,int x,int y,int width,int height,int color,int alpha,int zIndex) {
        size(width,height); alpha(alpha);
        this.parent=parent; this.x=x; this.y=y; this.width=width; this.height=height;
        canvasHeight=height; this.zIndex=zIndex;
        try {
            ClassLoader loader=parent.getClass().getClassLoader();
            String core=parent.getClass().getName().startsWith("com.jsmacrosce") ? "com.jsmacrosce.jsmacros":"xyz.wagyourtail.jsmacros";
            // Screens supplied by other mods can inherit the core's interfaces.
            if (isCommunity(parent.getClass())) core="com.jsmacrosce.jsmacros";
            Class<?> draw=load(loader,core+".client.api.classes.render.Draw2D",core+".client.api.classes.Draw2D");
            canvas=draw.getConstructor().newInstance();
            ((ScrollCanvasAccess)canvas).synapmc$setScrollingFrame(this);
            ScriptApiAccess.call(canvas,new String[]{"setZIndex"},zIndex);
            background=ScriptApiAccess.call(canvas,new String[]{"addRect"},0,0,width,height,color,alpha);
            ScriptApiAccess.call(canvas,new String[]{"removeElement"},background);
            Class<?> api=load(loader,core+".client.api.classes.render.components.RenderElement",core+".client.api.sharedclasses.RenderCommon$RenderElement");
            element=createElement(api,loader);
        } catch (ReflectiveOperationException error) { throw new IllegalStateException("Cannot create scrolling Draw2D",error); }
    }
    private Object createElement(Class<?> api,ClassLoader loader) {
        return Proxy.newProxyInstance(loader,new Class<?>[]{api,ScrollElementAccess.class},(proxy,method,args)-> {
            switch (method.getName()) {
                case "synapmc$frame": return this;
                case "render3D": render3D(args); return null;
                case "extractRenderState": case "method_25394": case "render":
                    render(args[0],((Number)args[1]).intValue(),((Number)args[2]).intValue(),((Number)args[3]).floatValue());
                    return null;
                case "getZIndex": return zIndex;
                case "setParent": return proxy;
                case "compareTo": case "compareToSame": return Integer.compare(zIndex,DrawTextHits.zIndex(args[0]));
                case "equals": return proxy==args[0];
                case "hashCode": return System.identityHashCode(proxy);
                case "toString": return "SynapMc scrolling frame";
                default:
                    if (method.isDefault()) return InvocationHandler.invokeDefault(proxy,method,args);
                    throw new UnsupportedOperationException(method.toString());
            }
        });
    }
    private static boolean isCommunity(Class<?> type) {
        if (type==null) return false;
        if (type.getName().startsWith("com.jsmacrosce.")) return true;
        for (Class<?> api:type.getInterfaces()) if (isCommunity(api)) return true;
        return isCommunity(type.getSuperclass());
    }
    private static Class<?> load(ClassLoader loader,String... names) throws ClassNotFoundException {
        for (String name:names) try { return Class.forName(name,true,loader); } catch (ClassNotFoundException ignored) {}
        throw new ClassNotFoundException(names[0]);
    }
    public static void size(int width,int height) { if (width<=0 || height<=0) throw new IllegalArgumentException("Frame dimensions must be positive"); }
    public static void canvas(int height) { if (height<0) throw new IllegalArgumentException("Canvas height must not be negative"); }
    public static void alpha(int alpha) { if (alpha<0 || alpha>255) throw new IllegalArgumentException("Alpha must be between 0 and 255"); }
    public Object getCanvas() { return canvas; }
    boolean isVisible() { return visible; }
    public Object getElement() { return element; }
    public void setZIndex(int value) { zIndex=value; }
    public Frame getFrame() { return frame; }
    public ScrollBar getScrollBar() { return bar; }
    public ScrollWidgets getWidgets() { return widgets; }
    Object widgetScreen() {
        Object root=parent;
        while (root instanceof ScrollCanvasAccess access && access.synapmc$getScrollingFrame()!=null)
            root=access.synapmc$getScrollingFrame().parent;
        for (Method method:root.getClass().getMethods())
            if (method.getName().equals("addButton") && method.getDeclaringClass()!=ScrollCanvasAccess.class) return root;
        throw new IllegalStateException("Native scrolling widgets require a screen parent");
    }
    boolean attached() {
        if (!visible || !DrawTextHits.visible(canvas) || !DrawTextHits.visible(parent)
                || !DrawTextHits.elements(parent).contains(element)) return false;
        return !(parent instanceof ScrollCanvasAccess access) || access.synapmc$getScrollingFrame()==null
            || access.synapmc$getScrollingFrame().attached();
    }
    long widgetLayoutVersion() {
        return widgetLayoutVersion+(parent instanceof ScrollCanvasAccess access && access.synapmc$getScrollingFrame()!=null
            ? access.synapmc$getScrollingFrame().widgetLayoutVersion():0);
    }
    public int getCanvasSize() { return canvasHeight; }
    public int contentWidth() { return Math.max(0,width-(maxScroll()>0 ? Math.min(width,bar.width):0)); }
    int contentOffset() { return bar.left && maxScroll()>0 ? barWidth():0; }
    public void setCanvasSize(int height) {
        canvas(height); if (canvasHeight!=height) widgetLayoutVersion++;
        canvasHeight=height; setScroll(scroll);
    }
    public double maxScroll() { return Math.max(0,(double)canvasHeight-height); }
    public double getScroll() { return scroll; }
    public void setScroll(double offset) {
        if (!Double.isFinite(offset)) throw new IllegalArgumentException("Scroll offset must be finite");
        double next=Math.max(0,Math.min(maxScroll(),offset));
        if (scroll!=next) widgetLayoutVersion++;
        scroll=next;
    }
    public void add() { ScriptApiAccess.call(parent,new String[]{"reAddElement"},element); }
    public void remove() {
        ScriptApiAccess.call(parent,new String[]{"removeElement"},element);
        ScrollInput.forget(this);
        ScrollWidgetInput.forget(this);
    }
    public boolean contains(double localX,double localY) { return visible && DrawTextHits.visible(canvas) && DrawTextHits.visible(parent) && localX>=0 && localY>=0 && localX<width && localY<height; }
    public double thumbHeight() { return maxScroll()==0 ? height:Math.min(height,Math.max(8,(double)height*height/canvasHeight)); }
    public double thumbTop() { return maxScroll()==0 ? 0:scroll/maxScroll()*(height-thumbHeight()); }
    public int barWidth() { return Math.min(width,bar.width); }
    public int barLeft() { return (bar.left ? 0:width-barWidth())+bar.offsetX; }
    public int barTop() { return bar.offsetY; }
    public boolean onBar(double localX,double localY) {
        return visible && DrawTextHits.visible(canvas) && DrawTextHits.visible(parent) && maxScroll()>0
            && localX>=barLeft() && localX<barLeft()+barWidth() && localY>=barTop() && localY<barTop()+height;
    }
    public void dragTo(double top) { if (height>thumbHeight()) setScroll(top/(height-thumbHeight())*maxScroll()); }

    private void render(Object context,int mouseX,int mouseY,float delta) {
        if (!visible || !DrawTextHits.visible(canvas)) return;
        try (GuiTransforms pose=new GuiTransforms(context)) {
            pose.translate(x,y);
            Matrix3x2d matrix=pose.matrix();
            ScrollInput.rendered(this,matrix);
            ScriptApiAccess.call(background,new String[]{"setPos"},0,0,width,height);
            renderElement(background,context,mouseX,mouseY,delta);
            try (GuiClip clip=new GuiClip(context,matrix,bar.left && maxScroll()>0 ? Math.min(width,bar.width):0,0,contentWidth(),height);
                 GuiTransforms content=new GuiTransforms(context)) {
                content.translate(bar.left && maxScroll()>0 ? Math.min(width,bar.width):0,-scroll);
                GuiTransforms.invoke(canvas,new String[]{"render"},context);
                widgets.render(context,matrix,delta);
            }
            paintScrollBar(context,matrix);
            RoundedRectAccess rounded=(RoundedRectAccess)background;
            if (border) RoundedRects.outline(context,background,0,0,width,height,rounded.synapmc$getCornerRadius(),borderWidth,borderColor,rounded.synapmc$getRoundedCorners());
        }
    }
    private void paintScrollBar(Object context,Matrix3x2d matrix) {
        if (maxScroll()<=0) return;
        ScrollInput.rendered(this,matrix,true);
        int left=barLeft(),top=barTop(),right=left+barWidth();
        if ((bar.fillColor>>>24)!=0) GuiPaint.fill(context,background,left,top,right,top+height,bar.fillColor);
        int thumbY=top+(int)Math.round(thumbTop()),bottom=top+Math.min(height,(int)Math.round(thumbTop()+thumbHeight()));
        double radius=bar.autoRound ? barWidth()/2d:bar.radius;
        RoundedRects.fill(context,background,left,thumbY,right,bottom,radius,bar.color);
        if (bar.separator) {
            int edge=bar.left ? right:left-bar.separatorThickness;
            GuiPaint.fill(context,background,edge,top,edge+bar.separatorThickness,top+height,bar.separatorColor);
        }
    }
    private void render3D(Object[] original) {
        if (!visible || !DrawTextHits.visible(canvas)) return;
        if (original.length!=5) throw new IllegalStateException("3D scrolling frames require the buffered surface API (JsMacros 1.8.4 or newer)");
        SurfaceScrollInput.rendered(this);
        SurfaceScrollInput.updateDrag();
        Object[] args=original.clone();
        boolean buffered=!(args[1] instanceof Number);
        // A provider acquires the current scope for each buffer. Deferred nodes capture it on submission.
        if (buffered) args[1]=SurfaceClip.provider(args[1]);
        double step=depthStep();
        try (GuiTransforms pose=new GuiTransforms(args[0])) {
            pose.translate(x,y);
            ScriptApiAccess.call(background,new String[]{"setPos"},0,0,width,height);
            GuiTransforms.invoke(background,new String[]{"render3D"},args);
            SurfaceClip.flush();
            int offset=bar.left && maxScroll()>0 ? barWidth():0;
            try (SurfaceClip clip=SurfaceClip.rectangle(pose.matrix4(),offset,0,contentWidth(),height);
                 GuiTransforms content=new GuiTransforms(args[0])) {
                content.translate(offset,-scroll,step);
                renderCanvas3D(canvas,args,step,Collections.newSetFromMap(new IdentityHashMap<>()));
            }
            try (GuiTransforms chrome=new GuiTransforms(args[0])) {
                double highest=DrawTextHits.elements(canvas).stream().mapToInt(DrawTextHits::zIndex).max().orElse(0);
                chrome.translate(0,0,step*(Math.max(0,highest)+2));
                if (maxScroll()>0) {
                    int left=barLeft(),top=barTop(),right=left+barWidth();
                    strip3D(new RoundedRects.Span(left,top,right,top+height),bar.fillColor,args);
                    int thumbY=top+(int)Math.round(thumbTop()),bottom=top+Math.min(height,(int)Math.round(thumbTop()+thumbHeight()));
                    for (RoundedRects.Span span:RoundedRects.spans(left,thumbY,right,bottom,bar.autoRound ? barWidth()/2d:bar.radius)) strip3D(span,bar.color,args);
                    if (bar.separator) {
                        int edge=bar.left ? right:left-bar.separatorThickness;
                        strip3D(new RoundedRects.Span(edge,top,edge+bar.separatorThickness,top+height),bar.separatorColor,args);
                    }
                }
                RoundedRectAccess rounded=(RoundedRectAccess)background;
                if (border) for (RoundedRects.Span span:RoundedRects.outlineSpans(0,0,width,height,rounded.synapmc$getCornerRadius(),borderWidth,rounded.synapmc$getRoundedCorners())) strip3D(span,borderColor,args);
                SurfaceClip.flush();
            }
        }
    }
    private void strip3D(RoundedRects.Span span,int color,Object[] args) {
        if ((color>>>24)!=0) RoundedRects.drawStrip(background,span,color,"render3D",args);
    }
    private double depthStep() {
        Object scale=ScriptApiAccess.field(parent,"scale"),z=ScriptApiAccess.field(parent,"zIndexScale");
        if (scale instanceof Number s && z instanceof Number n && s.doubleValue()!=0) return n.doubleValue()/s.doubleValue();
        if (parent instanceof ScrollCanvasAccess access && access.synapmc$getScrollingFrame()!=null) return access.synapmc$getScrollingFrame().depthStep();
        return .001;
    }
    private static void renderCanvas3D(Object draw,Object[] args,double step,Set<Object> ancestors) {
        if (!DrawTextHits.visible(draw) || !ancestors.add(draw)) return;
        try {
            for (Object child:DrawTextHits.elements(draw)) try (GuiTransforms pose=new GuiTransforms(args[0])) {
                pose.translate(0,0,step*DrawTextHits.zIndex(child));
                Object nested=ScriptApiAccess.field(child,"draw2D");
                if (nested==null) GuiTransforms.invoke(child,new String[]{"render3D"},args);
                else {
                    org.joml.Matrix3x2d matrix=DrawTextHits.elementMatrix(child,true);
                    if (matrix==null) continue;
                    double scale=Math.hypot(matrix.m00(),matrix.m01());
                    pose.translate(matrix.m20(),matrix.m21());
                    pose.rotate(Math.toDegrees(Math.atan2(matrix.m01(),matrix.m00())),0,0);
                    pose.scale(scale);
                    renderCanvas3D(nested,args,step,ancestors);
                }
                SurfaceClip.flush();
            }
        } finally { ancestors.remove(draw); }
    }
    public org.joml.Vector2d contentAt(double parentX,double parentY) {
        double localX=parentX-x,localY=parentY-y;
        int offset=bar.left && maxScroll()>0 ? Math.min(width,bar.width):0;
        return contains(localX,localY) && localX>=offset && localX<offset+contentWidth() ?
            new org.joml.Vector2d(localX-offset,localY+scroll):null;
    }
    private static void renderElement(Object element,Object context,int x,int y,float delta) {
        GuiTransforms.invoke(element,new String[]{"extractRenderState","method_25394","render"},context,x,y,delta);
    }
    public final class Frame implements LayoutElement {
        public Frame setPos(int newX,int newY) {
            if (x!=newX || y!=newY) widgetLayoutVersion++;
            x=newX; y=newY; return this;
        }
        public Frame setSize(int newWidth,int newHeight) {
            size(newWidth,newHeight); if (width!=newWidth || height!=newHeight) widgetLayoutVersion++;
            width=newWidth; height=newHeight; setScroll(scroll); return this;
        }
        public Frame setColor(int color,int alpha) { ScrollingFrame.alpha(alpha); ScriptApiAccess.call(background,new String[]{"setColor"},color,alpha); return this; }
        public Frame setBorder(boolean enabled,int color,int thickness) { SurfaceBorder.validateThickness(thickness); border=enabled; borderColor=0xff000000|(color&0xffffff); borderWidth=thickness; return this; }
        public Frame roundCorners(double amount) { ((RoundedRectAccess)background).roundCorners(amount); return this; }
        public Frame roundCorners(double amount,int[] corners) { ((RoundedRectAccess)background).roundCorners(amount,corners); return this; }
        public Frame setVisible(boolean enabled) { visible=enabled; if (!enabled) { ScrollInput.forget(ScrollingFrame.this); ScrollWidgetInput.forget(ScrollingFrame.this); } return this; }
        public int getX() { return x; }
        public int getY() { return y; }
        public int getWidth() { return width; }
        public int getHeight() { return height; }
        public int getParentWidth() { return UiLayout.size(parent,true); }
        public int getParentHeight() { return UiLayout.size(parent,false); }
    }
    public final class ScrollBar {
        private int color=0xffaaaaaa,width=4,fillColor,offsetX,offsetY,separatorColor,separatorThickness=1;
        private double radius;
        private boolean left,separator,autoRound;
        public ScrollBar setColor(int rgb,int alpha) { ScrollingFrame.alpha(alpha); color=(alpha<<24)|(rgb&0xffffff); return this; }
        public ScrollBar setWidth(int value) { size(value,1); if (width!=value) widgetLayoutVersion++; width=value; return this; }
        public ScrollBar offset(int x,int y) {
            offsetX=x; offsetY=y;
            ScrollInput.forget(ScrollingFrame.this);
            return this;
        }
        public ScrollBar setFillColor(int rgb,int alpha) { ScrollingFrame.alpha(alpha); fillColor=(alpha<<24)|(rgb&0xffffff); return this; }
        public ScrollBar addSeparator(int rgb,int alpha,int thickness) {
            ScrollingFrame.alpha(alpha); SurfaceBorder.validateThickness(thickness);
            separator=true; separatorColor=(alpha<<24)|(rgb&0xffffff); separatorThickness=thickness; return this;
        }
        public ScrollBar roundCorners() { autoRound=true; return this; }
        public ScrollBar roundCorners(double amount) { RoundedRects.validate(amount); radius=amount; autoRound=false; return this; }
        public ScrollBar roundConcer() { return roundCorners(); }
        public ScrollBar roundConcer(double amount) { return roundCorners(amount); }
        public ScrollBar flipPosition() { left=!left; widgetLayoutVersion++; return this; }
        public String getPosition() { return left ? "left":"right"; }
        public int getWidth() { return width; }
    }
}
