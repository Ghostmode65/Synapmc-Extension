package com.synapmc;

import java.lang.ref.WeakReference;
import java.util.*;
import org.joml.Matrix3x2d;
import org.joml.Vector2d;

/** GUI cursor input, with gameplay crosshair input delegated to world surfaces. */
public final class ScrollInput {
    private record Hit(WeakReference<ScrollingFrame> frame,Matrix3x2d inverse,long time,Object screen,double[] clip,boolean barOnly) {}
    private static final List<Hit> hits=new ArrayList<>();
    private static ScrollingFrame dragging;
    private static Matrix3x2d dragInverse;
    private static double grab;
    private ScrollInput() {}
    public static void rendered(ScrollingFrame frame,Matrix3x2d matrix) {
        rendered(frame,matrix,false);
    }
    public static void rendered(ScrollingFrame frame,Matrix3x2d matrix,boolean barOnly) {
        if (Math.abs(matrix.determinant())<1e-12) return;
        hits.removeIf(hit->hit.frame.get()==null || hit.frame.get()==frame && hit.barOnly==barOnly);
        double[] clip=GuiClip.currentBounds();
        hits.add(new Hit(new WeakReference<>(frame),new Matrix3x2d(matrix).invert(),System.nanoTime(),ScriptApiAccess.screen(),clip==null ? null:clip.clone(),barOnly));
    }
    public static void forget(ScrollingFrame frame) {
        SurfaceScrollInput.forget(frame);
        hits.removeIf(hit->hit.frame.get()==null || hit.frame.get()==frame);
        if (dragging==frame) dragging=null;
    }
    public static Vector2d cursor() {
        Object mouse=ScriptApiAccess.field(ScriptApiAccess.client(),"mouseHandler","mouse","field_1729");
        return mouse==null ? null:cursor(mouse);
    }
    static Vector2d cursor(Object mouse) {
        if (Boolean.TRUE.equals(ScriptApiAccess.call(mouse,new String[]{"isMouseGrabbed","isCursorLocked","method_1613"}))) return null;
        Object window=ScriptApiAccess.call(ScriptApiAccess.client(),new String[]{"getWindow","method_22683"});
        Object sx=ScriptApiAccess.call(mouse,new String[]{"getScaledXPos","method_68879"},window),sy=ScriptApiAccess.call(mouse,new String[]{"getScaledYPos","method_68883"},window);
        if (sx instanceof Number x && sy instanceof Number y) return new Vector2d(x.doubleValue(),y.doubleValue());
        double width=num(window,"getGuiScaledWidth","getScaledWidth","method_4486"),height=num(window,"getGuiScaledHeight","getScaledHeight","method_4502");
        double pixelsX=num(window,"getScreenWidth","getWidth","method_4480"),pixelsY=num(window,"getScreenHeight","getHeight","method_4507");
        if (pixelsX<=0 || pixelsY<=0) return null;
        return new Vector2d(num(mouse,"xpos","getX","method_1603")*width/pixelsX,num(mouse,"ypos","getY","method_1604")*height/pixelsY);
    }
    private static double num(Object owner,String... names) { Object value=ScriptApiAccess.call(owner,names); return value instanceof Number number ? number.doubleValue():0; }
    private static Hit pick(Vector2d mouse) {
        Object screen=ScriptApiAccess.screen(); long now=System.nanoTime();
        hits.removeIf(hit->hit.frame.get()==null || now-hit.time>250_000_000L || hit.screen!=screen);
        for (int i=hits.size()-1;i>=0;i--) {
            Hit hit=hits.get(i); ScrollingFrame frame=hit.frame.get();
            if (hit.clip!=null && (mouse.x<hit.clip[0] || mouse.y<hit.clip[1] || mouse.x>=hit.clip[2] || mouse.y>=hit.clip[3])) continue;
            Vector2d local=hit.inverse.transformPosition(mouse,new Vector2d());
            if (frame!=null && frame.maxScroll()>0 && (hit.barOnly ? frame.onBar(local.x,local.y):frame.contains(local.x,local.y))) return hit;
        }
        return null;
    }
    public static boolean wheel(Object mouse,long window,double amount) {
        if (!KeybindButtons.activeWindow(window) || !Double.isFinite(amount) || amount==0) return false;
        Vector2d cursor=cursor(mouse); if (cursor==null) return false;
        Hit hit=pick(cursor); if (hit==null) return false;
        ScrollingFrame frame=hit.frame.get(); if (frame==null) return false;
        frame.setScroll(frame.getScroll()-amount*16); return true;
    }
    public static boolean wheel(Object mouse,long window,double amount,String core) {
        return wheel(mouse,window,amount) || SurfaceScrollInput.wheel(mouse,window,amount,core);
    }
    public static boolean button(Object mouse,long window,int button,int action,String core) {
        return button(mouse,window,button,action) || SurfaceScrollInput.button(mouse,window,button,action,core);
    }
    public static boolean button(Object mouse,long window,int button,int action) {
        if (!KeybindButtons.activeWindow(window) || button!=0) return false;
        if (dragging!=null && action==0) { dragging=null; return true; }
        if (action!=1) return false;
        Vector2d cursor=cursor(mouse); if (cursor==null) return false;
        Hit hit=pick(cursor); if (hit==null) return false;
        ScrollingFrame frame=hit.frame.get(); if (frame==null) return false;
        Vector2d local=hit.inverse.transformPosition(cursor,new Vector2d());
        if (!hit.barOnly || !frame.onBar(local.x,local.y)) return false;
        double y=local.y-frame.barTop();
        grab=y>=frame.thumbTop() && y<frame.thumbTop()+frame.thumbHeight() ? y-frame.thumbTop():frame.thumbHeight()/2;
        dragging=frame; dragInverse=hit.inverse; frame.dragTo(y-grab); return true;
    }
    public static void move(Object mouse,long window) {
        if (KeybindButtons.activeWindow(window)) SurfaceScrollInput.updateDrag();
        if (dragging==null || !KeybindButtons.activeWindow(window)) return;
        Vector2d cursor=cursor(mouse);
        if (cursor==null || hits.stream().noneMatch(hit->hit.frame.get()==dragging && hit.screen==ScriptApiAccess.screen() && System.nanoTime()-hit.time<250_000_000L)) { dragging=null; return; }
        Vector2d local=dragInverse.transformPosition(cursor,new Vector2d()); dragging.dragTo(local.y-dragging.barTop()-grab);
    }
}
