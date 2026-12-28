package com.synapmc;

import java.lang.reflect.*;
import java.util.*;

/** Pixel strips rendered by the core preserve its GUI and world rendering pipelines. */
public final class RoundedRects {
    public record Span(int x1,int y1,int x2,int y2) {}
    private RoundedRects() {}
    public static void validate(double radius) { if (!Double.isFinite(radius) || radius<0) throw new IllegalArgumentException("Corner radius must be finite and nonnegative"); }
    /** Clockwise corner IDs: top-left, top-right, bottom-right, bottom-left. */
    public static int cornerMask(int[] corners) {
        if (corners==null) return 15;
        int mask=0;
        for (int corner:corners) {
            if (corner<1 || corner>4) throw new IllegalArgumentException("Corner IDs must be integers from 1 to 4");
            mask|=1<<(corner-1);
        }
        return mask;
    }
    public static int[] cornerIds(int mask) {
        return java.util.stream.IntStream.rangeClosed(1,4).filter(id->(mask&(1<<(id-1)))!=0).toArray();
    }
    public static List<Span> spans(int x1,int y1,int x2,int y2,double radius) {
        return spans(x1,y1,x2,y2,radius,15);
    }
    public static List<Span> spans(int x1,int y1,int x2,int y2,double radius,int corners) {
        int left=Math.min(x1,x2),top=Math.min(y1,y2),width=Math.abs(x2-x1),height=Math.abs(y2-y1);
        double r=Math.min(radius,Math.min(width,height)/2d);
        List<Span> result=new ArrayList<>();
        for (int y=0;y<height;y++) {
            int a=left+inset(y,height,r,corners,true),b=left+width-inset(y,height,r,corners,false);
            if (a>=b) continue;
            if (!result.isEmpty()) {
                Span previous=result.get(result.size()-1);
                if (previous.x1==a && previous.x2==b && previous.y2==top+y) { result.set(result.size()-1,new Span(a,previous.y1,b,top+y+1)); continue; }
            }
            result.add(new Span(a,top+y,b,top+y+1));
        }
        return result;
    }
    private static int inset(int row,int height,double radius,int corners,boolean left) {
        boolean top=row<height/2d;
        int corner=left ? (top ? 1:8):(top ? 2:4);
        if ((corners&corner)==0) return 0;
        double dy=Math.max(0,radius-(top ? row+.5:height-row-.5));
        return dy==0 ? 0:Math.max(0,(int)Math.ceil(radius-Math.sqrt(Math.max(0,radius*radius-dy*dy))-.5));
    }
    public static List<Span> outlineSpans(int x1,int y1,int x2,int y2,double radius,double thickness) {
        return outlineSpans(x1,y1,x2,y2,radius,thickness,15);
    }
    public static List<Span> outlineSpans(int x1,int y1,int x2,int y2,double radius,double thickness,int corners) {
        int left=Math.min(x1,x2),right=Math.max(x1,x2),top=Math.min(y1,y2),bottom=Math.max(y1,y2);
        int width=right-left,height=bottom-top,t=Math.max(1,(int)Math.round(thickness));
        double r=Math.min(radius,Math.min(width,height)/2d),innerR=Math.max(0,r-t);
        List<Span> result=new ArrayList<>();
        for (int y=0;y<height;y++) {
            int a=left+inset(y,height,r,corners,true),b=right-inset(y,height,r,corners,false);
            if (a>=b) continue;
            if (y<t || y>=height-t || width<=2*t || height<=2*t) result.add(new Span(a,top+y,b,top+y+1));
            else {
                int innerLeft=t+inset(y-t,height-2*t,innerR,corners,true);
                int innerRight=t+inset(y-t,height-2*t,innerR,corners,false);
                if (a<left+innerLeft) result.add(new Span(a,top+y,Math.min(b,left+innerLeft),top+y+1));
                if (right-innerRight<b) result.add(new Span(Math.max(a,right-innerRight),top+y,b,top+y+1));
            }
        }
        return result;
    }
    public static void outline(Object context,Object owner,int x1,int y1,int x2,int y2,double radius,double thickness,int color) {
        outline(context,owner,x1,y1,x2,y2,radius,thickness,color,15);
    }
    public static void outline(Object context,Object owner,int x1,int y1,int x2,int y2,double radius,double thickness,int color,int corners) {
        for (Span span:outlineSpans(x1,y1,x2,y2,radius,thickness,corners)) GuiPaint.fill(context,owner,span.x1,span.y1,span.x2,span.y2,color);
    }
    public static void fill(Object context,Object owner,int x1,int y1,int x2,int y2,double radius,int color) {
        for (Span span:spans(x1,y1,x2,y2,radius)) GuiPaint.fill(context,owner,span.x1,span.y1,span.x2,span.y2,color);
    }
    /** Called only for opted-in rectangles; clones retain their native zero-radius path. */
    public static boolean render(Object rect,String method,Object[] args) {
        if (!(rect instanceof RoundedRectAccess access) || access.synapmc$getCornerRadius()<=0) return false;
        int x1=number(rect,"x1"),y1=number(rect,"y1"),x2=number(rect,"x2"),y2=number(rect,"y2");
        double radius=access.synapmc$getCornerRadius();
        int corners=access.synapmc$getRoundedCorners();
        double rotation=((Number)ScriptApiAccess.field(rect,"rotation")).doubleValue();
        boolean center=Boolean.TRUE.equals(ScriptApiAccess.field(rect,"rotateCenter"));
        try (GuiTransforms pose=new GuiTransforms(args[0])) {
            pose.rotate(rotation,center ? (x1+x2)/2d:x1,center ? (y1+y2)/2d:y1);
            for (Span span:spans(x1,y1,x2,y2,radius,corners)) drawStrip(rect,span,number(rect,"color"),method,args);
            List<BoxBorder> borders=access.synapmc$getBorders();
            if (borders!=null) for (BoxBorder border:borders) {
                for (Span span:outlineSpans(x1,y1,x2,y2,radius,border.thickness(),corners)) drawStrip(rect,span,border.color(),method,args);
            }
        }
        return true;
    }
    private static Object createStrip(Object rect) {
        try {
            Object strip=rect.getClass().getConstructor(int.class,int.class,int.class,int.class,int.class,float.class,int.class)
                .newInstance(0,0,0,0,0,0f,number(rect,"zIndex"));
            Object parent=ScriptApiAccess.field(rect,"parent");
            if (parent!=null) ScriptApiAccess.call(strip,new String[]{"setParent"},parent);
            return strip;
        } catch (ReflectiveOperationException error) { throw new IllegalStateException("Cannot create rounded rectangle strip",error); }
    }
    static void drawStrip(Object rect,Span span,int color,String method,Object[] args) {
        // Deferred 3D submissions capture this object; each strip must retain its own bounds.
        Object strip=createStrip(rect);
        ScriptApiAccess.call(strip,new String[]{"setPos"},span.x1,span.y1,span.x2,span.y2);
        // Preserve zero-alpha colors; some native setColor overloads force alpha to 255.
        ScriptApiAccess.call(strip,new String[]{"setColor"},color&0xffffff,(color>>>24)&255);
        GuiTransforms.invoke(strip,new String[]{method},args);
    }
    private static int number(Object owner,String name) { return ((Number)ScriptApiAccess.field(owner,name)).intValue(); }
}
