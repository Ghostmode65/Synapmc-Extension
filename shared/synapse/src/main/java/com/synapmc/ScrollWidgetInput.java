package com.synapmc;

import java.lang.ref.WeakReference;
import java.util.*;
import org.joml.Matrix3x2d;
import org.joml.Vector2d;

/** Routes screen input to native widgets through the viewport transform and ancestor clips. */
public final class ScrollWidgetInput {
    private record Hit(WeakReference<ScrollingFrame> frame,WeakReference<Object> screen,Matrix3x2d matrix,double[] clip,long version,long time) {}
    private record Press(long window,int button) {}
    private record Stroke(long window,int key,int scan) {}
    private record Focus(Hit hit,Object helper) {}
    private static final List<Hit> hits=new ArrayList<>();
    private static final Set<Press> swallowed=new HashSet<>();
    private static final Set<Stroke> keys=new HashSet<>();
    private static Focus focus,capture;
    private static Press capturePress;
    private static Vector2d previous;
    private ScrollWidgetInput() {}

    public static void rendered(ScrollingFrame frame,Matrix3x2d matrix) {
        if (Math.abs(matrix.determinant())<1e-12) return;
        hits.removeIf(hit->hit.frame.get()==null || hit.frame.get()==frame);
        double[] clip=GuiClip.currentBounds();
        Hit hit=new Hit(new WeakReference<>(frame),new WeakReference<>(frame.widgetScreen()),
            new Matrix3x2d(matrix),clip==null ? null:clip.clone(),frame.widgetLayoutVersion(),System.nanoTime());
        hits.add(hit);
        if (focus!=null && focus.hit.frame.get()==frame) focus=new Focus(hit,focus.helper);
        if (capture!=null && capture.hit.frame.get()==frame) capture=new Focus(hit,capture.helper);
    }
    private static boolean live(Hit hit) {
        ScrollingFrame frame=hit.frame.get();
        return frame!=null && hit.screen.get()!=null && hit.screen.get()==ScriptApiAccess.screen()
            && System.nanoTime()-hit.time<250_000_000L && frame.widgetLayoutVersion()==hit.version && frame.attached();
    }
    private static Vector2d content(ScrollingFrame frame,Matrix3x2d matrix,Vector2d mouse) {
        Vector2d point=new Matrix3x2d(matrix).invert().transformPosition(mouse,new Vector2d());
        point.x-=frame.contentOffset(); point.y+=frame.getScroll(); return point;
    }
    static Vector2d local(ScrollingFrame frame,Matrix3x2d matrix,Vector2d mouse) {
        double[] clip=GuiClip.currentBounds();
        if (!inClip(clip,mouse)) return null;
        Vector2d point=new Matrix3x2d(matrix).invert().transformPosition(mouse,new Vector2d());
        if (!frame.contains(point.x,point.y) || point.x<frame.contentOffset()
                || point.x>=frame.contentOffset()+frame.contentWidth()) return null;
        return content(frame,matrix,mouse);
    }
    private static boolean inClip(double[] clip,Vector2d mouse) {
        return clip==null || mouse.x>=clip[0] && mouse.y>=clip[1] && mouse.x<clip[2] && mouse.y<clip[3];
    }
    private static boolean valid(Focus target,boolean clipped) {
        if (target==null || !live(target.hit)) return false;
        ScrollingFrame frame=target.hit.frame.get();
        if (!frame.getWidgets().contains(target.helper) || !ScrollWidgets.usable(target.helper)) return false;
        if (!clipped) return true;
        double x=UiLayout.start(target.helper,true),y=UiLayout.start(target.helper,false);
        double width=UiLayout.size(target.helper,true),height=UiLayout.size(target.helper,false);
        if (x+width<=0 || x>=frame.contentWidth() || y+height<=frame.getScroll()
                || y>=frame.getScroll()+frame.getFrame().getHeight()) return false;
        if (target.hit.clip==null) return true;
        Matrix3x2d matrix=new Matrix3x2d(target.hit.matrix).translate(frame.contentOffset(),-frame.getScroll());
        double minX=Double.POSITIVE_INFINITY,minY=minX,maxX=Double.NEGATIVE_INFINITY,maxY=maxX;
        for (Vector2d point:new Vector2d[]{new Vector2d(x,y),new Vector2d(x+width,y),new Vector2d(x,y+height),new Vector2d(x+width,y+height)}) {
            matrix.transformPosition(point); minX=Math.min(minX,point.x); minY=Math.min(minY,point.y);
            maxX=Math.max(maxX,point.x); maxY=Math.max(maxY,point.y);
        }
        return maxX>target.hit.clip[0] && maxY>target.hit.clip[1] && minX<target.hit.clip[2] && minY<target.hit.clip[3];
    }
    public static void clearFocus() {
        if (focus!=null) ScrollWidgets.focus(focus.helper,false);
        focus=null;
    }
    private static void focus(Focus target) {
        clearFocus(); focus=target;
        Object screen=ScriptApiAccess.screen();
        ScriptApiAccess.call(screen,new String[]{"setFocused","method_25395"},new Object[]{null});
        ScrollWidgets.focus(target.helper,true);
    }
    public static void removed(Object helper) {
        if (focus!=null && focus.helper==helper) clearFocus();
        if (capture!=null && capture.helper==helper) capture=null;
    }
    public static void forget(ScrollingFrame frame) {
        hits.removeIf(hit->hit.frame.get()==null || hit.frame.get()==frame);
        if (focus!=null && (focus.hit.frame.get()==frame || !valid(focus,false))) clearFocus();
        if (capture!=null && (capture.hit.frame.get()==frame || !valid(capture,false))) capture=null;
    }
    public static void screenChanged() { clearFocus(); capture=null; hits.clear(); }
    public static void tick() {
        hits.removeIf(hit->!live(hit));
        for (Hit hit:hits) hit.frame.get().getWidgets().tick();
        if (focus!=null && !valid(focus,true)) clearFocus();
    }

    public static boolean button(Object mouse,long window,int button,int action,int modifiers) {
        if (!KeybindButtons.activeWindow(window)) return false;
        Press press=new Press(window,button);
        if (swallowed.contains(press)) {
            if (action==0) {
                swallowed.remove(press);
                Focus target=press.equals(capturePress) ? capture:null;
                if (press.equals(capturePress)) { capture=null; capturePress=null; }
                Vector2d cursor=ScrollInput.cursor(mouse);
                if (target!=null && valid(target,false) && cursor!=null) {
                    Vector2d point=content(target.hit.frame.get(),target.hit.matrix,cursor);
                    ScrollWidgets.mouse(target.helper,"mouseReleased",point.x,point.y,button,modifiers,0,0);
                }
            }
            return true;
        }
        if (action!=1) return false;
        Vector2d cursor=ScrollInput.cursor(mouse);
        if (cursor==null || ScriptApiAccess.screen()==null) return false;
        hits.removeIf(hit->!live(hit));
        for (int i=hits.size()-1;i>=0;i--) {
            Hit hit=hits.get(i); ScrollingFrame frame=hit.frame.get();
            if (!inClip(hit.clip,cursor)) continue;
            Vector2d point=content(frame,hit.matrix,cursor);
            Vector2d viewport=new Matrix3x2d(hit.matrix).invert().transformPosition(cursor,new Vector2d());
            if (!frame.contains(viewport.x,viewport.y) || point.x<0 || point.x>=frame.contentWidth()) continue;
            List<Object> widgets=frame.getWidgets().ordered();
            for (int j=widgets.size()-1;j>=0;j--) {
                Object helper=widgets.get(j);
                if (!ScrollWidgets.over(helper,point.x,point.y)) continue;
                // Consume the matching release even if a callback removes its widget or frame.
                swallowed.add(press);
                Focus target=new Focus(hit,helper);
                boolean handled=ScrollWidgets.mouse(helper,"mouseClicked",point.x,point.y,button,modifiers,0,0);
                if (!handled) { swallowed.remove(press); continue; }
                if (valid(target,false)) { focus(target); capture=target; capturePress=press; previous=point; }
                return true;
            }
        }
        clearFocus(); return false;
    }
    public static void move(Object mouse,long window) {
        if (!KeybindButtons.activeWindow(window) || capture==null) return;
        Vector2d cursor=ScrollInput.cursor(mouse);
        if (cursor==null || !valid(capture,false)) { capture=null; return; }
        Vector2d point=content(capture.hit.frame.get(),capture.hit.matrix,cursor);
        ScrollWidgets.mouse(capture.helper,"mouseDragged",point.x,point.y,capturePress.button,0,point.x-previous.x,point.y-previous.y);
        previous=point;
    }
    public static boolean key(long window,int key,int scan,int action,int modifiers,Object event) {
        if (!KeybindButtons.activeWindow(window)) return false;
        Stroke stroke=new Stroke(window,key,scan);
        if (action==0) {
            if (!keys.remove(stroke)) return false;
            if (valid(focus,true)) ScrollWidgets.key(focus.helper,key,scan,modifiers,event,true);
            return true;
        }
        if (!valid(focus,true)) { clearFocus(); return keys.contains(stroke); }
        if (key==258) {
            List<Focus> available=new ArrayList<>();
            for (Hit hit:hits) if (live(hit)) for (Object helper:hit.frame.get().getWidgets().ordered()) {
                Focus candidate=new Focus(hit,helper); if (valid(candidate,true)) available.add(candidate);
            }
            int index=0;
            for (int i=0;i<available.size();i++) if (available.get(i).helper==focus.helper) index=i;
            if (!available.isEmpty()) focus(available.get(Math.floorMod(index+((modifiers&1)==0 ? 1:-1),available.size())));
            keys.add(stroke); return true;
        }
        if (!ScrollWidgets.key(focus.helper,key,scan,modifiers,event,false)) return keys.contains(stroke);
        keys.add(stroke); return true;
    }
    public static boolean character(long window,int codepoint,int modifiers,Object event) {
        if (!KeybindButtons.activeWindow(window)) return false;
        if (!valid(focus,true)) { clearFocus(); return false; }
        return ScrollWidgets.character(focus.helper,codepoint,modifiers,event);
    }
}
