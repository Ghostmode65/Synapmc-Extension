package com.synapmc;

import java.util.*;
import org.joml.Matrix3x2d;
import org.joml.Vector2d;

/** Crosshair input for rendered scrolling frames on registered world surfaces. */
public final class SurfaceScrollInput {
    private record Hit(ScrollingFrame frame,Vector2d point,Object surface,double distance) {}
    private static final Map<ScrollingFrame,Long> rendered=new WeakHashMap<>();
    private static ScrollingFrame dragging;
    private static Object dragSurface;
    private static String dragCore;
    private static double grab;
    private static long heldWindow;
    private static boolean held;
    private SurfaceScrollInput() {}
    static void rendered(ScrollingFrame frame) { rendered.put(frame,System.nanoTime()); }
    static void forget(ScrollingFrame frame) { rendered.remove(frame); if (dragging==frame) dragging=null; }
    private static boolean gameplay(Object mouse) {
        return ScriptApiAccess.screen()==null && Boolean.TRUE.equals(ScriptApiAccess.call(mouse,new String[]{"isMouseGrabbed","isCursorLocked","method_1613"}));
    }
    public static boolean wheel(Object mouse,long window,double amount,String core) {
        if (!KeybindButtons.activeWindow(window) || !Double.isFinite(amount) || amount==0 || !gameplay(mouse)) return false;
        Hit hit=pick(core,null,null);
        if (hit==null) return false;
        hit.frame.setScroll(hit.frame.getScroll()-amount*16); return true;
    }
    public static boolean button(Object mouse,long window,int button,int action,String core) {
        if (button!=1 || !KeybindButtons.activeWindow(window)) return false;
        if (held && heldWindow==window) {
            if (action==0) { held=false; dragging=null; dragSurface=null; dragCore=null; }
            return true;
        }
        if (action!=1 || !gameplay(mouse)) return false;
        Hit hit=pick(core,null,null);
        if (hit==null || !hit.frame.onBar(hit.point.x,hit.point.y)) return false;
        dragging=hit.frame; dragSurface=hit.surface; dragCore=core; heldWindow=window; held=true;
        double y=hit.point.y-dragging.barTop();
        grab=y>=dragging.thumbTop() && y<dragging.thumbTop()+dragging.thumbHeight() ? y-dragging.thumbTop():dragging.thumbHeight()/2;
        dragging.dragTo(y-grab); return true;
    }
    static void updateDrag() {
        if (dragging==null) return;
        if (ScriptApiAccess.screen()!=null) { dragging=null; return; }
        Object mouse=ScriptApiAccess.field(ScriptApiAccess.client(),"mouseHandler","mouse","field_1729");
        if (mouse!=null && !gameplay(mouse)) { dragging=null; return; }
        Hit hit=pick(dragCore,dragging,dragSurface);
        if (hit==null) { dragging=null; return; }
        dragging.dragTo(hit.point.y-dragging.barTop()-grab);
    }
    private static Hit pick(String core,ScrollingFrame capture,Object capturedSurface) {
        DrawTextClicks.Ray ray=DrawTextClicks.cameraRay();
        if (ray==null) return null;
        Object client=ScriptApiAccess.client(); float delta=DrawTextClicks.tickDelta(client);
        Hit nearest=null;
        for (Object draw:DrawTextClicks.registered(core,"renders")) {
            if (!DrawTextHits.visible(draw)) continue;
            Object surfaces=ScriptApiAccess.call(draw,new String[]{"getDraw2Ds"});
            if (!(surfaces instanceof Collection<?> collection)) continue;
            for (Object surface:collection) {
                if (capture!=null && surface!=capturedSurface || !DrawTextHits.visible(surface)) continue;
                DrawTextHits.HitPoint point=DrawTextHits.intersect(SurfaceTransforms.hitMatrix(surface,delta),ray.origin(),ray.direction(),Boolean.TRUE.equals(ScriptApiAccess.field(surface,"renderBack")));
                if (point==null || nearest!=null && point.distance()>=nearest.distance()) continue;
                if (Boolean.TRUE.equals(ScriptApiAccess.field(surface,"cull")) && DrawTextClicks.occluded(client,ray.origin(),ray.direction(),point.distance())) continue;
                Hit hit=search(surface,new Vector2d(point.x(),point.y()),capture,surface,point.distance(),Collections.newSetFromMap(new IdentityHashMap<>()));
                if (hit!=null) nearest=hit;
            }
        }
        return nearest;
    }
    private static Hit search(Object draw,Vector2d point,ScrollingFrame capture,Object surface,double distance,Set<Object> ancestors) {
        if (!DrawTextHits.visible(draw) || !ancestors.add(draw)) return null;
        try {
            List<Object> elements=DrawTextHits.elements(draw);
            for (int i=elements.size()-1;i>=0;i--) {
                Object element=elements.get(i);
                if (element instanceof ScrollElementAccess access) {
                    ScrollingFrame frame=access.synapmc$frame();
                    if (!frame.isVisible() || !DrawTextHits.visible(frame.getCanvas())) continue;
                    Vector2d local=new Vector2d(point).sub(frame.getFrame().getX(),frame.getFrame().getY());
                    Long time=rendered.get(frame);
                    boolean recent=time!=null && System.nanoTime()-time<250_000_000L;
                    if (capture==frame) return recent ? new Hit(frame,local,surface,distance):null;
                    if (capture==null && recent && frame.onBar(local.x,local.y)) return new Hit(frame,local,surface,distance);
                    Vector2d content=frame.contentAt(point.x,point.y);
                    if (capture!=null || content!=null) {
                        if (content==null) content=new Vector2d(local.x-frame.contentOffset(),local.y+frame.getScroll());
                        Hit nested=search(frame.getCanvas(),content,capture,surface,distance,ancestors);
                        if (nested!=null) return nested;
                    }
                    if (capture==null && recent && frame.maxScroll()>0 && frame.contains(local.x,local.y)) return new Hit(frame,local,surface,distance);
                } else {
                    Object nested=ScriptApiAccess.field(element,"draw2D");
                    if (nested==null) continue;
                    Matrix3x2d matrix=DrawTextHits.elementMatrix(element,true);
                    if (matrix==null) continue;
                    Hit hit=search(nested,matrix.invert().transformPosition(point,new Vector2d()),capture,surface,distance,ancestors);
                    if (hit!=null) return hit;
                }
            }
            return null;
        } finally { ancestors.remove(draw); }
    }
}
